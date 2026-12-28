package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import java.util.UUID
import kotlin.math.*

class Studio112Activity:Activity(){
    private val id by lazy{intent.getIntExtra("copy",-1)}
    private lateinit var owner:ComponentName
    private val prefs by lazy{Studio112.prefs(this)}
    private val panel by lazy{row76(true)}
    private val preview by lazy{FrameLayout(this)}
    private val tabs by lazy{row76()}
    private val scroll by lazy{ScrollView(this)}
    private val note by lazy{type76("",12,hint76)}
    private val future by lazy{CheckBox(this)}
    private var draft:Theme112?=null
    private val t get()=draft?:Theme112()
    private var page=0
    private var colour=0
    private var version=0
    private val undo=ArrayDeque<String>()
    private val redo=ArrayDeque<String>()
    private val pages=listOf("Looks","Colour","Frame","Type","Signal","Library")
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun line(s:String)=panel.add76(type76(s,13,hint76).apply{maxLines=6;pad76(3,8)})
    private fun key(s:String,selected:Boolean=false,f:()->Unit)=type76(s,13,if(selected)night76 else ice76,true).apply{
        gravity=Gravity.CENTER
        background=shape76(if(selected)mint76 else 0xff14212f.toInt(),if(selected)0 else line76,13)
        isFocusable=true
        setOnClickListener{f()}
    }
    private fun row(vararg pairs:Pair<String,()->Unit>){
        val group=row76()
        for((s,fn)in pairs)group.add76(key(s,false,fn),0,46,1f,3)
        panel.add76(group)
    }
    private fun remember(){
        val old=draft?.encode().orEmpty()
        if(old!=undo.lastOrNull())undo.addLast(old)
        if(undo.size>60)undo.removeFirst()
        redo.clear()
    }
    private fun step(src:ArrayDeque<String>,dest:ArrayDeque<String>){
        if(src.isEmpty())return
        dest.addLast(draft?.encode().orEmpty())
        draft=Theme112.read(src.removeLast());draw()
    }
    private fun set(n:Theme112?){
        if(n==draft)return
        remember();draft=n;draw()
    }
    private val update=Runnable{render()}
    private fun slider(label:String,lo:Int,hi:Int,v:Int,unit:String="",fn:(Int)->Theme112){
        val title=type76("$label    $v$unit",13,ice76,true)
        panel.add76(title,-1,26)
        panel.add76(SeekBar(this).apply{
            contentDescription=label
            max=hi-lo;progress=v-lo
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                private var touched=false
                override fun onStartTrackingTouch(s:SeekBar){remember();touched=true}
                override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){
                    if(!user)return
                    if(!touched)remember()
                    draft=fn(lo+n)
                    title.text=label+"    "+(lo+n)+unit
                    preview.removeCallbacks(update);preview.postDelayed(update,72)
                }
                override fun onStopTrackingTouch(s:SeekBar){
                    touched=false;preview.removeCallbacks(update);render()
                }
            })
        },-1,42)
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        val info=AppWidgetManager.getInstance(this).getAppWidgetInfo(id)
        if(info==null || info.provider.packageName!=packageName){toast("Add this widget to your home screen first");finish();return}
        owner=info.provider
        draft=if(state!=null)Theme112.read(state.getString("draft")) else Studio112.saved(this,id)
        page=state?.getInt("page")?:0;colour=state?.getInt("colour")?:0
        val root=row76(true).apply{setBackgroundColor(0xff08111c.toInt());pad76(12,10)}
        val top=row76()
        top.add76(type76("Widget Studio",21,ice76,true),0,46,1f)
        top.add76(key("Undo"){step(undo,redo)},64,42,0f,2)
        top.add76(key("Redo"){step(redo,undo)},64,42,0f,2)
        root.add76(top)
        val short=resources.configuration.screenHeightDp<530
        val body=row76(!short)
        val left=row76(true)
        left.add76(type76(info.loadLabel(packageManager)+"   ·   #"+id+"   /   Preview",13,hint76),-1,27)
        left.add76(preview,-1,if(short)0 else (resources.configuration.screenHeightDp*.27f).toInt().coerceIn(128,285),if(short)1f else 0f)
        left.add76(note,-1,25)
        val right=row76(true)
        val nav=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;addView(tabs)}
        right.add76(nav,-1,54)
        scroll.addView(panel)
        right.add76(scroll,-1,0,1f)
        body.add76(left,if(short)0 else -1,if(short)-1 else -2,if(short)1f else 0f)
        body.add76(right,if(short)0 else -1,if(short)-1 else 0,1f)
        root.add76(body,-1,0,1f)
        future.text="Also use for new copies and picker"
        future.textSize=13f;future.setTextColor(ice76)
        future.isChecked=state?.getBoolean("future")?:false
        root.add76(future,-1,42)
        val footer=row76()
        footer.add76(key("Cancel"){finish()},0,48,1f,3)
        footer.add76(key("Reset"){set(null)},0,48,1f,3)
        footer.add76(key("Apply",true){
            val ok=Studio112.store(this,id,draft,future.isChecked)
            toast(if(!ok)"This copy was removed" else if(!future.isChecked)"Saved for this widget" else "Saved. Your launcher may cache previews.")
            finish()
        },0,48,1.35f,3)
        root.add76(footer)
        setContentView(root)
        draw()
    }
    override fun onSaveInstanceState(out:Bundle){
        super.onSaveInstanceState(out)
        out.putString("draft",draft?.encode());out.putBoolean("future",future.isChecked)
        out.putInt("page",page);out.putInt("colour",colour)
    }
    override fun onDestroy(){
        preview.removeCallbacks(update);version++;super.onDestroy()
    }
    private fun render(){
        val ticket=++version
        if(t.photo.isNotEmpty())window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val contrast=min(ColorUtils.calculateContrast(Studio112.rgb(t.ink),Studio112.rgb(t.from)),
            ColorUtils.calculateContrast(Studio112.rgb(t.ink),Studio112.rgb(t.to)))
        val hint=when{
            draft==null->"Original design  ·  Sample data"
            contrast<4.5->"Low contrast  ·  Adjust text or background"
            t.opacity<60 || t.photoMix>50 && t.photo.isNotEmpty()->"Check text against your wallpaper"
            else->"Sample data  ·  Changes wait for Apply"
        }
        note.text=hint
        note.setTextColor(if(hint.startsWith("Low"))warm76 else hint76)
        val theme=draft
        val app=applicationContext
        Deck104.executor.execute{
            if(Load104.busy()){
                runOnUiThread{if(ticket==version)note.text="Preview paused during capture"}
                return@execute
            }
            val sample=runCatching{Picker112.sample(app,owner,theme)}.getOrNull()
            runOnUiThread{
                if(ticket!=version || isFinishing || isDestroyed)return@runOnUiThread
                preview.removeAllViews()
                runCatching{
                    val demo=checkNotNull(sample)
                    val layer=FrameLayout(this)
                    layer.addView(demo.view.apply(this,layer),FrameLayout.LayoutParams(-1,-1))
                    layer.importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    preview.addView(layer,FrameLayout.LayoutParams(dp76(366),dp76(demo.height),Gravity.CENTER))
                    fun fit(){
                        val zoom=min(preview.width.toFloat()/dp76(366),preview.height.toFloat()/dp76(demo.height)).coerceIn(.2f,1.3f)
                        layer.scaleX=zoom;layer.scaleY=zoom
                    }
                    layer.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->fit()}
                    if(preview.width>0)fit()
                    preview.addView(View(this).apply{isClickable=true;contentDescription="Sample widget"},FrameLayout.LayoutParams(-1,-1))
                }.onFailure{note.text="Preview unavailable for this layout"}
            }
        }
    }
    private fun draw(){
        val y=scroll.scrollY
        tabs.removeAllViews();panel.removeAllViews()
        pages.forEachIndexed{i,s->
            tabs.add76(key(s,i==page){page=i;scroll.scrollTo(0,0);draw()},if(i==1 || i==5)69 else 58,44,0f,2)
        }
        when(page){
            0->{
                line("Choose a look to customise.")
                Theme112.samples.indices.chunked(2).forEach{items->
                    val row=row76()
                    for(i in items){
                        val style=Theme112.samples[i]
                        row.add76(type76(Theme112.names[i],15,Studio112.rgb(style.edge),true).apply{
                            gravity=Gravity.CENTER
                            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Studio112.rgb(style.from),Studio112.rgb(style.to))).apply{
                                cornerRadius=dp76(15).toFloat()
                                setStroke(dp76(if(draft==style)2 else 1),if(draft==style)Color.WHITE else Studio112.rgb(style.edge))
                            }
                            isSelected=draft==style
                            isFocusable=true;setOnClickListener{set(style)}
                        },0,49,1f,3)
                    }
                    panel.add76(row)
                }
                line("Reset restores the original widget style. Your settings and data stay in place.")
            }
            1->{
                val group=row76()
                val colors=listOf(t.from,t.to,t.edge,t.ink)
                listOf("Start","End","Ring","Text").forEachIndexed{i,s->
                    group.add76(key(s,i==colour){colour=i;draw()},0,44,1f,2)
                }
                panel.add76(group)
                val spectrum=object:View(this){
                    override fun onDraw(canvas:Canvas){
                        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
                        paint.shader=LinearGradient(0f,0f,width.toFloat(),0f,IntArray(7){Color.HSVToColor(floatArrayOf(it*60f,1f,1f))},null,Shader.TileMode.CLAMP)
                        canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint)
                        paint.shader=LinearGradient(0f,0f,0f,height.toFloat(),Color.WHITE,Color.TRANSPARENT,Shader.TileMode.CLAMP)
                        canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint)
                    }
                    override fun onTouchEvent(event:MotionEvent):Boolean{
                        if(event.action==MotionEvent.ACTION_DOWN){parent.requestDisallowInterceptTouchEvent(true);remember()}
                        if(event.action in listOf(0,1,2)){
                            val hue=360*(event.x/width).coerceIn(0f,.999f)
                            val sat=(event.y/height).coerceIn(0f,1f)
                            draft=t.palette(colour,Color.HSVToColor(floatArrayOf(hue,sat,if(colour<2).32f else 1f)) and 0xffffff)
                            preview.removeCallbacks(update);preview.postDelayed(update,70)
                        }
                        if(event.action==MotionEvent.ACTION_UP)draw()
                        return true
                    }
                }
                panel.add76(spectrum,-1,94,0f,5)
                val hex=String.format(java.util.Locale.ROOT,"%06X",colors[colour])
                row("#$hex   ·   Enter hex" to {edit76("Six-digit RGB",hex,"RRGGBB",7){
                    val v=it.trim().removePrefix("#")
                    if(v.matches(Regex("[a-fA-F0-9]{6}")))set(t.palette(colour,v.toInt(16))) else toast("Enter six hexadecimal digits")
                }})
                slider("Gradient angle",0,360,t.angle,"°"){t.copy(angle=it)}
                slider("Surface opacity",0,100,t.opacity,"%"){t.copy(opacity=it)}
            }
            2->{
                val patterns=listOf("Plain","Glass","Dot grid","Waves","Orbit","Spectrum dots","Instrument ticks","Hatching","Ruled lines","Isometric grid")
                row(("Line · "+Theme112.lines[t.line]) to {pick76("Outline style",Theme112.lines){set(t.copy(line=it))}},
                    ("3D · "+Theme112.surfaces[t.relief]) to {pick76("Surface shape",Theme112.surfaces){set(t.copy(relief=it))}})
                row("Fine dots" to {set(t.copy(line=2,width=16,interval=4))},
                    "3D gold" to {set(t.copy(line=3,width=14,edge=0xffb700,interval=5,relief=3,depth=85,light=315,pattern=9,detail=38))},
                    "Flat" to {set(t.copy(relief=0))})
                slider("Edge in tenths of a dp",0,35,t.width){t.copy(width=it)}
                slider("Line spacing",2,16,t.interval," dp"){t.copy(interval=it)}
                if(t.relief!=0){
                    slider("3D depth",0,100,t.depth,"%"){t.copy(depth=it)}
                    slider("Light direction",0,360,t.light,"°"){t.copy(light=it)}
                }
                row(("Texture  ·  "+patterns[t.pattern]) to {pick76("Surface",patterns){set(t.copy(pattern=it))}})
                slider("Detail",0,100,t.detail,"%"){t.copy(detail=it)}
                slider("Corners",0,42,t.radius," dp"){t.copy(radius=it)}
                slider("Inset",0,8,t.inset," dp"){t.copy(inset=it)}
                row("Choose photo" to {choose(21,"image/*")},"Clear photo" to {set(t.copy(photo=""))})
                slider("Photo strength",0,95,t.photoMix,"%"){t.copy(photoMix=it)}
                line("Photos stay on this device. Android can display the chosen photo on the home screen. Export and picker previews omit it.")
            }
            3->{
                slider("Label size",80,120,t.scale,"%"){t.copy(scale=it)}
                row("Compact" to {set(t.copy(scale=85))},"Default" to {set(t.copy(scale=100))},"Large" to {set(t.copy(scale=115))})
                line("Small layouts limit enlargement to keep controls readable. Charts, key symbols and status colours retain their own scales.")
                row("Bright text" to {set(t.copy(ink=0xffffff))},"Dark text" to {set(t.copy(ink=0x111620))})
            }
            4->{
                listOf("Inherit activity signals","Steady light","Hide status light").forEachIndexed{i,s->
                    panel.add76(key(s,t.lamp==i){set(t.copy(lamp=i))},-1,48,0f,3)
                }
                line("Inherit follows live events. Steady and hidden pause the ticker and decorative pulses. Call and recording status text stays visible.")
            }
            else->library()
        }
        scroll.post{scroll.scrollTo(0,y)}
        render()
    }
    private fun library(){
        val names=prefs.all.keys.filter{it.startsWith("look:")}.sorted()
        fun save(name:String,rename:String?=null,design:Theme112=t){
            val s=name.trim()
            if(s.isEmpty())return
            val key="look:$s"
            if(prefs.contains(key) && key!=rename){toast("Choose a different name");return}
            if(names.size>=32 && rename==null){toast("Library full");return}
            val e=prefs.edit()
            if(rename!=null)e.remove(rename)
            e.putString(key,design.encode()).apply()
            draw()
        }
        row("Save new look" to {edit76("Save on this phone","","Name",30){save(it)}})
        row("Import" to {choose(22,"*/*")},"Export" to {choose(23,"text/plain")})
        line("Apply a saved design to any widget. Files include appearance only. Import opens as a draft.")
        for(k in names){
            val a=Theme112.read(prefs.getString(k,null))?:continue
            val name=k.substringAfter(":")
            row(name to {set(a)},"Manage" to {
                pick76(name,listOf("Update from draft","Duplicate","Rename","Delete")){op->
                    when(op){
                        0->save(name,k,t)
                        1->edit76("Duplicate",name.take(24)+" copy",limit=30){save(it,null,a)}
                        2->edit76("Rename",name,limit=30){save(it,k,a)}
                        else->AlertDialog.Builder(this).setMessage("Delete $name from your library?")
                            .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->prefs.edit().remove(k).apply();draw()}.show()
                    }
                }
            })
        }
    }
    private fun choose(code:Int,mime:String){
        val i=Intent(if(code==23)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE)
        if(code==23)i.putExtra(Intent.EXTRA_TITLE,"DU-Widget.txt")
        runCatching{startActivityForResult(i,code)}.onFailure{toast("Document picker unavailable")}
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(result!=RESULT_OK || code !in 21..23)return
        val uri=data?.data?:return
        val current=t
        Deck104.executor.execute{
            val r=runCatching{
                when(code){
                    21->{
                        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                        contentResolver.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,bounds)}
                        require(bounds.outWidth in 1..40000 && bounds.outHeight in 1..40000)
                        var sample=1
                        while(max(bounds.outWidth,bounds.outHeight)/sample>960)sample*=2
                        val image=contentResolver.openInputStream(uri)!!.use{
                            BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})!!
                        }
                        val name=UUID.randomUUID().toString().replace("-","")
                        Studio112.file(this,name).outputStream().use{check(image.compress(Bitmap.CompressFormat.JPEG,90,it))}
                        image.recycle()
                        current.copy(photo=name)
                    }
                    22->{
                        val text=contentResolver.openInputStream(uri)!!.bufferedReader().use{reader->
                            val b=CharArray(232)
                            var count=0
                            while(count<b.size){
                                val n=reader.read(b,count,b.size-count)
                                if(n<=0)break
                                count+=n
                            }
                            String(b,0,count)
                        }
                        checkNotNull(Theme112.read(text,false))
                    }
                    else->{contentResolver.openOutputStream(uri,"wt")!!.use{it.write(current.encode(false).toByteArray())};null}
                }
            }
            runOnUiThread{
                if(isDestroyed || isFinishing)return@runOnUiThread
                if(r.isFailure)toast("Unable to use this file")
                else r.getOrNull()?.let{set(it)}?:toast("Design exported")
            }
        }
    }
}
