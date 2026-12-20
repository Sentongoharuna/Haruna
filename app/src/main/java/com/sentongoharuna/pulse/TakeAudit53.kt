package com.sentongoharuna.pulse

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlin.math.*

internal object TakeAudit53 {
    fun pace(c:Context,out:java.io.File){
        val space=out.parentFile?.usableSpace ?:0L
        if(space in 1L..16777216L)throw java.io.IOException("Low storage · keep clean recording and retry")
        val info=android.app.ActivityManager.MemoryInfo()
        c.getSystemService(android.app.ActivityManager::class.java)?.getMemoryInfo(info)
        val hot=android.os.Build.VERSION.SDK_INT>=29 &&
            (c.getSystemService(android.os.PowerManager::class.java)?.currentThermalStatus ?:0)>=3
        if(hot || info.lowMemory)Thread.sleep(if(hot)480 else 160)
    }
    fun checkSaved(c:Context,items:List<Uri>):String{
        require(items.distinct().size==items.size){"Duplicate video destination"}
        var master:TakeCheck28.Summary?=null
        return items.mapIndexed{i,u->
            val stats=TakeCheck28.inspect(c,u)
            val ref=master ?: stats.also{master=it}
            val rd=MediaMetadataRetriever()
            var dimensions54=""
            val edge=try{
                rd.setDataSource(c,u)
                val w=rd.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                val h=rd.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                dimensions54=(w?:"—")+" × "+(h?:"—")+"    "+(rd.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.let{it+" ms"}?:"Duration unavailable")
                listOf(0L,stats.span/2,max(0L,stats.span-90000L)).map{pts->
                    val b=requireNotNull(rd.readRecognitionFrame(pts,420)){"Cannot decode saved video "+(i+1)}
                    try{
                        val y=IntArray(b.width*b.height)
                        b.getPixels(y,0,b.width,0,0,b.width,b.height)
                        for(k in y.indices)y[k]=(y[k] shr 8) and 255
                        Studio41.sharp42(y,b.width,b.height)
                    }finally{b.recycle()}
                }
            }finally{rd.release()}
            val flags=mutableListOf<String>()
            if(stats.audioEnd==null)flags.add("No audio packets")
            if(stats.early)flags.add("Sound ends early")
            if((stats.audioStart ?:0)>160000L)flags.add("Late sound")
            if(stats.audioGap>125000L)flags.add("Audio gap "+stats.audioGap/1000+" ms")
            if(abs(stats.span-ref.span)>175000L)flags.add("Check duration")
            if(ref.audioEnd!=null && (stats.audioEnd==null || abs(stats.audioEnd-ref.audioEnd)>160000L))flags.add("Sound differs from original")
            if(stats.gaps>0)flags.add("Variable timing or skipped frames")
            val bits=c.contentResolver.openFileDescriptor(u,"r")?.use{it.statSize}
            val rate=if(bits!=null && bits>0 && stats.span>0)"    %.2f Mb/s".format(java.util.Locale.US,8.0*bits/stats.span)else ""
            listOf("Clean","Analysis","Review")[i]+rate+"\n"+dimensions54+
                "\nAudio   "+(stats.audioEnd?.let{((it-(stats.audioStart?:0))/1000).toString()+" ms"}?:"Unavailable")+"\n"+stats.display()+"\nEdge contrast at start, middle, end   "+edge.joinToString(" / ")+
                "\n"+flags.joinToString(" · ").ifBlank{"No packet timing warning"}
        }.joinToString("\n\n")
    }
}
