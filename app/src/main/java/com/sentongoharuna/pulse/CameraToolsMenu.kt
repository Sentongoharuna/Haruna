package com.sentongoharuna.pulse

import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.ViewTreeObserver
import android.widget.*
import androidx.activity.OnBackPressedCallback
import kotlin.math.roundToInt

internal data class CameraToolRow(val title: String, val controls: LinearLayout, val status: () -> String)

/** Uses the same controls as Q so both entry points operate the same camera state. */
internal class CameraToolsMenu(
    private val camera: DevelopUgandaCameraActivity,
    private val tools: List<CameraToolRow>,
    private val bounds: () -> Rect?,
    private val dismissReadouts: () -> Unit,
) {
    private enum class Group(val caption: String, val numbers: Set<Int>) {
        ALL("All", emptySet()), STARRED("Starred", emptySet()), SCENE("Scene", setOf(1, 2, 3, 10)),
        TRACKING("Tracking", setOf(4, 5, 6, 7)), CAPTURE("Capture", setOf(8, 9, 11, 12));
        fun includes(number: Int) = this == ALL || number in numbers
    }
    private val preferences = camera.duSharedPreferences("studio_tools", android.content.Context.MODE_PRIVATE)
    private var group = Group.ALL
    private val root get() = camera.studioRoot()
    private val theme = DevelopUgandaFivemods8Theme
    private val accent get() = DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.MAIN).chromeAccentColor
    private var panel: LinearLayout? = null
    var expanded = false
        private set
    private var tuckedCoach: View? = null
    private var restore: (() -> Unit)? = null
    private var timer: CameraOptionTimeout? = null
    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() { if (restore != null) reveal(true) else close() }
    }
    private val layout = ViewTreeObserver.OnGlobalLayoutListener { place() }
    init { camera.onBackPressedDispatcher.addCallback(camera, back) }

    fun recordedTools(group: Int): String? {
        val p = WorkflowSetup.prefs(camera)
        return tools.drop(group * 3).take(3).mapIndexedNotNull { i, tool ->
            val number = group * 3 + i + 1
            if (!p.getBoolean("tools.export.$number",true)) return@mapIndexedNotNull null
            val title = tool.title.substringAfter(" • ", tool.title)
            val value = runCatching { tool.status() }.getOrNull()?.replace('\n',' ')?.ifBlank { null }
            if (value == null) title else "$title: $value"
        }.joinToString("\n").takeIf { it.isNotBlank() }
    }

    fun close() {
        timer?.stop()
        timer = null
        restore?.invoke()
        restore = null
        panel?.let {
            if (root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnGlobalLayoutListener(layout)
            root.removeView(it)
        }
        tuckedCoach?.visibility = View.VISIBLE
        tuckedCoach = null
        panel = null
        back.isEnabled = false
        expanded = false
    }

    private fun dp(value: Int) = (value * camera.resources.displayMetrics.density).roundToInt()
    private fun button(title: String, id: String, click: (() -> Unit)? = null) = FinderKey(camera).apply {
        text = title
        tag = id
        isAllCaps = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        val numbered = id.startsWith("numbered_tool_") && title.firstOrNull()?.isDigit() == true
        DevelopUgandaBroadcastPresentation.workflowAction(this, primary = !numbered, accent = accent)
        if(id=="numbered_tools_touch" && Pro59.spec(camera).surface==0){
            background=ToolFace60(this);setTextColor(android.graphics.Color.WHITE)
        }
        if (numbered) {
            WorkflowMenuStyle.label(this, title.substringBefore('\n'), title.substringAfter('\n', ""), accent)
        }
        CameraPreviewStyle.regularLabel(this)
        if (click != null) setOnClickListener { CameraButtonSetup.feedback(this); click() }
    }

    fun requestTool(number: Int) {
        val tool=tools.getOrNull(number-1) ?: return
        fun open(): Boolean {
            if (bounds()==null) return false
            reveal(true)
            val box=panel ?: return false
            activate(box,number,tool)
            return true
        }
        if(open()) return
        root.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (open() && root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnGlobalLayoutListener(this)
            }
        })
    }
    fun reveal(list: Boolean = false) {
        if(!list&&camera.mainVision101()?.quick?.covers103==true)return
        if(list&&camera.mainVision101()?.quick?.covers103==true)camera.mainVision101()?.quick?.close()
        if (!list && expanded) return
        close()
        if (tools.isEmpty() || bounds() == null) return
        expanded = list
        if (list) {
            dismissReadouts()
            tuckedCoach = camera.window.decorView.findViewWithTag<View>("du.live.coach")?.takeIf { it.visibility == View.VISIBLE }
            tuckedCoach?.visibility = View.INVISIBLE
        }
        val active = listOf(1, 3, 4, 5, 6).count { index ->
            tools.getOrNull(index)?.status?.invoke()?.let { it != "OFF" && it != "UNAVAILABLE" } == true
        }
        val caption = if (active == 0) "Tools 1–12" else "Tools 1–12 · $active active"
        val box = LinearLayout(camera).apply {
            orientation = LinearLayout.VERTICAL
            tag = "numbered_tools_panel"
            setTag(R.id.du_feedback_scope, WorkflowTouch.Group.TOOLS)
            if (list) background = DevelopUgandaBroadcastPresentation.workflowPanel(DevelopUgandaFivemods8Theme.surfaceScrim(232), edge = accent)
            val pad = if (list) theme.spacingUnitPx else dp(2)
            setPadding(pad, pad, pad, pad)
            clipToOutline = true
        }
        panel = box
        val setup = WorkflowSetup.prefs(camera).all
        fun option(key: String) = setup[key] as? Boolean ?: true
        fun shown(index: Int) = option("tools.show." + (index + 1))
        val pinnedTitle = preferences.getString("pinned_tool", null)
        val pinnedTool = tools.firstOrNull { it.title == pinnedTitle }?.takeIf { option("tools.pinned") && shown(tools.indexOf(it)) }
        if (!list) {
            val launcher = button("$caption ▾", "numbered_tools_touch") { reveal(true) }
            if (pinnedTool != null) {
                val name = pinnedTool.title.substringAfter(" • ", pinnedTool.title)
                launcher.text = "$caption ▾\nHold for $name"
                launcher.maxLines = 2
                launcher.ellipsize = android.text.TextUtils.TruncateAt.END
                launcher.contentDescription = "$caption. Hold to open $name"
                androidx.core.view.ViewCompat.replaceAccessibilityAction(launcher,
                    androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
                    "Open pinned tool: $name") { view, _ -> view.performLongClick() }
                launcher.setOnLongClickListener {
                    reveal(true)
                    panel?.let { showControls(it, pinnedTool.title, pinnedTool.controls) }
                    true
                }
            }
            box.addView(launcher)
        } else {
            val header = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL }
            header.addView(button("$caption ▴", "numbered_tools_close", ::close), LinearLayout.LayoutParams(0, -2, 1f))
            header.addView(button("?", "numbered_tools_coach") {
                val coach = tuckedCoach ?: camera.window.decorView.findViewWithTag<View>("du.live.coach")
                close()
                coach?.performClick()
            }.apply { gravity = Gravity.CENTER; contentDescription = "Live Coach" }, LinearLayout.LayoutParams(dp(48), dp(48)))
            box.addView(header)
            val items = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL }
            val categories = LinearLayout(camera)
            val rail = HorizontalScrollView(camera).apply {
                isHorizontalScrollBarEnabled = false
                addView(categories)
            }
            if(camera.mainVision101()!=null){
                items.addView(button("Main Controls","tools_main103"){
                    close()
                    camera.mainVision101()?.quick?.open()
                }.apply{
                    contentDescription="Main Controls. Looks, Capture, Quick, Quality, Layout, Live Coach and Health. Hold for clean view."
                    setOnLongClickListener{close();camera.clean14();true}
                }, LinearLayout.LayoutParams(-1,-2))
            }
            items.addView(rail)
            items.addView(button("Camera profiles and take checks","profiles53") {timer?.stop();Capture53.show(camera,camera.part10CameraPage())})
            items.addView(button("Customize tool menu","numbered_tools_customize") {
                timer?.stop()
                NumberedToolSetup.show(camera) { reveal(true) }
            })
            items.addView(button("Production run sheet","numbered_tools_run_sheet") {
                close()
                ProductionRunSheet.show(camera,camera.part10CameraPage())
            })
            pinnedTool?.let { tool ->
                val pinned = button("Pinned · " + tool.title.substringAfter(" • ", tool.title), "numbered_tools_pinned") {
                    showControls(box, tool.title, tool.controls)
                }
                items.addView(pinned, LinearLayout.LayoutParams(-1, -2))
            }
            val recentTitle = preferences.getString("recent_title", null)
            val previous = tools.indexOfFirst { it.title == recentTitle }
            val recent = tools.getOrNull(previous)?.takeIf { option("tools.resume") && shown(previous) && it != pinnedTool }?.let { tool ->
                button("Resume · " + tool.title.substringAfter(" • ", tool.title), "numbered_tools_resume") {
                    showControls(box, tool.title, tool.controls)
                }.also { items.addView(it, LinearLayout.LayoutParams(-1, -2)) }
            }
            val emptyGroup = WorkflowSetup.title(camera,"No starred tools in this view").also { items.addView(it) }
            val rows = tools.mapIndexed { index, (title, original, status) ->
                button(title.removePrefix("Tool ") + if ((setup["tools.reading." + (index+1)] as? Boolean) ?: option("tools.status")) "\n" + status() else "", "numbered_tool_${index + 1}") {
                    activate(box,index+1,tools[index])
                }.also {
                    if (setup[StudioToolActions.key(index+1)] == true) {
                        it.text=it.text.toString().substringBefore('\n')+"\n↗ "+StudioToolActions.captions[index]
                        it.setOnLongClickListener { showControls(box,title,original); true }
                    }
                    items.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = theme.spacingUnitPx / 2 })
                }
            }
            fun select(next: Group) {
                group = next
                fun includes(i: Int) = if (group == Group.STARRED) setup["tools.star." + (i+1)] == true else group.includes(i+1)
                rows.forEachIndexed { i, row -> row.visibility = if (shown(i) && includes(i)) View.VISIBLE else View.GONE }
                emptyGroup.visibility = if (group == Group.STARRED && rows.none { it.visibility == View.VISIBLE }) View.VISIBLE else View.GONE
                recent?.visibility = if (includes(previous)) View.VISIBLE else View.GONE
                for ((i, kind) in Group.entries.withIndex()) {
                    val tab = categories.getChildAt(i) as Button
                    tab.isSelected = kind == group
                    tab.text = if (tab.isSelected) "✓ ${kind.caption}" else kind.caption
                    if (tab.isSelected) tab.post { rail.scrollTo(tab.left - (rail.width - tab.width) / 2, 0) }
                }
            }
            for (kind in Group.entries) {
                val tab = button(kind.caption, "tool_group_${kind.name}") { select(kind) }.apply {
                    contentDescription = if (kind == Group.ALL) "Show all camera tools" else "Show ${kind.caption} tools"
                    gravity = Gravity.CENTER
                    minWidth = dp(48)
                    minimumWidth = dp(48)
                }
                categories.addView(tab, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(3) })
            }
            select(group)
            box.addView(ScrollView(camera).apply { addView(items) }, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val shutter = root.findViewWithTag<View>("gi4_professional_record_tally")
        box.translationZ = maxOf(shutter?.z ?: 0f, camera.studioPreview().z) + dp(14)
        root.addView(box, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.LEFT))
        root.viewTreeObserver.addOnGlobalLayoutListener(layout)
        place()
        timer = CameraOptionTimeout.watch(box, camera.window, waitForWindowFocus = false, close = ::close)
        back.isEnabled = list
    }

    private fun activate(box:LinearLayout,n:Int,row:CameraToolRow) {
        if (StudioToolActions.execute(camera,n,row,::close)) {
            preferences.edit().putString("recent_title",row.title).apply()
        } else showControls(box,row.title,row.controls)
    }

    private fun showControls(box: LinearLayout, title: String, original: LinearLayout) {
        val controls = original.getChildAt(1) ?: return
        preferences.edit().putString("recent_title", title).apply()
        val visibility = controls.visibility
        val alpha = controls.alpha
        val offset = controls.translationY
        original.removeView(controls)
        controls.animate().cancel()
        controls.visibility = View.VISIBLE
        controls.alpha = 1f
        controls.translationY = 0f
        val scroll = ScrollView(camera).apply { addView(controls) }
        restore = {
            scroll.removeView(controls)
            controls.visibility = visibility
            controls.alpha = alpha
            controls.translationY = offset
            original.addView(controls, 1)
        }
        box.removeAllViews()
        val navigation = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL }
        navigation.addView(button("‹  " + title, "numbered_tool_back") { reveal(true) }, LinearLayout.LayoutParams(0, -2, 1f))
        val pin = button("Pin", "numbered_tool_pin")
        fun showPin(pinned: Boolean) {
            pin.isSelected = pinned
            pin.text = if (pinned) "Unpin" else "Pin"
            pin.contentDescription = if (pinned) "Unpin $title" else "Pin $title to top of tools"
        }
        showPin(preferences.getString("pinned_tool", null) == title)
        pin.setOnClickListener {
            CameraButtonSetup.feedback(pin)
            val shouldPin = !pin.isSelected
            preferences.edit().putString("pinned_tool", if (shouldPin) title else null).apply()
            showPin(shouldPin)
        }
        navigation.addView(pin, LinearLayout.LayoutParams(-2, -2))
        val index = tools.indexOfFirst { it.title == title }
        if (index >= 0) navigation.addView(button("Options","numbered_tool_options") {
            timer?.stop()
            NumberedToolSetup.detail(camera,index+1) { reveal(true) }
        })
        box.addView(navigation)
        box.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun place() {
        val view = panel ?: return
        val area = bounds()
        if (area == null || area.width() < dp(48) || area.height() < dp(48)) {
            view.visibility = View.INVISIBLE
            return
        }
        val decor = camera.window.decorView
        val tags = CameraControlSpace.fixedControls + if (expanded) emptyList() else listOf("du.live.coach")
        val subjects=decor.findViewWithTag<DevelopUgandaDirectorOverlayView>("gi6_optional_camera_director")?.subjectRectsIn(root).orEmpty()
        val obstacles = ((tags+listOf("is17_pill","is17_bubble","is18_mini","capture60","m4_console")).mapNotNull { CameraControlSpace.rect(root, decor.findViewWithTag<View>(it)) }+subjects)
            .onEach { it.inset(-dp(4), -dp(4)) }
        val wide = area.width() >= dp(600)
        val width = if (expanded) {
            if (wide) minOf(dp(376), area.width() * 2 / 5) else minOf(dp(340), area.width())
        } else minOf(dp(158), area.width())
        val target = CameraControlSpace.slot(area, obstacles, listOf(width, minOf(width, dp(if (expanded) 208 else 116))),
            if (expanded) minOf(dp(490), area.height()) else dp(54), dp(if (expanded) 108 else 48),
            Camera65Layout.hand(camera) == "Right")
        if (target == null) { view.visibility = View.INVISIBLE; return }
        view.visibility = View.VISIBLE
        val lp = view.layoutParams as FrameLayout.LayoutParams
        if (lp.width != target.width() || lp.height != target.height() || lp.leftMargin != target.left || lp.topMargin != target.top) {
            lp.width = target.width(); lp.height = target.height()
            lp.leftMargin = target.left; lp.topMargin = target.top
            view.layoutParams = lp
        }
    }
}
