package com.sentongoharuna.pulse

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Visual and touch rehearsal. Never registers or places a real call. */
class IslandPhoneTest69Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var root:LinearLayout
    private var scene="Ringing"
    private fun dp(n:Int)=px15(n)
    private fun tile(s:String,active:Boolean=false)=TextView(this).apply{text=s;textSize=18f;gravity=Gravity.CENTER
        minHeight=dp(60);setTextColor(if(active)skin.accent else skin.ink)
        background=CameraLayout21.face(this@IslandPhoneTest69Activity,active,skin.corners,skin)}
    override fun onCreate(state:Bundle?){super.onCreate(state)
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(24),dp(12),dp(12))}
        setContentView(root);render()
    }
    private fun render(){root.removeAllViews()
        root.addView(tile("‹  Call Island test · simulated only",true).apply{setOnClickListener{finish()}})
        val select=LinearLayout(this)
        for(mode in listOf("Ringing","Waiting","Active"))select.addView(tile(mode,scene==mode).apply{
            setOnClickListener{scene=mode;render()}
        },LinearLayout.LayoutParams(0,dp(58),1f))
        root.addView(select)
        root.addView(tile("$scene · Sample contact · SIM 1",true))
        root.addView(tile(if(scene=="Active")"00:42 · Speaker · Microphone on" else "Sample caller · +256 700 000 000"))
        if(scene=="Waiting")root.addView(tile("Current call · Sample colleague · 03:10"))
        val actions=LinearLayout(this)
        val labels=when(scene){"Active"->listOf("Mute","Keypad","Hold","End")
            "Waiting"->listOf("Answer waiting","Decline waiting","Swap")
            else->listOf("Answer","Decline","Silence")}
        for(label in labels)actions.addView(tile(label,label=="Answer" || label=="End").apply{
            setOnClickListener{IslandPhone78.feedback(this);android.widget.Toast.makeText(
                this@IslandPhoneTest69Activity,"Preview only · $label",android.widget.Toast.LENGTH_SHORT).show()}
        },LinearLayout.LayoutParams(0,dp(72),1f))
        root.addView(actions)
        root.addView(tile("${IslandPhone78.shape(this)} · ring ${IslandPhone78.value(this,"ringPosition","CENTRE")} · active ${IslandPhone78.value(this,"activePosition","CENTRE")} · ${IslandPhone78.value(this,"size","STANDARD")}"))
        root.addView(tile("No call is placed, answered or declined on this page."))
    }
}
