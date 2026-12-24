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

/** Private DU voice and live text through the companion server. SIM calls and audio remain entirely separate. */
class IslandLanCallActivity : Activity() {
    internal lateinit var planner80:Planner80
    internal fun layout80(){refresh();arrange()}
    internal fun prime80(){prepare(false)}
    private fun planning80()=::planner80.isInitialized && planner80.visible
    internal lateinit var meeting79:Meeting79
        private set
    private var generation79=false
    internal val groupPeers79=mutableSetOf<String>()
    private fun inGroup79()=::meeting79.isInitialized && meeting79.active
    internal fun canJoin79()=registered && generation79 && link==null && !move.busy && !inGroup79()
    internal fun groupRelay79(e:JSONObject)=registered && relay(e)
    internal fun groupMic79()=permission()
    internal fun groupTurn79()=turnServers()
    internal fun visible79()=visible78
    internal fun groupMedia79():Pair<PeerConnectionFactory,AudioTrack?>{
        check(link==null)
        return prepare(permission()) to mic
    }
    internal fun closeMedia79(){if(link==null)releaseVoice()}
    internal fun groupLine79(token:String,text:String):Boolean{
        if(!inGroup79())return false
        meeting79.spoken(token,text);return true
    }
    internal fun groupFailure79():Boolean{
        if(!inGroup79())return false
        meeting79.withdraw();return true
    }
    internal fun groupChanged79(on:Boolean){
        if(on){
            if(promote85.isNotEmpty()){
                val accounts=promote85;promote85=emptyList()
                main.postDelayed({if(inGroup79())accounts.forEach{meeting79.invite(it)}},700)
            }
            IslandAppCallState.identity("DU group call","",null)
            IslandAppCallState.update(IslandAppCallState.Stage.ACTIVE,"group")
            IslandAppCallState.muted=true
        }else IslandAppCallState.update(if(registered)IslandAppCallState.Stage.SERVER_PAIRED else IslandAppCallState.Stage.IDLE)
        sendStatus();refresh();arrange()
    }
    private val videoPeers78=mutableSetOf<String>()
    private lateinit var video78:Video78
    private var initial78:Boolean?=null
    private var keyboard78=false
    private var visible78=false
    internal fun pipAvailable78()=Build.VERSION.SDK_INT>=26 && packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    internal fun pip78()=Build.VERSION.SDK_INT>=26 && isInPictureInPictureMode
    private val media85 by lazy{duSharedPreferences("media85",0)}
    private fun floating78(){
        if(!pipAvailable78() || !video78.accepted || Build.VERSION.SDK_INT<26)return
        currentFocus?.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(call.windowToken,0)
        val shape=when(media85.getInt("ratio",0)){1->android.util.Rational(1,1);2->android.util.Rational(9,16);else->android.util.Rational(16,9)}
        val params=android.app.PictureInPictureParams.Builder().setAspectRatio(shape).apply{
            if(Build.VERSION.SDK_INT>=31)setSeamlessResizeEnabled(true)
        }.build()
        if(!runCatching{enterPictureInPictureMode(params)}.getOrDefault(false))show("Allow picture-in-picture in Android settings")
    }
    override fun onPictureInPictureModeChanged(inPip:Boolean,config:android.content.res.Configuration){
        super.onPictureInPictureModeChanged(inPip,config)
        if(::video78.isInitialized)arrange(config)
    }
    override fun onUserLeaveHint(){
        super.onUserLeaveHint()
        if(::video78.isInitialized && video78.accepted && profile.getBoolean("pip78",false) && !pip78())floating78()
    }
    override fun onStart(){
        super.onStart();visible78=true
        if(::meeting79.isInitialized)meeting79.resume80()
        if(::planner80.isInitialized)planner80.calendar82.sync()
        if(registered)groupRelay79(JSONObject().put("type","visible80").put("on",true))
        if(inGroup79())meeting79.foreground()
        if(::video78.isInitialized){video78.foreground();consumeWidget90()}
    }
    override fun onStop(){
        visible78=false
        hub85.stop();share86.stop()
        if(registered)groupRelay79(JSONObject().put("type","visible80").put("on",false))
        if(planning80())planner80.pause()
        if(inGroup79())meeting79.background()
        if(::video78.isInitialized)video78.background()
        super.onStop()
    }
    private fun direct78(){
        if(!registered){show("Connect to your DU server first");return}
        pick76("Start a video call",listOf("Share my camera after acceptance","Join with my camera off","Cancel")){i->
            if(i<2 && link==null)startCall(i==0)
        }
    }
    internal fun request78(share:Boolean){video78.request(share)}
    internal fun videoCount78()=video78.incoming.frames
    internal fun cameraCount78()=video78.preview.frames
    internal fun videoActive78()=video78.accepted
    private inner class Video78{
        val stage=VideoStage78(this@IslandLanCallActivity,::action78)
        val preview=Preview78{b->if(accepted && !pip78())camera?.let{stage.local(b,it.front)}}
        val incoming=Preview78{b->
            if(accepted){
                if(visible78 || pip78())stage.peer(b)
                if(island && !Call76.locked(this@IslandLanCallActivity))VideoTile78.publish(b)
            }
        }
        private val gate=VideoGate78()
        val accepted get()=gate.state==VideoGate78.Step.ACCEPTED
        val idle get()=gate.state==VideoGate78.Step.IDLE
        private var video:VideoLink78?=null
        fun coachVideo95()=video?.measurement.orEmpty()
        private var camera:VideoCamera78?=null
        private var island=false
        private var remoteCamera=false
        private var share=false
        private var front=true
        private var first=false
        private var q=1
        private var adaptive=profile.getBoolean("adaptive78",true)
        private var effect=profile.getInt("scene78",0).coerceIn(0,3)
        private var prompt:AlertDialog?=null
        private var waitingPermission=""
        private var message=""
        private val scenes=listOf("Scene","Blur","Lagoon","Sand")
        private fun eligible()=active() && liveChannel() && !moving() && IslandInCallService.active()==null
        private fun ready()=eligible() && visible78 && !Call76.locked(this@IslandLanCallActivity)
        private fun send(m:JSONObject,token:String=gate.token):Boolean{
            if(token.isEmpty())return false
            return sendData(m.put("type","du78").put("id",token))
        }
        private fun op(name:String)=send(JSONObject().put("op",name))
        private fun waitFor(token:String){
            main.postDelayed({if(gate.token==token && !accepted)stop("Video request expired")},30000)
        }
        fun request(withCamera:Boolean){
            if(!idle || !ready()){show("Return to your connected call to request video");return}
            if(remote() !in videoPeers78){show("Video needs Camera 92 or later online on both phones");return}
            val id=newDuId()
            if(!gate.request(id,true,SystemClock.elapsedRealtime()))return
            share=withCamera
            if(!op("ask")){stop("Could not send video request",false);return}
            waitFor(id);show("Waiting for @"+remote()+" to accept video");refresh()
        }
        fun event(e:JSONObject){
            val token=e.optString("id")
            val command=e.optString("op")
            if(command=="ask"){
                if(!eligible() || !idle || !gate.request(token,false,SystemClock.elapsedRealtime())){
                    if(token!=gate.token && token.length==36)send(JSONObject().put("op","decline"),token)
                    return
                }
                waitFor(token);show(person84(remote())+" wants video");refresh()
                if(ready())ask()
                return
            }
            if(token.isEmpty() || token!=gate.token)return
            when(command){
                "stop","decline"->stop(if(accepted)"Video stopped · call continues" else "Voice and text continue",false)
                "yes"->if(gate.accept(token,false,SystemClock.elapsedRealtime())){
                    if(eligible())begin(true) else stop("Video no longer available")
                }
                "camera"->if(gate.valid(token)){
                    remoteCamera=e.optBoolean("on")
                    incoming.display(remoteCamera && (visible78 || pip78() || island))
                    if(!remoteCamera)stage.clearPeer("Their camera is off")
                    else stage.clearPeer("Connecting video…")
                }
                "offer","answer","ice"->if(gate.valid(token))video?.event(e)
            }
        }
        fun ask(){
            if(gate.state!=VideoGate78.Step.INVITED || !ready() || prompt?.isShowing==true)return
            val id=gate.token
            prompt=AlertDialog.Builder(this@IslandLanCallActivity).setTitle("Video with "+person84(remote())+"?")
                .setMessage("Choose whether to share your camera. You can switch it off at any time.")
                .setPositiveButton("Share camera"){_,_->allow(id,true)}
                .setNeutralButton("Watch only"){_,_->allow(id,false)}
                .setNegativeButton("Stay on voice"){_,_->if(gate.token==id)stop("Voice and text continue")}
                .setOnCancelListener{if(gate.token==id)stop("Voice and text continue")}.show()
        }
        private fun allow(id:String,on:Boolean){
            if(!ready() || !gate.accept(id,true,SystemClock.elapsedRealtime())){stop("Video request expired");return}
            share=on
            if(!op("yes")){stop("Video unavailable");return}
            begin(false)
        }
        private fun begin(caller:Boolean){
            val id=gate.token
            island=false;front=true;first=false;q=if(adaptive)1 else media85.getInt("tier90",listOf(0,1,3,4)[media85.getInt("quality",1).coerceIn(0,3)]).coerceIn(0,4);message="Connecting video…"
            remoteCamera=false;incoming.display(false);stage.clearPeer("Their camera is off")
            runCatching{
                val link78=VideoLink78(requireNotNull(factory),turnServers(),caller,incoming,
                    {e->gate.valid(id) && send(e,id)},{
                        if(gate.valid(id)){first=true;message="";update()}
                    },{if(gate.valid(id))stop("Video interrupted · voice and text continue")},{level->
                        if(gate.valid(id) && adaptive && q!=level){
                            q=if(level>q)minOf(level,q+1)else level
                            video?.quality(q)
                        }
                        if(gate.valid(id))update()
                    })
                video=link78;link78.quality(q)
                if(caller)link78.offer()
                if(share && ready())startCamera() else share=false
                main.postDelayed({if(gate.valid(id) && !first)stop("Video timed out · voice and text continue")},24000)
                show("DU video   ·   "+person84(remote()))
                refresh()
            }.onFailure{stop("Cannot start video · voice and text continue")}
        }
        fun foreground(){
            if(accepted){incoming.display(remoteCamera);update()}
            else if(gate.state==VideoGate78.Step.INVITED)ask()
        }
        fun background(){
            if(!accepted)return
            if(camera!=null)pauseCamera("Camera paused in background")
            stage.clearPeer("Return to video")
            incoming.display(island && remoteCamera)
        }
        private var screen86:Share79?=null
        private var pending86=""
        private fun ask86(){
            if(screen86!=null){endScreen86();return}
            if(!accepted||!ready()||pending86.isNotEmpty())return
            val session=gate.token
            AlertDialog.Builder(this@IslandLanCallActivity).setTitle("Share your screen?")
                .setMessage("The camera pauses. The other person can see what you select, including any visible notifications. Use Stop sharing to finish.")
                .setNegativeButton("Cancel",null).setPositiveButton("Choose screen"){_,_->
                    if(accepted&&ready()&&gate.token==session){
                        pending86=session
                        runCatching{
                            startActivityForResult(getSystemService(android.media.projection.MediaProjectionManager::class.java).createScreenCaptureIntent(),8610)
                        }.onFailure{pending86="";show("Screen capture unavailable")}
                    }
                }.show()
        }
        fun consent86(data:Intent?){
            val token=pending86;pending86=""
            if(data==null||token.isEmpty())return
            main.post{
                if(!accepted||gate.token!=token||!ready()||pip78()||screen86!=null)return@post
                val leg=video?:return@post
                pauseCamera("Preparing screen…")
                val sc=Share79(applicationContext,data,leg){endScreen86()}
                screen86=sc
                runCatching{
                    sc.start()
                    send(JSONObject().put("op","camera").put("on",true))
                    message="Screen shared · camera paused";update()
                }.onFailure{endScreen86();show("Unable to start screen sharing")}
            }
        }
        private fun endScreen86(){
            val old=screen86?:return
            screen86=null;old.close();video?.quality(q)
            if(accepted)pauseCamera("Screen share stopped · camera off")
        }
        private fun startCamera(){
            if(screen86!=null){show("Stop screen sharing first");return}
            val v=video ?:return
            if(!ready() || !accepted || camera!=null || pip78())return
            if(Call76.warn(this@IslandLanCallActivity)){message="Finish recording before sharing the camera";update();return}
            if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
                waitingPermission=gate.token;requestPermissions(arrayOf(Manifest.permission.CAMERA),780);return
            }
            val session=gate.token
            message="Opening camera…"
            lateinit var c:VideoCamera78
            c=VideoCamera78(applicationContext,v,preview,{s->if(camera===c)pauseCamera(s)},{
                if(camera===c && gate.valid(session)){
                    front=c.front;message="";send(JSONObject().put("op","camera").put("on",true));update()
                }
            })
            camera=c;c.start(front,effect);update()
        }
        fun permissionResult(ok:Boolean){
            val id=waitingPermission;waitingPermission=""
            if(!gate.valid(id))return
            if(ok)startCamera() else {message="Camera permission denied · watching only";update()}
        }
        private fun pauseCamera(reason:String){
            val c=camera;camera=null;waitingPermission="";share=false
            c?.close();stage.hideSelf();message=reason
            if(accepted)send(JSONObject().put("op","camera").put("on",false))
            update()
        }
        private fun switchCamera(){
            if(camera==null){message="Turn the camera on first";update();return}
            val devices=runCatching{(getSystemService(CAMERA_SERVICE) as android.hardware.camera2.CameraManager).cameraIdList.size}.getOrDefault(0)
            if(devices<2){message="Only one camera available";update();return}
            pauseCamera("");front=!front;startCamera()
        }
        fun stop(reason:String="",notify:Boolean=true){
            initial78=null;pending86="";screen86?.close();screen86=null
            if(idle)return
            if(notify)op(if(gate.state==VideoGate78.Step.INVITED)"decline" else "stop")
            gate.clear();prompt?.dismiss();prompt=null;island=false;waitingPermission=""
            camera?.close();camera=null;share=false
            incoming.display(false);preview.display(false)
            video?.close();video=null
            stage.hideSelf();stage.clearPeer("Video stopped")
            first=false;message=""
            if(reason.isNotEmpty())show(reason)
            if(pip78() && !isFinishing)moveTaskToBack(true)
            refresh()
        }
        fun check(){
            if(!idle && !eligible()){stop("Video paused · reconnect to request again");return}
            if(accepted)update()
        }
        fun entry(){
            when(gate.state){
                VideoGate78.Step.INVITED->ask()
                VideoGate78.Step.ASKING->stop("Video invitation cancelled")
                VideoGate78.Step.ACCEPTED->stop("Voice and text continue")
                VideoGate78.Step.IDLE->pick76("Request video with "+person84(remote()),listOf("Share camera when accepted","Request video with my camera off","Cancel")){i->
                    if(i<2)request(i==0)
                }
            }
        }
        fun label()=when(gate.state){
            VideoGate78.Step.ASKING->"Cancel video request"
            VideoGate78.Step.INVITED->"Review video request"
            else->"Video"
        }
        fun update(){
            if(!accepted)return
            val label=(if(adaptive)"Auto" else "Limit "+listOf("180p","360p","540p","720p","1080p")[q])+
                "\n"+video?.measurement.orEmpty().ifBlank{"Measuring…"}
            stage.sharing86(screen86!=null)
            stage.update(camera!=null,IslandAppCallState.muted,island,scenes[effect],label,
                message.ifBlank{if(camera==null)"Your camera is off" else ""},session75.requested)
        }
        private fun quality(){
            pick76("Video quality limit",listOf("Automatic · network conditions","Data saver · 180p","Economy · 360p","Standard · 540p","HD · 720p","Maximum · up to 1080p")){i->
                adaptive=i==0;q=if(adaptive)1 else i-1
                profile.edit().putBoolean("adaptive78",adaptive).apply()
                media85.edit().putInt("tier90",q).apply()
                if(camera!=null)selectScene(effect)
                video?.quality(q);update()
            }
        }
        private fun selectScene(i:Int){
            val running=camera!=null
            if(running)pauseCamera("")
            effect=i;profile.edit().putInt("scene78",i).apply()
            if(running)startCamera() else {message="Scene saved · camera off";update()}
        }
        private fun more(){
            val auto=profile.getBoolean("pip78",false)
            pick76("Video controls",listOf("Video quality","Translation language","Private notes","Privacy and deletion",
                "Audio and network checks","Float on Home · "+if(auto)"On" else "Off","Reset video settings","Floating window shape","Lift shadows  ·  "+if(media85.getBoolean("lift",false))"On" else "Off",
                "Backlit portrait · "+if(media85.getBoolean("back93",false))"On" else "Off",
                "Walking stabilisation · "+if(media85.getBoolean("walk93",false))"On" else "Off",
                "Effects · request 30 fps next start · "+if(media85.getBoolean("fastEffects93",false))"On" else "Off")){i->
                when(i){
                    0->quality()
                    1->session75.speech.languages()
                    2->session75.notes()
                    3->session75.privacy()
                    4->diagnostics()
                    5->if(pipAvailable78()){
                        profile.edit().putBoolean("pip78",!auto).apply();message=if(auto)"Automatic float off" else "Float on Home enabled";update()
                    }else{message="Floating window unavailable";update()}
                    7->pick76("Floating window",listOf("Wide","Square","Portrait")){media85.edit().putInt("ratio",it).apply()}
                    8->{val on=!media85.getBoolean("lift",false);media85.edit().putBoolean("lift",on).apply();message=if(on)"Shadow lift on" else "Shadow lift off";update()}
                    11->{
                        media85.edit().putBoolean("fastEffects93",!media85.getBoolean("fastEffects93",false)).apply()
                        message="Applies on next camera start · check measured fps";update()
                    }
                    9,10->{
                        val key=if(i==9)"back93" else "walk93"
                        val on=!media85.getBoolean(key,false)
                        media85.edit().putBoolean(key,on).apply()
                        message=if(!on)"Correction off" else if(i==9)"Centre light balanced · pauses on heat or battery saver" else "Walking · slight crop · pauses on heat or battery saver"
                        update()
                    }
                    6->{
                        pauseCamera("Camera off · video preferences reset")
                        media85.edit().remove("lift").remove("walk93").remove("back93").remove("fastEffects93").remove("quality").remove("ratio").apply()
                        adaptive=true;q=1;media85.edit().remove("tier90").apply();effect=0;island=false;VideoTile78.clear()
                        profile.edit().remove("adaptive78").remove("scene78").remove("pip78").apply()
                        video?.quality(q);update()
                    }
                }
            }
        }
        fun widget90(mode:String){
            if(!ready() || pip78())return
            when(mode){
                "video90"->if(accepted)stop("Video off · call continues") else if(idle)request(false)
                "camera90"->if(accepted)action78("cam")
                "flip90"->if(accepted){
                    if(camera==null){front=!front;message=if(front)"Front selected · camera off" else "Rear selected · camera off";update()}
                    else switchCamera()
                }
            }
        }
        private fun action78(key:String){
            if(!accepted)return
            when(key){
                "share86"->ask86()
                "file86"->documents86()
                "cam"->if(camera!=null)pauseCamera("Camera off") else startCamera()
                "flip"->switchCamera()
                "mic"->{
                    if(textOnly && mic==null){message="Text-only call · microphone unavailable";update()}
                    else if(textOnly){textOnly=false;muted=false;applyMute()}
                    else islandToggleMute()
                }
                "island"->{
                    island=!island
                    if(!island)VideoTile78.clear()
                    message=if(island)"Live preview in the expanded Island" else "Island preview off";update()
                }
                "fit"->stage.fit()
                "quality"->quality()
                "pip"->floating78()
                "end"->islandEnd()
                "voice"->stop("Video off · call continues")
                "captions"->if(session75.speech.ready || session75.requested)session75.captionButton()
                    else info76("Captions","Download the speech model in Guided setup before your call. Both people must agree to captions.")
                "scene"->pick76("Camera background",listOf("Off · original view","Blur background","Replace · Lagoon","Replace · Sand")){selectScene(it)}
                "options"->more()
            }
        }
    }
    private lateinit var upgrade78:TextView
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
        if(planning80() && IslandInCallService.active()!=null)planner80.pause()
        if(inGroup79() && IslandInCallService.active()!=null)meeting79.interrupt()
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
    private var desk77:Desk77?=null
    internal val internet84 get()=!Cloud84.privateHost(this)
    private var opening84=false
    private var stamp84=0
    private var requestedAnswer84=""
    private var nextCall84=""
    internal val hub85 by lazy{Hub85(this)}
    internal fun lookup85(raw:String){
        if(raw.startsWith("@")||Cloud84.handle(raw).isEmpty()){
            Cloud84.api("directory",JSONObject().put("nick",raw.trim().removePrefix("@")),{people84.resolve(it.getString("h"))},{show(it)})
        }else people84.resolve(raw)
    }
    private var panel85:View?=null
    private var hidden85=""
    private fun incoming85(){
        val e=pending
        if(e==null||!internet84||e.optString("id")==hidden85){
            panel85?.let{(it.parent as? android.view.ViewGroup)?.removeView(it)};panel85=null;return
        }
        if(panel85!=null)return
        hub85.stop()
        val box=row76(true).apply{gravity=Gravity.CENTER;background=shape76(night76);pad76(20);isClickable=true;tag="du85_ring"}
        fun line(s:String,n:Int,color:Int,h:Int){box.add76(type76(s,n,color,true).apply{gravity=Gravity.CENTER},h=h)}
        Pulse87.timeline89(this,e.optString("id"),"Ring screen")
        line(if(e.optBoolean("video78"))"INCOMING    /    DU VIDEO" else "INCOMING    /    DU VOICE",13,mint76,48)
        val image=IslandAppCallState.photo
        if(image==null)box.add76(Orbit85(this),110,110) else box.add76(android.widget.ImageView(this).apply{setImageBitmap(image)},108,108)
        val callerName=e.optString("name")
        line(if(callerName.isBlank()||callerName==person84(e.optString("from")))"DU caller" else callerName,26,ice76,56)
        line(person84(e.optString("from")),18,sky76,32)
        line(if(e.optBoolean("video78"))"Your camera starts off" else "Internet call",14,hint76,42)
        val actions=row76()
        actions.add76(btn76("Decline"){decline84(e.optString("id"))}.apply{tag="du85_decline";setTextColor(0xffff8d8d.toInt())},0,58,1f,4)
        actions.add76(btn76("Answer"){IslandAppCallState.answer()}.apply{background=shape76(mint76,0,30);setTextColor(night76)},0,58,1f,4)
        box.add76(actions)
        box.add76(btn76("Silence ring"){islandSilence()},h=48,m=4)
        box.add76(btn76("Decline and reply"){
            val h=e.optString("from")
            if(getSystemService(android.app.KeyguardManager::class.java)?.isDeviceLocked==true){
                show("Unlock to reply")
            }else if(pending===e && decline84(e.optString("id"))){
                startActivity(Chat86Activity.direct(this,h))
            }
        },h=48,m=4)
        box.add76(btn76("Screen call and more"){hidden85=e.optString("id");incoming85()},h=48,m=4)
        val frame=android.widget.ScrollView(this).apply{isFillViewport=true;addView(box);setBackgroundColor(night76)}
        addContentView(frame,android.view.ViewGroup.LayoutParams(-1,-1));panel85=frame
    }
    private data class Park85(val leg:DuRtcLeg,val audio:AudioTrack?,val journal:DuJournal,val mute:Boolean,val text:Boolean)
    private var parked85:Park85?=null
    private var queued85:JSONObject?=null
    private var prompt85:AlertDialog?=null
    private val ice85=mutableListOf<JSONObject>()
    private class Gaps88(val startRoutes:Int){
        var since=0L
        var count=0
        var total=0L
        fun update(ok:Boolean){
            if(!ok&&since==0L){count++;since=SystemClock.elapsedRealtime()}
            if(ok&&since>0L){total+=SystemClock.elapsedRealtime()-since;since=0L}
        }
    }
    private val breaks88=mutableMapOf<String,Gaps88>()
    private val started85=mutableMapOf<String,Long>()
    private val bytes85=mutableMapOf<String,Long>()
    private var promote85=emptyList<String>()
    private lateinit var pulse85:TextView
    private val power93=mutableMapOf<String,SignalLights.Sample>()
    private fun save85(leg:DuRtcLeg){
        val since=started85.remove(leg.id)?:return
        power93.remove(leg.id)?.let{start->
            val end=SignalLights.read(this)
            val seconds=(SystemClock.elapsedRealtime()-since)/1000
            val charging=if(start.charging==true||end.charging==true)" · charging" else ""
            Pulse87.event(this,"Device · ${seconds}s · ${start.power} to ${end.power} · ${end.thermal}"+charging)
        }
        val stat=breaks88.remove(leg.id)?:Gaps88(routeCount83)
        stat.update(true)
        Cloud84.finish85(leg.id,(SystemClock.elapsedRealtime()-since)/1000,bytes85.remove(leg.id)?:0L,leg.path77.ifBlank{"WebRTC"},stat.count,stat.total,routeCount83-stat.startRoutes)
        if(leg===link){waiting87=0L;IslandAppCallState.reconnect88=0L}
    }
    private fun unqueue85(){
        queued85=null;prompt85?.dismiss();prompt85=null;ice85.clear()
    }
    private fun drop85(send:Boolean){
        val old=parked85?:return
        parked85=null
        if(send)bye(old.leg.id,old.leg.handle)
        save85(old.leg);old.leg.close();old.audio?.dispose()
    }
    private fun other85(e:JSONObject):Boolean{
        val kind=e.optString("kind");val id=e.optString("id");val h=e.optString("from")
        val saved=parked85?.leg
        if(saved!=null&&saved.id==id&&saved.handle==h){
            when(kind){"bye"->{drop85(false);show("Held call ended")};"ice","restart_offer","restart_answer"->saved.accept(e);"recheck"->if(saved.origin77)saved.restart77(turnServers())}
            return true
        }
        if(id==queued85?.optString("id")){
            if(kind=="ice"&&ice85.size<128)ice85.add(e)
            if(kind=="bye")unqueue85()
            return true
        }
        if(!active()||kind!="offer"||link?.id==id)return false
        if(saved!=null||queued85!=null||moving()||!visible78||Call76.locked(this)||mic==null||!video78.idle){
            bye(id,h);show("Missed call from "+person84(h));return true
        }
        queued85=e
        fun refuse(){if(queued85===e){unqueue85();bye(id,h);Cloud84.record(h,id,"Declined")}}
        prompt85=AlertDialog.Builder(this).setTitle("Call waiting").setMessage(person84(h)+" is calling. The current call will be put on hold.")
            .setNegativeButton("Decline"){_,_->refuse()}.setOnCancelListener{refuse()}.setPositiveButton("Hold and answer"){_,_->
                if(queued85===e&&active()&&permission()&&video78.idle){
                    val heldEvents=ice85.toList()
                    unqueue85()
                    runCatching{
                        val extra=requireNotNull(factory).createAudioTrack("du-"+id,requireNotNull(source))
                        extra.setEnabled(false)
                        val leg=make(id,h,"call",false)
                        leg.addVoice(extra)
                        val original=park85()
                        parked85=original
                        link=leg;mic=extra;muted=true;textOnly=false;held=false;wasOpen=false;audioReady=false
                        book=DuJournal(id);live.bind(book);session75.bind(book);clearIdentity()
                        IslandAppCallState.update(IslandAppCallState.Stage.CONNECTING,h)
                        Cloud84.record(h,id,"Answered waiting")
                        leg.accept(e);heldEvents.forEach(leg::accept);startTimeout(id);applyMute()
                        show("Second call muted · tap Unmute to speak")
                    }.onFailure{if(parked85!=null)endCall(true)else bye(id,h)}
                }else refuse()
            }.show()
        main.postDelayed({if(queued85===e)unqueue85()},(e.optLong("until")-System.currentTimeMillis()).coerceIn(100L,44000L))
        return true
    }
    private fun park85():Park85{
        docs86=false;filePeer86="";files86.removeAllViews()
        val leg=requireNotNull(link)
        session75.pause();mic?.setEnabled(false);leg.audible=false
        return Park85(leg,mic,book,muted,textOnly)
    }
    private fun resume85(saved:Park85){
        link=saved.leg;mic=saved.audio;book=saved.journal;live.bind(book);session75.bind(book)
        muted=saved.mute;textOnly=saved.text;held=false;wasOpen=false;audioReady=false
        clearIdentity();IslandAppCallState.update(IslandAppCallState.Stage.ACTIVE,saved.leg.handle)
        applyMute();changed(saved.leg);sendStatus()
        if(!saved.leg.open)recover77(saved.leg)
    }
    internal fun audioWidget90(bluetooth:Boolean){
        val mgr=getSystemService(Context.AUDIO_SERVICE) as AudioManager
        runCatching{
            if(Build.VERSION.SDK_INT>=31){
                val types=if(bluetooth)setOf(7,26) else setOf(2)
                if(mgr.communicationDevice?.type in types){
                    mgr.clearCommunicationDevice()
                    IslandAppCallState.route("Device")
                }else{
                    check(mgr.setCommunicationDevice(mgr.availableCommunicationDevices.first{it.type in types}))
                    IslandAppCallState.route(if(bluetooth)"Bluetooth" else "Speaker")
                }
            }else{
                check(!bluetooth)
                @Suppress("DEPRECATION")
                mgr.isSpeakerphoneOn=!mgr.isSpeakerphoneOn
            }
        }.onFailure{android.widget.Toast.makeText(this,"Choose a connected device in Android call controls",android.widget.Toast.LENGTH_SHORT).show()}
    }
    private fun route85(){
        val mgr=getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if(Build.VERSION.SDK_INT>=31){
            val devices=mgr.availableCommunicationDevices
            val names=devices.map{when(it.type){
                1->"Earpiece";2->"Speaker";7,26->"Bluetooth";3,4->"Headset";else->it.productName.toString()
            }}
            pick76("Call audio",names+"System default"){i->
                runCatching{
                    if(i==devices.size)mgr.clearCommunicationDevice() else check(mgr.setCommunicationDevice(devices[i]))
                    IslandAppCallState.route(names.getOrNull(i)?:"Device")
                }.onFailure{show("Choose audio from Android call controls")}
            }
        }else{
            @Suppress("DEPRECATION")
            mgr.isSpeakerphoneOn=!mgr.isSpeakerphoneOn
        }
    }
    private val signal89 by lazy{Signal89(this)}
    private fun options85(){
        if(!active())return
        val key88=if(resources.configuration.screenWidthDp>=620)"open88" else "cover88"
        val choices=mutableListOf(if(held)"Resume" else "Hold","Audio output","Audio preferences","Connection details","Move to a group meeting")
        if(parked85!=null)choices.addAll(listOf("Swap with held call","End held call"))
        val display88=choices.size
        choices.add("Call layout  ·  "+if(key88=="open88")"Unfolded" else "Cover")
        choices.add("Check microphone and alerts")
        pick76("DU  /  "+person84(remote()),choices){i->
            if(i==display88){
                pick76("Current screen",listOf("Automatic","Stack controls","Side by side","Controls left","Controls right","Floating call window")){value->
                    if(value==5){
                        if(Build.VERSION.SDK_INT>=26&&packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE))
                            runCatching{enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())}.onFailure{show("Floating calls unavailable")}
                        else show("Floating calls unavailable")
                    }else{profile.edit().putInt(key88,value).apply();arrange()}
                }
                return@pick76
            }
            if(i==display88+1){Check88.open(this);return@pick76}
            if(active())when(i){
                0->hold(!held)
                1->route85()
                2->hub85.audio()
                3->signal89.show(wifiOnly){pulse85.text.toString()+"\n"+trace77+"\nNetwork changes   "+routeCount83+"\nICE restarts   "+restarts77}
                4->AlertDialog.Builder(this).setTitle(if(parked85!=null)"Merge into a new meeting?" else "Start a meeting?")
                    .setMessage("This ends the direct calls. Each person must accept a meeting invitation before joining. Your microphone and camera start off.")
                    .setPositiveButton("Start muted"){_,_->if(active()){
                        val names=listOfNotNull(link?.handle,parked85?.leg?.handle).distinct()
                        drop85(true);endCall(true)
                        main.postDelayed({if(link==null&&registered&&!inGroup79()){
                            promote85=names;meeting79.create()
                            main.postDelayed({if(promote85===names)promote85=emptyList()},14000L)
                        }},650L)
                    }}.setNegativeButton("Keep call",null).show()
                5->parked85?.let{if(video78.idle){parked85=park85();resume85(it)}else show("End video to swap")}
                6->drop85(true)
            }
        }
    }
    private var reading95=""
    private var readAt95=0L
    internal fun coachCall95():String{
        if(android.os.SystemClock.elapsedRealtime()-readAt95>6000L)return "Waiting for call measurements"
        val video=if(::video78.isInitialized)video78.coachVideo95() else ""
        return reading95+if(video.isEmpty())"" else "\n"+video+"\n↑ sent • ↓ received. Dimensions show detail, fps measures motion and kb/s measures transmitted data. "+if(Regex("""\b([0-9]|1[0-4]) fps""").containsMatchIn(video))"Below 15 fps. Add light or lower video resolution." else "Compare both directions before changing quality."
    }
    private fun reportQuality90(label:String){
        if(IslandAppCallState.quality90==label)return
        IslandAppCallState.quality90=label
        DeskWidget86.refresh(this,true)
    }
    private var waiting87=0L
    private val scan85=object:Runnable{
        override fun run(){
            val leg=link?:return
            if(stopped77||!internet84)return
            if(!leg.open){
                if(waiting87==0L)waiting87=SystemClock.elapsedRealtime()
                val lost=(SystemClock.elapsedRealtime()-waiting87)/1000
                reportQuality90("Reconnecting")
                pulse85.text="Reconnecting   •   "+lost+" s\n"+Pulse87.route(this@IslandLanCallActivity)+"   ·   Controls"
                if(lost>=3&&lost%5L<2L)recover77(leg)
            }else if(waiting87!=0L){
                Pulse87.event(this@IslandLanCallActivity,"Media reconnected")
                waiting87=0L;live.retry()
            }
            leg.sample79{level,_,bytes,rtt,loss->
                if(leg===link&&leg.open){
                    val secs=(SystemClock.elapsedRealtime()-(started85[leg.id]?:SystemClock.elapsedRealtime()))/1000
                    if(bytes>=0)bytes85[leg.id]=bytes
                    signal89.sample(leg.id,rtt,loss,wifiOnly,internet84)
                    reportQuality90(leg.voice90)
                    Mail86.prioritiseVoice90(loss>=.03||rtt>=.30||(leg.jitter91?:0.0)>.055||leg.available81 in 0.0..350000.0)
                    val ms=if(rtt<0)"—" else (rtt*1000).toInt().toString()
                    val strength=((leg.mic90?:level)*18).toInt().coerceIn(0,8)
                    val source90=if(leg.mic90==null)"RX " else "Mic "
                    val loss90=leg.loss90?.let{java.lang.String.format(java.util.Locale.ROOT,"%.1f%%",it*100)}?:"—"
                    readAt95=android.os.SystemClock.elapsedRealtime()
                    reading95="$ms ms   /   $loss90 loss   /   "+(leg.jitter91?.let{(it*1000).toInt().toString()}?:"—")+" ms jitter   /   "+leg.voice90+
                        if(loss>=.03||rtt>=.30||(leg.jitter91?:0.0)>.055)"\nTry voice only and pause large transfers." else ""
                    reading95+="\n"+when{
                        leg.mic90==null->"Waiting for microphone data."
                        (leg.mic90?:0.0)>.92->"High microphone level. Check for distortion."
                        (leg.mic90?:0.0)<.01->"Little mic signal. If speaking, check mute and input."
                        else->"Mic signal present."
                    }
                    val meter="▂▃▅▇▆▅▄▂".take(strength).padEnd(8,'·')
                    pulse85.text=(if(held)"ON HOLD" else if(parked85!=null)"2 CALLS" else source90+meter)+"     "+(secs/60)+":"+(secs%60).toString().padStart(2,'0')+"    /    "+leg.path77.ifBlank{"WebRTC"}+"\n"+ms+" ms   "+loss90+" loss   "+(leg.jitter91?.let{(it*1000).toInt().toString()}?:"—")+" ms jitter · "+leg.voice90+(leg.bufferDelay92?.let{" · "+it.toInt()+" ms buffer"}?:"")
                }
            }
            if(Cloud84.me.isNotBlank())Relay85.refresh(this@IslandLanCallActivity)
            main.postDelayed(this,1100L)
        }
    }
    internal val people84:People84 by lazy{People84(this,{h->target.setText(Cloud84.label(h));cloudPeer84(h)},{startCall()},{direct78()},{disconnect();recreate()})}
    private val revision84=mutableMapOf<String,Long>()
    private fun person84(h:String)=if(internet84)Cloud84.label(h)else "@"+h
    internal fun cloudPeer84(h:String){
        if(!internet84||h==mine||h.isBlank())return
        dial77[Cloud84.label(h)]=h;DuDirectory.available.add(h)
        videoPeers78.add(h);groupPeers79.add(h);DuDirectory.notifyChanges()
    }
    private fun account84(){
        if(!internet84||opening84||registered||stopped77)return
        wanted77=true
        if(wifiOnly&&!isWifi()){show("Waiting for Wi-Fi");return}
        opening84=true;val token=++stamp84
        show(if(Cloud84.me.isBlank())"Creating your DU number…" else "Connecting to DU…")
        desk77?.update()
        Cloud84.ensure({v->
            if(token!=stamp84||stopped77||!internet84)return@ensure
            opening84=false;connected=true;mine=v.getString("h")
            host.setText("DU Cloud");account.setText(mine)
            displayName.setText(v.optString("name"));selectedPhoto=v.optString("photo")
            invited="network84/"+mine
            Relay85.refresh(this)
            Cloud84.attach(::message84){if(registered&&internet84)change77(!wifiOnly||isWifi())}
            handle(JSONObject().put("type","registered").put("protocol",75).put("generation",86)
                .put("owner",mine).put("number",v.getString("number")).put("questions",true).put("account",mine))
            wake=Cloud84.listener
            Cloud84.saved().keys().forEach{h->cloudPeer84(h)}
            desk77?.update()
            if(nextCall84.isNotEmpty())pickMode84()
        },{err->
            if(token==stamp84&&!stopped77){
                opening84=false;show(err);desk77?.update();later77()
            }
        })
    }
    private fun pickMode84(){
        val next=nextCall84;nextCall84=""
        if(link==null&&registered&&target.text.isNotBlank())when(next){
            "voice84"->startCall()
            "video84"->direct78()
            "widgetVideo90"->startCall(false)
        }
    }
    private var progress90=0
    private fun message84(e:JSONObject){
        if(!internet84||stopped77||!registered)return
        val type=e.optString("type");val id=e.optString("id")
        if(type=="progress90"){
            val current=link ?:return
            if(current.id!=id||current.handle!=e.optString("from")||current.connected||pending!=null)return
            val step=listOf("wake91","received","alert","ringing","screen","answering").indexOf(e.optString("step"))+1
            if(step>0)Receipts952.event(id,e.optString("step"),true)
            if(step>progress90){
                progress90=step
                show(listOf("","Push received","Invitation received","Incoming alert posted","Ringing","Call screen opened","Answering…")[step])
            }
            return
        }
        if(type=="rtc"&&other85(e))return
        if(type=="memo85"){CloudReceiver84.incoming(this,e);show("New voice message · open Hub");return}
        when(type){
            "sync84"->{
                val n=e.optString("notice")
                if(n.isNotEmpty())MeetingReminder80.change(this,id,n)
                relay(JSONObject().put("type","plan80").put("op","list"))
                return
            }
            "group79"->{
                if(e.optString("op")=="state"){
                    val rev=e.optLong("revision84")
                    if(rev<=(revision84[id]?:-1L))return
                    revision84[id]=rev
                }
                if(!visible78&&e.optString("op")=="invite")CloudReceiver84.incoming(this,e)
            }
            "rtc"->{
                val h=e.optString("from");cloudPeer84(h)
                if(e.optString("kind")=="offer"&&(!visible78||getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked==true)&&!active())CloudReceiver84.incoming(this,e)
                if(e.optString("kind")=="bye")CloudReceiver84.dismiss(this)
            }
        }
        runCatching{handle(e)}.onFailure{show("Check call and refresh")}
        if(requestedAnswer84.isNotBlank()&&id==requestedAnswer84&&pending!=null){
            requestedAnswer84="";answerNow()
        }
    }
    internal fun decline84(id:String):Boolean{
        if(!internet84||pending==null||link?.id!=id)return false
        Cloud84.record(link!!.handle,id,"Declined");endCall(true);return true
    }
    private fun send84(e:JSONObject):Boolean{
        val type=e.optString("type")
        if(type=="status"||type=="visible80"){
            Cloud84.live=link!=null||inGroup79()
            return true
        }
        if(type=="renew")return true
        if(type=="report"){
            val h=link?.handle?:return false
            Cloud84.block(h,true,true,{show("Reported and blocked")},::show);return true
        }
        if(!registered)return false
        val epoch=stamp84
        return Cloud84.send(e,{if(epoch==stamp84)message84(it)},{why->
            if(epoch==stamp84&&!stopped77){
                when(type){
                    "rtc"->if(e.optString("kind")=="offer"&&link?.id==e.optString("id"))endCall(false)
                    "plan80","group79"->{
                        val notice=JSONObject().put("type",type).put("op","error").put("id",e.optString("id")).put("notice",why)
                        message84(notice)
                    }
                }
                show(why)
            }
        })
    }
    private fun switch84(){
        if(link!=null||inGroup79()||move.busy){show("Finish this call first");return}
        val next=internet84
        AlertDialog.Builder(this).setTitle(if(next)"Use a private server?" else "Return to DU Cloud?")
            .setMessage(if(next)"Only for a private organisation with its own host. Internet calls will pause. Your DU number stays saved." else "Use your automatic DU number on Wi-Fi or mobile data.")
            .setNegativeButton("Cancel",null).setPositiveButton("Switch"){_,_->
                disconnect();Cloud84.local(next)
                profile.edit().putBoolean("wifi77",next).putBoolean("auto77",true).apply()
                recreate()
            }.show()
    }
    private fun callAlerts84(){
        if(Cloud84.alerts(this)){Cloud84.listen(false);show("Background calls paused");desk77?.update();return}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),841);return
        }
        Cloud84.listen(true);show("Keep the DU listener running for incoming calls")
        desk77?.update()
    }
    private fun profile84(){
        val current=Cloud84.card()
        val name=EditText(this).apply{hint="Display name";setSingleLine();setText(current.optString("name"))}
        val quiet=android.widget.CheckBox(this).apply{text="Pause new calls and meeting requests";isChecked=current.optInt("private")==1}
        val box=row76(true).apply{pad76(14,10)}
        box.add76(name);box.add76(quiet)
        box.add76(btn76("Choose a profile photo"){
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),711)
        })
        box.add76(btn76("Remove photo"){selectedPhoto="";show("Tap Save to remove photo")})
        AlertDialog.Builder(this).setTitle("My DU profile").setView(box)
            .setMessage("Your name and photo are visible to people who know your DU number.")
            .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                Cloud84.update(name.text.toString().trim().take(52),selectedPhoto,quiet.isChecked,{
                    displayName.setText(it.optString("name"));desk77?.update();show("Profile saved")
                },::show)
            }.show()
    }
    private fun privacy84(){
        pick76("My number and privacy",listOf("Name and profile photo","Show my private recovery key","Restore a DU number","Blocked DU numbers","Incoming call settings","Use a private host")){i->
            when(i){
                0->profile84()
                1->people84.key()
                2->people84.recover()
                3->people84.blocked()
                4->if(Build.VERSION.SDK_INT>=34&&!getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent())
                    startActivity(Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,android.net.Uri.parse("package:"+packageName)))
                    else startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+packageName)))
                5->switch84()
            }
        }
    }
    private var number77=""
    private var owner77=""
    private var devices77=org.json.JSONArray()
    private val dial77=mutableMapOf<String,String>()
    private var trace77="No call tested"
    private var restarts77=0
    private var joins77=0
    private var wanted77=false
    private var retries77=0
    private var stopped77=false
    private var modern77=false
    private val manager77 by lazy{getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager}
    private val reconnect77=Runnable{
        if(wanted77 && !stopped77 && socket==null && !registered && profile.getBoolean("retry77",true)){
            if(!wifiOnly || isWifi())connect(true,true) else show("Waiting for Wi-Fi")
        }
    }
    private fun later77(soon:Boolean=false){
        if(stopped77 || !wanted77 || !profile.getBoolean("retry77",true) || (!internet84&&!profile.contains("profile")))return
        main.removeCallbacks(reconnect77)
        val ms=if(soon)450L else if(inGroup79())minOf(6000L,900L shl (retries77++).coerceAtMost(3)) else (2000L shl (retries77++).coerceAtMost(4)).coerceAtMost(30000L)
        main.postDelayed(reconnect77,ms)
    }
    private var transport83=-1
    private var routeCount83=0
    internal val routes83 get()=routeCount83
    private var current77:android.net.Network?=null
    private var changedNetwork77=false
    private fun route77(n:android.net.Network,allowed:Boolean){
        if(stopped77 || n!=current77)return
        if((changedNetwork77 || !allowed) && wanted77 && (registered || socket!=null))change77(allowed)
        changedNetwork77=false
        if(socket==null && !registered && allowed)later77(true)
        desk77?.update()
    }
    private val monitor77=object:ConnectivityManager.NetworkCallback(){
        override fun onAvailable(n:android.net.Network){main.post{
            if(!stopped77){
                val previous=current77
                current77=n
                changedNetwork77=previous!=null && previous!=n
                if(changedNetwork77 && internet84){Signal92.close();Cloud84.speed()}
                if(Build.VERSION.SDK_INT<26)main.postDelayed({route77(n,!wifiOnly || isWifi())},500)
            }
        }}
        override fun onCapabilitiesChanged(n:android.net.Network,capabilities:NetworkCapabilities){
            if(Build.VERSION.SDK_INT>=26)main.post{
                if(n!=current77 || stopped77)return@post
                val transport=when{
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->1
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->2
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->3
                    else->4
                }
                if(internet84&&changedNetwork77&&active()&&!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))return@post
                if(transport83!=-1 && transport83!=transport)changedNetwork77=true
                transport83=transport
                route77(n,!wifiOnly || transport==1)
            }
        }
        override fun onLost(n:android.net.Network){main.post{
            if(!stopped77 && n==current77){
                current77=null;transport83=-1
                if(wanted77 && (registered || socket!=null))change77(!wifiOnly)
                desk77?.update()
            }
        }}
    }
    internal fun change77(allowed:Boolean=false){
        if(!allowed && link!=null){
            endCall(true);show("Wi-Fi only · Wi-Fi connection lost")
        }
        if(!allowed || profile.getBoolean("retry77",true)){
            routeCount83++
            if(inGroup79())meeting79.offline(profile.getBoolean("retry77",true))
            if(::planner80.isInitialized)planner80.connectionLost83()
            if(internet84){stamp84++;opening84=false;Cloud84.detach()}
            val old=socket;socket=null;old?.close()
            registered=false;connected=false;wake=false;turn=null;count=0;DuDirectory.clear()
            if(move.busy)move.cancel()
            session75.pause()
            if(link!=null && !active())endCall(false)
            if(allowed&&internet84&&active()){
                val leg=link
                val sequence=routeCount83
                Pulse87.event(this,"Switch · "+Pulse87.route(this))
                Relay85.refresh(this,true)
                for(ms in listOf(950L,2800L,6000L,11000L,18000L,27000L))main.postDelayed({
                    if(leg!=null&&leg===link&&registered&&sequence==routeCount83){
                        if(leg.open){if(ms<=2800L){live.retry();checkMedia(leg)}}else recover77(leg)
                    }
                },ms)
            }
            if(link==null && !inGroup79())IslandAppCallState.update(IslandAppCallState.Stage.IDLE)
            show(if(!allowed)"Waiting for Wi-Fi" else "Network changed · reconnecting")
            later77(true);refresh()
        }
    }
    private fun recover77(leg:DuRtcLeg){
        if(!modern77 || link!==leg || !active() || !registered || moving() || leg.open ||
            !profile.getBoolean("retry77",true) || (wifiOnly && !isWifi()))return
        if(leg.origin77){
            if(leg.restart77(turnServers())){restarts77++;Pulse87.event(this,"Route retry "+restarts77)}
        }else relay(JSONObject().put("type","rtc").put("kind","recheck").put("mode","call")
            .put("to",leg.handle).put("id",leg.id))
    }
    private fun setWifi77(only:Boolean){
        wifiOnly=only
        profile.edit().putBoolean("wifi77",wifiOnly).apply()
        if(wifiOnly && !isWifi() && (socket!=null||registered))change77()
        if(!wifiOnly && socket==null)later77(true)
        desk77?.update()
    }
    private fun address77():String{
        val n=manager77.getNetworkCapabilities(manager77.activeNetwork) ?:return "Offline"
        return when{
            n.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN"
            n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
            n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Mobile data"
            else->"Other network"
        }
    }
    private inner class Desk77(val panel:LinearLayout,val more:LinearLayout){
        private val ctx=this@IslandLanCallActivity
        private var tab=0
        private val columns=row76().apply{gravity=Gravity.TOP}
        private val first=row76(true)
        private val second=row76(true)
        private val networkOptions=row76(true)
        private val cards=row76(true)
        private val heading=type76("",25,ice76,true)
        private val sub=type76("",14,hint76)
        private val network=type76("",14,mint76,true)
        private val fields=row76(true)
        private val dial=row76(true)
        private val ident=type76("",14,sky76,true)
        private val online=type76("",14,hint76)
        private val checkBody=row76(true)
        private val deviceAction=row76(true)
        private val wifi=btn76(""){setWifi77(!wifiOnly)}.apply{tag="du77_wifi"}
        private val auto=btn76(""){
            val on=!profile.getBoolean("retry77",true)
            profile.edit().putBoolean("retry77",on).apply()
            if(on)later77(true) else main.removeCallbacks(reconnect77)
            update()
        }
        private val alerts84=btn76("Alerts"){callAlerts84()}.apply{tag="du84_alerts"}
        private val join=btn76(""){if(internet84){
            if(!registered)account84()else privacy84()
        }else if(socket!=null)disconnect() else connect()}.apply{tag="du77_connect"}
        private val scan=btn76("Scan QR"){
            scan76(false){code->
                val value=code.rawValue.orEmpty()
                if(runCatching{Device75.parse(value,"phone")}.getOrNull()!=null){
                    key.setText(value);show("Invitation scanned · tap Connect")
                }else show("Scan a phone invitation from your host")
            }
        }
        private val detail=btn76("Call options"){
            more.visibility=if(more.visibility==View.VISIBLE)View.GONE else View.VISIBLE
            if(more.visibility==View.VISIBLE)setup.post{if(Island89.motion(this@IslandLanCallActivity))setup.smoothScrollTo(0,more.top) else setup.scrollTo(0,more.top)}
        }
        private fun head(t:String)=type76(t,12,sky76,true).apply{letterSpacing=.11f;pad76(3,7)}
        private fun note(t:String)=type76(t,14,hint76).apply{maxLines=8;pad76(2,6);setLineSpacing(dp(2).toFloat(),1f)}
        private fun card()=row76(true).apply{background=shape76(slate76,line76,20);pad76(14,11)}
        private fun bright(v:TextView)=v.apply{background=shape76(mint76,0,15);setTextColor(night76)}
        private fun buttons(vararg children:View)=row76().apply{for(v in children)add76(v,0,-2,1f,3)}
        private fun edit(v:EditText,h:String,t:String)=v.apply{
            hint=h;tag=t;setTextColor(ice76);setHintTextColor(hint76);background=shape76(night76,line76,14)
            pad76(13,5);setSingleLine();textSize=17f
        }
        private fun copyId(){
            if(!registered || number77.isEmpty())return
            val cb=getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cb.setPrimaryClip(android.content.ClipData.newPlainText("DU calling number",number77))
            show("DU number copied")
        }
        init{
            panel.pad76(4,2)
            val title=row76()
            title.add76(type76("DU calls",29,ice76,true),0,48,1f)
            val meet=row76().apply{
                tag="du80_open";gravity=Gravity.CENTER;contentDescription="Open meetings"
                background=shape76(0xff102b33.toInt(),0xff2c625d.toInt(),16)
                tap76{planner80.open()}
            }
            meet.add76(Orbit81(ctx),44,37)
            meet.add76(type76("Meetings",14,mint76,true),-2,42)
            title.add76(meet,130,48,m=2)
            panel.add76(title,m=4)
            panel.add76(row76(),h=1,m=3)
            panel.add76(columns)
            val accountCard=card()
            val line=row76()
            line.add76(Icon76(ctx,"signal",mint76),24,26)
            line.add76(this@IslandLanCallActivity.help87("Calls"),42,42)
            line.add76(network.apply{pad76(9,0)},0,30,1f)
            line.add76(ident.apply{gravity=Gravity.END or Gravity.CENTER_VERTICAL;tap76{copyId()}},-2,30)
            accountCard.add76(line)
            if(internet84){
                accountCard.background=shape76(0xff102f37.toInt(),0xff306760.toInt(),20)
                val numberBox=row76()
                val bio=row76(true)
                bio.add76(head("MY DU NUMBER"))
                bio.add76(heading.apply{tag="du84_number";textSize=23f;tap76{copyId()}},h=38)
                bio.add76(sub.apply{maxLines=2},h=-2)
                numberBox.add76(bio,0,-2,1f);numberBox.add76(Orbit84(ctx),66,75)
                accountCard.add76(numberBox,m=3)
            }else{
                accountCard.add76(heading.apply{tap76{copyId()}},h=43)
                accountCard.add76(sub.apply{maxLines=2},h=-2)
            }
            fields.add76(edit(key,"Private phone invitation","du77_invite"),h=49,m=4)
            accountCard.add76(fields)
            if(internet84)accountCard.add76(buttons(join,alerts84))else accountCard.add76(buttons(scan,join))
            first.add76(accountCard,m=4)
            if(internet84){
                first.add76(buttons(btn76("Messages"){startActivity(Chat86Activity.open(ctx))},btn76("Call check"){Check88.open(this@IslandLanCallActivity)}))
                first.add76(buttons(btn76("Service status"){hub85.services()},btn76("Connection lab"){startActivity(Chat86Activity.open(ctx,"network"))}))
                if(Build.VERSION.SDK_INT>=34 && !requireNotNull(ctx.getSystemService(android.app.NotificationManager::class.java)).canUseFullScreenIntent()){
                    first.add76(btn76("Enable full-screen calls"){
                        Check88.open(this@IslandLanCallActivity)
                    })
                }
            }
            if(!internet84)first.add76(btn76("Return to DU Cloud"){switch84()})
            if(internet84)first.add76(buttons(btn76("DU people"){people84.open()}.apply{tag="du84_contacts"},btn76("Recent calls"){startActivity(Chat86Activity.open(this@IslandLanCallActivity,"log"))}.apply{tag="du84_recent"}))
            networkOptions.add76(head("CONNECTION"),m=2)
            networkOptions.add76(btn76("Connection lab   ·   Check incoming calls"){
                startActivity(Chat86Activity.open(this@IslandLanCallActivity,"network"))
            })
            networkOptions.add76(buttons(wifi,auto))
            networkOptions.add76(buttons(btn76("Guided setup"){guide()}.apply{tag="du75_setup"},detail))
            dial.add76(head(if(internet84)"CALL A DU NUMBER" else "CALL BY NUMBER OR HANDLE"))
            dial.add76(edit(target,if(internet84)"DU number or @username" else "DU number or @handle","du77_target"),h=54,m=4)
            if(internet84){
                dial.add76(buttons(bright(btn76("DU Voice"){startCall()}.apply{tag="du77_call"}),btn76("DU Video"){direct78()}.apply{tag="du78_direct"}))
                dial.add76(buttons(btn76("Find or save"){people84.resolve(target.text.toString())}.apply{tag="du84_search"},btn76("Group call"){meeting79.start()}.apply{tag="du79_start"}))
                dial.add76(buttons(btn76("Messages"){startActivity(Chat86Activity.open(this@IslandLanCallActivity))},btn76("Phone widget"){startActivity(Chat86Activity.open(this@IslandLanCallActivity,"tools"))}))
            }else{
            dial.add76(buttons(btn76("Choose person"){
                val handles=DuDirectory.available.sorted()
                pick76("DU directory",listOf("Phone contacts")+handles.map{h->
                    "@"+h+"   ·   "+DuDirectory.label(h)
                }){index->if(index==0)startActivity(Intent(ctx,IslandContactsSearch68Activity::class.java))
                  else target.setText("@"+handles[index-1])}
            },bright(btn76("Start call"){startCall()}.apply{tag="du77_call"})))
            dial.add76(buttons(btn76("Start video call"){direct78()}.apply{
                tag="du78_direct";background=shape76(0xff112e3a.toInt(),0xff306358.toInt(),15)
            },btn76("Group call"){meeting79.start()}.apply{
                tag="du79_start";background=shape76(0xff18334a.toInt(),0xff325775.toInt(),15);setTextColor(sky76)
            }))
            }
            dial.add76(online.apply{maxLines=3;pad76(4,5)})
            dial.add76(btn76("Voice, text & privacy"){
                pick76("Call preferences",listOf(if(textOnly)"Start with voice" else "Start muted with text",
                    "Privacy and deletion","Check permissions and audio","Set up captions and translation")){i->
                    when(i){
                        0->{textOnly=!textOnly;refresh()}
                        1->session75.privacy()
                        2->readiness()
                        else->guide()
                    }
                }
            },m=3)
            resize(resources.configuration.screenWidthDp)
        }
        fun resize(width:Int){
            val wide=width>=630
            columns.removeAllViews()
            (networkOptions.parent as? android.view.ViewGroup)?.removeView(networkOptions)
            if(!internet84||wide)first.add76(networkOptions)
            columns.orientation=if(wide)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            if(wide){
                columns.add76(first,0,-2,1f,4);columns.add76(second,0,-2,1f,4)
            }else{columns.add76(first);columns.add76(second);if(internet84)columns.add76(networkOptions)}
        }
        fun render(index:Int){
            tab=index
            more.visibility=View.GONE
            second.removeAllViews()
            val tabs=row76()
            (if(internet84)listOf("Calls","Account","Checks","Hub")else listOf("Calls","Devices","Checks")).forEachIndexed{i,title->
                val v=btn76(title){render(i);if(i==1 && !internet84 && registered && modern77)relay(JSONObject().put("type","devices77"))}
                v.tag="du77_"+title.lowercase(java.util.Locale.ROOT)
                if(tab==i)bright(v)
                tabs.add76(v,0,-2,1f,3)
            }
            val old=panel.findViewWithTag<View>("du77_tabs")
            if(old!=null)panel.removeView(old)
            tabs.tag="du77_tabs";panel.addView(tabs,1)
            when(index){
                3->hub85.render(second)
                0->second.add76(dial,m=4)
                1->{
                    if(internet84){
                        second.add76(head("IDENTITY    /    DU CLOUD"))
                        second.add76(btn76("Profile and photo"){profile84()})
                        if(!Cloud84.card().optBoolean("linked85"))second.add76(btn76("Recovery key"){people84.key()})
                        if(!Cloud84.card().optBoolean("linked85"))second.add76(btn76("Restore my DU number"){people84.recover()})
                        second.add76(btn76("Blocked numbers"){people84.blocked()})
                        second.add76(btn76("Use a private host"){switch84()}.apply{tag="du84_private"})
                        second.add76(note("Keep your recovery key private. You only need it to move your number to a different installation."))
                        update()
                        return
                    }
                    second.add76(head("ACCOUNT DEVICES"),m=2)
                    second.add76(deviceAction)
                    second.add76(cards)
                    second.add76(buttons(btn76("Refresh"){
                        if(registered && modern77)relay(JSONObject().put("type","devices77")) else show("Sign in to Server 6.3.1")
                    },btn76("Pair for handoff"){if(registered)pairDevice() else show("Sign in first")}))
                    second.add76(btn76("Forget this sign-in"){
                        AlertDialog.Builder(ctx).setTitle("Clear this sign-in?")
                            .setMessage("Removes the local server address and contact searches. Use the server to revoke access.")
                            .setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->forgetServer()}.show()
                    },m=3)
                }
                else->{
                    second.add76(head("CONNECTION CHECKS"))
                    second.add76(checkBody)
                    second.add76(buttons(btn76("Diagnostics"){diagnostics()},btn76("Two-phone test"){test77()}))
                    second.add76(btn76("Restore network defaults"){
                        profile.edit().putBoolean("retry77",true).apply();setWifi77(!internet84);show(if(internet84)"Wi-Fi and mobile data · automatic retry on" else "Wi-Fi only · automatic retry on")
                    },m=3)
                }
            }
            update()
        }
        private fun test77(){
            if(internet84){info76("Test an internet call","On a second phone open DU calls and copy its DU number. Connect one phone to Wi-Fi and the other to mobile data. Call, answer and test audio in both directions. Enable alerts for calls when Camera is closed.");return}
            info76("Test two phones","1   Sign in with different accounts. Confirm both appear in Choose person.\n\n2   Start a call on Wi-Fi. Check voice in both directions and send a message.\n\n3   Allow mobile data and switch networks. Use a reachable host. Check that text arrives once and audio returns.\n\n4   Close Camera on the second phone. Leave its receiver running, lock it, then call again. Try Decline and Open Camera to answer.\n\n5   End the call and check that both screens return to idle. Review Diagnostics for the last media result.")
        }
        fun update(){
            network.text=address77()+if(routeCount83>0)"   ·   "+routeCount83+" switches" else ""
            ident.text=when{registered && number77.isNotEmpty()->"Copy ID";registered->"Online";socket!=null->"Connecting";else->"Offline"}
            heading.text=when{registered->number77.ifBlank{"@"+mine};profile.contains("profile")->"@"+account.text;else->"Join your server"}
            sub.text=when{
                registered->"@"+mine+"   ·   "+host.text+"   ·   Encrypted"
                profile.contains("profile")->"Saved device   ·   "+host.text
                else->"Use a one-time invitation from DU Call Server 6.3.1."
            }
            fields.visibility=if(registered)View.GONE else View.VISIBLE
            scan.visibility=fields.visibility
            join.text=when{registered->"Disconnect";socket!=null->"Cancel";else->"Connect"}
            if(socket==null)bright(join) else {join.background=shape76(slate76,line76,15);join.setTextColor(mint76)}
            wifi.text=if(wifiOnly)"Wi-Fi only   ·   On" else "Mobile data   ·   On"
            auto.text="Auto retry   ·   "+if(profile.getBoolean("retry77",true))"On" else "Off"
            online.text=(if(textOnly)"Voice muted · text active" else "Voice and live text")+"   ·   "+
                if(!registered)"Sign in to call" else DuDirectory.available.size.toString()+" available"
            if(internet84){
                heading.text=Cloud84.number.ifEmpty{if(opening84)"Getting number…" else "Connect to DU"}
                sub.text=if(registered)Cloud84.card().optString("name").ifBlank{"DU Cloud"}+"  ·  Connected" else "Automatic registration over the internet"
                ident.text=if(registered)"Copy ID" else if(opening84)"Connecting" else "Offline"
                scan.visibility=View.GONE;fields.visibility=View.GONE
                join.text=if(registered)"My account" else "Connect"
                alerts84.text=if(Cloud84.alerts(ctx))"Alerts on" else "Enable alerts"
                online.text=if(registered)"Voice, video and live text" else "Waiting for DU Cloud"
                wake=Cloud84.listener
            }else deviceList()
            if(tab==2){
                checkBody.removeAllViews()
                val c=card()
                for((k,v) in listOf("Server" to if(registered)"Authenticated" else "Offline",
                    "Alert receiver" to if(wake)"Listening" else "Offline",
                    "TURN" to if(internet84)"Direct · STUN" else if(turnServers().isNotEmpty())"Credential valid" else "No credential",
                    "Sign-ins" to joins77.toString(),"Media" to trace77)){
                    val r=row76()
                    r.add76(type76(k,14,hint76),0,33,.4f)
                    r.add76(type76(v,14,ice76,true).apply{gravity=Gravity.END or Gravity.CENTER_VERTICAL;maxLines=2},0,-2,.6f)
                    c.add76(r)
                }
                c.add76(note("Use a second network to verify internet calls. A local sign-in only checks the current route."))
                checkBody.add76(c,m=3)
            }
        }
        fun deviceList(){
            if(tab!=1)return
            cards.removeAllViews();deviceAction.removeAllViews()
            if(!registered || !modern77){
                cards.add76(note("Connect to DU Call Server 6.3.1 to check devices and manage access."));return
            }
            if(owner77==mine)deviceAction.add76(btn76("＋   Link another phone or tablet"){
                edit76("Link a device","","Device name",28){label->
                    if(!label.matches(Regex("[a-zA-Z0-9 _.-]{1,28}")))show("Use a short device name")
                    else if(registered && owner77==mine)relay(JSONObject().put("type","link77").put("label",label))
                }
            },m=3)
            for(i in 0 until devices77.length()){
                val d=devices77.getJSONObject(i);val h=d.getString("handle")
                val item=card()
                item.add76(type76(d.getString("label")+if(h==mine)"   ·   This device" else "",17,ice76,true),h=28)
                val here=if(h==mine)wake else d.optBoolean("receiver")
                item.add76(note("@"+h+"   ·   "+d.optString("state")+"   ·   "+if(here)"Alerts on" else "Alerts off"))
                if(owner77==mine && h!=mine)item.add76(btn76("Revoke access"){
                    AlertDialog.Builder(ctx).setTitle("Revoke @"+h+"?")
                        .setMessage("Disconnect this device and its alert receiver.")
                        .setPositiveButton("Revoke"){_,_->if(registered && owner77==mine)
                            relay(JSONObject().put("type","remove77").put("handle",h))}
                        .setNegativeButton("Cancel",null).show()
                })
                cards.add76(item,m=3)
            }
        }
        fun invitation(code:String){
            val cfg=runCatching{Device75.parse(code,"phone")}.getOrNull()
            if(cfg==null || cfg.size!=5 || cfg[0]!=host.text.toString() || cfg[3]!=invited.substringAfterLast("|")){
                show("Invitation unavailable · check device limit");return
            }
            runCatching{
                val size=560
                val b=com.google.zxing.qrcode.QRCodeWriter().encode(code,com.google.zxing.BarcodeFormat.QR_CODE,size,size)
                val bitmap=Bitmap.createBitmap(IntArray(size*size){i->if(b[i%size,i/size])android.graphics.Color.BLACK else android.graphics.Color.WHITE},size,size,Bitmap.Config.ARGB_8888)
                val image=android.widget.ImageView(ctx).apply{adjustViewBounds=true;setImageBitmap(bitmap)}
                val dialog=AlertDialog.Builder(ctx).setTitle("Link a device   ·   5 minutes")
                    .setMessage("Scan once from DU calls on your other device. Keep this code private.")
                    .setView(image).setPositiveButton("Close",null).create()
                dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                dialog.show()
                main.postDelayed({if(!isDestroyed && dialog.isShowing)dialog.dismiss()},300000)
            }.onFailure{show("Could not display this invitation")}
        }
    }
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
        if(internet84){
            val danger=title=="End"
            textSize=14f;setTextColor(if(danger)0xffffa69c.toInt() else mint76)
            background=shape76(if(danger)0xff39232e.toInt() else slate76,if(danger)0xff744055.toInt() else line76,14)
        }else{
            setTextColor(skin.accent);background=CameraLayout21.face(this@IslandLanCallActivity,false,skin.corners,skin)
        }
        if(Glass93.on(context)&&title!="End")background=Glass93.action(context)
        setOnClickListener{IslandPhone78.feedback(this);fn()}
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        Cloud84.init(this)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setBackgroundColor(night76)
            setPadding(dp(10),dp(24),dp(10),dp(16))
        }
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root){v,insets->
            val edges=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                androidx.core.view.WindowInsetsCompat.Type.ime() or androidx.core.view.WindowInsetsCompat.Type.displayCutout())
            val ime=insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())
            if(keyboard78!=ime){
                keyboard78=ime
                if(inGroup79() || (::video78.isInitialized && video78.accepted))arrange()
            }
            v.setPadding(edges.left+dp(8),edges.top+dp(5),edges.right+dp(8),edges.bottom+dp(5))
            insets
        }
        setContentView(root)
        status=TextView(this).apply{
            textSize=14f;setTextColor(mint76);minHeight=dp(34);maxLines=3;pad76(9,2)
            gravity=Gravity.CENTER_VERTICAL;accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        root.addView(status)
        val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val wrap=row76(true)
        val dashboard=row76(true)
        wrap.add76(dashboard);wrap.add76(body)
        setup=ScrollView(this).apply{addView(wrap)}
        root.addView(setup,LinearLayout.LayoutParams(-1,0,1f))
        fun field(label:String)=EditText(this).apply{
            hint=label;setSingleLine();setTextColor(skin.ink);setHintTextColor(skin.accent);textSize=16f
            body.addView(this,LinearLayout.LayoutParams(-1,dp(56)))
        }
        fun button(title:String,fn:()->Unit)=action(title,fn).also{body.addView(it,LinearLayout.LayoutParams(-1,-2))}
        body.addView(TextView(this).apply{
            text="More call options   ·   DU 93"
            setTextColor(skin.ink);textSize=15f
        })
        wifiOnly=profile.getBoolean("wifi77",!internet84)
        key=field("Paste a private Phone invitation").apply{inputType=android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD;isSaveEnabled=false
            if(Build.VERSION.SDK_INT>=26)importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO}
        val saved=if(internet84)null else runCatching{Device75.parse(profile.getString("profile",""),"phone")}.getOrNull()
        host=field("Server · set by invitation").apply{if(internet84)visibility=View.GONE;isFocusable=false;setText(saved?.get(0).orEmpty())}
        account=field("My handle · set by invitation").apply{if(internet84)visibility=View.GONE;isFocusable=false;setText(saved?.get(1).orEmpty())}
        target=field("Person to call · DU handle").apply{setText(intent.getStringExtra("target") ?: prefs.getString("phone.appCall.target",""))}
        button("Choose a contact"){startActivity(Intent(this,IslandContactsSearch68Activity::class.java))}
        val importance=button("Priority · Normal"){}
        importance.setOnClickListener{
            val choices=listOf("Normal","Important","Urgent")
            pick76("Recipient controls urgent alerts",choices){priority76=choices[it];importance.text="Priority · "+priority76}
        }
        body.removeView(key);body.removeView(target)
        textMode=button("Start with voice muted · Off"){textOnly=!textOnly;refresh()}.apply{tag="du77_muted"}
        pairButton=button("Pair my second device"){pairDevice()}
        button("Diagnostics"){diagnostics()}
        button("Privacy and deletion"){session75.privacy()}
        button("Caption language · download over Wi-Fi"){
            if(isWifi())session75.speech.choose92() else show("Connect to Wi-Fi to download the model")
        }
        button("Translation · choose language"){session75.speech.languages()}
        button("Test microphone, speaker and network"){readiness()}
        displayName=field("Display name").apply{setText(prefs.getString("phone.appCall.displayName",""))}
        callPurpose=field("Call purpose · optional")
        button("Choose caller photo"){
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),711)
        }
        call=LinearLayout(this)
        root.addView(call,LinearLayout.LayoutParams(-1,0,1f))
        controls=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        call.addView(controls)
        voice=TextView(this).apply{setTextColor(if(internet84)hint76 else skin.ink);textSize=14f;gravity=Gravity.CENTER;maxLines=3;if(internet84)pad76(4,5)}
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
            3->info76("Participants","You · "+person84(mine)+"\nCaller · "+person84(remote()))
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
        pulse85=type76("Call controls",14,mint76,true).apply{
            tag="du85_pulse";visibility=View.GONE;gravity=Gravity.CENTER;maxLines=2
            background=shape76(0xff0a2d33.toInt(),0xff24616a.toInt(),28)
            tap76{options85()}
        }
        controls.add76(pulse85,h=56,m=3)
        controls.addView(tabs76)
        filesBtn86=btn76("Files   ·   Send or open"){documents86()}
        filesBtn86.visibility=View.GONE
        controls.add76(filesBtn86,h=44,m=2)
        prompt76=action(""){screen76()}.apply{maxLines=3;textSize=14f}
        controls.addView(prompt76)
        business=action(""){businessInfo()}.apply{maxLines=3;textSize=14f}
        controls.addView(business)
        fun row(vararg items:TextView){
            val r=LinearLayout(this)
            items.forEach{r.addView(it,LinearLayout.LayoutParams(0,-2,1f).apply{if(internet84)setMargins(dp(2),dp(2),dp(2),dp(2))})}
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
        upgrade78=btn76("Video"){video78.entry()}.apply{tag="du78_upgrade";visibility=View.GONE}
        row(upgrade78,caption,notes,action("Privacy"){session75.privacy()})
        live=DuLiveText(this)
        session75=DuSession75(this,live)
        IslandInCallService.listeners.add(phoneListener)
        session75.speech.restore()
        video78=Video78()
        meeting79=Meeting79(this,session75.speech)
        planner80=Planner80(this)
        root.addView(planner80.root,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(meeting79.stage.root,LinearLayout.LayoutParams(-1,0,1f))
        call.addView(video78.stage.root,0)
        call.addView(live.panel)
        files86=row76(true)
        call.addView(files86)
        arrange()
        IslandAppCallState.attach(this)
        body.visibility=View.GONE
        desk77=Desk77(dashboard,body)
        desk77?.render(0)
        current77=manager77.activeNetwork
        runCatching{manager77.registerDefaultNetworkCallback(monitor77)};signal89.watch()
        show(if(saved==null)"Set up your DU calling account" else "Sign in with your saved device")
        if(internet84){account84()}else if(saved!=null && profile.getBoolean("auto77",false) && profile.getBoolean("retry77",true)){
            wanted77=true
            connect(true,true)
        }
        refresh()
        openPage(intent)
    }
    private var pendingWidget90:Pair<Long,String>?=null
    private fun consumeWidget90(){
        val (session,mode)=pendingWidget90?:return
        pendingWidget90=null
        if(!active()||session<=0||session!=IslandAppCallState.startedAt||Call76.locked(this))return
        video78.widget90(mode)
    }
    private fun openPage(i:Intent){
        i.getStringExtra("control90")?.let{mode->
            pendingWidget90=i.getLongExtra("session",0L) to mode
            i.removeExtra("control90")
            if(visible78)consumeWidget90()
            return
        }
        if(internet84){
            val mode=i.getStringExtra("page")
            if(mode=="pickVideo86"&&link==null){
                i.removeExtra("page")
                edit76("DU video call","","DU number or @username",28){value->
                    if(link==null&&value.isNotBlank()){
                        target.setText(value)
                        if(registered)direct78() else nextCall84="video84"
                    }
                }
            }
            if(mode=="answer84"||mode=="ring84"){
                val rid=i.getStringExtra("ring84").orEmpty()
                i.removeExtra("page")
                if(rid.isBlank() || Pulse87.prefs(this).getString("ring","")!=rid)return
                if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true)}
                if(mode=="answer84"){
                    requestedAnswer84=rid
                    if(link?.id==rid&&pending!=null){requestedAnswer84="";answerNow()}
                }
                Cloud84.speed()
            }
            if(mode=="voice84"||mode=="video84"){
                nextCall84=if(mode=="video84"&&i.getBooleanExtra("widgetVideo90",false))"widgetVideo90" else mode
                i.removeExtra("page")
                if(registered)pickMode84()
            }
        }
        if(i.getBooleanExtra("checkSecureInvites",false))connect(true)
        when(i.getStringExtra("page")){
            "meetings"->if(link==null && !inGroup79()){
                planner80.open(i.getStringExtra("private80").orEmpty());i.removeExtra("private80")
            }
            "setup"->if(link==null)guide() else diagnostics()
            "diagnostics"->diagnostics()
            "privacy"->session75.privacy()
        }
    }
    private lateinit var files86:LinearLayout
    private lateinit var filesBtn86:TextView
    private var docs86=false
    private var filePeer86=""
    private val share86 by lazy{Share86(this){j,f->
        val p=remote()
        if(!active()||!internet84||filePeer86!=p||p.isBlank()||Cloud84.me.isBlank()){
            f.delete();show("Call changed · file not sent")
        }else{
            Mail86.send(compose86(listOf(Cloud84.me,p),kind="file").put("text",j.str("text")).put("mime",j.str("mime")),f)
            show("Queued in DU Messages");main.postDelayed({if(docs86&&remote()==p)documents86()},600)
        }
    }}
    private fun documents86(){
        val person=remote()
        if(!active()||!internet84||Cloud84.handle(person).isEmpty()||Cloud84.me.isBlank()){
            show("Use Files in a DU internet call");return
        }
        val room=peerRoom86(listOf(Cloud84.me,person))
        if(Private93.hidden(this,Cloud84.me,room)){
            docs86=false;files86.removeAllViews();arrange()
            show("Open the protected conversation in Messages to use files")
            return
        }
        fun pick(){filePeer86=person;share86.pick("file")}
        Mail86.init(this);Mail86.kick()
        Mail86.async{
            val files=Mail86.list(room,500).filter{it.str("kind")=="file"&&!it.optBoolean("deleted")}.reversed()
            Mail86.ui{
                if(!active()||remote()!=person||isDestroyed||isFinishing)return@ui
                if(resources.configuration.screenWidthDp<620){
                    pick76("Files with "+person.duName86(),listOf("Send a document or media")+files.map{it.str("text")}){n->
                        if(remote()==person&&active()&&!Private93.hidden(this,Cloud84.me,room)){
                            if(n==0)pick() else share86.preview(files[n-1])
                        }
                    }
                    return@ui
                }
                docs86=true;files86.removeAllViews()
                files86.add76(type76("DU    /    FILES",13,mint76,true),h=36)
                val toolbar=row76()
                toolbar.add76(btn76("Send"){pick()},0,46,1f,2)
                toolbar.add76(btn76("Close"){docs86=false;files86.removeAllViews();arrange()},0,46,1f,2)
                files86.add76(toolbar)
                files86.add76(btn76("Refresh files"){documents86()},h=44)
                val box=row76(true)
                files86.addView(ScrollView(this).apply{addView(box)},LinearLayout.LayoutParams(-1,0,1f))
                if(files.isEmpty())box.add76(type76("Send an original file to share it in this chat.",14,ice76))
                files.forEach{item->
                    box.add76(btn76(item.str("text")){
                        Mail86.fetch(item){file->
                            if(active()&&docs86&&remote()==person&&!isDestroyed&&!Private93.hidden(this,Cloud84.me,room)){
                                box.removeAllViews()
                                box.add76(type76(item.str("text"),13,ice76,true))
                                box.add76(share86.previewView(item,file))
                                box.add76(btn76("Open full view"){share86.preview(item)})
                            }
                        }
                    },h=55,m=3)
                }
                arrange()
            }
        }
    }
    private fun arrange(current:android.content.res.Configuration=resources.configuration){
        if(planning80()){status.visibility=View.GONE;return}
        val wide=current.screenWidthDp>=620 && current.screenHeightDp>=330
        if(inGroup79()){
            status.visibility=View.GONE
            meeting79.stage.resize(wide || current.screenWidthDp>current.screenHeightDp,keyboard78)
            return
        }
        val watching=::video78.isInitialized && video78.accepted
        val small=pip78()
        val style88=profile.getInt(if(current.screenWidthDp>=620)"open88" else "cover88",0)
        val split=when{
            small->false
            wide&&docs86->true
            style88==1&&current.screenHeightDp>=550->false
            style88 in 2..4&&current.screenWidthDp>=540->true
            else->wide || (watching && current.screenWidthDp>current.screenHeightDp)
        }
        call.orientation=if(split)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        call.layoutDirection=if(split&&style88==4)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        for(i in 0 until call.childCount)call.getChildAt(i).layoutDirection=View.LAYOUT_DIRECTION_LOCALE
        controls.visibility=if(watching || small)View.GONE else View.VISIBLE
        status.visibility=if(small || watching)View.GONE else View.VISIBLE
        files86.visibility=if(docs86&&active()&&wide&&!small)View.VISIBLE else View.GONE
        files86.layoutParams=LinearLayout.LayoutParams(0,-1,.47f)
        live.panel.visibility=if(small)View.GONE else View.VISIBLE
        live.video78(watching,keyboard78 && !split)
        controls.layoutParams=if(split)LinearLayout.LayoutParams(0,-1,0.43f) else LinearLayout.LayoutParams(-1,-2)
        val ratio=when{split->.54f;keyboard78->.40f;else->.57f}
        if(::video78.isInitialized){
            video78.stage.root.visibility=if(watching)View.VISIBLE else View.GONE
            video78.stage.root.layoutParams=when{
                small->LinearLayout.LayoutParams(-1,-1)
                split->LinearLayout.LayoutParams(0,-1,ratio)
                else->LinearLayout.LayoutParams(-1,0,ratio)
            }
            video78.stage.compact(small,keyboard78 && !split)
        }
        live.panel.layoutParams=when{
            split->LinearLayout.LayoutParams(0,-1,if(watching)1f-ratio else .57f)
            else->LinearLayout.LayoutParams(-1,0,if(watching)1f-ratio else 1f)
        }
    }
    override fun onConfigurationChanged(config:android.content.res.Configuration){super.onConfigurationChanged(config);arrange(config);desk77?.resize(config.screenWidthDp);if(planning80())planner80.render()}
    override fun onNewIntent(i:Intent){super.onNewIntent(i);if(link==null)i.getStringExtra("target")?.let{target.setText(it)};openPage(i)}
    override fun onBackPressed(){if(planning80())planner80.back() else if(video78.accepted && pipAvailable78())floating78() else if(internet84 && link==null && !inGroup79())finish() else if(registered || link!=null)moveTaskToBack(true) else super.onBackPressed()}
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==8610){video78.consent86(if(resultCode==RESULT_OK)data else null);return}
        if(requestCode==8601||requestCode==8602){if(resultCode==RESULT_OK)share86.result(requestCode,data);return}
        if(requestCode==831 || requestCode==832){
            planner80.desk83.documents.result(requestCode,if(resultCode==RESULT_OK)data?.data else null);return
        }
        if(requestCode==823){planner80.export82.result(if(resultCode==RESULT_OK)data?.data else null);return}
        if(requestCode==792){meeting79.result(resultCode,data);return}
        if(requestCode==712)live.result(if(resultCode==RESULT_OK)data?.data else null)
        if(requestCode==711 && resultCode==RESULT_OK && data?.data!=null) runCatching {
            val size=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            contentResolver.openInputStream(data.data!!).use{BitmapFactory.decodeStream(it,null,size)}
            val opts=BitmapFactory.Options().apply{while(maxOf(size.outWidth,size.outHeight)/inSampleSize.coerceAtLeast(1)>512)inSampleSize=inSampleSize.coerceAtLeast(1)*2}
            val raw=contentResolver.openInputStream(data.data!!).use{BitmapFactory.decodeStream(it,null,opts)}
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
        if(internet84)return Relay85.servers()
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
        if(link!=null || move.busy || inGroup79())return
        if(::planner80.isInitialized)planner80.offline()
        wanted77=false;retries77=0;main.removeCallbacks(reconnect77)
        profile.edit().putBoolean("auto77",false).apply()
        number77="";owner77="";modern77=false;devices77=org.json.JSONArray();dial77.clear()
        if(internet84){stamp84++;opening84=false;Cloud84.detach()}
        val ws=socket;socket=null;ws?.close()
        registered=false;connected=false;turn=null;wake=false;count=0;issuer=false
        dropPair();DuDirectory.clear()
        key.text.clear();IslandAppCallState.update(IslandAppCallState.Stage.IDLE)
        show("Disconnected");refresh()
    }
    internal fun forgetServer(){
        if(link!=null || move.busy || inGroup79()){show("Finish this call or move first");return}
        disconnect()
        MeetingReminder80.update(this,emptyList())
        Reports81.clear(this);Minutes82.clear(this);planner80.calendar82.forget();Follow83.update(this,mine,emptyList())
        profile.edit().remove("profile").apply()
        prefs.edit().remove("phone.appCall.handle").remove("phone.appCall.target")
            .remove("phone68.search").remove("phone68.recent").apply()
        target.text.clear();account.text.clear();host.text.clear();invited="";mine=""
        show("Connection details and local contact searches cleared");desk77?.render(0)
    }
    private fun connect(savedOnly:Boolean=false,retry77:Boolean=false){
        if(((link!=null || inGroup79()) && !retry77) || move.busy || (savedOnly && (registered || socket!=null)))return
        if(internet84){account84();return}
        val ticket=if(savedOnly)"" else key.text.toString().trim()
        val cfg=runCatching{Device75.parse(ticket.ifBlank{profile.getString("profile","").orEmpty()},"phone")}.getOrNull()
        if(cfg==null){show("Scan or paste a phone invitation from DU Call Server 6.3.1");return}
        if(wifiOnly && !isWifi()){show("Connect to Wi-Fi first");return}
        if(!retry77)disconnect()
        wanted77=ticket.isEmpty() && profile.contains("profile")
        main.removeCallbacks(reconnect77)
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
                            send(Device75.hello(cfg,e.getString("nonce"),Build.VERSION.SDK_INT>=26 && permission())
                                .put("video78",true).toString())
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
                        if(code==1008){wanted77=false;profile.edit().putBoolean("auto77",false).apply()}
                        else later77()
                        planner80.offline()
                        if(code==1008){MeetingReminder80.update(this@IslandLanCallActivity,emptyList());Follow83.update(this@IslandLanCallActivity,mine,emptyList())}
                        meeting79.offline(code!=1008 && profile.getBoolean("retry77",true))
                        session75.pause()
                        if(move.busy)move.cancel()
                        if(link!=null && !active())endCall(false)
                        if(link==null && !inGroup79())IslandAppCallState.update(IslandAppCallState.Stage.IDLE)
                        show(if(active())"Server offline · direct call continues" else if(code==1008)"Check invitation or wait a minute" else "Offline · check server and invitation")
                        refresh()
                    }
                }
                override fun onError(ex:Exception?){if(this@IslandLanCallActivity.socket===this)show("Could not verify server or network")}
            }
            ws.setSocketFactory(Device75.pinned(cfg[3]))
            ws.setConnectionLostTimeout(12)
            socket=ws;ws.connect();show("Verifying encrypted server…");desk77?.update()
            main.postDelayed({
                if(ws===socket && !registered){
                    socket=null;ws.close();connected=false;later77()
                    show("Server did not answer · check address and network");refresh()
                }
            },if(inGroup79())8500L else 18000L)
        }.onFailure{socket=null;later77();show("Could not connect to the server");refresh()}
    }
    private fun sendStatus(){
        if(registered)relay(JSONObject().put("type","status").put("busy",link!=null || move.busy || inGroup79())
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
            "Last media check · "+trace77,
            "ICE restarts requested · "+restarts77,
            if(internet84)"DU Cloud · "+if(registered)"authenticated" else "offline" else "Pinned server · "+if(registered)"authenticated · $count devices" else "disconnected",
            (if(internet84)"Incoming call listener · " else "Invitation receiver · ")+if(wake)"connected · test alert" else "offline",
            "TURN · "+if(internet84)"direct ICE · STUN" else if(turnServers().isEmpty())"no valid credential" else "credential valid · relay untested",
            "Telecom · "+if(IslandAppTelecomService.current?.registered75()==true)"registered for this call" else "no registered call",
            "Media packets · "+if(audioReady)"confirmed" else "unconfirmed",
            "Handoff · "+if(canMove())"ready" else "requires verified pair and active media",
            speech.selected92+" model · "+if(speech.ready)"loaded" else "unavailable",
            "Translation · "+when{speech.language.isBlank()->"off";speech.translating->speech.language+" tested";else->"unavailable offline"},
            "Purpose signing · "+if(registered && issuer)"enabled by operator" else "unavailable"
        ).joinToString("\n")
        AlertDialog.Builder(this).setTitle("Device diagnostics").setMessage(report).setPositiveButton("Close",null)
            .setNeutralButton("Refresh"){_,_->diagnostics()}.show()
    }
    private fun guide(){
        if(internet84){
            info76("Internet calls","Your DU number appears automatically. Tap it to copy. Enter nine digits to call another DU user.\n\nChoose Alerts to receive calls in the background. Allow notifications and full-screen calls in Android settings. Mobile data charges may apply.\n\nSave your private recovery key from My account. Keep it separate from your public number. DU cannot call emergency numbers.")
            return
        }
        val steps=arrayOf("1   Allow notifications","2   Test microphone and speaker","3   Connect with phone invitation",
            "4   Choose speech model · up to 43 MB","5   Select translation language","6   Pair another device","7   Check diagnostics",
            "8   Review privacy and retention")
        AlertDialog.Builder(this).setTitle("Set up private calls").setItems(steps){_,i->
            if(link!=null || move.busy)return@setItems
            when(i){
                0->if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),751) else
                    startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName))
                1->readiness()
                2->if(registered)diagnostics() else connect()
                3->if(isWifi())session75.speech.choose92() else show("Connect to Wi-Fi to download the speech model")
                4->session75.speech.languages()
                5->if(registered && pair==null)pairDevice() else diagnostics()
                6->diagnostics()
                7->session75.privacy()
            }
        }.show()
    }
    private fun relay(e:JSONObject)=runCatching{if(internet84)return@runCatching send84(e)
        val ws=socket ?: return@runCatching false
        if(!ws.isOpen)false else {ws.send(e.toString());true}}.getOrDefault(false)
    private fun permission()=checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
    private fun requireMic():Boolean{
        if(permission())return true
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),710)
        show("Allow the microphone, or choose text only");return false
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(code,permissions,grants)
        if(code==851){if(grants.firstOrNull()==PackageManager.PERMISSION_GRANTED)hub85.contacts();return}
        if(code==852){show("Tap Voice message again to start");return}
        if(code==840){if(grants.firstOrNull()==PackageManager.PERMISSION_GRANTED)people84.match() else show("Contacts permission off");return}
        if(code==841){if(grants.firstOrNull()==PackageManager.PERMISSION_GRANTED)callAlerts84() else show("Notifications are off · open Settings to allow calls");return}
        if(code==834){planner80.permission83();return}
        if(code==822){planner80.calendar82.permission();return}
        if(code==805 && planning80()){Follow83.update(this,mine,planner80.all83);planner80.render();return}
        if(code==791){meeting79.permission(grants.firstOrNull()==PackageManager.PERMISSION_GRANTED);return}
        if(code==780 && ::video78.isInitialized)video78.permissionResult(grants.firstOrNull()==PackageManager.PERMISSION_GRANTED)
        if(code==710){sendStatus();show(if(permission())"Microphone ready · tap again to continue" else "Choose text only to continue")}
    }
    private fun prepare(audio:Boolean):PeerConnectionFactory{
        val f=factory ?: run{
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(applicationContext).createInitializationOptions())
            val module=org.webrtc.audio.JavaAudioDeviceModule.builder(applicationContext)
                .setSampleRate(48000)
                .setUseHardwareAcousticEchoCanceler(media85.getBoolean("EchoCancellation",true) &&
                    org.webrtc.audio.JavaAudioDeviceModule.isBuiltInAcousticEchoCancelerSupported())
                .setUseHardwareNoiseSuppressor(media85.getBoolean("NoiseSuppression",true) &&
                    org.webrtc.audio.JavaAudioDeviceModule.isBuiltInNoiseSuppressorSupported())
                .setSamplesReadyCallback{sample->session75.speech.samples(sample)}.createAudioDeviceModule()
            try{PeerConnectionFactory.builder().setAudioDeviceModule(module)
                .setVideoEncoderFactory(org.webrtc.DefaultVideoEncoderFactory(null,true,true))
                .setVideoDecoderFactory(org.webrtc.DefaultVideoDecoderFactory(null))
                .createPeerConnectionFactory().also{factory=it}}
            finally{module.release()}
        }
        if(audio && mic==null){
            source=f.createAudioSource(MediaConstraints().apply{
                for(option in listOf("EchoCancellation","NoiseSuppression","AutoGainControl"))
                    optional.add(MediaConstraints.KeyValuePair("goog"+option,media85.getBoolean(option,true).toString()))
            })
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
                out.put("video78",initial78!=null).put("priority",priority76).put("questions",screening76)
                out.put("name",displayName.text.toString().take(80)).put("purpose",purpose)
                    .put("photo",selectedPhoto)
            }
            relay(out)
        },::data,::changed,::failed,turnServers(),voiceCap90=media85.getInt("voiceCap90",48000))
    }
    private fun handle(e:JSONObject){
        when(e.optString("type")){
            "plan80"->if(registered)planner80.event(e)
            "group79"->if(registered && generation79)meeting79.event(e)
            "registered"->{
                if(e.optInt("protocol")!=75 || e.optString("account")!=mine){disconnect();show("Check your DU Call Server version");return}
                screening76=e.optBoolean("questions")
                wanted77=true;retries77=0;joins77++
                generation79=e.optInt("generation")>=79
                modern77=e.optInt("generation")>=77
                owner77=e.optString("owner",mine);number77=e.optString("number")
                if(profile.getString(if(internet84)"cloud84" else "profile","")!=invited){Reports81.clear(this);Minutes82.clear(this);planner80.calendar82.forget();Follow83.update(this,mine,emptyList())}
                profile.edit().putString(if(internet84)"cloud84" else "profile",invited).putBoolean("auto77",true).apply()
                prefs.edit().putString("phone.appCall.handle",mine).apply()
                key.text.clear();issuer=e.optBoolean("business");refreshTurn(e)
                registered=true;DuDirectory.online=true
                planner80.registered(e.optInt("generation")>=83)
                groupRelay79(JSONObject().put("type","visible80").put("on",visible78))
                if(inGroup79())meeting79.rejoin()
                else if(link==null)IslandAppCallState.update(IslandAppCallState.Stage.SERVER_PAIRED)
                show(if(internet84)"DU Cloud connected" else "Connected   ·   @$mine");sendStatus();refresh()
                link?.let{leg->if(active() && !leg.open)main.postDelayed({recover77(leg)},800)}
            }
            "devices77"->if(registered && modern77){devices77=e.getJSONArray("list");desk77?.deviceList()}
            "link77"->if(registered && modern77 && owner77==mine)desk77?.invitation(e.optString("code"))
            "renew"->{refreshTurn(e);desk77?.update()}
            "reported"->show("Purpose reported to server operator")
            "presence"->{
                count=e.optInt("devices");wake=e.optBoolean("wake");DuDirectory.push.clear()
                DuDirectory.available.clear();DuDirectory.busy.clear();DuDirectory.devices.clear()
                dial77.clear()
                videoPeers78.clear();groupPeers79.clear()
                val list=e.getJSONArray("list")
                for(i in 0 until list.length()){
                    val item=list.getJSONObject(i)
                    val h=item.getString("handle")
                    if(item.optBoolean("group79"))groupPeers79.add(h)
                    if(item.optBoolean("video78"))videoPeers78.add(h)
                    val num=item.optString("number")
                    if(num.matches(Regex("DU-[0-9]{9}")))dial77[num]=h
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
                if(kind in setOf("recheck","restart_offer","restart_answer")){
                    if(!modern77 || leg==null || leg!==link || !active() || moving())return
                    if(kind=="recheck"){
                        if(leg.origin77 && leg.restart77(turnServers()))restarts77++
                    }else{
                        if(kind=="restart_offer")leg.refresh77(turnServers())
                        leg.accept(e)
                    }
                    return
                }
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
                if(inGroup79()){bye(id,who);return}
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
                        if(internet84)CloudReceiver84.progress90(id,"received")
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
                            if(internet84 && ringtone?.isPlaying==true)CloudReceiver84.progress90(id,"ringing")
                        }
                        telecom(IslandAppTelecomService.START_INCOMING)
                        show((if(urgent76)"URGENT · " else if(e.optString("priority")=="Important")"Important · " else "")+(if(e.optBoolean("video78"))"Video request · answer with camera off · "+person84(who) else "Incoming DU call · "+person84(who)));startTimeout(id);sendStatus();refresh()
                    }else bye(id,who)
                }
            }
        }
    }
    private fun bye(id:String,who:String){
        relay(JSONObject().put("type","rtc").put("kind","bye").put("id",id).put("to",who))
    }
    private fun startCall(video:Boolean?=null){
        if(inGroup79())return
        val raw=target.text.toString().trim()
        if(internet84){
            if(!registered){show("Wait for DU Cloud to connect");account84();return}
            if(raw.startsWith("@")){
                Cloud84.api("directory",JSONObject().put("nick",raw.drop(1)),{
                    if(!isDestroyed&&target.text.toString().trim()==raw&&link==null){
                        target.setText(Cloud84.label(it.getString("h")));startCall(video)
                    }
                },{show(it)})
                return
            }
            val id84=Cloud84.handle(raw)
            if(id84.isEmpty()||id84==mine){show("Enter someone else’s nine-digit DU number");return}
            cloudPeer84(id84)
            target.setText(Cloud84.label(id84))
        }
        val code=target.text.toString().trim().replace(" ","").uppercase(java.util.Locale.ROOT).removePrefix("DU-")
        val who=if(!raw.startsWith("@") && code.matches(Regex("[0-9]{9}")))dial77["DU-"+code].orEmpty() else raw.removePrefix("@")
        if(wifiOnly && !isWifi()){show("Wi-Fi only · connect to Wi-Fi first");return}
        if(who==pair?.handle){show("Choose someone other than your paired device");return}
        if(!registered || who !in DuDirectory.available || move.busy || link!=null){
            show("Choose an available DU number or @handle");return
        }
        if(video!=null && who !in videoPeers78){show("Video needs Camera 92 or later open on both phones and Server 6.3.1");return}
        if(!textOnly && !requireMic())return
        initial78=video
        prefs.edit().putString("phone.appCall.target",who)
            .putString("phone.appCall.displayName",displayName.text.toString().take(80)).apply()
        book=DuJournal(newDuId());live.bind(book);session75.bind(book)
        if(internet84)Cloud84.record(who,book.call,if(video==null)"Outgoing" else "Video")
        runCatching{
            val outgoing=make(book.call,who,"call",!textOnly)
            clear76();ready76=screening76
            progress90=0
            if(internet84)Receipts952.start(book.call)
            link=outgoing
            if(textOnly)outgoing.listenOnly()
            IslandAppCallState.update(IslandAppCallState.Stage.CONNECTING,who)
            applyMute();telecom(IslandAppTelecomService.START_OUTGOING)
            outgoing.offer()
            sendStatus();startTimeout(book.call)
            show("Calling "+person84(who)+"…")
        }.onFailure{endCall(false);show("Unable to start media")}
    }
    private fun startTimeout(id:String){
        main.postDelayed({if(link?.id==id && !active()){endCall(true);show("Call timed out")}},45000)
    }
    internal fun canAnswer()=pending!=null && link!=null && (textOnly || permission())
    internal fun answerNow():Boolean{
        val answerStart93=SystemClock.elapsedRealtime()
        val offer=pending ?:return false
        val current=link ?:return false
        if(!textOnly && !requireMic())return false
        return runCatching{
            if(!textOnly){prepare(true);current.addVoice(requireNotNull(mic))}
            if(internet84){CloudReceiver84.progress90(current.id,"answering");Pulse87.timeline89(this,current.id,"Answered");Cloud84.record(current.handle,current.id,"Answered");CloudReceiver84.dismiss(this)}
            clear76();pending=null;silenceRingtone();refresh()
            IslandAppCallState.update(IslandAppCallState.Stage.CONNECTING,current.handle)
            applyMute()
            current.accept(offer);heldIce.forEach(current::accept);heldIce.clear()
            if(internet84&&!textOnly)current.firstAudio92{Pulse87.timeline89(this,current.id,"Answer to decoded audio · "+(SystemClock.elapsedRealtime()-answerStart93)+" ms")}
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
            if(internet84){
                Receipts952.connected(leg.id)
                started85.getOrPut(leg.id){
                    power93[leg.id]=SignalLights.read(this);SystemClock.elapsedRealtime()
                }
                breaks88.getOrPut(leg.id){Gaps88(routeCount83)}.update(true)
                IslandAppCallState.reconnect88=0L
                main.removeCallbacks(scan85);main.post(scan85)
            }
            wasOpen=true;trace77="Data channel connected"
            val fresh=!active()
            Call76.mark(this,"Connected")
            IslandAppCallState.update(IslandAppCallState.Stage.ACTIVE,leg.handle)
            leg.audible=!held
            if(fresh)IslandAppTelecomService.current?.mediaConnected()
            show("Connected · "+person84(leg.handle))
            session75.mute(IslandAppCallState.muted);live.retry();checkMedia(leg)
            val start=initial78;initial78=null
            if(start!=null)main.postDelayed({if(leg===link && active() && video78.idle)video78.request(start)},600)
        }else if(!leg.open && wasOpen){
            wasOpen=false;audioReady=false;session75.pause();move.cancel()
            breaks88[leg.id]?.update(false)
            if(internet84)IslandAppCallState.reconnect88=SystemClock.elapsedRealtime()
            show("Reconnecting · undelivered messages kept")
            for(delay in listOf(1200L,7600L,16500L))main.postDelayed({recover77(leg)},delay)
            main.postDelayed({if(link===leg && !leg.open)failed(leg)},30000)
        }
        refresh()
    }
    private fun checkMedia(leg:DuRtcLeg){
        if(link!==leg || !leg.open || mic==null || !permission())return
        leg.checkAudio{ok->
            if(link===leg && leg.open){
                audioReady=ok
                if(ok)trace77=leg.path77.ifEmpty{"WebRTC"}+" · audio received"
                refresh()
                if(!ok)main.postDelayed({checkMedia(leg)},1200)
            }
        }
    }
    private fun failed(leg:DuRtcLeg){
        if(leg===parked85?.leg){drop85(false);return}
        when(leg){
            pair->dropPair()
            move.spare->move.cancel()
            link->{endCall(false);show("Call ended")}
        }
    }
    private fun data(leg:DuRtcLeg,e:JSONObject){
        val type=e.optString("type")
        if(leg===parked85?.leg&&type=="end"){drop85(false);return}
        if(leg===pair && type=="verified"){checkedThere=true;refresh();return}
        if(type.startsWith("move_")){
            if(leg===link || (leg===pair && paired()) || leg===move.spare)move.event(leg,e)
            return
        }
        if(leg!==link || e.optString("call")!=book.call)return
        if(type=="du78"){if(active() && leg===link)video78.event(e);return}
        if(type=="end"){endCall(false);show("Peer ended the call")}
        else if(active() && type.startsWith("du75_"))session75.event(e)
        else if(active())live.event(e)
    }
    private fun canMove()=active() && (!::video78.isInitialized || video78.idle) && pair?.handle!=remote() && !held && paired() && registered && audioReady && permission() &&
        pair?.handle.orEmpty() in DuDirectory.available && pair?.handle.orEmpty() in DuDirectory.devices &&
        remote() in DuDirectory.devices && book.unsent().isEmpty() && link?.open==true
    private fun refresh(){
        if(!::live.isInitialized || !::session75.isInitialized)return
        incoming85()
        if(::filesBtn86.isInitialized)filesBtn86.visibility=if(internet84&&active())View.VISIBLE else View.GONE
        if(internet84)DeskWidget86.refresh(this)
        if(::pulse85.isInitialized)pulse85.visibility=if(internet84&&active())View.VISIBLE else View.GONE
        if(planning80() && (link!=null || inGroup79())){
            if(!inGroup79())meeting79.cancel80("")
            planner80.close();return
        }
        if(planning80()){
            status.visibility=View.GONE;setup.visibility=View.GONE;call.visibility=View.GONE;return
        }
        if(inGroup79()){
            status.visibility=View.GONE;setup.visibility=View.GONE;call.visibility=View.GONE
            meeting79.redraw();return
        }
        val eligible=active() && !moving() && liveChannel() && IslandInCallService.active()==null
        if(::video78.isInitialized){
            video78.check()
            if(video78.accepted!=(video78.stage.root.visibility==View.VISIBLE))arrange()
            upgrade78.visibility=if(eligible && (remote() in videoPeers78 || !video78.idle))View.VISIBLE else View.GONE
            upgrade78.text=video78.label()
        }
        caption.visibility=if(eligible && session75.speech.ready)View.VISIBLE else View.GONE
        caption.text=if(session75.requested)"Stop captions" else "Captions"
        notes.visibility=if(eligible)View.VISIBLE else View.GONE
        business.visibility=if(businessDetail.isNotBlank())View.VISIBLE else View.GONE
        business.text=IslandAppCallState.purposeStatus+" · Details\n"+IslandAppCallState.callPurpose
        if(link==null)desk77?.update()
        setup.visibility=if(link==null)View.VISIBLE else View.GONE
        call.visibility=if(link==null)View.GONE else View.VISIBLE
        textMode.text="Start with voice muted · "+if(textOnly)"On" else "Off"
        pairButton.text=if(paired())"Paired · @"+pair?.handle+" · Unpair" else if(pair!=null)"Cancel pairing" else "Pair my second device"
        pairButton.visibility=if(internet84)View.GONE else View.VISIBLE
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
        if(inGroup79()){meeting79.systemMute(value);return}
        if(value!=systemMuted)IslandAppCallState.controlDevice="Android Telecom"
        systemMuted=value;applyMute()
    }
    internal fun islandToggleMute()=runOnUiThread{
        if(inGroup79()){meeting79.button("mic");return@runOnUiThread}
        if(systemMuted || textOnly || held){show("Check system mute, hold and text-only settings");return@runOnUiThread}
        muted=!muted;IslandAppCallState.controlDevice="Phone";applyMute();DeskWidget86.refresh(this,true)
    }
    internal fun hold(value:Boolean):Boolean{
        if(!active())return false
        if(value)session75.pause()
        held=value;IslandAppCallState.controlDevice="Android Telecom";applyMute();return true
    }
    private fun silenceRingtone(){runCatching{ringtone?.stop()};ringtone=null}
    internal fun islandSilence()=runOnUiThread{silenceRingtone();show("Ringtone silenced")}
    internal fun islandDecline()=islandEnd()
    internal fun islandEnd()=runOnUiThread{if(inGroup79())meeting79.leave(false)else{endCall(true);show("Call ended")}}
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
        if(::video78.isInitialized)video78.stop("",notify)
        if(internet84){
            CloudReceiver84.dismiss(this)
            if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(false);setTurnScreenOn(false)}
        }
        if(link!=null)Call76.mark(this,"DU call ended")
        clear76();Call76.level=0f
        session75.pause();clearIdentity()
        move.cancel()
        val old=link
        if(notify && old!=null){
            sendData(JSONObject().put("type","end"));bye(old.id,old.handle)
        }
        main.removeCallbacks(scan85)
        if(internet84&&old!=null)save85(old)
        queued85?.let{bye(it.optString("id"),it.optString("from"))};unqueue85()
        link=null;old?.close();heldIce.clear();pending=null;silenceRingtone()
        docs86=false;filePeer86="";files86.removeAllViews()
        val other=parked85
        if(other!=null&&!stopped77){
            parked85=null;mic?.dispose();resume85(other);return
        }
        drop85(true)
        if(Build.VERSION.SDK_INT>=31)runCatching{(getSystemService(Context.AUDIO_SERVICE) as AudioManager).clearCommunicationDevice()}
        releaseVoice()
        muted=false;systemMuted=false;held=false;audioReady=false;wasOpen=false
        book=DuJournal("");live.bind(book);session75.bind(book)
        IslandAppCallState.update(if(registered)IslandAppCallState.Stage.SERVER_PAIRED else IslandAppCallState.Stage.IDLE)
        IslandAppTelecomService.current?.finish(false)
        sendStatus();refresh()
    }
    override fun onDestroy(){
        stopped77=true;wanted77=false;hub85.stop()
        if(planning80())planner80.close()
        if(::meeting79.isInitialized)meeting79.destroy()
        if(::planner80.isInitialized){planner80.calendar82.destroy();planner80.desk83.documents.destroy()}
        signal89.release();runCatching{manager77.unregisterNetworkCallback(monitor77)}
        IslandInCallService.listeners.remove(phoneListener)
        IslandAppCallState.detach(this)
        endCall(true);dropPair()
        if(internet84){stamp84++;opening84=false;Cloud84.detach()}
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
                        },::data,::changed,::failed,turnServers(),voiceCap90=media85.getInt("voiceCap90",48000))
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
            video78.stop()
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
