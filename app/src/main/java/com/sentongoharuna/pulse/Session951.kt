package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.util.WeakHashMap
import kotlin.math.*

internal object Session951 {
    private fun prefs(c:Context)=Guidance95.prefs(c)
    private val lastAction=WeakHashMap<Activity,Pair<Long,Advice95>>()
    // Accept fixed control identifiers only. Never capture user labels or message text.
    fun action(a:Activity,id:String){
        val suggestion=when(id){
            "fps","project","shutter","angle"->Advice95("Match motion","Compare measured capture fps and project fps. A 180° shutter is a starting point for normal motion.","Control motion blur",target="cine94.Exposure")
            "format","lens","rate"->Advice95("Set capture quality","After a format change, check supported speeds, sound and reset exposure settings.","formats",target="cine94.Camera")
            "audio"->Advice95("Prepare sound","Record a spoken test and verify its audio track in Takes.","Check the microphone",target="cine94.audio")
            "pick","profiles","input"->Advice95("Confirm source","Verify the original transfer before applying a technical LUT. A file label alone cannot prove Log.","Record and import Samsung Log")
            "Grade","grade"->Advice95("Check the grade","Compare with bypass on the same frame. Review skin and highlight detail before exporting.","Grade in order")
            "output"->Advice95("Plan delivery","Under Tasks choose Deliver. Compare the export target with your source before committing.","Choose a delivery profile")
            "Focus","autofocus"->Advice95("Check your subject","Choose a high-contrast edge on the subject and check detail after refocusing.","focus")
            else->return
        }
        Steps952.remember(a,id)
        lastAction[a]=SystemClock.elapsedRealtime() to suggestion
    }
    fun verification(a:Activity,key:String):String{
        val stage=stage(a,key)
        val labels=mutableListOf<String>()
        if(a is Cinema94){
            val r=a.rig
            labels+=if(r.ready)"Preview ready" else if(r.rolling)"Recording" else "Preview waiting"
            labels+=if(r.audio)"Mic requested" else "Silent"
            labels+=if(r.project==r.fps)"Capture matches project" else "Check fps"
        }
        if(a is DevelopUgandaCameraActivity)labels+=if(a.studioRecording())"Recording" else "Viewfinder open"
        if(a is Studio943)labels+=if(a.ready951())"Input selected" else "Transform pending"
        if(a is Chat86Activity)labels+=Pulse87.readiness(a)
        return labels.ifEmpty{listOf("Review "+Guidance95.stages[stage].lowercase()+" before continuing")}.joinToString(" • ")
    }
    fun dialogId(a:Activity,v:View):String{
        // Only structural identifiers. Never use typed text or volatile labels for saved positions.
        val structure=StringBuilder()
        fun trace(x:View){
            if(structure.length>1500 || x.tag==LiveCoach.badgeTag)return
            structure.append(x.javaClass.simpleName).append(x.id)
            (x.tag as? String)?.substringBefore('.' )?.takeIf{it.matches(Regex("[a-zA-Z]+[0-9]{2,3}"))}?.let{structure.append(it)}
            if(x is ViewGroup)for(i in 0 until x.childCount)trace(x.getChildAt(i))
        }
        trace(v)
        return "Options/"+a.javaClass.simpleName+"/"+structure.toString().hashCode()
    }
    fun position(a:Activity,root:View,page:String)=if(page=="Options")dialogId(a,root) else page
    fun infer(a:Activity,key:String):Int=when{
        key=="Cinematic"||key=="Colour studio"->2
        key.contains("interview",true)->1
        key.contains("live",true)->3
        key=="Transfers"||key.contains("Deliver")||key.contains("Export")->5
        key.contains("Call")||a is DuPhone76->4
        else->0
    }
    fun job(a:Activity):Int=prefs(a).getInt("production",0).coerceIn(Rules951.jobs.indices)
    fun tasks(a:Activity,n:Int):List<String>{
        val j=job(a)
        return Guidance95.tasks[n]+if(j==0)emptyList() else listOf(Rules951.extra[j][n])
    }
    fun done(a:Activity,n:Int,i:Int)=prefs(a).getBoolean(Rules951.taskKey(job(a),n,i),false)
    fun mark(a:Activity,n:Int,i:Int,v:Boolean){
        val j=job(a)
        prefs(a).edit().putBoolean(Rules951.taskKey(j,n,i),v).putInt("resume/$j",n).apply()
    }
    fun resume(a:Activity):Int{
        val n=prefs(a).getInt("resume/"+job(a),0).coerceIn(0,5)
        return (0..5).map{(it+n)%6}.firstOrNull{Guidance95.remaining(a,it).isNotEmpty()}?:n
    }
    fun stage(a:Activity,key:String):Int=when{
        key=="Workflow"->Guidance95.stage(a)
        a is Cinema94->when(a.section951()){ "Takes"->3;"Grade"->5;else->1}
        a is Studio943->3
        key=="Transfers"->4
        a is DevelopUgandaCameraActivity->1
        else->resume(a)
    }
    fun intent(a:Activity,key:String):String{
        val suggested=infer(a,key)
        val n=stage(a,key)
        return when{
            a is Cinema94->"Cinematic • "+a.section951()+" • "+if(a.rig.rolling)"Recording" else "Setup"
            a is Studio943->"Colour studio • "+a.section951()
            key=="Workflow"->"Workflow • "+Guidance95.stages[n]
            suggested!=0->Rules951.jobs[suggested]+" • "+Guidance95.stages[n]
            else->key+" • "+Guidance95.stages[n]
        }
    }
    fun conflicts(a:Activity):List<String> = buildList {
        if(a is Cinema94){
            val r=a.rig
            if(r.rolling)add("Recording locks format and library controls. Stop and save the take first.")
            if(r.iso!=0)add("Manual ISO bypasses automatic exposure and its anti-banding control. Return to Auto for automatic flicker correction.")
            if(!r.wbControl)add("Manual tint and Kelvin require camera gain control. Use Auto or hold current white balance on this lens.")
            if(r.mode?.hdr==true)add("HLG10 cannot take an SDR-only master look directly. Convert a copy in Colour Studio first.")
            if(r.fps>0&&r.fps!=r.project)add("Capture and project rates differ. Match both for normal speed, or keep them different for conforming.")
            if(!r.ready&&!r.rolling)add(if(r.suspended)"Recording is paused. Return to Camera and resume after cooling." else "Record waits for the lens, stream and applied camera settings.")
        }
        if(a is Studio943 && a.section951().contains("export",true))a.issue952()?.let{add(it)}
        if(a is Studio943 && a.blockMatch951())add("Chart matching needs a clean input. Turn off matte and finish effects, then unlink any scene.")
        if(a is Studio943 && !a.ready951())add("Source transform pending. Confirm the camera profile before grading or exporting.")
        val mix=LensGlass16.mix(a)
        if(!mix.live&&mix.blur>0)add("Live preview is off. Blur needs a live image.")
        if(Guidance95.busy(a))add("Voice input is reserved during recording or calls. Type a question instead.")
    }
    private fun faults(a:Activity):Int{
        val now=System.currentTimeMillis()
        val ui=DevelopUgandaV28012RuntimeGuard.uiFaults(a).filter{now-it.timestampMs in 0..86400000L}
            .groupingBy{it.area to it.exception}.eachCount().values.maxOrNull()?:0
        val crashes=if(now-prefs(a).getLong("lastCrash",0) in 0..86400000L)prefs(a).getInt("crashes",0) else 0
        return max(ui,crashes)
    }
    fun recordCrash(c:Context){
        val p=prefs(c);val now=System.currentTimeMillis()
        val n=if(now-p.getLong("lastCrash",0) in 0..86400000L)p.getInt("crashes",0)+1 else 1
        p.edit().putInt("crashes",n).putLong("lastCrash",now).commit()
    }
    fun load(a:Activity):String{
        val r=(a as? Cinema94)?.rig
        val mix=LensGlass16.mix(a)
        return Rules951.load(r?.mode?.short?:0,r?.expected?:0,r?.mode?.hdr==true,
            r!=null&&r.lookId>0&&!r.monitorBypass,if(mix.live)mix.blur else 0)
    }
    fun delivery(a:Activity):String{
        val signal=Pulse87.records(a).lineSequence().firstOrNull{it.contains("Call push received · ")}
        return "Server push configuration "+(if(Relay85.wakeReady)"available" else "unconfirmed")+
            " • registration "+(if(Relay85.push)"confirmed" else "unconfirmed")+"\n"+
            (if(signal==null)"No recent call push in this phone’s event log." else "Last local call push • "+signal.substringBefore("    ").take(36)+" • "+
                if(signal.endsWith("· locked"))"locked" else "unlocked")+
            " Receipt alone cannot prove audible or visible ringing. Test the other handset separately."
    }
    fun report(a:Activity):String=buildString{
        append("DU Camera 97.1.3 • Android API "+android.os.Build.VERSION.SDK_INT+"\n")
        append(Guidance95.resources(a)+"\n"+load(a))
        append("\nRecent repeated fault count • "+faults(a))
        for((name,permission) in listOf("Camera" to android.Manifest.permission.CAMERA,"Microphone" to android.Manifest.permission.RECORD_AUDIO)){
            append("\n$name • "+if(a.checkSelfPermission(permission)==0)"allowed" else "blocked")
        }
        append("\nPush configuration • "+if(Relay85.wakeReady)"available" else "unconfirmed")
        append("\nPush registered • "+Relay85.push+"   /   Relay count • "+Relay85.relayCount)
        append("\n"+conflicts(a).joinToString("\n"))
    }.trim()
    fun advice(a:Activity,key:String):List<Advice95> = buildList {
        if(!Guidance95.busy(a)&&!Guidance95.privatePage(a))(Steps952.intent(a)?:Progress953.hint())?.let{add(Advice95("Current task",it,"settings"))}
        lastAction[a]?.takeIf{SystemClock.elapsedRealtime()-it.first<90000 && !Guidance95.busy(a)}?.let{add(it.second)}
        if(faults(a)>=2)add(Advice95("Repeated failures","Save work, restart DU and try clear rings without effects. If it repeats, review the private diagnostic summary under Check.","recovery",2))
        Guidance95.forecast?.let{add(Advice95("Heat trend",it,"overheating",2))}
        val conflicts=conflicts(a)
        if(conflicts.isNotEmpty())add(Advice95("Settings to check",conflicts.joinToString("\n"),"settings"))
        if(a is Cinema94){
            val m=a.rig.meter
            if(m!=null && a.rig.ready)a.balance952?.let{add(Advice95("Check colour balance",it,"white balance",target="cine94.Exposure"))}
            if(a.rig.ready&&a.rig.mode?.hdr!=true)a.scene951?.let{add(Advice95("Scene suggestion",it,"Grade in order",target="cine94.Grade"))}
        }
        if(a is Studio943)add(Advice95("Input check",a.source951(),"Select a source transfer"))
        if(key=="Transfers")add(Advice95("Transfer status",Mail86.transfer951(),"Manage a transfer"))
        if(key in listOf("Calls","Call readiness"))add(Advice95("Local delivery evidence",delivery(a),"locked phone"))
    }
    fun scene(pixels:IntArray,portrait:Boolean=false):String{
        if(pixels.isEmpty())return "Waiting for picture"
        var sum=0.0;var square=0.0;var span=0.0;var clip=0;var near=0
        val step=max(1,pixels.size/4096);var n=0
        for(i in pixels.indices step step){
            val p=pixels[i];val r=p shr 16 and 255;val g=p shr 8 and 255;val b=p and 255
            val y=.2126*r+.7152*g+.0722*b;val hi=maxOf(r,g,b)
            sum+=y;square+=y*y;span+=hi-minOf(r,g,b);n++
            if(hi>=250)clip++ else if(hi>=225)near++
        }
        val mean=sum/n
        return Rules951.grade(mean/2.55,100.0*clip/n,span/n,sqrt(max(0.0,square/n-mean*mean)),100.0*near/n,portrait)
    }
    fun preview(b:Bitmap?,portrait:Boolean):String{
        if(b==null||b.isRecycled)return "Wait for the input frame."
        val small=Bitmap.createScaledBitmap(b,64,48,true)
        return try{val p=IntArray(64*48);small.getPixels(p,0,64,0,0,64,48);scene(p,portrait)}
        finally{if(small!==b)small.recycle()}
    }
    fun routing(a:Activity):String{
        val audio=a.getSystemService(android.media.AudioManager::class.java)
        val bt=audio?.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)?.any{
            it.type==android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type==26
        }==true
        return (if(bt)"Bluetooth input advertised." else "Bluetooth input unconfirmed.")+
            " Pair a headset with microphone support. A2DP playback alone cannot supply input. Choose Bluetooth in call audio, verify the active mic and clap on camera to check sync. Use wired input if delay persists."
    }
    fun describe(v:View,title:String):String{
        val s=title.lowercase()
        return when{
            "shutter" in s->"Changes exposure time and motion blur. Check the measured shutter after adjusting."
            "tint" in s||"white balance" in s->"Neutralise a grey reference in the subject light. Manual adjustment needs gain support."
            "bitrate" in s->"Higher rates retain more texture and consume storage faster. Compare a short saved sample."
            "frame rate" in s||"fps" in s->"Controls motion sampling. Compare Capture and Project before recording."
            "blur" in s||"dimming" in s->"Changes how much of the live preview shows through the controls. Preview before applying."
            "format" in s->"Select a supported lens, resolution, codec and transfer. Changing format can reset exposure."
            "focus" in s->"Check an edge on the subject. Recheck after moving the camera."
            v is NumberPicker->"Choose a value between "+v.minValue+" and "+v.maxValue+". Selected "+v.value+"."
            v is RadioGroup->"Choose one option. Selecting a new value replaces the previous one."
            v is RadioButton->"Choose this option to replace the current selection in its group."
            v is android.widget.RatingBar->"Adjust this value up to "+v.numStars+" stars."
            v is SeekBar->"Adjust $title between "+(if(android.os.Build.VERSION.SDK_INT>=26)v.min else 0)+" and "+v.max+"."
            v is android.widget.CheckedTextView->if(v.isChecked)"This choice is selected." else "Tap to select this choice."
            v.isSelected->"This is the selected option. Choose another available value to change it."
            else->""
        }
    }
}
