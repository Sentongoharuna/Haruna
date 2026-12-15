package com.sentongoharuna.pulse

import android.content.Context
import android.hardware.*
import android.net.Uri
import android.os.SystemClock
import org.json.JSONArray
import kotlin.math.*

internal class StudioRoll19(val c:Context):SensorEventListener{
    private val manager=requireNotNull(c.getSystemService(SensorManager::class.java))
    private var since=0L
    private val data=JSONArray()
    private var filtered=0.0
    fun start(p:Cam19){
        end(null)
        if(!Studio19.on(c,p,22))return
        since=SystemClock.elapsedRealtime();filtered=0.0
        manager.getDefaultSensor(Sensor.TYPE_GRAVITY)?.let{manager.registerListener(this,it,SensorManager.SENSOR_DELAY_UI)}
    }
    override fun onAccuracyChanged(s:Sensor?,a:Int){}
    override fun onSensorChanged(e:SensorEvent){
        val t=(SystemClock.elapsedRealtime()-since)/100
        if(t<data.length() || since==0L)return
        val x=e.values[0].toDouble();val y=e.values[1].toDouble()
        if(hypot(x,y)<3)return
        val angle=atan2(x,y)*180/PI
        val delta=(angle-round(angle/90)*90).coerceIn(-25.0,25.0)
        filtered=if(data.length()==0)delta else .65*filtered+.35*delta
        while(data.length()<=t)data.put((filtered*10).roundToInt())
    }
    fun end(u:Uri?){
        manager.unregisterListener(this);since=0L
        if(u!=null && data.length()>0)prefs(c).edit().putString(u.toString(),data.toString()).apply()
        while(data.length()>0)data.remove(data.length()-1)
    }
    companion object{
        private fun prefs(c:Context)=c.duSharedPreferences("studio19.roll",Context.MODE_PRIVATE)
        fun load(c:Context,u:Uri):List<Pair<Long,Double>>{
            val data=JSONArray(prefs(c).getString(u.toString(),"[]"))
            return List(data.length()){it*100L to data.getInt(it)/10.0}
        }
    }
}
