package com.sentongoharuna.pulse

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.*
import android.speech.RecognizerIntent
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.camera.view.PreviewView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors
import kotlin.math.*

class Scanner108Activity:ComponentActivity(){
    private val io=Executors.newSingleThreadExecutor{r->Thread(r,"DU scanner").apply{priority=Thread.MIN_PRIORITY}}
    private val ui=Handler(Looper.getMainLooper())
    private val settings by lazy{duSharedPreferences("scan108",0)}
    private val folder by lazy{File(filesDir,"scans108").apply{mkdirs()}}
    private val root by lazy{row76(true)}
    private val host by lazy{FrameLayout(this)}
    private var inCapture=false
    private var desk:ScanDesk108?=null
    private var rangeScreen:ScanRange108?=null
    private var pendingDocument:File?=null
    private val finder by lazy{PreviewView(this).apply{scaleType=PreviewView.ScaleType.FILL_CENTER;implementationMode=PreviewView.ImplementationMode.COMPATIBLE}}
    internal val surface by lazy{ScanSurface108(this)}
    private val lens by lazy{ScanCamera108(this,finder)}
    private val stats by lazy{label("",13,honey108,true)}
    private val guide by lazy{label("",15,Color.WHITE)}
    private val counter by lazy{label("",13,cool108,true)}
    private val actions by lazy{row76(true)}
    private val preview by lazy{FrameLayout(this)}
    private val steady=Sheet108.Steady()
    private var last:Sheet108.Frame?=null
    private var source:Bitmap?=null
    private var original:File?=null
    private var papers=listOf<Sheet108.Paper>()
    private var edits=mutableListOf<Correction108>()
    private var selected=0
    private var tool=0
    private var exporting:File?=null
    private var entries=listOf<File>()
    private var index=0
    private var timer=0L
    private var autoTimer=false
    private var resumed=false
    private var top=true
    private var pendingVoice=false
    private var palmReady=true
    private var lastPalm=0L
    private var lastMessage=0L
    private var nextAllowed=0L
    private var epoch=0
    private enum class State{LIVE,WORK,EDIT,RESULT,TONE,LIBRARY,PROOF}
    private var state=State.LIVE
        set(value){
            field=value
            lens.analyzing=value==State.LIVE && windows.isEmpty()
            if(value!=State.LIVE)lens.restLight()
        }

    private val windows=mutableListOf<View>()
    internal fun scannerWindow(v:View,opened:Boolean){
        if(opened){
            windows.add(v)
            timer=0;steady.hold(null)
        }else windows.remove(v)
        host.alpha=if(windows.isEmpty())1f else 0f
        for(view in windows)view.alpha=if(view===windows.last())1f else 0f
        lens.analyzing=windows.isEmpty() && state==State.LIVE
        applyFrame()
    }
    private fun applyFrame(){
        val fit=state==State.LIVE && windows.isEmpty() && opt("Fit")
        finder.scaleType=if(fit)PreviewView.ScaleType.FIT_CENTER else PreviewView.ScaleType.FILL_CENTER
        val lp=preview.layoutParams as? FrameLayout.LayoutParams
        val params=finder.layoutParams as? FrameLayout.LayoutParams?:return
        val top=if(fit)lp?.topMargin?:0 else 0
        val bottom=if(fit)lp?.bottomMargin?:0 else 0
        val end=if(fit)lp?.marginEnd?:0 else 0
        if(top!=params.topMargin || bottom!=params.bottomMargin || end!=params.marginEnd){
            params.topMargin=top;params.bottomMargin=bottom;params.marginEnd=end;finder.layoutParams=params
        }
    }
    private fun opt(k:String)=settings.getBoolean(k,k=="Meter" || k=="Restore" || k=="Instant")
    private fun value(k:String)=settings.getInt(k,0)
    private val current get()=edits[selected]
    private fun label(s:String,size:Int,color:Int=Color.WHITE,mono:Boolean=false):TextView=object:TextView(this@Scanner108Activity){
        override fun onDraw(canvas:Canvas){
            val lines=layout
            if(background==null && lines!=null && !isTextSelectable){
                // A fine keyline keeps floating labels legible over white paper.
                val oldColor=paint.color;val style=paint.style;val stroke=paint.strokeWidth
                canvas.save()
                canvas.translate(compoundPaddingLeft.toFloat(),(height-lines.height)*.5f)
                paint.style=Paint.Style.STROKE;paint.strokeWidth=resources.displayMetrics.density*1.7f
                paint.color=0xc0000000.toInt()
                lines.draw(canvas)
                paint.style=style;paint.strokeWidth=stroke;paint.color=oldColor
                canvas.restore()
            }
            super.onDraw(canvas)
        }
    }.apply{
        text=s;textSize=size.toFloat();setTextColor(color);gravity=Gravity.CENTER
        typeface=if(mono)Typeface.MONOSPACE else Typeface.create("sans-serif-medium",Typeface.NORMAL)
        isSingleLine=true;ellipsize=android.text.TextUtils.TruncateAt.END
        includeFontPadding=false
    }
    private fun TextView.floatLabel(){
        if(!isClickable && background==null)scanLegibility()
    }
    private fun key(s:String,active:Boolean=false,fn:()->Unit)=label(s,14,if(active)base108 else Color.WHITE).apply{
        scanFace(active)
        setOnClickListener{performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);fn()}
    }
    private fun buttons(vararg list:View){
        val row=row76()
        list.forEach{row.add76(it,0,46,1f,3)}
        actions.add76(row)
    }
    private var shelf:ScanShelf108?=null
    private val recentPdfs=linkedMapOf<Uri,RecentPdf108>()
    private var draftFolder:File?=null
    private var restoredText:String?=null
    private fun showScans(){
        if(inCapture || desk!=null || shelf!=null || lens.taking)return
        when(state){
            State.LIVE,State.LIBRARY->browse()
            State.EDIT,State.RESULT,State.TONE->AlertDialog.Builder(this)
                .setMessage("Save your work privately as a draft and browse other documents?")
                .setNegativeButton("Keep editing",null).setPositiveButton("Save draft"){_,_->stash()}.float1092()
            else->message("Finish this step first")
        }
    }
    private fun stash(){
        val raw=original?:return
        val old=draftFolder
        val snapshot=ScanDraft108(edits.toList(),selected,tones.toMap(),edits.indices.associateWith{cleaned[it]?:opt("Restore")},draft?:restoredText)
        val extras=angles.toMap()
        work("Keeping this draft…",{
            val dir=snapshot.store(File(folder,"drafts"),raw,extras)
            old?.deleteRecursively()
            dir
        },{
            if(rendered!=null)showResult(false)else editor()
            toast("Could not save draft. Check free space.")
        }){
            if(raw.parentFile==cacheDir)raw.delete()
            clearFinish();source=null;original=null;edits.clear();papers=emptyList()
            surface.photo=null;surface.edit=null
            browse()
        }
    }
    private fun hideShelf(){
        shelf?.let{it.closed=true;host.removeView(it.root)}
        shelf=null;root.visibility=View.VISIBLE
    }
    internal fun pdfShelf(){rangeScreen=null;browse()}
    private fun browse(){
        state=State.LIBRARY
        root.visibility=View.GONE
        val grid=ScanShelf108(this,io,folder,recentPdfs.toMap(),{dir->
            if(!ScanPixels108.busy()){
                hideShelf()
                val raw=File(dir,"source")
                work("Opening draft…",{ScanDraft108.read(dir) to ScanPixels108.decode(raw)},{browse();toast("Draft unavailable")}){(d,b)->
                    clearFinish();draftFolder=dir;restoredText=d.text
                    source=b;original=raw;edits=d.edits.toMutableList();papers=edits.map{it.page}
                    selected=d.selected;tool=0;cleaned.putAll(d.clean);tones.putAll(d.tones)
                    edits.indices.forEach{i->File(dir,"angle$i").takeIf{it.isFile}?.let{angles[i]=it}}
                    editor()
                }
            }else toast("Paused for recording")
        },{file,raw->
            val pos=folder.listFiles().orEmpty().filter{it.extension=="jpg"}.sortedByDescending{it.name}.indexOf(file)
            if(pos>=0 && !ScanPixels108.busy()){hideShelf();library(pos,raw)}else toast("Scan unavailable")
        },{uri->
            if(!ScanPixels108.busy()){hideShelf();openPdf(uri)}else toast("Paused for recording")
        },{hideShelf();live()},{
            runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"),51)}
                .onFailure{toast("No PDF picker available")}
        })
        shelf=grid;host.addView(grid.root)
    }
    private fun count(){
        val n=(folder.listFiles()?.count{it.extension=="jpg"}?:0)+(File(folder,"drafts").listFiles()?.count{File(it,"ready").exists()}?:0)
        counter.text="Scans  "+n.toString().padStart(2,'0')
    }
    private val controls by lazy{row76(true)}
    private val bar by lazy{row76()}
    private val title by lazy{label("Scanner",18,Color.WHITE)}
    private var liveLayout:Boolean?=null
    private fun arrange(force:Boolean=false){
        applyFrame()
        val live=state==State.LIVE
        bar.findViewWithTag<TextView>("tools109").visibility=if(!inCapture && state in listOf(State.LIVE,State.RESULT))View.VISIBLE else View.GONE
        if(!force && liveLayout==live)return
        liveLayout=live
        listOf(preview,controls,bar).forEach{(it.parent as? ViewGroup)?.removeView(it)}
        root.removeAllViews()
        val landscape=resources.configuration.screenWidthDp>resources.configuration.screenHeightDp
        bar.findViewWithTag<TextView>("scan_framing").apply{
            visibility=if(live)View.VISIBLE else View.GONE
            text=if(opt("Fit"))"Fill" else "Fit"
        }
        title.text="Scanner"
        bar.background=null;controls.background=null
        if(live){
            val stage=FrameLayout(this)
            stage.addView(preview,FrameLayout.LayoutParams(-1,-1))
            listOf(title,stats,guide,counter,bar.getChildAt(0) as TextView,bar.findViewWithTag<TextView>("scan_framing")).forEach{it.floatLabel()}
            stage.addView(bar,FrameLayout.LayoutParams(-1,-2,Gravity.TOP))
            controls.background=null
            val dock=ScrollView(this).apply{addView(controls)}
            if(landscape){
                stage.addView(dock,FrameLayout.LayoutParams(dp76(266),-2,Gravity.END or Gravity.BOTTOM).apply{topMargin=dp76(54)})
            }else{
                stage.addView(dock,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM).apply{topMargin=dp76(54)})
            }
            root.add76(stage,-1,-1)
            dock.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->frameMargins(stage,dock,landscape)}
            frameMargins(stage,dock,landscape)
        }else{
            root.add76(bar)
            val workspace=row76(!landscape)
            if(landscape){
                workspace.add76(preview,0,-1,1f)
                workspace.add76(ScrollView(this).apply{addView(controls)},minOf(272,resources.configuration.screenWidthDp*2/5),-1)
            }else{
                workspace.add76(preview,-1,0,1f)
                workspace.add76(object:ScrollView(this){
                    override fun onMeasure(w:Int,h:Int){
                        val cap=(resources.configuration.screenHeightDp*.37f*resources.displayMetrics.density).toInt()
                        super.onMeasure(w,MeasureSpec.makeMeasureSpec(minOf(cap,MeasureSpec.getSize(h)),MeasureSpec.AT_MOST))
                    }
                }.apply{addView(controls)})
            }
            root.add76(workspace,-1,0,1f)
        }
    }
    private fun frameMargins(stage:FrameLayout,dock:View,side:Boolean){
        if(preview.parent!==stage)return
        val lp=preview.layoutParams as FrameLayout.LayoutParams
        val fit=opt("Fit")
        val top=if(fit)dp76(54) else 0
        val end=if(fit && side)dock.width else 0
        val bottom=if(fit && !side)dock.height else 0
        if(lp.topMargin==top && lp.marginEnd==end && lp.bottomMargin==bottom)return
        lp.topMargin=top;lp.bottomMargin=bottom;lp.marginEnd=end
        preview.layoutParams=lp;applyFrame()
    }
    private fun setFraming(){
        val fit=opt("Fit")
        finder.scaleType=if(fit)PreviewView.ScaleType.FIT_CENTER else PreviewView.ScaleType.FILL_CENTER
        (preview.parent as? FrameLayout)?.let{stage->
            frameMargins(stage,stage.getChildAt(2),resources.configuration.screenWidthDp>resources.configuration.screenHeightDp)
        }
        surface.fill=!fit
        surface.invalidate()
    }
    override fun onConfigurationChanged(newConfig:android.content.res.Configuration){
        super.onConfigurationChanged(newConfig)
        stopLens()
        arrange(true)
        preview.post{if(canPreview())lens.open()}
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        exporting=savedInstanceState?.getString("export")?.let{File(it)}
        root.setBackgroundColor(Color.TRANSPARENT)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window,false)
        androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).apply{
            systemBarsBehavior=androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        bar.add76(label("×",28).apply{contentDescription="Close scanner";setOnClickListener{back()}},48,50)
        bar.add76(title.apply{gravity=Gravity.CENTER_VERTICAL;letterSpacing=.02f},0,50,1f)
        bar.add76(label("Fit",14).apply{
            tag="scan_framing"
            setOnClickListener{
                settings.edit().putBoolean("Fit",!opt("Fit")).apply()
                setFraming();steady.hold(null);timer=0
                text=if(opt("Fit"))"Fill" else "Fit"
            }
        },54,38,0f,4)
        bar.add76(label("Tools",15,honey108,true).apply{tag="tools109";setOnClickListener{tools()}},54,44)
        counter.setOnClickListener{showScans()}
        bar.add76(counter,84,42,0f,2)
        root.add76(bar)
        preview.addView(surface)
        for(i in 0 until bar.childCount)(bar.getChildAt(i) as? TextView)?.let{if(it.isClickable)it.scanFace()}
        surface.focus={x,y->if(available()){lens.focus(x,y);message("Focus set")}}
        surface.changed={edits[selected]=it;editor()}
        surface.setOnClickListener{if(state==State.RESULT || state==State.TONE)surface.photo?.let(::inspectSheet)}
        controls.pad76(8,6)
        controls.add76(stats,-1,26);controls.add76(guide,-1,29);controls.add76(actions)
        arrange()
        pendingDocument=savedInstanceState?.getString("deskExport")?.let{File(it)}
        host.setBackgroundColor(Color.TRANSPARENT)
        host.addView(root)
        val stage=FrameLayout(this)
        stage.addView(finder,FrameLayout.LayoutParams(-1,-1))
        stage.addView(host,FrameLayout.LayoutParams(-1,-1))
        setContentView(stage)
        host.viewTreeObserver.addOnGlobalLayoutListener{host.scanLegibility()}
        ViewCompat.setOnApplyWindowInsetsListener(host){v,insets->
            val safe=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(safe.left,safe.top,safe.right,safe.bottom);insets
        }
        live()
        if(!permission() && !ScanPixels108.busy())requestPermissions(arrayOf(Manifest.permission.CAMERA),108)
    }
    override fun onSaveInstanceState(outState:Bundle){
        outState.putString("deskExport",pendingDocument?.path);outState.putString("export",exporting?.path);super.onSaveInstanceState(outState)
    }
    private fun permission()=checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED
    internal fun available()=state==State.LIVE && windows.isEmpty() && canPreview()
    internal fun canPreview()=resumed && top && permission() && !ScanPixels108.busy() && !isFinishing
    override fun onResume(){
        super.onResume();resumed=true;guard.run()
    }
    override fun onTopResumedActivityChanged(isTopResumedActivity:Boolean){
        super.onTopResumedActivityChanged(isTopResumedActivity)
        top=isTopResumedActivity
        if(!top)stopLens() else if(canPreview())lens.open()
    }
    override fun onPause(){
        resumed=false;ui.removeCallbacks(guard);stopLens();super.onPause()
    }
    private fun stopLens(){timer=0;steady.hold(null);last=null;lens.close()}
    private var held=false
    private val guard=object:Runnable{
        override fun run(){
            if(!resumed)return
            if(ScanPixels108.busy()){
                if(!held){held=true;stopLens()}
                guide.text="Paused · recording or call in progress"
            }else if(!available()){
                if(canPreview())lens.open()
                else if(state==State.LIVE && !permission())guide.text="Allow camera or import an image"
            }else if(state==State.LIVE){
                if(held){held=false;message("Ready")}
                if(available()){
                    lens.open()
                    if(pendingVoice){pendingVoice=false;trigger(2)}
                }else if(!permission())guide.text="Allow camera or import an image"
            }
            ui.postDelayed(this,450)
        }
    }
    override fun onDestroy(){
        shelf?.closed=true;rangeScreen?.destroy();desk?.destroy();clearFinish();epoch++;lens.destroy();ui.removeCallbacksAndMessages(null);io.shutdown()
        if(original?.parentFile==cacheDir)original?.delete()
        super.onDestroy()
    }
    @Deprecated("Scanner navigation")
    override fun onBackPressed(){back()}
    private fun back(){
        if(shelf!=null){hideShelf();live();return}
        if(!inCapture)desk?.let{it.back();return}
        if(inCapture && state==State.LIVE){resumeDesk(null);return}
        if(state==State.LIVE && captureTool!=null){captureTool=null;message("Standard capture");return}
        when(state){
            State.LIVE->if(timer!=0L){timer=0;message("Cancelled")}else finish()
            State.EDIT->AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setMessage("Discard this unsaved scan?").setNegativeButton("Keep editing",null)
                .setPositiveButton("Discard"){_,_->live()}.float1092()
            State.RESULT->editor()
            State.TONE->showResult(false)
            State.PROOF->exitProof()
            State.LIBRARY->live()
            State.WORK->message("Processing this page…")
        }
    }
    internal fun message(text:String){guide.text=text;lastMessage=SystemClock.elapsedRealtime()}
    private fun toast(text:String){Toast.makeText(this,text,Toast.LENGTH_SHORT).show()}
    internal fun gestureUnavailable(){
        settings.edit().putBoolean("Palm",false).apply();message("Hand detection unavailable")
    }
    private fun live(){
        captureTool=null
        clearFinish()
        if(original?.parentFile==cacheDir)original?.delete()
        original=null;source=null;edits.clear();papers=emptyList();last=null;timer=0;selected=0
        state=State.LIVE
        arrange();setFraming()
        finder.visibility=View.VISIBLE
        surface.apply{edit=null;photo=null;this.papers=emptyList();invalidate()}
        lens.gesture=opt("Palm")
        stats.text="EDGE DETECTION   /   AUTO"
        guide.text="Fit the whole page inside the frame"
        count();liveButtons()
        if(canPreview())lens.open()
    }
    private fun liveButtons(){
        actions.removeAllViews()
        val torch=value("Light")
        val mode=value("Mode")
        buttons(key(listOf("Manual","Auto","Batch","Book turns")[mode],mode!=0){choose("Shutter",listOf("Manual","Auto · hold steady","Batch · save and continue","Book turns · hold a spread still"),mode){
            settings.edit().putInt("Mode",it).apply();timer=0;steady.hold(null);liveButtons()
        }},key(listOf("Light off","Auto light","Light on")[torch],torch==2){
            if(!lens.hasFlash())message("No torch available")
            else{settings.edit().putInt("Light",(torch+1)%3).apply();liveButtons()}
        },key("Options"){options()})
        val row=row76()
        row.add76(key("Import"){pick()},0,48,1f,6)
        val ring=FrameLayout(this).apply{
            background=shape76(Color.TRANSPARENT,honey108,40)
            addView(View(context).apply{background=shape76(Color.TRANSPARENT,honey108,40)},FrameLayout.LayoutParams(dp76(54),dp76(54),Gravity.CENTER))
            contentDescription="Capture page"
            setOnClickListener{
                if(!permission())requestPermissions(arrayOf(Manifest.permission.CAMERA),108)
                else if(timer!=0L){timer=0;message("Cancelled")}
                else trigger(value("Timer"))
            }
        }
        row.add76(ring,68,68,0f,10)
        row.add76(key("Voice"){voice()},0,48,1f,6);actions.add76(row)
        if(!inCapture)buttons(key("Import PDF",true){
            if(!lens.taking){
                timer=0
                runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"),51)}
                    .onFailure{toast("No PDF picker available")}
            }
        },key("PDF page editor"){documents(true)},key("Book turns",mode==3){
            settings.edit().putInt("Mode",if(mode==3)0 else 3).apply()
            timer=0;steady.hold(null);liveButtons()
            message(if(mode==3)"Manual shutter" else "Hold an open spread steady, then turn the page")
        })else buttons(key("Cancel rescan"){resumeDesk(null)})
    }
    private fun choose(title:String,items:List<String>,current:Int,select:(Int)->Unit){
        val column=row76(true).apply{pad76(14,14)}
        val dialog=AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setView(ScrollView(this).apply{addView(column)}).create()
        column.add76(label(title.uppercase(),17,honey108,true),-1,44)
        for((index,item) in items.withIndex()){
            val on=current==index
            val button=key(if(on)"✓   "+item else item,on){dialog.dismiss();select(index)}
            button.gravity=Gravity.CENTER_VERTICAL
            button.pad76(18,0)
            button.textSize=12f
            column.add76(button,-1,48,0f,3)
        }
        column.add76(key("Cancel"){dialog.dismiss()},-1,46,0f,3)
        dialog.float1092()
    }
    private var configuring=false
    private fun defaultFilter()=settings.getInt("scanFilter",PaperFinish108.MAGIC)
        .takeIf{it in PageTone108.modes.indices}?:PaperFinish108.MAGIC
    private fun options(){
        configuring=true;timer=0
        val column=row76(true).apply{pad76(16,12)}
        fun draw(){
            column.removeAllViews()
            column.add76(label("CAPTURE OPTIONS",17,honey108,true),-1,48)
            for((key,name) in listOf("Instant" to "Preview detected pages immediately","Restore" to "Clean and align new pages","Meter" to "Focus and expose for paper","Best" to "Best of three frames","Palm" to "Open palm · 3 second delay")){
                column.add76(Switch(this).apply{
                    text=name;setTextColor(Color.WHITE);textSize=15f;isChecked=opt(key)
                    setOnCheckedChangeListener{_,on->settings.edit().putBoolean(key,on).apply();lens.gesture=opt("Palm")}
                },-1,54)
            }
            column.add76(key("Page filter   ·   "+PageTone108.modes[defaultFilter()]){
                val order=PaperFinish108.order
                choose("Capture and batch filter",order.map{PageTone108.modes[it]},order.indexOf(defaultFilter())){i->
                    settings.edit().putInt("scanFilter",order[i]).putBoolean("Restore",order[i]!=0).apply()
                    draw()
                }
            },-1,48,0f,3)
            column.add76(key("Timer   ·   "+value("Timer")+" s"){
                val times=listOf(0,2,5,10)
                choose("Capture delay",times.map{if(it==0)"Off" else "$it seconds"},times.indexOf(value("Timer"))){
                    settings.edit().putInt("Timer",times[it]).apply();draw()
                }
            },-1,48,0f,3)
            column.add76(TextView(this).apply{
                text="Batch saves the largest detected sheet. Lift it between pages. For multiple sheets, use Manual and select a page in Crop.\n\nVoice commands: scan, capture, shoot. Your Android speech service may use a network."
                textSize=14f;setTextColor(cool108);pad76(5,14)
            })
            column.add76(key("Restore defaults"){settings.edit().apply{for(k in settings.all.keys.filterNot{it.startsWith("tone.")})remove(k)}.apply();lens.gesture=false;draw()},-1,48)
        }
        draw()
        val dialog=AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setView(ScrollView(this).apply{addView(column)}).setPositiveButton("Done",null).create()
        dialog.setOnDismissListener{
            configuring=false;steady.hold(null);liveButtons();setFraming()
            bar.findViewWithTag<TextView>("scan_framing").text=if(opt("Fit"))"Fill" else "Fit"
        }
        dialog.float1092()
    }
    internal fun analyzed(f:Sheet108.Frame,ratio:Float,raised:Boolean){
        surface.ratio=ratio;surface.papers=f.papers;surface.invalidate()
        last=f
        val now=SystemClock.elapsedRealtime()
        val page=f.main
        val type=page?.let{Sheet108.format(it.ratio((ratio*1000).toInt(),1000))}?:"Search"
        val count=if(f.papers.size==1)"1 SHEET" else "${f.papers.size} SHEETS"
        val level=f.mean*100/255
        stats.text=if(controls.width in 1..dp76(315))"$count · $type · $level%" else "$count   /   $type   /   LIGHT $level%"
        if(configuring || !hasWindowFocus())return
        lens.adjust(f,value("Light"),opt("Meter"))
        val outside=page!=null && surface.outside(page)
        val stable=if(outside){steady.hold(null);false}else steady.accept(f,now,value("Mode")==3)
        if(autoTimer && timer!=0L && !stable){timer=0;message("Re-align to capture")}
        if(timer!=0L){
            if(now>=timer){timer=0;fire()}else guide.text="Capturing in ${(timer-now+999)/1000} · tap to cancel"
            return
        }
        if(now<nextAllowed)return
        if(raised){lastPalm=now;if(palmReady){palmReady=false;trigger(3);return}}
        if(now-lastPalm>3200)palmReady=true
        if(stable && value("Mode")!=0 && captureTool==null){trigger(value("Timer"),true);return}
        if(now-lastMessage>1400)guide.text=when{
            captureTool!=null->"$captureTool · tap shutter or Import"
            steady.waiting && value("Mode")==3->"Saved · turn the page and hold still"
            steady.waiting->"Saved · lift the page to continue"
            outside->"Move back or tap Fit to see all corners"
            f.tip!="Aligned"->f.tip
            value("Mode")==0->"Page ready · tap the shutter"
            else->"Hold steady"
        }
    }
    private fun trigger(delay:Int,automatic:Boolean=false){
        if(!available() || lens.taking || configuring)return
        autoTimer=automatic
        if(delay>0){timer=SystemClock.elapsedRealtime()+delay*1000L;message("Keep the page in view")}
        else fire()
    }
    private fun fire(){
        if(!available() || lens.taking)return
        steady.hold(last)
        val best=opt("Best")
        message(if(best)"Choosing sharpest frame…" else "Capturing…")
        lens.burst(if(best)3 else 1){files->
            if(files.isEmpty()){message("Camera not ready · try again");return@burst}
            prepare(files,!inCapture && value("Mode")>=2)
        }
    }
    private fun voice(){
        if(!available() || lens.taking)return
        val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
            .putExtra(RecognizerIntent.EXTRA_PROMPT,"Say scan, capture or shoot")
        runCatching{startActivityForResult(i,45)}.onFailure{message("No Android speech service")}
    }
    private val extra by lazy{ScanTools109(this)}
    private var captureTool:String?=null
    private var lastEdit:String?=null
    private fun tools(){
        if(ScanPixels108.busy() || lens.taking || inCapture || shelf!=null)return
        if(state==State.RESULT){
            if(surface.photo!==rendered?.image)showResult(false)
            extra.menu(true,::pageTool);return
        }
        if(state!=State.LIVE)return
        timer=0;steady.hold(null)
        extra.menu(false){name->
            if(state!=State.LIVE)return@menu
            when(name){
                "Website to PDF"->extra.website{b->
                    work("Preparing long screenshot…",{
                        try{ScanPages108.writePage(cacheDir,b)}finally{b.recycle()}
                    }){file->openFlat(file,"Website")}
                }
                "Office to PDF"->AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle("Word, Excel or PowerPoint")
                    .setMessage("Open a DOCX, XLSX or PPTX. Check the PDF before sharing. Some layout details, drawings and charts may change. Formula cells use stored results.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Choose file"){_,_->selectFiles(52)}.float1092()
                "Photos to PDF"->selectFiles(53)
                "Scroll capture"->AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle("Stitch scrolling screenshots")
                    .setMessage("Use Android’s scrolling screenshot and import it, or select 2–10 equal-sized screenshots in order. Detected overlap is trimmed. Other frames are stacked. Check the seams before exporting.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Choose screenshots"){_,_->selectFiles(54)}.float1092()
                "Import PDF"->selectFiles(51)
                "Search scans"->extra.query("Search saved scans","Word or phrase"){findScans(it)}
                else->{captureTool=if(name==captureTool)null else name
                    message(captureTool?.let{"$it · capture or import a page"}?:"Standard capture")}
            }
        }
    }
    private fun selectFiles(code:Int){
        val type=when(code){51->"application/pdf";52->"*/*";else->"image/*"}
        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(type).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,code>=53),code)}.onFailure{toast("Cannot open picker")}
    }
    private fun inputs(code:Int,data:Intent){
        val files=mutableListOf<Uri>()
        data.clipData?.let{clip->for(i in 0 until clip.itemCount)clip.getItemAt(i).uri?.let{files+=it}}
        if(files.isEmpty())data.data?.let{files+=it}
        if(files.isEmpty() || files.size>if(code==54)10 else 100){toast("Choose fewer files");return}
        if(code==54 && files.size==1){
            work("Reading screenshot…",{ScanConvert109.stage(this,files.first())}){openFlat(it,"Scroll capture")}
            return
        }
        if(code==54){
            work("Matching screenshots…",{
                val inputs=mutableListOf<File>()
                try{
                    files.forEach{inputs+=ScanConvert109.stage(this,it)}
                    val stitched=ScanVision109.stitch(inputs)
                    try{ScanPages108.writePage(cacheDir,stitched)}finally{stitched.recycle()}
                }finally{inputs.forEach{it.delete()}}
            },{live();toast("Choose matching screenshots in order")}){file->
                openFlat(file,"Scroll capture")
            }
            return
        }
        val mode=defaultFilter()
        fun build(clean:Boolean){
            work("Preparing PDF…",{
                scanOutput108(this,ScanOutput108.PDF){out->
                    if(code==52){
                        val src=ScanConvert109.stage(this,files.first())
                        try{ScanConvert109.office(src,out)}finally{src.delete()}
                    }else{
                        ScanPdf108(PdfPlan108("DU photos",search=false,numbering="")).save(out,files.size,byteArrayOf(),::scannerReady108){i->
                            val src=ScanConvert109.stage(this,files[i])
                            val b=try{ScanPixels108.decode(src)}finally{src.delete()}
                            try{
                                val page=if(clean){
                                    val paper=ScanPixels108.inspect(b).main?.takeUnless{it.clipped}?:Sheet108.Paper(Sheet108.full,1f,0)
                                    Finish108.render(b,ScanPixels108.identify(b,Correction108(paper)),PaperFinish108.preset(mode),null,restore=mode!=0).image
                                }else b
                                try{scanSheet108(page,false,i+1)}finally{if(page!==b)page.recycle()}
                            }finally{b.recycle()}
                        }
                    }
                }
            },{live();toast("Check file type, size and available storage")}){live();deliver(it,ScanOutput108.PDF)}
        }
        if(code==52)build(false)else AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("${files.size} photos in picker order").setItems(arrayOf("Keep whole photos","Scan each · "+PageTone108.modes[mode])){_,i->build(i==1)}.float1092()
    }
    private fun openFlat(file:File,name:String){
        work("Opening page…",{ScanPixels108.decode(file,8000)},{file.delete();live()}){b->
            val paper=Sheet108.Paper(Sheet108.full,1f,0)
            source=b;original=file;edits=mutableListOf(Correction108(paper,kind=name));papers=listOf(paper);selected=0
            rendered=Finish108(b,emptyList());tones[0]=PageTone108();cleaned[0]=false
            showResult(false)
        }
    }
    private fun findScans(query:String){
        work("Searching saved text and offline OCR…",{
            val scans=folder.listFiles()?.filter{it.extension=="jpg"}?.sortedByDescending{it.name}.orEmpty()
            val matches=mutableListOf<Pair<Int,String>>()
            var failed=0
            for((i,f) in scans.withIndex()){
                scannerReady108()
                val text=runCatching{ScanFiles108.read(f).text}.getOrElse{failed++;""}
                val pos=text.indexOf(query,ignoreCase=true)
                if(pos>=0)matches+=i to ("Scan ${i+1}   ·   "+text.substring(max(0,pos-18),min(text.length,pos+query.length+30)).replace('\n',' '))
            }
            matches to failed
        }){(matches,failed)->
            live()
            AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("${matches.size} matches · $failed unreadable")
                .setItems(matches.map{it.second}.toTypedArray()){_,i->library(matches[i].first)}.setNegativeButton("Close",null).float1092()
        }
    }
    private fun pageTool(name:String){
        val page=rendered?:return
        val image=page.image
        val w=image.width;val h=image.height
        fun fail(){showResult(false);message("Could not finish · check the source")}
        fun transform(change:(IntArray)->Unit){
            work("Applying $name…",{
                val p=ScanVision109.pixels(image)
                change(p);scannerReady108()
                Bitmap.createBitmap(p,w,h,Bitmap.Config.ARGB_8888)
            },::fail){result->
                rendered=page.copy(image=result);draft=null;lastEdit=name;showResult(false)
                message("$name · Save before changing filters")
            }
        }
        when(name){
            "Sign & stamp"->Sign1092(this,image,io){marks->
                work("Applying marks…",{Seal1092.applyTo(image,marks)},::fail){out->
                    rendered=page.copy(image=out);draft=null;lastEdit="Signed copy";showResult(false)
                    message("Save or share your copy before changing filters")
                }
            }.open()
            "Handwriting"->work("Reading English handwriting offline…",{
                Pen1091.read(this,image)
            },{showResult(false);message("Check for clear lines · crop to a smaller section and retry")}){reading->
                showResult(false)
                extra.inkReview(image,reading){text->draft=text;reviewCopy(text,null)}
            }
            "Fold repair"->{
                val edit=current
                val raw=source?:return
                work("Measuring shadows and bent lines…",{
                    val corrected=ScanPixels108.correct(raw,edit)
                    try{
                        val pixels=ScanVision109.pixels(corrected)
                        val cw=corrected.width;val ch=corrected.height
                        FoldRepair1091.repair(pixels,cw,ch,true,::scannerReady108)
                        val marks=Paper108.inspect(pixels,cw,ch).toMutableList()
                        val (angle,shift)=PaperGeometry109.finish(pixels,cw,ch,PaperFinish108.preset(PaperFinish108.MAGIC),
                            abs(edit.skew)<.05f,marks,::scannerReady108)
                        val extraShift=FoldRepair1091.unbend(pixels,cw,ch,::scannerReady108)
                        corrected.setPixels(pixels,0,cw,0,0,cw,ch)
                        Finish108(corrected,marks,alignment=max(shift,extraShift),tilt=angle)
                    }catch(t:Throwable){corrected.recycle();throw t}
                },::fail){copy->
                    showResult(false)
                    extra.foldReview(image,copy.image){
                        rendered=copy;draft=null;lastEdit="Fold repair"
                        cleaned[selected]=true;tones[selected]=PaperFinish108.preset(PaperFinish108.MAGIC)
                        showResult(false)
                    }
                }
            }
            "Read QR"->work("Reading QR code…",{ScanVision109.qr(image)},::fail){text->
                showResult(false)
                AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("QR code")
                    .setView(ScrollView(this).apply{addView(TextView(context).apply{setTextIsSelectable(true);this.text=text.ifBlank{"No QR found. Try Natural with a white margin."};pad76(22,16)})})
                    .setPositiveButton("Close",null).float1092()
            }
            "Count objects"->work("Counting separate objects…",{ScanVision109.objects(image)},::fail){(marked,n)->
                showResult(false)
                AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("$n objects · estimate")
                    .setMessage("Use separate objects on a plain, contrasting surface. Clipped shapes are excluded.")
                    .setView(ImageView(this).apply{setImageBitmap(marked);adjustViewBounds=true})
                    .setPositiveButton("Close",null).float1092()
            }
            "Smart eraser"->extra.erase(image){box,words->
                transform{p->
                    val regions=if(words){
                        val ink=mutableListOf<Ink108>();ScanRead108.local(image,ink)
                        ink.map{Rect((it.x*w).toInt(),(it.y*h).toInt(),(it.r*w).toInt(),(it.b*h).toInt())}
                            .filter{Rect.intersects(box,it)}.onEach{it.inset(-2,-2)}.ifEmpty{listOf(box)}
                    }else listOf(box)
                    regions.forEach{ScanVision109.patch(p,w,h,it.left,it.top,it.right,it.bottom,::scannerReady108)}
                }
            }
            "Remove answers"->AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Clear blue and red ink?")
                .setMessage("Matching printed colours and signatures can also disappear. For black or pencil answers choose a scan of the same blank form. All extra writing can be removed. Compare before saving.")
                .setNeutralButton("Blank form"){_,_->pick(blank=true)}
                .setNegativeButton("Cancel",null).setPositiveButton("Clear ink"){_,_->transform{ScanVision109.improve(it,name,::scannerReady108)}}.float1092()
            "Blueprint","Old photo"->work("Processing $name…",{
                val raw=ScanPixels108.correct(requireNotNull(source),current)
                try{
                    val p=ScanVision109.pixels(raw)
                    ScanVision109.improve(p,name,::scannerReady108)
                    Bitmap.createBitmap(p,raw.width,raw.height,Bitmap.Config.ARGB_8888)
                }finally{raw.recycle()}
            },::fail){b->rendered=Finish108(b,emptyList());draft=null;lastEdit=name;showResult(false)}
            "Protect PDF"->password109{pass->
                work("Protecting copy…",{
                    scanOutput108(this,ScanOutput108.PDF,true){file->
                        ScanConvert109.protect(this,file,pass){tmp->
                            ScanPdf108(PdfPlan108("DU scan",search=false,numbering="")).save(tmp,1,byteArrayOf(),::scannerReady108){scanSheet108(image,false,1)}
                        }
                    }
                },::fail){showResult(false);deliver(it,ScanOutput108.PDF)}
            }
            "PowerPoint","Word + original"->{
                val kind=if(name=="PowerPoint")ScanOutput108.SLIDES else ScanOutput108.WORD
                work("Preparing $name…",{
                    scanOutput108(this,kind){file->
                        val pic=ScanFiles108.encode(image,94)
                        if(kind==ScanOutput108.SLIDES)ScanSlides109.write(file,1){pic}
                        else{
                            val words=mutableListOf<Ink108>()
                            val text=ScanRead108.local(image,words).text
                            OfficeCopy108.write(file,kind,1,photo=pic){ScanLayout108.analyse(words).parts.ifEmpty{OfficeCopy108.parse(text)}}
                        }
                    }
                },::fail){showResult(false);deliver(it,kind)}
            }
            else->{
                edits[selected]=current.copy(kind=name)
                val profile=when(name){
                    "Bank card"->{
                        edits[selected]=current.copy(ratio=if(w>=h)1.586f else .6305f)
                        PageTone108(6,sharp=12)
                    }
                    "Certificate"->PageTone108(6,noise=14,sharp=10)
                    "Contract"->PageTone108(5,sharp=28,bleed=24)
                    "Exam paper"->PageTone108(4,sharp=12,shadow=35)
                    "Whiteboard"->PageTone108(6,white=60,light=55)
                    "Slides"->PageTone108(8,contrast=14,sharp=6)
                    else->PageTone108(4,contrast=18,sharp=25)
                }
                result(profile,restore=true)
            }
        }
    }
    private fun translateCopy(panel:ProofPage108){
        val text=panel.editor.text.toString()
        extra.languages(text){from,to->
            val dialog=AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("Translating on device…")
                .setMessage("Downloading missing language packs over Wi-Fi.").setNegativeButton("Cancel",null).float1092()
            io.execute{
                val translated=runCatching{extra.translate(text,from,to)}
                ui.post{
                    if(isDestroyed || isFinishing || !dialog.isShowing || proof!==panel)return@post
                    dialog.dismiss()
                    translated.onSuccess{copy->
                        val field=EditText(this).apply{setText(copy);isSaveEnabled=false;minLines=4;maxLines=12}
                        AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                            .setTitle("Translation · $to").setView(field)
                            .setNegativeButton("Close",null).setPositiveButton("Use text"){_,_->panel.editor.setText(field.text)}
                            .setNeutralButton("Copy"){_,_->getSystemService(android.content.ClipboardManager::class.java)
                                .setPrimaryClip(android.content.ClipData.newPlainText("Translation",field.text.toString()))}.float1092()
                    }.onFailure{toast("Check Wi-Fi and language pack availability")}
                }
            }
        }
    }

    private fun pick(angle:Boolean=false,blank:Boolean=false){
        if(!ScanPixels108.busy() && !lens.taking)runCatching{
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),if(blank)55 else if(angle)47 else 44)
        }.onFailure{message("No photo picker available")}
    }
    private fun removeUsingBlank(uri:Uri){
        val page=rendered?:return
        val image=page.image
        val w=image.width;val h=image.height
        work("Checking printed lines against blank…",{
            val file=ScanConvert109.stage(this,uri)
            val raw=try{ScanPixels108.decode(file)}finally{file.delete()}
            val blank=try{
                val outline=ScanPixels108.inspect(raw).main?.takeIf{!it.clipped && it.area>.25f}
                    ?:Sheet108.Paper(Sheet108.full,1f,0)
                require(abs(outline.ratio(raw.width,raw.height)*h/w-1)<.055f)
                Finish108.render(raw,Correction108(outline),PageTone108(PaperFinish108.MAGIC),restore=true).image
            }finally{raw.recycle()}
            val reference=try{
                val resized=Bitmap.createScaledBitmap(blank,w,h,true)
                try{ScanVision109.pixels(resized)}finally{if(resized!==blank)resized.recycle()}
            }finally{blank.recycle()}
            val pixels=ScanVision109.pixels(image)
            val changed=AnswerSheet109.clear(pixels,reference,w,h,::scannerReady108)
            require(changed>0 && changed<w*h/8)
            Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888)
        },{showResult(false);message("No reliable match · check alignment or use Smart eraser")}){result->
            showResult(false)
            val view=PageView108(this).apply{display(result)}
            val container=FrameLayout(this).apply{addView(view,FrameLayout.LayoutParams(-1,dp76(resources.configuration.screenHeightDp/2)))}
            AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Check all printed text · pinch to zoom")
                .setView(container).setNegativeButton("Discard",null)
                .setPositiveButton("Use copy"){_,_->
                    rendered=page.copy(image=result);draft=null;lastEdit="Answers cleared";showResult(false)
                }.float1092()
        }
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(code==55){
            if(result==RESULT_OK && state==State.RESULT)data?.data?.let(::removeUsingBlank)
            return
        }
        if(code in 52..54){
            if(result==RESULT_OK && data!=null && state==State.LIVE)inputs(code,data)
            return
        }
        if(code==51){
            if(result==RESULT_OK && (state==State.LIVE || shelf!=null))data?.data?.let{hideShelf();openPdf(it)}
            return
        }
        if(code==50){
            if(result==RESULT_OK)data?.data?.let{desk?.office?.verify(it)}
            return
        }
        if(code==49){
            if(result==RESULT_OK && data!=null){
                val list=mutableListOf<Uri>()
                data.data?.let{list+=it}
                data.clipData?.let{clip->for(i in 0 until clip.itemCount)clip.getItemAt(i).uri?.let{list+=it}}
                desk?.imported(list.distinct())
            }
            return
        }
        if(code==48){
            val file=pendingDocument?:return
            pendingDocument=null
            if(file.parentFile!=cacheDir || !file.name.startsWith("desk108-"))return
            val target=data?.data
            if(result!=RESULT_OK || target==null){file.delete();return}
            io.execute{
                val ok=runCatching{
                    scannerReady108()
                    file.inputStream().use{src->requireNotNull(contentResolver.openOutputStream(target,"wt")).use{sink->copyScan108(src,sink,::scannerReady108)}}
                }.isSuccess
                file.delete()
                ui.post{toast(if(ok)"Document exported" else "Export failed · please retry")}
            }
            return
        }
        if(result!=RESULT_OK || data==null)return
        if(code==45){
            pendingVoice=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.any{
                Regex("\\b(scan|capture|shoot)\\b",RegexOption.IGNORE_CASE).containsMatchIn(it)
            }==true
            if(!pendingVoice)message("Say scan, capture or shoot")
            return
        }
        val uri=data.data?:return
        if(code==44)importPhoto(uri)
        if(code==47 && state==State.RESULT)importPhoto(uri,true)
        if(code==46)exporting?.let{file->
            if(file.parentFile!=folder || file.extension!="jpg")return
            io.execute{
                val ok=runCatching{file.inputStream().use{input->requireNotNull(contentResolver.openOutputStream(uri)).use{input.copyTo(it)}}}.isSuccess
                ui.post{toast(if(ok)"JPEG exported" else "Export failed")}
            }
        }
    }
    private fun <T> work(label:String,job:()->T,onError:(()->Unit)?=null,finishJob:(T)->Unit){
        if(ScanPixels108.busy()){message("Paused for recording");return}
        val token=++epoch
        state=State.WORK;timer=0
        arrange()
        guide.text=label;actions.removeAllViews()
        io.execute{
            val result=runCatching{job()}
            ui.post{
                if(token!=epoch || isDestroyed || isFinishing)return@post
                result.onSuccess(finishJob).onFailure{
                    if(onError!=null){onError();return@post}
                    if(source!=null && edits.isNotEmpty())editor() else live()
                    message("Could not finish · please retry")
                }
            }
        }
    }
    internal fun importPhoto(uri:Uri,angle:Boolean=false){
        work("Reading photograph…",{
            val file=File.createTempFile("picked108",".photo",cacheDir)
            try{
                requireNotNull(contentResolver.openInputStream(uri)).use{input->
                    file.outputStream().use{out->
                        copyScan108(input,out,::scannerReady108)
                    }
                }
                file
            }catch(e:Exception){file.delete();throw e}
        }){if(angle)result(recipe,false,it) else prepare(listOf(it),false)}
    }
    private data class Candidate(val file:File,val image:Bitmap,val frame:Sheet108.Frame)
    private fun prepare(files:List<File>,batch:Boolean){
        work("Finding edges and reading direction…",{
            var best:Candidate?=null
            try{
                for(file in files){
                    val b=ScanPixels108.decode(file)
                    val frame=ScanPixels108.inspect(b)
                    if(frame.sharp>(best?.frame?.sharp?:-1.0)){
                        best?.image?.recycle();best=Candidate(file,b,frame)
                    }else b.recycle()
                }
                val win=requireNotNull(best)
                val spread=value("Mode")==3 && !inCapture && captureTool==null
                val combined=if(spread && win.frame.papers.size>=2){
                    val q=win.frame.papers.take(2).flatMap{it.q}
                    val x=q.minOf{it.x};val y=q.minOf{it.y};val r=q.maxOf{it.x};val b=q.maxOf{it.y}
                    listOf(Sheet108.Paper(listOf(Sheet108.Pt(x,y),Sheet108.Pt(r,y),Sheet108.Pt(r,b),Sheet108.Pt(x,b)),(r-x)*(b-y),win.frame.mean))
                }else win.frame.papers
                val found=combined.ifEmpty{listOf(Sheet108.Paper(Sheet108.full,1f,win.frame.mean))}
                val options=found.map{Correction108(it)}.toMutableList()
                options[0]=if(spread)options[0].copy(kind="Book") else ScanPixels108.identify(win.image,options[0])
                win to options
            }finally{files.filter{it!=best?.file}.forEach{it.delete()}}
        }){(win,options)->
            source=win.image;original=win.file;edits=options;papers=options.map{it.page};selected=0;tool=0
            val detected=win.frame.main
            when{
                !inCapture && captureTool!=null->{
                    if(captureTool in listOf("Count objects","Read QR","Old photo","Blueprint")){
                        edits=mutableListOf(Correction108(Sheet108.Paper(Sheet108.full,1f,0)))
                        papers=edits.map{it.page}
                    }
                    result(PageTone108(),restore=false)
                }
                batch && detected?.clipped==false && !ScanPixels108.busy()->save(true)
                !batch && !inCapture && opt("Instant") && options.size==1 &&
                    ((detected!=null && !detected.clipped && detected.area>=.14f) ||
                        (detected==null && win.frame.mean>170 && opt("Restore") && value("Mode")!=3)) &&
                    !ScanPixels108.busy()->result()
                else->editor()
            }
        }
    }
    private fun editor(){
        rendered=null;draft=null
        state=State.EDIT;arrange()
        surface.photo=source;surface.edit=current;surface.papers=emptyList();surface.mesh=tool==1;surface.invalidate()
        val aspect=current.aspect(source!!)
        stats.text="${current.kind.uppercase()}   /   ${Sheet108.format(aspect)}   /   ${selected+1} OF ${papers.size}"
        guide.text=when(tool){
            1->"Drag the gold corners and teal handles"
            2->"Adjust the page curve"
            3->"Adjust centre fold"
            4->"Correct barrel or pincushion distortion"
            5->"Straighten text"
            else->if(current.page.q==Sheet108.full)"No clear edge · drag corners to crop" else "Drag corners to refine the crop"
        }
        actions.removeAllViews()
        val tools=listOf("Corners","Mesh","Curve","Fold","Lens","Tilt")
        if(tool>=2){
            val maxValue=when(tool){4->.055f;5->12f;else->.15f}
            val initial=when(tool){2->current.bend;3->current.fold;4->current.lens;else->current.skew}
            actions.add76(SeekBar(this).apply{
                max=200;progress=(100+initial/maxValue*100).roundToInt()
                contentDescription=tools[tool]
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(v:SeekBar,p:Int,fromUser:Boolean){
                        if(!fromUser)return
                        val t=maxValue*(p-100)/100
                        edits[selected]=when(tool){2->current.copy(bend=t);3->current.copy(fold=t);4->current.copy(lens=t);else->current.copy(skew=t)}
                        guide.text=tools[tool]+"   "+if(tool==5)"%.1f°".format(Locale.US,t) else "${p-100}%"
                        surface.edit=current;surface.invalidate()
                    }
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onStopTrackingTouch(v:SeekBar){}
                })
            },-1,40)
        }
        buttons(key(if(restorePage)"Clean on" else "Clean off",restorePage){
            cleaned[selected]=!restorePage;tones.remove(selected);editor()
        },key("Retake"){back()})
        buttons(key("Adjust · "+tools[tool]){choose("Geometry",tools,tool){tool=it;editor()}},
            key("Paper size"){sizes()},key("Rotate"){edits[selected]=current.copy(angle=(current.angle+90)%360);editor()})
        buttons(key(if(edits.size>1)"Sheet ${selected+1}" else "Reset"){
            if(edits.size>1){
                val list=papers.indices.map{"Sheet ${it+1}"}+"Reset current sheet"
                choose("Select document",list,selected){
                    if(it==papers.size)reset() else{
                        selected=it
                        val before=current
                        work("Checking sheet…",{ScanPixels108.identify(source!!,before.copy(angle=0,skew=0f))}){recognized->
                            edits[selected]=recognized;editor()
                        }
                    }
                }
            }else reset()
        },key("Preview",true){result()},key("Save"){save(false)})
    }
    private fun reset(){cleaned[selected]=false;tones.remove(selected);resetAngle();edits[selected]=Correction108(papers[selected],kind=current.kind);tool=0;editor()}
    private fun sizes(){
        val names=listOf("Estimated proportions","A3","A4","A5","US Letter","US Legal","ID card","Square","Full photograph","Passport page","Business card")
        val ratios=listOf(0f,297/420f,210/297f,148/210f,8.5f/11,8.5f/14,53.98f/85.6f,1f,0f,88f/125f,50f/90f)
        choose("Output proportions",names,-1){i->
            if(i==8)edits[selected]=Correction108(Sheet108.Paper(Sheet108.full,1f,0))
            else{
                val r=ratios[i]
                edits[selected]=current.copy(ratio=if(r>0 && current.page.ratio(source!!.width,source!!.height)>1)1/r else r)
            }
            editor()
        }
    }
    private val tones=mutableMapOf<Int,PageTone108>()
    private val cleaned=mutableMapOf<Int,Boolean>()
    private val restorePage get()=cleaned[selected]?:opt("Restore")
    private val angles=mutableMapOf<Int,File>()
    private var adjustment=1
    private var rendered:Finish108?=null
    private var proof:ProofPage108?=null
    private var warnings=false
    private fun clearFinish(){
        lastEdit=null
        angles.values.filter{it.parentFile==cacheDir}.forEach{it.delete()};angles.clear();draftFolder=null;restoredText=null;tones.clear();cleaned.clear();rendered=null;draft=null
    }
    private fun resetAngle(){
        angles.remove(selected)?.takeIf{it.parentFile==cacheDir}?.delete()
    }
    private val recipe get()=tones[selected]?:if(restorePage)PaperFinish108.preset(defaultFilter()) else PageTone108()
    private fun result(next:PageTone108=recipe,adjust:Boolean=false,angle:File?=angles[selected],restore:Boolean=restorePage){
        val edit=current
        val image=source?:return
        if(ScanPixels108.busy()){
            if(angle!=null && angle!=angles[selected])angle.delete()
            if(state==State.WORK && rendered!=null)showResult(adjust)
            message("Paused for recording");return
        }
        work("Rendering page…",{
            Finish108.render(image,edit,next,angle,restore=restore)
        },{
            if(angle!=null && angle!=angles[selected])angle.delete()
            if(rendered==null)editor() else showResult(adjust)
            message("Could not render · check the photo and retry")
        }){page->
            if(angle!=null && page.merged==0){
                if(angle.parentFile==cacheDir)angle.delete();angles.remove(selected)
            }else if(angle!=null)angles[selected]=angle
            lastEdit=null;draft=null;rendered=page;tones[selected]=next;cleaned[selected]=restore;warnings=false
            showResult(adjust)
            if(!inCapture)captureTool?.let{captureTool=null;pageTool(it)}
            if(angle!=null && page.merged==0)message("No safe glare match · try another angle")
        }
    }
    private fun filterStrip(adjust:Boolean){
        val modes=PageTone108.modes
        val row=row76()
        val scroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;addView(row)}
        var selectedKey:View?=null
        for(mode in PaperFinish108.order){
            val active=recipe.mode==mode
            val button=key(modes[mode],active){
                val next=if(adjust)recipe.copy(mode=mode) else PaperFinish108.preset(mode)
                result(next,adjust,restore=mode!=0)
            }
            if(active)selectedKey=button
            row.add76(button,if(mode in 4..6)91 else 72,40,0f,3)
        }
        actions.add76(scroll)
        selectedKey?.let{key->scroll.post{scroll.scrollTo(max(0,key.left-(scroll.width-key.width)/2),0)}}
    }
    private fun inspectSheet(image:Bitmap){
        val dialog=android.app.Dialog(this,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val page=PageView108(this)
        val body=row76(true)
        body.setBackgroundColor(Color.TRANSPARENT)
        body.add76(page,-1,0,1f)
        body.add76(row76().apply{
            add76(key("Fit"){page.fit(false)},0,48,1f,3)
            add76(key("Width"){page.fit(true)},0,48,1f,3)
            add76(key("Done",true){dialog.dismiss()},0,48,1f,3)
        })
        ViewCompat.setOnApplyWindowInsetsListener(body){v,i->
            val safe=i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(safe.left,safe.top,safe.right,safe.bottom);i
        }
        dialog.setContentView(body)
        dialog.setOnDismissListener{page.display(null)}
        dialog.float1092()
        page.display(image)
    }
    private fun showResult(adjust:Boolean){
        val page=rendered?:return
        val image=page.image
        state=if(adjust)State.TONE else State.RESULT
        arrange()
        surface.edit=null;surface.photo=image;surface.papers=emptyList();surface.invalidate()
        stats.text="${image.width} × ${image.height} PX    /    ${current.kind.uppercase()}    /    "+(lastEdit?:PageTone108.modes[recipe.mode]).uppercase()
        guide.text=when{
            page.merged>0->"Two angles combined · compare before saving"
            page.marks.isNotEmpty()->"Check before saving · "+page.alert()
            page.tilt!=0f->"Aligned %.1f°  ·  Tap paper to zoom".format(Locale.US,abs(page.tilt))
            recipe.mode==PaperFinish108.MAGIC->"Tap paper to zoom  ·  Check faint marks"
            recipe.mode==PaperFinish108.PAPER->"Soft paper  ·  Fine writing"
            recipe.mode==PaperFinish108.COLOUR->"Colour detail  ·  Stamps and graphics"
            recipe.mode==PaperFinish108.INK->"Light print  ·  Reduced ink"
            recipe.mode==PaperFinish108.SCREEN->"Screen  ·  Smoother pixels"
            restorePage && page.alignment>0f->"Text straightened · compare before saving"
            restorePage->"Paper cleaned · check faint writing"
            recipe!=PageTone108()->"Enhanced page · original retained"
            else->"Corrected page"
        }
        actions.removeAllViews()
        fun compare(){
            warnings=false
            val before=surface.photo===image
            surface.photo=if(before)source else image;surface.invalidate()
            guide.text=if(before)"Original photograph" else "Corrected page"
        }
        filterStrip(adjust)
        if(!adjust){
            val row=row76()
            fun item(label:String,active:Boolean=false,width:Int=80,action:()->Unit){
                row.add76(key(label,active,action),width,42,0f,3)
            }
            item(if(restorePage)"Clean on" else "Clean off",restorePage){
                result(if(restorePage)PageTone108() else PaperFinish108.preset(defaultFilter()),restore=!restorePage)
            }
            item("Sign & stamp",true,108){pageTool("Sign & stamp")}
            item("New document",width=116){textCopy(image)}
            item("Enhance"){showResult(true)}
            item("Inspect",page.marks.isNotEmpty()){inspect(page)}
            item("Two angles",width=95){glare()}
            item("Zoom"){inspectSheet(surface.photo?:image)}
            actions.add76(HorizontalScrollView(this).apply{addView(row)})
            buttons(key("Crop"){editor()},key("Compare"){compare()},key("PDF / Share"){photoPdf(image){showResult(false)}},key("Save",true){save(false)})
            return
        }
        val names=PageTone108.names
        val currentValue=recipe.values()[adjustment]
        val flip=adjustment==6 || adjustment==8
        val readout=label("$currentValue%",13,honey108,true)
        val row=row76()
        row.add76(key(names[adjustment]+"  ▾"){
            choose("Adjust page",names.drop(1).mapIndexed{i,n->
                val v=recipe.values()[i+1];n+"   ·   "+if(i+1 in listOf(6,8))if(v==1)"On" else "Off" else "$v%"
            },adjustment-1){adjustment=it+1;showResult(true)}
        },142,44,0f,3)
        if(flip){
            row.add76(key(if(currentValue==1)"On" else "Off",currentValue==1){result(recipe.set(adjustment,1-currentValue),true)},0,44,1f,3)
            guide.text=if(adjustment==6)"Up to 2× for scans under 1,800 px" else "Check edge markings after finger cleanup"
        }else{
            row.add76(SeekBar(this).apply{
                max=100;progress=currentValue;contentDescription=names[adjustment]
                progressTintList=android.content.res.ColorStateList.valueOf(honey108);thumbTintList=progressTintList
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(v:SeekBar,p:Int,fromUser:Boolean){if(fromUser)readout.text="$p%"}
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onStopTrackingTouch(v:SeekBar){result(recipe.set(adjustment,v.progress),true)}
                })
            },0,48,1f)
            row.add76(readout,51,46)
        }
        actions.add76(row)
        buttons(key("Auto clean"){result(PageTone108.clean,true)},key("Profiles"){profiles()},key("Reset"){resetAngle();result(PageTone108(),true,restore=false)})
        buttons(key("Compare"){compare()},key("Inspect"){inspect(page)},key("Done",true){showResult(false)})
    }
    private fun inspect(page:Finish108){
        warnings=!warnings
        surface.photo=if(warnings && page.marks.isNotEmpty())page.overlay() else page.image
        surface.invalidate()
        guide.text=when{
            page.marks.isEmpty()->"No obvious obstruction · check fine print"
            warnings->"Retake if covered · "+page.alert()
            else->"Corrected page"
        }
    }
    private fun profiles(){
        val keys=settings.all.keys.filter{it.startsWith("tone.")}.sorted()
        val names=keys.map{it.removePrefix("tone.")}
        choose("Enhancement profiles",listOf("+   Save this look")+names+if(keys.isEmpty())emptyList() else listOf("Remove profile"),-1){i->
            when(i){
                0->{
                    val input=EditText(this).apply{hint="Profile name";isSingleLine=true;filters=arrayOf(android.text.InputFilter.LengthFilter(32))}
                    AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("Save adjustments").setView(input)
                        .setPositiveButton("Save"){_,_->
                            val name=input.text.toString().trim()
                            if(name.isNotEmpty()){
                                settings.edit().putString("tone.$name",recipe.encode()).apply()
                                message("Saved · $name")
                            }
                        }.setNegativeButton("Cancel",null).float1092()
                }
                keys.size+1->choose("Remove profile",names,-1){k->settings.edit().remove(keys[k]).apply();message("Profile removed")}
                else->result(PageTone108.decode(settings.getString(keys[i-1],"").orEmpty()),true)
            }
        }
    }
    private fun glare(){
        if(angles[selected]!=null){
            choose("Two angles",listOf("Remove second image","Keep blend"),-1){if(it==0){resetAngle();result()}}
            return
        }
        AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("Reduce glare")
            .setMessage("Choose another photo of this exact page, upright, taken at a slightly different angle. Keep all corners visible. Only matching highlights are replaced. Compare the result before saving.")
            .setNegativeButton("Cancel",null).setPositiveButton("Choose photo"){_,_->pick(true)}.float1092()
    }
    private var draft:String?=null
    private fun textCopy(image:Bitmap){
        (draft?:restoredText)?.let{reviewCopy(it,null);return}
        work("Aligning words and paragraphs offline…",{
            val words=mutableListOf<Ink108>()
            val reading=ScanRead108.local(image,words)
            FreshCopy108.paragraphs(words,reading.text) to reading.doubt.size
        },{showResult(false);message("Text unavailable · keep the image or retry")}){(text,doubt)->
            showResult(false)
            if(text.isBlank()){message("No printed text found · keep the image");return@work}
            reviewCopy(text,doubt)
        }
    }
    private fun reviewCopy(text:String,doubt:Int?){
        FreshCopy108.review(this,text,doubt){edited,alignment,size,kind->
            draft=edited
            work("Preparing ${kind.label}…",{
                scanOutput108(this,kind){file->
                    if(kind==ScanOutput108.PDF)FreshCopy108.pdf(file,edited,alignment,size)
                    else{
                        val justify=when(alignment){
                            android.text.Layout.Alignment.ALIGN_CENTER->"center"
                            android.text.Layout.Alignment.ALIGN_OPPOSITE->"right"
                            else->"left"
                        }
                        OfficeCopy108.write(file,kind,1,size,justify){OfficeCopy108.parse(edited)}
                    }
                }
            },{showResult(false);message("Could not prepare document")}){file->
                showResult(false);deliver(file,kind)
            }
        }
    }
    private fun deliver(file:File,kind:ScanOutput108){
        val name="DU scan.${kind.ext}"
        deliver108(file,kind,name){
            pendingDocument=file
            runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(kind.mime)
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name),48)}
                .onFailure{file.delete();pendingDocument=null;toast("No document picker available")}
        }
    }
    private fun photoPdf(image:Bitmap,back:()->Unit){
        AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("Print or share this page")
            .setItems(arrayOf("A4 PDF  ·  keep image","Searchable PDF  ·  offline OCR")){_,choice->
                val search=choice==1
                work("Preparing A4 PDF…",{
                    scanOutput108(this,ScanOutput108.PDF){out->
                        ScanPdf108(PdfPlan108("DU scan",search=search,numbering="")).save(out,1,byteArrayOf(),::scannerReady108){
                            scanSheet108(image,search,1)
                        }
                    }
                },{back();message("PDF failed · try the image option")}){file->back();deliver(file,ScanOutput108.PDF)}
            }.float1092()
    }
    internal fun openPdf(uri:Uri){
        if(ScanPixels108.busy() || lens.taking){message("Wait for capture to finish");return}
        val token=++epoch
        state=State.WORK;timer=0;actions.removeAllViews()
        guide.text="Opening PDF…"
        io.execute{
            val display=runCatching{
                contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use{
                    if(it.moveToFirst())it.getString(0) else null
                }
            }.getOrNull()?:uri.lastPathSegment?.substringAfterLast('/')?:"PDF"
            val result=runCatching{ScanStream108.open(this,uri){scannerReady108();check(!isDestroyed && !isFinishing)}}
            runOnUiThread{
                if(token!=epoch || isDestroyed || isFinishing){result.getOrNull()?.close();return@runOnUiThread}
                result.onSuccess{stream->
                    rangeScreen=ScanRange108(this,stream,io,{file->
                        rangeScreen=null
                        if(file==null || ScanPixels108.busy()){file?.delete();live()}else prepare(listOf(file),false)
                    },::deliver,recentPdfs[uri]?.page?:0,{page->
                        recentPdfs.remove(uri)
                        recentPdfs[uri]=RecentPdf108(display,page,stream.count)
                    }).also{it.show()}
                }.onFailure{
                    recentPdfs.remove(uri);live();toast("Check the PDF is unlocked, readable and has room to open")
                }
            }
        }
    }
    private fun textFile()=File(folder,entries[index].nameWithoutExtension+".txt")
    private fun read(image:Bitmap,key:String?=null,openSaved:Boolean=false,hint:String?=null,script:Int=0){
        val file=textFile()
        work(if(key==null)"Reading on device…" else "Reading with Google Cloud Vision…",{
            val saved=if(file.isFile)file.readText() else null
            val review=when{
                openSaved && saved!=null->Reading108(saved,emptyList(),emptyList(),emptyList())
                script==5->Pen1091.read(this,image)
                key==null->ScanRead108.local(image,script=script)
                else->ScanRead108.remote(image,key,hint)
            }
            review to saved
        },{
            libraryControls(image)
            message(if(script==5)"Use clear English lines · crop and retry" else if(script!=0)"Model unavailable · connect to Google Play and retry" else if(key==null)"Recognition failed · try a clearer scan" else "Cloud unavailable · check key, quota and network")
        }){(review,saved)->
            state=State.PROOF
            val panel=ProofPage108(this,review,image,saved)
            proof=panel;preview.addView(panel,FrameLayout.LayoutParams(-1,-1))
            stats.text=if(openSaved)"SAVED TEXT   /   ON DEVICE" else panel.summary()
            guide.text=when{
                script==5->"Check amber letters and all numbers"
                openSaved->"Saved transcript · double tap the page to zoom"
                review.text.isBlank()->"No text found · try a clearer page or cloud OCR"
                review.doubt.isNotEmpty()->"Amber marks uncertain text · tap Review"
                else->"Double tap to zoom · check text before use"
            }
            actions.removeAllViews()
            buttons(key("Layout"){panel.toggle()},key("Review "+review.doubt.size){
                if(!panel.nextDoubt())message("No uncertain spans marked")
            },key("Spelling"){spell(panel)},key("Translate"){translateCopy(panel)})
            buttons(key("Back"){exitProof()},key("Copy all"){
                val text=panel.editor.text.toString()
                if(text.isNotBlank()){
                    val clip=android.content.ClipData.newPlainText("DU Scanner",text)
                    if(Build.VERSION.SDK_INT>=33)clip.description.extras=PersistableBundle().apply{putBoolean("android.content.extra.IS_SENSITIVE",true)}
                    getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(clip)
                    message("Copied to clipboard")
                }
            },key("Save text",true){
                val text=panel.editor.text.toString()
                if(text.isBlank()){message("Enter text first");return@key}
                fun store(){
                    val atomic=android.util.AtomicFile(file)
                    runCatching{
                        val stream=atomic.startWrite()
                        try{stream.write(text.toByteArray());atomic.finishWrite(stream)}
                        catch(e:Exception){atomic.failWrite(stream);throw e}
                    }.onSuccess{panel.baseline=text;message("Saved with this scan")}
                        .onFailure{message("Could not save text")}
                }
                if(file.exists() && panel.dirty)AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                    .setMessage("Replace the saved transcript?").setPositiveButton("Replace"){_,_->store()}
                    .setNegativeButton("Cancel",null).float1092() else store()
            })
        }
    }
    private fun spell(panel:ProofPage108){
        val field=panel.editor
        val text=field.text
        val found=Regex("[a-zA-Z0-9]+").findAll(text).mapNotNull{m->
            Spell108.suggestions(m.value).takeIf{it.isNotEmpty()}?.let{m to it}
        }.toList()
        val (m,words)=found.firstOrNull{it.first.range.last>=field.selectionStart}?:found.firstOrNull()?:run{
            message("No English document suggestions");return
        }
        field.setSelection(m.range.first,m.range.last+1)
        choose("Check · "+m.value,words+"Skip",-1){i->
            if(i==words.size)field.setSelection(m.range.last+1)
            else field.text.replace(m.range.first,m.range.last+1,words[i])
        }
    }
    private fun exitProof(){
        val panel=proof?:return
        fun leave(){
            getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(panel.windowToken,0)
            preview.removeView(panel);proof=null;libraryControls(panel.image)
        }
        if(!panel.dirty)leave() else AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setMessage("Leave without saving this text?").setPositiveButton("Leave"){_,_->leave()}
            .setNegativeButton("Keep editing",null).float1092()
    }
    private fun cloud(image:Bitmap){
        val input=EditText(this).apply{
            hint="Google Cloud Vision API key";isSingleLine=true;isSaveEnabled=false
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            if(Build.VERSION.SDK_INT>=26)importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        val hints=ScanRead108.hints.sortedBy{Locale.forLanguageTag(it).displayLanguage}
        val pick=Spinner(this).apply{
            adapter=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,
                listOf("Auto detect language")+hints.map{Locale.forLanguageTag(it).displayLanguage})
        }
        val fields=row76(true).apply{pad76(16,4);add76(pick,-1,48);add76(input,-1,54)}
        val dialog=AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Handwriting & cloud OCR")
            .setMessage("Send this corrected page to Google Cloud Vision for handwriting or additional scripts? Google may charge your account. Only send documents you have permission to share. The key is used once and is not saved. Offline OCR stays on this device.")
            .setView(fields).setNegativeButton("Cancel",null).setPositiveButton("Send this page"){_,_->
                val key=input.text.toString().trim();input.text.clear()
                if(key.isBlank())message("Cloud Vision key required") else read(image,key,hint=hints.getOrNull(pick.selectedItemPosition-1))
            }.create()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.float1092()
    }
    internal fun verifyDocument(){
        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/pdf"),50)}.onFailure{toast("No PDF picker available")}
    }
    internal fun choosePdfs(){
        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/pdf").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true),49)}
            .onFailure{toast("No document picker available")}
    }
    internal fun captureForDesk(){
        inCapture=true;desk?.root?.visibility=View.GONE;root.visibility=View.VISIBLE
        live();message("Capture the replacement and tap Save")
    }
    private fun resumeDesk(file:File?){
        inCapture=false;state=State.LIBRARY
        clearFinish();source=null
        if(original?.parentFile==cacheDir)original?.delete()
        original=null
        root.visibility=View.GONE
        desk?.let{it.root.visibility=View.VISIBLE;it.captured(file)}
    }
    private fun documents(direct:Boolean=false){
        if(desk!=null)return
        val pos=entries.getOrNull(index)
        if(direct){
            state=State.LIBRARY
            entries=folder.listFiles()?.filter{it.extension=="jpg"}?.sortedByDescending{it.name}.orEmpty()
        }
        val screen=ScanDesk108(this,entries,if(direct)-1 else index,io,{
            desk?.let{host.removeView(it.root)}
            desk=null;root.visibility=View.VISIBLE
            if(direct)live() else library(folder.listFiles()?.filter{it.extension=="jpg"}?.sortedByDescending{it.name}?.indexOf(pos)?.coerceAtLeast(0)?:0)
        }){file,mime,name->
            pendingDocument=file
            runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime)
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name),48)}
                .onFailure{file.delete();pendingDocument=null;toast("No document picker available")}
        }
        desk=screen;root.visibility=View.GONE;host.addView(screen.root)
    }
    private fun libraryControls(image:Bitmap,originalView:Boolean=false){
        state=State.LIBRARY;surface.edit=null;surface.papers=emptyList();surface.photo=image;surface.invalidate()
        val file=entries[index]
        val raw=File(folder,file.nameWithoutExtension+".original")
        stats.text="SCAN ${index+1} / ${entries.size}    ·    ${image.width} × ${image.height}"
        guide.text=(if(originalView)"Original" else "Corrected")+"   ·   "+SimpleDateFormat("d MMM yyyy   HH:mm",Locale.getDefault()).format(Date(file.lastModified()))
        actions.removeAllViews()
        buttons(key("‹  Prev"){library(index-1)},key(if(originalView)"Corrected" else "Original"){library(index,!originalView)},key("Next  ›"){library(index+1)})
        if(!originalView){
            val row=mutableListOf<View>(key("Offline OCR",true){read(image)},key("Scripts"){
                AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle("On device · Google Play may download a model")
                    .setItems((ScanRead108.scripts+"Handwriting · English offline").toTypedArray()){_,i->read(image,script=i)}
                    .setNegativeButton("Cancel",null).float1092()
            },key("Handwriting · Cloud"){cloud(image)}.apply{isSingleLine=false;maxLines=2})
            if(textFile().exists())row.add(key("Saved text"){read(image,openSaved=true)})
            buttons(*row.toTypedArray())
        }
        buttons(key("Documents   ·   Layout, insights & PDF",true){documents()},key("Sign & stamp"){
            Sign1092(this,image,io){marks->
                work("Saving marked copy…",{
                    val copy=Seal1092.applyTo(image,marks)
                    val out=File(folder,SimpleDateFormat("yyyyMMdd-HHmmss-SSS",Locale.US).format(Date())+".jpg")
                    val rawCopy=File(folder,out.nameWithoutExtension+".original")
                    try{
                        (if(originalView && raw.isFile)raw else file).copyTo(rawCopy)
                        scannerReady108()
                        out.outputStream().use{check(copy.compress(Bitmap.CompressFormat.JPEG,96,it))}
                    }catch(t:Throwable){rawCopy.delete();out.delete();throw t}finally{copy.recycle()}
                },{libraryControls(image,originalView);toast("Could not save copy")}){library(0)}
            }.open()
        },key("PDF / Share"){
            photoPdf(image){libraryControls(image,originalView)}
        })
        buttons(key("Camera"){live()},key("Export JPG"){
            exporting=file
            runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/jpeg").addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_TITLE,"DU-"+file.name),46)}.onFailure{message("No export destination available")}
        },key("Delete"){
            AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setMessage("Delete this scan, its original and any saved text?").setNegativeButton("Cancel",null)
                .setPositiveButton("Delete"){_,_->if(file.delete()){raw.delete();android.util.AtomicFile(textFile()).delete();count();library(index)}else message("Delete failed")}.float1092()
        })
    }
    private fun save(batch:Boolean){
        val photo=source?:return
        val edit=current
        val raw=original?:return
        val cached=rendered?.image?.takeIf{state==State.RESULT}
        val profile=recipe;val second=angles[selected];val restore=restorePage
        work("Saving original and corrected page…",{
            val page=cached?:if(!restore && profile==PageTone108() && second==null)ScanPixels108.correct(photo,edit)
                else Finish108.render(photo,edit,profile,second,restore=restore).also{check(second==null || it.merged>0)}.image
            scannerReady108()
            val name=SimpleDateFormat("yyyyMMdd-HHmmss-SSS",Locale.US).format(Date())
            val out=File(folder,"$name.jpg")
            val temp=File(folder,"$name.pending")
            val master=File(folder,"$name.original")
            try{
                temp.outputStream().use{check(page.compress(Bitmap.CompressFormat.JPEG,96,it))}
                scannerReady108();raw.copyTo(master)
                check(temp.renameTo(out))
                if(papers.size==1)draftFolder?.deleteRecursively()
                out
            }catch(e:Exception){master.delete();throw e}
            finally{temp.delete()}
        }){
            count()
            if(inCapture){resumeDesk(it)}else if(!batch && papers.size>1){
                toast("Sheet ${selected+1} saved")
                selected=(selected+1)%papers.size;editor()
            }else{
                nextAllowed=SystemClock.elapsedRealtime()+800
                live();message(if(batch && value("Mode")==3)"Spread saved · turn the page" else if(batch)"Saved · lift the page" else "Saved to Scans")
            }
        }
    }
    private fun library(pos:Int,originalView:Boolean=false){
        entries=folder.listFiles()?.filter{it.extension=="jpg"}?.sortedByDescending{it.name}.orEmpty()
        if(entries.isEmpty()){live();message("No saved scans yet");return}
        index=Math.floorMod(pos,entries.size)
        val file=entries[index]
        val raw=File(folder,file.nameWithoutExtension+".original")
        work("Opening page…",{ScanPixels108.decode(if(originalView)raw else file)}){image->
            libraryControls(image,originalView)
        }
    }
}
