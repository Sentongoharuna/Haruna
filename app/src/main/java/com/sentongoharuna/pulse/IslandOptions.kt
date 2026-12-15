package com.sentongoharuna.pulse

import android.app.Activity
import android.content.SharedPreferences
import android.widget.LinearLayout
import android.widget.TextView

/** A local choice shadows the shared default until the operator restores inheritance. */
internal class IslandOptions(private val prefs:SharedPreferences, page:DevelopUgandaCameraPage?) {
    private val prefix="is17."+(page?.name ?: "all")+"."
    private val shared="is17.all."
    fun on(id:String)=prefs.getBoolean(prefix+id,prefs.getBoolean(shared+id,true))
    fun choose(id:String,value:Boolean)=prefs.edit().putBoolean(prefix+id,value).apply()
    fun index(id:String,n:Int)=prefs.getInt(prefix+id,prefs.getInt(shared+id,0)).coerceIn(0,n-1)
    fun advance(id:String,n:Int)=prefs.edit().putInt(prefix+id,(index(id,n)+1)%n).apply()
    fun restore()=prefs.edit().apply { prefs.all.keys.filter { it.startsWith(prefix) }.forEach { remove(it) } }.apply()
    val accent get()=colours[index("colour",colours.size)]
    val opacity get()=listOf(240,205,165,255)[index("opacity",4)]
    val spring get()=listOf(1.3f,0f,2.2f)[index("spring",3)]
    val duration get()=listOf(310L,210L,450L)[index("speed",3)]
    companion object {
        val colours=listOf(SignalLights.MINT,SignalLights.ICE,0xffffbe73.toInt(),0xffc1a7ff.toInt(),0xfffafcff.toInt())
        val stages=linkedMapOf(
            "Home" to listOf("enabled" to "Show in the viewfinder", "motion" to "Animate changes", "haptic" to "Touch feedback"),
            "Prepare" to listOf("battery" to "Battery level", "storage" to "Space remaining", "heat" to "Heat warnings"),
            "Shoot" to listOf("clock" to "Recording time", "audio" to "Live microphone waveform", "pulse" to "Pulse the recording light",
                "zoom" to "Zoom scale and controls", "ev" to "Exposure and brightness scale", "focus" to "Focus confirmation"),
            "Direct" to listOf("subject" to "Tracked object and score", "split" to "Second activity bubble", "swipe" to "Swipe between readings", "alerts" to "Expand for important changes"),
            "Review" to listOf("progress" to "Capture and processing progress", "saved" to "Saved take confirmation", "review" to "Open the latest take"),
            "Deliver" to listOf("report" to "Video report shortcut", "queue" to "Delivery queue shortcut")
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
                fun value()=title+"    ·    "+labels[rules.index(id,labels.size)]
                val button=WorkflowSetup.button(a,value(),"is17_"+id){}
                button.setOnClickListener{WorkflowTouch.action(it);rules.advance(id,labels.size);button.text=value()}
                box.addView(button)
            }
            cycle("position","Position",listOf("Centre","Left","Right","Lower"))
            cycle("colour","Accent",listOf("Mint","Ice","Apricot","Violet","White"))
            cycle("opacity","Opacity",listOf("94%","80%","65%","100%"))
            cycle("spring","Bounce",listOf("Soft","None","Lively"))
            cycle("speed","Motion",listOf("Natural","Quick","Relaxed"))
            cycle("feedback","Haptics",listOf("Tap","Light","Firm"))
        }
        if(stage=="Direct")box.addView(WorkflowSetup.title(a,"Object scores appear only when the current camera supplies a fresh detection."))
        if(stage=="Shoot")box.addView(WorkflowSetup.title(a,"The red recording indicator stays visible when the timer is hidden. Unavailable controls are dimmed."))
    }
}
