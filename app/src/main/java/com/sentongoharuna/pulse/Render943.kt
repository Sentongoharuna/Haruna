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
    fun snapshot()=Recipe943(layers.map{it.cloneLayer()}.toMutableList(),finish.cloneLayer())
    fun encode():String{
        val list=JSONArray()
        for(l in layers+finish){
            val path=JSONArray()
            for(m in l.path)path.put(JSONArray(listOf(m.time,m.x,m.y)))
            list.put(JSONObject().put("name",l.label).put("enabled",l.on).put("params",JSONObject(l.p)).put("keys",path))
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
                for(k in params.keys())l[k]=params.getInt(k)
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
        var size=0;var count=0
        f.forEachLine{raw->
            val line=raw.substringBefore('#').trim()
            if(line.isEmpty()||line.startsWith("TITLE "))return@forEachLine
            val t=line.split(space)
            when(t.first()){
                "LUT_3D_SIZE"->{require(size==0);size=t.last().toInt();require(size in 2..65)}
                "DOMAIN_MIN","DOMAIN_MAX"->require(t.size==4&&t.drop(1).all{it.toDouble()==if(t[0]=="DOMAIN_MIN")0.0 else 1.0})
                else->{require(size>0&&t.size==3&&t.all{it.toDouble().isFinite()});count++}
            }
        }
        require(size>0&&count==size*size*size){"Incomplete 3D cube"}
        return size
    }
    private val space=Regex("\\s+")
    fun hot(c:Context)=Build.VERSION.SDK_INT>=29&&c.getSystemService(PowerManager::class.java).currentThermalStatus>=3
    fun graph(dir:File,recipe:Recipe943,sec:Double,still:Int?,input:File?,hlg:Boolean,matte:Int,
              big:Boolean,matrix:String,range:String,abort:()->Boolean):String{
        val max=if(still==null)1920 else 640
        val limit=if(still==null)1080 else 400
        val m=when(matrix){"bt2020nc"->"bt2020";"smpte170m","bt470bg"->"bt601";else->"bt709"}
        val g=StringBuilder("[0:v:0]scale=w='min(iw,if(gt(iw,ih),$max,$limit))':h='min(ih,if(gt(iw,ih),$limit,$max))':force_original_aspect_ratio=decrease:force_divisible_by=2:in_color_matrix=$m:in_range=$range,setsar=1,format=gbrp16le")
        val size=if(big)65 else 33
        fun cube(id:String,fn:(DoubleArray)->Unit):String{
            check(!abort()){"Render stopped"}
            val f=File(dir,"$id.cube")
            Paint943.write(f,size,fn)
            return "lut3d=file=${f.path}:interp=tetrahedral"
        }
        require(!hlg||input==null)
        if(hlg)g.append(",").append(cube("hlg"){Prism942.map(it,0,inputHlg=true)})
        if(input!=null)g.append(",lut3d=file=${input.path}:interp=tetrahedral")
        g.append(",format=gbrp")
        val end=recipe.finish
        if(end.on&&end["Noise"]>0&&still==null){
            val a=end["Noise"]*.001
            g.append(",atadenoise=s=5:0a=$a:1a=$a:2a=$a")
        }
        for((i,l) in recipe.layers.withIndex()){
            if(!l.on&&matte!=i)continue
            val lut=cube("l$i",Paint943.Table(l,i==matte)::map)
            val alpha=l.expression(sec,still)
            if(i==matte){g.append(",$lut");break}
            if(alpha=="1.0")g.append(",$lut")
            else if(l["Shape"]==0&&l["Animate"]==0){
                g.append(",split=2[o$i][e$i];[e$i]$lut,format=gbrp[c$i];[c$i][o$i]blend=all_mode=normal:all_opacity=$alpha")
            }else{
                // Compute the feathered mask once on a small plane. Keep both RGB images at
                // full delivery resolution. Temporal expressions use the source timestamps.
                val grid=if(l["Shape"]==0)"4:4" else if(l["Feather"]<8)"384:384" else "192:192"
                g.append(",split=4[o$i][e$i][mask$i][ref$i];[e$i]$lut,format=gbrp[c$i];")
                g.append("[mask$i]scale=$grid,format=gray,geq=lum='255*($alpha)'[low$i];")
                g.append("[low$i][ref$i]scale=w=rw:h=rh:flags=bilinear:in_range=pc:out_range=pc,format=gbrp[alpha$i];")
                g.append("[o$i][c$i][alpha$i]maskedmerge")
            }
        }
        if(end.on&&matte<0){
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
                g.append(",split=2[a$k][b$k];[b$k]$f,format=gbrp,gblur=sigma=$radius[c$k];[a$k][c$k]blend=all_mode=screen:all_opacity=${v*.01}")
            }
            if(end["Sharp"]>0)g.append(",unsharp=5:5:${end["Sharp"]*.01}:5:5:0")
            if(end["Grain"]>0)g.append(",noise=alls=${end["Grain"]}:allf=t+u")
        }
        if(still==null)g.append(",scale=out_color_matrix=bt709:out_range=tv,format=yuv420p") else g.append(",format=rgb24")
        return g.append("[graded]").toString()
    }
    fun render(c:Context,u:Uri,out:File,r:Recipe943,sec:Double,still:Int?,input:File?,hlg:Boolean,
               matte:Int,big:Boolean,matrix:String,range:String,abort:()->Boolean){
        val dir=File(c.cacheDir,"render943-"+System.nanoTime())
        check(dir.mkdirs())
        try{
            val graph=graph(dir,r,sec,still,input,hlg,matte,big,matrix,range,abort)
            val cmd=mutableListOf("-y","-v","error","-nostdin","-filter_complex_threads","2","-threads","2")
            if(still!=null)cmd+=listOf("-ss",(sec*still/1000).coerceAtMost((sec-.12).coerceAtLeast(0.0)).toString())
            cmd+=listOf("-i",FFmpegKitConfig.getSafParameterForRead(c,u),"-filter_complex",graph,"-map","[graded]","-threads","2")
            if(still!=null)cmd+=listOf("-frames:v","1","-c:v","png")
            else cmd+=listOf("-map","0:a:0?","-c:v","mpeg4","-fps_mode:v","passthrough","-enc_time_base:v","1:60000","-q:v","2","-pix_fmt","yuv420p",
                "-colorspace","bt709","-color_trc","bt709","-color_primaries","bt709","-color_range","tv",
                "-c:a","aac","-b:a","160k","-movflags","+faststart")
            cmd+=out.path
            val done=CountDownLatch(1)
            val job=FFmpegKit.executeWithArgumentsAsync(cmd.toTypedArray(),{done.countDown()})
            while(!done.await(300,TimeUnit.MILLISECONDS)){
                if(abort()||hot(c)||dir.usableSpace<160000000L){
                    FFmpegKit.cancel(job.sessionId)
                    done.await()
                    error("Stopped for heat, storage or cancellation")
                }
            }
            if(!ReturnCode.isSuccess(job.returnCode)||out.length()==0L){
                android.util.Log.w("Studio943",job.allLogsAsString.takeLast(800))
                error("Cannot process this clip. Check the input profile and available storage.")
            }
        }finally{dir.deleteRecursively()}
    }
}
