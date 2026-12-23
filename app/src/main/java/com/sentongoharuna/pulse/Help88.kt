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
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-US")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false))
            show("Listening on this phone  ·  Tap Speak to stop")
        }.onFailure{stop();show("Offline speech unavailable  ·  Type below")}
    }
    private fun stop(){val old=engine;engine=null;runCatching{old?.cancel();old?.destroy()}}
    fun release(){closed=true;stop()}
    override fun onReadyForSpeech(p:Bundle?){}
    override fun onBeginningOfSpeech(){}
    override fun onRmsChanged(n:Float){}
    override fun onBufferReceived(b:ByteArray?){}
    override fun onEndOfSpeech(){if(engine!=null)show("Checking words on this phone…")}
    override fun onError(code:Int){
        if(closed||engine==null)return
        stop();show(when(code){
            12,13->"Install offline English speech or type below"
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
        val reason=when{
            access(Manifest.permission.CAMERA)=="blocked"->"Allow the camera before sharing your picture."
            route=="Offline"||route=="Checking internet"->"Check internet access first."
            call.stage==IslandAppCallState.Stage.CONNECTING->"Waiting for the other phone or a media route."
            call.stage==IslandAppCallState.Stage.RINGING->"Waiting for an answer."
            Relay85.relayCount==0->"No dedicated relay reported. Try a different network if video fails."
            else->"Check that both people have enabled video."
        }
        return listOf("Microphone   ·   "+access(Manifest.permission.RECORD_AUDIO)+"   /   "+sound,
            "Call output   ·   "+call.audioRoute,"Camera   ·   "+access(Manifest.permission.CAMERA),
            "Internet   ·   "+route,"DU alerts   ·   "+Pulse87.readiness(a),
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
            runCatching{a.startActivity(dst)}.onFailure{a.info76("Android settings","Open the app details for DU Camera 88.")}
        }
        val shortcuts=a.row76()
        shortcuts.add76(a.btn76("Permissions"){settings(false)},0,48,1f,2)
        shortcuts.add76(a.btn76("Alerts"){settings(true)},0,48,1f,2)
        body.add76(shortcuts)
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
    private val glyph=Mark82(listOf("open","tasks","inspect62","monitor","reports","files")[index],mint76)
    init{
        tag="stage88";isFocusable=true;contentDescription=advice+". Open "+stage+" coach"
        setBackgroundColor(night76)
        setOnLongClickListener{Coach87.open(a,stage,true);true}
        setOnClickListener{WorkflowTouch.action(it);Coach87.open(a,stage)}
    }
    override fun onDraw(c:Canvas){
        val k=resources.displayMetrics.density
        val w=width/k;val cy=height/k/2f
        c.save();c.scale(k,k)
        ink.style=Paint.Style.STROKE;ink.strokeWidth=1f;ink.color=line76
        c.drawRoundRect(1f,1f,w-1,cy*2-1,11f,11f,ink)
        glyph.setBounds(10,cy.toInt()-10,30,cy.toInt()+10);glyph.draw(c)
        ink.style=Paint.Style.FILL;ink.color=ice76;ink.textSize=13f;ink.typeface=Typeface.create("sans-serif-medium",0)
        ink.textSize*=((w-152f)/ink.measureText(advice)).coerceIn(.72f,1f)
        c.drawText(advice,38f,cy-(ink.descent()+ink.ascent())/2f,ink)
        val step=if(w<295)10f else 13f
        val start=w-36f-5*step
        for(i in 0..5){
            val x=start+i*step
            ink.color=if(i==index)mint76 else if(i<index)sky76 else line76
            c.drawCircle(x,cy,if(i==index)3.8f else 2.4f,ink)
            if(i==index){ink.style=Paint.Style.STROKE;c.drawCircle(x,cy,6f,ink);ink.style=Paint.Style.FILL}
        }
        ink.style=Paint.Style.STROKE;ink.color=mint76;c.drawCircle(w-15,cy,8f,ink)
        ink.style=Paint.Style.FILL;ink.textAlign=Paint.Align.CENTER;ink.textSize=12f
        c.drawText("?",w-15,cy-(ink.descent()+ink.ascent())/2,ink)
        ink.textAlign=Paint.Align.LEFT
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
