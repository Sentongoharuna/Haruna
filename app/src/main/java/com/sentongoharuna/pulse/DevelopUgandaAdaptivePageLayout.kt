package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import java.util.IdentityHashMap
import java.util.WeakHashMap
import kotlin.math.roundToInt

/**
 * Shared adaptive composition for non-camera pages. Compact windows retain one
 * readable column. Wide/book windows use two balanced columns. A physical
 * hinge becomes an empty divider instead of sitting under content.
 */
object DevelopUgandaAdaptivePageLayout {
    const val TAG_FULL_SPAN = "du_adaptive_full_span"
    const val TAG_TWO_PANE = "du_adaptive_two_pane"
    private const val TAG_DYNAMIC_GRID = "du_adaptive_dynamic_grid"
    private val dynamicOrder = WeakHashMap<View, Int>()

    private class Binding(
        val activity: Activity,
        val scroll: ScrollView,
        val page: LinearLayout,
        val fullSpanCount: Int,
    ) {
        var original: List<View>? = null
        val originalParams = IdentityHashMap<View, LinearLayout.LayoutParams>()
        var observation: DevelopUgandaResponsiveDeviceLayout.Observation? = null
        var lastState: DevelopUgandaResponsiveDeviceLayout.WindowState? = null
        val basePadding = intArrayOf(scroll.paddingLeft, scroll.paddingTop, scroll.paddingRight, scroll.paddingBottom)
    }

    private val bindings = WeakHashMap<LinearLayout, Binding>()

    fun wrap(
        activity: Activity,
        content: View,
        maxWideDp: Int = 1180,
    ): FrameLayout {
        val frame = FrameLayout(activity).apply {
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        }
        frame.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            ),
        )
        val observation = DevelopUgandaResponsiveDeviceLayout.observe(activity) { state ->
            frame.post {
                val density = activity.resources.displayMetrics.density
                fun dp(value: Int) = (value * density).roundToInt()
                val horizontalFold = state.foldBounds != null &&
                    state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL &&
                    state.isSeparating
                val verticalFold = state.foldBounds != null &&
                    state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL &&
                    state.isSeparating
                var gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                val width = if (
                    state.resolved == DevelopUgandaResponsiveDeviceLayout.Resolved.ORDINARY_PHONE &&
                    !verticalFold && !horizontalFold
                ) {
                    ViewGroup.LayoutParams.MATCH_PARENT
                } else if (verticalFold && state.resolved == DevelopUgandaResponsiveDeviceLayout.Resolved.ORDINARY_PHONE) {
                    val fold = state.foldBounds ?: Rect()
                    val leftWidth = fold.left
                    val rightWidth = state.bounds.width() - fold.right
                    val useRight = rightWidth >= leftWidth
                    gravity = Gravity.TOP or (if (useRight) Gravity.END else Gravity.START)
                    ((if (useRight) rightWidth else leftWidth) - dp(12)).coerceAtLeast(dp(280))
                } else {
                    minOf((state.bounds.width() - dp(24)).coerceAtLeast(dp(280)), dp(maxWideDp))
                }
                content.layoutParams = FrameLayout.LayoutParams(
                    width,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    gravity,
                ).apply {
                    if (horizontalFold) {
                        topMargin = (state.foldBounds?.bottom ?: 0) + dp(8)
                        bottomMargin = dp(8)
                    }
                }
            }
        }
        frame.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = observation.close()
        })
        return frame
    }

    fun attach(
        activity: Activity,
        scroll: ScrollView,
        page: LinearLayout,
        fullSpanCount: Int = 0,
    ) {
        if (synchronized(bindings) { bindings.containsKey(page) }) return
        val binding = Binding(activity, scroll, page, fullSpanCount)
        synchronized(bindings) { bindings[page] = binding }
        binding.observation = DevelopUgandaResponsiveDeviceLayout.observe(activity) { state ->
            page.post { apply(binding, state) }
        }
        page.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                binding.observation?.close()
                binding.observation = null
                synchronized(bindings) { bindings.remove(page) }
            }
        })
    }

    fun filter(page: LinearLayout, query: String, textFor: (View) -> String): Int {
        val binding = synchronized(bindings) { bindings[page] }
        val views = binding?.original ?: (0 until page.childCount).map(page::getChildAt)
        var heading: View? = null
        var wholeSection = false
        var matches = 0
        for (child in views.drop(binding?.fullSpanCount ?: 0)) {
            if (child.tag == "du_section_label") {
                heading = child
                wholeSection = query.isNotBlank() && textFor(child).contains(query, ignoreCase = true)
                child.visibility = if (query.isEmpty()) View.VISIBLE else View.GONE
            } else {
                val show = query.isEmpty() || wholeSection || textFor(child).contains(query, ignoreCase = true)
                child.visibility = if (show) View.VISIBLE else View.GONE
                if (show) {
                    heading?.visibility = View.VISIBLE
                    matches++
                }
            }
        }
        binding?.lastState?.takeIf { it.supportsTwoPane && it.foldBounds == null }?.let { apply(binding, it) }
        return matches
    }

    /** Re-capture a page whose top-level cards were deliberately rebuilt. */
    fun recapture(page: LinearLayout) {
        val binding = synchronized(bindings) { bindings[page] } ?: return
        page.post {
            binding.original = null
            binding.originalParams.clear()
            apply(binding, DevelopUgandaResponsiveDeviceLayout.state(binding.activity))
        }
    }

    /** Replace one stable top-level block even while it is inside a pane wrapper. */
    fun replace(page: LinearLayout, old: View, replacement: View): Boolean {
        val binding = synchronized(bindings) { bindings[page] } ?: return false
        val original = binding.original ?: return false
        val index = original.indexOf(old)
        if (index < 0) return false
        (old.parent as? ViewGroup)?.removeView(old)
        val updated = original.toMutableList().apply { this[index] = replacement }
        val previousParams = binding.originalParams.remove(old)
        binding.originalParams[replacement] = previousParams ?: LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        binding.original = updated
        apply(
            binding,
            binding.lastState ?: DevelopUgandaResponsiveDeviceLayout.state(binding.activity),
        )
        return true
    }

    private fun apply(
        binding: Binding,
        state: DevelopUgandaResponsiveDeviceLayout.WindowState,
    ) {
        val previousScrollY = binding.scroll.scrollY
        val previousFocus = binding.page.findFocus()
        binding.lastState = state
        if (binding.original == null) capture(binding)
        val original = binding.original ?: return
        detachAll(original)
        binding.page.removeAllViews()

        val density = binding.activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val physicalHorizontalFold = state.foldBounds != null &&
            state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL &&
            state.isSeparating
        val physicalVerticalFold = state.foldBounds != null &&
            state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL &&
            state.isSeparating
        val useColumns = state.supportsTwoPane && !physicalHorizontalFold
        val available = (state.bounds.width() - dp(24)).coerceAtLeast(dp(280))
        val maxWidth = if (useColumns) dp(1180) else dp(720)
        var pageGravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        val pageWidth = if (
            state.resolved == DevelopUgandaResponsiveDeviceLayout.Resolved.ORDINARY_PHONE &&
            !physicalVerticalFold && !physicalHorizontalFold
        ) {
            ViewGroup.LayoutParams.MATCH_PARENT
        } else if (physicalVerticalFold && !useColumns) {
            val fold = state.foldBounds ?: Rect()
            val leftWidth = fold.left
            val rightWidth = state.bounds.width() - fold.right
            val useRight = rightWidth >= leftWidth
            pageGravity = Gravity.TOP or (if (useRight) Gravity.END else Gravity.START)
            ((if (useRight) rightWidth else leftWidth) - dp(12)).coerceAtLeast(dp(280))
        } else {
            minOf(available, maxWidth)
        }
        binding.page.layoutParams = FrameLayout.LayoutParams(
            pageWidth,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            pageGravity,
        )

        if (physicalHorizontalFold) {
            val foldBottom = state.foldBounds?.bottom ?: 0
            binding.scroll.setPadding(
                binding.basePadding[0],
                maxOf(binding.basePadding[1], foldBottom + dp(8)),
                binding.basePadding[2],
                binding.basePadding[3],
            )
        } else {
            binding.scroll.setPadding(
                binding.basePadding[0],
                binding.basePadding[1],
                binding.basePadding[2],
                binding.basePadding[3],
            )
        }

        if (!useColumns) {
            original.forEach { child -> binding.page.addView(child, copyParams(binding, child)) }
            restoreOperatorState(binding, previousScrollY, previousFocus)
            return
        }

        val leading = original.take(binding.fullSpanCount.coerceAtMost(original.size))
        leading.forEach { child -> binding.page.addView(child, copyParams(binding, child)) }
        // Keep reading order and align neighbouring card edges on a flat, wide display.
        // Separating folds use their measured left and right regions below.
        if (state.foldBounds == null) {
            val cards = mutableListOf<View>()
            fun flushPair() {
                if (cards.isEmpty()) return
                val row = StudioPairRow(binding.activity).apply {
                    tag = TAG_TWO_PANE
                    isBaselineAligned = false
                    orientation = LinearLayout.HORIZONTAL
                }
                fun cell(child: View?) {
                    val v = child ?: View(binding.activity)
                    row.addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
                cell(cards.first())
                row.addView(View(binding.activity), LinearLayout.LayoutParams(dp(12), 0))
                cell(cards.getOrNull(1))
                val gap = DevelopUgandaFivemods8Theme.spacingUnitPx
                binding.page.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = gap })
                cards.clear()
            }
            for (child in original.drop(leading.size)) {
                if (child.visibility == View.GONE) continue
                if (child.tag == TAG_FULL_SPAN || child.tag == "du_section_label" || child !is ViewGroup) {
                    flushPair()
                    binding.page.addView(child, copyParams(binding, child))
                } else {
                    cards += child
                    if (cards.size == 2) flushPair()
                }
            }
            flushPair()
            restoreOperatorState(binding, previousScrollY, previousFocus)
            return
        }
        val groups = groups(original.drop(leading.size))
        var pending = mutableListOf<Group>()
        fun flush() {
            if (pending.isEmpty()) return
            binding.page.addView(twoPaneRow(binding, pending.toList(), state))
            pending = mutableListOf()
        }
        groups.forEach { group ->
            if (group.fullSpan) {
                flush()
                group.views.forEach { child -> binding.page.addView(child, copyParams(binding, child)) }
            } else {
                pending += group
            }
        }
        flush()
        restoreOperatorState(binding, previousScrollY, previousFocus)
    }

    private fun restoreOperatorState(binding: Binding, previousScrollY: Int, previousFocus: View?) {
        binding.page.post {
            if (previousFocus?.isAttachedToWindow == true) previousFocus.requestFocus()
            val maximum = (binding.page.height - binding.scroll.height).coerceAtLeast(0)
            binding.scroll.scrollTo(0, previousScrollY.coerceIn(0, maximum))
        }
    }

    private data class Group(val views: MutableList<View>, val fullSpan: Boolean)

    private fun groups(views: List<View>): List<Group> {
        val output = mutableListOf<Group>()
        var current: Group? = null
        views.forEach { view ->
            val full = view.tag == TAG_FULL_SPAN
            val section = view.tag == "du_section_label"
            when {
                full -> {
                    current = null
                    output += Group(mutableListOf(view), true)
                }
                section -> {
                    current = Group(mutableListOf(view), false)
                    output += current!!
                }
                current != null -> current!!.views += view
                else -> output += Group(mutableListOf(view), false)
            }
        }
        return output
    }

    private fun twoPaneRow(
        binding: Binding,
        groups: List<Group>,
        state: DevelopUgandaResponsiveDeviceLayout.WindowState,
    ): View {
        val activity = binding.activity
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val row = LinearLayout(activity).apply {
            tag = TAG_TWO_PANE
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val left = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val spacer = View(activity)
        val right = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        var leftScore = 0
        var rightScore = 0
        groups.forEach { group ->
            val wrapper = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                group.views.forEach { child ->
                    addView(child, copyParams(binding, child).apply {
                        width = ViewGroup.LayoutParams.MATCH_PARENT
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                    })
                }
            }
            val score = group.views.sumOf(::estimatedWeight).coerceAtLeast(1)
            if (leftScore <= rightScore) {
                left.addView(wrapper)
                leftScore += score
            } else {
                right.addView(wrapper)
                rightScore += score
            }
        }
        row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(spacer, LinearLayout.LayoutParams(dp(12), 1))
        row.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(6) }
        row.layoutParams = lp

        if (state.foldBounds != null && state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL) {
            row.post {
                val fold = state.foldBounds ?: return@post
                val location = IntArray(2).also(row::getLocationInWindow)
                val leftWidth = (fold.left - location[0]).coerceIn(dp(240), (row.width - dp(240)).coerceAtLeast(dp(240)))
                val rightStart = (fold.right - location[0]).coerceIn(leftWidth, row.width)
                val rightWidth = (row.width - rightStart).coerceAtLeast(dp(240))
                left.layoutParams = LinearLayout.LayoutParams(leftWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
                spacer.layoutParams = LinearLayout.LayoutParams((rightStart - leftWidth).coerceAtLeast(dp(12)), 1)
                right.layoutParams = LinearLayout.LayoutParams(rightWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        }
        return row
    }

    /** Balance Fold panes by rendered content, not merely by card count. */
    private fun estimatedWeight(view: View): Int {
        if (view.measuredHeight > 0) return view.measuredHeight
        return when (view) {
            is android.widget.TextView -> 1 + (view.text?.length ?: 0) / 36
            is ViewGroup -> {
                var total = 1
                for (index in 0 until view.childCount) total += estimatedWeight(view.getChildAt(index))
                total
            }
            else -> 1
        }
    }

    private fun capture(binding: Binding) {
        val views = (0 until binding.page.childCount).map(binding.page::getChildAt)
        binding.original = views
        views.forEach { child ->
            val source = child.layoutParams as? LinearLayout.LayoutParams
            binding.originalParams[child] = if (source != null) {
                LinearLayout.LayoutParams(source)
            } else {
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }
        }
    }

    private fun copyParams(binding: Binding, view: View): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(binding.originalParams[view] ?: LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ))

    private fun detachAll(views: List<View>) {
        views.forEach { view -> (view.parent as? ViewGroup)?.removeView(view) }
    }

    /** Two-column card grid for lists rebuilt at runtime (Vault and Stories). */
    fun rebalanceDynamic(
        activity: Activity,
        host: LinearLayout,
        state: DevelopUgandaResponsiveDeviceLayout.WindowState = DevelopUgandaResponsiveDeviceLayout.state(activity),
    ) {
        val cards = flattenDynamic(host)
        cards.forEachIndexed { index, card -> dynamicOrder[card] = index }
        host.removeAllViews()
        val useGrid = state.supportsTwoPane &&
            state.foldAxis != DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL
        if (!useGrid || cards.size < 2) {
            cards.forEach { host.addView(it) }
            return
        }
        val density = activity.resources.displayMetrics.density
        val gap = (12 * density).roundToInt()
        val row = LinearLayout(activity).apply {
            tag = TAG_DYNAMIC_GRID
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val left = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val right = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        var leftScore = 0
        var rightScore = 0
        cards.forEach { card ->
            val score = estimatedWeight(card).coerceAtLeast(1)
            if (leftScore <= rightScore) {
                left.addView(card)
                leftScore += score
            } else {
                right.addView(card)
                rightScore += score
            }
        }
        row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(View(activity), LinearLayout.LayoutParams(gap, 1))
        row.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        host.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (state.foldBounds != null && state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL) {
            row.post {
                val fold = state.foldBounds ?: return@post
                val location = IntArray(2).also(row::getLocationInWindow)
                val minimum = (240 * density).roundToInt()
                val leftWidth = (fold.left - location[0]).coerceIn(minimum, (row.width - minimum).coerceAtLeast(minimum))
                val rightStart = (fold.right - location[0]).coerceIn(leftWidth, row.width)
                left.layoutParams = LinearLayout.LayoutParams(leftWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
                row.getChildAt(1).layoutParams = LinearLayout.LayoutParams((rightStart - leftWidth).coerceAtLeast(gap), 1)
                right.layoutParams = LinearLayout.LayoutParams((row.width - rightStart).coerceAtLeast(minimum), ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        }
    }

    private fun flattenDynamic(host: LinearLayout): List<View> {
        val direct = (0 until host.childCount).map(host::getChildAt)
        if (direct.size != 1 || direct.firstOrNull()?.tag != TAG_DYNAMIC_GRID) return direct
        val row = direct.first() as? ViewGroup ?: return direct
        val output = mutableListOf<View>()
        listOf(0, 2).forEach { columnIndex ->
            val column = row.getChildAt(columnIndex) as? ViewGroup ?: return@forEach
            for (index in 0 until column.childCount) output += column.getChildAt(index)
        }
        val ordered = output.sortedBy { dynamicOrder[it] ?: cardsIndexInGrid(row, it) }
        ordered.forEach { (it.parent as? ViewGroup)?.removeView(it) }
        return ordered
    }

    private fun cardsIndexInGrid(row: ViewGroup, view: View): Int {
        val left = row.getChildAt(0) as? ViewGroup
        val right = row.getChildAt(2) as? ViewGroup
        val leftIndex = left?.indexOfChild(view) ?: -1
        if (leftIndex >= 0) return leftIndex * 2
        val rightIndex = right?.indexOfChild(view) ?: -1
        return if (rightIndex >= 0) rightIndex * 2 + 1 else Int.MAX_VALUE
    }

    fun attachDynamic(activity: Activity, host: LinearLayout) {
        val observation = DevelopUgandaResponsiveDeviceLayout.observe(activity) { state ->
            host.post { rebalanceDynamic(activity, host, state) }
        }
        host.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = observation.close()
        })
    }

    /** Split the editor viewer and tools by the usable panes. */
    fun attachEditor(
        activity: Activity,
        host: LinearLayout,
        viewer: View,
        controls: View,
    ) {
        val observation = DevelopUgandaResponsiveDeviceLayout.observe(activity) { state ->
            host.post { applyEditor(activity, host, viewer, controls, state) }
        }
        host.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = observation.close()
        })
    }

    /** Adaptive preview/console split for the dedicated RTMPS screen. */
    fun attachPreviewConsole(
        activity: Activity,
        host: LinearLayout,
        preview: View,
        console: View,
    ) {
        val observation = DevelopUgandaResponsiveDeviceLayout.observe(activity) { state ->
            host.post {
                val density = activity.resources.displayMetrics.density
                fun dp(value: Int) = (value * density).roundToInt()
                val physicalVertical = state.foldBounds != null &&
                    state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL
                val splitSideBySide = physicalVertical ||
                    (state.supportsTwoPane && state.foldAxis != DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL)
                host.orientation = if (splitSideBySide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                if (splitSideBySide) {
                    preview.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.35f)
                    console.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.65f).apply {
                        setMargins(dp(8), dp(8), dp(8), dp(8))
                    }
                } else {
                    preview.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
                    console.layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) }
                }
                val fold = state.foldBounds
                if (fold != null && physicalVertical) {
                    host.post {
                        val location = IntArray(2).also(host::getLocationInWindow)
                        val leftWidth = (fold.left - location[0] - dp(4)).coerceAtLeast(dp(240))
                        val rightStart = (fold.right - location[0] + dp(4)).coerceAtMost(host.width - dp(240))
                        preview.layoutParams = LinearLayout.LayoutParams(leftWidth, ViewGroup.LayoutParams.MATCH_PARENT)
                        console.layoutParams = LinearLayout.LayoutParams(
                            (host.width - rightStart).coerceAtLeast(dp(240)),
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ).apply { leftMargin = (rightStart - leftWidth).coerceAtLeast(dp(8)) }
                    }
                } else if (fold != null && state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL) {
                    host.post {
                        val location = IntArray(2).also(host::getLocationInWindow)
                        val topHeight = (fold.top - location[1] - dp(4)).coerceAtLeast(dp(180))
                        val bottomStart = (fold.bottom - location[1] + dp(4)).coerceAtMost(host.height - dp(180))
                        preview.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, topHeight)
                        console.layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (host.height - bottomStart).coerceAtLeast(dp(180)),
                        ).apply { topMargin = (bottomStart - topHeight).coerceAtLeast(dp(8)) }
                    }
                }
            }
        }
        host.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = observation.close()
        })
    }

    private fun applyEditor(
        activity: Activity,
        host: LinearLayout,
        viewer: View,
        controls: View,
        state: DevelopUgandaResponsiveDeviceLayout.WindowState,
    ) {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val shortLandscape = state.foldBounds == null && state.widthDp > state.heightDp && state.heightDp < 480
        host.orientation = if (shortLandscape) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        viewer.layoutParams = if (shortLandscape) LinearLayout.LayoutParams(0, -1, .58f) else LinearLayout.LayoutParams(-1, 0, .58f)
        controls.layoutParams = if (shortLandscape) LinearLayout.LayoutParams(0, -1, .42f) else LinearLayout.LayoutParams(-1, 0, .42f)
        val fold = state.foldBounds ?: return
        host.post {
            val location = IntArray(2).also(host::getLocationInWindow)
            if (state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL) {
                val topHeight = (fold.top - location[1] - dp(6)).coerceAtLeast(dp(180))
                val bottomStart = (fold.bottom - location[1] + dp(6)).coerceAtMost(host.height - dp(180))
                viewer.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, topHeight)
                controls.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (host.height - bottomStart).coerceAtLeast(dp(180))).apply {
                    topMargin = (bottomStart - topHeight).coerceAtLeast(dp(12))
                }
            }
        }
    }
}
