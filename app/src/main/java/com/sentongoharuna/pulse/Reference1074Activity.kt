package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import android.widget.*

/** A usable date or attribution when the launcher has no calendar or browser. */
class Reference1074Activity:Activity(){
    companion object{
        const val LICENCE="https://creativecommons.org/licenses/by/4.0/"
        fun calendar(c:Context,time:Long,insert:Boolean=false):Intent{
            val open=if(insert)Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,time)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,time+3600000L)
            else Intent(Intent.ACTION_VIEW,Uri.parse("content://com.android.calendar/time/$time"))
            return if(open.resolveActivity(c.packageManager)!=null)open
            else Intent(c,Reference1074Activity::class.java).setAction(if(insert)"add1074" else "date1074").putExtra("when",time)
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;pad76(20,30);setBackgroundColor(night76)}
        setContentView(ScrollView(this).apply{setBackgroundColor(night76);addView(panel)})
        fun line(label:String,size:Float=16f)=TextView(this).apply{
            text=label;textSize=size;setTextColor(0xfff5f7ff.toInt());pad76(0,12);panel.addView(this)
        }
        fun button(label:String,run:()->Unit)=panel.addView(Button(this).apply{text=label;setOnClickListener{run()}})
        if(intent.action=="licence1074"){
            line("Fintraffic  /  digitraffic.fi",22f)
            line("AIS position data · CC BY 4.0\nDU filters positions and summarises movement. To reuse the data, give credit, link to the licence and indicate any changes.")
            line(LICENCE).setTextIsSelectable(true)
            button("Open licence in browser"){
                runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(LICENCE)))}.onFailure{
                    Toast.makeText(this,"No browser available. Select the link above to copy it.",Toast.LENGTH_LONG).show()
                }
            }
        }else{
            val at=intent.getLongExtra("when",System.currentTimeMillis())
            val chosen=java.util.Calendar.getInstance().apply{timeInMillis=at}
            val heading=line(Journal111.stamp(at,"EEEE, d MMMM yyyy"),22f)
            panel.addView(CalendarView(this).apply{
                this.date=at
                setOnDateChangeListener{_,y,m,d->chosen.set(y,m,d);heading.text=Journal111.stamp(chosen.timeInMillis,"EEEE, d MMMM yyyy")}
            })
            line("No calendar app available. You can share the selected date as an appointment draft.")
            val title=EditText(this).apply{hint="Appointment title";setTextColor(-1);setHintTextColor(0xffaab6cb.toInt())}
            panel.addView(title)
            button("Share draft"){
                val text=title.text.toString().trim()+"\n"+heading.text
                val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text)
                startActivity(Intent.createChooser(send,"Share appointment draft"))
            }
        }
        button("Done"){finish()}
    }
}
