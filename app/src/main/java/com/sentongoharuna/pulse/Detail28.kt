package com.sentongoharuna.pulse

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

/** An immutable recipe belongs to a take, even when the operator switches cameras during export. */
data class Detail28(
    val enabled:Boolean=true, val nativeTone:Boolean=true, val auto:Boolean=true,
    val fine:Int=72,val structure:Int=58,val colour:Int=45,val light:Int=38,
    val guard:Boolean=true,val cadence:Boolean=true,val monitor:Boolean=true,
    val recover29:Boolean=false,val roomStrength29:Int=90,val protect29:Boolean=false,val balance30:Int=55,
    val toe31:Int=0,val roll31:Int=0,val tint31:Int=0,val smooth31:Int=0,val haze31:Int=0,val adapt31:Boolean=false,
    val gain44:Int=0,val wind44:Int=0,val ride43:List<FloatArray> = emptyList(),
    val focus42:Float=-1f,val zoom42:Float=1f,val front42:Float=1f,val far42:Float=1f,
    val flags41:Set<Int> = emptySet(),val px41:Float=.5f,val py41:Float=.5f,val skin41:Float=.5f,val relief41:Float=0f,
    val indoor46:Indoor46=Indoor46(),
    val field40:Boolean=false,val follow40:Boolean=false,val timeline40:List<Pair<Long,Detail28>> = emptyList()
) {
    val active get()=enabled && (fine+structure+colour+light+balance30+toe31+roll31+tint31+smooth31+haze31)>0
    internal fun finish29(c:Colour29,allowAuto:Boolean=true)=copy(
        recover29=c.detect && allowAuto,roomStrength29=c.strength,protect29=c.enabled && c.skin)
    internal fun save(c:Context,p:DevelopUgandaCameraPage) {
        fun bit(b:Boolean)=if(b)1 else 0
        prefs(c,p).edit().putString("recipe",listOf(bit(enabled),bit(nativeTone),bit(auto),fine,
            structure,colour,light,bit(guard),bit(cadence),bit(monitor),balance30).joinToString(",")).apply()
    }
    companion object {
        internal val recipes=linkedMapOf("Natural" to Detail28(fine=50,structure=36,colour=26,light=20),
            "Vivid" to Detail28(), "Interior" to Detail28(fine=48,structure=48,colour=38,light=76),
            "Distance" to Detail28(fine=85,structure=82,colour=52,light=27))
        internal fun supports(p:DevelopUgandaCameraPage)=p==DevelopUgandaCameraPage.MAIN || p==DevelopUgandaCameraPage.INTERVIEW
        internal fun prefs(c:Context,p:DevelopUgandaCameraPage)=c.duSharedPreferences("detail28."+p.name,Context.MODE_PRIVATE)
        internal fun read(c:Context,p:DevelopUgandaCameraPage):Detail28{
            if(!supports(p))return Detail28(enabled=false)
            val x=prefs(c,p).getString("recipe",null)?.split(",")?.mapNotNull {it.toIntOrNull()} ?: return Detail28()
            if(x.size !in 10..11)return Detail28()
            return Detail28(x[0]==1,x[1]==1,x[2]==1,x[3].coerceIn(0,100),x[4].coerceIn(0,100),
                x[5].coerceIn(0,100),x[6].coerceIn(0,100),x[7]==1,x[8]==1,x[9]==1,balance30=x.getOrNull(10)?.coerceIn(0,100) ?:55)
        }
        internal fun hdr(format:MediaFormat):Boolean {
            val transfer=runCatching{format.getInteger(MediaFormat.KEY_COLOR_TRANSFER)}.getOrNull()
            return transfer==MediaFormat.COLOR_TRANSFER_ST2084 || transfer==MediaFormat.COLOR_TRANSFER_HLG ||
                format.getString(MediaFormat.KEY_MIME)=="video/dolby-vision"
        }
        internal fun regular(c:Context,p:DevelopUgandaCameraPage):Detail28?=
            read(c,p).takeIf {it.enabled && (ModeManager.explicit(c) ?: ShootMode.VIDEO)==ShootMode.VIDEO}
    }
}

internal object TakeCheck28 {
    private val io=Executors.newSingleThreadExecutor()
    data class Summary(val count:Int,val span:Long,val longest:Long,val audioEnd:Long?,val hdr:Boolean,val gaps:Int,val audioStart:Long?=null,val audioGap:Long=0L) {
        val early get()=audioEnd!=null && span-audioEnd>100000L
        val alert get()=when {
            early -> "Audio ends early. Check the take."
            gaps>0 -> "Long frame intervals. Review motion."
            else -> null
        }
        fun display():String{
            fun secs(n:Long)=String.format(Locale.US,"%.2f s",n/1e6)
            val fps=if(span>0) String.format(Locale.US,"%.1f fps",(count-1)*1e6/span) else "—"
            val sound=when{
                audioEnd==null -> "No audio track"
                early -> "Audio ends "+secs(span-audioEnd)+" early"
                audioEnd-span>100000L -> "Audio extends "+secs(audioEnd-span)+" past the final frame"
                audioGap>150000L -> "Check the audio gap of "+secs(audioGap)
                else -> "Audio reaches the end"
            }
            return (if(hdr)"HDR" else "SDR")+"    ·    $count frames    ·    $fps\nLongest interval    "+(longest/1000)+" ms    ·    $gaps long\n"+sound
        }
    }
    // Timestamp inspection only. Never decode or retain the interview here.
    fun inspect(c:Context,uri:Uri):Summary {
        val ex=MediaExtractor()
        try{
            ex.setDataSource(c,uri,null)
            var video=-1;var audio=-1;var hdr=false
            for(i in 0 until ex.trackCount){
                val f=ex.getTrackFormat(i)
                val mime=f.getString(MediaFormat.KEY_MIME).orEmpty()
                if(video<0 && mime.startsWith("video/")){video=i;hdr=Detail28.hdr(f);ex.selectTrack(i)}
                if(audio<0 && mime.startsWith("audio/")){audio=i;ex.selectTrack(i)}
            }
            check(video>=0){"Missing video"}
            var firstSound=-1L;var longestSound=0L
            var points=LongArray(2048);var n=0;var end=-1L
            while(ex.sampleTrackIndex>=0){
                val t=ex.sampleTime
                if(ex.sampleTrackIndex==audio){
                    if(firstSound<0L)firstSound=t
                    if(end>=0L)longestSound=max(longestSound,t-end)
                    end=max(end,t)
                }
                if(ex.sampleTrackIndex==video){
                    if(n==points.size)points=points.copyOf(n*2)
                    points[n++]=t
                }
                if(!ex.advance())break
            }
            check(n>0){"Empty recording"}
            points.sort(0,n)
            val span=points[n-1]-points[0]
            val gaps=LongArray(max(0,n-1)){i->points[i+1]-points[i]}.also{it.sort()}
            val typical=gaps.getOrNull(gaps.size/2) ?: 0L
            return Summary(n,span,gaps.lastOrNull() ?: 0L,if(end<0)null else end-points[0],hdr,
                gaps.count{it>max(50000L,typical*17/10)},if(firstSound<0)null else firstSound-points[0],longestSound)
        }finally{ex.release()}
    }
    fun saved(a:DevelopUgandaCameraActivity,p:DevelopUgandaCameraPage,u:Uri){
        if(!Detail28.supports(p) || u==Uri.EMPTY)return
        val c=a.applicationContext
        val prefs=Detail28.prefs(c,p)
        val uri=u.toString()
        prefs.edit().putString("source",uri).remove("copy").remove("report").remove("notice").apply()
        val plan=Detail28.read(a,p)
        if(!plan.enabled || !plan.monitor)return
        io.execute{
            val info=runCatching{inspect(c,u)}.getOrNull()
            a.runOnUiThread{
                if(prefs.getString("source",null)==uri){
                    prefs.edit().putString("report",info?.display() ?: "Timing unavailable")
                        .putString("notice",info?.alert).apply()
                    if(!a.isFinishing && !a.isDestroyed && !a.studioRecording())info?.alert?.let{
                        android.widget.Toast.makeText(a,it,android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
