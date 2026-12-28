package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.telecom.Call
import android.view.*
import android.widget.*

internal fun Context.portrait76(p:Person76,side:Int,photo:Uri?=null):View{
    if(Phone108.option(this,"portraits")==1)return badge76(p,true,side)
    val custom=Data76.get(this,p.phone,"portrait").takeIf{it.startsWith("content://")}?.let{Uri.parse(it)}
    val uri=custom ?:photo
    if(uri==null)return badge76(p,true,side)
    val frame=FrameLayout(this)
    frame.addView(badge76(p,true,side))
    val pic=ImageView(this).apply{
        background=shape76(Color.TRANSPARENT,0,side)
        clipToOutline=true
        scaleType=ImageView.ScaleType.CENTER_CROP
        contentDescription=p.name
    }
    frame.addView(pic)
    java.util.concurrent.ForkJoinPool.commonPool().execute{
        runCatching{
            val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)}
            if(opt.outWidth<1 || opt.outHeight<1)return@runCatching
            while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize.coerceAtLeast(1)>dp76(side)*2)
                opt.inSampleSize=opt.inSampleSize.coerceAtLeast(1)*2
            opt.inJustDecodeBounds=false
            val image=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)}
            pic.post{pic.setImageBitmap(image)}
        }
    }
    return frame
}
internal fun Context.pages76(action:(Int)->Unit):View{
    val items=row76()
    listOf("Controls","Live text","Notes","People").forEachIndexed{i,title->
        items.add76(btn76(title){action(i)}.apply{pad76(1,2);textSize=13f},0,49,1f,2)
    }
    return items
}
class DuRing76:Activity(){
    private val live by lazy{intent.getBooleanExtra("live",false)}
    private val du by lazy{intent.getBooleanExtra("app",false)}
    private var connected=false
    private var muted=false
    private var big=false
    private var origin:Call?=null
    private val update:()->Unit={runOnUiThread{if(live && !du && IslandInCallService.active()!==origin)finish() else display()}}
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if(live && !du){origin=IslandInCallService.active();IslandInCallService.listeners.add(update)}
        display()
    }
    override fun onDestroy(){IslandInCallService.listeners.remove(update);super.onDestroy()}
    override fun onPause(){super.onPause();if(live && du)finish()}
    private fun display(){
        if(isFinishing)return
        val c=origin
        if(live && !du && c==null){finish();return}
        val id=c?.let{IslandPhone78.identity(this,it)}
        val hidden=Call76.locked(this)
        val person=if(hidden)Person76(0,"Private caller","") else if(du)
            Person76(0,IslandAppCallState.displayName.ifBlank{IslandAppCallState.peerHandle},DuDirectory.number(this,IslandAppCallState.peerHandle).orEmpty())
            else Person76(0,id?.name ?:intent.getStringExtra("name") ?:"Amina Kato",id?.number ?:intent.getStringExtra("number") ?:"+256 700 000 000")
        val tint=DuDirectory.colour(IslandPhone67.get(this,"colour",person.phone),mint76)
        val active=if(live)if(du)IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE else c?.state==Call.STATE_ACTIVE else connected
        val root=row76(true)
        root.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(25,47,66),night76,Color.rgb(13,30,43)))
        root.pad76(16,18)
        val scroll=ScrollView(this).apply{isFillViewport=true;addView(root)}
        setContentView(scroll)
        fun line(t:String,s:Int,colour:Int,strong:Boolean=false)=type76(t,s,colour,strong).apply{gravity=Gravity.CENTER}
        val top=row76()
        top.add76(Icon76(this,"down",ice76).apply{contentDescription="Close";tap76{finish()}},46,46)
        top.add76(line(if(live)if(du)"DU  /  APP CALL" else "DU  /  PHONE" else "DU  /  CALL PREVIEW",12,tint,true).apply{letterSpacing=.12f},0,44,1f)
        top.add76(btn76("?"){
            notice20(if(active)"Mute controls your microphone. End finishes the call." else "Answer connects the call. Decline ends the invitation. Silence stops the ringtone.")
        }.apply{contentDescription="Call controls help";background=shape76(0,line76,24)},48,48)
        root.add76(top)
        root.add76(View(this),-1,0,1f)
        val side=if(big)minOf(286,resources.configuration.screenWidthDp-70).coerceAtLeast(120) else 128
        val image=if(du && !hidden && IslandAppCallState.photo!=null)ImageView(this).apply{
            setImageBitmap(IslandAppCallState.photo);scaleType=ImageView.ScaleType.CENTER_CROP;background=shape76(slate76,0,side);clipToOutline=true
        }else portrait76(person,side,if(hidden)null else id?.photo)
        image.tap76{big=!big;display()}
        val surround=row76(true).apply{background=shape76(0x11219d98,0x555cbfb2,side)}
        surround.add76(image,side,side,0f,8)
        root.add76(surround,side+16,side+16,0f,8)
        val title=line(person.name,34,ice76,true)
        title.typeface=when(Data76.get(this,person.phone,"font")){
            "0"->Typeface.create("sans-serif-light",0);"2"->Typeface.DEFAULT_BOLD;else->title.typeface}
        root.add76(title,-1,60)
        root.add76(line(if(du && !hidden)"@"+IslandAppCallState.peerHandle else person.phone,17,hint76),-1,28)
        val state=when{!live && active->"DU voice    ·    02:38";!live->"Incoming DU call";du->IslandAppCallState.stage.name;else->IslandPhone78.state(requireNotNull(c))}
        root.add76(line(state,15,tint,true),-1,50)
        if(active && (du || !live))root.add76(if(!live && muted)line("Microphone muted",17,warm76) else Wave76(this,!live),224,56)
        root.add76(View(this),-1,0,1f)
        if(live && Call76.warn(this))root.add76(line("Video recording  ·  Audio may be interrupted",13,warm76),-1,44)
        if(!live && active)root.add76(pages76{i->
            when(i){0->{muted=!muted;display()};1->info76("Live text preview","Amina   ·   I can hear you.\nYou   ·   I will reply by text.");2->info76("Private notes","In a DU call you can write a private note and preview a summary before sharing.");3->info76("Participants","You\n"+person.name)}
        })
        val actions=row76()
        fun control(t:String,icon:String,colour:Int,key:String,fn:()->Unit){
            val box=row76(true).apply{tag=key;tap76(fn)}
            val orb=row76().apply{gravity=Gravity.CENTER;background=shape76(colour,0,40)}
            orb.add76(Icon76(this,icon,night76),40,40)
            box.add76(orb,68,68)
            box.add76(line(t,15,ice76,true),-1,42)
            actions.add76(box,0,116,1f,5)
        }
        control(if(active)"End" else "Decline","end",0xffff8288.toInt(),"du76_end"){
            if(live && du)IslandAppCallState.end()
            else if(c?.state==Call.STATE_RINGING)c.reject(false,null) else c?.disconnect()
            finish()
        }
        if(!live || c?.state==Call.STATE_RINGING || (du && IslandAppCallState.stage==IslandAppCallState.Stage.RINGING)){
            control(if(active)if(muted)"Unmute" else "Mute" else "Answer",if(active)"mute" else "call",tint,"du76_preview_answer"){
                if(!live){if(connected)muted=!muted else connected=true;display()}
                else if(du){IslandAppCallState.answer();finish()}
                else Call76.answer(this){if(c?.state==Call.STATE_RINGING)c.answer(0);finish()}
            }
        }else control("Controls","more",tint,"du76_controls"){finish()}
        root.add76(actions)
        root.add76(line(if(live)"Tap the portrait to resize" else "Preview only    ·    No call is placed",12,hint76),-1,34)
    }
}
