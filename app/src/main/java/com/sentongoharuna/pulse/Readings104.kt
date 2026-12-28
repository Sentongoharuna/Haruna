package com.sentongoharuna.pulse

/** Estimates describe the Wi-Fi radio only. A strong signal can still have no Internet. */
internal object Readings104 {
    fun bars(dbm:Int?):Int?=when {
        dbm==null || dbm !in -126..-1 -> null
        dbm >= -55 -> 4
        dbm >= -67 -> 3
        dbm >= -75 -> 2
        else -> 1
    }
    fun radio(dbm:Int?)=when(bars(dbm)){
        4 -> "Excellent"
        3 -> "Good"
        2 -> "Fair"
        1 -> "Weak"
        else -> "Unavailable"
    }
    fun advise(link:Link104)=when {
        link.status=="Sign in" -> "Sign in to Wi-Fi"
        link.status=="Offline" -> "Enable Wi-Fi or data"
        link.status!="Online" -> "Check connection"
        link.saver -> "Review Data Saver"
        bars(link.dbm)==1 -> "Move closer to Wi-Fi"
        link.metered -> "Watch data usage"
        else -> "Internet verified"
    }
    fun age(at:Long,now:Long):String{
        if(at<=0 || at>now)return ""
        val mins=(now-at)/60000
        return when {
            mins==0L -> "just now"
            mins<60 -> "${mins}m ago"
            mins<1440 -> "${mins/60}h ago"
            else -> "${mins/1440}d ago"
        }
    }
}

/** Records only foreground, continuous samples. Never persist traffic or route history. */
internal class TrafficWindow104{
    private var bytesIn=0L
    private var bytesOut=0L
    var elapsed=0L
        private set
    var peakIn=0L
        private set
    var peakOut=0L
        private set
    val meanIn get()=rate(bytesIn)
    val meanOut get()=rate(bytesOut)
    val total get()=bytesIn+bytesOut
    private fun rate(bytes:Long)=if(elapsed>0)(bytes*1000.0/elapsed).toLong() else 0L
    fun accept(rx:Long,tx:Long,ms:Long):Boolean{
        val down=Link104.rate(0,rx,ms)?:return false
        val up=Link104.rate(0,tx,ms)?:return false
        bytesIn+=rx;bytesOut+=tx;elapsed+=ms
        peakIn=maxOf(peakIn,down);peakOut=maxOf(peakOut,up)
        return true
    }
}
