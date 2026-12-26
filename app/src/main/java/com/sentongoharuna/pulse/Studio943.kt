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
        fun open(c:Context,u:Uri,profile:String="",film:Boolean=false,auto:Boolean=false,tone:String=""){
            c.startActivity(Intent(c,Studio943::class.java).setData(u).putExtra("profile",profile).putExtra("film961",film).putExtra("auto963",auto).putExtra("tone972",tone))
        }
    }
    private val src by lazy {requireNotNull(intent.data)}
    private val prefs by lazy {applicationContext.duSharedPreferences("du.studio943",0)}
    private val id get()="clip.$src"
    internal var recipe=Recipe943()
    private var layer=0
    private val l get()=recipe.layers[layer]
    internal fun section951()=sections.getOrElse(tab){"Studio"}
    internal fun ready951()=inputReady
    internal fun issue952()=if(exporting)"Render in progress. Tap the progress label to cancel." else Steps952.exportIssue(inputReady,matte,after!=null,Render943.hot(this),cacheDir.usableSpace)
    internal fun blockMatch951()=tab==6&&(matte||scene!=null||recipe.finish.on&&(Optics963.active(recipe.finish)||listOf("Noise","Sharp","Grain","Bloom","Halo").any{recipe.finish[it]>0}))
    internal fun source951():String{
        val j=report?:return "Waiting for file inspection."
        val label=intent.getStringExtra("profile").orEmpty()
        return when{
            !inputReady&&label.contains("Log",true)->"Declared Log. Verify the original camera setting. Select Input and load the exact manufacturer conversion cube once. Ten-bit BT.2020 alone cannot identify Log."
            !inputReady->"Unknown or conflicting transfer. Inspect the original in Input before choosing a transform."
            hlg->"HLG selected. The studio maps HLG to Rec.709. Skip a second technical LUT."
            transform!=null->"A technical transform is already selected. Check the output against a neutral reference."
            else->"SDR input selected. Check skin tones against bypass before increasing saturation."
        }+" • "+j.width+" × "+j.height
    }
    internal fun scene951()=if(!inputReady)source951() else Session951.preview(ungraded,Session951.job(this)==1)
    private var tab=0
    private var zone=0
    internal var pos=0
    internal var source963:Bitmap?=null
    private var incoming=0
    private fun applyStock963(){
        if(!inputReady||!intent.getBooleanExtra("auto963",false))return
        intent.removeExtra("auto963")
        if(prefs.contains(id)||scene!=null||intent.getStringExtra("profile").orEmpty().contains("PRINT")){
            note("Kept the existing grade. Use Film to change the stock.");return
        }
        val choice=duSharedPreferences("du.cinema94",0).getInt("film961",Film961.DEFAULT)
        l["Look"]=choice.takeIf{Film961.valid(it)}?:Film961.DEFAULT
        tab=9;save()
    }
    private var compare=0
    private var matte=false
    private var large=false
    private val worker=java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var ticket=0
    @Volatile private var closed=false
    @Volatile internal var exporting=false
        set(value){
            field=value
            Task992.set("render",if(value)"Processing…" else null)
            if(!value&&::progress99.isInitialized)progress99.visibility=View.GONE
        }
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
    private var match982:Panel982?=null
    private var output:File?=null
    private var screen=false
    private var scopes=0
    private var scene:String?=null
    private var clipFrame=-1
    private var cachedFrame961=-1
    private var cachedKnee983=-1
    private fun effective():Recipe943{
        val r=recipe.snapshot()
        val linked=scene?.let{prefs.getString(it,null)}
        if(linked!=null){
            val stages=Recipe943.read(linked)
            r.layers.addAll(stages.layers)
        }
        r.incoming=incoming
        return r
    }
    private val teal=0xff83ead3.toInt()
    private val amber=0xffffc782.toInt()
    private val dim=0xffafc3d6.toInt()
    private val ink=0xffeef6ff.toInt()
    private val base=0xff080f17.toInt()
    private val sections=listOf("Balance","Wheels","Curves","Colour","Windows","Layers","Match","Finish","Input","Film","Skin","Drive","Tone","Split","Lights","Halation","Texture","Lens","Output","Trio","Stocks","Versions","Chemistry","Scopes","Motion","Delivery","Report","Field","Nodes","Coach","Shots","Deliver")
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
        setOnClickListener{if(!exporting){performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);fn()}else note("Render in progress. Tap the progress label to cancel.")}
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
    private fun save(){
        val code=recipe.encode()
        history964.push(code)
        prefs.edit().putString(id,code).apply()
    }
    private fun update(){Session951.action(this,"grade");save();refresh();preview()}
    private fun bar(label:String,range:IntRange,start:Int,reset:Int,apply:(Int)->Unit){
        val r=row()
        val t=txt("$label   $start",dim,13).apply{setOnLongClickListener{if(!exporting)apply(reset.coerceIn(range));true}}
        r.add(t,142,-1)
        r.add(SeekBar(this).apply{
            tag="studio.slider.$label";contentDescription=label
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
        history964.push(recipe.encode())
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
                inputReady=(hlg||(declared.startsWith("SDR")||sig.optString("color_transfer") in listOf("bt709","smpte170m","iec61966-2-1"))&&declared!="Unknown"&&!declared.startsWith("Unknown ·")&&sig.optString("color_transfer") !in listOf("smpte2084","arib-std-b67")&&j.format.startsWith("SDR")&&!j.format.contains("BT.2020")&&sig.optString("color_primaries")!="bt2020"&&!declared.contains("Log")&&!declared.contains("HLG"))&&sig.optString("color_range") in setOf("pc","tv")
                if(!hlg&&!declared.contains("Log")&&!declared.contains("HLG")&&!declared.startsWith("Unknown")&&sig.optString("color_range") in setOf("pc","tv")){
                    incoming=Optics963.incoming(sig.optString("color_space"),sig.optString("color_primaries"),sig.optString("color_transfer"))
                    if(incoming>0)inputReady=true
                    else if(sig.optString("color_primaries")=="smpte432")inputReady=false
                }
                if(sig.optString("profileHint").isNotBlank()&&!hlg){inputReady=false;incoming=0}
                if(declared=="DU Log 1"&&!hlg&&sig.optString("color_transfer")!="smpte2084"){
                    incoming=Profile982.DU;inputReady=true
                }
                declaration=if(hlg)"HLG → 709" else if(incoming>0)Profile982.name(incoming)+" → 709" else if(inputReady)"SDR" else "Choose input"
                applyStock963()
                if(!inputReady)tab=8
                else if(intent.getBooleanExtra("film961",false))tab=9
                refresh();preview();recall962()
            }
        }
    }
    override fun onBackPressed(){if(TouchCoach994.dismiss(window.decorView))return;if(panel972!=null)panel972?.close(false) else if(desk986)page986(9) else super.onBackPressed()}
    override fun onConfigurationChanged(c:Configuration){panel972?.close(false);super.onConfigurationChanged(c);layout()}
    override fun onStop(){
        if(share972!=null)stop972() else if(exporting)ticket++
        player965?.dismiss()
        super.onStop()
    }
    override fun onDestroy(){
        panel972?.dispose();share972?.cancel()
        closed=true;ticket++
        worker.execute{transform?.delete()}
        match982?.dispose();clear965();retry965?.delete();worker.shutdown();output?.delete();super.onDestroy()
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
        head.add(pill("DU Colour Studio",true){studio986()},0,46,1f,2)
        head.add(pill("Export",true){exportDialog()},86,46,0f,2)
        if(!desk986)root.add(head,-1,54)
        val stage=row(!wide)
        val left=row(true)
        display=Picture()
        left.add(if(desk986)glass986() else display,-1,0,1f)
        status=txt(if(exporting)"Rendering · tap to stop" else "Reading clip…",teal,12).apply{
            gravity=Gravity.CENTER;setOnClickListener{if(share972!=null)stop972() else if(exporting){ticket++;text="Stopping…"}else preview()}
        }
        left.add(status,-1,40)
        progress99=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
            max=100;visibility=View.GONE;isIndeterminate=false
            progressTintList=android.content.res.ColorStateList.valueOf(teal)
        }
        left.add(progress99,-1,4)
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
        controls.add(pill("Compare"){compare=if(compare==4)0 else (compare+1)%4;refresh();note(listOf("Grade",if(ref==null)"Input" else "Reference","Wipe · drag to compare","Side by side")[compare])},0,-1,1f,2)
        controls.add(pill("Film"){compare=0;sampling962=false;tab=9;scroll.scrollTo(0,0);if(matte){matte=false;preview()};refresh()},0,-1,1f,2)
        controls.add(pill(if(screen)"Controls" else "Full view"){screen=!screen;layout()},0,-1,1f,2)
        if(!desk986)left.add(controls,-1,50)
        val right=row(true).apply{tag="film.controls965"}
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
            if(desk986&&hold993){
                ungraded?.let{b->
                    val f=min(width.toFloat()/b.width,height.toFloat()/b.height)
                    val x=(width-b.width*f)/2;val y=(height-b.height*f)/2
                    c.drawBitmap(b,null,RectF(x,y,width-x,height-y),pen)
                }
                return
            }
            if(compare==5){four986(c,width,height);return}
            if(compare==4){drawThree(c,width,height,pen);return}
            val b=if(tab==10&&sampling962)ungraded?:return else after?:ungraded?:return
            val w=if(compare==3)width/2f else width.toFloat()
            val f=min(w/b.width,height.toFloat()/b.height)
            val x=(w-f*b.width)/2;val y=(height-f*b.height)/2
            rect.set(x,y,w-x,height-y)
            pen.style=Paint.Style.FILL
            val orig=(if(desk986)ungraded else ref)?:ungraded?:b
            c.drawBitmap(b,null,rect,pen)
            if(tab==23&&compare==0)overlay964?.let{c.drawBitmap(it,null,rect,pen)}
            if(compare>0){
                c.save()
                if(compare==2)c.clipRect(0f,0f,rect.left+rect.width()*wipe,height.toFloat())
                if(compare==3)c.translate(w,0f)
                c.drawBitmap(orig,null,rect,pen)
                c.restore()
                if(compare==2){pen.color=teal;pen.strokeWidth=dp(2).toFloat();val d=rect.left+rect.width()*wipe;c.drawLine(d,rect.top,d,rect.bottom,pen)}
            }
            if(tab==4&&drawing&&outline.isNotEmpty()){
                pen.color=teal;pen.style=Paint.Style.STROKE;pen.strokeWidth=dp(2).toFloat()
                val trace=Path()
                outline.forEachIndexed{i,(u,v)->
                    val a=rect.left+u*rect.width()/1000;val b=rect.top+v*rect.height()/1000
                    if(i==0)trace.moveTo(a,b) else trace.lineTo(a,b)
                }
                c.drawPath(trace,pen)
            }else if(tab==4&&l["Shape"]>0&&!screen){
                val (px,py)=l.point(pos)
                pen.color=amber;pen.strokeWidth=dp(2).toFloat();pen.style=Paint.Style.STROKE
                val cx=rect.left+px*rect.width()/100;val cy=rect.top+py*rect.height()/100
                val dx=l["Width"]*rect.width()/100;val dy=l["Height"]*rect.height()/100
                if(l["Shape"]==1)c.drawOval(cx-dx,cy-dy,cx+dx,cy+dy,pen)
                else if(l["Shape"]==2)c.drawRect(cx-dx,cy-dy,cx+dx,cy+dy,pen)
                else if(l["Shape"]==4){
                    val trace=Path()
                    Refine943.polygon(l).forEachIndexed{i,(u,v)->
                        val a=cx+u*rect.width()/1000;val b=cy+v*rect.height()/1000
                        if(i==0)trace.moveTo(a,b) else trace.lineTo(a,b)
                    }
                    trace.close();c.drawPath(trace,pen)
                }else if(l["Shape"]==5)c.drawCircle(cx,cy,dp(6).toFloat(),pen)
                else c.drawLine(rect.left,cy,rect.right,cy,pen)
            }
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(compare==4)return true
            if(exporting)return false
            if(desk986&&compare==0&&drag993!=0)return grade993(e)
            if(compare==5||desk986&&compare!=2)return true
            if(tab==4&&drawing&&!rect.isEmpty){
                if(e.actionMasked==MotionEvent.ACTION_CANCEL){outline.clear();invalidate();return true}
                if(e.actionMasked==MotionEvent.ACTION_DOWN)outline.clear()
                val u=((e.x-rect.left)*1000/rect.width()).roundToInt().coerceIn(0,1000)
                val v=((e.y-rect.top)*1000/rect.height()).roundToInt().coerceIn(0,1000)
                if(outline.size<2048)outline.add(u to v)
                if(e.actionMasked==MotionEvent.ACTION_UP){
                    if(Refine943.trace(l,outline)){drawing=false;update()}else note("Draw a larger closed outline")
                    outline.clear()
                }
                invalidate();return true
            }
            if(tab==10&&sampling962&&e.actionMasked==MotionEvent.ACTION_UP&&rect.contains(e.x,e.y)){sampleSkin962((e.x-rect.left)/rect.width(),(e.y-rect.top)/rect.height());return true}
            if(compare==2&&!rect.isEmpty){
                wipe=((e.x-rect.left)/rect.width()).coerceIn(0f,1f)
                if(desk986&&e.actionMasked==MotionEvent.ACTION_UP)prefs.edit().putFloat("wipe993",wipe).apply()
                if(tab==24)split964=(((e.x-rect.left)/rect.width())*100).roundToInt().coerceIn(1,99)
                invalidate();return true
            }
            if(e.actionMasked==MotionEvent.ACTION_UP&&rect.contains(e.x,e.y)){
                val x=(e.x-rect.left)/rect.width();val y=(e.y-rect.top)/rect.height()
                if(tab==23){
                    val a=ungraded?:return true
                    val b=after?:return true
                    spot964="709    "+frame964(a,"709").spot(x,y)+"\nFilm   "+frame964(b,"Film").spot(x,y)
                    note(spot964);refresh()
                }else if(tab==4){
                    if(l.path.size>=Mask984.LIMIT&&l.path.none{it.time==pos})return true.also{note("Clear the track or edit an existing mark")}
                    l["X"]=(x*100).roundToInt();l["Y"]=(y*100).roundToInt()
                    if(l.path.isNotEmpty())l.pin(pos,l["X"],l["Y"])
                    update()
                }else if(tab<20)sample(x,y)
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
                2->{
                    selectedPoint=when(curveChannel){
                        in 4..6->hue%360
                        1->(r*100).roundToInt()
                        2->(g*100).roundToInt()
                        3->(bl*100).roundToInt()
                        else->((.2126*r+.7152*g+.0722*bl)*100).roundToInt()
                    }
                    tab=2
                }
                3->{
                    val patch=DoubleArray(3)
                    var count=0
                    for(i in -3..3)for(j in -3..3){
                        val c=b.getPixel(((x*b.width).toInt()+i).coerceIn(0,b.width-1),((y*b.height).toInt()+j).coerceIn(0,b.height-1))
                        val rgb=intArrayOf(Color.red(c),Color.green(c),Color.blue(c))
                        if(rgb.any{it<12||it>243})continue
                        for(n in 0..2)patch[n]+=rgb[n]/255.0
                        count++
                    }
                    if(count<30){note("Avoid clipped highlights and deep shadows");return@pick}
                    val gains=Refine943.balance(DoubleArray(3){patch[it]/count})?:return@pick note("Choose a neutral card under the subject light")
                    for(n in 0..2)l["gain$n"]=gains[n]
                    l["Warmth"]=0;l["Tint"]=0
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
        init {
            contentDescription=key+" colour wheel"
            setTag(R.id.du_coach_help,"Drag right to increase red or down to increase blue. The centre is neutral. Compare with bypass and watch the RGB parade.")
        }
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        private var oldR=0;private var oldB=0
        override fun onDraw(c:Canvas){
            val x=width/2f;val y=height/2f;val r=min(x,y)-dp(10)
            if(r<=0)return
            c.drawBitmap(wheelMap,null,RectF(x-r,y-r,x+r,y+r),paint)
            paint.color=base
            val u=x+r*l["$key red"]/100f;val v=y+r*l["$key blue"]/100f
            c.drawCircle(u,v,dp(8).toFloat(),paint);paint.color=ink;c.drawCircle(u,v,dp(5).toFloat(),paint)
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(exporting)return false
            parent.requestDisallowInterceptTouchEvent(true)
            val x=e.x-width/2f;val y=e.y-height/2f
            if(e.actionMasked==MotionEvent.ACTION_DOWN){oldR=l["$key red"];oldB=l["$key blue"]}
            if(e.actionMasked==MotionEvent.ACTION_CANCEL){l["$key red"]=oldR;l["$key blue"]=oldB;invalidate();preview();return true}
            val r=max(1f,max(hypot(x,y),min(width,height)/2f-dp(10)))
            l["$key red"]=(x*100/r).roundToInt();l["$key blue"]=(y*100/r).roundToInt()
            invalidate()
            if(e.actionMasked==MotionEvent.ACTION_UP)update()else if(desk986)sample993()
            return true
        }
    }
    private var curveChannel=0
    private var selectedPoint=50
    private var drawing=false
    private val outline=mutableListOf<Pair<Int,Int>>()
    private var panel972:TonePanel972?=null
    private fun toneEditor(page983:Int=0){
        if(Tone972.from(l)["m98.log"]==1)return note("Decode DU Log under Input first")
        if(!inputReady||matte||exporting)return note("Confirm input and close the matte or render first")
        if(panel972!=null)return
        if(page983!=0 && (ungraded==null || clipFrame!=pos))return note("Wait for the normalised frame")
        val target=l
        val saved=Tone972.from(target)
        val take=intent.getStringExtra("tone972").orEmpty()
        if(take.isNotEmpty()&&runCatching{Tone972.decode(take)["m98.log"]==1}.getOrDefault(false))return note("Use DU Log only when printing a take. This original is clean.")
        val start=saved.ifEmpty{runCatching{Tone972.decode(take)}.getOrDefault(Tone972.base())}
        panel972=TonePanel972(this,start,null,{ungraded},null){p,_->
            panel972=null
            if(p!=null){
                Tone972.put(target,p)
                target.on=true;intent.removeExtra("tone972");update()
            }
        }.also{it.show(page983)}
    }
    private fun curvePanel(){
        buttons(pill("Colour wheels"){toneEditor(1)},pill("Selective"){toneEditor(3)})
        buttons(pill("DU Tone curves",true){toneEditor()})
        val c=curveChannel
        val circular=c in 4..6
        val maxX=if(circular)360 else 100
        val interval=if(circular)0..359 else 1..99
        val span=if(c==4)180 else 100
        val controls=Refine943.points(l,c)
        val curve=Refine943.Curve(l,c)
        val selected=selectedPoint.coerceIn(interval)
        val key=Refine943.key(c,selected)
        val label=Refine943.channels[c]
        buttons(pill("$label  ▾"){pick("Curve",Refine943.channels){curveChannel=it;selectedPoint=if(it in 4..6)l["Hue"]%360 else 50;refresh()}},
            pill("Reset channel"){controls.forEach{l.p.remove(Refine943.key(c,it))}
                if(c<4)l.p.remove(label)
                update()})
        fun putPoint(at:Int,v:Int){
            if(at !in controls&&controls.size>=10)return note("Select an existing point or remove one")
            selectedPoint=at;l[Refine943.key(c,at)]=v.coerceIn(-span,span);update()
        }
        body.add(object:View(this){
            init {
                contentDescription=label+" curve"
                setTag(R.id.du_coach_help,"Select a point on the "+label+" curve. Left to right selects input. Raise or lower output. Check your change against bypass before resetting the channel.")
            }
            override fun onDraw(canvas:Canvas){
                val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=dp(1).toFloat()}
                p.color=0xff274058.toInt()
                for(i in 1..3){canvas.drawLine(i*width/4f,0f,i*width/4f,height.toFloat(),p);canvas.drawLine(0f,i*height/4f,width.toFloat(),i*height/4f,p)}
                fun y(x:Double):Float{
                    val dy=curve.at(x)/(2*span)
                    return (1-((if(c<4)x/100 else .5)+dy).coerceIn(.0,1.0)).toFloat()*height
                }
                p.color=teal;p.strokeWidth=dp(2).toFloat()
                for(i in 0 until maxX)canvas.drawLine(i*width.toFloat()/maxX,y(i.toDouble()),(i+1)*width.toFloat()/maxX,y(i+1.0),p)
                p.color=amber
                for(x in controls)canvas.drawCircle(x*width.toFloat()/maxX,y(x.toDouble()),dp(if(selected==x)6 else 4).toFloat(),p)
                p.strokeWidth=1f;canvas.drawLine(selected*width.toFloat()/maxX,0f,selected*width.toFloat()/maxX,height.toFloat(),p)
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                if(exporting)return false
                if(e.actionMasked==MotionEvent.ACTION_UP){
                    val x=(e.x*maxX/width).roundToInt().coerceIn(interval)
                    val near=controls.minByOrNull{abs(it-x)}
                    if(near!=null&&abs(near-x)<=maxX/50){selectedPoint=near;refresh()}
                    else putPoint(x,((1-e.y/height-(if(c<4)x/100.0 else .5))*2*span).roundToInt())
                }
                return true
            }
        },-1,140)
        bar(if(circular)"Hue °" else "Input %",interval,selected,50){x->
            if(selected in controls&&x!=selected){
                if(x in controls){note("This point already exists");refresh();return@bar}
                l[Refine943.key(c,x)]=l.p.remove(key)!!
            }
            selectedPoint=x;update()
        }
        bar("Change",-span..span,l[key],0){putPoint(selected,it)}
        buttons(pill("Add point"){putPoint(selected,curve.at(selected.toDouble()).roundToInt())},
            pill("Remove"){l.p.remove(key);update()})
        body.add(txt("Tap the graph to add or select up to ten points. Change the input to move a point. The picture picker sets the input. The graph shows this correction alone.",dim,12))
        if(c<4){
            body.add(txt("Original 94.3 adjustment",amber))
            slider("Knot",5..95)
            for(k in listOf("Master","Red","Green","Blue"))slider(k)
        }
    }
    private fun detectFaces(){
        val frame=ungraded?:return note("Wait for the input picture")
        val token=++ticket
        val target=l
        status.text="Finding faces on this frame…"
        worker.execute{
            val faces=runCatching{
                val b=frame.copy(Bitmap.Config.RGB_565,false)
                try{
                    val items=arrayOfNulls<android.media.FaceDetector.Face>(6)
                    android.media.FaceDetector(b.width,b.height,6).findFaces(b,items)
                    items.filterNotNull().filter{it.confidence()>=.4f}.map{face->
                        val p=PointF();face.getMidPoint(p)
                        val gap=face.eyesDistance()
                        intArrayOf((p.x*100/b.width).roundToInt(),((p.y+gap*.35)*100/b.height).roundToInt(),
                            (gap*124/b.width).roundToInt(),(gap*164/b.height).roundToInt())
                    }
                }finally{b.recycle()}
            }.getOrDefault(emptyList())
            runOnUiThread{
                if(token!=ticket||closed||target!==l)return@runOnUiThread
                summary()
                if(faces.isEmpty())note("No clear frontal face. Use Face light and tap a face manually.")
                else pick("Choose a face by centre",faces.mapIndexed{i,p->"Face ${i+1}   ·   ${p[0]}% across, ${p[1]}% down"}){i->
                    val v=faces[i]
                    for((index,k) in listOf("X","Y","Width","Height").withIndex())l[k]=v[index].coerceIn(1,100)
                    l.path.clear();l["Invert"]=0;l["Shape"]=1;l["Feather"]=55;l["Exposure"]=35;l["Highlights only"]=0
                    update()
                }
            }
        }
    }
    private fun animatePanel(){
        val pins=Refine943.keys(l)
        buttons(pill("Key strength"){
            if(pos==0||pos==1000)return@pill note("Use Start and End at the clip boundaries")
            if(pos !in pins&&pins.size>=8)return@pill note("Eight interior keys per layer")
            l["Animate"]=1;l["mix.$pos"]=l["Mix"];update()
        },pill("Clear keys"){pins.forEach{l.p.remove("mix.$it")};update()})
        for(t in pins){
            buttons(pill("${t/10.0}%   ·   ${l["mix.$t"]}%",t==pos){pos=t;seek.progress=t;preview();refresh()},
                pill("Remove"){l.p.remove("mix.$t");update()})
            if(pos==t)slider("mix.$t",0..100,label="Strength %")
        }
        body.add(txt("Set one correction per layer to animate exposure, balance and colour independently. Scrub, key strength, then set the value. Animate toggles all keys on this layer.",dim,12))
    }
    private var sampling962=false
    private var labPage=0
    private fun openLab(page:Int){
        tab=10+page;labPage=page;sampling962=false;compare=0
        scroll.scrollTo(0,0)
        if(matte){matte=false;preview()}
        refresh()
    }
    private fun labPanel(page:Int){
        val titles=listOf("SKIN  /  Colour selection","DRIVE  /  Before stock","TONE  /  Print response","SPLIT  /  Colour balance","LIGHTS  /  Printer points")
        labPage=page
        body.add(txt(titles[page],amber,13))
        val disabled=l["Lab bypass"]==1
        buttons(pill(if(disabled)"Enable lab" else "Bypass lab",disabled){l["Lab bypass"]=if(disabled)0 else 1;update()},
            pill("Reset page"){ask("Reset this page?","Only this group on layer ${layer+1} will reset."){
                sampling962=false;Print962.clear(l,page);update()
            }},pill(if(l.on)"Layer ${layer+1}" else "Enable layer",!l.on){if(!l.on){l.on=true;update()}else chooseLayer()})
        if(disabled||!l.on)body.add(txt("Bypassed  ·  Settings are saved",amber))
        fun control(key:String,range:IntRange,label:String=key)=slider(key,range,label=label)
        when(page){
            0->{
                buttons(toggle("Skin lock"),pill(if(sampling962)"Cancel pick" else "Pick skin",sampling962){
                    if(clipFrame!=pos||ungraded==null||!inputReady){note("Wait for the source frame");return@pill}
                    sampling962=!sampling962;compare=0;refresh()
                })
                if(sampling962)body.add(txt("Touch a lit patch of skin in the picture.",teal))
                control("Skin strength",0..100,"Protection %")
                control("Skin target",0..359,"Target °")
                control("Skin width",5..90,"Width °")
                control("Skin hue",-45..45,"Skin hue °")
                control("Skin light",-100..100,"Skin light")
                body.add(txt("Pick samples the input. Similar colours across the frame are affected. Lock protects the selected range from this layer's grade. Hue and light apply last.",dim,12))
            }
            1->{
                control("Drive",-300..300,"EV × 100")
                control("Heat",-100..100,"Temperature")
                control("Cast",-100..100,"Tint")
                control("Push",-200..200,"Push × 100")
                control("Separation",-100..100)
                body.add(txt("100 EV units = one stop. Positive tint adds magenta. Push increases development contrast. Pull softens it.",dim,12))
            }
            2->{
                val index=l["Stock tone"].coerceIn(Print962.profiles.indices)
                buttons(pill(Print962.profiles[index]+"  ▾",index>0){
                    pick("Tone profile",Print962.profiles){l["Stock tone"]=it;update()}
                },toggle("Tonal bypass"))
                control("Tone mix",0..100,"Profile %")
                control("Print density",-100..100)
                control("Film contrast",-100..100)
                control("Film colour",-100..100,"Saturation")
                control("Compression",0..100)
                control("Toe",-100..100,"Black toe")
                control("Shoulder",-100..100)
                control("Grey",10..90,"Grey pivot %")
            }
            3->{
                buttons(toggle("Swap"),pill("Teal + gold"){l["Shade hue"]=190;l["Light hue"]=36;l["Split"]=38;l["Swap"]=0;update()})
                control("Split",0..100,"Strength %")
                control("Shade hue",0..359,"Shadows °")
                control("Light hue",0..359,"Highlights °")
                control("Balance point",10..90,"Crossover")
                control("Sky guard",0..100,"Sky guard %")
                body.add(txt("Sky guard reduces the split tint in brighter blues and cyans. Swap exchanges the two colours.",dim,12))
            }
            4->{
                for((k,color) in listOf("R" to 0xffff998e.toInt(),"G" to teal,"B" to 0xff99c7ff.toInt(),"link" to amber)){
                    val key="Printer $k"
                    val n=l[key]
                    val rail=row()
                    rail.add(txt(if(k=="link")"Linked" else k,color,15),58,-1)
                    for(change in listOf(-1,1)){
                        if(change==1)rail.add(txt("%+d".format(java.util.Locale.US,n),color,16).apply{gravity=Gravity.CENTER},58,-1)
                        rail.add(pill(if(change<0)"−" else "+"){
                            l[key]=(n+change).coerceIn(-24,24);update()
                        }.apply{contentDescription="$key $change";tag="studio.$key.$change"},0,-1,1f,3)
                    }
                    body.add(rail,-1,51)
                }
                body.add(txt("12 points = one stop. Linked adds the same exposure to R, G and B while retaining their offsets.",dim,12))
            }
        }
        body.add(txt("${Prism942.names[l["Look"]]}   ·   ${l["Mix"]}% layer strength",teal,12))
        body.add(txt("Hold a slider label to reset it. Scroll the tabs for Skin, Drive, Tone, Split and Lights.",dim,12))
    }
    private fun sampleSkin962(x:Float,y:Float){
        val b=ungraded?:return
        if(clipFrame!=pos||cachedFrame961!=recipe.finish["Frame961"])return note("Wait for the source frame")
        val cx=(x*b.width).toInt();val cy=(y*b.height).toInt()
        var r=0;var g=0;var blue=0;var count=0
        for(j in max(0,cy-2)..min(b.height-1,cy+2))for(i in max(0,cx-2)..min(b.width-1,cx+2)){
            val pixel=b.getPixel(i,j)
            r+=Color.red(pixel);g+=Color.green(pixel);blue+=Color.blue(pixel);count++
        }
        val d=255.0*count
        if(!Print962.pick(l,r/d,g/d,blue/d))return note("Choose a more colourful patch")
        sampling962=false;update()
    }

    private val history964=Revisions964()
    private var category964=0
    private var fav964=false
    private var smart964=false
    private var thumbnail964:Bitmap?=null
    private val thumbs964=mutableMapOf<Int,Bitmap>()
    @Volatile private var sheet964=0
    private var zone964=0
    private var zebra964=0
    private var spot964=""
    private var overlay964:Bitmap?=null
    private var head964=0
    private var tail964=1000
    private var muted964=false
    private var layout964=1
    private var split964=50
    private var versionWipe964=false
    internal var proof964=""
    private fun frame964(b:Bitmap,label:String):Frame942{
        val m=Bitmap.createScaledBitmap(b,144,96,true)
        val px=IntArray(144*96)
        m.getPixels(px,0,144,0,0,144,96)
        return Frame942(px,144,96,label)
    }
    private fun open964(n:Int){
        compare=0;tab=n;drawing=false;sampling962=false;scroll.scrollTo(0,0)
        if(matte){matte=false;preview()}else if(n==23&&Scopes985.wide(signal985()))preview()
        refresh()
    }
    private fun browser964(){
        val b=ungraded?:return body.add(txt("Waiting for a converted frame",dim))
        val list=prefs.getStringSet("favourite964",emptySet()).orEmpty().toMutableSet()
        val smart=Film964.recommendations(frame964(b,"709").pixels)
        buttons(pill("Collection",!fav964&&!smart964){
            pick("Film collections",Film961.collections){category964=it;fav964=false;smart964=false;refresh()}
        },pill("Favourites",fav964){fav964=true;smart964=false;refresh()},
            pill("Suggest",smart964){smart964=true;fav964=false;refresh()})
        val first=Film961.FIRST+3*category964
        val ids=when{
            fav964->list.mapNotNull{it.toIntOrNull()}.filter{Film961.valid(it)}.sorted()
            smart964->smart.second
            else->(first..first+2).toList()
        }
        val title=if(fav964)"SAVED STOCKS" else if(smart964)smart.first else Film961.collections[category964]
        buttons(pill("‹"){category964=(category964+9)%10;fav964=false;smart964=false;refresh()},
            txt(title,amber,12).apply{gravity=Gravity.CENTER},pill("›"){category964=(category964+1)%10;fav964=false;smart964=false;refresh()})
        if(ids.isEmpty())body.add(txt("Hold a stock in Collection to keep it here.",dim))
        if(thumbnail964!==b){thumbnail964=b;thumbs964.clear()}
        val cycle=++sheet964
        val needed=mutableMapOf<Int,ImageView>()
        for(group in ids.chunked(3)){
            val row=row()
            for(stock in group){
                val item=row(true)
                val image=ImageView(this).apply{scaleType=ImageView.ScaleType.CENTER_CROP;contentDescription=Prism942.names[stock]}
                item.add(image,-1,74)
                val key=stock.toString()
                val button=pill((if(key in list)"★ " else "")+Film961.stock(stock).name,l["Look"]==stock){
                    val use={l["Look"]=stock;l.on=true;if(l["Mix"]==0)l["Mix"]=100;update()}
                    if(intent.getStringExtra("profile").orEmpty().contains("PRINT"))ask("Printed take","Add a second creative look?",use) else use()
                }
                button.tag="studio.stock.$stock"
                button.setOnLongClickListener{
                    if(!list.add(key))list.remove(key)
                    prefs.edit().putStringSet("favourite964",list).apply()
                    refresh();true
                }
                image.setOnClickListener{button.performClick()}
                image.setOnLongClickListener{button.performLongClick()}
                item.add(button)
                row.add(item,0,-2,1f,3)
                thumbs964[stock]?.let{image.setImageBitmap(it)}?:run{needed[stock]=image}
            }
            body.add(row)
        }
        if(needed.isNotEmpty())worker.execute{
            val w=96;val h=64
            val scale=max(w.toFloat()/b.width,h.toFloat()/b.height)
            val mini=Bitmap.createScaledBitmap(b,ceil(b.width*scale).toInt().coerceAtMost(1024),ceil(b.height*scale).toInt().coerceAtMost(1024),true)
            val pixels=IntArray(w*h)
            mini.getPixels(pixels,0,w,(mini.width-w)/2,(mini.height-h)/2,w,h)
            for((stock,image) in needed){
                if(closed||sheet964!=cycle)break
                val out=IntArray(w*h){i->
                    val c=pixels[i];Prism942.rgb(Color.red(c)/255.0,Color.green(c)/255.0,Color.blue(c)/255.0,stock,100,0)
                }
                val bmp=Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888)
                runOnUiThread{if(!closed&&cycle==sheet964){thumbs964[stock]=bmp;image.setImageBitmap(bmp)}}
            }
        }
        buttons(pill("Blend with…"){
            pick("Second stock · same input",Film961.names){l["Second stock"]=it+Film961.FIRST;l["Stock blend"]=50;update()}
        },pill("Clear blend"){l.p.remove("Second stock");l.p.remove("Stock blend");update()})
        if(Film961.valid(l["Second stock"]))slider("Stock blend",0..100,l,Film961.stock(l["Second stock"]).name)
        body.add(txt("Cropped samples at full strength on Rec.709 input. Tap to apply. Hold to save a favourite. Suggest uses light and colour distribution.",dim,12))
    }
    private fun versions964(){
        fun move(n:Int){
            val text=history964.move(n)?:return note("No more steps")
            recipe=Recipe943.read(text);layer=0;update()
        }
        val prefix="rev964.$id/"
        buttons(pill("Undo"){move(-1)},pill("Redo"){move(1)},pill("Snapshot"){name("Save this local grade"){n->
            val save={prefs.edit().putString(prefix+n,recipe.encode()).apply();refresh()}
            if(prefs.contains(prefix+n))ask("Replace $n?","Replace this saved version?",save) else save()
        }})
        body.add(txt("${history964.previous} back   /   ${history964.ahead} forward    ·    Local grade only",teal,12))
        buttons(pill("Export LUT"){cube964()},pill("Grade JSON"){json964()})
        for(key in prefs.all.keys.filter{it.startsWith(prefix)}.sorted()){
            val text=prefs.getString(key,"")?:continue
            val n=key.removePrefix(prefix)
            buttons(pill(n){ask("Restore $n?","Keep this source, input conversion and linked scene. Replace local layers and finish."){
                recipe=Recipe943.read(text);layer=0;compare=0;update()
            }},pill("Wipe vs $n"){revision964(Recipe943.read(text))},pill("Remove"){ask("Remove $n?","Only this saved version will be removed."){
                prefs.edit().remove(key).apply();refresh()
            }})
        }
        body.add(txt("Tap a saved name to restore. Wipe compares this time with a saved grade. Drag the divider. LUTs include global creative colour only. JSON records the recipe and linked scene without media or private file paths.",dim,12))
    }
    private fun chemistry964(){
        val f=recipe.finish
        fun set(vararg values:Int){
            for((i,k) in Film964.keys.withIndex()){
                f.p.remove(k);if(i in values.indices)f[k]=values[i]
            }
            if(values.isNotEmpty())f.on=true
            update()
        }
        buttons(pill("Bleach"){set(68,0,5)},pill("Expired"){set(5,45,36,12)},pill("Night flare"){set(20,-10,0,8,66,63)})
        for(k in Film964.keys)slider(k,when(k){"Cross process"->-100..100;"Streak gate"->0..95;else->0..100},f)
        buttons(pill(if(f.on)"Bypass FX" else "Enable FX"){f.on=!f.on;update()},pill("Clear print"){set()})
        body.add(txt("Silver deepens contrast and reduces colour. Cross process shifts dyes. Diffusion softens the frame. Streak gate limits horizontal flares to bright light.",dim,12))
    }
    private var palette985=0
    private var limit985=250
    private var angle985=123
    private var guide985=true
    private var gain985=1
    private fun signal985()=when{
        hlg->Scopes985.HLG
        transform!=null->-1
        else->incoming
    }
    private fun scopes964(){
        val b=after?:return
        val a=ungraded?:return
        val target=recipe.finish["Colour target"]
        val source=signal985()
        val raw=if(Scopes985.wide(source))source963?.let{frame964(it,"Original").pixels} else null
        val frame=frame964(b,"DU Film")
        val baseline=frame964(ref?:a,if(ref==null)"Rec.709" else "Reference")
        Scope942.kinds.mapIndexed{i,n->pill(n,i==zone964){zone964=i;refresh()}}.chunked(3).forEach{buttons(*it.toTypedArray())}
        if(zone964==2){
            buttons(pill("Hue guide",guide985){guide985=!guide985;refresh()},
                pill("$angle985°"){angle985=if(angle985==128)118 else angle985+5;refresh()},
                pill("Gain ×$gain985"){gain985=if(gain985==4)1 else gain985*2;refresh()})
            body.add(txt("Compare hue direction only. Skin brightness and saturation vary naturally.",dim,12))
        }
        for(f in listOf(baseline,frame)){
            body.add(Scope942(this).apply{
                kind=zone964;data=f;gain=gain985;skin=guide985;angle985=this@Studio943.angle985
            },-1,if(zone964==2)176 else 124)
        }
        buttons(pill("Save still"){saveStill()},pill("Reference"){references()},
            pill("Use input"){ref=null;compare=0;refresh()})
        buttons(pill("Import photo or video frame"){matchReference982(true)})
        Scopes985.modes.mapIndexed{i,name->pill(name,i==zebra964){
            compare=0;zebra964=i
            if(i==4&&Scopes985.wide(source)&&raw==null)preview()
            refresh()
        }}.chunked(3).forEach{buttons(*it.toTypedArray())}
        val help=when(zebra964){
            2->Scopes985.legend(palette985)
            3->"Warning hue identifies channels. Bright ≥$limit985 · faint ≤${255-limit985}."
            4->when{
                source<0->"Source gamut unavailable for a custom LUT."
                !Scopes985.wide(source)->"Rec.709 working primaries fit inside this output. Already clipped detail cannot be measured."
                raw==null->"Reading original colour…"
                else->"Magenta marks original colours outside ${Optics963.targets[target].name} before input conversion. The working grade uses Rec.709."
            }
            5->"Colour shows channel dominance. Saturated objects can resemble a cast."
            6->"Orange shows RGB differences against ${baseline.label}. Match framing before comparing."
            else->spot964.ifEmpty{"Tap the picture to compare input and grade."}
        }
        body.add(txt(help,amber,13))
        buttons(pill(Scopes985.palettes[palette985]+" palette"){
            pick("False colour",Scopes985.palettes){palette985=it;zebra964=2;compare=0;refresh()}
        },pill("RGB ${255-limit985} / $limit985"){
            pick("Warning threshold",listOf("Exact limits","5 / 250","12 / 243")){limit985=listOf(255,250,243)[it];zebra964=3;compare=0;refresh()}
        })
        overlay964=when(zebra964){
            0->null
            1->frame.mask(0,95,100,false)
            2->frame.mask(0,0,100,true,palette985)
            else->frame.analysis985(zebra964,limit985,baseline.pixels,source,target,raw)
        }
        display.invalidate()
        val current=Scopes985.read(frame.pixels,limit985,raw,source,target)
        body.add(txt(Scopes985.summary(listOf(current),target,limit985,Scopes985.read(baseline.pixels,limit985)),dim,13))
        buttons(pill("Range report",true){report985(null)},pill("Output"){open964(18)})
    }

    /** Take three independently rendered measurements inside the selected range.
     * Do not write to the camera roll or carry the scope overlays into the grade. */
    private fun report985(continueExport:((String)->Unit)?){
        val j=report?:return
        if(exporting||!inputReady||matte)return note("Confirm input and close the matte first")
        val r=effective().apply{eco965=true}
        val target=r.finish["Colour target"]
        val source=signal985()
        val input=transform;val useHlg=hlg;val matrix=matrix();val range=declaredRange
        val limit=limit985
        val baseline=ref?.let{Scopes985.read(frame964(it,"Reference").pixels,limit)}
        val times=listOf(10,50,90).map{head964+(tail964-head964)*it/100}.distinct()
        val token=++ticket
        exporting=true;status.text="Checking colour · tap to cancel"
        worker.execute{
            val file=File(cacheDir,"report985-${System.nanoTime()}.png")
            val result=runCatching{
                fun image(time:Int,raw:Boolean):IntArray{
                    val recipe=if(!raw)r else Recipe943(mutableListOf()).apply{
                        eco965=true;finish["Frame961"]=r.finish["Frame961"]
                    }
                    Render943.render(this,src,file,recipe,j.duration,time,if(raw)null else input,
                        !raw&&useHlg,-1,false,matrix,range){closed||token!=ticket}
                    val bitmap=checkNotNull(BitmapFactory.decodeFile(file.path))
                    return try{frame964(bitmap,"Check").pixels}finally{bitmap.recycle()}
                }
                val readings=times.mapIndexed{i,t->
                    check(token==ticket&&!closed)
                    runOnUiThread{if(token==ticket&&!closed)status.text="Checking ${i+1}/${times.size} · tap to cancel"}
                    val raw=if(Scopes985.wide(source))image(t,true)else null
                    Scopes985.read(image(t,false),limit,raw,source,target)
                }
                Scopes985.summary(readings,target,limit,baseline)+"\nSampled at 10%, 50% and 90% of the range. Motion and lighting changes can affect these values."
            }
            file.delete()
            runOnUiThread{
                exporting=false
                if(closed||isDestroyed)return@runOnUiThread
                summary()
                if(token!=ticket)return@runOnUiThread
                val text=result.getOrElse{"Range analysis unavailable. Inspect Scopes before exporting."}
                if(continueExport!=null)continueExport(text)
                else AlertDialog.Builder(this).setTitle("Technical grading report").setMessage(text)
                    .setPositiveButton("Close",null).setNeutralButton("Copy"){_,_->
                        getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("DU colour report",text))
                    }.show()
            }
        }
    }
    private fun motion964(){
        body.add(txt("MOTION PROOF    /    Rec.709 MP4",teal,12))
        buttons(pill("Rows",layout964==1){layout964=1;compare=0;refresh()},pill("Columns",layout964==2){layout964=2;compare=0;refresh()},pill("Divider",layout964==3){layout964=3;compare=2;ref=null;display.wipe=.5f;split964=50;refresh()})
        if(layout964==3)bar("Split %",1..99,split964,50){split964=it;display.wipe=it*.01f;ref=null;compare=2;refresh()}
        buttons(pill("Play grade"){movie964(4,true)},pill("Field check"){open964(27)})
        buttons(pill("Play proof",true){movie964(layout964,true)},pill("Save proof"){movie964(layout964,false)})
        body.add(txt(if(layout964==3)"Rec.709 on the left. DU Film on the right." else "Source, Rec.709, DU Film. A source already in Rec.709 can match the second image.",dim,13))
        body.add(txt("Play renders up to 5 seconds (2 in Eco) from the scrubber within the chosen range. Save uses the whole selected range. Review at final size for grain and blur.",dim,12))
        buttons(pill("Set range"){open964(25)},pill("Still comparison"){triptych()})
    }
    private fun delivery964(){
        val j=report?:return
        val duration=j.duration*(tail964-head964)/1000
        body.add(txt("${CineMath94.text(j.duration*head964/1000,2)} – ${CineMath94.text(j.duration*tail964/1000,2)} s    /    ${CineMath94.text(duration,2)} s",teal,13))
        buttons(pill("Mark in"){if(pos<tail964)head964=pos else note("Move before Out");refresh()},
            pill("Mark out"){if(pos>head964)tail964=pos else note("Move after In");refresh()},pill("Full clip"){head964=0;tail964=1000;refresh()})
        buttons(pill(if(muted964)"Muted" else "Keep sound",muted964){muted964=!muted964;refresh()},
            pill(if(large)"65³ detail" else "33³ detail"){large=!large;preview();refresh()})
        buttons(pill("720p proxy"){movie964(4,false)},pill("16-bit PNG"){still964()},pill("Motion proof"){open964(24)})
        buttons(pill("Render grade",true){exportDialog()},pill("Report"){open964(26)})
        val gb=cacheDir.usableSpace/1e9
        val pixels=min(j.width,j.height).coerceAtMost(2160).toDouble()*max(j.width,j.height).coerceAtMost(3840)
        val fps=if(recipe.finish["Delivery fps"]==0)j.cadence.fps else Film964.rate(Optics963.rates[recipe.finish["Delivery fps"]])
        body.add(txt("${CineMath94.text(gb,1)} GB free   ·   ${if(Render943.hot(this))"Cool the phone" else "Thermal check OK"}",amber,13))
        body.add(txt("Uncompressed RGB16 estimate ${CineMath94.text(pixels*fps*duration*6/1e9,2)} GB before crop. Actual compression varies. Allow room for two copies. In, Out and mute apply to this session only. PNG is the current SDR frame.",dim,12))
    }
    private fun save964(file:File,mime:String,name:String){
        output=file
        retryMime965=mime;retryName965=name
        runCatching{
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime)
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"DU_${name.substringBeforeLast('.')}_" +System.currentTimeMillis()+"."+name.substringAfterLast('.')),44)
        }.onFailure{output=null;file.delete();note("Cannot open the document picker")}
    }
    private fun asset964(name:String,mime:String,done:(File)->Unit={save964(it,mime,name)},make:(File,()->Boolean)->Unit){
        if(saving965||retry965!=null)return note("Finish the previous save in Field first")
        if(exporting||!inputReady||after==null)return note("Wait for a confirmed preview")
        val token=++ticket
        exporting=true;status.text="Preparing · tap to stop"
        worker.execute{
            val f=File(cacheDir,"asset964-${System.nanoTime()}."+name.substringAfterLast('.'))
            val result=runCatching{make(f){closed||token!=ticket};check(f.length()>0)}
            runOnUiThread{
                exporting=false
                if(closed||token!=ticket||result.isFailure){
                    f.delete();if(!closed){summary();note(result.exceptionOrNull()?.message?:"Cancelled")}
                }else{summary();done(f)}
            }
        }
    }
    private fun cube964(){
        val r=effective()
        pick("Creative LUT · Rec.709",listOf("17³ compact","33³ standard","65³ detailed")){i->
            val size=listOf(17,33,65)[i]
            ask("Export $size³ creative LUT?","Global colour, stocks, signature colour and chemistry. Excludes grain, diffusion, source conversion and output transforms. Bypass masks, animation, mixers and effect nodes first."){
                asset964("Rec709-$size.cube","application/octet-stream"){f,_->Film964.creative(f,r,size)}
            }
        }
    }
    private fun json964(){
        val text=org.json.JSONObject().put("format","DU Camera 97.2").put("input",declaration)
            .put("inputRange",declaredRange).put("working","Rec.709").put("cube",if(large)65 else 33)
            .put("local",org.json.JSONArray(recipe.encode())).put("scene",scene?.let{prefs.getString(it,null)}?.let{org.json.JSONArray(it)})
            .put("inThousandths",head964).put("outThousandths",tail964).put("muted",muted964).toString(2)
        asset964("Grade.json","application/json"){f,_->f.writeText(text)}
    }
    private fun still964(){
        val j=report?:return
        if(!inputReady||matte||Render943.hot(this))return note("Check heat, confirm input and close the matte first")
        val r=effective().apply{review=Review964(5)}
        val input=transform;val hdr=hlg;val big=large;val space=matrix();val range=declaredRange;val at=pos
        asset964("Rec709.png","image/png"){f,stop->
            Render943.render(this,src,f,r,j.duration,at,input,hdr,-1,big,space,range,abort=stop)
            f.inputStream().use{check(it.skip(24)==24L&&it.read()==16){"Check PNG depth"}}
        }
    }
    private fun revision964(r:Recipe943){
        val j=report?:return
        if(!inputReady)return note("Confirm input first")
        val input=transform;val hdr=hlg;val big=large;val space=matrix();val range=declaredRange;val at=pos
        r.incoming=incoming
        scene?.let{prefs.getString(it,null)}?.let{r.layers.addAll(Recipe943.read(it).layers)}
        r.finish["Frame961"]=recipe.finish["Frame961"]
        var bmp:Bitmap?=null
        asset964("Revision.png","image/png",{f->
            f.delete();versionWipe964=true;ref=bmp;compare=2;display.wipe=.5f;display.invalidate();note("Saved on left · current on right")
        }){f,stop->
            Render943.render(this,src,f,r,j.duration,at,input,hdr,-1,big,space,range,abort=stop)
            bmp=checkNotNull(BitmapFactory.decodeFile(f.path))
        }
    }
    private fun heat965()=if(Build.VERSION.SDK_INT>=29)getSystemService(PowerManager::class.java).currentThermalStatus else -1
    private fun battery965()=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    private fun eco965()=when(prefs.getInt("load965",0)){
        1->true
        2->false
        else->slow986>0||Bench965.economy(true,heat965(),battery965())
    }
    private var lastEco965=false
    internal var comparison965=""
        private set
    private var copy965=""
    private var retry965:File?=null
    private var retryMime965=""
    private var retryName965=""
    private var saving965=false
    internal fun loop965()=player965?.isShowing==true
    internal fun dismiss965(){player965?.dismiss()}
    private var proofFile965:File?=null
    private var proofKey965=""
    private var player965:AlertDialog?=null
    private fun clear965(){
        proofFile965?.delete();proofFile965=null;proofKey965=""
    }
    private fun bench965(){
        val battery=battery965()
        val heat=Bench965.thermal(heat965())
        val load=prefs.getInt("load965",0)
        body.add(txt("FIELD CHECK    /    $heat    ·    "+(if(battery in 0..100)"$battery%" else "Battery —")+
            "    ·    "+CineMath94.text(cacheDir.usableSpace/1e9)+" GB free",teal,13))
        fun select(i:Int){prefs.edit().putInt("load965",i).apply();clipFrame=-1;clear965();refresh();preview()}
        buttons(pill("Adaptive",load==0){select(0)},pill("Eco",load==1){select(1)},pill("Detail",load==2){select(2)})
        body.add(txt((if(eco965())"Eco · 384 × 216 cap" else "Detail · 640 × 400 cap")+
            "    /    Monitor only\nAdaptive saves power when warm or at 20% battery. Exports keep full settings.",dim,12))
        buttons(pill("Play grade",true){movie964(4,true)},pill("Clear loop"){clear965();refresh()})
        body.add(txt(if(proofFile965==null)"Render a short loop for review." else "One temporary loop ready. Play again to reuse the same grade and range.",dim,12))
        buttons(pill("Compare still"){pick965()},pill("Check input"){open964(8)})
        body.add(txt(comparison965.ifBlank{"Choose a matching Rec.709 PNG of the same frame and crop, such as a Samsung standard conversion. Compares against the converted input before film effects."},amber,13))
        body.add(txt("SIGNAL    /    "+declaration+"\n"+(report?.let{it.codec+"    "+it.width+" × "+it.height+"    "+it.signal.optString("pix_fmt")}?: "Reading source")+
            "\n16-bit processing · 8-bit monitor · 10-bit ProRes or 16-bit FFV1",ink,13))
        buttons(pill("Render tools"){open964(25)},pill("Report"){open964(26)})
        if(copy965.isNotBlank())body.add(txt(copy965,teal,12))
        retry965?.let{file->buttons(pill("Retry save"){retry965=null;save964(file,retryMime965,retryName965)},
            pill("Discard copy"){file.delete();retry965=null;copy965="Temporary copy discarded";refresh()})}
    }
    private fun pick965(){
        if(clipFrame!=pos||ungraded==null)return note("Wait for the converted input")
        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/png")
            .addCategory(Intent.CATEGORY_OPENABLE),965)}.onFailure{note("No image picker available")}
    }
    internal fun compare965(u:Uri){
        val frame=ungraded?:return
        val at=pos
        if(clipFrame!=at)return
        worker.execute{
            val text=runCatching{
                val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                contentResolver.openInputStream(u)!!.use{BitmapFactory.decodeStream(it,null,opts)}
                require(opts.outMimeType=="image/png"&&opts.outWidth>0&&opts.outHeight>0){"Choose a PNG frame"}
                val aspect=frame.width.toDouble()*opts.outHeight/(opts.outWidth.toDouble()*frame.height)
                require(abs(aspect-1)<.015){"Match orientation and crop before comparison"}
                while(max(opts.outWidth,opts.outHeight)/opts.inSampleSize.coerceAtLeast(1)>1024)
                    opts.inSampleSize=opts.inSampleSize.coerceAtLeast(1)*2
                opts.inJustDecodeBounds=false
                val ref=contentResolver.openInputStream(u)!!.use{checkNotNull(BitmapFactory.decodeStream(it,null,opts))}
                fun sample(b:Bitmap):IntArray{
                    val small=Bitmap.createScaledBitmap(b,96,96,true)
                    return IntArray(96*96).also{small.getPixels(it,0,96,0,0,96,96);if(small!==b)small.recycle()}
                }
                val result=Bench965.delta(sample(frame),sample(ref))
                ref.recycle()
                result+"\n96 × 96 sample · check alignment and exposure. This is not a calibrated colour test."
            }.getOrElse{"Match the source crop and select an SDR PNG."}
            runOnUiThread{if(!closed&&frame===ungraded&&at==pos){
                comparison965=text;if(tab==27)refresh()
            }}
        }
    }
    private fun play965(file:File,title:String){
        val v=VideoView(this)
        val dialog=AlertDialog.Builder(this).setTitle(title).setView(v)
            .setPositiveButton("Close",null).create()
        player965=dialog
        val watch=object:Runnable{
            override fun run(){
                if(closed||!dialog.isShowing)return
                if(Render943.hot(this@Studio943)){
                    dialog.dismiss();note("Playback paused to cool the phone")
                }else v.postDelayed(this,2000)
            }
        }
        dialog.setOnDismissListener{
            v.removeCallbacks(watch);v.stopPlayback()
            if(player965===dialog)player965=null
        }
        v.setOnPreparedListener{it.isLooping=true;v.start()}
        v.setOnErrorListener{_,_,_->dialog.dismiss();clear965();note("Preview decoder unavailable. Try Save proof.");true}
        v.setOnClickListener{if(v.isPlaying)v.pause() else v.start()}
        dialog.show()
        v.layoutParams=v.layoutParams.apply{height=(resources.displayMetrics.heightPixels*.58f).toInt()}
        v.setVideoPath(file.path)
        v.postDelayed(watch,2000)
    }
    private fun movie964(kind:Int,play:Boolean){
        val j=report?:return
        val start=j.duration*head964/1000
        val end=j.duration*tail964/1000
        val from=if(play)(pos*j.duration/1000).coerceIn(start,max(start,end-1.0)) else start
        val eco=play&&eco965()
        val length=if(play)min(if(eco)2.0 else 5.0,end-from) else end-from
        if(length<.25)return note("Select at least a quarter second")
        val review=Review964(kind,from,length,muted964,split964)
        val title=if(kind==4)"Graded loop" else Review964.names[kind]
        val key=listOf(review,effective().encode(),incoming,hlg,declaredRange,transform?.path,large,eco).joinToString("|")
        if(play){
            if(Render943.hot(this))return note("Cool the phone before playback")
            proofFile965?.takeIf{it.exists()&&key==proofKey965}?.let{play965(it,title);return}
            clear965()
        }
        renderCopy(Render943.Delivery.Share,review,eco){file->
            if(!play)save964(file,"video/mp4",if(kind==4)"Proxy.mp4" else "Compare.mp4")
            else{
                proofFile965=file;proofKey965=key
                if(tab==27)refresh()
                play965(file,title)
            }
        }
    }
    private fun receipt964(){
        if(copy965.isNotBlank())body.add(txt(copy965,teal,12))
        body.add(txt("LAST RENDER    /    File inspection",teal,12))
        val text=proof964.ifBlank{prefs.getString("proof964.$id","").orEmpty()}
        if(text.isNotEmpty()){
            body.add(txt(text,ink,14))
            buttons(pill("Save report"){asset964("Report.txt","text/plain"){f,_->f.writeText(text)}})
        }else body.add(txt("Make a copy or a motion proof first. This report checks the temporary render before saving.",dim))
        body.add(txt("SOURCE    /    File timing",amber,12))
        body.add(txt(report?.summary.orEmpty(),dim,13))
        body.add(txt("The average file rate cannot confirm sensor timing. Check fixed capture in Takes → File report. Audio offsets describe track timing only.",dim,12))
    }
    private fun opticsPanel(){
        val f=recipe.finish
        val page=tab-15
        fun control(key:String,label:String=key,range:IntRange=0..100)=slider(key,range,f,label)
        fun reset(){for(k in Optics963.pages[page])f.p.remove(k)}
        fun preset(vararg values:Int){
            reset()
            for((i,n) in values.withIndex())f[Optics963.pages[page][i]]=n
            f.on=true;update()
        }
        val title=listOf("LIGHT SPILL","FILM TEXTURE","LENS FIELD","DELIVERY","FRAME MATCH")[page]
        body.add(txt("$title    /    "+when(page){
            3->"SDR monitor"
            4->"Single source"
            else->if(f.on)"After crop" else "FX bypassed"
        },if(page<3&&!f.on)amber else teal,12))
        when(page){
            0->{
                buttons(pill("Ember"){preset(48,38,89,57,12,92)},pill("Amber"){preset(56,65,70,64,34,78)},pill("Pearl"){preset(28,47,55,74,18,13)})
                control("Halation","Amount");control("Spread");control("Edge","Edge isolation")
                control("Gate","Highlight threshold",0..95)
                control("Halo hue","Hue °",0..359);control("Halo colour","Saturation")
                body.add(txt("Higher isolation removes colour from the bright core. Lower the threshold for softer lights. Finish → Halo adds a separate halo.",dim,12))
            }
            1->{
                buttons(*Optics963.gauges.mapIndexed{i,name->pill(name,f["Gauge"]==i){
                    f["Gauge"]=i;if(f["Emulsion"]==0)f["Emulsion"]=36;f.on=true;update()
                }}.toTypedArray())
                buttons(pill("Moving",f["Still grain"]==0){f["Still grain"]=0;update()},
                    pill("Frozen",f["Still grain"]==1){f["Still grain"]=1;update()})
                control("Emulsion","Grain amount");control("Grain bias","Protect blacks and whites")
                body.add(txt("8 mm is coarse. 65 mm is fine. Scrub to sample the moving texture. Check grain at final size in a short copy. Finish → Grain is additive.",dim,12))
            }
            2->{
                buttons(pill("Soft glass"){preset(24,39,68,22,80)},pill("Spotlight"){preset(45,18,75,68,100)},pill("Corners"){preset(0,57,65,52,52)})
                control("Defocus","Radial blur");control("Vignette");control("In focus","Clear radius")
                control("Falloff","Feather",1..100);control("Roundness")
                control("Centre X","Centre X %");control("Centre Y","Centre Y %")
                body.add(txt("Blur and shading share a protected centre. Adjust it within the final crop. Both effects are reversible.",dim,12))
            }
            3->{
                val target=f["Colour target"]
                fun choice(i:Int)=pill(Optics963.targets[i].name,i==target){f["Colour target"]=i;update()}
                buttons(choice(0),choice(1),choice(2))
                buttons(choice(3),choice(4))
                buttons(pill("Timing  ·  "+Optics963.rateLabels[f["Delivery fps"]]+"  ▾"){
                    pick("Output fps · may duplicate or drop frames",Optics963.rateLabels){f["Delivery fps"]=it;update()}
                },pill("Restore source"){reset();update()})
                body.add(txt(when(target){
                    4->"10/16-bit masters only. SDR grade mapped to HLG at 75% reference white. Clipped highlights stay clipped."
                    3->"Rec.709 grade in a BT.2020 container. Original gamut limits remain."
                    2->"D65 white, P3 primaries and sRGB transfer. Use a colour-managed viewer."
                    1->"Rec.709 primaries with sRGB transfer for managed screen playback."
                    else->"Standard SDR video for editing, playback and sharing."
                },amber,13))
                body.add(txt("Source timing preserves frame timestamps. Fixed rates duplicate or drop frames to keep duration. Export writes a new copy.",dim,12))
            }
            4->{
                buttons(pill("Moving comparison"){open964(24)})
                buttons(pill("Three frames",compare==4){triptych()},pill("Film only",compare==0){compare=0;display.invalidate();refresh()})
                body.add(txt("01   /   "+originalName()+"   ·   decoded before conversion",ink))
                body.add(txt("02   /   Rec.709   ·   technical conversion only",ink))
                body.add(txt("03   /   DU Film   ·   "+Prism942.names[l["Look"]],ink))
                body.add(txt("Scrub one timeline or tap Full view. A Rec.709 source can match the middle panel. All three show the same crop. Export saves the grade alone.",dim,12))
            }
        }
        if(page<3)buttons(pill(if(f.on)"Bypass FX" else "Enable FX"){f.on=!f.on;update()},pill("Reset page"){reset();update()})
    }
    private fun originalName()=when{
        hlg->"HLG source"
        transform!=null->if(declaration.startsWith("Samsung"))"Samsung Log" else "Log source"
        incoming!=0->Profile982.name(incoming)
        else->"SDR source"
    }
    private fun triptych(){
        sampling962=false;matte=false;compare=4;tab=19
        scroll.scrollTo(0,0);refresh();preview()
    }
    private fun drawThree(c:Canvas,w:Int,h:Int,pen:Paint){
        val raw=source963?:return
        val images=listOf(raw,ungraded?:return,after?:return)
        val labels=listOf(originalName(),"Rec.709","DU Film")
        val columns=raw.width.toFloat()/raw.height<w.toFloat()/h
        val sw=if(columns)w/3f else w.toFloat()
        val sh=if(columns)h.toFloat() else h/3f
        pen.style=Paint.Style.FILL
        pen.textSize=min(dp(12).toFloat(),sw/8f)
        for((i,b) in images.withIndex()){
            val s=min(sw/b.width,sh/b.height)
            val x=(if(columns)sw*i else 0f)+(sw-b.width*s)/2
            val y=(if(columns)0f else sh*i)+(sh-b.height*s)/2
            c.drawBitmap(b,null,RectF(x,y,x+b.width*s,y+b.height*s),pen)
            val text=labels[i]
            pen.color=0xcb07111d.toInt()
            c.drawRoundRect(x+dp(3),y+dp(3),x+dp(17)+pen.measureText(text),y+dp(23),dp(9).toFloat(),dp(9).toFloat(),pen)
            pen.color=when(i){0->ink;1->teal;else->amber}
            c.drawText(text,x+dp(10),y+dp(17),pen)
        }
        pen.color=Color.WHITE
    }

    private var share972:ToneShare972?=null
    private fun stop972(){
        if(share972?.cancel()==false){note("Finishing file save");return}
        share972=null;exporting=false;status.text="Copy cancelled"
    }
    private fun shareCurves972(){
        if(!inputReady||incoming!=0||hlg||transform!=null||matte||!l.on)
            return note("Use an enabled layer on an SDR Rec.709 source. Use Render for a converted source.")
        val p=Tone972.from(l)
        if(p.isEmpty())return note("Apply DU Tone curves on this layer first.")
        pick("Share curves · full SDR clip",listOf("AVC · H.264","HEVC · H.265")){codec->
            val rates=listOf(6,12,24,50,80)
            pick("Target video rate · source dimensions",rates.map{"$it Mb/s"}){index->
                ask("Save a separate MP4?","Only the selected layer’s DU Tone curves and their LUTs apply across the full clip. Use Render for grain, diffusion, masks, other layers, animation and finishing. Keep Studio open.") {
                    if(exporting||Render943.hot(this))return@ask note("Render currently unavailable")
                    exporting=true;ticket++;status.text="Creating copy · tap to stop"
                    val task=ToneShare972(this,src,p,codec==1,rates[index]){message->
                        share972=null;exporting=false;status.text=message;note(message)
                    }
                    share972=task
                    task.start()
                }
            }
        }
    }
    private fun film961(){
        buttons(pill(if(intent.getStringExtra("tone972").isNullOrEmpty())"DU Tone curves" else "Review take curves",true){toneEditor()},pill("Share curves"){shareCurves972()})
        val look=l["Look"]
        val crop=recipe.finish["Frame961"].coerceIn(Film961.ratios.indices)
        val printed=intent.getStringExtra("profile").orEmpty().contains("PRINT")
        body.add(txt("FILM ENGINE   /   "+declaration,teal,12))
        if(printed)body.add(txt("Film already printed. Any extra look adds colour.",amber))
        fun setStock(value:Int){
            if(!inputReady){inputMenu();return}
            val apply={
                l["Look"]=value;l.on=true;if(value==0)l.p.remove("Stock blend")
                if(l["Mix"]==0)l["Mix"]=100
                matte=false;compare=0;update()
            }
            if(printed&&value!=0)ask("Second creative grade?","This file already contains a film stock.",apply) else apply()
        }
        buttons(pill("Make cinematic",true){
            val saved=duSharedPreferences("du.cinema94",0).getInt("film961",Film961.DEFAULT)
            setStock(if(Film961.valid(look))look else saved.takeIf{Film961.valid(it)}?:Film961.DEFAULT)
        },pill("Input profile"){inputMenu()})
        buttons(pill(Prism942.names[look]+"  ▾",look!=0){
            pick("Collection",Film961.collections){family->
                val first=Film961.FIRST+family*3
                pick(Film961.collections[family],(first..first+2).map{Prism942.names[it]}){setStock(first+it)}
            }
        },pill("No stock"){setStock(0)})
        buttons(pill("Colour Coach",true){page986(29)},pill("Shots"){page986(30)},pill("Deliver"){page986(31)})
        buttons(pill("Signature looks",true){toneEditor(4)},pill("Analysis"){open964(23)})
        buttons(pill("Nodes",true){open964(28)},pill("Masks"){open964(4)})
        buttons(pill("Colour lab"){openLab(labPage)},pill("Print tone"){openLab(2)},pill("Print lab"){openLab(3)})
        buttons(pill("Film FX"){tab=15;scroll.scrollTo(0,0);refresh()},pill("Compare 3"){triptych()},pill("Delivery"){tab=18;scroll.scrollTo(0,0);refresh()})
        buttons(pill("Stocks"){open964(20)},pill("Versions"){open964(21)},pill("Chemistry"){open964(22)})
        buttons(pill("Scopes"){open964(23)},pill("Motion"){open964(24)},pill("Render tools"){open964(25)})
        buttons(pill("Field check"){open964(27)},pill("Play grade"){movie964(4,true)})
        slider("Mix",0..100,label="Layer strength")
        buttons(pill("Crop  ·  "+Film961.ratios[crop]){
            pick("Centre crop · preview and copy",Film961.ratios){recipe.finish["Frame961"]=it;clipFrame=-1;update()}
        },pill("Classic DU LUTs"){pick("Classic DU LUTs",Prism942.names.take(17)){setStock(it)}})
        body.add(txt("Layer "+(layer+1)+"   /   "+l.label+"   ·   "+(if(l.on)"Active" else "Bypassed"),amber))
        body.add(txt("Keep the source. Compare before exporting an MP4, ProRes or FFV1 copy. For Log, use a confirmed technical LUT in Input.",dim,12))
    }
    private fun refresh(){
        body.removeAllViews();strip.removeAllViews();sheet964++
        sections.forEachIndexed{i,s->
            strip.add(pill(s,tab==i){
                if(i==19){triptych();return@pill}
                if(compare==4||i>=20)compare=0
                sampling962=false;tab=i;drawing=false;outline.clear();scroll.scrollTo(0,0)
                if(matte&&tab!=3){matte=false;preview()}else if(i==23&&Scopes985.wide(signal985()))preview()
                refresh()
            },-2,45,0f,3)
        }
        strip.post{
            val item=strip.getChildAt(tab)?:return@post
            val host=strip.parent as? HorizontalScrollView?:return@post
            host.scrollTo((item.left+item.right-host.width)/2,0)
        }
        display.invalidate()
        if(!inputReady&&tab in 20..26){
            body.add(txt("Confirm the input before using this tool.",amber))
            buttons(pill("Choose input"){open964(8)})
            return
        }
        when(tab){
            0->{
                buttons(pill(l.label+"  ▾"){chooseLayer()},pill(if(l.on)"Bypass" else "Enable",!l.on){l.on=!l.on;update()},pill("Reset"){ask("Reset layer?","Restore neutral controls on this layer only."){recipe.layers[layer]=Layer943(l.label);update()}})
                slider("Exposure",-300..300,label="EV × 100")
                if(l.p.containsKey("gain0"))buttons(pill("Clear neutral gains"){repeat(3){l.p.remove("gain$it")};update()})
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
            2->curvePanel()
            3->{
                buttons(toggle("Select"),pill("Matte",matte){matte=!matte;update()},pill("Clear"){l["Select"]=0;l["Protect"]=0;matte=false;update()})
                body.add(txt("Tap the subject to isolate or protect its colours. Sample the source before grading.",dim,12))
                slider("Hue",0..360);slider("Band",1..180);slider("Rotate",-180..180)
                for(k in listOf("Chroma","Brightness","Density","Luma sat","Deep sat"))slider(k)
                body.add(txt("HSL qualifier",amber))
                for(k in listOf("Hue width","Sat centre","Softness","Luma","Range","Protect"))slider(k,if(k=="Protect")0..100 else 1..100)
            }
            4->{
                fun addMask971(next:Layer943){
                    if(recipe.layers.size>=6)return note("Six layers per clip. Remove a layer first.")
                    drawing=false;outline.clear();compare=0;matte=false
                    recipe.layers.add(next);layer=recipe.layers.lastIndex;update()
                }
                masks984()
                body.add(txt("DU masks   /   New layer",amber))
                buttons(pill("Outside"){
                    if(l["Shape"]==0)note("Outline a subject or choose a window first.")
                    else addMask971(l.outside971())
                },pill("Radial"){addMask971(Layer943("Radial").apply{
                    this["Shape"]=1;this["Exposure"]=25;this["Feather"]=95;this["Width"]=42;this["Height"]=38
                })},pill("Linear"){addMask971(Layer943("Linear").apply{
                    this["Shape"]=3;this["Exposure"]=-35;this["Feather"]=95;this["Height"]=50
                })})
                body.add(txt("Outside copies and inverts the current window and its motion. Each layer can be adjusted separately.",dim,12))
                val shapes=listOf("Global","Ellipse","Rectangle","Gradient","Freehand")
                buttons(pill((shapes.getOrNull(l["Shape"])?:"Painted")+"  ▾"){pick("Window",shapes){
                    drawing=it==4;outline.clear();compare=0
                    if(!drawing){l["Shape"]=it;l.stencil=null}
                    refresh();if(!drawing)update()
                }},toggle("Invert"))
                buttons(pill("Face light"){l["Highlights only"]=0;l["Shape"]=1;l["Exposure"]=35;l["Feather"]=55;l["Width"]=17;l["Height"]=25;update()},
                    pill("Sky"){l["Highlights only"]=50;l["Shape"]=3;l["Exposure"]=-60;l["Feather"]=85;update()},pill("Window"){l["Highlights only"]=55;l["Shape"]=2;l["Exposure"]=-50;update()})
                buttons(pill(if(drawing)"Cancel draw" else "Draw outline",drawing){drawing=!drawing;outline.clear();compare=0;refresh()},
                    pill("Find faces"){drawing=false;detectFaces()})
                body.add(txt(if(drawing)"Trace the subject on the picture. Lifting your finger closes the outline and replaces this mask and path." else "Tap to position. Sky and Window favour bright pixels. Set Highlights only to 0 for all tones.",dim,12))
                for(m in l.path)buttons(pill("${m.time/10.0}%    ·    ${m.x}, ${m.y}"){pos=m.time;seek.progress=pos;preview();refresh()},pill("Remove"){l.path.remove(m);update()})
                if(l["Shape"] in 1..3)for(k in listOf("Width","Height"))slider(k,1..100)
                slider("Highlights only",0..95)
            }
            5->{
                buttons(pill("Open node editor",true){open964(28)})
                buttons(pill("Add layer"){if(recipe.layers.size>=6)note("Six layers per clip")else{recipe.layers.add(Layer943("Layer ${recipe.layers.size+1}"));layer=recipe.layers.lastIndex;update()}},
                    pill("Rename"){name("Layer name"){l.label=it;update()}},pill("Delete"){if(recipe.layers.size>1){recipe.layers.removeAt(layer);layer=0;update()}})
                recipe.layers.forEachIndexed{i,a->
                    buttons(pill("${i+1}   ${a.label}",layer==i){layer=i;refresh()},
                        pill(if(a.on)"On" else "Off",a.on){a.on=!a.on;update()},
                        pill("↑"){if(i>0){java.util.Collections.swap(recipe.layers,i,i-1);layer=i-1;update()}},
                        pill("↓"){if(i<recipe.layers.lastIndex){java.util.Collections.swap(recipe.layers,i,i+1);layer=i+1;update()}})
                }
                slider("Mix",0..100,label="Start %");buttons(toggle("Animate"));slider("End",0..100,label="End %")
                animatePanel()
            }
            6->{
                buttons(pill("Colour wheels"){toneEditor(1)},pill("Selective"){toneEditor(3)})
                buttons(pill("Reference match",true){matchReference982()},pill("Pipeline"){pipeline982()})
                recipe.layers.firstOrNull{it["t972.m98.version"]==1&&it["t972.m98.log"]==0}?.let{matched->
                    bar("Matched layer strength",0..100,matched["t972.m98.strength"],75){
                        matched["t972.m98.strength"]=it;update()
                    }
                    bar("Skin guard",0..100,matched["t972.m98.skin"],70){
                        matched["t972.m98.skin"]=it;update()
                    }
                }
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
                buttons(pill("Scopes · "+Scope942.kinds[scopes]){scopes=(scopes+1)%Scope942.kinds.size;refresh()})
                for((label,b) in listOf("Grade" to after,"Reference" to (ref?:ungraded))){
                    if(b==null)continue
                    val thumb=Bitmap.createScaledBitmap(b,128,96,true)
                    val a=IntArray(128*96);thumb.getPixels(a,0,128,0,0,128,96)
                    body.add(Scope942(this).apply{kind=scopes;data=Frame942(a,128,96,label)},-1,138)
                }
            }
            7->{
                val f=recipe.finish
                buttons(pill("46 looks"){pick("DU looks",Prism942.names){l["Look"]=it;update()}},
                    pill(if(large)"65³" else "33³"){large=!large;preview();refresh()},
                    pill(if(f.on)"Bypass FX" else "Enable FX"){f.on=!f.on;update()})
                body.add(txt("${Prism942.names[l["Look"]]}   /   Tetrahedral   ·   SDR",amber))
                slider("Mix",0..100);slider("Deep sat")
                for(k in listOf("Noise","Halo","Bloom","Threshold","Sharp","Grain")){
                    slider(k,when(k){"Noise"->0..50;"Grain"->0..25;"Threshold"->0..95;else->0..100},f,if(k=="Noise")"Temporal NR" else k)
                }
                slider("Motion guard",0..100,f)
                slider("Guard",0..100,f,"Edge guard")
                slider("Grain size",1..5,f)
                slider("Grain tone",0..100,f)
                slider("Shadow grain",0..100,f)
                slider("Highlight grain",0..100,f)
                body.add(txt("Grain tone protects shadows and whites. Size uses output pixels. Guards limit strong differences around motion and edges.",dim,12))
                body.add(txt("Temporal NR runs on export. Check motion and grain in a test copy. The smaller preview can exaggerate bloom.",dim,12))
            }
            9->film961()
            in 10..14->labPanel(tab-10)
            in 15..19->opticsPanel()
            20->browser964()
            21->versions964()
            22->chemistry964()
            23->scopes964()
            24->motion964()
            25->delivery964()
            26->receipt964()
            28->nodes984()
            29->coach986()
            30->shots986()
            31->deliver986()
            27->bench965()
            8->{
                body.add(txt(intent.getStringExtra("profile").orEmpty()+"   /   $declaration",amber))
                body.add(txt(report?.summary?:"Reading metadata",dim,12))
                buttons(pill("Input profile"){inputMenu()},pill("Range · $declaredRange"){pick("Source video range",listOf("Limited","Full")){clipFrame=-1;declaredRange=if(it==0)"tv" else "pc";update()}})
                body.add(txt(report?.signal?.optString("identified").orEmpty(),teal,13))
                buttons(pill("DU Log / LogC3 / PQ"){conversions982()},pill("Pipeline"){pipeline982()})
                if(hlg||incoming==Profile982.PQ){
                    buttons(pill("Analyse highlights"){
                        val frame=ungraded
                        if(frame==null||clipFrame!=pos||cachedKnee983!=recipe.knee983(hlg)){
                            note("Wait for the converted frame, then try again.")
                        }else{
                            val values=frame964(frame,"Converted").pixels
                            val light=Lens102.light(values,144,96,.5f,.5f)
                            val start=light.knee()
                            AlertDialog.Builder(this@Studio943).setTitle("Highlight roll-off")
                                .setMessage("Converted preview · "+light.whites+"% near a channel limit. Median "+light.median+"/255. Try compression starting at "+start+"% of linear white. This changes SDR conversion for preview and export. Clipped source detail cannot be restored.")
                                .setNegativeButton("Keep current",null)
                                .setPositiveButton("Apply"){_,_->recipe.finish["HDR knee"]=start;clipFrame=-1;update()}.show()
                        }
                    })
                    val knees=(10..90 step 5).toList()
                    buttons(pill("HDR knee · "+recipe.knee983(hlg)+"%"){
                        pick("Start highlight compression",knees.map{"$it% of linear white"}){i->
                            recipe.finish["HDR knee"]=knees[i];clipFrame=-1;update()
                        }
                    },pill("Default knee"){recipe.finish.p.remove("HDR knee");clipFrame=-1;update()})
                }
                inputTools962()
                body.add(txt("Use a matching Log to Rec.709 cube once. Confirm curve, gamut and range with the camera operator. An SDR copy already converted by Gallery needs no input LUT.",dim,12))
            }
        }
        body.add(View(this),-1,60)
        if(after!=null&&inputReady)summary()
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
        if(matte||scene!=null||recipe.finish.on&&listOf("Noise","Sharp","Grain","Bloom","Halo").any{recipe.finish[it]>0})return note("Bypass Finish effects and Matte, then unlink the scene to calibrate")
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
        val model=Refine943.calibrate(patches(current),patches(target))?:return note("No reliable improvement. Use two aligned 6 × 4 colour charts with varied, unclipped patches.")
        ask("Confirm chart alignment","Use only two matching 6 × 4 charts filling the frame in the same light. Linear RGB error over ${model.n} reserved patches drops from ${(model.before*10000).roundToInt()/100.0}% to ${(model.after*10000).roundToInt()/100.0}%. Add a layer and save it under this lens name."){
            val a=Layer943("Lens match")
            a["Matrix"]=1;for(i in 0..8)a["M$i"]=model.matrix[i]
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
        if(matte||scene!=null||recipe.finish.on&&listOf("Noise","Sharp","Grain","Bloom","Halo").any{recipe.finish[it]>0})return note("Bypass Finish effects and Matte, then unlink the scene to match")
        fun measure(b:Bitmap):Pair<Double,DoubleArray>?{
            val values=Array(3){mutableListOf<Double>()}
            val levels=mutableListOf<Double>()
            for(j in 0..31)for(i in 0..31){
                val c=b.getPixel(i*b.width/32,j*b.height/32)
                val rgb=doubleArrayOf(Color.red(c)/255.0,Color.green(c)/255.0,Color.blue(c)/255.0)
                if(rgb.min()<.055||rgb.max()>.95)continue
                val y=.2126*rgb[0]+.7152*rgb[1]+.0722*rgb[2]
                levels.add(Prism942.linear(y))
                if(rgb.max()-rgb.min()<.12)for(n in 0..2)values[n].add(rgb[n]/y)
            }
            if(levels.size<100||values[0].size<30)return null
            return levels.sorted()[levels.size/2] to DoubleArray(3){values[it].sorted()[values[it].size/2]}
        }
        val a=measure(current)?:return note("Choose a frame with visible neutral midtones")
        val b=measure(target)?:return note("Choose a reference with visible neutral midtones")
        val d=DoubleArray(3){b.second[it]-a.second[it]}
        val ev=(log2(b.first/a.first)*100).roundToInt().coerceIn(-200,200)
        val warm=((d[0]-d[2])*200).roundToInt().coerceIn(-80,80)
        val tint=((d[1]-(d[0]+d[2])/2)*280).roundToInt().coerceIn(-80,80)
        if(recipe.layers.size>=6)return note("Remove a layer first")
        val proposal=Layer943("Match")
        proposal["Exposure"]=ev;proposal["Warmth"]=warm;proposal["Tint"]=tint
        val table=Paint943.Table(proposal)
        val trial=Bitmap.createScaledBitmap(current,240, max(1,240*current.height/current.width),true).copy(Bitmap.Config.ARGB_8888,true)
        val pixels=IntArray(trial.width*trial.height)
        trial.getPixels(pixels,0,trial.width,0,0,trial.width,trial.height)
        for(i in pixels.indices){
            val c=pixels[i]
            val rgb=doubleArrayOf(Color.red(c)/255.0,Color.green(c)/255.0,Color.blue(c)/255.0)
            table.map(rgb)
            pixels[i]=Color.rgb((rgb[0]*255).roundToInt(),(rgb[1]*255).roundToInt(),(rgb[2]*255).roundToInt())
        }
        trial.setPixels(pixels,0,trial.width,0,0,trial.width,trial.height)
        val images=row()
        for(bmp in listOf(current,trial,target))images.add(ImageView(this).apply{setImageBitmap(bmp)},0,130,1f,2)
        AlertDialog.Builder(this).setTitle("Match neutral midtones").setMessage("Current  /  Estimate  /  Reference\nMedian light ${(a.first*100).roundToInt()}% vs reference ${(b.first*100).roundToInt()}%. Add ${ev/100.0} EV, warmth $warm and tint $tint on a separate layer? Check the wipe and bypass to compare.").setView(images)
            .setPositiveButton("Add layer"){_,_->
                recipe.layers.add(proposal);layer=recipe.layers.lastIndex;compare=2;update()
            }.setNegativeButton("Cancel",null).show()
    }

    private fun source984():Bitmap?{
        if(!inputReady||clipFrame!=pos||ungraded==null){note("Confirm Input and wait for this frame");return null}
        if(Film961.aspects[recipe.finish["Frame961"]]>0){
            note("Select full source framing under Film before positioning a mask. Reapply the crop after grading.")
            return null
        }
        return ungraded
    }
    private fun inspect984(){
        drawing=false;outline.clear();compare=0;matte=true
        update()
    }
    private fun find984(background:Boolean=false,objects:Boolean=false){
        val frame=source984()?:return
        val target=l;val token=++ticket
        status.text=if(objects)"Finding objects…" else "Selecting people…"
        worker.execute{
            val result=runCatching{
                if(objects)Detect984.objects(frame).mapIndexed{i,box->
                    val mask=Detect984.objectMask(frame,box)
                    val label="Object ${i+1}  ·  ${box.centerX()*100/frame.width}% across  ·  "+if(mask==null)"Box" else "Colour region"
                    label to {
                        val x=box.centerX()*100/frame.width;val y=box.centerY()*100/frame.height
                        if(mask==null){
                            target.path.clear();target.stencil=null;target["Shape"]=2;target["X"]=x;target["Y"]=y
                            target["Width"]=max(1,box.width()*50/frame.width);target["Height"]=max(1,box.height()*50/frame.height)
                            target["Invert"]=0;target["Feather"]=20
                        }else Mask984.attach(target,mask,x,y)
                    }
                }else{
                    val map=Vision32.mask(frame)?:error("Person model unavailable. Try a manual window.")
                    val data=Mask984.people(map,frame.width,frame.height)
                    val (x,y)=Mask984.centre(data)
                    listOf("People" to {
                        Mask984.attach(target,data,x,y)
                        if(background)target["Invert"]=1
                    })
                }
            }
            runOnUiThread{
                if(closed||isDestroyed||token!=ticket||target!==l)return@runOnUiThread
                summary()
                result.onSuccess{options->
                    fun use(i:Int){
                        if(target!==l||token!=ticket||exporting)return
                        options[i].second();target["Highlights only"]=0;target["Skin key"]=0
                        inspect984()
                    }
                    if(options.isEmpty())note("No object proposal. Try a different frame or outline.")
                    else if(objects)pick("Object regions",options.map{it.first},::use)
                    else use(0)
                }.onFailure{note(if(objects)"Object detector unavailable. Use an outline." else it.message?:"No person mask")}
            }
        }
    }
    private fun masks984(){
        body.add(txt("Select on ${l.label}",teal,15))
        buttons(pill("People"){find984()},pill("Background"){find984(true)},pill("Objects"){find984(objects=true)})
        buttons(pill("Face"){if(source984()!=null)detectFaces()},pill(if(l["Skin key"]!=0)"Clear skin" else "Skin",l["Skin key"]!=0){
            l["Skin key"]=1-l["Skin key"];inspect984()
        },pill("Sky grade"){
            l["Shape"]=3;l["Invert"]=0;l["Y"]=57;l["Height"]=42;l["Feather"]=45
            l["Highlights only"]=32;l["Skin key"]=0;l["Exposure"]=-30;l.path.clear()
            inspect984()
        })
        buttons(pill("Refine brush"){
            val image=source984()?:return@pill
            drawing=false
            Brush984(this,image,l,pos){inspect984()}.open()
        },pill(if(matte)"Show grade" else "Show mask",matte){compare=0;matte=!matte;update()},pill("Nodes"){open964(28)})
        body.add(txt("Selections replace this node’s window. Teal in the brush shows window coverage. White in the mask includes colour keys and opacity. Show grade to check the result.",dim,12))
        if(l["Skin key"]!=0){
            slider("Skin target",0..359,label="Skin hue");slider("Skin width",1..90,label="Skin tolerance")
        }
        if(l["Shape"]==5)body.add(txt("Painted mask · tap the picture to move its centre. Use Pin and Track for motion.",amber,12))
        buttons(pill("− Step"){step984(-1)},pill("Pin centre"){
            if(l.path.size>=Mask984.LIMIT&&l.path.none{it.time==pos})return@pill note("Remove one mark first")
            val xy=l.point(pos);l.pin(pos,xy.first,xy.second);update()
        },pill("+ Step"){step984(1)})
        buttons(pill("Track from here"){track()},pill("Clear path"){l.path.clear();update()})
        slider("Feather",1..100)
        slider("Exposure",-300..300,label="EV × 100")
        slider("Warmth");slider("Contrast",-95..100);slider("Chroma",label="Saturation")
        body.add(txt("Step follows nominal frame rate within the 1,000-position timeline. Tap the image to correct a pinned centre. For sky, position the gradient and adjust Highlights only.",dim,12))
    }
    private fun step984(direction:Int){
        val j=report?:return
        val rate=j.cadence.fps.takeIf{it.isFinite()&&it>0}?:j.trackFps.coerceAtLeast(1).toDouble()
        val step=(1000.0/max(1.0,rate*j.duration)).roundToInt().coerceAtLeast(1)
        pos=(pos+direction*step).coerceIn(0,1000);seek.progress=pos;preview();refresh()
    }
    private fun template984(){
        val keys=prefs.all.keys.filter{it.startsWith("node984.")}.sorted()
        if(keys.isEmpty())return note("Save your first node template here")
        pick("Local node templates",keys.map{it.removePrefix("node984.")}){i->
            val key=keys[i]
            pick("Template",listOf("Load local graph","Delete template")){item->
                if(item==1)ask("Delete template?","Current grades stay in place."){prefs.edit().remove(key).apply()}
                else ask("Replace local nodes?","Loads the saved grade, masks, paths and finish. Current input conversion stays attached to this source. Review positions on the new clip."){
                    val next=runCatching{Recipe943.read(prefs.getString(key,null)!!)}.getOrNull()?:return@ask note("Template unreadable")
                    recipe=next;layer=0;matte=false;compare=0;clipFrame=-1;update()
                }
            }
        }
    }
    private fun nodes984(){
        body.add(txt("DU    /    NODE STUDIO",amber,15))
        body.add(txt("Tap a node to edit. Stacked branches share one input and average their enabled results.",dim,12))
        val graph=Graph984(this,recipe.layers,layer,declaration){i->
            if(!exporting)when(i){
                -1->open964(8)
                -2->open964(7)
                else->{layer=i;refresh()}
            }
        }
        buttons(pill("Zoom −"){graph.scale993(-1)},pill("Zoom +"){graph.scale993(1)},pill(if(l.on)"Bypass" else "Enable"){l.on=!l.on;update()})
        body.add(HorizontalScrollView(this).apply{
            addView(graph);post{scrollTo(max(0,graph.offset()-width/2+dp(77)),0)}
        })
        fun addNode(label:String,parallel:Boolean=false,fx:Int=0){
            if(recipe.layers.size>=6)return note("Six nodes per local graph. Remove a node first.")
            val next=Layer943(label)
            next["Parallel"]=if(parallel)1 else 0;next["Effect984"]=fx;next["Intensity984"]=38
            if(fx==5)next["Mix"]=70
            val group=Nodes984.groups(recipe.layers).first{layer in it}
            layer=group.last()+1;recipe.layers.add(layer,next);update()
        }
        buttons(pill("+ Serial"){addNode("Grade ${recipe.layers.size+1}")},pill("+ Parallel"){addNode("Branch",true)},
            pill("+ Effect"){pick("Independent effect",Nodes984.effects.drop(1)){addNode(Nodes984.effects[it+1],false,it+1)}})
        buttons(pill("Input"){open964(8)},pill("+ Reference"){matchReference982()},pill("Finish"){open964(7)})
        val kind=l["Effect984"]
        body.add(txt("${layer+1}    /    ${l.label}    ·    "+Nodes984.effects[kind],teal,15))
        buttons(pill(if(l.on)"Bypass" else "Enable",!l.on){l.on=!l.on;compare=0;update()},
            pill("Compare node"){compare984()},pill("Rename"){name("Node name"){l.label=it;update()}})
        buttons(pill(if(layer>0&&l["Parallel"]==1)"Parallel" else "Serial",layer>0&&l["Parallel"]==1){
            if(layer==0)note("First node starts the graph")else{l["Parallel"]=1-l["Parallel"];update()}
        },pill(Nodes984.blends[l["Blend984"]]+"  ▾"){pick("Blend with this node’s input",Nodes984.blends){l["Blend984"]=it;update()}})
        slider("Mix",0..100,label="Opacity %")
        if(kind==5){
            body.add(txt("Restore skin from the converted source. Place this node after creative grades.",dim,12))
            slider("Skin target",0..359,label="Skin hue");slider("Skin width",1..90,label="Tolerance")
        }else{
            if(kind!=0)slider("Intensity984",0..100,label=Nodes984.effects[kind])
            if(l["t972.m98.version"]==1){
                bar("Match strength",0..100,l["t972.m98.strength"],75){l["t972.m98.strength"]=it;update()}
                bar("Skin guard",0..100,l["t972.m98.skin"],70){l["t972.m98.skin"]=it;update()}
            }
            buttons(pill("Signature looks"){toneEditor(4)})
            buttons(pill("Balance"){open964(0)},pill("Wheels"){toneEditor(1)},pill("Selective"){toneEditor(3)})
        }
        buttons(pill("Masks"){open964(4)},pill("Layer order"){open964(5)},pill("Remove"){
            if(recipe.layers.size<=1)note("Keep at least one grade node")else ask("Remove this node?",l.label){
                recipe.layers.removeAt(layer);layer=layer.coerceAtMost(recipe.layers.lastIndex);recipe.layers.first()["Parallel"]=0;update()
            }
        })
        buttons(pill("Save template"){name("Template name"){label->
            val k="node984."+label
            fun store(){prefs.edit().putString(k,recipe.encode()).apply();note("Template saved on device")}
            if(prefs.contains(k))ask("Replace template?",label){store()}else store()
        }},pill("Load template"){template984()})
        body.add(txt("Templates store local nodes and finishing controls. Clip input, external technical LUTs and linked scene grades stay separate.",dim,12))
    }
    private fun compare984(){
        if(!inputReady||ungraded==null||clipFrame!=pos||matte)return note("Wait for a developed frame first")
        val r=effective()
        val chosen=layer
        val id=++ticket
        val time=pos;val sec=report?.duration?:return
        val file=transform;val useHlg=hlg;val matrix=matrix();val range=declaredRange;val big=large
        status.text="Comparing ${l.label}…"
        worker.execute{
            val f=File(cacheDir,"node984-${System.nanoTime()}.png")
            val result=runCatching{
                fun draw(on:Boolean):Bitmap{
                    r.layers[chosen].on=on
                    Render943.render(this,src,f,r,sec,time,file,useHlg,-1,big,matrix,range){id!=ticket||closed}
                    return checkNotNull(BitmapFactory.decodeFile(f.path))
                }
                draw(false) to draw(true)
            }
            f.delete()
            runOnUiThread{
                if(id!=ticket||closed||isDestroyed)return@runOnUiThread
                summary()
                val pair=result.getOrNull()?:return@runOnUiThread note("Comparison unavailable")
                val images=row()
                for(b in listOf(pair.first,pair.second))images.add(ImageView(this).apply{setImageBitmap(b);scaleType=ImageView.ScaleType.FIT_CENTER},0,260,1f,2)
                AlertDialog.Builder(this).setTitle("Bypassed    /    Enabled").setView(images).setPositiveButton("Close",null).show()
            }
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
            var lostAt=-1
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
                    val samples=minOf(32,990-start,maxOf(2,ceil(sec*(990-start)*.008).toInt()))
                    for(i in 1..samples){
                        check(ticket==token&&!closed&&!Render943.hot(this))
                        val at=start+(990-start)*i/samples
                        val next=frame(at)
                        val pt=Mask984.follow(prev,next,128,96,xx,yy)
                        if(pt==null){lostAt=at;break}
                        xx=pt.first;yy=pt.second;prev=next;marks+=Mark943(at,xx*100/128,yy*100/96)
                    }
                }finally{mm.release()}
            }
            runOnUiThread{
                if(token!=ticket||closed||current!==l)return@runOnUiThread
                summary()
                if(result.isFailure||marks.size<2){
                    if(lostAt>=0)note("Lost at ${lostAt/10.0}%. Tap a textured feature and try again.")
                    else note("No confident track. Pin a textured feature manually.")
                }
                else {
                    val prior=current.path.filter{it.time<start}
                    val keep=marks.take((Mask984.LIMIT-prior.size).coerceAtLeast(0))
                    if(keep.size<2){summary();note("Remove earlier pins to allow tracking");return@runOnUiThread}
                    val msg=if(lostAt>=0)"Low confidence at ${lostAt/10.0}%. Tap the subject there and track again." else "Last mark at ${keep.last().time/10.0}%. Review each mark."
                    ask("${keep.size} positions","Keep earlier pins and replace this path from ${start/10.0}%? $msg"){
                        current.path.clear();current.path.addAll(prior+keep)
                        if(lostAt>=0&&current.path.size<Mask984.LIMIT){pos=lostAt;seek.progress=pos}
                        update()
                    }
                }
            }
        }
    }
    private var pending=""
    private val saved962 get()=File(noBackupFilesDir,"samsung-log-962.cube")
    private fun compatible962():Boolean {
        val s=report?.signal?:return false
        return Log962.matches(intent.getStringExtra("profile").orEmpty(),s.optString("color_transfer"),
            s.optString("color_space"),s.optString("color_primaries"),s.optString("pix_fmt"),s.optString("color_range"))
            &&s.optString("color_range")==declaredRange
    }
    private fun remember962(f:File){
        worker.execute{
            val result=runCatching{
                val pin=Log962.digest(f)
                val tmp=File.createTempFile("remember",".cube",noBackupFilesDir)
                try{
                    Log962.copyVerified(f,tmp,pin)
                    check(tmp.renameTo(saved962))
                    check(prefs.edit().putString("samsung962",pin).commit())
                }finally{tmp.delete()}
            }
            runOnUiThread{if(!closed){note(if(result.isSuccess)"Saved on this device" else "Could not remember this LUT");refresh()}}
        }
    }
    private fun recall962(){
        val pin=prefs.getString("samsung962",null)?:return
        if(!compatible962()||inputReady)return
        status.text="Checking your saved Samsung Log LUT…"
        val entry=++ticket
        worker.execute{
            val f=File(cacheDir,"saved962-${System.nanoTime()}.cube")
            val ok=runCatching{Log962.copyVerified(saved962,f,pin)}.isSuccess
            runOnUiThread{
                if(closed||entry!=ticket||inputReady||!compatible962()||prefs.getString("samsung962",null)!=pin){
                    f.delete();return@runOnUiThread
                }
                if(!ok){f.delete();status.text="Saved LUT unavailable. Choose Input profile.";return@runOnUiThread}
                transform=f;hlg=false;inputReady=true;clipFrame=-1
                declaration="Samsung Log 2020 → 709 · saved LUT";incoming=0;applyStock963()
                tab=9;refresh();preview()
            }
        }
    }
    private fun inputTools962(){
        val s=report?.signal
        if(s!=null)Field966.conflict(s)?.let{body.add(txt("Samsung Log   /   "+it,dim,12))}
        if(s!=null&&s.optString("color_primaries")=="bt2020"&&!hlg){
            val label=intent.getStringExtra("profile").orEmpty()
            val matches=Log962.matches("Samsung Log · BT.2020 · declared",s.optString("color_transfer"),
                s.optString("color_space"),s.optString("color_primaries"),s.optString("pix_fmt"),s.optString("color_range"))
            body.add(txt(if(matches)"10-bit BT.2020 · verify LOG in the original camera" else "Samsung LUT recall unavailable · check transfer, range and bit depth",amber,12))
            if(matches&&prefs.contains("samsung962")&&!inputReady&&(label.isBlank()||label.startsWith("Unknown")||label.startsWith("Samsung Log"))){
                buttons(pill("Use saved Samsung conversion"){
                    ask("Original Samsung LOG recording?","Only confirm if Samsung LOG was on at capture and this file is the unconverted original. The tags alone cannot identify it."){
                        intent.putExtra("profile","Samsung Log · BT.2020 · declared")
                        declaredRange=s.optString("color_range")
                        recall962()
                    }
                })
            }
        }
        buttons(pill("Samsung LUT ↗"){
            runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(Log962.page)))}.onFailure{note("Visit Samsung Developer → Samsung Log Video")}
        },pill("Clear saved LUT"){
            ask("Forget Samsung LUT?","Remove the saved conversion for future clips. The current colour session stays open."){
                prefs.edit().remove("samsung962").apply()
                worker.execute{saved962.delete()}
                refresh()
            }
        })
        val key=prefs.getString("samsung962",null)
        if(key!=null)body.add(txt("Saved on device  ·  "+key.take(12)+"…",teal,12))
        body.add(txt("Use Samsung Log to Rec709 3DLUT v1.0. A remembered LUT applies only after you identify a matching 10-bit Samsung Log original with BT.2020 tags. DU checks for file changes, not authorship.",dim,12))
    }

    private fun matchReference982(scopesOnly:Boolean=false){
        val b=ungraded
        if(!inputReady||b==null||clipFrame!=pos||matte||exporting)return note("Confirm input and wait for a normalised frame")
        if(!scopesOnly&&recipe.layers.size>=6)return note("Free one of the six layers first")
        match982=Panel982(this,b,false){m,_->
            if(scopesOnly)return@Panel982 note("Choose Use frame for scopes to keep a reference without changing the grade")
            val target=Layer943("DU Match")
            Tone972.put(target,m)
            recipe.layers.add(0,target);layer=0;compare=0;update()
        }.also{panel->
            panel.scopesOnly985=scopesOnly
            val back=if(tab==29)29 else 23
            panel.useFrame985={frame->
                ref=frame;compare=0;if(desk986)show993("ref")else page986(back)
            }
            panel.show()
        }
    }
    private fun conversions982(){
        val sig=report?.signal?:return
        val tr=sig.optString("color_transfer")
        val declared=intent.getStringExtra("profile").orEmpty()
        val modes=when{
            hlg||tr=="arib-std-b67"->return note("Use verified HLG under Input profile")
            tr=="smpte2084"->if(sig.optString("color_primaries")=="bt2020"&&sig.optString("color_space")=="bt2020nc")listOf(Profile982.PQ) else return note("PQ requires BT.2020 non-constant matrix and primaries")
            declared=="DU Log 1"->listOf(Profile982.DU)
            declared.contains("PRINT")||declared.contains("Samsung Log")->return note("Check the original. Use the matching input profile.")
            else->listOf(Profile982.DU,Profile982.ARRI)
        }
        pick("Technical input → Rec.709",modes.map(Profile982::name)){i->
            val mode=modes[i]
            val text=when(mode){
                Profile982.DU->"Use only on a take printed with the software DU Log 1 curve."
                Profile982.ARRI->"Confirm camera-original LogC3 EI 800 in ARRI Wide Gamut 3. This uses the published inverse curve, gamut matrix and DU highlight roll-off. Other EI values and LogC4 require a separate LUT."
                else->"PQ decoded using ST 2084 and BT.2020. DU maps 203 nit diffuse white through a soft shoulder to SDR."
            }
            ask("Replace input conversion?",text+" Check the source range. Never apply to a converted SDR copy."){
                transform?.delete();transform=null;hlg=false;incoming=mode;inputReady=true;clipFrame=-1
                declaration=Profile982.name(mode)+" → 709";update()
            }
        }
    }
    private fun pipelineText982(r:Recipe943):String{
        val f=r.finish
        val message=buildString{
            appendLine(report?.signal?.optString("identified").orEmpty())
            appendLine("01    Decode   ·   "+matrix()+"   /   "+declaredRange)
            appendLine("02    "+if(inputReady)declaration else "Confirm input")
            transform?.let{appendLine("Technical LUT   ·   "+it.name)}
            appendLine("03    16-bit RGB planes   ·   "+(if(large)"65³" else "33³")+" float-computed tables")
            if(f.on&&f["Noise"]>0)appendLine("Temporal noise reduction on export")
            r.layers.forEachIndexed{i,item->
                val profile=Match982.label(Tone972.from(item))
                appendLine("L${i+1}    "+item.label+(if(!item.on)"   ·   bypass" else "")+(profile?.let{"   /   $it"}?:""))
                if(item.on){
                    if(item["Look"]!=0)appendLine("    Stock   ·   "+Prism942.names[item["Look"]])
                    if(Tone972.from(item).keys.any{it.startsWith(Colour983.prefix)})appendLine("    Primary and selective colour")
                    val active=item.p.filter{(k,v)->!k.startsWith(Tone972.prefix)&&v!=Layer943()[k]}.keys
                    if(active.isNotEmpty())appendLine("    "+active.joinToString())
                    if(Nodes984.advanced(item))appendLine("    "+(if(item["Parallel"]==1)"Parallel" else "Serial")+" · "+Nodes984.blends[item["Blend984"]]+" · "+Nodes984.effects[item["Effect984"]])
                    if(profile==null&&Tone972.from(item).isNotEmpty())appendLine("    DU Tone curves")
                }
            }
            if(f.on)appendLine("Finish   ·   "+f.p.filter{(k,v)->v!=Layer943()[k]}.keys.joinToString().ifBlank{"neutral"})
            appendLine("Output target   ·   "+Optics963.targets[f["Colour target"]].name)
            append("Check Delivery for codec, range and target restrictions. Reference statistics measure the match stage before downstream effects.")
        }
        return message
    }
    private fun pipeline982(){
        AlertDialog.Builder(this).setTitle("Colour pipeline").setMessage(pipelineText982(effective())).setPositiveButton("Close",null).show()
    }
    private fun inputMenu(){
        Session951.action(this,"input")
        val r=report?:return
        if(!inputReady)ticket++
        pick("Source → SDR Rec.709",listOf("SDR · already converted","Verified HLG · BT.2020","Samsung Log · BT.2020 → 709 cube","Other Log · BT.2020 → 709 cube","Other Log · BT.709 → 709 cube")){i->
            if(i==1&&(!r.hlg||r.signal.optString("color_transfer")!="arib-std-b67"||r.signal.optString("color_space")!="bt2020nc"||r.signal.optString("color_primaries")!="bt2020"))return@pick note("HLG header and matrix required")
            val transfer=r.signal.optString("color_transfer")
            if(transfer=="smpte2084")return@pick note("PQ input needs a separate verified conversion.")
            if(i!=1&&(r.hlg||transfer=="arib-std-b67"))return@pick note("HLG header detected. Use the HLG conversion.")
            if(i==0&&r.signal.optString("color_primaries") in listOf("bt2020","smpte432"))return@pick note("Use the original automatic conversion or import an SDR Rec.709 copy.")
            if(i==0&&intent.getStringExtra("profile").orEmpty().contains("Log"))return@pick note("Import the converted SDR file separately")
            if(i>1){
                val label=intent.getStringExtra("profile").orEmpty()
                if(label.contains("PRINT")||label.startsWith("SDR")||label.startsWith("HLG"))return@pick note("Recheck this source in Takes before changing to Log.")
                if(label.startsWith("Samsung Log")&&i!=2)return@pick note("Use the Samsung Log conversion.")
                val m=r.signal.optString("color_space")
                if(i<4&&m=="bt709"||i==4&&m=="bt2020nc")return@pick note("Matrix conflicts with this Log input. Check the original file.")
                if(i==2&&r.signal.optString("color_transfer") in listOf("bt709","iec61966-2-1","bt2020-10","bt2020-12"))return@pick note("The file declares a standard SDR curve. Check the unconverted original.")
                pending=listOf("Samsung Log 2020","Log 2020","Log 709")[i-2]
                ask("Confirm $pending","Choose a single manufacturer 3D cube to SDR Rec.709 for full RGB input. Video range is $declaredRange. Check the LUT documentation. DU cannot infer its purpose from values alone."){
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),43)
                }
            }else{
                clipFrame=-1;incoming=0;hlg=i==1;inputReady=true;applyStock963();declaration=if(hlg)"HLG → 709" else "Declared SDR";transform?.delete();transform=null;update()
            }
        }
    }
    @Deprecated("Document result")
    override fun onActivityResult(req:Int,result:Int,data:Intent?){
        super.onActivityResult(req,result,data)
        if(match982?.receive(req,result,data)==true)return
        if(panel972?.receive(req,result,data)==true)return
        val u=data?.data?:if(req==986)data?.clipData?.takeIf{it.itemCount>0}?.getItemAt(0)?.uri else null
        if(result!=RESULT_OK||u?.scheme!="content"){
            if(req==44){output?.delete();output=null}
            return
        }
        if(req==986){
            val parts=data?.clipData
            val chosen=if(parts!=null)List(parts.itemCount){parts.getItemAt(it).uri} else listOf(u)
            import986(chosen.filterNotNull().filter{it.scheme=="content"}.distinct())
            return
        }
        if(req==987){run986(u);return}
        if(req==965){compare965(u);return}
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
                    Render943.checkedInput(f,label)
                }
                runOnUiThread{
                    if(closed||check.isFailure){f.delete();if(!closed)note("Check the input profile. Use a matching full-domain technical 3D cube up to 65³.")}
                    else{
                        fun applyInput(remember:Boolean){
                            if(remember)remember962(f)
                            transform?.delete();transform=f;clipFrame=-1;hlg=false;inputReady=true
                            declaration="$label → 709";incoming=0;applyStock963();tab=9;update()
                        }
                        val box=AlertDialog.Builder(this).setTitle("Confirm technical conversion")
                            .setMessage("${check.getOrNull()}³ cube for $label. Source range ${if(declaredRange=="pc")"full" else "limited"}. Confirm this LUT expects expanded RGB and outputs SDR Rec.709. It will replace any previous input conversion. Do not apply it to footage already converted.")
                            .setPositiveButton("Apply once"){_,_->applyInput(false)}
                            .setNegativeButton("Cancel"){_,_->f.delete()}.setOnCancelListener{f.delete()}
                        if(label=="Samsung Log 2020")box.setNeutralButton("Remember"){_,_->
                            AlertDialog.Builder(this).setTitle("Remember this Samsung LUT?")
                                .setMessage("Only continue if this is the correct technical conversion. Save a private copy on this device for future clips you identify as Samsung Log with matching metadata. Clear in Input.")
                                .setPositiveButton("Save and apply"){_,_->applyInput(true)}
                                .setNegativeButton("Cancel"){_,_->f.delete()}.setOnCancelListener{f.delete()}.show()
                        }
                        box.show()
                    }
                }
            }
        }else if(req==44){
            val f=output?:return
            output=null
            if(u==src){f.delete();return note("Choose a new filename")}
            saving965=true;copy965="Saving and checking the destination…";note(copy965)
            val save953=Progress953.capture(this,Progress953.Event.Export)
            worker.execute{
                val result=runCatching{
                    val digest=java.security.MessageDigest.getInstance("SHA-256")
                    java.security.DigestOutputStream(contentResolver.openOutputStream(u,"wt")!!,digest).use{out->
                        f.inputStream().use{check(it.copyTo(out,128*1024)==f.length())}
                    }
                    val expected=digest.digest()
                    val actual=runCatching{contentResolver.openInputStream(u)?.use{Bench965.fingerprint(it)}}.getOrNull()
                    if(actual!=null)check(expected.contentEquals(actual))
                    actual!=null
                }
                runOnUiThread{
                    saving965=false
                    if(closed){f.delete();return@runOnUiThread}
                    if(result.isSuccess){
                        f.delete();Progress953.complete(this,save953);Progress953.record("export")
                        copy965=if(result.getOrNull()==true)"Saved · destination SHA-256 verified" else "Saved · provider did not allow read-back"
                    }else{
                        retry965=f
                        copy965="Save unconfirmed. Use Field → Retry save before closing Studio. Check the destination for an incomplete copy."
                    }
                    if(tab==27||tab==26)refresh()
                    note(copy965)
                }
            }
        }
    }
    internal fun preview(){
        if(exporting)return
        if(!inputReady){status.text="Confirm Input before grading";source963=null;return}
        if(Render943.hot(this)){status.text="Cool phone, then tap here";return}
        val j=report?:return
        val token=++ticket
        val r=effective()
        if(versionWipe964){compare=0;ref=null;versionWipe964=false}
        val p=pos;val crop=r.finish["Frame961"]
        val eco=eco965()
        if(clipFrame!=pos||cachedFrame961!=crop||eco!=lastEco965)comparison965=""
        val cache=ungraded.takeIf{clipFrame==pos&&cachedFrame961==crop&&eco==lastEco965&&cachedKnee983==r.knee983(hlg)};val transformFile=transform;val useHlg=hlg
        val three=compare==4||tab==23&&Scopes985.wide(signal985())
        if(three){source963=null;display.invalidate()}
        val mask=if(matte)layer else -1
        val big=large
        val matrix=matrix();val range=declaredRange
        status.text="Developing frame…"
        worker.execute{
            if(token!=ticket||closed)return@execute
            val started986=SystemClock.elapsedRealtime()
            val f=File(cacheDir,"frame943-$token-${System.nanoTime()}.png")
            val result=runCatching{
                fun draw(a:Recipe943,m:Int,raw:Boolean=false):Bitmap{
                    a.eco965=eco
                    Render943.render(this,src,f,a,j.duration,p,if(raw)null else transformFile,!raw&&useHlg,m,big,matrix,range){token!=ticket||closed}
                    return checkNotNull(BitmapFactory.decodeFile(f.path))
                }
                val clean=Recipe943(mutableListOf(),Layer943("Original").apply{this["Frame961"]=crop})
                clean.incoming=r.incoming;clean.finish["HDR knee"]=r.knee983(useHlg)
                val before=cache?:draw(clean,-1)
                val source=if(!three)null else if(!useHlg&&transformFile==null&&r.incoming==0)before else draw(clean.snapshot(),-1,true)
                Triple(before,draw(r,mask),source)
            }
            f.delete()
            runOnUiThread{
                if(token==ticket&&!closed){
                    result.onSuccess{(before,b,raw)->
                        if(!eco&&SystemClock.elapsedRealtime()-started986>1150)slow986=4
                        else if(eco&&slow986>0)slow986--
                        source963=raw;lastEco965=eco;clipFrame=p;cachedFrame961=crop;cachedKnee983=r.knee983(useHlg);ungraded=before;after=b;display.invalidate();meter993?.let{it.data=frame964(b,"Grade");it.invalidate()};if(tab==6||tab==20||tab==23||tab==27||tab==29){spot964="";refresh()};summary()}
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
        Session951.action(this,"output")
        issue952()?.let{return note(it)}
        if(after==null)return note("Wait for a preview")
        val target=recipe.finish["Colour target"]
        val seconds=(report?.duration?:0.0)*(tail964-head964)/1000
        if(seconds<.25)return note("Select a longer range in Delivery")
        val choices=Render943.Delivery.entries.filter{target!=4||it!=Render943.Delivery.Share}.sortedBy{it!=format986}
        val details=Optics963.targets[target].name+" · "+Optics963.rateLabels[recipe.finish["Delivery fps"]]+" timing"
        pick("Export a graded copy",choices.map{it.title}){at->
            val mode=choices[at];format986=mode
            val caution=if(mode==Render943.Delivery.Share)"Compact copy for playback." else
                "Desktop master. Large temporary and final files. Test a short clip first. Higher bit depth cannot restore missing detail."
            report985{check->ask(mode.title,"$check\n\n$caution $details, ${Queue986.sizes[recipe.finish["Size986"].coerceIn(0,3)]} cap, up to source size, ${if(muted964)"sound muted" else "first audio track if present"}. ${CineMath94.text(seconds,2)} s from Studio range. Keep DU open. Tap progress to cancel."){
                val full=head964==0&&tail964==1000
                renderCopy(mode,Review964(0,head964*(report?.duration?:0.0)/1000,if(full)0.0 else seconds,muted964)){f->
                    save964(f,mode.mime,"Grade."+mode.suffix)
                }
            }}
        }
    }
    internal fun renderCopy(mode:Render943.Delivery=Render943.Delivery.Share,review:Review964=Review964(),eco:Boolean=false,done:(File)->Unit){
        val j=report?:return
        if(saving965||retry965!=null)return note("Finish the previous save in Field first")
        if(exporting)return note("A render is already in progress")
        if(!inputReady)return note("Choose the clip’s colour profile under Input")
        if(matte)return note("Close the matte preview before rendering")
        if(Render943.hot(this))return note("Rendering paused · high device temperature")
        if(cacheDir.usableSpace<400000000L)return note("Free storage before rendering")
        val token=++ticket;val r=effective();val big=large
        val time965=SystemClock.elapsedRealtime()
        val heatStart=heat965();val powerStart=battery965()
        val input=transform;val useHlg=hlg;val matrix=matrix();val range=declaredRange
        r.eco965=eco
        r.review=review
        if(review.kind!=0){r.finish["Colour target"]=0;r.finish["Delivery fps"]=0}
        val pipeline=pipelineText982(r)
        val seconds=review.length.takeIf{it>0}?:j.duration
        val sound=j.audio&&!review.mute
        watch99(r,token,"")
        exporting=true;status.text="Rendering · tap here to stop"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        worker.execute{
            val f=File(cacheDir,"graded943-${System.nanoTime()}.${mode.suffix}")
            val result=runCatching{
                Render943.render(this,src,f,r,j.duration,null,input,useHlg,-1,big,matrix,range,mode){token!=ticket||closed}
                if(mode!=Render943.Delivery.Share){
                    if(sound)check(com.arthenica.ffmpegkit.FFprobeKit.getMediaInformation(f.path).mediaInformation?.streams?.any{it.type=="audio"}==true){"Check master audio"}
                    return@runCatching
                }
                val reader=MediaMetadataRetriever()
                try{
                    reader.setDataSource(f.path)
                    val dur=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()/1000.0
                    check(abs(dur-seconds)<max(.65,seconds*.02)&&(!sound||reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")){"Check clip duration or audio"}
                    for(fraction in listOf(0.0,.5,.85)){
                        checkNotNull(reader.getFrameAtTime((dur*fraction*1e6).toLong(),MediaMetadataRetriever.OPTION_CLOSEST)).recycle()
                    }
                    r.proof+="\nDecoded start, middle and 85%"
                }finally{reader.release()}
            }
            runOnUiThread{
                exporting=false
                if(closed){f.delete();return@runOnUiThread}
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);summary()
                if(token==ticket&&result.isSuccess)runCatching{
                    val spent=(SystemClock.elapsedRealtime()-time965)/1000.0
                    proof964=Review964.names[review.kind]+" · "+declaration+"\n"+r.proof+
                        "\nRendered and checked in "+CineMath94.text(spent)+" s   ·   "+CineMath94.text(seconds/spent.coerceAtLeast(.001),2)+"×"+
                        "\nHeat "+Bench965.thermal(heatStart)+" → "+Bench965.thermal(heat965())+
                        (if(powerStart in 0..100)"   ·   Battery $powerStart → ${battery965()}%" else "")
                    proof964+="\n\n"+pipeline
                    prefs.edit().putString("proof964.$id",proof964).apply()
                    done(f)
                }.onFailure{f.delete();note("Could not open the output picker")}
                else{f.delete();note(result.exceptionOrNull()?.message?:"Cancelled")}
            }
        }
    }
    internal var desk986=false
        private set
    private var alt986:Bitmap?=null
    private var altTime986=0
    private var slow986=0
    private var scene986=0
    private var lesson986=0
    private var snapshot986:Bitmap?=null
    private var master986:Match982.Sample?=null
    private var masterName986=""
    private val shots986=mutableListOf<Queue986.Item>()
    private var queue986=""
    private var format986=Render943.Delivery.Share
    private fun page986(i:Int){
        if(exporting)return
        val rebuild=desk986||screen
        hold993=false;meter993=null;panels993.clear();notice993=null;desk986=false;screen=false;tab=i;compare=0;drawing=false;sampling962=false
        val needs=matte;matte=false
        if(rebuild)layout() else {scroll.scrollTo(0,0);refresh()}
        if(needs)preview()
    }
    internal fun colourCoach986()=page986(29)
    private lateinit var area993:FrameLayout
    private val panels993=mutableMapOf<String,Float993>()
    private var meter993:Scope942?=null
    private var hold993=false
    private var last993=0L
    private fun sample993(){
        val now=android.os.SystemClock.elapsedRealtime()
        if(now-last993>110){last993=now;preview()}
    }
    private fun hide993(id:String){
        panels993.remove(id)?.let{area993.removeView(it)}
        if(id=="scope")meter993=null
        prefs.edit().putBoolean("open993$id",false).apply()
    }
    private fun show993(id:String){
        if(!desk986||exporting)return
        if(id=="ref"&&ref==null){matchReference982(true);return}
        hide993(id)
        val caption=when(id){"wheel"->"Colour wheels";"scope"->"Scopes";"curve"->"Tone curve";else->"Reference"}
        val f=Float993(area993,id,caption,if(id=="scope")310 else 264,if(id=="curve")306 else 260,
            if(id=="wheel"||id=="ref")0f else 1f,if(id=="scope"||id=="ref")0f else 1f){hide993(id)}
        panels993[id]=f
        prefs.edit().putBoolean("open993$id",true).apply()
        when(id){
            "wheel"->{
                val i=prefs.getInt("wheel993",0).coerceIn(0,3)
                val r=f.row()
                Paint943.zones.take(4).forEachIndexed{n,z->f.key(r,z,n==i){prefs.edit().putInt("wheel993",n).apply();show993(id)}}
                f.fill(Wheel(Paint943.zones[i]))
            }
            "scope"->{
                val scope=Scope942(this)
                scope.kind=prefs.getInt("scope993",0).coerceIn(0,4)
                scope.data=after?.let{frame964(it,"Grade")}
                meter993=scope
                val r=f.row()
                listOf("Wave","RGB","Vector","Hist","RGB H").forEachIndexed{n,s->f.key(r,s,scope.kind==n){
                    prefs.edit().putInt("scope993",n).apply();show993(id)
                }}
                f.fill(scope)
            }
            "curve"->curve993(f)
            "ref"->{
                val image=ImageView(this).apply{setImageBitmap(ref);scaleType=ImageView.ScaleType.FIT_CENTER}
                f.fill(image)
                f.row().addView(SeekBar(this).apply{
                    contentDescription="Reference opacity";max=100;progress=prefs.getInt("opacity993",65);image.alpha=progress*.01f
                    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                        override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){image.alpha=n*.01f;f.title("Reference  $n%")}
                        override fun onStartTrackingTouch(b:SeekBar){}
                        override fun onStopTrackingTouch(b:SeekBar){prefs.edit().putInt("opacity993",b.progress).apply()}
                    })
                },-1,-1)
            }
        }
        f.attach()
    }
    private fun curve993(f:Float993){
        val ch=prefs.getInt("channel993",0).coerceIn(0,3)
        val row=f.row()
        Refine943.channels.take(4).forEachIndexed{i,name->f.key(row,name,i==ch){prefs.edit().putInt("channel993",i).apply();show993("curve")}}
        var at=Refine943.points(l,ch).firstOrNull()?:50
        fun key()=Refine943.key(ch,at)
        fun edit(v:Int):Boolean{
            if(exporting)return false
            if(at !in Refine943.points(l,ch)&&Refine943.points(l,ch).size>=10)return false
            l[key()]=v.coerceIn(-100,100)
            f.title("In $at   Δ "+l[key()])
            return true
        }
        val plot=object:View(this){
            val p=Paint(Paint.ANTI_ALIAS_FLAG)
            var old:Int?=null
            override fun onDraw(c:Canvas){
                val curve=Refine943.Curve(l,ch)
                fun y(i:Int)=height*(1f-i*.01f-curve.at(i.toDouble()).toFloat()*.005f)
                p.strokeWidth=dp(1).toFloat();p.color=0x537a9cb2
                for(i in 1..3){c.drawLine(width*i*.25f,0f,width*i*.25f,height.toFloat(),p);c.drawLine(0f,height*i*.25f,width.toFloat(),height*i*.25f,p)}
                p.color=teal;p.strokeWidth=dp(2).toFloat()
                for(i in 0..99)c.drawLine(i*width*.01f,y(i),(i+1)*width*.01f,y(i+1),p)
                for(i in Refine943.points(l,ch)){p.color=if(i==at)amber else Color.WHITE;c.drawCircle(i*width*.01f,y(i),dp(5).toFloat(),p)}
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                if(exporting)return false
                if(e.actionMasked==MotionEvent.ACTION_DOWN){
                    val x=(e.x*100/width).roundToInt().coerceIn(1,99)
                    val near=Refine943.points(l,ch).minByOrNull{abs(x-it)}?.takeIf{abs(x-it)<=4}
                    at=near?:x;old=l.p[key()]
                    if(near!=null){f.title("In $at   Δ "+l[key()]);invalidate();return true}
                    if(Refine943.points(l,ch).size>=10){note("Select or remove a point first");return false}
                }
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE->if(edit(((1-e.y/height)*200-2*at).roundToInt()))sample993()
                    MotionEvent.ACTION_CANCEL->{old?.let{l[key()]=it}?:l.p.remove(key());preview()}
                    MotionEvent.ACTION_UP->update()
                }
                invalidate();return true
            }
        }
        f.fill(plot)
        val r=f.row()
        for(i in listOf(-1,1))f.key(r,if(i<0)"−1" else "+1"){if(edit(l[key()]+i)){plot.invalidate();update()}}
        f.key(r,"Remove"){l.p.remove(key());plot.invalidate();update()}
    }
    private var drag993=0
    private var anchor993=PointF()
    private var dragKey993=""
    private var start993=0
    private fun grade993(e:MotionEvent):Boolean{
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{anchor993.set(e.x,e.y);dragKey993=""}
            MotionEvent.ACTION_MOVE->{
                val dx=e.x-anchor993.x;val dy=anchor993.y-e.y
                if(dragKey993.isEmpty()){
                    if(max(abs(dx),abs(dy))<dp(9))return true
                    val horizontal=abs(dx)>abs(dy)
                    dragKey993=if(drag993==1){if(horizontal)"Warmth" else "Exposure"}else if(horizontal)"Chroma" else "Contrast"
                    start993=l[dragKey993]
                }
                val delta=if(dragKey993=="Warmth"||dragKey993=="Chroma")dx/display.width else dy/display.height
                val range=when(dragKey993){"Exposure"->-300..300;"Contrast"->-95..100;else->-100..100}
                l[dragKey993]=Touch993.axis(start993,delta,range,false)
                notice993?.text=dragKey993+"   "+l[dragKey993]
                sample993()
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                if(dragKey993.isNotEmpty()){
                    if(e.actionMasked==MotionEvent.ACTION_CANCEL){l[dragKey993]=start993;preview()}else update()
                }
                dragKey993="";notice993?.text="DU   /   COLOUR"
            }
        }
        return true
    }
    private var notice993:TextView?=null
    private fun studio986(){
        if(!inputReady){page986(8);return note("Confirm the input profile first")}
        if(exporting)return
        val needs=matte
        matte=false;compare=prefs.getInt("compare993",0);tab=9;desk986=true;screen=true
        layout()
        if(needs)preview()
    }
    private fun glass986():FrameLayout{
        val box=FrameLayout(this)
        box.addView(display,-1,-1)
        panels993.clear();hold993=false;meter993=null;drag993=prefs.getInt("drag993",0)
        display.wipe=prefs.getFloat("wipe993",.5f)
        area993=FrameLayout(this)
        box.addView(area993,FrameLayout.LayoutParams(-1,-1).apply{topMargin=dp(49);bottomMargin=dp(50)})
        for(id in listOf("wheel","curve","scope","ref"))if(prefs.getBoolean("open993$id",false)&&(id!="ref"||ref!=null))show993(id)
        val bar=row()
        val island=pill("DU   /   COLOUR",true){
            pick("Colour Studio",listOf("Colour Coach","Nodes","Masks","Signature looks","Reference and scopes","Shot queue","Versions","Delivery centre")){i->
                if(i==3)toneEditor(4) else page986(listOf(29,28,4,9,23,30,21,31)[i])
            }
        }
        bar.add(pill("‹"){page986(9)},51,44,0f,2)
        bar.add(island,0,44,1f,2)
        bar.add(pill("?"){page986(29)},48,44,0f,2)
        bar.add(pill("Deliver"){page986(31)},77,44,0f,2)
        box.addView(bar,FrameLayout.LayoutParams(-1,-2,Gravity.TOP))
        val tools=row()
        fun button(s:String,fn:()->Unit){
            val v=pill(s,false,fn)
            v.background=GradientDrawable().apply{cornerRadius=dp(23).toFloat();setColor(0x90101d28.toInt());setStroke(dp(1),0xb0779aa9.toInt())}
            tools.add(v,-2,44,0f,3)
        }
        notice993=island
        tools.add(pill("Hold original"){}.apply{
            tag="hold993"
            setOnTouchListener{v,e->
                hold993=e.actionMasked==MotionEvent.ACTION_DOWN||e.actionMasked==MotionEvent.ACTION_MOVE
                v.parent.requestDisallowInterceptTouchEvent(hold993);v.isPressed=hold993;this@Studio943.display.invalidate();true
            }
        },-2,44,0f,3)
        button("Wheels"){show993("wheel")}
        button("Curve"){show993("curve")}
        button("Meters"){show993("scope")}
        button("Overlay"){show993("ref")}
        button("Gestures"){pick("Drag on the picture",listOf("Off","↔ Warmth   ↕ Exposure","↔ Saturation   ↕ Contrast")){i->
            drag993=i;compare=0;display.invalidate();prefs.edit().putInt("drag993",i).putInt("compare993",0).apply()
        }}
        button("Nodes"){page986(28)}
        button("All wheels"){toneEditor(1)}
        button("Sliders"){toneEditor(2)}
        button("Wipe"){compare=if(compare==2)0 else 2;prefs.edit().putInt("compare993",compare).apply();display.invalidate()}
        button("Pin B"){after?.let{alt986=it;altTime986=pos;note("Current frame pinned as B")}}
        button("Four views"){
            if(compare==5)compare=0
            else if(ref==null||alt986==null)return@button note("Choose a reference in Analysis and pin an alternative grade with Pin B.")
            else compare=5
            display.invalidate()
        }
        button("Reference"){matchReference982(true)}
        button("Undo"){history986(-1)}
        button("Redo"){history986(1)}
        button("Scopes"){page986(23)}
        button("GPU playback"){gpu99()}
        button("LUT"){cube964()}
        box.addView(HorizontalScrollView(this).apply{addView(tools)},FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        return box
    }
    private fun history986(n:Int){
        val text=history964.move(n)?:return note("No further steps")
        recipe=Recipe943.read(text);layer=0;update()
    }
    private fun four986(canvas:Canvas,w:Int,h:Int){
        val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val cw=w*.5f;val ch=(h-dp(100))*.5f
        if(ch<=0)return
        val shots=listOf("Input" to ungraded,"Reference" to ref,"Current" to after,"B · ${altTime986/10.0}%" to alt986)
        shots.forEachIndexed{i,(name,b)->
            val x=(i%2)*cw;val y=dp(50)+(i/2)*ch
            if(b!=null){
                val scale=min(cw/b.width,ch/b.height)
                val dx=(cw-b.width*scale)*.5f;val dy=(ch-b.height*scale)*.5f
                canvas.drawBitmap(b,null,RectF(x+dx,y+dy,x+cw-dx,y+ch-dy),paint)
            }
            paint.textSize=dp(12).toFloat();paint.color=0xb0081520.toInt()
            canvas.drawRoundRect(RectF(x+4,y+4,x+dp(18)+paint.measureText(name),y+dp(25)),12f,12f,paint)
            paint.color=teal;canvas.drawText(name,x+dp(8),y+dp(18),paint)
        }
    }
    private fun add986(nodes:List<Layer943>){
        if(recipe.layers.size+nodes.size>6)return note("Free ${nodes.size} node slot(s) first")
        recipe.layers.addAll(nodes);layer=recipe.layers.lastIndex;compare=0;matte=false;update()
    }
    private var last99:Colour986.Plan?=null
    private var inspection99=""
    private var inspected99:Bitmap?=null
    private fun inspect99(){
        val clean=ungraded?:return
        val final=after?:return
        if(clipFrame!=pos||exporting)return
        val token=++ticket
        val fallback=Colour986.scan(frame964(clean,"Input").pixels).scene
        status.text="Checking scene and face regions…"
        worker.execute{
            val info=runCatching{Colour99.inspect(clean,final,fallback)}
            runOnUiThread{
                if(token!=ticket||closed||after!==final)return@runOnUiThread
                summary()
                info.onSuccess{(i,report)->scene986=i;inspection99=report;inspected99=final;refresh()}
                    .onFailure{note("Image analysis unavailable. Use the scene selector.")}
            }
        }
    }
    private fun instruction986(){
        val box=EditText(this).apply{hint="Cool the background and keep the face warm";maxLines=3}
        AlertDialog.Builder(this).setTitle("Describe a grade").setMessage("Offline commands · warmer, cooler, brighter, darker, softer, contrast, muted, vibrant, monochrome or a Signature look. Add a stop value, or follow up with half, stronger or reverse for a new node. On-device AI requires a supported model.").setView(box)
            .setNegativeButton("Cancel",null).setNeutralButton("On-device AI"){_,_->
                val q=box.text.toString().trim().take(500)
                if(q.isBlank()||android.os.Build.VERSION.SDK_INT<31||!Conversation953.allowed(this))return@setNeutralButton note("On-device model unavailable. Try Suggest.")
                val token=++ticket
                val context=last99?.let{Colour986.explain(it.base)+" background "+it.background+" person "+it.subject}
                val prompt="Translate a photo colour request to exactly seven comma-separated integers from -100 to 100. No prose. Order is exposure in hundredths of a stop, warmth, tint, contrast, saturation, background warmth, person warmth. Cool is negative. Unspecified values zero. Previous: $context. Request: $q"
                status.text="Asking on-device model…"
                worker.execute{
                    val response=runCatching{kotlinx.coroutines.runBlocking{Colour99.model(Nano953.ask(prompt))}}.getOrNull()
                    runOnUiThread{
                        if(token!=ticket||closed)return@runOnUiThread
                        summary()
                        if(response==null)note("No usable model response. Try Suggest.")else propose99(response)
                    }
                }
            }.setPositiveButton("Suggest"){_,_->
                val p=Colour99.command(box.text.toString(),last99)?:return@setPositiveButton note("Try a colour, exposure or contrast instruction.")
                propose99(p)
            }.show()
    }
    private fun propose99(p:Colour986.Plan){
                val masked=p.background!=null||p.subject!=null
                val desc=buildString{
                    if(p.base.p.isNotEmpty()){appendLine(Colour986.explain(p.base));Signature985.label(Tone972.from(p.base))?.let{appendLine(it)}}
                    p.background?.let{appendLine("Background warmth  $it")}
                    p.subject?.let{appendLine("Person warmth  $it")}
                    if(masked)append("This uses a person mask from one frame. Track it in Masks for motion.")
                }
                ask("Add editable nodes?",desc){
                    last99=p
                    if(!masked){add986(Colour986.layers(p,null));return@ask}
                    val b=source984()?:return@ask
                    val token=++ticket
                    status.text="Separating people…"
                    worker.execute{
                        val result=runCatching{Colour986.layers(p,Mask984.people(requireNotNull(Vision32.mask(b)),b.width,b.height))}
                        runOnUiThread{
                            if(token!=ticket||closed)return@runOnUiThread
                            summary()
                            result.onSuccess{add986(it)}.onFailure{note("No reliable person mask. Use a manual window instead.")}
                        }
                    }
                }
    }
    private fun coach986(){
        body.add(txt("DU   /   COLOUR COACH",teal,16))
        val clean=ungraded;val final=after
        if(clean==null||final==null||pos!=clipFrame){body.add(txt("Waiting for the selected frame…"));return}
        val source=frame964(clean,"Input").pixels;val result=frame964(final,"Grade").pixels
        val scan=Colour986.scan(result)
        val choice=if(scene986==0)scan.scene else scene986
        val suggestion=Colour986.first(scan,choice)
        val intentLabel=intent.getStringExtra("profile").orEmpty()
        val tech=hlg||incoming!=0||transform!=null
        val conversions=effective().layers.count{it.on&&(it["t972.m98.log"]==1||it.label.contains("log to ",true)||it.label.contains("log →",true))}
        val risk=Colour99.likelyDouble(tech,intentLabel,report?.signal?.optString("masterTransform").orEmpty(),conversions)
        buttons(pill("Analyse scene + faces"){inspect99()})
        if(inspected99===final)body.add(txt(inspection99,teal,12))
        body.add(txt("$declaration   ·   ${Scopes985.pct(scan.levels.ire)} IRE\n"+
            (if(scene986==0)"Suggested scene" else "Selected scene")+"   /   "+Colour986.scenes[choice],amber))
        body.add(txt(listOf("","Keep whites textured and check skin against the dress.","Keep faces consistent between angles. Compare warm hues on the vectorscope.",
            "Protect saturated stage lights. Compare clipping in each channel.","Balance foliage against sky. Check the horizon with a gradient window.",
            "Lift sparingly. Look for shadow noise at full size.","Match a neutral patch before adding contrast.")[choice],ink))
        val problems=Colour986.issues(source,result,risk,recipe.layers.any{it.on&&it["t972.du985.Look"]==10})
        problems.forEach{body.add(txt(it,amber,13))}
        body.add(txt(Colour986.explain(suggestion)+"\nExposure in hundredths of a stop. Review a suggestion before exporting.",dim,12))
        buttons(pill("Scene"){pick("Scene override",Colour986.scenes){scene986=it;refresh()}},
            pill("First grade",true){add986(listOf(suggestion))},pill("Describe"){instruction986()})
        buttons(pill("Edit node"){page986(0)},pill("Studio"){studio986()},pill("Shots"){page986(30)})
        val saved=prefs.getString("style986",null)?.let{runCatching{Recipe943.read(it).layers.first()}.getOrNull()}
        val count=prefs.getInt("learn986",0)
        body.add(txt("Personal style · $count examples\n"+(saved?.let{Colour986.explain(it)}?:"Teach DU the five primary settings of a selected node. No images saved."),dim,13))
        buttons(pill("Learn node"){
            ask("Learn ${l.label} locally?",Colour986.explain(l)){
                val style=Colour986.learn(saved,l,count)
                prefs.edit().putString("style986",Recipe943(mutableListOf(style)).encode()).putInt("learn986",count+1).apply();refresh()
            }
        },pill("Apply style"){if(saved==null)note("Learn a node first")else add986(listOf(saved))},
            pill("Forget"){prefs.edit().remove("style986").remove("learn986").apply();refresh()})
        val target=ref
        buttons(pill("Select reference"){matchReference982(true)},pill("Saved still"){references()})
        if(target==null)return
        if(snapshot986!==target){snapshot986=target;lesson986=0}
        val goal=Scopes985.read(frame964(target,"Reference").pixels,250)
        val here=scan.levels
        val step=lesson986
        body.add(txt("Reference lesson · ${min(3,step+1)}/3\n"+Colour986.continuity(here,goal),teal,13))
        if(step==3){
            body.add(txt("Review the remaining differences with a wipe. Lighting and composition can change the measurements.",dim))
            buttons(pill("Wipe"){compare=2;display.wipe=.5f;display.invalidate()},pill("Repeat"){lesson986=0;refresh()})
        }else{
            val lesson=Layer943(listOf("Exposure","Balance","Saturation")[step])
            when(step){
                0->lesson["Exposure"]=Colour986.ev(here.ire,goal.ire)
                1->{lesson["Warmth"]=((goal.red-here.red)-(goal.blue-here.blue)).roundToInt().coerceIn(-40,40)
                    lesson["Tint"]=((here.red+here.blue-goal.red-goal.blue)*.6).roundToInt().coerceIn(-30,30)}
                2->lesson["Chroma"]=((goal.saturation-here.saturation)*100/max(8.0,here.saturation)).roundToInt().coerceIn(-45,45)
            }
            body.add(txt(listOf("Align average light first. Stop if highlights clip.","Match red and blue offsets to green. Check a neutral object.","Adjust colour spread last. Check skin and bright objects.")[step]+"\n"+Colour986.explain(lesson),ink))
            buttons(pill("Try step"){if(recipe.layers.size==6)note("Free a node first")else{lesson986++;add986(listOf(lesson))}},
                pill("Skip"){lesson986++;refresh()},pill("Compare"){compare=if(compare==3)0 else 3;display.invalidate()})
        }
    }

    private fun import986(all:List<Uri>){
        val picks=all.filter{uri->shots986.none{it.uri==uri}}
        if(picks.isEmpty())return note("Choose additional clips")
        if(picks.size+shots986.size>24)return note("Use up to 24 clips per queue")
        val token=++ticket
        exporting=true
        status.text="Inspecting clips · tap to cancel"
        worker.execute{
            val ready=mutableListOf<Queue986.Item>()
            val failed=mutableListOf<String>()
            for((index,u) in picks.withIndex()){
                if(closed||ticket!=token)break
                runOnUiThread{if(!closed&&token==ticket)status.text="Reading ${index+1}/${picks.size} · tap to cancel"}
                runCatching{Queue986.inspect(this,u,index+1){closed||token!=ticket}}
                    .onSuccess{ready.add(it)}.onFailure{failed.add("Selection ${index+1} · "+(it.message?:"Unreadable source").take(120))}
            }
            runOnUiThread{
                if(closed)return@runOnUiThread
                exporting=false;summary()
                if(ticket!=token)return@runOnUiThread
                shots986.addAll(ready)
                queue986="${ready.size} added. "+failed.joinToString("\n")
                page986(30)
            }
        }
    }
    private fun profile99(item:Queue986.Item){
        val master=master986
        val names=listOf("Camera A","Camera B","Camera C","Camera D")
        pick("Camera balance · use a common subject under identical lighting",listOf("Save this reference pair","Use saved balance","Clear on this shot","Forget a profile")){action->
            if(action==2){item.calibration99=null;item.cameraSlot99=-1;item.match=0;refresh();return@pick}
            if(action==0&&(master==null||master===item.fingerprint))return@pick note("Choose a different master take first")
            pick("Camera slot",names.mapIndexed{i,n->n+if(prefs.contains("camera99.$i"))" · saved" else " · empty"}) slot@{i->
                val key="camera99.$i"
                fun applySaved(){
                    val layer=runCatching{Recipe943.read(requireNotNull(prefs.getString(key,null))).layers.first()}.getOrNull()
                        ?:return note("Save a pair in this slot first")
                    item.cameraSlot99=i;item.calibration99=layer;item.match=0;refresh()
                }
                when(action){
                    0->ask("Save balance to "+names[i]+"?","Replaces this local preset. Use the same scene on both cameras. This stores only the colour correction."){
                        val layer=Queue986.correction(item.fingerprint,master,2,item.strength,0)
                        prefs.edit().putString(key,Recipe943(mutableListOf(layer)).encode()).apply()
                        applySaved()
                    }
                    1->applySaved()
                    3->ask("Forget "+names[i]+"?","Existing queued copies keep their balance."){
                        prefs.edit().remove(key).apply()
                    }
                }
            }
        }
    }
    private fun selectMaster986(name:String,frame:Match982.Sample){
        master986=frame;masterName986=name
        shots986.forEach{it.match=0}
        queue986="Master changed. Select Shot match or Camera match to recalculate."
        refresh()
    }
    private fun shots986(){
        body.add(txt("DU   /   SHOT QUEUE     ${shots986.size} / 24",teal,15))
        body.add(txt("Samples 18%, 50% and 82% of each clip, or the midpoint for very short clips. Use comparable framing. Adjust order for continuity. Camera match uses stronger technical alignment on the selected master.",dim,12))
        buttons(pill("Add clips",true){
            runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*").addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true),986)}.onFailure{note("Files unavailable")}
        },pill("Current master"){
            val b=ungraded?.takeIf{inputReady&&clipFrame==pos}?:return@pill note("Wait for a converted frame")
            selectMaster986("Open take · ${pos/10.0}%",Match982.sample(frame964(b,"Input").pixels))
        },pill("Delivery"){page986(31)})
        val master=master986
        body.add(txt("Master · "+masterName986.ifEmpty{"Choose a shot below"},amber))
        fun match(mode:Int){
            if(mode!=0&&master==null)return note("Select a master first")
            for(shot in shots986)if(!shot.saved){
                shot.match=if(shot.fingerprint===master)0 else mode
                shot.calibration99=null;shot.cameraSlot99=-1
            }
            refresh()
        }
        buttons(pill("Shot match"){match(1)},pill("Camera match"){match(2)},pill("No match"){match(0)})
        buttons(pill("Auto exposure"){
            for(shot in shots986)if(!shot.saved){
                shot.exposure=Colour986.ev(shot.stats.ire,master?.let{it.d[0]*100}?:45.0)
                shot.match=0;shot.cameraSlot99=-1;shot.calibration99=null
            }
            queue986="Exposure only · master mean or 45 IRE. Match disabled to avoid duplicate correction.";refresh()
        },pill("Export queue",true){folder986()},pill("Clear"){
            ask("Clear the queue?","Exported videos and source files stay in place."){
                shots986.clear();master986=null;masterName986="";queue986="";refresh()
            }
        })
        if(queue986.isNotBlank())body.add(txt(queue986,amber,12))
        for((i,item) in shots986.withIndex()){
            val mode=listOf("Grade only","Shot","Camera")[item.match]
            body.add(txt("${i+1}   /   ${item.name}   ·   $mode",teal))
            body.add(txt("${item.report.width} × ${item.report.height}   ·   ${item.report.codec}   ·   ${Scopes985.pct(item.stats.ire)} IRE",dim,12))
            if(i>0)body.add(txt(Colour986.continuity(shots986[i-1].stats,item.stats),amber,12))
            if(item.result.isNotEmpty())body.add(txt(item.result,if(item.saved)teal else amber,12))
            buttons(pill("Master",item.fingerprint===master){selectMaster986(item.name,item.fingerprint)},
                pill("Earlier"){if(i>0){shots986.removeAt(i);shots986.add(i-1,item);refresh()}},
                pill("Remove"){shots986.removeAt(i);refresh()})
            if(item.saved){
                buttons(pill("Queue another copy"){item.saved=false;item.result="";refresh()})
            }else{
                bar("EV × 100",-200..200,item.exposure,0){item.exposure=it}
                buttons(pill(if(item.cameraSlot99<0)"Camera profile" else "Camera "+('A'+item.cameraSlot99)+" · saved balance"){profile99(item)})
                if(item.match!=0||item.calibration99!=null)bar("Match %",0..100,item.strength,75){item.strength=it}
            }
        }
    }
    private fun folder986(){
        if(shots986.none{!it.saved})return note("Add clips to the queue first")
        if(format986==Render943.Delivery.Share&&recipe.finish["Colour target"]==4)return note("Choose a master codec for HLG")
        val warn=if(effective().layers.any{it["Shape"]!=0||it.path.isNotEmpty()})" Window positions and tracks are copied without re-tracking." else ""
        ask("Export ${shots986.count{!it.saved}} full clips?",deliveryText986()+"\nEach copy uses its own input profile, then shot correction and the current grade.$warn Keep Studio open. Choose a writable folder. Tap the progress label to cancel."){
            runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),987)}.onFailure{note("Folder picker unavailable")}
        }
    }
    private fun run986(dir:Uri){
        if(exporting||shots986.none{!it.saved})return
        val items=shots986.filter{!it.saved}
        val base=effective();val token=++ticket;val codec=format986;val big=large;val master=master986;val mute=muted964
        exporting=true;status.text="Preparing queue · tap to cancel"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        worker.execute{
            for((i,item) in items.withIndex()){
                if(token!=ticket||closed)break
                runOnUiThread{if(!closed&&ticket==token)status.text="Rendering ${i+1}/${items.size} · tap to cancel"}
                runCatching{
                    val plan=Queue986.plan(item,base,master,mute)
                    watch99(plan,token,"${i+1}/${items.size}   ·   ")
                    Queue986.render(this,item,plan,dir,codec,big,i+1){token!=ticket||closed}
                }.onSuccess{item.result=it;item.saved=true}
                    .onFailure{item.result=(it.message?:"Render failed").take(180)}
                if(Render943.hot(this)||cacheDir.usableSpace<400000000)break
            }
            runOnUiThread{
                if(closed)return@runOnUiThread
                exporting=false;window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                queue986="${items.count{it.saved}} / ${items.size} copies verified. "+if(token!=ticket)"Stopped." else "Unverified items remain queued."
                page986(30);summary()
            }
        }
    }
    private fun deliveryText986():String{
        val f=recipe.finish;val colour=Optics963.targets[f["Colour target"]]
        val rate=if(format986!=Render943.Delivery.Share)"Codec-managed rate" else if(f["Mbps986"]>0)"${f["Mbps986"]} Mb/s target" else "Auto quality"
        return "${format986.title} maximum\n${Queue986.sizes[f["Size986"].coerceIn(0,3)]} · ${Optics963.rateLabels[f["Delivery fps"]]} fps · $rate\n"+
            "${colour.name}   /   ${colour.primaries} · ${colour.transfer} · "+(if(format986==Render943.Delivery.Archive)"RGB" else colour.matrix)
    }
    private lateinit var progress99:ProgressBar
    private fun watch99(r:Recipe943,token:Int,label:String){
        r.progress99={stage,value->runOnUiThread{
            if(!closed&&exporting&&ticket==token){
                Task992.set("render","Render  "+value.coerceIn(0,100)+"%")
                progress99.visibility=View.VISIBLE
                if(android.os.Build.VERSION.SDK_INT>=24)progress99.setProgress(value,true)else progress99.progress=value
                status.text="$label$stage  $value%   ·   Tap to cancel"
            }
        }}
    }
    private fun gpu99(){
        if(!inputReady||signal985()!=0||matrix()!="bt709"||exporting)return note("Use a confirmed Rec.709 SDR clip or choose Render.")
        val grade=effective()
        val message="All enabled global colour layers and print chemistry only. Spatial finishing, framing, grain, delivery settings and trims require Render. GPU copies use the full source size, duration and sound."
        pick(message,listOf("Play global grade","Save global colour · AVC","Save global colour · HEVC")){mode->
            if(exporting)return@pick
            if(mode!=0){
                val rate=grade.finish["Mbps986"].takeIf{it in 4..50}?:24
                ask("Save a $rate Mb/s colour copy?",message){
                    if(exporting)return@ask
                    exporting=true;ticket++;status.text="GPU copy · tap to stop"
                    val task=ToneShare972(this,src,emptyMap(),mode==2,rate){msg->share972=null;exporting=false;status.text=msg;note(msg)}
                    task.global99=grade;share972=task;task.start()
                }
                return@pick
            }
            val token=++ticket
            val start=((report?.duration?:0.0)*pos).toLong()
            status.text="Preparing GPU colour table…"
            worker.execute{
                val result=runCatching{Gpu99.cube(grade)}
                runOnUiThread{
                    if(token!=ticket||closed||!hasWindowFocus())return@runOnUiThread
                    summary()
                    runCatching{
                        player965=Gpu99.open(this,src,start,result.getOrThrow()){note("GPU playback unavailable. Use Play grade in Field.")}
                    }.onFailure{note(it.message?:"Try Play grade in Field")}
                }
            }
        }
    }
    private fun deliver986(){
        val f=recipe.finish
        body.add(txt("DU   /   DELIVERY CENTRE",teal,16))
        if(f["Colour target"]==4&&format986==Render943.Delivery.Share)format986=Render943.Delivery.Print
        body.add(txt(deliveryText986(),amber))
        buttons(pill("GPU preview and copy"){gpu99()})
        buttons(pill("Codec"){pick("Delivery codec",Render943.Delivery.entries.map{it.title}){i->
            if(i==0&&f["Colour target"]==4)note("HLG requires a master codec")
            else{format986=Render943.Delivery.entries[i];if(i==0&&f["Size986"]==3){f["Size986"]=2;save()};refresh()}
        }},pill("Resolution"){pick("Fit inside bounds · never upscale",Queue986.sizes.take(if(format986==Render943.Delivery.Share)3 else 4)){
            f["Size986"]=it;save();refresh()
        }},pill("Bitrate"){
            if(format986!=Render943.Delivery.Share)note("ProRes HQ and lossless FFV1 manage their own bitrate")
            else pick("MP4 video target",Queue986.rates.map{if(it==0)"Auto quality" else "$it Mb/s"}){f["Mbps986"]=Queue986.rates[it];save();refresh()}
        })
        buttons(pill("Colour space"){pick("Delivery colour",Optics963.targets.map{it.name}){f["Colour target"]=it;save();refresh()}},
            pill("Frame rate"){pick("Output timing",Optics963.rateLabels){f["Delivery fps"]=it;save();refresh()}},
            pill(if(muted964)"Muted" else "Keep sound"){muted964=!muted964;refresh()})
        body.add(txt("HLG output maps the Rec.709 grade to a BT.2020 container. Master codecs are intended for desktop editing. Trim applies to single exports only.",dim,12))
        val seconds=(report?.duration?:0.0)*(tail964-head964)/1000
        if(format986==Render943.Delivery.Share&&f["Mbps986"]>0)body.add(txt("Estimated ${Scopes985.pct(seconds*(f["Mbps986"]+if(muted964)0.0 else .16)/8)} MB for this range",dim,13))
        buttons(pill("Range"){page986(25)},pill("Report"){report985(null)},pill("Render",true){exportDialog()})
        buttons(pill("Queue"){page986(30)},pill("Create LUT"){cube964()},pill("Versions"){page986(21)})
        buttons(pill("Output checks"){page986(26)},pill("Reset delivery"){
            for(k in listOf("Size986","Mbps986","Delivery fps","Colour target"))f.p.remove(k)
            format986=Render943.Delivery.Share;head964=0;tail964=1000;muted964=false;save();refresh()
        })
        if(proof964.isNotBlank())body.add(txt(proof964.take(600),dim,12))
    }
}
