package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.media.*
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

/** Acoustic round trip from write to microphone read, including Android
 * buffers. No inference of codec-only delay. No captured audio is stored. */
internal object Loop9811{
    private const val RATE=48000
    internal val sweep=ShortArray(960){i->
        val t=i.toDouble()/RATE
        (12000*sin(PI*i/960).pow(2)*sin(2*PI*(850*t+100000*t*t))).roundToInt().toShort()
    }
    fun find(data:ShortArray,n:Int):Int?{
        val ref=sweep.sumOf{it.toDouble()*it}
        var index=-1;var best=.40
        var power=0.0
        for(i in 0 until min(n,sweep.size))power+=data[i].toDouble()*data[i]
        for(i in 0..n-sweep.size){
            if(i>0)power+=data[i+sweep.size-1].toDouble()*data[i+sweep.size-1]-data[i-1].toDouble()*data[i-1]
            if(power<960*25.0)continue
            var dot=0.0
            for(j in sweep.indices)dot+=data[i+j].toDouble()*sweep[j]
            val match=abs(dot)/sqrt(power*ref)
            if(match>best){best=match;index=i}
        }
        return index.takeIf{it>=0}
    }
    fun ask(a:ComponentActivity){
        val mgr=a.getSystemService(AudioManager::class.java)?:return
        val devices=mgr.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter{it.type in listOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,AudioDeviceInfo.TYPE_BLE_HEADSET,AudioDeviceInfo.TYPE_USB_HEADSET)}
        val d=AlertDialog.Builder(a).setTitle("Headphone round trip").setNegativeButton("Cancel",null)
        if(devices.isEmpty())d.setMessage("Connect wired, USB or Bluetooth headphones first.")
        else d.setItems(devices.map{it.productName.toString()}.toTypedArray()){_,i->
            AlertDialog.Builder(a).setTitle("Play three quiet chirps?")
                .setMessage("Take the headphones off. Set low media volume and hold one earcup next to the phone mic. The phone listens for each chirp. No audio is saved. Stop if the output changes.")
                .setNegativeButton("Cancel",null).setPositiveButton("Test"){_,_->run(a,mgr,devices[i])}.show()
        }
        d.show()
    }
    @android.annotation.SuppressLint("MissingPermission")
    private fun run(a:ComponentActivity,mgr:AudioManager,out:AudioDeviceInfo){
        val d=AlertDialog.Builder(a).setTitle("Headphone round trip").setMessage("Checking routes…").setNegativeButton("Close",null).show()
        if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0||Guidance95.busy(a)){
            d.setMessage("Allow microphone access and stop calls and recordings first.");return
        }
        val done=AtomicBoolean()
        val observer=object:DefaultLifecycleObserver{
            override fun onPause(owner:LifecycleOwner){d.dismiss()}
        }
        a.lifecycle.addObserver(observer)
        d.setOnDismissListener{done.set(true);a.lifecycle.removeObserver(observer)}
        Thread({
            var player:AudioTrack?=null
            var mic:AudioRecord?=null
            val result=runCatching{
                val device=mgr.getDevices(AudioManager.GET_DEVICES_INPUTS).first{it.type==AudioDeviceInfo.TYPE_BUILTIN_MIC}
                val format=AudioFormat.ENCODING_PCM_16BIT
                val input=AudioFormat.CHANNEL_IN_MONO;val output=AudioFormat.CHANNEL_OUT_MONO
                val rec=AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,RATE,input,format,
                    max(19200,AudioRecord.getMinBufferSize(RATE,input,format)*2))
                mic=rec
                val track=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(format).setChannelMask(output).build())
                    .setBufferSizeInBytes(max(9600,AudioTrack.getMinBufferSize(RATE,output,format)*2)).build()
                player=track
                check(!done.get()&&track.setPreferredDevice(out)&&rec.setPreferredDevice(device))
                track.setVolume(0f);track.play();rec.startRecording()
                val silence=ShortArray(480)
                val values=mutableListOf<Int>()
                val samples=ShortArray(RATE)
                fun routed()=track.routedDevice?.id==out.id&&rec.routedDevice?.id==device.id
                repeat(3){
                    val until=SystemClock.elapsedRealtime()+450
                    while(SystemClock.elapsedRealtime()<until){
                        check(!done.get())
                        track.write(silence,0,480,AudioTrack.WRITE_NON_BLOCKING)
                        check(rec.read(samples,0,4800,AudioRecord.READ_NON_BLOCKING)>=0)
                        Thread.sleep(6)
                    }
                    check(routed()&&!done.get())
                    track.setVolume(.10f)
                    val start=System.nanoTime()
                    check(track.write(sweep,0,sweep.size,AudioTrack.WRITE_BLOCKING)==sweep.size)
                    var used=0;var last=start
                    while(System.nanoTime()-start<850000000 && used+480<=samples.size){
                        check(!done.get()&&routed())
                        val n=rec.read(samples,used,480,AudioRecord.READ_NON_BLOCKING)
                        check(n>=0)
                        if(n>0){last=System.nanoTime();used+=n}else Thread.sleep(3)
                        track.write(silence,0,480,AudioTrack.WRITE_NON_BLOCKING)
                    }
                    track.setVolume(0f)
                    find(samples,used)?.let{i->
                        val ms=((last-start)/1000000-(used-i)*1000L/RATE).toInt()
                        if(ms in 1..800)values.add(ms)
                    }
                }
                check(values.size==3 && values.max()-values.min()<=50)
                "${out.productName} · ${values.sorted()[1]} ms median (${values.min()}–${values.max()} ms). Write to built-in microphone read including playback, air and input buffers. Monitor delay can differ."
            }.getOrElse{"No stable measurement. Check the selected route, earcup position and background noise."}
            runCatching{player?.release()};runCatching{mic?.release()}
            a.runOnUiThread{if(!done.get()){d.setMessage(result);Vault98.note(a,"loopReport",result)}}
        },"DU headphone check").start()
    }
}
