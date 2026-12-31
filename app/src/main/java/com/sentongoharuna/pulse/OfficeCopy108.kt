package com.sentongoharuna.pulse

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal enum class ScanOutput108(val label:String,val ext:String,val mime:String){
    PDF("A4 PDF","pdf","application/pdf"),
    SEARCH("Searchable PDF","pdf","application/pdf"),
    WORD("Word","docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    TABLE("Excel","xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    TEXT("Plain text","txt","text/plain"),
    SLIDES("PowerPoint","pptx","application/vnd.openxmlformats-officedocument.presentationml.presentation"),
    JPEG("JPG pages","zip","application/zip")
}

/** Write one OCR result at a time. Text is always literal, including cells beginning with '='. */
internal object OfficeCopy108 {
    private const val rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val sheet="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private fun xml(s:String)=s.filter{it.code>=32 || it in "\n\t\r"}.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
    fun parse(text:String)=text.lineSequence().filter{it.isNotBlank()}.mapIndexed{i,line->
        val cells=line.split(Regex("  [|]  |\t"))
        val kind=when{
            cells.size>1->"Row"
            i==0 && line.length<95->"Title"
            line.length<74 && line.any{it.isLetter()} && line.uppercase()==line->"Heading"
            else->"Paragraph"
        }
        Segment108(kind,line,if(cells.size>1)cells else emptyList())
    }.toList()

    fun write(out:File,kind:ScanOutput108,count:Int,size:Int=12,alignment:String="left",photo:Raster108?=null,page:(Int)->List<Segment108>){
        require(count>0 && alignment in listOf("left","center","right") && size in 8..36)
        if(kind==ScanOutput108.TEXT){
            out.bufferedWriter().use{writer->
                repeat(count){i->
                    if(i>0)writer.write("\n\u000c\n")
                    writer.write(page(i).joinToString("\n\n"){it.text})
                }
            }
            return
        }
        val table=kind==ScanOutput108.TABLE
        require(table || kind==ScanOutput108.WORD)
        ZipOutputStream(out.outputStream().buffered()).use{zip->
            val writer=zip.bufferedWriter()
            fun emit(s:String){writer.write(s)}
            fun entry(name:String,body:String){
                writer.flush()
                zip.putNextEntry(ZipEntry(name))
                emit("<?xml version=\"1.0\" encoding=\"UTF-8\"?>$body")
            }
            fun relationships(type:String,path:String)="""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="$rel/$type" Target="$path"/></Relationships>"""
            val root=if(table)"xl/workbook.xml" else "word/document.xml"
            val extra=if(photo!=null)"""<Default Extension="jpg" ContentType="image/jpeg"/>""" else if(table)"""<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" else ""
            entry("[Content_Types].xml","""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/$root" ContentType="${kind.mime}.main+xml"/>$extra</Types>""")
            entry("_rels/.rels",relationships("officeDocument",root))
            if(table){
                entry(root,"""<workbook xmlns="$sheet" xmlns:r="$rel"><sheets><sheet name="Scans" sheetId="1" r:id="rId1"/></sheets></workbook>""")
                entry("xl/_rels/workbook.xml.rels",relationships("worksheet","worksheets/sheet1.xml"))
                entry("xl/worksheets/sheet1.xml","""<worksheet xmlns="$sheet"><sheetFormatPr defaultColWidth="24" defaultRowHeight="17"/><sheetData>""")
                var rows=0
                fun row(values:List<String>){
                    require(++rows<=1048576 && values.size<=16384)
                    emit("<row>")
                    values.forEach{
                        require(it.length<=32767)
                        emit("""<c t="inlineStr"><is><t xml:space="preserve">${xml(it)}</t></is></c>""")
                    }
                    emit("</row>")
                }
                row(listOf("Page","Type","Content"))
                repeat(count){i->page(i).forEach{p->row(listOf((i+1).toString(),p.kind)+p.cells.ifEmpty{listOf(p.text)})}}
                emit("</sheetData></worksheet>")
            }else{
                if(photo!=null){
                    entry("word/_rels/document.xml.rels",relationships("image","media/page.jpg"))
                    writer.flush()
                    zip.putNextEntry(ZipEntry("word/media/page.jpg"))
                    zip.write(photo.jpeg)
                }
                entry(root,"""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
                if(photo!=null){
                    val scale=minOf(6000000.0/photo.w,8900000.0/photo.h)
                    val w=(photo.w*scale).toInt();val h=(photo.h*scale).toInt()
                    emit("""<w:p><w:r><w:drawing xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="$rel" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><wp:inline>
                     <wp:extent cx="$w" cy="$h"/><wp:docPr id="1" name="Source page"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic>
                     <pic:nvPicPr><pic:cNvPr id="1" name="Page"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="rId1"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
                     <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$w" cy="$h"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
                     </pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p><w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
                fun para(text:String,heading:Boolean=false){
                    val bold=if(heading)"<w:b/>" else ""
                    val pts=if(heading)size+4 else size
                    emit("""<w:p><w:pPr><w:spacing w:after="140"/><w:jc w:val="$alignment"/></w:pPr><w:r><w:rPr>$bold<w:sz w:val="${pts*2}"/></w:rPr><w:t xml:space="preserve">${xml(text)}</w:t></w:r></w:p>""")
                }
                repeat(count){i->
                    if(i>0)emit("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                    val parts=page(i)
                    var columns=0
                    for(p in parts){
                        if(columns!=p.cells.size){
                            if(columns>0)emit("</w:tbl>")
                            columns=p.cells.size
                            if(columns>0){
                                emit("""<w:tbl><w:tblPr><w:tblW w:w="5000" w:type="pct"/><w:tblBorders>""")
                                for(side in listOf("top","bottom","left","right","insideH","insideV"))emit("""<w:$side w:val="single" w:sz="4" w:color="78909C"/>""")
                                emit("</w:tblBorders></w:tblPr><w:tblGrid>")
                                repeat(columns){emit("""<w:gridCol w:w="${9826/columns}"/>""")}
                                emit("</w:tblGrid>")
                            }
                        }
                        if(columns==0)para(p.text,p.kind in listOf("Title","Heading","Subheading"))
                        else{
                            emit("<w:tr>")
                            p.cells.forEach{emit("<w:tc>");para(it);emit("</w:tc>")}
                            emit("</w:tr>")
                        }
                    }
                    if(columns>0)emit("</w:tbl>")
                }
                emit("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1040" w:right="1040" w:bottom="1040" w:left="1040" w:header="500" w:footer="500" w:gutter="0"/></w:sectPr></w:body></w:document>""")
            }
            writer.flush()
        }
    }
}
