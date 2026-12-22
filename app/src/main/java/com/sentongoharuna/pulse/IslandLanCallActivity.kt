package com.sentongoharuna.pulse

import android.Manifest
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
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.net.URI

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
    private lateinit var textInput: EditText
    private lateinit var status: TextView
    private lateinit var messages: TextView
    private lateinit var textPanel: LinearLayout
    private val pendingText=linkedMapOf<String,String>()
    private val receivedText=mutableSetOf<String>()
    private val transcript=mutableListOf<String>()
    private var textOnly=false
    private var exportPermission=false
    private lateinit var answer: Button
    private var socket: WebSocketClient? = null
    private var factory: PeerConnectionFactory? = null
    private var peer: PeerConnection? = null
    private var source: AudioSource? = null
    private var audio: AudioTrack? = null
    private var pendingOffer: SessionDescription? = null
    private val pendingIce = mutableListOf<IceCandidate>()
    private var muted = false
    private var connected = false
    private var registered = false
    private var remoteAccount = ""
    private var wifiOnly = true
    private val prefs by lazy { WorkflowSetup.prefs(this) }
    private val deviceId by lazy {
        prefs.getString("phone.appCall.deviceId", null) ?: java.util.UUID.randomUUID().toString().also {
            prefs.edit().putString("phone.appCall.deviceId", it).apply()
        }
    }
    private fun dp(v: Int) = px15(v)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val skin = IslandMusic21.skin(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(16), dp(14), dp(20))
            background = plate15(skin.page, skin.border, skin.corners)
        }
        val scroll = ScrollView(this).apply { addView(body) }
        setContentView(scroll)
        fun field(hint: String) = EditText(this).apply {
            this.hint = hint
            textSize = 16f
            setTextColor(skin.ink)
            setHintTextColor(skin.accent)
            setSingleLine()
            body.addView(this, LinearLayout.LayoutParams(-1, dp(58)))
        }
        fun button(title: String, action: () -> Unit) = Button(this).apply {
            text = title; isAllCaps = false
            setOnClickListener { IslandPhone78.feedback(this); action() }
            body.addView(this, LinearLayout.LayoutParams(-1, dp(55)))
        }
        status = TextView(this).apply { textSize = 18f; setTextColor(skin.accent); gravity = Gravity.CENTER_VERTICAL }
        body.addView(status, LinearLayout.LayoutParams(-1, dp(70)))
        val warning = TextView(this).apply {
            text = "Private LAN test only · signalling uses unencrypted ws://. Keep both phones on a trusted hotspot. Audio is app-owned; this does not access SIM calls."
            setTextColor(skin.ink); textSize = 15f
        }
        body.addView(warning)
        host = field("Server address, e.g. 192.168.1.2")
        key = field("Temporary pairing key from server")
        key.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        account = field("My app-call handle (3–48 letters/numbers)")
        account.setText(prefs.getString("phone.appCall.handle", ""))
        target = field("Person to call · their app-call handle")
        target.setText(intent.getStringExtra("target") ?: prefs.getString("phone.appCall.target", ""))
        displayName = field("My display name for this app call")
        displayName.setText(prefs.getString("phone.appCall.displayName", ""))
        callPurpose = field("Call purpose (optional · shown as caller-supplied)")
        button("Choose app-call photo") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 711)
        }
        button("Network · Wi-Fi only (tap to allow mobile data)") {
            wifiOnly = !wifiOnly
            show(if (wifiOnly) "Wi-Fi only selected" else "Wi-Fi or mobile data selected")
        }
        button("Connect to server") { connect() }
        button("One-tap readiness test") { readiness() }
        button("Start voice call") { startCall() }
        answer = Button(this).apply {
            text = "Answer voice call"; isAllCaps = false; isEnabled = false
            setOnClickListener { answerCall() }
        }
        body.addView(answer, LinearLayout.LayoutParams(-1, dp(55)))
        button("Mute / unmute") {
            islandToggleMute()
        }
        button("End voice call") { send(JSONObject().put("type", "hangup")); endCall() }
        textPanel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(8),dp(8),dp(8),dp(8))}
        body.addView(textPanel,LinearLayout.LayoutParams(-1,dp(340)))
        textInput = EditText(this).apply{hint="Live text · voice optional";textSize=20f
            setTextColor(skin.ink);setHintTextColor(skin.accent);minHeight=dp(58)}
        textPanel.addView(textInput)
        button("Send live text") {
            val text = textInput.text.toString().trim().take(1000)
            if (connected && text.isNotEmpty()) {
                val id=java.util.UUID.randomUUID().toString()
                pendingText[id]=text
                sendText(id,text)
                append("Me: $text · sent")
                textInput.text.clear()
            } else show("Connect both clients before sending text")
        }
        button("Text-only participation · off") {textOnly=!textOnly
            audio?.setEnabled(!textOnly && !muted)
            IslandAppCallState.muted=textOnly || muted
            show(if(textOnly)"Voice muted · text active" else "Voice active · text available")}
        button("Quick text · Please give me a moment") {textInput.setText("Please give me a moment")}
        button("Text size · larger") {messages.textSize=if(messages.textSize / resources.displayMetrics.scaledDensity > 23)18f else 26f}
        button("Export text transcript · permission required") {requestTranscriptExport()}
        messages = TextView(this).apply { setTextColor(skin.ink); textSize = 20f;minHeight=dp(185) }
        textPanel.addView(ScrollView(this).apply{addView(messages)},LinearLayout.LayoutParams(-1,0,1f))
        show("Disconnected · open this page on two phones")
        IslandAppCallState.attach(this)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 710)
    }

    private fun show(value: String) = runOnUiThread { status.text = value }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==712 && resultCode==RESULT_OK && data?.data!=null && exportPermission){
            runCatching{contentResolver.openOutputStream(data.data!!)?.bufferedWriter()?.use{out->
                transcript.forEach{out.appendLine(it)}
            }}.onSuccess{show("Transcript saved with both participants' consent")}
                .onFailure{show("Transcript export failed")}
            exportPermission=false
        }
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
    private fun append(value: String) = runOnUiThread { messages.append("$value\n");transcript.add(value) }
    private fun sendText(id:String,body:String){send(JSONObject().put("type","text").put("id",id).put("body",body))}
    private fun retryText(){if(remoteAccount.isNotBlank())pendingText.forEach{(id,body)->sendText(id,body)}}
    private fun requestTranscriptExport(){
        if(remoteAccount.isBlank() || IslandAppCallState.stage!=IslandAppCallState.Stage.ACTIVE){
            show("Connect a call before requesting transcript consent");return
        }
        android.app.AlertDialog.Builder(this).setTitle("Export call text")
            .setMessage("Your messages and the other participant's messages will be saved. Ask their permission now?")
            .setPositiveButton("Request"){_,_->send(JSONObject().put("type","consent")
                .put("purpose","text-export").put("allow",false).put("request",true))
                show("Waiting for participant's permission")}
            .setNegativeButton("Cancel",null).show()
    }
    private fun createTranscript(){exportPermission=true
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
            .putExtra(Intent.EXTRA_TITLE,"DU-call-text.txt"),712)
    }
    private fun connect() {
        val address = host.text.toString().trim()
        val secret = key.text.toString().trim()
        val own = account.text.toString().trim()
        if (!Regex("[a-zA-Z0-9_.-]{3,48}").matches(own)) {
            show("Choose a handle of 3–48 letters or numbers"); return
        }
        if (!Regex("[a-zA-Z0-9.:-]{3,100}").matches(address) || secret.length < 20) {
            show("Enter the server IP and its temporary pairing key"); return
        }
        if (wifiOnly && !isWifi()) { show("Connect to Wi-Fi or allow mobile data"); return }
        prefs.edit().putString("phone.appCall.handle", own).apply()
        socket?.close()
        try {
            socket = object : WebSocketClient(URI("ws://$address:8765/v1/call"),
                mapOf("Authorization" to "Bearer $secret")) {
                override fun onOpen(handshake: ServerHandshake?) {
                    connected = true
                    IslandAppCallState.update(IslandAppCallState.Stage.SERVER_PAIRED)
                    send(JSONObject().put("type", "hello").put("account", own).put("device", deviceId))
                    show("Server paired · registering handle…")
                }
                override fun onMessage(message: String?) {
                    if (message != null) runCatching { handle(JSONObject(message)) }
                }
                override fun onClose(code: Int, reason: String?, remote: Boolean) {
                    connected = false; registered = false; endCall()
                    IslandAppCallState.update(IslandAppCallState.Stage.IDLE)
                    show("Server disconnected · ${if (code == 1008) "pairing rejected" else "network or server stopped"}. Tap Connect to retry")
                }
                override fun onError(ex: Exception?) { show("Server connection failed") }
            }.also { it.connect() }
            show("Connecting…")
        } catch (ex: Exception) { show("Invalid server address") }
    }
    private fun send(message: JSONObject) {
        if (message.optString("type") !in listOf("hello", "probe") && !message.has("to") && remoteAccount.isNotBlank())
            message.put("to", remoteAccount)
        if (socket?.isOpen == true) socket?.send(message.toString())
    }
    private fun isWifi(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val cap = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
    private fun readiness() {
        val mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val speaker = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL) > 0
        val network = if (wifiOnly) isWifi() else
            (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).activeNetwork != null
        val server = connected && registered
        show("Server ${if(server) "ready" else "not paired"} · microphone ${if(mic) "checking" else "permission needed"} · speaker ${if(speaker) "tone playing" else "unavailable"} · network ${if(network) "ready" else "unavailable"}")
        if (speaker) runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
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
                val read = recorder.read(buffer, 0, buffer.size)
                show("Server ${if(server) "ready" else "not paired"} · microphone ${if(read > 0) "capturing" else "blocked"} · speaker tone sent · network ${if(network) "ready" else "unavailable"}")
            } catch (e: Exception) { show("Microphone capture blocked · check permission and other calls") }
            finally { runCatching { recorder?.stop() }; recorder?.release() }
        }.start()
        val desired = target.text.toString().trim()
        if (server && Regex("[a-zA-Z0-9_.-]{3,48}").matches(desired))
            send(JSONObject().put("type", "probe").put("to", desired))
    }
    private fun preparePeer(): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 710)
            show("Microphone permission required"); return false
        }
        if (peer != null) return true
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(this).createInitializationOptions())
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        source = factory?.createAudioSource(MediaConstraints())
        audio = factory?.createAudioTrack("du-lan-audio", source)
        val observer = object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                if (state == PeerConnection.IceConnectionState.CONNECTED || state == PeerConnection.IceConnectionState.COMPLETED) {
                    IslandAppCallState.update(IslandAppCallState.Stage.ACTIVE, remoteAccount)
                    IslandAppTelecomService.current?.mediaConnected()
                    show("VOICE CONNECTED · private LAN")
                }
                if (state == PeerConnection.IceConnectionState.FAILED) show("Media connection failed · check Wi-Fi")
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate != null) send(JSONObject().put("type", "ice")
                    .put("mid", candidate.sdpMid).put("line", candidate.sdpMLineIndex).put("sdp", candidate.sdp))
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(channel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
        }
        peer = factory?.createPeerConnection(PeerConnection.RTCConfiguration(emptyList()), observer)
        audio?.let { peer?.addTrack(it) }
        return peer != null
    }
    private fun startCall() {
        if (!registered) { show("Pair and register with server first"); return }
        val desired = target.text.toString().trim()
        if (!Regex("[a-zA-Z0-9_.-]{3,48}").matches(desired) || desired == account.text.toString().trim()) {
            show("Enter the other person's app-call handle"); return
        }
        remoteAccount = desired
        val outgoingName=displayName.text.toString().take(80)
        val outgoingPurpose=callPurpose.text.toString().take(160)
        val outgoingPhoto=selectedPhoto
        prefs.edit().putString("phone.appCall.displayName",outgoingName).apply()
        IslandAppCallState.update(IslandAppCallState.Stage.CONNECTING, desired)
        if (!preparePeer()) return
        telecom(IslandAppTelecomService.START_OUTGOING)
        peer?.createOffer(sdp("offer") { description ->
            peer?.setLocalDescription(sdp("local offer") {
                send(JSONObject().put("type","identity")
                    .put("name",outgoingName)
                    .put("purpose",outgoingPurpose)
                    .put("photo",outgoingPhoto))
                send(JSONObject().put("type", "offer").put("sdp", description.description))
                show("Calling paired device…")
            }, description)
        }, MediaConstraints())
    }
    private fun answerCall() {
        val offer = pendingOffer ?: return
        silenceRingtone()
        if (!preparePeer()) return
        peer?.setRemoteDescription(sdp("remote offer") {
            flushIce()
            peer?.createAnswer(sdp("answer") { answerDescription ->
                peer?.setLocalDescription(sdp("local answer") {
                    send(JSONObject().put("type", "answer").put("sdp", answerDescription.description))
                    show("Connecting voice…")
                }, answerDescription)
            }, MediaConstraints())
        }, offer)
        pendingOffer = null
        runOnUiThread { answer.isEnabled = false }
    }
    private fun sdp(label: String, success: (SessionDescription) -> Unit): SdpObserver = object : SdpObserver {
        override fun onCreateSuccess(description: SessionDescription?) { if (description != null) success(description) }
        override fun onSetSuccess() { success(SessionDescription(SessionDescription.Type.OFFER, "")) }
        override fun onCreateFailure(error: String?) { show("$label failed: $error") }
        override fun onSetFailure(error: String?) { show("$label failed: $error") }
    }
    private fun handle(event: JSONObject) {
        when (event.optString("type")) {
            "identity" -> {
                val from=event.optString("from")
                if(!Regex("[a-zA-Z0-9_.-]{3,48}").matches(from))return
                val encoded=event.optString("photo").take(8000)
                val image=runCatching {
                    if(encoded.isEmpty()) null else {
                        val bytes=Base64.decode(encoded,Base64.DEFAULT)
                        if(bytes.size<=6000) BitmapFactory.decodeByteArray(bytes,0,bytes.size) else null
                    }
                }.getOrNull()
                IslandAppCallState.identity(event.optString("name"),event.optString("purpose"),image)
            }
            "registered" -> { registered = true; retryText();show("Server paired · handle registered · ${event.optString("account")}") }
            "peer_found" -> {
                IslandAppCallState.update(IslandAppCallState.Stage.PEER_FOUND, event.optString("account"))
                show("Peer found · ${event.optString("account")}")
            }
            "unavailable" -> show("Peer unavailable · ${event.optString("to")}")
            "offer" -> {
                remoteAccount = event.optString("from")
                if (!Regex("[a-zA-Z0-9_.-]{3,48}").matches(remoteAccount)) return
                pendingOffer = SessionDescription(SessionDescription.Type.OFFER, event.getString("sdp"))
                IslandAppCallState.update(IslandAppCallState.Stage.RINGING, remoteAccount)
                runCatching {
                    ringtone=RingtoneManager.getRingtone(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
                    ringtone?.play()
                }
                telecom(IslandAppTelecomService.START_INCOMING)
                runOnUiThread { answer.isEnabled = true }
                show("Incoming app voice call from $remoteAccount · tap Answer")
            }
            "answer" -> peer?.setRemoteDescription(sdp("remote answer") { flushIce() },
                SessionDescription(SessionDescription.Type.ANSWER, event.getString("sdp")))
            "ice" -> {
                val ice = IceCandidate(event.optString("mid"), event.optInt("line"), event.optString("sdp"))
                if (peer?.remoteDescription == null) synchronized(pendingIce) { pendingIce.add(ice) }
                else peer?.addIceCandidate(ice)
            }
            "text" -> {
                val id=event.optString("id")
                if(id.isBlank() || receivedText.add(id))append("Peer: ${event.optString("body").take(1000)}")
                if(id.isNotBlank())send(JSONObject().put("type","text_ack").put("id",id))
            }
            "text_ack" -> {
                val id=event.optString("id")
                if(pendingText.remove(id)!=null)append("Message delivered · ${id.take(8)}")
            }
            "consent" -> if(event.optString("purpose")=="text-export"){
                if(event.optBoolean("request"))runOnUiThread{
                    android.app.AlertDialog.Builder(this).setTitle("Allow text transcript export?")
                        .setMessage("The other participant wants to save this call's text messages.")
                        .setPositiveButton("Allow"){_,_->send(JSONObject().put("type","consent")
                            .put("purpose","text-export").put("allow",true))}
                        .setNegativeButton("Decline"){_,_->send(JSONObject().put("type","consent")
                            .put("purpose","text-export").put("allow",false))}.show()
                }else if(event.optBoolean("allow"))runOnUiThread{createTranscript()}
                else show("Participant declined transcript export")
            }
            "hangup" -> { endCall(); show("Peer ended the voice call") }
        }
    }
    private fun flushIce() = synchronized(pendingIce) {
        pendingIce.forEach { peer?.addIceCandidate(it) }; pendingIce.clear()
    }
    private fun endCall() {
        silenceRingtone()
        peer?.close(); peer?.dispose(); peer = null
        audio?.dispose(); audio = null
        source?.dispose(); source = null
        factory?.dispose(); factory = null
        pendingOffer = null
        synchronized(pendingIce) { pendingIce.clear() }
        runOnUiThread { if (::answer.isInitialized) answer.isEnabled = false }
        IslandAppCallState.update(if (connected) IslandAppCallState.Stage.SERVER_PAIRED else IslandAppCallState.Stage.IDLE)
        IslandAppTelecomService.current?.finish(false)
    }
    private fun telecom(action:String) {
        if(Build.VERSION.SDK_INT >= 26) {
            val intent=Intent(this,IslandAppTelecomService::class.java).setAction(action).putExtra("peer",remoteAccount)
            startForegroundService(intent)
        }
    }
    internal fun islandAnswer() = runOnUiThread { answerCall() }
    internal fun islandSilence() = runOnUiThread { silenceRingtone(); show("Ringtone silenced · call still ringing") }
    internal fun islandToggleMute() = runOnUiThread {
        muted=!muted;audio?.setEnabled(!muted);IslandAppCallState.muted=muted
        show(if(muted)"Microphone muted" else "Microphone active")
    }
    internal fun islandSystemMute(value:Boolean)=runOnUiThread {
        muted=value;audio?.setEnabled(!value && !textOnly)
        show(if(value)"Microphone muted by system" else "Microphone active")
    }
    private fun silenceRingtone(){runCatching{ringtone?.stop()};ringtone=null}
    internal fun islandDecline() = runOnUiThread {
        send(JSONObject().put("type", "hangup")); endCall(); show("App call declined")
    }
    internal fun islandEnd() = runOnUiThread {
        send(JSONObject().put("type", "hangup")); endCall(); show("App call ended")
    }
    override fun onDestroy() {
        IslandAppCallState.detach(this)
        send(JSONObject().put("type", "hangup")); socket?.close(); endCall()
        super.onDestroy()
    }
}
