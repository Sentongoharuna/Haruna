package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Size
import android.widget.TextView
import androidx.camera.video.Quality
import androidx.camera.view.PreviewView

internal fun checkFootageMath() {
    val defaults=ClarityStyle()
    check(defaults.uhd)
    check(FinderPlan().target(false)==Size(1920,1080))
    check(FinderPlan(1440).target(false)==Size(2560,1440))
    check(FinderPlan(1440).target(true)==Size(1920,1440))
    check(FinderPlan(0).target(false)==null)
    check(FinderPlan().scale()==PreviewView.ScaleType.FILL_CENTER)
    check(FinderPlan(1080,true).scale()==PreviewView.ScaleType.FIT_CENTER)
    check(FinderPlan().scale(true)==PreviewView.ScaleType.FIT_CENTER)
    check(Footage.masterRate(16_000_000,Quality.FHD,30,defaults,false)==31_200_000)
    check(Footage.masterRate(32_000_000,Quality.UHD,30,defaults,false)==81_600_000)
    check(Footage.masterRate(32_000_000,Quality.UHD,60,defaults,false)==115_200_000)
    check(Footage.masterRate(32_000_000,Quality.UHD,60,defaults,true)==32_000_000)
    check(Footage.masterRate(12_000_000,Quality.FHD,30,defaults.copy(richer=false),false)==12_000_000)
    check(Footage.masterRate(0,Quality.UHD,30,defaults,false)==0)
}

internal fun checkFootageMenu(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)) {
    inStudio {
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold){
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use {it.readBytes()}
            SystemClock.sleep(500)
        }
        val p=DevelopUgandaCameraPage.MAIN
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        fun step(message:String){ android.util.Log.i("DU_Screen","Recording options fold=$fold: $message") }
        fun pressReady(id:String){
            waitFor("Enabled "+id){find(id)?.let{it.isEnabled && it.isShown}==true}
            ui { check(requireNotNull(find(id)).performClick()) }
        }
        fun dismissReady(id:String){
            ui{check(requireNotNull(find(id)).rootView.findViewById<android.widget.Button>(android.R.id.button2).performClick())}
            waitFor("Closed "+id){find(id)?.isShown!=true}
        }
        fun pic(n:String) {
            // The live feed keeps updating. Wait for the specific view to have a
            // visible layout, independent of other messages on the UI queue.
            val target=if(n.endsWith("Signal")) "resolution_summary" else "footage_status"
            step("Layout $n")
            waitFor("Visible $n"){ find(target)?.let { it.isShown && it.width>0 && it.height>0 }==true }
            SystemClock.sleep(450)
            saveWorkflowScreenshot(test,app,"Video"+n)
            step("Saved $n")
        }
        try {
            pressReady("home_movie_quality")
            val original=FinderPlan.read(app,p)
            val originalStyle=Clarity.cameraStyle(app,p)
            pressReady("footage_1440");pressReady("footage_full");pressReady("footage_fast")
            check(FinderPlan.read(app,p)==FinderPlan(1440,!original.full))
            check(Clarity.cameraStyle(app,p).motionRate!=originalStyle.motionRate)
            pic(if(fold)"PanelFold" else "PanelPhone")
            pressReady("footage_rich")
            check(ui {find("footage_boost")==null})
            step("Restoring camera-specific settings")
            pressReady("footage_restore")
            check(FinderPlan.read(app,p)==original && Clarity.cameraStyle(app,p)==originalStyle)
            dismissReady("footage_status")
            if(fold) {
                for(profile in DevelopUgandaModeProfiles.all().drop(1)) {
                    pressReady("home_mode_"+profile.page.name)
                    pressReady("home_movie_quality");pressReady("footage_0")
                    check(FinderPlan.read(app,profile.page).lines==0 && FinderPlan.read(app,p)==original)
                    pressReady("footage_restore");dismissReady("footage_status")
                }
            }
        } finally { finish(a) }
        var camera:android.app.Activity?=null
        try {
            val profile=if(fold)DevelopUgandaModeProfiles.live else DevelopUgandaModeProfiles.main
            step("Starting camera")
            camera=start(profile.destination){putExtra(RecordingResolution.OPEN,true)}
            step("Waiting for preview and encoder")
            waitFor("Preview and encoder readout") {
                val label=(find("resolution_summary") as? TextView)?.text?.toString().orEmpty()
                label.contains("Preview") && label.contains("×") && !label.contains("Preview Unknown")
            }
            pic(if(fold)"LiveSignal" else "MainSignal")
            pressReady("resolution_footage")
            val info=ui {(find("footage_status") as TextView).text.toString()}
            check(info.contains("Video") && info.contains("Preview") && info.contains("Encoder target"))
            pic(if(fold)"LiveQuality" else "MainQuality")
            dismissReady("footage_status");dismissReady("resolution_summary")
        } finally {finish(camera)}
    }
}
