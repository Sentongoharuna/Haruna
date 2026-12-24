package com.sentongoharuna.pulse

import android.app.*
import kotlinx.coroutines.*
import android.content.*
import android.graphics.*
import android.net.*
import android.os.*
import android.view.*
import android.widget.*
import android.text.*
import android.speech.tts.TextToSpeech

/** Stroke art scaled from a 104 by 92 grid. No bitmaps, network or permission prompts. */
internal class GuideArt87(c:Context,private val kind:String="coach"):View(c){
    var active89:()->Boolean={false}
    private val animate89=kind=="coach"&&Island89.motion(c)
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=2.4f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
    override fun onDraw(g:Canvas){
        g.save()
        val u=minOf(width/104f,height/92f)
        g.translate((width-u*104)/2,(height-u*92)/2);g.scale(u,u)
        fun pen(col:Int,fill:Boolean=false):Paint{p.color=col;p.style=if(fill)Paint.Style.FILL else Paint.Style.STROKE;return p}
        fun line(x:Int,y:Int,a:Int,b:Int,col:Int=mint76){g.drawLine(x.toFloat(),y.toFloat(),a.toFloat(),b.toFloat(),pen(col))}
        fun dot(x:Int,y:Int,r:Int,col:Int){g.drawCircle(x.toFloat(),y.toFloat(),r.toFloat(),pen(col,true))}
        fun box(x:Int,y:Int,r:Int,b:Int,n:Int,col:Int){
            val f=RectF(x.toFloat(),y.toFloat(),r.toFloat(),b.toFloat())
            g.drawRoundRect(f,n.toFloat(),n.toFloat(),pen(0xff102637.toInt(),true))
            g.drawRoundRect(f,n.toFloat(),n.toFloat(),pen(col))
        }
        g.drawCircle(50f,46f,39f,pen(0xff214257.toInt()))
        g.drawCircle(50f,46f,30f,pen(0xff214257.toInt()))
        when(kind){
            "calendar"->{
                box(13,21,82,75,9,sky76);line(14,36,81,36,sky76)
                for(x in listOf(29,65))line(x,13,x,28,ice76)
                for(i in 0..5)dot(26+i%3*14,48+i/3*13,3,mint76)
                dot(74,63,19,night76);g.drawCircle(74f,63f,17f,pen(mint76));line(74,52,74,63);line(74,63,82,68)
            }
            "people"->{
                for(x in listOf(26,72,49)){
                    val y=if(x==49)30 else 37
                    dot(x,y,11,night76);g.drawCircle(x.toFloat(),y.toFloat(),10f,pen(if(x==49)ice76 else sky76))
                    box(x-15,y+14,x+15,y+35,10,if(x==49)mint76 else sky76)
                }
                line(42,54,48,59);line(48,59,56,49)
            }
            "lens"->{
                box(9,23,93,75,12,sky76)
                box(20,15,38,23,3,mint76)
                for((r,c) in listOf(22f to ice76,16f to sky76,9f to mint76))
                    g.drawCircle(51f,49f,r,pen(c))
                dot(46,44,3,ice76);dot(82,34,3,mint76)
            }
            "lock"->{
                g.drawArc(RectF(31f,10f,71f,59f),180f,180f,false,pen(sky76))
                box(20,34,82,78,10,mint76)
                dot(51,51,6,ice76);line(51,51,51,64,ice76)
            }
            "fold"->{
                box(10,13,47,78,7,sky76);box(52,13,89,78,7,mint76)
                for(x in listOf(16,58)){line(x,28,x+19,28,ice76);line(x,36,x+12,36,sky76)}
                line(25,56,74,56);line(66,48,74,56);line(66,64,74,56)
            }
            "log","calls"->{
                box(14,13,64,80,9,sky76)
                for(y in listOf(28,44,60)){dot(25,y,3,mint76);line(34,y,53,y,ice76)}
                dot(70,58,22,night76);g.drawCircle(70f,58f,21f,pen(mint76));line(70,47,70,58);line(70,58,81,64)
            }
            "files"->{
                box(13,24,77,73,8,sky76);box(28,10,76,65,7,ice76)
                line(37,23,64,23,sky76);line(37,33,57,33,sky76)
                box(15,42,87,79,8,mint76);line(51,48,51,70);line(42,61,51,70);line(60,61,51,70)
            }
            "network"->{
                line(17,64,51,20,sky76);line(51,20,86,64,sky76);line(17,64,86,64)
                for((x,y) in listOf(17 to 64,51 to 20,86 to 64)){
                    dot(x,y,11,night76);g.drawCircle(x.toFloat(),y.toFloat(),10f,pen(sky76));dot(x,y,4,mint76)
                }
                line(40,43,48,50);line(48,50,62,35)
            }
            else->{
                line(47,24,47,10,sky76);dot(47,8,4,mint76)
                box(20,22,77,69,17,ice76)
                box(26,30,71,56,12,sky76)
                val ms=SystemClock.uptimeMillis()
                val active=active89()
                val up=if(animate89)(3*kotlin.math.sin(ms/265.0)).toInt()else 0
                for(x in listOf(39,58))if(animate89&&ms%4200<175)line(x-3,42,x+3,42)else line(x,if(active)36 else 39,x,45)
                if(animate89&&isShown)postInvalidateDelayed(if(active)70L else 140L)
                if(active)for(j in 0..3){val h=4+(4*kotlin.math.sin(ms/115.0+j)).toInt();line(90+j*3,54-h,90+j*3,54+h)}
                line(70,80,84,73+up,sky76);line(84,73+up,88,65+up,sky76);dot(88,65+up,3,mint76)
                box(11,37,19,53,4,mint76);box(78,37,86,53,4,mint76)
                g.drawArc(RectF(39f,52f,58f,62f),25f,130f,false,pen(mint76))
                line(30,82,37,74,sky76);line(37,74,61,74,sky76);line(61,74,69,82,sky76)
                dot(81,19,14,mint76);p.textSize=20f;p.typeface=Typeface.DEFAULT_BOLD;g.drawText("?",75f,26f,pen(night76,true))
            }
        }
        g.restore()
    }
}
internal fun Activity.help87(screen:String)=btn76("?"){CoachPanel95.open(this,window.decorView as android.widget.FrameLayout,0)}.apply{
    tag="help87";textSize=21f;contentDescription="Live Coach for "+screen
    background=shape76(0,line76,24);setTextColor(ice76);pad76(0)
    setOnLongClickListener{Coach87.open(this@help87,screen,true);true}
    if(this@help87 is Chat86Activity || this@help87 is IslandLanCallActivity)
        Beacon95.wire(this@help87,this@help87.window.decorView as android.widget.FrameLayout,this,false)
}
internal object Coach87{
    var current=java.lang.ref.WeakReference<Dialog>(null)
        private set
    private class Topic(val name:String,val match:String,val steps:List<String>)
    private fun topic(name:String,match:String,vararg steps:String)=Topic(name,match,steps.toList())
    private val topics=listOf(
        topic("Steady the camera","camera main shoot focus blur blurry exposure brightness record mode sharp autofocus","Use AF on your subject. Check the focus indicator before starting a take.","Set exposure in the manual controls if the brightness keeps changing. Check bright areas in Monitor.","Record a short sample. In Review, enlarge the eyes or lettering and listen to the sound."),
        topic("Set up the viewfinder","home style layout controls buttons left right","Open Workflow and choose Home. Select Main, Live, TikTok, Status or Interview.","Open Style. Set your preferred hand and control size. Use Reset to undo local changes.","Open the Fold and repeat for its wider layout."),
        topic("Prepare a shot","prepare lighting portraits plans dark settings","Choose Prepare and open the checklist. Check the lens and available storage.","Open Clarity recipes. Try Paper & plans for documents or Low light portraits for faces.","Enable the suggested corrections in Shoot. Compare with a short natural take."),
        topic("Direct the crew","direct broadcast live audio volume mic","Open Direct and check Monitor. Confirm the microphone and the camera in use.","Check levels with a short spoken phrase. Reduce input if it clips.","Use Messages to coordinate between takes without competing for the camera."),
        topic("Check a take","review gallery compare playback","Open Review and select your last take.","Check edges and facial detail at full size. Listen for missing audio.","Keep the clean original until you have checked your export."),
        topic("Send an original","deliver original share pdf document","Finish the take and open Gallery. Choose the original or a reviewed export.","Choose Share, then DU Messages. Check the recipient and any location information.","Confirm Send original. Check the Transfer centre for progress."),
        topic("Make an internet call","calls du phone voice dial number video","Open DU calls on each phone. Confirm both have different DU numbers.","Enter the other number and choose DU Voice or DU Video. No invitation is needed.","If audio stops, check Mute and the output route. Tap the call status to inspect the route."),
        topic("Fix a quiet phone","ring ringing incoming locked lockscreen alerts notifications missing offline doze quiet silent background hear suspended sleeping","On the receiving phone open DU calls and select Enable alerts. Allow notifications.","Open Notifications and check the sound for Incoming DU calls. Confirm the listener is running.","Lock the phone and call from a second number. Record whether you heard it in Connection lab."),
        topic("Move between networks","wifi data internet switch switching disconnect disconnected reconnect route relay network networks mobile cellular drops dropped handover","Allow mobile data. In DU calls open Checks and select Mobile data and enable Auto retry.","Call a second phone. Change one connection and watch the reconnect timer.","Check speech both ways and send a line of live text. Review the final call route in DU log."),
        topic("Pin your favourites","tools widget widgets shortcuts favourites favorites favourite resize","Save a DU contact. Open Phone tools and select Widget favourites.","Choose contacts you want to reach quickly. The widget can hide their names.","Add DU Phone to Home. Long press and resize for a compact row or the full keypad and favourites."),
        topic("Check missed calls","log missed duration export history csv","Open DU log. Search by DU number or name and choose Missed.","Tap a group to see each time, duration and available usage. Mark reviewed calls as seen.","Choose Export and a private folder. Your file contains the filtered entries and DU numbers."),
        topic("Verify a chat","thread chat connect keys devices private messages verify compare verified fingerprint fingerprints security encryption","In a direct chat open Compare keys on both phones. Scan the other phone’s QR, then check every device with the person.","Approve only recognised fingerprints. A changed identity needs another check.","Long press a message and select Delivery to see who has opened the conversation."),
        topic("Manage a transfer","media file files transfer transfers upload download large slow pause paused cancel resume progress send attachment attachments","In a conversation press + and choose an original file up to 256 MiB.","Open Transfer centre. Pause a transfer at the next part or resume from the last confirmed part.","Check the recipient has the file before removing local copies. Cloud content expires after 30 days."),
        topic("Keep a Fold session","fold unfold panels documents keyboard","In an active DU call choose Files. Unfold to see the wider panel.","Close the keyboard to give the video space. Fold to return to the compact call.","Reopen to return to the same panel. In saved chat the draft and cursor stay in place."),
        topic("Move your account","move migration migrate backup archive restore recovery import","Save your DU number and recovery key privately. If you have Camera 86, only the number can move. Keep 86 installed for its saved records.","On Camera 87 or 88, open Phone tools and select Move account. Save an encrypted archive and store its key separately. Save original files too.","Restore your DU number first. This signs out the old installation. Open the archive, check the totals and choose Merge. Compare device keys again."),
        topic("Link a calendar","calendar conflict unlink sync synchronise",
            "Open one date in Manage or Details. Tap Calendar, Link calendar and choose a writable calendar.",
            "As host, move the event in Android Calendar. Return to DU and check the new start time. Sync now refreshes both views.",
            "If both versions changed, compare them. Use DU version replaces the calendar time and title. Unlink keeps them separate."),
        topic("Recover meeting notices","offline notices recover invitation cancellation reschedule",
            "Reconnect to the same DU account. If you rely on the receiver, confirm its notification is present.",
            "Open Meetings and check the latest date, agenda and cancellation status. Later notices replace older ones.",
            "Reconnect within 30 days. If the meeting is missing, ask the host to confirm your DU number."),
        topic("Track invitations","invite receipts delivered read rsvp guests",
            "In Manage choose Invite by DU handle. Give the invitation link or QR only to the intended guest.",
            "Delivered means the invitation reached Camera. Read means its details opened while the phone was unlocked.",
            "Look at Attendance separately. Check Accepted, Tentative or Declined for the correct date."),
        topic("Personal reminders","reminders snooze mute meeting alerts",
            "Open Reminders and turn alerts on. You can select several times for each meeting.",
            "Under My alerts choose Add minutes. Enter 1 to 720. The override covers every date in this schedule.",
            "Mute silences only this schedule. Use defaults removes the override."),
        topic("Appoint a moderator","moderator appoint revoke admission speaking queue",
            "As host, open People and tap a participant. Select Appoint moderator and check their badge.",
            "Moderators can admit guests, mute ordinary guests, organise raised hands and time topics.",
            "Choose Remove moderator to end those permissions. A speaking turn never turns a microphone on."),
        topic("Read attendance clocks","attendance clocks duration connected presence",
            "Open People in a live meeting. Check the participant and the time beside their name.",
            "The clock measures connection time. It pauses during a detected disconnection and resumes on reconnect.",
            "Use the invitation dashboard for replies. A connected clock cannot show whether someone is paying attention."),
        topic("Time the agenda","agenda topic timer overtime discussion",
            "Open Manage and choose Agenda. Add up to 24 topics with 1 to 180 minutes for each.",
            "Edit the order and check the time strip. In Room start or pause the shared timer.",
            "Use Previous or Next to move between topics. Overtime keeps counting until you advance. Reset restarts the current clock."),
        topic("Recover meeting video","recover restore fallback connection audio picture",
            "In More enable Auto audio fallback. Six poor readings pause video. Voice and live text can continue while connected.",
            "Enable Recover incoming video and keep the room visible for 16 stable checks across all links.",
            "Tap Video for manual recovery. Your own camera stays off and screen sharing needs fresh permission."),
        topic("Take private minutes","consent minutes withdraw notes confidential",
            "In Room choose Request consent. Everyone has one minute to agree. A refusal, withdrawal or roster change stops the request.",
            "Only the host can type and save up to 4,000 characters. Ask again for another entry.",
            "Open Private minutes for the latest 12 encrypted entries. Delete all minutes clears this phone’s copy."),
        topic("Export a meeting report","reports excel xlsx data pdf statistics",
            "After leaving, open Meetings and choose Reports. Check elapsed time and connection breaks.",
            "Review the number of fallbacks and recoveries. Data sent and received are estimates.",
            "Choose PDF for printing or Excel to filter figures. Save to a private folder."),
        topic("Plan a meeting","meetings schedule agenda invite","Open Meetings, choose Schedule and set the time zone and duration.","Add DU participants and check availability. Confirm the agenda and reminders.","Open the meeting at the appointed time and use Check & join.")
    )+(Lessons89.rows+Lessons95.rows+Teaching951.rows).map{topic(it[0],it[1],it[2],it[3],it[4])}
    private val model95 by lazy{Search95(topics.map{it.name+" "+it.match+" "+it.steps.joinToString(" ")})}
    fun saved951(a:Activity)=topics.filter{a.duSharedPreferences("coach87",0).getBoolean("saved95/"+it.name,false)}.map{it.name}
    fun forget951(a:Activity){
        Conversation953.clear();Progress953.clear()
        val p=a.duSharedPreferences("coach87",0)
        val e=p.edit().remove("last88")
        topics.forEach{e.remove(it.name).remove("use89."+it.name)}
        e.apply()
    }
    fun count89()=topics.size
    private fun Topic.lang89()=when(match.substringBefore(" ")){"lg"->"lg-UG";"sw"->"sw-KE";else->"en-US"}
    private fun Topic.art()=when(name){
        "Link a calendar","Personal reminders","Time the agenda","Recover meeting notices"->"calendar"
        "Track invitations","Appoint a moderator","Read attendance clocks"->"people"
        "Take private minutes"->"lock"
        "Recover meeting video"->"network"
        "Export a meeting report"->"log"
        "Move your account","Verify a chat"->"lock"
        "Manage a transfer","Send an original"->"files"
        "Move between networks","Fix a quiet phone"->"network"
        "Make an internet call","Check missed calls","Plan a meeting"->"log"
        "Set up the viewfinder","Keep a Fold session","Pin your favourites"->"fold"
        else->when{
            match.contains("device")||match.contains("archive")->"lock"
            match.contains("network")||match.contains("latency")||match.contains("packets")->"network"
            match.contains("queue")||match.contains("attachment")->"files"
            match.contains("cover")||match.contains("handedness")->"fold"
            else->"lens"
        }
    }
    private fun Topic.destination():Pair<String,String>?=when(name){
        "Move your account"->"Move account" to "move"
        "Check missed calls"->"DU log" to "log"
        "Move between networks","Fix a quiet phone"->"Connection lab" to "network"
        "Manage a transfer","Send an original"->"Transfer centre" to "files"
        "Make an internet call"->"DU calls" to "calls"
        "Pin your favourites","Verify a chat"->"Phone tools" to "tools"
        "Link a calendar","Recover meeting notices","Track invitations","Personal reminders","Appoint a moderator","Read attendance clocks","Time the agenda","Recover meeting video","Take private minutes","Export a meeting report","Plan a meeting"->"Meetings" to "meetings"
        else->null
    }
    private fun words(s:String)=s.lowercase().replace("wi-fi","wifi").replace("wi fi","wifi")
        .replace("back up","backup").replace("won’t","").replace("can't","")
        .split(Regex("[^a-z0-9]+")).filter{it.length>=3&&it !in setOf("how","can","the","use","from","with","have","does","and","why","when","for","are","not","what","this","help","you","that","get","will","want","please","make","into","keep","show","your","about","phone","more","need","open")}.distinct()
    private fun rank(query:String,screen:String):List<Topic>{
        val input=if(query.isBlank())when(screen.lowercase()){
            "network"->"network wifi"
            "move"->"archive"
            "home"->"layout"
            "calls"->"voice dial"
            "incoming alerts"->"ringing"
            "tools"->"widget"
            "log"->"missed"
            "chat","thread","connect"->"chat keys"
            "files"->"transfer"
            "shoot"->"focus"
            "deliver"->"deliver original"
            else->if(screen.startsWith("Camera"))"focus" else screen
        }else query
        val keys=words(input)
        return topics.map{t->
            val terms=words(t.name+" "+t.match)
            val score=keys.map{key->
                val weight=if(key in setOf("call","calls","video","camera","screen","send","check"))1 else 5
                when{
                    key in terms->weight*3
                    key.length>=4&&terms.any{it.startsWith(key)||key.startsWith(it)&&it.length>=4}->weight
                    else->0
                }
            }.sum()
            t to score
        }.sortedByDescending{it.second}.filter{it.second>0}.map{it.first}
    }
    internal fun suggestion(query:String,screen:String="Camera")=rank(query,screen).firstOrNull()?.name
    fun open(a:Activity,screen:String,voice:Boolean=false,query:String=""){
        if(Beacon95.blocked(a))return
        Cloud84.init(a)
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val content=a.row76(true).apply{tag="guide87";background=a.shape76(night76,line76,24);pad76(16,14)}
        val head=a.row76()
        val bot=GuideArt87(a)
        head.background=Island89.header(a)
        head.add76(bot,67,70)
        val title=a.row76(true)
        title.add76(a.type76("LIVE COACH    /    "+screen.uppercase(),11,mint76,true),h=23)
        title.add76(a.type76("How can I help?",20,ice76,true).apply{maxLines=2},h=-2)
        head.add76(title,0,-2,1f,6)
        head.add76(a.btn76("×"){dialog.dismiss()}.apply{contentDescription="Close Live Coach";textSize=22f},40,42)
        content.add76(head)
        val status=a.type76("",13,hint76).apply{maxLines=4;pad76(4,6)}
        content.add76(status)
        val prefs=a.duSharedPreferences("coach87",0)
        var language=prefs.getString("lang89","en-US")?:"en-US"
        val resume=topics.find{it.name==prefs.getString("last88","")}
        val search=EditText(a).apply{tag="ask87";hint="Ask about focus, ringing, files…";setTextColor(ice76);setHintTextColor(hint76);textSize=15f;isSingleLine=true;pad76(12,9);background=a.shape76(slate76,line76,14)}
        content.add76(search,h=49,m=2)
        val voiceRow=a.row76()
        val heard=a.type76("",12,sky76).apply{visibility=View.GONE;maxLines=3;pad76(4,4)}
        // Keep speech, its feedback and call checks directly below the question on both layouts.
        content.add76(voiceRow);content.add76(heard)
        val conversation=Conversation953.scope(a)
        val tasks953=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
        var ask953:Job?=null
        val response=a.type76("",15,mint76).apply{tag="reply953";visibility=View.GONE;maxLines=20;pad76(6,6)}
        content.add76(response)
        val languages=a.row76()
        content.add76(languages)
        val panel=a.row76(true)
        val scroll=ScrollView(a).apply{addView(content);isVerticalScrollBarEnabled=false}
        val hint=a.type76("",13,warm76).apply{maxLines=4;pad76(4,6)}
        var lesson=""
        fun diagnose(){
            val ready=Pulse87.readiness(a)
            val route=Pulse87.route(a)
            val message=when{
                lesson !in listOf("Fix a quiet phone","Move between networks","Make an internet call")->""
                route=="Offline"->"You’re offline. Connect to Wi-Fi or mobile data before trying a call."
                ready=="Private host"->"Private host is selected. Open DU calls to return to DU Cloud."
                ready=="Alerts off"->"Incoming alerts are off. Tap Enable alerts in DU calls."
                ready=="Notifications blocked"->"Android is blocking notifications. Open Connection lab and choose Notifications."
                ready=="Ring channel muted"||ready=="Check ring sound"->"Check the sound and importance of Incoming DU calls in Android settings."
                ready=="Check listener"->"No active listener or registered push signal. Recheck incoming alerts in DU calls."
                else->""
            }
            hint.visibility=if(message.isEmpty())View.GONE else View.VISIBLE
            if(hint.text.toString()!=message)hint.text=message
        }
        val rails=a.row76(true)
        content.add76(hint);content.add76(panel,m=2)
        val guide=a.btn76("Explain any button   ·   Tap a control"){dialog.dismiss();LiveCoach.open(a,a.window.decorView as ViewGroup)}
        guide.tag="tour87"
        content.add76(guide,h=46,m=2)
        content.add76(a.btn76("Compare light, focus and colour"){Lab89.open(a)}.apply{tag="lab89"},h=46,m=2)
        content.add76(rails,m=2)
        var speaker:TextToSpeech?=null
        var speech=""
        val speed=listOf(.8f,1f,1.2f)
        var rate=prefs.getInt("rate88",1).coerceIn(-1,2)
        var listening=false
        var reading="en-US"
        var engineLang=""
        bot.active89={listening||speaker?.isSpeaking==true}
        val mic=Ask88(a,search,{listening=it.startsWith("Listening");heard.visibility=View.VISIBLE;heard.text=it},{scroll.smoothScrollTo(0,0)})
        fun start(){if(Guidance95.busy(a))return a.notice20("Type a question during a recording or call")
            speaker?.stop();mic.begin()}
        fun name()=if(rate<0)"Silent" else speed[rate].toString()+"×"
        val pace=a.btn76(name()){ }.apply{tag="speed88";contentDescription="Read aloud speed or silent"}
        pace.setOnClickListener{
            rate=if(rate==2)-1 else rate+1
            speaker?.stop();prefs.edit().putInt("rate88",rate).apply();pace.text=name()
        }
        voiceRow.add76(a.btn76("Speak"){start()}.apply{tag="speak88";mark82("test",mint76,15);contentDescription="Speak a question on this phone"},0,46,1.1f,2)
        voiceRow.add76(pace,0,46,.79f,2)
        voiceRow.add76(a.btn76("Call check"){Check88.open(a)}.apply{tag="check88"},0,46,1.18f,2)

        fun say(){
            if(Guidance95.busy(a))return a.notice20("Read along during a recording or call")
            if(rate<0){heard.visibility=View.VISIBLE;heard.text="Silent mode  ·  Tap Silent to enable speech";return}
            if(engineLang!=reading){speaker?.shutdown();speaker=null;engineLang=reading}
            val engine=speaker
            if(engine!=null){engine.setSpeechRate(speed[rate]);engine.speak(speech,TextToSpeech.QUEUE_FLUSH,null,"du87");return}
            speaker=TextToSpeech(a.applicationContext){code->a.runOnUiThread{
                if(!dialog.isShowing)return@runOnUiThread
                val lang=reading.substringBefore("-")
                val choices=speaker?.voices.orEmpty().filter{it.locale.language==lang&&!it.isNetworkConnectionRequired}
                val voice=choices.find{it.name==Guidance95.prefs(a).getString("voice/$lang","")}?:choices.firstOrNull()
                if(code==TextToSpeech.SUCCESS&&voice!=null){
                    if(rate<0){speaker?.shutdown();speaker=null;return@runOnUiThread};speaker?.voice=voice;speaker?.setSpeechRate(speed[rate]);speaker?.speak(speech,TextToSpeech.QUEUE_FLUSH,null,"du87")
                }else{speaker?.shutdown();speaker=null;Toast.makeText(a,"Install an offline voice for this lesson to listen",Toast.LENGTH_LONG).show()}
            }}
        }
        var currentStep951=0
        var detail951:Int?=null
        fun show(t:Topic,n:Int){
            speaker?.stop();lesson=t.name;reading=t.lang89();diagnose()
            val i=n.coerceIn(t.steps.indices)
            currentStep951=i
            val save=prefs.edit().putInt(t.name,i)
            if(search.text.isNotEmpty()||n!=0||resume==null)save.putString("last88",t.name)
            if(Guidance95.prefs(a).getBoolean("remember",true)){
                save.apply()
                if(search.text.isNotBlank()||n>0||resume==null)Assist951.history(a,t.name,i)
            }
            speech=t.name+". "+t.steps[i]
            panel.removeAllViews()
            val card=a.row76(true).apply{background=a.shape76(0xff0e2635.toInt(),0xff265162.toInt(),18);pad76(13,10)}
            val section=a.row76()
            section.add76(GuideArt87(a,t.art()),52,54)
            val label=a.row76(true)
            label.add76(a.type76("STEP  "+(i+1)+"  /  "+t.steps.size,11,mint76,true),h=21)
            label.add76(a.type76(t.name,18,ice76,true).apply{tag="topic87";maxLines=3},h=-2)
            section.add76(label,0,-2,1f,5)
            card.add76(section)
            val star="saved95/"+t.name
            fun caption()=if(prefs.getBoolean(star,false))"★   Saved" else "☆   Save lesson"
            val saveLesson=a.btn76(caption()){ }
            saveLesson.setOnClickListener{
                prefs.edit().putBoolean(star,!prefs.getBoolean(star,false)).apply()
                saveLesson.text=caption()
            }
            card.add76(saveLesson,h=48,m=2)
            val progress=a.row76()
            for(j in t.steps.indices)progress.add76(View(a).apply{background=a.shape76(if(j<=i)mint76 else line76,0,3)},0,3,1f,2)
            card.add76(progress)
            val level=detail951?:Guidance95.prefs(a).getInt("depth",1).coerceIn(0,2)
            val guidance=if(reading=="en-US")Rules951.explain(t.steps[i],level,t.name) else t.steps[i]
            speech=t.name+". "+guidance
            card.add76(a.type76(guidance,if(level==0)17 else 15,ice76).apply{maxLines=10;pad76(0,9);setLineSpacing(0f,1.13f)})
            val r=a.row76()
            r.add76(a.btn76("Back"){show(t,i-1)}.apply{isEnabled=i>0;alpha=if(i>0)1f else .45f},0,44,1f,2)
            r.add76(a.btn76("Listen"){say()},0,44,1f,2)
            r.add76(a.btn76(if(i==t.steps.lastIndex)"Finish" else "Next"){
                if(i==t.steps.lastIndex){
                    if(Guidance95.prefs(a).getBoolean("remember",true))Guidance95.prefs(a).edit().putBoolean("finished/"+t.name,true).apply()
                    a.notice20("Lesson complete • "+t.name)
                }
                show(t,(i+1)%t.steps.size)
            }.apply{tag="next87";background=a.shape76(mint76,0,14);setTextColor(night76)},0,44,1f,2)
            card.add76(r)
            if(t.name=="Steady the camera"&&screen.startsWith("Camera")){
                val target=a.window.decorView.findViewWithTag<View>(if(i==0)"cam62_AF" else "cam62_Monitor")
                if(i<2&&target!=null&&target.isShown){
                    card.add76(a.btn76(if(i==0)"Show focus control" else "Show Monitor"){
                        dialog.dismiss();target.post{Walk88.point(target,t.name,i+1)}
                    }.apply{tag="point88";mark82("inspect62",mint76)},h=48,m=2)
                }
                if(IslandAppCallState.stage!=IslandAppCallState.Stage.ACTIVE)
                    card.add76(a.btn76("Preview lighter or darker"){dialog.dismiss();Walk88.example(a)},h=46,m=2)
            }
            val camera=a.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
            if(camera!=null&&Island89.prefs(a).getBoolean("advice89",true)){
                card.add76(a.type76(camera.hints89,13,sky76).apply{tag="read89";maxLines=6;pad76(0,6)})
                card.add76(a.btn76("Check framing   ·   Compare changes"){Lab89.open(a)},h=47,m=2)
                val key=Lessons89.targets[t.name]
                val target=if(key!=null)a.window.decorView.findViewWithTag<View>("cam62_"+key)else null
                if(i==0&&target!=null&&target.isShown&&target.isEnabled)
                    card.add76(a.btn76("Show "+key){dialog.dismiss();target.post{Walk88.point(target,t.name,1)}},h=46,m=2)
            }
            val dest=t.destination()
            if(dest!=null&&!(a is IslandLanCallActivity&&dest.second in setOf("calls","meetings"))){
                card.add76(a.btn76("Open "+dest.first+"   ›"){
                    val target=if(dest.second in setOf("calls","meetings"))DeskWidget86.launch(a,dest.second)else Chat86Activity.open(a,dest.second)
                    dialog.dismiss()
                    a.startActivity(target)
                }.apply{tag="go87";setTextColor(sky76);background=a.shape76(0,line76,14)},h=48,m=2)
            }
            panel.add76(card,m=2)
        }
        val followUps=setOf("and then","what should i do next","what do i do next","say it again","repeat that","go on","next","what next","what now","go back","previous","repeat","continue","again")
        val follow951=followUps+listOf("why","why is that","how come","simpler","what does that mean","explain that","more detail","previous step","next step","how do i fix it")
        fun filter(s:String){
            val q=s.lowercase().trim().trimEnd('?','.')
            ask953?.cancel()
            val answer=conversation.reply(q,language,SystemClock.elapsedRealtime(),Conversation953.rate(a))
            response.text=answer.orEmpty()
            response.visibility=if(answer==null)View.GONE else View.VISIBLE
            val last=topics.firstOrNull{it.name==lesson}?:topics.firstOrNull{it.name==prefs.getString("last88","")}
            if(last!=null&&Teaching951.follow(q)!=null){
                val delta=Teaching951.follow(q)?:0
                detail951=when(q){"why","why is that","more detail","how come"->2;"simpler","explain","explain that","what does that mean"->0;else->null}
                show(last,currentStep951+delta);return
            }
            // Clearing a question or typing the first words of a follow-up must retain its subject.
            if(lesson.isNotBlank() && (q.isEmpty() || follow951.any{it.startsWith(q)}))return
            val sorted=topics.sortedByDescending{prefs.getInt("use89."+it.name,0)}.sortedByDescending{prefs.getBoolean("saved95/"+it.name,false)}
            detail951=null
            val expanded=Teaching951.expand(q,last?.name?:screen)
            val smart=if(q.isNotBlank() && Guidance95.prefs(a).getBoolean("model",false))model95.suggest(expanded,Session951.intent(a,screen),saved951(a).toSet())?.let{topics[it]} else null
            val matches=if(s.isBlank()&&language!="en-US")sorted.filter{it.lang89()==language}
                else rank(expanded,screen).sortedByDescending{if(it.lang89()==language&&language!="en-US")1 else 0}
            val exact=topics.find{it.name.equals(q,true)}
            val results=(listOfNotNull(exact,smart)+matches+sorted).distinct()
            val best=if(s.isBlank()&&language=="en-US")matches.firstOrNull()?:results.first() else results.first()
            rails.removeAllViews()
            if(s.isBlank()||matches.isNotEmpty()||smart!=null||exact!=null)show(best,prefs.getInt(best.name,0))else{
                speaker?.stop();lesson="";diagnose();heard.visibility=View.GONE
                panel.removeAllViews();panel.add76(a.type76("Choose a lesson below, or try “ringing”, “move account” or “focus”.",14,warm76).apply{maxLines=4;pad76(4,8)})
            }
            rails.add76(a.type76("OFFLINE LESSONS    /    "+topics.size,11,sky76,true),h=34)
            if(resume!=null){
                rails.add76(a.btn76("Resume   /   "+resume.name){show(resume,prefs.getInt(resume.name,0));scroll.smoothScrollTo(0,0)},h=48,m=2)
            }
            fun more89(first:Int){
            results.drop(first).take(12).forEach{t->
                rails.add76(a.btn76(t.name+"    ›"){if(Guidance95.prefs(a).getBoolean("remember",true))prefs.edit().putInt("use89."+t.name,prefs.getInt("use89."+t.name,0)+1).putString("last88",t.name).apply();search.clearFocus();show(t,prefs.getInt(t.name,0));scroll.smoothScrollTo(0,0)}.apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL;pad76(14,4)},h=47,m=2)
            }
            if(results.size>first+12)rails.add76(a.btn76("More lessons"){rails.removeViewAt(rails.childCount-1);more89(first+12)},h=48)
            }
            more89(0)
        }
        val locales=listOf("en-US","lg-UG","sw-KE")
        for((i,name) in listOf("English","Luganda","Kiswahili").withIndex()){
            val v=a.btn76(name){
                mic.releaseForLanguage89();speaker?.stop();listening=false
                language=locales[i];prefs.edit().putString("lang89",language).apply()
                for(j in locales.indices)languages.getChildAt(j).isSelected=i==j
                heard.visibility=View.GONE;lesson="";search.text.clear();filter("")
                search.hint=listOf("Ask about focus, ringing, files…","Buuza ku kifaananyi, essimu…","Uliza kuhusu picha, sauti…")[i]
            }.apply{isSelected=language==locales[i];textSize=13f;pad76(2);tag="lang89."+i}
            languages.add76(v,0,42,1f,2)
        }
        val additional=a.row76()
        additional.add76(a.btn76("Clear context"){
            conversation.clear();Progress953.clear();search.text.clear();response.visibility=View.GONE
        },0,46,1f,2)
        if(Build.VERSION.SDK_INT>=31 && !Guidance95.privatePage(a)){
            additional.add76(a.btn76("Ask on device"){
                val prompt=search.text.toString().trim().take(380)
                if(prompt.isBlank())return@btn76 a.notice20("Enter your question first.")
                if(!Conversation953.allowed(a))return@btn76 a.notice20("Wait for a cool, idle phone.")
                AlertDialog.Builder(a).setTitle("Use Android’s local model once?")
                    .setMessage("Send only this question, the current page guide and selected camera settings to Android AI Core on this device. No chat contents or camera frames are included. An installed model is required.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Continue"){_,_->
                        if(!dialog.isShowing||!Conversation953.allowed(a))return@setPositiveButton
                        val facts=Conversation953.context(a,conversation)
                        val languageName=when(language){"lg-UG"->"Luganda";"sw-KE"->"Kiswahili";else->"English"}
                        val data="Coach a camera operator in $languageName in three short sentences. Use the supplied measurements. Say when uncertain. Do not invent controls or claim actions.\n$facts\nQuestion: $prompt"

                        ask953?.cancel()
                        response.visibility=View.VISIBLE;response.text="Checking on-device support…"
                        ask953=tasks953.launch{
                            val result=try{Nano953.ask(data)}
                                catch(e:TimeoutCancellationException){"Local model timed out. Use the offline lesson."}
                                catch(e:CancellationException){throw e}
                                catch(_:Exception){"No local response available. Use the offline lesson."}
                                catch(_:LinkageError){"This device does not support the local model."}
                            if(isActive&&dialog.isShowing)response.text=result
                        }
                    }.show()
            }.apply{tag="nano953"},0,46,1f,2)
        }
        content.addView(additional,content.indexOfChild(languages)+1)
        if(query.isNotBlank())search.setText(query)
        filter(query)
        val delayed953=Runnable{if(dialog.isShowing)filter(search.text.toString())}
        search.addTextChangedListener(object:TextWatcher{
            override fun afterTextChanged(s:Editable?){
                ask953?.cancel()
                search.removeCallbacks(delayed953)
                if(search.hasFocus() && !s.isNullOrEmpty())search.postDelayed(delayed953,180)
                else filter(s.toString())
            }
            override fun beforeTextChanged(s:CharSequence?,st:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,st:Int,before:Int,count:Int){}
        })
        val refresh=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                status.text=Pulse87.route(a)+"   •   "+Pulse87.readiness(a)+"   •   "+(if(a.resources.configuration.screenWidthDp>=600)"Wide" else "Compact")
                panel.findViewWithTag<TextView>("read89")?.let{meter->
                    val live=a.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
                    val micIssue=if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0)"  ·  Check mic access" else ""
                    meter.text=live?.hints89.orEmpty()+micIssue
                }
                diagnose();status.postDelayed(this,1500)
            }
        }
        dialog.setContentView(scroll)
        dialog.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);addFlags(WindowManager.LayoutParams.FLAG_SECURE);setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)}
        dialog.show();current=java.lang.ref.WeakReference(dialog)
        fun fit(){
            val base=a.window.decorView
            val w=base.width.takeIf{it>0}?:a.resources.displayMetrics.widthPixels
            val h=base.height.takeIf{it>0}?:a.resources.displayMetrics.heightPixels
            dialog.window?.setLayout(minOf(a.dp76(540),(w*.95).toInt()),(h*.88).toInt())
        }
        val resize=View.OnLayoutChangeListener{_,l,t,r,b,ol,ot,oright,ob->if(r-l!=oright-ol||b-t!=ob-ot)fit()}
        a.window.decorView.addOnLayoutChangeListener(resize)
        dialog.setOnDismissListener{search.removeCallbacks(delayed953);tasks953.cancel();a.window.decorView.removeOnLayoutChangeListener(resize);mic.release();status.removeCallbacks(refresh);speaker?.shutdown();speaker=null}
        fit()
        refresh.run()
        if(voice)content.post{if(dialog.isShowing)start()}
    }
}
