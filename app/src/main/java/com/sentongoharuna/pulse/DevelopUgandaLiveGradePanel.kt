package com.sentongoharuna.pulse

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import java.util.Locale

/**
 * V235 Uganda LUT Mixer Pro.
 *
 * Operator-only live grading:
 * - original CameraX MP4 remains untouched
 * - authored Uganda Scene palette controls remain 0–200%
 * - six plain-language colors are added to every LUT, also 0–200%
 * - HOLD ORIGINAL gives instant comparison
 * - final COLOR_MASTER uses the real tuned 17^3 Media3 LUT
 */
object DevelopUgandaLiveGradePanel {

    private const val TAG = "develop_uganda_v235_live_grade_panel"

    fun attach(
        activity: AppCompatActivity,
        root: FrameLayout,
        previewView: PreviewView,
        scopeProvider: () -> String,
        hintProvider: () -> String
    ) {
        if (root.findViewWithTag<View>(TAG) != null) {
            return
        }

        Controller(
            activity,
            root,
            previewView,
            scopeProvider,
            hintProvider
        ).attach()
    }

    private class Controller(
        private val activity: AppCompatActivity,
        private val root: FrameLayout,
        private val previewView: PreviewView,
        private val scopeProvider: () -> String,
        private val hintProvider: () -> String
    ) {
        private val handler = Handler(Looper.getMainLooper())
        private var bypass = false
        private var timer: CameraOptionTimeout? = null
        private var expanded = false
        private var loading = false
        private var lastSignature = ""

        private lateinit var chip: Button
        private lateinit var card: LinearLayout
        private lateinit var active: TextView
        private lateinit var masterLabel: TextView
        private lateinit var masterSeek: SeekBar
        private lateinit var scenePaletteHost: LinearLayout
        private lateinit var everydayHost: LinearLayout
        private lateinit var lookButton: Button
        private lateinit var compareButton: Button

        private val refreshRunnable =
            object : Runnable {
                override fun run() {
                    if (activity.isFinishing || activity.isDestroyed) {
                        return
                    }

                    refreshIfNeeded()
                    handler.postDelayed(this, 650L)
                }
            }

        fun attach() {
            previewView.implementationMode =
                PreviewView.ImplementationMode.COMPATIBLE

            buildChip()
            buildCard()
            applyNow()
            refreshUi(force = true)
            handler.postDelayed(refreshRunnable, 650L)
        }

        private fun buildChip() {
            chip = FinderKey(activity).apply {
                tag = TAG
                visibility = View.VISIBLE
                text = "LUT • 0%\nRAW"
                isAllCaps = false
                setTextColor(DevelopUgandaFivemods8Theme.content)
                background = rounded(
                    DevelopUgandaFivemods8Theme.transparent,
                    DevelopUgandaFivemods8Theme.accent,
                    5
                )
                CameraControlInk.caption(this)
                CameraPreviewStyle.action(this, DevelopUgandaFivemods8Theme.accent, true)
                setOnClickListener {
                    timer?.stop()
                    expanded = !expanded
                    card.visibility =
                        if (expanded) View.VISIBLE else View.GONE
                    if (expanded) timer=CameraOptionTimeout.watch(card,activity.window) {
                        expanded=false; card.visibility=View.GONE
                    }
                    refreshUi(force = true)
                }
            }

            root.addView(
                chip,
                FrameLayout.LayoutParams(
                    dp(106),
                    maxOf(dp(48), chip.lineHeight * 2 + dp(6))
                ).apply {
                    gravity = Gravity.START or Gravity.TOP
                    topMargin = dp(116)
                    leftMargin = dp(8)
                }
            )
        }

        private fun buildCard() {
            card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(9), dp(10), dp(9))
                background = rounded(
                    DevelopUgandaFivemods8Theme.surfaceScrim(247),
                    DevelopUgandaFivemods8Theme.outline,
                    18
                )
                visibility = View.GONE
                elevation = 0f
            }

            val header = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            active = label(
                "Live colour",
                14f,
                DevelopUgandaFivemods8Theme.content,
                true
            ).apply {
                maxLines = 2
            }

            header.addView(
                active,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            val close = Button(activity).apply {
                text = "×"
                textSize = 18f
                isAllCaps = false
                setTextColor(DevelopUgandaFivemods8Theme.content)
                background = rounded(
                    DevelopUgandaFivemods8Theme.surfaceRaised,
                    DevelopUgandaFivemods8Theme.accent,
                    12
                )
                CameraPreviewStyle.action(this, DevelopUgandaFivemods8Theme.accent, true)
                setOnClickListener {
                    timer?.stop(); timer=null
                    expanded = false
                    card.visibility = View.GONE
                }
            }

            header.addView(
                close,
                LinearLayout.LayoutParams(
                    dp(42),
                    dp(38)
                )
            )

            card.addView(header)
            card.addView(smallButton("Open LUT editor", DevelopUgandaFivemods8Theme.accent).apply {
                tag = "camera_open_lut_editor"
                setOnClickListener {
                    val inTake = (activity as? DevelopUgandaCameraActivity)?.studioRecording() == true ||
                        (activity as? DevelopUgandaLiveActivity)?.lutStudioRecording() == true
                    if (inTake) {
                        android.widget.Toast.makeText(activity, "Finish this take to open the LUT editor", android.widget.Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    val frame = runCatching { previewView.bitmap?.let(LutCameraFrame::capture) }.getOrNull()
                    timer?.stop()
                    expanded = false
                    card.visibility = View.GONE
                    activity.startActivity(android.content.Intent(activity, DevelopUgandaColorStudioActivity::class.java)
                        .putExtra(DevelopUgandaColorStudioActivity.EXTRA_SCOPE, scope())
                        .putExtra(DevelopUgandaColorStudioActivity.EXTRA_HINT, hint())
                        .putExtra(DevelopUgandaColorStudioActivity.EXTRA_FRAME, frame))
                }
            })

            val quick = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(5), 0, dp(4))
            }

            lookButton =
                smallButton("Looks ▾", DevelopUgandaFivemods8Theme.accent).apply {
                    setOnClickListener { chooseLook() }
                }

            compareButton =
                smallButton(
                    "HOLD ORIGINAL",
                    DevelopUgandaFivemods8Theme.accent
                ).apply {
                    setOnTouchListener { _, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                bypass = true
                                DevelopUgandaColorEngine.clearPreviewMonitor(
                                    previewView
                                )
                                text = "ORIGINAL • HOLD"
                                true
                            }

                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL -> {
                                bypass = false
                                text = "HOLD ORIGINAL"
                                applyNow()
                                true
                            }

                            else -> true
                        }
                    }
                }

            val reset =
                smallButton("Reset look", DevelopUgandaFivemods8Theme.contentDim).apply {
                    setOnClickListener { resetCurrent() }
                }

            quick.addView(lookButton, weight())
            quick.addView(space(dp(5)), fixed(dp(5), 1))
            quick.addView(compareButton, weight())
            quick.addView(space(dp(5)), fixed(dp(5), 1))
            quick.addView(reset, weight())

            card.addView(quick)

            masterLabel =
                label(
                    "Strength  0%",
                    12f,
                    DevelopUgandaFivemods8Theme.content,
                    true
                )

            card.addView(masterLabel)

            masterSeek = SeekBar(activity).apply {
                max = 100
                progressTintList =
                    ColorStateList.valueOf(DevelopUgandaFivemods8Theme.accent)
                thumbTintList =
                    ColorStateList.valueOf(DevelopUgandaFivemods8Theme.accent)

                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(
                            seekBar: SeekBar?,
                            progress: Int,
                            fromUser: Boolean
                        ) {
                            masterLabel.text =
                                "Strength  $progress%"

                            if (fromUser && !loading) {
                                DevelopUgandaColorEngine.setStrength(
                                    activity,
                                    scope(),
                                    progress
                                )
                                applyNow()
                                updateHeader()
                            }
                        }

                        override fun onStartTrackingTouch(
                            seekBar: SeekBar?
                        ) { }

                        override fun onStopTrackingTouch(
                            seekBar: SeekBar?
                        ) { }
                    }
                )
            }

            card.addView(masterSeek)

            val scrollBody = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
            }

            scrollBody.addView(
                sectionTitle(
                    "Scene palette"
                )
            )

            scenePaletteHost = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
            }
            scrollBody.addView(scenePaletteHost)

            scrollBody.addView(
                sectionTitle(
                    "Colour mixer"
                ).apply {
                    setPadding(0, dp(8), 0, dp(2))
                }
            )

            scrollBody.addView(
                label(
                    "100% uses the original colour mix.",
                    11f,
                    DevelopUgandaFivemods8Theme.contentDim,
                    false
                ).apply {
                    setPadding(0, 0, 0, dp(4))
                }
            )

            everydayHost = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
            }
            scrollBody.addView(everydayHost)

            scrollBody.addView(
                label(
                    "Changes are saved for this camera mode.",
                    11f,
                    DevelopUgandaFivemods8Theme.contentDim,
                    true
                ).apply {
                    setPadding(0, dp(7), 0, dp(4))
                }
            )

            val scroll = ScrollView(activity).apply {
                isFillViewport = false
                addView(
                    scrollBody,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            card.addView(
                scroll,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )

            val displayHeight =
                activity.resources.displayMetrics.heightPixels
            val desiredHeight =
                (displayHeight * 0.66f)
                    .toInt()
                    .coerceIn(
                        dp(390),
                        dp(640)
                    )

            root.addView(
                card,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    desiredHeight
                ).apply {
                    gravity = Gravity.BOTTOM
                    leftMargin = dp(8)
                    rightMargin = dp(8)
                    bottomMargin = dp(76)
                }
            )
        }

        private fun chooseLook() {
            val labels =
                DevelopUgandaColorEngine.menuLabels()
            val selected =
                DevelopUgandaColorEngine.selectedMenuIndex(
                    activity,
                    scope()
                )

            DevelopUgandaNavySheet.show(
                activity = activity,
                title = "Camera LUTs",
                subtitle =
                    "Choose a look for this camera mode",
                labels = labels,
                selectedIndex = selected
            ) { which ->
                DevelopUgandaColorEngine.setSelectedMenuIndex(
                    activity,
                    scope(),
                    which
                )
                lastSignature = ""
                applyNow()
                refreshUi(force = true)
            }
        }

        private fun resetCurrent() {
            val selection = resolve()
            val profile = selection.profile ?: return

            StudioLutRecipes.reset(activity, scope(), profile.id)
            DevelopUgandaColorTuner.reset(
                activity,
                scope(),
                profile.id
            )

            DevelopUgandaEverydayColorMixer.reset(
                activity,
                scope(),
                profile.id
            )

            DevelopUgandaColorEngine.setStrength(
                activity,
                scope(),
                profile.defaultStrength
            )

            lastSignature = ""
            applyNow()
            refreshUi(force = true)
        }

        private fun rebuildControls(
            selection: DevelopUgandaColorEngine.ResolvedSelection
        ) {
            scenePaletteHost.removeAllViews()
            everydayHost.removeAllViews()

            val profile = selection.profile

            if (profile == null) {
                val raw =
                    label(
                        "ORIGINAL • LIVE GRADE BYPASSED",
                        12f,
                        DevelopUgandaFivemods8Theme.contentDim,
                        true
                    )

                scenePaletteHost.addView(raw)
                return
            }

            rebuildScenePalette(profile)
            rebuildEverydayColors(profile)
        }

        private fun rebuildScenePalette(
            profile: DevelopUgandaColorEngine.Profile
        ) {
            val style =
                DevelopUgandaColorTuner.style(profile.id)
                    ?: return

            val tuning =
                DevelopUgandaColorTuner.load(
                    activity,
                    scope(),
                    profile.id
                )

            style.slots.forEachIndexed { index, slot ->
                val row =
                    mixerRow(
                        number = index + 1,
                        name = slot.name,
                        example = slot.role.name.lowercase(),
                        hex = slot.hex,
                        value = tuning.value(index)
                    ) { progress ->
                        DevelopUgandaColorTuner.set(
                            activity,
                            scope(),
                            profile.id,
                            index,
                            progress
                        )
                    }

                scenePaletteHost.addView(row)
            }
        }

        private fun rebuildEverydayColors(
            profile: DevelopUgandaColorEngine.Profile
        ) {
            val tuning =
                DevelopUgandaEverydayColorMixer.load(
                    activity,
                    scope(),
                    profile.id
                )

            DevelopUgandaEverydayColorMixer.families
                .forEachIndexed { index, family ->
                    val row =
                        mixerRow(
                            number = index + 1,
                            name = family.name,
                            example = family.example,
                            hex = family.hex,
                            value = tuning.value(index)
                        ) { progress ->
                            DevelopUgandaEverydayColorMixer.set(
                                activity,
                                scope(),
                                profile.id,
                                index,
                                progress
                            )
                        }

                    everydayHost.addView(row)
                }
        }

        private fun mixerRow(
            number: Int,
            name: String,
            example: String,
            hex: String,
            value: Int,
            save: (Int) -> Unit
        ): LinearLayout {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(1), 0, dp(1))
            }

            val swatch = TextView(activity).apply {
                text = ""
                background = rounded(
                    Color.parseColor(hex),
                    DevelopUgandaFivemods8Theme.content,
                    8
                )
            }
            row.addView(
                swatch,
                fixed(dp(23), dp(23))
            )

            val valueLabel =
                label(
                    "%02d %s • %d%%\n%s".format(
                        Locale.US,
                        number,
                        name,
                        value,
                        example
                    ),
                    12f,
                    DevelopUgandaFivemods8Theme.content,
                    true
                ).apply {
                    setPadding(
                        dp(6),
                        0,
                        dp(3),
                        0
                    )
                    maxLines = 2
                }

            row.addView(
                valueLabel,
                LinearLayout.LayoutParams(
                    dp(138),
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            val seek = SeekBar(activity).apply {
                max = 200
                progress = value
                progressTintList =
                    ColorStateList.valueOf(
                        Color.parseColor(hex)
                    )
                thumbTintList =
                    ColorStateList.valueOf(
                        Color.parseColor(hex)
                    )

                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(
                            seekBar: SeekBar?,
                            progress: Int,
                            fromUser: Boolean
                        ) {
                            valueLabel.text =
                                "%02d %s • %d%%\n%s".format(
                                    Locale.US,
                                    number,
                                    name,
                                    progress,
                                    example
                                )

                            if (fromUser && !loading) {
                                save(progress)
                                applyNow()
                                updateHeader()
                            }
                        }

                        override fun onStartTrackingTouch(
                            seekBar: SeekBar?
                        ) { }

                        override fun onStopTrackingTouch(
                            seekBar: SeekBar?
                        ) { }
                    }
                )
            }

            row.addView(
                seek,
                LinearLayout.LayoutParams(
                    0,
                    dp(35),
                    1f
                )
            )

            return row
        }

        private fun applyNow() {
            if (bypass) {
                return
            }

            DevelopUgandaColorEngine.applyPreviewMonitor(
                previewView,
                resolve(),
                scope()
            )
        }

        private fun resolve():
            DevelopUgandaColorEngine.ResolvedSelection =
            DevelopUgandaColorEngine.resolve(
                activity,
                scope(),
                hint()
            )

        private fun refreshIfNeeded() {
            val value = signature()

            if (value != lastSignature) {
                refreshUi(force = true)
                applyNow()
            }
        }

        private fun refreshUi(
            force: Boolean
        ) {
            if (!force && signature() == lastSignature) {
                return
            }

            loading = true

            val selection = resolve()

            masterSeek.progress =
                selection.strength.coerceIn(0, 100)

            masterLabel.text =
                "Strength  ${selection.strength}%"

            rebuildControls(selection)
            updateHeader()

            loading = false
            lastSignature = signature()
        }

        private fun updateHeader() {
            val selection = resolve()

            val name =
                selection.profile?.let {
                    DevelopUgandaColorTuner.displayName(
                        it.id,
                        it.label
                    )
                } ?: "ORIGINAL"

            val custom =
                selection.profile?.let { profile ->
                    val sceneCustom =
                        !DevelopUgandaColorTuner
                            .load(
                                activity,
                                scope(),
                                profile.id
                            )
                            .isDefault()

                    val everydayCustom =
                        !DevelopUgandaEverydayColorMixer
                            .load(
                                activity,
                                scope(),
                                profile.id
                            )
                            .isDefault()

                    when {
                        StudioLutRecipes.trims.indices.any { StudioLutRecipes.trim(activity, scope(), profile.id, it) != 0 } -> "Custom grade"
                        sceneCustom && everydayCustom ->
                            "SCENE + COLOR CUSTOM"
                        everydayCustom ->
                            "COLOR CUSTOM"
                        sceneCustom ->
                            "SCENE CUSTOM"
                        else ->
                            "BASE LUT"
                    }
                } ?: "RAW"

            active.text =
                "$name\n${selection.strength}% · $custom"

            chip.text =
                "LUT • ${selection.strength}%\n$name"

            lookButton.text =
                "Looks ▾\n${name.take(16)}"
        }

        private fun signature(): String {
            val selection = resolve()
            val profile = selection.profile

            val scene =
                if (profile == null) {
                    "RAW"
                } else {
                    DevelopUgandaColorTuner
                        .load(
                            activity,
                            scope(),
                            profile.id
                        )
                        .values
                        .joinToString(",")
                }

            val everyday =
                if (profile == null) {
                    "RAW"
                } else {
                    DevelopUgandaEverydayColorMixer
                        .load(
                            activity,
                            scope(),
                            profile.id
                        )
                        .values
                        .joinToString(",")
                }

            val trims = profile?.let { p -> StudioLutRecipes.trims.indices.joinToString { StudioLutRecipes.trim(activity, scope(), p.id, it).toString() } }
            return "${scope()}:${selection.requestedId}:${profile?.id}:${selection.strength}:$scene:$everyday:$trims:${DevelopUgandaColorEngine.monitorEnabled(activity)}"
        }

        private fun scope(): String =
            scopeProvider().ifBlank {
                "GLOBAL"
            }

        private fun hint(): String =
            try {
                hintProvider()
            } catch (_: Exception) {
                "REPORTER"
            }

        private fun smallButton(
            textValue: String,
            stroke: Int
        ): Button =
            Button(activity).apply {
                text = textValue
                textSize = 12f
                isAllCaps = false
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(DevelopUgandaFivemods8Theme.content)
                CameraPreviewStyle.action(this, stroke, true)
                setPadding(
                    dp(3),
                    0,
                    dp(3),
                    0
                )
            }

        private fun sectionTitle(
            value: String
        ): TextView =
            label(
                value,
                13f,
                DevelopUgandaFivemods8Theme.accent,
                true
            ).apply {
                setPadding(
                    0,
                    dp(2),
                    0,
                    dp(2)
                )
            }

        private fun label(
            value: String,
            size: Float,
            color: Int,
            bold: Boolean
        ): TextView =
            TextView(activity).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) {
                    typeface = Typeface.DEFAULT_BOLD
                }
            }

        private fun rounded(
            fill: Int,
            stroke: Int,
            radius: Int
        ): GradientDrawable =
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(fill)
                cornerRadius = dp(radius).toFloat()
                setStroke(dp(1), stroke)
            }

        private fun space(
            width: Int
        ): View =
            View(activity).apply {
                layoutParams =
                    LinearLayout.LayoutParams(
                        width,
                        1
                    )
            }

        private fun weight():
            LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(
                0,
                dp(42),
                1f
            )

        private fun fixed(
            width: Int,
            height: Int
        ): LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(
                width,
                height
            )

        private fun dp(
            value: Int
        ): Int =
            (
                value *
                    activity.resources.displayMetrics.density
                ).toInt()
    }
}
