package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.graphics.*
import android.media.*
import android.media.audiofx.Visualizer
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.*
import android.provider.CalendarContract
import android.text.InputType
import android.view.*
import android.widget.*
import java.io.File
import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.*

private class Bands26(c:Context,val accent:Int):View(c){
    val bars=FloatArray(24)
    val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    fun spectrum(fft:ByteArray){
        for(i in bars.indices){
            val n=fft.size/2-1
            val from=n.toDouble().pow(i/24.0).toInt()
            val to=max(from+1,n.toDouble().pow((i+1)/24.0).toInt())
            var p=0f
            for(j in from until min(to,n))p=max(p,hypot(fft[j*2].toFloat(),fft[j*2+1].toFloat()))
            bars[i]=max(bars[i]*.76f,(ln(1+p)/4.87f).coerceAtMost(1f))
        }
        invalidate()
    }
    override fun onDraw(canvas:Canvas){
        val step=width/24f
        paint.color=accent
        for((i,v) in bars.withIndex())canvas.drawRoundRect(i*step,height*(1-v)-2,(i+.72f)*step,height.toFloat(),3f,3f,paint)
    }
}

internal fun IslandHub26.media26(){
    val box=card("01   Now playing")
    val art=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER;adjustViewBounds=true}
    box.addView(art,-1,dp(152))
    art.visibility=View.GONE
    val title=line(box,"",16,skin.accent)
    val meta=line(box)
    val bar=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{max=1000}
    box.addView(bar,-1,dp(14))
    val status=line(box)
    val manager=a.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    val component=ComponentName(a,IslandNotificationService::class.java)
    var activeController:MediaController?=null
    var index=0
    val r=row(box)
    val prev=key(r,"Previous","prev"){runCatching{activeController?.transportControls?.skipToPrevious()}}
    val play=key(r,"Play","play"){
        activeController?.let{c->runCatching{if(c.playbackState?.state==PlaybackState.STATE_PLAYING)c.transportControls.pause() else c.transportControls.play()}}
    }
    val next=key(r,"Next","next"){runCatching{activeController?.transportControls?.skipToNext()}}
    val source=key(row(box),"Next player","source"){index++}
    if(!IslandAlerts.granted(a))key(row(box),"Notification access","access"){IslandAlerts.access(a)}
    fun time(ms:Long)=String.format(Locale.US,"%d:%02d",ms/60000,ms/1000%60)
    every{
        val sessions=if(IslandAlerts.granted(a))runCatching{manager.getActiveSessions(component)}.getOrDefault(emptyList()) else emptyList()
        val c=sessions.getOrNull(index%max(1,sessions.size))
        activeController=c
        val m=c?.metadata
        val state=c?.playbackState
        val image=m?.description?.iconBitmap
        art.setImageBitmap(image);art.visibility=if(image!=null)View.VISIBLE else View.GONE
        title.text=m?.description?.title ?:if(c!=null)IslandAlerts.appTitle(a,c.packageName) else "No active player"
        meta.text=if(c!=null)(m?.description?.subtitle?.toString().orEmpty()+"   /   "+IslandAlerts.appTitle(a,c.packageName))
            else "Start music in a compatible app and allow notification access."
        val duration=m?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?:0L
        val playing=state?.state==PlaybackState.STATE_PLAYING
        val elapsed=if(playing && state!=null && state.lastPositionUpdateTime>0)((SystemClock.elapsedRealtime()-state.lastPositionUpdateTime)*state.playbackSpeed).toLong() else 0L
        val position=((state?.position ?:0L)+elapsed).coerceAtLeast(0)
        status.text=if(duration>0)time(position)+"   /   "+time(duration) else if(playing)"Playing" else ""
        bar.progress=if(duration>0)(position*1000L/duration).coerceIn(0,1000).toInt() else 0
        val actions=state?.actions ?:0L
        prev.requires953("The active media player must support skipping in this direction.").isEnabled=actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS!=0L
        next.requires953("The active media player must support skipping in this direction.").isEnabled=actions and PlaybackState.ACTION_SKIP_TO_NEXT!=0L
        play.text=if(playing)"Pause" else "Play"
        play.requires953("Connect an active media player to control playback.").isEnabled=c!=null
        source.visibility=if(sessions.size>1)View.VISIBLE else View.GONE
        for(b in listOf(prev,play,next))b.alpha=if(b.isEnabled)1f else .47f
    }
    val bands=card("02   Audio spectrum")
    val view=Bands26(a,skin.accent)
    bands.addView(view,-1,dp(90))
    val hint=line(bands,"Use Android audio access to animate 24 frequency bands during playback. No sound is saved.",13)
    var fx:Visualizer?=null
    val token=epoch
    fun release(){runCatching{fx?.release()};fx=null}
    val keys=row(bands)
    key(keys,"Enable","visual"){
        if(!devices.has(Manifest.permission.RECORD_AUDIO))devices.request(Manifest.permission.RECORD_AUDIO)
        else if(activeController?.playbackState?.state!=PlaybackState.STATE_PLAYING)info("Start music first")
        else{
            release()
            runCatching{
                val v=Visualizer(0);fx=v
                check(v.setCaptureSize(Visualizer.getCaptureSizeRange().last())==Visualizer.SUCCESS)
                check(v.setDataCaptureListener(object:Visualizer.OnDataCaptureListener{
                    override fun onWaveFormDataCapture(v:Visualizer,data:ByteArray,rate:Int){}
                    override fun onFftDataCapture(v:Visualizer,data:ByteArray,rate:Int){
                        val copy=data.copyOf()
                        view.post{if(token==epoch && active && v===fx && view.hasWindowFocus())view.spectrum(copy)}
                    }
                },min(20000,Visualizer.getMaxCaptureRate()),false,true)==Visualizer.SUCCESS)
                check(v.setEnabled(true)==Visualizer.SUCCESS)
                hint.text="Live output   ·   24 bands"
            }.onFailure{release();hint.text="Audio visualisation unavailable on this device or player"}
        }
    }
    key(keys,"Stop","stopVisual"){release();view.bars.fill(0f);view.invalidate();hint.text="Spectrum off"}
    end{release()}
}

internal fun IslandHub26.apps26(){
    val fav=card("01   Favourite apps")
    val favourites=pref.getStringSet("fav26",emptySet()).orEmpty().sortedBy{IslandAlerts.appTitle(a,it)}
    if(favourites.isEmpty())line(fav,"Use the star in the app directory to pin a shortcut here.")
    for(pkg in favourites){
        val name=IslandAlerts.appTitle(a,pkg)
        val r=row(fav)
        val icon=ImageView(a)
        runCatching{icon.setImageDrawable(a.packageManager.getApplicationIcon(pkg))}
        r.addView(icon,LinearLayout.LayoutParams(dp(30),dp(30)))
        key(r,name,"app"+pkg,false,3f){
            val intent=a.packageManager.getLaunchIntentForPackage(pkg)
            if(intent==null)info("App unavailable") else open(intent)
        }
        key(r,"Remove","del"+pkg){pref.edit().putStringSet("fav26",favourites.toSet()-pkg).apply();refresh()}
    }
    key(row(fav),"App directory   /   ★","directory"){open(IslandAlerts.activity(a,1))}
    val quick=card("02   Quick tools")
    key(row(quick),"Calculator","calc"){calculator26()}
    key(row(quick),"Private notes","notes"){notes26()}
    key(row(quick),"New reminder","reminder"){remind26()}
    meeting26(card("03   Calendar"))
}
internal object Maths26{
    fun compute(x:String,y:String,op:String):String{
        val a=BigDecimal(x);val b=BigDecimal(y)
        val result=when(op){
            "+"->a+b
            "−"->a-b
            "×"->a*b
            "÷"->a.divide(b,MathContext.DECIMAL64)
            "%"->(a*b).movePointLeft(2)
            else->error("Unknown operation")
        }
        return result.stripTrailingZeros().toPlainString()
    }
}

internal fun IslandHub26.calculator26(){
    val body=stack()
    fun number(h:String)=EditText(a).apply{
        hint=h;inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED or InputType.TYPE_NUMBER_FLAG_DECIMAL
        filters=arrayOf(android.text.InputFilter.LengthFilter(32))
        body.addView(this)
    }
    val x=number("First amount");val y=number("Second amount")
    val result=line(body,"",19,skin.accent)
    val keys=row(body)
    for(op in listOf("+","−","×","÷","%"))key(keys,op,"op"+op){
        result.text=runCatching{Maths26.compute(x.text.toString(),y.text.toString(),op)}.getOrDefault("Check both amounts")
    }
    key(row(body),"Use result","chain"){if(result.text.toString().toBigDecimalOrNull()!=null){x.setText(result.text);y.setText("")}}
    AlertDialog.Builder(a).setTitle("Calculator").setView(body).setNegativeButton("Close",null).show()
}
internal fun IslandHub26.notes26(){
    val file=File(a.noBackupFilesDir,"island26-note.txt")
    val edit=EditText(a).apply{
        minLines=4;maxLines=10;gravity=Gravity.TOP
        filters=arrayOf(android.text.InputFilter.LengthFilter(12000))
        inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        setText(runCatching{file.readText()}.getOrDefault(""))
    }
    val d=AlertDialog.Builder(a).setTitle("Notes on this phone").setView(edit)
        .setPositiveButton("Save"){_,_->runCatching{file.writeText(edit.text.toString())}.onFailure{info("Unable to save note")}}
        .setNegativeButton("Cancel",null).create()
    d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show()
}
internal fun IslandHub26.remind26(){
    val title=EditText(a).apply{hint="Reminder title"}
    AlertDialog.Builder(a).setTitle("Calendar reminder").setView(title).setNegativeButton("Cancel",null)
        .setPositiveButton("Choose time"){_,_->
            val now=System.currentTimeMillis()+3600000L
            open(Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE,title.text.toString().ifBlank{"Reminder"})
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,now)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,now+1800000L)
                .putExtra(CalendarContract.Events.HAS_ALARM,true))
        }.show()
}

internal object Haptics26{
    val names=listOf("Off","Single","Double","Triple","Custom")
    fun play(c:Context,n:Int){
        if(n==0 || !IslandAlerts.on(c,"touch") || !IslandAlerts.unlocked(c) || ModeFaces.session()!=null)return
        val p=IslandAlerts.prefs(c)
        val length=p.getInt("pulse26",36).coerceIn(16,130)
        val gap=p.getInt("gap26",85).coerceIn(45,260)
        val count=if(n==4)p.getInt("beats26",3).coerceIn(1,5) else n.coerceIn(1,3)
        val times=LongArray(count*2){if(it==0)0L else if(it%2==0)gap.toLong() else length.toLong()}
        val v=c.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?:return
        if(!v.hasVibrator())return
        runCatching{
            if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createWaveform(times,-1))
            else v.vibrate(times,-1)
        }
    }
    fun choose(a:Activity,pkg:String){
        val p=IslandAlerts.prefs(a)
        AlertDialog.Builder(a).setTitle("Haptic   /   "+IslandAlerts.appTitle(a,pkg))
            .setSingleChoiceItems(names.toTypedArray(),p.getInt("tap26."+pkg,0)){d,i->
                p.edit().putInt("tap26."+pkg,i).apply()
                play(a,i);d.dismiss()
            }.show()
    }
}

internal fun IslandHub26.style26(){
    val theme=card("01   Appearance")
    line(theme,"Following "+skin.finish.label+"   /   "+skin.size+"% text",14)
    line(theme,"Hold and drag a page button to reorder the eight panels.",13)
    key(row(theme),"Restore page order","restoreOrder"){pref.edit().remove("order26").apply();refresh()}
    key(row(theme),"Movement and display","appearance"){open(IslandAlerts.activity(a,2))}
    val reverse=pref.getBoolean("reverse26",false)
    key(row(theme),"Headlines   /   "+if(reverse)"Right" else "Left","direction"){
        pref.edit().putBoolean("reverse26",!reverse).apply();refresh()
    }
    key(row(theme),"Pace   /   "+IslandAlerts.paceNames[IslandAlerts.pace(a)],"pace"){
        pref.edit().putInt("speed",(IslandAlerts.pace(a)+1)%3).apply();refresh()
    }
    val touch=card("02   Design a haptic")
    fun dial(label:String,id:String,values:List<Int>,default:Int,unit:String){
        val current=pref.getInt(id,default)
        key(row(touch),label+"   /   "+current+unit,id){
            pref.edit().putInt(id,values[(values.indexOf(current)+1)%values.size]).apply();refresh()
        }
    }
    dial("Beats","beats26",(1..5).toList(),3,"")
    dial("Pulse","pulse26",listOf(16,36,60,90,120),36," ms")
    dial("Gap","gap26",listOf(45,85,130,190,250),85," ms")
    key(row(touch),"Test pattern","pattern"){Haptics26.play(a,4)}
    key(row(touch),"Assign by app","assign"){open(IslandAlerts.activity(a,1))}
    val privacy=card("03   Choices")
    toggle(privacy,"Scene recognition","detect")
    toggle(privacy,"App alert patterns","patterns",false)
    toggle(privacy,"Contact pictures in private inbox","avatars")
    toggle(privacy,"Translate expanded messages","translate",false)
    key(row(privacy),"Notification privacy","privacy"){open(IslandAlerts.activity(a,3))}
    key(row(privacy),"Reset centre settings","reset"){
        val edit=pref.edit()
        for(k in pref.all.keys)if(k.startsWith("cent26.") || k in setOf("order26","speed","reverse26","gap26","pulse26","beats26"))edit.remove(k)
        edit.apply();refresh()
    }
}
