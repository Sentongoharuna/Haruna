package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.os.Bundle
import android.view.*
import android.widget.*

/** Android RemoteViews cannot host an EditText. This private, floating activity
 * leaves the launcher under the composer and never starts a camera session. */
class ReplyDesk104Activity:Activity(){
    private val account by lazy{intent.getStringExtra("user").orEmpty()}
    private val peer by lazy{intent.getStringExtra("peer").orEmpty()}
    private val room by lazy{peerRoom86(listOf(account,peer))}
    private val widget by lazy{intent.getIntExtra("widget",-1)}
    private fun allowed()=account.isNotBlank() && peer.isNotBlank() && peer!=account && Cloud84.me==account &&
        !Call76.locked(this) && !Cloud84.privateHost(this) && !Safe103.confidential &&
        !Private93.hidden(this,account,room) && Deck104.kind(this,widget) in listOf(1,7,8) && Contact110.allowed(this,widget)

    private val voice by lazy{
        Share86(this,{if(allowed())room else ""}){j,file->
            if(!allowed()){
                file.delete()
                finish()
            }else{
                Mail86.init(applicationContext)
                Mail86.send(compose86(listOf(account,peer),room=room,kind="file").put("text",j.str("text")).put("mime",j.str("mime")),file)
                Toast.makeText(this,"Saving voice note to outbox",0).show()
                finish()
            }
        }
    }
    override fun onRequestPermissionsResult(code:Int,names:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,names,results)
        if(code==8603 && allowed())voice.permission(code,results.firstOrNull()==0)
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if(!allowed()){finish();return}
        val body=row76(true).apply{pad76(18);setBackgroundColor(night76)}
        body.add76(type76("DU  /  QUICK REPLY",12,mint76,true),-1,24)
        body.add76(type76(peer.duName86(),21,ice76,true),-1,38)
        body.add76(type76(Cloud84.label(peer),14,hint76),-1,27)
        val input=EditText(this).apply{
            hint="Write a reply";setHintTextColor(hint76);setTextColor(ice76)
            minLines=2;maxLines=5;isSaveEnabled=false
            filters=arrayOf(android.text.InputFilter.LengthFilter(3500))
            imeOptions=android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        body.add76(input)
        val quick=row76()
        for(s in listOf("Thank you","Call you back","On my way")){
            quick.add76(btn76(s){input.text.insert(input.selectionEnd.coerceAtLeast(0),s)},0,53,1f,2)
        }
        body.add76(quick)
        body.add76(btn76("Voice note   ·   Record and review"){
            if(allowed())voice.record() else finish()
        },-1,44)
        val row=row76()
        val status=type76("Check the recipient before sending",12,hint76).apply{maxLines=2}
        body.add76(status,-1,42)
        row.add76(btn76("Cancel"){finish()},0,50,1f,2)
        row.add76(btn76("Chat"){if(allowed())startActivity(Chat86Activity.direct(this,peer));finish()},0,50,1f,2)
        lateinit var send:TextView
        send=btn76("Send"){
            val message=input.text.toString().trim()
            if(message.isEmpty()){input.error="Type your reply";return@btn76}
            if(!allowed()){finish();return@btn76}
            send.isEnabled=false
            input.isEnabled=false
            status.text="Saving to outbox…"
            Mail86.init(applicationContext)
            Mail86.widgetReply104(account,peer,widget,message){ok->runOnUiThread{
                if(!isFinishing && !isDestroyed){
                    if(ok){Toast.makeText(this,"Reply queued",Toast.LENGTH_SHORT).show();finish()}
                    else{status.text="Could not queue. Check account and chat access.";send.isEnabled=true;input.isEnabled=true}
                }
            }}
        }
        row.add76(send,0,50,1f,2)
        body.add76(row)
        setContentView(ScrollView(this).apply{addView(body)})
        window.setLayout(minOf(resources.displayMetrics.widthPixels-dp76(16),dp76(440)),WindowManager.LayoutParams.WRAP_CONTENT)
    }
    override fun onResume(){super.onResume();if(!allowed())finish()}
    override fun onStop(){voice.stop();super.onStop();if(!isChangingConfigurations)finish()}
    companion object{
        internal fun launch(c:Context,id:Int,user:String,h:String)=Intent(c,ReplyDesk104Activity::class.java)
            .putExtra("user",user).putExtra("peer",h).putExtra("widget",id)
    }
}
