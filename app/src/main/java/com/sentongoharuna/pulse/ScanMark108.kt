package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import java.io.File
import kotlin.math.*

internal data class Mark108(val tool:String,val color:Int,val words:String,val points:MutableList<PointF>,val seal:Seal1092?=null)

internal class ScanMark108(c:Context,private val photo:Bitmap,val marks:MutableList<Mark108>):View(c){
    var tool="Sign"
    var color=Color.rgb(15,55,170)
    var label:()->String={""}
    var warn:(String)->Unit={}
    private val bounds=RectF()
    private var drawing:Mark108?=null

    override fun onDraw(canvas:Canvas){
        val s=min(width.toFloat()/photo.width,height.toFloat()/photo.height)
        val x=(width-photo.width*s)/2;val y=(height-photo.height*s)/2
        bounds.set(x,y,width-x,height-y)
        canvas.drawBitmap(photo,null,bounds,null)
        canvas.save();canvas.translate(x,y)
        render(canvas,bounds.width(),bounds.height(),marks)
        drawing?.let{render(canvas,bounds.width(),bounds.height(),listOf(it))}
        canvas.restore()
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(!isEnabled || bounds.isEmpty)return false
        val point=PointF(((e.x-bounds.left)/bounds.width()).coerceIn(0f,1f),((e.y-bounds.top)/bounds.height()).coerceIn(0f,1f))
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{
                if(!bounds.contains(e.x,e.y))return false
                if(marks.size>=250){warn("Undo a mark before adding another");return false}
                val value=if(tool in listOf("Text","Stamp","Watermark"))label().trim().take(90) else ""
                if(tool in listOf("Text","Stamp","Watermark") && value.isEmpty()){warn("Enter the wording first");return false}
                parent.requestDisallowInterceptTouchEvent(true)
                drawing=Mark108(tool,color,value,mutableListOf(point))
            }
            MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                val mark=drawing?:return false
                if(mark.tool !in listOf("Sign","Pen") && mark.points.size>1)mark.points.removeAt(1)
                if(mark.points.size<6000)mark.points.add(point)
                if(e.actionMasked==MotionEvent.ACTION_UP){
                    marks.add(mark);drawing=null;parent.requestDisallowInterceptTouchEvent(false);performClick()
                }
            }
            MotionEvent.ACTION_CANCEL->{drawing=null;parent.requestDisallowInterceptTouchEvent(false)}
        }
        invalidate();return true
    }
    override fun performClick():Boolean{super.performClick();return true}
    companion object{
        fun render(canvas:Canvas,w:Float,h:Float,marks:List<Mark108>){
            canvas.save();canvas.clipRect(0f,0f,w,h)
            val unit=min(w,h)
            for(mark in marks){
                if(mark.seal!=null){mark.seal.render(canvas,w,h);continue}
                val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{
                    color=mark.color;strokeWidth=unit*(if(mark.tool=="Sign").004f else .006f)
                    style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND
                }
                val first=mark.points.first();val last=mark.points.last()
                val x=first.x*w;val y=first.y*h;val u=last.x*w;val v=last.y*h
                val rect=RectF(min(x,u),min(y,v),max(x,u),max(y,v))
                when(mark.tool){
                    "Highlight"->{
                        p.color=0x78ffca00;p.style=Paint.Style.FILL
                        if(rect.height()<unit*.023f)rect.inset(0f,-unit*.018f)
                        canvas.drawRect(rect,p)
                    }
                    "Box"->canvas.drawRect(rect,p)
                    "Oval"->canvas.drawOval(rect,p)
                    "Arrow"->{
                        canvas.drawLine(x,y,u,v,p)
                        val angle=atan2(v-y,u-x)
                        for(delta in listOf(-.5f,.5f))canvas.drawLine(u,v,u-unit*.035f*cos(angle+delta),v-unit*.035f*sin(angle+delta),p)
                    }
                    "Text","Stamp","Watermark"->{
                        canvas.save()
                        val water=mark.tool=="Watermark";val stamp=mark.tool=="Stamp"
                        p.style=Paint.Style.FILL
                        p.isFakeBoldText=stamp || water
                        p.textSize=unit*(if(water).095f else if(stamp).046f else .033f)
                        val maxWidth=if(water)w*.86f else w*.94f
                        if(p.measureText(mark.words)>maxWidth)p.textSize*=maxWidth/p.measureText(mark.words)
                        val length=p.measureText(mark.words)
                        val start=if(water)(w-length)/2 else x.coerceIn(.02f*w,w-length-.02f*w)
                        val base=if(water)h/2 else y.coerceIn(min(h*.9f,p.textSize*1.4f),h*.96f)
                        if(water){p.alpha=95;canvas.rotate(-28f,w/2,h/2)}
                        canvas.drawText(mark.words,start,base,p)
                        if(stamp){
                            p.style=Paint.Style.STROKE;p.strokeWidth=unit*.004f
                            canvas.drawRect(start-unit*.012f,base-p.textSize,start+length+unit*.012f,base+unit*.012f,p)
                        }
                        canvas.restore()
                    }
                    else->{
                        val path=Path();path.moveTo(x,y)
                        for(pt in mark.points.drop(1))path.lineTo(pt.x*w,pt.y*h)
                        canvas.drawPath(path,p)
                    }
                }
            }
            canvas.restore()
        }
        fun export(out:File,sources:List<File>,marks:List<List<Mark108>>,sign:Boolean){
            val plan=PdfPlan108("DU review",search=false,numbering="")
            ScanPdf108(plan,certify=sign).save(out,sources.size,byteArrayOf(),::scannerReady108){i->
                val b=ScanPixels108.decode(sources[i])
                val copy=try{b.copy(Bitmap.Config.ARGB_8888,true)}finally{b.recycle()}
                try{
                    render(Canvas(copy),copy.width.toFloat(),copy.height.toFloat(),marks[i])
                    scannerReady108()
                    PdfSheet108(ScanFiles108.encode(copy,95),emptyList(),"Page "+(i+1))
                }finally{copy.recycle()}
            }
        }
        fun form(out:File,fields:List<Pair<String,String>>){
            require(fields.isNotEmpty())
            val groups=fields.chunked(11)
            val plan=PdfPlan108("DU response form",search=false,numbering="")
            ScanPdf108(plan,groups).save(out,groups.size,byteArrayOf(),::scannerReady108){i->
                val b=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888)
                try{
                    val c=Canvas(b);c.drawColor(Color.WHITE);c.scale(2f,2f)
                    val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xff172638.toInt();textSize=23f;isFakeBoldText=true}
                    c.drawText("Response form",45f,53f,pen)
                    pen.textSize=11f;pen.isFakeBoldText=false
                    c.drawText("DU SCANNER     /     PAGE "+(i+1)+" OF "+groups.size,45f,72f,pen)
                    for((j,field) in groups[i].withIndex()){
                        pen.textSize=12f;pen.isFakeBoldText=true
                        if(pen.measureText(field.first)>500)pen.textSize*=500/pen.measureText(field.first)
                        c.drawText(field.first,45f,98f+j*62,pen)
                    }
                    PdfSheet108(ScanFiles108.encode(b,94),emptyList(),"Responses "+(i+1))
                }finally{b.recycle()}
            }
        }
    }
}
