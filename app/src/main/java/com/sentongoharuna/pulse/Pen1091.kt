package com.sentongoharuna.pulse

import ai.onnxruntime.*
import android.content.Context
import android.graphics.Bitmap
import java.nio.FloatBuffer
import kotlin.math.*

/** Line-oriented recognition. Never upload a page or use another OCR engine silently. */
internal object Pen1091 {
    data class Strip(val left:Int,val top:Int,val right:Int,val bottom:Int)
    fun strips(p:IntArray,w:Int,h:Int,guard:()->Unit):List<Strip>{
        require(p.size==w*h && min(w,h)>=24)
        val hist=IntArray(256)
        for(y in 0 until h){
            if(y%32==0)guard()
            for(i in y*w until (y+1)*w){
                val c=p[i]
                val v=((c shr 16 and 255)*77+(c shr 8 and 255)*150+(c and 255)*29) shr 8
                p[i]=v;hist[v]++
            }
        }
        var bright=255;var n=p.size/8
        while(bright>120 && n>=hist[bright])n-=hist[bright--]
        val cut=(bright-37).coerceIn(80,211)
        val rows=IntArray(h)
        val pad=max(1,w/120)
        for(y in 0 until h){
            if(y%32==0)guard()
            var run=0
            for(x in pad until w-pad){
                if(p[y*w+x]<cut){rows[y]++;run++}else run=0
                if(run>w*.45f){rows[y]=0;break}
            }
        }
        val list=mutableListOf<Strip>()
        val gap=(h/260).coerceIn(2,9)
        var top=0;var end=-1
        fun add(){
            if(end-top<3)return
            var left=w;var right=0
            for(y in top..end)if(rows[y]>0)for(x in pad until w-pad){
                if(p[y*w+x]<cut){left=min(left,x);right=max(right,x)}
            }
            val height=end-top+1
            if(right-left<height*.42 || height>max(300,h*3/4))return
            val b=max(2,height/7)
            list+=Strip(max(0,left-b),max(0,top-b),min(w,right+b+1),min(h,end+b+1))
        }
        for(y in 0 until h)if(rows[y]>=max(3,w/310)){
            if(end==-1 || y-end>gap){add();top=y}
            end=y
        }
        add()
        return list
    }

    fun decode(output:FloatBuffer,alphabet:List<String>):List<Pair<String,Float>>{
        val result=mutableListOf<Pair<String,Float>>()
        require(output.remaining()%alphabet.size==0)
        var last=0
        while(output.hasRemaining()){
            var best=0;var peak=output.get()
            for(i in 1 until alphabet.size){
                val p=output.get()
                if(p>peak){peak=p;best=i}
            }
            if(best!=0 && best!=last)result+=alphabet[best] to peak
            else if(best!=0 && peak>result.last().second)result[result.lastIndex]=alphabet[best] to peak
            last=best
        }
        return result
    }

    // Only use a different digit if a second reading of the pixels supports it.
    // A month name gives a clue about the plausible range of a day.
    private val writtenDate=Regex("""(?i)\b(\d{1,2})\s+(January|February|March|April|May|June|July|August|September|October|November|December)\b""")
    fun invalidDay(s:String):IntRange?{
        val match=writtenDate.find(s)?:return null
        val max=when(match.groupValues[2].lowercase()){
            "february"->29
            "april","june","september","november"->30
            else->31
        }
        return if(match.groupValues[1].toInt() in 1..max)null else match.groups[1]?.range
    }

    fun read(context:Context,image:Bitmap):Reading108{
        scannerReady108()
        val p=ScanVision109.pixels(image)
        val lines=strips(p,image.width,image.height,::scannerReady108)
        require(lines.size<=100){"Crop to a smaller section"}
        val writer=Reading108.Writer()
        if(lines.isEmpty())return writer.result(emptyList())
        val env=OrtEnvironment.getEnvironment()
        scannerReady108()
        OrtSession.SessionOptions().use{opts->
            opts.setInterOpNumThreads(1);opts.setIntraOpNumThreads(1)
            env.createSession(context.assets.open("pen1091.onnx").use{it.readBytes()},opts).use{session->
                // Keep the model’s UTF-8 alphabet intact across JNI supplementary characters.
                val dict=context.assets.open("pen1091.txt").bufferedReader().use{it.readText()}
                val alphabet=listOf("")+dict.trimEnd('\n').split('\n')+" "
                fun runLine(line:Strip,stretch:Float=1f):List<Pair<String,Float>>{
                    scannerReady108()
                    val scale=(line.bottom-line.top)/48f
                    val width=ceil(stretch*(line.right-line.left)/scale).toInt().coerceIn(8,1536)
                    val stride=max(320,(width+7)/8*8)
                    val plane=stride*48
                    val input=FloatArray(plane*3)
                    for(y in 0..47){
                        val fy=(line.top+(y+.5f)*scale-.5f).coerceIn(0f,image.height-1f)
                        val sy=fy.toInt();val ny=min(image.height-1,sy+1)
                        for(x in 0 until width){
                            val fx=(line.left+(x+.5f)*(line.right-line.left)/width-.5f).coerceIn(0f,image.width-1f)
                            val sx=fx.toInt();val nx=min(image.width-1,sx+1)
                            fun sample(row:Int)=p[row*image.width+sx]*(1f-(fx-sx))+p[row*image.width+nx]*(fx-sx)
                            val v=((1f-(fy-sy))*sample(sy)+(fy-sy)*sample(ny))/127.5f-1f
                            val i=y*stride+x
                            input[i]=v;input[i+plane]=v;input[i+plane*2]=v
                        }
                    }
                    val tokens=OnnxTensor.createTensor(env,FloatBuffer.wrap(input),longArrayOf(1,3,48,stride.toLong())).use{tensor->
                        session.run(mapOf(session.inputNames.first() to tensor)).use{response->
                            val values=response[0] as OnnxTensor
                            check(values.info.shape.last()==alphabet.size.toLong()){values.info.shape.contentToString()+" expected "+alphabet.size}
                            decode(values.floatBuffer,alphabet)
                        }
                    }
                    return tokens
                }
                fun quality(words:List<Pair<String,Float>>):Double{
                    if(words.isEmpty())return 0.0
                    return .8*words.map{it.second}.average()+.2*words.minOf{it.second}
                }
                for(line in lines){
                    val normal=runLine(line)
                    val margin=max(1,(line.bottom-line.top)/14)
                    val close=runLine(line.copy(top=line.top+margin,bottom=line.bottom-margin))
                    fun spelling(items:List<Pair<String,Float>>)=items.joinToString(""){it.first}
                    val alternatives=mutableListOf(normal,close)
                    if(spelling(normal)!=spelling(close)){
                        alternatives+=runLine(line.copy(top=max(0,line.top-margin),bottom=min(image.height,line.bottom+margin)))
                    }
                    val groups=alternatives.groupBy(::spelling)
                    var tokens=alternatives.maxBy{quality(it)+.08*groups.getValue(spelling(it)).size}
                    val first=spelling(tokens)
                    val day=invalidDay(first)
                    if(day!=null){
                        alternatives+=runLine(line,.70f)
                        tokens=alternatives.filter{candidate->
                            val s=spelling(candidate)
                            s.length==first.length && s.indices.count{first[it]!=s[it]}==1 &&
                                s.indices.all{s[it]==first[it] || it in day && s[it].isDigit()} &&
                                invalidDay(s)==null && quality(candidate)>=max(.82,quality(tokens)-.06)
                        }.maxByOrNull{quality(it)}?:tokens
                    }
                    if(writer.text.isNotEmpty())writer.text.append('\n')
                    if(tokens.isEmpty() || tokens.map{it.second}.average()<.32){
                        writer.append("[…]",0f,emptyList())
                    }else{
                        for((i,token) in tokens.withIndex()){
                            val (ch,score)=token
                            val disagreed=alternatives.any{it.getOrNull(i)?.first!=ch || it.size!=tokens.size}
                            writer.append(ch,score,emptyList())
                            if((disagreed || ch.any{it.isDigit()}) && score>=.78f)writer.doubt+=writer.text.length-ch.length until writer.text.length
                        }
                    }
                }
            }
        }
        scannerReady108()
        return writer.result(listOf("en"))
    }
}
