package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.*
import java.util.Calendar

class TileStudio106:Activity(){
    private var id=-1
    private var kind=-1
    private var p=TilePrefs106()
    private var size=1
    private lateinit var body:LinearLayout
    private lateinit var scroll:ScrollView
    private fun tip(t:String){Toast.makeText(this,t,Toast.LENGTH_SHORT).show()}
    private fun line(title:String){body.add76(type76(title,13,hint76).apply{maxLines=5;pad76(5,8)})}
    private fun actions(vararg pairs:Pair<String,()->Unit>){
        val row=row76()
        pairs.forEach{(title,fn)->row.add76(btn76(title,fn),0,46,1f,2)}
        body.add76(row)
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        body=row76(true).apply{pad76(12,16)}
        scroll=ScrollView(this).apply{setBackgroundColor(night76);addView(body)}
        setContentView(scroll)
        val widget=intent.getIntExtra("id",-1)
        if(widget>0 && Tiles106.kind(this,widget)>=0)edit(widget) else list()
    }
    private fun list(){
        body.removeAllViews()
        body.add76(type76("Widget collection",22,ice76,true),-1,44)
        line("Pin a widget, then tap Edit on the home screen. Hold its edge and resize to reveal more detail.")
        val manager=AppWidgetManager.getInstance(this)
        val copies=Tiles106.installed(this)
        if(intent.getIntExtra("kind",0)==0)actions("WireGuard VPN setup" to {startActivity(Vpn107.intent(this,Vpn107.MANAGE))})
        for(i in Tiles106.providers.indices){
            if(intent.getIntExtra("kind",i)!=i)continue
            val provider=ComponentName(this,Tiles106.providers[i])
            val image=manager.installedProviders.firstOrNull{it.provider==provider}?.previewImage
            if(image!=null)body.add76(ImageView(this).apply{setImageResource(image);adjustViewBounds=true;maxHeight=dp76(230)},-1,-2)
            actions("Pin "+Tiles106.titles[i] to {
                if(android.os.Build.VERSION.SDK_INT<26 || !manager.isRequestPinAppWidgetSupported || !manager.requestPinAppWidget(provider,Picker112.pin(this,provider),null))tip("Choose DU in your launcher’s Widgets menu.")
            })
            for((widget,k) in copies)if(k==i)actions("Edit copy $widget" to {edit(widget)})
        }
        actions("Rings & signals" to {rings104{list()}},"Done" to {finish()})
    }
    private fun edit(widget:Int){
        id=widget;kind=Tiles106.kind(this,id)
        if(kind<0){finish();return}
        p=Tiles106.read(this,id)
        val s=Tiles106.size(this,id,p)
        size=if(s.compact)0 else if(s.month)2 else 1
        draw()
        scroll.scrollTo(0,0)
    }
    private fun change(next:TilePrefs106){p=next;draw()}
    private fun target(){
        val at=Calendar.getInstance().apply{timeInMillis=p.end.takeIf{it>System.currentTimeMillis()}?:System.currentTimeMillis()+3600000}
        DatePickerDialog(this,{_,y,m,d->
            TimePickerDialog(this,{_,h,min->
                val now=System.currentTimeMillis()
                at.clear();at.set(y,m,d,h,min)
                if(at.timeInMillis<=now)tip("Choose a time in the future")
                else change(p.copy(start=now,end=at.timeInMillis))
            },at.get(Calendar.HOUR_OF_DAY),at.get(Calendar.MINUTE),android.text.format.DateFormat.is24HourFormat(this)).show()
        },at.get(Calendar.YEAR),at.get(Calendar.MONTH),at.get(Calendar.DAY_OF_MONTH)).show()
    }
    private fun duration(minutes:Int){
        val now=System.currentTimeMillis()
        change(p.copy(start=now,end=now+minutes*60000L))
    }
    private fun counts(){
        if(p.counts)change(p.copy(counts=false))
        else if(checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED)change(p.copy(counts=true))
        else requestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR),106)
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        val uri=data?.data?:return
        if(code==111 && result==RESULT_OK && uri.scheme=="content" && kind==1)
            Picture111.pick(this,id,uri){if(it)change(p.copy(photo111=true)) else tip("Unable to read picture")}
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,permissions,results)
        if(code==106 && kind==2){
            if(results.firstOrNull()==PackageManager.PERMISSION_GRANTED)change(p.copy(counts=true))
            else tip("Calendar still works without event counts")
        }
    }
    private fun draw(){
        body.removeAllViews()
        body.add76(type76(Tiles106.titles[kind]+"   /   "+id,20,ice76,true),-1,40)
        val h=intArrayOf(84,if(kind==2)214 else 204,320)[size]
        val width=if(size==0)185 else (resources.displayMetrics.widthPixels/resources.displayMetrics.density-24).toInt().coerceAtMost(400)
        val frame=FrameLayout(this)
        frame.addView(Tiles106.render(this,-100-id,kind,p,TileSize106(width,h,p.layout),true).apply(this,frame))
        frame.importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        frame.descendantFocusability=android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
        frame.addView(View(this).apply{isClickable=true},FrameLayout.LayoutParams(-1,-1))
        body.add76(frame,width,h)
        actions("Widget Studio" to {startActivity(Studio112.intent(this,id))})
        actions("Small" to {size=0;draw()},"Wide" to {size=1;draw()},"Tall" to {size=2;draw()})
        line("Preview only. Resize on your home screen. Settings below affect this copy.")
        fun option(label:String,items:List<String>,index:Int,fn:(Int)->Unit){
            actions((label+"   ·   "+items[index]) to {pick76(label,items,fn)})
        }
        fun toggle(label:String,on:Boolean,fn:()->Unit){actions((label+if(on)"   ·   On" else "   ·   Off") to fn)}
        when(kind){
            0->{
                line("Tap the widget to connect or disconnect. The diagram shows Android’s route for DU. Other apps can have different routes.")
                actions("WireGuard VPN setup" to {startActivity(Vpn107.intent(this,Vpn107.MANAGE))})
            }
            1->{
                actions(("Label   ·   "+p.caption.ifBlank{"Countdown"}) to {edit76("Countdown name",p.caption,limit=42){change(p.copy(caption=it))}})
                actions("15 min" to {duration(15)},"1 hour" to {duration(60)},"1 day" to {duration(1440)})
                actions("Set date and time" to {target()})
                option("Repeat",listOf("Once","Daily","Weekly","Monthly"),p.repeat111){change(p.copy(repeat111=it))}
                actions("Background photograph" to {startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*"),111)})
                if(Personal111.photo(this,id).isFile)toggle("Use photograph",p.photo111){change(p.copy(photo111=!p.photo111))}
                line("The timer counts down to your chosen time. Rings update on refresh. Restart repeats the same duration.")
            }
            else->{
                actions((if(p.monday)"Monday first" else "Sunday first") to {change(p.copy(monday=!p.monday,offset=0))})
                option("Calendar",listOf("Automatic","Day","Week","Month"),p.view111){change(p.copy(view111=it,offset=0))}
                line("Tap the widget heading to switch day, week and month. Amber columns mark weekends. Dots mark events on visible Android calendars.")
                actions("Go to date" to {
                    val d=Calendar.getInstance()
                    val wheel=DatePickerDialog(this,android.R.style.Theme_Holo_Dialog,{_,year,month,day->
                        val target=Calendar.getInstance().apply{set(year,month,day)}
                        change(p.copy(view111=1,offset=Calendar112.offset(d,target)))
                    },d.get(Calendar.YEAR),d.get(Calendar.MONTH),d.get(Calendar.DATE))
                    wheel.datePicker.minDate=Journal111.shift(d.timeInMillis,-520)
                    wheel.datePicker.maxDate=Journal111.shift(d.timeInMillis,520)
                    wheel.show()
                },"New event" to {
                    val begin=if(p.view111==1)Journal111.shift(System.currentTimeMillis(),p.offset) else System.currentTimeMillis()
                    val event=Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin)
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME,begin+3600000L)
                    runCatching{startActivity(event)}.onFailure{tip("Install or enable an Android calendar app")}
                })
                line("Google Calendar · Enable calendar sync for your Google account and show that calendar in Android. DU reads the synced calendar on your phone. Event titles stay private.")
                actions("Sync settings" to {runCatching{startActivity(Intent(android.provider.Settings.ACTION_SYNC_SETTINGS))}.onFailure{tip("Open account sync in Android settings")}})
                toggle("Show event count",p.counts){counts()}
            }
        }
        option("Surface",Tiles106.themes,p.theme){change(p.copy(theme=it))}
        option("Text",Tiles106.fonts,p.scale){change(p.copy(scale=it))}
        option("Layout",Tiles106.layouts,p.layout){change(p.copy(layout=it,offset=0))}
        if(kind!=2)toggle(if(kind==1)"Progress rings" else "Power icon",p.dots){change(p.copy(dots=!p.dots))}
        toggle("Signal light",p.lights){change(p.copy(lights=!p.lights))}
        if(p.lights)toggle("Pulsing light",p.pulse){change(p.copy(pulse=!p.pulse))}
        actions("Reset" to {change(TilePrefs106())},"Cancel" to {finish()},"Apply" to {
            if(Tiles106.kind(this,id)==kind){
                val widget=id
                val app=applicationContext
                Tiles106.store(app,widget,p)
                Deck104.executor.execute{Tiles106.update(app,widget)}
            }
            finish()
        })
    }
}
