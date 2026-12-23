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
    private var emails91=emptyMap<Long,List<String>>()
    private val all=mutableListOf<Entry>()
    private data class Entry(val id:Long,val name:String,val number:String,val label:String,
        val organisation:String,val nickname:String,val starred:Boolean,val photo:String?,val primary:Boolean)
    private lateinit var query:EditText
    private lateinit var results:LinearLayout
    private lateinit var count:TextView
    private var favourites=false
    private var shown=30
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
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        favourites=intent.getBooleanExtra("favourites",false)
        DuDirectory.observers.add(refresh)
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(12),dp(12),dp(12))}
        setContentView(root)
        root.addView(tile("‹  Contacts · phone and synced accounts",true).apply{setOnClickListener{finish()}})
        query=EditText(this).apply{hint="Name, email, company, DU handle or number";setSingleLine(true)
            textSize=19f;setTextColor(skin.ink);setHintTextColor(skin.accent)
            background=CameraLayout21.face(this@IslandContactsSearch68Activity,false,skin.corners,skin)
            setPadding(dp(12),dp(8),dp(12),dp(8))}
        root.addView(query,LinearLayout.LayoutParams(-1,dp(60)))
        val tools=LinearLayout(this)
        tools.addView(tile("Recent searches").apply{setOnClickListener{showRecent()}},LinearLayout.LayoutParams(0,dp(50),1f))
        tools.addView(tile("A–Z index").apply{setOnClickListener{showIndex()}},LinearLayout.LayoutParams(0,dp(50),1f))
        tools.addView(tile(if(favourites)"★ Only" else "☆ All").apply{
            setOnClickListener{favourites=!favourites;text=if(favourites)"★ Only" else "☆ All";shown=30;render()}
        },LinearLayout.LayoutParams(0,dp(50),1f))
        root.addView(tools)
        count=tile("Loading contacts…");root.addView(count)
        val scroll=ScrollView(this).apply{isFillViewport=true}
        results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(results);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        query.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){shown=30;initial=""
                WorkflowSetup.prefs(this@IslandContactsSearch68Activity).edit()
                    .putString("phone68.search",s.toString()).apply()
                render()}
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
                initial=if(which==0)"" else letters[which-1];shown=30;render()
            }.show()
    }
    private val refresh:()->Unit={render()}
    override fun onDestroy(){DuDirectory.observers.remove(refresh);worker.shutdownNow();super.onDestroy()}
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
            if(updated>0)all.filter{it.id==ringtoneContact}.forEach{
                IslandPhone67.put(this,"tone",it.number,tone?.toString() ?: "silent")
            }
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
        val commands=arrayOf("Toggle DU favourite","Contact ringtone","Preferred outgoing SIM","DU app-call handle",
            "Make preferred number","Island contact colour","Edit contact")
        android.app.AlertDialog.Builder(this).setTitle(item.name).setItems(commands){_,which->when(which){
            0->{IslandPhone67.flag(this,"pin",item.number,!IslandPhone67.flag(this,"pin",item.number));render()}
            1->ringtone(item)
            2->{val telecom=getSystemService(TELECOM_SERVICE) as android.telecom.TelecomManager
                val accounts=runCatching{telecom.callCapablePhoneAccounts.toList()}.getOrDefault(emptyList())
                if(accounts.isEmpty())android.widget.Toast.makeText(this,"No selectable SIM",android.widget.Toast.LENGTH_SHORT).show()
                else android.app.AlertDialog.Builder(this).setTitle("Preferred SIM for ${item.name}")
                    .setItems((listOf("Android default")+accounts.map{telecom.getPhoneAccount(it)?.label?.toString() ?:it.id}).toTypedArray())
                    {_,index->IslandPhone67.put(this,"sim",item.number,if(index==0)"" else accounts[index-1].id);render()}.show()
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
                    .setItems(colours){_,index->all.filter{it.id==item.id}.forEach{IslandPhone67.put(this,"colour",it.number,colours[index])};render()}.show()}
            6->startActivity(Intent(Intent.ACTION_EDIT,Uri.withAppendedPath(
                ContactsContract.Contacts.CONTENT_URI,item.id.toString())))
        }}.show()
    }
    private fun load(){worker.execute{
        val entries=mutableListOf<Entry>()
        val names=mutableMapOf<Long,String>()
        val nicknames=mutableMapOf<Long,String>()
        val mail=mutableMapOf<Long,MutableList<String>>()
        runCatching{
            contentResolver.query(ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.Data.CONTACT_ID,ContactsContract.CommonDataKinds.Email.ADDRESS),null,null,null)?.use{c->
                while(c.moveToNext()){
                    val value=c.getString(1)?.trim()?.takeIf{it.isNotEmpty()}?:continue
                    mail.getOrPut(c.getLong(0)){mutableListOf()}.add(value)
                }
            }
        }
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
                    ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI, ContactsContract.Data.IS_SUPER_PRIMARY),null,null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" COLLATE LOCALIZED ASC")?.use{c->
                while(c.moveToNext()){
                    val id=c.getLong(0);val phone=c.getString(2).orEmpty();if(phone.isBlank())continue
                    val label=ContactsContract.CommonDataKinds.Phone.getTypeLabel(resources,c.getInt(3),c.getString(4)).toString()
                    entries.add(Entry(id,c.getString(1).orEmpty(),phone,label,names[id].orEmpty(),
                        nicknames[id].orEmpty(),c.getInt(5)==1,c.getString(6),c.getInt(7)==1))
                }}
        }.exceptionOrNull()
        runOnUiThread{if(isFinishing)return@runOnUiThread
            if(error!=null)count.text="Unable to read contacts" else{emails91=mail;all.clear();all.addAll(entries);render()}}
    }}
    private fun favourite(item:Entry)=IslandPhone67.flag(this,"pin",item.number) || item.starred
    private fun marked(fields:List<Pair<String,Boolean>>,term:String):CharSequence{
        val s=android.text.SpannableStringBuilder()
        for((value,phone) in fields){
            if(value.isBlank())continue
            if(s.isNotEmpty())s.append(" · ")
            val base=s.length
            s.append(value)
            duHits(value,term,phone).forEach{r->
                val first=base+r.first;val end=base+r.last+1
                s.setSpan(android.text.style.BackgroundColorSpan(skin.accent),first,end,33)
                s.setSpan(android.text.style.ForegroundColorSpan(skin.page),first,end,33)
                s.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD),first,end,33)
            }
        }
        return s
    }
    private fun render(){
        if(!::results.isInitialized)return
        results.removeAllViews()
        val q=query.text.toString().trim()
        val prefs=WorkflowSetup.prefs(this)
        val active=all.groupBy{Compose91.phoneKey(it.number)}.mapValues{(k,entries)->
            val preferred=prefs.getLong("du91.display."+k,-1)
            preferred.takeIf{k.isNotEmpty() && entries.any{it.id==preferred}}
        }
        val groups=all.filter{entry->
            val selected=active[Compose91.phoneKey(entry.number)]
            selected==null || selected==entry.id
        }.groupBy{it.id}.values.filter{items->
            (!favourites || items.any(::favourite)) && (initial.isEmpty() || items.first().name.startsWith(initial,true)) &&
                (q.isBlank() || items.any{it.name.contains(q,true) || it.organisation.contains(q,true) ||
                    it.nickname.contains(q,true) || it.label.contains(q,true) ||
                    emails91[it.id].orEmpty().any{email->email.contains(q,true)} ||
                    IslandPhone67.get(this,"appHandle",it.number).contains(q,true) ||
                    duHits(it.number,q,true).isNotEmpty() || IslandPhone67.get(this,"group",it.number).contains(q,true)})
        }.sortedByDescending{it.any(::favourite)}
        count.text="${groups.size} contacts · ${groups.sumOf{it.size}} numbers · hold a number for options"
        val telecom=getSystemService(TELECOM_SERVICE) as android.telecom.TelecomManager
        val sims=runCatching{telecom.callCapablePhoneAccounts.associate{it.id to
            (telecom.getPhoneAccount(it)?.label?.toString() ?: "SIM")}}.getOrDefault(emptyMap())
        for(items in groups.take(shown)){
            val first=items.first()
            val pref=IslandPhone67.get(this,"preferred",first.id.toString())
            val preferred=items.firstOrNull{it.number==pref} ?: items.firstOrNull{it.primary} ?: first
            val head=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            first.photo?.let{uri->head.addView(ImageView(this).apply{
                runCatching{setImageURI(Uri.parse(uri))};contentDescription=first.name
            },LinearLayout.LayoutParams(dp(44),dp(44)))}
            head.addView(tile("",true).apply{
                text=marked(listOf(first.name to false,first.organisation to false,first.nickname to false),q)
                setTextColor(DuDirectory.colour(IslandPhone67.get(context,"colour",first.number),skin.accent))
                setOnClickListener{options(preferred)}
            },LinearLayout.LayoutParams(0,-2,1f))
            head.addView(tile(if(items.any(::favourite))"★" else "☆").apply{
                contentDescription="Toggle DU favourite for "+first.name
                setOnClickListener{
                    val pinned=items.any{IslandPhone67.flag(context,"pin",it.number)}
                    items.forEach{IslandPhone67.flag(context,"pin",it.number,!pinned)}
                    if(pinned && first.starred)android.widget.Toast.makeText(context,
                        "Unpinned in DU · still starred in Android",android.widget.Toast.LENGTH_SHORT).show()
                    render()
                }
            })
            results.addView(head)
            for(address in emails91[first.id].orEmpty().distinct()){
                results.addView(tile(address).apply{
                    contentDescription="Write email to "+address
                    setOnClickListener{
                        runCatching{startActivity(Intent(Intent.ACTION_SENDTO,Uri.fromParts("mailto",address,null)))}
                            .onFailure{android.widget.Toast.makeText(context,"Email app unavailable",android.widget.Toast.LENGTH_SHORT).show()}
                    }
                })
            }
            for(item in items.distinctBy{it.number}.sortedByDescending{it==preferred}){
                val sim=IslandPhone67.get(this,"sim",item.number)
                val handle=IslandPhone67.get(this,"appHandle",item.number)
                val simName=if(sim.isBlank())"Android default" else sims[sim] ?: "Unavailable"
                val line=tile("").apply{
                    text=android.text.SpannableStringBuilder().apply{
                        if(item==preferred)append("Preferred  ·  ")
                        append(marked(listOf(item.number to true,item.label to false,
                            IslandPhone67.get(this@IslandContactsSearch68Activity,"group",item.number) to false),q))
                        append("\nSIM · ").append(simName)
                    }
                    setOnClickListener{options(item)}
                    setOnLongClickListener{options(item);true}
                }
                results.addView(line)
                val actions=LinearLayout(this)
                actions.addView(tile("SIM call",true).apply{
                    setOnClickListener{
                        startActivity(Intent(context,IslandDialerActivity::class.java)
                            .putExtra("number",item.number).putExtra("confirmSim",true));finish()
                    }
                },LinearLayout.LayoutParams(0,-2,1f))
                actions.addView(tile(if(handle.isBlank())"Link DU handle" else "DU @$handle · "+DuDirectory.label(handle)).apply{
                    setOnClickListener{if(handle.isBlank())options(item) else
                        startActivity(Intent(context,IslandLanCallActivity::class.java).putExtra("target",handle))}
                },LinearLayout.LayoutParams(0,-2,1.7f))
                results.addView(actions,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
            }
        }
        if(groups.size>shown)results.addView(tile("Show more · "+(groups.size-shown)+" remaining",true).apply{
            setOnClickListener{shown+=30;render()}
        })
    }
}
