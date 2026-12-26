package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.hardware.camera2.CaptureResult
import android.net.Uri
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.exifinterface.media.ExifInterface
import java.util.Locale
import kotlin.math.*

internal data class PhotoPlan(val recipe:Int=0,val high:Boolean=true,val waitFocus:Boolean=true,val clean:Boolean=false) {
    val name get()=names[recipe]
    val triple get()=recipe==1||stack
    val stack get()=recipe==2||recipe in 4..6
    fun save(c:Context,p:DevelopUgandaCameraPage) {
        val k="photo.$p"+ModeManager.suffix(c)+"."
        WorkflowSetup.prefs(c).edit().putInt(k+"mode",recipe).putBoolean(k+"high",high)
            .putBoolean(k+"focus",waitFocus).putBoolean(k+"clean",clean).apply()
    }
    companion object {
        val names=listOf("Fine detail","Best of 3","Low light","Quick","Super resolution","DU Night","Skin detail")
        val notes=listOf("One photo for buildings, print and faces. Use 1× when you can. Tap your subject to focus.",
            "Hold for three shots. Save the original with the strongest edges. The other two are discarded.",
            "Brace the phone. Keep the sharpest original and add a separate blend when alignment and memory allow.",
            "One photo without waiting for a focus scan. Camera processing can still take time.",
            "Brace for three frames. Fine shifts add detail to a 1.5× JPEG. If movement or memory limits prevent reconstruction, only the original is saved.",
            "Keep the scene still. Align three frames and gently lift shadows according to the available light.",
            "Tap the face to meter before shooting. Blend stable detail and gently open warm shadows while preserving channel balance. No face identification.")
        fun preset(index:Int,clean:Boolean)=PhotoPlan(index,index==0,index!=3,clean)
        fun read(c:Context,p:DevelopUgandaCameraPage):PhotoPlan {
            val k="photo.$p"+ModeManager.suffix(c)+"."
            val s=WorkflowSetup.prefs(c)
            return PhotoPlan(s.getInt(k+"mode",0).coerceIn(0,names.lastIndex),s.getBoolean(k+"high",true),s.getBoolean(k+"focus",true),s.getBoolean(k+"clean",false))
        }
    }
}

internal class PhotoFocus {
    private data class State(val time:Long,val af:Int?,val ae:Int?)
    @Volatile private var last:State?=null
    fun update(af:Int?,ae:Int?) {last=State(SystemClock.elapsedRealtime(),af,ae)}
    /** Single-frame Standard uses its existing file writer after a confirmed AF-only trigger.
     * A rejected scan must never silently substitute a new subject or an infinity setting. */
    fun hold(cam:androidx.camera.core.Camera, point:androidx.camera.core.MeteringPoint?,controller:ExposureController,
        active:()->Boolean, result:(Boolean,Boolean)->Unit){
        val action=point?.let{androidx.camera.core.FocusMeteringAction.Builder(it,androidx.camera.core.FocusMeteringAction.FLAG_AF).disableAutoCancel().build()}
        val info=androidx.camera.camera2.interop.Camera2CameraInfo.from(cam.cameraInfo)
        val fixed=runCatching{info.getCameraCharacteristic(android.hardware.camera2.CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)}.getOrNull()==0f
        if(fixed || action==null || !cam.cameraInfo.isFocusMeteringSupported(action)){result(true,false);return}
        val handler=android.os.Handler(android.os.Looper.getMainLooper())
        var finished=false
        var attempt=0
        fun finish(ok:Boolean){
            if(finished)return
            finished=true
            result(ok,true)
        }
        fun scan(){
            if(finished || !active()){finish(false);return}
            val token=++attempt
            val shot=runCatching{cam.cameraControl.startFocusAndMetering(action)}.getOrElse {finish(false);return}
            shot.addListener({
                fun resolve(success:Boolean){
                    if(finished || attempt!=token)return
                    if(!active())finish(false)
                    else if(success)finish(true)
                    else if(token==1){
                        runCatching{cam.cameraControl.cancelFocusAndMetering()}
                        handler.postDelayed({scan()},300L)
                    }else finish(false)
                }
                if(!finished && attempt==token){
                    if(active() && runCatching{shot.get().isFocusSuccessful}.getOrDefault(false))
                        SubjectFocus.settle(controller,{!finished && attempt==token && active()},::resolve)
                    else resolve(false)
                }
            },java.util.concurrent.Executor{handler.post(it)})
        }
        handler.postDelayed({finish(false)},6500L)
        scan()
    }
    fun scanning(since:Long,now:Long):Boolean {
        val s=last ?: return false
        if(s.time<since || now-s.time !in 0L..400L)return false
        return s.af==CaptureResult.CONTROL_AF_STATE_PASSIVE_SCAN || s.af==CaptureResult.CONTROL_AF_STATE_ACTIVE_SCAN ||
            s.ae==CaptureResult.CONTROL_AE_STATE_SEARCHING || s.ae==CaptureResult.CONTROL_AE_STATE_PRECAPTURE
    }
}

internal object PhotoLab {
    const val EXTRA="du_photo_profile"
    fun launch(a:Activity,p:DevelopUgandaCameraPage) {
        val dest=DevelopUgandaModeProfiles.forPage(if(p==DevelopUgandaCameraPage.LIVE)DevelopUgandaCameraPage.MAIN else p).destination
        a.startActivity(Intent(a,dest).putExtra(EXTRA,p.name))
    }
    private fun previous(c:Context)=c.duSharedPreferences("du_photo_inspector",Context.MODE_PRIVATE)
    fun remember(c:Context,p:DevelopUgandaCameraPage,original:Uri,blend:Uri?,line:String) {
        previous(c).edit().putString("$p.uri",original.toString()).putString("$p.blend",blend?.toString())
            .putString("$p.info",line).apply()
        Contact54.append(c,p,original,blend,line)
        PhotoWidget.refresh(c)
    }
    fun info(c:Context,p:DevelopUgandaCameraPage)=previous(c).getString("$p.info",null)
    fun last(c:Context,p:DevelopUgandaCameraPage)=previous(c).getString("$p.uri",null)?.let(Uri::parse)
    private fun Activity.dpPhoto(value:Int)=(resources.displayMetrics.density*value+.5f).toInt()
    fun show(a:Activity,page:DevelopUgandaCameraPage,inside:Boolean=false,changed:()->Unit) {
        val skin=InterfaceSkin.active(a)
        val main=WorkflowSetup.column(a)
        var plan=PhotoPlan.read(a,page)
        val start=plan
        val priorEngine=PhotoSettings.read(a,page)
        var activeEngine=priorEngine
        val engine=WorkflowSetup.button(a,"","photo_engine"){}
        fun engineTitle(){
            activeEngine=PhotoSettings.read(a,page)
            engine.text="Photo engine    /    "+activeEngine.title+"    ·    "+PhotoSettings.looks[activeEngine.look]+if(activeEngine.raw)"   + DNG" else ""
        }
        engineTitle()
        val header=WorkflowSetup.title(a,"").apply {
            setTextColor(skin.accent);setTypeface(typeface,Typeface.BOLD)
            tag="photo_head";gravity=Gravity.CENTER;minHeight=a.dpPhoto(34)
        }
        val grid=StudioTileGrid(a,121,4)
        val switches=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
        val tip=WorkflowSetup.title(a,"").apply { setPadding(0,a.dpPhoto(8),0,a.dpPhoto(8)) }
        fun update() {
            if(activeEngine.enabled) {
                header.text=activeEngine.title+"   /   Full size   /   "+(if(activeEngine.raw)"RAW + JPEG" else "JPEG")
                tip.text="The selected engine takes priority. Choose a standard recipe below to return to normal capture."
                for(i in 0 until grid.childCount)grid.getChildAt(i).isSelected=false
                switches.visibility=View.GONE
                return
            }
            switches.visibility=View.VISIBLE
            val frames=if(plan.triple)"3 FRAMES" else "1 FRAME"
            header.text=frames+"    /    "+(if(plan.high)"HIGH RES" else "STANDARD")+"    /    JPEG"
            tip.text=PhotoPlan.notes[plan.recipe]
            for(i in 0 until grid.childCount)grid.getChildAt(i).isSelected=plan.recipe==i
        }
        fun save(next:PhotoPlan) {plan=next;plan.save(a,page);update();if(!inside)changed()}
        fun rebuild() {
            switches.removeAllViews()
            WorkflowSetup.toggleFor(a,switches,"Allow higher resolution","photo_high","Prepare",{plan.high}) {save(plan.copy(high=it))}
            WorkflowSetup.toggleFor(a,switches,"Wait for focus & exposure","photo_focus","Shoot",{plan.waitFocus}) {save(plan.copy(waitFocus=it))}
            WorkflowSetup.toggleFor(a,switches,"Skip photo overlays","photo_clean","Direct",{plan.clean}) {save(plan.copy(clean=it))}
        }
        for((i,label) in PhotoPlan.names.withIndex())grid.addView(WorkflowSetup.button(a,label,"photo_style_$i"){
            PhotoSettings().save(a,page);engineTitle()
            save(PhotoPlan.preset(i,plan.clean));rebuild()
        }.apply {minHeight=a.dpPhoto(50); studioMark(listOf("clarity","frame_check","spot","Shoot")[i%4],skin.stage(WorkflowSetup.stages[i%4]))})
        engine.setOnClickListener { PhotoControls.show(a,page){engineTitle();update();if(!inside)changed()} }
        main.addView(engine);main.addView(header);main.addView(grid);main.addView(tip);main.addView(switches)
        if(android.os.Build.VERSION.SDK_INT>=29)main.addView(WorkflowSetup.button(a,"Open Cinematic · Maximum JPEG","sensor100"){
            if(ModeFaces.session()==null)a.startActivity(Intent(a,Cinema94::class.java).putExtra("sensor100",true))
            else Toast.makeText(a,"Finish recording first",Toast.LENGTH_SHORT).show()
        })
        if(a is androidx.activity.ComponentActivity)main.addView(WorkflowSetup.button(a,"Photo studio   ·   Edit a copy","photo_studio32"){
            if(!Guidance95.busy(a))PhotoStudio32(a).show(null,last(a,page))
        })
        val history=previous(a)
        val uri=last(a,page)
        val blend=history.getString("$page.blend",null)?.let(Uri::parse)
        if(uri!=null) {
            main.addView(WorkflowSetup.button(a,"Inspect last photo at 1×","photo_review") {
                inspect(a,uri,blend,history.getString("$page.info",null).orEmpty())
            }.apply {minHeight=a.dpPhoto(48);studioMark("review",skin.accent)})
        }
        main.addView(WorkflowSetup.title(a,"Settings save as you tap. High resolution depends on the lens and may slow capture. Focus waits up to 850 ms while the camera is searching. Flash, RAW and other sequences use their own capture modes."))
        if(page==DevelopUgandaCameraPage.LIVE) main.addView(WorkflowSetup.title(a,"Live photos use the Main still camera with these settings. Streaming is separate.").apply {setTextColor(skin.accent)})
        main.addView(WorkflowSetup.button(a,"Restore previous settings","photo_restore") {priorEngine.save(a,page);engineTitle();save(start);rebuild()})
        rebuild();update()
        val dialog=WorkflowSetup.sheet(a,studioName(page)+"   /   Photo quality",main)
        if(inside)dialog.setOnDismissListener { if(start!=plan || activeEngine!=priorEngine)changed() }
        else dialog.getButton(-2).let { button->
            button.text="Done"
            val open=WorkflowSetup.button(a,"Open photo camera","photo_open"){dialog.dismiss();launch(a,page)}
            open.minHeight=a.dpPhoto(48);open.studioMark(page.name,skin.accent)
            main.addView(open,2)
        }
    }
    data class Sample(val image:Bitmap,val info:String)
    @Suppress("DEPRECATION")
    fun sample(c:Context,uri:Uri,side:Int):Sample {
        val resolver=c.contentResolver
        val exif=resolver.openInputStream(uri)!!.use {ExifInterface(it)}
        val decoder=resolver.openInputStream(uri)!!.use { requireNotNull(BitmapRegionDecoder.newInstance(it,false)) }
        val w=decoder.width;val h=decoder.height
        val size=minOf(w,h,side.coerceIn(64,1200))
        val x=(w-size)/2;val y=(h-size)/2
        val raw=try {requireNotNull(decoder.decodeRegion(Rect(x,y,x+size,y+size),BitmapFactory.Options()))}
            finally {decoder.recycle()}
        val rotation=Matrix().apply {
            if(exif.isFlipped)postScale(-1f,1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
        val img=Bitmap.createBitmap(raw,0,0,size,size,rotation,false)
        if(img!==raw)raw.recycle()
        val iso=exif.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,0)
        val time=exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME,0.0)
        val info=buildString {
            append(String.format(Locale.US,"%d × %d  ·  %.1f MP",w,h,w.toDouble()*h/1000000))
            if(iso>0)append("  ·  ISO $iso")
            if(time>0 && time<1)append("  ·  1/"+(1.0/time).roundToInt()+" s")
            if(time>=1)append("  ·  "+time+" s")
        }
        return Sample(img,info)
    }
    fun inspect(a:Activity,uri:Uri,blend:Uri?,summary:String) {
        val body=WorkflowSetup.column(a)
        val photo=ImageView(a).apply {scaleType=ImageView.ScaleType.CENTER;tag="photo_crop";setBackgroundColor(Color.BLACK)}
        val info=WorkflowSetup.title(a,"").apply {tag="photo_info";setTextColor(InterfaceSkin.active(a).accent)}
        body.addView(info)
        val pair=LinearLayout(a)
        val second=ImageView(a).apply {
            scaleType=ImageView.ScaleType.CENTER;tag="photo_side_crop";visibility=View.GONE
            setBackgroundColor(Color.BLACK)
        }
        pair.addView(photo,LinearLayout.LayoutParams(0,-1,1f))
        pair.addView(second,LinearLayout.LayoutParams(0,-1,1f).apply {leftMargin=a.dpPhoto(2)})
        body.addView(pair,LinearLayout.LayoutParams(-1,a.dpPhoto(226)))
        val choices=StudioTileGrid(a,107,2)
        if(blend!=null)body.addView(choices)
        body.addView(WorkflowSetup.title(a,"Centre crop   ·   One image pixel per screen pixel\n"+summary))
        val dlg=WorkflowSetup.sheet(a,"Inspect detail",body)
        var revision=0
        fun load(target:Uri,index:Int) {
            val id=++revision
            for(i in 0 until choices.childCount)choices.getChildAt(i).isSelected=i==index
            val both=index==2 && blend!=null
            second.visibility=if(both) View.VISIBLE else View.GONE
            second.setImageDrawable(null)
            info.text="Reading photo…";photo.setImageDrawable(null)
            photo.post {
                val side=minOf(if(both)pair.width/2 else pair.width,photo.height)
                Thread({
                    val s=runCatching {sample(a.applicationContext,target,side)}.getOrNull()
                    val right=if(both && blend!=null)runCatching {sample(a.applicationContext,blend,side)}.getOrNull() else null
                    a.runOnUiThread {
                        if(id==revision && dlg.isShowing && !a.isDestroyed) {
                            info.text=s?.info ?: "This photo is no longer available."
                            if(both) {
                                info.text=if(right!=null && s!=null)"Left · Original     /     Right · Processed" else "One photo is no longer available."
                                second.contentDescription="Processed centre crop"
                                right?.image?.let {it.density=a.resources.displayMetrics.densityDpi;second.setImageBitmap(it)}
                            }
                            photo.contentDescription=if(both)"Original centre crop" else info.text
                            s?.image?.let { it.density=a.resources.displayMetrics.densityDpi;photo.setImageBitmap(it) }
                        }else {s?.image?.recycle();right?.image?.recycle()}
                    }
                },"DU-photo-crop").start()
            }
        }
        if(blend!=null) {
            choices.addView(WorkflowSetup.button(a,"Original","photo_original") {load(uri,0)})
            choices.addView(WorkflowSetup.button(a,"Blend","photo_blend") {load(blend,1)})
            choices.addView(WorkflowSetup.button(a,"Side by side","photo_side") {load(uri,2)})
            choices.addView(WorkflowSetup.button(a,"Share pair","photo_share_pair") {
                val send=Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type="image/jpeg"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM,arrayListOf(uri,blend))
                    clipData=android.content.ClipData.newUri(a.contentResolver,"Original",uri).apply {
                        addItem(android.content.ClipData.Item(blend))
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {a.startActivity(Intent.createChooser(send,"Share original and processed photo"))}
                    .onFailure {Toast.makeText(a,"Cannot open sharing",Toast.LENGTH_SHORT).show()}
            })
        }
        load(uri,0)
    }
}
