package com.sentongoharuna.pulse

import android.content.Context
import android.telecom.Connection

/** User-owned phone data. No automatic contact merges or unreviewed call blocking. */
internal object IslandPhone67 {
    private fun p(c:Context)=WorkflowSetup.prefs(c)
    fun number(raw:String)=raw.filter(Char::isDigit).let{digits->
        when{
            digits.length==12 && digits.startsWith("256")->digits
            digits.length==10 && digits.startsWith("0")->"256"+digits.drop(1)
            else->digits
        }
    }
    private fun key(kind:String,raw:String)="phone67.$kind.${number(raw)}"
    fun get(c:Context,kind:String,raw:String)=p(c).getString(key(kind,raw),"").orEmpty()
    fun put(c:Context,kind:String,raw:String,value:String){p(c).edit().putString(key(kind,raw),value).apply()}
    fun flag(c:Context,kind:String,raw:String)=p(c).getBoolean(key(kind,raw),false)
    fun flag(c:Context,kind:String,raw:String,on:Boolean){p(c).edit().putBoolean(key(kind,raw),on).apply()}
    fun screening(c:Context,name:String)=p(c).getBoolean("phone67.screen.$name",false)
    fun screening(c:Context,name:String,on:Boolean){p(c).edit().putBoolean("phone67.screen.$name",on).apply()}
    fun verification(status:Int)=when(status){
        Connection.VERIFICATION_STATUS_PASSED->"Network verified number"
        Connection.VERIFICATION_STATUS_FAILED->"Network verification failed · review caller"
        else->"Number not verified by network"
    }
    val groups=listOf("Family","Tenants","Construction","Suppliers","Business","Other")
    val history=listOf("All","Missed","Rejected","Blocked","Voicemail","Incoming","Outgoing")
}
