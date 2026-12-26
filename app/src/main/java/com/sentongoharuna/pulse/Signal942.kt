package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.*
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** Scopes for a decoded frame, independent of the camera viewfinder.
 * Keep native Y code values. Subsample by nearest neighbour, without scaling luma. */
internal object Signal942 {
    private fun input(c:Context,u:Uri)=if(u.scheme=="content")FFmpegKitConfig.getSafParameterForRead(c,u) else requireNotNull(u.path)
    fun tags(c:Context,u:Uri):JSONObject{
        val info=FFprobeKit.getMediaInformation(input(c,u)).mediaInformation
        val v=info?.streams?.firstOrNull{
            it.type=="video"&&it.allProperties.optJSONObject("disposition")?.optInt("attached_pic")!=1
        }?.allProperties?:return JSONObject()
        val out=JSONObject()
        for(k in listOf("color_space","color_primaries","color_transfer","color_range","chroma_location","pix_fmt"))
            out.put(k,v.optString(k,"unknown"))
        val hint=Profile982.hint(v?.optJSONObject("tags").toString()+" "+info?.allProperties?.optJSONObject("format")?.optJSONObject("tags").toString())
        out.put("profileHint",hint)
        out.put("identified",Profile982.identify(out.optString("color_transfer"),out.optString("color_space"),out.optString("color_primaries"),out.optString("pix_fmt"),hint))
        return out
    }
    fun text(t:JSONObject):String{
        fun v(name:String)=t.optString(name,"unknown")
        val warning=when{
            v("color_transfer")=="arib-std-b67"&&(v("color_space")!="bt2020nc"||v("color_primaries")!="bt2020")->"HLG matrix or primaries unconfirmed"
            v("color_range") !in listOf("pc","tv")->"Confirm range before grading"
            v("color_transfer") in listOf("unknown","unspecified","")->"Confirm input curve manually"
            else->"Check the declared profile against the original"
        }
        return "Matrix "+v("color_space")+"   ·   chroma "+v("chroma_location")+"\n"+v("pix_fmt")+"   /   "+v("color_transfer")+"   /   "+v("color_range")+"\n"+warning
    }
    data class Check(val raw:Frame942,val mapped:Frame942?,val detail:String,val values:IntArray)
    fun inspect(c:Context,u:Uri,peak:Int=1000,second:Double=0.0):Check{
        val t=tags(c,u)
        val format=t.optString("pix_fmt")
        val bits=when(format){
            "yuv420p10le","yuv422p10le","yuv444p10le"->10
            "yuv420p","yuvj420p","yuv422p","yuv444p"->8
            else->error("Source analysis requires 8 or 10 bit planar YUV")
        }
        val limited=when(t.optString("color_range")){
            "tv"->true
            "pc"->false
            else->error("Unspecified range. Check the file report before grading.")
        }
        val matrix=t.optString("color_space")
        val hlg=t.optString("color_transfer")=="arib-std-b67"&&matrix=="bt2020nc"&&
            t.optString("color_primaries")=="bt2020"&&bits==10
        val kr=when(matrix){"bt2020nc"->.2627;"bt709"->.2126;"smpte170m","bt470bg"->.299;else->error("Unsupported or missing YUV matrix")}
        val kb=when(matrix){"bt2020nc"->.0593;"bt709"->.0722;else->.114}
        val f=File.createTempFile("scope942-",".raw",c.cacheDir)
        try{
            val ff=FFmpegKit.executeWithArguments(arrayOf("-v","error","-nostdin","-threads","2","-noautorotate","-ss",String.format(java.util.Locale.US,"%.3f",second.coerceAtLeast(0.0)),"-i",input(c,u),
                "-map","0:v:0","-frames:v","1","-pix_fmt",format,"-threads","1","-f","rawvideo","-y",f.path))
            require(ReturnCode.isSuccess(ff.returnCode)&&f.length()>0){"Decoder could not inspect this clip"}
            val ex=android.media.MediaExtractor()
            val track=try{
                ex.setDataSource(c,u,null)
                (0 until ex.trackCount).map{ex.getTrackFormat(it)}.first{it.getString("mime")?.startsWith("video/")==true}
            }finally{ex.release()}
            val width=track.getInteger("width");val height=track.getInteger("height")
            require(width in 4..8192&&height in 4..8192)
            val n=width*height;val sx=if(format.contains("444"))1 else 2
            val sy=if(format.contains("420"))2 else 1
            val wc=(width+sx-1)/sx
            val cn=wc*((height+sy-1)/sy)
            require(f.length()==(n+cn*2)*(if(bits==10)2L else 1L)){"Frame layout differs from declared size"}
            val buf=java.io.RandomAccessFile(f,"r").use{it.channel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY,0,f.length()).order(ByteOrder.LITTLE_ENDIAN)}
            fun read(i:Int)=if(bits==10)buf.getShort(2*i).toInt() and 1023 else buf.get(i).toInt() and 255
            val w=min(160,width);val h=(w*height/width).coerceIn(2,160)
            val pixels=IntArray(w*h);val values=IntArray(w*h)
            val mapped=if(hlg)IntArray(w*h)else null
            val yy=FloatArray(w*h)
            val neutral=1 shl (bits-1)
            val range=if(limited)224.0*(1 shl (bits-8)) else 2.0*neutral-1
            val codes=BooleanArray(1 shl bits)
            var low=0;var high=0
            val highlights=Highlights952()
            for(i in pixels.indices){
                val x=(i%w)*width/w;val row=(i/w)*height/h;val chroma=n+(row/sy)*wc+x/sx
                val code=read(row*width+x);values[i]=code;codes[code]=true
                val y=Prism942.code(code.toDouble(),limited,bits)
                yy[i]=y.toFloat();if(y<=0)low++;if(y>=1)high++
                val r=y+2*(1-kr)*(read(chroma+cn)-neutral)/range
                val b=y+2*(1-kb)*(read(chroma)-neutral)/range
                val g=(y-kr*r-kb*b)/(1-kr-kb)
                highlights.feed(r,g,b)
                pixels[i]=Prism942.rgb(r,g,b,0,100,0)
                if(mapped!=null)mapped[i]=Prism942.rgb(r,g,b,0,100,0,true,peak)
            }
            val grey=when{hlg->.38f;t.optString("color_transfer")=="bt709"->.409f;else->0f}
            val source=Frame942(pixels,w,h,"Source Y′ · $bits bit",yy,limited,bits,grey)
            val dist=codes.count{it}
            val desc=text(t)+"\nSampled Y′ codes "+values.minOrNull()+"–"+values.maxOrNull()+"  ·  $dist distinct\nAt or outside black / white   $low / $high"+
                if(hlg)"\nHLG · 75% reference white · $peak nit model" else ""
            return Check(source,mapped?.let{Frame942(it,w,h,"HLG → SDR")},desc+"\n"+highlights.report(),values)
        }finally{f.delete()}
    }
    fun rescue(c:Context,src:File):File{
        require(src.length()>0&&src.parentFile!!.usableSpace>src.length()+256000000)
        // Never overwrite evidence or inherit a pass from the original.
        val now=System.currentTimeMillis()
        val dest=File(src.parentFile,"DU_"+now+"_recovered.mp4")
        val tmp=File.createTempFile("restore-", ".partial",src.parentFile)
        try{
            for(videoOnly in listOf(false,true)){
                val flags=if(videoOnly)arrayOf("-fflags","+discardcorrupt+genpts") else emptyArray()
                val sound=if(videoOnly)arrayOf("-an") else arrayOf("-map","0:a?")
                val r=FFmpegKit.executeWithArguments(arrayOf("-v","error","-nostdin",*flags,"-err_detect","ignore_err","-i",src.path,
                    "-map","0:v:0",*sound,"-c","copy","-movflags","+faststart","-f","mp4","-y",tmp.path))
                if(!ReturnCode.isSuccess(r.returnCode)||tmp.length()==0L)continue
                val report=runCatching{CineMedia94.inspect(c,CineMedia94.uri(c,tmp),tmp.length())}.getOrNull()?:continue
                if(report.cadence.count<2||report.width<1||report.height<1)continue
                check(!dest.exists()&&!CineMedia94.meta(dest).exists()&&tmp.renameTo(dest))
                val info=Safety9712.asCopy(CineMedia94.data(src),src.name,now)
                info.put("silentFallback9712",videoOnly)
                CineMedia94.write(dest,info)
                CineMedia94.review(c,dest)
                return dest
            }
            error("No readable video")
        }finally{tmp.delete()}
    }
}
