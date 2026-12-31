package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import com.sentongoharuna.pulse.Sheet108.Pt
import kotlin.math.*

internal const val honey108=0xffffbb00.toInt()
internal const val base108=0xff0b0e11.toInt()
internal const val panel108=0xff191e23.toInt()
internal const val cool108=0xffb9c4ce.toInt()

internal class ScanSurface108(c:Context):View(c){
    var photo:Bitmap?=null
    var ratio=.75f
    var fill=true
    fun liveWidth(w:Int,h:Int)=if(fill)max(w.toFloat(),h*ratio) else min(w.toFloat(),h*ratio)
    fun outside(p:Sheet108.Paper):Boolean{
        if(width<=0 || height<=0)return true
        val w=liveWidth(width,height)
        return p.q.any{abs(it.x-.5f)*w>width*.5f || abs(it.y-.5f)*w/ratio>height*.5f}
    }
    var papers=listOf<Sheet108.Paper>()
    var edit:Correction108?=null
    var mesh=false
    var focus:(Float,Float)->Unit={_,_->}
    var changed:(Correction108)->Unit={}
    private val box=RectF()
    private val d=resources.displayMetrics.density
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val trace=Path()
    private var handle=-1
    private fun point(p:Pt)=Pt(box.left+p.x*box.width(),box.top+p.y*box.height())
    private fun positions(e:Correction108)=e.page.q+if(mesh)Correction108.handles.map{e.project(it.x,it.y,e.map())} else emptyList()
    override fun onDraw(canvas:Canvas){
        super.onDraw(canvas)
        val image=photo
        val e=edit
        val r=image?.let{it.width.toFloat()/it.height}?:ratio
        val pad=if(e!=null)14*d else 0f
        val w=if(image==null)liveWidth(width,height) else min(width-2*pad,(height-2*pad)*r).coerceAtLeast(1f)
        box.set((width-w)*.5f,(height-w/r)*.5f,(width+w)*.5f,(height+w/r)*.5f)
        pen.color=Color.WHITE
        if(image!=null)canvas.drawBitmap(image,null,box,pen)
        val shapes=if(e!=null)listOf(e.page) else papers
        if(shapes.isEmpty())return
        trace.reset();trace.fillType=Path.FillType.EVEN_ODD
        trace.addRect(box,Path.Direction.CW)
        fun outline(p:Sheet108.Paper){
            p.q.forEachIndexed{i,pt->val a=point(pt);if(i==0)trace.moveTo(a.x,a.y) else trace.lineTo(a.x,a.y)}
            trace.close()
        }
        shapes.forEach{outline(it)}
        pen.style=Paint.Style.FILL;pen.color=0x8803080b.toInt()
        if(e!=null)canvas.drawPath(trace,pen)
        for((i,p) in shapes.withIndex()){
            trace.reset();outline(p)
            pen.style=Paint.Style.STROKE;pen.strokeWidth=1.6f*d
            pen.color=if(i==0)honey108 else 0xff00caac.toInt()
            canvas.drawPath(trace,pen)
            if(e==null){
                pen.strokeWidth=4*d
                for(j in p.q.indices){
                    val v=point(p.q[j])
                    for(offset in listOf(1,3)){
                        val b=point(p.q[(j+offset)%4])
                        val t=min(.36f,18*d/max(1f,b.distance(v)))
                        canvas.drawLine(v.x,v.y,v.x+(b.x-v.x)*t,v.y+(b.y-v.y)*t,pen)
                    }
                }
            }
        }
        if(e==null)return
        val m=e.map()
        pen.color=0xaaed9700.toInt();pen.strokeWidth=d
        for(i in 0..4)for(horizontal in listOf(true,false)){
            trace.reset()
            for(j in 0..24){
                val a=i/4f;val b=j/24f
                val p=point(if(horizontal)e.project(b,a,m) else e.project(a,b,m))
                if(j==0)trace.moveTo(p.x,p.y) else trace.lineTo(p.x,p.y)
            }
            canvas.drawPath(trace,pen)
        }
        pen.style=Paint.Style.FILL
        positions(e).forEachIndexed{i,pt->
            val p=point(pt);pen.color=base108;canvas.drawCircle(p.x,p.y,10*d,pen)
            pen.color=if(i<4)honey108 else 0xff19dbbc.toInt()
            canvas.drawCircle(p.x,p.y,8*d,pen)
            pen.color=base108;canvas.drawCircle(p.x,p.y,3*d,pen)
        }
    }
    override fun onTouchEvent(event:MotionEvent):Boolean{
        val e=edit
        if(e==null){
            if(photo!=null)return super.onTouchEvent(event)
            if(event.actionMasked==MotionEvent.ACTION_UP)focus(event.x,event.y)
            return true
        }
        val tap=Pt(event.x,event.y)
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN->{
                val handles=positions(e)
                handle=handles.indices.minBy{point(handles[it]).distance(tap)}
                if(point(handles[handle]).distance(tap)>34*d)handle=-1
                parent.requestDisallowInterceptTouchEvent(handle>=0)
            }
            MotionEvent.ACTION_MOVE->if(handle>=0){
                val p=Pt((tap.x-box.left)/box.width(),(tap.y-box.top)/box.height())
                edit=e.drag(handle,p)
                invalidate()
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                if(handle>=0)edit?.let(changed)
                handle=-1;parent.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }
}
