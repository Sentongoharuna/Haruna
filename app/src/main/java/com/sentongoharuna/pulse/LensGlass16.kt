package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.os.PowerManager
import android.view.*
import android.widget.*
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import java.util.WeakHashMap

internal data class GlassMix16(
    val live:Boolean=true, val clear:Int=100, val blur:Int=0, val shade:Int=0,
    val camera:Int=0, val cinema:Boolean=true
){
    fun fill()=((100-clear.coerceIn(1,100))*255+50)/100
    fun blurRadius(density:Float)=blur.coerceIn(0,100)*.24f*density
    fun shadeAlpha()=shade.coerceIn(0,85)*255/100
}

internal object LensGlass16 {
    private fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.workflow.glass16",0)
    private fun defaults(c:Context)=GlassMix16(live=Glass93.get(c,"opacity")!=2 &&
        Glass93.get(c,"contrast")==0 && Glass93.get(c,"power")!=2)
    fun mix(c:Context):GlassMix16 {
        val p=prefs(c)
        val base=defaults(c)
        return GlassMix16(p.getBoolean("live",base.live),p.getInt("clear",base.clear).coerceIn(1,100),
            p.getInt("blur",base.blur).coerceIn(0,100),p.getInt("shade",base.shade).coerceIn(0,85),
            p.getInt("camera",base.camera).coerceIn(0,2),p.getBoolean("cinema",base.cinema))
    }
    fun remember(c:Context,front:Boolean){prefs(c).edit().putBoolean("lastFront",front).apply()}
    fun front(c:Context,m:GlassMix16)=m.camera==2 || m.camera==0 && prefs(c).getBoolean("lastFront",false)
    // Read once on resume or edit, never from disk during a viewfinder draw.
    var controlFill=0
        private set
    private fun reloadFill(c:Context,m:GlassMix16){
        controlFill=if(m.live && prefs(c).contains("clear"))m.fill() else 0
    }
    private val resumed=WeakHashMap<Activity,Boolean>()
    fun active(a:Activity)=resumed[a]==true && !a.isFinishing && !a.isDestroyed
    fun pane(a:Activity)=a.findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0) as? LensPane16
    fun resume(a:Activity,on:Boolean){
        if(on)resumed[a]=true else resumed.remove(a)
        if(on && CameraPreviewStyle.cameraContext(a))reloadFill(a,mix(a))
        pane(a)?.sync()
    }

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
        w.setBackgroundDrawable(plate(a,m.fill(),false))
        w.setDimAmount(if(pane!=null)0f else m.shade/100f)
        if(Build.VERSION.SDK_INT>=31){
            w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            if(pane==null && m.blur>0 && Glass93.budget(a)!=2 &&
                a.windowManager.isCrossWindowBlurEnabled){
                w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                w.attributes=w.attributes.apply{blurBehindRadius=m.blurRadius(a.resources.displayMetrics.density).toInt().coerceAtLeast(1)}
            }
        }
        val body=decor.findViewById<View>(android.R.id.content)?:return
        decor.post{if(decor.isAttachedToWindow)GlassSurface16.paint(body,m)}
        if(pane!=null)cover(pane,decor)
    }

    private fun cover(pane:LensPane16,decor:View){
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

    fun plate(c:Context,alpha:Int,button:Boolean,active:Boolean=false)=GradientDrawable().apply{
        val d=c.resources.displayMetrics.density
        cornerRadius=d*if(button)22f else 16f
        setColor(if(active)Color.argb(alpha,19,82,103) else Color.argb(alpha,6,16,28))
        setStroke(if(active)(1.4f*d).toInt() else d.toInt().coerceAtLeast(1),
            if(active)0xff90e3f1.toInt() else if(button)0xa6acc7dc.toInt() else 0x688ba8be)
    }

    private var sheet=java.lang.ref.WeakReference<Dialog>(null)
    internal val editor:Dialog? get()=sheet.get()
    fun show(a:Activity,after:()->Unit={}){
        if(a.isFinishing || a.isDestroyed || editor?.isShowing==true)return
        val d=Dialog(a)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val pane=pane(a)
        val win=d.window?:return
        val density=a.resources.displayMetrics.density
        fun px(n:Int)=(n*density+.5f).toInt()
        val card=LinearLayout(a).apply{tag="lens16.card";orientation=LinearLayout.VERTICAL;setPadding(px(18),px(16),px(18),px(12))}
        val scroll=ScrollView(a).apply{addView(card)}
        fun label(value:String,size:Float=15f)=TextView(a).apply{
            text=value;textSize=size;setTextColor(Color.WHITE)
            background=GlassInk17(this)
            typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            gravity=Gravity.CENTER_VERTICAL;setPadding(px(4),px(4),px(4),px(4))
        }
        fun row()=LinearLayout(a).also{card.addView(it,-1,-2)}
        var m=mix(a)
        val initial=m
        val refreshers=mutableListOf<()->Unit>()
        val status=label("",13f)
        val choices=mutableListOf<Pair<View,()->Boolean>>()
        fun state(){
            val hint=when{
                !m.live->"Off  ·  Original panels"
                pane!=null->pane.status
                a is Cinema94->"Cinematic  ·  Layout applies on Done"
                else->"Shooting view stays sharp"
            }
            val limited=when{
                Build.VERSION.SDK_INT<31->"Blur needs Android 12 or later"
                m.blur>0 && Glass93.budget(a)==2->"Blur paused to save power"
                else->""
            }
            status.text=if(limited.isBlank())hint else "$hint  ·  $limited"
        }
        fun render(){
            val alpha=if(m.live)m.fill() else 255
            card.background=plate(a,alpha,false)
            for((v,selected) in choices){
                v.isSelected=selected()
                v.background=LayerDrawable(arrayOf(plate(a,alpha,true,v.isSelected),GlassInk17(v as TextView)))
                v.setTextColor(if(v.isSelected)0xff9af2ff.toInt() else Color.WHITE)
            }
            win.setDimAmount(if(pane!=null)0f else m.shade/100f)
            refreshers.forEach{it()}
            state()
        }
        fun change(value:GlassMix16,restore:Boolean=false){
            m=value
            val e=prefs(a).edit()
            if(restore)for(k in listOf("live","clear","shade","blur","camera","cinema"))e.remove(k)
            else e.putBoolean("live",m.live).putInt("clear",m.clear).putInt("blur",m.blur)
                .putInt("shade",m.shade).putInt("camera",m.camera).putBoolean("cinema",m.cinema)
            e.apply()
            reloadFill(a,m)
            pane?.sync(m)
            render()
        }
        fun LinearLayout.key(id:String,name:String,selected:()->Boolean={false},fn:()->Unit){
            val b=label(name,14f).apply{
                tag="lens16.$id";gravity=Gravity.CENTER;isFocusable=true;minHeight=px(48)
                setOnClickListener{WorkflowTouch.action(it);fn()}
            }
            choices.add(b to selected)
            addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(px(3),px(4),px(3),px(4))})
        }
        card.addView(label("Camera glass",23f))
        card.addView(status)
        row().apply{
            key("on","Live",{m.live}){change(m.copy(live=true))}
            key("off","Off",{!m.live}){change(m.copy(live=false))}
            key("reset","Restore"){change(defaults(a),true)}
        }
        fun slider(id:String,name:String,low:Int,high:Int,read:()->Int,write:(Int)->GlassMix16){
            val t=label("")
            card.addView(t)
            val bar=SeekBar(a).apply{
                tag="lens16.$id";contentDescription=name;max=high-low
                progressTintList=android.content.res.ColorStateList.valueOf(0xff97e6ed.toInt())
                thumbTintList=progressTintList
            }
            card.addView(bar,-1,px(48))
            var updating=false
            refreshers.add{
                updating=true
                t.text="$name    ${read()}%"
                bar.progress=read()-low
                bar.isEnabled=id!="blur" || Build.VERSION.SDK_INT>=31
                updating=false
            }
            bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(s:SeekBar){}
                override fun onStopTrackingTouch(s:SeekBar){}
                override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){
                    if(!updating)change(write(p+low).copy(live=true))
                }
            })
        }
        slider("clear","Panel transparency",1,100,{m.clear}){m.copy(clear=it)}
        slider("blur","Workflow blur",0,100,{m.blur}){m.copy(blur=it)}
        slider("shade","Background dimming",0,85,{m.shade}){m.copy(shade=it)}
        card.addView(label("Workflow camera",13f))
        row().apply{
            for((i,n) in listOf("Follow","Rear","Front").withIndex())
                key("lens$i",n,{m.camera==i}){change(m.copy(live=true,camera=i))}
        }
        row().apply{
            key("split","Split view",{!m.cinema}){change(m.copy(cinema=false))}
            key("overlay","Overlay",{m.cinema}){change(m.copy(live=true,cinema=true))}
        }
        card.addView(label("Overlay puts Cinematic controls over the viewfinder. Follow uses the last camera side. No effects are saved to footage.",13f))
        row().apply{key("done","Done",{true}){d.dismiss()}}
        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.setContentView(scroll)
        // Keep the native camera visible while the editor is open. Stacked controls
        // would otherwise be visible behind transparent buttons.
        val cinema=a.window.decorView.findViewWithTag<View>("cine94.overlay")
        val previousAlpha=cinema?.alpha
        d.setOnDismissListener{
            if(editor===d)sheet.clear()
            pane?.notifyStatus=null
            if(cinema!=null && previousAlpha!=null)cinema.alpha=previousAlpha
            if(initial!=m && !a.isFinishing && !a.isDestroyed)after()
        }
        d.show()
        cinema?.alpha=0f
        sheet=java.lang.ref.WeakReference(d)
        if(pane!=null){cover(pane,win.decorView);pane.notifyStatus={state()}}
        val width=a.window.decorView.width
        win.setLayout(minOf(px(440),if(width>px(720))width/2 else (width*.94f).toInt()),-2)
        if(width>px(720))win.setGravity(Gravity.CENTER_VERTICAL or Gravity.END)
        render()
    }
}

/** The viewfinder uses a dark stroke around white glyphs. Preserve the original
 * TextView, its line layout and its touch handling. Never fill the space behind it. */
private class GlassInk17(private val label:TextView):Drawable(){
    private val ink=android.text.TextPaint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas:Canvas){
        val lines=label.layout?:return
        if(!label.isEnabled || lines.lineCount==0 || lines.text.isEmpty() ||
            lines.text is android.text.Spanned || label.isTextSelectable)return
        ink.set(label.paint)
        ink.color=0xec06121c.toInt()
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
        var opacity=-1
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
        if(v is PreviewView||v is SurfaceView||v is TextureView||v is ImageView||
            v is ProgressBar||v is CompoundButton||v is Spinner||
            v.tag=="appearanceSample16"||v.tag=="cine94.record"||v.tag=="cine94.deck")return
        val previous=v.getTag(R.id.lens_glass_original) as? Saved
        if(m==null || !m.live){
            previous?.restore()
        }
        else if(v is TextView || (v is ViewGroup || v is Stage88) && v.background!=null){
            val s=previous?:Saved(v).also{v.setTag(R.id.lens_glass_original,it)}
            if(v is TextView && previous==null){
                if(androidx.core.graphics.ColorUtils.calculateLuminance(v.currentTextColor)<.22){s.recolored=true;v.setTextColor(Color.WHITE)}
            }
            val old=v.background
            val trace=v is TextView && v !is StageTab59 && v !is EditText
            if(v.tag!="cine94.overlay" && (old!=null || trace) && (old!==s.glass || s.opacity!=m.fill())){
                if(old!==s.glass)s.original=old
                s.opacity=m.fill()
                val button=v is TextView || v.isClickable
                val bg=when{
                    s.original==null->null
                    !button && (s.original is ColorDrawable || v is ScrollView ||
                        v.layoutParams?.height==ViewGroup.LayoutParams.MATCH_PARENT)->ColorDrawable(Color.TRANSPARENT)
                    !button->LensGlass16.plate(v.context,s.opacity/2,false)
                    else->StateListDrawable().apply{
                        val active=LensGlass16.plate(v.context,s.opacity,true,true)
                        for(attr in intArrayOf(android.R.attr.state_pressed,android.R.attr.state_selected,android.R.attr.state_focused,android.R.attr.state_activated))
                            addState(intArrayOf(attr),active)
                        addState(intArrayOf(),LensGlass16.plate(v.context,s.opacity,true))
                    }
                }
                val result=if(trace){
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
    private var events=LifecycleRegistry(this)
    override val lifecycle:Lifecycle get()=events
    private val lens=FrameLayout(a)
    private val tint=View(a)
    private var provider:ProcessCameraProvider?=null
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
    private val power=a.getSystemService(PowerManager::class.java)
    init{
        setBackgroundColor(0xff08121d.toInt())
        addView(lens,-1,-1);addView(tint,-1,-1);addView(page,-1,-1)
        events.currentState=Lifecycle.State.CREATED
    }
    val controlsVisible get()=covers==0 && page.isShown && page.alpha==1f
    fun cover(delta:Int){
        covers=(covers+delta).coerceAtLeast(0)
        page.alpha=if(covers>0)0f else 1f
        if(covers==0)GlassSurface16.paint(page,applied)
    }
    private val watch=object:Runnable{
        override fun run(){
            if(isAttachedToWindow && LensGlass16.active(a))sync(config)
        }
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow()
        if(events.currentState==Lifecycle.State.DESTROYED){
            events=LifecycleRegistry(this)
            events.currentState=Lifecycle.State.CREATED
        }
        sync()
    }
    override fun onDetachedFromWindow(){
        removeCallbacks(watch)
        stop("Camera paused")
        events.currentState=Lifecycle.State.DESTROYED
        super.onDetachedFromWindow()
    }
    private var pending=false
    override fun onLayout(changed:Boolean,l:Int,t:Int,r:Int,b:Int){
        super.onLayout(changed,l,t,r,b)
        if(applied!=null && !pending){
            pending=true
            postOnAnimation{pending=false;if(isAttachedToWindow && applied!=null)GlassSurface16.paint(page,applied)}
        }
    }
    private fun style(m:GlassMix16?){
        if(applied==m && (m==null || (Glass93.budget(a)==2 || Build.VERSION.SDK_INT<31 || m.blur==0) && radius==0f))return
        if(applied?.clear!=m?.clear && covers==0)GlassSurface16.paint(page,m)
        if(applied!=null && m==null && covers>0)GlassSurface16.paint(page,null)
        applied=m
        tint.setBackgroundColor(Color.argb(m?.shadeAlpha()?:0,1,9,18))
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
        viewer?.previewStreamState?.removeObservers(this)
        viewer=null
        use?.let{provider?.unbind(it)}
        use=null;direction=null;streaming=false
        if(events.currentState.isAtLeast(Lifecycle.State.STARTED))events.currentState=Lifecycle.State.CREATED
        lens.removeAllViews()
        style(null)
        status=reason
    }
    fun sync(m:GlassMix16=LensGlass16.mix(a)){
        config=m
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
        if(Build.VERSION.SDK_INT>=29 && (power?.currentThermalStatus?:0)>=PowerManager.THERMAL_STATUS_SEVERE){
            stop("Cooling  ·  Camera paused")
            return
        }
        if(ModeFaces.session()!=null||IslandAppCallState.current84()?.active()==true){
            stop("Camera paused during a call or recording")
            return
        }
        val front=LensGlass16.front(a,m)
        if(direction==front){
            if(streaming)style(m)
            return
        }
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
                        style(if(streaming)config else null)
                        status=if(streaming) (if(front)"Front" else "Rear")+"  ·  Preview only" else "Waiting for camera"
                    }
                }
                p.bindToLifecycle(this,selector,feed)
            }catch(e:Exception){
                stop("Camera unavailable  ·  Choose another lens")
                direction=front // Retry on a new selection or resume, never in a tight loop.
            }
        },ContextCompat.getMainExecutor(a))
    }
}
