package com.sentongoharuna.pulse

import android.content.*
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CameraManager
import android.media.*
import android.os.*
import android.util.Size
import org.json.JSONObject
import kotlin.math.*

/** Decisions here never change the selected recording stream. */
internal object Engine971 {
    const val reserve=300_000_000L
    fun guard(bps:Long)=reserve+bps.coerceAtLeast(0)/8*4
    fun minutes(bytes:Long,bps:Long)=((bytes-guard(bps)).coerceAtLeast(0)/(max(1L,bps/8)))/60
    fun gate(w:Int,h:Int,x:Int,y:Int)=minOf(w,h,x,y)>0 && w>=1280 &&
        abs((w.toDouble()*y)/(h.toDouble()*x)-1)<.01
    // Camera effects may rotate the encoded raster instead of writing a rotation tag.
    fun matches(w:Int,h:Int,fileW:Int,fileH:Int)=w>0&&h>0&&
        (w==fileW&&h==fileH||w==fileH&&h==fileW)
    fun matches(j:JSONObject)=matches(j.optInt("requestedWidth971"),j.optInt("requestedHeight971"),
        j.optInt("fileWidth"),j.optInt("fileHeight"))
    fun eight(w:Int,h:Int)=max(w,h)>=7680&&min(w,h)>=4320
    fun pressure(status:Int,forecast:Float,previous:Int)=status>=2||
        (forecast.isFinite()&&forecast>=.82f)||status>previous&&previous>=0
    fun width(preference:Int,eco:Boolean,hot:Boolean)=if(eco||hot)640 else preference
    fun fixedRates(minNs:Long,available:Collection<Int>)=listOf(24,25,30,50,60)
        .filter{it in available && (minNs<=0||minNs*it<=1_001_000_000L)}
    fun speed(short:Int,hz:Int,hevc:Boolean)=
        (((if(short>=4320)175 else if(short>=2160)78 else if(short>=1440)48 else 24)*
            max(1.0,hz/30.0)*(if(hevc).74 else 1.0)).roundToInt()).coerceIn(10,320)
    fun lens(eq:Double)=when{
        eq<=0->"Camera"
        eq<20->"Ultra wide"
        eq<45->"Wide"
        else->"Tele"
    }
    fun recommend(avc:Boolean,hevc:Boolean,warm:Boolean,lowSpace:Boolean,highRes:Boolean)=when{
        hevc&&(!avc||lowSpace||highRes&&!warm)->"HEVC"
        avc->"AVC"
        else->null
    }
    data class Direct(val id:String,val size:Size,val fps:Int,val hevc:Boolean,val mbps:Int,val gate:Boolean,val av1:Boolean=false){
        val codec get()=if(av1)"AV1" else if(hevc)"HEVC" else "AVC"
        val label get()=(if(eight(size.width,size.height))"8K" else if(gate)"Gate ratio" else "Direct")+
            "   ·   $size   /   $fps fps   /   "+codec
    }
    data class Lens(val id:String,val heading:String,val detail:String,val choices:List<Direct>)
    private val codecs by lazy {
        runCatching{MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter{it.isEncoder&&
            Build.VERSION.SDK_INT>=29&&it.isHardwareAccelerated&&!it.isAlias}}.getOrDefault(emptyList())
    }
    fun hardware(size:Size,hz:Int,hevc:Boolean,mbps:Int=0,av1:Boolean=false):Boolean {
        val type=if(av1)"video/av01" else if(hevc)"video/hevc" else "video/avc"
        return codecs.any{codec->runCatching{
            if(type !in codec.supportedTypes)return@runCatching false
            val caps=codec.getCapabilitiesForType(type)
            val v=caps.videoCapabilities!!
            MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface in caps.colorFormats &&
                v.areSizeAndRateSupported(size.width,size.height,hz.toDouble())&&
                (mbps==0||v.bitrateRange.contains(mbps*1000000))
        }.getOrDefault(false)}
    }
    fun survey(ctx:Context,id:String,logical:Boolean):Lens {
        val c=ctx.getSystemService(CameraManager::class.java).getCameraCharacteristics(id)
        val mm=c[C.SENSOR_INFO_PHYSICAL_SIZE]
        val f=c[C.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.firstOrNull()
        val eq=if(mm!=null&&f!=null&&mm.width>0)43.2666*f/hypot(mm.width.toDouble(),mm.height.toDouble()) else 0.0
        val ap=c[C.LENS_INFO_AVAILABLE_APERTURES]?.joinToString(" / ƒ")?:"—"
        val active=c[C.SENSOR_INFO_ACTIVE_ARRAY_SIZE]
        val map=c[C.SCALER_STREAM_CONFIGURATION_MAP]
        val sizes=map?.getOutputSizes(MediaRecorder::class.java).orEmpty().sortedByDescending{it.width.toLong()*it.height}
        val fixed=c[C.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES].orEmpty().filter{it.lower==it.upper}.map{it.upper}
        val options=mutableListOf<Direct>()
        if(logical&&map!=null)for(s in sizes){
            val gate=active!=null&&gate(s.width,s.height,active.width(),active.height())
            val high=eight(s.width,s.height)
            if(!gate&&!high&&s.height !in listOf(1080,2160))continue
            val min=runCatching{map.getOutputMinFrameDuration(MediaRecorder::class.java,s)}.getOrNull()?:continue
            for(rate in fixedRates(min,fixed)){
                val av1rate=speed(s.height,rate,true)
                if(Build.VERSION.SDK_INT>=34&&hardware(s,rate,false,av1rate,true))
                    options+=Direct(id,s,rate,false,av1rate,gate,true)
                if(!gate&&!high)continue
                for(hevc in listOf(true,false)){
                    val mbps=speed(s.height,rate,hevc)
                    if(hardware(s,rate,hevc,mbps))options+=Direct(id,s,rate,hevc,mbps,gate)
                }
            }
        }
        val hdr=Build.VERSION.SDK_INT>=33 && c[C.REQUEST_AVAILABLE_CAPABILITIES]?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT)==true
        val optical=c[C.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION]?.contains(1)==true
        val eis=c[C.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES]?.any{it>0}==true
        val heading=lens(eq)+"   /   ID $id"+if(eq>0)"   ·   ≈ ${eq.roundToInt()} mm equiv." else ""
        val candidates=sizes.asSequence().filter{it.width>=1280}.mapNotNull{s->
            val minNs=runCatching{map!!.getOutputMinFrameDuration(MediaRecorder::class.java,s)}.getOrDefault(0L)
            val rates=fixedRates(minNs,fixed)
            val pairs=listOf("AVC","HEVC","AV1").mapNotNull{codec->
                val found=rates.filter{hardware(s,it,codec=="HEVC",av1=codec=="AV1")}
                if(found.isEmpty())null else codec+" "+found.joinToString("/")
            }
            if(pairs.isEmpty())null else "$s   ·   "+pairs.joinToString("   ")
        }.take(5).toList()
        val detail="${f?:"—"} mm   ·   ƒ$ap   ·   ${mm?:"—"} mm\n"+
            "Active ${active?.width()?:"—"} × ${active?.height()?:"—"}   ·   Max video ${sizes.firstOrNull()?:"—"}\n"+
            (if(hdr)"10-bit advertised" else "10-bit unconfirmed")+"   ·   OIS "+(if(optical)"yes" else "—")+"   ·   EIS "+(if(eis)"yes" else "—")+
            (if(candidates.isEmpty())"" else "\nHardware candidates · fps\n"+candidates.joinToString("\n"))
        return Lens(id,heading,detail,options)
    }

    // Store only the last sustained result per exact combination on this OS build.
    fun register(ctx:Context,j:JSONObject){
        if(j.has("recoveryOf")||!j.optBoolean("test965")||j.optInt("limitSeconds")<120||j.optInt("fps")<=0||
            j.optString("build971")!=Build.FINGERPRINT)return
        val expected=j.optString("lensLock")
        val observed=j.optString("physical")
        val pass=Stability9711.match(j)&&j.optString("verdict966")=="Rate measured for this take"&&
            j.optString("result")=="File inspected"&&(expected.isBlank()||expected==observed)&&
            j.optString("stopReason")=="Duration limit"&&matches(j)
        val rate=CineMath94.text(j.optDouble("fractionalFps",j.optInt("fps").toDouble()),3)
        val key=listOf(j.optString("lens"),expected.ifEmpty{observed.ifEmpty{"Auto"}},j.optInt("requestedWidth971").toString()+"×"+j.optInt("requestedHeight971"),
            j.optString("profile"),j.optString("codec"),"$rate fps",j.optString("grade"),if(j.optBoolean("audio"))"Mic" else "Silent",
            j.optInt("bitrateMbps").takeIf{it>0}?.let{"$it Mb/s"}?:"Auto bitrate",j.optString("power971"),
            Stability9711.grade(j.optInt("limitSeconds")),j.optString("stabilization")).joinToString(" · ")
        val prefs=ctx.duSharedPreferences("du.checks."+Build.FINGERPRINT.hashCode(),0)
        val last=prefs.getLong(key,0)
        val time=j.optLong("created")
        if(time>0&&time>=abs(last))prefs.edit().putLong(key,if(pass)time else -time).apply()
    }
}

internal class Thermal971(val ctx:Context){
    private val prefs=ctx.duSharedPreferences("du.cinema94",0)
    var adaptive=prefs.getBoolean("adaptive9711",true)
    fun toggleLoad(){adaptive=!adaptive;prefs.edit().putBoolean("adaptive9711",adaptive).apply()}
    var profile=prefs.getInt("power971",0).coerceIn(0,2)
        private set
    val names=listOf("Standard","Endurance","Battery saver")
    fun select(value:Int){
        profile=value
        prefs.edit().putInt("power971",value).apply()
    }
    var batteryC:Float?=null
    var forecast=Float.NaN
    private var last=-1L
    private var previous=-1
    var risk=false
    var eta:Int?=null
    private var reference=Float.NaN
    private var stamp=0L
    var gpuMs=0L
    var cpu=0
    var busyUntil=0L
    val loaded get()=adaptive&&SystemClock.elapsedRealtime()<busyUntil
    fun gpu(ns:Long){
        if(ns in 1..999999999)gpuMs=ns/1000000L
        if(gpuMs>25||cpu>170)busyUntil=SystemClock.elapsedRealtime()+4000
    }
    var worstDraw=0L
    var draws=0
    var slowDraws=0
    fun frame(ns:Long){
        if(ns<=0)return
        draws++
        if(ns>33_333_333)slowDraws++
        worstDraw=max(worstDraw,ns)
    }
    fun read(now:Long,status:Int){
        if(last>=0&&now-last<11000&&status==previous)return
        if(last<0||now-last>=11000){
            last=now
            forecast=if(Build.VERSION.SDK_INT>=30)runCatching{ctx.getSystemService(PowerManager::class.java).getThermalHeadroom(30)}.getOrNull()?:Float.NaN else Float.NaN
            eta=Stability9711.trend(reference,forecast,(now-stamp)/1000)
            if(!reference.isFinite()||now-stamp>=60000||forecast<reference){
                reference=forecast;stamp=now
            }
            batteryC=runCatching{ctx.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Int.MIN_VALUE)?.takeIf{it in -400..1000}?.div(10f)}.getOrNull()
        }
        risk=Engine971.pressure(status,forecast,previous)||(eta?:Int.MAX_VALUE)<90
        previous=status
    }
    val slow get()=risk||profile>0||loaded
    val interval get()=if(profile==2)4000L else if(slow)2700L else 0L
    fun summary()="Battery "+(batteryC?.let{"$it °C"}?:"—")+"   ·   30 s pressure "+
        (if(forecast.isFinite())"${(forecast*100).roundToInt()}%" else "unreported")
}
