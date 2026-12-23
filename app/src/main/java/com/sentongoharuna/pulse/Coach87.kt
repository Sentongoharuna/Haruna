package com.sentongoharuna.pulse

import android.app.*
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
                for(x in listOf(39,58))line(x,39,x,45)
                box(11,37,19,53,4,mint76);box(78,37,86,53,4,mint76)
                g.drawArc(RectF(39f,52f,58f,62f),25f,130f,false,pen(mint76))
                line(30,82,37,74,sky76);line(37,74,61,74,sky76);line(61,74,69,82,sky76)
                dot(81,19,14,mint76);p.textSize=20f;p.typeface=Typeface.DEFAULT_BOLD;g.drawText("?",75f,26f,pen(night76,true))
            }
        }
        g.restore()
    }
}
internal fun Activity.help87(screen:String)=btn76("?"){Coach87.open(this,screen)}.apply{
    tag="help87";textSize=21f;contentDescription="Live Coach for "+screen
    background=shape76(0,line76,24);setTextColor(ice76);pad76(0)
}
internal object Coach87{
    var current=java.lang.ref.WeakReference<Dialog>(null)
        private set
    private class Topic(val name:String,val match:String,val steps:List<String>)
    private fun topic(name:String,match:String,vararg steps:String)=Topic(name,match,steps.toList())
    private val topics=listOf(
        topic("Steady the camera","camera main shoot focus blur exposure brightness record mode sharp","Use AF on your subject. Check the focus indicator before starting a take.","Set exposure in the manual controls if the brightness keeps changing. Check bright areas in Monitor.","Record a short sample. In Review, enlarge the eyes or lettering and listen to the sound."),
        topic("Set up the viewfinder","home style layout controls buttons left right","Open Workflow and choose Home. Select Main, Live, TikTok, Status or Interview.","Open Style. Set your preferred hand and control size. Use Reset to undo local changes.","Open the Fold and repeat for its wider layout."),
        topic("Prepare a shot","prepare lighting portraits plans dark settings","Choose Prepare and open the checklist. Check the lens and available storage.","Open Clarity recipes. Try Paper & plans for documents or Low light portraits for faces.","Enable the suggested corrections in Shoot. Compare with a short natural take."),
        topic("Direct the crew","direct broadcast live audio volume mic","Open Direct and check Monitor. Confirm the microphone and the camera in use.","Check levels with a short spoken phrase. Reduce input if it clips.","Use Messages to coordinate between takes without competing for the camera."),
        topic("Check a take","review gallery compare playback","Open Review and select your last take.","Check edges and facial detail at full size. Listen for missing audio.","Keep the clean original until you have checked your export."),
        topic("Send an original","deliver original share pdf document","Finish the take and open Gallery. Choose the original or a reviewed export.","Choose Share, then DU Messages. Check the recipient and any location information.","Confirm Send original. Check the Transfer centre for progress."),
        topic("Make an internet call","calls du phone voice dial number video","Open DU calls on each phone. Confirm both have different DU numbers.","Enter the other number and choose DU Voice or DU Video. No invitation is needed.","If audio stops, check Mute and the output route. Tap the call status to inspect the route."),
        topic("Fix a quiet phone","ring incoming locked network alerts missing offline doze","On the receiving phone open DU calls and select Enable alerts. Allow notifications.","Check the incoming calls channel and look for the ongoing listener notification.","Lock the phone and call from a second number. Check Connection lab for delivery times."),
        topic("Move between networks","wifi data internet switch disconnect route relay","Allow mobile data. In DU calls open Checks and leave Wi-Fi only off. Enable automatic retry.","Call a second phone. Change one connection and watch the reconnect timer.","Check speech both ways and send a line of live text. Review the final call route in DU log."),
        topic("Pin your favourites","tools widget shortcuts favourites home screen","Save a DU contact. Open Phone tools and select Widget favourites.","Choose contacts you want to reach quickly. The widget can hide their names.","Add DU Phone to Home. Long press and resize for a compact row or the full keypad and favourites."),
        topic("Check missed calls","log missed duration export history csv","Open DU log. Search by DU number or name and choose Missed.","Tap a group to see each time, duration and available usage. Mark reviewed calls as seen.","Choose Export and a private folder. Your file contains the filtered entries and DU numbers."),
        topic("Verify a chat","thread chat connect keys devices private messages","Open the conversation and tap Compare keys. Check each device with the person separately.","Approve only recognised fingerprints. A changed identity needs another check.","Long press a message and select Delivery to see who has opened the conversation."),
        topic("Manage a transfer","media files transfers upload download video large slow","In a conversation press + and choose an original file up to 128 MiB.","Open Transfer centre. Pause a transfer at the next part or resume from the last confirmed part.","Check the recipient has the file before removing local copies. Cloud content expires after 30 days."),
        topic("Keep a Fold session","fold unfold panels documents keyboard","In an active DU call choose Files. Unfold to see the wider panel.","Close the keyboard to give the video space. Fold to return to the compact call.","Reopen to return to the same panel. In saved chat the draft and cursor stay in place."),
        topic("Move your account","migration backup restore recovery settings","Save your DU number and recovery key privately. On Camera 87 export a protected archive before moving.","Keep the archive key separate. On the new device restore your DU number first. This revokes the old sign-in.","Import the archive and check your chats, contacts and log. Camera 87 has no archive exporter."),
        topic("Plan a meeting","meetings schedule agenda invite","Open Meetings, choose Schedule and set the time zone and duration.","Add DU participants and check availability. Confirm the agenda and reminders.","Open the meeting at the appointed time and use Check & join.")
    )
    fun open(a:Activity,screen:String){
        if(a.isFinishing||a.isDestroyed)return
        Cloud84.init(a)
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val content=a.row76(true).apply{tag="guide87";background=a.shape76(night76,line76,24);pad76(16,14)}
        val head=a.row76()
        head.add76(GuideArt87(a),71,72)
        val title=a.row76(true)
        title.add76(a.type76("LIVE COACH    /    "+screen.uppercase(),11,mint76,true),h=23)
        title.add76(a.type76("How can I help?",20,ice76,true),h=32)
        head.add76(title,0,-2,1f,6)
        head.add76(a.btn76("×"){dialog.dismiss()}.apply{contentDescription="Close Live Coach";textSize=22f},40,42)
        content.add76(head)
        val status=a.type76("",13,hint76).apply{maxLines=4;pad76(4,6)}
        content.add76(status)
        val search=EditText(a).apply{tag="ask87";hint="Ask about focus, ringing, files…";setTextColor(ice76);setHintTextColor(hint76);textSize=15f;isSingleLine=true;pad76(12,9);background=a.shape76(slate76,line76,14)}
        content.add76(search,h=49,m=2)
        val panel=a.row76(true)
        val rails=a.row76(true)
        content.add76(panel,m=2)
        val guide=a.btn76("Show controls on this screen"){dialog.dismiss();LiveCoach.open(a,a.window.decorView as ViewGroup)}
        guide.tag="tour87"
        content.add76(guide,h=46,m=2)
        content.add76(rails,m=2)
        val prefs=a.duSharedPreferences("coach87",0)
        var speaker:TextToSpeech?=null
        var speech=""
        fun say(){
            val engine=speaker
            if(engine!=null){engine.speak(speech,TextToSpeech.QUEUE_FLUSH,null,"du87");return}
            speaker=TextToSpeech(a.applicationContext){code->a.runOnUiThread{
                if(!dialog.isShowing)return@runOnUiThread
                val voice=speaker?.voices?.firstOrNull{it.locale.language=="en"&&!it.isNetworkConnectionRequired}
                if(code==TextToSpeech.SUCCESS&&voice!=null){
                    speaker?.voice=voice;speaker?.speak(speech,TextToSpeech.QUEUE_FLUSH,null,"du87")
                }else{speaker?.shutdown();speaker=null;Toast.makeText(a,"Install an offline English voice to listen",Toast.LENGTH_LONG).show()}
            }}
        }
        fun show(t:Topic,n:Int){
            speaker?.stop()
            val i=n.coerceIn(t.steps.indices)
            prefs.edit().putInt(t.name,i).apply()
            speech=t.name+". "+t.steps[i]
            panel.removeAllViews()
            val card=a.row76(true).apply{background=a.shape76(0xff0e2635.toInt(),0xff265162.toInt(),18);pad76(13,10)}
            card.add76(a.type76("STEP  "+(i+1)+"  /  "+t.steps.size,11,mint76,true),h=22)
            card.add76(a.type76(t.name,19,ice76,true).apply{maxLines=2},h=-2)
            card.add76(a.type76(t.steps[i],15,ice76).apply{maxLines=10;pad76(0,9);setLineSpacing(0f,1.13f)})
            val r=a.row76()
            r.add76(a.btn76("Back"){show(t,i-1)}.apply{isEnabled=i>0;alpha=if(i>0)1f else .45f},0,44,1f,2)
            r.add76(a.btn76("Listen"){say()},0,44,1f,2)
            r.add76(a.btn76(if(i==t.steps.lastIndex)"Restart" else "Next"){show(t,(i+1)%t.steps.size)}.apply{tag="next87";background=a.shape76(mint76,0,14);setTextColor(night76)},0,44,1f,2)
            card.add76(r);panel.add76(card,m=2)
        }
        fun filter(s:String){
            val keys=(s.ifBlank{screen}).lowercase().split(Regex("[^a-z0-9]+")).filter{it.length>=3&&it !in listOf("how","can","the","use","from","with","have","does","and","why","when","for","are","not","what","this","help","you","that","get")}
            val results=topics.sortedByDescending{t->keys.count{it in t.match||it in t.name.lowercase()}}
            val best=results.first()
            val found=s.isBlank()||keys.any{it in best.match||it in best.name.lowercase()}
            rails.removeAllViews()
            if(found)show(best,prefs.getInt(best.name,0))else{
                panel.removeAllViews();panel.add76(a.type76("Try a shorter word or choose a lesson below.",14,warm76).apply{maxLines=3;pad76(4,8)})
            }
            rails.add76(a.type76("OFFLINE LESSONS    /    "+topics.size,11,sky76,true),h=34)
            results.forEach{t->
                rails.add76(a.btn76(t.name+"    ›"){show(t,0);(content.parent as? ScrollView)?.smoothScrollTo(0,0)}.apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL;pad76(14,4)},h=47,m=2)
            }
        }
        filter("")
        search.addTextChangedListener(object:TextWatcher{
            override fun afterTextChanged(s:Editable?){filter(s.toString())}
            override fun beforeTextChanged(s:CharSequence?,st:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,st:Int,before:Int,count:Int){}
        })
        val refresh=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                status.text=Pulse87.route(a)+"   •   "+Pulse87.readiness(a)+"   •   "+(if(a.resources.configuration.screenWidthDp>=600)"Wide" else "Compact")
                status.postDelayed(this,2000)
            }
        }
        dialog.setContentView(ScrollView(a).apply{addView(content)})
        dialog.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);addFlags(WindowManager.LayoutParams.FLAG_SECURE);setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)}
        dialog.setOnDismissListener{status.removeCallbacks(refresh);speaker?.shutdown();speaker=null}
        dialog.show();current=java.lang.ref.WeakReference(dialog)
        dialog.window?.setLayout(minOf(a.dp76(520),(a.resources.displayMetrics.widthPixels*.94).toInt()),(a.resources.displayMetrics.heightPixels*.82).toInt())
        refresh.run()
    }
}
