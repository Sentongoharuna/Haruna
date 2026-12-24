package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import kotlin.math.*

/** Finish only controls owned by DU. Video, photo, swatch and camera pixel buffers are never inputs. */
internal object Finish09 {
    private val sizes=java.util.WeakHashMap<TextView,Pair<Float,Float>>()
    fun type(v:TextView) {
        val c=v.context
        if(!Glass93.on(c))return
        v.fontFeatureSettings="tnum"
        val factor=listOf(1f,1.12f,1.24f)[Glass93.get(c,"type")]
        val old=sizes[v]
        val base=if(old!=null && abs(old.second-v.textSize)<.01f)old.first else v.textSize
        val next=base*factor
        if(abs(next-v.textSize)>.01f)v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,next)
        sizes[v]=base to next
        if(c.resources.configuration.fontScale>1.15f||factor>1f)v.includeFontPadding=true
    }
    fun action(v:TextView,active:Boolean=false){
        val c=v.context
        if(!Glass93.on(c))return
        if(v.fontFeatureSettings!="tnum")type(v)
        v.backgroundTintList=null
        v.background=Glass93.action(c,active)
        v.setTextColor(if(active)Glass93.ink(c).accent else Glass93.ink(c).text)
        v.minimumHeight=max(v.minimumHeight,c.dp76(48))
        v.isFocusable=true
        v.isHapticFeedbackEnabled=Glass93.get(c,"touch")!=2
        WorkflowTouch.bind(v,WorkflowTouch.Group.ACTIONS)
        Finish11.action(v,active)
    }
    fun header(v:TextView,a:Activity,name:String){
        GlassIsland93.attach(v,a,name)
        v.isFocusable=true
        v.contentDescription="$name. Open DU Island. Hold for appearance."
        type(v)
        Finish11.action(v)
        val d=Symbol(a,Finish11.category(name))
        val size=a.dp76(listOf(24,30,20)[Glass93.get(a,"icons")])
        d.setBounds(0,0,size,size)
        v.setCompoundDrawablesRelative(d,null,null,null)
        v.compoundDrawablePadding=a.dp76(8)
    }
    private class Symbol(val c:Context,val name:String):Drawable(){
        private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Glass93.ink(c,dark=false).accent;style=Paint.Style.STROKE;strokeWidth=1.6f;strokeCap=Paint.Cap.ROUND}
        override fun draw(canvas:Canvas){
            canvas.save()
            canvas.translate(bounds.left.toFloat(),bounds.top.toFloat())
            canvas.scale(bounds.width()/24f,bounds.height()/24f)
            when(name){
                "Sound"->for(i in 0..4){
                    val h=listOf(3f,7f,10f,5f,2f)[i]
                    canvas.drawLine(4f+i*4,12-h,4f+i*4,12+h,pen)
                }
                "Settings"->for(i in 0..2){
                    val y=5f+i*7
                    canvas.drawLine(2f,y,22f,y,pen)
                    canvas.drawCircle(if(i==1)16f else 8f,y,2.5f,pen)
                }
                "Phone"->{for(y in 0..3)for(x in 0..2)if(y<3||x==1)canvas.drawCircle(6f+x*6,4f+y*5,1.1f,pen)}
                "Messages"->{
                    canvas.drawRoundRect(2f,3f,22f,18f,5f,5f,pen)
                    canvas.drawLine(7f,18f,6f,22f,pen);canvas.drawLine(6f,22f,12f,18f,pen)
                    for(x in listOf(7f,12f,17f))canvas.drawCircle(x,10f,.8f,pen)
                }
                "Gallery"->{
                    canvas.drawRoundRect(2f,4f,22f,20f,3f,3f,pen)
                    canvas.drawCircle(8f,9f,2f,pen)
                    canvas.drawLine(4f,18f,15f,10f,pen);canvas.drawLine(15f,10f,21f,17f,pen)
                }
                "Colour studio"->{for((x,y) in listOf(12f to 8f,8f to 15f,16f to 15f))canvas.drawCircle(x,y,5f,pen)}
                "Timeline"->{for(i in 0..2)canvas.drawRoundRect(3f+i*3,4f+i*6,15f+i*3,7f+i*6,1f,1f,pen);canvas.drawLine(11f,2f,11f,22f,pen)}
                "Live broadcast"->{canvas.drawCircle(12f,12f,2f,pen);for(r in listOf(6f,10f))for(start in listOf(-48f,132f))
                    canvas.drawArc(12-r,12-r,12+r,12+r,start,96f,false,pen)}
                "Delivery queue"->{canvas.drawLine(12f,3f,12f,15f,pen);for(x in listOf(6f,18f))canvas.drawLine(12f,3f,x,9f,pen)
                    canvas.drawRoundRect(3f,17f,21f,21f,2f,2f,pen)}
                "Live Cut Director"->{for(x in listOf(3f,13f))for(y in listOf(4f,13f))canvas.drawRoundRect(x,y,x+8,y+7,2f,2f,pen)}
                else->{canvas.drawRoundRect(2f,5f,22f,19f,4f,4f,pen);canvas.drawCircle(12f,12f,4f,pen)}
            }
            canvas.restore()
        }
        override fun setAlpha(a:Int){pen.alpha=a}
        override fun setColorFilter(f:ColorFilter?){pen.colorFilter=f}
        @Deprecated("Android compatibility") override fun getOpacity()=PixelFormat.TRANSLUCENT
    }
    // Refract a generated colour field at the Island edge without taking a screenshot or sampling private content.
    fun island(c:Activity,host:View):Drawable{
        val base=Finish11.surface(c,radius=28)
        if(Build.VERSION.SDK_INT<33||Glass93.budget(c)==2||Glass93.get(c,"opacity")==2||
            Glass93.get(c,"contrast")==1||Glass93.get(c,"light")==2)return base
        return runCatching{LayerDrawable(arrayOf(base,Lens(Glass93.ink(c,dark=false).accent,c.dp76(28).toFloat(),Finish11.backdrop(c,host))))}.getOrDefault(base)
    }
    @androidx.annotation.RequiresApi(33)
    private class Lens(colour:Int,val radius:Float,back:Bitmap):Drawable(){
        val shader=RuntimeShader("""
            uniform shader panels;
            uniform float2 size;
            uniform float3 tint;
            uniform float radius;
            half4 main(float2 p) {
                float2 d = abs(p-size*.5) - (size*.5-radius);
                float edge=radius-length(max(d,float2(0.))) - min(max(d.x,d.y),0.);
                float rim=1.-smoothstep(0.,radius,edge);
                float2 uv=(p-size*.5)/size;
                float2 ray=uv*(1.-rim*rim*.26);
                float caustic=.5+.5*cos(18.*ray.x+12.*ray.y);
                float2 samplePos=(ray+.5)*float2(192.,128.);
                float3 under=float3(panels.eval(samplePos).rgb);
                float a=(.08+.32*rim)*smoothstep(0.,2.,edge);
                return half4(mix(under,tint,.38*caustic*rim)*a,a);
            }
        """.trimIndent()).apply{
            setInputShader("panels",BitmapShader(back,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP))
            setFloatUniform("tint",Color.red(colour)/255f,Color.green(colour)/255f,Color.blue(colour)/255f)}
        val paint=Paint().apply{shader=this@Lens.shader}
        override fun onBoundsChange(b:Rect){
            shader.setFloatUniform("size",b.width().toFloat(),b.height().toFloat())
            shader.setFloatUniform("radius",min(radius,b.height()*.5f))
        }
        override fun draw(c:Canvas){if(c.isHardwareAccelerated)c.drawRect(bounds,paint)}
        override fun setAlpha(a:Int){paint.alpha=a}
        override fun setColorFilter(f:ColorFilter?){paint.colorFilter=f}
        @Deprecated("Android compatibility") override fun getOpacity()=PixelFormat.TRANSLUCENT
    }
    fun white(c:Context)=Glass93.on(c)&&Glass93.get(c,"palette")==4
    fun finish(v:View){
        val c=v.context
        if(!white(c))return
        val sw=Glass93.ink(c,dark=false)
        fun walk(node:View){
            if(node is ImageView || node is SurfaceView || node is TextureView)return
            if(node is TextView||node is ViewGroup){
                if(node is TextView && node.isClickable){
                    Finish11.action(node,node.isSelected)
                }else if(node.background!=null){
                    node.background=GradientDrawable().also{Glass93.tint(c,it,18,swatch=sw,light=true,strong=node.isSelected)}
                }
                if(node is TextView){
                    node.setTextColor(if(node.isClickable||node.isSelected)sw.accent else sw.text)
                    node.setHintTextColor(ColorUtils.blendARGB(sw.text,sw.panel,.28f))
                }
                if(node is ViewGroup)for(i in 0 until node.childCount)walk(node.getChildAt(i))
            }
        }
        walk(v)
    }
}
