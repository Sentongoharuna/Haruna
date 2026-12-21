package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

internal class Trigger54(private val f:Finder54):View(f.a){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    init{isHapticFeedbackEnabled=false;tag="f54_record";isFocusable=true;setOnClickListener{f.record()}}
    override fun onDraw(c:Canvas){
        val x=width/2f;val y=height/2f;val r=min(x,y)*.77f
        val state=if(f.shooting)ShutterHead.State.STOP else if(f.e.mode().still)ShutterHead.State.PHOTO else ShutterHead.State.READY
        if(!Pro59.shutter(this,c,state,pen)){
        pen.color=Color.WHITE;pen.strokeWidth=r/11;pen.style=Paint.Style.STROKE
        c.drawCircle(x,y,r,pen)
        pen.color=if(f.e.mode().still)Color.WHITE else f.tint("Record",0xffed454d.toInt())
        pen.style=Paint.Style.FILL
        if(f.shooting)c.drawRoundRect(x-r*.47f,y-r*.47f,x+r*.47f,y+r*.47f,r*.15f,r*.15f,pen)
        else c.drawCircle(x,y,r*.78f,pen)
        }
        if(f.p==Cam19.STATUS && f.shooting)DevelopUgandaStatusPolicy.segmentDurationMs(context)?.takeIf{it>0}?.let{
            pen.color=f.mint;pen.style=Paint.Style.STROKE;pen.strokeWidth=r*.14f
            c.drawArc(x-r*1.16f,y-r*1.16f,x+r*1.16f,y+r*1.16f,-90f,360f*(f.feed.elapsed()%it)/it,false,pen)
        }
    }
}
internal class Meter54(private val f:Finder54,val picture:Boolean=false):View(f.a){
    override fun onDraw(c:Canvas){f.graph.monitor(c,width.toFloat(),height.toFloat(),picture)}
}
internal class Optics54(val f:Finder54):View(f.a){
    val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val px=resources.displayMetrics.density
    var ghost:Bitmap?=null
    var loupe=false
    var snap:Bitmap?=null
    private var at=0L
    private val hist=IntArray(64)
    private var valid=false
    var scopeReport="Waiting for preview"
    private val memory=ArrayDeque<Pair<Long,Float>>()
    private var track=-1
    fun release(){ghost?.recycle();ghost=null;snap?.recycle();snap=null}
    fun reference(){
        val uri=VideoReport.lastUri(f.a,f.p)
        if(uri==null){f.tip("No saved take in this camera");return}
        Thread{
            val b=runCatching{
                val r=android.media.MediaMetadataRetriever()
                try{r.setDataSource(context,uri);r.readRecognitionFrame(0L,720)}finally{r.release()}
            }.getOrNull()
            post{if(isAttachedToWindow && b!=null){ghost?.recycle();ghost=b;invalidate()}else{b?.recycle();f.tip("Cannot read this take")}}
        }.start()
    }
    private fun texture(v:View):TextureView?{
        if(v is TextureView)return v
        if(v is ViewGroup)for(i in 0 until v.childCount)texture(v.getChildAt(i))?.let{return it}
        return null
    }
    fun sample(){
        val scopes=f.skin==Instrument30.SIGNAL || f.panel=="Scopes"
        if(f.now-at>if(scopes || f.panel=="Focus")300 else 1800){
            at=f.now
            val t=texture(f.e.preview)
            val b=if(snap==null)Bitmap.createBitmap(144,96,Bitmap.Config.ARGB_8888).also{snap=it}else snap
            valid=b!=null && t!=null && t.isAvailable && runCatching{t.getBitmap(b)!=null}.getOrDefault(false)
            if(b!=null && valid){
                hist.fill(0);var total=0;var edge=0
                val pixels=FrameStudy53.pixels(b)
                for(i in pixels.indices){
                    val v=FrameStudy53.luma(pixels[i]);hist[v/4]++;total+=v
                    if(i>0 && i%144!=0)edge+=abs(v-FrameStudy53.luma(pixels[i-1]))
                }
                scopeReport=f.fmt("Clipped %.1f%%    Black %.1f%%    Edge contrast %.1f",100.0*hist[63]/pixels.size,100.0*hist[0]/pixels.size,edge.toDouble()/pixels.size)
                val shade=if(!f.flag("adaptive",true))155 else if(total/pixels.size>155)200 else 125
                if(shade!=f.shade){
                    f.shade=shade
                    for(i in 0 until f.chrome.childCount)(f.chrome.getChildAt(i).background as? android.graphics.drawable.GradientDrawable)?.setColor(Color.argb(shade,8,16,24))
                }
            }else scopeReport="Preview samples unavailable"
        }
        val frame=f.live?.sample()
        if(frame!=null && frame.active>=0 && frame.track!=track){memory.clear();track=frame.track}
        val peak=frame?.regions47?.firstOrNull()?.ratios?.values?.maxOrNull()
        memory.addLast(f.now to (peak?:Float.NaN));while(memory.isNotEmpty() && f.now-memory.first().first>10000)memory.removeFirst()
        invalidate()
    }
    fun monitor(c:Canvas,w:Float,h:Float,picture:Boolean){
        ink.style=Paint.Style.FILL;ink.color=0xc509131e.toInt();c.drawRoundRect(0f,0f,w,h,7*px,7*px,ink)
        if(picture && valid){
            val m=hist.maxOrNull()?.coerceAtLeast(1)?:1
            for(i in hist.indices){
                ink.color=if(i==0 || i==63)f.warn else f.accent
                c.drawRect(i*w/64,h-sqrt(hist[i].toFloat()/m)*h*.74f,(i+1)*w/64,h,ink)
            }
            title(c,if(hist[63]>138)"CLIP" else "Y",w*.5f,14*px)
        }else if(!picture && f.feed.level!=null){
            val value=f.feed.level?:0.0
            for(i in 0..23){
                val db=20*log10(max(value,.000001))
                ink.color=if(db < -60+i*2.5)0xff344558.toInt() else if(i>21)Color.RED else if(i>17)f.accent else f.mint
                c.drawRect(w*.22f,h-(i+1)*h/24,w*.78f,h-i*h/24-px,ink)
            }
            if(w>120*px)for(i in f.feed.history.indices){
                ink.color=f.mist;c.drawRect(w*i/15,h-h*f.feed.history[i].coerceIn(0f,1f),w*(i+.7f)/15,h,ink)
            }
        }else title(c,if(picture)"—" else "MIC",w/2,h/2)
    }
    private fun title(c:Canvas,s:String,x:Float,y:Float,colour:Int=Color.WHITE){
        ink.textSize=11f*px;ink.color=colour;ink.style=Paint.Style.FILL;ink.textAlign=Paint.Align.CENTER
        c.drawText(s,x,y,ink)
    }
    private fun line(c:Canvas,x:Float,y:Float,u:Float,v:Float,col:Int,th:Float=1f){
        ink.color=col;ink.strokeWidth=th*px;c.drawLine(x,y,u,v,ink)
    }
    override fun onDraw(c:Canvas){
        val w=width.toFloat();val h=height.toFloat()
        val y=(f.lower-f.level).toFloat()
        val top=(f.upper+f.level).toFloat()
        val centre=w/2
        ink.style=Paint.Style.FILL
        if(!f.clean){
            ghost?.takeIf{!it.isRecycled}?.let{
                ink.alpha=255*f.num("ghost",35)/100
                val zoom=max(w/it.width,h/it.height);val x=(w-it.width*zoom)/2;val t=(h-it.height*zoom)/2
                c.drawBitmap(it,null,RectF(x,t,w-x,h-t),ink);ink.alpha=255
            }
            if(f.p==Cam19.TIKTOK && f.flag("guide",true)){
                val x=w*(1-f.num("rail",12)/100f);val t=h*f.num("head",12)/100f;val d=h*(1-f.num("cap",22)/100f)
                ink.color=0x33ffffff;c.drawRect(x,top,w,d,ink);c.drawRect(0f,d,w,y,ink)
                line(c,0f,t,x,t,f.mist);line(c,0f,d,x,d,f.mist);title(c,"CAPTIONS",centre,d+14*px)
            }
            f.items["Meters"]?.let{c.save();c.translate(it.x,it.y);monitor(c,it.width.toFloat(),it.height.toFloat(),false);c.restore()}
            f.items["Scopes"]?.let{c.save();c.translate(it.x,it.y);monitor(c,it.width.toFloat(),it.height.toFloat(),true);c.restore()}
            if((f.skin==Instrument30.BRASS || f.skin==Instrument30.VALVE) && f.p!=Cam19.INTERVIEW){
                val sound=f.skin==Instrument30.VALVE
                val x=w*.22f
                for(i in -12..12){
                    val k=centre+x*i/12
                    line(c,k,y-11*px,k,y-(if(i%4==0)20 else 15)*px,0xbde5edf3.toInt())
                }
                val ev=(f.ex?.ev?:0)*(f.ex?.limits?.step?:0.0)
                val k=centre+x*if(sound)((f.feed.elapsed()%10000)/5000f-1)else (ev.toFloat()/3).coerceIn(-1f,1f)
                if(!sound || f.shooting)line(c,k,y-9*px,k,y-23*px,f.accent,2.5f)
                title(c,if(sound)"10 s" else "EV",centre+x+23*px,y-10*px)
            }
            if(f.p==Cam19.INTERVIEW && f.live?.enabled==true){
                val x=w*.12f;val topY=top+19*px
                val frame=f.live?.sample()
                var i=0
                for(r in frame?.regions47.orEmpty().take(4)){
                    val cx=x+i*52*px;i++
                    ink.style=Paint.Style.STROKE;ink.strokeWidth=2*px;ink.color=if(r.ready)f.mint else f.warn
                    val progress=if(r.ready)1f else (r.reference.size.toFloat()/max(1,r.values.size)).coerceIn(0f,.95f)
                    c.drawArc(cx-16*px,topY-16*px,cx+16*px,topY+16*px,-90f,progress*360,false,ink)
                    title(c,"G"+r.id,cx,topY+4*px)
                }
                title(c,if(frame==null || frame.active<0)"Searching" else if(frame.regions47.firstOrNull()?.ready==true)"Tracking" else "Calibrating",w*.78f,topY+4*px)
                if(f.shooting){
                    for(t in f.feed.moments){
                        val age=f.feed.elapsed()-t
                        if(age in 0..10000L){
                            val mx=w*(1f-age/10000f);line(c,mx,y-5*px,mx,y-26*px,f.warn,2f)
                        }
                    }
                    title(c,"−10 s",25*px,y-26*px)
                }
                var prev:Pair<Float,Float>?=null
                for((t,v)in memory){
                    if(!v.isFinite()){prev=null;continue}
                    val xx=w*(1-(f.now-t)/10000f);val yy=y-px*(6+10*v.coerceIn(0f,2f))
                    prev?.let{line(c,it.first,it.second,xx,yy,f.mint,1.3f)};prev=xx to yy
                }
            }
            if(f.panel=="Focus"){
                val x=f.focusX*w;val t=f.focusY*h;ink.style=Paint.Style.STROKE;ink.color=f.tint("Focus",f.mint);ink.strokeWidth=2*px
                c.drawCircle(x,t,21*px,ink)
                if(loupe || f.skin==Instrument30.BRASS) snap?.takeIf{valid}?.let{
                    val sx=(f.focusX*it.width).toInt().coerceIn(15,it.width-15)
                    val sy=(f.focusY*it.height).toInt().coerceIn(15,it.height-15)
                    val dx=if(x>w/2)w*.2f else w*.8f
                    val dy=(t-70*px).coerceAtLeast(top+56*px)
                    c.drawBitmap(it,Rect(sx-15,sy-15,sx+15,sy+15),RectF(dx-50*px,dy-50*px,dx+50*px,dy+50*px),ink)
                }
            }
        }
        val s=f.warning
        if(s.isNotBlank()){ink.color=0xdf341814.toInt();ink.style=Paint.Style.FILL;c.drawRect(0f,top,w,top+25*px,ink);title(c,s,centre,top+17*px,f.warn)}
    }
}

