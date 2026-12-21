package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.os.SystemClock
import android.view.*
import android.widget.*
import kotlin.math.*

/** Transparent sibling. Only the actual controls own touches, never the preview. */
internal class Top62(private val a:Activity,private val cam:Cam19,private val action:(String)->Unit):FrameLayout(a){
    private val prefs=WorkflowSetup.prefs(a)
    private val prefix="edge62.$cam."
    private val ids=listOf("AF","LUT","Mode","Monitor","Q")
    private val titles=listOf("Focus","LUT","Shooting mode","Monitor","QMAIN")
    private val widths=listOf(61,62,80,76,68)
    private val timeout=listOf(5,1,3,10,15,30,0)
    private val opacity=listOf(75,0,10,20,35,50,100)
    private fun px(n:Int)=a.px15(n)
    private fun value(k:String,count:Int)=prefs.getInt(prefix+k,0).coerceIn(0,count-1)
    private fun shape()=(if(width>=px(600))"wide" else "cover")+(if(width>height)"L" else "P")
    private fun position(id:String)=prefix+shape()+".$id.xy"
    private var wakeAt=SystemClock.elapsedRealtime()
    private var dragging=""
    private val slots=linkedMapOf<String,Rect>()
    private var centre=Rect()
    private var lower=0
    private var safe=Rect()
    private var lastMode=""
    private var lastFocus=""
    private var open=false
    private val legacy=listOf("camera_mode_settings","du.live.coach","develop_uganda_v235_live_grade_panel","v287_main_q_button")
    private val old=mutableMapOf<String,View>()
    private val guide=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=px(1).toFloat();color=0x75f2f8ff}
    init{if(cam==Cam19.TIKTOK)setWillNotDraw(false)}
    override fun onDraw(c:Canvas){
        if(cam!=Cam19.TIKTOK || !Field58.on(a,cam,"guide62") || open)return
        val dy=listOf(.20f,.15f,.25f,.30f)[Field58.index(a,cam,"crop62",4)]
        val w=min(width.toFloat(),height*9f/16)
        val left=(width-w)/2+w*.06f;val right=(width+w)/2-w*.16f
        val top=max(height*.12f,(safe.top+px(52)).toFloat())
        val bottom=min(height*(1f-dy),lower.toFloat())
        val len=px(14)
        for(x in listOf(left,right))for(y in listOf(top,bottom)){
            c.drawLine(x,y,x+if(x==left)len else -len,y,guide)
            c.drawLine(x,y,x,y+if(y==top)len else -len,guide)
        }
    }
    private val access=a.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
    private val hideOld=ViewTreeObserver.OnPreDrawListener{
        if(isShown && windowVisibility==VISIBLE)for(k in legacy){
            val v=old[k]?.takeIf{it.isAttachedToWindow} ?: rootView.findViewWithTag<View>(k)?.also{old[k]=it}
            if(v is FinderKey && v.replacement62!==this)v.replacement62=this
            if(v?.visibility==VISIBLE)v.visibility=INVISIBLE
        }
        true
    }
    override fun onAttachedToWindow(){super.onAttachedToWindow();viewTreeObserver.addOnPreDrawListener(hideOld)}
    override fun onDetachedFromWindow(){
        if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(hideOld)
        for(v in old.values)if(v is FinderKey && v.replacement62===this)v.replacement62=null
        old.clear()
        super.onDetachedFromWindow()
    }
    fun reveal(){wakeAt=SystemClock.elapsedRealtime();display()}
    private var firstFrame=true
    private inner class Key(val keyName:String):View(a){
        val ink=android.text.TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply{
            typeface=Typeface.create("sans-serif",Typeface.NORMAL)
            textAlign=Paint.Align.CENTER
            strokeJoin=Paint.Join.ROUND
        }
        var label=""
        override fun getAccessibilityClassName():CharSequence=Button::class.java.name
        val face=ToolFace60(this)
        val area=RectF()
        var faceHeight=32
        init{
            tag="cam62_$keyName";setWillNotDraw(false)
            isFocusable=true;isSoundEffectsEnabled=false
            contentDescription=titles[ids.indexOf(keyName)]
            setOnClickListener{reveal();action(keyName)}
            setOnLongClickListener{
                if(open || access.isTouchExplorationEnabled){edit(keyName);true}
                else{dragging=keyName;isPressed=true;true}
            }
        }
        override fun onDraw(c:Canvas){
            val h=px(faceHeight).toFloat()
            area.set(px(2).toFloat(),(height-h)/2,width-px(2).toFloat(),(height+h)/2)
            face.render(c,area,Field58.colour(a,cam))
            // Paint in the bounds of this key, independent of text scrolling or layout width.
            // The fine stroke follows the letters without a shadow or a second background.
            val caption=android.text.TextUtils.ellipsize(label,ink,(width-px(7)).coerceAtLeast(1).toFloat(),android.text.TextUtils.TruncateAt.END).toString()
            val y=(height-ink.ascent()-ink.descent())*.5f
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=resources.displayMetrics.density*1.45f
            ink.color=0xe6071420.toInt()
            c.drawText(caption,width*.5f,y,ink)
            ink.style=Paint.Style.FILL
            ink.color=if(isEnabled)Color.WHITE else 0xffb1c1d1.toInt()
            c.drawText(caption,width*.5f,y,ink)
            if(firstFrame){
                firstFrame=false
                wakeAt=SystemClock.elapsedRealtime()
            }
        }
        private var x0=0f;private var y0=0f;private var origin=Rect()
        override fun onTouchEvent(e:MotionEvent):Boolean{
            val k=slots[keyName]?:return false
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    reveal();x0=e.rawX;y0=e.rawY;origin=Rect(k)
                    if(SignalLights.motion(a))animate().scaleX(.95f).scaleY(.95f).setDuration(70).start()
                }
                MotionEvent.ACTION_MOVE->if(dragging==keyName){
                    val r=Rect(origin)
                    r.offset((e.rawX-x0).roundToInt(),(e.rawY-y0).roundToInt())
                    r.offsetTo(r.left.coerceIn(safe.left,max(safe.left,safe.right-r.width())),r.top.coerceIn(safe.top,max(safe.top,lower-r.height())))
                    val other=slots.filterKeys{it!=keyName}.values+centre
                    val xs=listOf(safe.left,safe.right-r.width())+other.flatMap{listOf(it.left,it.right,it.left-r.width(),it.right-r.width())}
                    val ys=listOf(safe.top,lower-r.height())+other.flatMap{listOf(it.top,it.bottom,it.top-r.height())}
                    fun snap(n:Int,points:List<Int>)=points.minByOrNull{abs(it-n)}?.takeIf{abs(it-n)<=px(9)}?:n
                    r.offsetTo(snap(r.left,xs),snap(r.top,ys))
                    if(valid(keyName,r)){k.set(r);place(r)}
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN->{
                    if(SignalLights.motion(a))animate().scaleX(1f).scaleY(1f).setDuration(165).setInterpolator(android.view.animation.OvershootInterpolator(.8f)).start()
                    if(dragging==keyName){
                        if(e.actionMasked==MotionEvent.ACTION_UP){
                            val u=(k.left-safe.left)*10000/max(1,safe.width()-k.width())
                            val v=(k.top-safe.top)*10000/max(1,lower-safe.top-k.height())
                            prefs.edit().putInt(position(keyName),u*10001+v).apply()
                        }else{k.set(origin);place(origin)}
                        dragging="";reveal()
                    }
                }
            }
            return super.onTouchEvent(e)
        }
        fun place(r:Rect){
            translationX=r.left.toFloat();translationY=r.top.toFloat()
            if(layoutParams.width!=r.width())layoutParams=LayoutParams(r.width(),px(48))
        }
    }
    private val buttons=ids.associateWith{Key(it).also{v->addView(v,LayoutParams(px(48),px(48)))}}
    private fun valid(id:String,r:Rect)=safe.contains(r) && r.bottom<=lower && !Rect.intersects(r,centre) &&
        slots.none{it.key!=id && Rect.intersects(it.value,r)} && (!open || r.right<=centre.left || r.left>=centre.right)
    private fun display(){
        val elapsed=SystemClock.elapsedRealtime()-wakeAt
        for((id,v)in buttons){
            val seconds=timeout[value("$id.time",timeout.size)]
            val r=slots[id]
            val visible=r!=null && (!open || r.right<=centre.left || r.left>=centre.right) &&
                (firstFrame || access.isTouchExplorationEnabled || seconds==0 || elapsed<seconds*1000L || dragging!="" || v.isPressed || v.isFocused)
            v.visibility=if(visible)VISIBLE else INVISIBLE
        }
    }
    fun arrange(left:Int,right:Int,y:Int,bottom:Int,island:Rect,expanded:Boolean,mode:String,focus:String,rolling:Boolean){
        if(width==0 || height==0 || dragging!="")return
        if(lastMode!=mode || lastFocus!=focus && focus.contains("lock"))reveal()
        lastMode=mode;lastFocus=focus
        if(cam==Cam19.TIKTOK && (open!=expanded || lower!=bottom))invalidate()
        centre=island;open=expanded;lower=bottom
        safe=Rect(left,y,right,max(y+px(48),lower))
        slots.clear()
        val space=min(island.left-left,right-island.right)
        val n=space/px(48)
        val plus=if(n>=3)listOf("AF","LUT","Mode") else if(n==2)listOf("AF","Mode") else listOf("AF")
        val minus=if(n>=2)listOf("Q","Monitor") else listOf("Q")
        for(group in listOf(plus,minus)){
            var used=0
            for((i,id)in group.withIndex()){
                val v=buttons.getValue(id)
                val label=when(id){
                    "AF"->when(focus){"AF focused"->"AF ✓";"AF locked"->"LOCK";"AF missed"->"AF !";"AF seeking"->"AF …";"AF off"->"MF";else->"AF"}
                    "Mode"->mode
                    "Q"->"QMAIN"
                    "LUT"->(old[legacy[2]] as? TextView)?.text?.toString()?.let{Regex("[0-9]{1,3}%").find(it)?.value}?.let{"LUT $it"}?:"LUT"
                    else->id
                }
                val ideal=widths[ids.indexOf(id)]+listOf(0,-9,10,22)[value("$id.width",4)]
                val w=min(px(ideal),space-used-(group.size-i-1)*px(48))
                if(w<px(48))continue
                val x=if(group===plus)left+used else right-used-w
                val r=Rect(x,y,x+w,y+px(48));used+=w;slots[id]=r
                v.invalidate()
                v.faceHeight=listOf(32,28,36,40)[value("$id.height",4)]
                v.face.radius62=listOf(8,4,12,18)[value("$id.radius",4)]
                v.face.alpha=(opacity[value("$id.opacity",opacity.size)]*255/100)
                val short=when(mode){"Pro Video"->"Pro V";"Pro Photo"->"Pro P";"Expert Video"->"Exp V";"Expert Photo"->"Exp P";"Slow motion","Slow Motion"->"Slow";"Hyperlapse"->"Hyper";else->mode}
                val shown=if(id=="Mode" && w<px(76))short else if(w<px(60) && id=="Monitor")"MON" else if(w<px(57) && id=="LUT")"LUT" else label
                val font=listOf(12,11,13,14)[value("$id.font",4)]
                v.label=shown
                val size=min(font.toFloat(),(w/resources.displayMetrics.density-7f)/(shown.length.coerceAtLeast(1)*.59f)).coerceAtLeast(10f)
                v.ink.textSize=size*resources.displayMetrics.scaledDensity
                v.isEnabled= !rolling || id!="Mode"
                v.contentDescription=titles[ids.indexOf(id)]+"  "+label
            }
        }
        for((id,k)in slots){
            val code=prefs.getInt(position(id),-1)
            if(code>=0){
                val r=Rect(k)
                r.offsetTo(left+((safe.width()-k.width())*(code/10001)/10000f).roundToInt(),y+((lower-y-k.height())*(code%10001)/10000f).roundToInt())
                if(valid(id,r))k.set(r)
            }
            buttons.getValue(id).place(k)
        }
        display()
    }
    val speed get()=listOf(260L,0L,145L,420L,prefs.getInt(prefix+"duration",320).coerceIn(80,900).toLong())[value("speed",5)]
    val delay get()=listOf(0,3,5,10,15,30)[value("close",6)]*1000L
    fun edit(selected:String="Q"){
        val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        val dialog=WorkflowSetup.sheet(a,Field58.names[cam.ordinal]+"  /  Top controls",body)
        fun add(label:String,k:String,action:()->Unit){
            body.addView(WorkflowSetup.button(a,label,"edge62_$k"){action()},LinearLayout.LayoutParams(-1,-2))
        }
        fun cycle(title:String,k:String,labels:List<String>){
            var i=value(k,labels.size)
            lateinit var button:Button
            button=WorkflowSetup.button(a,title+"   ·   "+labels[i],"edge62_$k"){
                i=(i+1)%labels.size;prefs.edit().putInt(prefix+k,i).apply()
                button.text=title+"   ·   "+labels[i];reveal()
            }
            body.addView(button,LinearLayout.LayoutParams(-1,-2))
        }
        add("Control   ·   "+titles[ids.indexOf(selected)]+"   ›","next"){dialog.dismiss();edit(ids[(ids.indexOf(selected)+1)%ids.size])}
        cycle("Background","$selected.opacity",opacity.map{"$it%"})
        cycle("Hide","$selected.time",timeout.map{if(it==0)"Pinned" else "$it seconds"})
        cycle("Width","$selected.width",listOf("Standard","Narrow","Wide","Extra wide"))
        cycle("Height","$selected.height",listOf("32 dp","28 dp","36 dp","40 dp"))
        cycle("Type size","$selected.font",listOf("12","11","13","14"))
        cycle("Corner","$selected.radius",listOf("8 dp","4 dp","12 dp","18 dp"))
        add("Reset position for this screen","reset"){prefs.edit().remove(position(selected)).apply();dialog.dismiss();reveal()}
        cycle("Island motion","speed",listOf("Smooth","Instant","Fast","Soft","Custom"))
        val caption=TextView(a).apply{setTextColor(Color.WHITE);gravity=Gravity.CENTER}
        body.addView(caption)
        body.addView(SeekBar(a).apply{
            max=82;progress=(prefs.getInt(prefix+"duration",320)-80)/10
            caption.text="Custom  ·  "+(progress*10+80)+" ms"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(v:SeekBar,i:Int,user:Boolean){caption.text="Custom  ·  "+(i*10+80)+" ms"}
                override fun onStartTrackingTouch(v:SeekBar){}
                override fun onStopTrackingTouch(v:SeekBar){prefs.edit().putInt(prefix+"duration",v.progress*10+80).apply()}
            })
        })
        cycle("Island auto-close","close",listOf("Manual","3 s","5 s","10 s","15 s","30 s"))
        add("Layouts   ·   Save, copy or transfer","layouts"){dialog.dismiss();a.startActivity(Field58.open(a,cam).putExtra("layouts62",true))}
    }
}
