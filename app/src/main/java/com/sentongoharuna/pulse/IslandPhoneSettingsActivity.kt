package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Independent phone-only choices; changing them never resets camera controls. */
class IslandPhoneSettingsActivity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var body:LinearLayout
    private fun dp(v:Int)=px15(v)
    private fun label(s:String,on:Boolean=false)=TextView(this).apply{
        text=s;textSize=16f*skin.size/100f;setTextColor(if(on)skin.accent else skin.ink)
        gravity=Gravity.CENTER;minimumHeight=dp(52)
        background=CameraLayout21.face(this@IslandPhoneSettingsActivity,on,skin.corners,skin)
    }
    private fun add(s:String,action:()->Unit){val v=label(s)
        v.setOnClickListener{IslandPhone78.feedback(v);action()}
        body.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)})}
    private fun choice(title:String,values:List<String>,selected:String,onChosen:(String)->Unit){
        AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(values.toTypedArray(),values.indexOf(selected)){d,index->
            onChosen(values[index]);d.dismiss();render()
        }.setNegativeButton("Cancel",null).show()
    }
    override fun onCreate(state:Bundle?){super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners)
            setPadding(dp(12),dp(14),dp(12),dp(14))}
        scroll.addView(body);setContentView(scroll);render()
    }
    private fun render(){
        body.removeAllViews()
        body.addView(label("CALL ISLAND · ${IslandPhone78.shape(this).uppercase()}",true))
        add("Preview incoming call"){
            val frame=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
                setPadding(dp(12),dp(12),dp(12),dp(12))
                background=plate15(skin.page,skin.border,skin.corners)}
            frame.addView(label("◉  Incoming call · Saved contact",true))
            frame.addView(label("+256 700 000 000 · SIM 1"))
            val actions=LinearLayout(this)
            actions.addView(label("Answer",true),LinearLayout.LayoutParams(0,dp(60),1f))
            actions.addView(label("Decline"),LinearLayout.LayoutParams(0,dp(60),1f))
            frame.addView(actions)
            frame.addView(label("Silence                    Full screen"))
            frame.addView(label("${IslandPhone78.value(this,"size","STANDARD")} · " +
                "${IslandPhone78.value(this,"position","CENTRE")} · ${IslandPhone78.shape(this)}"))
            AlertDialog.Builder(this).setTitle("Call Island preview")
                .setView(frame).setPositiveButton("Done",null).show()
        }
        add("Size · ${IslandPhone78.value(this,"size","STANDARD")}"){
            choice("Call Island size",IslandPhone78.sizes,IslandPhone78.value(this,"size","STANDARD")){
                IslandPhone78.save(this,"size",it)
            }
        }
        add("Position · ${IslandPhone78.value(this,"position","CENTRE")}"){
            choice("Call Island position",IslandPhone78.positions,IslandPhone78.value(this,"position","CENTRE")){
                IslandPhone78.save(this,"position",it)
            }
        }
        add("Answer gesture · ${IslandPhone78.value(this,"answerGesture","TAP")}"){
            choice("Answer in Island",IslandPhone78.answerGestures,IslandPhone78.value(this,"answerGesture","TAP")){
                IslandPhone78.save(this,"answerGesture",it)
            }
        }
        add("Collapse after call · ${IslandPhone78.value(this,"collapseDelay","3")} s"){
            choice("Return to previous Island",IslandPhone78.delays.map(Int::toString),
                IslandPhone78.value(this,"collapseDelay","3")){IslandPhone78.save(this,"collapseDelay",it)}
        }
        for((id,title,default) in listOf(Triple("photo","Caller photo",true),Triple("privacy","Hide caller on lock screen",true),
            Triple("hideHistory","Hide numbers in call history",false),Triple("largeControls","Large in-call controls",false))){
            val on=IslandPhone78.boolean(this,id,default)
            add("$title · ${if(on)"ON" else "OFF"}"){
                IslandPhone78.set(this,id,!on);render()
            }
        }
        val hp=WorkflowSetup.prefs(this).getString("phone78.haptic","Light") ?:"Light"
        add("Call haptics · $hp"){
            choice("Call button feedback",Camera65Layout.haptics,hp){
                WorkflowSetup.prefs(this).edit().putString("phone78.haptic",it).apply()
            }
        }
        body.addView(label("CALL SCREENING · default allow",true))
        add("Call screening access"){
            if(android.os.Build.VERSION.SDK_INT>=29){
                val manager=getSystemService(ROLE_SERVICE) as android.app.role.RoleManager
                if(manager.isRoleAvailable(android.app.role.RoleManager.ROLE_CALL_SCREENING) &&
                    !manager.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING))
                    startActivity(manager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_CALL_SCREENING))
                else android.widget.Toast.makeText(this,"Screening role already active or unavailable",
                    android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        for((id,title) in listOf("blockFailed" to "Block failed network verification",
            "silenceUnknown" to "Silence unknown numbers")){
            val on=IslandPhone67.screening(this,id)
            add("$title · ${if(on)"ON" else "OFF"}"){
                IslandPhone67.screening(this,id,!on);render()
            }
        }
        body.addView(label("GROUP SCREENING · optional",true))
        for(group in IslandPhone67.groups){val on=IslandPhone67.screening(this,"block.group.$group")
            add("Block $group group · ${if(on)"ON" else "OFF"}"){
                IslandPhone67.screening(this,"block.group.$group",!on);render()
            }
        }
        add("Reset call controls"){
            AlertDialog.Builder(this).setTitle("Reset phone choices?")
                .setMessage("Phone Island settings will return to their defaults. Camera settings stay as they are.")
                .setNegativeButton("Keep",null)
                .setPositiveButton("Reset"){_,_->IslandPhone78.resetPhone(this);render()}.show()
        }
    }
}
