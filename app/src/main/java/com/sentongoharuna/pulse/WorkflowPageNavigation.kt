package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Rect
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView

internal object WorkflowPageNavigation {
    fun bar(
        context: Context,
        scroll: ScrollView,
        sections: List<Pair<String, View>>,
        beforeJump: () -> Unit = {}
    ): View {
        val theme = DevelopUgandaFivemods8Theme
        val row = LinearLayout(context).apply {
            setPadding(theme.spacingUnitPx, 0, theme.spacingUnitPx, 0)
        }
        val rail = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            contentDescription = "Page sections"
            setBackgroundColor(theme.surface)
            addView(row)
            if (sections.isEmpty()) visibility = View.GONE
        }
        val buttons = mutableListOf<Button>()
        val markers = mutableListOf<View>()
        val bounds = Rect()
        var current = -1
        fun select(index: Int) {
            if (index == current || index !in buttons.indices) return
            current = index
            buttons.forEachIndexed { i, button ->
                button.isSelected = i == index
                markers[i].visibility = if (i == index && InterfaceSkin.active(context).tab!="Outline") View.VISIBLE else View.INVISIBLE
            }
            if (rail.width == 0 || row.childCount <= index) return
            val slot = row.getChildAt(index)
            if (rail.width > 0 && (slot.left < rail.scrollX || slot.right > rail.scrollX + rail.width)) {
                rail.scrollTo(slot.left - (rail.width - slot.width) / 2, 0)
            }
        }
        fun top(section: View): Int {
            if (section === scroll) return 0
            section.getDrawingRect(bounds)
            scroll.offsetDescendantRectToMyCoords(section, bounds)
            return bounds.top.coerceAtLeast(0)
        }
        fun follow() {
            val threshold = scroll.scrollY + theme.spacingUnitPx
            var nearest = -1
            var index = 0
            for ((i, entry) in sections.withIndex()) {
                val section = entry.second
                if (!section.isShown) continue
                val y = top(section)
                if (y <= threshold && y > nearest) {
                    nearest = y
                    index = i
                }
            }
            select(index)
        }
        sections.forEachIndexed { index, (title, section) ->
            val button = Button(context).apply {
                text = title
                tag = "studio_section_tab"
                contentDescription = "Jump to $title"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                minimumWidth = 0
                setOnClickListener {
                    WorkflowTouch.action(this)
                    beforeJump()
                    scroll.post {
                        if (section !== scroll && !section.isShown) return@post
                        val y = top(section)
                        if (DevelopUgandaMotionPreferences.animationAllowed(context)) scroll.smoothScrollTo(0, y)
                        else scroll.scrollTo(0, y)
                        select(index)
                    }
                }
            }
            val marker = View(context).apply {
                setBackgroundColor(InterfaceSkin.active(context).stage(title))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            buttons += button
            markers += marker
            val slot = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(button, LinearLayout.LayoutParams(-1, -2))
                addView(marker, LinearLayout.LayoutParams(-1, (context.resources.displayMetrics.density * 2).toInt().coerceAtLeast(1)).apply {
                    marginStart = theme.spacingUnitPx
                    marginEnd = theme.spacingUnitPx
                })
            }
            row.addView(slot, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = theme.spacingUnitPx / 2 })
        }
        select(0)
        scroll.setOnScrollChangeListener { _, _, _, _, _ -> follow() }
        scroll.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> follow() }
        if (sections.size < 2) return rail
        val directory = Button(context).apply {
            tag = "studio_section_picker"
            text = "Sections ▾"
            contentDescription = "Choose a page section"
            DevelopUgandaBroadcastPresentation.workflowAction(this)
            setOnClickListener {
                WorkflowTouch.action(this)
                openDirectory(context, sections.map { it.first }, current) { index -> buttons[index].performClick() }
            }
        }
        // On a portrait phone give all seven stages and the directory their own cells.
        // A scroll rail remains available in short landscape windows and other pages.
        val config=context.resources.configuration
        if (context is DevelopUgandaGeneralHubActivity && sections.size==7 &&
            config.screenWidthDp < 760 && config.screenHeightDp >= 520) {
            return StudioTileGrid(context,74,4).apply {
                tag="studio_phone_stages"
                val pad=theme.spacingUnitPx/2
                setPadding(pad,0,pad,0)
                setBackgroundColor(theme.surface)
                for (i in buttons.indices) {
                    val cell=row.getChildAt(0)
                    row.removeViewAt(0)
                    buttons[i].minWidth=0
                    buttons[i].minimumWidth=0
                    addView(cell)
                }
                directory.minWidth=0
                directory.minimumWidth=0
                directory.text="Sections"
                addView(directory)
            }
        }
        return LinearLayout(context).apply {
            gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundColor(theme.surface)
            addView(rail, LinearLayout.LayoutParams(0, -2, 1f))
            addView(directory, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = theme.spacingUnitPx })
        }
    }

    private fun openDirectory(context: Context, names: List<String>, current: Int, jump: (Int) -> Unit) {
        val theme = DevelopUgandaFivemods8Theme
        val gap = theme.spacingUnitPx
        val builder = DevelopUgandaDialogStyler.PageBuilder(context)
        val matches = names.indices.toMutableList()
        val rows = ArrayAdapter<String>(builder.context, android.R.layout.simple_list_item_single_choice,
            ArrayList(names))
        val title = TextView(builder.context).apply {
            text = "Go to section"
            WorkflowMenuStyle.heading(this)
        }
        val search = EditText(builder.context).apply {
            tag = "studio_section_search"
            hint = "Find a section"
            isSingleLine = true
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_GO
            setTextColor(theme.content)
            setHintTextColor(theme.contentDim)
            setPaddingRelative(gap, gap / 2, gap, gap / 2)
            background = DevelopUgandaBroadcastPresentation.workflowPanel(theme.surfaceRaised)
        }
        val empty = TextView(builder.context).apply {
            text = "No matching sections"
            tag = "studio_sections_empty"
            WorkflowMenuStyle.description(this)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            visibility = View.GONE
        }
        val header = LinearLayout(builder.context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(gap * 2, gap, gap * 2, gap)
            isFocusableInTouchMode = true
            addView(title)
            addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = gap })
            addView(empty, LinearLayout.LayoutParams(-1, -2).apply { topMargin = gap })
            requestFocus()
        }
        val dialog = builder.setCustomTitle(header)
            .setSingleChoiceItems(rows, current) { picker, position ->
                picker.dismiss()
                jump(matches[position])
            }
            .setNegativeButton("Close", null)
            .show()
        dialog.window?.clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        search.doAfterTextChanged { entry ->
            val query = entry.toString().trim()
            matches.clear()
            matches.addAll(names.indices.filter { names[it].contains(query, ignoreCase = true) })
            rows.setNotifyOnChange(false)
            rows.clear()
            rows.addAll(matches.map(names::get))
            rows.notifyDataSetChanged()
            dialog.listView.clearChoices()
            val selected = matches.indexOf(current)
            if (selected >= 0) dialog.listView.setItemChecked(selected, true)
            dialog.listView.setSelection(0)
            empty.visibility = if (matches.isEmpty()) View.VISIBLE else View.GONE
        }
        search.setOnEditorActionListener { _, action, _ ->
            if (action == android.view.inputmethod.EditorInfo.IME_ACTION_GO && matches.size == 1) {
                dialog.dismiss()
                jump(matches.single())
                true
            } else false
        }
    }

    fun frame(scroll: ScrollView, bar: View): LinearLayout =
        LinearLayout(scroll.context).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar, LinearLayout.LayoutParams(-1, -2))
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
}
