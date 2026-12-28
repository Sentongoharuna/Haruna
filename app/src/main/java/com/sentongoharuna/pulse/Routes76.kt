package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.provider.*
import android.telecom.*
import android.telephony.*
import android.view.*
import android.widget.*
import androidx.work.*
import java.util.Calendar

internal fun DuPhone76.tools76(){
    pick76("Phone tools",listOf("Paste number or edit extension","Set default Phone and permissions","Contact tools","Call screening review","Preview a call","Camera interruption log","Classic dialler")){
        when(it){
            0->dialTools76()
            1->classic()
            2->contactTools76()
            3->review76()
            4->open(DuRing76::class.java)
            5->markers76()
            else->classic()
        }
    }
}
internal fun DuPhone76.dialTools76(){
    pick76("Number tools",listOf("Paste from clipboard","Save extension · wait for me","Save extension · pause first","Clear extension","Create contact","Clear keypad")){
        when(it){
            0->{
                val text=(getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                val found=Rules76.paste(text)
                if(found.isEmpty())tell("No number found on the clipboard") else pick76("Use a number",found){i->use(Person76(0,"",found[i]))}
            }
            1,2->{
                val n=raw
                val wait=it==1
                if(n.count(Char::isDigit)<7)tell("First enter the main telephone number") else
                    edit76("Office extension",ext,"Extension digits only",15){v->
                        if(Rules76.dial(n,v,wait)==null)tell("Enter digits, * or #") else {
                            ext=v;waitKey=wait
                            Data76.put(this,n,"ext",ext);Data76.put(this,n,"wait",if(wait)"wait" else "pause");refreshMatches()
                        }
                    }
            }
            3->{ext="";Data76.put(this,raw,"ext","");refreshMatches()}
            4->newContact76(raw)
            5->use(Person76(0,"",""))
        }
    }
}
internal fun DuPhone76.choose76(group:String?=null){
    if(!Data76.allow(this,Manifest.permission.READ_PHONE_STATE)){
        requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE),761);return
    }
    val accounts=Data76.sims(this)
    if(accounts.isEmpty()){tell("No selectable voice SIM reported");return}
    pick76(if(group==null)"Use for this call" else "$group calls",listOf("Android default")+accounts.map{Phone108.line(this,it)}){i->
        val id=accounts.getOrNull(i-1)?.accountHandle?.id.orEmpty()
        if(group==null)chosen=id else pref.edit().putString("d76.sim.$group",id).apply()
        refreshMatches()
    }
}
internal fun DuPhone76.dial76(){
    val value=Rules76.dial(raw,ext,waitKey) ?:run{tell("Enter a telephone number");return}
    val telecom=getSystemService(Context.TELECOM_SERVICE) as TelecomManager
    val emergency=runCatching{
        if(Build.VERSION.SDK_INT>=29)(getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager).isEmergencyNumber(raw)
        else PhoneNumberUtils.isEmergencyNumber(raw)
    }.getOrDefault(false) || raw in listOf("112","999","911")
    val address=Uri.fromParts("tel",if(emergency)raw else value,null)
    val route=if(emergency)"" else chosen ?:Data76.route(this,raw)
    val account=Data76.sims(this).find{it.accountHandle.id==route}
    if(route.isNotBlank() && account==null){
        AlertDialog.Builder(this).setTitle("Preferred SIM unavailable").setMessage("Choose a working SIM or ask Android to select one.")
            .setNeutralButton("Cancel",null).setNegativeButton("Choose SIM"){_,_->choose76()}
            .setPositiveButton("Android default"){_,_->chosen="";refreshMatches();dial76()}.show()
        return
    }
    fun place(){
        if(telecom.defaultDialerPackage!=packageName || !Data76.allow(this,Manifest.permission.CALL_PHONE)){
            val target=telecom.defaultDialerPackage
            if(target==packageName && !emergency){requestPermissions(arrayOf(Manifest.permission.CALL_PHONE),762);return}
            val i=Intent(Intent.ACTION_DIAL,address)
            if(target==packageName)i.setPackage(telecom.systemDialerPackage) else if(target!=null)i.setPackage(target)
            runCatching{startActivity(i)}.onFailure{tell("Choose a Phone app in Android settings")}
            return
        }
        runCatching{telecom.placeCall(address,Bundle().apply{account?.let{putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE,it.accountHandle)}})}
            .onFailure{tell("Android could not place the call · check SIM and Phone permissions")}
    }
    if(emergency){place();return}
    val summary=if(telecom.defaultDialerPackage!=packageName)"Choose the SIM in your default Phone app" else account?.label?.toString() ?: "Android default SIM"
    AlertDialog.Builder(this).setTitle(if(raw.startsWith("+") && !raw.startsWith("+256"))"Confirm international call" else "Confirm call")
        .setMessage(value+"\n"+summary+(if(ModeFaces.session()!=null)"\nActive recording may lose sound or stop." else ""))
        .setNegativeButton("Cancel",null).setPositiveButton("Continue"){_,_->place()}.show()
}
internal fun Activity.remind76(n:String){
    if(n.count(Char::isDigit)<7)return
    val now=Calendar.getInstance()
    DatePickerDialog(this,{_,year,month,day->
        TimePickerDialog(this,{_,hour,minute->
            val at=Calendar.getInstance().apply{set(year,month,day,hour,minute,0)}.timeInMillis
            val delay=at-System.currentTimeMillis()
            if(delay<=0){info76("Callback","Choose a future time");return@TimePickerDialog}
            val work=OneTimeWorkRequest.Builder(IslandCallReminder67::class.java)
                .setInputData(Data.Builder().putString("number",n).build())
                .setInitialDelay(delay,java.util.concurrent.TimeUnit.MILLISECONDS).build()
            WorkManager.getInstance(this).enqueueUniqueWork("phone67.call."+IslandPhone67.number(n),ExistingWorkPolicy.REPLACE,work)
            IslandPhone67.put(this,"followup",n,"Reminder")
            Data76.event(this,n,"Callback due · "+Data76.stamp(at))
            info76("Reminder scheduled","Around "+Data76.stamp(at)+". Check notifications and confirm before calling.")
        },now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE),true).show()
    },now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show()
}
internal fun DuPhone76.recent76():View{
    val col=row76(true)
    val head=row76();head.add76(title("Recent"),0,54,1f)
    head.add76(btn76("SIM usage"){usage76()},110,44);col.add76(head)
    if(!Data76.allow(this,Manifest.permission.READ_CALL_LOG))col.add76(btn76("Allow call history"){requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG),763)})
    val glass=true
    val hide=IslandPhone78.boolean(this,"hideHistory",false)
    val filters=listOf("All","Incoming","Outgoing","Missed","Declined","Blocked","SIM only","DU only")
    val line=row76()
    line.add76(btn76(filters[logFilter104]){pick76("Filter history",filters){logFilter104=it;render()}},0,48,1f,3)
    if(!hide)line.add76(btn76(search104.ifEmpty{"Search"}){edit76("Name, number or T9",search104){search104=it.trim();render()}},0,48,1f,3)
    line.add76(btn76("Reset"){search104="";logFilter104=0;account104="";days104=0;render()},0,48,1f,3)
    col.add76(line)
    val q=if(hide)"" else search104
    fun hit(s:String)=s.contains(q,true) || Rules76.t9(s).contains(q)
    val byNumber=people.associateBy{it.key}
    val now=System.currentTimeMillis()
    val calls=events.filter{e->
        Numbers104.matches(e,account104,days104,now) &&
        logFilter104!=7 && (logFilter104 in listOf(0,6) || e.kind==listOf(0,1,2,3,5,6)[logFilter104]) &&
            (hit(e.number)||hit(IslandPhone67.number(e.number))||hit(e.label)||hit(byNumber[IslandPhone67.number(e.number)]?.name.orEmpty()))
    }
    historyControls104(col,calls,hide)
    col.add76(section(if(glass)"SIM and DU calls" else "Calls on this phone"))
    val history=if(glass){Cloud84.init(this);Cloud84.history()}else org.json.JSONArray()
    val entries=(0 until history.length()).mapNotNull { history.optJSONObject(it) }.filter{
        val h=it.optString("h")
        account104.isBlank() && (days104==0 || now-it.optLong("when") in 0..days104*86400000L) &&
            h.isNotBlank() && logFilter104!=6 && (logFilter104 in listOf(0,7) || it.optString("what").contains(filters[logFilter104],true)) &&
            (hit(h)||hit(Cloud84.saved().optString(h)))
    }
    val shown=Order09.merge(calls.map{it.at},entries.map{it.optLong("when")})

    if(shown.isEmpty())col.add76(type76("Your recent calls will appear here.",15,hint76).apply{pad76(6,15)})
    for((internet,index) in shown){
        if(internet){
            val entry=entries[index]
            val who=entry.optString("h")
            val label=if(hide)"Private caller" else Cloud84.saved().optString(who).ifBlank{Cloud84.label(who)}
            val kind=entry.optString("what")
            val at=Data76.stamp(entry.optLong("when"))
            val row=row76(true).apply{
                background=Glass93.panel(context,18);pad76(14,8)
                add76(type76(label,16,ice76,true))
                add76(type76("◉  DU · $kind · $at",13,if(kind=="Missed")warm76 else mint76))
                tap76{
                    if(hide)tell("Turn off hidden history to use this record")
                    else pick76(label,listOf("DU call","DU message","DU log")){action->
                        when(action){
                            0->open(IslandLanCallActivity::class.java){putExtra("target",who)}
                            1->startActivity(Chat86Activity.direct(this@recent76,who))
                            else->startActivity(DeskWidget86.launch(this@recent76,"log"))
                        }
                    }
                }
            }
            col.add76(row,-1,-2,0f,3)
            continue
        }
        val e=calls[index]
        val p=byNumber[IslandPhone67.number(e.number)] ?:Person76(-1,e.label.ifBlank{e.number.ifBlank{"Private caller"}},e.number)
        val kind=Phone108.glyph(e.kind)+"  "+Numbers104.label(e.kind)+(if(e.seconds>0)" · "+Rules76.clock(e.seconds*1000) else "")
        val hide=IslandPhone78.boolean(this,"hideHistory",false)
        val visible=if(hide)Person76(-1,"Private caller","") else p
        col.add76(personRow(visible,(if(glass)"SIM · " else "")+kind+"  ·  "+Data76.stamp(e.at),e.kind==3){
            if(!hide && e.number.isNotBlank())pick76("Call options",listOf("Call back","Set callback reminder","View timeline","Choose temporary block","Write SMS","Save speed dial")){
                when(it){0->use(p);1->remind76(e.number);2->profile(p);3->screenPerson76(e.number);4->sms104(e.number);else->speed104(assign=e.number)}
            }
        },-1,65,0f,3)
    }
    col.add76(btn76("Search complete call history"){classic()})
    return pageScroll(col)
}
internal fun DuPhone76.usage76(){
    val sim=Data76.sims(this)
    val since=System.currentTimeMillis()-30L*86400000
    val rows=events.filter{it.at>=since && it.kind==2}.groupBy{it.sim}
    val usage=rows.map{(key,calls)->
        val label=sim.find{it.accountHandle.id==key}?.label ?: if(key.isBlank())"Unknown SIM" else "Account "+key.takeLast(4)
        "$label   ·   "+calls.size+" calls   ·   "+Rules76.clock(calls.sumOf{it.seconds}*1000)
    }
    val counts=events.filter{it.at>=since}.groupingBy{IslandPhone67.number(it.number)}.eachCount()
    val active=people.distinctBy{it.key}.sortedByDescending{counts[it.key] ?:0}
    val frequent=active.filter{it.key in counts}.take(8).map{it.name+"   ·   "+counts[it.key]}
    val overdue=active.filter{it.key !in counts && IslandPhone67.flag(this,"pin",it.phone)}.take(10).map{it.name}
    info76("30 days · latest 1,500 entries","Outgoing · minutes and seconds\n"+usage.joinToString("\n").ifBlank{"No outgoing calls"}+
        "\n\nFrequent contacts\n"+frequent.joinToString("\n").ifBlank{"No matches"}+
        "\n\nPinned with no recent calls\n"+overdue.joinToString("\n").ifBlank{"None"})
}
internal fun DuPhone76.options76():View{
    val col=row76(true)
    col.add76(title("Call settings"))
    fun item(t:String,detail:String="",act:()->Unit){
        val b=row76().apply{pad76(15,9);background=shape76(slate76,line76);tap76(act)}
        val labels=row76(true);labels.add76(type76(t,16,ice76,true),-1,25)
        if(detail.isNotEmpty())labels.add76(type76(detail,13,hint76).apply{maxLines=2},-1,-2)
        b.add76(labels,0,-2,1f);b.add76(Icon76(this,"next",mint76),24,24)
        col.add76(b,-1,-2,0f,3)
    }
    fun toggle(key:String,name:String,default:Boolean=true){
        val on=Data76.settings(this,key,default)
        item(name,if(on)"On" else "Off"){pref.edit().putBoolean("d76.$key",!on).apply();render()}
    }
    fun choose(key:String,name:String,items:List<String>,default:String){
        item(name,IslandPhone78.value(this,key,default)){pick76(name,items){IslandPhone78.save(this,key,items[it]);render()}}
    }
    item("Keys & contacts","Layout, illumination, T9, portraits and speed dial"){keys108()}
    item("SIM lines","Operator, signal and line for this call"){choose76()}
    val level=IslandPhone78.value(this,"level76","Middle")
    col.add76(section("Island   /   "+IslandPhone78.shape(this)))
    choose("level76","Control level",listOf("Beginner","Middle","Pro"),"Middle")
    choose("side76","Keypad position",listOf("Left","Right","Full"),"Full")
    choose("double76","Double tap the Island",listOf("Dialler","Contacts","Recent","DU call","Off"),"Off")
    choose("motion76","Call animation",listOf("Wave","Pulse","Breathe","Slide","Still"),"Wave")
    toggle("discreet","Discreet call timer",false)
    toggle("record","Warn during video capture")
    if(level!="Beginner"){
        toggle("resize","Fit Island to caller")
        toggle("format","Format telephone numbers")
        toggle("work","Include permitted work searches",false)
        toggle("live","Request Android live call chip")
        item("SIM routing","Assign accounts to groups and international calls"){
            val choices=IslandPhone67.groups+"International"
            pick76("Route by group",choices){i->choose76(choices[i])}
        }
        item("Office hours",if(Data76.settings(this,"hours",false))pref.getInt("d76.start",8).toString()+" – "+pref.getInt("d76.end",18)+" hours" else "Off"){office76()}
        item("Hold reminder",pref.getInt("d76.hold",90).let{if(it==0)"Off" else "$it seconds"}){
            val times=listOf(0,30,60,90,120,300)
            pick76("Notify on hold",times.map{if(it==0)"Off" else "$it seconds"}){pref.edit().putInt("d76.hold",times[it]).apply();render()}
        }
        item("Screening decisions","Review and correct individual rules"){review76()}
        item("DU screening questions","Custom prompts by caller group"){questions76()}
    }
    if(level=="Pro"){
        item("Interruption markers","Review camera timestamps"){markers76()}
        item("Telephone menus","Saved non-sensitive sequences"){menu76(null)}
        item("SIM activity and contacts","Open Recent, then tap SIM usage"){go(2)}
        item("Clear local screening and activity log"){AlertDialog.Builder(this).setTitle("Clear local decisions and markers?")
            .setNegativeButton("Keep",null).setPositiveButton("Clear"){_,_->pref.edit().remove("d76.events").apply()}.show()}
    }
    col.add76(section("Phone and network"))
    item("DU Phone launcher","Show or hide the separate Phone icon"){togglePhone104()}
    item("Widget Studio","Preview, pin and edit home screens"){startActivity(Intent(this,WidgetStudio104Activity::class.java))}
    item("System call controls","Permissions, sound, vibration, ringing and blocked numbers"){system104()}
    toggle("risk104","Caller verification and repeat alerts")

    item("Preview a call","Explore controls without dialling"){open(DuRing76::class.java)}
    item("DU call setup","Connect a device or check audio"){du()}
    item("Default Phone and permissions"){classic()}
    item("All Island options","Screening, haptics and lock screen"){open(IslandPhoneSettingsActivity::class.java)}
    item("Reset these controls","Keep your contacts, notes and history"){
        AlertDialog.Builder(this).setTitle("Restore call settings?").setNegativeButton("Cancel",null)
            .setPositiveButton("Restore"){_,_->
                val e=pref.edit()
                for(k in pref.all.keys)if((k.startsWith("d76.") && !k.startsWith("d76.person.") && k!="d76.events") ||
                    (k.startsWith("phone78."+IslandPhone78.shape(this)+".") && k.endsWith("76")))e.remove(k)
                e.apply();render()
            }.show()
    }
    return pageScroll(col)
}
private fun DuPhone76.office76(){
    pick76("Silence outside these hours",listOf("Off","Weekdays","Every day")){
        if(it==0){pref.edit().putBoolean("d76.hours",false).apply();render();return@pick76}
        val all=it==2
        val hours=(0..23).map{h->h.toString().padStart(2,'0')+":00"}
        pick76("Open",hours){a->pick76("Close",hours){b->
            if(a==b)tell("Choose distinct hours") else{
                pref.edit().putBoolean("d76.hours",true).putInt("d76.start",a).putInt("d76.end",b).putBoolean("d76.weekend",all).apply()
                render()
            }
        }}
    }
}
internal fun DuPhone76.review76(){
    val all=Data76.events(this).filter{it[2].startsWith("Screen")}
    pick76("Screening history",all.map{Data76.stamp(it[0].toLong())+" · "+it[1]+"\n"+it[2]}){i->
        val n=all[i][1];if(n.isBlank())open(IslandPhoneSettingsActivity::class.java) else screenPerson76(n)
    }
}
internal fun DuPhone76.screenPerson76(n:String){
    val titles=listOf("Block for 1 hour","Block for a day","Block for a week","Cancel temporary block","Bypass office hours","Bypass unknown silence","Bypass group block","Bypass failed verification","Allow urgent DU alerts")
    val keys=listOf("office","unknown","group","failed","urgent")
    pick76("Rules · $n",titles.mapIndexed{i,label->if(i<4)label else label+if(Data76.get(this,n,keys[i-4])=="on")"  ✓" else ""}){i->
        if(i<=3){
            val hours=listOf(1,24,168,0)[i]
            Data76.put(this,n,"blockUntil",(System.currentTimeMillis()+hours*3600000L).toString())
        }else{
            val key=keys[i-4];Data76.put(this,n,key,if(Data76.get(this,n,key)=="on")"" else "on")
        }
        tell("Rule saved")
    }
}
internal fun Activity.markers76(){
    val log=Data76.events(this).filter{it[2].startsWith("REC")}.map{Data76.stamp(it[0].toLong())+"  ·  "+it[2]}
    info76("Camera interruptions",log.joinToString("\n\n").ifBlank{"No call interruptions recorded"})
}
internal fun DuPhone76.questions76(){
    val groups=IslandPhone67.groups+"Unknown"
    pick76("Question by group",groups){i->
        val key="d76.ask."+groups[i]
        edit76(groups[i],pref.getString(key,"Why are you calling?").orEmpty(),"Pre-answer question",160){pref.edit().putString(key,it).apply()}
    }
}
