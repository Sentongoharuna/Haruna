package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import android.widget.TextView
import java.util.WeakHashMap

/** One set of appearance preferences per camera, with shared defaults.
 * Drawing uses a cached snapshot. The view hierarchy and touch areas stay at their original sizes. */
internal object Pro59 {
    data class Spec(
        val size:Int=0,val surface:Int=0,val detail:Boolean=true,
        val glyph:Int=0,val names:Int=0,val tint:Int=0,val mark:Int=0,
        val release:Int=0,val diameter:Int=0,val contrast:Boolean=true,
        val flow:Int=0,val sections:Boolean=true,val jumps:Boolean=true,
        val edge:Int=0,val quick:Int=0,val outline:Boolean=true,val oneAlert:Boolean=true,val mono:Boolean=true
    )
    fun read(c:Context,p:Cam19?):Spec {
        val f=Field58
        fun index(k:String,n:Int=3)=f.index(c,p,"pro59"+k,n)
        fun on(k:String)=f.on(c,p,"pro59"+k)
        return Spec(index("Size"),index("Surface",4),on("Short"),index("Icon"),index("Labels"),
            index("Ink"),index("Active"),index("Release"),index("Diameter"),on("Edge"),
            index("Home"),on("Sections"),on("Jumps"),index("Place"),index("Quick",4),on("Trim"),on("Alert"),on("Mono"))
    }
    private val sessions=WeakHashMap<Context,Spec>()
    fun attach(c:Context,p:Cam19){sessions[c]=read(c,p)}
    private val normal=Spec()
    fun spec(c:Context)=sessions[c] ?: normal
    fun edit(a:Activity,p:Cam19){
        if(ModeFaces.session()!=null)return
        a.startActivity(Field58.open(a,p).putExtra("appearance59",true))
    }
    fun caption(s:Spec,selected:Boolean)=s.names==0 || s.names==1 && selected
    fun zoom(s:Spec)=when(s.glyph){1->.70f;2->1f;else->.82f}
    fun ratio(s:Spec)=when(s.size){1->.73f;2->1f;else->.83f}
    fun ink(c:Context,s:Spec,active:Boolean)=when{
        s.tint==1 || s.tint==2 && !active->Color.WHITE
        else->CameraPreviewStyle.accent(c)
    }
    fun diameter(s:Spec)=when(s.diameter){1->46;2->64;else->54}
    fun shutter(v:View,c:Canvas,st:ShutterHead.State,pen:Paint):Boolean {
        val s=spec(v.context)
        if(s.release==2)return false
        val d=v.resources.displayMetrics.density
        val x=v.width*.5f;val y=v.height*.5f
        val r=minOf(x-d,y-d,diameter(s)*.5f*d)*(if(v.isPressed).95f else 1f)
        if(r<=d*4)return true
        pen.shader=null;pen.style=Paint.Style.STROKE
        if(s.contrast){
            pen.strokeWidth=4.6f*d;pen.color=0xa80a1016.toInt()
            c.drawCircle(x,y,r-d,pen)
        }
        val wait=st==ShutterHead.State.SAVING || st==ShutterHead.State.WAIT || !v.isEnabled
        pen.strokeWidth=d*(if(s.release==1)1.6f else 2.4f)
        pen.color=if(wait)0xb3ffffff.toInt() else Color.WHITE
        c.drawCircle(x,y,r-d,pen)
        val inner=r-5.3f*d
        pen.style=Paint.Style.FILL
        pen.color=when {
            wait->0xc08896a3.toInt()
            s.mono->Color.WHITE
            st==ShutterHead.State.PHOTO->Color.WHITE
            else->0xffff3937.toInt()
        }
        if(st==ShutterHead.State.STOP){
            val half=r*.42f
            if(s.mono){
                pen.color=0xd4111519.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=2.4f*d
                c.drawRoundRect(x-half,y-half,x+half,y+half,3*d,3*d,pen)
                pen.color=Color.WHITE;pen.style=Paint.Style.FILL
            }
            c.drawRoundRect(x-half,y-half,x+half,y+half,3*d,3*d,pen)
        }else if(st==ShutterHead.State.SAVING){
            pen.style=Paint.Style.STROKE;pen.strokeWidth=3*d;pen.color=Color.WHITE
            c.drawArc(x-inner,y-inner,x+inner,y+inner,-90f,245f,false,pen)
        }else if(s.mono && st!=ShutterHead.State.PHOTO){
            // A hollow video shutter, a solid photo disc, and a square during a take.
            pen.style=Paint.Style.STROKE
            pen.strokeWidth=3.6f*d;pen.color=0xba0b0e12.toInt();c.drawCircle(x,y,inner-d,pen)
            pen.strokeWidth=1.9f*d;pen.color=Color.WHITE;c.drawCircle(x,y,inner-d,pen)
        }else c.drawCircle(x,y,if(s.release==1)inner*.78f else inner,pen)
        return true
    }
}

/** Draw the visible key within its full accessibility target. No scaled touch coordinates. */
internal class KeyFace59 {
    private val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
        typeface=Typeface.create("sans-serif",Typeface.NORMAL);textAlign=Paint.Align.CENTER
    }
    private val box=RectF()
    private var tool:ToolFace60?=null
    private var old=""
    private var detail=false
    private var lines=listOf<String>()
    fun draw(v:TextView,c:Canvas):Boolean{
        val q=Pro59.spec(v.context)
        if(q.surface==2)return false
        val tag=v.tag as? String ?:return false
        val text=v.text.toString().trim()
        if(text.isEmpty())return false
        if(old!=text || detail!=q.detail){
            old=text;detail=q.detail
            val label=when{
                !q.detail->text
                tag=="v287_main_q_button"->"Q Main"
                tag=="camera_mode_settings"->"Settings"
                tag=="develop_uganda_v235_live_grade_panel"->text.substringBefore('\n').replace(" • "," ").replace(" · "," ")
                tag=="power58" && text.contains('%')->text.substringAfter("⚡").trim()
                else->text
            }
            lines=label.lines().take(2)
        }
        val d=v.resources.displayMetrics.density
        val font=v.resources.configuration.fontScale.coerceIn(.94f,1.32f)
        val h=minOf(v.height-2*d,(if(lines.size>1)44f else 38f)*d*Pro59.ratio(q)*font)
        // A centred single-line TextView can scroll over a very wide text layout.
        // Match View.drawBackground and place the small face in viewport coordinates.
        val x=v.scrollX+v.width*.5f;val y=v.scrollY+v.height*.5f
        val mode=tag.startsWith("m4_") || tag.startsWith("layout21_")
        val pad=if(mode)3*d else if(q.size==1)5*d else 8*d
        val max=(v.width-2*pad-2*d).coerceAtLeast(1f)
        val sp=when(q.size){1->11.5f;2->14.5f;else->13f}
        paint.isSubpixelText=true
        paint.typeface=if(v.isPressed || v.isSelected)Typeface.create("sans-serif-medium",Typeface.NORMAL) else Typeface.DEFAULT
        paint.textSize=minOf(d*sp*font,h/(if(lines.size>1)2.55f else 1.5f))
        var w=0f
        for(t in lines)w=maxOf(w,paint.measureText(t))
        if(w>max)paint.textSize=(paint.textSize*max/w).coerceAtLeast(10f*d)
        val corner=tag in listOf("mode57_handle","monitor58","power58","key60_jump","camera_mode_settings","v287_main_q_button")
        val half=if(corner && q.surface==0 && q.edge!=2)minOf(v.width*.5f-2*d,if(tag=="mode57_handle" || tag=="power58" || tag=="key60_jump" || tag=="monitor58")49*d else 38*d)
            else minOf(v.width*.5f-d,(w*.5f+pad).coerceAtLeast(20*d))
        box.set(x-half,y-h*.5f,x+half,y+h*.5f)
        paint.style=Paint.Style.FILL
        if(q.surface==0){
            val key=tool ?: ToolFace60(v).also{tool=it}
            val tint=if(q.outline)CameraPreviewStyle.accent(v.context) else 0xff95aabb.toInt()
            key.render(c,box,tint)
        }else if(q.surface==3 || v.isPressed || v.isFocused){
            paint.color=if(v.isPressed)0xe22d465f.toInt() else 0xca0d1722.toInt()
            c.drawRoundRect(box,h*.45f,h*.45f,paint)
            paint.style=Paint.Style.STROKE;paint.strokeWidth=.65f*d
            paint.color=if(v.isFocused)Color.WHITE else if(mode && v.isSelected)CameraPreviewStyle.accent(v.context) else 0x8096b0ca.toInt()
            c.drawRoundRect(box,h*.45f,h*.45f,paint)
        }
        val delta=paint.textSize*1.11f
        var yy=y-(paint.ascent()+paint.descent())*.5f-(lines.size-1)*delta*.5f
        for(t in lines){
            val limit=minOf(max,2*half-4*d).coerceAtLeast(d)
            if(paint.measureText(t)>limit)paint.textSize=(paint.textSize*limit/paint.measureText(t)).coerceAtLeast(10f*d)
            val line=if(paint.measureText(t)>limit)TextUtils.ellipsize(t,paint,limit,TextUtils.TruncateAt.END).toString() else t
            if(q.surface==1 || q.surface==0){
                paint.color=0xf0121720.toInt();paint.style=Paint.Style.STROKE
                paint.strokeWidth=(if(q.contrast)1.55f else 1.1f)*d;paint.strokeJoin=Paint.Join.ROUND
                c.drawText(line,x,yy,paint)
            }
            paint.style=Paint.Style.FILL
            paint.color=when{
                !v.isEnabled->0xffb8b8b8.toInt()
                q.surface==0->Color.WHITE
                tag=="power58" || tag=="is17_bubble" || tag=="is18_mini"->v.currentTextColor
                tag=="monitor58" || tag=="key60_jump" || (mode && v.isSelected)->Pro59.ink(v.context,q,true)
                else->Color.WHITE
            }
            c.drawText(line,x,yy,paint)
            yy+=delta
        }
        return true
    }
}
internal class Chip59(c:Context):TextView(c){
    private val face=KeyFace59()
    override fun draw(canvas:Canvas){if(!face.draw(this,canvas))super.draw(canvas)}
}

/** Motion mode updates the native button label from the recorder callback. */
internal class MotionKey59(c:Context):android.widget.Button(c){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas:Canvas){
        val state=when{
            text.toString()=="Stop" && !isEnabled->ShutterHead.State.SAVING
            text.toString()=="Stop"->ShutterHead.State.STOP
            !isEnabled->ShutterHead.State.WAIT
            else->ShutterHead.State.READY
        }
        canvas.save()
        canvas.translate(scrollX.toFloat(),scrollY.toFloat())
        val drawn=Pro59.shutter(this,canvas,state,pen)
        canvas.restore()
        if(!drawn)super.draw(canvas)
    }
}
