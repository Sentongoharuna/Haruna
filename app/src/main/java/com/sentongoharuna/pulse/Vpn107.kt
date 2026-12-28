package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.*
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.core.app.NotificationCompat
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.KeyStore
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** A private, device-bound copy. No persisted document grant, profile content or keys in preferences. */
internal object Profile107 {
    private const val alias="du.wireguard.107"
    private const val limit=128*1024
    private fun file(c:Context)=AtomicFile(File(c.noBackupFilesDir,"du-tunnel.bin"))
    fun exists(c:Context)=file(c).baseFile.isFile
    fun read(input:InputStream):ByteArray{
        val bytes=ByteArrayOutputStream()
        val buf=ByteArray(4096)
        while(true){
            val n=input.read(buf)
            if(n<0)break
            require(bytes.size()+n<=limit)
            bytes.write(buf,0,n)
        }
        buf.fill(0)
        return bytes.toByteArray()
    }
    fun parse(raw:ByteArray):Config{
        require(raw.size in 1..limit)
        val config=Config.parse(raw.inputStream())
        require(config.getInterface().addresses.isNotEmpty())
        require(config.peers.isNotEmpty() && config.peers.all{it.endpoint.isPresent && it.allowedIps.isNotEmpty()})
        return config
    }
    fun scope(config:Config):String{
        val iface=config.getInterface()
        val nets=config.peers.flatMap{it.allowedIps}
        val full4=nets.any{it.mask==0 && it.address.address.size==4}
        val full6=nets.any{it.mask==0 && it.address.address.size==16}
        val mode=when{
            full4 && full6->"IPv4 + IPv6 default routes"
            full4->"IPv4 default route"
            full6->"IPv6 default route"
            else->"Selected routes only"
        }
        val apps=if(iface.includedApplications.isEmpty() && iface.excludedApplications.isEmpty())"" else " · App filters"
        return mode+apps
    }
    private fun store()=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    private fun key(create:Boolean):SecretKey{
        (store().getKey(alias,null) as? SecretKey)?.let{return it}
        check(create)
        val spec=KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_DECRYPT or KeyProperties.PURPOSE_ENCRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{init(spec)}.generateKey()
    }
    @Synchronized fun save(c:Context,raw:ByteArray){
        parse(raw)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key(true))
        check(cipher.iv.size==12)
        val encrypted=cipher.doFinal(raw)
        val out=file(c)
        val stream=out.startWrite()
        try{stream.write(cipher.iv);stream.write(encrypted);out.finishWrite(stream)}
        catch(e:Exception){out.failWrite(stream);throw e}
    }
    @Synchronized fun load(c:Context):Config{
        val bytes=file(c).readFully()
        require(bytes.size in 29..limit+28)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,bytes,0,12))
        val plain=cipher.doFinal(bytes,12,bytes.size-12)
        return try{parse(plain)}finally{plain.fill(0)}
    }
    @Synchronized fun delete(c:Context){file(c).delete();store().deleteEntry(alias)}
}

internal data class VpnReading107(val active:Boolean=false,val title:String="Off",val detail:String="",val verified:Boolean=false)

internal object Vpn107 {
    const val START="du.vpn107.connect"
    const val STOP="du.vpn107.disconnect"
    const val MANAGE="du.vpn107.manage"
    @Volatile var reading=VpnReading107()
        private set
    fun set(c:Context,next:VpnReading107){
        if(reading==next)return
        reading=next
        redraw(c)
    }
    fun redraw(c:Context){
        val app=c.applicationContext
        Deck104.executor.execute{Tiles106.refresh(app,true)}
    }
    fun intent(c:Context,action:String)=Intent(c,Vpn107Activity::class.java).setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    fun status(handshake:Long,now:Long):String=when{
        handshake<=0L->"Awaiting peer"
        now-handshake !in 0L..180000L->"Check peer"
        else->"Connected"
    }
}

/** The WireGuard Android library owns the system TUN. This service keeps an explicit stop action
 * available and checks authenticated peer handshakes without reading destinations or payloads. */
class Tunnel107Service:Service(),Tunnel {
    private val worker=Executors.newSingleThreadScheduledExecutor()
    private val main=Handler(Looper.getMainLooper())
    private val backend by lazy{GoBackend(applicationContext)}
    private val channel="du.vpn107"
    private val notification=10779
    @Volatile private var stopping=false
    private var started=false
    private var scope=""
    private var lastTitle=""
    override fun getName()="DU-VPN"
    override fun onBind(i:Intent?)=null
    override fun onStateChange(state:Tunnel.State){
        if(state==Tunnel.State.DOWN && !stopping)main.post{end("Disconnected","VPN permission or connection ended")}
    }
    private fun notice(label:String):Notification{
        val open=PendingIntent.getActivity(this,107,Vpn107.intent(this,Vpn107.MANAGE),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,108,Intent(this,javaClass).setAction(Vpn107.STOP),PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this,channel).setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("DU VPN  ·  $label").setContentText("WireGuard  ·  Tap for connection details")
            .setOnlyAlertOnce(true).setOngoing(true).setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(open).addAction(0,"Disconnect",stop).build()
    }
    override fun onStartCommand(intent:Intent?,flags:Int,id:Int):Int{
        if(intent?.action!=Vpn107.START){
            end("Off","Disconnected by operator")
            return START_NOT_STICKY
        }
        if(started || stopping)return START_NOT_STICKY
        started=true
        try{
            if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel,"DU VPN",NotificationManager.IMPORTANCE_LOW))
            startForeground(notification,notice("Connecting"))
            Vpn107.set(this,VpnReading107(true,"Connecting","Tap to cancel"))
            worker.execute{
                var failed="Import your profile again"
                try{
                    val config=Profile107.load(this)
                    scope=Profile107.scope(config)
                    if(stopping)return@execute
                    failed="Check Android VPN approval"
                    check(VpnService.prepare(this)==null)
                    failed="Check the network and provider settings"
                    check(backend.setState(this,Tunnel.State.UP,config)==Tunnel.State.UP)
                    if(!stopping)worker.scheduleWithFixedDelay({checkPeer()},0,10,TimeUnit.SECONDS)
                }catch(_:Exception){val reason=failed;main.post{end("Failed",reason)}}
                catch(_:LinkageError){main.post{end("Failed","WireGuard unavailable on this device")}}
            }
        }catch(_:Exception){end("Failed","Android could not start the VPN service")}
        return START_NOT_STICKY
    }
    private fun checkPeer(){
        if(stopping)return
        try{
            if(backend.getState(this)!=Tunnel.State.UP){main.post{end("Disconnected","Tunnel closed")};return}
            val stats=backend.getStatistics(this)
            val recent=stats.peers().maxOfOrNull{stats.peer(it)?.latestHandshakeEpochMillis()?:0L}?:0L
            val label=Vpn107.status(recent,System.currentTimeMillis())
            val bytes="↓ "+Link104.volume(stats.totalRx())+"   ↑ "+Link104.volume(stats.totalTx())
            val detail=if(recent==0L)"No handshake yet · try sending traffic" else "$scope  ·  $bytes"
            main.post{
                if(!stopping){
                    Vpn107.set(this,VpnReading107(true,label,detail,label=="Connected"))
                    if(label!=lastTitle){
                        lastTitle=label
                        runCatching{getSystemService(NotificationManager::class.java).notify(notification,notice(label))}
                    }
                }
            }
        }catch(_:Exception){main.post{if(!stopping)Vpn107.set(this,VpnReading107(true,"Check peer","Statistics unavailable"))}}
    }
    private fun end(label:String,detail:String){
        if(stopping)return
        stopping=true
        Vpn107.set(this,VpnReading107(true,"Stopping","Closing tunnel"))
        worker.execute{
            runCatching{if(started)backend.setState(this,Tunnel.State.DOWN,null)}
            runCatching{stopService(Intent(this,GoBackend.VpnService::class.java))}
            main.post{
                Vpn107.set(this,VpnReading107(false,label,detail))
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        worker.shutdown()
    }
    override fun onDestroy(){end("Off","Service stopped");super.onDestroy()}
}
