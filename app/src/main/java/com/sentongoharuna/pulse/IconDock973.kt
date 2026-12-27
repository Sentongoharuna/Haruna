package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import kotlin.math.*
import com.sentongoharuna.pulse.IconLook973.Companion.STYLE
import com.sentongoharuna.pulse.IconLook973.Companion.FIRST
import com.sentongoharuna.pulse.IconLook973.Companion.SECOND
import com.sentongoharuna.pulse.IconLook973.Companion.SYNC
import com.sentongoharuna.pulse.IconLook973.Companion.MIX
import com.sentongoharuna.pulse.IconLook973.Companion.ALPHA
import com.sentongoharuna.pulse.IconLook973.Companion.SIZE
import com.sentongoharuna.pulse.IconLook973.Companion.GLOW
import com.sentongoharuna.pulse.IconLook973.Companion.LIGHT
import com.sentongoharuna.pulse.IconLook973.Companion.WIDTH
import com.sentongoharuna.pulse.IconLook973.Companion.SOFT
import com.sentongoharuna.pulse.IconLook973.Companion.POWER
import com.sentongoharuna.pulse.IconLook973.Companion.SPEED
import com.sentongoharuna.pulse.IconLook973.Companion.PULSE
import com.sentongoharuna.pulse.IconLook973.Companion.MOTION
import com.sentongoharuna.pulse.IconLook973.Companion.TOUCH

internal class IconDock973(val a:Activity, val strip:FoldDock63) {
    companion object {
        fun prefs(c:Context)=c.duSharedPreferences("du.icons973",0)
        fun load(c:Context)=runCatching { IconLook973.decode(prefs(c).getString("current","").orEmpty()) }.getOrElse{IconLook973()}
        private val registry=java.util.WeakHashMap<Activity,java.lang.ref.WeakReference<IconDock973>>()
        fun forHost(a:Activity)=registry[a]?.get()
        @Volatile private var sentUntil=0L
        fun transmit(bps:Long){sentUntil=if(bps>0)SystemClock.elapsedRealtime()+2300L else 0L}
        fun transmitting()=SystemClock.elapsedRealtime()<sentUntil
        fun allowed()=android.os.Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled()
    }
    val store=FieldStore9732(a,strip.cam)
    val access=Access9732(store)
    var look=load(a)
    var hue=CameraPreviewStyle.accent(a)
    var rolling=false
    var saving=false
    var saved=false
    var progress:Float?=null
    var status:Float?=null
    var mic=0f
    var animate=false
    var limited=false
    var checks=0
    private var lastSave:Any?=null
    private var until=0L
    private var selected=-1
    private var departure=0L
    private var end=-1
    private val marker=Paint(Paint.ANTI_ALIAS_FLAG)
    fun attach(){
        registry[a]=java.lang.ref.WeakReference(this)
        strip.post {
            if(strip.isAttachedToWindow){
                selected=(0 until strip.childCount).firstOrNull{strip.getChildAt(it).isSelected}?:-1
                checks=runCatching{
                    val project=DevelopUgandaV28012ProWorkflowConsole.snapshot(a).project
                    prefs(a).getInt("checks.${project.length}.$project",0)
                }.getOrDefault(0)
                redraw()
            }
        }
    }
    fun redraw(){strip.invalidate();for(i in 0 until strip.childCount)strip.getChildAt(i).invalidate()}
    fun update(color:Int,rec:Boolean,loading:Boolean,save:Any?,amount:Float?,segment:Float?,level:Double?,motion:Boolean,slow:Boolean){
        if(save!=lastSave && save!=null)until=SystemClock.uptimeMillis()+850
        if(access.has(9) && strip.isShown && strip.hasWindowFocus() && !rec && ModeFaces.session()==null){
            val report=when{
                save!=null && save!=lastSave->"Take saved"
                !saving && loading->"Saving"
                rolling && !rec->"Recording stopped"
                else->null
            }
            if(report!=null)strip.announceForAccessibility(report)
        }
        strip.arrange99.monitor(rec)
        lastSave=save
        saved=save!=null && SystemClock.uptimeMillis()<until
        val pending14=(a as? DevelopUgandaCameraActivity)?.mainVision101()?.let{it.photos.pending||it.a.photoInProgress()}==true
        hue=color;rolling=rec;saving=loading||(!rec&&pending14);progress=amount;status=segment
        mic=if(rec && level!=null && level.isFinite())sqrt(level.coerceIn(0.0,1.0)).toFloat() else 0f
        limited=rec || slow || a.getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode==true ||
            (a as? DevelopUgandaCameraActivity)?.performance973?.busy()==true
        animate=Glass992.active(a)?.on("still")!=true && motion && allowed() && !access.has(4)
        redraw()
    }
    fun glide(v:View){
        if(access.has(4) || selected<0 || !animate || limited || look.slots[selected][MOTION]==0 || Pro59.spec(a).mark==2)return
        if(!access.has(4))v.animate().scaleX(1.17f).scaleY(1.17f).setDuration(145).setInterpolator(android.view.animation.OvershootInterpolator()).withEndAction{v.animate().scaleX(1f).scaleY(1f).setDuration(125).start()}.start()
        end=strip.indexOfChild(v);departure=SystemClock.uptimeMillis();strip.invalidate()
    }
    fun drawTravel(c:Canvas){
        if(end<0 || selected<0 || strip.vertical99)return
        val from=strip.getChildAt(selected)?:return
        val to=strip.getChildAt(end)?:return
        val t=((SystemClock.uptimeMillis()-departure)*look.slots[selected][SPEED]/33000f).coerceIn(0f,1f)
        val d=a.resources.displayMetrics.density
        val x=from.x+from.width/2f+(to.x+to.width/2f-from.x-from.width/2f)*t*t*(3-2*t)
        val w=d*(6+7*sin(t*Math.PI).toFloat())
        marker.color=hue
        c.drawRoundRect(x-w,4*d,x+w,6.5f*d,2*d,2*d,marker)
        if(t<1f)strip.postInvalidateOnAnimation()
    }
    fun travelling()=end>=0
}

internal class Glyph973(private val v:View,private val index:Int) {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeJoin=Paint.Join.ROUND;strokeCap=Paint.Cap.ROUND}
    private val outline=Path().apply{
        if(index==0){
            fillType=Path.FillType.EVEN_ODD
            moveTo(3f,5.7f);lineTo(6f,5.7f);lineTo(8f,3f);lineTo(15f,3f);lineTo(17f,5.7f)
            lineTo(21f,5.7f);quadTo(23f,5.7f,23f,9f);lineTo(23f,18f);quadTo(23f,21f,20f,21f)
            lineTo(4f,21f);quadTo(1f,21f,1f,18f);lineTo(1f,9f);quadTo(1f,5.7f,3f,5.7f);close()
            addCircle(11.5f,13f,5.3f,Path.Direction.CW)
        }else if(index==6){
            fillType=Path.FillType.EVEN_ODD
            addRoundRect(2f,9f,22f,22f,2f,2f,Path.Direction.CW)
            moveTo(10f,12f);lineTo(16f,15.5f);lineTo(10f,19f);close()
        }else if(index==2){
            moveTo(10f,2f);lineTo(14f,2f);quadTo(15f,6f,20f,6.5f);lineTo(20f,10.5f)
            quadTo(17f,10.5f,14f,8.5f);lineTo(14f,16.5f);cubicTo(14f,24f,2f,24f,2f,16.5f)
            quadTo(2f,11f,8.7f,11f);lineTo(8.7f,15f);cubicTo(4f,14.5f,6f,21f,9.8f,17f);close()
        }
    }
    private var hash=0L
    private var gradient:Shader?=null
    private var press=1f
    fun draw(c:Canvas,r:IntArray,state:IconDock973,active:Boolean){
        val now=SystemClock.uptimeMillis()
        val t992=Glass992.active(v.context)
        val moving=t992?.on("still")!=true && !state.access.has(4) && state.animate && r[MOTION]>0 && v.hasWindowFocus()
        val slow=state.limited
        val t=now*r[SPEED].toDouble()/100000*((t992?.get("speed")?:50)+50)/100
        val power=if(moving)r[MOTION]/100f*(t992?.get("move")?:50)/50f else 0f
        val beat=if(state.rolling)cos(now*.0055*r[PULSE]/100) else sin(now*.0026*r[PULSE]/100)
        val target=if(v.isPressed && moving)1f-(t992?.get("bounce")?:30)*.004f else 1f
        if(moving&&abs(press-target)>.015f)v.postInvalidateOnAnimation()
        press=if(abs(press-target)<.006f || !moving)target else press+(target-press)*.42f
        val z=press*r[SIZE]/100f*(if(active)1.12f else 1f)*(1+if(active&&!slow)beat.toFloat()*.032f*power*(t992?.get("breath")?:50)/50f else 0f)
        c.save();c.translate(12f,12f);c.scale(z,z);c.translate(-12f,-12f)
        val fg=if(state.access.has(2))Color.WHITE else if(t992?.on("override")==true)t992.col("icon") else if(r[SYNC]==1)state.hue else r[FIRST] or Color.BLACK
        val bg=r[SECOND] or Color.BLACK
        val alpha=if(state.access.has(2))255 else r[ALPHA]*255/100*(if(active)t992?.get("intensity")?:100 else 100)/100
        val style=r[STYLE]
        if(active && style!=1 && style!=4){
            p.shader=null;p.color=fg;p.alpha=if(v.isPressed)112 else 31;p.style=Paint.Style.FILL
            c.drawRoundRect(-1f,-1f,25f,25f,10f,10f,p)
        }
        val key=(fg.toLong() shl 32) or ((bg and 0xffffff).toLong() shl 8) or (r[MIX]+style*8).toLong()
        if(hash!=key){
            hash=key
            gradient=when(r[MIX]){
                1->LinearGradient(1f,12f,23f,12f,fg,bg,Shader.TileMode.CLAMP)
                2->LinearGradient(12f,1f,12f,23f,fg,bg,Shader.TileMode.CLAMP)
                3->LinearGradient(4f,4f,20f,20f,fg,bg,Shader.TileMode.CLAMP)
                4->RadialGradient(12f,12f,11f,fg,bg,Shader.TileMode.CLAMP)
                else->if(style==3)LinearGradient(12f,1f,12f,23f,Color.WHITE,fg,Shader.TileMode.CLAMP) else null
            }
        }
        fun ink(col:Int=fg,width:Float=0f,opacity:Int=alpha,shade:Boolean=false){
            p.shader=if(shade && !state.access.has(2))gradient else null
            p.color=col;p.alpha=opacity;p.style=if(width>0)Paint.Style.STROKE else Paint.Style.FILL;p.strokeWidth=width
        }
        val light=if(active && state.saved)SignalLights.MINT else if(active && state.rolling)SignalLights.RED else r[GLOW] or Color.BLACK
        if(r[POWER]>0 && style!=1){
            val glow=alpha*r[POWER]/100*r[LIGHT]/100*(if(active)1f else .53f)
            for(i in 1..3){
                ink(light,0f,(glow*(4-i)/9).toInt())
                c.drawCircle(12f,12f,8+r[WIDTH]*.03f+i*r[SOFT]*.019f,p)
            }
        }
        val alt=if(style==2)bg else fg
        for(pass in 0..1){
            val edge=pass==0
            val line=if(style==1)1.55f else 0f
            fun paint(width:Float=line,col:Int=fg,amount:Int=alpha){
                if(edge)ink(if(Color.red(fg)+Color.green(fg)+Color.blue(fg)<145)Color.WHITE else Color.BLACK,width+1.45f,alpha*2/3)
                else ink(col,width,if(style==3)amount*3/4 else amount,col==fg)
            }
            paint()
            when(index){
                0->{
                    c.drawPath(outline,p);c.drawCircle(11.5f,13f,3.15f,p)
                    if(!edge){ink(if(state.rolling)SignalLights.RED else bg,0f,alpha);c.drawCircle(19.7f,8.8f,1.35f,p)}
                }
                1->{
                    c.drawCircle(12f,12f,3f,p)
                    val sending=IconDock973.transmitting()
                    for(i in 0..1){
                        val radius=6.4f+4*i
                        paint(2.3f,if(i==1)alt else fg,if(sending && moving) (alpha*(.7+.3*sin(t*6-i*2))).toInt() else alpha)
                        for(side in 0..1)c.drawArc(12-radius,12-radius,12+radius,12+radius,side*180f-46,92f,false,p)
                    }
                    if(sending && !edge){ink(SignalLights.MINT,0f,alpha);c.drawCircle(12f,12f,2.7f,p)}
                }
                2->{c.save();c.translate(2.1f,1.1f);paint(line,alt);c.drawPath(outline,p);c.restore();paint();c.drawPath(outline,p)}
                3->{
                    c.drawCircle(12f,12f,6.8f,p)
                    paint(2.3f,alt)
                    for(i in 0..3)c.drawArc(2f,2f,22f,22f,i*90f-82,73f,false,p)
                    if(!edge)state.status?.let{ink(SignalLights.RED,2.5f,alpha);c.drawArc(2f,2f,22f,22f,-90f,it*360,false,p)}
                }
                4->{
                    c.drawRoundRect(8f,1f,16f,14f,4f,4f,p);paint(2.4f,alt)
                    c.drawArc(5f,3f,19f,17f,0f,180f,false,p);c.drawLine(12f,17f,12f,21.8f,p);c.drawLine(9f,22f,15f,22f,p)
                    if(!edge && state.mic>0)for(x in listOf(2f,22f))c.drawLine(x,12f,x,12f-9*state.mic,p)
                }
                6->{
                    c.drawPath(outline,p)
                    c.save();c.rotate(-11f,2f,8f);paint(line,alt)
                    c.drawRoundRect(2f,3.6f,22f,8f,1f,1f,p)
                    if(!edge){ink(Color.BLACK,1.35f,alpha);for(x in 6..18 step 6)c.drawLine(x+1f,4f,x-1f,7.6f,p)}
                    c.restore()
                }
                else->for(i in 0..3){
                    val x=2f+i%2*11f;val y=2f+i/2*11f
                    val done=(state.checks and (1 shl i))!=0
                    paint(line,if(done)SignalLights.MINT else if(i==1||i==2)alt else fg,if(!slow && moving)(alpha*(.88+.12*sin(t*3-i))).toInt() else alpha)
                    c.drawRoundRect(x,y,x+9,y+9,2.4f,2.4f,p)
                    if(done && !edge){ink(Color.BLACK,1.2f,alpha);c.drawLine(x+2,y+4,x+4,y+6,p);c.drawLine(x+4,y+6,x+7,y+3,p)}
                }
            }
        }
        if(active&&!state.saving&&!state.rolling&&!state.saved){
            val main=(state.a as? DevelopUgandaCameraActivity)?.mainVision101()
            if(main!=null){
                ink(if(main.a.previewReady14())SignalLights.MINT else 0xffffc46d.toInt(),0f,alpha)
                c.drawCircle(21.5f,2.5f,1.85f,p)
            }
        }
        if(!active && state.saving && !state.rolling){
            ink(state.hue,1.2f,alpha*2/3)
            c.drawArc(1f,1f,23f,23f,-90f,360f*(state.progress?:.2f),false,p)
        }
        if(active && state.saving){
            ink(0xff55dbee.toInt(),1.65f,alpha)
            c.drawArc(-.25f,-.25f,24.25f,24.25f,if(moving && state.progress==null)(now%960)*.375f else -90f,state.progress?.times(360f)?:105f,false,p)
        }else if(active && (state.saved||state.rolling)){
            ink(light,1.6f,(alpha*(if(state.rolling && moving).73+.26*beat else 1.0)).toInt())
            c.drawCircle(12f,12f,12.3f,p)
        }
        c.restore()
        if(moving && v.isShown){
            if(press!=target)v.postInvalidateOnAnimation()
            else if(active || (!slow && index==5) || (index==1 && IconDock973.transmitting()))v.postInvalidateDelayed(if(slow)180L else 60L)
        }
    }
}

/** RTMPS uses a standalone console. Show waves here too, only while positive bitrate callbacks arrive. */
internal class Broadcast973:android.graphics.drawable.Drawable(),Runnable {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=SignalLights.MINT;strokeCap=Paint.Cap.ROUND}
    @Volatile private var host:android.widget.TextView?=null
    fun signal(label:android.widget.TextView){
        host=label
        val d=(label.resources.displayMetrics.density*24).toInt()
        setBounds(0,0,d,d)
        label.setCompoundDrawablesRelative(this,null,null,null)
        label.removeCallbacks(this);run()
    }
    fun stop(){
        val v=host?:return
        v.post{if(!IconDock973.transmitting())run()}
    }
    override fun run(){
        val v=host?:return
        v.removeCallbacks(this)
        if(!v.isAttachedToWindow || !IconDock973.transmitting()){
            if(v.compoundDrawablesRelative[0]===this)v.setCompoundDrawablesRelative(null,null,null,null)
            host=null
        }else{
            invalidateSelf()
            v.postDelayed(this,150)
        }
    }
    override fun draw(c:Canvas){
        c.save();c.scale(bounds.width()/24f,bounds.height()/24f)
        p.style=Paint.Style.FILL;p.alpha=255;c.drawCircle(11f,12f,2.6f,p)
        p.style=Paint.Style.STROKE;p.strokeWidth=2.1f
        for(i in 0..1){
            val r=5.3f+4*i
            p.alpha=if(IconDock973.allowed())(185+70*sin(SystemClock.uptimeMillis()*.006-i*2)).toInt() else 255
            for(s in 0..1)c.drawArc(11-r,12-r,11+r,12+r,s*180f-45,90f,false,p)
        }
        c.restore()
    }
    override fun setAlpha(alpha:Int){p.alpha=alpha}
    override fun setColorFilter(filter:ColorFilter?){p.colorFilter=filter}
    @Deprecated("Android") override fun getOpacity()=PixelFormat.TRANSLUCENT
}
