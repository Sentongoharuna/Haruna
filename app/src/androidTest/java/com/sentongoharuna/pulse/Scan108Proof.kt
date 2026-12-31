package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import java.io.File

private fun fixture108(c:Context):File{
    val sample=Bitmap.createBitmap(1080,1400,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(sample)
    canvas.drawColor(0xff373f45.toInt())
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    val page=Matrix()
    check(page.setPolyToPoly(floatArrayOf(0f,0f,800f,0f,800f,1120f,0f,1120f),0,
        floatArrayOf(158f,92f,953f,189f,891f,1316f,77f,1230f),0,4))
    canvas.concat(page)
    p.color=0xfffffefa.toInt()
    canvas.drawRect(0f,0f,800f,1120f,p)
    val ink=0xff162434.toInt()
    fun line(y:Float){
        p.color=0xffb0bbc3.toInt();canvas.drawRect(64f,y,736f,y+2,p)
    }
    fun text(s:String,x:Int,y:Int,size:Int,bold:Boolean=false,color:Int=ink){
        p.typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        p.textSize=size.toFloat();p.color=color;canvas.drawText(s,x.toFloat(),y.toFloat(),p)
    }
    p.color=0xffffbb00.toInt();canvas.drawRect(64f,65f,120f,121f,p)
    text("DU",72,102,26,true)
    text("FIELD SUPPLY",142,105,32,true);text("SAMPLE   /   108",534,100,24)
    line(162f);text("Receipt",64,252,66,true)
    text("Kampala   /   Uganda",64,300,26);text("14 APR 2026",544,297,24)
    line(356f);text("ITEM",64,408,23,true);text("QTY",466,408,23,true);text("UGX",645,408,23,true)
    listOf("Studio notebook","Drawing paper","Archive folder","Document sleeves").forEachIndexed{i,s->
        text(s,64,477+70*i,30);text("01",476,477+70*i,29)
        text(listOf("25,000","12,000","18,000","10,000")[i],620,477+70*i,29)
    }
    line(747f);text("Total",64,819,37,true);text("65,000",593,819,38,true)
    line(863f);text("Payment received",64,937,30,true)
    text("This is a sample document for scanner testing.",64,1002,25)
    text("DU CAMERA   /   SCAN TEST",64,1061,20,true)
    val file=File(c.cacheDir,"test108.jpg")
    file.outputStream().use{sample.compress(Bitmap.CompressFormat.JPEG,96,it)}
    sample.recycle();return file
}

internal fun scannerProof108(test:Instrumentation,c:Context){
    val dir=File(c.filesDir,"proof108").apply{mkdirs()}
    val camera=test.startActivitySync(ModeManager.intent(c,DevelopUgandaCameraPage.MAIN,ShootMode.VIDEO)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    lateinit var a:Scanner108Activity
    fun ui(action:()->Unit)=test.runOnMainSync(action)
    fun find(label:String,v:View=a.window.decorView):View?{
        if(!v.isShown)return null
        if((v is TextView && v.text.toString().startsWith(label)) || v.contentDescription==label)return v
        if(v is ViewGroup)for(i in 0 until v.childCount)find(label,v.getChildAt(i))?.let{return it}
        return null
    }
    fun waitFor(name:String,condition:()->Boolean){
        val until=SystemClock.elapsedRealtime()+if(name=="visible mode control")90000L else 45000L
        while(true){
            var ok=false;ui{ok=condition()}
            if(ok)return
            check(SystemClock.elapsedRealtime()<until){"Scanner timeout at $name"}
            SystemClock.sleep(120)
        }
    }
    fun shot(name:String){
        SystemClock.sleep(500)
        val b=requireNotNull(test.uiAutomation.takeScreenshot())
        File(dir,"$name.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        b.recycle()
    }
    val monitor=test.addMonitor(Scanner108Activity::class.java.name,null,false)
    try{
        val decor=camera.window.decorView
        waitFor("visible mode control"){
            camera.hasWindowFocus() && decor.findViewWithTag<View>("cam62_Mode")?.isShown==true
        }
        ui{check(requireNotNull(decor.findViewWithTag<View>("cam62_Mode")).performClick())}
        val rect=Rect()
        waitFor("Scanner in scrolling mode row"){
            val rail=decor.findViewWithTag<android.widget.HorizontalScrollView>("m4_strip")
            val scanner=decor.findViewWithTag<View>("m4_pick_SCANNER")
            val video=decor.findViewWithTag<View>("m4_pick_VIDEO")
            if(rail==null || scanner==null || video==null || scanner.width==0 || rail.width==0)false
            else{
                check(scanner.parent===video.parent && scanner.parent===rail.getChildAt(0))
                check(scanner.javaClass==video.javaClass && scanner.height==video.height)
                rail.scrollTo(scanner.left-(rail.width-scanner.width)/2,0)
                true
            }
        }
        waitFor("Scanner visible after scroll"){
            val key=decor.findViewWithTag<View>("m4_pick_SCANNER")
            key!=null && key.isShown && key.getGlobalVisibleRect(rect) && rect.width()==key.width &&
                rect.height()==key.height && rect.width()>0 && rect.height()>0
        }
        shot("ModePicker")
        val point=IntArray(2)
        // Startup relayout or the normal strip timeout can hide the row while the
        // emulator compresses a screenshot. Reopen it using the same user route.
        waitFor("Scanner ready for touch"){
            val key=decor.findViewWithTag<TextView>("m4_pick_SCANNER")
            if(key==null || !key.isShown){
                decor.findViewWithTag<View>("cam62_Mode")?.performClick()
                return@waitFor false
            }
            val rail=decor.findViewWithTag<android.widget.HorizontalScrollView>("m4_strip")
            if(!key.getGlobalVisibleRect(rect) || rect.width()!=key.width || rect.height()!=key.height){
                rail.scrollTo(key.left-(rail.width-key.width)/2,0)
                return@waitFor false
            }
            check(key.text.toString()=="Scanner")
            val guard=Any()
            Load104.cinema(guard,true)
            try{check(key.performClick())}finally{Load104.cinema(guard,false)}
            check(monitor.hits==0 && !camera.isFinishing)
            key.getLocationOnScreen(point)
            point[0]+=key.width/2;point[1]+=key.height/2
            true
        }
        val down=SystemClock.uptimeMillis()
        for(action in listOf(android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP)){
            val ev=android.view.MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,point[0].toFloat(),point[1].toFloat(),0)
            ev.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
            try{test.sendPointerSync(ev)}finally{ev.recycle()}
        }
        a=test.waitForMonitorWithTimeout(monitor,15000) as Scanner108Activity
        ui{check(camera.taskId==a.taskId && !camera.isFinishing)}
    }finally{test.removeMonitor(monitor)}
    fun tap(label:String){
        waitFor(label){find(label)!=null}
        ui{check(find(label)!!.performClick())}
    }
    try{
        waitFor("bound camera"){a.available() && find("0 SHEETS")!=null || a.available() && a.surface.papers.isNotEmpty()}
        shot("Camera")
        tap("Tools")
        waitFor("ScannerTools open"){!a.hasWindowFocus()}
        shot("ScannerTools")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        waitFor("ScannerTools closed"){a.hasWindowFocus()}
        tap("Fit");waitFor("fit page"){!a.surface.fill}
        tap("Fill");waitFor("fill viewfinder"){a.surface.fill}

        val key=Any()
        Load104.cinema(key,true)
        try{waitFor("capture priority"){!a.available() && find("Paused ·")!=null}}
        finally{Load104.cinema(key,false)}
        waitFor("camera resumes"){a.available() && find("Paused ·")==null}
        SystemClock.sleep(2200)
        tap("Capture page")
        waitFor("camera photo"){(a.surface.edit!=null || find("Compare")!=null) && a.surface.photo!=null}
        var ready=false
        ui{ready=find("Compare")!=null}
        if(ready)tap("Crop")
        val sample=fixture108(c)
        ui{a.importPhoto(Uri.fromFile(sample))}
        waitFor("automatic finish"){find("Compare")!=null && find("Magic Pro")!=null}
        shot("Magic")
        // An isolated sample checks ink extraction, the Android Keystore path and reuse.
        val source=Bitmap.createBitmap(480,300,Bitmap.Config.ARGB_8888)
        val target=Bitmap.createBitmap(640,800,Bitmap.Config.ARGB_8888)
        try{
            source.eraseColor(Color.WHITE)
            target.eraseColor(Color.WHITE)
            Canvas(source).drawCircle(240f,150f,85f,Paint().apply{color=Color.BLUE})
            val art=Seal1092.extract(source,RectF(0f,0f,1f,1f))
            check(Color.alpha(art.getPixel(1,1))==0)
            val store=SealLibrary1092(a)
            val previous=store.list().toSet()
            store.save("Scanner sample",art)
            val sample=store.list().single{it !in previous}
            try{
                val (title,ink)=store.read(sample,true)
                check(title=="Scanner sample")
                val copy=Seal1092.applyTo(target,listOf(Seal1092(requireNotNull(ink),.5f,.5f,.3f,20f)))
                check(copy.getPixel(320,400)==Color.BLUE && target.getPixel(320,400)==Color.WHITE)
                val draftId=SigningStore1093.draftKey(target)
                try{
                    SigningStore1093.save(a,draftId,listOf(Seal1092(ink,.4f,.35f,.3f,10f)))
                    val restored=SigningStore1093.resume(a,draftId).single()
                    check(restored.art.sameAs(ink) && restored.angle==10f && restored.x==.4f)
                    check(SigningStore1093.draftKey(copy)!=draftId)
                }finally{SigningStore1093.remove(a,draftId)}
                copy.recycle()
                ink.recycle()
            }finally{sample.delete();art.recycle()}
        }finally{source.recycle();target.recycle()}
        // Exercise the bundled native runtime and alphabet without network access or a key.
        val notes=Bitmap.createBitmap(920,180,Bitmap.Config.ARGB_8888)
        try{
            val page=Canvas(notes)
            page.drawColor(Color.WHITE)
            page.drawText("School visit 14 May",46f,108f,Paint(Paint.ANTI_ALIAS_FLAG).apply{
                typeface=Typeface.create("cursive",Typeface.NORMAL)
                textSize=64f
                color=0xff143472.toInt()
            })
            val reading=Pen1091.read(a,notes)
            check(reading.text.count{it.isLetter()}>=5){"Offline text recognition returned too little text"}
            check(reading.text.indices.all{i-> !reading.text[i].isDigit() || reading.doubt.any{i in it}})
        }finally{notes.recycle()}
        ui{check(a.surface.performClick())}
        waitFor("paper view open"){!a.hasWindowFocus()}
        shot("FullPaper")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        waitFor("return from paper view"){a.hasWindowFocus() && find("Compare")!=null}
        tap("Tools")
        waitFor("PageTools open"){!a.hasWindowFocus()}
        shot("PageTools")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        waitFor("PageTools closed"){a.hasWindowFocus()}
        tap("Paper Pro")
        waitFor("paper finish"){find("Compare")!=null && find("Paper Pro")!=null}
        shot("Paper")
        tap("Colour Pro")
        waitFor("colour finish"){find("Compare")!=null}
        shot("ColourPro")
        tap("Crop")
        waitFor("import"){a.surface.edit!=null && a.surface.photo?.width==1080 && find("Preview")!=null}
        ui{
            val e=requireNotNull(a.surface.edit)
            check(e.kind=="Receipt"){"Unexpected document type "+e.kind}
            check(e.page.area in .45f.. .75f){"Page area ${e.page.area}"}
            check(e.page.q[0].x in .10f.. .20f)
            check(e.page.q[0].y in .02f.. .12f)
        }
        shot("Crop")
        tap("Adjust")
        shot("Geometry")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        SystemClock.sleep(850)
        tap("Preview")
        waitFor("corrected"){find("Compare")!=null && a.surface.edit==null}
        shot("Corrected")
        tap("Clean on");waitFor("natural copy"){find("Clean off")!=null && find("Compare")!=null}
        tap("Clean off");waitFor("clean copy"){find("Clean on")!=null && find("Compare")!=null}
        tap("New document")
        waitFor("text copy"){find("Compare")!=null && !a.hasWindowFocus()}
        shot("NewDocument")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        waitFor("return to clean copy"){a.hasWindowFocus()}

        tap("Compare");shot("Original");tap("Compare")
        tap("Enhance")
        tap("Auto clean")
        waitFor("enhanced colour"){find("Done")!=null && find("Auto clean")!=null}
        shot("Enhance")
        tap("B & W")
        waitFor("B & W"){find("Done")!=null}
        ui{
            val image=requireNotNull(a.surface.photo)
            val colours=(0 until image.width step 13).flatMap{x->
                (0 until image.height step 15).map{y->image.getPixel(x,y)}
            }.toSet()
            check(colours==setOf(Color.BLACK,Color.WHITE))
        }
        shot("Mono")
        tap("Contrast")
        shot("Tools")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        SystemClock.sleep(850)
        tap("Grey")
        waitFor("Grey"){find("Done")!=null}
        tap("Reset")
        waitFor("Reset"){find("Done")!=null}
        tap("Done")
        tap("Inspect")
        tap("Inspect")
        tap("Save")
        waitFor("private copy"){find("Scans  01")!=null && find("Import")!=null}
        val files=File(c.filesDir,"scans108").listFiles()!!
        check(files.single{it.extension=="original"}.readBytes().contentEquals(sample.readBytes()))
        val out=BitmapFactory.decodeFile(files.single{it.extension=="jpg"}.path)
        check(minOf(out.width,out.height)>600)
        out.recycle()
        tap("Scans  01")
        waitFor("scan shelf"){find("My scans")!=null && find("Scan 01")!=null}
        shot("MyScans")
        tap("Scan 01")
        waitFor("library"){find("Export JPG")!=null}
        shot("Library")
        tap("Offline OCR")
        waitFor("offline text"){find("Save text")!=null || find("Recognition failed")!=null}
        shot("Proof")
        ui{
            val editor=find("Recognised text") as? android.widget.EditText
            check(editor!=null){"Offline OCR failed to open"}
            check(editor.text.contains("Receipt",true) || editor.text.contains("Payment",true)){"Missing receipt text"}
            editor.append("\nReviewed")
        }
        tap("Layout")
        shot("Stack")
        tap("Save text")
        waitFor("saved transcript"){find("Saved with this scan")!=null}
        tap("Back")
        tap("Saved text")
        waitFor("reopened text"){find("Save text")!=null}
        ui{check((find("Recognised text") as TextView).text.endsWith("Reviewed"))}
        tap("Back")
        tap("Documents")
        waitFor("workspace"){find("Document workspace")!=null}
        shot("Workspace")
        tap("Expenses")
        waitFor("expenses"){find("Export CSV")!=null}
        shot("Expenses")
        tap("Report")
        shot("Report")
        tap("‹ Back")
        tap("Forms")
        waitFor("forms"){find("Fillable PDF")!=null}
        shot("Forms")
        tap("‹ Back")
        tap("Review")
        waitFor("review"){find("Highlight")!=null}
        tap("Arrow")
        shot("Review")
        tap("‹ Back")
        tap("Layout")
        waitFor("structure"){find("DU  /  LAYOUT")!=null}
        shot("Structure")
        tap("Insights")
        waitFor("insights"){find("Find answer")!=null}
        shot("Insights")
        tap("PDF")
        tap("PDF/A-2b")
        waitFor("archive"){find("Archival copy")!=null}
        shot("Export")
        tap("‹ Back")
        tap("ID cards")
        waitFor("identity"){find("Print copy")!=null}
        shot("Identity")
        tap("‹ Back");tap("‹ Back")
        val jpg=files.single{it.extension=="jpg"}
        val scan=ScanFiles108.read(jpg)
        check(scan.saved && scan.text.contains("Reviewed"))
        for(archival in listOf(false,true)){
            val pdf=File(c.cacheDir,"probe-$archival.pdf")
            ScanFiles108.pdf(a,pdf,listOf(jpg,jpg),listOf(scan,scan),PdfPlan108("Proof",search=!archival,archive=archival))
            val fd=android.os.ParcelFileDescriptor.open(pdf,android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            android.graphics.pdf.PdfRenderer(fd).use{check(it.pageCount==2)}
            pdf.delete()
        }
        tap("Handwriting")
        waitFor("cloud dialog"){!a.hasWindowFocus()}
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        waitFor("cloud dismissed"){a.hasWindowFocus() && find("Original")!=null}
        tap("Original")
        waitFor("source view"){find("Corrected")!=null}
        tap("Camera")
        tap("Options")
        shot("Options")
        test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        SystemClock.sleep(500)
        // Valid image streams with trailing padding exercise both historical caps.
        val big=File(c.cacheDir,"range-proof.pdf")
        val subset=File(c.cacheDir,"range-subset.pdf")
        try{
            val page=BitmapFactory.decodeFile(jpg.path)
            val photo=try{ScanFiles108.encode(page,86)}finally{page.recycle()}
            val padded=photo.copy(jpeg=photo.jpeg.copyOf(maxOf(photo.jpeg.size,1200000)))
            ScanPdf108(PdfPlan108("Range",search=false)).save(big,110,byteArrayOf(),::scannerReady108){
                PdfSheet108(padded,emptyList(),"Page ${it+1}")
            }
            check(big.length()>120000000L)
            ScanStream108.open(c,Uri.fromFile(big)).use{input->
                check(input.count==110)
                input.export(subset,scanRange108("109","110",input.count),ScanOutput108.PDF,false){scannerReady108()}
            }
            ScanStream108.open(c,Uri.fromFile(subset)).use{check(it.count==2)}
            val ppt=File(c.cacheDir,"test109.pptx")
            val back=File(c.cacheDir,"office109.pdf")
            val protectedCopy=File(c.cacheDir,"protected109.pdf")
            try{
                ScanSlides109.write(ppt,2){photo}
                ScanConvert109.office(ppt,back)
                ScanStream108.open(c,Uri.fromFile(back)).use{check(it.count==2)}
                val pass=java.util.UUID.randomUUID().toString()
                ScanConvert109.protect(c,protectedCopy,pass){subset.copyTo(it,overwrite=true)}
                com.tom_roush.pdfbox.pdmodel.PDDocument.load(protectedCopy,pass).use{
                    check(it.isEncrypted && it.numberOfPages==2)
                }
            }finally{ppt.delete();back.delete();protectedCopy.delete()}
            ui{a.openPdf(Uri.fromFile(big))}
            waitFor("PDF viewer"){!a.hasWindowFocus()}
            shot("Range")
            test.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            waitFor("close viewer"){a.hasWindowFocus() && find("Import PDF")!=null}
        }finally{big.delete();subset.delete()}
        tap("PDF page editor")
        tap("Insert scan")
        val scanLabel=java.text.SimpleDateFormat("dd MMM yyyy  ·  HH:mm:ss",java.util.Locale.getDefault()).format(java.util.Date(jpg.lastModified()))
        tap(scanLabel)
        tap("Duplicate")
        tap("Move up")
        tap("Rotate")
        waitFor("page rotation"){find("PAGE 1   /   2")!=null}
        shot("Pages")
        tap("Book")
        waitFor("book"){find("Read contents")!=null}
        shot("Book")
        tap("Split spread")
        waitFor("seam"){find("Split left")!=null}
        shot("Spine")
        tap("Split left")
        waitFor("split"){find("Scan 1 / 3")!=null}
        val pageFile=File(c.cacheDir,"test-merge.pdf")
        val pages=listOf(Leaf108(jpg,"One","Reviewed"),Leaf108(jpg,"Two",rotation=90))
        ScanPages108.pdf(pageFile,pages,false)
        val imported=ScanPages108.importPdf(a,listOf(Uri.fromFile(pageFile)),2)
        check(imported.size==2)
        imported.forEach{it.file.delete()}
        pageFile.delete()
    }finally{
        ui{a.finish()}
        try{waitFor("return to Video"){camera.hasWindowFocus() && ModeManager.explicit(camera)==ShootMode.VIDEO}}
        finally{ui{camera.finish()}}
    }
}
