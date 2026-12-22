package com.sentongoharuna.pulse

import android.app.Activity
import android.os.Bundle
import android.telecom.Call
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Dedicated conference participant controls, available only for reported capabilities. */
class IslandConference69Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var root:LinearLayout
    private val listener:()->Unit={runOnUiThread{render()}}
    private fun dp(v:Int)=px15(v)
    private fun tile(s:String,on:Boolean=false)=TextView(this).apply{text=s;textSize=18f
        gravity=Gravity.CENTER;minHeight=dp(58);setTextColor(if(on)skin.accent else skin.ink)
        background=CameraLayout21.face(this@IslandConference69Activity,on,skin.corners,skin)}
    override fun onCreate(state:Bundle?){super.onCreate(state)
        val scroll=ScrollView(this);root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(24),dp(12),dp(12))}
        scroll.addView(root);setContentView(scroll);IslandInCallService.listeners.add(listener);render()
    }
    override fun onDestroy(){IslandInCallService.listeners.remove(listener);super.onDestroy()}
    private fun render(){root.removeAllViews()
        root.addView(tile("‹  Conference participants",true).apply{setOnClickListener{finish()}})
        val call=IslandInCallService.active()
        if(Call76.locked(this)){root.addView(tile("Unlock to see participants"));return}
        call?.conferenceableCalls?.forEach{other->
            root.addView(tile("Rejoin "+IslandPhone78.identity(this,other).name,true).apply{
                setOnClickListener{if(other in call.conferenceableCalls)call.conference(other)}
            })
        }
        if(call==null || call.children.isEmpty()){root.addView(tile("No active conference"));return}
        for(child in call.children){
            val who=IslandPhone78.identity(this,child)
            root.addView(portrait76(Person76(0,who.name,who.number),56,who.photo),LinearLayout.LayoutParams(dp(56),dp(56)))
            root.addView(tile("${who.name} · ${IslandPhone78.state(child)} · ${IslandPhone78.sim(this,child)}"))
            if(child.details.can(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE))
                root.addView(tile("Separate ${who.name}").apply{setOnClickListener{child.splitFromConference()}})
            if(child.details.can(Call.Details.CAPABILITY_DISCONNECT_FROM_CONFERENCE))
                root.addView(tile("Remove ${who.name}").apply{setOnClickListener{
                    android.app.AlertDialog.Builder(this@IslandConference69Activity)
                        .setTitle("Remove participant?").setMessage(who.name)
                        .setNegativeButton("Keep",null).setPositiveButton("Remove"){_,_->child.disconnect()}.show()
                }})
        }
        if(call.details.can(Call.Details.CAPABILITY_SWAP_CONFERENCE))
            root.addView(tile("Swap conference calls").apply{setOnClickListener{call.swapConference()}})
        root.addView(tile("Return to call").apply{setOnClickListener{finish()}})
    }
}
