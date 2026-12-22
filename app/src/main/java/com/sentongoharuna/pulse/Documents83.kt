package com.sentongoharuna.pulse

import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import java.io.*
import java.util.concurrent.Executors
import org.json.JSONObject

/** Use the system picker for input and output. No storage permission or automatic file launch. */
internal class Documents83(private val a:IslandLanCallActivity,private val update:()->Unit,private val say:(String)->Unit){
    private val io=Executors.newSingleThreadExecutor()
    private var selecting=""
    private var plan=""
    private var key=""
    private var upload:ByteArray?=null
    private var doc:JSONObject?=null
    private var epoch=0
    private var buffer:ByteArray?=null
    private var save:ByteArray?=null
    private var requestedPage=0
    var title="";private set
    var status="";private set
    var image:Bitmap?=null;private set
    var text="";private set
    var pages=1;private set
    var page=0;private set
    val open get()=buffer!=null
    fun inPlan(id:String)=plan==id
    fun clear(){
        epoch++;key="";plan="";doc=null;selecting="";upload=null;buffer=null;save=null
        status="";image=null;text="";title="";pages=1;page=0;requestedPage=0
    }
    fun destroy(){clear();io.shutdownNow()}
    fun failure(message:String){clear();say(message);update()}
    fun listed(rows:List<JSONObject>){
        if(plan.isEmpty())return
        val row=rows.find{it.optString("id")==plan}
        if(row==null){clear();return}
        if(key.isEmpty())return
        val exists=items83(row,"files83").any{it.optString("key")==key}
        if(upload!=null && exists){clear();say("File shared")}
        else if(doc!=null && !exists)clear()
    }
    private fun send(op:String,p:JSONObject){
        val e=p.put("op",op).put("type","plan80").put("id",plan).put("item",key)
        if(!a.groupRelay79(e))failure("Reconnect to use files")
    }
    fun choose(id:String){
        if(upload!=null)return
        selecting=id
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE),831)}.onFailure{say("Document picker unavailable")}
    }
    fun result(code:Int,uri:Uri?){
        if(code==832){
            val bytes=save;save=null
            if(bytes!=null && uri!=null)io.execute{
                val ok=runCatching{requireNotNull(a.contentResolver.openOutputStream(uri,"wt")).use{it.write(bytes)}}.isSuccess
                a.runOnUiThread{if(!a.isDestroyed)say(if(ok)"Copy saved" else "Unable to save a copy")}
            }
            return
        }
        val id=selecting;selecting=""
        if(uri==null || id.isEmpty())return
        val stamp=epoch
        io.execute{
            runCatching{
                val cp=a.contentResolver
                val name=cp.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null} ?:"Attachment"
                val format=cp.getType(uri).orEmpty()
                val bytes=requireNotNull(cp.openInputStream(uri)).use{input->
                    val out=ByteArrayOutputStream();val b=ByteArray(16384)
                    while(true){val n=input.read(b);if(n<0)break;require(out.size()+n<=4194304);out.write(b,0,n)}
                    out.toByteArray()
                }
                a.runOnUiThread{if(stamp==epoch)share(id,name,format,bytes)}
            }.onFailure{a.runOnUiThread{if(stamp==epoch)say("Choose a readable file up to 4 MiB")}}
        }
    }
    fun share(id:String,name:String,type:String,bytes:ByteArray){
        if(bytes.size !in 1..4194304){say("Choose a file up to 4 MiB");return}
        clear();plan=id;title=name.replace(Regex("[/\\\\\\p{Cntrl}]"),"_").take(90)
        val format=if(type in listOf("application/pdf","text/plain","image/png","image/jpeg"))type else "application/octet-stream"
        upload=bytes;status="Sending   ·   0%";update()
        send("begin83",JSONObject().put("name",title).put("size",bytes.size).put("format",format))
    }
    fun read(id:String,meta:JSONObject){
        if(upload!=null)return
        clear();plan=id;key=meta.getString("key");doc=meta
        title=meta.getString("name");status="Opening document";update()
        send("read83",JSONObject())
    }
    fun part(e:JSONObject){
        if(e.optString("id")!=plan || (key.isNotEmpty() && key!=e.optString("item")))return
        val bytes=upload
        if(bytes!=null){
            key=e.getString("item")
            val i=e.optInt("next",-1);if(i !in bytes.indices){failure("Transfer interrupted");return}
            val part=Base64.encodeToString(bytes,i,minOf(12288,bytes.size-i),Base64.NO_WRAP)
            if(i%(12288*12)==0){status="Sending   ·   "+(i*100/bytes.size)+"%";update()}
            send("part83",JSONObject().put("offset",i).put("bytes",part))
        }else if(doc!=null){
            val stamp=epoch;val expected=doc!!.getInt("size")
            io.execute{
                val value=runCatching{Base64.decode(e.getString("bytes"),Base64.NO_WRAP)}.getOrNull()
                a.runOnUiThread{
                    if(stamp==epoch){
                        if(value==null || value.size!=expected)failure("Incomplete document")
                        else{buffer=value;show(0)}
                    }
                }
            }
        }
    }
    fun show(index:Int){
        val meta=doc ?:return
        val bytes=buffer ?:return
        val stamp=epoch
        requestedPage=index
        io.execute{
            var caption="";var count=1;var picture:Bitmap?=null
            runCatching{
                when(meta.getString("format")){
                    "text/plain"->caption=String(bytes,0,minOf(5000,bytes.size),Charsets.UTF_8)+(if(bytes.size>5000)"\n… Save a copy to read the full text." else "")
                    "image/png","image/jpeg"->{
                        val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                        BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
                        while(maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize>1600)opts.inSampleSize*=2
                        opts.inJustDecodeBounds=false
                        picture=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts))
                    }
                    "application/pdf"->{
                        val tmp=File.createTempFile("du83",".pdf",a.cacheDir)
                        try{
                            tmp.writeBytes(bytes)
                            ParcelFileDescriptor.open(tmp,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->
                                tmp.delete()
                                PdfRenderer(fd).use{pdf->
                                    count=pdf.pageCount
                                    pdf.openPage(index).use{p->
                                        val k=1400f/maxOf(p.width,p.height)
                                        picture=Bitmap.createBitmap((k*p.width).toInt().coerceAtLeast(1),(k*p.height).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
                                        picture!!.eraseColor(Color.WHITE)
                                        p.render(picture!!,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    }
                                }
                            }
                        }finally{tmp.delete()}
                    }
                    else->caption="Save this attachment to open in a compatible app."
                }
            }.onFailure{picture=null;caption="Preview unavailable. You can save a copy."}
            val result=picture
            a.runOnUiThread{
                if(stamp==epoch && requestedPage==index){
                    status="";page=index;pages=count;text=caption;image=result;update()
                }
            }
        }
    }
    fun export(){
        save=buffer ?:return
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(doc!!.getString("format")).putExtra(Intent.EXTRA_TITLE,title),832)}.onFailure{say("Document picker unavailable")}
    }
}
