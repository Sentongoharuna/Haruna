package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.View
import java.util.WeakHashMap
import kotlin.math.*

internal data class Advice95(val title:String,val text:String,val lesson:String,val priority:Int=1,
    val fix:String="",val target:String="")

internal object Guidance95 {
    val levels=listOf("Silent","Essential","Active","Professional","Teacher")
    val stages=listOf("Prepare","Shoot","Direct","Review","Deliver","Advanced")
    val tasks=listOf(
        listOf("Clean the lens","Check free space and battery","Confirm frame rate and format","Run a microphone test","Check light and subject focus"),
        listOf("Confirm the selected lens","Set exposure and white balance","Frame the subject","Check sound and record a test"),
        listOf("Compare the last take","Check eyeline and continuity","Brief the crew","Confirm the next shot"),
        listOf("Play the original at full size","Inspect focus and highlights","Listen for noise or silence","Check timing and dropped frames"),
        listOf("Keep the original safe","Select destination and colour space","Export a short sample","Check playback and confirm receipt"),
        listOf("Check supported camera formats","Verify requested settings against measurements","Save a known good preset")
    )
    fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.live95",0)
    fun level(c:Context,key:String)=prefs(c).run{getInt("level/$key",getInt("level",2)).coerceIn(0,4)}
    fun privatePage(a:Activity)=a is Private103Activity || a is Chat86Activity || a is DuPhone76 || a is DuRing76 || a is Incoming91 ||
        a is IslandLanCallActivity || a is IslandInboxActivity || a is IslandCentreActivity ||
        Regex("Phone|Dial|Message|Contact|Meeting|Inbox|Chat|Call|Account|Login|People|Mail|Transfer").containsMatchIn(a.javaClass.simpleName)
    fun key(a:Activity,root:View):String{
        if(root===a.window.decorView && a is DevelopUgandaCameraActivity)return "Camera "+a.part10CameraPage().name.lowercase().replace('_',' ')
        return when{
            root.findViewWithTag<View>("spectrum18.field")!=null->"Colour picker"
            root.findViewWithTag<View>("lens16.card")!=null->"Camera glass"
            root!==a.window.decorView->"Options"
            a is Cinema94->"Cinematic"
            a is DevelopUgandaGeneralHubActivity->"Workflow"
            a is Chat86Activity->a.coachPage95()
            a is IslandLanCallActivity || a is DuPhone76 || a is DuRing76->"Calls"
            a is Studio943->"Colour studio"
            else->a.javaClass.simpleName.removePrefix("DevelopUganda").removeSuffix("Activity")
                .replace(Regex("V?[0-9]+"),"").replace(Regex("([a-z])([A-Z])"),"$1 $2").trim().ifBlank{"DU"}
        }
    }
    fun busy(a:Activity)=when(a){
        is DevelopUgandaCameraActivity->a.studioRecording()
        is Cinema94->a.rig.rolling
        else->ModeFaces.session()!=null
    } || IslandAppCallState.stage in listOf(IslandAppCallState.Stage.CONNECTING,IslandAppCallState.Stage.RINGING,IslandAppCallState.Stage.ACTIVE)
        || IslandInCallService.active()!=null

    private data class Battery(val at:Long,val start:Int,var last:Int,var minutes:Int?=null)
    private var baseline:Battery?=null
    private var readAt=0L
    private var health:SignalLights.Sample?=null
    private var baselineTemp:Int?=null
    private var heatStarted=0L
    var forecast:String?=null
        private set
    private var previousHeat:Int?=null
    private var risingUntil=0L
    fun batteryMinutes(start:Int,now:Int,elapsed:Long):Int?{
        val drop=start-now
        if(drop<2 || elapsed<180000 || now !in 1..100)return null
        return (elapsed/60000.0*now/drop).roundToInt().coerceAtMost(9999)
    }
    fun sample(a:Activity):SignalLights.Sample{
        val now=SystemClock.elapsedRealtime()
        if(health==null||now-readAt>=4500){
            val r=SignalLights.read(a)
            forecast=Rules951.heat(r.temp,baselineTemp,now-heatStarted,r.heat)
            if(baselineTemp==null||now-heatStarted>300000L){heatStarted=now;baselineTemp=r.temp}
            if((previousHeat?:10)<(r.heat?:0))risingUntil=now+45000
            previousHeat=r.heat;readAt=now;health=r
            val battery=baseline
            val n=r.percent
            if(n==null||r.charging!=false)baseline=null
            else if(battery==null || n>battery.last || now-battery.at>3600000)baseline=Battery(now,n,n)
            else if(n!=battery.last){battery.last=n;battery.minutes=batteryMinutes(battery.start,n,now-battery.at)}
        }
        return checkNotNull(health)
    }
    fun resources(a:Activity):String{
        val s=sample(a)
        val temp=s.temp?.let{"  ·  Battery "+(it/10.0)+" °C"}.orEmpty()
        val minutes=baseline?.minutes?.let{"  ·  ~$it min at recent drain"}.orEmpty()
        return "Battery "+s.power+minutes+"   /   Free "+s.space+"\nThermal status   "+s.thermal+temp
    }
    fun recordingMinutes(bytes:Long,bps:Long):Long?=if(bps>0)((bytes-200000000).coerceAtLeast(0)*8/bps/60) else null
    fun shutter(fps:Double,ns:Long):String?{
        if(fps !in 10.0..240.0 || ns<=0)return null
        val angle=360*fps*ns/1e9
        if(angle in 150.0..210.0)return null
        return "Measured ${angle.roundToInt()}° at ${fps.roundToInt()} fps. For natural motion try 180° (about 1/${(2*fps).roundToInt()} s). Check flicker and exposure first."
    }
    fun dangers(heat:Int?,space:Long?,battery:Int?):Advice95?=when{
        (heat?:0)>=3->Advice95("Phone hot","Finish the take safely. Stop heavy effects and let the phone cool before restarting.","overheating",3)
        space!=null && space<512000000->Advice95("Storage nearly full","Save the current take. Back up files and check that copies play before removing anything.","storage",3)
        battery!=null&&battery<=10->Advice95("Low battery","Save work and plan a power break. Avoid charging a hot phone.","battery",3)
        heat==2->Advice95("Temperature rising","Reduce preview load or pause effects. Leave the recording format unchanged until you finish.","overheating",2)
        else->null
    }
    fun camera(a:DevelopUgandaCameraActivity):Advice95?{
        val hint=a.v271CoachSnapshot()
        if(hint.code=="STORAGE"){
            val reading=sample(a)
            return Advice95("Check recording space","Free "+reading.space+". Leave room for the take and an export. Back up existing clips first.",
                "storage",2,if(a.v271CoachSetting("tap_fix",true))"STORAGE" else "")
        }
        if(hint.code.isNotBlank() && hint.code!="WB_AUTO"){
            val sound=hint.code.startsWith("AUDIO")||hint.code=="MIC_PERMISSION"
            return Advice95(when{
                sound->"Check microphone"
                hint.code=="MOTION_FAST"->"Steady the camera"
                hint.code=="CONTINUITY"->"Check continuity"
                else->"Camera check"
            },hint.message,when(hint.code){
                "STORAGE"->"storage";"BATTERY"->"battery";"THERMAL"->"overheating"
                "CONTINUITY"->"continuity";"MOTION_FAST"->"steady"
                else->if(sound)"microphone" else "lighting"
            },if(sound||hint.code.contains("CLIP"))2 else 1,
                hint.code.takeIf{hint.fixLabel.isNotBlank() && a.v271CoachSetting("tap_fix",true)}.orEmpty())
        }
        a.coachFraming95()?.let{return it}
        val roll=a.v273RollDeg()
        if(roll!=null && abs(roll-round(roll/90f)*90f)>6f)return Advice95("Level the horizon","If the angle is unintentional, rotate about ${abs(roll-round(roll/90f)*90f).roundToInt()}° toward level.","horizon")
        if(a.v273MotionScore()>35f)return Advice95("Brace your phone","Use both hands and press your elbows against your body. Check the horizon before rolling.","steady")
        return null
    }
    fun cinema(a:Cinema94):List<Advice95>{
        val r=a.rig
        val out=mutableListOf<Advice95>()
        val m=r.mode
        if(r.suspended)return listOf(Advice95("Camera paused","Tap Resume camera to restore the viewfinder. You can review saved takes while the sensor is parked.","overheating",1,target="cine94.resume"))
        if(!r.ready && !r.rolling && r.issue.isNotBlank())out.add(Advice95("Camera status",r.issue,"formats",2))
        if(a.section951()=="Film"||r.printFilm)out.add(Advice95("Film output",
            if(r.printFilm)"The grade is permanent. Stop recording and choose Clean master to keep editing options open."
            else "Choose a family and stock. The preview changes while the master stays clean. For a permanent SDR recording enable Print to video.",
            "colour",if(r.printFilm)3 else 1,target="cine94.printFilm"))
        if(!r.audio)out.add(Advice95("Silent recording",if(r.rolling)"This take has no microphone track. Finish the take before changing Sound." else "Sound is off. Select Sound on the Camera tab if you need speech. Leave it off for a silent shot.","microphone",2,target="cine94.audio"))
        val l=r.live
        if(!r.rolling&&r.ready){
            val light=r.meter
            if(light!=null){
                if(light.clipped.any{it>3})out.add(Advice95("Bright channel near clipping","Inspect the RGB parade. Lower exposure if important detail is lost. A clipped original cannot be fully recovered.","highlights",2,target="cine94.Meter"))
                if(light.grey<15)out.add(Advice95("Dark centre","Check the subject on the waveform before lifting shadows. Add soft light to control noise.","shadows",1,target="cine94.Meter"))
            }
            shutter(l.fps,l.ns)?.let{out.add(Advice95("Shutter angle",it,"shutter",1,target="cine94.Exposure"))}
            if(l.iso>=800)out.add(Advice95("High ISO","ISO ${l.iso} may add noise. Add soft light or lower ISO if motion and exposure allow.","sensitivity",1,target="cine94.Exposure"))
            if(r.fps!=r.project && r.project>0)out.add(Advice95("Check your frame rate","Project ${r.project} fps • capture "+(if(r.fps==0)"Auto" else "${r.fps} fps")+". Match them for normal speed when supported.","frame rate",1,target="cine94.Camera"))
        }
        if(m!=null)out.add(Advice95("${m.name}  ·  ${m.profile}",if(m.hdr)"HLG10 uses an HDR transfer. Avoid a Samsung Log conversion. Verify the HDR display and export." else "For SDR try Natural first. Compare Portrait for faces or Night in dim scenes. Check the ungraded master before export.","lut",1,target="cine94.Grade"))
        return out
    }
    fun analyse(a:Activity,key:String):List<Advice95>{
        val output=mutableListOf<Advice95>()
        val s=sample(a)
        dangers(s.heat,s.free,s.percent)?.let{output.add(it)}
        if(SystemClock.elapsedRealtime()<risingUntil&&(s.heat?:0)==1)
            output.add(Advice95("Heat increasing","Thermal status has moved up. Pause optional effects if the trend continues.","overheating",1))
        val pane=LensGlass16.pane(a)
        if(pane!=null && !pane.streaming && pane.usesGlass)
            output.add(Advice95("Preview check",pane.status+". Close conflicting apps or check Camera access. Retry respects active calls and cooling.","camera access",2,"retry"))
        when{
            key=="Camera glass"->output.add(Advice95("Preview before saving","Default keeps clear rings and a 20% dim. Tap Cards to edit one ring. Cancel discards this draft.","clear rings",target="lens16.tab3"))
            key=="Colour picker"->output.add(Advice95("Match a colour","Choose Picture, touch a point and use Original for a full-resolution sample. Pin several colours before leaving.","colour picker",target="spectrum18.photo"))
            key=="Options"->output.add(Advice95("Inspect this panel","Use Explain controls to check a setting before changing it.","settings"))
            a is Cinema94->output.addAll(cinema(a))
            a is DevelopUgandaCameraActivity->{
                camera(a)?.let{output.add(it)}
                output.add(Advice95("Prepare the shot","Tap AF to check focus, then Monitor to examine highlights. Lock white balance when lighting is steady.","focus",target="cam62_AF"))
            }
            key=="Workflow"->{
                val n=if(prefs(a).getBoolean("session",false))Session951.resume(a) else stage(a)
                val pending=remaining(a,n)
                output.add(Advice95(stages[n]+"   /   "+pending.size+" left",pending.firstOrNull()?:"Checklist complete. Review your choices before the next stage.",stages[n],target=if(n==0)"wf59_live16" else "stage88"))
            }
            key=="Colour studio"->output.add(Advice95("Choose the source first","Verify the transfer and gamut. Balance exposure and skin tones before applying a creative look.","colour grading"))
            key=="Transfers"->output.add(Advice95("Stalled transfer","Check Wi-Fi, free space and queue status. Pause a large upload during a weak call, then resume when the connection improves.","Manage a transfer"))
            key=="Call history"->output.add(Advice95("Missed calls","Review the incoming entry and check the time before calling back. If calls arrive silently, open Call check.","Check missed calls"))
            key=="Account transfer"->output.add(Advice95("Protect the old device","Keep the old phone signed in until you have verified the backup and restored the account on your new phone.","Move your account"))
            key=="Phone tools"->output.add(Advice95("Favourite shortcuts","Choose a contact and set a preferred action. Check widget privacy before pinning it to the home screen.","Pin your favourites"))
            key=="Conversation"->output.add(Advice95("Verify this chat","Compare verification details over a second trusted channel before sharing sensitive documents.","Verify a chat"))
            key=="Calls"||key=="Call readiness"->{
                val ready=Pulse87.readiness(a)
                output.add(Advice95("Incoming calls","$ready  ·  Push "+(if(Relay85.push)"registered" else "unconfirmed")+". Test with a second phone and the screen locked to confirm delivery.","ringing",if(ready.contains("blocked",true))2 else 1))
            }
            key=="Messages"->output.add(Advice95("Messages and files","Check the delivery symbol before retrying. For a stalled file verify the network and available storage.","transfer"))
            else->output.add(Advice95(key,LiveCoachCopy.page(key),key))
        }
        output.addAll(0,Session951.advice(a,key))
        return output.sortedByDescending{it.priority}
    }
    fun stage(a:Activity):Int{
        fun find(v:View):Int{
            if(v.tag=="studio_section_tab"&&v.isSelected && v is android.widget.TextView)
                return stages.indexOfFirst{it.equals(v.text.toString(),true)}
            if(v is android.view.ViewGroup)for(i in 0 until v.childCount){val n=find(v.getChildAt(i));if(n>=0)return n}
            return -1
        }
        return find(a.window.decorView).coerceAtLeast(0)
    }
    fun remaining(a:Activity,n:Int)=Session951.tasks(a,n).filterIndexed{i,_->!Session951.done(a,n,i)}
    fun metrics(a:Activity,key:String):String=buildString{
        append(resources(a))
        append("\n"+Session951.load(a))
        when{
            a is Cinema94->{
                val r=a.rig
                val l=r.live
                append("\nCapture  ${l.fps.roundToInt()} fps   /   Project  ${r.project} fps\nISO ${l.iso.takeIf{it>0}?:"—"}    ${l.shutter}    WB ${r.wbName}")
                val bits=if(r.rolling)r.bps else r.rate*1000000L
                append("\n"+Rules951.runtime(sample(a).free?.let{recordingMinutes(it,bits)},baseline?.minutes))
                if(r.rolling&&r.audio)append("\n"+r.levels951.summary())
                sample(a).free?.let{free->recordingMinutes(free,bits)?.let{append("\nStorage estimate   ~$it min at ${bits/1000000} Mbps")}}
                if(r.meter!=null && !r.rolling)append("\nLast centre sample   ${r.meter?.grey?.roundToInt()}%")
                a.coachTake95()?.let{append("\nLast take   $it")}
            }
            a is DevelopUgandaCameraActivity->append("\n"+a.coachData95())
            privatePage(a)->{
                append("\nInternet   "+Pulse87.route(a)+"\nIncoming   "+Pulse87.readiness(a))
                append("\n"+Session951.delivery(a)+"\n"+Receipts952.text(a))
                if(IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE)
                    append("\n"+IslandAppCallState.current84()?.coachCall95().orEmpty())
            }
            key=="Camera glass"->LensGlass16.mix(a).let{append("\nClear ${it.clear}%   /   Dim ${it.shade}%   /   Blur ${it.blur}%")}
            else->LensGlass16.pane(a)?.let{append("\n"+it.status)}
        }
    }
    private val recommendations=WeakHashMap<Activity,String>()
    fun publish(a:Activity,value:String?){if(value==null)recommendations.remove(a)else recommendations[a]=value}
    fun headline(a:Activity)=recommendations[a]
}
