package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

/** Holds scaled reference frames for this session only. */
internal class Panel982(private val a:Activity,source:Bitmap,private val live:Boolean,
                        private val commit:(Map<String,Int>,MonitorCube942?)->Unit){
    private val source=small(source)
    private val src=pixels(this.source)
    private val base=Match982.sample(src)
    internal val dialog=Dialog(a)
    private val work=Executors.newSingleThreadExecutor()
    private val handler=Handler(Looper.getMainLooper())
    private var revision=0
    private var loadId=0
    private var video:AlertDialog?=null
    private val refs=mutableListOf<Ref>()
    var scopesOnly985=false
    var useFrame985:((Bitmap)->Unit)?=null
    private class Ref(val image:Bitmap,var weight:Int=100){
        val stats=Match982.sample(pixels(image))
    }
    private var settings=Match982.Settings()
    private var applying=false
    private var loading=false
    private val mint=0xff82f2d2.toInt()
    private val muted=0xffb0c0d3.toInt()
    private val white=0xfff4f7fc.toInt()
    private val gold=0xffffd487.toInt()
    private val root=column()
    private val body=column()
    private val tray=column()
    private val preview=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
    private val report=label("",muted)
    private lateinit var apply:TextView
    private var current:Bitmap?=null
    val showing get()=dialog.isShowing
    companion object{
        const val PHOTO=9821
        const val VIDEO=9822
        fun small(b:Bitmap):Bitmap{
            val s=min(1.0,440.0/max(b.width,b.height))
            val w=max(1,(s*b.width).roundToInt());val h=max(1,(s*b.height).roundToInt())
            val target=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            val source=if(Build.VERSION.SDK_INT>=26&&b.config==Bitmap.Config.HARDWARE)b.copy(Bitmap.Config.ARGB_8888,false) else b
            Canvas(target).drawBitmap(source,null,Rect(0,0,w,h),Paint(Paint.FILTER_BITMAP_FLAG))
            if(source!==b)source.recycle()
            return target
        }
        fun pixels(b:Bitmap)=IntArray(b.width*b.height).also{b.getPixels(it,0,b.width,0,0,b.width,b.height)}
    }
    private fun dp(n:Int)=(a.resources.displayMetrics.density*n+.5).toInt()
    private fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun box(col:Int,line:Int)=GradientDrawable().apply{
        setColor(col);cornerRadius=dp(17).toFloat();setStroke(dp(1),line)
    }
    private fun label(s:String,c:Int=white,n:Float=13f)=TextView(a).apply{
        text=s;setTextColor(c);textSize=n;setPadding(dp(7),dp(6),dp(7),dp(6))
    }
    private fun bar(parent:LinearLayout)=LinearLayout(a).also{parent.addView(it,-1,-2)}
    private fun btn(row:LinearLayout,text:String,id:String,hot:Boolean=false,action:()->Unit)=label(text,if(hot)mint else white,14f).apply{
        tag="match982.$id";gravity=Gravity.CENTER;minimumHeight=dp(46)
        background=box(if(hot)0xd00e393c.toInt() else 0x60243748,if(hot)0xff549d95.toInt() else 0xff526378.toInt())
        setOnClickListener{if(!applying)action()}
        row.addView(this,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    private fun slider(parent:LinearLayout,title:String,n:Int,id:String,change:(Int)->Unit){
        val row=bar(parent);row.gravity=Gravity.CENTER_VERTICAL
        val name=label("$title  $n%")
        row.addView(name,LinearLayout.LayoutParams(dp(142),-2))
        row.addView(SeekBar(a).apply{
            contentDescription=title;tag="match982.$id";max=100;progress=n
            progressTintList=android.content.res.ColorStateList.valueOf(mint)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){
                    if(user&&!applying){name.text="$title  $p%";change(p);schedule()}
                }
                override fun onStartTrackingTouch(s:SeekBar){}
                override fun onStopTrackingTouch(s:SeekBar){}
            })
        },LinearLayout.LayoutParams(0,dp(44),1f))
    }
    fun show(){
        val dm=a.resources.displayMetrics
        root.setPadding(dp(10),dp(8),dp(10),dp(8))
        root.background=box(0xf309131e.toInt(),0xff51657a.toInt())
        val top=bar(root)
        top.gravity=Gravity.CENTER_VERTICAL
        top.addView(label(if(scopesOnly985)"DU   /   SCOPES" else "DU   /   MATCH\n${base.light}",mint,15f),LinearLayout.LayoutParams(0,-2,1.4f))
        btn(top,"Close","cancel"){dialog.dismiss()}
        apply=btn(top,if(live)"Use live" else "Add layer","apply",true){applyNow()}
        if(scopesOnly985)apply.visibility=View.GONE
        val scroll=ScrollView(a).also{it.addView(body)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        preview.setImageBitmap(source)
        preview.setOnTouchListener{_,e->
            if(e.actionMasked==MotionEvent.ACTION_DOWN)preview.setImageBitmap(source)
            if(e.actionMasked==MotionEvent.ACTION_UP||e.actionMasked==MotionEvent.ACTION_CANCEL)preview.setImageBitmap(current?:source)
            true
        }
        preview.contentDescription="Graded frame. Hold for source"
        val h=(dm.heightPixels*.22).toInt().coerceIn(dp(90),dp(248))
        if(dm.heightPixels>dp(540))root.addView(preview,1,LinearLayout.LayoutParams(-1,h)) else body.addView(preview,-1,h)
        body.addView(label(if(scopesOnly985)"Select a photo or a video frame for comparison. Your grade stays unchanged." else "Hold picture for original   ·   Up to four references",muted))
        bar(body).also{btn(it,"+ Photo","photo",true){pick(PHOTO)};btn(it,"+ Video","video",true){pick(VIDEO)}}
        body.addView(tray)
        body.addView(report)
        val adjust=column();body.addView(adjust)
        fun controls(){
            adjust.removeAllViews()
            slider(adjust,"Strength",settings.strength,"strength"){settings=settings.copy(strength=it)}
            slider(adjust,"Skin guard",settings.skin,"skin"){settings=settings.copy(skin=it)}
            val row=bar(adjust)
            btn(row,if(settings.lighting==1)"Adapt light · On" else "Adapt light · Off","light",settings.lighting==1){
                settings=settings.copy(lighting=1-settings.lighting);controls();schedule()
            }
            btn(row,"Reset","reset"){settings=Match982.Settings();controls();schedule()}
            adjust.addView(label("BALANCE   /   optional",mint))
            slider(adjust,"Auto exposure",settings.expose,"ev"){settings=settings.copy(expose=it)}
            slider(adjust,"Neutralise",settings.neutral,"wb"){settings=settings.copy(neutral=it)}
            slider(adjust,"Shadow lift",settings.shadow,"shadow"){settings=settings.copy(shadow=it)}
            slider(adjust,"Highlight roll",settings.knee,"high"){settings=settings.copy(knee=it)}
        }
        if(!scopesOnly985)controls()
        if(!scopesOnly985)body.addView(label("Skin guard uses hue. Check warm scenery. Near-white pixels may already be clipped. Shadow lift reduces deep colour noise by lowering saturation.",muted))
        if(!scopesOnly985)body.addView(label(if(live)"Replaces this monitor look. Use Film → Print to video to bake a copy. Live effects need Android 13+, SDR and standard preview power." else "Preview uses the normalised source. This becomes the first layer, before existing grades. Check the final frame in Studio.",gold))
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(root);dialog.setOnDismissListener{dispose()}
        dialog.show()
        dialog.window?.apply{
            setBackgroundDrawableResource(android.R.color.transparent)
            setDimAmount(.24f)
            setLayout(min(dp(575),dm.widthPixels-dp(12)),(dm.heightPixels*.93).toInt())
        }
        refreshTray();schedule()
    }
    private fun toast(s:String){Toast.makeText(a,s,Toast.LENGTH_LONG).show()}
    fun dispose(){
        loadId++;revision++;handler.removeCallbacksAndMessages(null)
        video?.dismiss();work.shutdownNow()
        if(dialog.isShowing)dialog.dismiss()
    }
    private fun refreshTray(){
        tray.removeAllViews()
        if(refs.isEmpty()&&!scopesOnly985)tray.addView(label("Add a look or adjust balance below.",gold))
        refs.forEachIndexed{i,r->
            val row=bar(tray);row.gravity=Gravity.CENTER_VERTICAL
            row.addView(ImageView(a).apply{setImageBitmap(r.image);scaleType=ImageView.ScaleType.CENTER_CROP;contentDescription="Reference ${i+1}"},dp(48),dp(48))
            val stats=r.stats
            val pal=column()
            pal.addView(label("${i+1}   ${stats.light}   ·   Key / Low / Mid / High",muted,11f))
            val swatch=bar(pal)
            for(col in listOf(stats.dominant,stats.tone(0),stats.tone(3),stats.tone(6))){
                swatch.addView(View(a).apply{setBackgroundColor(col);contentDescription=String.format(Locale.US,"#%06X",col and 0xffffff)},LinearLayout.LayoutParams(0,dp(16),1f))
            }
            row.addView(pal,LinearLayout.LayoutParams(0,-2,3f))
            btn(row,"Remove","remove$i"){refs.removeAt(i);if(refs.size==1)refs[0].weight=100;refreshTray();schedule()}
            useFrame985?.let{select->
                btn(bar(tray),"Use frame ${i+1} for scopes only","scopeFrame985.$i"){
                    if(!loading&&!applying){dialog.dismiss();select(r.image)}
                }
            }
            if(!scopesOnly985&&refs.size>1)slider(tray,"Weight ${i+1}",r.weight,"weight$i"){r.weight=it}
        }
    }
    private fun snapshot()=refs.map{it.stats to it.weight}
    private fun schedule(){
        if(scopesOnly985){preview.setImageBitmap(refs.lastOrNull()?.image?:source);return}
        val id=++revision
        apply.isEnabled=false
        handler.postDelayed({
            if(!showing||id!=revision)return@postDelayed
            val weights=snapshot()
            if(weights.isNotEmpty()&&weights.sumOf{it.second}==0){report.text="Raise a reference weight";return@postDelayed}
            val cfg=settings
            work.execute{
                val engine=Match982.Engine(Match982.fit(base,weights,cfg))
                val out=IntArray(src.size){engine.pixel(src[it])}
                val result=Match982.sample(out)
                val message=(if(weights.isEmpty())"Source → adjusted preview" else Match982.report(base,result,Match982.blend(weights)))+
                    String.format(Locale.US,"\nNear clip  %.1f → %.1f%%   ·   Black  %.1f → %.1f%%",base.clipped,result.clipped,base.black,result.black)
                handler.post{
                    if(!showing||id!=revision)return@post
                    current=Bitmap.createBitmap(out,source.width,source.height,Bitmap.Config.ARGB_8888)
                    preview.setImageBitmap(current)
                    report.text=message
                    apply.isEnabled=true
                }
            }
        },75)
    }
    private fun applyNow(){
        if(loading)return toast("Wait for the reference")
        if(refs.isEmpty()&&settings.run{neutral+expose+shadow+knee}==0)return toast("Add a reference or adjust balance")
        val p=Match982.fit(base,snapshot(),settings)
        applying=true;apply.text="Applying…"
        work.execute{
            val table=if(live)MonitorCube942(0,100,0,Tone972.Engine(p)) else null
            handler.post{if(showing){dialog.dismiss();commit(p,table)}}
        }
    }
    private fun pick(req:Int){
        if(refs.size>=4)return toast("Remove one of four references first")
        if(loading)return
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(if(req==PHOTO)"image/*" else "video/*"),req)}.onFailure{toast("Media picker unavailable")}
    }
    internal fun attach(b:Bitmap){
        if(refs.size>=4)return
        if(refs.size==1&&refs[0].weight==0)refs[0].weight=100
        val r=runCatching{Ref(small(b))}.getOrNull()?:return toast("Choose a visible frame")
        refs.add(r);refreshTray();schedule()
    }
    fun receive(req:Int,result:Int,data:Intent?):Boolean{
        if(req!=PHOTO&&req!=VIDEO)return false
        val uri=data?.data
        if(!showing||result!=Activity.RESULT_OK||uri?.scheme!="content")return true
        loading=true
        work.execute{
            if(req==PHOTO){
                val pic=runCatching{readPhoto(uri)}.getOrNull()
                handler.post{if(showing){
                    loading=false
                    if(pic==null)toast("Cannot read this image")else{attach(pic);pic.recycle()}
                }}
            }else{
                val meta=runCatching{withVideo(uri){v->
                    val ms=checkNotNull(v.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
                    require(ms in 1..Int.MAX_VALUE.toLong())
                    val count=if(Build.VERSION.SDK_INT>=28)v.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toIntOrNull() else null
                    ms.toInt() to count?.takeIf{it>0}
                }}.getOrNull()
                handler.post{if(showing){loading=false;if(meta==null)toast("Cannot read this video") else frames(uri,meta.first,meta.second)}}
            }
        }
        return true
    }
    internal fun readPhoto(uri:Uri):Bitmap{
        if(Build.VERSION.SDK_INT>=28){
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(a.contentResolver,uri)){d,i,_->
                d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
                val size=i.size
                d.setTargetSampleSize(max(1,max(size.width,size.height)/600))
                d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            }
        }
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        a.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,options)}
        options.inJustDecodeBounds=false
        while(max(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1)>900)options.inSampleSize=max(1,options.inSampleSize)*2
        return checkNotNull(a.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,options)})
    }
    private fun <T> withVideo(uri:Uri,fn:(MediaMetadataRetriever)->T):T{
        val v=MediaMetadataRetriever()
        return try{v.setDataSource(a,uri);fn(v)}finally{v.release()}
    }
    private fun frames(uri:Uri,ms:Int,count:Int?){
        val col=column()
        val img=ImageView(a);col.addView(img,-1,dp(160))
        val status=label("",gold);col.addView(status)
        val slider=SeekBar(a).apply{max=(count?:ms)-1;contentDescription="Reference frame"}
        col.addView(slider,-1,dp(48))
        var frame:Bitmap?=null
        val d=AlertDialog.Builder(a).setTitle("Reference frame").setView(col).setNegativeButton("Cancel",null)
            .setPositiveButton("Use frame"){_,_->frame?.let{attach(it)}}.create()
        video=d
        fun decode(){
            val pos=slider.progress;val ticket=++loadId
            d.getButton(-1).isEnabled=false
            status.text=if(count!=null)"Frame ${pos+1} of $count" else "Nearest frame · $pos ms"
            handler.postDelayed({
                if(ticket!=loadId||!d.isShowing)return@postDelayed
                work.execute{
                    val pic=runCatching{withVideo(uri){v->
                        val b=if(count!=null&&Build.VERSION.SDK_INT>=28)v.getFrameAtIndex(pos)
                            else v.getFrameAtTime(pos*1000L,MediaMetadataRetriever.OPTION_CLOSEST)
                        try{small(checkNotNull(b))}finally{b?.recycle()}
                    }}.getOrNull()
                    handler.post{
                        if(ticket==loadId&&d.isShowing){
                            frame=pic;img.setImageBitmap(pic)
                            if(pic==null)status.text="Frame unavailable · try another"
                            d.getButton(-1).isEnabled=pic!=null
                        }else pic?.recycle()
                    }
                }
            },150)
        }
        slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean)=decode()
            override fun onStartTrackingTouch(s:SeekBar){}
            override fun onStopTrackingTouch(s:SeekBar){}
        })
        bar(col).also{btn(it,"Previous","prev"){slider.progress-=if(count==null)33 else 1};btn(it,"Next","next"){slider.progress+=if(count==null)33 else 1}}
        d.setOnDismissListener{loadId++;video=null;frame?.recycle();frame=null}
        d.show();decode()
    }
}
