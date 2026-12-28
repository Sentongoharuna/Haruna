package com.sentongoharuna.pulse

import android.graphics.*
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import kotlin.math.*

/** Each symbol has its own geometry and default spectral accent. Status is a separate channel. */
internal enum class Mark107(val label:String,val rgb:Int,val line:String){
    STAR("Favourites",0xffcc62,"M12 2L15 8L22 9L17 14L18 21L12 18L6 21L7 14L2 9L9 8Z"),
    CHAT("Messages",0x5bf9af,"M6 3H18Q22 3 22 7V14Q22 18 18 18H10L5 22V18Q2 18 2 14V7Q2 3 6 3Z M7 9H17M7 13H13"),
    CLOCK("World clock",0x8dcaff,"M12 2A10 10 0 1 0 12.01 2 M12 6V12L17 15"),
    CAMERA("Camera",0x45ebff,"M2 7H7L9 4H15L17 7H22V20H2Z M12 10A3.5 3.5 0 1 0 12.01 10"),
    SLATE("Production",0xffb96a,"M2 10H22V21H2Z M2 10L1 5L20 1L21 6Z M5 4L9 8M12 3L16 7M7 15H17"),
    PULSE("Device health",0xff819c,"M2 13H7L10 3L14 21L17 10L19 13H22"),
    SUN("Weather and today",0xffd56f,"M12 6A5 5 0 1 0 12.01 6 M12 1V3M1 11H3M21 11H23M5 4L6 5M18 5L19 4M3 19H21M8 22H16"),
    STACK("Smart stack",0xa7a3ff,"M2 7L12 2L22 7L12 12Z M2 12L12 17L22 12M2 17L12 22L22 17"),
    PHONE("Phone",0x66f7cb,"M3 3L8 2L10 8L7 10Q9 15 14 17L16 14L22 16L21 21Q18 24 10 18Q1 11 3 3Z"),
    CONTACT("Contacts",0x7acaff,"M12 3A4 4 0 1 0 12.01 3 M4 21Q4 14 12 14Q20 14 20 21Z"),
    HISTORY("Recent calls",0xffbb68,"M3 4V10H9 M3 10A9 9 0 1 1 4 17M12 7V12L15 14"),
    WIFI("Internet",0x69e1ff,"M1 8Q12 -1 23 8M4 12Q12 5 20 12M8 16Q12 12 16 16M11 20H13"),
    ALERT("Alert beacon",0xff887b,"M12 2L23 21H1Z M12 9V13M12 17V17.3"),
    COUNTS("Live counters",0x5df8df,"M4 20V13M9 20V8M14 20V11M19 20V4 M3 8L8 3L13 6L19 1"),
    PIN("Local watch",0x8cfcb7,"M12 22Q4 14 4 10A8 8 0 0 1 20 10Q20 14 12 22Z M12 7A3 3 0 1 0 12.01 7"),
    BOLT("Breaking news",0xffcc56,"M14 1L3 14H11L9 23L21 9H13Z"),
    PLANE("Air and sea",0x78d9ff,"M12 1L14 8L22 13V16L14 13L13 18L16 21L12 20L8 21L11 18L10 13L2 16V13L10 8Z"),
    STORM("Weather and hazards",0x6adfff,"M6 15Q0 15 2 10Q3 7 6 7C7 0 17 0 18 7C24 7 23 15 18 15 M13 10L9 16H14L11 22"),
    MEDIA("Media watch",0xff97c7,"M2 5H22V19H2Z M10 9L15 12L10 15Z M8 22H16"),
    GLOBE("World pulse",0x5af0dc,"M12 2A10 10 0 1 0 12.01 2 M12 2C6 7 6 17 12 22C18 17 18 7 12 2M2 12H22"),
    SAT("Orbit and satellites",0xc3a0ff,"M8 12L13 7L18 12L13 17Z M4 8L9 3L12 6L7 11Z M14 18L19 13L22 16L17 21Z M16 9L21 4 M3 14Q9 14 10 21M2 18Q5 18 6 22"),
    GRID("Source matrix",0x87c5ff,"M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z"),
    STORY("Community reports",0xffad87,"M12 6Q6 3 2 4V19Q8 18 12 21Q16 18 22 19V4Q16 3 12 6V21"),
    NEWS("Local news",0x75f5a5,"M5 3H22V19Q22 21 20 21H4Q2 21 2 19V8H5V18 M9 7H18M9 11H18M9 15H15"),
    RADAR("Command centre",0x74ffcd,"M12 2A10 10 0 1 0 22 12 M12 7A5 5 0 1 0 17 12M12 12L21 3M11 12H12"),
    READY("Shoot readiness",0x65ffbf,"M3 12L9 18L21 5 M3 18L6 21 M12 21L22 10"),
    TARGET("Next shot",0xffcd72,"M2 8V3H8M16 3H22V8M22 16V21H16M8 21H2V16 M12 7A5 5 0 1 0 12.01 7"),
    DISK("Recording budget",0x72d4ff,"M3 3H17L21 7V21H3Z M7 3V9H16V3 M7 21V14H17V21"),
    PHOTO("Photography",0xff98d2,"M2 4H22V20H2Z M2 17L8 11L13 16L16 13L22 19M16 7A2 2 0 1 0 16.01 7"),
    MONITOR("Field monitor",0x96e2ff,"M2 3H22V17H2Z M12 17V21M7 21H17 M5 10H9L11 7L14 13L16 10H19"),
    CALLS("Calls",0x61efba,"M3 3H7L9 8L7 10Q9 15 14 17L16 15L21 17V21Q14 23 7 15Q2 9 3 3Z M14 3Q21 3 21 10M14 7Q17 7 17 10"),
    VIDEO("Camera shortcuts",0x75dcff,"M2 5H15V19H2Z M15 10L22 6V18L15 14"),
    SHIELD("VPN route",0x6ed7ff,"M12 2L21 6Q21 18 12 22Q3 18 3 6Z M9 11H15V16H9Z M10 11V9A2 2 0 1 1 14 9V11"),
    TIMER("Countdown",0xffb972,"M5 3H19M5 21H19 M6 3Q6 9 12 12Q18 9 18 3 M6 21Q6 15 12 12Q18 15 18 21 M9 7H15"),
    CAL("Calendar",0x62efc3,"M3 5H21V21H3Z M3 10H21M8 2V7M16 2V7 M8 15H9M14 15H15"),
    FILE("Files",0x72bfff,"M3 5H10L12 8H21V20H3Z M3 11H21"),
    LOCK("Privacy",0xc49bff,"M4 10H20V21H4Z M7 10V7A5 5 0 1 1 17 7V10M12 14V17")
}

internal object Orbit107 {
    val deck=Mark107.entries.take(12)
    val world=Mark107.entries.subList(12,25)
    val tiles=listOf(Mark107.SHIELD,Mark107.TIMER,Mark107.CAL)
    fun tone(m:Mark107)=m.rgb or Color.BLACK
    fun emblem(m:Mark107,tint:Int=tone(m),frame:Boolean=true):Bitmap{
        val b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
        val cv=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
        if(frame){
            p.color=ColorUtils.blendARGB(0xff051021.toInt(),tint,.13f)
            p.shader=RadialGradient(35f,19f,72f,intArrayOf(ColorUtils.blendARGB(tint,Color.WHITE,.35f),ColorUtils.blendARGB(0xff101f36.toInt(),tint,.28f),0xff091123.toInt()),floatArrayOf(0f,.41f,1f),Shader.TileMode.CLAMP)
            cv.drawCircle(48f,48f,44f,p)
            p.shader=null
            p.style=Paint.Style.STROKE
            p.strokeWidth=2f;p.color=tint;p.alpha=88
            cv.drawCircle(48f,48f,44f,p)
            p.strokeWidth=4f;p.alpha=255
            for(start in listOf(133f,313f))cv.drawArc(4f,4f,92f,92f,start,62f,false,p)
            cv.translate(19.2f,19.2f);cv.scale(2.4f,2.4f)
        }else{
            p.color=tint;p.alpha=33;cv.drawRoundRect(2f,2f,94f,94f,26f,26f,p)
            cv.translate(12f,12f);cv.scale(3f,3f)
        }
        p.style=Paint.Style.STROKE;p.color=tint;p.strokeWidth=2.05f
        val path=PathParser.createPathFromPathData(m.line)!!
        if(frame){
            p.color=0xcc020716.toInt()
            cv.save();cv.translate(0f,1f);cv.drawPath(path,p);cv.restore()
            p.color=tint
            p.shader=LinearGradient(0f,2f,6f,23f,intArrayOf(Color.WHITE,tint,ColorUtils.blendARGB(tint,Color.WHITE,.32f)),null,Shader.TileMode.CLAMP)
        }
        cv.drawPath(path,p)
        return b
    }
    fun mark(v:RemoteViews,m:Mark107,s:Rings104,enabled:Boolean=true){
        val show=s.emblems && enabled
        v.setViewVisibility(R.id.mark107,if(show)View.VISIBLE else View.GONE)
        if(show){
            v.setContentDescription(R.id.mark107,m.label)
            v.setImageViewBitmap(R.id.mark107,emblem(m))
        }
    }
    // A decorative circuit along the bezel. No invented measurements or signal history.
    fun bezel(cv:Canvas,w:Float,h:Float,tint:Int,opacity:Int=255){
        cv.save();cv.scale(w/480f,h/320f)
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=tint;strokeCap=Paint.Cap.ROUND}
        fun fade(alpha:Int){pen.alpha=alpha*opacity/255}
        fade(37)
        for(i in 0..14)for(j in 0..6)cv.drawCircle(295f+i*10,21f+j*10,1.1f,pen)
        pen.style=Paint.Style.STROKE;pen.strokeWidth=1f
        for(i in 0..2){
            fade(22-i*5)
            val r=53f+16*i
            cv.drawCircle(372f,205f,r,pen)
            cv.drawArc(372-r,205-r,372+r,205+r,165f+47*i,78f,false,pen.apply{alpha=42*opacity/255})
        }
        pen.strokeWidth=1.4f
        for(i in 0..1){
            fade(114)
            cv.drawPath(PathParser.createPathFromPathData("M62 10H129L136 17H171")!!,pen)
            pen.style=Paint.Style.FILL
            cv.drawCircle(171f,17f,2.4f,pen)
            for(j in 0..8){fade(175-15*j);cv.drawRoundRect(185f+j*8,9f,189f+j*8,12f,1f,1f,pen)}
            pen.style=Paint.Style.STROKE
            cv.rotate(180f,240f,160f)
        }
        cv.restore()
    }
}
