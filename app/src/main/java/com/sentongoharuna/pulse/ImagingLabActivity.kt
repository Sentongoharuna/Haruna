package com.sentongoharuna.pulse

import android.content.Intent
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.*
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.*

@androidx.annotation.OptIn(UnstableApi::class)
class ImagingLabActivity : AppCompatActivity() {
    private var mode=ImagingMode.MOTION
    private val sources=arrayOfNulls<Uri>(3)
    private var strength=65
    private var cx=.5f;private var cy=.5f
    private var pickIndex=0
    private val work=Executors.newSingleThreadExecutor()
    private var job:Future<*>?=null
    private var generation=0
    private var transformer:Transformer?=null
    private var output:File?=null
    private var building:File?=null
    private var waveform="532";private var pitch="3.45"
    private var sourceWidth=0;private var sourceHeight=0
    private var selectedLook = FilmLook.ORIGINAL
    private var comparisonPosition = 500
    private var looks: ImagingLookPicker? = null
    private var saving=false
    private lateinit var page:LinearLayout
    private lateinit var status:TextView
    private lateinit var photo:ImageView
    private lateinit var movie:VideoView
    private lateinit var saveButton:Button
    private lateinit var renderButton:Button
    private lateinit var preview:FrameLayout
    private val theme=DevelopUgandaFivemods8Theme
    private val picker=registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null){
            runCatching { contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            if (uri != sources[pickIndex] && mode == ImagingMode.LOOKS) comparisonPosition = 500
            sources[pickIndex]=uri; invalidateResult(); draw()
        }
    }
    private val saveVideo=registerForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { saveTo(it) }
    private val saveStill=registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { saveTo(it) }
    private val bracket get() = intent.getStringArrayListExtra("bracket")?.takeIf { it.size==3 }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        title="Imaging Lab"
        if(state!=null) {
            selectedLook = FilmLook.entries.firstOrNull { it.name == state.getString("look") } ?: FilmLook.ORIGINAL
            comparisonPosition = state.getInt("look_frame", 500).coerceIn(0, 1000)
            mode=ImagingMode.valueOf(state.getString("mode") ?: "MOTION")
            state.getStringArray("sources")?.forEachIndexed { i, v-> sources[i]=v.takeIf(String::isNotEmpty)?.let(Uri::parse) }
            strength=state.getInt("amount",65);cx=state.getFloat("x",.5f);cy=state.getFloat("y",.5f)
            pickIndex=state.getInt("slot");waveform=state.getString("wave","532");pitch=state.getString("pitch","3.45")
            output=state.getString("result")?.let { name -> File(cacheDir,File(name).name).takeIf { it.isFile } }
        } else {
            mode=ImagingMode.entries.firstOrNull { it.name==intent.getStringExtra("tool") } ?: ImagingMode.MOTION
            if (mode==ImagingMode.HOLOGRAM) strength=50
            if (mode.video) sources[0]=intent.data
        }
        draw()
        if (state==null && !intent.hasExtra("tool")) chooseTool()
    }
    override fun onSaveInstanceState(out:Bundle) {
        super.onSaveInstanceState(out);out.putString("mode",mode.name);out.putStringArray("sources",sources.map { it?.toString().orEmpty() }.toTypedArray())
        out.putInt("amount",strength);out.putFloat("x",cx);out.putFloat("y",cy);out.putInt("slot",pickIndex)
        out.putString("look", selectedLook.name); out.putInt("look_frame", comparisonPosition)
        out.putString("wave",waveform);out.putString("pitch",pitch);out.putString("result",output?.name)
    }
    private fun dp(n:Int)=(resources.displayMetrics.density*n).roundToInt()
    private fun txt(s:String,size:Float)=TextView(this).apply { text=s;textSize=size;setTextColor(theme.content);setPadding(0,dp(5),0,dp(5)) }
    private fun button(s:String,action:()->Unit)=Button(this).apply {
        text=s;isAllCaps=false;minHeight=dp(48);setTextColor(theme.content);setBackgroundTintList(android.content.res.ColorStateList.valueOf(theme.surfaceRaised))
        setOnClickListener { action() }
    }
    private fun invalidateResult() {
        generation++;job?.cancel(true);job=null;transformer?.cancel();transformer=null
        if(::movie.isInitialized) movie.stopPlayback()
        output?.delete();output=null;building?.delete();building=null
        if(::saveButton.isInitialized){saveButton.isEnabled=false;renderButton.isEnabled=true}
    }
    private fun draw() {
        looks?.close(); looks = null
        page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(14),dp(16),dp(18));setBackgroundColor(theme.surface) }
        setContentView(ScrollView(this).apply {setBackgroundColor(theme.surface);addView(page)})
        val header=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
        header.addView(txt("Imaging Lab",23f),LinearLayout.LayoutParams(0,-2,1f))
        header.addView(button("Close"){finish()});page.addView(header)
        page.addView(button("Choose tool  ·  "+mode.title) {chooseTool()}.apply {tag="lab_mode"})
        val sizeNote = if (!mode.video && mode != ImagingMode.HOLOGRAM) " PNG output is up to 1600 pixels on the long side." else ""
        page.addView(txt(mode.guide + sizeNote,15f))
        if(mode==ImagingMode.HDR && bracket!=null) page.addView(button("Use last Main Cam bracket") {
            invalidateResult(); bracket!!.forEachIndexed { i, s-> sources[i]=Uri.parse(s) };draw()
        })
        mode.inputs.forEachIndexed { i,name->
            val file=sources[i]
            val caption=if(file==null) "Choose "+name.lowercase() else name+"  ·  "+fileName(file)
            page.addView(button(caption){pickIndex=i;picker.launch(arrayOf(if(mode.video) "video/*" else "image/*"))})
        }
        preview=FrameLayout(this);page.addView(preview,LinearLayout.LayoutParams(-1,dp(220)))
        photo=ImageView(this).apply {scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Source preview";setBackgroundColor(android.graphics.Color.BLACK)}
        movie=VideoView(this).apply {visibility=View.GONE}
        preview.addView(photo,FrameLayout.LayoutParams(-1,-1))
        preview.addView(movie,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))
        status=txt("",15f).apply {tag="lab_status";accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE};page.addView(status)
        if(mode==ImagingMode.HOLOGRAM) {
            fun field(label:String,initial:String,set:(String)->Unit) {
                page.addView(txt(label,14f))
                page.addView(EditText(this).apply { setSingleLine();setTextColor(theme.content);contentDescription=label
                    inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                    setText(initial);addTextChangedListener(object:android.text.TextWatcher{
                        override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int) {}
                        override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){set(s.toString());settingsChanged()}
                        override fun afterTextChanged(s:android.text.Editable?) {}
                    })
                })
            }
            field("Wavelength (nm)",waveform){waveform=it};field("Sample pitch (µm)",pitch){pitch=it}
        }
        if(mode.control.isNotEmpty()){
            val label=txt(controlLabel(),16f);page.addView(label)
            page.addView(SeekBar(this).apply {max=100;progress=strength;contentDescription=mode.control;minimumHeight=dp(48)
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(b:SeekBar){}
                    override fun onStopTrackingTouch(b:SeekBar){}
                    override fun onProgressChanged(b:SeekBar,p:Int,user:Boolean){if(user){strength=p;label.text=controlLabel();settingsChanged()}}
                })
            })
        }
        if (mode == ImagingMode.LOOKS && sources[0] != null) {
            looks = ImagingLookPicker(this, sources[0]!!, work, selectedLook, comparisonPosition,
                select = { look ->
                    if (look != selectedLook) {
                        selectedLook = look
                        settingsChanged()
                        status.text = ""
                    } else {
                        movie.stopPlayback(); movie.visibility = View.GONE; photo.visibility = View.VISIBLE
                    }
                },
                setPosition = { fraction ->
                    comparisonPosition = fraction
                    if (output != null) {
                        movie.stopPlayback(); movie.visibility = View.GONE; photo.visibility = View.VISIBLE
                    }
                },
                showFrame = { bitmap ->
                    photo.setImageBitmap(bitmap)
                    photo.contentDescription = selectedLook.title + " comparison frame"
                    renderButton.isEnabled = bitmap != null && building == null
                })
            page.addView(looks)
        }
        renderButton=button(if(mode==ImagingMode.LOOKS) "Render selected look" else "Render preview"){render()}.apply {tag="lab_render"};page.addView(renderButton)
        saveButton=button(if(mode.video) "Save MP4 copy" else "Save PNG copy") {
            val name="DU-"+mode.name.lowercase()+"-"+System.currentTimeMillis()
            if(mode.video) saveVideo.launch(name+".mp4") else saveStill.launch(name+".png")
        }.apply {tag="lab_save";isEnabled=output!=null};page.addView(saveButton)
        if(mode==ImagingMode.MOTION) {
            photo.contentDescription="Tap the subject in the source preview"
            photo.setOnTouchListener { v,e->
                if(e.action==MotionEvent.ACTION_UP && sourceWidth>0 && sourceHeight>0) {
                    val scale=min(v.width/sourceWidth.toFloat(),v.height/sourceHeight.toFloat())
                    val x=(e.x-(v.width-sourceWidth*scale)/2)/(sourceWidth*scale)
                    val y=(e.y-(v.height-sourceHeight*scale)/2)/(sourceHeight*scale)
                    if(x in 0f..1f && y in 0f..1f) {cx=x;cy=y;settingsChanged();status.text="Subject at "+(x*100).roundToInt()+"%, "+(y*100).roundToInt()+"%";v.performClick()}
                };true
            }
        }
        if (mode == ImagingMode.LOOKS) {
            renderButton.isEnabled = false
            looks?.load()
            if (output != null) showOutput(output!!)
        } else if(output!=null) showOutput(output!!) else loadSource()
    }
    private fun chooseTool() {
        val tools = listOf(ImagingMode.LOOKS) + ImagingMode.entries.filter { it != ImagingMode.LOOKS }
        androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Choose an imaging tool")
            .setItems(tools.map { it.title }.toTypedArray()) { _, index ->
                val next = tools[index]
                if (next != mode) {
                    val clip = sources[0]?.takeIf { mode.video && next.video } ?: intent.data?.takeIf { next.video }
                    invalidateResult()
                    sources.fill(null)
                    sources[0] = clip
                    mode = next
                    strength = if (next == ImagingMode.HOLOGRAM) 50 else 65
                    draw()
                }
            }.show()
    }

    private fun controlLabel():String = mode.control+"  ·  "+when(mode) {
        ImagingMode.HOLOGRAM -> (strength-50).toString()+" mm"
        ImagingMode.LIGHT -> ((strength-50)*1.8).roundToInt().toString()+"°"
        ImagingMode.MOTION -> "%.1f×".format(java.util.Locale.getDefault(),1+4*strength/100.0)
        else -> strength.toString()+"%"
    }
    private fun settingsChanged(){
        invalidateResult();renderButton.text=if (mode == ImagingMode.LOOKS) "Render selected look" else "Render preview";renderButton.setOnClickListener {render()};movie.visibility=View.GONE;photo.visibility=View.VISIBLE
        status.text="Render to see this adjustment"
        if(sourceWidth==0 || photo.contentDescription=="Rendered image") loadSource()
    }
    private fun fileName(uri:Uri):String=runCatching { contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use {
        if(it.moveToFirst()) it.getString(0) else null
    } }.getOrNull() ?: uri.lastPathSegment.orEmpty()

    private fun decode(uri:Uri, limit:Int, field:Boolean=false):Bitmap {
        if(Build.VERSION.SDK_INT>=28){
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)){ decoder, info,_ ->
                decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
                val w=info.size.width;val h=info.size.height
                if(field){val n=Integer.highestOneBit(minOf(w,h,512));val x=(w-n)/2;val y=(h-n)/2;decoder.crop=Rect(x,y,x+n,y+n)}
                else {val ratio=min(1.0,limit.toDouble()/max(w,h));decoder.setTargetSize(max(1,(w*ratio).roundToInt()),max(1,(h*ratio).roundToInt()))}
            }
        }
        if(field) return requireNotNull(contentResolver.openInputStream(uri)).use { stream->
            val d=requireNotNull(BitmapRegionDecoder.newInstance(stream,false))
            try { val n=Integer.highestOneBit(minOf(d.width,d.height,512));val x=(d.width-n)/2;val y=(d.height-n)/2
                requireNotNull(d.decodeRegion(Rect(x,y,x+n,y+n),BitmapFactory.Options()))
            } finally {d.recycle()}
        }
        val opt=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opt) }
        require(opt.outWidth>0 && opt.outHeight>0){"Cannot decode picture"}
        var step=1;while(max(opt.outWidth,opt.outHeight)/step>limit) step*=2
        opt.inSampleSize=step;opt.inJustDecodeBounds=false
        val b=requireNotNull(contentResolver.openInputStream(uri)?.use {BitmapFactory.decodeStream(it,null,opt)})
        val orientation=runCatching { contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt("Orientation",1) } }.getOrNull()
        val matrix=Matrix()
        when(orientation){2->matrix.setScale(-1f,1f);3->matrix.setRotate(180f);4->matrix.setScale(1f,-1f)
            5->{matrix.setRotate(90f);matrix.postScale(-1f,1f)};6->matrix.setRotate(90f)
            7->{matrix.setRotate(270f);matrix.postScale(-1f,1f)};8->matrix.setRotate(270f)}
        if(matrix.isIdentity) return b
        return Bitmap.createBitmap(b,0,0,b.width,b.height,matrix,true).also {if(it!==b)b.recycle()}
    }
    private fun loadSource(){
        val uri=sources[0] ?: return
        val ticket=generation;val video=mode.video
        sourceWidth=0;sourceHeight=0
        job=work.submit {
            val b=runCatching {
                if(video){val r=MediaMetadataRetriever();try{r.setDataSource(this,uri)
                    if(Build.VERSION.SDK_INT>=27) r.getScaledFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST,640,640)
                    else r.getFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST)
                }finally{r.release()}} else decode(uri,640,mode==ImagingMode.HOLOGRAM)
            }.getOrNull()
            runOnUiThread {if(ticket==generation && !isDestroyed && b!=null) {sourceWidth=b.width;sourceHeight=b.height;photo.setImageBitmap(b);photo.contentDescription="Source preview"} else b?.recycle()}
        }
    }
    private fun render(){
        val files=sources.take(mode.inputs.size).filterNotNull()
        if(files.size!=mode.inputs.size){status.text="Choose all "+mode.inputs.size+" required inputs";return}
        val wave=waveform.toDoubleOrNull();val sample=pitch.toDoubleOrNull()
        if(mode==ImagingMode.HOLOGRAM && (wave==null || sample==null || wave<=0 || sample<=0)){status.text="Enter positive calibration values";return}
        invalidateResult();val ticket=generation;val selected=mode;val look=selectedLook;val amount=strength;val x=cx;val y=cy
        val tmp=runCatching {File.createTempFile("du-imaging-",if(mode.video) ".mp4" else ".png",cacheDir)}.getOrElse {status.text="Free some storage and try again";return}
        building=tmp;renderButton.isEnabled=false;status.text="Rendering preview…"
        job=work.submit {
            try{
                if(selected.video){
                    val offsets=if(selected==ImagingMode.MOTION) LabMotion.analyse(this,files[0],x,y){p->runOnUiThread{if(generation==ticket)status.text="Measuring motion · "+p+"%"}} else emptyList()
                    val effects = when {
                        selected != ImagingMode.LOOKS -> listOf(LabVideoEffect(selected,amount,x,y,offsets))
                        look == FilmLook.ORIGINAL -> emptyList()
                        else -> listOf(Grade(film = look.ordinal).effect())
                    }
                    val edited = EditedMediaItem.Builder(MediaItem.fromUri(files[0]))
                        .setEffects(Effects(emptyList(), effects)).build()
                    val composition = if (selected == ImagingMode.LOOKS) {
                        val reader = MediaMetadataRetriever()
                        val hasAudio = try {
                            reader.setDataSource(this, files[0])
                            reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                        } finally { reader.release() }
                        val sequence = if (hasAudio) EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited))
                            else EditedMediaItemSequence.withVideoFrom(listOf(edited))
                        Composition.Builder(sequence).setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build()
                    } else null
                    runOnUiThread { if(ticket==generation && !isDestroyed) {
                        try {
                            status.text="Rendering MP4…"
                            transformer=Transformer.Builder(this).setVideoMimeType(MimeTypes.VIDEO_H264)
                                .addListener(object:Transformer.Listener{
                                    override fun onCompleted(composition:Composition,result:ExportResult){complete(tmp,ticket)}
                                    override fun onError(composition:Composition,result:ExportResult,exception:ExportException){failed(tmp,ticket,exception)}
                                }).build().also {
                                    if (composition != null) it.start(composition,tmp.absolutePath) else it.start(edited,tmp.absolutePath)
                                }
                        }catch(e:Exception){failed(tmp,ticket,e)}
                    } else tmp.delete() }
                } else {
                    val bm=ArrayList<Bitmap>()
                    try {
                        for(uri in files) bm.add(decode(uri,1600,selected==ImagingMode.HOLOGRAM))
                        val result=LabStill.render(selected,bm,amount,wave ?:532.0,sample ?:3.45)
                        try { tmp.outputStream().use { check(result.compress(Bitmap.CompressFormat.PNG,100,it)) } }finally{result.recycle()}
                    }finally{bm.forEach { it.recycle() }}
                    runOnUiThread {complete(tmp,ticket)}
                }
            }catch(e:Exception){runOnUiThread{failed(tmp,ticket,e)}}
        }
    }
    private fun failed(tmp:File,ticket:Int,e:Exception){tmp.delete();if(generation==ticket && !isDestroyed){transformer=null;building=null;renderButton.isEnabled=true;status.text=e.localizedMessage ?: "Could not render these inputs"}}
    private fun complete(tmp:File,ticket:Int){
        if(generation!=ticket || isDestroyed){tmp.delete();return}
        transformer=null;building=null;output=tmp;showOutput(tmp)
    }
    private fun showOutput(tmp:File){
        renderButton.isEnabled=true;saveButton.isEnabled=true;status.text="Preview ready. Save a copy to keep it."
        if(mode.video){
            photo.visibility=View.GONE;movie.visibility=View.VISIBLE
            movie.setMediaController(MediaController(this).apply {setAnchorView(movie)})
            movie.setVideoURI(Uri.fromFile(tmp));movie.setOnPreparedListener {movie.start()}
            if(mode==ImagingMode.MOTION) renderButton.text="Choose subject again"
            if(mode==ImagingMode.MOTION) renderButton.setOnClickListener {invalidateResult();draw()}
        } else {
            photo.contentDescription="Rendered image";photo.setImageBitmap(BitmapFactory.decodeFile(tmp.absolutePath))
        }
    }
    private fun saveTo(uri:Uri?){
        val from=output ?: return
        if(uri==null)return
        saving=true;page.isEnabled=false
        val block=androidx.appcompat.app.AlertDialog.Builder(this).setMessage("Saving copy…").setCancelable(false).show()
        work.submit {
            val success=runCatching {requireNotNull(contentResolver.openOutputStream(uri,"wt")).use { out->from.inputStream().use { it.copyTo(out) } }}.isSuccess
            if(!success)runCatching {contentResolver.delete(uri,null,null)}
            runOnUiThread {saving=false;if(isDestroyed){from.delete()}else{block.dismiss();page.isEnabled=true;status.text=if(success)"Copy saved" else "Save failed. Choose another destination."}}
        }
    }
    override fun onDestroy(){
        looks?.close(); looks=null
        generation++;job?.cancel(true);transformer?.cancel();building?.delete()
        if(!saving && isFinishing)output?.delete()
        if(::movie.isInitialized)movie.stopPlayback()
        work.shutdown();super.onDestroy()
    }
}

