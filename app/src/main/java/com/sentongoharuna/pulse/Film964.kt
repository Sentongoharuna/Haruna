package com.sentongoharuna.pulse

import kotlin.math.*
import java.io.File

/** Session-only output choices never travel with a saved colour recipe. */
internal data class Review964(val kind:Int=0,val start:Double=0.0,val length:Double=0.0,val mute:Boolean=false,val wipe:Int=50){
    init{require(kind in 0..5 && start>=0 && length>=0 && wipe in 0..100)}
    val trio get()=kind==1||kind==2
    val comparison get()=trio||kind==3
    val frame get()=kind==5
    companion object{
        val names=listOf("Grade","Three rows","Three columns","Split screen","720p proxy","16-bit still")
    }
}

internal class Revisions964 {
    private val history=mutableListOf<String>()
    private var index=-1
    fun push(value:String){
        if(history.getOrNull(index)==value)return
        while(history.lastIndex>index)history.removeAt(history.lastIndex)
        history.add(value)
        if(history.size>25)history.removeAt(0)
        index=history.lastIndex
    }
    fun move(n:Int):String?{
        val next=history.getOrNull(index+n)?:return null
        index+=n
        return next
    }
    val previous get()=index.coerceAtLeast(0)
    val ahead get()=history.lastIndex-index
}

internal object Film964 {
    val keys=listOf("Silver retention","Cross process","Black fade","Diffusion","Streak","Streak gate")
    fun chemistry(f:Layer943,v:DoubleArray){
        val y=.2126*v[0]+.7152*v[1]+.0722*v[2]
        val silver=f["Silver retention"]*.01
        val cross=f["Cross process"]*.01
        val fog=f["Black fade"]*.0018
        val contrast=if(y<.5)2*y*y else 1-2*(1-y)*(1-y)
        for(i in 0..2){
            val x=v[i]
            val s=x+silver*(.62*(y-x)+.8*(contrast-y))
            val tint=when(i){0->.22*(2*x-1);1->.12*(1-x);else->.15-.38*x}
            v[i]=(s+tint*cross*(4*x*(1-x))+fog*(1-y)*(1-y)).coerceIn(0.0,1.0)
        }
    }
    fun finish(g:StringBuilder,f:Layer943,cube:(String,(DoubleArray)->Unit)->String){
        if(keys.take(3).any{f[it]!=0})g.append(",").append(cube("chem"){chemistry(f,it)})
        if(f["Diffusion"]>0){
            g.append(",split[dryD][wetD];[wetD]gblur=sigma=4:steps=2[softD];[softD][dryD]blend=all_mode=normal:all_opacity=${f["Diffusion"]*.006}")
        }
        if(f["Streak"]>0){
            val gate=f["Streak gate"]*.01
            val light=cube("streak"){
                val t=((.2126*it[0]+.7152*it[1]+.0722*it[2]-gate)/(1-gate)).coerceIn(0.0,1.0)
                it[0]=t*.36;it[1]=t*.7;it[2]=t
            }
            g.append(",split[baseF][lightsF];[lightsF]$light,gblur=sigma=48:sigmaV=0.65:steps=2[lineF];[baseF][lineF]").append(Optics963.screen(f["Streak"]))
        }
    }
    fun mapping99(recipe:Recipe943):(DoubleArray)->Unit{
        val layers=recipe.layers.filter{it.on}
        require(layers.none{it["Parallel"]!=0||it["Blend984"]!=0||it["Effect984"]!=0||it["Shape"]!=0||it["Animate"]!=0||it.p.keys.any{k->k.startsWith("mix.")}}){"Bypass local masks, animation, effects and branch mixers before exporting a single colour LUT."}
        val tables=layers.map{Paint943.Table(it) to (it["Mix"]*.01)}
        val f=recipe.finish
        return {v->
            for((table,weight) in tables){
                val r=v[0];val g=v[1];val b=v[2]
                table.map(v)
                v[0]=r+weight*(v[0]-r);v[1]=g+weight*(v[1]-g);v[2]=b+weight*(v[2]-b)
            }
            if(f.on)chemistry(f,v)
        }
    }
    fun creative(file:File,recipe:Recipe943,size:Int){
        Paint943.write(file,size,mapping99(recipe))
        // Mark a creative cube so it cannot accidentally be used as a technical Log conversion.
        val tmp=File(file.parentFile,file.name+".title")
        try{
            tmp.outputStream().use{out->
                out.write("TITLE \"DU Camera creative Rec709 to Rec709\"\n".toByteArray())
                file.inputStream().use{it.copyTo(out)}
            }
            check(tmp.renameTo(file))
        }finally{tmp.delete()}
    }
    fun recommendations(pixels:IntArray):Pair<String,List<Int>>{
        require(pixels.isNotEmpty())
        var shadows=0;var bright=0;var warm=0;var green=0
        for(p in pixels){
            val r=p.ushr(16) and 255;val g=p.ushr(8) and 255;val b=p and 255
            val y=(54*r+183*g+19*b)/256
            if(y<50)shadows++
            if(y>220)bright++
            if(r>g+14&&r>b+25)warm++
            if(g>r+10&&g>b+12)green++
        }
        val n=pixels.size
        val (why,ids)=when{
            shadows>n*.55->"Deep shadows" to listOf(6,16,24)
            bright>n*.23->"Bright highlights" to listOf(10,19,26)
            green>n*.28->"Green dominant" to listOf(3,21,5)
            warm>n*.23->"Warm scene" to listOf(7,8,4)
            else->"Balanced light" to listOf(3,0,24)
        }
        return why to ids.map{it+Film961.FIRST}
    }
    fun capture(file:String,sensor:String,seconds:Double,gaps:Int,stalled:Boolean):String=when{
        stalled||gaps>0->"Unconfirmed · inspect dropped frames or recorder stalls"
        seconds<11->"Short take · record at least 11 seconds at a fixed rate"
        file.isBlank()->"No fixed file-rate test · select a fixed capture rate"
        file!="Requested rate measured"->"File · $file"
        sensor.isBlank()->"File rate measured · camera callbacks unavailable"
        sensor.substringBefore("  ·")!=file->"File measured · check camera callback timing"
        else->"Requested rate measured in both streams for this take"
    }
    fun rate(text:String):Double{
        val parts=text.split('/')
        val den=parts.getOrNull(1)?.toDoubleOrNull()?:1.0
        return if(den>0)(parts.first().toDoubleOrNull()?:0.0)/den else 0.0
    }
    fun timing(text:String,choice:Int):String{
        val measured=rate(text)
        if(measured<=0)return "File rate unavailable"
        if(choice==0)return "Source timing · file average $text fps"
        val target=rate(Optics963.rates[choice])
        return (if(abs(measured-target)<.005)"Rate matches" else "Check rounding")+" · $text fps"
    }
}
