package com.sentongoharuna.pulse

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A fixed canvas, one movable, uncropped picture per slide. No external relationships. */
internal object ScanSlides109 {
    private const val rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val ns="""xmlns:r="$rel" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main""""
    private const val group="""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/>"""
    private const val map="""<p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>"""
    private fun theme():String{
        val colors="dk1 lt1 dk2 lt2 accent1 accent2 accent3 accent4 accent5 accent6 hlink folHlink".split(" ")
            .zip("000000 FFFFFF 18242C F8F8F8 FFB900 903040 00A878 115599 776611 884499 0066BB 663388".split(" "))
            .joinToString(""){(id,rgb)->"""<$id><srgbClr val="$rgb"/></$id>"""}
        val fonts="""<latin typeface="Arial"/><ea typeface=""/><cs typeface=""/>"""
        val fill="""<solidFill><schemeClr val="phClr"/></solidFill>"""
        return """<theme xmlns="http://schemas.openxmlformats.org/drawingml/2006/main" name="DU"><themeElements>
        <clrScheme name="DU">$colors</clrScheme><fontScheme name="DU"><majorFont>$fonts</majorFont><minorFont>$fonts</minorFont></fontScheme>
        <fmtScheme name="DU"><fillStyleLst>${fill.repeat(3)}</fillStyleLst><lnStyleLst>${"<ln>$fill</ln>".repeat(3)}</lnStyleLst><effectStyleLst>${"<effectStyle><effectLst/></effectStyle>".repeat(3)}</effectStyleLst><bgFillStyleLst>${fill.repeat(3)}</bgFillStyleLst></fmtScheme></themeElements></theme>"""
    }
    fun write(out:File,n:Int,load:(Int)->Raster108){
        require(n in 1..10000)
        ZipOutputStream(out.outputStream().buffered()).use{zip->
            fun put(name:String,data:ByteArray){
                zip.putNextEntry(ZipEntry(name));zip.write(data);zip.closeEntry()
            }
            fun xml(name:String,s:String)=put(name,s.toByteArray())
            fun links(vararg data:Pair<String,String>)=data.mapIndexed{i,(kind,target)->
                """<Relationship Id="r${i+1}" Type="$rel/$kind" Target="$target"/>"""
            }.joinToString("", """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""","</Relationships>")
            fun type(file:String,kind:String) = """<Override PartName="/ppt/$file.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.$kind+xml"/>"""
            val ids=1..n
            xml("[Content_Types].xml","""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="jpg" ContentType="image/jpeg"/><Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""" +
                type("presentation","presentation.main")+type("slideMasters/slideMaster1","slideMaster")+type("slideLayouts/slideLayout1","slideLayout")+ids.joinToString(""){type("slides/slide$it","slide")}+"</Types>")
            xml("_rels/.rels",links("officeDocument" to "ppt/presentation.xml"))
            xml("ppt/theme/theme1.xml",theme())
            xml("ppt/slideMasters/slideMaster1.xml","""<p:sldMaster $ns><p:cSld><p:spTree>$group</p:spTree></p:cSld>$map<p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="r1"/></p:sldLayoutIdLst></p:sldMaster>""")
            xml("ppt/slideMasters/_rels/slideMaster1.xml.rels",links("slideLayout" to "../slideLayouts/slideLayout1.xml","theme" to "../theme/theme1.xml"))
            val master="slideMaster" to "../slideMasters/slideMaster1.xml"
            xml("ppt/slideLayouts/slideLayout1.xml","""<p:sldLayout $ns type="blank" preserve="1"><p:cSld name="Blank"><p:spTree>$group</p:spTree></p:cSld></p:sldLayout>""")
            xml("ppt/slideLayouts/_rels/slideLayout1.xml.rels",links(master))
            xml("ppt/_rels/presentation.xml.rels",links("slideMaster" to "slideMasters/slideMaster1.xml",*ids.map{"slide" to "slides/slide$it.xml"}.toTypedArray()))
            var w=12192000;var h=6858000
            for(i in ids){
                val image=load(i-1)
                if(i==1 && image.h>image.w){w=7560000;h=10692000}
                val scale=minOf(w.toDouble()/image.w,h.toDouble()/image.h)
                val cx=(image.w*scale).toInt();val cy=(image.h*scale).toInt()
                put("ppt/media/page$i.jpg",image.jpeg)
                xml("ppt/slides/_rels/slide$i.xml.rels",links("slideLayout" to "../slideLayouts/slideLayout1.xml","image" to "../media/page$i.jpg"))
                xml("ppt/slides/slide$i.xml","""<p:sld $ns><p:cSld><p:spTree>$group<p:pic>
                <p:nvPicPr><p:cNvPr id="2" name="Page $i"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>
                <p:blipFill><a:blip r:embed="r2"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
                <p:spPr><a:xfrm><a:off x="${(w-cx)/2}" y="${(h-cy)/2}"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
                </p:pic></p:spTree></p:cSld></p:sld>""")
            }
            val slides=ids.joinToString(""){"""<p:sldId id="${it+255}" r:id="r${it+1}"/>"""}
            xml("ppt/presentation.xml","""<p:presentation $ns><p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="r1"/></p:sldMasterIdLst><p:sldIdLst>$slides</p:sldIdLst><p:sldSz cx="$w" cy="$h"/><p:notesSz cx="6858000" cy="9144000"/></p:presentation>""")
        }
    }
}
