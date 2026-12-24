package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.location.*
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.OpenableColumns
import android.text.format.Formatter
import android.view.*
import android.widget.*
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.*
import java.util.Locale
import java.util.zip.ZipFile

/** Only explicitly selected documents or a user-confirmed capture leave the phone. */
internal class Share86(private val a:Activity,private val target:()->String={"call"},private val send:(JSONObject,File)->Unit){
    private val main=Handler(Looper.getMainLooper())
    private var destination:File?=null
    private var temporary11:File?=null
    private var previewGeneration=0
    fun cancelSave11(){temporary11?.delete();temporary11=null;destination=null}
    private fun editCopy11(f:File){
        val room=target()
        val generation=++previewGeneration
        tell("Preparing waveform on this phone")
        Mail86.async{
            val peaks=runCatching{Note11.peaks(f)}.getOrNull()
            Mail86.ui{
                if(room!=target()||a.isFinishing||a.isDestroyed||generation!=previewGeneration)return@ui
                if(peaks==null){tell("Choose a DU AAC note up to five minutes long");return@ui}
                runCatching{
                    recording=VoiceCut09.editor(a,f,peaks,{},true){out->
                        if(out!=f)temporary11=out
                        destination=out
                        runCatching{a.startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
                            .addCategory(Intent.CATEGORY_OPENABLE).setType("audio/mp4")
                            .putExtra(Intent.EXTRA_TITLE,"Edited voice note.m4a"),8602)}
                            .onFailure{cancelSave11();tell("No file picker available")}
                    }
                }.onFailure{tell("Cannot open this recording")}
            }
        }
    }
    private var recorder:MediaRecorder?=null
    private var note:File?=null
    private var player:MediaPlayer?=null
    private var recording:AlertDialog?=null
    private var locationUpdate:LocationListener?=null
    private fun tell(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun format(n:Long)=Formatter.formatFileSize(a,n)
    fun describe(j:JSONObject)=(if(Mail86.local(j).exists())"Open" else "Download")+"   ·   "+format(j.optLong("size"))
    private var picked91=""
    fun pick(kind:String){
        picked91=target()
        val i=Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        if(kind=="media")i.putExtra(Intent.EXTRA_MIME_TYPES,arrayOf("image/*","video/*"))
        runCatching{a.startActivityForResult(i,8601)}.onFailure{tell("Open Files and select a document")}
    }
    fun result(req:Int,i:Intent?){
        val u=i?.data?:run{if(req==8602)cancelSave11();return}
        if(req==8601){if(picked91==target() && picked91.isNotEmpty())confirm(u) else tell("Conversation changed. Choose the file again.")}
        if(req==8602){
            val original=destination?:return
            val cleanup=temporary11;temporary11=null
            destination=null
            Mail86.async{
                val ok=runCatching{a.contentResolver.openOutputStream(u,"w")!!.use{out->original.inputStream().use{it.copyTo(out)}}}.isSuccess
                cleanup?.delete()
                Mail86.ui{tell(if(ok)"Copy saved" else "Unable to save copy")}
            }
        }
    }
    fun confirm(uri:Uri){
        val expected=target()
        if(uri.scheme!="content"){tell("Select an item from Files");return}
        val name=runCatching{a.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->
            if(c.moveToFirst())c.getString(0)else null}}.getOrNull()?.substringAfterLast('/')?.take(140)?:"Shared file"
        val mime=runCatching{a.contentResolver.getType(uri)}.getOrNull()?:"application/octet-stream"
        AlertDialog.Builder(a).setTitle("Send original?").setMessage(name+"\n\nThe original includes its metadata. Up to 256 MiB per file. Cloud downloads expire after 30 days.")
            .setNegativeButton("Cancel",null).setPositiveButton("Send"){_,_->
                val owner=Cloud84.me
                Mail86.async{
                    val tmp=File.createTempFile("send86-",".tmp",a.cacheDir)
                    val result=runCatching{
                        a.contentResolver.openInputStream(uri)!!.use{input->tmp.outputStream().use{out->
                            val buf=ByteArray(65536);var size=0L
                            while(true){val got=input.read(buf);if(got<0)break;size+=got
                                require(size<=268435456L);out.write(buf,0,got)}
                            require(size>0)
                        }}
                    }
                    Mail86.ui{
                        if(result.isSuccess&&owner==Cloud84.me&&expected.isNotEmpty()&&expected==target()&&!a.isDestroyed&&!a.isFinishing)
                            send(JSONObject().put("text",name).put("mime",mime.take(100)),tmp)
                        else{tmp.delete();tell("Unable to attach. Check file size and access.")}
                    }
                }
            }.show()
    }
    fun permission(req:Int,ok:Boolean){
        if(!ok){tell("Permission declined");return}
        if(req==8603)record()
        if(req==8604)location()
    }
    fun stop(){
        previewGeneration++
        runCatching{player?.release()};player=null
        runCatching{recorder?.release()};recorder=null
        locationUpdate?.let{runCatching{a.getSystemService(LocationManager::class.java).removeUpdates(it)}}
        locationUpdate=null
        recording?.dismiss();recording=null
        note?.delete();note=null;main.removeCallbacksAndMessages(null)
    }
    fun record(){
        if(IslandAppCallState.current84()?.active()==true||IslandInCallService.active()!=null){tell("Finish the call before recording a voice note");return}
        if(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),8603);return
        }
        stop()
        runCatching{
            val tmp=File.createTempFile("send86-",".m4a",a.cacheDir);note=tmp
            @Suppress("DEPRECATION") val m=if(Build.VERSION.SDK_INT>=31)MediaRecorder(a) else MediaRecorder()
            recorder=m
            m.setAudioSource(MediaRecorder.AudioSource.MIC);m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);m.setAudioSamplingRate(24000);m.setAudioEncodingBitRate(48000)
            m.setOutputFile(tmp.path);m.prepare();m.start()
            val samples=mutableListOf<Int>()
            val expected=target()
            val start=SystemClock.elapsedRealtime()
            var pausedAt=0L
            var rested=0L
            val dialog=AlertDialog.Builder(a).setTitle("Voice note").setMessage("Recording…")
                .setNeutralButton("Pause",null).setNegativeButton("Discard"){_,_->stop()}.setOnCancelListener{stop()}.setPositiveButton("Stop",null).show()
            recording=dialog
            val pauseButton=dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
            pauseButton.setOnClickListener{
                if(recorder===m)runCatching{
                    if(pausedAt==0L){
                        m.pause();pausedAt=SystemClock.elapsedRealtime();pauseButton.text="Resume"
                    }else{
                        m.resume();rested+=SystemClock.elapsedRealtime()-pausedAt;pausedAt=0L;pauseButton.text="Pause"
                    }
                }.onFailure{tell("Pause unavailable on this recorder")}
            }
            fun finish(){
                if(recorder!==m)return
                val ok=runCatching{m.stop()}.isSuccess
                m.release();recorder=null;main.removeCallbacksAndMessages(null);recording=null;dialog.dismiss()
                if(!ok){stop();tell("Record for a little longer");return}
                if(Glass93.on(a)){
                    recording=runCatching{VoiceCut09.editor(a,tmp,samples,::stop){out->
                        if(expected!=target() || note!=tmp){out.delete();stop();tell("Conversation changed. Nothing sent.")}
                        else{
                            if(out==tmp)note=null
                            stop()
                            send(JSONObject().put("mime","audio/mp4").put("text","Voice note.m4a"),out)
                        }
                    }}.getOrNull()
                    if(recording!=null)return
                }
                recording=AlertDialog.Builder(a).setTitle("Send this voice note?").setMessage(format(tmp.length()))
                    .setNeutralButton("Play",null).setNegativeButton("Discard"){_,_->stop()}.setOnCancelListener{stop()}
                    .setPositiveButton("Send"){_,_->note=null;stop();send(JSONObject().put("mime","audio/mp4").put("text","Voice note.m4a"),tmp)}.show()
                recording?.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener{play(tmp)}
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{finish()}
            main.post(object:Runnable{override fun run(){
                if(recorder!==m)return
                val sec=((if(pausedAt==0L)SystemClock.elapsedRealtime() else pausedAt)-start-rested)/1000
                dialog.setMessage((if(pausedAt==0L)"Recording" else "Paused")+"   •   "+sec+" / 120 seconds")
                if(pausedAt==0L && Glass93.on(a))samples+=runCatching{m.maxAmplitude}.getOrDefault(0)
                if(sec>=120)finish()else main.postDelayed(this,if(Glass93.on(a))100 else 400)
            }})
        }.onFailure{stop();tell("Microphone unavailable")}
    }
    fun location(){
        if(a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            a.requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION),8604);return
        }
        val lm=a.getSystemService(LocationManager::class.java)
        val receiver=object:LocationListener{
            override fun onLocationChanged(l:Location){
                if(locationUpdate!==this)return
                lm.removeUpdates(this);locationUpdate=null
                val pos=String.format(Locale.US,"%.3f,%.3f",l.latitude,l.longitude)
                AlertDialog.Builder(a).setTitle("Share approximate location?").setMessage(pos+"   •   accuracy about "+l.accuracy.toInt()+" m")
                    .setPositiveButton("Share once"){_,_->(a as? Chat86Activity)?.sendText("Approximate location\nhttps://maps.google.com/?q="+pos)}
                    .setNegativeButton("Cancel",null).show()
            }
            @Deprecated("Legacy Android")override fun onStatusChanged(p:String?,s:Int,b:Bundle?){}
            override fun onProviderEnabled(s:String){}
            override fun onProviderDisabled(s:String){}
        }
        runCatching{
            require(lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
            locationUpdate=receiver
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,0L,0f,receiver,Looper.getMainLooper())
            tell("Getting one approximate location…")
            main.postDelayed({if(locationUpdate===receiver){lm.removeUpdates(receiver);locationUpdate=null;tell("No location fix. Nothing sent.")}},18000)
        }.onFailure{locationUpdate=null;tell("Enable location services first")}
    }
    private fun play(file:File,speed:Float=1f){
        runCatching{
            player?.release()
            val p=MediaPlayer();player=p;p.setDataSource(file.path);p.setOnCompletionListener{it.release();if(player===it)player=null};p.prepare();p.start();p.playbackParams=p.playbackParams.setSpeed(speed)
        }.onFailure{player?.release();player=null;tell("Audio playback unavailable")}
    }
    fun preview(j:JSONObject){
        if(!Mail86.local(j).exists())tell("Downloading encrypted file…")
        Mail86.fetch(j){f->if(!a.isDestroyed&&!a.isFinishing)show(j,f)}
    }
    private fun office(f:File):String{
        val out=StringBuilder()
        ZipFile(f).use{z->
            val parts=z.entries().asSequence().filter{it.name in listOf("word/document.xml","xl/sharedStrings.xml","xl/worksheets/sheet1.xml")||it.name.matches(Regex("ppt/slides/slide[1-9][0-9]?.xml"))}.take(10)
            for(entry in parts){
                if(entry.size !in 1..2097152)continue
                z.getInputStream(entry).use{stream->
                    val xp=android.util.Xml.newPullParser()
                    xp.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);xp.setInput(stream,null)
                    while(xp.next()!=XmlPullParser.END_DOCUMENT&&out.length<5000){
                        if(xp.eventType==XmlPullParser.TEXT&&!xp.text.isNullOrBlank())out.append(xp.text.take(5000)).append(" ")
                        if(xp.eventType==XmlPullParser.END_TAG&&xp.name in listOf("p","row","si"))out.append('\n')
                    }
                }
            }
        }
        return out.toString().take(5000)
    }
    internal fun previewView(j:JSONObject,f:File):View{
        val mime=j.str("mime")
        val ext=j.str("text").substringAfterLast('.',"").lowercase()
        val fallback="Save a copy and open it in a compatible app."
        return runCatching<View>{
            when{
                mime=="application/pdf"||ext=="pdf"->{
                    val picture=ImageView(a);picture.adjustViewBounds=true
                    val marker="pdf87."+Cloud84.me+"."+j.str("file")
                    val layout=a.row76(true);var index=Pulse87.prefs(a).getInt(marker,0)
                    val counter=a.type76("",13,mint76).apply{gravity=Gravity.CENTER}
                    fun page(){
                        PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY)).use{renderer->
                            index=index.coerceIn(0,renderer.pageCount-1)
                            Pulse87.prefs(a).edit().putInt(marker,index).apply()
                            renderer.openPage(index).use{pg->
                                val scale=1300.0/maxOf(pg.width,pg.height)
                                val img=Bitmap.createBitmap((pg.width*scale).toInt().coerceAtLeast(1),(pg.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
                                img.eraseColor(Color.WHITE);pg.render(img,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                picture.setImageBitmap(img);counter.text="Page "+(index+1)+" of "+renderer.pageCount
                            }
                        }
                    }
                    page()
                    val bar=a.row76()
                    bar.add76(a.btn76("Previous"){index--;runCatching{page()}},0,46,1f);bar.add76(counter,0,46,1f)
                    bar.add76(a.btn76("Next"){index++;runCatching{page()}},0,46,1f)
                    layout.add76(bar);layout.add76(picture,h=315);layout
                }
                mime.startsWith("image/")->{
                    val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    BitmapFactory.decodeFile(f.path,opt);opt.inJustDecodeBounds=false
                    while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>1600)opt.inSampleSize*=2
                    ImageView(a).apply{adjustViewBounds=true;maxHeight=a.dp76(390);setImageBitmap(requireNotNull(BitmapFactory.decodeFile(f.path,opt)))}
                }
                mime.startsWith("video/")->VideoView(a).apply{setVideoPath(f.path);setMediaController(MediaController(a));setOnPreparedListener{it.seekTo(10)};setOnClickListener{if(isPlaying)pause() else start()}}
                mime.startsWith("audio/")->a.row76(true).apply{
                    val speeds=floatArrayOf(.5f,1f,1.5f,2f)
                    var rate=1
                    val speed=a.btn76("Speed · 1×"){}
                    speed.tap76{
                        rate=(rate+1)%speeds.size
                        speed.text="Speed · "+speeds[rate]+"×"
                        runCatching{player?.let{if(it.isPlaying)it.playbackParams=it.playbackParams.setSpeed(speeds[rate])}}
                    }
                    add76(a.btn76("Play / pause"){
                        val active=player
                        if(active==null)play(f,speeds[rate])
                        else runCatching{
                            if(active.isPlaying)active.pause()
                            else{active.playbackParams=active.playbackParams.setSpeed(speeds[rate]);active.start()}
                        }.onFailure{tell("Could not resume playback")}
                    })
                    add76(speed)
                    if(Glass93.on(a)){
                        val position=a.type76("Press Play to seek",14)
                        val slider=SeekBar(a).apply{contentDescription="Playback position";isEnabled=false}
                        slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                            override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){if(user)player?.seekTo(n)}
                            override fun onStartTrackingTouch(v:SeekBar){}
                            override fun onStopTrackingTouch(v:SeekBar){}
                        })
                        add76(position);add76(slider,h=48)
                        slider.post(object:Runnable{
                            override fun run(){
                                if(!slider.isAttachedToWindow)return
                                val p=player
                                slider.isEnabled=p!=null
                                if(p!=null&&!slider.isPressed)runCatching{
                                    slider.max=p.duration;slider.progress=p.currentPosition
                                    position.text="%.1f / %.1f seconds".format(Locale.US,slider.progress/1000.0,slider.max/1000.0)
                                }
                                slider.postDelayed(this,180)
                            }
                        })
                    }
                }
                else->{
                    val text=when{
                        mime.startsWith("text/")||ext in listOf("csv","txt","md")->f.bufferedReader().use{r->val buf=CharArray(5000);val n=r.read(buf);String(buf,0,maxOf(0,n))}
                        ext in listOf("docx","xlsx","pptx")->office(f)
                        else->fallback
                    }
                    ScrollView(a).apply{addView(a.type76(text.ifBlank{fallback},16,ice76).apply{maxLines=500;pad76(12,14)})}
                }
            }
        }.getOrElse{a.type76(fallback,15,hint76).apply{maxLines=4;pad76(12)}}
    }
    private fun show(j:JSONObject,f:File){
        val view=previewView(j,f)
        val wrap=a.row76(true).apply{setBackgroundColor(night76);pad76(8);add76(view,h=if(view is VideoView||view is ScrollView)280 else -2)}
        AlertDialog.Builder(a).setTitle(j.str("text").take(85)).setView(wrap).apply{
                if(Glass93.on(a) && j.str("mime").startsWith("audio/"))
                    setNeutralButton("Edit copy"){_,_->a.window.decorView.post{editCopy11(f)}}
            }.setNegativeButton("Close",null)
            .setOnDismissListener{if(view is VideoView)view.stopPlayback();player?.release();player=null}
            .setPositiveButton("Save copy"){_,_->
                destination=f
                val mime=j.str("mime").takeIf{it.matches(Regex("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_-]+"))}?:"application/octet-stream"
                runCatching{a.startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(mime).putExtra(Intent.EXTRA_TITLE,j.str("text").substringAfterLast('/').take(120)),8602)}.onFailure{tell("Choose an available storage provider")}
            }.show()
    }
}
