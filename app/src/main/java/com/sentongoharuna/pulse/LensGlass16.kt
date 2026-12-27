package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.view.*
import android.widget.*
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import java.util.WeakHashMap

internal data class GlassMix16(
    val live:Boolean=true, val clear:Int=100, val blur:Int=0, val shade:Int=20,
    val camera:Int=0, val cinema:Boolean=true,
    val accent:Int=0, val shape:Int=0, val weight:Int=1, val edge:Int=68, val steady:Boolean=true
){
    // Default keeps the camera side and layout. Custom values are stored separately.
    fun fixed()=GlassMix16(live=live,camera=camera,cinema=cinema)
    fun fill()=((100-clear.coerceIn(1,100))*255+50)/100
    fun blurRadius(density:Float)=blur.coerceIn(0,100)*.24f*density
    fun highlight()=when(accent){
        in -16777216..-1->accent
        1->0xffffd38b.toInt()
        2->0xff93f4cb.toInt()
        3->0xffdac1ff.toInt()
        else->0xff98e6ff.toInt()
    }
    fun preset(index:Int)=when(index){
        0->copy(live=true,clear=100,blur=0,shade=0)
        1->copy(live=true,clear=100,blur=0,shade=32)
        2->copy(live=true,clear=100,blur=0,shade=62)
        3->copy(live=true,clear=100,blur=46,shade=36)
        else->this
    }
    fun look()=listOf(clear,blur,shade,accent,shape,weight,edge).joinToString(",")
    fun recall(raw:String):GlassMix16{
        val v=raw.split(",").map{it.toIntOrNull()?:return this}
        if(v.size!=7 || v[0] !in 1..100 || v[1] !in 0..100 || v[2] !in 0..85 ||
            (v[3] !in 0..3 && !Rgb18.valid(v[3])) || v[4] !in 0..2 || v[5] !in 0..2 || v[6] !in 0..100)return this
        return copy(live=true,clear=v[0],blur=v[1],shade=v[2],accent=v[3],shape=v[4],weight=v[5],edge=v[6])
    }
    fun shadeAlpha()=shade.coerceIn(0,85)*255/100
}

internal object LensGlass16 {
    fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.workflow.glass16",0)
    private fun defaults(c:Context)=GlassMix16(live=Glass93.get(c,"opacity")!=2 &&
        Glass93.get(c,"contrast")==0 && Glass93.get(c,"power")!=2)
    fun mix(c:Context):GlassMix16 {
        owner(c)?.let{a->Session20.currentOwner(a)?.let{return it.look.active}}
        val p=prefs(c)
        return Glass992.mix(c,if(p.getBoolean("steady19",true))readCustom(c).fixed() else readCustom(c))
    }
    private fun readCustom(c:Context):GlassMix16 {
        val p=prefs(c)
        val base=defaults(c)
        return GlassMix16(p.getBoolean("live",base.live),p.getInt("clear",base.clear).coerceIn(1,100),
            p.getInt("blur",base.blur).coerceIn(0,100),p.getInt("shade",base.shade).coerceIn(0,85),
            p.getInt("camera",base.camera).coerceIn(0,2),p.getBoolean("cinema",base.cinema),
            p.getInt("accent",base.accent).takeIf{it in 0..3 || Rgb18.valid(it)}?:base.accent,p.getInt("shape",base.shape).coerceIn(0,2),
            p.getInt("weight",base.weight).coerceIn(0,2),p.getInt("edge",base.edge).coerceIn(0,100),steady=false)
    }
    fun persist(c:Context,m:GlassMix16,steady:Boolean,quick:String,finder:Finder952){
        // One disk update per Apply. Presets only affect panel fields.
        finder.includeIn(prefs(c).edit()).putBoolean("steady19",steady).putBoolean("live",m.live)
            .putInt("camera",m.camera).putBoolean("cinema",m.cinema).putString("savedLook",quick)
            .putInt("clear",m.clear).putInt("blur",m.blur).putInt("shade",m.shade)
            .putInt("accent",m.accent).putInt("shape",m.shape).putInt("weight",m.weight).putInt("edge",m.edge).apply()
    }
    fun recover(c:Context){
        Finder952().includeIn(prefs(c).edit()).putBoolean("steady19",true).putBoolean("live",true).putBoolean("cinema",true).putInt("camera",0).apply()
        Session20.prefs(c).edit().remove("size").remove("left").remove("pause").apply()
    }
    fun remember(c:Context,front:Boolean){prefs(c).edit().putBoolean("lastFront",front).apply()}
    fun front(c:Context,m:GlassMix16)=m.camera==2 || m.camera==0 && prefs(c).getBoolean("lastFront",false)
    // Read once on resume or edit, never from disk during a viewfinder draw.
    private val fills=WeakHashMap<Activity,Int>()
    fun controlFill(c:Context)=owner(c)?.let{fills[it]}?:0
    private fun reloadFill(a:Activity,m:GlassMix16){
        fills[a]=if(a is DevelopUgandaCameraActivity)Finder952.active(a).buttonAlpha else if(m.live)m.fill() else 0
    }
    private val resumed=WeakHashMap<Activity,Boolean>()
    fun active(a:Activity)=resumed[a]==true && !a.isFinishing && !a.isDestroyed
    fun pane(a:Activity)=a.findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0) as? LensPane16
    fun resume(a:Activity,on:Boolean){
        if(on)resumed[a]=true else resumed.remove(a)
        if(on)reloadFill(a,mix(a))
        pane(a)?.sync()
    }

    fun activeOwner992(context:Context)=owner(context)?.let{Session20.current==null && (CameraPreviewStyle.cameraContext(it)||it is Cinema94||pane(it)!=null)}==true
    private fun owner(context:Context):Activity?{
        var c=context
        while(c is ContextWrapper){
            if(c is Activity)return c
            val base=c.baseContext?:break
            if(base===c)break
            c=base
        }
        return null
    }

    // Shared by platform and AppCompat camera tool sheets. A modal uses the host's feed.
    fun dialog(w:Window?){
        w?:return
        val a=owner(w.context)?:return
        val pane=pane(a)
        if(pane==null && !CameraPreviewStyle.cameraContext(a) && a !is Cinema94)return
        val m=mix(a)
        if(!m.live)return
        val decor=w.decorView
        w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        w.setDimAmount(Finder952.sheet(m,pane!=null))
        if(Build.VERSION.SDK_INT>=31){
            w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            if(pane==null && m.blur>0 && Glass93.budget(a)!=2 &&
                a.windowManager.isCrossWindowBlurEnabled){
                w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                w.attributes=w.attributes.apply{blurBehindRadius=m.blurRadius(a.resources.displayMetrics.density).toInt().coerceAtLeast(1)}
            }
        }
        val body=decor.findViewById<View>(android.R.id.content)?:return
        decor.post{if(decor.isAttachedToWindow){
            GlassSurface16.paint(body,m)
            Glass992.active(a)?.let{body.background=Glass992.face(a,it,"menus")}
        }}
        if(pane!=null)cover(pane,decor)
    }

    fun cover(pane:LensPane16,decor:View){
        // An immediate dismiss can happen before the first frame. In that case
        // Android never attaches or detaches the decor, so it must not hide the page.
        val observer=object:View.OnAttachStateChangeListener{
            private var covered=false
            override fun onViewAttachedToWindow(v:View){
                if(!covered){
                    covered=true
                    pane.cover(1)
                }
            }
            override fun onViewDetachedFromWindow(v:View){
                v.removeOnAttachStateChangeListener(this)
                if(covered){
                    covered=false
                    pane.cover(-1)
                }
            }
        }
        decor.addOnAttachStateChangeListener(observer)
        if(decor.isAttachedToWindow)observer.onViewAttachedToWindow(decor)
    }

    fun plate(c:Context,alpha:Int,button:Boolean,m:GlassMix16,active:Boolean=false)=GradientDrawable().apply{
        val d=c.resources.displayMetrics.density
        cornerRadius=d*when(m.shape){1->if(button)12f else 14f;2->4f;else->if(button)26f else 20f}
        setColor(if(active)Color.argb(alpha,19,82,103) else Color.argb(alpha,6,16,28))
        val width=when(m.weight){0->.52f;2->1.65f;else->.92f}
        val edgeInk=if(active)m.highlight() else if(m.accent==0)0xffacc7dc.toInt() else m.highlight()
        val strength=if(active)255 else m.edge*(if(button)255 else 172)/100
        setStroke(((width+if(active).52f else 0f)*d+.5f).toInt().coerceAtLeast(1),
            (edgeInk and 0xffffff) or (strength shl 24))
    }

    private var sheet=java.lang.ref.WeakReference<Dialog>(null)
    internal val editor:Dialog? get()=sheet.get()
    // Keep the draft in this process only. No view, bitmap or callback crosses a recreated Activity.
    private var pending:Pair<String,Session20>?=null
    fun destroying(a:Activity){
        val s=Session20.currentOwner(a)?:return
        if(a.isChangingConfigurations){
            val saved=a.javaClass.name to s
            pending=saved
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({if(pending===saved)pending=null},30000)
        }
        Spectrum18.editor?.dismiss()
        editor?.dismiss()
    }
    fun restored(a:Activity){
        val record=pending?:return
        if(record.first!=a.javaClass.name)return
        pending=null
        a.window.decorView.post{
            if(!a.isDestroyed && !a.isFinishing)openEditor(a,record.second.selected,record.second){
                if(a is Cinema94)a.restyle20() else a.window.decorView.invalidate()
            }
        }
    }
    private fun bounds992(a:Activity){a.window.decorView.post{if(!a.isFinishing&&!a.isDestroyed)ThemeStudio992(a).show()}}
    fun show(a:Activity,focus:Slot17?=null,after:()->Unit={})=openEditor(a,focus,null,after)
    private fun openEditor(a:Activity,focus:Slot17?,resume:Session20?,after:()->Unit){
        if(a.isFinishing || a.isDestroyed || editor?.isShowing==true)return
        val d=Dialog(a)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val pane=pane(a)
        val win=d.window?:return
        val density=a.resources.displayMetrics.density
        fun px(n:Int)=(n*density+.5f).toInt()
        fun box()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        val card=box().apply{tag="lens16.card";setPadding(px(14),px(11),px(14),px(9))}
        val body=box()
        val scroll=ScrollView(a).apply{addView(body);isVerticalScrollBarEnabled=false}
        fun label(value:String,size:Float=15f)=TextView(a).apply{
            text=value;textSize=size;setTextColor(Color.WHITE)
            background=GlassInk17(this)
            typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            gravity=Gravity.CENTER_VERTICAL;setPadding(px(4),px(3),px(4),px(3))
        }
        fun row(parent:LinearLayout)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;parent.addView(it,-1,-2)}
        var m=mix(a)
        val initial=m
        val refreshers=mutableListOf<()->Unit>()
        val status=label("",13f)
        val choices=mutableListOf<Pair<TextView,()->Boolean>>()
        val session=Session20.open(a,if(Glass992.active(a)==null)readCustom(a)else m,m.steady,prefs(a).getString("savedLook","").orEmpty())
        val baseline=session.look
        if(resume!=null){session.resume(resume);m=session.look.active}
        scroll.setOnScrollChangeListener{_,_,y,_,_->session.position=y}
        val home=a.window.decorView.findViewWithTag<ScrollView>("du20.workflowScroll")
        val homeScroll=home?.scrollY?:0
        var accepted=false
        val positions=IntArray(4)
        var resize:()->Unit={}
        var tab=resume?.page?:if(focus==null)0 else 3
        session.page=tab
        var comparing=false
        fun state(){
            val hint=when{
                !m.live->"Original panels"
                comparing->"Clear view  ·  Release to return"
                pane!=null->pane.status
                a is Cinema94->"Cinematic  ·  Layout applies on Apply"
                else->"Shooting view stays sharp"
            }
            val limited=when{
                Build.VERSION.SDK_INT<31->"Blur needs Android 12"
                m.blur>0 && Glass93.budget(a)==2->"Blur paused to save power"
                else->""
            }
            status.text=if(limited.isBlank())hint else "$hint  ·  $limited"
        }
        var lastPlate:GlassMix16?=null
        var lastTab=-1
        fun render(){
            val look=if(comparing)m.preset(0) else m
            val alpha=if(look.live)look.fill() else 255
            val paintChanged=lastPlate?.let{it.live!=look.live || it.clear!=look.clear || it.accent!=look.accent ||
                it.weight!=look.weight || it.edge!=look.edge || it.shape!=look.shape}?:true
            if(paintChanged)card.background=if(look.live)ColorDrawable(Color.TRANSPARENT) else plate(a,alpha,false,look)
            for((v,selected) in choices){
                val active=selected()
                if(paintChanged || active!=v.isSelected || lastTab!=tab){
                    v.isSelected=active
                    val colour=if(v.tag.toString().startsWith("lens16.tone"))look.copy(accent=v.tag.toString().last().digitToInt()) else look
                    v.background=LayerDrawable(arrayOf(plate(a,alpha,true,colour,active),GlassInk17(v)))
                    v.setTextColor(if(active || colour!==look)colour.highlight() else Color.WHITE)
                }
            }
            lastPlate=look;lastTab=tab
            win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            win.setDimAmount(Finder952.sheet(look,pane!=null))
            status.setTextColor(look.highlight())
            refreshers.forEach{it()}
            state()
        }
        fun display(){
            comparing=false
            m=session.look.active
            resize()
            reloadFill(a,m)
            a.window.decorView.invalidate()
            pane?.sync(m)
            (a as? DevelopUgandaCameraActivity)?.applyFinderShade19()
            render()
        }
        fun change(value:GlassMix16,steady:Boolean=false){
            val raw=if(steady)session.look.raw.copy(live=value.live,camera=value.camera,cinema=value.cinema)
                else value.copy(steady=false)
            session.update(session.look.copy(raw=raw,steady=steady))
            display()
        }
        fun LinearLayout.key(id:String,name:String,selected:()->Boolean={false},fn:()->Unit):TextView{
            val b=label(name,14f).apply{
                tag="lens16.$id";gravity=Gravity.CENTER;isFocusable=true;minHeight=px(48)
                maxLines=2
                if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(11,14,1,android.util.TypedValue.COMPLEX_UNIT_SP)
                setOnClickListener{WorkflowTouch.action(it);fn()}
            }
            choices.add(b to selected)
            addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(px(3),px(3),px(3),px(3))})
            return b
        }
        val header=row(card)
        val heading=box().apply{
            addView(label("Camera glass",22f))
            addView(status)
        }
        header.addView(heading,LinearLayout.LayoutParams(0,-2,1.75f))
        val power=LinearLayout(a)
        header.addView(power,LinearLayout.LayoutParams(0,-2,1.15f))
        power.key("on","Live",{m.live}){change(m.copy(live=true),m.steady)}
        power.key("off","Off",{!m.live}){change(m.copy(live=false),m.steady)}

        val tabs=row(card)
        val pages=List(4){box().also{body.addView(it,-1,-2)}}
        val view=pages[0];val style=pages[1];val camera=pages[2]
        for((i,n) in listOf("View","Style","Camera","Cards").withIndex()){
            tabs.key("tab$i",n,{tab==i}){
                positions[tab]=scroll.scrollY
                tab=i;session.page=i
                Walk95.advance(a,win.decorView,n)
                render()
                scroll.post{scroll.scrollTo(0,positions[tab])}
            }
            refreshers.add{pages[i].visibility=if(i==tab)View.VISIBLE else View.GONE}
        }
        card.addView(scroll,LinearLayout.LayoutParams(-1,-2,1f))
        fun section(parent:LinearLayout,name:String){
            val t=label(name,12f).apply{
                letterSpacing=.1f
                setPadding(px(6),px(12),px(4),px(5))
            }
            parent.addView(t)
            refreshers.add{t.setTextColor(m.highlight())}
        }
        fun slider(page:LinearLayout,id:String,name:String,low:Int,high:Int,read:()->Int,write:(Int)->GlassMix16){
            val title=row(page)
            val t=label("",16f).apply{gravity=Gravity.END or Gravity.CENTER_VERTICAL;typeface=Typeface.MONOSPACE}
            title.setPadding(0,px(7),0,0)
            title.addView(label(name),LinearLayout.LayoutParams(0,-2,1f))
            title.addView(t,-2,-2)
            val bar=SeekBar(a).apply{
                tag="lens16.$id";contentDescription=name;max=high-low
                progressBackgroundTintList=android.content.res.ColorStateList.valueOf(0x92dde9f4.toInt())
            }
            page.addView(bar,-1,px(48))
            var updating=false
            refreshers.add{
                updating=true
                t.text="${read()}%"
                bar.contentDescription="$name, ${read()} percent"
                t.setTextColor(m.highlight())
                if(bar.progressTintList?.defaultColor!=m.highlight()){
                    bar.progressTintList=android.content.res.ColorStateList.valueOf(m.highlight())
                    bar.thumbTintList=bar.progressTintList
                }
                bar.progress=read()-low
                bar.isEnabled=id!="blur" || Build.VERSION.SDK_INT>=31
                updating=false
            }
            bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(s:SeekBar){session.begin()}
                override fun onStopTrackingTouch(s:SeekBar){session.dragging=false}
                override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){
                    if(updating)return
                    if(id=="finder" || id=="keys"){
                        val f=session.value.finder
                        session.set(session.value.copy(finder=if(id=="finder")f.copy(dim=p+low) else f.copy(fill=p+low)))
                        display()
                    }else change(write(p+low).copy(live=true))
                }
            })
        }
        section(view,"APPEARANCE")
        row(view).key("studio992","Glass studio   /   Themes & colours"){
            d.dismiss()
            bounds992(a)
        }
        row(view).apply{
            key("default19","Default",{m.steady}){change(m.copy(live=true),true)}
            key("custom19","Custom",{!m.steady}){change(session.look.raw.copy(live=true))}
        }
        view.addView(label("These settings affect open panels. For the viewfinder and camera buttons, choose Camera.",13f))
        section(view,"QUICK LOOKS")
        row(view).apply{
            for((i,n) in listOf("Clear","Studio","Sun","Frost").withIndex()){
                key("look$i",n,{!m.steady && m==m.preset(i)}){change(m.preset(i))}.isEnabled=i!=3||Build.VERSION.SDK_INT>=31
            }
        }
        slider(view,"clear","Panel transparency",1,100,{m.clear}){m.copy(clear=it)}
        slider(view,"shade","Panel background dimming",0,85,{m.shade}){m.copy(shade=it)}
        slider(view,"blur","Workflow blur",0,100,{m.blur}){m.copy(blur=it)}
        val compare=row(view).key("compare","Hold for clear view",{comparing}){}
        fun compareNow(on:Boolean){
            if(!m.live || comparing==on)return
            comparing=on
            pane?.sync(if(on)m.preset(0) else m)
            render()
        }
        compare.setOnClickListener{compareNow(!comparing)}
        compare.setOnTouchListener{v,event->
            when(event.actionMasked){
                MotionEvent.ACTION_DOWN->{v.parent.requestDisallowInterceptTouchEvent(true);compareNow(true)}
                MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_UP->{v.parent.requestDisallowInterceptTouchEvent(false);compareNow(false)}
            }
            true
        }
        refreshers.add{compare.isEnabled=m.live;compare.alpha=if(m.live)1f else .6f}
        section(style,"ACCENT")
        row(style).apply{
            for((i,n) in listOf("Ice","Gold","Mint","Lilac").withIndex())
                key("tone$i",n,{m.accent==i}){change(m.copy(live=true,accent=i))}
        }
        row(style).key("spectrum","Custom accent  ·  Spectrum or picture",{Rgb18.valid(m.accent)}){
            Spectrum18.open(a,"Accent",m.highlight()){change(m.copy(live=true,accent=it))}
        }
        section(style,"CORNERS")
        row(style).apply{
            for((i,n) in listOf("Capsule","Soft","Square").withIndex())
                key("shape$i",n,{m.shape==i}){change(m.copy(live=true,shape=i))}
        }
        section(style,"OUTLINE")
        row(style).apply{
            for((i,n) in listOf("Fine","Regular","Bold").withIndex())
                key("weight$i",n,{m.weight==i}){change(m.copy(live=true,weight=i))}
        }
        slider(style,"edge","Outline strength",0,100,{m.edge}){m.copy(edge=it)}
        val memory=row(style)
        memory.key("save","Save look"){
            session.set(session.value.copy(quick=m.look()))
            a.notice20("Quick look ready · tap Apply to keep")
            render()
        }
        val recall=memory.key("recall","Use saved look"){change(m.recall(session.value.quick))}
        refreshers.add{recall.isEnabled=session.value.quick.isNotEmpty();recall.alpha=if(recall.isEnabled)1f else .55f}
        row(view).key("library","My looks   ·   Save, import or export"){library20(a,session,::display)}
        row(style).key("library2","My looks   ·   Save, import or export"){library20(a,session,::display)}
        section(camera,"MAIN CAMERA")
        camera.addView(label("The viewfinder keeps its own brightness when a panel closes. These controls only affect the display.",14f))
        slider(camera,"finder","Viewfinder dimming",0,85,{session.value.finder.dim}){m}
        slider(camera,"keys","Camera button fill",0,100,{session.value.finder.fill}){m}
        row(camera).apply{
            key("rings952","App rings",{session.value.finder.rings}){
                val f=session.value.finder
                session.set(session.value.copy(finder=f.copy(rings=!f.rings)));display()
            }
            key("reset952","Reset camera"){session.set(session.value.copy(finder=Finder952()));display()}
        }
        section(camera,"WORKFLOW CONTROLS")
        row(camera).apply{
            listOf("Auto","Compact","Large").forEachIndexed{i,name->
                key("size$i",name,{session.look.layout==i}){session.update(session.look.copy(layout=i));display()}
            }
        }
        row(camera).apply{
            key("left","Left hand",{session.look.left}){session.update(session.look.copy(left=true));display()}
            key("right","Right hand",{!session.look.left}){session.update(session.look.copy(left=false));display()}
        }
        row(camera).apply{
            key("pause","Pause readings",{session.look.pause}){session.update(session.look.copy(pause=!session.look.pause));display()}
            if(pane!=null)key("retry","Retry camera"){pane.retry()}
        }
        section(camera,"WORKFLOW CAMERA")
        row(camera).apply{
            for((i,n) in listOf("Follow","Rear","Front").withIndex())
                key("lens$i",n,{m.camera==i}){change(m.copy(live=true,camera=i),m.steady)}
        }
        camera.addView(label("Follow uses the last front or rear camera you used.",14f))
        section(camera,"CINEMATIC LAYOUT")
        row(camera).apply{
            key("split","Split view",{!m.cinema}){change(m.copy(cinema=false),m.steady)}
            key("overlay","Overlay",{m.cinema}){change(m.copy(live=true,cinema=true),m.steady)}
        }
        camera.addView(label("Overlay puts the controls over the viewfinder. The recorded picture stays clean.",14f))
        val cards=CardEditor17(a,pages[3],focus,{m}){display()}
        refreshers.add{if(tab==3)cards.refresh()}
        row(card).apply{
            val undo=key("undo","Undo"){session.travel(true);display()}
            val redo=key("redo","Redo"){session.travel(false);display()}
            refreshers.add{
                undo.isEnabled=session.undo;redo.isEnabled=session.redo
                undo.alpha=if(session.undo)1f else .56f;redo.alpha=if(session.redo)1f else .56f
            }
            key("reset","Restore"){
                session.update(session.look.copy(layout=0,left=false,pause=false,steady=true,
                    raw=session.look.raw.copy(live=true,camera=0,cinema=true)))
                display()
            }
        }
        row(card).apply{
            key("cancel","Cancel"){d.dismiss()}
            key("done","Apply",{true}){accepted=true;d.dismiss()}
        }
        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.setContentView(card)
        LiveCoach.placeInHeader(a,win,header)
        // Keep the native camera visible while the editor is open. Stacked controls
        // would otherwise be visible behind transparent buttons.
        val cinema=a.window.decorView.findViewWithTag<View>("cine94.overlay")
        val previousAlpha=cinema?.alpha
        val bounds=a.window.decorView
        resize={
            val st=DevelopUgandaResponsiveDeviceLayout.state(a)
            val vertical=st.foldAxis==DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL
            val hinge=st.foldBounds
            val width=bounds.width.takeIf{it>0}?:a.resources.displayMetrics.widthPixels
            val left=session.look.left
            val divide=width>px(680) || vertical && hinge!=null
            val room=if(hinge!=null&&vertical) (if(left)hinge.left else width-hinge.right)-px(8)
                else if(divide)width/2 else (width*.96f).toInt()
            val low=hinge!=null&&!vertical&&bounds.height-hinge.bottom>px(310)
            win.setGravity((if(low)Gravity.BOTTOM else Gravity.CENTER_VERTICAL) or
                (if(left)Gravity.LEFT else Gravity.RIGHT))
            win.setLayout(minOf(px(440),room.coerceAtLeast(minOf(width,px(260)))),if(low)bounds.height-hinge!!.bottom-px(6) else -2)
        }
        val resizeListener=View.OnLayoutChangeListener{_,_,_,r,b,_,_,oldR,oldB->if(r!=oldR||b!=oldB)resize()}
        val observer=DevelopUgandaResponsiveDeviceLayout.observe(a){resize()}
        bounds.addOnLayoutChangeListener(resizeListener)
        d.setOnDismissListener{
            if(editor===d)sheet.clear()
            observer.close()
            bounds.removeOnLayoutChangeListener(resizeListener)
            Session20.close(a,session,accepted)
            if(accepted && (session.look.raw!=baseline.raw||session.look.steady!=baseline.steady) && Glass992.active(a)!=null){
                val v=session.look.active
                Glass992.save(a,Glass992.current(a).edit("buttons",v.clear).edit("shade",v.shade)
                    .edit("blur",v.blur).edit("light",v.edge).edit("edge",v.highlight() and 0xffffff))
            }
            m=if(accepted)mix(a) else initial
            reloadFill(a,m)
            pane?.sync(m)
            (a as? DevelopUgandaCameraActivity)?.applyFinderShade19()
            Controls952.paint(a.window.decorView,Controls952.enabled(a))
            a.window.decorView.invalidate()
            if(accepted && baseline.layout!=session.look.layout)pane?.resizeKeys20()
            pane?.notifyStatus=null
            if(cinema!=null && previousAlpha!=null)cinema.alpha=previousAlpha
            home?.post{home.scrollTo(0,homeScroll)}
            if(accepted && baseline!=session.look && !a.isFinishing && !a.isDestroyed)after()
        }
        if(Build.VERSION.SDK_INT>=28)win.attributes=win.attributes.apply{
            layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
        }
        if(!SignalLights.motion(a))win.setWindowAnimations(0)
        d.show()
        win.decorView.post{if(d.isShowing)LiveCoach.attachWindow(a,win.decorView as android.widget.FrameLayout)}
        cinema?.alpha=0f
        sheet=java.lang.ref.WeakReference(d)
        if(pane!=null){cover(pane,win.decorView);pane.notifyStatus={state()}}
        resize()
        if(resume!=null){
            display()
            scroll.post{scroll.scrollTo(0,resume.position)}
        }else render()
    }
}

/** The viewfinder uses a dark stroke around white glyphs. Preserve the original
 * TextView, its line layout and its touch handling. Never fill the space behind it. */
internal class GlassInk17(private val label:TextView):Drawable(){
    private val ink=android.text.TextPaint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas:Canvas){
        val lines=label.layout?:return
        if(!label.isEnabled || lines.lineCount==0 || lines.text.isEmpty() ||
            lines.text is android.text.Spanned || label.isTextSelectable)return
        ink.set(label.paint)
        ink.color=if(androidx.core.graphics.ColorUtils.calculateLuminance(label.currentTextColor)<.25)0xf4ffffff.toInt()else 0xec06121c.toInt()
        ink.style=Paint.Style.STROKE
        ink.strokeJoin=Paint.Join.ROUND
        ink.strokeWidth=label.resources.displayMetrics.density*1.2f
        val save=canvas.save()
        canvas.translate(label.compoundPaddingLeft.toFloat()-label.scrollX,
            label.totalPaddingTop.toFloat()-label.scrollY)
        canvas.clipRect(0,0,lines.width,lines.height)
        for(i in 0 until lines.lineCount){
            if(lines.getEllipsisCount(i)!=0 || lines.getParagraphDirection(i)<0)continue
            val start=lines.getLineStart(i)
            val end=lines.getLineVisibleEnd(i)
            if(end>start)canvas.drawText(lines.text,start,end,lines.getLineLeft(i),
                lines.getLineBaseline(i).toFloat(),ink)
        }
        canvas.restoreToCount(save)
    }
    override fun setAlpha(alpha:Int){}
    override fun setColorFilter(filter:ColorFilter?){}
    @Deprecated("Deprecated in Android") override fun getOpacity()=PixelFormat.TRANSLUCENT
}

/** Only panel paint changes. Labels, hit targets, sliders and custom meters stay opaque. */
internal object GlassSurface16 {
    private class Saved(val v:View){
        var original=v.background
        var glass:Drawable?=null
        var mix:GlassMix16?=null
        var theme:Crystal992?=null
        var version=-1
        val label=v as? TextView
        var recolored=false
        val colors=label?.textColors
        fun set(d:Drawable?){
            val l=v.paddingLeft;val t=v.paddingTop;val r=v.paddingRight;val b=v.paddingBottom
            v.background=d
            if(l!=v.paddingLeft||t!=v.paddingTop||r!=v.paddingRight||b!=v.paddingBottom)v.setPadding(l,t,r,b)
        }
        fun restore(){
            if(glass!=null && v.background===glass)set(original)
            if(colors!=null && recolored && label?.currentTextColor==Color.WHITE)label.setTextColor(colors)
            v.setTag(R.id.lens_glass_original,null)
        }
    }
    fun paint(v:View,m:GlassMix16?){
        if(v.tag=="du.task992"||v.tag=="crystal992")return
        if(v is SeekBar&&m?.live==true)Glass992.active(v.context)?.let{Glass992.bar(v,it)}
        if(v is PreviewView||v is SurfaceView||v is TextureView||v is ImageView||
            v is ProgressBar||v is CompoundButton||v is Spinner||
            v.tag=="appearanceSample16"||v.tag=="cine94.island99"||v.tag=="cine94.record"||v.tag=="cine94.deck")return
        val slot=Cards17.slot(v)
        val theme=if(m!=null&&m.live&&Session20.current==null)Glass992.active(v.context)else null
        val previous=v.getTag(R.id.lens_glass_original) as? Saved
        if(m==null || !m.live){
            if(v is TextView)Glass992.type(v,null)
            previous?.restore()
        }
        else if(slot!=null || v is TextView || (v is ViewGroup || v is Stage88) && v.background!=null){
            val s=previous?:Saved(v).also{v.setTag(R.id.lens_glass_original,it)}
            if(v is TextView && previous==null){
                if(androidx.core.graphics.ColorUtils.calculateLuminance(v.currentTextColor)<.22){s.recolored=true;v.setTextColor(Color.WHITE)}
            }
            val old=v.background
            val trace=v is TextView && v !is StageTab59 && v !is EditText
            if(v.tag!="cine94.overlay" && (old!=null || trace || slot!=null) && (old!==s.glass || s.mix!=m || s.theme!==theme || slot!=null && s.version!=Cards17.version)){
                if(old!==s.glass)s.original=old
                s.mix=m;s.theme=theme
                if(v is TextView&&trace)Glass992.type(v,theme)
                val button=v is TextView || v.isClickable
                s.version=Cards17.version
                val local=slot?.let{Cards17.read(v.context);Cards17.pick(it,m)}
                val bg=when{
                    slot!=null&&theme!=null&&Cards17.custom(slot.id)==null&&Cards17.custom(slot.base)==null->
                        Glass992.control(v,theme,if(slot.key)"buttons" else "cards",v.isSelected)
                    slot==null&&theme!=null&&v is TextView&&v.isClickable&&v !is EditText&&v !is StageTab59->
                        Glass992.control(v,theme,"buttons",v.isSelected)
                    slot!=null && m.steady->LensGlass16.plate(v.context,0,true,m,v.isSelected)
                    local!=null && slot!=null->Cards17.drawable(v,slot,local,m)
                    v is TextView && v.isClickable && m.steady && v !is EditText && v !is StageTab59->
                        ToolFace60(v).apply{buttonFill952=m.fill()}
                    s.original==null->null
                    // A group, scroll container or section is never a card.
                    v is ViewGroup && slot==null->ColorDrawable(Color.TRANSPARENT)
                    !button->ColorDrawable(Color.TRANSPARENT)
                    else->StateListDrawable().apply{
                        val active=LensGlass16.plate(v.context,m.fill(),true,m,true)
                        for(attr in intArrayOf(android.R.attr.state_pressed,android.R.attr.state_selected,android.R.attr.state_focused,android.R.attr.state_activated))
                            addState(intArrayOf(attr),active)
                        addState(intArrayOf(),LensGlass16.plate(v.context,m.fill(),true,m))
                    }
                }
                val result=if(trace&&theme?.on("halo")!=false){
                    val ink=GlassInk17(v as TextView)
                    if(bg==null)ink else LayerDrawable(arrayOf(bg,ink))
                }else bg
                s.glass=result
                s.set(result)
            }
        }
        if(v is ViewGroup)for(i in 0 until v.childCount)paint(v.getChildAt(i),m)
    }
}

/** Explicit camera settings hosts only. No microphone, recording use case, snapshot or global unbind. */
internal class LensPane16(private val a:Activity,private val page:View):FrameLayout(a),LifecycleOwner{
    fun page992()=page
    private var events=LifecycleRegistry(this)
    override val lifecycle:Lifecycle get()=events
    private val lens=FrameLayout(a)
    private val tint=View(a)
    private var provider:ProcessCameraProvider?=null
    private var deviceState:LiveData<CameraState>?=null
    private var held=false
    private var use:Preview?=null
    private var viewer:PreviewView?=null
    private var direction:Boolean?=null
    private var ticket=0
    var streaming=false
        private set
    var notifyStatus:(()->Unit)?=null
    var status="Camera paused"
        private set(value){if(field!=value){field=value;notifyStatus?.invoke()}}
    private var covers=0
    private var config=LensGlass16.mix(a)
    private var applied:GlassMix16?=null
    private var radius=0f
    init{
        setBackgroundColor(0xff08121d.toInt())
        addView(lens,-1,-1);addView(tint,-1,-1);addView(page,-1,-1)
        events.currentState=Lifecycle.State.CREATED
    }
    val usesGlass get()=applied!=null
    val controlsVisible get()=covers==0 && page.isShown && page.alpha==1f
    fun cover(delta:Int){
        covers=(covers+delta).coerceAtLeast(0)
        page.alpha=if(covers>0)0f else 1f
        if(covers==0){dirty=true;GlassSurface16.paint(page,applied)}
    }
    fun resizeKeys20(){
        val mode=Session20.size(a)
        fun visit(v:View){
            if(v.tag?.toString()?.startsWith("wf59_")==true && v is TextView)sizeKey20(v,mode)
            if(v is ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))
        }
        visit(page)
    }
    fun retry(){direction=null;sync()}
    internal var callBusy:()->Boolean={ModeFaces.session()!=null||IslandAppCallState.current84()?.active()==true}
    private val watch=object:Runnable{
        override fun run(){
            if(isAttachedToWindow && LensGlass16.active(a))sync(config)
        }
    }
    // Resolve live text and button updates before drawing. Posting a frame later
    // lets Android display the original opaque controls in between.
    private var dirty=true
    private val beforeDraw=ViewTreeObserver.OnPreDrawListener{
        if(dirty && covers==0 && applied!=null){
            dirty=false
            GlassSurface16.paint(page,applied)
        }
        true
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(beforeDraw)
        if(events.currentState==Lifecycle.State.DESTROYED){
            events=LifecycleRegistry(this)
            events.currentState=Lifecycle.State.CREATED
        }
        sync()
    }
    override fun onDetachedFromWindow(){
        if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(beforeDraw)
        removeCallbacks(watch)
        stop("Camera paused")
        events.currentState=Lifecycle.State.DESTROYED
        super.onDetachedFromWindow()
    }
    override fun onLayout(changed:Boolean,l:Int,t:Int,r:Int,b:Int){
        super.onLayout(changed,l,t,r,b)
        dirty=true
    }
    private fun style(m:GlassMix16?){
        if(applied==m && (m==null || (Glass93.budget(a)==2 || Build.VERSION.SDK_INT<31 || m.blur==0) && radius==0f))return
        if(applied!=m && covers==0)GlassSurface16.paint(page,m)
        if(applied!=null && m==null && covers>0)GlassSurface16.paint(page,null)
        applied=m
        val theme=Glass992.active(a)
        val shade=Color.argb(m?.shadeAlpha()?:0,1,9,18)
        tint.setBackgroundColor(if(theme==null||m==null)shade else androidx.core.graphics.ColorUtils.compositeColors(
            androidx.core.graphics.ColorUtils.setAlphaComponent(theme.col("base"),theme.opacity("panels")),shade))
        if(Build.VERSION.SDK_INT>=31){
            val target=if(m==null || Glass93.budget(a)==2)0f else m.blurRadius(resources.displayMetrics.density)
            if(radius!=target){
                radius=target
                lens.setRenderEffect(if(target>0)RenderEffect.createBlurEffect(target,target,Shader.TileMode.CLAMP) else null)
            }
        }
    }
    private fun stop(reason:String){
        ticket++
        deviceState?.removeObservers(this)
        deviceState=null;held=false
        viewer?.previewStreamState?.removeObservers(this)
        viewer=null
        use?.let{provider?.unbind(it)}
        use=null;direction=null;streaming=false
        if(events.currentState.isAtLeast(Lifecycle.State.STARTED))events.currentState=Lifecycle.State.CREATED
        lens.removeAllViews()
        status=reason
    }
    fun sync(m:GlassMix16=LensGlass16.mix(a)){
        config=m
        // Only an explicit Off changes the visual theme. CameraX IDLE, pause,
        // permission loss and thermal events release hardware independently.
        style(m.takeIf{it.live})
        removeCallbacks(watch)
        if(!isAttachedToWindow || !LensGlass16.active(a) || !m.live){
            stop(if(!m.live)"Off" else "Camera paused")
            return
        }
        if(a.checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            stop("Allow Camera in Android app permissions")
            return
        }
        postDelayed(watch,4000)
        // Restore the decorative view on a fresh, safe reading. Never rely on a timer alone.
        if(Build.VERSION.SDK_INT>=29){
            val level=RecordPressure9721.read(a)
            val paused=status=="Preview paused · high device temperature"
            if(RecordPressure9721.reduceExtras(level)||(paused&&level<0)){
                if(direction!=null||!paused)stop("Preview paused · high device temperature")
                return
            }
        }
        if(callBusy()){
            stop("Camera paused during a call or recording")
            return
        }
        val front=LensGlass16.front(a,m)
        if(direction==front)return
        stop("Opening camera…")
        direction=front
        val id=ticket
        events.currentState=Lifecycle.State.RESUMED
        val future=try{ProcessCameraProvider.getInstance(a.applicationContext)}catch(e:Exception){
            stop("Camera unavailable")
            direction=front
            return
        }
        future.addListener({
            if(ticket==id && isAttachedToWindow && LensGlass16.active(a))try{
                val p=future.get()
                provider=p
                val selector=if(front)CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val view=PreviewView(a).apply{
                    implementationMode=PreviewView.ImplementationMode.COMPATIBLE
                    scaleType=PreviewView.ScaleType.FILL_CENTER
                }
                viewer=view
                lens.addView(view,-1,-1)
                @Suppress("DEPRECATION")
                val feed=Preview.Builder().setTargetResolution(android.util.Size(640,360)).build()
                use=feed
                feed.setSurfaceProvider(view.surfaceProvider)
                view.previewStreamState.observe(this){state->
                    if(id==ticket){
                        streaming=state==PreviewView.StreamState.STREAMING
                        if(streaming)status=(if(front)"Front" else "Rear")+"  ·  Preview only"
                        else if(!held)status="Waiting for camera"
                    }
                }
                val camera=p.bindToLifecycle(this,selector,feed)
                deviceState=camera.cameraInfo.cameraState
                deviceState?.observe(this){state->
                    if(id==ticket){
                        val error=state.error?.code
                        if(error==CameraState.ERROR_CAMERA_IN_USE || error==CameraState.ERROR_MAX_CAMERAS_IN_USE){
                            held=true
                            status="Camera busy  ·  Close the other camera, then retry"
                        }else if(state.type==CameraState.Type.OPEN)held=false
                    }
                }
            }catch(e:Exception){
                stop("Camera unavailable  ·  Choose another lens")
                direction=front // Retry on a new selection or resume, never in a tight loop.
            }
        },ContextCompat.getMainExecutor(a))
    }
}
