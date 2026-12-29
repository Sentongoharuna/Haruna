package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.StatFs
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.math.roundToInt

/**
 * V280/12 PRO WORKFLOW CONSOLE + FUNCTION DEEPENING.
 *
 * The first page is now deliberately chronological and operational:
 * PREPARE → SHOOT → DIRECT/MONITOR → REVIEW/COLOR → EDIT/DELIVER.
 * V235→V280/11 systems remain preserved; V280/12 connects their real status and routes
 * into one professional production console without overwriting Clean Master media.
 */
class DevelopUgandaGeneralHubActivity : AppCompatActivity() {

    private val ink = DevelopUgandaFivemods8Theme.surface
    private val panel = DevelopUgandaFivemods8Theme.surface
    private val card = DevelopUgandaFivemods8Theme.surfaceRaised
    private val gold = DevelopUgandaFivemods8Theme.accent
    private val cyan = DevelopUgandaFivemods8Theme.content
    private val green = DevelopUgandaFivemods8Theme.accent
    private val violet = DevelopUgandaFivemods8Theme.contentDim
    private val white = DevelopUgandaFivemods8Theme.content
    private val muted = DevelopUgandaFivemods8Theme.contentDim
    private val red = DevelopUgandaFivemods8Theme.record

    internal val lookFiles:LookFiles=LookFiles(this)
    private val handler = Handler(Looper.getMainLooper())
    private val cards = mutableListOf<CardRefs>()
    private var refreshHomeLayout: (() -> Unit)? = null
    private val homeActions = linkedMapOf<String,OperatorAction>()
    private fun showOperatorWorkflow() {
        val checks=ProductionPath56.stages.drop(1).map{part->OperatorAction("$part/production56.$part/$part checklist",part,"$part checklist"){checklist56(part)}}
        val catalog = ProductionPath56.catalog(this,cards.map { it.route },homeActions.values.toList()+checks,::applyWorkflowSetup)
        OperatorWorkflow.show(this,catalog) {}
    }
    private fun checklist56(stage:String){
        ProductionPath56(this,cards.map{it.route},homeActions.values.toList(),::applyWorkflowSetup).show(stage)
    }
    private var monitor:FieldMonitor?=null
    private var workspaceWidgets: FieldWidgets.Workspace? = null
    private var buildingStage = ""
    private val pageControls by lazy { WorkflowPageControls(this) { refreshLiveCards(false) } }
    private val sections = mutableListOf<View>()
    private var flowTrack: LinearLayout? = null
    private var lastOpenedCard: View? = null
    private var refreshModeSelection: (() -> Unit)? = null
    private var hasResumedOnce = false
    private var glassLaunch93:Map<String,Int>?=null
    private lateinit var initialAppearance: DevelopUgandaAppearance.Snapshot
    private val uiFaultMarkers = mutableMapOf<String, TextView>()

    private var v267ReadyView: TextView? = null
    private var v267DeviceView: TextView? = null
    private var v267SetupView: TextView? = null
    private var v267HealthView: TextView? = null
    private var v267ProjectView: TextView? = null
    private var v267AudioView: TextView? = null
    private var v267RecommendationView: TextView? = null
    private var v267CommandShell: View? = null

    private var v269StoryView: TextView? = null
    private var v269AfterShootView: TextView? = null
    private var v269RecentView: TextView? = null
    private var v271ReadyStripView: TextView? = null
    private var v271OutputStripView: TextView? = null
    private var v272SoundStripView: TextView? = null
    private var v273MotionStripView: TextView? = null
    private var v274VaultStripView: TextView? = null
    private var v276SafetyStripView: TextView? = null
    private var v277LightStripView: TextView? = null
    private var v278LiveStatusView: TextView? = null
    private var v278NextBestView: TextView? = null
    private var v278MemoryView: TextView? = null
    private val v278StageChips = mutableMapOf<String, TextView>()
    private var v279HealthView: TextView? = null
    private var v279PriorityView: TextView? = null
    private var v279ContinuityView: TextView? = null
    private var v279SceneView: TextView? = null
    private var v279AssistView: TextView? = null
    private var v279TakeView: TextView? = null
    private val v279StageChips = mutableMapOf<String, TextView>()
    private var v280CoverageView: TextView? = null
    private var v280NextShotView: TextView? = null
    private var v280SessionView: TextView? = null
    private var v280DirectorView: TextView? = null
    private val v280ShotChips = mutableMapOf<Int, TextView>()
    private var v28012RibbonView: TextView? = null
    private var v28012ReadyView: TextView? = null
    private var v28012NextView: TextView? = null
    private var v28012DetailView: TextView? = null
    private var v28013CueView: TextView? = null
    private var v28013ProgressView: TextView? = null
    private var v28018SessionView: TextView? = null
    private var v28018AlertView: TextView? = null
    private var v28019QaView: TextView? = null
    private var v28012PrimaryAction: Button? = null
    private var consoleStageGrid: ProductionConsoleBank? = null
    private var consoleActionStage: String? = null
    private var consoleRecommendation: TextView? = null
    private var consoleSampleTime: TextView? = null
    private var consoleTypeScale = 1f
    private var consoleSampleElapsed = 0L
    private val consoleSignals = mutableMapOf<String, Button>()
    private var consoleMode: DevelopUgandaCameraPage? = null
    private val v28012StageChips = mutableMapOf<String, TextView>()
    private var v28012SelectedStageId: String? = null
    private val v28012ContextButtons = mutableListOf<Button>()
    private var v275ReadyView: TextView? = null
    private var v275JobView: TextView? = null
    private var v275ContextView: TextView? = null
    private var v275NextView: TextView? = null
    private var v275RecentView: TextView? = null
    private val v275StageChips = mutableMapOf<String, TextView>()
    private var batteryMetric: MetricCardRefs? = null
    private var storageMetric: MetricCardRefs? = null
    private var thermalMetric: MetricCardRefs? = null
    private var readinessMetric: MetricCardRefs? = null
    private var takeMetric: MetricCardRefs? = null
    private var clipMetric: MetricCardRefs? = null
    private var coverageMetric: MetricCardRefs? = null
    private var storyMetric: MetricCardRefs? = null

    private data class CardRefs(
        val title: String,
        val shell: LinearLayout,
        val arrow: TextView,
        val live: TextView?,
        val liveProvider: (() -> String)?,
        val liveColor: Int,
        val stage: String,
        val description: TextView,
        val route: WorkflowRoute,
        val tagLabel: TextView,
    )

    private data class MetricCardRefs(
        val shell: LinearLayout,
        val value: DevelopUgandaLiveMetricTextView,
        val bar: DevelopUgandaEasedMetricBar?,
    )

    private val workloadNumber = Regex(
        """(?<![\w.:])([+-]?\d+(?:[.]\d+)?)(?=\s*(?:%|(?:GB|MB|FPS|DBFS|DB|MS)\b))""",
        RegexOption.IGNORE_CASE,
    )
    private val workloadRolls = mutableMapOf<TextView, ValueAnimator>()
    private var lastRefreshView: TextView? = null
    private val refreshClock = java.text.SimpleDateFormat("HH:mm:ss", Locale.US)

    // The camera service may take much longer than a display frame to enumerate
    // its streams. Read capabilities in the background and reuse them between
    // Home refreshes. Periodically rescan to detect external cameras.
    companion object {
        internal const val ACTION_WORKFLOW = "com.sentongoharuna.pulse.OPEN_WORKFLOW"
        private val cameraSpecWorker = java.util.concurrent.Executors.newSingleThreadExecutor()
    }
    private var deviceSpec: String? = null
    private var deviceSpecAt = 0L
    private var deviceSpecPending = false
    private var deviceSpecAdvanced = false
    private var homeActive = false

    private val liveTick = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed || !homeActive) return
            // A modal editor owns focus. Avoid refreshing the covered cards
            // while someone is adjusting a setting in that editor.
            if (!hasWindowFocus() || Session20.paused(this@DevelopUgandaGeneralHubActivity)) {
                handler.postDelayed(this, 800L)
                return
            }
            v28012SafeUi("LIVE CARDS TICK") { refreshLiveCards(animated = true) }
            if (v267AutoRefreshEnabled()) v28012SafeUi("V267 COMMAND TICK") { refreshV267CommandCenter(animated = true) }
            v28012SafeUi("V269 STORY TICK") { refreshV269StoryCommand(animated = true) }
            v28012SafeUi("V271 COACH TICK") { refreshV271LiveStrip(animated = true) }
            v28012SafeUi("V272 SOUND TICK") { refreshV272SoundStrip(animated = true) }
            v28012SafeUi("V273 MOTION TICK") { refreshV273MotionStrip(animated = true) }
            v28012SafeUi("V274 VAULT TICK") { refreshV274VaultStrip(animated = true) }
            v28012SafeUi("V276 SAFETY TICK") { refreshV276SafetyStrip(animated = true) }
            v28012SafeUi("V277 LIGHT TICK") { refreshV277LightingStrip(animated = true) }
            v28012SafeUi("V278 WORKFLOW TICK") { refreshV278WorkflowHome(animated = true) }
            v28012SafeUi("V279 SHOOTING TICK") { refreshV279ActiveShooting(animated = true) }
            v28012SafeUi("V280 DIRECTOR TICK") { refreshV280SmartDirector(animated = true) }
            val consoleRate = v267Prefs().getInt("console_ui_refresh", 0)
            if (consoleStageGrid?.isShown == true && consoleRate != 2 &&
                (consoleRate == 0 || android.os.SystemClock.elapsedRealtime() - consoleSampleElapsed >= 10_000L)) {
                v28012SafeUi("V28012 CONSOLE TICK") { refreshV28012ProWorkflowConsole(animated = true) }
            }
            v28012SafeUi("V275 CONTROL TICK") { refreshV275ControlSurface(animated = true) }
            lastRefreshView?.apply {
                val firstUpdate = compoundDrawablesRelative[0] == null
                text = "READOUT UPDATE • ${refreshClock.format(java.util.Date())}"
                if (firstUpdate) {
                    val indicator = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(androidx.core.content.ContextCompat.getColor(context, R.color.du_signal_update))
                        setBounds(0, 0, dp(7), dp(7))
                    }
                    compoundDrawablePadding = dp(6)
                    setCompoundDrawablesRelative(indicator, null, null, null)
                }
            }
            handler.postDelayed(this, if (v267AutoRefreshEnabled()) 1600L else 3200L)
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    return try {
        super.dispatchTouchEvent(ev)
    } catch (t: Throwable) {
        DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "TOUCH DISPATCH", t)
        Toast.makeText(this, "ACTION BLOCKED • ${t.javaClass.simpleName}", Toast.LENGTH_SHORT).show()
        true
    }
}

    private var recovery20=false
    private fun addRecovery20(){
        if(Build.VERSION.SDK_INT<25)return
        val app=applicationContext
        kotlin.concurrent.thread(name="DU shortcut"){
            runCatching{
                val service=app.getSystemService(android.content.pm.ShortcutManager::class.java)
                if(service.dynamicShortcuts.none{it.id=="clear20"}){
                    val shortcut=android.content.pm.ShortcutInfo.Builder(app,"clear20")
                        .setShortLabel("Restore clear rings")
                        .setIntent(Intent(app,DevelopUgandaGeneralHubActivity::class.java).setAction("du.camera.RESTORE20"))
                        .build()
                    service.addDynamicShortcuts(listOf(shortcut))
                }
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if(intent.action=="du.camera.RESTORE20"){
            recovery20=true
            AlertDialog.Builder(this).setTitle("Restore clear rings?")
                .setMessage("Restore the live camera, 20% dimming and automatic layout. Keep your saved looks, photos and videos.")
                .setNegativeButton("Cancel"){_,_->finish()}.setOnCancelListener{finish()}
                .setPositiveButton("Restore"){_,_->
                    LensGlass16.recover(this)
                    Glass992.save(this,Crystal992())
                    LensGlass16.prefs(this).edit().putInt("finder.dim",0).apply()
                    startActivity(Intent(this,DevelopUgandaAllProCameraActivity::class.java))
                    finish()
                }.show()
            return
        }
        if(intent.action==Intent.ACTION_MAIN)addRecovery20()
        if(intent.action==Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER) &&
            checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED &&
            Studio41.on(this,Cam19.MAIN,98)){
            runCatching{androidx.camera.lifecycle.ProcessCameraProvider.getInstance(applicationContext)}
        }
        initialAppearance = DevelopUgandaAppearance.snapshot(this)
        glassLaunch93=Glass93.config(this)
        runCatching { DevelopUgandaV28019FieldReliability.beginSession(this) }
            .onFailure { DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V28019 SESSION START", it) }
        val recoveryNeedsReview = runCatching {
            DevelopUgandaV276RecordingSafety.reconcileInterruptedSession(this)
        }.onFailure {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V276 STARTUP RECONCILE", it)
        }.getOrDefault(false)
        // Only a launcher tap should take this path. Explicit Workflow and widget
        // intents belong here, even when the last used camera was different.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
            Cloud84.launch(this)
            if(WidgetAccess107Activity.offer(this)){
                startActivity(Intent(this,WidgetAccess107Activity::class.java).putExtra("initial",true).putExtra("recover",recoveryNeedsReview))
                finish()
                return
            }
            val camera = Intent(this, DevelopUgandaAllProCameraActivity::class.java)
                .putExtra(DevelopUgandaAllProCameraActivity.RECOVERY_CHECK, recoveryNeedsReview)
            try {
                startActivity(camera)
                finish()
                return
            } catch (failure: android.content.ActivityNotFoundException) {
                DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "OPEN MAIN CAMERA", failure)
                // Keep the existing recovery dashboard reachable after a launch failure.
            }
        }
        try {
            setContentView(present(buildHome()))
            ModeFaces.handle(this)
            if(intent.action==ACTION_WORKFLOW)intent.getStringExtra(ProductionPath56.extra)?.let{stage->
                intent.removeExtra(ProductionPath56.extra)
                handler.post{if(!isFinishing && !isDestroyed)checklist56(stage)}
            }
        } catch (t: Throwable) {
            android.util.Log.e("DU_STARTUP", "Unable to build the studio home", t)
            runCatching { DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "GENERAL HUB BUILD", t) }
            try {
                setContentView(buildV28012SafeRecoveryHome(t))
            } catch (recoveryFailure: Exception) {
                android.util.Log.w("DU_STARTUP", "Recovery dashboard unavailable", recoveryFailure)
                val fallback = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(24), dp(24), dp(24), dp(24))
                    addView(TextView(context).apply { text = "Dashboard unavailable. Camera and recovery are available below." })
                    addView(Button(context).apply {
                        text = "Open Main Camera"
                        setOnClickListener {
                            startActivity(Intent(this@DevelopUgandaGeneralHubActivity, DevelopUgandaAllProCameraActivity::class.java))
                        }
                    })
                    addView(Button(context).apply {
                        text = "Open Recovery Center"
                        setOnClickListener {
                            startActivity(Intent(this@DevelopUgandaGeneralHubActivity, DevelopUgandaV276RecoveryCenterActivity::class.java))
                        }
                    })
                }
                setContentView(fallback)
            }
        }
        if (intent.action != ACTION_WORKFLOW) handler.postDelayed({
            runCatching { DevelopUgandaV270Guidance.maybeShowFirstUse(this) }
                .onFailure { DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "FIRST USE GUIDE", it) }
        }, 450L)
        if (recoveryNeedsReview) handler.post { showInterruptedTakeReview() }
    }

    private fun present(view: View): View {
        DevelopUgandaBroadcastPresentation.decorate(view, DevelopUgandaModeProfiles.selected(this))
        return LensPane16(this,DevelopUgandaFivemods12HomeShell.wrap(this, view))
    }

    override fun onResume() {
        super.onResume()
        if (recovery20)return
        if (isFinishing) return
        if(glassLaunch93!=null && glassLaunch93!=Glass93.config(this)){recreate();return}
        if(shown59!=null && shown59!=choice59()){recreate();return}
        homeActive = true
        deviceSpecAt = 0L
        monitor?.reload()
        workspaceWidgets?.refresh()
        pageControls.refresh()
        refreshModeSelection?.invoke()
        if (initialAppearance != DevelopUgandaAppearance.snapshot(this)) {
            recreate()
            return
        }
        v28012SafeUi("LIVE CARDS") { refreshLiveCards(animated = false) }
        v28012SafeUi("V267 COMMAND") { refreshV267CommandCenter(animated = false) }
        v28012SafeUi("V269 STORY") { refreshV269StoryCommand(animated = false) }
        v28012SafeUi("V271 COACH") { refreshV271LiveStrip(animated = false) }
        v28012SafeUi("V272 SOUND") { refreshV272SoundStrip(animated = false) }
        v28012SafeUi("V273 MOTION") { refreshV273MotionStrip(animated = false) }
        v28012SafeUi("V274 VAULT") { refreshV274VaultStrip(animated = false) }
        v28012SafeUi("V276 SAFETY") { refreshV276SafetyStrip(animated = false) }
        v28012SafeUi("V277 LIGHT") { refreshV277LightingStrip(animated = false) }
        v28012SafeUi("V278 WORKFLOW") { refreshV278WorkflowHome(animated = false) }
        v28012SafeUi("V279 SHOOTING") { refreshV279ActiveShooting(animated = false) }
        v28012SafeUi("V280 DIRECTOR") { refreshV280SmartDirector(animated = false) }
        v28012SafeUi("V28012 CONSOLE") { refreshV28012ProWorkflowConsole(animated = false) }
        v28012SafeUi("V275 CONTROL") { refreshV275ControlSurface(animated = false) }
        runCatching { DevelopUgandaV28019FieldReliability.markHubResume(this) }
            .onFailure { DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V28019 HUB RESUME", it) }
        v28012SafeUi("HUB ROUTE STATE") { DevelopUgandaV28012RuntimeGuard.markReturnedToHub(this) }
        handler.removeCallbacks(liveTick)
        v28012SafeUi("HUB LIVE STATUS") {
            if (liveCardDataEnabled()) handler.postDelayed(liveTick, 500L)
        }

        v28012SafeUi("HUB STAGES") { restartFlowMotion() }

        if (hasResumedOnce) {
            lastOpenedCard?.let { card ->
                if (workflowMotionEnabled() && StudioCardStyle.entry(this, StudioCardStyle.Role.ROUTE) != StudioCardStyle.Entry.STILL) {
                    card.animate().cancel()
                    card.scaleX = 1.015f
                    card.scaleY = 1.015f
                    card.alpha = 0.86f
                    card.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity)
                        .start()
                }
            }
        }
        hasResumedOnce = true
    }

    override fun onPause() {
        homeActive = false
        super.onPause()
        handler.removeCallbacks(liveTick)
        workloadRolls.values.toList().forEach(ValueAnimator::end)
        workloadRolls.clear()
        DevelopUgandaStatusMotion.stopAll(this)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun v258Prefs() =
        duSharedPreferences("develop_uganda_v258_live_workflow_home", MODE_PRIVATE)

    private fun v257MotionPrefs() =
        duSharedPreferences("develop_uganda_v257_record_core_motion", MODE_PRIVATE)

    private fun v256Prefs() =
        duSharedPreferences("develop_uganda_v256_tactile_clean_cam", MODE_PRIVATE)

    private fun v259Prefs() =
        duSharedPreferences("develop_uganda_v259_smart_shoot_media", MODE_PRIVATE)

    private fun v260Prefs() =
        duSharedPreferences("develop_uganda_v260_project_control_failsafe", MODE_PRIVATE)

    private fun v267Prefs() =
        duSharedPreferences("develop_uganda_v267_live_spec_command_center", MODE_PRIVATE)

    private fun v267LiveSpecEnabled(): Boolean =
        v267Prefs().getBoolean("live_spec_data", true)

    private fun v267AutoRefreshEnabled(): Boolean =
        v267Prefs().getBoolean("auto_refresh", true)

    private fun v267QuickControlsEnabled(): Boolean =
        v267Prefs().getBoolean("quick_controls", true)

    private fun v267CommandMotionEnabled(): Boolean =
        DevelopUgandaMotionPreferences.animationAllowed(this) &&
            v267Prefs().getBoolean("command_motion", true)

    private fun v267AdvancedSpecsEnabled(): Boolean =
        v267Prefs().getBoolean("advanced_specs", true)

    private fun v260ProjectStatus(): String {
        val p = v260Prefs()
        if (!p.getBoolean("project_mode", true)) return "PROJECT OFF"
        val project = p.getString("project_name", "FIELD PROJECT") ?: "FIELD PROJECT"
        val camera = p.getString("camera_name", "CAM A") ?: "CAM A"
        val scene = p.getInt("scene_number", 1).coerceIn(1, 999)
        val take = p.getInt("take_number", 1).coerceIn(1, 999)
        return "%s • %s • S%03d T%03d".format(Locale.US, project, camera, scene, take)
    }

    private fun workflowMotionEnabled(): Boolean =
        DevelopUgandaMotionPreferences.animationAllowed(this)

    private fun workflowMotionStyle(): String = when (DevelopUgandaMotionPreferences.level(this)) {
        DevelopUgandaMotionLevel.FULL -> "NORMAL"
        DevelopUgandaMotionLevel.STANDARD -> "SUBTLE"
        DevelopUgandaMotionLevel.OFF -> "REDUCED"
    }

    private fun liveCardDataEnabled(): Boolean =
        v258Prefs().getBoolean("live_card_data", true)

    private var shown59:Pair<Cam19,Pro59.Spec>?=null
    private fun choice59():Pair<Cam19,Pro59.Spec>{
        val page=DevelopUgandaModeProfiles.selected(this).page
        return page to Pro59.read(this,page)
    }
    private fun buildHome(): View {
        val choice=choice59()
        shown59=choice
        Pro59.attach(this,choice.first)
        val compact=choice.second.sections
        val header59=Workflow59(this)
        val scroll = ScrollView(this).apply {
            tag="du20.workflowScroll"
            setBackgroundColor(ink)
            isFillViewport = true
            clipToPadding = false
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(12), space(12), space(12), space(24))
            setBackgroundColor(ink)
        }

        fun workflowSection(stage: String, title: String): TextView {
            buildingStage = stage
            val heading = section(page, title)
            val look=InterfaceSkin.active(this)
            if(StudioHardware.on(look) && look.flag("indexPlates") && SwitchDesign.raised(this)) {
                val index=WorkflowSetup.stages.indexOf(stage)+1
                val plate=StageIndex(index,look.stage(stage)).apply {setBounds(0,0,dp(36),dp(24))}
                heading.setCompoundDrawablesRelative(plate,null,null,null)
                heading.compoundDrawablePadding=dp(9)
            }
            val controls=pageControls.panel(stage) { openWorkflowMap(stage) }
            if(stage in ProductionPath56.stages && controls is ViewGroup){
                controls.addView(WorkflowSetup.button(this,"$stage checklist","path56_stage_$stage"){checklist56(stage)})
            }
            if(compact && stage in ProductionPath56.stages){
                // The unfolded layout omits hidden top-level views when pairing cards.
                // Keep the panel attached to its visible disclosure across every reflow.
                page.addView(Workflow59(this).apply{
                    tag=DevelopUgandaAdaptivePageLayout.TAG_FULL_SPAN
                    this.stage(ProductionPath56.stages.indexOf(stage),controls){checklist56(stage)}
                    addView(controls,LinearLayout.LayoutParams(-1,-2))
                })
            } else page.addView(controls)
            return heading
        }

        val stageLinks = mutableListOf<Pair<String, View>>("Home" to scroll)
        homeActions.clear()
        homeActions["home.camera"] = OperatorAction("home.camera","Home","Choose camera") {
            val modes=DevelopUgandaModeProfiles.all()
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Choose camera")
                .setSingleChoiceItems(modes.map { it.displayName }.toTypedArray(),modes.indexOf(DevelopUgandaModeProfiles.selected(this))) { dialog,i ->
                    DevelopUgandaModeProfiles.rememberSelected(this,modes[i].page); refreshModeSelection?.invoke(); dialog.dismiss()
                }.setNegativeButton("Cancel",null).show()
        }
        val hero = panelBlock().apply {
            tag = "studio_home_card"
            val skin=InterfaceSkin.active(context)
            val compactTitle=resources.configuration.screenWidthDp<520
            val titleRow = LinearLayout(this@DevelopUgandaGeneralHubActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleRow.addView(
                text(if(compactTitle)"Tools" else "Develop Uganda",16f,white,false).apply {
                    tag = "du_page_title"
                    androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(this,12,21,1,android.util.TypedValue.COMPLEX_UNIT_SP)
                    isSingleLine = false
                    maxLines = 2
                    setHorizontallyScrolling(false)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            val help = text("ⓘ", 18f, gold, true).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                contentDescription = "How to use develop.uganda"
                setOnClickListener {
                    WorkflowTouch.action(this)
                    DevelopUgandaV270Guidance.showWorkflow(this@DevelopUgandaGeneralHubActivity)
                }
            }
            val session = StudioSwitchboard(this@DevelopUgandaGeneralHubActivity)
            fun customize() {
                InterfaceStudio(this@DevelopUgandaGeneralHubActivity) { this@DevelopUgandaGeneralHubActivity.recreate() }.show()
            }
            titleRow.addView(WorkflowSetup.button(this@DevelopUgandaGeneralHubActivity,if(compactTitle)"UI" else "Interface Studio","home_interface") {
                customize()
            }.apply {
                contentDescription="Interface Studio"
                setTextColor(skin.accent)
                minWidth=0
                minimumWidth=0
                setPaddingRelative(dp(6),0,dp(6),0)
                if(!compactTitle)studioMark("settings",skin.accent)
            },LinearLayout.LayoutParams(if(compactTitle)dp(48) else -2,dp(48)).apply { marginEnd=dp(5) })
            titleRow.addView(WorkflowSetup.button(this@DevelopUgandaGeneralHubActivity,"Shot path","home_shot_path") {
                StudioPath.show(this@DevelopUgandaGeneralHubActivity,session.current) { session.sync() }
            }.apply {
                if(!compactTitle)studioMark("workflow",studioTint(DevelopUgandaCameraPage.MAIN))
                minWidth=dp(48)
                minimumWidth=dp(48)
                setPaddingRelative(dp(7),dp(5),dp(7),dp(5))
            },LinearLayout.LayoutParams(-2,dp(48)).apply { marginEnd=dp(5) })
            titleRow.addView(help, LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(titleRow,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(10) })

            val home = this@DevelopUgandaGeneralHubActivity
            addView(Task992.badge(home,"Workflow"),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
            if(skin.flag("rail") && !skin.customDeck)addView(session.rail,LinearLayout.LayoutParams(-1,-2).apply {bottomMargin=dp(9)})
            addView(PictureHome23(home){session.current.page},LinearLayout.LayoutParams(-1,-2))
            val profiles = DevelopUgandaModeProfiles.all()
            val capture = FilledHomeColumn(home)
            val workspace = FilledHomeColumn(home)
            val videoDesk=HomeVideo(home){refreshModeSelection?.invoke()}
            fun heading(value: String) = text(value, 14f, white, true).apply {
                androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
                setPadding(0, dp(4), 0, dp(6))
            }
            val deck=skin.deck
            workspace.addView(session.header)
            val modeRow = CameraBank(home,skin)
            val purpose = StudioCardCaption(home).apply {
                tag = "workspace_mode_caption"
                WorkflowMenuStyle.description(this)
                minLines = 2
                setPadding(0, dp(6), 0, dp(8))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }
            val openCamera = v267ActionButton("Open camera", gold) { v267OpenSelectedMode() }.apply {
                tag = "du_primary_action"
            }
            val photoTools=StudioTileGrid(home,112,2).apply {tag="photo_shortcuts"}
            val photoChoice=WorkflowSetup.button(home,"Photo quality","home_photo_quality") {
                PhotoLab.show(home,DevelopUgandaModeProfiles.selected(home).page) {refreshModeSelection?.invoke()}
            }.apply { minHeight=dp(48);studioMark("clarity",skin.accent) }
            val still=WorkflowSetup.button(home,"Take photo","home_open_photo"){
                PhotoLab.launch(home,DevelopUgandaModeProfiles.selected(home).page)
            }.apply {minHeight=dp(48);studioMark("MAIN",skin.stage("Prepare"))}
            photoTools.addView(photoChoice);photoTools.addView(still)
            val movieTools=StudioTileGrid(home,112,2).apply {tag="movie_shortcuts"}
            val movieChoice=WorkflowSetup.button(home,"Video quality","home_movie_quality") {
                Footage.panel(home,DevelopUgandaModeProfiles.selected(home).page) {refreshModeSelection?.invoke()}
            }.apply {minHeight=dp(48);studioMark("resolution",skin.stage("Shoot"))}
            val movie=WorkflowSetup.button(home,"Open video","home_open_movie") {
                Footage.open(home,DevelopUgandaModeProfiles.selected(home).page)
            }.apply {minHeight=dp(48);studioMark("review",skin.stage("Deliver"))}
            movieTools.addView(movieChoice);movieTools.addView(movie)
            val choices = profiles.map { mode ->
                val name = when (mode.page) {
                    DevelopUgandaCameraPage.TIKTOK -> "TikTok"
                    else -> mode.shortName.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                }
                v267ActionButton(name, mode.chromeAccentColor) {
                    DevelopUgandaModeProfiles.rememberSelected(home, mode.page)
                    refreshModeSelection?.invoke()
                }.also { button ->
                    button.tag = "home_mode_${mode.page.name}"
                    StudioCardStyle.bind(button, StudioCardStyle.Role.CAMERA, mode.chromeAccentColor)
                    button.isSingleLine = true
                    button.studioMark(mode.page.name,studioTint(mode.page),true)
                    button.minHeight=dp(58)
                    button.setPaddingRelative(dp(5),dp(8),dp(5),dp(8))
                    modeRow.place(button,profiles.indexOf(mode))
                }
            }
            val quick=LinearLayout(home).apply {
                tag="home_camera_switches"
                orientation=LinearLayout.VERTICAL
                visibility=if(skin.flag("homeSwitches",skin.graphite))View.VISIBLE else View.GONE
            }
            fun cameraShortcuts(page:DevelopUgandaCameraPage) {
                if(quick.visibility!=View.VISIBLE)return
                quick.removeAllViews()
                val settings=WorkflowSetup.prefs(home)
                val fullKey="finder.$page.full"
                val bank=CameraSwitches(home,page)
                val h=heading(studioName(page)+" camera controls")
                quick.addView(h)
                WorkflowSetup.toggleFor(home,quick,"Fill screen","home_fill","Shoot",
                    {!FinderPlan.read(home,page).full}) { fill->
                    settings.edit().putBoolean(fullKey,!fill).apply()
                }
                for((group,id,title) in listOf(Triple("composition","guides","Composition guides"),
                    Triple("clarity","peak","Loupe focus peaking"))){
                    val option=bank.groups.firstOrNull{it.key==group}?.options?.firstOrNull{it.id==id} ?:continue
                    WorkflowSetup.toggleFor(home,quick,title,"home_quick_"+id,"Shoot",option.read,option.write)
                }
                h.contentDescription=studioName(page)+" camera controls. Use the camera view menu to restore inherited framing."
            }
            refreshModeSelection = {
                val selected = DevelopUgandaModeProfiles.selected(home)
                cameraShortcuts(selected.page)
                for ((index, button) in choices.withIndex()) {
                    button.isSelected = profiles[index].page == selected.page
                    if(deck==ConsoleStyle.LINES)button.setTextColor(if(button.isSelected)skin.accent else skin.ink)
                    if(deck==ConsoleStyle.SAMPLER){
                        val label=studioName(profiles[index].page)
                        button.text=(if(button.isSelected)"● " else "")+"0"+(index+1)+"\n"+label
                    }
                }
                videoDesk.refresh()
                val recipe=PhotoPlan.read(home,selected.page)
                val lines=FinderPlan.read(home,selected.page).lines
                movie.contentDescription="Open video with "+(if(lines==0)"device preview" else lines.toString()+"p preview requested")
                photoChoice.text="Photo quality"
                still.text="Photo  ·  "+recipe.name
                still.contentDescription="Open photo camera. "+recipe.name
                val guidance = DevelopUgandaCameraModeRoutes.guidance(selected.page)
                purpose.showLines(guidance.first, guidance.second)
                if (consoleStageGrid != null) refreshV28012ProWorkflowConsole(animated = false)
                val modeName = if (selected.page == DevelopUgandaCameraPage.TIKTOK) "TikTok" else selected.shortName.lowercase(Locale.US)
                openCamera.text = "Open $modeName camera"
                openCamera.contentDescription = "Open ${selected.displayName}"
                openCamera.studioMark(selected.page.name,white)
                when(deck){
                    ConsoleStyle.SAMPLER -> {
                        openCamera.setCompoundDrawablesRelative(null,null,null,null)
                        openCamera.isSingleLine=false
                        openCamera.minHeight=dp(66)
                        openCamera.text="OPEN\n"+studioName(selected.page).uppercase(Locale.US)
                    }
                    ConsoleStyle.DASH -> {
                        openCamera.setCompoundDrawablesRelative(null,null,null,null)
                        openCamera.isSingleLine=false
                        openCamera.text="OPEN\n"+studioName(selected.page)
                    }
                    ConsoleStyle.TAPE -> openCamera.text="Open  ·  "+studioName(selected.page)
                    else -> Unit
                }
                StudioCardStyle.bind(openCamera,StudioCardStyle.Role.CAMERA,studioTint(selected.page),true)
                session.sync()
            }
            refreshModeSelection?.invoke()
            val deskOnRight=resources.configuration.screenWidthDp>=620 && skin.layout!="Stacked"
            if(deskOnRight)workspace.addView(videoDesk,0,LinearLayout.LayoutParams(-1,-2).apply {bottomMargin=dp(6)})
            val shortcutsQ=v267ActionButton("Q Main", cyan) {
                startActivity(Intent(home, DevelopUgandaAllProCameraActivity::class.java)
                    .putExtra("v275_open_pro_settings", true))
            }.apply {
                tag = "home_qcam"
                contentDescription = "Q Main. Open Main Camera quick controls"
                minHeight = dp(48)
                StudioCardStyle.bind(this, StudioCardStyle.Role.CAMERA, cyan)
            }
            openCamera.minHeight=dp(if(deck==ConsoleStyle.SAMPLER)66 else 48)
            if(deck==ConsoleStyle.SAMPLER)shortcutsQ.minHeight=dp(66)
            fun put(v:View){capture.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)})}
            fun knobs(){if(skin.flag("knobs"))put(session.rack)}
            fun pair(){
                put(LinearLayout(home).apply{
                    addView(openCamera,LinearLayout.LayoutParams(0,-2,if(deck==ConsoleStyle.CERAMIC)1f else 1.8f))
                    addView(shortcutsQ,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(5)})
                })
            }
            put(WorkflowSetup.button(home,"Camera controls","home_camera_controls59"){
                session.current.show(home){session.sync()}
            })
            when(deck){
                ConsoleStyle.CERAMIC->{put(modeRow);knobs();pair()}
                ConsoleStyle.LINES->{put(modeRow);pair();knobs()}
                ConsoleStyle.SAMPLER->{
                    put(LinearLayout(home).apply{
                        gravity=Gravity.CENTER_VERTICAL
                        addView(modeRow,LinearLayout.LayoutParams(0,-2,2f))
                        addView(LinearLayout(home).apply{
                            orientation=LinearLayout.VERTICAL
                            addView(shortcutsQ,LinearLayout.LayoutParams(-1,-2))
                            addView(openCamera,LinearLayout.LayoutParams(-1,-2).apply {topMargin=dp(4)})
                        },LinearLayout.LayoutParams(0,-2,1.05f).apply{marginStart=dp(5)})
                    })
                    knobs()
                }
                ConsoleStyle.MIXER->{
                    put(LinearLayout(home).apply{
                        gravity=Gravity.CENTER_VERTICAL
                        if(skin.flag("knobs"))addView(session.rack,LinearLayout.LayoutParams(0,-2,2.55f))
                        addView(modeRow,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(3)})
                    })
                    pair()
                }
                ConsoleStyle.DASH->{
                    knobs()
                    put(LinearLayout(home).apply{
                        gravity=Gravity.CENTER_VERTICAL
                        addView(modeRow,LinearLayout.LayoutParams(0,-2,1f))
                        addView(openCamera,LinearLayout.LayoutParams(dp(98),dp(98)).apply{marginStart=dp(4)})
                    })
                    put(shortcutsQ)
                }
                ConsoleStyle.TAPE->{put(modeRow);knobs();pair()}
            }
            put(quick)
            if(skin.flag("rail") && skin.customDeck)put(session.rail)
            put(purpose)
            if(!deskOnRight)put(videoDesk)
            capture.addView(movieTools,LinearLayout.LayoutParams(-1,-2).apply {topMargin=dp(5)})
            homeActions["home.video"]=OperatorAction("home.video","Home","Video quality"){movieChoice.performClick()}
            capture.addView(photoTools,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(5) })
            homeActions["home.photo"]=OperatorAction("home.photo","Home","Photo quality") { photoChoice.performClick() }
            val direct=StudioTileGrid(home,112,2)
            val report=WorkflowSetup.button(home,"Camera report","home_camera_report"){ CameraReportActivity.open(home) }
                .apply { minHeight=dp(48);studioMark("resolution",skin.accent) }
            direct.addView(report)
            direct.addView(WorkflowSetup.button(home,"Video path","home_video_path") { videoDesk.path() }.apply {
                minHeight=dp(48);studioMark("workflow",skin.stage("Direct"))
            })
            capture.addView(direct,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(5) })
            homeActions["home.video_path"]=OperatorAction("home.video_path","Home","Video path"){videoDesk.path()}
            homeActions["home.master"]=OperatorAction("home.master","Prepare","Video master"){VideoDesk.show(home,session.current.page){refreshModeSelection?.invoke()}}
            homeActions["home.filereport"]=OperatorAction("home.filereport","Review","File report"){VideoReport.show(home,session.current.page)}
            homeActions["home.camera_report"]=OperatorAction("home.camera_report","Home","Camera report"){report.performClick()}
            val readings=FieldMonitor(home)
            monitor=readings
            capture.addView(readings,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(8) })
            homeActions["home.open_camera"]=OperatorAction("home.open_camera","Home","Open selected camera"){ v267OpenSelectedMode() }
            homeActions["home.qmain"]=OperatorAction("home.qmain","Home","Q Main"){ shortcutsQ.performClick() }
            val mediaRoutes = listOf("Gallery" to GalleryActivity::class.java, "Editor" to DevelopUgandaEditorActivity::class.java,
                "LUT studio" to DevelopUgandaColorStudioActivity::class.java, "Media vault" to DevelopUgandaV274MediaVaultActivity::class.java,
                "Delivery queue" to DevelopUgandaDeliveryQueueActivity::class.java)
            val prefs = v267Prefs()
            val grid = StudioTileGrid(home, 114, 2).apply { tag = "workspace_shortcuts" }
            fun tile(title: String, icon: Int, open: () -> Unit) =
                v267ActionButton(title, cyan, open).apply {
                    homeActions["home."+title] = OperatorAction("home."+title,"Workspace",title,open)
                    studioIcon(icon)
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    minHeight = dp(48)
                    setPaddingRelative(space(12), space(7), space(8), space(7))
                    StudioCardStyle.bind(this, StudioCardStyle.Role.WORKSPACE)
                }
            fun pins() = (0..1).map { i ->
                mediaRoutes.firstOrNull { it.first == prefs.getString("workspace_pin_$i", null) } ?: mediaRoutes[i]
            }
            fun drawPins() {
                grid.removeAllViews()
                pins().forEachIndexed { i, route ->
                    val icon = if (route.second == DevelopUgandaEditorActivity::class.java) R.drawable.studio_edit else R.drawable.studio_gallery
                    grid.addView(tile(route.first, icon) { v267Open(route.second) }.apply { tag = "workspace_pin_$i" })
                }
            }
            drawPins()
            capture.addView(heading("Workspace").apply { setPadding(dp(3),dp(10),0,dp(6)) })
            capture.addView(grid)
            for ((title,target) in mediaRoutes) homeActions["home."+title] = OperatorAction("home."+title,"Workspace",title){ v267Open(target) }
            val workflowActions = StudioTileGrid(home,114,2)
            workflowActions.addView(WorkflowSetup.button(home,"My workflow","home_my_workflow",::showOperatorWorkflow))
            workflowActions.addView(WorkflowSetup.button(home,"Review take","home_review_take") { ReviewSource.open(home) })
            (workflowActions.getChildAt(0) as Button).studioMark("workflow",studioTint(DevelopUgandaCameraPage.TIKTOK))
            (workflowActions.getChildAt(1) as Button).studioMark("review",studioTint(DevelopUgandaCameraPage.STATUS))
            workflowActions.addView(WorkflowSetup.button(home,"Production checklist","path56_home"){checklist56("Home")})
            workflowActions.addView(WorkflowSetup.button(home,"Interview take files","path56_files_home"){TakeFiles56.show(home)})
            capture.addView(workflowActions,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(5) })
            val fast = StudioTileGrid(home,119,2)
            fast.addView(WorkflowSetup.button(home,"Find switch","home_find_switch") {
                SwitchFinder(home,session.current){session.sync()}.show()
            }.apply {studioMark("finder",skin.stage("Shoot"))})
            fast.addView(WorkflowSetup.button(home,"Clarity looks","home_recipes") {
                ClarityLooks.show(home,session.current.page) {session.sync()}
            }.apply {studioMark("clarity",skin.stage("Review"))})
            capture.addView(fast,LinearLayout.LayoutParams(-1,-2).apply {topMargin=dp(6)})
            val setup = StudioTileGrid(home, 135, 4)
            setup.addView(tile("Camera settings", R.drawable.studio_camera) { v267Open(DevelopUgandaV275CameraSettingsActivity::class.java) })
            setup.addView(tile("Workflow settings", R.drawable.studio_settings) { v267Open(DevelopUgandaV275WorkflowSettingsActivity::class.java) })
            setup.addView(tile("Card appearance", R.drawable.studio_settings) {
                StudioCardSettings.show(home) { home.recreate() }
            })
            setup.addView(tile("Edit shortcuts", R.drawable.studio_edit) {
                DevelopUgandaDialogStyler.PageBuilder(home).setTitle("Edit workspace shortcuts")
                    .setItems(pins().mapIndexed { i, route -> "Shortcut ${i+1} · ${route.first}" }.toTypedArray()) { _, slot ->
                        val current = pins()
                        DevelopUgandaDialogStyler.PageBuilder(home).setTitle("Choose a shortcut")
                            .setSingleChoiceItems(mediaRoutes.map { it.first }.toTypedArray(), mediaRoutes.indexOf(current[slot])) { dialog, choice ->
                                val picked = mediaRoutes[choice]
                                val edit = prefs.edit().putString("workspace_pin_$slot", picked.first)
                                if (picked == current[1-slot]) edit.putString("workspace_pin_${1-slot}", current[slot].first)
                                edit.apply()
                                dialog.dismiss()
                                drawPins()
                            }.setNegativeButton("Cancel", null).show()
                    }.show()
            })
            setup.addView(tile("Workflow map", R.drawable.studio_settings) { openWorkflowMap() }
                .apply { tag = "workspace_workflow_map" })
            setup.addView(tile("Operator setups", R.drawable.studio_edit) {
                WorkflowSetup.setups(home) { applyWorkflowSetup() }
            }.apply { tag = "workspace_operator_setups" })
            val widgetRow=StudioTileGrid(home,128,2)
            workspaceWidgets = FieldWidgets.Workspace(home).also { widgetRow.addView(it) }
            val design=WorkflowSetup.button(home,"Widgets & switches","home_widget_studio") {
                WidgetStudio.show(home) {
                    session.sync()
                    pageControls.refresh()
                    readings.reload()
                    workspaceWidgets?.refresh()
                }
            }.apply {
                minHeight=dp(48)
                setTextColor(WidgetStudio.copper)
            }
            widgetRow.addView(design)
            capture.addView(widgetRow)
            val floating=WorkflowSetup.button(home,"Camera Island   /   Live controls","home_island15") {
                IslandDesk.open(home,session.current.page)
            }.apply { minHeight=dp(48);setTextColor(SignalLights.MINT) }
            capture.addView(WorkflowSetup.button(home,"Field Studio   /   40 tools","home_studio19"){Studio19.open(home,session.current.page)})
            capture.addView(floating)
            homeActions["home.island15"]=OperatorAction("home.island15","Home","Camera Island and clarity"){floating.performClick()}
            homeActions["home.widget_studio"]=OperatorAction("home.widget_studio","Home","Widgets & switches") { design.performClick() }
            val homeItems = linkedMapOf<String,View>(
                "Video desk" to videoDesk, "Video path" to direct.getChildAt(1),
                "Video shortcuts" to movieTools,"Photo shortcuts" to photoTools,
                "Live readings" to readings, "Camera guidance" to purpose,
                "Camera mode buttons" to modeRow, "Open camera" to openCamera,
                "Q Main shortcut" to shortcutsQ,
                "Media shortcuts" to grid, "My workflow" to workflowActions.getChildAt(0),
                "Review take" to workflowActions.getChildAt(1)
            )
            for (i in 0 until setup.childCount) {
                val item = setup.getChildAt(i) as? Button ?: continue
                homeItems[item.text.toString()] = item
            }
            homeItems.putAll(videoDesk.parts)
            val operator = WorkflowSetup.prefs(home)
            refreshHomeLayout = {
                for ((name,item) in homeItems) item.visibility =
                    if (operator.getBoolean("home.show.$name",true)) View.VISIBLE else View.GONE
            }
            val shortcuts = StudioTileGrid(home,115,2)
            shortcuts.addView(WorkflowSetup.button(home,"All switches","desk_settings") {
                session.current.show(home) { session.sync() }
            }.apply { studioMark("settings",studioTint(DevelopUgandaCameraPage.MAIN)); minHeight=dp(48) })
            shortcuts.addView(WorkflowSetup.button(home,"12 tools","desk_tools") {
                StudioToolActions.directory(home)
            }.apply { studioMark("tools",studioTint(DevelopUgandaCameraPage.INTERVIEW)); minHeight=dp(48) })
            for (group in session.current.groups.sortedBy { skin.tools.indexOf(it.key).let { n -> if(n<0)100 else n } }) {
                val action=tile(group.title,R.drawable.studio_camera) { session.current.openTool(home,group.key) }
                action.tag="home_"+group.key
                val row=session.row(group,action)
                homeItems[group.title]=row
                workspace.addView(row)
            }
            workspace.addView(shortcuts,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(7) })
            if(skin.flag("hint"))workspace.addView(text("Hold a tool for settings. Slide its switch to change it." +
                if(skin.flag("knobs")) " "+deck.description else "",12f,muted,false).apply {
                setPadding(dp(4),dp(8),0,dp(4))
            })
            homeItems["Camera dial"]=session.dial
            homeItems["All switches"]=shortcuts.getChildAt(0)
            homeItems["12 tools"]=shortcuts.getChildAt(1)
            homeItems["Shot path"]=titleRow.findViewWithTag<View>("home_shot_path")
            homeItems["Find switch"]=fast.getChildAt(0)
            homeItems["Clarity looks"]=fast.getChildAt(1)
            homeActions["home.find"]=OperatorAction("home.find","Home","Find switch") { SwitchFinder(home,session.current){session.sync()}.show() }
            homeActions["home.recipes"]=OperatorAction("home.recipes","Home","Clarity looks") { ClarityLooks.show(home,session.current.page) {session.sync()} }
            homeActions["home.plan"]=OperatorAction("home.plan","Home","Shot desk") { session.openStep() }
            homeActions["home.interface"]=OperatorAction("home.interface","Home","Interface Studio") { customize() }
            homeActions["home.desk"]=OperatorAction("home.desk","Home","Camera switches") { session.current.show(home) { session.sync() } }
            homeActions["home.path"]=OperatorAction("home.path","Home","Shot path") { StudioPath.show(home,session.current) { session.sync() } }
            homeActions["home.tools"]=OperatorAction("home.tools","Home","12 Main camera tools") { StudioToolActions.directory(home) }
            session.sync()
            val layoutButton = tile("Home layout",R.drawable.studio_settings) {
                val box = WorkflowSetup.column(home)
                for ((name,_) in homeItems) WorkflowSetup.toggle(home,box,name,"home.show.$name",
                    { operator.getBoolean("home.show.$name",true) }) { show ->
                    operator.edit().putBoolean("home.show.$name",show).apply()
                    refreshHomeLayout?.invoke()
                }
                val layoutDialog=WorkflowSetup.sheet(home,"Home layout",box)
                box.addView(WorkflowSetup.button(home,"Restore default layout","home_layout_reset") {
                    val edit=operator.edit()
                    for(name in homeItems.keys) edit.remove("home.show.$name")
                    edit.apply(); refreshHomeLayout?.invoke(); layoutDialog.dismiss()
                })
            }.apply { tag="home_layout_options" }
            setup.addView(layoutButton)
            if(compactTitle)setup.addView(tile("Interface Studio",R.drawable.studio_settings) { customize() }.apply { tag="studio_customise" })
            refreshHomeLayout?.invoke()
            val display=v267ActionButton("Display · ${DevelopUgandaResponsiveDeviceLayout.summary(home)}", muted) {
                DevelopUgandaResponsiveDeviceLayout.showChooser(home, onChanged = { home.recreate() })
            }.apply { minHeight=dp(48) }
            setup.addView(display)
            addView(StudioHomePanes(home).apply {
                tag = "studio_home_panes"
                if(skin.flag("toolsFirst",false)) { addView(workspace);addView(capture) }
                else { addView(capture);addView(workspace) }
            })
            addView(heading("Studio settings").apply { setPadding(dp(3),dp(12),0,dp(8)) })
            addView(setup)
            workspaceWidgets?.let { addView(it.panel) }
            DevelopUgandaV28012RuntimeGuard.lastCrashSummary(this@DevelopUgandaGeneralHubActivity)?.let { crash ->
                addView(text(crash, 7.2f, red, true).apply {
                    setPadding(0, space(7), 0, space(2))
                    maxLines = 3
                })
            }
            lastRefreshView = text("READOUT UPDATE • —", 9f, muted, false).apply {
                typeface = Typeface.MONOSPACE
                setPadding(0, space(5), 0, 0)
            }
            addView(lastRefreshView)
        }
        val hub=this
        header59.home(hero,{p->
            DevelopUgandaModeProfiles.rememberSelected(hub,p)
            hub.recreate()
        },{v267OpenSelectedMode()},{
            CameraSwitches(hub,choice.first).show(hub){refreshModeSelection?.invoke()}
        },{checklist56("Home")},{
            startActivity(Intent(ModeManager.intent(hub,choice.first,ShootMode.VIDEO)).putExtra("picture31",true))
        })
        val first59=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL
            addView(header59,LinearLayout.LayoutParams(-1,-2))
            addView(hero,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(8)})
        }
        page.addView(first59)
        val console = buildV28012ProWorkflowConsole()
        val consolePrefs = v267Prefs()
        var expanded = consolePrefs.getBoolean("show_production_console", false)
        lateinit var disclosure: Button
        disclosure = v267ActionButton("Production console", gold) {
            expanded = !expanded
            consolePrefs.edit().putBoolean("show_production_console", expanded).apply()
            console.visibility = if (expanded) View.VISIBLE else View.GONE
            if (expanded) v28012SafeUi("V28012 CONSOLE") { refreshV28012ProWorkflowConsole(false) }
            disclosure.isSelected = expanded
            disclosure.text = if (expanded) "Hide production console ▴" else "Show production console ▾"
            disclosure.contentDescription = disclosure.text
        }.apply {
            tag = "home_production_console_toggle"
            isSelected = expanded
            text = if (expanded) "Hide production console ▴" else "Show production console ▾"
            contentDescription = text
        }
        console.tag = "home_production_console_body"
        console.visibility = if (expanded) View.VISIBLE else View.GONE
        page.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(4))
            addView(disclosure, LinearLayout.LayoutParams(-1, dp(48)))
            addView(console)
        })

        stageLinks += "Prepare" to workflowSection("Prepare", "Prepare the shoot")
        page.addView(routeCard("Camera switches","Set inspection, capture, guides, matching and colour by camera.",cyan,
            DevelopUgandaCameraHealthActivity::class.java,openAction={
                CameraSwitches(this,DevelopUgandaModeProfiles.selected(this).page).show(this) { refreshModeSelection?.invoke() }
            },linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="desk_prepare_card" })
        page.addView(routeCard("Live island","Set gestures, camera readings, progress and review actions.",cyan,
            CameraIslandActivity::class.java,openAction={ IslandDesk.open(this,DevelopUgandaModeProfiles.selected(this).page,4) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="is17_prepare_card" })
        page.addView(routeCard("Clarity settings","Choose higher bitrate masters independently for each camera.",cyan,
            DevelopUgandaCameraHealthActivity::class.java,openAction={ Clarity.prepare(this) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="clarity_prepare_card" })
        page.addView(routeCard("Shot match reference","Choose a take and send a still to a camera before filming.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java,openAction={ ReviewSource.open(this,inspectMatch=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="match_prepare_card" })
        page.addView(
            routeCard(
                "Story planner",
                "Plan the next shot, rate takes and choose where the story will go.",
                gold,
                DevelopUgandaV269SmartStoryDeskActivity::class.java
            ) { DevelopUgandaV269StoryDeskStore.commandSummary(this) }
        )
        page.addView(
            routeCard(
                "Camera health",
                "Check available lenses, storage, battery and temperature before a long take.",
                cyan,
                DevelopUgandaCameraHealthActivity::class.java
            ) { cameraHealthStatus() }
        )
        page.addView(
            routeCard(
                "Brand and metadata",
                "Choose the branding and tags for new clips.",
                gold,
                DevelopUgandaBrandMetadataActivity::class.java
            ) {
                val selection = DevelopUgandaBrandMetadataStore.snapshot(this)
                "${selection.enabled.size} tags selected · ${selection.outputProfile} · next BRAND export"
            }
        )

        stageLinks += "Shoot" to workflowSection("Shoot", "Choose a camera")
        page.addView(routeCard("Clarity","Inspect fine detail, tune the filter and choose 4K priority.",cyan,
            DevelopUgandaAllProCameraActivity::class.java,openAction={ Clarity.launch(this) },
            linkedDestinations=setOf(DevelopUgandaStoryPlayerActivity::class.java.name)).apply { tag="clarity_shoot_card" })
        page.addView(routeCard("Shot match","Match the current view to a pinned still with a split, blend or difference view.",cyan,
            DevelopUgandaAllProCameraActivity::class.java,openAction={ ShotMatch.launch(this) },
            linkedDestinations=setOf(DevelopUgandaStoryPlayerActivity::class.java.name)).apply { tag="match_shoot_card" })
        page.addView(routeCard("Frame check","Check RGB clipping and leave room for captions and buttons.",cyan,
            DevelopUgandaAllProCameraActivity::class.java,openAction={ FrameCheck.launch(this) },
            linkedDestinations=setOf(DevelopUgandaStoryPlayerActivity::class.java.name)).apply { tag="frame_shoot_card" })
        page.addView(routeCard("Composition guides","Frame with a spiral, golden triangles, a grid or an interview eyeline.",cyan,
            DevelopUgandaAllProCameraActivity::class.java,openAction={ CompositionGuides.launch(this) },
            linkedDestinations=setOf(DevelopUgandaStoryPlayerActivity::class.java.name)).apply { tag="composition_shoot_card" })
        page.addView(routeCard("Spot colour","Sample a camera frame and save a reference swatch.",cyan,
            DevelopUgandaAllProCameraActivity::class.java, openAction={ SpotColour.launch(this) },
            linkedDestinations=setOf(DevelopUgandaStoryPlayerActivity::class.java.name)).apply { tag="spot_shoot_card" })
        page.addView(routeCard("Recording resolution","Choose the size, fallback, frame rate and range for the active lens.",cyan,
            DevelopUgandaAllProCameraActivity::class.java, openAction={ RecordingResolution.launch(this) },
            linkedDestinations=setOf(DevelopUgandaStoryPlayerActivity::class.java.name)).apply { tag="resolution_shoot_card" })
        DevelopUgandaModeProfiles.all().forEach { profile ->
            page.addView(routeCard(profile) { modeRouteStatus(profile) })
        }
        page.addView(
            routeCard(
                "Light and exposure",
                "Check face exposure, highlights, shadows and flicker on the live preview.",
                gold,
                DevelopUgandaV277LightingExposureActivity::class.java
            ) { DevelopUgandaV277LightingExposure.lightStatus(this) }
        )

        stageLinks += "Direct" to workflowSection("Direct", "Direct and monitor")
        page.addView(routeCard("Shot path","Open the selected camera’s settings, shoot, compare, review and deliver.",cyan,
            LocalDirectorMonitor::class.java,openAction={
                StudioPath.show(this,CameraSwitches(this,DevelopUgandaModeProfiles.selected(this).page)) { refreshModeSelection?.invoke() }
            },linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="desk_direct_card" })
        page.addView(routeCard("Clarity comparison","Choose which cameras show both sides of the detail preview.",cyan,
            LocalDirectorMonitor::class.java,openAction={ Clarity.prepare(this,true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="clarity_direct_card" })
        page.addView(routeCard("Shot match guides","Choose the cameras that display an alignment guide.",cyan,
            LocalDirectorMonitor::class.java,openAction={ ShotMatch.direct(this) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="match_direct_card" })
        page.addView(
            routeCard(
                "Director monitor",
                "Inspect waveforms, RGB levels, framing and audio headroom.",
                cyan,
                LocalDirectorMonitor::class.java
            ) { "Main Camera · ${cameraHealthStatus()}" }
        )
        page.addView(
            routeCard(
                "Remote director",
                "Preview and control the camera from a second Android phone on the same Wi-Fi.",
                gold,
                DevelopUgandaV262RemoteDirectorActivity::class.java
            ) { directorSetupStatus(false) }
        )
        page.addView(
            routeCard(
                "Multi-camera director",
                "Assign cameras A through D and coordinate angles by scene and take.",
                green,
                DevelopUgandaV263MultiCamDirectorActivity::class.java
            ) { "CAM A/B/C/D • MULTI-CAM CONTROL • PROJECT LINKED" }
        )
        page.addView(
            routeCard(
                "Live cut director",
                "Preview the next angle, switch the program feed and save cut metadata.",
                violet,
                DevelopUgandaV264LiveCutDirectorActivity::class.java
            ) { directorSetupStatus(true) }
        )

        stageLinks += "Review" to workflowSection("Review", "Review and color")
        page.addView(routeCard("Review clarity","Inspect a take, read its bitrate and save an enhanced SDR copy.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java,openAction={ ReviewSource.open(this,inspectClarity=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="clarity_review_card" })
        page.addView(routeCard("Review shot match","Compare two moments or match a take with the current camera reference.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java,openAction={ ReviewSource.open(this,inspectMatch=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="match_review_card" })
        page.addView(routeCard("Review frame check","Inspect the saved frame with its original safe zones or your own adjustments.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java,openAction={ ReviewSource.open(this,inspectFrame=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="frame_review_card" })
        page.addView(routeCard("Review composition","Check a saved take against its recorded guides.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java,openAction={ ReviewSource.open(this,inspectGuides=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="composition_review_card" })
        page.addView(routeCard("Compare spot colour","Measure a spot in a saved take against your reference.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java, openAction={ ReviewSource.open(this,inspectColour=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="spot_review_card" })
        page.addView(routeCard("Verify take resolution","Compare a saved video's dimensions with its capture settings.",cyan,
            DevelopUgandaStoryPlayerActivity::class.java, openAction={ ReviewSource.open(this,inspectSize=true) },
            linkedDestinations=DevelopUgandaModeProfiles.all().map { it.destination.name }.toSet()).apply { tag="resolution_review_card" })
        page.addView(
            routeCard(
                "Multi-camera review",
                "Sync review copies, switch angles on a shared timeline and rate takes.",
                green,
                DevelopUgandaV265ProxySyncReviewActivity::class.java
            ) { "PROXIES • SYNC REVIEW • MASTERS STAY LOCAL" }
        )
        page.addView(
            routeCard(
                "LUTs and color",
                "Choose a scene palette and refine the look of a captured clip.",
                violet,
                DevelopUgandaColorStudioActivity::class.java
            ) { "17³ LUT ENGINE • ORIGINAL MASTER PRESERVED" }
        )
        page.addView(
            routeCard(
                "Media vault",
                "Find masters, save frames and mark takes to keep or record again.",
                gold,
                DevelopUgandaV274MediaVaultActivity::class.java
            ) { DevelopUgandaV274MediaVaultStore.hubSummary(this) }
        )
        page.addView(
            routeCard(
                "Recording recovery",
                "Review interrupted sessions and check whether the recording finished.",
                red,
                DevelopUgandaV276RecoveryCenterActivity::class.java
            ) { DevelopUgandaV276RecordingSafety.recoverySummary(this).lineSequence().firstOrNull() ?: "RECOVERY READY" }
        )
        page.addView(
            routeCard(
                "Story packages",
                "Check clips, metadata and ratings before delivery.",
                green,
                DevelopUgandaStoryPackagesActivity::class.java
            ) {
                val free = freeStorageGb()
                "REVIEW / QC • FREE ${if (free >= 0L) "${free}GB" else "UNKNOWN"}"
            }
        )

        stageLinks += "Deliver" to workflowSection("Deliver", "Edit and deliver")
        page.addView(
            routeCard(
                "Delivery queue",
                "Share an original or queue a version for TikTok, Reels, YouTube or WhatsApp.",
                violet,
                DevelopUgandaV274MediaVaultActivity::class.java
            ) { "${DevelopUgandaV274MediaVaultStore.selectedPreset(this)} • QUEUE ${DevelopUgandaV274MediaVaultStore.queue(this).size}" }
        )
        page.addView(
            routeCard(
                "Video editor",
                "Trim or assemble clips, then export a custom portrait, landscape or square MP4.",
                cyan,
                DevelopUgandaEditorActivity::class.java
            ) { "EDITOR • READY" }
        )
        page.addView(
            routeCard(
                "Story delivery",
                "Confirm the shot list and delivery format before sharing the story.",
                gold,
                DevelopUgandaV269SmartStoryDeskActivity::class.java
            ) { "DELIVERY ${DevelopUgandaV269StoryDeskStore.socialPreset(this)} • ${DevelopUgandaV269StoryDeskStore.brandMode(this)}" }
        )

        stageLinks += "Advanced" to workflowSection("Advanced", "Advanced tools")
        page.addView(buildFlowTrack())
        page.addView(buildV280SmartDirector())
        page.addView(buildV279ActiveShootingHome())
        page.addView(buildV275ControlSurface())
        page.addView(buildV277LightingStrip())
        page.addView(buildV276SafetyStrip())
        page.addView(text("LIVE SYSTEM STATUS • V271–V276", 8.4f, muted, true).apply { setPadding(space(3), space(4), 0, space(6)) })
        page.addView(buildV271LiveStrip())
        page.addView(buildV272SoundStrip())
        page.addView(buildV273MotionStrip())
        page.addView(buildV274VaultStrip())
        page.addView(buildV270GuidedWorkflow())
        page.addView(buildV267CommandCenter())
        page.addView(buildV269StoryCommand())

        section(page, "SPECIALIZED PRO CAMERAS • USE WHEN NEEDED")
        page.addView(routeCard("PEOPLE / PORTRAIT FOCUS", "V205 • people, portraits and interviews • AF emphasis", cyan, DevelopUgandaFocusAssistCameraActivity::class.java) { "AF EMPHASIS • PEOPLE" })
        page.addView(routeCard("SUBJECT METERING", "V206 • backlight, windows and mixed-light metering", gold, DevelopUgandaMeteringLockCameraActivity::class.java) { "AE / AWB • SUBJECT" })
        page.addView(routeCard("BUILDINGS / LEVEL", "V207 • architecture, rooms, level and horizon work", green, DevelopUgandaHorizonCameraActivity::class.java) { "LEVEL / HORIZON • READY" })
        page.addView(routeCard("WALK / ACTION STEADY", "V208 • movement, vehicles and stabilization-aware shooting", green, DevelopUgandaSteadyShotCameraActivity::class.java) { "STABILIZATION PATH • READY" })
        page.addView(routeCard("NIGHT / LOW LIGHT", "V209 • dark interiors and night streets • lux-aware guidance", violet, DevelopUgandaNightIntelligenceCameraActivity::class.java) { "LOW LIGHT • LUX AWARE" })
        page.addView(routeCard(DevelopUgandaModeProfiles.interview) { modeRouteStatus(DevelopUgandaModeProfiles.interview) })
        page.addView(routeCard("VERIFIED REPORT", "V212 • site reports / incidents / telemetry / integrity workflow", cyan, DevelopUgandaVerifiedCameraActivity::class.java) { "REPORT / TELEMETRY • READY" })
        page.addView(routeCard("LONG RECORD / THERMAL SAFE", "V213 • long takes and hot-condition protection", red, DevelopUgandaThermalSafeCameraActivity::class.java) { thermalStatusLabel() })
        page.addView(routeCard("CINEMATIC LOOKS", "V214 • cinematic people / travel / creative shooting", violet, DevelopUgandaModeSignatureCameraActivity::class.java) { "CINEMA LOOK PATH • READY" })
        page.addView(routeCard("SMART AUTO", "V215 • automatic guidance when you do not want to choose every mode manually", cyan, DevelopUgandaAutoDirectorCameraActivity::class.java) { "AUTO DIRECTOR • READY" })

        section(page, "PHOTO CAMERAS")
        page.addView(routeCard("PHOTO PRO", "Professional still-photo path", cyan, DevelopUgandaPhotoProCameraActivity::class.java) { "STILL • PRO" })
        page.addView(routeCard("BUILDING PHOTO", "Architecture and building stills", green, DevelopUgandaBuildingPhotoCameraActivity::class.java) { "STILL • ARCHITECTURE" })
        page.addView(routeCard("PEOPLE PHOTO", "Portrait and people stills", gold, DevelopUgandaPeoplePhotoCameraActivity::class.java) { "STILL • PORTRAIT" })
        page.addView(routeCard("NIGHT PHOTO", "Low-light still photography", violet, DevelopUgandaNightPhotoCameraActivity::class.java) { "STILL • LOW LIGHT" })
        page.addView(routeCard("VERIFIED PHOTO", "Evidence / site / documented still-photo path", cyan, DevelopUgandaVerifiedPhotoCameraActivity::class.java) { "STILL • VERIFIED" })

        section(page, "ADVANCED + COMPLETE DECK")
        page.addView(
            routeCard(
                "FULL DECK / ALL WORK",
                "Open the original Newsroom home with the complete history of modules. Use this after the guided core workflow when you need older/specialist tools.",
                gold,
                DevelopUgandaNewsroomActivity::class.java
            ) { DevelopUgandaV270Guidance.auditRoutes(this).shortLabel() }
        )

        section(page, "SYSTEM PRINCIPLE")
        page.addView(
            infoCard(
                "FUNCTION FIRST • NO FAKE BUTTONS",
                "V280/12 is cumulative on the V280/11 preservation master. All V235→V280 systems remain; the new Pro Workflow Console connects them into PREPARE → SHOOT → DIRECT/MONITOR → REVIEW/COLOR → EDIT/DELIVER. It reads real saved/device state, opens verified existing functions, keeps Remote/Multi-Cam/Live Cut/Proxy/Story/Safety/Audio/Lighting/Smart Director intact and never overwrites the original Clean Master.",
                green
            )
        )

        scroll.addView(page, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        DevelopUgandaAdaptivePageLayout.attach(this, scroll, page, fullSpanCount = 2)
        DevelopUgandaFivemods8Theme.enforceTouchTargets(scroll)
        scroll.post { if(hero.isShown)animateEntrance(hero) }
        val nav = WorkflowPageNavigation.bar(this,scroll,stageLinks)
        for ((stage,_) in stageLinks) homeActions["section."+stage] = OperatorAction("section."+stage,"Navigation","Go to "+stage) {
            val button=nav.findViewsWithTextForHome(stage)
            button?.performClick()
        }
        return WorkflowPageNavigation.frame(scroll,nav)
    }

    private fun View.findViewsWithTextForHome(stage: String): View? {
        val found = ArrayList<View>()
        findViewsWithText(found,"Jump to $stage",View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
        return found.firstOrNull { it.contentDescription=="Jump to $stage" }
    }

    private inline fun v28012SafeUi(area: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            val fault = DevelopUgandaV28012RuntimeGuard.recordUiFault(this, area, t)
            showUiFault(fault)
        }
    }

    private fun faultAreaKey(area: String): String = area.removeSuffix(" TICK")

    private fun showUiFault(fault: DevelopUgandaV28012RuntimeGuard.UiFault) {
        val key = faultAreaKey(fault.area)
        // Some legacy panels are intentionally absent from the dense hub. Their
        // faults still need a visible owner, so attach them to the always-present
        // Field Reliability console instead of recording them silently.
        val markerAnchor = faultAnchor(key) ?: v28012RibbonView ?: cards.firstOrNull()?.shell
        val marker = uiFaultMarkers[key] ?: markerAnchor?.let { anchor ->
            val parent = anchor.parent as? ViewGroup ?: return@let null
            text("⚠ $key • DATA UNKNOWN", 8f, muted, true).apply {
                alpha = 0.72f
                gravity = Gravity.CENTER_VERTICAL
                setPadding(space(8), space(8), space(8), space(8))
                minHeight = dp(48)
                isClickable = true
                isFocusable = true
                setOnClickListener { showFaultDialog(tag as? DevelopUgandaV28012RuntimeGuard.UiFault) }
                val markerIndex = (parent.indexOfChild(anchor) + 1).coerceIn(0, parent.childCount)
                parent.addView(this, markerIndex)
                uiFaultMarkers[key] = this
            }
        }
        if (marker != null) {
            marker.tag = fault
            marker.text = "⚠ $key • ${fault.exception.substringAfterLast('.')}"
            marker.visibility = View.VISIBLE
        } else if (fault.area.startsWith("BUTTON") || fault.area.startsWith("CONTEXT")) {
            Toast.makeText(this, "ACTION FAILED • ${fault.exception.substringAfterLast('.')}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun faultAnchor(area: String): View? = when (area) {
        "LIVE CARDS" -> cards.firstOrNull()?.shell
        "V267 COMMAND" -> v267CommandShell
        "V269 STORY" -> v269StoryView
        "V271 COACH" -> v271ReadyStripView
        "V272 SOUND" -> v272SoundStripView
        "V273 MOTION" -> v273MotionStripView
        "V274 VAULT" -> v274VaultStripView
        "V275 CONTROL" -> v275ReadyView
        "V276 SAFETY" -> v276SafetyStripView
        "V277 LIGHT" -> v277LightStripView
        "V278 WORKFLOW" -> v278LiveStatusView
        "V279 SHOOTING" -> v279HealthView
        "V280 DIRECTOR" -> v280CoverageView
        "V28012 CONSOLE" -> v28012RibbonView
        else -> null
    }

    private fun showFaultDialog(fault: DevelopUgandaV28012RuntimeGuard.UiFault?) {
        val value = fault ?: DevelopUgandaV28012RuntimeGuard.latestUiFault(this)
        val message = value?.let {
            "AREA: ${it.area}\nEXCEPTION: ${it.exception}\nMESSAGE: ${it.message}\nTIMESTAMP: ${it.timestampMs}"
        } ?: "No recorded UI fault is available."
        DevelopUgandaDialogStyler.PlatformPageBuilder(this)
            .setTitle("Panel data unavailable")
            .setMessage(message)
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun showFullCrashReport() {
        val report = text(
            DevelopUgandaV28012RuntimeGuard.fullCrashReport(this),
            11f,
            white,
            false,
        ).apply {
            typeface = Typeface.MONOSPACE
            setPadding(space(16), space(16), space(16), space(16))
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(ink)
            addView(report)
        }
        DevelopUgandaDialogStyler.PlatformPageBuilder(this)
            .setTitle("Runtime report")
            .setView(scroll)
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun buildV28012SafeRecoveryHome(error: Throwable): View {
        val scroll = ScrollView(this).apply { setBackgroundColor(ink) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(18), space(28), space(18), space(28))
        }
        page.addView(text("develop.uganda • SAFE HOME", 19f, white, true))
        page.addView(text("A first-page module failed, but the app stayed open instead of closing.", 10f, gold, true).apply { setPadding(0, space(8), 0, space(6)) })
        page.addView(text("${error.javaClass.simpleName} • ${(error.message ?: "no message").take(220)}", 8f, red, false))
        val selectedMode = DevelopUgandaModeProfiles.selected(this)
        page.addView(
            v267ActionButton("OPEN LAST MODE • ${selectedMode.shortName}", selectedMode.chromeAccentColor) {
                v267OpenSelectedMode()
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, space(50)).apply { topMargin = space(14) },
        )
        val otherModesScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val otherModes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        DevelopUgandaModeProfiles.all().filterNot { it.page == selectedMode.page }.forEachIndexed { index, profile ->
            otherModes.addView(
                v267ActionButton(profile.shortName, profile.chromeAccentColor) {
                    DevelopUgandaModeProfiles.rememberSelected(this, profile.page)
                    v267Open(profile.destination)
                },
                LinearLayout.LayoutParams(dp(112), dp(48)).apply {
                    if (index > 0) leftMargin = space(8)
                },
            )
        }
        otherModesScroll.addView(otherModes)
        page.addView(otherModesScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, space(56)).apply { topMargin = space(8) })
        page.addView(v267ActionButton("RETRY FULL HOME", gold) {
    runCatching { buildHome() }
        .onSuccess { setContentView(present(it)) }
        .onFailure {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this@DevelopUgandaGeneralHubActivity, "SAFE HOME RETRY", it)
            setContentView(present(buildV28012SafeRecoveryHome(it)))
        }
}, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, space(50)).apply { topMargin = space(8) })

        page.addView(v267ActionButton("SHOW LAST CRASH REPORT", violet) {
            showFullCrashReport()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, space(50)).apply { topMargin = space(8) })
        scroll.addView(page)
        DevelopUgandaAdaptivePageLayout.attach(this, scroll, page, fullSpanCount = 1)
        DevelopUgandaFivemods8Theme.enforceTouchTargets(scroll)
        return scroll
    }

    private fun buildV28012ProWorkflowConsole(): View {
        val prefs = v267Prefs()
        fun option(key: String) = prefs.getInt("console_ui_" + key, 0)
        val scale = when (option("type")) { 1 -> 1.15f; 2 -> 1.3f; else -> 1f }
        val gap = when (option("spacing")) { 1 -> 2; 2 -> 7; else -> 4 }
        val shell = panelBlock().apply { StudioCardStyle.bind(this, StudioCardStyle.Role.CONSOLE) }
        consoleTypeScale = scale
        fun group() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun label(title: String, size: Float, colour: Int, bold: Boolean = false) =
            text(title, size * scale, colour, bold).apply { setPadding(0, space(gap), 0, space(gap)) }
        fun heading(title: String) = label(title, 14f, white, true).apply {
            androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
        }
        val choices = linkedMapOf<String, Pair<String, View>>()
        fun item(key: String, title: String, view: View): View {
            choices[key] = title to view
            if (view is Button && view.hasOnClickListeners()) homeActions["console."+key] =
                OperatorAction("console."+key,"Console",title){ view.performClick() }
            return view
        }
        fun readout(parent: LinearLayout, key: String, title: String, colour: Int, size: Float = 12f): TextView {
            val line = label("Checking…", size, colour).apply { tag = "console_$key" }
            parent.addView(item(key, title, line))
            return line
        }
        fun button(title: String, action: () -> Unit) = v267ActionButton(title, cyan, action).apply {
            minHeight = dp(48)
            isSingleLine = false
            setPaddingRelative(space(8), space(gap), space(8), space(gap))
            textSize = 13f * scale
            StudioCardStyle.bind(this, StudioCardStyle.Role.CONSOLE)
        }

        shell.addView(heading("Production console"))
        val summary = group()
        shell.addView(summary)
        v28012RibbonView = readout(summary, "project", "Project ribbon", cyan, 13f)
        v28018SessionView = readout(summary, "session", "Live session", white)
        v28018AlertView = readout(summary, "alerts", "Operator priority and alerts", gold)
        v28019QaView = readout(summary, "qa", "Field quality", green)
        v28012ReadyView = readout(summary, "ready_line", "Readiness headline", green, 15f)
        consoleRecommendation = readout(summary, "recommendation", "Next recommended action", gold, 14f)
        v28012DetailView = readout(summary, "reason", "Recommendation detail", muted)
        consoleSampleTime = readout(summary, "updated", "Reading time", muted, 11f)

        val bank = ProductionConsoleBank(this, 142, 4, option("bank"))
        bank.cells.tag = "console_metric_grid"
        val metricCells = mutableMapOf<String, View>()
        fun metric(key: String, title: String, accent: Int, bounded: Boolean): MetricCardRefs {
            val refs = liveMetricCard(title, accent, bounded)
            val wrap = FrameLayout(this).apply {
                tag = "console_metric_$key"
                addView(refs.shell, FrameLayout.LayoutParams(-1, -2))
            }
            refs.value.textSize = refs.value.textSize / resources.displayMetrics.scaledDensity * scale
            metricCells[key] = item(key, title, wrap)
            return refs
        }
        batteryMetric = metric("battery", "Battery", green, true)
        storageMetric = metric("storage", "Free storage", cyan, false)
        thermalMetric = metric("thermal", "Thermal", red, false)
        readinessMetric = metric("readiness", "Readiness", gold, true)
        takeMetric = metric("take", "Take", violet, false)
        clipMetric = metric("clips", "Clips", green, false)
        coverageMetric = metric("coverage", "Coverage", cyan, true)
        storyMetric = metric("story", "Story progress", gold, true)
        ProductionConsoleControls.readingOrder(prefs).forEach { bank.addCell(metricCells.getValue(it)) }
        val track = group()
        shell.addView(track)
        track.addView(bank)
        val workflow = group()
        track.addView(workflow)
        v28013CueView = readout(workflow, "cue", "Operator cue", cyan)
        v28013ProgressView = readout(workflow, "flow", "Workflow progress", muted)
        v28012NextView = readout(workflow, "active_stage", "Selected stage", white, 14f)
        val stages = ProductionConsoleBank(this, 154, 5, option("stages"))
        stages.cells.tag = "console_stage_grid"
        consoleStageGrid = stages
        workflow.addView(item("stage_bank", "Stage cards", stages))
        v28012PrimaryAction = button("Open camera health") { v28012OpenSelectedStage() }.apply {
            tag = "console_stage_action"
        }.also { workflow.addView(item("primary", "Stage action", it)) }

        val stageTools = StudioTileGrid(this, 118, 4).apply { tag = "console_stage_tools" }
        repeat(4) {
            val control = button("Stage tool") {}
            v28012ContextButtons += control
            stageTools.addView(control)
        }
        workflow.addView(item("tools", "Stage shortcuts", stageTools))
        val actions = StudioTileGrid(this, 116, 4)
        fun action(key: String, title: String, click: () -> Unit) {
            actions.addView(item(key, title, button(title, click).apply { tag = "console_$key" }))
        }
        action("auto", "Auto next") {
            prefs.edit().remove("console_stage_" + DevelopUgandaModeProfiles.selected(this).page.name).apply()
            v28012SelectedStageId = null
            DevelopUgandaV28012ProWorkflowConsole.clearManualStage(this)
            refreshV28012ProWorkflowConsole(false)
        }
        action("reference", "Compare readings") { WorkflowStageInspector.show(this, "Production") }
        action("master", "Master check") {
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Master check")
                .setMessage(DevelopUgandaV28018LiveOperatorIntelligence.masterSummary(DevelopUgandaV28012ProWorkflowConsole.snapshot(this)))
                .setPositiveButton("Done", null).show()
        }
        action("report", "Field QA report") {
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Field QA report")
                .setMessage(DevelopUgandaV28019FieldReliability.fullReport(this, DevelopUgandaV28012ProWorkflowConsole.snapshot(this)))
                .setPositiveButton("Done", null).show()
        }
        action("run_sheet", "Production run sheet") { ProductionRunSheet.show(this) }
        action("shot_list", "Shot checklist") {
            ProductionConsoleControls.shotList(this) { refreshV28012ProWorkflowConsole(false) }
        }
        shell.addView(actions)

        val details = group().apply { tag = "console_diagnostics" }
        val detailsToggle = button("Production checks") {}.apply { tag = "console_diagnostics_toggle" }
        shell.addView(detailsToggle)
        shell.addView(details)
        val signals = StudioTileGrid(this, 155, 3)
        details.addView(signals)
        fun signal(key: String, title: String, target: Class<out Activity>) {
            val view = button(title) { v267Open(target) }.apply {
                tag = "console_signal_$key"
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setPaddingRelative(space(12), space(8), space(12), space(8))
            }
            consoleSignals[key] = view
            signals.addView(item("signal_$key", title, view))
        }
        signal("audio", "Audio input", DevelopUgandaAudioGuardCameraActivity::class.java)
        signal("light", "Lighting", DevelopUgandaV277LightingExposureActivity::class.java)
        signal("safety", "Recording safety", DevelopUgandaV276RecoveryCenterActivity::class.java)
        signal("story", "Next shot", DevelopUgandaV269SmartStoryDeskActivity::class.java)
        signal("media", "Take review", DevelopUgandaV274MediaVaultActivity::class.java)
        signal("delivery", "Delivery queue", DevelopUgandaDeliveryQueueActivity::class.java)
        fun displayDetails() {
            val available = consoleSignals.values.any { it.visibility == View.VISIBLE }
            val open = prefs.getBoolean("console_diagnostics_open", false)
            detailsToggle.visibility = if (available) View.VISIBLE else View.GONE
            detailsToggle.text = if (open) "Hide production checks ▴" else "Show production checks ▾"
            detailsToggle.isSelected = open
            androidx.core.view.ViewCompat.setStateDescription(detailsToggle, if (open) "Expanded" else "Collapsed")
            details.visibility = if (open && available) View.VISIBLE else View.GONE
        }
        detailsToggle.setOnClickListener {
            prefs.edit().putBoolean("console_diagnostics_open", !prefs.getBoolean("console_diagnostics_open", false)).apply()
            displayDetails()
        }
        val settingsRow = StudioTileGrid(this, 120, 3)
        val refresh = button("Refresh readings") { refreshV28012ProWorkflowConsole(false) }
        refresh.tag = "console_refresh"
        settingsRow.addView(refresh)
        val settings = button("Visible controls") {}.apply { tag = "console_customize" }
        settingsRow.addView(settings)
        settingsRow.addView(button("Layout and appearance") {
            ProductionConsoleControls.layout(this, prefs) { recreate() }
        }.apply { tag = "console_layout" })
        shell.addView(settingsRow)
        fun applyLayout() {
            for ((key, choice) in choices) {
                choice.second.visibility = if (prefs.getBoolean("console_visible_$key", true)) View.VISIBLE else View.GONE
            }
            val first = if (prefs.getBoolean("console_health_first", true)) bank else workflow
            if (track.getChildAt(0) !== first) { track.removeView(first); track.addView(first, 0) }
            displayDetails()
        }
        settings.setOnClickListener {
            val keys = choices.keys.sortedBy { if (it == "battery") "" else choices.getValue(it).first }
            val labels = keys.map { choices.getValue(it).first } + listOf("Readings before stages", "Detailed stage summaries")
            val checked = BooleanArray(labels.size) { i -> when (i) {
                keys.size -> prefs.getBoolean("console_health_first", true)
                keys.size + 1 -> prefs.getBoolean("console_stage_details", true)
                else -> prefs.getBoolean("console_visible_" + keys[i], true)
            } }
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Visible console controls")
                .setMultiChoiceItems(labels.toTypedArray(), checked.copyOf()) { _, i, on -> checked[i] = on }
                .setNeutralButton("Restore defaults") { _, _ ->
                    val edit = prefs.edit().remove("console_health_first").remove("console_stage_details")
                    keys.forEach { edit.remove("console_visible_$it") }
                    edit.apply()
                    applyLayout()
                    refreshV28012ProWorkflowConsole(false)
                }.setNegativeButton("Cancel", null).setPositiveButton("Apply") { _, _ ->
                    val edit = prefs.edit().putBoolean("console_health_first", checked[keys.size])
                        .putBoolean("console_stage_details", checked.last())
                    keys.forEachIndexed { i, key -> edit.putBoolean("console_visible_$key", checked[i]) }
                    edit.apply()
                    applyLayout()
                    refreshV28012ProWorkflowConsole(false)
                }.show()
        }
        applyLayout()
        v28012SafeUi("V28012 CONSOLE") { refreshV28012ProWorkflowConsole(animated = false) }
        return shell
    }

    private fun refreshV28012ProWorkflowConsole(animated: Boolean) {
        if (v28012RibbonView == null) return
        val snap = runCatching { DevelopUgandaV28012ProWorkflowConsole.snapshot(this) }.getOrElse {
            v267SetLiveText(v28012RibbonView, "PROJECT • SNAPSHOT FAILED • TAP FAULT MARKER", false)
            v267SetLiveText(v28012ReadyView, "READINESS UNKNOWN • LIVE STATE UNAVAILABLE", false)
            v267SetLiveText(v28018AlertView, "Device readings unavailable", false)
            v28012PrimaryAction?.isEnabled = false
            v267SetLiveText(v28012NextView, "Waiting for current stage data", false)
            listOf(consoleRecommendation, consoleSampleTime, v28018SessionView, v28019QaView, v28012DetailView,
                v28013CueView, v28013ProgressView).forEach { view -> v267SetLiveText(view, "Reading unavailable", false) }
            consoleSignals.values.forEach { view -> view.text = view.text.toString().substringBefore('\n') + "\nReading unavailable" }
            v28012StageChips.values.forEach { view -> view.text = view.text.toString().substringBefore('\n') }
            hideConsoleMetrics()
            throw it
        }
        val selectedMode = DevelopUgandaModeProfiles.selected(this)
        val modeStages = selectedMode.stages
        val changedMode = selectedMode.page != consoleMode
        val prefs = v267Prefs()
        if (changedMode) {
            val saved = prefs.getString("console_stage_" + selectedMode.page.name, null)
            val stage = modeStages.firstOrNull { it.id == saved }
            v28012SelectedStageId = stage?.id
            if (stage != null) DevelopUgandaV28012ProWorkflowConsole.selectStage(this, DevelopUgandaV28012ProWorkflowConsole.shellStage(stage))
            else if (consoleMode != null || prefs.contains("console_has_mode_selection"))
                DevelopUgandaV28012ProWorkflowConsole.clearManualStage(this)
        }
        val active = DevelopUgandaV28012ProWorkflowConsole.activeStage(this, snap)
        val manual = DevelopUgandaV28012ProWorkflowConsole.manualStage(this) != null
        val lively = animated && prefs.getInt("console_ui_motion", 0) == 0 &&
            workflowMotionEnabled() && StudioCardStyle.words(this) != StudioCardStyle.Words.STATIC
        refreshConsoleMetrics(snap, lively)
        consoleSampleElapsed = android.os.SystemClock.elapsedRealtime()
        v267SetLiveText(consoleSampleTime, "Read at " + refreshClock.format(java.util.Date()), false)
        v28012PrimaryAction?.isEnabled = true
        v267SetLiveText(v28012RibbonView, selectedMode.displayName + "  ·  " + DevelopUgandaV28012ProWorkflowConsole.statusRibbon(snap), lively)
        v267SetLiveText(consoleRecommendation, "Next action  ·  " + DevelopUgandaV28012ProWorkflowConsole.nextAction(snap), lively)
        fun signal(key: String, label: String, detail: String) {
            val view = consoleSignals[key] ?: return
            val value = label + "\n" + detail
            if (view.text.toString() != value) view.text = value
        }
        signal("audio", "Audio input", snap.audio + " · " + snap.audioLock)
        signal("light", "Lighting", snap.light)
        signal("safety", "Recording safety", snap.safety)
        signal("story", "Next shot", snap.storyShot + " · " + snap.storyProgress + "% complete")
        signal("media", "Take review", "${snap.clipCount} clips · ${snap.bestCount} best · ${snap.lastRating}")
        signal("delivery", "Delivery queue", snap.deliveryPreset + " · " + snap.deliveryQueue + " queued")
        v267SetLiveText(v28018SessionView, "LIVE SESSION • ${DevelopUgandaV28018LiveOperatorIntelligence.sessionBar(snap)}", lively)
        val alerts = buildList {
            if (snap.recoveryNeeded) add("Recording recovery pending")
            if (snap.thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) add("Thermal: ${snap.thermal.lowercase(Locale.ROOT)}")
            if (snap.battery in 0..15) add("Battery at ${snap.battery}%")
            if (snap.freeGb in 0L..4L) add("Only ${snap.freeGb} GB free")
        }
        val attention = if (alerts.isEmpty()) DevelopUgandaV28018LiveOperatorIntelligence.alert(snap)
            else alerts.joinToString(" · ")
        v267SetLiveText(v28018AlertView, DevelopUgandaV28018LiveOperatorIntelligence.operatorPriority(snap) + "  ·  " + attention, lively)
        val qa = DevelopUgandaV28019FieldReliability.report(this, snap)
        v267SetLiveText(v28019QaView, "FIELD QA • ${qa.summary} • SESSION ${qa.uptime}", lively)
        v28019QaView?.setTextColor(when { qa.score >= 90 -> green; qa.score >= 70 -> gold; else -> red })
        v267SetLiveText(v28012ReadyView, DevelopUgandaV28012ProWorkflowConsole.readinessHeadline(snap).lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }, lively)
        v267SetLiveText(v28012DetailView, DevelopUgandaV28012ProWorkflowConsole.nextActionDetail(snap), lively)
        v267SetLiveText(v28013CueView, "OPERATOR CUE • ${DevelopUgandaV28013StableMasterRefinement.operatorCue(snap)}", lively)
        v267SetLiveText(v28013ProgressView, "FLOW • ${DevelopUgandaV28013StableMasterRefinement.progressLine(this, snap)} • ${DevelopUgandaV28013StableMasterRefinement.operatorReason(snap)}", lively)
        v28012ReadyView?.setTextColor(when {
            snap.recoveryNeeded || snap.readiness < 55 -> red
            snap.readiness < 75 -> gold
            else -> green
        })

        val grid = consoleStageGrid ?: return
        if (changedMode) {
            consoleMode = selectedMode.page
            grid.cells.removeAllViews()
            v28012StageChips.clear()
            for (stage in modeStages) {
                val chip = v267ActionButton(stage.label, selectedMode.chromeAccentColor) {
                    v28012SelectedStageId = stage.id
                    prefs.edit().putString("console_stage_" + selectedMode.page.name, stage.id)
                        .putBoolean("console_has_mode_selection", true).apply()
                    DevelopUgandaV28012ProWorkflowConsole.selectStage(this, DevelopUgandaV28012ProWorkflowConsole.shellStage(stage))
                    refreshV28012ProWorkflowConsole(animated = true)
                }.apply {
                    tag = "console_stage_${stage.id}"
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setPaddingRelative(space(12), space(6), space(8), space(6))
                    minHeight = dp(54)
                    textSize = 12f * consoleTypeScale
                    StudioCardStyle.bind(this, StudioCardStyle.Role.CONSOLE, selectedMode.chromeAccentColor)
                }
                v28012StageChips[stage.id] = chip
                grid.addCell(chip)
            }
        }
        val activeId = v28012SelectedStageId ?: when (active) {
            DevelopUgandaV28012ProWorkflowConsole.STAGE_SHOOT -> "RECORD"
            else -> null
        }
        val activeModeStage = modeStages.firstOrNull { it.id == activeId }
            ?: DevelopUgandaModeProfiles.stageForDetailed(this, DevelopUgandaV28012ProWorkflowConsole.stageLabel(active))
        val detailed = prefs.getBoolean("console_stage_details", true)
        modeStages.forEachIndexed { index, stage ->
            val isActive = stage.id == activeModeStage?.id
            val state = if (isActive) (if (manual) "Selected" else "Suggested") else "Open"
            val summary = ProductionConsoleControls.stageDetail(this, stage, selectedMode, snap)
            v28012StageChips[stage.id]?.apply {
                val title = "${index + 1}  ${stage.label}  ·  $state"
                val value = if (detailed) title + "\n" + summary else title
                if (text.toString() != value) text = value
                contentDescription = "${stage.label}. $state. $summary"
                isSelected = isActive
                setTextColor(if (isActive) white else muted)
            }
        }
        val stageLabel = activeModeStage?.label ?: DevelopUgandaV28012ProWorkflowConsole.stageLabel(active)
        val source = if (manual) "Selected" else "Suggested"
        v267SetLiveText(v28012NextView, "$source stage  ·  $stageLabel", lively)
        val route = ProductionConsoleControls.route(activeModeStage?.id, selectedMode, snap.recoveryNeeded)
        v28012PrimaryAction?.apply {
            text = route.label
            contentDescription = route.label
            consoleActionStage = activeModeStage?.id
        }
        configureV28012ContextControls(active)
    }

    private fun configureV28012ContextControls(stage: Int) {
        fun set(index: Int, label: String, action: () -> Unit) {
            val button = v28012ContextButtons.getOrNull(index) ?: return
            button.text = label
            button.contentDescription = label
            button.setOnClickListener {
                v28012SafeUi("CONTEXT BUTTON • $label") { action() }
            }
        }
        when (stage) {
            DevelopUgandaV28012ProWorkflowConsole.STAGE_PREPARE -> {
                set(0, "Camera health") { v267Open(DevelopUgandaCameraHealthActivity::class.java) }
                set(1, "Camera settings") { v267Open(DevelopUgandaV275CameraSettingsActivity::class.java) }
                set(2, "Workflow settings") { v267Open(DevelopUgandaV275WorkflowSettingsActivity::class.java) }
                set(3, "Recovery") { v267Open(DevelopUgandaV276RecoveryCenterActivity::class.java) }
            }
            DevelopUgandaV28012ProWorkflowConsole.STAGE_SHOOT -> {
                set(0, "${DevelopUgandaModeProfiles.selected(this).shortName} CAM") { v267OpenSelectedMode() }
                set(1, "Next shot") { v267Open(DevelopUgandaV269SmartStoryDeskActivity::class.java) }
                set(2, "Lighting") { v267Open(DevelopUgandaV277LightingExposureActivity::class.java) }
                set(3, "Audio guard") { v267Open(DevelopUgandaAudioGuardCameraActivity::class.java) }
            }
            DevelopUgandaV28012ProWorkflowConsole.STAGE_DIRECT -> {
                set(0, "Local camera") { v267OpenSelectedMode() }
                set(1, "Remote director") { v267Open(DevelopUgandaV262RemoteDirectorActivity::class.java) }
                set(2, "Multi-camera") { v267Open(DevelopUgandaV263MultiCamDirectorActivity::class.java) }
                set(3, "Live cut") { v267Open(DevelopUgandaV264LiveCutDirectorActivity::class.java) }
            }
            DevelopUgandaV28012ProWorkflowConsole.STAGE_REVIEW -> {
                set(0, "Media vault") { v267Open(DevelopUgandaV274MediaVaultActivity::class.java) }
                set(1, "Proxy review") { v267Open(DevelopUgandaV265ProxySyncReviewActivity::class.java) }
                set(2, "LUT studio") { v267Open(DevelopUgandaColorStudioActivity::class.java) }
                set(3, "Quality check") { v267Open(DevelopUgandaStoryPackagesActivity::class.java) }
            }
            else -> {
                set(0, "Video editor") { v267Open(DevelopUgandaEditorActivity::class.java) }
                set(1, "Story planner") { v267Open(DevelopUgandaV269SmartStoryDeskActivity::class.java) }
                set(2, "Delivery queue") { v267Open(DevelopUgandaDeliveryQueueActivity::class.java) }
                set(3, "Story packages") { v267Open(DevelopUgandaStoryPackagesActivity::class.java) }
            }
        }
    }

    private fun v28012OpenSelectedStage() {
        val snap = DevelopUgandaV28012ProWorkflowConsole.snapshot(this)
        val route = ProductionConsoleControls.route(consoleActionStage, DevelopUgandaModeProfiles.selected(this), snap.recoveryNeeded)
        v267Open(route.screen)
    }

    private fun buildV280SmartDirector(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(text("V280 • SMART DIRECTOR MODE", 13.8f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(text("DIRECT", 7.2f, gold, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(dp(62), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(titleRow)

        v280DirectorView = text("DIRECTOR • CHECKING PLAN…", 8.4f, gold, true).apply { setPadding(0, space(7), 0, space(3)) }
        shell.addView(v280DirectorView)
        v280CoverageView = text("COVERAGE • CHECKING…", 9.0f, green, true).apply { setPadding(0, space(2), 0, space(3)) }
        shell.addView(v280CoverageView)
        v280NextShotView = text("NEXT SHOT • CHECKING…", 8.6f, cyan, true).apply { setPadding(0, space(2), 0, space(3)) }
        shell.addView(v280NextShotView)
        v280SessionView = text("SESSION • CHECKING…", 7.6f, muted, true).apply { setPadding(0, space(2), 0, space(6)) }
        shell.addView(v280SessionView)

        val shotScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val shotRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        DevelopUgandaV280SmartDirector.plan(this).forEachIndexed { index, shot ->
            val chip = text("${index + 1} $shot", 7.0f, muted, true).apply {
                gravity = Gravity.CENTER
                setPadding(space(10), space(7), space(10), space(7))
                background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    WorkflowTouch.action(this)
                    Toast.makeText(this@DevelopUgandaGeneralHubActivity, DevelopUgandaV280SmartDirector.setTarget(this@DevelopUgandaGeneralHubActivity, index), Toast.LENGTH_SHORT).show()
                    refreshV280SmartDirector(animated = true)
                }
            }
            v280ShotChips[index] = chip
            shotRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                if (index > 0) leftMargin = space(4)
            })
        }
        shotScroll.addView(shotRow)
        shell.addView(shotScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(v267ActionButton("MODE", gold) {
            Toast.makeText(this, DevelopUgandaV280SmartDirector.cycleDirectorPreset(this), Toast.LENGTH_SHORT).show()
            recreate()
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = space(2) })
        actions.addView(v267ActionButton("SHOT DONE", green) {
            Toast.makeText(this, DevelopUgandaV280SmartDirector.markShotDone(this), Toast.LENGTH_SHORT).show()
            refreshV280SmartDirector(animated = true)
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        actions.addView(v267ActionButton("BEST", violet) {
            Toast.makeText(this, DevelopUgandaV279ActiveShooting.markBestTake(this, workflowConfidenceScore()), Toast.LENGTH_SHORT).show()
            refreshV279ActiveShooting(animated = true)
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        actions.addView(v267ActionButton("${DevelopUgandaModeProfiles.selected(this).shortName} CAM", cyan) {
            v267OpenSelectedMode()
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2) })
        shell.addView(actions)

        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, space(5), 0, 0) }
        nav.addView(v267ActionButton("◀ PREV", muted) {
            Toast.makeText(this, DevelopUgandaV280SmartDirector.setPreviousTarget(this), Toast.LENGTH_SHORT).show()
            refreshV280SmartDirector(animated = true)
        }, LinearLayout.LayoutParams(0, dp(40), 1f).apply { rightMargin = space(2) })
        nav.addView(v267ActionButton("NEXT ▶", muted) {
            Toast.makeText(this, DevelopUgandaV280SmartDirector.setNextTarget(this), Toast.LENGTH_SHORT).show()
            refreshV280SmartDirector(animated = true)
        }, LinearLayout.LayoutParams(0, dp(40), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        nav.addView(v267ActionButton("REVIEW", green) {
            v267Open(DevelopUgandaV274MediaVaultActivity::class.java)
        }, LinearLayout.LayoutParams(0, dp(40), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        nav.addView(v267ActionButton("RESET", red) {
            Toast.makeText(this, DevelopUgandaV280SmartDirector.resetSession(this), Toast.LENGTH_SHORT).show()
            refreshV280SmartDirector(animated = true)
        }, LinearLayout.LayoutParams(0, dp(40), 1f).apply { leftMargin = space(2) })
        shell.addView(nav)

        shell.addView(text("MODE cycles GENERAL → NEWS → TIKTOK → PROPERTY → CONSTRUCTION → INTERVIEW → CINEMA • new Media Vault clips can advance one planned shot automatically • SHOT DONE is the manual fallback", 6.9f, muted, false).apply {
            setPadding(0, space(7), 0, 0)
        })
        v28012SafeUi("V280 DIRECTOR") { refreshV280SmartDirector(animated = false) }
        return shell
    }

    private fun refreshV280SmartDirector(animated: Boolean) {
        val autoAdvance = DevelopUgandaV280SmartDirector.reconcileNewClip(this)
        if (autoAdvance != null && animated) Toast.makeText(this, autoAdvance, Toast.LENGTH_SHORT).show()
        val lively = workflowMotionEnabled()
        val directorPreset = DevelopUgandaV280SmartDirector.directorPreset(this)
        val target = DevelopUgandaV280SmartDirector.currentShot(this)
        v267SetLiveText(v280DirectorView, "DIRECTOR PRESET • $directorPreset • TARGET $target", animated && lively)
        v267SetLiveText(v280CoverageView, DevelopUgandaV280SmartDirector.coverageStatus(this), animated && lively)
        v267SetLiveText(v280NextShotView, DevelopUgandaV280SmartDirector.nextShotGuidance(this), animated && lively)
        v267SetLiveText(v280SessionView, DevelopUgandaV280SmartDirector.sessionStatus(this), animated && lively)

        val active = DevelopUgandaV280SmartDirector.targetIndex(this)
        v280ShotChips.forEach { (index, chip) ->
            val isActive = index == active
            chip.setTextColor(if (isActive) ink else muted)
            chip.background = StudioCardStyle.surface(chip.context, if (isActive) gold else DevelopUgandaFivemods8Theme.surface)
            chip.elevation = 0f
            if (isActive && animated && lively) {
                chip.animate().cancel()
                chip.scaleX = 0.97f
                chip.scaleY = 0.97f
                chip.animate().scaleX(1f).scaleY(1f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
            }
        }
    }

    private fun buildV279ActiveShootingHome(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(text("V279 • ACTIVE SHOOTING INTELLIGENCE", 13.8f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(text("ACTIVE", 7.2f, green, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(dp(62), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(titleRow)

        v279HealthView = text("RECORDING HEALTH • CHECKING…", 9.1f, green, true).apply { setPadding(0, space(7), 0, space(4)) }
        shell.addView(v279HealthView)

        val stageScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val stageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        DevelopUgandaV279ActiveShooting.stages(this).forEachIndexed { index, stage ->
            val availability = if (stage.availability == DevelopUgandaStageAvailability.ABSENT) "ABSENT" else "PENDING"
            val chip = text("${index + 1} ${stage.label}\n$availability", 7.0f, muted, true).apply {
                gravity = Gravity.CENTER
                setPadding(space(10), space(7), space(10), space(7))
                background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
                isClickable = true
                isFocusable = true
                contentDescription = "${stage.label}. $availability. ${stage.nextAction}"
                setOnClickListener {
                    WorkflowTouch.action(this)
                    if (stage.availability == DevelopUgandaStageAvailability.ABSENT) {
                        Toast.makeText(this@DevelopUgandaGeneralHubActivity, "${stage.label} • PROFILE DATA ABSENT", Toast.LENGTH_SHORT).show()
                    } else {
                        v279OpenStage(stage.id)
                    }
                }
            }
            v279StageChips[stage.id] = chip
            stageRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                if (index > 0) leftMargin = space(4)
            })
        }
        stageScroll.addView(stageRow)
        shell.addView(stageScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)))

        v279PriorityView = text("NEXT BEST ACTION • CHECKING…", 8.8f, gold, true).apply {
            setPadding(0, space(7), 0, space(4))
            isClickable = true
            isFocusable = true
            setOnClickListener { v279OpenStage(DevelopUgandaV279ActiveShooting.stageFromDetailed(v275CurrentStage())) }
        }
        shell.addView(v279PriorityView)

        v279ContinuityView = text("CONTINUITY • CHECKING…", 7.9f, violet, true).apply { setPadding(0, space(2), 0, space(2)) }
        shell.addView(v279ContinuityView)
        v279SceneView = text("SCENE WATCH • CHECKING…", 7.8f, cyan, true).apply { setPadding(0, space(2), 0, space(2)) }
        shell.addView(v279SceneView)
        v279AssistView = text("ACTIVE ASSIST • CHECKING…", 7.8f, muted, true).apply { setPadding(0, space(2), 0, space(2)) }
        shell.addView(v279AssistView)
        v279TakeView = text("TAKE INTELLIGENCE • CHECKING…", 8.2f, green, true).apply { setPadding(0, space(2), 0, space(7)) }
        shell.addView(v279TakeView)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(v267ActionButton("OPEN PRIORITY STAGE", gold) {
            v279OpenStage(DevelopUgandaV279ActiveShooting.stageFromDetailed(v275CurrentStage()))
        }.apply { tag = "du_primary_action" }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = space(2) })
        actions.addView(v267ActionButton("TARGET", cyan) {
            val enabled = DevelopUgandaV279ActiveShooting.toggleSubjectPriority(this)
            Toast.makeText(this, if (enabled) "SUBJECT PRIORITY ON" else "SUBJECT PRIORITY OFF", Toast.LENGTH_SHORT).show()
            refreshV279ActiveShooting(animated = true)
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        actions.addView(v267ActionButton("BEST", violet) {
            Toast.makeText(this, DevelopUgandaV279ActiveShooting.markBestTake(this, workflowConfidenceScore()), Toast.LENGTH_SHORT).show()
            refreshV279ActiveShooting(animated = true)
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        actions.addView(v267ActionButton("${DevelopUgandaModeProfiles.selected(this).shortName} CAM", green) {
            v267OpenSelectedMode()
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2) })
        shell.addView(actions)

        shell.addView(text("TAKE TAGS • save operator judgement against current telemetry", 7.0f, muted, true).apply { setPadding(0, space(7), 0, space(4)) })
        val tags = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("GOOD", "RETAKE", "B-ROLL", "INTERVIEW").forEachIndexed { index, tag ->
            tags.addView(v267ActionButton(tag, if (tag == "RETAKE") red else cyan) {
                Toast.makeText(this, DevelopUgandaV279ActiveShooting.markTake(this, tag, workflowConfidenceScore()), Toast.LENGTH_SHORT).show()
                refreshV279ActiveShooting(animated = true)
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                if (index > 0) leftMargin = space(2)
                if (index < 3) rightMargin = space(2)
            })
        }
        shell.addView(tags)

        val memoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        memoryRow.addView(v267ActionButton("MEM SAVE", violet) {
            Toast.makeText(this, DevelopUgandaV278LiveWorkflow.saveShotMemory(this), Toast.LENGTH_SHORT).show()
            refreshV279ActiveShooting(animated = true)
        }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = space(2) })
        memoryRow.addView(v267ActionButton("SILENT", muted) {
            val enabled = DevelopUgandaV279ActiveShooting.toggleSilentAlerts(this)
            Toast.makeText(this, if (enabled) "SILENT ALERTS ON" else "SILENT ALERTS OFF", Toast.LENGTH_SHORT).show()
            refreshV279ActiveShooting(animated = true)
        }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        memoryRow.addView(v267ActionButton("REVIEW", green) {
            v267Open(DevelopUgandaV274MediaVaultActivity::class.java)
        }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = space(2) })
        shell.addView(memoryRow)

        shell.addView(text("TARGET is operator subject-priority intent, not fake unsupported CV tracking • scores use real workflow telemetry available to V279", 6.9f, muted, false).apply {
            setPadding(0, space(7), 0, 0)
        })
        v28012SafeUi("V279 SHOOTING") { refreshV279ActiveShooting(animated = false) }
        return shell
    }

    private fun v279OpenStage(stage: String) {
        when (stage) {
            "READY", "STREAM_KEY", "CONNECTION" -> v267Open(DevelopUgandaCameraHealthActivity::class.java)
            "LIGHT" -> v267Open(DevelopUgandaV277LightingExposureActivity::class.java)
            "SOUND", "FRAME", "SUBJECT_LOCK" -> v267Open(DevelopUgandaV275CameraSettingsActivity::class.java)
            "TRACK", "RECORD", "SEGMENT", "MARKERS" -> v267OpenSelectedMode()
            "PROTECT" -> v267Open(DevelopUgandaV276RecoveryCenterActivity::class.java)
            "RATE", "REVIEW", "TRANSCRIPT", "CAPTIONS" -> v267Open(DevelopUgandaV274MediaVaultActivity::class.java)
            "DELIVER", "DELIVERY", "SHARE" -> v267Open(DevelopUgandaNewsroomActivity::class.java)
            else -> v267OpenSelectedMode()
        }
    }

    private fun refreshV279ActiveShooting(animated: Boolean) {
        val detailed = v275CurrentStage()
        val stage = DevelopUgandaModeProfiles.stageForDetailed(this, detailed)?.id
            ?: DevelopUgandaV279ActiveShooting.stageFromDetailed(detailed)
        val readiness = workflowConfidenceScore()
        val lively = workflowMotionEnabled()
        v267SetLiveText(v279HealthView, DevelopUgandaV279ActiveShooting.healthBar(this, readiness), animated && lively)
        v267SetLiveText(v279PriorityView, DevelopUgandaV279ActiveShooting.priorityAction(this, detailed, readiness), animated && lively)
        v267SetLiveText(v279ContinuityView, DevelopUgandaV279ActiveShooting.continuityStatus(this), animated && lively)
        v267SetLiveText(v279SceneView, DevelopUgandaV279ActiveShooting.sceneChangeStatus(this), animated && lively)
        v267SetLiveText(v279AssistView, DevelopUgandaV279ActiveShooting.assistStatus(this), animated && lively)
        v267SetLiveText(v279TakeView, DevelopUgandaV279ActiveShooting.takeStatus(this, readiness), animated && lively)

        v279StageChips.forEach { (name, chip) ->
            val profileStage = DevelopUgandaModeProfiles.selected(this).stages.firstOrNull { it.id == name }
            val absent = profileStage?.availability == DevelopUgandaStageAvailability.ABSENT
            val active = name == stage && !absent
            chip.setTextColor(if (active) ink else muted)
            chip.background = StudioCardStyle.surface(chip.context, if (active) gold else DevelopUgandaFivemods8Theme.surfaceRaised)
            chip.elevation = 0f
            chip.alpha = if (absent) 0.52f else 1f
            if (active && animated && lively) {
                chip.animate().cancel()
                chip.scaleX = 0.97f
                chip.scaleY = 0.97f
                chip.animate().scaleX(1f).scaleY(1f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
            }
        }
    }

    private fun buildV278WorkflowHome(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val selectedMode = DevelopUgandaModeProfiles.selected(this)
        titleRow.addView(text("V278 • SELECTED MODE WORKFLOW", 13.8f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(text(selectedMode.shortName, 7.4f, selectedMode.chromeAccentColor, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(titleRow)

        v278LiveStatusView = text("● ${selectedMode.shortName} • CHECKING CAMERA WORKFLOW…", 9.0f, selectedMode.chromeAccentColor, true).apply {
            setPadding(0, space(7), 0, space(6))
        }
        shell.addView(v278LiveStatusView)

        val stageScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val stageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        DevelopUgandaV278LiveWorkflow.stages(this).forEachIndexed { index, stage ->
            val availability = if (stage.availability == DevelopUgandaStageAvailability.ABSENT) "ABSENT" else "PENDING"
            val chip = text("${index + 1} ${stage.label}\n$availability", 7.1f, muted, true).apply {
                gravity = Gravity.CENTER
                setPadding(space(10), space(7), space(10), space(7))
                background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
                isClickable = true
                isFocusable = true
                contentDescription = "${stage.label}. $availability. ${stage.nextAction}"
                setOnClickListener {
                    WorkflowTouch.action(this)
                    if (stage.availability == DevelopUgandaStageAvailability.ABSENT) {
                        Toast.makeText(this@DevelopUgandaGeneralHubActivity, "${stage.label} • PROFILE DATA ABSENT", Toast.LENGTH_SHORT).show()
                    } else {
                        v278OpenSimpleStage(stage.id)
                    }
                }
            }
            v278StageChips[stage.id] = chip
            stageRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                if (index > 0) leftMargin = space(4)
            })
        }
        stageScroll.addView(stageRow)
        shell.addView(stageScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)))

        v278NextBestView = text("NEXT BEST ACTION • CHECKING…", 8.8f, gold, true).apply {
            setPadding(0, space(8), 0, space(5))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                v275OpenStage(v275CurrentStage())
            }
        }
        shell.addView(v278NextBestView)

        v278MemoryView = text("SHOT MEMORY • CHECKING…", 8.0f, violet, true).apply {
            setPadding(0, space(3), 0, space(8))
        }
        shell.addView(v278MemoryView)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(v267ActionButton("OPEN ACTIVE STAGE", gold) {
            v275OpenStage(v275CurrentStage())
        }.apply { tag = "du_primary_action" }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = space(2) })
        val memoryButton = v267ActionButton("MEM SAVE", violet) {
            val result = DevelopUgandaV278LiveWorkflow.saveShotMemory(this)
            Toast.makeText(this, result, Toast.LENGTH_SHORT).show()
            refreshV278WorkflowHome(animated = true)
        }.apply {
            setOnLongClickListener {
                DevelopUgandaV278LiveWorkflow.clearShotMemory(this@DevelopUgandaGeneralHubActivity)
                Toast.makeText(this@DevelopUgandaGeneralHubActivity, "SHOT MEMORY CLEARED", Toast.LENGTH_SHORT).show()
                refreshV278WorkflowHome(animated = true)
                true
            }
        }
        actions.addView(memoryButton, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        actions.addView(v267ActionButton("${DevelopUgandaModeProfiles.selected(this).shortName} CAM", cyan) {
            v267OpenSelectedMode()
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        actions.addView(v267ActionButton("REVIEW", green) {
            v267Open(DevelopUgandaV274MediaVaultActivity::class.java)
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = space(2) })
        shell.addView(actions)

        shell.addView(text("Tap a stage to open its real tool • MEM SAVE stores a reference setup • long-press MEM SAVE to clear", 7.1f, muted, false).apply {
            setPadding(0, space(7), 0, 0)
        })
        v28012SafeUi("V278 WORKFLOW") { refreshV278WorkflowHome(animated = false) }
        return shell
    }

    private fun v278OpenSimpleStage(stage: String) {
        when (stage) {
            "READY", "STREAM_KEY", "CONNECTION" -> v267Open(DevelopUgandaCameraHealthActivity::class.java)
            "LIGHT" -> v267Open(DevelopUgandaV277LightingExposureActivity::class.java)
            "SOUND", "SUBJECT_LOCK" -> v267Open(DevelopUgandaV275CameraSettingsActivity::class.java)
            "FRAME", "MOTION" -> v267Open(DevelopUgandaV275CameraSettingsActivity::class.java)
            "RECORD", "SEGMENT", "MARKERS" -> v267OpenSelectedMode()
            "SAFETY" -> v267Open(DevelopUgandaV276RecoveryCenterActivity::class.java)
            "REVIEW", "TRANSCRIPT", "CAPTIONS" -> v267Open(DevelopUgandaV274MediaVaultActivity::class.java)
            "DELIVER", "DELIVERY", "SHARE" -> v267Open(DevelopUgandaNewsroomActivity::class.java)
            else -> v267OpenSelectedMode()
        }
    }

    private fun refreshV278WorkflowHome(animated: Boolean) {
        val detailed = v275CurrentStage()
        val simple = DevelopUgandaModeProfiles.stageForDetailed(this, detailed)?.id
            ?: DevelopUgandaV278LiveWorkflow.simpleStage(detailed)
        val score = workflowConfidenceScore()
        val lively = workflowMotionEnabled()
        v267SetLiveText(v278LiveStatusView, DevelopUgandaV278LiveWorkflow.liveStatus(this, detailed, score), animated && lively)
        v267SetLiveText(v278NextBestView, DevelopUgandaV278LiveWorkflow.nextBestAction(this, detailed), animated && lively)
        v267SetLiveText(v278MemoryView, DevelopUgandaV278LiveWorkflow.memoryStatus(this), animated && lively)

        v278StageChips.forEach { (name, chip) ->
            val profileStage = DevelopUgandaModeProfiles.selected(this).stages.firstOrNull { it.id == name }
            val absent = profileStage?.availability == DevelopUgandaStageAvailability.ABSENT
            val active = name == simple && !absent
            chip.setTextColor(if (active) ink else muted)
            chip.background = StudioCardStyle.surface(chip.context, if (active) cyan else DevelopUgandaFivemods8Theme.surfaceRaised)
            chip.elevation = 0f
            chip.alpha = if (absent) 0.52f else 1f
            if (active && animated && lively) {
                chip.animate().cancel()
                chip.scaleX = 0.97f
                chip.scaleY = 0.97f
                chip.animate().scaleX(1f).scaleY(1f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
            }
        }
    }

    private fun buildV275ControlSurface(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(text("V279 DEEP CONTROL SURFACE", 13.4f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(text("CONTEXT", 7.2f, gold, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(dp(74), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(titleRow)

        v275ReadyView = text("CHECKING READY STATE…", 9.2f, green, true).apply {
            setPadding(0, space(7), 0, space(4))
        }
        shell.addView(v275ReadyView)

        v275JobView = text("PROJECT • CHECKING…", 8.1f, white, true).apply {
            setPadding(0, space(2), 0, space(7))
        }
        shell.addView(v275JobView)

        val stageScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val stageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val stages = DevelopUgandaModeProfiles.selected(this).stages
        stages.forEachIndexed { index, stage ->
            val availability = if (stage.availability == DevelopUgandaStageAvailability.ABSENT) "ABSENT" else "PENDING"
            val chip = text("${index + 1} ${stage.label}\n$availability", 7.2f, muted, true).apply {
                gravity = Gravity.CENTER
                setPadding(space(10), space(7), space(10), space(7))
                background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
                isClickable = true
                isFocusable = true
                contentDescription = "${stage.label}. $availability. ${stage.nextAction}"
                setOnClickListener {
                    WorkflowTouch.action(this)
                    if (stage.availability == DevelopUgandaStageAvailability.ABSENT) {
                        Toast.makeText(this@DevelopUgandaGeneralHubActivity, "${stage.label} • PROFILE DATA ABSENT", Toast.LENGTH_SHORT).show()
                    } else {
                        v275OpenStage(stage.id)
                    }
                }
            }
            v275StageChips[stage.id] = chip
            stageRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                if (index > 0) leftMargin = space(4)
            })
        }
        stageScroll.addView(stageRow)
        shell.addView(stageScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)))

        v275ContextView = text("CONTEXT • CHECKING…", 8.3f, cyan, true).apply {
            setPadding(0, space(7), 0, space(3))
        }
        shell.addView(v275ContextView)
        v275NextView = text("NEXT → CHECKING…", 9.1f, gold, true).apply {
            setPadding(0, space(3), 0, space(7))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                WorkflowTouch.action(this)
                v275OpenStage(v275CurrentStage())
            }
        }
        shell.addView(v275NextView)

        shell.addView(text("QUICK ACTIONS • direct, real routes", 7.3f, muted, true).apply { setPadding(0, space(2), 0, space(5)) })
        val quick = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quick.addView(v267ActionButton("LUTS", violet) { v275OpenCameraControl("LUTS") }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = space(2) })
        quick.addView(v267ActionButton("ASPECT", cyan) { v275OpenCameraControl("ASPECT") }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        quick.addView(v267ActionButton("OUTPUT", gold) { v267Open(DevelopUgandaV275CameraSettingsActivity::class.java) }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        quick.addView(v267ActionButton("LAST CLIP", green) { v267Open(DevelopUgandaV274MediaVaultActivity::class.java) }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = space(2); rightMargin = space(2) })
        quick.addView(v267ActionButton("DIRECTOR", violet) { v267Open(DevelopUgandaV264LiveCutDirectorActivity::class.java) }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = space(2) })
        shell.addView(quick)

        v275RecentView = text("RECENT • CHECKING…", 7.5f, muted, true).apply {
            setPadding(0, space(8), 0, 0)
            visibility = if (DevelopUgandaV275ControlSurface.bool(this@DevelopUgandaGeneralHubActivity, "recent_activity", true)) View.VISIBLE else View.GONE
        }
        shell.addView(v275RecentView)
        v28012SafeUi("V275 CONTROL") { refreshV275ControlSurface(animated = false) }
        return shell
    }

    private fun v275OpenCameraControl(control: String) {
        try {
            val profile = DevelopUgandaModeProfiles.selected(this)
            DevelopUgandaModeProfiles.rememberSelected(this, profile.page)
            startActivity(
                Intent(this, profile.destination)
                    .putExtra("v275_open_control", control)
            )
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V275 CAMERA CONTROL", error)
            Toast.makeText(this, "$control • CAMERA ROUTE UNAVAILABLE", Toast.LENGTH_SHORT).show()
        }
    }

    private fun v275CurrentStage(): String {
        if (DevelopUgandaV276RecordingSafety.needsRecoveryReview(this)) return "VERIFY"
        val score = workflowConfidenceScore()
        if (score < 75) return "PREPARE"
        val audio = try {
            DevelopUgandaV272FieldSoundContinuity.audioInputSummary(this)
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V275 AUDIO READ", error)
            "AUDIO UNKNOWN"
        }
        if (audio.contains("PERMISSION", true) || audio.contains("NONE", true)) return "SOUND"
        if (DevelopUgandaV277LightingExposure.bool(this, "lighting_coach", true)) {
            if (!DevelopUgandaV277LightingExposure.hasFreshReading(this) || DevelopUgandaV277LightingExposure.needsAttention(this)) return "LIGHT"
        }
        val clips = DevelopUgandaV274MediaVaultStore.clips(this)
        if (clips.isEmpty() && DevelopUgandaV272FieldSoundContinuity.bool(this, "continuity_engine", true) && !DevelopUgandaV272FieldSoundContinuity.hasReference(this)) return "CONTINUITY"
        val mode = DevelopUgandaV273MotionShotControl.shotMode(this)
        if (clips.isEmpty() && mode !in setOf("STATIC", "TRIPOD") && DevelopUgandaV273MotionShotControl.rehearsal(this, "START") == null) return "REHEARSE"
        val last = clips.firstOrNull()
        if (last == null) return "RECORD"
        if (last.rating == "UNRATED") return "REVIEW"
        if (DevelopUgandaV274MediaVaultStore.queue(this).isNotEmpty()) return "DELIVER"
        return "RECORD"
    }

    private fun v275StageDetail(stage: String): String = when (stage) {
        "PREPARE" -> "Check battery/storage/thermal and project identity before a long or important take."
        "SOUND" -> "Confirm the microphone route and run Audio Check before recording."
        "LIGHT" -> "Open the camera and confirm face exposure, highlights/shadows and flicker-risk guidance before continuity/framing."
        "CONTINUITY" -> "Save/match a reference if this scene needs repeatable framing and camera state."
        "FRAME" -> "Set aspect, LUT preview, horizon and composition before rehearsing."
        "REHEARSE" -> "Save START/END move state for repeatable motion, focus and zoom work."
        "FOCUS" -> "Confirm tracking / focus A-B / metering before the take."
        "VERIFY" -> "V276 checks the finalized URI/file/duration or shows an interrupted session that needs operator review."
        "REVIEW" -> "Rate the newest clip BEST / KEEP / RETAKE and protect important masters."
        "ORGANIZE" -> "Use Media Vault / Story Desk to name, filter and protect recorded work."
        "DELIVER" -> "Check delivery queue; render-required formats stay clearly marked."
        else -> "Stage state is unknown; use the visible fault marker or return to the workflow home."
    }

    private fun v275OpenStage(stage: String) {
        when (stage) {
            "PREPARE", "READY", "STREAM_KEY", "CONNECTION" -> v267Open(DevelopUgandaCameraHealthActivity::class.java)
            "SOUND", "SUBJECT_LOCK", "CONTINUITY", "FRAME", "REHEARSE", "FOCUS" -> v267Open(DevelopUgandaV275CameraSettingsActivity::class.java)
            "LIGHT" -> v267Open(DevelopUgandaV277LightingExposureActivity::class.java)
            "RECORD", "SEGMENT", "MARKERS" -> v267OpenSelectedMode()
            "VERIFY" -> v267Open(DevelopUgandaV276RecoveryCenterActivity::class.java)
            "REVIEW", "ORGANIZE", "TRANSCRIPT", "CAPTIONS" -> v267Open(DevelopUgandaV274MediaVaultActivity::class.java)
            "DELIVER", "DELIVERY", "SHARE" -> v267Open(DevelopUgandaNewsroomActivity::class.java)
            else -> v267OpenSelectedMode()
        }
    }

    private fun refreshV275ControlSurface(animated: Boolean) {
        val stage = v275CurrentStage()
        val modeStage = DevelopUgandaModeProfiles.stageForDetailed(this, stage)?.id
        val score = workflowConfidenceScore()
        val output = DevelopUgandaV271LiveCoach.outputMode(this)
        val audio = try {
            DevelopUgandaV272FieldSoundContinuity.audioInputSummary(this)
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V275 AUDIO READ", error)
            "AUDIO UNKNOWN"
        }
        val audioShort = when {
            audio.contains("UNKNOWN", true) -> "AUDIO UNKNOWN"
            audio.contains("PERMISSION", true) -> "MIC PERMISSION"
            audio.contains("NONE", true) -> "MIC CHECK"
            else -> "AUDIO OK"
        }
        val recSafety = if (DevelopUgandaV276RecordingSafety.needsRecoveryReview(this)) "RECOVERY CHECK" else "REC SAFE"
        val light = when {
            !DevelopUgandaV277LightingExposure.hasFreshReading(this) -> "LIGHT CHECK"
            DevelopUgandaV277LightingExposure.needsAttention(this) -> "LIGHT ATTENTION"
            else -> "LIGHT GOOD"
        }
        val readyText = if (score >= 0) "$score%" else "UNKNOWN"
        val freeText = freeStorageGb().let { if (it >= 0L) "${it}GB" else "UNKNOWN" }
        val readiness = "READY $readyText • $recSafety • $audioShort • $light • ${DevelopUgandaV273MotionShotControl.shotMode(this)} • $freeText • $output"
        v267SetLiveText(v275ReadyView, readiness, animated && workflowMotionEnabled())
        v267SetLiveText(v275JobView, v260ProjectStatus() + " • PROFILE ${DevelopUgandaV275ControlSurface.selectedProfile(this)}", animated)
        v267SetLiveText(v275ContextView, "CONTEXT • $stage • ${v275StageDetail(stage)}", animated)
        v267SetLiveText(v275NextView, "NEXT → $stage", animated)

        val highlights = DevelopUgandaV275ControlSurface.bool(this, "context_highlights", true)
        v275StageChips.forEach { (name, chip) ->
            val profileStage = DevelopUgandaModeProfiles.selected(this).stages.firstOrNull { it.id == name }
            val absent = profileStage?.availability == DevelopUgandaStageAvailability.ABSENT
            val active = name == modeStage && !absent
            chip.setTextColor(if (active) ink else if (highlights) muted else white)
            chip.background = StudioCardStyle.surface(chip.context, if (active) gold else DevelopUgandaFivemods8Theme.surfaceRaised)
            chip.elevation = 0f
            chip.alpha = if (absent) 0.52f else 1f
            if (active && animated && workflowMotionEnabled()) {
                chip.animate().cancel()
                chip.scaleX = 0.97f
                chip.scaleY = 0.97f
                chip.animate().scaleX(1f).scaleY(1f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
            }
        }

        v275RecentView?.visibility = if (DevelopUgandaV275ControlSurface.bool(this, "recent_activity", true)) View.VISIBLE else View.GONE
        val clips = DevelopUgandaV274MediaVaultStore.clips(this)
        val recent = if (clips.isEmpty()) {
            "RECENT • no V274/V275/V276/V277 clip yet • record a take to start the vault timeline"
        } else {
            val c = clips.first()
            "RECENT • ${c.name.take(28)} • ${c.rating} • ${c.health} • QUEUE ${DevelopUgandaV274MediaVaultStore.queue(this).size}"
        }
        v267SetLiveText(v275RecentView, recent, animated)
    }

    private fun buildV277LightingStrip(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                WorkflowTouch.action(this)
                v267Open(DevelopUgandaV277LightingExposureActivity::class.java)
            }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(text("V277 • LIGHTING + EXPOSURE", 11.8f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(text("OPEN ›", 7.4f, gold, true), LinearLayout.LayoutParams(dp(58), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(row)
        v277LightStripView = text("LIGHT • OPEN CAMERA TO ANALYSE", 8.2f, gold, true).apply { setPadding(0, space(6), 0, 0) }
        shell.addView(v277LightStripView)
        v28012SafeUi("V277 LIGHT") { refreshV277LightingStrip(animated = false) }
        return shell
    }

    private fun refreshV277LightingStrip(animated: Boolean) {
        val value = DevelopUgandaV277LightingExposure.lightStatus(this)
        v267SetLiveText(v277LightStripView, value, animated && workflowMotionEnabled())
        v277LightStripView?.setTextColor(if (DevelopUgandaV277LightingExposure.needsAttention(this)) red else if (DevelopUgandaV277LightingExposure.hasFreshReading(this)) green else gold)
    }

    private fun buildV276SafetyStrip(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                WorkflowTouch.action(this)
                v267Open(DevelopUgandaV276RecoveryCenterActivity::class.java)
            }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(text("V276 • RECORDING SAFETY + RECOVERY", 11.8f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(text("OPEN ›", 7.4f, green, true), LinearLayout.LayoutParams(dp(58), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(row)
        v276SafetyStripView = text("REC SAFETY • CHECKING…", 8.2f, green, true).apply { setPadding(0, space(6), 0, 0) }
        shell.addView(v276SafetyStripView)
        v28012SafeUi("V276 SAFETY") { refreshV276SafetyStrip(animated = false) }
        return shell
    }

    private fun refreshV276SafetyStrip(animated: Boolean) {
        val value = DevelopUgandaV276RecordingSafety.healthStrip(this)
        v267SetLiveText(v276SafetyStripView, value, animated && workflowMotionEnabled())
        v276SafetyStripView?.setTextColor(if (DevelopUgandaV276RecordingSafety.needsRecoveryReview(this)) red else green)
    }

    private fun buildV270GuidedWorkflow(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val audit = DevelopUgandaV270Guidance.auditRoutes(this)
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(text("GUIDED WORKFLOW • NEXT ACTION", 13.2f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(v267ActionButton("VERIFY ACTIONS", if (audit.ok) green else red) {
            DevelopUgandaV270Guidance.showAudit(this)
        }.apply { contentDescription = "Verify actions. ${audit.shortLabel()}" }, LinearLayout.LayoutParams(-2, dp(48)))
        shell.addView(titleRow)

        val clipCount = DevelopUgandaV269StoryDeskStore.clipCount(this)
        val progress = DevelopUgandaV269StoryDeskStore.progress(this)
        val score = workflowConfidenceScore()
        val next = when {
            score < 75 -> "1 • PREPARE • review camera readiness"
            clipCount == 0 -> "2 • SHOOT • record ${DevelopUgandaV269StoryDeskStore.activeShot(this)}"
            DevelopUgandaV269StoryDeskStore.lastRating(this) == "UNRATED" -> "3 • REVIEW • rate the latest take"
            progress < 100 -> "2 • SHOOT • next ${DevelopUgandaV269StoryDeskStore.activeShot(this)}"
            else -> "5 • DELIVER • story shot list is complete"
        }
        shell.addView(text(next, 9f, gold, true).apply { setPadding(0, space(5), 0, space(8)) })


        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun stage(label: String, accent: Int, action: () -> Unit) {
            row.addView(v267ActionButton(label, accent, action), LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                if (row.childCount > 0) marginStart = dp(4)
            })
        }
        stage("Prepare", green) { v267Open(DevelopUgandaCameraHealthActivity::class.java) }
        stage("Shoot", cyan) { v267OpenSelectedMode() }
        stage("Review", gold) { v267Open(DevelopUgandaV274MediaVaultActivity::class.java) }
        stage("Edit", violet) { v267Open(DevelopUgandaEditorActivity::class.java) }
        stage("Deliver", gold) { v267Open(DevelopUgandaDeliveryQueueActivity::class.java) }
        shell.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = space(4) })
        return shell
    }

    private fun buildV269StoryCommand(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("SMART STORY • FIELD DESK", 13.2f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(text("V272", 9.5f, gold, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(dp(64), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(head)
        shell.addView(text("The story layer now follows the guided order: define the story → choose NEXT shot → shoot → rate the take → review/deliver. Touch ⓘ on cards/settings whenever a function is unfamiliar.", 8.4f, muted, false).apply { setPadding(0, space(4), 0, space(8)) })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val storyCard = v267MetricCard("CURRENT STORY", gold)
        v269StoryView = storyCard.findViewWithTag("value")
        row.addView(storyCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = space(4) })
        val afterCard = v267MetricCard("AFTER SHOOT", green)
        v269AfterShootView = afterCard.findViewWithTag("value")
        row.addView(afterCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = space(4) })
        shell.addView(row)

        v269RecentView = text("RECENT • —", 7.8f, cyan, true).apply { setPadding(space(2), space(8), space(2), space(4)); maxLines = 2 }
        shell.addView(v269RecentView)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(v267ActionButton("OPEN\nSTORY DESK", gold) { v267Open(DevelopUgandaV269SmartStoryDeskActivity::class.java) }.apply { tag = "du_primary_action" }, LinearLayout.LayoutParams(0, space(52), 1f).apply { rightMargin = space(3) })
        actions.addView(v267ActionButton("OPEN\nSELECTED MODE", cyan) { v267OpenSelectedMode() }, LinearLayout.LayoutParams(0, space(52), 1f).apply { leftMargin = space(3); rightMargin = space(3) })
        actions.addView(v267ActionButton("REVIEW\nTAKES", green) { v267Open(DevelopUgandaStoryPackagesActivity::class.java) }, LinearLayout.LayoutParams(0, space(52), 1f).apply { leftMargin = space(3) })
        shell.addView(actions)
        v28012SafeUi("V269 STORY") { refreshV269StoryCommand(animated = false) }
        return shell
    }

    private fun refreshV269StoryCommand(animated: Boolean) {
        val enabled = DevelopUgandaV269StoryDeskStore.storyDeskEnabled(this)
        if (!enabled) {
            v267SetLiveText(v269StoryView, "STORY DESK OFF\nEnable in Pro Settings", animated)
            v267SetLiveText(v269AfterShootView, "CLIPS ${DevelopUgandaV269StoryDeskStore.clipCount(this)}\nDESK PAUSED", animated)
            v267SetLiveText(v269RecentView, "RECENT • STORY DESK OFF", animated)
            return
        }
        v267SetLiveText(v269StoryView, DevelopUgandaV269StoryDeskStore.commandStorySummary(this), animated)
        v267SetLiveText(v269AfterShootView, DevelopUgandaV269StoryDeskStore.afterShootSummary(this), animated)
        v267SetLiveText(v269RecentView, "RECENT • ${DevelopUgandaV269StoryDeskStore.latestActivity(this)}", animated)
    }

    private fun buildV271LiveStrip(): View {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(12), space(10), space(12), space(10))
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(text("V271 LIVE STRIP", 8.5f, gold, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val output = text(DevelopUgandaV271LiveCoach.outputMode(this), 8.4f, cyan, true).apply {
            gravity = Gravity.END
            isClickable = true
            setOnClickListener { v267OpenSelectedMode() }
        }
        v271OutputStripView = output
        top.addView(output, LinearLayout.LayoutParams(dp(155), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(top)

        val ready = text("CHECKING…", 9.4f, white, true).apply {
            setPadding(0, space(6), 0, space(2))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                WorkflowTouch.action(this)
                v267Open(DevelopUgandaCameraHealthActivity::class.java)
            }
            setOnLongClickListener {
                DevelopUgandaV270Guidance.showFeature(
                    this@DevelopUgandaGeneralHubActivity,
                    "V271 LIVE STRIP",
                    "A changing readiness line using real battery, free storage, thermal state, audio-input availability and current output-master mode. Tap it to open Camera Health."
                )
                true
            }
        }
        v271ReadyStripView = ready
        shell.addView(ready)
        shell.addView(text("Tap LIVE STRIP → Camera Health • tap output mode → Field Camera / Pro Settings", 7.2f, muted, false))
        v28012SafeUi("V271 COACH") { refreshV271LiveStrip(animated = false) }
        return shell
    }

    private fun refreshV271LiveStrip(animated: Boolean) {
        val score = workflowConfidenceScore()
        val bat = batteryPercent().let { if (it >= 0) "$it%" else "UNKNOWN" }
        val free = freeStorageGb()
        val audio = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val manager = getSystemService(AUDIO_SERVICE) as AudioManager
                if (manager.getDevices(AudioManager.GET_DEVICES_INPUTS).isNotEmpty()) "AUDIO OK" else "AUDIO CHECK"
            } else "AUDIO DEVICE"
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V271 AUDIO READ", error)
            "AUDIO UNKNOWN"
        }
        val therm = thermalStatusLabel().removePrefix("THERMAL • ")
        val readyText = if (score >= 0) "$score%" else "UNKNOWN"
        val freeText = if (free >= 0L) "${free}GB" else "UNKNOWN"
        val value = "READY $readyText  •  $audio  •  BAT $bat  •  FREE $freeText  •  THERM $therm"
        v267SetLiveText(v271ReadyStripView, value, animated)
        v267SetLiveText(v271OutputStripView, DevelopUgandaV271LiveCoach.outputMode(this), animated)
    }

    private fun buildV272SoundStrip(): View {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(12), space(9), space(12), space(9))
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("V272 SOUND + CONTINUITY", 8.5f, gold, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(text("LIVE", 8.4f, green, true), LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(head)
        val live = text("CHECKING SOUND / REFERENCE…", 9.1f, white, true).apply {
            setPadding(0, space(6), 0, space(2))
            isClickable = true
            setOnClickListener { v267OpenSelectedMode() }
            setOnLongClickListener {
                DevelopUgandaV270Guidance.showFeature(
                    this@DevelopUgandaGeneralHubActivity,
                    "V272 FIELD SOUND + CONTINUITY",
                    "Shows detected Android microphone inputs, whether a continuity reference exists, and the pre-roll request state. Tap to open the Field Camera / Pro Settings."
                )
                true
            }
        }
        v272SoundStripView = live
        shell.addView(live)
        shell.addView(text("WORKFLOW • 1 PREPARE → 2 SOUND CHECK → 3 MATCH SHOT → 4 FRAME/FOCUS → 5 RECORD → 6 REVIEW → 7 DELIVER", 7.0f, muted, false))
        v28012SafeUi("V272 SOUND") { refreshV272SoundStrip(animated = false) }
        v28012SafeUi("V273 MOTION") { refreshV273MotionStrip(animated = false) }
        return shell
    }

    private fun refreshV272SoundStrip(animated: Boolean) {
        v267SetLiveText(v272SoundStripView, DevelopUgandaV272FieldSoundContinuity.hubSummary(this), animated)
    }


    private fun buildV273MotionStrip(): View {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(12), space(9), space(12), space(9))
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("V273 MOTION + SHOT CONTROL", 8.5f, gold, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(text("LIVE", 8.4f, cyan, true), LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(head)
        val live = text("CHECKING LEVEL / MOTION…", 9.1f, white, true).apply {
            setPadding(0, space(6), 0, space(2))
            isClickable = true
            setOnClickListener { v267OpenSelectedMode() }
            setOnLongClickListener {
                DevelopUgandaV270Guidance.showFeature(
                    this@DevelopUgandaGeneralHubActivity,
                    "V273 MOTION + SHOT CONTROL",
                    "Live strip for shot-move mode, motion guidance, subject-tracking mode, focus A/B state and stabilization status. Tap to open Field Camera / Pro Settings."
                )
                true
            }
        }
        v273MotionStripView = live
        shell.addView(live)
        shell.addView(text("WORKFLOW • 1 PREPARE → 2 SOUND → 3 CONTINUITY → 4 FRAME → 5 REHEARSE MOVE → 6 FOCUS/TRACK → 7 RECORD → 8 REVIEW → 9 DELIVER", 7.0f, muted, false))
        v28012SafeUi("V273 MOTION") { refreshV273MotionStrip(animated = false) }
        return shell
    }

    private fun refreshV273MotionStrip(animated: Boolean) {
        v267SetLiveText(v273MotionStripView, DevelopUgandaV273MotionShotControl.hubSummary(this), animated)
    }

    internal fun v273HubMotionSummary(mode: String): String {
        // General Hub has no live camera sensor stream; it truthfully reports the saved shot mode
        // plus the active camera-control features that will be live once the camera opens.
        return "SHOT $mode  •  TRACK READY  •  FOCUS A/B  •  ZOOM RAMP  •  OPEN CAMERA FOR LIVE LEVEL"
    }

    private fun buildV274VaultStrip(): View {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(12), space(9), space(12), space(9))
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("V274 MEDIA VAULT + DELIVERY", 8.5f, gold, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(text("LIVE", 8.4f, green, true), LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(head)
        val live = text("CHECKING LAST CLIP / DELIVERY…", 9.1f, white, true).apply {
            setPadding(0, space(6), 0, space(2))
            isClickable = true
            isFocusable = true
            setOnClickListener { v267Open(DevelopUgandaV274MediaVaultActivity::class.java) }
            setOnLongClickListener {
                DevelopUgandaV270Guidance.showFeature(
                    this@DevelopUgandaGeneralHubActivity,
                    "V274 MEDIA VAULT + DELIVERY",
                    "Shows the latest registered master, clip rating/protection state, selected delivery preset and queue. Tap to open Media Vault. Original masters are never overwritten by this layer."
                )
                true
            }
        }
        v274VaultStripView = live
        shell.addView(live)
        shell.addView(text("WORKFLOW • RECORD → REVIEW → PROTECT → ORGANIZE → PREPARE → DELIVER", 7.0f, muted, false))
        v28012SafeUi("V274 VAULT") { refreshV274VaultStrip(animated = false) }
        return shell
    }

    private fun refreshV274VaultStrip(animated: Boolean) {
        val latest = DevelopUgandaV274MediaVaultStore.lastClipSummary(this)
        val queue = DevelopUgandaV274MediaVaultStore.queue(this).size
        val preset = DevelopUgandaV274MediaVaultStore.selectedPreset(this)
        v267SetLiveText(v274VaultStripView, "$latest • $preset • QUEUE $queue", animated)
    }

    private fun buildV267CommandCenter(): View {
        val shell = panelBlock().apply {
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surface)
            v267CommandShell = this
        }

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(text("LIVE SPEC • COMMAND CENTER", 13.2f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val ready = text("CHECKING", 10f, gold, true).apply { gravity = Gravity.END }
        v267ReadyView = ready
        head.addView(ready, LinearLayout.LayoutParams(dp(112), ViewGroup.LayoutParams.WRAP_CONTENT))
        shell.addView(head)

        shell.addView(text("Real device capability + current setup + project + health. Tap controls here to act; detailed workflow remains below.", 8.4f, muted, false).apply {
            setPadding(0, space(4), 0, space(8))
        })

        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        v267DeviceView = v267MetricCard("DEVICE SPECS", cyan).also { r1.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = space(4) }) }.findViewWithTag("value")
        v267SetupView = v267MetricCard("CURRENT SETUP", gold).also { r1.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = space(4) }) }.findViewWithTag("value")
        v267HealthView = v267MetricCard("CAMERA HEALTH", green).also { r2.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = space(4); topMargin = space(8) }) }.findViewWithTag("value")
        v267ProjectView = v267MetricCard("PROJECT / SLATE", violet).also { r2.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = space(4); topMargin = space(8) }) }.findViewWithTag("value")
        grid.addView(r1)
        grid.addView(r2)
        shell.addView(grid)

        v267AudioView = text("AUDIO • CHECKING", 7.8f, cyan, true).apply { setPadding(space(2), space(9), space(2), 0) }
        shell.addView(v267AudioView)
        v267RecommendationView = text("RECOMMENDATION • CHECKING", 8.2f, gold, true).apply { setPadding(space(2), space(5), space(2), space(2)) }
        shell.addView(v267RecommendationView)

        val readyButton = v267ActionButton("✓ READY TO SHOOT CHECK", gold) {
            refreshV267CommandCenter(animated = true)
            val score = workflowConfidenceScore()
            val result = when {
                score < 0 -> "READINESS UNKNOWN • CHECK TELEMETRY"
                score >= 85 -> "READY $score% • SHOOT"
                else -> "READY $score% • CHECK WARNINGS"
            }
            Toast.makeText(this, result, Toast.LENGTH_SHORT).show()
        }
        shell.addView(readyButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)).apply { topMargin = space(8) })

        if (v267QuickControlsEnabled()) {
            shell.addView(text("QUICK ACTIONS", 8.2f, muted, true).apply { setPadding(space(2), space(10), 0, space(5)) })
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(v267ActionButton("FIELD\nCAM", cyan) { v267OpenSelectedMode() }, LinearLayout.LayoutParams(0, space(52), 1f).apply { rightMargin = space(3) })
            actions.addView(v267ActionButton("HEALTH", green) { v267Open(DevelopUgandaCameraHealthActivity::class.java) }, LinearLayout.LayoutParams(0, space(52), 1f).apply { leftMargin = space(3); rightMargin = space(3) })
            actions.addView(v267ActionButton("DIRECTOR", violet) { v267Open(DevelopUgandaV264LiveCutDirectorActivity::class.java) }, LinearLayout.LayoutParams(0, space(52), 1f).apply { leftMargin = space(3); rightMargin = space(3) })
            actions.addView(v267ActionButton("REVIEW", gold) { v267Open(DevelopUgandaV265ProxySyncReviewActivity::class.java) }, LinearLayout.LayoutParams(0, space(52), 1f).apply { leftMargin = space(3) })
            shell.addView(actions)

            shell.addView(text("QUICK SHOOT PRESET • applies when Field Camera opens", 7.7f, muted, true).apply { setPadding(space(2), space(9), 0, space(5)) })
            val presets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            listOf("NEWS", "INTERVIEW", "CINEMA", "NIGHT", "SOCIAL").forEachIndexed { index, name ->
                presets.addView(v267ActionButton(name, if (index == 2) gold else cyan) { v267QueuePreset(name) }, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    if (index > 0) leftMargin = space(2)
                    if (index < 4) rightMargin = space(2)
                })
            }
            shell.addView(presets)
        }

        v28012SafeUi("V267 COMMAND") { refreshV267CommandCenter(animated = false) }
        return shell
    }

    private fun v267MetricCard(title: String, accent: Int): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(10), space(9), space(10), space(9))
            background = StudioCardStyle.surface(context, card)
            addView(text(title, 7.3f, accent, true))
            addView(text("CHECKING…", 8.2f, white, true).apply {
                tag = "value"
                setPadding(0, space(4), 0, 0)
                minLines = 2
            })
        }

    private fun liveMetricCard(title: String, accent: Int, bounded: Boolean): MetricCardRefs {
        val value = DevelopUgandaLiveMetricTextView(this).apply {
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 16f)
            setTextColor(white)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, space(4), 0, space(4))
            visibility = View.GONE
        }
        val bar = if (bounded) {
            DevelopUgandaEasedMetricBar(this).apply {
                setAccent(accent)
                visibility = View.GONE
            }
        } else {
            null
        }
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(8), space(8), space(8), space(8))
            background = StudioCardStyle.surface(context, card)
            visibility = View.GONE
            StudioCardStyle.bind(this, StudioCardStyle.Role.READOUT, accent)
            addView(text(title, 11f, accent, true))
            addView(
                value,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, touchMinimum()),
            )
            bar?.let {
                addView(
                    it,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, space(8)).apply {
                        topMargin = space(8)
                    },
                )
            }
        }
        return MetricCardRefs(shell, value, bar)
    }

    private fun bindConsoleMetric(
        refs: MetricCardRefs?,
        readout: DevelopUgandaMetricReadout?,
        animated: Boolean,
    ) {
        val target = refs ?: return
        if (readout == null || !readout.value.isFinite()) {
            target.shell.visibility = View.VISIBLE
            target.value.visibility = View.VISIBLE
            target.value.animate().cancel()
            target.value.text = "UNKNOWN"
            target.value.setTextColor(DevelopUgandaFivemods8Theme.contentDim)
            target.value.isClickable = false
            target.value.isLongClickable = false
            target.value.contentDescription = "Value unknown; live source unavailable"
            target.bar?.visibility = View.GONE
            return
        }
        target.shell.visibility = View.VISIBLE
        DevelopUgandaMetricReadouts.bind(this, target.value, readout, animated)
        target.bar?.setLevel(readout.value, animated)
    }

    private fun hideConsoleMetrics() {
        listOf(
            batteryMetric,
            storageMetric,
            thermalMetric,
            readinessMetric,
            takeMetric,
            clipMetric,
            coverageMetric,
            storyMetric,
        ).forEach { refs ->
            refs?.shell?.visibility = View.VISIBLE
            refs?.value?.apply {
                visibility = View.VISIBLE
                animate().cancel()
                text = "UNKNOWN"
                setTextColor(DevelopUgandaFivemods8Theme.contentDim)
                isClickable = false
                isLongClickable = false
                contentDescription = "Value unknown; workflow snapshot failed"
            }
            refs?.bar?.visibility = View.GONE
        }
    }

    private fun refreshConsoleMetrics(
        snapshot: DevelopUgandaV28012ProWorkflowConsole.Snapshot,
        animated: Boolean,
    ) {
        bindConsoleMetric(
            batteryMetric,
            snapshot.battery.takeIf { it >= 0 }?.let { value ->
                DevelopUgandaMetricReadout(
                    id = "battery_percent",
                    label = "BATTERY",
                    value = value.toDouble(),
                    format = { "${it.roundToInt().coerceIn(0, 100)}%" },
                    meaning = "The phone's current reported battery capacity.",
                    action = if (value <= 15) "Connect power before a critical or long take." else "No action needed.",
                    origin = DevelopUgandaMetricOrigin.MEASURED,
                    source = "Android BatteryManager.BATTERY_PROPERTY_CAPACITY",
                    warning = value <= 15,
                )
            },
            animated,
        )
        bindConsoleMetric(
            storageMetric,
            snapshot.freeGb.takeIf { it >= 0L }?.let { value ->
                DevelopUgandaMetricReadout(
                    id = "free_storage_gb",
                    label = "FREE STORAGE",
                    value = value.toDouble(),
                    format = { "${it.roundToInt().coerceAtLeast(0)} GB" },
                    meaning = "Free space on the filesystem used by this app.",
                    action = if (value <= 4L) "Free storage before recording another important take." else "No action needed.",
                    origin = DevelopUgandaMetricOrigin.MEASURED,
                    source = "Android StatFs.availableBytes converted to decimal GB",
                    warning = value <= 4L,
                )
            },
            animated,
        )
        bindConsoleMetric(
            thermalMetric,
            snapshot.thermalStatus.takeIf { it >= 0 }?.let { value ->
                DevelopUgandaMetricReadout(
                    id = "thermal_status",
                    label = "THERMAL",
                    value = value.toDouble(),
                    format = { snapshot.thermal },
                    meaning = "The current thermal pressure state reported by Android.",
                    action = if (value >= PowerManager.THERMAL_STATUS_MODERATE) "Pause non-essential work and let the device cool." else "No action needed.",
                    origin = DevelopUgandaMetricOrigin.MEASURED,
                    source = "Android PowerManager.currentThermalStatus",
                    warning = value >= PowerManager.THERMAL_STATUS_MODERATE,
                )
            },
            animated,
        )
        bindConsoleMetric(
            readinessMetric,
            snapshot.readiness.takeIf { it >= 0 }?.let { value ->
                DevelopUgandaMetricReadout(
                    id = "workflow_readiness",
                    label = "READINESS",
                    value = value.toDouble(),
                    format = { "${it.roundToInt().coerceIn(0, 100)}%" },
                    meaning = "A workflow readiness score derived from current device and recovery state.",
                    action = if (value < 75) "Open the readiness detail and resolve its named warning." else "No action needed.",
                    origin = DevelopUgandaMetricOrigin.DERIVED,
                    source = "Battery, storage, thermal, recovery and lighting state",
                    warning = value < 75,
                )
            },
            animated,
        )
        bindConsoleMetric(
            takeMetric,
            DevelopUgandaMetricReadout(
                id = "take_counter",
                label = "TAKE",
                value = snapshot.take.toDouble(),
                format = { "T${it.roundToInt().coerceAtLeast(1).toString().padStart(3, '0')}" },
                meaning = "The take number currently stored in the active project slate.",
                action = "Change it only from the existing project/slate controls.",
                origin = DevelopUgandaMetricOrigin.MEASURED,
                source = "Persisted project take counter",
            ),
            animated,
        )
        bindConsoleMetric(
            clipMetric,
            DevelopUgandaMetricReadout(
                id = "registered_clips",
                label = "CLIPS",
                value = snapshot.clipCount.toDouble(),
                format = { it.roundToInt().coerceAtLeast(0).toString() },
                meaning = "The largest known registered-clip count across Story Desk and Media Vault.",
                action = "If this is lower than expected, open Media Vault and inspect its visible fault state.",
                origin = DevelopUgandaMetricOrigin.DERIVED,
                source = "max(Story Desk clip count, Media Vault registered clips)",
            ),
            animated,
        )
        bindConsoleMetric(
            coverageMetric,
            DevelopUgandaMetricReadout(
                id = "director_coverage",
                label = "COVERAGE",
                value = snapshot.coverage.toDouble(),
                format = { "${it.roundToInt().coerceIn(0, 100)}%" },
                meaning = "The share of the current Smart Director shot plan marked complete.",
                action = if (snapshot.coverage < 100) "Use the named next shot in Smart Director." else "Review and rate the completed coverage.",
                origin = DevelopUgandaMetricOrigin.DERIVED,
                source = "Completed Smart Director shots divided by planned shots",
            ),
            animated,
        )
        bindConsoleMetric(
            storyMetric,
            DevelopUgandaMetricReadout(
                id = "story_progress",
                label = "STORY",
                value = snapshot.storyProgress.toDouble(),
                format = { "${it.roundToInt().coerceIn(0, 100)}%" },
                meaning = "The completion percentage stored by the current Story Desk workflow.",
                action = if (snapshot.storyProgress < 100) "Capture the Story Desk's named next shot." else "Proceed to review and delivery.",
                origin = DevelopUgandaMetricOrigin.DERIVED,
                source = "Story Desk completed items divided by its current plan",
            ),
            animated,
        )
    }

    private fun v267ActionButton(label: String, accent: Int, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 7.8f)
            minimumWidth = 0
            minimumHeight = 0
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            gravity = Gravity.CENTER
            setPadding(space(5), 0, space(5), 0)
            DevelopUgandaBroadcastPresentation.styleButton(
                this,
                DevelopUgandaButtonWeight.SECONDARY,
                accent,
            )
            setOnClickListener {
                v28012SafeUi("BUTTON • $label") {
                    action()
                }
            }
        }

    private fun v267Open(destination: Class<out Activity>) {
        DevelopUgandaV270Guidance.safeOpen(this, destination)
    }

    private fun v267OpenSelectedMode() {
        val profile = DevelopUgandaModeProfiles.selected(this)
        DevelopUgandaModeProfiles.rememberSelected(this, profile.page)
        v267Open(profile.destination)
    }

    private fun v267QueuePreset(name: String) {
        val preset = name.uppercase(Locale.US).let { if (it in setOf("NEWS", "INTERVIEW", "CINEMA", "NIGHT", "SOCIAL")) it else "NEWS" }
        v267Prefs().edit()
            .putString("pending_quick_preset", preset)
            .putString("last_quick_preset", preset)
            .apply()
        Toast.makeText(this, "$preset PRESET QUEUED • OPENING FIELD CAMERA", Toast.LENGTH_SHORT).show()
        handler.postDelayed({ v267OpenSelectedMode() }, if (v267CommandMotionEnabled()) 120L else 0L)
    }

    private fun refreshV267CommandCenter(animated: Boolean) {
        val live = v267LiveSpecEnabled()
        val score = workflowConfidenceScore()
        val readyLabel = when {
            !live -> "LIVE DATA OFF"
            score < 0 -> "READINESS UNKNOWN"
            score >= 90 -> "READY $score%"
            score >= 75 -> "CHECK $score%"
            else -> "HOLD $score%"
        }
        v267SetLiveText(v267ReadyView, readyLabel, animated)
        if (!live) {
            v267SetLiveText(v267DeviceView, "LIVE SPEC DATA OFF\nEnable in Pro Settings", animated)
            v267SetLiveText(v267SetupView, "QUICK CONTROLS ${if (v267QuickControlsEnabled()) "ON" else "OFF"}\nADVANCED ${if (v267AdvancedSpecsEnabled()) "ON" else "OFF"}", animated)
            v267SetLiveText(v267HealthView, cameraHealthStatus(), animated)
            v267SetLiveText(v267ProjectView, v260ProjectStatus(), animated)
            v267SetLiveText(v267AudioView, "AUDIO • LIVE SPEC DATA OFF", animated)
            v267SetLiveText(v267RecommendationView, "RECOMMENDATION • RUN READY CHECK OR ENABLE LIVE SPEC DATA", animated)
            return
        }
        refreshDeviceSpec(animated)
        v267SetLiveText(v267SetupView, v267CurrentSetupSummary(), animated)
        v267SetLiveText(v267HealthView, cameraHealthStatus() + "\nREADY ${if (score >= 0) "$score%" else "UNKNOWN"}", animated)
        v267SetLiveText(v267ProjectView, v260ProjectStatus(), animated)
        v267SetLiveText(v267AudioView, v267AudioSummary(), animated)
        v267SetLiveText(v267RecommendationView, v267Recommendation(score), animated)
    }

    private fun rollWorkloadNumbers(view: TextView, next: String): Boolean {
        if (!view.getLocalVisibleRect(android.graphics.Rect())) return false
        val current = view.text.toString()
        val previousValues = workloadNumber.findAll(current).map { it.value.toDoubleOrNull() }.toList()
        val nextMatches = workloadNumber.findAll(next).toList()
        if (nextMatches.isEmpty() || previousValues.size != nextMatches.size ||
            workloadNumber.replace(current, "#") != workloadNumber.replace(next, "#")
        ) return false
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (DevelopUgandaMotionPreferences.level(this@DevelopUgandaGeneralHubActivity) ==
                DevelopUgandaMotionLevel.FULL) 460L else 300L
            interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener { animation ->
                val progress = animation.animatedValue as Float
                if (progress >= 1f) {
                    view.text = next
                    workloadRolls.remove(view)
                } else {
                    val frame = StringBuilder(next)
                    for (index in nextMatches.indices.reversed()) {
                        val match = nextMatches[index]
                        val start = previousValues[index] ?: continue
                        val end = match.value.toDoubleOrNull() ?: continue
                        val decimals = match.value.substringAfter('.', "").length
                        val sign = if (match.value.startsWith("+")) "+" else ""
                        val number = String.format(Locale.US, "%$sign.${decimals}f", start + (end - start) * progress)
                        frame.replace(match.range.first, match.range.last + 1, number)
                    }
                    view.text = frame.toString()
                }
            }
        }
        workloadRolls[view] = animator
        animator.start()
        return true
    }

    private fun v267SetLiveText(view: TextView?, value: String, animated: Boolean) {
        val target = view ?: return
        val status = value.uppercase(Locale.US)
        val emphasis = listOf("WARNING", "HOLD", "RECORDING", "REC ").any { status.contains(it) }
        if (target.text.toString() == value) {
            DevelopUgandaStatusMotion.setBreathing(this, target, emphasis)
            return
        }
        DevelopUgandaStatusMotion.setBreathing(this, target, false)
        if (!animated || !v267CommandMotionEnabled() || !target.getLocalVisibleRect(android.graphics.Rect())) {
            workloadRolls.remove(target)?.cancel()
            target.animate().cancel()
            target.text = value
            target.alpha = 1f
            target.scaleX = 1f
            target.scaleY = 1f
            DevelopUgandaStatusMotion.setBreathing(this, target, emphasis)
            return
        }
        workloadRolls.remove(target)?.cancel()
        target.animate().cancel()
        if (rollWorkloadNumbers(target, value)) {
            DevelopUgandaStatusMotion.setBreathing(this, target, emphasis)
            return
        }
        target.animate()
            .alpha(0f)
            .useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity)
            .withEndAction {
                target.text = value
                target.alpha = 0f
                target.scaleX = 1f
                target.scaleY = 1f
                target.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity)
                    .withEndAction {
                        DevelopUgandaStatusMotion.setBreathing(
                            this@DevelopUgandaGeneralHubActivity,
                            target,
                            emphasis,
                        )
                    }
                    .start()
            }
            .start()
    }

    private fun refreshDeviceSpec(animated: Boolean) {
        if (v267DeviceView == null) return
        val advanced = v267AdvancedSpecsEnabled()
        val current = deviceSpec?.takeIf { deviceSpecAdvanced == advanced }
        v267SetLiveText(v267DeviceView, current ?: "READING DEVICE SPECS…", animated)
        if (!homeActive || deviceSpecPending) return
        if (current != null && deviceSpecAt > 0L &&
            android.os.SystemClock.elapsedRealtime() - deviceSpecAt < 30_000L) return
        deviceSpecPending = true
        cameraSpecWorker.execute {
            val summary = runCatching { v267DeviceSpecSummary(advanced) }
            handler.post {
                deviceSpecPending = false
                if (!homeActive || isFinishing || isDestroyed || !v267LiveSpecEnabled()) return@post
                if (advanced != v267AdvancedSpecsEnabled()) {
                    refreshDeviceSpec(false)
                    return@post
                }
                v28012SafeUi("V267 CAMERA SPECS") {
                    deviceSpec = summary.getOrElse { error ->
                        DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V267 DEVICE CAPABILITY READ", error)
                        "DEVICE CAPS UNKNOWN • READ FAILED\nAPI ${Build.VERSION.SDK_INT}"
                    }
                    deviceSpecAdvanced = advanced
                    deviceSpecAt = android.os.SystemClock.elapsedRealtime()
                    v267SetLiveText(v267DeviceView, requireNotNull(deviceSpec), false)
                }
            }
        }
    }

    private fun v267DeviceSpecSummary(advanced: Boolean): String {
        return run {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            var maxW = 0
            var maxH = 0
            var maxFps = 0
            var back = 0
            var front = 0
            var optical = false
            manager.cameraIdList.forEach { id ->
                val c = manager.getCameraCharacteristics(id)
                when (c.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> back++
                    CameraCharacteristics.LENS_FACING_FRONT -> front++
                }
                c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(SurfaceTexture::class.java)
                    ?.forEach { size -> if (size.width.toLong() * size.height > maxW.toLong() * maxH) { maxW = size.width; maxH = size.height } }
                c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    ?.forEach { range -> if (range.upper > maxFps) maxFps = range.upper }
                val ois = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                if (ois?.any { it == CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON } == true) optical = true
            }
            val base = "${back}B/${front}F CAM • MAX OUT ${maxW}×${maxH} • AE ${maxFps}FPS"
            if (advanced) "$base\nOIS ${if (optical) "YES" else "DEVICE"} • API ${Build.VERSION.SDK_INT}" else base
        }
    }

    private fun v267CurrentSetupSummary(): String {
        val bitrate = (v257MotionPrefs().getString("bitrate_mode", "STANDARD") ?: "STANDARD").uppercase(Locale.US)
        val preset = (duSharedPreferences("develop_uganda_v254_field_controls", MODE_PRIVATE).getString("shoot_preset", "CUSTOM") ?: "CUSTOM").uppercase(Locale.US)
        val proxy = (duSharedPreferences("develop_uganda_v265_proxy_sync_review", MODE_PRIVATE).getString("proxy_quality", "BALANCED") ?: "BALANCED").uppercase(Locale.US)
        val last = (v267Prefs().getString("last_quick_preset", preset) ?: preset).uppercase(Locale.US)
        return "$last • BITRATE $bitrate\nTC ${timecodeMode()} • PROXY $proxy"
    }

    private fun v267AudioSummary(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return "AUDIO • INPUT ROUTE UNKNOWN"
        return try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            val inputs = audio.getDevices(AudioManager.GET_DEVICES_INPUTS)
            val names = inputs.take(2).map { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB"
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "BLUETOOTH"
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "WIRED"
                    AudioDeviceInfo.TYPE_BUILTIN_MIC -> "BUILT-IN MIC"
                    else -> device.productName?.toString()?.take(16)?.uppercase(Locale.US) ?: "INPUT"
                }
            }.distinct()
            "AUDIO • ${if (names.isEmpty()) "INPUT ROUTE UNKNOWN" else names.joinToString(" + ")}"
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "V267 AUDIO ROUTE READ", error)
            "AUDIO • INPUT ROUTE UNKNOWN • READ FAILED"
        }
    }

    private fun v267Recommendation(score: Int): String {
        val bat = batteryPercent()
        val free = freeStorageGb()
        val thermal = thermalStatusLabel().removePrefix("THERMAL • ")
        return when {
            free < 0L || bat < 0 || score < 0 -> "RECOMMENDATION • TELEMETRY UNKNOWN • OPEN CAMERA HEALTH"
            free <= 4L -> "RECOMMENDATION • FREE STORAGE FIRST • ${free}GB LEFT"
            bat in 0..12 -> "RECOMMENDATION • CONNECT POWER • BAT ${bat}%"
            thermal in setOf("SEVERE", "CRITICAL", "EMERGENCY", "SHUTDOWN") -> "RECOMMENDATION • ENDURANCE MODE • THERM $thermal"
            score >= 90 -> "RECOMMENDATION • READY TO SHOOT • ${v260ProjectStatus()}"
            else -> "RECOMMENDATION • RUN READY CHECK • SCORE $score%"
        }
    }

    private fun buildFlowTrack(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        flowTrack = row
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(row)
        }
        scroll.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
            topMargin = space(7)
        }
        restartFlowMotion()
        return scroll
    }

    private fun restartFlowMotion() {
        val row = flowTrack ?: return
        row.removeAllViews()
        val profile = DevelopUgandaModeProfiles.selected(this)
        val activeId = DevelopUgandaModeProfiles.stageForDetailed(this, v275CurrentStage())?.id
        profile.stages.forEachIndexed { index, stage ->
            val absent = stage.availability == DevelopUgandaStageAvailability.ABSENT
            val active = !absent && stage.id == activeId
            val state = when {
                absent -> "ABSENT"
                active -> "ACTIVE"
                else -> "PENDING"
            }
            row.addView(
                text("${stage.label}\n$state", 7.1f, if (active) ink else muted, true).apply {
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    alpha = if (absent) 0.52f else 1f
                    background = StudioCardStyle.surface(context,
                        if (active) profile.chromeAccentColor else DevelopUgandaFivemods8Theme.surfaceRaised,
                    )
                    contentDescription = "${profile.shortName}. ${stage.label}. $state. ${stage.nextAction}"
                    setOnClickListener {
                        if (absent) {
                            Toast.makeText(this@DevelopUgandaGeneralHubActivity, "${stage.label} • PROFILE DATA ABSENT", Toast.LENGTH_SHORT).show()
                        } else {
                            v275OpenStage(stage.id)
                        }
                    }
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)).apply {
                    if (index > 0) marginStart = space(4)
                },
            )
        }
    }

    private fun panelBlock(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(14), space(14), space(14), space(14))
            background = StudioCardStyle.surface(context, card)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = space(10)
            }
        }

    private fun section(host: LinearLayout, value: String): TextView {
        val label = text(value, 17f, gold, true).apply {
            tag = "du_section_label"
            setPadding(space(4), space(16), 0, space(7))
        }
        sections.add(label)
        host.addView(label)
        label.postDelayed({
            if (workflowMotionEnabled()) {
                label.alpha = 0f
                label.translationX = -dp(8).toFloat()
                label.animate().alpha(1f).translationX(0f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
            }
        }, (sections.size * 45L).coerceAtMost(450L))
        return label
    }

    private fun routeCard(
        profile: DevelopUgandaModeProfile,
        liveProvider: (() -> String)? = null,
    ): View {
        val view = routeCard(
            title = profile.displayName,
            detail = if (profile.hasProfileData) {
                "${profile.bestFor} • ${profile.instruction}"
            } else {
                "Established ${profile.shortName} route • additive capture profile data is absent"
            },
            accent = profile.chromeAccentColor,
            destination = profile.destination,
            beforeOpen = { DevelopUgandaModeProfiles.rememberSelected(this, profile.page) },
            liveProvider = liveProvider,
        )
        if (DevelopUgandaModeProfiles.selected(this).page == profile.page) {
            DevelopUgandaBroadcastPresentation.styleActionSurface(
                view,
                DevelopUgandaButtonWeight.PRIMARY,
                profile.chromeAccentColor,
                latched = true,
            )
        }
        return view
    }

    private fun applyWorkflowSetup() {
        refreshHomeLayout?.invoke()
        refreshModeSelection?.invoke()
        monitor?.reload()
        workspaceWidgets?.refresh()
        pageControls.refresh()
        refreshLiveCards(false)
    }

    private fun openWorkflowMap(stage: String? = null) {
        val checks=ProductionPath56.stages.drop(1).map{part->
            WorkflowRoute(part,"$part checklist","production56.$part",false){checklist56(part)}
        }
        WorkflowMap.show(this,cards.map { it.route }.filter { it.stage in WorkflowSetup.stages }+Studio19.routes(this)+EngineIndex.routes(this)+checks,::applyWorkflowSetup,stage)
    }

    private fun routeCard(
        title: String,
        detail: String,
        accent: Int,
        destination: Class<out Activity>,
        openAction: (() -> Unit)? = null,
        linkedDestinations: Set<String> = emptySet(),
        beforeOpen: (() -> Unit)? = null,
        liveProvider: (() -> String)? = null
    ): View {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(14), space(11), space(14), space(11))
            background = StudioCardStyle.surface(context, card)
            isClickable = true
            isFocusable = true
            contentDescription = "$title. $detail"
        }
        val route = WorkflowRoute(buildingStage,title,destination.name,liveProvider != null,linkedDestinations) { shell.performClick() }
        Cards17.tag(shell,Cards17.route(route))
        val options = WorkflowSetup.prefs(this).all
        fun option(key: String, default: Boolean = true) = WorkflowSetup.effective(options,route.stage,route.id,key,default)
        shell.visibility = if (option("visible")) View.VISIBLE else View.GONE
        shell.setOnLongClickListener { WorkflowMap.card(this,route,::applyWorkflowSetup); true }
        androidx.core.view.ViewCompat.replaceAccessibilityAction(shell,
            androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
            "Customize card") { view,_ -> view.performLongClick() }
        DevelopUgandaBroadcastPresentation.styleActionSurface(
            shell,
            DevelopUgandaButtonWeight.SECONDARY,
            accent,
        )

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(text(title, 13f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (DevelopUgandaV270Guidance.guidedHelpEnabled(this)) {
            val info = text("ⓘ", 13f, gold, true).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                contentDescription = "Help for $title"
                setOnClickListener {
                    DevelopUgandaV270Guidance.showFeature(
                        this@DevelopUgandaGeneralHubActivity,
                        title,
                        detail,
                        "Tap the main card to open this tool. Use it at the workflow step where it is listed, then return here for the next step."
                    )
                }
            }
            titleRow.addView(info, LinearLayout.LayoutParams(dp(34), dp(34)))
        }
        val arrow = text("›", 17f, white, true).apply { gravity = Gravity.CENTER }
        titleRow.addView(arrow, LinearLayout.LayoutParams(dp(28), dp(28)))
        shell.addView(titleRow)
        val description = text(detail, 11f, muted, false).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, space(3), 0, 0)
            visibility = if (option("descriptions")) View.VISIBLE else View.GONE
        }
        shell.addView(description)
        val tagLabel = text("",12f,accent,false)
        tagLabel.visibility = View.GONE
        shell.addView(tagLabel)

        val live = if (liveProvider != null) {
            var initialFault: DevelopUgandaV28012RuntimeGuard.UiFault? = null
            val initialLive = try { if (option("readings") && option("visible") && liveCardDataEnabled()) liveProvider() else "" } catch (t: Throwable) {
                DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "CARD $title", t).also {
                    initialFault = it
                }
                "STATUS • UNKNOWN • READ FAILED"
            }
            text(initialLive, 7.4f, accent, true).apply {
                tag = "du_state_value"
                setPadding(0, space(6), 0, 0)
                visibility = if (liveCardDataEnabled() && option("readings") && option("visible")) View.VISIBLE else View.GONE
                initialFault?.let { fault ->
                    tag = fault
                    setTextColor(muted)
                    alpha = 0.68f
                    isClickable = true
                    setOnClickListener {
                        showFaultDialog(tag as? DevelopUgandaV28012RuntimeGuard.UiFault)
                    }
                }
            }.also { shell.addView(it) }
        } else null

        WorkflowTouch.bind(shell, WorkflowTouch.Group.CARDS)
        shell.setOnClickListener {
            WorkflowTouch.action(shell)
            lastOpenedCard = shell
            beforeOpen?.invoke()
            if(openAction!=null) openAction() else DevelopUgandaV270Guidance.safeOpen(this@DevelopUgandaGeneralHubActivity, destination)
        }

        shell.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = space(7)
        }
        DevelopUgandaBroadcastPresentation.styleActionSurface(
            shell,
            DevelopUgandaButtonWeight.SECONDARY,
            accent,
        )

        val refs = CardRefs(title, shell, arrow, live, liveProvider, accent, buildingStage, description, route, tagLabel)
        cards.add(refs)
        return shell
    }

    private fun animateEntrance(hero: View) {
        if (!workflowMotionEnabled()) return
        hero.alpha = 0.55f
        hero.translationY = -dp(6).toFloat()
        hero.animate().alpha(1f).translationY(0f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
    }

    private fun refreshLiveCards(animated: Boolean) {
        val enabled = liveCardDataEnabled()
        val options = WorkflowSetup.prefs(this).all
        cards.forEach { refs ->
            fun option(key: String, default: Boolean = true) = WorkflowSetup.effective(options,refs.stage,refs.route.id,key,default)
            val visible = option("visible")
            refs.shell.visibility = if (visible) View.VISIBLE else View.GONE
            refs.description.visibility = if (option("descriptions")) View.VISIBLE else View.GONE
            val lines = if (option("expanded",false)) Int.MAX_VALUE else 2
            if (refs.description.maxLines != lines) refs.description.maxLines = lines
            val rawTags = if (option("tagLabels")) options[WorkflowTags.key(refs.route.id)] as? String else null
            if (refs.tagLabel.tag != rawTags) {
                refs.tagLabel.tag = rawTags
                refs.tagLabel.text = WorkflowTags.decode(rawTags).joinToString(" · ")
                refs.tagLabel.visibility = if (refs.tagLabel.text.isEmpty()) View.GONE else View.VISIBLE
            }
            refs.arrow.visibility = if (option("arrow")) View.VISIBLE else View.GONE
            val show = visible && enabled && option("readings")
            val view = refs.live ?: return@forEach
            view.visibility = if (show) View.VISIBLE else View.GONE
            if (!show) return@forEach
            val provider = refs.liveProvider ?: return@forEach
            val next = try {
                provider().also {
                    view.setTextColor(refs.liveColor)
                    view.alpha = 1f
                    view.setOnClickListener(null)
                    view.isClickable = false
                }
            } catch (error: Exception) {
                val fault = DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "CARD ${refs.title}", error)
                view.setTextColor(muted)
                view.alpha = 0.68f
                view.isClickable = true
                view.tag = fault
                view.setOnClickListener { showFaultDialog(view.tag as? DevelopUgandaV28012RuntimeGuard.UiFault) }
                "STATUS • UNKNOWN • READ FAILED"
            }
            if (view.text.toString() != next) {
                val canAnimate = animated && StudioCardStyle.words(this) != StudioCardStyle.Words.STATIC && view.getLocalVisibleRect(android.graphics.Rect()) && workflowMotionEnabled()
                workloadRolls.remove(view)?.cancel()
                if (canAnimate && rollWorkloadNumbers(view, next)) return@forEach
                view.text = next
                if (canAnimate) {
                    view.animate().cancel()
                    view.alpha = 0.48f
                    view.translationX = if (StudioCardStyle.words(this) == StudioCardStyle.Words.SLIDE) dp(3).toFloat() else 0f
                    view.animate().alpha(1f).translationX(0f).useDevelopUgandaMotion(this@DevelopUgandaGeneralHubActivity).start()
                }
            }
        }
    }

    private fun infoCard(title: String, detail: String, accent: Int): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space(14), space(11), space(14), space(11))
            background = StudioCardStyle.surface(context, card)
            StudioCardStyle.bind(this, StudioCardStyle.Role.READOUT, accent)
            addView(text(title, 12.5f, accent, true))
            addView(text(detail, 8.8f, muted, false).apply { setPadding(0, space(5), 0, 0) })
        }

    private fun fieldCameraStatus(): String {
        val p = v257MotionPrefs()
        val bitrate = p.getString("bitrate_mode", "STANDARD") ?: "STANDARD"
        val motion = p.getString("home_motion_style", "SUBTLE") ?: "SUBTLE"
        val score = workflowConfidenceScore()
        val smart = if (!v259Prefs().getBoolean("confidence_meter", true)) "SMART OFF"
        else if (score >= 0) "SMART $score%" else "SMART UNKNOWN"
        return "${v260ProjectStatus()} • $smart • BITRATE ${bitrate.uppercase(Locale.US)} • CAMERA MOTION ${motion.uppercase(Locale.US)}"
    }

    private fun modeRouteStatus(profile: DevelopUgandaModeProfile): String {
        val preview = DevelopUgandaFiveModesDiagnostics.snapshot(this)
            .firstOrNull { it.page == profile.page }
        val previewState = preview?.let { "PREVIEW ${it.state}" } ?: "PREVIEW UNKNOWN"
        val spec = if (profile.hasProfileData && profile.frameRate != null && profile.targetBitrateBps != null) {
            "${profile.qualityName} • ${profile.frameRate}FPS • ${profile.targetBitrateBps / 1_000_000}Mbps"
        } else {
            "CAPTURE PROFILE DATA ABSENT"
        }
        val lastTake = DevelopUgandaV274MediaVaultStore.lastClipForMode(this, profile.page)?.let {
            "LAST ${DevelopUgandaV274MediaVaultStore.shortName(it.name)}"
        } ?: "LAST TAKE UNKNOWN"
        val selected = if (DevelopUgandaModeProfiles.selected(this).page == profile.page) " • SELECTED" else ""
        return "$previewState • $spec • $lastTake$selected"
    }

    private fun workflowConfidenceScore(): Int {
        var score = 100
        val battery = batteryPercent()
        val free = freeStorageGb()
        val audio = v267AudioSummary()
        if (battery < 0 || free < 0L || audio.contains("UNKNOWN", true)) return -1
        if (battery in 0..5) score -= 28 else if (battery in 6..15) score -= 14
        if (free <= 1L) score -= 36 else if (free <= 4L) score -= 20 else if (free <= 8L) score -= 9
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return -1
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val pm = getSystemService(POWER_SERVICE) as PowerManager
                score -= when {
                    pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_CRITICAL -> 42
                    pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> 28
                    pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> 10
                    else -> 0
                }
            } catch (error: Exception) {
                DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "WORKFLOW THERMAL READ", error)
                return -1
            }
        }
        return score.coerceIn(0, 100)
    }

    private fun timecodeMode(): String =
        (v256Prefs().getString("timecode_mode", "REC RUN") ?: "REC RUN").uppercase(Locale.US)

    private fun batteryPercent(): Int {
        return try {
            val manager = getSystemService(BATTERY_SERVICE) as BatteryManager
            val value = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (value !in 0..100) {
                DevelopUgandaV28012RuntimeGuard.recordUiFault(
                    this,
                    "WORKFLOW BATTERY READ",
                    IllegalStateException("Battery capacity unavailable: $value"),
                )
                -1
            } else value
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "WORKFLOW BATTERY READ", error)
            -1
        }
    }

    private fun freeStorageGb(): Long {
        return DevelopUgandaV276RecordingSafety.freeStorageBytesMeasured(this)
            ?.div(1_000_000_000L)
            ?: -1L
    }

    private fun thermalStatusLabel(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "THERMAL • UNKNOWN • API UNSUPPORTED"
        return try {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            val state = when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "COOL"
                PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
                PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
                PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
                else -> "UNKNOWN"
            }
            "THERMAL • $state"
        } catch (error: Exception) {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, "WORKFLOW THERMAL LABEL", error)
            "THERMAL • UNKNOWN"
        }
    }

    private fun directorSetupStatus(group: Boolean): String {
        val host = duSharedPreferences("develop_uganda_v262_remote", MODE_PRIVATE)
        if (!group) return if (host.getString("last_host", "").isNullOrBlank()) "Enter the camera address and PIN"
            else "Saved address · open for live connection and tally"
        val slots = duSharedPreferences("develop_uganda_v263_multicam", MODE_PRIVATE)
        val configured = (0..3).count {
            !slots.getString("slot_${it}_host", "").isNullOrBlank() &&
                slots.getString("slot_${it}_pin", "").orEmpty().length == 4
        }
        return "$configured of 4 inputs configured · open for preview and program"
    }

    private fun cameraHealthStatus(): String {
        return CameraHealthReadout.read(this).display()
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            DevelopUgandaFivemods8Theme.applyTypeScale(this, size)
            setTextColor(color)
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            gravity = Gravity.START
        }

    private fun space(value: Int): Int = DevelopUgandaFivemods8Theme.spacingPx(value)

    private fun touchMinimum(): Int = DevelopUgandaFivemods8Theme.touchMinimumPx

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
