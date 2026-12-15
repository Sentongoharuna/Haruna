package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.SystemClock
import android.view.*
import android.widget.*
import kotlin.math.*
import java.util.Locale
import org.json.JSONArray

internal object StudioLive19 {
    data class Scene(val luma:Int,val hist:String,val band:Boolean,val cast:Pair<Float,Float>,val shadow:Int,val white:Int,val noise:Int,val edge:Int,val block:Int)
    private val latest=java.util.concurrent.ConcurrentHashMap<Cam19,Scene>()
    private val pending=mutableMapOf<Cam19,MutableList<Pair<Long,String>>>()
    private val journal=mutableMapOf<Cam19,MutableList<Pair<Long,String>>>()
    fun scope(p:Cam19)=latest[p]?.let{"Y "+it.luma+"    "+it.hist+"    "+it.shadow+"% dark   "+it.white+"% white"}
    fun tip(p:Cam19)=latest[p]?.let{when{it.luma<55 || it.white>10->8;it.band->16;it.noise>12->18;else->27}}
    fun analyse(b:Bitmap):Scene {
        val w=b.width;val h=b.height;val a=IntArray(w*h)
        b.getPixels(a,0,w,0,0,w,h)
        val bins=IntArray(12);val lines=DoubleArray(h)
        var ySum=0L;var r=0L;var g=0L;var blue=0L;var low=0;var hi=0
        var noise=0L;var edges=0;var smooth=0;var grid=0L;var rest=0L
        for(i in a.indices){
            val rgb=a[i];val red=Color.red(rgb);val green=Color.green(rgb);val bl=Color.blue(rgb)
            val l=(red*77+green*150+bl*29) shr 8
            a[i]=l;bins[l*12/256]++;ySum+=l;val y=i/w;val x=i%w
            lines[y]+=l.toDouble()/w
            if(l<12)low++;if(l>245)hi++
            if(y in h/3..2*h/3 && x in w/3..2*w/3){r+=red;g+=green;blue+=bl}
            if(x>1 && y>0){
                val delta=abs(l-a[i-1]);if(x%8==0)grid+=delta else rest+=delta
                val lap=abs(l+a[i-2]-2*a[i-1])
                if(lap>95)edges++
                if(abs(l-a[i-2])<12 && abs(l-a[i-w])<12){noise+=lap;smooth++}
            }
        }
        var crossings=0;var prev=0;var power=0.0
        for(i in 4 until h-4){
            val wave=lines[i]-(lines[i-4]+lines[i+4])/2
            val sign=if(wave>3)1 else if(wave< -3)-1 else 0
            if(sign!=0){if(sign!=prev)crossings++;prev=sign}
            power+=abs(wave)
        }
        val max=bins.maxOrNull()!!.coerceAtLeast(1)
        val graph=bins.joinToString(""){"▁▂▃▄▅▆▇█"[(sqrt(it.toDouble()/max)*7).roundToInt()].toString()}
        return Scene((ySum/a.size).toInt(),graph,crossings>=8 && power/h>3.5,Pair((g.toFloat()/r.coerceAtLeast(1)).coerceIn(.55f,1.8f),(g.toFloat()/blue.coerceAtLeast(1)).coerceIn(.55f,1.8f)),low*100/a.size,hi*100/a.size,(noise/smooth.coerceAtLeast(1)).toInt(),edges*1000/a.size,((grid*8-rest*8/7)/a.size).toInt())
    }
    fun time(ms:Long)=String.format(Locale.US,"%02d:%02d.%01d",ms/60000,ms/1000%60,ms/100%10)
    fun begin(p:Cam19){pending[p]=mutableListOf()}
    fun add(c:Context,p:Cam19,ms:Long,msg:String){
        if(Studio19.on(c,p,32))pending[p]?.let{if(it.size<2000)it.add(ms to msg)}
        if(Studio19.on(c,p,9)){
            val items=journal.getOrPut(p){mutableListOf()};items.add(ms to msg);if(items.size>80)items.removeAt(0)
        }
    }
    fun finish(c:Context,p:Cam19,u:Uri?,ms:Long){
        add(c,p,ms,if(u!=null)"Take saved" else "Save failed")
        val data=pending.remove(p)
        if(u!=null && !data.isNullOrEmpty())save(c,u,data)
    }
    private fun logs(c:Context)=c.duSharedPreferences("studio19.qc",Context.MODE_PRIVATE)
    fun save(c:Context,u:Uri,rows:List<Pair<Long,String>>){
        val arr=JSONArray();rows.take(3000).forEach{arr.put(JSONArray().put(it.first).put(it.second))}
        logs(c).edit().putString(u.toString(),arr.toString()).apply()
    }
    fun events(c:Context,p:Cam19,u:Uri?):List<Pair<Long,String>>{
        if(u==null)return journal[p]?.toList().orEmpty()
        val arr=JSONArray(logs(c).getString(u.toString(),"[]"))
        return List(arr.length()){i->arr.getJSONArray(i).let{it.getLong(0) to it.getString(1)}}
    }
    fun frame(p:Cam19,s:Scene){latest[p]=s}
    fun scene(p:Cam19)=latest[p]
    @Volatile var linked=false
    @Volatile var cue=""
    @Volatile var expiry=0L
    private var sent=0L;private var last=0L
    fun dashboard(c:Context,p:Cam19,items:List<DevelopUgandaQueuedDelivery>,now:Long):List<String>{
        if(!Studio19.on(c,p,11))return emptyList()
        val bytes=items.sumOf{it.bytesSent}
        val rate=if(last>0 && now>last)(bytes-sent).coerceAtLeast(0)/(now-last) else 0L
        last=now;sent=bytes
        return listOfNotNull(if(linked)"Remote camera connected" else null,if(now<expiry)cue else null,if(items.isNotEmpty())"Upload  "+rate+" kB/s" else null,Studio19.get(c,p,"director").take(80).ifBlank{null})
    }
}
internal class StudioOverlay19(val a:Activity,val p:Cam19,val feed:IslandFeed,val host:FrameLayout){
    private fun on(i:Int)=Studio19.on(a,p,i)
    private fun get(s:String,d:String="")=Studio19.get(a,p,s,d)
    private val script=TextView(a)
    private val ghost=ImageView(a)
    private var talking=false
    private var runAt=0L
    private var index=0
    private fun loadScript()=get("script"+get("lang","English")).split(Regex("\\s+")).filter{it.isNotBlank()}
    private var words=loadScript()
    private var voice=get("pace").startsWith("Follow")
    private var interval=60000/(get("wpm").toIntOrNull() ?:120).coerceIn(35,320)
    private var remote=get("remote")=="On"
    private var attached=false
    private var base=-1;private var count=0
    private var last:StudioLive19.Scene?=null
    private var lastAlert:String?=null
    private var lastCue=0L
    private var lastGap=0L
    private var drift=false
    private var band=0
    private var preview:VideoView?=null
    private val info=TextView(a).apply{setTextColor(0xffa1f7de.toInt());textSize=13f;gravity=Gravity.CENTER;visibility=View.GONE}
    var pinned=""
    fun pin(i:Int)=if(on(6))get("pin"+i,listOf("Status","Zoom","Battery")[i]) else ""
    fun size()=if(!on(6))0 else when(get("width")){"Small"->-28;"Large"->36;else->0}
    private fun draw(){
        script.text=(if(talking)"" else "▶   ")+words.drop(index).take(13).joinToString(" ")
    }
    fun remote(event:KeyEvent):Boolean{
        if(!attached || !remote || script.parent==null || event.keyCode !in listOf(KeyEvent.KEYCODE_VOLUME_UP,KeyEvent.KEYCODE_VOLUME_DOWN))return false
        if(event.action==KeyEvent.ACTION_DOWN && event.repeatCount==0){
            if(event.keyCode==KeyEvent.KEYCODE_VOLUME_UP)script.performClick() else {index=max(0,index-10);draw()}
        };return true
    }
    fun mount(){
        if(attached)return
        attached=true
        val updated=loadScript()
        if(words!=updated){index=0;talking=false;words=updated}
        voice=get("pace").startsWith("Follow")
        interval=60000/(get("wpm").toIntOrNull() ?:120).coerceIn(35,320)
        remote=get("remote")=="On"
        if(on(30) && words.isNotEmpty()){
            script.apply{setTextColor(Color.WHITE);setBackgroundColor(0x55000000);gravity=Gravity.CENTER;textSize=20f;maxLines=4;setOnClickListener{talking=!talking;draw()};tag="studio19_script"}
            val g=when(get("pos")){"Centre"->Gravity.CENTER;"Bottom"->Gravity.BOTTOM;else->Gravity.TOP}
            host.addView(script,FrameLayout.LayoutParams(-1,-2,g).apply{setMargins(a.px15(48),a.px15(112),a.px15(48),a.px15(190))})
            draw()
        }
        val path=get("reference")
        if(on(25) && path.isNotBlank()){
            ghost.alpha=.32f;ghost.scaleType=ImageView.ScaleType.FIT_CENTER
            host.addView(ghost,0,FrameLayout.LayoutParams(-1,-1))
            Studio19.io.execute{
                val b=runCatching{StudioMedia19.photo(a,Uri.parse(path),960)}.getOrNull()
                a.runOnUiThread{if(attached){ghost.setImageBitmap(b);ghost.bringToFront();script.bringToFront()}}
            }
        }
    }
    fun clear(){attached=false;host.removeView(script);host.removeView(ghost);stop()}
    fun stop(){preview?.stopPlayback();preview?.let{(it.parent as? ViewGroup)?.removeView(it)};preview=null;info.visibility=View.GONE}
    fun panel(column:LinearLayout){column.addView(info,2,LinearLayout.LayoutParams(-1,-2))}
    fun history(){
        if(!on(9))return
        stop();info.visibility=View.VISIBLE
        info.text=StudioLive19.events(a,p,null).takeLast(7).joinToString("\n"){StudioLive19.time(it.first)+"  "+it.second}.ifBlank{"No events in this session"}
    }
    fun replay(col:LinearLayout){
        if(feed.recording || !on(10))return
        if(preview!=null){stop();return}
        val uri=VideoReport.lastUri(a,p) ?:return
        val player=VideoView(a);preview=player;col.addView(player,2,LinearLayout.LayoutParams(-1,a.px15(150)))
        player.setOnPreparedListener{it.setVolume(0f,0f);it.seekTo(max(0,it.duration-(get("replay","5").toIntOrNull() ?:5)*1000));it.start()}
        player.setOnCompletionListener{stop()};player.setOnErrorListener{_,_,_->stop();true};player.setVideoURI(uri)
    }
    fun guide():String?{
        val s=last ?:return null
        val lines=mutableListOf<String>()
        if(on(11) && SystemClock.elapsedRealtime()<StudioLive19.expiry)lines+="Director • "+StudioLive19.cue
        if(on(8))lines+=s.hist+"   "+when{ s.luma<55->"Dark • try EV +";s.white>8->"Highlights • try EV −";else->"Y "+s.luma}
        if(on(16) && band>1)lines+="Possible banding • try "+if(get("mains")=="60 Hz")"1/60 or 1/120" else "1/50 or 1/100"
        if(on(27))lines+=when{ s.luma<55->"Use the main lens and add light";Studio19.profile(a,p) in 1..2->"Keep the lens level • step back for verticals";p.ordinal==4->"Frame at eye height • leave headroom";else->"Keep the horizon level • try the upper third"}
        if(on(25))lines+=get("pose")
        return lines.joinToString("\n").ifBlank{null}
    }
    fun tick(now:Long,hot:Boolean,low:Boolean,warning:String?,focus:String):String?{
        if(talking && now>=runAt && (!voice || (feed.level ?:0.0)>.025 && now-feed.peakAt<600)){
            runAt=now+interval;index++
            if(index>=words.size){index=0;talking=false}
            draw()
        }
        val sample=StudioLive19.scene(p)
        if(sample!=null && last!==sample){
            last=sample
            if(base<0 || !feed.recording)base=sample.luma
            count=if(abs(base-sample.luma)> (get("drift").toIntOrNull() ?:24))count+1 else 0
            drift=count>=3
            band=if(sample.band)band+1 else 0
        }
        val alert=when{
            hot->"Heat • cool down"
            low->"Low storage"
            warning!=null->warning
            focus in listOf("AF missed","AF soft")->"Focus soft"
            on(14) && drift->"Light drift • check EV"
            on(16) && band>=3->"Possible LED banding"
            else->null
        }
        if(alert!=lastAlert && alert!=null)StudioLive19.add(a,p,if(feed.recording)feed.elapsed() else 0,alert)
        lastAlert=alert
        val gaps=feed.gaps ?:0L
        if(feed.recording && gaps>lastGap)StudioLive19.add(a,p,feed.elapsed(),"Frame gap estimate")
        lastGap=gaps
        if(feed.recording && preview!=null)stop()
        if(lastCue!=StudioLive19.expiry && on(11) && p==Cam19.MAIN && now<StudioLive19.expiry && !hot && !low){
            lastCue=StudioLive19.expiry
            return "Director • "+StudioLive19.cue
        }
        return if(on(7))alert else warning
    }
}
