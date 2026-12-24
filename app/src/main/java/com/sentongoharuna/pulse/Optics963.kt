package com.sentongoharuna.pulse

import kotlin.math.*

/** Print effects are applied after creative layers and crop in the Rec.709 working space.
 * Output transforms are intentionally separate from the SDR monitor. */
internal object Optics963 {
    val gauges=listOf("8 mm","16 mm","35 mm","65 mm")
    val pages=listOf(
        listOf("Halation","Spread","Edge","Gate","Halo hue","Halo colour"),
        listOf("Emulsion","Gauge","Still grain","Grain bias"),
        listOf("Defocus","In focus","Falloff","Vignette","Roundness","Centre X","Centre Y"),
        listOf("Colour target","Delivery fps")
    )
    val defaults=mapOf("Spread" to 36,"Edge" to 85,"Gate" to 67,"Halo hue" to 14,"Halo colour" to 87,
        "Gauge" to 2,"Grain bias" to 68,"In focus" to 32,"Falloff" to 58,"Roundness" to 65,
        "Centre X" to 50,"Centre Y" to 50)
    fun active(f:Layer943)=listOf("Halation","Emulsion","Defocus","Vignette").any{f[it]>0}
    data class Target(val name:String,val primaries:String,val transfer:String,val matrix:String="bt709")
    val targets=listOf(
        Target("Rec.709","bt709","bt709"),
        Target("sRGB","bt709","iec61966-2-1"),
        Target("Display P3","smpte432","iec61966-2-1"),
        Target("BT.2020 SDR","bt2020","bt2020-10","bt2020nc"),
        Target("BT.2100 HLG","bt2020","arib-std-b67","bt2020nc")
    )
    val rates=listOf("Source","24000/1001","24","25","30000/1001","30","50","60000/1001","60")
    val rateLabels=listOf("Source","23.976","24","25","29.97","30","50","59.94","60")
    fun timebase(i:Int)=if(i==0)"1:60000" else "1:"+rates[i].substringBefore("/")
    // Only standard tagged SDR spaces can select these transforms. BT.2020 alone
    // carries no information about a manufacturer's Log curve.
    fun incoming(space:String,primaries:String,transfer:String)=when{
        space=="bt709"&&transfer=="iec61966-2-1"&&primaries=="bt709"->1
        space=="bt709"&&transfer=="iec61966-2-1"&&primaries=="smpte432"->2
        space=="bt2020nc"&&transfer in listOf("bt2020-10","bt2020-12")&&primaries=="bt2020"->3
        else->0
    }
    fun normalize(v:DoubleArray,index:Int){
        if(index==0)return
        fun channel(x:Double)=if(index==3)Prism942.linear(x) else if(x<=.04045)x/12.92 else ((x+.055)/1.055).pow(2.4)
        val x=channel(v[0]);val y=channel(v[1]);val z=channel(v[2])
        when(index){
            1->{v[0]=x;v[1]=y;v[2]=z}
            2->{
                v[0]=1.22494*x-.22494*y
                v[1]=-.042057*x+1.042057*y
                v[2]=-.019638*x-.078636*y+1.098274*z
            }
            3->{
                v[0]=1.660491*x-.587641*y-.07285*z
                v[1]=-.12455*x+1.1329*y-.00835*z
                v[2]=-.018151*x-.100579*y+1.11873*z
            }
        }
        for(i in v.indices)v[i]=Prism942.signal(v[i].coerceIn(0.0,1.0))
    }
    fun convert(v:DoubleArray,index:Int){
        if(index==0)return
        val x=Prism942.linear(v[0]);val y=Prism942.linear(v[1]);val z=Prism942.linear(v[2])
        when(index){
            1->{v[0]=x;v[1]=y;v[2]=z}
            2->{
                v[0]=.822462*x+.177538*y
                v[1]=.033194*x+.966806*y
                v[2]=.017083*x+.072397*y+.910520*z
            }
            else->{
                v[0]=.627404*x+.329283*y+.043313*z
                v[1]=.069097*x+.919540*y+.011363*z
                v[2]=.016391*x+.088013*y+.895596*z
            }
        }
        // Map reference white to 75% HLG with inverse 1.2 system gamma at 1000 nits.
        val gain=if(index==4)Prism942.hlg(.75)*max(.0000001,.2627*v[0]+.678*v[1]+.0593*v[2]).pow(1/1.2-1) else 1.0
        for(c in v.indices){
            val a=v[c]*gain
            v[c]=when(index){
                1,2->if(a<=.0031308)12.92*a else 1.055*a.pow(1/2.4)-.055
                3->Prism942.signal(a)
                else->if(a<=1.0/12)sqrt(3*a) else .17883277*ln(12*a-.28466892)+.55991073
            }.coerceIn(0.0,1.0)
        }
    }
    fun spill(v:DoubleArray,f:Layer943){
        val threshold=f["Gate"]*.01
        val t=((.2126*v[0]+.7152*v[1]+.0722*v[2]-threshold)/(1-threshold)).coerceIn(0.0,1.0)
        val h=f["Halo hue"]/60.0
        for(i in 0..2){
            val k=(h+6-i*2)%6
            v[i]=t*t*(3-2*t)*(1-f["Halo colour"]*.01*(2-abs(k-3)).coerceIn(0.0,1.0))
        }
    }
    // The same monochrome pattern is used on all channels. Coordinates give a
    // reproducible static plate and frame index changes the moving plate.
    fun texture(strength:Int,moving:Boolean,frame:Int?):String{
        val phase=if(!moving)"0" else frame?.toString()?:"N"
        return "format=gray16le,geq=lum='st(0,sin(X*12.9898+Y*78.233+$phase*37.719+0.73)*43758.5453);32768+${strength*164}*(ld(0)-floor(ld(0))-0.5)'"
    }
    // Some FFmpeg versions overflow signed 32-bit intermediates for 16-bit
    // screen and multiply. Use floating point products for both effects.
    fun screen(amount:Int)="blend=all_expr='A+${amount*.01}*B*(65535-A)/65535'"
    fun optics(g:StringBuilder,f:Layer943,frame:Int?,cube:(String,(DoubleArray)->Unit)->String){
        if(f["Defocus"]>0||f["Vignette"]>0){
            val x="((X+0.5)/W-${f["Centre X"]*.01})"
            val y="((Y+0.5)/H-${f["Centre Y"]*.01})"
            val r=f["Roundness"]*.01
            val dist="($r*hypot($x,$y)+${1-r}*max(abs($x),abs($y)))"
            val t="clip(($dist-${f["In focus"]*.005})/${f["Falloff"]*.005},0,1)"
            g.append(",split=3[scene][field][dims];[field]scale=256:256,format=gray16le,geq=lum='st(0,$t);65535*ld(0)*ld(0)*(3-2*ld(0))'[fieldL];")
            g.append("[fieldL][dims]scale=w=rw:h=rh:flags=bilinear:in_range=pc:out_range=pc,format=gbrp16le[radial];")
            val both=f["Defocus"]>0&&f["Vignette"]>0
            if(both)g.append("[radial]split[focal][shade];")
            if(f["Defocus"]>0){
                g.append("[scene]split[clear][soft];[soft]gblur=sigma=${.25+f["Defocus"]*.12}:steps=2[blur];[clear][blur]")
                g.append(if(both)"[focal]maskedmerge[lens];" else "[radial]maskedmerge")
            }
            if(f["Vignette"]>0){
                g.append(if(both)"[lens][shade]" else "[scene][radial]")
                g.append("blend=all_expr='A-${f["Vignette"]*.01}*A*B/65535'")
            }
        }
        if(f["Halation"]>0){
            val lut=cube("halation"){spill(it,f)}
            g.append(",split[baseH][hotH];[hotH]$lut,split[spillH][coreH];[spillH]gblur=sigma=${.5+f["Spread"]*.23}:steps=2[softH];")
            g.append("[softH][coreH]blend=all_mode=subtract:all_opacity=${f["Edge"]*.01}[rimH];[baseH][rimH]").append(screen(f["Halation"]))
        }
        if(f["Emulsion"]>0){
            val step=listOf(4.0,2.5,1.5,1.0)[f["Gauge"]]
            val lut=cube("response"){v->
                val t=2*(.2126*v[0]+.7152*v[1]+.0722*v[2])-1
                v.fill(1-f["Grain bias"]*.01*t*t)
            }
            g.append(",split=5[cleanE][baseE][densityE][inputE][sizeE];[inputE]scale=w='max(2,trunc(iw/$step))':h='max(2,trunc(ih/$step))',")
            g.append(texture(f["Emulsion"],f["Still grain"]==0,frame))
            g.append("[smallE];[smallE][sizeE]scale=w=rw:h=rh:flags=bilinear:in_range=pc:out_range=pc,format=gbrp16le[grainE];")
            g.append("[baseE][grainE]blend=all_mode=grainmerge[plateE];[densityE]$lut[maskE];[cleanE][plateE][maskE]maskedmerge")
        }
    }
}
