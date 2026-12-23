package com.sentongoharuna.pulse

import android.content.*
import com.google.firebase.*
import com.google.firebase.messaging.*
import org.json.JSONObject
import org.webrtc.*
import java.nio.ByteBuffer

internal object Relay85 {
    var turns=listOf<PeerConnection.IceServer>()
    var sms=false
    var push=false
    var relayCount=0
    var wakeReady=false
    private var expires=0L
    private var usableUntil90=0L
    private var owner90=""
    private var nextAttempt90=0L
    private var busy=false
    private var proof:PeerConnection.IceServer?=null
    // Hints only. ICE still checks every configured candidate and nominates the live path.
    private val route89=mutableMapOf<String,Pair<Double,Long>>()
    fun observed89(url:String,rtt:Double,loss:Double){
        if(rtt<0||turns.none{url in it.urls})return
        val value=rtt+loss.coerceAtLeast(0.0)*2
        route89[url]=((route89[url]?.first?:value)*.7+value*.3) to android.os.SystemClock.elapsedRealtime()
    }
    fun servers():List<PeerConnection.IceServer>{
        proof?.let{return listOf(it)}
        if(android.os.SystemClock.elapsedRealtime()>=usableUntil90 || owner90!=Cloud84.me)turns=emptyList()
        val now=android.os.SystemClock.elapsedRealtime()
        route89.keys.removeAll{now-(route89[it]?.second?:0L)>300000}
        return turns.sortedBy{it.urls.firstOrNull()?.let{u->route89[u]?.first}?:.22}+PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
    }
    @Synchronized fun initialise90(c:Context,config:JSONObject){
        val options=FirebaseOptions.Builder().setApplicationId(config.getString("app"))
            .setApiKey(config.getString("key")).setGcmSenderId(config.getString("sender"))
            .setProjectId(config.getString("project")).build()
        val current=runCatching{FirebaseApp.getInstance()}.getOrNull()
            ?:FirebaseApp.initializeApp(c.applicationContext,options)
        check(current.options.applicationId==options.applicationId && current.options.projectId==options.projectId)
    }
    fun token(c:Context,t:String){
        if(!Cloud84.alerts(c)||Cloud84.privateHost(c)||Cloud84.me.isBlank())return
        val owner=Cloud84.me
        Cloud84.api("push",JSONObject().put("token",t),{
            push=Cloud84.me==owner && Cloud84.alerts(c) && !Cloud84.privateHost(c)
        },{push=false;Pulse87.event(c,"Push registration declined")})
    }
    fun refresh(c:Context,force:Boolean=false){
        val elapsed=android.os.SystemClock.elapsedRealtime()
        val account=Cloud84.me
        if(account.isBlank()||Cloud84.privateHost(c)||busy)return
        if(!force && owner90==account && (elapsed<nextAttempt90 || elapsed+60000<expires))return
        owner90.takeIf{it!=account}?.let{turns=emptyList();push=false;route89.clear()}
        owner90=account
        nextAttempt90=elapsed+15000
        val app=c.applicationContext
        busy=true
        Cloud84.api("services",JSONObject(),{v->
            busy=false
            if(account!=Cloud84.me||Cloud84.privateHost(app))return@api
            val list=v.optJSONArray("turn")
            turns=runCatching{(0 until (list?.length()?:0)).flatMap{index->
                val item=list!!.getJSONObject(index)
                val urls=item.getJSONArray("urls")
                (0 until urls.length()).map{urls.getString(it)}.filter{it.startsWith("turn:")||it.startsWith("turns:")}.map{
                    PeerConnection.IceServer.builder(it).setUsername(item.getString("username")).setPassword(item.getString("credential")).createIceServer()
                }
            }}.getOrDefault(emptyList())
            expires=elapsed+240000
            // The worker issues hour-long TURN credentials. Keep a bounded
            // fallback during signalling failures, never past the lease.
            usableUntil90=elapsed+3000000
            sms=v.optBoolean("sms")
            val config=v.optJSONObject("push")
            relayCount=v.optInt("relays87")
            wakeReady=config!=null
            if(!wakeReady)push=false
            if(Cloud84.alerts(app)&&config!=null)runCatching{
                initialise90(app,config)
                FirebaseMessaging.getInstance().token.addOnSuccessListener{token(app,it)}
                    .addOnFailureListener{push=false;Pulse87.event(app,"Firebase registration failed")}
            }.onFailure{push=false;Pulse87.event(app,"Firebase initialisation failed")}
            else push=false
        },{busy=false;push=false;wakeReady=false})
    }
}
class Boot85:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        if(i.action!=Intent.ACTION_BOOT_COMPLETED||!Cloud84.alerts(c)||Cloud84.privateHost(c))return
        Cloud84.init(c)
        if(Cloud84.me.isNotEmpty())Cloud84.listen(true)
    }
}
class Push85:FirebaseMessagingService(){
    override fun onNewToken(token:String){Cloud84.init(this);Relay85.token(this,token)}
    override fun onMessageReceived(message:RemoteMessage){
        if(!Cloud84.alerts(this)||Cloud84.privateHost(this))return
        Cloud84.init(this)
        if(message.data["op"] !in setOf("ring87","checkDU85"))return
        val call=message.data["call"]
        if(message.data["op"]=="ring87" && call!=null && runCatching{java.util.UUID.fromString(call).toString()==call}.getOrDefault(false)){
            val locked=getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked==true
            Pulse87.event(this,if(locked)"Call push received · locked" else "Call push received · unlocked")
            CloudReceiver84.progress90(call,"wake91")
        }else Pulse87.event(this,"Wake signal")
        Pulse87.wake(applicationContext)
        android.os.Handler(mainLooper).post{if(Cloud84.alerts(this)&&!Cloud84.privateHost(this)){Cloud84.listen(true);Cloud84.speed()}}
    }
}

// Render a separate frame. Never change the camera's source or a retained mask buffer.
internal class Shadows85 {
    private var history=ByteArray(0)
    private var last=0L
    private var shape=""
    fun reset(){history=ByteArray(0);last=0L}
    private val lift=ByteArray(256){i->(i+((210-i).coerceIn(0,190)*.12f).toInt()).toByte()}
    fun light(frame:VideoFrame):VideoFrame?{
        val input=frame.buffer.toI420()?:return null
        try{
            val w=input.width;val h=input.height
            val geometry="$w,$h,"+frame.rotation
            val reuse=shape==geometry && history.size==w*h && frame.timestampNs-last in 1..120000000L
            if(history.size!=w*h)history=ByteArray(w*h)
            shape=geometry;last=frame.timestampNs
            val out=JavaI420Buffer.allocate(w,h)
            fun plane(src:ByteBuffer,stride:Int,dest:ByteBuffer,dst:Int,width:Int,height:Int,luma:Boolean){
                val from=src.duplicate();val to=dest.duplicate();val arr=ByteArray(width)
                for(row in 0 until height){
                    from.position(row*stride);from.get(arr)
                    if(luma)for(x in arr.indices){
                        val n=row*width+x
                        val y=arr[x].toInt() and 255
                        val value=if(reuse)Media92.blend(y,history[n].toInt() and 255)else y
                        history[n]=value.toByte()
                        arr[x]=lift[value]
                    }
                    to.position(row*dst);to.put(arr)
                }
            }
            plane(input.dataY,input.strideY,out.dataY,out.strideY,w,h,true)
            plane(input.dataU,input.strideU,out.dataU,out.strideU,(w+1)/2,(h+1)/2,false)
            plane(input.dataV,input.strideV,out.dataV,out.strideV,(w+1)/2,(h+1)/2,false)
            return VideoFrame(out,frame.rotation,frame.timestampNs)
        }finally{input.release()}
    }
}
