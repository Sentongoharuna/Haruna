package com.sentongoharuna.pulse

import android.content.*
import android.graphics.*
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.os.*
import android.telephony.*

internal object Dials111 {
    // An opaque centre keeps the power glyph legible even over a photo background.
    // Cache the three small bitmaps so traffic updates need no animation loop.
    private val idlePower by lazy { radiantPower(0xffed1928.toInt()) }
    private val waitingPower by lazy { radiantPower(0xffff9b00.toInt()) }
    private val livePower by lazy { radiantPower(0xff00ab67.toInt()) }
    fun vpnPower(active:Boolean,verified:Boolean)=when{
        !active->idlePower
        verified->livePower
        else->waitingPower
    }
    private fun radiantPower(ink:Int):Bitmap {
        val b=Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888)
        val g=Canvas(b)
        g.translate(160f,160f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        fun shade(value:Float,alpha:Int=255)=Color.argb(alpha,(Color.red(ink)*value).toInt(),
            (Color.green(ink)*value).toInt(),(Color.blue(ink)*value).toInt())
        p.shader=RadialGradient(0f,0f,158f,intArrayOf(ink,shade(1f,182),shade(1f,40),shade(1f,0)),
            floatArrayOf(0f,.44f,.72f,1f),Shader.TileMode.CLAMP)
        g.drawCircle(0f,0f,158f,p)
        p.shader=LinearGradient(0f,-77f,0f,-160f,ink,shade(1f,0),Shader.TileMode.CLAMP)
        val ray=Path()
        repeat(48){i->
            val strong=i%6==0
            val width=if(strong)9f else 2.4f
            val tip=when{strong->-160f;i%2==0->-143f;else->-121f}
            ray.reset()
            ray.moveTo(-width,-76f)
            ray.quadTo(-1.6f,-91f,0f,tip)
            ray.quadTo(1.6f,-91f,width,-76f)
            ray.close()
            g.drawPath(ray,p)
            g.rotate(7.5f)
        }
        p.shader=RadialGradient(0f,0f,82f,shade(.65f),0xff0d1022.toInt(),Shader.TileMode.CLAMP)
        g.drawCircle(0f,0f,82f,p)
        p.shader=RadialGradient(0f,0f,64f,intArrayOf(ink,ink,shade(.74f)),floatArrayOf(0f,.77f,1f),Shader.TileMode.CLAMP)
        g.drawCircle(0f,0f,63f,p)
        p.shader=null
        p.style=Paint.Style.STROKE
        p.strokeCap=Paint.Cap.ROUND
        p.strokeWidth=11.5f
        p.color=0xfffff9df.toInt()
        g.drawArc(-43f,-43f,43f,43f,-62f,304f,false,p)
        g.drawLine(0f,-47f,0f,-5f,p)
        return b
    }
    fun power(tint:Int,on:Boolean):Bitmap{
        val b=Bitmap.createBitmap(188,188,Bitmap.Config.ARGB_8888)
        val g=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader=RadialGradient(94f,94f,92f,tint,(tint and 0xffffff),Shader.TileMode.CLAMP)
        p.alpha=if(on)195 else 94;g.drawCircle(94f,94f,92f,p)
        p.shader=null;p.style=Paint.Style.STROKE;p.strokeCap=Paint.Cap.ROUND;p.color=tint
        p.strokeWidth=2.6f;g.drawCircle(94f,94f,76f,p)
        p.strokeWidth=8f;g.drawArc(53f,53f,135f,135f,-55f,290f,false,p)
        g.drawLine(94f,42f,94f,89f,p)
        return b
    }
    fun rings(measures:List<Pair<String,Int>>,ink:Int):Bitmap{
        val b=Bitmap.createBitmap(600,116,Bitmap.Config.ARGB_8888)
        val g=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.textAlign=Paint.Align.CENTER;p.strokeCap=Paint.Cap.ROUND
        measures.forEachIndexed{i,(label,n)->
            val x=600f*(i+.5f)/measures.size
            p.style=Paint.Style.STROKE;p.strokeWidth=6f;p.color=0x35bcc9dc
            g.drawCircle(x,43f,36f,p);p.color=ink
            g.drawArc(x-36,7f,x+36,79f,-90f,3.6f*n.coerceIn(0,100),false,p)
            p.style=Paint.Style.FILL;p.textSize=21f;p.color=Color.WHITE
            g.drawText(if(n<0)"—" else "$n%",x,51f,p)
            p.textSize=19f;g.drawText(label,x,108f,p)
        }
        return b
    }
    private var last:LongArray?=null
    private val rates=java.util.ArrayDeque<LongArray>()
    @Synchronized fun sample(){
        val now=longArrayOf(SystemClock.elapsedRealtime(),TrafficStats.getTotalRxBytes(),TrafficStats.getTotalTxBytes())
        val old=last;last=now
        if(old==null)return
        val ms=now[0]-old[0]
        if(ms>5000)rates.clear()
        val down=Link104.rate(old[1],now[1],ms)?:return
        val up=Link104.rate(old[2],now[2],ms)?:return
        rates.add(longArrayOf(down,up));if(rates.size>30)rates.removeFirst()
    }
    @Synchronized fun history()=if(SystemClock.elapsedRealtime()-(last?.get(0)?:0)>6500L)emptyList() else rates.toList()
    fun graph(data:List<LongArray>):Bitmap{
        val b=Bitmap.createBitmap(560,78,Bitmap.Config.ARGB_8888)
        val g=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.strokeWidth=3f
        val max=data.maxOfOrNull{maxOf(1L,it[0],it[1])}?:1L
        for(j in 0..1){
            p.color=if(j==0)mint76 else sky76
            for(i in 1 until data.size){
                val x=554f-(data.size-i-1)*18f
                g.drawLine(x-18f,72-66f*data[i-1][j]/max,x,72-66f*data[i][j]/max,p)
            }
        }
        return b
    }
    @Suppress("DEPRECATION")
    fun wifi(c:Context):Pair<String,String> = runCatching{
        val w=c.applicationContext.getSystemService(WifiManager::class.java).connectionInfo
        check(w.frequency>0 && w.rssi in -126..-1)
        val security=if(Build.VERSION.SDK_INT>=31)mapOf(0 to "Open",1 to "WEP",2 to "WPA PSK",3 to "Enterprise",4 to "WPA3 SAE",5 to "WPA3 enterprise",6 to "OWE")[w.currentSecurityType] else null
        ("${w.frequency} MHz · ${w.rssi} dBm · "+Readings104.radio(w.rssi)) to
            (if(w.linkSpeed>0)"${w.linkSpeed} Mb/s link" else "Link rate unknown")+" · "+(security?:"Security unknown")
    }.getOrDefault("Wi-Fi unavailable" to "Connect to Wi-Fi or check permissions")
    @Suppress("MissingPermission")
    fun mobile(c:Context):Pair<String,String> = runCatching{
        val t=c.getSystemService(TelephonyManager::class.java)
        val slot=SubscriptionManager.getDefaultDataSubscriptionId()
        check(SubscriptionManager.isValidSubscriptionId(slot))
        val m=t.createForSubscriptionId(slot)
        val band=when(runCatching{m.dataNetworkType}.getOrDefault(0)){
            20->"5G NR";13->"4G LTE";3,8,9,10,15->"3G";1,2,4,7,11->"2G";else->"Band unknown"}
        val signal=if(Build.VERSION.SDK_INT>=28)runCatching{m.signalStrength?.level}.getOrNull() else null
        val name=runCatching{c.getSystemService(SubscriptionManager::class.java).getActiveSubscriptionInfo(slot)?.simSlotIndex}.getOrNull()
        val state=if(m.isNetworkRoaming)"Roaming" else "Home network"
        ("Data SIM "+(name?.plus(1)?:"")+" · "+m.networkOperatorName+" · "+band) to
            (state+" · Signal "+(signal?.let{"$it/4"}?:"—"))
    }.getOrDefault("Data SIM unavailable" to "Check Android phone permission")
    private var cpu=0L
    private var elapsed=0L
    @Synchronized fun load():String{
        val now=SystemClock.elapsedRealtime();val used=android.os.Process.getElapsedCpuTime()
        val text=if(elapsed==0L || now-elapsed<1000L)"Refresh to sample" else
            "DU CPU · "+((used-cpu)*100/(now-elapsed))+"% of one core"
        cpu=used;elapsed=now
        return text
    }
    fun battery(c:Context):String{
        val data=c.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val heat=data?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-999)?:-999
        val charge=c.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        return (if(heat> -999)"Battery ${heat/10f}°C" else "Temperature —")+" · "+if(charge==Int.MIN_VALUE || charge==0)"Current —" else "${charge/1000} mA net"
    }
}
