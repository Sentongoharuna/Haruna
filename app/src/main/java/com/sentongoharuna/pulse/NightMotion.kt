package com.sentongoharuna.pulse

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.hardware.camera2.CaptureResult as F
import kotlin.math.abs
import kotlin.math.sqrt

/** Only active in Night motion preview. Sensor callbacks never touch Camera2. */
internal class PanSample(c:Context):SensorEventListener {
    private val manager=c.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private var listening=false
    private var speed=0f
    private var time=0L
    fun watch(on:Boolean){
        if(listening==on)return
        if(on){
            val gyro=manager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?:return
            listening=runCatching{manager?.registerListener(this,gyro,SensorManager.SENSOR_DELAY_UI)==true}.getOrDefault(false)
        }else{
            listening=false;manager?.unregisterListener(this);speed=0f;time=0L
        }
    }
    override fun onSensorChanged(e:SensorEvent){
        if(!listening || e.values.size<3)return
        val (a,b,c)=e.values
        val rate=sqrt(a*a+b*b+c*c)
        if(!rate.isFinite())return
        speed=if(e.timestamp-time in 1L..350_000_000L) .55f*speed+.45f*rate else rate
        time=e.timestamp
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    fun target()=targetNs(if(listening && SystemClock.elapsedRealtimeNanos()-time in 0L..350_000_000L)speed else null)
    companion object {
        fun targetNs(rate:Float?)=when{
            rate==null || !rate.isFinite() || rate<.16f->10_000_000L
            rate<.55f->6_250_000L
            else->4_000_000L
        }
    }
}

/** AF geometry is based on the current target. Do not continually restart
 * a scan on detector jitter, or keep the old lock after a large distance change. */
internal class TrackingWindow {
    private var lastX=0f
    private var lastY=0f
    private var area=0f
    private var target:Any?=null
    private var lens:String?=null
    private var owner:Any?=null
    fun remember(x:Float,y:Float,size:Float,identity:Any?,optics:String?,session:Any){
        lastX=x;lastY=y;area=size;target=identity;lens=optics;owner=session
    }
    fun due(x:Float,y:Float,size:Float,identity:Any?,optics:String?,session:Any,
            elapsed:Long,interval:Long,focused:Boolean,scanning:Boolean):Boolean {
        if(!x.isFinite() || !y.isFinite() || !size.isFinite() || size<=0)return false
        if(area<=0f || session!==owner || identity!=target || lens!=optics)return true
        val change=maxOf(abs(x-lastX),abs(y-lastY))
        val ratio=size/area
        if(scanning && elapsed<650 && change<.12f)return false
        val moved=change>.075f || ratio !in .68f..1.45f
        val quiet=change<.025f && ratio in .85f..1.18f
        return elapsed>=when {
            moved && interval<1200 -> maxOf(240L,interval/2)
            focused && quiet -> maxOf(1550L,interval)
            else -> interval
        }
    }
    companion object{
        fun radius(area:Float)=if(area.isFinite())(.78f*sqrt(area.coerceAtLeast(0f))).coerceIn(.085f,.23f) else .16f
        fun focused(state:Int?)=state==F.CONTROL_AF_STATE_FOCUSED_LOCKED || state==F.CONTROL_AF_STATE_PASSIVE_FOCUSED
    }
}
