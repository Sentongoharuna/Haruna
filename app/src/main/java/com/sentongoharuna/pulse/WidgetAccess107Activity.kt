package com.sentongoharuna.pulse

import android.Manifest.permission.*
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.ScrollView

/** Android grants runtime permissions to the package. A grant never opts a widget
 * into displaying private previews or bypasses the device's lock state. */
class WidgetAccess107Activity:Activity(){
    companion object{
        private const val SHOWN="widgetAccess107"
        private const val REQUEST=10741
        internal fun groups(sdk:Int,dialer:Boolean)=linkedMapOf(
            "Camera, calls and voice notes" to listOf(CAMERA,RECORD_AUDIO),
            "Calendar and agenda" to listOf(READ_CALENDAR),
            "People and phone lines" to listOf(READ_CONTACTS,READ_PHONE_STATE,CALL_PHONE),
            "Location and Wi-Fi readings" to listOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION)
        ).apply{
            if(dialer)put("Recent calls",listOf(READ_CALL_LOG))
            if(sdk>=31)put("Bluetooth audio",listOf(BLUETOOTH_CONNECT))
            if(sdk>=33){
                put("Nearby Wi-Fi devices",listOf(NEARBY_WIFI_DEVICES))
                put("Call and timer notifications",listOf(POST_NOTIFICATIONS))
            }
        }
        private fun dialer(c:Context)=c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage==c.packageName
        private fun missing(c:Context)=groups(Build.VERSION.SDK_INT,dialer(c)).values.flatten()
            .filter{c.checkSelfPermission(it)!=PackageManager.PERMISSION_GRANTED}
        fun offer(c:Context)=!Deck104.prefs(c).getBoolean(SHOWN,false) && !Monitor125.busy() &&
            !Call76.locked(c) && missing(c).isNotEmpty()
        fun counts(c:Context)=Deck104.prefs(c).getBoolean("calendarAccess107",false) &&
            c.checkSelfPermission(READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
        private fun refresh(c:Context){
            val app=c.applicationContext
            Deck104.executor.execute{
                for(copy in WidgetChecks1071.copies(app)){
                    if(Monitor125.busy())break
                    if(copy.id>0 && WidgetChecks1071.relevant(app,copy.number).isNotEmpty())
                        runCatching{WidgetChecks1071.update(app,copy,manual=false)}
                }
            }
        }
    }
    private val panel by lazy{row76(true)}
    private val number get()=intent.getIntExtra("number",0).takeIf{it in 1..41}?:0
    private var previous:Set<String>?=null
    private fun visibleGroups()=groups(Build.VERSION.SDK_INT,dialer(this)).mapValues{(_,list)->
        if(number==0)list else list.filter{it in WidgetChecks1071.relevant(this,number)}
    }.filterValues{it.isNotEmpty()}
    private fun ask(permissions:List<String>){
        if(awaiting)return
        if(Monitor125.busy()){
            android.widget.Toast.makeText(this,"Finish recording or calling first",0).show()
            return
        }
        val need=permissions.filter{it in missing(this)}.toMutableList()
        if(need.isEmpty())return
        // Android 12+ requires both location permissions for a precision upgrade.
        if(ACCESS_FINE_LOCATION in need && ACCESS_COARSE_LOCATION !in need)need.add(ACCESS_COARSE_LOCATION)
        awaiting=true
        requestPermissions(need.toTypedArray(),REQUEST)
    }
    private fun reconcile(){
        val now=missing(this).toSet()
        val last=previous
        previous=now
        if(last!=null && last!=now){
            if(READ_CALENDAR in last && READ_CALENDAR !in now)
                Deck104.prefs(this).edit().putBoolean("calendarAccess107",true).apply()
            PhoneLinks1078.changed(this)
            refresh(this)
        }
    }
    private var asked=false
    private var awaiting=false
    private val launcher get()=intent.getBooleanExtra("initial",false)
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        asked=state?.getBoolean("asked")?:false
        awaiting=state?.getBoolean("waiting")?:false
        previous=state?.getStringArray("previous")?.toSet()?:missing(this).toSet()
        panel.pad76(20,44)
        setContentView(ScrollView(this).apply{setBackgroundColor(night76);addView(panel)})
    }
    override fun onSaveInstanceState(state:Bundle){
        state.putBoolean("asked",asked);state.putBoolean("waiting",awaiting)
        state.putStringArray("previous",previous?.toTypedArray())
        super.onSaveInstanceState(state)
    }
    override fun onResume(){
        super.onResume()
        if(revisit){revisit=false;PhoneLinks1078.changed(this)}
        reconcile()
        showAccess()
    }
    private fun leave(){
        if(isFinishing)return
        Deck104.prefs(this).edit().putBoolean(SHOWN,true).apply()
        reconcile()
        if(launcher)startActivity(Intent(this,DevelopUgandaAllProCameraActivity::class.java)
            .putExtra(DevelopUgandaAllProCameraActivity.RECOVERY_CHECK,intent.getBooleanExtra("recover",false))
            .putExtra("reviewed107",asked))
        finish()
    }
    @Deprecated("First launch continues to the camera")
    override fun onBackPressed(){leave()}
    private var revisit=false
    private fun unavailable(){
        android.widget.Toast.makeText(this,"This option is unavailable on this device",0).show()
    }
    private fun system(code:Int=10782,action:()->Intent){
        revisit=true
        runCatching{startActivityForResult(action(),code)}.onFailure{unavailable()}
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(code!=10783 || result!=RESULT_OK || data==null)return
        val account=data.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME)
        if(account.isNullOrBlank() || data.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_TYPE)!="com.google")return
        Device1078.prefs(this).edit().putString("mail",account).apply()
        if(!Monitor125.busy() && !Data76.allow(this,Device1078.LABELS))
            runCatching{requestPermissions(arrayOf(Device1078.LABELS),10781)}.onFailure{unavailable()}
        PhoneLinks1078.changed(this)
    }
    private fun phonePanel(){
        val prefs=Device1078.prefs(this)
        val sources=if(number==0)Device1078.Source.values().toList() else Device1078.sources(number)
        if(sources.isEmpty())return
        fun note(s:String)=panel.add76(type76(s,14,hint76).apply{maxLines=8;pad76(3,7)})
        fun heading(s:String)=panel.add76(type76(s,17,0xffffbd00.toInt(),true).apply{maxLines=2;pad76(3,10)})
        fun button(label:String,action:()->Unit)=panel.add76(btn76(label){
            if(Monitor125.busy() || Call76.locked(this))android.widget.Toast.makeText(this,"Unlock and finish recording or calling first",0).show()
            else action()
        },-1,50,0f,3)
        fun update(){PhoneLinks1078.changed(this);showAccess()}
        val id=intent.getIntExtra("id",0)
        val copies=WidgetChecks1071.copies(this).filter{it.id>0 && (number==0 || it.number==number) &&
            (id==0 || it.id==id) && Device1078.sources(it.number).isNotEmpty()}
        heading("PHONE TOTALS    /    "+copies.size+" placed")
        note("Choose which home screens may show counts and times. Granting Android access alone leaves these totals off. The launcher may retain the last display.")
        if(copies.size>1){
            button("Show totals on all "+copies.size+" copies"){copies.forEach{PhoneLinks1078.set(this,it.id,it.number,true)};showAccess()}
            button("Hide totals on all "+copies.size+" copies"){copies.forEach{PhoneLinks1078.set(this,it.id,it.number,false)};showAccess()}
        }
        fun switches(){
            for(copy in copies){
                val on=PhoneLinks1078.enabled(this,copy.id,copy.number)
                note(copy.name+"  #"+copy.id+"   ·   "+Device1078.sources(copy.number).joinToString(" / "){it.label})
                button(if(on)"Hide phone totals" else "Show phone totals"){
                    PhoneLinks1078.set(this,copy.id,copy.number,!on);showAccess()
                }
            }
        }
        if(copies.size<=1)switches()
        heading("DEVICE SOURCES")
        note("Source settings apply across DU. Open Pages in the widget to see a breakdown or refresh a reading.")
        for(s in sources){
            note(s.label+"    ·    "+(Device1078.access(this,s)?:"Access enabled"))
            when(s){
                Device1078.Source.CALL->if(!dialer(this))button("Review default phone app"){
                    system{
                        if(Build.VERSION.SDK_INT>=29)getSystemService(android.app.role.RoleManager::class.java)
                            .createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER)
                        else Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,packageName)
                    }
                }
                Device1078.Source.CAL->button("Calendar sync settings"){system{Intent(Settings.ACTION_SYNC_SETTINGS)}}
                Device1078.Source.SMS->{
                    note("Direct SMS access is optional. Android or your installer may restrict this permission. Only unread SMS totals and times are used here.")
                    button(if(Device1078.sms(this))"Stop reading SMS totals" else "Allow SMS totals"){
                        val enable=!Device1078.sms(this)
                        prefs.edit().putBoolean("sms",enable).apply()
                        if(enable && !Data76.allow(this,READ_SMS))
                            runCatching{requestPermissions(arrayOf(READ_SMS),10781)}.onFailure{unavailable()}
                        update()
                    }
                    if(prefs.getBoolean("sms",false) && !Device1078.sms(this))button("Cancel SMS access"){
                        prefs.edit().remove("sms").apply();update()
                    }
                }
                Device1078.Source.MAIL->{
                    val chosen=Device1078.account(this).isNotBlank()
                    note("Use inbox conversation counts from Gmail on this phone, where supported. No mail text is requested.")
                    button(if(chosen)"Change Gmail account" else "Choose Gmail account"){
                        system(10783){android.accounts.AccountManager.newChooseAccountIntent(null,null,arrayOf("com.google"),null,null,null,null)}
                    }
                    if(chosen)button("Forget selected account"){prefs.edit().remove("mail").apply();update()}
                }
                Device1078.Source.USE->button("Usage access settings"){system{Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)}}
                else->Unit
            }
        }
        if(Device1078.Source.MAIL in sources || Device1078.Source.SMS in sources){
            heading("NOTIFICATION FALLBACK")
            note("Android gives DU broad notification access. Widgets count active alerts from Gmail across accounts and the default SMS app when inbox totals are unavailable. Dismissed alerts disappear.")
            val enabled=prefs.getBoolean("alerts",false)
            button(if(enabled)"Stop counting alerts" else "Use active notification counts"){
                prefs.edit().putBoolean("alerts",!enabled).apply()
                if(!enabled && !IslandAlerts.granted(this)){revisit=true;IslandAlerts.access(this)}
                update()
            }
            if(enabled)button("Notification access settings"){revisit=true;IslandAlerts.access(this)}
        }
        if(copies.size>1)switches()
    }
    private fun showAccess(){
        panel.removeAllViews()
        val visible=visibleGroups()
        val requests=missing(this).filter{it in visible.values.flatten()}
        fun note(s:String)=panel.add76(type76(s,15,hint76).apply{maxLines=8;pad76(2,8)})
        fun button(label:String,action:()->Unit)=panel.add76(btn76(label,action),-1,52,0f,3)
        panel.add76(type76("DU    /    41 WIDGETS",14,0xffffbd00.toInt(),true))
        panel.add76(type76("Widget access",29,ice76,true),-1,56)
        if(number!=0)note(Ids126.names[number-1]+" · Choose which features to allow. Android shares granted permissions across DU widgets.")
        else note("Review access once for all widgets. Android asks you to approve each permission group. You can skip any of them and change your choices later in Widget Studio.")
        if(requests.isNotEmpty())button(when{
            asked -> "Review missing permissions"
            number!=0 -> "Review access for this widget"
            else -> "Request all widget permissions"
        }){ask(requests)}
        button(if(!launcher)"Done" else if(asked || requests.isEmpty())"Continue to camera" else "Skip widget setup"){leave()}
        phonePanel()
        visible.forEach{(label,permissions)->
            val granted=permissions.count{it !in requests}
            val complete=granted==permissions.size
            if(!complete)button("$label  ·  $granted / ${permissions.size}  ·  Review"){ask(permissions)}
            else panel.add76(type76("$label    ·    Allowed",16,0xff23d590.toInt(),true).apply{maxLines=2;pad76(3,10)})
        }
        if(number==0 || number in 15..18 || number in 36..37 || number==40)note("Contacts and phone access support favourites, SIM details and calling. Calendar access enables event counts by default for new calendars. Names and message previews still follow each widget’s privacy settings.")
        if((number==0 || number in 15..16) && !dialer(this))note("For phone history, select DU as the default phone app first, then return here to review call log access.")
        note("Android may require separate approval for VPN and system roles. Accounts and data sources need their own setup.")
        note("If Android stops showing a permission prompt, open permission settings and select Permissions.")
        if(number==0)button("Widget control centre"){startActivity(Intent(this,WidgetControl1071Activity::class.java))}
        button("Android permission settings"){
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))
        }
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,permissions,results)
        if(code==10781){PhoneLinks1078.changed(this);showAccess();return}
        if(code!=REQUEST)return
        awaiting=false
        if(results.isNotEmpty()){
            asked=true
            Deck104.prefs(this).edit().putBoolean(SHOWN,true)
                .putBoolean("calendarAccess107",checkSelfPermission(READ_CALENDAR)==PackageManager.PERMISSION_GRANTED).apply()
        }
        reconcile()
        showAccess()
    }
}
