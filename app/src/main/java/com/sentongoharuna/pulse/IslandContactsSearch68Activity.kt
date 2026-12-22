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
    private var ringtoneContact:Long=-1L
    private var ringtoneNumber=""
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
        else if(code==68)count.text="Contacts permission needed · allow access in Android Settings"
        if(code==691 && grants.firstOrNull()==PackageManager.PERMISSION_GRANTED)openRingtone()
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
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==690 && resultCode==RESULT_OK && ringtoneContact>=0){
            val tone=data?.getParcelableExtra<Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            val values=android.content.ContentValues().apply{
                put(ContactsContract.Contacts.CUSTOM_RINGTONE,tone?.toString())
            }
            val updated=runCatching{contentResolver.update(
                Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI,ringtoneContact.toString()),
                values,null,null)}.getOrDefault(0)
            android.widget.Toast.makeText(this,if(updated>0)"Contact ringtone saved" else "This contact cannot be edited",
                android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    private fun ringtone(item:Entry){
        ringtoneContact=item.id;ringtoneNumber=item.number
        if(checkSelfPermission(Manifest.permission.WRITE_CONTACTS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.WRITE_CONTACTS),691)
        else openRingtone()
    }
    private fun openRingtone(){
        val existing=runCatching{contentResolver.query(
            Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI,ringtoneContact.toString()),
            arrayOf(ContactsContract.Contacts.CUSTOM_RINGTONE),null,null,null)?.use{
                if(it.moveToFirst())it.getString(0)?.let(Uri::parse) else null
            }}.getOrNull()
        val pick=Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply{
            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE,android.media.RingtoneManager.TYPE_RINGTONE)
            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,existing)
            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,true)
        }
        runCatching{startActivityForResult(pick,690)}.onFailure{
            android.widget.Toast.makeText(this,"Ringtone picker unavailable",android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    private fun options(item:Entry){
        val commands=arrayOf("Pin / unpin","Contact ringtone","Preferred outgoing SIM","DU app-call handle",
            "Make preferred number","Island contact colour","Edit contact")
        android.app.AlertDialog.Builder(this).setTitle(item.name).setItems(commands){_,which->when(which){
            0->{IslandPhone67.flag(this,"pin",item.number,!IslandPhone67.flag(this,"pin",item.number));render()}
            1->ringtone(item)
            2->{val telecom=getSystemService(TELECOM_SERVICE) as android.telecom.TelecomManager
                val accounts=telecom.callCapablePhoneAccounts
                if(accounts.isEmpty())android.widget.Toast.makeText(this,"No selectable SIM",android.widget.Toast.LENGTH_SHORT).show()
                else android.app.AlertDialog.Builder(this).setTitle("Preferred SIM for ${item.name}")
                    .setItems(accounts.map{telecom.getPhoneAccount(it)?.label?.toString() ?:it.id}.toTypedArray())
                    {_,index->IslandPhone67.put(this,"sim",item.number,accounts[index].id);render()}.show()
            }
            3->{val input=EditText(this).apply{setText(IslandPhone67.get(this@IslandContactsSearch68Activity,"appHandle",item.number));hint="DU handle"}
                android.app.AlertDialog.Builder(this).setTitle("DU handle for ${item.name}").setView(input)
                    .setPositiveButton("Save"){_,_->val handle=input.text.toString().trim()
                        if(handle.isEmpty() || Regex("[a-zA-Z0-9_.-]{3,48}").matches(handle)){
                            IslandPhone67.put(this,"appHandle",item.number,handle);render()
                        }else android.widget.Toast.makeText(this,"Use 3–48 letters, numbers, dots or dashes",android.widget.Toast.LENGTH_SHORT).show()
                    }.setNegativeButton("Cancel",null).show()
            }
            4->{IslandPhone67.put(this,"preferred",item.id.toString(),item.number);render()}
            5->{val colours=arrayOf("Default","Cyan","Amber","Green","Violet")
                android.app.AlertDialog.Builder(this).setTitle("Island colour for ${item.name}")
                    .setItems(colours){_,index->IslandPhone67.put(this,"colour",item.number,colours[index]);render()}.show()}
            6->startActivity(Intent(Intent.ACTION_EDIT,Uri.withAppendedPath(
                ContactsContract.Contacts.CONTENT_URI,item.id.toString())))
        }}.show()
    }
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
                .thenByDescending{it.starred}.thenBy{it.name.lowercase()}
                .thenByDescending{IslandPhone67.get(this,"preferred",it.id.toString())==it.number})
        count.text="${matches.size} numbers · ${matches.map{it.id}.distinct().size} contacts"
        for(item in matches.take(shown)){
            val group=IslandPhone67.get(this,"group",item.number)
            val sim=IslandPhone67.get(this,"sim",item.number)
            val telecom=getSystemService(TELECOM_SERVICE) as android.telecom.TelecomManager
            val simName=telecom.callCapablePhoneAccounts.firstOrNull{it.id==sim}?.let{
                telecom.getPhoneAccount(it)?.label?.toString() ?:it.id} ?:sim
            val meta=listOf(item.nickname,item.organisation,group,item.label,
                if(simName.isBlank())"" else "Preferred SIM: $simName").filter{it.isNotBlank()}.joinToString(" · ")
            val handle=IslandPhone67.get(this,"appHandle",item.number)
            val title=(if(IslandPhone67.flag(this,"pin",item.number))"★  " else "")+item.name+
                "\n${item.number}"+(if(meta.isBlank())"" else "\n$meta")+
                (if(IslandPhone67.get(this,"preferred",item.id.toString())==item.number)" · Preferred" else "")+
                (if(handle.isBlank())"" else "\nDU @$handle · availability not checked")
            val view=tile(title,item.starred)
            val colour=IslandPhone67.get(this,"colour",item.number)
            if(colour.isNotBlank() && colour!="Default")view.setTextColor(when(colour){
                "Amber"->0xffffbb55.toInt();"Green"->0xff66d6a5.toInt();"Violet"->0xffb69cff.toInt()
                else->0xff67d9e8.toInt()})
            if(term.isNotBlank()){
                val marked=android.text.SpannableString(title)
                var at=title.indexOf(term,ignoreCase=true)
                while(at>=0){marked.setSpan(android.text.style.ForegroundColorSpan(skin.accent),at,at+term.length,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    marked.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD),at,at+term.length,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    at=title.indexOf(term,at+term.length,ignoreCase=true)
                }
                view.text=marked
            }
            view.setOnClickListener{WorkflowSetup.prefs(this).edit().putString("phone78.draft.number",item.number).apply()
                startActivity(Intent(this,IslandDialerActivity::class.java).putExtra("number",item.number));finish()}
            view.setOnLongClickListener{options(item);true}
            val contactRow=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            if(item.photo!=null)contactRow.addView(ImageView(this).apply{
                runCatching{setImageURI(Uri.parse(item.photo))}
                contentDescription="Photo of ${item.name}"
            },LinearLayout.LayoutParams(dp(48),dp(48)))
            contactRow.addView(view,LinearLayout.LayoutParams(0,-2,1f))
            results.addView(contactRow,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(4)})
            if(handle.isNotBlank())results.addView(tile("DU app call · @$handle").apply{
                setOnClickListener{startActivity(Intent(this@IslandContactsSearch68Activity,IslandLanCallActivity::class.java)
                    .putExtra("target",handle).putExtra("contact",item.name))}
            })
        }
        if(matches.size>shown)results.addView(tile("Show more · ${matches.size-shown} remaining",true).apply{
            setOnClickListener{shown+=100;render()}
        })
    }
}
