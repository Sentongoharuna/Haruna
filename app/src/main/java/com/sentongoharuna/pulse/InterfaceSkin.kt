package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import org.json.JSONObject
import java.util.Locale

/** A draft is private to its editor. Only Apply replaces the shared rendering settings. */
internal class InterfaceSkin(val spec:JSONObject=JSONObject()) {
    enum class Finish(val label:String,val swatches:String,val rounding:Int,val knob:String) {
        GRAPHITE("Graphite","1B1C1F 303135 F8F9FB CCFF38 728B99 393A3F",15,"Black"),
        PLAN("Blueprint","071922 112E39 F4FCFF 61E5D2 497580 146057",18,"Black"),
        COPPER("Copper","131519 26282E FFF9EF FFA66A 71615B A1401A",16,"Brass"),
        PEARL("Pearl","121B25 253341 F5FAFF 71F9E8 728493 195B79",21,"Silver"),
        NIGHT("Night","090C1E 181E39 F5F5FF C6B4FF 575F88 553F92",10,"Black"),
        FIELD("Field","080D13 111F2A FFFFFF FFCE69 8CA8BD 165977",7,"Silver"),
        LEGACY("Studio blue","0C1A2B 1C3047 FFFFFF FF75A4 506880 9D3F1A",18,"Black");
        val colors=swatches.split(" ").map { Color.parseColor("#"+it) }
    }
    // The six interfaces are separate from the editable colour schemes.
    val deck get()=if(basicLines) ConsoleStyle.LINES else
        ConsoleStyle.entries.firstOrNull { it.name==spec.optString("console") && it!=ConsoleStyle.LINES } ?: ConsoleStyle.CERAMIC
    val customDeck get()=deck.hardware
    fun selectDeck(style:ConsoleStyle){
        spec.remove("skin30")
        spec.put("unified21",true).put("cameraDepth","Follow app").put("lineCamera","Follow app")
        if(style==ConsoleStyle.LINES){ basic(true);return }
        // Keep layout, visibility, font size, individual camera overrides and finder framing.
        basic(false)
        pick(Finish.GRAPHITE)
        spec.put("console",style.name).put("radius",style.radius).put("hardware",true)
            .put("keyFinish",if(style.hardware)"Interface" else "Ceramic")
            .put("releaseCap",if(style.hardware)"Interface" else "Ceramic")
            .put("track",if(style.hardware)"Interface" else "Graphite").put("pilot","Follow theme")
            .put("knob",if(style.hardware)"Interface" else "Black")
            .put("photoDials",style.hardware).put("iconTone","White")
        if(depth==0)spec.put("relief",2)
        for((i,c) in style.tones.withIndex())spec.put("tone.$i",c)
        // Keep custom, readable colours. Drop incompatible overrides on a palette change.
        for(k in spec.keys().asSequence().toList())if(k.startsWith("stage.") || k.startsWith("lens.")){
            val tone=spec.optInt(k) or Color.BLACK
            if(minOf(ColorUtils.calculateContrast(tone,panel),ColorUtils.calculateContrast(tone,page))<4.5)spec.remove(k)
        }
    }
    val finish get()=Finish.entries.firstOrNull { it.name==spec.optString("finish") } ?: Finish.PLAN
    fun string(key:String,fallback:String)=spec.optString(key,fallback)
    fun flag(key:String,fallback:Boolean=true)=spec.optBoolean(key,fallback)
    fun n(key:String,default:Int,min:Int,max:Int)=spec.optInt(key,default).coerceIn(min,max)
    fun color(index:Int):Int=spec.optInt("tone.$index",finish.colors[index]) or Color.BLACK
    val page get()=color(0)
    val panel get()=color(1)
    val ink get()=color(2)
    val accent get()=color(3)
    val border get()=color(4)
    val primary get()=color(5)
    val knob get()=string("knob",finish.knob)
    val grid get()=flag("grid",finish==Finish.PLAN)
    val corners get()=n("radius",finish.rounding,0,26)
    val basicLines get()=flag("basicLines",false)
    val thick get()=if(basicLines)n("lineWeight",1,1,3) else n("weight",1,1,3)
    fun basic(value:Boolean) { spec.put("basicLines",value) }
    fun chooseCameraDepth(value:String){
        spec.put(if(basicLines)"lineCamera" else "cameraDepth",value)
    }
    val spacing get()=n("gap",8,6,12)
    val size get()=n("fontScale",100,100,126)
    val iconSize get()=n("icons",21,16,28)
    val graphite get()=finish==Finish.GRAPHITE
    // Saved materials keep precedence over the new Graphite defaults.
    val surfaceFinish get()=string("keyFinish",if(graphite)"Ceramic" else Relief.coat(this))
    val capFinish get()=string("releaseCap",if(graphite)"Ceramic" else "Red enamel")
    val ceramic get()=surfaceFinish=="Ceramic"
    val glaze get()=flag("glaze")
    val depth get()=if(!basicLines && flag("hardware"))n("relief",2,0,3) else 0
    val defaultFit get()=flag("finderFit",false)
    val cameraDepth get()=string(if(basicLines)"lineCamera" else "cameraDepth","Follow app")
    // Overriding the finder does not mutate the workspace or any saved look.
    fun forCamera():InterfaceSkin {
        val choice=cameraDepth
        if(choice!="3D" && choice!="Flat")return this
        return copy().apply {
            if(basicLines && choice=="3D"){
                basic(false)
                spec.put("cameraDepth","3D")
            }
            spec.put("hardware",choice=="3D")
            if(choice=="3D" && depth==0)spec.put("relief",2)
        }
    }
    fun setRaised(raised:Boolean) {
        spec.put("unified21",true).put("cameraDepth","Follow app").put("lineCamera","Follow app")
        basic(false)
        spec.put("hardware",raised)
        if(raised){
            if(depth==0)spec.put("relief",2)
            for(k in listOf("cameraKeys","keyDepth","shells"))spec.put(k,true)
        }
    }
    val type get()=string("family","System")
    val tintIcons get()=string("iconTone",if(graphite)"White" else "Colour")
    val tab get()="Outline" // Older imported tab styles now use the same single ring.
    val tools get()=string("order","").split(",").filter { it.isNotBlank() }.distinct()
    val layout get()=string("columns","Adaptive")
    fun stage(name:String):Int {
        val color=when(name) {
            "Prepare" -> 0xfffaca80.toInt()
            "Shoot" -> 0xff65dcff.toInt()
            "Direct" -> 0xffc8adff.toInt()
            "Review" -> 0xff84edb0.toInt()
            "Deliver" -> 0xffffa0ba.toInt()
            "Advanced" -> 0xff9bbdff.toInt()
            else -> accent
        }
        val fallback=if(flag("spectrum",!graphite) && ColorUtils.calculateContrast(color,panel)>=4.5 && ColorUtils.calculateContrast(color,page)>=4.5) color else accent
        return spec.optInt("stage.$name",fallback) or Color.BLACK
    }
    fun mode(page:DevelopUgandaCameraPage,fallback:Int):Int=if(spec.has("lens."+page.name)) spec.optInt("lens."+page.name,fallback) or Color.BLACK else if(customDeck)accent else fallback
    fun colourFor(part:DevelopUgandaAppearance.Surface,muted:Boolean,base:Int,manual:Boolean):Int {
        if(manual && flag("keepOverrides"))return base
        return if(muted) ColorUtils.blendARGB(ink,panel,if(flag("contrast",false)) .04f else .22f) else color(part.ordinal)
    }
    fun font(bold:Boolean):Typeface {
        val family=when(type) {
            "Instrument" -> "sans-serif-condensed"
            "Monospace" -> "monospace"
            "Serif" -> "serif"
            else -> if(flag("medium",false)) "sans-serif-medium" else "sans-serif"
        }
        return Typeface.create(family,if(bold)Typeface.BOLD else Typeface.NORMAL)
    }
    fun applyType(view:TextView) {
        if(type!="System" || flag("medium",false))view.typeface=font(view.typeface?.isBold==true)
        if(spec.has("tracking"))view.letterSpacing=n("tracking",0,0,6)/100f
    }
    fun contrast()=minOf(ColorUtils.calculateContrast(ink,page),ColorUtils.calculateContrast(ink,panel),
        ColorUtils.calculateContrast(ink,primary),ColorUtils.calculateContrast(accent,panel),ColorUtils.calculateContrast(accent,page))
    fun code(value:Int)=String.format(Locale.US,"#%06X",value and 0xffffff)
    fun pick(style:Finish) {
        spec.remove("skin30")
        spec.put("finish",style.name)
        for(i in 0..5)spec.remove("tone.$i")
        for(key in listOf("radius","knob","grid"))spec.remove(key)
    }
    fun copy()=InterfaceSkin(JSONObject(spec.toString()))
    companion object {
        fun read(raw:String?)=runCatching { InterfaceSkin(JSONObject(raw ?: "{}")) }.getOrElse { InterfaceSkin() }
        fun storage(c:Context)=c.duSharedPreferences("du_interface_studio",Context.MODE_PRIVATE)
        @Volatile private var cached:InterfaceSkin?=null
        fun active(c:Context):InterfaceSkin=cached ?: synchronized(this) {
            cached ?: (storage(c).getString("current",null)?.let { read(it) }
                ?: InterfaceSkin().apply {
                    pick(Finish.GRAPHITE);basic(true)
                    spec.put("unified21",true).put("rail",false).put("glaze",false)
                        .put("tone.0",0xff09131e.toInt()).put("tone.1",0xff112332.toInt())
                        .put("tone.3",0xffa5d6fc.toInt()).put("tone.4",0xff637989.toInt())
                }).also { cached=it }
        }
        @Synchronized fun install(c:Context,look:InterfaceSkin) {
            val next=look.copy()
            val old=active(c)
            SkinDesk30.remember(c,old,next)
            storage(c).edit().putString("undo",old.spec.toString()).putString("current",next.spec.toString()).apply()
            cached=next
        }
        @Synchronized fun restoreCache() { cached=null }
        fun custom(c:Context)=storage(c).getString("current",null)
    }
}
