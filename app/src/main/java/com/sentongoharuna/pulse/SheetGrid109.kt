package com.sentongoharuna.pulse

import android.graphics.*
import android.text.*

/** Split worksheets into column groups and paginate wrapped cells by row.
 * Coordinates for the PDF text layer come from the very same line layouts. */
internal object SheetGrid109 {
    data class Cell(val text:String,val style:CellStyle1091.Style?,val number:Boolean)
    fun print(rows:List<Map<Int,Cell>>,widths:Map<Int,Float>,paint:TextPaint,
              page:(Int,Int,List<Ink108>,(Canvas)->Unit)->Unit){
        val width=842;val height=595
        val line=Paint().apply{color=0xff919aa5.toInt();strokeWidth=.55f;style=Paint.Style.STROKE}
        val columns=rows.flatMap{it.keys}.distinct().sorted()
        val first=columns.firstOrNull()?:return
        val last=columns.last()
        val groups=if(last-first<60)(first..last).toList().chunked(6) else columns.chunked(6)
        require(groups.size<=250 && groups.size.toLong()*rows.size<=250000)
        for(group in groups){
            val weights=group.map{widths[it]?:14f}
            val offsets=IntArray(group.size+1){i->((width-64)*weights.take(i).sum()/weights.sum()).toInt()}
            var top=32
            val words=mutableListOf<Ink108>()
            val cells=mutableListOf<(Canvas)->Unit>()
            fun flush(){
                if(cells.isEmpty())return
                page(width,height,words.toList()){c->cells.forEach{it(c)}}
                cells.clear();words.clear();top=32
            }
            for(row in rows){
                scannerReady108()
                val layouts=group.mapIndexed{index,col->
                    val cell=row[col]
                    val value=cell?.text.orEmpty()
                    val font=TextPaint(paint).apply{
                        color=cell?.style?.ink?:Color.BLACK
                        isFakeBoldText=cell?.style?.bold==true
                    }
                    val alignment=when(cell?.style?.align){
                        "center"->Layout.Alignment.ALIGN_CENTER
                        "right"->Layout.Alignment.ALIGN_OPPOSITE
                        "left"->Layout.Alignment.ALIGN_NORMAL
                        else->if(cell?.number==true)Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    }
                    val colWidth=offsets[index+1]-offsets[index]
                    StaticLayout.Builder.obtain(value,0,value.length,font,maxOf(8,colWidth-12)).setAlignment(alignment).setIncludePad(false).build()
                }
                val heightNeeded=layouts.maxOf{it.height}+12
                if(top+heightNeeded>height-32)flush()
                val count=layouts.maxOf{it.lineCount}
                var start=0
                while(start<count){
                    val end=minOf(count,start+35)
                    val block=layouts.maxOf{l->
                        l.getLineTop(minOf(end,l.lineCount))-l.getLineTop(minOf(start,l.lineCount))
                    }+12
                    if(top+block>height-32)flush()
                    val y=top
                    for((index,l) in layouts.withIndex()){
                        val x=32+offsets[index]
                        val colWidth=offsets[index+1]-offsets[index]
                        val background=row[group[index]]?.style?.paper
                        val base=l.getLineTop(minOf(start,l.lineCount))
                        for(i in start until minOf(end,l.lineCount)){
                            val value=l.text.substring(l.getLineStart(i),l.getLineEnd(i)).trimEnd()
                            if(value.isNotBlank())words+=Ink108(value,(x+6+l.getLineLeft(i))/width,
                                (y+6f+l.getLineTop(i)-base)/height,(x+6+l.getLineRight(i))/width,
                                (y+6f+l.getLineBottom(i)-base)/height)
                        }
                        cells+={c->
                            if(background!=null)c.drawRect(x.toFloat(),y.toFloat(),(x+colWidth).toFloat(),(y+block).toFloat(),Paint().apply{color=background})
                            c.drawRect(x.toFloat(),y.toFloat(),(x+colWidth).toFloat(),(y+block).toFloat(),line)
                            c.save()
                            c.clipRect(x,y+6,x+colWidth,y+block-6)
                            c.translate(x+6f,y+6f-base)
                            l.draw(c)
                            c.restore()
                        }
                    }
                    top+=block
                    start=end
                }
            }
            flush()
        }
    }
}
