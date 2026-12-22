package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject

/** Previewed export and import of app-owned dialler data, without Android contacts or call recordings. */
class IslandPhoneBackup69Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var body:LinearLayout
    private fun dp(n:Int)=px15(n)
    private fun tile(s:String)=TextView(this).apply{text=s;textSize=16f;gravity=Gravity.CENTER_VERTICAL
        minHeight=dp(52);setTextColor(skin.ink);setPadding(dp(12),dp(7),dp(12),dp(7))
        background=CameraLayout21.face(this@IslandPhoneBackup69Activity,false,skin.corners,skin)}
    override fun onCreate(state:Bundle?){super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val scroll=ScrollView(this);body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(12),dp(12),dp(12))}
        scroll.addView(body);setContentView(scroll);render()
    }
    private fun permitted(key:String)=listOf("group","note","sim","followup","block","allow","pin")
        .any{key.startsWith("phone67.$it.")}
    private fun snapshot():JSONObject{val records=JSONObject()
        WorkflowSetup.prefs(this).all.toSortedMap().forEach{(key,value)->
            if(permitted(key) && (value is String || value is Boolean))records.put(key,value)
        }
        return JSONObject().put("format","DU-phone-owned-data-1").put("records",records)
    }
    private fun summary(records:JSONObject):String{
        val keys=records.keys().asSequence().toList()
        val counts=listOf("note","group","sim","followup","block","allow","pin").map{kind->
            "$kind: ${keys.count{it.startsWith("phone67.$kind.")}}"}
        return counts.joinToString(" · ")+"\n\n"+keys.take(12).joinToString("\n"){key->
            val value=records.opt(key)
            if(key.startsWith("phone67.note."))"$key · private note (${value.toString().length} characters)"
            else "$key · $value"
        }+(if(keys.size>12)"\n… ${keys.size-12} more" else "")
    }
    private fun render(){body.removeAllViews()
        body.addView(tile("‹  Dialler data backup").apply{setOnClickListener{finish()}})
        body.addView(tile("App-owned notes, groups, preferred SIMs, follow-ups and number choices. Android contacts, call history and audio files are excluded."))
        val records=snapshot().getJSONObject("records")
        body.addView(tile("Current data · ${records.length()} entries\n${summary(records)}"))
        body.addView(tile("Preview and export JSON").apply{setOnClickListener{
            android.app.AlertDialog.Builder(this@IslandPhoneBackup69Activity).setTitle("Export preview")
                .setMessage(summary(records)).setNegativeButton("Cancel",null)
                .setPositiveButton("Choose file"){_,_->startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE,"DU-Phone-Data.json"),6901)}.show()
        }})
        body.addView(tile("Select JSON to preview and import").apply{setOnClickListener{
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json"),6902)
        }})
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){super.onActivityResult(code,result,data)
        if(result!=RESULT_OK)return
        val uri=data?.data ?:return
        if(code==6901){runCatching{contentResolver.openOutputStream(uri,"wt")?.bufferedWriter()?.use{
            it.write(snapshot().toString(2))
        } ?:error("File unavailable")}.onSuccess{toast("Dialler data exported")}.onFailure{toast("Export failed")}}
        if(code==6902){runCatching{
            val raw=contentResolver.openInputStream(uri)?.use{stream->
                val out=java.io.ByteArrayOutputStream()
                val buffer=ByteArray(8192)
                while(true){val n=stream.read(buffer);if(n<0)break
                    out.write(buffer,0,n);require(out.size()<=1_000_000){"File too large"}}
                String(out.toByteArray(),Charsets.UTF_8)
            } ?:error("File unavailable")
            val json=JSONObject(raw);require(json.optString("format")=="DU-phone-owned-data-1")
            val input=json.getJSONObject("records")
            val keys=input.keys().asSequence().toList()
            require(keys.size<=10000 && keys.all(::permitted))
            require(keys.all{input.opt(it) is String || input.opt(it) is Boolean})
            android.app.AlertDialog.Builder(this).setTitle("Import ${keys.size} app entries?")
                .setMessage(summary(input)+"\n\nExisting entries with matching keys will be replaced.")
                .setNegativeButton("Cancel",null).setPositiveButton("Import"){_,_->
                    val editor=WorkflowSetup.prefs(this).edit()
                    for(key in keys){when(val value=input.get(key)){
                        is String->editor.putString(key,value)
                        is Boolean->editor.putBoolean(key,value)
                    }}
                    editor.apply();render();toast("Dialler data imported")
                }.show()
        }.onFailure{toast("Invalid or unreadable dialler backup")}}
    }
    private fun toast(message:String){android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_LONG).show()}
}
