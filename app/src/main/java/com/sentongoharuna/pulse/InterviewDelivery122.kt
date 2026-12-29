package com.sentongoharuna.pulse

import java.io.*
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.*

internal data class Segment122(val title:String,val seconds:Int)

internal object InterviewPlan122{
    fun minutes(free:Long,mbps:Int,backup:Boolean):Long{
        require(mbps in 1..2000)
        return (free-1073741824L).coerceAtLeast(0)/(if(backup)2 else 1)/(125000L*mbps*60)
    }
    // An optional leading MM:SS is a rehearsal budget, never a recording limit.
    fun segments(text:String):List<Segment122>{
        val prefix=Regex("""^(\d{1,3}):([0-5]\d)\s+(.+)$""")
        return Prompts119.parse(text).map{line->
            val m=prefix.matchEntire(line)
            if(m==null) Segment122(line,60)
            else Segment122(m.groupValues[3].trim(),maxOf(1,m.groupValues[1].toInt()*60+m.groupValues[2].toInt()))
        }
    }
    fun rundown(list:List<Segment122>):String{
        var at=0L
        return list.joinToString("\n"){s->
            val label=clock27(at*1000).substringBefore('.')
            at+=s.seconds
            label+"     "+s.title
        }
    }
    fun script(list:List<Segment122>)=list.joinToString("\n"){it.title}
    fun budget(list:List<Segment122>)=list.sumOf{it.seconds.toLong()}*1000
}

internal object Delivery122{
    fun covered(rows:List<Cut121>):Long{
        var until=0L
        return rows.sortedBy{it.start}.sumOf{
            val extra=(it.end-maxOf(it.start,until)).coerceAtLeast(0)
            until=maxOf(until,it.end)
            extra
        }
    }
    fun speakers(rows:List<Cut121>)=rows.groupBy{it.speaker.ifBlank{"Unlabelled"}}.mapValues{covered(it.value)}.toList().sortedByDescending{it.second}
    fun issues(rows:List<Cut121>):List<Pair<Cut121,String>>{
        var until=0L
        return rows.sortedBy{it.start}.mapNotNull{c->
            val warnings=mutableListOf<String>()
            if(c.start<until)warnings+="Overlapping time"
            until=maxOf(until,c.end)
            if(c.length<500)warnings+="Under 0.5 s"
            if(c.answer.isBlank())warnings+="No caption"
            if(c.speaker.isBlank())warnings+="No speaker"
            if(c.answer.length*1000L>20*c.length)warnings+="Over 20 characters/s"
            if(warnings.isEmpty())null else c to warnings.joinToString("  ·  ")
        }
    }
    fun captions(rows:List<Cut121>):String{
        val clips=rows.filter{it.answer.isNotBlank()}.sortedBy{it.start}
        require(clips.isNotEmpty()){"No answers. Enter reviewed text in Edit & trim."}
        fun time(ms:Long)=Report121.stamp(ms).replace('.',',')
        var until=0L
        return clips.mapIndexed{i,c->
            require(c.start>=until){"Overlapping captions. Adjust in and out points."}
            until=c.end
            val caption=c.answer.replace(Regex("\\s+")," ").trim().replace("<","‹").replace(">","›")
            (i+1).toString()+"\r\n"+time(c.start)+" --> "+time(c.end)+"\r\n"+caption+"\r\n\r\n"
        }.joinToString("")
    }
    fun transcript(rows:List<Cut121>)=buildString{
        append("DU    /    INTERVIEW     •     SOURCE TIMES\n\n")
        rows.forEach{c->
            append(Report121.stamp(c.start)+"  —  "+Report121.stamp(c.end)+"\n")
            if(c.prompt.isNotBlank())append(c.prompt+"\n")
            append(c.speaker.ifBlank{"Speaker"}+"   /   "+c.answer.ifBlank{"[No reviewed text]"}+"\n\n")
        }
    }
    fun digest(input:InputStream,check:()->Unit={}):String{
        val hash=MessageDigest.getInstance("SHA-256")
        val buffer=ByteArray(128*1024)
        while(true){
            check()
            val n=input.read(buffer)
            if(n<0)break
            hash.update(buffer,0,n)
        }
        return hash.digest().joinToString(""){String.format(Locale.US,"%02x",it.toInt() and 255)}
    }
    fun bundle(out:File,pdf:File,rows:List<Cut121>,words:Boolean,notes:Boolean,checkpoint:()->Unit={}){
        val sums=linkedMapOf<String,String>()
        ZipOutputStream(out.outputStream().buffered()).use{zip->
            fun entry(name:String,bytes:ByteArray){
                checkpoint()
                zip.putNextEntry(ZipEntry(name));zip.write(bytes);zip.closeEntry()
                sums[name]=digest(bytes.inputStream(),checkpoint)
            }
            entry("Review.pdf",pdf.readBytes())
            entry("Edits.csv",Report121.csv(rows,words,notes).toByteArray())
            if(words)entry("Transcript.txt",transcript(rows).toByteArray())
            val manifest=sums.entries.joinToString("\n",postfix="\n"){it.value+"  "+it.key}
            entry("SHA256SUMS.txt",manifest.toByteArray())
        }
        ZipFile(out).use{zip->
            check(zip.size()==sums.size)
            sums.forEach{(name,sha)->
                zip.getInputStream(requireNotNull(zip.getEntry(name))).use{check(digest(it,checkpoint)==sha)}
            }
        }
    }
}
