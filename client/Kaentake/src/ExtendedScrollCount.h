#pragma once
#include <cstdint>
#include <vector>

namespace ExtendedScrollCount {
constexpr unsigned Maximum = 9999;
constexpr std::uint32_t Marker = 0xF1830000;
struct Edit { unsigned rva; std::vector<unsigned char> before,after; };
using FuseFn = unsigned(__cdecl*)(unsigned char*,unsigned);
using TearFn = unsigned(__fastcall*)(unsigned char,unsigned char*);
extern FuseFn LegacyFuse;
extern TearFn LegacyTear;
unsigned __cdecl Fuse(unsigned char* bytes,unsigned checksum);
unsigned __fastcall Tear(unsigned value,unsigned char* bytes);
void TearFromEax();
std::vector<Edit> Edits(std::uintptr_t base);
bool ApplyBuffer(unsigned char* base,std::size_t length,bool write);
bool Apply();
}
