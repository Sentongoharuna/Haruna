package com.sentongoharuna.pulse

import android.content.Context

/** Only the currently paired relay advertises reachability. No address book data goes to the relay. */
internal object DuDirectory {
    var online=false
    val available=mutableSetOf<String>()
    val push=mutableSetOf<String>()
    val busy=mutableSetOf<String>()
    val devices=mutableSetOf<String>()
    val observers=mutableSetOf<()->Unit>()
    fun clear(){
        online=false;push.clear();available.clear();busy.clear();devices.clear();notifyChanges()
    }
    fun notifyChanges()=observers.toList().forEach{it()}
    fun label(handle:String)=when {
        !online -> "Connect to check"
        handle in busy -> "Busy"
        handle in push -> "Invite via receiver"
        handle in available -> "Available"
        else -> "Offline"
    }
    fun colour(value:String,default:Int)=when(value){
        "Amber"->0xffffbb55.toInt()
        "Green"->0xff66d6a5.toInt()
        "Violet"->0xffb69cff.toInt()
        "Cyan"->0xff67d9e8.toInt()
        else->default
    }
    fun number(c:Context,handle:String):String? {
        if(handle.isBlank())return null
        val prefix="phone67.appHandle."
        return WorkflowSetup.prefs(c).all.entries.firstOrNull{it.key.startsWith(prefix) && it.value==handle}
            ?.key?.removePrefix(prefix)
    }
}
