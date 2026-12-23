package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.WindowManager
import android.widget.*
import org.json.JSONObject
import java.util.UUID

internal class Rooms92(private val a:Chat86Activity){
    private val owner=Cloud84.me
    private val prefs=a.duSharedPreferences("du92Rooms",0)
    private fun active()=owner.isNotEmpty() && owner==Cloud84.me && !a.isFinishing && !a.isDestroyed
    private fun call(op:String,key:String="",data:JSONObject=JSONObject(),done:(JSONObject)->Unit){
        if(!active())return
        Cloud84.settings92(data.put("action","groups92").put("op",op).put("key",key),{
            if(active())done(it)
        },{if(active())a.info76("Group",it)})
    }
    private fun remember(j:JSONObject){
        val key=j.str("key")
        prefs.edit().putString(owner+"."+key,j.str("title")).apply()
    }
    private fun scan(code:String){
        val p=code.trim().split("/")
        if(p.size!=3||p[0]!="DU92"||p.drop(1).any{runCatching{UUID.fromString(it).toString()}.getOrNull()!=it}){
            a.info76("Group invitation","Choose a DU92 group invitation.");return
        }
        fun body()=JSONObject().put("token",p[2])
        call("preview",p[1],body()){v->
            AlertDialog.Builder(a).setTitle("Join "+v.str("title")+"?")
                .setMessage("Owner "+Cloud84.label(v.str("owner"))+"\nMembers will see your DU number. Previous history stays private.")
                .setPositiveButton("Join"){_,_->call("join",p[1],body(),::show)}
                .setNegativeButton("Cancel",null).show()
        }
    }
    fun open(){
        val list=prefs.all.keys.filter{it.startsWith(owner+".")}.sorted()
        a.pick76("Managed groups",listOf("Create group","Scan invitation","Paste invitation")+list.map{prefs.getString(it,"Group").orEmpty()}){i->
            when(i){
                0->a.edit76("Create a private group","","Name",52){title->if(title.isNotBlank())call("create","",JSONObject().put("title",title),::show)}
                1->a.scan76(false){scan(it.rawValue.orEmpty())}
                2->a.edit76("Join group","","DU92 invitation",100,::scan)
                else->call("view",list[i-3].substringAfter("."),done=::show)
            }
        }
    }
    private fun show(j:JSONObject){
        remember(j)
        val key=j.str("key")
        val members=j.members86()
        val admin=owner==j.str("owner")
        val options=linkedMapOf<String,()->Unit>()
        if(members.size>=2)options["Open current chat"]={call("view",key){latest->
            if(latest.members86().size>=2)a.thread(latest.members86(),latest.str("title"),latest.str("room"))
            else show(latest)
        }}
        options["View members"]={a.info76("Current members",members.joinToString("\n"){
            Cloud84.label(it)+when(it){j.str("owner")->" · Owner";in j.getJSONArray("admins").items86()->" · Admin";else->""}
        })}
        if(admin||owner in j.getJSONArray("admins").items86()){
            options["New QR invitation · 15 minutes"]={call("invite",key){invite->
                val code="DU92/"+key+"/"+invite.str("token")
                val n=512
                val matrix=com.google.zxing.qrcode.QRCodeWriter().encode(code,com.google.zxing.BarcodeFormat.QR_CODE,n,n)
                val bitmap=Bitmap.createBitmap(IntArray(n*n){if(matrix[it%n,it/n])Color.BLACK else Color.WHITE},n,n,Bitmap.Config.ARGB_8888)
                val d=AlertDialog.Builder(a).setTitle("One use · expires in 15 minutes")
                    .setView(ImageView(a).apply{setImageBitmap(bitmap);adjustViewBounds=true})
                    .setPositiveButton("Close",null).setNegativeButton("Revoke"){_,_->call("revoke",key,done=::show)}
                    .setNeutralButton("Copy code"){_,_->
                        val clip=ClipData.newPlainText("Private DU invitation",code)
                        if(Build.VERSION.SDK_INT>=33)clip.description.extras=PersistableBundle().apply{putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true)}
                        a.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
                    }.create()
                d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show()
            }}
            options["Revoke current invitation"]={call("revoke",key,done=::show)}
        }
        if(admin && members.size>1)options["Change roles or remove"]={
            val peers=members.filter{it!=owner}
            a.pick76("Member",peers.map{Cloud84.label(it)}){n->
                val t=peers[n]
                val grant=t !in j.getJSONArray("admins").items86()
                a.pick76(Cloud84.label(t),listOf(if(grant)"Make administrator" else "Remove admin rights","Remove member")){i->
                    val op=if(i==1)"remove" else if(grant)"grant" else "demote"
                    AlertDialog.Builder(a).setTitle("Confirm change for "+Cloud84.label(t))
                        .setMessage("Membership changes start a new chat. Earlier conversations remain available to their original members.")
                        .setPositiveButton("Confirm"){_,_->call(op,key,JSONObject().put("target",t),::show)}
                        .setNegativeButton("Cancel",null).show()
                }
            }
        }
        a.pick76(j.str("title")+" · "+members.size+"/8",options.keys.toList()){options.values.elementAt(it)()}
    }
}
