package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.ContentValues
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.exifinterface.media.ExifInterface
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.*
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.*

internal object Vision32 {
    data class Reading(val sharp:Int,val mean:Int,val clip:Int,val small:IntArray){
        fun change(other:Reading?)=if(other==null)0 else small.indices.sumOf{abs(small[it]-other.small[it])}/small.size
        fun score(motion:Int,eyes:Int=50)= (sharp.coerceAtMost(50)+30-abs(mean-124)/5-clip/2+eyes/5-motion/3).coerceIn(0,100)
    }
    fun read(b:Bitmap):Reading {
        val mini=Bitmap.createScaledBitmap(b,96,64,true)
        val pixels=IntArray(6144);mini.getPixels(pixels,0,96,0,0,96,64)
        if(mini!==b)mini.recycle()
        var sharp=0;var clip=0;var sum=0
        for(i in pixels.indices){
            val v=FieldLevels9732.luma(pixels[i]);pixels[i]=v;sum+=v
            if(v<6||v>249)clip++
            if(i>=96 && i%96!=0)sharp+=abs(v-pixels[i-96])+abs(v-pixels[i-1])
        }
        return Reading(sharp/pixels.size,sum/pixels.size,100*clip/pixels.size,pixels)
    }
    fun faces(b:Bitmap):List<Face>{
        val detector=FaceDetection.getClient(FaceDetectorOptions.Builder().setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL).build())
        return try{Tasks.await(detector.process(InputImage.fromBitmap(b,0)),10,TimeUnit.SECONDS)}finally{detector.close()}
    }
    fun scene(b:Bitmap,people:Boolean):String{
        val labels=runCatching{
            val client=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
            try{Tasks.await(client.process(InputImage.fromBitmap(b,0)),10,TimeUnit.SECONDS).take(6).map{it.text.lowercase()}}finally{client.close()}
        }.getOrDefault(emptyList())
        val tags=mutableListOf<String>()
        if(read(b).mean<68)tags.add("Low light")
        if(people)tags.add("Portrait")
        for((name,words) in listOf("Food" to "food fruit dish cuisine meal vegetable", "Document" to "paper text document receipt book",
            "Sunset" to "sunset dusk sunrise","Building" to "building architecture tower skyscraper house","Landscape" to "landscape mountain beach nature forest lake")){
            if(words.split(' ').any{it in labels})tags.add(name)
        }
        return tags.ifEmpty{labels.take(2)}.joinToString("  ·  ").ifEmpty{"Scene uncertain"}
    }
    fun mask(b:Bitmap):FloatArray?=runCatching{
        val client=Segmentation.getClient(SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build())
        try{
            val m=Tasks.await(client.process(InputImage.fromBitmap(b,0)),12,TimeUnit.SECONDS)
            require(m.width==b.width && m.height==b.height)
            FloatArray(m.width*m.height).also{m.buffer.apply{rewind()}.asFloatBuffer().get(it)}
        }finally{client.close()}
    }.getOrNull()
    fun paper(b:Bitmap,corners:FloatArray?=null):Bitmap{
        val w=b.width;val h=b.height
        val p=corners?:FloatArray(8);val best=IntArray(4){Int.MAX_VALUE}
        val minY=(read(b).mean+25).coerceIn(135,213)
        if(corners==null)for(y in 2 until h-2 step 2)for(x in 2 until w-2 step 2){
            val c=b.getPixel(x,y)
            if(FieldLevels9732.luma(c)<minY || abs(Color.red(c)-Color.blue(c))>52)continue
            if(FieldLevels9732.luma(b.getPixel(x-2,y))<minY||FieldLevels9732.luma(b.getPixel(x,y+2))<minY)continue
            for(i in 0..3){
                val cost=(if(i==0||i==3)x else w-x)+(if(i<2)y else h-y)
                if(cost<best[i]){best[i]=cost;p[2*i]=x.toFloat();p[2*i+1]=y.toFloat()}
            }
        }
        fun length(i:Int,j:Int)=hypot(p[i]-p[j],p[i+1]-p[j+1])
        val u=max(length(0,2),length(6,4));val v=max(length(0,6),length(2,4))
        require(min(length(0,2),length(6,4))>w*.22 && min(length(0,6),length(2,4))>h*.22)
        for(i in 0..3){
            val j=(i+1)%4;val k=(i+2)%4
            val cross=(p[j*2]-p[i*2])*(p[k*2+1]-p[i*2+1])-(p[j*2+1]-p[i*2+1])*(p[k*2]-p[i*2])
            require(cross>w*h*.02f)
        }
        val m=Matrix();require(m.setPolyToPoly(p,0,floatArrayOf(0f,0f,u,0f,u,v,0f,v),0,4))
        return Bitmap.createBitmap(u.toInt(),v.toInt(),Bitmap.Config.ARGB_8888).also{
            Canvas(it).drawBitmap(b,m,Paint(Paint.FILTER_BITMAP_FLAG))
        }
    }
}

internal class PhotoStudio32(private val a:ComponentActivity){
    private val io=Executors.newSingleThreadExecutor()
    private val window=AlertDialog.Builder(a).create()
    private val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(24,12,24,18);setBackgroundColor(0xff091420.toInt())}
    private val image=ImageView(a).apply{tag="photo32_image";adjustViewBounds=true;maxHeight=a.resources.displayMetrics.heightPixels/3;contentDescription="Edited photograph"}
    private val status=TextView(a).apply{tag="photo32_status";setTextColor(0xff98e9d8.toInt());textSize=15f}
    private var paperPoints:FloatArray?=null
    private var comparison:Button?=null
    private var original:Bitmap?=null
    private var copy:Bitmap?=null
    private var matte:FloatArray?=null
    private var faces=listOf<Rect>()
    private var source=""
    private var mode=0
    private val modes=listOf("Natural portrait","Soft light","Studio","Contour","Window","Monochrome","Document")
    private val defaults=intArrayOf(48,0,30,59,11,100,0)
    private var params=defaults.copyOf()
    @Volatile private var ticket=0
    private fun action(name:String,f:()->Unit)=Button(a).apply{text=name;isAllCaps=false;setOnClickListener{f()};body.addView(this,-1,-2)}
    private fun message(t:String){a.runOnUiThread{if(window.isShowing)status.text=t}}
    fun show(seed:Bitmap?,uri:Uri?=null){
        val open=a.activityResultRegistry.register("photo32_"+java.util.UUID.randomUUID(),ActivityResultContracts.OpenMultipleDocuments()){files->
            if(files.isNotEmpty()&&window.isShowing)load(files.take(8),null)
        }
        action("Choose photo or rank up to 8 burst frames"){open.launch(arrayOf("image/*"))}
        body.addView(status);body.addView(image,-1,-2)
        status.text="Edit a new JPEG up to 1280 px. Originals stay untouched."
        val choose=action("Look   ·   "+modes[0]){}
        choose.setOnClickListener{
            AlertDialog.Builder(a).setItems(modes.toTypedArray()){_,i->mode=i;choose.text="Look   ·   "+modes[i];render()}.show()
        }
        val ab=action("Show original"){}.also{comparison=it}
        ab.setOnClickListener{
            val before=ab.isSelected
            image.setImageBitmap(if(before)copy else original)
            ab.isSelected=!before;ab.text=if(before)"Show original" else "Show edit"
        }
        action("Set document corners"){
            val page=original?:return@action message("Select a photo first")
            val taps=mutableListOf<PointF>()
            val editor=object:android.view.View(a){
                val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                val box=RectF()
                override fun onDraw(canvas:Canvas){
                    val scale=min(width.toFloat()/page.width,height.toFloat()/page.height)
                    val x=(width-page.width*scale)/2;val y=(height-page.height*scale)/2
                    box.set(x,y,width-x,height-y);canvas.drawBitmap(page,null,box,paint)
                    paint.color=0xff6feacd.toInt();paint.strokeWidth=4f
                    taps.forEachIndexed{i,p->
                        canvas.drawCircle(p.x,p.y,12f,paint)
                        if(i>0 || taps.size==4){val t=taps[(i+3)%4];canvas.drawLine(p.x,p.y,t.x,t.y,paint)}
                    }
                }
                override fun onTouchEvent(e:android.view.MotionEvent):Boolean{
                    if(e.action==android.view.MotionEvent.ACTION_UP && box.contains(e.x,e.y)){
                        if(taps.size==4)taps.clear()
                        taps.add(PointF(e.x,e.y));invalidate();performClick()
                    }
                    return true
                }
                override fun performClick():Boolean{super.performClick();return true}
            }
            AlertDialog.Builder(a).setTitle("Tap four corners clockwise from top left").setView(editor)
                .setNeutralButton("Auto"){_,_->paperPoints=null;mode=6;choose.text="Look   ·   Document";render()}
                .setPositiveButton("Apply"){_,_->
                    if(taps.size!=4)return@setPositiveButton message("Select all four corners")
                    paperPoints=FloatArray(8){i->val p=taps[i/2];val box=editor.box
                        if(i%2==0)(p.x-box.left)*page.width/box.width() else (p.y-box.top)*page.height/box.height()}
                    mode=6;choose.text="Look   ·   Document";render()
                }.setNegativeButton("Cancel",null).show()
        }
        val sliders=mutableListOf<SeekBar>()
        for((i,name) in listOf("Portrait light / skin balance","Background blur","Mono red","Mono green","Mono blue","Contrast","Grain").withIndex()){
            val label=TextView(a).apply{setTextColor(Color.WHITE);text="$name   ${params[i]}"};body.addView(label)
            val bar=SeekBar(a).apply{
                max=if(i==5)200 else 100;progress=params[i];contentDescription=name
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(b:SeekBar,v:Int,user:Boolean){params[i]=v;label.text="$name   $v";if(user)render()}
                    override fun onStartTrackingTouch(b:SeekBar){}
                    override fun onStopTrackingTouch(b:SeekBar){}
                })
            };body.addView(bar);sliders.add(bar)
        }
        action("Reset adjustments"){sliders.forEachIndexed{i,b->b.progress=defaults[i]};render()}
        val saveButton=action("Save edited JPEG"){
            val result=copy?:return@action message("Wait for a finished edit")
            io.execute{runCatching{save(result)}.fold({message("Saved a new JPEG in Pictures")},{message("Could not save. Check storage and photo permissions.")})}
        }
        saveButton.tag="photo32_save"
        window.setView(ScrollView(a).apply{addView(body)})
        window.setButton(AlertDialog.BUTTON_NEGATIVE,"Close"){_,_->}
        window.setOnDismissListener{ticket++;open.unregister();io.shutdownNow()}
        window.show()
        if(seed!=null)load(emptyList(),seed) else if(uri!=null)load(listOf(uri),null)
    }
    private fun load(files:List<Uri>,seed:Bitmap?){
        val id=++ticket;original=null;copy=null;paperPoints=null;image.setImageDrawable(null);message("Checking focus, exposure and faces…")
        io.execute{
            runCatching{
                data class Result(val index:Int,val score:Int,val eyes:Int,val motion:Int)
                var prev:Vision32.Reading?=null
                val scores=files.mapIndexed{i,u->
                    val b=decode(u,416);val v=Vision32.read(b)
                    val eyes=runCatching{Vision32.faces(b)}.getOrDefault(emptyList()).flatMap{listOfNotNull(it.leftEyeOpenProbability,it.rightEyeOpenProbability)}
                    val eye=if(eyes.isEmpty())-1 else (100*eyes.average()).toInt()
                    val diff=v.change(prev);prev=v;b.recycle()
                    Result(i,v.score(diff,if(eye<0)50 else eye),eye,diff)
                }.sortedByDescending{it.score}
                val b=seed?:decode(files[scores.first().index],1280)
                val rects=runCatching{Vision32.faces(b).map{it.boundingBox}}.getOrDefault(emptyList())
                val mask=Vision32.mask(b)
                if(mask!=null){
                    val orig=mask.clone()
                    val pixels=IntArray(b.width*b.height)
                    b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
                    for(y in 1 until b.height-1)for(x in 1 until b.width-1){
                        val p=y*b.width+x
                        if(orig[p]<.03f || orig[p]>.97f)continue
                        var norm=0f;var value=0f
                        val luma=FieldLevels9732.luma(pixels[p])
                        for(j in -1..1)for(k in -1..1){
                            val z=p+j*b.width+k
                            val weight=1f/(1+abs(luma-FieldLevels9732.luma(pixels[z]))*.1f)
                            norm+=weight;value+=weight*orig[z]
                        }
                        mask[p]=((value/norm-.5f)*1.24f+.5f).coerceIn(0f,1f)
                    }
                }
                val description=Vision32.scene(b,rects.isNotEmpty())+"   ·   ${b.width} × ${b.height}"+
                    (if(mask==null)"  ·  Depth unavailable" else "")+
                    (if(scores.size>1)"\nBurst  "+scores.joinToString("  "){ "#${it.index+1}  ${it.score}" }+"   ·   Best shown" else "")+
                    (if(scores.any{it.motion>16})"\nScene movement detected. Try 1/250 s or faster for action." else "")
                a.runOnUiThread{if(window.isShowing&&ticket==id){original=b;matte=mask;faces=rects;source=description;render()}}
            }.onFailure{message("Could not read this selection. Try a smaller JPEG burst.")}
        }
    }
    private fun decode(uri:Uri,side:Int):Bitmap{
        val r=a.contentResolver
        val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        r.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,o)}
        require(o.outWidth>0&&o.outHeight>0)
        while(max(o.outWidth,o.outHeight)/o.inSampleSize.coerceAtLeast(1)>side*1.5)o.inSampleSize=o.inSampleSize.coerceAtLeast(1)*2
        o.inJustDecodeBounds=false
        val b=requireNotNull(r.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,o)})
        val exif=runCatching{r.openInputStream(uri)!!.use{ExifInterface(it)}}.getOrNull()
        val scale=min(1f,side.toFloat()/max(b.width,b.height))
        val m=Matrix().apply{if(exif?.isFlipped==true)postScale(-1f,1f);postRotate(exif?.rotationDegrees?.toFloat()?:0f);postScale(scale,scale)}
        return Bitmap.createBitmap(b,0,0,b.width,b.height,m,true)
    }
    private fun save(b:Bitmap){
        val r=a.contentResolver
        val values=ContentValues().apply{
            put("_display_name","DU_Photo_${System.currentTimeMillis()}.jpg");put("mime_type","image/jpeg")
            if(android.os.Build.VERSION.SDK_INT>=29){put("relative_path","Pictures/DU");put("is_pending",1)}
        }
        val uri=requireNotNull(r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
        try{
            r.openOutputStream(uri)!!.use{check(b.compress(Bitmap.CompressFormat.JPEG,96,it))}
            if(android.os.Build.VERSION.SDK_INT>=29)r.update(uri,ContentValues().apply{put("is_pending",0)},null,null)
        }catch(e:Exception){r.delete(uri,null,null);throw e}
    }
    private fun render(){
        val input=original?:return
        val id=++ticket;val controls=params.copyOf();val style=mode;val corners=paperPoints;val regions=faces;val mask=matte
        copy=null;message("Developing…")
        io.execute{
            if(id!=ticket)return@execute
            runCatching{
                val b=if(style==6)Vision32.paper(input,corners) else input
                val w=b.width;val h=b.height
                val pixels=IntArray(w*h);b.getPixels(pixels,0,w,0,0,w,h)
                val blur=if(controls[1]>0 && mask!=null && style!=6){
                    val d=2+controls[1]/5
                    val small=Bitmap.createScaledBitmap(b,max(1,w/d),max(1,h/d),true)
                    val bg=Bitmap.createScaledBitmap(small,w,h,true)
                    IntArray(w*h).also{bg.getPixels(it,0,w,0,0,w,h)}
                }else null
                val k=controls[0]*.01f;val random=java.util.Random(30)
                val sum=(controls[2]+controls[3]+controls[4]).coerceAtLeast(1)
                for(y in 0 until h){
                    if(ticket!=id)return@execute
                    for(x in 0 until w){
                        val i=y*w+x;val c=pixels[i];val l=FieldLevels9732.luma(c)
                        val r=Color.red(c);val g=Color.green(c);val blue=Color.blue(c)
                        val onFace=style<5&&regions.any{it.contains(x,y)}
                        val subject=if(style==6)0f else mask?.get(i)?.coerceIn(0f,1f)?:if(onFace)1f else 0f
                        val skin=if(onFace && r>blue && r>=g*.92f && g>=blue*.8f)k*(1f-abs(l-116)/150f) else 0f
                        val dx=x.toFloat()/w-.5f;val dy=y.toFloat()/h-.42f
                        val light=when(style){
                            1->.23f*(255-l)
                            2->65f*(.72f-dx*dx-dy*dy)
                            3->65f*dx
                            4->76f*(.4f-dx)
                            else->0f
                        }*k*subject*(1f-l/300f)
                        val grain=(random.nextFloat()-.5f)*controls[6]*.55f
                        val mono=if(style==5)(r*controls[2]+g*controls[3]+blue*controls[4]).toFloat()/sum else 0f
                        val background=blur?.get(i)?:0
                        val blend=if(blur==null)0f else ((.92f-subject)*1.23f).coerceIn(0f,1f)*min(1f,controls[1]/15f)
                        fun channel(value:Int,shift:Int):Int{
                            val base=when(style){
                                6->(l-145)*2.4f+155f
                                5->mono
                                else->value+(background.ushr(shift).and(255)-value)*blend+light+
                                    skin*((l-value)*.18f+(144-l)*.1f)
                            }
                            return (128f+(base-128f)*controls[5]*.01f+grain).roundToInt().coerceIn(0,255)
                        }
                        pixels[i]=Color.rgb(channel(r,16),channel(g,8),channel(blue,0))
                    }
                }
                val result=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888)
                a.runOnUiThread{if(id==ticket&&window.isShowing){copy=result;comparison?.isSelected=false;comparison?.text="Show original";image.setImageBitmap(result);status.text=source}}
            }.onFailure{message("No clear page found. Try a white sheet against a dark border.")}
        }
    }
}
