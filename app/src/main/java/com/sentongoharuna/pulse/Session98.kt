package com.sentongoharuna.pulse

import android.content.Context
import android.media.*
import android.os.Build
import android.os.SystemClock
import java.io.*
import java.nio.*
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.*

internal object Vault98 {
    fun prefs(c:Context)=c.duSharedPreferences("du98.capture",Context.MODE_PRIVATE)
    fun dir(c:Context)=File(c.filesDir,"takes98").apply{mkdirs()}
    fun value(c:Context,key:String,default:Int=0)=prefs(c).getInt(key,default)
    fun inputs(c:Context)=c.getSystemService(AudioManager::class.java)?.getDevices(AudioManager.GET_DEVICES_INPUTS).orEmpty().filter{
        it.type in listOf(AudioDeviceInfo.TYPE_BUILTIN_MIC,AudioDeviceInfo.TYPE_USB_HEADSET,AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,AudioDeviceInfo.TYPE_BLUETOOTH_SCO,AudioDeviceInfo.TYPE_BLE_HEADSET)
    }
    fun inputKey(d:AudioDeviceInfo)="${d.id}/${d.type}/${d.productName}"
    fun selected(c:Context):Int{
        val key=prefs(c).getString("input98",null)?:return -1
        return runCatching{inputs(c).firstOrNull{inputKey(it)==key}?.id}.getOrNull()?:-1
    }
    val writing=ConcurrentHashMap.newKeySet<File>()
    fun recover(c:Context):Int=dir(c).listFiles().orEmpty().count{f->
        f.name.endsWith(".wav.part") && f !in writing && f.length()>44 && runCatching{seal(f)}.isSuccess
    }
    val io=Executors.newSingleThreadExecutor()
    fun worker(name:String)=Executors.newSingleThreadExecutor{r->Thread(r,"DU $name")}
    fun note(c:Context,key:String,text:String){prefs(c).edit().putString(key,text).apply()}
    fun header(size:Long,rate:Int,channels:Int,bits:Int=16):ByteArray{
        require(bits==16||bits==24)
        val stride=channels*(bits/8)
        require(size in 0..0xffffffffL-36 && channels in 1..2 && rate>0)
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply{
            put("RIFF".toByteArray());putInt((36+size).toInt());put("WAVEfmt ".toByteArray())
            putInt(16);putShort(1);putShort(channels.toShort());putInt(rate);putInt(rate*stride)
            putShort(stride.toShort());putShort(bits.toShort());put("data".toByteArray());putInt(size.toInt())
        }.array()
    }
    fun seal(file:File){
        val target=File(file.parentFile,file.name.removeSuffix(".part"))
        check(file.isFile && file.name.endsWith(".wav.part") && !target.exists())
        RandomAccessFile(file,"rw").use{
            val block=ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            it.readFully(block.array())
            require(String(block.array(),0,4)=="RIFF" && String(block.array(),8,8)=="WAVEfmt ")
            val n=block.getShort(22).toInt()
            val rate=block.getInt(24)
            require(rate in 8000..384000 && n in 1..2)
            val len=it.length()-44
            val bits=block.getShort(34).toInt()
            require(bits in listOf(16,24) && len>0 && len%(n*(bits/8))==0L)
            it.seek(0);it.write(header(len,rate,n,bits));it.fd.sync()
        }
        check(file.renameTo(target))
    }
}

private class Wav98(val root:File,val prefix:String,val rate:Int,val channels:Int,val bits:Int=16){
    private var stream:BufferedOutputStream?=null
    private var part:File?=null
    private var index=0
    private var length=0L
    fun add(pcm:ShortArray){
        val data=ByteBuffer.allocate(pcm.size*2).order(ByteOrder.LITTLE_ENDIAN)
        data.asShortBuffer().put(pcm)
        bytes(data.array())
    }
    fun bytes(data:ByteArray){
        if(length+data.size>1_900_000_000L)close()
        if(stream==null){
            check(root.usableSpace>512_000_000)
            val f=File(root,"${prefix}_${++index}.wav.part")
            check(f.createNewFile());Vault98.writing.add(f);part=f
            stream=f.outputStream().buffered(65536)
            stream!!.write(Vault98.header(0,rate,channels,bits))
        }
        stream!!.write(data)
        length+=data.size
    }
    fun close(){
        val f=part?:return
        try{stream?.close();stream=null;Vault98.seal(f);length=0}
        finally{part=null;Vault98.writing.remove(f)}
    }
}

/** Explicit listen mode. Start muted and verify the actual headset route.
 * The capture thread never waits for output, disk or DSP. */
private class Listen98(c:Context,val rate:Int,val channels:Int,val volume:Int){
    private val manager=c.getSystemService(AudioManager::class.java)!!
    private val mask=if(channels==1)AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
    private val format=AudioFormat.ENCODING_PCM_16BIT
    private val headphones=manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull{
        it.type in listOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES,AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET,AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,AudioDeviceInfo.TYPE_BLE_HEADSET)
    }
    private var player:AudioTrack?=null
    private var attempts=0
    @Volatile private var muted=false
    var line="Headphones required"
    fun play(a:ShortArray){
        val d=headphones?:return
        if(muted)return
        val p=player?:AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setChannelMask(mask).setSampleRate(rate).setEncoding(format).build())
            .setBufferSizeInBytes(max(AudioTrack.getMinBufferSize(rate,mask,format)*2,channels*rate/5)).build().also{
                player=it;it.setVolume(0f)
                check(it.setPreferredDevice(d))
                it.addOnRoutingChangedListener(AudioRouting.OnRoutingChangedListener{route->
                    if(route.routedDevice?.id!=d.id){muted=true;runCatching{(route as AudioTrack).setVolume(0f)}}
                },android.os.Handler(android.os.Looper.getMainLooper()))
                it.play()
            }
        if(p.routedDevice?.id==d.id){
            if(!muted)p.setVolume(volume/100f)
            attempts=20
            line="Headphones  ·  ${p.bufferSizeInFrames*1000/rate} ms buffer"
        }else{
            p.setVolume(0f)
            if(++attempts>15){close();return}
        }
        if(p.write(a,0,a.size,AudioTrack.WRITE_NON_BLOCKING)<0)close()
    }
    fun close(){muted=true;line="Monitor off";player?.release();player=null}
}

internal class Session98(val app:Context,val name:String,val flow:Flow35,preSeconds:Int=0){
    val prefs=Vault98.prefs(app)
    private fun v(key:String,base:Int=0)=prefs.getInt(key,base)
    val id="DU_${System.currentTimeMillis()}_${android.os.SystemClock.elapsedRealtimeNanos()%10000}"
    val direct=name=="Cinematic"&&Drive9811.enabled(app)
    val cadence=Cadence13()
    @Volatile var writtenUs13=0L
    @Volatile var bytes13=0L
    val continuous13=name=="MAIN" && (Main13.profile(app)==4 || preSeconds>0)
    val protect=if(direct)0 else if(continuous13 && v("segment")==0 && Build.VERSION.SDK_INT>=29)30 else v("segment")
    val directory=prefs.getString("tree",null).takeIf{!direct&&v("external")==1}
    val journal=protect>0 && v("journal")==1 && directory==null
    val health=v("health",1)==1
    val pre=Roll98(preSeconds, min(64L*1024*1024,Runtime.getRuntime().maxMemory()/14),v("align",1)==1)
    val armed get()=pre.armed
    val priority=v("priority",1)==1
    private val raw=v("wav")==1
    private val safe=v("safe")
    private val want24=name=="Cinematic"&&v("packed")==1
    private var packedTrack:Wav98?=null
    @Volatile private var saved24=0L
    @Volatile private var lost24=false
    private var started24=false
    private var peaksLR=IntArray(2)
    private var same=true
    @Synchronized fun packed(b:ByteBuffer,hz:Int,n:Int,verified:Boolean){
        if(!want24||!live||cutSound||armed||lost24||n !in 1..2)return
        if(!verified||queue.get()>=48){
            if(started24 || queue.get()>=48){lost24=true;alert="24-bit copy stopped · check route or queue"}
            return
        }
        started24=true
        val bytes=ByteArray(b.remaining())
        b.duplicate().get(bytes)
        queue.incrementAndGet()
        worker.execute{
            try{
                val file=packedTrack?:Wav98(Vault98.dir(app),id+"_PCM24",hz,n,24).also{packedTrack=it}
                check(file.channels==n&&file.rate==hz)
                if(saved24%hz<bytes.size/(n*3))check(app.filesDir.usableSpace>512000000L)
                file.bytes(bytes);saved24+=bytes.size/(n*3)
            }catch(e:Exception){lost24=true;alert="24-bit copy interrupted"}
            finally{queue.decrementAndGet()}
        }
    }
    private val mix=v("mix")==1
    private val cfg=Mix98(v("left"),v("right"),v("matrix"),v("hum"),v("wind"),v("voice")==1,v("ess")==1,v("comp")==1,v("limit")==1)
    private val db=v("loud")==1
    private val ltcRate=v("ltc")
    private val ltcRight=v("tcChannel")==1
    private val listen=v("listen")
    private val useAudio=raw||safe>0||mix||db||ltcRate>0||listen>0
    private val worker=Vault98.worker("wave")
    private val queue=AtomicInteger()
    private var live=true
    private var tracks=mutableMapOf<String,Wav98>()
    private var decoder:Ltc98?=null
    private var level:Loudness98?=null
    private var mixer:Mixer98?=null
    private var monitor:Listen98?=null
    private var last=0L
    private var opened=false
    @Volatile private var broken=false
    private var savedFrames=0L
    private var inputRate=0
    private var inputN=0
    private var tcFirst=""
    private var tcOffset=0L
    private var tc=""
    private var route=""
    private var changes=0
    private var routeLine=""
    @Volatile var alert=""
    @Volatile var mirror=if(direct)"Drive only · no master backup" else ""
    @Volatile var sound=""
    @Volatile var queued=0
    private val began=SystemClock.elapsedRealtime()
    private val events=mutableListOf<String>()
    private val devices=app.getSystemService(AudioManager::class.java)
    private val routes=object:AudioDeviceCallback(){
        private var initial=true
        override fun onAudioDevicesAdded(added:Array<out AudioDeviceInfo>){
            if(initial){initial=false;return}
            for(d in added)if(d.isSource)event("Input connected · "+Review32.type(d.type))
        }
        override fun onAudioDevicesRemoved(removed:Array<out AudioDeviceInfo>){
            for(d in removed)if(d.isSource)event("Input disconnected · "+Review32.type(d.type))
        }
    }
    init{if(health)runCatching{devices?.registerAudioDeviceCallback(routes,android.os.Handler(android.os.Looper.getMainLooper()))}}
    @Synchronized fun event(line:String){
        if(!live)return
        if(events.size<100)events.add("${SystemClock.elapsedRealtime()-began} ms  ·  $line")
    }
    val congested get()=queue.get()>12||queued>4_000_000||flow.lagging()
    @Volatile var cutSound=false
    @Synchronized fun offer(buffer:ByteBuffer,rate:Int,n:Int){
        if(!live||cutSound||!useAudio||armed||broken||rate<=0||n !in 1..2||buffer.remaining()%(2*n)!=0)return
        if(queue.get()>=48){
            broken=true;alert="Sound copies stopped · busy"
            return
        }
        val samples=ShortArray(buffer.remaining()/2)
        buffer.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer().get(samples)
        queue.incrementAndGet()
        worker.execute{
            try{
                if(!opened){
                    val dir=Vault98.dir(app)
                    opened=true;inputRate=rate;inputN=n
                    if(db)level=Loudness98(rate,n)
                    if(ltcRate>0 && rate>=16000 && (!ltcRight||n==2))decoder=Ltc98(rate,ltcRate)
                    if(listen>0&&ltcRate==0)monitor=Listen98(app,rate,n,listen)
                    if(raw)tracks["Original"]=Wav98(dir,id+"_Original",rate,n)
                    if(safe==99){
                        if(n==2){
                            tracks["MainL"]=Wav98(dir,id+"_MainL",rate,1)
                            tracks["BackupR"]=Wav98(dir,id+"_BackupR",rate,1)
                        }else alert="Dual feed unavailable · mono source"
                    }else if(safe>0)tracks["Safety"]=Wav98(dir,id+"_Safety",rate,n)
                    if(mix){mixer=Mixer98(rate,cfg);tracks["Mix"]=Wav98(dir,id+"_Mix",rate,n)}
                }
                check(rate==inputRate&&n==inputN)
                if(tracks.isNotEmpty() && savedFrames%rate<samples.size/n)
                    check(app.filesDir.usableSpace>512_000_000L)
                tracks["Original"]?.add(samples)
                if(safe==99 && n==2){
                    for(i in samples.indices step 2){
                        if(samples[i]!=samples[i+1])same=false
                        for(c in 0..1)peaksLR[c]=maxOf(peaksLR[c],abs(samples[i+c].toInt()))
                    }
                    tracks["MainL"]?.add(ShortArray(samples.size/2){samples[2*it]})
                    tracks["BackupR"]?.add(ShortArray(samples.size/2){samples[2*it+1]})
                }
                level?.feed(samples)
                decoder?.let{d->
                    for(i in (if(ltcRight)1 else 0) until samples.size step n){
                        d.sample(samples[i].toInt())
                        if(tcFirst.isEmpty() && d.label.getOrNull(2)==':'){
                            tcFirst=d.label
                            tcOffset=(savedFrames+i/n)*1000000/rate
                        }
                    }
                }
                tracks["Safety"]?.let{
                    val gain=10.0.pow(-safe/20.0)
                    it.add(ShortArray(samples.size){i->(gain*samples[i]).roundToInt().toShort()})
                }
                mixer?.process(samples,n)
                tracks["Mix"]?.add(samples)
                savedFrames+=samples.size/n
                monitor?.let{m->runCatching{m.play(samples)}.onFailure{m.close();monitor=null;alert="Monitoring unavailable"}}
                val now=SystemClock.elapsedRealtime()
                if(last==0L||now-last>400){
                    last=now
                    val current=Review32.route(app)
                    if(route.isNotBlank()&&current!=route)changes++
                    route=current
                    routeLine="$route  ·  $rate Hz  ·  ${if(n==1)"Mono" else "Stereo"}  ·  $changes route changes"
                    tc=if(ltcRate>0)"LTC  "+(decoder?.label?:"Check channel / rate") else ""
                    sound=listOfNotNull(level?.reading(),tc,monitor?.line,routeLine).filter{it.isNotBlank()}.joinToString("\n")
                }
            }catch(e:Exception){alert="Sound copy interrupted · check files";broken=true}
            finally{queue.decrementAndGet()}
        }
    }
    @Synchronized fun end(){
        if(!live)return
        live=false
        if(health)runCatching{devices?.unregisterAudioDeviceCallback(routes)}
        worker.execute{
            runCatching{monitor?.close()}
            runCatching{packedTrack?.close()}.onFailure{lost24=true}
            tracks.values.forEach{runCatching{it.close()}.onFailure{alert="Check incomplete WAV"}}
            val status=buildString{
                append("$name   ·   $id")
                if(want24)append(if(saved24==0L)"\nNo verified packed PCM24 · check selected input and reopen camera" else "\nPCM24 · $saved24 frames"+if(lost24)" · interrupted" else "")
                if(safe==99&&inputN==2)append("\nDual feed · L/R peak ${peaksLR[0]} / ${peaksLR[1]} · "+
                    when{same->"identical channels";peaksLR[1]==0->"silent right";peaksLR[1]>=32767->"right at full scale";peaksLR[1]>=peaksLR[0]->"check backup level";else->"quieter right · verify preamp"})
                if(opened){
                    append("\n$routeLine\n$savedFrames PCM frames")
                    level?.let{append("\n"+it.reading())}
                    if(tcFirst.isNotEmpty())append("\nFirst LTC lock   $tcFirst   ·   ${Ltc98.title(ltcRate)}   ·   PCM offset $tcOffset µs")
                    if(tc.isNotBlank())append("\n"+tc+" · lock losses "+(decoder?.losses?:0))
                }
                events.forEach{append("\n"+it)}
                if(pre.startReport.isNotBlank())append("\n"+pre.startReport)
                if(alert.isNotBlank())append("\n$alert")
                if(mirror.isNotBlank())append("\n$mirror")
                append("\n"+flow.stats())
            }
            Vault98.note(app,"last98",status)
            if(opened||want24||protect>0||events.isNotEmpty())runCatching{File(Vault98.dir(app),"$id.txt").writeText(status)}
        }
        worker.shutdown()
        pre.discard()
    }
}
