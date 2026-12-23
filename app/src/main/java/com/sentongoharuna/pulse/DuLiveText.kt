package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.security.MessageDigest

internal class DuLiveText(private val a:IslandLanCallActivity) {
    private val prefs=WorkflowSetup.prefs(a)
    private val skin=IslandMusic21.skin(a)
    private val main=Handler(Looper.getMainLooper())
    private var grant:DuExportGrant?=null
    private var picker=false
    private var consent:AlertDialog?=null
    private var journal=DuJournal("")
    private var size=prefs.getInt("du74.size",19)
    private var contrast=prefs.getBoolean("du74.contrast",false)
    private var vibrate=prefs.getBoolean("du74.vibrate",false)
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density+0.5f).toInt()
    val panel=LinearLayout(a).apply {
        orientation=LinearLayout.VERTICAL
        setPadding(dp(8),dp(6),dp(8),dp(6))
    }
    private val summary=TextView(a).apply{
        textSize=15f;minHeight=dp(36);gravity=Gravity.CENTER_VERTICAL
        accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val scroll=ScrollView(a)
    private val messages=TextView(a).apply{tag="du77_messages";setPadding(dp(5),dp(5),dp(5),dp(5))}
    private val input=EditText(a).apply{
        hint="Live text";tag="du74_composer";minHeight=dp(52);maxLines=3
        filters=arrayOf(android.text.InputFilter.LengthFilter(1000))
    }
    private val send=action("Send"){write(input.text.toString(),true)}.apply{tag="du77_send"}
    private val preset=action("Quick text"){quick()}
    private val options=action("Text options"){options()}
    private fun action(title:String,fn:()->Unit)=TextView(a).apply{
        text=title;textSize=15f;gravity=Gravity.CENTER;minHeight=dp(48)
        background=CameraLayout21.face(a,false,skin.corners,skin)
        setOnClickListener{IslandPhone78.feedback(this);fn()}
    }
    init{
        val bar=LinearLayout(a)
        panel.addView(summary)
        scroll.addView(messages)
        panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        bar.addView(preset,LinearLayout.LayoutParams(0,-2,1f))
        bar.addView(options,LinearLayout.LayoutParams(0,-2,1f))
        panel.addView(bar)
        val composer=LinearLayout(a).apply{gravity=Gravity.BOTTOM}
        composer.addView(input,LinearLayout.LayoutParams(0,-2,1f))
        composer.addView(send,LinearLayout.LayoutParams(dp(76),-2))
        panel.addView(composer)
        style()
    }
    private var duringVideo=false
    fun video78(on:Boolean,typing:Boolean){
        (preset.parent as View).visibility=if(on && typing)View.GONE else View.VISIBLE
        summary.visibility=if(on && typing)View.GONE else View.VISIBLE
        if(on!=duringVideo){duringVideo=on;style()}
    }
    private fun style(){
        val fg=if(contrast)Color.WHITE else skin.ink
        val accent=if(contrast)Color.YELLOW else skin.accent
        panel.background=a.plate15(if(contrast)Color.BLACK else skin.page,accent,skin.corners)
        listOf(summary,preset,options,send).forEach{it.setTextColor(accent)}
        listOf(preset,options,send).forEach{
            it.background=if(contrast)a.plate15(Color.BLACK,Color.WHITE,skin.corners)
                else CameraLayout21.face(a,false,skin.corners,skin)
        }
        listOf(input,messages).forEach{it.setTextColor(fg);it.textSize=size.toFloat()}
        input.setHintTextColor(accent)
        if((duringVideo||a.internet84) && !contrast){
            panel.background=a.shape76(slate76,line76,18)
            summary.setTextColor(mint76);summary.textSize=14f;summary.setPadding(dp(6),0,dp(6),0)
            messages.setTextColor(ice76);input.setTextColor(ice76);input.setHintTextColor(hint76)
            input.background=a.shape76(night76,line76,14);input.pad76(9,3)
            for(v in listOf(preset,options,send)){
                v.background=a.shape76(night76,line76,14);v.setTextColor(mint76);v.minHeight=dp(if(duringVideo)44 else 48)
            }
        }
        if(Glass93.on(a)&&!contrast){
            val color=Glass93.get(a,"caption")
            val shade=Glass93.get(a,"captionBack")
            if(shade>0 || color>0){
                val fg93=listOf(ice76,0xffa4dfff.toInt(),mint76,0xffffe491.toInt())[color]
                messages.setTextColor(fg93)
                messages.setBackgroundColor(if(shade==2)Color.BLACK else night76)
                messages.pad76(8,4)
            }
        }
        prefs.edit().putInt("du74.size",size).putBoolean("du74.contrast",contrast)
            .putBoolean("du74.vibrate",vibrate).apply()
    }
    fun bind(book:DuJournal){
        revoke()
        journal=book;input.setText(book.draft);render()
    }
    fun revoke(){
        grant=null;consent?.dismiss();consent=null
    }
    fun focus76(){
        if(input.isEnabled){
            input.requestFocus()
            (a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
                .showSoftInput(input,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }
    }
    fun controls(line:String,enabled:Boolean){
        summary.text=line
        input.isEnabled=enabled;send.isEnabled=enabled;preset.isEnabled=enabled
    }
    private fun options(){
        val items=arrayOf("Text size · $size sp","High contrast · "+if(contrast)"On" else "Off",
            "Vibrate on incoming text · "+if(vibrate)"On" else "Off","Retry undelivered","Private call note",
            "Export with permission","Restore text defaults")
        AlertDialog.Builder(a).setTitle("Live text").setItems(items){_,which->
            when(which){
                0->AlertDialog.Builder(a).setTitle("Text size").setItems(arrayOf("16 sp","19 sp","23 sp","28 sp")){_,i->
                    size=listOf(16,19,23,28)[i];style()
                }.show()
                1->{contrast=!contrast;style()}
                2->{vibrate=!vibrate;style()}
                3->retry()
                4->editNote()
                5->request()
                6->{size=19;contrast=false;vibrate=false;style()}
            }
        }.show()
    }
    fun editNote(){
                    val book=journal
                    val edit=EditText(a).apply{hint="Only on your paired devices";setText(book.note)
                        filters=arrayOf(android.text.InputFilter.LengthFilter(2000))}
                    AlertDialog.Builder(a).setTitle("Private note for this call").setView(edit)
                        .setPositiveButton("Save"){_,_->if(book===journal && a.active() && !a.moving()){a.noteChanged();book.note=edit.text.toString()}}
                        .setNegativeButton("Cancel",null).show()
                }
    fun resetStyle(){size=19;contrast=false;vibrate=false;style()}
    private val captions=linkedMapOf<String,String>()
    fun clearCaptions(){captions.clear();render()}
    fun caption(key:String,value:String){
        if(captions.size>=8)captions.remove(captions.keys.first())
        captions[key]=value;render()
    }
    fun translated(key:String,value:String){
        captions[key]?.let{captions[key]=it+"\nTranslation · "+value;render()}
    }
    private fun quick(){
        val phrases=arrayOf("I can hear you. I will reply by text.","Please give me a moment.",
            "Please repeat that slowly.","I cannot speak right now.","Please use text.")
        AlertDialog.Builder(a).setTitle("Send a quick message").setItems(phrases){_,i->write(phrases[i],false)}.show()
    }
    private fun write(body:String,clear:Boolean){
        if(!a.active() || a.moving() || body.isBlank() || body.length>1000)return
        transmit(journal.write(body.trim()))
        if(clear)input.text.clear()
    }
    fun retry(){
        if(!a.active() || a.moving())return
        journal.unsent().forEach{it.tries=0;transmit(it)}
    }
    private fun transmit(row:DuLine){
        val book=journal
        val attempt=++row.tries
        val ok=a.sendData(JSONObject().put("type","text").put("id",row.id).put("body",row.body))
        row.state=if(ok)DuDelivery.Sent else DuDelivery.Queued
        render()
        main.postDelayed({
            if(journal===book && book.lines.any{it===row} && row.tries==attempt && row.state!=DuDelivery.Delivered){
                if(attempt<3 && a.active() && !a.moving())transmit(row)
                else {row.state=DuDelivery.Failed;render()}
            }
        },4000)
    }
    private fun render(){
        val typed=journal.lines.joinToString("\n\n"){
            (if(it.state==DuDelivery.Received)"Typed · Peer" else "Typed · Me · "+it.state.name)+"\n"+it.body
        }.ifBlank{"Type a message or choose Quick text."}
        messages.text=(listOf(typed)+captions.values).joinToString("\n\n")
        scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
    }
    fun event(e:JSONObject){
        val id=e.optString("id")
        if(id.length!=36)return
        when(e.optString("type")){
            "text"->{
                val body=e.optString("body")
                if(body.isBlank() || body.length>1000)return
                if(journal.received(id,body)){
                    render()
                    if(vibrate)runCatching{
                        (a.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
                            .vibrate(VibrationEffect.createOneShot(65,VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                }
                a.sendData(JSONObject().put("type","ack").put("id",id))
            }
            "ack"->{journal.delivered(id);render()}
            "ask"->{
                if(consent?.isShowing==true || a.moving())return
                val book=journal
                val snapshot=e.optString("snapshot")
                if(snapshot!=proof(book))return
                fun respond(allow:Boolean){
                    if(journal===book && !a.moving())a.sendData(JSONObject().put("type","vote").put("id",id).put("allow",allow))
                }
                consent=AlertDialog.Builder(a).setTitle("Allow @"+a.remote()+" to save this text?")
                    .setMessage("Only the "+book.lines.size+" messages already exchanged in this call. Private notes and future messages are excluded.")
                    .setPositiveButton("Allow once"){_,_->respond(true)}.setNegativeButton("Decline"){_,_->respond(false)}
                    .setOnCancelListener{respond(false)}.show()
            }
            "vote"->{
                val g=grant ?:return
                if(id!=g.request || picker || a.moving())return
                if(!e.optBoolean("allow")){grant=null;a.show("Export declined");return}
                if(g.approve(journal.call,a.remote(),id,SystemClock.elapsedRealtime())){
                    picker=true
                    runCatching{a.startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                        .putExtra(Intent.EXTRA_TITLE,"DU-call-text.txt"),712)}
                        .onFailure{picker=false;grant=null;a.show("Document picker unavailable")}
                }
            }
        }
    }
    private fun proof(book:DuJournal):String {
        val canonical=book.lines.sortedBy{it.id}.joinToString("\n"){it.id+":"+it.body}
        return android.util.Base64.encodeToString(MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray()),android.util.Base64.NO_WRAP)
    }
    private fun request(){
        if(!a.active() || a.moving() || picker || journal.unsent().isNotEmpty() || journal.lines.isEmpty()){
            a.show("Wait for delivery of all messages before export");return
        }
        val book=journal
        val snapshot=book.snapshot()
        AlertDialog.Builder(a).setTitle("Save this call’s text?")
            .setMessage("Ask @"+a.remote()+" to allow a one-time export of "+book.lines.size+" delivered messages.")
            .setNegativeButton("Cancel",null).setPositiveButton("Ask permission"){_,_->
                if(journal===book && !a.moving() && snapshot==book.snapshot() && book.unsent().isEmpty()){
                    val id=newDuId()
                    grant=DuExportGrant(book.call,a.remote(),id,SystemClock.elapsedRealtime()+120000,snapshot)
                    if(a.sendData(JSONObject().put("type","ask").put("id",id).put("snapshot",proof(book))))
                        a.show("Waiting for permission · expires in two minutes")
                    else {grant=null;a.show("Reconnect before requesting permission")}
                }
            }.show()
    }
    fun result(uri:android.net.Uri?){
        picker=false
        val snapshot=grant?.take(journal.call,a.remote(),SystemClock.elapsedRealtime())
        grant=null
        if(uri==null)return
        if(snapshot==null || !a.active() || a.moving()){a.show("Permission expired · nothing saved");return}
        Thread{
            val saved=runCatching{requireNotNull(a.contentResolver.openOutputStream(uri,"wt"))
                .bufferedWriter().use{it.write(snapshot)}}.isSuccess
            a.runOnUiThread{a.show(if(saved)"Transcript saved" else "Could not save transcript")}
        }.start()
    }
    fun capture(){journal.draft=input.text.toString();revoke()}
}
