package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.media.*
import android.os.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

/** Harmonics of a known external 1 kHz reference. Reports the complete path
 * including source, room, OS processing and any transport. Never infers analogue THD. */
internal object Tone35 {
    fun ratio(samples:ShortArray,rate:Int):Double?{
        val n=rate/10
        if(rate<16000 || rate%10!=0 || samples.size<n)return null
        fun power(h:Int):Double{
            var u=0.0;var v=0.0
            val k=2*cos(2*PI*1000*h/rate)
            for(i in 0 until n){
                val t=samples[i]+k*u-v
                v=u;u=t
            }
            return max(0.0,u*u+v*v-k*u*v)
        }
        var energy=0.0
        for(i in 0 until n)energy+=samples[i].toDouble()*samples[i]
        val fundamental=power(1)
        if(energy/n<10000.0 || 2*fundamental<.85*energy*n)return null
        return sqrt((2..5).sumOf{power(it)}/fundamental)*100
    }
}

internal object InputProbe35 {
    private fun bt(t:Int)=t==AudioDeviceInfo.TYPE_BLE_HEADSET || t==AudioDeviceInfo.TYPE_BLUETOOTH_SCO
    private fun name(d:AudioDeviceInfo)=Review32.type(d.type)+"   ·   "+d.productName
    fun choose(a:ComponentActivity){
        val manager=a.getSystemService(AudioManager::class.java)?:return
        val inputs=manager.getDevices(AudioManager.GET_DEVICES_INPUTS).filter{
            bt(it.type)||it.type in listOf(AudioDeviceInfo.TYPE_BUILTIN_MIC,AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE,AudioDeviceInfo.TYPE_WIRED_HEADSET)
        }.sortedByDescending{bt(it.type)}
        val labels=inputs.map{ name(it) }.toMutableList()
        if(inputs.none{bt(it.type)})labels.add("Bluetooth input unavailable · help")
        AlertDialog.Builder(a).setTitle("Choose a microphone").setItems(labels.toTypedArray()){_,i->
            val input=inputs.getOrNull(i)
            if(input==null){
                AlertDialog.Builder(a).setTitle("Bluetooth input").setMessage("Connect a headset with microphone access. Enable Calls in the device settings. Check Nearby devices access under BLE signal, then reopen this test.").setPositiveButton("Done",null).show()
            }else confirm(a,input)
        }.setNegativeButton("Close",null).show()
    }
    private fun confirm(a:ComponentActivity,d:AudioDeviceInfo){
        AlertDialog.Builder(a).setTitle("Check input for 10 seconds?")
            .setMessage(name(d)+"\nSpeak normally to check route and timing. For harmonics, use a steady external 1 kHz sine reference at a safe level. No audio is saved. This measures the entire path.").setPositiveButton("Start"){_,_->run(a,d)}
            .setNegativeButton("Cancel",null).show()
    }

    @android.annotation.SuppressLint("MissingPermission")
    internal fun run(a:ComponentActivity,d:AudioDeviceInfo){
        val dialog=AlertDialog.Builder(a).setTitle("Input check")
            .setMessage("Checking microphone access…").setNegativeButton("Close",null).show()
        dialog.window?.decorView?.tag="input35_probe"
        if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0||Guidance95.busy(a)){
            dialog.setMessage("Allow microphone access and finish any call or recording first.");return
        }
        val stop=AtomicBoolean()
        val observer=object:DefaultLifecycleObserver{
            override fun onPause(owner:LifecycleOwner){dialog.dismiss()}
        }
        a.lifecycle.addObserver(observer)
        dialog.setOnDismissListener{stop.set(true);a.lifecycle.removeObserver(observer)}
        fun show(msg:String)=a.runOnUiThread{if(!stop.get()&&dialog.isShowing){
            if(Guidance95.busy(a))dialog.dismiss() else dialog.setMessage(msg)
        }}
        Thread({
            var rec:AudioRecord?=null
            try{
                val rate=if(d.type==AudioDeviceInfo.TYPE_BLUETOOTH_SCO)16000 else 48000
                val channel=AudioFormat.CHANNEL_IN_MONO
                val format=AudioFormat.ENCODING_PCM_16BIT
                val min=AudioRecord.getMinBufferSize(rate,channel,format)
                require(min>0)
                val mic=AudioRecord(MediaRecorder.AudioSource.MIC,rate,channel,format,max(rate/2,min*2))
                rec=mic
                if(stop.get())return@Thread
                check(mic.state==AudioRecord.STATE_INITIALIZED&&mic.setPreferredDevice(d))
                mic.startRecording()
                check(mic.recordingState==AudioRecord.RECORDSTATE_RECORDING)
                val start=SystemClock.elapsedRealtime()
                val wave=ShortArray(rate/10)
                val stamp=AudioTimestamp()
                var used=0;var frames=0L;var count=0;var peak=0
                val ages=mutableListOf<Long>()
                val thd=mutableListOf<Double>()
                var last=start;var stalls=0;var lastUpdate=0L
                while(!stop.get() && SystemClock.elapsedRealtime()-start<10_000L){
                    val n=mic.read(wave,used,wave.size-used,AudioRecord.READ_NON_BLOCKING)
                    check(n>=0)
                    if(n==0){Thread.sleep(10);continue}
                    frames+=n;used+=n
                    val now=SystemClock.elapsedRealtime()
                    if(now-last>180)stalls++
                    last=now
                    val actual=mic.routedDevice
                    if(actual?.id!=d.id){
                        if(count>0 || now-start>1500){
                            show("Requested "+name(d)+"\nAndroid routed to "+(actual?.let(::name)?:"unknown input")+". Results discarded. Select the input in system settings and retry.")
                            return@Thread
                        }
                        used=0;continue
                    }
                    if(used<wave.size)continue
                    if(Build.VERSION.SDK_INT>=24 && mic.getTimestamp(stamp,AudioTimestamp.TIMEBASE_MONOTONIC)==AudioRecord.SUCCESS){
                        val age=(System.nanoTime()-stamp.nanoTime)/1_000_000+(stamp.framePosition-frames)*1000/rate
                        if(age in 0L..1000L)ages.add(age)
                    }
                    count++;used=0
                    for(v in wave)peak=max(peak,abs(v.toInt()))
                    Tone35.ratio(wave,rate)?.let{thd.add(it)}
                    if(now-lastUpdate>=400){
                        lastUpdate=now
                        show(name(d)+"\nReading mono at $rate Hz   ·   ${(now-start)/1000} / 10 s\nSpeak or supply an external 1 kHz reference.")
                    }
                }
                if(stop.get())return@Thread
                if(count<50||mic.routedDevice?.id!=d.id){
                    show("Insufficient stable input on the chosen route. Reconnect the microphone and retry.");return@Thread
                }
                val timing=if(ages.size<5)"Timestamp unavailable" else "Capture to read   ${ages.sorted()[ages.size/2]} ms median (${ages.min()}–${ages.max()} ms)"
                val tone=if(thd.size<10)"No stable 1 kHz reference" else "1 kHz harmonics H2–H5   %.2f%% median over %d windows".format(java.util.Locale.US,thd.sorted()[thd.size/2],thd.size)
                val level=if(peak==0)"No signal" else "Peak %.1f dBFS".format(java.util.Locale.US,20*log10(peak/32768.0))
                Vault98.note(a,"probe98","Last input check · "+name(d)+" · $rate Hz\n$level · $stalls delays over 180 ms\n$timing")
                show(name(d)+"\nRoute confirmed   ·   $rate Hz   ·   $count blocks\n$level   ·   $stalls delays over 180 ms\n$timing\n$tone\n\nTiming includes input buffers. Android does not isolate codec latency. Harmonics include the reference source and all processing.")
            }catch(_:Exception){show("Could not open this route. Check the microphone profile and permissions.")}
            finally{runCatching{rec?.stop()};rec?.release()}
        },"DU input verification").start()
    }
}
