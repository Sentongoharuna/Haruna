package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.effect.CanvasOverlay
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/** Read upright frames at source timestamps. Preview crop, delays and dropped preview frames
 * cannot change encoded positions. Only publish the report after the output passes verification. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class InterviewExport27(private val app:Context,private val source:Uri,private val plan:Plan27,private val duration47:Long=0L,private val captions47:List<DevelopUgandaCaptionCue> = emptyList()):CanvasOverlay(true) {
    private val trace47=Trace47(app,plan)
    val doc47 get()=trace47.data
    private var reader:MediaMetadataRetriever?=null
    private val tracking=Motion27(app)
    private val art=Graphics27()
    private val board=if(plan.on("Full interview board"))BurnBoard49(duration47) else null
    private var last:Frame27?=null
    private val events=JSONArray()
    private val file=File(app.cacheDir,"take-"+UUID.randomUUID()+".csv")
    private var out:java.io.BufferedWriter?=null
    @Volatile private var count=0
    fun verify48(encoded:File){
        board?.verify(encoded,plan)
        check(count>0){if(plan.requireTap && plan.picks.isEmpty())"No guest selected. Use Rebuild last interview." else "No face tracked. Check the light and face angle."}
    }
    fun discard48(){
        runCatching{file.delete();Store47.file(app,trace47.id,".samples").delete()}
    }
    private var eventAt=-1L
    private var nearCapture=0
    private var decoded52=0
    private var released=false
    override fun onDraw(canvas:Canvas,presentationTimeUs:Long)=compose50(canvas,presentationTimeUs,null)
    fun compose50(canvas:Canvas,presentationTimeUs:Long,decoded:Bitmap?){
        val now=presentationTimeUs.coerceAtLeast(0)/1000
        val past=last
        if(board!=null || past==null || plan.on("Every export frame") || now<past.ms || now-past.ms>=62 || plan.picks.any{it.ms>past.ms && it.ms<=now}){
            val input=if(decoded!=null)null else reader?:MediaMetadataRetriever().also{reader=it;it.setDataSource(app,source)}
            val bitmap=decoded ?: requireNotNull(requireNotNull(input).readRecognitionFrame(presentationTimeUs,if(board==null)820 else maxOf(1080,minOf(1920,maxOf(canvas.width,canvas.height))))){"Interview frame unavailable"}
            val frame=try{
                val sample=tracking.read(bitmap,now,plan,board!=null)
                if(board!=null){
                    canvas.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR)
                    board.draw(canvas,sample,plan,presentationTimeUs,bitmap)
                }
                sample
            }finally{if(decoded==null)bitmap.recycle()}
            if(past?.detail!==frame.detail)past?.detail?.recycle()
            decoded52++
            val index=plan.capture52.binarySearch(now)
            val pos=if(index<0)-index-1 else index
            if(listOfNotNull(plan.capture52.getOrNull(pos),plan.capture52.getOrNull(pos-1)).any{kotlin.math.abs(now-it)<=50L})nearCapture++
            trace47.sample(frame)
            last=frame
            if(frame.active>=0)count++
            if(plan.on("Local report")){
                val writer=out?:file.bufferedWriter().also{
                    out=it;it.write("elapsed_ms,track,faces,state,"+Signal27.entries.joinToString(","){s->s.title+" ("+s.unit+")"}+",event\n")
                }
                writer.write("$now,${if(frame.active>=0)frame.track else ""},${frame.boxes.size},${frame.status},")
                writer.write(Signal27.entries.joinToString(","){s->frame.values[s]?.let{display27(it)}?:""})
                writer.write(","+(frame.event?.takeIf{it.ms==now}?.message?:"")+"\n")
            }
            frame.event?.let{e->
                if(plan.on("Auto bookmarks") && e.ms>eventAt){
                    events.put(JSONObject().put("t",e.ms).put("text",e.message));eventAt=e.ms
                }
            }
        }
        if(board!=null)return
        canvas.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR)
        art.draw(canvas,requireNotNull(last),plan,now)
    }
    private var prepared52=false
    @Synchronized fun timeline52(speech:Speech51?):JSONObject {
        if(!prepared52){
            val doc=trace47.finish(duration47)
            if(plan.speech51)speech?.attach(doc)
            Chapters50.prepare(doc,plan)
            doc.put("marks49",JSONArray(plan.marks))
            doc.put("captions",JSONArray(captions47.map{JSONObject().put("start",it.startMs).put("end",it.endMs).put("text",it.text)}))
            doc.put("captionsEnabled",plan.on("Question captions"))
            prepared52=true
        }
        return doc47
    }
    @Synchronized fun publish(uri:Uri,speech:Speech51?=null,job51:String="") {
        out?.flush()
        val dir=File(app.filesDir,"interviews27").apply{mkdirs()}
        val report=if(plan.on("Local report") && file.exists()) {
            val safe=File(dir,UUID.randomUUID().toString()+".csv")
            file.copyTo(safe);file.delete();safe.name
        }else ""
        val doc=timeline52(speech)
        board?.let{doc.put("burn49",it.record())}
        doc.put("audit52",JSONObject().put("previewElapsedMs",JSONArray(plan.capture52))
            .put("decoded",decoded52).put("withoutPreviewWithin50ms",decoded52-nearCapture))
        doc.save47(app)
        val meta=JSONObject().put("job51",job51).put("uri",uri.toString()).put("source",source.toString()).put("count",count)
            .put("id47",trace47.id).put("events",if(plan.on("Baseline events"))trace47.events else events).put("report",report).put("time",System.currentTimeMillis())
        val saved=app.duSharedPreferences("interview27.takes",0)
        saved.edit().putString(uri.toString(),meta.toString()).putString("last",uri.toString()).commit()
    }
    override fun release(){
        if(!released){
            released=true
            synchronized(this){out?.close();out=null;trace47.close()}
            try{board?.release();tracking.close()}finally{reader?.release();reader=null;super.release()}
        }
    }
}
