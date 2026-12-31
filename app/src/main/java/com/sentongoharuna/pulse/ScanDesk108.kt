package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.graphics.*
import android.view.*
import android.widget.*
import android.text.InputType
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService

/** A child of DU Scanner. No camera or main-mode navigation is involved. */
internal class ScanDesk108(
    internal val a:Scanner108Activity,private val all:List<File>,index:Int,internal val io:ExecutorService,
    private val leave:()->Unit,internal val export:(File,String,String)->Unit
){
    val root=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(12,6)}
    internal val column=a.row76(true)
    internal val office by lazy{ScanOffice108(this)}
    private val scroll=ScrollView(a).apply{addView(column)}
    internal val selected=mutableListOf<File>().apply{if(index>=0)add(all[index])}
    private val cache=mutableMapOf<File,DocScan108>()
    internal val docs get()=selected.mapNotNull{cache[it]}
    internal var screen="Pages"
    private var busy=false
    private var page=0
    internal var alive=true
    private val status=text("",13,honey108)
    private var defaults=PdfPlan108("")
    private var mode=1
    private val day=SimpleDateFormat("dd MMM yyyy  ·  HH:mm:ss",Locale.getDefault())
    internal val green=0xff49d2a8.toInt()
    internal fun text(value:String,size:Int=15,colour:Int=Color.WHITE,heavy:Boolean=false)=TextView(a).apply{
        text=value;textSize=size.toFloat();setTextColor(colour)
        typeface=if(heavy)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        gravity=Gravity.CENTER_VERTICAL;includeFontPadding=false;pad76(5,5)
    }
    internal fun key(label:String,on:Boolean=false,fn:()->Unit)=text(label,14,if(on)base108 else Color.WHITE,true).apply{
        gravity=Gravity.CENTER;scanFace(on)
        setOnClickListener{if(!busy)fn()}
    }
    internal fun row(vararg views:View){
        val line=a.row76()
        views.forEach{line.add76(it,0,48,1f,3)}
        column.add76(line)
    }
    internal fun title(s:String){column.add76(text(s,21,Color.WHITE,true),-1,-2,0f,4)}
    internal fun note(s:String){column.add76(text(s,14,cool108),-1,-2,0f,3)}
    internal fun group(s:String){column.add76(text(s.uppercase(),13,honey108,true),-1,-2,0f,3)}
    internal fun card(s:String,colour:Int=Color.WHITE){
        column.add76(text(s,16,colour).apply{
            pad76(13,12);setLineSpacing(0f,1.14f);setTextIsSelectable(true)
        },-1,-2,0f,3)
    }
    internal fun input(h:String,value:String="",numeric:Boolean=false):EditText{
        column.add76(text(h,13,cool108))
        return EditText(a).apply{
            setText(value);setTextColor(Color.WHITE);textSize=16f;isSingleLine=true
            setBackgroundColor(Color.TRANSPARENT);pad76(12,8);contentDescription=h
            filters=arrayOf(android.text.InputFilter.LengthFilter(180))
            if(numeric)inputType=InputType.TYPE_CLASS_NUMBER
            column.add76(this,-1,46,0f,3)
        }
    }
    internal fun alert(s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    private val leaves=mutableListOf<Leaf108>()
    private val disposable=mutableSetOf<File>()
    private var cursor=0
    private var captureReplace=false
    private var capturing=false
    private val masks=List(2){mutableListOf<RectF>()}
    private var idType=0
    private var expiry=""
    private var idInfo=listOf<String>()
    private var calibration=100
    private var bookName="DU Book"
    private var contents=listOf<ScanBook108.Entry>()
    private fun clean(){
        disposable.forEach{it.delete()};disposable.clear()
    }
    fun destroy(){
        alive=false;clean()
    }
    private fun openEditor(kind:String){
        val files=selected.toList()
        task("Preparing scans…",{
            files.mapIndexed{i,f->
                scannerReady108()
                Leaf108(f,"Scan ${i+1}",savedText(f))
            }
        }){items->
            leaves.addAll(items)
            if(kind=="Book" && leaves.isNotEmpty())book() else editor()
        }
    }
    private fun savedText(f:File)=File(f.parentFile,f.nameWithoutExtension+".txt").takeIf{it.isFile && it.length()<=640000}?.readText()
    private fun currentPage()=leaves[cursor]
    private fun changePage(delta:Int){
        cursor=(cursor+delta).coerceIn(0,maxOf(0,leaves.lastIndex))
    }
    private fun editAt(n:Int){cursor=n;editor()}
    private fun refreshPages(){
        contents=emptyList()
        changePage(0);editor()
    }
    fun imported(uris:List<android.net.Uri>){
        if(uris.isEmpty() || busy || !alive)return
        val room=50-leaves.size
        if(room<1){alert("Maximum 50 pages");return}
        task("Importing PDF…",{ScanPages108.importPdf(a,uris,room)}){new->
            new.forEach{disposable+=it.file}
            cursor=leaves.size;leaves+=new;refreshPages()
        }
    }
    fun captured(f:File?){
        if(!capturing)return
        capturing=false
        if(f==null){editor();return}
        putScan(f,captureReplace)
    }
    private fun putScan(f:File,replace:Boolean,layer:String?=null){
        val item=Leaf108(f,"Scan · "+day.format(Date(f.lastModified())),layer)
        if(replace && leaves.isNotEmpty())leaves[cursor]=item
        else{
            if(leaves.size>=50){alert("Maximum 50 pages");return}
            cursor=if(leaves.isEmpty())0 else cursor+1
            leaves.add(cursor,item)
        }
        refreshPages()
    }
    private fun scans(replace:Boolean){
        start("Insert")
        title(if(replace)"Replace page ${cursor+1}" else "Insert after page ${cursor+1}")
        row(key("Scan with camera",true){
            capturing=true;captureReplace=replace;a.captureForDesk()
        },key("Cancel"){editor()})
        for(f in all)row(key(day.format(Date(f.lastModified()))){task("Reading scan…",{savedText(f)}){putScan(f,replace,it)}})
    }
    private fun exportPages(split:Boolean){
        val chosen=leaves.filter{it.selected}
        if(chosen.isEmpty()){alert("Select pages first");return}
        val suffix=if(split)".zip" else ".pdf"
        task("Exporting ${chosen.size} pages…",{temp(suffix){ScanPages108.pdf(it,chosen,split)}}){
            export(it,if(split)"application/zip" else "application/pdf","DU-pages$suffix")
        }
    }
    private fun editor(){
        start("Editor")
        status.text="DU  /  PAGES    ·    ${leaves.size}"
        title("PDF page editor")
        note("Imports become page images. Forms and signatures lose their function. Keep the originals. Output uses A4 and available text layers.")
        row(key("Add PDFs",true){a.choosePdfs()},key("Insert scan"){if(leaves.size<50)scans(false)else alert("Maximum 50 pages")},
            key("Book"){if(leaves.isNotEmpty())book() else alert("Add a scan first")})
        if(leaves.isEmpty()){note("Add up to 50 pages here. For longer files use Import PDF on the scanner screen.");return}
        val page=currentPage()
        group("Page ${cursor+1}   /   ${leaves.size}     ·     ${page.rotation}°")
        row(key("‹ Prev"){changePage(-1);editor()},key("View & edit",true){pageView()},key("Next ›"){changePage(1);editor()})
        row(key("Rotate"){leaves[cursor]=page.copy(rotation=(page.rotation+90)%360);editor()},
            key("Duplicate"){
                if(leaves.size>=50)alert("Maximum 50 pages")
                else{leaves.add(cursor+1,page.copy());cursor++;refreshPages()}
            },key("Replace"){scans(true)})
        row(key("Move up"){if(cursor>0){Collections.swap(leaves,cursor,cursor-1);cursor--;refreshPages()}},
            key("Move down"){if(cursor<leaves.lastIndex){Collections.swap(leaves,cursor,cursor+1);cursor++;refreshPages()}},
            key("Remove"){leaves.removeAt(cursor);refreshPages()})
        val count=leaves.count{it.selected}
        group("Export   /   $count selected")
        row(key("Rotate selected 90°"){
            leaves.indices.forEach{i->val leaf=leaves[i];if(leaf.selected)leaves[i]=leaf.copy(rotation=(leaf.rotation+90)%360)}
            refreshPages()
        })
        row(key("Save PDF",true){exportPages(false)},key("Split ZIP"){exportPages(true)},
            key(if(count==leaves.size)"Clear ticks" else "Select all"){
                leaves.indices.forEach{leaves[it]=leaves[it].copy(selected=count!=leaves.size)};editor()
            })
        note("Hold and drag to reorder. Tap a row to edit. Tick the pages to extract or merge.")
        for((i,item) in leaves.withIndex()){
            val line=a.row76()
            val tick=CheckBox(a).apply{
                isChecked=item.selected;contentDescription="Export page ${i+1}"
                setOnClickListener{if(!busy){leaves[i]=item.copy(selected=isChecked);editor()}else isChecked=item.selected}
            }
            line.add76(tick,48,52)
            val tile=key("${i+1}    ${item.label}    ·    ${item.rotation}°",i==cursor){editAt(i)}
            tile.setOnLongClickListener{v->
                !busy && v.startDragAndDrop(android.content.ClipData.newPlainText("Move page",""),View.DragShadowBuilder(v),i,0)
            }
            tile.setOnDragListener{v,e->
                val from=e.localState as? Int
                if(busy || from==null || from !in leaves.indices)false else{
                    when(e.action){
                        DragEvent.ACTION_DRAG_ENTERED->v.alpha=.55f
                        DragEvent.ACTION_DRAG_EXITED,DragEvent.ACTION_DRAG_ENDED->v.alpha=1f
                        DragEvent.ACTION_DROP->{leaves.add(i,leaves.removeAt(from));cursor=i;refreshPages()}
                    }
                    true
                }
            }
            line.add76(tile,0,52,1f,3);column.add76(line)
        }
    }
    private fun pageView(){
        val p=currentPage()
        task("Opening page…",{ScanPages108.preview(p)}){small->
            start("Edit")
            title("Edit page ${cursor+1}")
            note("Draw a box over a line to replace its pixels. This clears the old OCR layer for this page. Use OCR text to correct the search layer separately.")
            val boxes=mutableListOf<RectF>()
            val panel=ScanArea108(a,small,boxes,true)
            column.add76(panel,-1,320)
            row(key("Sign & stamp",true){
                Sign1092(a,small,io){layers->
                    task("Applying marks…",{
                        val original=ScanPages108.image(p)
                        val bitmap=try{Seal1092.applyTo(original,layers)}finally{original.recycle()}
                        try{
                            p.copy(file=ScanPages108.writePage(a.cacheDir,bitmap),rotation=0)
                        }finally{bitmap.recycle()}
                    }){disposable+=it.file;leaves[cursor]=it;pageView()}
                }.open()
            })
            val line=input("New visible line")
            row(key("Apply line",true){
                val box=boxes.firstOrNull()?.let{RectF(it)}
                if(box==null)alert("Draw a box first")
                else{
                    val value=line.text.toString()
                    task("Applying edit…",{ScanPages108.replace(a.cacheDir,p,box,value)}){
                        disposable+=it.file;leaves[cursor]=it;contents=emptyList();pageView()
                    }
                }
            },key("OCR text"){layer(p)},key("Done"){editor()})
        }
    }
    private fun layer(p:Leaf108){
        task("Reading page…",{ScanPages108.text(p)}){content->
            start("Text")
            title("Search text   ·   ${cursor+1}")
            note("This text can be extracted from the PDF. Editing it leaves the picture unchanged. Placement is approximate.")
            val field=EditText(a).apply{
                setText(content);setTextColor(Color.WHITE);setBackgroundColor(Color.TRANSPARENT);textSize=16f
                gravity=Gravity.TOP;pad76(12,12);filters=arrayOf(android.text.InputFilter.LengthFilter(160000))
            }
            column.add76(field,-1,325)
            row(key("Save layer",true){leaves[cursor]=p.copy(layer=field.text.toString());refreshPages()},
                key("Clear layer"){leaves[cursor]=p.copy(layer="");refreshPages()},key("Cancel"){editor()})
        }
    }
    private fun book(){
        start("Book")
        title("Book studio")
        note("Use Book turns in the shutter menu to capture successive spreads. In Pages, put scans in reading order. The book includes every page in the editor.")
        val name=input("Book title",bookName)
        name.addTextChangedListener(object:android.text.TextWatcher{
            override fun afterTextChanged(s:android.text.Editable?){bookName=s.toString()}
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
        })
        row(key("‹ Prev"){changePage(-1);book()},key("Scan ${cursor+1} / ${leaves.size}"){pageView()},key("Next ›"){changePage(1);book()})
        row(key("Split spread",true){spread()},key("Page order"){editor()})
        row(key("Read contents"){readBook(false)},key("Export EPUB"){readBook(true)})
        if(contents.isEmpty())note("Read contents to find chapters, page gaps and repeated text. Check OCR before publishing.")
        else{
            group("Contents   /   ${contents.count{it.chapter}} chapters")
            contents.forEachIndexed{i,item->
                row(key("${i+1}     ${item.title}",i==cursor){cursor=i;pageView()})
                for(w in item.warnings)card(w,honey108)
            }
        }
    }
    private fun readBook(publish:Boolean){
        val list=leaves.toList()
        task("Reading book…",{list.map{scannerReady108();ScanPages108.text(it)}}){words->
            contents=ScanBook108.contents(words)
            leaves.indices.forEach{i->leaves[i]=leaves[i].copy(layer=words[i].takeIf{it.isNotBlank()})}
            book()
            if(publish){
                if(words.any{it.isBlank()})alert("Correct empty pages before EPUB export")
                else{
                    val name=bookName
                    task("Creating EPUB…",{temp(".epub"){ScanBook108.epub(it,name,words,::scannerReady108)}}){
                        export(it,"application/epub+zip","DU-book.epub")
                    }
                }
            }
        }
    }
    private fun spread(){
        if(leaves.size>=50){alert("Maximum 50 pages");return}
        val p=currentPage()
        task("Detecting spine…",{val b=ScanPages108.preview(p);b to ScanPages108.seam(b)}){(b,seam)->
            start("Spine")
            title("Split open book")
            val panel=ScanArea108(a,b,mutableListOf()).apply{spine=seam}
            column.add76(panel,-1,240)
            fun slider(label:String,limit:Int,value:Int,update:(Int)->Unit):SeekBar{
                val t=text("$label   ·   $value%",14,cool108);column.add76(t)
                val slider=SeekBar(a).apply{
                    max=limit;progress=value
                    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                        override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){t.text="$label   ·   $n%";update(n)}
                        override fun onStartTrackingTouch(s:SeekBar){}
                        override fun onStopTrackingTouch(s:SeekBar){}
                    })
                }
                column.add76(slider,-1,44);return slider
            }
            slider("Spine from left",100,(seam*100).toInt()){panel.spine=it.coerceIn(25,75)/100f}
            val curve=slider("Flatten near spine",100,30){}
            note("Replaces this spread with two page images in the editor. Check both halves before saving. Run OCR again for searchable text.")
            row(key("Split left / right",true){
                val pos=panel.spine!!;val amount=curve.progress
                task("Flattening…",{ScanPages108.halves(a.cacheDir,p,pos,amount)}){pair->
                    pair.forEach{disposable+=it.file};leaves.removeAt(cursor);leaves.addAll(cursor,pair);contents=emptyList();book()
                }
            },key("Cancel"){book()})
        }
    }
    private fun identity(side:Int){
        if(selected.size !in 1..2){alert("Select the front and optional back only");return}
        val source=selected[side]
        task("Loading private preview…",{ScanPages108.preview(Leaf108(source,""))}){bmp->
            start("Identity")
            title(ScanIdentity108.types[idType]+"   ·   "+if(side==0)"Front" else "Back")
            val panel=ScanArea108(a,bmp,masks[side])
            row(key("Card type"){AlertDialog.Builder(a).setTitle("Document type")
                .setItems(ScanIdentity108.types.toTypedArray()){_,index->
                    idType=index;idInfo=emptyList();expiry="";identity(side)
                }.float1092()},key("Read fields",true){
                    val files=selected.toList()
                    task("Reading on device…",{files.joinToString("\n"){ScanPages108.text(Leaf108(it,""))}}){words->
                        idInfo=ScanIdentity108.fields(words,idType).ifEmpty{listOf("No labelled fields detected. Review the saved transcript.")}
                        if(expiry.isEmpty())expiry=ScanIdentity108.expiry(words).orEmpty()
                        identity(side)
                    }
                },key(if(selected.size==2)"Flip side" else "Add back"){
                    if(selected.size==2)identity(1-side) else{pages();alert("Select a second scan, then open ID cards again")}
                })
            note("Use tightly cropped, upright sides. Draw black boxes over private details. Check both sides before export.")
            column.add76(panel,-1,235)
            row(key("Undo mask"){if(masks[side].isNotEmpty()){masks[side].removeAt(masks[side].lastIndex);panel.invalidate()}},
                key("Print copy",true){identityExport()})
            if(idInfo.isNotEmpty()){
                group("Detected fields   /   verify before use")
                for(line in idInfo)column.add76(text(line,15).apply{setBackgroundColor(Color.TRANSPARENT);pad76(12,9)},-1,-2,0f,2)
            }
            group("Expiry reminder")
            val field=input("Expiry date   ·   YYYY-MM-DD",expiry)
            val today=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
            val date=ScanIdentity108.date(expiry)
            if(date!=null){
                val days=kotlin.math.round((date.time-today.timeInMillis)/86400000.0).toInt()
                card(when{days<0->"Expired";days==0->"Expires today";else->"Expires in $days days"},if(days<=30)honey108 else green)
            }
            row(key("Check date"){expiry=field.text.toString();if(ScanIdentity108.date(expiry)==null)alert("Use YYYY-MM-DD")else identity(side)},
                key("Calendar reminder"){
                    expiry=field.text.toString()
                    val d=ScanIdentity108.date(expiry)
                    if(d==null || d<=today.time)alert("Enter a future expiry date")
                    else{
                        val at=Calendar.getInstance().apply{time=d;add(Calendar.DATE,-30);set(Calendar.HOUR_OF_DAY,9)}
                        val begin=maxOf(System.currentTimeMillis()+3600000,at.timeInMillis)
                        val intent=android.content.Intent(android.content.Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
                            .putExtra(android.provider.CalendarContract.Events.TITLE,"Review document expiry")
                            .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin)
                            .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME,begin+900000)
                        runCatching{a.startActivity(intent)}.onFailure{alert("No calendar app found")}
                    }
                })
            note("Save the event and enable its alert in Calendar. It opens 30 days before expiry or within the next hour if already due.")
            val scale=input("Print scale   ·   90–110%",calibration.toString(),true)
            row(key("Set scale"){
                val n=scale.text.toString().toIntOrNull()
                if(n==null || n !in 90..110)alert("Enter 90 to 110")else{calibration=n;identity(side)}
            })
            note("Print A4 at actual size. Measure the reference bar and multiply the current scale by 50 divided by the measured millimetres. Default card 85.60 × 53.98 mm, passport 125 × 88 mm, business card 90 × 50 mm.")
        }
    }
    private fun identityExport(){
        val files=selected.toList()
        val snapshot=masks.map{list->list.map{RectF(it)}}
        val unmasked=files.indices.filter{snapshot[it].isEmpty()}.map{if(it==0)"front" else "back"}
        val message=if(unmasked.isEmpty())"Check that every sensitive detail is covered." else "No masks on the "+unmasked.joinToString(" or ")+". Visible information will be shared."
        AlertDialog.Builder(a).setTitle("Export ${files.size} side(s) at $calibration%?")
            .setMessage("$message This image-only PDF excludes transcripts. Original scans remain private in Scans.")
            .setNegativeButton("Review",null).setPositiveButton("Save copy"){_,_->
                task("Preparing print copy…",{temp(".pdf"){ScanPages108.cardPdf(it,files,snapshot,idType,calibration)}}){
                    export(it,"application/pdf","DU-copy.pdf")
                }
            }.float1092()
    }
    init{
        val bar=a.row76()
        bar.add76(key("‹ Back"){back()},72,44)
        bar.add76(status,0,48,1f,5)
        root.add76(bar)
        root.add76(scroll,-1,0,1f)
        if(index<0)editor() else pages()
    }
    fun back(){
        if(busy){alert("Finish this operation first");return}
        when(screen){
            "Pages"->{destroy();leave()}
            "Editor"->{
                fun close(){
                    clean();leaves.clear();contents=emptyList();cursor=0
                    if(selected.isEmpty()){destroy();leave()}else pages()
                }
                if(leaves.isEmpty())close() else AlertDialog.Builder(a).setTitle("Close page editor?")
                    .setMessage("Unsaved edits will be discarded. Your scans and original PDFs are unchanged.")
                    .setNegativeButton("Keep editing",null).setPositiveButton("Close"){_,_->close()}.float1092()
            }
            "Edit","Insert","Book"->editor()
            "Text"->pageView()
            "Spine"->book()
            else->pages()
        }
    }
    internal fun start(target:String){
        screen=target;column.removeAllViews();scroll.scrollTo(0,0)
        status.text="DU  /  ${target.uppercase()}    ·    "+(if(leaves.isEmpty())selected.size else leaves.size)
    }
    internal fun <T> task(label:String,work:()->T,next:(T)->Unit){
        if(busy || !alive)return
        if(ScanPixels108.busy()){alert("Paused for recording or a call");return}
        busy=true;status.text=label
        io.execute{
            val answer=runCatching{scannerReady108();work()}
            a.runOnUiThread{
                busy=false
                if(a.isFinishing || a.isDestroyed || !alive){
                    val value=answer.getOrNull()
                    val files=when(value){
                        is File->listOf(value)
                        is Leaf108->listOf(value.file)
                        is List<*>->value.filterIsInstance<Leaf108>().map{it.file}
                        else->emptyList()
                    }
                    files.filter{it.parentFile==a.cacheDir && it.name.startsWith("desk108-")}.forEach{it.delete()}
                    return@runOnUiThread
                }
                status.text="DU  /  ${screen.uppercase()}    ·    ${selected.size}"
                answer.fold(next){
                    alert(if(ScanPixels108.busy())"Paused for recording or a call" else if(label.startsWith("Signing"))"Signing failed. Choose a current RSA or EC signing certificate." else if(label.startsWith("Import"))"Check that PDFs are unlocked, under 120 MB each and fit within 50 pages." else "Could not finish. Check the scan or try image PDF.")
                }
            }
        }
    }
    private fun analyse(next:()->Unit){
        val files=selected.filterNot{cache.containsKey(it)}
        if(files.isEmpty()){next();return}
        task("Reading ${files.size} on device…",{files.associateWith{ScanFiles108.read(it)}}){cache.putAll(it);next()}
    }
    private fun pages(){
        start("Pages");page=0
        masks.forEach{it.clear()};expiry="";idInfo=emptyList()
        title("Document workspace")
        note("Tap a scan to add or remove it. Numbers show export order. Analysis runs on this device.")
        row(key("Layout"){analyse{layout()}},key("Insights",true){analyse{insights()}},key("PDF"){pdf()})
        row(key("Compare"){if(selected.size<2)alert("Select two or more pages")else analyse{compare()}},
            key("Editable HTML"){analyse{saveHtml()}})
        row(key("Page editor"){openEditor("Editor")},key("Book"){openEditor("Book")},key("ID cards"){identity(0)})
        row(key("Expenses"){analyse{office.openFinance()}},key("Forms"){analyse{office.openForms()}},key("Review"){office.review()})
        group("Selected   /   ${selected.size}")
        selected.forEachIndexed{i,f->
            val line=a.row76()
            line.add76(key("${i+1}    "+(cache[f]?.name?:day.format(Date(f.lastModified())))){toggle(f)},0,58,1f,3)
            line.add76(key("↑"){move(i,-1)},46,48,0f,2)
            line.add76(key("↓"){move(i,1)},46,48,0f,2)
            column.add76(line)
        }
        if(all.size>1){
            group("Scan library")
            row(key("Add all"){selected.clear();selected.addAll(all.take(50).reversed());pages()},
                key("Read categories"){if(all.size>50)alert("Showing the 50 newest scans")
                    task("Reading categories…",{all.take(50).filterNot{it in cache}.associateWith{ScanFiles108.read(it)}}){
                        cache.putAll(it);pages()
                    }
                })
            val groups=all.groupBy{cache[it]?.category?:"Unsorted"}.toSortedMap()
            for((name,files) in groups){
                group("$name   /   ${files.size}")
                for(f in files){
                    val selectedNo=selected.indexOf(f)+1
                    val label=if(selectedNo>0)"✓ $selectedNo" else "+"
                    val button=key("$label    "+(cache[f]?.name?:day.format(Date(f.lastModified()))),selectedNo>0){toggle(f)}
                    button.gravity=Gravity.CENTER_VERTICAL;button.pad76(14,4)
                    column.add76(button,-1,54,0f,3)
                }
            }
        }
    }
    private fun move(index:Int,delta:Int){
        if(index+delta in selected.indices){Collections.swap(selected,index,index+delta);pages()}
    }
    private fun toggle(f:File){
        when{
            f in selected && selected.size==1->alert("Keep at least one page selected")
            f in selected->selected.remove(f)
            selected.size>=50->alert("Select up to 50 pages per export")
            else->selected.add(f)
        }
        pages()
    }
    private fun layout(){
        start("Layout")
        val doc=docs[page]
        val data=doc.layout
        title(doc.name)
        note("${doc.category}   ·   ${data.columns} column(s)   ·   ${data.table.size} table rows")
        if(doc.saved)note("Using the saved transcript. Positions are approximate.")
        if(selected.size>1)row(key("‹ Prev"){page=(page+docs.size-1)%docs.size;layout()},text("Page ${page+1} / ${docs.size}",14),key("Next ›"){page=(page+1)%docs.size;layout()})
        row(key("Insights"){insights()},key("Editable HTML",true){saveHtml()},key("PDF"){pdf()})
        if(data.marks.isNotEmpty()){
            group("Visual checks")
            note("Estimated positions from the upper left. Verify markings against the image.")
            data.marks.forEach{card(it.s+"   ·   "+it.location)}
        }
        if(data.parts.isEmpty())note("No readable text. Save a corrected transcript in Scans first.")
        var previous=""
        for(p in data.parts.take(300)){
            if(p.kind!=previous)group(p.kind)
            card(p.text,if(p.kind=="Equation")green else Color.WHITE)
            previous=p.kind
        }
        if(data.parts.size>300)note("Export HTML for the complete layout.")
    }
    private fun saveHtml(){
        if(docs.all{it.text.isBlank()}){alert("No recognised text to export");return}
        val input=docs
        task("Building HTML…",{
            temp(".html"){it.writeText(ScanBrief108.html(input))}
        }){export(it,"text/html",input.first().name+".html")}
    }
    private fun insights(mode:String="Summary",query:String=""){
        start("Insights")
        title(if(docs.size==1)docs.first().name else "Review ${docs.size} pages")
        val ask=input("Ask your document",query)
        row(key("Find answer",true){
            val q=ask.text.toString().trim()
            if(q.isNotEmpty())insights("Answer",q) else alert("Enter a question")
        },key("Layout"){layout()},key("PDF"){pdf()})
        val options=listOf("Summary","Names & figures","Clauses","Deadlines","Actions","Compare")
        for(chunk in options.chunked(3))row(*chunk.map{v->key(v,mode==v){
            if(v=="Compare"){if(docs.size>1)compare() else alert("Select a second scan under Pages")}
            else insights(v,ask.text.toString())
        }}.toTypedArray())
        group(mode)
        note(when(mode){
            "Answer"->"Closest source passages. Check the page before relying on a match."
            "Clauses"->"Review these passages in context. This is not legal advice."
            "Names & figures"->"Possible names, dates and figures from the recognised text."
            else->"Extracts from the selected pages in export order."
        })
        val quotes=if(mode=="Answer")ScanBrief108.answer(docs,query)else ScanBrief108.extract(docs,mode)
        if(quotes.isEmpty())card("No matching text found. Try different wording or review the transcript.")
        quotes.take(120).forEach{q->card(q.display())}
        if(quotes.size>120)note("Showing the first 120 matches.")
    }
    private fun compare(){
        start("Compare");title("Changes from page 1")
        note("Red lines were removed. Green lines were added. Reordered lines are ignored.")
        for(i in 1 until docs.size){
            group("Page 1   →   Page ${i+1}")
            if(docs[0].text.isBlank() || docs[i].text.isBlank()){note("No text to compare on one of the pages.");continue}
            val delta=ScanBrief108.changes(docs.first().text,docs[i].text)
            if(delta.isEmpty())card("No line changes detected")
            delta.take(100).forEach{card(it,if(it.startsWith("+"))green else 0xffff887d.toInt())}
            if(delta.size>100)note("Showing 100 of ${delta.size} changed lines.")
        }
    }
    internal fun temp(suffix:String,write:(File)->Unit):File{
        val f=File.createTempFile("desk108-",suffix,a.cacheDir)
        try{write(f);scannerReady108();return f}catch(t:Throwable){f.delete();throw t}
    }
    private fun pdf(){
        start("PDF")
        title("Create PDF")
        val p=defaults
        val modes=listOf("Image","Searchable","PDF/A-2b")
        val buttons=a.row76()
        val hint=text("",14,cool108)
        fun draw(){
            buttons.removeAllViews()
            modes.forEachIndexed{i,s->buttons.add76(key(s,i==mode){mode=i;draw()},0,48,1f,3)}
            hint.text=when(mode){
                1->"Includes saved or offline text beneath the image. Hidden text can be extracted."
                2->"Archival copy with sRGB images and metadata. Image only."
                else->"Image only. No text recognition required."
            }
        }
        draw();column.add76(buttons);column.add76(hint)
        val name=input("Title and filename",p.title.ifBlank{docs.firstOrNull()?.name?:"DU scan"})
        row(key("Suggest name"){analyse{name.setText(docs.first().name)}})
        val author=input("Author",p.author)
        val subject=input("Subject",p.subject)
        val keywords=input("Keywords",p.keywords)
        group("Paper size   /   millimetres")
        val w=input("Width",p.widthMm.toString(),true)
        val h=input("Height",p.heightMm.toString(),true)
        row(key("A4"){w.setText("210");h.setText("297")},key("US Letter"){w.setText("216");h.setText("279")},
            key("Rotate"){val old=w.text.toString();w.setText(h.text);h.setText(old)})
        row(key("A3"){w.setText("297");h.setText("420")},key("A5"){w.setText("148");h.setText("210")})
        val dpi=input("Resolution cap · 72–600 dpi",p.dpi.toString(),true)
        val quality=input("JPEG quality · 35–100",p.quality.toString(),true)
        row(key("Compact"){dpi.setText("110");quality.setText("55")},key("Balanced"){dpi.setText("200");quality.setText("88")},key("High"){dpi.setText("300");quality.setText("96")})
        val bookmarks=CheckBox(a).apply{text="Page bookmarks";isChecked=p.bookmarks;setTextColor(Color.WHITE)}
        column.add76(bookmarks,-1,48)
        val numbering=input("Page numbers · clear to disable",p.numbering)
        note("Use {n} for page number and {total} for page count. Paper edges must be 40–1000 mm.")
        row(key("Export ${selected.size} page PDF",true){
            val settings=runCatching{
                PdfPlan108(name.text.toString().trim().ifBlank{"DU scan"},author.text.toString(),subject.text.toString(),keywords.text.toString(),
                    w.text.toString().toInt(),h.text.toString().toInt(),quality.text.toString().toInt(),dpi.text.toString().toInt(),
                    mode==1,mode==2,bookmarks.isChecked,numbering.text.toString())
            }.getOrElse{alert("Check paper size, quality and resolution");return@key}
            defaults=settings
            fun generate(){
                val files=selected.toList()
                val readings=files.map{cache[it]?:DocScan108(Structure108(emptyList(),1,emptyList()),emptyList())}
                if(settings.search && readings.any{it.ink.isEmpty()}){
                    alert("At least one page has no readable text. Save a transcript or choose Image.");return
                }
                task("Creating PDF…",{temp(".pdf"){ScanFiles108.pdf(a,it,files,readings,settings)}}){
                    val safe=settings.title.replace(Regex("""[^\p{L}\p{N} _.-]"""),"_").take(70)
                    export(it,"application/pdf","$safe.pdf")
                }
            }
            if(settings.search)analyse{generate()}else generate()
        })
    }
}
