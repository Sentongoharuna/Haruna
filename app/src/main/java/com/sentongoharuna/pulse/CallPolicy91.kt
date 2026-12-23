package com.sentongoharuna.pulse

internal object CallPolicy91 {
    fun current(key:String, active:String?, peer:String, until:Long, now:Long, alerts:Boolean):Boolean =
        alerts && key.isNotBlank() && peer.isNotBlank() && key==active && until>now
    fun hide(locked:Boolean, consent:Boolean)=locked && !consent
    fun grade(rtt:Double,loss:Double?,jitter:Double?):String=when{
        loss==null || loss<0 || rtt<0 || !loss.isFinite() || !rtt.isFinite()->"Measuring"
        loss>=.08 || rtt>.45 || (jitter?:0.0)>.08->"Poor"
        loss>=.02 || rtt>.22 || (jitter?:0.0)>.035->"Fair"
        else->"Good"
    }
}
