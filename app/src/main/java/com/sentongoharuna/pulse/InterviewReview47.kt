package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.OpenableColumns
import android.view.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import org.json.*
import java.util.UUID
import kotlin.math.*

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class Desk47(private val a:DevelopUgandaCameraActivity,private val meta:JSONObject,private val doc:JSONObject,
                     private val rolling:()->Boolean,private val refresh:()->Unit){
    private val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
    private val clean=Uri.parse(meta.getString("source"))
    private val analysis=Uri.parse(meta.getString("uri"))
    private val body=stack()
    private val scroll=ScrollView(a)
    private val mint=0xff84e3cd.toInt()
    private val blue=0xffa7c5e8.toInt()
    private val white=0xfff2f7ff.toInt()
    private val videos=mutableListOf<VideoView>()
    private val maxMs=doc.optLong("duration")
    private var generation=0
    private var filter=""
    private var anchor:Cue47?=null
    private var exporting=false
    private val picker=a.activityResultRegistry.register("du47"+UUID.randomUUID(),ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)runCatching{
            a.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val name=a.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}
            doc.getJSONArray("attachments").put(JSONObject().put("name",name ?: "Document").put("uri",uri.toString()).put("status","Unverified attachment"))
            save();files()
        }.onFailure{toast("Cannot retain access to this file")}
    }
    private fun save(){doc.save47(a)}
    private fun dp(x:Int)=a.px15(x)
    private fun stack()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun toast(s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    private fun row(box:LinearLayout=body)=LinearLayout(a).also{box.addView(it,-1,-2)}
    private fun label(s:String,size:Int,col:Int)=TextView(a).apply{
        text=s;setTextColor(col);textSize=size.toFloat();setPadding(dp(8),dp(7),dp(8),dp(7))
    }
    private fun line(s:String,col:Int=blue,size:Int=14)=label(s,size,col).also{body.addView(it,-1,-2)}
    private fun button(box:LinearLayout,s:String,tag47:String="",click:()->Unit){
        val v=label(s,14,white).apply{
            tag="i47_"+tag47;gravity=Gravity.CENTER;minHeight=dp(44)
            background=GradientDrawable().apply{setColor(0xff142635.toInt());setStroke(dp(1),0xff3d5769.toInt());cornerRadius=dp(12).toFloat()}
            setOnClickListener{performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);click()}
        }
        box.addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    private fun input(h:String,s:String="",box:LinearLayout=body)=EditText(a).apply{
        hint=h;setText(s);setTextColor(white);setHintTextColor(blue);textSize=15f;box.addView(this,-1,-2)
    }
    private fun clear(){
        generation++;videos.forEach{it.stopPlayback()};videos.clear();body.removeAllViews();scroll.scrollTo(0,0)
    }
    private fun start(s:String){clear();line(s,mint,19)}
    fun show(position53:Long?=null){
        val p=stack().apply{setBackgroundColor(0xff09141f.toInt());setPadding(dp(9),dp(10),dp(9),dp(10))}
        val nav=row(p)
        button(nav,"Timeline","timeline"){timeline()}
        button(nav,"Speech","speech"){speech()}
        button(nav,"Files","files"){files()}
        button(nav,"Close","close"){dialog.dismiss()}
        scroll.addView(body,-1,-2);p.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(p)
        dialog.setOnDismissListener{clear();picker.unregister();refresh()}
        dialog.show();dialog.window?.setLayout(-1,-1)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        if(position53==null)timeline() else clip(position53,minOf(maxMs,position53+5000L))
    }
    private fun timeline(){
        val all=doc.notes47()
        start("Interview   /   "+time47(maxMs))
        line(all.size.toString()+" movement events     ·     "+doc.optInt("sampleRows")+" readings")
        if(doc.has("summary51")){
            line(doc.line51(),mint)
            button(row(),"Measurement summary","summary51"){
                start("Measurement summary")
                button(row(),"Timeline"){timeline()}
                val summary=doc.getJSONObject("summary51")
                line(doc.line51(),white,16)
                line("Largest change relative to baseline    "+summary.optString("highlight"),mint)
                line(summary.optInt("lowLight").toString()+" tracked frames used exposure assistance. Track numbers may restart after a gap.")
                line("Q estimates visibility from face size, track continuity, head angle and clipping. Scores below 50 are weak. A dash means unavailable. Zero is a measured value.")
                line("References require a stable guest. Rates need enough observation time. Occlusion, dim light, side views or missing shoulders can leave individual signals unavailable.")
                doc.optJSONArray("previewTimes53")?.let{points->
                    var gap=0L;var last=0L
                    for(i in 0 until points.length()){
                        val at=points.getJSONArray(i).optLong(0)
                        gap=maxOf(gap,at-last);last=at
                    }
                    if(points.length()>0)line("Live preview   ·   "+points.length()+" samples   ·   longest observed interval "+gap+" ms. Export checks the recorded frames independently.")
                }
                val items=summary.getJSONArray("ranges").objects47()
                fun showRanges(i:Int){
                    val next=min(i+56,items.size)
                    for(j in i until next)line(items[j].range51(),if(items[j].optInt("quality")<50)0xffffc478.toInt() else white)
                    if(next<items.size){val r=row();button(r,"More readings"){body.removeView(r);showRanges(next)}}
                }
                showRanges(0)
            }
        }
        button(row(),"Session and private notes","session53"){
            start("Private notes")
            val name=input("Session title",doc.optString("session53"))
            val time=input("Position in milliseconds","0")
            val memo=input("Note for this moment")
            button(row(),"Save"){
                val at=time.text.toString().toLongOrNull()
                if(at==null || at !in 0L..maxMs)toast("Use a position inside this take")
                else{
                    doc.put("session53",name.text.toString().trim())
                    val notes=doc.optJSONArray("notes53") ?: JSONArray()
                    if(memo.text.isNotBlank())notes.put(JSONObject().put("t",at).put("text",memo.text.toString().trim()))
                    doc.put("notes53",notes);save();timeline()
                }
            }
            for((i,m) in doc.optJSONArray("notes53")?.objects47().orEmpty().withIndex()){
                val t=m.optLong("t")
                val actions=row()
                button(actions,time47(t)+" "+m.optString("text")){clip(t,minOf(t+5000L,maxMs))}
                button(actions,"Delete"){doc.getJSONArray("notes53").remove(i);save();timeline()}
            }
            button(row(),"Return to timeline"){timeline()}
        }
        val field=input("Search speech, questions and regions",filter)
        val go=row()
        button(go,"Search","search"){filter=field.text.toString().trim();timeline()}
        button(go,"Add interval","add"){edit(null)}
        button(go,"Compare","pair"){choose()}
        if(doc.optJSONArray("chapters50")!=null)button(row(),"Chapters and close-ups","chapters50"){chapters50()}
        val list=mutableListOf<Pair<Long,()->Unit>>()
        val turns=doc.turns47()
        for((i,q)in turns.withIndex()){
            if(!(q.question+" "+q.answer).contains(filter,true))continue
            list.add(q.q0 to {
                line("Q"+(i+1)+"     "+time47(q.q0)+" — "+time47(q.q1)+if(q.flag)"     FLAGGED" else "",mint)
                line(q.question.ifBlank{"Question "+(i+1)},white,16)
                if(q.a0>=0){
                    line("Answer   "+time47(q.a0)+" — "+time47(q.a1)+"   ·   "+(q.a0-q.q1)+" ms delay")
                    if(q.answer.isNotBlank())line(q.answer,white)
                }
                val details54=line("Question "+time47(q.q0)+"    ·    "+(q.q1-q.q0)+" ms"+if(q.a0>=0)"     Answer "+(q.a1-q.a0)+" ms" else "     Answer unavailable",mint)
                details54.visibility=View.GONE
                button(row(),"Timing details    ▾"){details54.visibility=if(details54.visibility==View.GONE)View.VISIBLE else View.GONE}
                val r=row()
                button(r,"Edit / flag","edit"+i){edit(q)}
                button(r,"Play","play"+i){play(q)}
                button(r,"Readings","read"+i){phases(q)}
            })
        }
        for((i,e) in all.withIndex()){
            val ms=e.getLong("t")
            val q=doc.at47(ms)
            if(!(e.optString("text")+" "+q?.question+" "+q?.answer).contains(filter,true))continue
            list.add(ms to {
                button(row(),time47(ms)+"    "+e.optString("text")+"\n"+(q?.phase(ms) ?: "Movement")+"    ·    "+e.optInt("quality")+"/100"+if(!e.optBoolean("selected",true))"    /    Hidden" else "","event"+i){inspect(e)}
            })
        }
        for(c in doc.optJSONArray("captions")?.objects47().orEmpty())if(c.optString("text").contains(filter,true)){
            val ms=c.optLong("start");list.add(ms to {button(row(),time47(ms)+"    "+c.optString("text")){clip(ms,c.optLong("end"))}})
        }
        if(filter.isNotBlank())for(c in doc.optJSONArray("draftLines51")?.objects47().orEmpty()){
            if(c.optString("text").contains(filter,true)){
                val ms=c.optLong("start")
                list.add(ms to {button(row(),"Draft    "+time47(ms)+"    "+c.optString("text")){clip(ms,c.optLong("end"))}})
            }
        }
        list.sortBy{it.first}
        if(list.isEmpty())line("No matching timed entries. Add a question interval or open Speech.")
        fun page(i:Int){
            val next=min(i+30,list.size)
            for(j in i until next)list[j].second()
            if(next<list.size){
                val b=row()
                button(b,"More entries"){body.removeView(b);page(next)}
            }
        }
        page(0)
    }
    private fun chapters50(offset:Int=0){
        start("Chapters   /   "+time47(maxMs))
        val epoch=generation
        val chapters=doc.optJSONArray("chapters50")?.objects47().orEmpty()
        val events=doc.notes47().associateBy{it.optLong("t")}
        val r=row()
        button(r,"Timeline"){timeline()}
        if(offset>0)button(r,"Earlier"){chapters50(max(0,offset-12))}
        if(offset+12<chapters.size)button(r,"More"){chapters50(offset+12)}
        val shots=chapters.drop(offset).take(12).mapIndexed{i,item->
            val t=item.optLong("t")
            val end=chapters.getOrNull(offset+i+1)?.optLong("t")?:maxMs
            val bar=row()
            val img=ImageView(a).apply{scaleType=ImageView.ScaleType.CENTER_CROP;setOnClickListener{clip(t,end)}}
            bar.addView(img,dp(88),dp(66))
            button(bar,time47(t)+"    "+item.optString("label")){clip(t,end)}
            Pair(t,img)
        }
        Thread({
            val rd=MediaMetadataRetriever()
            try{
                rd.setDataSource(a,clean)
                for((t,img) in shots){
                    if(epoch!=generation)break
                    val b=rd.readRecognitionFrame(t*1000,480)?:continue
                    val cut=events[t]?.let{crop47(b,it)}
                    val pic=if(cut==null)b else Bitmap.createBitmap(b,cut.left,cut.top,cut.width(),cut.height())
                    if(pic!==b)b.recycle()
                    img.post{if(epoch==generation)img.setImageBitmap(pic) else pic.recycle()}
                }
            }catch(e:Exception){android.util.Log.w("DU50","Chapter thumbnails",e)}finally{rd.release()}
        },"du-chapters").start()
    }
    private fun edit(q:Cue47?){
        start("Question and answer   /   elapsed ms")
        val question=input("Question",q?.question.orEmpty())
        val answer=input("Answer",q?.answer.orEmpty())
        fun number(s:String,v:Long?)=input(s,v?.takeIf{it>=0}?.toString().orEmpty()).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER}
        line("Question begins and ends")
        val t0=number("Start (ms)",q?.q0);val t1=number("End (ms)",q?.q1)
        line("Answer begins and ends   /   leave both blank for no answer")
        val t2=number("Start (ms)",q?.a0);val t3=number("End (ms)",q?.a1)
        val flag=CheckBox(a).apply{text="Flag answer for further review";setTextColor(mint);isChecked=q?.flag==true}
        body.addView(flag)
        button(row(),"Save interval","save"){
            val times=listOf(t0,t1,t2,t3).map{it.text.toString().toLongOrNull() ?: -1L}
            val (u,v,x,y)=times
            if(u<0 || v<=u || v>maxMs || !(x==-1L && y==-1L || x>=u && y>x && y<=maxMs)){toast("Check start and end times against "+maxMs+" ms");return@button}
            val t=Cue47(u,v,x,y,question.text.toString().trim(),answer.text.toString().trim(),flag.isChecked)
            val updated=doc.turns47().toMutableList()
            if(q!=null)updated.remove(q)
            updated+=t
            doc.put("turns",JSONArray(updated.sortedBy{it.q0}.map{it.json()}));save();filter="";timeline()
        }
        if(q!=null)button(row(),"Remove this interval"){
            doc.put("turns",JSONArray((doc.turns47()-q).map{it.json()}));save();timeline()
        }
    }
    private fun speech(){
        start("Transcript   /   on this device")
        line("Time each question and answer while recording, or add the intervals in Timeline. Approve the draft before using captions. Timings depend on the installed recogniser.")
        val status=line("No recording leaves this device for transcription.",mint)
        if(doc.has("speechStatus51"))line("Automatic transcript    "+doc.optString("speechStatus51"))
        val text51=doc.optString("draftText51")
        if(text51.isNotBlank()){
            line("Private speech draft   /   review before use",mint)
            val query=input("Search the draft")
            val lines=doc.optJSONArray("draftLines51")?.objects47().orEmpty()
            val hits=stack().also{body.addView(it,-1,-2)}
            button(row(),"Find and play","find51"){
                hits.removeAllViews()
                val keyword=query.text.toString().trim()
                val timed=doc.optJSONArray("words53")?.objects47().orEmpty()
                val matches=lines.filter{it.optString("text").contains(keyword,true)}
                if(matches.isEmpty())hits.addView(label(if(text51.contains(keyword,true))"Found in untimed text" else "No match",14,blue))
                matches.take(30).forEach{part->
                    val ms=History53.matches(timed,part,keyword).firstOrNull()?.optLong("start") ?:part.optLong("start")
                    button(row(hits),time47(ms)+"   "+part.optString("text")){clip(ms,part.optLong("end"))}
                }
            }
            val corrected=input("Edit private draft",text51)
            button(row(),"Save reviewed transcript"){doc.put("transcript",corrected.text.toString());save();speech()}
            val guesses=doc.optJSONArray("possible51")?.objects47().orEmpty()
            if(guesses.isNotEmpty()){
                line("Estimated intervals from punctuation. Check the timing and wording.")
                for(item in guesses){
                    val turn=Cue47.read(item)
                    button(row(),time47(turn.q0)+"    "+turn.question+"    ·    "+item.optInt("movements")+" events"){play(turn)}
                }
                if(doc.turns47().isEmpty())button(row(),"Accept reviewed intervals"){
                    doc.put("turns",JSONArray(guesses.map{Cue47.read(it).json()}));save();timeline()
                }
            }
            button(row(),"Clear private speech draft"){
                listOf("words53","draftText51","draftLines51","possible51","speechStatus51").forEach{doc.remove(it)}
                save();speech()
            }
        }
        val ticket=generation
        button(row(),"Transcribe clean recording","transcribe"){
            status.text="Checking speech support…"
            DevelopUgandaTranscriptEngine.transcribe(a,clean){result->
                a.runOnUiThread{
                    if(ticket==generation){
                        status.text=result.detail
                        if(result.transcript.isNotBlank()){
                            val words=result.wordTimes.sortedBy{it.first}
                            val draft=input("Transcript draft",result.transcript)
                            button(row(),"Save reviewed transcript"){
                                doc.put("transcript",draft.text.toString());save();toast("Text saved to Speech")
                            }
                            if(words.isNotEmpty()){
                                val candidates=Chapters50.suggest(words,maxMs)
                                if(doc.turns47().isEmpty() && candidates.isNotEmpty()){
                                    line("Possible Q&A based on timed words. Check the question and reply boundaries before use.")
                                    for(q in candidates)line(time47(q.q0)+"   "+q.question+"   /   "+q.answer)
                                    button(row(),"Use suggested intervals"){
                                        if(doc.turns47().isEmpty()){
                                            doc.put("turns",JSONArray(candidates.map{it.json()}));save();timeline()
                                        }
                                    }
                                }
                                line("Review the original timed words below. Assign them to empty fields in the marked intervals, then edit any corrections in Timeline.")
                                line(words.chunked(8).joinToString("\n"){time47(it.first().first)+"   "+it.joinToString(" "){w->w.second}})
                                button(row(),"Accept timed words and fill empty intervals"){
                                    fun range(x:Long,y:Long)=words.filter{it.first in x until y}.joinToString(" "){it.second}
                                    val timed=doc.turns47().map{q->q.copy(question=q.question.ifBlank{range(q.q0,q.q1)},answer=q.answer.ifBlank{range(q.a0,q.a1)})}
                                    doc.put("turns",JSONArray(timed.map{it.json()}))
                                    val parts=words.chunked(7)
                                    doc.put("captions",JSONArray(parts.mapIndexed{i,part->
                                        JSONObject().put("start",part.first().first).put("end",min(parts.getOrNull(i+1)?.firstOrNull()?.first ?:maxMs,part.last().first+1100))
                                            .put("text",part.joinToString(" "){it.second})
                                    }))
                                    doc.put("words",JSONArray(words.map{JSONObject().put("ms",it.first).put("text",it.second)}));save();timeline()
                                }
                            }
                        }
                    }
                }
            }
        }
        val s=doc.optString("transcript")
        if(s.isNotBlank()){
            val field=input("Find in reviewed text")
            val result=line(s,white)
            button(row(),"Find"){result.text=s.lines().filter{it.contains(field.text.toString(),true)}.joinToString("\n").ifBlank{"No match"}}
        }
    }
    private fun phases(q:Cue47){
        start("Movement around the answer")
        if(q.a0<0){line("Set answer times first.");return}
        line(q.question,white)
        val status=line("Reading private samples…")
        val src=Store47.file(a,doc.getString("id"),".samples")
        if(!src.exists()){status.text="Local readings unavailable";return}
        val ticket=generation
        Thread{
            val samples=sortedMapOf<String,Array<MutableList<Float>>>()
            src.bufferedReader().use{r->r.readLine()
                r.forEachLine{s->
                    val v=s.split(",");val ms=v[0].toLong()
                    if(ms in (q.a0-1500) until (q.a1+1500)){
                        val signal=Signal27.valueOf(v[3])
                        val key="G"+v[1]+"   "+signal.title+"   "+signal.unit
                        val phase=when{ms<q.a0->0;ms<q.a1->1;else->2}
                        samples.getOrPut(key){Array(3){mutableListOf<Float>()}}[phase].add(v[4].toFloat())
                    }
                }
            }
            a.runOnUiThread{
                if(ticket==generation){
                    status.text="Mean readings   /   1.5 s before    ·    during    ·    1.5 s after"
                    for((k,bins)in samples){
                        line(k,mint)
                        line(bins.joinToString("   /   "){if(it.isEmpty())"—" else display27(it.average().toFloat())+" ("+it.size+")"},white,16)
                        if(bins[0].isNotEmpty() && bins[1].isNotEmpty())
                            line("Answer change   "+display27((bins[1].average()-bins[0].average()).toFloat())+"    ·    sample counts in brackets")
                        else line("Insufficient observations to compare")
                    }
                }
            }
        }.start()
    }
    private fun choose(){
        start("Compare two answers")
        val list=doc.turns47().filter{it.a0>=0}
        if(list.size<2){line("Mark at least two answers for playback.");return}
        line(if(anchor==null)"Select the first answer" else "First   /   "+anchor?.question+"    ·    choose another answer")
        for(q in list)button(row(),time47(q.a0)+"    "+q.question+"\n"+q.answer,"choose"+q.a0){
            val first=anchor
            if(first==null){anchor=q;choose()}else if(first!=q){anchor=null;play(first,q)}
        }
        button(row(),"Reset choice"){anchor=null;choose()}
    }
    private fun play(q:Cue47,b:Cue47?=null){
        start(if(b!=null)"Side by side    /    first audio" else "Replay question and answer")
        if(b!=null)line(Store47.compare(q.answer,b.answer),0xffffcd83.toInt(),16)
        val r=row()
        val views=mutableListOf<Pair<VideoView,Pair<Long,Long>>>()
        for(t in listOfNotNull(q,b)){
            val box=stack();r.addView(box,LinearLayout.LayoutParams(0,-2,1f))
            val first=if(b==null)t.q0 else t.a0
            val end=max(t.q1,t.a1)
            val v=movie(box,clean,first,end,t==b)
            views+=v to (first to end)
            box.addView(label(time47(first)+"   "+t.question+"\n"+t.answer,14,white))
        }
        button(row(),"Play from start","playBoth"){for((v,p)in views){v.seekTo(p.first.toInt());v.start()}}
    }
    private fun movie(box:LinearLayout,uri:Uri,from:Long,to:Long,mute:Boolean=false,speed:Float=1f):VideoView{
        val ticket=generation
        val v=VideoView(a);videos+=v
        val parent=FrameLayout(a).apply{setBackgroundColor(Color.BLACK);addView(v,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))}
        box.addView(parent,-1,dp(242))
        v.setOnErrorListener{_,_,_->toast("Playback unavailable");true}
        v.setOnPreparedListener{mp->
            if(mute)mp.setVolume(0f,0f)
            if(Build.VERSION.SDK_INT>=26)mp.seekTo(from,MediaPlayer.SEEK_CLOSEST) else v.seekTo(from.toInt())
            if(speed!=1f){v.start();runCatching{mp.playbackParams=mp.playbackParams.setSpeed(speed)}}
        }
        v.setVideoURI(uri)
        v.post(object:Runnable{override fun run(){
            if(ticket!=generation)return
            if(v.isPlaying && v.currentPosition>=to)v.pause()
            v.postDelayed(this,32)
        }})
        return v
    }
    private fun clip(x:Long,y:Long){
        start("Reaction replay    /    "+time47(x))
        val v=movie(body,analysis,x,y,false,.25f)
        button(row(),"Repeat"){v.seekTo(x.toInt());v.start()}
        button(row(),"Return to timeline"){timeline()}
    }
    private fun inspect(e:JSONObject){
        val ms=e.getLong("t")
        start(time47(ms)+"    /    "+e.optString("region"))
        val q=doc.at47(ms)
        if(q!=null)line(q.phase(ms)+"    ·    "+q.question,white)
        line(e.description47());line(e.measure47(),white)
        val r=row()
        button(r,"¼× replay","slow"){clip(max(0,ms-950),min(maxMs,ms+1650L))}
        val picked=e.optBoolean("selected",true)
        button(r,if(picked)"Review   ON" else "Review   OFF","select"){e.put("selected",!picked);save();inspect(e)}
        val pic=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
        body.addView(pic,-1,dp(244))
        val stamp=line("Loading original frame…",mint)
        var points=emptyList<Long>();var i=0;var large=true;var seq=0
        val ticket=generation
        fun draw(){
            val pts=points.getOrNull(i) ?:return
            val op=++seq;val crop=large
            Thread{
                val reader=MediaMetadataRetriever()
                val image=try{runCatching{
                    reader.setDataSource(a,clean)
                    val b=reader.getFrameAtTime(pts,MediaMetadataRetriever.OPTION_CLOSEST) ?:return@runCatching null
                    if(crop){
                        val rect=crop47(b,e);val region=Bitmap.createBitmap(b,rect.left,rect.top,rect.width(),rect.height())
                        if(region!==b)b.recycle()
                        region
                    }else b
                }.getOrNull()}finally{reader.release()}
                a.runOnUiThread{
                    if(ticket==generation && seq==op){
                        pic.setImageBitmap(image)
                        stamp.text=if(image==null)"Frame unavailable" else time47(pts/1000)+"    /    frame "+(i+1)+" of "+points.size+if(crop)"   ·   event crop" else "   ·   full frame"
                    }else image?.recycle()
                }
            }.start()
        }
        val nav=row()
        button(nav,"Previous","prev"){if(i>0){i--;draw()}}
        button(nav,"Full / zoom","zoom"){large=!large;draw()}
        button(nav,"Next","next"){if(i<points.lastIndex){i++;draw()}}
        Thread{
            val source=MediaExtractor()
            val times=mutableListOf<Long>()
            try{runCatching{
                source.setDataSource(a,clean,null)
                source.selectTrack((0 until source.trackCount).first{source.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true})
                do{val pts=source.sampleTime;if(pts>=0)times+=pts}while(source.advance())
                times.sort()
            }}finally{source.release()}
            a.runOnUiThread{
                if(ticket==generation){
                    points=times;i=times.indices.minByOrNull{abs(times[it]-ms*1000)} ?:0
                    if(times.isEmpty())stamp.text="Clean master unavailable" else draw()
                }
            }
        }.start()
    }
    private fun files(){
        start("Reports and review master")
        line("Export copies may contain personal information. Share only with consent. Local measurements stay inside this app until exported.")
        val formats=row()
        for(ext in listOf("pdf","csv","json"))button(formats,ext.uppercase(),ext){
            val copy=JSONObject(doc.toString())
            Thread{
                val res=runCatching{Reports47.render(a,copy,ext)}
                a.runOnUiThread{res.onSuccess{out->
                    val uri=FileProvider.getUriForFile(a,a.packageName+".camera.report",out)
                    val type=when(ext){"pdf"->"application/pdf";"csv"->"text/csv";else->"application/json"}
                    a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Share report"))
                }.onFailure{toast("Report unavailable · "+it.message)}}
            }.start()
        }
        line("Selected events    /    "+doc.notes47().count{it.optBoolean("selected",true)}+" of "+doc.notes47().size,mint,16)
        val captions=doc.optBoolean("captionsEnabled",true)
        button(row(),"Captions     "+if(captions)"ON" else "OFF"){doc.put("captionsEnabled",!captions);save();files()}
        button(row(),"Render a new review video","render"){
            if(exporting || rolling()){toast("Finish the active recording or export first");return@button}
            exporting=true
            toast("Saving review to Gallery")
            DevelopUgandaFivemods9DualOutputExporter(a,rolling){out->
                exporting=false;toast(out.detail)
            }.review47(clean,analysis,JSONObject(doc.toString()))
        }
        line("Supporting documents",mint,17)
        line("Record independent checks with a source. The app performs no factual verification.")
        button(row(),"Attach document","attach"){picker.launch(arrayOf("*/*"))}
        for(e in doc.getJSONArray("attachments").objects47()){
            line(e.optString("name"),white,16)
            line(e.optString("status")+"    "+e.optString("source"))
            val actions=row()
            button(actions,"View"){
                runCatching{a.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(e.getString("uri"))).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}.onFailure{toast("Document not available")}
            }
            button(actions,"Record check"){
                val s=EditText(a).apply{hint="Fact, source, reviewer and date";setText(e.optString("source"))}
                AlertDialog.Builder(a).setTitle("Independent reviewer's record").setView(s)
                    .setPositiveButton("Verified externally"){_,_->if(s.text.isNotBlank()){e.put("status","Verified externally · entered by reviewer").put("source",s.text.toString());save();files()}}
                    .setNeutralButton("Unverified"){_,_->e.put("status","Unverified attachment").put("source",s.text.toString());save();files()}
                    .setNegativeButton("Cancel",null).show()
            }
        }
    }
}

