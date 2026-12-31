package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.*
import android.provider.CalendarContract
import android.view.WindowManager
import android.widget.*
import org.json.*
import java.text.DateFormat
import java.util.*
import java.util.concurrent.Executor

internal class SigningDesk1093(private val a:Scanner108Activity,private val io:Executor){
    private val prefs=a.duSharedPreferences("signing-1093",0)
    private val locked get()=prefs.getBoolean("auth",false)
    private var picker:((Uri)->Unit)?=null
    private fun toast(s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    private fun dialog(d:AlertDialog.Builder){
        val win=d.create()
        win.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        win.float1092()
    }
    private fun menu(title:String,items:List<String>,choose:(Int)->Unit){
        dialog(AlertDialog.Builder(a).setTitle(title).setItems(items.toTypedArray()){_,i->choose(i)}.setNegativeButton("Close",null))
    }
    fun audit(event:String){
        io.execute{runCatching{SigningStore1093.log(a,event)}.onFailure{
            a.runOnUiThread{if(!a.isDestroyed)toast("History unavailable for this action")}
        }}
    }
    private fun <T> work(block:()->T,done:(T)->Unit){
        io.execute{
            val result=runCatching{scannerReady108();block()}
            a.runOnUiThread{
                if(!a.isDestroyed && !a.isFinishing)result.fold(done){
                    toast(if(ScanPixels108.busy())"Paused for recording" else "Could not complete. Check the file, password, saved marks and space.")
                }
            }
        }
    }
    fun gate(force:Boolean=false,action:()->Unit){
        if(ScanPixels108.busy()){toast("Paused for recording");return}
        if(!force && !locked){action();return}
        if(Build.VERSION.SDK_INT<28){toast("Use Android 9 or newer for biometric protection");return}
        val main=Executor{a.runOnUiThread(it)}
        runCatching{
            val b=BiometricPrompt.Builder(a).setTitle("Unlock DU signing tools")
                .setSubtitle("Confirm with an enrolled biometric")
                .setNegativeButton("Cancel",main){_,_->}
            if(Build.VERSION.SDK_INT>=30)b.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            b.build().authenticate(CancellationSignal(),main,object:BiometricPrompt.AuthenticationCallback(){
                override fun onAuthenticationError(code:Int,msg:CharSequence){toast(msg.toString())}
                override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                    if(!a.isFinishing && !a.isDestroyed && !ScanPixels108.busy())action()
                }
            })
        }.onFailure{toast("Check fingerprint or biometric enrolment in Android settings")}
    }
    fun pick(intent:Intent,done:(Uri)->Unit){
        if(picker!=null)return
        picker=done
        runCatching{a.startActivityForResult(intent.addCategory(Intent.CATEGORY_OPENABLE),193)}
            .onFailure{picker=null;toast("No document picker found")}
    }
    fun receive(uri:Uri?){
        val next=picker;picker=null
        if(uri!=null && !ScanPixels108.busy())next?.invoke(uri)
    }
    fun logo(done:(Bitmap)->Unit){
        pick(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")){uri->
            work({
                val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                a.contentResolver.openInputStream(uri).use{BitmapFactory.decodeStream(it,null,o)}
                require(o.outWidth>0 && o.outHeight>0)
                o.inJustDecodeBounds=false;o.inSampleSize=1
                while(maxOf(o.outWidth,o.outHeight)/o.inSampleSize>700)o.inSampleSize*=2
                a.contentResolver.openInputStream(uri).use{requireNotNull(BitmapFactory.decodeStream(it,null,o))}
            },done)
        }
    }
    fun open(){
        menu("Signing tools",listOf("Biometric lock · "+if(locked)"On" else "Off","Signing requests","History & audit report",
            "Back up saved marks","Restore marks","Button appearance")){n->
            when(n){
                0->gate(true){
                    val on=!locked
                    prefs.edit().putBoolean("auth",on).apply()
                    toast(if(on)"Unlock required for saved marks, drafts, requests and history" else "Biometric lock off")
                    audit(if(on)"Lock enabled" else "Lock disabled")
                }
                1->gate{requests()}
                2->gate{history()}
                3,4->{
                    if(Build.VERSION.SDK_INT<26){toast("Encrypted transfer requires Android 8 or newer");return@menu}
                    val backup=n==3
                    val i=if(backup)Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,"DU-marks.dumarks")
                        else Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                    pick(i){uri->gate{password(uri,backup)}}
                }
                5->a.style1093.open()
            }
        }
    }
    private fun password(uri:Uri,backup:Boolean){
        val body=a.row76(true)
        fun field(title:String)=EditText(a).apply{
            inputType=129;hint=title;isSaveEnabled=false;scanField()
            if(Build.VERSION.SDK_INT>=26)importantForAutofill=android.view.View.IMPORTANT_FOR_AUTOFILL_NO
            body.add76(this,-1,52)
        }
        val pw=field("At least 12 characters")
        val confirm=if(backup)field("Repeat password") else null
        dialog(AlertDialog.Builder(a).setTitle(if(backup)"Encrypt saved marks" else "Restore saved marks")
            .setMessage(if(backup)"Keep your password safe. Only saved names and marks are included." else "Existing names are skipped. Maximum 30 saved marks.")
            .setView(body).setNegativeButton("Cancel",null).setPositiveButton("Continue"){_,_->
                if(pw.length()<12 || (confirm!=null && !pw.text.toString().contentEquals(confirm.text))){
                    toast("Enter a matching password of at least 12 characters");return@setPositiveButton
                }
                val chars=CharArray(pw.length()){pw.text[it]};pw.text.clear();confirm?.text?.clear()
                work({
                    try{
                        if(backup){
                            requireNotNull(a.contentResolver.openOutputStream(uri,"wt")).use{SigningStore1093.backup(a,it,chars)}
                            "Encrypted marks exported"
                        }else{
                            val n=requireNotNull(a.contentResolver.openInputStream(uri)).use{SigningStore1093.restore(a,it,chars)}
                            "Restored $n marks"
                        }
                    }finally{chars.fill(' ')}
                }){audit(it);toast(it)}
            })
    }
    private fun history(){
        work({SigningStore1093.list(a,"events")}){rows->
            val report=buildString{
                appendLine("DU Camera · Local signing history")
                appendLine("Device time · actions recorded locally")
                for(i in rows.length()-1 downTo 0){
                    val row=rows.getJSONObject(i)
                    appendLine(DateFormat.getDateTimeInstance().format(Date(row.getLong("time")))+"  "+row.getString("action"))
                }
            }
            dialog(AlertDialog.Builder(a).setTitle("Last 500 actions").setMessage(report)
                .setPositiveButton("Export TXT"){_,_->
                    pick(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").putExtra(Intent.EXTRA_TITLE,"DU-signing-log.txt")){uri->
                        gate{work({requireNotNull(a.contentResolver.openOutputStream(uri,"wt")).use{it.write(report.toByteArray())}}){toast("Saved report")}}
                    }
                }.setNegativeButton("Close",null))
        }
    }
    fun recordRequest(emails:String,note:String){
        val id=UUID.randomUUID().toString()
        work({
            val rows=SigningStore1093.list(a,"requests")
            emails.split(",").forEach{
                if(rows.length()>=250)rows.remove(0)
                rows.put(JSONObject().put("id",id).put("email",it.trim()).put("note",note.take(400))
                    .put("time",System.currentTimeMillis()).put("state","Prepared"))
            }
            SigningStore1093.set(a,"requests",rows)
        }){audit("Prepared request · "+emails.split(",").size+" recipients");toast("Track progress under Signing → Signing requests")}
    }
    private fun requests(){
        work({SigningStore1093.list(a,"requests")}){rows->
            if(rows.length()==0){toast("Choose Documents → Review → Request to prepare a signature request");return@work}
            val order=(rows.length()-1 downTo 0).toList()
            menu("Requests · manual status",order.map{
                val row=rows.getJSONObject(it)
                row.getString("state")+" · "+row.getString("id").take(5)+" · "+row.getString("email")
            }){which->
                val i=order[which];val row=rows.getJSONObject(i);val email=row.getString("email")
                val items=listOf("Sent","Signed","Declined","Waiting","Calendar reminder","Email reminder","Remove entry")
                val title="Request "+row.getString("id").take(5)+" · "+email
                val detail=row.getString("note")
                menu(title+"\n"+DateFormat.getDateInstance().format(Date(row.getLong("time")))+" · "+detail,items){n->
                    if(n==4 || n==5){
                        val intent=if(n==4)Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
                            .putExtra(CalendarContract.Events.TITLE,"Follow up · $title").putExtra(CalendarContract.Events.DESCRIPTION,detail)
                        else Intent(Intent.ACTION_SENDTO,Uri.fromParts("mailto",email,null)).putExtra(Intent.EXTRA_SUBJECT,"Signature reminder")
                            .putExtra(Intent.EXTRA_TEXT,"Please review and return the document.\n"+detail)
                        runCatching{a.startActivity(intent);audit("Opened reminder · "+row.getString("id").take(5))}.onFailure{toast("No compatible app available")}
                    }else{
                        if(n==6)rows.remove(i) else row.put("state",items[n])
                        work({SigningStore1093.set(a,"requests",rows)}){audit("Request "+row.getString("id").take(5)+" · "+items[n]);requests()}
                    }
                }
            }
        }
    }
}
