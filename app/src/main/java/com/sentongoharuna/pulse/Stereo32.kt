package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.*
import android.os.SystemClock
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlin.math.*

/** Explicit, foreground, eight-second rehearsal only. PCM never leaves the buffer. */
internal object Stereo32 {
    fun peaks(data:ShortArray,n:Int):Pair<Int,Int>{
        var left=0;var right=0
        for(i in 0 until n-1 step 2){left=max(left,abs(data[i].toInt()));right=max(right,abs(data[i+1].toInt()))}
        fun db(v:Int)=(20*log10(max(1,v)/32768.0)).roundToInt()
        return db(left) to db(right)
    }
    @android.annotation.SuppressLint("MissingPermission")
    fun open(a:ComponentActivity,acoustic:Boolean=false){
        if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED||Guidance95.busy(a)){
            Toast.makeText(a,"Allow microphone access and finish any call or recording",Toast.LENGTH_LONG).show();return
        }
        val panel=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(40,32,40,32);setBackgroundColor(0xff0d1823.toInt())}
        fun line()=TextView(a).apply{textSize=16f;setTextColor(Color.WHITE);panel.addView(this)}
        fun meter()=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{max=80;panel.addView(this,-1,52)}
        val left=line();val l=meter();val right=line();val r=meter()
        val route=line();val state=line().apply{text="Starting stereo input…"}
        val dialog=AlertDialog.Builder(a).setTitle("Stereo mic test   /   8 seconds").setView(panel).setNegativeButton("Close",null).show()
        val stop=java.util.concurrent.atomic.AtomicBoolean(false)
        val observer=object:DefaultLifecycleObserver{
            override fun onPause(owner:LifecycleOwner){dialog.dismiss()}
        }
        a.lifecycle.addObserver(observer)
        dialog.setOnDismissListener{stop.set(true);a.lifecycle.removeObserver(observer)}
        Thread({
            val hz=48000;val mode=AudioFormat.CHANNEL_IN_STEREO;val pcm=AudioFormat.ENCODING_PCM_16BIT
            val delay=if(acoustic)Delay33() else null
            var record:AudioRecord?=null
            var summary="Stereo input unavailable. Try a two-channel USB microphone."
            try{
                val min=AudioRecord.getMinBufferSize(hz,mode,pcm);require(min>0)
                val device=AudioRecord(MediaRecorder.AudioSource.MIC,hz,mode,pcm,max(32768,min*2))
                record=device
                check(device.state==AudioRecord.STATE_INITIALIZED&&device.channelCount==2)
                val data=ShortArray(4800)
                if(stop.get())return@Thread
                device.startRecording();check(device.recordingState==AudioRecord.RECORDSTATE_RECORDING)
                val start=SystemClock.elapsedRealtime()
                var previous=start;var stalls=0;var changes=0;var lastRoute=-1
                var frames=0L;var peak=-100;var next=start;var same=true
                val stamp=AudioTimestamp()
                while(!stop.get() && SystemClock.elapsedRealtime()-start<8000){
                    val n=device.read(data,0,data.size,AudioRecord.READ_NON_BLOCKING)
                    check(n>=0)
                    if(n<2){Thread.sleep(12);continue}
                    frames+=n/2
                    val (x,y)=peaks(data,n);peak=maxOf(peak,x,y)
                    if(same)for(i in 0 until n-1 step 2)if(data[i]!=data[i+1]){same=false;break}
                    val now=SystemClock.elapsedRealtime()
                    if(stop.get())break
                    delay?.input(data,n,now)
                    if(now-previous>180)stalls++
                    previous=now
                    if(now<next)continue
                    next=now+90
                    val ms=if(device.getTimestamp(stamp,AudioTimestamp.TIMEBASE_MONOTONIC)==AudioRecord.SUCCESS)
                        ((System.nanoTime()-stamp.nanoTime)/1000000+(stamp.framePosition-frames)*1000/hz).takeIf{it in 0..1000} else null
                    val id=device.routedDevice?.id?:-1
                    if(lastRoute!=-1&&lastRoute!=id)changes++
                    lastRoute=id
                    val label=Review32.type(device.routedDevice?.type)
                    a.runOnUiThread{
                        if(dialog.isShowing){
                            left.text="Left   $x dBFS";right.text="Right   $y dBFS";l.progress=x+80;r.progress=y+80
                            route.text=label+"  ·  "+(ms?.let{"Capture to read ≈ $it ms"}?:"Input timing unavailable")
                            state.text="${8-(now-start)/1000}s remaining. No file is saved."
                            if(Guidance95.busy(a))dialog.dismiss()
                        }
                    }
                }
                if(frames>0)summary=(delay?.let{it.result(changes)+"\n"}.orEmpty())+
                    (if(changes>0||stalls>0)"Input unstable" else "Input reads stable")+"   ·   "+(if(same)"Channels match. Input may be mono." else "Distinct channel samples.")+
                    " Peak $peak dBFS. $stalls input delays over 180 ms, $changes route changes. "+Review32.advice(peak,0,if(peak< -25)1 else 0,1)
            }catch(_:Exception){}finally{
                delay?.close()
                runCatching{record?.stop()};record?.release()
                a.runOnUiThread{if(dialog.isShowing)state.text=summary}
            }
        },"DU stereo rehearsal").start()
    }
}
