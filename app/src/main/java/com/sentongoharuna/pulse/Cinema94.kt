package com.sentongoharuna.pulse

import android.hardware.camera2.CameraCharacteristics as CC102
import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.camera.view.PreviewView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.util.Locale
import kotlin.math.*

class Cinema94:ComponentActivity(){
    companion object {
        fun open(a:Activity,film:Boolean=false,dockEntry:Boolean=false,tool992:Int=-1){
            if(ModeFaces.session()!=null){Toast.makeText(a,"Finish recording before opening Cinematic",Toast.LENGTH_SHORT).show();return}
            a.startActivity(Intent(a,Cinema94::class.java).putExtra("film961",film).putExtra("dock983",dockEntry).putExtra("tool992",tool992))
        }
    }
    private val ink=0xfff3f6fa.toInt()
    private val dim=0xffadbdc9.toInt()
    private val gold=0xffffc16b.toInt()
    private val mint=0xff78ead0.toInt()
    private val base=0xff080e14.toInt()
    private val panel=0xff121d27.toInt()
    private val edge=0xff334654.toInt()
    private val coral=0xffff544b.toInt()
    private val a get()=this
    private val main=Handler(Looper.getMainLooper())
    private lateinit var finder:PreviewView
    internal lateinit var rig:CineRig94
    private var reviewed95:Pair<java.io.File,String>?=null
    internal fun coachTake95():String?{
        val file=rig.lastFile?:return null
        reviewed95?.takeIf{it.first==file}?.let{return it.second}
        val j=CineMedia94.data(file)
        if(j.optInt("finalizeError")!=0)return "Interrupted. Inspect the original in Takes."
        if(j.optString("state")!="inspected")return "Inspection pending"
        val result=j.optDouble("fileFps",0.0).toInt().toString()+" fps   /   "+j.optInt("fileGaps")+" gaps   /   "+if(j.optBoolean("fileAudio"))"Audio present" else "No audio track"
        val full=result+"\n"+j.optString("sound951","Audio levels unavailable")+
            (if(j.optBoolean("timingWarning"))"\nCheck uneven frame timing and sync in Takes." else "")
        reviewed95=file to full
        return full
    }
    private lateinit var body:LinearLayout
    private lateinit var controls:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var status:TextView
    private lateinit var readout:TextView
    private lateinit var report:TextView
    private lateinit var meterLine:TextView
    private lateinit var rec:FrameLayout
    private lateinit var dot:View
    private lateinit var overlay:Marks
    private lateinit var format:TextView
    private lateinit var footer:TextView
    private val tabs=listOf("Camera","Exposure","Meter","Takes","Focus","Grade","Film")
    internal fun section951()=tabs.getOrElse(tab){"Camera"}
    internal var scene951:String?=null
    internal var balance952:String?=null
    private var tab=0
    @Volatile private var copying99:String?=null
    private var copying:File?=null
    private var ffv=false
    private var logEv104=99
    private var labOutput=false


    private var ndRef=0L to 0
    private val table=mutableListOf<String>()
    private val sensitivity=mutableMapOf<Int,Double>()
    private val chartPoints=mutableMapOf<Int,Double>()

    private var guide=true
    private var card=false
    private var look=false

    private var bindAgain=false
    private fun unit(n:Int)=(n*resources.displayMetrics.density).roundToInt()
    private fun note(s:String){if(!isFinishing&&!isDestroyed)Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
    private fun plate(fill:Int=panel,r:Int=16,line:Int=edge)=GradientDrawable().apply{
        cornerRadius=unit(r).toFloat();setColor(if(modern99&&fill==panel)0x8509131d.toInt()else fill);setStroke(max(1,unit(1)),line)
    }
    private fun row(vertical:Boolean=false)=LinearLayout(this).apply{
        orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        gravity=Gravity.CENTER_VERTICAL;isBaselineAligned=false
    }
    private fun LinearLayout.put(v:View,w:Int=-1,h:Int=-2,weight:Float=0f,m:Int=0){
        addView(v,LinearLayout.LayoutParams(if(w>0)unit(w)else w,if(h>0)unit(h)else h,weight)
            .apply{setMargins(unit(m),unit(m),unit(m),unit(m))})
    }
    private fun title(value:String,size:Int=14,col:Int=ink,bold:Boolean=false)=TextView(this).apply{
        text=value;textSize=size.toFloat();setTextColor(col);gravity=Gravity.CENTER_VERTICAL
        typeface=Typeface.create(if(bold)"sans-serif-medium" else "sans-serif",Typeface.NORMAL)
        fontFeatureSettings="tnum"
    }
    private fun key(name:String,id:String,selected:Boolean=false,fn:()->Unit)=title(name,14,if(selected)gold else ink,true).apply{
        if(id !in listOf("back","glass16","fullRecord","expand","collapse"))
            Cards17.tag(this,Slot17("cinema/key/"+id,name,"Cinematic",true))
        tag="cine94."+id;gravity=Gravity.CENTER;background=plate(if(selected)0xff302719.toInt()else panel,19,if(selected)0xffad8352.toInt()else edge)
        minHeight=unit(48);setPadding(unit(5),unit(4),unit(5),unit(4));isFocusable=true
        if(modern99)Glass992.active(a)?.let{t->
            isSelected=selected
            background=Glass992.outlined(this,Glass992.control(this,t,"buttons",selected),t)
            Glass992.type(this,t)
            if(t.on("labels")){minimumHeight=unit(56);textSize=16f}
        }
        setOnClickListener{Session951.action(a,id);lastUse=SystemClock.elapsedRealtime();WorkflowTouch.action(it);fn()}
    }
    private fun message(name:String,s:String){DevelopUgandaDialogStyler.PlatformPageBuilder(this).setTitle(name).setMessage(s).setPositiveButton("Close",null).show()}
    private fun choose(name:String,options:List<String>,pick:(Int)->Unit){
        if(options.isEmpty()){note("No options reported for this camera");return}
        DevelopUgandaDialogStyler.PlatformPageBuilder(this).setTitle(name).setItems(options.toTypedArray()){_,i->pick(i)}.setNegativeButton("Cancel",null).show()
    }
    private fun confirm(title:String,s:String,ok:String,run:()->Unit){
        AlertDialog.Builder(a).setTitle(title).setMessage(s).setNegativeButton("Cancel",null).setPositiveButton(ok){_,_->run()}.show()
    }
    private var frozen:Bitmap?=null
    private var zoomPatch:Bitmap?=null
    private var assist:Bitmap?=null
    private var scope:Scope942?=null
    private var palette985=0
    private var limit985=250
    private var mode985=0
    private var angle985=123
    private var recordScopes985=false
    private var reference985:Frame942?=null
    private var stats985:TextView?=null
    private var feed:Frame942?=null
    private var readSpot:TextView?=null
    private var spotX=.5f
    private var spotY=.5f
    private var peak=0
    private var zebra=0
    private var ceiling=95
    private var falseColour=false
    private var magnify=false
    private var gain=1
    private var skin=false
    private var kind=0
    private var graded=false
    internal var panel972:TonePanel972?=null
    private var split972=0f
    private var clip972=""
    private var toneLens972:String?=null
    private fun loadLens972(){
        val m=rig.mode?:return
        if(toneLens972==m.lens||rig.rolling||rig.printFilm||!rig.ready)return
        val previous=toneLens972
        toneLens972=m.lens
        if(previous!=null&&rig.tone972!=null)clearGrade()
        if(m.hdr||rig.lookId!=0||rig.tone972!=null||panel972!=null)return
        val saved=duSharedPreferences("du.curves972",0).getString("lens."+m.lens,null)?:return
        val ticket=++mixTicket
        CineMedia94.worker.execute{
            val built=runCatching{
                val p=Tone972.decode(saved)
                p to MonitorCube942(0,100,0,Tone972.Engine(p))
            }.getOrNull()?:return@execute
            main.post{
                if(!isDestroyed&&rig.mode==m&&ticket==mixTicket&&!rig.rolling&&panel972==null){
                    rig.tone972=built.first;rig.toneTable972=built.second;cube=built.second
                    bypass=false;applyLook();refresh()
                }
            }
        }
    }
    private fun toneEditor(page983:Int=0){
        if(rig.tone972?.get("m98.log")==1)return note("Reset DU Log in Grade before editing curves")
        if(rig.mode?.hdr!=false)return note("Open recorded HLG under Takes → Film Studio → Input first.")
        if(rig.printFilm)return note("Select Clean master before changing a printed look.")
        if(!rig.ready&&!rig.rolling)return note("Wait for the lens")
        if(panel972!=null)return
        val snapshot=rig.tone972
        if(power971.profile==2)return note("Use Standard or Endurance for live grading")
        val prior=cube
        val previous=bypass
        val oldLook=look
        if(look)setLook(false)
        val lens=rig.mode?.lens.toString()
        val start=snapshot?:Tone972.base().apply{put("Stock",rig.lookId);put("Mix",rig.mix)}
        val lensKey="lens.$lens"
        val prefs=duSharedPreferences("du.curves972",0)
        val source=if(snapshot==null&&rig.lookId==0)runCatching{Tone972.decode(prefs.getString(lensKey,"")!!)}.getOrDefault(start) else start
        mixTicket++;pending961=false
        // Temporarily clear the settings behind the floating editor without changing
        // the camera session, its crop or the recording controls during a take.
        val clearSide=!rig.rolling && !full && side.tag=="cine94.overlay"
        if(clearSide)side.visibility=View.INVISIBLE
        panel972=TonePanel972(this,source,lensKey,{
            if(!finder.isAvailable972())null else runCatching{finder.bitmap}.getOrNull()
        },{table,wipe->
            split972=wipe
            bypass=table==null
            cube=table
            applyLook()
        }){p,table->
            panel972=null;split972=0f
            if(clearSide)immersive(full)
            if(p!=null&&table!=null){
                rig.tone972=p;rig.toneTable972=table
                rig.lookId=0;rig.shoulder=0;rig.mix=100
                cube=table;bypass=false
            }else{
                rig.tone972=snapshot;cube=prior;bypass=previous
                if(oldLook)setLook(true)
            }
            applyLook();refresh()
        }.also{it.show(page983)}
    }
    private fun PreviewView.isAvailable972()=isShown&&previewStreamState.value==PreviewView.StreamState.STREAMING
    private fun toneButton(id:String="tone972")=key("Tone curves",id,rig.tone972!=null){toneEditor()}
    private fun toneLabel()=rig.tone972?.let{Film104.engine(it)?.scene?:Signature985.label(it)?:Match982.label(it)?:if(it.keys.any{k->k.startsWith(Colour983.prefix)})"DU Colour · "+it["Amount"]+"%" else "DU "+Tone972.names[it["Preset"]?:0]+"  ·  "+it["Amount"]+"%"}
    private var mixTicket=0
    private var cube:MonitorCube942?=null
    private var bypass=false
    internal var shaderActive=false;private set
    internal val scopeReady get()=feed!=null
    private var lastSample=0L
    private var lastUse=SystemClock.elapsedRealtime()
    private var idleSeconds=0
    private var returning965=false
    private var parked=""
    private var heat=0

    private var lab:ImageView?=null
    private var multi=false

    private val rack get()=rig.rack
    private fun level()=if(Build.VERSION.SDK_INT>=29)getSystemService(PowerManager::class.java).currentThermalStatus else 0
    override fun onUserInteraction(){super.onUserInteraction();lastUse=SystemClock.elapsedRealtime()}
    private fun park(reason:String){
        if(rig.rolling)return
        if(::side.isInitialized)immersive(false)
        parked=reason
        if(!rig.suspended)rig.park()
        finder.visibility=View.INVISIBLE
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        clearSample()
    }
    private fun wake(){
        if(jpeg100!=null)return
        if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(android.Manifest.permission.CAMERA),941);return
        }
        if(tab==3)tab=0
        lastUse=SystemClock.elapsedRealtime();parked="";heat=level()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        finder.visibility=View.VISIBLE
        rig.resumeLens();applyLook()
        refresh()
    }
    private fun thermal(){
        val now=SystemClock.elapsedRealtime()
        loadLens972()
        val before=heat
        heat=level()
        power971.read(now,heat)
        val watch=rig.run104
        if(scan104&&(rig.ready||rig.issue.isNotBlank()&&now-lastUse>12000)){
            scan104=false;detect9711()
        }
        if(!rig.suspended)watch.update(rig.mode,rig.audio,rig.fps,projected971(),now)
        val idle104=!rig.rolling&&!rig.stopping&&!rig.suspended&&rig.issue.isBlank()&&rig.mode!=null&&
            hasWindowFocus()&&jpeg100==null&&direct971==null&&panel972==null&&
            lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)&&rig.prefs.getBoolean("recover104",true)
        if(idle104&&rig.ready&&heat<2&&now>=nextBlack104&&finder.isAvailable972()&&rig.mode?.hdr==false){
            nextBlack104=now+3000
            val illuminated=rig.live.iso in 1..640&&rig.live.ns in 1L..18_000_000L&&rig.iso==0
            if(illuminated){
                val thumb=Bitmap.createBitmap(16,16,Bitmap.Config.ARGB_8888)
                try{
                    val texture=(0 until finder.childCount).map{finder.getChildAt(it)}.filterIsInstance<TextureView>().firstOrNull()
                    val frame=runCatching{texture?.getBitmap(thumb)}.getOrNull()
                    if(frame!=null){
                        val p=IntArray(256);thumb.getPixels(p,0,16,0,0,16,16)
                        watch.blackSample(p.all{it and 0x00ffffff==0})
                    }
                }finally{thumb.recycle()}
            }else watch.blackSample(false)
        }
        if(watch.stalled(now,idle104,finder.isAvailable972()&&!watch.blank)){
            rig.bind();note("Reconnecting preview · ${watch.retries}/2");return
        }
        val pressure104=rig.prefs.getBoolean("adaptive104",true)&&(watch.budget.reduce(now)||heat>=2||rig.pcm33?.receipt?.flow?.lagging()==true)
        val reduce=rig.rolling&&panel972==null&&!rig.printFilm&&(pressure104||power971.loaded||power971.slow||rig.pcm33?.session?.let{it.priority&&it.congested}==true)
        if(reduce!=reduced9711){reduced9711=reduce;applyLook()}
        if(!reduce)overload995=0L else if(overload995==0L)overload995=now
        // Drop optional overlays first. Shrink only under sustained pressure.
        adaptMonitor9712(reduce&&(heat>=3||now-overload995>=if(pressure104)1500L else 6000L))
        if(rig.rolling&&!rig.stopping&&IslandAppCallState.current84()?.active()==true){
            rig.stopReason="Call interruption";rig.stop();note("Saving before the call")
        }
        if(rig.rolling&&!rig.stopping&&Safety9712.progressExpired(now,rig.started,rig.lastProgress)){
            rig.stopReason="No recorder progress";rig.stop();note("Recorder stopped responding. Check the last file.")
        }
        val desired=rig.optics.width(heat)
        if(!rig.rolling&&!rig.suspended&&rig.ready&&rig.previewWidth!=desired&&!rack.pulling&&!rig.optics.tapping&&rack.request==null){
            rig.previewWidth=desired;rig.bind()
        }
        if(rig.rolling&&!rig.stopping&&rig.pcm33?.session?.direct!=true&&CineMedia94.dir(a).usableSpace<=Engine971.guard(projected971())){
            rig.stopReason="Storage reserve";rig.stop();note("Saving before storage runs out")
        }
        if(rig.rolling)lastUse=now
        val action=Heat942.action(heat,rig.rolling,idleSeconds>0&&now-lastUse>idleSeconds*1000L,tab==3)
        when{
            action==Heat942.Action.PAUSE&&!rig.suspended->{
                park(if(tab==3)"Library" else "Idle")
                refresh()
            }
            before!=heat->{
                if(heat>=2)clearSample()
                applyLook();refresh()
            }
        }
    }
    private fun clearSample(){
        light102=null;assist=null;zoomPatch=null;feed=null;rig.meter=null;scene951=null;balance952=null;scope?.data=null
        scope?.invalidate();readSpot?.text="Paused";lab?.setImageDrawable(null)
        overlay.invalidate()
    }
    private fun clearGrade(){
        clip972=""
        rig.tone972=null;rig.toneTable972=null;pending961=false;mixTicket++;cube=null;rig.lookId=0;rig.shoulder=0;rig.mix=100;bypass=false;applyLook()
    }
    private fun grade(id:Int){
        if(rig.printFilm||rig.rolling)return
        if(rig.mode?.hdr!=false){note("Choose SDR for live looks. Review saved HLG in Takes.");return}
        if(rig.suspended||power971.profile==2){note("Resume the camera and check Battery saver.");return}
        if(look)setLook(false)
        bypass=false
        pending961=true
        val ticket=++mixTicket
        val amount=rig.mix;val roll=rig.shoulder
        if(id==0&&roll==0){clearGrade();refresh();return}
        CineMedia94.worker.execute{
            val result=MonitorCube942(id,amount,roll)
            main.post{
                if(!isDestroyed&&ticket==mixTicket){
                    pending961=false
                    if(rig.rolling||rig.printFilm)return@post
                    val previous=cube
                    rig.tone972=null;rig.toneTable972=null;cube=result;rig.lookId=id
                    if(Film961.valid(id)&&amount>0)rig.prefs.edit().putInt("film961",id).putInt("mix961",amount).apply()
                    applyLook();refresh()
                    if(previous!=null && Build.VERSION.SDK_INT>=33 && shaderActive && split972==0f &&
                        !power971.slow && IconDock973.allowed() && rig.prefs.getBoolean("fade32",true)){
                        val fade=runCatching{result.fadeFrom(previous)}.getOrNull()?:return@post
                        val state=effectTicket
                        fun frame(n:Int){
                            if(state!=effectTicket||ticket!=mixTicket||isDestroyed||cube!==result)return
                            if(n==10||rig.rolling||power971.slow||panel972!=null){applyLook();return}
                            val t=n*.1f
                            runCatching{finder.setRenderEffect(fade(t*t*(3-2*t)))}.onFailure{applyLook();return}
                            main.postDelayed({frame(n+1)},28L)
                        }
                        frame(0)
                    }
                }
            }
        }
    }
    private val depth32=Depth32()
    private var effectTicket=0
    private var health98:TextView?=null
    private fun recordButton98(){
        val session=rig.pcm33?.session
        if(rig.rolling && session?.armed==true){
            session.pre.keep()
            refresh()
        }else if(rig.rolling)rig.stop() else if(rig.suspended)wake() else begin()
    }
    private var reduced9711=false
    private fun applyLook(){
        effectTicket++
        rig.monitorBypass=bypass||power971.profile==2||reduced9711
        shaderActive=false
        if(Build.VERSION.SDK_INT>=31)finder.setRenderEffect(null)
        if(rig.monitorBypass||rig.mode?.hdr!=false)return
        if(look){setLook(true);return}
        val active=cube
        if(Build.VERSION.SDK_INT>=33)shaderActive=runCatching{
            val effect=active?.effect(split972*finder.width)
            val useDepth=depth32.matte!=null && !power971.slow && !rig.rolling && !rig.printFilm && panel972==null
            finder.setRenderEffect(if(useDepth)runCatching{depth32.compose(effect,contentRect())}.getOrDefault(effect) else effect)
            active!=null
        }.getOrDefault(false)
    }
    private val thumbs=mutableMapOf<Int,TextView>()
    private var full=false
    private var fill983=true
    private var dock983=false
    private fun filled983()=fill983 && rig.squeeze==1f && (modern99 || dock983 || LensGlass16.mix(a).cinema)
    private lateinit var fly:LinearLayout
    private lateinit var side:LinearLayout
    private lateinit var fullRecord:TextView

    private fun immersive(value:Boolean){
        if(modern99){clean99=value;show99();return}
        full=value
        side.visibility=if(value)View.GONE else View.VISIBLE
        fly.visibility=if(value)View.VISIBLE else View.GONE
    }
    private val carousel993=mutableMapOf<Int,TextView>()
    private fun carousel993(){
        val strip=row()
        val lut=opt99("rail993")==1
        val choices=if(lut)1 until Film961.FIRST else Film961.FIRST until Prism942.names.size
        val change=key(if(lut)"LUTs ⇄" else "Stocks ⇄","rail993"){set99("rail993",if(lut)0 else 1);refresh()}.apply{textSize=11f}
        for(at in choices){
            val tile=key(Prism942.names[at].removePrefix("DU "),"thumb993$at",rig.lookId==at){
                if(editable961()){
                    if(!lut)family961=(at-Film961.FIRST)/3
                    rig.shoulder=0;if(rig.mix==0)rig.mix=100;grade(at)
                }
            }.apply{textSize=11f;maxLines=2;gravity=Gravity.CENTER}
            carousel993[at]=tile;strip.put(tile,112,86,m=2)
        }
        val rail=HorizontalScrollView(a).apply{
            addView(strip);isHorizontalScrollBarEnabled=true
            post{carousel993[rig.lookId]?.let{scrollTo(max(0,it.left-width/2),0)}}
        }
        body.put(row().apply{put(change,80,88);put(rail,0,90,1f)})
    }
    private fun thumbnails(pixels:IntArray,w:Int,h:Int){
        if(heat>0||power971.risk||power971.profile==2||tab !in 5..6||full)return
        val cols=if(power971.slow)16 else 32
        val rows=cols*3/4
        for((id,v) in thumbs.asSequence()+carousel993.asSequence()){
            if(!v.getLocalVisibleRect(Rect()))continue
            val image=Bitmap.createBitmap(cols,rows,Bitmap.Config.ARGB_8888)
            val height=minOf(h,w*3/4)
            val width=height*4/3
            val data=IntArray(cols*rows){i->
                val c=pixels[((h-height)/2+i/cols*height/rows)*w+(w-width)/2+(i%cols)*width/cols]
                Prism942.rgb(Color.red(c)/255.0,Color.green(c)/255.0,Color.blue(c)/255.0,id,100,0)
            }
            image.setPixels(data,0,cols,0,0,cols,rows)
            if(tab==6){
                val thumb=android.graphics.drawable.BitmapDrawable(resources,image).apply{
                    setBounds(0,0,unit(54),unit(40))
                }
                v.setCompoundDrawables(null,thumb,null,null)
                continue
            }
            val d=android.graphics.drawable.BitmapDrawable(resources,image).apply{setBounds(0,0,unit(32),unit(24))}
            v.setCompoundDrawables(d,null,null,null)
        }
    }
    private var family961=1
    private var pending961=false
    private fun editable961():Boolean{
        if(rig.printFilm){note("Choose Clean master in Film to change your stock or preview.");return false}
        if(rig.rolling||pending961){note("Wait for the current operation");return false}
        if(rig.suspended||rig.mode?.hdr!=false){
            note("Live film requires an active SDR camera. Grade saved HLG in Colour Studio.");return false
        }
        return true
    }
    private fun film104(group:Int=-1){
        val current=rig.tone972.orEmpty()
        val chosen=current[Film104.prefix+"Scene"]?:-1
        val active=Film104.names.getOrNull(chosen)
        val hdr=rig.mode?.hdr==true
        val frame=rig.mode
        panel966("Film Engine 2.0",when{
            hdr->"HLG10   /   Wide-gamut master"
            rig.printFilm->"Print active   /   Switch to Clean to edit"
            else->"SDR   /   "+(active?:"Choose a starting look")
        }){d->
            if(hdr){
                box966("01    /    CAPTURE","Keep HEVC HLG10 selected. Make a short take. Check the file report for verified HLG10.")
                box966("02    /    DU LOG","In Takes, choose DU Log Lab work copy for a scene-relative 16-bit FFV1 intermediate. This software curve uses the HLG signal.")
                box966("03    /    DEVELOP","Choose DU Log to HLG 10-bit for exposure adjustment in DU Log and a verified 10-bit HLG ProRes copy.")
                put(key("View takes","hlg104"){d.dismiss();tab=3;park("Library");refresh()})
                return@panel966
            }
            if(rig.printFilm){put(key("Clean master","clean104"){d.dismiss();rig.setPrintFilm(false)});return@panel966}
            if(current["m98.log"]==1){box966("Software Log 1","Reset the SDR Log curve in Grade before adding creative processing.");return@panel966}
            val draft=(rig.tone972?:Tone972.base().apply{put("Stock",rig.lookId);put("Mix",rig.mix)}).toMutableMap()
            fun apply104(){
                if(!rig.ready||rig.mode!=frame||rig.rolling){note("Wait for this camera to be ready");return}
                d.dismiss()
                val ticket=++mixTicket
                val params=draft.toMap()
                pending961=true
                CineMedia94.worker.execute{
                    val built=runCatching{MonitorCube942(0,100,0,Tone972.Engine(params))}.getOrNull()
                    main.post{
                        if(isDestroyed||isFinishing||mixTicket!=ticket)return@post
                        pending961=false
                        if(rig.mode!=frame||rig.rolling||built==null)return@post note("Camera changed. Select the look again.")
                        use982(params,built)
                    }
                }
            }
            if(group<0||active==null){
                fun preset(i:Int)=key(Film104.names[i],"scene104.$i",i==chosen){
                    draft.putAll(Film104.preset(i));draft["Amount"]=100;apply104()
                }
                for(i in 0..4 step 2)duo966(preset(i),preset(i+1))
                put(preset(6),m=3)
                if(active!=null){
                    duo966(key("Tune look","tune104",true){d.dismiss();film104(0)},key("Remove finish","remove104"){
                        draft.keys.removeAll{it.startsWith(Film104.prefix)}
                        if(draft==Tone972.base()){d.dismiss();clearGrade();refresh()}else apply104()
                    })
                    put(key("Remember grade on this lens","remember104"){
                        duSharedPreferences("du.curves972",0).edit().putString("lens."+frame?.lens,Tone972.encode(current)).apply()
                        note("Lens grade saved")
                    },m=3)
                }
                box966("MONITOR    /    CLEAN MASTER","Looks stack over the current grade. Choose Film → Print to video to bake SDR. Use Takes → Develop with saved curves for a separate copy.")
                put(key("Forget saved lens grade","forget104"){
                    duSharedPreferences("du.curves972",0).edit().remove("lens."+frame?.lens).apply()
                    note("Lens memory cleared. Current view unchanged.")
                },m=3)
            }else{
                val sets=listOf(listOf(0,1,2,4,3),listOf(5,6,7,8),listOf(9,10,11))
                val tabs=row()
                for((i,label) in listOf("Tone","Film","Lens").withIndex())tabs.put(key(label,"tab104.$i",i==group){d.dismiss();film104(i)},0,-2,1f,2)
                put(tabs)
                for(index in sets[group]){
                    val name=Film104.controls[index]
                    val code=Film104.prefix+name
                    val label=title("$name     "+draft[code],14,ink,true)
                    put(label,m=3)
                    put(SeekBar(a).apply{
                        tag="cine94.f104.$index"
                        max=100;progress=draft[code]?:0
                        progressTintList=android.content.res.ColorStateList.valueOf(mint)
                        thumbTintList=android.content.res.ColorStateList.valueOf(gold)
                        setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                            override fun onStartTrackingTouch(bar:SeekBar){}
                            override fun onStopTrackingTouch(bar:SeekBar){}
                            override fun onProgressChanged(bar:SeekBar,value:Int,fromUser:Boolean){
                                draft[code]=value;label.text="$name     $value"
                            }
                        })
                    },-1,38)
                }
                duo966(key("Reset preset","reset104"){draft.putAll(Film104.preset(chosen));apply104()},
                    key("Apply to view","apply104",true){apply104()})
                put(title("Apply this tab before changing tabs. Close discards its changes.",12,dim),m=5)
            }
        }
    }

    private fun run104(){
        val watch=rig.run104
        val result=watch.result
        val bits=projected971()
        panel966("Recording checks",rig.mode?.let{it.label+"   /   "+it.name+"   /   "+it.profile}?:"Waiting for camera"){d->
            val stream=rig.ready&&!watch.blank&&finder.isAvailable972()&&SystemClock.elapsedRealtime()-watch.seen in 0..2200
            box966(if(stream&&result.ok)"READY    /    PRE-FLIGHT" else "CHECK    /    PRE-FLIGHT",
                (if(stream)"Camera frames arriving" else "Waiting for frames")+"   ·   "+result.camera+"\nMicrophone   ·   "+result.mic)
            box966("DESTINATION",result.storage+"\n"+if(result.bytes<0)"Capacity unavailable" else
                CineMath94.text(result.bytes/1e9)+" GB free   ·   ≈ "+Engine971.minutes(result.bytes,bits)+" min at "+CineMath94.text(bits/1e6)+" Mb/s")
            box966("VIEWFINDER","${watch.budget.spikes} long intervals   ·   ${watch.retries} recent reconnects\nMonitor changes leave the recording format intact.")
            fun toggle(name:String,k:String)=key(name+"  ·  "+if(rig.prefs.getBoolean(k,true))"On" else "Off",k,rig.prefs.getBoolean(k,true)){
                rig.prefs.edit().putBoolean(k,!rig.prefs.getBoolean(k,true)).apply()
                d.dismiss();run104()
            }
            rig.lastFile?.takeIf{it.length()>0}?.let{file->
                put(key("Last take   /   Sync Studio","sync105"){d.dismiss();SyncDesk105(a,CineMedia94.uri(a,file),CineMedia94.data(file)).show()})
            }
            duo966(toggle("Adaptive","adaptive104"),toggle("Reconnect","recover104"))
            duo966(key("Refresh","check104"){d.dismiss();run104()},key("Sound & drive","desk104"){d.dismiss();Desk98(a).show()})
            put(title("Checks advertised encoder support and mic availability. Use a short trial to verify actual recording. Open Takes → Integrity and sync after capture.",13,dim),m=5)
        }
    }
    private fun filmPanel(){
        val id=rig.lookId
        val active=Film961.valid(id)
        val stock=if(active)Film961.stock(id) else null
        val state=when{
            rig.pair972->"PAIR  /  Clean + graded AVC"
            rig.printFilm->"PRINT  /  Permanent SDR colour"
            rig.mode?.hdr==true->"HLG10  /  Grade the saved original in Studio"
            rig.monitorBypass&&!bypass->"Preview effects paused  /  Clean master"
            bypass->"BYPASS  /  Original view"
            rig.recordDepth34>0->"SDR  /  Record depth on"
            shaderActive->"LIVE  /  Clean master"
            active||rig.tone972!=null->"SAMPLE  /  Clean master"
            else->"30 STOCKS  /  Clean master"
        }
        body.put(title(state,12,if(rig.printFilm)coral else mint,true).apply{setPadding(unit(8),unit(3),0,unit(2))})
        pair(key("Film Engine 2.0","engine104",rig.toneTable972?.finish104!=null){film104()},
            key(if(rig.toneTable972?.finish104==null)"Checks" else "Tune look","side104"){
                if(rig.toneTable972?.finish104==null)run104() else film104(0)
            })
        if(!rig.printFilm)pair(toneButton(),key("Signature looks","signature985"){toneEditor(4)})
        if(modern99&&rig.mode?.hdr==false&&!rig.printFilm)carousel993()
        val strip=row()
        for((family,name) in Film961.collections.withIndex()){
            strip.put(key(name,"family$family",family961==family){
                family961=family;scroll.scrollTo(0,0);refresh()
            }.apply{setPadding(unit(13),0,unit(13),0);textSize=13f},-2,44,m=2)
        }
        val rail=HorizontalScrollView(this).apply{addView(strip);isHorizontalScrollBarEnabled=false}
        body.put(rail)
        rail.post{val target=strip.getChildAt(family961);rail.scrollTo(max(0,(target.left+target.right-rail.width)/2),0)}
        val bank=row()
        for(n in 0..2){
            val at=Film961.FIRST+family961*3+n
            val s=Film961.stock(at)
            val tile=key(s.name,"stock$at",at==id){
                if(editable961()){
                    rig.shoulder=0
                    if(rig.mix==0)rig.mix=100
                    grade(at)
                }
            }.apply{
                thumbs[at]=this
                setTag(R.id.du_coach_help,s.note+". Changes only the monitor unless Print is confirmed.")
                textSize=12f;maxLines=2
                val chips=arrayOf(.20,.40,.65,.82).map{Prism942.rgb(it,it*.81,it*.68,at,100,0)}
                val fill=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,chips.toIntArray()).apply{
                    cornerRadius=unit(6).toFloat();setBounds(0,0,unit(76),unit(35))
                }
                setCompoundDrawables(null,fill,null,null);compoundDrawablePadding=unit(4)
            }
            bank.put(tile,0,86,1f,2)
        }
        body.put(bank)
        body.put(title(if(rig.tone972!=null)toneLabel()!! else if(stock!=null)"DU "+stock.name+"   /   "+stock.note else "Select a stock or start with Kampala Gold",13,ink,true).apply{
            setPadding(unit(8),unit(3),unit(4),unit(3))
        })
        pair(key(if(rig.printFilm)"Clean master" else "Print to video","printFilm",rig.printFilm){
            if(rig.printFilm)rig.setPrintFilm(false)
            else if(rig.tone972!=null&&!bypass){
                choose("SDR curve recording",listOf("Print only · permanent grade","Clean + graded AVC · experimental","Keep clean only")){i->
                    if(i!=2)confirm("Enable curve output?",if(i==0)"This permanently grades the recording. No clean copy." else "The second encoder requires extra space and processing. Check both files and sound after recording. The clean take is primary.","Enable"){
                        rig.setPrintFilm(true,i==1)
                    }
                }
            }
            else if(!active||rig.shoulder!=0||rig.mix==0||bypass)note("Choose a film stock with mix above 0%, highlights off and bypass off.")
            else if(editable961())confirm("Print this stock to SDR?","DU "+stock?.name+" at "+rig.mix+"%. This changes the recorded pixels. There is no clean copy. Return to Clean master to change the look. Recording starts separately.","Enable print"){
                rig.setPrintFilm(true)
            }
        },key("Make cinematic","cinematic961",active&&!bypass){
            if(editable961()){
                val selected=if(active)id else rig.prefs.getInt("film961",Film961.DEFAULT).takeIf{Film961.valid(it)}?:Film961.DEFAULT
                family961=(selected-Film961.FIRST)/3
                rig.shoulder=0;rig.mix=rig.prefs.getInt("mix961",100).coerceIn(1,100);grade(selected)
            }
        })
        pair(option("Intensity","${rig.mix}%","filmMix"){
            if(editable961()&&active)choose("Film strength",(0..100 step 5).map{"$it%"}){
                if(editable961()){rig.mix=it*5;grade(id)}
            }else if(!active)note("Select a stock first")
        },key(if(bypass)"Show film" else "Bypass","filmBypass",bypass){
            if(editable961()){bypass=!bypass;applyLook();refresh()}
        })
        pair(key("Preflight","preflight"){message("Before recording",readiness961())},
            key("Reset film","restore961"){
                if(!rig.printFilm){clearGrade();family961=1;rig.prefs.edit().remove("film961").remove("mix961").apply();refresh()}
                else note("Choose Clean master first")
            })
        pair(key("Classic DU LUTs","classic"){tab=5;refresh()},key("Import Log / HDR","log961"){importVideo()})
        pair(key("Samsung Log","logSetup966"){log966()},key("Frame rates","ratesFilm966"){rates966()})
        pair(key("Samsung Camera","samsung962"){samsungCamera966()},key("Colour lab","lab962"){message("Studio · colour lab","Open Takes, choose a clip, then Film Studio 97.2. Choose Film → Colour lab to edit skin, exposure, tone and printer lights. Export a copy to keep your source.")})
        guides()
        if(Build.VERSION.SDK_INT<33||(active||rig.tone972!=null)&&!shaderActive)lab=ImageView(this).also{body.put(it,-1,112)}
        body.put(info("Film previews use SDR. Use the matching manufacturer LUT once in Studio for Log. The gold frame is a guide. Choose crop in Studio to apply it to a copy."))
    }
    private fun readiness961():String{
        val battery=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val available=CineMedia94.dir(this).usableSpace
        val hz=rig.fps.takeIf{it>0}?:rig.project
        return listOf(
            rig.mode?.key?:"Waiting for lens",
            "Battery "+(if(battery in 0..100)"$battery%" else "unknown")+"   ·   "+(if(Build.VERSION.SDK_INT>=29)listOf("Cool","Light","Warm","Severe","Critical","Emergency","Shutdown").getOrNull(level()) else "Heat unknown"),
            CineMath94.text(available/1e9)+" GB free   ·   ≈ "+Engine971.minutes(available,projected971())+" min",
            if(rig.audio&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)"Microphone enabled · check levels" else "Silent / check microphone",
            "ISO "+rig.live.iso+"   ·   "+rig.live.shutter+"   ·   WB "+rig.wbName,
            (if(rig.fps==0)"Auto · project $hz" else "Requested "+rig.rateText)+" fps   ·   180° ≈ 1/"+(hz*2),
            if(rig.aeLock&&!rig.live.locked||rig.wbLock&&!rig.live.balanced)"Lock requested · verify sensor response" else "Check focus and framing",
            if(rig.recordDepth34>0)"Permanent depth · no clean copy" else if(rig.pair972)"Clean + graded AVC" else if(rig.printFilm)"PERMANENT · "+(toneLabel()?:Prism942.names[rig.lookId])+" ${rig.mix}%" else "Clean master · monitor only",
            if(battery in 0..15)"Low battery · charge before long takes" else "",
            if(available<512000000)"Low storage" else ""
        ).filter{it.isNotEmpty()}.joinToString("\n")
    }
    private fun angle961(){
        val range=rig.settings?.iso?:return note("Manual sensor unavailable")
        val hz=rig.fps.takeIf{it>0}?:rig.live.fps.roundToInt().takeIf{it in 12..240}?:rig.project
        val planned=rig.fps.takeIf{it>0}?:rig.project
        val speed=Film961.nearestShutter(hz,rig.mains)
        val angle=(360.0*planned/speed).roundToInt()
        if(angle !in 1..360)return note("Set a fixed capture rate or match project speed first.")
        confirm("Set motion shutter?","At $hz fps try 1/$speed s. "+(if(rig.mains==0)"180° target." else "Adjusted for ${rig.mains} Hz where possible.")+" ISO will lock. Auto fps can drift. Check actual exposure and flicker.","Set shutter"){
            val live=rig.live
            val guess=if(live.ns>0&&live.iso>0)(live.iso*live.ns.toDouble()/rig.shutter961(planned,angle)).roundToInt() else live.iso
            rig.iso=range.clamp(guess.coerceAtLeast(range.lower))
            rig.aeLock=false;rig.lightingTrim=0;rig.angle=angle;rig.apply();refresh()
        }
    }


    internal var matchPanel982:Panel982?=null
    private fun use982(p:Map<String,Int>,table:MonitorCube942?){
        if(rig.printFilm||rig.rolling||rig.mode?.hdr!=false||table==null)return note("Return to an idle SDR camera")
        if(look)setLook(false)
        mixTicket++;pending961=false
        rig.tone972=p;rig.toneTable972=table;rig.lookId=0;rig.shoulder=0;rig.mix=100
        cube=table;bypass=false;applyLook();refresh()
        note(if(shaderActive)"Monitor on · Film → Print to video to bake" else "Sample preview only · master stays clean")
    }
    private fun match982(){
        if(rig.rolling||rig.printFilm||rig.mode?.hdr!=false||!finder.isAvailable972())return note("Open an idle SDR preview")
        val b=runCatching{finder.bitmap}.getOrNull()?:return note("Wait for a camera frame")
        try{
            val bounds=contentRect()
            val source=Bitmap.createBitmap(b,bounds.left.toInt(),bounds.top.toInt(),bounds.width().toInt(),bounds.height().toInt())
            try{matchPanel982=Panel982(this,source,true,::use982).also{it.show()}}
            finally{if(source!==b)source.recycle()}
        }catch(e:Exception){note("Wait for a visible camera frame")}finally{b.recycle()}
    }
    private fun software982(){
        if(rig.rolling||rig.printFilm||rig.mode?.hdr!=false)return note("Choose a clean SDR camera")
        confirm("DU Log 1 · software","Encodes processed SDR with a logarithmic curve. Sensor range stays unchanged. Replaces your monitor look. In Film choose Print to video to record this curve. Keep the clean master if possible.","Preview"){
            val p=Match982.log()
            val id=++mixTicket
            CineMedia94.worker.execute{
                val table=MonitorCube942(0,100,0,Tone972.Engine(p))
                main.post{if(id==mixTicket&&!isDestroyed&&!isFinishing)use982(p,table)}
            }
        }
    }
    private fun gradePanel(){
        if(!rig.printFilm)pair(toneButton(),key("Signature looks","grade985"){toneEditor(4)})
        if(rig.printFilm){
            body.put(key("Clean master to unlock grading","unprint"){rig.setPrintFilm(false)})
            return
        }
        pair(key("Colour wheels","wheels983"){toneEditor(1)},key("Selective","select983"){toneEditor(3)})
        pair(key("Reference match","match982",rig.tone972?.get("m98.version")==1){match982()},
            key("DU Log · software","log982",rig.tone972?.get("m98.log")==1){software982()})
        val selected=toneLabel()?:Prism942.names[rig.lookId]
        val state=when{
            rig.mode?.hdr==true->"HDR capture · use the saved HLG viewer"
            rig.monitorBypass&&!bypass->"Preview effects paused"
            bypass->"Original · bypass"
            shaderActive->"Live view · clean recording"
            cube!=null->"Sample view only · clean recording"
            else->"SDR · choose a creative look"
        }
        pair(key(if(bypass)"Show look" else "Bypass","bypass",bypass){bypass=!bypass;applyLook();refresh()},
            key("Reset grade","resetLook"){if(look)setLook(false);clearGrade();refresh()})
        body.put(info("$state   /   $selected"))
        if(rig.tone972?.get("m98.version")!=1)pair(option("Mix","${rig.mix}%","mix"){
            choose("Creative intensity",(0..100 step 10).map{"$it%"}){rig.mix=it*10;grade(rig.lookId)}
        },option("Highlights","${rig.shoulder}%","shoulder"){
            choose("Soft shoulder",listOf("Off","25%","50%","75%","100%")){rig.shoulder=it*25;grade(rig.lookId)}
        })
        for(i in 1 until Film961.FIRST step 2){
            fun swatch(n:Int)=key(Prism942.names[n],"Lut$n",rig.lookId==n){grade(n)}.apply{
                thumbs[n]=this
                val col=Prism942.rgb(.66,.52,.39,n,100,0)
                val lo=Prism942.rgb(.21,.29,.385,n,100,0)
                val drawable=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(lo,col)).apply{
                    cornerRadius=unit(5).toFloat();setBounds(0,0,unit(22),unit(24))
                }
                setCompoundDrawables(drawable,null,null,null);compoundDrawablePadding=unit(4)
                setPadding(unit(10),unit(4),unit(8),unit(4));textSize=13f
            }
            pair(swatch(i),swatch(i+1))
        }
        if(Build.VERSION.SDK_INT<33||cube!=null&&!shaderActive){
            lab=ImageView(this).also{body.put(it,-1,112)}
        }
        body.put(info("Rec.709 input → linear BT.2020 → highlight and gamut mapping → DU look → SDR. For a Log source, load the correct input LUT once in the editor."))
    }
    private fun guides(){
        body.put(key(if(filled983())"Preview · Fill  /  tap to fit" else "Preview · Fit  /  tap to fill","fill983"){
            if(rig.squeeze!=1f)return@key note("Return de-squeeze to 1× for Fill")
            if(!modern99 && !dock983 && !LensGlass16.mix(a).cinema)return@key note("Choose Glass → Overlay to fill the screen")
            fill983=!fill983;rig.prefs.edit().putBoolean("fill983",fill983).apply()
            resizePreview();refresh();note(if(fill983)"Preview cropped to fill · recording unchanged" else "Entire frame · recording unchanged")
        },m=3)
        pair(option("Frame",if(rig.guideRatio==0f)"Full" else CineMath94.text(rig.guideRatio.toDouble(),2),"ratio"){
            choose("Composition and 90% action safe",Film961.ratios){
                rig.guideRatio=Film961.aspects[it];refresh()
            }
        },option("Anamorphic","${rig.squeeze}×","squeeze"){
            choose("De-squeeze · original stays squeezed",listOf("Off","1.33×","1.5×","2×")){
                rig.squeeze=listOf(1f,1.33f,1.5f,2f)[it];resizePreview();refresh()
            }
        })
    }
    internal fun adaptMonitor9712(reduce:Boolean){
        val deck=finder.parent as? FrameLayout?:return
        if(deck.width<=0||deck.height<=0)return
        val now104=SystemClock.elapsedRealtime()
        if(!rig.rolling)smallUntil104=0L else if(reduce)smallUntil104=now104+2400
        val small=(reduce||now104<smallUntil104)&&rig.rolling&&rig.mode?.hdr==false&&!rig.printFilm
        val size=Safety9712.monitor(deck.width,deck.height,small)
        val w=if(small)size.first else -1
        val h=if(small)size.second else -1
        val lp=finder.layoutParams
        if(lp.width==w&&lp.height==h)return
        if(small&&w<deck.width)rig.reducedView9712=true
        finder.layoutParams=FrameLayout.LayoutParams(w,h,Gravity.CENTER)
    }
    private fun resizePreview(){
        val stretch=rig.squeeze
        val scale=if(filled983())PreviewView.ScaleType.FILL_CENTER else PreviewView.ScaleType.FIT_CENTER
        if(finder.scaleType!=scale)finder.scaleType=scale
        if(finder.width<=0)return
        val box=contentRect()
        val deck=finder.parent as? FrameLayout?:return
        val x=min(stretch,finder.width/box.width().coerceAtLeast(1f))
        finder.scaleX=x*deck.width/finder.width
        finder.scaleY=x*deck.height/max(1,finder.height)/stretch
        overlay.invalidate()
    }
    private fun contentRect():RectF{
        val w=finder.width.toFloat();val h=finder.height.toFloat()
        if(finder.scaleType==PreviewView.ScaleType.FILL_CENTER)return RectF(0f,0f,w,h)
        val ratio=if(resources.configuration.orientation==Configuration.ORIENTATION_LANDSCAPE)16f/9 else 9f/16
        val rw=min(w,h*ratio);val rh=min(h,w/ratio)
        return RectF((w-rw)/2,(h-rh)/2,(w+rw)/2,(h+rh)/2)
    }
    private fun picture():RectF{
        val b=contentRect();val x=b.width()*finder.scaleX/2;val y=b.height()*finder.scaleY/2
        val cx=finder.left+b.centerX();val cy=finder.top+b.centerY()
        return RectF(cx-x,cy-y,cx+x,cy+y)
    }
    private fun motionPanel(){
        val ss=rig.live
        val value=rack.request?:ss.distance
        pair(option("Lens focus",if(rack.closest>0)rack.label(value) else "Tap AF","manual"){
            if(rack.closest<=0)return@option note("No manual range reported")
            val list=(0..40).map{it*rack.closest/40}
            choose("Position · near to far",list.reversed().map{rack.label(it)}){rack.focus(list.reversed()[it])}
        },key("Return to AF","autofocus"){rig.autoFocus()})
        if(rack.closest>0f){
            body.put(SeekBar(this).apply{
                max=200;progress=((value?:0f)/rack.closest*200).roundToInt().coerceIn(0,200);contentDescription="Lens focus position"
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(b:SeekBar?,p:Int,user:Boolean){}
                    override fun onStartTrackingTouch(b:SeekBar?){}
                    override fun onStopTrackingTouch(b:SeekBar){rack.focus(b.progress*rack.closest/200f)}
                })
            },-1,42)
        }
        if(!rig.rolling){
            pair(key("Save A · "+rack.label(rack.mark("A")),"a"){rack.remember("A");refresh()},
                key("Save B · "+rack.label(rack.mark("B")),"b"){rack.remember("B");refresh()})
        }
        pulls()
        body.put(info(if(rig.optics.hold)"Tap to hold focus. Use Return to AF to release." else "Tap a subject for 3 seconds of focus, then return to auto."))
        body.put(info("").also{detailLine995=it})
        body.put(key("Picture detail","detailFocus995"){detail995()})
        body.put(key("Detail studio    /    Focus path","studio100"){picture100()})
        pair(key("Save detail sample","save995"){compare995(true)},key("Compare detail","compare995"){compare995(false)})
        pair(key("Peaking","peaking",peak!=0){
            choose("SDR edge colour",listOf("Off","Mint","Gold","Red")){peak=listOf(0,mint,gold,coral)[it];refresh()}
        },key("Punch in","zoom",magnify){magnify=!magnify;refresh()})
        pair(option("Pull length","${rack.time} seconds","duration"){
            val values=listOf(1,2,3,4,6,8,12,20);choose("Focus pull",values.map{"$it seconds"}){rack.time=values[it];refresh()}
        },key(if(rack.smooth)"Ease in / out" else "Linear","smooth"){rack.smooth=!rack.smooth;refresh()})
        pair(option("Physical ID",rack.requestedPhysical?:"Auto","physical"){
            if(rack.physical.isEmpty())return@option note("No grouped physical IDs")
            choose("Request physical lens · may restrict formats",listOf("Automatic")+rack.physical.map{"Physical ID $it"}){
                rack.requestedPhysical=rack.physical.getOrNull(it-1);rack.calibrate(0);rig.bind()
            }
        },option("Stabilisation",rack.stabilization,"stab"){
            val values=mutableListOf("Auto","Tripod","Gimbal")
            if(rack.ois)values.add("Handheld")
            if(rack.eis)values.add("Walk")
            choose("Auto • static off • optical • electronic",values){rack.stabilization=values[it];rig.bind()}
        })
        pair(option("Breathing","${rack.compensation}%","breath"){
            val values=(-10..10).toList()
            choose("Match A to B framing · + crops B, − crops A",values.map{"$it%  ·  "+CineMath94.text(100.0/(1+abs(it)/100.0))+"% width retained"}){
                rack.calibrate(values[it]);refresh()
            }
        },key("Pan guide","pan"){
            if(ss.skew<=0)return@key note("Rolling shutter time unavailable")
            message("Pan across one frame","Sensor skew "+CineMath94.text(ss.skew/1e6,2)+" ms\nAllow at least "+CineMath94.text(Prism942.panSeconds(ss.skew),2)+" seconds per frame width for about 1% lean. Estimate for a static subject.")
        })
        body.put(info("Observed ID ${ss.physical?:"—"}  ·  EIS ${ss.stabilizer?:"—"}  ·  OIS ${ss.optical?:"—"}\n0 off, 1 on. Tripod and gimbal request both off. Walk can crop. Breathing trim changes recorded zoom."))
        guides()
    }
    private fun pulls(){
        pair(key("Pull A → B","ab"){rack.pull(false)},key("Pull B → A","ba"){rack.pull(true)})
        if(rig.rolling&&rack.mark("C")!=null){
            body.put(key("A → B → C","recordABC100"){rack.sequence(3)})
            if(rack.mark("D")!=null)body.put(key("A → B → C → D","recordABCD100"){rack.sequence(4)})
        }
    }
    private fun scopes(){
        scope=Scope942(this).also{it.kind=kind;it.gain=gain;it.skin=skin;it.angle985=angle985;it.data=feed;body.put(it,-1,if(multi)186 else 125,0f,3)}
        Scope942.kinds.withIndex().chunked(3).forEach{group->
            val selectors=row()
            for((i,name) in group)selectors.put(key(name,"scope$i",kind==i){kind=i;refresh()}.apply{textSize=11f},0,46,1f,2)
            body.put(selectors)
        }
        if(kind==2&&skin){
            body.put(key("Guide $angle985°  ·  hue only","hue985"){
                choose("Skin hue reference · brightness is independent",listOf("118°","123°","128°")){angle985=118+it*5;refresh()}
            })
        }
        stats985=info("Waiting for SDR preview").also{body.put(it)}
        readSpot=info("Tap picture to read a spot").also{body.put(it)}
        if(kind==2)pair(key("Gain ×$gain","gain"){gain=if(gain==4)1 else gain*2;refresh()},
            key("Skin guide","skin",skin){skin=!skin;refresh()})
        pair(key(if(graded)"After LUT" else "SDR preview","scopeGrade",graded){graded=!graded;refresh()},
            key(if(frozen==null)"Pin reference" else "Clear still","freeze",frozen!=null){
                if(frozen==null){
                    reference985=feed?:return@key note("Wait for a live sample")
                    frozen=reference985?.image()
                }else{frozen=null;reference985=null;if(mode985==6){mode985=0;assist=null}}
                refresh()
            })
        reference985?.let{frame->
            body.put(Scope942(this).apply{
                kind=this@Cinema94.kind;gain=this@Cinema94.gain;skin=this@Cinema94.skin
                angle985=this@Cinema94.angle985;data=Frame942(frame.pixels,frame.w,frame.h,"Pinned reference")
            },-1,if(multi)186 else 125,0f,3)
        }
        frozen?.let{f->body.put(ImageView(this).apply{setImageBitmap(f)},-1,112)}
        pair(key("RGB limits","clip985",mode985==3){
            choose("Channel limit · low / high",listOf("Off","0 / 255","5 / 250","12 / 243")){i->
                limit985=listOf(250,255,250,243)[i];mode985=if(i==0)0 else 3;falseColour=false;assist=null;refresh()
            }
        },key("Heatmap","heat985",mode985>=5){
            choose("Colour balance",listOf("Off","Strong colour casts","Difference from pinned still")){i->
                if(i==2&&reference985==null)note("Pin a reference first")
                else{mode985=listOf(0,5,6)[i];falseColour=false;assist=null;refresh()}
            }
        })
        if(mode985==3)body.put(info("Bright = high · faint = low · warning colour identifies R, G or B"))
        if(mode985==5)body.put(info("Dominant channel colour · strong object colour can also appear"))
        if(mode985==6)body.put(info("Orange marks differences from the pinned framing. Match orientation and composition."))
        if(rig.rolling)body.put(info("Sampled preview · pauses under load"))
        pair(key("Dual zebras","zebra",zebra>0){
            val choices=listOf(0,41,55,65,70,75,80)
            choose("Gold ±2.5 IRE",choices.map{if(it==0)"Off" else "$it IRE"}){i->
                if(i==0){zebra=0;zebraPrefs()}else choose("Red highlights",listOf("90","95","98","100")){zebra=choices[i];ceiling=listOf(90,95,98,100)[it];zebraPrefs()}
            }
        },key("False colour","false",falseColour){mode985=0;falseColour=!falseColour;assist=null;refresh()})
        if(falseColour){
            body.put(key(Scopes985.palettes[palette985]+" palette","palette985"){
                choose("Exposure colours",Scopes985.palettes){palette985=it;assist=null;refresh()}
            })
            body.put(info(Scopes985.legend(palette985)))
        }
        if(zebra>0)body.put(info("Gold $zebra ±2.5 · red ≥$ceiling IRE"))
    }
    private fun zebraPrefs(){
        rig.prefs.edit().putInt("sdr.zebra",zebra).putInt("sdr.high",ceiling).apply()
        mode985=0;assist=null;refresh()
    }
    private var lastGuard992=0L
    private var guarding992=false
    private var conflicts992=0
    private fun canGuard992()=modern99&&!rig.rolling&&!clean99&&!compact99&&panel972==null&&
        !power971.slow&&heat==0&&tab!=3&&Glass992.active(a)?.on("avoid")==true&&hasWindowFocus()&&
        SystemClock.elapsedRealtime()-lastUse>3200L
    private fun guard992(data:IntArray,w:Int,h:Int){
        val p=panel99?:return
        if(!p.isShown||p.width<1||guarding992)return
        val loc=IntArray(2);p.getLocationOnScreen(loc)
        val offset=IntArray(2);finder.getLocationOnScreen(offset)
        val area=contentRect()
        val left=(loc[0]-offset[0]-area.left)/area.width()
        val right=left+p.width/area.width()
        val start=(loc[1]-offset[1]-area.top)/area.height()
        val end=start+p.height/area.height()
        lastGuard992=SystemClock.elapsedRealtime()
        guarding992=true
        kotlin.concurrent.thread(name="DU idle framing"){
            val blocked=runCatching{
                val b=Bitmap.createBitmap(data,w,h,Bitmap.Config.ARGB_8888)
                val mask=try{Vision32.mask(b)}finally{b.recycle()}
                var total=0;var inside=0
                mask?.forEachIndexed{i,q->if(q>.72f){
                    total++
                    if((i%w).toFloat()/w in left..right&&(i/w).toFloat()/h in start..end)inside++
                }}
                total>w*h/22&&inside*100>total*42
            }.getOrDefault(false)
            runOnUiThread{
                guarding992=false
                if(!isDestroyed&&!isFinishing&&p===panel99&&canGuard992()&&lastUse<lastGuard992){
                    conflicts992=if(blocked)conflicts992+1 else 0
                    if(conflicts992>=2){conflicts992=0;compact99=true;show99()}
                }else conflicts992=0
            }
        }
    }
    private fun sampleFrame(){
        val followLive=follow100&&tracker100.at!=null&&!tracker100.lost&&!power971.slow&&heat==0
        if(!finder.isShown||!hasWindowFocus()||rig.suspended||rig.mode?.hdr!=false||(rig.rolling&&!recordScopes985&&!followLive&&!guide102)||finder.previewStreamState.value!=PreviewView.StreamState.STREAMING)return
        val guard=canGuard992()&&!guarding992&&SystemClock.elapsedRealtime()-lastGuard992>3500L
        if(!guide102&&!guard&&!rig.rolling&&mode985==0&&depth32.radius==0&&tab!=2&&tab !in 4..6&&!falseColour&&peak==0&&zebra==0&&!magnify&&!inspect100&&!followLive)return
        if(full&&!followLive||tab in 5..6&&lab==null&&heat>0)return
        val bitmap=runCatching{finder.bitmap}.getOrNull()?:return
        try{
            val rect=contentRect()
            if(rect.width()<4||rect.height()<4)return
            val w=if(rect.width()>rect.height())144 else 81
            val h=if(w==144)81 else 144
            val small=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            val src=Rect(rect.left.toInt(),rect.top.toInt(),rect.right.toInt(),rect.bottom.toInt())
            Canvas(small).drawBitmap(bitmap,src,Rect(0,0,w,h),Paint(Paint.FILTER_BITMAP_FLAG))
            val pixels=IntArray(w*h);small.getPixels(pixels,0,w,0,0,w,h);small.recycle()
            if(guide102){
                light102=Lens102.light(pixels,w,h,spotX,spotY)
                sampleTime102=SystemClock.elapsedRealtime()
            }
            if(guide102&&rig.rolling&&!recordScopes985&&!followLive){overlay.invalidate();return}
            if(followLive&&rig.rack.request==null){
                val p=tracker100.step(IntArray(pixels.size){Detail100.gray(pixels[it])},w,h)
                if(p!=null){
                    spotX=p.x;spotY=p.y
                    rig.optics.trackAt(finder,rect.left+p.x*rect.width(),rect.top+p.y*rect.height())
                }else if(tracker100.lost){
                    rig.autoFocus();note("Track lost · tap the subject again")
                }
                overlay.invalidate()
                if(rig.rolling&&!recordScopes985)return
            }
            if(inspect100&&!rig.rolling){
                val side=min(96,min(src.width(),src.height()))
                val px=(src.left+spotX*src.width()-side/2).toInt().coerceIn(src.left,src.right-side)
                val py=(src.top+spotY*src.height()-side/2).toInt().coerceIn(src.top,src.bottom-side)
                val region=IntArray(side*side)
                bitmap.getPixels(region,0,side,px,py,side,side)
                diagnosis100.read(region,side)
            }
            if(tab==4&&!rig.rolling){
                val crop=crop995(bitmap)
                try{sharp995=measure995(crop)}finally{crop.recycle()}
            }
            if(guard)guard992(pixels,w,h)
            if(!rig.rolling)thumbnails(pixels,w,h)
            if(!rig.rolling&&depth32.radius>0&&!power971.slow&&panel972==null&&!rig.printFilm){
                depth32.track(this,pixels,w,h){if(panel972==null&&!rig.rolling)applyLook()}
            }
            val raw=Frame942(pixels,w,h,"Preview · SDR")
            val post=if((graded||lab!=null||rig.tone972!=null)&&!bypass)raw.graded(cube)else raw
            clip972=if(post===raw)"" else {
                var high=0;var low=0
                for(i in pixels.indices){
                    if(post.y(i)>.99f&&raw.y(i)<.99f)high++
                    if(post.y(i)<.01f&&raw.y(i)>.01f)low++
                }
                when{high>pixels.size/100->" · White clip";low>pixels.size/100->" · Black clip";else->""}
            }
            feed=if(graded)post else raw
            if(!rig.rolling){
                rig.meter=CineMath94.meter(pixels,w)
                balance952=Insights952.balance(pixels,w,h)
                scene951=Session951.scene(pixels,Session951.job(this)==1)
            }
            scope?.let{it.data=feed;it.invalidate()}
            readSpot?.text=feed?.spot(spotX,spotY)
            val monitor=feed?:raw
            stats985?.let{
                val m=Scopes985.read(monitor.pixels,limit985)
                it.text="${Scopes985.pct(m.ire)} IRE · RGB near limits %   "+Scopes985.triplet(m.near)
            }
            val pinned=reference985?.takeIf{it.w==w&&it.h==h}
            assist=if(mode985>0)monitor.analysis985(mode985,limit985,pinned?.pixels)
                else monitor.mask(peak,zebra,ceiling,falseColour,palette985,peak100)
            lab?.setImageBitmap(post.image())
            if(!rig.rolling&&magnify){
                val size=max(1,(min(src.width(),src.height())*.42f/loupe100).roundToInt())
                val x=(src.left+spotX*src.width()-size/2).toInt().coerceIn(src.left,src.right-size)
                val y=(src.top+spotY*src.height()-size/2).toInt().coerceIn(src.top,src.bottom-size)
                zoomPatch=Bitmap.createBitmap(bitmap,x,y,size,size)
            }
            overlay.invalidate()
        }finally{bitmap.recycle()}
    }


    private inner class Marks:View(a){
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=unit(1).toFloat();style=Paint.Style.STROKE}
        override fun onDraw(c:Canvas){
            if(rig.suspended){
                c.drawColor(0xff0b151f.toInt())
                val x=width/2f;val y=height/2f
                pen.strokeWidth=unit(1).toFloat()
                pen.color=0xff263d4b.toInt();c.drawCircle(x,y-unit(13),unit(44).toFloat(),pen)
                pen.color=mint
                c.drawCircle(x,y-unit(13),unit(32).toFloat(),pen)
                pen.strokeWidth=unit(6).toFloat()
                for(i in listOf(-1,1))c.drawLine(x+i*unit(7),y-unit(24),x+i*unit(7),y-unit(2),pen)
                pen.style=Paint.Style.FILL;pen.textAlign=Paint.Align.CENTER;pen.textSize=unit(13).toFloat()
                c.drawText("PREVIEW PAUSED",x,y+unit(61),pen)
                pen.style=Paint.Style.STROKE;pen.strokeWidth=unit(1).toFloat()
                return
            }
            if(modern99&&clean99)return
            val box=picture()
            val w=box.width();val h=box.height()
            if(w<2||h<2)return
            c.save()
            c.translate(box.left,box.top)
            c.clipRect(0f,0f,w,h)
            if(!rig.rolling||(recordScopes985&&!power971.slow&&heat==0)){
                assist?.let{c.drawBitmap(it,null,RectF(0f,0f,w,h),null)}
                if(!rig.rolling&&magnify)zoomPatch?.let{
                    val edge=min(w,h)*.42f
                    val left=(w*insetX100-edge/2).coerceIn(0f,w-edge)
                    val top=(h*insetY100-edge/2).coerceIn(0f,h-edge)
                    val local=RectF(left,top,left+edge,top+edge)
                    c.drawBitmap(it,null,local,null)
                    pen.color=mint;c.drawRect(local,pen)
                    inset100.set(local);inset100.offset(box.left,box.top)
                }
            }
            if(rig.guideRatio>0){
                val bw=min(w,h*rig.guideRatio)
                val bh=bw/rig.guideRatio
                val safe=RectF((w-bw)/2,(h-bh)/2,(w+bw)/2,(h+bh)/2)
                pen.color=gold;c.drawRect(safe,pen)
                safe.inset(bw*.05f,bh*.05f)
                pen.color=0x77ffffff;c.drawRect(safe,pen)
            }
            if(guide102&&SystemClock.elapsedRealtime()-sampleTime102<8000L&&rig.mode?.hdr==false&&(!rig.rolling||(!power971.slow&&heat==0))){
                light102?.let{reading->
                    val line=if(Lens102.nearLimit(rack.calibrated,rack.closest,rig.live.distance))"Near limit · try Macro assist" else reading.advice
                    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=unit(13).toFloat();textAlign=Paint.Align.CENTER}
                    p.textSize*=min(1f,w*.85f/max(1f,p.measureText(line)))
                    val half=p.measureText(line)/2+unit(9)
                    p.color=0xc40a1420.toInt()
                    c.drawRoundRect(w/2-half,h*.7f-unit(17),w/2+half,h*.7f+unit(9),unit(15).toFloat(),unit(15).toFloat(),p)
                    p.color=mint;c.drawText(line,w/2,h*.7f,p)
                }
            }
            val x=w*spotX;val y=h*spotY
            pen.color=0xaaffffff.toInt()
            val r=unit(if(card)24 else 10).toFloat()
            if(guide){
                for(i in listOf(1,2)){
                    pen.color=0x35ffffff
                    c.drawLine(i*w/3,0f,i*w/3,h,pen);c.drawLine(0f,i*h/3,w,i*h/3,pen)
                }
            }
            val o=rig.optics
            pen.color=when{
                follow100&&tracker100.lost||o.af.contains("unconfirmed")->coral
                o.af.contains("focused")||o.af.contains("locked")->mint
                o.af=="Focusing"->gold
                else->ink
            }
            if(inspect100||follow100||tab==4||o.tapping){
                c.drawCircle(x,y,r+unit(5),pen)
                val text=when{
                    follow100&&tracker100.lost->"Lost · tap again"
                    follow100&&tracker100.at==null->"Tap a target"
                    follow100->if(power971.slow||heat>0)"Tracking paused" else "Tracking · "+o.af
                    inspect100&&!rig.rolling->diagnosis100.text
                    else->o.af
                }
                val caption=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=unit(12).toFloat();color=ink;textAlign=Paint.Align.CENTER}
                while(caption.measureText(text)>w*.92f&&caption.textSize>unit(9))caption.textSize-=1f
                val span=min(w/2,caption.measureText(text)/2+unit(8))
                val cy=(y+r+unit(30)).coerceIn(min(h/2,unit(20).toFloat()),max(h/2,h-unit(9)))
                val cx=x.coerceIn(span,max(span,w-span))
                c.drawRoundRect(cx-span,cy-unit(16),cx+span,cy+unit(6),12f,12f,Paint().apply{color=0xd0091119.toInt()})
                c.drawText(text,cx,cy,caption)
            }
            for(i in listOf(-1,1))for(j in listOf(-1,1)){
                c.drawLine(x+i*r,y+j*r,x+i*r*.42f,y+j*r,pen);c.drawLine(x+i*r,y+j*r,x+i*r,y+j*r*.42f,pen)
            }
            if(guide){
                pen.color=0xaaffffff.toInt()
                for(i in -12..12){
                    val tick=w/2+i*w/34
                    c.drawLine(tick,h-unit(10),tick,h-unit(if(i%4==0)18 else 14),pen)
                }
            }
            c.restore()
        }
        private fun touchFocus993(e:MotionEvent){
            if(!isAttachedToWindow||rig.suspended||cover993!=null||jpeg100!=null)return
            val r=picture()
            if(!r.contains(e.x,e.y))return
            performClick()
            if(modern99&&!compact99&&!clean99&&panel99?.let{p->
                val xy=IntArray(2);p.getLocationOnScreen(xy)
                e.rawY>xy[1]-unit(40)&&e.rawX>xy[0]-unit(25)&&e.rawX<xy[0]+p.width+unit(25)
            }==true){compact99=true;show99()}
            if(tab==2||!modern99||enabled993(0)||follow100){
                light102=null;spotX=(e.x-r.left)/r.width();spotY=(e.y-r.top)/r.height()
                if(tab!=2){
                    val raw=contentRect()
                    diagnosis100=Detail100.Check()
                    if(follow100){
                        rig.autoFocus();tracker100.reset(Detail100.Point(spotX,spotY));lastSample=0
                    }else rig.tapFocus(raw.left+spotX*raw.width(),raw.top+spotY*raw.height())
                }
                invalidate()
            }
            if(modern99&&tab!=2&&!follow100&&enabled993(1))evSlider993(e.rawX,e.rawY)
        }
        private var multi993=false
        private var originZoom993=1f
        private var originEv993=0
        private val pinch993=ScaleGestureDetector(a,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
            override fun onScale(d:ScaleGestureDetector):Boolean{
                if(modern99&&enabled993(5)){
                    sweep993?.cancel()
                    val z=rig.zoom99()
                    originZoom993=(originZoom993*d.scaleFactor).coerceIn(z.first,z.second)
                    rig.zoom(originZoom993)
                }
                return true
            }
        }).apply{isQuickScaleEnabled=false}
        private val taps993=GestureDetector(a,object:GestureDetector.SimpleOnGestureListener(){
            override fun onDown(e:MotionEvent)=true
            override fun onSingleTapUp(e:MotionEvent):Boolean{
                if(!multi993&&(!modern99||!enabled993(2)))touchFocus993(e)
                return true
            }
            override fun onSingleTapConfirmed(e:MotionEvent):Boolean{
                if(modern99&&!multi993&&enabled993(2))touchFocus993(e)
                return true
            }
            override fun onDoubleTap(e:MotionEvent):Boolean{
                if(modern99&&enabled993(2))change993(5,0,true)
                return true
            }
            override fun onLongPress(e:MotionEvent){if(modern99&&!multi993&&enabled993(6))rings993()}
            override fun onScroll(first:MotionEvent?,e:MotionEvent,dx:Float,dy:Float):Boolean{
                if(first==null||multi993||!modern99)return false
                val x=e.x-first.x;val y=first.y-e.y
                if(abs(x)>abs(y)&&enabled993(4)){
                    sweep993?.cancel();rig.zoom(originZoom993*4f.pow(x/max(1,width)))
                }else if(abs(y)>abs(x)&&enabled993(3)){
                    val r=rig.ev993()?.exposureCompensationRange?:return false
                    val n=Touch993.axis(originEv993,y/max(1,height),r.lower..r.upper,false)
                    rig.bias993(n){if(it)tell993(rig.ev99())}
                }
                return true
            }
        })
        private var drag100=false
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(rig.suspended)return false
            if(e.actionMasked==MotionEvent.ACTION_DOWN)drag100=magnify&&!rig.rolling&&!clean99&&inset100.contains(e.x,e.y)
            if(drag100){
                if(e.actionMasked==MotionEvent.ACTION_MOVE){
                    val frame=picture()
                    insetX100=((e.x-frame.left)/frame.width()).coerceIn(0f,1f)
                    insetY100=((e.y-frame.top)/frame.height()).coerceIn(0f,1f)
                    invalidate()
                }
                if(e.actionMasked==MotionEvent.ACTION_UP||e.actionMasked==MotionEvent.ACTION_CANCEL)drag100=false
                return true
            }
            if(e.actionMasked==MotionEvent.ACTION_DOWN){
                originZoom993=rig.zoom99().third;originEv993=rig.ev993()?.exposureCompensationIndex?:0;multi993=false
                taps993.setIsLongpressEnabled(modern99&&enabled993(6))
            }
            if(e.pointerCount>1)multi993=true
            pinch993.onTouchEvent(e);taps993.onTouchEvent(e)
            return true
        }
        override fun performClick():Boolean{super.performClick();return true}
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        // Allow CameraX to load its provider while the first layout is being built.
        if(checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)
            androidx.camera.lifecycle.ProcessCameraProvider.getInstance(applicationContext)
        finder=PreviewView(this).apply{scaleType=PreviewView.ScaleType.FIT_CENTER;tag="cine94.preview"}
        finder.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->if(::overlay.isInitialized)resizePreview()}
        rig=CineRig94(this,finder,{refresh()},::note)
        handed99=opt99("hand",if(Session20.left(this))1 else 0)==1
        channel99=opt99("page");compact99=opt99("fold")==1
        dock983=state?.getBoolean("dock983")?:intent.getBooleanExtra("dock983",false)
        fill983=rig.prefs.getBoolean("fill983",true)
        scan104=state==null
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        pendingReport966=state?.getString("result966")
        returning965=state?.getBoolean("samsung965")==true
        state?.getString("destination")?.let{copying=File(it)}
        ffv=state?.getBoolean("ffv")==true;labOutput=state?.getBoolean("lab")==true;logEv104=state?.getInt("ev104",99)?:99
        zebra=rig.prefs.getInt("sdr.zebra",0);ceiling=rig.prefs.getInt("sdr.high",95)
        idleSeconds=rig.prefs.getInt("idle",0)
        rig.previewWidth=rig.optics.width(level())
        if(intent.getBooleanExtra("film961",false))tab=6
        if(state==null)intent.getIntExtra("tool992",-1).takeIf{it in listOf(0,1,2,4,5,6)}?.let{tab=it;compact99=false}
        heat=level()
        layout()
        if(checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED){
            rig.start()
        }else requestPermissions(arrayOf(android.Manifest.permission.CAMERA),941)
    }
    override fun onSaveInstanceState(out:Bundle){out.putBoolean("dock983",dock983);out.putString("result966",pendingReport966);out.putBoolean("samsung965",returning965);out.putString("destination",copying?.path);out.putBoolean("ffv",ffv);out.putBoolean("lab",labOutput);out.putInt("ev104",logEv104);super.onSaveInstanceState(out)}
    override fun onRequestPermissionsResult(code:Int,permissions:Array<String>,res:IntArray){
        super.onRequestPermissionsResult(code,permissions,res)
        if(code==941){if(rig.suspended&&res.firstOrNull()==PackageManager.PERMISSION_GRANTED)wake()else if(!rig.suspended)rig.start()}
        if(code==942){rig.audio=res.firstOrNull()==PackageManager.PERMISSION_GRANTED;refresh()}
    }
    override fun onConfigurationChanged(newConfig:Configuration){
        super.onConfigurationChanged(newConfig)
        panel972?.close(false)
        tracker100.reset();diagnosis100=Detail100.Check();zoomPatch=null
        if(follow100){rig.optics.target=null;rig.optics.face=null;rig.apply(true)}
        if(!rig.rolling)layout() else {bindAgain=true;rig.pcm33?.session?.event("Layout changed · orientation "+newConfig.orientation)}
    }
    override fun onResume(){super.onResume()
        if(restoreStill100){restoreStill100=false;wake()}
        launch100=intent.getBooleanExtra("sensor100",false)
        window.addOnFrameMetricsAvailableListener(metrics971,main)
        display971(true)
        lastUse=SystemClock.elapsedRealtime();main.post(tick)
        if(returning965){
            returning965=false
            confirm("Back from Samsung Camera","Choose the unedited original. If LOG was enabled, use Identify → Samsung Log. A Gallery copy with a baked look needs its actual output profile.","Choose video"){importVideo()}
        }
    }
    override fun onPause(){
        jpeg100?.cancel()
        clear993();sweep993?.cancel()
        if(!rig.rolling)cancelSweep9711() else{
            queue9711=emptyList()
            if(restoreRate9711!=null)rig.after9711={cancelSweep9711()}
        }
        power971.cpu=0
        main.removeCallbacks(tick)
        window.removeOnFrameMetricsAvailableListener(metrics971)
        display971(false)
        rack.cancel()
        if(rig.rolling&&!rig.stopping)rig.stopReason="App interrupted"
        rig.stop()
        direct971?.finish("App interrupted")
        super.onPause()
    }
    override fun onDestroy(){matchPanel982?.dispose();depth32.shutdown();panel972?.dispose();main.removeCallbacksAndMessages(null);rig.detach();super.onDestroy()}
    @Deprecated("Activity compatibility")
    override fun onBackPressed(){if(TouchCoach994.dismiss(window.decorView))return;if(cover993!=null)return tell993("Hold Unlock first");if(panel972!=null)panel972?.close(false) else if(full)immersive(false) else if(rig.rolling)rig.stop() else finish()}
    internal fun restyle20(){
        val pos=scroll.scrollY
        dock983=false
        layout()
        scroll.post{scroll.scrollTo(0,pos)}
    }
    private val studio99 by lazy { duSharedPreferences("du.cine99",0) }
    private fun opt99(k:String,def:Int=0)=studio99.getInt(k,def)
    private fun set99(k:String,n:Int){studio99.edit().putInt(k,n).apply()}
    private var compact99=false
    private var clean99=false
    private var channel99=0
    private var panel99:LinearLayout?=null
    private var tools99:LinearLayout?=null
    private var strip99:LinearLayout?=null
    private var island99:TextView?=null
    private var cleanKey99:TextView?=null
    private var foldKey99:TextView?=null
    private var other99:View?=null
    private var glassKey99:View?=null
    private var recording99=false
    private var handed99=false
    private var modern99=true
    private val accent99 get()=opt99("colour",Glass992.active(a)?.takeIf{it["preset"]!=0}?.col("edge")?:0xffffcc7a.toInt())
    private val pages99=listOf("Cinema","Sound","Exposure","Look","Coach")
    private fun show99(){
        if(!modern99)return
        side.visibility=if(clean99||compact99)View.GONE else View.VISIBLE
        fly.visibility=View.GONE
        listOf(controls,format,readout,foldKey99,other99,glassKey99).forEach{
            it?.visibility=if(clean99)View.GONE else View.VISIBLE
        }
        cleanKey99?.text=if(clean99)"Show" else "Clean"
        foldKey99?.text=if(compact99)"Tools  ↑" else "Hide  ↓"
        strip99?.visibility=if(clean99)View.INVISIBLE else View.VISIBLE
        footer.visibility=if(clean99)View.INVISIBLE else View.VISIBLE
        overlay.invalidate()
        tools99?.let{it.visibility=if(!clean99&&it.tag==1)View.VISIBLE else View.GONE}
        val box=panel99?:return
        val direction=if(handed99)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        (strip99?.parent as? LinearLayout)?.layoutDirection=direction
        strip99?.layoutDirection=direction
        (cleanKey99?.parent as? LinearLayout)?.layoutDirection=direction
        controls.layoutDirection=direction
        if(!multi)(side as? LinearLayout)?.layoutDirection=direction
        val lp=box.layoutParams as? FrameLayout.LayoutParams?:return
        lp.height=if(compact99)unit(if(tools99?.tag==1)102 else 56)else minOf(unit(432),maxOf(unit(190),((box.parent as View).height*(if(multi).95f else .57f)).toInt()).coerceAtMost(maxOf(unit(48),(box.parent as View).height-unit(46))))
        lp.gravity=Gravity.BOTTOM or if(handed99)Gravity.START else Gravity.END
        box.layoutParams=lp
        if(clean99)area993?.removeAllViews()
        full=clean99
        if(!rig.rolling)rec.contentDescription=if(rig.suspended)"Resume camera" else "Start recording"
    }
    private fun switch99(i:Int){
        if(panel972!=null||rig.rolling&&i==3)return
        clean99=false;compact99=false;show99()
        controls.getChildAt(listOf(0,6,1,4,2,5,3).indexOf(i))?.performClick()
    }
    private fun workspace99(){
        val names=listOf("Filmmaking","Interviews","Weddings","Documentaries","Music videos")
        choose("Workspace · hold the Island for quick tools",names+listOf("Save this layout","Restore defaults")){
            val keys=listOf("page","hand","fold","tab","wide","height","opacity","speed","align","colour")
            val defaults=listOf(0,0,0,0,1,1,82,1,1,0xffffcc7a.toInt())
            if(it==5){
                choose("Save current layout to",names){n->
                    val values=listOf(channel99,if(handed99)1 else 0,if(compact99)1 else 0,tab)
                    val e=studio99.edit()
                    keys.forEachIndexed{i,k->e.putInt("ws.$n.$k",values.getOrNull(i)?:opt99(k,defaults[i]))}
                    e.apply();note("Saved · "+names[n])
                }
            }else{
                val layout=listOf(listOf(3,0,0,6),listOf(1,0,0,4),listOf(0,1,1,0),listOf(2,0,1,1),listOf(3,0,0,5)).getOrNull(it)
                keys.forEachIndexed{i,k->set99(k,if(layout==null)defaults[i] else opt99("ws.$it.$k",layout.getOrNull(i)?:defaults[i]))}
                channel99=opt99("page");handed99=opt99("hand")==1;compact99=opt99("fold")==1
                if(!rig.rolling){
                    val newTab=opt99("tab")
                    if(newTab==3)park("Library")else if(rig.suspended)wake()
                    tab=newTab
                }
                size99();show99();refresh()
            }
        }
    }
    private fun size99(){
        val v=island99?:return
        val parent=v.parent as? FrameLayout?:return
        val w=listOf(180,267,390)[opt99("wide",1)]
        val h=listOf(40,48,54)[opt99("height",1)]
        val gravity=listOf(Gravity.START,Gravity.CENTER_HORIZONTAL,Gravity.END)[opt99("align",1)]
        v.layoutParams=FrameLayout.LayoutParams(min(unit(w),parent.width.takeIf{it>0}?:unit(w)),unit(h),gravity or Gravity.CENTER_VERTICAL)
        val glass=Glass992.active(a)
        if(glass!=null&&!studio99.contains("opacity")){
            v.background=Glass992.face(a,glass,"notices",selected=true,accent=accent99)
            v.background=Glass992.outlined(v,v.background,glass);return
        }
        v.background=plate(Color.argb(opt99("opacity",82)*255/100,6,12,17),30,Color.argb(150,Color.red(accent99),Color.green(accent99),Color.blue(accent99)))
    }
    private fun pulse99(v:View){
        if(!IconDock973.allowed()||rig.rolling||opt99("speed",1)==3)return
        val glass=Glass992.active(a)
        if(glass?.on("still")==true)return
        val amt=(glass?.get("move")?:50)/50f
        v.animate().cancel();v.scaleX=1-.12f*amt;v.scaleY=1-.07f*amt
        v.animate().scaleX(1f).scaleY(1f).setDuration(listOf(140L,260L,420L)[opt99("speed",1)]*100/(50+(glass?.get("speed")?:50)))
            .setInterpolator(android.view.animation.OvershootInterpolator((glass?.get("bounce")?:30)*.03f)).start()
    }
    private fun settings99(){
        choose("Cinematic Island",listOf("Width","Height","Tint","Opacity","Movement","Position","Default reading","Restore appearance")){
            val k=listOf("wide","height","colour","opacity","speed","align","page")
            if(it==7){
                k.forEach{key->studio99.edit().remove(key).apply()};channel99=0;size99();refresh()
            }else{
                val which=it
                val labels=listOf(listOf("Narrow","Balanced","Wide"),listOf("Low","Standard","Tall"),
                    listOf("Champagne","Mint","Azure","Rose","Violet","White"),listOf("30%","55%","70%","82%","100%"),
                    listOf("Quick","Liquid","Slow","Still"),listOf("Left","Centre","Right"),pages99)
                choose("Island",labels[which]){i->
                    set99(k[which],when(which){
                        2->intArrayOf(0xffffcc7a.toInt(),0xff7ffadb.toInt(),0xff7dbdff.toInt(),0xffff91af.toInt(),0xffba9cff.toInt(),Color.WHITE)[i]
                        3->listOf(30,55,70,82,100)[i]
                        else->i
                    })
                    if(which==6)channel99=i
                    size99();refresh();island99?.let{pulse99(it)}
                }
            }
        }
    }
    private var area993:FrameLayout?=null
    private var cover993:View?=null
    private var sweep993:android.animation.ValueAnimator?=null
    private var value993=""
    private var until993=0L
    private fun tell993(s:String){
        value993=s;until993=SystemClock.elapsedRealtime()+1700
        indicators()
    }
    private fun clear993(){
        (cover993?.parent as? ViewGroup)?.removeView(cover993)
        cover993=null
    }
    private fun lock993(){
        if(!rig.rolling||rig.stopping||cover993!=null)return
        sweep993?.cancel();area993?.removeAllViews()
        val root=findViewById<ViewGroup>(android.R.id.content)
        val blocker=FrameLayout(a).apply{
            isClickable=true;isFocusableInTouchMode=true;tag="cine94.locked993"
            setOnClickListener{tell993("Locked  ·  hold Unlock")}
            addView(key("Locked   ·   Hold to unlock","unlock993",true){}.apply{
                setOnLongClickListener{clear993();tell993("Controls unlocked");true}
            },FrameLayout.LayoutParams(unit(226),unit(60),Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply{bottomMargin=unit(82)})
        }
        root.addView(blocker,-1,-1);cover993=blocker;blocker.requestFocus()
        tell993("Touch controls locked")
    }
    override fun dispatchKeyEvent(e:KeyEvent):Boolean{
        if(cover993!=null&&e.keyCode in listOf(KeyEvent.KEYCODE_CAMERA,KeyEvent.KEYCODE_FOCUS,KeyEvent.KEYCODE_ENTER,KeyEvent.KEYCODE_DPAD_CENTER))return true
        return super.dispatchKeyEvent(e)
    }
    private fun change993(i:Int,n:Int,reset:Boolean=false){
        if(rig.suspended||rig.stopping||cover993!=null)return
        if(rig.rolling&&i !in listOf(2,3,5))return tell993("Finish recording first")
        when(i){
            0,1->{
                val range=rig.settings?.iso?:return tell993("Manual sensor unavailable")
                val iso=if(reset)0 else if(i==0)n else range.clamp(if(rig.iso>0)rig.iso else rig.live.iso)
                val angle=if(reset)180 else if(i==1)n else rig.angle
                val hz=if(rig.fps>0)rig.fps else rig.project
                if(!reset&&!rig.valid993(iso,angle,hz))return tell993("Outside sensor range")
                rig.iso=iso;rig.angle=angle;rig.aeLock=false;rig.lightingTrim=0;rig.apply()
                tell993(if(reset)"Auto exposure" else "Request   ISO $iso   /   $angle°")
            }
            2->if(reset){rig.autoFocus();tell993("Autofocus")}else{rack.focus(n/100f);tell993("Focus  "+rack.label(n/100f))}
            3->rig.bias993(if(reset)0 else n){ok->if(!isFinishing&&!isDestroyed)tell993(if(ok)rig.ev99() else "EV unavailable")}
            4->if(reset){rig.manualGains=null;rig.wbLock=false;rig.wbName="Auto";rig.apply();tell993("Auto WB")}
               else{setWB(n,rig.tint);tell993("WB   "+rig.wbName)}
            5->{sweep993?.cancel();rig.zoom(if(reset)1f else n*.01f);tell993(if(reset)"Zoom  1×" else "Zoom   "+CineMath94.text(n*.01,2)+"×")}
        }
        if(!rig.rolling)refresh()
    }
    private fun rings993(i:Int=when{
        rig.zoom99().let{it.second>it.first}->5
        rig.settings?.iso!=null->0
        rig.ev993()!=null->3
        rack.closest>0f->2
        rig.wbControl->4
        else->5
    }){
        val area=area993?:return
        val z=rig.zoom99()
        val sensor=rig.settings?.iso
        val ev=rig.ev993()
        val name=listOf("ISO","Shutter","Focus","EV","WB","Zoom")[i]
        var start=0
        val span=when(i){
            0->{start=if(rig.iso>0)rig.iso else rig.live.iso;sensor?.let{it.lower..it.upper}}
            1->{start=rig.angle;sensor?.let{5..360}}
            2->{start=((rack.request?:rig.live.distance?:0f)*100).roundToInt();if(rack.closest>0f)0..(rack.closest*100).roundToInt() else null}
            3->{start=ev?.exposureCompensationIndex?:0;ev?.exposureCompensationRange?.let{it.lower..it.upper}}
            4->{start=rig.kelvin;if(rig.wbControl)2500..8500 else null}
            else->{start=(z.third*100).roundToInt();(z.first*100).roundToInt()..(z.second*100).roundToInt()}
        }
        area.removeAllViews()
        val f=Float993(area,"rings",name+"   /   Precision",304,344,.5f,.14f){area.removeAllViews()}
        val row=f.row()
        listOf("ISO","Time","Focus","EV","WB","Zoom").forEachIndexed{j,s->f.key(row,s,i==j){rings993(j)}}
        val hz=rig.fps.takeIf{it>0}?:rig.project
        fun label(n:Int)=when(i){
            0->"ISO $n"
            1->"$n°   1/"+CineMath94.text(1e9/rig.shutter961(hz,n),1)
            2->rack.label(n*.01f)
            3->"EV "+CineMath94.text(n*(ev?.exposureCompensationStep?.toDouble()?:0.0),2)
            4->"$n K"
            else->CineMath94.text(n*.01,2)+"×"
        }
        fun reset(){change993(i,0,true);area.postDelayed({if(f.parent===area)rings993(i)},280)}
        if(span!=null&&span.last>span.first&&(!rig.rolling||i in listOf(2,3,5))){
            f.fill(Ring993(a,span,start,::label,::reset){n->change993(i,n)}.apply{tag="cine94.precision993";contentDescription="Turn $name, hold for fine, double tap to reset"})
        }else f.fill(title(when{
            rig.rolling->"Finish recording first"
            i==3->"EV requires unlocked auto exposure"
            else->"$name unavailable on this lens"
        },14,ink,true).apply{gravity=Gravity.CENTER})
        if(i==5&&z.second>z.first){
            val r=f.row()
            for(id in listOf("A","B"))f.key(r,"Set $id"){
                val v=(rig.zoom99().third*100).roundToInt();set99("z993$id",v);f.title(id+"   "+label(v))
            }
            f.key(r,"A → B"){animate993()}
            f.key(r,"Timing"){timing993()}
        }else if(i==2){
            val r=f.row()
            for(id in listOf("A","B"))f.key(r,"Set $id"){rack.remember(id)}
            f.key(r,"A → B"){rack.pull(false)}
            f.key(r,"Peaking",peak!=0){peak=if(peak==0)mint else 0;rings993(2)}
            val marks=f.row()
            for(n in listOf(0,25,50,100,200).filter{it<=100*rack.closest})f.key(marks,label(n)){change993(2,n);rings993(2)}
        }
        val actions=f.row()
        f.key(actions,"Reset"){reset()}
        f.key(actions,"Lenses"){if(!rig.rolling){area.removeAllViews();lenses()}else tell993("Finish take first")}
        f.key(actions,"Gestures"){gestures993()}
        f.attach()
    }
    private fun timing993(){
        val seconds=listOf(1,2,3,5,8,12,20,30)
        choose("Zoom duration",seconds.map{"$it seconds"}){i->
            set99("seconds993",seconds[i])
            choose("Zoom easing",listOf("Linear","Smooth start and stop","Accelerate")){set99("ease993",it)}
        }
    }
    private fun animate993(){
        val z=rig.zoom99()
        val from=opt99("z993A",-1)/100f;val to=opt99("z993B",-1)/100f
        if(from==to||from !in z.first..z.second||to !in z.first..z.second)return tell993("Save A and B on this lens")
        sweep993?.cancel()
        val mode=opt99("ease993",1)
        sweep993=android.animation.ValueAnimator.ofFloat(0f,1f).apply{
            duration=opt99("seconds993",3)*1000L
            interpolator=android.view.animation.LinearInterpolator()
            addUpdateListener{v->
                if(rig.stopping||rig.suspended||cover993!=null)v.cancel()
                else rig.zoom(Touch993.zoom(from,to,v.animatedFraction,mode))
            }
            start()
        }
    }
    private fun gestures993(){
        val names=listOf("Tap · focus","Tap · show EV","Double tap · reset zoom","Swipe vertically · EV","Swipe horizontally · zoom","Pinch · zoom","Hold · precision rings")
        choose("Viewfinder gestures",names.mapIndexed{i,n->n+if(opt99("g993$i",if(i==0)1 else 0)==1)"   ✓" else "   –"}+"Restore tap focus only"){i->
            if(i==names.size)names.indices.forEach{set99("g993$it",if(it==0)1 else 0)}
            else set99("g993$i",if(enabled993(i))0 else 1)
            gestures993()
        }
    }
    private fun enabled993(i:Int)=opt99("g993$i",if(i==0)1 else 0)==1
    private fun evSlider993(px:Float,py:Float){
        val area=area993?:return
        val ev=rig.ev993()?:return tell993("EV needs unlocked auto exposure")
        val range=ev.exposureCompensationRange
        area.removeAllViews()
        val xy=IntArray(2);area.getLocationOnScreen(xy)
        val panel=row().apply{background=plate(0xc50c1825.toInt(),22,edge);tag="cine94.bias993";isClickable=true}
        val text=title(rig.ev99(),11,ink,true)
        panel.put(text,64,46)
        val slider=SeekBar(a).apply{
            precision993{progress=-range.lower;change993(3,0,true)}
            contentDescription="Exposure compensation"
            max=range.upper-range.lower;progress=ev.exposureCompensationIndex-range.lower
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(b:SeekBar){}
                override fun onStopTrackingTouch(b:SeekBar){change993(3,b.progress+range.lower)}
                override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){text.text="EV "+CineMath94.text((range.lower+n)*ev.exposureCompensationStep.toDouble(),2)}
            })
        }
        panel.put(slider,0,46,1f)
        panel.put(key("×","closeEV993"){area.removeView(panel)},44,46)
        val w=minOf(area.width,unit(245));val h=unit(48)
        area.addView(panel,w,h)
        panel.x=(px-xy[0]-w/2).coerceIn(0f,(area.width-w).coerceAtLeast(0).toFloat())
        val y=py-xy[1]
        panel.y=(if(y>h+unit(30))y-h-unit(30) else y+unit(30)).coerceIn(0f,max(0,area.height-h).toFloat())
    }
    private fun quick99(){
        choose("DU   /   Cinematic",listOf("Precision controls","Film looks","Exposure","Focus","Sound & camera","Grade","Takes",
            if(handed99)"Right-handed" else "Left-handed","Workspaces","Island appearance","Glass settings","Classic layout","Glass studio · themes and colours","Precision rings","Gesture centre","Lock while recording")){
            when(it){
                0->fine99()
                in 1..6->switch99(listOf(0,6,1,4,0,5,3)[it])
                7->{handed99=!handed99;set99("hand",if(handed99)1 else 0);show99()}
                8->if(!rig.rolling)workspace99()else note("Finish the take before changing workspaces")
                9->settings99()
                10->if(!rig.rolling)LensGlass16.show(a){restyle20()}
                13->rings993()
                14->gestures993()
                15->if(rig.rolling)lock993()else tell993("Hold Record during a take to lock")
                12->if(!rig.rolling)ThemeStudio992(a).show()
                11->if(!rig.rolling){set99("classic",1);full=false;clean99=false;layout()}
            }
        }
    }
    private fun fine99(){
        val row=tools99?:return
        row.removeAllViews()
        if(row.tag==1){row.tag=0;row.visibility=View.GONE;show99();return}
        row.tag=1;row.visibility=View.VISIBLE
        val label=title("",12,ink,true).apply{gravity=Gravity.CENTER}
        val seek99=SeekBar(a)
        fun select(mode:Int){
            val z=rig.zoom99()
            if(mode==1&&rack.closest<=0){note("Manual focus unavailable");return}
            if(mode==2&&(rig.printFilm||rig.rolling||rig.lookId==0)){note("Choose an SDR film stock first");return}
            val min=if(mode==0)z.first else 0f
            val max=when(mode){0->z.second;1->rack.closest;else->100f}
            fun value(i:Int)=min+(max-min)*i/500f
            fun paint(i:Int){
                val x=CineMath94.text(value(i).toDouble(),2)
                label.text=listOf("$x×","$x D","$x%")[mode]
            }
            seek99.setOnSeekBarChangeListener(null);seek99.max=500
            val start=when(mode){0->z.third;1->rig.live.distance?:0f;else->rig.mix.toFloat()}
            seek99.progress=((start-min)/maxOf(.001f,max-min)*500).roundToInt().coerceIn(0,500)
            paint(seek99.progress)
            seek99.precision993{
                when(mode){
                    0->change993(5,0,true)
                    1->change993(2,0,true)
                    2->if(!rig.rolling&&!rig.printFilm){rig.mix=100;grade(rig.lookId)}
                }
                seek99.progress=when(mode){0->((1f-min)*500/max(.001f,max-min)).roundToInt();1->0;else->500}
            }
            seek99.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(b:SeekBar){}
                override fun onProgressChanged(b:SeekBar,i:Int,user:Boolean){paint(i);if(user&&mode==0)rig.zoom(value(i))}
                override fun onStopTrackingTouch(b:SeekBar){
                    if(mode==1)rack.focus(value(b.progress))
                    tell993(label.text.toString())
                    if(mode==2&&!rig.rolling&&!rig.printFilm){rig.mix=value(b.progress).roundToInt();grade(rig.lookId)}
                }
            })
        }
        listOf("Zoom","Focus","Mix").forEachIndexed{i,s->row.put(key(s,"fine$i"){select(i)}.apply{textSize=11f},49,44)}
        row.put(seek99,0,44,1f);row.put(label,64,44);row.put(key("×","fineClose"){fine99()},40,44)
        select(0);show99()
    }
    private fun glassLayout99(root:LinearLayout,top:LinearLayout,deck:FrameLayout,right:LinearLayout,action:LinearLayout,wide:Boolean){
        top.removeAllViews()
        top.put(key("‹","back"){onBackPressed()}.apply{textSize=26f;contentDescription="Back"},46,46)
        val island=FrameLayout(a)
        top.put(island,0,56,1f,4)
        island99=title("DU   /   CINE",12,accent99,true).apply{
            tag="cine94.island99";gravity=Gravity.CENTER;maxLines=2
            setPadding(unit(9),0,unit(9),0);ellipsize=android.text.TextUtils.TruncateAt.END
            if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP)
            setOnClickListener{
                if(rig.suspended)wake() else if(channel99==4)window.decorView.findViewWithTag<View>(LiveCoach.badgeTag)?.performClick()
                else{channel99=(channel99+1)%5;pulse99(it);indicators()}
            }
            setOnLongClickListener{quick99();true}
            var start=0f
            setOnTouchListener{v,e->
                if(e.actionMasked==MotionEvent.ACTION_DOWN)start=e.x
                if(e.actionMasked==MotionEvent.ACTION_MOVE&&abs(e.x-start)>unit(12))v.cancelLongPress()
                if(e.actionMasked==MotionEvent.ACTION_UP&&abs(e.x-start)>unit(28)){
                    v.isPressed=false;channel99=(channel99+if(e.x>start)4 else 1)%5;pulse99(v);indicators();true
                }else false
            }
        }
        island.addView(island99);island.addOnLayoutChangeListener{_,l,_,r,_,pl,_,pr,_->if(r-l!=pr-pl)size99()}
        top.put(key("•••","quick99"){quick99()},48,46)
        val layer=FrameLayout(a)
        val hud=row()
        (format.parent as? ViewGroup)?.removeView(format)
        format.maxWidth=unit(234);hud.put(format,0,40,1f)
        hud.put(key("Adjust","adjust99"){fine99()},70,42,0f,2)
        hud.put(key("Glass","glass16"){
            if(!rig.rolling)LensGlass16.show(a){restyle20()} else note("Finish the take first")
        }.also{glassKey99=it;it.setOnLongClickListener{
            if(!rig.rolling)ThemeStudio992(a).show()else note("Finish the take first")
            true
        }},62,42,0f,2)
        hud.put(key("Clean","expand"){clean99=!clean99;show99()}.also{cleanKey99=it},66,42)
        layer.addView(hud,FrameLayout.LayoutParams(-1,unit(46),Gravity.TOP))
        val stack=row(true);panel99=stack
        right.removeView(action);right.removeView(controls)
        stack.put(controls)
        stack.put(right,-1,0,1f)
        val fine=row().apply{tag=0;background=plate(0xbc0a131b.toInt(),24,edge)}
        tools99=fine;stack.put(fine,-1,46)
        val width=if(wide)min(494,resources.configuration.screenWidthDp*56/100).coerceAtLeast(334) else -1
        layer.addView(stack,FrameLayout.LayoutParams(if(wide)unit(width)else -1,0,Gravity.BOTTOM))
        layer.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->
            val must=(layer.height-unit(48)).coerceAtLeast(unit(48))
            val h=min(must,if(compact99)unit(if(fine.tag==1)102 else 56)else if(wide)unit(432)else max(unit(254),layer.height*57/100))
            if(stack.layoutParams.height!=h){stack.layoutParams=stack.layoutParams.apply{height=h}}
        }
        area993=FrameLayout(a).also{layer.addView(it,FrameLayout.LayoutParams(-1,-1).apply{topMargin=unit(45)})}
        root.put(layer,-1,0,1f)
        (readout.parent as? ViewGroup)?.removeView(readout)
        root.put(readout,-1,34)
        action.removeAllViews()
        val group=row();strip99=group
        group.put(key("Takes","library99"){switch99(3)},0,46,1f)
        group.put(key("Import","import"){if(!rig.rolling)importVideo()else note("Finish the take first")},0,46,1f)
        action.put(group,0,-2,1f)
        action.put(rec,68,68,0f,4)
        val more=row(true)
        foldKey99=key("Hide  ↓","fold99"){compact99=!compact99;show99();foldKey99?.let{pulse99(it)}}
        more.put(foldKey99!!,-1,44);more.put(footer,-1,30)
        action.put(more,0,-2,1f)
        other99=hud.getChildAt(1)
        root.put(action,-1,76)
        right.tag="cine94.overlay"
        right.background=Glass992.active(a)?.let{Glass992.face(a,it,"panels")}?:plate(0x39051019,20,0x406c8799)
        setContentView(FrameLayout(a).apply{addView(deck,-1,-1);addView(root,-1,-1)})
        size99();show99();refresh()
    }


    private fun layout(){
        area993=null
        modern99=opt99("classic")==0
        if(!modern99){island99=null;panel99=null}

        val cfg=resources.configuration
        val wide=cfg.screenWidthDp>=620||cfg.screenWidthDp>cfg.screenHeightDp
        val left20=Session20.left(this)
        val large20=Session20.size(this)==2 || cfg.fontScale>1.12f
        multi=wide
        val glass=LensGlass16.mix(this)
        val layered=modern99 || dock983 || glass.cinema
        val root=row(true).apply{setBackgroundColor(if(layered)Color.TRANSPARENT else base)}
        ViewCompat.setOnApplyWindowInsetsListener(root){v,win->
            val p=win.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(p.left+unit(10),p.top+unit(4),p.right+unit(10),p.bottom+unit(4));win
        }
        val top=row()
        top.put(key("‹","back"){onBackPressed()}.apply{textSize=26f;contentDescription="Back"},48,48)
        val brand=row(true).apply{setPadding(unit(14),0,0,0)}
        brand.put(title("DU   /   101.2",11,gold,true).apply{letterSpacing=.1f})
        brand.put(title("Cinematic",19,ink,true))
        top.put(brand,0,-2,1f)
        status=title("OPENING",12,mint,true).apply{
            background=plate(0xff0b181c.toInt(),30,0xff36555d.toInt());gravity=Gravity.CENTER;tag="cine94.status"
            typeface=Typeface.MONOSPACE;isSingleLine=true
            if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP)
            setOnClickListener{if(!rig.rolling){if(rig.suspended)wake()else{tab=3;park("Library");refresh()}}};isFocusable=true
        }
        top.put(key("Glass","glass16"){
            if(!rig.rolling)LensGlass16.show(a){restyle20()} else note("Finish the take first")
        },68,48,0f,3)
        top.put(status,if(wide)122 else 106,48)
        root.put(top,-1,58)
        val stage=row(!wide)
        val monitor=row(true)
        val deck=FrameLayout(a).apply{setBackgroundColor(Color.BLACK)}
        (finder.parent as? ViewGroup)?.removeView(finder)
        deck.addView(finder,-1,-1)
        overlay=Marks()
        deck.addView(overlay,-1,-1)
        deck.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->resizePreview()}
        format=title("",12,ink,true).apply{background=plate(0xcc090e16.toInt(),9,0x55597485);setPadding(unit(9),unit(4),unit(9),unit(4))}
        format.apply{
            maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END
            maxWidth=unit((if(wide && layered)cfg.screenWidthDp/2-28 else cfg.screenWidthDp-126).coerceAtLeast(88))
        }
        val hud=if(layered)FrameLayout(a) else deck
        deck.tag="cine94.deck"
        hud.addView(format,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.START).apply{leftMargin=unit(10);topMargin=unit(10)})
        val expand=key("⛶  Full","expand"){if(panel972==null)immersive(!full)}
        hud.addView(expand,FrameLayout.LayoutParams(unit(74),unit(42),Gravity.TOP or Gravity.END).apply{rightMargin=unit(8);topMargin=unit(6)})
        monitor.put(hud,-1,0,1f)
        readout=title("",13,ink,true).apply{gravity=Gravity.CENTER;tag="cine94.readout"
            typeface=Typeface.MONOSPACE;maxLines=2
            if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP)}
        if(layered){
            readout.background=plate(0x75050a10,18,0x446f8896)
            brand.background=plate(0x66050a10,16,0)
        }
        monitor.put(readout,-1,36)
        fly=row().apply{background=plate(0xcd0b141e.toInt(),34,0xbb465b6f.toInt())}
        fly.put(key("Controls","collapse"){immersive(false)},102,46,0f,4)
        fullRecord=key("Record","fullRecord",true){recordButton98()}
        fly.put(fullRecord,108,46,0f,4)
        fly.put(toneButton("toneFull972"),92,46,0f,4)
        hud.addView(fly,FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply{bottomMargin=unit(14)})
        val right=row(true)
        side=right;if(!modern99)immersive(full)
        controls=row()
        right.put(controls)
        report=title("",12,dim).apply{tag="cine94.notice";setPadding(unit(5),unit(5),unit(5),unit(5));maxLines=3}
        report.minLines=if(large20)2 else 1
        right.put(report)
        body=row(true)
        scroll=ScrollView(a).apply{addView(body);isFillViewport=false}
        right.put(scroll,-1,0,1f)
        val action=row()
        footer=title("",12,dim,true).apply{gravity=Gravity.CENTER}
        action.put(footer,0,-2,1f)
        rec=FrameLayout(a).apply{
            background=plate(0xff19191e.toInt(),50,ink);tag="cine94.record";isFocusable=true
            setOnClickListener{WorkflowTouch.action(it);recordButton98()}
            setOnLongClickListener{if(rig.rolling)lock993()else if(modern99)rings993();true}
        }
        dot=View(a)
        rec.addView(dot,FrameLayout.LayoutParams(unit(50),unit(50),Gravity.CENTER))
        action.put(rec,66,66,0f,3)
        action.put(key("Import","import"){if(!rig.rolling)importVideo() else note("Finish the take first")},0,-2,1f,5)
        if(modern99){glassLayout99(root,top,deck,right,action,wide);return}
        status.setOnLongClickListener{if(!rig.rolling){set99("classic",0);full=false;layout()};true}
        right.put(action,-1,76)
        if(layered){
            expand.background=LensGlass16.plate(a,glass.fill(),true,glass)
            format.background=LensGlass16.plate(a,glass.fill(),true,glass)
            GlassSurface16.paint(fly,glass)
            // One finder and one capture session. Keep the full-screen exit and shutter reachable.
            val layers=FrameLayout(a)
            layers.addView(monitor,-1,-1)
            val holder=LinearLayout(a).apply{
                orientation=if(wide)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            }
            val spacer=Space(a)
            if(wide){
                if(left20)holder.put(right,0,-1,1f)
                holder.put(spacer,0,-1,1.1f)
                if(!left20)holder.put(right,0,-1,1f)
                (expand.layoutParams as FrameLayout.LayoutParams).gravity=(if(left20)Gravity.END else Gravity.START) or Gravity.TOP
                (expand.layoutParams as FrameLayout.LayoutParams).topMargin=unit(46)
            }else{
                holder.put(spacer,-1,0,.87f)
                holder.put(right,-1,0,1f)
            }
            holder.setPadding(0,0,0,unit(36))
            layers.addView(holder,-1,-1)
            right.tag="cine94.overlay"
            if(wide && left20)(format.layoutParams as FrameLayout.LayoutParams).gravity=Gravity.END or Gravity.TOP
            right.setBackgroundColor(Color.argb(if(glass.live)glass.shadeAlpha() else 0,3,9,17))
            stage.put(layers,-1,-1)
        }else if(wide){
            if(left20)stage.put(right,0,-1,1f,3)
            stage.put(monitor,0,-1,1.12f)
            if(!left20)stage.put(right,0,-1,1f,3)
        }else{
            stage.put(monitor,-1,0,if(cfg.screenHeightDp>=840)1.04f else .76f)
            stage.put(right,-1,0,1f)
        }
        root.put(stage,-1,0,1f)
        if(layered){
            // Only the finder and its marks extend under the controls. Respect insets on every tap target.
            setContentView(FrameLayout(a).apply{addView(deck,-1,-1);addView(root,-1,-1)})
        }else setContentView(root)
        refresh()
    }
    internal var recordPrompt:AlertDialog?=null
        private set
    internal var sheet966:AlertDialog?=null
    private val opened104=System.currentTimeMillis()
    private var smallUntil104=0L
    private var nextBlack104=0L
    private var scan104=false
    private var recoveryCount9711=0
    private var queue9711:List<Int> = emptyList()
    private var sweepGeneration9711=0
    private var restoreBind9712=false
    private var restoreRate9711:Int?=null
    private var restoreBits9711=0
    private fun cancelSweep9711(message:String="",restore:Boolean=true){
        sweepGeneration9711++
        rig.after9711=null
        queue9711=emptyList()
        val rate=restoreRate9711?:return
        restoreRate9711=null
        if(restore&&!rig.rolling){
            rig.fps=rate;rig.rate=restoreBits9711
            if(!rig.suspended&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)&&hasWindowFocus())rig.bind()
            else if(!rig.suspended){restoreBind9712=true;refresh()}else refresh()
        }
        if(message.isNotBlank())note(message)
    }
    // A sweep only owns fps and bitrate on the current lens. No automatic
    // reopening after pause, backgrounding, a manual stop or an encoding failure.
    private fun sweep9711(seconds:Int){
        val m=rig.mode?:return
        val rates=rig.rates.filter{it in listOf(24,25,30,50,60)}
        if(rates.isEmpty())return note("No standard fixed rates for this combination.")
        if(!rig.ready||rig.iso>0||rig.fractional||rig.printFilm||rig.aeLock)
            return note("Choose a clean master and automatic exposure first.")
        val bytes=rates.sumOf{Field966.estimate(seconds,m.short,0,it)}
        val prompt="Record ${rates.size} separate $seconds s clips, using ${rates.joinToString()} fps at Auto bitrate. "+
            (if(rig.audio)"The microphone will be on." else "Sound is off.")+
            "\n\nAllow about ${CineMath94.text(bytes/1e9,1)} GB. Stay on this screen. Stop cancels the remaining tests."
        confirm("Test this format?",prompt,"Start sweep"){
            if(!rig.ready||rig.mode!=m||CineMedia94.dir(a).usableSpace<bytes){
                note("Check camera readiness and free space.");return@confirm
            }
            restoreRate9711=rig.fps;restoreBits9711=rig.rate
            queue9711=rates
            val ticket=++sweepGeneration9711
            fun next(){
                if(ticket!=sweepGeneration9711)return
                if(queue9711.isEmpty()){cancelSweep9711("Sweep complete · see Test history");return}
                if(rig.rolling||rig.mode!=m||rig.suspended||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)){
                    cancelSweep9711("Sweep stopped");return
                }
                rig.fps=queue9711.first();queue9711=queue9711.drop(1);rig.rate=0
                rig.bind()
                val deadline=SystemClock.elapsedRealtime()+12000
                val poll=object:Runnable{
                    override fun run(){
                        if(ticket!=sweepGeneration9711)return
                        if(SystemClock.elapsedRealtime()>deadline||rig.mode!=m||rig.suspended||
                            rig.rolling||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)){
                            cancelSweep9711("Sweep interrupted");return
                        }
                        if(!rig.ready||!hasWindowFocus()){main.postDelayed(this,250);return}
                        rig.after9711={result->
                            if(ticket==sweepGeneration9711){
                                if(result==null||!Safety9712.canContinue(result)||result.optInt("finalizeError")!=0||result.optString("stopReason")!="Duration limit"||
                                    result.optBoolean("stalled")||result.optBoolean("lensChanged")||!hasWindowFocus())
                                    cancelSweep9711("Sweep ended. Review the last file.")
                                else main.postDelayed({next()},1200)
                            }
                        }
                        rig.record(test965=true,seconds966=seconds)
                        if(!rig.rolling)cancelSweep9711("Sweep stopped before capture")
                    }
                }
                main.postDelayed(poll,500)
            }
            next()
        }
    }
    private fun detect9711(){
        val ctx=applicationContext
        CineMedia94.worker.execute{
            val pending=CineMedia94.takes(ctx).filter{file->
                val j=CineMedia94.data(file)
                if(j.optString("state")=="pending"&&j.optLong("created")<opened104&&file.length()>0&&file.lastModified()<opened104-5000){
                    runCatching{CineMedia94.review(ctx,file)}
                }
                Safety9712.interrupted(j)
            }
            main.post{
                if(!isDestroyed&&!isFinishing&&pending.isNotEmpty()&&!rig.rolling){
                    recoveryCount9711=pending.size
                    note("${pending.size} take(s) need review · Performance lab")
                    refresh()
                }
            }
        }
    }
    private var drive9711:String?=null
    private fun writeTest9711(){
        if(rig.rolling||!rig.ready)return
        val available=CineMedia94.dir(a).usableSpace
        if(available<450000000L)return note("Free more space before testing")
        val need=projected971()/8e6
        drive9711="Testing…"
        val ctx=applicationContext
        CineMedia94.worker.execute{
            val verdict=runCatching{
                val block=ByteArray(1024*1024)
                java.util.Random(9711).nextBytes(block)
                val file=File.createTempFile("du-write-", ".tmp", CineMedia94.dir(ctx))
                try{
                    val start=SystemClock.elapsedRealtimeNanos()
                    file.outputStream().use{out->repeat(32){out.write(block)};out.fd.sync()}
                    val speed=file.length()*1000.0/max(1L,SystemClock.elapsedRealtimeNanos()-start)
                    "${CineMath94.text(speed,1)} MB/s   ·   estimate ${CineMath94.text(need,1)} MB/s\n"+
                        (if(speed<need*1.5)"Limited margin. Reduce bitrate before a long take." else "Short burst passed. Check sustained recording separately.")
                }finally{file.delete()}
            }.getOrDefault("Write test failed. Check storage.")
            main.post{
                drive9711=verdict
                if(!isDestroyed&&!isFinishing&&!rig.rolling)note(verdict)
            }
        }
    }
    private fun tests9711(){
        val m=rig.mode?:return
        val rows=Stability9711.history(a)
        val same=rows.filter{it.optString("mode9711")==m.key}
        val best=Stability9711.best(rows).firstOrNull{it.optString("lens")==m.label}
        val past=Stability9711.timeToPressure(same.filter{it.optString("power971")==power971.names[power971.profile]})
        val bytes=CineMedia94.dir(a).usableSpace
        panel966("Recording checks",m.label+"   /   "+m.name+"   ·   "+m.codec+"   ·   "+m.profile){d->
            box966("FIXED RATES   /   "+rig.rates.joinToString("  ").ifEmpty{"None"},
                "Sweep the available standard rates for this lens and format. A 30 s screen is preliminary. Use 2 min for verification.")
            duo966(key("30 s sweep","screen9711"){d.dismiss();sweep9711(30)},key("2 min sweep","batch9711"){d.dismiss();sweep9711(120)})
            val estimate=Field966.estimate(1800,m.short,rig.rate,rig.fps)
            box966("ENDURANCE   /   "+power971.names[power971.profile],
                "One timed take at the current settings. Allow ${CineMath94.text(estimate/1e9,1)} GB for 30 min. ${CineMath94.text(bytes/1e9,1)} GB free.\n"+
                (past?.let{"Previous warm threshold around $it s. Conditions can change."}?:"No repeatable heat history yet."))
            duo966(key("30 minutes","half9711"){d.dismiss();begin(true,1800)},key("60 minutes","hour9711"){d.dismiss();begin(true,3600)})
            box966("WRITE SPEED   /   32 MiB",drive9711?:"Checks a temporary file in the recording folder. Reopen to see the last result.")
            duo966(key("Test storage","drive9711"){d.dismiss();writeTest9711()},key("History","history9711"){d.dismiss();trend9711()})
            box966("BEST VERIFIED   /   "+m.label,best?.let{summary9711(it)}?:"No sustained pass on this build. Check each intended format.")
            put(key("Verified modes","best9711"){d.dismiss();checks971()},m=3)
        }
    }
    private fun summary9711(j:org.json.JSONObject):String{
        val rate=j.optDouble("fractionalFps",j.optInt("fps").toDouble())
        return j.optString("lens")+"   ·   "+j.optString("fileWidth","—")+" × "+j.optString("fileHeight","—")+
            "   ·   "+j.optString("codec")+"   ·   "+j.optString("profile")+"\n"+
            CineMath94.text(rate,3)+" requested   /   "+CineMath94.text(j.optDouble("fileFps",0.0),3)+" fps saved   ·   "+j.optString("power971")
    }
    private fun trend9711(){
        val rows=Stability9711.history(a)
        panel966("Recording history","Most recent 120 timed tests   /   Stored on this device"){d->
            if(rows.isEmpty())box966("NO MEASUREMENTS","Use Recording checks to run a timed take.")
            put(key("Recording checks","again9711"){d.dismiss();tests9711()},m=3)
            for(j in rows.take(16)){
                val rate=j.optDouble("fractionalFps",j.optInt("fps",0).toDouble())
                val ratio=if(rate>0)j.optDouble("fileFps",0.0)/rate else 0.0
                val ok=j.optBoolean("passed")
                val start=j.optInt("batteryStart",-1)
                val end=j.optInt("batteryEnd",-1)
                val usage=if(start in 0..100&&end in 0..100)"$start → $end%" else "—"
                box966(Stability9711.grade(j.optInt("limitSeconds"))+"    /    "+(if(ok)"Passed" else "Review"),
                    summary9711(j)+"\nHeat "+j.optInt("heatPeak")+"   ·   Battery "+usage+
                    "   ·   "+j.optInt("fileGaps")+" gaps\nRecorder lag peak "+j.optInt("lag9711")+" ms")
                if(rate>0){
                    put(ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
                        max=1000;progress=(ratio*1000).roundToInt().coerceIn(0,1000)
                        progressTintList=android.content.res.ColorStateList.valueOf(if(ok)mint else gold)
                        contentDescription="Saved rate "+(ratio*100).roundToInt()+" percent of requested"
                    },-1,12,0f,5)
                }
            }
            if(rows.size>16)put(key("All test summaries","all9711"){d.dismiss();message("Timed results",rows.joinToString("\n\n"){
                Stability9711.grade(it.optInt("limitSeconds"))+" · "+(if(it.optBoolean("passed"))"Pass" else "Review")+"\n"+summary9711(it)
            })},m=3)
        }
    }
    private fun trace9711(j:org.json.JSONObject){
        val data=j.optString("trace9711").split('|').filter{it.isNotBlank()}.map{it.split(',')}.filter{it.size==6}
        panel966("Take diagnostics","Heat, battery and recording workload"){_->
            box966("TIMING   /   "+j.optString("fileCodec","—"),
                "Estimated missing frames   ·   "+j.optString("missing9711","—")+"\n"+
                "Peak output lag   ·   "+j.optString("lag9711","—")+" ms\nLongest progress gap   ·   "+j.optString("ioGap9711","—")+" ms\n"+
                "Peak output   ·   "+(if(j.has("peakBits9711"))(j.optLong("peakBits9711")/1000000).toString() else "—")+" Mb/s\n"+j.optString("sync965","Sync unmeasured"))
            if(j.has("captureFailures9712"))box966("CAMERA REPORT",
                "Capture failures   ·   "+j.optInt("captureFailures9712")+"\nLost buffers   ·   "+j.optInt("lostBuffers9712")+
                (if(j.has("encoderBufferLoss9712"))"\nEncoder buffers lost   ·   "+j.optInt("encoderBufferLoss9712") else "   /   all outputs")+
                (if(j.optBoolean("reducedView9712"))"\nPreview scaled during recording" else ""))
            if(j.has("gpuMs9711")&&j.optLong("gpuMs9711")>0)box966("UI GPU","Last measured frame   ·   "+j.optLong("gpuMs9711")+" ms")
            if(j.has("coverage9711"))box966("SENSOR AREA",j.optString("coverage9711"))
            put(info("Lost buffers can include preview frames. Timing gaps estimate missing frames. Output lag includes encoding, storage and scheduling. CPU use is per core."))
            if(data.isNotEmpty()){
                val high=j.optInt("heatPeak",data.maxOf{it[1].toIntOrNull()?:0})
                box966("THERMAL HISTORY   /   PEAK $high","Each point is sampled about every 11 s. Levels range from 0 to 6.")
                put(object:View(a){
                    override fun onDraw(c:Canvas){
                        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
                        val step=width.toFloat()/data.size
                        data.forEachIndexed{i,v->
                            val y=(v[1].toIntOrNull()?:0).coerceIn(-1,6)
                            paint.color=when{y<0->dim;y>=2->gold;else->mint}
                            c.drawRect(i*step,height*(1f-(y+1).coerceAtLeast(1)/7f),i*step+step*.85f,height.toFloat(),paint)
                        }
                    }
                },-1,66,0f,5)
                val selected=data.filterIndexed{i,_->i%max(1,data.size/12)==0||i==data.lastIndex}
                box966("ELAPSED   /   BATTERY   /   CPU   /   RATE",selected.joinToString("\n"){
                    "${it[0]} s    ·    ${it[2]} °C    ·    ${it[4]}%    ·    ${it[5]} Mb/s"
                })
            }
        }
    }

    private val power971 get()=rig.power971
    private var direct971:Direct971?=null
    private var directSheet971:AlertDialog?=null
    private var brightness971:Float?=null
    private val metrics971=Window.OnFrameMetricsAvailableListener{_,frame,_->
        if(rig.rolling)power971.frame(frame.getMetric(FrameMetrics.TOTAL_DURATION))
        if(Build.VERSION.SDK_INT>=31)power971.gpu(frame.getMetric(FrameMetrics.GPU_DURATION))
    }
    private fun display971(active:Boolean){
        val attrs=window.attributes
        if(active&&power971.profile==2){
            if(brightness971==null)brightness971=attrs.screenBrightness
            val current=attrs.screenBrightness.takeIf{it>=0}?:runCatching{
                android.provider.Settings.System.getInt(contentResolver,android.provider.Settings.System.SCREEN_BRIGHTNESS)/255f
            }.getOrDefault(.25f)
            attrs.screenBrightness=min(current,.25f)
        }else{
            attrs.screenBrightness=brightness971?:return
            brightness971=null
        }
        window.attributes=attrs
    }
    private fun projected971():Long{
        val m=rig.mode
        if(rig.rolling&&rig.bps>0)return Stability9711.rate(rig.bps,rig.load9711.recent)
        return (rig.rate.takeIf{it>0}?:Engine971.speed(m?.short?:1080,rig.fps,m?.codec=="HEVC"))*1000000L
    }
    private fun thermal971(){
        power971.read(SystemClock.elapsedRealtime(),level())
        val free=CineMedia94.dir(a).usableSpace
        val bits=projected971()
        val status=if(Build.VERSION.SDK_INT>=29)listOf("Normal","Light","Moderate","Severe","Critical","Emergency","Shutdown").getOrNull(level()) else null
        panel966("Thermal engine 3.0","Monitor workload   /   Recording format stays fixed"){d->
            box966(status?:"Thermal status unavailable",power971.summary()+"\n"+
                if(power971.risk)"Heat warning · reduce load and take a cooling break." else "No early warning from available readings.")
            put(info("Heat warnings keep the camera available. Android can still slow or stop capture. Stop filming if the phone feels hot."))
            put(info(power971.eta?.let{"At this trend, severe pressure in about $it s. Allow a cooling break."}
                ?:"100% forecast means severe pressure. Battery temperature is separate."))
            if(Build.VERSION.SDK_INT>=31&&power971.gpuMs>0)put(info("Last UI GPU frame   ·   "+power971.gpuMs+" ms"))
            fun preset(i:Int)=key(power971.names[i],"power971.$i",power971.profile==i){
                d.dismiss()
                power971.select(i)
                display971(true)
                thermal();applyLook();refresh();thermal971()
            }
            duo966(preset(1),preset(2))
            put(preset(0),m=3)
            box966("PREVIEW   /   ${rig.previewWidth} px requested",
                "Endurance limits the preview to 720p. Saver requests 360p and reduces effects. Standard restores your preference when the device cools.")
            box966("STORAGE   /   ≈ ${Engine971.minutes(free,bits)} min",
                CineMath94.text(free/1e9,2)+" GB free   ·   "+(Engine971.guard(bits)/1000000)+" MB reserved for finalisation. Estimates use the selected or expected bitrate.")
            put(key("Adapt to render load   ·   "+(if(power971.adaptive)"On" else "Off"),"adapt9711",power971.adaptive){
                d.dismiss();power971.toggleLoad();thermal971()
            },m=3)
            put(key("Performance lab","perf971"){d.dismiss();lab971()},m=3)
        }
    }

    private fun engine971(){
        val m=rig.mode?:return note("Wait for camera access")
        val options=rig.modes.filter{it.lens==m.lens&&it.quality==m.quality&&it.hdr==m.hdr}
        val size=runCatching{androidx.camera.video.QualitySelector.getResolution(m.info,m.quality)}.getOrNull()
        val hz=rig.fps.takeIf{it>0}?:30
        val low=CineMedia94.dir(a).usableSpace<5_000_000_000
        val hot=level()>0||power971.slow
        val supported=options.filter{size!=null&&Engine971.hardware(size,hz,it.codec=="HEVC")}
        val measured=Stability9711.best(Stability9711.history(a)).firstOrNull{row->
            supported.any{it.key==row.optString("mode9711")}&&row.optInt("fps")==hz&&
                row.has("fractionalFps")==rig.fractional&&row.optString("lensLock")==rack.requestedPhysical.orEmpty()&&
                row.optString("power971")==power971.names[power971.profile]&&row.optBoolean("audio")==rig.audio
        }
        val choice=measured?.optString("codec")?:Engine971.recommend(supported.any{it.codec=="AVC"},supported.any{it.codec=="HEVC"},hot,low,m.short>=2160)
        val target=supported.firstOrNull{it.codec==choice}
        panel966("DU Cinema Engine 2.0",m.label+"   /   "+(size?:m.name)+"   /   "+m.profile+"   ·   "+m.codec){d->
            box966("MASTER   /   "+(if(rig.printFilm)"Print film" else "Clean"),
                (if(rig.fps==0)"Auto fps" else rig.rateText+" fps")+"   ·   "+(if(rig.audio)"Mic" else "Silent")+"   ·   "+power971.names[power971.profile]+
                    "\nMonitor   ·   "+(if(rig.monitorBypass)"Bypassed" else Prism942.names[rig.lookId]))
            duo966(key("Lens map","lensMap971"){d.dismiss();lenses971()},key("Thermal","thermals971"){d.dismiss();thermal971()})
            val rates=rig.rates.filter{it in listOf(24,25,30,50,60)}
            box966("4K   /   SESSION RATES",if(m.short==2160)rates.joinToString("   ·   ").ifEmpty{"No standard fixed rates"} else "Choose 4K to query this lens and codec.")
            duo966(key("4K setup","four971"){d.dismiss();four971(m)},key("Rate check","rates971"){d.dismiss();rates966()})
            box966("ENCODER   /   "+(choice?:"Manual"),when{
                target==null->"No confirmed hardware candidate at $hz fps. Keep the current format or review Format."
                measured!=null->"Previously passed on this lens and rate. Verify any change to settings."
                low->"Low space. Check the bitrate and reserve before a long take."
                hot->"Monitoring budget reduced. An available hardware path is preferred."
                else->"Hardware candidate at $hz fps. Verify the output with a timed take."
            })
            if(target!=null&&m!=target)put(key("Use $choice","codec971"){d.dismiss()
                confirm("Switch to $choice?","Returns to auto exposure, rate and clean recording. Recheck sound and framing.","Switch"){select(target)}
            },m=3)
            put(key("Recording checks","batchPanel9711"){d.dismiss();tests9711()},m=3)
            duo966(key("Performance lab","lab971"){d.dismiss();lab971()},key("Verified modes","checks971"){d.dismiss();checks971()})
        }
    }
    private fun four971(m:CineRig94.Mode){
        val options=rig.modes.filter{it.lens==m.lens&&it.short==2160}
        if(options.isEmpty())return note("No 4K profile on this lens")
        if(m.short!=2160){
            choose("4K · reset to clean master and auto exposure",options.map{it.profile+" / "+it.codec}){select(options[it])}
            return
        }
        val size=androidx.camera.video.QualitySelector.getResolution(m.info,m.quality)?:return note("No encoder dimensions")
        val choices=rig.rates.filter{it in listOf(24,25,30,50,60)}.map{hz->
            val ceiling=VideoEngine.ceiling(size,hz,m.mime,m.hdr)
            val rate=Engine971.speed(m.short,hz,m.codec=="HEVC")
            hz to if(ceiling?.contains(rate*1000000)==true)rate else 0
        }
        choose("4K · auto exposure · verify in Rate check",choices.map{(hz,r)->"$hz fps    /    "+if(r>0)"$r Mb/s" else "Auto bitrate"}){i->
            val (hz,r)=choices[i]
            rig.reset(false);rig.fps=hz;rig.rate=r;rig.bind()
        }
    }
    private fun checks971(){
        val store=duSharedPreferences("du.checks."+Build.FINGERPRINT.hashCode(),0)
        val rows=store.all.entries.sortedByDescending{abs(it.value as? Long?:0L)}
        panel966("Verified modes","Local   /   This system build   /   2 min or longer"){d->
            put(info("A pass requires measured cadence, sensor period, matching file format and a stable lens. Retest after changing settings."))
            if(rows.isEmpty())box966("NO TIMED RESULTS","Select a fixed rate, then run the two-minute test. Auto is a baseline only.")
            put(key("Run rate check","rateTest971"){d.dismiss();rates966()},m=3)
            for(row in rows.take(40)){
                val t=row.value as? Long?:continue
                box966((if(t>0)"Passed" else "Review")+"    /    "+java.text.DateFormat.getDateInstance().format(java.util.Date(abs(t))),row.key)
            }
            put(key("Compare timed takes","compare9711"){d.dismiss();trend9711()},m=3)
            if(rows.isNotEmpty()||Stability9711.history(a).isNotEmpty())put(key("Clear local results","clear971"){d.dismiss()
                confirm("Clear the local index?","The original takes and timing reports remain available.","Clear"){store.edit().clear().apply();Stability9711.store(a).edit().clear().apply()}
            },m=3)
        }
    }
    private fun lenses971(){
        val m=rig.mode?:return note("Wait for camera access")
        val ids=listOf(m.lens)+rack.physical
        CineMedia94.worker.execute{
            val lenses=ids.mapNotNull{id->runCatching{Engine971.survey(applicationContext,id,id==m.lens)}.getOrNull()}
            main.post{
                if(isDestroyed||isFinishing||rig.mode!=m||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))return@post
                panel966("Lens map",m.label+"   /   Observed physical ID   "+(rig.live.physical?:"—")){d->
                    duo966(key("Change camera","change971"){d.dismiss();this@Cinema94.lenses()},key("Automatic","auto971",rack.requestedPhysical==null){
                        d.dismiss();rack.requestedPhysical=null;rack.calibrate(0);rig.bind()
                    })
                    if(lenses.isEmpty())put(info("Sensor information unavailable. Try Camera map."))
                    for(l in lenses){
                        box966(l.heading,l.detail)
                        if(l.id!=m.lens)put(key("Request ID "+l.id,"lens971."+l.id,rack.requestedPhysical==l.id){
                            d.dismiss();rack.requestedPhysical=l.id;rack.calibrate(0);rig.bind()
                        },m=3)
                    }
                    val formats=lenses.firstOrNull{it.id==m.lens}?.choices.orEmpty()
                    box966("GATE RATIO   /   8K   /   AV1","Gate ratio matches the active sensor shape within 1%. A crop can still occur. Only the saved dimensions can be checked. "+
                        if(formats.isEmpty())"No compatible direct modes found." else "Direct mode uses the group camera, automatic exposure and clean SDR.")
                    if(formats.isNotEmpty())put(key("Choose direct mode","direct971"){
                        d.dismiss()
                        choose("Advertised candidates · verify after capture",formats.map{it.label}){index->
                            val spec=formats[index]
                            confirm("Use direct recording?",spec.label+"   /   "+spec.mbps+" Mb/s\n"+
                                (if(rig.audio)"Mic on" else "Silent")+" · approximate framing. Closing saves the take. Manual controls and film are restored on return.","Open preview"){openDirect971(spec)}
                        }
                    },m=3)
                }
            }
        }
    }

    private fun openDirect971(spec:Engine971.Direct){
        if(!rig.ready||direct971!=null||ModeFaces.session()!=null||IslandAppCallState.current84()?.active()==true)
            return note("Check camera availability and active calls")
        park("Direct capture")
        val surface=TextureView(a)
        val status=title("Opening camera…",13,mint)
        val button=key("Record","directRecord971"){
            direct971?.let{if(it.since==0L)it.start() else it.finish("Stopped")}
        }.apply{isEnabled=false}
        val header=row().apply{put(title("DU   /   DIRECT",16,gold,true),0,-2,1f)}
        val layout=row(true).apply{
            setPadding(unit(16),unit(16),unit(16),unit(16))
            background=plate(base,18,edge)
            put(header);put(info(spec.label));put(surface,-1,0,1f);put(status,m=6)
            duo966(button,key("Exit","endDirect971"){direct971?.finish("Closed")})
        }
        val d=AlertDialog.Builder(a).setView(layout).create()
        directSheet971=d
        LiveCoach.placeInHeader(a,d.window,header)
        val task=Direct971(applicationContext,spec,rig.audio,windowManager.defaultDisplay.rotation*90,{
            button.isEnabled=true;status.text="Ready   /   Clean SDR"
        }){reason->
            direct971=null
            directSheet971=null
            d.dismiss()
            note(reason)
            if(!isDestroyed&&!isFinishing&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))wake()
        }
        direct971=task
        surface.surfaceTextureListener=object:TextureView.SurfaceTextureListener{
            override fun onSurfaceTextureAvailable(tex:SurfaceTexture,w:Int,h:Int){task.open(tex)}
            override fun onSurfaceTextureSizeChanged(tex:SurfaceTexture,w:Int,h:Int){}
            override fun onSurfaceTextureUpdated(tex:SurfaceTexture){}
            override fun onSurfaceTextureDestroyed(tex:SurfaceTexture):Boolean{task.finish("Preview closed");return true}
        }
        d.setOnDismissListener{task.finish("Closed")}
        d.setCanceledOnTouchOutside(false)
        d.show()
        d.window?.apply{
            addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            setLayout(-1,-1)
        }
        val poll=object:Runnable{
            override fun run(){
                if(direct971!==task)return
                task.check()
                if(task.since!=0L){
                    button.text="Stop";button.setTextColor(coral)
                    status.text="REC   ·   "+((SystemClock.elapsedRealtime()-task.since)/1000)+" s"
                }else if(button.isEnabled)status.text="Ready   /   Clean SDR"
                val pressure=level()
                if(pressure>=2&&button.isEnabled)status.append("   ·   "+Heat942.warning(pressure))
                status.setTextColor(if(pressure>=4)coral else if(pressure>=2)gold else mint)
                main.postDelayed(this,500)
            }
        }
        main.post(poll)
    }

    private fun lab971(){
        CineMedia94.worker.execute{
            val list=CineMedia94.takes(applicationContext).map{it to CineMedia94.data(it)}
            val pending=list.filter{Safety9712.interrupted(it.second)}
            main.post{
                if(isFinishing||isDestroyed||rig.rolling||direct971!=null||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))return@post
                panel966("Performance lab","Recent takes   /   File and monitor measurements"){d->
                    duo966(key("Compare tests","compareLab9711"){d.dismiss();trend9711()},key("Recording checks","menu9711"){d.dismiss();tests9711()})
                    duo966(key("Verified modes","passed971"){d.dismiss();checks971()},key("Timed check","timed971"){d.dismiss();rates966()})
                    if(pending.isNotEmpty()){
                        box966("RECOVERY   /   "+pending.size+" to inspect","Recheck interrupted files without rewriting the original video. An unfinished MP4 may be unreadable.")
                        put(key("Select interrupted take","rescue9711"){
                            d.dismiss()
                            choose("Recheck or rescue a copy",pending.map{it.first.nameWithoutExtension+" · "+it.second.optString("state","Unknown")}){i->take(pending[i].first)}
                        },m=3)
                        put(key("Inspect latest interruption","recover971"){
                            d.dismiss()
                            val f=pending.first().first
                            CineMedia94.worker.execute{
                                val result=runCatching{CineMedia94.review(applicationContext,f).optString("result")}.getOrDefault("Could not read this MP4. Original retained.")
                                main.post{note(result)}
                            }
                        },m=3)
                    }
                    if(list.isEmpty())box966("NO TAKES","Make a short recording or run a timed check.")
                    for((n,item) in list.take(6).withIndex()){
                        val j=item.second
                        val title=j.optString("lens","Take")+"   ·   "+j.optString("fileWidth","—")+" × "+j.optString("fileHeight","—")+"   /   "+j.optString("fileCodec","—")
                        val draw=if(j.optInt("draws971")>0)"\nUI frames >33 ms   "+j.optInt("slowDraws971")+" / "+j.optInt("draws971")+"   ·   peak "+j.optDouble("maxDrawMs971",0.0).roundToInt()+" ms" else ""
                        box966(title,j.optString("dimensions971",j.optString("state"))+"   ·   "+j.optString("result","Awaiting analysis")+
                            "\n"+CineMath94.text(j.optDouble("fileFps",0.0),3)+" fps   ·   File gaps "+j.optString("fileGaps","—")+"   ·   Sensor gaps "+j.optString("gaps","—")+
                            "\nBattery "+j.optString("batteryStart","—")+" → "+j.optString("batteryEnd","—")+"%   ·   Peak heat "+j.optString("heatPeak","—")+
                            draw+"\n"+j.optString("power971","Direct / earlier take")+"   ·   "+(if(j.optBoolean("stalled"))"Write stall" else "Encoder code "+j.optString("finalizeError","—"))+
                            (if(j.optString("stopReason").isBlank())"" else "   ·   "+j.optString("stopReason")))
                        duo966(key("Inspect take","details971.$n"){d.dismiss();take(item.first)},key("Diagnostics","trace9711.$n"){d.dismiss();trace9711(j)})
                    }
                    put(info("Gaps are timing events, not a count of lost pictures. UI timings measure Android window rendering. Thermal levels run from 0 to 6."))
                }
            }
        }
    }

    private var pendingReport966:String?=null
    private fun panel966(heading:String,subtitle:String,content:LinearLayout.(AlertDialog)->Unit){
        if(isDestroyed||isFinishing||rig.rolling)return
        val headingRow=row().apply{
            put(row(true).apply{
                put(title("DU   /   101.2     •     CINEMATIC",11,gold,true),m=4)
                put(title(heading,23,ink,true),m=4)
            },0,-2,1f)
        }
        val column=row(true).apply{
            setPadding(unit(18),unit(16),unit(18),unit(14))
            background=plate(0xff09131D.toInt(),24,0xff384b60.toInt())
            put(headingRow)
            put(title(subtitle,13,dim),m=4)
        }
        val dialog=AlertDialog.Builder(this).setView(ScrollView(this).apply{addView(column)}).create()
        LiveCoach.placeInHeader(this,dialog.window,headingRow)
        column.content(dialog)
        column.put(key("Close","close966"){dialog.dismiss()},m=3)
        sheet966?.dismiss();sheet966=dialog
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }
    private fun LinearLayout.duo966(first:View,second:View){
        put(row().apply{put(first,0,-2,1f,3);put(second,0,-2,1f,3)})
    }
    private fun LinearLayout.box966(label:String,detail:String){
        put(row(true).apply{
            background=plate(0xff122130.toInt(),16)
            setPadding(unit(12),unit(9),unit(12),unit(9))
            put(title(label,12,mint,true))
            put(title(detail,14,ink),m=2)
        },m=4)
    }

    private fun samsungCamera966(){
        if(rig.rolling)return note("Finish this take first")
        confirm("Open Samsung Camera?","Select Pro Video and enable LOG. Return here and choose the original recording. Only Samsung Camera controls this switch.","Open camera"){
            runCatching{
                park("Samsung Camera")
                startActivity(Intent(android.provider.MediaStore.INTENT_ACTION_VIDEO_CAMERA).setPackage("com.sec.android.app.camera"))
                returning965=true
            }.onFailure{note("Open Samsung Camera manually, then import the original.");if(rig.suspended)refresh()}
        }
    }
    private val logPrefs966 get()=applicationContext.duSharedPreferences("du.studio943",0)
    private val lut966 get()=File(noBackupFilesDir,"samsung-log-962.cube")
    private fun log966(){
        val pin=logPrefs966.getString("samsung962",null)
        panel966("Samsung Log","Capture in Samsung Camera  /  Grade in DU"){d->
            box966("01    /    INPUT TRANSFORM",if(pin==null)"No saved conversion. Choose Samsung Log to Rec709 3DLUT v1.0." else "Saved fingerprint   "+pin.take(16)+"…\nDU rechecks the file before applying it.")
            duo966(key("Samsung LUT ↗","official966"){
                runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(Log962.page)))}.onFailure{note("Visit Samsung Developer → Samsung Log Video")}
            },key(if(pin==null)"Install .cube" else "Replace .cube","setup966",true){
                d.dismiss()
                runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),966)}
                    .onFailure{note("No document picker installed")}
            })
            if(pin!=null)duo966(key("Verify LUT","verify966"){
                CineMedia94.worker.execute{
                    val checked=runCatching{check(Log962.digest(lut966)==pin);Render943.checkedInput(lut966,"Samsung Log 2020")}
                    main.post{if(d.isShowing)note(checked.getOrNull()?.let{"$it³ · fingerprint matches"}?:"Saved file changed or missing · replace the LUT")}
                }
            },key("Forget LUT","forget966"){
                confirm("Forget Samsung LUT?","Remove the private technical conversion from this device? Original takes remain intact.","Forget"){
                    logPrefs966.edit().remove("samsung962").apply()
                    CineMedia94.worker.execute{lut966.delete()}
                    d.dismiss();log966()
                }
            })
            box966("02    /    PRO VIDEO","Enable LOG in Samsung Camera. Keep the original. DU cannot switch on Samsung LOG directly.")
            duo966(key("Open camera","go966",true){d.dismiss();samsungCamera966()},key("Import original","original966"){d.dismiss();importVideo()})
            box966("03    /    DEVELOP","Confirm the original after import. Check the conversion before adding a film stock. HLG and SDR need their own profiles.")
        }
    }
    private fun install966(u:Uri){
        val app=applicationContext
        CineMedia94.worker.execute{
            val tmp=runCatching{File.createTempFile("lut966-",".cube",app.noBackupFilesDir)}.getOrNull()
            if(tmp==null){main.post{note("Check free storage")};return@execute}
            val result=runCatching{
                val n=app.contentResolver.openInputStream(u)!!.use{Field966.importCube(it,tmp)}
                n to Log962.digest(tmp)
            }
            main.post{
                if(result.isFailure||isFinishing||isDestroyed||rig.rolling){
                    tmp.delete()
                    if(result.isFailure)note("Choose a full-domain 3D technical cube, up to 65³ and 24 MB")
                    return@post
                }
                val (n,pin)=result.getOrThrow()
                AlertDialog.Builder(a).setTitle("Install Samsung conversion?")
                    .setMessage("$n³ cube  ·  SHA-256 ${pin.take(16)}…\n\nOnly install the official Samsung Log to Rec709 conversion for expanded RGB. DU validates the file structure and records its fingerprint. Confirm the publisher yourself.")
                    .setNegativeButton("Cancel"){_,_->tmp.delete()}.setOnCancelListener{tmp.delete()}
                    .setPositiveButton("Install"){_,_->
                        CineMedia94.worker.execute{
                            val ok=runCatching{
                                check(Log962.digest(tmp)==pin)
                                check(tmp.renameTo(lut966))
                                check(logPrefs966.edit().putString("samsung962",pin).commit())
                            }.isSuccess
                            tmp.delete()
                            main.post{note(if(ok)"Conversion installed" else "Could not save conversion");log966()}
                        }
                    }.show()
            }
        }
    }

    private fun rates966(){
        val mode=rig.mode?:return note("Wait for the camera")
        val period=rig.appliedPeriod966
        val timing=if(period>0)CineMath94.text(period/1e6,3)+" ms   /   "+CineMath94.text(1e9/period,3)+" fps" else "Awaiting sensor period"
        val rate=if(rig.fps>0)rig.rateText+" fps" else "Auto fps"
        val size=Field966.estimate(120,mode.short,rig.rate,rig.fps)
        panel966("Frame rate check",mode.label+"   /   "+mode.name+" "+mode.profile+"   /   "+mode.codec){d->
            box966("CAPTURE    /    $rate","Last sensor period   ·   $timing\nFixed modes   ·   "+rig.rates.joinToString("  ").ifEmpty{"None advertised"})
            duo966(key("Choose rate","choose966"){d.dismiss();speed()},key("Refresh","refresh966"){d.dismiss();rates966()})
            box966("ONE TAKE    /    AUTO STOP","Use a slow pan and clap at both ends. The two-minute test needs about "+CineMath94.text(size/1e9,2)+" GB including a reserve. Current sound is "+(if(rig.audio)"on." else "off."))
            duo966(key("30 seconds","short966"){d.dismiss();begin(true)},key("2 minutes","long966",true){d.dismiss();begin(true,120)})
            duo966(key("Test history","history966"){d.dismiss();history966()},key("Run series","series9711"){d.dismiss();tests9711()})
            put(info("The sensor period is a live reading. Review the saved timestamps before trusting a fixed rate."))
        }
    }
    internal fun history966(){
        CineMedia94.worker.execute{
            val saved=CineMedia94.takes(applicationContext).asSequence().map{CineMedia94.data(it)}
                .filter{it.optBoolean("test965")}.take(24).toList()
            main.post{
                panel966("Test history","Newest 24 local checks   /   Tap a take for details"){d->
                    if(saved.isEmpty())put(info("No checks yet. Choose a fixed rate and run one timed take."))
                    for((index,j) in saved.withIndex()){
                        val fps=CineMath94.text(j.optDouble("fractionalFps",j.optInt("fps").toDouble()),3)
                        val label=j.optString("lens")+"   ·   "+j.optString("fileWidth","—")+" × "+j.optString("fileHeight","—")+
                            "   ·   $fps fps   ·   "+j.optInt("limitSeconds")+" s\n"+
                            j.optString("verdict966",j.optString("check965","Waiting for inspection"))
                        put(key(label,"past966.$index"){d.dismiss();timing965(j)},m=3)
                    }
                }
            }
        }
    }
    private fun saveCheck966(j:org.json.JSONObject){
        pendingReport966=Field966.share(j)
        runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json")
            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"DU-Frame-check-"+System.currentTimeMillis()+".json"),967)}
            .onFailure{pendingReport966=null;note("No document picker installed")}
    }
    private fun begin(test965:Boolean=false,seconds966:Int=30){
        if(restoreRate9711!=null){cancelSweep9711("Sweep cancelled");return}
        if(seconds966>120){
            val needed=Field966.estimate(seconds966,rig.mode?.short?:1080,rig.rate,rig.fps)
            if(CineMedia94.dir(a).usableSpace<needed)return note("Allow "+CineMath94.text(needed/1e9,2)+" GB for this duration.")
        }
        if(seconds966>120&&rig.fps==0)return note("Choose a fixed frame rate before an endurance test")
        if(test965&&rig.fps==0&&rig.rates.isNotEmpty()){
            note("Choose a fixed Capture rate first, then reopen the check");speed();return
        }
        lastUse=SystemClock.elapsedRealtime()
        if(panel972!=null)return note("Apply or close the curve panel first")
        if(pending961)return note("Wait for the look to finish")
        if(!rig.ready){if(rig.issue.isNotBlank())note(rig.issue);return}
        if(rig.mode==null)return
        if(ModeFaces.session()!=null||IslandAppCallState.current84()?.active()==true){note("Finish the active session first");return}
        if(depth32.radius>0){depth32.clear();applyLook()}
        val label="Check this take" +
            (if(rig.fractional)" · manual frame period" else "")+
            "\n\n"+readiness961()
        val limit=if(test965)(if(rig.fps==0)"\nAuto fps baseline · no fixed rate advertised." else "")+"\n\n$seconds966 s timing check · one take only. Pan slowly and clap near the start and end to check sync. See Takes → Timing check." else if(rig.limitSeconds==0)"" else "\n"+rig.limitSeconds+" sec "+if(rig.segments)"per part · automatic restart with gaps" else "then stop"
        if(recordPrompt!=null)return
        val pre=if(!test965 && !rig.pair972 && rig.limitSeconds==0)Vault98.value(this,"pre") else 0
        val message=if(pre==0)"" else "\n\nArm up to $pre s of video and selected sound in RAM. Tap Record again to keep the buffer, then Stop to save. Back discards the armed buffer. WAV copies begin at Keep."+if(Vault98.value(this,"align",1)==1)" The lead-in may shorten to align sound." else ""
        recordPrompt=AlertDialog.Builder(this).setTitle(if(pre>0)"Arm pre-roll?" else "Start this take?").setMessage(label+limit+message+if(Drive9811.enabled(this))"\n\nDrive only. Unplugging may lose this take. No phone master or recovery parts." else "")
            .setNegativeButton("Cancel",null).setPositiveButton(if(pre>0)"Arm" else "Record"){_,_->
                lastUse=SystemClock.elapsedRealtime()
                if(rig.suspended){note("Camera paused · resume and confirm again");return@setPositiveButton}
                if(!isFinishing&&!isDestroyed&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)&&rig.ready)rig.record(test965=test965,seconds966=seconds966,pre98=pre)
            }.setOnDismissListener{recordPrompt=null}.show()
    }
    private fun pair(left:View,right:View){body.put(row().apply{put(left,0,-2,1f,3);put(right,0,-2,1f,3)})}
    private fun option(label:String,value:String,id:String,fn:()->Unit)=row(true).apply{
        background=plate();setPadding(unit(13),unit(9),unit(10),unit(9));tag="cine94."+id
        val slot=Slot17("cinema/"+id,label,"Cinematic")
        Cards17.tag(this,slot)
        setOnLongClickListener{
            if(!rig.rolling)LensGlass16.show(a,slot){restyle20()}
            true
        }
        put(title(label.uppercase(Locale.US),10,dim,true).apply{letterSpacing=.08f})
        put(title(value,16,ink,true).apply{maxLines=3})
        minimumHeight=unit(when(Session20.size(a)){1->48;2->72;else->58})
        isFocusable=true;contentDescription="$label, $value"
        setOnClickListener{if(!rig.rolling){Session951.action(a,id);lastUse=SystemClock.elapsedRealtime();WorkflowTouch.action(it);fn()}else note("Recording settings are locked")}
    }
    private fun info(value:String)=title(value,13,dim).apply{setPadding(unit(8),unit(8),unit(8),unit(8))}
    private fun refresh(){
        val mix=LensGlass16.mix(this)
        if(mix.live && (modern99 || mix.cinema || dock983) && ::side.isInitialized)side.post{
            if(!isDestroyed && side.isAttachedToWindow){
                GlassSurface16.paint(side,mix)
                if(modern99&&Glass992.active(a)!=null)GlassSurface16.paint(controls,mix)
            }
        }
        if(isDestroyed||isFinishing||!::body.isInitialized)return
        if(!rig.rolling)adaptMonitor9712(false)
        if(bindAgain&&!rig.rolling){bindAgain=false;layout();return}
        controls.removeAllViews()
        listOf(0,6,1,4,2,5,3).forEach{i->
            val name=tabs[i]
            controls.put(key(name,name,i==tab){
            if(panel972!=null){note("Apply or close the curve panel first");return@key}
            if(rig.rolling&&i==3){note("Finish the take first");return@key}
            if(modern99){compact99=false;clean99=false;show99()}
            tab=i;scroll.scrollTo(0,0)
            Walk95.advance(this,window.decorView,name)
            if(tab==3)park("Library") else if(rig.suspended){wake();return@key}
            refresh()
        }.apply{
            if(modern99&&i==tab){setTextColor(accent99);if(Glass992.active(a)==null)background=plate(0x9708151b.toInt(),23,accent99)}
            textSize=if(resources.configuration.screenWidthDp>=820)13f else 11f
            setPadding(0,0,0,0)
            if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP)
            maxLines=1
        },0,if(Session20.size(a)==2||Glass992.current(a).on("labels"))58 else 48,if(i==1)1.26f else 1f,1)}
        body.removeAllViews()
        if(restoreRate9711!=null){
            controls.removeAllViews()
            controls.put(key("Stop sweep","stopSweep9711",true){
                if(rig.rolling){queue9711=emptyList();rig.stop()}else cancelSweep9711("Sweep cancelled")
            })
            body.put(info("Testing ${rig.fps} fps   ·   ${queue9711.size} remaining. Keep this screen open."))
            indicators();return
        }
        detailLine995=null;sharp995=null
        thumbs.clear();carousel993.clear();scope=null;stats985=null;lab=null;readSpot=null;lastSample=0
        if(rig.suspended){
            body.put(key("Resume camera","resume",true){wake()},m=3)
            overlay.invalidate()
            if(tab==3)library() else {
                body.put(info("Tap Resume camera to return to the viewfinder. Your recording format is preserved."))
                budgetControls()
            }
            indicators();return
        }
        card=tab==2
        overlay.invalidate()
        val m=rig.mode
        health98=null
        if(modern99&&tab==0&&!rig.rolling)pair(key("Precision rings","rings993"){rings993()},key("Gestures","gestures993"){gestures993()})
        if(rig.rolling){
            if(!rig.stopping&&points102().size>=2)body.put(key("Run zoom path","play102"){play102()})
            if(!rig.stopping)body.put(key("Lock controls   ·   Hold to unlock","lock993"){lock993()})
            if(rig.pcm33?.session?.armed==true){
                body.put(key("Keep pre-roll and record","keep98",true){recordButton98()})
                body.put(key("Discard buffer","discard98"){rig.stop()})
            }
            if(rig.pcm33?.session?.health==true)health98=info("Measuring delivery…").apply{
                setTextColor(android.graphics.Color.WHITE)
                background=android.graphics.drawable.GradientDrawable().apply{
                    cornerRadius=unit(14).toFloat()
                    setColor(0x99071019.toInt())
                }
            }.also{body.put(it)}
            if(rig.pcm33?.session?.armed!=true)body.put(info(if(rig.recordDepth34>0)"Recording depth · stale masks bypassed" else if(rig.pair972)"Clean + graded AVC · tap stop to finish" else if(rig.printFilm)"Printing "+(toneLabel()?:Prism942.names[rig.lookId])+"  ·  Tap stop to finish" else if(rig.segments)"Part ${rig.part} · tap the red square to finish" else "Clean master   /   Tap the red square to finish."))
            if(!rig.printFilm)body.put(toneButton(),m=3)
            if(rig.mode?.hdr==false){
                body.put(key(if(recordScopes985)"Close live scopes" else "Live scopes","recordScopes985",recordScopes985){
                    recordScopes985=!recordScopes985;assist=null;refresh()
                })
                if(recordScopes985)scopes()
            }
            if(tab==4||rack.mark("A")!=null)pulls()
            meterPanel()
        }else when(tab){
            0->{
                if(m==null||rig.issue.isNotBlank())body.put(key("Retry camera","retry"){
                    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
                        requestPermissions(arrayOf(android.Manifest.permission.CAMERA),941) else rig.start()
                })
                pair(option("Lens",m?.label?:"Choose","lens"){lenses()},
                    option("Format",m?.let{it.name+"  "+it.profile}?:"Choose","format"){formats()})
                body.put(key("Picture detail   ·   "+rig.monitorText(),"detail995"){detail995()},m=3)
                pair(key("Film Engine 2.0","film104"){film104()},key("Recording checks","run104"){run104()})
                body.put(key("Lens & light   ·   Zoom path","lens102"){lenses102()},m=3)
                body.put(key("Private camera   ·   Vault","privacy103"){Private103Activity.open(this@Cinema94)},m=3)
                pair(option("Capture",if(rig.fps==0)"Auto fps" else "${rig.rateText} fps","fps"){speed()},
                    option("Project","${rig.project} fps","project"){choose("Timeline reference",listOf("24 fps","25 fps","30 fps")){i->
                        rig.project=listOf(24,25,30)[i];rig.rateCheck953();rig.prefs.edit().putInt("project",rig.project).apply();rig.apply();refresh()
                    }})
                pair(option("Bitrate",if(rig.rate==0)"Auto" else "${rig.rate} Mb/s","rate"){bitrate()},
                    option("Sound",if(rig.audio)"Mic on" else "Silent","audio"){
                        if(!rig.audio&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),942)
                        else{rig.audio=!rig.audio;refresh()}
                    })
                body.put(key("Recording & sound   /   101.2","desk98"){Desk98(a).show()},m=3)
                pair(key("Camera map","map"){message("Advertised camera formats",rig.survey+"Fixed frame rates are checked per selected session. Log capture requires a verified vendor profile.")},
                    key("Log profiles","profiles"){profiles()})
                pair(key("Shoot profiles","crew32"){shoot32()},key("Depth preview","depth32",depth32.radius>0){
                    if(Build.VERSION.SDK_INT<33||rig.mode?.hdr!=false||rig.printFilm)return@key note("Requires Android 13+ and clean SDR")
                    choose("Person blur   ·   idle monitor only",listOf("Off","Light","Medium","Strong")){i->
                        depth32.clear();depth32.radius=i*4
                        if(look)setLook(false)
                        applyLook();refresh()
                        if(i>0)note("Stand in frame. Preview refreshes periodically and stops during recording.")
                    }
                })
                body.put(key("Record depth   ·   "+listOf("Off","Light","Medium","Strong")[rig.recordDepth34],"recordDepth34",rig.recordDepth34>0){
                    choose("Depth in the saved SDR video",listOf("Off · clean video","Light","Medium","Strong")){level->
                        if(level==0)rig.setDepth34(0)
                        else confirm("Record with background blur?","This permanently changes the video. The viewfinder remains independent. Only fresh person masks are used. Frames without a mask stay sharp. Test motion first.","Enable depth"){
                            rig.setDepth34(level)
                        }
                    }
                },m=3)
                pair(key("DU Engine","engine971"){engine971()},key("Thermal","thermal971"){thermal971()})
                pair(key("Lens map","lenses971"){lenses971()},key("Performance lab","performance971"){lab971()})
                pair(key("Recording checks","tests9711"){tests9711()},key("Compare tests","trend9711"){trend9711()})
                if(recoveryCount9711>0)body.put(key("Review interrupted takes","recovery9711"){recoveryCount9711=0;lab971()},m=3)
                pair(key("Log import","logSetup966"){log966()},key("Frame rates","rates966"){rates966()})
                pair(key("30 s check","bench965"){begin(true)},key("Test results","results965"){
                    CineMedia94.worker.execute{
                        val latest=CineMedia94.takes(a).asSequence().map{CineMedia94.data(it)}.firstOrNull{it.optBoolean("test965")}
                        main.post{if(!isFinishing&&!isDestroyed){
                            if(latest==null)note("Run a timed check first") else timing965(latest)
                        }}
                    }
                })
                pair(key(if(guide)"Grid on" else "Grid off","grid",guide){guide=!guide;refresh()},
                    key(if(look)"Warm preview" else "Clean view","look",look){previewLook()})
                budgetControls()
                guides()
                body.put(info(if(rig.recordDepth34>0)"Record depth is active on the saved SDR file." else if(rig.printFilm)"Print is active. Choose Clean master in Film to record without a grade." else "Tap the image to focus. Clean master keeps viewing looks out of the file."))
            }
            1->exposure()
            2->{scopes();meterPanel()}
            4->motionPanel()
            5->gradePanel()
            6->filmPanel()
            3->library()
        }
        indicators()
    }
    private var overload995=0L
    private var detailLine995:TextView?=null
    private var sharp995:Double?=null
    private var reference995:Pair<Bitmap,String>?=null
    private fun preview995(){
        val opt=rig.optics
        choose("Monitor only · recording format stays fixed",listOf(
            "Eco · 640 × 360","Balanced · 1280 × 720","Full HD · 1920 × 1080",
            "QHD · 2560 × 1440 (default where supported)"
        ).mapIndexed{i,label->label+if(opt.preferred==Detail995.widths[i])"  ✓" else ""}){i->
            if(rig.rolling)return@choose
            val preference=Detail995.widths[i]
            rig.prefs.edit().putInt("previewWidth",preference).apply()
            opt.previewLimit=Int.MAX_VALUE
            val w=opt.width(level())
            if(w<preference)note("Preference saved. Preview limited by power or heat.")
            if(w!=rig.previewWidth&&!rig.suspended){rig.previewWidth=w;rig.bind()}else refresh()
        }
    }
    private fun tune995(edge:Boolean){
        val o=rig.optics
        val supported=if(edge)o.edges else o.noise
        val choices=listOf(-1)+listOf(0,1,2).filter{it in supported}
        val names=listOf("Camera default","Off","Fast","High quality · may reduce frame rate")
        val current=if(edge)o.edge else o.nr
        choose(if(edge)"Hardware edge enhancement" else "Hardware noise reduction",
            choices.map{names[it+1]+if((current?:-1)==it)"  ✓" else ""}){i->o.tune(edge,choices[i].takeIf{it>=0})}
    }
    private var jpeg100:Sensor100?=null
    private var loupe100=2
    private var insetX100=.76f
    private var insetY100=.25f
    private val inset100=RectF()
    private var peak100=.37f
    private var inspect100=false
    private var follow100=false
    private val tracker100=Detail100.Tracker()
    private var diagnosis100=Detail100.Check()
    private var lens100=""
    private var launch100=false
    private var light102:Lens102.Light?=null
    private var sampleTime102=0L
    private var guide102=false
    private var anchor102:CineMath94.Meter?=null
    private fun ratio102(v:Float)=CineMath94.text(v.toDouble(),2)+"×"
    private fun pathKey102()="path102."+rig.mode?.lens+"."+(rack.requestedPhysical?:"auto")
    private fun points102()=rig.prefs.getString(pathKey102(),"").orEmpty().split(",")
        .mapNotNull{it.toFloatOrNull()?.takeIf{z->z.isFinite()&&z>0}}.take(4)
    private fun play102(){
        val z=rig.zoom99()
        val path=points102()
        if(path.size<2||path.any{it !in z.first..z.second})return note("Save two or more points in this lens range")
        val points=if(abs(path.first()-z.third)>.01f)listOf(z.third)+path else path
        val lens=pathKey102()
        sweep993?.cancel()
        val ease=opt99("ease993",1)
        val take=rig.rolling
        sweep993=android.animation.ValueAnimator.ofFloat(0f,1f).apply{
            duration=opt99("seconds993",3).coerceIn(1,30)*1000L*points.lastIndex
            interpolator=android.view.animation.LinearInterpolator()
            addUpdateListener{v->
                if(rig.stopping||rig.suspended||cover993!=null||pathKey102()!=lens||take!=rig.rolling)v.cancel()
                else rig.zoom(Lens102.path(points,v.animatedFraction,ease))
            }
            start()
        }
    }
    private fun lenses102(){
        val m=rig.mode?:return note("Wait for a camera")
        val z=rig.zoom99()
        val manager=getSystemService(android.hardware.camera2.CameraManager::class.java)
        fun lens(id:String)=runCatching{
            val c=manager.getCameraCharacteristics(id)
            val width=c[CC102.SENSOR_INFO_PHYSICAL_SIZE]?.width?:return@runCatching null
            val f=c[CC102.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.firstOrNull()?:return@runCatching null
            val calibrated=c[CC102.LENS_INFO_FOCUS_DISTANCE_CALIBRATION]==CC102.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_CALIBRATED
            Lens102.Lens(id,f/width,if(calibrated)c[CC102.LENS_INFO_MINIMUM_FOCUS_DISTANCE]?:0f else 0f,
                c[CC102.LENS_INFO_AVAILABLE_APERTURES]?.minOrNull()?:0f,width)
        }.getOrNull()
        val base=lens(m.lens)
        val all=rack.physical.mapNotNull{lens(it)}.mapNotNull{l->base?.let{l.copy(ratio=l.ratio/it.ratio)}}.sortedBy{it.ratio}
        val target=Lens102.pick(all,z.third,rig.live.iso,if(rack.calibrated)rig.live.distance?:0f else 0f)
        val active=all.find{it.id==rig.live.physical}
        val live=rig.live
        val quality=when{
            active!=null&&abs(z.third/active.ratio-1)<.05f->"Near optical base"
            active!=null&&z.third>active.ratio->"Beyond lens base · crop / digital"
            abs(z.third-1f)<.01f->"Base view"
            else->"Zoom · sensor path unconfirmed"
        }
        val path=points102()
        val crop=if(rig.crop102>0)"   /   Crop width "+rig.crop102+" px" else ""
        panel966("Lens & light",m.label+"    /    "+m.name+"    /    "+ratio102(z.third)+"    /    ISO "+live.iso){d->
            fun leave(fn:()->Unit){d.dismiss();fn()}
            fun change(id:String?){
                sweep993?.cancel()
                rack.requestedPhysical=id;rack.calibrate(0);rig.bind()
            }
            box966("01    /    FIELD OF VIEW",quality+"\nActive ID "+(live.physical?:"—")+"   /   Requested "+(rack.requestedPhysical?:"Auto")+crop)
            duo966(key("Light studio","light102",guide102){leave{lighting102()}},key("Lens map","map102"){leave{lenses971()}})
            val stops=(listOf(1f)+all.map{it.ratio}).distinctBy{(100*it).roundToInt()}.filter{it in z.first..z.second}.sorted()
            duo966(key("Optical stops","optical102"){leave{
                if(stops.isEmpty())note("No base stops available") else choose("Estimated base views · auto lens",stops.map{ratio102(it)}){i->
                    if(rack.requestedPhysical!=null)note("Use Automatic first") else {sweep993?.cancel();rig.zoom(stops[i])}
                }
            }},key("Automatic","auto102",rack.requestedPhysical==null){leave{change(null)}})
            put(info(if(target==null)"No physical lens choice exposed. Use the lens map to check formats."
                else "Suggested ID "+target.id+" near "+ratio102(target.ratio)+" base · considers zoom, ISO and focus distance. Switching restarts preview at base. Verify framing."))
            if(target!=null)put(key("Request lens "+target.id,"smart102"){leave{change(target.id)}},m=3)
            val near=all.maxByOrNull{it.near}?.takeIf{it.near>=2f}
            val close=when{
                !rack.calibrated||rack.closest<=0->"Near distance unverified"
                rack.closest<2->"No close focus reported"
                else->"≈ "+(100/rack.closest).roundToInt()+" cm closest"
            }
            box966("02    /    FOCUS & SUPPORT",close+"  ·  "+rack.stabilization+"\nOIS "+(live.optical?:"—")+"   /   Video stabilisation "+(live.stabilizer?:"—"))
            duo966(key("Macro assist","near102"){leave{
                if(near!=null&&(!rack.calibrated||near.near>rack.closest)&&near.id!=rack.requestedPhysical)
                    confirm("Request closer lens?","ID "+near.id+" reports about "+(100/near.near).roundToInt()+" cm. Check focus after switching.","Switch"){change(near.id)}
                else if(rack.calibrated&&rack.closest>=2f){rack.focus(rack.closest);note("Near focus · move slowly toward sharpness. Use AF to reset.")}
                else {rig.autoFocus();note("Tap the subject, then back away until sharp")}
            }},key("Steady tele","steady102"){leave{
                rack.stabilization=when{rack.ois->"Handheld";rack.eis->"Walk";else->return@leave note("No selectable stabiliser")}
                rig.bind()
            }})
            box966("03    /    ZOOM PATH",path.joinToString("   →   "){ratio102(it)}.ifEmpty{"Set zoom with a pinch, then add a point."}+"\n"+opt99("seconds993",3)+" s per move   /   Up to four points")
            duo966(key("Add "+ratio102(z.third),"add102"){leave{
                if(path.size==4||path.lastOrNull()==z.third)note("Choose another zoom or clear the path")
                else {rig.prefs.edit().putString(pathKey102(),(path+z.third).joinToString(",")).apply();lenses102()}
            }},key("Clear path","clear102"){leave{rig.prefs.edit().remove(pathKey102()).apply();lenses102()}})
            duo966(key("Timing","time102"){leave{timing993()}},key("Run path","run102"){leave{play102()}})
            put(info("Start a take and tap Run zoom path. Pinch to interrupt. Physical lens changes stay under camera control during recording."))
        }
    }
    private fun bias102(ev:Float){
        val s=rig.ev993()?:return note("Use unlocked automatic exposure on a compatible lens")
        val step=s.exposureCompensationStep.toFloat()
        if(step<=0f)return note("No compensation step")
        val index=s.exposureCompensationRange.clamp((ev/step).roundToInt())
        rig.bias993(index){ok->note(if(ok)"Applied "+rig.ev99() else "EV request declined")}
    }
    private fun align102(){
        val reference=anchor102?:return note("Save a neutral card on the first lens")
        val input=sample()?:return note("Use a live SDR view")
        val previous=rig.live.gains?:return note("Wait for camera gains")
        if(!rig.wbControl)return note("This lens has no manual colour gains")
        val gain=runCatching{
            input.gains(previous)
            CineMath94.normalise(previous[0]*reference.r/input.r,(previous[1]+previous[2])*.5*reference.g/input.g,previous[3]*reference.b/input.b)
        }.getOrNull()?:return note("Use the same evenly lit neutral card")
        val ev=log2(reference.grey/input.grey).toFloat().coerceIn(-1f,1f)
        rig.manualGains=gain;rig.wbLock=false;rig.wbName="Lens match";rig.apply();refresh()
        rig.ev993()?.let{bias102(it.exposureCompensationIndex*it.exposureCompensationStep.toFloat()+ev)}
    }
    private fun lighting102(){
        val m=rig.mode?:return
        val hz=rig.flicker102
        val scene=light102.takeIf{!m.hdr&&guide102&&SystemClock.elapsedRealtime()-sampleTime102<8000L}
        val hdr=rig.modes.filter{it.lens==m.lens&&it.hdr}
        val n=when(hz){50->listOf(25,24,30);else->listOf(24,30,25)}.firstOrNull{it in rig.rates}?:0
        val live=rig.live
        val status=when(hz){
            50->"50 Hz detected · try 1/50 or 1/100 s"
            60->"60 Hz detected · try 1/60 or 1/120 s"
            else->"No mains frequency reported"
        }
        panel966("Light studio",m.profile+"    /    ISO "+live.iso+"    /    "+rig.rateText+" fps    /    WB "+rig.wbName){d->
            fun leave(fn:()->Unit){d.dismiss();fn()}
            box966("01    /    LIVE COACH",scene?.let{it.advice+"\nMedian "+it.median+"   /   Spot "+it.subject+"   /   Near white "+it.whites+"%   /   Deep "+it.blacks+"%"}
                ?:if(m.hdr)"Check HLG in Takes. SDR readings are suspended." else "Enable Light coach and tap your subject in the preview.")
            duo966(key(if(guide102)"Hide coach" else "Light coach","coach102",guide102){
                if(m.hdr&&!guide102)return@key note("Live light readings require SDR")
                leave{guide102=!guide102;light102=null;lastSample=0;this@Cinema94.overlay.invalidate()}
            },key("Zero EV","zero102"){leave{bias102(0f)}})
            duo966(key("Protect highlights","high102"){leave{bias102(scene?.ev(false)?.coerceAtMost(0f)?:return@leave note("Sample the SDR scene first"))}},
                key("Subject EV","subject102"){leave{bias102(scene?.ev(true)?:return@leave note("Tap a subject with Light coach on"))}})
            put(info("Tap a face to meter. Subject EV opens dark or backlit areas unless a channel is near clipping. EV buttons set an absolute offset. Check detail after each change."))
            box966("02    /    NIGHT VIDEO",status+"\n"+(if(n==0)"Auto rate" else "$n fps")+"   /   Adaptive noise control")
            duo966(key("Night video","night102"){leave{
                confirm("Use Night video?","Request "+(if(n==0)"auto" else "$n")+" fps, auto ISO and shutter, adaptive noise control and detected mains frequency. Restart preview. Restore with Camera / custom and Exposure reset.","Apply"){
                    rig.iso=0;rig.aeLock=false;rig.fps=n;rig.fractional=false;rig.lightingTrim=0;rig.mains=hz
                    rig.optics.chooseProfile(3);rig.bind()
                }
            }},key("Anti-banding","mains102"){leave{
                if(hz==0||rig.iso!=0)note("Use Exposure → Light frequency with auto ISO")
                else {rig.mains=hz;rig.apply();refresh()}
            }})
            val card=anchor102
            box966("03    /    COLOUR MATCH",if(card==null)"Fill the centre with the same neutral card on each lens." else "Reference Y′ "+CineMath94.text(card.grey)+"%   /   Match second lens in the same light.")
            duo966(key("Save neutral","save102"){leave{
                val neutral=sample()?:return@leave note("Need live SDR")
                if(neutral.grey !in 14.0..84.0||neutral.noise>=15||minOf(neutral.r,neutral.g,neutral.b)<16)note("Use a flat, evenly lit grey card")
                else {anchor102=neutral;note("Reference held for this session")}
            }},key("Match lens","match102"){leave{align102()}})
            duo966(key("Grey balance","grey102"){leave{grey()}},key("Auto WB","wb102"){leave{
                rig.manualGains=null;rig.wbName="Auto";rig.wbLock=false;rig.apply();refresh()
            }})
            val screen=if(finder.display?.hdrCapabilities?.supportedHdrTypes?.contains(Display.HdrCapabilities.HDR_TYPE_HLG)==true)"HLG display advertised" else "HLG display unconfirmed"
            box966("04    /    DYNAMIC RANGE",screen+"\n"+if(hdr.isEmpty())"No HLG10 format reported" else hdr.joinToString("   ·   "){it.name+" "+it.codec})
            duo966(key("Record HLG10","hlg102"){leave{
                if(hdr.isEmpty())return@leave note("No HLG10 capture on this lens")
                choose("HLG10 · resets exposure and live looks",hdr.map{it.name+" "+it.codec}){select(hdr[it])}
            }},key("All formats","formats102"){leave{formats()}})
            put(info("Keep the HLG original. Check the saved signal against its SDR simulation in Takes, then select the matching output in Colour Studio."))
        }
    }
    private fun picture100(){
        if(rig.rolling||rig.suspended)return note("Use a live preview before recording")
        val m=rig.mode?:return note("Wait for the camera")
        val o=rig.optics
        val size=Sensor100.largest(a,m.lens)
        val profiles=listOf("Camera / custom","Texture","Portrait","Night")
        val rate=if(rig.rate==0)"Auto bitrate" else "${rig.rate} Mb/s"
        panel966("Detail studio",m.label+"    /    "+m.name+"    /    "+m.codec+"    /    "+rate){d->
            fun leave(fn:()->Unit){d.dismiss();fn()}
            fun edit(fn:()->Unit)=leave{fn();picture100()}
            box966("01    /    LENS PROCESSING",profiles[o.profile]+"   ·   ISO "+rig.live.iso+"\n"+o.observed)
            duo966(key("Texture","texture100",o.profile==1){edit{o.chooseProfile(1)}},
                key("Portrait","portrait100",o.profile==2){edit{o.chooseProfile(2)}})
            duo966(key("Night","night100",o.profile==3){edit{o.chooseProfile(3)}},
                key("Camera / custom","reset100",o.profile==0){edit{o.chooseProfile(0)}})
            put(info("Texture keeps fine edges. Portrait avoids extra sharpening. Night favours noise control. Only available sensor controls are requested."))
            box966("02    /    FOCUS ASSIST",o.af+"   ·   "+when{
                o.eyeFound->"Eye region"
                o.tracking->"Face priority"
                !o.regions->"AF regions unavailable"
                else->"Tap a subject in the preview"
            })
            duo966(key(if(inspect100)"Checks on" else "Check softness","check100",inspect100){
                if(!inspect100&&m.hdr)return@key note("Choose SDR for preview analysis")
                leave{inspect100=!inspect100;diagnosis100=Detail100.Check();this@Cinema94.overlay.invalidate()}
            },key(if(follow100)"Stop tracking" else "Track object","track100",follow100){
                if(!follow100&&(!o.regions||m.hdr))note("Object tracking needs SDR and continuous AF regions")
                else leave{
                    follow100=!follow100;o.tracking=false;o.eye=0;tracker100.reset();rig.autoFocus()
                    if(follow100)note("Tap a textured object. Tap again if the track is lost.")
                }
            })
            duo966(key("Face / eye","eye100",o.tracking){
                val names=mutableListOf("Continuous AF")
                if(o.faces)names.add("Face")
                if(o.fullFaces)names.addAll(listOf("Subject’s left eye","Subject’s right eye"))
                leave{choose(if(o.fullFaces)"Prefer eye · face fallback" else "No eye coordinates on this lens",names){n->
                    follow100=false;tracker100.reset();o.tracking=n>0;o.eye=max(0,n-1);rig.autoFocus()
                }}
            },key(if(magnify)"Loupe  ${loupe100}×" else "Magnifier","loupe100",magnify){
                if(!magnify&&m.hdr)return@key note("Choose SDR for magnification")
                leave{choose("SDR preview · drag window to move",listOf("Off","2×","5×","10×")){n->
                    magnify=n>0;loupe100=listOf(2,2,5,10)[n];zoomPatch=null;inset100.setEmpty();refresh()
                }}
            })
            duo966(key("Peak colour","peak100",peak!=0){
                leave{choose("Focus peaking",listOf("Off","Mint","Gold","Red","White","Violet")){n->
                    peak=listOf(0,mint,gold,coral,Color.WHITE,0xffb28aff.toInt())[n];assist=null;refresh()
                }}
            },key("Peak threshold","threshold100"){
                leave{choose("Edge threshold · lower shows more",listOf("Fine · 18%","Standard · 37%","Strong · 58%")){n->
                    peak100=listOf(.18f,.37f,.58f)[n];if(peak==0)peak=mint;refresh()
                }}
            })
            put(key("Program focus path","path100"){leave{path100()}},m=3)
            box966("03    /    MAXIMUM JPEG",if(size==null)"No JPEG size reported" else
                Sensor100.label(size)+"\n"+if(size.maxMode)"Maximum pixel mode" else "Largest reported regular JPEG")
            if(size!=null&&Build.VERSION.SDK_INT>=29)put(key("Capture full JPEG","jpeg100"){
                leave{confirm("Save to Gallery?",Sensor100.label(size)+"\nThe group camera reopens for a single clean JPEG in DCIM/DU Camera. Framing and focus can change. Hold the phone still. No film effects or zoom.","Take photo"){
                    if(rig.ready&&rig.mode==m&&jpeg100==null){
                        val wait=AlertDialog.Builder(a).setMessage("Capturing full JPEG…").setCancelable(false).show()
                        park("Full JPEG")
                        jpeg100=Sensor100(a,m.lens,size){result->
                            jpeg100=null
                            if(!isDestroyed&&!isFinishing){
                                wait.dismiss()
                                if(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)){wake();message("Full JPEG",result)}
                                else restoreStill100=true
                            }
                        }.also{it.start()}
                    }else note("Wait for a ready camera")
                }}
            },m=3)
            box966("04    /    RECORDING",rig.monitorText()+"   ·   preview\nUse Takes to verify encoded size, rate and frame timing.")
            duo966(key("Bitrate","rate100"){leave{bitrate()}},key("4K / 8K map","map100"){leave{lenses971()}})
        }
    }
    private var restoreStill100=false
    private fun path100(){
        panel966("Focus path","Save the current distance at each mark. Set distances in Focus."){d->
            if(rack.closest<=0){put(info("This lens does not report a manual focus range."));return@panel966}
            fun save(mark:String)=key(mark+"   ·   "+rack.label(rack.mark(mark)),"mark100.$mark"){
                d.dismiss();rack.remember(mark);path100()
            }
            duo966(save("A"),save("B"));duo966(save("C"),save("D"))
            duo966(key("${rack.time} s total","duration100"){
                d.dismiss();val times=listOf(1,2,3,4,6,8,12,20)
                choose("Total pull duration",times.map{"$it seconds"}){rack.time=times[it];path100()}
            },key(if(rack.smooth)"Ease each leg" else "Linear","ease100"){d.dismiss();rack.smooth=!rack.smooth;path100()})
            for(n in 2..4)put(key(('A'..'D').take(n).joinToString("    →    "),"run100.$n"){
                d.dismiss();rack.sequence(n)
            },m=3)
        }
    }
    private fun detail995(){
        val o=rig.optics
        panel966("Picture detail","Preview and capture are separate"){d->
            put(key("Detail studio    /    Lens, focus & JPEG","detail100"){d.dismiss();picture100()},m=3)
            box966("LIVE PREVIEW",rig.monitorText()+"\nRequested "+rig.previewWidth+" px wide · "+power971.names[power971.profile]+
                "\nRecording selection · "+(rig.mode?.key?:"Waiting for lens"))
            duo966(key("Preview size","size995"){d.dismiss();preview995()},key("Fit full frame","fit995"){
                d.dismiss();fill983=false;rig.prefs.edit().putBoolean("fill983",false).apply();resizePreview();refresh()
            })
            box966("FOCUS",o.af+"  ·  "+(if(o.continuous)"Continuous video available" else "Camera default")+
                "\nTap focus returns to auto after 3 seconds. Hold keeps the next tap focused until Return to AF.")
            duo966(key(if(o.hold)"Tap · Hold" else "Tap · 3 s","hold995",o.hold){
                d.dismiss();o.hold=!o.hold;rig.autoFocus();refresh()
            },key("Return to AF","auto995"){d.dismiss();rig.autoFocus();refresh()})
            if(o.faces)put(key("Follow face · "+if(o.tracking)"On" else "Off","face995",o.tracking){
                d.dismiss();follow100=false;tracker100.reset();o.eye=0;o.tracking=!o.tracking;rig.autoFocus();refresh()
            },m=3)
            box966("CAMERA PROCESSING",o.observed+"\nUse Fast noise reduction for low light. Excessive processing can soften texture. These controls can affect saved video.")
            if(o.edges.any{it in 0..2})put(key("Sharpening","sharp995"){d.dismiss();tune995(true)},m=3)
            if(o.noise.any{it in 0..2})put(key("Noise reduction","noise995"){d.dismiss();tune995(false)},m=3)
            if(1 in o.noise)put(key("Low light · Fast noise reduction","night995",o.nr==1){
                d.dismiss();o.tune(false,1);note("Fast noise reduction requested. Compare fabric or text before recording.")
            },m=3)
            put(info("For a comparison, open Focus and save a detail sample. Change one setting without moving the phone, then tap Compare detail."))
        }
    }
    private fun crop995(b:Bitmap):Bitmap {
        val n=minOf(384,b.width,b.height)
        val crop=Bitmap.createBitmap(b,(b.width-n)/2,(b.height-n)/2,n,n)
        return if(crop===b)checkNotNull(b.copy(Bitmap.Config.ARGB_8888,false)) else crop
    }
    private fun measure995(b:Bitmap):Double {
        val px=IntArray(b.width*b.height)
        b.getPixels(px,0,b.width,0,0,b.width,b.height)
        return Detail995.contrast(px,b.width)
    }
    private fun compare995(save:Boolean){
        if(rig.rolling||rig.suspended||rig.mode?.hdr!=false)return note("Use an idle SDR preview")
        val b=finder.bitmap?:return note("Wait for the live image")
        val image=try{crop995(b)}finally{b.recycle()}
        val label=rig.monitorText()+" · Edge "+CineMath94.text(measure995(image),2)
        val ref=reference995
        if(save||ref==null){reference995=image to label;note("Centre crop saved in memory. Change a setting and compare.");return}
        panel966("Compare centre crops","Same framing and lighting give the best comparison. Higher edge contrast can also mean noise."){d->
            for((img,text) in listOf(ref,image to label)){
                put(info(text))
                put(ImageView(a).apply{setImageBitmap(img);scaleType=ImageView.ScaleType.FIT_CENTER},-1,164)
            }
            put(key("Clear reference","clear995"){reference995=null;d.dismiss()})
        }
    }
    private fun verify995(f:File){
        note("Reading three frames from the saved video")
        CineMedia94.worker.execute{
            val result=runCatching{
                val j=CineMedia94.data(f)
                val reader=android.media.MediaMetadataRetriever()
                try{
                    reader.setDataSource(f.path)
                    fun meta(k:Int)=reader.extractMetadata(k)?.toIntOrNull()?:0
                    val w=meta(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    val h=meta(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    val duration=meta(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    require(w>0&&h>0&&duration>0)
                    val scores=listOf(10,50,90).mapNotNull{percent->
                        if(isDestroyed||isFinishing||rig.rolling)return@mapNotNull null
                        val time=duration.toLong()*10*percent
                        val frame=if(Build.VERSION.SDK_INT>=27){
                            reader.getScaledFrameAtTime(time,android.media.MediaMetadataRetriever.OPTION_CLOSEST,
                                min(w,3840),min(h,3840))
                        }else reader.getFrameAtTime(time,android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                        if(frame==null)return@mapNotNull null
                        try{
                            val crop=crop995(frame)
                            try{CineMath94.text(measure995(crop),2)}finally{crop.recycle()}
                        }finally{frame.recycle()}
                    }
                    val check=when{
                        j.optInt("requestedWidth971")<=0->"No requested size stored"
                        Engine971.matches(j.optInt("requestedWidth971"),j.optInt("requestedHeight971"),w,h)->"Matches requested size"
                        else->"Check size against the recording format"
                    }
                    val fps=j.optDouble("fileFps").takeIf{it.isFinite()&&it>0}?.let{CineMath94.text(it,2)+" fps"}?:"fps unavailable"
                    val mbps=j.optDouble("fileMbps").takeIf{it.isFinite()&&it>0}?.let{CineMath94.text(it,1)+" Mb/s"}?:"bitrate unavailable"
                    "File   $w × $h · $check\n$fps   /   $mbps\nPreview at start   "+j.optString("previewActual995","Unknown")+
                        "\n"+j.optString("detail995","")+"   "+j.optString("af995","")+
                        "\n\nCentre edge contrast · "+scores.joinToString(" / ").ifEmpty{"No frames decoded"}+
                        "\nSamples near the start, middle and end. A low value may mean a plain surface or blur. Compare the same scene. Noise can raise the reading."
                }finally{reader.release()}
            }.getOrElse{"Could not decode this take. Check File report."}
            main.post{if(!isDestroyed&&!isFinishing&&!rig.rolling)message("Saved picture detail",result)}
        }
    }
    private fun budgetControls(){
        pair(option("Preview",rig.monitorText(),"eco"){preview995()},option("Idle pause",if(idleSeconds>0)"$idleSeconds sec" else "Off","idle"){
            val values=listOf(30,60,90,180,0)
            choose("Pause when idle · never during a take",values.map{if(it==0)"Off" else "$it seconds"}){
                idleSeconds=values[it];rig.prefs.edit().putInt("idle",idleSeconds).apply();refresh()
            }
        })
        pair(key("Cool now","cool"){park("Paused");refresh()},
            option("Take limit",if(rig.limitSeconds==0)"Off" else "${rig.limitSeconds}s","limit"){
                val v=listOf(0,10,60,180,300,600,1200,1800)
                choose("Take length",v.map{when(it){0->"Off";10->"10 seconds";else->"${it/60} minutes"}}){n->
                    rig.limitSeconds=v[n];rig.segments=false;refresh()
                    if(n>0)confirm("Restart after saving each part?","A short audio and video gap is possible between files. Auto restart ends after 60 parts, a manual stop, low space or leaving the screen. Cancel keeps a single timed take.","Enable segments"){rig.segments=true;refresh()}
                }
            })
    }
    private fun lenses(){
        val options=rig.modes.distinctBy{it.lens}
        choose("Exposed cameras",options.map{rig.lens993(it)}){
            val l=options[it]
            if(BestPicture994.detail(this)&&!rig.prefs.getBoolean("manualFormat996",false)){
                val best=rig.bestForLens(l.lens)
                if(best!=null){select(best,true);return@choose}
            }
            val fit=rig.modes.firstOrNull{it.lens==l.lens&&it.name==rig.mode?.name&&it.mime==rig.mode?.mime&&it.hdr==rig.mode?.hdr}
            if(fit!=null)select(fit,true) else confirm("Use ${l.profile} on ${l.label}?","This lens starts with ${l.name} ${l.codec}, auto fps and exposure.","Use format"){select(l,true)}
        }
    }
    private fun formats(){
        val choices=rig.modes.filter{it.lens==rig.mode?.lens}
        choose("Capture format · resets exposure",choices.map{it.name+"    "+it.profile+"   /   "+it.codec}){
            rig.prefs.edit().putBoolean("manualFormat996",true).apply()
            select(choices[it])
        }
    }
    private fun select(m:CineRig94.Mode,lens:Boolean=false){
        area993?.removeAllViews();sweep993?.cancel()
        depth32.clear()
        if(look)setLook(false)
        clearGrade();clearSample();ndRef=0L to 0;table.clear();sensitivity.clear();chartPoints.clear();rig.select(m,lens)
    }
    private fun speed(){
        val formats=mutableListOf(0 to false)
        val c=rig.settings
        for(n in rig.rates){
            if(n in listOf(24,30,60)&&c?.manual==true&&Film961.period(n,true)<=requireNotNull(c.maxFrame)&&
                requireNotNull(c.shutter).contains(Film961.exposure(n,true,180)))formats.add(n to true)
            formats.add(n to false)
        }
        choose("Session frame rates",formats.map{(n,f)->
            when{n==0->"Auto · camera decides"
                f->CineMath94.text(Film961.rate(n,true),3)+" fps · manual sensor"
                else->"$n fps   /   "+CineMath94.text(n.toDouble()/rig.project,2)+"× at ${rig.project} fps"}
        }){index->
            val (n,f)=formats[index]
            fun request(){
                val source=rig.live
                if(f && (source.iso<=0||source.ns<=0L))return note("Wait for a sensor reading first")
                rig.reset(false);rig.rate=0;rig.fps=n;rig.fractional=f
                if(f)rig.iso=requireNotNull(c?.iso).clamp((source.iso*source.ns.toDouble()/Film961.exposure(n,true,180)).roundToInt())
                rig.bind(Progress953.capture(a,Progress953.Event.Rate))
            }
            if(f)confirm("Request fractional capture?","Uses the $n fps camera mode with a longer manual frame period, 180° shutter and fixed ISO. Some cameras round the rate. Check the file report after recording. Auto ISO restores whole fps.","Request"){request()}
            else request()
        }
    }
    private fun bitrate(){
        val m=rig.mode?:return
        val size=androidx.camera.video.QualitySelector.getResolution(m.info,m.quality)?:return note("Resolution unavailable")
        val limits=VideoEngine.ceiling(size,rig.fps.takeIf{it>0}?:30,m.mime,m.hdr)
        fun suggested(action:Boolean)=limits?.let{Detail100.rate(m.short,rig.fps.takeIf{it>0}?:30,m.codec=="HEVC",action,it.lower,it.upper)}
        val fine=suggested(false);val sport=suggested(true)
        val values=(listOfNotNull(0,fine,sport)+listOf(15,30,60,100,150,200,250,320).filter{limits?.contains(it*1000000)==true}).distinct()
        choose("Encoder requests",values.map{if(it==0)"Automatic" else (when(it){fine->"Detail  ·  ";sport->"Action  ·  ";else->""})+"$it Mb/s  ·  "+CineMath94.text(it*.45)+" GB per hour"}){
            rig.rate=values[it];rig.bind()
        }
    }
    private fun shoot32(){
        if(!rig.ready || rig.printFilm || pending961)return note("Wait for a ready clean master")
        val mode=rig.mode?:return
        val prefs=rig.prefs
        val fade=prefs.getBoolean("fade32",true)
        choose("Camera profiles   ·   ${mode.key}",Crew32.genres.mapIndexed{i,name->
            name+if(prefs.contains("capture32.$i"))"    ·   saved" else ""
        }+"Look transition   ·   "+(if(fade)"On" else "Off")){index->
            if(index==6){prefs.edit().putBoolean("fade32",!fade).apply();return@choose}
            val key="capture32.$index"
            val saved=prefs.getString(key,null)
            val name=Crew32.genres[index]
            choose(name,listOf("Save current configuration","Recall","Clear slot","Shooting advice")){action->
                if(!rig.ready||rig.mode!=mode||rig.printFilm)return@choose
                when(action){
                    0->confirm(name,"Save lens format, rates, exposure, sound, framing, monitor look, white balance, stabilisation and focus marks? This replaces this slot.","Save"){
                        val row=org.json.JSONObject().put("mode",mode.key).put("project",rig.project).put("fps",rig.fps)
                            .put("fractional",rig.fractional).put("rate",rig.rate).put("audio",rig.audio)
                            .put("angle",rig.angle).put("iso",rig.iso).put("mains",rig.mains).put("trim",rig.lightingTrim)
                            .put("guide",rig.guideRatio.toDouble()).put("squeeze",rig.squeeze.toDouble())
                            .put("look",rig.lookId).put("mix",rig.mix).put("shoulder",rig.shoulder)
                            .put("physical",rig.rack.requestedPhysical?:rig.live.physical?:"group")
                            .put("focusA",rig.rack.mark("A")?.toDouble()?:-1.0).put("focusB",rig.rack.mark("B")?.toDouble()?:-1.0)
                            .put("focus",rig.rack.request?.toDouble()?:-1.0).put("stab",rig.rack.stabilization)
                            .put("kelvin",rig.kelvin).put("tint",rig.tint).put("wbName",rig.wbName).put("wbLock",rig.wbLock)
                            .put("gains",rig.manualGains?.joinToString(",")?:"").put("segments",rig.segments)
                            .put("pull",rig.rack.time).put("ease",rig.rack.smooth).put("limit",rig.limitSeconds)
                            .put("tone",rig.tone972?.let{Tone972.encode(it)}?:"")
                        prefs.edit().putString(key,row.toString()).apply();note("Saved $name")
                    }
                    1->{
                        if(saved==null)return@choose note("Save a configuration first")
                        val row=org.json.JSONObject(saved)
                        if(row.getString("mode")!=mode.key)return@choose note("Select "+row.getString("mode")+" before recall")
                        if(row.getInt("fps")!=0&&row.getInt("fps") !in rig.rates)return@choose note("Frame rate unavailable")
                        if(row.getBoolean("audio")&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                            return@choose note("Enable microphone permission first")
                        if(row.has("physical")&&row.optString("physical")!=(rig.rack.requestedPhysical?:rig.live.physical?:"group"))
                            return@choose note("Select the original physical lens for these marks")
                        if(row.has("physical")){
                            val gains=row.optString("gains").takeIf{it.isNotEmpty()}?.split(",")?.map{it.toFloat()}?.toFloatArray()
                            if(gains!=null&&!rig.wbControl)return@choose note("Manual white balance unavailable")
                            rig.manualGains=gains;rig.kelvin=row.getInt("kelvin");rig.tint=row.getInt("tint")
                            rig.wbName=row.getString("wbName");rig.wbLock=row.getBoolean("wbLock")
                            rig.rack.cancel()
                            rig.rack.restore32(row.getDouble("focusA"),row.getDouble("focusB"))
                            rig.rack.request=row.getDouble("focus").toFloat().takeIf{it in 0f..rig.rack.closest}
                            rig.rack.stabilization=row.getString("stab")
                            rig.segments=row.getBoolean("segments")
                        }
                        rig.project=row.getInt("project");rig.fps=row.getInt("fps");rig.fractional=row.getBoolean("fractional")
                        rig.rate=row.getInt("rate");rig.audio=row.getBoolean("audio");rig.angle=row.getInt("angle")
                        rig.iso=row.getInt("iso");rig.aeLock=false;rig.mains=row.getInt("mains");rig.lightingTrim=row.getInt("trim")
                        rig.rack.time=row.getInt("pull");rig.rack.smooth=row.getBoolean("ease");rig.limitSeconds=row.getInt("limit")
                        rig.guideRatio=row.getDouble("guide").toFloat();rig.squeeze=row.getDouble("squeeze").toFloat()
                        resizePreview();if(look)setLook(false);clearGrade();rig.bind()
                        val tone=row.optString("tone")
                        if(tone.isNotBlank()){
                            val ticket=++mixTicket;pending961=true
                            CineMedia94.worker.execute{
                                val built=runCatching{val m=Tone972.decode(tone);m to MonitorCube942(0,100,0,Tone972.Engine(m))}.getOrNull()
                                main.post{if(!isDestroyed&&ticket==mixTicket){
                                    pending961=false
                                    if(built!=null&&!rig.rolling){
                                        rig.tone972=built.first;rig.toneTable972=built.second;cube=built.second;applyLook()
                                    }else note("Check the stored grade")
                                    refresh()
                                }}
                            }
                        }else if(!mode.hdr){
                            rig.mix=row.getInt("mix");rig.shoulder=row.getInt("shoulder")
                            if(row.getInt("look")!=0||rig.shoulder!=0)grade(row.getInt("look"))
                        }
                        refresh()
                    }
                    2->confirm(name,"Clear the saved configuration?","Clear"){prefs.edit().remove(key).apply()}
                    else->message(name,Crew32.advice[index])
                }
            }
        }
    }
    private fun profiles(){
        val code=CineMath94.text(CineMath94.encodeStudy(.18)*100)
        confirm("Camera Log","Native Log is unverified on this camera. Record in Samsung Pro Video with Log enabled if offered, then import the original. Supply the matching technical LUT in the editor.\n\nHLG10 uses its own HDR transfer. SDR is processed by the camera.\n\nDU Log lab · 18% linear maps to $code% in a research curve. On a verified HLG original, open Takes → DU Log Lab work copy. For a developed copy choose DU Log to HLG 10-bit in Takes. Native Log remains unavailable.","Import clip"){importVideo()}
    }
    private fun setLook(enabled:Boolean){
        look=enabled
        if(Build.VERSION.SDK_INT>=31)finder.setRenderEffect(if(!enabled)null else RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(
            ColorMatrix(floatArrayOf(1.06f,0f,0f,0f,3f,0f,1.01f,0f,0f,1f,0f,0f,.94f,0f,-2f,0f,0f,0f,1f,0f)))))
    }
    private fun previewLook(){
        if(power971.profile==2)return note("Use Standard to show live effects")
        if(rig.printFilm)return note("Choose Clean master before changing preview")
        if(Build.VERSION.SDK_INT<31||rig.mode?.hdr!=false)return note("Warm monitoring requires Android 12+ with SDR")
        clearGrade();setLook(!look);refresh()
    }
    private fun exposure(){
        val c=rig.settings
        val r=rig.live
        fun auto(){rig.fractional=false;rig.iso=0;rig.aeLock=false;rig.apply();refresh()}
        pair(option("Sensitivity",if(rig.iso==0)"Auto ISO" else "ISO "+rig.iso,"iso"){
            val range=c?.iso?:return@option note("Manual sensor unavailable")
            val choices=(listOf(range.lower,50,80,100,125,160,200,250,320,400,500,640,800,1250,1600,3200,6400,range.upper)).filter{range.contains(it)}.distinct().sorted()
            choose("ISO · manual shutter",listOf("Auto exposure")+choices.map{"ISO $it"}){i->
                if(i==0)auto() else{rig.iso=choices[i-1];rig.aeLock=false;rig.apply();refresh()}
            }
        },option("Shutter",if(rig.iso==0)"Auto" else "${rig.angle}°","shutter"){
            val range=c?.iso?:return@option note("Manual shutter unavailable")
            val hz=rig.fps.takeIf{it>0}?:rig.project
            val choices=listOf(45,90,120,144,150,172,180,216,270,300,360)
            choose("Angle at $hz fps · locks ISO",choices.map{val n=rig.shutter961(hz,it);"$it°    1/"+CineMath94.text(1e9/n,1)+" s"}){
                rig.iso=range.clamp(if(rig.iso>0)rig.iso else r.iso.coerceAtLeast(range.lower));rig.angle=choices[it];rig.aeLock=false;rig.apply();refresh()
            }
        })
        pair(option("White balance",rig.wbName,"wb"){balance()},
            option("Tint",if(rig.manualGains==null)"Auto" else String.format(Locale.US,"%+d",rig.tint),"tint"){
                if(!rig.wbControl)return@option note("Manual gains unavailable")
                val t=(-20..20 step 5).toList()
                choose("Tint at ${rig.kelvin} K · approximate",t.map{if(it==0)"Neutral" else if(it<0)"Green $it" else "Magenta +$it"}){
                    setWB(rig.kelvin,t[it])
                }
            })
        pair(option("Light frequency",if(rig.mains==0)"Default" else "${rig.mains} Hz","mains"){
            choose("AE anti-banding",listOf("Camera default","50 Hz · try 25 fps and 1/50","60 Hz · try 30 fps and 1/60")){
                rig.mains=listOf(0,50,60)[it];rig.apply();refresh()
            }
        },option("Metering",if(rig.iso!=0)"Manual" else if(rig.aeLock)"AE lock" else "Auto","lock"){
            if(rig.iso!=0)auto() else if(c?.ae==true){rig.aeLock=!rig.aeLock;rig.apply();refresh()}else note("AE lock unavailable")
        })
        pair(option("LED trim","${rig.lightingTrim/10.0}%","trim"){
            if(rig.iso==0)return@option note("Set manual shutter first")
            val v=(-20..20).toList()
            choose("Fine shutter adjustment · percent",v.map{"${it/10.0}%"}){rig.lightingTrim=v[it];rig.apply();refresh()}
        },key("Sensor range","analog"){
            message("Sensor reference","Manual ISO ${rig.settings?.iso?:"Unavailable"}\nAnalog ceiling ${rack.analog.takeIf{it>0}?:"Unknown"}\nKelvin range ${rack.kelvinRange?:"Estimated gains"}\nUse ISO samples and a chart to check noise and detail.")
        })
        pair(key("Motion shutter","motion961"){angle961()},key("Hold AE + WB","hold961"){
            if(rig.iso==0&&c?.ae!=true||rig.manualGains==null&&c?.wb!=true)return@key note("Use the individual locks supported by this lens")
            if(rig.iso==0)rig.aeLock=true
            if(rig.manualGains==null){rig.wbLock=true;rig.wbName="Hold"}
            rig.apply();refresh()
        })
        pair(key("Grey card","card"){grey()},key("Reset auto","reset"){rig.reset();refresh()})
        rig.prefs.getString("card."+rig.mode?.key,null)?.let{saved->
            body.put(key("Recall grey card · this camera format","recallWB"){
                val values=saved.split(",").mapNotNull{it.toFloatOrNull()}.toFloatArray()
                if(values.size==4&&rig.wbControl){
                    rig.manualGains=values;rig.wbLock=false;rig.wbName="Card";rig.apply();refresh()
                }
            })
        }
        body.put(info("Shutter angle uses fixed fps or the project rate in Auto. Confirm the actual exposure above. Anti-banding applies to automatic exposure only."))
    }
    private fun setWB(k:Int,t:Int){
        runCatching{CineMath94.wb(k,t)}.onSuccess{
            rig.kelvin=k;rig.tint=t;rig.wbName=if(rack.kelvinRange?.contains(k)==true)"$k K" else "≈ $k K";rig.manualGains=it;rig.wbLock=false;rig.apply();refresh()
        }.onFailure{note("Requested gains outside range")}
    }
    private fun balance(){
        val temps=(2500..8500 step 250).toList()+listOf(3200,5600)
        val ordered=temps.sorted()
        val options=mutableListOf("Auto","Hold current AWB")
        if(rig.wbControl)options+=ordered.map{"≈ $it K  ·  manual gains"}
        choose("White balance",options){
            if(it>1)setWB(ordered[it-2],rig.tint)
            else{
                if(it==1&&rig.settings?.wb!=true)return@choose note("AWB lock unavailable")
                rig.manualGains=null;rig.wbLock=it==1;rig.wbName=if(it==1)"Hold" else "Auto";rig.apply();refresh()
            }
        }
    }
    private fun grey(){
        if(!rig.wbControl)return note("This lens does not expose manual white balance")
        val g=rig.live.gains?:return note("Waiting for camera gains")
        val m=sample()?:return note("No SDR monitor sample available")
        val gains=runCatching{m.gains(g)}.getOrNull()?:return note("Fill centre with an evenly lit, neutral card")
        confirm("Balance from centre?","Fill the central 20% with a neutral card. Preview RGB ${m.r.toInt()} / ${m.g.toInt()} / ${m.b.toInt()}. Gains are estimates. Verify the next take.","Apply"){
            rig.prefs.edit().putString("card."+rig.mode?.key,gains.joinToString(",")).apply()
            rig.manualGains=gains;rig.wbLock=false;rig.wbName="Card";rig.apply();refresh()
        }
    }
    private fun meterPanel(){
        meterLine=title("",14,ink,true).apply{setPadding(unit(12),unit(10),unit(12),unit(10));background=plate()}
        body.put(meterLine,-1,-2,0f,3)
        if(rig.rolling)return
        pair(key("ND guide","nd"){nd()},key("Grey card","gray"){grey()})
        pair(key("Chart test","chart"){chart()},key("ISO samples","samples"){samples()})
        body.put(info("Display estimates from the SDR preview. Near-white means ≥250/255. Use a calibrated chart for source levels."))
    }
    private fun nd(){
        val now=rig.live
        if(now.iso==0||now.ns==0L)return note("Wait for sensor readings")
        if(ndRef.first==0L){
            if(rig.iso>0)return note("First reset exposure to automatic")
            ndRef=now.ns to now.iso
            message("Reference saved","Metered at ${now.shutter} s · ISO ${now.iso}. Set the desired shutter and ISO under Exposure, then tap ND guide again.")
        }else{
            val ns=rig.requested.takeIf{it>0}?:CineMath94.shutter(rig.project,180)
            val iso=rig.iso.takeIf{it>0}?:now.iso
            val stops=CineMath94.ndStops(ndRef.first,ndRef.second,ns,iso)
            confirm("ND · "+CineMath94.text(stops)+" stops","Target 1/"+(1e9/ns).roundToInt()+" s at ISO $iso. Estimate assumes unchanged lens, lighting and aperture.","Clear reference"){ndRef=0L to 0}
        }
    }
    private fun samples(){
        val m=sample()?:return note("No SDR sample")
        if(table.size==12)table.removeAt(0)
        if(m.grey in 38.0..44.0&&m.noise<15&&rig.live.iso>0)sensitivity[rig.live.iso]=m.noise
        val sampleSet=sensitivity.entries.sortedBy{it.value}
        val advice=if(sampleSet.size<3)"Match a neutral patch to 38–44 IRE at three or more ISO settings." else
            "Most even patch at ISO "+sampleSet.first().key+". Confirm texture and highlights before choosing a working ISO."
        table+="ISO ${rig.live.iso}    ${rig.live.shutter}    Y′ "+CineMath94.text(m.grey)+"%    σ "+CineMath94.text(m.noise)
        confirm("Centre patch comparison",advice+"\n\n"+table.joinToString("\n")+"\n\nTap ISO samples after each change. Keep the grey patch equally bright and the camera still. Lower σ indicates a more uniform patch. Texture and phone processing affect this reading.","Clear"){table.clear();sensitivity.clear()}
    }
    private fun chart(){
        val m=sample()?:return note("Use a clean SDR preview for chart comparison")
        val stops=(-3..2).toList()
        choose("Point at a grey step · lock exposure first",stops.map{ev->
            val target=100*Prism942.signal(.18*2.0.pow(ev))
            "$ev EV   ·   "+CineMath94.text(target)+" IRE target"
        }){n->
            chartPoints[stops[n]]=m.grey
            val rows=chartPoints.toSortedMap().map{(ev,y)->
                val expected=100*Prism942.signal(.18*2.0.pow(ev))
                "$ev EV    "+CineMath94.text(y)+" IRE    Δ "+CineMath94.text(y-expected)
            }
            confirm("SDR step chart",rows.joinToString("\n")+"\n\nPreview compared with the BT.709 OETF. Camera tone mapping can change levels. Check the saved file separately. No Log profile is certified by this test.","Clear"){chartPoints.clear()}
        }
    }
    private fun sample():CineMath94.Meter?{
        if(rig.suspended||rig.mode?.hdr!=false||finder.previewStreamState.value!=PreviewView.StreamState.STREAMING)return null
        val bitmap=runCatching{finder.bitmap}.getOrNull()?:return null
        return try{
            val scaled=Bitmap.createScaledBitmap(bitmap,96,72,true)
            val px=IntArray(96*72);scaled.getPixels(px,0,96,0,0,96,72)
            if(scaled!==bitmap)scaled.recycle()
            CineMath94.meter(px,96)
        }catch(_:RuntimeException){null}finally{bitmap.recycle()}
    }
    private fun indicators(){
        val m=rig.mode
        val t=SystemClock.elapsedRealtime()
        val r=rig.live
        val rolling=rig.rolling
        if(!rolling&&cover993!=null)clear993()
        val elapsed=if(rig.started==0L)0 else (t-rig.started)/1000
        val liveAngle=if(r.ns>0&&r.fps>0)CineMath94.degrees(r.fps.roundToInt(),r.ns).roundToInt().toString()+"°" else "—"
        val warning=when{
            rig.requested>0 && r.ns>0 && (abs(r.ns-rig.requested)>rig.requested*.06||r.iso!=rig.iso)->"Sensor differs from manual request"
            rig.aeLock&&!r.locked->"AE lock unconfirmed"
            rig.wbLock&&!r.balanced->"WB lock unconfirmed"
            rig.fps>0&&r.fps>0&&abs(r.fps-rig.fps)>1.2->"Frame rate differs from request"
            else->""
        }
        val power=level()
        val check104=rig.run104.result
        val available=if(check104.drive)check104.bytes else CineMedia94.dir(a).usableSpace
        val ok104=rig.ready&&!rig.run104.blank&&check104.ok&&t-rig.run104.seen in 0..2200&&finder.isAvailable972()
        val budget=when{
            rig.suspended->"$parked · camera released"
            rolling&&rig.lensChanged->"Physical lens changed"
            rack.requestedPhysical!=null&&r.physical!=null&&r.physical!=rack.requestedPhysical->"Physical ID differs from request"
            rolling&&rig.started>0&&t-rig.lastProgress>3500->"No new recorder bytes · check storage"
            power>=2->Heat942.warning(power)
            power971.risk->power971.eta?.let{"Rising pressure · about $it s to severe if trend holds"}?:"Thermal pressure rising · allow a cooling break"
            rolling&&reduced9711->"Saving power · monitor effects paused"
            power971.profile==2&&!rolling->"Battery saver · monitor effects paused"
            available<512000000->"Storage low"
            warning.isNotBlank()->warning
            else->""
        }
        val session98=rig.pcm33?.session
        if(rolling && session98!=null){
            health98?.text=listOf("Sensor  ${rig.live.fps.toInt()}    Target  "+(if(rig.fps>0)rig.rateText else "Auto")+"    Queue  ${session98.queued/1024} KiB",
                session98.flow.stats()+"   ·   "+(available/1000000)+" MB",if(rig.audio)rig.route98?.label.orEmpty() else "",session98.sound,if(rig.audio)rig.pcm33?.watch105?.hint.orEmpty() else "",session98.mirror,session98.alert).filter{it.isNotBlank()}.joinToString("\n")
        }
        status.text=when{
            rig.suspended->"●   PAUSED"
            rig.stopping->"SAVING"
            rolling&&session98?.armed==true->"ARMED   ${session98.pre.span/1000000}s"
            rolling&&rig.checking966>0->"TEST   "+(rig.checking966-elapsed).coerceAtLeast(0)+" s"
            rolling->"●  REC  "+String.format(Locale.US,"%02d:%02d",elapsed/60,elapsed%60)
            ok104->"●   READY"
            rig.ready->"CHECK"
            else->"STANDBY"
        }
        detailLine995?.text=rig.optics.af+"   ·   "+rig.monitorText()+"\nCentre edge contrast   "+(sharp995?.let{CineMath94.text(it,2)}?:"—")+
            if(rig.optics.tracking)if(rig.optics.face==null)"   ·   Finding face" else "   ·   Following face" else ""
        status.setTextColor(if(rolling)coral else if(rig.ready)mint else gold)
        format.text=(m?.let{it.label+"   /   "+it.name+" "+it.profile}?: "No active lens")+(if(look)"  ·  Warm view" else "")
        if(rolling&&rig.audio)rig.pcm33?.label()?.takeIf{it.isNotEmpty()}?.let{format.text=it}
        if(rig.recordDepth34>0)format.text=if(rolling)rig.depthStatus34 else "SDR   /   Record depth on"
        if(rig.suspended)format.text="$parked   /   camera off"
        else if(shaderActive)format.text=format.text.toString()+"  ·  "+(toneLabel()?:Prism942.names[rig.lookId])
        readout.text=when{
            rig.suspended->"No live capture"
            Session20.paused(this)->"Readings paused"
            else->"ISO "+(r.iso.takeIf{it>0}?.toString()?:"—").padStart(5)+" "+r.shutter.padStart(7)+" "+
                liveAngle.padStart(4)+" "+(if(r.fps>0)CineMath94.text(r.fps) else "—").padStart(5)+" fps  WB "+rig.wbName
        }
        if(shaderActive&&rig.tone972!=null&&!rolling&&!rig.suspended&&!rig.stopping&&rig.ready){
            status.text="● "+toneLabel()+clip972
            status.setTextColor(if(clip972.isBlank())mint else gold)
        }
        if(full&&power>=2&&!rig.suspended)format.append(if(power>=4)"  ·  CRITICAL HEAT" else "  ·  HOT")
        format.setTextColor(if(power>=4)coral else if(power>=2)gold else ink)
        report.setTextColor(if(power>=4)coral else if(budget.isNotBlank())gold else dim)
        report.text=rig.issue.ifBlank{budget.ifBlank{
            if(tab==3)"Private masters  /  Save copies before uninstalling"
            else (m?.codec?:"")+"  ·  "+(if(rig.fps>0)"${rig.rateText} fps requested" else "Auto fps")+"  ·  "+(if(rig.audio)"Mic on" else "Silent")+
                (if(rolling&&rig.bps>0)"  ·  "+CineMath94.text(rig.bps/1e6)+" Mb/s" else if(rig.recordDepth34>0)"  ·  DEPTH" else if(rig.printFilm)"  ·  PRINT" else "  ·  Clean master")
        }}
        val thermal=listOf("Normal","Light","Warm","Severe","Critical","Emergency","Shutdown").getOrNull(power)?:"—"
        fullRecord.text=if(rolling&&session98?.armed==true)"Keep" else if(rolling)"Stop" else if(rig.suspended)"Resume" else "Record"
        fullRecord.isEnabled=(rig.ready||rolling||rig.suspended)&&!rig.stopping
        footer.text=if(available<0)"Drive space unknown" else (if(power>=2&&power<4&&budget!=Heat942.warning(power))"$thermal  ·  " else "")+CineMath94.text(available/1e9)+" GB free\n≈ "+Engine971.minutes(available,projected971())+" min"
        rec.contentDescription=if(rolling&&session98?.armed==true)"Keep pre-roll" else if(rig.suspended)"Resume camera" else if(rolling)"Stop recording" else if(rig.printFilm)"Record permanent film colour" else "Start clean recording"
        rec.isEnabled=(rig.ready||rolling||rig.suspended)&&!rig.stopping
        rec.alpha=if(rec.isEnabled)1f else .45f
        dot.background=if(rig.suspended)plate(0xff23423e.toInt(),44,mint) else plate(coral,if(rolling)6 else 44,coral)
        dot.scaleX=if(rolling).60f else 1f;dot.scaleY=dot.scaleX
        if(modern99){
            val hz=if(r.fps>0)CineMath94.text(r.fps)+" fps" else "— fps"
            val mic=if(!rig.audio)"Silent" else rig.pcm33?.label()?.takeIf{it.isNotBlank()}?:if(rolling)"Mic on" else "Mic selected"
            val remain=if(available<0)"Drive space unknown" else (if(check104.drive)"Drive " else "")+"≈ "+Engine971.minutes(available,projected971())+" min"
            val stock=toneLabel()?:if(rig.lookId==0)"Original" else Prism942.names[rig.lookId]
            val aperture=r.aperture99?.let{"ƒ"+CineMath94.text(it.toDouble())}?:"ƒ—"
            val focal=r.focal?.let{CineMath94.text(it.toDouble())+"mm"}?:m?.label?:"—"
            val ev=rig.ev99()
            val detail="$focal    $aperture    $ev"
            if(!rig.suspended&&!Session20.paused(a))readout.append("   ·   "+detail)
            val detail99=when(channel99){
                1->mic
                2->"ISO ${r.iso}    $liveAngle    $aperture    $ev"
                3->if(stock=="Original")"Original  ·  Clean master" else stock+"   "+rig.mix+"%"+if(rig.printFilm)"  PRINT" else "  MONITOR"
                4->budget.ifBlank{if(rig.issue.isNotBlank())rig.issue else "Tap for Live Coach"}
                else->listOfNotNull(m?.name,m?.profile,hz,stock).joinToString("  ·  ")
            }
            val theme992=Glass992.current(a)
            val task992=if(!rolling&&channel99==0)Task992.line(a)else null
            val caption=when{
                rig.stopping->"Saving take…"
                t<until993->value993
                !rolling&&copying99!=null&&theme992.on("progress")->copying99.orEmpty()
                pending961->"Developing look…"
                rig.suspended->"Tap to resume"
                rolling->"$mic    $remain"
                !rig.ready->rig.issue.ifBlank{"Opening camera…"}
                task992!=null->task992
                else->detail99
            }
            island99?.apply{
                val next=when{
                    rolling||rig.stopping->status.text.toString()+"   ·   "+remain
                    else->"DU    /    "+pages99[channel99].uppercase(Locale.US)+"    ·    "+if(ok104)"READY" else "CHECK"
                }+"\n"+if(rolling&&channel99!=0)detail99 else caption.removeSuffix("    "+remain)
                if(text.toString()!=next)text=next
                setTextColor(if(rolling)0xffff9c90.toInt()else accent99)
            }
            if(recording99!=rolling){
                if(!rolling)clear993() else area993?.removeAllViews()
                recording99=rolling
                if(IconDock973.allowed())dot.animate().scaleX(if(rolling).6f else 1f).scaleY(if(rolling).6f else 1f).setDuration(210).start()
            }
            val ring=if(rolling)Color.argb(if(theme992.on("still"))230 else (168+76*sin(t/220.0)).toInt(),255,99,82) else if(rig.ready)accent99 else edge
            rec.background=plate(0x99071218.toInt(),50,ring).apply{setStroke(unit(3),ring)}
            footer.text=if(rolling)status.text else if(available<0)remain else "$remain  ·  "+CineMath94.text(available/1e9)+" GB"
        }
        if(!rig.suspended&&(tab==2||rolling)&&::meterLine.isInitialized){

            val s=rig.meter
            meterLine.text=when{
                rolling->"Sensor   /   "+CineMath94.text(r.fps)+" fps    "+rig.wbName+" WB\nMeter sampling paused during recording"
                s==null->"No SDR sample   ·   Inspect saved file for HDR"
                else->"Centre Y′    "+CineMath94.text(s.grey)+"%    /    Near white\n"+s.clipped.mapIndexed{i,v->"RGB"[i]+"  "+CineMath94.text(v)+"%"}.joinToString("     ")
            }
        }
    }
    private val tick=object:Runnable{
        override fun run(){if(!isDestroyed&&!isFinishing){thermal()
            val now=SystemClock.elapsedRealtime()
            if(restoreBind9712&&hasWindowFocus()&&!rig.rolling&&!rig.suspended){
                restoreBind9712=false;rig.bind()
            }
            if(!rig.rolling && !hasWindowFocus()){
                main.postDelayed(this,800);return
            }
            if(launch100&&rig.ready){launch100=false;intent.removeExtra("sensor100");picture100()}
            if(lens100!=rig.mode?.key.orEmpty()){
                light102=null; lens100=rig.mode?.key.orEmpty()
                tracker100.reset();diagnosis100=Detail100.Check();follow100=false;zoomPatch=null
            }
            val following=follow100&&tracker100.at!=null&&!tracker100.lost&&!power971.slow&&heat==0
            if(!following&&follow100&&rig.optics.target!=null){
                rig.optics.target=null;rig.optics.face=null;tracker100.reset();rig.apply(true)
            }
            val live985=rig.rolling&&!reduced9711&&(recordScopes985||following||guide102)&&!power971.slow&&heat==0&&panel972==null
            if((!rig.rolling||live985)&&!rig.suspended&&!Session20.paused(a) && now-lastSample>=if(following)280L else max(power971.interval,if(heat>0)2500L else if(rig.previewWidth==640||tab in 5..6)1400L else 700L)){
                lastSample=now
                if(!rig.suspended)runCatching{sampleFrame()}
            }
            indicators();main.postDelayed(this,if(rig.suspended)1500 else if(power971.slow)1000 else if(following)310 else 500)}}
    }
    private fun library(){
        val takes=CineMedia94.takes(a)
        pair(key("Import video","pick"){importVideo()},key("Log guide","guide"){profiles()})
        if(takes.isEmpty())body.put(info("Record a clean take or import a video from Files. Saved takes include a format and frame timing report."))
        for(f in takes){
            val j=CineMedia94.data(f)
            val mark=when{
                j.optInt("finalizeError")!=0->"Interrupted"
                j.optString("state")!="inspected"->"Inspect / recover"
                else->j.optString("result")
            }
            val name=f.nameWithoutExtension.removePrefix("DU_").replace('_',' ').take(15)
            body.put(option(name+"    "+j.optString("profile")+(if(j.optBoolean("duLog982"))" · DU Log 1" else if(j.optString("masterTransform")=="DU Film 1.0")" · PRINT" else ""),mark+"  ·  "+CineMath94.text(f.length()/1e6)+" MB","take"){take(f)},m=3)
        }
        val imports=rig.prefs.getStringSet("uris",emptySet()).orEmpty().toList()
        for(u in imports)body.put(option("Linked original",rig.prefs.getString("name.$u",null)?:"Imported video","link"){
            val uri=Uri.parse(u)
            choose("Imported video",listOf("Inspect and grade","Source scopes","Remove from list","Colour Studio 94.3","Make cinematic")){n->
                if(n==3||n==4)Studio943.open(a,uri,rig.prefs.getString("name.$u","").orEmpty(),n==4,n==4) else if(n==0)inspectImport(uri) else if(n==1)sourceScopes(uri) else{
                    rig.prefs.edit().putStringSet("uris",imports.toSet()-u).remove("name.$u").apply()
                    refresh()
                }
            }
        },m=3)
    }
    internal var sourceDialog:AlertDialog?=null
    private var sourceBusy=false
    internal fun sourceScopes(u:Uri,peakNits:Int=1000,multi:Boolean=false){
        if(level()>=3)return note("Let the phone cool first")
        if(sourceBusy)return
        sourceBusy=true
        val app=applicationContext
        CineMedia94.worker.execute{
            val extra=mutableListOf<Pair<Double,Signal942.Check>>()
            val result=runCatching{
                val head=Signal942.inspect(app,u,peakNits)
                if(multi){
                    val duration=runCatching{CineMedia94.inspect(app,u,0).duration}.getOrDefault(0.0)
                    if(duration.isFinite()&&duration>.2)for(t in listOf(duration*.5,duration*.9)){
                        if(isDestroyed||isFinishing||level()>=3)break
                        runCatching{Signal942.inspect(app,u,peakNits,t)}.getOrNull()?.let{extra.add(t to it)}
                    }
                }
                head
            }
            main.post{
                sourceBusy=false
                if(isDestroyed||isFinishing||tab!=3)return@post
                val first953=result.getOrNull()?:return@post message("Source unavailable",result.exceptionOrNull()?.message?.take(140)?:"No decoded frame. Check the source tags.")
                val panel=row(true).apply{setBackgroundColor(base);setPadding(unit(12),unit(12),unit(12),unit(12))}
                val frames=listOf(0.0 to first953)+extra
                var current=0
                var sample=first953
                val sc=Scope942(a)
                val frame=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
                val details=info("")
                fun draw(f:Frame942){
                    sc.data=f;sc.invalidate()
                    frame.setImageBitmap(f.image())
                    details.text="Source at "+CineMath94.text(frames[current].first)+" s   •   "+f.label+"\n"+Highlights953.zones(sample.raw)+"\n"+sample.detail
                }
                panel.put(title("Source scopes   /   "+frames.size+" sampled   ·   tap scope to cycle",14,mint,true))
                panel.put(sc,-1,166,0f,3)
                sc.setOnClickListener{sc.kind=(sc.kind+1)%3;sc.invalidate()}
                panel.put(frame,-1,120)
                panel.put(details)
                draw(sample.raw)
                if(!multi)panel.put(key("Inspect start, middle and 90%","scan953"){
                    sourceDialog?.dismiss();sourceScopes(u,peakNits,true)
                },m=2)
                if(frames.size>1)panel.put(key("Next sampled frame","next953"){
                    current=(current+1)%frames.size;sample=frames[current].second;draw(sample.raw)
                },m=2)
                if(multi && frames.size<3)panel.put(info("Some samples unavailable. Check heat, duration and seek support."))
                panel.put(key("Risk map   /   original","map953"){
                    draw(if(sc.data===sample.raw)Highlights953.compare(sample.raw,true)else sample.raw)
                },m=2)
                panel.put(info("Yellow is near nominal white. Red is at or above it. The map uses source luma. Check RGB separately."))
                panel.put(key("Preview softer highlights   /   original","preview953"){
                    draw(if(sc.data?.label=="Highlight preview")sample.raw else Highlights953.compare(sample.mapped?:sample.raw,false))
                },m=2)
                panel.put(info(if(sample.mapped!=null)"Check HLG on an HDR screen. This preview softens the SDR simulation only."
                    else "Preview softens bright tones without recreating clipped detail. Verify the input curve first."))
                sample.mapped?.let{mapped->
                    panel.put(key("HLG signal / SDR simulation","hdr"){draw(if(sc.data===sample.mapped)sample.raw else sample.mapped?:sample.raw)},m=2)
                    panel.put(key("Target · $peakNits nits","nits"){
                        choose("HLG reference display",listOf("600","1000","1500")){i->
                            sourceDialog?.dismiss();sourceScopes(u,listOf(600,1000,1500)[i],multi)
                        }
                    })
                }
                panel.put(info("Sampled in encoded orientation. RGB preview is for reference. Check display mode, brightness and eye comfort settings before grading."))
                sourceDialog=AlertDialog.Builder(a).setView(ScrollView(a).apply{addView(panel)}).setPositiveButton("Close",null).show()
            }
        }
    }
    internal fun timing965(j:org.json.JSONObject){
        fun temp(name:String)=Bench965.thermal(j.optInt(name,-1))
        timingDialog965=AlertDialog.Builder(this).setTitle("Timing check   /   "+j.optString("lens")).setMessage(listOf(
            j.optString("verdict966",j.optString("check965","Use Recheck or recover to analyse this take")),
            if(j.optBoolean("test965")){
                fun hz(k:String)=j.optDouble(k,-1.0).takeIf{it>0||it==0.0&&k.endsWith("Window966")}?.let{CineMath94.text(it,3)}?:"—"
                "Requested "+(if(j.has("fractionalFps"))hz("fractionalFps") else hz("fps"))+" fps   ·   "+j.optInt("limitSeconds")+" s"+
                    "\nMedian sensor period rate   "+hz("periodHz966")+" fps"+
                    "\nWorst 2 s error   ·   camera "+hz("sensorWindow966")+"   /   file "+hz("fileWindow966")+" fps"
            }else "Standard take",
            "FILE    "+CineMath94.text(j.optDouble("fileFps",0.0),3)+" fps   ·   "+j.optString("fileWidth")+" × "+j.optString("fileHeight")+"   "+j.optString("fileCodec")+
                "\n"+j.optString("fileDetail",j.optString("measured","Waiting for inspection")),
            "SENSOR    "+(if(j.has("sensorFps"))CineMath94.text(j.getDouble("sensorFps"),3)+" fps" else "—")+"\n"+j.optString("sensorDetail","Fixed-rate callbacks unavailable"),
            j.optString("sync965","Check File report"),
            j.optString("flow35"),
            Receipt34.compare(j.optInt("written34"),j.optInt("timestamps",-1)),
            (if(j.has("depthSamples34"))"Depth · "+j.optInt("depthSamples34")+" samples, "+j.optInt("depthFrames34")+" blurred frames\n"+j.optString("depthCheck35")+"\n" else "")+
            j.optString("pcm33").let{if(it.isEmpty())"" else it+"\n"}+"Heat   "+temp("heatAtStart")+" → "+temp("heatAtEnd")+"   ·   peak "+temp("heatPeak")+
                "\nBattery   "+j.optString("batteryStart","—")+" → "+j.optString("batteryEnd","—")+"%",
            "P99 is the spacing error below which 99% of frame intervals fall. Missing frames are estimates. Inspect motion and sound before delivery."
        ).joinToString("\n\n")).setPositiveButton("Close",null).setNeutralButton("Save report"){_,_->saveCheck966(j)}.show()
    }
    internal var timingDialog965:AlertDialog?=null
    private fun take(f:File){
        val j=CineMedia94.data(f)
        val actions=mutableListOf("Colour Studio 94.3","File report","Source scopes","Grade in editor","Apply monitor grade","Conform to project fps","Save master copy","Save metadata","Recheck or recover")
        actions.add(0,"Film Studio 97.2")
        actions.add(1,"Sync Studio")
        actions.add("Integrity and sync")
        if(j.has("tone972"))actions.add(0,"Develop with saved curves")
        if(j.optBoolean("duLog982"))actions.add(0,"Decode DU Log 1")
        if(j.optString("masterTransform")!="DU Film 1.0")actions.add(1,"Make cinematic")
        if(j.optString("masterTransform")=="DU Film 1.0")actions.remove("Apply monitor grade")
        if(j.optBoolean("verifiedHlg")){
            actions.add("10-bit FFV1 intermediate")
            actions.add("DU Log Lab work copy")
            actions.add("DU Log to HLG 10-bit")
            actions.add("Play HLG original")
        }
        if(Safety9712.interrupted(j))actions.add("Rescue readable streams")
        actions.add("Verify picture detail")
        actions.add("Timing check")
        actions.add("Delete private take")
        choose(f.name,actions){i->
            when(actions[i]){
                "Decode DU Log 1"->Studio943.open(a,CineMedia94.uri(a,f),"DU Log 1",true)
                "Develop with saved curves"->Studio943.open(a,CineMedia94.uri(a,f),j.optString("profile"),true,false,j.optString("tone972"))
                "Make cinematic"->Studio943.open(a,CineMedia94.uri(a,f),j.optString("profile"),true,true)
                "Colour Studio 94.3","Film Studio 97.2"->Studio943.open(a,CineMedia94.uri(a,f),if(j.optBoolean("duLog982"))"DU Log 1" else j.optString("profile")+
                    (if(j.optBoolean("duLog982"))" · DU Log 1" else if(j.optString("masterTransform")=="DU Film 1.0")" · PRINT" else ""),actions[i]=="Film Studio 97.2")
                "Sync Studio"->SyncDesk105(a,CineMedia94.uri(a,f),j).show()
                "Integrity and sync"->message("Take integrity",j.optString("audit104","Choose Recheck or recover for this file.")+
                    "\n\nRecording   /   "+j.optInt("sensorSpikes104")+" long sensor intervals\n"+
                    j.optString("flow35")+"\n\nTimestamp differences flag possible drift. Use a clap to check real lip sync.")
                "Verify picture detail"->verify995(f)
                "Timing check"->timing965(j)
                "File report"->message(f.name,Film964.capture(j.optString("cadenceStatus"),j.optString("sensorTiming"),
                    j.optDouble("durationSec",0.0),j.optInt("gaps")+j.optInt("fileGaps")+j.optInt("repeatedTimestamps"),j.optBoolean("stalled"))+"\n"+j.optString("grade")+"\nHeat start / end   "+j.optString("heatAtStart","—")+" / "+j.optString("heatAtEnd","—")+"  ·  battery "+j.optString("batteryStart","—")+" → "+j.optString("batteryEnd","—")+"%\n"+j.optString("measured","Pending. Choose Recheck or recover.")+
                    "\n\nRequested: "+j.optString("profile")+" "+j.optString("codec")+"  ·  "+(if(j.has("fractionalFps"))CineMath94.text(j.getDouble("fractionalFps"),3) else j.optInt("fps").takeIf{it>0}?:"Auto")+
                    " fps\nTimeline: "+j.optInt("projectFps")+" fps\nISO "+j.optInt("isoObserved")+"   WB "+j.optString("wb")+
                    "\nPart "+j.optInt("part",1)+"  ·  "+j.optString("stopReason")+"  ·  Recorder stalled "+j.optBoolean("stalled")+
                    (if(j.has("sensorTiming"))"\nCamera callbacks · "+j.optInt("sensorSamples")+"\n"+j.optString("sensorTiming") else "")+
                    "\nCamera gaps: "+j.optInt("gaps")+"   Finalise code: "+j.optInt("finalizeError")+"\n"+j.optString("result")+
                    "\nDU checks saved timing across the whole recording. Gaps indicate timing issues. Variable frame rate can cause these.")
                "Source scopes"->sourceScopes(CineMedia94.uri(a,f))
                "Rescue readable streams"->confirm("Try a new copy?","DU first copies readable video and audio. If that fails, DU tries video alone. The original remains in Takes. Missing MP4 indexes may prevent recovery.","Try recovery"){
                    if(level()>=3)return@confirm note("Wait for the phone to cool")
                    val app=applicationContext
                    CineMedia94.worker.execute{
                        val copy=runCatching{CineMedia94.data(Signal942.rescue(app,f))}.getOrNull()
                        main.post{if(!isDestroyed){refresh();note(when{copy==null->"Could not recover streams. Keep the original.";!copy.optBoolean("fileAudio")->"Video recovered without sound · original preserved";else->"New copy ready. Check sound and timing."})}}
                    }
                }
                "Grade in editor"->edit(CineMedia94.uri(a,f))
                "Apply monitor grade","Conform to project fps"->{
                    if(j.optString("profile")!="SDR")return@choose note("Use an SDR master for the SDR look recipe")
                    val speed=if(actions[i].startsWith("Conform"))j.optInt("projectFps")/j.optDouble("fileFps").toFloat() else 1f
                    if(!speed.isFinite()||speed !in .25f..4f)return@choose note("Check this file's frame rate first")
                    val cleanRecipe=if(j.optString("masterTransform")=="DU Film 1.0")null else j
                    confirm("Open in editor","DU "+(cleanRecipe?.optString("monitorLut","Off")?:"Printed · no extra grade")+" · "+CineMath94.text(speed.toDouble(),3)+"× speed. Applied to newly added clips. Existing edits are preserved. Check the grade before export.","Open"){
                        edit(CineMedia94.uri(a,f),cleanRecipe,speed)
                    }
                }
                "Save master copy"->export(f,"video/mp4")
                "Save metadata"->export(CineMedia94.meta(f),"application/json")
                "Recheck or recover"->{
                    note("Inspecting original file")
                    CineMedia94.worker.execute{
                        val result=runCatching{CineMedia94.review(applicationContext,f).getString("measured")}.getOrDefault("Could not read the original. Keep it for recovery on a computer.")
                        runOnUiThread{if(!isDestroyed&&!isFinishing){refresh();message("Take inspection",result)}}
                    }
                }
                "Play HLG original"->{
                    if(Build.VERSION.SDK_INT<24||windowManager.defaultDisplay.hdrCapabilities.supportedHdrTypes.none{it==Display.HdrCapabilities.HDR_TYPE_HLG})
                        return@choose note("HLG display support unavailable. Use Source scopes for SDR simulation.")
                    if(level()>=2)return@choose note("Wait for the phone to cool before HDR playback")
                    val video=VideoView(this)
                    val d=AlertDialog.Builder(this).setTitle("HLG master · system playback").setView(video)
                        .setPositiveButton("Stop",null).setOnDismissListener{video.stopPlayback()}.show()
                    video.setVideoURI(CineMedia94.uri(a,f))
                    video.setOnErrorListener{_,_,_->d.dismiss();note("HDR playback unavailable");true}
                    video.setOnPreparedListener{video.start()}
                }
                "DU Log to HLG 10-bit"->{
                    val stops=(-4..4).toList()
                    choose("DU Log · exposure in stops",stops.map{if(it==0)"Neutral    /    0 EV" else "${it*.5} EV"}){n->
                        confirm("Develop HLG master?","DU software Log from verified HLG10. Adjust exposure through the 16-bit curve and return to BT.2100 HLG as 10-bit ProRes HQ. Keep DU open and allow space for the working copy and export.","Choose file"){
                            export(f,"video/quicktime",true,false,stops[n])
                        }
                    }
                }
                "DU Log Lab work copy"->{
                    if(level()>=2)return@choose note("Let the phone cool before processing")
                    val ref=j.optDouble("durationSec",0.0)*j.optInt("fileWidth")*j.optInt("fileHeight")*j.optDouble("fileFps",30.0)*6/1e9
                    confirm("DU Lab v1 · experimental","Derive a scene-relative work file from HLG. This cannot restore clipped detail or reproduce Samsung Log. Desktop FFV1 RGB, 16-bit storage. Use the matching DU Lab v1 to HLG LUT once. Uncompressed estimate "+CineMath94.text(ref)+" GB. Use a short take, keep DU open and discard partial copies if interrupted.","Choose file"){export(f,"video/x-matroska",true,true)}
                }
                "10-bit FFV1 intermediate"->{
                    if(level()>=2)return@choose note("Wait for the phone to cool before conversion")
                    val est=j.optDouble("durationSec",0.0)*j.optInt("shortEdge").toDouble().pow(2)*16/9*
                        max(60,j.optInt("fps"))*3/1e9
                    confirm("10-bit editing copy","FFV1 in MKV for compatible desktop editors. This may take several minutes. Uncompressed reference at 60 fps: "+CineMath94.text(est)+" GB. Actual size varies. Keep DU open and check the destination space.","Choose file"){export(f,"video/x-matroska",true)}
                }
                else->confirm("Delete this take?","This permanently removes the original and report from private storage. Keep an exported copy first.","Delete"){
                    if(f.delete())CineMedia94.meta(f).delete() else note("Could not remove file")
                    refresh()
                }
            }
        }
    }
    private fun edit(uri:Uri,j:org.json.JSONObject?=null,speed:Float=1f){
        if(!rig.rolling)startActivity(Intent(this,DevelopUgandaEditorActivity::class.java)
            .putExtra("develop_uganda_edit_uri",uri.toString()).apply{
                if(j!=null){
                    putExtra("du942look",Prism942.names.indexOf(j.optString("monitorLut")).coerceAtLeast(0))
                    putExtra("du942mix",j.optInt("monitorMix",100));putExtra("du942roll",j.optInt("shoulder"))
                    putExtra("du942squeeze",j.optDouble("squeeze",1.0).toFloat());putExtra("du942speed",speed)
                }
            })
    }
    private fun importVideo(){
        tab=3;park("Library");refresh()
        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*")
            .addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),943)}
            .onFailure{note("No video picker installed")}
    }
    private fun inspectImport(u:Uri){
        note("Checking video format")
        val c=applicationContext
        CineMedia94.worker.execute{
            val result=runCatching{
                val size=c.contentResolver.openAssetFileDescriptor(u,"r")?.use{it.length}?:-1
                CineMedia94.inspect(c,u,size)
            }.getOrNull()
            runOnUiThread{
                if(isDestroyed||isFinishing||rig.rolling)return@runOnUiThread
                if(result==null){note("Cannot read this video. Import it again from Files.");return@runOnUiThread}
                val opts=listOf("Samsung Log · BT.2020","Other Log · BT.2020","Other Log · BT.709","Other Log · unknown gamut","HLG · BT.2020","SDR · BT.709","Unknown")
                val signal=result.signal
                val tagged=Bench965.tagged(signal.optString("color_space"),signal.optString("color_primaries"),
                    signal.optString("color_transfer"),signal.optString("color_range"),result.hlg)
                val previous=rig.prefs.getString("name.$u","").orEmpty()
                val direct=tagged!=null&&!previous.contains("Log")&&!previous.startsWith("Unknown")
                val conflict966=Field966.conflict(signal)
                val logHint=conflict966?:"10-bit BT.2020 candidate · only confirm if Samsung LOG was on when filming."
                val box965=AlertDialog.Builder(a).setTitle("Source profile").setMessage(result.summary+"\n\nSamsung Log   /   "+logHint+
                    "\n\nLog requires the exact manufacturer transform. If you previously saved the Samsung technical LUT, identifying a matching Samsung Log original allows DU to reuse it in Studio.")
                    .setPositiveButton("Identify"){_,_->choose("Source provided by operator",opts){i->
                        val note=opts[i]+" · declared · "+result.width+"×"+result.height
                        val conflict=result.hlg&&i!=4||result.format.contains("BT.2020")&&i in listOf(2,5)||result.format.contains("BT.709")&&!result.format.contains("BT.2020")&&i in listOf(0,1,4)
                        if(conflict&&i!=6){message("Check source","File tags conflict with this choice. Verify the original or select Unknown.");return@choose}
                        val links=rig.prefs.getStringSet("uris",emptySet()).orEmpty()+u.toString()
                        rig.prefs.edit().putStringSet("uris",links).putString("name.$u",note).apply()
                        tab=3;refresh()
                        choose("Grade original",listOf("Film Studio · confirm input","Timeline editor","Keep in Takes","Make cinematic")){
                            if(it==0||it==3)Studio943.open(a,u,note,true,it==3) else if(it==1)edit(u)
                        }
                    }}.setNegativeButton("Close",null)
                if(conflict966==null&&!result.hlg&&!previous.startsWith("Other Log"))box965.setNeutralButton("Samsung LOG"){_,_->
                    confirm("Samsung LOG original?","Only continue with the ungraded recording made with Samsung LOG enabled. "+(if(logPrefs966.contains("samsung962"))"DU will check your saved LUT." else "Select a technical LUT in Studio."),"Open Studio"){
                        val label=Field966.declared+" · "+result.width+"×"+result.height
                        val links=rig.prefs.getStringSet("uris",emptySet()).orEmpty()+u.toString()
                        rig.prefs.edit().putStringSet("uris",links).putString("name.$u",label).apply()
                        tab=3;refresh();Studio943.open(a,u,label,true,false)
                    }
                }
                if(direct)box965.setNeutralButton("Make cinematic"){_,_->
                    val links=rig.prefs.getStringSet("uris",emptySet()).orEmpty()+u.toString()
                    val label="$tagged · tagged · ${result.width}×${result.height}"
                    rig.prefs.edit().putStringSet("uris",links).putString("name.$u",label).apply()
                    tab=3;refresh();Studio943.open(a,u,label,true,true)
                }
                box965.show()
            }
        }
    }
    private fun export(f:File,type:String,intermediate:Boolean=false,logStudy:Boolean=false,ev104:Int=99){
        if(!f.isFile)return note("File unavailable")
        ffv=intermediate;labOutput=logStudy;copying=f;logEv104=ev104
        runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_TITLE,if(ev104!=99)f.nameWithoutExtension+"_DU-HLG10.mov" else if(logStudy)f.nameWithoutExtension+"_DU-Lab-v1.mkv" else if(intermediate)f.nameWithoutExtension+".mkv" else f.name),944)}
            .onFailure{note("No file picker available");copying=null}
    }
    @Deprecated("Android result bridge")
    override fun onActivityResult(req:Int,result:Int,data:Intent?){
        super.onActivityResult(req,result,data)
        if(req==Desk98.REQUEST){if(result==RESULT_OK)Desk98.folder(this,data);return}
        if(matchPanel982?.receive(req,result,data)==true)return
        if(panel972?.receive(req,result,data)==true)return
        val u=data?.data
        if(req==967){
            val contents=pendingReport966
            pendingReport966=null
            if(result==RESULT_OK&&u?.scheme=="content"&&contents!=null){
                CineMedia94.worker.execute{
                    val ok=runCatching{contentResolver.openOutputStream(u,"wt")!!.use{it.write(contents.toByteArray())}}.isSuccess
                    main.post{note(if(ok)"Timing report saved" else "Could not save report")}
                }
            }
            return
        }
        if(result!=RESULT_OK||u?.scheme!="content"){copying=null;return}
        if(req==966){install966(u);return}
        if(req==943){
            runCatching{contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            inspectImport(u)
        }
        if(req==944){
            val f=copying?:return
            copying=null
            val c=applicationContext
            val intermediate=ffv;val study=labOutput;val ev104=logEv104;logEv104=99
            if(f.canonicalFile.parentFile!=CineMedia94.dir(c).canonicalFile||u.authority=="$packageName.camera.report")return
            Task992.set("copy","Preparing copy…")
            copying99=if(intermediate)"Rendering master…" else "Saving copy…"
            note("Writing copy…")
            CineMedia94.worker.execute{
                val ok=runCatching{
                    if(ev104!=99)Log104.develop(c,f,u,ev104)
                    else if(intermediate)CineMedia94.intermediate(c,f,u,study)
                    else c.contentResolver.openOutputStream(u,"w")!!.use{out->f.inputStream().use{src->val size=f.length()
                        var done=0L
                        val buf=ByteArray(131072)
                        while(true){
                            val count=src.read(buf)
                            if(count<0)break
                            out.write(buf,0,count);done+=count
                            copying99="Saving copy   "+(100*done/max(1L,size))+"%"
                            Task992.set("copy",copying99)
                        }
                        check(done==size)}}
                }
                copying99=null;Task992.set("copy",null)
                runOnUiThread{note(if(ok.isSuccess)"Copy saved" else "Could not save. Check storage and discard the incomplete copy.")}
            }
        }
    }
}
