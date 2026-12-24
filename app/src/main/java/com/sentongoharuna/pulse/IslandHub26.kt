package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.os.*
import android.view.*
import android.widget.*
import androidx.camera.core.Camera
import java.util.Locale

/** Non-exported host when the operator comes from the floating bar. The camera uses its own live window. */
class IslandCentreActivity:Activity() {
    private var centre:IslandHub26?=null
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        centre=IslandHub26(this).also{
            it.show(state?.getInt("size") ?:intent.getIntExtra("size",4),state?.getInt("page") ?:intent.getIntExtra("page",0))
        }
    }
    override fun onSaveInstanceState(out:Bundle){
        centre?.let{out.putInt("size",it.stage);out.putInt("page",it.page)}
        super.onSaveInstanceState(out)
    }
    override fun onDestroy(){centre?.close();super.onDestroy()}
}

internal class IslandHub26(val a:Activity,val preview:View?=null,val lens:(()->Camera?)?=null,val feed:IslandFeed?=null){
    companion object {
        var showing=0
            private set
        fun intent(c:Context,size:Int=4,page:Int=0)=Intent(c,IslandCentreActivity::class.java)
            .putExtra("size",size).putExtra("page",page)
        val pages=listOf("Overview","Notifications","Camera","Media","Signals","Apps","Intelligence","Customise")
        val stages=listOf("Compact","Extended","Mini","Half","Full")
    }
    val skin=InterfaceSkin.active(a)
    val pref=IslandAlerts.prefs(a)
    val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
    private val handler=Handler(Looper.getMainLooper())
    private val timers=mutableListOf<()->Unit>()
    private val exits=mutableListOf<()->Unit>()
    private var tracker:DevelopUgandaResponsiveDeviceLayout.Observation?=null
    private var posture=DevelopUgandaResponsiveDeviceLayout.state(a)
    private val backdrop=FrameLayout(a)
    private val panel=stack()
    private var scroll=ScrollView(a)
    private var left=stack()
    private var right=left
    private var count=0
    var stage=2
    var page=0
    var epoch=0
    val wide get()=stage>=3 && posture.widthDp>=650 && posture.posture!=DevelopUgandaResponsiveDeviceLayout.Posture.TABLETOP
    val active get()=dialog.isShowing && !a.isFinishing && !a.isDestroyed
    val devices=IslandSignals26(this)
    private val prefsKey="cent26."
    fun dp(n:Int)=a.px15(n)
    fun on(id:String,default:Boolean=true)=pref.getBoolean(prefsKey+id,default)
    fun set(id:String,b:Boolean){pref.edit().putBoolean(prefsKey+id,b).apply()}
    fun info(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    fun stack()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    fun row(box:LinearLayout)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;box.addView(it,-1,-2)}
    fun text(s:String,sz:Int=14,tint:Int=skin.ink,bold:Boolean=false)=TextView(a).apply{
        text=s;setTextColor(tint);typeface=skin.font(bold);textSize=sz*skin.size/100f
        gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(6),dp(5),dp(6),dp(5))
    }
    fun line(box:LinearLayout,s:String="",sz:Int=14,tint:Int=skin.ink)=text(s,sz,tint).also{box.addView(it,-1,-2)}
    fun card(title:String,side:Int=count++%2):LinearLayout{
        val box=stack().apply{
            setPadding(dp(7),dp(5),dp(7),dp(8))
            background=a.plate15(skin.panel,skin.border,skin.corners)
        }
        (if(side==0)left else right).addView(box,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
        if(title.isNotBlank())box.addView(text(title,15,skin.accent,true))
        return box
    }
    fun key(r:LinearLayout,s:String,id:String,selected:Boolean=false,weight:Float=1f,fn:()->Unit):TextView{
        val b=text(s,if(s.length>10)12 else 13,if(selected)skin.accent else skin.ink,selected).apply{
            background=CameraLayout21.face(a,selected,skin.corners,skin)
            isSelected=selected;isFocusable=true;tag="hub26_"+id;gravity=Gravity.CENTER
            minHeight=dp(46);setPadding(dp(2),dp(4),dp(2),dp(4))
            if(IslandAlerts.on(a,"touch"))WorkflowTouch.bind(this)
            setOnClickListener{IslandAlerts.haptic(it);fn()}
        }
        r.addView(b,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
        return b
    }
    fun toggle(box:LinearLayout,label:String,id:String,default:Boolean=true,changed:(Boolean)->Unit={}){
        val r=row(box)
        val x=on(id,default)
        val name=text(label)
        r.addView(name,LinearLayout.LayoutParams(0,-2,2.7f))
        val b=key(r,if(x)"ON" else "OFF",id,x){set(id,!x);changed(!x);refresh()}
        b.contentDescription=label+if(x)" on" else " off"
        name.setOnClickListener{b.performClick()}
    }
    fun every(fn:()->Unit){timers.add(fn);fn()}
    fun end(fn:()->Unit){exits.add(fn)}
    fun secure(){dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)}
    private fun clear(){
        epoch++
        timers.clear()
        exits.toList().forEach{runCatching{it()}}
        exits.clear()
    }
    fun close(){dialog.dismiss()}
    fun open(intent:Intent){
        if(ModeFaces.session()!=null){info("Finish the recording first");return}
        runCatching{a.startActivity(intent);close()}.onFailure{info("This app is unavailable")}
    }
    private val timer=object:Runnable{
        override fun run(){
            if(!active || !IslandAlerts.unlocked(a)){close();return}
            if(dialog.window?.decorView?.hasWindowFocus()==true){
                devices.sample()
                timers.toList().forEach{it()}
            }
            handler.postDelayed(this,950L)
        }
    }
    fun show(initial:Int,tab:Int){
        stage=initial.coerceIn(0,4);page=tab.coerceIn(0,7)
        backdrop.addView(panel,FrameLayout.LayoutParams(-1,-2,Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        backdrop.setOnClickListener{close()}
        panel.isClickable=true
        dialog.setContentView(backdrop)
        val w=requireNotNull(dialog.window)
        w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.setOnKeyListener{_,code,event->
            if(code==KeyEvent.KEYCODE_BACK && stage>0){
                if(event.action==KeyEvent.ACTION_UP)resize(stage-1)
                true
            }else false
        }
        dialog.setOnDismissListener{
            handler.removeCallbacksAndMessages(null);tracker?.close();clear();devices.close()
            showing=(showing-1).coerceAtLeast(0)
            if(a is IslandCentreActivity && !a.isChangingConfigurations)a.finish()
        }
        dialog.show();showing++
        w.setLayout(-1,-1)
        backdrop.setOnApplyWindowInsetsListener{_,insets->
            val bottom=insets.systemWindowInsetBottom
            backdrop.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop+dp(5),insets.systemWindowInsetRight,bottom+dp(6))
            insets
        }
        backdrop.requestApplyInsets()
        tracker=DevelopUgandaResponsiveDeviceLayout.observe(a){next->
            if(next!=posture && active){posture=next;refresh()}
        }
        devices.sample();render()
        handler.postDelayed(timer,950)
    }
    fun resize(next:Int){
        stage=next.coerceIn(0,4)
        render()
    }
    fun go(p:Int){page=p;stage=maxOf(3,stage);render()}
    fun refresh(){val y=scroll.scrollY;render();val restored=scroll;restored.post{restored.scrollTo(0,y)}}
    private fun render(){
        clear();panel.removeAllViews();count=0
        val cfg=posture
        val width=when(stage){0->268;1->402;2->476;else->cfg.widthDp}
        val height=when(stage){0,1->-2;2->dp(284);3->dp(cfg.heightDp/2);else->-1}
        val hinge=cfg.foldBounds
        val gap=if(wide && cfg.foldAxis==DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL)(hinge?.width() ?:0)+dp(12) else dp(8)
        val topHalf=cfg.posture==DevelopUgandaResponsiveDeviceLayout.Posture.TABLETOP && hinge!=null
        val h=if(topHalf && stage>=2)minOf(if(height<=0)Int.MAX_VALUE else height,(hinge!!.top-dp(40)).coerceAtLeast(dp(170))) else height
        panel.layoutParams=FrameLayout.LayoutParams(dp(width.coerceAtMost(cfg.widthDp-12)),h,Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        panel.setPadding(dp(6),dp(4),dp(6),dp(5))
        panel.background=a.plate15(skin.page,skin.border,if(stage<=1)28 else skin.corners)
        dialog.window?.setDimAmount(Controls952.panelDim(a,if(stage<3).07f else .38f))
        val head=row(panel)
        if(stage>0)key(head,"−","less"){resize(stage-1)}.contentDescription="Collapse one stage"
        val title=text("",14,skin.accent,true)
        title.tag="hub26_title";title.gravity=Gravity.CENTER;title.minHeight=dp(46)
        head.addView(title,LinearLayout.LayoutParams(0,-2,4.7f))
        every{
            val alerts=IslandAlerts.visible(a).size
            title.text=when(stage){
                0->"●  "+devices.power+"   ·   "+alerts+" alerts"
                1->"Extended    /    "+alerts+" alerts"
                else->stages[stage]+"   /   "+pages[page]
            }
        }
        title.setOnClickListener{IslandAlerts.haptic(it);resize(if(stage==4)0 else stage+1)}
        if(stage<4)key(head,"+","more"){resize(stage+1)}.contentDescription="Expand one stage"
        key(head,"×","close"){close()}.contentDescription="Close Island"
        if(stage==0)return
        val body=stack()
        scroll=ScrollView(a).apply{addView(body);isVerticalScrollBarEnabled=true;isFillViewport=true}
        panel.addView(scroll,LinearLayout.LayoutParams(-1,if(stage==1)-2 else 0,if(stage==1)0f else 1f))
        val news=IslandRibbon26(a,skin)
        body.addView(news,-1,dp(33))
        every{
            val sample=devices.last
            val extra=IslandAlerts.ticker(a,SystemClock.elapsedRealtime(),preview!=null) ?: "Free "+sample.space+"    /    "+sample.thermal
            news.update(extra+"    •    "+devices.speedLabel()+"    •    Battery "+sample.power)
        }
        if(stage==1)return
        val order=pref.getString("order26","").orEmpty().split(',').mapNotNull{it.toIntOrNull()}.filter{it in pages.indices}
        val nav=(order+pages.indices.toList()).distinct()
        for(ids in nav.chunked(4)){
            val r=row(body)
            for(id in ids){
                val short=when(id){1->"Alerts";6->"Insights";7->"Style";else->pages[id]}
                val tab=key(r,short,"tab"+id,id==page){go(id)}
                tab.contentDescription=pages[id]
                tab.setOnLongClickListener{v->v.startDragAndDrop(ClipData.newPlainText("Island page",short),View.DragShadowBuilder(v),id,0)}
                tab.setOnDragListener{v,e->
                    val source=e.localState as? Int
                    when(e.action){
                        DragEvent.ACTION_DRAG_ENTERED->v.alpha=.6f
                        DragEvent.ACTION_DRAG_EXITED,DragEvent.ACTION_DRAG_ENDED->v.alpha=1f
                        DragEvent.ACTION_DROP->if(source!=null && source in pages.indices && source!=id){
                            val moved=nav.toMutableList()
                            val index=moved.indexOf(id)
                            moved.removeAt(moved.indexOf(source));moved.add(index,source)
                            pref.edit().putString("order26",moved.joinToString(",")).apply()
                            v.post{if(active)render()}
                        }
                    }
                    source!=null
                }
            }
        }
        val lanes=row(body).apply{gravity=Gravity.TOP;setPadding(dp(2),dp(7),dp(2),0)}
        left=stack()
        lanes.addView(left,LinearLayout.LayoutParams(0,-2,1f))
        right=if(wide)stack().also{lanes.addView(it,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=gap})} else left
        if(stage==2)overview(true) else when(page){
            0->overview(false)
            1->notifications26()
            2->camera26()
            3->media26()
            4->signals26()
            5->apps26()
            6->insights26()
            7->style26()
        }
        if(IslandAlerts.on(a,"motion") && SignalLights.motion(a)){
            body.translationY=dp(7).toFloat()
            body.animate().translationY(0f).setDuration(190).start()
        }
    }
    private fun overview(mini:Boolean){
        val dock=card(if(mini)"Quick access" else "01   Live activities",0)
        val summary=line(dock)
        every{summary.text=devices.last.power+"   /   "+devices.last.space+" free   /   "+devices.last.thermal}
        if(!mini)line(dock,"Tap any section to expand it. Hold a page above and drag it to change the order.",12)
        for((i,p) in listOf(2,1,4).withIndex()){
            val id="section"+p
            val expanded=on(id,!mini && i==0)
            val box=card("",if(i==1)0 else 1)
            val open=key(row(box),pages[p]+if(expanded)"    ▴" else "    ▾",id,expanded){set(id,!expanded);refresh()}
            if(p==1)every{open.text="Notifications    ·    "+IslandAlerts.visible(a).size+if(expanded)"    ▴" else "    ▾"}
            if(expanded){
                val label=line(box)
                every{label.text=when(p){
                    2->feed?.let{(it.dimensions ?: IslandDesk.name(it.page))+"    /    "+(it.remaining(devices.last.free) ?: "Preview")} ?: "Main  ·  Live  ·  TikTok  ·  Status  ·  Interview"
                    1->IslandAlerts.visible(a).groupBy{it.app}.entries.take(5).joinToString("    "){it.key+" "+it.value.size}.ifBlank{IslandAlerts.title(a)}
                    else->devices.speedLabel()+"    /    "+devices.ram()
                }}
                key(row(box),"Open "+pages[p],"open"+p){go(p)}
            }
        }
        if(!mini){
            val quick=card("02   Shortcuts",0)
            val r=row(quick)
            key(r,"Calculate","calc"){calculator26()}
            key(r,"Notes","notes"){notes26()}
            key(row(quick),"Add reminder","reminder"){remind26()}
            meeting26(card("03   Next meeting",1))
        }
    }
}

internal class IslandRibbon26(c:Context,private val skin:InterfaceSkin):View(c){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{typeface=skin.font(false);textSize=12f*resources.displayMetrics.scaledDensity}
    private var caption=""
    private val d=resources.displayMetrics.density
    private val move=IslandAlerts.on(c,"motion") && SignalLights.motion(c)
    private val reverse=IslandAlerts.prefs(c).getBoolean("reverse26",false)
    private val rate=listOf(20f,34f,52f)[IslandAlerts.pace(c)]
    private val origin=SystemClock.uptimeMillis()
    fun update(s:String){if(caption!=s){caption=s;contentDescription=s;invalidate()}}
    override fun onDraw(canvas:Canvas){
        val t=(SystemClock.uptimeMillis()-origin)/1000f
        val n=8
        val edge=8*d
        val jump=if(move)(t*5).toInt()%n else 0
        for(i in 0 until n){
            pen.color=if(i==jump||i==(jump+1)%n)skin.accent else skin.border
            canvas.drawCircle(edge+i*5*d,height*.5f,1.6f*d,pen)
        }
        val left=edge+43*d
        val w=width-left
        if(w<=0)return
        val stride=maxOf(w,pen.measureText(caption)+27*d)
        val shift=if(move)(t*d*rate)%stride else 0f
        canvas.save();canvas.clipRect(left,0f,width.toFloat(),height.toFloat());pen.color=skin.ink
        for(i in -1..1)canvas.drawText(caption,left+i*stride+(if(reverse)shift else -shift),(height-pen.descent()-pen.ascent())/2,pen)
        canvas.restore()
        if(move && isShown)postInvalidateDelayed(40)
    }
}
