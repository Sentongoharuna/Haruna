package com.sentongoharuna.pulse

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup

/** Exercise the installed launcher, not an explicit launch of a camera class. */
internal fun GuideChecks.cameraEntryChecks(suffix: String) {
    val monitor = test.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name, null, false)
    val local = IslandOptions(WorkflowSetup.prefs(app), DevelopUgandaCameraPage.MAIN)
    try {
        DevelopUgandaModeProfiles.rememberSelected(app, DevelopUgandaCameraPage.STATUS)
        val launcher = requireNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName))
        check(launcher.hasCategory(Intent.CATEGORY_LAUNCHER))
        app.startActivity(launcher.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        val main = requireNotNull(test.waitForMonitorWithTimeout(monitor, 14000)) { "Launcher did not open Main" }
        val root = main.window.decorView
        fun tabs() = root.findViewWithTag<ViewGroup>("fivemods_8_icon_strip")?.getChildAt(1) as? ViewGroup
        fun verifyColour(expected: Int) {
            val row = requireNotNull(tabs())
            check(row.childCount == 7 && row.getChildAt(6).tag=="camera_tab_CINEMATIC" && row.getChildAt(0).isSelected)
            check(row.background==null){"Camera row was painted"}
            val outer=row.parent as ViewGroup
            check(outer.getChildAt(0).visibility==View.GONE)
            check((outer.background as? android.graphics.drawable.ColorDrawable)?.color==Color.TRANSPARENT || outer.background==null)
            for (i in 0 until row.childCount) {
                val key = row.getChildAt(i)
                val bounds = android.graphics.Rect()
                check(key.getLocalVisibleRect(bounds) && bounds.width() >= key.width - 1 && bounds.height() >= key.height - 1)
                check(key.background == null && key.elevation == 0f)
                check(key.isSelected == (i == 0))
                val bitmap = Bitmap.createBitmap(key.width, key.height, Bitmap.Config.ARGB_8888)
                try {
                    key.draw(Canvas(bitmap))
                    var coloured = 0
                    for (y in 0 until key.height * 2 / 3) for (x in 0 until key.width) {
                        val pixel = bitmap.getPixel(x,y)
                        if (pixel == expected) coloured++
                    }
                    check(coloured > 10) { "Island tint missing on ${key.contentDescription}" }
                } finally { bitmap.recycle() }
            }
        }
        try {
            waitFor("main viewfinder and Workflow") {
                main.hasWindowFocus() && tabs()?.isShown == true && (root.findViewWithTag<View>("camera_open_workflow")?.width ?: 0) > 0
            }
            android.os.SystemClock.sleep(1100L)
            ui { verifyColour(Color.WHITE) }
            screen("Camera24Main$suffix")
            ui { local.advance("colour", IslandOptions.colours.size) }
            waitFor("live Island colour") { CameraPreviewStyle.accent(main) == local.accent }
            android.os.SystemClock.sleep(1100L)
            ui { verifyColour(Color.WHITE) }
            screen("Camera24Tint$suffix")
            ui { local.restore() }
            val cineMonitor=test.addMonitor(Cinema94::class.java.name,null,false)
            try {
                click("camera_tab_CINEMATIC")
                val cine=requireNotNull(test.waitForMonitorWithTimeout(cineMonitor,14000)) as Cinema94
                try {
                    val scene=cine.window.decorView
                    waitFor("Cinematic overlay covering the viewfinder") {
                        val deck=scene.findViewWithTag<View>("cine94.deck")
                        val viewport=cine.findViewById<View>(android.R.id.content)
                        cine.hasWindowFocus() && deck!=null && deck.width==viewport.width && deck.height==viewport.height &&
                            scene.findViewWithTag<View>("cine94.overlay")?.isShown==true &&
                            scene.findViewWithTag<View>("cine94.record")?.isShown==true
                    }
                }finally{ui{cine.finish()}}
                waitFor("Return from Cinematic"){main.hasWindowFocus() && tabs()?.isShown==true}
            }finally{test.removeMonitor(cineMonitor)}
            val hub = test.addMonitor(DevelopUgandaGeneralHubActivity::class.java.name, null, false)
            try {
                click("camera_open_workflow")
                val workflow = requireNotNull(test.waitForMonitorWithTimeout(hub, 14000))
                try {
                    waitFor("Workflow page") { workflow.hasWindowFocus() && find("home_mode_MAIN") != null }
                    check(workflow.intent.action == DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW)
                    check(DevelopUgandaModeProfiles.selected(app).page == DevelopUgandaCameraPage.MAIN)
                    waitFor("Compact workflow controls"){ find("wf59_open")?.isShown==true && find("wf59_more")?.isShown==true }
                    check(find("studio_home_card")?.isShown==false)
                    screen("Camera24Workflow$suffix")
                    click("wf59_more")
                    waitFor("Original tools"){find("home_mode_MAIN")?.isShown==true}
                    screen("Pro59Tools$suffix")
                    click("wf59_more")
                    waitFor("Collapsed tools"){find("studio_home_card")?.isShown==false}
                    for(i in 1..5){
                        val name=ProductionPath56.stages[i]
                        val target="stage_setting_"+name+"_readings"
                        click("wf59_more"+i)
                        waitFor(name+" options"){
                            val item=find(target)
                            item?.isShown==true && item.width>0 && item.height>0
                        }
                        if(i==1)screen("Pro59Options$suffix")
                        click("wf59_more"+i)
                        ui{check(find(target)?.isShown==false)}
                    }
                    test.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                    waitFor("return to the original camera") { main.hasWindowFocus() && tabs()?.isShown == true }
                } finally { finish(workflow) }
            } finally { test.removeMonitor(hub) }
            // Open the new page through the installed viewfinder on each display.
            waitFor("Island ready for inbox") { find("is17_pill")?.isShown==true && main.hasWindowFocus() }
            val level=CameraLayout21.level(main)
            val live=ui { requireNotNull(find("is17_layer") as? LiveIsland) }
            try {
                ui { CameraLayout21.choose(main,0);live.desk.show() }
                waitFor("Beginner inbox shortcut") {find("live21_inbox25")?.isShown==true}
            } finally { ui { live.desk.close();CameraLayout21.choose(main,level) } }
            ui { check(requireNotNull(find("is17_pill")).performLongClick()) }
            waitFor("Inbox shortcut") {find("is17_key_inbox25")?.isShown==true}
            screen("Island25Panel$suffix")
            ui{check(requireNotNull(find("is17_key_centre26")).performClick())}
            centre26Checks(suffix)
            waitFor("Back in Main after centre"){main.hasWindowFocus() && find("is17_pill")?.isShown==true}
            ui{check(requireNotNull(find("is17_pill")).performLongClick())}
            waitFor("Reopen island after centre"){find("is17_key_inbox25")?.isShown==true}
            val monitor25=test.addMonitor(IslandInboxActivity::class.java.name,null,false)
            try {
                click("is17_key_inbox25")
                val inbox=requireNotNull(test.waitForMonitorWithTimeout(monitor25,14000))
                try { checkInbox25(suffix,inbox) } finally { finish(inbox) }
            } finally { test.removeMonitor(monitor25) }
        } finally { finish(main) }
    } finally {
        test.removeMonitor(monitor)
        local.restore()
        DevelopUgandaModeProfiles.rememberSelected(app, DevelopUgandaCameraPage.MAIN)
    }
}

internal fun checkEntryOnDisplay(test: android.app.Instrumentation, app: android.content.Context, fold: Boolean) =
    with(GuideChecks(test, app)) {
        isolated {
            val suffix = if (fold) "Fold" else "Phone"
            size(if (fold) "1800x1920" else "1080x1920")
            cameraEntryChecks(suffix)
            for (profile in DevelopUgandaModeProfiles.all().drop(1)) {
                val camera = start(profile.destination) {
                    putExtra(ModeManager.PAGE, profile.page.name)
                    putExtra(ModeManager.MODE, ShootMode.VIDEO.name)
                }
                try {
                    val root = camera.window.decorView
                    waitFor("Workflow on " + profile.page) {
                        if (profile.page == DevelopUgandaCameraPage.INTERVIEW) {
                            // Dismiss the notice without granting consent.
                            for (w in android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                                val msg = w.findViewById<android.widget.TextView>(android.R.id.message)
                                if (msg?.text?.startsWith("Tell the subject that they are being recorded") == true) {
                                    val close = w.findViewById<android.widget.Button>(android.R.id.button2)
                                    if (close?.isShown == true && close.text.toString().equals("Close",true)) close.performClick()
                                    return@waitFor false
                                }
                            }
                        }
                        camera.hasWindowFocus() && root.findViewWithTag<View>("camera_open_workflow")?.isShown == true &&
                            root.findViewWithTag<View>("camera_tab_"+profile.page.name)?.isSelected == true
                    }
                    android.os.SystemClock.sleep(1100L)
                    saveWorkflowScreenshot(test,app,"Island17"+profile.page.name+suffix)
                } finally { finish(camera) }
            }
        }
    }

/** Only exercised in the disposable, empty CI emulator. No real app data is used. */
private fun GuideChecks.checkInbox25(suffix:String,inbox:android.app.Activity) {
    check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("sdk",true) ||
        android.os.Build.HARDWARE in setOf("ranchu","goldfish")) { "Emulator-only notification test" }
    val component=android.content.ComponentName(app,IslandNotificationService::class.java).flattenToString()
    fun fixture(command:String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
            test.uiAutomation.executeShellCommand("cmd notification "+command)
        ).bufferedReader().use { it.readText() }
    }
    val prefs=IslandAlerts.prefs(app)
    check(!IslandAlerts.on(app,"listen") && !IslandAlerts.on(app,"details") && !IslandAlerts.on(app,"spoken"))
    check(!IslandAlerts.safe("Verification","123456"))
    check(IslandAlerts.safe("Studio","Ready"))
    click("in25_setup")
    click("in25_listen")
    try {
        fixture("allow_listener $component")
        waitFor("Android listener connected") { IslandAlerts.granted(app) && IslandAlerts.service!=null }
        fixture("post -t Studio island25 Ready")
        val source="com.android.shell"
        fun sample()=IslandAlerts.visible(app).filter{it.pkg==source}
        waitFor("Android sample notification") { sample().isNotEmpty() }
        ui { check(sample().all{it.title.isEmpty() && it.text.isEmpty()}) }
        click("in25_tab0")
        click("in25_app_"+source)
        waitFor("Private body hidden") {find("in25_preview_"+source)?.isShown==true}
        screen("Island25Inbox$suffix")
        check(ui{find("in25_snooze26_0")!=null})
        click("in25_tab1")
        waitFor("App list") {find("in25_search")?.isShown==true}
        screen("Island25Apps$suffix")
        val star="in25_pin26_"+source
        ui{(find("in25_search") as android.widget.EditText).setText(source)}
        waitFor("App star"){find(star)!=null}
        click(star)
        check(ui{find(star)?.isSelected==true})
        click(star)
        ui{(find("in25_search") as android.widget.EditText).setText("")}
        click("in25_tab2")
        screen("Island25Display$suffix")
        click("in25_tab3")
        screen("Island25Access$suffix")
        click("in25_details")
        waitFor("Opt-in text") { sample().any{it.title=="Studio" || it.text=="Ready"} }
        click("in25_tab0")
        click("in25_summary26")
        check(ui{find("in25_summary26")?.isSelected==true})
        click("in25_tab3")
        click("in25_spoken")
        click("in25_details")
        ui {
            check(!IslandAlerts.on(app,"spoken"))
            check(sample().all{it.title.isBlank() && it.text.isBlank()})
            IslandAlerts.set(app,"app."+source,false)
            check(sample().isEmpty())
            IslandAlerts.set(app,"app."+source,true)
        }
        waitFor("Source restored") {sample().isNotEmpty()}
        click("in25_paused")
        ui {check(IslandAlerts.visible(app).isEmpty())}
        click("in25_paused")
        waitFor("Inbox resumed") {sample().isNotEmpty()}
        checkFloating25(suffix,inbox,source)
    } finally {
        ui {prefs.edit().clear().commit();IslandAlerts.reload(app)}
        fixture("disallow_listener $component")
        waitFor("Access revoked") {!IslandAlerts.granted(app) && IslandAlerts.visible(app).isEmpty()}
    }
}

private fun GuideChecks.checkFloating25(suffix:String,inbox:android.app.Activity,source:String) {
    val granted=android.provider.Settings.canDrawOverlays(app)
    val intent=Intent(app,CameraIslandService::class.java)
    fun runCommand(command:String){
        android.os.ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(command)).use{it.readBytes()}
    }
    try{
        if(!granted)runCommand("appops set "+app.packageName+" SYSTEM_ALERT_WINDOW allow")
        waitFor("Emulator display grant"){android.provider.Settings.canDrawOverlays(app) && inbox.hasWindowFocus()}
        ui {inbox.startForegroundService(intent)}
        waitFor("Floating Island"){CameraIslandService.visible && find("float15_header")?.isShown==true}
        runCommand("input keyevent KEYCODE_HOME")
        waitFor("Floating on the Android home screen"){!inbox.hasWindowFocus() && find("float15_header")?.isShown==true}
        android.os.SystemClock.sleep(900)
        click("float15_header")
        waitFor("Expanded notification group"){find("float15_alert_"+source)?.isShown==true}
        click("float15_alert_"+source)
        waitFor("Floating read and hide"){find("float15_read")?.isShown==true && find("float15_hide")?.isShown==true}
        screen("Island25Floating$suffix")
        click("float15_silence")
        waitFor("Floating pause"){find("float15_alert_"+source)==null && IslandAlerts.visible(app).isEmpty()}
        click("float15_silence")
        waitFor("Floating resume"){find("float15_alert_"+source)?.isShown==true}
        val manager=app.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        manager.appTasks.first{it.taskInfo.taskId==inbox.taskId}.moveToFront()
        waitFor("Return to inbox"){inbox.hasWindowFocus()}
    }finally{
        app.stopService(intent)
        if(!granted)runCommand("appops set "+app.packageName+" SYSTEM_ALERT_WINDOW default")
    }
}

private fun GuideChecks.centre26Checks(suffix:String){
    check(Maths26.compute("250","5","%")=="12.5")
    check(Maths26.compute("33","3","÷")=="11")
    check(IslandText26.summary(listOf("Camera ready. Check camera. Camera steady. Studio ready. Preview clear.")).size==3)
    val src=Bitmap.createBitmap(30,20,Bitmap.Config.ARGB_8888)
    src.eraseColor(Color.RED)
    val trial=Frame26.assess(src,50)
    check(trial.bins[0][63]==600 && trial.bins[2][0]==600 && trial.score in 0..100)
    src.recycle();trial.processed.recycle()
    // Animated signals and live camera analysis intentionally keep the renderer active.
    // Check the actual target on the UI thread and let screen() await its committed frame.
    fun tapCentre(tag:String){
        waitFor(tag){find(tag)?.let{it.isShown && it.isEnabled && it.hasWindowFocus()}==true}
        ui{check(requireNotNull(find(tag)).performClick())}
    }
    fun stage(i:Int){
        waitFor("Island stage "+i){
            val t=find("hub26_title") as? android.widget.TextView
            t!=null && t.isShown && t.hasWindowFocus() && (if(i==0)find("hub26_less")==null else t.text.startsWith(IslandHub26.stages[i]))
        }
        screen("Centre26Stage"+i+suffix)
    }
    waitFor("Island control centre opens"){find("hub26_tab2")?.isShown==true}
    tapCentre("hub26_less");tapCentre("hub26_less")
    stage(0)
    for(i in 1..4){tapCentre("hub26_more");stage(i)}
    tapCentre("hub26_section1");tapCentre("hub26_section4")
    check(ui{find("hub26_open1")!=null && find("hub26_open4")!=null && find("hub26_open2")!=null})
    tapCentre("hub26_section1");tapCentre("hub26_section4")
    for(i in 1..7){
        tapCentre("hub26_tab"+i)
        waitFor("Centre page "+i){find("hub26_tab"+i)?.isSelected==true}
        if(i==2){
            waitFor("Real viewfinder sampled in Island"){
                (find("hub26_original") as? android.widget.ImageView)?.drawable!=null &&
                    (find("hub26_processed") as? android.widget.ImageView)?.drawable!=null
            }
            ui{check((find("hub26_dialDetail") as PictureDial23).adjust(60))}
            tapCentre("hub26_best");tapCentre("hub26_live")
            android.os.SystemClock.sleep(1200)
        }
        if(i==4)android.os.SystemClock.sleep(1800)
        if(i==7){
            tapCentre("hub26_direction")
            check(IslandAlerts.prefs(app).getBoolean("reverse26",false))
            tapCentre("hub26_direction")
            tapCentre("hub26_detect")
            check(!IslandAlerts.prefs(app).getBoolean("cent26.detect",true))
            tapCentre("hub26_detect")
        }
        if(i==2){
            waitFor("Original and processed after returning to live"){
                val original=(find("hub26_original") as? android.widget.ImageView)?.drawable
                val processed=(find("hub26_processed") as? android.widget.ImageView)?.drawable
                original!=null && processed!=null && original!==processed
            }
        }
        screen("Centre26Page"+i+suffix)
    }
    tapCentre("hub26_close")
    waitFor("Island centre closed"){find("hub26_title")==null}
}
