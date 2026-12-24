package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.roundToInt

/** A single downscaled viewfinder frame for the editor opened by its camera. */
internal object LutCameraFrame {
    private var current: Pair<String, Bitmap>? = null
    fun capture(source: Bitmap): String {
        val factor = minOf(1.0, 420.0 / maxOf(source.width, source.height))
        val image = Bitmap.createScaledBitmap(source, maxOf(1, (source.width*factor).roundToInt()),
            maxOf(1, (source.height*factor).roundToInt()), true)
        val key = java.util.UUID.randomUUID().toString()
        current = key to image
        return key
    }
    fun read(key: String?) = current?.takeIf { it.first == key }?.second
    fun release(key: String?) { if (current?.first == key) current = null }
}

class DevelopUgandaColorStudioActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_SCOPE = "v230_color_scope"
        const val EXTRA_FRAME = "lut_camera_frame"
        const val CLIP_URI = "studio_clip_uri"
        const val CLIP_TIME = "studio_clip_ms"
        const val IMPORTED_LABEL = "existing_clip_lut"
        const val CLIP_START = "studio_clip_start_ms"
        const val CLIP_END = "studio_clip_end_ms"
        const val CLIP_PHOTO = "studio_clip_photo"
        const val RESULT_FILE = "studio_clip_file"
        const val RECIPE = "studio_editable_recipe"
        const val RESULT_LABEL = "studio_clip_label"
        const val EXTRA_HINT = "v230_color_hint"
    }
    private val scope by lazy { intent.getStringExtra(EXTRA_SCOPE)?.ifBlank { "GLOBAL" } ?: "GLOBAL" }
    private val hint by lazy { intent.getStringExtra(EXTRA_HINT)?.ifBlank { "GENERAL" } ?: "GENERAL" }
    private val engine = DevelopUgandaColorEngine
    private val ink = Color.rgb(9, 19, 32)
    private val surface = Color.rgb(20, 35, 52)
    private val line = Color.rgb(53, 77, 98)
    private val accent = Color.rgb(130, 220, 209)
    private val white = Color.rgb(239, 245, 248)
    private val dim = Color.rgb(175, 195, 209)
    private lateinit var picture: LutComparisonView
    private lateinit var splitButton: Button
    private lateinit var wipeBar: SeekBar
    private var split = false
    private var splitAt = .5f
    private var clipFrame = false
    private var favouritesOnly = false
    private var frameMs = 0L
    private val trimStart by lazy { intent.getLongExtra(CLIP_START, 0L).coerceAtLeast(0L) }
    private val trimLast by lazy { (intent.getLongExtra(CLIP_END, trimStart + 1) - 1).coerceAtLeast(trimStart) }
    private var frameBar: SeekBar? = null
    private var frameLabel: TextView? = null
    private var pendingFrame: Runnable? = null
    private var decodeJob: Future<*>? = null
    private var replaceImported = false
    private var applying = false
    private val clipUri by lazy { intent.getStringExtra(CLIP_URI)?.let(Uri::parse) }
    private var posture: DevelopUgandaResponsiveDeviceLayout.Observation? = null
    private lateinit var caption: TextView
    private lateinit var compare: Button
    private lateinit var controls: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var tabs: LinearLayout
    private lateinit var reference: Bitmap
    private val worker = Executors.newSingleThreadExecutor()
    private var job: Future<*>? = null
    private var generation = 0
    private var page = 0
    private var original = false
    private var photo: Uri? = null
    private var photoRequest = 0
    private var exportCube: Array<Array<IntArray>>? = null

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            openPhoto(uri)
        }
    }
    private val exporter = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val cube = exportCube ?: engine.studioCube(this, scope, selection())
        exportCube = null
        if (uri != null && cube != null) worker.submit {
            val ok = runCatching { requireNotNull(contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { StudioLutRecipes.writeCube(it, cube) } }.isSuccess
            runOnUiThread { if (!isDestroyed) say(if (ok) "LUT exported" else "Could not write this LUT") }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        favouritesOnly = savedInstanceState?.getBoolean("favourites_only") ?: false
        frameMs = savedInstanceState?.getLong("frame_ms") ?: intent.getLongExtra(CLIP_TIME, trimStart)
        if (intent.hasExtra(CLIP_END)) frameMs = frameMs.coerceIn(trimStart, trimLast)
        page = savedInstanceState?.getInt("page") ?: 0
        original = savedInstanceState?.getBoolean("original") ?: false
        replaceImported = savedInstanceState?.getBoolean("replace_imported") ?: false
        split = savedInstanceState?.getBoolean("split") ?: false
        splitAt = savedInstanceState?.getFloat("splitAt", .5f) ?: .5f
        if (clipUri != null && savedInstanceState == null) {
            val recipe = intent.getStringExtra(RECIPE)
            if (recipe.isNullOrEmpty()) engine.setSelectedMenuIndex(this,scope,1)
            else runCatching { StudioLutRecipes.restore(this,scope,org.json.JSONObject(recipe)) }
                .onFailure { engine.setSelectedMenuIndex(this,scope,1) }
        }
        reference = LutCameraFrame.read(intent.getStringExtra(EXTRA_FRAME)) ?: colourChart()
        val root = column().apply { if(Glass93.on(context))background=Glass93.canvas(context)else setBackgroundColor(ink) }
        val title = row()
        val islandTitle=label("LUT studio", 25, white, true)
        if(Glass93.on(this)){
            title.background=Island89.header(this)
            Finish09.header(islandTitle,this,"Colour studio")
        }
        title.addView(islandTitle, weight())
        if (clipUri != null) {
            title.addView(button("Cancel") { finish() })
            title.addView(button("Apply to clip", true) { returnClipGrade() }.apply { tag = "lut_apply_to_clip" })
        } else title.addView(button("Done") { finish() })
        root.addView(title)
        val body = LinearLayout(this)
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        val monitor = column().apply { background = if(Glass93.on(context))Glass93.panel(context,20) else shape(surface); setPadding(dp(12), dp(8), dp(12), dp(8)) }
        caption = label("", 15, white, true)
        monitor.addView(caption)
        picture = LutComparisonView(this).apply { tag = "lut_studio_image"; scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(ink) }
        monitor.addView(picture, LinearLayout.LayoutParams(-1, dp(123)))
        val actions = row()
        compare = button("View original") { split = false; original = !original; render() }
        splitButton = button("Split") {
            split = !split; original = false; render()
        }.apply { tag = "studio_split_compare" }
        actions.addView(compare, weight()); actions.addView(splitButton, weight()); if (clipUri == null) {
            actions.addView(button("Import photo") { picker.launch(arrayOf("image/*")) }, weight())
        }
        monitor.addView(actions)
        wipeBar = SeekBar(this).apply {
            max = 100; progress = (splitAt * 100).roundToInt()
            tag = "studio_wipe_position"
            contentDescription = "Original on left, grade on right. Move comparison divider"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, user: Boolean) {
                    splitAt = value / 100f; picture.fraction = splitAt
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }
        picture.moved = { f -> wipeBar.progress = (f * 100).roundToInt() }
        monitor.addView(wipeBar, LinearLayout.LayoutParams(-1, dp(36)))
        if (clipUri != null && !intent.getBooleanExtra(CLIP_PHOTO,false) && trimLast > trimStart) {
            addClipScrubber(monitor)
        }
        val bench = column()
        tabs = row()
        bench.addView(tabs)
        controls = column()
        scroll = ScrollView(this).apply { addView(controls); isFillViewport = true }
        bench.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(monitor); body.addView(bench)
        var fold: DevelopUgandaResponsiveDeviceLayout.WindowState? = null
        var previous = ""
        fun fit() {
            if (body.width == 0 || body.height == 0) return
            val state = fold
            val hinge = state?.foldBounds
            val at = IntArray(2).also(body::getLocationInWindow)
            val left = (hinge?.left ?: 0) - at[0]
            val gap = hinge?.width() ?: 0
            val divide = state?.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL &&
                left >= dp(224) && body.width - left - gap >= dp(224)
            val wide = divide || body.width >= dp(600)
            val signature = "${body.width}/${body.height}/$wide/$divide/$left/$gap"
            if (previous == signature) return
            previous = signature
            body.orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            monitor.layoutParams = when {
                divide -> LinearLayout.LayoutParams(left - dp(4), -2).apply { rightMargin = gap + dp(8) }
                wide -> LinearLayout.LayoutParams(0, -2, .48f).apply { marginEnd = dp(10) }
                else -> LinearLayout.LayoutParams(-1,-2)
            }
            bench.layoutParams = if (wide) LinearLayout.LayoutParams(0,-1,if (divide) 1f else .52f) else LinearLayout.LayoutParams(-1,0,1f)
            val previewHeight = if (wide) (body.height*.49f).toInt().coerceIn(dp(96), dp(390))
                                else (body.height*.20f).toInt().coerceIn(dp(72),dp(178))
            picture.layoutParams = LinearLayout.LayoutParams(-1,previewHeight)
        }
        body.orientation = LinearLayout.VERTICAL
        body.addOnLayoutChangeListener { _,_,_,_,_,_,_,_,_ -> fit() }
        posture = DevelopUgandaResponsiveDeviceLayout.observe(this) { state -> fold = state; body.post { fit() } }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, inset ->
            val bars = inset.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(bars.left + dp(12), bars.top + dp(5), bars.right + dp(12), bars.bottom + dp(5)); inset
        }
        setContentView(root)
        rebuild()
        val savedPhoto = savedInstanceState?.getString("photo")
        if (savedPhoto != null) openPhoto(Uri.parse(savedPhoto)) else clipUri?.let(::openClip)
    }
    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putLong("frame_ms",frameMs)
        out.putBoolean("favourites_only",favouritesOnly)
        out.putBoolean("replace_imported",replaceImported)
        out.putBoolean("split", split); out.putFloat("splitAt", splitAt)
        out.putInt("page", page); out.putBoolean("original", original); out.putString("photo", photo?.toString())
    }
    private fun selection() = engine.resolve(this, scope, hint)
    private fun rebuild() {
        tabs.removeAllViews()
        listOf("Looks", "Adjust", "Saved").forEachIndexed { index, name ->
            tabs.addView(button(name, page == index) { page = index; rebuild() }, weight())
        }
        controls.removeAllViews()
        when (page) {
            0 -> looks()
            1 -> adjust()
            else -> saved()
        }
        scroll.scrollTo(0, 0)
        render()
    }
    private fun looks() {
        val selected = engine.selectedMenuIndex(this, scope)
        val modes = row()
        listOf("Auto", "Original").forEachIndexed { i, name ->
            modes.addView(button(name, selected == i) { choose(i) }, weight())
        }
        controls.addView(modes)
        val favourites = StudioLutRecipes.favourites(this)
        val filters = row()
        fun filter(name: String, only: Boolean) {
            filters.addView(button(name, favouritesOnly == only) {
                favouritesOnly = only
                rebuild()
            }.apply { tag = if (only) "studio_show_favourites" else "studio_show_all" }, weight())
        }
        filter("All looks", false)
        filter("Favourites (${favourites.size})", true)
        controls.addView(filters)
        val indexed = engine.profiles.withIndex().filter { !favouritesOnly || it.value.id in favourites }
        if (indexed.isEmpty()) controls.addView(label("Tap the star beside a look to add it here.", 14, dim))
        for ((group, entries) in indexed.groupBy { if (it.value.family == "FIELD COLLECTION") "Field collection" else "Studio collection" }.toSortedMap()) {
            controls.addView(label(group, 16, accent, true))
            for ((index, profile) in entries) {
                val style = DevelopUgandaColorTuner.style(profile.id)
                val active = selected == index + 2
                val card = row().apply {
                    tag = "studio_look_${profile.id}"
                    background = if(Glass93.on(context))Glass93.panel(context,18,accent,active)else shape(surface, if (active) accent else line)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(9),dp(7),dp(8),dp(7))
                    isFocusable = true; isSelected = active
                    setOnClickListener { choose(index + 2) }
                    StudioCardStyle.bind(this, StudioCardStyle.Role.LOOK, accent, active)
                }
                val swatches = column()
                style?.slots?.forEach { slot -> swatches.addView(View(this).apply { setBackgroundColor(Color.parseColor(slot.hex)) }, LinearLayout.LayoutParams(dp(24),dp(8))) }
                card.addView(swatches)
                val words = column().apply { setPadding(dp(10),0,0,0) }
                words.addView(label(style?.displayName ?: profile.label, 15, white, true))
                words.addView(label(style?.bestFor ?: profile.purpose, 12, dim))
                card.addView(words, weight())
                if (active) card.addView(label("✓", 17, accent, true))
                val favourite = profile.id in favourites
                card.addView(button(if (favourite) "★" else "☆") {
                    val y = scroll.scrollY
                    StudioLutRecipes.toggleFavourite(this,profile.id)
                    rebuild()
                    scroll.post { scroll.scrollTo(0,y) }
                }.apply {
                    tag = "studio_favourite_${profile.id}"
                    contentDescription = if (favourite) "Remove ${profile.label} from favourites" else "Add ${profile.label} to favourites"
                    textSize = 20f
                    setTextColor(if (favourite) accent else dim)
                }, LinearLayout.LayoutParams(dp(48),dp(48)))
                controls.addView(card, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(5) })
            }
        }
    }
    private fun choose(index: Int) {
        replaceImported = true
        val y = scroll.scrollY
        engine.setSelectedMenuIndex(this, scope, index); original = false; rebuild()
        scroll.post { scroll.scrollTo(0, y) }
    }
    private fun adjust() {
        val selected = selection()
        val profile = selected.profile
        controls.addView(CheckBox(this).apply {
            text = "Show grade on camera monitor"; textSize = 14f; setTextColor(white)
            isChecked = engine.monitorEnabled(context)
            setOnCheckedChangeListener { _, checked -> engine.setMonitorEnabled(context, checked) }
        })
        if (profile == null) { controls.addView(label("Choose a look to adjust its colours.", 15, dim)); return }
        slider("Strength", selected.strength, 0, 100, "%") { engine.setStrength(this, scope, it) }
        StudioLutRecipes.trims.forEachIndexed { i, name ->
            slider(name, StudioLutRecipes.trim(this, scope, profile.id, i), -50, 50, "") { StudioLutRecipes.setTrim(this, scope, profile.id, i, it) }
        }
        controls.addView(label("Scene palette", 17, accent, true))
        DevelopUgandaColorTuner.style(profile.id)?.slots?.forEachIndexed { i, slot ->
            slider(slot.name, DevelopUgandaColorTuner.load(this, scope, profile.id).value(i), 0, 200, "%") { DevelopUgandaColorTuner.set(this, scope, profile.id, i, it) }
        }
        controls.addView(label("Colour mixer", 17, accent, true))
        DevelopUgandaEverydayColorMixer.families.forEachIndexed { i, family ->
            slider(family.name, DevelopUgandaEverydayColorMixer.load(this, scope, profile.id).value(i), 0, 200, "%") { DevelopUgandaEverydayColorMixer.set(this, scope, profile.id, i, it) }
        }
        controls.addView(button("Reset this look") {
            AlertDialog.Builder(this).setMessage("Restore the original settings for this look in $scope?")
                .setNegativeButton("Cancel", null).setPositiveButton("Reset") { _, _ ->
                    StudioLutRecipes.reset(this,scope,profile.id); DevelopUgandaColorTuner.reset(this,scope,profile.id)
                    DevelopUgandaEverydayColorMixer.reset(this,scope,profile.id); engine.setStrength(this,scope,profile.defaultStrength); rebuild()
                }.show()
        })
    }
    private fun slider(name: String, value: Int, min: Int, max: Int, suffix: String, change: (Int) -> Unit) {
        val readout = label("$name   $value$suffix", 14, white)
        controls.addView(readout)
        controls.addView(SeekBar(this).apply {
            contentDescription = name; this.max = max-min; progress = value-min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seek: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) { val v = min+progress; readout.text = "$name   $v$suffix"; change(v); original = false; render() }
                }
                override fun onStartTrackingTouch(seek: SeekBar) {}
                override fun onStopTrackingTouch(seek: SeekBar) {}
            })
        }, LinearLayout.LayoutParams(-1, dp(38)))
    }
    private fun saved() {
        controls.addView(button("Save current look") {
            val input = EditText(this).apply { hint = "Look name"; isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(64)) }
            val dialog = AlertDialog.Builder(this).setTitle("Save look").setView(input).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
            dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = input.text.toString().trim()
                when {
                    name.isBlank() -> input.error = "Enter a name"
                    name in StudioLutRecipes.names(this) -> input.error = "Choose a new name"
                    else -> { StudioLutRecipes.save(this,scope,hint,name); dialog.dismiss(); rebuild() }
                }
            } }; dialog.show()
        }.apply { isEnabled = selection().enabled })
        controls.addView(button("Export .cube") {
            exportCube = engine.studioCube(this,scope,selection())
            exporter.launch(selection().label.replace(Regex("[^A-Za-z0-9_-]+"), "-") + ".cube")
        }.apply { isEnabled = selection().enabled })
        controls.addView(label("Saved looks", 17, accent, true))
        val names = StudioLutRecipes.names(this)
        if (names.isEmpty()) controls.addView(label("Save a look to use its settings in another camera mode.", 14, dim))
        names.forEach { name ->
            val row = row()
            row.addView(button(name) { if (StudioLutRecipes.load(this,scope,name)) { replaceImported = true; page = 1; original = false; rebuild() } }, weight())
            row.addView(button("Delete") { AlertDialog.Builder(this).setMessage("Delete “$name”?").setNegativeButton("Cancel",null)
                .setPositiveButton("Delete") { _, _ -> StudioLutRecipes.remove(this,name); rebuild() }.show() })
            controls.addView(row)
        }
    }
    private fun returnClipGrade() {
        val selection = selection()
        if (applying || (!intent.getStringExtra(IMPORTED_LABEL).isNullOrBlank() && !replaceImported)) return
        val output = Intent().putExtra(RESULT_LABEL,selection.label)
        if (!selection.enabled) {
            setResult(RESULT_OK,output); finish(); return
        }
        val button = window.decorView.findViewWithTag<Button>("lut_apply_to_clip")
        applying = true
        button.requires953("Wait for the clip grade to finish saving.").isEnabled = false
        button.text = "Applying…"
        val cube = requireNotNull(engine.studioCube(this,scope,selection))
        val recipe = StudioLutRecipes.snapshot(this,scope,hint).toString()
        worker.submit {
            val saved = runCatching { storeStudioGrade(this,cube) }
            runOnUiThread {
                if (!isDestroyed && !isFinishing) saved.onSuccess {
                    setResult(RESULT_OK,output.putExtra(RESULT_FILE,it.name).putExtra(RECIPE,recipe)); finish()
                }.onFailure { applying = false; say("Could not save the clip grade"); button.requires953("Wait for the clip grade to finish saving.").isEnabled = true; button.text = "Apply to clip" }
            }
        }
    }

    private fun displayTime(ms: Long): String =
        String.format(java.util.Locale.ROOT, "%d:%02d.%03d", ms / 60000, ms / 1000 % 60, ms % 1000)

    private fun addClipScrubber(monitor: LinearLayout) {
        val span = trimLast - trimStart
        frameLabel = label("", 13, dim).apply { tag = "studio_frame_time" }
        monitor.addView(frameLabel)
        val bar = SeekBar(this).apply {
            tag = "studio_clip_scrubber"
            contentDescription = "Preview position within trimmed clip"
            max = minOf(1000L, span).toInt()
            progress = ((frameMs - trimStart).toDouble() * max / span).roundToInt()
        }
        frameBar = bar
        monitor.addView(bar, LinearLayout.LayoutParams(-1,dp(40)))
        frameLabel?.text = "Clip frame   ${displayTime(frameMs - trimStart)} / ${displayTime(span + 1)}"
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seek: SeekBar, position: Int, fromUser: Boolean) {
                frameMs = trimStart + span * position / seek.max
                frameLabel?.text = "Seeking   ${displayTime(frameMs - trimStart)} / ${displayTime(span + 1)}"
                photoRequest++
                pendingFrame?.let { seek.removeCallbacks(it) }
                val load = Runnable { clipUri?.let(::openClip) }
                pendingFrame = load
                seek.postDelayed(load, 90)
            }
            override fun onStartTrackingTouch(seek: SeekBar) {}
            override fun onStopTrackingTouch(seek: SeekBar) {}
        })
    }

    private fun openClip(uri: Uri) {
        val token = ++photoRequest
        val requestedMs = frameMs
        decodeJob?.cancel(true)
        decodeJob = worker.submit {
            val image = runCatching {
                if (intent.getBooleanExtra(CLIP_PHOTO,false)) decodePhoto(uri,420)
                else {
                    val reader = android.media.MediaMetadataRetriever()
                    try {
                        reader.setDataSource(this,uri)
                        val time = requestedMs.coerceAtLeast(0L) * 1000
                        val option = android.media.MediaMetadataRetriever.OPTION_CLOSEST
                        if (android.os.Build.VERSION.SDK_INT >= 27) requireNotNull(reader.getScaledFrameAtTime(time,option,420,420))
                        else {
                            val full = requireNotNull(reader.getFrameAtTime(time,option))
                            val scale = minOf(1f,420f/maxOf(full.width,full.height))
                            Bitmap.createScaledBitmap(full,(full.width*scale).roundToInt().coerceAtLeast(1),(full.height*scale).roundToInt().coerceAtLeast(1),true)
                                .also { if (it !== full) full.recycle() }
                        }
                    } finally { reader.release() }
                }
            }.getOrNull()
            runOnUiThread {
                if (isDestroyed || token != photoRequest) {
                    image?.recycle()
                } else if (image == null) {
                    frameLabel?.text = "Frame unavailable at ${displayTime(requestedMs - trimStart)}"
                    say("Could not read this frame")
                } else {
                    clipFrame = true
                    reference = image
                    frameLabel?.text = "Clip frame   ${displayTime(requestedMs - trimStart)} / ${displayTime(trimLast - trimStart + 1)}"
                    render()
                }
            }
        }
    }
    private fun openPhoto(uri: Uri) {
        val token = ++photoRequest
        worker.submit {
            val image = runCatching { decodePhoto(uri, 420) }.getOrNull()
            runOnUiThread {
                if (!isDestroyed && token == photoRequest) {
                    if (image == null) say("Could not open this photo") else { photo = uri; reference = image; render() }
                }
            }
        }
    }
    private fun render() {
        val v = ++generation
        job?.cancel(true)
        val s = selection(); val source = reference
        val bypass = original || !s.enabled
        caption.text = "${if (original) "Original" else s.statusLabel()}   ·   ${if (original || !s.enabled) "0" else s.strength.toString()}%"
        picture.contentDescription = when { photo != null -> "Reference photo"; LutCameraFrame.read(intent.getStringExtra(EXTRA_FRAME)) != null -> "Camera frame"; else -> "Colour reference chart" }
        picture.source = source
        picture.split = split && s.enabled
        picture.fraction = splitAt
        splitButton.requires953("Enable colour processing before comparing the grade.").isEnabled = s.enabled
        splitButton.isSelected = picture.split
        splitButton.text = if (picture.split) "End split" else "Split"
        wipeBar.visibility = if (picture.split) View.VISIBLE else View.GONE
        if (picture.split) caption.text = "Original  |  ${s.label}  ·  ${s.strength}%"
        if (photo == null && clipFrame) picture.contentDescription = "Selected clip frame"
        val imported = intent.getStringExtra(IMPORTED_LABEL)
        if (!imported.isNullOrBlank() && !replaceImported) {
            caption.text = "Source frame · Choose a look to replace $imported"
        }
        if (clipUri != null) window.decorView.findViewWithTag<Button>("lut_apply_to_clip")?.isEnabled =
            !applying && (imported.isNullOrBlank() || replaceImported)
        compare.text = if (original) "View grade" else "View original"
        if (bypass) { picture.setImageBitmap(source); return }
        job = worker.submit {
            val cube = engine.studioCube(this,scope,s) ?: return@submit
            val bitmap = StudioLutRecipes.render(source,cube)
            runOnUiThread { if (!isDestroyed && v == generation) picture.setImageBitmap(bitmap) }
        }
    }
    private fun colourChart(): Bitmap {
        val bitmap = Bitmap.createBitmap(360,144,Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap); val p = Paint()
        val colours = listOf("704F42","BC927C","637F9C","596C45","8886AA","68AFA9","D68336","515F9A","B75C68","634C71","99AC43","D7A744","314A86","527D4D","A44442","DEBB4D","987098","439CA6","F3F3F1","C9C9C7","A2A2A0","7D7D7C","565654","282928")
        colours.forEachIndexed { i, hex -> val x = (i%6)*60f; val y = (i/6)*36f; p.color = Color.parseColor("#$hex"); canvas.drawRect(x+1,y+1,x+59,y+35,p) }
        return bitmap
    }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; isBaselineAligned = false }
    private fun weight() = LinearLayout.LayoutParams(0,-2,1f)
    private fun label(s: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size.toFloat(); setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium",Typeface.NORMAL)
        Finish09.type(this)
        setPadding(0,dp(3),0,dp(3))
    }
    private fun shape(fill: Int, border: Int = line) = GradientDrawable().apply { cornerRadius = dp(9).toFloat(); setColor(fill); setStroke(dp(1),border) }
    private fun button(name: String, selected: Boolean = false, click: () -> Unit) = Button(this).apply {
        text = name; isAllCaps = false; textSize = 14f; minimumWidth = 0; minWidth = 0
        setPadding(dp(6),dp(3),dp(6),dp(3)); minHeight = dp(44)
        setTextColor(if (selected) ink else white); backgroundTintList = null
        background = android.graphics.drawable.InsetDrawable(shape(if (selected) accent else surface, if (selected) accent else line),dp(2))
        isSelected = selected;Finish09.action(this,selected)
        setOnClickListener { if(Glass93.on(context))Glass93.feedback(it);click() }
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()
    private fun say(s: String) = Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    override fun onDestroy() {
        generation++
        posture?.close()
        pendingFrame?.let { frameBar?.removeCallbacks(it) }
        worker.shutdownNow()
        if (isFinishing) LutCameraFrame.release(intent.getStringExtra(EXTRA_FRAME))
        super.onDestroy()
    }
}
