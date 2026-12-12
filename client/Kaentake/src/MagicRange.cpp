#include "pch.h"
#include "constants.h"
#include "forgems.h"
#include "hook.h"
#include "wvs/wnd.h"
#include "wvs/util.h"
#include "ztl/ztl.h"
#include <intrin.h>
#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <fstream>

namespace {
double capturedPrevious=0,capturedCurrent=0,rangeLow=0,rangeHigh=0;
int captures=0;
auto get_basic_font=reinterpret_cast<IWzFontPtr*(__cdecl*)(IWzFontPtr*,int)>(0x0098A707);
DWORD nativeConvert=0x00A62018;
__declspec(naked) void CaptureRange(){__asm{
 pushfd
 push eax
 mov eax,dword ptr [capturedCurrent]
 mov dword ptr [capturedPrevious],eax
 mov eax,dword ptr [capturedCurrent+4]
 mov dword ptr [capturedPrevious+4],eax
 fst qword ptr [capturedCurrent]
 inc dword ptr [captures]
 pop eax
 popfd
 jmp dword ptr [nativeConvert]
}}
int Fuse(const char* base,unsigned offset){const unsigned* p=reinterpret_cast<const unsigned*>(base+offset);return static_cast<int>(p[0]^_rotl(p[1],5));}
struct Values{int job=0,intelligence=0,critRate=0,critDamage=100;double magic=0,magicLow=0,magicHigh=0;};
bool Read(Values& v){
 __try{
  auto context=*reinterpret_cast<char**>(0x00BE7918);if(!context)return false;
  v.job=Fuse(context+0x20BC,0x18);v.intelligence=(std::max)(0,Fuse(context+0x20BC,0x3C));
  v.magic=(std::max)(0.0,double(Fuse(context+0x2134,0x60))+double(Fuse(context+0x2134,0x6C)));
  v.magicLow=(v.magic*v.magic/1000.0)/30.0+v.intelligence/200.0;
  v.magicHigh=(v.magic*v.magic/1000.0+v.magic)/30.0+v.intelligence/200.0;
  void* reference[2]={};auto result=reinterpret_cast<void*(__thiscall*)(void*,void*)>(0x00425D0B)(context,reference);
  auto character=*reinterpret_cast<void**>(static_cast<char*>(result)+4);
  auto weapon=*reinterpret_cast<char**>(context+0x312C);int weaponId=weapon?reinterpret_cast<int(__thiscall*)(void*)>(0x0042873D)(weapon+0xC):0;
  int damage=0;if(character)reinterpret_cast<int(__cdecl*)(void*,int,int,int*,int*)>(0x00765095)(character,weaponId,1,&v.critRate,&damage);
  reinterpret_cast<void(__thiscall*)(void*)>(0x004289B7)(reference);
  int sharp=Fuse(context+0x2134,0x5DC);if(sharp>0){v.critRate+=(std::min)(100,sharp>>8);damage=damage>0?damage+(sharp&255):100+(sharp&255);}
  v.critRate=(std::max)(0,(std::min)(100,v.critRate));v.critDamage=damage>0?damage:100;return true;
 }__except(EXCEPTION_EXECUTE_HANDLER){return false;}
}
void Number(double value,char* out,size_t size){if(!std::isfinite(value)||value<0)value=0;_snprintf_s(out,size,_TRUNCATE,"%.0f",std::floor(value));}
void Compact(double value,char* out,size_t size){const char* unit="";if(value>=1e12){value/=1e12;unit="T";}else if(value>=1e9){value/=1e9;unit="B";}else if(value>=1e6){value/=1e6;unit="M";}else if(value>=1e4){value/=1e3;unit="K";}if(*unit)_snprintf_s(out,size,_TRUNCATE,"%.2f%s",value,unit);else Number(value,out,size);}
void __cdecl FormatRange(ZXString<char>* output,const char* format,int low,int high){
 rangeLow=captures>=2?(std::max)(0.0,capturedPrevious):double((std::max)(0,low));rangeHigh=captures>=1?(std::max)(rangeLow,capturedCurrent):double((std::max)(0,high));
 Values v;if(Read(v)&&(v.job%1000)/100==2){rangeLow=v.magicLow;rangeHigh=v.magicHigh;}
 char a[32],b[32];Number(rangeLow,a,sizeof(a));Number(rangeHigh,b,sizeof(b));
 reinterpret_cast<void(__cdecl*)(ZXString<char>*,const char*,...)>(0x00445B4B)(output,"%s ~ %s",a,b);
}
using DrawFn=void(__thiscall*)(CWnd*,const RECT*);
DrawFn nativeDraw=reinterpret_cast<DrawFn>(0x008C2870);
void DrawExtras(CWnd* window,const Values* values,double,double){
 try{
  auto canvas=window->GetCanvas();if(!canvas||!values)return;
  IWzFontPtr font;get_basic_font(std::addressof(font),25);if(!font)return;
  const auto& v=*values;char number[48];
  _snprintf_s(number,sizeof(number),_TRUNCATE,"%d%%",v.critRate);canvas->DrawTextA(79,173,number,font);
  _snprintf_s(number,sizeof(number),_TRUNCATE,"%d%%",v.critDamage);canvas->DrawTextA(79,191,number,font);
  Number(v.magicLow,number,sizeof(number));canvas->DrawTextA(79,209,number,font);
  Number(v.magicHigh,number,sizeof(number));canvas->DrawTextA(79,227,number,font);
 }catch(...){LogForgeMsClientMessage("Extended native stats could not draw this frame");}
}
void __fastcall DrawDetail(CWnd* window,void*,const RECT* rect){captures=0;rangeLow=rangeHigh=0;nativeDraw(window,rect);Values v;DrawExtras(window,Read(v)?&v:nullptr,rangeLow,rangeHigh);}
void Branch(unsigned address,void* target,unsigned char(&bytes)[5]){bytes[0]=0xE8;int offset=int(reinterpret_cast<uintptr_t>(target)-(address+5));std::memcpy(bytes+1,&offset,4);}
bool PatchCall(unsigned address,const unsigned char* expected,void* target){unsigned char replacement[5];Branch(address,target,replacement);return ApplyForgeMsClientRegionPatch("combat stats call",address-0x400000,expected,replacement,5);}
#include "StatsRangeSites.h"
}
extern "C" __declspec(dllexport) int __cdecl ForgeStatsPanelSmoke(){
 class Probe:public CWnd{public:CRTTI rtti{reinterpret_cast<const CRTTI*>(0x00BF1608)};const CRTTI* GetRTTI()const override{return &rtti;}int IsKindOf(const CRTTI* p)const override{return rtti.IsKindOf(p);}Probe(){CWnd::CreateWnd(this,8,8,360,275,10,1,nullptr,0);}void Draw(const RECT* r)override{CWnd::Draw(r);auto canvas=GetCanvas();IWzCanvasPtr background=get_unknown(get_rm()->GetObjectA(L"UI/UIWindow.img/Stat/backgrnd2"));if(background)canvas->Copy(0,0,background);IWzFontPtr font;get_basic_font(std::addressof(font),27);canvas->DrawTextA(79,11,"3200000000 ~ 10000000000",font);Values v;v.critRate=75;v.critDamage=250;v.magic=20000000;v.intelligence=500000;v.magicLow=(v.magic*v.magic/1000)/30+v.intelligence/200.0;v.magicHigh=(v.magic*v.magic/1000+v.magic)/30+v.intelligence/200.0;DrawExtras(this,&v,3200000000.0,10000000000.0);}};
 char number[40];Number(10000000000.0,number,sizeof(number));if(std::strcmp(number,"10000000000"))return 0;
 for(int i=0;i<5;i++){auto window=new Probe();window->Draw(nullptr);if(i==0){auto canvas=window->GetCanvas();BITMAPFILEHEADER file{};BITMAPINFOHEADER info{};file.bfType=0x4D42;file.bfOffBits=sizeof(file)+sizeof(info);file.bfSize=file.bfOffBits+360*275*4;info.biSize=sizeof(info);info.biWidth=360;info.biHeight=-275;info.biPlanes=1;info.biBitCount=32;std::ofstream out("combat-stats-native.bmp",std::ios::binary);out.write(reinterpret_cast<char*>(&file),sizeof(file));out.write(reinterpret_cast<char*>(&info),sizeof(info));for(int y=0;y<275;y++)for(int x=0;x<360;x++){auto pixel=canvas->Getpixel(x,y);out.write(reinterpret_cast<char*>(&pixel),4);}}
  window->Destroy();delete window;
 }
 return 5;
}
void AttachMagicRangeMod(){
 const unsigned char drawSignature[]={0xB8,0xE8,0x02,0xAD,0x00,0xE8,0x1E,0xE3,0x19,0x00};
 if(!VerifyForgeMsClientRegion("combat stats native Draw",0x4C2870,drawSignature,sizeof(drawSignature)))return;
 for(const auto& site:rangeSites)if(!VerifyForgeMsClientRegion("uncapped range conversion",site.address-0x400000,site.bytes,5))return;
 const unsigned char widthBefore[]={0xB1,0,0,0},widthAfter[]={0x68,0x01,0,0};
 const unsigned char heightBefore[]={0xCB,0,0,0},heightAfter[]={0x13,0x01,0,0};
 const unsigned char formatter[]={0xE8,0xE7,0x27,0xB8,0xFF};
 if(!VerifyForgeMsClientRegion("combat stats formatter",0x4C335F,formatter,5)||!VerifyForgeMsClientRegion("combat stats width",0x4C510B,widthBefore,4)||!VerifyForgeMsClientRegion("combat stats height",0x4C5106,heightBefore,4))return;
 if(!AttachHook(reinterpret_cast<void**>(&nativeDraw),reinterpret_cast<void*>(&DrawDetail)))return;
 for(const auto& site:rangeSites)if(!PatchCall(site.address,site.bytes,reinterpret_cast<void*>(&CaptureRange)))return;
 PatchCall(0x008C335F,formatter,reinterpret_cast<void*>(&FormatRange));
 ApplyForgeMsClientRegionPatch("combat stats width 360",0x4C510B,widthBefore,widthAfter,4);
 ApplyForgeMsClientRegionPatch("combat stats height 275",0x4C5106,heightBefore,heightAfter,4);
 LogForgeMsClientMessage("Combat stats panel installed: crit rate/damage, uncapped RANGE, magic attack/range, 360x275 original UI extension.");
}
