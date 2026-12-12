#include "pch.h"
#include "WideDamageCore.h"
#include "damageskin.h"
#include "forgems.h"
#include "hook.h"
#include "wvs/packet.h"
#include <cstring>

namespace WideDamage {
namespace {
Numbers numbers;
thread_local COutPacket* pendingPacket=nullptr;
thread_local std::vector<Entry> pending;
thread_local Context receiving;
using SendFn=void(__thiscall*)(void*,const COutPacket&);
using AttackFn=void(__thiscall*)(void*,int,CInPacket*);
SendFn sendPacket=reinterpret_cast<SendFn>(0x49637B);
AttackFn onAttack=reinterpret_cast<AttackFn>(0x9803AB);
using DecodeFn=std::uint32_t(__thiscall*)(CInPacket*);
DecodeFn decode4=reinterpret_cast<DecodeFn>(0x406629);
using FormatFn=void*(__cdecl*)(void*,const char*,...);
FormatFn format=reinterpret_cast<FormatFn>(0x445B4B);

struct OutLayout {int loop;unsigned char* bytes;std::uint32_t offset;int encrypted;};
struct InLayout {int loop,state;unsigned char* bytes;std::uint16_t length,sequence,dataLength,padding;std::uint32_t offset;};
static_assert(sizeof(OutLayout)==0x10 && sizeof(InLayout)==0x18);

std::uint32_t __stdcall CalculateNumber(double value) {return numbers.Calculate(value);}
__declspec(naked) void CaptureNumber() {
    __asm {
        push ecx
        push ebp
        mov ebp,esp
        and esp,-16
        sub esp,512
        fxsave [esp]
        sub esp,8
        fstp qword ptr [esp]
        // The native conversion preserves ECX, SSE and other x87 operands.
        // Start the C++ helper with a clean stack, then restore that contract.
        fninit
        call CalculateNumber
        fxrstor [esp]
        fstp st(0)
        mov esp,ebp
        pop ebp
        pop ecx
        xor edx,edx
        ret
    }
}
double __stdcall ShadowValue(const std::uint32_t* slot,int rate) {
    return static_cast<double>(numbers.Resolve(*slot))*rate/100.0;
}
__declspec(naked) void ShadowFirst() {
    __asm {
        push ecx
        push edx
        add eax,ecx
        push eax
        call ShadowValue
        pop ecx
        mov edi,100
        push 0x790283
        ret
    }
}

// Skip only the shared ceiling when called by the two verified summon calculators.
__declspec(naked) void SummonCeiling() {
    __asm {
        cmp dword ptr [ebp+4],0x792541
        je uncapped
        cmp dword ptr [ebp+4],0x792849
        je uncapped
        fcom qword ptr ds:[0xAFE8A0]
        push 0x7907BD
        ret
    uncapped:
        push 0x7907CA
        ret
    }
}
void __stdcall EncodeSummonLine(COutPacket* packet,const std::uint32_t* slot) {
    auto* native=reinterpret_cast<OutLayout*>(packet);
    Line line{numbers.Resolve(*slot),false};
    if(pendingPacket!=packet){pendingPacket=packet;pending.clear();}
    if(pending.size()<225 && native->offset<=65535)pending.push_back({static_cast<std::uint16_t>(native->offset),line});
    packet->Encode4(Legacy(line));
}
__declspec(naked) void EncodeMeso() {
    __asm {
        push ebx
        push ecx
        call EncodeSummonLine
        ret 4
    }
}
__declspec(naked) void EncodeSummon() {
    __asm {
        lea eax,[esi+0x18]
        push eax
        push ecx
        call EncodeSummonLine
        ret 4
    }
}

void __stdcall EncodeLine(COutPacket* packet,const std::uint32_t* slot) {
    auto* native=reinterpret_cast<OutLayout*>(packet);
    Line line{numbers.Resolve(*slot),slot[15]!=0};
    if(pendingPacket!=packet) {pendingPacket=packet;pending.clear();}
    if(pending.size()<225 && native->offset<=65535) pending.push_back({static_cast<std::uint16_t>(native->offset),line});
    packet->Encode4(Legacy(line));
}
__declspec(naked) void EncodeMelee() {
    __asm {
        push eax
        push ecx
        call EncodeLine
        ret 4
    }
}
__declspec(naked) void EncodeOther() {
    __asm {
        push edi
        push ecx
        call EncodeLine
        ret 4
    }
}

void __fastcall SendHook(void* self,void*,const COutPacket& packet) {
    auto* writable=const_cast<COutPacket*>(&packet);
    if(pendingPacket==writable && !pending.empty()) {
        auto* native=reinterpret_cast<OutLayout*>(writable);
        auto opcode=native->offset>=2?Get(native->bytes,2):0;
        bool matches=opcode==0x2C || opcode==0x2D || opcode==0x2E || opcode==0x2F || opcode==0xB0;
        for(const auto& entry:pending) {
            if(entry.offset+4>native->offset || Get(native->bytes+entry.offset,4)!=Legacy(entry.line)) {matches=false;break;}
        }
        if(matches) {
            auto trailer=Trailer(native->offset,pending);
            if(!trailer.empty()) writable->EncodeBuffer(trailer.data(),trailer.size());
        }
        pendingPacket=nullptr;pending.clear();
    }
    sendPacket(self,packet);
}

Context ReadIncoming(CInPacket* packet) {
    Context context;auto* native=reinterpret_cast<InLayout*>(packet);
    if(native->bytes) {
        auto capacity=*reinterpret_cast<const std::uint32_t*>(native->bytes-4);
        for(std::size_t length : {std::size_t(native->length),std::size_t(native->dataLength),std::size_t(native->length)+4,std::size_t(native->dataLength)+4})
            if(length<=capacity && length<=65535 && context.Parse(native->bytes,length))break;
    }
    return context;
}
std::uint32_t __stdcall DecodeStandaloneLine(CInPacket* packet) {
    auto context=ReadIncoming(packet);auto offset=reinterpret_cast<InLayout*>(packet)->offset;
    auto legacy=decode4(packet);
    if(auto* line=context.Find(offset))return numbers.Store(line->damage);
    return static_cast<std::int32_t>(legacy)>=0 ? numbers.Store(legacy) : legacy;
}
__declspec(naked) void DecodeStandalone() {
    __asm {
        push ecx
        call DecodeStandaloneLine
        ret
    }
}

void __fastcall AttackHook(void* self,void*,int type,CInPacket* packet) {
    Context previous=std::move(receiving);receiving={};
    auto* native=reinterpret_cast<InLayout*>(packet);
    if(native->bytes) {
        auto capacity=*reinterpret_cast<const std::uint32_t*>(native->bytes-4);
        for(std::size_t length : {std::size_t(native->length),std::size_t(native->dataLength),std::size_t(native->length)+4,std::size_t(native->dataLength)+4}) {
            if(length<=capacity && length<=65535 && receiving.Parse(native->bytes,length)) break;
        }
    }
    onAttack(self,type,packet);
    receiving=std::move(previous);
}
std::uint32_t __stdcall DecodeLine(CInPacket* packet) {
    auto offset=reinterpret_cast<InLayout*>(packet)->offset;
    auto legacy=decode4(packet);
    if(auto* line=receiving.Find(offset)) return numbers.Store(line->damage)|(line->critical?0x80000000u:0);
    return numbers.Store(legacy&0x7fffffffu)|(legacy&0x80000000u);
}
__declspec(naked) void DecodeObserver() {
    __asm {
        push ecx
        call DecodeLine
        ret
    }
}
void* __cdecl FormatNumber(void* dest,const char* original,std::uint32_t value) {
    auto wide=numbers.Resolve(value);
    char skinNumber[64];if(FormatForgeSkinNumber(wide,skinNumber,sizeof(skinNumber)))return format(dest,"%s",skinNumber);
    if(wide==value) return format(dest,original,value);
    return format(dest,"%I64u",wide);
}

struct Patch {const char* name;std::uintptr_t rva;std::vector<unsigned char> expected,replacement;};
std::vector<unsigned char> Branch(std::uintptr_t address,const void* target,std::size_t size,unsigned char opcode=0xE8) {
    std::vector<unsigned char> b(size,0x90);b[0]=opcode;
    auto displacement=static_cast<std::uint32_t>(reinterpret_cast<std::uintptr_t>(target)-(address+5));
    std::memcpy(b.data()+1,&displacement,4);return b;
}
#include "WideDamageSites.h"
}
void ApplyHooks() {
    static bool applied=false;if(applied)return;applied=true;
    auto patches=BuildPatches();
    for(const auto& p:patches) if(!VerifyForgeMsClientRegion(p.name,p.rva,p.expected.data(),p.expected.size())) {
        LogForgeMsClientMessage("WARNING: wide damage signature verification failed; upgrade skipped.");return;
    }
    // Entry signatures are generated from the same captured image as the patches.
    if(!VerifyForgeMsClientRegion("wide damage SendPacket entry",0x9637B,kSendSignature,sizeof(kSendSignature)) ||
       !VerifyForgeMsClientRegion("wide damage OnAttack entry",0x5803AB,kAttackSignature,sizeof(kAttackSignature))) return;
    if(!AttachHook(reinterpret_cast<void**>(&sendPacket),reinterpret_cast<void*>(&SendHook)) ||
       !AttachHook(reinterpret_cast<void**>(&onAttack),reinterpret_cast<void*>(&AttackHook))) {
        LogForgeMsClientMessage("WARNING: wide damage detour attach failed; numeric changes skipped.");return;
    }
    for(const auto& p:patches) if(!ApplyForgeMsClientRegionPatch(p.name,p.rva,p.expected.data(),p.replacement.data(),p.expected.size())) return;
    LogForgeMsClientMessage("Wide damage v1 applied: 64-bit melee/ranged/magic/summon/Meso Explosion hits and actual critical markers for all classes.");
}
}
