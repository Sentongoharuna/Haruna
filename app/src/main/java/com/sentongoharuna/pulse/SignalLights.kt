package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.*
import android.view.View
import android.widget.RemoteViews
import java.util.Locale

internal object SignalLights {
    const val MINT=0xff65e2b0.toInt()
    const val GOLD=0xffffbd64.toInt()
    const val RED=0xffff636a.toInt()
    const val ICE=0xff86caff.toInt()
    const val MUTED=0xff93a7b9.toInt()
    data class Sample(val percent:Int?,val free:Long?,val heat:Int?,val charging:Boolean?,val temp:Int?) {
        val power get()=percent?.let{"$it%"} ?: "—"
        val space get()=free?.let{String.format(Locale.US,"%.1f GB",it/1e9)} ?: "—"
        val thermal get()=heat?.let{listOf("Cool","Light","Warm","Hot","Severe","Critical","Stop")[it.coerceIn(0,6)]} ?: "—"
        fun flags(record:Boolean,source:Int):List<Pair<String,Int>> {
            val out=mutableListOf<Pair<String,Int>>()
            val critical=source==0 || source==1
            if(record)out.add("Recording" to RED)
            if(critical || source==2) percent?.let{out.add("Battery $power" to when{it<=10->RED;it<=20->GOLD;else->MINT})}
            if(critical || source==3) free?.let{out.add("Free $space" to when{it<512_000_000->RED;it<2_000_000_000->GOLD;else->ICE})}
            if(critical || source==4) heat?.let{out.add("Heat $thermal" to when{it>=3->RED;it==2->GOLD;else->MINT})}
            if(source==1)out.removeAll{it.second!=RED && it.second!=GOLD}
            return out
        }
        fun light(record:Boolean,source:Int):Pair<String,Int> {
            val flags=flags(record,source)
            return flags.firstOrNull{it.second==RED} ?: flags.firstOrNull{it.second==GOLD}
                ?: flags.firstOrNull() ?: ("No reading" to MUTED)
        }
    }
    fun read(c:Context):Sample {
        val manager=c.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val percent=runCatching{manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}.getOrNull()?.takeIf{it in 0..100}
        val free=runCatching{StatFs((c.getExternalFilesDir(null) ?: c.filesDir).absolutePath).availableBytes}.getOrNull()
        val heat=if(Build.VERSION.SDK_INT>=29) runCatching{(c.getSystemService(Context.POWER_SERVICE) as PowerManager).currentThermalStatus}.getOrNull() else null
        val charging=runCatching{manager?.isCharging}.getOrNull()
        val temp=runCatching{c.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Int.MIN_VALUE)}.getOrNull()?.takeIf{it in -400..1200}
        return Sample(percent,free,heat,charging,temp)
    }
    val options=listOf("Overview","Alerts only","Battery","Free space","Heat")
    fun motion(c:Context)=!Glass93.reduced(c)&&c.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled!=true &&
        (Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled())
    fun render(c:Context,v:RemoteViews,here:Boolean,record:Boolean=ModeFaces.session()!=null,sample:Sample=read(c),id:Int=-1) {
        val p=WorkflowSetup.prefs(c)
        val k=ModeFaces.key(here)
        val source=p.getInt(k+"signal",0).coerceIn(options.indices)
        val light=sample.light(record,source)
        val policy=Rings104.read(c)
        val enabled=policy.lamp!=2 && p.getInt("widget21.count",0)!=2 && p.getBoolean(k+"lamps",true) && (source!=1 || light.second!=MUTED)
        val cfg=Alien105.motion(c,id)
        val pulse=!record && (light.second==RED || light.second==GOLD) && cfg.pattern!=4 && enabled && policy.lamp==0 && p.getBoolean(k+"blink",true) && motion(c) && !Load104.busy() &&
            !c.getSystemService(PowerManager::class.java).isPowerSaveMode
        Signal104.edge(c,v,if(enabled)light.second else MUTED)
        Alien105.animate(c,v,id,policy,light.second,pulse,light.second==RED || light.second==GOLD,lamps=false)
        val right=p.getBoolean(k+"right",true)
        fun show(id:Int,on:Boolean)=v.setViewVisibility(id,if(on)View.VISIBLE else View.GONE)
        val lamp=if(right)R.id.du_signal_right else R.id.du_signal_left
        show(R.id.du_signal_right,enabled && right)
        show(R.id.du_signal_left,enabled && !right)
        if(enabled) {
            v.setContentDescription(lamp,light.first)
            v.removeAllViews(lamp)
            val flags=sample.flags(record,source)
            val lights=if(source==0)WidgetTools21.lamps(c,sample,record) else listOf(light)
            if(source==0)v.setContentDescription(lamp,lights.joinToString(", "){it.first})
            fun phase(level:Int) {
                val bright=level>=60
                val dots=RemoteViews(c.packageName,R.layout.du_signal_phase)
                for((i,dot) in listOf(R.id.du_bulb_a,R.id.du_bulb_b,R.id.du_bulb_c).withIndex()) {
                    val item=if(source==0)null else lights.getOrNull(i)
                    dots.setViewVisibility(dot,if(item!=null)View.VISIBLE else View.GONE)
                    if(item!=null) {
                        val color=androidx.core.graphics.ColorUtils.setAlphaComponent(if(pulse)Alien105.pulseRed else item.second,level*255/100)
                        dots.setTextColor(dot,color)
                        dots.setContentDescription(dot,item.first)
                    }
                }
                if(source==0){
                    dots.setViewVisibility(R.id.widget21_lamps,View.VISIBLE)
                    dots.putImage112(R.id.widget21_lamps,WidgetTools21.draw(c,if(pulse)lights.map{it.first to Alien105.pulseRed} else lights,bright,level))
                }
                v.addView(lamp,dots)
            }
            if(pulse)cfg.frames(light.second==RED).forEach{phase(it)} else phase(cfg.brightness)
        }
    }
}
