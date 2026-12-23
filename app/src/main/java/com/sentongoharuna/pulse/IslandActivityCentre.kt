package com.sentongoharuna.pulse

import android.os.SystemClock
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** Process-local task summaries. No file names or destinations appear above another app. */
internal object IslandActivityCentre {
    private val ids=AtomicLong()
    private data class Task(val page:DevelopUgandaCameraPage?,val text:String,val expires:Long,
                            val engine:WeakReference<Transformer>?,val done:Boolean)
    private val tasks=ConcurrentHashMap<Long,Task>()
    fun begin(text:String,page:DevelopUgandaCameraPage?=null,engine:Transformer?=null):Long{
        val id=ids.incrementAndGet()
        tasks[id]=Task(page,text,SystemClock.elapsedRealtime()+3_600_000L,engine?.let{WeakReference(it)},false)
        prune()
        return id
    }
    fun update(id:Long,text:String,engine:Transformer?=null,done:Boolean=false){
        val old=tasks[id] ?:return
        tasks[id]=Task(old.page,text,SystemClock.elapsedRealtime()+(if(done)45_000L else 3_600_000L),engine?.let{WeakReference(it)},done)
    }
    fun end(id:Long,text:String){
        val kind=when{
            text.contains("fail",true)||text.contains("error",true)->"Processing error"
            text.contains("cancel",true)->"Processing cancelled"
            else->"Processing finished"
        }
        History93.record(kind,"Deliveries")
        update(id,text,null,true)
    }
    fun cancel(engine:Transformer?) {
        if(engine!=null)tasks.entries.filter{it.value.engine?.get()===engine}.forEach{end(it.key,"Export cancelled")}
    }
    fun dismiss(id:Long){tasks.remove(id)}
    private fun prune(){
        val now=SystemClock.elapsedRealtime()
        for((key,value) in tasks)if(now>value.expires || (value.engine!=null && value.engine.get()==null))tasks.remove(key,value)
    }
    fun deliveries(list:List<DevelopUgandaQueuedDelivery>,page:DevelopUgandaCameraPage,showDone:Boolean,now:Long):List<String>{
        return list.filter{it.mode==null || it.mode==page}.sortedByDescending{it.updatedMs}.mapNotNull{item->
            val age=now-item.updatedMs
            when(item.state){
                DevelopUgandaDeliveryState.SENDING -> if(item.bytesTotal>0)"Upload  "+(100.0*item.bytesSent/item.bytesTotal).toInt().coerceIn(0,100)+"%" else "Uploading"
                DevelopUgandaDeliveryState.VERIFYING -> "Verifying upload"
                DevelopUgandaDeliveryState.QUEUED -> "Upload queued"
                DevelopUgandaDeliveryState.RETRYING -> "Upload retrying"
                DevelopUgandaDeliveryState.DELIVERED -> if(showDone && age in 0..60000L)"Upload delivered" else null
                DevelopUgandaDeliveryState.BLOCKED -> "Upload needs attention"
                DevelopUgandaDeliveryState.FAILED -> "Upload failed"
            }
        }.distinct()
    }
    fun lines(page:DevelopUgandaCameraPage,flags:IslandOptions,queue:List<DevelopUgandaQueuedDelivery>):List<String>{
        if(!flags.on("jobs"))return emptyList()
        prune()
        val live=mutableListOf<String>();val finished=mutableListOf<String>()
        if(flags.on("exports"))for((_,task)in tasks.toList().sortedByDescending{it.first}){
            if(task.page!=null && task.page!=page)continue
            if(task.done){if(flags.on("completed"))finished+=task.text;continue}
            val engine=task.engine?.get()
            val percent=engine?.let{t->runCatching{
                val h=ProgressHolder()
                if(t.getProgress(h)==Transformer.PROGRESS_STATE_AVAILABLE)"  "+h.progress+"%" else ""
            }.getOrNull()}.orEmpty()
            live+=task.text+percent
        }
        if(flags.on("uploads"))live+=deliveries(queue,page,flags.on("completed"),System.currentTimeMillis())
        return (live+finished).distinct().take(5)
    }
}
