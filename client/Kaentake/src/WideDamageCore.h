#pragma once
#include <array>
#include <cstdint>
#include <cmath>
#include <limits>
#include <vector>
#include <string>
#include <mutex>
#include <algorithm>

namespace WideDamage {
constexpr std::uint32_t kMagic=0x314D4446;
constexpr std::uint32_t kProxyMax=0x5fffffff;
constexpr std::uint32_t kTokenBase=0x60000000;
constexpr std::uint64_t kMaximum=0x7fffffffffffffffULL;
struct Line {std::uint64_t damage;bool critical;};
struct Entry {std::uint16_t offset;Line line;};
inline std::uint32_t Legacy(Line line) {
    return static_cast<std::uint32_t>((std::min)(line.damage,std::uint64_t(kProxyMax))) | (line.critical?0x80000000u:0);
}
class Numbers {
    struct Slot {std::uint32_t token=0;std::uint64_t damage=0;};
    std::array<Slot,65536> slots{};
    std::uint32_t sequence=0;
    std::mutex mutex;
public:
    std::uint32_t Store(std::uint64_t value) {
        value=(std::min)(value,kMaximum);
        if(value<kTokenBase) return static_cast<std::uint32_t>(value);
        std::lock_guard<std::mutex> lock(mutex);
        std::uint32_t token=kTokenBase+(sequence++%0x1fffffffu);
        slots[token%slots.size()]={token,value};return token;
    }
    std::uint32_t Calculate(double value) {
        if(!std::isfinite(value) || value<=0) return 0;
        return Store(value>=9223372036854775808.0?kMaximum:static_cast<std::uint64_t>(value));
    }
    std::uint64_t Resolve(std::uint32_t token) {
        if(token<kTokenBase) return token;
        std::lock_guard<std::mutex> lock(mutex);
        const auto& slot=slots[token%slots.size()];
        return slot.token==token?slot.damage:token;
    }
};
inline void Put(std::vector<unsigned char>& bytes,std::uint64_t value,int count) {
    for(int i=0;i<count;i++) bytes.push_back(static_cast<unsigned char>(value>>(8*i)));
}
inline std::uint64_t Get(const unsigned char* p,int count) {
    std::uint64_t n=0;for(int i=0;i<count;i++) n|=std::uint64_t(p[i])<<(8*i);return n;
}
inline std::vector<unsigned char> Trailer(std::uint32_t legacyLength,const std::vector<Entry>& lines) {
    std::vector<unsigned char> b;
    if(lines.empty() || lines.size()>225 || legacyLength>65535) return b;
    Put(b,kMagic,4);Put(b,1,2);Put(b,lines.size(),2);Put(b,legacyLength,4);
    for(auto e:lines) {
        if(e.offset<2 || std::uint32_t(e.offset)+4>legacyLength || e.line.damage>kMaximum) return {};
        Put(b,e.offset,2);Put(b,e.line.damage,8);Put(b,e.line.critical?1:0,1);
    }
    auto size=b.size();Put(b,size,4);Put(b,kMagic,4);return b;
}
struct Context {
    std::vector<Entry> lines;
    std::size_t bias=0;
    bool Parse(const unsigned char* data,std::size_t length) {
        lines.clear();bias=0;
        if(length<20 || Get(data+length-4,4)!=kMagic) return false;
        auto size=Get(data+length-8,4);
        if(size<12 || size>12+225*11 || size+8>length) return false;
        auto begin=length-size-8;
        if(Get(data+begin,4)!=kMagic || Get(data+begin+4,2)!=1) return false;
        auto count=Get(data+begin+6,2),legacy=Get(data+begin+8,4);
        if(!count || count>225 || size!=12+count*11 || legacy>begin || legacy<2) return false;
        bias=static_cast<std::size_t>(begin)-static_cast<std::size_t>(legacy);
        std::vector<Entry> parsed;
        for(std::size_t i=0;i<count;i++) {
            auto p=data+begin+12+i*11;
            Entry e{static_cast<std::uint16_t>(Get(p,2)),{Get(p+2,8),p[10]!=0}};
            if(e.offset<2 || e.offset+4>legacy || p[10]>1 || e.line.damage>kMaximum) return false;
            for(auto old:parsed) if(old.offset==e.offset) return false;
            if(Get(data+bias+e.offset,4)!=Legacy(e.line)) return false;
            parsed.push_back(e);
        }
        lines=std::move(parsed);return true;
    }
    const Line* Find(std::size_t absolute) const {
        for(const auto& e:lines) if(absolute==bias+e.offset) return &e.line;
        return nullptr;
    }
};
}
