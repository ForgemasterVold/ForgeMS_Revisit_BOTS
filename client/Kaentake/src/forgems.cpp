#include "pch.h"
#include "forgems.h"

#include <array>
#include <cstdarg>
#include <cstdio>
#include <cstring>
#include <cwchar>

namespace {

constexpr bool kEnableApWarningPatch = true;
constexpr bool kEnableDuplicateChatPatch = true;
constexpr bool kEnableExtendedChat = true;
constexpr bool kEnableDamageCapPatch = true;

constexpr DWORD kSupportedClientTimestamp = 0x4B7C15C9;
constexpr std::uint32_t kForgeMsDamageLimit = 2147483647;

volatile LONG g_patchState = 0;

struct ClientModule {
    unsigned char* base;
    std::size_t size;
};

void LogPatchMessage(const char* format, ...) {
    char message[512]{};
    va_list arguments;
    va_start(arguments, format);
    vsnprintf_s(message, sizeof(message), _TRUNCATE, format, arguments);
    va_end(arguments);

    char line[576]{};
    _snprintf_s(line, sizeof(line), _TRUNCATE, "[ForgeMS Kaentake] %s\r\n", message);
    OutputDebugStringA(line);

    wchar_t logPath[MAX_PATH]{};
    const DWORD pathLength = GetModuleFileNameW(nullptr, logPath, MAX_PATH);
    if (pathLength == 0 || pathLength >= MAX_PATH) {
        return;
    }

    wchar_t* fileName = std::wcsrchr(logPath, L'\\');
    fileName = fileName == nullptr ? logPath : fileName + 1;
    const std::size_t remaining = MAX_PATH - static_cast<std::size_t>(fileName - logPath);
    if (FAILED(StringCchCopyW(fileName, remaining, L"ForgeMSKaentake.log"))) {
        return;
    }

    HANDLE logFile = CreateFileW(logPath, FILE_APPEND_DATA,
            FILE_SHARE_READ | FILE_SHARE_WRITE, nullptr, OPEN_ALWAYS,
            FILE_ATTRIBUTE_NORMAL, nullptr);
    if (logFile == INVALID_HANDLE_VALUE) {
        return;
    }

    DWORD written = 0;
    WriteFile(logFile, line, static_cast<DWORD>(std::strlen(line)), &written, nullptr);
    CloseHandle(logFile);
}

bool ResolveSupportedClient(ClientModule& client) {
    HMODULE module = GetModuleHandleW(nullptr);
    if (module == nullptr) {
        LogPatchMessage("WARNING: MapleStory module was unavailable; all ForgeMS patches skipped.");
        return false;
    }

    auto* base = reinterpret_cast<unsigned char*>(module);
    auto* dosHeader = reinterpret_cast<IMAGE_DOS_HEADER*>(base);
    if (dosHeader->e_magic != IMAGE_DOS_SIGNATURE || dosHeader->e_lfanew <= 0) {
        LogPatchMessage("WARNING: invalid DOS header; all ForgeMS patches skipped.");
        return false;
    }

    auto* ntHeader = reinterpret_cast<IMAGE_NT_HEADERS32*>(base + dosHeader->e_lfanew);
    if (ntHeader->Signature != IMAGE_NT_SIGNATURE ||
            ntHeader->FileHeader.Machine != IMAGE_FILE_MACHINE_I386 ||
            ntHeader->OptionalHeader.Magic != IMAGE_NT_OPTIONAL_HDR32_MAGIC) {
        LogPatchMessage("WARNING: unsupported executable format; all ForgeMS patches skipped.");
        return false;
    }

    if (ntHeader->FileHeader.TimeDateStamp != kSupportedClientTimestamp) {
        LogPatchMessage("WARNING: unsupported client timestamp 0x%08lX; all ForgeMS patches skipped.",
                ntHeader->FileHeader.TimeDateStamp);
        return false;
    }

    client = {base, ntHeader->OptionalHeader.SizeOfImage};
    return true;
}

bool ResolveClientRegion(const ClientModule& client, const char* name,
        std::uintptr_t targetRva, std::size_t size, unsigned char*& address) {
    if (targetRva > client.size || size > client.size - targetRva) {
        LogPatchMessage("WARNING: %s target is outside the client image; operation skipped.", name);
        return false;
    }

    address = client.base + targetRva;
    MEMORY_BASIC_INFORMATION memoryInfo{};
    if (VirtualQuery(address, &memoryInfo, sizeof(memoryInfo)) != sizeof(memoryInfo) ||
            memoryInfo.State != MEM_COMMIT ||
            (memoryInfo.Protect & (PAGE_GUARD | PAGE_NOACCESS)) != 0) {
        LogPatchMessage("WARNING: %s target memory is unavailable; operation skipped.", name);
        return false;
    }

    const auto regionEnd = reinterpret_cast<std::uintptr_t>(memoryInfo.BaseAddress)
            + memoryInfo.RegionSize;
    if (reinterpret_cast<std::uintptr_t>(address) + size > regionEnd) {
        LogPatchMessage("WARNING: %s crosses a memory region; operation skipped.", name);
        return false;
    }
    return true;
}

template <std::size_t ExpectedSize, std::size_t ReplacementSize>
bool ApplyGuardedPatch(const ClientModule& client, const char* name, std::uintptr_t signatureRva,
        const std::array<unsigned char, ExpectedSize>& expected, std::size_t replacementOffset,
        const std::array<unsigned char, ReplacementSize>& replacement) {
    if (replacementOffset + ReplacementSize > ExpectedSize ||
            signatureRva > client.size || ExpectedSize > client.size - signatureRva) {
        LogPatchMessage("WARNING: %s target is outside the client image; patch skipped.", name);
        return false;
    }

    unsigned char* signatureAddress = client.base + signatureRva;
    unsigned char* patchAddress = signatureAddress + replacementOffset;

    MEMORY_BASIC_INFORMATION memoryInfo{};
    if (VirtualQuery(signatureAddress, &memoryInfo, sizeof(memoryInfo)) != sizeof(memoryInfo) ||
            memoryInfo.State != MEM_COMMIT || (memoryInfo.Protect & (PAGE_GUARD | PAGE_NOACCESS)) != 0) {
        LogPatchMessage("WARNING: %s target memory is unavailable; patch skipped.", name);
        return false;
    }

    const auto regionEnd = reinterpret_cast<std::uintptr_t>(memoryInfo.BaseAddress) + memoryInfo.RegionSize;
    if (reinterpret_cast<std::uintptr_t>(signatureAddress) + ExpectedSize > regionEnd) {
        LogPatchMessage("WARNING: %s signature crosses a memory region; patch skipped.", name);
        return false;
    }

    auto patched = expected;
    std::copy(replacement.begin(), replacement.end(), patched.begin() + replacementOffset);
    if (std::memcmp(signatureAddress, patched.data(), ExpectedSize) == 0) {
        LogPatchMessage("%s was already applied.", name);
        return true;
    }

    if (std::memcmp(signatureAddress, expected.data(), ExpectedSize) != 0) {
        LogPatchMessage("WARNING: %s signature mismatch; patch skipped.", name);
        return false;
    }

    DWORD oldProtection = 0;
    if (!VirtualProtect(patchAddress, ReplacementSize, PAGE_EXECUTE_READWRITE, &oldProtection)) {
        LogPatchMessage("WARNING: %s could not change memory protection (error %lu); patch skipped.",
                name, GetLastError());
        return false;
    }

    std::memcpy(patchAddress, replacement.data(), ReplacementSize);
    const BOOL cacheFlushed = FlushInstructionCache(GetCurrentProcess(), patchAddress, ReplacementSize);

    DWORD ignoredProtection = 0;
    const BOOL protectionRestored = VirtualProtect(
            patchAddress, ReplacementSize, oldProtection, &ignoredProtection);

    if (!cacheFlushed || !protectionRestored) {
        LogPatchMessage("WARNING: %s wrote successfully but cleanup reported an error (cache=%d, protect=%d).",
                name, cacheFlushed, protectionRestored);
        return true;
    }

    LogPatchMessage("%s applied.", name);
    return true;
}

void PatchApWarning(const ClientModule& client) {
    // cmp eax,9 / je warning path -> unconditional jump over the warning path.
    constexpr std::array<unsigned char, 23> expected = {
        0x83, 0xF8, 0x09, 0x74, 0x27, 0x33, 0xC0, 0x50,
        0x6A, 0x01, 0x50, 0x50, 0x51, 0x8B, 0xC4, 0x89,
        0x65, 0x08, 0x68, 0x3B, 0x15, 0x00, 0x00
    };
    constexpr std::array<unsigned char, 1> replacement = {0xEB};
    ApplyGuardedPatch(client, "AP warning", 0x0062008E, expected, 3, replacement);
}


void PatchLevelUpSkillIncreasePopup(const ClientModule& client) {
    // The automatic SkillUp dialog uses UI/UIWindow.img/SkillUp/backgrd.
    // Skip only its display branch before constructing the singleton or its
    // skill-name string argument. Stat/skill updates and the level-up effect
    // are outside this branch; manual skill UI and request alerts are untouched.
    constexpr std::array<unsigned char, 16> expected = {0x85, 0xC0, 0x89, 0x45, 0xE0, 0x0F, 0x84, 0xB3, 0x00, 0x00, 0x00, 0x83, 0x7D, 0xE4, 0x00, 0x0F};
    constexpr std::array<unsigned char, 6> replacement = {0xE9, 0xB4, 0x00, 0x00, 0x00, 0x90};
    ApplyGuardedPatch(client, "level-up skill-increase popup", 0x0061FF95, expected, 5, replacement);
}

void PatchAutomaticGuidance(const ClientModule& client) {
    PatchLevelUpSkillIncreasePopup(client);
    // Skip only this automatic allocation in the level-change handler.
    constexpr std::array<unsigned char, 16> skillGuideExpected = {0x83, 0xF8, 0x16, 0x74, 0x08, 0x81, 0xF9, 0xD1, 0x07, 0x00, 0x00, 0x75, 0x4B, 0x83, 0xBB, 0xD8};
    constexpr std::array<unsigned char, 5> skillGuideReplacement = {0xE9, 0x98, 0x00, 0x00, 0x00};
    ApplyGuardedPatch(client, "level-up skill guide", 0x0061FD1C, skillGuideExpected, 0, skillGuideReplacement);
    // Skip only this automatic allocation in the level-change handler.
    constexpr std::array<unsigned char, 16> partyQuestExpected = {0x68, 0x18, 0x01, 0x00, 0x00, 0xB9, 0x00, 0x0B, 0xBF, 0x00, 0xE8, 0x82, 0x31, 0x9E, 0xFF, 0x89};
    constexpr std::array<unsigned char, 5> partyQuestReplacement = {0xE9, 0x3F, 0x00, 0x00, 0x00};
    ApplyGuardedPatch(client, "automatic party-quest alert", 0x0061FED4, partyQuestExpected, 0, partyQuestReplacement);
    // The shared FadeYesNo constructor/queue and incoming request handlers are unchanged.
}

void PatchDuplicateChat(const ClientModule& client) {
    // Skip only the comparison against the previous four chat messages.
    constexpr std::array<unsigned char, 14> expected = {
        0x8B, 0x07, 0x3B, 0xC3, 0x74, 0x43, 0x6A,
        0x04, 0x59, 0x39, 0x48, 0xFC, 0x75, 0x3B
    };
    constexpr std::array<unsigned char, 1> replacement = {0xEB};
    ApplyGuardedPatch(client, "duplicate chat", 0x000905E7, expected, 4, replacement);
}

void PatchChatLength() {
    // v83 already serializes chat strings with a 16-bit length. ForgeMS enforces
    // the bounded 255-character maximum in GeneralChatHandler, so no native write
    // or packet-layout change is necessary here.
    LogPatchMessage("extended chat uses the server-side 255-character limit; no native patch required.");
}

void PatchDamageCap(const ClientModule& client) {
    // Client-side integer clamp used by the damage/stat calculation path.
    constexpr std::array<unsigned char, 21> integerExpected = {
        0xB8, 0x3F, 0x0D, 0x03, 0x00, 0x3B, 0xD8,
        0x89, 0x5D, 0xCC, 0x7C, 0x03, 0x89, 0x45,
        0xCC, 0x8B, 0x5D, 0xE8, 0x83, 0xFB, 0x01
    };
    const std::array<unsigned char, 4> integerReplacement = {
        static_cast<unsigned char>(kForgeMsDamageLimit & 0xFF),
        static_cast<unsigned char>((kForgeMsDamageLimit >> 8) & 0xFF),
        static_cast<unsigned char>((kForgeMsDamageLimit >> 16) & 0xFF),
        static_cast<unsigned char>((kForgeMsDamageLimit >> 24) & 0xFF)
    };
    ApplyGuardedPatch(client, "damage cap integer", 0x004C3304,
            integerExpected, 1, integerReplacement);

    // Client-side double constant used by the damage calculation/display path.
    constexpr std::array<unsigned char, 24> doubleExpected = {
        0xCD, 0xCC, 0xCC, 0xCC, 0xCC, 0xCC, 0xF4, 0x3F,
        0x00, 0x00, 0x00, 0x00, 0xF8, 0x69, 0x08, 0x41,
        0xA1, 0xE6, 0xC5, 0xC7, 0xF2, 0xD7, 0x7A, 0x3E
    };
    std::array<unsigned char, sizeof(double)> doubleReplacement{};
    const double damageLimit = 999999999.0; // Preserve legacy incoming-player paths; wide outgoing sites bypass this ceiling.
    static_assert(sizeof(damageLimit) == doubleReplacement.size());
    std::memcpy(doubleReplacement.data(), &damageLimit, doubleReplacement.size());
    ApplyGuardedPatch(client, "damage cap double", 0x006FE898,
            doubleExpected, 8, doubleReplacement);
}

} // namespace

void LogForgeMsClientMessage(const char* message) {
    LogPatchMessage("%s", message == nullptr ? "" : message);
}

bool VerifyForgeMsClientRegion(const char* name, std::uintptr_t targetRva,
        const unsigned char* expected, std::size_t size) {
    ClientModule client{};
    unsigned char* address = nullptr;
    if (expected == nullptr || size == 0 || !ResolveSupportedClient(client) ||
            !ResolveClientRegion(client, name, targetRva, size, address)) {
        return false;
    }

    if (std::memcmp(address, expected, size) != 0) {
        LogPatchMessage("WARNING: %s signature mismatch; operation skipped.", name);
        return false;
    }
    return true;
}

bool ApplyForgeMsClientRegionPatch(const char* name, std::uintptr_t targetRva,
        const unsigned char* expected, const unsigned char* replacement, std::size_t size) {
    ClientModule client{};
    unsigned char* address = nullptr;
    if (expected == nullptr || replacement == nullptr || size == 0 ||
            !ResolveSupportedClient(client) ||
            !ResolveClientRegion(client, name, targetRva, size, address)) {
        return false;
    }

    if (std::memcmp(address, replacement, size) == 0) {
        LogPatchMessage("%s was already applied.", name);
        return true;
    }
    if (std::memcmp(address, expected, size) != 0) {
        LogPatchMessage("WARNING: %s signature mismatch; patch skipped.", name);
        return false;
    }

    DWORD oldProtection = 0;
    if (!VirtualProtect(address, size, PAGE_EXECUTE_READWRITE, &oldProtection)) {
        LogPatchMessage("WARNING: %s could not change memory protection (error %lu); patch skipped.",
                name, GetLastError());
        return false;
    }

    std::memcpy(address, replacement, size);
    const BOOL cacheFlushed = FlushInstructionCache(GetCurrentProcess(), address, size);
    DWORD ignoredProtection = 0;
    const BOOL protectionRestored = VirtualProtect(address, size, oldProtection, &ignoredProtection);
    if (!cacheFlushed || !protectionRestored) {
        LogPatchMessage("WARNING: %s wrote successfully but cleanup reported an error (cache=%d, protect=%d).",
                name, cacheFlushed, protectionRestored);
        return true;
    }

    LogPatchMessage("%s applied.", name);
    return true;
}

void AttachForgeMsPatches() {
    if (InterlockedCompareExchange(&g_patchState, 1, 0) != 0) {
        return;
    }

    ClientModule client{};
    if (!ResolveSupportedClient(client)) {
        return;
    }

    if (kEnableApWarningPatch) {
        PatchApWarning(client);
    }
    PatchAutomaticGuidance(client);
    if (kEnableDuplicateChatPatch) {
        PatchDuplicateChat(client);
    }
    if (kEnableExtendedChat) {
        PatchChatLength();
    }
    if (kEnableDamageCapPatch) {
        PatchDamageCap(client);
    }
}
