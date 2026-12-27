package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.SystemClock
import android.view.*
import android.widget.*
import androidx.activity.OnBackPressedCallback
import org.json.JSONObject
import kotlin.math.*

/** Main-only layer. The shade is owned by this view and never changes the window or the camera. */
internal class Quick14(private val v:Vision101) {
    private val a=v.a
    private val prefs=a.duSharedPreferences("main.quick14",0)
    private val root get()=a.studioRoot()
    private val shape get()=when{
        a.resources.configuration.smallestScreenWidthDp>=600->if(a.resources.configuration.orientation==2)"foldWide" else "fold"
        a.resources.configuration.orientation==2->"wide"
        else->"phone"
    }
    private fun load(s:String)=runCatching{JSONObject(prefs.getString(s,"{}")!!)}.getOrElse{JSONObject()}
    private var form=shape
    private var config=load(form)
    private fun save(){prefs.edit().putString(form,config.toString()).apply()}
    private fun setting(name:String,fallback:Int=0)=config.optInt(name,fallback)
    private fun put(name:String,n:Int){config.put(name,n);save()}
    private val amber=0xffffcb85.toInt()
    private val ink=0xfff2f9ff.toInt()
    private val accent get()=IconDock973.forHost(a)?.hue?.takeIf{it!=0}?:0xff8de9d9.toInt()
    private val theme get()=shade103?:Glass992.active(a)?:Crystal992()
    private val spaces=listOf("Personal","Weddings","Interviews","Sports","Journalism","Night")
    private fun dp(i:Int)=(i*a.resources.displayMetrics.density).roundToInt()
    private fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    // The glass palette and temporary shade belong to this overlay. Older
    // theme passes must not turn the tray itself into a single solid card.
    private val layer=object:FrameLayout(a){
        private val bounds103=Rect()
        override fun dispatchTouchEvent(ev:MotionEvent):Boolean{
            if(ev.actionMasked==MotionEvent.ACTION_DOWN){
                val cap=root.findViewWithTag<View>("gi4_professional_record_tally")
                if(cap!=null&&cap.getGlobalVisibleRect(bounds103)&&bounds103.contains(ev.rawX.toInt(),ev.rawY.toInt())){
                    // Let the real camera control own the gesture, including recording locks.
                    return false
                }
            }
            return super.dispatchTouchEvent(ev)
        }
    }.apply{tag="crystal992"}
    private val tray=column()
    private val body=column()
    private val grid=FrameLayout(a)
    private val scroll=ScrollView(a).apply{addView(body)}
    private var status:TextView?=null
    private var tab=0
    private var motionArm=0L
    private var marked:Long?=null
    private var motion=false

    private var dragging=false
    private var sizeEdit=false
    private var lastPlacement=0L
    private val back=object:OnBackPressedCallback(false){override fun handleOnBackPressed(){close()}}
    private val opened get()=layer.parent!=null
    private val left get()=setting("left")==1
    private val space get()=prefs.getInt("current.$form",0).coerceIn(spaces.indices)
    val armed get()=a.armed14()
    val headline get()=when{
        !a.visible101()->null
        opened->"DU   /   "+listOf("Looks","Capture","Quick","Layout","Live Coach","Health","Quality")[tab]
        field15.hint()!=null->field15.hint()
        field15.hints&&v.quality.hazeHint()!=null->v.quality.hazeHint()
        a.isPhoto14()&&setting("use")==1->Still14.looks[setting("style")]+"  ·  "+Still14.programs[setting("program")]
        setting("info")==1->"Main  ·  "+(if(a.isPhoto14())"Photo" else "Video")+"  ·  "+spaces[space]
        else->null
    }
    val unified103 get()=prefs.getBoolean("unified103",true)
    val covers103 get()=opened
    fun toggle103(){if(opened)close() else open()}
    private val density103 get()=setting("density103",1).coerceIn(0,3)
    private val edge103 get()=prefs.getInt("edge103",1).coerceIn(0,2)
    private val frost103 get()=if(unified103)prefs.getInt("frost103",theme["blur"]).coerceIn(0,100) else 0
    private var small103:Bitmap?=null
    private var sampleAt103=0L
    private var currentAccent103=0
    private var shade103:Crystal992?=null
    private var rail103:HorizontalScrollView?=null
    fun clear103(){if(small103!=null){small103=null;tray.invalidate()}}
    fun sample103(src:Bitmap){
        if(!opened||!unified103||frost103==0||a.studioRecording()||theme.on("steady")){clear103();return}
        val now=SystemClock.elapsedRealtime()
        if(now-sampleAt103<480)return
        sampleAt103=now
        val edge=116-frost103
        val scale=edge.toFloat()/max(src.width,src.height)
        small103=Bitmap.createScaledBitmap(src,max(2,(src.width*scale).toInt()),max(2,(src.height*scale).toInt()),true)
            .takeUnless{it===src}
        // A display list can still own an old sample, so let Android reclaim it.
        invalidateFaces103(tray)
    }
    private fun invalidateFaces103(view:View){
        if(view is TextView)view.invalidate()
        if(view is ViewGroup)for(i in 0 until view.childCount)invalidateFaces103(view.getChildAt(i))
    }
    private fun zone103()=Frame1031.zone(root.width,root.height,a.resources.displayMetrics.density,left,density103,setting("reach")==1)
    private fun word(s:String,n:Int=14,color:Int=ink)=TextView(a).apply{
        if(theme.on("halo"))background=GlassInk17(this)
        text=s;textSize=n.toFloat();gravity=Gravity.CENTER;setTextColor(color)
        setPadding(dp(4),dp(4),dp(4),dp(4))
    }
    private fun pill(b:TextView,on:Boolean=false,card:Boolean=false){
        val t=theme
        if(unified103){
            val hue=currentAccent103.takeIf{it!=0}?:accent
            val key103=if(card)"cards" else "buttons"
            fun face(pressed:Boolean)=Glass992.face(a,t,key103,pressed,on,hue).apply{
                cornerRadius=dp(if(on)17 else 14).toFloat()
                val opacity=if(on)max(54,t.opacity(key103)) else t.opacity(key103)
                if(on||pressed)setColor(((if(pressed)155 else opacity) shl 24) or (hue and 0xffffff))
                val weight=if(on||pressed)255 else (85+145*t["light"]/100)
                setStroke(max(1,(dp(2)*listOf(.28f,.47f,.82f)[edge103]).roundToInt())+if(on)1 else 0,
                    (weight shl 24) or ((if(on||pressed)hue else t.col("edge")) and 0xffffff))
            }
            val states=android.graphics.drawable.StateListDrawable().apply{
                addState(intArrayOf(android.R.attr.state_pressed),face(true))
                addState(intArrayOf(android.R.attr.state_focused),face(true))
                addState(intArrayOf(),face(false))
            }
            val fill=if(frost103>0&&opened)android.graphics.drawable.LayerDrawable(arrayOf(
                Surface1031(b,a.studioPreview(),{small103},min(186,34+frost103*2)),states)) else states
            b.background=Glass992.outlined(b,fill,t)
            b.setTextColor(if(on)Color.WHITE else t.col("ink"))
            b.typeface=Typeface.create(if(on)"sans-serif-medium" else "sans-serif",Typeface.NORMAL)
            b.isSelected=on
            return
        }
        val base=if(card)"card" else "surface"
        val key=if(card)"cards" else "buttons"
        val surface=GradientDrawable().apply{
            cornerRadius=dp(23).toFloat()
            val opacity=if(on)max(36,t.opacity(key)) else t.opacity(key)
            setColor((opacity shl 24) or ((if(on)accent else t.col(base)) and 0xffffff))
            setStroke(dp(1).coerceAtLeast(1),if(on)accent else ((80+175*t["light"]/100) shl 24) or (t.col("edge") and 0xffffff))
        }
        b.background=Glass992.outlined(b,surface,t)
        b.setTextColor(if(on)Color.WHITE else t.col("ink"))
        b.isSelected=on
    }
    private fun key(id:String,s:String,on:Boolean=false,go:()->Unit)=word(s,13).apply{
        tag="q14.$id";isFocusable=true
        minHeight=dp(if(unified103)listOf(44,48,54,42)[density103] else 46)
        if(unified103){
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,listOf(12f,14f,15f,12f)[density103])
            if(!theme.on("still")&&SignalLights.motion(a))setOnTouchListener{b,event->
                when(event.actionMasked){
                    MotionEvent.ACTION_DOWN->if(!a.studioRecording()&&!v.field.reduced)b.animate().scaleX(.96f).scaleY(.96f).setDuration(70).start()
                    MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->b.animate().scaleX(1f).scaleY(1f).setDuration(125).start()
                }
                false
            }
        }
        pill(this,on)
        setOnClickListener{go()}
    }
    private val pin=key("open","DU  ✦"){if(opened)close() else open()}
    private val info=word("",12).apply{
        tag="q14.info";isFocusable=true;pill(this,false,true);setOnClickListener{put("info",0);visibility=View.GONE}
    }
    private fun note(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    private fun remove(view:View){(view.parent as? ViewGroup)?.removeView(view)}
    private fun row(host:LinearLayout=body)=LinearLayout(a).also{host.addView(it,-1,-2)}
    private fun add(r:LinearLayout,b:TextView,weight:Float=1f){
        r.addView(b,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
    }
    private fun line(s:String,color:Int=ink)=word(s,13,color).also{body.addView(it,-1,-2)}
    private fun strip(b:View,x:Int,y:Int,w:Int,h:Int){
        root.addView(b,FrameLayout.LayoutParams(w,h))
        b.x=x.toFloat();b.y=y.toFloat();b.translationZ=a.studioPreview().z+dp(15)
    }
    private val tick=object:Runnable{
        override fun run(){
            if(!a.isFinishing&&!a.isDestroyed){
                if(form!=shape){val resume103=opened;close();form=shape;config=load(form);if(resume103)open()}
                if(opened&&unified103){
                    val z=zone103()
                    if(tray.layoutParams.width!=z.width||tray.layoutParams.height!=z.height){
                        tray.layoutParams=FrameLayout.LayoutParams(z.width,z.height);position()
                    }
                }
                val clean=root.findViewWithTag<View>("studio_clear_controls")!=null
                val free=a.visible101()&&!clean&&root.findViewWithTag<View>("still14.review")==null
                if(!free&&opened)close()
                val w=root.width;val h=root.height
                val show=free&&!opened&&!a.studioRecording()&&setting("pin",1)==1&&v.desk.panel==null
                pin.visibility=if(show)View.VISIBLE else View.GONE
                if(show&&w>0&&h>0){
                    pin.x=if(left)dp(12).toFloat() else (w-dp(78)).toFloat()
                    pin.y=if(left)h*.24f else h*.2f
                    pin.text=if(v.photos.pending)"•••" else "DU  ✦"
                    if(pin.isSelected!=a.isPhoto14())pill(pin,a.isPhoto14())
                }
                val showInfo=free&&!opened&&setting("info")==1
                info.visibility=if(showInfo)View.VISIBLE else View.GONE
                if(showInfo||opened){
                    update15?.invoke()
                    val data=if(showInfo||status!=null)a.live14() else ""
                    if(showInfo){
                        val width=min(w-dp(20),dp(402))
                        if(info.layoutParams.width!=width)info.layoutParams=FrameLayout.LayoutParams(width,-2)
                        info.x=(w-width)*.5f;info.y=h*.57f;info.text=data
                    }
                    status?.text=data
                }
                if(opened&&!dragging&&setting("avoid",1)==1)avoid()
                root.postDelayed(this,if(a.studioRecording())1000 else 520)
            }
        }
    }
    fun resume(){
        root.removeCallbacks(tick)
        if(pin.parent==null){
            pin.visibility=View.GONE;info.visibility=View.GONE
            strip(pin,0,0,dp(66),dp(46));strip(info,0,0,dp(330),-2)
            var raw=0f
            pin.setOnTouchListener{b,e->
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->raw=e.rawX
                    MotionEvent.ACTION_UP->if(abs(e.rawX-raw)>dp(35))a.clean14() else b.performClick()
                }
                true
            }
            pin.contentDescription="DU Quick Controls. Swipe horizontally for clean view."
        }
        root.post(tick)
    }
    fun pause(){
        root.removeCallbacks(tick);close();remove(pin);remove(info);v.photos.cancel()
        motionArm=0
    }
    fun recording(seconds:Int){
        motion=seconds==3&&SystemClock.elapsedRealtime()<motionArm
        motionArm=0
        close();v.photos.cancel();pin.visibility=View.GONE
    }
    fun kept(s:Session98){if(motion)marked=s.pre.span/1000}
    fun disarmed(){motionArm=0;motion=false;marked=null}
    fun finished(uri:Uri?){
        val mark=marked
        disarmed()
        if(mark!=null&&uri!=null&&a.visible101())v.photos.motion(uri,mark)
    }
    fun recipe():Still14.Recipe?=if(setting("use")==1)
        Still14.Recipe(setting("style"),setting("program"),setting("light"),setting("power",60),setting("depth"),if(setting("inherit102")==1||v.quality.mode==3)null else v.quality.recipe()) else null
    private fun switchPhoto(on:Boolean){
        val d=a.viewfinderDials(3).firstOrNull{it.name=="Capture mode"}?:return
        val i=d.values.indexOf(if(on)"PHOTO" else "VIDEO")
        if(i<0||d.apply==null){note("Capture mode unavailable");return}
        close()
        if(d.index!=i)d.apply.invoke(i)
    }
    private fun position(){
        if(unified103){
            val z=zone103()
            tray.x=z.x(setting("x",if(left)0 else 1000)).toFloat()
            tray.y=z.y(setting("y",if(setting("reach")==1)980 else 40)).toFloat()
            return
        }
        val xRoom=(root.width-tray.width).coerceAtLeast(0);val yRoom=(root.height-tray.height).coerceAtLeast(0)
        tray.x=xRoom*setting("x",if(left)6 else 94)/1000f
        tray.x=if(config.has("x"))tray.x else xRoom*(if(left).06f else .94f)
        tray.y=yRoom*setting("y",if(setting("reach")==1)800 else 245)/1000f
    }
    private fun avoid(){
        if(tray.width==0||root.height<=0||SystemClock.elapsedRealtime()-lastPlacement<1200)return
        val obstacles=mutableListOf<Rect>()
        for(point in listOfNotNull(v.target,v.desk.recentFace14())){
            val x=(point.x*root.width).toInt();val y=(point.y*root.height).toInt()
            obstacles+=Rect(x-dp(26),y-dp(26),x+dp(26),y+dp(26))
        }
        for(t in listOf("gi4_professional_record_tally",Beacon95.tag)){
            val b=root.findViewWithTag<View>(t)?:continue
            if(!b.isShown)continue
            val box=Rect(0,0,b.width,b.height)
            root.offsetDescendantRectToMyCoords(b,box);obstacles+=box
        }
        fun score(x:Int,y:Int):Long{
            var sum=0L
            for(ob in obstacles){
                val rect=Rect(x,y,x+tray.width,y+tray.height)
                if(rect.intersect(ob))sum+=rect.width().toLong()*rect.height()
            }
            return sum
        }
        var best=score(tray.x.toInt(),tray.y.toInt())
        if(best==0L)return
        val z=zone103()
        val xs=if(unified103)listOf(z.left,z.maxX) else listOf(dp(5),root.width-tray.width-dp(5))
        val ys=if(unified103)listOf(z.top,z.maxY) else listOf(dp(58),root.height-tray.height-dp(100))
        for(x in xs)for(y in ys){
            if(x<0||y<0||y+tray.height>root.height)continue
            val cost=score(x,y)
            if(cost<best){best=cost;tray.x=x.toFloat();tray.y=y.toFloat();lastPlacement=SystemClock.elapsedRealtime()}
        }
    }
    private fun move(header:View){
        var dx=0f;var dy=0f
        header.setOnTouchListener{_,e->
            val zone=if(unified103)zone103() else null
            val ox=zone?.left?:0;val oy=zone?.top?:0
            val rx=max(1,(zone?.maxX?: (root.width-tray.width))-ox);val ry=max(1,(zone?.maxY?: (root.height-tray.height))-oy)
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{dragging=true;dx=e.rawX-tray.x;dy=e.rawY-tray.y}
                MotionEvent.ACTION_MOVE->{tray.x=zone?.clampX(e.rawX-dx)?:(e.rawX-dx).coerceIn(0f,rx.toFloat());tray.y=zone?.clampY(e.rawY-dy)?:(e.rawY-dy).coerceIn(0f,ry.toFloat())}
                else->{dragging=false;lastPlacement=SystemClock.elapsedRealtime();put("x",((tray.x-ox)*1000/rx).roundToInt());put("y",((tray.y-oy)*1000/ry).roundToInt())}
            };true
        }
    }
    fun open(){
        if(opened||a.studioRecording()||!a.visible101())return
        pin.visibility=View.GONE;info.visibility=View.GONE
        a.closeCameraTools()
        currentAccent103=accent
        shade103=Glass992.active(a)?:Crystal992()
        v.engine.quick15(true)
        layer.removeAllViews();tray.removeAllViews()
        val theme14=theme
        layer.setBackgroundColor((theme14["shade"]*255/100) shl 24)
        layer.setOnClickListener{close()}
        tray.isClickable=true
        tray.setPadding(dp(6),dp(6),dp(6),dp(6))
        tray.background=GradientDrawable().apply{
            cornerRadius=dp(22).toFloat()
            setColor((theme14.opacity("panels") shl 24) or (theme14.col("base") and 0xffffff))
        }
        val head=row(tray)
        val title=word(if(unified103)"⠿  MAIN" else "⠿   MAIN    /    103.1",14,ink)
        title.contentDescription="Move Main controls"
        move(title)
        add(head,title,if(unified103)1f else 2f)
        add(head,key("shutter15",if(a.isPhoto14())"Photo" else "● Record"){close();a.pressStudioRecord()}.apply{
            if(unified103&&!a.isPhoto14())setTextColor(0xffffc5be.toInt())
        })
        add(head,key("done","Done"){close()})
        tray.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val w=min(root.width-dp(12),dp(if(setting("reach")==1)326 else 398))
        val h=min(dp(505),(root.height*(if(form=="wide").75f else .65f)).toInt())
        val zone=zone103()
        layer.addView(tray,if(unified103)FrameLayout.LayoutParams(zone.width,zone.height) else FrameLayout.LayoutParams(w,h))
        a.add101(layer,-1,-1);layer.translationZ=a.studioPreview().z+dp(45);layer.bringToFront()
        back.isEnabled=true;a.onBackPressedDispatcher.addCallback(back)
        if(unified103)position()
        tray.post{if(opened){position();if(setting("avoid",1)==1)avoid()}}
        render(setting("tab",0).coerceIn(0,6))
    }
    fun close(){clear103();shade103=null;currentAccent103=0;rail103=null;v.quality.stop();detail16=false;back.remove();remove(layer);status=null;dragging=false;update15=null;field15.guide=false;v.engine.quick15(false)}
    private fun render(page:Int){
        update15=null;field15.guide=page==4
        if(page!=6)v.quality.stop()
        if(page!=5)detail16=false
        tab=page;put("tab",page)
        body.removeAllViews();scroll.scrollTo(0,0)
        status=null
        if(unified103)categories103(page) else{
        val tabs=row()
        listOf("Looks","Capture","Quick","Layout").forEachIndexed{i,s->add(tabs,key("tab$i",s,i==page){render(i)})}
        status=null
        val actions=row()
        add(actions,key("coach15","✦ Live Coach",page==4){render(4)})
        add(actions,key("quality102","Quality",page==6){render(6)})
        add(actions,key("health15","Health",page==5){render(5)})
        }
        when(page){0->looks();1->capture();2->quick();3->layout();4->coach15();5->health15();6->quality102()}
    }
    private fun categories103(page:Int){
        val bar=LinearLayout(a)
        val rail=HorizontalScrollView(a).apply{
            tag="q14.rail103";isHorizontalScrollBarEnabled=true;isScrollbarFadingEnabled=false
            addView(bar)
        }
        rail103=rail
        body.addView(rail,-1,-2)
        var focus:View?=null
        fun item(id:String,s:String,selected:Boolean=false,click:()->Unit){
            val b=key(id,s,selected,click)
            b.setPadding(dp(12),dp(5),dp(12),dp(5))
            b.isSingleLine=true
            bar.addView(b,LinearLayout.LayoutParams(-2,-2).apply{setMargins(dp(2),dp(4),dp(2),dp(5))})
            if(selected)focus=b
        }
        val ids=listOf("tab0","tab1","tab2","tab3","coach15","health15","quality102")
        val labels=listOf("◐  Looks","◉  Capture","⚡ Quick","▦  Layout","?  Coach","＋ Health","◇  Quality")
        for(i in listOf(0,1,2,6,3,4,5))item(ids[i],labels[i],page==i){render(i)}
        item("tools103","Tools 1–12"){close();a.tools103()}
        item("full103","QMAIN"){all103()}
        rail.post{if(rail103===rail)focus?.let{rail.scrollTo(max(0,it.left-dp(24)),0)}}
    }
    private fun all103(){
        val island=root.rootView.findViewWithTag<LiveIsland>("is17_layer")
        close()
        if(island!=null)island.fullMenu103() else root.rootView.findViewWithTag<View>("v287_main_q_button")?.performClick()
    }
    private val field15 get()=v.field
    private var topic=Guide15.Topic.Auto
    private var update15:(()->Unit)?=null
    private var undo15:(()->Boolean)?=null
    private fun lessonText15(s:String,n:Int=14,tint:Int=ink)=word(s,n,tint).also{
        it.gravity=Gravity.START or Gravity.CENTER_VERTICAL
        it.setPadding(dp(10),dp(6),dp(10),dp(6))
        body.addView(it,-1,-2)
    }
    private fun display15(label:TextView,s:String){
        if(label.text.toString()!=s)label.text=s
    }
    private var area102=0
    private fun quality102(){
        val q=v.quality
        val tabs=row()
        listOf("Profiles","Lens test","History").forEachIndexed{i,title->
            add(tabs,key(listOf("profiles102","calibrate102","routes102")[i],title,area102==i){
                if(i!=1)q.stop()
                area102=i;render(6)
            })
        }
        if(area102==2){
            lessonText15("Recording history",18,accent)
            lessonText15("Local summaries only. An unconfirmed finish can also mean a delayed callback. Check the original in Recovery.",13)
            val summary=lessonText15("")
            add(row(),key("clear102","Clear history only"){
                if(!a.studioRecording()&&!Routes102.busy())Routes102.clear(a)
                render(6)
            })
            update15={display15(summary,Routes102.report(a))}
        }else{
            val metrics=lessonText15("",14,accent)
            if(area102==1){
                val sizes=lessonText15("",14)
                val status102=lessonText15("",14,amber)
                val actions=row()
                add(actions,key("measure102","Measure"){q.begin()})
                add(actions,key("cancel102","Cancel"){q.stop()})
                add(actions,key("forget102","Forget"){q.forget()})
                lessonText15("Hold on fine texture in good light. DU keeps the median of nine steady samples locally. These estimates depend on the scene. Use the same framing for repeats.",13)
                val stream=row()
                fun change102(id:String,default:Boolean){
                    if(!a.reconfigure102()){note("Change the stream when the camera is idle");return}
                    v.prefs.edit().putBoolean(id,!v.on(id,default)).apply()
                    close();a.applyDetail28()
                }
                add(stream,key("max102","Max auto",q.maximum){change102("maximum",true)})
                add(stream,key("fit102","Fit frame",v.on("fit",false)){change102("fit",false)})
                lessonText15("Max auto requests the highest compatible automatic format. Fit frame reduces preview cropping. Check the saved dimensions in Health.",13)
                update15={display15(metrics,q.readout());display15(sizes,q.format()+"\n"+q.receiptText());display15(status102,q.report())}
            }else{
                val inherit=setting("inherit102")==1
                Quality102.names.indices.chunked(2).forEach{pair->
                    val r=row()
                    pair.forEach{i->add(r,key("profile102_"+i,Quality102.names[i],q.mode==i&&!inherit){
                        q.set("mode",i);put("inherit102",0);put("use",1);render(6)
                    })}
                    if(pair.size==1)add(r,key("inherit102","Legacy",inherit){put("inherit102",1);render(6)})
                }
                lessonText15(when{
                    inherit->"Original DU style processing. Select a profile to enable enhanced copies."
                    q.mode==3->"Professional leaves detail to the selected photo look and bypasses extra sharpening."
                    setting("use")!=1->"Select a profile to enable an enhanced copy. Original only is selected."
                    else->"Enhanced photo copy · original kept. Texture protects warm, low-contrast areas. Haze adds contrast."
                },13)
                fun adjust(id:String,name:String){
                    val label=lessonText15(name+"   "+q.number(id)+"%",13)
                    body.addView(SeekBar(a).apply{
                        max=100;progress=q.number(id);contentDescription=name
                        setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){
                                if(user){label.text=name+"   "+n+"%";q.set(id,n)}
                            }
                            override fun onStartTrackingTouch(b:SeekBar){}
                            override fun onStopTrackingTouch(b:SeekBar){}
                        })
                    },-1,dp(44))
                }
                if(!inherit&&q.mode!=3){
                    if(q.mode==6)adjust("detail","Detail")
                    adjust("texture","Texture protection")
                    adjust("haze","Haze reduction")
                }
                val more=row()
                add(more,key("video102",if(q.video)"Video copy on" else "Video copy off",q.video){q.toggleVideo();render(6)})
                add(more,key("reset102","Reset quality"){q.defaults();put("inherit102",0);render(6)})
                lessonText15("Video uses the profile on supported enhanced SDR exports only. The recording master stays unchanged.",13)
                update15={display15(metrics,q.readout())}
            }
        }
        update15?.invoke()
    }
    private fun coach15(){
        val f=field15
        val topics=Guide15.Topic.values().toList()
        topics.chunked(3).forEach{group->
            val r=row()
            group.forEach{t->add(r,key("guide"+t.ordinal,t.label,t==topic){topic=t;render(4)})}
        }
        val title=lessonText15("",18,accent)
        val how=lessonText15("",15)
        val reading=lessonText15("",13,amber)
        val action=row()
        fun useStyle(tip:Guide15.Tip){
            if(tip.style<0||a.studioRecording())return
            val saved=config.toString()
            val previous=form
            style14(tip.style)
            val applied=config.toString()
            undo15={
                if(previous==form&&config.toString()==applied){
                    config=JSONObject(saved);save();true
                }else false
            }
            note("Photo look selected. Use Looks to switch to Photo.")
            render(4)
        }
        val stable=CoachHold16()
        var current=f.tip(topic)
        val style=key("suggest",""){useStyle(current)}
        add(action,style,1.35f)
        val preview=key("evpreview","Try EV"){
            val dial=a.mainEvDial()
            val next=dial?.let{Guide15.target(it.index,it.step,current.delta,it.indices)}
            if(next==null||a.studioRecording())note("No supported change now. Check auto exposure and lighting.")
            else if(dial.set(next)){
                undo15={a.mainEvDial()?.index==next&&dial.set(dial.index)}
                note("Exposure requested. Check highlights and use Undo to restore.")
                render(4)
            }
        }
        add(action,preview)
        val undo=key("undo","Undo"){
            if(undo15?.invoke()==true)undo15=null else note("Settings changed. Check the current controls.")
            render(4)
        }
        if(undo15!=null)add(action,undo)
        val tools=row()
        add(tools,key("saveTip","Save tip"){f.remember(current);render(4)})
        add(tools,key("details",if(f.details)"Pro" else "Simple",f.details){f.details=!f.details;render(4)})
        add(tools,key("hints",if(f.hints)"Island on" else "Island off",f.hints){f.hints=!f.hints;render(4)})
        f.history()?.let{
            lessonText15("Saved on this phone\n$it",13)
            add(row(),key("forget","Forget saved tip"){f.forget();render(4)})
        }
        val go=row()
        add(go,key("focus15","Detail & focus"){close();v.show()})
        add(go,key("sound15","Sound"){close();MainCameraAdjustments(a,3).show()})
        update15={
            val fresh=f.tip(topic)
            current=if(topic==Guide15.Topic.Auto)stable.read(fresh,SystemClock.elapsedRealtime()) else fresh
            display15(title,"✦  "+current.title)
            display15(how,current.how)
            display15(reading,if(f.details)current.why else "")
            reading.visibility=if(f.details)View.VISIBLE else View.GONE
            style.isEnabled=current.style>=0
            display15(style,if(current.style<0)"Measuring" else "Set "+Still14.looks[current.style])
            preview.visibility=if(current.delta!=0f)View.VISIBLE else View.GONE
            display15(preview,"Try "+(if(current.delta>0)"+" else "")+current.delta+" EV")
        }
        update15?.invoke()
    }
    private var detail16=false
    private fun health15(){
        if(detail16){
            val first=row()
            add(first,key("back16","‹  Health"){detail16=false;render(5)})
            add(first,key("sync16","Sync Studio",true){
                val uri=v.lastClip
                if(uri==null)note("Record a Main video this session or open a saved take from Review.")
                else if(!a.studioRecording())SyncDesk105(a,uri,JSONObject()).show()
            })
            val result=lessonText15("",15)
            lessonText15("Positive means sound starts or ends later. A track offset alone cannot measure lip sync. Play a clap near each end in Sync Studio.",13,amber)
            lessonText15("Check timing before adjusting sound. Copy creates a new video and keeps the original.",13)
            update15={display15(result,field15.checked())}
            update15?.invoke()
            return
        }
        val f=field15
        val top=row()
        add(top,key("take16","Take timing  ›",true){detail16=true;render(5)})
        if(f.unresolved())add(top,key("reviewed16","Acknowledge"){
            android.app.AlertDialog.Builder(a).setTitle("Clear the interruption reminder?")
                .setMessage("Recording parts stay in Recovery. This only clears the notice.")
                .setPositiveButton("Clear"){_,_->f.acknowledge();if(opened)render(5)}
                .setNegativeButton("Keep",null).show()
        })
        val stats=lessonText15("",15)
        val r=row()
        add(r,key("adaptive",if(f.adaptive)"Auto load" else "Standard",f.adaptive){f.adaptive=!f.adaptive;render(5)})
        add(r,key("retry","Retry preview"){close();a.retry973()})
        add(r,key("recovery","Recovery"){close();f.recover()})
        val alert=lessonText15("",13,amber)
        val report=lessonText15("",14)
        val tools=row()
        add(tools,key("fullCheck","File check"){close();v.engine.review15()})
        add(tools,key("copyCheck","Copy report"){
            val clip=android.content.ClipData.newPlainText("Main camera health",f.report())
            a.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(clip)
            note("Technical report copied without media, file names or contacts")
        })
        lessonText15("Sensor intervals describe the preview. Phone time is an estimate. Review saved samples before judging the take. Status gaps can include Android callback delays.",13)
        update15={
            display15(stats,f.stats())
            display15(alert,(if(a.sound15())"Sound requested" else "Sound off")+" · "+f.recovery())
            display15(report,"LAST TAKE\n"+f.last())
        }
        update15?.invoke()
    }
    private fun style14(i:Int){
        put("use",1);put("style",i);put("depth",if(i==1)58 else 0);put("light",if(i==1)1 else 0)
        put("program",when(i){3->1;4->3;5->4;else->0})
    }
    private fun looks(){
        val style=setting("style")
        val current=setting("use")==1
        val r=row()
        add(r,key("photo",if(a.isPhoto14())"Photo active" else "Switch to Photo",a.isPhoto14()){switchPhoto(true)})
        add(r,key("off",if(current)"Disable look" else "Original only",!current){put("use",0);render(0)})
        Still14.looks.indices.chunked(3).forEach{group->
            val keys=row()
            group.forEach{i->
                val b=key("style$i",Still14.looks[i],current&&i==style){
                    style14(i);render(0)
                }
                add(keys,b)
            }
        }
        line(if(a.isPhoto14())a.photoIssue14()?:"Shoot to compare. Originals stay in Gallery." else "Choose a look, then switch to Main Photo.",amber)
        val last=v.photos.last
        if(last!=null)add(row(),key("again","Redevelop last photos"){close();v.photos.process(last.first,recipe()?:last.second)})
    }
    private fun slider(title:String,id:String,base:Int){
        val label=line("$title   ${setting(id,base)}%")
        body.addView(SeekBar(a).apply{
            max=100;progress=setting(id,base);contentDescription=title;tag="q14.$id"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(bar:SeekBar){}
                override fun onProgressChanged(bar:SeekBar,n:Int,user:Boolean){if(user){label.text="$title   $n%";config.put(id,n);config.put("use",1)}}
                override fun onStopTrackingTouch(bar:SeekBar){save()}
            })
        },-1,dp(38))
    }
    private fun capture(){
        val selected=setting("program")
        Still14.programs.indices.chunked(3).forEach{group->
            val keys=row()
            for(i in group)add(keys,key("program$i",Still14.programs[i],i==selected&&setting("use")==1){
                put("program",i);put("use",1);render(1)
            })
        }
        line(when(selected){
            2->"HDR needs auto exposure and EV support. Hold still."
            6->"Focus stack uses three lens distances. Brace the phone."
            5->"DU ranks three originals locally. Check the recommended face."
            4->"Fast shutter where motion, light and manual sensor support allow."
            else->"Use Main Photo for stills. Keep the camera steady."
        })
        val r=row()
        add(r,key("switch",if(a.isPhoto14())"Switch to Video" else "Switch to Photo"){switchPhoto(!a.isPhoto14())})
        add(r,key("motion","Motion photo"){
            if(a.isPhoto14()){note("Switch to Video first");return@key}
            close();motionArm=SystemClock.elapsedRealtime()+12000
            a.arm13(3);note("Tap Keep at the moment, then Stop to select a frame.")
        })
        if(v.photos.lastMotion!=null)add(row(),key("pick","Pick another frame"){close();v.photos.openMotion()})
        line("PORTRAIT LIGHT",amber)
        Still14.lights.indices.chunked(3).forEach{group->
            val buttons=row()
            for(i in group)add(buttons,key("light$i",Still14.lights[i],setting("light")==i){put("light",i);put("use",1);render(1);scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}})
        }
        slider("Light strength","power",60);slider("Background softness","depth",0)
    }
    private fun quick(){
        if(unified103){
            val r=row()
            add(r,key("toolsNow","Tools 1–12"){close();a.tools103()})
            add(r,key("allNow","All settings"){all103()})
        }
        status=line(a.live14()).also{pill(it,false,true);it.setOnClickListener{put("info",1);close()}}
        val z=a.range12()
        val native=z?.lenses?.map{it.ratio}?.filter{it in z.min..z.max}?.distinctBy{(it*10).roundToInt()}?.sorted().orEmpty()
        if(native.isNotEmpty()){
            val optics=row()
            native.take(5).forEachIndexed{i,ratio->add(optics,key("lens$i","%.1f×".format(java.util.Locale.US,ratio),abs(z!!.z-ratio)<.08f){v.desk.manual();a.drive12(ratio)})}
        }
        val labels=listOf("Exposure","Focus","Colour","Sound","Zoom","Record","Glass","Clean","Info")
        line(if(sizeEdit)"Tap a key to resize it. Hold and drag to swap positions." else "Hold and drag to arrange controls.",amber)
        grid.removeAllViews()
        body.addView(grid,-1,dp(174))
        val ids=(0..8).map{setting("slot$it",it)}
        fun launch(i:Int){
            if(sizeEdit){put("size$i",(setting("size$i")+1)%3);render(2);return}
            close()
            when(i){
                in 0..3->MainCameraAdjustments(a,i).show()
                4->v.desk.open()
                5->v.engine.open()
                6->GlassStudio93.open(a)
                7->a.clean14()
                8->put("info",1-setting("info"))
            }
        }
        grid.post{
            if(tab!=2||!opened)return@post
            grid.removeAllViews()
            val cell=grid.width/3
            for((slot,i) in ids.withIndex()){
                val b=key("key$i",labels[i],i==8&&setting("info")==1){launch(i)}
                val w=(cell*listOf(.94f,.8f,1f)[setting("size$i")]).toInt().coerceAtLeast(1)
                val h=dp(listOf(48,44,56)[setting("size$i")])
                val sx=slot%3*cell+(cell-w)/2;val sy=slot/3*dp(58)+(dp(58)-h)/2
                grid.addView(b,FrameLayout.LayoutParams(w,h));b.x=sx.toFloat();b.y=sy.toFloat()
                var moving=false;var x=0f;var y=0f
                b.setOnLongClickListener{moving=true;b.bringToFront();grid.requestDisallowInterceptTouchEvent(true);true}
                b.setOnTouchListener{_,e->
                    when(e.actionMasked){
                        MotionEvent.ACTION_DOWN->{x=e.rawX;y=e.rawY}
                        MotionEvent.ACTION_MOVE->if(moving){b.x=sx+e.rawX-x;b.y=sy+e.rawY-y}
                        MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_UP->if(moving){
                            moving=false;b.isPressed=false
                            val to=((b.y+h/2)/dp(58)).toInt().coerceIn(0,2)*3+((b.x+w/2)/max(1,cell)).toInt().coerceIn(0,2)
                            if(e.actionMasked==MotionEvent.ACTION_UP){config.put("slot$slot",ids[to]);put("slot$to",i)}
                            render(2);return@setOnTouchListener true
                        }
                    }
                    moving
                }
            }
        }
        add(row(),key("resize",if(sizeEdit)"Finish resizing" else "Resize controls",sizeEdit){sizeEdit=!sizeEdit;render(2)})
    }
    private fun switch103(on:Boolean){
        prefs.edit().putBoolean("unified103",on).apply()
        close();open()
    }
    private fun layout(){
        val modes=row()
        add(modes,key("new103","Crystal",unified103){switch103(true)})
        add(modes,key("old103","Classic",!unified103){switch103(false)})
        if(unified103){
            line("Control density",accent)
            listOf("Compact","Comfortable","Professional","Minimal").indices.chunked(2).forEach{pair->
                val sizes=row()
                pair.forEach{i->add(sizes,key("density103_$i",listOf("Compact","Comfortable","Professional","Minimal")[i],density103==i){
                    put("density103",i);close();open()
                })}
            }
            val edges=row()
            listOf("Fine","Standard","Bold").forEachIndexed{i,label->
                add(edges,key("edge103_$i",label,edge103==i){prefs.edit().putInt("edge103",i).apply();close();open()})
            }
            val frost=line("Glass blur   "+frost103+"%")
            body.addView(SeekBar(a).apply{
                max=100;progress=frost103;contentDescription="Glass blur"
                Glass992.bar(this,theme)
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(bar:SeekBar){}
                    override fun onProgressChanged(bar:SeekBar,n:Int,user:Boolean){
                        if(user){frost.text="Glass blur   "+n+"%";prefs.edit().putInt("frost103",n).apply()}
                    }
                    override fun onStopTrackingTouch(bar:SeekBar){clear103();render(3)}
                })
            },-1,dp(46))
            line("Blur uses idle preview samples. Recording keeps the glass clear.")
        }
        val cap=prefs.getBoolean("cap103",true)
        add(row(),key("cap103",if(cap)"Signature shutter" else "Original shutter",cap){
            prefs.edit().putBoolean("cap103",!cap).apply();a.refreshCap103();render(3)
        })
        line("${form.uppercase()}   /   ${spaces[space]}",amber)
        val hands=row()
        add(hands,key("left","Left hand",left){put("left",1);put("x",50);position();render(3)})
        add(hands,key("right","Right hand",!left){put("left",0);put("x",950);position();render(3)})
        val r=row()
        add(r,key("reach","Thumb reach",setting("reach")==1){
            put("reach",1-setting("reach"));config.remove("x");config.remove("y");save();close();open()
        })
        add(r,key("avoid","Avoid subject",setting("avoid",1)==1){put("avoid",1-setting("avoid",1));render(3)})
        line("Save the current arrangement or load a workspace.")
        spaces.indices.chunked(3).forEach{group->
            val buttons=row()
            for(i in group)add(buttons,key("space$i",spaces[i],i==space){
                val name="space.$form.$i"
                android.app.AlertDialog.Builder(a).setTitle(spaces[i]+"  /  "+form)
                    .setItems(arrayOf("Save current layout","Load layout")){_,j->
                        if(j==0)prefs.edit().putString(name,config.toString()).apply()
                        else if(prefs.contains(name))config=load(name)
                        else{note("Save this workspace first");return@setItems}
                        prefs.edit().putInt("current.$form",i).apply();save();close();open()
                    }.show()
            })
        }
        val bottom=row()
        add(bottom,key("pin","DU shortcut",setting("pin",1)==1){put("pin",1-setting("pin",1));render(3)})
        add(bottom,key("reset","Restore layout"){val keep=JSONObject()
            for(k in listOf("use","style","program","light","power","depth","inherit102"))if(config.has(k))keep.put(k,config.get(k))
            config=keep
            prefs.edit().remove("current.$form").remove("edge103").remove("frost103").remove("unified103").remove("cap103").apply()
            a.refreshCap103();save();close();open()})
    }
}
