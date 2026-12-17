package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONObject
import java.util.concurrent.Executors

/** Only known picture settings travel. No recordings, access grants, accounts or notification contents. */
internal class Setup45(private val a:Activity){
    private val owner=a as? ComponentActivity
    private fun report(msg:String){if(!a.isFinishing && !a.isDestroyed)Toast.makeText(a,msg,Toast.LENGTH_LONG).show()}
    private val export=owner?.activityResultRegistry?.register("du45write_"+System.identityHashCode(this),
        ActivityResultContracts.CreateDocument("application/json")){u->
        if(u!=null)io.execute{
            val ok=runCatching{
                val data=encode(a).toString(2)
                requireNotNull(a.contentResolver.openOutputStream(u,"wt")).bufferedWriter().use{it.write(data)}
            }.isSuccess
            a.runOnUiThread{report(if(ok)"Five profiles saved" else "Cannot save profiles")}
        }
    }
    private val restore=owner?.activityResultRegistry?.register("du45read_"+System.identityHashCode(this),
        ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)io.execute{
            val doc=runCatching{
                val raw=requireNotNull(a.contentResolver.openInputStream(uri)).bufferedReader().use{r->
                    val out=StringBuilder();val t=CharArray(1024)
                    while(true){val n=r.read(t);if(n<0)break;require(out.length+n<=131072);out.append(t,0,n)}
                    out.toString()
                }
                JSONObject(raw).also{validate(it)}
            }.getOrNull()
            a.runOnUiThread{
                if(a.isFinishing || a.isDestroyed)return@runOnUiThread
                if(doc==null)report("Cannot read this DU settings file")
                else AlertDialog.Builder(a).setTitle("Restore five camera profiles?")
                    .setMessage("Replace saved picture controls and instrument style. Recordings stay on this phone.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Restore"){_,_->
                        apply45(a,doc);report("Profiles restored. Reopen the camera to refresh all controls.")
                    }.show()
            }
        }
    }
    fun write(){export?.launch("DU-Camera-Profiles.json") ?: report("Use the Main camera")}
    fun read(){restore?.launch(arrayOf("application/json","text/plain")) ?: report("Use the Main camera")}
    fun close(){restore?.unregister();export?.unregister()}
    companion object{
        private val io=Executors.newSingleThreadExecutor()
        private val toggles=(1..120).map{"switch$it"}+listOf("focus40","auto31")+
            listOf("peak","shade","split","zebra","rgb","zones").map{"scope31$it"}
        private val dials=listOf(12,66,75,76,89,92,93,111,112,113,117,118,360,361).map{"adjust$it"}
        private val looks=listOf("profile31","personal44A","personal44B","personal44C")
        fun encode(c:Context):JSONObject{
            val doc=JSONObject().put("schema","DU45-1")
            for(cam in Cam19.entries){
                val settings=Detail28.prefs(c,cam)
                val o=JSONObject()
                settings.all.forEach{(k,v)->if(k in toggles || k in dials || k in looks)o.put(k,v)}
                doc.put(cam.name,o)
            }
            val style=InterfaceSkin.active(c)
            doc.put("finish",InterfaceSkin.active(c).finish.name)
            doc.put("instrument",style.instrument30?.name.orEmpty())
            return doc
        }
        fun validate(doc:JSONObject){
            require(doc.getString("schema")=="DU45-1")
            require(InterfaceSkin.Finish.entries.any{it.name==doc.getString("finish")})
            val instrument=doc.optString("instrument","")
            require(instrument.isEmpty() || Instrument30.entries.any{it.name==instrument})
            for(cam in Cam19.entries){
                val o=doc.getJSONObject(cam.name)
                for(k in o.keys()){
                    val v=o.get(k)
                    when(k){
                        in toggles->require(v is Boolean)
                        in dials->require(v is Int && v in 0..100)
                        in looks->{
                            require(v is String && v.length<=240)
                            val parts=v.split("|")
                            require(parts.size in 8..9 && Look31.entries.any{it.name==parts[1]})
                            require(parts[7].split(",").let{it.size==8 && it.all {n->n.toInt() in 0..100}})
                            require(parts[3].toInt() in 0..255)
                            for(i in listOf(0,2,4,5,6,8))if(i<parts.size)parts[i].toBooleanStrict()
                        }
                        else->error("Unknown control")
                    }
                }
            }
        }
        fun apply45(c:Context,doc:JSONObject){
            validate(doc)
            for(cam in Cam19.entries){
                val edit=Detail28.prefs(c,cam).edit()
                for(k in toggles+dials+looks)edit.remove(k)
                val o=doc.getJSONObject(cam.name)
                for(k in o.keys())when(val v=o.get(k)){
                    is Boolean->edit.putBoolean(k,v)
                    is Int->edit.putInt(k,v)
                    is String->edit.putString(k,v)
                }
                edit.apply()
            }
            val look=InterfaceSkin.active(c).copy()
            val saved=InterfaceSkin.Finish.valueOf(doc.getString("finish"))
            if(look.finish!=saved || look.instrument30?.name.orEmpty()!=doc.optString("instrument",""))look.pick(saved)
            val instrument=doc.optString("instrument","")
            if(instrument.isNotEmpty() && look.instrument30?.name!=instrument)Instrument30.entries.first{it.name==instrument}.applyTo(look)
            if(look.spec.toString()!=InterfaceSkin.active(c).spec.toString())InterfaceSkin.install(c,look)
        }
        fun record(c:Context,p:Cam19,step:Int){
            if(!Studio41.on(c,p,100))return
            val f=Detail28.prefs(c,p)
            f.edit().putLong("path45.$step",System.currentTimeMillis()).apply()
        }
        fun history(c:Context,p:Cam19):String{
            val f=Detail28.prefs(c,p)
            return listOf("Home","Prepare","Shoot","Direct","Review").mapIndexed{i,s->
                val ms=f.getLong("path45.$i",0)
                s+"   ·   "+if(ms<=0L)"Not visited" else android.text.format.DateFormat.format("dd MMM HH:mm:ss",ms)
            }.joinToString("\n")
        }
    }
}
