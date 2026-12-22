package com.sentongoharuna.pulse

import android.os.SystemClock
import android.view.*
import android.widget.*
import org.json.*

internal class Recovery82{
    private var good=0
    fun next(healthy:Boolean):Boolean{
        good=if(healthy)good+1 else 0
        if(good<16)return false
        good=0;return true
    }
}

/** Server elapsed samples with monotonic interpolation. A reconnect pauses a guest's attendance clock. */
internal class RoomPanel82(private val a:IslandLanCallActivity,private val click:(String)->Unit){
    private var data=JSONObject()
    private var sampled=0L
    private var clock:TextView?=null
    private var bar:ProgressBar?=null
    private val durations=mutableMapOf<String,TextView>()
    private val memberRows=mutableMapOf<String,JSONObject>()
    val index get()=data.optInt("topic")
    val running get()=data.optBoolean("running82")
    val vote get()=data.optString("minutes")
    val approved get()=data.optBoolean("approved")
    val agreed get()=data.optInt("permits")
    val host get()=data.optString("host")
    private val self get()=a.ownHandle()
    private val topics get()=data.optJSONArray("topics") ?: JSONArray()
    fun moderator(h:String)=memberRows[h]?.optBoolean("moderator")==true
    fun manages()=host==self || moderator(self)
    fun signed()=memberRows[self]?.optBoolean("consent")==true
    fun receive(e:JSONObject){
        sampled=SystemClock.elapsedRealtime();data=e
        memberRows.clear()
        val people=e.optJSONArray("members") ?:return
        for(i in 0 until people.length()){
            val p=people.getJSONObject(i);memberRows[p.getString("name")]=p
        }
    }
    fun clear(){receive(JSONObject());resetViews()}
    fun resetViews(){clock=null;bar=null;durations.clear()}
    fun duration(name:String):Long{
        val p=memberRows[name] ?:return 0L
        return p.optLong("attended")+if(p.optBoolean("online"))SystemClock.elapsedRealtime()-sampled else 0L
    }
    fun bind(name:String,v:TextView){durations[name]=v}
    fun tick(){
        for((h,v) in durations)v.text=Reports81.duration(duration(h))
        val t=topics.optJSONObject(index) ?:return
        val goal=t.getInt("minutes")*60000L
        val elapsed=data.optLong("elapsed82")+if(running)SystemClock.elapsedRealtime()-sampled else 0L
        val left=goal-elapsed
        clock?.text=(if(left<0)"Over   " else if(running)"Left   " else "Paused   ")+Reports81.duration(kotlin.math.abs(left))
        clock?.setTextColor(if(left<0)warm76 else mint76)
        bar?.progress=(elapsed*1000L/goal).coerceIn(0,1000).toInt()
    }
    private fun label(t:String,size:Int=14,col:Int=hint76)=a.type76(t,size,col,true).apply{pad76(5,3);maxLines=3}
    private fun btn(id:String,text:String,main:Boolean=false)=a.btn76(text){click(id)}.apply{
        tag="du79_"+id;textSize=13f;pad76(4,1);maxLines=2
        if(main){background=a.shape76(mint76,0,13);setTextColor(night76)}
    }
    private fun actions(target:LinearLayout,vararg children:View){
        val row=a.row76()
        for(v in children)row.add76(v,0,44,1f,2)
        target.add76(row)
    }
    fun draw(target:LinearLayout){
        val t=topics.optJSONObject(index)
        if(t!=null){
            val card=a.row76(true).apply{background=a.shape76(0xff0d2932.toInt(),0xff285466.toInt(),14);pad76(6,5)}
            val top=a.row76()
            top.add76(label("TOPIC  "+(index+1)+" / "+topics.length(),12,sky76),0,27,1f)
            top.add76(label(t.getInt("minutes").toString()+" min",13,ice76),-2,27)
            card.add76(top)
            card.add76(label(t.getString("label"),17,ice76))
            clock=label("",17,mint76).also{card.add76(it)}
            bar=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
                max=1000;progressTintList=android.content.res.ColorStateList.valueOf(mint76)
                card.add76(this,h=10,m=3)
            }
            if(manages()){
                val start=btn(if(running)"timer/pause" else "timer/start",if(running)"Pause" else "Start",true)
                actions(card,btn("timer/previous","Previous").apply{isEnabled=index>0;alpha=if(isEnabled)1f else .45f},start,
                    btn("timer/next","Next").apply{isEnabled=index+1<topics.length();alpha=if(isEnabled)1f else .45f})
            }
            target.add76(card,m=2)
        }
        target.add76(label("PRIVATE MINUTES",12,sky76))
        if(vote.isBlank()){
            if(host==self)actions(target,btn("minuteAsk","Request consent"))
            else target.add76(label("The host can request typed notes.",13))
        }else{
            target.add76(label("$agreed of "+memberRows.size+" agreed",14,if(approved)mint76 else warm76))
            val stop=btn("minuteStop","Withdraw")
            if(approved && host==self)actions(target,btn("minuteWrite","Write & save",true),stop)
            else if(!signed())actions(target,btn("minuteReview","Review",true),stop)
            else actions(target,stop)
        }
        if(t!=null && manages())actions(target,btn("timer/reset","Reset timer"))
        if(t!=null && index+1<topics.length())target.add76(label("Next   ·   "+topics.getJSONObject(index+1).getString("label"),13))
        target.add76(label("TIME IN MEETING",12,sky76))
        for(h in memberRows.keys){
            val row=a.row76()
            row.add76(label("@"+h,14,ice76),0,32,1f)
            if(h==host || moderator(h))row.add76(label(if(h==host)"Host" else "Moderator",12,sky76),-2,32)
            val value=label("",14,mint76);bind(h,value);row.add76(value,-2,32);target.add76(row)
        }
        tick()
    }
}
