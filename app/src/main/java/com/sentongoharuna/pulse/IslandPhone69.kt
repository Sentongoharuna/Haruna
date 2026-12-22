package com.sentongoharuna.pulse

import android.content.Context
import android.os.SystemClock

/** Phone-only state. Screening reads are synchronous to meet Telecom's five-second deadline. */
internal object IslandPhone69 {
    private fun p(c:Context)=WorkflowSetup.prefs(c)
    private fun key(number:String)=IslandPhone67.number(number)
    fun recentIncoming(c:Context,number:String,now:Long=System.currentTimeMillis()):Boolean {
        val id=key(number);if(id.length<7)return false
        val pref="phone69.incoming.$id"
        val previous=p(c).getLong(pref,0)
        p(c).edit().putLong(pref,now).apply()
        return previous>0 && now-previous in 1..(10*60*1000L)
    }
    fun quietUntil(c:Context)=p(c).getLong("phone69.quietUntil",0)
    fun quiet(c:Context,until:Long){p(c).edit().putLong("phone69.quietUntil",until).apply()}
    fun screeningReason(c:Context,number:String)=p(c).getString("phone69.reason.${key(number)}","").orEmpty()
    fun screeningReason(c:Context,number:String,reason:String){
        if(number.isNotBlank())p(c).edit().putString("phone69.reason.${key(number)}",reason).apply()
    }
    fun lastNumber(c:Context)=p(c).getString("phone69.last.number","").orEmpty()
    fun lastOutcome(c:Context,number:String)=p(c).getString("phone69.outcome.${key(number)}","").orEmpty()
    fun ended(c:Context,number:String,outcome:String){if(number.isNotBlank())p(c).edit()
        .putString("phone69.last.number",number).putString("phone69.outcome.${key(number)}",outcome).apply()}
    fun lastFailure(c:Context)=p(c).getString("phone69.failed.number","").orEmpty() to
        p(c).getString("phone69.failed.reason","").orEmpty()
    fun failure(c:Context,number:String,reason:String){p(c).edit()
        .putString("phone69.failed.number",number).putString("phone69.failed.reason",reason).apply()}
    fun clearFailure(c:Context){p(c).edit().remove("phone69.failed.number").remove("phone69.failed.reason").apply()}
    fun ringingSeconds(call:android.telecom.Call):Long {
        val start=ringStart[call] ?:return 0L
        return ((SystemClock.elapsedRealtime()-start)/1000).coerceAtLeast(0)
    }
    private val ringStart=java.util.WeakHashMap<android.telecom.Call,Long>()
    fun ring(call:android.telecom.Call){synchronized(ringStart){ringStart.putIfAbsent(call,SystemClock.elapsedRealtime())}}
    fun clear(call:android.telecom.Call){synchronized(ringStart){ringStart.remove(call)}}
}
