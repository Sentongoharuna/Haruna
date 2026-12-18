package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.effect.CanvasOverlay
import org.json.JSONObject
import kotlin.math.*

internal fun JSONObject.description47():String {
    val span=if(has("durationMs"))optLong("durationMs").toString()+" ms" else "≥"+optLong("observedMs")+" ms"
    val recovery=if(has("recoveryMs"))optLong("recoveryMs").toString()+" ms" else "unobserved"
    return "G"+optInt("track")+" · "+optString("region")+" · "+optString("direction")+" · "+span+" · recovery "+recovery
}
internal fun JSONObject.measure47():String{
    val unit=optString("unit")
    fun v(s:String)=display27(getDouble(s).toFloat(),unit)
    return v("previous")+" → "+v("current")+"  ·  reference "+v("baseline")+"  ·  Δ "+v("change")+"  ·  quality "+optInt("quality")+"/100"
}

internal fun crop47(bitmap:Bitmap,obj:JSONObject):Rect{
    val side=(obj.optDouble("width",.35)*bitmap.width*.58).toInt().coerceIn(1,min(bitmap.width,bitmap.height))
    val x=(obj.optDouble("x",.5)*bitmap.width-side*.5).toInt().coerceIn(0,bitmap.width-side)
    val y=(obj.optDouble("y",.5)*bitmap.height-side*.5).toInt().coerceIn(0,bitmap.height-side)
    return Rect(x,y,x+side,y+side)
}

/** Render original neighbours by their timestamps alongside the measured event. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class ReviewBurn47(private val app:Context,private val clean:Uri,private val doc:JSONObject):CanvasOverlay(true){
    private val list=doc.notes47().filter{it.optBoolean("selected",true)}.sortedBy{it.getLong("t")}
    private val chapters=doc.optJSONArray("chapters50")?.objects47().orEmpty()
    private val turns=doc.turns47()
    private val guesses=if(turns.isEmpty())doc.optJSONArray("possible51")?.objects47()?.map{Cue47.read(it)}.orEmpty()else emptyList()
    private val summary=doc.line51()
    private val pts=doc.optJSONArray("captions")?.objects47().orEmpty()
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ink=0xff86edd6.toInt()
    private val bg=0xe2091421.toInt()
    private val caption=0xffd9e4ef.toInt()
    private var reader:MediaMetadataRetriever?=null
    private var still:Bitmap?=null
    private var early:Bitmap?=null
    private var late:Bitmap?=null
    private var replay:Bitmap?=null
    private var sampleAt=-1L
    private var at=-1L
    private var index=-1
    private var sampledBefore52=0L;private var sampledAfter52=0L
    public override fun onDraw(canvas:Canvas,presentationTimeUs:Long){
        val ms=presentationTimeUs.coerceAtLeast(0)/1000L
        canvas.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR)
        val u=min(canvas.width,canvas.height)/1080f
        if(u<=0)return
        canvas.save();canvas.scale(u,u)
        val w=canvas.width/u;val h=canvas.height/u
        fun panel(r:RectF){p.style=Paint.Style.FILL;p.color=bg;canvas.drawRoundRect(r,22f,22f,p)}
        fun label(x:Float,y:Float,str:String,size:Float,width:Float,col:Int=Color.WHITE){
            p.typeface=Typeface.create("sans-serif-medium",0);p.color=col;p.textSize=size
            val n=p.breakText(str,true,width,null)
            canvas.drawText(if(n<str.length)str.take(max(0,n-2))+"…" else str,x,y,p)
        }
        while(index>=0 && list[index].getLong("t")>ms)index--
        while(index+1<list.size && list[index+1].getLong("t")<=ms)index++
        val e=list.getOrNull(index)?.takeIf{ms-it.getLong("t")<=max(1900L,it.optLong("returnMs")) &&
            turns.none{q->q.q0>it.getLong("t") && q.q0<=ms}}
        val turn=turns.lastOrNull{it.phase(ms).isNotBlank()}
        val guessed=guesses.lastOrNull{ms in it.q0 until it.a1}
        val q=turn?.phase(ms) ?: guessed?.let{if(ms<it.q1)"Possible question" else "Possible response"}.orEmpty()
        val line=pts.firstOrNull{ms in it.optLong("start") until it.optLong("end")}?.optString("text").orEmpty()
        val phrase=if(doc.optBoolean("captionsEnabled",true))turn?.caption(ms).orEmpty().ifBlank{line} else ""
        panel(RectF(28f,28f,w-28f,112f))
        val ch=chapters.indexOfLast{it.optLong("t")<=ms}
        val name=if(ch<0)"DU   /   INTERVIEW REVIEW" else "REVIEW   /   "+(ch+1)+"    "+chapters[ch].optString("label")
        label(55f,83f,name,33f,w-370f,ink)
        label(w-298f,83f,time47(ms),32f,254f)
        val bottom=h-30f
        val top=bottom-if(w<h)332f else 258f
        panel(RectF(28f,top,w-28f,bottom))
        val length=doc.optLong("duration").coerceAtLeast(1L)
        val rail=top-22
        fun axis(t:Long)=40+(w-80)*(t.toFloat()/length).coerceIn(0f,1f)
        p.strokeWidth=6f;p.color=0xaa081828.toInt();canvas.drawLine(40f,rail,w-40,rail,p)
        p.color=ink;canvas.drawLine(40f,rail,axis(ms),rail,p)
        p.color=0xffffc669.toInt()
        for(n in list)canvas.drawCircle(axis(n.getLong("t")),rail,5f,p)
        p.color=0xff89bfff.toInt()
        for(t in turns)for(v in listOf(t.q0,t.a0))if(v>=0)canvas.drawLine(axis(v),rail-9,axis(v),rail+9,p)
        p.color=0xffb59bf5.toInt()
        for(t in guesses)for(v in listOf(t.q0,t.a0))canvas.drawLine(axis(v),rail-10,axis(v),rail+10,p)
        doc.optJSONArray("marks49")?.let{a->for(i in 0 until a.length())canvas.drawCircle(axis(a.getLong(i)),rail,7f,p)}
        p.color=ink
        for(n in chapters){val cx=axis(n.optLong("t"));canvas.drawLine(cx,rail-10,cx,rail+10,p)}
        p.color=Color.WHITE;canvas.drawCircle(axis(ms),rail,9f,p)
        if(q.isNotBlank() || summary.isNotBlank()){
            panel(RectF(28f,122f,w-28f,177f))
            label(55f,159f,if(q.isBlank())summary else q+"    /    "+summary,25f,w-110,caption)
        }
        val cropSide=bottom-top-36
        var x=54f
        if(e!=null){
            if(at!=e.getLong("t")){
                at=e.getLong("t")
                early?.recycle();late?.recycle();replay?.recycle();replay=null;sampleAt=-1L
                val rd=reader ?: MediaMetadataRetriever().also{reader=it;it.setDataSource(app,clean)}
                early=null
                late=null
                still?.recycle()
                still=runCatching{
                    val r=reader ?:MediaMetadataRetriever().also{reader=it;it.setDataSource(app,clean)}
                    r.readRecognitionFrame(at*1000,1280)
                }.getOrNull()
            }
            // A half-speed source window centred on the bookmark, with separately
            // timed references. The source soundtrack and the movie clock never move.
            val tt=(at-400L+min(550L,(ms-at)/2)).coerceIn(0L,length-1)
            val before52=at-540L+((tt-at+400L)*2/3).coerceIn(0L,390L)
            val after52=at+100L+((tt-at+400L)*2/3).coerceIn(0L,390L)
            if(sampleAt<0L || abs(tt-sampleAt)>=88L){
                early?.recycle();late?.recycle()
                early=if(before52>=0)reader?.readRecognitionFrame(before52*1000,640) else null
                late=if(after52<length)reader?.readRecognitionFrame(after52*1000,640) else null
                sampledBefore52=before52;sampledAfter52=after52
                replay?.recycle();replay=reader?.readRecognitionFrame(tt*1000,960);sampleAt=tt
            }
            val side=if(w<h)174f else 132f
            val y=rail-27-side
            val path=e.optJSONArray("path51")?.objects47().orEmpty()
            panel(RectF(30f,y-36,60+3*side+20,rail-16))
            for((j,pair) in listOf("BEFORE" to early,"0.5× REPLAY" to replay,"AFTER" to late).withIndex()){
                val img=pair.second
                val left=44+j*(side+10)
                val sourceTime=when(j){0->sampledBefore52;1->sampleAt;else->sampledAfter52}
                if(img==null){label(left,y+side/2,if(sourceTime<0||sourceTime>=length)"Outside take" else "Unavailable",18f,side,caption);continue}
                label(left,y-10,pair.first,17f,side,ink)
                val target=path.minByOrNull{abs(it.optLong("t")-sourceTime)}?.takeIf{abs(it.optLong("t")-sourceTime)<165L}
                val sample=if(target==null && path.isNotEmpty()){
                    val w0=min(img.width,img.height)
                    Rect((img.width-w0)/2,(img.height-w0)/2,(img.width+w0)/2,(img.height+w0)/2)
                }else crop47(img,target ?:e)
                p.color=Color.WHITE;canvas.drawBitmap(img,sample,RectF(left,y,left+side,y+side),p)
                p.color=bg;canvas.drawRect(left,y+side-25,left+side,y+side,p)
                label(left+4,y+side-6,time47(sourceTime),18f,side-7,ink)
            }
            still?.let{b->
                val dest=RectF(46f,top+18,46f+cropSide,bottom-18)
                val rect=crop47(b,e)
                p.color=Color.WHITE;canvas.drawBitmap(b,rect,dest,p)
                val cx=dest.left+(e.getDouble("x").toFloat()*b.width-rect.left)*cropSide/rect.width()
                val cy=dest.top+(e.getDouble("y").toFloat()*b.height-rect.top)*cropSide/rect.height()
                p.color=ink;p.strokeWidth=3f;p.style=Paint.Style.STROKE
                canvas.drawCircle(cx,cy,15f,p);p.style=Paint.Style.FILL
                x=dest.right+24
            }
        }
        val usable=w-x-56f
        val scale=(bottom-top)/6.2f
        label(x,top+scale,if(e==null)"TRACK   /   "+list.size+" SELECTED EVENTS" else
            "EVENT STILL   "+time47(at)+"   /   G"+e.optInt("track"),25f,usable,ink)
        label(x,top+scale*2,if(e==null)q.ifBlank{"No active bookmark"} else e.optString("region")+"  ·  "+e.optString("direction"),34f,usable)
        if(e!=null){
            label(x,top+scale*3,e.measure47(),23f,usable,caption)
            label(x,top+scale*4,e.description47().substringAfter(e.optString("direction")+" · "),23f,usable,caption)
        }else{
            label(x,top+scale*3,"Top change   "+doc.optJSONObject("summary51")?.optString("highlight").orEmpty(),25f,usable,caption)
            label(x,top+scale*4,"Physical movement only",23f,usable,caption)
        }
        val cap=if(doc.optBoolean("captionsEnabled",true))phrase.ifBlank{turn?.question.orEmpty()} else ""
        val step=max(1,(usable/16).toInt())
        val chunks=cap.chunked(step*2)
        val text=if(chunks.isEmpty())"" else chunks[((ms-(turn?.q0 ?:0))/3500L%chunks.size).toInt()]
        label(x,top+scale*5,text.take(step),26f,usable,ink)
        label(x,top+scale*5.8f,text.drop(step),24f,usable,caption)
        canvas.restore()
    }
    override fun release(){
        early?.recycle();late?.recycle();replay?.recycle()
        still?.recycle();still=null
        try{reader?.release()}finally{reader=null;super.release()}
    }
}

