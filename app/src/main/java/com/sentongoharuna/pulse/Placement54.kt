package com.sentongoharuna.pulse

import android.graphics.Rect
import kotlin.math.*

/** Fit around the active guest or focus target, reserving the transport on every display. */
internal fun Finder54.panelBounds54():Rect{
    val limit=Rect(inset,upper+level+dp(4),width-inset,lower-dp(5))
    val guest=live?.sample()?.let{it.boxes.getOrNull(it.active)}
    val fx=(focusX*width).roundToInt();val fy=(focusY*height).roundToInt()
    val target=if(guest!=null)Rect((width*guest.left).toInt(),(height*guest.top).toInt(),
        (width*guest.right).toInt(),(height*guest.bottom).toInt())
        else Rect(fx-dp(17),fy-dp(17),fx+dp(17),fy+dp(17))
    target.inset(-dp(8),-dp(8))
    val w=min(limit.width(),dp(num("panelWidth",if(wide)368 else 434))).coerceAtLeast(1)
    val h=min(limit.height(),if(trial!=null)dp(60) else
        max(dp(165),min(dp(480),height*num("panelHeight",if(wide)65 else 47)/100))).coerceAtLeast(1)
    val favourRight=target.centerX()<width/2
    val favourBottom=target.centerY()<=height*.55f
    val cx=if(!wide)limit.centerX()-w/2 else if(favourRight)limit.right-w else limit.left
    val bottom=Rect(cx,limit.bottom-h,cx+w,limit.bottom)
    val top=Rect(cx,limit.top,cx+w,limit.top+h)
    if(below || !flag("protect",true))return if(below.xor(favourBottom))bottom else top
    val minimumH=min(h,dp(120))
    val minimumW=min(w,dp(288))
    fun room(v:Int,low:Int,high:Int)=v.coerceIn(low,high)
    val above=room(target.top-limit.top,minimumH,h)
    val under=room(limit.bottom-target.bottom,minimumH,h)
    val left=room(target.left-limit.left,minimumW,w)
    val right=room(limit.right-target.right,minimumW,w)
    val y=if(favourBottom)limit.bottom-h else limit.top
    val candidates=listOf(if(favourBottom)bottom else top,
        Rect(cx,limit.bottom-under,cx+w,limit.bottom),Rect(cx,limit.top,cx+w,limit.top+above),
        Rect(limit.left,y,limit.left+left,y+h),Rect(limit.right-right,y,limit.right,y+h))
    return candidates.minBy {r->
        val overlap=Rect(r)
        val area=if(overlap.intersect(target))overlap.width().toLong()*overlap.height() else 0L
        area*1000L-r.width().toLong()*r.height()
    }
}
