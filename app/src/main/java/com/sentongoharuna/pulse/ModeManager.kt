package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics as C
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import java.util.concurrent.Executors

/** Camera identity stays with the five existing activities. Shooting mode is a separate axis. */
internal object ModeManager {
    const val MODE="du_shoot4"
    const val PAGE="du_face4"
    const val LENS="du_lens4"
    private val switching=java.util.WeakHashMap<Activity,Boolean>()
    private val worker=Executors.newSingleThreadExecutor()
    fun explicit(c:Context)=ShootMode.named((c as? Activity)?.intent?.getStringExtra(MODE))
    fun suffix(c:Context)=explicit(c)?.takeIf{it.pro}?.let {"."+it.name} ?: ""
    fun identity(a:Activity,fallback:DevelopUgandaCameraPage):DevelopUgandaCameraPage {
        val name=a.intent.getStringExtra(PAGE) ?:a.intent.getStringExtra(PhotoLab.EXTRA)
        return DevelopUgandaCameraPage.entries.firstOrNull {it.name==name} ?:fallback
    }
    fun current(a:Activity,still:Boolean):ShootMode{
        val mode=explicit(a)
        return mode?.takeIf {it.still==still} ?:if(still)ShootMode.PHOTO else ShootMode.VIDEO
    }
    fun intent(c:Context,p:DevelopUgandaCameraPage,m:ShootMode,lens:String?=null):Intent{
        val dest=when{
            m.motion->MotionActivity::class.java
            p==DevelopUgandaCameraPage.LIVE && m.still->DevelopUgandaAllProCameraActivity::class.java
            else->DevelopUgandaModeProfiles.forPage(p).destination
        }
        return Intent(c,dest).putExtra(MODE,m.name).putExtra(PAGE,p.name).putExtra(LENS,lens).also {
            if(m.still)it.putExtra(PhotoLab.EXTRA,p.name)
            else if(!m.motion)it.putExtra(Footage.VIDEO,true)
        }
    }
    private fun allowed(c:Context,p:DevelopUgandaCameraPage,m:ShootMode)=WorkflowSetup.prefs(c).getBoolean("strip4.$p.$m",true)
    fun modes(a:Activity,p:DevelopUgandaCameraPage,id:String?,active:ShootMode):List<ShootMode>{
        val inv=CameraDeviceProbe.latest
        val lens=id?.let{inv?.lens(it)}
        return ShootMode.entries.filter { m ->
            m==active || (allowed(a,p,m) && when{
                lens!=null ->MotionFormats.available(lens,m)
                inv!=null ->inv.lenses.any {MotionFormats.available(it,m)}
                else -> !m.motion
            })
        }
    }
    fun accepted(a:Activity,p:DevelopUgandaCameraPage,m:ShootMode){
        WorkflowSetup.prefs(a).edit().putString("last4.$p",m.name).apply()
    }
    // Applies only to generic camera launches. Dedicated widgets and shortcuts keep their own modes.
    fun startup(a:Activity,destination:Class<out Activity>):Intent?{
        val page=DevelopUgandaModeProfiles.all().firstOrNull{it.destination==destination}?.page ?:return null
        val prefs=WorkflowSetup.prefs(a)
        if(!prefs.getBoolean("resume4.$page",false))return null
        val mode=ShootMode.named(prefs.getString("last4.$page",null)) ?:return null
        if(!allowed(a,page,mode))return null
        val inv=CameraDeviceProbe.latest
        if(inv!=null && inv.lenses.none{MotionFormats.available(it,mode)})return null
        return intent(a,page,mode)
    }
    fun switch(a:Activity,p:DevelopUgandaCameraPage,m:ShootMode,lens:String?,busy:()->Boolean,release:()->Unit){
        if(busy() || a.isFinishing || a.isDestroyed){
            Toast.makeText(a,"Finish this take before changing modes",Toast.LENGTH_SHORT).show()
            return
        }
        if(switching.put(a,true)==true)return
        val next=intent(a,p,m,lens)
        release()
        Handler(Looper.getMainLooper()).postDelayed({
            switching.remove(a)
            if(a.isFinishing || a.isDestroyed || busy())return@postDelayed
            runCatching {a.startActivity(next);a.finish()}
                .onFailure {Toast.makeText(a.applicationContext,"Unable to open "+m.title,Toast.LENGTH_LONG).show()}
        },550)
    }
    fun table(a:Activity,p:DevelopUgandaCameraPage){
        // Reserve the scrolling area before asynchronous lens and encoder enumeration.
        val root=WorkflowSetup.column(a).apply{
            minimumHeight=(a.resources.displayMetrics.heightPixels*.76f).toInt()
        }
        val head=WorkflowSetup.title(a,"Checking the camera report…")
        root.addView(head)
        val launch=WorkflowSetup.prefs(a)
        WorkflowSetup.toggle(a,root,"Remember last mode for this camera","m4_resume",
            {launch.getBoolean("resume4.$p",false)}){launch.edit().putBoolean("resume4.$p",it).apply()}
        val entries=WorkflowSetup.column(a)
        root.addView(entries)
        val dlg=WorkflowSetup.sheet(a,DevelopUgandaModeProfiles.forPage(p).shortName+"   /   Shooting modes",root)
        val prefs=WorkflowSetup.prefs(a)
        if(a.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            head.text="Allow camera access to check supported modes."
            entries.addView(WorkflowSetup.button(a,"Open camera report","m4_permission"){a.startActivity(Intent(a,CameraReportActivity::class.java))})
            return
        }
        PhotoControls.probe(a){inv->
            if(inv==null){head.text="Lens readings unavailable. Reopen the camera report.";return@probe}
            worker.execute {
                val rows=ShootMode.entries.associateWith {mode->
                    inv.lenses.mapNotNull { lens->
                        if(!MotionFormats.available(lens,mode))return@mapNotNull null
                        val title="ID "+lens.id
                        when {
                            mode.motion ->runCatching {MotionFormats.choices(lens,mode==ShootMode.SLOW).firstOrNull()}.getOrNull()?.let{
                                title+"  "+it.size+if(mode==ShootMode.SLOW)"  "+it.rate.upper+" fps" else ""
                            }
                            mode==ShootMode.EXPERT_PHOTO && lens.rawCandidate ->"$title · RAW candidate"
                            mode==ShootMode.EXPERT_VIDEO && VideoEngine.canHdr(lens) ->"$title · HLG candidate"
                            else->title
                        }
                    }
                }
                a.runOnUiThread {
                    if(!dlg.isShowing)return@runOnUiThread
                    fun draw(){
                        head.text="Tap a mode to open it. Switches set which modes appear on the dial. Each lens checks its own formats again when it opens."
                        entries.removeAllViews()
                        for((m,lenses) in rows){
                            val enabled=lenses.isNotEmpty()
                            val show=allowed(a,p,m)
                            val state=if(!enabled)"Hidden · unavailable" else if(show)"Enabled" else "Hidden from dial"
                            val button=WorkflowSetup.button(a,m.title+"   /   "+state,"m4_open_"+m.name){
                                dlg.dismiss()
                                a.startActivity(intent(a,p,m))
                            }
                            button.isEnabled=enabled
                            entries.addView(button)
                            if(enabled){
                                entries.addView(WorkflowSetup.title(a,lenses.joinToString("   /   ")))
                                WorkflowSetup.toggle(a,entries,"Show "+m.title,"m4_show_"+m.name,{show}){on->
                                    prefs.edit().putBoolean("strip4.$p.$m",on).apply();draw()
                                }
                            }
                        }
                        entries.addView(WorkflowSetup.button(a,"Restore supported modes","m4_reset"){
                            val edit=prefs.edit()
                            ShootMode.entries.forEach {edit.remove("strip4.$p.$it")}
                            edit.apply();draw()
                        })
                    }
                    draw()
                }
            }
        }
    }
}
