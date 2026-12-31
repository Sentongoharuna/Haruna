package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.graphics.*
import android.text.InputType
import android.view.*
import android.widget.*
import java.io.File
import java.util.concurrent.Executor

/** One preview and one worker, independent of PDF length. The original descriptor stays read only. */
internal class ScanRange108(private val a:Scanner108Activity,private val stream:ScanStream108,
    private val io:Executor,private val exit:(File?)->Unit,private val deliver:(File,ScanOutput108)->Unit) {
    private val count=stream.count
    private val dialog=AlertDialog.Builder(a,android.R.style.Theme_Material_Dialog_Alert).create()
    private val picture=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
    private val status=a.type76("",14,honey108,true).apply{maxLines=2}
    private val options=a.row76(true)
    private val clean=CheckBox(a).apply{text="Straighten text and clean paper";setTextColor(Color.WHITE)}
    private var preview:Bitmap?=null
    private var current=0
    private var busy=false
    @Volatile private var stop=false
    @Volatile private var closed=false
    private fun field(label:String,num:Int)=EditText(a).apply{
        inputType=InputType.TYPE_CLASS_NUMBER;isSingleLine=true;isSaveEnabled=false
        contentDescription=label;setText(num.toString());setTextColor(Color.WHITE)
        gravity=Gravity.CENTER;setSelectAllOnFocus(true);setBackgroundColor(panel108)
    }
    private val at=field("Go to page",1)
    private val first=field("First page",1)
    private val last=field("Last page",count)
    private fun button(s:String,active:Boolean=false,click:()->Unit)=a.type76(s,14,if(active)base108 else Color.WHITE,true).apply{
        background=a.shape76(if(active)honey108 else panel108,0,12)
        gravity=Gravity.CENTER;setOnClickListener{if(!busy)click()}
    }
    private fun row(vararg items:View){
        val r=a.row76()
        items.forEach{r.add76(it,0,46,1f,3)}
        options.add76(r)
    }
    fun show(){
        val body=a.row76(true).apply{setBackgroundColor(base108);pad76(14,10)}
        val top=a.row76()
        top.add76(a.type76("PDF   /   $count pages",20,Color.WHITE,true),0,50,1f)
        val close=button("Close"){}
        close.setOnClickListener{back()}
        top.add76(close,86,44)
        body.add76(top)
        body.add76(status,-1,44)
        val scroll=ScrollView(a)
        scroll.addView(options)
        body.add76(scroll,-1,0,1f)
        options.add76(picture,-1,285)
        row(button("‹ Prev"){view(current-1)},at,button("Go",true){view((at.text.toString().toIntOrNull()?:0)-1)},button("Next ›"){view(current+1)})
        row(button("Scan this page",true){
            val i=current
            run("Preparing page ${i+1}…",{stream.page(i){b,_->ScanPages108.writePage(a.cacheDir,b)}}){close(it)}
        },button("Select page"){first.setText("${current+1}");last.setText("${current+1}")})
        options.add76(a.type76("EXPORT RANGE    /    FIRST  →  LAST",13,honey108,true),-1,36)
        row(first,last,button("All pages"){first.setText("1");last.setText(count.toString())})
        options.add76(clean,-1,46)
        options.add76(a.type76("A4 copies flatten forms and signatures. Word, Excel and TXT use offline text recognition. Check the result against your original.",14,cool108).apply{maxLines=6})
        row(button("A4 PDF",true){export(ScanOutput108.PDF)},button("Searchable PDF"){export(ScanOutput108.SEARCH)})
        row(button("Word"){export(ScanOutput108.WORD)},button("Excel"){export(ScanOutput108.TABLE)},button("TXT"){export(ScanOutput108.TEXT)},button("JPG zip"){export(ScanOutput108.JPEG)})
        dialog.setView(body)
        dialog.setCancelable(false)
        dialog.setOnKeyListener{_,key,e->if(key!=KeyEvent.KEYCODE_BACK)false else{if(e.action==KeyEvent.ACTION_UP)back();true}}
        dialog.show()
        dialog.window?.apply{setLayout(-1,-1);setBackgroundDrawableResource(android.R.color.transparent)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)}
        cancelButton=close
        view(0)
    }
    private lateinit var cancelButton:TextView
    private fun back(){
        if(busy){stop=true;status.text="Stopping…"}else close(null)
    }
    private fun close(page:File?){destroy();exit(page)}
    fun destroy(){
        if(closed)return
        closed=true;stop=true
        dialog.dismiss();picture.setImageDrawable(null);preview?.recycle()
        io.execute{stream.close()}
    }
    private fun guard(){scannerReady108();check(!stop && !closed)}
    private fun <T> run(label:String,job:()->T,done:(T)->Unit){
        busy=true;stop=false;cancelButton.text="Stop";status.text=label
        io.execute{
            val result=runCatching{guard();job()}
            a.runOnUiThread{
                busy=false;cancelButton.text="Close"
                if(stop || closed || a.isDestroyed || a.isFinishing){
                    when(val value=result.getOrNull()){is File->value.delete();is Bitmap->value.recycle()}
                    status.text="Stopped";return@runOnUiThread
                }
                status.text="Page ${current+1} of $count"
                result.onSuccess(done).onFailure{
                    status.text=if(ScanPixels108.busy())"Paused for recording" else "Unable to process. Check storage or try fewer pages."
                }
            }
        }
    }
    private fun view(i:Int){
        if(i !in 0 until count){status.text="Enter a page from 1 to $count";return}
        run("Opening page ${i+1}…",{stream.page(i,1050){b,_->b.copy(Bitmap.Config.ARGB_8888,false)}}){image->
            current=i;at.setText("${i+1}");status.text="Page ${i+1} of $count"
            picture.setImageBitmap(image);preview?.recycle();preview=image
        }
    }
    private fun export(kind:ScanOutput108){
        val range=runCatching{scanRange108(first.text.toString(),last.text.toString(),count)}.getOrNull()
        if(range==null){status.text="Choose an ordered range within 1 – $count";return}
        val restore=clean.isChecked
        run("Preparing ${kind.label}…",{
            scanOutput108(a,kind){out->
                stream.export(out,range,kind,restore){page->
                    guard()
                    if(page>0)a.runOnUiThread{if(!stop)status.text="${kind.label}    /    $page of ${range.last+1}"}
                }
            }
        }){deliver(it,kind)}
    }
}
