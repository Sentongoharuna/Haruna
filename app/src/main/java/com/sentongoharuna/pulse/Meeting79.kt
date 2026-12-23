package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import org.json.JSONObject
import org.webrtc.*

internal class Line79(val from:String,val body:String,val spoken:Boolean=false,val id:String=newDuId(),
    recipients:Set<String> = emptySet(),val at:Long=0L){
    val pending=recipients.toMutableSet()
    private val size=pending.size
    var translation=""
    var failed=false
    fun status()=when{
        size==0->""
        pending.isEmpty()->"  ·  Delivered"
        failed->"  ·  Incomplete"
        else->"  ·  "+(size-pending.size)+"/"+size
    }
}

/** The server decides membership. Media, recognised speech and chat are sent only on member links. */
internal class Meeting79(private val a:IslandLanCallActivity,private val speech:DuSpeech75){
    private val main=Handler(Looper.getMainLooper())
    private val prefs=WorkflowSetup.prefs(a)
    private val me get()=a.ownHandle()
    val stage=MeetingStage79(a,::button)
    var mesh:GroupMesh79?=null
        private set
    val active get()=mesh!=null
    private val id get()=mesh?.id.orEmpty()
    private var pending=""
    private var invite=""
    private var deferred80:JSONObject?=null
    var waiting=emptyList<String>()
        private set
    var locked80=false
        private set
    fun requesting80()=pending.isNotEmpty()
    fun failed80(){if(!active){pending="";nonce++}}
    fun cancel80(room:String){
        if(pending.isNotBlank() && pending!="new" && pending!="scheduled")send(packet("withdraw",pending))
        else if(room.isNotEmpty())send(packet("decline",room))
        pending="";nonce++
    }
    fun enter80(row:JSONObject){
        if(!canShare() || pending.isNotEmpty() || !a.canJoin79()){a.planner80.notice("Finish other calls and unlock the phone first");return}
        pending=if(row.optString("owner")==me)"new" else "scheduled"
        if(!send(JSONObject().put("type","plan80").put("op","enter").put("id",row.getString("id")).put("at",row.getLong("at")))){
            failed80();a.planner80.notice("Reconnect to your server");return
        }
        val check=++nonce
        main.postDelayed({if(check==nonce && pending.isNotEmpty()){failed80();a.planner80.notice("Timed out · try again")}},12000)
    }
    fun join80(room:String){join(room)}
    fun resume80(){
        val request=deferred80 ?:return
        if(a.visible79() && !Call76.locked(a)){deferred80=null;receiveInvite(request)}
    }
    private var invitePrompt:AlertDialog?=null
    private var prompt:AlertDialog?=null
    private var host=""
    private val mine get()=mesh?.people?.get(me)
    private val admin get()=host==me || mine?.co==true
    private var started=0L
    private var lastDrop81=-10000L
    private var drops81=0
    private var pauses81=0
    private var requested81=false
    private var audio93=false
    private var managed93=false
    private var large93=false
    private var restores82=0
    private var auto82=prefs.getBoolean("meeting82.recover",true)
    private var draft82=""
    private var consent82:AlertDialog?=null
    private val room82 get()=stage.room82
    private fun ask82(key:String){
        val room=id
        val hosting=key.isBlank()
        if(!canShare() || !active || (!hosting && room82.signed()))return
        consent82?.dismiss()
        consent82=AlertDialog.Builder(a).setTitle(if(hosting)"Ask everyone for private minutes?" else "Allow the host to take minutes?")
            .setMessage("The host can type and save private notes on their phone. No recording or transcript is made. Everyone must agree. Leave or withdraw before saving to cancel the draft. A saved note stays on the host’s phone.")
            .setNegativeButton(if(hosting)"Cancel" else "Decline"){_,_->if(!hosting && room==id && key==room82.vote)stop82()}
            .setPositiveButton(if(hosting)"Ask everyone" else "Agree"){_,_->
                if(room==id && key==room82.vote && canShare()){
                    if(hosting)send("minuteAsk")else send(packet("minuteAllow").put("minutes",key))
                }
            }.show()
    }
    private fun stop82(){
        val key=room82.vote
        draft82="";consent82?.dismiss();consent82=null
        if(key.isNotBlank())send(packet("minuteStop").put("minutes",key))
    }
    internal fun submit82(text:String,key:String):Boolean{
        if(!active || host!=me || !canShare() || key!=room82.vote || !room82.approved || text.isBlank())return false
        draft82=text.trim().take(4000)
        return send(packet("minuteSave").put("minutes",key))
    }
    private fun write82(){
        if(!room82.approved || host!=me || !canShare())return
        val key=room82.vote
        val edit=android.widget.EditText(a).apply{
            hint="Decisions, owners and next steps";minLines=4;maxLines=9;isSaveEnabled=false
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            filters=arrayOf(android.text.InputFilter.LengthFilter(4000))
            if(android.os.Build.VERSION.SDK_INT>=26)importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
        }
        consent82?.dismiss()
        consent82=AlertDialog.Builder(a).setTitle("Private minutes").setView(edit)
            .setMessage("Everyone agreed. Save on this phone only.")
            .setNegativeButton("Discard",null).setPositiveButton("Save"){_,_->
                if(!submit82(edit.text.toString(),key))show("Check the note and consent")
            }.create().apply{window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);show()}
    }
    private var auto81=prefs.getBoolean("meeting81.auto",true)
    private fun drop81(){
        if(now-lastDrop81>2000L)drops81++
        lastDrop81=now
    }
    internal fun fallBack81(){
        val m=mesh ?:return
        if(!auto81 || requested81 || m.voice81 || lost!=0L)return
        pauseCamera(false);endScreen(true)
        requested81=send(packet("voiceOnly").put("on",true))
        sendDevices()
        if(requested81){pauses81++;show("Weak connection · switching to audio")}
    }
    private fun restore81(){
        if(audio93){show("This room is audio only");return}
        if(send(packet("voiceOnly").put("on",false)))show("Restoring video · your camera stays off")
    }
    private var lost=0L
    private var focus=""
    private var speaker=prefs.getBoolean("group79.speaker",true)
    private var saver=prefs.getBoolean("group79.saver",false)
    private var mic=false
    private var microphone:AudioTrack?=null
    private var blocked=false
    private var front=true
    private var camera:VideoCamera78?=null
    private val preview=Preview78{if(camera!=null)stage.frame(me,it)}
    private var wantCamera=false
    private var screen:Share79?=null
    private var grant:Intent?=null
    private var consentRoom=""
    private var consentRoster=""
    private var vote=""
    private var asked=""
    private var spoken=""
    private var rejected=""
    private val history=mutableListOf<Line79>()
    private val seen=linkedSetOf<String>()
    private var lastRetry=0L
    private var lastBanner=0L
    private var nonce=0
    private val now get()=SystemClock.elapsedRealtime()
    private fun canShare()=a.visible79() && !Call76.locked(a) && IslandInCallService.active()==null && !Call76.warn(a)
    private fun show(s:String){
        if(!active){a.show(s);return}
        stage.status(s);lastBanner=now
    }
    private fun packet(op:String,r:String=id)=JSONObject().put("type","group79").put("op",op).put("id",r)
    private fun send(e:JSONObject)=a.groupRelay79(e)
    private fun send(op:String)=send(packet(op))
    private fun select(title:String,values:List<String>,action:(Int)->Unit){
        val key=id
        AlertDialog.Builder(a).setTitle(title).setItems(values.toTypedArray()){_,i->if(active && id==key)action(i)}
            .setNegativeButton("Cancel",null).show()
    }
    private fun join(room:String,voiceKey:String="",large:Boolean=false){
        if(active || pending.isNotEmpty() || !a.canJoin79()){show("Connect to Server 6.3.1 and finish any other call");return}
        if(!canShare()){show("Return to the unlocked phone and finish recording first");return}
        pending=if(voiceKey.isNotEmpty())"voice."+voiceKey else room.ifEmpty{"new"}
        val request=packet(if(voiceKey.isNotBlank())"voice93" else if(room.isEmpty())"create" else "join",room)
            .put("key",voiceKey).put("large93",large).put("v93",true)
        if(!send(request)){pending="";show("Reconnect to the server");return}
        show("Joining group call…")
        val check=++nonce
        main.postDelayed({if(check==nonce && pending.isNotEmpty()){pending="";show("No reply from the host")}},12000)
    }
    fun create()=join("")
    fun start(){
        if(!a.canJoin79()){show("Sign in to DU Call Server 6.3.1 first");return}
        val ok=a.groupMic79()
        val dialog=AlertDialog.Builder(a).setTitle("Start a group call")
            .setMessage("Invite up to seven online people. Your camera and microphone start off. "+
                if(ok)"Choose Invite after the room opens." else "Allow microphone access for voice, or join with text and incoming audio.")
            .setPositiveButton(if(ok)"Start muted" else "Listen and type"){_,_->create()}
            .setNegativeButton("Cancel",null)
        if(a.internet84)dialog.setNeutralButton("Voice rooms"){_,_->voiceRooms93()}
        else if(!ok)dialog.setNeutralButton("Allow mic"){_,_->a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),710)}
        dialog.show()
    }
    private fun voiceRooms93(){
        val prefs93=a.duSharedPreferences("du92Rooms",0)
        val owner=Cloud84.me
        val keys=prefs93.all.keys.filter{it.startsWith(owner+".")}.sorted()
        a.pick76("Join muted · audio only",listOf("Start a 12-person voice conference")+keys.map{"Group · "+prefs93.getString(it,"Room")}){i->
            if(owner==Cloud84.me && a.internet84) {
                val key=if(i==0)"" else keys[i-1].substringAfter(".")
                AlertDialog.Builder(a).setTitle(if(i==0)"Voice conference" else "Managed voice room")
                    .setMessage(if(i==0)"Invite up to eleven updated phones. Use Wi-Fi. Every participant connects to every other phone."
                        else "All current group members can enter this shared room. Join with microphone off. Membership changes close the current session.")
                    .setPositiveButton("Join muted"){_,_->if(owner==Cloud84.me&&a.internet84)join("",key,i==0)}
                    .setNegativeButton("Cancel",null).show()
            }
        }
    }
    private fun receiveInvite(e:JSONObject){
        val room=e.getString("id")
        if(room==invite || room==pending)return
        if(!a.visible79() || Call76.locked(a)){deferred80=e;return}
        if(active || pending.isNotBlank() || invite.isNotEmpty() || !a.canJoin79()){
            send(packet("decline",room));return
        }
        invite=room
        fun answer(yes:Boolean){
            if(room!=invite)return
            invite="";invitePrompt=null
            if(yes)a.planner80.lobby(e.optString("host"),room,false) else send(packet("decline",room))
        }
        invitePrompt=AlertDialog.Builder(a).setTitle("@"+e.optString("from")+" invited you")
            .setMessage((if(e.optBoolean("large93"))"Voice conference hosted by @" else "Group call hosted by @")+e.optString("host")+" · "+e.optInt("count")+" already in the room.\n\n"+
                if(a.groupMic79())"Start with microphone and camera off. Use People to check who is present."
                else "Microphone unavailable. Join with live text, video and incoming audio.")
            .setPositiveButton("Check & request"){_,_->answer(true)}.setNegativeButton("Decline"){_,_->answer(false)}
            .setOnCancelListener{answer(false)}.show()
        main.postDelayed({if(invite==room){invitePrompt?.dismiss();answer(false)}},90000)
    }
    fun invite(h:String){if(active && admin && h !in mesh!!.people)send(packet("invite").put("to",h))}
    private fun inviteList(){
        val current=mesh ?:return
        if(!admin){show("Ask the host for an invitation");return}
        if(managed93){show("Invite members in Messages · Managed groups");return}
        if(current.people.size>=(if(large93)12 else 8)){show("All seats are in use");return}
        val options=(a.groupPeers79-current.people.keys-DuDirectory.busy).sorted()
        if(a.internet84){
            a.pick76("Add to this call",listOf("Enter DU number")+options.map{Cloud84.label(it)}){i->
                if(i==0)a.edit76("Add to call","","DU number",32){s->
                    val h=Cloud84.handle(s)
                    if(h.isNotEmpty()){a.cloudPeer84(h);invite(h)}else show("Check the DU number")
                }else invite(options[i-1])
            }
            return
        }
        if(options.isEmpty()){show("No other compatible phones online");return}
        select("Invite to this call",options.map{"@"+it}){invite(options[it])}
    }
    fun event(e:JSONObject){
        val room=e.optString("id")
        when(e.optString("op")){
            "invite"->receiveInvite(e)
            "cancel"->{
                if(deferred80?.optString("id")==room)deferred80=null
                if(invite==room){invitePrompt?.dismiss();invite="";invitePrompt=null}
                if(room==pending || a.planner80.hasRoom(room)){failed80();a.planner80.cancelled(e.optString("notice"))}
            }
            "waiting"->{
                if(pending!=room && pending!="scheduled"){send(packet("withdraw",room));return}
                nonce++;pending=room
                a.planner80.lobby(e.optString("host"),room,true)
            }
            "error"->{failed80();if(a.planner80.visible)a.planner80.notice(e.optString("notice"))else show(e.optString("notice"))}
            "notice"->if(room==id)show(e.optString("notice"))
            "minuteSaved"->if(active && room==id && host==me && draft82.isNotEmpty() && e.optString("minutes")==room82.vote && room82.approved){
                val saved=runCatching{Minutes82.save(a,draft82,room82.agreed)}.isSuccess
                draft82="";show(if(saved)"Saved in Meetings · Private minutes" else "This device could not save minutes")
            }
            "closed"->if(room==id)finish(e.optString("notice"))
            "signal"->mesh?.signal(e)
            "shareDenied"->if(room==id){endScreen(false);show(e.optString("notice"))}
            "state"->if(room.isNotBlank()){
                if(!active){
                    val matched=e.optBoolean("managed93")&&pending=="voice."+e.optString("key93")
                    if((pending!="new" && pending!=room && !matched) || !a.canJoin79() ||
                        (pending=="new" && e.optString("host")!=me)){send(packet("leave",room));return}
                    pending="";nonce++
                    if(a.planner80.visible)a.planner80.close()
                    runCatching{
                        val (factory,track)=a.groupMedia79()
                        microphone=track;track?.setEnabled(false)
                        mesh=GroupMesh79(room,me,factory,track,a::groupTurn79,{send(it)},stage::frame,::receive,::redraw)
                    }.onFailure{
                        send(packet("leave",room));a.closeMedia79();show("Group media could not start");return
                    }
                    audio93=e.optBoolean("audio93");managed93=e.optBoolean("managed93");large93=e.optBoolean("large93")
                    drops81=0;pauses81=0;lastDrop81=-10000L;requested81=false
                    mesh?.interrupted81=::drop81
                    mesh?.deteriorated81=::fallBack81
                    restores82=0
                    mesh?.recovered82={if(!audio93 && auto82 && mesh?.voice81==true && canShare() && lost==0L)restore81()}
                    started=now;lost=0L;front=true;focus="";mic=false;blocked=false
                    stage.root.visibility=View.VISIBLE
                    a.groupChanged79(true)
                    stage.tab(false)
                    show(if(managed93)"Managed room · joined muted" else if(e.optString("host")==me)"Tap Invite to add people" else "Joined with mic and camera off")
                    main.post(tick)
                }
                if(room==id)roster(e)
            }
        }
    }
    private fun roster(e:JSONObject){
        val m=mesh ?:return
        val next=seats79(e)
        val own=next[me] ?:run{finish("You left the call");return}
        if(!own.online)return
        val changed=m.people.mapValues{it.value.session to it.value.online}!=next.mapValues{it.value.session to it.value.online}
        if(changed && m.people.isNotEmpty()){
            val added=next.keys-m.people.keys
            if(added.isNotEmpty()){
                pauseCamera(false);mic=false;microphone?.setEnabled(false)
                sendDevices()
                show("@"+added.first()+" joined · mic and camera paused")
            }
            endScreen(false)
            if(vote.isNotBlank())clearVote()
            history.filter{it.pending.any{h->h !in next.keys}}.forEach{it.failed=true}
        }
        if(own.locked && mic){mic=false;microphone?.setEnabled(false);speech.transmit(false);show("A host muted your microphone")}
        if(lost!=0L){lost=0;show("Rejoined · mic and camera off")}
        host=e.getString("host")
        fun queue(key:String):List<String>{
            val names=e.optJSONArray(key) ?:return emptyList()
            return (0 until names.length()).map{names.getString(it)}
        }
        val before=waiting
        waiting=queue("waiting");locked80=e.optBoolean("locked")
        stage.access(waiting,queue("invited"),locked80)
        if((waiting-before.toSet()).isNotEmpty())show("Entry requested · open People to review")
        if(focus !in next)focus=""
        if(e.optString("share")!=me && screen!=null)endScreen(false)
        m.saver=saver
        val previous=m.turn81
        val lastKey=room82.vote
        val wasVoice=m.voice81
        stage.plan83=e.optString("plan83")
        room82.receive(e)
        if(lastKey!=room82.vote){
            consent82?.dismiss();consent82=null;draft82=""
            if(room82.vote.isNotBlank() && !room82.signed())ask82(room82.vote)
        }
        m.roster(e)
        if(wasVoice && !m.voice81){restores82++;show("Video restored · your camera is off")}
        if(m.voice81)requested81=false
        if(m.turn81!=previous && m.turn81.isNotEmpty())show(if(m.turn81==me)"Your turn · choose Mic to speak" else "Next speaker · @"+m.turn81)
        if(m.share==me && screen==null){
            val g=grant
            grant=null
            if(g==null || !validGrant())endScreen(true)
            else{
                val stream=Share79(a.applicationContext,g,m){endScreen(true)}
                screen=stream
                runCatching{stream.start()}.onFailure{endScreen(true);show("Screen sharing unavailable")}
            }
        }
        val key=e.optString("vote")
        if(vote!=key)clearVote()
        vote=key
        if(key.isNotEmpty() && key!=rejected){
            if(!speech.ready || !canShare()){withdraw();return}
            if(e.optBoolean("captions") && next.values.all{it.online && it.approved} && own.approved){
                if(spoken!=key){
                    spoken=key;speech.start(key);speech.transmit(mic && !blocked)
                    show("Captions on · uncertain words use [?]")
                }
            }else if(!own.approved && asked!=key){
                asked=key;consent(key,e.optString("requester"))
            }
        }
        redraw()
    }
    fun redraw(){
        val m=mesh ?:return
        if(m.people.isEmpty())return
        val chosen=m.share.ifEmpty{focus.ifEmpty{if(speaker)m.focus else ""}}
        val label=when{m.share.isNotEmpty()->"Screen";focus.isNotEmpty()->"Unpin";speaker->"Auto";else->"Grid"}
        val cc=when{spoken!=""->"Stop CC";vote!=""->"Stop vote";else->"Captions"}
        stage.draw(m,host,chosen,label,mine?.locked==true,mic,camera!=null,cc,saver)
    }
    private fun manage(h:String){
        val current=mesh ?:return
        val p=current.people[h] ?:return
        if(h==me)return
        val choices=linkedMapOf<String,()->Unit>()
        choices[if(focus==h)"Unpin" else "Pin video"]={button("tile/"+h)}
        choices[if(current.quiet(h))"Hear on this phone" else "Mute on this phone"]={current.silence(h)}
        if(me==host)choices[if(room82.moderator(h))"Remove moderator" else "Appoint moderator"]={command("moderate",h,!room82.moderator(h))}
        if(!admin && room82.moderator(me) && !room82.moderator(h) && !p.co && h!=host){
            choices[if(p.locked)"Allow to unmute" else "Mute for everyone"]={command(if(p.locked)"release" else "mute",h)}
        }
        if(admin && h!=host && ((!p.co && !room82.moderator(h)) || me==host)){
            choices[if(p.locked)"Allow to unmute" else "Mute for everyone"]={command(if(p.locked)"release" else "mute",h)}
            if(me==host)choices[if(p.co)"Remove co-host role" else "Make co-host"]={command("co",h,!p.co)}
            if(current.share==h)choices["Stop screen sharing"]={command("share",h)}
            choices["Remove from group"]={
                AlertDialog.Builder(a).setTitle("Remove @$h from this call?").setMessage("They cannot rejoin this meeting.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->if(mesh===current)command("remove",h)}.show()
            }
        }
        select("@"+h,choices.keys.toList()){choices.values.elementAt(it)()}
    }
    fun command(op:String,h:String,on:Boolean=false){if(active)send(packet(op).put("to",h).put("on",on))}
    private fun sendDevices(){
        if(active && lost==0L)send(packet("devices").put("mic",mic && !blocked).put("camera",camera!=null))
        IslandAppCallState.muted=!mic || blocked
    }
    fun systemMute(quiet:Boolean){
        blocked=quiet
        if(quiet){mic=false;microphone?.setEnabled(false);speech.transmit(false)}
        sendDevices();redraw()
    }
    private fun toggleMic(){
        if(!a.groupMic79() || microphone==null){show("Allow mic access before joining");return}
        if(blocked || mine?.locked==true){show("Microphone muted by host or phone");return}
        if(!mic && (!canShare() || lost!=0L)){show("Microphone unavailable");return}
        mic=!mic;microphone?.setEnabled(mic)
        speech.transmit(mic && spoken.isNotEmpty());sendDevices();redraw()
    }
    private fun pauseCamera(report:Boolean=true){
        wantCamera=false
        val c=camera ?:return
        camera=null;c.close()
        if(report)sendDevices()
        redraw()
    }
    private fun camera(){
        val m=mesh ?:return
        if(m.voice81 || requested81){restore81();return}
        if(!canShare() || lost!=0L || screen!=null || consentRoom!=""){show("Camera unavailable while sharing or reconnecting");return}
        if(a.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            wantCamera=true
            a.requestPermissions(arrayOf(Manifest.permission.CAMERA),791);return
        }
        if(camera!=null)return
        val c=VideoCamera78(a.applicationContext,m,preview,{reason->pauseCamera();show(reason)},{redraw()})
        camera=c;c.start(front,0);sendDevices();redraw()
    }
    fun permission(granted:Boolean){
        if(wantCamera && granted && active)camera()
        else if(wantCamera)show("Camera permission declined")
        wantCamera=false
    }
    private fun rosterKey()=mesh?.people?.keys?.joinToString(",").orEmpty()
    private fun validGrant()=active && consentRoom==id && consentRoster==rosterKey() && lost==0L &&
        !Call76.locked(a) && IslandInCallService.active()==null && !Call76.warn(a)
    private fun share(){
        val m=mesh ?:return
        if(m.voice81 || requested81){show("Restore video before sharing");return}
        if(screen!=null || consentRoom.isNotEmpty()){endScreen(true);return}
        if(m.share.isNotBlank()){show("@"+m.share+" is sharing");return}
        if(!canShare() || m.online.isEmpty() || lost!=0L){show("Wait for a connected participant");return}
        AlertDialog.Builder(a).setTitle("Share with this group?")
            .setMessage("Your camera will turn off. Choose one app if available. A full screen can expose messages and notifications. DU shares the image only. Leaving the meeting screen mutes your mic.\n\nStop from the notification or return here and tap Stop.")
            .setNegativeButton("Cancel",null).setPositiveButton("Choose screen"){_,_->
                if(mesh===m && canShare() && m.share.isEmpty()){
                    pauseCamera();consentRoom=id;consentRoster=rosterKey()
                    runCatching{
                        val manager=a.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                        a.startActivityForResult(manager.createScreenCaptureIntent(),792)
                    }.onFailure{endScreen(false);show("Android screen capture unavailable")}
                }
            }.show()
    }
    fun result(code:Int,data:Intent?){
        if(code!=Activity.RESULT_OK || data==null || !validGrant()){
            endScreen(false);show("Screen sharing cancelled");return
        }
        grant=data
        if(!send(packet("share").put("on",true).put("src",mine?.session).put("roster",consentRoster)))endScreen(false)
        main.postDelayed({if(grant===data)endScreen(true)},8000)
    }
    private fun endScreen(notify:Boolean){
        val running=screen
        val busy=running!=null || grant!=null || consentRoom.isNotBlank()
        screen=null;grant=null;consentRoom="";consentRoster=""
        running?.close()
        if(active && notify && (busy || mesh?.share==me))send(packet("share").put("on",false))
        if(busy)redraw()
    }
    private fun clearVote(){
        prompt?.dismiss();prompt=null
        if(spoken.isNotEmpty())speech.stop()
        spoken="";asked="";vote=""
        history.removeAll{it.spoken};stage.lines(history)
    }
    fun withdraw(){
        val key=vote
        if(key.isEmpty())return
        rejected=key;clearVote()
        send(packet("stop").put("vote",key));redraw();show("Captions stopped")
    }
    private fun consent(key:String,from:String){
        val current=mesh ?:return
        prompt?.dismiss()
        val title=if(from.isBlank())"Ask everyone for captions?" else "@$from requests captions"
        prompt=AlertDialog.Builder(a).setTitle(title)
            .setMessage("Only after everyone agrees, each phone recognises its own outgoing DU speech and shares words with this group. Anyone can stop it. Translation can be inaccurate. A change of members requires a fresh vote.")
            .setNegativeButton("Decline"){_,_->if(key.isNotBlank() && key==vote)withdraw()}
            .setOnCancelListener{if(key.isNotBlank() && key==vote)withdraw()}
            .setPositiveButton(if(key.isBlank())"Allow and ask" else "Allow"){_,_->
                if(mesh===current && key==vote && canShare() && speech.ready){
                    if(key.isBlank())send("ask")else send(packet("yes").put("vote",key))
                }else if(key==vote)withdraw()
            }.show()
    }
    private fun captions(){
        if(vote.isNotBlank()){withdraw();return}
        if(!speech.ready){
            AlertDialog.Builder(a).setTitle("Prepare captions before joining")
                .setMessage("Use Guided setup to download the speech model over Wi-Fi on all phones. Choose a translation language there too.")
                .setPositiveButton("OK",null).show()
            return
        }
        if(mesh?.online.isNullOrEmpty() || !canShare()){show("Waiting for the group");return}
        consent("","")
    }
    fun spoken(key:String,text:String){
        if(!active || key!=spoken || spoken.isEmpty() || !mic || blocked || !canShare())return
        val line=Line79(me,text.take(1200),true)
        mesh?.broadcast(JSONObject().put("kind","spoken").put("vote",key).put("body",line.body).put("key",line.id))
        add(line)
    }
    private fun add(line:Line79){
        if(history.size>=120)history.removeAt(0)
        history.add(line);stage.lines(history,line.from!=me)
        if(line.spoken){
            val key=spoken
            speech.translate(key,line.body){translated->
                if(key==spoken && line in history){line.translation=translated;stage.lines(history)}
            }
        }
    }
    private fun deliver(line:Line79){
        val m=mesh ?:return
        val data=JSONObject().put("kind","typed").put("key",line.id).put("body",line.body)
        for(to in line.pending)if(to in m.online)m.post(to,data)
    }
    internal val messages79:List<Line79> get()=history.toList()
    private fun submit(){
        val m=mesh ?:return
        val body=stage.draft.text.toString().trim().take(1200)
        if(body.isBlank())return
        val recipients=m.people.keys-me
        if(recipients.isEmpty()){show("Invite someone first");return}
        val item=Line79(me,body,false,recipients=recipients,at=now)
        stage.draft.setText("");add(item);deliver(item)
    }
    private fun receive(h:String,msg:JSONObject){
        val m=mesh ?:return
        val key=msg.optString("key")
        if(h !in m.people || key.length !in 1..60)return
        val kind=msg.optString("kind")
        if(kind=="receipt"){
            val line=history.firstOrNull{it.from==me && !it.spoken && it.id==key} ?:return
            if(line.pending.remove(h))stage.lines(history)
            return
        }
        val body=msg.optString("body").trim()
        if(body.isBlank() || body.length>1200)return
        if(kind=="spoken"){
            if(spoken.isEmpty() || msg.optString("vote")!=spoken || m.people[h]?.mic!=true || !canShare())return
        }else if(kind=="typed")m.post(h,JSONObject().put("kind","receipt").put("key",key))
        else return
        if(!seen.add(h+"/"+key))return
        if(seen.size>500)seen.remove(seen.first())
        add(Line79(h,body,kind=="spoken",key))
    }
    private fun settings(){
        val names=listOf(if(speaker)"Automatic speaker · On" else "Automatic speaker · Off",
            if(saver)"Data saver · On" else "Data saver · Off","Switch front / rear camera",
            "Translation · "+speech.language.ifBlank{"Original only"},"Reset meeting preferences",
            "Auto audio fallback · "+(if(auto81)"On" else "Off"),
            "Recover incoming video · "+(if(auto82)"On" else "Off"))
        select("Meeting settings",names){n->
            when(n){
                0->{speaker=!speaker;focus=""}
                1->{saver=!saver;mesh?.saver=saver}
                2->{front=!front;if(camera!=null){pauseCamera();camera()}else show(if(front)"Front camera selected" else "Rear camera selected")}
                3->speech.languages()
                5->{auto81=!auto81}
                6->{auto82=!auto82}
                4->{auto82=true;auto81=true;speaker=true;saver=false;mesh?.saver=false;front=true;focus="";pauseCamera();endScreen(true);mic=false;microphone?.setEnabled(false);speech.transmit(false);sendDevices()}
            }
            prefs.edit().putBoolean("meeting82.recover",auto82).putBoolean("meeting81.auto",auto81).putBoolean("group79.speaker",speaker).putBoolean("group79.saver",saver).apply()
            redraw()
        }
    }
    fun button(which:String){
        if(!active)return
        when(which){
            "workspace"->stage.open83()
            "room82"->stage.roomTab82()
            "minuteAsk"->if(mesh?.people?.size==1)show("Invite someone first")else ask82("")
            "minuteReview"->ask82(room82.vote)
            "minuteWrite"->write82()
            "minuteStop"->stop82()
            "hand"->mesh?.let{command("hand","",me !in it.hands81 && it.turn81!=me)}
            "mic"->toggleMic()
            "cam"->if(camera==null)camera()else pauseCamera()
            "share"->share()
            "lock80"->if(host==me){
                if(locked80)command("lock","",false)
                else select("Lock and cancel pending entry requests?",listOf("Lock meeting")){command("lock","",true)}
            }
            "invite"->if(locked80)show("The meeting is locked") else inviteList()
            "chat"->stage.tab(false)
            "people"->stage.tab(true)
            "send"->submit()
            "cc"->captions()
            "more"->settings()
            "redraw"->redraw()
            "view"->{
                if(focus.isNotEmpty())focus="" else speaker=!speaker
                redraw()
            }
            "leave"->if(me==host)select("Leave this group?",listOf("Leave and transfer host","End for everyone")){
                leave(it==1)
            }else leave(false)
            else->when{
                which.startsWith("timer/")->send(packet("timer").put("action",which.substringAfter('/')).put("index",room82.index))
                which.substringBefore('/') in listOf("admit","deny","retract","grant","first","lower","done")->command(which.substringBefore('/'),which.substringAfter('/'))
                which.startsWith("person/")->manage(which.substringAfter('/'))
                which.startsWith("tile/")->{val h=which.substringAfter('/');focus=if(h==focus)"" else h;redraw()}
            }
        }
    }
    private val tick=object:Runnable{
        override fun run(){
            val m=mesh ?:return
            val elapsed=(now-started)/1000
            if(lost!=0L && now-lost>(if(stage.plan83.isEmpty())35000L else 60000L)){leave(false);a.show("Meeting connection expired");return}
            if(Call76.locked(a) || IslandInCallService.active()!=null){
                interrupt()
            }
            val up=m.online.size
            val healthy=lost==0L && up==m.people.size-1
            stage.metrics(m)
            stage.elapsed("%02d:%02d".format(java.util.Locale.ROOT,elapsed/60,elapsed%60),healthy,m.people.size,large93)
            if(now-lastBanner>4600 || lost!=0L)stage.status(when{
                lost!=0L->"Reconnecting · mic and camera off"
                audio93->"Voice room · "+m.people.size+" present"
                m.voice81->"Audio only · tap Video to restore"
                m.turn81==me->"Your turn · mic "+(if(mic)"on" else "off")
                m.turn81!=""->"Floor   ·   @"+m.turn81
                m.hands81.isNotEmpty()->"Hands raised · "+m.hands81.size
                screen!=null->"Screen shared · tap Stop to finish"
                vote!="" && spoken==""->"Waiting for caption approval"
                spoken!=""->"Captions on · "+speech.language.ifBlank{"English"}
                waiting.isNotEmpty()->"Waiting for approval · open People"
                m.people.size<2->"Invite up to seven people"
                !healthy->"$up connected · waiting for others"
                m.share!=""->"@"+m.share+" is sharing"
                else->"Connected   ·   "+(if(speaker)"Active speaker" else "Grid")
            })
            if(now-lastRetry>2500 && lost==0L){
                lastRetry=now
                for(line in history.filter{it.pending.isNotEmpty() && !it.failed}){
                    if(now-line.at>60000){line.failed=true;stage.lines(history)}else deliver(line)
                }
            }
            main.postDelayed(this,1000)
        }
    }
    fun interrupt(){
        if(!active)return
        if(mic){mic=false;microphone?.setEnabled(false);speech.transmit(false);sendDevices()}
        if(vote.isNotEmpty())withdraw()
        pauseCamera()
        if(screen!=null || grant!=null)endScreen(true)
        redraw()
    }
    fun background(){
        if(!active)return
        if(room82.vote.isNotBlank())stop82()
        if(mic){mic=false;microphone?.setEnabled(false);sendDevices()}
        speech.transmit(false);withdraw();pauseCamera()
        mesh?.visible=screen!=null
        redraw()
    }
    fun foreground(){mesh?.visible=true;redraw()}
    fun offline(canRetry:Boolean){
        deferred80=null;invite="";invitePrompt?.dismiss();invitePrompt=null;pending=""
        if(!active)return
        draft82="";consent82?.dismiss();consent82=null
        if(lost==0L)drop81()
        if(!canRetry){finish("Disconnected from meeting");return}
        if(lost==0L)lost=now
        interrupt();mesh?.visible=false
        val m=mesh ?:return
        m.suspend79()
        show(if(stage.plan83.isEmpty())"Reconnecting · up to 35 seconds" else "Reconnecting · holding your seat for 60 seconds")
    }
    val reconnecting83 get()=lost!=0L
    fun rejoin(){
        if(active && lost!=0L){mesh?.visible=a.visible79();send("rejoin")}
    }
    fun leave(end:Boolean){
        if(active){send(if(end)"end" else "leave");finish("Meeting ended")}
    }
    private fun finish(reason:String){
        main.removeCallbacksAndMessages(null);pending="";nonce++
        val m=mesh ?:return
        consent82?.dismiss();consent82=null;draft82=""
        if(started>0)runCatching{Reports81.save(a,now-started,drops81,m.usage81(),pauses81,restores82)}
        clearVote();endScreen(false);pauseCamera(false)
        mic=false;microphone?.setEnabled(false);microphone=null
        mesh=null;m.close()
        a.planner80.desk83.documents.clear()
        waiting=emptyList();locked80=false;seen.clear();history.clear();stage.clear()
        blocked=false;focus="";host="";lost=0;started=0;lastBanner=0;rejected=""
        a.closeMedia79();a.groupChanged79(false);a.show(reason)
    }
    fun destroy(){
        if(active)leave(false)
        invitePrompt?.dismiss();prompt?.dismiss()
        main.removeCallbacksAndMessages(null)
    }
}
