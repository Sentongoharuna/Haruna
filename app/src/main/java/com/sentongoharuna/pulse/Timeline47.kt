package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.*

data class Cue47(val q0:Long,val q1:Long,val a0:Long,val a1:Long,val question:String="",val answer:String="",val flag:Boolean=false){
    fun json()=JSONObject().put("q0",q0).put("q1",q1).put("a0",a0).put("a1",a1)
        .put("question",question).put("answer",answer).put("flag",flag)
    fun phase(ms:Long)=when{
        ms in q0 until q1->"Question"
        a0>=0 && ms in a0 until a1->"During answer"
        a0>=0 && ms in max(q0,a0-1500) until a0->"Before answer"
        a1>=0 && ms in a1 until a1+1500->"After answer"
        else->""
    }
    fun caption(ms:Long):String=when{
        ms in q0 until q1->"Q   /   "+question.ifBlank{"Question"}
        a0>=0 && ms in a0 until a1->"A   /   "+answer.ifBlank{"Answer"}
        else->""
    }
    companion object{
        fun read(o:JSONObject)=Cue47(o.getLong("q0"),o.getLong("q1"),o.getLong("a0"),o.getLong("a1"),
            o.optString("question"),o.optString("answer"),o.optBoolean("flag"))
    }
}

internal class Turns47{
    private var script=listOf<String>()
    private val done=mutableListOf<Cue47>()
    private val current=mutableListOf<Long>()
    private val stars=mutableSetOf<Int>()
    val index119 get()=done.size
    val size119 get()=script.size
    val stage119 get()=current.size
    val last119 get()=done.lastOrNull()
    val current119 get()=script.getOrNull(done.size).orEmpty()
    val next119 get()=script.getOrNull(done.size+1)
    fun elapsed119(now:Long)=current.lastOrNull()?.let{(now-it).coerceAtLeast(0L)}?:0L
    fun star119():Boolean{
        val n=done.size
        if(!stars.add(n)){stars.remove(n);return false}
        return true
    }
    val starred119 get()=done.size in stars
    fun defer119():Boolean{
        if(current.isNotEmpty() || next119==null)return false
        val item=current119
        script=script.toMutableList().apply{removeAt(done.size);add(item)}
        val pending=stars.filter{it>=done.size}
        stars.removeAll(pending.toSet())
        stars.addAll(pending.map{if(it==done.size)script.lastIndex else it-1})
        return true
    }
    fun insert119(text:String){
        val pos=done.size+if(current.isEmpty())0 else 1
        val items=script.toMutableList()
        while(items.size<pos)items.add("")
        items.add(pos,text)
        val later=stars.filter{it>=pos}
        stars.removeAll(later.toSet());stars.addAll(later.map{it+1})
        script=items
    }
    fun review119(end:Long)=finish(end).mapIndexed{i,cue->cue.copy(flag=i in stars)}
    fun reset(text:String){stars.clear();script=text.lines().map{it.trim()}.filter{it.isNotBlank()};done.clear();current.clear()}
    fun prompt116(text:String,rolling:Boolean):String {
        val items=if(rolling)script else text.lineSequence().map{it.trim()}.filter{it.isNotEmpty()}.toList()
        val n=if(rolling)done.size else 0
        val cue=if(rolling)hint() else "Ready"
        return items.getOrNull(n)?.let{"Q${n+1}/${items.size}   "+it.take(125)+"   ·   "+cue}
            ?:if(items.isEmpty())cue else "Questions complete"
    }
    fun phase117():String?=when(current.size){
        1->"Q"+(done.size+1)+"   Question"
        3->"Q"+(done.size+1)+"   Answer"
        else->null
    }
    fun hint()=listOf("Start question","End question","Start answer","End answer")[current.size]
    fun tap(ms:Long){
        if(ms<0 || current.isNotEmpty() && ms-current.last()<80)return
        current+=ms
        if(current.size==4){done+=Cue47(current[0],current[1],current[2],ms,script.getOrNull(done.size).orEmpty());current.clear()}
    }
    fun finish(end:Long):List<Cue47>{
        if(current.isEmpty())return done.toList()
        val t=max(current.last(),end)
        return done+Cue47(current[0],current.getOrElse(1){t},current.getOrElse(2){-1L},if(current.size>=3)t else -1L,script.getOrNull(done.size).orEmpty())
    }
}
internal fun JSONArray.objects47()=(0 until length()).mapNotNull{optJSONObject(it)}
internal fun JSONObject.turns47()=optJSONArray("turns")?.objects47()?.map{Cue47.read(it)}.orEmpty()
internal fun JSONObject.notes47()=optJSONArray("events")?.objects47().orEmpty()
internal fun JSONObject.at47(ms:Long)=turns47().lastOrNull{it.phase(ms).isNotBlank()}
internal fun JSONObject.save47(c:Context){
    val key=getString("id")
    val f=android.util.AtomicFile(Store47.file(c,key,".json"))
    val stream=f.startWrite()
    try{stream.write(toString().toByteArray());f.finishWrite(stream)}
    catch(e:Exception){f.failWrite(stream);throw e}
}
internal object Store47{
    fun file(c:Context,id:String,end:String):File{
        require(id.matches(Regex("[0-9a-f-]{36}")) && end.matches(Regex("[.a-z0-9_-]+")))
        return File(File(c.noBackupFilesDir,"du47").apply{mkdirs()},id+end)
    }
    fun read(c:Context,meta:JSONObject)=runCatching{JSONObject(android.util.AtomicFile(file(c,meta.getString("id47"),".json")).readFully().toString(Charsets.UTF_8))}.getOrNull()
    fun erase(c:Context,id:String){
        if(!id.matches(Regex("[0-9a-f-]{36}")))return
        File(c.noBackupFilesDir,"du47").listFiles()?.filter{it.name.startsWith(id+".")}?.forEach{it.delete()}
        File(c.cacheDir,"camera-reports").listFiles()?.filter{it.name.startsWith(id+".")}?.forEach{it.delete()}
    }
    fun link(c:Context,analysis:Uri,review:Uri){
        val pref=c.duSharedPreferences("interview27.takes",0)
        val meta=JSONObject(pref.getString(analysis.toString(),null) ?:return)
        meta.put("review47",review.toString())
        pref.edit().putString(analysis.toString(),meta.toString()).commit()
    }
    fun compare(a:String,b:String):String{
        if(a.isBlank() || b.isBlank())return "Enter both answers for comparison"
        fun numbers(s:String)=Regex("""[-+]?\d[\d,.]*\d|\d""").findAll(s).map{it.value}.toSet()
        fun negative(s:String)=Regex("""(?i)\b(no|not|never|none|cannot|denied|without)\b|n['’]t\b""").containsMatchIn(s)
        val x=numbers(a);val y=numbers(b)
        return when{
            a.trim().equals(b.trim(),true)->"Same wording"
            x.isNotEmpty() && y.isNotEmpty() && x!=y->"Different numbers · "+x.joinToString()+" versus "+y.joinToString()+" · check the context"
            negative(a)!=negative(b)->"Negation differs · review both statements"
            else->"Different wording · compare the context"
        }
    }
}

/** Record the strongest new regional change per track. End and return are measured separately.
 * An unfinished movement stays open. A tracking gap never counts as recovery. */
internal class Trace47(private val app:Context,private val plan:Plan27){
    val id=UUID.randomUUID().toString()
    val events=JSONArray()
    val data=JSONObject().put("id",id).put("events",events).put("turns",JSONArray(plan.cues47.map{it.json()}))
        .put("attachments",JSONArray()).put("note","Observable movement only. Tracking quality is an image quality estimate.")
    private val open=mutableMapOf<Int,JSONObject>()
    private val previous=mutableMapOf<Int,Long>()
    private var first=true
    private var writer:java.io.BufferedWriter?=null
    private var previousMs=-1L
    private var rows=0
    private val summary=Summary51()
    private val path=ArrayDeque<Pair<Long,List<Region47>>>()
    private val activePaths=mutableListOf<JSONObject>()
    private fun follow(e:JSONObject,ms:Long,regions:List<Region47>){
        val region=regions.firstOrNull{it.id==e.optInt("track")} ?:return
        val s=Signal27.valueOf(e.getString("key"))
        val point=region.dots.getOrNull(s.point) ?:return
        val span=region.dots.take(478).run{maxOf{it.x}-minOf{it.x}}
        e.getJSONArray("path51").put(JSONObject().put("t",ms).put("width",span.toDouble())
            .put("x",point.x.toDouble()).put("y",point.y.toDouble()))
    }
    fun sample(f:Frame27){
        if(f.ms<=previousMs)return
        previousMs=f.ms
        summary.accept(f)
        val now=f.ms
        if(plan.on("Local report")){
            val out=writer ?: Store47.file(app,id,".samples").bufferedWriter().also{writer=it}
            if(first){out.appendLine("time_ms,guest,primary,region,reading,unit,reference,normalised_change,tracking_quality_100,x_fraction,y_fraction");first=false}
            for(r in f.regions47)for((s,x) in r.values){
                val p=r.dots.getOrNull(s.point) ?:continue
                out.appendLine(listOf(now,r.id,if(r===f.regions47.first())1 else 0,s.name,x,s.unit.trim(),r.reference[s] ?: "",r.ratios[s] ?: "",r.quality[s] ?: "",p.x,p.y).joinToString(","))
                rows++
            }
        }
        if(!plan.on("Auto bookmarks") || !plan.on("Baseline events"))return
        while(path.isNotEmpty() && now-path.first().first>450L)path.removeFirst()
        path.addLast(now to f.regions47)
        activePaths.removeAll{now-it.optLong("t")>650L}
        for(e in activePaths)follow(e,now,f.regions47)
        for(r in f.regions47){
            val earlier=previous.put(r.id,now)
            if(earlier!=null && now-earlier>420)open.remove(r.id)
            val before=open[r.id]
            if(before!=null){
                val s=Signal27.valueOf(before.getString("key"))
                val level=r.ratios[s]
                if(level==null || (r.quality[s] ?:0)<50){open.remove(r.id);continue}
                if(!before.has("durationMs") && level<.75f)before.put("durationMs",now-before.getLong("t"))
                if(level<.45f){
                    before.put("returnMs",now-before.getLong("t"))
                    before.put("recoveryMs",now-before.getLong("t")-before.optLong("durationMs",0))
                    open.remove(r.id)
                }
                if(level>=.75f && !before.has("durationMs"))before.put("observedMs",now-before.getLong("t"))
                if(before.has("durationMs") && level>=1f)open.remove(r.id) else continue
            }
            val s=r.peak() ?:continue
            val ratio=r.ratios[s] ?:continue
            val was=r.previous[s] ?:continue
            val value=r.values[s] ?:continue
            val ref=r.reference[s] ?:continue
            if(ratio<1 || !r.ready)continue
            val pt=r.dots[s.point]
            val box=f.boxes.getOrNull(f.guests.indexOf(r.id))
            val direction=when{
                s.name.startsWith("CHEEK") || s.name.startsWith("CORNER") || s.name.startsWith("UP_") || s.name.startsWith("LOW_") || s==Signal27.CHIN->if(value>ref)"down" else "up"
                s==Signal27.SIDE || s.name.startsWith("IRIS") || s.name.startsWith("PUPIL")->if(value>ref)"right" else "left"
                else->if(value>ref)"increase" else "decrease"
            }
            val obj=JSONObject().put("t",now).put("track",r.id).put("key",s.name).put("region",s.title)
                .put("x",pt.x.toDouble()).put("y",pt.y.toDouble()).put("width",(box?.width() ?: .25f).toDouble())
                .put("previous",was.toDouble()).put("current",value.toDouble()).put("unit",s.unit)
                .put("baseline",ref.toDouble()).put("change",(value-ref).toDouble()).put("ratio",ratio.toDouble())
                .put("direction",direction).put("quality",r.quality[s]).put("selected",true).put("observedMs",0)
                .put("text","G"+r.id+" · "+s.title+"   "+display27(was,s.unit)+" → "+display27(value,s.unit))
            obj.put("path51",JSONArray())
            for((at,regions) in path)follow(obj,at,regions)
            activePaths.add(obj)
            open[r.id]=obj;events.put(obj)
        }
    }
    fun finish(ms:Long):JSONObject{
        writer?.close();writer=null
        summary.finish(data)
        data.put("duration",ms).put("sampleRows",rows)
        return data
    }
    fun close(){writer?.close();writer=null}
}

