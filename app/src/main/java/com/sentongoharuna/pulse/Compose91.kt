package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.MediaStore
import android.widget.*
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.concurrent.Executors

internal object Compose91 {
    fun sample(w:Int,h:Int,edge:Int):Int {
        require(w in 1..100000 && h in 1..100000 && edge in 256..2048)
        var n=1
        while(maxOf(w,h)>edge*n)n*=2
        return n
    }
    fun options(input:String):List<String>{
        val lines=input.split('|').map{it.trim()}
        return if(lines.size in 3..7 && lines.all{it.length in 1..120} &&
            lines.drop(1).distinctBy{it.lowercase()}.size==lines.size-1)lines else emptyList()
    }
    fun swipe(dx:Float,dy:Float,width:Int)=dx>=width && kotlin.math.abs(dy)<dx/2
    fun phoneKey(s:String):String {
        if(!Regex("[+]?[- ().0-9]+").matches(s.trim()))return ""
        return s.filter(Char::isDigit).takeIf{it.length in 7..15}?.let{if(s.trim().startsWith("+"))"+$it" else it}.orEmpty()
    }
}

/** Bound each capture to the conversation that opened the picker. */
internal class Scan91(private val a:Activity, private val destination:()->String,
    private val attach:(JSONObject,File)->Unit){
    private val work=Executors.newSingleThreadExecutor()
    private var target=""
    private var pending:File?=null
    private val pages=mutableListOf<File>()
    private val originals=mutableMapOf<File,File>()
    private val corrections=mutableMapOf<File,String>()
    private fun remove(i:Int){
        val file=pages.removeAt(i)
        corrections.remove(file)
        originals.remove(file)?.delete()
        file.delete()
    }
    private fun replace(i:Int,old:File,out:File,text:String?=null){
        if(pages.getOrNull(i)!=old){out.delete();return}
        val parent=originals.remove(old)
        originals[out]=parent?:old
        corrections.remove(old)
        if(parent!=null)old.delete()
        if(text!=null)corrections[out]=text
        pages[i]=out
        arrange()
    }
    private var busy=false
    private var document=false
    private var revision=0
    private fun tell(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun valid()=target.isNotEmpty()&&destination()==target&&!a.isDestroyed&&!a.isFinishing
    fun clear(){
        revision++
        pending?.delete();pending=null
        pages.forEach{it.delete()};pages.clear()
        originals.values.forEach{it.delete()};originals.clear();corrections.clear()
        target="";busy=false
    }
    fun close(){clear();work.shutdown()}
    fun begin(pdf:Boolean){
        if(busy)return
        clear()
        document=pdf
        target=destination()
        if(pdf)source() else pick()
    }
    private fun source(){
        if(!valid()){clear();return}
        val actions=mutableListOf("Take page photo","Choose page image")
        if(pages.size==8)actions.clear()
        if(pages.isNotEmpty())actions.addAll(listOf("Review last page","Remove last page","Create PDF"))
        if(pages.isNotEmpty()&&Glass93.on(a))actions.add(0,"Edit and arrange pages")
        AlertDialog.Builder(a).setTitle("Scan to PDF · "+pages.size+" / 8 pages")
            .setItems(actions.toTypedArray()){_,n->
                when(actions[n]){
                    "Take page photo"->capture()
                    "Choose page image"->pick()
                    "Review last page"->review()
                    "Remove last page"->{remove(pages.lastIndex);source()}
                    "Edit and arrange pages"->arrange()
                    "Create PDF"->pdf()
                }
            }.setNegativeButton("Discard"){_,_->clear()}.setOnCancelListener{clear()}.show()
    }
    private fun capture(){
        if(a.checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            a.requestPermissions(arrayOf(android.Manifest.permission.CAMERA),9103);return
        }
        runCatching{
            val dir=File(a.cacheDir,"scans91").apply{mkdirs()}
            val f=File.createTempFile("page-",".jpg",dir)
            pending=f
            val u=FileProvider.getUriForFile(a,a.packageName+".camera.report",f)
            val i=Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,u)
                .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            i.clipData=ClipData.newRawUri("Page",u)
            a.startActivityForResult(i,9101)
        }.onFailure{pending?.delete();pending=null;tell("Camera unavailable. Choose an image instead.");source()}
    }
    fun permission(granted:Boolean){if(granted&&valid())capture() else if(valid())source()}
    private fun pick(){
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),9102)}
            .onFailure{tell("Image picker unavailable");clear()}
    }
    fun result(code:Int,ok:Boolean,uri:Uri?){
        val photo=pending;pending=null
        if(!valid()){photo?.delete();clear();return}
        if(!ok || (code==9101 && photo==null) || (code==9102 && uri?.scheme!="content")){
            photo?.delete();if(document)source() else clear();return
        }
        if(document)prepare(photo,uri,1700,87)
        else AlertDialog.Builder(a).setTitle("Send a JPEG copy")
            .setItems(arrayOf("Low data · up to 960 px","Detail · up to 1920 px")){_,n->
                prepare(null,uri,if(n==0)960 else 1920,if(n==0)72 else 89)
            }.setNegativeButton("Cancel"){_,_->clear()}.setOnCancelListener{clear()}.show()
    }
    private fun produce(suffix:String,make:(File)->Unit,ready:(File)->Unit){
        if(!valid()||busy)return
        busy=true
        val token=revision
        work.execute{
            var temp:File?=null
            val made=runCatching{
                val f=File.createTempFile("send86-",suffix,a.cacheDir)
                temp=f
                make(f)
                require(f.length() in 1L..268435456L)
                f
            }.getOrNull()
            a.runOnUiThread{
                if(token!=revision||!valid()){temp?.delete();return@runOnUiThread}
                busy=false
                if(made!=null)ready(made) else{
                    temp?.delete();tell("Cannot prepare this file. Check the image and available storage.")
                    if(document)source() else clear()
                }
            }
        }
    }
    private fun prepare(photo:File?,uri:Uri?,edge:Int,quality:Int){
        fun stream():InputStream=photo?.inputStream()?:requireNotNull(a.contentResolver.openInputStream(requireNotNull(uri)))
        produce(".jpg",{out->
            try{
                val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                stream().use{BitmapFactory.decodeStream(it,null,opt)}
                opt.inSampleSize=Compose91.sample(opt.outWidth,opt.outHeight,edge)
                opt.inJustDecodeBounds=false
                val exif=runCatching{stream().use{ExifInterface(it)}}.getOrNull()
                val raw=requireNotNull(stream().use{BitmapFactory.decodeStream(it,null,opt)})
                val m=Matrix()
                if(exif?.isFlipped==true)m.postScale(-1f,1f)
                m.postRotate((exif?.rotationDegrees?:0).toFloat())
                val bmp=Bitmap.createBitmap(raw,0,0,raw.width,raw.height,m,true)
                if(raw!==bmp)raw.recycle()
                try{out.outputStream().use{check(bmp.compress(Bitmap.CompressFormat.JPEG,quality,it))}}
                finally{bmp.recycle()}
            }finally{photo?.delete()}
        }){file->pages.add(file);review()}
    }
    private fun review(){
        val f=pages.last()
        val view=ImageView(a).apply{
            setImageBitmap(BitmapFactory.decodeFile(f.path,BitmapFactory.Options().apply{inSampleSize=2}))
            adjustViewBounds=true;maxHeight=a.resources.displayMetrics.heightPixels/2
        }
        val d=AlertDialog.Builder(a).setTitle((if(document)"Page "+pages.size else "JPEG copy")+" · "+android.text.format.Formatter.formatFileSize(a,f.length()))
            .setView(view).setOnCancelListener{if(document)source() else clear()}
        if(document)d.setPositiveButton("Keep page"){_,_->source()}.setNegativeButton("Remove"){_,_->remove(pages.lastIndex);source()}
        else d.setPositiveButton("Send copy"){_,_->deliver(f,"Photo.jpg","image/jpeg")}.setNegativeButton("Cancel"){_,_->clear()}
        d.show()
    }
    private fun correct(i:Int,file:File){
        val token=revision
        fun current()=valid()&&token==revision&&pages.getOrNull(i)==file
        fun edit(text:String){
            if(!current())return
            val field=EditText(a).apply{
                hint="Type or correct the page text"
                contentDescription="Page text"
                minLines=4;maxLines=10
                setText(text)
                setHorizontallyScrolling(false)
                setSingleLine(false)
                isSaveEnabled=false
                if(android.os.Build.VERSION.SDK_INT>=26)importantForAutofill=android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            }
            val box=a.row76(true).apply{pad76(15);add76(field)}
            val d=AlertDialog.Builder(a).setTitle("Edit page "+(i+1))
                .setMessage("Check every line. Replace converts this page to plain text. Photos, signatures and original formatting are omitted. Restore original is available before sending.")
                .setView(box).setPositiveButton("Replace page",null)
                .setNegativeButton("Back"){_,_->if(current())arrange()}
                .setOnCancelListener{if(current())arrange()}.create()
            d.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            d.show()
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                if(!current()){d.dismiss();return@setOnClickListener}
                val value=field.text.toString().trim()
                if(Paper11.layout(value)==null){field.error="Enter text that fits on one page. Shorten long passages.";return@setOnClickListener}
                d.dismiss()
                produce(".jpg",{Paper11.page(value,it)}){replace(i,file,it,value)}
            }
        }
        corrections[file]?.let{edit(it);return}
        if(busy)return
        busy=true
        tell("Reading printed text on this phone")
        work.execute{
            val value=runCatching{Paper11.read(file)}.getOrNull()
            a.runOnUiThread{
                if(token!=revision)return@runOnUiThread
                busy=false
                if(!current())return@runOnUiThread
                if(value.isNullOrBlank())tell("No text recognised. Enter the text manually or go back.")
                edit(value.orEmpty())
            }
        }
    }
    private fun arrange(){
        if(!valid()){clear();return}
        AlertDialog.Builder(a).setTitle("Choose a page").setNegativeButton("Back"){_,_->source()}
            .setOnCancelListener{source()}.setItems(pages.indices.map{"Page ${it+1}"}.toTypedArray()){_,i->
            if(!valid()||i !in pages.indices)return@setItems
            val original=pages[i]
            val actions=mutableListOf("Rotate right","Rotate left","Trim margins 5%","Black and white")
            actions.add(0,"Read and edit text")
            if(original in originals)actions.add("Restore original")
            if(i>0)actions.add("Move earlier")
            if(i<pages.lastIndex)actions.add("Move later")
            actions.add("Remove page")
            val preview=ImageView(a).apply{
                setImageBitmap(BitmapFactory.decodeFile(original.path,BitmapFactory.Options().apply{inSampleSize=3}))
                adjustViewBounds=true;maxHeight=a.resources.displayMetrics.heightPixels/3
            }
            val box=a.row76(true).apply{background=Glass93.panel(a);pad76(8);add76(preview)}
            val dialog=AlertDialog.Builder(a).setTitle("Page ${i+1} of ${pages.size}")
                .setView(ScrollView(a).apply{addView(box)})
                .setNegativeButton("Back"){_,_->source()}.setOnCancelListener{source()}.create()
            for(action in actions)box.add76(a.btn76(action){
                dialog.dismiss()
                if(valid()&&pages.getOrNull(i)==original)when(action){
                    "Read and edit text"->correct(i,original)
                    "Restore original"->{
                        pages[i]=originals.remove(original)?:original
                        corrections.remove(original)
                        if(pages[i]!=original)original.delete()
                        arrange()
                    }
                    "Remove page"->{remove(i);source()}
                    "Move earlier","Move later"->{java.util.Collections.swap(pages,i,i+if(action=="Move earlier")-1 else 1);arrange()}
                    else->produce(".jpg",{out->
                        val b=requireNotNull(BitmapFactory.decodeFile(original.path))
                        val result=when(action){
                            "Trim margins 5%"->Bitmap.createBitmap(b,b.width/20,b.height/20,b.width-2*(b.width/20),b.height-2*(b.height/20))
                            "Black and white"->Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888).also{
                                val paint=Paint().apply{colorFilter=ColorMatrixColorFilter(ColorMatrix().apply{setSaturation(0f)})}
                                Canvas(it).drawBitmap(b,0f,0f,paint)
                            }
                            else->Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{
                                postRotate(if(action=="Rotate right")90f else -90f)
                            },true)
                        }
                        try{out.outputStream().use{check(result.compress(Bitmap.CompressFormat.JPEG,94,it))}}
                        finally{result.recycle();if(result!==b)b.recycle()}
                    }){out->
                        replace(i,original,out)
                    }
                }else clear()
            },m=2)
            dialog.show()
        }.show()
    }
    private fun pdf(){
        val files=pages.toList()
        val texts=corrections.toMap()
        produce(".pdf",{out->
            val doc=PdfDocument()
            try{
                files.forEachIndexed{i,file->
                    val text=texts[file]
                    if(text!=null){
                        val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,i+1).create())
                        page.canvas.scale(.5f,.5f)
                        Paper11.draw(page.canvas,text)
                        doc.finishPage(page)
                        return@forEachIndexed
                    }
                    val b=requireNotNull(BitmapFactory.decodeFile(file.path))
                    val w=if(b.width>b.height)842 else 595
                    val h=if(w==842)595 else 842
                    val p=doc.startPage(PdfDocument.PageInfo.Builder(w,h,i+1).create())
                    val scale=minOf((w-24f)/b.width,(h-24f)/b.height)
                    val x=(w-scale*b.width)/2;val y=(h-scale*b.height)/2
                    p.canvas.drawColor(Color.WHITE)
                    p.canvas.drawBitmap(b,null,RectF(x,y,w-x,h-y),Paint(Paint.FILTER_BITMAP_FLAG))
                    doc.finishPage(p);b.recycle()
                }
                out.outputStream().use{doc.writeTo(it)}
            }finally{doc.close()}
        }){f->
            AlertDialog.Builder(a).setTitle("Send "+files.size+" pages?")
                .setMessage("Scan.pdf · "+android.text.format.Formatter.formatFileSize(a,f.length()))
                .setPositiveButton("Send PDF"){_,_->deliver(f,"Scan.pdf","application/pdf")}
                .setNegativeButton("Back"){_,_->f.delete();source()}
                .setOnCancelListener{f.delete();source()}.show()
        }
    }
    private fun deliver(f:File,name:String,mime:String){
        if(valid()){
            pages.remove(f)
            attach(JSONObject().put("text",name).put("mime",mime),f)
        }else{f.delete();tell("Conversation changed. Nothing sent.")}
        clear()
    }
}
