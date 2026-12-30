package com.sentongoharuna.pulse

import java.util.*
import java.text.SimpleDateFormat

internal object ScanIdentity108 {
    val types=listOf("National ID","Passport","Driving licence","Business card","Insurance")
    data class Passport(val name:String,val number:String,val nationality:String,val birth:String,val expiry:String,val valid:Boolean)
    private fun digit(s:String):Char{
        val weights=intArrayOf(7,3,1)
        return '0'+s.indices.sumOf{i->weights[i%3]*when(val c=s[i]){
            in '0'..'9'->c-'0'
            in 'A'..'Z'->c-'A'+10
            else->0
        }}%10
    }
    // ICAO TD3. Check digits detect reading errors. They cannot attest validity.
    fun passport(text:String):Passport?{
        val rows=text.uppercase(Locale.ROOT).lines().map{it.replace(Regex("\\s"),"").replace('«','<')}
        val (a,b)=rows.zipWithNext().firstOrNull{(a,b)->a.startsWith("P") && listOf(a,b).all{it.matches(Regex("[A-Z0-9<]{44}"))}}?:return null
        val ok=digit(b.take(9))==b[9] && digit(b.substring(13,19))==b[19] &&
            digit(b.substring(21,27))==b[27] && digit(b.substring(0,10)+b.substring(13,20)+b.substring(21,43))==b[43]
        return Passport(a.drop(5).trimEnd('<').replace("<<",", ").replace('<',' '),b.take(9).trimEnd('<'),b.substring(10,13),b.substring(13,19),b.substring(21,27),ok)
    }
    private val expiryLabel=Regex("""\b(expir\w*|valid (?:to|until|thru)|exp\.?|4b)\b""",RegexOption.IGNORE_CASE)
    fun expiry(text:String):String? {
        passport(text)?.takeIf{it.valid && it.expiry.all(Char::isDigit)}?.let{
            val v=it.expiry
            val year=if(v.take(2).toInt()>70)1900 else 2000
            return "${year+v.take(2).toInt()}-${v.substring(2,4)}-${v.takeLast(2)}"
        }
        val line=text.lines().firstOrNull{expiryLabel.containsMatchIn(it)}?:return null
        val d=Regex("""\b(\d{4}-\d{2}-\d{2}|\d{1,2}[./-]\d{1,2}[./-]\d{4})\b""").find(line)?.value?:return null
        val parts=d.split('.','/','-')
        return if(parts[0].length==4)d else "%s-%02d-%02d".format(Locale.US,parts[2],parts[1].toInt(),parts[0].toInt())
    }
    fun date(s:String):Date? {
        if(!Regex("""\d{4}-\d{2}-\d{2}""").matches(s))return null
        return runCatching{SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{isLenient=false}.parse(s)}.getOrNull()
    }
    fun fields(text:String,type:Int):List<String>{
        val out=mutableListOf<String>()
        if(type==1)passport(text)?.let{p->
            out+=if(p.valid)"MRZ · check digits match" else "MRZ · check failed, verify the scan"
            out+=listOf(p.name,"Passport · "+p.number,"Nationality · "+p.nationality,"Birth · ${p.birth} (YYMMDD)","Expiry · ${p.expiry} (YYMMDD)")
        }
        val pattern=listOf("nin|identity|national|sex|birth|id","passport|country|nationality|birth","licen[cs]e|class|category|permit|restrictions|issue|birth|4a|4b|5","company|manager|director|mobile|email|office|address|tel","insurance|insurer|policy|group|member|cover|plan|provider")[type]
        val labels=Regex("""\b($pattern|name|surname|given|card|valid|expiry|expires|dob|number)\b""",RegexOption.IGNORE_CASE)
        val lines=text.lines().map{it.trim()}.filter{it.isNotEmpty()}
        for((i,line) in lines.withIndex()){
            if(labels.containsMatchIn(line))out+=if(line.trimEnd(':').length<16 && !line.any(Char::isDigit) && i<lines.lastIndex)line+" · "+lines[i+1] else line
        }
        if(type==3){
            lines.firstOrNull()?.let{out.add(0,it)}
            Regex("""[\w.+-]+@[\w.-]+\.[a-zA-Z]{2,}|\+?\d[\d ()-]{6,}\d|(?:https?://|www\.)\S+""").findAll(text).forEach{out+=it.value}
        }
        return out.distinct().take(35)
    }
}
