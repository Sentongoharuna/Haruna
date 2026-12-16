package com.sentongoharuna.pulse

import android.content.*
import android.graphics.*
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.widget.*
import androidx.exifinterface.media.ExifInterface
import com.arthenica.ffmpegkit.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import org.json.*
import java.io.File
import java.util.Locale
import kotlin.math.*

internal fun FieldStudioActivity.mediaTools(i:Int){
    val still=i in listOf(15,24,25)
    if(i!=34){
        action("Choose "+if(still)"photo" else if(i==40)"photo or movie" else "video","select"){pick("source",if(still)"image/*" else if(i==40)"*/*" else "video/*")}
        note(source(still)?.lastPathSegment ?: "Select a file or shoot with "+IslandDesk.name(p))
    }
    fun second(){action("Choose second clip   /   "+(uri("second")?.lastPathSegment ?: "Browse")){pick("second")}}
    fun result(k:String,s:String){action(s){uri(k)?.let{ReviewSource.play(this,it,s)} ?:status("Create the copy first")}}
    when(i){
        15->{
            choices("lens","Lens",listOf("Main","Ultra wide","Tele 1","Tele 2","Front"))
            note("Fill the centre third with a neutral grey target in the same light. The correction is applied to a new photo.")
            action("Sample neutral target"){withSource(true){StudioMedia19.calibrate(this,it,true)}}
            action("Apply lens correction"){withSource(true){StudioMedia19.calibrate(this,it,false)}}
        }
        18->{second();action("Measure both versions"){withSource{StudioMedia19.compare(this,it)}}}
        22->{edit("roll","Manual roll if there is no sensor trace • degrees","0")
            action("Measure crop"){withSource{StudioMedia19.level(this,it,false)}}
            action("Render levelled copy"){withSource{StudioMedia19.level(this,it,true)}}
            action("Open camera with roll logging"){shoot()}}
        24->{edit("taper","Top inset in percent • negative for bottom","8");edit("lean","Horizontal lean in percent","0")
            action("Correct and save photo"){withSource(true){StudioMedia19.architecture(this,it)}}}
        25->{edit("site","Site name","Site A");choices("period","Compare",listOf("Weekly","Monthly","Every visit"))
            note("Use a new site name for each viewpoint. Start Camera to see the saved reference over the preview.")
            action("Add photo to this site and set reference"){withSource(true){StudioMedia19.site(this,it,0)}}
            action("Open camera with alignment guide"){shoot(ShootMode.PHOTO)}
            action("Save first and latest side by side"){withSource(true){StudioMedia19.site(this,it,1)}}
            action("Build progress time-lapse"){withSource(true){StudioMedia19.site(this,it,2)}}}
        29->{second();action("Measure sync and drift"){withSource{StudioMedia19.sync(this,it,false)}}
            action("Align second video to first audio"){withSource{StudioMedia19.sync(this,it,true)}}}
        31->{for(shape in listOf("Wide","Tall")){
            edit("brand"+shape,shape+" • brand","Develop Uganda");edit("caption"+shape,shape+" • caption")
        }
            action("Render both broadcast versions"){withSource{StudioMedia19.broadcast(this,it)}}
            result("Wide","Review landscape");result("Tall","Review vertical")}
        33->{edit("search","Find a shot","show me a building")
            action("Index selected video on this phone"){withSource{StudioMedia19.scan(this,it,true)}}
            action("Find matching moments"){StudioMedia19.search(this)}}
        34->{
            val archive=DevelopUgandaTranscriptArchive.all(this)
            if(archive.isEmpty())note("Confirm a transcript in Review first.")
            action("Open Review"){ReviewSource.open(this,p)}
            val entry=archive.firstOrNull{it.takeId==get("take")} ?:archive.firstOrNull()
            if(entry!=null){
                action("Take   /   "+entry.takeId){choose("Confirmed transcript",archive.map{it.takeId}){set("take",archive[it].takeId);go(34)}}
                val key="order"+entry.takeId
                val order=edit(key,"Line numbers in playback order • gaps between lines are removed",entry.cues.indices.joinToString(","){(it+1).toString()},true)
                action("Remove filler-only cues"){order.setText(entry.cues.mapIndexedNotNull{j,c->if(c.text.lowercase().trim(' ','.',',','!') in listOf("um","uh","ah","erm","hmm","mm","eh","er"))null else j+1}.joinToString(","))}
                action("Export sentence edit"){val s=order.text.toString();task{StudioMedia19.edit(this,entry,s)}}
                entry.cues.forEachIndexed{j,c->action((j+1).toString()+"   "+c.text){IslandMarks.jump(this,entry.videoUri,c.startMs)}}
            }
        }
        35->{choices("mask","Cover",listOf("Faces","Plate","Screen","Document"))
            choices("maskStyle","Redaction",listOf("Solid","Blur"))
            edit("rect","Starting centre X, Y, width, height in percent","50,50,35,25")
            note("Masks are sampled. Review the full copy before sharing. A lost target can obscure the whole frame.")
            action("Render redacted copy"){withSource{StudioMedia19.mask(this,it)}}}
        36->{choices("mixMode","Audio processing",listOf("Six bands","Learn from samples"))
            val learn=get("mixMode")=="Learn from samples"
            note(if(learn)"Add two or more isolated audio examples. The first six seconds of each train a local frequency mask. The estimate is mono and overlapping sources may leak through." else "Approximate equalisation • overlapping sounds cannot be independently isolated.")
            StudioMedia19.bands.forEach{key->
                edit(key,key+"   /   gain in dB • −18 to +9","0")
                if(learn)action(if(uri("ref"+key)==null)"Add "+key+" example" else "Replace "+key+" example"){pick("ref"+key,"audio/*")}
            }
            action("Export mixed audio with original video"){withSource{StudioMedia19.mix(this,it)}}}
        37->{action("Check HDR and remux original signal"){withSource{StudioMedia19.hdr(this,it)}}
            action("Make SDR comparison"){
                val u=source()
                if(u!=null)ClarityExport.Task(this,u,ClarityStyle()){r->r.onSuccess{set("SDR",it.toString());status("SDR copy saved")}.onFailure{status(it.message ?: "SDR export failed")}}.start() else pick()
            }
            result("HDR","Play HDR");result("SDR","Play SDR")}
        39->{edit("project","Project","Field");choices("network","Send when",listOf("Wi-Fi only","Any connection"))
            action("Generate review proxy"){withSource{StudioMedia19.proxy(this,it)}}
            result("proxy","Review proxy")
            action("Queue proxy to configured destination"){
                val dest=DevelopUgandaDeliveryQueue.configuredDestination(this)
                val u=uri("proxy")
                if(EngineIndex.on(this,p,78) && get("copy35").isNotBlank() && get("proxyFor")==get("copy35") && get("e20.approved78")!=get("copy35"))
                    status("Open Camera Engine 78 and review the mask export before delivery")
                else if(dest==null || u==null || get("proxyFor")!=source()?.toString())status("Configure delivery and make a proxy for this clip first.")
                else android.app.AlertDialog.Builder(this).setTitle("Send proxy?").setMessage(dest.label+" • "+get("network","Wi-Fi only")).setNegativeButton("Cancel",null).setPositiveButton("Queue"){_,_->
                    task{
                        val policy=if(get("network")=="Any connection")DevelopUgandaDeliveryNetworkPolicy.ANY_CONNECTION else DevelopUgandaDeliveryNetworkPolicy.WIFI_ONLY
                        DevelopUgandaDeliveryQueue.enqueue(this,u,get("project","Field").replace(Regex("[^A-Za-z0-9_-]"),"_")+"_proxy.mp4",p,dest,policy,false,false)
                        "Proxy queued • master stays local"
                    }
                }.show()
            }
            action("Open delivery queue"){startActivity(Intent(this,DevelopUgandaDeliveryQueueActivity::class.java))}
        }
        40->{if(Build.VERSION.SDK_INT<28){note("Content Credentials require Android 9 or later");return}
        note("Use a C2PA-compatible ES256 certificate chain and private key in PKCS#12. Signing is optional. No key is stored.")
            action("Inspect embedded credentials"){withSource{StudioCredentials19.run(this,it,null,null)}}
            choices("claim","Declare an action you performed",listOf("Edited","Captured"))
            val pass=edit("pass","PKCS#12 password",mask=true)
            action("Choose credential and sign a new copy"){
                val u=source()
                if(u==null)pick("source","*/*") else credential{cert->
                    val pw=pass.text.toString().toCharArray();pass.text.clear()
                    task{try{StudioCredentials19.run(this,u,cert,pw)}finally{pw.fill(' ')}}
                }
            }}
    }
    if(i in listOf(22,25,29,34,35,36))result("copy"+i,"Review saved video")
}

internal object StudioMedia19{
    val bands=listOf("Speech","Wind","Traffic","Machinery","Music","Crowd")
    private fun fmt(n:Double)=String.format(Locale.US,"%.5f",n)
    private fun input(c:Context,u:Uri)=if(u.scheme=="content")FFmpegKitConfig.getSafParameterForRead(c,u) else requireNotNull(u.path)
    private fun ff(args:List<String>){
        val job=FFmpegKit.executeWithArguments((listOf("-y","-hide_banner","-loglevel","error")+args).toTypedArray())
        check(ReturnCode.isSuccess(job.returnCode)){"Render unavailable • "+job.allLogsAsString.takeLast(240)}
    }
    private val encode=listOf("-c:v","mpeg4","-q:v","3","-pix_fmt","yuv420p","-c:a","aac")
    private fun render(a:FieldStudioActivity,key:String,args:List<String>,name:String="DU_Field"):Uri{
        val job=IslandActivityCentre.begin("Rendering "+name,a.p)
        val tmp=File.createTempFile("f19",".mp4",a.cacheDir)
        try{
            ff(args+listOf("-movflags","+faststart",tmp.path))
            check(ClarityExport.info(a,Uri.fromFile(tmp)).duration>0)
            val u=ClarityExport.publish(a,tmp,name);a.set(key,u.toString())
            StudioLive19.add(a,a.p,0,"Saved "+name)
            IslandActivityCentre.end(job,"Copy saved")
            return u
        }catch(e:Throwable){IslandActivityCentre.end(job,"Export failed");throw e}finally{tmp.delete()}
    }
    fun photo(c:Context,u:Uri,limit:Int=2800):Bitmap{
        fun stream()=requireNotNull(c.contentResolver.openInputStream(u))
        val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        stream().use{BitmapFactory.decodeStream(it,null,opt)}
        opt.inJustDecodeBounds=false
        while(max(opt.outWidth,opt.outHeight)/opt.inSampleSize.coerceAtLeast(1)>limit)opt.inSampleSize=opt.inSampleSize.coerceAtLeast(1)*2
        val b=stream().use{requireNotNull(BitmapFactory.decodeStream(it,null,opt)){"Cannot decode photo"}}
        val angle=runCatching{stream().use{ExifInterface(it).rotationDegrees}}.getOrDefault(0)
        if(angle==0)return b
        return Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{postRotate(angle.toFloat())},true).also{if(it!=b)b.recycle()}
    }
    fun savePhoto(c:Context,b:Bitmap?,file:File?=null):Uri{
        val name="DU_Field_"+System.currentTimeMillis()+".jpg"
        val r=c.contentResolver
        val u=if(Build.VERSION.SDK_INT>=29)requireNotNull(r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,ContentValues().apply{
            put("_display_name",name);put("mime_type","image/jpeg");put("relative_path","Pictures/develop.uganda");put("is_pending",1)
        })) else Uri.fromFile(File(c.getExternalFilesDir(Environment.DIRECTORY_PICTURES),name))
        try{
            requireNotNull(r.openOutputStream(u)).use{out->if(file!=null)file.inputStream().use{it.copyTo(out)} else check(requireNotNull(b).compress(Bitmap.CompressFormat.JPEG,98,out))}
            if(Build.VERSION.SDK_INT>=29)r.update(u,ContentValues().apply{put("is_pending",0)},null,null)
            return u
        }catch(e:Exception){runCatching{r.delete(u,null,null)};throw e}
    }
    fun calibrate(a:FieldStudioActivity,u:Uri,sample:Boolean):String{
        val key="gain"+a.get("lens","Main")
        if(sample){
            val b=photo(a,u,640);val (r,g)=StudioLive19.analyse(b).cast;b.recycle()
            a.set(key,""+r+","+g);return "Neutral gains R "+fmt(r.toDouble())+"   B "+fmt(g.toDouble())
        }
        val gains=a.get(key).split(",").mapNotNull{it.toFloatOrNull()};require(gains.size==2){"Sample a neutral target for this lens first"}
        val b=photo(a,u);val out=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888)
        val matrix=ColorMatrix().apply{setScale(gains[0],1f,gains[1],1f)}
        Canvas(out).drawBitmap(b,0f,0f,Paint().apply{colorFilter=ColorMatrixColorFilter(matrix)})
        savePhoto(a,out);b.recycle();out.recycle();return "Colour matched copy saved"
    }
    fun architecture(a:FieldStudioActivity,u:Uri):String{
        val b=photo(a,u);val w=b.width.toFloat();val h=b.height.toFloat()
        val t=a.num("taper",8).coerceIn(-35,35)*w/100;val l=a.num("lean",0).coerceIn(-18,18)*w/100
        val top=max(t,0f);val bottom=max(-t,0f);val margin=abs(l)
        require(max(top,bottom)+margin<w*.46f){"Reduce inset or lean"}
        val src=floatArrayOf(top+margin+l,0f,w-top-margin+l,0f,w-bottom-margin-l,h,bottom+margin-l,h)
        val dst=floatArrayOf(0f,0f,w,0f,w,h,0f,h)
        val m=Matrix();require(m.setPolyToPoly(src,0,dst,0,4))
        val out=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b,m,Paint(Paint.FILTER_BITMAP_FLAG));savePhoto(a,out);out.recycle();b.recycle()
        return "Corrected photo saved • master retained"
    }
    fun site(a:FieldStudioActivity,u:Uri,mode:Int):String{
        val key="site."+a.get("site","Site A")
        val series=JSONArray(a.get(key,"[]"))
        if(mode==0){
            val ex=requireNotNull(a.contentResolver.openInputStream(u)).use{ExifInterface(it)}
            val stamp=ex.dateTimeOriginal ?:System.currentTimeMillis()
            val pose=listOfNotNull(ex.latLong?.joinToString(", ") {fmt(it)},ex.getAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION)?.let{"Heading "+it},ex.getAttribute(ExifInterface.TAG_DIGITAL_ZOOM_RATIO)?.let{"Zoom "+it}).joinToString(" • ")
            val file=File(a.filesDir,"site19-"+System.nanoTime()+".jpg")
            val b=photo(a,u,1920)
            file.outputStream().use{check(b.compress(Bitmap.CompressFormat.JPEG,96,it))};b.recycle()
            val ref=Uri.fromFile(file).toString();series.put(JSONObject().put("t",stamp).put("u",ref))
            a.set(key,series.toString());a.set("reference",ref);a.set("pose",pose)
            return "Reference saved • "+series.length()+" visits\n"+pose.ifBlank{"Position and direction missing in EXIF"}
        }
        val visits=List(series.length()){series.getJSONObject(it)}.sortedBy{it.getLong("t")}
        val period=when(a.get("period","Weekly")){"Weekly"->7;"Monthly"->30;else->0}
        val use=if(mode==1 || period==0)visits else visits.distinctBy{it.getLong("t")/(period*86400000L)}
        require(use.size>1){"Add photos from at least two different periods"}
        val temp=tempDir(a)
        try{
            val out=Bitmap.createBitmap(1920,1080,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(out)
            val shots=if(mode==1)listOf(use.first(),use.last()) else use
            shots.forEachIndexed{i,obj->
                val b=photo(a,Uri.parse(obj.getString("u")),1920)
                val width=if(mode==1)960 else 1920
                val src=RectF(0f,0f,b.width.toFloat(),b.height.toFloat())
                val x=if(mode==1)i*960f else 0f
                val m=Matrix().apply{setRectToRect(src,RectF(x,0f,x+width,1080f),Matrix.ScaleToFit.CENTER)}
                if(mode!=1)canvas.drawColor(Color.BLACK)
                canvas.drawBitmap(b,m,Paint(2));b.recycle()
                canvas.drawText(java.text.SimpleDateFormat("dd MMM yyyy",Locale.UK).format(java.util.Date(obj.getLong("t"))),x+40,1030f,Paint(1).apply{color=-1;textSize=38f})
                if(mode==2)File(temp,"%05d.jpg".format(Locale.US,i)).outputStream().use{out.compress(Bitmap.CompressFormat.JPEG,94,it)}
            }
            if(mode==1)savePhoto(a,out) else render(a,"copy25",listOf("-framerate","2","-i",File(temp,"%05d.jpg").path,"-r","24")+encode,"DU_Progress")
            out.recycle();return "Saved comparison • "+shots.size+" dates"
        }finally{temp.deleteRecursively()}
    }
    private fun tempDir(c:Context)=File(c.cacheDir,"studio-"+System.nanoTime()).apply{check(mkdir())}
    private fun frame(r:MediaMetadataRetriever,ms:Long,w:Int,h:Int):Bitmap{
        val b=if(Build.VERSION.SDK_INT>=27)r.getScaledFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST,w,h) else r.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST)
        requireNotNull(b){"No decoded picture at "+ms+" ms"}
        return Bitmap.createScaledBitmap(b,w,h,true).also{if(b!==it)b.recycle()}
    }
    fun compare(a:FieldStudioActivity,u:Uri):String{
        fun read(v:Uri):String{
            val meta=ClarityExport.info(a,v)
            val r=MediaMetadataRetriever()
            try{
                r.setDataSource(a,v);val b=frame(r,meta.duration/2,640,360);val next=frame(r,meta.duration/2+45,640,360)
                val s=StudioLive19.analyse(b);val d=IslandAnalysis.read(b).detail
                var motion=0
                for(y in 0 until 360 step 8)for(x in 0 until 640 step 8)motion+=abs(Color.green(b.getPixel(x,y))-Color.green(next.getPixel(x,y)))
                b.recycle();next.recycle()
                return meta.summary+"\nDetail "+d+"/100 • noise "+s.noise+" • motion Δ "+motion/3600+" • "+(if(d<30)"check focus / blur" else "visible edges")+"\nClipped "+s.white+"% • shadows "+s.shadow+"%\nStrong edges "+s.edge+"‰ • block Δ "+s.block
            }finally{r.release()}
        }
        return "Midpoint estimates\nOriginal   "+read(u)+"\nSecond   "+read(requireNotNull(a.uri("second")){"Choose a second clip"})
    }
    private fun index(c:Context)=c.duSharedPreferences("studio19.labels",Context.MODE_PRIVATE)
    fun scan(a:FieldStudioActivity,u:Uri,labels:Boolean):String{
        val meta=ClarityExport.info(a,u)
        val arr=JSONArray()
        val rows=StudioLive19.events(a,a.p,u).toMutableList()
        val labeler=if(labels)ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) else null
        val r=MediaMetadataRetriever()
        try{
            r.setDataSource(a,u)
            val tick=max(if(labels)2000L else 700L,meta.duration/220)
            var prev:Bitmap?=null
            for(ms in 0L until meta.duration step tick){
                val b=frame(r,ms,320,240)
                if(labeler!=null){
                    val words=Tasks.await(labeler.process(InputImage.fromBitmap(b,0))).filter{it.confidence>.55f}.joinToString(" "){it.text.lowercase()}
                    if(words.isNotBlank())arr.put(JSONArray().put(ms).put(words))
                }else{
                    val s=StudioLive19.analyse(b);val d=IslandAnalysis.read(b).detail
                    val previous=prev
                    val moved=previous!=null && (0 until 300).count{val x=(it*13)%320;val y=(it*23)%240;abs(Color.green(previous.getPixel(x,y))-Color.green(b.getPixel(x,y)))>40}>150
                    val flags=listOfNotNull(if(d<23)"Check focus" else null,if(s.white>8)"Bright clipping" else null,if(s.shadow>50)"Deep shadow" else null,if(moved)"Motion / cut" else null)
                    if(flags.isNotEmpty())rows+=ms to flags.joinToString(" • ")
                }
                prev?.recycle();prev=b
            }
            prev?.recycle()
        }finally{r.release();labeler?.close()}
        if(labels){index(a).edit().putString(u.toString(),arr.toString()).apply();return "Indexed "+arr.length()+" moments • now search"}
        val ex=MediaExtractor()
        try{
            ex.setDataSource(a,u,null)
            val track=(0 until ex.trackCount).first{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true}
            ex.selectTrack(track)
            val times=mutableListOf<Long>()
            while(ex.sampleTime>=0 && times.size<300000){times.add(ex.sampleTime);if(!ex.advance())break}
            times.sort()
            val limit=(2_000_000.0/meta.fps.coerceAtLeast(10f)).toLong()
            for(j in 1 until times.size)if(times[j]-times[j-1]>limit)rows+=times[j]/1000 to "Long frame interval"
        }finally{ex.release()}
        if(meta.audio) {
            val tmp=File.createTempFile("levels",".pcm",a.cacheDir)
            try{
                ff(listOf("-i",input(a,u),"-vn","-ar","16000","-ac","1","-f","s16le",tmp.path))
                java.io.DataInputStream(tmp.inputStream().buffered()).use{stream->
                    var pos=0L
                    val buf=ByteArray(16000)
                    var muted=0
                    while(pos+buf.size<=tmp.length()){
                        stream.readFully(buf)
                        var peak=0;var near=0
                        for(j in buf.indices step 2){
                            val value=abs((buf[j+1].toInt() shl 8) or (buf[j].toInt() and 255))
                            if(value>=32600)near++
                            peak=max(peak,value)
                        }
                        if(near>=3)rows+=pos/32 to "Near-clipped audio"
                        muted=if(peak<60)muted+1 else 0
                        if(muted==6)rows+=max(0L,pos/32-2500L) to "Check silence"
                        pos+=buf.size
                    }
                }
            }finally{tmp.delete()}
        }
        StudioLive19.save(a,u,rows.distinct().sortedBy{it.first})
        return "Found "+rows.distinct().size+" checks • tap Refresh readings"
    }
    fun search(a:FieldStudioActivity){
        val aliases=mapOf("people" to "person","man" to "person","woman" to "person","cars" to "car","tower" to "building","house" to "building","road" to "street")
        val terms=a.get("search","show me a building").lowercase().split(Regex("[^a-z]+")).filter{it.length>2 && it !in listOf("show","find","with","where","the","video","clip","shot","there","was","when","for","look")}.flatMap{listOfNotNull(it,aliases[it])}
        val hits=mutableListOf<Triple<String,Long,String>>()
        index(a).all.forEach{(k,v)->
            val arr=JSONArray(v as String)
            for(i in 0 until arr.length()){
                val t=arr.getJSONArray(i);val label=t.getString(1)
                if(terms.any{it in label})hits+=Triple(k,t.getLong(0),label)
            }
        }
        if(hits.isEmpty())a.status("No matching samples. Index a clip or try a shorter phrase.")
        else a.choose("Matching moments",hits.map{StudioLive19.time(it.second)+"  "+it.third}){val h=hits[it];IslandMarks.jump(a,Uri.parse(h.first),h.second)}
    }
    fun edit(a:FieldStudioActivity,entry:DevelopUgandaTranscriptArchiveEntry,order:String):String{
        val clips=order.split(",").map{entry.cues[it.trim().toInt()-1]}
        require(clips.isNotEmpty())
        val graph=StringBuilder()
        for((i,c) in clips.withIndex()){
            val range="start="+fmt(c.startMs/1000.0)+":end="+fmt(c.endMs/1000.0)
            graph.append("[0:v]trim="+range+",setpts=PTS-STARTPTS[v"+i+"];[0:a]atrim="+range+",asetpts=PTS-STARTPTS[a"+i+"];")
        }
        clips.indices.forEach{graph.append("[v"+it+"][a"+it+"]")}
        graph.append("concat=n="+clips.size+":v=1:a=1[v][a]")
        render(a,"copy34",listOf("-i",input(a,entry.videoUri),"-filter_complex",graph.toString(),"-map","[v]","-map","[a]","-r",ClarityExport.info(a,entry.videoUri).fps.roundToInt().takeIf{it in 1..60}?.toString() ?: "30")+encode)
        return "Saved "+clips.size+" lines"
    }
    fun mix(a:FieldStudioActivity,u:Uri):String{
        if(a.get("mixMode")=="Learn from samples"){
            val dir=tempDir(a)
            fun decode(src:Uri,name:String,reference:Boolean):File{
                val f=File(dir,name+".raw")
                ff(listOf("-i",input(a,src))+(if(reference)listOf("-t","6") else emptyList())+listOf("-vn","-ac","1","-ar","24000","-f","s16le",f.path))
                return f
            }
            try{
                val refs=bands.mapNotNull{k->a.uri("ref"+k)?.let{decode(it,k,true) to a.num(k,0).coerceIn(-18,9)}}
                require(refs.size>=2){"Choose at least two individual sound examples"}
                val output=File(dir,"mix.pcm")
                StudioSound19.process(refs,decode(u,"source",false),output)
                render(a,"copy36",listOf("-i",input(a,u),"-f","s16le","-ar","24000","-ac","1","-i",output.path,"-map","0:v:0","-map","1:a:0","-c:v","copy","-c:a","aac"),"DU_Location")
                return "Saved mono mix from "+refs.size+" learned profiles"
            }finally{dir.deleteRecursively()}
        }
        val hz=listOf(2500,65,170,450,8000,1100)
        val filter=bands.mapIndexed{i,k->"equalizer=f="+hz[i]+":width_type=o:width=1:g="+a.num(k,0).coerceIn(-18,9)}.joinToString(",")+",alimiter=limit=0.94"
        require(ClarityExport.info(a,u).audio){"No audio stream"}
        render(a,"copy36",listOf("-i",input(a,u),"-af",filter,"-c:a","aac","-c:v","copy"))
        return "Audio mix saved"
    }
    fun proxy(a:FieldStudioActivity,u:Uri):String{
        render(a,"proxy",listOf("-i",input(a,u),"-vf","scale=640:640:force_original_aspect_ratio=decrease:force_divisible_by=2","-c:v","mpeg4","-b:v","760k","-c:a","aac","-b:a","80k"),"DU_Proxy")
        a.set("proxyFor",u.toString());return "Review proxy saved • ready to check"
    }
    fun hdr(a:FieldStudioActivity,u:Uri):String{
        val source=HdrRecordingFile.inspect(a,u)
        require("HDR" in source){"No confirmed HDR signal • "+source}
        val copy=render(a,"HDR",listOf("-i",input(a,u),"-map","0:v:0","-map","0:a?","-c","copy"),"DU_HDR")
        val output=HdrRecordingFile.inspect(a,copy)
        return "Input "+source+"\nCopy "+output
    }
    fun reframe(a:FieldStudioActivity,u:Uri):String{
        val ratio=when(a.get("aspect")){"16:9"->"16/9";"1:1"->"1";else->"9/16"}
        render(a,"crop",listOf("-i",input(a,u),"-vf","crop='2*trunc(min(iw,ih*"+ratio+")/2)':'2*trunc(min(ih,iw/("+ratio+"))/2)'")+encode)
        return "Centred version saved"
    }
    fun broadcast(a:FieldStudioActivity,u:Uri):String{
        for(shape in listOf("Wide","Tall")){
            val w=if(shape=="Wide")1280 else 720;val h=if(w==1280)720 else 1280
            val temp=File.createTempFile("branding",".png",a.cacheDir)
            try{
                val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                val ink=Paint(1).apply{textSize=32f;color=-1}
                val c=Canvas(b)
                fun draw(s:String,y:Float){val size=ink.textSize;ink.textSize*=min(1f,(w-92)/ink.measureText(s).coerceAtLeast(1f));c.drawText(s,46f,y,ink);ink.textSize=size}
                draw(a.get("brand"+shape,"Develop Uganda"),70f);draw(a.get("caption"+shape),h-80f)
                temp.outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)};b.recycle()
                val graph="[0:v]scale="+w+":"+h+":force_original_aspect_ratio=increase,crop="+w+":"+h+"[r];[r][1:v]overlay=0:0:repeatlast=1[v]"
                render(a,shape,listOf("-i",input(a,u),"-i",temp.path,"-filter_complex",graph,"-map","[v]","-map","0:a?")+encode,"DU_"+shape)
            }finally{temp.delete()}
        }
        return "Both programme copies saved"
    }
    fun sync(a:FieldStudioActivity,u:Uri,apply:Boolean):String{
        val v=requireNotNull(a.uri("second")){"Select the other take"}
        fun envelope(uri:Uri):DoubleArray{
            val temp=File.createTempFile("sync",".pcm",a.cacheDir)
            try{
                ff(listOf("-i",input(a,uri),"-t","600","-vn","-ac","1","-ar","2000","-f","s16le",temp.path))
                val bytes=temp.readBytes()
                val pcm=java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                val rms=DoubleArray(pcm.remaining()/20){sqrt((1..20).sumOf{pcm.get().toDouble().pow(2)}/20)}
                return DoubleArray(rms.size){if(it==0)0.0 else ln(1+rms[it])-ln(1+rms[it-1])}
            }finally{temp.delete()}
        }
        val x=envelope(u);val y=envelope(v)
        val len=min(x.size,y.size)
        require(len>=400){"Need four seconds of shared sound"}
        val width=min(1200,len/3)
        fun lag(start:Int):Pair<Int,Double>{
            var best=-1.0;var result=0
            for(offset in -min(3000,len/3)..min(3000,len/3)){
                var cross=0.0;var xx=0.0;var yy=0.0;var count=0
                for(j in start until start+width){
                    val k=j+offset;if(k !in y.indices)continue
                    cross+=x[j]*y[k];xx+=x[j]*x[j];yy+=y[k]*y[k];count++
                }
                val score=cross/sqrt(max(1e-8,xx*yy))
                if(score>best && count>width/2){best=score;result=offset}
            }
            require(best>.22){"No confident common sound • use a shared clap"}
            return result to best
        }
        val start=len/6;val end=len-width-start
        val early=lag(start);val late=lag(end)
        val speed=1+(late.first-early.first).toDouble()/(end-start)
        val offset=(early.first-(speed-1)*(start+width/2))/100
        val report="Offset "+fmt(offset)+" s • drift "+fmt((speed-1)*1000)+" ms/s • correlation "+fmt(min(early.second,late.second))
        if(!apply)return report
        require(abs(speed-1)<.03){"Drift too large to align reliably"}
        render(a,"copy29",listOf("-ss",fmt(max(0.0,offset)),"-i",input(a,v),"-ss",fmt(max(0.0,-offset/speed)),"-i",input(a,u),"-map","0:v","-map","1:a:0","-vf","setpts=(PTS-STARTPTS)/"+fmt(speed)+",scale=854:-2","-shortest")+encode,"DU_Sync")
        return report+"\nAligned proxy saved"
    }
    fun mask(a:FieldStudioActivity,u:Uri):String{
        val meta=ClarityExport.info(a,u)
        val faces=a.get("mask","Faces")=="Faces"
        val detector=if(faces)FaceDetection.getClient(FaceDetectorOptions.Builder().enableTracking().build()) else null
        val gaps20=mutableListOf<Long>()
        var previousCount=0
        val point=a.get("rect","50,50,35,25").split(",").map{it.trim().toFloat().coerceIn(1f,100f)/100f}
        require(point.size==4)
        val graph=mutableListOf<String>()
        val r=MediaMetadataRetriever()
        val w=if(meta.w>meta.h)400 else 300;val h=(w.toLong()*meta.h/meta.w).toInt().coerceAtLeast(20)
        try{
            r.setDataSource(a,u)
            var tracker:ClipPointTracker?=null
            for(ms in 0L until meta.duration step 200L){
                val b=frame(r,ms,w,h)
                val areas=if(detector!=null)Tasks.await(detector.process(InputImage.fromBitmap(b,0))).map{RectF(it.boundingBox).apply{inset(-width()*.42f,-height()*.48f)}} else {
                    val pos=if(tracker==null){tracker=ClipPointTracker(b,point[0],point[1]);point[0] to point[1]}else tracker.next(b)
                    if(pos==null)listOf(RectF(0f,0f,w.toFloat(),h.toFloat())) else listOf(RectF((pos.first-point[2]*.62f)*w,(pos.second-point[3]*.62f)*h,(pos.first+point[2]*.62f)*w,(pos.second+point[3]*.62f)*h))
                }
                if(areas.isEmpty() || areas.size<previousCount || (!faces && areas.any{it.width()>=w}))gaps20.add(ms)
                previousCount=areas.size
                b.recycle()
                for(rect in areas){
                    rect.intersect(0f,0f,w.toFloat(),h.toFloat())
                    graph+="drawbox=x=iw*"+fmt(rect.left.toDouble()/w)+":y=ih*"+fmt(rect.top.toDouble()/h)+":w=iw*"+fmt(rect.width().toDouble()/w)+":h=ih*"+fmt(rect.height().toDouble()/h)+":color=black:t=fill:enable='between(t,"+fmt(ms/1000.0-.12)+","+fmt(ms/1000.0+.32)+")'"
                }
            }
        }finally{r.release();detector?.close()}
        require(graph.isNotEmpty()){"No faces found. Use a manual region."}
        val file=File.createTempFile("mask",".txt",a.cacheDir)
        try{
            val blur=a.get("maskStyle")=="Blur"
            val filter=if(blur)"[0:v]split=3[base][copy][m];[copy]boxblur=luma_radius=24:luma_power=3:chroma_radius=12[soft];[m]format=gray,lut=y=0,"+
                graph.joinToString(",").replace("color=black","color=white")+"[matte];[base][soft][matte]maskedmerge[out]" else graph.joinToString(",")
            file.writeText(filter)
            val args=if(blur)listOf("-/filter_complex",file.path,"-map","[out]","-map","0:a?") else listOf("-/filter:v",file.path)
            render(a,"copy35",listOf("-i",input(a,u))+args+encode,"DU_Redacted")
            a.set("reviewGaps",if(gaps20.isEmpty())"" else gaps20.size.toString()+" uncertain samples • "+gaps20.take(30).joinToString("  "){StudioLive19.time(it)})
            a.set("e20.approved78","")
            a.set("e20.opened78","")
        }finally{file.delete()}
        return "Redacted copy saved • inspect every frame before sharing"
    }
    fun level(a:FieldStudioActivity,u:Uri,apply:Boolean):String{
        val meta=ClarityExport.info(a,u)
        val trace=StudioRoll19.load(a,u)
        val maxAngle=if(trace.isEmpty())abs(a.num("roll",0).coerceIn(-40,40)).toDouble() else trace.maxOf{abs(it.second)}
        val rad=maxAngle*PI/180
        val scale=cos(rad)+sin(rad)*max(meta.w.toDouble()/meta.h,meta.h.toDouble()/meta.w)
        val report="Maximum "+fmt(maxAngle)+"° • crop "+((1-1/scale)*100).roundToInt()+"% per dimension • "+trace.size+" sensor samples"
        if(!apply)return report
        val angle=if(trace.isEmpty())fmt(-a.num("roll",0).coerceIn(-40,40)*PI/180) else trace.joinToString("+"){(ms,d)->"("+fmt(-d*PI/180)+")*between(t,"+fmt(ms/1000.0)+","+fmt(ms/1000.0+.09999)+")"}
        val vf="rotate='"+angle+"':bilinear=1,crop=2*trunc(iw/"+fmt(scale)+"/2):2*trunc(ih/"+fmt(scale)+"/2)"
        render(a,"copy22",listOf("-i",input(a,u),"-vf",vf)+encode,"DU_Level")
        return report+"\nLevelled copy saved"
    }
}
