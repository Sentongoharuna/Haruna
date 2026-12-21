package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.media.*
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.*
import android.widget.*
import org.json.JSONArray
import java.util.Locale

/** The queue contains only files explicitly selected through the system audio picker. */
internal object IslandMusic21 {
    val skins=listOf("Match camera","Ocean","Copper","Orchid","Graphite","Pearl")
    val widths=listOf(235,160,190,280,325,380,440,520)
    val heights=listOf(50,36,42,58,68,80)
    val expanded=listOf(384,260,300,340,430,500,610)
    val corners=listOf(32,8,16,23,44)
    private val finishes=listOf(InterfaceSkin.Finish.GRAPHITE,InterfaceSkin.Finish.PLAN,InterfaceSkin.Finish.COPPER,
        InterfaceSkin.Finish.NIGHT,InterfaceSkin.Finish.GRAPHITE,InterfaceSkin.Finish.PEARL)
    fun idx(c:Context,key:String,list:List<*>)=WorkflowSetup.prefs(c).getInt("is15."+key,0).coerceIn(list.indices)
    fun dim(c:Context,key:String,list:List<Int>)=list[idx(c,key,list)]
    fun next(c:Context,key:String,list:List<*>,step:Int=1){
        val i=idx(c,key,list)
        WorkflowSetup.prefs(c).edit().putInt("is15."+key,(i+step+list.size)%list.size).apply()
    }
    fun skin(c:Context):InterfaceSkin{
        val i=idx(c,"skin21",skins)
        val base=InterfaceSkin.active(c)
        return if(i==0)base else base.copy().apply{pick(finishes[i])}
    }
    fun queue(c:Context):List<Uri>{
        val raw=WorkflowSetup.prefs(c).getString("is15.queue21","[]")
        return runCatching{val arr=JSONArray(raw);(0 until arr.length()).map{Uri.parse(arr.getString(it))}}.getOrDefault(emptyList())
    }
    fun replace(c:Context,uris:List<Uri>){
        val old=queue(c)
        val next=uris.distinct()
        val p=WorkflowSetup.prefs(c)
        p.edit().putString("is15.queue21",JSONArray(next.map{it.toString()}).toString()).remove("music21.index").apply()
        for(uri in old-next.toSet())runCatching{c.contentResolver.releasePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
    }
    fun pick(a:Activity){
        val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{
            addCategory(Intent.CATEGORY_OPENABLE);type="audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        runCatching{a.startActivityForResult(i,2107)}.onFailure{Toast.makeText(a,"No audio picker installed",Toast.LENGTH_SHORT).show()}
    }
    fun result(a:Activity,d:Intent){
        val files=mutableListOf<Uri>()
        d.data?.let{files.add(it)}
        d.clipData?.let{clip->for(i in 0 until clip.itemCount)clip.getItemAt(i).uri?.let{files.add(it)}}
        val selected=files.distinct().filter{it.scheme=="content"}
        if(selected.isEmpty())return
        for(u in selected)runCatching{a.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
        replace(a,selected)
    }
    fun controls(a:Activity,body:LinearLayout,pick:()->Unit,redraw:()->Unit){
        val p=WorkflowSetup.prefs(a)
        fun button(text:String,id:String,f:()->Unit){body.addView(WorkflowSetup.button(a,text,"music21_"+id,f))}
        fun cycle(label:String,key:String,list:List<*>){
            button(label+"    /    "+list[idx(a,key,list)]+"   ▾",key){next(a,key,list);redraw()}
        }
        body.addView(WorkflowSetup.title(a,"Floating Island    /    Music and size"))
        val files=queue(a)
        button(if(a !is CameraIslandActivity)"Open floating player settings" else if(files.isEmpty())"Choose music on this phone" else "Replace queue    /    "+files.size+" tracks","pick",pick)
        if(files.isNotEmpty())button("Clear selected music","clear"){replace(a,emptyList());redraw()}
        cycle("Player skin","skin21",skins)
        cycle("Closed width · dp","width21",widths)
        cycle("Open width · dp","open21",expanded)
        cycle("Height · dp","height21",heights)
        cycle("Corner radius · dp","radius21",corners)
        cycle("Playback","repeat21",listOf("Play through","Repeat queue","Repeat track","Shuffle"))
        for((k,label)in listOf("player21" to "Show music player","time21" to "Track progress","name21" to "Song title in compact bar")){
            WorkflowSetup.toggle(a,body,label,"music21_"+k,{p.getBoolean("is15."+k,true)}){v->p.edit().putBoolean("is15."+k,v).apply()}
        }
        body.addView(WorkflowSetup.title(a,"Choose one or more audio files. Allow display over other apps, start the Island and tap its header to play. Music pauses when the camera opens."))
    }
}

@Suppress("DEPRECATION")
internal class IslandPlayer21(private val c:Context,private val promote:(Boolean)->Unit,private val changed:()->Unit) {
    private val manager=c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val prefs=WorkflowSetup.prefs(c)
    private val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus=AudioManager.OnAudioFocusChangeListener{change->
        if(change<0)pause()
    }
    private val request=if(Build.VERSION.SDK_INT>=26)AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attrs).setOnAudioFocusChangeListener(focus).build() else null
    private var held=false
    private var player:MediaPlayer?=null
    private var visualizer:android.media.audiofx.Visualizer?=null
    @Volatile var levels:IntArray?=null
        private set
    private var prepared=false
    private var waiting=false
    private var current:Uri?=null
    private var session:MediaSession?=null
    private var files=IslandMusic21.queue(c)
    private var index=prefs.getInt("music21.index",0).coerceIn(0,files.lastIndex.coerceAtLeast(0))
    private var title=""
    var error=""
        private set
    val playing get()=prepared && runCatching{player?.isPlaying==true}.getOrDefault(false)
    val loading get()=waiting
    val position get()=if(prepared)runCatching{player?.currentPosition ?:0}.getOrDefault(0) else 0
    val duration get()=if(prepared)runCatching{player?.duration ?:0}.getOrDefault(0).coerceAtLeast(0) else 0
    val heading get()=when{
        error!=""->error
        files.isEmpty()->"Choose phone music"
        title.isBlank()->"Track "+(index+1)+" of "+files.size
        else->(index+1).toString()+" / "+files.size+"   "+title
    }
    private fun time(ms:Int)=String.format(Locale.US,"%d:%02d",ms/60000,ms/1000%60)
    fun clock()=time(position)+"  /  "+time(duration)
    fun sync(){
        val new=IslandMusic21.queue(c)
        if(new!=files || !prefs.getBoolean("is15.player21",true)){
            release();files=new;index=0;title="";error=""
        }
    }
    fun seek(ms:Int){
        if(prepared){runCatching{player?.seekTo(ms.coerceIn(0,duration))};publish()}
    }
    private fun publish(){
        val state=if(playing)PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        session?.setPlaybackState(PlaybackState.Builder().setState(state,position.toLong(),if(playing)1f else 0f)
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_STOP).build())
    }
    private fun active(){
        if(session==null)session=MediaSession(c,"DU music").apply{
            setCallback(object:MediaSession.Callback(){
                override fun onPause()=pause()
                override fun onPlay(){play()}
                override fun onSeekTo(pos:Long)=seek(pos.toInt())
                override fun onSkipToPrevious()=move(-1)
                override fun onSkipToNext()=move(1)
                override fun onStop(){pause();seek(0)}
            })
        }
        session?.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title)
            .putLong(MediaMetadata.METADATA_KEY_DURATION,duration.toLong()).build())
        session?.isActive=true;publish()
    }
    private fun abandon(){
        if(held){
            held=false
            if(Build.VERSION.SDK_INT>=26 && request!=null)manager.abandonAudioFocusRequest(request) else manager.abandonAudioFocus(focus)
        }
        promote(false)
    }
    private fun fail(message:String){release();error=message;changed()}
    fun pause(){
        waiting=false
        if(playing)runCatching{player?.pause()}
        publish();abandon();changed()
    }
    fun release(){
        waiting=false;prepared=false;current=null
        runCatching{visualizer?.enabled=false;visualizer?.release()};visualizer=null;levels=null
        player?.release();player=null;session?.release();session=null
        abandon()
    }
    fun move(step:Int){
        if(files.isEmpty())return
        val playNow=playing || waiting
        index=(index+step+files.size)%files.size
        prefs.edit().putInt("music21.index",index).apply()
        load(playNow)
    }
    private fun complete(){
        when(prefs.getInt("is15.repeat21",0)){
            1->{index=(index+1)%files.size}
            2->Unit
            3->if(files.size>1)index=(index+(1 until files.size).random())%files.size
            else->if(index==files.lastIndex){pause();seek(0);return}else index++
        }
        prefs.edit().putInt("music21.index",index).apply();load(true)
    }
    private fun load(start:Boolean){
        if(files.isEmpty())return
        release();error="";title="";waiting=start
        val uri=files[index];current=uri
        val mp=MediaPlayer();player=mp
        mp.setAudioAttributes(attrs)
        mp.setOnPreparedListener{
            if(player===it){prepared=true;attachVisualizer(it);if(waiting)play() else changed()}
        }
        mp.setOnCompletionListener{if(player===it && files.isNotEmpty())complete()}
        mp.setOnErrorListener{bad,_,_->if(player===bad)fail("Cannot read this track. Choose music again.");true}
        // Resolve cloud document names and open descriptors away from the camera UI.
        Studio19.io.execute{
            val name=runCatching{c.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{
                if(it.moveToFirst())it.getString(0) else null
            }}.getOrNull() ?: uri.lastPathSegment.orEmpty().substringAfterLast("/")
            val file=runCatching{c.contentResolver.openAssetFileDescriptor(uri,"r")}.getOrNull()
            android.os.Handler(c.mainLooper).post{
                file.use{fd->
                    if(player===mp){
                        title=name
                        if(fd==null)fail("Music unavailable. Choose that file again.")
                        else runCatching{mp.setDataSource(fd);mp.prepareAsync()}.onFailure{fail("Unsupported audio file")}
                    }
                }
            }
        }
        changed()
    }
    private fun attachVisualizer(mp:MediaPlayer){
        if(c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return
        runCatching{
            val visual=android.media.audiofx.Visualizer(mp.audioSessionId)
            val size=android.media.audiofx.Visualizer.getCaptureSizeRange()[0].coerceAtLeast(128)
            visual.captureSize=size
            visual.setDataCaptureListener(object:android.media.audiofx.Visualizer.OnDataCaptureListener{
                override fun onWaveFormDataCapture(v:android.media.audiofx.Visualizer?,wave:ByteArray?,rate:Int){
                    if(wave==null || player!==mp)return
                    levels=IntArray(12){index->
                        val start=index*wave.size/12
                        val end=(index+1)*wave.size/12
                        var peak=0
                        for(i in start until end)peak=maxOf(peak,kotlin.math.abs((wave[i].toInt() and 255)-128))
                        (peak*8/128).coerceIn(0,7)
                    }
                }
                override fun onFftDataCapture(v:android.media.audiofx.Visualizer?,fft:ByteArray?,rate:Int){}
            },android.media.audiofx.Visualizer.getMaxCaptureRate()/3,true,false)
            visual.enabled=true
            visualizer=visual
        }.onFailure{levels=null}
    }
    fun play(){
        if(files.isEmpty() || LiveIsland.inViewfinder() || ModeFaces.session()!=null){waiting=false;changed();return}
        if(player==null || files[index]!=current){load(true);return}
        if(!prepared){waiting=true;return}
        waiting=false
        runCatching{
            promote(true)
            held=(if(Build.VERSION.SDK_INT>=26 && request!=null)manager.requestAudioFocus(request)
                else manager.requestAudioFocus(focus,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN))==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if(!held){fail("Audio in use. Tap play again.");return}
            player?.start();active();changed()
        }.onFailure{fail("Playback unavailable")}
    }
}
