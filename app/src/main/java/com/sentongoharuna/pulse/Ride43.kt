package com.sentongoharuna.pulse

import android.app.Activity
import android.hardware.*
import android.os.SystemClock
import kotlin.math.*

/** Relative gyro correction with a soft return to centre. No sensor data leaves the device. */
internal class Ride43(private val a:Activity,private val page:Cam19):SensorEventListener {
    private val mgr=requireNotNull(a.getSystemService(SensorManager::class.java))
    private var enabled=emptySet<Int>()
    private var start=0L
    private var last=0L
    private var gravity=0f
    private var shiftX=0f
    private var shiftY=0f
    private var skew=.01f
    private var dir=0
    private var roll=0f
    private var pan=0f
    private var pitch=0f
    private var mode13=0
    private var decimate=20000L
    private var samples=ArrayList<FloatArray>()
    fun begin(){
        stop()
        enabled=Studio41.options(a,page)
        mode13=if(page.name=="MAIN")Main13.mode(a) else 0
        pitch=0f
        if(mode13>0&&sensorSkew()==null)enabled=enabled-55
        samples=ArrayList();start=SystemClock.elapsedRealtimeNanos()
        gravity=0f;shiftX=0f;shiftY=0f;roll=0f;pan=0f;last=0;decimate=20000L
        if(!enabled.any{it in 50..52 || it==54 || it==55})return
        dir=a.windowManager.defaultDisplay.rotation
        val sensor=a.exposureEngine()
        skew=(sensor?.skew43 ?: .01f).coerceIn(.001f,.04f)
        mgr.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let{mgr.registerListener(this,it,14000)}
        if(54 in enabled)mgr.getDefaultSensor(Sensor.TYPE_GRAVITY)?.let{mgr.registerListener(this,it,50000)}
    }
    private fun sensorSkew()=a.exposureEngine()?.skew43?.takeIf{it>0f}
    fun stop(){mgr.unregisterListener(this)}
    fun finish():List<FloatArray>{stop();return samples}
    override fun onAccuracyChanged(s:Sensor?,n:Int){}
    override fun onSensorChanged(e:SensorEvent){
        if(a.isDestroyed || a.isFinishing){stop();return}
        val x=when(dir){1->-e.values[1];2->-e.values[0];3->e.values[1];else->e.values[0]}
        val y=when(dir){1->e.values[0];2->-e.values[1];3->-e.values[0];else->e.values[1]}
        if(e.sensor.type==Sensor.TYPE_GRAVITY){
            val tilt=if(abs(y)>6f)atan2(x,y).coerceIn(-.037f,.037f) else 0f
            gravity+=.14f*(tilt-gravity)
            if(gyro())return
        }
        val dt=((e.timestamp-last)/1e9f).coerceIn(0f,.045f)
        last=e.timestamp
        val gyro=e.sensor.type==Sensor.TYPE_GYROSCOPE
        pan+=.125f*((if(gyro)y else 0f)-pan)
        pitch+=.125f*((if(gyro)x else 0f)-pitch)
        val damp=when {
            mode13==5->.90f
            mode13==8->.94f
            mode13==9 && max(abs(pitch),abs(pan))<.055f->.93f
            51 in enabled->.65f;52 in enabled->.79f;else->.88f}
        val strength=if(56 in enabled && abs(pan)>.24f).2f else 1f
        val active=enabled.any{it in 50..52}
        if(gyro && active){
            shiftX=((shiftX+y*dt*.71f*strength)*damp).coerceIn(-.022f,.022f)
            val vertical=when{
                mode13>0&&56 in enabled&&abs(pitch)>.22f->.12f
                mode13==5->.94f
                mode13==4||mode13==9->.77f
                else->.56f
            }
            shiftY=((shiftY+x*dt*vertical)*damp).coerceIn(-.018f,.018f)
            roll=((roll+e.values[2]*dt)*damp).coerceIn(-.021f,.021f)
        }
        val us=(e.timestamp-start)/1000
        if(us<0 || samples.lastOrNull()?.let{us-it[0]<decimate}==true)return
        if(samples.size>=48000){
            val old=samples;samples=ArrayList(24000)
            for(i in old.indices step 2)samples.add(old[i])
            decimate*=2
        }
        val measured=if(mode13>0&&55 in enabled)sensorSkew()?.coerceAtMost(.04f)?:0f else skew
        val shear=if(gyro && 55 in enabled)(y*measured*.68f).coerceIn(-.018f,.018f) else 0f
        samples.add(floatArrayOf(us.toFloat(),shiftX,shiftY,(roll+gravity).coerceIn(-.04f,.04f),shear))
    }
    private fun gyro()=mgr.getDefaultSensor(Sensor.TYPE_GYROSCOPE)!=null
    companion object {
        /** Keep only the last recording per viewfinder. Never apply a later ride to older footage. */
        private val recent=java.util.concurrent.ConcurrentHashMap<Cam19,Pair<String,List<FloatArray>>>()
        fun keep(p:Cam19,uri:String,data:List<FloatArray>){recent[p]=uri to data}
        fun read(p:Cam19,uri:String)=recent[p]?.takeIf{it.first==uri}?.second.orEmpty()
        fun at(data:List<FloatArray>,us:Long):FloatArray{
            val out=FloatArray(4)
            if(data.isEmpty())return out
            var l=0;var h=data.lastIndex
            while(l<h){val i=(l+h)/2;if(data[i][0]<us)l=i+1 else h=i}
            val b=data[l];val a=data[max(0,l-1)]
            val f=((us-a[0])/max(1f,b[0]-a[0])).coerceIn(0f,1f)
            for(i in 0..3)out[i]=a[i+1]+(b[i+1]-a[i+1])*f
            return out
        }
    }
}
