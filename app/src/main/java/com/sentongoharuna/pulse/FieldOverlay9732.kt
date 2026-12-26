package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.view.View
import kotlin.math.*

internal class FieldOverlay9732(private val host:Activity,page:Cam19):View(host) {
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val d=resources.displayMetrics.density
    private val store=FieldStore9732(host,page)
    private val feed=IslandFeed.forHost(host)
    var ghost:Bitmap?=null
    private var values:Map<String,*> = emptyMap<String,Int>()
    private fun n(key:String,base:Int=0)=(values[key] as? Int)?:base
    private val mint=0xff87eed5.toInt()
    init {
        tag="field9732_overlay";importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable=false;isFocusable=false
        refresh()
    }
    fun refresh(){
        values=store.prefs.all.filterKeys{it.startsWith("frame.")||it=="slate"||it=="meter"}
        invalidate()
    }
    private var nextDraw33=0L
    fun tick(){
        if(n("meter")!=1 && n("slate")!=1 && feed.pcm33?.session?.health!=true)return
        val now=android.os.SystemClock.elapsedRealtime()
        if(!feed.recording || now>=nextDraw33){
            nextDraw33=now+if(n("meter")==1)75 else 250
            postInvalidateOnAnimation()
        }
    }
    override fun onDraw(canvas:Canvas){
        if(width<2 || height<2)return
        val w=width.toFloat();val h=height.toFloat()
        val bounds=RectF(0f,0f,w,h)
        pen.style=Paint.Style.FILL
        ghost?.let{image->
            if(!image.isRecycled && n("frame.ghost")>0){
                pen.alpha=n("frame.ghost")*255/100
                canvas.save();canvas.clipRect(0f,0f,w*n("frame.wipe",100)/100f,h)
                canvas.drawBitmap(image,null,bounds,pen);canvas.restore()
            }
        }
        if(n("frame.on")==1){
            fun box(key:String):RectF{
                val ratio=CameraFraming.ratios.values.elementAtOrNull(n(key))?:0f
                val rect=CameraFraming.frame(bounds,ratio)
                rect.offsetTo(FieldMath9732.shift(w-rect.width(),n("frame.x",50)),FieldMath9732.shift(h-rect.height(),n("frame.y",50)))
                return rect
            }
            val f=box("frame.crop")
            pen.color=Color.argb(n("frame.shade",35)*255/100,0,0,0)
            canvas.drawRect(0f,0f,w,f.top,pen);canvas.drawRect(0f,f.bottom,w,h,pen)
            canvas.drawRect(0f,f.top,f.left,f.bottom,pen);canvas.drawRect(f.right,f.top,w,f.bottom,pen)
            pen.style=Paint.Style.STROKE;pen.strokeWidth=1.35f*d
            pen.color=mint;pen.alpha=218
            canvas.drawRect(f,pen)
            if(n("frame.dual")>0){
                pen.color=0xfffec172.toInt();pen.pathEffect=DashPathEffect(floatArrayOf(6*d,5*d),0f)
                canvas.drawRect(box("frame.dual"),pen);pen.pathEffect=null
            }
            fun x(t:Float)=f.left+f.width()*t
            fun y(t:Float)=f.top+f.height()*t
            pen.color=0xbffffffF.toInt();pen.strokeWidth=d
            if(n("frame.reserve")==1){
                canvas.drawRect(x(.07f),y(.12f),x(.81f),y(.78f),pen)
                pen.style=Paint.Style.FILL;pen.color=0x36fc9660
                canvas.drawRect(x(.81f),f.top,f.right,f.bottom,pen)
                canvas.drawRect(f.left,y(.78f),x(.81f),f.bottom,pen)
            }
            pen.style=Paint.Style.STROKE;pen.color=0xc6fff3ba.toInt()
            if(n("frame.words")>0){
                val bottom=y(1-n("frame.words")/100f)
                for(i in 0..1){
                    val line=bottom-i*f.height()*.055f
                    canvas.drawRect(x(.12f),line-f.height()*.037f,x(.88f),line,pen)
                }
            }
            if(n("frame.axis")>0){
                val side=n("frame.axis")==1
                for(i in 0..1){
                    val pos=x(if((i==0)==side).31f else .69f)
                    pen.color=if(i==0)mint else 0xfff6bd71.toInt()
                    val eye=y(n("frame.eye",33)/100f)
                    canvas.drawCircle(pos,eye,7*d,pen)
                    canvas.drawLine(pos,eye+7*d,pos,y(.78f),pen)
                    canvas.drawLine(pos,eye,x(.5f),eye,pen)
                }
            }
        }
        if(!feed.recording)return
        val slate=feed.slate32
        val elapsed=feed.elapsed()
        val available=w-36*d
        pen.textSize=13*d;pen.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        fun chip(top:Float,s:String,colour:Int){
            pen.style=Paint.Style.FILL;pen.color=0xcc08121c.toInt()
            val label=android.text.TextUtils.ellipsize(s,android.text.TextPaint(pen),available-24*d,android.text.TextUtils.TruncateAt.END).toString()
            val half=min(available,pen.measureText(label)+24*d)*.5f
            canvas.drawRoundRect(w/2-half,top,w/2+half,top+29*d,14*d,14*d,pen)
            pen.color=colour;pen.textAlign=Paint.Align.CENTER
            canvas.drawText(label,w/2,top+19*d,pen)
        }
        if(n("slate")==1 && slate!=null){
            val goal=slate.optInt("goal")
            val left=FieldMath9732.remaining(goal,elapsed)
            val time=if(goal==0)FieldMath9732.clock(elapsed) else if(left<0)"+"+FieldMath9732.clock(-left) else FieldMath9732.clock(left)
            chip(h*.29f,"$time   /   T${slate.optInt("number")}   "+slate.optString("title").ifBlank{slate.optString("scene")},if(goal>0 && left<0)0xffffc571.toInt() else mint)
        }
        if(feed.recording)feed.pcm33?.session?.takeIf{it.health}?.let{
            chip(h*.63f-112*d,"Sensor  "+(feed.fps?.toInt()?:"—")+"    "+it.flow.stats(),mint)
            val line=it.alert.ifBlank{it.sound.lineSequence().firstOrNull().orEmpty()}
            if(line.isNotBlank())chip(h*.63f-79*d,line,mint)
        }
        if(n("meter")==1){
            val s=feed.sound32
            val current=if(android.os.SystemClock.elapsedRealtime()-feed.peakAt<=1500)s.latest else -100
            val tint=when{current< -80->0xff91a4b7.toInt();current>=s.risk->0xffff805f.toInt();else->mint}
            val left=w*.5f;val top=h*.63f-15*d
            pen.color=0xdf08121c.toInt();pen.style=Paint.Style.FILL
            canvas.drawCircle(left,top,14*d,pen)
            pen.color=tint
            canvas.drawRoundRect(left-3*d,top-9*d,left+3*d,top+2*d,3*d,3*d,pen)
            pen.style=Paint.Style.STROKE;pen.strokeWidth=1.6f*d
            canvas.drawArc(left-6*d,top-6*d,left+6*d,top+5*d,0f,180f,false,pen)
            canvas.drawLine(left,top+5*d,left,top+9*d,pen)
            canvas.drawLine(left-4*d,top+9*d,left+4*d,top+9*d,pen)
            if(feed.level==null)canvas.drawLine(left-8*d,top+8*d,left+8*d,top-8*d,pen)
            val pcm=feed.pcm33?.takeIf{feed.level!=null&&it.fresh()}
            if(pcm?.stereo==true){
                val widthBar=min(w*.54f,194*d)
                val base=(w-widthBar)*.5f
                for(i in 0..1){
                    val db=if(i==0)pcm.left else pcm.right
                    val y=top+(54+16*i)*d
                    pen.style=Paint.Style.FILL
                    pen.color=0xe008101b.toInt()
                    canvas.drawRoundRect(base-22*d,y-6*d,base+widthBar+8*d,y+6*d,5*d,5*d,pen)
                    pen.color=if(db>=s.risk)0xffff805f.toInt() else mint
                    canvas.drawRoundRect(base,y-3*d,base+widthBar*((db+60)/60f).coerceIn(0f,1f),y+3*d,3*d,3*d,pen)
                    pen.textSize=10*d
                    canvas.drawText(if(i==0)"L" else "R",base-11*d,y+3.5f*d,pen)
                }
                pen.textSize=13*d
                chip(h*.63f,feed.mic32+"   "+pcm.label(),tint)
            }else chip(h*.63f,feed.mic32+"   "+FieldMath9732.db(current)+"    /    HOLD   "+FieldMath9732.db(s.ceiling),
                if(current>=s.risk)0xffff805f.toInt() else mint)
        }
    }
}
