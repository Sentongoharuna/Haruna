package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.CallLog
import android.provider.Settings
import android.app.role.RoleManager
import android.telecom.TelecomManager
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** The dial pad and call history of the user-selected default Phone app. */
class IslandDialerActivity:Activity() {
    private val skin by lazy { IslandMusic21.skin(this) }
    private lateinit var number:EditText
    private lateinit var search:EditText
    private lateinit var results:LinearLayout
    private lateinit var access:TextView
    private lateinit var roleStatus:TextView
    private lateinit var recent:LinearLayout
    private data class Contact(val id:Long,val name:String,val phone:String,val organisation:String,val starred:Boolean)
    private val contacts=mutableListOf<Contact>()
    private lateinit var speed:LinearLayout
    private var selectedSim:android.telecom.PhoneAccountHandle?=null
    private var confirmedNumber=""
    private var historyTab="All"
    private var historyQuery=""
    private var historyDays=0
    private var historyMinSeconds=0
    private var historySim=""
    private var contactGroup="All"
    private val contactWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
    private fun dp(n:Int)=px15(n)
    private fun label(s:String,accent:Boolean=false)=TextView(this).apply {
        text=s;textSize=16f*skin.size/100f;setTextColor(if(accent)skin.accent else skin.ink)
        gravity=Gravity.CENTER;minimumHeight=dp(48)
        background=CameraLayout21.face(this@IslandDialerActivity,accent,skin.corners,skin)
        setPadding(dp(8),dp(5),dp(8),dp(5))
    }
    private fun row(parent:LinearLayout)=LinearLayout(this).apply {
        parent.addView(this,LinearLayout.LayoutParams(-1,-2))
    }
    private fun button(parent:LinearLayout,s:String,accent:Boolean=false,action:()->Unit){
        val v=label(s,accent)
        v.setOnClickListener { CameraButtonSetup.feedback(v);action() }
        parent.addView(v,LinearLayout.LayoutParams(0,-2,1f).apply { setMargins(dp(2),dp(2),dp(2),dp(2)) })
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.statusBarColor=skin.page
        window.navigationBarColor=skin.page
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL;background=plate15(skin.page,skin.border,skin.corners)
            setPadding(dp(12),dp(12),dp(12),dp(12))
        }
        setContentView(root)
        val title=row(root)
        button(title,"‹  Island",false){finish()}
        button(title,"Contacts",true){openFullSearch()}
        button(title,"Options"){
            startActivity(Intent(this,IslandPhoneSettingsActivity::class.java))
        }
        roleStatus=label("Make DU Camera your default Phone app",true)
        roleStatus.tag="is77_role"
        roleStatus.setOnClickListener{requestPhoneRole()}
        root.addView(roleStatus)
        button(row(root),"Open DU Phone",true){
            startActivity(Intent(this,DuPhone76::class.java).putExtra("number",number.text.toString()))
        }
        val accessRow=row(root)
        button(accessRow,"Call alerts"){requestCallAlerts()}
        button(accessRow,"Incoming screen"){openFullScreenAccess()}
        number=EditText(this).apply {
            tag="is66_number"
            hint="Phone number";inputType=android.text.InputType.TYPE_CLASS_PHONE
            setSingleLine(true);textSize=24f;setTextColor(skin.ink);setHintTextColor(skin.accent)
            addTextChangedListener(object:TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){selectedSim=null;confirmedNumber=""}
                override fun afterTextChanged(s:Editable?){}
            })
            background=CameraLayout21.face(this@IslandDialerActivity,false,skin.corners,skin)
            setPadding(dp(12),dp(7),dp(12),dp(7))
            setText(intent.data?.takeIf{it.scheme=="tel"}?.schemeSpecificPart ?: intent.getStringExtra("number")
                ?: WorkflowSetup.prefs(this@IslandDialerActivity).getString("phone78.draft.number","") ?: "")
        }
        root.addView(number,LinearLayout.LayoutParams(-1,dp(58)))
        for(keys in listOf("123","456","789","*0#")){
            val line=row(root)
            for(digit in keys){
                val letters=mapOf('2' to "ABC",'3' to "DEF",'4' to "GHI",'5' to "JKL",'6' to "MNO",'7' to "PQRS",'8' to "TUV",'9' to "WXYZ",'0' to "+")
                button(line,digit.toString()+"  "+letters[digit].orEmpty()){
                    val e=number.text
                    val a=number.selectionStart.coerceIn(0,e.length)
                    val b=number.selectionEnd.coerceIn(0,e.length)
                    e.replace(minOf(a,b),maxOf(a,b),digit.toString())
                }
                if(digit=='0')line.getChildAt(line.childCount-1).setOnLongClickListener{
                    if(!number.text.startsWith("+"))number.text.insert(0,"+")
                    true
                }
            }
        }
        val actions=row(root)
        button(actions,"⌫"){
            val e=number.text
            val a=minOf(number.selectionStart,number.selectionEnd).coerceIn(0,e.length)
            val b=maxOf(number.selectionStart,number.selectionEnd).coerceIn(0,e.length)
            if(b>a)e.delete(a,b) else if(a>0)e.delete(a-1,a)
        }
        actions.getChildAt(0).setOnLongClickListener{number.text.clear();true}
        button(actions,"Call",true){dial()}
        button(actions,"SIM") { chooseSim() }
        button(actions,"Emergency") { startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:112"))) }
        search=EditText(this).apply {
            tag="is66_search"
            hint="Search phone contacts";setSingleLine(true);textSize=16f
            setTextColor(skin.ink);setHintTextColor(skin.accent)
            background=CameraLayout21.face(this@IslandDialerActivity,false,skin.corners,skin)
            setPadding(dp(12),dp(7),dp(12),dp(7))
            addTextChangedListener(object:TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){renderContacts()}
                override fun afterTextChanged(s:Editable?){}
            })
        }
        root.addView(search,LinearLayout.LayoutParams(-1,dp(52)))
        search.setOnFocusChangeListener { _, focused -> if(focused)openFullSearch() }
        search.setText(WorkflowSetup.prefs(this).getString("phone68.search",""))
        access=label("Allow contacts to search saved names").also { root.addView(it) }
        access.tag="is66_contacts_access"
        access.setOnClickListener { requestContacts() }
        val scroll=ScrollView(this)
        results=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(results)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        speed=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(speed);renderSpeed()
        val history=row(root)
        button(history,"Call history"){chooseHistory()}
        button(history,"Blocked"){startActivity(Intent(this,IslandBlocked69Activity::class.java))}
        button(history,"Groups"){chooseGroup()}
        button(history,"Favourites"){renderFavourites()}
        button(history,"New contact"){
            startActivity(Intent(Intent.ACTION_INSERT,ContactsContract.Contacts.CONTENT_URI))
        }
        val recordings=row(root)
        button(recordings,"Microphone notes"){startActivity(Intent(this,IslandVoiceNotes68Activity::class.java))}
        val sync=row(root)
        button(sync,"Duplicate review"){reviewDuplicates()}
        button(sync,"Google contacts sync"){
            runCatching{startActivity(Intent(Settings.ACTION_SYNC_SETTINGS))}
                .onFailure{android.widget.Toast.makeText(this,"Open Android account settings to sync contacts",android.widget.Toast.LENGTH_SHORT).show()}
        }
        recent=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(recent)
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)loadContacts()
        updateRole()
        intent.getStringExtra("followupNumber")?.takeIf{it.isNotBlank()}?.let{phone->
            root.post{number.setText(phone);setFollowup(phone)}
        }
        if(intent.getBooleanExtra("chooseSim",false))root.post{chooseSim()}
        if(intent.getBooleanExtra("checkSecureInvites",false) && state==null){
            startActivity(Intent(this,IslandLanCallActivity::class.java).putExtra("checkSecureInvites",true))
            finish();return
        }
        if(intent.action==Intent.ACTION_DIAL && state==null){
            val n=intent.data?.schemeSpecificPart.orEmpty().replace(Regex("[(). -]"),"")
            if(n.isEmpty() || n.matches(Regex("[+]?[0-9]{6,15}"))){
                startActivity(Intent(this,DuPhone76::class.java).putExtra("number",n));finish();return
            }
        }
        if(intent.getBooleanExtra("confirmSim",false) && state==null)root.post{dial()}
    }
    override fun onResume(){super.onResume();if(::roleStatus.isInitialized){
            updateRole()
            val saved=WorkflowSetup.prefs(this).getString("phone68.search","").orEmpty()
            if(search.text.toString()!=saved)search.setText(saved)
        }}
    override fun onPause(){super.onPause();WorkflowSetup.prefs(this).edit()
        .putString("phone78.draft.number",number.text.toString())
        .putString("phone68.search",search.text.toString()).apply()}
    override fun onDestroy(){contactWorker.shutdownNow();super.onDestroy()}
    private fun isPhoneRole():Boolean = if(android.os.Build.VERSION.SDK_INT>=29){
        (getSystemService(ROLE_SERVICE) as RoleManager).isRoleHeld(RoleManager.ROLE_DIALER)
    }else (getSystemService(TELECOM_SERVICE) as TelecomManager).defaultDialerPackage==packageName
    private fun updateRole(){roleStatus.text=if(isPhoneRole())"Default Phone · active" else "Set as default Phone · tap to choose"}
    private fun requestPhoneRole(){
        if(isPhoneRole()){updateRole();return}
        if(android.os.Build.VERSION.SDK_INT>=29){
            val roles=getSystemService(ROLE_SERVICE) as RoleManager
            startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_DIALER),68)
        }else startActivityForResult(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
            .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,packageName),68)
    }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==68){updateRole();if(isPhoneRole())requestCallAlerts()}
    }
    private fun requestCallAlerts(){
        if(android.os.Build.VERSION.SDK_INT>=33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),70)
        else android.widget.Toast.makeText(this,"Call alerts are available",android.widget.Toast.LENGTH_SHORT).show()
    }
    private fun openFullScreenAccess(){
        if(android.os.Build.VERSION.SDK_INT>=34){
            val manager=getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
            if(!manager.canUseFullScreenIntent()){
                startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:$packageName")))
                return
            }
        }
        android.widget.Toast.makeText(this,"Incoming call screen is available",android.widget.Toast.LENGTH_SHORT).show()
    }
    private fun openFullSearch(){ startActivity(Intent(this,IslandContactsSearch68Activity::class.java)
        .putExtra("query",search.text.toString()));search.clearFocus() }
    private fun requestContacts(){
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)loadContacts()
        else requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),66)
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==66 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)loadContacts()
        else if(requestCode==66)access.text="Contacts access denied · tap to try again"
        if(requestCode==67 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)dial()
        if(requestCode==69 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)loadRecent()
    }
    private fun loadContacts(){
        access.text="Loading phone and synced contacts…"
        contactWorker.execute{
            val found=mutableListOf<Contact>()
            val columns=arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.STARRED)
            val outcome=runCatching {
                val organisations=mutableMapOf<Long,String>()
                contentResolver.query(ContactsContract.Data.CONTENT_URI,
                    arrayOf(ContactsContract.Data.CONTACT_ID,ContactsContract.CommonDataKinds.Organization.COMPANY),
                    ContactsContract.Data.MIMETYPE+"=?",arrayOf(ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),null)
                    ?.use{org->while(org.moveToNext())organisations[org.getLong(0)]=org.getString(1).orEmpty()}
                contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,columns,null,null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" COLLATE LOCALIZED ASC")?.use { cursor ->
                    while(cursor.moveToNext()){
                        val name=cursor.getString(0) ?: continue
                        val phone=cursor.getString(1) ?: continue
                        if(phone.isNotBlank())found.add(Contact(cursor.getLong(2),name,phone,
                            organisations[cursor.getLong(2)].orEmpty(),cursor.getInt(3)==1))
                    }
                }
            }
            runOnUiThread{
                if(isFinishing || isDestroyed)return@runOnUiThread
                if(outcome.isFailure){access.text="Could not read contacts";return@runOnUiThread}
                contacts.clear();contacts.addAll(found)
                access.text="Phone and synced contacts · ${contacts.size} available"
                renderContacts()
            }
        }
    }
    private fun renderContacts(){
        if(!::results.isInitialized || !::search.isInitialized)return
        results.removeAllViews()
        val q=search.text.toString().trim()
        if(q.isEmpty() && contactGroup=="All")return
        val matches=contacts.filter { (contactGroup=="All" || IslandPhone67.get(this,"group",it.phone)==contactGroup) &&
            (q.isEmpty() || it.name.contains(q,true) || it.phone.contains(q,true) ||
                it.organisation.contains(q,true)) }.groupBy{it.name to it.organisation}
        for((identity,items) in matches){
            results.addView(label(identity.first+(if(identity.second.isBlank())"" else " · ${identity.second}"),true))
            for(contact in items){
                val v=label(contact.phone)
                v.contentDescription="Choose ${contact.name}, ${contact.phone}"
                v.setOnClickListener { IslandPhone78.feedback(v);number.setText(contact.phone);number.setSelection(number.length()) }
                v.setOnLongClickListener { contactOptions(contact);true }
                results.addView(v,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(3) })
            }
        }
        if(matches.isEmpty())results.addView(label("No matching contacts"))
    }
    private fun renderFavourites(){
        results.removeAllViews()
        contacts.filter{it.starred || IslandPhone67.flag(this,"pin",it.phone)}.forEach{contact->
            val v=label("★ ${contact.name} · ${contact.phone}")
            v.setOnClickListener{number.setText(contact.phone)}
            v.setOnLongClickListener{
                assignSpeed(contact.phone);true
            }
            results.addView(v)
        }
    }
    private fun assignSpeed(phone:String){
        if(phone.isBlank()){number.error="Enter a number before assigning speed dial";return}
        val slots=(1..9).map{it.toString()}.toTypedArray()
        android.app.AlertDialog.Builder(this).setTitle("Assign speed dial")
            .setItems(slots){_,index->
                WorkflowSetup.prefs(this).edit().putString("phone78.speed.${index+1}",phone).apply()
                renderSpeed()
            }.show()
    }
    private fun renderSpeed(){
        if(!::speed.isInitialized)return
        speed.removeAllViews()
        val prefs=WorkflowSetup.prefs(this)
        for(start in listOf(1,4,7)){
            val line=row(speed)
            for(slot in start..start+2){
                val phone=prefs.getString("phone78.speed.$slot",null)
                val v=label("$slot · ${phone ?: "Set"}",phone!=null)
                v.setOnClickListener{if(phone==null)assignSpeed(number.text.toString()) else number.setText(phone)}
                v.setOnLongClickListener{prefs.edit().remove("phone78.speed.$slot").apply();renderSpeed();true}
                line.addView(v,LinearLayout.LayoutParams(0,dp(45),1f))
            }
        }
    }
    private fun chooseSim(){
        val telecom=getSystemService(TELECOM_SERVICE) as TelecomManager
        val accounts=runCatching{telecom.callCapablePhoneAccounts.toList()}.getOrDefault(emptyList())
        if(accounts.isEmpty()){
            android.widget.Toast.makeText(this,"Android will choose the available SIM",android.widget.Toast.LENGTH_SHORT).show();return
        }
        val names=accounts.map{telecom.getPhoneAccount(it)?.label?.toString() ?:it.id}
        android.app.AlertDialog.Builder(this).setTitle("Outgoing SIM")
            .setItems(names.toTypedArray()){_,index->selectedSim=accounts[index]}.show()
    }
    private fun dial(){
        val value=number.text.toString().trim()
        if(value.isEmpty() || !value.matches(Regex("[+0-9*#() .-]{1,32}"))){
            number.error="Enter a valid phone number";return
        }
        if(selectedSim==null){
            val preferred=IslandPhone67.get(this,"sim",value)
            selectedSim=runCatching{(getSystemService(TELECOM_SERVICE) as TelecomManager)
                .callCapablePhoneAccounts.firstOrNull{it.id==preferred}}.getOrNull()
        }
        if(confirmedNumber!=value){
            val telecom=getSystemService(TELECOM_SERVICE) as TelecomManager
            val account=selectedSim?.let{telecom.getPhoneAccount(it)?.label?.toString()} ?:"Android default SIM"
            android.app.AlertDialog.Builder(this)
                .setTitle(if(value.startsWith("+") && !value.startsWith("+256"))"Confirm international call" else "Confirm call")
                .setMessage("Call $value via $account?")
                .setNegativeButton("Cancel",null).setPositiveButton("Call"){_,_->confirmedNumber=value;dial()}.show()
            return
        }
        val uri=Uri.fromParts("tel",value,null)
        if(!isPhoneRole()){
            runCatching { startActivity(Intent(Intent.ACTION_DIAL,uri).setPackage(
                (getSystemService(TELECOM_SERVICE) as TelecomManager).defaultDialerPackage)) }
                .onFailure { number.error="Choose a default Phone app" }
            return
        }
        if(checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE),67);return
        }
        runCatching {(getSystemService(TELECOM_SERVICE) as TelecomManager).placeCall(uri,Bundle().apply{
            selectedSim?.let{putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE,it)}
        })}
            .onSuccess { IslandPhone69.clearFailure(this) }
            .onFailure { number.error="Call could not be started" }
    }
    private fun chooseHistory(){
        val choices=IslandPhone67.history+listOf("Search calls","Date range","Minimum duration","Filter SIM","Clear filters")
        android.app.AlertDialog.Builder(this).setTitle("Call history")
            .setItems(choices.toTypedArray()){_,index->
                if(index==IslandPhone67.history.size){
                    val input=EditText(this).apply{hint="Name, number or category";setText(historyQuery)}
                    android.app.AlertDialog.Builder(this).setTitle("Search call history")
                        .setView(input).setPositiveButton("Search"){_,_->
                            historyQuery=input.text.toString().trim();loadRecent()
                        }.setNegativeButton("Cancel",null).show()
                }else when(index-IslandPhone67.history.size){
                    1->android.app.AlertDialog.Builder(this).setTitle("Call dates")
                        .setItems(arrayOf("All dates","Last 7 days","Last 30 days")){_,which->
                            historyDays=listOf(0,7,30)[which];loadRecent()}.show()
                    2->android.app.AlertDialog.Builder(this).setTitle("Minimum call duration")
                        .setItems(arrayOf("Any duration","1 minute","5 minutes")){_,which->
                            historyMinSeconds=listOf(0,60,300)[which];loadRecent()}.show()
                    3->{val accounts=(getSystemService(TELECOM_SERVICE) as TelecomManager).callCapablePhoneAccounts
                        val names=listOf("All SIMs")+accounts.map{it.id}
                        android.app.AlertDialog.Builder(this).setTitle("Call SIM")
                            .setItems(names.toTypedArray()){_,which->historySim=if(which==0)"" else accounts[which-1].id;loadRecent()}.show()}
                    4->{historyDays=0;historyMinSeconds=0;historySim="";historyQuery="";historyTab="All";loadRecent()}
                    else->{historyTab=IslandPhone67.history[index];loadRecent()}
                }
            }.show()
    }
    private fun chooseGroup(){
        val names=listOf("All")+IslandPhone67.groups
        android.app.AlertDialog.Builder(this).setTitle("Contact group")
            .setItems(names.toTypedArray()){_,index->contactGroup=names[index];renderContacts()}.show()
    }
    private fun contactOptions(contact:Contact){
        val options=arrayOf("Call note","Group","Follow-up","Block / allow","Trust / allowlist","Preferred SIM","Speed dial","Edit contact")
        android.app.AlertDialog.Builder(this).setTitle(contact.name).setItems(options){_,choice->when(choice){
            0->editNote(contact.phone)
            1->android.app.AlertDialog.Builder(this).setTitle("Group for ${contact.name}")
                .setItems(IslandPhone67.groups.toTypedArray()){_,which->
                    IslandPhone67.put(this,"group",contact.phone,IslandPhone67.groups[which]);renderContacts()
                }.show()
            2->setFollowup(contact.phone)
            3->toggleBlock(contact.phone)
            4->{val next=!IslandPhone67.flag(this,"allow",contact.phone)
                IslandPhone67.flag(this,"allow",contact.phone,next)
                android.widget.Toast.makeText(this,if(next)"Trusted caller" else "Trust removed",android.widget.Toast.LENGTH_SHORT).show()}
            5->chooseSimFor(contact.phone)
            6->assignSpeed(contact.phone)
            7->startActivity(Intent(Intent.ACTION_EDIT,
                Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI,contact.id.toString())))
        }}.show()
    }
    private fun editNote(phone:String){
        val input=EditText(this).apply{setText(IslandPhone67.get(this@IslandDialerActivity,"note",phone))}
        android.app.AlertDialog.Builder(this).setTitle("Private call note · $phone")
            .setView(input).setPositiveButton("Save"){_,_->IslandPhone67.put(this,"note",phone,input.text.toString())}
            .setNegativeButton("Cancel",null).show()
    }
    private fun setFollowup(phone:String){
        val states=arrayOf("Pending","Returned","Remind in 1 hour","Remind tomorrow","Clear")
        android.app.AlertDialog.Builder(this).setTitle("Missed-call follow-up")
            .setItems(states){_,which->
                val value=when(which){0->"Pending";1->"Returned";2,3->"Reminder";else->""}
                IslandPhone67.put(this,"followup",phone,value)
                if(which==2 || which==3){
                    val hours=if(which==2)1L else 24L
                    val data=androidx.work.Data.Builder().putString("number",phone).build()
                    val work=androidx.work.OneTimeWorkRequest.Builder(IslandCallReminder67::class.java)
                        .setInputData(data).setInitialDelay(hours,java.util.concurrent.TimeUnit.HOURS).build()
                    androidx.work.WorkManager.getInstance(this).enqueueUniqueWork("phone67.call.${IslandPhone67.number(phone)}",
                        androidx.work.ExistingWorkPolicy.REPLACE,work)
                }else androidx.work.WorkManager.getInstance(this)
                    .cancelUniqueWork("phone67.call.${IslandPhone67.number(phone)}")
                loadRecent()
            }.show()
    }
    private fun toggleBlock(phone:String){
        val next=!IslandPhone67.flag(this,"block",phone)
        IslandPhone67.flag(this,"block",phone,next)
        android.widget.Toast.makeText(this,if(next)"Number added to block list" else "Number allowed",
            android.widget.Toast.LENGTH_SHORT).show()
    }
    private fun chooseSimFor(phone:String){
        val telecom=getSystemService(TELECOM_SERVICE) as TelecomManager
        val accounts=runCatching{telecom.callCapablePhoneAccounts.toList()}.getOrDefault(emptyList())
        if(accounts.isEmpty())return
        val names=accounts.map{telecom.getPhoneAccount(it)?.label?.toString() ?:it.id}
        android.app.AlertDialog.Builder(this).setTitle("Preferred SIM for $phone")
            .setItems(names.toTypedArray()){_,which->
                IslandPhone67.put(this,"sim",phone,accounts[which].id)
                selectedSim=accounts[which]
            }.show()
    }
    private fun reviewDuplicates(){
        if(contacts.isEmpty()){requestContacts();return}
        val duplicate=contacts.groupBy{Compose91.phoneKey(it.phone)}
            .filter{it.key.length>=7 && it.value.map(Contact::id).distinct().size>1}
        results.removeAllViews()
        results.addView(label("Possible duplicates · ${duplicate.size} · review before editing",true))
        for((phone,items) in duplicate){
            val candidates=items.distinctBy{it.id}
            val pref=WorkflowSetup.prefs(this)
            val field="du91.display."+phone
            val current=pref.getLong(field,-1)
            val selected=candidates.find{it.id==current}
            val picker=label(selected?.let{"Showing "+it.name+" · Change or undo"}?:"Group in DU search · "+phone,true)
            picker.setOnClickListener{
                val labels=candidates.map{it.name+" · "+it.organisation}+"Show all separately"
                android.app.AlertDialog.Builder(this).setTitle("Keep one result for "+phone+" in DU search")
                    .setItems(labels.toTypedArray()){_,n->
                        val choice=candidates.getOrNull(n)
                        if(choice==null){pref.edit().remove(field).apply();reviewDuplicates()}
                        else android.app.AlertDialog.Builder(this).setTitle("Show "+choice.name+" for "+phone+"?")
                            .setMessage("Only this number is grouped in DU search. Android contacts stay separate. Return to Duplicate review to undo.")
                            .setPositiveButton("Group"){_,_->pref.edit().putLong(field,choice.id).apply();reviewDuplicates()}
                            .setNegativeButton("Cancel",null).show()
                    }.show()
            }
            results.addView(picker)
            for(item in candidates){
                val v=label("${item.name} · ${item.phone} · ${item.organisation}")
                v.setOnClickListener{startActivity(Intent(Intent.ACTION_EDIT,
                    Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI,item.id.toString())))}
                results.addView(v)
            }
        }
        if(duplicate.isEmpty())results.addView(label("No duplicate numbers across separate contacts"))
    }
    private fun loadRecent(){
        if(!isPhoneRole()){recent.removeAllViews();recent.addView(label("Set as default Phone to see call history"));return}
        if(checkSelfPermission(Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG),69);return
        }
        recent.removeAllViews()
        recent.addView(label("$historyTab calls"+(if(historyQuery.isBlank())"" else " · $historyQuery")+
            " · tap for callback · hold for options",true))
        val columns=mutableListOf(CallLog.Calls.NUMBER,CallLog.Calls.TYPE,CallLog.Calls.DATE,
            CallLog.Calls.DURATION,CallLog.Calls.PHONE_ACCOUNT_ID,CallLog.Calls.CACHED_NAME)
        if(android.os.Build.VERSION.SDK_INT>=31){columns.add(CallLog.Calls.SUBJECT);columns.add(CallLog.Calls.PRIORITY)}
        val kinds=mapOf(CallLog.Calls.MISSED_TYPE to "Missed",CallLog.Calls.REJECTED_TYPE to "Rejected",
            CallLog.Calls.BLOCKED_TYPE to "Blocked",CallLog.Calls.VOICEMAIL_TYPE to "Voicemail",
            CallLog.Calls.INCOMING_TYPE to "Incoming",CallLog.Calls.OUTGOING_TYPE to "Outgoing")
        runCatching{
            contentResolver.query(CallLog.Calls.CONTENT_URI,columns.toTypedArray(),null,null,CallLog.Calls.DATE+" DESC")?.use{cursor->
                var count=0
                var previousKey=""
                var previousLabel:TextView?=null
                var previousText=""
                var groupCount=0
                while(cursor.moveToNext() && count<100){
                    val phone=cursor.getString(0) ?: continue
                    val kind=kinds[cursor.getInt(1)] ?:continue
                    if(historyTab!="All" && historyTab!=kind)continue
                    val name=cursor.getString(5).orEmpty()
                    val seconds=cursor.getLong(3)
                    if(historyQuery.isNotBlank() && !phone.contains(historyQuery,true) &&
                        !name.contains(historyQuery,true) && !kind.contains(historyQuery,true))continue
                    if(historyDays>0 && cursor.getLong(2)<System.currentTimeMillis()-historyDays*86400000L)continue
                    if(seconds<historyMinSeconds || (historySim.isNotEmpty() && cursor.getString(4)!=historySim))continue
                    val date=android.text.format.DateFormat.getDateFormat(this).format(java.util.Date(cursor.getLong(2)))
                    val follow=IslandPhone67.get(this,"followup",phone)
                    val masked=IslandPhone78.boolean(this,"hideHistory",false)
                    val shown=if(masked)"•••• ${phone.takeLast(3)}" else phone
                    val subject=if(android.os.Build.VERSION.SDK_INT>=31)cursor.getString(6).orEmpty() else ""
                    val urgent=android.os.Build.VERSION.SDK_INT>=31 && cursor.getInt(7)==CallLog.Calls.PRIORITY_URGENT
                    val line=(if(urgent)"URGENT · " else "")+
                        "$kind · ${if(masked)shown else name.ifBlank{phone}} · $date · ${seconds/60}:${(seconds%60).toString().padStart(2,'0')}"+
                        (if(name.isBlank() || masked)"" else "\n$phone")+
                        (if(subject.isBlank())"" else "\nSubject · $subject")+
                        (if(follow.isBlank())"" else " · $follow")
                    val groupKey="${IslandPhone67.number(phone)}:$kind"
                    if(groupKey==previousKey && previousLabel!=null){
                        groupCount++;previousLabel.text="$previousText · $groupCount calls";count++;continue
                    }
                    previousKey=groupKey;groupCount=1;previousText=line
                    val v=label(line,urgent);previousLabel=v
                    v.setOnClickListener{number.setText(phone);number.setSelection(number.length())}
                    v.setOnLongClickListener{
                        val names=arrayOf("Follow-up","Call note","Block / allow","Save contact")
                        android.app.AlertDialog.Builder(this).setTitle(phone).setItems(names){_,choice->when(choice){
                            0->setFollowup(phone);1->editNote(phone);2->toggleBlock(phone)
                            3->startActivity(Intent(Intent.ACTION_INSERT_OR_EDIT)
                                .setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                                .putExtra(ContactsContract.Intents.Insert.PHONE,phone))
                        }}.show();true
                    }
                    recent.addView(v);count++
                }
                if(count==0)recent.addView(label("No calls in this category"))
            }
        }.onFailure{recent.addView(label("Call history unavailable"))}
    }
}
