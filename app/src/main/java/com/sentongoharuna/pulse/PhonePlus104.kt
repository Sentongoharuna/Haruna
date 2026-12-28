package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.*
import android.net.Uri
import android.provider.CallLog
import android.widget.*
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

internal object Numbers104 {
    fun plain(s:String)=s.matches(Regex("""\+?[0-9]{3,20}"""))
    fun display(n:String,region:String):String{
        if(!plain(n))return "Check the number or service code before dialling"
        return runCatching{
            val lib=PhoneNumberUtil.getInstance()
            val parsed=lib.parse(n,region)
            val country=lib.getRegionCodeForNumber(parsed)?.let{Locale("",it).displayCountry}.orEmpty()
            if(!lib.isPossibleNumber(parsed))"Short or unusual number · check digits" else
                country+"  ·  "+lib.format(parsed,PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL)
        }.getOrDefault("Check the country code and number")
    }
    fun get(c:Context,i:Int,page:Int=Phone108.group(c))=Data76.p(c).getString(Phone108.slot(page,i),null)?.takeIf(::plain)
    fun last(list:List<Event76>)=list.firstOrNull{it.kind==CallLog.Calls.OUTGOING_TYPE && plain(it.number)}
    fun label(type:Int)=when(type){1->"Incoming";2->"Outgoing";3->"Missed";4->"Voicemail";5->"Declined";6->"Blocked";7->"Answered elsewhere";else->"Call"}
    fun matches(event:Event76,sim:String,days:Int,now:Long)=
        (sim.isBlank()||sim==event.sim) && (days<=0 || now-event.at in 0..days*86400000L)
    fun summary(calls:List<Event76>):String{
        val duration=calls.sumOf{it.seconds.coerceAtLeast(0)}
        return "${calls.size} calls  ·  ${calls.count{it.kind==3}} missed  ·  "+Rules76.clock(duration*1000)+" talk"
    }
}

internal fun DuPhone76.speed104(slot:Int=0,assign:String="",page:Int=Phone108.group(this)){
    if(slot==0){
        val labels=(1..9).map{i->
            val n=Numbers104.get(this,i,page)
            "$i    "+(people.firstOrNull{!it.work && it.key==IslandPhone67.number(n.orEmpty())}?.name ?: n ?: "Assign number")
        }
        pick76(Phone108.groups[page]+if(assign.isEmpty())" · Speed dial" else " · Assign $assign",
            listOf("Switch group  ›")+labels){if(it==0)group108(assign) else speed104(it,assign,page)}
        return
    }
    val old=Numbers104.get(this,slot,page)
    fun set(value:String){
        if(!Numbers104.plain(value)){tell("Enter a regular telephone number first");return}
        AlertDialog.Builder(this).setTitle("Speed dial $slot").setMessage(if(old==null)"Save $value?" else "Replace $old with $value?")
            .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                pref.edit().putString(Phone108.slot(page,slot),value).apply();DialWidget103.refreshCalls(this)
                tell("Hold $slot to load the number")
            }.show()
    }
    if(assign.isNotBlank()){set(assign);return}
    val actions=linkedMapOf<String,()->Unit>()
    if(old!=null){
        actions["Load $old for review"]={use(Person76(0,"",old))}
        actions["Write SMS"]={sms104(old)}
    }
    if(Numbers104.plain(raw))actions["Assign $raw"]={set(raw)}
    actions["Enter a number"]={edit76("Speed dial $slot",old.orEmpty(),"Include area code",25){set(it.replace(Regex("[ ()-]"),""))}}
    actions["Choose from contacts"]={go(1);tell("Open a contact and choose Speed dial")}
    if(old!=null)actions["Remove from speed dial"]={pref.edit().remove(Phone108.slot(page,slot)).apply();DialWidget103.refreshCalls(this);tell("Slot cleared")}
    pick76("Speed dial $slot",actions.keys.toList()){actions.values.elementAt(it)()}
}

internal fun DuPhone76.sms104(n:String){
    if(!Numbers104.plain(n)){tell("Enter a telephone number first");return}
    runCatching{startActivity(Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",n,null)))}.onFailure{tell("No SMS app available")}
}

internal fun DuPhone76.numberActions104(){
    val n=raw
    val actions=linkedMapOf<String,()->Unit>()
    if(Numbers104.plain(n)){
        actions["Write SMS"]={sms104(n)}
        actions["Choose SIM"]={choose76()}
        actions["Save as contact"]={newContact76(n)}
        actions["Set callback reminder"]={remind76(n)}
        actions["Add to speed dial"]={speed104(assign=n)}
        actions["Copy number"]={
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Phone",n));tell("Number copied")
        }
        actions["History for this number"]={search104=IslandPhone67.number(n);logFilter104=0;days104=0;account104="";go(2)}
        actions["Screen or block"]={screenPerson76(n)}
    }
    actions["Redial last outgoing number"]={redial104()}
    actions["Keys and contacts"]={keys108()}
    actions["Manage speed dial"]={speed104()}
    actions["Paste, extension or clear"]={dialTools76()}
    actions["Widget Studio"]={startActivity(Intent(this,WidgetStudio104Activity::class.java))}
    pick76(if(n.isEmpty())"Dialler actions" else Numbers104.display(n,pref.getString("d76.region","UG")?:"UG"),actions.keys.toList()){
        actions.values.elementAt(it)()
    }
}

internal fun DuPhone76.historyControls104(col:LinearLayout,calls:List<Event76>,hidden:Boolean){
    val strip=row76()
    val sims=Data76.sims(this)
    val days=listOf(0,1,7,30,90)
    strip.add76(btn76(if(days104==0)"All dates" else "Last $days104 d"){
        pick76("History period",days.map{if(it==0)"All loaded history" else "Last $it days"}){days104=days[it];render()}
    },0,46,1f,3)
    strip.add76(btn76(sims.find{it.accountHandle.id==account104}?.label?.toString()?:if(account104.isBlank())"All lines" else "Saved SIM"){
        val ids=(sims.map{it.accountHandle.id}+events.map{it.sim}).filter{it.isNotBlank()}.distinct()
        pick76("Filter by SIM",listOf("All lines")+ids.mapIndexed{i,id->sims.find{it.accountHandle.id==id}?.label?.toString()?:"Other line ${i+1}"}){i->
            account104=ids.getOrNull(i-1).orEmpty();render()
        }
    },0,46,1f,3)
    col.add76(strip)
    if(!hidden && calls.isNotEmpty())col.add76(type76("SIM  ·  "+Numbers104.summary(calls),13,mint76).apply{pad76(6,5);maxLines=2})
}
