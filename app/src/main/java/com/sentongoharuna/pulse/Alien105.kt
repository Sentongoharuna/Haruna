package com.sentongoharuna.pulse

import android.app.WallpaperManager
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.PowerManager
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import java.util.Calendar

/** The host flips six tiny transparent frames. No application animation timer or network polling. */
internal data class Pulse105(val pattern:Int=0,val brightness:Int=88,val speed:Int=1,val trail:Boolean=true,val satellites:Boolean=false){
    fun serial()=listOf(pattern,brightness,speed,if(trail)1 else 0,if(satellites)1 else 0).joinToString(",")
    fun frames(urgent:Boolean)=when(if(pattern==0 && urgent)3 else pattern){
        1->listOf(100,32,100,32,32,32)
        2->listOf(100,53,84,36,25,33)
        3->listOf(100,39,100,39,100,39)
        4->List(6){100}
        else->listOf(100,86,57,35,57,86)
    }.map{it*brightness/100}
    companion object{
        val labels=listOf("Event pulse","Double pulse","Heartbeat","Rapid attention","Steady")
        val speeds=listOf("Slow","Natural","Quick")
        fun read(text:String?,fallback:Pulse105=Pulse105()):Pulse105{
            val a=text?.split(",")?.map{it.toIntOrNull()?:return fallback}?:return fallback
            if(a.size!=5)return fallback
            return Pulse105(a[0].coerceIn(0,4),a[1].coerceIn(10,100),a[2].coerceIn(0,2),a[3]==1,a[4]==1)
        }
    }
}
internal object Alien105 {
    const val pulseRed=0xffb00018.toInt()
    val gradients=listOf("Spectrum","Cyan","Violet","Emerald","Gold","Widget colour")
    private val tones=intArrayOf(0xff00bbff.toInt(),0xff00bbff.toInt(),0xff9848ff.toInt(),0xff00bc68.toInt(),0xffffb700.toInt())
    fun motion(c:Context,id:Int):Pulse105{
        val p=c.duSharedPreferences("ring104",0)
        val base=Pulse105.read(p.getString("pulse",null))
        return if(id>0)Pulse105.read(p.getString("pulse$id",null),base) else base
    }
    fun ambient(c:Context,s:Rings104):Rings104{
        if(!s.alien || !s.adapt || Load104.busy())return s
        val hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val wall=if(Build.VERSION.SDK_INT>=27)runCatching{
            WallpaperManager.getInstance(c).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb()
        }.getOrNull() else null
        return s.copy(wall=wall,light=if(hour in 7..18)100 else if(hour in 20..23 || hour<6)56 else 76)
    }
    /** Reflections are confined to the widget and remain proportional to surface opacity. */
    fun glass(cv:Canvas,rect:RectF,r:Float,tint:Int,s:Rings104,alpha:Int=255){
        if(!s.alien || alpha==0 || s.strength==0)return
        val a=tones.getOrNull(s.gradient)?:tint
        val b=if(s.gradient==0)tones[2] else tint
        val hue=s.wall?.let{ColorUtils.blendARGB(a,it,.33f)}?:a
        val w=rect.width()
        val h=rect.height()
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        fun fade(n:Int)=n*s.light*s.strength/10000*alpha/255
        fun c(rgb:Int,n:Int)=ColorUtils.setAlphaComponent(rgb,fade(n))
        val path=Path().apply{addRoundRect(rect,r,r,Path.Direction.CW)}
        cv.save()
        cv.clipPath(path)
        p.shader=LinearGradient(rect.left,rect.top,rect.right,rect.bottom,intArrayOf(c(hue,96),c(tint,24),c(0xff010918.toInt(),71),c(b,79)),floatArrayOf(0f,.31f,.61f,1f),Shader.TileMode.CLAMP)
        cv.drawPath(path,p)
        p.shader=LinearGradient(0f,rect.top,0f,rect.top+h*.31f,intArrayOf(c(Color.WHITE,68),c(Color.WHITE,13),0),floatArrayOf(0f,.12f,1f),Shader.TileMode.CLAMP)
        cv.drawPath(path,p)
        p.shader=RadialGradient(rect.right-w*.14f,rect.bottom+h*.09f,w*.49f,c(b,64),0,Shader.TileMode.CLAMP)
        cv.drawPath(path,p)
        p.shader=null
        if(s.circuit){
            p.strokeCap=Paint.Cap.ROUND
            for(i in 0..1){
                cv.save()
                if(i==1)cv.rotate(180f,rect.centerX(),rect.centerY())
                cv.translate(rect.left,rect.top)
                p.color=c(if(i==0)hue else b,171)
                p.style=Paint.Style.STROKE
                p.strokeWidth=1.5f
                val rr=r.coerceAtMost(h*.5f)
                if(rr>9f)cv.drawArc(4f,4f,rr*2-4f,rr*2-4f,188f,74f,false,p)
                val y=(h*.046f).coerceIn(5f,12f)
                cv.drawPath(Path().apply{
                    moveTo(w*.26f,3f);lineTo(w*.29f,y);lineTo(w*.43f,y);lineTo(w*.45f,3f)
                },p)
                p.style=Paint.Style.FILL
                cv.drawCircle(w*.29f,y,2.25f,p)
                for(j in 0..11){
                    p.color=c(hue,if(j%4==0)146 else 62)
                    cv.drawLine(4f,h*(.35f+j*.024f),if(j%4==0)10f else 6f,h*(.35f+j*.024f),p)
                }
                cv.restore()
            }
        }
        cv.restore()
    }
    private val slots=intArrayOf(R.id.phase105a,R.id.phase105b,R.id.phase105c,R.id.phase105d,R.id.phase105e,R.id.phase105f)
    fun animate(c:Context,v:RemoteViews,id:Int,style:Rings104,ink:Int,enabled:Boolean,activity:Boolean=false,
                network:Int?=null,service:Int?=null,warning:Boolean=false,compact:Boolean=false,lamps:Boolean=true,round:Float=.09f){
        val cfg=motion(c,id)
        val moving=(activity || warning) && enabled && style.lamp==0 && cfg.pattern!=4 && !Load104.busy() &&
            SignalLights.motion(c) && !c.getSystemService(PowerManager::class.java).isPowerSaveMode
        val speed=cfg.speed
        val timeline=intArrayOf(R.layout.phases105slow,R.layout.phases105normal,R.layout.phases105fast)[speed]
        val levels=if(cfg.pattern==0)listOf(100,100,100,100,100,44).map{it*cfg.brightness/100} else cfg.frames(activity)
        fun place(target:Int,frames:Boolean,draw:(Int)->Bitmap){
            v.removeAllViews(target)
            v.setViewVisibility(target,if(frames)View.VISIBLE else View.GONE)
            if(!frames)return
            val f=RemoteViews(c.packageName,timeline)
            slots.forEachIndexed{i,key->f.putImage112(key,draw(i))}
            v.addView(target,f)
        }
        val colour=style.ink(ink)
        if(lamps){
            v.setViewVisibility(R.id.lamp_pulse,View.GONE)
            v.setViewVisibility(R.id.lamp_static,if(moving)View.GONE else View.VISIBLE)
            fun dot(level:Int,colourForFrame:Int=colour):Bitmap{
                val d=Signal104.lamp(colourForFrame,style.dotSize)
                val b=Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888)
                val cv=Canvas(b)
                val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{alpha=level*255/100}
                cv.drawBitmap(d,0f,0f,p)
                if(cfg.satellites && (activity || warning)){
                    listOf(network,service,if(activity)0xffac86ff.toInt() else null,if(warning)0xffff737e.toInt() else null).forEachIndexed{i,tone->
                        if(tone!=null){
                            p.color=style.ink(tone);p.alpha=cfg.brightness*255/100
                            cv.drawCircle(if(i%2==0)11f else 69f,if(i<2)12f else 68f,6f,p)
                        }
                    }
                }
                return b
            }
            v.putImage112(R.id.lamp_static,dot(cfg.brightness))
            place(R.id.alienLamp105,moving){dot(levels[it],pulseRed)}
        }
        place(R.id.alienTrack105,moving && activity && cfg.trail && style.width>0 && style.opacity>0){
            val w=if(compact)92 else 168
            val h=if(compact)58 else 110
            val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            val cv=Canvas(b)
            val r=round*h
            val path=Path().apply{addRoundRect(RectF(2f,2f,w-2f,h-2f),r,r,Path.Direction.CW)}
            val m=PathMeasure(path,true)
            val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(style.follow)colour else style.fixed;this.style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND}
            for(j in 0..9){
                val pos=((it*10+j)%60)/60f
                p.strokeWidth=1.1f+j*.08f;p.alpha=(j+1)*cfg.brightness*style.alpha/1000
                val segment=Path()
                m.getSegment(pos*m.length,(pos+.0167f)*m.length,segment,true)
                cv.drawPath(segment,p)
            }
            b
        }
    }
}
