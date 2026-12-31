package com.sentongoharuna.pulse

import java.io.*
import java.util.UUID

/** Private snapshots, only when the user chooses to keep working later. */
internal data class ScanDraft108(val edits:List<Correction108>,val selected:Int,
    val tones:Map<Int,PageTone108>,val clean:Map<Int,Boolean>,val text:String?){
    fun store(root:File,raw:File,angles:Map<Int,File>):File{
        val dir=File(root,UUID.randomUUID().toString())
        check(dir.mkdirs())
        fun copy(src:File,dst:String){
            src.inputStream().use{input->File(dir,dst).outputStream().use{copyScan108(input,it,::scannerReady108)}}
        }
        try{
            copy(raw,"source")
            angles.forEach{(i,f)->copy(f,"angle$i")}
            text?.let{File(dir,"text").writeText(it)}
            val pending=File(dir,"pending")
            DataOutputStream(pending.outputStream().buffered()).use{out->
                out.writeInt(1);out.writeInt(selected);out.writeInt(edits.size)
                edits.forEachIndexed{i,e->
                    out.writeUTF(e.kind);out.writeInt(e.angle)
                    out.writeInt(e.page.tone)
                    for(n in listOf(e.page.area,e.page.curvature,e.skew,e.bend,e.fold,e.lens,e.ratio))out.writeFloat(n)
                    for(pt in e.page.q+e.mesh){out.writeFloat(pt.x);out.writeFloat(pt.y)}
                    out.writeBoolean(clean.getValue(i));out.writeUTF(tones[i]?.encode().orEmpty())
                }
            }
            scannerReady108()
            check(pending.renameTo(File(dir,"ready")))
            return dir
        }catch(t:Throwable){dir.deleteRecursively();throw t}
    }
    companion object{
        fun read(dir:File):ScanDraft108{
            return DataInputStream(File(dir,"ready").inputStream().buffered()).use{input->
                require(input.readInt()==1)
                val selected=input.readInt()
                val n=input.readInt()
                require(n in 1..100 && selected in 0 until n)
                val clean=mutableMapOf<Int,Boolean>()
                val tones=mutableMapOf<Int,PageTone108>()
                val edits=List(n){i->
                    val label=input.readUTF();val angle=input.readInt();val tone=input.readInt()
                    val f=List(7){input.readFloat()}
                    fun points(count:Int)=List(count){Sheet108.Pt(input.readFloat(),input.readFloat())}
                    val page=Sheet108.Paper(points(4),f[0],tone,f[1])
                    val mesh=points(5)
                    clean[i]=input.readBoolean()
                    input.readUTF().takeIf{it.isNotEmpty()}?.let{tones[i]=PageTone108.decode(it)}
                    Correction108(page,angle,f[2],f[3],f[4],f[5],f[6],mesh,label)
                }
                ScanDraft108(edits,selected,tones,clean,File(dir,"text").takeIf{it.isFile}?.readText())
            }
        }
    }
}
