package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale
import org.json.JSONObject
import kotlin.math.*

/** Controls are scoped to Interview. All visual choices are frozen at the start of a take. */
internal class InterviewDesk27(private val live:InterviewLive27) {
    private val a=live.host
    private val skin=InterfaceSkin.active(a).forCamera()
    private val prefs=live.prefs
    private val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
    private val panel=stack()
    private val main=stack()
    private val scroll=ScrollView(a)
    private val tabs=stack()
    private val status=label("",13)
    private val wide=a.resources.configuration.screenWidthDp>=650
    private val stages=listOf("Home","Setup","Measure","Graphics","Record","Review")
    private var page=0
    private var players=mutableListOf<VideoView>()
    private var reads=mutableMapOf<Signal27,TextView>()
    private var opened:String?=null
    private var generation=0
    private val ink get()=live.plan().tint
    private val metricInk=0xffb9ccde.toInt()
    private val archive=a.duSharedPreferences("interview27.takes",Context.MODE_PRIVATE)
    private fun dp(d:Int)=a.px15(d)
    private fun stack()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun row(box:LinearLayout)=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL;box.addView(this,-1,-2)}
    private fun label(s:String,size:Int=14,tint:Int=skin.ink,bold:Boolean=false)=TextView(a).apply{
        text=s;setTextColor(tint);typeface=skin.font(bold);textSize=size*skin.size/100f
        setPadding(dp(7),dp(5),dp(7),dp(5));gravity=Gravity.CENTER_VERTICAL
    }
    private fun line(box:LinearLayout,s:String,size:Int=13,tint:Int=metricInk)=label(s,size,tint).also{box.addView(it,-1,-2)}
    private fun cell(r:LinearLayout,v:View,weight:Float=1f){
        r.addView(v,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    private fun button(r:LinearLayout,s:String,id:String,active:Boolean=false,weight:Float=1f,call:()->Unit):TextView{
        val v=label(s,if(s.length>15)13 else 14,if(active)ink else skin.ink,active)
        v.apply{
            tag="i27_"+id;gravity=Gravity.CENTER;minHeight=dp(43);isSelected=active
            background=a.plate15(if(active)(ink and 0xffffff) or 0x1b000000 else 0x181b3448,if(active)ink else skin.border,minOf(15,skin.corners))
            setOnClickListener{IslandAlerts.haptic(it);call()}
        }
        cell(r,v,weight);return v
    }
    private var left=main
    private var right=main
    private var counter=0
    private fun group(s:String,side:Int=counter++%2):LinearLayout{
        val box=stack()
        box.background=a.plate15(skin.panel,skin.border,skin.corners)
        box.setPadding(dp(7),dp(7),dp(7),dp(9))
        (if(side==0)left else right).addView(box,LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(4),dp(5),dp(4),dp(5))})
        box.addView(label(s,15,ink,true))
        return box
    }
    private fun tip(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun change(reset:Boolean=false,fn:()->Unit){
        if(live.rolling){tip("Finish this take to change its settings");return}
        fn();live.update(reset);draw(false)
    }
    private fun toggle(box:LinearLayout,key:String,title:String=key,s:Signal27?=null){
        val r=row(box)
        val checked=live.plan().on(key)
        cell(r,label(title,14),2.7f)
        if(s!=null)cell(r,label("—",13,ink).also{reads[s]=it},1.45f)
        val b=button(r,if(checked)"ON" else "OFF","toggle_"+key,checked){
            change(key=="Subject lock"){
                val disabled=live.plan().off.toMutableSet()
                if(checked)disabled+=key else disabled-=key
                prefs.edit().putStringSet("off",disabled).apply()
            }
        }
        b.contentDescription=title+if(checked)" on" else " off"
    }
    private fun slider(box:LinearLayout,key:String,title:String,min:Int,max:Int,value:Int,unit:String){
        val caption=line(box,"$title    $value$unit",14,skin.ink)
        val seek=SeekBar(a).apply{
            tag="i27_"+key;this.max=max-min;progress=value-min;isEnabled=!live.rolling
            progressTintList=android.content.res.ColorStateList.valueOf(ink)
            thumbTintList=android.content.res.ColorStateList.valueOf(ink)
        }
        seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(b:SeekBar){}
            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){caption.text="$title    "+(n+min)+unit}
            override fun onStopTrackingTouch(b:SeekBar){prefs.edit().putInt(key,b.progress+min).apply();live.update(key=="base")}
        })
        box.addView(seek,-1,dp(36))
    }
    private fun step(next:Int){page=next;draw(true)}
    private fun access(b:LinearLayout){
        val allowed=live.enabled
        button(row(b),if(allowed)"Guest consent granted   ·   Turn off" else "Enable readings with consent","consent",allowed){
            if(live.rolling)tip("Stop recording before changing consent")
            else if(allowed)change(true){live.permit(false)}
            else AlertDialog.Builder(a).setTitle("Guest permission")
                .setMessage("Get permission from everyone in view. The phone measures visible movements. Enabled graphics are permanently visible on the annotated copy. Reports stay on this phone until you share them.")
                .setPositiveButton("I have permission"){_,_->live.permit(true);draw(false)}
                .setNegativeButton("Cancel",null).show()
        }
    }
    private fun master116(box:LinearLayout){
        val state=InterviewMaster116.state(a)
        line(box,state.getString("check",null)?:"Audio and video are checked after Stop.",13,metricInk)
        val folder=File(a.filesDir,"interview-safety")
        val files=folder.listFiles()?.filter{it.extension=="mp4"}?.sortedByDescending{it.lastModified()}.orEmpty()
        if(files.isNotEmpty())button(row(box),"Private safety copies   /   "+files.size,"copies116"){
            val labels=files.map{android.text.format.DateFormat.format("dd MMM yyyy  HH:mm:ss",it.lastModified()).toString()+"   ·   "+it.length()/1048576+" MB"}
            AlertDialog.Builder(a).setTitle("On this device").setItems(labels.toTypedArray()){_,i->
                val file=files[i]
                AlertDialog.Builder(a).setTitle(labels[i]).setMessage("Only this private safety copy is affected. Check the original before deleting.")
                    .setPositiveButton("Play"){_,_->val video=VideoView(a)
                        val dialog=AlertDialog.Builder(a).setView(video).setPositiveButton("Done",null).show()
                        val media=MediaController(a);media.setAnchorView(video);video.setMediaController(media)
                        dialog.setOnDismissListener{video.stopPlayback()}
                        video.setVideoPath(file.absolutePath);video.start()}
                    .setNegativeButton("Cancel",null).setNeutralButton("Delete copy"){_,_->if(!file.delete())tip("Could not delete");draw(false)}.show()
            }.show()
        }
    }
    private fun director116(){
        val d=live.director
        val setup=group("01   /   Director monitor",0)
        fun switch(box:LinearLayout,k:String,name:String,default:Boolean=true){
            val key=if(k=="director")"director116" else "d116$k"
            val yes=prefs.getBoolean(key,default)
            button(row(box),name+if(yes)"    ON" else "    OFF",k+"116",yes){
                change(true){prefs.edit().putBoolean(key,!yes).apply()}
            }
        }
        fun choices(box:LinearLayout,k:String,names:List<String>,default:Int=0,extra:SharedPreferences.Editor.(Int)->Unit={}){
            for(pair in names.indices.chunked(2)){
                val r=row(box)
                for(i in pair)button(r,names[i],"d116"+k+i,d.num(k,default)==i){
                    change(true){
                        val e=prefs.edit().putInt("d116$k",i)
                        e.extra(i);e.apply()
                    }
                }
            }
        }
        fun option(box:LinearLayout,k:String,title:String,min:Int,max:Int,fallback:Int,unit:String="%"){
            slider(box,"d116$k",title,min,max,d.num(k,fallback),unit)
        }
        switch(setup,"director","Director view",false)
        line(setup,"Enable readings with guest consent and Live preview. The inset follows the guest. Tap the shot name to cycle. The full camera image is always saved.")
        choices(setup,"profile",Presets116.profiles){i->
            putInt("d116shot",listOf(1,2,3,0,2)[i])
            putInt("d116style",listOf(1,3,1,2,1)[i])
            putInt("d116ink",listOf(0,1,3,5,0)[i])
            putInt("d116eye",listOf(38,35,40,36,37)[i])
            putBoolean("d116background",i!=2)
        }
        line(setup,"Presets change the composition and instruments. Camera exposure and colour stay as set.")
        val shots=group("02   /   Saved shots",0)
        choices(shots,"shot",Presets116.shots.map{it.name},1)
        val n=d.which;val base=Presets116.shots[n]
        option(shots,"fill$n","Face height",12,65,base.fill)
        option(shots,"margin$n","Space above face",3,30,base.margin)
        option(shots,"lead$n","Horizontal position",25,75,base.lead)
        switch(shots,"voice","Follow speaker",false)
        line(shots,"Uses the recorded mic level and visible lip motion. An estimate only. Two keeps both guests in view. Select Medium for speaker switching.")
        switch(shots,"recover","Recover framing")
        switch(shots,"eyes","Eye line")
        option(shots,"eye","Eye-line target",25,55,38)
        if(n==3){
            option(shots,"leftEye","Left guest eye line",25,55,38)
            option(shots,"rightEye","Right guest eye line",25,55,38)
        }
        switch(shots,"background","Background warnings")
        switch(shots,"lens","Zoom and distance hints")
        val visual=group("03   /   Instrument style",1)
        choices(visual,"style",Presets116.displays,1){i->
            putInt("d116ink",listOf(6,0,5,1,2,4)[i])
            putInt("d116lineInk",listOf(6,5,6,1,2,5)[i])
            putBoolean("d116mesh",i==2 || i==5);putBoolean("d116dotted",i==5)
            putBoolean("d116motion",i!=0 && i!=4)
        }
        line(visual,"Instrument accent")
        choices(visual,"ink",Presets116.colours)
        line(visual,"Guides and contours")
        choices(visual,"lineInk",Presets116.colours,5)
        switch(visual,"bevel","3D gauges")
        switch(visual,"mesh","Face contours",d.style==2 || d.style==5)
        switch(visual,"brackets","Guest brackets")
        switch(visual,"dotted","Dotted lines",d.style==5)
        switch(visual,"lamp","Warning pulse")
        switch(visual,"motion","Moving ticker")
        option(visual,"speed","Ticker speed",12,60,28," dp/s")
        option(visual,"alpha","Surface opacity",25,100,88)
        option(visual,"weight","Stroke",5,32,12," / 10 dp")
        option(visual,"bracket","Corner length",5,42,16," dp")
        val panels=group("04   /   Panel layout",1)
        switch(panels,"arrange","Drag panels",false)
        line(panels,"Close the desk, then drag panels in the preview. Turn dragging off to switch shots. Phone and unfolded positions save separately. Scientific shows all panels.")
        for((key,label) in listOf("shotPanel" to "Shot selector","status" to "Status","monitor" to "Framed preview","meters" to "Gauges","command" to "Question panel","ticker" to "Ticker")){
            switch(panels,key,label)
            option(panels,key+"Size",label+" scale",60,140,100)
        }
        val safety=group("05   /   Clean master",0)
        switch(safety,"adaptive","Adapt to tracking lag")
        line(safety,"Heat always reduces optional processing first. Recording stays available.")
        switch(safety,"verify","Check original after Stop")
        switch(safety,"protect","Extra private copy",false)
        line(safety,"Each safety copy uses one more file on this phone. It requires a verified original and 1 GB free after copying. Copies stay until removed or app data is cleared.")
        master116(safety)
        button(row(safety),"Reset Director only","reset116"){
            change(true){val edit=prefs.edit().remove("director116")
                prefs.all.keys.filter{it.startsWith("d116")}.forEach{edit.remove(it)};edit.apply()}
        }
        button(row(safety),"Home","home116"){step(0)}
    }
    private var detail117:TextView?=null
    private var take117:File?=null
    private var data117:JSONObject?=null
    private var index117=0
    private var slice117=0
    private var mode117="phases"
    private fun movement117(){
        val b=group("01   /   Movement tracking",0)
        fun control(parent:LinearLayout,key:String,s:String,default:Boolean=true){
            val name="m117$key"
            val selected=prefs.getBoolean(name,default)
            button(row(parent),s+if(selected)"    ON" else "    OFF",name,selected){
                if(!live.enabled && !selected && key=="on"){tip("Enable readings with permission first");return@button}
                change(true){prefs.edit().putBoolean(name,!selected).apply()}
            }
        }
        control(b,"on","Movement tracking",false)
        control(b,"layer","Show movement HUD")
        button(row(b),"Timeline and Q / A","history117"){step(8)}
        line(b,"Get permission from everyone in frame. The HUD uses Live preview. Turn the HUD off for Director or legacy graphics. Clean video stays unchanged.")
        if(!live.enabled)access(b)
        control(b,"keep","Save private summaries",false)
        line(b,"When enabled before Record, saves local numerical summaries and event times only. Use Start question and Start answer during a take. Clear saved data in Timeline.")
        val metrics=group("02   /   Live measurements",1)
        detail117=line(metrics,live.sample()?.movement.details117(),13,skin.ink)
        line(metrics,"Eye values follow landmark order. Iris offsets are relative to each eye. Brow, mouth and jaw values use face width. Positive scale means the face appears larger. Torso lean needs visible hips.")
        line(metrics,"Finger bend angles run from thumb to little finger. H means hand, T means guest. A hand can remain unassigned. Near face means image overlap, not confirmed contact.")
        val layers=group("03   /   Layers and sampling",0)
        control(layers,"body","Upper body")
        control(layers,"hands","Hands and fingers")
        control(layers,"multi","Separate guest tracks")
        control(layers,"mesh","Precision face mesh")
        control(layers,"features","Eyes, brows, mouth and jaw")
        control(layers,"depth","Rotated depth view")
        control(layers,"trails","Wrist paths")
        control(layers,"heat","Regional movement heatmap")
        control(layers,"stats","Angles and blinks")
        slider(layers,"m117stroke","Stroke",5,26,prefs.getInt("m117stroke",13)," / 10 dp")
        val quality=group("04   /   Measurement limits",1)
        line(quality,"Keep faces well lit and in frame. Glasses, shadows and obstructions can hide landmarks. Blink counts are estimates and short blinks can be missed. The rate needs 10 seconds of suitable observations.")
        line(quality,"Tracking gaps and crossings can start new numbers. Enable Multi-person in Setup for secondary guests. Recording pressure reduces hand and body processing first. A dash means unavailable.")
        line(quality,"Apparent movement includes camera motion. No reading establishes intent or truthfulness.")
        button(row(quality),"Reset movement settings","reset117"){
            change(true){
                val e=prefs.edit()
                prefs.all.keys.filter{it.startsWith("m117")}.forEach{e.remove(it)}
                e.apply()
            }
        }
        button(row(quality),"Return to camera","close117"){close()}
    }
    private fun timeline117(){
        val b=group("Movement   /   Private takes",0)
        button(row(b),"Tracking settings","settings117"){step(7)}
        val records=History117.list(a)
        val chosen=take117
        if(chosen==null || !chosen.isFile){
            line(b,"Choose a take. Dates show when each recording ended. Files stay on this device.")
            if(records.isEmpty())line(b,"No saved tracks yet. Enable tracking and Save private summaries before recording with consent.")
            for((i,file) in records.withIndex()){
                val date=android.text.format.DateFormat.format("dd MMM yyyy   HH:mm:ss",file.lastModified())
                button(row(b),date.toString(),"history117_$i"){
                    take117=file;index117=0;slice117=0;data117=null;draw(true)
                    History117.io.execute{
                        val doc=runCatching{JSONObject(file.readText())}.getOrElse{JSONObject()}
                        panel.post{if(dialog.isShowing && page==8 && take117==file){data117=doc;draw(true)}}
                    }
                }
            }
            return
        }
        button(row(b),"All takes","all117"){take117=null;data117=null;draw(true)}
        line(b,android.text.format.DateFormat.format("dd MMM yyyy   HH:mm:ss",chosen.lastModified()).toString())
        button(row(b),"Delete this summary","delete117"){
            AlertDialog.Builder(a).setTitle("Delete movement summary?").setMessage("The original video and other reports stay on this phone.")
                .setPositiveButton("Delete"){_,_->if(!chosen.delete())tip("Unable to delete");take117=null;data117=null;draw(true)}
                .setNegativeButton("Cancel",null).show()
        }
        val doc=data117?:run{line(b,"Loading measurements…");return}
        val lanes=doc.optJSONArray("lanes")?:run{line(b,"Summary unavailable");return}
        if(doc.optBoolean("limited"))line(b,"Partial history · reached the summary limit.")
        val lane=lanes.optJSONObject(index117)?:return
        val nav=row(b)
        fun next(delta:Int){index117=(index117+lanes.length()+delta)%lanes.length();slice117=0;draw(true)}
        button(nav,"‹","prev117"){next(-1)}
        cell(nav,label("T"+lane.getInt("track")+"   ·   "+(index117+1)+"/"+lanes.length(),14,ink),2f)
        button(nav,"›","next117"){next(1)}
        val tabs117=row(b)
        for((key,title) in listOf("phases" to "Q / A","windows" to "Posture","events" to "Events")){
            button(tabs117,title,"mode117$key",key==mode117){mode117=key;slice117=0;draw(true)}
        }
        line(b,"Angles are in degrees. Motion is estimated in face widths per second. Scale and lip gap are percentages. Compare only similar views and sampling conditions.")
        line(b,"Each track has its own reference. Posture groups samples into 15-second windows. Event history shows up to 240 entries per track.")
        val rows=lane.getJSONArray(mode117)
        val summary=group(when(mode117){"phases"->"Question and answer comparison";"events"->"Observed events";else->"Posture timeline"},1)
        if(rows.length()==0)line(summary,if(mode117=="phases")"No marked intervals. Use Posture to see recorded samples." else "No observations in this category.")
        val start=slice117*8
        for(i in start until min(start+8,rows.length())){
            if(mode117=="events")line(summary,rows.getString(i),14,skin.ink)
            else{
                val item=rows.getJSONObject(i)
                line(summary,item.getString("name")+"   /   "+clock27(item.getLong("time"))+" – "+clock27(item.getLong("end")),14,ink)
                line(summary,item.getString("readout"),13,skin.ink)
            }
        }
        val more=row(summary)
        if(start>0)button(more,"Earlier","early117"){slice117--;draw(true)}
        if(start+8<rows.length())button(more,"Later","later117"){slice117++;draw(true)}
    }
    private var selected119=0
    private var clip119=0
    private var sound119:Sound119?=null
    private var cues119=listOf<Cue47>()
    private var source119=""
    private var worker119:java.util.concurrent.Future<*>?=null
    private var player119:android.media.MediaPlayer?=null
    private fun console119(){
        val b=group("01   /   Sound & prompts",0)
        fun toggle119(key:String,title:String){
            val name="i119$key"
            val on=prefs.getBoolean(name,false)
            button(row(b),title+if(on)"     ON" else "     OFF",name,on){
                if(!live.enabled && !on){tip("Enable readings with permission first");return@button}
                change{prefs.edit().putBoolean(name,!on).apply()}
            }
        }
        toggle119("audio","Live audio meter")
        toggle119("guide","Question strip & follow-ups")
        toggle119("keep","Keep latest Q / A marks")
        button(row(b),"Build question queue","queue119",true){step(10)}
        button(row(b),"Review last audio","review119"){if(live.rolling)tip("Finish recording first") else step(11)}
        line(b,"Get permission from everyone. The preview strip needs Live preview with quiet graphics off. Only the latest opted-in question text, stars and timings are kept for audio review. Existing video and report settings still apply.")
        val d=group("02   /   Monitoring limits",1)
        slider(d,"i119warn","High peak",-12,-1,prefs.getInt("i119warn",-3)," dBFS")
        slider(d,"i119floor","Quiet below",-65,-25,prefs.getInt("i119floor",-42)," dBFS")
        slider(d,"i119gap","Quiet interval",200,3000,prefs.getInt("i119gap",600)," ms")
        slider(d,"i119budget","Answer target",10,300,prefs.getInt("i119budget",60)," s")
        line(d,"The strip shows recorder samples and peak hold. After 1.5 s below the quiet level, check the microphone. The answer clock changes colour near the target and continues into overtime. Alerts never stop recording.")
        button(row(d),"Reset sound & prompt settings","reset119"){
            change{val editor=prefs.edit();prefs.all.keys.filter{it.startsWith("i119")}.forEach{editor.remove(it)};editor.apply()}
        }
        button(row(d),"Forget latest Q / A marks","forget119"){
            if(live.rolling)return@button
            AlertDialog.Builder(a).setTitle("Forget latest audio review marks?").setMessage("Keeps your videos, script and existing reports.")
                .setPositiveButton("Forget"){_,_->Review119.remember(a.applicationContext,"",emptyList());cues119=emptyList();sound119=null;tip("Marks cleared")}
                .setNegativeButton("Cancel",null).show()
        }
    }
    private fun queue119(){
        val list=Prompts119.parse(prefs.getString("questions47","").orEmpty())
        selected119=selected119.coerceIn(0,max(0,list.lastIndex))
        val i=selected119
        val q=list.getOrNull(i).orEmpty()
        val b=group("01   /   Question queue   ·   "+list.size,0)
        fun save(items:List<String>,pos:Int){
            change{selected119=pos;prefs.edit().putString("questions47",items.joinToString("\n")).apply()}
        }
        val nav=row(b)
        button(nav,"‹","prev119"){selected119--;draw(false)}
        cell(nav,label(if(q.isEmpty())"No script" else "Q"+(i+1)+"   /   "+list.size,15,ink,true),2f)
        button(nav,"›","next119"){selected119++;draw(false)}
        line(b,q.ifBlank{"Write your own questions or append a starter set."},18,skin.ink)
        line(b,Prompts119.coach(q),14,0xffffb800.toInt())
        button(row(b),"Edit script   /   One question per line","edit119"){
            if(live.rolling){tip("Use Follow up during recording");return@button}
            val field=EditText(a).apply{setText(list.joinToString("\n"));minLines=5;maxLines=12}
            AlertDialog.Builder(a).setTitle("Interview script").setView(field).setPositiveButton("Save"){_,_->save(Prompts119.parse(field.text.toString()),i)}
                .setNegativeButton("Cancel",null).show()
        }
        if(list.isNotEmpty()){
            val ops=row(b)
            fun move(target:Int){
                if(target in list.indices)save(list.toMutableList().apply{add(target,removeAt(i))},target)
            }
            button(ops,"Move up","up119"){move(i-1)}
            button(ops,"Move down","down119"){move(i+1)}
            button(ops,"Remove","remove119"){
                AlertDialog.Builder(a).setTitle("Remove question "+(i+1)+"?").setPositiveButton("Remove"){_,_->save(list.filterIndexed{n,_->n!=i},i)}
                    .setNegativeButton("Cancel",null).show()
            }
        }
        line(b,"Next   /   "+(list.getOrNull(i+1)?:"End of queue"))
        button(row(b),"Sound & prompts","back119"){step(9)}
        val d=group("02   /   Suggested follow-ups",1)
        line(d,"Tap to insert after the selected question. Suggestions use script keywords.")
        Prompts119.probes(q).forEachIndexed{n,p->
            button(row(d),p,"add119$n"){val pos=min(i+1,list.size);save(list.toMutableList().apply{add(pos,p)},pos)}
        }
        val sets=group("03   /   Append starter set",1)
        Prompts119.sets.keys.chunked(2).forEach{names->
            val r=row(sets)
            names.forEach{name->button(r,name,"set119$name"){save(list+Prompts119.sets.getValue(name),list.size)}}
        }
        line(sets,"During a take use Start question, End question, Start answer and End answer. Follow up inserts a prompt, stars the current question or defers an unstarted one. Live edits affect only that take.")
    }
    private fun stop119(){
        player119?.release();player119=null
    }
    private fun play119(uri:Uri,from:Long,to:Long){
        stop119()
        if(InterviewMaster116.capturing || live.rolling || to<=from)return
        val player=android.media.MediaPlayer()
        player119=player
        fun active()=player119===player && dialog.isShowing && !InterviewMaster116.capturing && !live.rolling
        fun failed(){if(player119===player){stop119();tip("Audio playback unavailable")}}
        val guard=object:Runnable{
            override fun run(){
                if(player119!==player)return
                if(!active() || runCatching{player.currentPosition>=to}.getOrDefault(true))stop119()
                else panel.postDelayed(this,50)
            }
        }
        fun start(){if(active())runCatching{player.start();panel.post(guard)}.onFailure{failed()} else stop119()}
        runCatching{
            player.setDataSource(a,uri)
            player.setOnCompletionListener{if(player119===player)stop119()}
            player.setOnErrorListener{_,_,_->failed();true}
            player.setOnSeekCompleteListener{if(player119===player)start()}
            player.setOnPreparedListener{
                if(active())runCatching{
                    if(from==0L)start()
                    else if(Build.VERSION.SDK_INT>=26)player.seekTo(from,android.media.MediaPlayer.SEEK_CLOSEST)
                    else player.seekTo(from.toInt())
                }.onFailure{failed()}
            }
            player.prepareAsync()
        }.onFailure{failed()}
    }
    private fun soundReview119(){
        val b=group("01   /   Original audio",0)
        val state=InterviewMaster116.state(a)
        val id=state.getString("latest","").orEmpty()
        val uri=Uri.parse(state.getString("source","").orEmpty())
        if(source119!=id){source119=id;sound119=null;cues119=emptyList();clip119=0}
        val sound=sound119
        if(sound==null){
            button(row(b),"Sound & prompts","back119"){step(9)}
            if(id.isBlank() || uri==Uri.EMPTY){line(b,"Record an Interview with microphone audio to review the latest take.");return}
            val status119=line(b,"Analyze the latest original on this device with permission. The source stays unchanged. Audio measurements are held only while this desk is open. Limit 4 hours.")
            status119.tag="i27_scanStatus119"
            val version=generation
            val app=a.applicationContext
            button(row(b),"Analyze saved audio","scan119",true){
                if(live.rolling || InterviewMaster116.capturing || worker119?.isDone==false)return@button
                status119.text="Opening audio…"
                worker119=Review119.executor.submit{
                    val result=runCatching{Review119.analyze(app,uri){pc->panel.post{if(version==generation)status119.text="Reading audio   $pc%"}}}
                    val cues=Review119.load(app,id)
                    panel.post{
                        if(version==generation && dialog.isShowing){
                            if(state.getString("latest","")!=id){draw(true);return@post}
                            if(result.isSuccess){sound119=result.getOrNull();cues119=cues;draw(true)}
                            else status119.text=when(val e=result.exceptionOrNull()){
                                is InterruptedException->"Review paused for recording. Try again after Stop."
                                else->if(e?.message=="No audio track")"This take has no audio track." else "Audio unreadable. Check the original and the four-hour limit."
                            }
                        }
                    }
                }
            }
            return
        }
        val end=sound.windows.last().end
        val parts=mutableListOf(Triple("Full take",0L,end))
        cues119.forEachIndexed{i,t->
            val name=(if(t.flag)"★ " else "")+"Q"+(i+1)
            if(t.q1>t.q0)parts+=Triple("$name  Question",t.q0,t.q1)
            if(t.a0>=0 && t.a1>t.a0)parts+=Triple("$name  Answer",t.a0,t.a1)
        }
        clip119=clip119.coerceIn(0,parts.lastIndex)
        val (title,from,to)=parts[clip119]
        val floor=prefs.getInt("i119floor",-42)
        val warn=prefs.getInt("i119warn",-3)
        val section=sound.section(from,to,floor,prefs.getInt("i119gap",600))
        val nav=row(b)
        button(nav,"‹","previousClip119"){clip119=(clip119+parts.size-1)%parts.size;draw(true)}
        button(nav,title,"selectClip119",true,3f){
            AlertDialog.Builder(a).setTitle("Listen by interval").setAdapter(InterviewOptions119(a,parts.map{it.first})){_,i->clip119=i;draw(true)}.show()
        }
        button(nav,"›","nextClip119"){clip119=(clip119+1)%parts.size;draw(true)}
        line(b,clock27(from)+"   —   "+clock27(to)+"     "+sound.rate+" Hz   ·   "+sound.channels+" ch")
        if(section.data.isNotEmpty()){
            b.addView(Wave119(a,section,warn,floor),-1,dp(78))
            line(b,"PEAK   "+level119(section.peak)+"     RMS   "+level119(section.rms)+"   dBFS",16,skin.ink).tag="i27_levels119"
            line(b,section.advice(warn),14,ink)
            val controls=row(b)
            button(controls,"Listen","play119",true){play119(uri,from,to)}
            button(controls,"Stop","stop119"){stop119()}
        }else line(b,"Interval too short or no matching audio samples.")
        button(row(b),"Sound & prompts","back119"){step(9)}
        val d=group("02   /   Level & pause report",1)
        if(section.data.isNotEmpty()){
            val margin=if(section.peak>0)"%.1f dB".format(Locale.US,-db119(section.peak)) else "—"
            line(d,"Headroom   $margin    ·    Near full scale   "+section.hot+" frames")
            if(sound.channels==2)line(d,"L   "+level119(section.left)+"     R   "+level119(section.right)+"   dBFS RMS")
            line(d,"Quiet intervals   "+section.gaps.size+"    ·    "+seconds119(section.quiet)+" total",15,skin.ink)
            section.longest?.let{gap->
                button(row(d),"Listen near longest pause   "+seconds119(gap.end-gap.start),"pause119"){
                    play119(uri,max(from,gap.start-1000),min(to,gap.end+1000))
                }
            }
            for(gap in section.gaps.take(5))line(d,clock27(gap.start)+"   /   "+seconds119(gap.end-gap.start))
        }
        line(d,"Gold below $floor dBFS RMS, red at $warn dBFS peak. Quiet audio can include pauses, mute or room tone. Near full scale is a warning, not proof of clipping. Timing resolution is about 100 ms.")
        val q=group("03   /   Marked responses",1)
        if(cues119.isEmpty())line(q,"Enable Keep latest Q / A marks before a take and use the question and answer controls.")
        cues119.forEachIndexed{i,t->
            val answer=t.a0>=0 && t.a1>=t.a0
            val info=if(answer)"Wait "+seconds119(t.a0-t.q1)+"   ·   Answer "+seconds119(t.a1-t.a0) else "No answer marked"
            val pos=parts.indexOfFirst{it.second==(if(answer)t.a0 else t.q0) && it.third>it.second}
            line(q,(if(t.flag)"★  " else "")+"Q"+(i+1)+"    "+t.question,14,skin.ink)
            if(pos>=0)button(row(q),info,"response119$i",pos==clip119){clip119=pos;draw(true)} else line(q,info)
        }
    }
    private fun review121(box:LinearLayout){
        button(row(box),"Production   /   Safety & slate","field122"){
            if(live.rolling){tip("Available between takes");return@button}
            close();InterviewDesk121(live).show(6)
        }
        button(row(box),"Interview review   /   Highlights","review121"){
            if(live.rolling){tip("Review after Stop");return@button}
            close()
            InterviewDesk121(live).show()
        }
    }
    private fun home(){
        val b=group("01   /   Interview Cam",0)
        access(b)
        button(row(b),"Sound & prompts","console119"){step(9)}
        button(row(b),"Movement   /   Face & body","movement117",live.movementOn){step(7)}
        button(row(b),"Director   /   Shots & monitors","directorDesk116",live.director.on){step(6)}
        review121(b)
        master116(b)
        val state50=InterviewQueue49.state(a)
        val key=state50.getString("latest",null)
        val free=a.filesDir.usableSpace/1073741824L
        line(b,(if(!live.enabled)"CLEAN ONLY" else if(live.rolling)"RECORDING" else if((live.sample()?.active?:-1)>=0)"READY" else "FINDING FACE")+"    /    $free GB free",14,ink)
        if(key!=null){
            val pc=state50.getInt(key+"percent",0)
            val progress=if(pc<0)"Check export" else "$pc%"
            line(b,"Latest   ·   "+progress+"    "+state50.getString(key+"status","")+state50.getString(key+"eta",""))
            val outputs=row(b)
            listOf("source","two","three").forEachIndexed{i,k->
                val u=state50.getString(key+k,null)
                if(u!=null)button(outputs,listOf("01 Clean","02 Analysis","03 Review")[i],"take50"+i,i==1){close();a.openInterviewVideo(Uri.parse(u))}
            }
        }
        button(row(b),"Burn into saved video","import48",true){close();a.pickInterview48()}
        if(!live.rolling)button(row(b),"Interview take files","files56"){close();TakeFiles56.show(a)}
        if(a.hasOriginal48())button(row(b),"Rebuild last interview","retry48"){close();a.rebuildInterview48()}
        if(a.hasAnalysis48())button(row(b),"Play facial analysis","play48",true){close();a.playAnalysis48()}
        val p=live.plan()
        line(b,Plan27.looks[p.style]+"   ·   "+Signal27.entries.count{p.on(it.name)}+" channels",14,skin.ink)
        line(b,if(!live.enabled)"Readings off. Only the clean video will be recorded."
            else if(p.on("Burn into video"))"01  Clean     02  Facial intelligence     03  Review" else "No movement graphics in the saved video")
        val r=row(b)
        button(r,"Set up","setup"){step(1)}
        button(r,"Return to camera","finder",true,1.5f){close()}
        val state=group("02   /   Live readings",1)
        listOf(Signal27.EYE,Signal27.GAP,Signal27.YAW,Signal27.CHIN,Signal27.SLOPE).forEach{s->
            val r0=row(state)
            cell(r0,label(s.title,14),2f)
            cell(r0,label("—",15,ink,true).also{reads[s]=it})
        }
        line(state,"A dash means a reading is off or unavailable.")
        val shortcuts=group("03   /   During the interview",0)
        line(shortcuts,"Tap a guest to lock. Tap Start question, End question, Start answer and End answer as you record. After export, open Review to inspect changes.")
        val r1=row(shortcuts)
        button(r1,"Calibrate","calibrate"){live.update(true);tip("Hold a reference pose")}
        button(r1,"Review","last"){step(5)}
    }
    private fun setup(){
        val b=group("01   /   Select and follow")
        toggle(b,"Multi-person","Show other face brackets")
        toggle(b,"Subject lock","Keep the selected guest")
        toggle(b,"Automatic reacquisition","Resume when a face returns")
        line(b,"Tap a face in the viewfinder to choose a guest. Automatic tracking resumes when a face returns. A manual guest lock waits for your tap. One guest is measured at a time. Lock shows matched samples out of all samples in the last two seconds.")
        button(row(b),"Release lock and return","unlock"){if(live.rolling)tip("Tap another guest to switch") else {live.reset();close()}}
        val base=group("02   /   Reference pose")
        val p=live.plan()
        slider(base,"base","Calibration",400,5000,p.baseMs," ms")
        slider(base,"sensitivity","Sensitivity",0,100,p.sensitivity,"%")
        button(row(base),"Recalibrate now","reference",true){live.update(true);close()}
        line(base,"Hold still for the selected time. Recorded changes use the beginning of each guest’s track as its reference.")
        val script=group("Question list")
        line(script,"One question per line. During recording, tap the four timing controls in order. Mark each start and end. Edit the text and boundaries in Review.")
        button(row(script),"Edit questions","questions47"){
            val field=android.widget.EditText(a).apply{setText(prefs.getString("questions47",""));minLines=4}
            AlertDialog.Builder(a).setTitle("Interview questions").setView(field)
                .setPositiveButton("Save"){_,_->prefs.edit().putString("questions47",field.text.toString()).apply()}.setNegativeButton("Cancel",null).show()
        }
        line(script,"Tracking quality estimates image detail, pose, visibility and continuity. Pupil centres require visible contrast. Face and shoulder readings depend on the view.")
        val privacy=group("03   /   Consent and local storage")
        access(privacy)
        button(row(privacy),"Local transcript    "+if(live.speech51)"ON" else "OFF","speech51",live.speech51){
            if(!live.enabled)tip("Confirm the interview permission first")
            else if(live.speech51)change{live.speech51=false}
            else AlertDialog.Builder(a).setTitle("Transcript permission")
                .setMessage("Confirm everyone agrees to on-device transcription for this session. Search the private draft in Review. Only estimated question timings appear automatically.")
                .setPositiveButton("I have permission"){_,_->change{live.speech51=true}}.setNegativeButton("Cancel",null).show()
        }
        line(privacy,"Automatic drafts need a compatible on-device speech model. Question detection also needs punctuation and word times.")
        toggle(privacy,"Local report","Keep a private CSV")
        toggle(privacy,"Auto bookmarks","Bookmark larger changes")
        line(privacy,"Reports use track numbers. No face template is saved by this tool. Clear reports on the Review page.")
    }
    private fun measures(){
        val groups=listOf("Eyes and brows" to (0..5),"Mouth and chin" to (6..13),"Head orientation" to (14..16),"Shoulders and posture" to (17..22),"Detailed movement" to (23..28),
            "Eyebrows, lids and iris" to (29..38),"Nose and cheeks" to (39..43),"Lip contours and jaw" to (44..51),"Compression, nose and scene" to (52..55))
        groups.forEachIndexed{i,(title,range)->
            val b=group("0"+(i+1)+"   /   "+title)
            for(n in range){val s=Signal27.entries[n];toggle(b,s.name,s.title,s)}
        }
        val b=group("Reading guide")
        line(b,"Lip press estimates relative thinning with closed lips. Nasal span uses both wings. Scene drift is an estimate of background translation. Face speed subtracts that shift when a textured background is visible. Both speeds use frame widths per second.")
        line(b,"Head-relative distances use the mesh depth and the eye axis. Q estimates usable image quality out of 100. Grey or amber labels flag weak readings. A dash means unavailable.")
        line(b,"Eye opening and iris offset use eye width. Iris position is a visual direction cue. Blinks per minute start after five seconds. Facial distances use projected face width. Signed changes use the reference pose.")
        line(b,"Mouth activity counts open and close cycles over two seconds. Lip thickness is a compression cue. Jaw range is the recent chin excursion. Neither measures sound or intent.")
        line(b,"A and B follow the same eye landmarks through the take. Lip tilt uses the image horizontal. Head speed combines pitch and yaw. Blink duration is estimated from sampled frames.")
        line(b,"Shoulder lift uses frame height. Motion uses frame widths per second. Angles are estimates in degrees. Shoulder visibility is the lower of the two pose model visibility scores. A moving camera also changes these readings.")
    }
    private fun style(){
        val b=group("01   /   Visual style",0)
        val p=live.plan()
        Plan27.looks.forEachIndexed{i,title->
            button(row(b),('A'+i)+"     "+title,"look"+i,p.style==i){change{prefs.edit().putInt("style",i).apply()}}
        }
        for(ids in Plan27.colours.indices.chunked(3)){
            val row=row(b)
            ids.forEach{i->button(row,Plan27.colours[i],"colour"+i,prefs.getInt("colour",0)==i){
            change{prefs.edit().putInt("colour",i).apply()}
            }}
        }
        val adjust=group("02   /   Appearance",1)
        slider(adjust,"opacity","Opacity",35,100,p.opacity,"%")
        slider(adjust,"size","Numbers",75,116,p.size,"%")
        slider(adjust,"pace","Scan speed",30,200,p.pace,"%")
        slider(adjust,"density","Detail level",0,3,p.density," / 3")
        line(adjust,"0 Minimum    1 Standard    2 Detailed    3 Maximum")
        slider(adjust,"thickness47","Line weight",45,180,p.thickness47,"%")
        val fine=group("Face and region detail")
        listOf("Full surface mesh","Precision contours","Point cloud","Region targets","Region magnitude","Tracking quality","Guest readings").forEach{toggle(fine,it)}
        line(fine,"Blue tracking · green within reference · yellow moderate · orange significant · red large change · grey low quality. Colours describe movement only.")
        val focus50=group("Motion and depth")
        listOf("Rapid movement","Low light assistance","Auto face zoom","Depth contours","Channel traces","Event magnifier").forEach{toggle(focus50,it)}
        val close=group("Close-ups and measurement quality")
        for(key in listOf("Crop exposure","Fine detail","Stable crops","Adaptive framing","Exposure retry","Head relative readings","Scene stabilisation","Movement strip"))toggle(close,key)
        line(close,"Shadow lift and fine detail apply to close-ups only. WIDER means the focus crop expanded for context. The three traces cover five seconds. Orange lines mark movement events.")
        for((i,keys) in Plan27.features.drop(6).chunked(7).withIndex()){
            val section=group(when(i){0->"03   /   Tracking graphics";1->"04   /   Information";else->"05   /   Movement indicators"})
            keys.forEach{toggle(section,it)}
        }
        line(adjust,"Preview styles remain available. Video 2 keeps only brackets and red points over the subject. The 18 moving details and all readings sit outside the picture.")
    }
    private fun record(){
        val b=group("01   /   Recording")
        access(b)
        line(b,"After Stop, open video 2 automatically. The original and event review have their own albums.")
        toggle(b,"Auto playback","Open video 2 when ready")
        toggle(b,"Full interview board","All readings and 18 moving crops")
        toggle(b,"Live preview")
        listOf("Ready indicator","Live encoding","Direct encoder","Auto chapters").forEach{toggle(b,it)}
        line(b,"A short, silent preview is prepared during recording when resources allow. Final graphics use the complete original.")
        toggle(b,"Burn into video","Permanent movement graphics")
        listOf("Review master","Every export frame","Baseline events","Question captions").forEach{toggle(b,it)}
        line(b,"Enable permanent graphics to save the analysis master. Review adds before and after views, magnified replays and a timeline. Find the marked video in the DU Facial Analysis album and the review in DU Interview Review.")
        toggle(b,"Clean copy in Gallery")
        line(b,"When off, the clean master stays private. You can still replay it until the app is removed. With graphics off, normal camera saving applies.")
        toggle(b,"Include brand panel","Additional brand telemetry")
        toggle(b,"Local report","CSV with annotated copy")
        toggle(b,"Auto bookmarks")
        line(b,"The clean camera master stays untouched. After Stop, wait for the selected copies to finish rendering. Use Review to choose which copy to share.")
        val controls=group("02   /   Ready to shoot")
        line(controls,if(live.rolling)"Recording. Changes are locked for this take." else "Return to Interview Cam and press Record. Use Mark answer to add a chapter.")
        button(row(controls),"Return to Interview Cam","record",true){close()}
        if(!live.rolling)button(row(controls),"Speaker name and answer titles","speaker"){close();a.title27()}
        val defaults=group("03   /   Restore")
        button(row(defaults),"Restore Interview defaults","reset"){
            change(true){
                prefs.edit().clear().apply()
                live.speech51=false;live.reset()
            }
        }
    }
    private fun send(u:Uri,type:String){
        val send=Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,u)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching{a.startActivity(Intent.createChooser(send,"Share a copy"))}.onFailure{tip("No sharing app available")}
    }
    private fun review(){
        val all=archive.all.filterKeys{it!="last"}.values.mapNotNull{runCatching{JSONObject(it.toString())}.getOrNull()}.sortedByDescending{it.optLong("time")}
        val item=all.firstOrNull{it.optString("uri")==opened}?:all.firstOrNull()
        val b=group("01   /   Movement replay",0)
        review121(b)
        if(item==null){
            line(b,"No annotated takes yet. Enable permanent graphics before recording or choose an existing video.")
            button(row(b),"Burn into saved video","recover48",true){close();a.pickInterview48()}
            if(a.hasOriginal48())button(row(b),"Rebuild last interview","repeat48"){close();a.rebuildInterview48()}
            button(row(b),"Recording settings","goRecord"){step(4)};return
        }
        val uri=Uri.parse(item.getString("uri"))
        val clean=Uri.parse(item.getString("source"))
        val data=item.getJSONArray("events")
        val vid=VideoView(a).apply{tag="i27_video";setBackgroundColor(Color.TRANSPARENT)}
        val doc47=Store47.read(a,item)
        button(row(b),"Search all interviews","history53"){
            vid.pause()
            History53.open(a,all){entry,position->
                val saved=Store47.read(a,entry)
                if(saved!=null)Desk47(a,entry,saved,{live.rolling}){if(dialog.isShowing)draw(false)}.show(position)
                else tip("Report unavailable")
            }
        }
        if(doc47!=null)line(b,doc47.line51(),14,ink)
        item.optString("job51").takeIf{it.isNotBlank()}?.let{job->
            InterviewQueue49.state(a).getString(job+"audit53",null)?.let{checks->
                button(row(b),"Video and audio checks","audit53"){
                    AlertDialog.Builder(a).setTitle("Saved masters").setMessage(checks).setPositiveButton("Done",null).show()
                }
            }
        }
        if(doc47!=null)button(row(b),"Timeline   /   Questions   /   Reports","work47",true){
            vid.pause();Desk47(a,item,doc47,{live.rolling}){if(dialog.isShowing)draw(false)}.show()
        }
        var target53=1
        fun switch53(u:Uri){
            target53=max(1,vid.currentPosition);vid.setVideoURI(u);vid.start()
        }
        if(item.optString("review47").isNotBlank()){
            val third=Uri.parse(item.getString("review47"))
            val group47=row(b)
            button(group47,"Play review","watch47"){switch53(third)}
            button(group47,"Analysis","analysis47"){switch53(uri)}
            button(group47,"Share review","send47"){send(third,"video/mp4")}
        }
        val frame=FrameLayout(a).apply{setBackgroundColor(Color.BLACK);addView(vid,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))}
        b.addView(frame,-1,dp(if(wide)300 else 240));players+=vid
        var slow=1f
        var media:android.media.MediaPlayer?=null
        fun rate(){runCatching{media?.let{it.playbackParams=it.playbackParams.setSpeed(slow)}}.onFailure{tip("Speed unavailable")}}
        vid.setOnPreparedListener{media=it;vid.seekTo(target53)}
        vid.setOnErrorListener{_,_,_->tip("Video removed or unavailable");true}
        vid.setVideoURI(uri)
        val ctrl=row(b)
        button(ctrl,"Play / pause","play"){if(vid.isPlaying)vid.pause() else{vid.start();rate()}}
        for(n in listOf(1f,.5f,.25f))button(ctrl,"${n}×","speed"+n){slow=n;vid.start();rate()}
        val scrub=SeekBar(a).apply{max=1000}
        scrub.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(s:SeekBar){}
            override fun onStopTrackingTouch(s:SeekBar){}
            override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){if(user && vid.duration>0)vid.seekTo((vid.duration.toLong()*n/1000).toInt())}
        })
        b.addView(scrub,-1,dp(32))
        val id=generation
        scrub.post(object:Runnable{override fun run(){
            if(generation!=id || !dialog.isShowing)return
            if(!scrub.isPressed && vid.duration>0)scrub.progress=(vid.currentPosition.toLong()*1000/vid.duration).toInt()
            scrub.postDelayed(this,250)
        }})
        val share=row(b)
        button(share,"Share analysis","share",true){send(uri,"video/mp4")}
        button(share,"Share clean","clean"){
            runCatching{
                val u=if(clean.scheme=="file")FileProvider.getUriForFile(a,a.packageName+".camera.report",File(requireNotNull(clean.path))) else clean
                send(u,"video/mp4")
            }.onFailure{tip("Source unavailable")}
        }
        val name=item.optString("report")
        if(name.isNotBlank())button(row(b),"Export measurements   /   CSV","csv"){
            runCatching{
                val file=File(a.filesDir,"interviews27/"+name)
                val dest=File(a.cacheDir,"camera-reports").apply{mkdirs()}
                val out=file.copyTo(File(dest,"Interview-"+name),true)
                send(FileProvider.getUriForFile(a,a.packageName+".camera.report",out),"text/csv")
            }.onFailure{tip("Report unavailable")}
        }
        val compare=group("02   /   Before and after",1)
        val comparison=row(compare)
        val photos=(0..1).map{ImageView(a).also{v->comparison.addView(v,LinearLayout.LayoutParams(0,dp(165),1f))}}
        val timing=line(compare,"Select a movement below to compare frames.")
        var latest=-1L
        fun compareAt(t:Long){
            latest=t
            val first=max(0L,t-320)
            timing.text="Before  "+clock27(first)+"        After  "+clock27(t)
            Thread {
                val images=runCatching{
                    val read=android.media.MediaMetadataRetriever()
                    try{read.setDataSource(a,clean);listOf(first,t).map{read.readRecognitionFrame(it*1000,480)}}finally{read.release()}
                }.getOrNull()
                a.runOnUiThread{
                    if(id==generation && latest==t && images!=null)images.forEachIndexed{i,bm->photos[i].setImageBitmap(bm)}
                }
            }.start()
        }
        button(row(compare),"Compare at playhead","compare"){compareAt(vid.currentPosition.toLong())}
        val events=group("03   /   "+data.length()+" movement bookmarks",1)
        if(item.optInt("count")==0)line(events,"No usable face samples in this take.")
        if(data.length()>0)compareAt(data.getJSONObject(0).getLong("t"))
        var offset=0
        fun showEvents(){
            val end=min(offset+12,data.length())
            while(offset<end){
                val n=offset++
                val note=data.getJSONObject(n);val at=note.getLong("t")
                button(row(events),clock27(at)+"     "+note.getString("text"),"event"+n){
                    vid.seekTo(max(0,at.toInt()-400));vid.start();rate();compareAt(at)
                }
            }
            if(offset<data.length()){
                val more=row(events)
                button(more,"More bookmarks","more"){events.removeView(more);showEvents()}
            }
        }
        showEvents()
        val list=group("04   /   Recorded takes",0)
        for((i,obj) in all.withIndex()){
            val label=java.text.SimpleDateFormat("d MMM   HH:mm:ss",Locale.UK).format(java.util.Date(obj.optLong("time")))
            button(row(list),label,"take"+i,item==obj){opened=obj.getString("uri");draw(true)}
        }
        button(row(list),"Forget this report","forget"){
            AlertDialog.Builder(a).setTitle("Clear this report and its bookmarks?").setMessage("Your saved videos are unchanged.")
                .setPositiveButton("Clear"){_,_->
                    Store47.erase(a,item.optString("id47"))
                    if(name.isNotBlank()){File(a.filesDir,"interviews27/"+name).delete();File(a.cacheDir,"camera-reports/Interview-"+name).delete()}
                    archive.edit().remove(uri.toString()).apply();opened=null;draw(true)
                }.setNegativeButton("Cancel",null).show()
        }
    }
    private fun clear(){
        stop119();worker119?.cancel(true);worker119=null
        detail117=null;generation++;players.forEach{it.stopPlayback()};players.clear();reads.clear()
    }
    private fun draw(reset:Boolean){
        clear()
        val previous=if(reset)0 else scroll.scrollY
        tabs.removeAllViews()
        for(line in stages.indices.chunked(if(wide)6 else 3)){
            val r=row(tabs)
            line.forEach{i->button(r,stages[i],"page"+i,i==page){step(i)}}
        }
        main.removeAllViews();counter=0;left=main;right=main
        if(wide){
            val r=row(main);r.gravity=Gravity.TOP;left=stack();right=stack()
            cell(r,left);cell(r,right)
        }
        when(page){0->home();1->setup();2->measures();3->style();4->record();5->review();6->director116();7->movement117();8->timeline117();9->console119();10->queue119();11->soundReview119()}
        scroll.post{scroll.scrollTo(0,previous)}
        tick()
    }
    private fun tick(){
        val frame=live.sample()
        detail117?.text=frame?.movement.details117()
        status.text=if(page==5)"Saved on this phone   /   Private review" else live.summary()
        status.setTextColor(ink)
        reads.forEach{(s,v)->v.text=display27(frame?.values?.get(s),s.unit)}
    }
    private val refresh=object:Runnable{override fun run(){
        if(dialog.isShowing){tick();panel.postDelayed(this,300)}
    }}
    fun open(){
        panel.background=a.plate15(skin.page,skin.border,skin.corners)
        panel.setPadding(dp(8),dp(8),dp(8),dp(9))
        val title=row(panel)
        LiveCoach.placeInHeader(a,dialog.window,title)
        cell(title,label("Interview Intelligence",19,skin.ink,true),3.2f)
        button(title,"Close","close"){close()}
        panel.addView(status,-1,-2);panel.addView(tabs,-1,-2)
        scroll.addView(main);panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(panel)
        dialog.window?.apply{setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT));setGravity(Gravity.BOTTOM)}
        dialog.setOnDismissListener{panel.removeCallbacks(refresh);clear();live.sheet=null}
        dialog.show()
        val size=a.resources.displayMetrics
        dialog.window?.setLayout(min(size.widthPixels-dp(10),dp(1080)),(size.heightPixels*.88f).toInt())
        draw(true);panel.post(refresh)
    }
    fun close(){dialog.dismiss()}
}
