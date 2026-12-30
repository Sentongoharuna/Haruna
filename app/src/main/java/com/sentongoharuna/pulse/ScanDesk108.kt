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
    private val a:Scanner108Activity,private val all:List<File>,index:Int,private val io:ExecutorService,
    private val leave:()->Unit,private val export:(File,String,String)->Unit
){
    val root=a.row76(true).apply{setBackgroundColor(base108);pad76(12,6)}
    private val column=a.row76(true)
    private val scroll=ScrollView(a).apply{addView(column)}
    private val selected=mutableListOf(all[index])
    private val cache=mutableMapOf<File,DocScan108>()
    private val docs get()=selected.mapNotNull{cache[it]}
    private var screen="Pages"
    private var busy=false
    private var page=0
    private var alive=true
    private val status=text("",13,honey108)
    private var defaults=PdfPlan108("")
    private var mode=1
    private val day=SimpleDateFormat("dd MMM yyyy  ·  HH:mm:ss",Locale.getDefault())
    private val green=0xff49d2a8.toInt()
    private fun text(value:String,size:Int=15,colour:Int=Color.WHITE,heavy:Boolean=false)=TextView(a).apply{
        text=value;textSize=size.toFloat();setTextColor(colour)
        typeface=if(heavy)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        gravity=Gravity.CENTER_VERTICAL;includeFontPadding=false;pad76(5,5)
    }
    private fun key(label:String,on:Boolean=false,fn:()->Unit)=text(label,14,if(on)base108 else Color.WHITE,true).apply{
        gravity=Gravity.CENTER;background=a.shape76(if(on)honey108 else panel108,0,11)
        setOnClickListener{if(!busy)fn()}
    }
    private fun row(vararg views:View){
        val line=a.row76()
        views.forEach{line.add76(it,0,48,1f,3)}
        column.add76(line)
    }
    private fun title(s:String){column.add76(text(s,21,Color.WHITE,true),-1,-2,0f,4)}
    private fun note(s:String){column.add76(text(s,14,cool108),-1,-2,0f,3)}
    private fun group(s:String){column.add76(text(s.uppercase(),13,honey108,true),-1,-2,0f,3)}
    private fun card(s:String,colour:Int=Color.WHITE){
        column.add76(text(s,16,colour).apply{
            background=a.shape76(panel108,0,12);pad76(13,12);setLineSpacing(0f,1.14f);setTextIsSelectable(true)
        },-1,-2,0f,3)
    }
    private fun input(h:String,value:String="",numeric:Boolean=false):EditText{
        column.add76(text(h,13,cool108))
        return EditText(a).apply{
            setText(value);setTextColor(Color.WHITE);textSize=16f;isSingleLine=true
            setBackgroundColor(panel108);pad76(12,8);contentDescription=h
            filters=arrayOf(android.text.InputFilter.LengthFilter(180))
            if(numeric)inputType=InputType.TYPE_CLASS_NUMBER
            column.add76(this,-1,46,0f,3)
        }
    }
    private fun alert(s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    init{
        val bar=a.row76()
        bar.add76(key("‹ Back"){back()},72,44)
        bar.add76(status,0,48,1f,5)
        root.add76(bar)
        root.add76(scroll,-1,0,1f)
        pages()
    }
    fun back(){
        if(busy){alert("Finish this operation first");return}
        if(screen=="Pages"){alive=false;leave()}else pages()
    }
    private fun start(target:String){
        screen=target;column.removeAllViews();scroll.scrollTo(0,0)
        status.text="DU  /  ${target.uppercase()}    ·    ${selected.size}"
    }
    private fun <T> task(label:String,work:()->T,next:(T)->Unit){
        if(busy || !alive)return
        if(ScanPixels108.busy()){alert("Paused for recording or a call");return}
        busy=true;status.text=label
        io.execute{
            val answer=runCatching{scannerReady108();work()}
            a.runOnUiThread{
                busy=false
                if(a.isFinishing || a.isDestroyed || !alive)return@runOnUiThread
                status.text="DU  /  ${screen.uppercase()}    ·    ${selected.size}"
                answer.fold(next){
                    alert(if(ScanPixels108.busy())"Paused for recording or a call" else "Could not finish. Check the scan or try image PDF.")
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
        title("Document workspace")
        note("Tap a scan to add or remove it. Numbers show export order. Analysis runs on this device.")
        row(key("Layout"){analyse{layout()}},key("Insights",true){analyse{insights()}},key("PDF"){pdf()})
        row(key("Compare"){if(selected.size<2)alert("Select two or more pages")else analyse{compare()}},
            key("Editable HTML"){analyse{saveHtml()}})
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
    private fun temp(suffix:String,write:(File)->Unit):File{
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
