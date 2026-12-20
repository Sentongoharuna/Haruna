package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** Keep only crop geometry and exposure. Every bitmap is overwritten from this
 * frame before use, including the fallback to a wider field of view. */
internal class CloseUp51{
    init{System.loadLibrary("du_photo")}
    private external fun develop(bitmap:Bitmap,strength:Float,crisp:Boolean):Boolean
    private val scratch=Bitmap.createBitmap(208,168,Bitmap.Config.ARGB_8888)
    private val surface=Canvas(scratch)
    private val area=Rect(0,0,208,168)
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private data class State(val x:Float,val y:Float,val span:Float,val fill:Float,val ms:Long,val id:Int)
    private val views=arrayOfNulls<State>(18)
    private var guest=-1
    var lifted=0
    var expanded=0
    var narrowed=0
    var softened=0
    fun clear(){views.fill(null);guest=-1}
    fun release(){scratch.recycle()}
    fun draw(c:Canvas,b:Bitmap,dst:RectF,frame:Frame27,plan:Plan27,index:Int,key:Int,point:PointF,size:Float,fw:Float):Boolean{
        val id=frame.regions47.first().id
        if(guest!=id){clear();guest=id}
        val old=views[index]?.takeIf{it.id==key && frame.ms-it.ms in 1..280L}
        val ar=dst.width()/dst.height()
        val maxW=min(b.width.toFloat(),b.height*ar)
        var span=(fw*size).coerceIn(1f,maxW)
        var x=point.x*b.width
        var y=point.y*b.height
        if(old!=null && plan.on("Stable crops")){
            val drift=hypot(x-old.x,y-old.y)/span
            val amount=max(1-exp(-(frame.ms-old.ms)/72f),drift*4f).coerceIn(.30f,1f)
            x=old.x+amount*(x-old.x);y=old.y+amount*(y-old.y)
            span=(old.span+amount*(span-old.span)).coerceIn(1f,maxW)
            softened++
        }
        fun source():Rect{
            val sh=span/ar
            val left=(x-span/2).roundToInt().coerceIn(0,max(0,b.width-span.roundToInt()))
            val top=(y-sh/2).roundToInt().coerceIn(0,max(0,b.height-sh.roundToInt()))
            return Rect(left,top,min(b.width,left+max(1,span.roundToInt())),min(b.height,top+max(1,sh.roundToInt())))
        }
        var rect=source()
        var mean=0f
        fun texture():Boolean{
            var high=0;var low=255;var sum=0
            for(i in 1..5)for(j in 1..5){
                val rgb=b.getPixel(rect.left+i*rect.width()/6,rect.top+j*rect.height()/6)
                val v=(54*Color.red(rgb)+183*Color.green(rgb)+19*Color.blue(rgb))/256
                low=min(low,v);high=max(high,v);sum+=v
            }
            mean=sum/25f
            return high-low>=10 && high>15 && low<244
        }
        var widened=false
        if(!texture() && plan.on("Adaptive framing")){
            widened=true
            val mid=frame.boxes[frame.active]
            x=x*.68f+mid.centerX()*b.width*.32f
            y=y*.68f+mid.centerY()*b.height*.32f
            span=max(span*1.65f,fw*.62f).coerceAtMost(maxW)
            rect=source();expanded++
            if(!texture()){
                x=mid.centerX()*b.width;y=mid.centerY()*b.height
                span=(fw*1.23f).coerceAtMost(maxW)
                rect=source();texture()
            }
        }
        val target=if(plan.on("Crop exposure"))((103-mean)/90).coerceIn(0f,1f)else 0f
        val lift=if(old!=null && !widened)old.fill+(target-old.fill)*.38f else target
        views[index]=if(widened)null else State(x,y,span,lift,frame.ms,key)
        if(lift>.05f)lifted++
        if(index==11 && size<.52f && !widened)narrowed++
        if(lift>.01f || plan.on("Fine detail")){
            surface.drawBitmap(b,rect,area,brush)
            develop(scratch,lift,plan.on("Fine detail"))
            c.drawBitmap(scratch,area,dst,brush)
        }else c.drawBitmap(b,rect,dst,brush)
        return widened
    }
}
