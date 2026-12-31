package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.print.PrintManager
import android.text.InputType
import android.view.*
import android.webkit.*
import android.widget.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.nl.translate.*
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.*

internal fun Context.password109(ready:(String)->Unit){
    val fields=LinearLayout(this).apply{orientation=1;pad76(22,4)}
    fun password(title:String)=EditText(this).apply{
        isSingleLine=true;hint=title;isSaveEnabled=false
        inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        if(android.os.Build.VERSION.SDK_INT>=26)importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        fields.addView(this)
    }
    val one=password("Password");val two=password("Confirm password")
    val dialog=AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
        .setTitle("Protect PDF copy").setMessage("Use 8–64 printable ASCII characters. Keep the password safe. The source stays unchanged.")
        .setView(fields).setPositiveButton("Protect",null).setNegativeButton("Cancel",null).create()
    dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    dialog.float1092()
    dialog.getButton(-1).setOnClickListener{
        val value=one.text.toString()
        when{
            value.length !in 8..64 || !value.all{it.code in 32..126}->one.error="Use 8–64 printable ASCII characters"
            value!=two.text.toString()->two.error="Passwords differ"
            else->{one.text.clear();two.text.clear();dialog.dismiss();ready(value)}
        }
    }
}

internal class ScanTools109(private val a:Scanner108Activity){
    private val theme=android.R.style.Theme_Material_Dialog_Alert
    private fun key(name:String,active:Boolean=false,click:()->Unit)=a.type76(name,14,if(active)base108 else Color.WHITE,true).apply{
        gravity=Gravity.CENTER;scanFace(active)
        setOnClickListener{if(ScanPixels108.busy())toast("Paused for recording")else click()}
    }
    private fun toast(s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    fun menu(page:Boolean,action:(String)->Unit){
        val body=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(14,12)}
        val dialog=AlertDialog.Builder(a,theme).setView(ScrollView(a).apply{addView(body)}).create()
        fun group(s:String){body.add76(a.type76(s,13,honey108,true).apply{pad76(5,6)},-1,38)}
        fun options(vararg names:String){
            val line=a.row76()
            for(name in names)line.add76(key(name,name=="Office to PDF" || name=="Smart eraser"){
                dialog.dismiss();action(name)
            },0,52,1f,4)
            body.add76(line)
        }
        val title=a.row76()
        title.add76(a.type76(if(page)"Page tools" else "Scanner tools",23,Color.WHITE,true),0,50,1f,4)
        title.add76(key("Close"){dialog.dismiss()},75,42,0f,3)
        body.add76(title)
        if(page){
            group("RESTORE   /   CURRENT PAGE")
            options("Fold repair","Handwriting","Sign & stamp")
            options("Smart eraser","Remove answers")
            options("Old photo","Blueprint","Whiteboard")
            group("DOCUMENT PRESETS")
            options("Certificate","Contract","Exam paper")
            options("Bank card","Slides","Receipt")
            group("READ & EXPORT")
            options("Read QR","Count objects")
            options("Word + original","PowerPoint","Protect PDF")
            body.add76(a.type76("Save a copy before changing filters. Scan tools use the corrected page. Check every edit against your original.",14,cool108).apply{maxLines=5;pad76(5,10)})
        }else{
            group("CREATE A PDF")
            options("Office to PDF","Website to PDF")
            options("Photos to PDF","Scroll capture")
            group("LIBRARY")
            options("Search scans","Import PDF")
            group("FROM THE CAMERA")
            options("Fold repair","Handwriting","Sign & stamp")
            options("Read QR","Count objects","Bank card")
            options("Whiteboard","Slides","Blueprint")
            options("Certificate","Contract","Exam paper")
            options("Old photo","Remove answers")
            body.add76(a.type76("Choose a camera tool, then take or import one photo. For existing pages, select Tools on the finished preview.",14,cool108).apply{maxLines=5;pad76(5,10)})
        }
        dialog.float1092();dialog.window?.setLayout(-1,-2)
    }
    private fun review(title:String,note:String,content:View,keys:(android.app.Dialog,LinearLayout)->Unit){
        val body=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(12,10)}
        val d=android.app.Dialog(a,android.R.style.Theme_Material_NoActionBar).apply{setContentView(body)}
        body.add76(a.type76(title,21,Color.WHITE,true).apply{gravity=Gravity.CENTER_VERTICAL},-1,42)
        body.add76(a.type76(note,14,cool108).apply{maxLines=3;gravity=Gravity.CENTER_VERTICAL},-1,59)
        body.add76(content,-1,0,1f)
        val bar=a.row76()
        keys(d,bar)
        body.add76(bar)
        d.float1092()
        d.window?.apply{
            setLayout(-1,-1)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
    }
    fun inkReview(image:Bitmap,reading:Reading108,ready:(String)->Unit){
        val panel=ProofPage108(a,reading,image,null)
        if(a.resources.configuration.screenWidthDp<600)panel.toggle()
        review("Handwriting   /   Offline","English · Check all numbers and amber text. Tap the transcript to correct it.",panel){d,row->
            row.add76(key("Cancel"){d.dismiss()},0,50,1f,3)
            row.add76(key("Layout"){panel.toggle()},0,50,1f,3)
            row.add76(key("Review"){if(!panel.nextDoubt())toast("No marked characters")},0,50,1f,3)
            row.add76(key("Use text",true){
                val text=panel.editor.text.toString()
                if(text.isBlank())toast("Enter text first") else{d.dismiss();ready(text)}
            },0,50,1.2f,3)
        }
    }
    fun foldReview(previous:Bitmap,output:Bitmap,apply:()->Unit){
        val view=PageView108(a).apply{display(output)}
        review("Fold repair","Rebuilt from the original crop. Compare fine print and signatures. Hidden text may need another photo.",view){d,row->
            var after=true
            row.add76(key("Cancel"){d.dismiss()},0,50,1f,3)
            lateinit var toggle:TextView
            toggle=key("Before"){
                after=!after;view.display(if(after)output else previous)
                toggle.text=if(after)"Before" else "Repaired"
            }
            row.add76(toggle,0,50,1f,3)
            row.add76(key("Keep repair",true){d.dismiss();apply()},0,50,1.3f,3)
        }
    }

    fun erase(image:Bitmap,action:(Rect,Boolean)->Unit){
        val content=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(10,8)}
        val rect=RectF()
        val words=CheckBox(a).apply{setTextColor(Color.WHITE);text="Expand to touched words with offline OCR"}
        val surface=object:View(a){
            val frame=RectF()
            val pen=Paint(Paint.FILTER_BITMAP_FLAG)
            var x0=0f;var y0=0f
            override fun onDraw(canvas:Canvas){
                val scale=min(width.toFloat()/image.width,height.toFloat()/image.height)
                val dx=(width-scale*image.width)/2;val dy=(height-scale*image.height)/2
                frame.set(dx,dy,width-dx,height-dy)
                canvas.drawBitmap(image,null,frame,pen)
                if(!rect.isEmpty){
                    val p=Paint().apply{color=0x66f7a100}
                    canvas.drawRect(rect,p);p.color=honey108;p.style=Paint.Style.STROKE;p.strokeWidth=4f;canvas.drawRect(rect,p)
                }
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                val x=e.x.coerceIn(frame.left,frame.right);val y=e.y.coerceIn(frame.top,frame.bottom)
                if(e.action==0){x0=x;y0=y}
                rect.set(min(x0,x),min(y0,y),max(x0,x),max(y0,y));invalidate()
                return true
            }
        }
        content.add76(a.type76("Drag across an unwanted mark",18,Color.WHITE,true),-1,48)
        content.add76(surface,-1,0,1f)
        content.add76(words,-1,52)
        val dialog=AlertDialog.Builder(a,theme).setView(content).create()
        val line=a.row76()
        line.add76(key("Cancel"){dialog.dismiss()},0,48,1f,4)
        line.add76(key("Repair paper",true){
            val f=surface.frame
            if(rect.width()<4 || rect.height()<4){toast("Draw a box first");return@key}
            val sx=image.width/f.width();val sy=image.height/f.height()
            dialog.dismiss()
            action(Rect(((rect.left-f.left)*sx).toInt(),((rect.top-f.top)*sy).toInt(),
                ((rect.right-f.left)*sx).roundToInt(),((rect.bottom-f.top)*sy).roundToInt()),words.isChecked)
        },0,48,1f,4)
        content.add76(line);dialog.float1092();dialog.window?.setLayout(-1,-1)
    }
    fun query(title:String,hintText:String,action:(String)->Unit){
        val input=EditText(a).apply{hint=hintText;isSingleLine=true;isSaveEnabled=false}
        AlertDialog.Builder(a,theme).setTitle(title).setView(input).setNegativeButton("Cancel",null)
            .setPositiveButton("Continue"){_,_->input.text.toString().trim().takeIf{it.isNotBlank()}?.let(action)}.float1092()
    }
    fun website(captured:(Bitmap)->Unit){
        query("Open a public page for printing","https://…"){s->
            val uri=Uri.parse(s)
            if(uri.scheme!="https" || uri.host.isNullOrBlank() || uri.userInfo!=null){toast("Enter an HTTPS address");return@query}
            val web=object:WebView(a){
                fun fullHeight()=computeVerticalScrollRange()
            }
            web.settings.apply{javaScriptEnabled=false;allowFileAccess=false;allowContentAccess=false;domStorageEnabled=false
                mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW;setSupportMultipleWindows(false)}
            val body=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(8,8)}
            val title=a.type76("Loading…",14,honey108,true)
            val dialog=AlertDialog.Builder(a,theme).setView(body).create()
            body.add76(title,-1,40)
            body.add76(web,-1,0,1f)
            val line=a.row76()
            line.add76(key("Close"){dialog.dismiss()},0,48,1f,4)
            val print=key("Print / Save PDF",true){
                runCatching{(a.getSystemService(Context.PRINT_SERVICE) as PrintManager).print("DU website",web.createPrintDocumentAdapter("DU website"),null)}
                    .onFailure{toast("Print service unavailable")}
            }.apply{isEnabled=false}
            val capture=key("Long shot"){
                val w=web.width;val h=web.height;val total=web.fullHeight()
                if(w<1 || h<1 || total<1 || total.toLong()>h*32L){toast("Use Print for very long pages");return@key}
                val scale=minOf(1.0,8000.0/total,sqrt(5000000.0/(w.toDouble()*total))).toFloat()
                val picture=Bitmap.createBitmap(max(1,(scale*w).roundToInt()),max(1,(scale*total).roundToInt()),Bitmap.Config.ARGB_8888)
                val canvas=Canvas(picture)
                canvas.drawColor(Color.WHITE);canvas.scale(scale,scale)
                line.visibility=View.INVISIBLE
                web.setOnTouchListener{_,_->true}
                fun grab(y:Int){
                    if(!dialog.isShowing || a.isDestroyed || ScanPixels108.busy()){
                        picture.recycle()
                        if(dialog.isShowing)dialog.dismiss()
                        return
                    }
                    title.text="Capturing page  ·  ${(y*100L/total)}%"
                    web.scrollTo(0,y)
                    web.postVisualStateCallback(y.toLong(),object:WebView.VisualStateCallback(){
                        override fun onComplete(requestId:Long){
                            if(!dialog.isShowing || ScanPixels108.busy() || a.isDestroyed){
                                picture.recycle()
                                if(dialog.isShowing)dialog.dismiss()
                                return
                            }
                            val top=web.scrollY
                            canvas.save()
                            canvas.clipRect(0,y,w,min(total,top+h))
                            canvas.translate(0f,top.toFloat())
                            web.draw(canvas)
                            canvas.restore()
                            if(top+h>=total || top+h<=y){dialog.dismiss();captured(picture)}
                            else web.post{grab(top+h)}
                        }
                    })
                }
                grab(0)
            }.apply{isEnabled=false}
            line.add76(capture,0,48,1.25f,4)
            line.add76(print,0,48,1.55f,4)
            body.add76(line)
            web.webViewClient=object:WebViewClient(){
                var failed=false
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
                override fun shouldInterceptRequest(view:WebView,request:WebResourceRequest):WebResourceResponse?{
                    return if(request.url.scheme=="https" && request.url.host==uri.host && !ScanPixels108.busy())null
                    else WebResourceResponse("text/plain","UTF-8",byteArrayOf().inputStream())
                }
                override fun onReceivedError(view:WebView,r:WebResourceRequest,e:WebResourceError){if(r.isForMainFrame)failed=true}
                override fun onPageFinished(view:WebView,url:String){
                    title.text=if(failed)"Could not load this page" else uri.host
                    print.isEnabled=!failed;capture.isEnabled=!failed
                }
            }
            dialog.setOnDismissListener{web.stopLoading();body.removeView(web);web.destroy()}
            dialog.float1092();dialog.window?.setLayout(-1,-1);web.loadUrl(s)
        }
    }
    fun languages(text:String,action:(String,String)->Unit){
        if(text.isBlank()){toast("Enter text first");return}
        val codes=TranslateLanguage.getAllLanguages().sortedBy{Locale.forLanguageTag(it).displayLanguage}
        val names=codes.map{Locale.forLanguageTag(it).displayLanguage}
        val box=a.row76(true).apply{setBackgroundColor(Color.TRANSPARENT);pad76(18,16)}
        fun selector(label:String,default:String):Spinner{
            box.add76(a.type76(label,14,honey108,true),-1,32)
            val spinner=Spinner(a).apply{
                adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,names)
                setSelection(codes.indexOf(default).coerceAtLeast(0))
            }
            box.add76(spinner,-1,54);return spinner
        }
        val from=selector("From","en");val to=selector("Translate into","sw")
        box.add76(a.type76("Translation runs on this device. Missing language packs download over Wi-Fi. Check the new copy before sharing.",14,cool108).apply{maxLines=6;pad76(2,10)})
        val row=a.row76();box.add76(row)
        val dialog=AlertDialog.Builder(a,theme).setView(box).create()
        row.add76(key("Cancel"){dialog.dismiss()},0,48,1f,3)
        row.add76(key("Translate",true){
            if(from.selectedItemPosition==to.selectedItemPosition)toast("Choose two languages")
            else{dialog.dismiss();action(codes[from.selectedItemPosition],codes[to.selectedItemPosition])}
        },0,48,1f,3)
        dialog.float1092()
    }
    fun translate(text:String,from:String,to:String):String{
        val client=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(from).setTargetLanguage(to).build())
        try{
            scannerReady108()
            Tasks.await(client.downloadModelIfNeeded(com.google.mlkit.common.model.DownloadConditions.Builder().requireWifi().build()),90,TimeUnit.SECONDS)
            return text.lines().joinToString("\n"){line->line.chunked(900).joinToString(" "){
                scannerReady108();Tasks.await(client.translate(it),20,TimeUnit.SECONDS)
            }}
        }finally{client.close()}
    }
}
