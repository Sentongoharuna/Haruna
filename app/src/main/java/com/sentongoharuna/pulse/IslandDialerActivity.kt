package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Contacts stay on the device. A call is handed to the system dialler for confirmation. */
class IslandDialerActivity:Activity() {
    private val skin by lazy { IslandMusic21.skin(this) }
    private lateinit var number:EditText
    private lateinit var search:EditText
    private lateinit var results:LinearLayout
    private lateinit var access:TextView
    private val contacts=mutableListOf<Pair<String,String>>()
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
        button(title,"Contacts",true){requestContacts()}
        number=EditText(this).apply {
            tag="is66_number"
            hint="Phone number";inputType=android.text.InputType.TYPE_CLASS_PHONE
            setSingleLine(true);textSize=24f;setTextColor(skin.ink);setHintTextColor(skin.accent)
            background=CameraLayout21.face(this@IslandDialerActivity,false,skin.corners,skin)
            setPadding(dp(12),dp(7),dp(12),dp(7))
            setText(intent.getStringExtra("number") ?: "")
        }
        root.addView(number,LinearLayout.LayoutParams(-1,dp(58)))
        for(keys in listOf("123","456","789","*0#")){
            val line=row(root)
            for(digit in keys)button(line,digit.toString()) { number.append(digit.toString()) }
        }
        val actions=row(root)
        button(actions,"⌫"){val e=number.text;if(e.isNotEmpty())e.delete(e.length-1,e.length)}
        button(actions,"Call in phone app",true){dial()}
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
        access=label("Allow contacts to search saved names").also { root.addView(it) }
        access.tag="is66_contacts_access"
        access.setOnClickListener { requestContacts() }
        val scroll=ScrollView(this)
        results=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(results)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)loadContacts()
    }
    private fun requestContacts(){
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)loadContacts()
        else requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),66)
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==66 && grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)loadContacts()
        else if(requestCode==66)access.text="Contacts access denied · tap to try again"
    }
    private fun loadContacts(){
        contacts.clear()
        val columns=arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER)
        runCatching {
            contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,columns,null,null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" COLLATE LOCALIZED ASC")?.use { cursor ->
                while(cursor.moveToNext() && contacts.size<2000){
                    val name=cursor.getString(0) ?: continue
                    val phone=cursor.getString(1) ?: continue
                    if(phone.isNotBlank())contacts.add(name to phone)
                }
            }
        }.onFailure { access.text="Could not read contacts";return }
        access.text="Phone contacts · ${contacts.size} available"
        renderContacts()
    }
    private fun renderContacts(){
        if(!::results.isInitialized || !::search.isInitialized)return
        results.removeAllViews()
        val q=search.text.toString().trim()
        if(q.isEmpty())return
        val matches=contacts.filter { it.first.contains(q,true) || it.second.contains(q,true) }.take(30)
        for((name,phone) in matches){
            val v=label("$name  ·  $phone")
            v.contentDescription="Choose $name, $phone"
            v.setOnClickListener { CameraButtonSetup.feedback(v);number.setText(phone);number.setSelection(number.length()) }
            results.addView(v,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(3) })
        }
        if(matches.isEmpty())results.addView(label("No matching contacts"))
    }
    private fun dial(){
        val value=number.text.toString().trim()
        if(value.isEmpty() || !value.matches(Regex("[+0-9*#() .-]{1,32}"))){
            number.error="Enter a valid phone number";return
        }
        val uri=Uri.fromParts("tel",value,null)
        runCatching { startActivity(Intent(Intent.ACTION_DIAL,uri)) }
            .onFailure { number.error="No phone dialler is available" }
    }
}
