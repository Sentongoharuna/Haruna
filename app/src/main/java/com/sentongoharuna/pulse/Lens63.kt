package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.os.SystemClock
import android.view.*
import android.widget.*
import kotlin.math.*

/** Preview-local lens shortcuts. The imaging pipeline only changes in the existing editors. */
internal class Lens63(private val a:Activity,private val camera:Cam19,
                      private val invoke:(String)->Unit,private val pulse:()->Unit):LinearLayout(a){
    companion object {
        val placement=listOf("Follow touch","Stay where dropped","Left edge","Right edge","Off")
        val clock=listOf("5 s","1 s","3 s","10 s","15 s","30 s","Pinned")
        val measures=listOf("Compact","Small","Large")
    }
    private val prefs=WorkflowSetup.prefs(a)
    private val prefix="edge62.$camera."
    private fun dp(v:Int)=a.px15(v)
    private val range=Rect()
    private val origin=Rect()
    private val manager=a.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
    private val slop=ViewConfiguration.get(a).scaledTouchSlop
    private var key=""
    private var saved=-1
    private var temp=-1
    private var place=0
    private var blocked=false
    private var born=false
    private var gen=0L
    private var span=0
    private var row=0
    private var currentSize=-1
    private var held=false
    private var moving=false
    private var finger=-1
    private var startedX=0f
    private var startedY=0f
    private val captions=listOf("Zoom","Aperture and optics","Exposure compensation")
    private val ids=listOf("Zoom","Iris","Light")
    private val names=listOf("Zoom","Optics","EV")
    private inner class Tile(val slot:Int):View(a){
        val face=ToolFace60(this).apply{radius62=10;alpha=0}
        val box=RectF()
        var caption=names[slot]
        var sub=""
        val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply{
            typeface=Typeface.create("sans-serif",Typeface.NORMAL)
            textAlign=Paint.Align.CENTER;strokeJoin=Paint.Join.ROUND
        }
        init{
            tag="lens63_"+ids[slot]
            isFocusable=true;isSoundEffectsEnabled=false
            contentDescription=captions[slot]
            setOnClickListener{CameraButtonSetup.feedback(this);wake();invoke(ids[slot])}
        }
        override fun getAccessibilityClassName():CharSequence=Button::class.java.name
        fun change(value:String,detail:String=""){
            if(caption==value && sub==detail)return
            caption=value;sub=detail;contentDescription=captions[slot]+"  "+value+"  "+detail
            invalidate()
        }
        override fun onDraw(c:Canvas){
            val h=dp(when(currentSize){1->29;2->40;else->34})
            box.set(dp(2).toFloat(),(height-h)*.5f,width-dp(2).toFloat(),(height+h)*.5f)
            face.render(c,box,Color.WHITE)
            val density=resources.displayMetrics.density
            fun line(s:String,y:Float,sp:Float){
                ink.textSize=sp*resources.displayMetrics.scaledDensity
                val w=ink.measureText(s)
                if(w>width-dp(9))ink.textSize*=(width-dp(9))/w
                val baseline=y-.5f*(ink.ascent()+ink.descent())
                ink.strokeWidth=density*1.28f;ink.style=Paint.Style.STROKE;ink.color=0xe2090909.toInt()
                c.drawText(s,width*.5f,baseline,ink)
                ink.style=Paint.Style.FILL;ink.color=Color.WHITE;c.drawText(s,width*.5f,baseline,ink)
            }
            val label=when(currentSize){1->11f;2->14f;else->12.5f}
            if(sub.isEmpty())line(caption,height*.5f,label)
            else{
                line(caption,height*.5f-h*.16f,label-.75f)
                line(sub,height*.5f+h*.20f,label*.73f)
            }
            if(!born){born=true;wake()}
        }
        private fun press(active:Boolean){
            isPressed=active
            if(SignalLights.motion(a)){
                val size=if(active).94f else 1f
                animate().scaleX(size).scaleY(size).setDuration(if(active)65 else 135).start()
            }
            invalidate()
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    if(held)return false
                    wake()
                    held=true;moving=false;finger=e.getPointerId(0)
                    startedX=e.rawX;startedY=e.rawY
                    val x=translationStart(true);val y=translationStart(false)
                    origin.set(x,y,x+span,y+row)
                    parent.requestDisallowInterceptTouchEvent(true)
                    press(true)
                }
                MotionEvent.ACTION_MOVE->if(held && e.pointerCount==1 && finger==e.getPointerId(0)){
                    val dx=e.rawX-startedX;val dy=e.rawY-startedY
                    if(!moving && dx*dx+dy*dy>slop*slop){
                        moving=true;pulse()
                    }
                    if(moving)at(origin.left+dx.roundToInt(),origin.top+dy.roundToInt())
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_POINTER_DOWN->{
                    if(!held)return true
                    val commit=e.actionMasked==MotionEvent.ACTION_UP && e.getPointerId(0)==finger
                    held=false;press(false);parent.requestDisallowInterceptTouchEvent(false);wake()
                    if(!commit){at(origin.left,origin.top)}
                    else if(moving){
                        saved=encode();temp=-1
                        prefs.edit().putInt(key,saved).apply();pulse()
                    }else performClick()
                    moving=false;finger=-1
                }
            }
            return true
        }
    }
    private val tiles=(0..2).map{Tile(it)}
    init{
        tag="lens63_row";orientation=HORIZONTAL;isBaselineAligned=false
        visibility=INVISIBLE
        for(v in tiles)addView(v,LayoutParams(dp(48),dp(48)))
    }
    private fun translationStart(horizontal:Boolean)=if(horizontal)translationX.roundToInt() else translationY.roundToInt()
    private fun encode():Int{
        val u=(translationStart(true)-range.left)*10000/max(1,range.width()-span)
        val v=(translationStart(false)-range.top)*10000/max(1,range.height()-row)
        return u.coerceIn(0,10000)*10001+v.coerceIn(0,10000)
    }
    private fun at(x:Int,y:Int){
        val end=max(range.left,range.right-span)
        translationX=when{
            place==2->range.left
            place==3->end
            x-range.left<=dp(10)->range.left
            end-x<=dp(10)->end
            else->x
        }.toFloat()
        translationY=y.coerceIn(range.top,max(range.top,range.bottom-row)).toFloat()
    }
    private fun restore(){
        val code=if(temp>=0)temp else saved
        val u=if(code<0)1f else code/10001/10000f
        val v=if(code<0).73f else code%10001/10000f
        at(range.left+((range.width()-span)*u).roundToInt(),range.top+((range.height()-row)*v).roundToInt())
    }
    fun wake(){gen=SystemClock.elapsedRealtime()}
    fun reset(){
        if(key.isNotEmpty())prefs.edit().remove(key).apply()
        saved=-1;temp=-1;wake();restore()
    }
    fun preview(x:Float,y:Float){
        if(blocked || held || place==4 || !range.contains(x.toInt(),y.toInt()))return
        if(isShown && x>=translationX && x<translationX+span && y>=translationY && y<translationY+row)return
        wake()
        if(place!=1 && !manager.isTouchExplorationEnabled){
            // Keep the focus target clear. Follow the tapped height on the nearest edge.
            at(if(x<range.centerX())range.left else range.right-span,y.roundToInt()-row/2)
            temp=encode()
        }
        visibility=VISIBLE
    }
    fun report(zoom:String,aperture:String,ev:String,format:String){
        tiles[0].change(zoom);tiles[1].change(aperture);tiles[2].change(ev,format)
    }
    fun arrange(safe:Rect,shape:String,suppress:Boolean){
        if(held)return
        val id=prefix+shape+".Lens.xy"
        val defaultPlace=when(Camera65Layout.hand(a)){"Left"->2;"Right","Both"->3;else->0}
        val pos=prefs.getInt(prefix+"Lens.place",defaultPlace).coerceIn(0,4)
        val size=prefs.getInt(prefix+"Lens.size",0).coerceIn(0,2)
        if(key!=id || pos!=place){
            key=id;place=pos;saved=prefs.getInt(key,-1);temp=-1;wake()
        }
        if(currentSize!=size){
            currentSize=size
            val widths=when(size){1->intArrayOf(48,54,58);2->intArrayOf(62,78,84);else->intArrayOf(50,64,68)}
            row=dp(48);span=0
            for(i in tiles.indices){
                val w=dp(widths[i]);span+=w
                tiles[i].layoutParams=LayoutParams(w,row)
            }
        }
        range.set(safe)
        blocked=suppress || place==4 || range.width()<span || range.height()<row
        val delay=longArrayOf(5000L,1000L,3000L,10000L,15000L,30000L,0L)[prefs.getInt(prefix+"Lens.time",0).coerceIn(0,6)]
        val wanted=!blocked && (!born || delay==0L || SystemClock.elapsedRealtime()-gen<delay || hasFocus() || manager.isTouchExplorationEnabled)
        visibility=if(wanted)VISIBLE else INVISIBLE
        if(wanted)restore()
    }
}
