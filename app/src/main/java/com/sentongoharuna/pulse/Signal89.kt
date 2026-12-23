package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.graphics.Canvas
import android.graphics.Paint
import android.net.*
import android.os.SystemClock
import android.view.*
import android.widget.ScrollView
import kotlin.math.*

/** Records only live media counters, without audio buffers, network identifiers or addresses. */
internal class Signal89(val a:Activity){
    private var session=""
    private val values=mutableListOf<Pair<Double,Double>>()
    private val seen=mutableMapOf<Network,String>()
    private var refreshed=0L
    private var observing=false
    private val manager=a.getSystemService(ConnectivityManager::class.java)
    private val callback=object:ConnectivityManager.NetworkCallback(){
        override fun onCapabilitiesChanged(n:Network,c:NetworkCapabilities){
            val net=when{
                !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)->null
                c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
                c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Mobile data"
                else->null
            }
            a.runOnUiThread{
                if(!observing)return@runOnUiThread
                if(net==null)seen.remove(n)else seen[n]=net
            }
        }
        override fun onLost(n:Network){a.runOnUiThread{seen.remove(n)}}
    }
    fun watch(){
        if(observing||!Island89.prefs(a).getBoolean("prepare89",true))return
        runCatching{
            manager?.registerNetworkCallback(NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),callback)
            observing=true
        }
    }
    fun release(){
        observing=false
        runCatching{manager?.unregisterNetworkCallback(callback)}
        seen.clear();values.clear()
    }
    private fun other(wifiOnly:Boolean)=seen.filterKeys{it!=manager?.activeNetwork}.values.firstOrNull{!wifiOnly||it=="Wi-Fi"}
    fun sample(id:String,ms:Double,loss:Double,wifiOnly:Boolean,cloud:Boolean){
        if(id!=session){values.clear();session=id}
        values.add(ms to loss)
        if(values.size>45)values.removeAt(0)
        if(cloud&&observing&&other(wifiOnly)!=null&&values.size>=3&&values.takeLast(3).all{it.first>.28||it.second>.055}){
            val now=SystemClock.elapsedRealtime()
            if(refreshed==0L||now-refreshed>60000){
                refreshed=now;Relay85.refresh(a,true)
                Pulse87.event(a,"Weak route · refreshed media options")
            }
        }
    }
    fun show(wifiOnly:Boolean,status:()->String){
        val d=Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val b=a.row76(true).apply{background=a.shape76(night76,line76,25);pad76(14,14)}
        val head=a.row76().apply{background=Island89.header(a)}
        head.add76(GuideArt87(a,"network"),56,58)
        head.add76(a.type76("Call connection",17,ice76,true),0,58,1f)
        head.add76(a.btn76("×"){d.dismiss()},44,44,0f,3)
        b.add76(head)
        val net=a.type76("",14,ice76).apply{pad76(6,8);maxLines=4};b.add76(net)
        val chart=object:View(a){
            val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
            override fun onDraw(g:Canvas){
                p.color=line76;p.strokeWidth=1f
                for(i in 1..4)g.drawLine(0f,i*height/4f,width.toFloat(),i*height/4f,p)
                val step=width/46f
                for((i,v) in values.withIndex()){
                    val x=(i+45-values.size+.5f)*step
                    p.color=sky76;p.strokeWidth=step*.54f
                    val h=(v.first/.6).toFloat().coerceIn(0f,1f)
                    if(v.first>=0)g.drawLine(x,height-2f,x,(1f-h)*(height-2),p)
                    p.color=warm76
                    if(v.second>=0)g.drawCircle(x,(1f-(v.second/.2).toFloat().coerceIn(0f,1f))*(height-8)+3f,step*.34f,p)
                }
            }
        }
        chart.contentDescription="Recent latency and packet loss"
        b.add76(chart,h=118)
        b.add76(a.type76("Bars   /   Delay up to 600 ms",13,sky76),h=28)
        b.add76(a.type76("Dots   /   Lost packets up to 20%",13,warm76),h=28)
        val read=a.type76("",14,ice76).apply{maxLines=14;pad76(5,8)};b.add76(read)
        b.add76(a.btn76("Check microphone and ringing"){Check88.open(a)},h=48)
        val tick=object:Runnable{
            override fun run(){
                if(!d.isShowing)return
                net.text="Active   ·   "+Pulse87.route(a)+"\nOther validated network   ·   "+(other(wifiOnly)?:"None reported")
                read.text=status();chart.invalidate();b.postDelayed(this,1100)
            }
        }
        d.setContentView(ScrollView(a).apply{addView(b)})
        d.setOnDismissListener{b.removeCallbacks(tick)}
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.show();d.window?.setLayout(minOf(a.dp76(492),(a.resources.displayMetrics.widthPixels*.95).toInt()),-2)
        tick.run()
    }
}
