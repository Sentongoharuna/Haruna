package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.view.*
import kotlin.math.*

/** The recorder's measured peak envelope. Never create an additional microphone. */
internal class TakeLevels52{
    private val data=ArrayList<Pair<Long,Float>>()
    private var step=80L
    fun reset(){data.clear();step=80L}
    fun add(time:Long,peak:Double){
        val v=(1+log10(max(peak,.001))/3).toFloat().coerceIn(0f,1f)
        val prev=data.lastOrNull()
        if(prev!=null && time-prev.first<step)data[data.lastIndex]=prev.first to max(prev.second,v)
        else data.add(time to v)
        if(data.size>=4096){
            for(i in 0 until 2048)data[i]=data[2*i].first to max(data[2*i].second,data[2*i+1].second)
            data.subList(2048,4096).clear();step*=2
        }
    }
    fun save(c:Context,u:Uri){
        if(data.isEmpty())return
        c.duSharedPreferences("audio52",0).edit().putString(u.toString(),data.joinToString("|"){it.first.toString()+","+(it.second*100).roundToInt()}).apply()
    }
    companion object{
        fun read(c:Context,u:Uri):List<Pair<Long,Float>>{
            val meta=c.duSharedPreferences("interview27.takes",0).getString(u.toString(),null)
            val source=meta?.let{runCatching{org.json.JSONObject(it).getString("source")}.getOrNull()}?:u.toString()
            return c.duSharedPreferences("audio52",0).getString(source,"").orEmpty().split('|').mapNotNull{
                val ms=it.substringBefore(',').toLongOrNull()?:return@mapNotNull null
                val peak=it.substringAfter(',').toFloatOrNull()?:return@mapNotNull null
                ms to peak/100f
            }
        }
        fun strip(c:Context,data:List<Pair<Long,Float>>,duration:Long,seek:(Long)->Unit)=object:View(c){
            private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
            private var target=0L
            init{
                contentDescription="Recorded microphone peaks. Tap to play from a time."
                setOnClickListener{seek(target)}
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                if(e.actionMasked==MotionEvent.ACTION_UP)target=(duration*(e.x/width.coerceAtLeast(1))).toLong().coerceIn(0L,duration)
                return super.onTouchEvent(e)
            }
            override fun onDraw(canvas:Canvas){
                pen.color=0xffefad66.toInt();pen.strokeWidth=2f
                val y=height*.39f
                for((ms,peak)in data){
                    val x=width*ms.toFloat()/duration.coerceAtLeast(1)
                    canvas.drawLine(x,y-peak*y,x,y+peak*y,pen)
                }
                pen.textSize=height*.17f
                canvas.drawText("Peak envelope    0 – "+time47(duration),12f,height*.97f,pen)
            }
        }
    }
}
