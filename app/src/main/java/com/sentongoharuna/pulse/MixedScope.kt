package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import java.util.Locale

/** Full-frame, scaled preview samples. The thresholds describe display values only. */
internal class MixedSample(val original:Bitmap,val shown:Bitmap) {
    val bins=IntArray(64)
    var dark=0
    var bright=0
    private val total=shown.width*shown.height
    init{
        val pixels=IntArray(total)
        shown.getPixels(pixels,0,shown.width,0,0,shown.width,shown.height)
        for(c in pixels){
            val y=(54*Color.red(c)+183*Color.green(c)+19*Color.blue(c)) shr 8
            bins[y shr 2]++
            if(y<=25)dark++
            if(y>=250)bright++
        }
    }
    fun percent(n:Int)=String.format(Locale.US,"%.1f%%",n*100.0/total)
    /** Reject dark, clipped and highly saturated patches. A neutral point must be chosen by the operator. */
    fun neutral(u:Float,v:Float):Pair<Int,Int>?{
        val x=(original.width*u).toInt()
        val y=(original.height*v).toInt()
        var r=0;var g=0;var b=0;var n=0
        for(j in maxOf(0,y-5)..minOf(original.height-1,y+5))
            for(i in maxOf(0,x-5)..minOf(original.width-1,x+5)){
                val c=original.getPixel(i,j)
                val a=Color.red(c);val m=Color.green(c);val z=Color.blue(c)
                if(minOf(a,m,z)<28 || maxOf(a,m,z)>243 || maxOf(a,m,z)-minOf(a,m,z)>62)continue
                r+=a;g+=m;b+=z;n++
            }
        if(n<25)return null
        val l=(r+g+b)/(3.0*n*255)
        val scale=maxOf(.35,4*l*(1-l))
        val warm=((b-r)/(n*255.0*.026*scale)).roundToInt().coerceIn(-4,4)
        val tint=((g-(r+b)*.5)/(n*255.0*.0115*scale)).roundToInt().coerceIn(-4,4)
        return warm to tint
    }
}

internal fun MixedLook.clarity()=ClarityStyle(zoom=1,sharpen=clean,strength=24,threshold=12,
    smooth=false,halo=true,noiseGuard=true,texture=true,colourClean=clean,colourStrength=78)

/** UI preview uses the same tone equation as the export shader. */
internal fun MixedLook.inspect(source:Bitmap):MixedSample{
    val input=if(clean)ClarityImage.sample(source,clarity(),true).adjusted else source
    if(!graded)return MixedSample(source,input)
    val lut=Array(3){k->IntArray(256){i->(255*map(i/255.0,k)).roundToInt()}}
    val w=input.width;val h=input.height
    val pixels=IntArray(w*h)
    input.getPixels(pixels,0,w,0,0,w,h)
    for(i in pixels.indices){
        val c=pixels[i]
        pixels[i]=Color.rgb(lut[0][Color.red(c)],lut[1][Color.green(c)],lut[2][Color.blue(c)])
    }
    return MixedSample(source,Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888))
}

internal class MixedScope(c:Context,val review:Boolean,val wide:Boolean):View(c) {
    private val d=resources.displayMetrics.density
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val area=RectF()
    var sample:MixedSample?=null
        set(value){field=value;invalidate()}
    private val cyan=0xff67e6ce.toInt()
    private val sand=0xffffc47b.toInt()
    private val ice=0xff97cafa.toInt()
    var neutral:((Pair<Int,Int>?)->Unit)?=null
    var pick=false
        set(value){field=value;invalidate()}
    var split=.5f
    init{isClickable=true;tag="mix_scope";contentDescription="Image and luminance histogram"}
    override fun performClick():Boolean {super.performClick();return true}
    override fun onTouchEvent(event:MotionEvent):Boolean{
        if(!area.contains(event.x,event.y) && event.action==MotionEvent.ACTION_DOWN)return false
        val position=((event.x-area.left)/area.width().coerceAtLeast(1f)).coerceIn(0f,1f)
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN->parent.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_MOVE->if(!pick && review){split=position;invalidate()}
            MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_UP->{
                parent.requestDisallowInterceptTouchEvent(false)
                if(event.actionMasked==MotionEvent.ACTION_UP){
                    if(pick)neutral?.invoke(sample?.neutral(position,(event.y-area.top)/area.height().coerceAtLeast(1f)))
                    else if(review){split=position;invalidate()}
                    performClick()
                }
            }
        }
        return true
    }
    override fun onDraw(canvas:Canvas){
        val w=width.toFloat();val h=height.toFloat()
        fun caption(s:String,x:Float,y:Float,sp:Float,col:Int) {
            pen.style=Paint.Style.FILL;pen.color=col;pen.textSize=d*sp
            pen.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            canvas.drawText(s,x,y,pen)
        }
        val card=RectF(1f,1f,w-1,h-1)
        pen.style=Paint.Style.FILL;pen.color=0xff0d2130.toInt()
        canvas.drawRoundRect(card,15*d,15*d,pen)
        pen.style=Paint.Style.STROKE;pen.color=0xff405d71.toInt();pen.strokeWidth=d
        canvas.drawRoundRect(card,15*d,15*d,pen)
        val s=sample ?:return caption("Reading picture…",16*d,h/2,14f,ice)
        val imgW=if(wide) w-20*d else w*.39f
        val imgH=if(wide) h-171*d else h-22*d
        val fit=min(imgW/s.shown.width,imgH/s.shown.height).coerceAtLeast(.01f)
        val cx=10*d+imgW/2
        val cy=11*d+imgH/2
        val x=fit*s.shown.width*.5f
        val y=fit*s.shown.height*.5f
        area.set(cx-x,cy-y,cx+x,cy+y)
        pen.style=Paint.Style.FILL;pen.color=Color.WHITE
        canvas.drawBitmap(s.shown,null,area,pen)
        if(review){
            val seam=area.left+split*area.width()
            canvas.save();canvas.clipRect(area.left,area.top,seam,area.bottom)
            canvas.drawBitmap(s.original,null,area,pen);canvas.restore()
            pen.color=cyan;pen.strokeWidth=d*1.4f
            canvas.drawLine(seam,area.top,seam,area.bottom,pen)
            canvas.drawCircle(seam,cy,4*d,pen)
        }
        val left=if(wide)15*d else imgW+18*d
        val top=if(wide)h-145*d else 13*d
        val right=w-15*d
        val bottom=h-53*d
        caption(if(pick)"TAP NEUTRAL GREY" else if(review)"ORIGINAL  /  COPY" else "LIVE LUMINANCE",left,top+11*d,11f,cyan)
        val high=top+22*d
        val dh=bottom-high
        pen.strokeWidth=d
        for(i in 0..4){
            pen.color=0xff28414e.toInt()
            canvas.drawLine(left,high+i*dh/4,right,high+i*dh/4,pen)
        }
        val step=(right-left)/64
        val peak=sqrt((s.bins.maxOrNull() ?:1).coerceAtLeast(1).toFloat())
        for(i in 0..63){
            pen.color=if(i<7)ice else if(i>=60)sand else cyan
            val bh=sqrt(s.bins[i].toFloat())/peak*dh
            canvas.drawRect(left+i*step,bottom-bh,left+(i+1)*step-.35f*d,bottom,pen)
        }
        val mid=left+(right-left)*.52f
        caption("DARK",left,bottom+17*d,10f,ice)
        caption("BRIGHT",mid,bottom+17*d,10f,sand)
        caption(s.percent(s.dark),left,bottom+37*d,16f,Color.WHITE)
        caption(s.percent(s.bright),mid,bottom+37*d,16f,Color.WHITE)
    }
}
