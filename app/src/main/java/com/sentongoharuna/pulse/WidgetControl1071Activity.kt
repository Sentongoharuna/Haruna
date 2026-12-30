package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.*
import com.sentongoharuna.pulse.WidgetChecks1071.Copy
import com.sentongoharuna.pulse.WidgetChecks1071.Report

class WidgetControl1071Activity:Activity(){
    private val column by lazy{row76(true).apply{pad76(16,42)}}
    private val scroll by lazy{ScrollView(this).apply{setBackgroundColor(0xff080d14.toInt());addView(column)}}
    private var filter=0
    private var selected= -1
    private var generation=0
    private var running=false
    private val gold=0xffffbd00.toInt()
    private val green=0xff15dc95.toInt()
    private val tabs=listOf("Placed","Attention","All 41")
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        selected=state?.getInt("selected")?:intent.getIntExtra("id",-1)
        filter=state?.getInt("filter")?:0
        setContentView(scroll)
        column.note("Checking home screen…",20,ice76)
    }
    override fun onSaveInstanceState(b:Bundle){
        b.putInt("selected",selected);b.putInt("filter",filter);super.onSaveInstanceState(b)
    }
    override fun onResume(){super.onResume();scan()}
    override fun onPause(){generation++;super.onPause()}
    private fun scan(){
        val run=++generation
        val app=applicationContext
        Deck104.executor.execute{
            val rows=runCatching{WidgetChecks1071.scan(app)}
            runOnUiThread{
                if(isFinishing || isDestroyed || run!=generation)return@runOnUiThread
                column.removeAllViews()
                rows.onSuccess{draw(it)}.onFailure{
                    column.note("Could not read the launcher. Check again after unlocking the phone.")
                    column.buttons("Retry" to {scan()})
                }
            }
        }
    }
    private fun LinearLayout.note(s:String,sp:Int=14,tone:Int=hint76){
        add76(type76(s,sp,tone,sp>=16).apply{maxLines=9;pad76(4,5)})
    }
    private fun LinearLayout.buttons(vararg options:Pair<String,()->Unit>){
        val row=row76()
        for((title,fn) in options)row.add76(btn76(title,fn),0,48,1f,2)
        add76(row)
    }
    private fun message(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun update(rows:List<Copy>,repair:Boolean){
        if(running)return
        if(Monitor125.busy()){message("Finish recording or calling before updating widgets");return}
        running=true
        val app=applicationContext
        Deck104.executor.execute{
            val sent=rows.count{runCatching{WidgetChecks1071.update(app,it,repair)}.getOrDefault(false)}
            runOnUiThread{
                running=false
                if(!isFinishing && !isDestroyed){
                    message("$sent of ${rows.size} updates requested")
                    scan()
                    scroll.postDelayed({if(hasWindowFocus())scan()},1700)
                }
            }
        }
    }
    private fun repair(rows:List<Copy>){
        AlertDialog.Builder(this).setTitle("Repair ${rows.size} widget copies?")
            .setMessage("Return to the first page and request fresh data. Keeps themes, privacy, game progress, countdowns and VPN settings.")
            .setNegativeButton("Cancel",null).setPositiveButton("Repair"){_,_->update(rows,true)}.show()
    }
    private fun access(n:Int=0)=startActivity(Intent(this,WidgetAccess107Activity::class.java).putExtra("number",n))
    private fun configure(copy:Copy){
        val id=copy.id
        startActivity(when(copy.number){
            in 2..14->Intent(this,WorldMonitor103Activity::class.java).putExtra("widget",id)
            28->Vpn107.intent(this,Vpn107.MANAGE)
            35,36->Intent(this,TileStudio106::class.java).putExtra("id",id)
            34,in 37..40->Intent(this,JournalEditor111::class.java).putExtra("id",id)
            15,17,18,19,20,in 29..33->Intent(this,WidgetStudio104Activity::class.java).putExtra("widget",id)
            else->Studio112.intent(this,id)
        })
    }
    private fun pin(copy:Copy){
        val m=AppWidgetManager.getInstance(this)
        if(Build.VERSION.SDK_INT>=26 && runCatching{m.isRequestPinAppWidgetSupported &&
                m.requestPinAppWidget(copy.owner,Picker112.pin(this,copy.owner),null)}.getOrDefault(false))return
        message("Open Widgets on your home screen and choose "+copy.name)
    }
    private fun draw(rows:List<Report>){
        val placed=rows.filter{it.copy.id>0}
        val flagged=placed.filter{it.attention}
        val focused=placed.find{it.copy.id==selected}
        if(placed.isEmpty())filter=2
        column.add76(type76("DU   /   WIDGET STUDIO    ·    107.8",13,gold,true).apply{
            typeface=Typeface.MONOSPACE;pad76(4,4)
        })
        column.note("Widget control centre",25,ice76)
        val totals=row76()
        listOf("Placed" to placed.size,"Attention" to flagged.size,"Types" to rows.distinctBy{it.copy.number}.size).forEachIndexed{i,(label,count)->
            val tile=row76(true).apply{
                background=shape76(slate76,line76,16);pad76(8,7)
                note(count.toString(),28,if(i==1 && count>0)gold else ice76)
                note(label,12)
            }
            totals.add76(tile,0,-2,1f,3)
        }
        column.add76(totals)
        if(Monitor125.busy())column.note("Recording or call in progress · Refresh and repair paused",14,gold)
        if(placed.isNotEmpty()){
            column.buttons("Refresh all" to {update(placed.map{it.copy},false)},"Repair all" to {repair(placed.map{it.copy})},
                "Access" to {access()})
            val bar=row76()
            tabs.forEachIndexed{i,label->
                bar.add76(type76(label,14,if(i==filter)night76 else ice76,true).apply{
                    gravity=Gravity.CENTER
                    background=shape76(if(i==filter)gold else slate76,0,14)
                    tap76{selected= -1;filter=i;scan();scroll.scrollTo(0,0)}
                },0,44,1f,3)
            }
            column.add76(bar)
        }else{
            column.note("No copies placed. Choose a widget below to add it to your home screen.")
            column.buttons("Widget access" to {access()},"Check again" to {scan()})
        }
        val shown=when(filter){0->placed;1->flagged;else->rows}
        if(shown.isEmpty())column.note("No access, setup or update problems detected.")
        for(report in shown.sortedByDescending{it==focused}){
            val copy=report.copy
            val id=copy.id
            val active=id>0 && id==selected
            val card=row76(true).apply{
                background=shape76(0xff111c29.toInt(),if(active)gold else line76,16)
                pad76(10,10)
            }
            val header=row76()
            header.add76(type76("%02d".format(java.util.Locale.ROOT,copy.number),14,gold,true).apply{gravity=Gravity.CENTER},32,40)
            header.add76(type76(copy.name,16,ice76,true).apply{maxLines=2},0,-2,1f)
            header.add76(type76(if(id==0)"+ Add" else if(active)"Close" else "#$id  ›",14,mint76,true).apply{gravity=Gravity.CENTER},65,46)
            card.add76(header)
            if(id==0)card.note(Audit1078.line(copy.number),13)
            card.tap76{
                if(id==0)pin(copy)
                else{selected=if(active)-1 else id;scan();scroll.scrollTo(0,0)}
            }
            if(id>0){
                if(report.attention)card.note(if(active)report.issues.joinToString("\n") else report.issues.first(),14,gold)
                if(active){
                    if(report.size.known)card.note("${report.size.w} × ${report.size.h} dp   ·   Copy $id",13,ice76)
                    card.note(report.info.joinToString("\n"))
                    card.buttons("Refresh" to {update(listOf(copy),false)},"Repair" to {repair(listOf(copy))})
                    val actions=mutableListOf<Pair<String,()->Unit>>()
                    if(WidgetChecks1071.relevant(this,copy.number).isNotEmpty() || Device1078.sources(copy.number).isNotEmpty())actions.add("Access" to {access(copy.number)})
                    if(copy.number!=1 && copy.number!=41)actions.add("Settings" to {configure(copy)})
                    actions.add("Recheck" to {scan()})
                    card.buttons(*actions.toTypedArray())
                }else if(!report.attention)card.note(report.info.first(),13,if(Delivery1071.read(id)?.accepted==true)green else hint76)
            }
            column.add76(card,-1,-2,0f,4)
        }
        column.note("Update times show when Android accepted a layout during this session. Source times show when data arrived. Some access is optional.")
        column.buttons("Done" to {finish()})
    }
}
