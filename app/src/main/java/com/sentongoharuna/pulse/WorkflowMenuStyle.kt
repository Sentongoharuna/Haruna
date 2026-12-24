package com.sentongoharuna.pulse

import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.view.Gravity
import android.widget.ListView
import android.widget.TextView
import androidx.core.view.ViewCompat
import java.util.WeakHashMap

internal object WorkflowMenuStyle {
    private val theme get() = DevelopUgandaFivemods8Theme

    fun heading(view: TextView, compact: Boolean = false) {
        theme.applyTypeScale(view, if (compact) 16f else 20f)
        view.typeface = Typeface.DEFAULT_BOLD
        view.setTextColor(theme.content)
        if(Island89.on(view.context)&&!CameraPreviewStyle.cameraContext(view.context)){
            view.background=Island89.header(view.context)
            view.setTextColor(ice76);view.pad76(14,7)
        }
        ViewCompat.setAccessibilityHeading(view, true)
        Finish11.heading(view)
    }

    fun description(view: TextView, compact: Boolean = false) {
        theme.applyTypeScale(view, if (compact) 13f else 14f)
        view.setTextColor(theme.contentDim)
        view.setLineSpacing(0f, 1.12f)
        Finish11.menuText(view)
    }

    fun label(view: TextView, title: String, value: String, numberAccent: Int? = null) {
        theme.applyTypeScale(view, 14f)
        view.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        val caption = if (value.isEmpty()) title else "$title\n$value"
        if (CameraPreviewStyle.cameraContext(view.context)) {
            view.text = SpannableString(caption).apply {
                if (value.isNotEmpty()) setSpan(RelativeSizeSpan(.86f), title.length + 1, length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            CameraPreviewStyle.readable(view)
            return
        }
        view.text = SpannableString(caption).apply {
            val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            setSpan(StyleSpan(Typeface.BOLD), 0, title.length, flags)
            if (numberAccent != null && title.length >= 2) {
                setSpan(TypefaceSpan("monospace"), 0, 2, flags)
                setSpan(ForegroundColorSpan(numberAccent), 0, 2, flags)
            }
            if (value.isNotEmpty()) {
                setSpan(ForegroundColorSpan(theme.contentDim), title.length + 1, length, flags)
                setSpan(RelativeSizeSpan(.86f), title.length + 1, length, flags)
            }
        }
    }

    /** ListView remains the owner of check marks, scrolling, keyboard navigation and row selection. */
    fun choices(list: ListView?, accent: Int) {
        if (list == null) return
        val styled = WeakHashMap<TextView, Boolean>()
        val gap = theme.spacingUnitPx / 2
        list.divider = ColorDrawable(android.graphics.Color.TRANSPARENT)
        list.dividerHeight = gap
        fun refresh() {
            for (index in 0 until list.childCount) {
                val item = list.getChildAt(index) as? TextView ?: continue
                if (styled.put(item, true) != null) continue
                val start = item.paddingStart
                val end = item.paddingEnd
                val top = item.paddingTop
                val bottom = item.paddingBottom
                val focusable = item.isFocusable
                DevelopUgandaBroadcastPresentation.workflowAction(item, accent = accent)
                WorkflowTouch.bind(item, WorkflowTouch.Group.SETTINGS)
                item.isFocusable = focusable
                theme.applyTypeScale(item, 14f)
                if(Glass93.on(item.context)){
                    Finish09.type(item)
                    item.minHeight=item.context.dp76(48)
                    item.maxLines=5
                    Finish11.action(item,item.isSelected)
                }
                item.setPaddingRelative(maxOf(start, theme.spacingUnitPx), maxOf(top, gap),
                    maxOf(end, theme.spacingUnitPx), maxOf(bottom, gap))
            }
        }
        list.viewTreeObserver.addOnGlobalLayoutListener { refresh() }
        refresh()
    }
}
