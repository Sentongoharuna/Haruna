package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.*

/** A transparent touch guide in the camera's own window. No screenshots, camera changes or second stream. */
internal class TouchCoach994 private constructor(
    private val a:Activity,private val host:FrameLayout,private val badge:View
):FrameLayout(a){
    companion object {
        const val TAG="du.touch.coach994"
        fun supports(a:Activity)=!Guidance95.privatePage(a)&&(a is DevelopUgandaCameraActivity||
            a is Cinema94||a is Studio943||a is DevelopUgandaPhotoSuiteActivity||CameraPreviewStyle.cameraContext(a))
        fun dismiss(root:View):Boolean {
            val guide=root.findViewWithTag<TouchCoach994>(TAG)?:return false
            guide.close();return true
        }
        fun toggle(a:Activity,root:FrameLayout,b:View) {
            val old=root.findViewWithTag<TouchCoach994>(TAG)
            if(old!=null){old.close();return}
            if(Beacon95.blocked(a)||!root.isAttachedToWindow||!supports(a))return
            val guide=TouchCoach994(a,root,b)
            root.addView(guide,-1,-1)
        }
    }
    private val d=resources.displayMetrics.density
    private fun px(v:Int)=(v*d+.5f).toInt()
    private val cyan=0xff59f2ea.toInt()
    private val ink=0xff071825.toInt()
    private val card=LinearLayout(a)
    private val scroll=ScrollView(a)
    private val copy=LinearLayout(a)
    private val title=label("Live Coach",16,true)
    private val mode=label("",13,true)
    private val pin=label("Move",13,true)
    private val ring=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE}
    private var target:View?=null
    private val bounds=Rect()
    private val xy=IntArray(2)
    private var bottom=false
    private var follow=Guidance95.busy(a)
    private var swallow=false
    private fun bg(fill:Int,line:Int,radius:Int)=GradientDrawable().apply{
        cornerRadius=px(radius).toFloat();setColor(fill);setStroke(px(1),line)
    }
    private fun label(s:String,size:Int,bold:Boolean=false)=TextView(a).apply{
        text=s;textSize=size.toFloat();setTextColor(Color.WHITE);setLineSpacing(px(2).toFloat(),1f)
        if(bold)typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    }
    private fun button(v:TextView,action:()->Unit)=v.apply{
        gravity=Gravity.CENTER;isFocusable=true;background=bg(0x50203945,0x607eb1bb,18)
        setOnClickListener{action()}
    }
    private fun close(){if(parent===host)host.removeView(this)}
    private fun section(name:String,s:String){
        if(s.isBlank())return
        copy.addView(label(name.uppercase(),11,true).apply{setTextColor(cyan);letterSpacing=.09f;setPadding(0,px(7),0,px(2))})
        copy.addView(label(s,14).apply{setTextColor(0xffedf5fa.toInt())})
    }
    private fun modeText(){
        mode.text=if(follow)"Use + explain" else "Explain only"
        mode.setTextColor(ink);mode.background=bg(cyan,cyan,20)
        mode.contentDescription=mode.text.toString()+". Tap to switch touch mode."
    }
    private fun intro(){
        target=null;invalidate();copy.removeAllViews();title.text="Live Coach"
        section(if(follow)"Controls are live" else "Touch a tool",
            if(follow)"Tap a control to use it and see its guide. Recording and other buttons act normally."
            else "Tap a control to outline it in turquoise and see what it does. This mode keeps your settings unchanged.")
        section("Next",if(follow)"Tap Use + explain to return to safe inspection." else "Tap Explain only to switch to live controls. Move shifts this guide to the other edge.")
        scroll.scrollTo(0,0)
    }
    private fun place(){
        if(width<1||height<1)return
        val ins=ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val t=(ins?.top?:0)+px(8);val b=(ins?.bottom?:0)+px(8)
        val available=max(0,height-t-b)
        val h=min(available,min(px(246),max(px(140),(available*.32f).roundToInt())))
        val w=min(px(370),max(0,width-px(24)-(ins?.left?:0)-(ins?.right?:0)))
        val p=card.layoutParams as LayoutParams
        val g=Gravity.CENTER_HORIZONTAL or if(bottom)Gravity.BOTTOM else Gravity.TOP
        // Keep the bottom shutter area free during a take.
        val margin=b+if(bottom&&Guidance95.busy(a))min(px(92),available-h)else 0
        if(p.width!=w||p.height!=h||p.gravity!=g||p.topMargin!=t||p.bottomMargin!=margin){
            p.width=w;p.height=h;p.gravity=g;p.topMargin=t;p.bottomMargin=margin
            p.leftMargin=ins?.left?:0;p.rightMargin=ins?.right?:0;card.layoutParams=p
        }
    }
    private fun inspect(item:LiveCoach.Item){
        target=item.target
        getLocationOnScreen(xy)
        bottom=item.bounds.centerY()-xy[1]<height/2
        place()
        title.text=item.title.lineSequence().first().take(70)
        copy.removeAllViews()
        val guide=Lesson994.find(item.target?.tag?.toString().orEmpty(),item.title)
        section("What it does",guide?.purpose?:item.detail)
        section("How to use",guide?.steps?:when(item.target){
            is SeekBar->"Drag the slider in small steps. Check the displayed value before releasing."
            is CompoundButton->"Tap once to change the switch. Tap again to restore its previous state."
            else->"Switch to Use + explain, then tap "+item.title.take(55)+". Check its current value before choosing a new one."
        })
        section("What to expect",guide?.result?:if(item.action)"Look for the selected state, value or next panel. If the tool is disabled, check the requirements below." else "This readout changes as the camera or selected setting changes.")
        if(guide!=null&&item.target?.isEnabled!=false)section("On this screen",item.detail)
        if(item.target?.isEnabled==false)section("Unavailable",item.detail)
        if(!follow)section("Explain only","The touch did not change this setting. Tap Explain only to enable live controls.")
        scroll.scrollTo(0,0)
        title.announceForAccessibility(title.text.toString()+". "+(guide?.purpose?:item.detail))
        invalidate()
    }
    private fun select(e:MotionEvent):LiveCoach.Item?{
        val x=e.rawX.toInt();val y=e.rawY.toInt()
        return LiveCoach.hit994(host,x,y)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.actionMasked!=MotionEvent.ACTION_DOWN)return swallow
        if(Beacon95.blocked(a)||!badge.isShown||host.findViewWithTag<View>("cine94.locked993")!=null){close();return false}
        val r=Rect()
        if(badge.getGlobalVisibleRect(r)){
            host.getLocationOnScreen(xy);r.offset(xy[0],xy[1])
            if(r.contains(e.rawX.toInt(),e.rawY.toInt()))return false
        }
        if(Guidance95.busy(a)&&!follow){follow=true;modeText()}
        val hit=select(e)
        if(hit!=null)inspect(hit)
        else if(!follow)intro()
        swallow=!follow
        return swallow
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){super.onSizeChanged(w,h,oldw,oldh);place()}
    override fun onDraw(c:Canvas){
        val v=target?:return
        if(!v.isShown||!v.isAttachedToWindow||!v.getGlobalVisibleRect(bounds))return
        getLocationInWindow(xy);bounds.offset(-xy[0],-xy[1])
        val rect=RectF(bounds);rect.inset(-2*d,-2*d)
        val radius=min(px(26).toFloat(),rect.height()/2)
        ring.color=0xef05101b.toInt();ring.strokeWidth=6*d;c.drawRoundRect(rect,radius,radius,ring)
        ring.color=cyan;ring.strokeWidth=3*d;c.drawRoundRect(rect,radius,radius,ring)
    }
    private val track=ViewTreeObserver.OnPreDrawListener{
        val v=target
        if(v!=null){
            if(!v.isAttachedToWindow||!v.isShown){target=null;invalidate()}
            else {val r=Rect();v.getGlobalVisibleRect(r);getLocationInWindow(xy);r.offset(-xy[0],-xy[1]);if(r!=bounds)invalidate()}
        }
        true
    }
    private val back=object:androidx.activity.OnBackPressedCallback(true){
        override fun handleOnBackPressed(){close()}
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow();viewTreeObserver.addOnPreDrawListener(track)
        if(a is androidx.activity.ComponentActivity&&host===a.window.decorView)a.onBackPressedDispatcher.addCallback(back)
    }
    override fun onDetachedFromWindow(){back.remove();if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(track);super.onDetachedFromWindow()}
    init{
        tag=TAG;setWillNotDraw(false)
        card.orientation=LinearLayout.VERTICAL;card.tag="coach994.card";card.isClickable=true
        card.background=bg(0xf0091926.toInt(),cyan,22);card.setPadding(px(11),px(3),px(11),px(7))
        val header=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL}
        header.addView(label("? ",20,true).apply{setTextColor(cyan)},px(24),-2)
        title.maxLines=1;title.ellipsize=android.text.TextUtils.TruncateAt.END;title.tag="coach994.title"
        header.addView(title,LinearLayout.LayoutParams(0,-2,1f))
        header.addView(button(label("More ↓",11)){
            if(scroll.canScrollVertically(1))scroll.smoothScrollBy(0,max(px(28),scroll.height-px(15)))else scroll.smoothScrollTo(0,0)
        }.apply{contentDescription="Read next part of explanation"},px(58),px(38))
        header.addView(button(label("×",23)){close()}.apply{tag="coach994.close";contentDescription="Close Live Coach"},px(42),px(40))
        card.addView(header,-1,px(44))
        copy.orientation=LinearLayout.VERTICAL;copy.setPadding(px(4),0,px(7),px(12));scroll.addView(copy)
        scroll.isScrollbarFadingEnabled=false;card.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val actions=LinearLayout(a)
        fun slot(v:View,f:Float){actions.addView(v,LinearLayout.LayoutParams(0,-1,f).apply{setMargins(px(2),0,px(2),0)})}
        slot(button(mode){
            if(Guidance95.busy(a)){a.notice20("Controls stay live during a take");return@button}
            follow=!follow;modeText();intro()
        }.apply{tag="coach994.mode"},1.45f)
        slot(button(pin){bottom=!bottom;place()},.85f)
        slot(button(label("Dashboard",12)){close();CoachPanel95.open(a,host,0)}.apply{tag="coach994.dashboard"},1.24f)
        card.addView(actions,-1,px(41))
        addView(card,LayoutParams(-1,-2));modeText();intro()
    }
}
