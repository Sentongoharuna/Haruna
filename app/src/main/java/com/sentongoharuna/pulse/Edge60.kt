package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.*
import android.widget.*

/** The same graphite face and two fine edges on tool launchers, live readings and menu keys.
 * State changes invalidate a single control. No animator or bitmap per frame. */
internal class ToolFace60(private val host:View):Drawable(){
    private val d=host.resources.displayMetrics.density
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val area=RectF()
    private var gradient:LinearGradient?=null
    private var previous=0f
    private var pressed=false
    var buttonFill952:Int?=null
    var radius62=0
    private var alpha60=255
    private var theme992:Crystal992?=null
    private var face992:Drawable?=null
    override fun onStateChange(s:IntArray):Boolean{invalidateSelf();return true}
    override fun isStateful()=true
    override fun setAlpha(alpha:Int){alpha60=alpha;invalidateSelf()}
    override fun setColorFilter(filter:ColorFilter?){pen.colorFilter=filter;invalidateSelf()}
    @Deprecated("Deprecated in Android") override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun draw(c:Canvas){
        val b=bounds
        val gap=if(b.height()>44*d)3*d else d
        area.set(b.left+d,b.top+gap,b.right-d,b.bottom-gap)
        val t=Glass992.active(host.context)
        if(t!=null && host.tag!="is17_pill" && (theme992===t&&Session20.current==null||LensGlass16.activeOwner992(host.context))){
            if(theme992!==t){theme992=t;face992=Glass992.control(host,t,"buttons")}
            face992?.let{it.state=host.drawableState;it.bounds=b;it.alpha=alpha60;it.draw(c)}
        }else render(c,area,CameraPreviewStyle.accent(host.context))
    }
    fun render(c:Canvas,box:RectF,accent:Int){
        val h=box.height()
        if(h<6*d || box.width()<6*d)return
        if(host.tag!="is17_pill"){
            val active=host.isPressed || host.isFocused || host.isSelected
            val rad=minOf(h*.48f,(if(radius62>0)radius62 else 10)*d)
            pen.shader=null
            // Keep all the preview pixels inside the frame unless a neutral tint was selected.
            val wash=if(radius62>0)alpha60 else (buttonFill952?:LensGlass16.controlFill(host.context))*alpha60/255
            if(wash>0){
                pen.style=Paint.Style.FILL;pen.color=Color.argb(wash,12,12,12)
                c.drawRoundRect(box,rad,rad,pen)
            }
            pen.style=Paint.Style.STROKE
            pen.strokeWidth=d*(if(active)1.70f else 1.02f)
            pen.color=if(active)0xb0000000.toInt() else 0x73000000
            c.drawRoundRect(box,rad,rad,pen)
            pen.strokeWidth=d*(if(active)1.18f else .64f)
            pen.color=if(active)Color.WHITE else if(host.isEnabled)0xd9ffffff.toInt() else 0x90ffffff.toInt()
            c.drawRoundRect(box,rad,rad,pen)
            if(host.isEnabled && box.width()>36*d && h>19*d){
                pen.strokeWidth=.87f*d
                val span=minOf(4*d,box.width()*.09f)
                val cy=box.centerY()
                pen.color=if(active)Color.WHITE else 0xacffffff.toInt()
                c.drawLine(box.left,cy-span,box.left,cy+span,pen)
                c.drawLine(box.right,cy-span,box.right,cy+span,pen)
            }
            if(active){
                val x=box.centerX()
                pen.strokeCap=Paint.Cap.ROUND
                pen.strokeWidth=d*1.5f
                c.drawLine(x-d*5,box.bottom-d*3,x+d*5,box.bottom-d*3,pen)
                pen.strokeCap=Paint.Cap.BUTT
            }
            return
        }
        val down=host.isPressed
        if(gradient==null || previous!=h || pressed!=down){
            previous=h;pressed=down
            val shades=if(down) intArrayOf(0xff0b1521.toInt(),0xff132539.toInt(),0xff1c364c.toInt(),0xff203749.toInt(),0xff405267.toInt())
                else intArrayOf(0xff657787.toInt(),0xff324354.toInt(),0xff1d2939.toInt(),0xff101923.toInt(),0xff040912.toInt())
            gradient=LinearGradient(0f,0f,0f,h,shades,floatArrayOf(0f,.095f,.43f,.89f,1f),Shader.TileMode.CLAMP)
        }
        val radius=if(radius62==0)minOf(h*.28f,13*d) else minOf(h*.5f,radius62*d)
        val w=box.width()
        c.save()
        c.translate(box.left,box.top)
        pen.style=Paint.Style.FILL;pen.shader=gradient;pen.alpha=if(host.isEnabled)alpha60 else 155
        c.drawRoundRect(0f,0f,w,h,radius,radius,pen)
        pen.shader=null;pen.style=Paint.Style.STROKE
        pen.strokeWidth=if(host.isFocused || down)1.35f*d else .72f*d
        pen.color=when{
            host.isFocused->Color.WHITE
            down || host.isSelected->accent
            else->androidx.core.graphics.ColorUtils.blendARGB(0xff97b7c8.toInt(),accent,.32f)
        }
        c.drawRoundRect(0f,0f,w,h,radius,radius,pen)
        val p=1.55f*d
        pen.color=if(down)0x7affffff else 0x46d2eaff
        pen.strokeWidth=.57f*d
        c.drawRoundRect(p,p,w-p,h-p,radius-p,radius-p,pen)
        c.restore()
    }
}

/** A clear centre is reserved for the real shutter. The four edges remain full-size touch
 * targets. When an instrument skin owns these spaces the original tray sits above it. */
internal class EdgeTray60(c:Context):LinearLayout(c){
    private val d=resources.displayMetrics.density
    private fun dp(n:Int)=(d*n+.5f).toInt()
    var docked=false
    var mirrored=false
    init{orientation=HORIZONTAL;gravity=Gravity.CENTER;tag="tray58";isBaselineAligned=false}
    override fun onMeasure(ws:Int,hs:Int){
        if(!docked){super.onMeasure(ws,hs);return}
        val w=MeasureSpec.getSize(ws)
        val h=MeasureSpec.getSize(hs)
        val room=((w-dp(116))/2).coerceAtLeast(dp(48))
        for(i in 0 until childCount){
            val v=getChildAt(i)
            if(v.visibility==GONE)continue
            val col=minOf(room,dp(if(i==1)124 else 100))
            v.measure(MeasureSpec.makeMeasureSpec(col,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(dp(48),MeasureSpec.EXACTLY))
        }
        setMeasuredDimension(w,h)
    }
    override fun onLayout(changed:Boolean,l:Int,t:Int,r:Int,b:Int){
        if(!docked){super.onLayout(changed,l,t,r,b);return}
        val half=(b-t)/2
        val posture=if(resources.configuration.screenWidthDp>=600)"open." else "cover."
        val hand=context.duSharedPreferences("du.workflow83",0).getInt(posture+"hand",0)
        val together=width>=dp(650)&&hand!=0
        for(i in 0 until childCount){
            val v=getChildAt(i)
            if(v.visibility==GONE)continue
            val left=(i<=1)!=mirrored
            val x=when{
                together&&hand==1->if(left)0 else dp(128)
                together->width-v.measuredWidth-(if(left)dp(128) else 0)
                (left xor (hand==1))->0
                else->width-v.measuredWidth
            }
            val top=i==0 || i==3
            val peer=getChildAt(when(i){0->1;1->0;2->3;else->2})
            val y=if(peer.visibility==GONE)half-v.measuredHeight/2 else if(top)half-v.measuredHeight-dp(1) else half+dp(1)
            v.layout(x,y,x+v.measuredWidth,y+v.measuredHeight)
        }
    }
}
