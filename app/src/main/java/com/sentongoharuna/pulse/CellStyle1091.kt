package com.sentongoharuna.pulse

import android.graphics.Color
import org.xmlpull.v1.XmlPullParser
import java.text.*
import java.util.*

internal class CellStyle1091{
    data class Style(val format:Int,val bold:Boolean,val ink:Int?,val paper:Int?,val align:String)
    val custom=mutableMapOf<Int,String>()
    var epoch1904=false
    private val fonts=mutableListOf<Pair<Boolean,Int?>>()
    private val fills=mutableListOf<Int?>()
    private val styles=mutableListOf<Style>()
    private var table=""
    private var bold=false
    private var color:Int?=null
    private var current:Style?=null
    fun get(i:Int)=styles.getOrNull(i)
    fun accept(p:XmlPullParser,e:Int){
        val name=p.name?:return
        fun attr(s:String)=p.getAttributeValue(null,s).orEmpty()
        fun number(s:String)=attr(s).toIntOrNull()?:0
        if(e==2)when(name){
            "numFmt"->custom[number("numFmtId")]=attr("formatCode").take(256)
            "fonts","fills","cellXfs"->table=name
            "font","fill"->{bold=false;color=null}
            "b"->bold=attr("val")!="0"
            "color","fgColor"->{
                val hex=attr("rgb").takeLast(6)
                if(hex.matches(Regex("[0-9A-Fa-f]{6}")))color=Color.parseColor("#$hex")
            }
            "xf"->if(table=="cellXfs"){
                val font=fonts.getOrNull(number("fontId"))
                current=Style(number("numFmtId"),font?.first==true,font?.second,fills.getOrNull(number("fillId")),"")
            }
            "alignment"->current=current?.copy(align=attr("horizontal"))
        }else if(e==3)when(name){
            "fonts","fills","cellXfs"->table=""
            "font"->if(table=="fonts")fonts+=bold to color
            "fill"->if(table=="fills")fills+=color
            "xf"->{current?.let{styles+=it};current=null}
        }
        require(styles.size+fonts.size+fills.size+custom.size<70000)
    }

    fun display(value:String,id:Int):String{
        val n=value.toDoubleOrNull()?.takeIf{it.isFinite()}?:return value
        val code=custom[id].orEmpty().substringBefore(';')
        val clean=code.replace(Regex("\"[^\"]*\"|\\[[^]]*]"),"").lowercase(Locale.US)
        val date=id in 14..17 || id==22 || 'y' in clean || 'd' in clean
        val time=id in 18..22 || 'h' in clean
        if((date || time) && n in 0.0..2958465.0){
            if(!epoch1904 && n>=60 && n<61 && date)return value
            val epoch=if(epoch1904)24107 else if(n<60)25568 else 25569
            val pattern=when{date && time->"yyyy-MM-dd HH:mm";date->"yyyy-MM-dd";else->"HH:mm:ss"}
            return SimpleDateFormat(pattern,Locale.US).apply{timeZone=TimeZone.getTimeZone("UTC")}.format(Date(Math.round((n-epoch)*86400000)))
        }
        val pct=id==9 || id==10 || '%' in clean
        val currency=Regex("UGX|USD|EUR|GBP|KES|TZS|[€£¥$]",RegexOption.IGNORE_CASE).find(code)?.value
        val decimals=when{
            id in listOf(2,4,10)->2
            id==1 || id==3 || id==9->0
            code.isNotEmpty() && '0' in code->clean.substringAfter('.',"").takeWhile{it=='0'}.length.coerceAtMost(8)
            else->return value
        }
        val pattern=(if(id in 3..4 || ',' in clean)"#,##0" else "0")+
            (if(decimals>0)"."+"0".repeat(decimals) else "")+if(pct)"%" else ""
        return (currency?.let{"$it "}?:"")+DecimalFormat(pattern,DecimalFormatSymbols.getInstance(Locale.US)).format(n)
    }
}
