package com.sentongoharuna.pulse

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.DocumentsContract
import android.util.Size
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.window.area.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.*

internal object StudioStore19 {
    fun create(c:Context,p:Cam19,name:String):Uri{
        val s=Studio19.get(c,p,"drive");require(s.isNotBlank()){"Select a drive first"}
        val tree=Uri.parse(s)
        val parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree))
        return requireNotNull(DocumentsContract.createDocument(c.contentResolver,parent,if(name.endsWith("mp4"))"video/mp4" else "application/octet-stream",name)){"Cannot create file"}
    }
    fun test(c:Context,p:Cam19):String{
        Studio19.put(c,p,"tested","")
        val u=create(c,p,"DU-speed-"+System.currentTimeMillis()+".tmp")
        try{
            val bytes=ByteArray(1024*1024);java.util.Random().nextBytes(bytes)
            val start=SystemClock.elapsedRealtime()
            requireNotNull(c.contentResolver.openFileDescriptor(u,"rw")).use{fd->
                ParcelFileDescriptor.AutoCloseOutputStream(fd).use{os->repeat(32){os.write(bytes)};os.flush();os.fd.sync()}
            }
            val rate=32000L/(SystemClock.elapsedRealtime()-start).coerceAtLeast(1L)
            if(rate>=4)Studio19.put(c,p,"tested",Studio19.get(c,p,"drive"))
            return "32 MiB • "+rate+" MiB/s • "+if(rate>=4)"Ready for 16 Mbps" else "Use faster storage"
        }finally{DocumentsContract.deleteDocument(c.contentResolver,u)}
    }
}

class StudioRecordActivity:AppCompatActivity(),TextureView.SurfaceTextureListener {
    @Volatile private var x20=50
    @Volatile private var y20=50
    private val priority20 by lazy{intent.getBooleanExtra("priority20",false)}
    private val p by lazy{Cam19.entries[intent.getIntExtra("p",0).coerceIn(0,4)]}
    private val kind by lazy{intent.getIntExtra("n",23)}
    private val seconds by lazy{(Studio19.get(this,p,"seconds","3").toIntOrNull() ?:3).coerceIn(3,10)}
    private val bg=HandlerThread("DU field capture").apply{start()}
    private val worker=Handler(bg.looper)
    private lateinit var preview:TextureView
    private lateinit var info:TextView
    private lateinit var shutter:Button
    @Volatile private var alive=false
    private var lens:CameraDevice?=null
    private var session:CameraCaptureSession?=null
    private var encoder:MediaCodec?=null
    private var input:Surface?=null
    private var screen:Surface?=null
    private var fmt:MediaFormat?=null
    private var mux:MediaMuxer?=null
    private var external:MediaMuxer?=null
    private var externalFd:ParcelFileDescriptor?=null
    private var lost=false
    private var output:File?=null
    private var base=-1L
    private var frames=0
    private var rotation=0
    private var saving=false
    private var active=false
    private val sound by lazy{Studio19.get(this,p,"recordMic","Off")=="On"}
    private var microphone:StudioMic19?=null
    private var locked19=false
    private var announced=false
    private var videoClock:Long?=null
    private var audioStart=-1L
    private var openedAt=0L
    private var text=""
    private var bitrate=16_000_000
    private var front:WindowAreaSessionPresenter?=null
    private var caption:TextView?=null
    private var face:ImageView?=null
    private var countdown=false
    private data class Packet(val time:Long,val flags:Int,val data:ByteArray){val key get()=flags and MediaCodec.BUFFER_FLAG_KEY_FRAME!=0}
    private val ring=java.util.ArrayDeque<Packet>()
    private var used=0
    private fun display(s:String,key:String?=null)=runOnUiThread{
        info.text=s;caption?.text=s
        if(key!=null){shutter.text=key;shutter.isEnabled=key.isNotEmpty()}
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff07111e.toInt());setPadding(px15(14),px15(40),px15(14),px15(36))}
        info=TextView(this).apply{tag="fs19_status";setTextColor(0xff89ffe1.toInt());textSize=17f;text=Studio19.title(kind)+"   •   Checking hardware…"}
        preview=TextureView(this).apply{surfaceTextureListener=this@StudioRecordActivity}
        if(priority20){
            x20=Studio19.get(this,p,"e20.roiX").toIntOrNull() ?:50
            y20=Studio19.get(this,p,"e20.roiY").toIntOrNull() ?:50
            preview.setOnTouchListener{view,event->
                if(event.actionMasked==android.view.MotionEvent.ACTION_UP){
                    val x=(event.x*100/view.width.coerceAtLeast(1)).toInt().coerceIn(15,85)
                    val y=(event.y*100/view.height.coerceAtLeast(1)).toInt().coerceIn(15,85)
                    x20=when(rotation){90->y;180->100-x;270->100-y;else->x}
                    y20=when(rotation){90->100-x;180->100-y;270->x;else->y}
                    Toast.makeText(this,"Priority centre   "+x+"%   "+y+"%",Toast.LENGTH_SHORT).show()
                    view.performClick()
                }
                true
            }
        }
        shutter=Button(this).apply{tag="fs19_shutter";isEnabled=false;text="Stand by";setOnClickListener{
            isEnabled=false
            if(kind==28 && text=="Record"){
                countdown=true
                lifecycleScope.launch{
                    for(i in (Studio19.get(this@StudioRecordActivity,p,"timer","3").toIntOrNull() ?:3) downTo 1){
                        if(!alive || !countdown)return@launch
                        display("Starting in "+i);delay(1000)
                    }
                    if(alive && countdown)worker.post{press()}
                }
            }else worker.post{press()}
        }}
        col.addView(info);col.addView(preview,LinearLayout.LayoutParams(-1,0,1f));col.addView(shutter)
        setContentView(col)
        val requested=listOfNotNull(Manifest.permission.CAMERA,if(sound)Manifest.permission.RECORD_AUDIO else null)
        if(requested.any{checkSelfPermission(it)!=PackageManager.PERMISSION_GRANTED})requestPermissions(requested.toTypedArray(),19)
        if(kind==28)subject()
    }
    private fun subject(){
        lifecycleScope.launch{
            runCatching{
                val controller=WindowAreaController.getOrCreate()
                val info=withTimeoutOrNull(4000){controller.windowAreaInfos.first{list->list.any{it.type==WindowAreaInfo.Type.TYPE_REAR_FACING}}}?.firstOrNull{it.type==WindowAreaInfo.Type.TYPE_REAR_FACING}
                require(info!=null && info.getCapability(WindowAreaCapability.Operation.OPERATION_PRESENT_ON_AREA).status==WindowAreaCapability.Status.WINDOW_AREA_STATUS_AVAILABLE){"Rear display unavailable"}
                controller.presentContentOnWindowArea(info.token,this@StudioRecordActivity,ContextCompat.getMainExecutor(this@StudioRecordActivity),object:WindowAreaPresentationSessionCallback{
                    override fun onSessionStarted(session:WindowAreaSessionPresenter){
                        front=session
                        val layout=FrameLayout(session.context)
                        face=ImageView(session.context).apply{scaleX=-1f}
                        caption=TextView(session.context).apply{textSize=24f;setTextColor(-1);setBackgroundColor(0xaa000000.toInt())}
                        layout.addView(face,FrameLayout.LayoutParams(-1,-1));layout.addView(caption,FrameLayout.LayoutParams(-1,-2))
                        session.setContentView(layout)
                        lifecycleScope.launch{while(front===session){if(alive && preview.isAvailable)face?.setImageBitmap(preview.getBitmap(432,768));delay(120)}}
                    }
                    override fun onContainerVisibilityChanged(isVisible:Boolean){}
                    override fun onSessionEnded(t:Throwable?){front=null;face=null;caption=null}
                })
            }.onFailure{display("Rear display unavailable • phone preview only");Toast.makeText(this@StudioRecordActivity,"No available rear presentation area",Toast.LENGTH_LONG).show()}
        }
    }
    override fun onRequestPermissionsResult(code:Int,perms:Array<out String>,grant:IntArray){
        super.onRequestPermissionsResult(code,perms,grant)
        if(code==19 && grant.isNotEmpty() && grant.all{it==PackageManager.PERMISSION_GRANTED})ready() else display("Allow camera and selected microphone permissions, or turn off the mic.","")
    }
    override fun onResume(){super.onResume();alive=true;ready()}
    private fun ready(){
        if(alive && preview.isAvailable && checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED && (!sound || checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED))display(Studio19.title(kind)+(if(sound)"   •   Mic on while armed" else "   •   Silent video, foreground only"),if(kind==23)"Arm "+seconds+" seconds" else "Enable preview")
    }
    override fun onSurfaceTextureAvailable(t:SurfaceTexture,w:Int,h:Int)=ready()
    override fun onSurfaceTextureSizeChanged(t:SurfaceTexture,w:Int,h:Int){}
    override fun onSurfaceTextureUpdated(t:SurfaceTexture){}
    override fun onSurfaceTextureDestroyed(t:SurfaceTexture):Boolean{worker.post{close()};return true}
    override fun onPause(){alive=false;countdown=false;worker.post{close()};super.onPause()}
    override fun onDestroy(){front?.close();bg.quitSafely();super.onDestroy()}
    private fun press(){
        if(!alive)return
        runCatching{
            when{
                saving->close()
                !active->prepare()
                else->{
                    require(fmt!=null){"Encoder has not delivered a format"}
                    val file=File.createTempFile("field19",".mp4",cacheDir);output=file
                    fun start(m:MediaMuxer):MediaMuxer{
                        try{m.setOrientationHint(rotation);m.addTrack(requireNotNull(fmt));microphone?.let{check(m.addTrack(requireNotNull(it.format))==1)};m.start();return m}
                        catch(e:Exception){m.release();throw e}
                    }
                    mux=start(MediaMuxer(file.absolutePath,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4))
                    if(kind==38){
                        val u=StudioStore19.create(this,p,"DU-"+System.currentTimeMillis()+".mp4")
                        val fd=requireNotNull(contentResolver.openFileDescriptor(u,"rw"));externalFd=fd
                        external=start(MediaMuxer(fd.fileDescriptor,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4))
                    }
                    saving=true;base=-1L;frames=0
                    for(packet in ring)write(packet)
                    ring.clear();used=0
                    encoder?.setParameters(Bundle().apply{putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME,0)})
                    display("REC   •   "+text,"Stop and save")
                }
            }
        }.onFailure{failure(it)}
    }
    private fun failure(e:Throwable){close();display("Unavailable • "+(e.message ?:e.javaClass.simpleName),"Try again")}
    private fun prepare(){
        if(kind==38)require(Build.VERSION.SDK_INT>=26 && Studio19.get(this,p,"tested").isNotBlank() && Studio19.get(this,p,"tested")==Studio19.get(this,p,"drive")){"Run the drive test first"}
        val manager=requireNotNull(getSystemService(CameraManager::class.java))
        val id=manager.cameraIdList.first{manager.getCameraCharacteristics(it)[CameraCharacteristics.LENS_FACING]==CameraCharacteristics.LENS_FACING_BACK}
        val chars=manager.getCameraCharacteristics(id)
        val map=requireNotNull(chars[CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP])
        val area=requireNotNull(chars[CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE])
        val ratio=area.width().toFloat()/area.height()
        rotation= ((chars[CameraCharacteristics.SENSOR_ORIENTATION] ?:90)-windowManager.defaultDisplay.rotation*90+360)%360
        val mime=if(kind==17)"video/apv" else "video/avc"
        val list=MediaCodecList(MediaCodecList.REGULAR_CODECS)
        val sizes=map.getOutputSizes(MediaCodec::class.java).orEmpty().filter{
            (kind==19 && abs(it.width.toFloat()/it.height-ratio)<.018 || kind!=19 && it.width<=1920 && it.height<=1080) &&
                map.getOutputMinFrameDuration(MediaCodec::class.java,it)<=34000000L
        }.sortedByDescending{it.width*it.height}
        val size=sizes.firstOrNull{s->list.codecInfos.any{enc->enc.isEncoder && (!priority20 || enc.name in roiCodecs()) && enc.supportedTypes.contains(mime) && runCatching{enc.getCapabilitiesForType(mime).videoCapabilities?.areSizeAndRateSupported(s.width,s.height,30.0)==true}.getOrDefault(false)}}
        require(size!=null){if(kind==17)"No APV encoder for this camera" else "No compatible 30 fps sensor format"}
        bitrate=when(kind){17->120_000_000;19->48_000_000;else->16_000_000}
        val format=MediaFormat.createVideoFormat(mime,size.width,size.height).apply{
            setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_FRAME_RATE,30);setInteger(MediaFormat.KEY_BIT_RATE,bitrate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1)
        }
        text=size.toString()+"   "+mime.substringAfter('/')+if(sound)"   •   MIC ON" else "   •   silent"
        display("Checking "+text,"")
        val enc=if(priority20){
            val names=roiCodecs()
            val chosen=list.codecInfos.firstOrNull{it.name in names && it.getCapabilitiesForType(mime).videoCapabilities?.areSizeAndRateSupported(size.width,size.height,30.0)==true}
            requireNotNull(chosen){"No ROI encoder for this size"}
            format.setFeatureEnabled("region-of-interest",true)
            text+="   •   Priority ROI"
            MediaCodec.createByCodecName(chosen.name)
        }else MediaCodec.createEncoderByType(mime)
        encoder=enc
        enc.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)
        input=enc.createInputSurface();enc.start()
        val texture=requireNotNull(preview.surfaceTexture)
        val finder=map.getOutputSizes(SurfaceTexture::class.java).filter{it.width<=1280}.minByOrNull{abs(it.width.toFloat()/it.height-size.width.toFloat()/size.height)*10000-it.width} ?:size
        texture.setDefaultBufferSize(finder.width,finder.height);screen=Surface(texture)
        preview.post{
            if(preview.width>0 && preview.height>0){
                val portrait=rotation%180!=0
                val aspect=if(portrait)finder.height.toFloat()/finder.width else finder.width.toFloat()/finder.height
                val scale=aspect*preview.height/preview.width
                preview.setTransform(android.graphics.Matrix().apply{
                    setScale(minOf(1f,scale),minOf(1f,1/scale),preview.width*.5f,preview.height*.5f)
                })
            }
        }
        active=true;lost=false;videoClock=null;locked19=false;announced=false;audioStart=-1L
        manager.openCamera(id,object:CameraDevice.StateCallback(){
            override fun onOpened(device:CameraDevice){
                if(!alive || !active){device.close();return}
                lens=device
                val surfaces=listOfNotNull(screen,input)
                runCatching{device.createCaptureSession(surfaces,object:CameraCaptureSession.StateCallback(){
                    override fun onConfigured(s:CameraCaptureSession){
                        if(!alive || !active || lens!==device){s.close();return}
                        session=s
                        runCatching{
                            val request=device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply{
                                surfaces.forEach{addTarget(it)}
                                chars[CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES]?.firstOrNull{it.lower==30 && it.upper==30}?.let{set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,it)}
                            }
                            val canLock=chars[CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE]==true
                            val canWhite=chars[CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE]==true
                            // Meter once before arming. Never re-meter on a change in subject or scene.
                            fun value20(k:String,d:Int)=Studio19.get(this@StudioRecordActivity,p,"e20."+k).toIntOrNull() ?:d
                            val dx=size.width*14/100;val dy=size.height*14/100
                            val reduction=value20("roiQ",6)
                            fun rect20():String {
                                val cx=x20*size.width/100;val cy=y20*size.height/100
                                return ""+(cy-dy)+","+(cx-dx)+"-"+(cy+dy)+","+(cx+dx)+"=-"+reduction
                            }
                            val first=object:CameraCaptureSession.CaptureCallback(){
                                var settled=0
                                override fun onCaptureCompleted(session19:CameraCaptureSession,request19:CaptureRequest,result:TotalCaptureResult){
                                    if(!active || s!==session)return
                                    if(priority20 && locked19){
                                        try{encoder?.setParameters(Bundle().apply{putString("qp-offset-rects",rect20())})}
                                        catch(ex:Exception){failure(ex)}
                                    }
                                    if(locked19)return
                                    settled++
                                    if(settled<8 && result[CaptureResult.CONTROL_AE_STATE]!=CaptureResult.CONTROL_AE_STATE_CONVERGED)return
                                    if(canLock)request.set(CaptureRequest.CONTROL_AE_LOCK,true)
                                    if(canWhite)request.set(CaptureRequest.CONTROL_AWB_LOCK,true)
                                    runCatching{
                                        session19.setRepeatingRequest(request.build(),if(priority20)this else null,worker)
                                        locked19=true
                                        ring.clear();used=0
                                        if(!canLock)text+=" • AE lock unavailable"
                                        encoder?.setParameters(Bundle().apply{putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME,0)})
                                    }.onFailure{failure(it)}
                                }
                            }
                            s.setRepeatingRequest(request.build(),first,worker)
                            if(sound){microphone=StudioMic19(if(kind==23)seconds else 0);microphone?.open()}
                            openedAt=SystemClock.elapsedRealtime()
                            worker.post(drain)
                        }.onFailure{failure(it)}
                    }
                    override fun onConfigureFailed(s:CameraCaptureSession){failure(Exception("Camera rejected this stream combination"))}
                },worker)}.onFailure{failure(it)}
            }
            override fun onDisconnected(device:CameraDevice){device.close();close()}
            override fun onError(device:CameraDevice,error:Int){device.close();failure(Exception("Camera error "+error))}
        },worker)
    }
    private val drain=object:Runnable{
        override fun run(){
            val enc=encoder ?:return
            if(!alive || !active)return
            try{
                microphone?.pump()
                val meta=MediaCodec.BufferInfo()
                for(k in 0..9){
                    val i=enc.dequeueOutputBuffer(meta,0)
                    if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                        fmt=enc.outputFormat
                        if(kind==17){
                            val check=File.createTempFile("apv-check",".mp4",cacheDir)
                            try{val m=MediaMuxer(check.absolutePath,0);try{m.addTrack(enc.outputFormat)}finally{m.release()}}finally{check.delete()}
                        }

                    }else if(i<0)break
                    else{
                        try{
                            if(meta.size==0 || meta.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG!=0)continue
                            if(videoClock==null)videoClock=System.nanoTime()/1000-meta.presentationTimeUs
                            if(!locked19 || !saving && kind!=23)continue
                            val bytes=ByteArray(meta.size)
                            requireNotNull(enc.getOutputBuffer(i)).apply{position(meta.offset);limit(meta.offset+meta.size);get(bytes)}
                            val packet=Packet(meta.presentationTimeUs,meta.flags,bytes)
                            if(saving)write(packet) else {
                                ring.add(packet);used+=bytes.size
                                while(ring.isNotEmpty() && (packet.time-ring.first.time>seconds*1000000L || used>26*1024*1024))used-=ring.removeFirst().data.size
                                while(ring.isNotEmpty() && !ring.first.key)used-=ring.removeFirst().data.size
                                if(packet.key)display("Armed • "+((packet.time-ring.first.time)/100000L)/10.0+" s buffered")
                            }
                        }finally{enc.releaseOutputBuffer(i,false)}
                    }
                }
                if(!announced){
                    if(locked19 && fmt!=null && videoClock!=null && (!sound || microphone?.format!=null)){
                        announced=true;display(text+"   •   ready","Record")
                    }else check(SystemClock.elapsedRealtime()-openedAt<9000){"Encoder not ready • try another camera or switch off the mic"}
                }
                worker.postDelayed(this,12)
            }catch(e:Exception){failure(e)}
        }
    }
    private fun write(packet:Packet){
        if(base<0){if(!packet.key)return;base=packet.time;audioStart=base+(videoClock ?:0L)}
        val data=ByteBuffer.wrap(packet.data)
        val meta=MediaCodec.BufferInfo().apply{set(0,packet.data.size,packet.time-base,packet.flags)}
        requireNotNull(mux).writeSampleData(0,data,meta)
        frames++
        try{external?.writeSampleData(0,ByteBuffer.wrap(packet.data),meta)}catch(e:Exception){lost=true;closeDrive()}
        microphone?.write(audioStart,audioStart+packet.time-base){buf,info->
            requireNotNull(mux).writeSampleData(1,buf.duplicate(),info)
            try{external?.writeSampleData(1,buf,info)}catch(e:Exception){lost=true;closeDrive()}
        }
        if(frames%15==1)display("REC  "+StudioLive19.time((packet.time-base)/1000)+if(lost)"   Drive lost • internal" else "   "+text)
    }
    private fun closeDrive(){
        runCatching{external?.stop()}.onFailure{lost=true};runCatching{external?.release()};external=null
        runCatching{externalFd?.close()};externalFd=null
    }
    private fun close(){
        worker.removeCallbacks(drain);active=false;saving=false;microphone?.close();microphone=null
        runCatching{session?.close()};session=null;runCatching{lens?.close()};lens=null
        runCatching{encoder?.stop()};runCatching{encoder?.release()};encoder=null;fmt=null
        input?.release();input=null;screen?.release();screen=null
        closeDrive()
        val ok=runCatching{mux?.stop()}.isSuccess
        runCatching{mux?.release()};mux=null
        ring.clear();used=0
        val file=output;output=null
        if(file!=null && ok && frames>0 && file.length()>0){
            display("Saving on phone…","")
            val rate=bitrate;val failure=lost
            Studio19.io.execute{
                runCatching{
                    val u=ClarityExport.publish(this,file,"DU_Field")
                    VideoReport.queue(this,p,u,30,"Field Studio • "+rate+" bps")
                    file.delete()
                    display("Saved on phone"+if(failure)" • check drive" else "","Enable preview")
                }.onFailure{display("Save error • recovery file "+file.name,"Enable preview")}
            }
        }else {file?.delete();display("Recorder stopped","Enable preview")}
        frames=0
    }
}
