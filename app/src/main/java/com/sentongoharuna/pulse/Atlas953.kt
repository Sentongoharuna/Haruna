package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.util.WeakHashMap

internal object Atlas953 {
    private var pages:JSONObject?=null
    fun purpose(a:Activity):String {
        val catalog=pages ?: a.assets.open("coach953.json").bufferedReader().use{JSONObject(it.readText())}.also{pages=it}
        return catalog.optString(a.javaClass.simpleName,"Check the available actions and review your settings before continuing.")
    }
    fun context(a:Activity,root:View,key:String):String{
        val name=Steps952.name(a,root,key)
        val advice=when(key){
            "Camera glass"->"View controls panels. Camera controls the finder. Cards affects individual outlines. Check the result with Cancel before saving."
            "Colour picker"->"Choose hue and saturation, then brightness. Use colour returns to the draft. Apply saves the draft."
            "Options"->if(Guidance95.privatePage(a))"Only the controls you choose can change these private settings." else
                "Review the current values before confirming. Use Explain controls to check unavailable actions."
            "Workflow"->Guidance95.remaining(a,Guidance95.stage(a).coerceIn(0,5)).firstOrNull()?.let{"Next unchecked task • "+it}?:purpose(a)
            else->purpose(a)
        }
        return name+"\n"+advice
    }
    fun explain(v:View):String?{
        val tag=v.tag as? String
        return when{
            tag=="spectrum18.field"->"Move across the spectrum to select hue and saturation or tap a photo to sample a pixel. Adjust brightness separately."
            tag=="spectrum18.brightness"->"Move right for a brighter version of the chosen colour. Zero makes it black."
            tag=="spectrum18.hex"->"Enter six hexadecimal digits in red, green, blue order. FFC000 gives warm yellow."
            tag=="lens16.default19"->"Use clear outlines over a lightly shaded panel. This keeps your independent camera values."
            tag=="lens16.reset952"->"Set viewfinder dimming to 20% and button fill to zero. Apply to save or Cancel to reverse."
            tag=="lens16.reset"->"Restore the default workflow layout and panel. Use Reset camera separately for the viewfinder."
            tag=="lens16.compare"->"Hold to compare the camera without panel controls. Release to return to your draft."
            tag=="lens16.cancel"->"Discard the draft including pending camera changes. Your previously saved values return."
            tag=="lens16.redo"->"Reapply the last undone draft change. A new edit replaces the redo path."
            tag=="cine94.record"->"Start or stop a take. Confirm lens, exposure and sound before recording. Wait for the file report before leaving."
            tag=="cine94.lens"->"Select a lens first. A different lens can change compatible formats and reset exposure."
            tag=="cine94.format"->"Choose codec, resolution and dynamic range for this lens. A larger frame increases storage use and heat."
            v is Scope942->"Tap to change scope. Compare the channels for colour balance and look for broad flat peaks before raising exposure."
            v is SeekBar->null
            v is RatingBar->"Choose a rating in steps of "+v.stepSize+". Current rating "+v.rating+" out of "+v.numStars+"."
            v is NumberPicker->"Scroll between "+v.minValue+" and "+v.maxValue+". Current value "+v.value+"."
            else->null
        }
    }
    fun blocker(v:View,a:Activity?):String?{
        if(v.isEnabled)return null
        (v.getTag(R.id.du_requirement953) as? String)?.let{return it}
        val id=v.tag as? String
        return when{
            id=="lens16.compare"->"Turn Live on at the top of Camera glass before comparing."
            id=="spectrum18.apply"->"Enter a valid six-digit colour or tap the spectrum first."
            id=="cards17.paste"->"Copy a card style before you paste it."
            id=="cards17.locate"->"Select an individual ring instead of the group."
            id=="cine94.record" && a is Cinema94 && a.rig.stopping->"Wait for the current take to finish saving."
            id=="cine94.record" && a?.checkSelfPermission(android.Manifest.permission.CAMERA)==-1->"Camera permission is blocked. Allow it in Android app settings."
            v is SeekBar && v.max==0->"This selection offers no adjustment range."
            else->null
        }
    }
    fun state(v:View):String=when(v){
        is SeekBar->{
            val lo=if(android.os.Build.VERSION.SDK_INT>=26)v.min else 0
            val pos=(v.progress-lo)*100L/(v.max-lo).coerceAtLeast(1)
            " Range "+lo+"–"+v.max+" • "+pos+"% along the slider."
        }
        is CheckedTextView->if(v.isChecked)" Checked." else " Unchecked."
        else->if(v.isSelected)" Selected." else ""
    }
    // Keep only a weak control reference while the guide is open. Never click for the operator.
    fun guide(a:Activity,v:View){
        val tag=when(v.tag){
            "lens16.compare"->"lens16.on"
            "lens16.redo"->"lens16.undo"
            "spectrum18.apply"->"spectrum18.hex"
            "cards17.paste"->"cards17.copy"
            else->null
        }
        val found=tag?.let{v.rootView.findViewWithTag<View>(it)}?.takeIf{it.isShown && it.isEnabled}
        Walk95.point(a,found?:v)
        a.notice20(if(found!=null)"Check this prerequisite first." else blocker(v,a)?:Steps952.disabled(v,a)?:"Recheck this control after resolving its requirements.")
        val ref=WeakReference(v)
        val owner=WeakReference(a)
        v.postDelayed(object:Runnable{
            var tries=0
            override fun run(){
                val current=ref.get()?:return
                val host=owner.get()?:return
                if(!current.isAttachedToWindow||host.isDestroyed||host.isFinishing)return
                if(current.isEnabled&&current.isShown&&current.hasWindowFocus()){
                    Walk95.point(host,current);host.notice20("The control is available again.")
                }else if(++tries<20)current.postDelayed(this,900)
            }
        },900)
    }
    fun inventory(a:Activity,root:ViewGroup){
        if(Guidance95.privatePage(a))return
        val entries=LiveCoach.items(root).filter{it.action && it.target!=null}
        val unavailable=entries.filter{it.target?.isEnabled==false}
        val list=unavailable+entries.filter{it.target?.isEnabled==true}
        val d=AlertDialog.Builder(a).setTitle("Visible controls  ·  "+entries.size+"   /   "+unavailable.size+" unavailable")
            .setItems(list.map{(if(it.target?.isEnabled==true)"  " else "Paused  ·  ")+it.title}.toTypedArray()){_,i->
                val item=list[i]
                val target=item.target?:return@setItems
                if(!target.isAttachedToWindow)return@setItems
                AlertDialog.Builder(a).setTitle(item.title).setMessage(item.detail)
                    .setPositiveButton("Show me"){_,_->if(target.isEnabled)Walk95.point(a,target)else guide(a,target)}
                    .setNeutralButton("Recheck"){_,_->if(root.isAttachedToWindow)inventory(a,root)}
                    .setNegativeButton("Close",null).show()
            }.setNegativeButton("Close",null).create()
        d.window?.decorView?.tag="du.coach.guide"
        d.show()
    }
}

/** Alongside the real availability rule. Keep the framework state and click handler intact. */
internal fun <T:View> T.requires953(condition:String):T{
    if(getTag(R.id.du_requirement953)!=condition)setTag(R.id.du_requirement953,condition)
    return this
}
