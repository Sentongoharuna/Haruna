package com.sentongoharuna.pulse

import kotlin.math.*

/** Linear Rec.2020, D65 throughout. Independent of Android so the distributed cubes
 * and the camera and editor use one implementation. Input RGB is already range-expanded. */
internal object Prism942 {
    const val version="DU 94.3 / 1"
    val names=listOf("Off","Natural","Cinema","Blockbuster","Romance","Thriller","Africa Gold","Kampala","Documentary","Night","Vintage","Portrait","Monochrome",
        "Neutral Film","Kampala Night","Lake Victoria","Pearl of Africa")+Film961.names
    private data class Tone(val contrast:Double,val saturation:Double,val bias:Double,val lowR:Double,val lowB:Double,val highR:Double,val highB:Double,val lift:Double=0.0)
    private val tone=listOf(
        Tone(1.0,1.0,0.0,0.0,0.0,0.0,0.0),
        Tone(1.035,1.04,.01,0.0,0.0,.005,-.005),
        Tone(1.16,.94,-.025,-.018,.022,.025,-.017,.008),
        Tone(1.26,1.12,-.015,-.061,.046,.058,-.067),
        Tone(.91,.91,.095,.045,.016,.048,-.009,.027),
        Tone(1.35,.68,-.108,-.052,.035,-.013,.02),
        Tone(1.08,1.1,.054,.032,-.016,.06,-.113),
        Tone(1.18,1.21,.008,-.015,.048,.044,-.041),
        Tone(1.07,.94,.018,-.005,.004,.012,-.013),
        Tone(1.02,.8,.12,-.04,.08,-.01,.037,.009),
        Tone(.90,.72,.021,.046,.006,.047,-.067,.064),
        Tone(.969,.93,.082,.026,.006,.036,-.026,.009),
        Tone(1.225,0.0,-.028,0.0,0.0,0.0,0.0,.012),
        Tone(1.05,1.0,0.0,0.0,0.0,0.0,0.0),
        Tone(1.15,1.19,.06,-.035,.075,.045,-.012,.008),
        Tone(1.08,1.08,.02,-.014,.026,.018,-.035),
        Tone(1.07,1.02,.028,.018,-.004,.03,-.055)
    )
    fun linear(x:Double)=if(x<.081) x/4.5 else ((x+.099)/1.099).pow(1/.45)
    fun signal(x:Double)=if(x<.018) 4.5*x else 1.099*x.pow(.45)-.099
    fun hlg(x:Double)=if(x<=.5)x*x/3 else (exp((x-.55991073)/.17883277)+.28466892)/12
    fun labToHlg(code:Double):Double{
        val linear=CineMath94.decodeStudy(code)*hlg(.75)
        return (if(linear<=1.0/12)sqrt(3*linear) else .17883277*ln(12*linear-.28466892)+.55991073).coerceIn(0.0,1.0)
    }
    // A separate scene-relative work file from a verified HLG master. Never used on SDR.
    fun labFilter(full:Boolean):String{
        val x="(val/maxval)"
        val e="if(lte($x,0.5),$x*$x/3,(exp(($x-0.55991073)/0.17883277)+0.28466892)/12)"
        val curve="maxval*log(1+64*$e/"+hlg(.75)+")/log(1025)"
        return "scale=in_color_matrix=bt2020:in_range="+(if(full)"pc" else "tv")+
            ":out_range=full,format=gbrp16le,lutrgb=r='$curve':g='$curve':b='$curve'"
    }
    fun code(x:Double,limited:Boolean,bits:Int):Double{
        require(bits in 8..16)
        val step=1 shl (bits-8)
        return if(limited)(x-16*step)/(219*step) else x/((1 shl bits)-1)
    }
    fun panSeconds(skewNs:Long,pct:Double=1.0)=skewNs*1e-9*100/pct
    fun progress(t:Double,smooth:Boolean)=t.coerceIn(0.0,1.0).let{if(smooth)it*it*(3-2*it)else it}
    // RGB float intermediates retain negatives and over-range values until output mapping.
    fun map(v:DoubleArray,look:Int,mix:Int=100,shoulder:Int=0,inputHlg:Boolean=false,peak:Int=1000,kneePercent:Int=45){
        if(!inputHlg&&(look==0||mix==0)&&shoulder==0)return
        var r:Double;var g:Double;var b:Double
        if(inputHlg){
            r=hlg(v[0]);g=hlg(v[1]);b=hlg(v[2])
            val gamma=1.2+.42*log10(peak.coerceIn(400,2000)/1000.0)
            val f=((.2627*r+.678*g+.0593*b).coerceAtLeast(.000001)).pow(gamma-1)/hlg(.75).pow(gamma)
            r*=f;g*=f;b*=f
        }else{
            val x=linear(v[0]);val y=linear(v[1]);val z=linear(v[2])
            r=.627404*x+.329283*y+.043313*z
            g=.069097*x+.919540*y+.011363*z
            b=.016392*x+.088013*y+.895595*z
        }
        val lum=.2627*r+.678*g+.0593*b
        val y=if(inputHlg||shoulder>0||look==13){
            val knee=if(inputHlg)kneePercent.coerceIn(10,90)*.01 else if(look==13) .97-.35*mix/100.0-.15*shoulder/100.0 else .97-.55*shoulder/100.0
            if(lum<knee)lum else knee+(1-knee)*(1-exp(-(lum-knee)/(1-knee)))
        }else lum
        val scale=if(abs(lum)>1e-10)y/lum else 1.0
        val rr=(1.660491*r-.587641*g-.072850*b)*scale
        val gg=(-.124550*r+1.132900*g-.008350*b)*scale
        val bb=(-.018151*r-.100579*g+1.118730*b)*scale
        // Reduce saturation along the constant-luminance axis when the output gamut is exceeded.
        val upper=maxOf(rr,gg,bb)-y
        val lower=y-minOf(rr,gg,bb)
        val k=minOf(1.0,(1-y)/max(upper,1e-9),y/max(lower,1e-9)).coerceIn(0.0,1.0)
        v[0]=signal(y+(rr-y)*k);v[1]=signal(y+(gg-y)*k);v[2]=signal(y+(bb-y)*k)
        if(Film961.valid(look)){Film961.apply(v,look,mix);return}
        val p=tone[look]
        val l=(.2126*v[0]+.7152*v[1]+.0722*v[2]).coerceIn(0.0,1.0)
        val weight=4*l*(1-l)
        val mid=l+weight*((l-.5)*(p.contrast-1)+p.bias*.46)+p.lift*(1-l).pow(3)
        val tr=weight*(p.lowR*(1-l)+p.highR*l)
        val tb=weight*(p.lowB*(1-l)+p.highB*l)
        val amount=if(look==0)0.0 else mix.coerceIn(0,100)*.01
        for(i in 0..2){
            val t=when(i){0->tr;1->-.23*tr-.1*tb;else->tb}
            val sat=if(look==9||look==14)p.saturation*(.5+.5*min(1.0,l*4)) else p.saturation
            val out=mid+(v[i]-l)*sat+t
            v[i]=(v[i]+(out-v[i])*amount).coerceIn(0.0,1.0)
        }
    }
    fun rgb(r:Double,g:Double,b:Double,id:Int,mix:Int,roll:Int,hlg:Boolean=false,peak:Int=1000):Int {
        val v=doubleArrayOf(r,g,b);map(v,id,mix,roll,hlg,peak)
        fun ch(i:Int)=(v[i]*255).roundToInt().coerceIn(0,255)
        return (255 shl 24) or (ch(0) shl 16) or (ch(1) shl 8) or ch(2)
    }
    fun cube(out:java.io.Writer,id:Int,hlg:Boolean=false){
        out.write("# $version\nTITLE \"DU "+(if(hlg)"HLG BT.2020 to SDR Rec.709" else names[id])+"\"\nLUT_3D_SIZE 33\nDOMAIN_MIN 0 0 0\nDOMAIN_MAX 1 1 1\n")
        for(b in 0..32)for(g in 0..32)for(r in 0..32){
            val v=doubleArrayOf(r/32.0,g/32.0,b/32.0);map(v,id,inputHlg=hlg)
            out.write(v.joinToString(" "){((it*1e7).roundToLong()/1e7).toString()}+"\n")
        }
    }
    @JvmStatic fun main(args:Array<String>){
        java.io.File(args.single(),"DU-Lab-v1-to-HLG.cube").bufferedWriter().use{out->
            out.write("# DU Lab v1 to BT.2020 HLG. For DU Lab work files only.\nTITLE \"DU Lab to HLG\"\nLUT_3D_SIZE 65\nDOMAIN_MIN 0 0 0\nDOMAIN_MAX 1 1 1\n")
            val values=List(65){(labToHlg(it/64.0)*1e7).roundToLong()/1e7}
            for(b in values)for(g in values)for(r in values)out.write("$r $g $b\n")
        }
        for(i in names.indices){
            val label=if(i==0)"HLG-to-709" else names[i].replace(" ","-")
            java.io.File(args.single(),"DU-$label.cube").bufferedWriter().use{cube(it,i,i==0)}
        }
    }
}

internal object Heat942 {
    // DU reports Android pressure and scales monitoring. Only operator choices park the viewfinder.
    enum class Action { RUN, THROTTLE, PAUSE }
    fun warning(level:Int)=when{
        level>=4 -> "Critical heat · stop and let the phone cool now"
        level==3 -> "High heat · Android may limit capture"
        level==2 -> "Warm · lower preview load"
        else -> ""
    }
    fun action(level:Int,rolling:Boolean,idle:Boolean,library:Boolean):Action = when{
        !rolling && (idle||library)->Action.PAUSE
        level>=2->Action.THROTTLE
        else->Action.RUN
    }
}
