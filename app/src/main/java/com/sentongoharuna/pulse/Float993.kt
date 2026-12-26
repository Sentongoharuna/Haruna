package com.sentongoharuna.pulse

import android.content.Context
import android.view.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.widget.*
import kotlin.math.*

internal object Touch993 {
    fun zoom(start:Float,end:Float,time:Float,mode:Int):Float{
        val t=time.coerceIn(0f,1f)
        val f=when(mode){1->t*t*(3-2*t);2->t*t;else->t}
        return start+(end-start)*f
    }
    fun axis(start:Int,delta:Float,span:IntRange,slow:Boolean)=
        (start+delta*(span.last-span.first)*(if(slow).15f else 1f)).roundToInt().coerceIn(span)
    fun place(span:Int,length:Int,position:Float)=((span-length).coerceAtLeast(0)*position.coerceIn(0f,1f)).roundToInt()
    fun degrees(x:Float,y:Float)=((atan2(y,x)*180f/PI.toFloat()+450f)%360f)
    fun diff(a:Float,b:Float)=(a-b+540f)%360f-180f
}

/** Each tool stores normalised coordinates in its own space, so it can reopen after a fold. */
internal class Float993(val area:FrameLayout,val id:String,val caption:String,
    val w:Int=270,val h:Int=265,val xStart:Float=.94f,val yStart:Float=.9f,
    val close:()->Unit):LinearLayout(area.context){
    val prefs=context.duSharedPreferences("du.floating993",0)
    fun dp(i:Int)=(resources.displayMetrics.density*i+.5f).toInt()
    private val teal=0xff91ead7.toInt()
    val bar=LinearLayout(context)
    private val head=TextView(context)
    private fun place(){
        if(parent!==area||area.width<=0||area.height<=0)return
        val width=minOf(area.width,dp(prefs.getInt("$id.w",w).coerceIn(208,670)))
        val height=minOf(area.height,dp(prefs.getInt("$id.h",h).coerceIn(188,680)))
        layoutParams=FrameLayout.LayoutParams(width,height)
        x=Touch993.place(area.width,width,prefs.getFloat("$id.x",xStart)).toFloat()
        y=Touch993.place(area.height,height,prefs.getFloat("$id.y",yStart)).toFloat()
    }
    fun attach(){
        area.addView(this,dp(w),dp(h));post{place()}
        val listener=OnLayoutChangeListener{_,l,t,r,b,l0,t0,r0,b0->
            if(r-l!=r0-l0||b-t!=b0-t0)place()
        }
        area.addOnLayoutChangeListener(listener)
        addOnAttachStateChangeListener(object:OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){}
            override fun onViewDetachedFromWindow(v:View){area.removeOnLayoutChangeListener(listener)}
        })
    }
    fun title(s:String){head.text="⠿  "+s}
    fun key(row:LinearLayout,s:String,on:Boolean=false,run:()->Unit):TextView{
        val v=TextView(context).apply{
            text=s;setTextColor(if(on)Color.BLACK else Color.WHITE);textSize=12f
            gravity=Gravity.CENTER;tag="float993."+this@Float993.id+"."+s;isFocusable=true
            setOnClickListener{run()};maxLines=2
            background=GradientDrawable().apply{cornerRadius=dp(20).toFloat();setColor(if(on)teal else 0x80203344.toInt())}
        }
        row.addView(v,LayoutParams(0,-1,1f).apply{setMargins(3,1,3,1)})
        return v
    }
    fun row()=LinearLayout(context).also{addView(it,-1,dp(38))}
    fun fill(v:View){addView(v,LayoutParams(-1,0,1f))}
    private fun move(grip:View,resize:Boolean){
        var sx=0f;var sy=0f;var px=0f;var py=0f
        grip.setOnTouchListener{_,e->
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    bringToFront();sx=e.rawX;sy=e.rawY
                    px=if(resize)width.toFloat()else x;py=if(resize)height.toFloat()else y
                }
                MotionEvent.ACTION_MOVE->{
                    val dx=px+e.rawX-sx;val dy=py+e.rawY-sy
                    if(resize){
                        val ww=minOf(area.width,dx.toInt().coerceIn(dp(208),dp(670)))
                        val hh=minOf(area.height,dy.toInt().coerceIn(dp(188),dp(680)))
                        layoutParams=FrameLayout.LayoutParams(ww,hh)
                        x=minOf(x,(area.width-ww).toFloat());y=minOf(y,(area.height-hh).toFloat())
                    }else{
                        x=dx.coerceIn(0f,max(0,area.width-width).toFloat())
                        y=dy.coerceIn(0f,max(0,area.height-height).toFloat())
                    }
                }
                MotionEvent.ACTION_UP->{
                    val d=resources.displayMetrics.density
                    val edit=prefs.edit().putFloat("$id.x",x/max(1,area.width-width)).putFloat("$id.y",y/max(1,area.height-height))
                    if(resize)edit.putInt("$id.w",(layoutParams.width/d).roundToInt()).putInt("$id.h",(layoutParams.height/d).roundToInt())
                    edit.apply()
                }
                MotionEvent.ACTION_CANCEL->place()
            }
            true
        }
    }
    init{
        orientation=VERTICAL;tag="float993.$id";isClickable=true
        background=GradientDrawable().apply{cornerRadius=dp(20).toFloat();setColor(0xb7091724.toInt());setStroke(dp(1),0x988adbd1.toInt())}
        setPadding(dp(6),dp(3),dp(6),dp(6));addView(bar,-1,dp(40))
        head.setTextColor(teal);head.textSize=13f;head.gravity=Gravity.CENTER_VERTICAL
        head.contentDescription="Move $caption";title(caption)
        bar.addView(head,LayoutParams(0,-1,1f));move(head,false)
        val size=TextView(context).apply{text="⤢";textSize=23f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);contentDescription="Resize $caption"}
        bar.addView(size,dp(42),-1);move(size,true)
        key(bar,"×"){close()}.apply{contentDescription="Close $caption";layoutParams=LayoutParams(dp(40),-1)}
    }
}

/** Relative rotary input. Ignore the discontinuity where 359 degrees meets zero. */
internal class Ring993(c:Context,val span:IntRange,start:Int,val desc:(Int)->String,
    val reset:()->Unit,val commit:(Int)->Unit):View(c){
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val d=resources.displayMetrics.density
    private var pos=start.coerceIn(span).toFloat()
    private val length=max(1,span.last-span.first)
    private var prev=0f
    private var origin=pos
    private var fine=false
    private var resetTap=false
    private val taps=GestureDetector(c,object:GestureDetector.SimpleOnGestureListener(){
        override fun onDown(e:MotionEvent)=true
        override fun onLongPress(e:MotionEvent){fine=true;invalidate()}
        override fun onDoubleTap(e:MotionEvent):Boolean{resetTap=true;reset();return true}
    })
    override fun onDraw(c:Canvas){
        val x=width*.5f;val y=height*.5f;val r=min(x,y)-d*13
        if(r<1)return
        val fraction=(pos-span.first)/length
        paint.style=Paint.Style.STROKE;paint.strokeCap=Paint.Cap.ROUND
        paint.strokeWidth=d*3;paint.color=0xff43596c.toInt()
        c.drawArc(x-r,y-r,x+r,y+r,135f,270f,false,paint)
        paint.color=0xffffce81.toInt();c.drawArc(x-r,y-r,x+r,y+r,135f,270*fraction,false,paint)
        for(i in 0..40){
            val ang=(135+270*i/40.0)*PI/180
            val a=cos(ang).toFloat();val b=sin(ang).toFloat()
            paint.color=if(i<=fraction*40)0xffffce81.toInt()else Color.LTGRAY
            paint.strokeWidth=d
            val tip=r+d*(if(i%5==0)9 else 5)
            c.drawLine(x+r*a,y+r*b,x+tip*a,y+tip*b,paint)
        }
        paint.style=Paint.Style.FILL;paint.textAlign=Paint.Align.CENTER
        paint.color=Color.WHITE;paint.textSize=min(18*d,r*.25f)
        c.drawText(desc(pos.roundToInt()),x,y+paint.textSize/3,paint)
        paint.textSize=min(11*d,r*.16f);paint.color=0xffa2e9db.toInt()
        c.drawText(if(fine)"FINE" else "TURN",x,y+r*.57f,paint)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.actionMasked==MotionEvent.ACTION_DOWN){fine=false;resetTap=false;origin=pos}
        taps.onTouchEvent(e)
        if(resetTap)return true
        val angle=Touch993.degrees(e.x-width/2f,e.y-height/2f)
        when(e.actionMasked){
            MotionEvent.ACTION_MOVE->pos=(pos+Touch993.diff(angle,prev)*length/(if(fine)1800f else 270f)).coerceIn(span.first.toFloat(),span.last.toFloat())
            MotionEvent.ACTION_UP->{fine=false;if(pos.roundToInt()!=origin.roundToInt())commit(pos.roundToInt())}
            MotionEvent.ACTION_CANCEL->{pos=origin;fine=false}
        }
        prev=angle;contentDescription=desc(pos.roundToInt());invalidate();return true
    }
}

/** Let the native SeekBar own clicks, accessibility and change notifications.
 * On a stationary hold rescale only subsequent pointer motion around the current thumb. */
internal fun SeekBar.precision993(reset:()->Unit){
    var fine=false
    var anchor=0f
    var thumb=0f
    var consumed=false
    val detector=GestureDetector(context,object:GestureDetector.SimpleOnGestureListener(){
        override fun onDown(e:MotionEvent)=true
        override fun onDoubleTap(e:MotionEvent):Boolean{
            consumed=true;reset();return true
        }
        override fun onLongPress(e:MotionEvent){
            if(!isAttachedToWindow||consumed)return
            anchor=e.x
            val fraction=progress.toFloat()/max(1,max)
            thumb=paddingLeft+(width-paddingLeft-paddingRight)*(if(layoutDirection==View.LAYOUT_DIRECTION_RTL)1f-fraction else fraction)
            fine=true;performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    })
    setOnTouchListener{_,e->
        if(e.actionMasked==MotionEvent.ACTION_DOWN){fine=false;consumed=false}
        detector.onTouchEvent(e)
        if(fine)e.setLocation(thumb+(e.x-anchor)*.15f,e.y)
        consumed
    }
}
