#include <android/bitmap.h>
#include <jni.h>
#include <cstdint>
#include <algorithm>

// YUV_420_888 planes are individually strided and may be views of interleaved UV.
extern "C" JNIEXPORT jboolean JNICALL
Java_com_sentongoharuna_pulse_Planes50_transfer(JNIEnv *e,jobject,jobject image,
    jobject y,jobject u,jobject v,jint ly,jint lu,jint lv,jint su,jint sv,jboolean pack) {
    AndroidBitmapInfo inf{};
    if(AndroidBitmap_getInfo(e,image,&inf)!=0 || inf.format!=ANDROID_BITMAP_FORMAT_RGBA_8888)return false;
    const int w=inf.width,h=inf.height;
    if(w<2||h<2||w%2||h%2||ly<w||su<1||sv<1||lu<(w/2-1)*su+1||lv<(w/2-1)*sv+1)return false;
    auto plane=[&](jobject o,int rows,int cols,int stride,int step)->uint8_t*{
        if(e->GetDirectBufferCapacity(o)<int64_t(rows-1)*stride+(cols-1)*step+1)return nullptr;
        return static_cast<uint8_t*>(e->GetDirectBufferAddress(o));
    };
    auto Y=plane(y,h,w,ly,1),U=plane(u,h/2,w/2,lu,su),V=plane(v,h/2,w/2,lv,sv);
    if(!Y||!U||!V)return false;
    void* base=nullptr;
    if(AndroidBitmap_lockPixels(e,image,&base)!=0)return false;
    auto clamp=[](int c){return static_cast<uint8_t>(std::clamp(c,0,255));};
    for(int i=0;i<h;i+=2){
        for(int j=0;j<w;j+=2){
            auto& cb=U[(i/2)*lu+(j/2)*su];
            auto& cr=V[(i/2)*lv+(j/2)*sv];
            int red=0,green=0,blue=0;
            const int du=pack?0:int(cb)-128,dv=pack?0:int(cr)-128;
            for(int n=0;n<2;n++){
                auto *px=static_cast<uint8_t*>(base)+(i+n)*inf.stride+j*4;
                for(int m=0;m<2;m++,px+=4){
                    auto& l=Y[(i+n)*ly+j+m];
                    if(pack){
                        red+=px[0];green+=px[1];blue+=px[2];
                        l=clamp(((66*px[0]+129*px[1]+25*px[2]+128)>>8)+16);
                    }else{
                        int z=298*(int(l)-16)+128;
                        px[0]=clamp((z+409*dv)>>8);
                        px[1]=clamp((z-100*du-208*dv)>>8);
                        px[2]=clamp((z+516*du)>>8);
                        px[3]=255;
                    }
                }
            }
            if(pack){
                cb=clamp(128+((-38*red-74*green+112*blue+512)>>10));
                cr=clamp(128+((112*red-94*green-18*blue+512)>>10));
            }
        }
    }
    AndroidBitmap_unlockPixels(e,image);
    return true;
}

#include <cmath>
#include <vector>
// Small insets only. Smooth pointwise shadow curve preserves endpoints and
// a bounded luma high pass sharpens existing edges without changing geometry.
extern "C" JNIEXPORT jboolean JNICALL
Java_com_sentongoharuna_pulse_CloseUp51_develop(JNIEnv *e,jobject,jobject bitmap,jfloat strength,jboolean crisp){
    AndroidBitmapInfo info{};
    if(AndroidBitmap_getInfo(e,bitmap,&info)!=0 || info.format!=ANDROID_BITMAP_FORMAT_RGBA_8888 || info.width>512 || info.height>512)return false;
    const int w=info.width,h=info.height;
    std::vector<int> gray(w*h);
    void *mem=nullptr;
    if(AndroidBitmap_lockPixels(e,bitmap,&mem)!=0)return false;
    auto row=[&](int y){return static_cast<uint8_t*>(mem)+info.stride*y;};
    int curve[256];
    for(int i=0;i<256;++i)curve[i]=int(255*std::pow(i/255.f,1.f-.52f*std::clamp(strength,0.f,1.f))+.5f);
    for(int y=0;y<h;++y){
        auto p=row(y);
        for(int x=0;x<w;++x,p+=4)gray[y*w+x]=(54*p[0]+183*p[1]+19*p[2])>>8;
    }
    for(int y=0;y<h;++y){
        auto p=row(y);
        for(int x=0;x<w;++x,p+=4){
            const int i=y*w+x;
            int add=0;
            if(crisp && x && y && x+1<w && y+1<h){
                const int hi=4*gray[i]-gray[i-w]-gray[i+w]-gray[i-1]-gray[i+1];
                if(std::abs(hi)>12)add=std::clamp(hi/11,-9,9);
            }
            for(int k=0;k<3;++k)p[k]=static_cast<uint8_t>(std::clamp(curve[p[k]]+add,0,255));
        }
    }
    AndroidBitmap_unlockPixels(e,bitmap);
    return true;
}
