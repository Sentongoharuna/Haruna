package com.sentongoharuna.pulse

import android.Manifest
import android.content.pm.PackageManager
import android.media.*
import android.os.*
import android.view.*
import android.widget.*
import org.webrtc.CapturerObserver
import org.webrtc.VideoFrame
import kotlin.math.abs

/** No PeerConnection, sender, file or audio track is created for this test. */
internal class Preflight80(private val a:IslandLanCallActivity,private val report:(String)->Unit){
    val video=ImageView(a).apply{
        scaleType=ImageView.ScaleType.CENTER_CROP;background=a.shape76(night76,line76,16)
        clipToOutline=true;contentDescription="Private preview"
    }
    val picture=a.type76("Camera off",14,hint76,true)
    val sound=a.type76("Microphone off",14,hint76,true)
    val network=a.type76("Checking DU server…",14,sky76,true)
    val peak=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
        max=100;progressTintList=android.content.res.ColorStateList.valueOf(mint76)
    }
    val cameraButton=a.btn76("Test camera"){toggleCamera()}
    val micButton=a.btn76("Test mic"){toggleMic()}
    var frames=0
    var latency=-1L
    var samples=0
    private var camera:VideoCamera78?=null
    private val main=Handler(Looper.getMainLooper())
    private val preview=Preview78{if(camera!=null){video.setImageBitmap(it);frames++}}
    private val sink=object:VideoSender79{
        override val input=object:CapturerObserver{
            override fun onCapturerStarted(success:Boolean){}
            override fun onCapturerStopped(){}
            override fun onFrameCaptured(frame:VideoFrame){}
        }
        override fun enable(on:Boolean){}
    }
    private fun permitted(permission:String):Boolean{
        if(!a.visible79() || Call76.locked(a) || Call76.warn(a) || IslandInCallService.active()!=null || !a.canJoin79()){
            report("Unlock the phone and finish other calls or recordings");return false
        }
        if(a.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED)return true
        a.requestPermissions(arrayOf(permission),804)
        report("Allow access, then tap to test");return false
    }
    private fun stopCamera(){
        val current=camera;camera=null;current?.close();video.setImageDrawable(null)
        picture.text="Camera off";cameraButton.text="Test camera"
    }
    fun toggleCamera(){
        if(camera!=null){stopCamera();return}
        if(!permitted(Manifest.permission.CAMERA))return
        runCatching{
            a.prime80()
            picture.text="Opening camera…";cameraButton.text="Stop camera"
            val local=VideoCamera78(a.applicationContext,sink,preview,{stopCamera();report(it)},{picture.text="Camera live  ·  private"})
            camera=local;local.start(true,0)
        }.onFailure{stopCamera();report("Camera unavailable")}
    }
    @Volatile private var test=0
    private var listening=false
    private fun stopMic(){
        test++;listening=false;peak.progress=0;sound.text="Microphone off";micButton.text="Test mic"
    }
    fun toggleMic(){
        if(listening){stopMic();return}
        if(!permitted(Manifest.permission.RECORD_AUDIO))return
        listening=true;val version=++test
        sound.text="Speak for a few seconds";micButton.text="Stop test"
        kotlin.concurrent.thread(name="DU private mic test"){
            var audio:AudioRecord?=null
            var result="No signal detected"
            try{
                val mask=AudioFormat.CHANNEL_IN_MONO
                val format=AudioFormat.ENCODING_PCM_16BIT
                val n=AudioRecord.getMinBufferSize(16000,mask,format)
                check(n>0)
                val reader=AudioRecord(MediaRecorder.AudioSource.MIC,16000,mask,format,maxOf(n,6400))
                audio=reader
                if(version!=test)return@thread
                reader.startRecording()
                val data=ShortArray(1280)
                val end=SystemClock.elapsedRealtime()+8000L
                while(version==test && SystemClock.elapsedRealtime()<end){
                    val count=reader.read(data,0,data.size)
                    check(count>0)
                    var high=0
                    for(i in 0 until count)high=maxOf(high,abs(data[i].toInt()))
                    data.fill(0)
                    if(high>160)result="Sound detected"
                    main.post{if(version==test){samples++;peak.progress=(high/95).coerceIn(0,100)
                        sound.text=if(high>160)"Receiving sound" else "Listening  ·  quiet"}}
                }
            }catch(e:Exception){result="Mic unavailable"}
            finally{
                runCatching{audio?.stop()};audio?.release()
                main.post{if(version==test){stopMic();sound.text=result+"  ·  off"}}
            }
        }
    }
    private var nonce=0L
    fun probe(){
        val id=SystemClock.elapsedRealtime();nonce=id;latency=-1L
        network.text="Checking DU server…"
        a.groupRelay79(org.json.JSONObject().put("type","plan80").put("op","probe").put("nonce",id))
        main.postDelayed({if(nonce==id && latency<0)network.text="No response  ·  retry"},5000)
    }
    fun response(value:Long){
        if(value!=nonce)return
        latency=SystemClock.elapsedRealtime()-value
        network.text="Server  ·  "+latency+" ms  ·  "+when{latency<150->"Good";latency<400->"Fair";else->"Slow"}
    }
    fun stop(){main.removeCallbacksAndMessages(null);stopMic();stopCamera()}
}
