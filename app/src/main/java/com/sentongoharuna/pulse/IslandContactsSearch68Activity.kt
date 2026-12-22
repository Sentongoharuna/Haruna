package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.ImageView
import android.net.Uri
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

/** Full-height search over all Android contacts, including synced Google accounts. */
class IslandContactsSearch68Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private val worker=Executors.newSingleThreadExecutor()
    private val all=mutableListOf<Entry>()
    private data class Entry(val id:Long,val name:String,val number:String,val label:String,
        val organisation:String,val nickname:String,val starred:Boolean,val photo:String?)
    private lateinit var query:EditText
    private lateinit var results:LinearLayout
    private lateinit var count:TextView
    private var shown=100
    private var initial=""
    private fun dp(v:Int)=px15(v)
    private fun tile(s:String,active:Boolean=false)=TextView(this).apply{
        text=s;textSize=17f;gravity=Gravity.CENTER_VERTICAL;minimumHeight=dp(52)
        setTextColor(if(active)skin.accent else skin.ink)
        background=CameraLayout21.face(this@IslandContactsSearch68Activity,active,skin.corners,skin)
        setPadding(dp(12),dp(8),dp(12),dp(8))
    }
    override fun onCreate(state:Bundle?){super.onCreate(state)
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(12),dp(12),dp(12))}
        setContentView(root)
        root.addView(tile("‹  Contacts · phone and synced accounts",true).apply{setOnClickListener{finish()}})
        query=EditText(this).apply{hint="Search name, nickname, organisation or number";setSingleLine(true)
            textSize=19f;setTextColor(skin.ink);setHintTextColor(skin.accent)
            background=CameraLayout21.face(this@IslandContactsSearch68Activity,false,skin.corners,skin)
            setPadding(dp(12),dp(8),dp(12),dp(8))}
        root.addView(query,LinearLayout.LayoutParams(-1,dp(60)))
        val tools=LinearLayout(this)
        tools.addView(tile("Recent searches").apply{setOnClickListener{showRecent()}},LinearLayout.LayoutParams(0,dp(50),1f))
        tools.addView(tile("A–Z index").apply{setOnClickListener{showIndex()}},LinearLayout.LayoutParams(0,dp(50),1f))
        root.addView(tools)
        count=tile("Loading contacts…");root.addView(count)
        val scroll=ScrollView(this).apply{isFillViewport=true}
        results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(results);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        query.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){shown=100;initial="";render()}
            override fun afterTextChanged(s:Editable?){}
        })
        query.setText(intent.getStringExtra("query") ?: WorkflowSetup.prefs(this).getString("phone68.search",""))
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)load()
        else requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),68)
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(code,permissions,grants)
        if(code==68 && grants.firstOrNull()==PackageManager.PERMISSION_GRANTED)load()
        else count.text="Contacts permission needed · allow access in Android Settings"
    }
    override fun onPause(){super.onPause();val q=query.text.toString().trim()
        val prefs=WorkflowSetup.prefs(this)
        val editor=prefs.edit().putString("phone68.search",q)
        if(q.length>=2){val old=prefs.getString("phone68.recent","").orEmpty().split("\n")
            editor.putString("phone68.recent",(listOf(q)+old.filter{it.isNotBlank() && !it.equals(q,true)})
                .take(8).joinToString("\n"))}
        editor.apply()
    }
    private fun showRecent(){val prefs=WorkflowSetup.prefs(this)
        val items=prefs.getString("phone68.recent","").orEmpty().split("\n").filter{it.isNotBlank()}
        android.app.AlertDialog.Builder(this).setTitle("Recent searches")
            .setItems((items+"Clear searches").toTypedArray()){_,which->
                if(which==items.size)prefs.edit().remove("phone68.recent").apply()
                else query.setText(items[which])
            }.show()
    }
    private fun showIndex(){val letters=('A'..'Z').map(Char::toString)
        android.app.AlertDialog.Builder(this).setTitle("Contact index")
            .setItems((listOf("All names")+letters).toTypedArray()){_,which->
                initial=if(which==0)"" else letters[which-1];shown=100;render()
            }.show()
    }
    override fun onDestroy(){worker.shutdownNow();super.onDestroy()}
    private fun load(){worker.execute{
        val entries=mutableListOf<Entry>()
        val names=mutableMapOf<Long,String>()
        val nicknames=mutableMapOf<Long,String>()
        val error=runCatching{
            contentResolver.query(ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.CONTACT_ID,ContactsContract.CommonDataKinds.Organization.COMPANY),
                ContactsContract.Data.MIMETYPE+"=?",
                arrayOf(ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),null)?.use{c->
                while(c.moveToNext())names[c.getLong(0)]=c.getString(1).orEmpty()}
            contentResolver.query(ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.CONTACT_ID,ContactsContract.CommonDataKinds.Nickname.NAME),
                ContactsContract.Data.MIMETYPE+"=?",
                arrayOf(ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE),null)?.use{c->
                while(c.moveToNext())nicknames[c.getLong(0)]=c.getString(1).orEmpty()}
            contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.LABEL,ContactsContract.CommonDataKinds.Phone.STARRED,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI),null,null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" COLLATE LOCALIZED ASC")?.use{c->
                while(c.moveToNext()){
                    val id=c.getLong(0);val phone=c.getString(2).orEmpty();if(phone.isBlank())continue
                    val label=ContactsContract.CommonDataKinds.Phone.getTypeLabel(resources,c.getInt(3),c.getString(4)).toString()
                    entries.add(Entry(id,c.getString(1).orEmpty(),phone,label,names[id].orEmpty(),
                        nicknames[id].orEmpty(),c.getInt(5)==1,c.getString(6)))
                }}
        }.exceptionOrNull()
        runOnUiThread{if(isFinishing)return@runOnUiThread
            if(error!=null)count.text="Unable to read contacts" else{all.clear();all.addAll(entries);render()}}
    }}
    private fun render(){if(!::results.isInitialized)return
        results.removeAllViews();val term=query.text.toString().trim()
        val matches=all.filter{(initial.isBlank() || it.name.startsWith(initial,true)) &&
            (term.isEmpty() || it.name.contains(term,true) || it.number.contains(term,true) ||
            it.organisation.contains(term,true) || it.nickname.contains(term,true) || it.label.contains(term,true) ||
            IslandPhone67.get(this,"group",it.number).contains(term,true))}
            .sortedWith(compareByDescending<Entry>{IslandPhone67.flag(this,"pin",it.number)}
                .thenByDescending{it.starred}.thenBy{it.name.lowercase()})
        count.text="${matches.size} numbers · ${matches.map{it.id}.distinct().size} contacts"
        for(item in matches.take(shown)){
            val group=IslandPhone67.get(this,"group",item.number)
            val sim=IslandPhone67.get(this,"sim",item.number)
            val meta=listOf(item.nickname,item.organisation,group,item.label,if(sim.isBlank())"" else "SIM $sim").filter{it.isNotBlank()}.joinToString(" · ")
            val title=(if(IslandPhone67.flag(this,"pin",item.number))"★  " else "")+item.name+
                "\n${item.number}"+(if(meta.isBlank())"" else "\n$meta")
            val view=tile(title,item.starred)
            view.setOnClickListener{WorkflowSetup.prefs(this).edit().putString("phone78.draft.number",item.number).apply()
                startActivity(Intent(this,IslandDialerActivity::class.java).putExtra("number",item.number));finish()}
            view.setOnLongClickListener{IslandPhone67.flag(this,"pin",item.number,
                !IslandPhone67.flag(this,"pin",item.number));render();true}
            val contactRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            if(item.photo!=null)contactRow.addView(ImageView(this).apply{
                runCatching{setImageURI(Uri.parse(item.photo))}
                contentDescription="Photo of ${item.name}"
            },LinearLayout.LayoutParams(dp(48),dp(48)))
            contactRow.addView(view,LinearLayout.LayoutParams(0,-2,1f))
            results.addView(contactRow,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(4)})
        }
        if(matches.size>shown)results.addView(tile("Show more · ${matches.size-shown} remaining",true).apply{
            setOnClickListener{shown+=100;render()}
        })
    }
}
