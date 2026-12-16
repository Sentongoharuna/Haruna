package com.sentongoharuna.pulse

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.location.*
import android.net.*
import android.net.wifi.WifiManager
import android.os.*
import android.provider.CalendarContract
import android.telephony.TelephonyManager
import android.view.View
import android.widget.*
import java.util.*
import java.util.concurrent.Executors
import kotlin.math.*

internal class Graph26(c:Context,val tint:Int):View(c){
    val samples=Array(2){ArrayDeque<Float>()}
    val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=2f*resources.displayMetrics.density;style=Paint.Style.STROKE}
    fun add(x:Float,y:Float=0f){
        for(i in 0..1){if(samples[i].size>=48)samples[i].removeFirst();samples[i].addLast(if(i==0)x else y)}
        invalidate()
    }
    override fun onDraw(c:Canvas){
        val w=width.toFloat();val h=height.toFloat()-6
        pen.color=0x385a8199
        for(i in 0..4)c.drawLine(0f,3+h*i/4,w,3+h*i/4,pen)
        val max=maxOf(1f,samples[0].maxOrNull() ?: 0f,samples[1].maxOrNull() ?: 0f)
        for(i in 0..1){
            pen.color=if(i==0)tint else 0xff7abfff.toInt()
            val path=Path()
            samples[i].forEachIndexed{k,v->
                val x=w*(48-samples[i].size+k)/47
                val y=3+h*(1-v/max)
                if(k==0)path.moveTo(x,y) else path.lineTo(x,y)
            }
            c.drawPath(path,pen)
        }
    }
}

@SuppressLint("MissingPermission")
internal class IslandSignals26(val hub:IslandHub26):LocationListener{
    val a=hub.a
    val worker=Executors.newSingleThreadExecutor()
    val weather=WeatherRepository()
    var last=SignalLights.read(a)
    val power get()=last.power
    var down=-1f
    var up=-1f
    private var rx=-1L
    private var tx=-1L
    private var stamp=0L
    private val start=SystemClock.elapsedRealtime()
    private val battery=a.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val initial=battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
    private val initialPct=last.percent
    private val loc=a.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    var fix:Location?=null
    private var dead=false
    fun has(p:String)=a.checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED
    fun request(vararg p:String){runCatching{a.requestPermissions(arrayOf(*p),2626)}.onFailure{hub.info("Choose permissions in Android settings")}}
    fun sample(){
        val now=SystemClock.elapsedRealtime()
        last=SignalLights.read(a)
        val newRx=TrafficStats.getTotalRxBytes()
        val newTx=TrafficStats.getTotalTxBytes()
        if(now>stamp && rx>=0 && tx>=0 && newRx>=rx && newTx>=tx){
            down=(newRx-rx)*.008f/(now-stamp)
            up=(newTx-tx)*.008f/(now-stamp)
        }
        rx=newRx;tx=newTx;stamp=now
    }
    fun speedLabel()=if(down<0)"Measuring data traffic…" else String.format(Locale.US,"↓ %.2f    ↑ %.2f Mbps",down,up)
    fun ram():String{
        val value=ActivityManager.MemoryInfo()
        (a.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(value)
        return String.format(Locale.US,"%.1f / %.1f GB RAM used",(value.totalMem-value.availMem)/1e9,value.totalMem/1e9)
    }
    fun charge():String{
        val current=battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val ma=if(current!=Int.MIN_VALUE && current!=0)"   ·   "+abs(current/1000)+" mA" else ""
        val estimate=if(Build.VERSION.SDK_INT>=28)runCatching{battery.computeChargeTimeRemaining()}.getOrDefault(-1L) else -1L
        val eta=if(estimate>0) "\nAbout "+ceil(estimate/60000.0).toInt()+" min to full" else ""
        val now=battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val hours=(SystemClock.elapsedRealtime()-start)/3600000.0
        val rate=when{
            last.charging==true->"Charging"
            hours<1.0/60->"Measuring drain for 1 min"
            initial>0 && now in 1 until initial->String.format(Locale.US,"%.0f mAh/h used",(initial-now)/1000.0/hours)
            initialPct!=null && last.percent!=null && initialPct>last.percent!!->String.format(Locale.US,"%.1f%% per hour",(initialPct-last.percent!!)/hours)
            else->"Waiting for a battery change"
        }
        return power+ma+eta+"\n"+rate
    }
    fun link():Pair<String,Int>{
        val cm=a.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val nc=cm.getNetworkCapabilities(cm.activeNetwork) ?:return "Offline" to -1
        val online=if(nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))"" else "   ·   Internet unverified"
        return runCatching{
            when{
                nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->{
                    val wifi=a.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                    val w=wifi.connectionInfo
                    val rssi=w.rssi
                    if(rssi !in -126..-1)"Wi-Fi$online" to -1 else{
                        val percent=WifiManager.calculateSignalLevel(rssi,101)
                        val quality=when{percent>=75->"Excellent";percent>=50->"Good";percent>=25->"Fair";else->"Weak"}
                        ("Wi-Fi  ·  "+quality+"  /  "+rssi+" dBm"+(if(w.linkSpeed>0)"\nLink  "+w.linkSpeed+" Mbps" else "")+online) to percent
                    }
                }
                nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->{
                    val phone=a.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                    val v=if(Build.VERSION.SDK_INT>=28)phone.signalStrength?.level else null
                    ("Mobile  ·  "+(v?.let{"$it/4"} ?: "signal unavailable")+online) to ((v ?: -1)*25)
                }
                nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN$online" to -1
                else->"Connected$online" to -1
            }
        }.getOrDefault("Network connected · strength unavailable" to -1)
    }
    fun locate(){
        if(!has(Manifest.permission.ACCESS_COARSE_LOCATION) && !has(Manifest.permission.ACCESS_FINE_LOCATION)){
            request(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        var ok=false
        for(p in listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER)){
            runCatching{if(loc?.isProviderEnabled(p)==true){
                loc.requestLocationUpdates(p,2000,1f,this,Looper.getMainLooper());ok=true
            }}
        }
        if(!ok)hub.info("Enable location on your phone")
    }
    fun stopLocation(){runCatching{loc?.removeUpdates(this)};fix=null}
    override fun onLocationChanged(location:Location){if(!dead)fix=location}
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    override fun onProviderEnabled(provider:String){}
    override fun onProviderDisabled(provider:String){}
    fun movement():String{
        val pos=fix ?:return "Tap Start GPS for speed and altitude"
        val km=if(pos.hasSpeed())String.format(Locale.US,"%.1f km/h",pos.speed*3.6) else "Speed pending"
        val alt=if(pos.hasAltitude())String.format(Locale.US,"%.0f m altitude",pos.altitude) else "Altitude pending"
        return km+"    /    "+alt+"\n"+IslandAlerts.age(pos.time)
    }
    fun close(){dead=true;stopLocation();worker.shutdownNow();weather.close()}
}

internal fun IslandHub26.signals26(){
    val box=card("01   Network activity",0)
    val read=line(box)
    val graph=Graph26(a,skin.accent)
    box.addView(graph,-1,dp(60))
    val link=line(box)
    val strength=Graph26(a,skin.accent)
    box.addView(strength,-1,dp(42))
    val phone=card("02   Battery and memory",1)
    val charge=line(phone)
    val ram=line(phone)
    every{
        read.text=devices.speedLabel()
        if(devices.down>=0)graph.add(devices.down,devices.up)
        val pair=devices.link()
        link.text=pair.first
        if(pair.second>=0)strength.add(pair.second.toFloat())
        strength.visibility=if(pair.second>=0)View.VISIBLE else View.GONE
        charge.text=devices.charge()
        ram.text=devices.ram()+"\n"+devices.last.space+" free   /   "+devices.last.thermal
    }
    val loc=card("03   Movement and weather",0)
    val fix=line(loc)
    val weather=line(loc,"Weather off")
    val r=row(loc)
    key(r,"Start GPS","gps"){devices.locate()}
    key(r,"Stop GPS","stopGps"){devices.stopLocation()}
    key(row(loc),"Get local weather","weather"){
        val pos=devices.fix
        if(pos==null)info("Start GPS and wait for a fix") else{
            weather.text="Updating…"
            devices.weather.refresh(round(pos.latitude*100)/100,round(pos.longitude*100)/100){
                a.runOnUiThread{if(active)weather.text=devices.weather.latest.label() ?: "Weather unavailable"}
            }
        }
    }
    line(loc,"Weather sends a rounded location to Open-Meteo. GPS stops when you leave Signals.",12)
    every{fix.text=devices.movement()}
    end{devices.stopLocation()}
    bluetooth26(card("04   Bluetooth audio",1))
}

@SuppressLint("MissingPermission")
private fun IslandHub26.bluetooth26(box:LinearLayout){
    val prompt=line(box,"Headphones, speakers and battery status")
    val group=stack();box.addView(group)
    val adapter=(a.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    val proxies=mutableMapOf<Int,BluetoothProfile>()
    val known=mutableSetOf<String>()
    val links=mutableSetOf<BluetoothGatt>()
    val token=epoch
    val battery=UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    val service=UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    fun add(device:BluetoothDevice){
        if(!known.add(device.address))return
        prompt.text="Connected audio devices"
        val value=line(group,(device.name ?: "Audio device")+"   ·   Connected")
        key(row(group),"Read battery","bt"+known.size){
            val name=device.name ?: "Headset"
            value.text=name+"   ·   Reading…"
            fun done(g:BluetoothGatt,result:String){
                a.runOnUiThread{
                    if(links.remove(g)){
                        runCatching{g.close()}
                        if(active && epoch==token)value.text=name+"   ·   "+result
                    }
                }
            }
            val cb=object:BluetoothGattCallback(){
                override fun onConnectionStateChange(g:BluetoothGatt,status:Int,state:Int){
                    if(state!=BluetoothProfile.STATE_CONNECTED || !runCatching{g.discoverServices()}.getOrDefault(false))
                        done(g,"Battery unavailable")
                }
                override fun onServicesDiscovered(g:BluetoothGatt,status:Int){
                    val characteristic=g.getService(service)?.getCharacteristic(battery)
                    if(characteristic==null || !runCatching{g.readCharacteristic(characteristic)}.getOrDefault(false))done(g,"Battery unavailable")
                }
                override fun onCharacteristicRead(g:BluetoothGatt,c:BluetoothGattCharacteristic,status:Int){
                    val n=c.value?.firstOrNull()?.toInt()
                    done(g,if(status==0 && n!=null && n in 0..100)"$n%" else "Battery unavailable")
                }
            }
            val g=runCatching{device.connectGatt(a,false,cb,BluetoothDevice.TRANSPORT_LE)}.getOrNull()
            if(g==null)value.text=name+"   ·   Battery unavailable"
            else{links.add(g);value.postDelayed({done(g,"Battery unavailable")},9000)}
        }
    }
    val listener=object:BluetoothProfile.ServiceListener{
        override fun onServiceConnected(id:Int,profile:BluetoothProfile){
            if(epoch!=token || !active){runCatching{adapter?.closeProfileProxy(id,profile)};return}
            proxies[id]=profile
            runCatching{profile.connectedDevices.forEach{add(it)}}
            if(known.isEmpty())prompt.text="No connected audio devices"
        }
        override fun onServiceDisconnected(id:Int){proxies.remove(id)}
    }
    key(row(box),"Check connected devices","bluetooth"){
        if(Build.VERSION.SDK_INT>=31 && !devices.has(Manifest.permission.BLUETOOTH_CONNECT)){
            devices.request(Manifest.permission.BLUETOOTH_CONNECT)
        }else if(adapter==null || !adapter.isEnabled)prompt.text="Bluetooth unavailable or off"
        else{
            group.removeAllViews();known.clear()
            prompt.text="Checking Bluetooth…"
            for(id in listOf(BluetoothProfile.A2DP,BluetoothProfile.HEADSET)){
                proxies.remove(id)?.let{adapter.closeProfileProxy(id,it)}
                runCatching{adapter.getProfileProxy(a,listener,id)}
            }
        }
    }
    end{
        for((id,proxy) in proxies.toMap())runCatching{adapter?.closeProfileProxy(id,proxy)}
        for(g in links.toList())runCatching{g.close()}
        links.clear()
    }
}

internal fun IslandHub26.meeting26(box:LinearLayout){
    val label=line(box,"Show the next appointment and time remaining.")
    var time:Long?=null
    var title=""
    val token=epoch
    fun query(){
        if(!devices.has(Manifest.permission.READ_CALENDAR)){devices.request(Manifest.permission.READ_CALENDAR);return}
        secure()
        val now=System.currentTimeMillis()
        devices.worker.execute{
            val item=runCatching{
                CalendarContract.Instances.query(a.contentResolver,arrayOf("title","begin"),now,now+7*86400000L)?.use{
                    while(it.moveToNext())if(it.getLong(1)>now)return@use it.getString(0).orEmpty() to it.getLong(1)
                    null
                }
            }.getOrNull()
            a.runOnUiThread{
                if(active && epoch==token){
                    title=item?.first?.ifBlank{"Appointment"} ?: ""
                    time=item?.second
                    if(time==null)label.text="No upcoming appointment found this week"
                }
            }
        }
    }
    key(row(box),"Check calendar","calendar"){query()}
    every{time?.let{
        val secs=(it-System.currentTimeMillis())/1000L
        label.text=title+"\n"+if(secs>0)String.format(Locale.US,"%dh  %02dm  %02ds",secs/3600,secs/60%60,secs%60) else "Starting now"
    }}
}
