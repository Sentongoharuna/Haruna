package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.graphics.*
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.speech.*
import android.view.*
import android.widget.*

/** Speech is always a user gesture. Never fall back to a network recogniser. */
internal class Ask88(private val a:Activity,private val field:EditText,
    private val show:(String)->Unit,private val heard:(String)->Unit):RecognitionListener{
    private var engine:SpeechRecognizer?=null
    private var closed=false
    fun begin(){
        if(closed)return
        if(engine!=null){stop();show("Voice stopped  ·  Type a question");return}
        if(IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE||
            IslandInCallService.active()!=null||a.getSystemService(AudioManager::class.java)?.mode!=AudioManager.MODE_NORMAL){
            show("Microphone in use  ·  Type during a call");return
        }
        if(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=0){
            show("Allow microphone access and tap Speak again")
            a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),8801);return
        }
        if(Build.VERSION.SDK_INT<31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(a)){
            show("Offline voice unavailable  ·  Type below");return
        }
        runCatching{
            val recogniser=SpeechRecognizer.createOnDeviceSpeechRecognizer(a)
            engine=recogniser;recogniser.setRecognitionListener(this)
            recogniser.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,a.duSharedPreferences("coach87",0).getString("lang89","en-US"))
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false))
            show("Listening on this phone  ·  Tap Speak to stop")
        }.onFailure{stop();show("Offline speech unavailable  ·  Type below")}
    }
    private fun stop(){val old=engine;engine=null;runCatching{old?.cancel();old?.destroy()}}
    fun releaseForLanguage89(){stop()}
    fun release(){closed=true;stop()}
    override fun onReadyForSpeech(p:Bundle?){}
    override fun onBeginningOfSpeech(){}
    override fun onRmsChanged(n:Float){}
    override fun onBufferReceived(b:ByteArray?){}
    override fun onEndOfSpeech(){if(engine!=null)show("Checking words on this phone…")}
    override fun onError(code:Int){
        if(closed||engine==null)return
        stop();show(when(code){
            12,13->"Install offline speech for this language or type below"
            6,7->"No words detected  ·  Try again or type"
            else->"Voice unavailable  ·  Try typing a question"
        })
    }
    override fun onResults(r:Bundle?){
        if(closed||engine==null)return
        val s=r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
        stop()
        if(s.isEmpty()){show("Try again or type below");return}
        // Editing is always allowed. Searches have no side effects outside the help panel.
        field.setText(s);field.setSelection(field.length());heard(s)
        show("On this phone  ·  Edit the words above if needed")
    }
    override fun onPartialResults(p:Bundle?){}
    override fun onEvent(event:Int,p:Bundle?){}
}

internal object Check88{
    fun details(a:Activity):String{
        fun access(k:String)=if(a.checkSelfPermission(k)==0)"allowed" else "blocked"
        val m=a.getSystemService(AudioManager::class.java)
        val call=IslandAppCallState
        val sound=when{
            m?.isMicrophoneMute==true->"muted in Android"
            call.muted->"muted in DU"
            else->"no mute reported"
        }
        val route=Pulse87.route(a)
        val power=a.getSystemService(PowerManager::class.java)
        val alerts=a.getSystemService(NotificationManager::class.java)
        val restricted=Build.VERSION.SDK_INT>=28 && a.getSystemService(android.app.ActivityManager::class.java)?.isBackgroundRestricted==true
        val battery=if(restricted)"Background activity restricted" else if(power?.isIgnoringBatteryOptimizations(a.packageName)==true)"unrestricted" else "managed by Android"
        val channel=if(Build.VERSION.SDK_INT>=26)alerts?.getNotificationChannel("du84.calls") else null
        val locked=when{
            alerts?.areNotificationsEnabled()!=true->"notifications blocked"
            Build.VERSION.SDK_INT>=34 && !alerts.canUseFullScreenIntent()->"full-screen access off"
            channel!=null && channel.importance<NotificationManager.IMPORTANCE_HIGH->"set Incoming DU calls to Alert and allow pop-ups"
            else->"test with the display off"
        }
        val reason=when{
            access(Manifest.permission.CAMERA)=="blocked"->"Allow the camera before sharing your picture."
            route=="Offline"||route=="Checking internet"->"Check internet access first."
            call.stage==IslandAppCallState.Stage.CONNECTING->"Waiting for the other phone or a media route."
            call.stage==IslandAppCallState.Stage.RINGING->"Waiting for an answer."
            Relay85.relayCount==0->"No dedicated relay reported. Try a different network if video fails."
            else->"Check that both people have enabled video."
        }
        val promotion=when{
            !Data76.settings(a,"live")->"off in Phone settings"
            Build.VERSION.SDK_INT<36->"managed by phone software"
            alerts?.canPostPromotedNotifications()!=true->"Android Live Updates off"
            else->{
                val showing=runCatching{alerts.activeNotifications.any{it.id==308 && (it.notification.flags and Notification.FLAG_PROMOTED_ONGOING)!=0}}.getOrDefault(false)
                if(showing)"ongoing call promoted by Android" else "allowed · phone decides placement"
            }
        }
        return listOf("Microphone   ·   "+access(Manifest.permission.RECORD_AUDIO)+"   /   "+sound,
            "Call output   ·   "+call.audioRoute,"Camera   ·   "+access(Manifest.permission.CAMERA),
            "Internet   ·   "+route,"DU alerts   ·   "+Pulse87.readiness(a),
            "Battery   ·   "+battery,"Lock screen   ·   "+locked,
            "Live calls   ·   "+promotion,
            "Last mailbox check   ·   "+Pulse87.last(a),
            "Listener   ·   "+if(Cloud84.listener)"running" else "inactive",
            "Android push   ·   "+if(Relay85.push)"registered" else "unconfirmed",
            "Dedicated relays   ·   "+Relay85.relayCount,"",reason).joinToString("\n")
    }
    fun open(a:Activity){
        val body=a.row76(true).apply{pad76(16,14);background=a.shape76(night76,line76,20)}
        val dialog=Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val head=a.row76()
        head.add76(GuideArt87(a,"network"),58,56)
        head.add76(a.type76("Call check",21,ice76,true),0,52,1f)
        head.add76(a.btn76("×"){dialog.dismiss()},44,44)
        body.add76(head)
        val text=a.type76(details(a),15,ice76).apply{maxLines=34;setLineSpacing(0f,1.26f);pad76(2,8)}
        body.add76(text)
        fun settings(alert:Boolean){
            val dst=if(alert&&Build.VERSION.SDK_INT>=26)Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE,a.packageName)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.packageName))
            runCatching{a.startActivity(dst)}.onFailure{a.info76("Android settings","Open the app details for DU Camera 94.3.")}
        }
        val shortcuts=a.row76()
        shortcuts.add76(a.btn76("Permissions"){settings(false)},0,48,1f,2)
        shortcuts.add76(a.btn76("Alerts"){settings(true)},0,48,1f,2)
        body.add76(shortcuts)
        if(Build.VERSION.SDK_INT>=36){
            body.add76(a.btn76("Live Updates and Samsung Now Bar"){
                runCatching{a.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,a.packageName))}.onFailure{settings(true)}
            },h=52)
        }else if(Build.MANUFACTURER.equals("samsung",true)){
            body.add76(a.btn76("Samsung Now Bar help"){
                a.info76("Live calls","In Settings, search for Now bar. Check Live notifications and DU call alerts. Available apps and placement depend on the One UI version.")
            },h=52)
        }
        if(Build.VERSION.SDK_INT>=26 && a.getSystemService(NotificationManager::class.java)?.getNotificationChannel("du84.calls")!=null){
            body.add76(a.btn76("Incoming DU calls · pop-up and sound"){
                runCatching{a.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,a.packageName).putExtra(Settings.EXTRA_CHANNEL_ID,"du84.calls"))}.onFailure{settings(true)}
            },h=48)
        }
        val limits=a.row76()
        limits.add76(a.btn76("Battery settings"){runCatching{a.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))}.onFailure{settings(false)}},0,48,1f,2)
        if(Build.VERSION.SDK_INT>=34)limits.add76(a.btn76("Lock screen"){
            runCatching{a.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+a.packageName)))}.onFailure{settings(true)}
        },0,48,1f,2)
        body.add76(limits)
        if(a.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==false){
            val nameKey=Cloud84.me+".showCaller91"
            val prefs=Pulse87.prefs(a)
            body.add76(android.widget.CheckBox(a).apply{
                this.text="Show caller name, number and photo while locked"
                setTextColor(ice76)
                isChecked=prefs.getBoolean(nameKey,false)
                setOnCheckedChangeListener{_,on->
                    if(a.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==false)
                        prefs.edit().putBoolean(nameKey,on).apply()
                }
            })
        }
        if(Build.MANUFACTURER.equals("Samsung",true)){
            body.add76(a.btn76("Samsung sleeping apps guide"){
                a.info76("Keep DU available","① Settings → Battery → Background usage limits. On some versions open Device care first.\n\n② Remove DU Camera 94.3 from Sleeping apps and Deep sleeping apps. Add it to Never sleeping apps if available.\n\n③ Apps → DU Camera 94.3 → Battery → Unrestricted. This may use more battery. Lock the phone and make a test call.")
            },h=48,m=2)
        }
        body.add76(a.btn76("Review before sharing"){
            val edit=EditText(a).apply{setText(details(a));minLines=5;maxLines=10;textSize=14f}
            AlertDialog.Builder(a).setTitle("Edit diagnostic report").setView(edit).setNegativeButton("Cancel",null)
                .setPositiveButton("Share…"){_,_->if(edit.text.isNotBlank())runCatching{
                    a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,edit.text.toString()),"Share call check"))
                }}.show()
        },h=48,m=2)
        val refresh=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                if(body.hasWindowFocus())text.text=details(a)
                body.postDelayed(this,1200L)
            }
        }
        dialog.setContentView(ScrollView(a).apply{addView(body)})
        dialog.window?.apply{addFlags(WindowManager.LayoutParams.FLAG_SECURE);setBackgroundDrawableResource(android.R.color.transparent)}
        dialog.setOnDismissListener{body.removeCallbacks(refresh)}
        dialog.show();dialog.window?.setLayout(minOf(a.dp76(488),(a.window.decorView.width*.95).toInt()),-2)
        refresh.run()
    }
}

/** A distinct, tappable legend on each production page. Six ticks track the current stage. */
internal class Stage88(private val a:Activity,private val stage:String):View(a){
    private val labels=listOf("Home","Prepare","Shoot","Direct","Review","Deliver")
    private val index=labels.indexOfFirst{stage.contains(it,true)}.coerceAtLeast(0)
    private val advice=listOf("Choose camera","Check light & storage","Focus & frame","Watch sound levels","Inspect the take","Share the original")[index]
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
    var checked89=""
        set(value){if(field!=value){field=value;invalidate()}}
    init{
        Cards17.tag(this,Slot17("stage/"+stage.lowercase(),advice,labels[index]))
        tag="stage88";isFocusable=true;contentDescription=advice+". Open "+stage+" coach"
        background=Island89.header(a)
        setOnLongClickListener{Coach87.open(a,stage,true);true}
        setOnClickListener{WorkflowTouch.action(it);Coach87.open(a,stage)}
    }
    override fun onDraw(c:Canvas){
        val k=resources.displayMetrics.density
        val w=width/k;val cy=height/k/2f
        if(cy<=0||w<=48)return
        c.save();c.scale(k,k);c.translate(0f,cy)
        fun pen(col:Int,sw:Float=0f):Paint{
            ink.style=if(sw==0f)Paint.Style.FILL else Paint.Style.STROKE
            ink.color=col;ink.strokeWidth=if(sw==0f)1f else sw
            return ink
        }
        c.save();c.translate(36f,0f)
        val f=minOf(cy/32,1f);c.scale(f,f)
        c.drawCircle(0f,0f,25f,pen(0xff061824.toInt()))
        c.drawCircle(0f,0f,25f,pen(line76,1f))
        c.drawArc(RectF(-25f,-25f,25f,25f),-90f,(index+1)*60f,false,pen(mint76,2f))
        when(index){
            0->{for(i in 0..5){c.rotate(60f);c.drawLine(-15f,-8f,6f,-8f,pen(sky76,2f))}
                c.drawCircle(0f,0f,4f,pen(mint76))}
            1->{for(i in 0..11){c.rotate(30f);c.drawLine(0f,12f,0f,17f,pen(warm76,2f))}
                c.drawCircle(0f,0f,8f,pen(warm76,2f))}
            2->{for(i in 0..3){c.rotate(90f);c.drawLine(6f,13f,13f,13f,pen(ice76,2f));c.drawLine(13f,6f,13f,13f,ink)}
                c.drawCircle(0f,0f,7f,pen(mint76,1.5f));c.drawCircle(0f,0f,2f,pen(ice76))}
            3->listOf(4f,8f,14f,6f,11f,16f,8f,3f).forEachIndexed{i,h->
                c.drawLine(i*4f-14,-h,i*4f-14,h,pen(if(h>14)warm76 else mint76,2.4f))}
            4->{c.drawRoundRect(-16f,-11f,16f,11f,4f,4f,pen(sky76,1.6f))
                c.drawPath(Path().apply{moveTo(-4f,-6f);lineTo(6f,0f);lineTo(-4f,6f);close()},pen(ice76))
                c.drawLine(-12f,15f,12f,15f,pen(line76,2f));c.drawCircle(4f,15f,2f,pen(mint76))}
            else->{c.drawPath(Path().apply{moveTo(-14f,5f);lineTo(-14f,13f);lineTo(14f,13f);lineTo(14f,5f)},pen(sky76,2f))
                c.drawLine(0f,7f,0f,-14f,pen(ice76,2f));for(d in listOf(-1,1))c.drawLine(0f,-14f,d*9f,-5f,ink)}
        }
        c.restore()
        ink.typeface=Typeface.create("sans-serif-medium",0)
        ink.textAlign=Paint.Align.LEFT
        val compact=cy<30f
        if(!compact){
            ink.textSize=10f
            val title="0"+(index+1)+"   /   "+labels[index].uppercase()
            c.drawText(if(w>316)title+"    "+checked89 else title,75f,-12f,pen(sky76))
        }
        ink.textSize=14f;ink.textSize*=((w-130)/ink.measureText(advice)).coerceIn(.5f,1f)
        c.drawText(advice,75f,if(compact)0f else 6f,pen(ice76))
        val dx=((w-131)/6).coerceIn(4f,32f)
        val y=if(compact)10f else 17f
        for(i in 0..5)c.drawLine(75f+i*dx,y,75f+(i+1)*dx-3f,y,pen(if(i==index)mint76 else if(i<index)sky76 else line76,2.5f))
        c.drawCircle(w-29f,0f,15f,pen(mint76,1.4f))
        ink.textAlign=Paint.Align.CENTER;ink.textSize=18f
        c.drawText("?",w-29f,6f,pen(mint76))
        c.restore()
    }
}

/** Walk to an existing touch target. Only its own click handler advances the lesson. */
internal object Walk88{
    private var focus=java.lang.ref.WeakReference<View>(null)
    private var lesson=""
    private var step=0
    private var outline:android.graphics.drawable.GradientDrawable?=null
    fun point(v:View,name:String,next:Int){
        clear()
        if(!v.isShown||v.width==0)return
        lesson=name;step=next;focus=java.lang.ref.WeakReference(v)
        val edge=android.graphics.drawable.GradientDrawable().apply{
            setColor(0);cornerRadius=v.context.dp76(10).toFloat()
            setStroke(v.context.dp76(2),mint76);setBounds(1,1,v.width-1,v.height-1)
        }
        outline=edge;v.overlay.add(edge)
        v.announceForAccessibility(v.contentDescription)
        v.postDelayed({if(outline===edge)clear()},10000)
    }
    private fun clear(){
        outline?.let{focus.get()?.overlay?.remove(it)}
        focus.clear();outline=null
    }
    fun done(v:View){
        if(focus.get()!==v)return
        v.context.duSharedPreferences("coach87",0).edit().putInt(lesson,step).apply()
        clear()
        Toast.makeText(v.context,"Step complete  ·  Tap ? to continue",Toast.LENGTH_SHORT).show()
    }
    // This overlay changes the apparent brightness only. No capture setting or file is touched.
    fun example(a:Activity){
        val root=a.window.decorView as? FrameLayout?:return
        val layer=FrameLayout(a).apply{isClickable=true;tag="tone88"}
        val shade=View(a)
        layer.addView(shade,FrameLayout.LayoutParams(-1,-1))
        val panel=a.row76(true).apply{pad76(14,12);background=a.shape76(night76,line76,18)}
        val note=a.type76("Light preview   /   Simulation only",15,ice76,true)
        panel.add76(note,h=36)
        val keys=a.row76()
        for((label,tint)in listOf("Darker" to 0x54000000,"Original" to 0,"Lighter" to 0x42ffffff)){
            keys.add76(a.btn76(label){shade.setBackgroundColor(tint);note.text=label+"   ·   Preview only"},0,48,1f,2)
        }
        panel.add76(keys)
        panel.add76(a.btn76("Close preview"){root.removeView(layer)},h=46)
        layer.addView(panel,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM).apply{setMargins(a.dp76(12),0,a.dp76(12),a.dp76(48))})
        layer.setOnClickListener{root.removeView(layer)}
        root.addView(layer,FrameLayout.LayoutParams(-1,-1))
        layer.postDelayed({root.removeView(layer)},18000)
    }
}
