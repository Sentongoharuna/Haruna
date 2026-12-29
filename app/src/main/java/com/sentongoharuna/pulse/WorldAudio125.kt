package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.*
import android.os.*

/** User-initiated audio only. Never acquire a microphone or compete with an active camera. */
class WorldAudio125 : Service(),AudioManager.OnAudioFocusChangeListener {
    companion object {
        @Volatile var owner= -1
        @Volatile var playing=""
        @Volatile var status=""
        internal fun toggle(c:Context,id:Int,row:Entry125){
            if(owner==id && playing==row.key){c.stopService(Intent(c,WorldAudio125::class.java));return}
            if(Monitor125.busy())return
            val i=Intent(c,WorldAudio125::class.java).putExtra("widget",id).putExtra("key",row.key)
            runCatching{androidx.core.content.ContextCompat.startForegroundService(c,i)}
                .onFailure{Monitor125.prefs(c,id).edit().putString("error","Audio unavailable on this device").apply()}
        }
    }
    private val handler=Handler(Looper.getMainLooper())
    private var player:MediaPlayer?=null
    private val audio by lazy{getSystemService(AudioManager::class.java)}
    private val watch=object:Runnable{
        override fun run(){
            if(Monitor125.busy() || !Monitor125.installed(this@WorldAudio125,owner))stopSelf()
            else handler.postDelayed(this,250)
        }
    }
    override fun onBind(intent:Intent?)=null
    override fun onAudioFocusChange(change:Int){if(change<0)stopSelf()}
    private fun fail(){
        Monitor125.prefs(this,owner).edit().putString("error","Stream unavailable · check source or network").apply()
        stopSelf()
    }
    override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int{
        if(i?.action=="stop"){stopSelf();return START_NOT_STICKY}
        val id=i?.getIntExtra("widget",-1)?:-1
        val row=if(id>0)Monitor125(this,id).selected else null
        if(row==null || row.key!=i?.getStringExtra("key") || !row.media || Monitor125.busy() ||
            !Monitor125.installed(this,id) || WorldFeeds103.safe(row.n.url).isBlank()){
            stopSelf();return START_NOT_STICKY
        }
        val previous=owner
        player?.release()
        handler.removeCallbacksAndMessages(null)
        owner=id;playing=row.key;status="Connecting"
        Monitor125.prefs(this,id).edit().remove("error").apply()
        Monitor125.redraw(this,previous)
        runCatching{
            val channel="du.monitor125"
            val notification=if(Build.VERSION.SDK_INT>=26){
                getSystemService(NotificationManager::class.java).createNotificationChannel(
                    NotificationChannel(channel,"World Monitor audio",NotificationManager.IMPORTANCE_LOW))
                Notification.Builder(this,channel)
            }else Notification.Builder(this)
            val stop=PendingIntent.getService(this,125,Intent(this,WorldAudio125::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
            startForeground(12501,notification.setContentTitle("DU World Monitor").setContentText(row.n.title)
                .setSmallIcon(android.R.drawable.ic_media_play).setOngoing(true)
                .addAction(android.R.drawable.ic_media_pause,"Stop",stop).build())
            check(audio.requestAudioFocus(this,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
            val mp=MediaPlayer()
            player=mp
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            mp.setOnErrorListener{m,_,_->if(player===m)fail();true}
            mp.setOnCompletionListener{if(player===it)stopSelf()}
            mp.setOnPreparedListener{
                if(player===it && !Monitor125.busy()){
                    runCatching{it.start();status="Playing";Monitor125.redraw(this,id)}.onFailure{fail()}
                }else stopSelf()
            }
            mp.setDataSource(row.n.url)
            mp.prepareAsync()
            handler.post(watch)
            handler.postDelayed({if(player===mp && status=="Connecting")fail()},20000)
        }.onFailure{fail()}
        Monitor125.redraw(this,id)
        return START_NOT_STICKY
    }
    override fun onDestroy(){
        val id=owner
        handler.removeCallbacksAndMessages(null)
        player?.release();player=null
        audio.abandonAudioFocus(this)
        owner= -1;playing="";status=""
        Monitor125.redraw(this,id)
        super.onDestroy()
    }
}
