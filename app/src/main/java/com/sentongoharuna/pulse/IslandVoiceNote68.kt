package com.sentongoharuna.pulse

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import java.io.File

/** Opt-in local microphone note. Android does not grant third-party apps call uplink/downlink capture. */
class IslandVoiceNote68:Service(){
    private var recorder:MediaRecorder?=null
    private var target:File?=null
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(intent?.action==STOP){stopNote();stopSelf();return START_NOT_STICKY}
        val channel="phone68_voice_note"
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
            NotificationChannel(channel,"Microphone voice notes",NotificationManager.IMPORTANCE_LOW))
        val stop=android.app.PendingIntent.getService(this,0,Intent(this,IslandVoiceNote68::class.java).setAction(STOP),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        val notification=Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("DU Phone · microphone note")
            .setContentText("Local microphone only · call audio may be unavailable")
            .addAction(Notification.Action.Builder(null,"Stop and save",stop).build()).build()
        if(Build.VERSION.SDK_INT>=29)startForeground(680,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(680,notification)
        try{
            val folder=File(filesDir,"voice-notes").apply{mkdirs()}
            target=File(folder,"note-${System.currentTimeMillis()}.m4a")
            val media=if(Build.VERSION.SDK_INT>=31)MediaRecorder(this) else MediaRecorder()
            media.setAudioSource(MediaRecorder.AudioSource.MIC)
            media.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            media.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            media.setOutputFile(target!!.absolutePath)
            media.prepare();media.start();recorder=media
            WorkflowSetup.prefs(this).edit().putString("active",target!!.absolutePath).apply()
        }catch(error:Exception){stopNote();stopSelf()}
        return START_NOT_STICKY
    }
    private fun stopNote(){
        recorder?.let{runCatching{it.stop()};it.release()};recorder=null
        val file=target;target=null
        if(file!=null && file.length()<100L)file.delete()
        WorkflowSetup.prefs(this).edit().remove("active")
            .putString("last",file?.takeIf{it.exists()}?.absolutePath).apply()
    }
    override fun onDestroy(){stopNote();super.onDestroy()}
    companion object{const val STOP="com.sentongoharuna.pulse.STOP_VOICE_NOTE"}
}
