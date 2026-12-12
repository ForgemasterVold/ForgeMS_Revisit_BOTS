#pragma once
#include <algorithm>
#include <cmath>
#include <limits>
namespace MagicRangeModel {
inline int Display(double value){if(!std::isfinite(value)||value>=double((std::numeric_limits<int>::max)()))return (std::numeric_limits<int>::max)();return value>0?static_cast<int>(value):0;}
inline bool Calculate(int job,int intelligence,double magic,int& low,int& high){if((job%1000)/100!=2)return false;double i=(std::max)(0,intelligence),m=(std::max)(0.0,magic);low=Display((m*m/1000.0)/30.0+i/200.0);high=Display((m*m/1000.0+m)/30.0+i/200.0);return true;}
}
