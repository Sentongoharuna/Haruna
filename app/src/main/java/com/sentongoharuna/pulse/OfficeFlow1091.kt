package com.sentongoharuna.pulse

import android.graphics.*
import android.text.*
import android.text.style.*
import org.xmlpull.v1.XmlPullParser
import kotlin.math.*

internal typealias OfficePage1091=(Int,Int,List<Ink108>,(Canvas)->Unit)->Unit

/** Keep inline Word content in reading order and honour explicit DrawingML
 * transforms. Use the same layouts for printed ink and selectable PDF text. */
internal class OfficeFlow1091(private val word:Boolean,private val slideW:Float,private val slideH:Float){
    private data class Block(val cells:List<CharSequence> = emptyList(),val ref:String?=null,
        val rect:RectF?=null,val startPage:Boolean=false,val fills:List<Int> = emptyList(),val grid:Boolean=false)
    private val blocks=mutableListOf<Block>()
    private var text=SpannableStringBuilder()
    private var bold=false;private var italic=false;private var underline=false
    private var color:Int?=null;private var size=1f;private var heading=0
    private var justify=Layout.Alignment.ALIGN_NORMAL
    private var inRow=false
    private var cells=mutableListOf<CharSequence>()
    private var fills=mutableListOf<Int>();private var fill=Color.WHITE
    private var ref:String?=null;private var holder=""
    private var x=0f;private var y=0f;private var width=0f;private var height=0f
    private var inShape=false;private var inRun=false
    private var total=0
    private var pageBreak=false
    private fun add(block:Block){
        require(blocks.size<15000)
        blocks+=block
    }
    private fun XmlPullParser.attr(key:String):String{
        for(i in 0 until attributeCount)if(getAttributeName(i)==key)return getAttributeValue(i)
        return ""
    }
    private fun rgb(value:String)=value.takeIf{it.matches(Regex("[0-9a-fA-F]{6}"))}?.let{Color.parseColor("#$it")}
    private fun paragraph():CharSequence{
        val end=if(text.endsWith("\n"))text.length-1 else text.length
        val out=SpannableStringBuilder(text,0,end)
        if(end>0 && justify!=Layout.Alignment.ALIGN_NORMAL)out.setSpan(AlignmentSpan.Standard(justify),0,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text=SpannableStringBuilder()
        return out
    }
    fun accept(p:XmlPullParser,e:Int){
        val name=p.name?:return
        if(e==2){
            val v=p.attr("val")
            when(name){
                "sp","pic","graphicFrame"->if(!word){
                    inShape=true;x=0f;y=0f;width=0f;height=0f;ref=null;holder="";text=SpannableStringBuilder()
                }
                "ph"->holder=p.attr("type")
                "off"->{x=p.attr("x").toFloatOrNull()?:0f;y=p.attr("y").toFloatOrNull()?:0f}
                "ext","extent"->if(p.attr("cx").isNotBlank()){
                    width=p.attr("cx").toFloatOrNull()?:0f;height=p.attr("cy").toFloatOrNull()?:0f
                }
                "blip"->ref=p.attr("embed").ifBlank{null}
                "tr"->if(word){inRow=true;cells=mutableListOf();fills=mutableListOf()}
                "tc"->if(word)fill=Color.WHITE
                "shd"->if(word)fill=rgb(p.attr("fill"))?:Color.WHITE
                "p"->{heading=0;justify=Layout.Alignment.ALIGN_NORMAL}
                "pStyle"->heading=when(v.lowercase()){
                    "title","heading1"->1
                    "heading2","heading3","subtitle"->2
                    else->0
                }
                "r"->{inRun=true;bold=false;italic=false;underline=false;size=1f;color=null}
                "rPr"->if(!word){
                    bold=p.attr("b")=="1";italic=p.attr("i")=="1";underline=p.attr("u")=="sng"
                    size=((p.attr("sz").toFloatOrNull()?:1600f)/1600f).coerceIn(.65f,4f)
                }
                "b"->bold=v !in listOf("0","false")
                "i"->italic=v !in listOf("0","false")
                "u"->underline=v!="none"
                "color","srgbClr"->if(inRun)color=rgb(v)
                "sz"->if(word)size=((v.toFloatOrNull()?:24f)/24f).coerceIn(.7f,4f)
                "jc","pPr"->if(name=="jc" || !word){
                    justify=when(if(word)v else p.attr("algn")){
                        "center","ctr"->Layout.Alignment.ALIGN_CENTER
                        "end","right","r"->Layout.Alignment.ALIGN_OPPOSITE
                        else->Layout.Alignment.ALIGN_NORMAL
                    }
                }
                "tab"->text.append('\t')
                "br","pageBreakBefore"->if(word && (name=="pageBreakBefore" || p.attr("type")=="page") && !inRow){
                    if(text.isNotEmpty())add(Block(listOf(paragraph()),startPage=pageBreak))
                    pageBreak=true
                }else text.append('\n')
                "t"->{
                    val value=p.nextText()
                    total+=value.length;require(total<=250000)
                    if(value.isEmpty())return
                    val start=text.length
                    text.append(value)
                    fun span(s:Any)=text.setSpan(s,start,text.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if(bold || heading>0 || holder.endsWith("Title",true))span(StyleSpan(Typeface.BOLD))
                    if(italic)span(StyleSpan(Typeface.ITALIC))
                    if(underline)span(UnderlineSpan())
                    color?.let{span(ForegroundColorSpan(it))}
                    val factor=when{
                        size!=1f->size
                        heading==1 || holder=="title" || holder=="ctrTitle"->1.7f
                        heading==2->1.35f
                        else->1f
                    }
                    if(factor!=1f)span(RelativeSizeSpan(factor))
                }
            }
        }else if(e==3)when(name){
            "r"->inRun=false
            "p"->if(word && !inRow){
                if(text.isNotEmpty() || ref==null && !pageBreak){
                    add(Block(listOf(paragraph()),startPage=pageBreak));pageBreak=false
                }
            }else text.append('\n')
            "tc"->if(word && inRow){cells+=paragraph();fills+=fill}
            "tr"->if(word && inRow){
                if(cells.isNotEmpty())add(Block(cells,startPage=pageBreak,fills=fills,grid=true))
                inRow=false;pageBreak=false
            }
            "drawing"->if(word && ref!=null){
                if(text.isNotEmpty() && !inRow){add(Block(listOf(paragraph()),startPage=pageBreak));pageBreak=false}
                add(Block(ref=ref,rect=RectF(0f,0f,width/12700,height/12700),startPage=pageBreak))
                pageBreak=false;ref=null;width=0f;height=0f
            }
            "sp","pic","graphicFrame"->if(inShape && !word){
                val body=paragraph()
                val rect=if(width>0 && height>0 && slideW>0 && slideH>0)RectF(x/slideW,y/slideH,(x+width)/slideW,(y+height)/slideH) else null
                if(body.isNotBlank() || ref!=null)add(Block(if(body.isBlank())emptyList() else listOf(body),ref,rect))
                inShape=false;ref=null
            }
        }
        require(text.length<=250000)
    }

    fun render(page:OfficePage1091,image:(String)->Bitmap?){
        val w=if(word)595 else 842
        val h=if(word)842 else (842*slideH/slideW).toInt().coerceIn(300,1000)
        val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{textSize=if(word)12f else 16f;color=Color.BLACK}
        val line=Paint().apply{color=0xff88949f.toInt();style=Paint.Style.STROKE;strokeWidth=.55f}
        var top=36
        val ink=mutableListOf<Ink108>()
        val draw=mutableListOf<(Canvas)->Unit>()
        fun flush(){
            if(draw.isNotEmpty())page(w,h,ink.toList()){canvas->draw.forEach{it(canvas)}}
            draw.clear();ink.clear();top=36
        }
        for(block in blocks){
            scannerReady108()
            if(block.startPage)flush()
            val box=if(word)null else block.rect?.takeIf{it.left in 0f.. .99f && it.top in 0f.. .99f && it.width()>.01f}
            val x=if(box!=null)(box.left*w).toInt() else 36
            val width=if(box!=null)min(w-x,(box.width()*w).toInt()) else w-72
            if(box!=null)top=(box.top*h).toInt()
            block.ref?.let{id->
                val requested=block.rect
                val iw=if(word)(requested?.width()?.roundToInt()?:0).takeIf{it>0}?.coerceAtMost(width)?:width else width
                val ih=when{
                    !word && box!=null->(box.height()*h).toInt().coerceIn(1,h-top)
                    word && requested!=null && requested.width()>0->(iw*requested.height()/requested.width()).toInt().coerceIn(1,h-72)
                    else->h-72
                }
                if(top+ih>h-36 && box==null)flush()
                val dest=RectF(x.toFloat(),top.toFloat(),(x+iw).toFloat(),(top+ih).toFloat())
                draw+={canvas->
                    val b=image(id)
                    if(b!=null)try{
                        val source=RectF(0f,0f,b.width.toFloat(),b.height.toFloat())
                        val m=Matrix().apply{setRectToRect(source,dest,Matrix.ScaleToFit.CENTER)}
                        canvas.drawBitmap(b,m,Paint(Paint.FILTER_BITMAP_FLAG))
                    }finally{b.recycle()}
                }
                top+=ih+5
            }
            if(block.cells.isEmpty())continue
            for(group in block.cells.indices.chunked(10)){
                val col=width/group.size
                val pad=if(block.grid)5 else 0
                val layouts=group.map{index->
                    val s=block.cells[index]
                    StaticLayout.Builder.obtain(s,0,s.length,paint,max(2,col-pad*2))
                        .setIncludePad(false).setLineSpacing(2f,1f).build()
                }
                val longest=layouts.maxOf{it.lineCount}
                var start=0
                while(start<longest){
                    val limit=h-72-2*pad
                    fun offset(l:StaticLayout,k:Int)=l.getLineTop(min(k,l.lineCount))
                    var end=start+1
                    while(end<longest && layouts.all{offset(it,end+1)-offset(it,start)<=limit})end++
                    val height=layouts.maxOf{offset(it,end)-offset(it,start)}+2*pad
                    if(top+height>h-(if(box==null)36 else 0))flush()
                    val y=top
                    for((j,l) in layouts.withIndex()){
                        val left=x+j*col
                        val base=offset(l,start)
                        val fill=block.fills.getOrNull(group[j])?:Color.WHITE
                        for(i in start until min(l.lineCount,end)){
                            val s=l.text.substring(l.getLineStart(i),l.getLineEnd(i)).trimEnd()
                            if(s.isNotEmpty())ink+=Ink108(s,(left+pad+l.getLineLeft(i))/w,
                                (y+pad+l.getLineTop(i)-base).toFloat()/h,(left+pad+l.getLineRight(i))/w,(y+pad+l.getLineBottom(i)-base).toFloat()/h)
                        }
                        draw+={c->
                            if(block.grid){
                                val r=RectF(left.toFloat(),y.toFloat(),(left+col).toFloat(),(y+height).toFloat())
                                c.drawRect(r,Paint().apply{color=fill});c.drawRect(r,line)
                            }
                            c.save();c.clipRect(left,y+pad,left+col,y+height-pad)
                            c.translate((left+pad).toFloat(),(y+pad-base).toFloat());l.draw(c);c.restore()
                        }
                    }
                    top+=height+if(block.grid)0 else 5
                    start=end
                }
            }
        }
        flush()
    }
}
