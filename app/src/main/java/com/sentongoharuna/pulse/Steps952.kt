package com.sentongoharuna.pulse

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.os.SystemClock
import java.util.WeakHashMap

internal object Steps952{
    // Use app-owned IDs and the dialog creation site. No message text, typed values or person names.
    private val sites=WeakHashMap<View,String>()
    fun register(root:View){
        val source=Throwable().stackTrace.firstOrNull{it.className.startsWith("com.sentongoharuna.")&&
            !it.className.contains("LiveCoach")&&!it.className.contains("DialogStyler")&&!it.className.contains("Steps952")}
        if(source!=null)sites[root]=source.className+"."+source.methodName+source.lineNumber
    }
    fun name(a:Activity,root:View,page:String):String{
        if(page=="Options"){
            if(Guidance95.privatePage(a))return "Private settings"
            for((index,name) in MainCameraAdjustments.groups.withIndex())
                if(root.findViewWithTag<View>("adjust952.$index")!=null)return name
            val site=sites[root]?.substringAfterLast('.')?.lowercase().orEmpty()
            return when{
                "export" in site || "deliver" in site->"Export settings"
                "lens" in site||"format" in site->"Camera format"
                "audio" in site||"sound" in site->"Sound settings"
                "grade" in site||"colour" in site->"Colour settings"
                "workflow" in site->"Workflow options"
                else->Guidance95.key(a,a.window.decorView)+" options"
            }
        }
        return when(page){
            "Camera glass"->"Camera glass · "+listOf("View","Style","Camera","Cards").getOrElse(Session20.currentOwner(a)?.page?:0){"View"}
            "Cinematic"->page+" · "+(a as? Cinema94)?.section951().orEmpty()
            "Colour studio"->page+" · "+(a as? Studio943)?.section951().orEmpty()
            "Workflow"->"Workflow · "+Guidance95.stages[Guidance95.stage(a).coerceIn(0,5)]
            else->page
        }
    }
    fun placement(a:Activity,root:View,page:String,base:String):String{
        val size=a.resources.configuration
        val sub=when(page){
            "Options"->name(a,root,page)
            "Workflow"->if(root.width>0)Guidance95.stage(a).toString() else ""
            "Camera glass"->Session20.currentOwner(a)?.page.toString()
            "Colour studio","Cinematic"->name(a,root,page)
            else->""
        }
        return a.javaClass.simpleName+"/"+base+"/"+(sites[root]?.hashCode()?:0)+"/"+sub+"/"+size.orientation+"/"+(size.screenWidthDp>=600)
    }
    fun stable(a:Activity,root:View,page:String):String{
        val size=a.resources.configuration
        val lane=when(page){
            "Options"->sites[root].orEmpty().trimEnd{it.isDigit()}+"/"+name(a,root,page)
            "Camera glass"->Session20.currentOwner(a)?.page.toString()
            else->name(a,root,page)
        }
        return "v3/"+a.javaClass.simpleName+"/"+page+"/"+lane+"/"+size.orientation+"/"+(size.screenWidthDp>=600)
    }
    private val actions=WeakHashMap<Activity,Pair<Long,List<String>>>()
    fun remember(a:Activity,id:String){
        val now=SystemClock.elapsedRealtime()
        Progress953.record(id.lowercase())
        val last=actions[a]?.takeIf{now-it.first<120000L}?.second.orEmpty()
        actions[a]=now to (last.filter{it!=id}+id).takeLast(5)
    }
    fun sequence(ids:List<String>):String?=when{
        ids.size<2->null
        ids.last()=="output"&&"grade" in ids->"Delivery after grading • compare skin tones with bypass, then test a short export."
        ids.last()=="grade"&&"input" in ids->"Input to grade • check the technical transform once before adding a creative look."
        ids.last()=="format"&&"lens" in ids->"New lens and format • recheck frame rate, exposure and stabilisation before recording."
        ids.last() in listOf("fps","project","shutter","angle")&&ids.count{it in listOf("fps","project","shutter","angle")}>=2->"Motion setup • compare capture and project rates. Check shutter and flicker at the actual frame rate."
        ids.last()=="audio"->"Preparing a take • check the microphone and record a short test."
        else->null
    }
    fun intent(a:Activity)=actions[a]?.takeIf{SystemClock.elapsedRealtime()-it.first<120000L}?.let{sequence(it.second)}
    fun checked(a:Activity,stage:Int,i:Int){
        val p=Guidance95.prefs(a)
        if(p.getBoolean("session",false)&&p.getBoolean("track952",true))Session951.mark(a,stage,i,true)
    }
    fun exportIssue(ready:Boolean,matte:Boolean,preview:Boolean,hot:Boolean,space:Long)=when{
        !ready->"Select and verify the source transfer under Input before exporting."
        matte->"Turn off Matte to export the colour image."
        !preview->"Wait for a processed preview before exporting."
        hot->"Rendering is paused for heat. Allow the phone to cool."
        space<400000000L->"Free at least 400 MB of working space before rendering."
        else->null
    }
    fun disabled(v:View,a:Activity?):String?{
        if(v.isEnabled)return null
        if(v.contentDescription?.startsWith("Increase ")==true)return "This is the highest available value. Decrease it to enable this button."
        if(v.contentDescription?.startsWith("Decrease ")==true)return "This is the lowest available value. Increase it to enable this button."
        return when(val id=v.tag as? String){
            "lens16.undo"->"Change a setting first to enable Undo."
            "lens16.redo"->"Undo a change before using Redo."
            "lens16.recall"->"Choose Save look on the Style tab first."
            "lens16.blur","lens16.look3"->"Blur requires Android 12 and a supported window."
            "cine94.record"->(a as? Cinema94)?.rig?.let{r->when{
                r.suspended->"Return to Camera and resume after cooling."
                r.issue.isNotBlank()->"Return to Camera, check permission and retry the lens."
                !r.ready->"Wait for lens and stream setup before recording."
                else->null
            }}
            else->if(a is Studio943 && id?.startsWith("studio.")==true)a.issue952() else null
        }
    }
    fun describe(v:View,title:String):String?{
        val id=v.tag as? String
        val s=title.lowercase()
        return when{
            id=="lens16.finder"->"Adjust only the main viewfinder. Zero keeps the camera picture clear. The saved file is unchanged."
            id=="lens16.keys"->"Darken the inside of camera buttons without dimming the picture."
            id=="lens16.shade"->"Adjust the background behind settings. Closing the panel restores the independent viewfinder."
            id=="lens16.clear"->"At 100 percent the button interior is transparent. Change the Camera tab separately for the main controls."
            id=="lens16.rings952"->"Use main-camera outlines on other app controls. Switch off to keep their original styling."
            id=="lens16.blur"->"Softens the camera behind settings. Choose zero for less GPU work."
            id=="lens16.done"->"Save the displayed camera and panel settings together. Cancel discards both drafts."
            id=="lens16.undo"||id=="lens16.redo"->"Move through the current draft. A slider drag counts as a single change."
            id=="cine94.audio"->"Enable microphone capture before the take. Verify the input with a short test."
            id=="cine94.project"->"Select the timeline speed. Match Capture for normal motion or use a faster capture rate for slow motion."
            "vectorscope" in s->"Angle represents hue. Distance from the centre shows colour strength. Check a grey reference near the centre."
            "parade" in s->"Compare the red, green and blue traces on neutral objects. Watch for clipped peaks."
            "zebra" in s->"Stripes mark the selected brightness band. Confirm texture with the waveform before lowering exposure."
            "peaking" in s->"Highlights fine edges for focusing. Confirm the subject at magnification."
            "histogram" in s->"Shadows are on the left and bright tones on the right. A pile at either edge suggests clipping."
            "waveform" in s->"Trace brightness across the image. Use a neutral reference before judging the highlights."
            "bypass" in s->"Compare this frame with the grade disabled before committing changes."
            "export" in s->"Save a separate copy. Check the input profile, free space and a short playback sample."
            v is HorizontalScrollView->"Swipe horizontally to reach the remaining choices."
            v is ScrollView->"Swipe vertically to reveal additional controls."
            v is AbsListView->"Scroll through available items and tap one to select it."
            v is ViewGroup && v.isClickable && v.childCount>0->"Tap the outlined group to adjust "+title+". Check its displayed value after choosing."
            else->null
        }
    }
}
