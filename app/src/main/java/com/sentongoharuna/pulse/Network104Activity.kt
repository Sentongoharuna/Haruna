package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.TrafficStats
import android.os.*
import android.view.*
import android.widget.*

/** Device counters only. No external test download, account or location access. */
class Network104Activity:Activity(){
    private val handler=Handler(Looper.getMainLooper())
    private lateinit var title:TextView
    private lateinit var rates:TextView
    private lateinit var detail:TextView
    private lateinit var chart:TrafficTrace104
    private lateinit var stats:TextView
    private var session=TrafficWindow104()
    private var paused=false
    private fun resetReadings(){
        chart.clear()
        session=TrafficWindow104()
        stats.text="Collecting current session…"
        previous=null
    }
    private var previous:LongArray?=null
    private fun line(t:String,size:Int,color:Int)=type76(t,size,color).apply{maxLines=10;pad76(4,6)}
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val col=row76(true).apply{pad76(15,12);setBackgroundColor(night76)}
        setContentView(ScrollView(this).apply{addView(col)})
        window.setLayout(minOf(resources.displayMetrics.widthPixels-dp76(20),dp76(410)),WindowManager.LayoutParams.WRAP_CONTENT)
        col.add76(type76("DU    /    INTERNET",12,hint76,true).apply{pad76(4)})
        title=line("",20,mint76);col.add76(title)
        rates=line("",15,ice76);col.add76(rates)
        chart=TrafficTrace104(this)
        col.add76(chart,h=102)
        col.add76(line("Mint ↓ received    ·    Blue ↑ sent    ·    Last 30 s",12,hint76))
        stats=line("",13,ice76)
        col.add76(stats)
        stats.visibility=if(Rings104.read(this).details)View.VISIBLE else View.GONE
        val tools=row76()
        lateinit var pause:TextView
        pause=btn76("Pause"){
            paused=!paused
            pause.text=if(paused)"Resume" else "Pause"
            if(paused){handler.removeCallbacks(tick);rates.text="Paused   ·   Last sample held"}
            else{resetReadings();tick.run()}
        }
        tools.add76(pause,0,44,1f,2)
        tools.add76(btn76("Reset"){resetReadings();if(paused)stats.text="Reset   ·   Resume to sample"},0,44,1f,2)
        col.add76(tools)
        detail=line("",14,ice76);col.add76(detail)
        val actions=row76()
        actions.add76(btn76("Network settings"){
            runCatching{startActivity(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS))}
                .onFailure{Toast.makeText(this,"Open network settings on this device",Toast.LENGTH_SHORT).show()}
        },0,46,1.4f,2)
        actions.add76(btn76("Close"){finish()},0,46,1f,2)
        col.add76(actions)
        col.add76(line("The graph measures all device traffic while this window is visible. Link estimates describe the connection. They do not measure internet speed.",13,hint76))
        col.add76(line("Ring guide",15,ice76))
        listOf(0xff59f5ba.toInt() to "Android verified internet access",
            0xffc2a2ff.toInt() to "Metered connection",
            0xffffc766.toInt() to "Sign-in, restricted, saved data or ringing",
            0xff6bc7ff.toInt() to "Call activity, demo or feed syncing",
            0xffff737e.toInt() to "Offline or flagged Monitor alert",
            0xffc2d0db.toInt() to "Connection unknown").forEach{(color,t)->col.add76(line("●   $t",13,color))}
    }
    override fun onStart(){
        super.onStart()
        if(!paused){resetReadings();tick.run()}
        Signal104.changed(applicationContext)
    }
    override fun onStop(){
        handler.removeCallbacks(tick)
        super.onStop()
    }
    private val tick=object:Runnable{
        override fun run(){
            if(Load104.busy()){
                rates.text="Live readings paused for recording"
                if(previous!=null)resetReadings()
                stats.text=""
                handler.postDelayed(this,3000)
                return
            }
            val link=Link104.read(this@Network104Activity)
            title.setTextColor(link.light().second)
            title.text="●   ${link.route}   /   ${link.status}"
            val a=previous
            val b=longArrayOf(SystemClock.elapsedRealtime(),TrafficStats.getTotalRxBytes(),TrafficStats.getTotalTxBytes(),link.handle)
            if(a==null || a[3]!=b[3]){
                resetReadings()
                rates.text="Sampling device traffic…"
            }else{
                val rx=Link104.rate(a[1],b[1],b[0]-a[0])
                val tx=Link104.rate(a[2],b[2],b[0]-a[0])
                if(rx!=null && tx!=null){
                    rates.text="↓  "+Link104.volume(rx)+"/s      ↑  "+Link104.volume(tx)+"/s"
                    chart.push(rx,tx)
                    session.accept(b[1]-a[1],b[2]-a[2],b[0]-a[0])
                    fun pair(down:Long,up:Long)="↓ "+Link104.volume(down)+"/s     ↑ "+Link104.volume(up)+"/s"
                    stats.text="Session  ·  ${session.elapsed/1000}s  ·  ${Link104.volume(session.total)} combined\n"+
                        "Average   "+pair(session.meanIn,session.meanOut)+"\nPeak         "+pair(session.peakIn,session.peakOut)
                }else{
                    resetReadings()
                    stats.text=""
                    rates.text="Traffic counters unavailable"
                }
            }
            previous=b
            val stamp=java.text.SimpleDateFormat("HH:mm:ss",java.util.Locale.US).format(java.util.Date())
            detail.text=Readings104.advise(link)+"\n${link.billing}   ·   ${link.policy}\n${link.signal}   ·   $stamp\n\nLink estimates\n↓  ${link.down}     ↑  ${link.up}\n\nAll interfaces since boot\n↓  ${Link104.volume(b[1])}     ↑  ${Link104.volume(b[2])}"
            handler.postDelayed(this,1000)
        }
    }
}

private class TrafficTrace104(c:Context):View(c){
    private val points=ArrayDeque<LongArray>()
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    fun clear(){points.clear();invalidate()}
    fun push(rx:Long,tx:Long){
        if(points.size==30)points.removeFirst()
        points.addLast(longArrayOf(rx,tx))
        invalidate()
    }
    override fun onDraw(cv:Canvas){
        val w=width.toFloat()
        val h=height.toFloat()
        pen.color=slate76
        cv.drawRoundRect(0f,0f,w,h,24f,24f,pen)
        pen.color=line76;pen.strokeWidth=1f
        for(j in 1..4)cv.drawLine(0f,j*h/5,w,j*h/5,pen)
        val peak=points.maxOfOrNull{maxOf(it[0],it[1])}?.coerceAtLeast(1)?:1
        pen.strokeWidth=resources.displayMetrics.density*2f
        for(i in 0..1){
            pen.color=if(i==0)mint76 else sky76
            var lastX=0f;var lastY=0f
            points.forEachIndexed{j,p->
                val x=(30-points.size+j)*(w-24)/29+12f
                val y=h-12f-(h-24f)*p[i]/peak
                if(j>0)cv.drawLine(lastX,lastY,x,y,pen)
                lastX=x;lastY=y
            }
            if(points.isNotEmpty())cv.drawCircle(lastX,lastY,pen.strokeWidth,pen)
        }
    }
}
