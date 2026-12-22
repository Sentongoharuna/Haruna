#include <jni.h>
#include <android/bitmap.h>
#include <algorithm>
#include <cmath>
#include <cstdint>
#include <vector>

namespace {
using u8=uint8_t;
struct Plane {
    u8 *p;
    int stride,w,h;
    bool valid;
    Plane(JNIEnv* env,jobject buffer,int row,int width,int height)
        :p(static_cast<u8*>(env->GetDirectBufferAddress(buffer))),stride(row),w(width),h(height),
        valid(p && width>0 && height>0 && width<=4096 && height<=4096 && row>=width &&
              env->GetDirectBufferCapacity(buffer)>=(int64_t)(height-1)*row+width){}
    int at(int x,int y) const {return p[y*stride+x];}
};
int offset(int x,int y,int w,int h,int rotation){
    switch(rotation){
        case 90:return x*h+(h-1-y);
        case 180:return (h-1-y)*w+w-1-x;
        case 270:return (w-1-x)*h+y;
        default:return y*w+x;
    }
}
u8 bounded(int v){return (u8)std::clamp(v,0,255);}
void soft(const Plane &src,std::vector<u8>& blurred){
    const int w=src.w,h=src.h,r=std::min(std::min(w,h)-1,std::max(3,std::min(w,h)/20)),span=2*r+1;
    std::vector<u8> temp(w*h);
    for(int y=0;y<h;y++){
        int sum=0;
        for(int i=-r;i<=r;i++)sum+=src.at(std::max(0,i),y);
        for(int x=0;x<w;x++){
            temp[y*w+x]=sum/span;
            sum+=src.at(std::min(w-1,x+r+1),y)-src.at(std::max(0,x-r),y);
        }
    }
    for(int x=0;x<w;x++){
        int sum=0;
        for(int i=-r;i<=r;i++)sum+=temp[std::max(0,i)*w+x];
        for(int y=0;y<h;y++){
            blurred[y*w+x]=sum/span;
            sum+=temp[std::min(h-1,y+r+1)*w+x]-temp[std::max(0,y-r)*w+x];
        }
    }
}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_com_sentongoharuna_pulse_Pixels78_rgba(JNIEnv* e,jobject,jobject bitmap,
    jobject yb,jint ys,jobject ub,jint us,jobject vb,jint vs,jint w,jint h,jint rot){
    if(w<2||h<2||w>4096||h>4096)return false;
    Plane y(e,yb,ys,w,h),u(e,ub,us,(w+1)/2,(h+1)/2),v(e,vb,vs,(w+1)/2,(h+1)/2);
    AndroidBitmapInfo info{};
    if(!y.valid||!u.valid||!v.valid||AndroidBitmap_getInfo(e,bitmap,&info)!=0||
       info.format!=ANDROID_BITMAP_FORMAT_RGBA_8888||info.width!=(uint32_t)((rot==90||rot==270)?h:w)||
       info.width*info.height!=(uint32_t)(w*h)||info.stride!=info.width*4)return false;
    void *dst=nullptr;
    if(AndroidBitmap_lockPixels(e,bitmap,&dst)!=0)return false;
    auto pixels=static_cast<u8*>(dst);
    for(int j=0;j<h;j++)for(int i=0;i<w;i++){
        int a=(y.at(i,j)-16)*298+128,b=u.at(i/2,j/2)-128,c=v.at(i/2,j/2)-128;
        u8 *d=pixels+4*offset(i,j,w,h,rot);
        d[0]=bounded((a+409*c)>>8);d[1]=bounded((a-100*b-208*c)>>8);d[2]=bounded((a+516*b)>>8);d[3]=255;
    }
    AndroidBitmap_unlockPixels(e,bitmap);return true;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_com_sentongoharuna_pulse_Pixels78_mix(JNIEnv* e,jobject,jobject input,jint row,
    jobject output,jint outRow,jint w,jint h,jint rot,jint channel,jint mode,
    jfloatArray mask,jint mw,jint mh){
    Plane src(e,input,row,w,h),dst(e,output,outRow,w,h);
    if(!src.valid||!dst.valid||mw<1||mh<1||mw>4096||mh>4096||e->GetArrayLength(mask)<mw*mh)return false;
    std::vector<u8> blurred(w*h);
    if(mode==1)soft(src,blurred);
    std::vector<float> weights(mw*mh);
    e->GetFloatArrayRegion(mask,0,mw*mh,weights.data());
    const int sw=(rot==90||rot==270)?h:w,sh=(rot==90||rot==270)?w:h;
    for(int y=0;y<h;y++)for(int x=0;x<w;x++){
        int idx=offset(x,y,w,h,rot),i=idx%sw,j=idx/sw;
        float a=weights[(j*mh/sh)*mw+i*mw/sw];
        a=std::isfinite(a)?std::clamp((a-.32f)*2.9f,0.f,1.f):0.f;
        int bg=blurred[y*w+x];
        if(mode>1){
            int shade=(i*25/sw)+(j*24/sh);
            if(mode==2)bg=channel==0?42+shade:channel==1?143:105;
            else bg=channel==0?193-shade:channel==1?101:147;
        }
        dst.p[y*outRow+x]=bounded((int)(a*src.at(x,y)+(1.f-a)*bg+.5f));
    }
    return true;
}
