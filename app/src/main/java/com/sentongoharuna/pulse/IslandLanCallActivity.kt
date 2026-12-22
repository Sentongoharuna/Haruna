package com.sentongoharuna.pulse

import android.Manifest
import com.sentongoharuna.du.Device75
import org.webrtc.PeerConnection
import android.app.Activity
import android.content.pm.PackageManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.media.AudioManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.media.Ringtone
import android.media.RingtoneManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnectionFactory
import java.net.URI
import android.app.AlertDialog
import android.os.Handler
import android.os.SystemClock
import android.view.View

/** Foreground LAN voice prototype. SIM calls and audio remain entirely separate. */
class IslandLanCallActivity : Activity() {
    private lateinit var host: EditText
    private lateinit var key: EditText
    private lateinit var account: EditText
    private lateinit var target: EditText
    private lateinit var displayName: EditText
    private lateinit var callPurpose: EditText
    private var selectedPhoto = ""
    private var ringtone: Ringtone? = null
    private val prefs by lazy{WorkflowSetup.prefs(this)}
    private val skin by lazy{IslandMusic21.skin(this)}
    private val main=Handler(android.os.Looper.getMainLooper())
    private lateinit var session75:DuSession75
    private lateinit var caption:TextView
    private lateinit var business:TextView
    private lateinit var notes:TextView
    private val phoneListener:()->Unit={
        if(IslandInCallService.active()!=null && session75.requested)session75.stop()
        refresh()
    }
    private lateinit var status:TextView
    private lateinit var setup:ScrollView
    private lateinit var call:LinearLayout
    private lateinit var controls:LinearLayout
    private lateinit var voice:TextView
    private lateinit var mute:TextView
    private lateinit var accept:TextView
    private lateinit var textMode:TextView
    private lateinit var transfer:TextView
    private lateinit var pairButton:TextView
    private lateinit var live:DuLiveText
    private var wifiOnly=true
    private var socket:WebSocketClient?=null
    private var connected=false
    private var registered=false
    private var mine=""
    private var factory:PeerConnectionFactory?=null
    private var source:AudioSource?=null
    private var mic:AudioTrack?=null
    private var link:DuRtcLeg?=null
    private var book=DuJournal("")
    private var pending:JSONObject?=null
    private val heldIce=mutableListOf<JSONObject>()
    private var muted=false
    private var systemMuted=false
    private var held=false
    private var textOnly=false
    private var audioReady=false
    private var wasOpen=false
    private var pair:DuRtcLeg?=null
    private var checkedHere=false
    private var checkedThere=false
    private var codeShown=false
    private val move by lazy{DuMove()}
    private var screening76=false
    private var priority76="Normal"
    private var urgent76=false
    private var round76=0
    private var reply76=false
    private var ready76=false
    private val dialog76=mutableListOf<String>()
    private lateinit var prompt76:TextView
    private lateinit var tabs76:View
    private fun clear76(){
        dialog76.clear();round76=0;reply76=false;ready76=false;urgent76=false
    }
    private fun screen76(){
        val leg=link ?:return
        if(!ready76 || !screening76 || active() || Call76.locked(this))return
        val incoming=pending!=null
        val number=DuDirectory.number(this,leg.handle).orEmpty()
        val group=if(number.isBlank())"Unknown" else IslandPhone67.get(this,"group",number).ifBlank{"Unknown"}
        val template=if(incoming)prefs.getString("d76.ask.$group","Why are you calling?").orEmpty() else ""
        val history=dialog76.joinToString("\n")
        if(incoming==reply76 || round76>=8){info76("Before answering",history.ifBlank{"Waiting for the other person"});return}
        val last=dialog76.lastOrNull().orEmpty()
        val round=round76
        edit76(if(incoming)"Ask before answering" else last,template,"Short message",180){body->
            if(leg!==link || !ready76 || active() || round!=round76 || body.isBlank() || (pending!=null)!=incoming)return@edit76
            if(relay(JSONObject().put("type","rtc").put("kind",if(incoming)"question" else "reply")
                .put("id",leg.id).put("to",leg.handle).put("body",body.trim()))){
                dialog76.add("You · "+body.trim());reply76=incoming;round76++;refresh()
            }else show("Question channel unavailable")
        }
    }
    private fun dp(n:Int)=px15(n)
    internal fun show(value:String)=runOnUiThread{status.text=value}
    internal fun active()=IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE && link!=null
    internal fun moving()=move.busy
    internal fun remote()=link?.handle.orEmpty()
    internal fun sendData(e:JSONObject)=link?.post(e.put("call",book.call))==true
    private fun action(title:String,fn:()->Unit)=TextView(this).apply{
        text=title;textSize=16f;gravity=Gravity.CENTER;minimumHeight=dp(48)
        setPadding(dp(6),dp(6),dp(6),dp(6))
        setTextColor(skin.accent);background=CameraLayout21.face(this@IslandLanCallActivity,false,skin.corners,skin)
        setOnClickListener{IslandPhone78.feedback(this);fn()}
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;background=plate15(skin.page,skin.border,skin.corners)
            setPadding(dp(10),dp(24),dp(10),dp(16))
        }
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root){v,insets->
            val edges=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                androidx.core.view.WindowInsetsCompat.Type.ime() or androidx.core.view.WindowInsetsCompat.Type.displayCutout())
            v.setPadding(edges.left+dp(8),edges.top+dp(5),edges.right+dp(8),edges.bottom+dp(5))
            insets
        }
        setContentView(root)
        status=TextView(this).apply{
            textSize=16f;setTextColor(skin.accent);minHeight=dp(40);maxLines=3
            gravity=Gravity.CENTER_VERTICAL;accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        root.addView(status)
        val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        setup=ScrollView(this).apply{addView(body)}
        root.addView(setup,LinearLayout.LayoutParams(-1,0,1f))
        fun field(label:String)=EditText(this).apply{
            hint=label;setSingleLine();setTextColor(skin.ink);setHintTextColor(skin.accent);textSize=16f
            body.addView(this,LinearLayout.LayoutParams(-1,dp(56)))
        }
        fun button(title:String,fn:()->Unit)=action(title,fn).also{body.addView(it,LinearLayout.LayoutParams(-1,-2))}
        body.addView(TextView(this).apply{
            text="DU  /  PRIVATE CALLS     76\nUse a separate Phone invitation for each device. Only enrol with a trusted operator on DU Call Server 3 Preview."
            setTextColor(skin.ink);textSize=15f
        })
        button("Guided setup"){guide()}.tag="du75_setup"
        key=field("Paste a private Phone invitation").apply{inputType=android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD;isSaveEnabled=false
            if(Build.VERSION.SDK_INT>=26)importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO}
        val saved=runCatching{Device75.parse(profile.getString("profile",""),"phone")}.getOrNull()
        host=field("Server · set by invitation").apply{isFocusable=false;setText(saved?.get(0).orEmpty())}
        account=field("My handle · set by invitation").apply{isFocusable=false;setText(saved?.get(1).orEmpty())}
        button("Scan phone invitation"){scan76(false){code->
            val value=code.rawValue.orEmpty()
            if(runCatching{Device75.parse(value,"phone")}.getOrNull()!=null)key.setText(value)
            else show("This is not a Phone invitation")
        }}
        button("Connect to server"){connect()}
        button("Disconnect"){disconnect()}
        target=field("Person to call · DU handle").apply{setText(intent.getStringExtra("target") ?: prefs.getString("phone.appCall.target",""))}
        button("Choose a contact"){startActivity(Intent(this,IslandContactsSearch68Activity::class.java))}
        val importance=button("Priority · Normal"){}
        importance.setOnClickListener{
            val choices=listOf("Normal","Important","Urgent")
            pick76("Recipient controls urgent alerts",choices){priority76=choices[it];importance.text="Priority · "+priority76}
        }
        button("Start voice call"){startCall()}
        textMode=button("Start with voice muted · Off"){textOnly=!textOnly;refresh()}
        pairButton=button("Pair my second device"){pairDevice()}
        button("Diagnostics"){diagnostics()}
        button("Privacy and deletion"){session75.privacy()}
        button("Prepare English captions · 41 MB"){
            if(isWifi())session75.speech.prepare(true) else show("Connect to Wi-Fi to download the model")
        }
        button("Translation · choose language"){session75.speech.languages()}
        button("Test microphone, speaker and network"){readiness()}
        displayName=field("Display name").apply{setText(prefs.getString("phone.appCall.displayName",""))}
        callPurpose=field("Call purpose · optional")
        button("Choose caller photo"){
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),711)
        }
        val network=button("Network · Wi-Fi only"){}
        network.setOnClickListener{wifiOnly=!wifiOnly;network.text=if(wifiOnly)"Network · Wi-Fi only" else "Network · Wi-Fi or mobile data"}
        call=LinearLayout(this)
        root.addView(call,LinearLayout.LayoutParams(-1,0,1f))
        controls=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        call.addView(controls)
        voice=TextView(this).apply{setTextColor(skin.ink);textSize=15f;gravity=Gravity.CENTER;maxLines=3}
        voice.setOnClickListener{diagnostics()}
        controls.addView(voice)
        var page76=0
        fun jump76(i:Int){
            if(!active())return
            page76=i
            when(i){
            0->{
                (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(voice.windowToken,0)
                currentFocus?.clearFocus()
                show("Call controls · "+IslandAppCallState.audioRoute)
            }
            1->live.focus76()
            2->if(active() && !moving() && liveChannel() && IslandInCallService.active()==null)session75.notes()
            3->info76("Participants","You · @"+mine+"\nCaller · @"+remote())
        }}
        tabs76=pages76(::jump76)
        var start76=0f
        voice.setOnTouchListener{_,e->
            when(e.actionMasked){
                android.view.MotionEvent.ACTION_DOWN->{start76=e.x;true}
                android.view.MotionEvent.ACTION_UP->{
                    val distance=e.x-start76
                    if(kotlin.math.abs(distance)>dp(48) && active())jump76((page76+if(distance<0)1 else 3)%4)
                    else voice.performClick()
                    true
                }
                else->true
            }
        }
        controls.addView(tabs76)
        prompt76=action(""){screen76()}.apply{maxLines=3;textSize=14f}
        controls.addView(prompt76)
        business=action(""){businessInfo()}.apply{maxLines=3;textSize=14f}
        controls.addView(business)
        fun row(vararg items:TextView){
            val r=LinearLayout(this)
            items.forEach{r.addView(it,LinearLayout.LayoutParams(0,-2,1f))}
            controls.addView(r)
        }
        accept=action("Answer"){IslandAppCallState.answer()}
        mute=action("Mute"){islandToggleMute()}
        val mode=action("Text only"){
            textOnly=!textOnly
            if(!textOnly && mic==null){textOnly=true;show("Microphone unavailable for this call")}
            applyMute()
        }.apply{tag="du74_mode"}
        row(accept,mute,mode,action("End"){islandEnd()})
        transfer=action("Move call"){if(move.busy)move.cancel() else move.request()}
        controls.addView(transfer)
        caption=action("Captions"){session75.captionButton()}.apply{tag="du75_captions"}
        notes=action("Notes"){session75.notes()}
        row(caption,notes,action("Privacy"){session75.privacy()})
        live=DuLiveText(this)
        session75=DuSession75(this,live)
        IslandInCallService.listeners.add(phoneListener)
        session75.speech.restore()
        call.addView(live.panel)
        arrange()
        IslandAppCallState.attach(this)
        show(if(saved==null)"Start with Guided setup" else "Connect with your saved device account")
        refresh()
        openPage(intent)
    }
    private fun openPage(i:Intent){
        if(i.getBooleanExtra("checkSecureInvites",false))connect(true)
        when(i.getStringExtra("page")){
            "setup"->if(link==null)guide() else diagnostics()
            "diagnostics"->diagnostics()
            "privacy"->session75.privacy()
        }
    }
    private fun arrange(current:android.content.res.Configuration=resources.configuration){
        val wide=current.screenWidthDp>=620 && current.screenHeightDp>=330
        call.orientation=if(wide)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        controls.layoutParams=if(wide)LinearLayout.LayoutParams(0,-1,0.43f) else LinearLayout.LayoutParams(-1,-2)
        live.panel.layoutParams=if(wide)LinearLayout.LayoutParams(0,-1,0.57f) else LinearLayout.LayoutParams(-1,0,1f)
    }
    override fun onConfigurationChanged(config:android.content.res.Configuration){super.onConfigurationChanged(config);arrange(config)}
    override fun onNewIntent(i:Intent){super.onNewIntent(i);openPage(i);if(link==null)i.getStringExtra("target")?.let{target.setText(it)}}
    override fun onBackPressed(){if(registered || link!=null)moveTaskToBack(true) else super.onBackPressed()}
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==712)live.result(if(resultCode==RESULT_OK)data?.data else null)
        if(requestCode==711 && resultCode==RESULT_OK && data?.data!=null) runCatching {
            val raw=contentResolver.openInputStream(data.data!!).use{BitmapFactory.decodeStream(it)}
                ?: error("Photo unreadable")
            val thumb=Bitmap.createScaledBitmap(raw,64,64,true)
            val output=ByteArrayOutputStream()
            thumb.compress(Bitmap.CompressFormat.JPEG,52,output)
            selectedPhoto=Base64.encodeToString(output.toByteArray(),Base64.NO_WRAP)
                .takeIf{it.length<8000} ?: ""
            show(if(selectedPhoto.isNotEmpty())"App-call photo ready" else "Choose a smaller photo")
        }.onFailure{show("Could not read that image")}
    }
    private fun isWifi(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val cap = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
    private fun readiness() {
        if(link!=null || IslandInCallService.active()!=null){show("Run the audio test outside a call");return}
        if(!permission()){requireMic();return}
        micTest=false;speakerTest=false
        val mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val speaker = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL) > 0
        val network = if (wifiOnly) isWifi() else
            (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).activeNetwork != null
        val server = connected && registered
        show("Server ${if(server) "ready" else "not paired"} · microphone ${if(mic) "checking" else "permission needed"} · speaker ${if(speaker) "tone playing" else "unavailable"} · network ${if(network) "ready" else "unavailable"}")
        if (speaker) runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70)
            if(tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180)){
                AlertDialog.Builder(this).setTitle("Did you hear the test tone?").setNegativeButton("No",null)
                    .setPositiveButton("Yes"){_,_->speakerTest=true}.show()
            }
            android.os.Handler(mainLooper).postDelayed({ tone.release() }, 250)
        }
        if (mic) Thread {
            var recorder: AudioRecord? = null
            try {
                val sampleRate = 16000
                val size = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(2048)
                recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, sampleRate,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
                if (recorder.state != AudioRecord.STATE_INITIALIZED) error("Microphone unavailable")
                recorder.startRecording()
                val buffer = ShortArray(size / 2)
                val read = recorder.read(buffer, 0, buffer.size,AudioRecord.READ_BLOCKING)
                val detected=read>0 && buffer.any{it.toInt()!=0}
                buffer.fill(0)
                runOnUiThread{micTest=detected}
                show("Server ${if(server) "ready" else "not paired"} · microphone ${if(detected) "capturing" else "blocked or silent"} · speaker tone sent · network ${if(network) "ready" else "unavailable"}")
            } catch (e: Exception) { show("Microphone capture blocked · check permission and other calls") }
            finally { runCatching { recorder?.stop() }; recorder?.release() }
        }.start()
    }
    private val profile by lazy{duSharedPreferences("du.private75",MODE_PRIVATE)}
    private var invited=""
    private var issuer=false
    private var wake=false
    private var count=0
    private var turn:JSONObject?=null
    private var micTest=false
    private var speakerTest=false
    private fun turnServers():List<PeerConnection.IceServer>{
        val t=turn ?:return emptyList()
        if(t.optLong("expires")<=System.currentTimeMillis()/1000 || !t.optString("url").startsWith("turns:"))return emptyList()
        return listOf(PeerConnection.IceServer.builder(t.getString("url")).setUsername(t.getString("name"))
            .setPassword(t.getString("password")).createIceServer())
    }
    private fun refreshTurn(e:JSONObject){
        turn=e.optJSONObject("turn")
        val current=socket
        if(turn!=null)main.postDelayed({if(registered && socket===current)relay(JSONObject().put("type","renew"))},480000)
    }
    internal fun liveChannel()=registered && link?.open==true && !held
    internal fun ownHandle()=mine
    internal fun noteChanged()=session75.noteChanged()
    private fun disconnect(){
        if(link!=null || move.busy)return
        val ws=socket;socket=null;ws?.close()
        registered=false;connected=false;turn=null;wake=false;count=0;issuer=false
        dropPair();DuDirectory.clear()
        key.text.clear();IslandAppCallState.update(IslandAppCallState.Stage.IDLE)
        show("Disconnected");refresh()
    }
    internal fun forgetServer(){
        if(link!=null || move.busy){show("Finish this call or move first");return}
        disconnect()
        profile.edit().remove("profile").apply()
        prefs.edit().remove("phone.appCall.handle").remove("phone.appCall.target")
            .remove("phone68.search").remove("phone68.recent").apply()
        target.text.clear();account.text.clear();host.text.clear();invited="";mine=""
        show("Connection details and local contact searches cleared")
    }
    private fun connect(savedOnly:Boolean=false){
        if(link!=null || move.busy || (savedOnly && (registered || socket!=null)))return
        val ticket=if(savedOnly)"" else key.text.toString().trim()
        val cfg=runCatching{Device75.parse(ticket.ifBlank{profile.getString("profile","").orEmpty()},"phone")}.getOrNull()
        if(cfg==null){show("Paste a Phone invitation from DU Call Server 3 Preview");return}
        if(wifiOnly && !isWifi()){show("Connect to Wi-Fi first");return}
        disconnect()
        mine=cfg[1];invited=cfg.take(4).joinToString("|")
        host.setText(cfg[0]);account.setText(mine)
        runCatching{
            val ws=object:WebSocketClient(URI("wss://"+cfg[0]+":8765/v2/call")){
                override fun onOpen(handshake:ServerHandshake?)=runOnUiThread{
                    if(this@IslandLanCallActivity.socket===this)connected=true
                }
                override fun onMessage(message:String?){
                    try{
                        val e=JSONObject(message ?:return)
                        if(e.optString("type")=="challenge"){
                            send(Device75.hello(cfg,e.getString("nonce"),Build.VERSION.SDK_INT>=26 && permission()).toString())
                            if(cfg.size==5)cfg[4]=""
                        }else runOnUiThread{
                            if(this@IslandLanCallActivity.socket===this)runCatching{handle(e)}.onFailure{show("Invalid call event")}
                        }
                    }catch(ex:Exception){close()}
                }
                override fun onClose(code:Int,reason:String?,remote:Boolean)=runOnUiThread{
                    if(this@IslandLanCallActivity.socket===this){
                        this@IslandLanCallActivity.socket=null
                        registered=false;connected=false;turn=null;wake=false;count=0;DuDirectory.clear()
                        session75.pause()
                        if(move.busy)move.cancel()
                        if(link!=null && !active())endCall(false)
                        if(link==null)IslandAppCallState.update(IslandAppCallState.Stage.IDLE)
                        show(if(active())"Server offline · direct call continues" else if(code==1008)"Check invitation or wait a minute" else "Offline · check server and invitation")
                        refresh()
                    }
                }
                override fun onError(ex:Exception?){if(this@IslandLanCallActivity.socket===this)show("Could not verify server or network")}
            }
            ws.setSocketFactory(Device75.pinned(cfg[3]))
            socket=ws;ws.connect();show("Verifying encrypted server…")
        }.onFailure{socket=null;show("Could not connect to the server")}
    }
    private fun sendStatus(){
        if(registered)relay(JSONObject().put("type","status").put("busy",link!=null || move.busy)
            .put("move",Build.VERSION.SDK_INT>=26 && permission()))
    }
    private var businessDetail=""
    private var purposeExpiry=0L
    private fun clearIdentity(){
        businessDetail="";purposeExpiry=0L;IslandAppCallState.identity("","",null)
        IslandAppCallState.purposeStatus=""
    }
    private fun verifyPurpose(e:JSONObject,who:String,id:String,image:Bitmap?){
        clearIdentity()
        val purpose=e.optString("purpose").take(160)
        IslandAppCallState.identity(e.optString("name"),purpose,image)
        if(purpose.isBlank())return
        val now=System.currentTimeMillis()
        val expires=e.optLong("expires")
        val signer=e.optString("issuer")
        val cache=duSharedPreferences("du75.replay",MODE_PRIVATE)
        val reason=DuBusiness75.reason(e.optString("issuerKey"),signer,e.optString("signature"),id,who,mine,
            expires,purpose,now,cache.contains(id))
        val editor=cache.edit()
        for((ref,time) in cache.all)if(time !is Long || time<=now)editor.remove(ref)
        if(reason.isEmpty()){
            editor.putLong(id,expires)
            purposeExpiry=expires
            main.postDelayed({if(book.call==id && purposeExpiry==expires){
                IslandAppCallState.purposeStatus="Unverified · expired";refresh()
            }},expires-now)
        }
        editor.apply()
        IslandAppCallState.purposeStatus=if(reason.isEmpty())"Verified context · @$signer" else "Unverified · $reason"
        val date=if(expires>0)java.text.DateFormat.getDateTimeInstance().format(java.util.Date(expires)) else "Missing"
        businessDetail="Purpose\n$purpose\n\nIssuer · "+signer.ifBlank{"No authorised issuer · @$who"}+"\nExpiry · $date"
    }
    private fun businessInfo(){
        val current=book
        AlertDialog.Builder(this).setTitle("Business purpose").setMessage(businessDetail+"\n"+IslandAppCallState.purposeStatus+
            "\n\nVerification covers the purpose signed by this server’s approved account. The name and photo are caller supplied. Reporting flags the caller to the server operator.")
            .setNegativeButton("Close",null).setPositiveButton("Report misleading"){_,_->
                if(current!==book || !registered || !relay(JSONObject().put("type","report").put("id",current.call)))show("Report unavailable")
            }.show()
    }
    private fun diagnostics(){
        val nm=requireNotNull(getSystemService(android.app.NotificationManager::class.java))
        val net=requireNotNull(getSystemService(ConnectivityManager::class.java))
        val audio=requireNotNull(getSystemService(AudioManager::class.java))
        val speech=session75.speech
        val report=listOf(
            "Microphone permission · "+if(permission())"granted" else "needed for voice",
            "Microphone samples · "+if(micTest)"detected" else "untested or silent",
            "Speaker tone · "+if(speakerTest)"heard" else "unconfirmed",
            "Audio outputs · "+audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).size,
            "Call notifications · "+if(nm.areNotificationsEnabled())"enabled" else "blocked",
            "Full-screen access · "+if(Build.VERSION.SDK_INT>=34 && !nm.canUseFullScreenIntent())"blocked" else "test on locked phone",
            "Network · "+when{isWifi()->"Wi-Fi";net.activeNetwork!=null->"other network";else->"offline"},
            "Pinned server · "+if(registered)"authenticated · $count devices" else "disconnected",
            "Invitation receiver · "+if(wake)"connected · test alert" else "offline",
            "TURN · "+if(turnServers().isEmpty())"no valid credential" else "credential valid · relay untested",
            "Telecom · "+if(IslandAppTelecomService.current?.registered75()==true)"registered for this call" else "no registered call",
            "Media packets · "+if(audioReady)"confirmed" else "unconfirmed",
            "Handoff · "+if(canMove())"ready" else "requires verified pair and active media",
            "English model · "+if(speech.ready)"loaded" else "unavailable",
            "Translation · "+when{speech.language.isBlank()->"off";speech.translating->speech.language+" tested";else->"unavailable offline"},
            "Purpose signing · "+if(registered && issuer)"enabled by operator" else "unavailable"
        ).joinToString("\n")
        AlertDialog.Builder(this).setTitle("Device diagnostics").setMessage(report).setPositiveButton("Close",null)
            .setNeutralButton("Refresh"){_,_->diagnostics()}.show()
    }
    private fun guide(){
        val steps=arrayOf("1   Allow notifications","2   Test microphone and speaker","3   Connect with phone invitation",
            "4   Download English captions · 41 MB","5   Select translation language","6   Pair another device","7   Check diagnostics",
            "8   Review privacy and retention")
        AlertDialog.Builder(this).setTitle("Set up private calls").setItems(steps){_,i->
            if(link!=null || move.busy)return@setItems
            when(i){
                0->if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),751) else
                    startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName))
                1->readiness()
                2->if(registered)diagnostics() else connect()
                3->if(isWifi())session75.speech.prepare(true) else show("Connect to Wi-Fi to download the English model")
                4->session75.speech.languages()
                5->if(registered && pair==null)pairDevice() else diagnostics()
                6->diagnostics()
                7->session75.privacy()
            }
        }.show()
    }
    private fun relay(e:JSONObject)=runCatching{val ws=socket ?: return@runCatching false
        if(!ws.isOpen)false else {ws.send(e.toString());true}}.getOrDefault(false)
    private fun permission()=checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
    private fun requireMic():Boolean{
        if(permission())return true
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),710)
        show("Allow the microphone, or choose text only");return false
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(code,permissions,grants)
        if(code==710){sendStatus();show(if(permission())"Microphone ready · tap again to continue" else "Choose text only to continue")}
    }
    private fun prepare(audio:Boolean):PeerConnectionFactory{
        val f=factory ?: run{
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(applicationContext).createInitializationOptions())
            val module=org.webrtc.audio.JavaAudioDeviceModule.builder(applicationContext)
                .setSamplesReadyCallback{sample->session75.speech.samples(sample)}.createAudioDeviceModule()
            try{PeerConnectionFactory.builder().setAudioDeviceModule(module).createPeerConnectionFactory().also{factory=it}}
            finally{module.release()}
        }
        if(audio && mic==null){
            source=f.createAudioSource(MediaConstraints())
            mic=f.createAudioTrack("du-mic",source).apply{setEnabled(false)}
        }
        return f
    }
    private fun make(id:String,who:String,mode:String,withAudio:Boolean):DuRtcLeg{
        val f=prepare(withAudio)
        return DuRtcLeg(id,who,f,if(withAudio)mic else null,{event->
            val out=event.put("type","rtc").put("to",who).put("id",id).put("mode",mode)
            if(mode=="call" && event.optString("kind")=="offer"){
                val purpose=callPurpose.text.toString().take(160)
                if(issuer && purpose.isNotBlank()){
                    val expiry=System.currentTimeMillis()+90000
                    runCatching{Device75.sign(Device75.purpose(id,mine,who,expiry,purpose))}.onSuccess{
                        out.put("expires",expiry).put("signature",it)
                    }.onFailure{show("Signing unavailable · purpose unverified")}
                }
                out.put("priority",priority76).put("questions",screening76)
                out.put("name",displayName.text.toString().take(80)).put("purpose",purpose)
                    .put("photo",selectedPhoto)
            }
            relay(out)
        },::data,::changed,::failed,turnServers())
    }
    private fun handle(e:JSONObject){
        when(e.optString("type")){
            "registered"->{
                if(e.optInt("protocol")!=75 || e.optString("account")!=mine){disconnect();show("Install DU Call Server 3 Preview");return}
                screening76=e.optBoolean("questions")
                profile.edit().putString("profile",invited).apply()
                prefs.edit().putString("phone.appCall.handle",mine).apply()
                key.text.clear();issuer=e.optBoolean("business");refreshTurn(e)
                registered=true;DuDirectory.online=true
                if(link==null)IslandAppCallState.update(IslandAppCallState.Stage.SERVER_PAIRED)
                show("Connected · @$mine");refresh()
            }
            "renew"->refreshTurn(e)
            "reported"->show("Purpose reported to server operator")
            "presence"->{
                count=e.optInt("devices");wake=e.optBoolean("wake");DuDirectory.push.clear()
                DuDirectory.available.clear();DuDirectory.busy.clear();DuDirectory.devices.clear()
                val list=e.getJSONArray("list")
                for(i in 0 until list.length()){
                    val item=list.getJSONObject(i)
                    val h=item.getString("handle")
                    if(item.optBoolean("busy"))DuDirectory.busy.add(h) else DuDirectory.available.add(h)
                    if(item.optBoolean("push"))DuDirectory.push.add(h)
                    if(item.optBoolean("move"))DuDirectory.devices.add(h)
                }
                DuDirectory.notifyChanges();refresh()
            }
            "unavailable"->{
                if(link!=null && !active() && pending==null)endCall(false)
                if(pair!=null && !paired())dropPair()
                show("Peer unavailable or invitation limit reached")
            }
            "rtc"->{
                val who=e.getString("from");val id=e.getString("id")
                if(!registered || id.length!=36 || who==mine)return
                val leg=listOfNotNull(link,pair,move.spare).firstOrNull{it.id==id && it.handle==who}
                val kind=e.optString("kind")
                if(kind=="question" || kind=="reply"){
                    if(leg==null || leg!==link || active() || !ready76 || !screening76 || round76>=8)return
                    val incoming=pending!=null
                    if((kind=="question")==incoming || incoming!=reply76)return
                    val value=e.optString("body").trim()
                    if(value.isBlank() || value.length>180)return
                    dialog76.add("@$who · $value");round76++;reply76=!incoming;refresh()
                    return
                }
                if(kind=="answer" && leg!=null && leg===link){clear76();refresh()}
                if(kind=="bye"){
                    if(leg!=null)failed(leg)
                    return
                }
                if(leg!=null){
                    if(kind=="ice" && leg===link && pending!=null){
                        if(heldIce.size<128)heldIce.add(e)
                    }else if(kind=="ice" || kind=="answer")leg.accept(e)
                    return
                }
                if(kind!="offer")return
                when(e.optString("mode")){
                    "pair"->if(link==null && pair==null && !move.busy && permission()){
                        pair=make(id,who,"pair",false).also{it.accept(e)}
                        pairingTimeout(id)
                    }
                    "call"->if(link==null && !move.busy){
                        book=DuJournal(id);live.bind(book);session75.bind(book)
                        clear76();ready76=screening76 && e.optBoolean("questions")
                        val linked=DuDirectory.number(this,who).orEmpty()
                        if(linked.isNotBlank()){
                            val until=Data76.get(this,linked,"blockUntil").toLongOrNull() ?:0
                            if(until>System.currentTimeMillis() && !IslandPhone67.flag(this,"allow",linked)){
                                Data76.event(this,linked,"Screen · DU temporary block");bye(id,who);clear76();return
                            }
                            val last=Data76.get(this,linked,"lastUrgent").toLongOrNull() ?:0
                            urgent76=e.optString("priority")=="Urgent" && Data76.get(this,linked,"urgent")=="on" && System.currentTimeMillis()-last>=600000
                            if(urgent76)Data76.put(this,linked,"lastUrgent",System.currentTimeMillis().toString())
                            Data76.event(this,linked,"Screen · DU "+if(urgent76)"urgent" else "incoming")
                        }
                        Call76.mark(this,"DU ringing")
                        pending=e
                        link=make(id,who,"call",false)
                        val image=runCatching{
                            val b=Base64.decode(e.optString("photo").take(8000),Base64.DEFAULT)
                            val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                            BitmapFactory.decodeByteArray(b,0,b.size,options)
                            if(options.outWidth in 1..128 && options.outHeight in 1..128)
                                BitmapFactory.decodeByteArray(b,0,b.size) else null
                        }.getOrNull()
                        verifyPurpose(e,who,id,image)
                        IslandAppCallState.update(IslandAppCallState.Stage.RINGING,who)
                        val tone=DuDirectory.number(this,who)?.let{IslandPhone67.get(this,"tone",it)}.orEmpty()
                        if(tone!="silent" && (!Data76.quiet(this) || urgent76 || (linked.isNotBlank() && Data76.get(this,linked,"office")=="on")))runCatching{
                            val uri=if(tone.isBlank())RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) else android.net.Uri.parse(tone)
                            ringtone=RingtoneManager.getRingtone(this,uri);ringtone?.play()
                        }
                        telecom(IslandAppTelecomService.START_INCOMING)
                        show((if(urgent76)"URGENT · " else if(e.optString("priority")=="Important")"Important · " else "")+"Incoming DU call · @$who");startTimeout(id);sendStatus();refresh()
                    }else bye(id,who)
                }
            }
        }
    }
    private fun bye(id:String,who:String){
        relay(JSONObject().put("type","rtc").put("kind","bye").put("id",id).put("to",who))
    }
    private fun startCall(){
        val who=target.text.toString().trim()
        if(who==pair?.handle){show("Choose someone other than your paired device");return}
        if(!registered || who !in DuDirectory.available || move.busy || link!=null){
            show("Connect both clients and select an available handle");return
        }
        if(!textOnly && !requireMic())return
        prefs.edit().putString("phone.appCall.target",who)
            .putString("phone.appCall.displayName",displayName.text.toString().take(80)).apply()
        book=DuJournal(newDuId());live.bind(book);session75.bind(book)
        runCatching{
            val outgoing=make(book.call,who,"call",!textOnly)
            clear76();ready76=screening76
            link=outgoing
            if(textOnly)outgoing.listenOnly()
            IslandAppCallState.update(IslandAppCallState.Stage.CONNECTING,who)
            applyMute();telecom(IslandAppTelecomService.START_OUTGOING)
            outgoing.offer()
            sendStatus();startTimeout(book.call)
            show("Calling @$who…")
        }.onFailure{endCall(false);show("Unable to start media")}
    }
    private fun startTimeout(id:String){
        main.postDelayed({if(link?.id==id && !active()){endCall(true);show("Call timed out")}},45000)
    }
    internal fun canAnswer()=pending!=null && link!=null && (textOnly || permission())
    internal fun answerNow():Boolean{
        val offer=pending ?:return false
        val current=link ?:return false
        if(!textOnly && !requireMic())return false
        return runCatching{
            if(!textOnly){prepare(true);current.addVoice(requireNotNull(mic))}
            clear76();pending=null;silenceRingtone();refresh()
            IslandAppCallState.update(IslandAppCallState.Stage.CONNECTING,current.handle)
            applyMute()
            current.accept(offer);heldIce.forEach(current::accept);heldIce.clear()
            show("Connecting…");true
        }.getOrElse{endCall(true);false}
    }
    private fun pairDevice(){
        if(pair!=null){dropPair();show("Second device unpaired");return}
        if(!registered || !requireMic())return
        val names=DuDirectory.devices.intersect(DuDirectory.available).sorted()
        if(names.isEmpty()){show("Open DU calls and allow microphone access on the second device");return}
        AlertDialog.Builder(this).setTitle("Choose your other device").setItems(names.toTypedArray()){_,i->
            if(link!=null || pair!=null)return@setItems
            val id=newDuId()
            pair=make(id,names[i],"pair",false).also{it.offer()}
            show("Pairing @"+names[i]);pairingTimeout(id)
        }.show()
    }
    private fun pairingTimeout(id:String){
        main.postDelayed({if(pair?.id==id && !paired()){dropPair();show("Pairing expired")}},45000)
    }
    private fun paired()=pair?.open==true && checkedHere && checkedThere
    private fun dropPair(){
        if(move.busy)move.cancel()
        val old=pair;pair=null
        checkedHere=false;checkedThere=false;codeShown=false
        old?.close();refresh()
    }
    private fun changed(leg:DuRtcLeg){
        if(leg===pair){
            if(leg.open && !codeShown){
                val code=leg.pairingCode()
                if(code.isBlank()){dropPair();return}
                codeShown=true
                AlertDialog.Builder(this).setTitle("Pair @"+leg.handle+"?")
                    .setMessage("Check both of your screens show $code. This device can receive the call, messages and private call note after you approve a move.")
                    .setPositiveButton("Codes match"){_,_->if(pair===leg){
                        checkedHere=leg.post(JSONObject().put("type","verified"));refresh()
                    }}.setNegativeButton("Reject"){_,_->if(pair===leg)dropPair()}
                    .setOnCancelListener{if(pair===leg)dropPair()}.show()
            }else if(codeShown && !leg.open)dropPair()
            return
        }
        if(leg===move.spare){move.check(leg);return}
        if(leg!==link)return
        if(leg.open && !wasOpen){
            wasOpen=true
            val fresh=!active()
            Call76.mark(this,"Connected")
            IslandAppCallState.update(IslandAppCallState.Stage.ACTIVE,leg.handle)
            leg.audible=!held
            if(fresh)IslandAppTelecomService.current?.mediaConnected()
            show("Connected · @"+leg.handle)
            session75.mute(IslandAppCallState.muted);live.retry();checkMedia(leg)
        }else if(!leg.open && wasOpen){
            wasOpen=false;audioReady=false;session75.pause();move.cancel()
            show("Reconnecting · undelivered messages kept")
            main.postDelayed({if(link===leg && !leg.open)failed(leg)},30000)
        }
        refresh()
    }
    private fun checkMedia(leg:DuRtcLeg){
        if(link!==leg || !leg.open || mic==null || !permission())return
        leg.checkAudio{ok->
            if(link===leg && leg.open){
                audioReady=ok;refresh()
                if(!ok)main.postDelayed({checkMedia(leg)},1200)
            }
        }
    }
    private fun failed(leg:DuRtcLeg){
        when(leg){
            pair->dropPair()
            move.spare->move.cancel()
            link->{endCall(false);show("Call ended")}
        }
    }
    private fun data(leg:DuRtcLeg,e:JSONObject){
        val type=e.optString("type")
        if(leg===pair && type=="verified"){checkedThere=true;refresh();return}
        if(type.startsWith("move_")){
            if(leg===link || (leg===pair && paired()) || leg===move.spare)move.event(leg,e)
            return
        }
        if(leg!==link || e.optString("call")!=book.call)return
        if(type=="end"){endCall(false);show("Peer ended the call")}
        else if(active() && type.startsWith("du75_"))session75.event(e)
        else if(active())live.event(e)
    }
    private fun canMove()=active() && pair?.handle!=remote() && !held && paired() && registered && audioReady && permission() &&
        pair?.handle.orEmpty() in DuDirectory.available && pair?.handle.orEmpty() in DuDirectory.devices &&
        remote() in DuDirectory.devices && book.unsent().isEmpty() && link?.open==true
    private fun refresh(){
        if(!::live.isInitialized || !::session75.isInitialized)return
        val eligible=active() && !moving() && liveChannel() && IslandInCallService.active()==null
        caption.visibility=if(eligible && session75.speech.ready)View.VISIBLE else View.GONE
        caption.text=if(session75.requested)"Stop captions" else "Captions"
        notes.visibility=if(eligible)View.VISIBLE else View.GONE
        business.visibility=if(businessDetail.isNotBlank())View.VISIBLE else View.GONE
        business.text=IslandAppCallState.purposeStatus+" · Details\n"+IslandAppCallState.callPurpose
        setup.visibility=if(link==null)View.VISIBLE else View.GONE
        call.visibility=if(link==null)View.GONE else View.VISIBLE
        textMode.text="Start with voice muted · "+if(textOnly)"On" else "Off"
        pairButton.text=if(paired())"Paired · @"+pair?.handle+" · Unpair" else if(pair!=null)"Cancel pairing" else "Pair my second device"
        pairButton.isEnabled=registered && !move.busy
        tabs76.visibility=if(eligible)View.VISIBLE else View.GONE
        prompt76.visibility=if(ready76 && screening76 && (pending!=null || round76>0))View.VISIBLE else View.GONE
        prompt76.text=listOfNotNull(dialog76.lastOrNull(),when{
            round76>=8->"Review exchange"
            pending!=null && !reply76->"Ask why before answering"
            pending==null && reply76->"Reply before connecting"
            else->"Waiting · review messages"
        }).joinToString("\n")
        accept.visibility=if(pending!=null)View.VISIBLE else View.GONE
        mute.visibility=if(pending==null)View.VISIBLE else View.GONE
        mute.text=if(muted)"Unmute" else "Mute"
        mute.isEnabled=!textOnly && !systemMuted && !held && !move.busy
        controls.findViewWithTag<TextView>("du74_mode")?.apply{
            text=if(textOnly)"Text only ✓" else "Text only"
            isEnabled=!move.busy && (pending!=null || mic!=null)
        }
        voice.text="Control · "+IslandAppCallState.controlDevice+"   /   Audio · "+IslandAppCallState.audioRoute
        if(Call76.warn(this) && pending!=null)voice.text="Recording · Answering may interrupt video"
        if(urgent76)voice.text="Urgent from trusted contact · "+voice.text
        transfer.visibility=if(move.busy || canMove())View.VISIBLE else View.GONE
        transfer.text=if(move.busy)"Cancel move · original call stays active" else "Move to @"+pair?.handle
        live.controls(when{
            pending!=null->"Answer to use live text"
            !active()->"Connecting…"
            move.busy->"Moving call · text paused"
            !wasOpen->"Reconnecting · messages queued"
            IslandAppCallState.muted->"Voice muted · text active"
            else->"Voice and live text active"
        },active() && !move.busy)
    }
    internal fun routeChanged(){refresh()}
    private fun applyMute(){
        val quiet=muted || systemMuted || textOnly || held
        mic?.setEnabled(!quiet && link!=null)
        link?.audible=!held
        IslandAppCallState.muted=quiet;session75.mute(quiet);refresh()
    }
    internal fun islandSystemMute(value:Boolean){
        if(value!=systemMuted)IslandAppCallState.controlDevice="Android Telecom"
        systemMuted=value;applyMute()
    }
    internal fun islandToggleMute()=runOnUiThread{
        if(systemMuted || textOnly || held){show("Check system mute, hold and text-only settings");return@runOnUiThread}
        muted=!muted;IslandAppCallState.controlDevice="Phone";applyMute()
    }
    internal fun hold(value:Boolean):Boolean{
        if(!active())return false
        if(value)session75.pause()
        held=value;IslandAppCallState.controlDevice="Android Telecom";applyMute();return true
    }
    private fun silenceRingtone(){runCatching{ringtone?.stop()};ringtone=null}
    internal fun islandSilence()=runOnUiThread{silenceRingtone();show("Ringtone silenced")}
    internal fun islandDecline()=islandEnd()
    internal fun islandEnd()=runOnUiThread{endCall(true);show("Call ended")}
    internal fun islandAnswer(){
        if(!canAnswer()){if(pending!=null)requireMic();return}
        val service=IslandAppTelecomService.current
        val id=link?.id
        if(Call76.warn(this) && !hasWindowFocus()){
            runCatching{startActivity(Intent(this,IslandLanCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))}
            return
        }
        Call76.answer(this){if(pending!=null && link?.id==id){if(service!=null)service.answerFromPhone() else answerNow()}}
    }
    private fun telecom(action:String){
        if(Build.VERSION.SDK_INT>=26)runCatching{
            startForegroundService(Intent(this,IslandAppTelecomService::class.java).setAction(action)
                .putExtra("peer",remote()).putExtra("session",book.call))
        }.onFailure{IslandAppCallState.diagnostic="Telecom unavailable"}
    }
    private fun releaseVoice(){
        mic?.dispose();mic=null;source?.dispose();source=null
    }
    private fun endCall(notify:Boolean){
        if(link!=null)Call76.mark(this,"DU call ended")
        clear76();Call76.level=0f
        session75.pause();clearIdentity()
        move.cancel()
        val old=link
        if(notify && old!=null){
            sendData(JSONObject().put("type","end"));bye(old.id,old.handle)
        }
        link=null;old?.close();releaseVoice();heldIce.clear();pending=null;silenceRingtone()
        muted=false;systemMuted=false;held=false;audioReady=false;wasOpen=false
        book=DuJournal("");live.bind(book);session75.bind(book)
        IslandAppCallState.update(if(registered)IslandAppCallState.Stage.SERVER_PAIRED else IslandAppCallState.Stage.IDLE)
        IslandAppTelecomService.current?.finish(false)
        sendStatus();refresh()
    }
    override fun onDestroy(){
        IslandInCallService.listeners.remove(phoneListener)
        IslandAppCallState.detach(this)
        endCall(true);dropPair()
        val ws=socket;socket=null;ws?.close()
        registered=false;connected=false;DuDirectory.clear()
        factory?.dispose();factory=null;session75.speech.close()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
    /** Control traffic runs on the existing call and verified device channels. The server
     * cannot initiate a transfer. The original peer remains in use throughout preparation. */
    private inner class DuMove {
        private var gate:DuMoveGate?=null
        private var role=""
        private var callId=""
        private var other=""
        private var copied:DuJournal?=null
        private var checking=false
        private var savedMute=false
        private var savedText=false
        private var readySent=false
        private var sentHistory=false
        private var committing=false
        private var prompt:AlertDialog?=null
        private var incomingCount=0
        var spare:DuRtcLeg?=null
            private set
        val busy get()=gate!=null
        private fun now()=SystemClock.elapsedRealtime()
        private fun packet(type:String)=JSONObject().put("type","move_"+type).put("tx",gate?.id).put("call",callId)
        private fun coordinator()=if(role=="target")pair else link
        private fun start(kind:String,id:String,call:String,handle:String){
            role=kind;callId=call;other=handle
            gate=DuMoveGate(id,now()+45000)
            session75.pause();live.capture();sendStatus();refresh()
            main.postDelayed({if(gate?.id==id)cancel()},45000)
        }
        fun request(){
            if(!canMove() || busy)return
            val device=pair ?:return
            val session=book
            AlertDialog.Builder(this@IslandLanCallActivity).setTitle("Move to @"+device.handle+"?")
                .setMessage("Send this call’s messages, draft and private note to your paired device. The original call continues until the new audio connects.")
                .setNegativeButton("Cancel",null).setPositiveButton("Request"){_,_->
                    if(book===session && pair===device && canMove() && !busy){
                        start("source",newDuId(),book.call,remote())
                        show("Waiting for @"+device.handle+" to accept")
                        if(!device.post(packet("request").put("peer",remote())))cancel()
                    }
                }.show()
        }
        private fun invite(from:DuRtcLeg,e:JSONObject){
            if(busy || !permission() || !registered)return
            val destination=e.optString("peer")
            val id=e.optString("tx");val session=e.optString("call")
            if(id.length!=36 || session.length!=36 || destination !in DuDirectory.devices)return
            val targetDevice=from===pair && paired() && link==null && destination!=from.handle
            val participant=from===link && active() && session==book.call && !held && audioReady && book.unsent().isEmpty()
            if(!targetDevice && !participant)return
            start(if(targetDevice)"target" else "peer",id,session,destination)
            show("Move requested by @"+from.handle)
            prompt=AlertDialog.Builder(this@IslandLanCallActivity)
                .setTitle(if(targetDevice)"Take call with @$destination?" else "Continue with @$destination?")
                .setMessage(if(targetDevice)"Receive the call, messages and note from your paired device." else
                    "Your caller wants to change device and move this conversation. Your private note stays here.")
                .setNegativeButton("Decline"){_,_->cancel()}.setOnCancelListener{cancel()}
                .setPositiveButton("Accept"){_,_->
                    if(gate?.id==id)runCatching{
                        val factory=prepare(true)
                        if(targetDevice)mic?.setEnabled(false)
                        val lane=DuRtcLeg(id,destination,factory,mic,{signal->
                            coordinator()?.post(packet("signal").put("rtc",signal))
                        },::data,::changed,::failed,turnServers())
                        spare=lane
                        if(!from.post(packet("accept")))cancel() else show("Checking audio · original call continues")
                    }.onFailure{cancel()}
                }.show()
        }
        fun check(leg:DuRtcLeg){
            val g=gate ?:return
            if(leg===spare && g.local && !leg.open){cancel();return}
            if(leg!==spare || !leg.open || checking || g.local)return
            checking=true
            leg.checkAudio{ok->
                if(gate===g && leg===spare){
                    checking=false
                    if(ok){
                        g.local=true
                        if(leg.post(packet("heard")))reportReady() else cancel()
                    }else main.postDelayed({check(leg)},400)
                }
            }
        }
        private fun reportReady(){
            val g=gate ?:return
            if(g.local && g.other && !readySent && spare?.open==true){
                readySent=coordinator()?.post(packet("ready"))==true
                if(!readySent)cancel()
            }
        }
        private fun history(){
            val g=gate ?:return
            if(!g.local || !g.other || sentHistory || role!="source")return
            sentHistory=true
            if(book.unsent().isNotEmpty()){cancel();return}
            val device=pair ?:return cancel()
            for(row in book.lines){
                if(!device.post(packet("row").put("id",row.id).put("body",row.body)
                        .put("received",row.state==DuDelivery.Received))){cancel();return}
            }
            if(!device.post(packet("copy").put("count",book.lines.size).put("note",book.note)
                    .put("draft",book.draft).put("quiet",IslandAppCallState.muted).put("textOnly",textOnly)))cancel()
        }
        fun event(from:DuRtcLeg,e:JSONObject){
            val type=e.optString("type").removePrefix("move_")
            if(type=="request"){invite(from,e);return}
            val g=gate ?:return
            if(e.optString("tx")!=g.id || e.optString("call")!=callId)return
            if(role=="source"){
                if(from!==link && from!==pair)return
                when(type){
                    "cancel"->cancel()
                    "accept"->if(from===pair){
                        if(link?.post(packet("request").put("peer",from.handle))!=true)cancel()
                    }else if(pair?.post(packet("start"))!=true)cancel()
                    "signal"->if((if(from===pair)link else pair)?.post(e)!=true)cancel()
                    "ready"->{if(from===pair)g.local=true else g.other=true;history()}
                    "copied"->if(from===pair && sentHistory){
                        g.copied=true
                        if(g.ready(g.id,now()) && link?.open==true && !committing){
                            committing=from.post(packet("commit"))
                            if(!committing)cancel()
                        }
                    }
                    "done"->if(from===pair && committing && g.ready(g.id,now())){
                        reset();endCall(false);show("Call moved to @"+from.handle)
                    }
                }
                return
            }
            if(from===spare){
                when(type){
                    "heard"->{g.other=true;reportReady()}
                    "activate"->if(role=="peer" && g.local && g.other && from.open){
                        g.copied=true
                        if(g.ready(g.id,now()) && from.post(packet("active")))adopt()
                    }
                    "active"->if(role=="target" && committing && from.open && g.ready(g.id,now())){
                        val done=packet("done")
                        adopt()
                        pair?.post(done)
                    }
                }
                return
            }
            if(from!==coordinator())return
            when(type){
                "cancel"->cancel()
                "start"->if(role=="target")spare?.offer()
                "signal"->spare?.accept(e.getJSONObject("rtc"))
                "row"->if(role=="target"){
                    val b=copied ?:DuJournal(callId).also{copied=it}
                    val id=e.getString("id");val body=e.getString("body")
                    if(e.getBoolean("received"))b.received(id,body) else b.restoreSent(id,body)
                    incomingCount++
                }
                "copy"->if(role=="target"){
                    if(e.optInt("count")!=incomingCount){cancel();return}
                    val b=copied ?:DuJournal(callId).also{copied=it}
                    b.note=e.optString("note");b.draft=e.optString("draft")
                    savedMute=e.optBoolean("quiet");savedText=e.optBoolean("textOnly")
                    g.copied=true
                    from.post(packet("copied"))
                }
                "commit"->if(role=="target"){
                    if(g.ready(g.id,now()) && spare?.open==true){
                        committing=spare?.post(packet("activate"))==true
                        if(!committing)cancel()
                    }else cancel()
                }
            }
        }
        private fun adopt(){
            val next=spare ?:return
            val targetDevice=role=="target"
            val previous=link
            if(targetDevice){
                book=copied ?:return
                textOnly=savedText;muted=savedMute && !textOnly
                live.bind(book);session75.bind(book)
            }
            clearIdentity();session75.bind(book)
            previous?.audible=false
            link=next;spare=null;wasOpen=true;audioReady=true
            next.audible=true
            IslandAppCallState.update(IslandAppCallState.Stage.ACTIVE,next.handle)
            IslandAppCallState.controlDevice=if(targetDevice)"Phone · transferred" else "Phone"
            reset();applyMute();sendStatus()
            previous?.close()
            if(targetDevice)telecom(IslandAppTelecomService.START_OUTGOING)
            else IslandAppTelecomService.current?.updatePeer(next.handle)
            show("Call continued · @"+next.handle)
        }
        private fun reset(){
            prompt?.dismiss();prompt=null
            gate=null;role="";copied=null;checking=false;readySent=false;sentHistory=false;incomingCount=0;committing=false
            val old=spare;spare=null;old?.close()
            sendStatus();refresh()
        }
        fun cancel(){
            val g=gate ?:return
            g.cancelled=true
            val stop=packet("cancel")
            if(role=="source"){pair?.post(stop);link?.post(stop)}else coordinator()?.post(stop)
            val release=role=="target"
            reset()
            if(release)releaseVoice()
            show(if(active())"Move cancelled · original call retained" else "Move cancelled")
        }
    }
}
