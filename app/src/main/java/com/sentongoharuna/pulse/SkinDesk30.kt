package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.*
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.*
import java.util.Locale
import kotlin.math.*

internal object SkinDesk30 {
    fun remember(a:android.content.Context,previous:InterfaceSkin,next:InterfaceSkin){
        if(previous.instrument30==null && next.instrument30!=null)
            InterfaceSkin.storage(a).edit().putString("before30",previous.spec.toString()).apply()
    }
    fun original(a:Activity):InterfaceSkin {
        val stored=InterfaceSkin.storage(a).getString("before30",null)
        return if(stored!=null)InterfaceSkin.read(stored) else InterfaceSkin().apply{pick(InterfaceSkin.Finish.GRAPHITE);spec.put("unified21",true)}
    }
    fun strip(a:Activity,model:Instrument30):View=object:View(a){
        private val art=Face30(model)
        override fun onDraw(canvas:Canvas)=art.sample(canvas,width.toFloat(),height.toFloat())
    }
    fun show(a:Activity,ready:()->Boolean,changed:()->Unit){
        if(!ready()){Toast.makeText(a,"Finish the take first",Toast.LENGTH_SHORT).show();return}
        fun dp(n:Int)=a.px15(n)
        val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
        val page=0xff0c131b.toInt()
        val white=0xfff4f6f7.toInt()
        val pale=0xffb5c5d4.toInt()
        val mint=0xff79e6cd.toInt()
        val many=a.resources.configuration.screenWidthDp>=680
        val pairs=a.resources.configuration.screenWidthDp>=350
        val across=if(many)3 else if(pairs)2 else 1
        fun stack()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        val root=stack().apply{setBackgroundColor(page)}
        val body=stack()
        val scroll=ScrollView(a).apply{addView(body,-1,-2);isFillViewport=true}
        val start=InterfaceSkin.active(a)
        var now=start.instrument30
        var meters=start.flag("meters30")
        var match=start.flag("match30")
        val tiles=linkedMapOf<Instrument30,LinearLayout>()
        val names=mutableMapOf<Instrument30,TextView>()
        fun textView(s:String,sz:Int,ink:Int=white)=TextView(a).apply{
            text=s;setTextColor(ink);textSize=sz.toFloat();gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(6),dp(4),dp(6),dp(4));includeFontPadding=false
        }
        fun button(label:String,id:String)=textView(label,14).apply{
            gravity=Gravity.CENTER;minHeight=dp(48);isFocusable=true;tag="sk30_"+id
            background=a.plate15(0xff1c2936.toInt(),0xff506478.toInt(),10)
        }
        fun row(parent:LinearLayout)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;parent.addView(it,-1,-2)}
        fun cell(r:LinearLayout,v:View,weight:Float=1f){
            r.addView(v,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(4),dp(4),dp(4),dp(4))})
        }
        val head=row(root)
        cell(head,textView("UI skins",23).apply{typeface=Typeface.DEFAULT_BOLD},2.1f)
        cell(head,button("Cancel","cancel").apply{setOnClickListener{dialog.dismiss()}})
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        body.addView(textView("Camera controls   /   All five cameras",14,mint))
        val note=textView("",13,pale)
        val toggle=row(body)
        val wings=button("","meters")
        val island=button("","island")
        val actions=row(root)
        val restore=button("Previous UI","restore")
        val apply=button("Apply","apply")
        cell(actions,restore);cell(actions,apply,1.36f)
        fun flag(b:TextView,s:String,v:Boolean){
            b.text=s+if(v)"   ON" else "   OFF"
            b.isSelected=v;b.setTextColor(if(v)mint else pale)
            b.background=a.plate15(if(v)0xff143430.toInt() else 0xff1b242d.toInt(),if(v)mint else 0xff53606d.toInt(),10)
        }
        fun mark(){
            for((id,v) in tiles){
                val on=now==id
                v.isSelected=on
                v.background=a.plate15(if(on)id.tones[1] else 0xff18222d.toInt(),if(on)id.accent else 0xff415363.toInt(),12)
                v.contentDescription=id.title+", "+id.detail+if(on)", selected" else ""
                names.getValue(id).apply{
                    text=if(on)"✓   "+id.title else id.title
                    setTextColor(if(on)id.accent else white)
                }
            }
            flag(wings,"Dials",meters);flag(island,"Island tint",match)
            val target=now
            apply.text=if(target!=null)"Apply "+target.title else "Choose a skin"
            apply.requires953("Choose a target before applying a correction.").isEnabled=target!=null;apply.alpha=if(target!=null)1f else .56f
            apply.background=a.plate15(target?.accent ?: pale,0xff708496.toInt(),11);apply.setTextColor(page)
            restore.requires953("Capture an initial measurement before restoring it.").isEnabled=start.instrument30!=null;restore.alpha=if(restore.isEnabled)1f else .47f
            note.text="Tap a dial for precise settings or slide to adjust. Hold a dial to return here. The picture and recording settings stay unchanged."
        }
        fun commit(s:InterfaceSkin){
            if(!ready() || a.isFinishing || a.isDestroyed)return
            IslandAlerts.haptic(apply)
            InterfaceSkin.install(a,s)
            dialog.dismiss()
            changed()
            WidgetDeck.refreshHome(a)
        }
        for(group in Instrument30.entries.chunked(across)){
            val r=row(body);r.isBaselineAligned=false
            for(m in group){
                val tile=stack().apply{
                    tag="sk30_"+m.name;isFocusable=true;minimumHeight=dp(112)
                    setPadding(dp(5),dp(6),dp(5),dp(7))
                    setOnClickListener{IslandAlerts.haptic(it);now=m;mark()}
                }
                val name=textView(m.title,16).apply{typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)}
                names[m]=name;tiles[m]=tile
                tile.addView(name,-1,-2)
                tile.addView(strip(a,m),-1,dp(if(many||!pairs)78 else 55))
                tile.addView(textView(m.detail,12,pale),-1,-2)
                cell(r,tile)
            }
        }
        body.removeView(toggle);body.addView(toggle)
        cell(toggle,wings);cell(toggle,island)
        wings.setOnClickListener{meters=!meters;IslandAlerts.haptic(it);mark()}
        island.setOnClickListener{match=!match;IslandAlerts.haptic(it);mark()}
        body.addView(note,-1,-2)
        restore.setOnClickListener{commit(original(a))}
        apply.setOnClickListener{
            val k=now ?:return@setOnClickListener
            val draft=start.copy()
            if(k!=start.instrument30)k.applyTo(draft)
            draft.spec.put("meters30",meters).put("match30",match)
            commit(draft)
        }
        mark()
        dialog.setContentView(root)
        dialog.show()
        dialog.window?.apply{setBackgroundDrawable(ColorDrawable(page));setLayout(-1,-1)}
        root.setOnApplyWindowInsetsListener{v,i->
            v.setPadding(dp(9)+i.systemWindowInsetLeft,dp(8)+i.systemWindowInsetTop,dp(9)+i.systemWindowInsetRight,dp(7)+i.systemWindowInsetBottom);i
        }
        root.requestApplyInsets()
    }
}

/** Paired operator controls leave the original shutter and its hit target in place. */
internal class Wing30(private val layer:LiveIsland,private val zoom:Boolean,style:Instrument30):View(layer.context){
    private val art=Face30(style)
    private val e=layer.engine
    private val d=resources.displayMetrics.density
    private var ratio=-1f
    private var caption30="—"
    private var dragged=false
    private var longPress=false
    private var startX=0f
    private var startY=0f
    private var startValue=0f
    private var lastStep=-1
    private val threshold=ViewConfiguration.get(context).scaledTouchSlop
    private val label=if(zoom)"Zoom" else "Exposure compensation"
    init{
        tag=if(zoom)"sk30_zoom" else "sk30_ev"
        isFocusable=true
        setOnClickListener{
            if(layer.canOpenWorkflow()){IslandAlerts.haptic(it);layer.desk.show(if(zoom)"Zoom" else "Light")}
        }
        setOnLongClickListener{longPress=true;layer.openSkins30();true}
        read()
    }
    fun read(){
        val z=e.camera()?.cameraInfo?.zoomState?.value
        val s=e.a.exposureEngine()
        val range=s?.limits?.ev
        val f=s?.fresh
        val amount:Float
        val line:String
        if(zoom){
            amount=z?.linearZoom ?: -1f
            line=z?.let{String.format(Locale.US,"%.2f×",it.zoomRatio)} ?: "—"
        }else{
            val index=f?.ev?.takeIf{!f.manual && range!=null}
            amount=if(index!=null && range!=null)(index-range.lower).toFloat()/(range.upper-range.lower).coerceAtLeast(1) else -1f
            line=if(s?.manual==true)"M" else if(index==null)"—" else String.format(Locale.US,"%+.2f",index*(s?.limits?.step ?:0.0))
        }
        if(line!=caption30 || ratio!=amount || contentDescription==null){
            caption30=line;ratio=amount;contentDescription="$label, $line. Tap for controls, slide to adjust or hold for UI skins."
            invalidate()
        }
    }
    override fun onAttachedToWindow(){super.onAttachedToWindow();post(update)}
    private val update=object:Runnable{
        override fun run(){if(!isAttachedToWindow)return
            if(isShown && hasWindowFocus())read()
            postDelayed(this,if(isPressed)75L else 275L)
        }
    }
    override fun onDetachedFromWindow(){removeCallbacks(update);super.onDetachedFromWindow()}
    override fun onDraw(canvas:Canvas){art.wing(canvas,width.toFloat(),height.toFloat(),zoom,caption30,ratio,isPressed)}
    override fun drawableStateChanged(){super.drawableStateChanged();invalidate()}
    private fun change(f:Float){
        if(!layer.canOpenWorkflow() || ratio<0)return
        val amount=f.coerceIn(0f,1f)
        if(zoom){
            val cam=e.camera() ?:return
            val z=cam.cameraInfo.zoomState.value ?:return
            if(z.maxZoomRatio<=z.minZoomRatio)return
            val step=(amount*120).roundToInt()
            if(step!=lastStep){cam.cameraControl.setLinearZoom(amount);lastStep=step}
        }else{
            val s=e.a.exposureEngine() ?:return
            val r=s.limits?.ev ?:return
            val step=(r.lower+amount*(r.upper-r.lower)).roundToInt()
            if(s.canSetEv && s.ev!=step && s.setEv(step))IslandAlerts.haptic(this)
        }
    }
    override fun onTouchEvent(ev:MotionEvent):Boolean{
        when(ev.actionMasked){
            MotionEvent.ACTION_DOWN->{
                if(!layer.canOpenWorkflow())return false
                startX=ev.x;startY=ev.y;startValue=ratio;lastStep=-1;dragged=false;longPress=false
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE->{
                if(longPress)return true
                val dx=ev.x-startX;val dy=startY-ev.y
                val delta=if(abs(dx)>abs(dy))dx else dy
                if(!dragged && abs(delta)>threshold){dragged=true;cancelLongPress();isPressed=true}
                if(dragged){
                    if(startValue>=0)change(startValue+delta/max(width*1.18f,145*d))
                    return true
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                parent.requestDisallowInterceptTouchEvent(false)
                if(dragged || longPress){cancelLongPress();isPressed=false;return true}
            }
        }
        return super.onTouchEvent(ev)
    }
    override fun onInitializeAccessibilityNodeInfo(info:AccessibilityNodeInfo){
        super.onInitializeAccessibilityNodeInfo(info);info.className="android.widget.SeekBar"
        if(ratio>=0 && layer.canOpenWorkflow()){
            info.rangeInfo=AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT,0f,1f,ratio)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        }
    }
    override fun performAccessibilityAction(action:Int,args:Bundle?):Boolean{
        if(ratio>=0 && layer.canOpenWorkflow() && (action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)){
            val range=e.a.exposureEngine()?.limits?.ev
            val tick=if(zoom || range==null).05f else 1f/(range.upper-range.lower).coerceAtLeast(1)
            lastStep=-1;change(ratio+if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)tick else -tick);return true
        }
        return super.performAccessibilityAction(action,args)
    }
}

internal object Wings30 {
    fun install(layer:LiveIsland,skin:InterfaceSkin){
        val host=layer.engine.host
        val row=host.findViewWithTag<LinearLayout>("v237_camera_action_row")
        val live=host.findViewWithTag<FrameLayout>("v237_live_record_area")
        val container:ViewGroup=row ?: live ?:return
        val a=layer.engine.a
        for(i in container.childCount-1 downTo 0)if(container.getChildAt(i) is Wing30)container.removeViewAt(i)
        val style=skin.instrument30
        if(style==null || !skin.flag("meters30") || skin.cameraDepth=="Flat"){
            container.background=null
            return
        }
        container.background=ColorDrawable(style.tones[0])
        if(row!=null){
            fun params()=LinearLayout.LayoutParams(0,a.px15(94),1f)
            row.addView(Wing30(layer,true,style),0,params())
            row.addView(Wing30(layer,false,style),params())
        }else if(live!=null){
            for(zoom in listOf(true,false)){
                val side=Wing30(layer,zoom,style)
                val lp=FrameLayout.LayoutParams(1,-1)
                lp.gravity=Gravity.CENTER_VERTICAL or (if(zoom)Gravity.LEFT else Gravity.RIGHT)
                live.addView(side,lp)
                val size=View.OnLayoutChangeListener{v,_,_,_,_,_,_,_,_->
                    val width=(v.width-a.px15(110)).coerceAtLeast(2)/2
                    if(side.width!=width && side.parent===v){lp.width=width;side.layoutParams=lp}
                }
                live.addOnLayoutChangeListener(size)
                side.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
                    override fun onViewAttachedToWindow(v:View){}
                    override fun onViewDetachedFromWindow(v:View){live.removeOnLayoutChangeListener(size)}
                })
                lp.width=(live.width-a.px15(110)).coerceAtLeast(2)/2
            }
        }
    }
}
