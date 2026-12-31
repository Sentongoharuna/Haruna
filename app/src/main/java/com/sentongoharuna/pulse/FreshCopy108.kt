package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.text.*
import android.view.*
import android.widget.*
import java.io.File

/** The text copy is separate from the photograph, signatures, marks and scan library. */
internal object FreshCopy108 {
    fun paragraphs(words:List<Ink108>,fallback:String):String {
        if(words.isEmpty())return fallback
        return ScanLayout108.analyse(words).parts.joinToString("\n\n"){it.text}.ifBlank{fallback}
    }
    fun pdf(out:File,text:String,alignment:Layout.Alignment,size:Int){
        scannerReady108()
        require(text.isNotBlank() && text.length<=75000)
        val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
            typeface=Typeface.SERIF;textSize=size.toFloat();color=Color.BLACK
        }
        val layout=StaticLayout.Builder.obtain(text,0,text.length,paint,495)
            .setAlignment(alignment).setLineSpacing(2f,1.15f).setIncludePad(false).build()
        val pages=mutableListOf<IntRange>()
        var line=0
        while(line<layout.lineCount){
            scannerReady108()
            val top=layout.getLineTop(line)
            var end=line+1
            while(end<layout.lineCount && layout.getLineBottom(end)-top<=732)end++
            pages+=line until end
            line=end
        }
        // Use the scanner's searchable writer. Keep just one printable page in memory.
        val plan=PdfPlan108("DU text copy",bookmarks=false,numbering="")
        ScanPdf108(plan).save(out,pages.size,byteArrayOf(),::scannerReady108){index->
            val lines=pages[index]
            val top=layout.getLineTop(lines.first)
            val sheet=Bitmap.createBitmap(1785,2526,Bitmap.Config.ARGB_8888)
            try{
                with(Canvas(sheet)){
                    drawColor(Color.WHITE)
                    scale(3f,3f)
                    translate(50f,50f)
                    clipRect(0,0,495,layout.getLineBottom(lines.last)-top)
                    translate(0f,-top.toFloat())
                    layout.draw(this)
                }
                val positions=lines.mapNotNull{i->
                    val words=text.substring(layout.getLineStart(i),layout.getLineEnd(i)).trimEnd()
                    if(words.isEmpty())null else Ink108(words,
                        (50+layout.getLineLeft(i))/595f,(50+layout.getLineTop(i)-top)/842f,
                        (50+layout.getLineRight(i))/595f,(50+layout.getLineBottom(i)-top)/842f)
                }
                scannerReady108()
                PdfSheet108(ScanFiles108.encode(sheet,96),positions,"Page ${index+1}")
            }finally{sheet.recycle()}
        }
    }

    fun review(c:Context,initial:String,doubt:Int?,export:(String,Layout.Alignment,Int,ScanOutput108)->Unit){
        val body=c.row76(true).apply{setBackgroundColor(base108);pad76(12,10)}
        val dialog=AlertDialog.Builder(c,android.R.style.Theme_Material_Dialog_Alert).setView(body).create()
        val input=EditText(c).apply{
            isSaveEnabled=false
            setText(initial);typeface=Typeface.SERIF;gravity=Gravity.TOP or Gravity.START
            setBackgroundColor(Color.WHITE);setTextColor(0xff17202b.toInt());pad76(20,20)
            setLineSpacing(2f,1.15f);setHorizontallyScrolling(false)
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSelection(0)
        }
        body.add76(c.type76("New document",19,Color.WHITE,true),-1,36)
        val note=if(doubt==null)"Edited copy" else "Offline OCR · $doubt uncertain spans"
        body.add76(c.type76("$note. Check all wording. This copy contains text only.",13,cool108).apply{maxLines=3},-1,56)
        body.add76(input,-1,0,1f)
        var align=Layout.Alignment.ALIGN_NORMAL
        var size=13
        val tools=c.row76()
        val actions=c.row76()
        fun key(row:LinearLayout,name:String,action:(TextView)->Unit){
            val k=c.type76(name,14,if(name=="Save PDF")base108 else Color.WHITE,true)
            k.gravity=Gravity.CENTER;k.background=c.shape76(if(name=="Save PDF")honey108 else panel108,0,12)
            k.setOnClickListener{action(k)}
            row.add76(k,0,46,1f,3)
        }
        key(tools,"Align left"){
            align=when(align){
                Layout.Alignment.ALIGN_NORMAL->Layout.Alignment.ALIGN_CENTER
                Layout.Alignment.ALIGN_CENTER->Layout.Alignment.ALIGN_OPPOSITE
                else->Layout.Alignment.ALIGN_NORMAL
            }
            it.text=when(align){Layout.Alignment.ALIGN_CENTER->"Centred";Layout.Alignment.ALIGN_OPPOSITE->"Right";else->"Align left"}
            input.gravity=Gravity.TOP or when(align){Layout.Alignment.ALIGN_CENTER->Gravity.CENTER_HORIZONTAL;Layout.Alignment.ALIGN_OPPOSITE->Gravity.END;else->Gravity.START}
        }
        input.textSize=16f
        key(tools,"13 pt"){
            size=when(size){13->16;16->11;else->13}
            it.text="$size pt";input.textSize=size+3f
        }
        body.add76(tools)
        fun close(){
            if(input.text.toString()==initial)dialog.dismiss()
            else AlertDialog.Builder(c).setMessage("Discard changes to this text copy?")
                .setPositiveButton("Discard"){_,_->dialog.dismiss()}.setNegativeButton("Keep editing",null).show()
        }
        fun save(kind:ScanOutput108){
            val edited=input.text.toString()
            when{
                edited.isBlank()->input.error="Enter some text"
                edited.length>75000 || edited.count{it=='\n'}>1800->input.error="Limit this copy to 75,000 characters and 1,800 line breaks"
                ScanPixels108.busy()->input.error="Paused for recording"
                else->{dialog.dismiss();export(edited,align,size,kind)}
            }
        }
        val formats=c.row76()
        key(formats,"Word"){save(ScanOutput108.WORD)}
        key(formats,"Excel"){save(ScanOutput108.TABLE)}
        key(formats,"TXT"){save(ScanOutput108.TEXT)}
        body.add76(formats)
        key(actions,"Back"){close()}
        key(actions,"Save PDF"){save(ScanOutput108.PDF)}
        body.add76(actions)
        dialog.setCancelable(false)
        dialog.setOnKeyListener{_,code,e->
            if(code!=KeyEvent.KEYCODE_BACK)false else{if(e.action==KeyEvent.ACTION_UP)close();true}
        }
        dialog.show()
        dialog.window?.apply{
            setLayout(-1,-1);setBackgroundDrawableResource(android.R.color.transparent)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        }
    }
}
