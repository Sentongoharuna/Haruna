package com.sentongoharuna.pulse

internal class Rate90 {
    private var level=1
    private var good=0
    fun sample(bps:Double,rtt:Double,loss:Double):Int {
        val target=when {
            loss>=.08 || rtt>=.45 || bps in 0.0..480000.0 -> 0
            loss>=.035 || rtt>=.24 || bps in 0.0..1450000.0 -> 1
            bps<0 || rtt<0 || loss<0 -> minOf(level,3)
            bps>=8000000 && rtt<.15 && loss<.01 -> 4
            bps>=3200000 && rtt<.19 && loss<.025 -> 3
            else -> 2
        }
        if(target<=level){level=target;good=0}
        else if(++good>=3){level++;good=0}
        return level
    }
}

// Only report dimensions for a stream which advanced in the current interval.
internal class Stream90(private val outgoing:Boolean) {
    private var previous:Sample?=null
    private data class Sample(val time:Long,val bytes:Long,val frames:Long,val stream:String)
    fun read(m:Map<String,*>?,time:Long):String {
        fun value(key:String)=(m?.get(key) as? Number)?.toLong() ?: -1L
        val now=Sample(time,value(if(outgoing)"bytesSent" else "bytesReceived"),
            value(if(outgoing)"framesEncoded" else "framesDecoded"),m?.get("ssrc").toString())
        val old=previous
        previous=now
        if(old==null||old.stream!=now.stream||old.bytes<0||old.frames<0||
            now.frames<=old.frames||now.bytes<=old.bytes||time<=old.time)return "—"
        val w=value("frameWidth");val h=value("frameHeight")
        if(w<=0||h<=0)return "—"
        val ms=time-old.time
        val fps=((now.frames-old.frames)*1000+ms/2)/ms
        val kbps=(now.bytes-old.bytes)*8/ms
        val badge=if(minOf(w,h)>=1080 && maxOf(w,h)>=1920 && fps>=1)" FHD" else ""
        return "${w}×$h  $fps fps  $kbps kb/s$badge"
    }
}
