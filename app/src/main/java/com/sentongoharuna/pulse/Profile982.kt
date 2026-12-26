package com.sentongoharuna.pulse

import kotlin.math.*

/** DU Log 1 is a software encoding of bounded, linearised SDR. No extra
 * sensor latitude is implied. LogC3 uses ARRI's SUP 3.x EI 800 scene curve
 * and AWG3 D65 primaries. PQ values follow SMPTE ST 2084. */
internal object Profile982{
    const val DU=5
    const val ARRI=6
    const val PQ=7
    fun name(id:Int)=when(id){
        DU->"DU Log 1 · software"
        ARRI->"ARRI LogC3 · EI 800 · AWG3"
        PQ->"PQ · BT.2020 · SDR roll-off"
        else->Optics963.targets[id].name
    }
    fun encode(x:Double)=ln1p(63*Prism942.linear(x.coerceIn(0.0,1.0)))/ln(64.0)
    fun decode(x:Double)=Prism942.signal(expm1(x*ln(64.0))/63)
    fun arri(x:Double)=if(x>.1496582)(10.0.pow((x-.385537)/.24719)-.052272)/5.555556 else (x-.092809)/5.367655
    fun nits(x:Double):Double{
        val q=x.coerceIn(0.0,1.0).pow(32.0/2523)
        return 10000*(max(q-3424.0/4096,0.0)/(2413.0/128-2392.0/128*q)).pow(16384.0/2610)
    }
    fun normalize(v:DoubleArray,id:Int,kneePercent:Int=60){
        if(id==DU){for(i in 0..2)v[i]=decode(v[i]);return}
        if(id==ARRI){
            val r=arri(v[0]);val g=arri(v[1]);val b=arri(v[2])
            val x=.638008*r+.214704*g+.097744*b
            val y=.291954*r+.823841*g-.115795*b
            val z=.002798*r-.067034*g+1.153294*b
            v[0]=3.24097*x-1.537383*y-.498611*z
            v[1]=-.969244*x+1.875968*y+.041555*z
            v[2]=.055630*x-.203977*y+1.056972*z
        }else if(id==PQ){
            val r=nits(v[0])/203;val g=nits(v[1])/203;val b=nits(v[2])/203
            v[0]=1.660491*r-.587641*g-.07285*b
            v[1]=-.12455*r+1.1329*g-.00835*b
            v[2]=-.018151*r-.100579*g+1.11873*b
        }else{Optics963.normalize(v,id);return}
        val y=.2126*v[0]+.7152*v[1]+.0722*v[2]
        val knee=kneePercent.coerceIn(10,90)*.01
        val mapped=if(y>knee)1-(1-knee)*exp(-(y-knee)/(1-knee)) else y
        for(i in 0..2)v[i]=Prism942.signal((v[i]*(if(y>knee)mapped/y else 1.0)).coerceIn(0.0,1.0))
    }
    fun identify(tr:String,space:String,prim:String,bits:String,tag:String):String{
        val wide=prim=="bt2020"&&space=="bt2020nc"
        val ten=bits.contains("10")
        return when{
            tr=="smpte2084"&&wide&&ten->"PQ · BT.2020 · 10-bit (HDR10 signal)"
            tr=="smpte2084"->"PQ · verify gamut and bit depth"
            tr=="arib-std-b67"->if(wide&&ten)"HLG10" else "HLG · verify gamut and bit depth"
            tag.isNotBlank()->"Profile hint · $tag · confirm original"
            tr in listOf("log100","log316")->"Generic Log · confirm manufacturer curve"
            tr in setOf("bt709","bt2020-10","bt2020-12","smpte170m","iec61966-2-1")->"SDR · $prim"
            else->"Unspecified · verify original"
        }
    }
    fun hint(text:String):String=when{
        text.contains("DU Log 1",true)->"DU Log 1"
        Regex("log[ _-]?c3",RegexOption.IGNORE_CASE).containsMatchIn(text)->"ARRI LogC3"
        Regex("s[ _-]?log3",RegexOption.IGNORE_CASE).containsMatchIn(text)->"Sony S-Log3"
        Regex("samsung[ _-]?log",RegexOption.IGNORE_CASE).containsMatchIn(text)->"Samsung Log"
        text.contains("Apple Log",true)->"Apple Log"
        else->""
    }
}
