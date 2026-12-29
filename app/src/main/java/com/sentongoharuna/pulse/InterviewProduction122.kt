package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.view.Gravity
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Interview-only, user-invoked tools. No device queries or timers in the capture path. */
internal class InterviewProduction122(private val ui:InterviewDesk121){
    private val store=Slates122(ui.app)
    private val prefs=ui.live.prefs
    private var slate=fresh()
    private var dirty=false
    private var rate=24
    private fun fresh()=JSONObject().put("id",UUID.randomUUID().toString()).put("takes",JSONArray())
    private fun assign(name:String,value:Any){
        slate.put(name,value);dirty=true
    }
    private fun confirm(title:String,fn:()->Unit){
        AlertDialog.Builder(ui.a).setTitle(title).setPositiveButton("Continue"){_,_->fn()}.setNegativeButton("Cancel",null).show()
    }
    fun leave(fn:()->Unit){
        if(dirty)confirm("Discard unsaved slate changes?",fn) else fn()
    }
    fun header(n:Int)=with(ui){
        val r=row(header)
        listOf("Safety","Slate","Projects","Takes").forEachIndexed{i,s->
            action(r,s,"studio$i",n==6+i){draw(6+i)}
        }
    }
    fun display(n:Int)=with(ui){
        if(n==6){ready();return@with}
        if(n==8){projects();return@with}
        val name=slate.optString("title").ifBlank{"Untitled slate"}
        val bar=row(header)
        put(bar,text(name.take(28)+(if(dirty)"  •" else ""),14,accent,true),2f)
        action(bar,"Save","keepSlate",dirty){
            val snapshot=slate.toString()
            async(header,"Saving slate…",{store.save(JSONObject(snapshot))}){
                dirty=slate.toString()!=snapshot
                if(!dirty)draw(n)
                tip(if(dirty)"Earlier edits saved. Save again for new changes." else "Saved privately")
            }
        }
        when(n){7->editor();9->takes();10->rehearse()}
    }
    private fun ready()=with(ui){
        val space=card(left,"01   /   RECORDING ESTIMATE")
        val free=app.filesDir.usableSpace
        val protect=prefs.getBoolean("d116protect",false)
        val minutes=InterviewPlan122.minutes(free,rate,protect)
        line(space,if(minutes==0L)"< 1 min" else (minutes/60).toString()+"h   "+(minutes%60)+"m",28,if(minutes<15)gold else accent,true)
        line(space,"%.2f GB free   ·   1 GiB reserve   ·   ".format(java.util.Locale.US,free/1e9)+(if(protect)"Two copies" else "One copy"))
        val rates=row(space)
        listOf(8,24,60,100).forEach{v->action(rates,"$v","rate$v",rate==v){rate=v;draw(6)}}
        line(space,"Assumed total Mb/s on app storage. Actual rate, destination and extra exports vary. This estimate never stops a take.")
        val power=card(left,"02   /   POWER & SOUND")
        val bm=app.getSystemService(BatteryManager::class.java)
        val pct=bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val heat=if(Build.VERSION.SDK_INT>=29)listOf("Normal","Light","Moderate","Severe","Critical","Emergency","Shutdown")
            .getOrNull(app.getSystemService(PowerManager::class.java)?.currentThermalStatus?:-1) else null
        line(power,(pct?.takeIf{it in 0..100}?.let{"$it%"}?:"Unknown")+"    /    "+(if(bm?.isCharging==true)"Charging" else "Battery")+"    ·    "+(heat?:"Thermal unknown"),16,skin.ink,true)
        if(heat in listOf("Severe","Critical","Emergency","Shutdown"))line(power,"Reduce optional graphics and allow cooling when safe.",13,gold)
        val am=app.getSystemService(AudioManager::class.java)
        val devices=runCatching{am?.getDevices(AudioManager.GET_DEVICES_INPUTS)?.map{it.productName.toString()}?.distinct()}.getOrNull()
        val mic=app.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
        line(power,"Mic permission   "+if(mic)"Granted" else "Off",14,if(mic)accent else gold)
        line(power,"Available inputs   /   "+devices.orEmpty().joinToString(" · ").ifBlank{"Unknown"}+
            "\nConfirm the active sound with a test take.")
        action(row(power),"Refresh readings","refresh"){draw(6)}
        val original=card(right,"03   /   LATEST ORIGINAL")
        val state=InterviewMaster116.state(app)
        val id=state.getString("latest",null)
        val source=state.getString("source",null)
        if(source==null || id==null){line(original,"Record a take to inspect its tracks, frames and safety copy.");return@with}
        val uri=Uri.parse(source)
        line(original,state.getString("check","").orEmpty(),14,skin.ink)
        val inspect=column()
        val hash=column()
        val ops=row(original)
        action(ops,"Inspect frames","inspect",true){
            inspect.removeAllViews()
            async(inspect,"Decoding three frames…",{InterviewSafety122.inspect(app,uri)}){result->
                line(inspect,result.info,15,skin.ink,true).tag="i121_format"
                val frames=row(inspect)
                for((at,bmp) in result.frames){
                    val item=column()
                    item.addView(ImageView(a).apply{
                        setImageBitmap(bmp);setBackgroundColor(Color.BLACK);contentDescription="Original at "+clock27(at)
                    },-1,dp(110))
                    line(item,clock27(at),12,accent).gravity=Gravity.CENTER
                    put(frames,item)
                }
                if(result.frames.isEmpty())line(inspect,"Frame preview unavailable on this device.")
                line(inspect,"Sampled at 10, 50 and 90 percent. Check the original for details between samples.")
            }
        }
        action(ops,"Verify copy","verify"){
            hash.removeAllViews()
            async(hash,"Reading original and available copy…",{InterviewSafety122.compare(app,uri,id)}){msg->
                line(hash,msg,13,if(msg.startsWith("Original and"))accent else gold).apply{tag="i121_hash";setTextIsSelectable(true)}
            }
        }
        original.addView(inspect);original.addView(hash)
        line(original,"Verify reads the full original and any matching private copy. Enable Extra private copy under Director before recording.")
    }
    private fun projects()=with(ui){
        val list=card(left,"01   /   SAVED PROJECTS")
        action(row(list),"+ New slate","create",true){leave{slate=fresh();dirty=false;draw(7)}}
        line(list,"Open a saved slate to continue a session. Projects stay in private app storage on this device.")
        val list2=card(right,"02   /   QUESTION QUEUE")
        line(list2,"Changes to the live script require Use script. Restoring the previous queue leaves saved slates alone.")
        if(prefs.contains("previousQueue122"))action(row(list2),"Restore previous queue","undo"){
            confirm("Replace the current question queue with the previous one?"){
                prefs.edit().putString("questions47",prefs.getString("previousQueue122","")).remove("previousQueue122").apply()
                live.update();draw(8)
            }
        }
        async(list,"Reading slates…",{store.list()}){items->
            if(items.isEmpty())line(list,"Save a slate to see it here.")
            items.forEachIndexed{i,doc->
                val r=row(list)
                val name=doc.optString("title").ifBlank{"Untitled slate"}
                val count=doc.getJSONArray("takes").length()
                action(r,name+"   /   $count takes","project$i",false,2f){
                    leave{slate=doc;dirty=false;draw(7)}
                }
                action(r,"Delete","erase$i"){
                    confirm("Delete this slate and log? Recordings stay on device."){
                        val id=doc.getString("id")
                        async(list,"Deleting…",{store.delete(id)}){
                            if(id==slate.optString("id")){slate=fresh();dirty=false}
                            draw(8)
                        }
                    }
                }
            }
        }
    }
    private fun entry(box:LinearLayout,label:String,key:String)=with(ui){
        line(box,label,12)
        field(box,label,slate.optString(key),key).also{v->
            v.doAfterTextChanged{assign(key,it.toString())}
        }
    }
    private fun editor()=with(ui){
        val info=card(left,"01   /   SESSION SLATE")
        entry(info,"Production title","title")
        entry(info,"Guest or alias","guest")
        entry(info,"Location & interviewer","location")
        val checks=card(left,"02   /   BEFORE RECORDING")
        line(checks,"Operator reminders only. Obtain permission from everyone involved.")
        val names=listOf("Consent confirmed","Test audio reviewed","Focus & framing","Room tone captured")
        val flags=slate.optInt("checks")
        names.chunked(2).forEachIndexed{i,pair->
            val r=row(checks)
            pair.forEachIndexed{j,s->
                val bit=1 shl (i*2+j)
                val set=flags and bit!=0
                action(r,(if(set)"✓ " else "○ ")+s,"check$bit",set){assign("checks",flags xor bit);draw(7)}
            }
        }
        action(row(checks),"Clear checks","resetChecks"){assign("checks",0);draw(7)}
        val plan=card(right,"03   /   RUN OF SHOW")
        line(plan,"One prompt per line. Prefix with mm:ss for a rehearsal budget, for example 01:30 What changed? Default 1 minute.")
        val script=entry(plan,"Questions","rundown").apply{minLines=3}
        val total=line(plan,"",16,accent,true)
        fun refresh(){
            val items=InterviewPlan122.segments(script.text.toString())
            total.text=items.size.toString()+" prompts   /   "+clock27(InterviewPlan122.budget(items))
        }
        script.doAfterTextChanged{refresh()};refresh()
        val r=row(plan)
        action(r,"Load queue","load"){
            val text=prefs.getString("questions47","").orEmpty()
            if(script.text.isBlank())script.setText(text) else confirm("Replace these prompts with the current camera queue?"){script.setText(text)}
        }
        action(r,"Rehearse","run",true){draw(10)}
        action(row(plan),"Use script in Interview","use"){
            val items=InterviewPlan122.segments(script.text.toString())
            if(items.isEmpty())tip("Enter a question first") else confirm("Replace the camera queue? Restore it under Projects."){
                if(!blocked()){
                    prefs.edit().putString("previousQueue122",prefs.getString("questions47",""))
                        .putString("questions47",InterviewPlan122.script(items)).apply()
                    live.update();tip("Question queue updated")
                }
            }
        }
        val notes=card(right,"04   /   CONTINUITY")
        entry(notes,"Lens, lighting, wardrobe & eyeline","setup")
        entry(notes,"Pickups, one per line","pickups")
        action(row(notes),"Add pickups to script","pick"){
            val more=Prompts119.parse(slate.optString("pickups")).filterNot{it in InterviewPlan122.segments(script.text.toString()).map{q->q.title}}
            if(more.isEmpty())tip("No new pickups") else script.setText((script.text.toString()+"\n"+more.joinToString("\n")).trim())
        }
    }
    private fun rehearse()=with(ui){
        val parts=InterviewPlan122.segments(slate.optString("rundown"))
        val box=card(left,"01   /   REHEARSAL ONLY")
        action(row(box),"Back to slate","return"){draw(7)}
        if(parts.isEmpty()){line(box,"Add prompts under Slate first.");return@with}
        val face=line(box,"",30,accent,true)
        val title=line(box,"",20,skin.ink,true)
        val next=line(box,"")
        val list=card(right,"02   /   PLANNED STARTS")
        line(list,InterviewPlan122.rundown(parts),15,skin.ink)
        val limit=InterviewPlan122.budget(parts)
        var elapsed=0L
        var start:Long?=null
        fun now()=elapsed+(start?.let{SystemClock.elapsedRealtime()-it}?:0L)
        fun render(){
            val value=now()
            var end=0L
            val index=parts.indexOfFirst{end+=it.seconds*1000L;value<end}
            face.text=if(index<0)"Complete" else clock27(end-value)
            title.text=if(index<0)"End of rehearsal" else parts[index].title
            next.text=if(index<0)"Total    "+clock27(limit) else "Next    /    "+(parts.getOrNull(index+1)?.title?:"End")
        }
        val r=row(box)
        action(r,"Start / pause","start",true){
            if(start==null){
                if(elapsed>=limit)elapsed=0L
                start=SystemClock.elapsedRealtime()
            }else{elapsed=now();start=null}
            render()
        }
        action(r,"Reset","zero"){elapsed=0L;start=null;render()}
        render()
        face.postDelayed(object:Runnable{
            override fun run(){
                if(!face.isAttachedToWindow || blocked())return
                if(start!=null)render()
                face.postDelayed(this,200)
            }
        },200)
        line(box,"Leaving this page resets the rehearsal clock. No audio or video is recorded.")
    }
    private fun takes()=with(ui){
        val state=InterviewMaster116.state(app)
        val id=state.getString("latest",null)
        val uri=state.getString("source",null)
        val rows=slate.getJSONArray("takes")
        val top=card(left,"01   /   TAKE LOG     ·     "+rows.length())
        line(top,slate.optString("guest")+"    /    "+slate.optString("location"),16,skin.ink,true)
        line(top,"Continuity    /    "+slate.optString("setup").ifBlank{"Add notes on Slate"})
        line(top,"Pickups    /    "+slate.optString("pickups").ifBlank{"None noted"})
        if(id!=null && uri!=null){
            line(top,state.getString("check","").orEmpty())
            action(row(top),"Link latest original","link",true){
                if((0 until rows.length()).any{rows.getJSONObject(it).optString("id")==id})tip("Already in this slate")
                else{
                    rows.put(JSONObject().put("id",id).put("uri",uri).put("continuity",slate.optString("setup")).put("time",System.currentTimeMillis()))
                    dirty=true;draw(9)
                }
            }
        }
        line(top,"Save this slate to keep ratings and notes. Links need the original video. Removing a link leaves the file untouched.")
        for(i in rows.length()-1 downTo 0){
            val item=rows.getJSONObject(i)
            val box=card(right,"TAKE   "+(i+1).toString().padStart(2,'0')+"    /    Linked "+android.text.format.DateFormat.format("dd MMM HH:mm",item.optLong("time")))
            line(box,item.optString("continuity").ifBlank{"No setup recorded"})
            val r=row(box)
            listOf("Select","Hold","Redo").forEach{rating->
                action(r,rating,"rating$i$rating",item.optString("rating")==rating){
                    item.put("rating",rating);dirty=true;draw(9)
                }
            }
            field(box,"Take notes",item.optString("notes"),"take$i").doAfterTextChanged{item.put("notes",it.toString());dirty=true}
            val ops=row(box)
            action(ops,"Play original","watch$i"){
                val video=VideoView(a)
                val dlg=AlertDialog.Builder(a).setView(video).setPositiveButton("Close",null).create()
                dlg.setOnDismissListener{video.stopPlayback()}
                dlg.show()
                video.setMediaController(MediaController(a).apply{setAnchorView(video)})
                video.setOnErrorListener{_,_,_->dlg.dismiss();tip("Original unavailable");true}
                video.setVideoURI(Uri.parse(item.getString("uri")));video.start()
            }
            action(ops,"Unlink","unlink$i"){confirm("Remove this link and its notes?"){rows.remove(i);dirty=true;draw(9)}}
        }
    }
}
