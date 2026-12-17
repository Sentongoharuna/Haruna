package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import kotlin.math.*

/** Per-camera SDR delivery choices. Zero bypasses a stage. Originals are never rewritten. */
internal enum class Look31(val title:String,val settings:List<Int>){
    NATURAL("DU Natural",listOf(58,42,22,54,67,70,35,15)),
    VIVID("Vivid",listOf(74,58,65,48,65,54,28,28)),
    SAMSUNG("Samsung Style",listOf(73,54,45,70,82,78,43,20)),
    CINEMA("Cinema",listOf(35,45,10,32,90,32,40,12)),
    LANDSCAPE("Landscape",listOf(81,73,42,46,83,65,21,57)),
    NIGHT("Night",listOf(34,23,15,68,76,44,84,0)),
    INTERIOR("Interior",listOf(50,35,20,76,77,94,61,9)),
    PRO("Professional",listOf(32,20,0,0,0,0,0,0))
}

internal data class Picture31(
    val on:Boolean=true,val look:Look31=Look31.NATURAL,val adapt:Boolean=true,
    val values:List<Int> = look.settings,val bypass:Int=0,val skin:Boolean=true,
    val budget:Boolean=true,val guard:Boolean=true
){
    fun has(i:Int)=bypass and (1 shl i)==0
    fun set(i:Int,v:Int)=copy(values=values.toMutableList().apply{this[i]=v.coerceIn(0,100)})
    fun save(c:Context,p:Cam19){
        Detail28.prefs(c,p).edit().putString("profile31",listOf(on,look.name,adapt,bypass,skin,budget,guard,values.joinToString(",")).joinToString("|")).apply()
    }
    fun plan(base:Detail28,wb:Boolean=true):Detail28 {
        fun value(i:Int)=if(has(i))values[i] else 0
        return base.copy(enabled=on,fine=value(0),structure=value(1),colour=value(2),light=0,
            guard=guard,protect29=skin,balance30=0,recover29=false,
            toe31=value(3),roll31=value(4),tint31=if(wb)value(5) else 0,
            smooth31=value(6),haze31=value(7),adapt31=adapt)
    }
    companion object {
        val controls=listOf("Detail","Contrast","Colour","Shadows","Highlights","Amber cut","Denoise","Dehaze")
        fun read(c:Context,p:Cam19):Picture31{
            val prefs=Detail28.prefs(c,p)
            val raw=prefs.getString("profile31",null)
            // Keep a customised Vivid Detail recipe in charge until the user chooses a look.
            val fallback=Picture31(on=!prefs.contains("recipe") && !prefs.contains("colour29"))
            if(raw==null)return fallback
            return runCatching{
                val s=raw.split('|')
                val d=s[7].split(',').map{it.toInt().coerceIn(0,100)}
                require(d.size==8)
                Picture31(s[0].toBooleanStrict(),Look31.valueOf(s[1]),s[2].toBooleanStrict(),d,s[3].toInt(),
                    s[4].toBooleanStrict(),s[5].toBooleanStrict(),s[6].toBooleanStrict())
            }.getOrDefault(fallback)
        }
        fun deliver(c:Context,p:Cam19)=Detail28.prefs(c,p).getBoolean("auto31",Detail28.read(c,p).auto)
        fun snapshot(a:Activity,p:Cam19):Detail28?{
            if((ModeManager.explicit(a) ?: ShootMode.VIDEO)!=ShootMode.VIDEO)return null
            val x=read(a,p)
            if(!x.on)return null
            val sensor=a.exposureEngine()
            return x.plan(Detail28.read(a,p).copy(auto=deliver(a,p)),sensor?.fixedWhite!=true && sensor?.mixed?.colourFixed!=true && (sensor?.mixed?.look?.warmth ?: 0)==0)
        }
        // Budget the next camera binding only. Do not mutate an active recording.
        fun rateTier(c:Context,p:Cam19,plan:MoviePlan):Int {
            if(!plan.on || plan.rate==0 || ModeManager.explicit(c)?.let{it!=ShootMode.VIDEO}==true)return plan.rate
            val recipe=read(c,p)
            if(!recipe.on || !recipe.budget)return plan.rate
            val space=runCatching{(c.getExternalFilesDir(null) ?: c.filesDir).usableSpace}.getOrDefault(0L)
            val heat=if(Build.VERSION.SDK_INT>=29)c.getSystemService(PowerManager::class.java)?.currentThermalStatus ?:0 else 0
            return when{
                heat>=3 || space in 1L..2_000_000_000L->0
                heat>=2 || space in 1L..5_000_000_000L->min(1,plan.rate)
                else->plan.rate
            }
        }
    }
}

/** Signals are proportions of sampled pixels. Avoid guessing the illuminant from one colourful object. */
internal data class Scene31(val mean:Float,val dark:Float,val bright:Float,val cast:Float,val green:Float){
    val label get()=when{
        mean<.21f && dark>.52f -> "Low light"
        cast>.35f && bright<.12f -> "Warm interior"
        bright>.09f && dark>.24f -> "Backlit"
        green>.12f || mean>.53f -> "Daylight"
        else -> "Mixed light"
    }
    fun combine(o:Scene31)=Scene31((mean+o.mean)/2,(dark+o.dark)/2,max(bright,o.bright),min(cast,o.cast),(green+o.green)/2)
    fun resolve(p:Detail28):Detail28{
        if(!p.adapt31)return p
        fun Int.adjust(f:Float)=(this*f).roundToInt().coerceIn(0,100)
        val low=((.34f-mean)*5f).coerceIn(0f,1f)
        val sky=(bright*6f).coerceIn(0f,1f)
        val texture=(green*3f).coerceIn(0f,1f)
        // Stronger correction in a warm interior. The sky weight reduces this outdoors.
        val room=cast*(1f-sky)
        return p.copy(adapt31=false,tint31=p.tint31.adjust(.15f+cast+room*.6f),
            toe31=p.toe31.adjust(.42f+dark*1.45f+low*.24f+room*1.22f),roll31=p.roll31.adjust(.62f+sky*.78f),
            smooth31=p.smooth31.adjust(.62f+low+dark*.6f),fine=p.fine.adjust(1f-low*.42f+texture*.12f),
            structure=p.structure.adjust(1f-low*.32f),haze31=p.haze31.adjust(.7f+texture*.7f-low*.6f))
    }
    companion object{
        fun scan(b:Bitmap):Scene31{
            var n=0;var sum=0L;var black=0;var white=0;var amber=0;var mid=0;var green=0
            val step=max(1,min(b.width,b.height)/88)
            for(y in 0 until b.height step step) for(x in 0 until b.width step step){
                val rgb=b.getPixel(x,y)
                val r=rgb shr 16 and 255;val g=rgb shr 8 and 255;val v=rgb and 255
                val l=(54*r+183*g+19*v) shr 8
                n++;sum+=l
                if(l<54)black++
                if(l>215)white++
                if(l in 20..210){
                    mid++
                    if(r>g*1.06 && r<g*1.95 && g>v*1.16 && r-v>22)amber++
                    if(g>r*1.09 && g>v*1.18)green++
                }
            }
            return Scene31(sum/(255f*n),black.toFloat()/n,white.toFloat()/n,
                ((amber.toFloat()/max(mid,n/3).coerceAtLeast(1)-.13f)*1.65f).coerceIn(0f,1f),green.toFloat()/n)
        }
        fun resolveFile(c:Context,u:Uri,p:Detail28):Detail28{
            if(!p.active || !p.adapt31)return p
            val neutral=p.copy(adapt31=false,tint31=0)
            if(Build.VERSION.SDK_INT<27)return neutral
            return runCatching{
                val r=MediaMetadataRetriever()
                try{
                    r.setDataSource(c,u)
                    val ms=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?:return neutral
                    fun at(t:Long):Scene31{
                        val b=requireNotNull(r.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST,240,240))
                        return try{scan(b)}finally{b.recycle()}
                    }
                    at(ms*140).combine(at(ms*660)).resolve(p)
                }finally{r.release()}
            }.getOrDefault(neutral)
        }
    }
}
