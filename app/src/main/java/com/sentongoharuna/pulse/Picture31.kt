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
    SAMSUNG("Samsung Style",listOf(70,42,39,88,86,59,35,19)),
    CINEMA("Cinema",listOf(35,45,10,32,90,32,40,12)),
    LANDSCAPE("Landscape",listOf(81,73,42,46,83,65,21,57)),
    NIGHT("Night",listOf(34,23,15,68,76,44,84,0)),
    INTERIOR("Interior",listOf(50,35,20,76,77,94,61,9)),
    WINDOW("Backlit subject",listOf(58,32,32,100,95,33,43,10)),
    STREET("Moving traffic",listOf(74,52,41,57,73,52,26,29)),
    SITE("Construction",listOf(76,64,26,55,82,52,26,42)),
    SKY("Bright skyline",listOf(68,48,34,49,96,44,30,51)),
    PRO("Professional",listOf(32,20,0,0,0,0,0,0)),
    CLEAR85("Clear detail",listOf(68,43,21,49,66,60,39,22)),
    SOFT85("Natural portrait",listOf(43,34,20,52,64,54,42,9))
}

internal data class Picture31(
    val on:Boolean=true,val look:Look31=Look31.NATURAL,val adapt:Boolean=true,
    val values:List<Int> = look.settings,val bypass:Int=0,val skin:Boolean=true,
    val budget:Boolean=true,val guard:Boolean=true,val follow:Boolean=false
){
    fun has(i:Int)=bypass and (1 shl i)==0
    fun set(i:Int,v:Int)=copy(values=values.toMutableList().apply{this[i]=v.coerceIn(0,100)})
    fun save(c:Context,p:Cam19){
        Detail28.prefs(c,p).edit().putString("profile31",listOf(on,look.name,adapt,bypass,skin,budget,guard,values.joinToString(","),follow).joinToString("|")).apply()
    }
    fun plan(base:Detail28,wb:Boolean=true):Detail28 {
        fun value(i:Int)=if(has(i))values[i] else 0
        return base.copy(enabled=on,fine=value(0),structure=value(1),colour=value(2),light=0,
            guard=guard,protect29=skin,balance30=0,recover29=false,
            toe31=value(3),roll31=value(4),tint31=if(wb)value(5) else 0,
            smooth31=value(6),haze31=value(7),adapt31=adapt,field40=true,follow40=adapt && follow)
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
                    s[4].toBooleanStrict(),s[5].toBooleanStrict(),s[6].toBooleanStrict(),s.getOrNull(8)=="true")
            }.getOrDefault(fallback)
        }
        fun deliver(c:Context,p:Cam19)=Detail28.prefs(c,p).getBoolean("auto31",Detail28.read(c,p).auto)
        fun snapshot(a:Activity,p:Cam19):Detail28?{
            if(!Studio41.grade44(a,p,ModeManager.explicit(a) ?: ShootMode.VIDEO))return null
            val x=read(a,p)
            if(!x.on)return null
            val sensor=a.exposureEngine()
            return Studio41.recipe(a,p,x.plan(Detail28.read(a,p).copy(auto=deliver(a,p)),sensor?.fixedWhite!=true && sensor?.mixed?.colourFixed!=true && (sensor?.mixed?.look?.warmth ?: 0)==0))
        }
        // Budget the next camera binding only. Do not mutate an active recording.
        fun rateTier(c:Context,p:Cam19,plan:MoviePlan):Int {
            if(!plan.on || plan.rate==0 || ModeManager.explicit(c)?.let{it.still || it.motion}==true)return plan.rate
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
internal data class Scene31(val mean:Float,val dark:Float,val bright:Float,val cast:Float,val green:Float,val centre:Float=mean,val px:Float=.5f,val py:Float=.5f,val subject:Float=centre,val confidence:Float=1f,val temp46:Float=0f,val tint46:Float=0f){
    val label get()=when{
        mean<.21f && dark>.52f -> "Low light"
        cast>.35f && bright<.12f -> "Warm interior"
        bright>.09f && dark>.24f -> "Backlit"
        green>.12f || mean>.53f -> "Daylight"
        else -> "Mixed light"
    }
    fun advice40()=when{
        centre<.32f && bright>.045f -> "Meter the subject in Scopes. Check the sky stripes before locking."
        bright>.15f -> "Bright sky. Try HLG10 or reduce EV before recording."
        centre<.25f -> "Dim subject. Try Backlit subject and check the exposure."
        cast>.35f -> "Warm light. Check a neutral surface before holding white balance."
        green>.15f -> "Foliage. Check edges in Landscape before adding detail."
        else -> "Check focus on the subject and hold the exposure when ready."
    }
    fun combine(o:Scene31)=Scene31((mean+o.mean)/2,(dark+o.dark)/2,max(bright,o.bright),min(cast,o.cast),(green+o.green)/2,(centre+o.centre)/2)
    fun resolve(p:Detail28):Detail28{
        if(!p.adapt31)return p
        fun Int.adjust(f:Float)=(this*f).roundToInt().coerceIn(0,100)
        val low=((.34f-mean)*5f).coerceIn(0f,1f)
        val sky=(bright*6f).coerceIn(0f,1f)
        val texture=(green*3f).coerceIn(0f,1f)
        // Stronger correction in a warm interior. The sky weight reduces this outdoors.
        val room=cast*(1f-sky)
        val subject=((.36f-centre)*3.2f).coerceIn(0f,1f)
        val shade=maxOf(dark*1.25f,minOf(.74f,subject*.75f))
        val noise=maxOf(low,dark*.65f)
        val flags=p.flags41
        val interior=if(6 in flags && label=="Warm interior")10 else 0
        val outside=if(7 in flags && label=="Daylight")10 else 0
        val adjust41=if(9 in flags && p.tint31>0) (cast*8f).roundToInt() else 0
        return p.copy(adapt31=false,indoor46=p.indoor46.estimate(this,p),tint31=(p.tint31.adjust(.15f+cast+room*.6f)+adjust41).coerceAtMost(100),
            structure=if(p.structure>0)min(100,p.structure.adjust(1f-low*.32f)+outside) else 0,
            px41=px,py41=py,relief41=if(11 in flags || 1 in flags)
                ((.46f-this.subject)*2f).coerceIn(0f,1f)*confidence*max(if(1 in flags).54f else 0f,sky) else 0f,
            toe31=p.toe31.adjust(.46f+shade+low*.21f+room*.78f+interior*.01f),roll31=p.roll31.adjust(.62f+sky*.78f),
            smooth31=p.smooth31.adjust(.62f+low+dark*.6f),fine=p.fine.adjust(1f-noise*.31f+texture*.12f),
            haze31=p.haze31.adjust(.7f+texture*.7f-low*.6f))
    }
    companion object{
        fun scan(b:Bitmap):Scene31{
            var core=0L;var area=0;var n=0;var sum=0L;var black=0;var white=0;var amber=0;var mid=0;var green=0
            var wbCount=0;var rb=0L;var gm=0L
            var quadrants=0
            val step=max(1,min(b.width,b.height)/88)
            for(y in 0 until b.height step step) for(x in 0 until b.width step step){
                val rgb=b.getPixel(x,y)
                val r=rgb shr 16 and 255;val g=rgb shr 8 and 255;val v=rgb and 255
                val l=(54*r+183*g+19*v) shr 8
                n++;sum+=l
                if(x in b.width/4..3*b.width/4 && y in b.height/4..3*b.height/4){core+=l;area++}
                // Ignore clipped lamps, black fabric and coloured items. Do not infer
                // white balance from a small area or from a single bright package.
                if(l in 62..218 && maxOf(r,g,v)-minOf(r,g,v)<=24){
                    rb+=r-v;gm+=2*g-r-v;wbCount++
                    val area46=(if(2*x>=b.width)1 else 0)+(if(2*y>=b.height)2 else 0)
                    quadrants=quadrants or (1 shl area46)
                }
                if(l<54)black++
                if(l>215)white++
                if(l in 20..210){
                    mid++
                    if(r>g*1.06 && r<g*1.95 && g>v*1.16 && r-v>22)amber++
                    if(g>r*1.09 && g>v*1.18)green++
                }
            }
            val trust=if(Integer.bitCount(quadrants)<3)0f else ((wbCount.toFloat()/n-.06f)*4f).coerceIn(0f,1f)
            val temp=(rb.toFloat()/max(1,wbCount)/510f).coerceIn(-.028f,.028f)*trust
            val tint=(gm.toFloat()/max(1,wbCount)/1020f).coerceIn(-.018f,.018f)*trust
            return Scene31(sum/(255f*n),black.toFloat()/n,white.toFloat()/n,
                ((amber.toFloat()/max(mid,n/3).coerceAtLeast(1)-.13f)*1.65f).coerceIn(0f,1f),green.toFloat()/n,core/(255f*max(1,area)),temp46=temp,tint46=tint)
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
                    val tracker=LightTrack41(p)
                    fun at(t:Long):Scene31{
                        val b=requireNotNull(r.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST,240,240))
                        return try{val s=scan(b);if(p.flags41.isEmpty())s else tracker.sample(b,s)}finally{b.recycle()}
                    }
                    require(ms>0)
                    val count=if(79 in p.flags41 && 1 !in p.flags41 && !p.follow40)3 else if(1 in p.flags41)(ms/350+2).coerceIn(5,60).toInt() else if(p.follow40)(ms/2000+2).toInt().coerceIn(5,18) else 5
                    val samples=(0 until count).map { i ->
                        val t=ms*(50+900L*i/(count-1))
                        t to at(t)
                    }
                    // Keep whites and black levels stable through a pan. Use a median for the
                    // illuminant so a brief pass over red brick cannot tint the rest of a take.
                    fun median(f:(Scene31)->Float)=samples.map{f(it.second)}.sorted()[count/2]
                    val overall=Scene31(median{it.mean},median{it.dark},samples.maxOf{it.second.bright},
                        median{it.cast},median{it.green},median{it.centre},p.px41,p.py41,median{it.subject},temp46=median{it.temp46},tint46=median{it.tint46}).resolve(p)
                    var prior41=overall.toe31
                    if(!p.follow40)overall else overall.copy(timeline40=samples.mapIndexed{i,pair->
                        val q=samples[max(0,i-1)].second.combine(samples[min(count-1,i+1)].second)
                            .combine(pair.second).copy(px=pair.second.px,py=pair.second.py,subject=pair.second.subject,confidence=pair.second.confidence).resolve(p)
                        val limit=if(13 in p.flags41)max(2,((pair.first-(samples.getOrNull(i-1)?.first ?: 0L))*12/1000000).toInt()) else 100
                        prior41=((q.toe31*2+overall.toe31)/3).coerceIn(prior41-limit,prior41+limit)
                        pair.first to overall.copy(toe31=prior41,px41=q.px41,py41=q.py41,relief41=q.relief41,
                            roll31=(q.roll31+overall.roll31)/2,smooth31=(q.smooth31+overall.smooth31)/2)
                    })
                }finally{r.release()}
            }.getOrDefault(neutral)
        }
    }
}
