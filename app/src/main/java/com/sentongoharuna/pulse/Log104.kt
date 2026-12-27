package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.*
import java.io.File
import kotlin.math.*

/** Scene-relative software Log from HLG only. No claim of native sensor Log. */
internal object Log104{
    fun filter(full:Boolean,halfStops:Int):String{
        require(halfStops in -4..4)
        val x="(val/maxval)"
        val scene="((pow(1025,$x)-1)*${Prism942.hlg(.75)*2.0.pow(halfStops*.5)/64})"
        // Smoothly compress the top of positive EV adjustments. At zero the inverse is neutral.
        val t=if(halfStops<=0)scene else "if(lt($scene,0.62),$scene,1-0.38*exp((0.62-$scene)/0.38))"
        val curve="maxval*if(lte($t,1/12),sqrt(3*$t),0.17883277*log(max(0.000001,12*$t-0.28466892))+0.55991073)"
        return Prism942.labFilter(full)+",format=gbrp16le,lutrgb=r='$curve':g='$curve':b='$curve',"+
            "scale=out_color_matrix=bt2020:out_range=tv,format=yuv422p10le,setparams=color_primaries=bt2020:color_trc=arib-std-b67:colorspace=bt2020nc:range=tv"
    }
    fun encode(src:File,temp:File,halfStops:Int){
        fun info(f:File)=requireNotNull(FFprobeKit.getMediaInformation(f.path).mediaInformation)
        val source=info(src)
        val tags=source.streams.first{it.type=="video"}.allProperties
        require(tags.getString("pix_fmt")=="yuv420p10le"&&tags.getString("color_transfer")=="arib-std-b67"&&
            tags.getString("color_primaries")=="bt2020"&&tags.getString("color_space")=="bt2020nc"&&tags.getString("color_range") in setOf("pc","tv"))
        val cmd=arrayOf("-nostdin","-v","error","-y","-threads","2","-filter_threads","2","-i",src.path,
            "-map","0:v:0","-map","0:a?","-vf",filter(tags.getString("color_range")=="pc",halfStops),
            "-c:v","prores_ks","-profile:v","3","-threads","2","-pix_fmt","yuv422p10le","-color_range","tv",
            "-color_primaries","bt2020","-color_trc","arib-std-b67","-colorspace","bt2020nc","-movflags","+write_colr",
            "-metadata","title=DU Lab v1 to HLG / EV ${halfStops*.5}","-c:a","copy","-fps_mode","passthrough",temp.path)
        check(ReturnCode.isSuccess(FFmpegKit.executeWithArguments(cmd).returnCode))
        val media=info(temp)
        val out=media.streams.first{it.type=="video"}.allProperties
        check(out.getString("pix_fmt")=="yuv422p10le"&&out.getString("codec_name")=="prores")
        check(listOf("color_space","color_transfer","color_primaries").all{out.getString(it)==tags.getString(it)})
        check(listOf("width","height").map{out.getInt(it)}.sorted()==listOf("width","height").map{tags.getInt(it)}.sorted())
        check(source.streams.count{it.type=="audio"}==media.streams.count{it.type=="audio"})
        check(abs(media.duration.toDouble()-source.duration.toDouble())<.35)
    }
    fun develop(context:Context,src:File,uri:Uri,halfStops:Int){
        val j=CineMedia94.data(src)
        require(j.optBoolean("verifiedHlg")&&j.optLong("sizeBytes")==src.length())
        val tmp=File.createTempFile("DU-Log104-",".mov",context.cacheDir)
        try{
            val estimate=j.optDouble("durationSec",0.0)*j.optInt("fileWidth")*j.optInt("fileHeight")*j.optDouble("fileFps",30.0)*.55
            require(tmp.usableSpace>estimate+Engine971.reserve)
            encode(src,tmp,halfStops)
            requireNotNull(context.contentResolver.openOutputStream(uri,"w")).use{dst->
                tmp.inputStream().use{check(it.copyTo(dst,262144)==tmp.length())}
            }
        }finally{tmp.delete()}
    }
}
