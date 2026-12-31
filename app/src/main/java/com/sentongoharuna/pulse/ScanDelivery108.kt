package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.os.*
import android.print.*
import androidx.core.content.FileProvider
import java.io.File

internal fun scanOutput108(c:Context,kind:ScanOutput108,locked:Boolean=false,write:(File)->Unit):File {
    scannerReady108()
    val f=File.createTempFile(if(locked)"desk108-protected-" else "desk108-","."+kind.ext,c.cacheDir)
    try{write(f);scannerReady108();return f}
    catch(e:Throwable){f.delete();throw e}
}

internal fun Activity.deliver108(file:File,kind:ScanOutput108,name:String,save:()->Unit){
    val options=mutableListOf("Save to files","Share a copy")
    if(kind.ext=="pdf" && !file.name.startsWith("desk108-protected-"))options+="Print"
    AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle(name)
        .setOnCancelListener{file.delete()}.setNegativeButton("Discard"){_,_->file.delete()}
        .setItems(options.toTypedArray()){_,choice->
            if(choice==0)save()
            else runCatching{
                if(choice==1){
                    val dir=File(cacheDir,"scans91/exports").apply{mkdirs()}
                    dir.listFiles()?.filter{it.lastModified()<System.currentTimeMillis()-86400000L}?.forEach{it.delete()}
                    val dest=File(dir,java.util.UUID.randomUUID().toString()+"."+kind.ext)
                    check(file.renameTo(dest))
                    try{
                        val uri=FileProvider.getUriForFile(this,"$packageName.camera.report",dest,name)
                        val intent=Intent(Intent.ACTION_SEND).setType(kind.mime).putExtra(Intent.EXTRA_STREAM,uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        intent.clipData=ClipData.newUri(contentResolver,name,uri)
                        startActivity(Intent.createChooser(intent,"Share a copy"))
                    }catch(t:Throwable){dest.renameTo(file);throw t}
                }else{
                    val printer=getSystemService(Context.PRINT_SERVICE) as PrintManager
                    checkNotNull(printer.print(name,ScanPrint108(file,name),null))
                }
            }.onFailure{if(file.exists())save() else android.widget.Toast.makeText(this,"Export failed",0).show()}
        }.float1092()
}

/** Fixed PDF. Report the whole file so the spooler can filter the requested pages. */
private class ScanPrint108(val file:File,val name:String):PrintDocumentAdapter(){
    override fun onLayout(old:PrintAttributes?,new:PrintAttributes?,signal:CancellationSignal,callback:LayoutResultCallback,extras:Bundle?){
        if(signal.isCanceled)callback.onLayoutCancelled()
        else callback.onLayoutFinished(PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(),old!=new)
    }
    override fun onWrite(pages:Array<out PageRange>,target:ParcelFileDescriptor,signal:CancellationSignal,callback:WriteResultCallback){
        kotlin.concurrent.thread(name="DU print",priority=Thread.MIN_PRIORITY){
            val result=runCatching{
                ParcelFileDescriptor.AutoCloseOutputStream(target).use{out->
                    file.inputStream().use{src->copyScan108(src,out){signal.throwIfCanceled();scannerReady108()}}
                }
            }
            when{
                signal.isCanceled->callback.onWriteCancelled()
                result.isFailure->callback.onWriteFailed("Print unavailable. Check recording and retry.")
                else->callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }
        }
    }
    override fun onFinish(){file.delete()}
}
