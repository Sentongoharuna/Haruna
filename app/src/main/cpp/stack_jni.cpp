#include <jni.h>
#include "stack.hpp"
namespace {
struct Elements {
    JNIEnv* env; jintArray arr; jint* p; int mode;
    Elements(JNIEnv* e,jintArray a,int m):env(e),arr(a),p(e->GetIntArrayElements(a,nullptr)),mode(m){}
    ~Elements(){if(p) env->ReleaseIntArrayElements(arr,p,mode);}
};
}
extern "C" JNIEXPORT jint JNICALL
Java_com_sentongoharuna_pulse_StackingPipeline_band(JNIEnv* e,jobject,jintArray reference,
    jintArray frame,jlong handle,jint w,jint h,jint from,jint rows,jint look) {
    if(!reference||!frame||!handle||w<16||h<16||from<0||rows<1||rows>h||from>h-rows||
       int64_t(w)*h>e->GetArrayLength(reference)||int64_t(w)*(look<0?h:rows)>e->GetArrayLength(frame))return -1;
    auto *acc=reinterpret_cast<std::vector<du::Sum>*>(handle);
    if(size_t(w)*rows!=acc->size())return -1;
    Elements a(e,reference,JNI_ABORT);
    if(!a.p)return -1;
    Elements b(e,frame,look<0?JNI_ABORT:0);
    if(!b.p)return -1;
    auto *x=reinterpret_cast<du::Pixel*>(a.p),*y=reinterpret_cast<du::Pixel*>(b.p);
    try {
        if(look<0)return du::merge(x,y,acc->data(),w,h,from,rows);
        du::render(x+from*w,acc->data(),y,w*rows,look);
        return 0;
    }catch(...){return -1;}
}
extern "C" JNIEXPORT jlong JNICALL
Java_com_sentongoharuna_pulse_StackingPipeline_allocate(JNIEnv*,jobject,jint n){
    try{return n>0?reinterpret_cast<jlong>(new std::vector<du::Sum>(n)):0;}catch(...){return 0;}
}
extern "C" JNIEXPORT void JNICALL
Java_com_sentongoharuna_pulse_StackingPipeline_release(JNIEnv*,jobject,jlong n){
    delete reinterpret_cast<std::vector<du::Sum>*>(n);
}
