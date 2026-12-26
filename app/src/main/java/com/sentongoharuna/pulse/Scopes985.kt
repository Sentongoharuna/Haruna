package com.sentongoharuna.pulse

import kotlin.math.*
import java.util.Locale

/** Analyse the bounded SDR monitor. If available, test source chromaticities
 * separately, before the input transform has compressed the gamut. */
internal object Scopes985 {
    val modes=listOf("Clean","Zebra","False colour","RGB limits","Gamut","Cast map","Δ reference")
    val palettes=listOf("Studio","Thermal","High contrast")
    val colours=arrayOf(
        intArrayOf(0x5b34b4,0x2d65cc,0x38dc94,0x757877,0xffbb35,0xff3636),
        intArrayOf(0x13094c,0x782da9,0x30f0ef,0xce4383,0xf98b29,0xfff485),
        intArrayOf(0x080808,0x286df6,0xffffff,0x626262,0xffda24,0xff31c7)
    )
    fun falseRGB(ire:Float,grey:Float,palette:Int):Int{
        val band=when{
            ire<5->0
            ire<grey*50->1
            abs(ire-grey*100)<4->2
            ire>=97->5
            ire>=80->4
            else->3
        }
        return colours[palette.coerceIn(colours.indices)][band] or 0xdc000000.toInt()
    }
    fun legend(palette:Int)=listOf("Purple · blue · green · grey · amber · red",
        "Indigo · violet · cyan · pink · orange · yellow","Black · blue · white · grey · yellow · magenta")[palette]+
        "\n<5 · <20 · 41 ±4 · other · ≥80 · ≥97 IRE"
    fun channel(c:Int,i:Int)=(c ushr (16-i*8)) and 255
    private fun tint(r:Int,g:Int,b:Int,opacity:Int=214)=(opacity shl 24) or (r shl 16) or (g shl 8) or b
    fun limits(c:Int,limit:Int):Int{
        var high=0;var low=0
        for(i in 0..2){
            val v=channel(c,i)
            if(v>=limit)high=high or (255 shl (16-8*i))
            if(v<=255-limit)low=low or (255 shl (16-8*i))
        }
        return when{
            high!=0->high or 0xed000000.toInt()
            low!=0->low or 0x80000000.toInt()
            else->0
        }
    }
    fun heat(c:Int,reference:Int?):Int{
        val r=channel(c,0);val g=channel(c,1);val b=channel(c,2)
        if(reference!=null){
            val diff=maxOf(abs(r-channel(reference,0)),abs(g-channel(reference,1)),abs(b-channel(reference,2)))
            return tint(255,min(235,280-diff),30,min(235,diff*3))
        }
        val m=minOf(r,g,b)
        val d=maxOf(r,g,b)-m
        if(d<12)return 0
        return tint((r-m)*255/d,(g-m)*255/d,(b-m)*255/d,min(218,d*2))
    }
    const val HLG=8
    fun wide(source:Int)=source==2||source==3||source==HLG||source==Profile982.PQ||source==Profile982.ARRI
    // Exposure-independent chromaticity test. Negative target components
    // indicate a primary outside the target triangle. Highlights above 1
    // remain a separate exposure problem, not a chromaticity failure.
    class Gamut(private val source:Int,private val target:Int){
        private val ramp=DoubleArray(256){i->
            val x=i/255.0
            when(source){
                2->if(x<=.04045)x/12.92 else ((x+.055)/1.055).pow(2.4)
                HLG->Prism942.hlg(x)
                Profile982.PQ->Profile982.nits(x)
                Profile982.ARRI->Profile982.arri(x)
                else->Prism942.linear(x)
            }
        }
        fun outside(c:Int):Boolean{
            if(!wide(source))return false
            val r=ramp[channel(c,0)];val g=ramp[channel(c,1)];val b=ramp[channel(c,2)]
            val x:Double;val y:Double;val z:Double
            when(source){
                2->{x=1.22494*r-.22494*g;y=-.042057*r+1.042057*g;z=-.019638*r-.078636*g+1.098274*b}
                Profile982.ARRI->{
                    val a=.638008*r+.214704*g+.097744*b
                    val d=.291954*r+.823841*g-.115795*b
                    val e=.002798*r-.067034*g+1.153294*b
                    x=3.24097*a-1.537383*d-.498611*e
                    y=-.969244*a+1.875968*d+.041555*e
                    z=.055630*a-.203977*d+1.056972*e
                }
                else->{x=1.660491*r-.587641*g-.07285*b;y=-.12455*r+1.1329*g-.00835*b;z=-.018151*r-.100579*g+1.11873*b}
            }
            val floor=-.001*maxOf(x,y,z,.00001)
            return when(target){
                0,1->minOf(x,y,z)<floor
                2->minOf(.822462*x+.177538*y,.033194*x+.966806*y,.017083*x+.072397*y+.910520*z)<floor
                else->minOf(.627404*x+.329283*y+.043313*z,.069097*x+.919540*y+.011363*z,.016391*x+.088013*y+.895596*z)<floor
            }
        }
    }
    data class Reading(val ire:Double,val saturation:Double,val red:Double,val blue:Double,
                       val high:List<Double>,val low:List<Double>,val near:List<Double>,val gamut:Double?)
    fun read(p:IntArray,limit:Int,raw:IntArray?=null,source:Int=0,target:Int=0):Reading{
        require(p.isNotEmpty()&&limit in 128..255)
        val low=IntArray(3);val high=IntArray(3);val near=IntArray(3)
        var red=0L;var blue=0L;var lum=0.0;var sat=0L
        for(c in p){
            val r=channel(c,0);val g=channel(c,1);val b=channel(c,2)
            lum+=.2126*r+.7152*g+.0722*b;red+=r-g;blue+=b-g
            sat+=max(r,max(g,b))-min(r,min(g,b))
            for(i in 0..2){
                val v=channel(c,i)
                if(v==0)low[i]++
                if(v==255)high[i]++
                if(v>=limit||v<=255-limit)near[i]++
            }
        }
        val a=100.0/p.size
        val gamut=when{
            source<0->null
            !wide(source)->0.0
            raw==null||raw.isEmpty()->null
            else->{
                val g=Gamut(source,target)
                100.0*raw.count{g.outside(it)}/raw.size
            }
        }
        return Reading(lum*a/255,sat*a/255,red*a/255,blue*a/255,high.map{it*a},low.map{it*a},near.map{it*a},gamut)
    }
    fun pct(x:Double)=String.format(Locale.US,"%.1f",x)
    fun triplet(xs:List<Double>)=xs.joinToString(" / "){pct(it)}
    fun summary(frames:List<Reading>,target:Int,limit:Int,ref:Reading?=null):String{
        val y=frames.map{it.ire};val c=frames.map{it.saturation}
        fun peak(f:(Reading)->List<Double>)=triplet(List(3){i->frames.maxOf{f(it)[i]}})
        val gamut=frames.mapNotNull{it.gamut}.maxOrNull()
        return buildString{
            appendLine("SDR preview · ${frames.size} sample(s) · ${Optics963.targets[target].name} delivery")
            appendLine("Mean ${pct(y.average())} IRE · saturation (RGB spread) ${pct(c.average())}%")
            appendLine("Channel limits   R / G / B   ·   peak area %")
            appendLine("At white   "+peak{it.high}+"\nAt black   "+peak{it.low})
            appendLine("≤${255-limit} or ≥$limit   "+peak{it.near})
            appendLine("Outside target primaries · source   "+(gamut?.let{pct(it)+"%"}?:"unavailable"))
            if(frames.size>1){
                fun span(f:(Reading)->Double)=frames.maxOf(f)-frames.minOf(f)
                appendLine("Shot variation · ${pct(span{it.ire})} IRE · saturation ${pct(span{it.saturation})} pp")
                appendLine("Balance drift · R−G ${pct(span{it.red})} · B−G ${pct(span{it.blue})} pp")
            }
            if(ref!=null)appendLine("Against reference · Δ ${pct(y.average()-ref.ire)} IRE · Δ saturation ${pct(c.average()-ref.saturation)} pp")
            if(gamut!=null&&gamut>.05)appendLine("Check saturated edges before conversion. The working grade uses Rec.709.")
            if(frames.any{it.high.max()>1.0})appendLine("Check bright areas on RGB parade before lowering gain.")
            if(frames.any{it.low.max()>2.0})appendLine("Check shadow detail before raising lift.")
            if(frames.size==1&&ref==null)appendLine("Use Range report for colour consistency across time.")
        }.trim()
    }
}
