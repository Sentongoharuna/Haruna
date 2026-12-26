package com.sentongoharuna.pulse

import android.app.Activity
import android.app.KeyguardManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.*
import android.widget.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.*

internal object Beacon95 {
    const val tag="du.coach95"
    fun blocked(a:Activity):Boolean=a is DuRing76 || a.isFinishing || a.isDestroyed ||
        a.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true
    fun wire(a:Activity,root:FrameLayout,b:TextView,floating:Boolean){
        val d=a.resources.displayMetrics.density
        fun px(n:Int)=(n*d+.5f).toInt()
        val prefs=Guidance95.prefs(a)
        var key=Guidance95.key(a,root)
        val dialogKey=if(key=="Options")Session951.dialogId(a,root) else null
        fun legacy()="position/"+Steps952.placement(a,root,key,dialogKey?:key)
        fun position()="position/"+Steps952.stable(a,root,key)+(dialogKey?.let{"/"+it}?: "")
        var size=48
        var lastAppearance=""
        var dragging=false
        var left=0f;var top=0f
        var lastLayout=""
        var active=false
        var lastLesson=""
        var advisedAt=-60000L
        fun look(){
            val dock=IconDock973.forHost(a)?.takeIf{prefs.getBoolean("solid32",true)}
            val inspecting=root.findViewWithTag<View>(TouchCoach994.TAG)!=null
            val colour=if(inspecting)0xff59f2ea.toInt() else dock?.let{when{it.rolling->SignalLights.RED;it.saved->SignalLights.MINT;else->it.hue}}?:prefs.getInt("tint",0xffa8e6ff.toInt()).takeIf{Rgb18.valid(it)}?:0xffa8e6ff.toInt()
            val opacity=prefs.getInt("fill",0).coerceIn(0,100)
            val width=prefs.getInt("line",10).coerceIn(5,30)
            val wanted=if(floating)prefs.getInt("size",48).coerceIn(48,72)else 48
            val state="${dock!=null}/$colour/$opacity/$width/$wanted/$active"
            if(state==lastAppearance)return
            lastAppearance=state
            size=wanted
            if(floating && b.layoutParams!=null)b.layoutParams=b.layoutParams.apply{height=px(size);this.width=height}
            b.text="?";b.gravity=Gravity.CENTER;b.setTextColor(if(dock!=null && FieldLevels9732.luma(colour)>132)0xff071724.toInt() else Color.WHITE);b.textSize=size*.41f
            b.typeface=Typeface.DEFAULT_BOLD
            val circle=GradientDrawable().apply{
                shape=GradientDrawable.OVAL
                setColor(if(dock!=null)colour or Color.BLACK else Color.argb(opacity*255/100,6,19,33))
                setStroke((d*width/10f).roundToInt().coerceAtLeast(1),colour)
            }
            val rim=android.graphics.drawable.InsetDrawable(circle,px(4))
            b.background=android.graphics.drawable.LayerDrawable(arrayOf(rim,GlassInk17(b)))
            if(dock!=null && active && dock.animate && !dock.limited && !dock.access.has(4) && IconDock973.allowed()){
                b.scaleX=.92f;b.scaleY=.92f;b.animate().scaleX(1f).scaleY(1f).setDuration(230).start()
            }
            b.setPadding(0,0,0,0)
            b.foreground=if(active)android.graphics.drawable.InsetDrawable(GradientDrawable().apply{
                shape=GradientDrawable.OVAL;setColor(0xff91f5cd.toInt());setStroke(px(1),0xff092133.toInt())
            },px(size-14),px(4),px(4),px(size-14))else null
        }
        fun limits():Rect{
            val main=root===a.window.decorView
            val insets=if(main)ViewCompat.getRootWindowInsets(root)?.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()) else null
            val l=px(5)+(insets?.left?:0);val t=px(4)+(insets?.top?:0)
            return Rect(l,t,max(l,root.width-px(size+5)-(insets?.right?:0)),
                max(t,root.height-px(size+6)-(insets?.bottom?:0)))
        }
        fun move(x:Float,y:Float,area:Rect){
            b.x=x.coerceIn(area.left.toFloat(),area.right.toFloat())
            b.y=y.coerceIn(area.top.toFloat(),area.bottom.toFloat())
        }
        fun place(force:Boolean=false){
            if(!floating || dragging || root.width==0||b.width<=0)return
            val area=limits()
            val slot=position()
            val stored=prefs.getString(slot,null)?:prefs.getString(legacy(),null)?:prefs.getString("position/"+(dialogKey?:key),"").orEmpty()
            val layout="$slot/$area/$stored/$size/${b.left}/${b.top}"
            if(!force&&layout==lastLayout)return
            lastLayout=layout
            val reserved=if(root!==a.window.decorView && !prefs.contains(slot))root.findViewWithTag<View>("dock973_coach_space") else null
            if(reserved!=null && reserved.isShown && reserved.width>0 && b.width<=reserved.width){
                val anchor=IntArray(2);val origin=IntArray(2)
                reserved.getLocationOnScreen(anchor);root.getLocationOnScreen(origin)
                move((anchor[0]-origin[0]+(reserved.width-b.width)/2).toFloat(),
                    (anchor[1]-origin[1]+(reserved.height-b.height)/2).toFloat(),area)
                return
            }
            val saved=stored.split(",").mapNotNull{it.toIntOrNull()?.takeIf{n->n in 0..1000}}
            val targetX=area.left+(saved.getOrNull(0)?:0)*area.width()/1000f
            val studio=a is Studio943 && root===a.window.decorView
            val defaultY=when{studio->240;a is DevelopUgandaCameraActivity->645;else->1000}
            val targetY=area.top+(saved.getOrNull(1)?:defaultY)*area.height()/1000f
            // Geometry only. Never inspect text, contact labels, or messages for placement.
            val obstacles=mutableListOf<Rect>()
            val origin=IntArray(2);root.getLocationOnScreen(origin)
            fun visit(v:View){
                if(v===b || !v.isShown || v.alpha<.1f || v.width<=0 || v.height<=0)return
                if(studio && v.tag=="film.controls965"){
                    val xy=IntArray(2);v.getLocationOnScreen(xy)
                    val x=xy[0]-origin[0];val y=xy[1]-origin[1]
                    obstacles.add(Rect(x,y,x+v.width,y+v.height))
                    return
                }
                if((v.isClickable || (v is TextView && root!==a.window.decorView) || v is SeekBar || v is EditText || v.tag=="cine94.status") &&
                    v.height<px(125) && v.width<root.width*.99f){
                    val xy=IntArray(2);v.getLocationOnScreen(xy)
                    val x=xy[0]-origin[0];val y=xy[1]-origin[1]
                    obstacles.add(Rect(x,y,x+v.width,y+v.height))
                }
                if(v is ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))
            }
            visit(root)
            val edge=px(size)
            var best=Double.MAX_VALUE
            fun candidate(x:Int,y:Int){
                val bounds=Rect(x,y,x+edge,y+edge)
                var cost=hypot((x-targetX).toDouble(),(y-targetY).toDouble())
                for(other in obstacles)if(Rect.intersects(bounds,other)){
                    val overlap=(min(bounds.right,other.right)-max(x,other.left))*(min(bounds.bottom,other.bottom)-max(y,other.top))
                    cost+=overlap*2.0
                }
                if(cost<best){best=cost;move(x.toFloat(),y.toFloat(),area)}
            }
            candidate(targetX.toInt(),targetY.toInt())
            if(best>2)for(x in listOf(area.left,area.right))for(i in 0..24)candidate(x,area.top+i*area.height()/24)
        }
        fun open(tab:Int){
            if(blocked(a))return
            if(prefs.getBoolean("haptic",true))b.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            TouchCoach994.dismiss(root)
            CoachPanel95.open(a,root,tab)
        }
        b.setOnClickListener{
            if(TouchCoach994.supports(a)&&prefs.getBoolean("compact994",true)){
                TouchCoach994.toggle(a,root,b)
            }else open(0)
        }
        b.setOnLongClickListener{
            if(!blocked(a)){
                if(Guidance95.busy(a))open(1)else Coach87.open(a,key,true)
            }
            true
        }
        var long=false
        var second=false
        val single=Runnable{if(b.isAttachedToWindow&&b.isShown&&b.hasWindowFocus())b.performClick()}
        var waiting=false
        val hold=Runnable{if(!dragging&&b.isPressed){long=true;b.performLongClick()}}
        var sx=0f;var sy=0f
        var down=0L
        var lastUp=0L
        b.setOnTouchListener{_,e->
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    down=e.eventTime;second=waiting && down-lastUp<=ViewConfiguration.getDoubleTapTimeout()
                    waiting=false;b.removeCallbacks(single)
                    sx=e.rawX;sy=e.rawY;left=b.x;top=b.y;dragging=false;long=false;b.isPressed=true
                    b.postDelayed(hold,ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE->{
                    val dx=e.rawX-sx;val dy=e.rawY-sy
                    if(!long&&abs(dx)+abs(dy)>ViewConfiguration.get(a).scaledTouchSlop){
                        b.removeCallbacks(hold);dragging=true;b.isPressed=false
                        if(floating)move(left+dx,top+dy,limits())
                    }
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                    b.removeCallbacks(hold);b.isPressed=false
                    val dy=e.rawY-sy
                    when{
                        e.actionMasked==MotionEvent.ACTION_CANCEL || long->Unit
                        abs(dy)>px(60)&&abs(e.rawX-sx)<px(28)&&e.eventTime-down<230->if(dy<0)open(1)else open(3)
                        dragging&&floating->{
                            val r=limits()
                            val x=((b.x-r.left)*1000/max(1,r.width())).roundToInt()
                            val y=((b.y-r.top)*1000/max(1,r.height())).roundToInt()
                            prefs.edit().putString(position(),"$x,$y").apply()
                        }
                        dragging->Unit
                        second->open(1)
                        else->{waiting=true;lastUp=e.eventTime;b.postDelayed(single,ViewConfiguration.getDoubleTapTimeout().toLong())}
                    }
                    dragging=false;place(true)
                }
            }
            true
        }
        val loop=object:Runnable{
            override fun run(){
                if(!b.isAttachedToWindow||a.isDestroyed||a.isFinishing)return
                if(root.hasWindowFocus() && !blocked(a)&&b.isShown){
                    if(root===a.window.decorView)key=Guidance95.key(a,root)
                    val level=Guidance95.level(a,key)
                    val allowed=root.findViewWithTag<View>(TouchCoach994.TAG)==null && level>0 && (a !is DevelopUgandaCameraActivity || !a.quietInterviewCoach()) && DevelopUgandaV271LiveCoach.bool(a,"live_coach",true) && !Guidance95.busy(a)&&prefs.getBoolean("tips",true)
                    val tip=if(allowed)Guidance95.analyse(a,key).firstOrNull{it.priority>=if(level==1)3 else 1} else null
                    active=tip!=null && (tip.priority>=2 || level>=4)
                    if(level==4 && tip!=null && lastLesson!=tip.title && !Guidance95.privatePage(a)
                        && SystemClock.elapsedRealtime()-advisedAt>=60000L){
                        lastLesson=tip.title;advisedAt=SystemClock.elapsedRealtime()
                        a.notice20("Live Coach  ·  "+tip.title+"  ·  Tap ?")
                    }
                    b.contentDescription="Live Coach  ·  $key"+if(active)"  ·  "+tip?.title else ""
                    if(a is DevelopUgandaCameraActivity && root===a.window.decorView)
                        Guidance95.publish(a,if(active && prefs.getBoolean("island",true))tip?.title else null)
                    look();place()
                }
                b.postDelayed(this,3100)
            }
        }
        val layout=View.OnLayoutChangeListener{_,_,_,_,_,_,_,_,_->place()}
        val focus=ViewTreeObserver.OnWindowFocusChangeListener{on->if(on)b.post{look();place(true)}}
        fun start(){
            b.removeCallbacks(loop);look();b.post{place(true)}
            b.postDelayed(loop,1800)
            root.addOnLayoutChangeListener(layout)
            root.viewTreeObserver.addOnWindowFocusChangeListener(focus)
        }
        b.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){start()}
            override fun onViewDetachedFromWindow(v:View){
                b.removeCallbacks(loop);b.removeCallbacks(hold);b.removeCallbacks(single)
                root.removeOnLayoutChangeListener(layout)
                if(root.viewTreeObserver.isAlive)root.viewTreeObserver.removeOnWindowFocusChangeListener(focus)
                if(root===a.window.decorView)Guidance95.publish(a,null)
            }
        })
        if(b.isAttachedToWindow)start()
    }
}
