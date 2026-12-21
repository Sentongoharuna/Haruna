package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import androidx.window.layout.WindowMetricsCalculator
import java.util.WeakHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One presentation-only window source for phones, foldables, tablets and
 * resizable app windows. CameraX, RootEncoder, exposure and saved media are
 * intentionally not referenced here.
 */
object DevelopUgandaResponsiveDeviceLayout {
    enum class Preference { AUTO, ORDINARY_PHONE, FOLDABLE }
    enum class ControlPane { AUTO, LEFT, RIGHT }
    enum class Resolved { ORDINARY_PHONE, FOLDABLE }
    enum class WidthClass { COMPACT, MEDIUM, EXPANDED, LARGE, EXTRA_LARGE }
    enum class HeightClass { COMPACT, MEDIUM, EXPANDED }
    enum class FoldAxis { NONE, VERTICAL, HORIZONTAL }
    enum class Posture { NONE, FLAT, BOOK, TABLETOP }

    data class WindowState(
        val bounds: Rect,
        val widthDp: Int,
        val heightDp: Int,
        val widthClass: WidthClass,
        val heightClass: HeightClass,
        val resolved: Resolved,
        val foldBounds: Rect? = null,
        val foldAxis: FoldAxis = FoldAxis.NONE,
        val posture: Posture = Posture.NONE,
        val isSeparating: Boolean = false,
        val isOccluding: Boolean = false,
    ) {
        val hasPhysicalFold: Boolean get() = foldBounds != null
        val supportsTwoPane: Boolean
            get() = resolved == Resolved.FOLDABLE &&
                widthClass != WidthClass.COMPACT &&
                heightClass != HeightClass.COMPACT
    }

    fun interface Observation { fun close() }

    private data class FoldSnapshot(
        val bounds: Rect,
        val axis: FoldAxis,
        val posture: Posture,
        val separating: Boolean,
        val occluding: Boolean,
    )

    private class WindowSession {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val listeners = linkedMapOf<Long, (WindowState) -> Unit>()
        var job: Job? = null
        var lastState: WindowState? = null
    }

    private const val PREFS = "develop_uganda_camera_display_layout"
    private const val KEY_LAYOUT = "layout"
    private const val KEY_CONTROL_PANE = "control_pane"
    private const val MEDIUM_WIDTH_DP = 600
    private const val EXPANDED_WIDTH_DP = 840
    private const val LARGE_WIDTH_DP = 1200
    private const val EXTRA_LARGE_WIDTH_DP = 1600
    private const val MEDIUM_HEIGHT_DP = 480
    private const val EXPANDED_HEIGHT_DP = 900
    private val folds = WeakHashMap<Activity, FoldSnapshot?>()
    private val sessions = WeakHashMap<Activity, WindowSession>()
    private var nextObservationId = 0L

    fun selected(context: Context): Preference {
        val stored = context.duSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAYOUT, Preference.AUTO.name)
        return runCatching { Preference.valueOf(stored.orEmpty()) }
            .getOrDefault(Preference.AUTO)
    }

    fun save(context: Context, preference: Preference) {
        context.duSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAYOUT, preference.name)
            .apply()
        context.findActivity()?.let { notifyObservers(it, force = true) }
    }

    fun selectedControlPane(context: Context): ControlPane {
        val stored = context.duSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CONTROL_PANE, ControlPane.AUTO.name)
        return runCatching { ControlPane.valueOf(stored.orEmpty()) }
            .getOrDefault(ControlPane.AUTO)
    }

    fun saveControlPane(context: Context, pane: ControlPane) {
        context.duSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONTROL_PANE, pane.name)
            .apply()
        context.findActivity()?.let { notifyObservers(it, force = true) }
    }

    fun widthClass(widthDp: Int): WidthClass = when {
        widthDp < MEDIUM_WIDTH_DP -> WidthClass.COMPACT
        widthDp < EXPANDED_WIDTH_DP -> WidthClass.MEDIUM
        widthDp < LARGE_WIDTH_DP -> WidthClass.EXPANDED
        widthDp < EXTRA_LARGE_WIDTH_DP -> WidthClass.LARGE
        else -> WidthClass.EXTRA_LARGE
    }

    fun heightClass(heightDp: Int): HeightClass = when {
        heightDp < MEDIUM_HEIGHT_DP -> HeightClass.COMPACT
        heightDp < EXPANDED_HEIGHT_DP -> HeightClass.MEDIUM
        else -> HeightClass.EXPANDED
    }

    fun resolve(context: Context): Resolved = when (context) {
        is Activity -> state(context).resolved
        else -> {
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val configuration = context.resources.configuration
            val widthDp = configuration.screenWidthDp.takeIf { it > 0 }
                ?: (context.resources.displayMetrics.widthPixels / density).roundToInt()
            val heightDp = configuration.screenHeightDp.takeIf { it > 0 }
                ?: (context.resources.displayMetrics.heightPixels / density).roundToInt()
            resolveForBounds(selected(context), widthDp, heightDp)
        }
    }

    /** Deterministic fallback used by the device gate and non-Activity contexts. */
    fun resolveForBounds(
        preference: Preference,
        screenWidthDp: Int,
        screenHeightDp: Int,
        physicalFoldPresent: Boolean = false,
    ): Resolved = when (preference) {
        Preference.ORDINARY_PHONE -> Resolved.ORDINARY_PHONE
        Preference.FOLDABLE -> Resolved.FOLDABLE
        Preference.AUTO -> if (
            physicalFoldPresent ||
            (screenWidthDp >= MEDIUM_WIDTH_DP && screenHeightDp >= MEDIUM_HEIGHT_DP)
        ) Resolved.FOLDABLE else Resolved.ORDINARY_PHONE
    }

    fun state(activity: Activity): WindowState {
        val bounds = runCatching {
            WindowMetricsCalculator.getOrCreate()
                .computeCurrentWindowMetrics(activity)
                .bounds
        }.getOrElse {
            Rect(
                0,
                0,
                activity.resources.displayMetrics.widthPixels,
                activity.resources.displayMetrics.heightPixels,
            )
        }
        val density = activity.resources.displayMetrics.density.coerceAtLeast(1f)
        val widthDp = (bounds.width() / density).roundToInt().coerceAtLeast(1)
        val heightDp = (bounds.height() / density).roundToInt().coerceAtLeast(1)
        val fold = synchronized(folds) { folds[activity] }
        return WindowState(
            bounds = Rect(bounds),
            widthDp = widthDp,
            heightDp = heightDp,
            widthClass = widthClass(widthDp),
            heightClass = heightClass(heightDp),
            resolved = resolveForBounds(selected(activity), widthDp, heightDp, fold != null),
            foldBounds = fold?.bounds?.let { Rect(it) },
            foldAxis = fold?.axis ?: FoldAxis.NONE,
            posture = fold?.posture ?: Posture.NONE,
            isSeparating = fold?.separating == true,
            isOccluding = fold?.occluding == true,
        )
    }

    /** Observe physical posture without restarting a camera activity. */
    fun observe(activity: Activity, onChanged: (WindowState) -> Unit): Observation {
        var jobToStart: Job? = null
        val session: WindowSession
        val observationId: Long
        synchronized(sessions) {
            session = sessions.getOrPut(activity) { WindowSession() }
            observationId = ++nextObservationId
            session.listeners[observationId] = onChanged
            if (session.job == null) {
                val created = session.scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        WindowInfoTracker.getOrCreate(activity)
                            .windowLayoutInfo(activity)
                            .collect { info ->
                                synchronized(folds) { folds[activity] = foldSnapshot(info) }
                                notifyObservers(activity)
                            }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Throwable) {
                        // The metrics fallback remains truthful; no hinge is invented.
                        runCatching {
                            DevelopUgandaV28012RuntimeGuard.recordUiFault(
                                activity,
                                "ADAPTIVE WINDOW",
                                failure,
                            )
                        }
                        synchronized(folds) { folds.remove(activity) }
                        notifyObservers(activity, force = true)
                    } finally {
                        synchronized(sessions) {
                            if (sessions[activity] === session) session.job = null
                        }
                    }
                }
                session.job = created
                jobToStart = created
            }
        }
        jobToStart?.start()
        var closed = false
        activity.window.decorView.post {
            if (!closed) deliver(activity, onChanged, state(activity))
        }
        return Observation {
            if (!closed) {
                closed = true
                var abandoned: WindowSession? = null
                synchronized(sessions) {
                    val active = sessions[activity]
                    active?.listeners?.remove(observationId)
                    if (active != null && active.listeners.isEmpty()) {
                        sessions.remove(activity)
                        abandoned = active
                    }
                }
                if (abandoned != null) {
                    abandoned?.job?.cancel()
                    abandoned?.scope?.cancel()
                    synchronized(folds) { folds.remove(activity) }
                }
            }
        }
    }

    private fun notifyObservers(activity: Activity, force: Boolean = false) {
        activity.window.decorView.post {
            val next = state(activity)
            val callbacks = synchronized(sessions) {
                val session = sessions[activity] ?: return@synchronized emptyList()
                if (!force && session.lastState == next) {
                    emptyList()
                } else {
                    session.lastState = next
                    session.listeners.values.toList()
                }
            }
            callbacks.forEach { deliver(activity, it, next) }
        }
    }

    private fun deliver(activity: Activity, callback: (WindowState) -> Unit, next: WindowState) {
        runCatching { callback(next) }.onFailure { failure ->
            runCatching {
                DevelopUgandaV28012RuntimeGuard.recordUiFault(
                    activity,
                    "ADAPTIVE WINDOW LISTENER",
                    failure,
                )
            }
        }
    }

    internal fun activeWindowCollectorCount(activity: Activity): Int = synchronized(sessions) {
        if (sessions[activity]?.job?.isActive == true) 1 else 0
    }

    internal fun activeWindowListenerCount(activity: Activity): Int = synchronized(sessions) {
        sessions[activity]?.listeners?.size ?: 0
    }

    private fun foldSnapshot(info: WindowLayoutInfo): FoldSnapshot? {
        val feature = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
            ?: return null
        val axis = when (feature.orientation) {
            FoldingFeature.Orientation.VERTICAL -> FoldAxis.VERTICAL
            FoldingFeature.Orientation.HORIZONTAL -> FoldAxis.HORIZONTAL
            else -> FoldAxis.NONE
        }
        val posture = when {
            feature.state == FoldingFeature.State.HALF_OPENED && axis == FoldAxis.VERTICAL -> Posture.BOOK
            feature.state == FoldingFeature.State.HALF_OPENED && axis == FoldAxis.HORIZONTAL -> Posture.TABLETOP
            else -> Posture.FLAT
        }
        return FoldSnapshot(
            bounds = Rect(feature.bounds),
            axis = axis,
            posture = posture,
            separating = feature.isSeparating,
            occluding = feature.occlusionType == FoldingFeature.OcclusionType.FULL,
        )
    }

    fun summary(context: Context): String {
        val chosen = selected(context)
        val current = (context as? Activity)?.let(::state)
        val resolved = current?.resolved ?: resolve(context)
        val chosenLabel = when (chosen) {
            Preference.AUTO -> "AUTO"
            Preference.ORDINARY_PHONE -> "PHONE"
            Preference.FOLDABLE -> "FOLD / WIDE"
        }
        val resolvedLabel = when (resolved) {
            Resolved.ORDINARY_PHONE -> "PHONE"
            Resolved.FOLDABLE -> current?.posture?.takeIf { it != Posture.NONE }?.name ?: "WIDE"
        }
        val selection = if (chosen == Preference.AUTO) "$chosenLabel→$resolvedLabel" else resolvedLabel
        return current?.let { "$selection • ${it.widthDp}×${it.heightDp}DP" } ?: selection
    }

    fun controlPaneSummary(context: Context): String = when (selectedControlPane(context)) {
        ControlPane.AUTO -> "AUTO"
        ControlPane.LEFT -> "LEFT"
        ControlPane.RIGHT -> "RIGHT"
    }

    fun diagnosticSummary(activity: Activity): String {
        val current = state(activity)
        val hinge = current.foldBounds?.let { "${it.width()}×${it.height()}PX" } ?: "NONE"
        return "WINDOW ${current.widthDp}×${current.heightDp}DP • " +
            "${current.widthClass.name}/${current.heightClass.name} • " +
            "${current.posture.name} • HINGE $hinge • HUD ${controlPaneSummary(activity)}"
    }

    fun showChooser(
        activity: AppCompatActivity,
        page: DevelopUgandaCameraPage? = null,
        onChanged: () -> Unit = {},
    ) {
        val choices = arrayOf(
            "AUTO • WINDOW + HINGE AWARE",
            "ORDINARY PHONE • SINGLE WORKSPACE",
            "FOLD / WIDE • ADAPTIVE WORKSPACE",
        )
        val values = Preference.values()
        var pending = selected(activity)
        val dialog = AlertDialog.Builder(activity)
            .setTitle("DISPLAY LAYOUT")
            .setMessage(
                "AUTO follows the active app window and a real fold/hinge when present. " +
                    "A folded outer screen stays compact; an open inner screen, tablet or wide " +
                    "resizable window gains pane-safe controls. Book and tabletop postures keep " +
                    "controls away from the fold. A real separating or occluding hinge remains " +
                    "a safety boundary for every choice.\n\nThis changes screen layout only. Camera " +
                    "capture, exposure and saved files are unchanged.",
            )
            .setSingleChoiceItems(choices, pending.ordinal) { _, which -> pending = values[which] }
            .setPositiveButton("APPLY") { _, _ ->
                save(activity, pending)
                onChanged()
            }
            .setNegativeButton("CANCEL", null)
            .setNeutralButton("HUD PANE") { _, _ ->
                showControlPaneChooser(activity, page, onChanged)
            }
            .create()
        DevelopUgandaDialogStyler.show(dialog, page)
    }

    fun showControlPaneChooser(
        activity: AppCompatActivity,
        page: DevelopUgandaCameraPage? = null,
        onChanged: () -> Unit = {},
    ) {
        val choices = arrayOf(
            "AUTO • USE THE SAFEST / LARGEST PANE",
            "LEFT • KEEP HUD CONTROLS ON THE LEFT PANE",
            "RIGHT • KEEP HUD CONTROLS ON THE RIGHT PANE",
        )
        val values = ControlPane.values()
        var pending = selectedControlPane(activity)
        val dialog = AlertDialog.Builder(activity)
            .setTitle("FOLD HUD PANE")
            .setMessage(
                "Choose where camera status and operator controls sit on an open Fold or wide " +
                    "workspace. A physical hinge always remains empty. Ordinary phone layouts " +
                    "stay full width. This changes presentation only.",
            )
            .setSingleChoiceItems(choices, pending.ordinal) { _, which -> pending = values[which] }
            .setPositiveButton("APPLY") { _, _ ->
                saveControlPane(activity, pending)
                onChanged()
            }
            .setNegativeButton("CANCEL", null)
            .create()
        DevelopUgandaDialogStyler.show(dialog, page)
    }

    private fun useRightPane(
        activity: Activity,
        fold: Rect,
        originX: Int,
        totalWidth: Int,
        minimumPaneWidth: Int,
    ): Boolean {
        val splitStart = (fold.left - originX).coerceIn(0, totalWidth)
        val splitEnd = (fold.right - originX).coerceIn(0, totalWidth)
        val leftWidth = splitStart
        val rightWidth = (totalWidth - splitEnd).coerceAtLeast(0)
        return when (selectedControlPane(activity)) {
            ControlPane.LEFT -> leftWidth < minimumPaneWidth && rightWidth >= minimumPaneWidth
            ControlPane.RIGHT -> rightWidth >= minimumPaneWidth || leftWidth < minimumPaneWidth
            ControlPane.AUTO -> rightWidth >= leftWidth
        }
    }

    private fun prefersRight(activity: Activity): Boolean =
        selectedControlPane(activity) != ControlPane.LEFT

    /** Place the existing deck inside one usable pane; never add preview fill. */
    fun applyDeckGeometry(
        activity: Activity,
        root: FrameLayout,
        deck: ViewGroup,
        windowState: WindowState = state(activity),
    ) {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).roundToInt()
        if ((deck.parent as? View)?.tag == "tabletop_deck_slot") return
        val current = deck.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        current.height = ViewGroup.LayoutParams.WRAP_CONTENT
        current.gravity = Gravity.BOTTOM
        current.leftMargin = 0
        current.rightMargin = 0
        current.bottomMargin = 0

        val edge60=deck.tag in listOf("v237_camera_deck","v237_live_deck") &&
            Pro59.spec(activity).edge!=2 && !windowState.isSeparating && !windowState.isOccluding &&
            windowState.foldAxis!=FoldAxis.HORIZONTAL
        if (edge60 || windowState.resolved == Resolved.ORDINARY_PHONE && !windowState.hasPhysicalFold) {
            current.width = ViewGroup.LayoutParams.MATCH_PARENT
            deck.layoutParams = current
            return
        }

        val screenWidth = root.width.takeIf { it > 0 } ?: windowState.bounds.width()
        val rootLocation = IntArray(2).also(root::getLocationInWindow)
        val fold = windowState.foldBounds
        val edge = dp(12)
        when {
            fold != null && windowState.foldAxis == FoldAxis.VERTICAL -> {
                val splitStart = (fold.left - rootLocation[0]).coerceIn(0, screenWidth)
                val splitEnd = (fold.right - rootLocation[0]).coerceIn(0, screenWidth)
                val leftWidth = splitStart
                val rightWidth = (screenWidth - splitEnd).coerceAtLeast(0)
                val useRight = useRightPane(activity, fold, rootLocation[0], screenWidth, dp(280))
                val paneWidth = (if (useRight) rightWidth else leftWidth).coerceAtLeast(dp(280))
                current.width = minOf(dp(520), (paneWidth - edge * 2).coerceAtLeast(dp(280)))
                current.gravity = Gravity.BOTTOM or (if (useRight) Gravity.END else Gravity.START)
                current.leftMargin = edge
                current.rightMargin = edge
                current.bottomMargin = edge
            }
            fold != null && windowState.foldAxis == FoldAxis.HORIZONTAL -> {
                current.width = (screenWidth - edge * 2).coerceAtLeast(dp(280))
                current.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                current.leftMargin = edge
                current.rightMargin = edge
                current.bottomMargin = edge
            }
            else -> {
                current.width = minOf(dp(520), (screenWidth - edge * 2).coerceAtLeast(dp(280)))
                current.gravity = Gravity.BOTTOM or (if (prefersRight(activity)) Gravity.END else Gravity.START)
                current.leftMargin = edge
                current.rightMargin = edge
                current.bottomMargin = edge
            }
        }
        deck.layoutParams = current
    }

    fun applyStatusGeometry(
        activity: Activity,
        root: FrameLayout,
        strip: ViewGroup,
        windowState: WindowState = state(activity),
    ) {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val lp = strip.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
        lp.gravity = Gravity.TOP or Gravity.START
        lp.leftMargin = 0
        lp.rightMargin = 0
        if ((Pro59.spec(activity).edge!=2 && !windowState.isSeparating && !windowState.isOccluding && strip.tag=="camera_status_lane") ||
            windowState.resolved == Resolved.ORDINARY_PHONE && !windowState.hasPhysicalFold) {
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT
        } else {
            val rootWidth = root.width.takeIf { it > 0 } ?: windowState.bounds.width()
            val location = IntArray(2).also(root::getLocationInWindow)
            val fold = windowState.foldBounds
            val useRight = fold != null && windowState.foldAxis == FoldAxis.VERTICAL &&
                useRightPane(activity, fold, location[0], rootWidth, dp(280))
            val available = if (fold != null && windowState.foldAxis == FoldAxis.VERTICAL) {
                if (useRight) {
                    (rootWidth - (fold.right - location[0]) - dp(12)).coerceAtLeast(dp(280))
                } else {
                    (fold.left - location[0] - dp(12)).coerceAtLeast(dp(280))
                }
            } else (rootWidth - dp(24)).coerceAtLeast(dp(280))
            lp.width = minOf(dp(720), available)
            lp.leftMargin = dp(12)
            lp.rightMargin = dp(12)
            lp.gravity = Gravity.TOP or when {
                fold != null && windowState.foldAxis == FoldAxis.VERTICAL && useRight -> Gravity.END
                fold != null && windowState.foldAxis == FoldAxis.VERTICAL -> Gravity.START
                prefersRight(activity) -> Gravity.END
                else -> Gravity.START
            }
        }
        strip.layoutParams = lp
    }

    fun applyBottomCardGeometry(
        activity: Activity,
        root: FrameLayout,
        card: View,
        windowState: WindowState = state(activity),
    ) {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val lp = card.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
        lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lp.leftMargin = dp(12)
        lp.rightMargin = dp(12)
        lp.bottomMargin = dp(12)
        if (windowState.resolved == Resolved.ORDINARY_PHONE && !windowState.hasPhysicalFold) {
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT
        } else {
            val rootWidth = root.width.takeIf { it > 0 } ?: windowState.bounds.width()
            val location = IntArray(2).also(root::getLocationInWindow)
            val fold = windowState.foldBounds
            if (fold != null && windowState.foldAxis == FoldAxis.VERTICAL) {
                val splitStart = (fold.left - location[0]).coerceIn(0, rootWidth)
                val splitEnd = (fold.right - location[0]).coerceIn(0, rootWidth)
                val leftWidth = splitStart
                val rightWidth = (rootWidth - splitEnd).coerceAtLeast(0)
                val useRight = useRightPane(activity, fold, location[0], rootWidth, dp(280))
                val paneWidth = if (useRight) rightWidth else leftWidth
                lp.width = minOf(dp(620), (paneWidth - dp(24)).coerceAtLeast(dp(280)))
                lp.gravity = Gravity.BOTTOM or (if (useRight) Gravity.END else Gravity.START)
            } else {
                lp.width = minOf(dp(720), (rootWidth - dp(24)).coerceAtLeast(dp(280)))
            }
        }
        card.layoutParams = lp
    }

    /** Keep alert actions and copy inside a single usable pane. */
    fun applyDialogGeometry(dialog: Dialog) {
        val activity = dialog.context.findActivity() ?: return
        dialog.window?.decorView?.post {
            val window = dialog.window ?: return@post
            val current = state(activity)
            val density = activity.resources.displayMetrics.density
            fun dp(value: Int) = (value * density).roundToInt()
            val fold = current.foldBounds
            val attrs = window.attributes
            attrs.gravity = Gravity.TOP or Gravity.START
            val safeInsets = ViewCompat.getRootWindowInsets(activity.window.decorView)?.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime(),
            )
            val safeLeft = safeInsets?.left ?: 0
            val safeTop = safeInsets?.top ?: 0
            val safeRight = current.bounds.width() - (safeInsets?.right ?: 0)
            val safeBottom = current.bounds.height() - (safeInsets?.bottom ?: 0)
            var pane = Rect(safeLeft, safeTop, safeRight, safeBottom)
            if (fold != null && current.foldAxis == FoldAxis.VERTICAL) {
                val left = Rect(safeLeft, safeTop, fold.left.coerceIn(safeLeft, safeRight), safeBottom)
                val right = Rect(fold.right.coerceIn(safeLeft, safeRight), safeTop, safeRight, safeBottom)
                pane = if (useRightPane(activity, fold, 0, current.bounds.width(), dp(280))) right else left
            } else if (fold != null && current.foldAxis == FoldAxis.HORIZONTAL) {
                val top = Rect(safeLeft, safeTop, safeRight, fold.top.coerceIn(safeTop, safeBottom))
                val bottom = Rect(safeLeft, fold.bottom.coerceIn(safeTop, safeBottom), safeRight, safeBottom)
                pane = if (bottom.height() >= top.height()) bottom else top
            }
            val width = minOf(dp(560), (pane.width() - dp(24)).coerceAtLeast(dp(280)))
            attrs.x = pane.left + ((pane.width() - width) / 2)
            attrs.y = pane.top + dp(12)
            window.attributes = attrs
            val measuredHeight = window.decorView.measuredHeight.takeIf { it > 0 }
                ?: WindowManager.LayoutParams.WRAP_CONTENT
            val safeHeight = if (measuredHeight == WindowManager.LayoutParams.WRAP_CONTENT) {
                measuredHeight
            } else {
                minOf(measuredHeight, (pane.height() - dp(24)).coerceAtLeast(dp(240)))
            }
            window.setLayout(width, safeHeight)
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
