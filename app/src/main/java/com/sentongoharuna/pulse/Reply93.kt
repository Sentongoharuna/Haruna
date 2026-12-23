package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.content.*
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import org.json.JSONObject

internal object Private93 {
    fun key(user:String,room:String)="protected93.$user.$room"
    fun locked(c:Context,user:String,room:String)=room.isNotEmpty() &&
        c.duSharedPreferences("mail86",0).getBoolean(key(user,room),false)
    fun hidden(c:Context,user:String,room:String)=locked(c,user,room)||
        c.duSharedPreferences("mail86",0).getBoolean("lock92."+user,false)
    fun any(c:Context,user:String)=c.duSharedPreferences("mail86",0).all.any{
        it.key.startsWith("protected93.$user.") && it.value==true
    }
}

class Reply93:BroadcastReceiver(){
    companion object {
        fun action(c:Context,user:String,row:JSONObject,code:Int):NotificationCompat.Action{
            val address=Uri.Builder().scheme("du-local").authority("reply").appendPath(user)
                .appendPath(row.str("room")).appendPath(row.str("id")).build()
            val i=Intent(c,Reply93::class.java).setAction("du.reply93").setData(address)
            val flags=PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_CANCEL_CURRENT or
                (if(Build.VERSION.SDK_INT>=31)PendingIntent.FLAG_MUTABLE else 0)
            val pi=PendingIntent.getBroadcast(c,code,i,flags)
            return NotificationCompat.Action.Builder(android.R.drawable.ic_menu_send,"Reply",pi)
                .setAuthenticationRequired(true)
                .addRemoteInput(RemoteInput.Builder("reply").setLabel("Reply on DU").build())
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY).build()
        }
    }
    override fun onReceive(c:Context,i:Intent){
        if(i.action!="du.reply93"||i.data?.authority!="reply")return
        val path=i.data?.pathSegments?:return
        if(path.size!=3)return
        val text=RemoteInput.getResultsFromIntent(i)?.getCharSequence("reply")?.toString()?.trim()?:return
        Mail86.init(c)
        val task=goAsync()
        Mail86.inline93(path[0],path[1],path[2],text){task.finish()}
    }
}
