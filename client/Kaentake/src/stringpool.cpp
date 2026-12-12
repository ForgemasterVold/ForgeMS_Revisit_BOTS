#include "pch.h"
#include "hook.h"
#include "ztl/ztl.h"
#include <cstdio>
#include <cstring>

#define REPLACE_STRING(INDEX, NEW_STRING) \
    do { \
        static char sEncoded[GetLength(NEW_STRING) + 2]; \
        EncodeString(INDEX, NEW_STRING, sEncoded); \
    } while (0)


class StringPool {
public:
    inline static auto ms_aKey = reinterpret_cast<const unsigned char*>(0x00B001EC);
    inline static auto ms_aString = reinterpret_cast<const char**>(0x00BDC9D4);

    class Key {
    public:
        ZArray<unsigned char> m_aKey;
        Key(const unsigned char* pKey, unsigned int nKeySize, unsigned int nSeed) {
            reinterpret_cast<void(__thiscall*)(Key*, const unsigned char*, unsigned int, unsigned int)>(0x0079E780)(this, pKey, nKeySize, nSeed);
        }
    };
    static_assert(sizeof(Key) == 0x4);
};

constexpr size_t GetLength(const char* s) {
    size_t n = 0;
    while (s[n]) {
        ++n;
    }
    return n;
}

void EncodeString(int nIdx, const char* sSource, char* sDestination) {
    StringPool::Key keygen(StringPool::ms_aKey, 0x10, 0);
    size_t n = strlen(sSource);
    for (size_t i = 0; i < n; ++i) {
        unsigned char key = keygen.m_aKey[i % 0x10];
        sDestination[i + 1] = sSource[i] ^ key;
        if (static_cast<uint8_t>(sSource[i]) == static_cast<uint8_t>(key)) {
            sDestination[i + 1] = key;
        }
    }
    sDestination[0] = 0;
    sDestination[n + 1] = 0;
    StringPool::ms_aString[nIdx] = sDestination;
}


namespace {
bool MatchesOriginalJobString(int index, const char* expected) {
    const auto base = reinterpret_cast<const unsigned char*>(GetModuleHandleW(nullptr));
    const auto dos = reinterpret_cast<const IMAGE_DOS_HEADER*>(base);
    const auto nt = reinterpret_cast<const IMAGE_NT_HEADERS*>(base + dos->e_lfanew);
    if (dos->e_magic != IMAGE_DOS_SIGNATURE || nt->Signature != IMAGE_NT_SIGNATURE
        || nt->FileHeader.TimeDateStamp != 0x4B7C15C9) return false;
    const auto encoded = reinterpret_cast<const unsigned char*>(StringPool::ms_aString[index]);
    const auto size = std::strlen(expected);
    MEMORY_BASIC_INFORMATION memory{};
    if (!encoded || !VirtualQuery(encoded, &memory, sizeof(memory)) || memory.State != MEM_COMMIT
        || (memory.Protect & (PAGE_GUARD | PAGE_NOACCESS))
        || encoded + size + 2 > static_cast<const unsigned char*>(memory.BaseAddress) + memory.RegionSize) return false;
    const unsigned seed = encoded[0] & 0x7F;
    for (std::size_t i = 0; i < size; ++i) {
        const auto keyIndex = (i + seed / 8) % 16;
        const unsigned char key = static_cast<unsigned char>(
            (StringPool::ms_aKey[keyIndex] << (seed % 8))
            | (StringPool::ms_aKey[(keyIndex + 1) % 16] >> (8 - seed % 8)));
        const unsigned char plain = (encoded[i + 1] ^ key) ? (encoded[i + 1] ^ key) : key;
        if (encoded[i + 1] == 0 || plain != static_cast<unsigned char>(expected[i])) return false;
    }
    return encoded[size + 1] == 0;
}
}

#define REPLACE_EXPLORER_STRING(INDEX, ORIGINAL, ROLE) \
    do { \
        if (MatchesOriginalJobString(INDEX, ORIGINAL)) { \
            const char* previous = StringPool::ms_aString[INDEX]; \
            REPLACE_STRING(INDEX, ROLE); \
            if (MatchesOriginalJobString(INDEX, ROLE)) ++applied; \
            else { StringPool::ms_aString[INDEX] = previous; ++skipped; } \
        } \
        else { ++skipped; } \
    } while (0)

void AttachStringPoolMod() {
    REPLACE_STRING(1163, "Kaentake");
    int applied = 0, skipped = 0;
    REPLACE_EXPLORER_STRING(12, "Beginner", "Wanderer");
    REPLACE_EXPLORER_STRING(13, "Warrior", "Viking");
    REPLACE_EXPLORER_STRING(22, "Swordman", "Viking");
    REPLACE_EXPLORER_STRING(23, "Fighter", "Raider");
    REPLACE_EXPLORER_STRING(24, "Crusader", "Huscarl");
    REPLACE_EXPLORER_STRING(25, "Hero", "Einherjar");
    REPLACE_EXPLORER_STRING(26, "Page", "Shieldbearer");
    REPLACE_EXPLORER_STRING(27, "White Knight", "Thane");
    REPLACE_EXPLORER_STRING(28, "Paladin", "Oathsworn");
    REPLACE_EXPLORER_STRING(29, "Spearman", "Spearhand");
    REPLACE_EXPLORER_STRING(30, "Dragon Knight", "Drakeguard");
    REPLACE_EXPLORER_STRING(31, "Dark Knight", "Berserker");
    REPLACE_EXPLORER_STRING(5548, "Magician", "Seer");
    REPLACE_EXPLORER_STRING(35, "Wizard (Fire,Poison)", "Ember Seer");
    REPLACE_EXPLORER_STRING(36, "Mage(Fire, Poison)", "Flameweaver");
    REPLACE_EXPLORER_STRING(37, "Arch Mage(Fire,Poison)", "Chaos Sei\xF0ma\xF0r");
    REPLACE_EXPLORER_STRING(38, "Wizard(Ice,Lightning)", "Frost Seer");
    REPLACE_EXPLORER_STRING(39, "Mage(Ice,Lightning)", "Stormweaver");
    REPLACE_EXPLORER_STRING(40, "Arch Mage(Ice,Lightning)", "Storm Sei\xF0ma\xF0r");
    REPLACE_EXPLORER_STRING(41, "Cleric", "Runekeeper");
    REPLACE_EXPLORER_STRING(42, "Priest", "Gothi");
    REPLACE_EXPLORER_STRING(43, "Bishop", "High Gothi");
    REPLACE_EXPLORER_STRING(14, "Bowman", "Tracker");
    REPLACE_EXPLORER_STRING(44, "Archer", "Tracker");
    REPLACE_EXPLORER_STRING(45, "Hunter", "Huntsman");
    REPLACE_EXPLORER_STRING(46, "Ranger", "Wildwarden");
    REPLACE_EXPLORER_STRING(47, "Bowmaster", "Ullr's Chosen");
    REPLACE_EXPLORER_STRING(48, "Crossbow man", "Bolt Scout");
    REPLACE_EXPLORER_STRING(49, "Sniper", "Eagle Eye");
    REPLACE_EXPLORER_STRING(50, "Marksman", "Oathpiercer");
    REPLACE_EXPLORER_STRING(15, "Thief", "Shadowborn");
    REPLACE_EXPLORER_STRING(51, "Rogue", "Shadowborn");
    REPLACE_EXPLORER_STRING(52, "Assassin", "Nightstalker");
    REPLACE_EXPLORER_STRING(53, "Hermit", "Ravenwalker");
    REPLACE_EXPLORER_STRING(54, "Night Lord", "Ravenlord");
    REPLACE_EXPLORER_STRING(55, "Bandit", "Outrider");
    REPLACE_EXPLORER_STRING(56, "Chief Bandit", "Reaver");
    REPLACE_EXPLORER_STRING(57, "Shadower", "Nightsworn");
    REPLACE_EXPLORER_STRING(16, "Pirate", "Seafarer");
    REPLACE_EXPLORER_STRING(58, "Brawler", "Wavefighter");
    REPLACE_EXPLORER_STRING(59, "Marauder", "Stormreaver");
    REPLACE_EXPLORER_STRING(60, "Buccaneer", "Stormfist");
    REPLACE_EXPLORER_STRING(61, "Gunslinger", "Harpooner");
    REPLACE_EXPLORER_STRING(62, "Outlaw", "Sea Reaver");
    REPLACE_EXPLORER_STRING(63, "Corsair", "Sea Jarl");
    REPLACE_EXPLORER_STRING(32, "Wizard", "Rune Seer");
    REPLACE_EXPLORER_STRING(33, "Mage", "Runecaster");
    REPLACE_EXPLORER_STRING(34, "Arch Mage", "Runemaster");
    char message[160]{};
    sprintf_s(message, "[ForgeMS Kaentake] Nordic Explorer labels applied: %d; skipped: %d.\n", applied, skipped);
    OutputDebugStringA(message);
    FILE* log = nullptr;
    if (fopen_s(&log, "ForgeMSKaentake.log", "a") == 0 && log) { fputs(message, log); fclose(log); }
}
