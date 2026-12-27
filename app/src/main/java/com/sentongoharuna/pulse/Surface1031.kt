package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.TextView
import kotlin.math.*

/** One scaled preview for all visible glass controls. Draw clipped samples, never text or a window blur. */
internal class Surface1031(private val view:TextView,private val source:View,private val frame:()->Bitmap?,private val alpha103:Int):Drawable(){
    private val ink=Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply{alpha=alpha103}
    private val xy=IntArray(2)
    private val origin=IntArray(2)
    private val box=RectF()
    private val path=Path()
    override fun draw(canvas:Canvas){
        val bmp=frame()?:return
        if(bmp.isRecycled||source.width<=0||source.height<=0||bounds.isEmpty)return
        source.getLocationInWindow(origin);view.getLocationInWindow(xy)
        val x=(origin[0]-xy[0]).toFloat();val y=(origin[1]-xy[1]).toFloat()
        val radius=min(bounds.height()/2f,18*view.resources.displayMetrics.density)
        path.rewind();box.set(bounds)
        path.addRoundRect(box,radius,radius,Path.Direction.CW)
        val count=canvas.save()
        canvas.clipPath(path)
        box.set(x,y,x+source.width,y+source.height)
        canvas.drawBitmap(bmp,null,box,ink)
        canvas.restoreToCount(count)
    }
    override fun setAlpha(alpha:Int){ink.alpha=alpha*alpha103/255}
    override fun setColorFilter(filter:ColorFilter?){ink.colorFilter=filter}
    @Deprecated("Deprecated in Android") override fun getOpacity()=PixelFormat.TRANSLUCENT
}

internal class Cap1031 {
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
    fun draw(v:View,c:Canvas,state:ShutterHead.State,queued:Boolean,keep:Boolean,feedback:Boolean){
        val d=v.resources.displayMetrics.density
        val x=v.width*.5f;val y=v.height*.5f
        val r=min(min(x,y)-2*d,37*d)*(if(v.isPressed).93f else 1f)
        if(r<6*d)return
        val stop=state==ShutterHead.State.STOP
        val saving=state==ShutterHead.State.SAVING
        val waiting=state==ShutterHead.State.WAIT||queued
        val hue=when{
            keep->0xff46efd0.toInt()
            saving->0xff81defb.toInt()
            stop->0xffff464b.toInt()
            waiting->0xffffbf65.toInt()
            state==ShutterHead.State.PHOTO->Color.WHITE
            else->0xffff414d.toInt()
        }
        fun circle(rad:Float,color:Int,width:Float=0f){
            ink.style=if(width==0f)Paint.Style.FILL else Paint.Style.STROKE
            ink.strokeWidth=width*d;ink.color=color;c.drawCircle(x,y,rad,ink)
        }
        circle(r,0x9103111d.toInt())
        circle(r-d,if(feedback||v.isPressed)hue else 0xfaffffff.toInt(),if(feedback)3.5f else 1.8f)
        circle(r-4*d,hue,1f)
        ink.style=Paint.Style.FILL;ink.color=hue
        val half=r*.38f
        when{
            keep->{
                ink.textSize=r*.39f;ink.textAlign=Paint.Align.CENTER;ink.typeface=Typeface.DEFAULT_BOLD
                c.drawText("KEEP",x,y-(ink.ascent()+ink.descent())*.5f,ink)
            }
            stop->c.drawRoundRect(x-half,y-half,x+half,y+half,r*.12f,r*.12f,ink)
            saving||waiting->{
                ink.style=Paint.Style.STROKE;ink.strokeWidth=d*2.5f
                val a=r*.59f
                c.drawArc(x-a,y-a,x+a,y+a,-90f,if(saving)280f else 195f,false,ink)
                circle(r*.18f,hue)
            }
            else->circle(r*.69f,hue)
        }
    }
}
