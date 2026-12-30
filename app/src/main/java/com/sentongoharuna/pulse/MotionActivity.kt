package com.sentongoharuna.pulse

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.*
import android.hardware.camera2.CameraCharacteristics as C
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.max

/** Isolated camera ownership for constrained sessions and capture-rate recording only. */
class MotionActivity:AppCompatActivity(),TextureView.SurfaceTextureListener{
    private val mode by lazy {ModeManager.explicit(this)?.takeIf {it.motion} ?:ShootMode.LAPSE}
    private val page by lazy {ModeManager.identity(this,DevelopUgandaCameraPage.MAIN)}
    private val prefs by lazy{WorkflowSetup.prefs(this)}
    private val key get()="motion4.$page.$mode."
    private val factor get()=prefs.getInt(key+"factor",4).takeIf {it in MotionFormats.factors} ?:4
    private val stabilise get()=prefs.getBoolean(key+"stable",true)
    private val cameraThread=HandlerThread("DU Motion")
    private lateinit var worker:Handler
    private var capture:MotionCapture?=null
    private var current:MotionFormat?=null
    private var lens:LensReport?=null
    private var resumed=false
    private var version=0
    private var taking=false
    private var stopping=false
    private lateinit var preview:TextureView
    private lateinit var label:TextView
    private lateinit var info:TextView
    private lateinit var shutter:Button
    private lateinit var review:Button
    private lateinit var wheel:ShootingDial
    private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()){
        if(it)open() else label.text="Camera permission is required. Tap to retry."
    }
    private fun dp(n:Int)=(n*resources.displayMetrics.density+.5f).toInt()
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        cameraThread.start();worker=Handler(cameraThread.looper)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val root=FrameLayout(this).apply {setBackgroundColor(0xff061523.toInt())}
        val bar=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_HORIZONTAL;background=null}
        val status=LinearLayout(this).apply {tag="is17_motion_bar";orientation=LinearLayout.VERTICAL;setBackgroundColor(0xe0091923.toInt())}
        preview=TextureView(this).apply {surfaceTextureListener=this@MotionActivity}
        fun textLine(initial:String)=TextView(this).apply {
            setTextColor(0xffb5f5e6.toInt());textSize=15f;text=initial
            gravity=Gravity.CENTER;setPadding(dp(7),dp(6),dp(7),dp(6))
            status.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        info=textLine(mode.title+"   /   "+DevelopUgandaModeProfiles.forPage(page).shortName)
        label=textLine("Reading the camera…").apply {
            tag="m4_motion_status"
            setOnClickListener {
                if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.CAMERA)
                else if(!taking && !stopping)restart()
            }
        }
        wheel=ShootingDial(this,null,{mode},{ModeManager.modes(this,page,lens?.id,mode)},{ m->
            ModeManager.switch(this,page,m,lens?.id,{taking || stopping},{release()})
        },{settings()},{taking || stopping})
        bar.addView(wheel,LinearLayout.LayoutParams(-1,-2))
        val keys=LinearLayout(this).apply {gravity=Gravity.CENTER}
        val close=WorkflowSetup.button(this,"Back","m4_return"){finish()}
        shutter=WorkflowSetup.button(this,"Record","m4_record"){
            val instance=capture ?:return@button
            if(!stopping){
                stopping=true;shutter.requires953("Wait for the camera to be ready or the previous take to finish saving.").isEnabled=false
                val stop=taking
                if(stop)IslandFeed.forHost(this).saving()
                worker.post{if(stop)instance.stop() else instance.start()}
            }
        }
        shutter.setTextColor(0xffff987d.toInt());shutter.requires953("Wait for the camera to be ready or the previous take to finish saving.").isEnabled=false
        review=WorkflowSetup.button(this,"Review","m4_motion_review"){VideoReport.show(this,page)}
        for(button in listOf(close,shutter,review))keys.addView(button,LinearLayout.LayoutParams(0,dp(58),1f))
        bar.addView(keys,LinearLayout.LayoutParams(-1,-2))
        bar.addView(DevelopUgandaCameraModeNavigator.create(this,page,::dp,{!taking && !stopping},{release()}))
        root.addView(preview,FrameLayout.LayoutParams(-1,-1))
        val upper57=Status57(this,status,label)
        root.addView(upper57,FrameLayout.LayoutParams(-1,-2,Gravity.TOP))
        root.addView(bar,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        ViewCompat.setOnApplyWindowInsetsListener(root){v,ins->
            val pad=ins.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(pad.left,pad.top,pad.right,pad.bottom);ins
        }
        setContentView(root)
        LiveIsland.install(this,page,root,bar,preview,{null},{taking || stopping}){mode}
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.CAMERA)
    }
    override fun onResume(){super.onResume();resumed=true;open()}
    override fun onPause(){resumed=false;release();super.onPause()}
    override fun onDestroy(){release();cameraThread.quitSafely();super.onDestroy()}
    private fun release(){
        version++
        val old=capture;capture=null
        if(old!=null)worker.post {old.close()}
        if(taking)recording(false)
        taking=false;stopping=false;shutter.requires953("Wait for the camera to be ready or the previous take to finish saving.").isEnabled=false
    }
    private fun restart(){release();open()}
    override fun onSurfaceTextureAvailable(t:SurfaceTexture,w:Int,h:Int){open()}
    override fun onSurfaceTextureDestroyed(t:SurfaceTexture):Boolean{
        release()
        if(!worker.post{t.release()})t.release()
        return false
    }
    override fun onSurfaceTextureSizeChanged(t:SurfaceTexture,w:Int,h:Int){transform()}
    override fun onSurfaceTextureUpdated(t:SurfaceTexture){}
    private fun rotation()=when(preview.display?.rotation){Surface.ROTATION_90->90;Surface.ROTATION_180->180;Surface.ROTATION_270->270;else->0}
    private fun transform(){
        val f=current ?:return
        val w=preview.width.toFloat();val h=preview.height.toFloat()
        if(w==0f || h==0f)return
        val turn=rotation()
        val landscapeSensor=(f.lens.characteristics?.get(C.SENSOR_ORIENTATION) ?:90)%180!=0
        val upright=landscapeSensor!=(turn%180!=0)
        val bw=(if(upright)f.size.height else f.size.width).toFloat()
        val bh=(if(upright)f.size.width else f.size.height).toFloat()
        val scale=max(w/bw,h/bh)
        val matrix=Matrix()
        matrix.postRotate(-turn.toFloat(),w/2,h/2)
        val swap=turn%180!=0
        matrix.postScale(scale*bw/(if(swap)h else w),scale*bh/(if(swap)w else h),w/2,h/2)
        preview.setTransform(matrix)
    }
    private fun recording(on:Boolean){
        PhotoWidget.recording(this,on)
        ModeFaces.recording(this,page,on)
    }
    private fun open(){
        if(!resumed || !preview.isAvailable || capture!=null || checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return
        val texture=preview.surfaceTexture ?:return
        val ticket=++version
        PhotoControls.probe(this){data->
            if(!resumed || ticket!=version)return@probe
            val wanted=prefs.getString(key+"lens",intent.getStringExtra(ModeManager.LENS))
            val found=data?.let{MotionFormats.defaultLens(it,mode,wanted)}
            if(found==null){
                label.text=mode.title+" unavailable on these lenses. Tap the dial to switch."
                rootStatus57(false,true);wheel.refresh();return@probe
            }
            lens=found
            val speed=factor
            val engine=MotionCapture(applicationContext,worker,mode,found,texture,rotation(),speed,stabilise,{msg,f,isReady->
                runOnUiThread {
                    if(ticket!=version || isDestroyed || !resumed)return@runOnUiThread
                    current=f
                    if(f!=null){
                        IslandFeed.forHost(this).also {feed->
                            feed.dimensions=f.size.toString()
                            feed.speed=if(mode==ShootMode.SLOW)f.rate.upper/30.0 else 1.0/speed
                            feed.targetBits=(f.bits*feed.speed).coerceAtMost(Int.MAX_VALUE.toDouble()).toInt()
                        }
                        val rate=if(mode==ShootMode.SLOW) String.format(java.util.Locale.US,"%.1f× slower",f.rate.upper/30.0) else "$speed× faster"
                        info.text=mode.title+"   /   "+rate+"\n"+f.summary+"   ·   ID "+found.id
                        transform()
                    }
                    val active=msg.startsWith("REC ")
                    if(active && !taking)IslandFeed.forHost(this).begin()
                    if(!active && taking && IslandFeed.forHost(this).recording)IslandFeed.forHost(this).video(null)
                    if(taking!=active)recording(active)
                    taking=active
                    stopping=false;label.text=msg
                    shutter.requires953("Wait for the camera to be ready or the previous take to finish saving.").isEnabled=isReady
                    shutter.text=if(active)"Stop" else "Record"
                    review.requires953("Finish recording before reviewing motion.").isEnabled=!active
                    rootStatus57(isReady && !active,!isReady && f==null && !active && !msg.contains("Opening",true))
                    if(isReady && !active)ModeManager.accepted(this,page,mode)
                }
            },{uri,detail->
                VideoReport.queue(applicationContext,page,uri,MotionFormats.playback,detail)
                runOnUiThread {if(ticket==version){
                    IslandFeed.forHost(this).video(uri)
                    Toast.makeText(this,"Saved  ·  "+mode.title,Toast.LENGTH_SHORT).show()
                }}
            },if(Studio41.on(this,page,73))Detail28.prefs(this,page).getInt("slow44",0) else 0,
                if(Studio41.on(this,page,74))Detail28.prefs(this,page).getInt("lapse44",0) else 0)
            capture=engine
            worker.post {engine.open()}
        }
    }
    private fun rootStatus57(ok:Boolean,failure:Boolean){
        window.decorView.findViewWithTag<Status57>("upper57")?.let{it.ready=ok;it.fault=failure}
    }
    private fun settings(){
        if(taking || stopping)return
        val root=WorkflowSetup.column(this)
        val cams=CameraDeviceProbe.latest?.lenses.orEmpty().filter {MotionFormats.available(it,mode)}
        root.addView(WorkflowSetup.button(this,"Mode settings and take checks","motion53"){Capture53.show(this,page,mode)})
        var changed=false
        root.addView(WorkflowSetup.title(this,if(mode==ShootMode.SLOW)"Uses the fastest fixed frame rate the lens and encoder accept. Playback is 30 fps without sound." else "The recorder skips frames while capturing. A 4× setting turns 40 seconds into about 10 seconds. Audio is off."))
        val tune44=Detail28.prefs(this,page)
        if(mode==ShootMode.SLOW && Studio41.on(this,page,73) || mode==ShootMode.LAPSE && Studio41.on(this,page,74)){
            val slow=mode==ShootMode.SLOW
            val key44=if(slow)"slow44" else "lapse44"
            for(choice in if(slow)listOf(0,120,240) else listOf(0,10,15,30)){
                val title=if(choice==0)"Device default" else if(slow)"Prefer $choice fps where supported" else "Stop after $choice s of playback"
                root.addView(WorkflowSetup.button(this,title,"select44_"+choice){
                    tune44.edit().putInt(key44,choice).apply();changed=true;Toast.makeText(this,title,Toast.LENGTH_SHORT).show()
                })
            }
        }
        if(mode==ShootMode.LAPSE){
            val estimate=WorkflowSetup.title(this,"")
            root.addView(estimate)
            fun updateEstimate(speed:Int){estimate.text="For a 15 second clip, film for "+speed*15/60+" min "+speed*15%60+" s at "+speed+"×"}
            updateEstimate(factor)
            val choices=StudioTileGrid(this,75,3)
            root.addView(choices)
            for(n in MotionFormats.factors)choices.addView(WorkflowSetup.button(this,"$n×","m4_speed_"+n){
                prefs.edit().putInt(key+"factor",n).apply();changed=true;updateEstimate(n)
                Toast.makeText(this,"Hyperlapse  ·  $n×",Toast.LENGTH_SHORT).show()
            })
            if(VideoEngine.supports(lens,3) || VideoEngine.supports(lens,2))WorkflowSetup.toggle(this,root,"Stabilise","m4_stable",{stabilise}){
                prefs.edit().putBoolean(key+"stable",it).apply();changed=true
            }
        }
        for(cam in cams)root.addView(WorkflowSetup.button(this,"Lens "+cam.id+if(mode==ShootMode.SLOW)"  ·  up to "+cam.topFast+" fps" else "","m4_lens_"+cam.id){
            prefs.edit().putString(key+"lens",cam.id).apply();changed=true
            Toast.makeText(this,"Lens "+cam.id,Toast.LENGTH_SHORT).show()
        })
        root.addView(WorkflowSetup.button(this,"Reset mode","m4_motion_reset"){
            prefs.edit().remove(key+"lens").remove(key+"factor").remove(key+"stable").apply();changed=true
        })
        WorkflowSetup.sheet(this,mode.title,root).setOnDismissListener{if(changed && !taking && !stopping)restart()}
    }
}
