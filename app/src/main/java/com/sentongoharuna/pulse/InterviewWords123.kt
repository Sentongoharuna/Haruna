package com.sentongoharuna.pulse

import java.nio.ByteBuffer

/** Stream PCM in bounded blocks. The resampling phase survives decoder buffer boundaries. */
internal class Mono123(private val rate:Int,private val channels:Int){
    init{require(rate in 8000..384000 && channels in 1..32)}
    private var phase=0
    private var sum=0.0
    fun convert(pcm:ByteBuffer,bytes:Int):ByteArray{
        require(bytes==2 || bytes==4)
        val frames=pcm.remaining()/(bytes*channels)
        val out=ByteArray(((frames*16000L+phase)/rate).toInt()*2)
        var cursor=0
        repeat(frames){
            var mono=0.0
            repeat(channels){
                mono+=if(bytes==2)pcm.short.toDouble() else pcm.float.coerceIn(-1f,1f)*32767.0
            }
            var left=16000
            while(left>0){
                val n=minOf(rate-phase,left)
                sum+=mono*n
                phase+=n;left-=n
                if(phase==rate){
                    val value=(sum/rate/channels).toInt().coerceIn(-32768,32767)
                    out[cursor++]=value.toByte();out[cursor++]=(value shr 8).toByte()
                    phase=0;sum=0.0
                }
            }
        }
        return out
    }
}

internal data class Word123(val start:Long,val end:Long,val text:String,val uncertain:Boolean=false,val voice:String="")
internal class Script123(val words:List<Word123>){
    val lines:List<Cut121> = buildList{
        val group=mutableListOf<Word123>()
        var chars=0
        fun flush(){
            if(group.isEmpty())return
            add(Cut121(start=group.first().start,end=group.last().end,answer=group.joinToString(" "){it.text},
                speaker=group.first().voice,timing=group.map{Word123(it.start,it.end,it.text)},
                tags=if(group.any{it.uncertain})"Automatic • Check words" else "Automatic"))
            group.clear();chars=0
        }
        for(w in words){
            if(group.isNotEmpty() && (w.voice!=group.last().voice || w.start-group.last().end>=650 || w.end-group.first().start>5500 ||
                    chars+w.text.length>68 || group.size>=14))flush()
            group.add(w);chars+=w.text.length+1
        }
        flush()
    }
    fun fill(book:Book121):Book121{
        if(book.cuts.isEmpty())return book.copy(cuts=lines)
        return book.copy(cuts=book.cuts.map{cut->
            if(cut.answer.isNotBlank() && cut.speaker.isNotBlank())return@map cut
            val index=words.binarySearchBy(cut.start){(it.start+it.end)/2}.let{if(it<0)-it-1 else it}
            val matched=words.asSequence().drop(index).takeWhile{(it.start+it.end)/2<cut.end}.toList()
            if(matched.isEmpty())return@map cut
            val label=cut.speaker.ifBlank{matched.map{it.voice}.distinct().singleOrNull().orEmpty()}
            if(cut.answer.isNotBlank())return@map cut.copy(speaker=label)
            cut.copy(speaker=label,timing=matched.map{Word123(it.start,it.end,it.text)},answer=matched.joinToString(" "){it.text},
                tags=listOf(cut.tags,if(matched.any{it.uncertain})"Automatic • Check words" else "Automatic")
                    .filter{it.isNotBlank()}.joinToString("  ·  "))
        })
    }
}
