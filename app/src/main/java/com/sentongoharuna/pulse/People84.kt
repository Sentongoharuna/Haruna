package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Build
import android.provider.ContactsContract
import android.view.*
import android.widget.*
import org.json.JSONObject

/** Lightweight line drawing at the top of the number card. */
internal class Orbit84(a:Context):View(a){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND}
    override fun onDraw(c:Canvas){
        val scale=minOf(width,height)/68f
        c.save();c.translate(width*.5f,height*.5f);c.scale(scale,scale)
        pen.strokeWidth=1.6f;pen.color=sky76
        c.drawCircle(0f,0f,23f,pen);c.drawOval(RectF(-10f,-23f,10f,23f),pen)
        c.drawLine(-22f,0f,22f,0f,pen)
        c.drawOval(RectF(-20f,-11f,20f,11f),pen)
        c.rotate(-30f);pen.color=mint76;pen.strokeWidth=2f;c.drawArc(RectF(-32f,-10f,32f,10f),-24f,228f,false,pen)
        pen.style=Paint.Style.FILL;c.drawCircle(29f,-4f,4f,pen);pen.style=Paint.Style.STROKE;c.restore()
    }
}
internal class People84(val a:IslandLanCallActivity,val use:(String)->Unit,val voice:()->Unit,val video:()->Unit,val reload:()->Unit){
    private fun fail(s:String){if(!a.isDestroyed)a.show(s)}
    fun remember(h:String,name:String){
        if(Cloud84.handle(h).isEmpty()||h==Cloud84.me)return
        a.cloudPeer84(h)
        a.edit76("Save "+Cloud84.label(h),name,"Contact name",64){s->
            if(s.isNotBlank()){Cloud84.save(h,s);a.show("Saved to DU contacts")}
        }
    }
    fun resolve(raw:String){
        if(raw.trim().startsWith("@")){a.lookup85(raw.trim());return}
        val h=Cloud84.handle(raw)
        if(h.isBlank()){open();return}
        if(h==Cloud84.me){fail("This is your number");return}
        a.show("Checking DU number…")
        Cloud84.find(h,{v->
            if(a.isDestroyed)return@find
            a.cloudPeer84(h)
            val label=v.optString("name").ifBlank{Cloud84.label(h)}
            val box=a.row76(true).apply{pad76(18,12)}
            val photo=v.optString("photo")
            if(photo.isNotEmpty())runCatching{
                val rawPhoto=android.util.Base64.decode(photo,0)
                val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                BitmapFactory.decodeByteArray(rawPhoto,0,rawPhoto.size,opts)
                if(opts.outWidth in 1..128&&opts.outHeight in 1..128)
                    box.add76(ImageView(a).apply{setImageBitmap(BitmapFactory.decodeByteArray(rawPhoto,0,rawPhoto.size))},64,64)
            }
            box.add76(a.type76(Cloud84.label(h)+"   ·   "+if(v.optBoolean("online"))"Recently online" else "Offline",15,sky76,true))
            val details=listOf("nick","company","state","bio").mapNotNull{k->
                if(v.isNull(k)||v.optString(k).isBlank())null else (if(k=="nick")"@" else "")+v.optString(k)
            }
            if(details.isNotEmpty())box.add76(a.type76(details.joinToString("  ·  "),14,sky76).apply{maxLines=4},m=4)
            val dlg=AlertDialog.Builder(a).setTitle(label).setView(ScrollView(a).apply{addView(box)}).setNegativeButton("Close",null).create()
            fun item(title:String,fn:()->Unit){box.add76(a.btn76(title){dlg.dismiss();use(h);fn()},h=48,m=2)}
            item("DU Voice",voice);item("DU Video",video)
            item("Message"){a.startActivity(Chat86Activity.direct(a,h))}
            item("Voice message"){a.hub85.record(h)}
            item("Schedule meeting"){a.planner80.schedule85(h)}
            item("Save DU contact"){remember(h,label)}
            item("Block or report"){block(h)}
            dlg.show()
        },::fail)
    }
    fun open(){
        val rows=Cloud84.saved();val names=rows.keys().asSequence().sortedBy{rows.optString(it)}.toList()
        val labels=names.map{rows.optString(it)+"   ·   "+Cloud84.label(it)}
        a.pick76("DU people",listOf("Find a DU number","Match saved DU numbers","Recent and missed calls","Blocked numbers")+labels){i->
            when(i){
                0->a.edit76("Find a person","","DU-123456789",32){s->if(Cloud84.handle(s).isEmpty())fail("Enter nine digits")else resolve(s)}
                1->allow()
                2->history()
                3->blocked()
                else->{
                    val h=names[i-4]
                    a.pick76(rows.optString(h),listOf("DU Voice","DU Video","Use number","Rename","Remove saved contact","Block or report")){v->
                        use(h)
                        when(v){0->voice();1->video();3->remember(h,rows.optString(h));4->Cloud84.save(h,"");5->block(h)}
                    }
                }
            }
        }
    }
    fun history(){
        val list=Cloud84.history()
        if(list.length()==0){fail("No recent internet calls");return}
        val labels=(0 until list.length()).map{n->
            val q=list.getJSONObject(n)
            val time=java.text.DateFormat.getDateTimeInstance(3,3).format(java.util.Date(q.getLong("when")))
            q.getString("what")+"    "+Cloud84.label(q.getString("h"))+"\n"+time+q.optString("details")
        }
        a.pick76("DU calls · tap to call back",labels+"Clear DU call history"){index->
            if(index==labels.size)AlertDialog.Builder(a).setTitle("Clear local DU call history?").setPositiveButton("Clear"){_,_->Cloud84.clearHistory()}.setNegativeButton("Keep",null).show()
            else{
                val h=list.getJSONObject(index).getString("h")
                a.pick76(Cloud84.label(h),listOf("Call back","Video call","Save contact","Block or report","Voice message","Schedule meeting")){v->
                    use(h);when(v){0->voice();1->video();2->remember(h,"");3->block(h);4->a.hub85.record(h);5->a.planner80.schedule85(h)}
                }
            }
        }
    }
    private fun block(h:String){
        a.pick76(Cloud84.label(h),listOf("Block this DU number","Block and report spam","Cancel")){i->
            if(i<2)Cloud84.block(h,true,i==1,{fail("Number blocked")},::fail)
        }
    }
    fun blocked(){
        val rows=Cloud84.card().optJSONArray("blocked")
        if(rows==null||rows.length()==0){fail("No DU numbers blocked");return}
        a.pick76("Choose a number to unblock",(0 until rows.length()).map{Cloud84.label(rows.getString(it))}){i->
            Cloud84.block(rows.getString(i),false,false,{fail("Number unblocked")},::fail)
        }
    }
    private fun allow(){
        AlertDialog.Builder(a).setTitle("Find DU contacts?")
            .setMessage("Match entries labelled DU or written as DU-123456789. Only their DU numbers are checked with the network. Other names and SIM numbers stay on this phone. Run this check again when you save new contacts.")
            .setNegativeButton("Cancel",null).setPositiveButton("Allow"){_,_->
                if(a.checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)match()
                else a.requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),840)
            }.show()
    }
    fun match(){
        a.show("Matching DU entries…")
        Thread{
            val found=linkedMapOf<String,String>()
            runCatching{
                val phone=ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                a.contentResolver.query(phone,arrayOf("display_name","data1","data3"),null,null,"display_name ASC")?.use{r->
                    while(r.moveToNext()){
                        val value=r.getString(1).orEmpty()
                        if(!value.trim().startsWith("DU-",true)&&!r.getString(2).orEmpty().equals("DU",true))continue
                        val h=Cloud84.handle(value)
                        if(h.isNotBlank()&&h!=Cloud84.me)found[h]=r.getString(0)?:Cloud84.label(h)
                    }
                }
            }
            a.runOnUiThread{
                if(a.isDestroyed)return@runOnUiThread
                val pending=found.keys.filterNot{Cloud84.saved().has(it)}.take(60)
                fun next(i:Int,matched:Int){
                    if(a.isDestroyed)return
                    if(i>=pending.size){fail("Matched "+matched+" new DU entries · "+found.size+" labelled contacts");return}
                    val h=pending[i]
                    Cloud84.find(h,{Cloud84.save(h,found.getValue(h));a.cloudPeer84(h);next(i+1,matched+1)},{next(i+1,matched)})
                }
                next(0,0)
            }
        }.start()
    }
    fun recover(){
        a.edit76("Restore your number","","DU number",32){raw->
            val h=Cloud84.handle(raw)
            if(h.isBlank()||h==Cloud84.me){fail("Enter your previous DU number");return@edit76}
            val input=EditText(a).apply{hint="Private recovery key";isSaveEnabled=false;inputType=129
                if(Build.VERSION.SDK_INT>=26)importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO}
            AlertDialog.Builder(a).setTitle("Move "+Cloud84.label(h)+" here?")
                .setMessage("Your current number will be replaced. The former device will lose access. Save the new recovery key after moving.")
                .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Restore"){_,_->
                    Cloud84.recover(h,input.text.toString().trim().lowercase(),{reload()},::fail)
                }.show()
        }
    }
    fun key(){
        if(Call76.locked(a)||Cloud84.me.isBlank()){fail("Unlock and connect first");return}
        Cloud84.showKey({s->
            if(!a.isDestroyed&&!Call76.locked(a)){
                val dlg=AlertDialog.Builder(a).setTitle("Private recovery key").setMessage(Cloud84.number+"\n\n"+s+"\n\nKeep this key privately with your number. Anyone with both can move your account.").setPositiveButton("Hide",null).create()
                dlg.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                dlg.show()
            }
        },::fail)
    }
}
