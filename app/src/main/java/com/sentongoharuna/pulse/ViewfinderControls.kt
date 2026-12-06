package com.sentongoharuna.pulse

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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

/** Quick settings live in the camera deck, so the existing fold / phone layout owns their position. */
internal class ViewfinderControls(
    private val camera: DevelopUgandaCameraActivity,
    private val page: DevelopUgandaCameraPage,
    private val moreSettings: () -> Unit,
) : LinearLayout(camera) {
    private data class Setting(val group: Int, val name: String, val label: String = name)
    private val theme = DevelopUgandaFivemods8Theme
    private val accent get() = DevelopUgandaModeProfiles.forPage(page).chromeAccentColor
    private val flyout = LinearLayout(camera).apply { orientation = VERTICAL; visibility = GONE }
    private val catalogue = buildList {
        add(Setting(0,"Exposure compensation","EV")); add(Setting(0,"Shutter speed","Shutter"))
        add(Setting(0,"ISO / gain","ISO")); add(Setting(2,"White balance","WB"))
        add(Setting(1,"Focus and subject","Focus")); add(Setting(3,"Frame rate","FPS"))
        if(page==DevelopUgandaCameraPage.TIKTOK) add(Setting(3,"Flower colour","Look"))
        add(Setting(1,"Lens and focal length","Lens")); add(Setting(1,"Zoom"))
        add(Setting(5,"Movie audio","Audio")); add(Setting(3,"Focus peaking and zebras","Guides"))
        add(Setting(5,"Review last take","Review")); add(Setting(5,"Clear viewfinder","Clear view"))
        add(Setting(1,"Run focus pull A → B","Focus A→B")); add(Setting(5,"Run zoom A → B","Zoom A→B"))
    }
    private val preferences = camera.duSharedPreferences("camera_shortcuts",android.content.Context.MODE_PRIVATE)
    private val defaultNames = if(page==DevelopUgandaCameraPage.TIKTOK) listOf("Exposure compensation","Flower colour","Focus and subject","Frame rate")
        else listOf("Exposure compensation","Shutter speed","ISO / gain","White balance")
    private var pins = (preferences.getString(page.name,null)?.split('|') ?: defaultNames)
        .mapNotNull { name -> catalogue.firstOrNull { it.name == name } }.distinct().ifEmpty { catalogue.take(1) }
    private val shortcuts = LinearLayout(camera)
    private lateinit var next: Button
    private var first = 0
    private var slots = 1
    private var cleanPanel: LinearLayout? = null
    private var cleanRecord: Button? = null
    private var oldZ = 0f
    private var oldGearVisibility: Int? = null
    private val cleanBack = object : OnBackPressedCallback(false) { override fun handleOnBackPressed() = leaveClean() }
    private val quickButtons = linkedMapOf<Setting, Button>()
    private var selection: Setting? = null
    private var lastLens: String? = null
    private var allDialog: AlertDialog? = null
    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = closeEditor()
    }
    private val liveUpdate = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            if (camera.studioRefreshable() && windowVisibility == VISIBLE) {
                if (selection != null && lastLens != camera.irisLensKey()) render()
                refreshReadouts()
            }
            postDelayed(this, 500)
        }
    }

    init {
        tag = "viewfinder_controls"
        orientation = VERTICAL
        background = shape(theme.surfaceScrim(235), theme.outline)
        setPadding(dp(3), dp(2), dp(3), dp(2))
        addView(flyout, LayoutParams(-1, -2))
        val strip = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL; isBaselineAligned = false }
        strip.addView(shortcuts,LayoutParams(0,-2,1f))
        next = button("More ›") {
            first = if(first+slots >= pins.size) 0 else first+slots
            buildShortcuts()
        }.apply { tag="quick_next"; contentDescription="Next page of pinned controls" }
        strip.addView(next,spaced())
        strip.addView(button("All",accent) { showAll() }.apply { tag="quick_all"; contentDescription="All controls" },spaced())
        shortcuts.addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val minWidth = maxOf(dp(83), (dp(83) * resources.configuration.fontScale).roundToInt())
            val count = ((right-left)/minWidth).coerceAtLeast(1)
            if(count!=slots) { slots=count; first=0; buildShortcuts() }
        }
        buildShortcuts()
        camera.onBackPressedDispatcher.addCallback(camera,cleanBack)
        addView(strip, LayoutParams(-1, -2))
        camera.onBackPressedDispatcher.addCallback(camera, back)
    }

    private fun buildShortcuts() {
        shortcuts.removeAllViews(); quickButtons.clear()
        val visible = pins.drop(first).take(slots)
        for (key in visible) {
            val b = button(key.label) {
                val row=camera.viewfinderDials(key.group).firstOrNull { it.name==key.name }
                when {
                    row?.open!=null -> { closeEditor(); row.open.invoke() }
                    selection?.name==key.name -> closeEditor()
                    else -> select(key)
                }
            }.apply {
                tag="quick_${key.name}"; isSelected=selection?.name==key.name
                minWidth=dp(48); minimumWidth=dp(48); setPadding(dp(2),dp(2),dp(2),dp(2))
            }
            shortcuts.addView(b,LayoutParams(0,-2,1f).apply { marginEnd=dp(2) }); quickButtons[key]=b
        }
        // Keeping the page button's width stable avoids oscillating at a column boundary.
        next.isEnabled = pins.size>slots
        next.alpha = if(next.isEnabled) 1f else .55f
        refreshReadouts()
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
        val recordLabel=if(camera.studioRecording()) "Stop recording" else "Record"
        cleanRecord?.let { if(it.text!=recordLabel) it.text=recordLabel }
    }

    fun toggleClean() {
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
            addView(button("Show controls") { leaveClean() }.apply { tag="studio_show_controls" })
            cleanRecord=button(if(camera.studioRecording()) "Stop recording" else "Record") { camera.pressStudioRecord(); refreshReadouts() }
            addView(cleanRecord)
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
        cleanPanel=null; cleanRecord=null; cleanBack.isEnabled=false
    }

    fun openAudio() = select(Setting(5,"Movie audio","Audio"))

    private fun select(key: Setting) {
        selection = key
        camera.markStudioFocus(key.name=="Manual focus distance" && camera.viewfinderDials(1).any { it.name==key.name && it.apply!=null })
        back.isEnabled = true
        render()

    }

    private fun closeEditor() {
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
                b.background = shape(if (chosen) theme.surfaceRaised else theme.surface, if (chosen) accent else theme.outline)
            }
        }
        val oldFocus = flyout.findFocus()?.tag as? String
        flyout.removeAllViews()
        flyout.visibility = if (key == null) GONE else VISIBLE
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
        row.addView(value, LayoutParams(0, -2, 1f))
        row.addView(button("Done") { closeEditor(); quickButtons.entries.firstOrNull { it.key.name == key.name }?.value?.requestFocus() }
            .apply { tag = "quick_done" }, spaced())
        flyout.addView(row)
        if (key.name=="Flower colour") flyout.addView(label(camera.studioLookDescription(),14f))
        if (key.name=="Movie audio" && page==DevelopUgandaCameraPage.MAIN) {
            val audio=LinearLayout(camera)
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
            step("−", -1, "Decrease")
            choices.addView(SeekBar(camera).apply {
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
            step("+", 1, "Increase")
            flyout.addView(choices)
        }
        if (oldFocus != null) flyout.findViewWithTag<View>(oldFocus)?.requestFocus()
    }

    fun showAll() {
        if (allDialog?.isShowing == true) return
        closeEditor()
        val panel = LinearLayout(camera).apply {
            orientation = VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = shape(theme.surface, theme.outline)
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
            first=0; buildShortcuts()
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
        dialog.setOnDismissListener { allDialog = null }
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        dialog.show()
        panel.requestFocus()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            val screen = camera.window.decorView
            val panelWidth = minOf(this@ViewfinderControls.width.takeIf { it > 0 } ?: screen.width, dp(600))
            val rail = IntArray(2).also(this@ViewfinderControls::getLocationInWindow)
            val left = (rail[0] + (this@ViewfinderControls.width - panelWidth) / 2).coerceIn(0, (screen.width - panelWidth).coerceAtLeast(0))
            setGravity(Gravity.BOTTOM or Gravity.LEFT)
            attributes = attributes.apply { x = left }
            setLayout(panelWidth, (screen.height * .74f).roundToInt())
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); removeCallbacks(liveUpdate); post(liveUpdate)
    }
    override fun onDetachedFromWindow() {
        leaveClean()
        camera.markStudioFocus(false)
        removeCallbacks(liveUpdate)
        back.isEnabled = false
        allDialog?.dismiss()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
    private fun spaced(width: Int = -2) = LayoutParams(width, -2).apply { marginEnd = dp(2); bottomMargin = dp(1) }
    private fun shape(fill: Int, edge: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = theme.radiusPx.toFloat(); setStroke(dp(1), edge)
    }
    private fun label(caption: String, size: Float) = TextView(camera).apply {
        theme.applyTypeScale(this, size); text = caption; setTextColor(theme.content)
        setPadding(dp(8), dp(4), dp(8), dp(4))
    }
    private fun button(caption: String, edge: Int = theme.outline, action: () -> Unit) = Button(camera).apply {
        text = caption; isAllCaps = false
        theme.applyTypeScale(this, 14f); setTextColor(theme.content)
        minWidth = dp(54); minimumWidth = dp(54); minHeight = dp(54); minimumHeight = dp(54)
        setPadding(dp(9), dp(3), dp(9), dp(3))
        background = shape(theme.surface, edge)
        setOnClickListener { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); action() }
    }
    private fun stateDescriptionCompat(v: View, value: String) {
        if (android.os.Build.VERSION.SDK_INT >= 30) v.stateDescription = value
    }
}
