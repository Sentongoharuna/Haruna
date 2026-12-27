package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.os.*
import com.arthenica.ffmpegkit.*
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.json.*

internal class Recipe943(
    val layers:MutableList<Layer943> = mutableListOf(Layer943()),
    val finish:Layer943 = Layer943("Finish")
){
    // Derived from the current file at render time. Never inherit another clip's colour space.
    var incoming=0
    fun knee983(hlg:Boolean)=(finish.p["HDR knee"]?:if(hlg)45 else 60).coerceIn(10,90)
    var review=Review964()
    var proof=""
    var progress99:((String,Int)->Unit)?=null
    var eco965=false
    fun snapshot()=Recipe943(layers.map{it.cloneLayer()}.toMutableList(),finish.cloneLayer())
    fun encode():String{
        val list=JSONArray()
        for(l in layers+finish){
            val path=JSONArray()
            for(m in l.path)path.put(JSONArray(listOf(m.time,m.x,m.y)))
            list.put(JSONObject().put("mask984",l.stencil.takeIf{l["Shape"]==5}).put("rev",15).put("name",l.label).put("enabled",l.on).put("params",JSONObject(l.p)).put("keys",path))
        }
        return list.toString()
    }
    companion object{
        fun read(text:String):Recipe943{
            val list=JSONArray(text)
            require(list.length() in 2..7)
            val all=MutableList(list.length()){i->
                val a=list.getJSONObject(i)
                val l=Layer943(a.getString("name"),a.getBoolean("enabled"))
                val params=a.getJSONObject("params")
                for(k in params.keys()){
                    val v=params.getInt(k)
                    if(k.startsWith(Tone972.prefix+Film104.prefix))require(Film104.valid(k.removePrefix(Tone972.prefix),v))
                    if(k.startsWith(Tone972.prefix+Signature985.prefix))require(Signature985.valid(k.removePrefix(Tone972.prefix),v))
                    if(k.startsWith(Tone972.prefix+Colour983.prefix))require(Colour983.valid(k.removePrefix(Tone972.prefix),v))
                    l[k]=v
                }
                require(l["Look"] in Prism942.names.indices && l["Frame961"] in Film961.ratios.indices)
                require(l["Colour target"] in Optics963.targets.indices&&l["Delivery fps"] in Optics963.rates.indices&&l["Gauge"] in Optics963.gauges.indices)
                if(i==list.length()-1&&a.optInt("rev",14)<15){
                    if(l["Noise"]>0)l["Motion guard"]=0
                    if(l["Sharp"]>0)l["Guard"]=0
                    if(l["Grain"]>0){l["Grain tone"]=0;l["Original grain"]=1}
                }
                require(l["Shape"] in 0..5 && l["Blend984"] in Nodes984.blends.indices && l["Effect984"] in Nodes984.effects.indices)
                if(l["Shape"]==5)l.stencil=a.getString("mask984").also{Mask984.decode(it)}
                val marks=a.getJSONArray("keys")
                for(j in 0 until marks.length()){
                    val m=marks.getJSONArray(j)
                    l.pin(m.getInt(0),m.getInt(1),m.getInt(2))
                }
                l
            }
            val end=all.removeAt(all.lastIndex)
            return Recipe943(all,end)
        }
    }
}

internal object Render943 {
    fun validate(f:File):Int{
        require(f.length() in 12..24000000){"Use a .cube file under 24 MB"}
        var size=0;var count=0;val headers=mutableSetOf<String>()
        f.forEachLine{raw->
            val line=raw.substringBefore('#').trim()
            if(line.isEmpty()||line.startsWith("TITLE "))return@forEachLine
            val t=line.split(space)
            when(t.first()){
                "LUT_3D_SIZE"->{require(size==0&&t.size==2);size=t.last().toInt();require(size in 2..65)}
                "DOMAIN_MIN","DOMAIN_MAX"->require(count==0&&headers.add(t[0])&&t.size==4&&t.drop(1).all{it.toDouble()==if(t[0]=="DOMAIN_MIN")0.0 else 1.0})
                else->{require(size>0&&t.size==3&&t.all{it.toDouble() in -16.0..16.0});count++}
            }
        }
        require(size>0&&count==size*size*size){"Incomplete 3D cube"}
        return size
    }
    // Standard .cube files do not require a colour-space declaration. Reject explicit
    // conflicts. The operator must still confirm the source, range and output.
    fun checkedInput(f:File,label:String):Int{
        val size=validate(f)
        val tags=f.bufferedReader().use{r->r.lineSequence().take(64).map{it.trim().lowercase()}
            .filter{it.startsWith("title ")||it.startsWith("#")}.joinToString(" ")}
        require(!listOf("du lab","du-lab","du camera","du 94.","rec709 to log","709 to log","709_to_log","hlg to 709","hlg-to-709").any{it in tags})
        val samsung="samsung" in tags||"s-log samsung" in tags
        require(!samsung||label.startsWith("Samsung"))
        if(label.startsWith("Samsung"))require(!listOf("v-log","s-log3","arri log","apple log","logc","c-log").any{it in tags})
        return size
    }
    private val space=Regex("\\s+")
    fun hot(c:Context)=Build.VERSION.SDK_INT>=29&&c.getSystemService(PowerManager::class.java).currentThermalStatus>=3
    enum class Delivery(val suffix:String,val mime:String,val title:String,val pixel:String) {
        Share("mp4","video/mp4","Share · MP4 · 1080p · 8-bit","yuv420p"),
        Print("mov","video/quicktime","Master · ProRes 422 HQ · 4K · 10-bit","yuv422p10le"),
        Archive("mkv","video/x-matroska","Archive · FFV1 RGB · 4K · 16-bit","gbrp16le")
    }
    fun graph(dir:File,recipe:Recipe943,sec:Double,still:Int?,input:File?,hlg:Boolean,matte:Int,
              big:Boolean,matrix:String,range:String,delivery:Delivery,abort:()->Boolean):String{
        val master=delivery!=Delivery.Share
        val proof=recipe.review
        val cap=if(still==null&&proof.kind==0)recipe.finish["Size986"] else 0
        val max=when{cap==1->1280;cap==2->1920;proof.frame->3840;recipe.eco965->384;still!=null||proof.trio->640;proof.kind==4->1280;master->3840;else->1920}
        val limit=when{cap==1->720;cap==2->1080;proof.frame->2160;recipe.eco965->216;still!=null->400;proof.trio->360;proof.kind==4->720;master->2160;else->1080}
        val m=when(matrix){"bt2020nc"->"bt2020";"smpte170m","bt470bg"->"bt601";else->"bt709"}
        val g=StringBuilder("[0:v:0]scale=w='min(iw,if(gt(iw,ih),$max,$limit))':h='min(ih,if(gt(iw,ih),$limit,$max))':force_original_aspect_ratio=decrease:force_divisible_by=2:in_color_matrix=$m:in_range=$range,setsar=1,format=gbrp16le")
        val size=if(big)65 else 33
        fun cube(id:String,fn:(DoubleArray)->Unit):String{
            check(!abort()){"Render stopped"}
            val f=File(dir,"$id.cube")
            Paint943.write(f,size,fn)
            return "lut3d=file=${f.path}:interp=tetrahedral"
        }
        if(proof.trio)g.append(",split[raw964][norm964];[norm964]null")
        require(!hlg||input==null)
        if(recipe.incoming!=0){
            require(!hlg&&input==null)
            g.append(",").append(cube("normalize"){Profile982.normalize(it,recipe.incoming,recipe.knee983(false))})
        }
        if(hlg)g.append(",").append(cube("hlg"){Prism942.map(it,0,inputHlg=true,kneePercent=recipe.knee983(true))})
        if(input!=null)g.append(",lut3d=file=${input.path}:interp=tetrahedral")
        if(proof.comparison)g.append(",split[base964][grade964];[grade964]null")
        val finish104=recipe.layers.asReversed().firstNotNullOfOrNull{
            if(it.on&&it["Mix"]>0)Film104.engine(Tone972.from(it)) else null
        }
        val end=finish104?.delivery(recipe.finish,master)?:recipe.finish
        // Preserve precision across both the preview and delivery graphs.
        val plane="gbrp16le"
        g.append(",format=$plane")
        if(end.on&&end["Noise"]>0&&still==null){
            val a=end["Noise"]*.001
            val guard=end["Motion guard"].coerceIn(0,100)
            val sum=a*(4-guard*.027)
            if(guard>0)g.append(",split=2[rawN][denN];[denN]")
            if(guard==0)g.append(",atadenoise=s=5:0a=$a:1a=$a:2a=$a")
            else g.append("atadenoise=s=5:a=s:0a=$a:1a=$a:2a=$a:0b=$sum:1b=$sum:2b=$sum")
            if(guard>0)g.append("[cleanN];[cleanN][rawN]limitdiff=threshold=${.004+a*(1.2-guard*.01)}:elasticity=2")
        }
        if(matte>=0 || recipe.layers.any{Nodes984.advanced(it)}){
            Nodes984.append(g,dir,recipe.layers,sec,still,matte,::cube)
        }else for((i,l) in recipe.layers.withIndex()){
            if(!l.on&&matte!=i)continue
            val lut=cube("l$i",Paint943.Table(l,i==matte)::map)
            val alpha=l.expression(sec,still)
            if(i==matte){g.append(",$lut");break}
            if(alpha=="1.0")g.append(",$lut")
            else if(l["Shape"]==0&&l["Animate"]==0){
                g.append(",split=2[o$i][e$i];[e$i]$lut,format=${plane}[c$i];[c$i][o$i]blend=all_mode=normal:all_opacity=$alpha")
            }else{
                // Compute the feathered mask once on a small plane. Keep both RGB images at
                // full delivery resolution. Temporal expressions use the source timestamps.
                val grid=if(l["Shape"]==0)"4:4" else if(l["Feather"]<8)"384:384" else "192:192"
                g.append(",split=4[o$i][e$i][mask$i][ref$i];[e$i]$lut,format=${plane}[c$i];")
                g.append("[mask$i]scale=$grid,format=gray16le,geq=lum='65535*($alpha)'")
                if(l["Shape"]==4)g.append(",gblur=sigma=${l["Feather"]*.13}")
                g.append("[low$i];")
                g.append("[low$i][ref$i]scale=w=rw:h=rh:flags=bilinear:in_range=pc:out_range=pc,format=${plane}[alpha$i];")
                g.append("[o$i][c$i][alpha$i]maskedmerge")
            }
        }
        if(end.on&&matte<0){
            finish104?.optics(g)
            for(k in listOf("Bloom","Halo")){
                val v=end[k]
                if(v==0)continue
                val th=end["Threshold"]/100.0
                val f=cube(k){a->
                    val y=a[0]*.2126+a[1]*.7152+a[2]*.0722
                    val z=((y-th)/(1-th)).coerceIn(0.0,1.0)
                    for(i in a.indices)a[i]=z*(if(k=="Bloom")a[i] else if(i==0)1.0 else if(i==1).22 else .05)
                }
                val radius=if(k=="Bloom")10 else 4
                g.append(",split=2[a$k][b$k];[b$k]$f,format=${plane},gblur=sigma=$radius[c$k];[a$k][c$k]")
                g.append(Optics963.screen(v))
            }
            if(end["Sharp"]>0){
                val guard=end["Guard"]
                if(guard>0)g.append(",split=2[rawS][preS];[preS]") else g.append(",")
                g.append("scale=out_color_matrix=bt709:out_range=pc,format=yuv444p16le,")
                g.append("unsharp=5:5:${end["Sharp"]*.01}:5:5:0")
                g.append(",scale=in_color_matrix=bt709:in_range=pc,format=gbrp16le")
                if(guard>0)g.append("[detailS];[detailS][rawS]limitdiff=threshold=${.006+.054*(1-guard*.01)}:elasticity=2")
            }
            if(end["Grain"]>0){
                val step=end["Grain size"].coerceIn(1,5)
                val tone=end["Grain tone"]*.01
                val mask=cube("grainMask"){v->
                    val y=.2126*v[0]+.7152*v[1]+.0722*v[2]
                    val low=end["Shadow grain"].coerceIn(0,100)*.01
                    val high=end["Highlight grain"].coerceIn(0,100)*.01
                    val weight=1-(1-low)*maxOf(0.0,1-2*y)-(1-high)*maxOf(0.0,2*y-1)
                    v.fill(weight*(1-tone*(2*y-1)*(2*y-1)))
                }
                g.append(",format=${plane},split=5[baseG][origG][weightG][noiseG][refG];")
                g.append("[noiseG]scale=w='max(2,trunc(iw/$step))':h='max(2,trunc(ih/$step))',")
                g.append(Optics963.texture(end["Grain"]*2,true,still))
                g.append("[fineG];")
                g.append("[fineG][refG]scale=w=rw:h=rh:flags=bilinear:in_range=pc:out_range=pc,format=${plane}[grainG];")
                g.append("[baseG][grainG]blend=all_mode=grainmerge[texturedG];[weightG]$mask,format=${plane}[alphaG];[origG][texturedG][alphaG]maskedmerge")
            }
        }
        val aspect=Film961.aspects[end["Frame961"]]
        val crop=if(aspect>0)"crop=w='max(2,2*trunc(min(iw,ih*$aspect)/2))':h='max(2,2*trunc(min(ih,iw/$aspect)/2))'" else "null"
        g.append(",").append(crop)
        if(end.on&&matte<0){
            Film964.finish(g,end,::cube)
            Optics963.optics(g,end,still,::cube)
        }
        if(proof.comparison){
            g.append("[film964];[base964]$crop[rec964];")
            if(proof.trio){
                g.append("[raw964]$crop[src964];[src964][rec964][film964]")
                g.append(if(proof.kind==1)"vstack=inputs=3" else "hstack=inputs=3")
            }else g.append("[rec964][film964]blend=all_expr='if(lt(X,W*${proof.wipe*.01}),A,B)'")
        }
        val index=end["Colour target"]
        val target=Optics963.targets[index]
        val space=if(target.matrix=="bt2020nc")"bt2020" else "bt709"
        if(still==null){
            require(index!=4||master){"Choose a 10- or 16-bit master for HLG"}
            if(index!=0)g.append(",").append(cube("output"){Optics963.convert(it,index)})
            val rate=end["Delivery fps"]
            if(rate!=0)g.append(",fps=fps=${Optics963.rates[rate]}:round=near")
        }
        when{
            proof.frame->g.append(",format=rgb48be")
            still!=null->g.append(",format=rgb24")
            delivery==Delivery.Archive->g.append(",format=gbrp16le")
            else->g.append(",scale=out_color_matrix=$space:out_range=tv,format=${delivery.pixel}")
        }
        if(still==null){
            val rgb=delivery==Delivery.Archive
            g.append(",setparams=color_primaries=${target.primaries}:color_trc=${target.transfer}:colorspace=${if(rgb)"gbr" else target.matrix}:range=${if(rgb)"pc" else "tv"}")
        }
        return g.append("[graded]").toString()
    }
    fun render(c:Context,u:Uri,out:File,r:Recipe943,sec:Double,still:Int?,input:File?,hlg:Boolean,
               matte:Int,big:Boolean,matrix:String,range:String,delivery:Delivery=Delivery.Share,abort:()->Boolean){
        val dir=File(c.cacheDir,"render943-"+System.nanoTime())
        check(dir.mkdirs())
        try{
            val graph=graph(dir,r,sec,still,input,hlg,matte,big,matrix,range,delivery){abort()||hot(c)}
            check(!abort()&&!hot(c)){"Render paused · check temperature"}
            val target=Optics963.targets[r.finish["Colour target"]]
            val clock=Optics963.timebase(r.finish["Delivery fps"])
            val threads=if(r.eco965)"1" else "2"
            val cmd=mutableListOf("-y","-v","error","-nostdin","-filter_complex_threads",threads,"-threads",threads)
            if(still!=null)cmd+=listOf("-ss",(sec*still/1000).coerceAtMost((sec-.12).coerceAtLeast(0.0)).toString())
            cmd+=listOf("-i",FFmpegKitConfig.getSafParameterForRead(c,u))
            cmd+=Nodes984.inputs(dir)
            cmd+=listOf("-filter_complex",graph,"-map","[graded]","-threads",threads)
            if(still==null&&r.review.length>0)cmd+=listOf("-ss",r.review.start.toString(),"-t",r.review.length.toString())
            if(still!=null)cmd+=listOf("-frames:v","1","-c:v","png")
            else if(delivery!=Delivery.Share){
                cmd+=listOf("-map","0:a:0?","-fps_mode:v","passthrough","-enc_time_base:v",clock,
                    "-pix_fmt",delivery.pixel,"-color_trc",target.transfer,"-color_primaries",target.primaries,"-c:a","pcm_s16le")
                if(delivery==Delivery.Print)cmd+=listOf("-c:v","prores_ks","-profile:v","3","-colorspace",target.matrix,"-color_range","tv")
                else cmd+=listOf("-c:v","ffv1","-level","3","-slicecrc","1","-colorspace","rgb","-color_range","pc")
            }
            else {
                val mbps=if(r.review.kind==0)r.finish["Mbps986"].takeIf{it in Queue986.rates}?:0 else 0
                cmd+=listOf("-map","0:a:0?","-c:v","mpeg4","-fps_mode:v","passthrough","-enc_time_base:v",clock,if(mbps==0)"-q:v" else "-b:v",if(mbps==0)"2" else "${mbps}M","-pix_fmt","yuv420p",
                "-colorspace",target.matrix,"-color_trc",target.transfer,"-color_primaries",target.primaries,"-color_range","tv",
                "-c:a","aac","-b:a","160k","-movflags","+faststart")
            }
            if(r.review.mute)cmd+="-an"
            cmd+=out.path
            val done=CountDownLatch(1)
            val job=FFmpegKit.executeWithArgumentsAsync(cmd.toTypedArray(),{done.countDown()})
            while(!done.await(300,TimeUnit.MILLISECONDS)){
                if(r.progress99!=null){
                    val duration=r.review.length.takeIf{it>0}?:sec
                    val ms=job.lastReceivedStatistics?.time?:0.0
                    if(ms.isFinite()&&duration>0)r.progress99?.invoke("Rendering",(ms/(duration*10)).toInt().coerceIn(0,99))
                }
                val reason=when{
                    abort()->"Render cancelled"
                    hot(c)->"Stopped to cool down. Resume after cooling."
                    dir.usableSpace<160000000L->"Stopped to protect storage. Free space and retry."
                    else->null
                }
                if(reason!=null){
                    FFmpegKit.cancel(job.sessionId)
                    done.await()
                    error(reason)
                }
            }
            if(!ReturnCode.isSuccess(job.returnCode)||out.length()==0L){
                android.util.Log.w("Studio943",job.allLogsAsString.takeLast(800))
                error("Cannot process this clip. Check the input profile and available storage.")
            }
            if(still==null){
                val info=FFprobeKit.getMediaInformation(out.path).mediaInformation?:error("Unreadable master")
                val video=info.streams.first{it.type=="video"}.allProperties
                val expected=when(delivery){Delivery.Print->"prores";Delivery.Archive->"ffv1";Delivery.Share->"mpeg4"}
                check(video.optString("codec_name")==expected&&video.optString("pix_fmt")==delivery.pixel){"Unexpected master format"}
                run{
                    check(video.optString("color_primaries")==target.primaries&&video.optString("color_transfer")==target.transfer&&
                        video.optString("color_space")==if(delivery==Delivery.Archive)"gbr" else target.matrix){"Check master colour tags"}
                }
                val w=video.optInt("width");val h=video.optInt("height")
                val cap=when(if(r.review.kind==0)r.finish["Size986"] else 0){1->1280;2->1920;else->if(delivery==Delivery.Share)1920 else 3840}
                if(r.review.kind==0)check(w>0&&h>0&&maxOf(w,h)<=cap){"Check delivery dimensions"}
                val duration=info.allProperties.optJSONObject("format")?.optDouble("duration")?:0.0
                val expectedSeconds=r.review.length.takeIf{it>0}?:sec
                check(kotlin.math.abs(duration-expectedSeconds)<kotlin.math.max(.65,expectedSeconds*.02)){"Check master duration"}
                val audio=info.streams.firstOrNull{it.type=="audio"}?.allProperties
                val av=if(audio==null)"Silent" else{
                    fun delta(key:String):String{
                        val ms=(audio.optDouble(key)-video.optDouble(key))*1000
                        return if(ms.isFinite())"${ms.toInt()} ms" else "unknown"
                    }
                    "Audio ${audio.optString("codec_name")} · start Δ ${delta("start_time")} · length Δ ${delta("duration")}"
                }
                val speed=if(duration>0)CineMath94.text(out.length()*8e-6/duration,2) else "unknown"
                r.proof="File average $speed Mb/s · "+ "${video.optInt("width")} × ${video.optInt("height")} · $expected · ${delivery.pixel}\n"+
                    "${target.name} · ${video.optString("color_transfer")} · ${video.optString("color_space")}\n"+
                    Film964.timing(video.optString("avg_frame_rate"),r.finish["Delivery fps"])+"\n$av\n${CineMath94.text(duration,2)} s · ${out.length()} bytes"
            }
        }finally{dir.deleteRecursively()}
    }
}
