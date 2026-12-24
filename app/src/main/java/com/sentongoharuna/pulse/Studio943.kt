package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import kotlin.math.*

class Studio943:Activity(){
    companion object{
        fun open(c:Context,u:Uri,profile:String=""){
            c.startActivity(Intent(c,Studio943::class.java).setData(u).putExtra("profile",profile))
        }
    }
    private val src by lazy {requireNotNull(intent.data)}
    private val prefs by lazy {applicationContext.duSharedPreferences("du.studio943",0)}
    private val id get()="clip.$src"
    internal var recipe=Recipe943()
    private var layer=0
    private val l get()=recipe.layers[layer]
    private var tab=0
    private var zone=0
    internal var pos=0
    private var compare=0
    private var matte=false
    private var large=false
    private val worker=java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var ticket=0
    @Volatile private var closed=false
    @Volatile internal var exporting=false
    private lateinit var body:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var display:Picture
    private lateinit var status:TextView
    private lateinit var strip:LinearLayout
    private lateinit var seek:SeekBar
    private var transform:File?=null


    private var declaration=""
    internal var report:CineMedia94.Report?=null
    private var inputReady=false
    private var declaredRange="tv"
    private var hlg=false
    private var ungraded:Bitmap?=null
    internal var after:Bitmap?=null
    private var ref:Bitmap?=null
    private var output:File?=null
    private var screen=false
    private var scopes=0
    private var scene:String?=null
    private var clipFrame=-1
    private fun effective():Recipe943{
        val r=recipe.snapshot()
        val linked=scene?.let{prefs.getString(it,null)}
        if(linked!=null){
            val stages=Recipe943.read(linked)
            r.layers.addAll(stages.layers)
        }
        return r
    }
    private val teal=0xff83ead3.toInt()
    private val amber=0xffffc782.toInt()
    private val dim=0xffafc3d6.toInt()
    private val ink=0xffeef6ff.toInt()
    private val base=0xff080f17.toInt()
    private val sections=listOf("Balance","Wheels","Curves","Colour","Windows","Layers","Match","Finish","Input")
    private fun dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
    private fun row(vertical:Boolean=false)=LinearLayout(this).apply{orientation=if(vertical)1 else 0}
    private fun LinearLayout.add(v:View,w:Int=-1,h:Int=-2,weight:Float=0f,gap:Int=0){
        addView(v,LinearLayout.LayoutParams(if(w>0)dp(w)else w,if(h>0)dp(h)else h,weight).apply{setMargins(dp(gap),dp(gap),dp(gap),dp(gap))})
    }
    private fun txt(s:String,col:Int=ink,size:Int=14)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(col);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(7),dp(5),dp(7),dp(5))
    }
    private fun pill(s:String,chosen:Boolean=false,fn:()->Unit)=txt(s,if(chosen)teal else ink,13).apply{
        tag="studio.$s";gravity=Gravity.CENTER;minimumHeight=dp(44)
        background=GradientDrawable().apply{
            cornerRadius=dp(24).toFloat();setColor(if(chosen)0xea123732.toInt() else 0xe613212e.toInt())
            setStroke(dp(1),if(chosen)teal else 0xff354a5d.toInt())
        }
        setOnClickListener{if(!exporting){performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);fn()}}
        isFocusable=true
    }
    private fun buttons(vararg v:View){
        val r=row();for(b in v)r.add(b,0,-2,1f,3);body.add(r)
    }
    private fun note(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
    private fun pick(title:String,list:List<String>,fn:(Int)->Unit){
        AlertDialog.Builder(this).setTitle(title).setItems(list.toTypedArray()){_,i->fn(i)}.show()
    }
    private fun ask(title:String,msg:String,fn:()->Unit){
        AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("Continue"){_,_->fn()}.setNegativeButton("Cancel",null).show()
    }
    private fun name(title:String,fn:(String)->Unit){
        val e=EditText(this).apply{isSingleLine=true}
        AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("Save"){_,_->
            e.text.toString().trim().take(28).takeIf{it.isNotBlank()}?.let(fn)
        }.setNegativeButton("Cancel",null).show()
    }
    private fun save(){prefs.edit().putString(id,recipe.encode()).apply()}
    private fun update(){save();refresh();preview()}
    private fun bar(label:String,range:IntRange,start:Int,reset:Int,apply:(Int)->Unit){
        val r=row()
        val t=txt("$label   $start",dim,13).apply{setOnLongClickListener{if(!exporting)apply(reset.coerceIn(range));true}}
        r.add(t,142,-1)
        r.add(SeekBar(this).apply{
            max=range.last-range.first;progress=start-range.first
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){t.text="$label   ${range.first+n}"}
                override fun onStartTrackingTouch(s:SeekBar){}
                override fun onStopTrackingTouch(s:SeekBar){if(!exporting)apply(s.progress+range.first)}
            })
        },0,-1,1f)
        body.add(r,-1,44)
    }
    private fun slider(k:String,range:IntRange=-100..100,obj:Layer943=l,label:String=k){
        bar(label,range,obj[k],Layer943()[k]){obj[k]=it;update()}
    }
    private fun toggle(k:String,obj:Layer943=l)=pill(k,obj[k]!=0){obj[k]=1-obj[k];update()}
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        if(intent.data?.scheme!="content"){finish();return}
        recipe=runCatching{Recipe943.read(prefs.getString(id,"")!!)}.getOrElse{Recipe943()}
        scene=prefs.getString("link.$id",null)?.takeIf{prefs.contains(it)}
        layout()
        worker.execute{
            val info=runCatching{CineMedia94.inspect(this,src,0)}
            runOnUiThread{
                if(closed)return@runOnUiThread
                val j=info.getOrNull()
                if(j==null||j.duration<=0.0){status.text="No readable video. Reopen the original.";return@runOnUiThread}
                report=j
                val sig=j.signal
                declaredRange=if(sig.optString("color_range")=="pc")"pc" else "tv"
                val declared=intent.getStringExtra("profile").orEmpty()
                hlg=!declared.contains("Log")&&j.hlg&&sig.optString("color_space")=="bt2020nc"&&sig.optString("color_primaries")=="bt2020"&&sig.optString("color_transfer")=="arib-std-b67"
                inputReady=(hlg||j.format.startsWith("SDR")&&!j.format.contains("BT.2020")&&sig.optString("color_primaries")!="bt2020"&&!declared.contains("Log")&&!declared.contains("HLG"))&&sig.optString("color_range") in setOf("pc","tv")
                declaration=if(hlg)"HLG → 709" else if(inputReady)"SDR" else "Choose input"
                if(!inputReady)tab=8
                refresh();preview()
            }
        }
    }
    override fun onConfigurationChanged(c:Configuration){super.onConfigurationChanged(c);layout()}
    override fun onStop(){
        if(exporting)ticket++
        super.onStop()
    }
    override fun onDestroy(){
        closed=true;ticket++
        worker.execute{transform?.delete()}
        worker.shutdown();output?.delete();super.onDestroy()
    }
    private fun layout(){
        val wide=resources.configuration.run{screenWidthDp>=620||screenWidthDp>screenHeightDp}
        val root=row(true).apply{setBackgroundColor(base)}
        ViewCompat.setOnApplyWindowInsetsListener(root){v,w->
            val i=w.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(i.left+dp(8),i.top,i.right+dp(8),i.bottom);w
        }
        val head=row()
        head.add(pill("‹ Back"){finish()},74,46,0f,2)
        head.add(txt("DU   /   94.3    COLOUR",amber,14).apply{gravity=Gravity.CENTER;setTypeface(null,1)},0,-1,1f)
        head.add(pill("Export",true){exportDialog()},86,46,0f,2)
        root.add(head,-1,54)
        val stage=row(!wide)
        val left=row(true)
        display=Picture()
        left.add(display,-1,0,1f)
        status=txt(if(exporting)"Rendering · tap to stop" else "Reading clip…",teal,12).apply{
            gravity=Gravity.CENTER;setOnClickListener{if(exporting){ticket++;text="Stopping…"}else preview()}
        }
        left.add(status,-1,40)
        seek=SeekBar(this).apply{
            max=1000;progress=pos
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(b:SeekBar,v:Int,u:Boolean){if(u&&!exporting)status.text="${v/10.0}% of source"}
                override fun onStartTrackingTouch(b:SeekBar){}
                override fun onStopTrackingTouch(b:SeekBar){if(!exporting){pos=b.progress;preview();refresh()}}
            })
        }
        left.add(seek,-1,32)
        val controls=row()
        controls.add(pill("Compare"){compare=(compare+1)%4;display.invalidate();note(listOf("Grade",if(ref==null)"Input" else "Reference","Wipe · drag to compare","Side by side")[compare])},0,-1,1f,2)
        controls.add(pill("Looks"){pick("Creative look",Prism942.names){l["Look"]=it;update()}},0,-1,1f,2)
        controls.add(pill(if(screen)"Controls" else "Full view"){screen=!screen;layout()},0,-1,1f,2)
        left.add(controls,-1,50)
        val right=row(true)
        strip=row()
        right.add(HorizontalScrollView(this).apply{addView(strip)},-1,53)
        body=row(true)
        scroll=ScrollView(this).apply{addView(body)}
        right.add(scroll,-1,0,1f)
        if(wide){stage.add(left,0,-1,1.18f);stage.add(right,0,-1,1f)}
        else{stage.add(left,-1,0,1.12f);stage.add(right,-1,0,1f)}
        if(screen)right.visibility=View.GONE
        root.add(stage,-1,0,1f)
        setContentView(root)
        refresh();if(after!=null)summary()
    }
    private fun summary(){
        val j=report?:return
        if(!exporting)status.text="${(pos*j.duration/100).roundToInt()/10.0}s   ·   $declaration   /   ${if(matte)"MATTE" else l.label}   ·   ${if(large)65 else 33}³"
    }
    private inner class Picture:View(this@Studio943){
        var wipe=.5f
        val rect=RectF()
        val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        override fun onDraw(c:Canvas){
            c.drawColor(Color.BLACK)
            val b=after?:ungraded?:return
            val w=if(compare==3)width/2f else width.toFloat()
            val f=min(w/b.width,height.toFloat()/b.height)
            val x=(w-f*b.width)/2;val y=(height-f*b.height)/2
            rect.set(x,y,w-x,height-y)
            pen.style=Paint.Style.FILL
            val orig=ref?:ungraded?:b
            c.drawBitmap(b,null,rect,pen)
            if(compare>0){
                c.save()
                if(compare==2)c.clipRect(0f,0f,width*wipe,height.toFloat())
                if(compare==3)c.translate(w,0f)
                c.drawBitmap(orig,null,rect,pen)
                c.restore()
                if(compare==2){pen.color=teal;pen.strokeWidth=dp(2).toFloat();c.drawLine(width*wipe,0f,width*wipe,height.toFloat(),pen)}
            }
            if(tab==4&&l["Shape"]>0&&!screen){
                val (px,py)=l.point(pos)
                pen.color=amber;pen.strokeWidth=dp(2).toFloat();pen.style=Paint.Style.STROKE
                val cx=rect.left+px*rect.width()/100;val cy=rect.top+py*rect.height()/100
                val dx=l["Width"]*rect.width()/100;val dy=l["Height"]*rect.height()/100
                if(l["Shape"]==1)c.drawOval(cx-dx,cy-dy,cx+dx,cy+dy,pen)
                else if(l["Shape"]==2)c.drawRect(cx-dx,cy-dy,cx+dx,cy+dy,pen)
                else c.drawLine(rect.left,cy,rect.right,cy,pen)
            }
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(exporting)return false
            if(compare==2){wipe=(e.x/width).coerceIn(0f,1f);invalidate();return true}
            if(e.actionMasked==MotionEvent.ACTION_UP&&rect.contains(e.x,e.y)){
                val x=(e.x-rect.left)/rect.width();val y=(e.y-rect.top)/rect.height()
                if(tab==4){
                    if(l.path.size>=12&&l.path.none{it.time==pos})return true.also{note("Clear the track or edit an existing mark")}
                    l["X"]=(x*100).roundToInt();l["Y"]=(y*100).roundToInt()
                    if(l.path.isNotEmpty())l.pin(pos,l["X"],l["Y"])
                    update()
                }else sample(x,y)
            }
            return true
        }
    }
    private fun sample(x:Float,y:Float){
        val b=ungraded?:return
        val px=b.getPixel((x*b.width).toInt().coerceIn(0,b.width-1),(y*b.height).toInt().coerceIn(0,b.height-1))
        val r=Color.red(px)/255.0;val g=Color.green(px)/255.0;val bl=Color.blue(px)/255.0
        val hue=Paint943.hue(r,g,bl).roundToInt()
        val k=((maxOf(r,g,bl)+minOf(r,g,bl))*50).roundToInt()
        val s=(Paint943.sat(r,g,bl)*100).roundToInt()
        pick("Input · H $hue   S $s   L $k",listOf("Select colour","Protect sampled tones","Set curve knot","Balance on neutral patch")){i->
            when(i){
                2->{l["Knot"]=k.coerceIn(5,95);tab=2}
                3->{
                    if(k !in 10..90){note("Choose an evenly lit neutral patch");return@pick}
                    l["Warmth"]=((bl-r)*165).roundToInt().coerceIn(-100,100)
                    l["Tint"]=(((r+bl)/2-g)*190).roundToInt().coerceIn(-100,100)
                    tab=0
                }
                else->{
                    l["Hue"]=hue;l["Sat centre"]=s;l["Luma"]=k;l["Hue width"]=12;l["Softness"]=28;l["Range"]=28
                    l["Select"]=if(i==0)1 else 0;l["Protect"]=if(i==1)100 else 0;tab=3
                }
            }
            update();scroll.scrollTo(0,0)
        }
    }

    private val wheelMap by lazy {
        val pixels=IntArray(256*256){i->
            val x=i%256-128;val y=i/256-128
            if(x*x+y*y>127*127)0 else Color.rgb(128+x,(128-.297*x-.101*y).toInt(),128+y)
        }
        Bitmap.createBitmap(pixels,256,256,Bitmap.Config.ARGB_8888)
    }
    private inner class Wheel(val key:String):View(this@Studio943){
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c:Canvas){
            val x=width/2f;val y=height/2f;val r=min(x,y)-dp(10)
            c.drawBitmap(wheelMap,null,RectF(x-r,y-r,x+r,y+r),paint)
            paint.color=base
            val u=x+r*l["$key red"]/100f;val v=y+r*l["$key blue"]/100f
            c.drawCircle(u,v,dp(8).toFloat(),paint);paint.color=ink;c.drawCircle(u,v,dp(5).toFloat(),paint)
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(exporting)return false
            parent.requestDisallowInterceptTouchEvent(true)
            val x=e.x-width/2f;val y=e.y-height/2f
            val r=max(hypot(x,y),min(width,height)/2f-dp(10))
            l["$key red"]=(x*100/r).roundToInt();l["$key blue"]=(y*100/r).roundToInt()
            invalidate()
            if(e.actionMasked==MotionEvent.ACTION_UP)update()
            return true
        }
    }
    private fun refresh(){
        body.removeAllViews();strip.removeAllViews()
        sections.forEachIndexed{i,s->
            strip.add(pill(s,tab==i){
                tab=i;scroll.scrollTo(0,0)
                if(matte&&tab!=3){matte=false;preview()}
                refresh()
            },-2,45,0f,3)
        }
        strip.post{
            val item=strip.getChildAt(tab)?:return@post
            val host=strip.parent as? HorizontalScrollView?:return@post
            host.scrollTo((item.left+item.right-host.width)/2,0)
        }
        display.invalidate()
        when(tab){
            0->{
                buttons(pill(l.label+"  ▾"){chooseLayer()},pill(if(l.on)"Bypass" else "Enable",!l.on){l.on=!l.on;update()},pill("Reset"){ask("Reset layer?","Restore neutral controls on this layer only."){recipe.layers[layer]=Layer943(l.label);update()}})
                slider("Exposure",-300..300,label="EV × 100")
                slider("Warmth");slider("Tint");slider("Contrast",-95..100);slider("Pivot",5..95)
                slider("Roll",0..100,label="Highlights");slider("Mix",0..100)
                body.add(txt("Tap a neutral patch for balance. Clipped detail and baked colour cannot be recovered.",dim,12))
            }
            1->{
                val z=Paint943.zones[zone]
                buttons(pill("$z  ▾"){pick("Wheel",Paint943.zones){zone=it;refresh()}},pill("Centre"){for(s in listOf("red","blue","level"))l["$z $s"]=0;update()})
                body.add(Wheel(z),-1,160)
                for(s in listOf("red","blue","level"))slider("$z $s")
            }
            2->{
                body.add(object:View(this){
                    override fun onDraw(c:Canvas){
                        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=dp(1).toFloat()}
                        pen.color=0xff274058.toInt()
                        for(i in 1..3){c.drawLine(i*width/4f,0f,i*width/4f,height.toFloat(),pen);c.drawLine(0f,i*height/4f,width.toFloat(),i*height/4f,pen)}
                        for((key,col) in listOf("Red" to Color.RED,"Green" to teal,"Blue" to 0xff77aaff.toInt())){
                            pen.color=col
                            fun y(i:Int)=(1-Paint943.curve(i/100.0,l["Knot"]*.01,(l[key]+l["Master"])*.005)).toFloat()*height
                            for(i in 0..99)c.drawLine(i*width/100f,y(i),(i+1)*width/100f,y(i+1),pen)
                        }
                    }
                },-1,112)
                slider("Knot",5..95)
                for(k in listOf("Master","Red","Green","Blue"))slider(k)
                body.add(txt("Tap the picture for a knot. Add a second layer for another point. Hold a value to reset.",dim,12))
            }
            3->{
                buttons(toggle("Select"),pill("Matte",matte){matte=!matte;update()},pill("Clear"){l["Select"]=0;l["Protect"]=0;matte=false;update()})
                body.add(txt("Tap the subject to isolate or protect its colours. Sample the source before grading.",dim,12))
                slider("Hue",0..360);slider("Band",1..180);slider("Rotate",-180..180)
                for(k in listOf("Chroma","Brightness","Density","Luma sat","Deep sat"))slider(k)
                body.add(txt("HSL qualifier",amber))
                for(k in listOf("Hue width","Sat centre","Softness","Luma","Range","Protect"))slider(k,if(k=="Protect")0..100 else 1..100)
            }
            4->{
                val shapes=listOf("Global","Ellipse","Rectangle","Gradient")
                buttons(pill(shapes[l["Shape"]]+"  ▾"){pick("Window",shapes){l["Shape"]=it;update()}},toggle("Invert"))
                buttons(pill("Face light"){l["Shape"]=1;l["Exposure"]=35;l["Feather"]=55;l["Width"]=17;l["Height"]=25;update()},
                    pill("Sky"){l["Shape"]=3;l["Exposure"]=-60;l["Feather"]=85;update()},pill("Window"){l["Shape"]=2;l["Exposure"]=-50;update()})
                body.add(txt("Tap the picture to position the mask. Use separate layers for different people.",dim,12))
                buttons(pill("Pin"){l.pin(pos,l["X"],l["Y"]);update()},pill("Track"){track()},pill("Clear path"){l.path.clear();update()})
                for(m in l.path)buttons(pill("${m.time/10.0}%    ·    ${m.x}, ${m.y}"){pos=m.time;seek.progress=pos;preview();refresh()},pill("Remove"){l.path.remove(m);update()})
                for(k in listOf("Width","Height","Feather"))slider(k,1..100)
                slider("Exposure",-300..300,label="EV × 100")
            }
            5->{
                buttons(pill("Add layer"){if(recipe.layers.size>=6)note("Six layers per clip")else{recipe.layers.add(Layer943("Layer ${recipe.layers.size+1}"));layer=recipe.layers.lastIndex;update()}},
                    pill("Rename"){name("Layer name"){l.label=it;update()}},pill("Delete"){if(recipe.layers.size>1){recipe.layers.removeAt(layer);layer=0;update()}})
                recipe.layers.forEachIndexed{i,a->
                    buttons(pill("${i+1}   ${a.label}",layer==i){layer=i;refresh()},
                        pill(if(a.on)"On" else "Off",a.on){a.on=!a.on;update()},
                        pill("↑"){if(i>0){java.util.Collections.swap(recipe.layers,i,i-1);layer=i-1;update()}},
                        pill("↓"){if(i<recipe.layers.lastIndex){java.util.Collections.swap(recipe.layers,i,i+1);layer=i+1;update()}})
                }
                slider("Mix",0..100,label="Start %");buttons(toggle("Animate"));slider("End",0..100,label="End %")
                body.add(txt("Animate eases this layer’s strength across the clip. Input conversion stays first.",dim,12))
            }
            6->{
                buttons(pill("Save still"){saveStill()},pill("Gallery"){references()},pill("Clear"){ref=null;compare=0;display.invalidate()})
                buttons(pill("Suggest match"){matching()},pill("Chart"){chartMatch()},pill("Wipe"){compare=2;display.invalidate()})
                buttons(pill("Link scene"){linkScene()},pill(if(scene==null)"No link" else "Unlink",scene!=null){
                    scene=null;prefs.edit().remove("link.$id").apply();update()
                })
                scene?.let{body.add(txt("After local layers   /   "+it.drop(7),teal,12))}
                buttons(pill("Save grade"){name("Scene or lens profile"){n->
                    fun store(){prefs.edit().putString("preset.$n",recipe.encode()).apply();update()}
                    if(prefs.contains("preset.$n"))ask("Update shared grade?","Clips linked to $n will use the new layers on the next render."){store()} else store()
                }},
                    pill("Recall"){presets()})
                body.add(txt("Save a grade for a scene, lens or phone. Recall copies the adjustments into this clip. Input transforms stay separate.",dim,12))
                buttons(pill("Scopes · "+Scope942.kinds[scopes]){scopes=(scopes+1)%3;refresh()})
                for((label,b) in listOf("Grade" to after,"Reference" to (ref?:ungraded))){
                    if(b==null)continue
                    val thumb=Bitmap.createScaledBitmap(b,128,96,true)
                    val a=IntArray(128*96);thumb.getPixels(a,0,128,0,0,128,96)
                    body.add(Scope942(this).apply{kind=scopes;data=Frame942(a,128,96,label)},-1,138)
                }
            }
            7->{
                val f=recipe.finish
                buttons(pill("16 looks"){pick("DU looks",Prism942.names){l["Look"]=it;update()}},
                    pill(if(large)"65³" else "33³"){large=!large;preview();refresh()},
                    pill(if(f.on)"Bypass FX" else "Enable FX"){f.on=!f.on;update()})
                body.add(txt("${Prism942.names[l["Look"]]}   /   Tetrahedral   ·   SDR",amber))
                slider("Mix",0..100);slider("Deep sat")
                for(k in listOf("Noise","Halo","Bloom","Threshold","Sharp","Grain")){
                    slider(k,when(k){"Noise"->0..50;"Grain"->0..25;"Threshold"->0..95;else->0..100},f,if(k=="Noise")"Temporal NR" else k)
                }
                body.add(txt("Temporal NR runs on export. Check motion and grain in a test copy. The smaller preview can exaggerate bloom.",dim,12))
            }
            8->{
                body.add(txt(intent.getStringExtra("profile").orEmpty()+"   /   $declaration",amber))
                body.add(txt(report?.summary?:"Reading metadata",dim,12))
                buttons(pill("Input profile"){inputMenu()},pill("Range · $declaredRange"){pick("Source video range",listOf("Limited","Full")){clipFrame=-1;declaredRange=if(it==0)"tv" else "pc";update()}})
                body.add(txt("Use a matching Log to Rec.709 cube once. Confirm curve, gamut and range with the camera operator. An SDR copy already converted by Gallery needs no input LUT.",dim,12))
            }
        }
        if(after!=null)summary()
    }
    private fun chooseLayer(){pick("Edit layer",recipe.layers.map{it.label}){layer=it;refresh()}}
    private fun refs()=File(filesDir,"studio943").apply{mkdirs()}
    private fun saveStill(){
        val b=after?:return
        name("Reference name"){n->
            val old=prefs.getString("ref.$n",null)
            val f=File(refs(),"still"+System.currentTimeMillis()+".jpg")
            runCatching{f.outputStream().use{check(b.compress(Bitmap.CompressFormat.JPEG,96,it))}}.onSuccess{
                prefs.edit().putString("ref.$n",f.name).apply();old?.let{File(refs(),it).delete()}
            }.onFailure{note("Could not save reference")}
        }
    }
    private fun references(){
        val names=prefs.all.keys.filter{it.startsWith("ref.")}.sorted()
        if(names.isEmpty())return note("Save a still first")
        pick("Reference still",names.map{it.drop(4)}){i->
            val f=File(refs(),prefs.getString(names[i],"")!!)
            pick(names[i].drop(4),listOf("Compare","Delete")){a->
                if(a==0){ref=BitmapFactory.decodeFile(f.path);compare=3}
                else{f.delete();prefs.edit().remove(names[i]).apply();ref=null;compare=0}
                display.invalidate();refresh()
            }
        }
    }
    private fun linkScene(){
        val keys=prefs.all.keys.filter{it.startsWith("preset.")}.sorted()
        if(keys.isEmpty())return note("Save a grade first")
        pick("Apply shared layers after this clip’s layers",keys.map{it.drop(7)}){i->
            ask("Link ${keys[i].drop(7)}?","Use only its layers. Local finishing settings stay in place. Check that this look is not already on the clip."){
                scene=keys[i];prefs.edit().putString("link.$id",scene).apply();update()
            }
        }
    }
    private fun chartMatch(){
        val current=after?:return
        val target=ref?:return note("Choose a reference still first")
        if(scene!=null||matte)return note("Unlink the scene and turn off Matte to calibrate")
        if(recipe.layers.size>=6)return note("Remove a layer first")
        fun patches(b:Bitmap):List<DoubleArray>{
            return List(24){i->
                val x=((i%6+.5)*b.width/6).toInt();val y=((i/6+.5)*b.height/4).toInt()
                val rgb=DoubleArray(3)
                for(u in -2..2)for(v in -2..2){
                    val c=b.getPixel((x+u).coerceIn(0,b.width-1),(y+v).coerceIn(0,b.height-1))
                    rgb[0]+=Color.red(c);rgb[1]+=Color.green(c);rgb[2]+=Color.blue(c)
                }
                DoubleArray(3){rgb[it]/(25*255)}
            }
        }
        val gains=Paint943.chart(patches(current),patches(target))?:return note("Insufficient usable patches or correction too large")
        ask("Confirm chart alignment","Use only two matching 6 × 4 charts filling the frame in the same light. Estimated linear RGB gains ×1000   "+gains.joinToString(" / ")+". Add a layer and save it under this lens name."){
            val a=Layer943("Lens match")
            for(i in 0..2)a["gain$i"]=gains[i]
            recipe.layers+=a;layer=recipe.layers.lastIndex;update()
        }
    }
    private fun presets(){
        val keys=prefs.all.keys.filter{it.startsWith("preset.")}.sorted()
        if(keys.isEmpty())return note("Save a named grade first")
        pick("Saved grades",keys.map{it.drop(7)}){i->
            val p=Recipe943.read(prefs.getString(keys[i],"")!!)
            pick("Apply to this clip",listOf("Append layers","Replace clip grade","Delete preset")){n->
                if(n==0){
                    if(recipe.layers.size+p.layers.size>6)return@pick note("Too many layers")
                    recipe.layers.addAll(p.layers)
                }else if(n==1)recipe=p else {
                    ask("Delete shared grade?","Linked clips will lose these shared layers."){
                        prefs.edit().remove(keys[i]).apply()
                        if(scene==keys[i])scene=null
                        update()
                    }
                }
                layer=0;update()
            }
        }
    }
    private fun matching(){
        val target=ref?:return note("Choose a reference first")
        val current=after?:return
        if(matte||scene!=null)return note("Turn off Matte and unlink the scene first")
        fun mean(b:Bitmap):DoubleArray{
            val out=DoubleArray(3);var n=0
            for(j in 0..23)for(i in 0..23){
                val c=b.getPixel(i*b.width/24,j*b.height/24)
                val a=doubleArrayOf(Color.red(c)/255.0,Color.green(c)/255.0,Color.blue(c)/255.0)
                if(a.min()<.03||a.max()>.97)continue
                for(k in 0..2)out[k]+=a[k]
                n++
            }
            return DoubleArray(3){out[it]/max(n,1)}
        }
        val a=mean(current);val b=mean(target)
        if(min(a.average(),b.average())<.05)return note("Insufficient midtones")
        val d=DoubleArray(3){b[it]-a[it]}
        val ev=(log2(b.average()/a.average())*200).roundToInt().coerceIn(-200,200)
        val warm=((d[0]-d[2])*150).roundToInt().coerceIn(-80,80)
        val tint=((d[1]-(d[0]+d[2])/2)*180).roundToInt().coerceIn(-80,80)
        ask("Midtone estimate","Add ${ev/100.0} EV, warmth $warm and tint $tint on a separate layer? Scene colours can bias this estimate."){
            if(recipe.layers.size>=6)return@ask note("Remove a layer first")
            recipe.layers.add(Layer943("Match"));layer=recipe.layers.lastIndex
            l["Exposure"]=ev;l["Warmth"]=warm;l["Tint"]=tint;update()
        }
    }

    private fun track(){
        val sec=report?.duration?:return
        if(pos>=980||l["Shape"]==0)return note("Choose a mask and move earlier in the clip")
        val current=l
        val start=pos
        val (x,y)=l.point(start)
        val token=++ticket
        status.text="Tracking from ${start/10.0}%…"
        worker.execute{
            val marks=mutableListOf(Mark943(start,x,y))
            val result=runCatching{
                val mm=MediaMetadataRetriever()
                try{
                    mm.setDataSource(this,src)
                    fun frame(t:Int):IntArray{
                        val time=(sec*1000000*t/1000).toLong()
                        val b=checkNotNull(if(Build.VERSION.SDK_INT>=27)mm.getScaledFrameAtTime(time,3,144,144) else mm.getFrameAtTime(time,3))
                        val small=Bitmap.createScaledBitmap(b,128,96,true)
                        val a=IntArray(128*96);small.getPixels(a,0,128,0,0,128,96)
                        if(b!==small)b.recycle()
                        small.recycle()
                        return IntArray(a.size){Color.green(a[it])}
                    }
                    var prev=frame(start)
                    var xx=x*128/100;var yy=y*96/100
                    for(i in 1..10){
                        check(ticket==token&&!closed&&!Render943.hot(this))
                        val at=start+(990-start)*i/10
                        val next=frame(at)
                        val pt=Paint943.follow(prev,next,128,96,xx,yy)?:break
                        xx=pt.first;yy=pt.second;prev=next;marks+=Mark943(at,xx*100/128,yy*100/96)
                    }
                }finally{mm.release()}
            }
            runOnUiThread{
                if(token!=ticket||closed)return@runOnUiThread
                if(result.isFailure||marks.size<2){note("No confident track. Pin a textured feature manually.");summary()}
                else ask("${marks.size} positions","Replace this path? Last match at ${marks.last().time/10.0}%. Check each mark and tap to repair."){
                    current.path.clear();current.path.addAll(marks);update()
                }
            }
        }
    }
    private var pending=""
    private fun inputMenu(){
        val r=report?:return
        pick("Source → SDR Rec.709",listOf("SDR · already converted","Verified HLG · BT.2020","Samsung Log · BT.2020 → 709 cube","Other Log · BT.2020 → 709 cube","Other Log · BT.709 → 709 cube")){i->
            if(i==1&&(!r.hlg||r.signal.optString("color_space")!="bt2020nc"||r.signal.optString("color_primaries")!="bt2020"))return@pick note("HLG header and matrix required")
            if(i!=1&&r.hlg)return@pick note("HLG header detected. Use the HLG conversion.")
            if(i==0&&intent.getStringExtra("profile").orEmpty().contains("Log"))return@pick note("Import the converted SDR file separately")
            if(i>1){
                val m=r.signal.optString("color_space")
                if(i<4&&m=="bt709"||i==4&&m=="bt2020nc")return@pick note("Matrix conflicts with this Log input. Check the original file.")
                pending=listOf("Samsung Log 2020","Log 2020","Log 709")[i-2]
                ask("Confirm $pending","Choose a single manufacturer 3D cube to SDR Rec.709 for full RGB input. Video range is $declaredRange. Check the LUT documentation. DU cannot infer its purpose from values alone."){
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),43)
                }
            }else{
                clipFrame=-1;hlg=i==1;inputReady=true;declaration=if(hlg)"HLG → 709" else "Declared SDR";transform?.delete();transform=null;update()
            }
        }
    }
    @Deprecated("Document result")
    override fun onActivityResult(req:Int,result:Int,data:Intent?){
        super.onActivityResult(req,result,data)
        val u=data?.data
        if(result!=RESULT_OK||u?.scheme!="content"){
            if(req==44){output?.delete();output=null}
            return
        }
        if(req==43){
            val label=pending
            if(label.isBlank())return note("Select the input profile again")
            worker.execute{
                val f=File(cacheDir,"input943-${System.nanoTime()}.cube")
                val check=runCatching{
                    contentResolver.openInputStream(u)!!.use{source->f.outputStream().use{out->
                        val buf=ByteArray(65536);var total=0
                        while(true){val got=source.read(buf);if(got<0)break;total+=got;require(total<=24000000);out.write(buf,0,got)}
                    }}
                    Render943.validate(f)
                }
                runOnUiThread{
                    if(closed||check.isFailure){f.delete();if(!closed)note("Use a valid full-domain 3D cube up to 65³")}
                    else{transform?.delete();transform=f;clipFrame=-1;hlg=false;inputReady=true;declaration="$label → 709";update()}
                }
            }
        }else if(req==44){
            val f=output?:return
            output=null
            if(u==src){f.delete();return note("Choose a new filename")}
            worker.execute{
                val ok=runCatching{
                    contentResolver.openOutputStream(u,"wt")!!.use{out->f.inputStream().use{check(it.copyTo(out)==f.length())}}
                }.isSuccess
                f.delete()
                runOnUiThread{if(!closed)note(if(ok)"Graded copy saved" else "Could not save. Discard any incomplete copy.")}
            }
        }
    }
    internal fun preview(){
        if(exporting)return
        if(!inputReady){status.text="Confirm Input before grading";return}
        if(Render943.hot(this)){status.text="Cool phone, then tap here";return}
        val j=report?:return
        val token=++ticket
        val r=effective()
        val p=pos;val cache=ungraded.takeIf{clipFrame==pos};val transformFile=transform;val useHlg=hlg
        val mask=if(matte)layer else -1
        val big=large
        val matrix=matrix();val range=declaredRange
        status.text="Developing frame…"
        worker.execute{
            if(token!=ticket||closed)return@execute
            val f=File(cacheDir,"frame943-$token-${System.nanoTime()}.png")
            val result=runCatching{
                fun draw(a:Recipe943,m:Int):Bitmap{
                    Render943.render(this,src,f,a,j.duration,p,transformFile,useHlg,m,big,matrix,range){token!=ticket||closed}
                    return checkNotNull(BitmapFactory.decodeFile(f.path))
                }
                (cache?:draw(Recipe943(mutableListOf()),-1)) to draw(r,mask)
            }
            f.delete()
            runOnUiThread{
                if(token==ticket&&!closed){
                    result.onSuccess{(before,b)->clipFrame=p;ungraded=before;after=b;display.invalidate();if(tab==6)refresh();summary()}
                        .onFailure{status.text="Frame failed · tap to retry";note(it.message?:"Frame error")}
                }
            }
        }
    }
    private fun matrix()=when{
        declaration.contains("2020")->"bt2020nc"
        declaration.startsWith("Log 709")->"bt709"
        else->report?.signal?.optString("color_space").orEmpty()
    }
    private fun exportDialog(){
        if(!inputReady||matte)return note("Check Input and turn off Matte")
        if(after==null)return note("Wait for a preview")
        ask("Export full source clip?","New SDR MPEG-4 copy up to 1080p with first audio track if present. Timeline trims and effects are separate. Keep DU open. Tap the progress label to cancel."){
            renderCopy{f->
                output=f
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("video/mp4")
                    .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"DU_Grade_${System.currentTimeMillis()}.mp4"),44)
            }
        }
    }
    internal fun renderCopy(done:(File)->Unit){
        val j=report?:return
        if(exporting||!inputReady||Render943.hot(this))return note("Wait for the phone to cool and check input")
        if(cacheDir.usableSpace<400000000L)return note("Free storage before rendering")
        val token=++ticket;val r=effective();val big=large
        val input=transform;val useHlg=hlg;val matrix=matrix();val range=declaredRange
        exporting=true;status.text="Rendering · tap here to stop"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        worker.execute{
            val f=File(cacheDir,"graded943-${System.nanoTime()}.mp4")
            val result=runCatching{
                Render943.render(this,src,f,r,j.duration,null,input,useHlg,-1,big,matrix,range){token!=ticket||closed}
                val reader=MediaMetadataRetriever()
                try{
                    reader.setDataSource(f.path)
                    val dur=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()/1000.0
                    check(abs(dur-j.duration)<max(.65,j.duration*.02)&&(!j.audio||reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")){"Check clip duration or audio"}
                    checkNotNull(reader.getFrameAtTime(0)).recycle()
                }finally{reader.release()}
            }
            runOnUiThread{
                exporting=false
                if(closed){f.delete();return@runOnUiThread}
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);summary()
                if(token==ticket&&result.isSuccess)runCatching{done(f)}.onFailure{f.delete();note("Could not open the output picker")}
                else{f.delete();note(result.exceptionOrNull()?.message?:"Cancelled")}
            }
        }
    }
}
