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
