package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Rect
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
                markers[i].visibility = if (i == index) View.VISIBLE else View.INVISIBLE
            }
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
                setBackgroundColor(theme.accent)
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
                val names = sections.map { it.first }.toTypedArray()
                DevelopUgandaDialogStyler.PageBuilder(context)
                    .setTitle("Go to section")
                    .setSingleChoiceItems(names, current) { dialog, index ->
                        dialog.dismiss()
                        buttons[index].performClick()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
        }
        return LinearLayout(context).apply {
            gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundColor(theme.surface)
            addView(rail, LinearLayout.LayoutParams(0, -2, 1f))
            addView(directory, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = theme.spacingUnitPx })
        }
    }

    fun frame(scroll: ScrollView, bar: View): LinearLayout =
        LinearLayout(scroll.context).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar, LinearLayout.LayoutParams(-1, -2))
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
}
