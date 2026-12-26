package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import java.util.WeakHashMap

internal object Glass992 {
    fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.crystal992",0)
    private var cached:Crystal992?=null
    fun current(c:Context):Crystal992 {
        cached?.let{return it}
        val p=prefs(c)
        if(!p.contains("active")){
            val app=c.applicationContext
            val info=app.packageManager.getPackageInfo(app.packageName,0)
            val legacy=info.firstInstallTime!=info.lastUpdateTime||LensGlass16.prefs(c).contains("steady19")||
                IconDock973.prefs(c).contains("current")||Session20.prefs(c).contains("size")
            p.edit().putString("active",Crystal992.preset(if(legacy)9 else 0).encode()).apply()
        }
        return (Crystal992.decode(p.getString("active","").orEmpty())?:Crystal992()).also{cached=it}
    }
    fun active(c:Context)=current(c).takeIf{it["preset"]!=9}
    fun save(c:Context,v:Crystal992){
        val old=current(c)
        if(v.encode()!=old.encode())prefs(c).edit().putString("back",old.encode()).putString("active",v.encode()).apply()
        cached=v
        Cards17.invalidate()
    }
    fun mix(c:Context,m:GlassMix16):GlassMix16 {
        val t=active(c)?:return m
        return m.copy(clear=maxOf(1,t["buttons"]),shade=t["shade"],blur=if(t.on("steady"))0 else t["blur"],
            edge=t["light"],accent=t.col("edge"),steady=false)
    }
    fun face(c:Context,t:Crystal992,key:String,pressed:Boolean=false,selected:Boolean=false,accent:Int?=null):GradientDrawable{
        val dp=c.resources.displayMetrics.density
        val base=when(key){"cards"->"card";"panels","menus"->"base";"notices"->"island";else->"surface"}
        val a=if(pressed)220 else if(t.on("sun")&&key!="panels")maxOf(200,t.opacity(key)) else t.opacity(key)
        val color=t.col(base)
        val border=if(pressed)Color.WHITE else if(selected)accent?:t.col("track") else t.col("edge")
        val strength=when{pressed||selected||t.on("bold")->255;key=="panels"->0;else->80+175*t["light"]/100}
        val shape=GradientDrawable().apply{
            cornerRadius=dp*when(t["shape"]){0->if(key=="buttons")80 else 18;1->12;2->80;3->0;else->t["radius"]}
            // Round controls follow the available height without stretching their text.
            if(t["blend"]>0&&key in listOf("buttons","cards")){
                orientation=GradientDrawable.Orientation.values()[t["angle"]]
                colors=t.stops().mapIndexed{i,k->ColorUtils.setAlphaComponent(if(i==0)color else
                    ColorUtils.blendARGB(color,t.col(k),t["blend"]/100f),a)}.toIntArray()
            }else setColor(ColorUtils.setAlphaComponent(color,a))
            if(strength>0)setStroke(maxOf(1,(dp*if(pressed||t.on("bold"))2f else if(selected)1.45f else .8f).toInt()),ColorUtils.setAlphaComponent(border,strength))
        }
        return shape
    }
    fun control(v:View,t:Crystal992,key:String,active:Boolean=false)=StateListDrawable().apply{
        val accent=(v.context as? Activity)?.let{IconDock973.forHost(it)?.hue}
        addState(intArrayOf(android.R.attr.state_pressed),face(v.context,t,key,true,true,accent))
        val on=face(v.context,t,key,false,true,accent)
        addState(intArrayOf(android.R.attr.state_focused),on)
        addState(intArrayOf(android.R.attr.state_selected),on)
        addState(intArrayOf(),if(active)on else face(v.context,t,key))
    }
    private class Type(v:TextView){
        val px=v.textSize;val weight=v.typeface;val ink=v.textColors;val spacing=v.letterSpacing;val figures=v.fontFeatureSettings

        var theme:Crystal992?=null
        fun restore(v:TextView){
            v.setTextSize(0,px);v.typeface=weight;v.setTextColor(ink);v.letterSpacing=spacing;v.fontFeatureSettings=figures

        }
    }
    private val types=WeakHashMap<TextView,Type>()
    fun type(v:TextView,t:Crystal992?){
        if(t==null){types.remove(v)?.restore(v);return}
        val old=types.getOrPut(v){Type(v)}
        if(old.theme===t)return
        old.theme=t
        val color=if(t.on("sun")){if(ColorUtils.calculateLuminance(t.col("surface"))>.45)Color.BLACK else Color.WHITE}else t.col("ink")
        if(!v.isSelected)v.setTextColor(color)
        v.setTextSize(0,old.px*(if(v.maxLines==1)minOf(110,t["size"]) else t["size"])/100f)
        v.letterSpacing=if(t["spacing"]==0)old.spacing else t["spacing"]*.0014f
        v.typeface=when(t["weight"]){1->Typeface.create("sans-serif-medium",0);2->Typeface.create(old.weight,Typeface.BOLD);else->old.weight}
        v.fontFeatureSettings=if(t.on("digits"))"tnum" else old.figures

    }
    fun outlined(v:TextView,bg:Drawable,t:Crystal992):Drawable =
        if(t.on("halo"))LayerDrawable(arrayOf(bg,GlassInk17(v))) else bg
    fun bar(v:SeekBar,t:Crystal992){
        val c=ColorStateList.valueOf(t.col("track"));v.progressTintList=c;v.thumbTintList=c
    }
}
internal fun Crystal992.col(key:String)=this[key] or Color.BLACK
