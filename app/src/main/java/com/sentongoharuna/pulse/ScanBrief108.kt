package com.sentongoharuna.pulse

internal data class DocScan108(val layout:Structure108,val ink:List<Ink108>,val saved:Boolean=false){
    val text get()=layout.text
    val category get()=ScanBrief108.category(text)
    val name get()=ScanBrief108.name(layout.title,text,category)
}

/** Extractive analysis. Only display passages that exist on the selected pages. */
internal object ScanBrief108{
    private fun pattern(s:String)=Regex(s,RegexOption.IGNORE_CASE)
    private val date=pattern("""\b(?:\d{4}-\d{1,2}-\d{1,2}|\d{1,2}[./-]\d{1,2}[./-]\d{2,4}|(?:\d{1,2}\s+)?(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\s+(?:\d{1,2},?\s+)?\d{4})\b""")
    private val amount=pattern("""(?:UGX|USD|EUR|KES|GBP|USh|[$£€])\s*[\d,.]+|\b\d{1,3}(?:,\d{3})+(?:\.\d+)?|\b\d+(?:\.\d+)?%""")
    private val people=Regex("""\b\p{Lu}\p{Ll}{2,}(?:[ -]\p{Lu}\p{Ll}{2,}){1,3}\b""")
    private val clause=pattern("""\b(shall|must|agree[sd]?|obligat\w*|termination|indemn\w+|liability|governing law|confidential\w*|penalt\w+|warranty|breach|notice period|may not|prohibit\w*)\b""")
    private val deadline=pattern("""\b(due|by|within|before|expires?|expiry|renew\w*|deadline|no later than|until|effective date|not later)\b""")
    private val relative=pattern("""\b(?:\d+\s*(?:business |working )?(?:days?|hours?|weeks?|months?|years?)|today|tomorrow|monday|tuesday|wednesday|thursday|friday|saturday|sunday|annually|monthly|yearly)\b""")
    private val action=pattern("""\b(must|shall|responsible for|please|submit|send|pay|complete|deliver|contact|return|provide|prepare|assigned to|action|sign|review|approve|attend)\b""")
    private val stop=setOf("an","the","a","to","from","will","in","of","is","on","with","what","where","when","does","are","by","this","that","and","how","who","for","was","do","did","it","about","which","my","can","i","document","much")
    private val tokens=Regex("""[\p{L}\d]+""")
    private fun terms(s:String)=tokens.findAll(s.lowercase()).map{it.value}.filter{it !in stop}.map{
        when(it){
            "cost","price","amount","paid","balance"->"total"
            "expire","expires","expiration","expiry"->"expiry"
            "deadline","due"->"due"
            "payment","pay"->"pay"
            else->it.removeSuffix("s")
        }
    }.toSet()
    fun category(text:String)=when{
        pattern("""\b(contract|agreement|liability|tenancy)\b""").containsMatchIn(text)->"Contract"
        pattern("""\b(invoice|receipt|subtotal|tax|payment)\b""").containsMatchIn(text)->"Finance"
        pattern("""\b(agenda|minutes|action items|meeting)\b""").containsMatchIn(text)->"Meeting"
        pattern("""\b(application|form|checklist|questionnaire)\b""").containsMatchIn(text)->"Form"
        pattern("""\b(dear|sincerely|regards)\b""").containsMatchIn(text)->"Letter"
        pattern("""\b(report|abstract|chapter|references)\b""").containsMatchIn(text)->"Report"
        else->"Document"
    }
    fun name(title:String,text:String,category:String):String{
        val heading=title.replace(Regex("""[^\p{L}\d _-]""")," ").trim().replace(Regex(" +")," ").take(54)
        val day=date.find(text)?.value?.replace(Regex("[^0-9A-Za-z]+"),"-")
        return listOfNotNull(heading.ifEmpty{category},day).joinToString(" - ")
    }
    data class Quote(val page:Int,val value:String){
        fun display()="P$page   ·   $value"
    }
    private fun lines(docs:List<DocScan108>)=docs.flatMapIndexed{i,doc->
        doc.text.split(Regex("""\n+|(?<=[.!?])\s+(?=[\p{Lu}])""")).map{it.trim()}.filter{it.isNotEmpty()}.take(1200).map{Quote(i+1,it)}
    }
    fun answer(docs:List<DocScan108>,query:String):List<Quote>{
        val keys=terms(query)
        if(keys.isEmpty())return emptyList()
        val lines=lines(docs)
        return lines.mapIndexedNotNull{i,q->
            val score=terms(q.value).count{it in keys}
            if(score==0)return@mapIndexedNotNull null
            val next=lines.getOrNull(i+1)
            val value=if(q.value.length<28 && next?.page==q.page)q.copy(value=q.value+"\n"+next.value) else q
            value to score
        }.sortedByDescending{it.second}.take(5).map{it.first}
    }
    fun summary(docs:List<DocScan108>):List<Quote>{
        val lines=lines(docs)
        val terms=lines.associateWith{terms(it.value)}
        val freq=terms.values.flatten().groupingBy{it}.eachCount()
        return lines.groupBy{it.page}.values.flatMap{page->
            page.distinctBy{it.value}.sortedByDescending{q->
                val v=q.value
                val words=terms[q].orEmpty()
                (words.sumOf{minOf(5,freq[it]?:1)}+if(words.size>3)4 else 0).coerceAtMost(20)+
                    (if(date.containsMatchIn(v) || amount.containsMatchIn(v))8 else 0)+
                    (if(clause.containsMatchIn(v) || deadline.containsMatchIn(v))12 else 0)
            }.take(if(docs.size==1)4 else 2).sortedBy{page.indexOf(it)}
        }
    }
    fun extract(docs:List<DocScan108>,mode:String):List<Quote>{
        val data=lines(docs)
        return when(mode){
            "Names & figures"->data.flatMap{q->
                val matches=listOf(date,amount,people).flatMap{r->r.findAll(q.value).map{it.value}.toList()}
                matches.distinct().map{Quote(q.page,it)}
            }.distinct()
            "Clauses"->data.filter{clause.containsMatchIn(it.value)}
            "Deadlines"->data.filter{deadline.containsMatchIn(it.value) && (date.containsMatchIn(it.value) || relative.containsMatchIn(it.value))}
            "Actions"->data.filter{action.containsMatchIn(it.value)}
            else->summary(docs)
        }
    }
    fun changes(before:String,after:String):List<String>{
        fun trimmed(t:String)=t.lines().map{it.trim().replace(Regex("\\s+")," ")}.filter{it.isNotBlank()}
        val a=trimmed(before);val b=trimmed(after)
        fun extra(x:List<String>,y:List<String>,prefix:String):List<String>{
            val counts=y.groupingBy{it}.eachCount().toMutableMap()
            return x.mapNotNull{val n=counts[it]?:0;if(n>0){counts[it]=n-1;null}else prefix+it}
        }
        return extra(a,b,"−  ")+extra(b,a,"+  ")
    }
    fun xml(s:String)=s.filter{it>=' ' || it=='\n' || it=='\t'}.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;")
    fun html(docs:List<DocScan108>)=buildString{
        append("<!doctype html><html><head><meta charset=utf-8><title>DU Scanner</title><style>body{font:16px sans-serif;margin:4%}table{border-collapse:collapse;width:100%}td{border:1px solid #999;padding:6px}section{break-after:page}small{display:block}</style></head><body contenteditable=true>")
        for(doc in docs){
            append("<section>")
            var table=false
            for(p in doc.layout.parts){
                if(p.kind=="Row"){
                    if(!table)append("<table>")
                    table=true
                    append("<tr>"+p.cells.joinToString(""){"<td>"+xml(it)+"</td>"}+"</tr>")
                }else{
                    if(table){append("</table>");table=false}
                    val tag=when(p.kind){"Title"->"h1";"Heading"->"h2";"Subheading"->"h3";"Footnote"->"small";"Equation"->"pre";else->"p"}
                    append("<$tag>"+xml(p.text)+"</$tag>")
                }
            }
            if(table)append("</table>")
            for(mark in doc.layout.marks)append("<small>"+xml(mark.s+" · "+mark.location)+"</small>")
            append("</section>")
        }
        append("</body></html>")
    }
}
