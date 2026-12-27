package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import org.json.JSONObject

/** No access to chats, contacts or account controls on the keyguard. */
class Incoming91 : Activity() {
    companion object {
        fun screen(c:Context, e:JSONObject):PendingIntent {
            val key=e.getString("id")
            val i=Intent(c,Incoming91::class.java).putExtra("key",key)
                .putExtra("device92",e.optString("device92")).putExtra("peer",e.optString("from")).putExtra("until",e.optLong("until"))
                .putExtra("confidential103",Safe103.confidential).putExtra("video",e.optBoolean("video78")).putExtra("picture",e.optString("photo").take(8000))
            return PendingIntent.getActivity(c,key.hashCode(),i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }
    private val handler=Handler(Looper.getMainLooper())
    private var key=""
    private var peer=""
    private var closing=false
    private var quiet=false
    private var visibleReported=false
    private var redacted=false
    private fun hideIdentity()=intent.getBooleanExtra("confidential103",false)||Safe103.confidential||CallPolicy91.hide(locked(),Pulse87.prefs(this).getBoolean(Cloud84.me+".showCaller91",false))
    private fun locked()=getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true
    private fun current():Boolean = !closing && CallPolicy91.current(
        key,Pulse87.prefs(this).getString("ring",""),peer,
        intent.getLongExtra("until",0),System.currentTimeMillis(),Cloud84.alerts(this))
    private val monitor=object:Runnable {
        override fun run(){
            if(!current()){finish();return}
            if(redacted!=hideIdentity())render()
            handler.postDelayed(this,350)
        }
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        Cloud84.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true)}
        else window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        bind91()
    }
    override fun onNewIntent(i:Intent){super.onNewIntent(i);setIntent(i);bind91()}
    private fun bind91(){
        key=intent.getStringExtra("key").orEmpty()
        peer=intent.getStringExtra("peer").orEmpty()
        visibleReported=false;quiet=false
        if(current())render() else finish()
    }
    override fun onStart(){super.onStart();handler.post(monitor)}
    override fun onStop(){handler.removeCallbacks(monitor);super.onStop()}
    override fun onWindowFocusChanged(focus:Boolean){
        super.onWindowFocusChanged(focus)
        if(focus && current() && !visibleReported){
            visibleReported=true
            val state=if(locked())"locked" else "unlocked"
            Pulse87.timeline89(this,key,"Call screen focused · "+state)
            CloudReceiver84.progress90(key,"screen")
        }
    }
    private fun action(op:String){
        if(!current()){finish();return}
        sendBroadcast(Intent(this,CloudAction84::class.java).setAction(op).putExtra("key",key).putExtra("peer",peer))
        if(op=="decline"){closing=true;finish()}
    }
    override fun onKeyDown(code:Int,event:KeyEvent):Boolean {
        if(code==KeyEvent.KEYCODE_VOLUME_DOWN || code==KeyEvent.KEYCODE_VOLUME_UP){
            if(!quiet && current()){action("quiet89");quiet=true;render()}
            return true
        }
        return super.onKeyDown(code,event)
    }
    private fun render(){
        redacted=hideIdentity()
        val video=intent.getBooleanExtra("video",false)
        val content=row76(true).apply{gravity=Gravity.CENTER;pad76(24,32)}
        fun label(text:String,size:Int,color:Int=ice76){
            content.add76(type76(text,size,color,true).apply{gravity=Gravity.CENTER;maxLines=2},m=8)
        }
        val header=row76()
        header.add76(type76("DU  /  INCOMING "+if(video)"VIDEO" else "VOICE",15,mint76,true),0,48,1f)
        header.add76(btn76("?"){notice20("Answer joins by voice. Silence stops the ringtone. Decline ends the invitation.")}.apply{tag="help87";contentDescription="Call controls help"},48,48)
        content.add76(header)
        val photo=if(redacted)null else runCatching {
            val bytes=android.util.Base64.decode(intent.getStringExtra("picture").orEmpty(),0)
            val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,o)
            if(o.outWidth in 1..1024 && o.outHeight in 1..1024)
                BitmapFactory.decodeByteArray(bytes,0,bytes.size) else null
        }.getOrNull()
        if(Glass93.on(this)){
            val side=if(photo==null)68 else 144
            if(resources.configuration.screenHeightDp>=620 || photo!=null)
                content.add76(CallPortrait93.show(this,photo,quiet,video),side,side,m=8)
        }else if(photo!=null)content.add76(ImageView(this).apply{setImageBitmap(photo)},144,144,m=10)
        val alias=Cloud84.saved().optString(peer)
        label(if(redacted)"Incoming DU call" else alias.ifBlank{Cloud84.label(peer)},30)
        if(!redacted && alias.isNotBlank())label(Cloud84.label(peer),17)
        val compared=duSharedPreferences("mail86",0).getString("checked87."+Cloud84.me+"."+peer,"").orEmpty()
        val device=intent.getStringExtra("device92").orEmpty()
        if(!redacted && device.length==182 && device in compared.split(", "))label("✓ Compared device",15,mint76)
        if(redacted)label("Unlock to see caller details",15,hint76)
        if(video)label("Your camera stays off until you enable it",15,hint76)
        fun choice(title:String,color:Int,go:()->Unit){
            content.add76(btn76(title,go).apply{setTextColor(color);background=shape76(0xff122535.toInt(),color,24)},h=62,m=8)
        }
        choice(if(video)"Answer with voice" else "Answer",mint76){
            if(current()){
                startActivity(Intent(this,IslandLanCallActivity::class.java)
                    .putExtra("ring84",key).putExtra("page","answer84")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                closing=true;finish()
            }
        }
        if(!quiet)choice("Silence",ice76){action("quiet89");quiet=true;render()} else label("Silenced",15,hint76)
        choice("Decline",0xffff9999.toInt()){action("decline")}
        choice("Decline and write a reply",sky76){
            val expected=key
            fun reply(){
                if(!isFinishing && !isDestroyed && !locked() && current() && key==expected){
                    action("decline")
                    startActivity(Chat86Activity.direct(this,peer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            if(!locked())reply()
            else if(Build.VERSION.SDK_INT>=26){
                getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this,object:KeyguardManager.KeyguardDismissCallback(){
                    override fun onDismissSucceeded(){reply()}
                })
            }else Toast.makeText(this,"Unlock to reply",Toast.LENGTH_SHORT).show()
        }
        setContentView(ScrollView(this).apply{isFillViewport=true;if(Glass93.on(context))background=Glass93.canvas(context)else setBackgroundColor(0xff061522.toInt());addView(content)})
    }
}
