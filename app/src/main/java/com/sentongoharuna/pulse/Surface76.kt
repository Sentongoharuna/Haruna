package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.*
import android.text.*
import android.view.*
import android.widget.*
import kotlin.math.*

internal val night76=0xff060f1c.toInt()
internal val slate76=0xff101f31.toInt()
internal val line76=0xff365369.toInt()
internal val ice76=0xffeef6ff.toInt()
internal val hint76=0xff9bb1c7.toInt()
internal val mint76=0xff6fead0.toInt()
internal val sky76=0xff85bdff.toInt()
internal val warm76=0xffffc383.toInt()
internal fun Context.dp76(n:Int)=(resources.displayMetrics.density*n+0.5f).toInt()
internal fun Context.shape76(fill:Int,stroke:Int=0,r:Int=18)=GradientDrawable().also{
    it.setColor(fill);it.cornerRadius=dp76(r).toFloat()
    if(stroke!=0)it.setStroke(max(1,dp76(1)),stroke)
    if(Glass93.on(this)&&r>=10&&stroke!=0&&Color.alpha(fill)>=192&&
        androidx.core.graphics.ColorUtils.calculateLuminance(fill)<.14){
        val selected=stroke!=line76 && androidx.core.graphics.ColorUtils.calculateLuminance(stroke)>.32
        val sw=Glass93.ink(this)
        Glass93.tint(this,it,r,if(selected)stroke else null,selected,
            swatch=if(fill==slate76 || fill==night76)sw else sw.copy(panel=Glass93.mix(sw.panel,fill,.56f)))
    }
}
internal fun Context.row76(vertical:Boolean=false)=LinearLayout(this).apply{
    orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
    gravity=if(vertical)Gravity.CENTER_HORIZONTAL else Gravity.CENTER_VERTICAL
}
internal fun View.pad76(x:Int,y:Int=x){setPadding(context.dp76(x),context.dp76(y),context.dp76(x),context.dp76(y))}
internal fun LinearLayout.add76(v:View,w:Int=-1,h:Int=-2,weight:Float=0f,m:Int=0){
    val d=context.dp76(m)
    addView(v,LinearLayout.LayoutParams(if(w>0)context.dp76(w) else w,if(h>0)context.dp76(h) else h,weight).apply{setMargins(d,d,d,d)})
}
internal fun Context.type76(title:String,size:Int=15,colour:Int=ice76,strong:Boolean=false)=TextView(this).apply{
    text=title;textSize=size.toFloat()
    if(Glass93.on(context))fontFeatureSettings="tnum"
    setTextColor(colour);includeFontPadding=false;gravity=Gravity.CENTER_VERTICAL
    typeface=Typeface.create(if(strong)"sans-serif-medium" else "sans-serif",Typeface.NORMAL)
    maxLines=1;ellipsize=TextUtils.TruncateAt.END
}
internal fun View.tap76(fn:()->Unit){
    isFocusable=true;setOnClickListener{IslandPhone78.feedback(this);fn()}
    setOnTouchListener{v,e->
        if(e.actionMasked==MotionEvent.ACTION_DOWN || e.actionMasked==MotionEvent.ACTION_CANCEL || e.actionMasked==MotionEvent.ACTION_UP){
            val f=if(e.actionMasked==MotionEvent.ACTION_DOWN)0.94f else 1f
            if(Island89.motion(v.context)){
                val rebound=Glass93.on(v.context)&&Glass93.get(v.context,"pace")==0&&f==1f
                v.animate().scaleX(f).scaleY(f).setDuration(if(rebound)220L else 94L)
                    .setInterpolator(if(rebound)android.view.animation.OvershootInterpolator(1.45f)
                        else android.view.animation.DecelerateInterpolator()).start()
            }else if(f==1f){v.animate().cancel();v.scaleX=1f;v.scaleY=1f}
        };false
    }
}
internal fun Context.btn76(title:String,fn:()->Unit)=type76(title,14,mint76,true).apply{
    if(Glass93.on(context)){
        accessibilityDelegate=object:View.AccessibilityDelegate(){
            override fun onInitializeAccessibilityNodeInfo(host:View,info:android.view.accessibility.AccessibilityNodeInfo){
                super.onInitializeAccessibilityNodeInfo(host,info);info.className=Button::class.java.name
            }
        }
        if(Glass93.get(context,"type")>0)textSize=if(Glass93.get(context,"type")==1)16f else 18f
    }
    minHeight=dp76(48);pad76(7,4);gravity=Gravity.CENTER;maxLines=2;background=if(Island89.on(context))Island89.skin(context)else shape76(slate76,line76,15);tap76(fn)
}
internal fun Context.badge76(who:Person76,big:Boolean=false,side:Int=44):TextView{
    val accent=DuDirectory.colour(IslandPhone67.get(this,"colour",who.phone),listOf(mint76,sky76,warm76,0xffc4abff.toInt())[(who.name.hashCode() ushr 1)%4])
    return type76(who.initials.ifBlank{"?"},if(big)34 else 16,accent,true).apply{
        gravity=Gravity.CENTER
        background=shape76(Color.argb(36,Color.red(accent),Color.green(accent),Color.blue(accent)),0,side)
    }
}
internal class Icon76(ctx:Context,val id76:String,val ink:Int=hint76):View(ctx){
    val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=ink;style=Paint.Style.STROKE;strokeWidth=1.75f;strokeJoin=Paint.Join.ROUND;strokeCap=Paint.Cap.ROUND}
    override fun onDraw(c:Canvas){
        val d=min(width,height)/30f;c.save();c.translate(width/2-12*d,height/2-12*d);c.scale(d,d)
        fun l(x:Int,y:Int,z:Int,w:Int)=c.drawLine(x.toFloat(),y.toFloat(),z.toFloat(),w.toFloat(),pen)
        fun ring(x:Int,y:Int,r:Float)=c.drawCircle(x.toFloat(),y.toFloat(),r,pen)
        when(id76){
            "dial"->{pen.style=Paint.Style.FILL;for(i in 0..2)for(j in 0..2)ring(5+7*i,5+7*j,1.95f)}
            "people"->{ring(9,8,4f);c.drawArc(2f,14f,16f,25f,180f,180f,false,pen);c.drawArc(10f,4f,19f,12f,-65f,130f,false,pen);c.drawArc(9f,14f,22f,25f,285f,75f,false,pen)}
            "recent"->{ring(12,12,9f);l(12,6,12,12);l(12,12,16,14)}
            "choice"->{for(i in 0..2){val y=i*7+5;val x=if(i==1)15 else 8;l(2,y,x-3,y);l(x+3,y,22,y);ring(x,y,2.6f)}}
            "back"->{l(15,5,8,12);l(8,12,15,19)}
            "more"->{pen.style=Paint.Style.FILL;for(i in 0..2)ring(5+i*7,12,1.75f)}
            "next"->{l(9,6,15,12);l(15,12,9,18)}
            "arrow"->{l(5,19,18,6);l(18,6,8,6);l(18,6,18,16)}
            "find"->{ring(10,10,6.7f);l(15,15,21,21)}
            "plus"->{l(12,4,12,20);l(4,12,20,12)}
            "del"->{c.drawPath(Path().apply{moveTo(2f,12f);lineTo(8f,5f);lineTo(22f,5f);lineTo(22f,19f);lineTo(8f,19f);close()},pen);l(12,10,16,14);l(12,14,16,10)}
            "call"->{pen.style=Paint.Style.FILL;c.drawPath(Path().apply{
                moveTo(6f,2f);lineTo(3f,3f);quadTo(1f,4f,3f,9f);quadTo(7f,19f,17f,22f);quadTo(20f,23f,21f,20f)
                lineTo(22f,17f);lineTo(16f,14f);lineTo(14f,16f);quadTo(10f,14f,8f,10f);lineTo(10f,8f);lineTo(7f,2f);close()
            },pen)}
            "signal"->{for(i in 0..3)l(4+5*i,19,4+5*i,16-4*i)}
            "sim"->{c.drawPath(Path().apply{moveTo(5f,8f);lineTo(11f,2f);lineTo(19f,2f);lineTo(19f,22f);lineTo(5f,22f);close()},pen);l(10,13,10,17);l(14,13,14,17)}
            "mute"->{c.drawRoundRect(8f,2f,16f,15f,4f,4f,pen);c.drawArc(5f,5f,19f,19f,0f,180f,false,pen);l(12,19,12,22);l(3,3,21,21)}
            "down"->{l(6,9,12,15);l(12,15,18,9)}
            "end"->{pen.strokeWidth=5f;c.drawArc(3f,9f,21f,22f,190f,160f,false,pen)}
        }
        c.restore()
    }
}
internal class Wave76(ctx:Context,val preview:Boolean=false):View(ctx){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=mint76;strokeCap=Paint.Cap.ROUND}
    override fun onDraw(c:Canvas){
        val reduced= !SignalLights.motion(context)
        val effect=IslandPhone78.value(context,"motion76","Wave")
        val t=if(reduced || !Island89.motion(context) || effect=="Still")0.0 else android.os.SystemClock.elapsedRealtime()/260.0
        val magnitude=if(preview)0.87f else if(IslandAppCallState.muted)0f else Call76.level
        val n=(width/context.dp76(5).coerceAtLeast(1)).coerceIn(6,48)
        pen.strokeWidth=width/n*.49f
        for(i in 0 until n){
            val wave=when(effect){"Pulse"->abs(sin(t*2));"Breathe"->.5+.45*sin(t*.6);"Slide"->abs(sin(t-i*.23));else->abs(sin(i*2.2+t)*cos(i*.41-t*.5))}
            val h=(height*.05+height*.42*magnitude*wave).toFloat()
            val x=(i+.5f)*width/n;c.drawLine(x,height*.5f-h,x,height*.5f+h,pen)
        }
        if(t!=0.0 && isShown)postInvalidateDelayed(85)
    }
}
internal fun Activity.info76(title:String,message:String){
    AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("Close",null).show()
}
internal fun Activity.pick76(title:String,items:List<String>,chosen:(Int)->Unit){
    if(items.isEmpty()){info76(title,"Nothing available");return}
    AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()){_,i->chosen(i)}.setNegativeButton("Cancel",null).show()
}
internal fun Activity.edit76(title:String,value:String="",hint:String="",limit:Int=160,apply:(String)->Unit){
    val box=EditText(this).apply{setText(value);this.hint=hint;filters=arrayOf(InputFilter.LengthFilter(limit))}
    AlertDialog.Builder(this).setTitle(title).setView(box).setPositiveButton("Save"){_,_->apply(box.text.toString().trim())}.setNegativeButton("Cancel",null).show()
}
