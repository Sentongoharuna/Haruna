package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CallLog
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Review actual blocked call log records and undo a local number rule. */
class IslandBlocked69Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var body:LinearLayout
    private fun dp(n:Int)=px15(n)
    private fun tile(s:String)=TextView(this).apply{text=s;textSize=17f;gravity=Gravity.CENTER_VERTICAL
        minHeight=dp(54);setTextColor(skin.ink);setPadding(dp(12),dp(8),dp(12),dp(8))
        background=CameraLayout21.face(this@IslandBlocked69Activity,false,skin.corners,skin)}
    override fun onCreate(state:Bundle?){super.onCreate(state)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(12),dp(12),dp(12))}
        scroll.addView(body);setContentView(scroll);render()
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(code,permissions,grants);if(code==692)render()
    }
    private fun render(){body.removeAllViews()
        body.addView(tile("‹  Blocked calls · review").apply{setOnClickListener{finish()}})
        if(checkSelfPermission(Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED){
            body.addView(tile("Allow call history access").apply{setOnClickListener{
                requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG),692)}});return
        }
        val columns=arrayOf(CallLog.Calls.NUMBER,CallLog.Calls.DATE)
        var count=0
        runCatching{contentResolver.query(CallLog.Calls.CONTENT_URI,columns,
            CallLog.Calls.TYPE+"=?",arrayOf(CallLog.Calls.BLOCKED_TYPE.toString()),
            CallLog.Calls.DATE+" DESC")?.use{c->while(c.moveToNext() && count<150){
                val number=c.getString(0).orEmpty();val date=android.text.format.DateFormat.getDateFormat(this)
                    .format(java.util.Date(c.getLong(1)))
                val reason=IslandPhone69.screeningReason(this,number).ifBlank{"Blocked · source not recorded"}
                val local=IslandPhone67.flag(this,"block",number)
                body.addView(tile("$number · $date\nLatest decision for this number · $reason${if(local)" · tap to unblock" else ""}").apply{
                    setOnClickListener{android.app.AlertDialog.Builder(this@IslandBlocked69Activity)
                        .setTitle(number).setMessage(reason).setNegativeButton("Keep",null)
                        .setPositiveButton(if(local)"Unblock" else "Trust number"){_,_->
                            if(local)IslandPhone67.flag(this@IslandBlocked69Activity,"block",number,false)
                            else IslandPhone67.flag(this@IslandBlocked69Activity,"allow",number,true)
                            render()
                        }.show()}
                });count++
            }}}
        }.onFailure{body.addView(tile("Call history unavailable"))}
        if(count==0)body.addView(tile("No blocked calls in Android call history"))
    }
}
