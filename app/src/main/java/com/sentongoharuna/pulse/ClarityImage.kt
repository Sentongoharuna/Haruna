package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.camera.video.Quality
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class ClarityStyle(
    val richer:Boolean=true, val uhd:Boolean=true, val boost:Int=20,
    val enabled:Boolean=true, val sharpen:Boolean=true, val smooth:Boolean=true,
    val halo:Boolean=true, val protect:Boolean=true, val compare:Boolean=true,
    val refresh:Boolean=false, val location:Boolean=true, val strength:Int=65,
    val radius:Int=1, val threshold:Int=6, val smoothing:Int=30, val zoom:Int=3,
    val x:Int=50, val y:Int=50,
    val diagonals:Boolean=true, val noiseGuard:Boolean=true, val texture:Boolean=false,
    val balance:Int=0, val peaking:Boolean=false, val zebra:Boolean=false, val motionRate:Boolean=false,
    val colourClean:Boolean=false,val colourStrength:Int=55
) {
    fun encode()=JSONObject().apply {
        put("richer",richer)
        put("uhd",uhd)
        put("boost",boost)
        put("enabled",enabled)
        put("sharpen",sharpen)
        put("smooth",smooth)
        put("halo",halo)
        put("protect",protect)
        put("compare",compare)
        put("refresh",refresh)
        put("location",location)
        put("strength",strength)
        put("radius",radius)
        put("threshold",threshold)
        put("smoothing",smoothing)
        put("zoom",zoom)
        put("x",x)
        put("y",y)
        put("diagonals",diagonals)
        put("noiseGuard",noiseGuard)
        put("texture",texture)
        put("balance",balance)
        put("peaking",peaking)
        put("zebra",zebra)
        put("motionRate",motionRate)
        put("colourClean",colourClean)
        put("colourStrength",colourStrength)
    }.toString()
    fun captureChanged(other:ClarityStyle)=richer!=other.richer || uhd!=other.uhd || boost!=other.boost || motionRate!=other.motionRate
    val applies get()=enabled && ((sharpen && strength>0) || (smooth && smoothing>0) || (colourClean && colourStrength>0))
    fun preset(index:Int):ClarityStyle {
        val base=copy(enabled=true,sharpen=true,halo=true,protect=true,smooth=true,radius=1,diagonals=true,noiseGuard=true,texture=false,balance=0,colourClean=false,colourStrength=55)
        return when(index) {
            1 -> base.copy(strength=95,threshold=4,smoothing=15,texture=true,balance=-20)
            2 -> base.copy(strength=38,threshold=10,smoothing=46)
            3 -> base.copy(strength=40,threshold=16,smoothing=72,radius=2,colourClean=true,colourStrength=65)
            4 -> base.copy(strength=85,threshold=8,smoothing=25,radius=2,texture=true,balance=-10)
            5 -> base.copy(strength=50,threshold=12,smoothing=55,colourClean=true,colourStrength=85)
            6 -> base.copy(strength=80,threshold=5,smoothing=20,texture=true,colourClean=true,colourStrength=32)
            7 -> base.copy(strength=55,threshold=9,smoothing=32,colourClean=true,colourStrength=45,balance=-30)
            else -> base.copy(strength=65,threshold=6,smoothing=30)
        }
    }
    companion object {
        val names=arrayOf("Natural","Fine text","Portrait","Low light","Architecture","Soft shadows","Print & signs","Stage lights")
        fun decode(raw:String?):ClarityStyle? {
            if(raw==null) return null
            return runCatching {
                val j=JSONObject(raw)
                fun flag(k:String,d:Boolean=true)=j.optBoolean(k,d)
                fun n(k:String,d:Int,max:Int=100,min:Int=0)=j.optInt(k,d).coerceIn(min,max)
                ClarityStyle(flag("richer"),flag("uhd",false),n("boost",20,60),flag("enabled"),
                    flag("sharpen"),flag("smooth"),flag("halo"),flag("protect"),flag("compare"),
                    flag("refresh",false),flag("location"),n("strength",65,150),n("radius",1,4,1),
                    n("threshold",6,40),n("smoothing",30),n("zoom",3,8,1),n("x",50),n("y",50),
                    flag("diagonals"),flag("noiseGuard"),flag("texture",false),
                    n("balance",0,50,-50),flag("peaking",false),flag("zebra",false),flag("motionRate",false),flag("colourClean",false),n("colourStrength",55))
            }.getOrNull()
        }
    }
}

internal object ClarityImage {
    // Requested encoder traffic follows the selected master, independently of social exports.
    fun target(base:Int,quality:Quality,fps:Int,s:ClarityStyle,manual:Boolean=false):Int {
        if(manual || !s.richer || base<=0) return base
        val fast=fps>40
        val floor=when(quality) {
            Quality.UHD -> if(fast) 88 else 58
            Quality.QHD -> if(fast) 48 else 32
            Quality.FHD -> if(fast) 34 else 22
            Quality.HD -> if(fast) 16 else 10
            Quality.SD -> 4
            else -> return base
        }
        val extra = if (fast && s.motionRate) 10 else 0
        return maxOf(base,(maxOf(base,floor*1_000_000).toLong()*(100+s.boost+extra)/100).coerceAtMost(150_000_000L).toInt())
    }
    fun region(w:Int,h:Int,s:ClarityStyle):Rect {
        val edge=maxOf(1,minOf(w,h)/s.zoom)
        val x=(w*s.x/100-edge/2).coerceIn(0,w-edge)
        val y=(h*s.y/100-edge/2).coerceIn(0,h-edge)
        return Rect(x,y,x+edge,y+edge)
    }
    data class Sample(val original:Bitmap,val adjusted:Bitmap,val crop:Rect,val changed:Int,val monitor:Bitmap?=null)
    fun sample(source:Bitmap,s:ClarityStyle,full:Boolean=false):Sample {
        val r=if(full) Rect(0,0,source.width,source.height) else region(source.width,source.height,s)
        val raw=Bitmap.createBitmap(source,r.left,r.top,r.width(),r.height())
        if(!s.applies && !s.peaking && !s.zebra) return Sample(raw,raw,r,0)
        val w=raw.width
        val h=raw.height
        val rgb=IntArray(w*h)
        raw.getPixels(rgb,0,w,0,0,w,h)
        val luma=FloatArray(rgb.size) { i ->
            val c=rgb[i]
            0.2126f*Color.red(c)+.7152f*Color.green(c)+.0722f*Color.blue(c)
        }
        val gain=if(s.sharpen) s.strength*.01f else 0f
        val clean=if(s.smooth) s.smoothing*.01f else 0f
        // Sample from an immutable neighbourhood so processing order never changes the result.
        val sourceRGB=if(s.enabled && s.colourClean && s.colourStrength>0)rgb.copyOf() else null
        val monitor=if(s.peaking || s.zebra) IntArray(rgb.size) else null
        var changed=0
        for(y in 0 until h) {
            val top=maxOf(0,y-s.radius)*w
            val bottom=minOf(h-1,y+s.radius)*w
            for(x in 0 until w) {
                val i=y*w+x
                val mid=luma[i]
                val left=luma[y*w+maxOf(0,x-s.radius)]
                val right=luma[y*w+minOf(w-1,x+s.radius)]
                val up=luma[top+x]
                val down=luma[bottom+x]
                var lo=minOf(minOf(left,right),minOf(up,down))
                var hi=maxOf(maxOf(left,right),maxOf(up,down))
                var mean=(left+right+up+down)*.25f
                if(s.diagonals) {
                    val x0=maxOf(0,x-s.radius)
                    val x1=minOf(w-1,x+s.radius)
                    val a=luma[top+x0]; val b=luma[top+x1]
                    val c=luma[bottom+x0]; val d=luma[bottom+x1]
                    lo=minOf(lo,minOf(a,b),minOf(c,d))
                    hi=maxOf(hi,maxOf(a,b),maxOf(c,d))
                    mean=(2f*mean+(a+b+c+d)*.25f)/3f
                }
                val span=hi-lo
                // Monitoring marks are a separate bitmap and never part of a saved copy.
                if(monitor!=null) monitor[i]=when {
                    s.zebra && mid>=242f && (x+y)%10<5 -> Color.argb(224,255,104,57)
                    s.peaking && maxOf(abs(right-left),abs(up-down))>36f -> Color.argb(209,41,255,209)
                    else -> 0
                }
                if(!s.applies) continue
                val detail=mid-mean
                val isolated=s.noiseGuard && abs(detail)>s.threshold && span<abs(detail)*.35f
                val edge=if(isolated) 0f else ((span+abs(detail)-s.threshold)/18f).coerceIn(0f,1f)
                val guard=if(s.protect) (minOf(mid,255-mid)/32f).coerceIn(0f,1f) else 1f
                val limit=if(s.halo) maxOf(1f,12f-span*.085f) else 48f
                val fine=if(s.texture) 1f+.45f*(1f-span/72f).coerceIn(0f,1f) else 1f
                val weight=1f+(if(detail<0f) -s.balance else s.balance)*.01f
                val offset=(detail*(edge*gain*fine*weight-(1f-edge)*clean)*guard).coerceIn(-limit,limit).roundToInt()
                if(offset==0 && sourceRGB==null) continue
                val c=rgb[i]
                var dr=0;var dg=0;var db=0
                if(sourceRGB!=null && mid<170f && span<40f) {
                    val ca=sourceRGB[y*w+maxOf(0,x-s.radius)]
                    val cb=sourceRGB[y*w+minOf(w-1,x+s.radius)]
                    val cc=sourceRGB[top+x]
                    val cd=sourceRGB[bottom+x]
                    val dy=(left+right+up+down)*.25f-mid
                    val rr=(Color.red(ca)+Color.red(cb)+Color.red(cc)+Color.red(cd))*.25f-Color.red(c)-dy
                    val gg=(Color.green(ca)+Color.green(cb)+Color.green(cc)+Color.green(cd))*.25f-Color.green(c)-dy
                    val bb=(Color.blue(ca)+Color.blue(cb)+Color.blue(cc)+Color.blue(cd))*.25f-Color.blue(c)-dy
                    val amount=s.colourStrength*.01f*((170f-mid)/100f).coerceIn(0f,1f)*
                        (1f-maxOf(span,abs(dy))/40f).coerceIn(0f,1f)*
                        ((56f-maxOf(abs(rr),abs(gg),abs(bb)))/24f).coerceIn(0f,1f)
                    dr=(rr*amount).roundToInt();dg=(gg*amount).roundToInt();db=(bb*amount).roundToInt()
                }
                rgb[i]=Color.rgb((Color.red(c)+offset+dr).coerceIn(0,255),(Color.green(c)+offset+dg).coerceIn(0,255),
                    (Color.blue(c)+offset+db).coerceIn(0,255))
                if(rgb[i]!=c) changed++
            }
        }
        return Sample(raw,Bitmap.createBitmap(rgb,w,h,Bitmap.Config.ARGB_8888),r,changed,
            monitor?.let { Bitmap.createBitmap(it,w,h,Bitmap.Config.ARGB_8888) })
    }
}
