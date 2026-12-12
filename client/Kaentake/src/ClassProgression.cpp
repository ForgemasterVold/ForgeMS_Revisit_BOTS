#include "pch.h"
#include "ClassProgression.h"
#include "forgems.h"
#include "hook.h"
#include <array>
namespace ClassProgression {
int CanonicalSkill(int id) {
    switch (id) {
    case 11121004: return 11111004; case 11120005: return 11110005;
    case 12121003: return 12111003; case 12121004: return 12111004;
    case 13121002: return 13111002; case 13120003: return 13110003;
    case 14121005: return 14111005; case 14120004: return 14110004;
    case 15121004: return 15111004; case 15121005: return 15111005;
    default: return id;
    }
}
namespace Detail {
using ActiveSkill = int(__thiscall*)(void*, int, unsigned, int*);
ActiveSkill original = reinterpret_cast<ActiveSkill>(0x00966F7A);
volatile LONG state = 0;
int __fastcall Dispatch(void* self, void*, int id, unsigned scan, int* consume) {
    return original(self, CanonicalSkill(id), scan, consume);
}
}
void Apply() {
    if (InterlockedCompareExchange(&Detail::state,1,0)!=0) return;
    constexpr unsigned char active[] = {0xB8,0x8E,0xF8,0xAD,0x00,0xE8,0x14,0x9C,0x0F,0x00,0x83,0xEC,0x74,0x53,0x56,0x57};
    if (!VerifyForgeMsClientRegion("KoC final GMS skill dispatcher",0x566F7A,active,sizeof(active))) { Detail::state=-1; return; }
    // get_level_max(job): job/1000 == 1 previously selected 120, other families 200.
    // Keep the original cdecl ABI and all surrounding job logic; replace only the final result.
    constexpr unsigned char before[] = {0x83,0xe0,0x50,0x83,0xc0,0x78};
    constexpr unsigned char after[] = {0xb8,0xc8,0x00,0x00,0x00,0x90};
    if (ApplyForgeMsClientRegionPatch("All-class level 200 cap",0x4D8282,before,after,sizeof(before))) {
        LogForgeMsClientMessage("All-class native level cap: 200, including Cygnus Knights.");
        if (AttachHook(reinterpret_cast<void**>(&Detail::original),reinterpret_cast<void*>(&Detail::Dispatch))) {
            Detail::state=2; LogForgeMsClientMessage("KoC final GMS skill aliases applied: 10 canonical capstone routes.");
        } else { Detail::state=-1; LogForgeMsClientMessage("KoC final skill dispatcher detour failed."); }
    } else Detail::state=-1;
}
}
