package com.sentongoharuna.callserver

import android.app.*
import android.content.Context
import android.content.Intent
import android.widget.*
import android.view.*
import com.sentongoharuna.du.Device75
import com.sentongoharuna.pulse.*
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import org.webrtc.PeerConnectionFactory
import java.io.File
import java.net.URI
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

private fun Any.field75(name:String):Any?=javaClass.getDeclaredField(name).apply{isAccessible=true}.get(this)
private fun View.label75(text:String):TextView?{
    if(this is TextView && this.text.toString()==text)return this
    if(this is ViewGroup)for(i in 0 until childCount)getChildAt(i).label75(text)?.let{return it}
    return null
}

/** Android endpoint, TLS server and second WebRTC client on a single virtual device. */
internal fun checkPrivate75(test:Instrumentation,app:Context){
    fun mark(msg:String){android.util.Log.i("Private75",msg)}
    fun main(fn:()->Unit){
        var thrown:Throwable?=null
        test.runOnMainSync{try{fn()}catch(t:Throwable){thrown=t}}
        thrown?.let{throw it}
    }
    fun await(label:String,timeout:Int=180,checkState:()->Boolean){
        for(i in 0 until timeout){
            var good=false
            main{good=checkState()}
            if(good){mark(label);return}
            Thread.sleep(100)
        }
        error(label+" timed out · "+IslandAppCallState.stage+" · "+IslandAppCallState.diagnostic)
    }
    fun shell(command:String){
        android.os.ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(command)).use{it.readBytes()}
    }
    val host=CallServerService.Relay("127.0.0.1",8765)
    host.start()
    await("TLS listener"){CallServerService.running}
    val config=Device75.parse(host.invite("caller","phone",true),"phone")
    val phone=host.invite("recipient","phone",false)
    val id=newDuId()
    val packets=LinkedBlockingQueue<JSONObject>()
    val application=test.startActivitySync(Intent(app,IslandLanCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandLanCallActivity
    val screen=application.window.decorView
    val policy=application.field75("session75") as DuSession75
    val status=application.field75("status") as TextView
    fun tap(text:String){checkNotNull(screen.label75(text)){text}.performClick()}
    fun login(code:String){
        main{(application.field75("key") as EditText).setText(code);tap("Connect to server")}
    }
    lateinit var other:DuRtcLeg
    val remote=object:WebSocketClient(URI("wss://127.0.0.1:8765/v2/call")){
        override fun onOpen(handshake:ServerHandshake?){}
        override fun onClose(code:Int,reason:String?,remote:Boolean){}
        override fun onError(ex:Exception?){android.util.Log.e("Private75","Test socket error",ex)}
        override fun onMessage(text:String?){
            val msg=JSONObject(text ?:return)
            when(msg.optString("type")){
                "challenge"->send(Device75.hello(config,msg.getString("nonce"),false).toString())
                "rtc"->if(msg.optString("id")==id)application.runOnUiThread{other.accept(msg)}
            }
        }
    }
    var factory:PeerConnectionFactory?=null
    try{
        main{application.javaClass.getDeclaredField("wifiOnly").apply{isAccessible=true}.setBoolean(application,false)}
        val bad=phone.split('|').toMutableList().apply{set(3,"0".repeat(64))}.joinToString("|")
        login(bad)
        await("Incorrect certificate rejected"){application.field75("socket")==null && !DuDirectory.online}
        login(phone)
        await("Phone authenticated"){DuDirectory.online}
        remote.setSocketFactory(Device75.pinned(config[3]));remote.connect()
        await("Second account authenticated"){"caller" in DuDirectory.available}
        val models=File(app.noBackupFilesDir,"du-speech-en15")
        if(models.isDirectory)await("Vosk model loaded",450){policy.speech.ready}
        main{
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(app).createInitializationOptions())
            val f=PeerConnectionFactory.builder().createPeerConnectionFactory()
            factory=f
            other=DuRtcLeg(id,"recipient",f,null,{event->
                event.put("type","rtc").put("mode","call").put("id",id).put("to","recipient")
                if(event.optString("kind")=="offer"){
                    val expires=System.currentTimeMillis()+90000L
                    event.put("purpose","Visit").put("expires",expires).put("signature",
                        Device75.sign(Device75.purpose(id,"caller","recipient",expires,"Visit")))
                }
                remote.send(event.toString())
            },{_,event->packets.offer(event)},{},{mark("Peer connection ended")})
            other.listenOnly()
        }
        shell("input keyevent KEYCODE_SLEEP")
        Thread.sleep(6000)
        val locked=(app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
        mark("Keyguard before invitation · "+locked)
        main{other.offer()}
        await("Ringing and verified purpose"){IslandAppCallState.stage==IslandAppCallState.Stage.RINGING &&
            IslandAppCallState.purposeStatus.startsWith("Verified context")}
        val nm=app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        await("Incoming notification or registration result"){
            nm.activeNotifications.any{it.id==308} || IslandAppCallState.diagnostic.isNotEmpty()
        }
        val notification=nm.activeNotifications.firstOrNull{it.id==308}?.notification
        mark("Call notification posted · "+(notification!=null))
        if(locked && notification!=null){
            check(notification.visibility==Notification.VISIBILITY_PRIVATE)
            check(notification.publicVersion!=null)
            check(!notification.publicVersion.extras.toString().contains("Visit"))
            mark("Private call notification has a redacted public version")
        }
        shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard")
        await("Telecom registration completed"){
            IslandAppTelecomService.current?.registered75()==true || IslandAppCallState.diagnostic.isNotEmpty()
        }
        main{
            if(IslandAppTelecomService.current?.registered75()==true){mark("Telecom registered");tap("Answer")}
            else{mark("Telecom unavailable · "+IslandAppCallState.diagnostic);check(application.answerNow())}
        }
        await("Android answered and WebRTC connected",320){application.active() && application.liveChannel() && other.open}
        fun send(type:String,ref:String,body:String=""){
            main{check(other.post(JSONObject().put("type",type).put("call",id).put("id",ref).put("body",body)))}
        }
        fun expect(type:String,ref:String){
            val msg=packets.poll(8,TimeUnit.SECONDS)
            check(msg?.optString("type")==type && msg.optString("id")==ref){type+" absent"}
        }
        if(models.isDirectory){
            val first=newDuId()
            send("du75_ask",first)
            await("Consent prompt without processing"){policy.requested && policy.field75("session")==""}
            main{(policy.field75("prompt") as AlertDialog).getButton(AlertDialog.BUTTON_NEGATIVE).performClick()}
            expect("du75_stop",first)
            val next=newDuId()
            send("du75_ask",next)
            await("New consent required"){policy.requested}
            main{(policy.field75("prompt") as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick()}
            expect("du75_yes",next);send("du75_begin",next)
            await("Caption session active"){policy.field75("session")==next}
            send("du75_words",next,"[visit?]")
            await("Uncertain spoken words displayed"){screen.findViewWithTag<EditText>("du74_composer")!=null &&
                ((application.field75("live") as DuLiveText).field75("messages") as TextView).text.contains("[visit?]")}
            send("du75_stop",next)
            await("Remote withdrawal stops captions"){!policy.requested && policy.field75("session")=="" &&
                !((application.field75("live") as DuLiveText).field75("messages") as TextView).text.contains("[visit?]")}
        }else mark("SKIP speech model unavailable")
        val ref=newDuId()
        send("du75_propose",ref,"4")
        await("Summary awaiting approval"){(policy.field75("noteDialog") as? AlertDialog)?.isShowing==true && policy.field75("received")==""}
        main{(policy.field75("noteDialog") as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick()}
        expect("du75_approve",ref)
        send("du75_share",ref,"test")
        await("Summary received after approval"){policy.field75("received")=="test"}
        send("du75_withdraw",ref)
        await("Summary removed"){policy.field75("received")==""}
        main{tap("End")}
        await("Local call cleared"){!application.active() && application.remote().isEmpty()}
        mark("PASS · call lifecycle complete")
        // Non-human generated speech only, decoded offline through the app's sample callback.
        // No call track or microphone is opened for this test.
        if(models.isDirectory){
            val lines=LinkedBlockingQueue<String>()
            val speech=DuSpeech75(application,{_,line->lines.offer(line)},{lines.offer("ERROR")})
            try{
                main{speech.restore()}
                await("Offline decoder prepared",450){speech.ready}
                main{speech.start(newDuId());speech.transmit(true)}
                val pcm=File(app.noBackupFilesDir,"du.pcm").readBytes()
                check(pcm.size>96000)
                for(i in 0..pcm.size-960 step 960){
                    speech.samples(org.webrtc.audio.JavaAudioDeviceModule.AudioSamples(
                        android.media.AudioFormat.ENCODING_PCM_16BIT,1,48000,pcm.copyOfRange(i,i+960)))
                    Thread.sleep(13)
                }
                val result=lines.poll(5,TimeUnit.SECONDS)
                check(!result.isNullOrBlank() && result!="ERROR"){"Speech sample produced no recognisable words"}
                mark("Synthetic 48 kHz utterance decoded · "+result+" "+lines.joinToString(" "))
            }finally{main{speech.close()}}
        }
    }finally{
        mark("Final activity state · "+status.text)
        shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard")
        main{if(factory!=null)runCatching{other.close()};application.finish()}
        remote.close();factory?.dispose();host.stop(1500)
    }
}
