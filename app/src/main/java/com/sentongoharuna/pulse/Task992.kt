package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.view.*
import android.widget.*

/** Only public task kinds and numeric progress. Never retain a filename or message. */
internal object Task992{
    private data class Task(val text:String,val until:Long)
    private val tasks=linkedMapOf<String,Task>()
    @Synchronized fun set(key:String,text:String?){
        if(text==null)tasks.remove(key)else tasks[key]=Task(text,SystemClock.elapsedRealtime()+if(key=="file")6000 else 30000)
    }
    @Synchronized fun line(c:Context):String?{
        if(!Glass992.current(c).on("progress"))return null
        val now=SystemClock.elapsedRealtime()
        val active=tasks.values.filter{it.until>now}
        if(active.isEmpty())return null
        return active[(now/3000%active.size).toInt()].text+if(active.size>1)"  +"+(active.size-1) else ""
    }
    fun badge(a:Activity,name:String)=TextView(a).apply{
        tag="du.task992"
        gravity=Gravity.CENTER;minHeight=a.px15(45);textSize=14f;isFocusable=true
        setOnClickListener{ThemeStudio992(a).show()}
        setOnLongClickListener{a.startActivity(IslandHub26.intent(a));true}
        val tick=object:Runnable{
            var last:Crystal992?=null
            override fun run(){
                if(!isAttachedToWindow||a.isFinishing||a.isDestroyed)return
                if(hasWindowFocus()){
                    val t=Glass992.current(a)
                    if(last!==t){
                        last=t
                        background=Glass992.face(a,t,"notices",selected=true);Glass992.type(this@apply,t)
                        visibility=if(t.on("short"))View.VISIBLE else View.GONE
                    }
                    val line=line(a)
                    val next=line?:"DU   /   $name     ·     "+t.label()+"    ›"
                    if(text!=next)text=next
                }
                postDelayed(this,850L)
            }
        }
        addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){post(tick)}
            override fun onViewDetachedFromWindow(v:View){removeCallbacks(tick)}
        })
    }
    private var pending:Triple<DevelopUgandaCameraPage,Int,Long>?=null
    fun request(page:DevelopUgandaCameraPage,action:Int){
        pending=Triple(page,action,SystemClock.elapsedRealtime()+12000)
    }
    fun consume(page:DevelopUgandaCameraPage):Int?{
        val job=pending?:return null
        if(job.first!=page)return null
        pending=null
        return job.second.takeIf{SystemClock.elapsedRealtime()<job.third}
    }
}
