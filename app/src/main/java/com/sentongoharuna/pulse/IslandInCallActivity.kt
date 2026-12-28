package com.sentongoharuna.pulse

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.widget.EditText
import android.view.SurfaceView
import android.telecom.VideoProfile

/** The incoming and ongoing call screen required for the default Phone role. */
class IslandInCallActivity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var root:LinearLayout
    private var keypad=false
    private var rttReading=false
    private val rttText=StringBuilder()
    private var remoteVideo:SurfaceView?=null
    private val clock=android.os.Handler(android.os.Looper.getMainLooper())
    private val clockTick=object:Runnable{override fun run(){
        if(::root.isInitialized){
            val call=IslandInCallService.active()
            root.findViewWithTag<TextView>("phone67_timer")?.text=call?.let{
                if(it.state==Call.STATE_RINGING)"Ringing · ${IslandPhone69.ringingSeconds(it)} s"
                else if(it.state==Call.STATE_HOLDING)"On hold · "+Rules76.clock(Call76.held(it))
                else "${IslandPhone78.state(it)} · ${IslandPhone78.duration(it)}"}
        }
        clock.postDelayed(this,1000)
    }}
    private val refresh:()->Unit={runOnUiThread{render()}}
    private fun dp(v:Int)=px15(v)
    private fun text(s:String,on:Boolean=false)=TextView(this).apply{
        text=s;textSize=(if(IslandPhone78.boolean(this@IslandInCallActivity,"largeControls",false))
            if(on)25f else 21f else if(on)21f else 17f);gravity=Gravity.CENTER
        minHeight=dp(if(IslandPhone78.boolean(this@IslandInCallActivity,"largeControls",false))68 else 56)
        val contrast=IslandPhone78.boolean(this@IslandInCallActivity,"highContrast",false)
        setTextColor(if(contrast)android.graphics.Color.WHITE else if(on)skin.accent else skin.ink)
        background=if(contrast)android.graphics.drawable.GradientDrawable().apply{
            setColor(android.graphics.Color.BLACK);cornerRadius=dp(12).toFloat()
            setStroke(dp(if(on)3 else 2),if(on)skin.accent else android.graphics.Color.WHITE)
        }else CameraLayout21.face(this@IslandInCallActivity,on,skin.corners,skin)
    }
    private fun row()=LinearLayout(this).also{root.addView(it,LinearLayout.LayoutParams(-1,-2))}
    private fun key(parent:LinearLayout,label:String,on:Boolean=false,act:()->Unit){
        val v=text(label,on);v.setOnClickListener{IslandPhone78.feedback(v);act()}
        parent.addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
    }
    override fun onCreate(state:Bundle?){super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or WindowManager.LayoutParams.FLAG_SECURE)
        keypad=intent.getBooleanExtra("showDialpad",false)
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners)
            setPadding(dp(12),dp(28),dp(12),dp(12))}
        val scroll=android.widget.ScrollView(this)
        scroll.addView(root)
        setContentView(scroll);IslandInCallService.listeners.add(refresh);clock.post(clockTick);render()
    }
    override fun onNewIntent(intent:android.content.Intent){super.onNewIntent(intent)
        keypad=intent.getBooleanExtra("showDialpad",keypad);render()}
    override fun onResume(){super.onResume();render()}
    override fun onDestroy(){clock.removeCallbacks(clockTick);IslandInCallService.listeners.remove(refresh);super.onDestroy()}
    private fun render(){
        if(!::root.isInitialized)return
        root.removeAllViews()
        val call=IslandInCallService.active()
        if(call==null){
            if((getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked){
                key(row(),"Call ended · unlock to review"){finish()};return
            }
            val failed=IslandPhone69.lastFailure(this)
            root.addView(text(if(failed.first.isBlank())"Call ended" else "Call ended · ${failed.second}").apply{tag="is77_call_ended"})
            if(failed.first.isNotBlank()){
                key(row(),"Redial ${failed.first}"){
                    startActivity(Intent(this,IslandDialerActivity::class.java).putExtra("number",failed.first));finish()
                }
                key(row(),"Try another SIM"){
                    startActivity(Intent(this,IslandDialerActivity::class.java).putExtra("number",failed.first)
                        .putExtra("chooseSim",true));finish()
                }
            }
            val last=IslandPhone69.lastNumber(this)
            if(last.isNotBlank() && last==WorkflowSetup.prefs(this).getString("phone74.unsaved","")){
                key(row(),"Save $last to contacts",true){
                    val add=Intent(Intent.ACTION_INSERT_OR_EDIT).setType(android.provider.ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                        .putExtra(android.provider.ContactsContract.Intents.Insert.PHONE,last)
                    runCatching{startActivity(add)}.onSuccess{WorkflowSetup.prefs(this).edit().remove("phone74.unsaved").apply()}
                }
            }
            if(last.isNotBlank())key(row(),"Call workspace"){
                startActivity(Intent(this,IslandPhoneWorkspace69Activity::class.java).putExtra("number",last));finish()
            }
            if(last.isNotBlank())key(row(),"Schedule a callback"){remind76(last)}
            if(Call76.hasCamera())key(row(),"Return to camera",true){Call76.returnToCamera(this)}
            key(row(),"Back to dialler"){finish()};return
        }
        val state=call.state
        val identity=IslandPhone78.identity(this,call)
        val privateName=IslandPhone78.boolean(this,"privacy",true) &&
            (getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked
        if(IslandPhone78.boolean(this,"photo",true) && !privateName){
            val portrait=portrait76(Person76(0,identity.name,identity.number),86,identity.photo)
            portrait.tap76{startActivity(Intent(this,DuRing76::class.java).putExtra("live",true))}
            root.addView(portrait,LinearLayout.LayoutParams(dp(86),dp(86)).apply{gravity=Gravity.CENTER_HORIZONTAL})
            if(Data76.repeated(this,identity.number))root.addView(text("Repeated caller · 3 or more recent attempts",true))
        }
        if(Call76.warn(this))root.addView(text("Recording · Answer may interrupt camera audio",true))
        if(Build.VERSION.SDK_INT>=31 && !privateName){
            val composer=call.details.extras?.getParcelable<android.net.Uri>(
                android.telecom.TelecomManager.EXTRA_PICTURE_URI)
            if(composer!=null)root.addView(ImageView(this).apply{
                runCatching{setImageURI(composer)}
                contentDescription="Picture supplied with this call"
                scaleType=ImageView.ScaleType.CENTER_INSIDE
            },LinearLayout.LayoutParams(-1,dp(180)))
        }
        root.addView(text(when(state){Call.STATE_RINGING->"Incoming call";Call.STATE_DIALING->"Dialling";
            Call.STATE_CONNECTING->"Connecting";Call.STATE_ACTIVE->"Call active · ${IslandPhone78.duration(call)}";
            Call.STATE_HOLDING->"On hold";else->"Phone call"},true).apply{tag="phone67_timer";tap76{info76("Call time",Call76.timing(call))}})
        root.addView(text(if(privateName)"Private caller" else identity.name).apply{
            if(!privateName){
                setTextColor(DuDirectory.colour(IslandPhone67.get(this@IslandInCallActivity,"colour",identity.number),mint76))
                typeface=when(Data76.get(this@IslandInCallActivity,identity.number,"font")){
                    "0"->android.graphics.Typeface.create("sans-serif-light",0)
                    "2"->android.graphics.Typeface.DEFAULT_BOLD
                    else->android.graphics.Typeface.create("sans-serif-medium",0)
                }
            }
        })
        root.addView(text((if(privateName)"Private number" else identity.number)+" · "+IslandPhone78.sim(this,call)))
        if(state==Call.STATE_RINGING){
            val actions=row()
            key(actions,"Decline"){if(call.state==Call.STATE_RINGING)call.reject(false,null)}
            key(actions,"Answer",true){Call76.answer(this){if(call.state==Call.STATE_RINGING)call.answer(0)}}
            val other=row()
            if(!privateName && !Call76.locked(this)){
                val replies=call.cannedTextResponses.orEmpty()
                if(replies.isNotEmpty())key(other,"Reply"){
                    pick76("Decline and send SMS",replies){index->
                        android.app.AlertDialog.Builder(this).setMessage(replies[index]).setNegativeButton("Cancel",null)
                            .setPositiveButton("Decline & send"){_,_->if(call.state==Call.STATE_RINGING && !Call76.locked(this))call.reject(true,replies[index])}.show()
                    }
                }
                if(Data76.settings(this,"risk104"))root.addView(text(risk104(this,call,identity.number)))
            }
            key(other,"Silence"){IslandInCallService.current?.silenceCallRinger()}
            if(Build.VERSION.SDK_INT>=28 && !privateName && call.details.can(Call.Details.CAPABILITY_SUPPORT_DEFLECT))
                key(other,"Redirect"){route76(call,true)}
        }
        if(!privateName && !Call76.locked(this)){
            val group=IslandPhone67.get(this,"group",identity.number)
            if(group.isNotBlank())root.addView(text("Contact group · $group"))
            val lastOutcome=IslandPhone69.lastOutcome(this,identity.number)
            val pending=IslandPhone67.get(this,"followup",identity.number)
            if(lastOutcome.isNotBlank() || pending.isNotBlank())root.addView(text(
                listOf(lastOutcome,pending).filter{it.isNotBlank()}.joinToString(" · ")))
            val note=IslandPhone67.get(this,"note",identity.number)
            if(note.isNotBlank())key(row(),"View private note"){
                android.app.AlertDialog.Builder(this).setTitle("Private note")
                    .setMessage(note).setPositiveButton("Close",null).show()
            }
            if(identity.saved)key(row(),"Open contact"){
                val uri=android.net.Uri.withAppendedPath(android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    android.net.Uri.encode(identity.number))
                runCatching{startActivity(Intent(Intent.ACTION_VIEW,uri))}
            }
        }
        if(Build.VERSION.SDK_INT>=30 && !privateName && state!=Call.STATE_RINGING)
            root.addView(text(IslandPhone67.verification(call.details.callerNumberVerificationStatus)+
                " · network number check, not personal identity"))
        if(!privateName){
            val reason=IslandPhone69.screeningReason(this,identity.number)
            if(reason.isNotBlank())key(row(),"Call handling · $reason"){
                android.app.AlertDialog.Builder(this).setTitle("Screening decision")
                    .setMessage("$reason\n${identity.number}")
                    .setNegativeButton("Keep",null)
                    .setNeutralButton("Trust"){_,_->
                        IslandPhone67.flag(this,"allow",identity.number,true)
                        IslandPhone67.flag(this,"block",identity.number,false);render()
                    }
                    .setPositiveButton("Block later"){_,_->
                        IslandPhone67.flag(this,"block",identity.number,true)
                        IslandPhone67.flag(this,"allow",identity.number,false);render()
                    }.show()
            }
            val subject=call.details.extras?.getString(android.telecom.TelecomManager.EXTRA_CALL_SUBJECT).orEmpty()
            if(subject.isNotBlank())root.addView(text("Caller subject · $subject",true))
            val priority=call.details.extras?.getInt(android.telecom.TelecomManager.EXTRA_PRIORITY,0) ?:0
            if(priority==1)root.addView(text("Caller marked this call URGENT",true))
            if(Build.VERSION.SDK_INT>=35 && call.details.extras?.getBoolean(Call.EXTRA_IS_BUSINESS_CALL)==true)
                root.addView(text("Network marked business call"))
        }
        if(state==Call.STATE_RINGING){
            root.addView(text("Ringing · ${IslandPhone69.ringingSeconds(call)} s"))
            renderOtherCalls(call)

            return
        }
        if(IslandInCallService.current?.waits76?.contains(call)==true){
            val options=row()
            fun decide(go:Boolean){IslandInCallService.current?.waits76?.remove(call);call.postDialContinue(go);render()}
            key(options,"Send extension",true){decide(true)}
            key(options,"Skip"){decide(false)}
        }
        if(!privateName && state==Call.STATE_ACTIVE){
            val options=row()
            key(options,"Telephone menus"){if(!Call76.locked(this))menu76(call)}
            if(Transfer76.available(call))key(options,"Transfer"){route76(call,false)}
        }
        val diagnostics=IslandInCallService.current?.diagnostics().orEmpty()
        root.addView(text(if(diagnostics.isEmpty())"No network diagnostic reported" else
            "Call diagnostic · ${diagnostics.last()}",diagnostics.isNotEmpty()))
        if(diagnostics.isNotEmpty())key(row(),"Try speaker audio"){
            setRoute(CallAudioState.ROUTE_SPEAKER,CallEndpoint.TYPE_SPEAKER)
        }
        val handoff=IslandInCallService.current?.satelliteHandoff()
        if(handoff!=null)key(row(),"Open system emergency messaging"){
            runCatching{handoff.send()}
        }
        val service=IslandInCallService.current
        val controls=row()
        key(controls,if(service?.isMuted()==true)"Unmute" else "Mute",service?.isMuted()==true){
            service?.setMuted(service.isMuted().not())
        }
        key(controls,if(keypad)"Hide keys" else "Keypad"){keypad=!keypad;render()}
        root.addView(text("Audio · ${service?.endpoint() ?: "Phone"} · ${if(service?.isMuted()==true)"Muted" else "Microphone on"}"))
        val route=row()
        key(route,"Speaker"){setRoute(CallAudioState.ROUTE_SPEAKER,CallEndpoint.TYPE_SPEAKER)}
        key(route,"Earpiece"){setRoute(CallAudioState.ROUTE_EARPIECE,CallEndpoint.TYPE_EARPIECE)}
        if(Build.VERSION.SDK_INT>=34){
            service?.endpoints?.filter{it.endpointType==CallEndpoint.TYPE_BLUETOOTH}?.take(1)?.forEach{
                endpoint->key(route,"Bluetooth"){requestEndpoint(endpoint)}
            }
        }
        val actions=row()
        if(state==Call.STATE_ACTIVE && call.details.can(Call.Details.CAPABILITY_HOLD))key(actions,"Hold"){call.hold()}
        else if(state==Call.STATE_ACTIVE)root.addView(text("Hold unavailable on this call or network"))
        if(state==Call.STATE_HOLDING)key(actions,"Resume"){call.unhold()}
        key(actions,"End call",true){call.disconnect()}
        renderOtherCalls(call)
        if(call.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE))
            key(row(),"Merge calls"){call.mergeConference()}
        else if(IslandInCallService.current?.calls?.size ?:0 >1)
            root.addView(text("Merge unavailable for this call combination"))
        if(call.children.isNotEmpty()){
            key(row(),"Conference · ${call.children.size} participants",true){
                startActivity(Intent(this,IslandConference69Activity::class.java))
            }
            call.children.forEach{participant->
                val who=IslandPhone78.identity(this,participant)
                val actions=row()
                key(actions,who.name){ }
                if(participant.details.can(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE))
                    key(actions,"Separate"){participant.splitFromConference()}
                if(participant.details.can(Call.Details.CAPABILITY_DISCONNECT_FROM_CONFERENCE))
                    key(actions,"Remove"){participant.disconnect()}
            }
        }
        root.addView(text("Microphone note · records local microphone only; call audio is not guaranteed"))
        val noteActive=WorkflowSetup.prefs(this).getString("active",null)!=null
        key(row(),if(noteActive)"Stop microphone note" else "Start microphone note",noteActive){
            if(noteActive){startService(Intent(this,IslandVoiceNote68::class.java).setAction(IslandVoiceNote68.STOP));render()}
            else if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),680)
            else startNote()
        }
        renderAdvanced(call)
        key(row(),"Add call"){
            startActivity(android.content.Intent(this,IslandDialerActivity::class.java))
        }
        if(keypad){
            for(line in listOf("123","456","789","*0#")){
                val pad=row()
                for(c in line)key(pad,c.toString()){
                    call.playDtmfTone(c);android.os.Handler(mainLooper).postDelayed({call.stopDtmfTone()},180)
                }
            }
        }
    }
    private fun startNote(){
        try{androidx.core.content.ContextCompat.startForegroundService(this,Intent(this,IslandVoiceNote68::class.java))
            android.widget.Toast.makeText(this,"Microphone note requested · check notification",android.widget.Toast.LENGTH_SHORT).show()
        }catch(error:Exception){android.widget.Toast.makeText(this,"Microphone unavailable: ${error.message}",android.widget.Toast.LENGTH_LONG).show()}
        render()
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==680 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)startNote()
    }
    private fun renderAdvanced(call:Call){
        if(Build.VERSION.SDK_INT>=26){
            val rtt=call.rttCall
            if(rtt!=null){
                root.addView(text("RTT conversation",true))
                root.addView(text(rttText.toString().takeLast(500).ifBlank{"Connected · type below"}))
                val input=EditText(this).apply{hint="RTT message";setSingleLine(true);setTextColor(skin.ink)}
                root.addView(input)
                key(row(),"Send RTT"){val message=input.text.toString();if(message.isNotBlank()){
                    runCatching{rtt.write(message+"\n")}
                    rttText.append("You: ").append(message).append('\n');input.text.clear();render()
                }}
                if(!rttReading){rttReading=true
                    Thread({while(!isFinishing){
                        val incoming=runCatching{rtt.read()}.getOrNull() ?:break
                        runOnUiThread{rttText.append(incoming);if(!isFinishing)render()}
                    };rttReading=false},"DU-RTT-reader").apply{isDaemon=true;start()}
                }
            }else if(call.state==Call.STATE_ACTIVE && Build.VERSION.SDK_INT>=33 &&
                call.details.can(Call.Details.CAPABILITY_REMOTE_PARTY_SUPPORTS_RTT)){
                key(row(),"Request RTT"){call.sendRttRequest()}
            }
        }
        val video=call.videoCall
        if(video!=null && call.state==Call.STATE_ACTIVE){
            val state=call.details.videoState
            val possible=call.details.can(Call.Details.CAPABILITY_SUPPORTS_VT_LOCAL_BIDIRECTIONAL) &&
                call.details.can(Call.Details.CAPABILITY_SUPPORTS_VT_REMOTE_BIDIRECTIONAL)
            if(possible && state==VideoProfile.STATE_AUDIO_ONLY)
                key(row(),"Request video"){video.sendSessionModifyRequest(VideoProfile(VideoProfile.STATE_BIDIRECTIONAL))}
            else if(state==VideoProfile.STATE_AUDIO_ONLY)root.addView(text("Video upgrade unavailable on this call"))
            if(state!=VideoProfile.STATE_AUDIO_ONLY){
                root.addView(text("Video call active",true))
                val remote=remoteVideo ?:SurfaceView(this).also{surface->
                    remoteVideo=surface
                    surface.holder.addCallback(object:android.view.SurfaceHolder.Callback{
                        override fun surfaceCreated(holder:android.view.SurfaceHolder){video.setDisplaySurface(holder.surface)}
                        override fun surfaceChanged(holder:android.view.SurfaceHolder,format:Int,width:Int,height:Int){}
                        override fun surfaceDestroyed(holder:android.view.SurfaceHolder){video.setDisplaySurface(null)}
                    })
                }
                (remote.parent as? android.view.ViewGroup)?.removeView(remote)
                root.addView(remote,LinearLayout.LayoutParams(-1,dp(220)))
                key(row(),"Audio only"){video.sendSessionModifyRequest(VideoProfile(VideoProfile.STATE_AUDIO_ONLY))}
            }
        }
    }
    private fun renderOtherCalls(primary:Call){
        IslandInCallService.current?.calls?.filter{it!==primary && it.state!=Call.STATE_DISCONNECTED}
            ?.forEach{other->
                val person=IslandPhone78.identity(this,other)
                root.addView(text("${person.name} · ${IslandPhone78.state(other)}"))
                if(other.state==Call.STATE_RINGING){
                    val actions=row()
                    key(actions,"Answer waiting",true){Call76.answer(this){if(other.state==Call.STATE_RINGING)other.answer(0)}}
                    key(actions,"Decline waiting"){other.reject(false,null)}
                }else if(other.state==Call.STATE_HOLDING){
                    key(row(),"Switch call"){other.unhold()}
                }
            }
    }
    private fun setRoute(old:Int,type:Int){
        val service=IslandInCallService.current ?:return
        if(Build.VERSION.SDK_INT>=34){
            service.endpoints.firstOrNull{it.endpointType==type}?.let{requestEndpoint(it)}
        }else @Suppress("DEPRECATION") service.setAudioRoute(old)
    }
    private fun requestEndpoint(endpoint:CallEndpoint){
        if(Build.VERSION.SDK_INT>=34)IslandInCallService.current?.requestCallEndpointChange(endpoint,mainExecutor,
            object:android.os.OutcomeReceiver<Void,android.telecom.CallEndpointException>{
                override fun onResult(result:Void?){}
                override fun onError(error:android.telecom.CallEndpointException){runOnUiThread{
                    android.widget.Toast.makeText(this@IslandInCallActivity,"Audio route unavailable",android.widget.Toast.LENGTH_SHORT).show()}}
            })
    }
}
