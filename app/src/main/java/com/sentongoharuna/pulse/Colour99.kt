package com.sentongoharuna.pulse

import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.util.concurrent.TimeUnit
import kotlin.math.*

internal object Colour99 {
    fun command(text:String,previous:Colour986.Plan?):Colour986.Plan?{
        val q=text.trim().lowercase().trimEnd('.')
        if(q in listOf("less","half","half as much","stronger","more","a bit more","reverse","opposite")){
            val p=previous?:return null
            val gain=when(q){"reverse","opposite"->-1.0;"more","a bit more","stronger"->1.5;else->.5}
            fun scale(v:Int)=(v*gain).roundToInt().coerceIn(-100,100)
            val n=Layer943("Refined request")
            for(k in Colour986.keys)if(k in p.base.p)n[k]=scale(p.base[k])
            if(n.p.isEmpty()&&p.subject==null&&p.background==null)return null
            return Colour986.Plan(n,p.background?.let{scale(it)},p.subject?.let{scale(it)})
        }
        if(Regex("""\b(not|don't|never|without|avoid)\b""").containsMatchIn(q))return null
        val stops=Regex("""([+-]?\d+(?:\.\d+)?)\s*(?:ev|stops?)\b""").find(q)
        val p=Colour986.parse(q.replace("cool down","cool").replace("warm up","warm")
            .replace("take the yellow out","cooler").replace("more saturated","vibrant")
            .replace("skin tones natural","face neutral"))
        if(stops==null)return p
        val n=p?:Colour986.Plan(Layer943("Exposure request"),null,null)
        val v=stops.groupValues[1].toDoubleOrNull()?.takeIf{it.isFinite()&&abs(it)<=2}?:return null
        n.base["Exposure"]=(100*(if(Regex("""\b(lower|reduce|down|darker)\b""").containsMatchIn(q))-abs(v)else v)).roundToInt()
        return n
    }
    fun model(reply:String):Colour986.Plan?{
        val line=reply.substringAfter('\n',"").trim()
        if(!line.matches(Regex("""-?\d{1,3}(,\s*-?\d{1,3}){6}""")))return null
        val values=line.split(",").map{it.trim().toInt()}
        if(values.all{it==0}||values.any{it !in -100..100})return null
        val l=Layer943("On-device request")
        Colour986.keys.forEachIndexed{i,key->if(values[i]!=0)l[key]=values[i]}
        return Colour986.Plan(l,values[5].takeIf{it!=0},values[6].takeIf{it!=0})
    }
    fun scene(labels:List<String>,faces:Int,fallback:Int):Int{
        val tokens=labels.joinToString(" ").lowercase()
        return when{
            Regex("wedding|bride|groom|ceremony").containsMatchIn(tokens)->1
            Regex("concert|stage|music|guitar|performance").containsMatchIn(tokens)->3
            fallback==5||"night" in tokens->5
            faces in 1..2->2
            Regex("mountain|sky|forest|nature|beach|landscape|sunset|tree").containsMatchIn(tokens)->4
            else->fallback
        }
    }
    fun inspect(clean:Bitmap,grade:Bitmap,fallback:Int):Pair<Int,String>{
        val model=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
        val labels=try{Tasks.await(model.process(InputImage.fromBitmap(clean,0)),10,TimeUnit.SECONDS)
            .filter{it.confidence>=.58f}.map{it.text}.take(8)}finally{model.close()}
        val faces=Vision32.faces(clean)
        val notices=mutableListOf<String>()
        for(f in faces.take(5)){
            val box=f.boundingBox
            val src=ArrayList<Int>();val dst=ArrayList<Int>()
            for(i in 0..31)for(j in 0..31){
                val x=box.centerX()+(i-16)*box.width()/44
                val y=box.centerY()+(j-16)*box.height()/44
                if(x !in 0 until clean.width||y !in 0 until clean.height)continue
                src.add(clean.getPixel(x,y));dst.add(grade.getPixel(x*grade.width/clean.width,y*grade.height/clean.height))
            }
            if(src.isNotEmpty())notices+=Colour986.issues(src.toIntArray(),dst.toIntArray(),false,false)
        }
        return scene(labels,faces.size,fallback) to ("On-device labels · "+labels.joinToString().ifEmpty{"no confident label"}+
            "\nFaces · "+faces.size+"   /   Review scene and colour before applying."+
            notices.distinct().joinToString(""){"\nFace region · $it"})
    }
    fun composite(frames:List<IntArray>):IntArray{
        require(frames.isNotEmpty()&&frames.all{it.size==144*96})
        return IntArray(144*96){i->frames[i%frames.size][i]}
    }
    fun likelyDouble(technical:Boolean,label:String,history:String,logNodes:Int):Boolean{
        val baked=Regex("""\b(print|converted|graded|baked|rec\.?\s?709 output|du film 1\.0)\b""",RegexOption.IGNORE_CASE)
            .containsMatchIn("$label $history")
        return logNodes>1||technical&&logNodes>0||baked&&(technical||logNodes>0)
    }
}
