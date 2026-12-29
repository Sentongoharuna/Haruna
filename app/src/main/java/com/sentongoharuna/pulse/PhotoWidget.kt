package com.sentongoharuna.pulse

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.StatFs
import android.os.SystemClock
import android.view.View
import android.widget.*
import java.util.Locale

/** Two independently saved layouts. The launcher chooses the cell grid, and can resize
 * without restarting a camera. A Chronometer supplies local recording time without polling. */
internal object PhotoWidget {
    private val modes=DevelopUgandaCameraPage.entries
    private val styles=listOf("Auto","Compact","Wide","Expanded")
    private val tones=listOf("Mint","Ice","Amber")
    private val colors=listOf(0xff91f3d9.toInt(),0xff9ddcff.toInt(),0xffffcc92.toInt())
    private const val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    @Volatile private var recordingAt=0L
    fun refresh(c:Context) {
        val app=c.applicationContext
        FieldWidgets.worker.execute {runCatching { FieldWidgets.refreshInstalled(app,FieldWidgetKind.PHOTO) }}
    }
    fun recording(c:Context,active:Boolean) {
        recordingAt=if(active)SystemClock.elapsedRealtime() else 0L
        refresh(c)
    }
    private fun key(workspace:Boolean)=if(workspace)"desk.workspace." else "desk.home."
    fun layout(w:Int,h:Int,choice:Int):Int {
        val fits=if(w<210)1 else if(h<200)2 else 3
        return if(choice==0)fits else minOf(fits,choice.coerceIn(1,3))
    }
    fun views(c:Context,id:Int,workspace:Boolean=id==AppWidgetManager.INVALID_APPWIDGET_ID,
              previewSize:Int?=null):RemoteViews {
        val p=WorkflowSetup.prefs(c)
        val prefix=key(workspace)
        fun value(name:String,n:Int)=p.getInt(prefix+name,0).coerceIn(0,n-1)
        fun enabled(name:String)=p.getBoolean(prefix+name,true)
        val requested=value("layout",styles.size)
        val opts=if(id==AppWidgetManager.INVALID_APPWIDGET_ID)null else AppWidgetManager.getInstance(c).getAppWidgetOptions(id)
        val width=opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,260) ?: 280
        val height=opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,120) ?: 240
        val size=previewSize ?: layout(width,height,requested)
        val m=modes[value("profile",modes.size)]
        val active=DevelopUgandaModeProfiles.forPage(m)
        val second=DevelopUgandaModeProfiles.forPage(modes[p.getInt(prefix+"second",1).coerceIn(0,modes.lastIndex)])
        val color=colors[value("tint",tones.size)]
        val photo=PhotoSettings.read(c,m)
        val remote=RemoteViews(c.packageName,R.layout.du_photo_widget)
        val type106=Rings104.read(c)
        Orbit107.mark(remote,Mark107.PHOTO,type106)
        type106.text(remote,12,R.id.still_widget_storage)
        type106.text(remote,13,R.id.still_widget_title,R.id.still_widget_note,R.id.still_widget_open,R.id.still_widget_other,R.id.still_widget_more)
        fun show(view:Int,visible:Boolean)=remote.setViewVisibility(view,if(visible)View.VISIBLE else View.GONE)
        val since=recordingAt
        val rec=enabled("clock") && since>0
        show(R.id.still_clock,rec)
        remote.setChronometer(R.id.still_clock,since,"REC %s",rec)
        remote.setTextColor(R.id.still_widget_title,color)
        SignalLights.render(c,remote,workspace,recordingAt>0L || ModeFaces.session()!=null,id=id)
        val deck=WidgetDeck.current(c,workspace)
        deck.applyTo(remote,R.id.still_widget_card,R.id.still_widget_open,R.id.still_widget_other,R.id.still_widget_more)
        if(!deck.lightKeys)remote.setTextColor(R.id.still_widget_open,color)
        val title=when {
            rec && size==1 -> ""
            size==1 -> photo.title
            else -> active.shortName+"  /  "+photo.title
        }
        remote.setTextViewText(R.id.still_widget_title,title)
        val free=runCatching {
            val stat=StatFs((c.getExternalFilesDir(null) ?: c.filesDir).absolutePath)
            String.format(Locale.US,"%.1f GB free",stat.availableBytes/1e9)
        }.getOrElse {"Storage unknown"}
        show(R.id.still_widget_storage,enabled("space"))
        remote.setTextViewText(R.id.still_widget_storage,free)
        val details=buildList {
            if(enabled("look"))add(PhotoSettings.looks[photo.look]+(if(photo.raw)"  +  RAW" else ""))
            if(photo.stacked)add(if(photo.frames==0)"6–12 frames" else photo.frames.toString()+" frames")
            if(enabled("last")) {
                val last=c.duSharedPreferences("du_photo_inspector",Context.MODE_PRIVATE).getString("$m.info",null)
                if(!last.isNullOrBlank())add("Last · "+last.take(86))
            }
        }
        show(R.id.still_widget_note,size>=3 && details.isNotEmpty())
        remote.setTextViewText(R.id.still_widget_note,details.joinToString("   /   "))
        val inside=Page108(c,id)
        fun launch(view:Int,target:Class<out Activity>,extra:Boolean=false) {
            val intent=Intent(c,target).setAction(c.packageName+".photoDesk."+id+"."+view+"."+m.name+"."+second.page.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if(extra)intent.putExtra(PhotoLab.EXTRA,m.name)
            remote.setOnClickPendingIntent(view,inside.add("photo$view",title,when(view){
                R.id.still_widget_open -> active.shortName+" photo"
                R.id.still_widget_other -> second.shortName
                else -> "Health"
            },
                details.joinToString(" · "),"Open camera tool ↗",PendingIntent.getActivity(c,id,intent,flags)))
        }
        val dest=if(m==DevelopUgandaCameraPage.LIVE)DevelopUgandaAllProCameraActivity::class.java else active.destination
        launch(R.id.still_widget_open,dest,true)
        remote.setTextViewText(R.id.still_widget_open,if(size==1)"Photo" else active.shortName+" photo")
        remote.setContentDescription(R.id.still_widget_open,"Open "+active.shortName+" photo · "+photo.title)
        launch(R.id.still_widget_other,second.destination)
        show(R.id.still_widget_other,size>=2 && enabled("quick"))
        remote.setTextViewText(R.id.still_widget_other,second.shortName)
        show(R.id.still_widget_more,size>=3 && enabled("health"))
        remote.setTextViewText(R.id.still_widget_more,"Camera health")
        launch(R.id.still_widget_more,DevelopUgandaCameraHealthActivity::class.java)
        if(!workspace && id!=AppWidgetManager.INVALID_APPWIDGET_ID){
            val intent=Intent(c,PhotoDeskWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id))
            remote.setOnClickPendingIntent(R.id.still_widget_storage,PendingIntent.getBroadcast(c,id,intent,flags))
        }
        if(!workspace && !rec)inside.dashboard(23){
            productionFace(title+"   ·   "+details.joinToString("  ·  "),free,"")
        }
        return inside.finish(remote)
    }
    fun customise(a:Activity,workspace:Boolean,changed:()->Unit) {
        val p=WorkflowSetup.prefs(a)
        val root=WorkflowSetup.column(a)
        val tabs=StudioTileGrid(a,112,2)
        val preview=FrameLayout(a)
        val controls=WorkflowSetup.column(a)
        root.addView(tabs)
        root.addView(preview)
        root.addView(controls)
        var here=workspace
        var serial=0
        fun sample(){
            val ticket=++serial
            val target=here
            FieldWidgets.worker.execute {
                val remote=views(a.applicationContext,AppWidgetManager.INVALID_APPWIDGET_ID,target)
                a.runOnUiThread {
                    if(ticket==serial && !a.isDestroyed && preview.isAttachedToWindow){
                        preview.removeAllViews();preview.addView(WidgetDeck.inflate(remote,preview))
                    }
                }
            }
        }
        fun render(){
            val prefix=key(here)
            for(i in 0 until tabs.childCount)tabs.getChildAt(i).isSelected=(i==1)==here
            controls.removeAllViews()
            val row=StudioTileGrid(a,118,2)
            controls.addView(row)
            fun cycle(name:String,label:String,choices:List<String>,initial:Int=0) {
                val b=WorkflowSetup.button(a,"","photo_widget_"+name){}
                fun sync(){b.text=label+"  ·  "+choices[p.getInt(prefix+name,initial).coerceIn(0,choices.lastIndex)]}
                sync()
                b.setOnClickListener {
                    WorkflowTouch.action(it)
                    p.edit().putInt(prefix+name,(p.getInt(prefix+name,initial)+1)%choices.size).apply()
                    sync();sample()
                }
                row.addView(b)
            }
            cycle("layout","Layout",styles);cycle("tint","Accent",tones)
            val names=modes.map {DevelopUgandaModeProfiles.forPage(it).shortName}
            cycle("profile","Photo",names);cycle("second","Shortcut",names,1)
            controls.addView(WorkflowSetup.title(a,"Tap a setting to cycle. Resize the Android widget on your launcher. Smaller layouts hide extra rows."))
            for((k,title) in listOf("space" to "Free storage","clock" to "Local recording timer","quick" to "Second camera shortcut",
                "look" to "Colour look","last" to "Last photo details","health" to "Camera health shortcut")){
                WorkflowSetup.toggle(a,controls,title,"photo_widget_"+k,{p.getBoolean(prefix+k,true)}) {
                    p.edit().putBoolean(prefix+k,it).apply();sample()
                }
            }
            controls.addView(WorkflowSetup.button(a,"Reset this layout","photo_widget_reset"){
                val edit=p.edit()
                p.all.keys.filter {it.startsWith(prefix)}.forEach {edit.remove(it)}
                edit.apply();render()
            })
            sample()
        }
        tabs.addView(WorkflowSetup.button(a,"Home screen","photo_widget_home"){here=false;render()})
        tabs.addView(WorkflowSetup.button(a,"Workspace","photo_widget_workspace"){here=true;render()})
        val dialog=WorkflowSetup.sheet(a,"Photo desk",root)
        render()
        dialog.setOnDismissListener {serial++;refresh(a);changed()}
    }
}
