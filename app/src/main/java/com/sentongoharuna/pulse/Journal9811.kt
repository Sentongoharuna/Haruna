package com.sentongoharuna.pulse

import android.content.Context
import android.media.*
import android.net.Uri
import java.io.*
import java.nio.ByteBuffer
import java.util.zip.CRC32

/** Private, optional rescue stream. Each record carries its own length and
 * checksum. A truncated last record must not hide earlier complete samples. */
internal object Journal9811 {
    private const val MAX=16*1024*1024
    private val fields=listOf("width","height","channel-count","sample-rate","aac-profile",
        "color-range","color-standard","color-transfer","profile","level")
    private fun crc(p:Packet98):Int{
        val c=CRC32()
        c.update(ByteBuffer.allocate(16).putInt(p.track).putLong(p.time).putInt(p.flags).array())
        c.update(p.bytes)
        return c.value.toInt()
    }
    fun put(d:DataOutputStream,p:Packet98){
        require(p.bytes.size in 1..MAX)
        d.writeInt(p.bytes.size);d.writeInt(p.track);d.writeLong(p.time);d.writeInt(p.flags)
        d.writeInt(crc(p));d.write(p.bytes)
    }
    fun read(d:DataInputStream):Packet98?{
        try{
            val n=d.readInt()
            if(n !in 1..MAX)return null
            val id=d.readInt();val pts=d.readLong();val flags=d.readInt();val sum=d.readInt()
            val b=ByteArray(n);d.readFully(b)
            val p=Packet98(id,pts,flags,b,flags and 1!=0)
            return p.takeIf{crc(it)==sum}
        }catch(e:EOFException){return null}
    }
    class Writer(val f:File,formats:Map<Int,MediaFormat>,rotation:Int){
        private val out:DataOutputStream
        init{
            check(f.createNewFile());Vault98.writing.add(f)
            try{
                out=DataOutputStream(f.outputStream().buffered(65536))
                try{
                    out.writeUTF("DU98J1");out.writeInt(rotation);out.writeInt(formats.size)
                    for((id,m) in formats){
                        out.writeInt(id);out.writeUTF(checkNotNull(m.getString("mime")))
                        fields.forEach{out.writeInt(runCatching{m.getInteger(it)}.getOrDefault(-1))}
                        for(i in 0..3){
                            val b=m.getByteBuffer("csd-$i")?.duplicate()
                            b?.rewind()
                            val data=ByteArray(b?.remaining()?:0)
                            b?.get(data);out.writeInt(data.size);out.write(data)
                        }
                    }
                    out.flush()
                }catch(e:Exception){out.close();throw e}
            }catch(e:Exception){Vault98.writing.remove(f);throw e}
        }
        fun add(p:Packet98){put(out,p);if(p.key)out.flush()}
        fun close(sealed:Boolean){
            try{out.close();if(sealed)f.delete()}finally{Vault98.writing.remove(f)}
        }
    }
    fun recover(c:Context,f:File):String{
        val dir=Vault98.dir(c)
        require(f.parentFile==dir && f.extension=="duj" && f !in Vault98.writing)
        require(dir.usableSpace>f.length()+256000000){"Free space for a recovered copy"}
        val temp=File.createTempFile("Rescue_",".partial",dir)
        try{
            DataInputStream(f.inputStream().buffered(65536)).use{d->
                check(d.readUTF()=="DU98J1")
                val rotation=d.readInt()
                val count=d.readInt();require(count in 1..2)
                val formats=mutableMapOf<Int,MediaFormat>()
                var video=-1
                repeat(count){
                    val id=d.readInt();val mime=d.readUTF()
                    val m=MediaFormat();m.setString("mime",mime)
                    if(mime.startsWith("video/"))video=id
                    for(key in fields){val value=d.readInt();if(value>=0)m.setInteger(key,value)}
                    for(i in 0..3){
                        val n=d.readInt();require(n in 0..1048576)
                        if(n>0)m.setByteBuffer("csd-$i",ByteBuffer.wrap(ByteArray(n).also{d.readFully(it)}))
                    }
                    formats[id]=m
                }
                require(video>=0)
                val mux=MediaMuxer(temp.path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                try{
                    mux.setOrientationHint(rotation)
                    val ids=formats.mapValues{mux.addTrack(it.value)}
                    mux.start()
                    var base:Long?=null
                    while(true){
                        val p=read(d)?:break
                        if(p.track !in ids)break
                        if(base==null && p.track==video && p.key)base=p.time
                        val origin=base?:continue
                        if(p.time>=origin)mux.writeSampleData(ids.getValue(p.track),ByteBuffer.wrap(p.bytes),p.meta(origin))
                    }
                    mux.stop()
                }finally{runCatching{mux.release()}}
            }
            val check=TakeCheck28.inspect(c,Uri.fromFile(temp))
            require(check.count>1){"No complete video sequence recovered"}
            val target=File(dir,temp.nameWithoutExtension+".mp4")
            check(!target.exists()&&temp.renameTo(target))
            return "Recovered ${check.count} video samples to ${target.name}. Check playback and sound. The original journal is unchanged."
        }finally{temp.delete()}
    }
}
