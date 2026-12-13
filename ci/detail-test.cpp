#include "../app/src/main/cpp/stack.hpp"
#include <cassert>
#include <cstdio>
using namespace du;
static Pixel gray(int v){return 0xff000000u | unsigned(v)*0x10101u;}
int main(){
    // A stationary low-contrast label with a moving soft copy. Both share
    // the same large-scale illumination and registration marks.
    constexpr int w=480,h=384;
    std::vector<Pixel> ref(w*h),smear(w*h),out(w*h);
    std::vector<Sum> sum(w*h);
    for(int direction:{0,1}){
        std::fill(sum.begin(),sum.end(),Sum{});
        for(int y=0;y<h;++y)for(int x=0;x<w;++x){
            int i=y*w+x;
            const double a=direction?x:y;
            const int base=120+int(18*std::sin(.052*x+.033*y)+14*std::sin(.073*y)+7*std::cos(.108*x));
            ref[i]=gray(base+int(std::round(16*std::sin(a*.785398163))));
            smear[i]=gray(base+int(std::round(3*std::sin(a*.785398163))));
        }
        int accepted=merge(ref.data(),smear.data(),sum.data(),w,h,0,h);
        for(auto &s:sum){s.r*=5;s.g*=5;s.b*=5;s.n*=5;}
        render(ref.data(),sum.data(),out.data(),w*h,0);
        double before=0,after=0;
        for(int y=24;y<h-24;y++)for(int x=24;x<w-24;x++){
            double weight=std::sin((direction?x:y)*.785398163);
            int i=y*w+x;
            before+=weight*y8(ref[i]);after+=weight*y8(out[i]);
        }
        std::printf("Label axis %d, reference contrast retained %.2f%%, accepted %d\n",direction,100*after/before,accepted);
        assert(after/before>.95 && after/before<1.05);
    }
    std::fill(sum.begin(),sum.end(),Sum{});
    for(int y=0;y<h;++y)for(int x=0;x<w;++x){
        int v=244+(x/5+y/7)%6;
        ref[y*w+x]=gray(v);smear[y*w+x]=gray(255);
    }
    int clipped=merge(ref.data(),smear.data(),sum.data(),w,h,0,h);
    std::printf("Clipped white samples accepted over highlight texture %d\n",clipped);
    assert(!clipped);
    std::fill(sum.begin(),sum.end(),Sum{});
    int same=merge(ref.data(),ref.data(),sum.data(),w,h,0,h);
    std::printf("Matching bright texture accepted %.2f%%\n",100.*same/(w*h));
    assert(same>.92*w*h);
}
