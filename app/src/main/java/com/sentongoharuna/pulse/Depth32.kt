package com.sentongoharuna.pulse

import android.graphics.*
import java.util.concurrent.Executors

/** Foreground confidence from periodic idle preview samples. Never writes to the recorder. */
internal class Depth32 {
    private val io=Executors.newSingleThreadExecutor()
    private var busy=false
    private var generation=0
    var radius=0
    var matte:Bitmap?=null;private set
    fun clear(){generation++;matte=null}
    fun shutdown(){clear();io.shutdownNow()}
    fun track(host:Cinema94,data:IntArray,w:Int,h:Int,changed:()->Unit){
        if(busy||radius==0||io.isShutdown)return
        busy=true
        val id=generation
        io.execute{
            val frame=Bitmap.createBitmap(data,w,h,Bitmap.Config.ARGB_8888)
            val mask=Vision32.mask(frame)
            frame.recycle()
            val result=if(mask!=null && mask.any{it>.6f})Bitmap.createBitmap(
                IntArray(w*h){Color.rgb((mask[it]*255).toInt().coerceIn(0,255),0,0)},w,h,Bitmap.Config.ARGB_8888) else null
            host.runOnUiThread{
                busy=false
                if(id==generation&&!host.isDestroyed){matte=result;changed()}
            }
        }
    }
    @androidx.annotation.RequiresApi(33)
    fun compose(effect:RenderEffect?,rect:RectF):RenderEffect?{
        val b=matte?:return effect
        if(radius==0||rect.width()<1||rect.height()<1)return effect
        val shader=RuntimeShader("""
            uniform shader frame;
            uniform shader mask;
            uniform float4 rect;
            uniform float radius;
            half4 main(float2 p){
                float2 uv=(p-rect.xy)*rect.zw;
                half4 src=frame.eval(p);
                half k=half(smoothstep(0.18,0.88,float(mask.eval(uv).r)));
                half4 blur=src*2.0;
                for(int i=0;i<8;i++){
                    float t=float(i)*0.78539816;
                    float2 d=float2(cos(t),sin(t))*radius;
                    blur+=frame.eval(p+d)+frame.eval(p+d*0.48);
                }
                return mix(blur/18.0,src,k);
            }
        """)
        shader.setFloatUniform("rect",rect.left,rect.top,b.width/rect.width(),b.height/rect.height())
        shader.setFloatUniform("radius",radius.toFloat())
        shader.setInputShader("mask",BitmapShader(b,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP).apply{setFilterMode(BitmapShader.FILTER_MODE_LINEAR)})
        val out=RenderEffect.createRuntimeShaderEffect(shader,"frame")
        return if(effect==null)out else RenderEffect.createChainEffect(out,effect)
    }
}
