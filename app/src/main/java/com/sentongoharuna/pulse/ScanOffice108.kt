package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.*
import android.graphics.Color
import android.net.Uri
import android.provider.CalendarContract
import android.security.KeyChain
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.util.*
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

/** Only the profile explicitly saved by the operator is retained. Templates contain labels only. */
internal object ScanVault108{
    private const val alias="du.scan108.form"
    private fun file(a:Context)=AtomicFile(File(a.noBackupFilesDir,"scan108-profile"))
    internal fun key(alias:String=ScanVault108.alias):SecretKey{
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (store.getKey(alias,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance("AES","AndroidKeyStore").run{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }
    fun save(a:Context,values:Map<String,String>){
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key())}
        val data=cipher.iv+cipher.doFinal(JSONObject(values).toString().toByteArray())
        val f=file(a);val stream=f.startWrite()
        try{stream.write(data);f.finishWrite(stream)}catch(e:Throwable){f.failWrite(stream);throw e}
    }
    fun read(a:Context):Map<String,String>{
        val f=file(a)
        if(!f.baseFile.exists())return emptyMap()
        val bytes=f.readFully()
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{
            init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOf(12)))
        }
        val json=JSONObject(cipher.doFinal(bytes,12,bytes.size-12).toString(Charsets.UTF_8))
        return json.keys().asSequence().associateWith{json.getString(it)}
    }
    fun clear(a:Context){file(a).delete()}
}

internal class ScanOffice108(private val desk:ScanDesk108){
    private var forms=mutableMapOf<File,LinkedHashMap<String,String>>()
    private val annotations=mutableMapOf<File,MutableList<Mark108>>()
    private var currentTool="Sign"
    private var ink=0xff1239ad.toInt()
    private var wording=""
    private var requestNote=""
    private var requestEmail=""
    private fun fileName(n:Int)="Scan "+(n+1)

    private var bills=listOf<ScanRecords108.Expense>()
    fun openFinance()=with(desk){
        val source=docs.toList()
        task("Checking amounts…",{source.map{scannerReady108();ScanRecords108.expense(it.text)}}){
            bills=it;finance()
        }
    }
    fun openForms()=with(desk){
        val todo=selected.zip(docs).filterNot{it.first in forms}
        task("Reading responses…",{todo.associate{(f,doc)->scannerReady108();f to ScanRecords108.fields(doc)}}){
            forms.putAll(it);form()
        }
    }
    private fun finance(n:Int=0):Unit=with(desk){
        start("Expenses")
        val records=bills
        val item=records[n]
        title(item.merchant.ifBlank{"Check merchant"})
        group(item.kind+"   /   "+item.category+"   ·   "+item.code)
        if(records.size>1)row(key("‹ Prev"){finance((n+records.size-1)%records.size)},text(fileName(n)+" / "+records.size),key("Next ›"){finance((n+1)%records.size)})
        card("Total     "+item.money(item.total)+"\nTaxes    "+item.money(item.tax)+"\n"+item.check,if(item.check.startsWith("Matches"))green else honey108)
        row(key("Report",true){report(records)},key("Export CSV"){csv("DU-expenses"){ScanRecords108.accounting(records)}},key("Remind"){remind(item)})
        group("Invoice details")
        card("Reference   ·   "+item.ref.ifBlank{"Unknown"}+"\nIssued   ·   "+item.issued.ifBlank{"Unknown"}+"\nPayment due   ·   "+item.deadline.ifBlank{"Unknown"})
        group("Detected items   /   "+item.items.size)
        item.items.take(100).forEach{(label,price)->card(label+"    ·    "+item.money(price))}
        note("Check detected items and taxes against the original. Dates use day first. Edit Saved text in Scans to correct OCR. Reports count one document per scan.")
    }
    private fun report(entries:List<ScanRecords108.Expense>)=with(desk){
        start("Report")
        title("Expense report")
        note("Totals use the printed amounts. Review invoices for outstanding payments and duplicate receipts before posting.")
        ScanRecords108.report(entries).forEach{card(it)}
        group("Review   /   "+entries.count{!it.check.startsWith("Matches")})
        entries.forEachIndexed{i,item->row(key(fileName(i)+"    "+item.merchant+"    ·    "+item.money(item.total)){finance(i)})}
        row(key("Accounting CSV",true){csv("DU-expenses"){ScanRecords108.accounting(entries)}},
            key("Save report"){task("Writing summary…",{temp(".txt"){it.writeText(ScanRecords108.report(entries).joinToString("\n"))}}){
                export(it,"text/plain","DU-report.txt")
            }})
    }
    private fun csv(name:String,build:()->String)=with(desk){
        task("Writing records…",{temp(".csv"){it.writeText("\uFEFF"+build())}}){export(it,"text/csv","$name.csv")}
    }
    private fun remind(e:ScanRecords108.Expense)=with(desk){
        val field=EditText(a).apply{setText(e.deadline);hint="YYYY-MM-DD"}
        AlertDialog.Builder(a).setTitle("Confirm payment due date").setMessage("Opens Calendar at 9 am on this date. Choose your alert and save the event there.")
            .setView(field).setNegativeButton("Cancel",null).setPositiveButton("Calendar"){_,_->
                val day=ScanIdentity108.date(field.text.toString().trim())
                if(day==null){alert("Use a valid YYYY-MM-DD date");return@setPositiveButton}
                val begin=Calendar.getInstance().apply{time=day;set(Calendar.HOUR_OF_DAY,9)}.timeInMillis
                if(begin<=System.currentTimeMillis()){alert("Choose a future date");return@setPositiveButton}
                val intent=Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.Events.TITLE,"Invoice payment due")
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,begin+900000)
                runCatching{a.startActivity(intent)}.onFailure{alert("No calendar app available")}
            }.float1092()
    }
    fun form(n:Int=0):Unit=with(desk){
        start("Forms")
        val pages=selected.map{forms.getValue(it)}
        val data=pages[n]
        title(if(data.isEmpty())"Create form" else "Review form")
        group(fileName(n)+"   /   "+pages.size+"    ·    "+data.size+" fields")
        val count=text("",15,honey108,true)
        fun refresh(){
            count.text="Blank fields   ·   "+data.values.count{it.isBlank()}
        }
        column.add76(count);refresh()
        if(pages.size>1)row(key("‹ Prev"){form((n+pages.size-1)%pages.size)},key("Next ›"){form((n+1)%pages.size)})
        row(key("Fill blanks",true){
            task("Opening saved profile…",{ScanVault108.read(a)}){profile->
                var applied=0
                for((name,value) in data.toMap()){
                    val match=profile.entries.firstOrNull{it.key.equals(name,true)}
                    if(value.isBlank() && match!=null){data[name]=match.value;applied++}
                }
                form(n);alert("Filled $applied matching blanks")
            }
        },key("Profile"){profile(data)},key("Templates"){templates(n,data)})
        row(key("Add field"){newField(n,data)},key("Fillable PDF",true){
            val fields=data.toList()
            if(fields.isEmpty())alert("Add fields first")else task("Building form…",{temp(".pdf"){ScanMark108.form(it,fields)}}){
                export(it,"application/pdf","DU-form.pdf")
            }
        },key("Bulk CSV"){
            val snapshot=pages.map{it.toMap()}
            if(snapshot.all{it.isEmpty()})alert("No fields to export")else csv("DU-forms"){ScanRecords108.records(snapshot)}
        })
        note("PDF creates an editable response sheet for this scan. CSV includes all selected scans. Check mark rows from top to bottom, answers from left to right. Blank fields may be optional.")
        for((name,value) in data.toMap()){
            val box=input(name,value)
            fun colour(){box.scanField();box.setHintTextColor(if(box.text.isBlank())honey108 else Color.WHITE)}
            colour()
            box.addTextChangedListener(object:android.text.TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,i:Int,b:Int,c:Int){}
                override fun onTextChanged(s:CharSequence?,i:Int,b:Int,c:Int){}
                override fun afterTextChanged(s:android.text.Editable?){data[name]=s.toString();colour();refresh()}
            })
        }
        if(data.isNotEmpty())row(key("Remove field"){
            val names=data.keys.toTypedArray()
            AlertDialog.Builder(a).setTitle("Remove field").setItems(names){_,i->data.remove(names[i]);form(n)}.float1092()
        })
    }
    private fun newField(n:Int,data:MutableMap<String,String>)=with(desk){
        val label=EditText(a).apply{hint="Field name"}
        AlertDialog.Builder(a).setTitle("Add a field").setView(label).setNegativeButton("Cancel",null).setPositiveButton("Add"){_,_->
            val name=label.text.toString().trim().take(64)
            if(name.isBlank() || name in data || data.size>=100){alert("Use a unique name. Limit 100 fields.");return@setPositiveButton}
            data[name]="";form(n)
        }.float1092()
    }
    private fun profile(data:Map<String,String>)=with(desk){
        val keys=data.filterValues{it.isNotBlank()}.keys.toTypedArray()
        val allowed=BooleanArray(keys.size)
        AlertDialog.Builder(a).setTitle("Choose details to save").setMultiChoiceItems(keys,allowed){_,i,checked->allowed[i]=checked}
            .setNegativeButton("Cancel",null).setNeutralButton("Erase profile"){_,_->task("Clearing…",{ScanVault108.clear(a)}){alert("Profile erased")}}
            .setPositiveButton("Replace profile"){_,_->
                val values=keys.filterIndexed{i,_->allowed[i]}.associateWith{data.getValue(it)}
                if(values.isEmpty())alert("Select authorised details first")else task("Saving encrypted profile…",{ScanVault108.save(a,values)}){alert("Saved on this device")}
            }.float1092()
    }
    private fun templates(n:Int,data:MutableMap<String,String>)=with(desk){
        val prefs=a.duSharedPreferences("scan108-templates",0)
        val names=prefs.all.keys.sorted()
        AlertDialog.Builder(a).setTitle("Templates · labels only").setItems((listOf("+ Save current labels","Delete a template")+names).toTypedArray()){_,which->
            when(which){
                0->{
                    val field=EditText(a).apply{hint="Template name"}
                    AlertDialog.Builder(a).setTitle("Save labels").setView(field).setPositiveButton("Save"){_,_->
                        val name=field.text.toString().trim().take(50)
                        if(data.isEmpty() || name.isBlank() || name in names)alert("Use a new name and at least one field")
                        else{prefs.edit().putString(name,org.json.JSONArray(data.keys).toString()).apply();alert("Template saved")}
                    }.float1092()
                }
                1->AlertDialog.Builder(a).setTitle("Delete template").setItems(names.toTypedArray()){_,i->prefs.edit().remove(names[i]).apply()}.float1092()
                else->{
                    val fields=org.json.JSONArray(prefs.getString(names[which-2],"[]"))
                    for(i in 0 until fields.length())if(data.size<100)data.putIfAbsent(fields.getString(i),"")
                    form(n)
                }
            }
        }.float1092()
    }
    fun review(n:Int=0):Unit=with(desk){
        val file=selected[n]
        task("Opening review…",{ScanPages108.preview(Leaf108(file,""))}){photo->
            start("Review")
            val marks=annotations.getOrPut(file){mutableListOf()}
            val drawing=ScanMark108(a,photo,marks)
            val tools=listOf("Sign","Pen","Highlight","Text","Box","Oval","Arrow","Stamp","Watermark")
            val buttons=mutableListOf<TextView>()
            val caption=text("",14,honey108,true)
            fun choose(name:String){
                currentTool=name;drawing.tool=name
                caption.text=when(name){
                    "Sign"->"Sign with a finger or stylus on the page"
                    "Text","Stamp","Watermark"->"Enter wording below, then tap the page"
                    else->"Drag on the page to add a "+name.lowercase()
                }
                buttons.forEach{v->
                    val active=v.text==name
                    v.scanFace(active)

                }
            }
            if(selected.size>1)row(key("‹ Prev"){review((n+selected.size-1)%selected.size)},text(fileName(n)+" / "+selected.size),key("Next ›"){review((n+1)%selected.size)})
            column.add76(caption)
            column.add76(drawing,-1,310)
            row(key("Sign & stamp",true){
                val copy=photo.copy(android.graphics.Bitmap.Config.ARGB_8888,true)
                ScanMark108.render(android.graphics.Canvas(copy),copy.width.toFloat(),copy.height.toFloat(),marks)
                Sign1092(a,copy,io){layers->
                    if(marks.size+layers.size>250 || annotations.values.sumOf{items->items.count{it.seal!=null}}+layers.size>32)alert("Export these marks before adding more")
                    else{
                        marks+=layers.map{Mark108("Seal",0,"",mutableListOf(),it)}
                        drawing.invalidate()
                    }
                }.open()
            })
            for(tool in tools)buttons+=key(tool){
                if(tool=="Stamp"){
                    val labels=arrayOf("REVIEWED","APPROVED","REJECTED","Custom wording")
                    AlertDialog.Builder(a).setTitle("Use only with approval authority").setItems(labels){_,i->
                        wording=if(i==3)"" else labels[i];currentTool=tool;review(n)
                    }.float1092()
                }else choose(tool)
            }
            buttons.chunked(3).forEach{row(*it.toTypedArray())}
            choose(currentTool)
            val field=input("Comment, stamp or watermark",wording)
            field.addTextChangedListener(object:android.text.TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,i:Int,b:Int,c:Int){}
                override fun onTextChanged(s:CharSequence?,i:Int,b:Int,c:Int){}
                override fun afterTextChanged(s:android.text.Editable?){wording=s.toString()}
            })
            drawing.label={wording};drawing.warn={alert(it)};drawing.color=ink
            row(key("Ink colour"){
                val colors=intArrayOf(0xff1239ad.toInt(),Color.BLACK,0xffa60023.toInt(),0xff00683d.toInt())
                AlertDialog.Builder(a).setTitle("Choose ink").setItems(arrayOf("Blue","Black","Red","Green")){_,i->ink=colors[i];drawing.color=ink}.float1092()
            },key("Undo"){if(marks.isNotEmpty()){marks.removeAt(marks.lastIndex);drawing.invalidate()}},key("Clear page"){
                AlertDialog.Builder(a).setTitle("Clear all marks on this page?").setNegativeButton("Cancel",null)
                    .setPositiveButton("Clear"){_,_->marks.clear();drawing.invalidate()}.float1092()
            })
            row(key("Save PDF",true){output(null,false)},key("Certificate"){certificate()},key("Request"){request()})
            note("Save before leaving Documents. Drawings and stamps are visual marks. Certificate signing covers every selected page. Check the signer’s fingerprint separately.")
        }
    }
    private fun certificate()=with(desk){
        AlertDialog.Builder(a).setTitle("Digital signatures").setItems(arrayOf("Sign with Android certificate","Verify a DU signed PDF")){_,i->
            if(i==0){
                runCatching{
                    KeyChain.choosePrivateKeyAlias(a,{alias->a.runOnUiThread{
                        if(alias!=null && alive && screen=="Review")output(alias,false)
                    }},arrayOf("RSA","EC"),null,null,-1,null)
                }.onFailure{alert("No Android certificate picker available")}
            }else a.verifyDocument()
        }.float1092()
    }
    fun verify(uri:Uri)=with(desk){
        task("Checking PDF signature…",{
            val file=File.createTempFile("desk108-check-",".pdf",a.cacheDir)
            try{
                requireNotNull(a.contentResolver.openInputStream(uri)).use{input->
                    file.outputStream().use{out->
                        val b=ByteArray(65536)
                        var size=0
                        while(true){
                            scannerReady108()
                            val len=input.read(b);if(len<0)break
                            size+=len;require(size<=250000000)
                            out.write(b,0,len)
                        }
                    }
                }
                runCatching{ScanCertificate108.verify(file,::scannerReady108)}.getOrNull().also{scannerReady108()}
            }finally{file.delete()}
        }){result->
            val message=if(result==null)"Invalid signature or unsupported PDF. Only a single DU whole-file certificate signature is supported." else
                "Whole-file signature verified.\n"+result.certificate.subjectX500Principal.name+
                "\nCertificate dates · "+(if(result.inDate)"current" else "outside validity period")+
                "\nSHA-256\n"+result.fingerprint+"\n\nIssuer trust and revocation were not checked. Compare this fingerprint with the signer through a trusted channel."
            AlertDialog.Builder(a).setTitle("Signature check").setMessage(message).setPositiveButton("Done",null).float1092()
        }
    }
    private fun snapshot()=desk.selected.map{f->annotations[f].orEmpty().map{it.copy(points=it.points.toMutableList())}}
    private fun output(alias:String?,send:Boolean)=with(desk){
        val pages=selected.toList()
        val layers=snapshot()
        task(if(alias==null)"Preparing review…" else "Signing PDF…",{
            temp(".pdf"){file->
                ScanMark108.export(file,pages,layers,alias!=null)
                if(alias!=null){
                    scannerReady108()
                    val key=requireNotNull(KeyChain.getPrivateKey(a,alias))
                    val chain=requireNotNull(KeyChain.getCertificateChain(a,alias))
                    ScanCertificate108.sign(file,key,chain.toList(),::scannerReady108)
                }
            }
        }){file->
            if(send)share(file) else export(file,"application/pdf",if(alias==null)"DU-review.pdf" else "DU-signed.pdf")
        }
    }
    private fun request()=with(desk){
        val box=a.row76(true).apply{pad76(15,8)}
        val email=EditText(a).apply{hint="Recipient email";setText(requestEmail);isSingleLine=true}
        val message=EditText(a).apply{hint="Instructions or due date";setText(requestNote)}
        box.add76(email);box.add76(message)
        AlertDialog.Builder(a).setTitle("Request a signature").setView(box)
            .setMessage("Prepare a copy of all selected scans. Confirm you can share them. Check the recipient and attachment in your mail app before sending.")
            .setNegativeButton("Cancel",null).setPositiveButton("Prepare request"){_,_->
                requestEmail=email.text.toString().trim();requestNote=message.text.toString()
                if(!android.util.Patterns.EMAIL_ADDRESS.matcher(requestEmail).matches())alert("Enter a recipient address")
                else output(null,true)
            }.float1092()
    }
    private fun share(file:File)=with(desk){
        runCatching{
            val folder=File(a.cacheDir,"scans91/requests").apply{mkdirs()}
            folder.listFiles()?.filter{it.lastModified()<System.currentTimeMillis()-86400000L}?.forEach{it.delete()}
            val dest=File(folder,UUID.randomUUID().toString()+".pdf")
            check(file.renameTo(dest))
            val uri=FileProvider.getUriForFile(a,a.packageName+".camera.report",dest)
            val intent=Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,uri)
                .putExtra(Intent.EXTRA_EMAIL,arrayOf(requestEmail)).putExtra(Intent.EXTRA_SUBJECT,"Signature requested")
                .putExtra(Intent.EXTRA_TEXT,"Please review, sign and return the attached document.\n"+requestNote)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData=ClipData.newUri(a.contentResolver,"Review PDF",uri)
            a.startActivity(Intent.createChooser(intent,"Review recipient and send"))
        }.onFailure{file.delete();alert("Unable to share. Save the PDF instead.")}
    }
}
