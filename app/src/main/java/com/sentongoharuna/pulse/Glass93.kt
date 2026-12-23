package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.widget.CompoundButton
import android.widget.SeekBar
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.os.*
import android.view.*
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/** Appearance is independent of the original console profile. A saved Classic deck always survives. */
internal object Glass93 {
    fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.glass93",0)
    @Volatile private var saved:Map<String,Int>?=null
    fun config(c:Context)=saved?:synchronized(this){saved?:GlassProfile93.clean(prefs(c).all).also{saved=it}}
    fun get(c:Context,k:String)=config(c).getValue(k)
    fun on(c:Context)=get(c,"base")==0
    fun reduced(c:Context)=on(c)&&(get(c,"pace")==2||get(c,"power")==2)
    @Synchronized fun save(c:Context,v:Map<String,Int>){
        val next=GlassProfile93.decode(v)
        val edit=prefs(c).edit()
        next.forEach{(k,value)->edit.putInt(k,value)}
        edit.apply()
        saved=next
        InterfaceSkin.restoreCache()
        DeskWidget86.refresh(c,true)
    }
    fun budget(c:Context,p:Map<String,Int> = config(c)):Int{
        val power=c.getSystemService(PowerManager::class.java)
        return GlassProfile93.budget(p.getValue("power"),power?.isPowerSaveMode==true,
            Build.VERSION.SDK_INT>=29 && (power?.currentThermalStatus?:0)>=3,ModeFaces.session()!=null)
    }
    data class Ink(val page:Int,val panel:Int,val text:Int,val accent:Int,val edge:Int)
    private fun rgb(s:String)=Color.parseColor("#"+s)
    private fun set(a:String,b:String,c:String,d:String,e:String)=Ink(rgb(a),rgb(b),rgb(c),rgb(d),rgb(e))
    private val palettes=listOf(
        set("070B10","101C28","F3F7FC","7DDCFF","526B80"),
        set("131921","233041","F8FAFF","CDE5FF","849BAC"),
        set("031525","0B2842","F2FCFF","60E8E0","397DA2"),
        set("111214","232427","FAFAFB","D1E5F8","646D7A"),
        set("F2F6FA","FFFFFF","101B2C","005A75","637689"),
        set("111623","1F2535","FCFBFF","C8B9FF","747991"))
    fun ink(c:Context,p:Map<String,Int> = config(c),dark:Boolean=true):Ink{
        val i=p.getValue("palette")
        var swatch=palettes[i]
        // Text and camera overlays from older screens always use light glyphs.
        if(dark && i==4)swatch=palettes[1].copy(accent=Color.WHITE)
        if(i==5 && Build.VERSION.SDK_INT>=31){
            val a=c.getColor(android.R.color.system_accent1_200)
            swatch=swatch.copy(accent=a,panel=mix(swatch.page,a,.11f),edge=mix(swatch.page,a,.53f))
        }
        if(p.getValue("contrast")==1)return if(!dark&&i==4)swatch.copy(edge=Color.BLACK)
            else Ink(Color.BLACK,Color.BLACK,Color.WHITE,0xffaaeeff.toInt(),Color.WHITE)
        return swatch
    }
    fun mix(a:Int,b:Int,f:Float)=ColorUtils.blendARGB(a,b,f)
    fun canvas(c:Context)=ink(c).let{s->GradientDrawable(GradientDrawable.Orientation.TL_BR,
        intArrayOf(mix(s.panel,s.accent,.09f),s.page,s.page,mix(s.page,s.panel,.65f)))}
    fun tint(c:Context,g:GradientDrawable,r:Int,accent:Int?=null,strong:Boolean=false,
             p:Map<String,Int> = config(c),swatch:Ink=ink(c,p),light:Boolean=false,opacity:Int=255){
        val a=accent?:swatch.accent
        val opaque=p.getValue("contrast")==1||p.getValue("power")==2||light
        val highlight=if(opaque)0f else listOf(.085f,.16f,0f)[p.getValue("light")]
        val alpha=if(opaque)255 else minOf(opacity,listOf(238,208,255)[p.getValue("opacity")])
        val center=if(strong)mix(swatch.panel,a,if(light).1f else .19f)else swatch.panel
        fun tone(colour:Int)=ColorUtils.setAlphaComponent(colour,alpha)
        g.orientation=GradientDrawable.Orientation.TL_BR
        g.colors=intArrayOf(tone(mix(center,Color.WHITE,highlight)),tone(center),
            tone(mix(center,swatch.page,.48f)),tone(mix(center,a,highlight*.82f)))
        val radius=when(p.getValue("round")){1->36;2->9;else->r}
        g.cornerRadius=c.dp76(radius).toFloat()
        val stroke=when{strong->a;p.getValue("edge")==2->swatch.text
            p.getValue("edge")==1->mix(swatch.edge,a,.65f);else->swatch.edge}
        g.setStroke(((if(strong)1.5f else .85f)*c.resources.displayMetrics.density).roundToInt().coerceAtLeast(1),stroke)
    }
    fun panel(c:Context,r:Int=22,accent:Int?=null,strong:Boolean=false)=GradientDrawable().also{tint(c,it,r,accent,strong)}
    fun action(c:Context,active:Boolean=false,primary:Boolean=false,accent:Int?=null):Drawable{
        val a=accent?:ink(c).accent
        val states=StateListDrawable().apply{
            addState(intArrayOf(-android.R.attr.state_enabled),panel(c).also{it.alpha=135})
            for(id in intArrayOf(android.R.attr.state_pressed,android.R.attr.state_selected,android.R.attr.state_checked,
                android.R.attr.state_activated,android.R.attr.state_focused))addState(intArrayOf(id),panel(c,24,a,true))
            addState(intArrayOf(),panel(c,24,a,active||primary))
        }
        return RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(a,42)),states,null)
    }
    fun feedback(v:View){
        val mode=get(v.context,"touch")
        if(mode==2 || !v.isEnabled)return
        val kind=when{
            mode==1->HapticFeedbackConstants.LONG_PRESS
            Build.VERSION.SDK_INT>=30 && v is CompoundButton->if(v.isChecked)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT
            Build.VERSION.SDK_INT>=34 && v is SeekBar->HapticFeedbackConstants.SEGMENT_TICK
            else->HapticFeedbackConstants.VIRTUAL_KEY
        }
        v.performHapticFeedback(kind)
    }
    fun blur(c:Context,w:Window?,p:Map<String,Int> = config(c)){
        if(Build.VERSION.SDK_INT>=31 && w!=null){
            val blur=p.getValue("base")==0&&p.getValue("blur")==0&&p.getValue("opacity")!=2&&
                p.getValue("contrast")==0&&budget(c,p)!=2&&c.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
            if(blur){w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);w.attributes=w.attributes.apply{
                blurBehindRadius=c.dp76(if(p.getValue("power")==1)18 else 9)
            }}else w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        }
    }
}
