package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import kotlin.math.abs

/** Standard video only. These are defaults for a new session. Manual controls stay independent. */
internal data class Colour29(
    val enabled:Boolean=true, val settle:Boolean=true, val refresh:Boolean=true,
    val match:Boolean=true, val pan:Boolean=true, val focus:Boolean=true,
    val shadows:Boolean=true, val rescue:Boolean=true, val skin:Boolean=true,
    val strength:Int=90
) {
    val detect get()=enabled && rescue && strength>0
    fun save(c:Context,page:DevelopUgandaCameraPage) {
        val flags=listOf(enabled,settle,refresh,match,pan,focus,shadows,rescue,skin)
        Detail28.prefs(c,page).edit().putString("colour29",flags.joinToString(""){if(it)"1" else "0"}+":"+strength).apply()
    }
    companion object {
        val off=Colour29(enabled=false)
        fun read(c:Context,p:DevelopUgandaCameraPage):Colour29 {
            if(!Detail28.supports(p))return off
            val v=Detail28.prefs(c,p).getString("colour29",null) ?:return Colour29()
            val s=v.substringBefore(':')
            if(s.length!=9 || s.any{it!='0' && it!='1'})return Colour29()
            fun bit(n:Int)=s[n]=='1'
            return Colour29(bit(0),bit(1),bit(2),bit(3),bit(4),bit(5),bit(6),bit(7),bit(8),
                v.substringAfter(':').toIntOrNull()?.coerceIn(0,100) ?:90)
        }
        fun video(c:Context,p:DevelopUgandaCameraPage):Colour29{
            if((ModeManager.explicit(c) ?: ShootMode.VIDEO)!=ShootMode.VIDEO)return off
            if(Detail28.supports(p))return if(Detail28.regular(c,p)!=null)read(c,p) else off
            val look=Picture31.read(c,p)
            return if(look.on)Colour29(rescue=false,shadows=look.has(6) && look.values[6]>0) else off
        }
    }
    // Keep phone metering for static takes and dim rooms. Do not replace post-RAW gain
    // or HDR metering by multiplying ISO. A gyro pan is sampled once before recording.
    fun usePhone(iso:Int,ns:Long,gyro:Long?,hdr:Boolean,boost:Int?):Boolean =
        enabled && match && (!pan || gyro==null || gyro>=10_000_000L || hdr ||
            (boost!=null && boost!=100) || iso !in 1..320 || ns<1 || iso.toDouble()*ns>2_400_000_000.0)
}

/** Establish a fresh run of converged results on the same physical lens. */
internal class Settle29 {
    private var first=-1L
    private var last=-1L
    private var lens:String?=null
    private var count=0
    private var energy=0.0
    private var red=0f
    private var blue=0f
    fun reset(){first=-1;last=-1;count=0;energy=0.0;red=0f;blue=0f}
    fun observe(at:Long,id:String?,ok:Boolean,iso:Int?,ns:Long?,r:Float?,b:Float?):Boolean {
        if(!ok || at-last !in 0L..350L || lens!=id) reset()
        if(!ok)return false
        val light=(iso ?: 0).toDouble()*(ns ?: 0L)
        val changed=energy>0 && light>0 && abs(light/energy-1)>.12 ||
            red>0f && r!=null && abs(r/red-1f)>.04f || blue>0f && b!=null && abs(b/blue-1f)>.04f
        if(changed)reset()
        if(first<0)first=at
        last=at;lens=id;energy=light;red=r ?: 0f;blue=b ?: 0f
        count++
        return count>=5 && at-first>=260L
    }
}

/** Conservative whole-frame test for a severe amber cast in a dark interior.
 * There must be both cool highlights and a warm bias across several brightness bands.
 * Skin, sunsets, isolated light sources and ordinary warm shots should stay untouched.
 */
internal object Room29 {
    data class Reading(val median:Int,val yellow:Int,val pale:Int,val confidence:Float) {
        fun text()="Median light   $median / 255     ·     Amber   $yellow%\n"+
            if(confidence>0f)"Strong warm cast · check a neutral surface" else "No strong amber correction suggested"
    }
    fun inspect(b:Bitmap):Reading {
        val hist=IntArray(256)
        var n=0;var yellow=0;var pale=0;var mid=0;var low=0;var high=0
        val step=(minOf(b.width,b.height)/96).coerceAtLeast(1)
        for(y in 0 until b.height step step) for(x in 0 until b.width step step) {
            val c=b.getPixel(x,y)
            val r=c shr 16 and 255;val g=c shr 8 and 255;val blue=c and 255
            val light=(77*r+150*g+29*blue) shr 8
            n++;hist[light]++
            if(light>=190 && blue>g*.74 && g>r*.80)pale++
            if(light !in 18..164)continue
            mid++
            if(r>g*1.11 && r<g*1.83 && blue<g*.59 && g-blue>8){
                yellow++
                if(light<65)low++
                if(light>=85)high++
            }
        }
        var median=0;var sum=0
        for(i in hist.indices){sum+=hist[i];if(sum*2>=n){median=i;break}}
        val percent=100*yellow/maxOf(mid,1)
        val hit=median in 14..104 && mid*3>n && low*10>n && high*40>n && pale*2200>=n
        return Reading(median,percent,pale,if(hit)((percent-52)/24f).coerceIn(0f,1f) else 0f)
    }

    /** Two small decodes off the UI thread, one fixed decision for the entire export. */
    fun amount(c:Context,u:Uri,plan:Detail28):Float {
        if(!plan.enabled || !plan.recover29 || Build.VERSION.SDK_INT<27)return 0f
        return runCatching {
            val r=MediaMetadataRetriever()
            try {
                r.setDataSource(c,u)
                val t=if(Build.VERSION.SDK_INT>=30)r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER)?.toIntOrNull() else null
                if(t==6 || t==7)return 0f
                val ms=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?:return 0f
                val values=listOf(0L,ms*550L).map{at->
                    val b=r.getScaledFrameAtTime(at,MediaMetadataRetriever.OPTION_CLOSEST,240,240) ?:return 0f
                    try{inspect(b).confidence}finally{b.recycle()}
                }
                minOf(values.first(),values.last())*plan.roomStrength29*.01f
            }finally{r.release()}
        }.getOrDefault(0f)
    }
}
