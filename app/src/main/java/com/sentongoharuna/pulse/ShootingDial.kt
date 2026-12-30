package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.min

internal enum class ShootMode(val title:String,val still:Boolean=false,val pro:Boolean=false,val expert:Boolean=false) {
    PHOTO("Photo",true),
    PRO_PHOTO("Pro Photo",true,true),
    EXPERT_PHOTO("Expert Photo",true,true,true),
    VIDEO("Video"),
    PRO_VIDEO("Pro Video",false,true),
    EXPERT_VIDEO("Expert Video",false,true,true),
    SLOW("Slow Motion"),
    LAPSE("Hyperlapse");
    val motion get()=this==SLOW || this==LAPSE
    companion object {
        fun named(value:String?)=entries.firstOrNull{it.name==value}
    }
}

/** A small mechanical dial, the existing resolution readout and an optional strip.
 * Touches outside this view still go to the viewfinder. */
internal class ShootingDial(
    private val host:Activity, resolution:View?, private val current:()->ShootMode,
    private val available:()->List<ShootMode>, private val change:(ShootMode)->Unit,
    private val controls:()->Unit, private val captureBusy:()->Boolean
):LinearLayout(host){
    private val skin get()=InterfaceSkin.active(host).forCamera()
    private val d=resources.displayMetrics.density
    private fun dp(n:Int)=(d*n+.5f).toInt()
    private val dial=Wheel(host,skin)
    private val line=LinearLayout(host).apply{gravity=Gravity.CENTER;isBaselineAligned=false}
    private val rail=HorizontalScrollView(host).apply {
        isHorizontalScrollBarEnabled=false;overScrollMode=View.OVER_SCROLL_NEVER
        tag="m4_strip"
        addView(line,FrameLayout.LayoutParams(-2,-2))
    }
    // Keep the document tool in view while lens-dependent shooting modes scroll.
    private val picker=LinearLayout(host).apply{
        orientation=HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;isBaselineAligned=false
        visibility=GONE
        addView(rail,LayoutParams(0,-2,1f))
        addView(TextView(host).apply{
            tag="m4_pick_SCANNER";text="Scanner";contentDescription="Scanner, scan documents"
            isFocusable=true;gravity=Gravity.CENTER;isSingleLine=true
            typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            textSize=14f;setTextColor(0xff171007.toInt())
            if(android.os.Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP)
            background=GradientDrawable().apply{cornerRadius=dp(14).toFloat();setColor(0xffffbb00.toInt())}
            setPadding(dp(5),0,dp(5),0)
            setOnClickListener{openScanner()}
        },LayoutParams(dp(84),dp(48)).apply{marginStart=dp(5)})
    }
    private fun frame(active:Boolean)=GradientDrawable().apply {
        setColor(if(active)ColorUtils.blendARGB(0xff0b1b26.toInt(),CameraPreviewStyle.accent(host),.15f) else 0xdd091922.toInt())
        cornerRadius=dp(14).toFloat()
        setStroke(dp(1).coerceAtLeast(1),if(active)CameraPreviewStyle.accent(host) else skin.border)
        if(Glass93.on(host)) Glass93.tint(host,this,18,CameraPreviewStyle.accent(host),active)
    }
    private fun key(label:String,id:String,active:Boolean=false,action:()->Unit)=Chip59(host).apply {
        text=label;tag=id;gravity=Gravity.CENTER
        setTextColor(if(active)CameraPreviewStyle.accent(host) else Color.WHITE);textSize=13f
        isFocusable=true;minHeight=dp(48);minWidth=dp(48);includeFontPadding=false
        background=if(StudioHardware.cameraRaised(host,skin) && skin.flag("cameraKeys")){
            android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT),
                frame(active),null).also { layers ->
                val i=layers.addLayer(StudioHardware.plate(skin,StudioHardware.Part.KEY,d,dp(13).toFloat(),CameraPreviewStyle.accent(host),active))
                layers.setLayerInset(i,dp(1),dp(1),dp(1),dp(1))
            }
        }else frame(active)
        val pad=if(resources.configuration.screenWidthDp<520)dp(3)else dp(10)
        setPadding(pad,dp(3),pad,dp(3))
        isSoundEffectsEnabled=false
        setOnClickListener {if(id!="m4_current" && !id.startsWith("m4_pick_"))WorkflowTouch.action(it);action()}
    }
    private val label=key("","m4_current"){expand()}
    private val tools=key("Set","m4_controls"){controls()}
    private var railWidth=0
    private val modes=object:LinearLayout(host){
        init{gravity=Gravity.CENTER;isBaselineAligned=false;orientation=HORIZONTAL;tag="layout21_modes"}
        override fun onMeasure(widthSpec:Int,heightSpec:Int){
            super.onMeasure(widthSpec,heightSpec)
            if(railWidth<=0 || measuredWidth<=railWidth)return
            // A scrollable row should start on whole keys. Use only spare space, never
            // squeeze a longer mode or a user-selected multi-value format into a small cell.
            var used=paddingLeft+paddingRight
            val visible=ArrayList<View>()
            for(i in 0 until childCount){
                val item=getChildAt(i)
                if(item.visibility==GONE)continue
                val lp=item.layoutParams as LinearLayout.LayoutParams
                val next=used+item.measuredWidth+lp.marginStart+lp.marginEnd
                if(next>railWidth)break
                if(item is TextView && lp.width==LinearLayout.LayoutParams.WRAP_CONTENT)visible.add(item)
                used=next
            }
            val extra=railWidth-used
            if(extra<=0 || visible.isEmpty())return
            // Preserve natural widths on the next pass (rotation, font, lens or skin change).
            try{
                visible.forEachIndexed{i,item->
                    item.layoutParams.width=item.measuredWidth+extra*(i+1)/visible.size-extra*i/visible.size
                }
                super.onMeasure(widthSpec,heightSpec)
            }finally{
                visible.forEach{it.layoutParams.width=LinearLayout.LayoutParams.WRAP_CONTENT}
            }
        }
    }
    private val shortcuts=LinearLayout(host).apply{orientation=VERTICAL;tag="layout21_quick"}
    private val island get()=host.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
    private var controller:IslandControls57?=null
    private var state57=1
    private var layoutLevel=-1
    private lateinit var bar57:HorizontalScrollView
    private var expandedFace:android.graphics.drawable.Drawable?=null
    private val compact=Chip59(host).apply{
        tag="mode57_handle";gravity=Gravity.CENTER;isFocusable=true;maxLines=1;setHorizontallyScrolling(false)
        minHeight=dp(48)
        setOnClickListener{show57()}
        setOnLongClickListener{controller?.settings();true}
    }
    private val tray58=EdgeTray60(host)
    private var capture60:FrameLayout?=null
    fun mount60(target:FrameLayout){capture60=target;style57()}
    private fun position60(side:Boolean){
        val target=capture60
        val q=Pro59.spec(host)
        val style=InterfaceSkin.active(host)
        val meters=style.instrument30!=null && style.flag("meters30") && style.cameraDepth!="Flat"
        val edge=target!=null && q.edge!=2 && !meters && resources.configuration.screenWidthDp>=256
        tray58.mirrored=q.edge==1
        if(edge!=tray58.docked){
            (tray58.parent as? ViewGroup)?.removeView(tray58)
            tray58.docked=edge
            if(edge)requireNotNull(target).addView(tray58,FrameLayout.LayoutParams(-1,-1))
            else addView(tray58,0,LayoutParams(-1,-2))
        }
        extra60.visibility=if(edge && side && q.quick!=3)VISIBLE else GONE
        extra60.text=when(q.quick){1->"Appearance";2->"Review";else->"Widget"}
        extra60.contentDescription="Open "+extra60.text
        tray58.requestLayout()
    }
    private fun pad58(title:String,key:String,stage:Int)=Chip59(host).apply{
        tag=key;text=title
        gravity=Gravity.CENTER;maxLines=1;setHorizontallyScrolling(false);textSize=12f;isFocusable=true
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        minHeight=dp(48);setTextColor(Color.WHITE)
        isSoundEffectsEnabled=false
        if(android.os.Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP)
        setOnClickListener{
            val c=controller?:return@setOnClickListener
            if(c.isRolling)return@setOnClickListener
            c.feedback("open");Field58.show(host,c.page,stage)
        }
    }
    private val power=pad58("Prepare","power58",1)
    private val monitor=pad58("Monitor","monitor58",0)
    private val extra60=pad58("Widget","key60_jump",0).apply{
        setOnClickListener{
            val c=controller?:return@setOnClickListener
            if(c.isRolling || ModeFaces.session()!=null)return@setOnClickListener
            c.feedback("open")
            when(Pro59.spec(host).quick){
                1->Pro59.edit(host,c.page)
                2->Field58.show(host,c.page,4)
                else->host.startActivity(Field58.open(host,c.page).putExtra("preview58",true))
            }
        }
        setOnLongClickListener{controller?.let{if(!it.isRolling)Pro59.edit(host,it.page)};true}
    }
    private var powerLabel=""
    fun power58(sample:SignalLights.Sample?){
        val p=sample?.percent
        val text=if(p==null || !allowPower)"Prepare" else "$p%"
        if(powerLabel==text)return
        powerLabel=text;power.text=text
        power.contentDescription="Prepare  ·  "+(if(allowPower && p!=null)"Battery $p percent" else "Check equipment")
        power.setTextColor(if(p!=null && allowPower && p<=15)Field58.amber else Color.WHITE)
    }
    private var allowPower=true
    private val hint=TextView(host).apply{
        tag="mode57_hint";textSize=12f;setTextColor(0xffc2dcee.toInt());gravity=Gravity.CENTER
        setPadding(dp(6),dp(5),dp(6),dp(5));visibility=GONE
    }
    var held57=false
        private set
    private var tick57=-1
    private var scrolling57=false
    private val settle57=Runnable{
        if(!held57 && rail.isShown && scrolling57){
            scrolling57=false
            closest57()?.let{centre57(it,true)}
        }
    }
    private fun closest57():View?=(0 until line.childCount).map{line.getChildAt(it)}
        .minByOrNull{abs((it.left+it.right)/2-rail.scrollX-rail.width/2)}
    private fun centre57(item:View,smooth:Boolean){
        val x=(item.left+item.right-rail.width)/2
        if(smooth && controller?.motion==true)rail.smoothScrollTo(x,0) else rail.scrollTo(x,0)
    }
    override fun dispatchTouchEvent(event:MotionEvent):Boolean{
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN->{held57=true;controller?.touchModes()}
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                held57=false;controller?.touchModes()
                if(scrolling57){removeCallbacks(settle57);postDelayed(settle57,135)}
            }
        }
        return super.dispatchTouchEvent(event)
    }
    private fun swipe57(v:View){
        var x=0f;var y=0f
        v.isSoundEffectsEnabled=false
        v.setOnTouchListener{target,ev->
            when(ev.actionMasked){
                MotionEvent.ACTION_DOWN->{x=ev.rawX;y=ev.rawY;target.parent.requestDisallowInterceptTouchEvent(true)}
                MotionEvent.ACTION_MOVE->if(abs(ev.rawX-x)>dp(10) || abs(ev.rawY-y)>dp(10))target.cancelLongPress()
                MotionEvent.ACTION_UP->{
                    target.parent.requestDisallowInterceptTouchEvent(false)
                    val dx=ev.rawX-x;val dy=ev.rawY-y
                    if(maxOf(abs(dx),abs(dy))>=dp(25)){
                        target.isPressed=false
                        if(abs(dy)>abs(dx)){if(dy<0)show57() else controller?.dismissModes()}
                        else{
                            val values=available()
                            val index=values.indexOf(current())
                            if(index>=0 && values.size>1){
                                val choice=values[(index+values.size+if(dx<0)1 else -1)%values.size]
                                select(choice)
                            }
                        }
                        return@setOnTouchListener true
                    }
                }
                MotionEvent.ACTION_CANCEL->target.parent.requestDisallowInterceptTouchEvent(false)
            }
            false
        }
    }
    fun bind57(c:IslandControls57){
        controller=c
        swipe57(compact);swipe57(label)
        label.setOnLongClickListener{c.settings();true}
        dial.isSoundEffectsEnabled=false
        rail.setOnScrollChangeListener{_,_,_,_,_->
            if(held57 || scrolling57){
                scrolling57=true;c.touchModes()
                val index=line.indexOfChild(closest57())
                if(index>=0 && tick57!=index){tick57=index;c.feedback("step")}
                removeCallbacks(settle57);postDelayed(settle57,135)
            }
        }
        style57()
    }
    fun style57(){
        controller?.decorate(compact)
        val page=controller?.page?:Cam19.MAIN
        val side=Field58.on(host,page,"tiles") && resources.configuration.screenWidthDp>=298
        allowPower=Field58.on(host,page,"power")
        position60(side)
        for(k in listOf(power,monitor,compact,extra60))k.invalidate()
        for(v in listOf(power,monitor)){
            v.visibility=if(side)VISIBLE else GONE
            v.background=Field58.face(host,CameraPreviewStyle.accent(host),20).apply{alpha=210}
        }
        monitor.setTextColor(CameraPreviewStyle.accent(host))
        compact.text=current().title+"   ⌃"
        compact.contentDescription=current().title+". Tap for modes, swipe to switch, hold for island settings."
    }
    fun fold57(next:Int){
        if(!::bar57.isInitialized)return
        val changed=state57!=next
        state57=next
        val full=next==1
        if(!full){
            removeCallbacks(settle57);scrolling57=false
            picker.visibility=GONE;hint.visibility=GONE
            if(rail.childCount>0)line.removeAllViews()
        }
        val work=layoutLevel==2 || current().motion
        bar57.visibility=if(full && work)VISIBLE else GONE
        shortcuts.visibility=if(full && !work)VISIBLE else GONE
        tray58.visibility=GONE
        compact.visibility=GONE
        background=if(full && Pro59.spec(host).surface!=0)expandedFace else null
        if(changed){
            if(full)controller?.enter(this,false)
            else{
                animate().cancel();alpha=1f;scaleX=1f;scaleY=1f;translationY=0f
                if(next==0)controller?.enter(compact,false)
            }
        }
        if(!full)refreshLabel()
    }
    fun show57(){
        val c=controller
        if(captureBusy() || c?.isRolling==true)return
        if(c!=null)c.openModes() else fold57(1)
        picker.visibility=VISIBLE;refresh()
        c?.enter(picker,false)
    }
    fun arrange(){
        val level=CameraLayout21.level(host)
        layoutLevel=level
        val work=level==2 || current().motion
        modes.visibility=if(work)VISIBLE else GONE
        shortcuts.removeAllViews()
        background=GradientDrawable().apply{
            cornerRadius=dp(when(level){0->28;1->18;else->10}).toFloat()
            setColor(when(level){0->0x9911202b.toInt();1->0xb5081c26.toInt();else->0xc7091019.toInt()})
            setStroke(dp(1).coerceAtLeast(1),0x887d9fb5.toInt())
        }
        if(skin.instrument30==null)background=Field58.face(host,CameraPreviewStyle.accent(host),20).apply{alpha=233}
        if(Pro59.spec(host).surface==0)background=null
        expandedFace=background
        shortcuts.visibility=if(work)GONE else VISIBLE
        picker.visibility=GONE
        if(!work){
            fun strip():LinearLayout {
                val strip=LinearLayout(host).apply{gravity=Gravity.CENTER;isBaselineAligned=false}
                shortcuts.addView(strip,LayoutParams(-1,-2))
                return strip
            }
            fun quick(row:LinearLayout,name:String,id:String,active:Boolean=false,f:()->Unit){
                row.addView(key(name,"layout21_"+id,active,f).apply{
                    setPadding(dp(2),dp(2),dp(2),dp(2));textSize=13f
                    isSelected=active;background=CameraLayout21.face(host,active)
                },LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
            }
            if(level==1){
                val top=strip()
                quick(top,"Zoom","zoom"){island?.desk?.show("Zoom")}
                quick(top,"Light","ev"){island?.desk?.show("Light")}
                quick(top,"Focus","focus"){island?.desk?.show("Focus")}
                quick(top,"Picture","detail"){island?.desk?.show("Picture")}
            }
            val row=strip()
            if(level==0){
                for(m in listOf(ShootMode.PHOTO,ShootMode.VIDEO))if(m in available() || m==current())
                    quick(row,m.title,m.name,m.still==current().still){select(m)}
                quick(row,"Flip","flip"){island?.desk?.flip()}
                quick(row,"Adjust","tools"){island?.desk?.show()}
                quick(row,"3D","picture"){island?.desk?.show("Picture")}
            }else{
                quick(row,current().title+" ▴","modes"){expand()}
                quick(row,"Looks","looks"){island?.desk?.show("Colour")}
                quick(row,"Framing","frame"){island?.desk?.show("Framing")}
                quick(row,"More","more"){island?.desk?.show()}
            }
        }
        fold57(state57)
        island?.desk?.tidy()
        refresh()
    }
    init{
        orientation=VERTICAL;tag="m4_console";gravity=Gravity.CENTER_HORIZONTAL
        // One translucent backing for the entire dial, preserving the clear individual controls.
        background=GradientDrawable().apply{
            cornerRadius=dp(16).toFloat()
            setColor(if(skin.graphite)0xa8161619.toInt() else 0xb8081520.toInt())
            setStroke(dp(1).coerceAtLeast(1),0x777d9fb5)
        }
        setPadding(dp(4),dp(2),dp(4),dp(2))
        val bar=modes
        dial.apply {
            tag="m4_wheel";isFocusable=true;isClickable=true
            setOnClickListener {expand()}
            step={dir->
                val choices=available()
                val i=choices.indexOf(current())
                if(i>=0)select(choices[(i+dir+choices.size)%choices.size])
            }
        }
        bar.addView(dial,LayoutParams(dp(52),dp(52)))
        bar.addView(key("3D","picture23_open"){island?.desk?.show("Picture")}.apply{
            contentDescription="3D picture controls"
        },LayoutParams(dp(48),-2))
        bar.addView(key("Engine","engine20_open"){
            host.window.decorView.findViewWithTag<LiveIsland>("is17_layer")?.engine?.show(0)
        },LayoutParams(-2,-2))
        bar.addView(label,LayoutParams(-2,-2))
        if(resolution!=null){
            if(resolution is TextView){
                resolution.includeFontPadding=false
                resolution.gravity=Gravity.CENTER
                if(resources.configuration.screenWidthDp<520){
                    resolution.minWidth=dp(48)
                    resolution.setPaddingRelative(dp(2),resolution.paddingTop,dp(2),resolution.paddingBottom)
                }
            }
            bar.addView(resolution,LayoutParams(-2,-2))
        }
        bar.addView(tools,LayoutParams(-2,-2))
        bar.addView(key("Dials","layout21_dials"){island?.desk?.show("Dials")},LayoutParams(-2,-2))
        bar.addView(key("Skins","layout30_skins"){island?.openSkins30()},LayoutParams(-2,-2))
        // Centre the original controls on one optical axis. Keep the same order and scrolling.
        for(i in 1 until bar.childCount){
            val item=bar.getChildAt(i)
            val params=item.layoutParams as LayoutParams
            params.marginStart=dp(2)
            params.gravity=Gravity.CENTER_VERTICAL
            item.layoutParams=params
        }
        val span=if(resources.configuration.screenWidthDp<380)dp(68)else dp(83)
        tray58.addView(power,LayoutParams(span,dp(48)))
        compact.maxWidth=dp((resources.configuration.screenWidthDp-170).coerceIn(100,196))
        compact.ellipsize=android.text.TextUtils.TruncateAt.END
        tray58.addView(compact,LayoutParams(-2,-2).apply{marginStart=dp(6);marginEnd=dp(6)})
        tray58.addView(monitor,LayoutParams(span,dp(48)))
        tray58.addView(extra60,LayoutParams(span,dp(48)))
        extra60.visibility=GONE
        addView(tray58,LayoutParams(-1,-2))
        addView(hint,LayoutParams(-1,-2))
        addView(picker,LayoutParams(-1,-2))
        addView(shortcuts,LayoutParams(-1,-2))
        val wrap=object:HorizontalScrollView(host){
            init{isHorizontalScrollBarEnabled=false;isFillViewport=true;addView(bar)}
            override fun onMeasure(widthSpec:Int,heightSpec:Int){
                val width=MeasureSpec.getSize(widthSpec)-paddingLeft-paddingRight
                if(railWidth!=width){railWidth=width;bar.forceLayout()}
                super.onMeasure(widthSpec,heightSpec)
            }
        }
        bar57=wrap
        addView(wrap,LayoutParams(-1,-2))
        arrange()
        post{if(isAttachedToWindow && layoutLevel!=CameraLayout21.level(host))arrange()}
    }
    // Scanner is a tool. Keep the caller and its saved shooting mode on the back stack.
    fun openScanner(){
        if(host.isFinishing || host.isDestroyed || !isAttachedToWindow)return
        if(captureBusy() || controller?.isRolling==true || ModeFaces.session()!=null ||
            ScanPixels108.busy() || Guidance95.busy(host) || Routes102.busy()){
            Toast.makeText(host,"Finish the take or call before scanning",Toast.LENGTH_SHORT).show()
            return
        }
        controller?.feedback("open")
        picker.visibility=GONE
        refresh()
        controller?.dismissModes()
        host.startActivity(android.content.Intent(host,Scanner108Activity::class.java))
    }
    fun choices21()=available()
    fun select21(m:ShootMode){if(m in available())select(m)}
    override fun onWindowFocusChanged(hasWindowFocus:Boolean){
        super.onWindowFocusChanged(hasWindowFocus)
        if(hasWindowFocus && layoutLevel!=CameraLayout21.level(host))arrange()
    }
    private fun select(m:ShootMode){
        if(controller?.isRolling==true || m !in available())return
        controller?.feedback("select")
        picker.visibility=GONE
        if(m!=current())change(m)
        refresh()
    }
    private fun expand(){
        if(picker.visibility!=VISIBLE && controller!=null){show57();return}
        if(picker.visibility==VISIBLE)controller?.feedback("close")
        picker.visibility=if(picker.visibility==VISIBLE)GONE else VISIBLE
        refresh()
    }
    private fun refreshLabel(){
        val m=current()
        val open=picker.visibility==VISIBLE
        label.text=m.title+if(open)"  ▾" else "  ▴"
        label.contentDescription=m.title+if(open)", close modes" else ", show modes"
        tools.text=if(m.expert)"Expert" else if(m.pro)"Pro" else "Set"
        tools.contentDescription=m.title+" controls"
        dial.contentDescription=m.title+". Tap for shooting modes or swipe to switch"
        dial.position=m.ordinal
    }
    fun refresh(){
        refreshLabel()
        val m=current()
        line.removeAllViews()
        val open=picker.visibility==VISIBLE
        hint.visibility=if(open && resources.configuration.screenHeightDp>510)VISIBLE else GONE
        if(!open)return
        scrolling57=false
        hint.text=when(m){
            ShootMode.PHOTO->"Photo   ·   Focus and timer"
            ShootMode.PRO_PHOTO->"Pro Photo   ·   ISO, shutter and white balance"
            ShootMode.EXPERT_PHOTO->"Expert Photo   ·   Lens and supported file formats"
            ShootMode.VIDEO->"Video   ·   Resolution and recording controls"
            ShootMode.PRO_VIDEO->"Pro Video   ·   Manual exposure and focus"
            ShootMode.EXPERT_VIDEO->"Expert Video   ·   Dynamic range and encoding"
            ShootMode.SLOW->"Slow Motion   ·   Frame rate and playback speed"
            ShootMode.LAPSE->"Hyperlapse   ·   Speed and duration"
        }
        for(choice in available()){
            val k=key(choice.title,"m4_pick_"+choice.name,m==choice){select(choice)}
            k.isSelected=choice==m
            if(k.isSelected){
                // A short line remains visible in monochrome skins and in high contrast.
                k.foreground=GradientDrawable().apply{
                    setColor(if(Pro59.spec(host).surface==0)Color.WHITE else CameraPreviewStyle.accent(host))
                    cornerRadius=dp(2).toFloat()
                    setSize(dp(21),dp(3))
                }
                k.foregroundGravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                k.contentDescription=choice.title+", selected"
            }
            line.addView(k,LayoutParams(-2,-2).apply {marginEnd=dp(4)})
        }
        line.post{
            if(rail.isShown && line.childCount>0 && rail.width>0){
                val left=maxOf(0,(rail.width-line.getChildAt(0).width)/2)
                val right=maxOf(0,(rail.width-line.getChildAt(line.childCount-1).width)/2)
                line.setPadding(left,0,right,0)
                val active=line.findViewWithTag<View>("m4_pick_"+m.name)
                if(active!=null){
                    tick57=line.indexOfChild(active)
                    line.postOnAnimation{if(active.parent===line && !held57)centre57(active,false)}
                    line.addOnLayoutChangeListener(object:View.OnLayoutChangeListener{
                        override fun onLayoutChange(v:View,l:Int,t:Int,r:Int,b:Int,ol:Int,ot:Int,oright:Int,ob:Int){
                            v.removeOnLayoutChangeListener(this)
                            if(active.parent===line && !held57)centre57(active,false)
                        }
                    })
                }
            }
        }
    }
    private class Wheel(a:Activity,skin:InterfaceSkin):View(a){
        private val ink=Paint(Paint.ANTI_ALIAS_FLAG)
        private val accent get()=CameraPreviewStyle.accent(context)
        private val raised=StudioHardware.cameraRaised(a,skin) && skin.flag("cameraKeys")
        private val dark=skin.graphite
        private val steel=if(dark)0xff59595c.toInt() else when(skin.knob){"Silver"->0xffb1c8d6.toInt();"Brass"->0xffd2a865.toInt();else->0xff547281.toInt()}
        private val face=GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(steel,0xff1a2b38.toInt(),0xff07121f.toInt())).apply {shape=GradientDrawable.OVAL}
        private val rim=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.WHITE,steel,0xff0b1722.toInt(),steel)).apply {shape=GradientDrawable.OVAL}
        private var start=0f
        var step:(Int)->Unit={}
        var position=0
            set(value){field=value;invalidate()}
        override fun onTouchEvent(e:MotionEvent):Boolean {
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{start=e.x;parent.requestDisallowInterceptTouchEvent(true)}
                MotionEvent.ACTION_UP->{
                    parent.requestDisallowInterceptTouchEvent(false)
                    if(abs(e.x-start)>width*.36f){
                        isPressed=false;step(if(e.x<start)1 else -1);return true
                    }
                }
                MotionEvent.ACTION_CANCEL->parent.requestDisallowInterceptTouchEvent(false)
            }
            return super.onTouchEvent(e)
        }
        override fun onDraw(c:Canvas){
            val unit=min(width,height)/110f
            c.save();c.translate(width/2f,height/2f);c.scale(unit,unit)
            val instrument=InterfaceSkin.active(context).instrument30
            if(Pro59.spec(context).surface==0){
                ink.style=Paint.Style.STROKE
                ink.strokeCap=Paint.Cap.ROUND
                for(pass in 0..1){
                    ink.color=if(pass==0)0xa3000000.toInt() else Color.WHITE
                    ink.strokeWidth=if(pass==0)4.2f else 1.5f
                    c.drawCircle(0f,0f,38f,ink)
                    for(i in 0..15){
                        c.drawLine(0f,-31f,0f,if(i%4==0)-23f else -27f,ink);c.rotate(22.5f)
                    }
                    c.save();c.rotate(position*45f);ink.strokeWidth=if(pass==0)7f else 3.5f
                    c.drawLine(0f,0f,0f,-20f,ink);c.restore()
                }
                ink.style=Paint.Style.FILL;c.restore();return
            }
            if(instrument!=null){
                ink.color=instrument.case or Color.BLACK;c.drawCircle(0f,0f,50f,ink)
                ink.color=instrument.tones[0];c.drawCircle(0f,0f,43f,ink)
                ink.color=instrument.enamel or Color.BLACK;c.drawCircle(0f,0f,19f,ink)
            }else if(raised){
                ink.shader=null;ink.color=0xb8000000.toInt();c.drawCircle(0f,3f,52f,ink)
                rim.setBounds(-48,-48,48,48);rim.draw(c)
                val dy=if(isPressed)2 else -1;face.setBounds(-43,-43+dy,43,43+dy);face.draw(c)
            }else{
                ink.color=0xff242427.toInt();c.drawCircle(0f,0f,47f,ink)
            }
            ink.shader=null;ink.strokeCap=Paint.Cap.ROUND
            for(i in 0..31){
                ink.strokeWidth=if(i%4==0)3.5f else 1.7f
                ink.color=if(i==position*4)accent else if(i%4==0)Color.WHITE else 0x998cabb8.toInt()
                c.drawLine(0f,-39f,0f,if(i%4==0)-31f else -36f,ink);c.rotate(11.25f)
            }
            c.rotate(45f*position);ink.color=accent;ink.strokeWidth=5f
            c.drawLine(0f,-10f,0f,-25f,ink);c.drawCircle(0f,0f,5f,ink)
            c.restore()
        }
    }
}
