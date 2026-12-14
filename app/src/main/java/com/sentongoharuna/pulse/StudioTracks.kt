package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/** Only the artwork changes. SeekBar keeps its range, direction, keyboard and touch behaviour. */
internal object StudioTracks {
    fun install(root:View) {
        val s=InterfaceSkin.active(root.context)
        if(!StudioHardware.on(s) || !s.flag("sliders3d") || !SwitchDesign.raised(root.context))return
        fun visit(v:View) {
            if(v is SeekBar) fit(v)
            else if(v is ViewGroup && v !is androidx.media3.ui.PlayerView)
                for(i in 0 until v.childCount) visit(v.getChildAt(i))
        }
        visit(root)
    }
    fun fit(v:SeekBar) {
        if(v.thumb is MetalThumb || v.isIndeterminate)return
        val skin=InterfaceSkin.active(v.context)
        if(!StudioHardware.on(skin) || !skin.flag("sliders3d") || !SwitchDesign.raised(v.context))return
        val d=v.resources.displayMetrics.density
        val accent=StudioHardware.accent(skin,skin.accent)
        val low=if(Build.VERSION.SDK_INT>=26)v.min else 0
        val level=10000f*(v.progress-low)/(v.max-low).coerceAtLeast(1)
        val track=Channel(d,accent,skin.deck)
        v.progressTintList=null
        v.progressBackgroundTintList=null
        v.thumbTintList=null
        v.progressDrawable=track
        track.level=level.roundToInt()
        v.thumb=MetalThumb(d,accent,StudioHardware.metal(skin),skin.ceramic && skin.glaze,skin.deck.takeIf{it.hardware}?.let{ConsoleArt(it)})
        v.thumbOffset=(13*d).roundToInt()
        v.splitTrack=false
        v.setPaddingRelative(maxOf(v.paddingStart,v.thumbOffset),v.paddingTop,
            maxOf(v.paddingEnd,v.thumbOffset),v.paddingBottom)
    }
    private abstract class Part(val d:Float,val accent:Int):Drawable() {
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        override fun setAlpha(alpha:Int){p.alpha=alpha;invalidateSelf()}
        override fun setColorFilter(filter:ColorFilter?){p.colorFilter=filter;invalidateSelf()}
        override fun isStateful()=true
        override fun onStateChange(s:IntArray):Boolean {invalidateSelf();return true}
        @Deprecated("Drawable opacity") override fun getOpacity()=PixelFormat.TRANSLUCENT
        fun surface(c:Canvas,x:Float,y:Float,end:Float,bottom:Float,r:Float,color:Int,shader:Shader?=null){
            p.color=color;p.shader=shader
            if(android.R.attr.state_enabled !in state)p.alpha=p.alpha*48/100
            c.drawRoundRect(x,y,end,bottom,r,r,p)
        }
    }
    private class Channel(d:Float,accent:Int,val style:ConsoleStyle):Part(d,accent) {
        override fun getIntrinsicHeight()=(d*10).roundToInt()
        override fun onLevelChange(level:Int):Boolean {invalidateSelf();return true}
        override fun draw(c:Canvas) {
            val l=bounds.left.toFloat();val r=bounds.right.toFloat();val m=bounds.exactCenterY()
            if(style==ConsoleStyle.DASH || style==ConsoleStyle.SAMPLER || style==ConsoleStyle.TAPE) {
                val count=when(style){ConsoleStyle.DASH->15;ConsoleStyle.TAPE->44;else->24}
                val step=(r-l)/count
                if(step<=0)return
                for(i in 0 until count){
                    val high=when(style){
                        ConsoleStyle.DASH->d*(2+3f*i/count)
                        ConsoleStyle.TAPE->if(i%5==0)5*d else 3*d
                        else->4*d
                    }
                    val x=l+i*step
                    surface(c,x,m-high,x+step*.74f,m+high,.6f*d,if(i*10000<count*level)accent else 0xff77797c.toInt())
                }
                return
            }
            surface(c,l,m-4*d,r,m+5*d,5*d,0xff647282.toInt())
            surface(c,l,m-4*d,r,m+3.8f*d,4*d,0xff040910.toInt())
            surface(c,l,m-1.6f*d,r,m+1.6f*d,1.6f*d,0xff2a3643.toInt())
            if(level>0)surface(c,l,m-1.6f*d,l+(r-l)*level/10000f,m+1.6f*d,1.6f*d,accent)
        }
    }
    private class MetalThumb(d:Float,accent:Int,metal:Int,private val glazed:Boolean,private val custom:ConsoleArt?):Part(d,accent) {
        private val gloss=LinearGradient(0f,2*d,0f,21*d,
            intArrayOf(ColorUtils.blendARGB(metal,Color.WHITE,.52f),metal,
                ColorUtils.blendARGB(metal,Color.BLACK,.63f)),floatArrayOf(0f,.24f,1f),Shader.TileMode.CLAMP)
        override fun getIntrinsicWidth()=(26*d).roundToInt()
        override fun getIntrinsicHeight()=(24*d).roundToInt()
        override fun draw(c:Canvas) {
            val pushed=android.R.attr.state_pressed in state
            c.save();c.translate(bounds.left.toFloat(),bounds.top.toFloat())
            if(custom!=null){
                c.scale(d,d)
                custom.thumb(c,accent,pushed)
                c.restore()
                return
            }
            surface(c,0f,0f,26*d,24*d,10*d,0xff01040a.toInt())
            if(pushed)c.translate(0f,1.5f*d)
            surface(c,d,d,25*d,21*d,9*d,if(pushed)accent else 0xff94a5b3.toInt())
            surface(c,2*d,2*d,24*d,21*d,8*d,Color.WHITE,gloss)
            if(glazed)surface(c,6*d,3*d,18*d,4.3f*d,d,0xb8ffffff.toInt())
            for(i in listOf(9,13,17))surface(c,(i-1)*d,6*d,(i+1)*d,16*d,d,
                if(i==13)accent else 0xff101a26.toInt())
            c.restore()
        }
    }
}
