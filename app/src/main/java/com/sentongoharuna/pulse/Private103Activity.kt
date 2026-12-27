package com.sentongoharuna.pulse

import android.Manifest.permission.*
import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.biometrics.BiometricPrompt
import android.net.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.text.DateFormat

/** Independent capture destination. Never redirect DU public cameras into this session. */
class Private103Activity:ComponentActivity(){
    companion object{
        fun open(a:Activity){
            if((a is Cinema94&&a.rig.rolling)||ModeFaces.session()!=null){
                Toast.makeText(a,"Finish the current recording first",Toast.LENGTH_SHORT).show()
                return
            }
            a.startActivity(Intent(a,Private103Activity::class.java))
        }
    }
    private val prefs by lazy{duSharedPreferences("private103",MODE_PRIVATE)}
    private val handler=Handler(Looper.getMainLooper())
    private val main by lazy{ContextCompat.getMainExecutor(this)}
    private val paper=Color.rgb(234,244,255)
    private val steel=Color.rgb(156,183,208)
    private val mint=Color.rgb(108,238,210)
    private val accent get()=listOf(mint,0xffff987f.toInt(),0xffffc36f.toInt(),steel)[option("tone")]
    private val night get()=option("tone")!=0
    private val bg get()=if(night)Color.rgb(10,9,12) else Color.rgb(8,18,31)
    private val ink get()=if(night)accent else paper
    private val tones=listOf("Crystal","Night red","Amber","Low glare")
    private val intervals=listOf(30,60,180,300)
    private val interval get()=intervals[option("time")]
    private fun option(name:String)=prefs.getInt(name,0)
    private fun flag(name:String)=prefs.getBoolean(name,name in setOf("quiet","hide","local"))
    private fun flip(name:String)=prefs.edit().putBoolean(name,!flag(name)).apply()
    private fun yes(b:Boolean)=if(b)"On" else "Off"
    private fun perm(p:String)=checkSelfPermission(p)==0
    private fun bytes(n:Long)=android.text.format.Formatter.formatShortFileSize(this,n)
    private fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    private fun now()=SystemClock.elapsedRealtime()
    private var resumeUnlock:(()->Unit)?=null
    private var foreground=false
    private var touched=0L
    private var authAt=0L
    @Volatile private var generation=0
    @Volatile private var unlocked=false
    private var prompt:CancellationSignal?=null
    @Volatile private var session=0
    private var demo=false
    private var video=false
    private var mic=false
    private var front=false
    private var provider:ProcessCameraProvider?=null
    private var owned=listOf<UseCase>()
    private var photo:ImageCapture?=null
    private var movie:VideoCapture<Recorder>?=null
    private var take:Recording?=null
    private var guard=false
    private var finishingTake=false
    private var busyShot=false
    private var minimal=false
    private var current=""
    private var tip:TextView?=null
    private var highlight:TextView?=null
    private var player:VideoView?=null
    private var displayed:File?=null
    private var pendingImport:Uri?=null
    private var deliver:File?=null
    private var dialog:AlertDialog?=null
    private var notice=""
    private var island:TextView?=null
    private var cameraPanel:LinearLayout?=null
    private var shotButton:TextView?=null
    private var ready=false
    private val timer=object:Runnable{
        override fun run(){
            if(unlocked&&take==null&&!finishingTake&&(now()-touched>=interval*1000L||now()-authAt>540000))lock("Locked • Authenticate again to continue")
            handler.postDelayed(this,1000)
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        Cloud84.init(this)
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false)
        onBackPressedDispatcher.addCallback(this,object:androidx.activity.OnBackPressedCallback(true){
            override fun handleOnBackPressed(){navigateBack()}
        })
        dashboard()
        handler.post(timer)
    }
    override fun onUserInteraction(){super.onUserInteraction();touched=now()}
    override fun onResume(){super.onResume();foreground=true;val f=resumeUnlock;resumeUnlock=null;f?.invoke()}
    override fun onPause(){
        foreground=false
        if(unlocked||demo)lock("Locked when you left DU")
        super.onPause()
    }
    override fun onDestroy(){
        prompt?.cancel();prompt=null
        handler.removeCallbacks(timer)
        if(unlocked||demo)lock()
        super.onDestroy()
    }
    private fun navigateBack(){
        when{
            take!=null->confirmStop()
            current=="options"->dashboard()
            current=="item"||current=="server"->gallery()
            current=="dashboard"->finish()
            else->lock()
        }
    }
    private fun release(){
        session++
        dialog?.dismiss();dialog=null
        player?.stopPlayback();player=null
        displayed?.delete();displayed=null
        if(owned.isNotEmpty())provider?.unbind(*owned.toTypedArray())
        owned=emptyList();movie=null;photo=null;ready=false
        tip=null;highlight=null;island=null;cameraPanel=null;shotButton=null
        window.attributes=window.attributes.apply{screenBrightness=-1f}
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    private fun lock(message:String=""){
        generation++;unlocked=false;demo=false;Safe103.confidential=false
        take?.stop();take=null;guard=false
        notice=message
        dashboard()
        // Keep the window protected for the rest of this activity after a private session.
    }
    private fun unlock(route:String){
        if(prompt!=null||finishingTake||busyShot){say("Please wait for the current operation");return}
        if(Build.VERSION.SDK_INT<30||!getSystemService(KeyguardManager::class.java).isDeviceSecure){
            say("Set a device PIN or password on Android 11 or newer first");return
        }
        if(route=="camera"&&(!perm(CAMERA)||mic&&!perm(RECORD_AUDIO))){
            requestPermissions(if(mic)arrayOf(CAMERA,RECORD_AUDIO) else arrayOf(CAMERA),103);return
        }
        runCatching{
            Safe103.key()
            val token=CancellationSignal()
            prompt=token
            BiometricPrompt.Builder(this).setTitle("Unlock DU private camera")
                .setSubtitle("Private files need this installation and its screen lock")
                .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build().authenticate(token,main,object:BiometricPrompt.AuthenticationCallback(){
                    override fun onAuthenticationError(code:Int,msg:CharSequence){
                        if(prompt===token){prompt=null;say("Locked • "+msg)}
                    }
                    override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                        if(prompt!==token||isFinishing||isDestroyed)return
                        prompt=null
                        val approved=now()
                        fun enter(){
                        if(now()-approved>2500||isFinishing||isDestroyed){say("Unlock again");return}
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        generation++;unlocked=true;touched=now();authAt=touched
                        Safe103.confidential=flag("hide")
                        recover()
                        if(route=="camera")camera() else gallery()
                        }
                        if(foreground)enter() else resumeUnlock=::enter
                    }
                })
        }.onFailure{prompt=null;say("Cannot access the secure device key. Check your screen lock.")}
    }
    private fun surface(selected:Boolean=false,r:Int=17)=GradientDrawable().apply{
        cornerRadius=dp(r).toFloat()
        setColor(if(selected)(accent and 0xffffff) or 0x30000000 else if(night)0xe5141013.toInt() else 0xda122337.toInt())
        setStroke(dp(1).coerceAtLeast(1),if(selected)accent else if(night)0xff695452.toInt() else 0xff47627b.toInt())
    }
    private fun text(s:String,size:Int=14,col:Int=ink)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(col);setPadding(dp(6),dp(6),dp(6),dp(6))
        if(size>=21)setTypeface(null,Typeface.BOLD)
    }
    private fun button(s:String,id:String="",selected:Boolean=false,help:String="",action:()->Unit):TextView{
        val v=text(s,14,if(selected)accent else ink)
        v.apply{
            gravity=Gravity.CENTER;minHeight=dp(48);background=surface(selected)
            tag="private103."+id
            isSoundEffectsEnabled=!flag("quiet");isHapticFeedbackEnabled=!flag("quiet")
            isFocusable=true
            setOnClickListener{action()}
            if(help.isNotBlank())setOnLongClickListener{
                highlight?.background=surface(highlight?.isSelected==true)
                highlight=v;v.background=surface(true).also{it.setStroke(dp(2),0xffc8a2ff.toInt())}
                say(help);true
            }
            isSelected=selected
        }
        return v
    }
    private fun LinearLayout.put(v:View,h:Int=-2){
        addView(v,LinearLayout.LayoutParams(-1,h).apply{setMargins(dp(3),dp(4),dp(3),dp(4))})
    }
    private fun LinearLayout.row(vararg entries:View){
        val r=LinearLayout(context)
        val order=if(flag("left")&&current=="camera")entries.reversed() else entries.toList()
        for(v in order)r.addView(v,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(dp(3),0,dp(3),0)})
        put(r)
    }
    private fun LinearLayout.section(s:String)=put(text(s,12,accent))
    private fun say(s:String){tip?.visibility=View.VISIBLE;tip?.text=s}
    private fun page(id:String,title:String,sub:String):LinearLayout{
        release();current=id
        val frame=FrameLayout(this).apply{setBackgroundColor(bg);fitsSystemWindows=true}
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(12),dp(10),dp(12),dp(8))}
        frame.addView(root,FrameLayout.LayoutParams(minOf(dp(610),resources.displayMetrics.widthPixels),-1,Gravity.CENTER_HORIZONTAL))
        val heading=LinearLayout(this)
        heading.addView(text("DU    /    101.5      +      PRIVATE",12,accent),LinearLayout.LayoutParams(0,-2,1f).apply{gravity=Gravity.CENTER_VERTICAL})
        heading.addView(button(if(unlocked)"Lock" else "Back","back"){onBackOrLock()},dp(82),-2)
        root.put(heading)
        root.put(text(title,26))
        val scroll=ScrollView(this)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val body=LinearLayout(this).apply{orientation=1}
        scroll.addView(body)
        body.put(text(sub,14,if(night)accent else steel))
        tip=text(notice.ifBlank{if(unlocked)"Protected   •   Locks after $interval s idle" else "Hold a control for a quick guide."},13,accent)
        notice="";root.put(tip!!)
        setContentView(frame)
        return body
    }
    private fun onBackOrLock(){if(unlocked)lock() else navigateBack()}
    private fun network():String=runCatching{
        val cm=getSystemService(android.net.ConnectivityManager::class.java)
        val n=cm.getNetworkCapabilities(cm.activeNetwork)
        when{
            n==null->"Offline"
            n.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN"
            n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
            n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Mobile"
            else->"Connected"
        }
    }.getOrDefault("Unknown")
    private fun dashboard(){
        val local=flag("local")
        with(page("dashboard","Privacy dashboard","Vault locked   •   "+bytes(noBackupFilesDir.usableSpace)+" free\nNew private captures stay outside Gallery.")){
            put(button("Unlock private camera","camera",true,"Unlock with fingerprint, supported face or screen lock. Only this camera saves to the vault."){unlock("camera")})
            row(button("Private gallery","gallery",help="Review, import and share files after unlocking."){unlock("gallery")},
                button("Field settings","settings",help="Set brightness, hand, quiet mode and privacy timeout."){options()})
            section("ACCESS    /    DU PRIVATE")
            fun status(p:String)=if(perm(p))"allowed" else "ask"
            put(text("Camera   •   Off   /   "+status(CAMERA)+"\nMicrophone   •   Off   /   "+status(RECORD_AUDIO)+"\nNetwork   •   "+network()+"   /   "+if(local)"Vault offline" else "Manual transfers only"))
            row(button("Mic   ·   "+yes(mic),"mic",mic,"Audio is optional. Permission alone does not start the microphone."){
                mic=!mic;dashboard()
            },button("App permissions","permissions",help="Manage DU access in Android settings."){
                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))
            })
            section("DESTINATION    /    APP STORAGE")
            put(button("Local only   ·   "+yes(local),"local",local,"This controls vault transfers. Normal calls and messages keep their own connections."){
                if(local)confirm("Allow DU server transfers?","Only selected encrypted files can be uploaded. The server sees account, file sizes and transfer times. Restore needs this installation.","Allow"){flip("local");dashboard()}
                else{flip("local");dashboard()}
            })
            put(text(if(local)"Offline review and editing. DU calls and chat use separate network settings." else "DU server   •   "+if(Cloud84.me.isBlank())"Connect a DU account in Settings" else "Use Private gallery to manage copies",13,steel))
            put(button("Presentation   ·   Preview only","demo",help="Shows a live view with no project names, recent captures or recording."){
                if(!perm(CAMERA))requestPermissions(arrayOf(CAMERA),103) else{demo=true;Safe103.confidential=true;camera()}
            })
            put(text("Keep an independent copy before removing your screen lock, clearing data or uninstalling. Losing the device key also locks server copies.",13,steel))
        }
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<String>,results:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,results)
        if(requestCode==103){notice=if(results.isNotEmpty()&&results.all{it==0})"Ready • Choose your mode again" else "Check permissions or turn off Mic";dashboard()}
    }
    private fun options(){
        with(page("options","Field settings","Private camera only   •   Changes save on this phone")){
            fun toggle(name:String,label:String,help:String)=button(label+"   ·   "+yes(flag(name)),name,flag(name),help){flip(name);options()}
            section("OPERATION")
            row(toggle("quiet","Quiet","Mutes optional control sounds and haptics. System alerts remain."),toggle("minimal","Minimal","Hides secondary controls while keeping status and stop visible."))
            row(toggle("left","Left hand","Moves the capture control to the left side."),toggle("hide","Redact DU","Hide caller and message details in new DU alerts while using the vault."))
            put(button("Idle lock   ·   $interval seconds","timeout",help="Tap to cycle the timeout. Leaving locks immediately. Active capture stays visible."){
                prefs.edit().putInt("time",(option("time")+1)%intervals.size).apply();options()
            })
            section("VIEWFINDER    /    DISPLAY ONLY")
            put(button("Palette   ·   "+tones[option("tone")],"tone",true,"Tap for red, amber, low glare or crystal. Recorded colours stay unchanged."){
                prefs.edit().putInt("tone",(option("tone")+1)%tones.size).apply();options()
            })
            val label=text("",14)
            put(label)
            fun level(n:Int){label.text="Screen brightness   ·   "+if(n==0)"System" else "$n%"}
            level(option("level"))
            put(SeekBar(context).apply{
                max=100;progress=option("level")
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(b:SeekBar,v:Int,user:Boolean){level(v);prefs.edit().putInt("level",v).apply()}
                    override fun onStartTrackingTouch(b:SeekBar){}
                    override fun onStopTrackingTouch(b:SeekBar){}
                })
            },dp(48))
            row(button("Restore defaults","reset",help="Restore private settings and local-only mode. Files remain untouched."){prefs.edit().clear().apply();mic=false;options()},button("Done","done",true){dashboard()})
        }
    }
    private fun confirm(title:String,msg:String,ok:String,action:()->Unit){
        val stamp=session
        dialog=AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton(ok){_,_->if(stamp==session)action()}.setNegativeButton("Cancel",null).create().also{
            it.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE);it.show()
        }
    }
    private fun camera(){
        if(!demo&&!unlocked)return
        release();current="camera";minimal=flag("minimal")
        val stamp=session
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if(option("level")>0)window.attributes=window.attributes.apply{screenBrightness=option("level").coerceAtLeast(5)/100f}
        val root=FrameLayout(this).apply{setBackgroundColor(bg);fitsSystemWindows=true}
        val finder=PreviewView(this).apply{
            implementationMode=PreviewView.ImplementationMode.COMPATIBLE
            scaleType=PreviewView.ScaleType.FIT_CENTER
        }
        root.addView(finder,-1,-1)
        val badge=text("Opening camera…",14,accent).apply{
            gravity=Gravity.CENTER;background=surface(false,30);minHeight=dp(44);setPadding(dp(16),dp(5),dp(16),dp(5))
            tag="private103.island";isSoundEffectsEnabled=false
            setOnClickListener{say(if(demo)"Presentation cannot record or show private files." else "This camera seals captures after recording. Mic status is measured during video.")}
        }
        island=badge
        root.addView(badge,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.CENTER_HORIZONTAL).also{it.topMargin=dp(14)})
        val panel=LinearLayout(this).apply{orientation=1;setPadding(dp(8),0,dp(8),dp(12))}
        root.addView(panel,FrameLayout.LayoutParams(minOf(dp(510),resources.displayMetrics.widthPixels),-2,Gravity.BOTTOM or if(flag("left"))Gravity.LEFT else Gravity.RIGHT))
        cameraPanel=panel;setContentView(root);controls()
        val f=ProcessCameraProvider.getInstance(this)
        f.addListener({
            if(stamp!=session)return@addListener
            runCatching{
                val p=f.get();provider=p
                val selector=if(front)CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val preview=Preview.Builder().build().also{it.setSurfaceProvider(finder.surfaceProvider)}
                val capture=when{
                    demo->null
                    video->{
                        val order=QualitySelector.fromOrderedList(listOf(Quality.UHD,Quality.FHD,Quality.HD,Quality.SD))
                        VideoCapture.withOutput(Recorder.Builder().setQualitySelector(order).build()).also{movie=it}
                    }
                    else->ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setResolutionSelector(androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
                            .setResolutionStrategy(androidx.camera.core.resolutionselector.ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY).build())
                        .build().also{photo=it}
                }
                owned=listOfNotNull<UseCase>(preview,capture)
                p.bindToLifecycle(this,selector,*owned.toTypedArray())
                finder.previewStreamState.observe(this,object:androidx.lifecycle.Observer<PreviewView.StreamState>{
                    override fun onChanged(value:PreviewView.StreamState){
                        if(stamp!=session){finder.previewStreamState.removeObserver(this);return}
                        ready=value==PreviewView.StreamState.STREAMING
                        if(take==null&&!busyShot){badge.text=status();shotButton?.isEnabled=ready}
                    }
                })
            }.onFailure{badge.text="Camera unavailable   •   Switch lens or exit"}
        },main)
    }
    private fun status():String{
        val label=when{demo->"DEMO   /   Preview only";video->"PRIVATE   /   Video   •   "+if(mic)"Mic armed" else "Silent";else->"PRIVATE   /   Photo"}
        return if(!ready)"Opening camera…" else label+"   •   "+bytes(noBackupFilesDir.usableSpace)
    }
    private fun controls(){
        val panel=cameraPanel?:return
        val rolling=take!=null
        with(panel){
            removeAllViews()
            tip=text(when{demo->"Presentation   •   Capture disabled";guard->"Locked   •   Tap Stop, then confirm";rolling->"Keep DU open while recording";else->"Hold a control for Live Coach"},13,accent).apply{
                background=surface();gravity=Gravity.CENTER
            }
            if(!minimal||guard)put(tip!!) else {tip!!.visibility=View.GONE;put(tip!!)}
            if(!rolling&&!minimal&&!demo){
                row(button("Gallery","browse",help="Open protected copies. Long clips may take time to seal."){if(!busyShot)gallery()},
                    button(if(video)"Photo" else "Video","mode",help="Switch capture type before recording. Choose Mic on the dashboard."){if(!busyShot){video=!video;camera()}},
                    button("Flip","flip",help="Switch the front and rear camera."){if(!busyShot){front=!front;camera()}})
            }
            val action=button(when{demo->"Exit demo";rolling->"■   Stop";video->"●   Record";else->"●   Photo"},"capture",true,
                when{demo->"Returns to the locked dashboard.";rolling->"Stop seals this file in the vault. Confirm if locked.";else->"Capture to app storage. Wait until sealing finishes before closing DU."}){
                when{demo->lock();rolling->if(guard)confirmStop() else stop();else->capture()}
            }.apply{
                isEnabled=demo||rolling||ready
                if(!demo&&video){background=surface().also{it.setColor(0xffb9293a.toInt());it.setStroke(dp(2),paper)};setTextColor(Color.WHITE)}
            }
            shotButton=action
            val clean=button(if(minimal)"Show" else "Minimal","minimal",minimal,"Toggle compact controls without changing recording."){minimal=!minimal;controls()}
            when{
                demo->row(clean,button("Flip","flip",help="Try the other lens."){front=!front;camera()},action)
                rolling->row(button(if(guard)"Unlock" else "Lock","guard",guard,"Require confirmation to stop this take."){guard=!guard;controls()},action)
                else->row(button("Lock","lock",help="Close the private camera and require authentication."){lock()},clean,action)
            }
        }
    }
    private fun confirmStop(){
        if(take!=null)confirm("Stop recording?","The current take will be sealed in the private vault.","Stop"){stop()}
    }
    private fun stop(){
        if(!finishingTake){finishingTake=true;take?.stop();island?.text="Finalising take…"}
    }
    private fun capture(){
        if(!ready||busyShot||!unlocked||take!=null||finishingTake)return
        if(now()-authAt>=540000){lock("Unlock again before capture");return}
        if(noBackupFilesDir.usableSpace<128L*1024*1024){say("Free storage for capture and sealing");return}
        val stamp=session
        val kind=if(video)2 else 1
        val id=Safe103.id()
        val file=File(Safe103.dir(this,"inbox"),"$id.$kind")
        val ticket=runCatching{Safe103.prepare(Safe103.key(),id)}.getOrElse{lock("Unlock again to prepare encryption");return}
        Safe103.pending.add(id);busyShot=true
        fun finishCapture(ok:Boolean){
            busyShot=false;finishingTake=false;take=null;guard=false
            if(ok&&file.length()>0)seal(file,ticket,kind,stamp)
            else{file.delete();ticket.bytes.fill(0);Safe103.pending.remove(id)}
            if(stamp==session){
                touched=now();controls();island?.text=status()
                say(if(ok)"Sealing capture…" else "Capture failed. Check storage, camera and mic.")
            }
        }
        runCatching{
            val rotation=window.decorView.display.rotation
            if(kind==1){
                island?.text="Capturing photo…"
                val cap=requireNotNull(photo);cap.targetRotation=rotation
                cap.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(),main,object:ImageCapture.OnImageSavedCallback{
                    override fun onImageSaved(output:ImageCapture.OutputFileResults){finishCapture(true)}
                    override fun onError(exception:ImageCaptureException){finishCapture(false)}
                })
            }else{
                val cap=requireNotNull(movie);cap.targetRotation=rotation
                val max=(noBackupFilesDir.usableSpace-64L*1024*1024)/2
                var rec=cap.output.prepareRecording(this,FileOutputOptions.Builder(file).setFileSizeLimit(max).build())
                if(mic){check(perm(RECORD_AUDIO));rec=rec.withAudioEnabled()}
                var last=-1L
                island?.text="Starting recording…"
                take=rec.start(main){e->
                    if(e is VideoRecordEvent.Finalize){
                        finishCapture(!e.hasError()||e.error==VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED||e.error==VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE)
                    }else if(session==stamp&&!finishingTake){
                        val sec=e.recordingStats.recordedDurationNanos/1000000000
                        if(sec!=last){
                            last=sec
                            val audio=if(!mic)"Silent" else if(e.recordingStats.audioStats.audioState==AudioStats.AUDIO_STATE_ACTIVE)"Mic live" else "Mic inactive"
                            island?.text="● REC   %02d:%02d   •   %s   •   %s".format(java.util.Locale.ROOT,sec/60,sec%60,audio,bytes(noBackupFilesDir.usableSpace))
                        }
                    }
                }
                controls()
            }
        }.onFailure{finishCapture(false)}
    }
    private fun seal(file:File,ticket:Safe103.Ticket,kind:Int,stamp:Int){
        val id=file.nameWithoutExtension
        Safe103.queue.execute{
            val ok=runCatching{
                Safe103.seal(file,Safe103.file(this,id),ticket,kind)
                check(file.delete())
            }.isSuccess
            Safe103.pending.remove(id)
            main.execute{if(stamp==session)say(if(ok)"Sealed   •   Private gallery" else "Pending seal   •   Free space and unlock again")}
        }
    }
    private fun recover(){
        val stamp=generation
        Safe103.queue.execute{
            Safe103.dir(this,"inbox").listFiles()?.forEach{src->
                val kind=src.extension.toIntOrNull()?:return@forEach
                val id=src.nameWithoutExtension
                if(stamp!=generation||!Safe103.pending.add(id))return@forEach
                try{
                    val dst=Safe103.file(this,id)
                    if(!dst.exists()&&src.length()>0)Safe103.seal(src,dst,Safe103.prepare(Safe103.key(),id),kind)
                    src.delete()
                }catch(_:Exception){main.execute{if(stamp==generation)say("Unsealed file in app storage. Free space and unlock again.")}}
                finally{Safe103.pending.remove(id)}
            }
        }
    }
    private fun <T> work(label:String,error:String,run:(()->Boolean)->T,done:(T)->Unit){
        val stamp=generation;val screen=session
        if(!unlocked)return
        say(label)
        Safe103.queue.execute{
            val valid={unlocked&&stamp==generation&&screen==session}
            if(!valid())return@execute
            val result=runCatching{run(valid)}
            main.execute{
                if(valid())result.fold(done){say(error)}
                else (result.getOrNull() as? File)?.delete()
            }
        }
    }
    private fun gallery(){
        if(!unlocked)return
        val body=page("gallery","Private gallery","Only sealed files appear here. Select one to review.")
        with(body){
            row(button("Import","import",help="Copy a photo, MP4 or production file into DU. The source remains where it is."){
                if(pendingImport!=null)importFile() else{
                    confirm("Import a copy?","The original stays in its current location. Unlock Private gallery again after choosing a file.","Choose"){
                        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),104)
                    }
                }
            },button("Refresh","refresh",help="Check for recently sealed files."){gallery()})
            if(!flag("local"))put(button("DU server   ·   Manage copies","server",true,"Restore or delete encrypted copies for your primary account."){server()})
            section("ON THIS PHONE")
            work("Checking vault…","Open the vault again.",{
                Safe103.dir(this@Private103Activity,"sealed").listFiles().orEmpty().filter{it.extension=="du"}.sortedByDescending{it.lastModified()}
            }){files->
                say("Local   •   "+files.size+" sealed   /   "+Safe103.pending.size+" processing")
                if(files.isEmpty())put(text("No sealed files yet. Unlock the private camera or import a file."))
                val fmt=DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT)
                files.forEach{f->
                    put(button(fmt.format(java.util.Date(f.lastModified()))+"   •   "+bytes(f.length())+"   /   "+f.name.take(6),"entry",help="Open securely in DU. The short code identifies the matching server copy."){item(f)})
                }
                if(pendingImport!=null)importFile()
            }
        }
    }
    private fun importFile(){
        val uri=pendingImport?:return
        pendingImport=null
        work("Importing a private copy…","Import failed. Check space and access to the original.",{valid->
            val kind=when(contentResolver.getType(uri)){"image/jpeg"->1;"video/mp4"->2;else->3}
            val id=Safe103.id();val tmp=File(Safe103.dir(this,"display"),id)
            try{
                requireNotNull(contentResolver.openInputStream(uri)).use{input->
                    tmp.outputStream().use{out->
                        val b=ByteArray(65536)
                        while(true){
                            check(valid()&&tmp.usableSpace>tmp.length()+16*1024*1024)
                            val n=input.read(b);if(n<0)break;out.write(b,0,n)
                        }
                    }
                }
                check(valid())
                Safe103.seal(tmp,Safe103.file(this,id),Safe103.prepare(Safe103.key(),id),kind)
            }finally{tmp.delete()}
        }){gallery()}
    }
    private fun item(f:File){
        val body=page("item","Private file",f.name.take(6)+"    /    "+bytes(f.length())+"    /    Original protected")
        val tmp=File(Safe103.dir(this,"display"),Safe103.id())
        displayed=tmp
        body.put(button("Back to gallery","gallery"){gallery()})
        work("Authenticating file…","Cannot open. Check the installation key, storage and file integrity.",{valid->
            Safe103.open(f,f.nameWithoutExtension,Safe103.key(),tmp,valid)
        }){kind->
            say("Verified   •   Private copy")
            with(body){
                when(kind){
                    1->{
                        val image=ImageView(context).apply{adjustViewBounds=true}
                        put(image,dp(220))
                        work("Decoding…","Image preview unavailable",{Clean103.photo(tmp,1400)}){image.setImageBitmap(it);say("Photo   •   Local preview")}
                        put(button("Make monochrome copy","mono",help="Save a separate black and white JPEG up to 4096 px in the vault."){
                            work("Grading on device…","Could not save copy.",{valid->
                                val out=File(tmp.parentFile,Safe103.id()+".jpg")
                                try{
                                    Clean103.make(tmp,out,false,true)
                                    check(valid());val id=Safe103.id()
                                    Safe103.seal(out,Safe103.file(context,id),Safe103.prepare(Safe103.key(),id),1)
                                }finally{out.delete()}
                            }){gallery()}
                        })
                    }
                    2->{
                        val v=VideoView(context)
                        player=v;put(v,dp(225))
                        v.setOnErrorListener{_,_,_->say("Playback unavailable on this device");true}
                        v.setVideoPath(tmp.path)
                        row(button("Play / pause","play"){if(v.isPlaying)v.pause() else v.start()},button("Restart","restart"){v.seekTo(0);v.start()})
                    }
                    else->put(text("Production file   •   Binary original. Only export to a trusted destination."))
                }
                if(!flag("local"))put(button("Upload encrypted copy","upload",true,"Needs the primary DU account and this device key. Keep DU open."){upload(f)})
                section("CREATE A COPY")
                if(kind!=3){
                    var mark=false
                    val label=button("Watermark   ·   Off","watermark",help="Mark a copy DU PRIVATE. Video marking re-encodes in SDR."){}
                    label.setOnClickListener{mark=!mark;label.text="Watermark   ·   "+yes(mark)}
                    put(label)
                    put(text("Clean copies remove common tags. JPEG up to 4096 px. Share allows new opens for two minutes. Recipients can keep copies.",13,steel))
                    row(button("Clean export","clean"){prepareCopy(tmp,kind,mark,false)},button("Share   ·   2 min","share"){prepareCopy(tmp,kind,mark,true)})
                }
                put(button("Export original","raw"){confirm("Export original?","This makes an unencrypted copy with its existing metadata. Choose a trusted location.","Export"){prepareCopy(tmp,kind,false,false,true)}})
                put(button("Delete from phone","delete"){
                    confirm("Delete local file?","This cannot be undone. Any server copy remains encrypted.","Delete"){if(f.delete())gallery() else say("Could not delete")}
                })
            }
        }
    }
    private fun prepareCopy(src:File,kind:Int,mark:Boolean,share:Boolean,raw:Boolean=false){
        val suffix=listOf("","jpg","mp4","bin")[kind]
        work("Preparing copy on device…","Export unavailable. Check space or try without watermark.",{valid->
            val out=File(Safe103.dir(this,"out"),Safe103.id()+"."+suffix)
            try{
                if(raw)src.copyTo(out) else Clean103.make(src,out,mark)
                check(valid());out
            }catch(t:Throwable){out.delete();throw t}
        }){out->
            runCatching{
                if(share)startActivity(Intent.createChooser(PrivateShare103.send(this,out,120),"Share cleaned copy"))
                else{
                    deliver=out
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                        type=if(kind==3)"application/octet-stream" else PrivateShare103.mime(out)
                        addCategory(Intent.CATEGORY_OPENABLE);putExtra(Intent.EXTRA_TITLE,"DU-copy."+suffix)
                    },105)
                    handler.postDelayed({if(deliver===out){deliver=null;out.delete()}},120000)
                }
            }.onFailure{out.delete();deliver=null;say("No suitable destination available")}
        }
    }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        val uri=data?.data?.takeIf{resultCode==RESULT_OK&&it.scheme=="content"}
        if(requestCode==104){pendingImport=uri;if(uri!=null)say("Unlock Private gallery to import the selected file.")}
        if(requestCode==105){
            val out=deliver;deliver=null
            if(out==null){say("Copy expired. Export again.");return}
            if(uri==null){out.delete();return}
            Safe103.queue.execute{
                val result=runCatching{requireNotNull(contentResolver.openOutputStream(uri,"w")).use{d->out.inputStream().use{it.copyTo(d)}}}
                out.delete()
                main.execute{say(if(result.isSuccess)"Copy exported" else "Export failed. Check the destination.")}
            }
        }
    }
    private val serverError="Transfer incomplete. Check primary DU account, Wi-Fi, free space and key. Reopen server copies to retry."
    private fun backup(valid:()->Boolean)=Backup103(applicationContext){valid()&&!flag("local")}
    private fun upload(f:File){
        if(f.length()>512L*1024*1024){say("Exceeds 512 MiB encrypted file limit");return}
        confirm("Upload encrypted file?","Keep this screen open. Restore needs this installation. Deleting locally will not remove the server copy.","Upload"){
            work("Connecting to DU…",serverError,{valid->
                backup(valid).upload(f){n->main.execute{if(valid()){touched=now();say("Uploading   •   $n%")}}}
            }){say("DU server   •   Copy stored")}
        }
    }
    private fun server(){
        val body=page("server","DU server","24 slots   /   512 MiB per encrypted file\nOnly this installation can unlock its copies.")
        body.row(button("Gallery","gallery"){gallery()},button("Refresh","refresh"){server()})
        work("Checking DU storage…",serverError,{valid->backup(valid).list()}){copies->
            say("DU server   •   "+copies.size+" of 24 slots")
            with(body){
                if(copies.isEmpty())put(text("Open a local file and choose Upload encrypted copy."))
                for(c in copies){
                    val local=Safe103.file(context,c.id).exists()
                    section(c.id.take(6)+"    /    "+bytes(c.size)+"    /    "+when{!c.done->"Incomplete";local->"On phone";else->"Server only"})
                    if(!local&&c.done)put(button("Restore to phone","restore",true){
                        work("Restoring and checking integrity…",serverError,{valid->backup(valid).restore(c)}){gallery()}
                    })
                    if(!c.done&&local)put(button("Retry upload","retry"){upload(Safe103.file(context,c.id))})
                    put(button("Delete server copy","remove"){
                        confirm("Delete server copy?","Permanently remove this server copy only.","Delete"){
                            work("Deleting…",serverError,{valid->backup(valid).remove(c)}){server()}
                        }
                    })
                }
            }
        }
    }
}
