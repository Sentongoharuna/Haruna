package com.sentongoharuna.pulse

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import kotlin.math.roundToInt

/** Only an explicitly opened adjustment occupies space on the camera deck. */
internal class ViewfinderControls(
    private val camera: DevelopUgandaCameraActivity,
    private val page: DevelopUgandaCameraPage,
    private val moreSettings: () -> Unit,
) : LinearLayout(camera) {
    private data class Setting(val group: Int, val name: String, val label: String = name)
    private val theme = DevelopUgandaFivemods8Theme
    private val accent get() = DevelopUgandaModeProfiles.forPage(page).chromeAccentColor
    private val flyout = LinearLayout(camera).apply { orientation = VERTICAL; visibility = GONE }
    companion object {
        private fun settingsFor(page: DevelopUgandaCameraPage) = buildList {
            add(Setting(0,"Exposure compensation","EV")); add(Setting(0,"Shutter speed","Shutter"))
            add(Setting(0,"ISO / gain","ISO")); add(Setting(2,"White balance","WB"))
            add(Setting(1,"Focus and subject","Focus")); add(Setting(3,"Frame rate","FPS"))
            if(page==DevelopUgandaCameraPage.TIKTOK) add(Setting(3,"Flower colour","Look"))
            add(Setting(1,"Lens and focal length","Lens")); add(Setting(1,"Zoom"))
            add(Setting(5,"Movie audio","Audio")); add(Setting(3,"Focus peaking and zebras","Guides"))
            add(Setting(5,"Review last take","Review")); add(Setting(5,"Clear viewfinder","Clear view"))
            add(Setting(1,"Run focus pull A → B","Focus A→B")); add(Setting(5,"Run zoom A → B","Zoom A→B"))
        }
        fun actionNames(page: DevelopUgandaCameraPage): List<String> =
            if (page == DevelopUgandaCameraPage.MAIN || page == DevelopUgandaCameraPage.TIKTOK) settingsFor(page).map { it.name } else emptyList()
    }
    private val catalogue = settingsFor(page)
    private val preferences = camera.duSharedPreferences("camera_shortcuts",android.content.Context.MODE_PRIVATE)
    private val defaultNames = if(page==DevelopUgandaCameraPage.TIKTOK) listOf("Exposure compensation","Flower colour","Focus and subject","Frame rate")
        else listOf("Exposure compensation","Shutter speed","ISO / gain","White balance")
    private var pins = (preferences.getString(page.name,null)?.split('|') ?: defaultNames)
        .mapNotNull { name -> catalogue.firstOrNull { it.name == name } }.distinct().ifEmpty { catalogue.take(1) }
    private var cleanPanel: LinearLayout? = null
    private var cleanRecord: Button? = null
    private var cleanExposure: ExposureFeedbackRow? = null
    private var oldZ = 0f
    private var oldGearVisibility: Int? = null
    private val cleanBack = object : OnBackPressedCallback(false) { override fun handleOnBackPressed() = leaveClean() }
    private val quickButtons = linkedMapOf<Setting, Button>()
    private var selection: Setting? = null
    private var exposure: MainExposureScale? = null
    private var exposureTimer: CameraOptionTimeout? = null
    private var editorTimer: CameraOptionTimeout? = null
    private var protectEntry: Button? = null
    private var formatBadge: Button? = null
    private var apertureBadge: Button? = null
    private var zoomBadge: Button? = null
    private var zoomDialog: AlertDialog? = null
    private var aperturePicker: MainAperturePicker? = null
    private var apertureViewport: ScrollView? = null
    val showingAperture get() = aperturePicker != null
    private val apertureBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = hideExposure()
    }
    private val apertureUpdate = object : Runnable {
        override fun run() {
            if (apertureBadge == null && aperturePicker == null) return
            zoomBadge?.apply { val caption = camera.zoomCaption(); if (text != caption) text = caption }
            val state = camera.mainApertureState()
            apertureBadge?.apply {
                if (text != state.badge) text = state.badge
                contentDescription = "Aperture. " + state.detail
            }
            aperturePicker?.render(state)
            postDelayed(this, 200)
        }
    }
    private var exposureDeck: ScrollView? = null
    private var reopenNightOnTap = false
    val showingNight get() = exposureDeck?.tag == "tool02_night_viewport"
    val showingLightScope get() = exposureDeck?.tag == "tool03_scope_viewport"
    private var formatDialog: AlertDialog? = null
    private var protectionViewport: ScrollView? = null
    private var protection: HighlightProtect? = null
    private var protectionLens: String? = null
    val measuringHighlights get() = protection != null
    private val protectionBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = hideExposure()
    }
    private var lastLens: String? = null
    private var allDialog: AlertDialog? = null
    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = closeEditor()
    }
    private val liveUpdate = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            if ((allDialog != null || selection != null || cleanPanel != null) && camera.studioRefreshable() && windowVisibility == VISIBLE) {
                if (selection != null && lastLens != camera.irisLensKey()) render()
                refreshReadouts()
            }
            postDelayed(this, 500)
        }
    }

    init {
        tag = "viewfinder_controls"
        orientation = VERTICAL
        background = DevelopUgandaBroadcastPresentation.workflowPanel(DevelopUgandaFivemods8Theme.surfaceScrim(184))
        setPadding(dp(3), dp(2), dp(3), dp(2))
        addView(flyout, LayoutParams(-1, -2))
        visibility = GONE
        camera.onBackPressedDispatcher.addCallback(camera,cleanBack)
        camera.onBackPressedDispatcher.addCallback(camera, back)
        camera.onBackPressedDispatcher.addCallback(camera, protectionBack)
        camera.onBackPressedDispatcher.addCallback(camera, apertureBack)
    }

    private fun pinnedTools(): View {
        val row = LinearLayout(camera)
        quickButtons.clear()
        for (key in pins) {
            val chip = button(key.label) {
                allDialog?.dismiss()
                val dial = camera.viewfinderDials(key.group).firstOrNull { it.name == key.name }
                if (dial?.open != null) dial.open.invoke() else select(key)
            }.apply { tag = "quick_${key.name}" }
            row.addView(chip, spaced())
            quickButtons[key] = chip
        }
        refreshReadouts()
        return HorizontalScrollView(camera).apply { addView(row) }
    }

    private fun refreshReadouts() {
        val values=camera.studioReadings()
        for ((key,b) in quickButtons) {
            val value=values[key.name]
            val caption=if(value==null) key.label else "${key.label}\n$value"
            if(b.text.toString()!=caption) {
                b.text=caption; b.contentDescription=listOfNotNull(key.name,value).joinToString(", ")
            }
        }
        val recordLabel=camera.cleanLabel14()
        cleanRecord?.let { if(it.text!=recordLabel) it.text=recordLabel }
        cleanExposure?.let { row ->
            val readout = camera.cameraExposureStatus()
            row.visibility = if (camera.studioRecording() && (readout.warning || readout.lock in listOf("AE LOCKED", "ISO HELD","AE WAIT","HOLD SENT"))) VISIBLE else GONE
            if (row.visibility == VISIBLE) row.bind(readout.copy(detail = false))
        }
    }

    fun hideExposure() {
        reopenNightOnTap = false
        exposureDeck?.let { (it.parent as? FrameLayout)?.removeView(it) }
        exposureDeck = null
        exposureTimer?.stop(); exposureTimer=null
        zoomBadge?.let { (it.parent as? FrameLayout)?.removeView(it) }; zoomBadge=null
        removeCallbacks(apertureUpdate)
        apertureBadge?.let { (it.parent as? FrameLayout)?.removeView(it) }; apertureBadge = null
        apertureViewport?.let { (it.parent as? FrameLayout)?.removeView(it) }; apertureViewport = null
        aperturePicker = null
        apertureBack.isEnabled = false
        exposure?.let { (it.parent as? FrameLayout)?.removeView(it) }
        exposure = null
        protectEntry?.let { (it.parent as? FrameLayout)?.removeView(it) }
        protectEntry = null
        formatBadge?.let { (it.parent as? FrameLayout)?.removeView(it) }; formatBadge = null
        protectionViewport?.let { (it.parent as? FrameLayout)?.removeView(it) }
        protectionViewport = null
        protection = null
        protectionLens = null
        protectionBack.isEnabled = false
    }

    fun highlightFrame(bitmap: android.graphics.Bitmap, threshold: Int) {
        val panel = protection ?: return
        val lens = camera.irisLensKey()
        if (lens != null && protectionLens != null && lens != protectionLens) {
            hideExposure()
            return
        }
        if (protectionLens == null) protectionLens = lens
        panel.frame(bitmap, threshold)
    }

    private fun openZoom() {
        if (zoomDialog?.isShowing==true) return
        hideExposure()
        val column = LinearLayout(camera).apply { orientation = VERTICAL; setPadding(dp(16),dp(8),dp(16),dp(8)) }
        val value = label(camera.zoomDetail(),16f).apply { tag = "zoom_lens_reading" }
        column.addView(value)
        camera.mainVision101()?.let{v->
            column.addView(button("Optical zoom & light"){zoomDialog?.dismiss();v.desk.open()}.apply{tag="zoom12_open"})
            column.addView(button("Photo & Quick Controls"){zoomDialog?.dismiss();v.quick.open()}.apply{tag="quick14_open"})
            column.addView(button("Record & motion"){zoomDialog?.dismiss();v.engine.open()}.apply{tag="record13_open"})
        }
        val dial = camera.viewfinderDials(1).firstOrNull { it.name=="Zoom" }
        if (dial?.apply != null) {
            val row=LinearLayout(camera)
            dial.values.forEachIndexed { index, caption -> row.addView(button(caption) { dial.apply.invoke(index) }) }
            column.addView(HorizontalScrollView(camera).apply { addView(row) })
        }
        val action = button(if (camera.zoomBurstActive()) "Turn zoom burst off" else "Use zoom burst · JPEG photo") {
            camera.toggleZoomBurst(); zoomDialog?.dismiss()
        }.apply { tag="zoom_burst_toggle"; isEnabled=!camera.studioRecording() }
        column.addView(action)
        val update = object : Runnable { override fun run() {
            val text = camera.zoomDetail(); if (value.text != text) value.text = text
            value.postDelayed(this,200)
        } }
        val dialog = AlertDialog.Builder(camera).setTitle("Zoom").setView(column).setNegativeButton("Done",null).create()
        zoomDialog=dialog
        dialog.setOnDismissListener { value.removeCallbacks(update); zoomDialog=null }
        DevelopUgandaDialogStyler.show(dialog, page); CameraOptionTimeout.dialog(dialog); update.run()
    }

    private var numberedTools: CameraToolsMenu? = null
    fun recordedTools(group: Int): String? = numberedTools?.recordedTools(group)

    fun installCameraTools(rows: List<CameraToolRow>) {
        numberedTools?.close()
        numberedTools = CameraToolsMenu(camera, rows, ::exposureBounds, ::hideExposure)
        if (camera.intent.hasExtra("du_open_tool_number")) {
            val number = camera.intent.getIntExtra("du_open_tool_number",0)
            camera.intent.removeExtra("du_open_tool_number")
            post { leaveClean(); numberedTools?.requestTool(number) }
        }
    }
    fun openToolList() { leaveClean(); numberedTools?.reveal(true) }
    fun closeCameraTools() { numberedTools?.close() }

    private var settingsTimer: CameraOptionTimeout? = null
    private var settingsTucked = false

    private fun revealSettings() {
        if (page != DevelopUgandaCameraPage.MAIN || cleanPanel != null) return
        val settings = camera.window.decorView.findViewWithTag<View>("camera_mode_settings") ?: return
        if (settingsTucked && settings.visibility == INVISIBLE) settings.visibility = VISIBLE
        if (!settings.isShown) return
        settingsTucked = false
        settingsTimer?.stop()
        settingsTimer = CameraOptionTimeout.watch(settings, camera.window) {
            if (settings.isShown && cleanPanel == null) {
                settingsTucked = true
                settings.visibility = INVISIBLE
            }
        }
    }

    val busy63 get()=showingAperture || measuringHighlights || showingNight || showingLightScope ||
        cleanPanel!=null || numberedTools?.expanded==true || exposure!=null
    fun iris63():Boolean{
        val bounds=exposureBounds()?:return false
        if(bounds.width()<dp(100) || bounds.height()<dp(48))return false
        val root=camera.studioRoot()
        val z=maxOf(camera.studioPreview().z,root.findViewWithTag<View>("gi4_professional_record_tally")?.z?:0f)+dp(12)
        openAperture(bounds.left,bounds.right,bounds.top,bounds.bottom,bounds.centerY(),z)
        return true
    }
    fun onFocusTap(y: Float) {
        if (showingLightScope || exposureDeck?.tag == "tool04_history_viewport") return
        revealSettings()
        if (numberedTools?.expanded == true) return
        if(camera.mainVision101()?.quick?.unified103!=true)numberedTools?.reveal()
        if (showingNight || reopenNightOnTap)openNightVideo()
        else if(camera.window.decorView.findViewWithTag<LiveIsland>("is17_layer")?.isShown!=true)showExposure(false,y)
    }

    fun openNightVideo() = openExposureDeck(
        "tool02_night_viewport", true, ::NightViewDeck, NightViewDeck::setWide,
    )

    fun openLightScope() = openExposureDeck(
        "tool03_scope_viewport", false, ::LightScopeDeck, LightScopeDeck::setWide,
    )

    fun openMotionHistory() = openExposureDeck(
        "tool04_history_viewport", false, ::MotionHistoryDeck, MotionHistoryDeck::setWide,
    )

    private fun <T : LinearLayout> openExposureDeck(
        viewportTag: String,
        reopenNight: Boolean,
        makeContent: (DevelopUgandaCameraActivity, () -> Unit) -> T,
        setWide: (T, Boolean) -> Unit,
    ) {
        if (page != DevelopUgandaCameraPage.MAIN || cleanPanel != null) return
        hideExposure()
        closeCameraTools()
        if (selection != null) closeEditor()
        val root = camera.studioRoot()
        val content = makeContent(camera, ::hideExposure)
        val persistentScope = content is LightScopeDeck || content is MotionHistoryDeck
        val panel = ScrollView(camera).apply {
            tag = viewportTag
            addView(content)
        }
        val preferredLeft = preferences.getBoolean("main_ev_left", false)
        var state = DevelopUgandaResponsiveDeviceLayout.state(camera)
        fun place() {
            val area = exposureBounds()?.let { android.graphics.Rect(it) }
            if (area == null) { panel.visibility = INVISIBLE; return }
            val fold = state.foldBounds?.takeIf { state.isOccluding || state.isSeparating }
            if (fold != null) {
                val origin = IntArray(2).also(root::getLocationInWindow)
                when(state.foldAxis) {
                    DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL -> {
                        val left = (fold.left-origin[0]).coerceIn(area.left,area.right)
                        val right = (fold.right-origin[0]).coerceIn(area.left,area.right)
                        val leftWidth = left-area.left
                        val rightWidth = area.right-right
                        val useLeft = leftWidth>=dp(265) && (preferredLeft || rightWidth<dp(265)) ||
                            rightWidth<dp(265) && leftWidth>=rightWidth
                        if (useLeft) area.right=left-dp(4) else area.left=right+dp(4)
                    }
                    DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL -> {
                        val top = (fold.top-origin[1]).coerceIn(area.top,area.bottom)
                        val bottom = (fold.bottom-origin[1]).coerceIn(area.top,area.bottom)
                        if (area.bottom-bottom>=dp(310) || top-area.top<area.bottom-bottom) area.top=bottom+dp(4)
                        else area.bottom=top-dp(4)
                    }
                    else -> Unit
                }
            }
            if(area.width()<dp(180)||area.height()<dp(140)){panel.visibility=INVISIBLE;return}
            panel.visibility=VISIBLE
            val wide=area.width()>=dp(590)&&area.height()>=dp(360)
            val width = if (persistentScope) area.width() else minOf(dp(if(wide) 592 else 350),area.width())
            setWide(content, wide)
            content.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),MeasureSpec.UNSPECIFIED)
            val cap = if (persistentScope) area.height() else (area.height()*.75f).roundToInt().coerceAtLeast(dp(140))
            val height=minOf(area.height(),cap,content.measuredHeight)
            val x=if(preferredLeft) area.left else area.right-width
            val y=area.bottom-height
            val lp=panel.layoutParams as FrameLayout.LayoutParams
            if(lp.width!=width||lp.height!=height||lp.leftMargin!=x||lp.topMargin!=y){
                lp.width=width;lp.height=height;lp.leftMargin=x;lp.topMargin=y
                panel.layoutParams=lp
            }
        }
        val layout=android.view.ViewTreeObserver.OnGlobalLayoutListener { place() }
        var observation: DevelopUgandaResponsiveDeviceLayout.Observation? = null
        // These shortcuts live above the studio root and can receive touches through the deck.
        val coveredShortcuts = mutableListOf<View>()
        panel.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                if (persistentScope) {
                    for (tag in listOf("camera_mode_settings", "du.live.coach")) {
                        val shortcut = camera.window.decorView.findViewWithTag<View>(tag) ?: continue
                        if (shortcut.visibility == VISIBLE) {
                            coveredShortcuts.add(shortcut)
                            shortcut.visibility = INVISIBLE
                        }
                    }
                }
                root.viewTreeObserver.addOnGlobalLayoutListener(layout)
                observation=DevelopUgandaResponsiveDeviceLayout.observe(camera) { next -> state=next; place() }
            }
            override fun onViewDetachedFromWindow(v: View) {
                if(root.viewTreeObserver.isAlive)root.viewTreeObserver.removeOnGlobalLayoutListener(layout)
                observation?.close()
                observation=null
                for (shortcut in coveredShortcuts) {
                    if (shortcut.visibility == INVISIBLE) shortcut.visibility = VISIBLE
                }
                if (!camera.isFinishing && coveredShortcuts.any { it.tag == "camera_mode_settings" }) revealSettings()
                coveredShortcuts.clear()
            }
        })
        exposureDeck=panel
        apertureBack.isEnabled=true
        panel.translationZ=maxOf(camera.studioPreview().z,root.findViewWithTag<View>("gi4_professional_record_tally")?.z?:0f)+dp(12)
        if (persistentScope) {
            val topControl = (0 until root.childCount).maxOfOrNull { root.getChildAt(it).z } ?: 0f
            panel.z = maxOf(panel.z, topControl + dp(1))
        }
        root.addView(panel,FrameLayout.LayoutParams(dp(350),-2,Gravity.TOP or Gravity.LEFT))
        // A live scope is a monitor. Keep collecting readings until Done, Back, or a camera mode change.
        if (!persistentScope) {
            exposureTimer=CameraOptionTimeout.watch(panel,camera.window) {
                hideExposure()
                reopenNightOnTap=reopenNight
            }
        }
    }

    private fun openRecordCheck() {
        if (formatDialog?.isShowing == true) return
        hideExposure()
        val content = label("", 15f).apply {
            tag = "record_check_details"; setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val update = object : Runnable {
            override fun run() {
                content.text = camera.captureRangeDescription() + "\n\nLast saved video\n" + camera.lastSavedFormat()
                content.postDelayed(this, 500)
            }
        }
        val dialog = AlertDialog.Builder(camera).setTitle("HDR recording")
            .setView(content).setNegativeButton("Done", null)
            .setPositiveButton("Review last take") { _, _ -> camera.reviewLastFormat() }.create()
        dialog.setOnDismissListener { content.removeCallbacks(update); formatDialog = null }
        formatDialog = dialog
        DevelopUgandaDialogStyler.show(dialog, page)
        CameraOptionTimeout.dialog(dialog)
        update.run()
    }

    private fun openHighlightProtect() {
        if (page != DevelopUgandaCameraPage.MAIN || cleanPanel != null) return
        hideExposure()
        if (selection != null) closeEditor()
        val root = camera.studioRoot()
        val preview = camera.studioPreview()
        protectionLens = camera.irisLensKey()
        val panel = HighlightProtect(camera, preview, {
            if (camera.irisLensKey() == protectionLens) camera.mainEvDial() else null
        }, ::hideExposure)
        if (camera.mainEvDial() == null && camera.recordingFormat() != "Photo mode") {
            panel.addView(button("Recorder · ${camera.recordingFormat()}") { openRecordCheck() }.apply {
                tag = "highlight_recorder_format"; minHeight = dp(42); minimumHeight = dp(42)
            }, LayoutParams(-1, -2))
        }
        val viewport = ScrollView(camera).apply { addView(panel) }
        val decor = camera.window.decorView
        val record = root.findViewWithTag<View>("gi4_professional_record_tally")
        fun place() {
            val area = exposureBounds() ?: return
            val width = minOf(dp(290), area.width())
            if (width < dp(48)) return
            panel.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
            val occupied = (CameraControlSpace.fixedControls + "du.live.coach").mapNotNull {
                CameraControlSpace.rect(root, decor.findViewWithTag<View>(it))
            }.onEach { it.inset(-dp(4), -dp(4)) }
            val target = CameraControlSpace.slot(area, occupied, listOf(width, minOf(width, dp(200))),
                panel.measuredHeight.coerceAtLeast(dp(48)), dp(48), !preferences.getBoolean("main_ev_left", false))
            viewport.visibility = if (target == null) INVISIBLE else VISIBLE
            if (target == null) return
            val lp = viewport.layoutParams as FrameLayout.LayoutParams
            if (lp.width != target.width() || lp.height != target.height() || lp.leftMargin != target.left || lp.topMargin != target.top) {
                lp.width = target.width(); lp.height = target.height()
                lp.leftMargin = target.left; lp.topMargin = target.top
                viewport.layoutParams = lp
            }
        }
        val layout = android.view.ViewTreeObserver.OnGlobalLayoutListener { place() }
        viewport.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { root.viewTreeObserver.addOnGlobalLayoutListener(layout) }
            override fun onViewDetachedFromWindow(v: View) {
                if (root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnGlobalLayoutListener(layout)
            }
        })
        exposureTimer=CameraOptionTimeout.watch(viewport,camera.window,::hideExposure)
        protectionViewport = viewport
        protection = panel
        protectionBack.isEnabled = true
        viewport.translationZ = maxOf(preview.z, record?.z ?: 0f) + dp(12)
        root.addView(viewport, FrameLayout.LayoutParams(dp(290), dp(48), Gravity.TOP or Gravity.LEFT))
        place()
    }

    private fun exposureBounds(): android.graphics.Rect? {
        val root = camera.studioRoot()
        val rect = android.graphics.Rect()
        if (!camera.studioPreview().getGlobalVisibleRect(rect)) return null
        val origin = IntArray(2).also(root::getLocationOnScreen)
        rect.offset(-origin[0], -origin[1])
        val inset = root.rootWindowInsets
        val record = root.findViewWithTag<View>("gi4_professional_record_tally")
        val shutter = android.graphics.Rect()
        rect.bottom = if (record?.getGlobalVisibleRect(shutter) == true)
            minOf(rect.bottom, shutter.top - origin[1]) - dp(6)
        else rect.bottom - (inset?.systemWindowInsetBottom ?: 0) - dp(8)
        rect.left = maxOf(rect.left, inset?.systemWindowInsetLeft ?: 0) + dp(8)
        rect.right = minOf(rect.right, root.width - (inset?.systemWindowInsetRight ?: 0)) - dp(8)
        rect.top = maxOf(rect.top, inset?.systemWindowInsetTop ?: 0) + dp(8)
        return rect
    }

    private fun openAperture(left: Int, right: Int, top: Int, bottom: Int, anchorY: Int, z: Float) {
        hideExposure()
        val root = camera.studioRoot()
        val picker = MainAperturePicker(camera, { lens, stop ->
            camera.chooseMainAperture(lens, stop)
            aperturePicker?.render(camera.mainApertureState())
        }, ::hideExposure)
        val viewport = ScrollView(camera).apply { addView(picker) }
        val lp = FrameLayout.LayoutParams(minOf(dp(310), right - left), minOf(dp(96), bottom - top),
            Gravity.LEFT or Gravity.TOP)
        val anchorFraction = ((anchorY - top).toFloat() / (bottom - top).coerceAtLeast(1)).coerceIn(0f, 1f)
        fun place(l: Int, r: Int, t: Int, b: Int) {
            val w = minOf(dp(310), r - l)
            val h = minOf(dp(96), b - t)
            if (w < dp(48) || h < dp(48)) { viewport.visibility = INVISIBLE; return }
            viewport.visibility = VISIBLE
            val x = if (preferences.getBoolean("main_ev_left", false)) l else r - w
            val y = (t + (b - t) * anchorFraction).roundToInt().coerceIn(t, b - h)
            if (lp.width != w || lp.height != h || lp.leftMargin != x || lp.topMargin != y) {
                lp.width = w; lp.height = h; lp.leftMargin = x; lp.topMargin = y
                if (viewport.isAttachedToWindow) viewport.layoutParams = lp
            }
        }
        place(left, right, top, bottom)
        val layout = android.view.ViewTreeObserver.OnGlobalLayoutListener {
            exposureBounds()?.let { place(it.left, it.right, it.top, it.bottom) }
        }
        viewport.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { root.viewTreeObserver.addOnGlobalLayoutListener(layout) }
            override fun onViewDetachedFromWindow(v: View) {
                if (root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnGlobalLayoutListener(layout)
            }
        })
        exposureTimer=CameraOptionTimeout.watch(viewport,camera.window,::hideExposure)
        apertureViewport = viewport
        aperturePicker = picker
        apertureBack.isEnabled = true
        root.addView(viewport, lp); viewport.translationZ = z
        apertureUpdate.run()
    }

    fun showExposure(expanded: Boolean, previewY: Float? = null) {
        if (page != DevelopUgandaCameraPage.MAIN || cleanPanel != null) return
        if (!expanded && (measuringHighlights || showingAperture)) return
        hideExposure()
        val dial = camera.mainEvDial()
        if (dial == null && expanded) { openHighlightProtect(); return }
        if (selection != null) closeEditor()
        val root = camera.studioRoot()
        val preview = camera.studioPreview()
        val origin = IntArray(2).also(root::getLocationOnScreen)
        val bounds = exposureBounds() ?: return
        val left = bounds.left; val right = bounds.right
        val top = bounds.top; val bottom = bounds.bottom
        val record = root.findViewWithTag<View>("gi4_professional_record_tally")
        val height = minOf(dp(if (expanded) 210 else 48), bottom - top)
        val width = minOf(dp(78), right - left)
        if (height < dp(48) || width < dp(48)) return
        val previewPos = IntArray(2).also(preview::getLocationOnScreen)
        val anchor = previewY?.let { it + previewPos[1] - origin[1] } ?: (top + bottom) / 2f
        val margin = minOf(height * .20f, dp(22).toFloat())
        val tickY = if (expanded && dial != null) margin + (dial.indices.last - dial.index).toFloat() /
            (dial.indices.last - dial.indices.first) * (height - 2 * margin) else height / 2f
        val prefs60=Pro59.spec(camera)
        val preferLeft=preferences.getBoolean("main_ev_left",false) xor (prefs60.edge==1)
        val x = if (preferLeft) left else right - width
        val compact60=if(!expanded && prefs60.edge!=2){
            val avoid=(CameraControlSpace.fixedControls+listOf("is17_pill","is17_bubble","is18_mini","numbered_tools_panel",
                "du.live.coach","tray58","m4_console","upper57")).mapNotNull{
                CameraControlSpace.rect(root,camera.window.decorView.findViewWithTag<View>(it))
            }.onEach{it.inset(-dp(4),-dp(4))}
            val rail=android.graphics.Rect(x,top,x+width,bottom)
            val span=dp(if(dial==null)100 else 152)
            CameraControlSpace.slot(rail,avoid,listOf(width),span,span,preferRight=!preferLeft)
        }else null
        val y = compact60?.top ?: (anchor - tickY).roundToInt().coerceIn(top, bottom - height)
        val gap = dp(4)
        val innerWidth = right - left - width - gap
        val badgeWidth = if (compact60!=null || dial == null) width else minOf(dp(92), innerWidth)
        val z = maxOf(preview.z, record?.z ?: 0f) + dp(12)
        if (badgeWidth >= dp(48)) {
            val bx = if (compact60!=null || dial == null) x else if (x == left) x + width + gap else x - badgeWidth - gap
            val by = if(compact60!=null && dial!=null)y+dp(52) else if (expanded && height >= dp(144)) y + dp(96) else y
            // On a short expanded ruler the other actions use this same column.
            val ax = if (expanded && height < dp(144)) {
                if (x == left) x + width + gap + minOf(dp(110), innerWidth) + gap
                else x - minOf(dp(110), innerWidth) - 2 * gap - badgeWidth
            } else bx
            if (ax >= left && ax + badgeWidth <= right) {
                val badge = button("Aperture") { openAperture(left, right, top, bottom, by, z) }.apply {
                    tag = "main_aperture_value"; minHeight = 0; minimumHeight = 0; textSize = 14f
                }
                if (!expanded) {
                    val zoomWidth = if(compact60!=null)width else minOf(dp(64), right-left)
                    val horizontal = if (x==left && dial!=null || dial==null && preferences.getBoolean("main_ev_left",false))
                        ax+badgeWidth+gap else ax-zoomWidth-gap
                    val stacked = if(compact60!=null)by+dp(52) else if (by+dp(98)<=bottom) by+dp(50) else by-dp(50)
                    val inline = compact60==null && horizontal>=left && horizontal+zoomWidth<=right
                    if (inline || stacked>=top && stacked+dp(48)<=bottom) {
                        val zoom = button(camera.zoomCaption()) { openZoom() }.apply {
                            tag="main_zoom_value"; contentDescription="Zoom and active lens"; minHeight=0; minimumHeight=0
                        }
                        zoomBadge=zoom
                        root.addView(zoom, FrameLayout.LayoutParams(zoomWidth, dp(48), Gravity.LEFT or Gravity.TOP).apply {
                            leftMargin=if (inline) horizontal else ax; topMargin=if (inline) by else stacked
                        })
                        zoom.translationZ=z
                    }
                }
                apertureBadge = badge
                root.addView(badge, FrameLayout.LayoutParams(badgeWidth, dp(48), Gravity.LEFT or Gravity.TOP).apply {
                    leftMargin = ax; topMargin = by
                })
                badge.translationZ = z
                apertureUpdate.run()
                if (dial == null) exposureTimer=CameraOptionTimeout.watch(badge,camera.window,::hideExposure)
            }
        }
        if (dial == null) return
        lateinit var view: MainExposureScale
        view = MainExposureScale(camera, dial.indices, dial.step, dial.index, expanded,
            expand = { showExposure(true, (y + height / 2f) - previewPos[1] + origin[1]) },
            setIndex = dial.set,
            dismiss = { if (exposure === view) hideExposure() }, managedIdle = true)
        val recorder = camera.recordingFormat().takeUnless { it == "Photo mode" }
        if (!expanded && recorder != null) view.recordingLabel = recorder
        exposure = view
        exposureTimer=CameraOptionTimeout.watch(view,camera.window,::hideExposure)
        root.addView(view, FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.LEFT).apply {
            leftMargin = x; topMargin = y
        })
        view.translationZ = maxOf(preview.z, (record?.z ?: 0f)) + dp(12)
        if (expanded) {
            val entryWidth = minOf(dp(110), right - left - width - dp(4))
            if (entryWidth >= dp(80)) {
                val entry = button("Highlight Protect") { openHighlightProtect() }.apply {
                    tag = "main_ev_highlight_protect"; textSize = 13f; minHeight = 0; minimumHeight = 0
                }
                protectEntry = entry
                val beside = if (x == left) x + width + dp(4) else x - entryWidth - dp(4)
                root.addView(entry, FrameLayout.LayoutParams(entryWidth, dp(48), Gravity.TOP or Gravity.LEFT).apply {
                    leftMargin = beside; topMargin = y
                })
                entry.translationZ = view.translationZ
                if (recorder != null && height >= dp(96)) {
                    val info = button(recorder) { openRecordCheck() }.apply {
                        tag = "main_ev_record_format"; textSize = 12f; minHeight = 0; minimumHeight = 0
                        contentDescription = "Recording format · $recorder. Show HDR recording details"
                    }
                    formatBadge = info
                    root.addView(info, FrameLayout.LayoutParams(entryWidth, dp(48), Gravity.TOP or Gravity.LEFT).apply {
                        leftMargin = beside; topMargin = y + dp(48)
                    })
                    info.translationZ = view.translationZ
                }
            }
        }
    }

    fun toggleClean() {
        closeCameraTools()
        if (camera.tabletop?.active == true) return
        hideExposure()
        if(cleanPanel!=null) { leaveClean(); return }
        closeEditor()
        val preview=camera.studioPreview()
        val root=camera.studioRoot()
        val gear=camera.findViewById<FrameLayout>(android.R.id.content).findViewWithTag<View>("camera_mode_settings")
        oldGearVisibility=gear?.visibility; gear?.visibility=INVISIBLE
        oldZ=preview.translationZ
        val front=(0 until root.childCount).maxOfOrNull { root.getChildAt(it).z } ?: 0f
        preview.translationZ=front+dp(8)
        val panel=LinearLayout(camera).apply {
            tag="studio_clear_controls"
            orientation = VERTICAL
            gravity = Gravity.CENTER
            if (page == DevelopUgandaCameraPage.MAIN) {
                cleanExposure = ExposureFeedbackRow(camera).apply {
                    tag = "clear_exposure_status"; gravity = Gravity.CENTER; visibility = GONE
                    CameraPreviewStyle.readable(this)
                }
                addView(cleanExposure, LayoutParams(-1,dp(22)))
            }
            val actions = LinearLayout(camera)
            addView(actions)
            actions.addView(button("Show controls") { leaveClean() }.apply { tag="studio_show_controls" })
            cleanRecord=button(camera.cleanLabel14()) { camera.pressStudioRecord(); refreshReadouts() }
            actions.addView(cleanRecord, LayoutParams(-2,-2).apply { marginStart=theme.spacingUnitPx/2 })
            translationZ=preview.z+dp(8)
        }
        root.addView(panel,FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin=(root.rootWindowInsets?.systemWindowInsetBottom ?: 0)+dp(8)
        })
        cleanPanel=panel; cleanBack.isEnabled=true
    }

    fun leaveClean() {
        val panel=cleanPanel ?: return
        (panel.parent as? FrameLayout)?.removeView(panel)
        camera.studioPreview().translationZ=oldZ
        val gear=camera.findViewById<FrameLayout>(android.R.id.content).findViewWithTag<View>("camera_mode_settings")
        oldGearVisibility?.let { gear?.visibility=it }
        cleanPanel=null; cleanRecord=null; cleanExposure=null; cleanBack.isEnabled=false
    }

    fun openAudio() = select(Setting(5,"Movie audio","Audio"))

    private fun select(key: Setting) {
        if (page == DevelopUgandaCameraPage.MAIN && key.name == "Exposure compensation") {
            showExposure(true)
            return
        }
        hideExposure()
        editorTimer?.stop()
        selection = key
        editorTimer=CameraOptionTimeout.watch(flyout,camera.window,::closeEditor)
        camera.markStudioFocus(key.name=="Manual focus distance" && camera.viewfinderDials(1).any { it.name==key.name && it.apply!=null })
        back.isEnabled = true
        render()

    }

    private fun closeEditor() {
        editorTimer?.stop(); editorTimer=null
        selection = null
        camera.markStudioFocus(false)
        back.isEnabled = false
        // The readout timer follows window attachment.
        render()
    }

    private fun render() {
        lastLens = camera.irisLensKey()
        val key = selection
        quickButtons.forEach { (item, b) ->
            val chosen = key != null && key.name == item.name && key.group == item.group
            if (b.isSelected != chosen) {
                b.isSelected = chosen
            }
        }
        val oldFocus = flyout.findFocus()?.tag as? String
        flyout.removeAllViews()
        visibility = if (key == null) GONE else VISIBLE
        flyout.visibility = visibility
        if (key == null) return
        val dial = camera.viewfinderDials(key.group).firstOrNull { it.name == key.name }
        val row = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL; isBaselineAligned = false }
        val value = label("", 16f).apply {
            typeface = Typeface.DEFAULT_BOLD
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        fun showValue(text: String) {
            value.text = if (text.isBlank() || text == "Details") key.label else "${key.label}  ·  $text"
        }
        showValue(dial?.value.orEmpty())
        refreshReadouts()
        // Leave room for the floating help key on compact screens.
        if(key.name=="WAV headphone level")value.setPaddingRelative(dp(36),0,dp(3),0)
        row.addView(value, LayoutParams(0, -2, 1f))
        row.addView(button("Done") { closeEditor(); quickButtons.entries.firstOrNull { it.key.name == key.name }?.value?.requestFocus() }
            .apply { tag = "quick_done" }, spaced())
        flyout.addView(row)
        if (key.name=="Flower colour") flyout.addView(label(camera.studioLookDescription(),14f))
        if (key.name=="Movie audio" && page==DevelopUgandaCameraPage.MAIN) {
            val audio=LinearLayout(camera)
            audio.addView(button("Headphones") { select(Setting(3,"WAV headphone level","Headphones")) }.apply {tag="quick_headphones"})
            audio.addView(button("WAV gain") { select(Setting(3,"WAV input gain","WAV input gain")) })
            audio.addView(button("WAV limiter") { select(Setting(3,"WAV limiter")) })
            flyout.addView(HorizontalScrollView(camera).apply { addView(audio) })
        }
        if (key.name=="Focus and subject" || key.name=="Manual focus distance") {
            val aids=LinearLayout(camera)
            if(key.name!="Manual focus distance") aids.addView(button("Distance") { select(Setting(1,"Manual focus distance","Focus distance")) })
            aids.addView(button("Focus peaking") { select(Setting(3,"Focus peaking and zebras","Guides")) })
            flyout.addView(HorizontalScrollView(camera).apply { addView(aids) })
        }
        if (dial == null || dial.apply == null || dial.values.size < 2) {
            flyout.addView(label(dial?.detail?.takeIf { it.isNotBlank() } ?: "Unavailable on the active lens or in this capture mode.", 14f))
            return
        }
        fun commit(i: Int) {
            if (camera.irisLensKey() == lastLens) {
                dial.apply.invoke(i)
            } else {
                // A binding may finish between drawing a value and tapping it.
                // Re-resolve that value against the new lens's advertised options.
                val current = camera.viewfinderDials(key.group).firstOrNull { it.name == key.name }
                val index = current?.values?.indexOf(dial.values[i]) ?: -1
                if (index >= 0) current?.apply?.invoke(index)
            }
            render()
        }
        if (Glass93.on(camera)) row.addView(button("Dial") {
            Precision93.show(camera,dial,::commit)
        }.apply { tag="glass93.precision" },spaced())
        val choices = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL; isBaselineAligned = false }
        if (dial.values.size <= 3 || key.name == "Focus and subject" || key.name == "White balance") {
            for ((index, name) in dial.values.withIndex()) {
                val chosen = index == dial.index
                choices.addView(button(if (chosen) "✓  $name" else name, if (chosen) accent else theme.outline) {
                    commit(index)
                }.apply { tag = "quick_choice_$index"; isSelected = chosen; contentDescription = name }, spaced())
            }
            val choicesScroll = HorizontalScrollView(camera).apply { addView(choices) }
            flyout.addView(choicesScroll)
        } else {
            fun step(text: String, delta: Int, description: String) {
                choices.addView(button(text) { commit(dial.index + delta) }.apply {
                    isEnabled = dial.index + delta in dial.values.indices
                    alpha = if (isEnabled) 1f else .5f
                    contentDescription = description + " " + key.label
                    tag = "quick_step_$delta"
                }, spaced())
            }
            val design=InterfaceSkin.active(camera).forCamera()
            val deck=design.deck
            val custom=deck!=ConsoleStyle.LINES && StudioHardware.cameraRaised(camera,design) && design.flag("sliders3d")
            step(if(custom && deck==ConsoleStyle.TAPE)"◀" else "−", -1, "Decrease")
            if(custom){
                val tile=PhotoDial(camera,key.label,dial.values,::commit,true,::showValue).apply {
                    tag="quick_slider"
                    display(dial.index)
                }
                val holder=LinearLayout(camera).apply {
                    gravity=Gravity.CENTER
                    val span=when(deck){
                        ConsoleStyle.MIXER->dp(98)
                        ConsoleStyle.DASH,ConsoleStyle.CERAMIC->dp(124)
                        else->-1
                    }
                    addView(tile,LayoutParams(span,-2))
                }
                choices.addView(holder,LayoutParams(0,-2,1f))
            }else choices.addView(SeekBar(camera).apply {
                tag = "quick_slider"
                contentDescription = dial.name
                max = dial.values.lastIndex
                progress = dial.index
                progressTintList = ColorStateList.valueOf(accent)
                thumbTintList = ColorStateList.valueOf(accent)
                stateDescriptionCompat(this, dial.value)
                var dragging = false
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onStartTrackingTouch(bar: SeekBar) { dragging = true }
                    override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                        if (!fromUser) return
                        showValue(dial.values[progress])
                        stateDescriptionCompat(bar, dial.values[progress])
                        if (!dragging) commit(progress)
                    }
                    override fun onStopTrackingTouch(bar: SeekBar) { dragging = false; commit(bar.progress) }
                })
            }, LayoutParams(0, dp(48), 1f))
            step(if(custom && deck==ConsoleStyle.TAPE)"▶" else "+", 1, "Increase")
            flyout.addView(choices)
        }
        if (oldFocus != null) flyout.findViewWithTag<View>(oldFocus)?.requestFocus()
    }

    fun showAll() {
        closeCameraTools()
        hideExposure()
        if (allDialog?.isShowing == true) return
        closeEditor()
        val panel = LinearLayout(camera).apply {
            orientation = VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = DevelopUgandaBroadcastPresentation.workflowPanel(DevelopUgandaFivemods8Theme.surfaceScrim(184), edge = accent)
        }
        val header = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL; isBaselineAligned = false }
        header.addView(label("All controls", 20f).apply { typeface = Typeface.DEFAULT_BOLD }, LayoutParams(0, -2, 1f))
        lateinit var editPins: () -> Unit
        header.addView(button("Edit pins") { editPins() }.apply { tag="edit_studio_pins"; contentDescription="Edit pinned shortcuts" })
        header.addView(button("Done") { allDialog?.dismiss() })
        panel.addView(header)
        val search = EditText(camera).apply {
            tag = "quick_search"
            hint = "Search camera settings"
            background = DevelopUgandaBroadcastPresentation.workflowPanel(theme.surfaceRaised)
            val pad = theme.spacingUnitPx
            setPadding(pad, pad/2, pad, pad/2)
            contentDescription = hint
            isSingleLine = true
            minHeight = dp(48)
            theme.applyTypeScale(this, 16f)
            setTextColor(theme.content)
            setHintTextColor(theme.contentDim)
        }
        panel.isFocusableInTouchMode = true
        panel.addView(search)
        val list = LinearLayout(camera).apply { orientation = VERTICAL }
        val scroll = ScrollView(camera).apply { addView(list) }
        panel.addView(scroll, LayoutParams(-1, 0, 1f))
        val groups = MainCameraAdjustments.groups + listOf("Display and camera tools","Monitoring, review and moves")
        val sections = groups.indices.map { camera.viewfinderDials(it) }
        fun populate(query: String) {
            list.removeAllViews()
            val q = query.trim()
            if (numberedTools != null && "Camera tools 1–12".contains(q, true)) {
                list.addView(button("Tools 1–12 ▾") { allDialog?.dismiss(); numberedTools?.reveal(true) }
                    .apply { tag = "settings_numbered_tools" }, spaced(-1))
            }
            if (q.isEmpty()) {
                list.addView(label("Pinned controls", 14f))
                list.addView(pinnedTools())
            }
            if ("Hide camera options after".contains(q,true)) {
                list.addView(button("Hide options · ${CameraOptionTimeout.caption(camera)}") {
                    allDialog?.dismiss(); CameraOptionTimeout.settings(camera)
                }.apply { tag="camera_option_timing" },spaced(-1))
            }
            if (page == DevelopUgandaCameraPage.MAIN && (q.isEmpty() || "Camera buttons volume double tap outdoor vibration".contains(q,true))) {
                list.addView(button("Camera buttons") { allDialog?.dismiss(); CameraButtonSetup.show(camera) }
                    .apply { tag="settings_camera_buttons" }, spaced(-1))
            }
            if (page == DevelopUgandaCameraPage.MAIN && (q.isEmpty() || "Participant names face roster".contains(q,true))) {
                list.addView(button("Participant names") { allDialog?.dismiss(); camera.showParticipants() }
                    .apply { tag="settings_participant_names" }, spaced(-1))
            }
            if (page == DevelopUgandaCameraPage.MAIN && "Night Video".contains(q, true)) {
                list.addView(button("Night Video") { allDialog?.dismiss(); openNightVideo() }.apply {
                    tag = "settings_night_video"
                }, spaced(-1))
            }
            if (page==DevelopUgandaCameraPage.MAIN && "Zoom and burst".contains(q,true)) {
                list.addView(button("Zoom · ${camera.zoomCaption()}") { allDialog?.dismiss(); openZoom() }.apply {
                    tag="settings_zoom_burst"
                },spaced(-1))
            }
            if (page == DevelopUgandaCameraPage.MAIN && "HDR recording".contains(q, true)) {
                list.addView(button("HDR recording · ${camera.recordingFormat()}") {
                    allDialog?.dismiss(); openRecordCheck()
                }.apply { tag = "settings_hdr_recording" }, spaced(-1))
            }
            if (page == DevelopUgandaCameraPage.MAIN && "Highlight Protect".contains(q, true)) {
                list.addView(button("Highlight Protect") { allDialog?.dismiss(); openHighlightProtect() }.apply {
                    tag = "settings_highlight_protect"
                }, spaced(-1))
            }
            if (page == DevelopUgandaCameraPage.MAIN && (q.isEmpty() || "Exposure scale side".contains(q, true))) {
                fun sideLabel() = "Exposure scale · " + if (preferences.getBoolean("main_ev_left", false)) "Left edge" else "Right edge"
                val side = button(sideLabel()) {}.apply { tag = "main_ev_side" }
                side.setOnClickListener {
                    preferences.edit().putBoolean("main_ev_left", !preferences.getBoolean("main_ev_left", false)).apply()
                    side.text = sideLabel()
                }
                list.addView(side, spaced(-1))
                val key = "keep_ev_after_release"
                fun holdLabel() = "Keep EV ruler after adjustment · " + if (preferences.getBoolean(key,false)) "On" else "Off"
                val keep = button(holdLabel()) {}.apply { tag = "main_ev_keep" }
                keep.setOnClickListener {
                    preferences.edit().putBoolean(key,!preferences.getBoolean(key,false)).apply()
                    keep.text = holdLabel()
                }
                list.addView(keep,spaced(-1))
            }
            fun openLab(tool: ImagingMode?) {
                if (camera.studioRecording()) {
                    Toast.makeText(camera, "Finish recording to open the Imaging Lab", Toast.LENGTH_SHORT).show()
                } else {
                    allDialog?.dismiss()
                    camera.openImagingLab(tool)
                }
            }
            if (q.isEmpty() || "Imaging Lab".contains(q, true)) {
                list.addView(button("Imaging Lab") { openLab(null) }.apply { tag = "open_imaging_lab" }, spaced(-1))
            }
            if (q.isEmpty() || "Gallery".contains(q, true)) {
                list.addView(button("Gallery") {
                    if (camera.studioRecording()) {
                        Toast.makeText(camera, "Finish recording to open Gallery", Toast.LENGTH_SHORT).show()
                    } else {
                        allDialog?.dismiss()
                        camera.startActivity(android.content.Intent(camera, GalleryActivity::class.java))
                    }
                }.apply { tag = "open_gallery" }, spaced(-1))
            }
            if (q.isNotEmpty()) {
                for (tool in ImagingMode.entries.filter { it.matches(q) }) {
                    list.addView(button(tool.title) { openLab(tool) }, spaced(-1))
                }
            }
            for ((group, dials) in sections.withIndex()) {
                val matched = dials.filter { d ->
                    d.name.contains(q, true) || catalogue.any { it.name == d.name && it.label.contains(q, true) }
                }
                if (matched.isEmpty()) continue
                val title = if (page == DevelopUgandaCameraPage.TIKTOK && group == 3) "TikTok picture and recording" else groups[group]
                list.addView(label(title, 14f).apply { typeface = Typeface.DEFAULT_BOLD })
                for (dial in matched) {
                    val shown = dial.value.takeUnless { it == "Details" }.orEmpty()
                    list.addView(button(listOf(dial.name, shown).filter { it.isNotBlank() }.joinToString("   ·   ")) {
                        allDialog?.dismiss()
                        if (dial.open != null) dial.open.invoke() else select(Setting(group, dial.name))
                    }.apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL; tag = "setting_${dial.name}" }, spaced(-1))
                }
            }
            if (q.isEmpty() || "More camera settings".contains(q, true)) {
                list.addView(button("More camera settings") { allDialog?.dismiss(); moreSettings() }, spaced(-1))
            }
            if (list.childCount == 0) list.addView(label("No matching settings", 16f))
            scroll.scrollTo(0, 0)
        }
        fun savePins(newPins: List<Setting>) {
            pins=newPins
            preferences.edit().putString(page.name,pins.joinToString("|") { it.name }).apply()

        }
        editPins = {
            search.visibility=GONE
            list.removeAllViews()
            list.addView(label("Pinned tools · ${page.name.lowercase()}",16f))
            for (key in pins + catalogue.filter { it !in pins }) {
                val pinned=key in pins
                val row=LinearLayout(camera)
                row.addView(button((if(pinned) "✓  " else "+  ")+key.label) {
                    if(!pinned) savePins(pins+key)
                    else if(pins.size>1) savePins(pins-key)
                    else Toast.makeText(camera,"Keep at least one shortcut",Toast.LENGTH_SHORT).show()
                    editPins()
                }.apply { tag="pin_${key.name}"; isSelected=pinned; contentDescription=(if(pinned) "Unpin " else "Pin ")+key.name },LayoutParams(0,-2,1f))
                if(pinned && key!=pins.first()) row.addView(button("Move up") {
                    val items=pins.toMutableList(); java.util.Collections.swap(items,items.indexOf(key),items.indexOf(key)-1)
                    savePins(items); editPins()
                }.apply { contentDescription="Move ${key.name} earlier" })
                list.addView(row)
            }
            list.addView(button("Restore default pins") {
                savePins(defaultNames.map { name->catalogue.first { it.name==name } }); editPins()
            })
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun afterTextChanged(s: Editable?) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = populate(s.toString())
        })
        populate("")
        val dialog = AlertDialog.Builder(camera).setView(panel).create()
        allDialog = dialog
        dialog.setOnDismissListener { allDialog = null; quickButtons.clear() }
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        dialog.show()
        CameraOptionTimeout.dialog(dialog)
        panel.requestFocus()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            val screen = camera.window.decorView
            val deck = this@ViewfinderControls.parent as? View
            val deckWidth = deck?.width?.takeIf { it > 0 } ?: screen.width
            val panelWidth = minOf(deckWidth, dp(600))
            val left = IntArray(2)
            deck?.getLocationInWindow(left)
            setGravity(Gravity.BOTTOM or Gravity.LEFT)
            attributes = attributes.apply { x = (left[0] + (deckWidth-panelWidth)/2).coerceIn(0,(screen.width-panelWidth).coerceAtLeast(0)) }
            setLayout(panelWidth, (screen.height * .74f).roundToInt())
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); removeCallbacks(liveUpdate); post(liveUpdate)
        post {
            revealSettings()
            val requested = camera.intent.getStringExtra("du_open_camera_setting") ?: return@post
            camera.intent.removeExtra("du_open_camera_setting")
            val key = catalogue.firstOrNull { it.name == requested } ?: return@post
            val dial = camera.viewfinderDials(key.group).firstOrNull { it.name == key.name }
            if (dial?.open != null) dial.open.invoke() else select(key)
        }
    }
    override fun onDetachedFromWindow() {
        settingsTimer?.stop()
        settingsTimer = null
        closeCameraTools()
        zoomDialog?.dismiss()
        formatDialog?.dismiss()
        hideExposure()
        leaveClean()
        camera.markStudioFocus(false)
        removeCallbacks(liveUpdate)
        back.isEnabled = false
        allDialog?.dismiss()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
    private fun spaced(width: Int = -2) = LayoutParams(width, -2).apply { marginEnd = dp(2); bottomMargin = dp(1) }
    private fun label(caption: String, size: Float) = TextView(camera).apply {
        theme.applyTypeScale(this, size); text = caption; setTextColor(theme.content)
        setPadding(dp(8), dp(4), dp(8), dp(4))
    }
    private fun button(caption: String, edge: Int = theme.outline, action: () -> Unit) = Button(camera).apply {
        text = caption; isAllCaps = false
        DevelopUgandaBroadcastPresentation.workflowAction(this, primary = edge == accent, accent = accent)
        if(Pro59.spec(camera).surface==0)background=ToolFace60(this)
        minWidth = dp(54); minimumWidth = dp(54)
        minHeight = dp(54); minimumHeight = dp(54)
        setOnClickListener { CameraButtonSetup.feedback(this); action() }
    }
    private fun stateDescriptionCompat(v: View, value: String) {
        if (android.os.Build.VERSION.SDK_INT >= 30) v.stateDescription = value
    }
}
