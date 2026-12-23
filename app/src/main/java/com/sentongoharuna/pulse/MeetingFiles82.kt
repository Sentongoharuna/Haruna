package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.*
import java.io.OutputStream
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.*
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

/** The host types and stores minutes on this device. The server only votes on the right to save. */
internal object Minutes82{
    private const val alias="du.private.minutes82"
    private fun prefs(c:Context)=c.duSharedPreferences("du.minutes82",Context.MODE_PRIVATE)
    private fun key():SecretKey{
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(alias,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    fun clear(c:Context){prefs(c).edit().clear().apply()}
    fun rows(c:Context):List<JSONObject>{
        val stored=prefs(c).getString("sealed",null) ?:return emptyList()
        val bytes=Base64.decode(stored,Base64.NO_WRAP)
        val decoded=Cipher.getInstance("AES/GCM/NoPadding").run{
            init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12)))
            doFinal(bytes,12,bytes.size-12)
        }
        val a=JSONArray(String(decoded,Charsets.UTF_8))
        return (0 until a.length()).map{a.getJSONObject(it)}
    }
    fun save(c:Context,note:String,count:Int){
        require(note.isNotBlank() && count>=2)
        val list=JSONArray().put(JSONObject().put("at",System.currentTimeMillis()).put("body",note.take(4000)).put("count",count))
        rows(c).take(11).forEach{list.put(it)}
        val secret=Cipher.getInstance("AES/GCM/NoPadding").run{
            init(Cipher.ENCRYPT_MODE,key());iv+doFinal(list.toString().toByteArray())
        }
        check(prefs(c).edit().putString("sealed",Base64.encodeToString(secret,Base64.NO_WRAP)).commit())
    }
}

internal class MeetingExport82(private val a:IslandLanCallActivity,private val say:(String)->Unit){
    private var pending:List<JSONObject> = emptyList()
    private var excel=false
    fun start(sheet:Boolean){
        val list=Reports81.rows(a)
        if(list.isEmpty()){say("Finish a meeting to export a report");return}
        pending=list;excel=sheet
        val type=if(sheet)"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" else "application/pdf"
        val name="DU-Meeting-Reports."+(if(sheet)"xlsx" else "pdf")
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(type).putExtra(Intent.EXTRA_TITLE,name),823)}.onFailure{pending=emptyList();say("Document picker unavailable")}
    }
    fun result(uri:Uri?){
        val rows=pending;pending=emptyList()
        if(uri==null || rows.isEmpty())return
        val sheet=excel
        Thread{
            val ok=runCatching{
                requireNotNull(a.contentResolver.openOutputStream(uri,"w")).use{output->
                    if(sheet)workbook(rows,output)else pdf(rows,output)
                }
            }.isSuccess
            a.runOnUiThread{say(if(ok)"Report saved" else "Could not write the report")}
        }.start()
    }
    companion object{
        private val headers=listOf("Ended (UTC)","Duration","Breaks","Data (MB)","Fallbacks","Restores")
        private fun fields(row:JSONObject):List<String>{
            val f=SimpleDateFormat("dd MMM yyyy HH:mm",Locale.UK).apply{timeZone=TimeZone.getTimeZone("UTC")}
            val b=row.getLong("bytes")
            return listOf(f.format(Date(row.getLong("at"))),Reports81.duration(row.getLong("elapsed")),
                row.getInt("interruptions").toString(),if(b<0)"N/A" else "%.3f".format(Locale.ROOT,b/1000000.0),
                row.getInt("pauses").toString(),row.optInt("restores").toString())
        }
        fun pdf(rows:List<JSONObject>,out:OutputStream){
            val doc=PdfDocument()
            try{
                val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create())
                val c=page.canvas
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                val dark=0xff0c2134.toInt();val teal=0xff087568.toInt();val grey=0xff46617a.toInt()
                fun box(x:Float,y:Float,w:Float,h:Float,color:Int){
                    p.color=color;c.drawRect(x,y,x+w,y+h,p)
                }
                fun line(t:String,x:Float,y:Float,sz:Float,color:Int,bold:Boolean=false){
                    p.color=color;p.textSize=sz;p.typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    c.drawText(t,x,y,p)
                }
                box(0f,0f,595f,143f,dark)
                line("DU CAMERA 89     /     PRIVATE REPORT",32f,42f,11f,0xff83e6ce.toInt(),true)
                line("Meeting performance",32f,84f,28f,Color.WHITE,true)
                line("This device   •   Latest "+rows.size+" meetings   •   Times in UTC",32f,115f,12f,0xffd0e4f0.toInt())
                val total=rows.sumOf{it.getLong("elapsed")}
                line("TOTAL DURATION",32f,180f,10f,grey,true);line(Reports81.duration(total),32f,207f,19f,teal,true)
                line("INTERRUPTIONS",230f,180f,10f,grey,true);line(rows.sumOf{it.getInt("interruptions")}.toString(),230f,207f,19f,teal,true)
                line("VIDEO RESTORES",410f,180f,10f,grey,true);line(rows.sumOf{it.optInt("restores")}.toString(),410f,207f,19f,teal,true)
                val x=floatArrayOf(38f,190f,274f,332f,414f,493f)
                box(30f,235f,535f,32f,teal)
                headers.forEachIndexed{i,v->line(v,x[i],255f,10f,Color.WHITE,true)}
                rows.forEachIndexed{i,r->
                    val y=267f+34f*i
                    if(i%2==0)box(30f,y,535f,34f,0xffedf5f8.toInt())
                    fields(r).forEachIndexed{j,v->line(v,x[j],y+22f,10.5f,dark)}
                }
                line("Data includes estimated uploads and downloads. Carrier totals may differ.",32f,715f,10.5f,grey)
                line("Breaks are connection interruptions. Fallbacks count automatic switches to audio.",32f,734f,10.5f,grey)
                line("Participant names, meeting minutes, media and messages are excluded.",32f,753f,10.5f,grey)
                box(32f,780f,530f,1f,0xffbed1de.toInt())
                line("DEVELOP UGANDA    /    DU CALL SERVER 5.1",32f,808f,10f,teal,true)
                doc.finishPage(page);doc.writeTo(out)
            }finally{doc.close()}
        }
        fun workbook(rows:List<JSONObject>,out:OutputStream){
            val main="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
            val rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
            val pack="http://schemas.openxmlformats.org/package/2006/relationships"
            val ct="application/vnd.openxmlformats-officedocument.spreadsheetml."
            ZipOutputStream(out).use{zip->
                fun part(name:String,s:String){
                    zip.putNextEntry(ZipEntry(name));zip.write(s.trimIndent().toByteArray(Charsets.UTF_8));zip.closeEntry()
                }
                part("[Content_Types].xml","""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="${ct}sheet.main+xml"/>
                    <Override PartName="/xl/worksheets/sheet1.xml" ContentType="${ct}worksheet+xml"/>
                    <Override PartName="/xl/styles.xml" ContentType="${ct}styles+xml"/></Types>""")
                part("_rels/.rels","""<Relationships xmlns="$pack"><Relationship Id="r1" Type="$rel/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
                part("xl/workbook.xml","""<workbook xmlns="$main" xmlns:r="$rel"><sheets><sheet name="Meeting performance" sheetId="1" r:id="r1"/></sheets></workbook>""")
                part("xl/_rels/workbook.xml.rels","""<Relationships xmlns="$pack">
                    <Relationship Id="r1" Type="$rel/worksheet" Target="worksheets/sheet1.xml"/>
                    <Relationship Id="r2" Type="$rel/styles" Target="styles.xml"/></Relationships>""")
                part("xl/styles.xml","""<styleSheet xmlns="$main">
                    <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><color rgb="FFFFFFFF"/><sz val="11"/><name val="Calibri"/></font></fonts>
                    <fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF08675D"/><bgColor indexed="64"/></patternFill></fill></fills>
                    <borders count="1"><border/></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                    <cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFill="1" applyFont="1"/><xf numFmtId="46" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>
                    <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>""")
                val sheet=StringBuilder("""<worksheet xmlns="$main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>
                    <cols><col min="1" max="1" width="26" customWidth="1"/><col min="2" max="6" width="17" customWidth="1"/></cols><sheetData>""")
                for(i in 0..rows.size){
                    val row=rows.getOrNull(i-1);val values=if(row==null)headers else fields(row)
                    sheet.append("""<row r="${i+1}" ht="22" customHeight="1">""")
                    for((col,value) in values.withIndex()){
                        val ref=('A'+col).toString()+(i+1)
                        if(row==null || col==0 || value=="N/A")sheet.append("""<c r="$ref" s="${if(row==null)1 else 0}" t="inlineStr"><is><t>$value</t></is></c>""")
                        else if(col==1)sheet.append("""<c r="$ref" s="2"><v>${row.getLong("elapsed")/86400000.0}</v></c>""")
                        else sheet.append("""<c r="$ref"><v>$value</v></c>""")
                    }
                    sheet.append("</row>")
                }
                sheet.append("""</sheetData><autoFilter ref="A1:F${rows.size+1}"/></worksheet>""")
                part("xl/worksheets/sheet1.xml",sheet.toString())
            }
        }
    }
}
