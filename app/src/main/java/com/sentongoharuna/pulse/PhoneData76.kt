package com.sentongoharuna.pulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog.Calls
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telecom.PhoneAccount
import android.telecom.TelecomManager
import android.util.Base64
import java.util.Calendar

internal object Data76{
    fun p(c:Context)=WorkflowSetup.prefs(c)
    fun allow(c:Context,permission:String)=c.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED
    fun settings(c:Context,key:String,default:Boolean=true)=p(c).getBoolean("d76.$key",default)
    fun key(number:String,field:String)="d76.person."+IslandPhone67.number(number)+"."+field
    fun get(c:Context,number:String,field:String)=p(c).getString(key(number,field),"").orEmpty()
    fun put(c:Context,number:String,field:String,value:String){p(c).edit().putString(key(number,field),value).apply()}
    fun contacts(c:Context,search:String=""):List<Person76>{
        if(!allow(c,Manifest.permission.READ_CONTACTS))return emptyList()
        val rows=mutableListOf<Person76>()
        val org=mutableMapOf<Long,String>()
        val d=ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE
        runCatching{
            c.contentResolver.query(ContactsContract.Data.CONTENT_URI,arrayOf("contact_id","data1"),"mimetype=?",arrayOf(d),null)?.use{
                while(it.moveToNext())org[it.getLong(0)]=it.getString(1).orEmpty()
            }
        }
        fun read(uri:android.net.Uri,work:Boolean){
            c.contentResolver.query(uri,arrayOf(Phone.CONTACT_ID,Phone.DISPLAY_NAME,Phone.NUMBER),null,null,Phone.DISPLAY_NAME+" COLLATE LOCALIZED ASC")?.use{
                while(it.moveToNext()){
                    val id=it.getLong(0)
                    val n=it.getString(2).orEmpty()
                    if(n.isNotBlank())rows.add(Person76(id,it.getString(1) ?:n,n,org[id].orEmpty(),work && ContactsContract.Contacts.isEnterpriseContactId(id)))
                }
            }
        }
        if(search.length>=2 && settings(c,"work",false)){
            runCatching{read(android.net.Uri.withAppendedPath(Phone.ENTERPRISE_CONTENT_FILTER_URI,android.net.Uri.encode(search)),true)}
        }
        if(search.isBlank() || rows.isEmpty())read(Phone.CONTENT_URI,false)
        return rows.distinctBy{it.id to it.key}
    }
    fun log(c:Context):List<Event76>{
        if(!allow(c,Manifest.permission.READ_CALL_LOG))return emptyList()
        val events=mutableListOf<Event76>()
        c.contentResolver.query(Calls.CONTENT_URI,arrayOf(Calls.NUMBER,Calls.DATE,Calls.DURATION,Calls.TYPE,Calls.PHONE_ACCOUNT_ID,Calls.CACHED_NAME,Calls.NUMBER_PRESENTATION),null,null,Calls.DATE+" DESC")?.use{
            while(events.size<1500 && it.moveToNext()){
                val visible=it.getInt(6)==Calls.PRESENTATION_ALLOWED
                events.add(Event76(if(visible)it.getString(0).orEmpty() else "",it.getLong(1),it.getLong(2),it.getInt(3),it.getString(4).orEmpty(),if(visible)it.getString(5).orEmpty() else "Private caller"))
            }
        }
        return events
    }
    fun sims(c:Context)=runCatching{
        val tm=c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        tm.callCapablePhoneAccounts.mapNotNull{tm.getPhoneAccount(it)}.filter{it.hasCapabilities(PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION)}
    }.getOrDefault(emptyList())
    fun route(c:Context,n:String):String{
        val group=IslandPhone67.get(c,"group",n)
        return Rules76.route(IslandPhone67.get(c,"sim",n),p(c).getString("d76.sim.$group","").orEmpty(),p(c).getString("d76.sim.International","").orEmpty(),n)
    }
    fun quiet(c:Context,cal:Calendar=Calendar.getInstance())=settings(c,"hours",false) &&
        !Rules76.within(cal.get(Calendar.DAY_OF_WEEK),cal.get(Calendar.HOUR_OF_DAY),p(c).getInt("d76.start",8),p(c).getInt("d76.end",18),settings(c,"weekend",false))
    fun stamp(at:Long)=java.text.SimpleDateFormat("d MMM · HH:mm",java.util.Locale.getDefault()).format(java.util.Date(at))
    fun event(c:Context,n:String,detail:String){
        val pref=p(c)
        val line=System.currentTimeMillis().toString()+"|"+IslandPhone67.number(n)+"|"+detail.replace("\n"," ").take(140)
        pref.edit().putString("d76.events",(listOf(line)+pref.getString("d76.events","").orEmpty().lines()).take(160).joinToString("\n")).apply()
    }
    fun events(c:Context)=p(c).getString("d76.events","").orEmpty().lines().map{it.split('|',limit=3)}.filter{it.size==3}
    fun repeated(c:Context,n:String):Boolean{
        val start=System.currentTimeMillis()-10*60000L
        return n.isNotBlank() && events(c).count{it[1]==IslandPhone67.number(n) && (it[0].toLongOrNull() ?:0)>start && it[2].startsWith("Screen")}>=3
    }
}
