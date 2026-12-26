package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import kotlin.math.*

/** Draws the compact activity in a single pass. The waveform contains recorder samples only. */
internal class IslandMeter(c:Context,private val feed:IslandFeed):View(c) {
    private val d=resources.displayMetrics.density
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
    private val label=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        textSize=14f*d*resources.configuration.fontScale.coerceIn(1f,1.25f)
        color=Color.WHITE
    }
    fun useFont(face:Typeface){label.typeface=face}
    private val arc=RectF()
    private var glass93:android.graphics.drawable.GradientDrawable?=null
    private var config93:Map<String,Int>?=null
    private val track93=android.graphics.Path()
    private val segment93=android.graphics.Path()
    private val measure93=android.graphics.PathMeasure()
    private val face60=ToolFace60(this)
    private val bound60=RectF()
    var line=""
    var sub61=""
    var tint61=SignalPanel61.cyan
    var beacon61=true
    private val micro61=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.MONOSPACE;textSize=10.5f*d}
    private var old61=""
    private var shift61=0L
    var hue=SignalLights.MINT
    var model30:Instrument30?=null
    var surface=0xff040a11.toInt()
    var rim=0xff536d85.toInt()
    var letters=Color.WHITE
    var marquee=false
    var alphaFill=240
    var rolling=false
    var pulse=false
    var wave=false
    var loading=false
    var fraction:Float?=null
    var aim:Float?=null
    var motion=false
    var expanded=false
    var minimal=false
    var scale58=true
    var liquid=false
    var stretch=0f
    private var lastLine=""
    private var changed=0L
    private var indicator=.5f
    private var last=0L
    private var previous992:Crystal992?=null
    private var high45=0f
    private var at45=0L
    private var meter45=true
    override fun onDraw(canvas:Canvas){
        val time=android.os.SystemClock.uptimeMillis()
        val half=height*.5f
        val w=width.toFloat()
        val edge=(if(minimal)9f else 4f)*d+stretch*3f*d
        if(lastLine!=line){lastLine=line;changed=time}
        val morph=if(motion && liquid && !minimal)((time-changed)/230f).coerceIn(0f,1f) else 1f
        if(morph<1f)postInvalidateOnAnimation()
        ink.style=Paint.Style.FILL
        val skin60=Pro59.spec(context)
        if(Glass93.on(context)){
            val theme=Glass992.active(context)
            if(config93!==Glass93.config(context)||previous992!==theme){
                config93=Glass93.config(context);previous992=theme;glass93=theme?.let{Glass992.face(context,it,"notices",selected=true,accent=hue)}?:Glass93.panel(context,30)
            }
            val glass93=requireNotNull(glass93)
            glass93.setBounds(d.toInt(),edge.toInt(),(w-d).toInt(),(height-edge).toInt())
            glass93.alpha=if(theme==null)alphaFill else 255
            glass93.draw(canvas)
            ink.style=Paint.Style.STROKE;ink.strokeWidth=d;ink.color=hue
            if(loading && fraction!=null){
                track93.rewind();segment93.rewind()
                track93.addRoundRect(d,edge,w-d,height-edge,glass93.cornerRadius,glass93.cornerRadius,android.graphics.Path.Direction.CW)
                measure93.setPath(track93,true)
                measure93.getSegment(0f,measure93.length*(fraction?:0f).coerceIn(0f,1f),segment93,true)
                canvas.drawPath(segment93,ink)
            }
        }else if(skin60.surface==0){
            bound60.set(d,edge,w-d,height-edge)
            face60.alpha=alphaFill
            face60.render(canvas,bound60,if(skin60.outline)hue else rim)
        }else{
        ink.color=(alphaFill shl 24) or (surface and 0x00ffffff)
        canvas.drawRoundRect(d,edge,w-d,height-edge,half,half,ink)
        ink.style=Paint.Style.STROKE;ink.strokeWidth=d
        ink.color=rim
        canvas.drawRoundRect(d,edge,w-d,height-edge,half,half,ink)
        }
        ink.style=Paint.Style.STROKE;ink.strokeWidth=d
        val two61=sub61.isNotEmpty() && !minimal && w>(if(wave)191f else 141f)*d &&
            height-2*edge>=33*d && label.textSize<=16*d && aim==null
        if(old61!=sub61){old61=sub61;shift61=time}
        val instrument=model30
        if(!two61 && instrument!=null && !minimal && w>95*d){
            val y=height-edge-3.5f*d
            ink.strokeWidth=1.15f*d
            for(i in -5..5){
                ink.color=if(i<=0)instrument.enamel or Color.BLACK else instrument.secondary or Color.BLACK
                val pos=w*.5f+i*4.0f*d
                canvas.drawLine(pos,y,pos,y-(if(i%5==0)2.8f else 1.4f)*d,ink)
            }
        }
        if(!two61 && scale58 && instrument==null && !rolling && !loading && !wave && !minimal && w>125*d){
            val y=height-edge-3*d
            ink.strokeWidth=d
            for(i in -8..8){
                val xx=w*.5f+i*4*d
                ink.color=if(i==0)hue else 0xff607d94.toInt()
                canvas.drawLine(xx,y,xx,y-(if(i%4==0)3 else 1)*d,ink)
            }
        }
        if(minimal && w<68*d){
            ink.color=hue;ink.strokeWidth=1.5f*d
            canvas.drawCircle(w/2,half,7*d,ink)
            ink.style=Paint.Style.FILL
            canvas.drawCircle(w/2,half,3*d,ink)
            return
        }
        val x=21*d
        val dot=if(rolling) SignalLights.RED else hue
        ink.color=dot
        val animate=motion && (loading && fraction==null || rolling && pulse)
        if(loading){
            arc.set(x-8*d,half-8*d,x+8*d,half+8*d)
            ink.strokeWidth=2.2f*d
            ink.alpha=68;canvas.drawOval(arc,ink);ink.alpha=255
            val start=if(motion && fraction==null)(time%960)*.375f else -90f
            canvas.drawArc(arc,start, fraction?.let{360f*it} ?: 108f,false,ink)
        }else{
            if(rolling){
                ink.alpha=if(motion && pulse)(115+100*cos(time*.0055)).toInt() else 130
                canvas.drawCircle(x,half,9*d,ink);ink.alpha=255
            }
            if(!rolling && beacon61 && motion && pulse && !minimal){
                val phase=(time%2100L)/2100f
                ink.style=Paint.Style.STROKE;ink.strokeWidth=d
                ink.alpha=(168*(1f-phase)).toInt()
                canvas.drawCircle(x,half,(5f+phase*6f)*d,ink)
                ink.alpha=255
                postInvalidateDelayed(85L)
            }
            if(!rolling && scale58){
                ink.style=Paint.Style.STROKE;ink.strokeWidth=d*1.3f
                repeat(4){canvas.drawArc(x-8*d,half-8*d,x+8*d,half+8*d,10f+it*90f,65f,false,ink)}
            }
            ink.style=Paint.Style.FILL
            if(!rolling && beacon61 && pulse && motion && time%2100L>1150L){
                ink.style=Paint.Style.STROKE;ink.strokeWidth=d*1.3f
            }
            canvas.drawCircle(x,half,if(rolling)5.5f*d else 4.3f*d,ink)
        }
        val left=36*d
        val space=w-left-(if(wave)68 else 30)*d
        val baseline=half-(label.ascent()+label.descent())*.5f-(if(two61)6.1f*d else 0f)
        canvas.save()
        canvas.clipRect(left-2*d,edge,w-23*d,height-edge)
        canvas.translate(0f,8*d*(1f-morph))
        label.color=previous992?.col("ink")?:letters
        label.alpha=(255*morph).toInt()
        if(marquee && space>1 && label.measureText(line)>space){
            canvas.clipRect(left,0f,left+space,height.toFloat())
            val stride=label.measureText(line)+28*d
            val reverse=IslandAlerts.prefs(context).getBoolean("reverse26",false)
            val distance=(max(0L,time-changed-650L)*listOf(.02f,.035f,.052f)[IslandAlerts.pace(context)]*d)%stride
            val shift=if(reverse)stride-distance else distance
            canvas.drawText(line,left-shift,baseline,label)
            canvas.drawText(line,left-shift+stride,baseline,label)
            postInvalidateDelayed(33L)
        }else canvas.drawText(TextUtils.ellipsize(line,label,max(1f,space),TextUtils.TruncateAt.END).toString(),left,baseline,label)
        canvas.restore()
        if(two61){
            val ease=if(motion && liquid)((time-shift61)/180f).coerceIn(0f,1f) else 1f
            micro61.color=tint61
            micro61.alpha=(255*ease).toInt()
            val y=half+8.1f*d-(micro61.ascent()+micro61.descent())*.5f
            val sub=TextUtils.ellipsize(sub61,micro61,space,TextUtils.TruncateAt.END)
            canvas.drawText(sub,0,sub.length,left,y+2*d*(1-ease),micro61)
            if(ease<1f)postInvalidateOnAnimation()
        }
        if(wave){
            ink.style=Paint.Style.STROKE
            ink.color=hue;ink.strokeWidth=1.75f*d
            if(time-at45>450L || at45==0L){
                meter45=Studio41.on(context,feed.page,86)
                high45=max(feed.history.maxOrNull() ?:0f,high45*.74f);at45=time
            }
            if(meter45 && high45>.01f){
                ink.color=if(high45>.975f)0xffff8756.toInt() else hue
                val yy=half-(1+9*high45)*d
                canvas.drawLine(w-62*d,yy,w-25*d,yy,ink)
            }
            for(i in feed.history.indices){
                val cx=w-(62-2.6f*i)*d
                val h=(1+9*feed.history[i])*d
                ink.color=if(feed.history[i]>.975f)0xffff805e.toInt() else hue
                canvas.drawLine(cx,half-h,cx,half+h,ink)
            }
        }
        var moving=false
        aim?.let {target->
            val lag=if(!motion || time-last>300)1f else (1-exp(-(time-last).toFloat()/68f))
            indicator+=(target-indicator)*lag
            moving=abs(target-indicator)>.003f
            ink.color=0xff334954.toInt();ink.strokeWidth=2*d
            val y=height-9*d
            canvas.drawLine(left,y,w-28*d,y,ink)
            ink.color=hue
            canvas.drawLine(left,y,left+(w-28*d-left)*indicator,y,ink)
        }
        last=time
        ink.color=hue;ink.strokeWidth=1.6f*d
        val side=if(expanded) -1f else 1f
        val end=w-17*d
        canvas.drawLine(end-4*d,half-2*d*side,end,half+2*d*side,ink)
        canvas.drawLine(end,half+2*d*side,end+4*d,half-2*d*side,ink)
        if(moving || animate)postInvalidateOnAnimation()
    }
}
