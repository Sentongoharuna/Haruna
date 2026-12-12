package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

/** Screen-only alignment layer. A/B images never enter the recording pipeline. */
internal class MatchGuide(val owner:View) {
    private var style=MatchStyle()
    private var still:Bitmap?=null
    private var page:DevelopUgandaCameraPage?=null
    private var request=0
    private val pen=Paint(Paint.FILTER_BITMAP_FLAG)
    val active get()=style.enabled && style.guide && still!=null && style.opacity>0
    fun refresh(p:DevelopUgandaCameraPage,key:String?=null) {
        if(key!=null && key!=ShotMatch.key(p) && key!=MatchStills.signal(p)) return
        style=ShotMatch.cameraStyle(owner.context,p)
        if(!style.enabled || !style.guide) {
            request++
            still=null
        } else if (still==null || page!=p || key==MatchStills.signal(p) || key==null) {
            still=null
            val id=++request
            val app=owner.context.applicationContext
            MatchStills.worker.execute {
                val loaded=MatchStills.read(app,p)
                owner.post {
                    if(id==request && owner.isAttachedToWindow) {
                        still=loaded
                        owner.invalidate()
                    }
                }
            }
        }
        page=p
        owner.invalidate()
    }
    fun draw(c:Canvas,bounds:RectF) {
        if(!active) return
        pen.alpha=style.opacity*255/100
        still?.let { MatchStills.fill(c,it,bounds,pen,style.flip) }
    }
}

internal class ShotComparison(context:Context,val area:FrameSettings) : View(context) {
    var a:Bitmap?=null
    var b:Bitmap?=null
    var result:MatchStills.Readings?=null
    var style=MatchStyle()
    var onMove:(Int)->Unit={}
    val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val d=resources.displayMetrics.density
    private val frame=RectF()
    init {
        tag="match_view"
        contentDescription="A saved reference and B current frame. Adjust the divider with the slider."
    }
    private fun caption(c:Canvas,text:String,box:RectF,right:Boolean=false) {
        if(!style.labels) return
        ink.textSize=12*d
        ink.textAlign=Paint.Align.CENTER
        val w=ink.measureText(text)+12*d
        val x=if(right) box.right-w-4*d else box.left+4*d
        val y=box.top+4*d
        ink.style=Paint.Style.FILL
        ink.color=Color.argb(220,7,22,37)
        c.drawRoundRect(x,y,x+w,y+20*d,d*4,d*4,ink)
        ink.color=if(text.startsWith("A")) Color.rgb(255,205,126) else Color.rgb(110,247,219)
        c.drawText(text,x+w/2,y+14*d,ink)
    }
    private fun drawPair(c:Canvas,a:Bitmap,b:Bitmap) {
        val half=width/2f
        val left=RectF(0f,0f,half-2*d,height.toFloat())
        val right=RectF(half+2*d,0f,width.toFloat(),height.toFloat())
        fun pane(image:Bitmap,box:RectF,first:Boolean) {
            val fit=CameraFraming.frame(box,image.width.toFloat()/image.height)
            ink.color=Color.WHITE
            MatchStills.fill(c,image,fit,ink,first && style.flip)
            caption(c,if(first) "A · Reference" else "B · Current",box)
        }
        pane(a,if(style.swap) right else left,true)
        pane(b,if(style.swap) left else right,false)
    }
    override fun onDraw(c:Canvas) {
        c.drawColor(Color.rgb(7,19,32))
        val b=b ?: return
        val a=a
        val outer=RectF(0f,0f,width.toFloat(),height.toFloat())
        frame.set(CameraFraming.frame(outer,b.width.toFloat()/b.height))
        ink.color=Color.WHITE
        ink.style=Paint.Style.FILL
        if(a==null || !style.enabled) {
            c.drawBitmap(b,null,frame,ink)
            caption(c,"B · Current",outer)
            return
        }
        if(style.view==MatchView.PAIR) {
            drawPair(c,a,b)
            return
        }
        val x=frame.left+frame.width()*style.cut/100
        val y=frame.top+frame.height()*style.cut/100
        when(style.view) {
            MatchView.DELTA -> result?.delta?.let { c.drawBitmap(it,null,frame,ink) }
            MatchView.BLEND -> {
                c.drawBitmap(b,null,frame,ink)
                ink.alpha=style.opacity*255/100
                MatchStills.fill(c,a,frame,ink,style.flip)
            }
            else -> {
                c.drawBitmap(b,null,frame,ink)
                val cut=c.save()
                if(style.view==MatchView.SPLIT) {
                    if(style.swap) c.clipRect(x,frame.top,frame.right,frame.bottom)
                    else c.clipRect(frame.left,frame.top,x,frame.bottom)
                } else {
                    if(style.swap) c.clipRect(frame.left,y,frame.right,frame.bottom)
                    else c.clipRect(frame.left,frame.top,frame.right,y)
                }
                MatchStills.fill(c,a,frame,ink,style.flip)
                c.restoreToCount(cut)
                ink.color=Color.rgb(255,205,126)
                ink.strokeWidth=1.6f*d
                if(style.view==MatchView.SPLIT) {
                    c.drawLine(x,frame.top,x,frame.bottom,ink)
                    c.drawCircle(x,frame.centerY(),4*d,ink)
                } else {
                    c.drawLine(frame.left,y,frame.right,y,ink)
                    c.drawCircle(frame.centerX(),y,4*d,ink)
                }
            }
        }
        if(style.safe) {
            ink.color=FrameAnalysis.outline
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=d*1.2f
            c.drawRect(area.area(frame),ink)
        }
        when(style.view) {
            MatchView.DELTA -> caption(c,"Difference ×${style.gain}",outer)
            MatchView.BLEND -> caption(c,"A · ${style.opacity}%",outer)
            MatchView.STACK -> {
                caption(c,"A · "+if(style.swap) "Bottom" else "Top",outer)
                caption(c,"B · "+if(style.swap) "Top" else "Bottom",outer,true)
            }
            else -> {
                caption(c,"A · Reference",outer,style.swap)
                caption(c,"B · Current",outer,!style.swap)
            }
        }
    }
    override fun onTouchEvent(event:MotionEvent):Boolean {
        if(a==null || b==null || !style.enabled || style.view !in listOf(MatchView.SPLIT,MatchView.STACK)) return false
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if(!frame.contains(event.x,event.y)) return false
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_CANCEL -> { parent.requestDisallowInterceptTouchEvent(false); return true }
            MotionEvent.ACTION_UP -> { parent.requestDisallowInterceptTouchEvent(false); performClick() }
        }
        val f=if(style.view==MatchView.STACK) (event.y-frame.top)/frame.height() else (event.x-frame.left)/frame.width()
        onMove((100*f).roundToInt().coerceIn(0,100))
        return true
    }
    override fun performClick():Boolean { super.performClick(); return true }
}
