#pragma once
#include <array>
#include <cstdint>
#include <cstring>
#include <string>
namespace DailyCheckinProtocol {
constexpr int Days=28;
struct State {int currentDay=0,claimedMask=0;std::array<int,Days> iconId{};std::array<std::string,Days> tip{};bool ready=false;};
inline bool Decode(const unsigned char* data,unsigned int& offset,unsigned int length,State& state,int& claimed){
 if(!data||offset>length)return false;unsigned int cursor=offset;State next;auto read=[&](void* out,unsigned int count){if(count>length-cursor)return false;std::memcpy(out,data+cursor,count);cursor+=count;return true;};
 std::uint8_t day=0,just=0,count=0;std::uint32_t mask=0;if(!read(&day,1)||!read(&mask,4)||!read(&just,1)||!read(&count,1)||day>28||just>28||count!=28||(mask&0xF0000000u)!=0)return false;
 for(int& id:next.iconId)if(!read(&id,4)||id<1||id>100000000)return false;
 for(auto& text:next.tip){std::uint16_t bytes=0;if(!read(&bytes,2)||bytes>2048||bytes>length-cursor)return false;text.assign(reinterpret_cast<const char*>(data+cursor),bytes);cursor+=bytes;}
 if(cursor!=length)return false;next.currentDay=day;next.claimedMask=static_cast<int>(mask);next.ready=true;state=std::move(next);claimed=just;offset=cursor;return true;
}
}
