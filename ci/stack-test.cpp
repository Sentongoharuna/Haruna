#include "../app/src/main/cpp/stack.hpp"
#include <random>
#include <cstdio>
#include <cassert>
using namespace du;
int main() {
    const int w=576,h=432;
    for(int n:{6,12}){
        const int base=n==6?145:44;
        std::mt19937 gen(43);
        std::normal_distribution<> noise(0,n==6?4:9);
        auto gray=[](int v){return 0xff000000u|unsigned(std::clamp(v,0,255))*0x10101u;};
        std::vector<Pixel> ref(w*h),truth(w*h),next(w*h),out(w*h);
        std::vector<Sum> acc(w*h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++) {
            int i=y*w+x;
            const int v=base+int(19*sin(.055*x+.031*y)+12*sin(.18*y)+8*cos(.27*x))+(x%105<4?72:0);
            truth[i]=gray(v);ref[i]=gray(v+int(std::round(noise(gen))));
        }
        for(int f=1;f<n;f++){
            int dx=f%2==0?7:-10,dy=3*(f%3)-3;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                int v=channel(truth[std::clamp(y-dy,0,h-1)*w+std::clamp(x-dx,0,w-1)],0);
                next[y*w+x]=gray((x>=200&&x<265&&y>=150&&y<240)?255:v+int(std::round(noise(gen))));
            }
            int ok=merge(ref.data(),next.data(),acc.data(),w,h,0,h);
            assert(ok>w*h/3);
        }
        render(ref.data(),acc.data(),out.data(),w*h,0);
        double before=0,after=0,edges=0,original=0,source=0;int kept=0,count=0;
        for(int y=20;y<h-20;y++) for(int x=20;x<w-20;x++) {
            int i=y*w+x;
            int a=channel(ref[i],0),b=channel(out[i],0),v=channel(truth[i],0);
            if(x>218&&x<248&&y>170&&y<216){assert(b==channel(tone(a,a,a,0),0));kept++;}
            if(x>=160&&x<300&&y>=110&&y<280)continue;
            if(x%105==0){edges+=b-channel(out[i-1],0);original+=a-channel(ref[i-1],0);source+=v-channel(truth[i-1],0);}
            before+=(a-v)*(a-v);after+=(b-v)*(b-v);count++;
        }
        printf("%d frames, reference RMSE %.3f, stack RMSE %.3f, step contrast vs target %.2f%% -> %.2f%%, motion pixels held %d\n",n,sqrt(before/count),sqrt(after/count),100*original/source,100*edges/source,kept);
        assert(after<before*.85);assert(edges>source*.92);
        assert(tone(0,0,0,0)==0xff000000u && tone(255,255,255,0)==0xffffffffu);
    }
}
