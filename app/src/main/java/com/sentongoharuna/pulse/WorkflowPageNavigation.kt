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
        sections.forEach { (title, section) ->
            Button(context).apply {
                text = title
                contentDescription = "Jump to $title"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                minimumWidth = 0
                setOnClickListener {
                    WorkflowTouch.action(this)
                    beforeJump()
                    scroll.post {
                        if (section !== scroll && !section.isShown) return@post
                        val target = Rect()
                        section.getDrawingRect(target)
                        if (section !== scroll) scroll.offsetDescendantRectToMyCoords(section, target)
                        val y = if (section === scroll) 0 else target.top.coerceAtLeast(0)
                        if (DevelopUgandaMotionPreferences.animationAllowed(context)) scroll.smoothScrollTo(0, y)
                        else scroll.scrollTo(0, y)
                    }
                }
                row.addView(this, LinearLayout.LayoutParams(-2, -2).apply {
                    marginEnd = theme.spacingUnitPx / 2
                })
            }
        }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            contentDescription = "Page sections"
            setBackgroundColor(theme.surface)
            addView(row)
            if (sections.isEmpty()) visibility = View.GONE
        }
    }

    fun frame(scroll: ScrollView, bar: View): LinearLayout =
        LinearLayout(scroll.context).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar, LinearLayout.LayoutParams(-1, -2))
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
}
