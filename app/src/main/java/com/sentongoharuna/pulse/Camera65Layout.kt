package com.sentongoharuna.pulse

import android.content.Context

/** Choices are independent for the cover screen and the unfolded viewfinder. */
internal object Camera65Layout {
    val hands=listOf("Left","Right","Both")
    val levels=listOf("Beginner","Middle","Pro")
    val haptics=listOf("Off","Light","Standard","Strong")
    private fun prefs(c:Context)=WorkflowSetup.prefs(c)
    fun shape(c:Context)=if(c.resources.configuration.screenWidthDp>=600)"unfolded" else "folded"
    private fun key(c:Context,name:String)="cam65.${shape(c)}.$name"
    fun hand(c:Context)=prefs(c).getString(key(c,"hand"),"Both")?.takeIf{it in hands} ?:"Both"
    fun level(c:Context)=prefs(c).getString(key(c,"level"),"Middle")?.takeIf{it in levels} ?:"Middle"
    fun haptic(c:Context)=prefs(c).getString("cam65.haptic","Light")?.takeIf{it in haptics} ?:"Light"
    fun top(c:Context,id:String):Boolean=prefs(c).getBoolean(key(c,"top.$id"),
        when(level(c)){"Beginner"->id in setOf("AF","Mode");"Middle"->id in setOf("AF","Mode","Q");else->true})
    fun save(c:Context,name:String,value:String)=prefs(c).edit().putString(key(c,name),value).apply()
    fun top(c:Context,id:String,show:Boolean)=prefs(c).edit().putBoolean(key(c,"top.$id"),show).apply()
    fun haptic(c:Context,value:String)=prefs(c).edit().putString("cam65.haptic",value).apply()
    fun reset(c:Context){
        val prefix="cam65.${shape(c)}."
        prefs(c).edit().apply{prefs(c).all.keys.filter{it.startsWith(prefix)}.forEach{remove(it)}}.apply()
    }
}
