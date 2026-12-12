#include "pch.h"
#include "ExtendedScrollCount.h"
#include "wvs/exception.h"
#include <cstring>
#include <cstdio>

namespace ExtendedScrollCount {
FuseFn LegacyFuse = reinterpret_cast<FuseFn>(0x0047465D);
TearFn LegacyTear = reinterpret_cast<TearFn>(0x004E807A);

unsigned __cdecl Fuse(unsigned char* bytes,unsigned checksum) {
    if ((checksum & 0xFFFF0000) != Marker) return static_cast<unsigned char>(LegacyFuse(bytes,checksum));
    unsigned count=checksum & 0xFFFF;
    if(count>Maximum || bytes[0]!=(count & 255) || bytes[1]!=(count >> 8))throw ZException(5);
    return count;
}
unsigned __fastcall Tear(unsigned value,unsigned char* bytes) {
    if(value>Maximum)throw ZException(5);
    if(value<=255)return LegacyTear(static_cast<unsigned char>(value),bytes);
    // Keep the native six-byte field/copy layout. The marker cannot occur in a
    // legitimate legacy byte checksum (exhaustively checked in the Win32 test).
    bytes[0]=static_cast<unsigned char>(value);
    bytes[1]=static_cast<unsigned char>(value >> 8);
    return Marker | value;
}
__declspec(naked) void TearFromEax() {
    __asm {
        movzx ecx,ax
        jmp Tear
    }
}

std::vector<Edit> Edits(std::uintptr_t base) {
    std::vector<Edit> edits;
    auto raw=[&](unsigned address,std::initializer_list<unsigned char> before,std::initializer_list<unsigned char> after){edits.push_back({address-0x400000,before,after});};
    auto call=[&](unsigned address,std::initializer_list<unsigned char> before,std::uintptr_t target){
        std::uint32_t relative=static_cast<std::uint32_t>(target-(base+address-0x400000+5));
        std::vector<unsigned char> replacement{0xE8,0,0,0,0};std::memcpy(replacement.data()+1,&relative,4);
        edits.push_back({address-0x400000,before,replacement});
    };
        call(0x004E3718,{0xE8,0x40,0x0F,0xF9,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x004E39D2,{0xE8,0x86,0x0C,0xF9,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x004E982C,{0xE8,0x2C,0xAE,0xF8,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x004E983A,{0xE8,0x1E,0xAE,0xF8,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x007F6BEB,{0xE8,0x6D,0xDA,0xC7,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x008EC7C8,{0xE8,0x90,0x7E,0xB8,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x008EC86A,{0xE8,0xEE,0x7D,0xB8,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x008EC8AF,{0xE8,0xA9,0x7D,0xB8,0xFF},reinterpret_cast<std::uintptr_t>(&Fuse));
    call(0x004E3724,{0xE8,0x51,0x49,0x00,0x00},reinterpret_cast<std::uintptr_t>(&TearFromEax));
    call(0x007F6BF7,{0xE8,0x7E,0x14,0xCF,0xFF},reinterpret_cast<std::uintptr_t>(&TearFromEax));
    call(0x004E3C6D,{0xE8,0x08,0x44,0x00,0x00},reinterpret_cast<std::uintptr_t>(&TearFromEax));
    call(0x004E3C63,{0xE8,0x8B,0x29,0xF2,0xFF},base + 0x2470C);
    call(0x004E39E1,{0xE8,0x63,0x2B,0xF2,0xFF},base + 0x27F74);
    raw(0x004E39D9,{0x88,0x45,0x08},{0x89,0x45,0x08});
    raw(0x004E9834,{0x8A,0xD8},{0x8B,0xD8});
    raw(0x004E9842,{0x3A,0xD8},{0x3B,0xD8});
    raw(0x008EC7CE,{0x84,0xC0},{0x85,0xC0});
    raw(0x008EC871,{0x8A,0xD8},{0x8B,0xD8});
    raw(0x008EC88A,{0x33,0xC9},{0x8B,0xCB});
    raw(0x008EC88C,{0x8A,0xCB},{0x90,0x90});
    raw(0x008EC8B6,{0x8A,0xD8},{0x8B,0xD8});
    raw(0x008EC8D2,{0x33,0xC9},{0x8B,0xCB});
    raw(0x008EC8D4,{0x8A,0xCB},{0x90,0x90});
    return edits;
}
bool ApplyBuffer(unsigned char* base,std::size_t length,bool write) {
    auto edits=Edits(reinterpret_cast<std::uintptr_t>(base));
    for(const auto& edit:edits){if(edit.rva>length || edit.before.size()>length-edit.rva)return false;
        if(std::memcmp(base+edit.rva,edit.before.data(),edit.before.size()) && std::memcmp(base+edit.rva,edit.after.data(),edit.after.size()))return false;}
    if(write)for(const auto& edit:edits)std::memcpy(base+edit.rva,edit.after.data(),edit.after.size());
    return true;
}
static void Log(const char* message) {
    OutputDebugStringA(message);
    wchar_t path[MAX_PATH]{};DWORD n=GetModuleFileNameW(nullptr,path,MAX_PATH);if(!n||n>=MAX_PATH)return;
    auto name=wcsrchr(path,L'\\');if(!name||FAILED(StringCchCopyW(name+1,MAX_PATH-(name+1-path),L"ForgeMSScrollCount.log")))return;
    HANDLE f=CreateFileW(path,FILE_APPEND_DATA,FILE_SHARE_READ|FILE_SHARE_WRITE,nullptr,OPEN_ALWAYS,FILE_ATTRIBUTE_NORMAL,nullptr);
    if(f==INVALID_HANDLE_VALUE)return;DWORD written;WriteFile(f,message,static_cast<DWORD>(std::strlen(message)),&written,nullptr);CloseHandle(f);
}
bool Apply() {
    auto base=reinterpret_cast<unsigned char*>(GetModuleHandleW(nullptr));
    auto dos=reinterpret_cast<IMAGE_DOS_HEADER*>(base);if(dos->e_magic!=IMAGE_DOS_SIGNATURE)return false;
    auto pe=reinterpret_cast<IMAGE_NT_HEADERS32*>(base+dos->e_lfanew);
    if(pe->FileHeader.Machine!=IMAGE_FILE_MACHINE_I386||pe->FileHeader.TimeDateStamp!=0x4B7C15C9||!ApplyBuffer(base,pe->OptionalHeader.SizeOfImage,false)){
        Log("Extended scroll count upgrade skipped: unsupported image/signature.\r\n");return false;
    }
    auto edits=Edits(reinterpret_cast<std::uintptr_t>(base));unsigned first=~0u,last=0;
    for(const auto& e:edits){first=(std::min)(first,e.rva);last=(std::max)(last,e.rva+static_cast<unsigned>(e.after.size()));}
    DWORD previous;if(!VirtualProtect(base+first,last-first,PAGE_EXECUTE_READWRITE,&previous))return false;
    bool ok=ApplyBuffer(base,pe->OptionalHeader.SizeOfImage,true);
    FlushInstructionCache(GetCurrentProcess(),base+first,last-first);DWORD ignored;VirtualProtect(base+first,last-first,previous,&ignored);
    Log(ok?"Extended scroll count v1 applied: +0..9999, 16-bit item packets, clone/equality/title support.\r\n":"Extended scroll count upgrade failed.\r\n");return ok;
}
}
