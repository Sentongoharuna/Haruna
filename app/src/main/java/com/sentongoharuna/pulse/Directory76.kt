package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.provider.*
import android.net.Uri
import android.view.*
import android.widget.*
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.*
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Calendar

internal fun Activity.scan76(contact:Boolean,done:(Barcode)->Unit){
    val opts=GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    runCatching{GmsBarcodeScanning.getClient(this,opts).startScan().addOnSuccessListener{code->
        if(!isFinishing && !isDestroyed)done(code)
    }.addOnFailureListener{info76("QR scanner unavailable",if(contact)"Use New contact or check Google Play services." else "Paste the invitation instead.")}}
        .onFailure{info76("QR scanner unavailable","Check Google Play services.")}
}
internal fun Activity.newContact76(n:String,name:String="",company:String="",role:String="",address:String=""){
    runCatching{startActivity(Intent(Intent.ACTION_INSERT,ContactsContract.Contacts.CONTENT_URI)
        .putExtra(ContactsContract.Intents.Insert.NAME,name).putExtra(ContactsContract.Intents.Insert.PHONE,n)
        .putExtra(ContactsContract.Intents.Insert.COMPANY,company).putExtra(ContactsContract.Intents.Insert.JOB_TITLE,role)
        .putExtra(ContactsContract.Intents.Insert.POSTAL,address))}
        .onFailure{info76("Contacts","No editor available on this device")}
}
internal val fields76=linkedMapOf("company" to "Organisation","role" to "Position","department" to "Department","address" to "Business address","site" to "Property","unit" to "Unit","tags" to "Tags, separated by commas","birthday" to "Birthday · day / month","anniversary" to "Anniversary · day / month")
internal fun DuPhone76.contactTools76(){
    pick76("Contact tools",listOf("New contact","Scan a contact QR","Compare duplicate numbers","Birthdays and anniversaries","Search synced contacts")){
        when(it){
            0->newContact76("")
            1->scan76(true){code->
                val card=code.contactInfo
                val n=card?.phones?.firstOrNull()?.number ?:code.phone?.number
                if(n.isNullOrBlank())tell("Choose a QR code containing a contact number")
                else newContact76(n,card?.name?.formattedName.orEmpty(),card?.organization.orEmpty(),card?.title.orEmpty())
            }
            2->merge76()
            3->occasions76()
            4->open(IslandContactsSearch68Activity::class.java)
        }
    }
}
internal fun DuPhone76.profile76(p:Person76):View{
    val n=p.phone
    val col=row76(true)
    val card=row76(true).apply{pad76(12,16);background=shape76(slate76,line76,23)}
    val face=portrait76(p,88)
    card.add76(face,88,88)
    face.tap76{card76(p)}
    card.add76(type76(p.name,23,ice76,true).apply{gravity=Gravity.CENTER},-1,42)
    card.add76(type76(n,16,hint76).apply{gravity=Gravity.CENTER},-1,24)
    val company=Data76.get(this,n,"company").ifBlank{p.org}
    val detail=listOf(Data76.get(this,n,"role"),company).filter{it.isNotBlank()}.joinToString("  ·  ")
    if(detail.isNotEmpty())card.add76(type76(detail,14,mint76,true).apply{gravity=Gravity.CENTER},-1,27)
    val buttons=row76()
    buttons.add76(btn76("SIM call"){use(p)},0,48,1f,3)
    if(!p.work)buttons.add76(btn76("DU call"){du(n)},0,48,1f,3)
    card.add76(buttons)
    if(!p.work){
        val shortcuts=row76()
        shortcuts.add76(btn76("SMS"){sms104(n.filter{it.isDigit() || it=='+'})},0,46,1f,2)
        shortcuts.add76(btn76("Video"){video108(n)},0,46,1f,2)
        shortcuts.add76(btn76("Speed"){speed104(assign=n.filter{it.isDigit() || it=='+'})},0,46,1f,2)
        card.add76(shortcuts)
    }
    col.add76(card,-1,-2,0f,3)
    if(p.work){
        col.add76(type76("Work profile · managed by Android",14,warm76).apply{pad76(8,14)})
        return pageScroll(col)
    }
    col.add76(section("Business profile"))
    val meta=fields76.keys.filter{it!="role" && it!="company"}.mapNotNull{k->
        val v=Data76.get(this,n,k)
        if(v.isBlank())null else fields76.getValue(k).substringBefore(',')+"   ·   "+v
    }
    val group=IslandPhone67.get(this,"group",n)
    for(line in (if(group.isEmpty())emptyList() else listOf("Group   ·   $group"))+meta)
        col.add76(type76(line,15,ice76).apply{pad76(8,6);maxLines=3})
    fun duo(a:String,b:String,first:()->Unit,second:()->Unit){
        val r=row76();r.add76(btn76(a,first),0,49,1f,3);r.add76(btn76(b,second),0,49,1f,3);col.add76(r)
    }
    if(Numbers104.plain(n))duo("Write SMS","Speed dial",{sms104(n)},{speed104(assign=n)})
    if(p.id>0 && !p.work)duo("Edit in Contacts","All numbers",{
        val uri=android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Contacts.CONTENT_URI,p.id)
        runCatching{startActivity(android.content.Intent(android.content.Intent.ACTION_EDIT,uri))}.onFailure{tell("Contact editor unavailable")}
    },{
        val list=people.filter{it.id==p.id && !it.work}.ifEmpty{listOf(p)}
        pick76(p.name,list.map{it.phone}){use(list[it])}
    })
    if(n.isNotBlank())duo("T9 nickname","Preferred SIM",{
        edit76("Local nickname",Data76.get(this,n,"alias104"),limit=50){Data76.put(this,n,"alias104",it.trim());reload()}
    },{
        val sims=Data76.sims(this)
        pick76("Route calls to this number",listOf("Inherit group or Android")+sims.map{it.label.toString()}){i->
            IslandPhone67.put(this,"sim",n,sims.getOrNull(i-1)?.accountHandle?.id.orEmpty());render()
        }
    })
    duo("Edit details","Calling card",{editProfile76(p)},{card76(p)})
    duo("Group","Screening",{pick76("Group",IslandPhone67.groups+listOf("None")){i->IslandPhone67.put(this,"group",n,IslandPhone67.groups.getOrNull(i).orEmpty());render()}},{screenPerson76(n)})
    duo("Callback","Contact QR",{remind76(n)},{qr76(p)})
    duo("Private note",if(IslandPhone67.flag(this,"pin",n))"Unpin" else "Pin",{edit76("Private note",IslandPhone67.get(this,"note",n),limit=2000){v->
        IslandPhone67.put(this,"note",n,v);Data76.event(this,n,if(v.isEmpty())"Note removed" else "Private note updated");render()
    }},{IslandPhone67.flag(this,"pin",n,!IslandPhone67.flag(this,"pin",n));render()})
    if(IslandPhone78.boolean(this,"hideHistory",false))return pageScroll(col)
    col.add76(section("Relationship history"))
    val related=events.filter{IslandPhone67.number(it.number)==p.key}
    if(related.isNotEmpty())col.add76(type76(Numbers104.summary(related),14,mint76).apply{pad76(6);maxLines=2})
    val note=IslandPhone67.get(this,"note",n)
    if(note.isNotBlank())col.add76(type76(note,15,sky76).apply{pad76(8);maxLines=5})
    val follow=IslandPhone67.get(this,"followup",n)
    if(follow.isNotBlank())col.add76(type76("Follow-up · $follow",15,warm76).apply{pad76(8)})
    val entries=events.filter{IslandPhone67.number(it.number)==p.key}.map{
        it.at to ((when(it.kind){1->"Incoming";2->"Outgoing";3->"Missed";else->"Phone call"})+" · "+Rules76.clock(it.seconds*1000))
    }+Data76.events(this).filter{it[1]==p.key}.map{(it[0].toLongOrNull()?:0L) to it[2]}
    if(entries.isEmpty())col.add76(type76("No activity on this phone",14,hint76).apply{pad76(6)})
    for((at,what)in entries.sortedByDescending{it.first}.take(60)){
        val r=row76(true).apply{pad76(12,10);background=shape76(slate76)}
        r.add76(type76(what,15,ice76).apply{maxLines=2});r.add76(type76(Data76.stamp(at),13,hint76),-1,23)
        col.add76(r,-1,-2,0f,3)
    }
    return pageScroll(col)
}
private fun DuPhone76.editProfile76(p:Person76){
    val col=row76(true).apply{pad76(15,4)}
    val inputs=fields76.mapValues{(k,v)->
        col.add76(type76(v,13,hint76))
        val box=EditText(this).apply{
            setText(Data76.get(context,p.phone,k).ifEmpty{if(k=="company")p.org else ""})
            setSingleLine();maxEms=80
        }
        col.add76(box,-1,52);box
    }
    AlertDialog.Builder(this).setTitle("Private DU profile").setView(pageScroll(col)).setNegativeButton("Cancel",null)
        .setPositiveButton("Save"){_,_->
            inputs.forEach{(k,v)->Data76.put(this,p.phone,k,v.text.toString().trim().take(180))}
            Data76.event(this,p.phone,"Profile updated");render()
        }.show()
}
private fun DuPhone76.card76(p:Person76){
    pick76("Calling card",listOf("Preview incoming call","Add full-screen photograph","Remove photograph","Light lettering","Medium lettering","Bold lettering","Change accent colour")){i->
        when(i){
            0->open(DuRing76::class.java){putExtra("name",p.name);putExtra("number",p.phone)}
            1->{photoNumber=p.phone;runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),769)}.onFailure{tell("No photo picker available")}}
            2->Data76.put(this,p.phone,"portrait","")
            3,4,5->Data76.put(this,p.phone,"font",(i-3).toString())
            else->{val list=listOf("Green","Amber","Violet","Cyan");pick76("Accent",list){j->IslandPhone67.put(this,"colour",p.phone,list[j]);render()}}
        }
    }
}
private fun DuPhone76.qr76(p:Person76){
    fun safe(s:String)=s.filter{it!='\r' && it!='\n'}.replace("\\","\\\\").replace(";","\\;").replace(",","\\,")
    val data="BEGIN:VCARD\r\nVERSION:3.0\r\nFN:"+safe(p.name)+"\r\nN:"+safe(p.name)+";;;;\r\nTEL:"+safe(p.phone)+"\r\nEND:VCARD"
    runCatching{
        val b=com.google.zxing.qrcode.QRCodeWriter().encode(data,com.google.zxing.BarcodeFormat.QR_CODE,660,660,mapOf(com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"))
        val map=Bitmap.createBitmap(IntArray(660*660){if(b[it%660,it/660])Color.BLACK else Color.WHITE},660,660,Bitmap.Config.ARGB_8888)
        AlertDialog.Builder(this).setTitle(p.name).setMessage("Shares this name and number only").setView(ImageView(this).apply{setImageBitmap(map);adjustViewBounds=true})
            .setPositiveButton("Done",null).show().window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }.onFailure{tell("Unable to create the contact code")}
}
private fun DuPhone76.merge76(){
    val groups=people.filter{!it.work && it.key.length>=7}.groupBy{it.key}.values.filter{it.map{p->p.id}.distinct().size>1}
    if(groups.isEmpty()){tell("No duplicate numbers in this directory");return}
    pick76("Compare duplicates",groups.map{g->g.joinToString(" / "){it.name}}){i->
        val group=groups[i]
        val fields=linkedMapOf<String,List<String>>("Name" to group.map{it.name}.distinct(),"Organisation" to group.map{it.org}.filter{it.isNotBlank()}.distinct(),
            "Number" to group.map{it.phone}.distinct())
        val col=row76(true).apply{pad76(16)}
        val choices=fields.mapValues{(key,values)->
            col.add76(type76(key,14,mint76))
            RadioGroup(this).also{rg->
                for(v in values+if(key=="Organisation")listOf("Omit") else emptyList()){
                    rg.addView(RadioButton(this).apply{id=View.generateViewId();text=v})
                }
                rg.check(rg.getChildAt(0).id);col.add76(rg)
            }
        }
        AlertDialog.Builder(this).setTitle("Combine selected fields").setMessage("Review the combined card in Android. Originals are kept.").setView(pageScroll(col))
            .setNegativeButton("Cancel",null).setPositiveButton("Review in Contacts"){_,_->
                fun read(k:String)=choices.getValue(k).let{it.findViewById<RadioButton>(it.checkedRadioButtonId).text.toString()}
                newContact76(read("Number"),read("Name"),read("Organisation").takeUnless{it=="Omit"}.orEmpty())
            }.show()
    }
}
private fun DuPhone76.occasions76(){
    val now=Calendar.getInstance()
    val rows=people.filter{!it.work}.flatMap{p->listOf("birthday","anniversary").mapNotNull{key->
        runCatching{
            val d=Data76.get(this,p.phone,key).split('/')
            val cal=Calendar.getInstance().apply{isLenient=false;set(now.get(Calendar.YEAR),d[1].trim().toInt()-1,d[0].trim().toInt(),9,0,0)}
            if(cal.timeInMillis<System.currentTimeMillis())cal.add(Calendar.YEAR,1)
            Triple(cal.timeInMillis,p,key)
        }.getOrNull()
    }}.sortedBy{it.first}
    pick76("Occasions · add reminders",rows.map{it.second.name+" · "+it.third+"\n"+Data76.stamp(it.first)}){i->
        val r=rows[i]
        runCatching{startActivity(Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE,r.second.name+" · "+r.third)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,r.first)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,r.first+1800000)
            .putExtra(CalendarContract.Events.RRULE,"FREQ=YEARLY"))}.onFailure{tell("No calendar editor installed")}
    }
}
