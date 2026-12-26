package com.sentongoharuna.pulse

import android.content.Context
import android.media.*
import android.net.Uri
import android.provider.DocumentsContract
import java.io.*
import java.nio.ByteBuffer
import java.util.Locale

internal object Files98 {
    fun test(c:Context,tree:String?):String{
        val dir=Vault98.dir(c)
        require(dir.usableSpace>650_000_000L){"Allow 650 MB free"}
        val f=File.createTempFile("speed",".tmp",dir)
        var doc:Uri?=null
        val cr=c.contentResolver
        try{
            val data=ByteArray(1024*1024).also{java.util.Random().nextBytes(it)}
            val output=if(tree==null)FileOutputStream(f) else{
                val root=Uri.parse(tree)
                val parent=DocumentsContract.buildDocumentUriUsingTree(root,DocumentsContract.getTreeDocumentId(root))
                doc=checkNotNull(DocumentsContract.createDocument(cr,parent,"application/octet-stream",f.name))
                android.os.ParcelFileDescriptor.AutoCloseOutputStream(checkNotNull(cr.openFileDescriptor(doc,"w")))
            }
            val speeds=DoubleArray(6)
            output.use{
                for(i in speeds.indices){
                    val start=System.nanoTime()
                    repeat(16){output.write(data)}
                    output.fd.sync()
                    speeds[i]=16*1048576.0*8000/(System.nanoTime()-start).coerceAtLeast(1)
                }
            }
            val safe=speeds.minOrNull()!!*.6
            return String.format(Locale.US,"%s   ·   96 MiB   ·   slowest %.1f Mb/s\n60%% budget   %.1f Mb/s   ·   %s",
                if(tree==null)"Internal" else "Selected folder",safe/.6,safe,
                listOf(12,25,50,100,150,200,400).lastOrNull{it<safe}?.let{"try ≤ $it Mb/s"}?:"use a faster drive")
        }finally{
            f.delete()
            doc?.let{runCatching{DocumentsContract.deleteDocument(cr,it)}}
        }
    }
    /** Reassemble only closed parts of one session. Never alter the originals. */
    fun join(c:Context,parts:List<File>):File{
        val dir=Vault98.dir(c)
        check(parts.isNotEmpty()&&parts.sumOf{it.length()}+512000000L<dir.usableSpace){"Insufficient space"}
        val target=File(dir,"Rebuilt_${System.currentTimeMillis()}.mp4")
        val work=File(dir,target.name+".part")
        val mux=MediaMuxer(work.path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var next=0L
        val track=mutableMapOf<String,Int>()
        val previous=mutableMapOf<String,Long>()
        // Adjacent parts can have different track end times. Preserve each
        // opening keyframe's position rather than accumulating audio overhang.
        val ordered=parts.sortedBy{it.name}
        val offsets=ordered.map{it.nameWithoutExtension.substringAfterLast("_t","").toLongOrNull()}
        val contiguous=ordered.map{it.name.substringAfterLast("_part").substringBefore("_t").toIntOrNull()}
            .zipWithNext().all{(a,b)->a!=null && b==a+1}
        val clock=contiguous && offsets.all{it!=null} && offsets.filterNotNull().zipWithNext().all{(a,b)->b>a}
        val buffer=ByteBuffer.allocateDirect(8*1024*1024)
        try{
            for((index,f) in ordered.withIndex()){
                if(clock)next=checkNotNull(offsets[index])-checkNotNull(offsets[0])
                val ex=MediaExtractor()
                try{
                    ex.setDataSource(f.path)
                    val formats=(0 until ex.trackCount).map{ex.getTrackFormat(it)}
                    val keys=formats.map{it.getString(MediaFormat.KEY_MIME)!!}
                    check(keys.any{it.startsWith("video/")})
                    if(index==0){
                        val meta=MediaMetadataRetriever()
                        try{meta.setDataSource(f.path);mux.setOrientationHint(meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()?:0)}
                        finally{meta.release()}
                        keys.forEachIndexed{i,key->track[key]=mux.addTrack(formats[i])}
                        mux.start()
                    }
                    check(keys.toSet()==track.keys)
                    keys.indices.forEach{ex.selectTrack(it)}
                    val origin=ex.sampleTime
                    var last=0L
                    while(ex.sampleTrackIndex>=0){
                        buffer.clear()
                        val size=ex.readSampleData(buffer,0)
                        check(size in 1..buffer.capacity())
                        val pts=ex.sampleTime-origin
                        val flags=ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC
                        val key=keys[ex.sampleTrackIndex]
                        val timestamp=maxOf(next+pts,(previous[key]?:-1L)+1L)
                        mux.writeSampleData(track.getValue(key),buffer,MediaCodec.BufferInfo().apply{set(0,size,timestamp,flags)})
                        previous[key]=timestamp
                        last=maxOf(last,pts)
                        if(!ex.advance())break
                    }
                    next+=maxOf(last+1,formats.maxOf{if(it.containsKey(MediaFormat.KEY_DURATION))it.getLong(MediaFormat.KEY_DURATION) else 0L})
                }finally{ex.release()}
            }
            mux.stop()
        }finally{mux.release()}
        check(TakeCheck28.inspect(c,Uri.fromFile(work)).count>0)
        check(work.renameTo(target))
        return target
    }
}
