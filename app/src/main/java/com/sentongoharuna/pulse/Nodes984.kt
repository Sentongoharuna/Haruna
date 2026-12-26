package com.sentongoharuna.pulse

import java.io.File
import kotlin.math.*

/** Each parallel run reads the same upstream frame. Merge its outputs in lane
 * order using an incremental arithmetic mean. Disabled branches have no vote. */
internal object Nodes984 {
    val blends=listOf("Normal","Multiply","Screen","Overlay","Soft light","Difference")
    val effects=listOf("Grade","Grain","Bloom","Halation","Diffusion","Skin restore")
    fun advanced(l:Layer943)=l["t972.du985.Look"]>0||l["Parallel"]!=0||l["Blend984"]!=0||l["Effect984"]!=0||l["Shape"]==5
    fun groups(list:List<Layer943>):List<List<Int>>{
        val out=mutableListOf<MutableList<Int>>()
        for(i in list.indices){
            if(i==0||list[i]["Parallel"]==0)out.add(mutableListOf())
            out.last().add(i)
        }
        return out
    }
    fun inputs(dir:File):List<String>{
        val args=mutableListOf<String>()
        var i=1
        while(true){
            val f=File(dir,"alpha984-$i.raw")
            if(!f.isFile)break
            args+=listOf("-f","rawvideo","-pixel_format","gray","-video_size","256x256","-i",f.path)
            i++
        }
        return args
    }
    fun blend(mode:Int):String{
        val x="(A/65535)";val y="(B/65535)"
        val expr=when(mode){
            1->"A*B/65535"
            2->"65535-(65535-A)*(65535-B)/65535"
            3->"if(lt(A,32768),2*A*B/65535,65535-2*(65535-A)*(65535-B)/65535)"
            4->"65535*((1-2*$y)*$x*$x+2*$y*$x)"
            5->"abs(A-B)"
            else->"B"
        }
        return "blend=all_expr='$expr'"
    }
    fun append(g:StringBuilder,dir:File,layers:List<Layer943>,sec:Double,still:Int?,matte:Int,
               cube:(String,(DoubleArray)->Unit)->String){
        val batches=groups(layers).mapNotNull{group->
            when{
                matte in group->listOf(matte)
                matte>=0&&group.first()>matte->null
                else->group.filter{layers[it].on}.takeIf{it.isNotEmpty()}
            }
        }
        val protect=batches.flatten().filter{layers[it]["Effect984"]==5 && it!=matte}
        if(protect.isNotEmpty()){
            g.append(",split=${protect.size+1}[source984]")
            protect.forEach{g.append("[restore$it]")}
            g.append(";[source984]null")
        }
        var image=0
        for(batch in batches){
            if(batch.size>1){
                g.append(",split=${batch.size}")
                for(i in batch)g.append("[lane$i]")
            }
            for(i in batch){
                if(batch.size>1)g.append(";[lane$i]null")
                val l=layers[i]
                val preview=i==matte
                val fx=l["Effect984"]
                val mode=l["Blend984"]
                val alpha=l.expression(sec,still)
                val raster=l["Shape"]==5
                val masked=alpha!="1.0" || raster
                val baseNeeded=masked||mode!=0
                val outputs=mutableListOf("edit$i")
                if(masked)outputs+=listOf("old$i","grid$i","size$i")
                if(mode!=0&&!preview)outputs.add("under$i")
                if(baseNeeded && outputs.size>1){
                    g.append(",split=${outputs.size}")
                    for(label in outputs)g.append("[$label]")
                    g.append(";[edit$i]null")
                }
                val power=l["Intensity984"].coerceIn(0,100)
                if(fx==5){
                    val mask=cube("skin$i"){a->a.fill(Mask984.skin(a,l["Skin target"],l["Skin width"]))}
                    if(preview)g.append(",$mask")
                    else g.append("[changed$i];[restore$i]split[clean$i][key$i];[key$i]$mask,format=gbrp16le[skin$i];[changed$i][clean$i][skin$i]maskedmerge")
                }else{
                    val lut=cube("grade$i",Paint943.Table(l,preview)::map)
                    g.append(",$lut,format=gbrp16le")
                    if(!preview&&l["t972.du985.Look"]>0)Signature985.engine(Tone972.from(l))?.let{sig->
                        if(sig.mist>0)g.append(",split[baseS$i][softS$i];[softS$i]gblur=sigma=3[blurS$i];[baseS$i][blurS$i]blend=all_expr='A+(B-A)*${sig.mist*.01}'")
                        if(sig.grain>0)g.append(",split[baseT$i][grainT$i];[grainT$i]").append(Optics963.texture(sig.grain*2,true,still))
                            .append(",format=gbrp16le[dustT$i];[baseT$i][dustT$i]blend=all_mode=grainmerge")
                    }
                    if(!preview && power>0)when(fx){
                        1->g.append(",split[film$i][texture$i];[texture$i]").append(Optics963.texture(power*2,true,still))
                            .append(",format=gbrp16le[dust$i];[film$i][dust$i]blend=all_mode=grainmerge")
                        2,3->{
                            val hot=cube("bright$i"){a->
                                val k=((a[0]*.2126+a[1]*.7152+a[2]*.0722-.58)/.42).coerceIn(0.0,1.0)
                                for(j in 0..2)a[j]=k*if(fx==2)a[j] else when(j){0->1.0;1->.22;else->.05}
                            }
                            g.append(",split[film$i][light$i];[light$i]$hot,format=gbrp16le,gblur=sigma=${if(fx==2)10 else 4}[soft$i];[film$i][soft$i]").append(Optics963.screen(power))
                        }
                        4->g.append(",split[film$i][soft$i];[soft$i]gblur=sigma=4[blur$i];[film$i][blur$i]blend=all_expr='A+(B-A)*${power*.01}'")
                    }
                }
                if(mode!=0&&!preview)g.append("[top$i];[under$i][top$i]").append(blend(mode))
                if(masked){
                    val dim=if(raster)256 else if(l["Shape"]==0)4 else if(l["Feather"]<8)384 else 192
                    g.append("[paint$i];[grid$i]scale=$dim:$dim,format=gray16le")
                    if(raster){
                        image++
                        File(dir,"alpha984-$image.raw").writeBytes(Mask984.decode(requireNotNull(l.stencil)))
                        g.append("[clock$i];[$image:v:0]format=gray16le[still$i];[clock$i][still$i]blend=all_expr='B':repeatlast=1")
                    }
                    g.append(",geq=lum='65535*($alpha)'")
                    if(l["Shape"]>=4 && l["Feather"]>0)g.append(",gblur=sigma=${l["Feather"]*.10}")
                    g.append("[small$i];[small$i][size$i]scale=w=rw:h=rh:flags=bilinear:in_range=pc:out_range=pc,format=gbrp16le[mask$i];")
                    if(preview)g.append("[old$i]nullsink;[paint$i][mask$i]blend=all_expr='A*B/65535'")
                    else g.append("[old$i][paint$i][mask$i]maskedmerge")
                }
                if(batch.size>1)g.append("[result$i]")
            }
            if(batch.size>1){
                g.append(";[result${batch.first()}]null")
                for((n,i) in batch.withIndex())if(n>0)
                    g.append("[sum$i];[sum$i][result$i]blend=all_expr='A+(B-A)/${n+1}'")
            }
        }
    }
}
