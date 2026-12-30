package com.sentongoharuna.pulse

import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale

internal object ScanRecords108 {
    private fun rx(s:String)=Regex(s,RegexOption.IGNORE_CASE)
    private val dates=rx("""\b(?:\d{4}[-/.]\d{1,2}[-/.]\d{1,2}|\d{1,2}[-/.]\d{1,2}[-/.]\d{4}|\d{1,2}\s+[a-z]{3,9}\s+\d{4}|[a-z]{3,9}\s+\d{1,2},?\s+\d{4})\b""")
    fun date(text:String):String? {
        val raw=dates.find(text)?.value?.replace('/','-')?.replace('.','-')?.replace(",","")?:return null
        val format=when{
            raw.contains(' ') && raw.first().isLetter()->"MMM d yyyy"
            raw.contains(' ')->"d MMM yyyy"
            raw.indexOf('-')==4->"yyyy-M-d"
            else->"d-M-yyyy"
        }
        val d=runCatching{SimpleDateFormat(format,Locale.ENGLISH).apply{isLenient=false}.parse(raw)}.getOrNull()?:return null
        return SimpleDateFormat("yyyy-MM-dd",Locale.US).format(d)
    }
    private val reference=rx("""\b(?:invoice|receipt|application|reference|ref|document|order|voucher|serial|form)\s*(?:number\b|no\b\.?|id\b|#|:)\s*[:#| -]*([a-z0-9][a-z0-9./_-]{1,55})""")
    private val currency=rx("""(?<![a-z])(?:ugx|ushs?|u\.?shs?|ugandan shillings?|kes|kshs?|tzs|tshs?|usd|eur|gbp|rwf|zar|inr|aed|cad|aud|ngn|jpy)(?![a-z])|[€£₹₦$]""")
    private val amount=Regex("""(?<!\d)[+-]?(?:\d{1,3}(?:[, ]\d{3})+|\d+)(?:\.\d{1,2})?(?![\d.%])""")
    private val tax=rx("""\b(vat|tax|gst|excise|levy)\b""")
    private val subtotal=rx("""\bsub[ -]?total\b""")
    private val total=rx("""\b(grand total|total due|amount due|balance due|total|net payable|amount payable)\b""")
    private val due=rx("""\b(due(?: date)?|pay by|pay before|payment deadline)\b""")
    private val ignore=rx("""\b(date|time|receipt|invoice|order|cash|paid|tendered|change|card|mobile|payment|balance|tel|phone|tin|address|reference|ref|account|quantity|qty|item code|page|transaction|customer|serial|cashier|terminal|bank|amount|number)\b""")
    private val supplier=rx("""^(?:merchant|vendor|supplier|seller|from|sold by|business)\s*[:|]\s*""")
    private val types=listOf(
        "Transport" to rx("""\b(fuel|petrol|diesel|taxi|uber|flight|bus|transport|parking|fare)\b"""),
        "Meals" to rx("""\b(restaurant|cafe|lunch|food|meal|coffee|dinner)\b"""),
        "Work supplies" to rx("""\b(paper|office|stationery|printer|notebook|ink|supplies)\b"""),
        "Communication" to rx("""\b(airtime|internet|data bundle|telecom|wifi|phone bill)\b"""),
        "Accommodation" to rx("""\b(hotel|lodging|accommodation|guesthouse)\b"""),
        "Health" to rx("""\b(pharmacy|clinic|hospital|medicine)\b"""),
        "Utilities" to rx("""\b(electricity|utility|water bill|power bill)\b""")
    )
    data class Expense(val kind:String,val merchant:String,val ref:String,val issued:String,val deadline:String,
        val code:String,val category:String,val items:List<Pair<String,BigDecimal>>,val tax:BigDecimal?,
        val total:BigDecimal?,val check:String,val subtotal:BigDecimal?){
        fun money(n:BigDecimal?)=if(n==null)"Unconfirmed" else "$code "+n.toPlainString()
    }
    fun expense(text:String):Expense{
        val lines=text.lines().map{it.replace('|',' ').trim()}.filter{it.isNotEmpty()}
        val kind=when{
            rx("""\b(invoice|bill to)\b""").containsMatchIn(text)->"Invoice"
            rx("""\b(receipt|cashier|tendered|change due|payment received|till)\b""").containsMatchIn(text) ||
                lines.any{total.containsMatchIn(it)} && lines.any{tax.containsMatchIn(it)||subtotal.containsMatchIn(it)}->"Receipt"
            else->"Unclassified"
        }
        val codes=currency.findAll(text).map{match->
            val c=match.value.uppercase(Locale.ROOT)
            when{
                c.startsWith("U") && c!="USD"->"UGX"
                c.startsWith("KSH")->"KES"
                c.startsWith("TSH")->"TZS"
                else->mapOf("€" to "EUR","£" to "GBP","₹" to "INR","₦" to "NGN")[c]?:c
            }
        }.toSet()
        val code=when(codes.size){0->"Unknown";1->codes.first();else->"Mixed"}
        val merchant=lines.firstOrNull{supplier.containsMatchIn(it)}?.replace(supplier,"")?.trim()
            ?:lines.take(7).firstOrNull{line->line.count{it.isLetter()}>=3 && !ignore.containsMatchIn(line) &&
                !tax.containsMatchIn(line) && !total.containsMatchIn(line) && !dates.containsMatchIn(line) && !line.contains(':') && !line.contains('@')}
        val items=mutableListOf<Pair<String,BigDecimal>>()
        var taxes:BigDecimal?=null
        var grand:BigDecimal?=null
        var sub:BigDecimal?=null
        var discount=BigDecimal.ZERO
        var inclusive=false
        var closed=false
        for(line in lines){
            if(dates.containsMatchIn(line))continue
            val clean=line.replace(currency," ").trim()
            val value=amount.findAll(clean).lastOrNull()?:continue
            if(clean.substring(value.range.last+1).trim().isNotEmpty())continue
            val n=value.value.replace(",","").replace(" ","").toBigDecimalOrNull()?:continue
            val label=clean.take(value.range.first).trim().take(150)
            when{
                subtotal.containsMatchIn(line)->{sub=n;closed=true}
                tax.containsMatchIn(line)->{
                    if(rx("""\b(incl|inclusive|included|includes)\b""").containsMatchIn(line))inclusive=true
                    if(rx("""\btotal (tax|vat)\b""").containsMatchIn(line))taxes=n else taxes=(taxes?:BigDecimal.ZERO)+n
                }
                total.containsMatchIn(line)->{if(grand==null || line.contains("total",true))grand=n;closed=true}
                line.contains("discount",true)->discount+=n.abs()
                !closed && label.any{it.isLetter()} && !ignore.containsMatchIn(label) && !supplier.containsMatchIn(line)
                    && line!=merchant && !reference.containsMatchIn(line)->items+=label to n
            }
        }
        val sum=items.fold(BigDecimal.ZERO){v,p->v+p.second}-discount
        val expected=sum+if(inclusive)BigDecimal.ZERO else taxes?:BigDecimal.ZERO
        val check=when{
            code=="Mixed"->"Check currencies"
            items.isEmpty() || grand==null->"Insufficient detail"
            sub!=null && sub.compareTo(sum)!=0->"Check subtotal"
            expected.compareTo(grand)==0->"Matches line items"
            else->"Difference "+(grand-expected).toPlainString()
        }
        return Expense(kind,merchant.orEmpty(),reference.find(text)?.groupValues?.get(1).orEmpty(),
            lines.firstNotNullOfOrNull{if(!due.containsMatchIn(it))date(it) else null}.orEmpty(),
            lines.firstNotNullOfOrNull{if(due.containsMatchIn(it))date(it.substringAfter(due.find(it)!!.value)) else null}.orEmpty(),
            code,types.firstOrNull{it.second.containsMatchIn(text)}?.first?:"Other",items,taxes,grand,check,sub)
    }
    fun report(entries:List<Expense>):List<String>{
        val usable=entries.filter{it.total!=null && it.code !in listOf("Unknown","Mixed","$") && it.kind!="Unclassified"}
        val rows=mutableListOf<String>()
        for((code,list) in usable.groupBy{it.code}){
            rows+="$code   ·   "+list.fold(BigDecimal.ZERO){s,e->s+e.total!!}.toPlainString()+"   /   "+list.size+" documents"
            list.groupBy{it.category}.forEach{(k,g)->rows+=k+"   ·   $code "+g.fold(BigDecimal.ZERO){s,e->s+e.total!!}.toPlainString()}
            val tax=list.mapNotNull{it.tax}
            if(tax.isNotEmpty())rows+="Reported taxes   ·   $code "+tax.reduce(BigDecimal::add).toPlainString()
        }
        if(usable.size<entries.size)rows+="Excluded ${entries.size-usable.size} with unknown type, amount or currency"
        return rows
    }
    fun csv(rows:List<List<String>>):String=rows.joinToString("\r\n"){row->
        row.joinToString(","){v->
            val safe=if(v.trimStart().firstOrNull() in listOf('=','+','-','@') && v.toBigDecimalOrNull()==null)"'"+v else v
            "\""+safe.replace("\"","\"\"")+"\""
        }
    }
    fun accounting(entries:List<Expense>)=csv(listOf(listOf("Page","Type","Merchant","Reference","Date","Due","Currency","Category","Subtotal","Tax","Total","Check"))+
        entries.mapIndexed{i,e->listOf((i+1).toString(),e.kind,e.merchant,e.ref,e.issued,e.deadline,e.code,e.category,
            e.subtotal?.toPlainString().orEmpty(),e.tax?.toPlainString().orEmpty(),e.total?.toPlainString().orEmpty(),e.check)})
    private val label=Regex("""^([\p{L}\d][\p{L}\d '.#()/–-]{0,58}\*?)\s*(?::|_{2,}|\|\s+)\s*(.*)$""")
    private val answer=rx("""(?:\[\s*([x✓✔ ])?\s*\]|(☑|☒|☐|✓))\s*([^\[☑☒☐✓]+)""")
    fun fields(doc:DocScan108):LinkedHashMap<String,String>{
        val values=linkedMapOf<String,String>()
        fun add(key:String,value:String){
            if(values.size>=100)return
            var name=key.trim();var i=2
            while(name in values)name=key.trim()+" ("+(i++)+")"
            values[name]=value.trim().trim('_').trim().take(180)
        }
        val lines=doc.text.lines()
        for(line in lines){
            val matches=answer.findAll(line).toList()
            if(matches.isNotEmpty()){
                val question=line.substringBefore('[').substringBefore('☑').substringBefore('☐').substringBefore('☒').trimEnd(' ',':').take(48)
                val selected=matches.filter{it.groupValues[1].isNotBlank() || it.groupValues[2] in listOf("☑","☒","✓")}
                add(question.ifBlank{"Response"},selected.joinToString(" / "){it.groupValues[3].trim()})
                continue
            }
            val pair=label.matchEntire(line.trim())
            if(pair!=null){
                val key=pair.groupValues[1]
                val v=pair.groupValues[2]
                add(key,if(rx("""\b(date|dob|birth|expiry|deadline)\b""").containsMatchIn(key))date(v)?:v else v)
            }else if(rx("""^(?:full name|address|signature|email|phone|date of birth|applicant|district|occupation|gender|nationality)\*?$""").matches(line.trim()))add(line.trim(),"")
        }
        if(values.keys.none{it.contains("ref",true) || it.contains("number",true)})
            reference.find(doc.text)?.let{add("Reference",it.groupValues[1])}
        val boxes=doc.layout.marks.filter{it.s.endsWith("box")}
        val groups=mutableListOf<MutableList<Ink108>>()
        for(box in boxes.sortedBy{it.center}){
            val last=groups.lastOrNull()
            if(last==null || box.center-last.first().center>maxOf(.008f,box.height*.6f))groups+=mutableListOf(box) else last+=box
        }
        for((index,row) in groups.withIndex()){
            val sorted=row.sortedBy{it.x}
            val names=sorted.mapIndexedNotNull{i,box->
                if(box.s!="Checked box")null else{
                    val next=sorted.getOrNull(i+1)?.x?:1f
                    val nearby=if(doc.saved)"" else doc.ink.filter{it.x>=box.r && it.x<next && kotlin.math.abs(it.center-box.center)<maxOf(it.height,box.height)}
                        .sortedBy{it.x}.joinToString(" "){it.s}
                    nearby.ifBlank{if(i<26)('A'+i).toString() else (i+1).toString()}
                }
            }
            add("Mark row ${index+1}",names.joinToString(" / "))
        }
        return values
    }
    fun records(pages:List<Map<String,String>>):String{
        val names=pages.flatMap{it.keys}.distinct()
        require(names.size<=500)
        return csv(listOf(listOf("Scan")+names)+pages.mapIndexed{i,m->listOf((i+1).toString())+names.map{m[it].orEmpty()}})
    }
}
