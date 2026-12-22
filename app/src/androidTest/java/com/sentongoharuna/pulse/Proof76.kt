package com.sentongoharuna.pulse

import android.content.ContentUris
import android.content.ContentValues
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import org.json.JSONObject
import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.EditText
import java.io.File

/** Capture app views from the emulator with instrumented, fictional contacts only. */
internal fun verify76(test:Instrumentation,app:Context){
    fun ui(f:()->Unit){
        var failure:Throwable?=null
        test.runOnMainSync{try{f()}catch(t:Throwable){failure=t}}
        failure?.let{throw it}
    }
    fun snap(a:Activity,file:String){
        test.waitForIdleSync()
        Thread.sleep(600)
        test.waitForIdleSync()
        lateinit var bmp:Bitmap
        ui{
            val v=a.findViewById<View>(android.R.id.content)
            check(v.isShown && v.width>0 && v.height>0){"No rendered content in "+a.localClassName}
            if(file=="Dialler"){
                for(key in listOf("du76_call","du76_app")){
                    val b=v.findViewWithTag<View>(key)
                    val area=android.graphics.Rect()
                    check(b.getGlobalVisibleRect(area) && area.height()>=b.height-1 && area.width()>=b.width-1){
                        "Clipped call action "+key+" "+area+" / "+b.width+" by "+b.height
                    }
                }
            }
            bmp=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bmp))
        }
        File(app.filesDir,file+"-82.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}
        bmp.recycle()
    }
    val people=listOf("Amina Kato","Daniel Ouma","Grace Nakato","Irene Nanyonga","James Okello","Josephine Ali","Mark Ssenyonga","Patricia Naki","Sarah Musa","Tim Atim").mapIndexed{i,n->
        Person76(201L+i,n,"+256 700 000 00"+i,listOf("Kivu Estates","Lake Studio","Hill Dental","Park Foods","Green Hardware")[i%5])
    }
    val p=people.first()
    val a=test.startActivitySync(Intent(app,DuPhone76::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("number","")) as DuPhone76
    test.waitForIdleSync()
    val wide=a.resources.configuration.screenWidthDp>=630
    val root=a.window.decorView
    try{
        ui{
            DuPhone76::class.java.getDeclaredField("fixture").apply{isAccessible=true}.setBoolean(a,true)
            a.people=people;a.events=emptyList();a.go(0)
            for(d in "26462")check(root.findViewWithTag<View>("du76_"+d).performClick())
            check(a.raw=="26462"){"T9 input "+a.raw}
            val edit=root.findViewWithTag<EditText>("du76_number")
            edit.setSelection(1);root.findViewWithTag<View>("du76_3").performClick()
            check(a.raw=="236462"){"Insert at selection "+a.raw}
            a.use(p)
        }
        snap(a,"Dialler")
        ui{
            Data76.put(a,p.phone,"site","Ntinda Plaza")
            Data76.put(a,p.phone,"unit","2B · Second floor")
            Data76.put(a,p.phone,"tags","Retail, follow-up")
            Data76.put(a,p.phone,"role","Manager")
            a.profile(p)
        }
        snap(a,"Profile")
        ui{a.go(3)}
        snap(a,"Settings")
        ui{a.go(0);check(a.raw=="+256700000000")}
    }finally{ui{a.finish()}}
    test.waitForIdleSync()
    val b=test.startActivitySync(Intent(app,DuRing76::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("name",p.name).putExtra("number",p.phone)) as DuRing76
    try{
        snap(b,"Ringing")
        ui{check(b.window.decorView.findViewWithTag<View>("du76_preview_answer").performClick())}
        snap(b,"Voice")
    }finally{ui{b.finish()}}
    test.waitForIdleSync()
    val invite=File(app.filesDir,"seed77")
    val code=invite.readText().trim()
    invite.delete()
    check(code.startsWith("127.0.0.1|studio|phone|")){"Missing local test server"}
    val c=test.startActivitySync(Intent(app,IslandLanCallActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandLanCallActivity
    val peerFile=File(app.filesDir,"peer77")
    val peer=DuPeer77(peerFile.readText().trim())
    peerFile.delete()
    peer.enrol()
    val extra=File(app.filesDir,"third79")
    val third=DuPeer77(extra.readText().trim());extra.delete()
    third.enrol()
    val pane=c.window.decorView
    fun tap(tag:String){ui{check(pane.findViewWithTag<View>("du77_"+tag).performClick())}}
    try{
        snap(c,"Setup")
        tap("wifi")
        ui{pane.findViewWithTag<EditText>("du77_invite").setText(code)}
        tap("connect")
        fun signedIn(){
            var online=false
            for(step in 1..75){
                Thread.sleep(200);ui{online=DuDirectory.online && c.ownHandle()=="studio"}
                if(online)break
            }
            check(online){"Could not enrol with companion over pinned TLS"}
            ui{check(pane.findViewWithTag<EditText>("du77_invite").text.isEmpty())}
        }
        signedIn()
        snap(c,"Network")
        tap("devices");snap(c,"Devices")
        tap("connect")
        ui{check(!DuDirectory.online)}
        tap("connect");signedIn()
        tap("calls")
        ui{
            check("office" in DuDirectory.available)
            pane.findViewWithTag<EditText>("du77_target").setText(peer.duId)
        }
        tap("muted");tap("call")
        for(step in 1..140){
            var ready=false;Thread.sleep(200)
            ui{ready=c.active() && c.liveChannel() && c.remote()=="office"}
            if(ready)break
        }
        ui{
            check(c.liveChannel() && c.remote()=="office"){"No WebRTC link for the dialled DU number"}
            pane.findViewWithTag<EditText>("du74_composer").setText("Can you read this?")
        }
        tap("send")
        check(peer.received.await(8,java.util.concurrent.TimeUnit.SECONDS))
        check(peer.ack.await(8,java.util.concurrent.TimeUnit.SECONDS))
        snap(c,"TextCall")
        ui{
            val transcript=pane.findViewWithTag<android.widget.TextView>("du77_messages").text.toString()
            check(transcript.contains("Delivered") && transcript.split("Yes, loud and clear.").size==2){"Delivery receipt or deduplication failed"}
        }
        fun waitFor(why:String,condition:()->Boolean){
            for(i in 1..140){
                var ready=false
                ui{ready=condition()}
                if(ready)return
                check(!peer.failed){"Video peer failed while waiting for "+why}
                Thread.sleep(150)
            }
            error("Timed out waiting for "+why)
        }
        fun button78(id:String){ui{check(pane.findViewWithTag<View>("du78_"+id).performClick())}}
        ui{c.request78(false)}
        waitFor("consent request"){peer.invitation}
        ui{
            check(!c.videoActive78() && c.cameraCount78()==0 && c.videoCount78()==0)
            peer.acceptVideo()
        }
        waitFor("decoded moving video"){c.videoActive78() && c.videoCount78()>=3}
        ui{
            check(c.cameraCount78()==0)
            val rect=android.graphics.Rect()
            val stage=pane.findViewWithTag<View>("du78_stage")
            val text=pane.findViewWithTag<View>("du74_composer")
            check(stage.getGlobalVisibleRect(rect) && rect.height()>0)
            check(text.getGlobalVisibleRect(rect) && rect.height()>=text.height-1)
        }
        snap(c,"Video")
        button78("island")
        button78("cam")
        waitFor("emulator camera and return video"){c.cameraCount78()>2 && peer.receivedCamera>=2}
        snap(c,"Both")
        button78("cam")
        waitFor("camera pause"){peer.off}
        ui{check(c.active() && c.liveChannel() && c.videoActive78())}
        button78("voice")
        ui{
            check(!c.videoActive78() && c.active() && c.liveChannel())
            check(pane.findViewWithTag<android.widget.TextView>("du77_messages").text.contains("Delivered"))
            c.islandEnd()
        }
        Thread.sleep(500)
        val group=c.meeting79
        fun action79(name:String){ui{check(pane.findViewWithTag<View>("du79_"+name).performClick())}}
        val planner=c.planner80
        fun action80(name:String){ui{check(pane.findViewWithTag<View>("du80_"+name).performClick())}}
        action80("open")
        action80("new");action80("freq_weekly")
        snap(c,"Schedule")
        ui{planner.save("Production review",peer.wall80(),"Africa/Kampala","weekly")}
        waitFor("server agenda"){planner.rows.size==1 && MeetingReminder80.countdown(c)!=null}
        ui{planner.invite("office")}
        waitFor("bound link"){planner.rows[0].getJSONObject("links").has("office") && peer.plans80.length()==1}
        snap(c,"PrivateQR")
        val scheduled=planner.rows.first()
        val at81=scheduled.getLong("at")
        val next81=scheduled.getJSONArray("dates").getLong(1)
        ui{
            val calendar=calendar81(scheduled)
            check(calendar.getLongExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,0L)==at81)
            check(calendar.getStringExtra(android.provider.CalendarContract.Events.EVENT_TIMEZONE)=="Africa/Kampala")
            check(!calendar.extras.toString().contains("du-meet://"))
            planner.route("detail")
        }
        // An isolated local calendar on this disposable emulator. No real account is used.
        val provider=c.contentResolver
        val account82="DU emulator"
        val calendars82=Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER,"true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME,account82)
            .appendQueryParameter(Calendars.ACCOUNT_TYPE,CalendarContract.ACCOUNT_TYPE_LOCAL).build()
        val cal82=requireNotNull(provider.insert(calendars82,ContentValues().apply{
            put(Calendars.ACCOUNT_NAME,account82);put(Calendars.ACCOUNT_TYPE,CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(Calendars.NAME,"Test schedule");put(Calendars.CALENDAR_DISPLAY_NAME,"DU test room")
            put(Calendars.OWNER_ACCOUNT,account82);put(Calendars.CALENDAR_TIME_ZONE,"Africa/Kampala")
            put(Calendars.CALENDAR_ACCESS_LEVEL,Calendars.CAL_ACCESS_OWNER);put(Calendars.CALENDAR_COLOR,0xff227766.toInt())
            put(Calendars.VISIBLE,1);put(Calendars.SYNC_EVENTS,1)
        }))
        val planId=scheduled.getString("id")
        action80("calendar")
        ui{planner.calendar82.link(scheduled,ContentUris.parseId(cal82))}
        waitFor("linked local calendar"){planner.calendar82.linked(planId)}
        val event82=ContentUris.withAppendedId(Events.CONTENT_URI,planner.calendar82.event(planId)!!)
        check(provider.update(event82,ContentValues().apply{put(Events.TITLE,"Site planning review")},null,null)==1)
        ui{planner.calendar82.sync()}
        waitFor("calendar title reaches server and guest"){planner.rows.first().getString("title")=="Site planning review" && peer.plans80.optJSONObject(0)?.optString("title")=="Site planning review"}
        waitFor("calendar label refreshed"){pane.findViewWithTag<android.widget.TextView>("du82_calendar_title")?.text=="Site planning review"}
        snap(c,"Calendar");action80("back")
        action80("move");snap(c,"Move")
        ui{planner.reschedule81(at81,at81+60000)}
        waitFor("one rescheduled date"){planner.rows.first().getLong("at")==at81+60000 && peer.plans80.optJSONObject(0)?.optLong("at")==at81+60000}
        fun calendarTime82()=provider.query(event82,arrayOf(Events.DTSTART),null,null,null)?.use{if(it.moveToFirst())it.getLong(0) else 0L}
        for(i in 1..70){if(calendarTime82()==at81+60000)break;Thread.sleep(120)}
        check(calendarTime82()==at81+60000){"DU date did not reach the calendar"}
        ui{planner.calendar82.unlink(planId)}
        provider.delete(ContentUris.withAppendedId(calendars82,ContentUris.parseId(cal82)),null,null)
        ui{
            check(planner.rows.first().getJSONArray("dates").getLong(1)==next81)
            check(MeetingReminder80.next(planner.rows.first(),at81+60001)==next81)
            planner.invite("studioeast")
        }
        waitFor("two invitations"){planner.rows.first().getJSONObject("links").length()==2}
        fun receipt82(remote:DuPeer77,read:Boolean){
            val row=remote.plans80.getJSONObject(0)
            remote.send(JSONObject().put("type","plan80").put("op","receipt").put("id",planId).put("invitation",row.getString("invitation")).put("read",read).toString())
        }
        waitFor("second guest agenda"){third.plans80.length()==1}
        receipt82(peer,true);receipt82(third,false)
        waitFor("delivery and read receipts"){
            val r=planner.rows.first().getJSONObject("receipts")
            r.getJSONObject("office").getLong("read")>0 && r.getJSONObject("studioeast").getLong("delivered")>0
        }
        peer.plan80("rsvp")
        waitFor("confirmed attendance"){planner.rows.first().getJSONObject("answers").optString("office")=="accepted"}
        ui{planner.route("detail")};snap(c,"Attendance")
        action80("topics")
        ui{
            planner.saveTopics82(listOf("Site handover" to 10,"Contractor updates" to 15,"Next steps" to 5).map{
                JSONObject().put("label",it.first).put("minutes",it.second)
            })
        }
        waitFor("synced agenda"){planner.rows.first().getJSONArray("topics").length()==3 && peer.plans80.getJSONObject(0).optJSONArray("topics")?.length()==3}
        snap(c,"Topics");action80("back")
        action80("personal");action80("offset60");action80("offset15")
        check(MeetingReminder80.choices(c,planId)==listOf(60,15,10))
        check(MeetingReminder80.offsets(c)==listOf(10))
        snap(c,"Personal");action80("default82");action80("back")
        ui{planner.revoke("studioeast")}
        waitFor("second invite removed"){planner.rows.first().getJSONObject("links").length()==1}
        ui{planner.revoke("office")}
        waitFor("revoke on both devices"){!planner.rows[0].getJSONObject("links").has("office") && peer.plans80.length()==0}
        ui{planner.route("agenda")}
        snap(c,"Meetings")
        action80("reminders");action80("min30");action80("min5")
        ui{
            check(MeetingReminder80.offsets(c)==listOf(30,10,5))
            val at=planner.rows[0].getLong("at")
            MeetingReminder80().onReceive(c,Intent("snooze").putExtra("at",at))
            check(c.duSharedPreferences("du.agenda80",Context.MODE_PRIVATE).getLong("pause.$at",0L)>System.currentTimeMillis())
        }
        snap(c,"Reminders");action80("back")
        action80("check")
        ui{planner.checks.toggleCamera();planner.checks.toggleMic()}
        waitFor("private preview and latency"){planner.checks.frames>=2 && planner.checks.latency>=0}
        ui{check(!group.active && peer.room==null)}
        snap(c,"Preflight")
        action80("enter")
        waitFor("group host"){group.mesh?.people?.size==1}
        ui{group.invite("office")}
        waitFor("host approval"){group.waiting.contains("office")}
        ui{check(group.mesh?.people?.size==1 && peer.room==null)}
        action79("people");snap(c,"Queue")
        action79("admit/office");action79("chat")
        waitFor("first seat"){group.mesh?.online?.contains("office")==true}
        ui{group.invite("studioeast")}
        waitFor("second approval"){group.waiting.contains("studioeast")}
        ui{group.command("admit","studioeast")}
        waitFor("three member mesh"){
            group.mesh?.online?.size==2 && peer.room?.online?.size==2 && third.room?.online?.size==2
        }
        waitFor("two remote video tracks"){
            val m=group.mesh!!;m.frames("office")>=2 && m.frames("studioeast")>=2
        }
        ui{
            group.command("co","office",true)
            pane.findViewWithTag<EditText>("du79_text").setText("Can everyone see the video?")
        }
        action79("send")
        waitFor("group delivery and promotion"){
            peer.replied && third.replied && group.mesh?.people?.get("office")?.co==true && group.messages79.size==3 && group.messages79.firstOrNull()?.status()?.contains("Delivered")==true
        }
        action79("cam")
        waitFor("camera received by both peers"){
            (peer.room?.frames("studio") ?:0)>1 && (third.room?.frames("studio") ?:0)>1
        }
        ui{
            for(tag in listOf("mic","cam","invite","share","leave","send","text","grid")){
                val v=pane.findViewWithTag<View>("du79_"+tag)
                val rect=android.graphics.Rect()
                check(v.getGlobalVisibleRect(rect) && rect.height()>=v.height-2 && rect.width()>=v.width-2){"Group action clipped "+tag}
            }
        }
        Thread.sleep(1400)
        snap(c,"Group")
        ui{group.command("moderate","office",true)}
        val roomPanel=group.stage.room82
        waitFor("moderator"){roomPanel.moderator("office") && roomPanel.duration("office")>0}
        waitFor("moderator badge refreshed"){pane.findViewWithTag<android.widget.TextView>("du82_role_office")?.text=="Moderator"}
        action79("room82");action79("timer/start")
        waitFor("running timer"){roomPanel.running}
        snap(c,"Timer")
        fun send82(p:DuPeer77,msg:JSONObject){
            p.send(msg.put("type","group79").put("id",p.room!!.id).toString())
        }
        send82(peer,JSONObject().put("op","timer").put("index",0).put("action","next"))
        waitFor("moderator advances topic"){roomPanel.index==1}
        action79("timer/pause")
        waitFor("timer paused"){!roomPanel.running}
        ui{group.command("minuteAsk","")}
        waitFor("request note consent"){roomPanel.vote.isNotBlank()}
        val consentKey=roomPanel.vote
        ui{check(!group.submit82("Not approved",consentKey))}
        send82(peer,JSONObject().put("op","minuteAllow").put("minutes",consentKey))
        waitFor("still awaiting consent"){roomPanel.agreed==2 && !roomPanel.approved}
        send82(third,JSONObject().put("op","minuteAllow").put("minutes",consentKey))
        waitFor("all agreed"){roomPanel.approved}
        snap(c,"Consent")
        ui{check(group.submit82("Confirm handover on Friday. The site team will circulate the revised programme.",consentKey))}
        waitFor("private minutes sealed"){roomPanel.vote.isBlank() && Minutes82.rows(c).size==1}
        action79("people")
        ui{group.command("mute","studioeast")}
        waitFor("moderator mute"){group.mesh?.people?.get("studioeast")?.locked==true}
        waitFor("per-peer data"){group.mesh?.quality80("office")?.contains("~")==true && group.mesh?.quality80("studioeast")?.contains("~")==true}
        snap(c,"People")
        fun raise(p:DuPeer77){
            p.send(org.json.JSONObject().put("type","group79").put("id",p.room!!.id).put("op","hand").put("on",true).toString())
        }
        ui{raise(peer)}
        waitFor("first hand"){group.mesh?.hands81==listOf("office")}
        ui{raise(third)}
        waitFor("two hands"){group.mesh?.hands81==listOf("office","studioeast")}
        action79("first/studioeast")
        waitFor("host order"){group.mesh?.hands81==listOf("studioeast","office")}
        snap(c,"Hands")
        action79("grant/studioeast")
        waitFor("host turn without unmuting"){group.mesh?.turn81=="studioeast" && group.mesh?.people?.get("studioeast")?.mic==false}
        snap(c,"Speaker")
        action79("done/studioeast");action79("lower/office")
        waitFor("queue cleared"){group.mesh?.turn81=="" && group.mesh?.hands81?.isEmpty()==true}
        ui{group.command("lock","",true)}
        waitFor("meeting lock"){group.locked80}
        snap(c,"Locked")
        action79("chat")
        action79("tile_office")
        snap(c,"Focus")
        ui{
            val guard=LinkGuard81()
            repeat(5){check(!guard.sample(.7,0.0,800000.0))}
            check(!guard.sample(.1,.01,850000.0))
            repeat(6){if(guard.sample(.1,.15,800000.0))group.mesh!!.deteriorated81()}
        }
        waitFor("audio fallback"){group.mesh?.voice81==true && group.mesh?.online?.size==2 && group.mesh?.people?.get("studio")?.cam==false}
        snap(c,"Audio")
        action79("cam")
        waitFor("manual video recovery"){group.mesh?.voice81==false && group.mesh?.people?.get("studio")?.cam==false}
        ui{check(group.messages79.size==3);group.mesh!!.deteriorated81()}
        waitFor("second fallback"){group.mesh?.voice81==true}
        ui{
            val guard=Recovery82()
            repeat(16){if(guard.next(true))group.mesh!!.recovered82()}
        }
        waitFor("automatic recovery without camera restart"){group.mesh?.voice81==false && group.mesh?.people?.get("studio")?.cam==false}
        snap(c,"Restored")
        ui{group.command("remove","studioeast")}
        waitFor("member removal"){group.mesh?.people?.size==2 && third.room==null}
        ui{group.leave(true)}
        waitFor("end for everyone"){!group.active && peer.room==null}
        ui{
            val report=Reports81.rows(c).first()
            check(report.getLong("bytes")>0 && report.getLong("elapsed")>0 && report.getInt("pauses")>=1)
            check(!report.toString().contains("office"))
            planner.open()
        }
        action80("reports");snap(c,"Report")
        val reports=Reports81.rows(c)
        check(reports.first().optInt("restores")>=2)
        File(c.filesDir,"Meeting82.pdf").outputStream().use{MeetingExport82.pdf(reports,it)}
        File(c.filesDir,"Meeting82.xlsx").outputStream().use{MeetingExport82.workbook(reports,it)}
        check(File(c.filesDir,"Meeting82.pdf").length()>500)
        java.util.zip.ZipFile(File(c.filesDir,"Meeting82.xlsx")).use{check(it.getEntry("xl/worksheets/sheet1.xml")!=null)}
        action80("back");action80("minutes");snap(c,"Minutes");ui{planner.close()}
        peer.plan80("save")
        waitFor("second host schedule"){peer.plans80.length()==1}
        peer.plan80("issue")
        waitFor("second host invitation"){planner.rows.size==2 && peer.plans80.getJSONObject(0).getJSONObject("links").has("studio")}
        peer.plan80("enter")
        waitFor("guest host active"){peer.room!=null}
        val privateLink=peer.plans80.getJSONObject(0).getJSONObject("links").getString("studio")
        ui{planner.open(privateLink)}
        waitFor("private meeting"){pane.findViewWithTag<View>("du80_enter")==null && pane.findViewWithTag<View>("du80_check")!=null && pane.findViewWithTag<View>("du80_new")==null}
        waitFor("open receipt reaches host"){(peer.plans80.getJSONObject(0).optJSONObject("receipts")?.optJSONObject("studio")?.optLong("read") ?:0L)>0}
        action80("tentative")
        waitFor("tentative"){peer.plans80.getJSONObject(0).optJSONObject("answers")?.optString("studio")=="tentative"}
        action80("declined")
        waitFor("declined"){peer.plans80.getJSONObject(0).optJSONObject("answers")?.optString("studio")=="declined"}
        action80("accepted")
        waitFor("accepted"){peer.plans80.getJSONObject(0).optJSONObject("answers")?.optString("studio")=="accepted"}
        snap(c,"RSVP")
        action80("check");action80("enter")
        waitFor("guest waiting"){pane.findViewWithTag<android.widget.TextView>("du80_back")?.text=="Leave"}
        ui{check(!group.active && peer.room?.people?.size==1);planner.checks.toggleCamera()}
        waitFor("guest private preview"){planner.checks.video.drawable!=null}
        snap(c,"Waiting")
        peer.plan80("revoke")
        waitFor("entry withdrawn"){planner.rows.size==1 && !group.requesting80()}
        ui{planner.close()}
        tap("checks");snap(c,"Checks")
        tap("connect")
        ui{c.forgetServer()}
    }finally{ui{c.finish();peer.release();third.release()}}
    println("DU Phone 82 · scheduled host and guest, link revocation, waiting room, participant data, meeting lock, three accounts and video mesh, pinned TLS, saved key, DU ID, WebRTC text delivery and duplicate suppression · wide="+wide)
}
