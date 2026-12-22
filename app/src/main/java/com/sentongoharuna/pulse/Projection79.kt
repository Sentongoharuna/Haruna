package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.webrtc.ScreenCapturerAndroid
import org.webrtc.SurfaceTextureHelper

/** One foreground service per Android grant. A grant never goes into a service intent or saved state. */
class Projection79:Service(){
    companion object{
        internal var live:Share79?=null
        private const val STOP="stop79"
    }
    override fun onBind(intent:Intent?)=null
    private var running:Share79?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        val item=live
        if(intent?.action==STOP){
            if(intent.getStringExtra("key")==item?.token)item?.abort()
            if(live==null)stopSelf()
            return START_NOT_STICKY
        }
        if(item==null || intent?.getStringExtra("key")!=item.token){
            if(item==null)stopSelf()
            return START_NOT_STICKY
        }
        running=item
        runCatching{
            val channel="du.share79"
            val n=if(Build.VERSION.SDK_INT>=26){
                getSystemService(NotificationManager::class.java).createNotificationChannel(
                    NotificationChannel(channel,"Meeting screen share",NotificationManager.IMPORTANCE_LOW))
                Notification.Builder(this,channel)
            }else Notification.Builder(this)
            val action=PendingIntent.getService(this,790,Intent(this,Projection79::class.java)
                .setAction(STOP).putExtra("key",item.token),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val note=n.setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true)
                .setContentTitle("Sharing your screen with DU")
                .setContentText("Stop to end screen sharing and stay in the meeting")
                .addAction(android.R.drawable.ic_media_pause,"Stop sharing",action).build()
            if(Build.VERSION.SDK_INT>=29)startForeground(790,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            else startForeground(790,note)
            item.begin()
        }.onFailure{item.abort();stopSelf()}
        return START_NOT_STICKY
    }
    override fun onDestroy(){
        if(live===running)running?.abort()
        running=null;super.onDestroy()
    }
}

internal class Share79(private val ctx:Context,private var grant:Intent?,private val mesh:GroupMesh79,
    private val ended:()->Unit){
    val token=newDuId()
    private val main=Handler(Looper.getMainLooper())
    private var helper:SurfaceTextureHelper?=null
    private var screen:ScreenCapturerAndroid?=null
    private var closed=false
    fun start(){
        check(Projection79.live==null)
        Projection79.live=this
        val intent=Intent(ctx,Projection79::class.java).putExtra("key",token)
        if(Build.VERSION.SDK_INT>=26)ctx.startForegroundService(intent)else ctx.startService(intent)
        main.postDelayed({if(!closed && screen==null)abort()},10000)
    }
    fun begin(){
        if(closed || screen!=null)return
        val approval=requireNotNull(grant);grant=null
        val capture=ScreenCapturerAndroid(approval,object:MediaProjection.Callback(){
            override fun onStop(){main.post{abort()}}
        })
        val texture=requireNotNull(SurfaceTextureHelper.create("DU screen 79",null))
        helper=texture;screen=capture
        capture.initialize(texture,ctx,mesh.input)
        val display=ctx.resources.displayMetrics
        val scale=960.0/maxOf(display.widthPixels,display.heightPixels)
        val w=(display.widthPixels*scale).toInt()/2*2
        val h=(display.heightPixels*scale).toInt()/2*2
        mesh.screenFormat(w,h);mesh.enable(true)
        capture.startCapture(w,h,12)
    }
    fun abort(){if(!closed){close();ended()}}
    fun close(){
        if(closed)return
        closed=true;grant=null;mesh.enable(false)
        main.removeCallbacksAndMessages(null)
        runCatching{screen?.stopCapture()};runCatching{screen?.dispose()};runCatching{helper?.dispose()}
        mesh.screenFormat(640,360)
        if(Projection79.live===this){Projection79.live=null;ctx.stopService(Intent(ctx,Projection79::class.java))}
        screen=null;helper=null
    }
}
