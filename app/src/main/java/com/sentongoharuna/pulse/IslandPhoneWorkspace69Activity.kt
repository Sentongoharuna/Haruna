package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** One private place for a call's local note, outcome and follow-up. */
class IslandPhoneWorkspace69Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var body:LinearLayout
    private val number by lazy{intent.getStringExtra("number").orEmpty()}
    private fun dp(n:Int)=px15(n)
    private fun tile(s:String)=TextView(this).apply{text=s;textSize=17f;gravity=Gravity.CENTER_VERTICAL
        minHeight=dp(56);setTextColor(skin.ink);setPadding(dp(12),dp(8),dp(12),dp(8))
        background=CameraLayout21.face(this@IslandPhoneWorkspace69Activity,false,skin.corners,skin)}
    override fun onCreate(state:Bundle?){super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val scroll=ScrollView(this);body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners);setPadding(dp(12),dp(12),dp(12),dp(12))}
        scroll.addView(body);setContentView(scroll);render()
    }
    private fun render(){body.removeAllViews()
        body.addView(tile("‹  Private call workspace").apply{setOnClickListener{finish()}})
        if(number.isBlank()){body.addView(tile("No call selected"));return}
        body.addView(tile(number))
        body.addView(tile("Last outcome · ${IslandPhone69.lastOutcome(this,number).ifBlank{"Unknown"}}"))
        body.addView(tile("Group · ${IslandPhone67.get(this,"group",number).ifBlank{"Unassigned"}}"))
        body.addView(tile("Follow-up · ${IslandPhone67.get(this,"followup",number).ifBlank{"None"}}"))
        body.addView(tile("Private note · ${IslandPhone67.get(this,"note",number).ifBlank{"None"}}")
            .apply{setOnClickListener{
                val input=EditText(this@IslandPhoneWorkspace69Activity).apply{
                    setText(IslandPhone67.get(this@IslandPhoneWorkspace69Activity,"note",number))}
                android.app.AlertDialog.Builder(this@IslandPhoneWorkspace69Activity).setTitle("Private note")
                    .setView(input).setNegativeButton("Cancel",null)
                    .setPositiveButton("Save"){_,_->IslandPhone67.put(this@IslandPhoneWorkspace69Activity,
                        "note",number,input.text.toString());render()}.show()
            }})
        body.addView(tile("Mark follow-up").apply{setOnClickListener{
            android.app.AlertDialog.Builder(this@IslandPhoneWorkspace69Activity).setTitle("Follow-up")
                .setItems(arrayOf("Pending","Returned","Clear")){_,which->
                    IslandPhone67.put(this@IslandPhoneWorkspace69Activity,"followup",number,
                        listOf("Pending","Returned","")[which]);render()
                }.show()
        }})
        body.addView(tile("Redial · confirm in dialler").apply{setOnClickListener{
            startActivity(Intent(this@IslandPhoneWorkspace69Activity,IslandDialerActivity::class.java)
                .putExtra("number",number))
        }})
    }
}
