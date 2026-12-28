package com.sentongoharuna.pulse

import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.text.Normalizer
import java.util.Locale

internal data class Person76(val id:Long,val name:String,val phone:String,val org:String="",val work:Boolean=false){
    val key=IslandPhone67.number(phone)
    val digits=Rules76.t9(name)
    val words104=name.split(' ').map{Rules76.t9(it)}
    val initials=name.trim().split(Regex("\\s+")).take(2).joinToString(""){it.take(1)}.uppercase(Locale.ROOT)
}
internal data class Event76(val number:String,val at:Long,val seconds:Long,val kind:Int,val sim:String,val label:String)
internal object Rules76 {
    val keypad=listOf("+","", "ABC","DEF","GHI","JKL","MNO","PQRS","TUV","WXYZ")
    fun t9(name:String)=Normalizer.normalize(name,Normalizer.Form.NFD).uppercase(Locale.ROOT).mapNotNull{c->
        keypad.indexOfFirst{c in it}.takeIf{it>=2}?.toString()
    }.joinToString("")
    fun match(p:Person76,raw:String):Boolean{
        if(raw.isBlank())return true
        if(listOf(p.name,p.org,p.phone).any{it.contains(raw,true)})return true
        if(raw.any{it.isLetter()})return false
        val q=raw.filter(Char::isDigit)
        return q.isNotEmpty() && (p.key.contains(q) || p.digits.contains(q) ||
            p.key.startsWith("256") && ("0"+p.key.drop(3)).contains(q) || p.key==IslandPhone67.number(raw))
    }
    fun paste(text:String)=Regex("""(?<![\d+])\+?\d(?:[\d(). -]{4,30}\d)(?!\d)""").findAll(text.take(4096))
        .map{it.value.filter{c->c=='+' || c.isDigit()}}.filter{it.count(Char::isDigit) in 6..15}.distinct().toList()
    fun format(raw:String,region:String):String{
        if(raw.any{!it.isDigit() && it!='+'})return raw
        return runCatching{
            val f=PhoneNumberUtil.getInstance().getAsYouTypeFormatter(region)
            raw.fold(""){_,c->f.inputDigit(c)}
        }.getOrDefault(raw)
    }
    fun within(day:Int,hour:Int,start:Int,end:Int,weekends:Boolean):Boolean{
        if(!weekends && (day==1 || day==7))return false
        return if(start<=end)hour in start until end else hour>=start || hour<end
    }
    fun route(numberChoice:String,groupChoice:String,intlChoice:String,raw:String):String =
        numberChoice.ifBlank{if(raw.startsWith("+") && !raw.startsWith("+256"))intlChoice.ifBlank{groupChoice} else groupChoice}
    fun clock(ms:Long):String{
        val s=ms.coerceAtLeast(0)/1000
        return String.format(Locale.ROOT,"%02d:%02d",s/60,s%60)
    }
    fun dial(raw:String,ext:String,wait:Boolean):String?{
        val value=raw.replace(Regex("[ .()\\-]"),"")
        if(!Regex("""\+?[0-9*#]{1,31}""").matches(value))return null
        if(ext.isEmpty())return value
        if(!Regex("[0-9*#]{1,15}").matches(ext) || value.count(Char::isDigit)<7 || value.any{it=='*'||it=='#'})return null
        return value+(if(wait)";" else ",")+ext
    }
}
