package com.sentongoharuna.pulse

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Worker
import androidx.work.WorkerParameters

/** User-scheduled missed-call follow-up; the number stays on this device. */
class IslandCallReminder67(context:Context,params:WorkerParameters):Worker(context,params){
    override fun doWork():Result {
        val number=inputData.getString("number") ?:return Result.failure()
        if(IslandPhone67.get(applicationContext,"followup",number)!="Reminder")return Result.success()
        val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel="du_phone_followup"
        if(android.os.Build.VERSION.SDK_INT>=26)
            manager.createNotificationChannel(NotificationChannel(channel,"Call follow-ups",NotificationManager.IMPORTANCE_DEFAULT))
        val privateMode=IslandPhone78.boolean(applicationContext,"privacy",true)
        val open=PendingIntent.getActivity(applicationContext,number.hashCode(),
            Intent(applicationContext,IslandDialerActivity::class.java).putExtra("number",number)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder=if(android.os.Build.VERSION.SDK_INT>=26)Notification.Builder(applicationContext,channel)
            else Notification.Builder(applicationContext)
        val note=builder
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle("Return a missed call")
            .setContentText(if(privateMode)"Open your dialler to follow up" else number)
            .setVisibility(if(privateMode)Notification.VISIBILITY_PRIVATE else Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open).setAutoCancel(true).build()
        manager.notify(number.hashCode(),note)
        return Result.success()
    }
}
