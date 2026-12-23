package com.sentongoharuna.pulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.TelecomManager

/** Call presentation choices are independent of the camera Island preferences. */
internal object IslandPhone78 {
    val sizes=listOf("COMPACT","STANDARD","EXPANDED")
    val positions=listOf("LEFT","CENTRE","RIGHT")
    val answerGestures=listOf("TAP","HOLD","SWIPE")
    val delays=listOf(0,3,8,15)
    private fun prefs(c:Context)=WorkflowSetup.prefs(c)
    fun shape(c:Context)=if(c.resources.configuration.screenWidthDp>=600)"unfolded" else "folded"
    private fun key(c:Context,name:String)="phone78.${shape(c)}.$name"
    fun value(c:Context,name:String,default:String)=prefs(c).getString(key(c,name),default) ?:default
    fun save(c:Context,name:String,value:String){prefs(c).edit().putString(key(c,name),value).apply()}
    fun boolean(c:Context,name:String,default:Boolean=true)=prefs(c).getBoolean("phone78.$name",default)
    fun set(c:Context,name:String,on:Boolean){prefs(c).edit().putBoolean("phone78.$name",on).apply()}
    fun reset(c:Context){val prefix="phone78.${shape(c)}."
        prefs(c).edit().apply{prefs(c).all.keys.filter{it.startsWith(prefix)}.forEach{remove(it)}}.apply()}
    fun resetPhone(c:Context){prefs(c).edit().apply{
        prefs(c).all.keys.filter{it.startsWith("phone78.")}.forEach{remove(it)}
    }.apply()}
    fun stateHaptic(c:Context,state:Int){
        if(!boolean(c,"stateHaptics",false) ||
            prefs(c).getString("phone78.haptic","Light")=="Off")return
        val effect=when(state){
            Call.STATE_RINGING->android.os.VibrationEffect.createWaveform(longArrayOf(0,50,90,50),-1)
            Call.STATE_ACTIVE->android.os.VibrationEffect.createOneShot(110,android.os.VibrationEffect.DEFAULT_AMPLITUDE)
            else->return
        }
        runCatching{(c.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(effect)}
    }
    fun feedback(view:android.view.View){
        if(Glass93.on(view.context)){
            if(prefs(view.context).getString("phone78.haptic","Light")!="Off")Glass93.feedback(view)
            return
        }
        when(prefs(view.context).getString("phone78.haptic","Light")){
        "Off"->Unit
        "Strong"->view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        "Standard"->view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        else->view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
    }}
    data class Identity(val name:String,val number:String,val photo:Uri?,val saved:Boolean)
    private val identities=linkedMapOf<String,Identity>()
    fun identity(c:Context,call:Call):Identity{
        val number=call.details.handle?.schemeSpecificPart.orEmpty()
        if(number.isBlank() || c.checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED)
            return Identity(number.ifBlank{"Unknown caller"},number,null,false)
        synchronized(identities){identities[number]?.let{return it}}
        val result=runCatching{
            val uri=Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,Uri.encode(number))
            c.contentResolver.query(uri,arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_URI),null,null,null)?.use{cursor->
                if(cursor.moveToFirst())Identity(cursor.getString(0) ?: number,number,
                    cursor.getString(1)?.let(Uri::parse),true)
                else Identity(number,number,null,false)
            } ?: Identity(number,number,null,false)
        }.getOrDefault(Identity(number,number,null,false))
        synchronized(identities){if(identities.size>=40)identities.remove(identities.keys.first());identities[number]=result}
        return result
    }
    fun sim(c:Context,call:Call):String{
        val account=call.details.accountHandle ?:return "SIM"
        return runCatching{(c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager)
            .getPhoneAccount(account)?.label?.toString()?.takeIf{it.isNotBlank()} ?: account.id}
            .getOrDefault("SIM")
    }
    fun state(call:Call)=when(call.state){Call.STATE_RINGING->"Ringing";Call.STATE_ACTIVE->"Active";
        Call.STATE_HOLDING->"On hold";Call.STATE_DIALING->"Dialling";
        Call.STATE_CONNECTING->"Connecting";else->"Call"}
    fun duration(call:Call):String{
        if(call.state!=Call.STATE_ACTIVE)return state(call)
        val since=call.details.connectTimeMillis
        val elapsed=if(since>0)(System.currentTimeMillis()-since).coerceAtLeast(0)/1000 else 0L
        return String.format(java.util.Locale.US,"%02d:%02d",elapsed/60,elapsed%60)
    }
}
