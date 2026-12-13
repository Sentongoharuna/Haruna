package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.widget.LinearLayout
import androidx.camera.video.Quality

internal fun GuideChecks.inStudio(body:()->Unit) {
    val backup="studio-instrumentation-"+java.util.UUID.randomUUID()
    WorkflowSetup.save(app,backup)
    try { isolated(body) } finally {
        check(WorkflowSetup.recall(app,backup))
        app.duSharedPreferences("du_saved_operator_setups",Context.MODE_PRIVATE).edit().remove(backup).commit()
    }
}
private fun GuideChecks.studioShot(key:String) {
    test.waitForIdleSync()
    SystemClock.sleep(375)
    saveWorkflowScreenshot(test,app,"StudioDesk"+key)
}
internal fun checkStudioOptions(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        val banks=DevelopUgandaModeProfiles.all().map { CameraSwitches(app,it.page) }
        check(banks.size==5)
        fun snapshot(bank:CameraSwitches)=bank.groups.flatMap { g->g.options.map { it.read() } }
        for(bank in banks) {
            val original=banks.map(::snapshot)
            check(original.all { it.size==53 })
            bank.groups.forEachIndexed { i,group ->
                group.options.forEachIndexed { j,option ->
                    val start=option.read()
                    option.write(!start)
                    val loaded=CameraSwitches(app,bank.page).groups[i].options[j]
                    check(loaded.read()!=start) { "Did not save ${bank.page} ${group.key} ${option.id}" }
                    loaded.write(start)
                    check(option.read()==start)
                }
                group.options.first().write(!group.options.first().read())
            }
            for((index,b) in banks.withIndex()) {
                val diff=snapshot(b).zip(original[index]).count { it.first!=it.second }
                check(diff==(if(b.page==bank.page) 6 else 0)) { "Cross-camera write on ${b.page}" }
            }
        }
    }
}
internal fun checkStudioDashboard(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)) {
    inStudio {
        val name=if(fold) "Fold" else "Phone"
        size(if(fold) "1384x1536" else "1080x1920")
        if(fold) {
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use { it.readBytes() }
            SystemClock.sleep(500)
        }
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            waitFor("Home dial") { (find("studio_optics")?.width ?: 0)>0 }
            ui {
                val panes=find("studio_home_panes") as LinearLayout
                check((panes.orientation==LinearLayout.HORIZONTAL)==fold)
                check(panes.getChildAt(0).width>0 && panes.getChildAt(1).width>0)
                if(fold) check(panes.getChildAt(0).right<=panes.getChildAt(1).left)
            }
            if (!fold) ui {
                val grid=requireNotNull(find("studio_phone_stages") as? StudioTileGrid)
                check(grid.childCount==8)
                for(i in 0 until grid.childCount) {
                    val cell=grid.getChildAt(i)
                    val rect=android.graphics.Rect()
                    check(cell.getLocalVisibleRect(rect) && rect.width()==cell.width && cell.width>0)
                }
            }
            studioShot("Home"+name)
            val main=DevelopUgandaCameraPage.MAIN
            for(group in CameraSwitches(app,main).groups) {
                val flag=group.options.first()
                val original=flag.read()
                click("desk_switch_"+group.key)
                check(flag.read()!=original)
                ui { check(requireNotNull(find("desk_switch_"+group.key)).createAccessibilityNodeInfo().isChecked==flag.read()) }
                click("desk_switch_"+group.key)
                check(flag.read()==original)
            }
            if(fold) {
                for(page in DevelopUgandaCameraPage.values().drop(1)) {
                    click("home_mode_"+page.name)
                    ui {
                        val status=requireNotNull(find("f12_home_status_footer") as? android.widget.TextView)
                        check(status.text.startsWith(DevelopUgandaModeProfiles.forPage(page).shortName+" · ")) {
                            "Stale field status after switching to $page: "+status.text
                        }
                    }
                    click("desk_switch_composition")
                    check(CompositionGuides.cameraStyle(app,page).enabled && !CompositionGuides.cameraStyle(app,main).enabled)
                    studioShot(page.name)
                }
                click("home_mode_MAIN")
            }
            click("desk_settings")
            click("desk_clarity_texture")
            check(Clarity.cameraStyle(app,main).texture)
            studioShot("Settings"+name)
            click("desk_tab_frame_check")
            click("desk_frame_check_hist")
            check(!FrameCheck.cameraStyle(app,main).histogram)
            close("desk_tab_frame_check")
            click("home_shot_path")
            click("path_tab_composition")
            click("path_switch_1")
            click("path_switch_2")
            check(CompositionGuides.cameraStyle(app,main).enabled)
            check(WorkflowSetup.prefs(app).getBoolean("path.MAIN.composition.launch",false))
            studioShot("Path"+name)
            click("path_open_4")
            waitFor("Review picker") { find("review_source_search")!=null }
            close("review_source_search")
            close("path_tab_composition")
            click("workspace_workflow_map")
            waitFor("Stage diagram") { (find("studio_path_network")?.width ?: 0)>0 }
            studioShot("Map"+name)
            close("map_search")
        } finally { finish(a) }
    }
}
internal fun checkStudioDirectory(test:Instrumentation,app:Context)=with(GuideChecks(test,app)) {
    inStudio {
        size("1080x1920")
        val a=start(DevelopUgandaGeneralHubActivity::class.java)
        try {
            click("desk_tools")
            for((name,ids) in linkedMapOf("Scene" to listOf(1,2,3,10),"Tracking" to listOf(4,5,6,7),"Capture" to listOf(8,9,11,12))) {
                click("directory_"+name)
                for(n in ids) {
                    val key=StudioToolActions.key(n)
                    val prefs=WorkflowSetup.prefs(app)
                    val before=prefs.getBoolean(key,false)
                    click(key)
                    check(prefs.getBoolean(key,false)!=before)
                    if(n%2==0) click(key)
                    ui { check(requireNotNull(find("directory_open_$n")).hasOnClickListeners()) }
                }
                studioShot("Tools"+name)
            }
            click("directory_edit_11")
            waitFor("Iris shortcut settings") { find("tools.defaults.11")!=null }
            click("tools.defaults.11")
            check(!WorkflowSetup.prefs(app).getBoolean(StudioToolActions.key(11),false))
            close("tools.defaults.11")
            close("directory_Capture")
        } finally { finish(a) }
        // Exercise the actual camera menu path in both states. This tests the request
        // for head-focus assistance, independent of whether a face is in view.
        val key=StudioToolActions.key(7)
        for(direct in listOf(false,true)) {
            WorkflowSetup.prefs(app).edit().putBoolean(key,direct).apply()
            val camera=start(DevelopUgandaAllProCameraActivity::class.java) {
                putExtra("du_open_tool_number",7)
            } as DevelopUgandaCameraActivity
            try {
                if(direct) {
                    waitFor("Head focus quick action") { camera.headFocusStatus()!="OFF" }
                    ui { check(find("numbered_tool_back")?.isShown!=true) }
                } else {
                    waitFor("Head focus controls") { find("numbered_tool_back")?.isShown==true }
                    ui { check(camera.headFocusStatus()=="OFF") }
                }
            } finally { finish(camera) }
        }
    }
}

internal fun checkNewDetailMath() {
    val test=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888)
    test.eraseColor(Color.rgb(90,90,90))
    for(y in 0 until 32) for(x in 16 until 32) test.setPixel(x,y,Color.WHITE)
    test.setPixel(6,6,Color.rgb(132,132,132))
    val s=ClarityStyle(zoom=1,texture=true,balance=-10,peaking=true,zebra=true,motionRate=true)
    val a=ClarityImage.sample(test,s)
    val b=ClarityImage.sample(test,s.copy(peaking=false,zebra=false))
    check(ClarityStyle.decode(s.encode())==s && a.adjusted.sameAs(b.adjusted))
    val mask=requireNotNull(a.monitor)
    check(Color.alpha(mask.getPixel(15,10))>0 && Color.alpha(mask.getPixel(22,10))>0 && b.monitor==null)
    val hot=Color.red(a.adjusted.getPixel(6,6))
    check(hot<132 && Color.red(ClarityImage.sample(test,s.copy(noiseGuard=false)).adjusted.getPixel(6,6))>132)
    check(ClarityImage.sample(test,s.copy(enabled=false)).adjusted.sameAs(test))
    check(ClarityImage.target(10_000_000,Quality.FHD,60,s)==44_200_000)
    check(ClarityImage.target(10_000_000,Quality.FHD,60,s,true)==10_000_000)
    check(ClarityImage.target(10_000_000,Quality.FHD,30,s)==26_400_000)
}
