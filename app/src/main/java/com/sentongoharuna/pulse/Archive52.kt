package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.*
import android.text.*
import android.view.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

/** Private index is derived from the app's own take records. No media library scan. */
internal object Archive52{
    data class Hit(val title:String,val uri:Uri,val time:Long=0L,val match:String=title,val image:Boolean=false)
    fun show(a:Activity,page:DevelopUgandaCameraPage,style:String){
        val dialog=Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff09131e.toInt())}
        fun dp(n:Int)=a.px15(n)
        fun label(s:String,accent:Boolean=false)=TextView(a).apply{
            text=s;setTextColor(if(accent)0xff80e1ca.toInt() else Color.WHITE)
            textSize=if(accent)17f else 15f;minHeight=dp(50);gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(16),dp(9),dp(16),dp(9))
        }
        val theme=when(style){"BRASS"->"Contact sheet";"VALVE"->"Turns and sound";"MATRIX"->"Scenes and takes";"ORBIT"->"Last take";"SIGNAL"->"Technical review";"RELAY"->"Cuts and events";else->"Interview history"}
        val line=LinearLayout(a)
        line.addView(label(theme,true),LinearLayout.LayoutParams(0,-2,1f))
        line.addView(label("Close").apply{setOnClickListener{dialog.dismiss()}})
        body.addView(line,-1,-2)
        val search=EditText(a).apply{isSingleLine=true;hint="Search date, session, notes, words or events"
            setTextColor(Color.WHITE);setHintTextColor(0xff9baec2.toInt());textSize=15f}
        body.addView(search,-1,dp(56))
        val results=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        val scroll=ScrollView(a).apply{addView(results,-1,-2)}
        body.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val all=mutableListOf<Hit>()
        val work=java.util.concurrent.Executors.newSingleThreadExecutor()
        dialog.setOnDismissListener{work.shutdownNow()}
        dialog.setContentView(body);dialog.show()
        fun launch(item:Hit){
            dialog.dismiss()
            if(item.image)PhotoLab.inspect(a,item.uri,null,item.title) else if(a is DevelopUgandaCameraActivity){
                val meta=a.duSharedPreferences("interview27.takes",0).getString(item.uri.toString(),null)
                if(meta!=null){
                    val m=JSONObject(meta)
                    InterviewPlayback49.show(a,item.uri,m.optString("review47").takeIf{it.isNotBlank()}?.let{Uri.parse(it)},"",m.optString("job51"),false,item.time.toInt(),Uri.parse(m.getString("source")))
                }else if(item.time==0L)ReviewSource.play(a,item.uri,item.title) else playAt(a,item)
            }else if(item.time>0)playAt(a,item) else ReviewSource.play(a,item.uri,item.title)
        }
        var generation=0
        fun draw(){
            val query=search.text.toString().trim()
            results.removeAllViews()
            val shown=all.filter{it.match.contains(query,true)}.let{if(style=="ORBIT" && query.isBlank())it.take(1) else it}
            val serial=++generation
            if(shown.isEmpty())results.addView(label(if(query.isEmpty())"No saved takes here yet" else "No matches"))
            if(style=="SIGNAL"||style=="ORBIT"||style=="VALVE"){
                val t=shown.firstOrNull{!it.image}
                if(t!=null){
                    val bar=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL}
                    val thumb=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Play selected frame";setOnClickListener{launch(t)}}
                    val desc=label("Opening take…")
                    bar.addView(thumb,dp(126),dp(142))
                    bar.addView(desc,LinearLayout.LayoutParams(0,-2,1f))
                    results.addView(bar,-1,-2)
                    work.execute{
                        val data=runCatching{MediaMetadataRetriever().use{r->
                            r.setDataSource(a,t.uri)
                            val duration=r.extractMetadata(9)?.toLongOrNull()?:0L
                            val frame=r.readRecognitionFrame(t.time*1000,370)
                            Triple(frame,duration,listOfNotNull(r.extractMetadata(18)?.let{it+" × "+r.extractMetadata(19)},r.extractMetadata(20)?.toLongOrNull()?.let{(it/1000).toString()+" kb/s"},time47(duration)).joinToString("\n"))
                        }}.getOrNull()
                        results.post{
                            if(serial==generation && dialog.isShowing){
                                if(data!=null){
                                    thumb.setImageBitmap(data.first);desc.text=if(style=="SIGNAL")data.third else t.title
                                    if(style=="VALVE"){
                                        val envelope=TakeLevels52.read(a,t.uri)
                                        if(envelope.isNotEmpty())results.addView(TakeLevels52.strip(a,envelope,data.second){ms->launch(t.copy(time=ms))},1,LinearLayout.LayoutParams(-1,dp(78)))
                                    }
                                }else{bar.visibility=View.GONE}
                            }
                        }
                    }
                }
            }
            if(style=="BRASS"&&shown.isNotEmpty()){
                val strip=LinearLayout(a)
                for(t in shown.distinctBy{it.uri}.take(16)){
                    val image=ImageView(a).apply{contentDescription=t.title;scaleType=ImageView.ScaleType.CENTER_CROP;setOnClickListener{launch(t)}}
                    strip.addView(image,LinearLayout.LayoutParams(dp(116),dp(152)).apply{marginEnd=dp(6)})
                    work.execute{
                        val b=runCatching{
                            if(t.image && Build.VERSION.SDK_INT>=29)a.contentResolver.loadThumbnail(t.uri,android.util.Size(192,240),null)
                            else MediaMetadataRetriever().use{it.setDataSource(a,t.uri);it.readRecognitionFrame(0,260)}
                        }.getOrNull()
                        image.post{if(serial==generation && dialog.isShowing)image.setImageBitmap(b)}
                    }
                }
                results.addView(HorizontalScrollView(a).apply{addView(strip)},-1,-2)
            }
            var start=0
            fun batch(){
                val limit=minOf(start+60,shown.size)
                for(i in start until limit){
                    val t=shown[i]
                    val title=when{
                        style=="ORBIT"&&i==0->"Latest    /    "+t.title
                        style=="MATRIX"->"Take "+(i+1)+"    "+t.title
                        else->t.title
                    }
                    val v=label(title,t.time==0L)
                    v.setOnClickListener{launch(t)}
                    results.addView(v,-1,-2)
                    results.addView(View(a).apply{setBackgroundColor(0xff233441.toInt())},-1,1)
                }
                start=limit
                if(start<shown.size)results.addView(label("More results",true).apply{setOnClickListener{results.removeView(this);batch()}})
            }
            batch()
        }
        search.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
            override fun afterTextChanged(s:Editable?){draw()}
        })
        body.addView(label("Open media review").apply{setOnClickListener{dialog.dismiss();ReviewSource.open(a,page)}})
        results.addView(label("Opening local history…"))
        work.execute{
            val hits=mutableListOf<Hit>()
            fun hit(t:String,u:Uri,ms:Long=0L,key:String=""){hits+=Hit(t,u,ms,t+" "+key)}
            val seen=mutableSetOf<Uri>()
            if(page.name=="INTERVIEW"||style=="History"){
                val take=a.duSharedPreferences("interview27.takes",0).all.values.mapNotNull{runCatching{JSONObject(it.toString())}.getOrNull()}
                for(meta in take.sortedByDescending{it.optLong("time")}){
                    if(!meta.has("uri")||!meta.has("source")||Thread.interrupted())continue
                    val doc=Store47.read(a,meta)?:continue
                    val uri=Uri.parse(meta.getString("uri"))
                    if(!seen.add(uri))continue
                    seen.add(Uri.parse(meta.getString("source")))
                    val id=android.text.format.DateFormat.format("yyyy-MM-dd  HH:mm",meta.optLong("time")).toString()+"  ·  "+doc.optString("id").take(7)
                    val summary=doc.optJSONObject("summary51")
                    hit(id+"\n"+doc.line51()+"   ·   "+(doc.optJSONObject("burn49")?.optInt("paused51")?:0)+" frames without tracking",uri,0,doc.optString("note")+" "+doc.optString("transcript")+" "+meta.optString("source"))
                    fun turns(){
                        for(q in doc.turns47()){
                            hit(time47(q.q0)+"  Q   "+q.question,uri,q.q0,id)
                            if(q.a0>=0)hit(time47(q.a0)+"  A   "+q.answer,uri,q.a0,id)
                        }
                        for(word in doc.optJSONArray("draftLines51")?.objects47().orEmpty()+doc.optJSONArray("captions")?.objects47().orEmpty()){
                            val stamp=word.optLong("t",word.optLong("start"))
                            hit(time47(stamp)+"    "+word.optString("text"),uri,stamp,id)
                        }
                    }
                    if(style=="VALVE")turns()
                    for(n in doc.notes47()){
                        val t=n.optLong("t")
                        hit(time47(t)+"   G"+n.optInt("track")+"   "+n.optString("region")+"   "+n.optString("direction"),uri,t,id)
                    }
                    val marks=doc.optJSONArray("marks49")
                    if(marks!=null)for(i in 0 until marks.length())hit(time47(marks.optLong(i))+"   Manual mark",uri,marks.optLong(i),id)
                    if(style!="VALVE")turns()
                }
            }
            val local=Detail28.prefs(a,page)
            val prefs=WorkflowSetup.prefs(a)
            val key="is18.last."+page.name
            val latest=prefs.getString(key,null)?.let{Uri.parse(it)}
            if(latest!=null&&seen.add(latest))hits.add(0,Hit("Latest   /   "+page.name,latest,image=prefs.getBoolean(key+".photo",false)))
            val list=runCatching{JSONArray(local.getString("takes45","[]"))}.getOrNull()
            for(t in list?.objects47().orEmpty()){
                val u=Uri.parse(t.optString("uri"))
                if(seen.add(u))hit(t.optString("label"),u)
            }
            if(style=="SIGNAL"||style=="RELAY"||style=="VALVE"){
                for(t in hits.toList().distinctBy{it.uri}.take(12)){
                    if(t.image)continue
                    runCatching{
                        MediaMetadataRetriever().use{r->
                            r.setDataSource(a,t.uri)
                            val dur=r.extractMetadata(9)?.toLongOrNull()?:return@use
                            if(style=="SIGNAL")hit("Frame   "+r.extractMetadata(18)+" × "+r.extractMetadata(19)+"   ·   "+time47(dur)+"   ·   "+(r.extractMetadata(20)?.toLongOrNull()?.div(1000)?:0)+" kb/s",t.uri,dur/2)
                            if(style=="RELAY"){
                                for(ms in IslandMarks.read(a,t.uri))if(ms in 1 until dur)hit("Marker   "+time47(ms),t.uri,ms)
                                for((ms,label)in StudioLive19.events(a,page,t.uri))if(ms in 0..dur)hit(time47(ms)+"   "+label,t.uri,ms)
                            }
                            if(style=="VALVE"&&r.extractMetadata(16)=="yes")hit("Sound   ·   "+time47(dur)+"   ·   Open playback",t.uri)
                        }
                    }
                }
            }
            body.post{if(dialog.isShowing){all.addAll(hits);draw()}}
        }
    }
    private fun playAt(a:Activity,t:Hit){
        val d=Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val v=VideoView(a);d.setContentView(v);d.setOnDismissListener{v.stopPlayback()};d.show()
        v.setMediaController(MediaController(a));v.setVideoURI(t.uri)
        v.setOnPreparedListener{v.seekTo(t.time.toInt());v.start()}
    }
}
