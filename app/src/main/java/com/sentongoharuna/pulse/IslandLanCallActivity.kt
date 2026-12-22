package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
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
    private lateinit var textInput: EditText
    private lateinit var status: TextView
    private lateinit var messages: TextView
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
        button("Connect to server") { connect() }
        button("Start voice call") { startCall() }
        answer = Button(this).apply {
            text = "Answer voice call"; isAllCaps = false; isEnabled = false
            setOnClickListener { answerCall() }
        }
        body.addView(answer, LinearLayout.LayoutParams(-1, dp(55)))
        button("Mute / unmute") {
            muted = !muted; audio?.setEnabled(!muted)
            show(if (muted) "Microphone muted" else "Microphone active")
        }
        button("End voice call") { send(JSONObject().put("type", "hangup")); endCall() }
        textInput = field("Live text during the app call")
        button("Send live text") {
            val text = textInput.text.toString().trim().take(1000)
            if (connected && text.isNotEmpty()) {
                send(JSONObject().put("type", "text").put("body", text))
                append("Me: $text"); textInput.text.clear()
            } else show("Connect both clients before sending text")
        }
        messages = TextView(this).apply { setTextColor(skin.ink); textSize = 16f }
        body.addView(messages)
        show("Disconnected · open this page on two phones")
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 710)
    }

    private fun show(value: String) = runOnUiThread { status.text = value }
    private fun append(value: String) = runOnUiThread { messages.append("$value\n") }
    private fun connect() {
        val address = host.text.toString().trim()
        val secret = key.text.toString().trim()
        if (!Regex("[a-zA-Z0-9.:-]{3,100}").matches(address) || secret.length < 20) {
            show("Enter the server IP and its temporary pairing key"); return
        }
        socket?.close()
        try {
            socket = object : WebSocketClient(URI("ws://$address:8765/v1/call"),
                mapOf("Authorization" to "Bearer $secret")) {
                override fun onOpen(handshake: ServerHandshake?) { connected = true; show("Paired · ready for LAN voice") }
                override fun onMessage(message: String?) {
                    if (message != null) handle(JSONObject(message))
                }
                override fun onClose(code: Int, reason: String?, remote: Boolean) {
                    connected = false; endCall(); show("Disconnected from server")
                }
                override fun onError(ex: Exception?) { show("Server connection failed") }
            }.also { it.connect() }
            show("Connecting…")
        } catch (ex: Exception) { show("Invalid server address") }
    }
    private fun send(message: JSONObject) {
        if (socket?.isOpen == true) socket?.send(message.toString())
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
                if (state == PeerConnection.IceConnectionState.CONNECTED || state == PeerConnection.IceConnectionState.COMPLETED)
                    show("VOICE CONNECTED · private LAN")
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
        if (!connected) { show("Pair with server first"); return }
        if (!preparePeer()) return
        peer?.createOffer(sdp("offer") { description ->
            peer?.setLocalDescription(sdp("local offer") {
                send(JSONObject().put("type", "offer").put("sdp", description.description))
                show("Calling paired device…")
            }, description)
        }, MediaConstraints())
    }
    private fun answerCall() {
        val offer = pendingOffer ?: return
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
            "offer" -> {
                pendingOffer = SessionDescription(SessionDescription.Type.OFFER, event.getString("sdp"))
                runOnUiThread { answer.isEnabled = true }
                show("Incoming app voice call · tap Answer")
            }
            "answer" -> peer?.setRemoteDescription(sdp("remote answer") { flushIce() },
                SessionDescription(SessionDescription.Type.ANSWER, event.getString("sdp")))
            "ice" -> {
                val ice = IceCandidate(event.optString("mid"), event.optInt("line"), event.optString("sdp"))
                if (peer?.remoteDescription == null) synchronized(pendingIce) { pendingIce.add(ice) }
                else peer?.addIceCandidate(ice)
            }
            "text" -> append("Peer: ${event.optString("body").take(1000)}")
            "hangup" -> { endCall(); show("Peer ended the voice call") }
        }
    }
    private fun flushIce() = synchronized(pendingIce) {
        pendingIce.forEach { peer?.addIceCandidate(it) }; pendingIce.clear()
    }
    private fun endCall() {
        peer?.close(); peer?.dispose(); peer = null
        audio?.dispose(); audio = null
        source?.dispose(); source = null
        factory?.dispose(); factory = null
        pendingOffer = null
        synchronized(pendingIce) { pendingIce.clear() }
        runOnUiThread { if (::answer.isInitialized) answer.isEnabled = false }
    }
    override fun onDestroy() {
        send(JSONObject().put("type", "hangup")); socket?.close(); endCall()
        super.onDestroy()
    }
}
