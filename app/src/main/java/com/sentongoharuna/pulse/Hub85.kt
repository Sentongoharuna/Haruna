package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.widget.*
import android.view.*
import android.media.*
import android.util.Base64
import com.sentongoharuna.du.Device75
import com.google.i18n.phonenumbers.PhoneNumberUtil
import org.json.*
import java.io.File
import kotlin.math.*

internal class Orbit85(c:Context):View(c){
    override fun onDraw(canvas:Canvas){
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val f=min(width,height)/100f
        canvas.translate(width*.5f,height*.5f);canvas.scale(f,f)
        p.color=0xff123450.toInt();canvas.drawCircle(0f,0f,40f,p)
        p.strokeWidth=1.4f;p.style=Paint.Style.STROKE
        p.color=sky76
        canvas.drawCircle(0f,0f,38f,p)
        canvas.drawOval(-18f,-38f,18f,38f,p);canvas.drawLine(-37f,0f,37f,0f,p)
        canvas.drawOval(-36f,-17f,36f,17f,p)
        canvas.rotate(-32f);p.color=mint76;p.strokeWidth=2.6f
        canvas.drawOval(-53f,-11f,53f,11f,p)
        p.style=Paint.Style.FILL
        for(x in listOf(-44f,44f)){canvas.drawCircle(x,6f,5f,p)}
    }
}

internal class Hub85(val a:IslandLanCallActivity){
    private val media=a.duSharedPreferences("media85",0)
    private fun error(s:String){if(!a.isDestroyed)Toast.makeText(a,s,Toast.LENGTH_LONG).show()}
    private fun api(op:String,j:JSONObject=JSONObject(),ok:(JSONObject)->Unit){
        Cloud84.api(op,j,{if(!a.isDestroyed&&!a.isFinishing)ok(it)},::error)
    }
    private fun confirm(title:String,msg:String,go:()->Unit){
        AlertDialog.Builder(a).setTitle(title).setMessage(msg).setNegativeButton("Cancel",null).setPositiveButton("Continue"){_,_->go()}.show()
    }
    fun render(box:LinearLayout){
        val hero=a.row76().apply{background=a.shape76(0xff10293c.toInt(),line76,20);pad76(10)}
        if(Glass93.on(a)){hero.tap76{Island89.open(a,"DU calls")};hero.contentDescription="Open DU Island"}
        hero.add76(Orbit85(a),70,70)
        val intro=a.row76(true)
        intro.add76(a.type76("DU NETWORK     /     6.3.1",11,mint76,true))
        intro.add76(a.type76("Connect",23,ice76,true),h=35)
        intro.add76(a.type76("Calls   •   Messages   •   Meetings",12,hint76))
        hero.add76(intro,0,-2,1f,6);box.add76(hero,m=4)
        fun pair(one:String,first:()->Unit,two:String,next:()->Unit){
            val row=a.row76()
            row.add76(a.btn76(one,first),0,49,1f,3)
            row.add76(a.btn76(two,next),0,49,1f,3)
            box.add76(row)
        }
        pair("Messages",{a.startActivity(Chat86Activity.open(a))},"Call log",{a.startActivity(Chat86Activity.open(a,"log"))})
        pair("Widget",{a.startActivity(Chat86Activity.open(a,"tools"))},"History tools",{a.people84.history()})
        pair("Find @name",{a.edit76("Look up a username","","@name",25){a.lookup85(it)}},"My profile",::edit)
        pair("Inbox",::inbox,"My devices",::devices)
        pair("Meetings",{a.planner80.open()},"New group",{a.meeting79.start()})
        pair("Optional mobile ID",::mobile,"Audio setup",::audio)
        pair("Service status",::services,"Call test",::test)
    }
    fun services(){
        a.info76("Network services  /  6.3.1",listOf(
        "DU number    "+Cloud84.number,
        "Incoming listener    "+if(Cloud84.listener)"Running" else "Off",
        "Android push    "+if(Relay85.push)"Registered" else "Unavailable",
        "Media relay    "+if(Relay85.turns.isEmpty())"Direct only" else "Configured",
        "DU account    No SIM or SMS required",
        "Direct calls need the other person’s DU number. Only meetings use invitations.").joinToString("\n\n"))
        Relay85.refresh(a,true)
    }
    private fun test(){
        val steps=arrayOf("Different internet connections","Answer while locked","Hear both directions","Move between mobile and Wi-Fi","Restore video","End and call back")
        val marks=BooleanArray(steps.size){media.getBoolean("field"+it,false)}
        AlertDialog.Builder(a).setTitle("Two-phone field checklist").setMultiChoiceItems(steps,marks){_,i,on->marks[i]=on}
            .setPositiveButton("Save locally"){_,_->marks.forEachIndexed{i,on->media.edit().putBoolean("field"+i,on).apply()}}
            .setNegativeButton("Cancel",null).show()
    }
    fun audio(){
        val keys=listOf("EchoCancellation","NoiseSuppression","AutoGainControl")
        val marks=BooleanArray(3){media.getBoolean(keys[it],true)}
        fun presets(){
            val names=listOf("Crystal Clear","Natural Voice","Busy Office","Outdoor","Vehicle","Conference","Music and Original Sound","Low Data","Restore defaults")
            val caps=intArrayOf(64000,56000,40000,36000,32000,48000,96000,18000,48000)
            a.pick76("Next call  /  Voice processing",names){n->
                val ed=media.edit()
                val values=booleanArrayOf(n!=6,n!=1&&n!=6,n!=1&&n!=3&&n!=6)
                keys.forEachIndexed{i,k->if(n==8)ed.remove(k) else ed.putBoolean(k,values[i])}
                if(n==8)ed.remove("voiceCap90") else ed.putInt("voiceCap90",caps[n])
                ed.apply()
                error("Audio preferences saved for your next call")
            }
        }
        AlertDialog.Builder(a).setNeutralButton("Presets"){_,_->presets()}.setTitle("Audio for the next call").setMultiChoiceItems(arrayOf("Reduce echo","Reduce background noise","Automatic microphone gain"),marks){_,i,on->marks[i]=on}
            .setPositiveButton("Save"){_,_->keys.forEachIndexed{i,k->media.edit().putBoolean(k,marks[i]).apply()}}.setNegativeButton("Cancel",null).show()
    }
    private fun edit(){
        val v=Cloud84.card()
        if(v.optBoolean("linked85")){error("Use the main phone to edit this account");return}
        val box=a.row76(true).apply{pad76(20,8)}
        fun field(k:String,label:String,limit:Int)=EditText(a).apply{
            hint=label;setText(if(v.isNull(k))"" else v.optString(k));setSingleLine()
            filters=arrayOf(android.text.InputFilter.LengthFilter(limit));box.add76(this,h=52)
        }
        val nick=field("nick","Unique username",24);val company=field("company","Organisation",64);val bio=field("bio","About me",120)
        val states=listOf("Available","In a meeting","Away","Busy")
        val status=Spinner(a).apply{adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,states);setSelection(states.indexOf(v.optString("state")).coerceAtLeast(0))}
        box.add76(status,h=52)
        val wait=CheckBox(a).apply{text="Allow call waiting";isChecked=v.optInt("waiting",0)==1}
        val discover=CheckBox(a).apply{text="Find me by verified mobile";isChecked=v.optInt("discover")==1;isEnabled=v.optInt("verified85")==1}
        box.add76(wait);box.add76(discover)
        AlertDialog.Builder(a).setTitle("Public DU profile").setView(ScrollView(a).apply{addView(box)}).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
            api("edit",JSONObject().put("nick",nick.text.toString()).put("company",company.text.toString()).put("bio",bio.text.toString())
                .put("state",status.selectedItem.toString()).put("discover",discover.isChecked).put("waiting",wait.isChecked)){
                Cloud84.ensure({error("Profile saved")},::error)
            }
        }.show()
    }
    private fun devices(){
        Cloud84.ensure({v->
            if(a.isDestroyed)return@ensure
            if(v.optBoolean("linked85")){
                confirm("Unlink this phone?","This phone returns to its own original number."){api("detach"){a.recreate()}}
                return@ensure
            }
            val devices=v.optJSONArray("devices85")?:JSONArray()
            val rows=(0 until devices.length()).map{
                val device=devices.getJSONObject(it)
                val seen=device.optLong("seen88")
                "Remove  ·  "+device.optString("label")+"\n"+if(seen>0L)"Last contact   "+longTime86(seen) else "Last contact unavailable"
            }
            fun choose(i:Int){
                when(i){
                    0->confirm("Use another number here?","Only share the code with your main phone. Once approved, refresh this phone to switch accounts."){
                        a.edit76("Name this device",android.os.Build.MODEL.take(40),"Device name",40){label->
                            if(label.isNotBlank())api("prepare",JSONObject().put("label",label.trim())){a.info76("Code valid for 3 minutes",it.getString("ticket"))}
                        }
                    }
                    1->a.edit76("Code from your second phone","","16 characters",16){code->
                        val q=JSONObject().put("ticket",code.trim().lowercase())
                        api("approve",q){res->confirm("Link "+res.optString("label")+"?","It can use your number and access your calls, messages and meetings."){api("approve",q.put("confirm",true)){error("Approved. Refresh the second phone.")}}}
                    }
                    2->a.recreate()
                    else->confirm("Remove linked phone?","The phone will lose access to this number."){api("detach",JSONObject().put("ref",devices.getJSONObject(i-3).optString("ref"))){error(if(it.optBoolean("removed88"))"Server confirmed removal" else "Already removed or unavailable")}}
                }
            }
            val d=Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE)
            val body=a.row76(true).apply{background=a.shape76(night76,line76,24);pad76(14,10)}
            val head=a.row76().apply{background=Island89.header(a)}
            head.add76(GuideArt87(a,"lock"),56,55)
            head.add76(a.type76("Linked devices   /   "+devices.length(),16,ice76,true),0,54,1f)
            head.add76(a.btn76("×"){d.dismiss()},44,44,0f,3);body.add76(head)
            body.add76(a.type76("A link approves access to this DU number. Verify messaging keys separately in the chat.",14,hint76).apply{maxLines=5;pad76(4,10)})
            rows.forEachIndexed{i,label->
                val card=a.row76(true).apply{background=a.shape76(slate76,line76,20);pad76(12,10)}
                card.add76(a.type76("APPROVED LINK   ·   CHECK CHAT KEYS",11,sky76,true),h=30)
                card.add76(a.type76(label.substringAfter("Remove  ·  "),15,ice76).apply{maxLines=4})
                card.add76(a.btn76("Remove access"){d.dismiss();choose(i+3)}.apply{setTextColor(warm76)},h=45,m=3)
                body.add76(card,m=3)
            }
            listOf("Get code on second phone","Approve a second phone","Refresh this phone").forEachIndexed{i,title->
                body.add76(a.btn76(title){d.dismiss();choose(i)},h=48,m=3)
            }
            d.setContentView(ScrollView(a).apply{addView(body)})
            d.window?.apply{addFlags(WindowManager.LayoutParams.FLAG_SECURE);setBackgroundDrawableResource(android.R.color.transparent)}
            d.show();d.window?.setLayout(minOf(a.dp76(490),(a.resources.displayMetrics.widthPixels*.95).toInt()),-2)
        },::error)
    }
    private fun mobile(){
        if(!Relay85.sms){a.info76("Mobile verification unavailable","The SMS provider is offline. You can still call by DU number or username.");return}
        a.pick76("Optional mobile identity",listOf("Verify my mobile","Match up to 50 contacts","Remove verified mobile")){i->
            when(i){
                0->a.edit76("International mobile number","","+256…",16){n->
                    val q=JSONObject().put("mobile",n.trim())
                    api("sms",q){a.edit76("SMS verification","","Code",10){code->api("verify",q.put("code",code)){Cloud84.ensure({error("Mobile verified")},::error)}}}
                }
                1->confirm("Compare mobile numbers?","DU sends hashes of up to 50 numbers for matching. These may identify people. Names stay on your phone. Only discoverable members are shown."){
                    if(a.checkSelfPermission(android.Manifest.permission.READ_CONTACTS)!=0)a.requestPermissions(arrayOf(android.Manifest.permission.READ_CONTACTS),851)
                    else contacts()
                }
                else->confirm("Unlink mobile?","This disables discovery."){api("unlink"){Cloud84.ensure({error("Mobile removed")},::error)}}
            }
        }
    }
    fun contacts(){
        a.edit76("Local country code","UG","Two letters, e.g. UG or AE",2){region->
            Thread{
                val tags=linkedSetOf<String>()
                val util=PhoneNumberUtil.getInstance()
                val p=android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                runCatching{a.contentResolver.query(p,arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),null,null,null)?.use{cur->
                    while(tags.size<50&&cur.moveToNext())runCatching{
                        val n=util.parse(cur.getString(0),region.uppercase())
                        if(util.isValidNumber(n))tags.add(Device75.digest(("DU-phone/"+util.format(n,PhoneNumberUtil.PhoneNumberFormat.E164)).toByteArray()))
                    }
                }}
                a.runOnUiThread{
                    if(tags.isEmpty()){error("No eligible contacts");return@runOnUiThread}
                    api("match",JSONObject().put("tags",JSONArray(tags.toList()))){res->
                        val m=res.getJSONArray("matches")
                        val list=(0 until m.length()).map{m.getJSONObject(it).getString("h")}
                        if(list.isEmpty())error("No matches")else a.pick76("Verified matches",list.map{Cloud84.label(it)}){a.lookup85(list[it])}
                    }
                }
            }.start()
        }
    }
    private var recorder:MediaRecorder?=null
    private var player:MediaPlayer?=null
    private var file:File?=null
    fun stop(){
        recorder?.let{runCatching{it.stop()};it.release()};recorder=null
        player?.release();player=null;file?.delete();file=null
    }
    @Suppress("DEPRECATION")
    fun record(to:String){
        if(a.active()||a.meeting79.active||Call76.locked(a)){error("Unlock and finish the call first");return}
        if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){a.requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),852);return}
        stop()
        val f=File.createTempFile("voice85",".m4a",a.cacheDir);file=f
        val dialog=AlertDialog.Builder(a).setTitle("Recording  ·  up to 15 seconds").setMessage("For "+Cloud84.label(to)+"\nStored by DU for up to seven days after sending.")
            .setNegativeButton("Discard"){_,_->stop()}.setOnCancelListener{stop()}.setPositiveButton("Stop",null).show()
        fun finish(){
            if(recorder==null||file!==f)return
            val saved=runCatching{recorder!!.stop()}.isSuccess
            recorder!!.release();recorder=null;dialog.dismiss()
            if(!saved||f.length() !in 100L..51000L){stop();error("Try a new recording");return}
            AlertDialog.Builder(a).setTitle("Send to "+Cloud84.label(to)+"?").setMessage("The recipient can play your voice message in Hub.")
                .setNegativeButton("Discard"){_,_->stop()}.setOnCancelListener{stop()}.setPositiveButton("Send"){_,_->
                    if(file===f&&f.exists()){
                        val data=Base64.encodeToString(f.readBytes(),Base64.NO_WRAP);stop()
                        api("memo",JSONObject().put("to",to).put("data",data)){error("Voice message sent")}
                    }
                }.show()
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{finish()}
        runCatching{
            val r=MediaRecorder();recorder=r
            r.setAudioSource(MediaRecorder.AudioSource.MIC);r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);r.setAudioChannels(1);r.setAudioEncodingBitRate(20000);r.setAudioSamplingRate(16000)
            r.setMaxFileSize(48000);r.setOutputFile(f.absolutePath);r.prepare();r.start()
            dialog.window?.decorView?.postDelayed({if(dialog.isShowing)finish()},15000L)
        }.onFailure{stop();dialog.dismiss();error("Microphone unavailable")}
    }
    private fun inbox(){
        if(Call76.locked(a))return
        api("mail"){r->
            val items=r.getJSONArray("items")
            if(items.length()==0){error("No new voice messages");return@api}
            a.pick76("Voice inbox  /  7 days",(0 until items.length()).map{val v=items.getJSONObject(it);Cloud84.label(v.getString("caller"))+"  ·  "+java.text.DateFormat.getDateTimeInstance(3,3).format(java.util.Date(v.getLong("made")))}){i->
                val item=items.getJSONObject(i);val q=JSONObject().put("k",item.getString("k"))
                a.pick76("Voice message",listOf("Play","Reply","Open contact","Delete")){action->
                    when(action){
                        0->api("play",q){v->
                            stop()
                            runCatching{
                                val f=File.createTempFile("listen85",".m4a",a.cacheDir);file=f
                                f.writeBytes(Base64.decode(v.getString("data"),Base64.NO_WRAP))
                                val p=MediaPlayer();player=p;p.setDataSource(f.absolutePath);p.setOnCompletionListener{stop()}
                                p.setOnErrorListener{_,_,_->stop();true};p.prepare();p.start()
                            }.onFailure{stop();error("Unable to play this message")}
                        }
                        1->record(item.getString("caller"))
                        2->a.lookup85(item.getString("caller"))
                        else->api("remove",q){stop();error("Deleted")}
                    }
                }
            }
        }
    }
}
