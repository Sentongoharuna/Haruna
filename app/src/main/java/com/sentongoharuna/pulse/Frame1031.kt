package com.sentongoharuna.pulse

import kotlin.math.*

/** Pixels in the preview host. The shutter and dock keep their own touch area. */
internal object Frame1031 {
    data class Zone(val left:Int,val top:Int,val right:Int,val bottom:Int,val width:Int,val height:Int){
        val maxX get()=right-width
        val maxY get()=bottom-height
        fun x(f:Int)=left+(maxX-left)*f.coerceIn(0,1000)/1000
        fun y(f:Int)=top+(maxY-top)*f.coerceIn(0,1000)/1000
        fun clampX(p:Float)=p.coerceIn(left.toFloat(),maxX.toFloat())
        fun clampY(p:Float)=p.coerceIn(top.toFloat(),maxY.toFloat())
    }
    fun zone(width:Int,height:Int,scale:Float,left:Boolean,density:Int,reach:Boolean):Zone{
        val w=max(1,width);val h=max(1,height)
        fun dp(n:Int)=(n*scale).roundToInt()
        val pad=min(dp(8),w/8)
        val short=h<dp(510)&&w>=dp(590)
        val side=w>=dp(650)||short
        val shelf=if(side)max(1,w/2-dp(46)) else w-pad
        val from=if(side&&!left)w-shelf else pad
        val to=if(side&&left)shelf else w-pad
        val top=min(h/4,dp(if(short)52 else 68))
        val end=max(top+1,h-min(h/3,dp(if(side)82 else 174)))
        val target=if(reach)320 else listOf(354,402,442,318)[density.coerceIn(0,3)]
        val tall=listOf(442,532,592,364)[density.coerceIn(0,3)]
        return Zone(from,top,to,end,min(to-from,dp(target)).coerceAtLeast(1),min(end-top,dp(tall)).coerceAtLeast(1))
    }
}
