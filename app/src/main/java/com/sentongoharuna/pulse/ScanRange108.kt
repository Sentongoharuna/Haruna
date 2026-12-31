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
    private val io:Executor,private val exit:(File?)->Unit,private val deliver:(File,ScanOutput108)->Unit,private val start:Int=0,private val visited:(Int)->Unit={}) {
    private val count=stream.count
    private val marks=mutableMapOf<Int,List<Seal1092>>()
    private fun leaveMarked(action:()->Unit){
        if(marks.isEmpty())action() else AlertDialog.Builder(a).setMessage("Leaving discards placed marks. Export a PDF first to keep a signed copy.")
            .setNegativeButton("Stay",null).setPositiveButton("Leave"){_,_->action()}.float1092()
    }
    private fun sign(){
        val photo=preview?:return
        val page=current
        val old=marks[page].orEmpty()
        fun edit(base:Bitmap){
            Sign1092(a,base,io,old){layers->
                if(marks.values.sumOf{it.size}-old.size+layers.size>256){status.text="Export first · 256 mark limit";return@Sign1092}
                if(layers.isEmpty())marks.remove(page) else marks[page]=layers
                a.signing1093.audit("PDF page "+(page+1)+" · "+layers.size+" marks staged")
                view(page)
            }.open()
        }
        if(old.isEmpty())edit(photo)
        else run("Opening layers…",{stream.process(page,clean,::guard,filterMode){it.copy(Bitmap.Config.ARGB_8888,false)}},::edit)
    }
    private fun repeatMarks(){
        val source=marks[current]
        if(source.isNullOrEmpty()){status.text="Apply a mark on this page first";return}
        val box=a.row76()
        val low=field("Start at",1);val high=field("End at",count)
        box.add76(low,0,52,1f,4);box.add76(high,0,52,1f,4)
        AlertDialog.Builder(a).setTitle("Copy marks from page "+(current+1))
            .setMessage("First and last page. Pages with marks will be skipped. Check every copy before export.")
            .setView(box).setPositiveButton("Review"){_,_->
                val range=runCatching{scanRange108(low.text.toString(),high.text.toString(),count)}.getOrNull()
                if(range==null || range.last-range.first>255){status.text="Choose 1–256 valid pages";return@setPositiveButton}
                val targets=range.filter{it !in marks}
                if(targets.isEmpty()){status.text="No unmarked pages in range";return@setPositiveButton}
                if(marks.values.sumOf{it.size}+source.size*targets.size>256){status.text="Choose a smaller range · 256 marks";return@setPositiveButton}
                AlertDialog.Builder(a).setTitle("Confirm authorised copies")
                    .setMessage("Copy all "+source.size+" marks at the same positions to pages "+targets.joinToString{(it+1).toString()}+"?")
                    .setNegativeButton("Cancel",null).setPositiveButton("Apply copies"){_,_->
                        for(i in targets)marks[i]=source.toList()
                        status.text="Copied to "+targets.size+" pages"
                        a.signing1093.audit("PDF · copied marks to "+targets.size+" pages")
                    }.float1092()
            }.setNegativeButton("Cancel",null).float1092()
    }
    private val dialog=AlertDialog.Builder(a,android.R.style.Theme_Material_Dialog_Alert).create()
    private val picture=PageView108(a)
    private val status=a.type76("",14,honey108,true).apply{maxLines=2}
    private val options=a.row76(true)
    private var clean=false
    private var filterMode=PaperFinish108.MAGIC
    private val filterKey=button("Filters"){selectFilter()}
    private fun selectFilter(){
        val order=PaperFinish108.order
        AlertDialog.Builder(a,android.R.style.Theme_Material_Dialog_Alert).setTitle("Preview and export")
            .setItems(order.map{if(it==0)"Original" else PageTone108.modes[it]}.toTypedArray()){_,i->
                val next=order[i]
                view(current,next!=0,if(next==0)filterMode else next)
            }.float1092()
    }
    private val cleanKey=button("Clean"){view(current,!clean)}
    private var preview:Bitmap?=null
    private var current=0
    private var busy=false
    @Volatile private var stop=false
    @Volatile private var closed=false
    private fun field(label:String,num:Int)=EditText(a).apply{
        inputType=InputType.TYPE_CLASS_NUMBER;isSingleLine=true;isSaveEnabled=false
        contentDescription=label;setText(num.toString());setTextColor(Color.WHITE)
        gravity=Gravity.CENTER;setSelectAllOnFocus(true);setBackgroundColor(Color.TRANSPARENT)
    }
    private val at=field("Go to page",1)
    private val first=field("First page",1)
    private val last=field("Last page",count)
    private fun button(s:String,active:Boolean=false,click:()->Unit)=a.type76(s,14,if(active)base108 else Color.WHITE,true).apply{
        scanFace(active)
        isSingleLine=true;if(android.os.Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);gravity=Gravity.CENTER;setOnClickListener{if(!busy)click()}
    }
    private fun row(vararg items:View){
        val r=a.row76()
        items.forEach{r.add76(it,0,46,1f,3)}
        options.add76(r)
    }
    private lateinit var panel:ScrollView
    private lateinit var navigation:LinearLayout
    private fun tools(open:Boolean){
        panel.visibility=if(open)View.VISIBLE else View.GONE
        navigation.visibility=if(open)View.GONE else View.VISIBLE
        picture.visibility=if(open)View.GONE else View.VISIBLE
    }
    fun show(){
        val body=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(6,2)}
        val top=a.row76()
        val close=button("Close"){}
        close.setOnClickListener{back()}
        top.add76(status,0,46,1f,2)
        var wide=false
        val fit=button("Width"){}
        fit.setOnClickListener{wide=!wide;picture.fit(wide);fit.text=if(wide)"Fit" else "Width"}
        top.add76(fit,60,42,0f,2)
        top.add76(cleanKey,74,42,0f,2)
        top.add76(close,56,42,0f,2)
        body.add76(top)
        body.add76(picture,-1,0,1f)
        navigation=a.row76(true)
        val turn=a.row76()
        at.setOnEditorActionListener{v,_,_->if(!busy)view((v.text.toString().toIntOrNull()?:0)-1);true}
        listOf(button("‹ Prev"){view(current-1)},at,button("Go"){view((at.text.toString().toIntOrNull()?:0)-1)},button("Next ›"){view(current+1)}).forEach{turn.add76(it,0,44,1f,2)}
        navigation.add76(turn)
        val actions=a.row76()
        actions.add76(filterKey,0,44,.85f,2)
        actions.add76(button("My scans"){leaveMarked{destroy();a.pdfShelf()}},0,44,.78f,2)
        actions.add76(button("Scan this page"){
            val i=current
            leaveMarked{run("Preparing page ${i+1}…",{stream.page(i){b,_->ScanPages108.writePage(a.cacheDir,b)}}){close(it)}}
        },0,44,1f,2)
        actions.add76(button("Export…",true){tools(true)},0,44,1f,2)
        navigation.add76(actions)
        val review=a.row76()
        review.add76(button("Sign & stamp",true){sign()},0,42,1f,2)
        review.add76(button("Repeat…"){repeatMarks()},0,42,1f,2)
        review.add76(button("Undo mark"){
            val last=marks[current].orEmpty().dropLast(1)
            if(last.isEmpty())marks.remove(current) else marks[current]=last
            view(current)
        },0,42,1f,2)
        navigation.add76(review)
        body.add76(navigation)
        panel=ScrollView(a).apply{addView(options)}
        body.add76(panel,-1,0,1f)
        tools(false)
        options.add76(a.type76("Export pages",22,Color.WHITE,true),-1,54)
        options.add76(a.type76("Range    /    First page  →  Last page",14,honey108,true),-1,36)
        row(first,last)
        row(button("Select page"){first.setText("${current+1}");last.setText("${current+1}")},button("All pages"){first.setText("1");last.setText(count.toString())})
        options.add76(a.type76("Use Clean to crop and align photographed paper. Original keeps the input image. PDF copies flatten forms and signatures. Check recognised wording before sharing.",14,cool108).apply{maxLines=9;pad76(6,14)})
        row(button("A4 PDF",true){export(ScanOutput108.PDF)},button("Searchable PDF"){export(ScanOutput108.SEARCH)})
        row(button("Word"){export(ScanOutput108.WORD)},button("Excel"){export(ScanOutput108.TABLE)},button("TXT"){export(ScanOutput108.TEXT)},button("JPG zip"){export(ScanOutput108.JPEG)})
        row(button("PowerPoint"){export(ScanOutput108.SLIDES)},button("Protect PDF"){a.password109{export(ScanOutput108.PDF,it)}})
        row(button("‹ Back to document"){tools(false)})
        dialog.setView(body,0,0,0,0)
        dialog.setCancelable(false)
        dialog.setOnKeyListener{_,key,e->if(key!=KeyEvent.KEYCODE_BACK)false else{if(e.action==KeyEvent.ACTION_UP)back();true}}
        dialog.float1092()
        dialog.window?.apply{
            setLayout(-1,-1);setBackgroundDrawableResource(android.R.color.transparent)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(this,false)
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(body){v,insets->
                val bounds=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.displayCutout() or androidx.core.view.WindowInsetsCompat.Type.ime())
                v.setPadding(bounds.left+a.dp76(6),bounds.top,bounds.right+a.dp76(6),bounds.bottom)
                insets
            }
            androidx.core.view.ViewCompat.requestApplyInsets(body)
        }
        cancelButton=close
        view(start.coerceIn(0,count-1))
    }
    private lateinit var cancelButton:TextView
    private fun back(){
        if(busy){stop=true;status.text="Stopping…"}else if(panel.visibility==View.VISIBLE)tools(false) else leaveMarked{close(null)}
    }
    private fun close(page:File?){destroy();exit(page)}
    fun destroy(){
        if(closed)return
        closed=true;stop=true
        dialog.dismiss();picture.display(null);preview?.recycle()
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
    private fun view(i:Int,restore:Boolean=clean,mode:Int=filterMode){
        if(i !in 0 until count){status.text="Enter a page from 1 to $count";return}
        if(marks.isNotEmpty() && (clean!=restore || mode!=filterMode)){
            status.text="Undo marks before changing filters";return
        }
        at.clearFocus();(a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(at.windowToken,0)
        run("Opening page ${i+1}…",{stream.process(i,restore,::guard,mode){b->Seal1092.applyTo(b,marks[i].orEmpty())}}){image->
            current=i;at.setText("${i+1}");status.text="Page ${i+1} of $count"
            if(i in marks)status.text="Page "+(i+1)+" · Marked"
            picture.display(image);preview?.recycle();preview=image
            clean=restore;filterMode=mode
            filterKey.text=if(clean)PageTone108.modes[mode] else "Filters"
            cleanKey.text=if(clean)"Original" else "Clean"
            visited(i)
        }
    }
    private fun export(kind:ScanOutput108,password:String?=null){
        val range=runCatching{scanRange108(first.text.toString(),last.text.toString(),count)}.getOrNull()
        if(range==null){status.text="Choose an ordered range within 1 – $count";return}
        if(marks.keys.any{it in range} && kind !in listOf(ScanOutput108.PDF,ScanOutput108.SEARCH,ScanOutput108.SLIDES,ScanOutput108.JPEG)){
            status.text="Use PDF, slides or JPG to keep marks";return
        }
        val restore=clean
        run("Preparing ${kind.label}…",{
            scanOutput108(a,kind,password!=null){out->
                fun write(target:File)=stream.markedExport(target,range,kind,restore,filterMode,marks){page->
                    guard()
                    if(page>0)a.runOnUiThread{if(!stop)status.text="${kind.label}    /    $page of ${range.last+1}"}
                }
                if(password==null)write(out) else ScanConvert109.protect(a,out,password,::write)
            }
        }){
            if(marks.keys.any{n->n in range})a.signing1093.audit("Prepared marked "+kind.label+" · pages "+(range.first+1)+"–"+(range.last+1))
            deliver(it,kind)
        }
    }
}
