package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.net.Uri
import android.os.*
import android.text.InputType
import android.view.WindowManager
import android.widget.EditText
import org.json.*
import java.io.*
import java.util.*
import java.util.zip.*
import javax.crypto.SecretKey

/** A transfer is separate from number recovery. Neither signing credentials nor
 * device trust decisions belong in this user-selected archive. */
internal object Vault87{
    private val groups=listOf("du.workflow83","du_operator_setup","camera_button_setup","du_appearance","camera_option_timing","coach87")
    private const val MAX=18*1024*1024
    private fun bytes(input:InputStream,max:Int):ByteArray{
        val out=ByteArrayOutputStream()
        val buf=ByteArray(32768)
        while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=max);out.write(buf,0,n)}
        return out.toByteArray()
    }
    fun export(c:Context,key:SecretKey):ByteArray{
        val user=Cloud84.me
        require(user.isNotBlank())
        val settings=JSONObject()
        for(g in groups){
            val rows=JSONArray()
            for((k,v)in c.duSharedPreferences(g,0).all){
                val type=when(v){is String->"s";is Int->"i";is Long->"l";is Float->"f";is Boolean->"b";else->continue}
                rows.put(JSONArray().put(k).put(type).put(v))
            }
            settings.put(g,rows)
        }
        val root=JSONObject().put("owner",user).put("schema",1).put("settings",settings)
            .put("history",Cloud84.history()).put("saved",Cloud84.saved()).put("chats",Mail86.archive87(user))
            .put("favourites",JSONArray(Pulse87.fav(c))).put("at",System.currentTimeMillis())
        val data=root.toString().toByteArray()
        require(data.size<=MAX&&user==Cloud84.me)
        val out=ByteArrayOutputStream()
        GZIPOutputStream(out).use{it.write(data)}
        return Box86.seal(key,"DU archive 87",out.toByteArray()).toByteArray()
    }
    fun open(stream:InputStream,key:SecretKey):JSONObject{
        val ciphertext=String(bytes(stream,26*1024*1024),Charsets.US_ASCII)
        val raw=Box86.open(key,"DU archive 87",ciphertext)
        val obj=JSONObject(String(GZIPInputStream(raw.inputStream()).use{bytes(it,MAX)},Charsets.UTF_8))
        require(obj.getInt("schema")==1&&obj.str("owner")==Cloud84.me&&Cloud84.me.isNotBlank())
        return obj
    }
    fun merge(c:Context,o:JSONObject):Int{
        val user=o.str("owner");require(Cloud84.me==user&&user.isNotBlank())
        val current=Cloud84.saved()
        val other=o.getJSONObject("saved")
        for(h in other.keys())if(Cloud84.handle(h)==h&&!current.has(h))current.put(h,other.str(h).take(65))
        val rows=listOf(Cloud84.history(),o.getJSONArray("history")).flatMap{a->(0 until a.length()).map{a.getJSONObject(it)}}
            .distinctBy{it.str("id")}.sortedByDescending{it.getLong("when")}.take(500)
        val writes=groups.map{g->
            val data=o.getJSONObject("settings").getJSONArray(g)
            val prefs=c.duSharedPreferences(g,0);val e=prefs.edit()
            for(i in 0 until data.length()){
                val row=data.getJSONArray(i);val k=row.getString(0)
                if(prefs.contains(k))continue
                when(row.getString(1)){
                    "s"->e.putString(k,row.getString(2))
                    "b"->e.putBoolean(k,row.getBoolean(2))
                    "i"->e.putInt(k,row.getInt(2))
                    "l"->e.putLong(k,row.getLong(2))
                    "f"->e.putFloat(k,row.getDouble(2).toFloat())
                }
            };e
        }
        val favourites=o.getJSONArray("favourites").items86().filter{it.isNotBlank()&&it==Cloud84.handle(it)&&it!=user}
        val count=Mail86.merge87(user,o.getJSONArray("chats"))
        check(user==Cloud84.me)
        writes.forEach{check(it.commit())}
        check(c.duSharedPreferences("network84",0).edit().putString("saved",current.toString()).putString("recent",JSONArray(rows).toString()).commit())
        Pulse87.saveFav(c,Pulse87.fav(c)+favourites)
        return count
    }
    fun check88(c:Context,archive:JSONObject):String{
        val user=archive.str("owner")
        require(user.isNotBlank()&&user==Cloud84.me)
        val saved=Cloud84.saved()
        val contacts=archive.getJSONObject("saved").keys().asSequence().toList()
        val calls=Cloud84.history().ids88()
        val wanted=archive.getJSONArray("history").ids88()
        val messages=archive.getJSONArray("chats").ids88()
        val have=Mail86.ids88(user)
        val settings=groups.flatMap{g->
            val rows=archive.getJSONObject("settings").getJSONArray(g)
            val prefs=c.duSharedPreferences(g,0)
            (0 until rows.length()).map{prefs.contains(rows.getJSONArray(it).getString(0))}
        }
        return "Account   "+Cloud84.label(user)+"\nRecords found on this phone / archive\n"+
            "Messages   "+messages.count{it in have}+" / "+messages.size+
            "\nContacts   "+contacts.count{saved.has(it)}+" / "+contacts.size+
            "\nCalls   "+wanted.count{it in calls}+" / "+wanted.size+
            "\nSettings present   "+settings.count{it}+" / "+settings.size+
            "\n\nExisting preferences take priority. Only the latest 500 calls are kept. Keep the original phone until you check any differences."
    }
    private fun JSONArray.ids88()=(0 until length()).map{getJSONObject(it).str("id")}.toSet()
    fun csv(rows:List<JSONObject>):String=buildString{
        append("Local time,DU number,Call,Video,Seconds,Media bytes,Route,Interruptions,Disconnected ms,Network switches\r\n")
        fun safe(x:String)="\""+(if(x.trimStart().firstOrNull() in listOf('=','+','-','@'))"'" else "")+x.replace("\"","\"\"")+"\""
        for(j in rows){
            append(listOf(longTime86(j.optLong("when")),Cloud84.label(j.str("h")),j.str("what"),j.optBoolean("video86").toString(),
                j.str("seconds87"),j.str("bytes87"),j.str("route87"),j.str("drops88"),j.str("gap88"),j.str("routes88")).joinToString(","){safe(it)}).append("\r\n")
        }
    }
}
internal class Archive87(private val a:Chat86Activity){
    private var log=""
    private fun pick(n:Int,mime:String,name:String=""){
        val intent=Intent(if(name.isEmpty())Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(mime)
        if(name.isNotBlank())intent.putExtra(Intent.EXTRA_TITLE,name)
        runCatching{a.startActivityForResult(intent,n)}.onFailure{a.info76("Storage","Choose a document provider on this phone.")}
    }
    fun csv(rows:List<JSONObject>){
        val snapshot=Vault87.csv(rows)
        AlertDialog.Builder(a).setTitle("Export "+rows.size+" calls?").setMessage("This readable CSV includes DU numbers, call times, duration and data use. Choose a private folder.")
            .setNegativeButton("Cancel",null).setPositiveButton("Export"){_,_->log=snapshot;pick(8703,"text/csv","DU-calls.csv")}.show()
    }
    fun export(){pick(8701,"application/octet-stream","DU-90-"+System.currentTimeMillis()+".du87")}
    fun restore(){pick(8702,"*/*")}
    private fun staging89()=File(a.noBackupFilesDir,"pending89-"+Cloud84.me.hashCode()+".part")
    fun pending89()=staging89().length()
    fun clear89(){staging89().delete()}
    // Only ciphertext is staged. For a seekable document resume at the previous offset.
    // Authenticated decryption checks the entire result, including the retained prefix.
    @Synchronized private fun read89(uri:Uri,key:SecretKey):JSONObject{
        val user=Cloud84.me
        require(user.isNotEmpty())
        val file=staging89()
        val marker="resume89."+user
        val prefs=Pulse87.prefs(a)
        val ref=android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray()),android.util.Base64.NO_WRAP)
        if(prefs.getString(marker,null)!=ref)require(!file.exists()||file.delete())
        check(prefs.edit().putString(marker,ref).commit())
        requireNotNull(a.contentResolver.openInputStream(uri)).use{stream->
            val offset=file.length()
            val resume=offset>0&&stream is FileInputStream&&runCatching{stream.channel.position(offset);true}.getOrDefault(false)
            if(!resume&&offset>0){
                requireNotNull(a.contentResolver.openInputStream(uri)).use{copy89(it,file,false)}
            }else copy89(stream,file,resume)
        }
        require(user==Cloud84.me)
        return try{file.inputStream().use{Vault87.open(it,key)}}finally{
            file.delete();prefs.edit().remove(marker).apply()
        }
    }
    private fun copy89(stream:InputStream,file:File,append:Boolean){
        var n=if(append)file.length() else 0L
        FileOutputStream(file,append).use{out->
            val data=ByteArray(65536)
            while(true){
                val len=stream.read(data);if(len<0)break
                n+=len;require(n<=26L*1024*1024);out.write(data,0,len)
            }
            out.fd.sync()
        }
    }
    private fun job(work:()->(()->Unit)){
        Mail86.async{
            val task=runCatching{work()}.getOrElse{{
                a.info76("Could not complete","Check available space, the archive key, file and current DU number. After an interrupted read, select the same archive again. Keep the original phone until the transfer is verified.")
            }}
            Mail86.ui{if(!a.isDestroyed&&!a.isFinishing)task()}
        }
    }
    private fun write(uri:Uri,b:ByteArray){
        requireNotNull(a.contentResolver.openOutputStream(uri,"wt")).use{it.write(b)}
    }
    private fun secure(b:AlertDialog.Builder){
        val dialog=b.create()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show()
    }
    fun result(code:Int,uri:Uri){
        if(code==8703){
            val data=log;log=""
            job{
                check(data.isNotEmpty());write(uri,data.toByteArray())
                return@job {a.info76("Saved","Filtered DU calls exported.")}
            }
        }
        if(code==8701)job{
            val k=Box86.key()
            write(uri,Vault87.export(a,k))
            val code87=Box86.b64(k.encoded)
            return@job {
                val field=EditText(a).apply{setText(code87);keyListener=null;setTextIsSelectable(true);textSize=15f}
                secure(AlertDialog.Builder(a).setTitle("Save this archive key now").setMessage("Store the entire key separately from the file in a password manager. It cannot be displayed again. This is separate from your DU number recovery key.")
                    .setView(field).setCancelable(false).setPositiveButton("I saved my key",null))
            }
        }
        if(code==8702){
            val input=EditText(a).apply{inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD;hint="Archive key"}
            secure(AlertDialog.Builder(a).setTitle("Unlock archive").setView(input).setNegativeButton("Cancel",null)
                .setPositiveButton("Check"){_,_->
                    val key=input.text.toString().trim();input.text.clear()
                    job{
                        val o=read89(uri,Box86.aes(key))
                        val summary="Settings groups   "+o.getJSONObject("settings").length()+"\nFavourites   "+o.getJSONArray("favourites").length()+"\nSaved messages and file entries   "+o.getJSONArray("chats").length()+"\nDU contacts   "+o.getJSONObject("saved").length()+"\nCall entries   "+o.getJSONArray("history").length()+"\n\nAdds missing records and preferences. Keeps existing settings and the 500 most recent DU calls. Recheck trusted devices afterwards."
                        return@job {
                            secure(AlertDialog.Builder(a).setTitle("Restore to "+Cloud84.number+"?").setMessage(summary).setNegativeButton("Cancel",null)
                                .setPositiveButton("Merge"){_,_->job{
                                    val n=Vault87.merge(a,o)
                                    val report=Vault87.check88(a,o)
                                    val done:()->Unit={a.info76("Added $n message entries",report)}
                                    done
                                }})
                        }
                    }
                })
        }
    }
}
