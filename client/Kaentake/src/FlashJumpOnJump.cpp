#include "pch.h"
#include "FlashJumpOnJump.h"

#include "forgems.h"
#include "hook.h"

#include <array>

namespace FlashJumpOnJump {
namespace {

// Verified against the ForgeMS GMS v83 image (PE timestamp 0x4B7C15C9).
constexpr DWORD kCUserLocalJump = 0x0094C383;
constexpr DWORD kCUserLocalGetSkillLevel = 0x0096004B;
constexpr DWORD kCUserLocalDoActiveSkill = 0x00966F7A;
constexpr DWORD kCUserLocalFlashJump = 0x0096BE38;
constexpr DWORD kFlashJumpUsedOffset = 0x2B58;
constexpr DWORD kCVecCtrlIsSwimming = 0x007046AC;
constexpr DWORD kCVecCtrlIsOnLadder = 0x00705309;
constexpr DWORD kCVecCtrlIsOnRope = 0x00705343;

constexpr DWORD kPreferredImageBase = 0x00400000;
constexpr DWORD kVecCtrlRefOffset = 0x11A4;
constexpr DWORD kVecCtrlRefBias = 0x0C;
constexpr DWORD kFootholdOffset = 0x110;

constexpr int kHermitFlashJump = 4111006;
constexpr int kNightWalkerFlashJump = 14101004;

using Jump_t = void(__thiscall*)(void* self, int enforced);
using GetSkillLevel_t = int(__thiscall*)(void* self, int skillId);
using DoActiveSkill_t = int(__thiscall*)(
        void* self, int skillId, unsigned int scanCode, int* consumeCheck);
using VecCtrlStateCheck_t = int(__thiscall*)(void* self);

Jump_t Jump = reinterpret_cast<Jump_t>(kCUserLocalJump);
GetSkillLevel_t GetSkillLevel = reinterpret_cast<GetSkillLevel_t>(kCUserLocalGetSkillLevel);
DoActiveSkill_t DoActiveSkill = reinterpret_cast<DoActiveSkill_t>(kCUserLocalDoActiveSkill);
VecCtrlStateCheck_t IsSwimmingState = reinterpret_cast<VecCtrlStateCheck_t>(kCVecCtrlIsSwimming);
VecCtrlStateCheck_t IsOnLadder = reinterpret_cast<VecCtrlStateCheck_t>(kCVecCtrlIsOnLadder);
VecCtrlStateCheck_t IsOnRope = reinterpret_cast<VecCtrlStateCheck_t>(kCVecCtrlIsOnRope);

using FlashJump_t = int(__thiscall*)(void*, const int* skillEntry, int level);
FlashJump_t FlashJump = reinterpret_cast<FlashJump_t>(kCUserLocalFlashJump);
volatile LONG g_hookState = 0;

template <std::size_t Size>
bool Verify(const char* name, DWORD absoluteAddress,
        const std::array<unsigned char, Size>& expected) {
    return VerifyForgeMsClientRegion(
            name, absoluteAddress - kPreferredImageBase, expected.data(), expected.size());
}

bool VerifyTargets() {
    constexpr std::array<unsigned char, 16> jump = {
        0x55, 0x8B, 0xEC, 0x51, 0x83, 0x7D, 0x08, 0x00,
        0x56, 0x57, 0x8B, 0xF1, 0x75, 0x3F, 0xE8, 0x7E
    };
    constexpr std::array<unsigned char, 16> getSkillLevel = {
        0xB8, 0xA8, 0xF4, 0xAD, 0x00, 0xE8, 0x43, 0x0B,
        0x10, 0x00, 0x83, 0xEC, 0x0C, 0x8B, 0x0D, 0x18
    };
    constexpr std::array<unsigned char, 16> doActiveSkill = {
        0xB8, 0x8E, 0xF8, 0xAD, 0x00, 0xE8, 0x14, 0x9C,
        0x0F, 0x00, 0x83, 0xEC, 0x74, 0x53, 0x56, 0x57
    };
    constexpr std::array<unsigned char, 16> swimming = {
        0x55, 0x8B, 0xEC, 0x51, 0x51, 0x57, 0x8B, 0xF9,
        0xE8, 0x57, 0x00, 0x00, 0x00, 0x85, 0xC0, 0x75
    };
    constexpr std::array<unsigned char, 16> ladder = {
        0x56, 0x57, 0xFF, 0xB1, 0x2C, 0x01, 0x00, 0x00,
        0x8D, 0xB1, 0x2C, 0x01, 0x00, 0x00, 0x8D, 0xB9
    };
    constexpr std::array<unsigned char, 16> rope = ladder;
    constexpr std::array<unsigned char, 28> vecCtrlLayout = {
        0x8B, 0x8E, 0xA4, 0x11, 0x00, 0x00, 0x8D, 0x41,
        0xF4, 0xF7, 0xD9, 0x1B, 0xC9, 0x23, 0xC8, 0xE8,
        0xA7, 0x82, 0xDB, 0xFF, 0x85, 0xC0, 0x75, 0x18,
        0x8B, 0x8E, 0xA4, 0x11
    };
    constexpr std::array<unsigned char, 12> footholdLayout = {
        0x83, 0xBE, 0x10, 0x01, 0x00, 0x00,
        0x00, 0x0F, 0x84, 0x4E, 0x01, 0x00
    };

    constexpr std::array<unsigned char, 16> flashJump = {
        0xB8, 0xB0, 0xFA, 0xAD, 0x00, 0xE8, 0x56, 0x4D,
        0x0F, 0x00, 0x83, 0xEC, 0x10, 0xA1, 0x18, 0x79
    };
    constexpr std::array<unsigned char, 9> usedCheck = {
        0x83, 0xBF, 0x58, 0x2B, 0x00, 0x00, 0x00, 0x75, 0xE4
    };
    constexpr std::array<unsigned char, 10> usedWrite = {
        0xC7, 0x87, 0x58, 0x2B, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00
    };
    return Verify("Universal FJ cast routine", kCUserLocalFlashJump, flashJump)
            && Verify("Universal FJ used latch check", 0x0096BEB5, usedCheck)
            && Verify("Universal FJ used latch write", 0x0096BFCD, usedWrite)
            && Verify("Universal FJ CUserLocal::Jump", kCUserLocalJump, jump)
            && Verify("Universal FJ CUserLocal::GetSkillLevel",
                    kCUserLocalGetSkillLevel, getSkillLevel)
            && Verify("Universal FJ CUserLocal::DoActiveSkill",
                    kCUserLocalDoActiveSkill, doActiveSkill)
            && Verify("Universal FJ CVecCtrl::IsSwimming", kCVecCtrlIsSwimming, swimming)
            && Verify("Universal FJ CVecCtrl::IsOnLadder", kCVecCtrlIsOnLadder, ladder)
            && Verify("Universal FJ CVecCtrl::IsOnRope", kCVecCtrlIsOnRope, rope)
            && Verify("Universal FJ VecCtrl reference/bias layout", 0x0094C3F1, vecCtrlLayout)
            && Verify("Universal FJ foothold layout", 0x0094C5DA, footholdLayout);
}

bool IsSwimming(void* self) {
    __try {
        DWORD vecCtrlRef = *reinterpret_cast<DWORD*>(
                reinterpret_cast<BYTE*>(self) + kVecCtrlRefOffset);
        if (!vecCtrlRef) {
            return false;
        }

        void* vecCtrl = reinterpret_cast<void*>(vecCtrlRef - kVecCtrlRefBias);
        return IsSwimmingState(vecCtrl) != 0;
    } __except (EXCEPTION_EXECUTE_HANDLER) {
        return false;
    }
}

bool IsAirborne(void* self) {
    __try {
        DWORD vecCtrlRef = *reinterpret_cast<DWORD*>(
                reinterpret_cast<BYTE*>(self) + kVecCtrlRefOffset);
        if (!vecCtrlRef) {
            return false;
        }

        BYTE* vecCtrl = reinterpret_cast<BYTE*>(vecCtrlRef - kVecCtrlRefBias);
        if (IsOnLadder(vecCtrl) || IsOnRope(vecCtrl)) {
            return false;
        }
        return *reinterpret_cast<DWORD*>(vecCtrl + kFootholdOffset) == 0;
    } __except (EXCEPTION_EXECUTE_HANDLER) {
        return false;
    }
}

int GetLearnedFlashJump(void* self) {
    // Preserve the supplied behavior: Night Walker wins if both skills exist.
    if (GetSkillLevel(self, kNightWalkerFlashJump) > 0) {
        return kNightWalkerFlashJump;
    }
    if (GetSkillLevel(self, kHermitFlashJump) > 0) {
        return kHermitFlashJump;
    }
    return 0;
}

int __fastcall FlashJump_Hook(void* self, void*, const int* skillEntry, int level) {
    const int skillId = skillEntry ? *skillEntry : 0;
    if ((skillId != kHermitFlashJump && skillId != kNightWalkerFlashJump)
            || !IsAirborne(self) || IsSwimming(self)) {
        return FlashJump(self, skillEntry, level);
    }
    int& used = *reinterpret_cast<int*>(reinterpret_cast<BYTE*>(self) + kFlashJumpUsedOffset);
    const int previous = used;
    used = 0;
    const int result = FlashJump(self, skillEntry, level);
    if (!result) {
        used = previous;
    }
    return result;
}

void __fastcall Jump_Hook(void* self, void* /*edx*/, int enforced) {
    if (!enforced && IsAirborne(self)) {
        const bool swimming = IsSwimming(self);
        const int skillId = GetLearnedFlashJump(self);
        if (skillId) {
            DoActiveSkill(self, skillId, 0, nullptr);
            if (!swimming) {
                return;
            }
        }
    }
    Jump(self, enforced);
}

} // namespace

void ApplyHooks() {
    if (InterlockedCompareExchange(&g_hookState, 1, 0) != 0) {
        return;
    }
    if (!VerifyTargets()) {
        LogForgeMsClientMessage("WARNING: Universal Flash Jump address verification failed; hook skipped.");
        return;
    }
    if (!ATTACH_HOOK(FlashJump, FlashJump_Hook)) {
        LogForgeMsClientMessage("WARNING: repeated airborne Flash Jump detour failed; hook skipped.");
        return;
    }
    LogForgeMsClientMessage("Repeated airborne Flash Jump cast hook applied (skill IDs 4111006/14101004; all classes).");
    if (!ATTACH_HOOK(Jump, Jump_Hook)) {
        LogForgeMsClientMessage("WARNING: Universal Flash Jump detour failed; hook skipped.");
        return;
    }
    LogForgeMsClientMessage("Universal Flash Jump input hook applied.");
}

} // namespace FlashJumpOnJump
