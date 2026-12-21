package com.sentongoharuna.pulse

import android.app.Activity
import android.content.SharedPreferences
import android.widget.LinearLayout
import android.widget.TextView

/** A local choice shadows the shared default until the operator restores inheritance. */
internal class IslandOptions(private val prefs:SharedPreferences, private val page:DevelopUgandaCameraPage?) {
    private val prefix="is17."+(page?.name ?: "all")+"."
    private val shared="is17.all."
    fun on(id:String)=prefs.getBoolean(prefix+id,prefs.getBoolean(shared+id,id!="sounds57" && id!="during57" && id!="voice" && id!="voiceMarks" && id!="level40"))
    fun choose(id:String,value:Boolean)=prefs.edit().putBoolean(prefix+id,value).apply()
    fun index(id:String,n:Int)=prefs.getInt(prefix+id,prefs.getInt(shared+id,0)).coerceIn(0,n-1)
    fun advance(id:String,n:Int)=prefs.edit().putInt(prefix+id,(index(id,n)+1)%n).apply()
    fun restore40(){
        prefs.edit().apply{
            listOf("ticker40","level40","guide40","wave40","eco40","pattern40").forEach{remove(prefix+it)}
        }.apply()
    }
    fun restore()=prefs.edit().apply { prefs.all.keys.filter { it.startsWith(prefix) }.forEach { remove(it) } }.apply()
    val followsCamera get()=!prefs.contains(prefix+"colour") && !prefs.contains(shared+"colour")
    val accent get()=if(page!=null && followsCamera)Field58.colour(prefs,page) else colours[index("colour",colours.size)]
    val opacity get()=listOf(240,205,165,255)[index("opacity",4)]
    val spring get()=listOf(1.3f,0f,2.2f)[index("spring",3)]
    val duration get()=listOf(310L,210L,450L)[index("speed",3)]
    companion object {
        val colours=listOf(SignalLights.MINT,SignalLights.ICE,0xffffbe73.toInt(),0xffc1a7ff.toInt(),0xfffafcff.toInt())
        val actions=listOf("Shutter", "Start video", "Take photo", "Switch lens", "Mark moment", "Voice command", "Review")
        val stages=linkedMapOf(
            "Home" to listOf("enabled" to "Show in the viewfinder", "motion" to "Animate changes", "haptic" to "Touch feedback",
                "liquid" to "Liquid transitions", "triple" to "Three live activities", "idle" to "Shrink when idle",
                "magnet" to "Avoid faces and tracked details", "tints" to "Activity colours", "patterns" to "Distinct haptic patterns",
                "double" to "Double-tap shortcut", "slide" to "Hold and slide for zoom or EV"),
            "Prepare" to listOf("battery" to "Battery level", "storage" to "Space remaining", "heat" to "Heat warnings",
                "clarity" to "Live sharpness estimate", "lens" to "Haze or covered lens warning", "shake" to "Camera shake warning",
                "guide40" to "Centre and sky readings","level40" to "Viewfinder horizon","eco40" to "Reduce work when warm",
                "light" to "Exposure warnings only", "remaining" to "Estimated recording minutes"),
            "Shoot" to listOf("ticker40" to "Cycle live recording data","wave40" to "Keep live waveform visible","clock" to "Recording time", "audio" to "Live microphone waveform", "pulse" to "Pulse the recording light",
                "zoom" to "Zoom scale and controls", "ev" to "Exposure and brightness scale", "focus" to "Focus confirmation",
                "soundCheck" to "Clipping, loud sound and silence", "quality" to "Resolution, bitrate and frame gaps",
                "marks" to "Mark moments during recording", "voice" to "Voice commands on this device"),
            "Direct" to listOf("subject" to "Tracked object and score", "split" to "Second activity bubble", "swipe" to "Swipe between readings", "alerts" to "Show important changes",
                "follow" to "Follow a selected detail and check focus"),
            "Review" to listOf("progress" to "Capture and processing progress", "saved" to "Saved take confirmation", "review" to "Open the latest take",
                "thumb" to "Preview latest thumbnail", "voiceMarks" to "Find spoken marks after saving"),
            "Deliver" to listOf("report" to "Video report shortcut", "queue" to "Delivery queue shortcut",
                "notices62" to "Notification count in Island","jobs" to "Activity centre above other apps", "exports" to "Export and processing progress",
                "uploads" to "Upload status", "completed" to "Completed tasks")
        )
    }
}

internal fun islandOptions(a:Activity, page:DevelopUgandaCameraPage?, group:()->LinearLayout, changeScope:()->Unit){
    val rules=IslandOptions(WorkflowSetup.prefs(a),page)
    val name=page?.let(IslandDesk::name) ?: "All cameras"
    fun heading(box:LinearLayout,s:String){
        box.addView(TextView(a).apply{
            text=s; textSize=15f;setTextColor(rules.accent)
            setPadding(a.px15(8),a.px15(9),a.px15(8),a.px15(7))
        })
    }
    val top=group()
    heading(top,"$name   /   Live island")
    top.addView(WorkflowSetup.title(a, if(page!=null)"Only changes made here override the shared settings. Tap the island for details, hold for controls or swipe up to fold it away."
        else "These defaults apply to every camera without a local override."))
    top.addView(WorkflowSetup.button(a,"Dynamic Islands  ·  status, modes and feedback","is57_settings"){settings57(a,page)})
    top.addView(WorkflowSetup.button(a,if(page!=null)"Edit shared defaults" else "Back to this camera","is17_scope",changeScope))
    top.addView(WorkflowSetup.button(a,if(page!=null)"Use shared defaults" else "Restore original defaults","is17_restore"){
        rules.restore();a.recreate()
    })
    for((stage,flags) in IslandOptions.stages) {
        val box=group()
        heading(box,stage)
        for((id,title) in flags){
            WorkflowSetup.toggleFor(a,box,title,"is17_"+id,stage,{rules.on(id)}){rules.choose(id,it)}
        }
        if(stage=="Home"){
            fun cycle(id:String,title:String,labels:List<String>){
                fun value()=title+"    ·    "+(if(id=="colour" && rules.followsCamera)"Field Monitor" else labels[rules.index(id,labels.size)])
                val button=WorkflowSetup.button(a,value(),"is17_"+id){}
                button.setOnClickListener{WorkflowTouch.action(it);rules.advance(id,labels.size);button.text=value()}
                box.addView(button)
            }
            cycle("action","Double-tap",IslandOptions.actions)
            cycle("timeout","Shrink after",listOf("8 seconds","4 seconds","15 seconds","30 seconds"))
            cycle("position","Position",listOf("Centre","Left","Right","Lower"))
            cycle("colour","Accent",listOf("Mint","Ice","Apricot","Violet","White"))
            cycle("opacity","Opacity",listOf("94%","80%","65%","100%"))
            cycle("spring","Bounce",listOf("Soft","None","Lively"))
            cycle("speed","Motion",listOf("Natural","Quick","Relaxed"))
            cycle("pattern40","Event haptics",listOf("Standard","Quiet","Double","Firm"))
            cycle("feedback","Haptics",listOf("Tap","Light","Firm"))
        }
        if(stage=="Home")box.addView(WorkflowSetup.title(a,"Hold until the controls open, then slide horizontally for zoom or vertically for EV. Release to finish."))
        if(stage=="Prepare")box.addView(WorkflowSetup.title(a,"The sharpness score estimates visible detail. Flat scenes can look hazy. Warnings leave your brightness unchanged."))
        if(stage=="Review")box.addView(WorkflowSetup.title(a,"Say “mark moment” during a take. With voice and spoken marks enabled, a compatible Android 14+ recogniser scans the saved audio on this device. The words remain in your video."))
        if(stage=="Deliver")box.addView(WorkflowSetup.title(a,"In the Island tab, allow display over other apps and start the floating island to see tasks outside the camera."))
        if(stage=="Direct")box.addView(WorkflowSetup.title(a,"Object scores appear only when the current camera supplies a fresh detection."))
        if(stage=="Shoot")box.addView(WorkflowSetup.title(a,"Voice is off by default. Tap Speak, then say “start recording” in video mode or “take photo” in photo mode. During a take, double-tap to mark it."))
    }
}
