#pragma once
#include <algorithm>
#include <array>
#include <cmath>
#include <cstdint>
#include <vector>

// All offsets refer to full-sized JPEG pixels. Only the search uses lower resolutions.
namespace du {
using Pixel = uint32_t;
inline int channel(Pixel p,int s) {return int(p>>s)&255;}
inline int y8(Pixel p) {return (77*channel(p,16)+150*channel(p,8)+29*channel(p,0)+128)>>8;}
struct Plane {
    int w,h;
    std::vector<uint8_t> p;
    Plane(int x,int y):w(x),h(y),p(size_t(x)*y){}
    int at(int x,int y)const{return p[size_t(y)*w+x];}
};
struct Pyramid {
    std::vector<Plane> level;
    Pyramid(const Pixel* src,int w,int h) {
        level.reserve(4);
        level.emplace_back(w,h);
        for(size_t i=0;i<level[0].p.size();++i)level[0].p[i]=y8(src[i]);
        for(int k=1;k<=3;++k) {
            const auto &a=level[k-1];
            level.emplace_back(a.w/2,a.h/2);
            auto &b=level[k];
            for(int j=0;j<b.h;j++) for(int i=0;i<b.w;i++)
                b.p[j*b.w+i]=(a.at(i*2,j*2)+a.at(i*2+1,j*2)+a.at(i*2,j*2+1)+a.at(i*2+1,j*2+1)+2)>>2;
        }
    }
};
struct Shift { int x=0,y=0; };
inline Shift align(const Pyramid &a,const Pyramid &b,int x,int y) {
    Shift s;
    for(int k=3;k>=0;--k) {
        const Plane &l=a.level[k], &r=b.level[k];
        const int radius=k==3?4:2;
        const int stride=std::max(1,4>>k), half=std::max(5,22>>k);
        const int cx=x>>k,cy=y>>k;
        const Shift initial{s.x*2,s.y*2};
        int best=100000000;
        for(int j=-radius;j<=radius;j++)for(int i=-radius;i<=radius;i++) {
            int dx=initial.x+i,dy=initial.y+j;
            int x0=std::max({cx-half,0,-dx}),y0=std::max({cy-half,0,-dy});
            int x1=std::min({cx+half,l.w,l.w-dx}),y1=std::min({cy+half,l.h,l.h-dy});
            if(x1-x0<half || y1-y0<half) continue;
            int sum=0,count=0;
            for(int v=y0;v<y1;v+=stride)for(int u=x0;u<x1;u+=stride) {
                sum+=std::min(42,std::abs(l.at(u,v)-r.at(u+dx,v+dy)));++count;
            }
            const int cost=sum*256/count+(std::abs(i)+std::abs(j))*26;
            if(cost<best){best=cost;s={dx,dy};}
        }
    }
    return s;
}
// Fixed reference, per-pixel sample counts and high precision sums are kept for one band.
// Prevent seams and ghosts by keeping the original across motion and occlusion boundaries.
struct Sum {uint16_t r,g,b,n;};
// Compare 2x2 averages across each axis. Registration can succeed on the
// background while one exposure smears fine lettering in the foreground.
// Accumulate signed agreement so an edge with reversed polarity also fails.
inline bool losesDetail(const Plane& a,const Plane& b,int x,int y,int width,int height,int delta) {
    if(width<8 || height<8)return false;
    int64_t energy[2]={},agreement[2]={};
    int samples=0;
    auto patch=[](const Plane& plane,int index) {
        const auto &p=plane.p;
        return int(p[index])+p[index+1]+p[index+plane.w]+p[index+plane.w+1];
    };
    for(int j=0;j+3<height;j+=2)for(int i=0;i+3<width;i+=2) {
        const int start=(y+j)*a.w+x+i;
        int r=patch(a,start),n=patch(b,start+delta);
        for(int axis=0;axis<2;axis++) {
            int offset=axis?2*a.w:2;
            int dr=patch(a,start+offset)-r;
            int dn=patch(b,start+offset+delta)-n;
            energy[axis]+=dr*dr;
            agreement[axis]+=dr*dn;
        }
        samples++;
    }
    for(int axis=0;axis<2;axis++)
        if(energy[axis]>int64_t(samples)*48*48 && agreement[axis]*100<energy[axis]*58)return true;
    return false;
}
inline int merge(const Pixel *ref,const Pixel *next,Sum *sums,int w,int h,int from,int rows) {
    const Pyramid a(ref,w,h),b(next,w,h);
    constexpr int tile=48;
    const int cols=(w+tile-1)/tile,lines=(rows+tile-1)/tile;
    std::vector<Shift> flow(cols*lines);
    for(int j=0;j<lines;j++)for(int i=0;i<cols;i++)
        flow[j*cols+i]=align(a,b,std::min(w-1,i*tile+tile/2),std::min(h-1,from+j*tile+tile/2));
    // Ignore spurious vectors on textureless or independently moving objects.
    auto median=[&](bool horizontal) {
        std::vector<int> values;
        for(auto q:flow) values.push_back(horizontal?q.x:q.y);
        auto mid=values.begin()+values.size()/2;
        std::nth_element(values.begin(),mid,values.end());
        return *mid;
    };
    const Shift global{median(true),median(false)};
    int accepted=0;
    for(int j=0;j<lines;j++)for(int i=0;i<cols;i++) {
        const auto d=flow[j*cols+i];
        if(std::max(std::abs(d.x-global.x),std::abs(d.y-global.y))>6)continue;
        int votes=0,neighbors=0;
        for(int v=std::max(0,j-1);v<=std::min(lines-1,j+1);v++)
            for(int u=std::max(0,i-1);u<=std::min(cols-1,i+1);u++) {
                if(v==j && u==i)continue;
                auto q=flow[v*cols+u];++neighbors;
                if(std::abs(d.x-q.x)+std::abs(d.y-q.y)<=3)++votes;
            }
        // An isolated motion vector is unreliable even if a patch happens to match.
        if(neighbors && !votes && (std::abs(d.x)+std::abs(d.y)>2))continue;
        for(int top=j*tile;top<std::min(rows,(j+1)*tile);top+=12)
        for(int left=i*tile;left<std::min(w,(i+1)*tile);left+=12) {
            const int bottom=std::min(rows,top+12),right=std::min(w,left+12);
            if(left+d.x<0||right+d.x>w||from+top+d.y<0||from+bottom+d.y>h)continue;
            int absError=0,signedError=0,outliers=0,edge=0;
            int count=(bottom-top)*(right-left);
            for(int y=top;y<bottom;y++)for(int x=left;x<right;x++) {
                int index=(from+y)*w+x;
                int v=a.level[0].p[index],delta=v-b.level[0].p[index+d.y*w+d.x];
                absError+=std::abs(delta);signedError+=delta;
                outliers+=std::abs(delta)>32;
                if(x>left)edge+=std::abs(v-a.level[0].p[index-1]);
            }
            if(absError>15*count || std::abs(signedError)>9*count || outliers*16>count)continue;
            if(losesDetail(a.level[0],b.level[0],left,from+top,right-left,bottom-top,d.y*w+d.x))continue;
            const int threshold=edge>18*count?16:32;
            for(int y=top;y<bottom;y++)for(int x=left;x<right;x++) {
                int index=(from+y)*w+x;
                Pixel p=ref[index],q=next[index+d.y*w+d.x];
                int delta=0;
                bool clipped=false;
                for(int c:{0,8,16}) {
                    int src=channel(p,c),candidate=channel(q,c);
                    // A blown channel cannot contribute fine highlight information.
                    if(candidate>=254 && src<250)clipped=true;
                    delta=std::max(delta,std::abs(src-candidate));
                }
                if(clipped)continue;
                // Downsampled gradients protect real edges without mistaking sensor noise for detail.
                // Do not use unsharp masking or synthesize contrast.
                const auto &low=a.level[1];
                const int u=std::clamp(x>>1,1,low.w-2),v=std::clamp((from+y)>>1,1,low.h-2);
                const int change=std::max(std::abs(low.at(u+1,v)-low.at(u-1,v)),
                                          std::abs(low.at(u,v+1)-low.at(u,v-1)));
                if(delta>=std::min(threshold,std::clamp(43-change,4,32)))continue;
                auto &o=sums[y*w+x];
                o.r+=channel(q,16);o.g+=channel(q,8);o.b+=channel(q,0);o.n++;accepted++;
            }
        }
    }
    return accepted;
}
inline int byte(double v){return std::clamp(int(v+0.5),0,255);}
inline Pixel tone(int r,int g,int b,int look) {
    // The inputs already have the lens ISP's display curve. Preserve black and white,
    // introduce a very small shadow lift, and never invent texture or sharpen edges.
    const double y=(77*r+150*g+29*b)/256.0;
    const double t=y/255.0;
    const double mapped=y+12.0*t*(1-t)*(1-t);
    const double chroma=look==1?1.10:look==2?0.86:1.0;
    auto map=[&](int c){return byte(mapped+(c-y)*chroma);};
    return 0xff000000u|(map(r)<<16)|(map(g)<<8)|map(b);
}
inline void render(const Pixel* ref,const Sum* sums,Pixel* dst,int n,int look) {
    for(int i=0;i<n;i++) {
        auto s=sums[i];int count=s.n+1;
        auto val=[&](int shift,int value){return (channel(ref[i],shift)+value+count/2)/count;};
        dst[i]=tone(val(16,s.r),val(8,s.g),val(0,s.b),look);
    }
}
}
