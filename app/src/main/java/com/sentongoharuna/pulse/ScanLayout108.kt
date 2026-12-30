package com.sentongoharuna.pulse

import kotlin.math.*

/** Relative positions in the corrected image. Keep source coordinates for PDF selection. */
internal data class Ink108(val s:String,val x:Float,val y:Float,val r:Float,val b:Float){
    val height get()=(b-y).coerceAtLeast(.001f)
    val center get()=(y+b)/2
    val location get()="${(x*100).roundToInt()}% across, ${(y*100).roundToInt()}% down"
}

internal data class Segment108(val kind:String,val text:String,val cells:List<String> = emptyList())
internal data class Structure108(val parts:List<Segment108>,val columns:Int,val marks:List<Ink108>){
    val text get()=parts.joinToString("\n"){it.text}
    val table get()=parts.filter{it.kind=="Row"}
    val title get()=parts.firstOrNull{it.kind=="Title" || it.kind=="Heading"}?.text?:parts.firstOrNull()?.text.orEmpty()
}

internal object ScanLayout108{
    private val equation=Regex("""([\p{L}0-9²³⁴⁵⁶⁷⁸⁹)]\s*[=+×÷±∑∫√≥≤≠^]\s*[-+\p{L}0-9(])|[∫∑√π]""")
    private val footnote=Regex("""^(?:\[\d+]|\d+[.)]?\s|[※*†‡⁰¹²³⁴⁵⁶⁷⁸⁹]|footnote|source:|references)""",RegexOption.IGNORE_CASE)
    private val sign=Regex("""\b(signature|signed by|sign here|authorised signatory|authorized signatory)\b""",RegexOption.IGNORE_CASE)
    private val stamp=Regex("""\b(stamp|official seal|company seal)\b""",RegexOption.IGNORE_CASE)
    fun transcript(text:String):List<Ink108>{
        val lines=text.lines().filter{it.isNotBlank()}.take(5000)
        return lines.flatMapIndexed{i,line->
            val cells=line.trim().split(Regex("""\t| {2,}|\s*\|\s*""")).filter{it.isNotBlank()}
            cells.mapIndexed{j,s->Ink108(s,.04f+.91f*j/cells.size,.03f+.94f*i/lines.size,
                .90f*(j+1)/cells.size,.03f+.94f*(i+.75f)/lines.size)}
        }
    }
    private fun rows(blocks:List<Ink108>):List<List<Ink108>>{
        val result=mutableListOf<MutableList<Ink108>>()
        for(word in blocks.sortedBy{it.center}){
            val row=result.lastOrNull()
            if(row==null || abs(row.first().center-word.center)>max(row.first().height,word.height)*.50f)
                result.add(mutableListOf(word)) else row.add(word)
        }
        return result.map{it.sortedBy{w->w.x}}
    }
    private fun cells(row:List<Ink108>):List<Ink108>{
        val out=mutableListOf<Ink108>()
        for(v in row){
            val prev=out.lastOrNull()
            if(prev==null || v.x-prev.r>max(.032f,min(prev.height,v.height)*1.8f))out+=v
            else out[out.lastIndex]=prev.copy(s=prev.s+" "+v.s,r=max(prev.r,v.r),b=max(prev.b,v.b))
        }
        return out
    }
    fun analyse(words:List<Ink108>,regions:List<Ink108> = emptyList(),saved:Boolean=false):Structure108{
        val marks=regions.toMutableList()
        if(words.isEmpty())return Structure108(emptyList(),1,marks)
        val median=words.map{it.height}.sorted()[words.size/2]
        val bands=if(saved)rows(words) else rows(words).map(::cells)
        fun similar(a:List<Ink108>,b:List<Ink108>):Boolean{
            if(a.size<2 || a.size!=b.size)return false
            return a.indices.all{i->abs(a[i].x-b[i].x)<.063f || abs(a[i].r-b[i].r)<.047f}
        }
        // Look for a persistent empty gutter with prose on both sides. Skip headings spanning it.
        val split=(30..70).map{it/100f}.maxByOrNull{g->
            bands.count{it.any{c->c.r<g} && it.any{c->c.x>g} && it.none{c->c.x<=g && c.r>=g}}*2-
                bands.count{it.any{c->c.x<g && c.r>g}}
        }?:.5f
        val prose=bands.filter{it.size==2 && it[0].r<split && it[1].x>split &&
            it.all{c->c.s.count{ch->ch.isLetter()}>12 && c.s.contains(' ')}}
        val two=prose.size>=3 && prose.size*3>=bands.size
        val ordered=mutableListOf<List<Ink108>>()
        if(!two)ordered.addAll(bands) else{
            val part=mutableListOf<Ink108>()
            fun flush(){
                for(col in listOf(part.filter{it.r<split},part.filter{it.r>=split}))ordered.addAll(rows(col))
                part.clear()
            }
            for(row in bands){
                if(row.any{it.x<split && it.r>=split}){flush();ordered+=row}
                else part.addAll(row)
            }
            flush()
        }
        val result=mutableListOf<Segment108>()
        var last:Ink108?=null
        for((i,row) in ordered.withIndex()){
            val cell=row.first()
            val s=row.joinToString(" "){it.s}.trim()
            val neighbours=listOfNotNull(ordered.getOrNull(i-1),ordered.getOrNull(i+1))
            val table=row.size>=2 && neighbours.any{similar(row,it)}
            if(sign.containsMatchIn(s))marks+=cell.copy(s="Signature label")
            if(stamp.containsMatchIn(s))marks+=cell.copy(s="Stamp label")
            val kind=when{
                table->"Row"
                equation.containsMatchIn(s)->"Equation"
                cell.y>.76f && (footnote.containsMatchIn(s) || cell.height<median*.76f)->"Footnote"
                i==0 && s.length<95->"Title"
                cell.height>median*1.24f || s.length in 3..72 && s.any{it.isLetter()} && s.uppercase()==s->"Heading"
                Regex("""^\d+\.\d+\s+""").containsMatchIn(s) || s.endsWith(':')->"Subheading"
                else->"Paragraph"
            }
            val previous=last
            if(kind=="Paragraph" && result.lastOrNull()?.kind=="Paragraph" && previous!=null &&
                cell.y>=previous.y && cell.y-previous.b<median*.85f && abs(previous.x-cell.x)<.06f &&
                !previous.s.endsWith('.') && !saved){
                val old=result.last().text
                result[result.lastIndex]=Segment108(kind,if(old.endsWith('-'))old.dropLast(1)+s else "$old $s")
            }else{
                result+=if(table)Segment108(kind,row.joinToString("  |  "){it.s},row.map{it.s}) else Segment108(kind,s)
            }
            last=cell
        }
        return Structure108(result,if(two)2 else 1,marks)
    }
    // Inspect a bounded raster. These are visual candidates only, never authenticity decisions.
    fun regions(p:IntArray,w:Int,h:Int):List<Ink108>{
        require(w*h==p.size)
        fun ink(i:Int):Boolean{
            val c=p[i]
            return (c shr 16 and 255)+(c shr 8 and 255)+(c and 255)<375
        }
        fun coloured(i:Int):Boolean{
            val c=p[i];val r=c shr 16 and 255;val g=c shr 8 and 255;val b=c and 255
            return r>g+38 && r>b+30 || b>g+22 && b>r+44
        }
        val marks=mutableListOf<Ink108>()
        val bubbles=mutableListOf<Ink108>()
        val visited=BooleanArray(p.size)
        val queue=IntArray(p.size)
        for(start in p.indices){
            if(visited[start] || !ink(start))continue
            var lo=0;var hi=1;queue[0]=start;visited[start]=true
            var l=w;var r=0;var t=h;var b=0
            fun offer(i:Int){if(!visited[i] && ink(i)){visited[i]=true;queue[hi++]=i}}
            while(lo<hi){
                val k=queue[lo++];val x=k%w;val y=k/w
                l=min(l,x);r=max(r,x);t=min(t,y);b=max(b,y)
                if(x>0)offer(k-1)
                if(x+1<w)offer(k+1)
                if(y>0)offer(k-w)
                if(y+1<h)offer(k+w)
            }
            val a=r-l+1;val d=b-t+1
            fun add(name:String){marks+=Ink108(name,l.toFloat()/w,t.toFloat()/h,r.toFloat()/w,b.toFloat()/h)}
            if(a in 8..max(12,max(w,h)/12) && d in 8..max(12,max(w,h)/12) && a.toFloat()/d in .78f..1.28f){
                val pad=max(2,a/5)
                var total=0;var border=0;var centre=0;var interior=0
                for(y in t..b)for(x in l..r){
                    val black=ink(y*w+x)
                    if(minOf(min(x-l,r-x),min(y-t,b-y))<pad){total++;if(black)border++}
                    else{interior++;if(black)centre++}
                }
                if(border*100>total*35 && (l..r).count{ink(t*w+it) || ink((t+1)*w+it)}>a*.7 &&
                    (l..r).count{ink(b*w+it) || ink((b-1)*w+it)}>a*.7 &&
                    (t..b).count{ink(it*w+l) || ink(it*w+l+1)}>d*.7 &&
                    (t..b).count{ink(it*w+r) || ink(it*w+r-1)}>d*.7)
                    add(if(centre*100>interior*8)"Checked box" else "Empty box")
                else if(a>=11 && d>=11 && a.toFloat()/d in .87f..1.14f && bubbles.size<600){
                    var ring=0;var hits=0;var outside=0;var core=0;var fill=0
                    for(y in t..b)for(x in l..r){
                        val dx=(2*x-l-r).toFloat()/a;val dy=(2*y-t-b).toFloat()/d
                        val radius=dx*dx+dy*dy
                        val dark=ink(y*w+x)
                        if(radius in .62f..1.06f){ring++;if(dark)hits++}
                        if(radius>1.26f && dark)outside++
                        if(radius<.26f){core++;if(dark)fill++}
                    }
                    if(hits*100>=ring*36 && outside<max(2,a*d/50))
                        bubbles+=Ink108(if(fill*3>core)"Checked box" else "Empty box",l.toFloat()/w,t.toFloat()/h,r.toFloat()/w,b.toFloat()/h)
                }
            }
            if(t>h*.42f && a>w*.115 && d in 9..h/7 && a>2*d && hi.toFloat()/(a*d) in .025f.. .38f)add("Possible signature")
        }
        // Require at least three equally spaced bubbles to avoid interpreting isolated letters as marks.
        val aligned=linkedSetOf<Ink108>()
        for(left in bubbles){
            val width=left.r-left.x
            val neighbours=bubbles.filter{it.x>left.x && abs(it.center-left.center)<left.height*.32f &&
                abs(it.height-left.height)<left.height*.23f}.sortedBy{it.x}.take(2)
            if(neighbours.size!=2)continue
            val gap=neighbours.first().x-left.x
            if(gap in width*1.3f..width*9 && abs(neighbours.last().x-left.x-2*gap)<gap*.2f){
                aligned+=left;aligned.addAll(neighbours)
            }
        }
        marks.addAll(aligned)
        visited.fill(false)
        for(start in p.indices){
            if(visited[start] || !coloured(start))continue
            var lo=0;var hi=1;queue[0]=start;visited[start]=true
            var l=w;var r=0;var t=h;var b=0
            while(lo<hi){
                val k=queue[lo++];val x=k%w;val y=k/w
                l=min(l,x);r=max(r,x);t=min(t,y);b=max(b,y)
                for(yy in max(0,y-1)..min(h-1,y+1))for(xx in max(0,x-1)..min(w-1,x+1)){
                    val q=yy*w+xx
                    if(!visited[q] && coloured(q)){queue[hi++]=q;visited[q]=true}
                }
            }
            val a=r-l+1;val d=b-t+1
            if(a>w*.06 && d>h*.03 && a.toFloat()/d in .55f..2.8f && hi.toFloat()/(a*d) in .035f.. .61f)
                marks+=Ink108("Possible stamp",l.toFloat()/w,t.toFloat()/h,r.toFloat()/w,b.toFloat()/h)
        }
        return marks.sortedBy{it.y}.take(100)
    }
}
