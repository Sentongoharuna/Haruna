#!/usr/bin/env python3
"""Source-contract gate carried forward through the verified FIVEMODS 12 chain."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
PACKAGE = ROOT / "app/src/main/java/com/sentongoharuna/pulse"
EVIDENCE = ROOT / "build/verification"


def need(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit(f"SOURCE CONTRACT FAILED: {message}")


def read(name: str) -> str:
    path = PACKAGE / name
    need(path.is_file(), f"required source missing: {name}")
    return path.read_text(encoding="utf-8")


def selected(text: str, start: str, end: str, label: str) -> str:
    need(text.count(start) == 1, f"{label} start anchor changed")
    need(text.count(end) == 1, f"{label} end anchor changed")
    begin = text.index(start)
    return text[begin : text.index(end, begin)]


camera = read("DevelopUgandaCameraActivity.kt")

# The original protected construction block contains 1/4/1. Two later,
# separately protected state updates bring the complete-file inventory to
# 2/4/1. Checking both catches a moved, added, or removed preview scrim.
camera_ui = selected(
    camera,
    "    private fun buildUi() {",
    "\n    private fun requestPermissionsAndStart()",
    "camera UI",
)
for alpha, expected in {38: 1, 66: 4, 82: 1}.items():
    found = camera_ui.count(f"DevelopUgandaFivemods8Theme.surfaceScrim({alpha})")
    need(found == expected, f"camera UI surfaceScrim({alpha}) {found} != {expected}")
for alpha, expected in {38: 2, 66: 4, 82: 1}.items():
    found = camera.count(f"DevelopUgandaFivemods8Theme.surfaceScrim({alpha})")
    need(found == expected, f"whole-file surfaceScrim({alpha}) {found} != {expected}")
need(
    "du_viewfinder_indicator_backing" not in camera,
    "opaque viewfinder backing token reached CameraActivity",
)

exposure = read("ExposureController.kt")
for entry in ("CONTROL_AE_LOCK", "CONTROL_AWB_LOCK", "SENSOR_FRAME_DURATION", "matchesRequest()", "beforeRecord", "CameraDeviceProbe.latest"):
    need(entry in exposure, "exposure controller missing " + entry)
for owner in (camera,read("DevelopUgandaLiveActivity.kt")):
    need("setExposureCompensationIndex(" not in owner, "EV bypassed the shared controller")
    for entry in ("exposureControl.bind(", "exposureControl.beforeRecord(", "exposureControl.begin(", "exposureControl.end(", "exposureControl.callback("):
        need(entry in owner, "unprotected recorder or preview " + entry)
need("f9ApplyInterviewExposure()" not in camera and "exposureControl.autoPreview" in camera,
     "ambient sensor or tracking can re-meter a take")

controls = selected(
    camera,
    "    private fun v244ApplyCamera2Controls(restoreImageProcessing: Boolean = false): String {",
    "\n    internal fun v244CycleShutterAngle(): String {",
    "Camera2 controls",
)
need(controls.count("CaptureRequest.CONTROL_AE_MODE_OFF") == 1,
     "manual exposure branch changed")
need(controls.count("CaptureRequest.CONTROL_AE_MODE_ON") == 1,
     "automatic exposure branch changed")
need(controls.count("exposureControl.profile(") == 1, "full profile lost AE/AWB policy")
need(camera.count("f9InterviewFrameRateRange") == 3,
     "Interview FPS helper inventory changed")

navigator = read("DevelopUgandaCameraModeNavigator.kt")
for anchor in (
    "CAMERA_HANDOFF_SETTLE_MS = 850L",
    "releaseCamera()",
    "outer.postDelayed(",
    "DevelopUgandaCameraModeRoutes.launch(activity, destination)",
):
    need(navigator.count(anchor) == 1, f"release handoff changed: {anchor}")
need("setBackgroundColor(DevelopUgandaFivemods8Theme.transparent)" in navigator,
     "bottom camera navigator regained a filled background")
need("surfaceScrim(240)" not in navigator and "surfaceRaised" not in navigator,
     "bottom camera icons regained blue backing plates")

profiles = read("DevelopUgandaModeProfiles.kt")
need(
    re.search(
        r"navigatorOrder\s*=\s*listOf\(\s*main\s*,\s*live\s*,\s*tikTok\s*,\s*status\s*,\s*interview\s*\)",
        profiles,
    ) is not None,
    "five-mode navigator order changed",
)
need(profiles.count("stages = listOf(") == 5, "per-mode stage lists missing")
need(profiles.count("profileData = DevelopUgandaModeDataAvailability.ABSENT") == 2,
     "MAIN/LIVE ABSENT contract changed")
need(profiles.count("DevelopUgandaStageAvailability.ABSENT") == 10,
     "MAIN/LIVE stage shells must remain explicitly ABSENT")
for required in ("STREAM_KEY", "CONNECTION", "SEGMENT", "SHARE", "SUBJECT_LOCK", "MARKERS"):
    need(f'"{required}"' in profiles, f"per-mode stage missing: {required}")

for name, checks in {
    "PicturePanel23.kt": ("setMixed(", "setMotion(", "setDetail(", "holdFocus()", "s?.choose(", "switch23(", "tone22"),
    "PictureDial23.kt": ("SweepGradient", "ACTION_CANCEL", "ACTION_SET_PROGRESS", "WorkflowTouch.detent"),
    "LiveDesk21.kt": ("PicturePanel23", "3D picture", "Touch feedback"),
    "WorkflowTouch.kt": ("cameraWindows", "options?.on(\"haptic\")", "options?.on(\"motion\")"),
    "PictureHome23.kt": ("CameraLayout21.level", "ShootMode.PRO_VIDEO", "ShootMode.PHOTO")
}.items():
    module=read(name)
    for mark in checks:
        need(mark in module, "Missing picture control in "+name+" / "+mark)

presentation = read("DevelopUgandaBroadcastPresentation.kt")
need("enum class DevelopUgandaButtonWeight" in presentation,
     "shared button system missing")
for state in ("PRIMARY", "SECONDARY", "TERTIARY", "DESTRUCTIVE"):
    need(state in presentation, f"button weight missing: {state}")
touch_feedback = read("WorkflowTouch.kt")
need("WorkflowTouch.bind(view)" in presentation and "systemReduceMotion" in presentation and
     "DevelopUgandaMotionPreferences.animationAllowed(c)" in touch_feedback and
     "Settings.Global.ANIMATOR_DURATION_SCALE" in touch_feedback,
     "shared motion/reduce-motion routing missing")

readout = read("DevelopUgandaLiveReadout.kt")
for anchor in (
    "DevelopUgandaRollingMetricBuffer",
    "60_000L",
    "DevelopUgandaMetricTrendView",
    "DevelopUgandaMotionLevel",
    "OFF",
    "STANDARD",
    "FULL",
):
    need(anchor in readout, f"metric/motion component missing: {anchor}")
need("TRANSITION_ANIMATION_SCALE" in readout,
     "system reduce-motion setting is not respected")

chrome = read("DevelopUgandaBroadcastCameraChrome.kt")
for anchor in (
    "ACTION SAFE", "TITLE SAFE", "CLEAN", "HOLD UNLOCK",
    "left_handed", "dark_adapt", "screen_dim", "OrientationEventListener",
):
    need(anchor in chrome, f"camera chrome capability missing: {anchor}")
need("Handler(" not in chrome and "postDelayed(" not in chrome,
     "camera chrome introduced a timer")
need(re.search(r"0x[0-9A-Fa-f]{6,8}|#[0-9A-Fa-f]{6,8}", chrome) is None,
     "camera chrome introduced a colour literal")
need("DevelopUgandaBroadcastCameraChrome.attach(" in camera,
     "shared chrome is detached from CameraActivity")
live = read("DevelopUgandaLiveActivity.kt")
need("DevelopUgandaBroadcastCameraChrome.attach(" not in live and
     "broadcastCameraChrome = null" in live,
     "legacy LIVE side rail returned to the default viewfinder")
for duplicate in ("statusStrip", 'field("MODE"', 'field("FORMAT"', 'field("CODEC"',
                  'field("TC"', 'field("BAT"', 'field("FREE"', 'field("AUDIO"'):
    need(duplicate not in chrome, f"legacy duplicate camera readout returned: {duplicate}")
for anchor in (
    'tag = "gi3_quick_rail"',
    'listOf(cleanButton, markButton, lockButton, moreButton)',
    'private fun showMoreControls()',
    '"FRAMING GUIDES',
    '"CONTROL SIDE',
    '"NIGHT CHROME',
    '"SCREEN DIM',
):
    need(anchor in chrome, f"minimal camera quick-control contract missing: {anchor}")

# 286.30 adaptive workspace: use the current app window and the real physical
# FoldingFeature when available. Window-size classes remain the honest fallback
# for tablets/resizable windows. This layer stays isolated from capture.
responsive = read("DevelopUgandaResponsiveDeviceLayout.kt")
for anchor in (
    "enum class Preference",
    "enum class ControlPane",
    "AUTO",
    "ORDINARY_PHONE",
    "FOLDABLE",
    "enum class WidthClass",
    "enum class HeightClass",
    "enum class FoldAxis",
    "enum class Posture",
    "MEDIUM_WIDTH_DP = 600",
    "EXPANDED_WIDTH_DP = 840",
    "MEDIUM_HEIGHT_DP = 480",
    "EXPANDED_HEIGHT_DP = 900",
    "WindowMetricsCalculator.getOrCreate()",
    "WindowInfoTracker.getOrCreate(activity)",
    ".windowLayoutInfo(activity)",
    "FoldingFeature.State.HALF_OPENED",
    "feature.isSeparating",
    "FoldingFeature.OcclusionType.FULL",
    "Posture.BOOK",
    "Posture.TABLETOP",
    "physicalFoldPresent",
    "duSharedPreferences(PREFS",
    "private class WindowSession",
    "val listeners = linkedMapOf",
    "notifyObservers(activity",
    "activeWindowCollectorCount",
    "showControlPaneChooser",
    "diagnosticSummary",
    "applyDeckGeometry",
    "applyStatusGeometry",
    "applyBottomCardGeometry",
    "applyDialogGeometry",
    "capture, exposure and saved files are unchanged",
):
    need(anchor in responsive, f"adaptive window contract missing: {anchor}")
for forbidden in ("CameraX", "RootEncoder", "VideoCapture", "Recorder.Builder", "setExposureCompensationIndex"):
    # CameraX and RootEncoder may appear only before the object in its comment.
    body = responsive[responsive.index("object DevelopUgandaResponsiveDeviceLayout") :]
    need(forbidden not in body, f"responsive screen layout reached capture code: {forbidden}")

adaptive = read("DevelopUgandaAdaptiveFormatUi.kt")
for anchor in (
    "DevelopUgandaResponsiveDeviceLayout.selected(activity)",
    "DevelopUgandaResponsiveDeviceLayout.state(activity)",
    "DevelopUgandaResponsiveDeviceLayout.observe(activity)",
    "DevelopUgandaResponsiveDeviceLayout.applyDeckGeometry(",
    "DevelopUgandaResponsiveDeviceLayout.applyStatusGeometry(",
    "DevelopUgandaResponsiveDeviceLayout.Resolved.FOLDABLE",
    'view<LinearLayout>("v237_camera_deck")',
    'view<LinearLayout>("v237_live_deck")',
):
    need(anchor in adaptive, f"responsive layout is detached from existing adaptive UI: {anchor}")

for host in ("DevelopUgandaCameraActivity.kt", "DevelopUgandaLiveActivity.kt"):
    need("releaseCap.draw(this,canvas" in read(host), f"shutter missing in {host}")
for file_name, anchor in (
    ("StudioCardStyle.kt", "StudioHardware.layer("),
    ("CameraPreviewStyle.kt", "StudioHardware.Part.FINDER"),
    ("InterfaceStudio.kt", "metal_reset"),
    ("DevelopUgandaBroadcastPresentation.kt", "StudioTracks.install(root)"),
    ("DevelopUgandaDialogStyler.kt", "StudioTracks.install(window.decorView)"),
    ("StudioHardware.kt", "Drawable.ConstantState()"),
):
    need(anchor in read(file_name), f"missing Stage 8 connection in {file_name}")
for screen, hooks in {
    "ConsoleStyle.kt": ("SAMPLER(", "MIXER(", "DASH(", "TAPE(", "fun dial(", "fun switch(", "fun shutter("),
    "CameraBank.kt": ("ConsoleStyle.MIXER","ConsoleStyle.SAMPLER","ConsoleStyle.DASH","fun place("),
    "ClarityRack.kt": ("MonitorLevel", "requestDisallowInterceptTouchEvent", "ACTION_CANCEL", "Math.toDegrees", "padSide", "nextFine"),
    "MotionExposure.kt": ('PAN("Planned pan",5_000_000L)',),
    "NightMotion.kt": ("fun targetNs(", "fun due(", "unregisterListener"),
    "InterfaceSkin.kt": ("selectDeck(", "Finish.GRAPHITE", "forCamera()", "defaultFit", "setRaised("),
    "StudioCardAppearance.kt": ("skin.basicLines", "R.color.du_outline"),
    "NaturalDetail.kt": ("preferredEdge(edge,still)", "R.EDGE_MODE_FAST in modes", "manual?.edge"),
    "ExposureController.kt": ("MotionExposure.defaultFor", "SubjectFocus.inTransit", "stableRate"),
    "InterfaceStudio.kt": ('"Basic lines"', '"Custom look"', '"Ceramic"', '"Camera buttons"', '"Fit whole frame"', '"App buttons and cards"'),
    "DevelopUgandaGeneralHubActivity.kt": ("home_fill", "home_camera_switches", "cameraShortcuts(selected.page)"),
    "ModeTools.kt": ("FinderFraming.add(",),
    "TabletopCameraLayout.kt": ("changeFraming(", "PreviewView.ScaleType.FIT_CENTER"),
    "FinderFraming.kt": ("preview.scaleType=scale", "remove(key)", "layout.changeFraming(scale)"),
    "LookFiles.kt": ("cameraDepth finderFit",),
    "TactileSwitch.kt": ("SwitchFace.PILL", "if(flat", "host.performClick()"),
}.items():
    for hook in hooks:
        need(hook in read(screen), f"Stage 9 link missing in {screen}: {hook}")
for capture in ("setZoomRatio(", "setLinearZoom(", "setTargetResolution(", "bindToLifecycle(", "Recorder.Builder"):
    need(capture not in read("FinderFraming.kt"), f"framing control is modifying capture: {capture}")
gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
need('versionCode = 30001' in gradle and 'versionName = "300.01-main106.9"' in gradle,
     "main adjustments version identity changed")
need('implementation("androidx.window:window:1.5.1")' in gradle,
     "stable Jetpack WindowManager dependency missing")
adaptive_pages = read("DevelopUgandaAdaptivePageLayout.kt")
for anchor in (
    "TAG_FULL_SPAN",
    "TAG_TWO_PANE",
    "fun attach(",
    "fun rebalanceDynamic(",
    "fun attachEditor(",
    "restoreOperatorState",
    "estimatedWeight",
    "dynamicOrder",
    "FoldAxis.VERTICAL",
    "FoldAxis.HORIZONTAL",
):
    need(anchor in adaptive_pages, f"app-wide adaptive page contract missing: {anchor}")
for file_name, anchor in (
    ("DevelopUgandaGeneralHubActivity.kt", "DevelopUgandaAdaptivePageLayout.attach(this, scroll, page"),
    ("DevelopUgandaV275ControlSurface.kt", "DevelopUgandaAdaptivePageLayout.attach(this, scroll, page"),
    ("DevelopUgandaFivemods12FieldUi.kt", "DevelopUgandaAdaptivePageLayout.attach(this, scroll, page"),
    ("DevelopUgandaV274MediaVault.kt", "DevelopUgandaAdaptivePageLayout.attachDynamic(this, clipList)"),
    ("DevelopUgandaStoryPackagesActivity.kt", "DevelopUgandaAdaptivePageLayout.attachDynamic(this, host)"),
    ("DevelopUgandaEditorActivity.kt", "DevelopUgandaAdaptivePageLayout.attachEditor(this, workspace"),
    ("DevelopUgandaRtmpsLiveActivity.kt", "DevelopUgandaAdaptivePageLayout.attachPreviewConsole(this, body"),
    ("DevelopUgandaDeliveryQueue.kt", "DevelopUgandaAdaptivePageLayout.recapture(content)"),
    ("DevelopUgandaSealVerification.kt", "DevelopUgandaAdaptivePageLayout.attachDynamic(this, list)"),
    ("DevelopUgandaV269SmartStoryDesk.kt", "DevelopUgandaAdaptivePageLayout.recapture(host)"),
):
    need(anchor in read(file_name), f"adaptive workspace detached from {file_name}")
need("PHONE / FOLD / WIDE WORKSPACE" in read("DevelopUgandaV275ControlSurface.kt"),
     "shared display selector missing from settings")
need(read("DevelopUgandaV275ControlSurface.kt").count("FOLD HUD PANE") >= 2,
     "shared Fold HUD pane selector missing from settings")
need("Display · ${DevelopUgandaResponsiveDeviceLayout.summary(home)}" in read("DevelopUgandaGeneralHubActivity.kt") and
     "DevelopUgandaResponsiveDeviceLayout.showChooser(home" in read("DevelopUgandaGeneralHubActivity.kt"),
     "shared display selector missing from hub")
need("DevelopUgandaResponsiveDeviceLayout.showChooser(" in camera,
     "REPORT/INTERVIEW display-layout choice missing")
for anchor in ("OPERATING CONTROLS", "DISPLAY & OUTPUT", "DIRECTOR & METADATA"):
    need(anchor in camera, f"Fold REPORT settings section missing: {anchor}")
live = read("DevelopUgandaLiveActivity.kt")
need("DevelopUgandaResponsiveDeviceLayout.showChooser(" in live,
     "LIVE display-layout choice missing")
need("showLiveCraftSettings" in live and "LIVE CRAFT CONTROLS" in live,
     "Fold LIVE craft controls are not reachable through Settings")

theme = read("DevelopUgandaFivemods8Theme.kt")
for inset_anchor in (
    "WindowInsetsCompat.Type.systemBars()",
    "WindowInsetsCompat.Type.displayCutout()",
    "WindowInsetsCompat.Type.ime()",
    "maxOf(safe.bottom, ime.bottom)",
):
    need(inset_anchor in theme, f"system/IME inset safety missing: {inset_anchor}")

manifest_path = ROOT / "app/src/main/AndroidManifest.xml"
need(manifest_path.is_file(), "Android manifest missing")
manifest = manifest_path.read_text(encoding="utf-8")
need('android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"' in manifest
     and 'android:name=".IslandInboxActivity" android:exported="false"' in manifest
     and 'android.permission.QUERY_ALL_PACKAGES' not in manifest, "Island permission boundary")
need('android:resizeableActivity="true"' in manifest,
     "application is not resizable on folding displays")
for activity_name in (
    "DevelopUgandaAllProCameraActivity",
    "DevelopUgandaLiveActivity",
    "DevelopUgandaTikTokCameraActivity",
    "DevelopUgandaStatusCameraActivity",
    "DevelopUgandaInterviewCameraActivity",
    "DevelopUgandaGeneralHubActivity",
    "DevelopUgandaEditorActivity",
    "DevelopUgandaStoryPackagesActivity",
    "DevelopUgandaV274MediaVaultActivity",
    "DevelopUgandaV275CameraSettingsActivity",
    "DevelopUgandaV275WorkflowSettingsActivity",
    "DevelopUgandaV276RecoveryCenterActivity",
    "DevelopUgandaFivemods12FieldConsoleActivity",
):
    activity_match = re.search(
        rf'<activity\s+android:name="\.{activity_name}".*?/>',
        manifest,
        re.DOTALL,
    )
    need(activity_match is not None, f"five-mode activity missing: {activity_name}")
    activity_block = activity_match.group(0)
    need('android:screenOrientation="unspecified"' in activity_block,
         f"{activity_name} cannot follow fold orientation")
    need('android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden"' in activity_block,
         f"{activity_name} restarts instead of relaying out on fold/unfold")

motion = read("DevelopUgandaV273MotionShotControl.kt")
need("color = DevelopUgandaFivemods8Theme.outline" in motion,
     "motion guide lines no longer use outline")
need("color = DevelopUgandaFivemods8Theme.accent" in motion,
     "motion guide centre no longer uses accent")

captions = read("DevelopUgandaReviewedCaptions.kt")
engine = read("DevelopUgandaTranscriptEngine.kt")
for anchor in (
    "DRAFT_REVIEW_REQUIRED", "CONFIRMED_UNTIMED", "caption_burn_allowed",
    "DevelopUgandaReviewedCaptionOverlay", "WORD CONFIDENCE UNAVAILABLE",
    "PACE", "PAUSE", "seal_scope",
):
    need(anchor.lower() in captions.lower(), f"reviewed caption contract missing: {anchor}")
need("No cloud recognizer was substituted" in engine,
     "on-device-only recognizer honesty contract missing")

exporter = read("DevelopUgandaFivemods9DualOutputExporter.kt")
need("overlays += DevelopUgandaReviewedCaptionOverlay(cues)" in exporter,
     "reviewed captions left the BRAND overlay chain")
need("prepareReviewedCaptions" in exporter and "DevelopUgandaCaptionReview.prepare" in exporter,
     "mandatory review gate missing")
for contract in (
    "clean.videoSamples != brand.videoSamples",
    "Timeline origin differs",
    "Frame timestamp sequence differs",
    "CLEAN SAVED • BRAND MISSING",
):
    need(contract in exporter, f"CLEAN/BRAND contract changed: {contract}")

# FIVEMODS 12 additions are additive around the protected capture/encoding
# chain. They must remain measurable, bounded and explicit about UNKNOWN.
identity12 = read("DevelopUgandaFivemods12Identity.kt")
for code in ("MCAM", "LIVE", "TIK", "STAT", "INTV"):
    need(f'"{code}"' in identity12, f"fixed mode identity missing: {code}")
need(identity12.count("DevelopUgandaFivemods12ModeIdentity(") == 6,
     "five identity records changed")  # data-class declaration + five records
for anchor in (
    "cleanBytesModified\", false",
    "writeCleanSidecar",
    "prefixedStem",
    "modeCode",
    "modeName",
    "mediaStoreNameWhere",
    "isAppMediaName",
):
    need(anchor in identity12, f"CLEAN identity sidecar contract missing: {anchor}")

reliability12 = read("DevelopUgandaFivemods12Reliability.kt")
for check in ("camera(context)", "microphone(context)", "storage(context, mode)",
              "permissions(context)", "gps(context)", "network(context)",
              "battery(context)", "temperature(context)"):
    need(check in reliability12, f"eight-item preflight missing: {check}")
for state in ("READY", "LIMITED", "UNAVAILABLE", "UNKNOWN"):
    need(state in reliability12, f"preflight state missing: {state}")
for result in ("RECOVERED", "PARTLY RECOVERED", "COULD NOT RECOVER"):
    need(result in reliability12, f"recovery result missing: {result}")
for privacy in ("REDACTED_URL", "REDACTED_COORDINATE", "stream keys", "exception messages"):
    need(privacy in reliability12, f"privacy-safe diagnostics contract missing: {privacy}")

field_ui12 = read("DevelopUgandaFivemods12FieldUi.kt")
for anchor in (
    "MAX_RESTARTS = 2",
    "FRAME_TIMEOUT_MS = 4_500L",
    "PREVIEW UNAVAILABLE • STOPPED AFTER 2 RESTARTS",
    "DevelopUgandaFivemods12RecordingProtection.state",
    "DevelopUgandaBroadcastPresentation.motionLevel",
    "RTMPS network encoder has no approved identity overlay hook",
    "RECOVERY 100%",
    "UPLOAD $uploadProgress",
):
    need(anchor in field_ui12, f"field reliability UI contract missing: {anchor}")
need("ImageAnalysis" not in field_ui12 and "Recorder.Builder" not in field_ui12,
     "preview recovery introduced a new capture/encoding path")
need('tag = "f12_status_strip"' in field_ui12,
     "single FIVEMODS 12 camera-status owner missing")
need(field_ui12.count("setAutoSizeTextTypeUniformWithConfiguration(6, 11, 1") >= 4,
     "large-font camera header can truncate instead of fitting its measured width")
need("val maximumAccessibilityText = fontScale >= 1.8f" in field_ui12 and
     field_ui12.count("setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)") >= 4 and
     field_ui12.count("setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 6f)") >= 4,
     "maximum-accessibility camera status still depends on late Android autosize")
need("text = identity.burnLabel.uppercase(Locale.US)" in field_ui12,
     "camera status identity regained a redundant icon word at large font scale")
need("compactGpsHud(DevelopUgandaFivemods12Preflight.shortGpsLabel(activity))" in field_ui12 and
     "compactStateHud(DevelopUgandaFivemods12Preflight.shortNetworkLabel(activity))" in field_ui12 and
     'append(" • WARN ").append(warnings.size)' in field_ui12,
     "camera device HUD regained verbose reasons that cannot fit one measured line")
need("orientation = if (largeSystemText) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL" in field_ui12 and
     field_ui12.count("LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(22))") >= 2,
     "large-font camera identity and preview state lost their full-width rows")
for field in ("mode", "format", "codec", "timecode", "storage", "battery", "audio"):
    need(f"panel.addView(row({field}))" in field_ui12,
         f"large-font {field} status lost its full-width measured row")
for field in ("mode", "format", "codec", "timecode", "storage", "battery", "audio"):
    need(field_ui12.count(f"val {field} = metric()") == 1,
         f"{field} status is not created from exactly one call site")
need("root.addView(\n            previewNarrationPanel" not in camera,
     "legacy CameraActivity status/narration panel is visible")
live_source = read("DevelopUgandaLiveActivity.kt")
need("root.addView(\n            topPanel" not in live_source,
     "legacy LIVE status panel is visible")
need("identity?.burnLabel" in exporter,
     "mode code + name left the existing BRAND overlay path")
need("videoEffects += f12DeliveryIdentityOverlay(request.profile)" in camera,
     "social/status delivery copies lost their existing Media3 identity overlay")

theme12 = read("DevelopUgandaFivemods8Theme.kt")
for anchor in (
    "DevelopUgandaFivemods12LiveDigits",
    "previous != current",
    "UNKNOWN\" !in upper",
    "DevelopUgandaMotionLevel.OFF",
    "isImmersiveCamera(activity)",
    "WindowInsetsCompat.Type.systemBars()",
):
    need(anchor in theme12, f"global live-digit/readability contract missing: {anchor}")

# Typed-preference crash containment. Native preference access is allowed only
# inside the guarded proxy, and every typed getter is implemented there.
safe_preferences = read("DevelopUgandaSafePreferences.kt")
for source_path in PACKAGE.rglob("*.kt"):
    if source_path.name == "DevelopUgandaSafePreferences.kt":
        continue
    source_text = source_path.read_text(encoding="utf-8")
    need("getSharedPreferences(" not in source_text,
         f"raw SharedPreferences factory outside guard: {source_path.name}")
for getter in ("getBoolean", "getInt", "getLong", "getFloat", "getString", "getStringSet"):
    need(f"override fun {getter}" in safe_preferences,
         f"guarded preference getter missing: {getter}")
need('develop_uganda_live_camera/audio' in safe_preferences and '"ON"' in safe_preferences,
     "LIVE audio String-to-Boolean migration missing")
need("DevelopUgandaPreferenceMigration.run(this)" in theme12,
     "typed-preference launch migration is not installed")

# Storage must be measured on a directory this app can actually stat; unknown
# bitrate may hide take capacity, never the measured free-space value.
recording_safety = read("DevelopUgandaV276RecordingSafety.kt")
for anchor in ("StorageManager", "StatFs", "getExternalFilesDir", "availableBytes", "StorageMeasurement"):
    need(anchor in recording_safety, f"measured storage path missing: {anchor}")
need("NO MEASURED ${mode.name} BITRATE" in reliability12,
     "unknown bitrate is no longer distinguished from storage measurement")
need("THERMAL_STATUS_SEVERE" in recording_safety and "warnings += \"THERMAL" in recording_safety,
     "measured critical thermal threshold changed")
need("UNKNOWN is never a refusal" in reliability12,
     "unknown preflight policy is no longer explicit")
for anchor in (
    "BATTERY MEASURED $battery%",
    "STORAGE MEASURED FOR ${availableMinutes}MIN",
):
    need(anchor in recording_safety, f"operator warning override policy missing: {anchor}")
for activity_name in (
    "DevelopUgandaCameraActivity.kt",
    "DevelopUgandaLiveActivity.kt",
    "DevelopUgandaRtmpsLiveActivity.kt",
):
    activity_source = read(activity_name)
    need("PREFLIGHT WARNING PROCEEDED" in activity_source,
         f"recorded advisory warning missing: {activity_name}")

dialog_styler = read("DevelopUgandaDialogStyler.kt")
need("chromeAccent" not in dialog_styler and "forPage(it).accent" in dialog_styler,
     "dialog actions are not routed through mode identity accent")
styles = (ROOT / "app/src/main/res/values/styles.xml").read_text(encoding="utf-8")
need("DUAlertDialogTheme" in styles and "DUDialogAction" in styles,
     "shared dialog accent/type route missing")
for dialog_size in ("16sp", "13sp"):
    need(dialog_size in styles, f"compact dialog type missing: {dialog_size}")
dialog_surface = (ROOT / "app/src/main/res/drawable/du_dialog_surface.xml").read_text(encoding="utf-8")
dialog_action = (ROOT / "app/src/main/res/drawable/du_dialog_action.xml").read_text(encoding="utf-8")
dialog_action_text = (ROOT / "app/src/main/res/color/du_dialog_action_text.xml").read_text(encoding="utf-8")
need('@drawable/du_dialog_surface' in styles and 'android:windowElevation">0dp' in styles,
     "flat instrument dialog surface is not the application default")
need('@drawable/du_dialog_action' in styles and 'android:textAllCaps">false' in styles,
     "fallback dialog actions bypass compact outlined chrome")
for resource, label in (
    (dialog_surface, "dialog surface"),
    (dialog_action, "dialog action"),
):
    need('android:radius="@dimen/du_radius"' in resource and 'android:width="1dp"' in resource,
         f"{label} left the shared rounded thin-rule system")
need('@color/du_content_dim' in dialog_action_text and '@color/du_content' in dialog_action_text,
     "dialog action state colours are missing")
for anchor in (
    "DevelopUgandaBroadcastPresentation.styleDialogAction(",
    "window.decorView.elevation = 0f",
    "val shell=GradientDrawable().apply",
    "StudioHardware.Part.PANEL",
    "window.setBackgroundDrawable(finish)",
):
    need(anchor in dialog_styler, f"styled dialog detail contract missing: {anchor}")

# Multi-clip assembly must stay inside the existing one-pass Media3 BRAND
# exporter. Only CONFIRMED timed captions may enter and CLEAN inputs are never
# opened for writing.
brand_identity = read("DevelopUgandaBrandIdentity.kt")
for anchor in (
    "lowerThirdStyles",
    "DevelopUgandaTimedBrandTextOverlay",
    "CONTACT • develop.uganda",
    "includeEndCard",
    "identity?.burnLabel",
):
    need(anchor in brand_identity, f"shared five-mode BRAND identity missing: {anchor}")
for anchor in (
    "fun assembleBrand(",
    "EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)",
    "DevelopUgandaBrandIdentity.overlays(",
    "DevelopUgandaTranscriptArchive.confirmedForMedia(",
    "DevelopUgandaTranscriptArchive.retimeForAssembly(",
    "expected.videoSamples != brand.videoSamples",
    "Timeline origin differs",
    "Frame timestamp sequence differs",
    "CLEAN SOURCES PRESERVED",
):
    need(anchor in exporter, f"assembly/CLEAN contract missing: {anchor}")
editor = read("DevelopUgandaEditorActivity.kt")
for anchor in (
    "OpenMultipleDocuments",
    "ASSEMBLE BRAND",
    "DevelopUgandaTakeMarks.forClip",
    "moveAssemblyClip",
    "trimStartMs",
    "trimEndMs",
):
    need(anchor in editor, f"ordered mark-aware editor assembly missing: {anchor}")
for anchor in ("confirmedForMedia", "retimeForAssembly", "DRAFT_REVIEW_REQUIRED", "CONFIRMED_UNTIMED"):
    need(anchor in captions, f"joined caption review contract missing: {anchor}")

# Compact instrument typography and flat chrome. The 40sp token is selected
# only by the explicit record-tally tag or the tapped-number sheet request.
for anchor in (
    'view.tag == "du_record_tally" -> 40f',
    'view.tag == "du_hero_value" -> 22f',
    'view is Button -> 13f',
    'view.tag == "du_page_title" -> 21f',
    'view.tag == "du_section_label" -> 14f',
    'view.tag == "du_telemetry_value"',
    'TypefaceSpan("monospace")',
    "view.elevation = 0f",
    "setShadowLayer(0f",
    "fun flattenChrome(root: View)",
    "view.translationZ = 0f",
):
    need(anchor in presentation, f"instrument presentation mapping missing: {anchor}")
theme_values = (ROOT / "app/src/main/res/values/develop_uganda_theme.xml").read_text(encoding="utf-8")
need('<dimen name="du_radius">18dp</dimen>' in theme_values,
     "shared soft corner radius changed")
need('Develop Uganda' in read("DevelopUgandaGeneralHubActivity.kt"),
     "single-line compact hub title missing")
for anchor in (
    "fun applyInstrumentPage(root: View)",
    "root.setBackgroundColor(DevelopUgandaFivemods8Theme.surface)",
    "Clear-LUT-style chrome shared by every ordinary-page action",
    "fun refreshDynamicText(view: TextView)",
    "fun styleDialogAction(view: TextView, accent: Int, primary: Boolean)",
    'view.tag == "du_state_value"',
    "StateListDrawable()",
    "view.minimumHeight = 0",
    "StudioCardStyle.interactiveSurface(view, fill, accent, latched",
    "DevelopUgandaButtonWeight.DESTRUCTIVE -> DevelopUgandaFivemods8Theme.record",
):
    need(anchor in presentation, f"shared ordinary-page instrument chrome missing: {anchor}")
card_style = read("StudioCardStyle.kt")
card_appearance = read("StudioCardAppearance.kt")
need("style.applyTo(this)" in card_style and 'PATTERN("Line pattern", listOf("Solid"' in card_appearance and
     'WIDTH("Line thickness", listOf("1 dp"' in card_appearance and
     "color(Part.COLOR) ?: DevelopUgandaFivemods8Theme.outline" in card_appearance,
     "the default card must inherit the thin continuous home outline")
need("DevelopUgandaBroadcastPresentation.applyInstrumentPage(content)" in theme12,
     "ordinary activities do not receive the shared instrument pass")
for anchor in (
    'tag = "du_instrument_home_shell"',
    'tag = "du_instrument_status_footer"',
    'tag = "f12_home_status_footer"',
    "Fixed instrument footer. It reserves its own row and never covers home content.",
):
    need(anchor in field_ui12, f"non-floating hub footer contract missing: {anchor}")

# General Improve 4 restores the two requested routes while keeping one owner
# for guides and one primary transport control. CameraX/RootEncoder are outside
# this presentation-only contract.
grade_panel = read("DevelopUgandaLiveGradePanel.kt")
field_panel = read("DevelopUgandaFieldIntelligencePanel.kt")
operator_experience = read("DevelopUgandaOperatorExperience.kt")
quality_pro = read("DevelopUgandaV242QualityMatchPro.kt")
cinema_control = read("DevelopUgandaV244CinemaControl.kt")
need('visibility = View.VISIBLE' in grade_panel[grade_panel.index('private fun buildChip()'):grade_panel.index('private fun buildCard()')] and
     '"LUT • ${selection.strength}%' in grade_panel and
     'DevelopUgandaFivemods8Theme.transparent' in grade_panel,
     "compact LUT route was not restored")
need('tag = "gi4_retired_field_safe_frame"' in field_panel and
     'visibility = View.GONE' in field_panel[field_panel.index('tag = "gi4_retired_field_safe_frame"'):][:500],
     "legacy format safe-frame can stack over the primary guides")
need('tag = "gi3_ready_chip"' in operator_experience and
     'root.findViewWithTag<View>(GRADE_CHIP_TAG)?.visibility = View.VISIBLE' in operator_experience,
     "operator auto-hide can permanently remove the restored LUT route")
need('if (readyChip.visibility != View.VISIBLE || !hudVisible) return' in operator_experience,
     "hidden restore chip can still auto-hide the camera HUD")

# V286.55: the camera must attach a real first frame before expensive UI
# construction, observe CameraX's stream state, and expose a bounded recovery
# state instead of Android's uniform window background.
styles = (ROOT / "app/src/main/res/values/styles.xml").read_text(encoding="utf-8")
need('<item name="android:windowBackground">@color/du_surface</item>' in styles,
     "camera can expose the default grey Android window background")
need('<item name="android:colorBackground">@color/du_surface</item>' in styles,
     "Android starting surface can fall back to the default grey background")
need(camera.index("installCameraLaunchShell()") < camera.index("loadReporterIdentity()"),
     "camera launch shell is attached after expensive startup work")
for anchor in (
    'tag = "gi5_camera_launch_shell"',
    'tag = "gi5_camera_startup_state"',
    "ViewTreeObserver.OnPreDrawListener",
    "safelyCompleteCameraStartup()",
    '"CAMERA DID NOT OPEN\\n$area',
    'text = "RETRY CAMERA"',
    "previewView.previewStreamState.observe(this)",
    "PreviewView.StreamState.STREAMING",
    "CAMERA_PREVIEW_RECOVERY_MAX_ATTEMPTS = 2",
    '"CAMERA UNAVAILABLE • TAP TO RETRY"',
    '"CAMERA PERMISSION REQUIRED • TAP TO RETRY"',
    "recording != null",
):
    need(anchor in camera, f"blank-camera recovery contract missing: {anchor}")
need(camera.index("installCameraLaunchShell()") < camera.index("initialiseCameraPlatform()"),
     "device services can block before the app owns the first camera frame")
need('tag = "gi5_camera_settings"' in camera,
     "minimal camera Settings route missing")
for anchor in (
    "modeRow.visibility = View.GONE",
    "reportToolsRow.visibility = View.GONE",
    "zoomRow.visibility = View.GONE",
    "exposureRow.visibility = View.GONE",
    '"CAMERA CONTROLS"',
    'tag = "gi4_professional_record_tally"',
):
    need(anchor in camera, f"clean camera control surface missing: {anchor}")
need("Responsive reflow is forbidden from making them visible" in camera,
     "camera clean-surface ownership is not explicit")
need("retired floating controls after startup, rotation or Fold posture" in adaptive,
     "adaptive reflow can revive retired camera controls")
for forbidden in (
    "mode?.visibility = View.VISIBLE",
    "tools?.visibility = View.VISIBLE",
    "advanced?.visibility = View.VISIBLE",
    "zoom?.visibility = View.VISIBLE",
    "exposure?.visibility = View.VISIBLE",
):
    need(forbidden not in adaptive, f"adaptive camera control returned: {forbidden}")
need("fun unifyButtons(root: View" in presentation and
     "private fun styleButtonChromeOnly(" in presentation and
     "DevelopUgandaBroadcastPresentation.unifyButtons(" in read("DevelopUgandaFivemods8Theme.kt"),
     "workflow-page button chrome is not shared app-wide")
for anchor in (
    "cameraProviderRequestInFlight",
    "cameraOwnershipGeneration",
    "cameraBindInProgress",
    "releaseAfterRecordingFinalizes",
    "private fun releaseIdleCameraOwnership(",
    "private fun bindCameraSession()",
    '"CAMERA RELEASED • TAP TO RETRY"',
    "override fun onStop()",
):
    need(anchor in camera, f"camera ownership containment missing: {anchor}")
need(camera.index("!cameraActivityResumed") < camera.index("private fun bindCameraSession()"),
     "CameraX bind is not lifecycle guarded")
need(camera.count("releaseIdleCameraOwnership(clearProvider = true)") >= 5,
     "camera ownership is not released across failure/background/destroy paths")
need('getBoolean("advanced_hud", false)' in camera and
     camera.index("attachAdvancedCameraHudIfEnabled()") < camera.index("private fun attachAdvancedCameraHudIfEnabled()"),
     "optional camera overlays are not gated off the default startup path")
need(quality_pro.count('root.findViewWithTag<View>(LUT_TAG)?.visibility = View.VISIBLE') == 1 and
     quality_pro.count('root.findViewWithTag<View>(ASPECT_TAG)?.visibility = View.GONE') == 1,
     "PRO refresh does not preserve the single LUT/format ownership rule")
need('settingsTab = proButton("Q Main\\nControls")' in quality_pro and
     'tag = "v287_main_q_button"' in quality_pro,
     "explicit camera Settings route missing")
for anchor in (
    '"MAIN CAMERA • QUICK CONTROL"',
    'tag = "v288_main_camera_console"',
    'tag = "v287_hybrid_quick_control"',
    '"Focus / Subject"',
    '"Exposure Triangle"',
    '"Recording Format"',
    '"Picture Look"',
    '"Monitor Assist"',
    '"Memory Recall M1 / M2 / M3"',
    '"Active Lens / Sensor Truth"',
    '"Phone Capability Truth"',
    'activity.v288OperatorConsole()',
    'activity.v288ActiveLensSummary()',
    'activity.v287CameraCapabilitySummary()',
):
    need(anchor in quality_pro, f"V287.10 MAIN Q control missing: {anchor}")
for anchor in (
    'if (cameraExperienceId == "V210_ALL_PRO")',
    '"MAIN CAMERA Q CONTROL"',
    'internal fun v287CameraCapabilitySummary()',
    '"SUBJECT RECOGNITION • HUMAN FACE ONLY',
    '"PRE-RECORD UNAVAILABLE: CAMERAX EXPOSES NO BUFFER API"',
    'internal fun v287SetFocusMode(',
    'internal fun v287SetAssistMode(',
    'internal fun v288OperatorConsole()',
    'internal fun v288ActiveLensSummary()',
    'CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS',
    'CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES',
    'CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE',
    'MEASUREMENT UNAVAILABLE • NO SONY/CANON LENS CLAIM',
    '"preset_c" to "M3"',
):
    need(anchor in camera, f"V287.10 measured camera control missing: {anchor}")
need('tag = "v244_cinema_status_strip"' in cinema_control and
     'strip.visibility = View.VISIBLE' not in cinema_control,
     "duplicate cinema status strip can return")
action_slice = camera[camera.index('actionRow = row().apply'):camera.index('modeConsole.transport(bottomDeck,actionRow,dp(94))')]
need(action_slice.count('actionRow.addView(') == 1 and
     'actionRow.addView(\n            lensButton' not in action_slice and
     'actionRow.addView(\n            torchButton' not in action_slice,
     "Lens or Light returned beside the sole Record transport")
for anchor in (
    'private class ProfessionalRecordButton(',
    'tag = "gi4_professional_record_tally"',
    'private fun handleRecordControlTap()',
    'recordButton.setOnClickListener',
    'now - lastRecordControlTapMs < 700L',
    'tag = "gi4_primary_guides"',
    '"develop_uganda_general_improve_4"',
    '"minimal_viewfinder_migrated"',
    '.putBoolean("record_ready_pulse", false)',
    '.putBoolean("frame_guides", false)',
    '.putBoolean("movement_coach", false)',
):
    need(anchor in camera, f"professional camera regression gate missing: {anchor}")
motion_control = read("DevelopUgandaV273MotionShotControl.kt")
need('bool(activity, "horizon_assist", false)' in motion_control and
     'bool(activity, "movement_coach", false)' in motion_control,
     "motion/horizon lines defaulted back on")
broadcast_chrome = read("DevelopUgandaBroadcastCameraChrome.kt")
need('tag = "gi4_optional_broadcast_guides"' in broadcast_chrome and
     'prefs.getBoolean("guides", false)' in broadcast_chrome,
     "broadcast safe guides are no longer explicit/optional")
for anchor in (
    'tag = "gi3_motion_warning"',
    'tag = "gi3_light_warning"',
    'tag = "gi3_audio_warning"',
    'tag = "gi3_thermal_warning"',
    'if (label == "SHAKE") View.VISIBLE else View.GONE',
    'audioGuardView.visibility = View.GONE',
    'thermalGuardView.visibility = View.GONE',
    'tag = "gi6_optional_camera_director"',
    'minimal_viewfinder_migrated_v3',
):
    need(anchor in camera, f"minimal camera ownership contract missing: {anchor}")
need("lightWarningStabilizeMs = 2_000L" in camera and
     "lightWarningVisibleMs = 2_200L" in camera and
     "ambientLightRecommendation() != recommendation" in camera and
     "if (lastLightWarningRecommendation == null)" in camera and
     "lastLightWarningRecommendation = recommendation" in camera,
     "light warning can permanently cover preview instead of behaving transiently")

# Stage 8 gives physical controls their own bevels. Keep the viewfinder image,
# text, media processing and exports free of these decorative shaders.
instrument_source = "\n".join(
    path.read_text(encoding="utf-8") for path in PACKAGE.rglob("*.kt")
)
# A user-selected offset on workspace labels is kept out of both camera finders.
need(read("PhotoControls.kt").count("setShadowLayer(")==1 and
     "CameraPreviewStyle.cameraContext(v.context))return" in read("PhotoControls.kt") and
     'legend(s)!="Plain"' in read("PhotoControls.kt"), "optional workspace relief must exclude camera previews")
need(instrument_source.count("setShadowLayer(") == 4 and
     "paint.setShadowLayer" not in read("CameraPreviewStyle.kt") and
     instrument_source.count("setShadowLayer(0f") == 3,
     "Camera labels must remain free of shadows")
need("CameraPreviewStyle.accent(context)" in navigator and "destination.chromeAccentColor" not in navigator
     and "ControlOutline.DARK" in navigator and "ControlOutline.LIGHT" not in navigator
     and "setShadowLayer" not in navigator and "BlurMaskFilter" not in navigator,
     "Use the Island colour for all camera icons with no light underlay")
need('tagName = "camera_tab_"' in navigator and '"camera_open_workflow"' in navigator and
     "canOpenWorkflow()" in navigator and "DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW" in navigator,
     "The camera strip needs a protected Workflow destination")
entry = read("DevelopUgandaGeneralHubActivity.kt")
need(entry.index("intent.hasCategory(Intent.CATEGORY_LAUNCHER)") < entry.index("startActivity(camera)") <
     entry.index("setContentView(present(buildHome()))") and
     "Intent(this, DevelopUgandaAllProCameraActivity::class.java)" in entry,
     "Launch directly into the main camera before building Workflow")
need("markers[" not in read("WorkflowPageNavigation.kt") and
     'ring(mark)' in presentation and 'ring(line)' in presentation,
     "Page navigation must use a single ring with no marker below it")
signal_phase=(ROOT / "app/src/main/res/layout/du_signal_phase.xml").read_text(encoding="utf-8")
need('<android.widget.ImageView android:id="@+id/widget21_lamps"' in signal_phase,
     "Android widget lamps require a framework ImageView even in an AppCompat host")
hardware_shaders = {
    # Widget surfaces and the colour editor only. No camera pipeline changes.
    "Face126.kt": {"LinearGradient": 2, "RadialGradient": 1},  # Home screen bitmap only.
    "WorldFace125.kt": {"RadialGradient": 1},  # Offline widget globe only.
    "InterviewDirector116.kt": {"LinearGradient": 1},  # Cached Interview gauge face.
    "Studio112.kt": {"LinearGradient": 1, "RadialGradient": 1},
    "Frame113.kt": {"SweepGradient": 1},  # One cached launcher bevel per design and size.
    "Scope115.kt": {"SweepGradient": 1},  # Static course sector in launcher radar only.
    "Studio112Activity.kt": {"LinearGradient": 2},
    # Two cached axes for the interactive hue and saturation picker.
    "Personal111.kt": {"LinearGradient": 1},
    "Dials111.kt": {"RadialGradient": 4, "LinearGradient": 1},  # Cached DU VPN widget power key and panel.
    "IconDock973.kt": {"LinearGradient": 4, "RadialGradient": 1},
    "IconStudio973.kt": {"RadialGradient": 1, "SweepGradient": 1},
    "Pad983.kt": {"RadialGradient": 1, "SweepGradient": 1, "LinearGradient": 2},
    "Spectrum18.kt": {"LinearGradient": 2},
    "Edge60.kt": {"LinearGradient": 2},
    # Ceramic reflections are restricted to these cached UI shaders.
    "Instruments30.kt": {"LinearGradient": 2, "RadialGradient": 3, "SweepGradient": 1},
    "ConsoleStyle.kt": {"LinearGradient": 1, "SweepGradient": 1},
    "StudioHardware.kt": {"LinearGradient": 3, "RadialGradient": 1},
    "Field58.kt": {"RadialGradient": 3, "SweepGradient": 1},
    "ShutterHead.kt": {"LinearGradient": 3, "RadialGradient": 3, "SweepGradient": 1},
    "StudioOptics.kt": {"SweepGradient": 1, "RadialGradient": 2},
    "StudioTracks.kt": {"LinearGradient": 1},
    "PictureDial23.kt": {"LinearGradient": 1, "RadialGradient": 1, "SweepGradient": 1},
    "WidgetTools21.kt": {"RadialGradient": 1},
    "Deck104.kt": {"LinearGradient": 1},  # Home screen bitmap only.
    "TileArt106.kt": {"LinearGradient": 1},  # Home screen bitmap only.
    "Alien105.kt": {"LinearGradient": 2, "RadialGradient": 1},  # Widget glass only.
}
for src in PACKAGE.rglob("*.kt"):
    body = src.read_text(encoding="utf-8")
    for effect in ("LinearGradient", "RadialGradient", "SweepGradient"):
        allowed = hardware_shaders.get(src.relative_to(PACKAGE).as_posix(), {}).get(effect, 0)
        need(body.count(effect) == allowed, f"unexpected {effect} use in {src.name}")
# Custom glow is limited to dock icons and the launcher widget designer. Keep the original instrument check everywhere else.
for path in PACKAGE.rglob("*.kt"):
    if path.name not in {"IconDock973.kt","IconLook973.kt","IconStudio973.kt","Deck104.kt","WidgetStudio104Activity.kt","Rings104.kt","Signal104.kt","TileArt106.kt"}:
        need("glow" not in path.read_text(encoding="utf-8").lower(), f"unexpected glow outside dock in {path.name}")
need(re.search(r"\belevation\s*=\s*(?:dp\(|if\s*\(|[1-9]\d*(?:\.\d+)?f)", instrument_source) is None,
     "positive view elevation returned")
need("<gradient" not in "\n".join(
    path.read_text(encoding="utf-8") for path in (ROOT / "app/src/main/res").rglob("*.xml")
).lower(), "XML gradient returned")
need("DevelopUgandaBroadcastPresentation.flattenChrome(content)" in theme12,
     "flat chrome is not applied to camera activities")

# The named delivery workflow contains no embedded patch/overlay and the real
# device suite is a hard gate after explicit KVM enablement.
workflow_path = ROOT / ".github/workflows/00-UPLOAD-THIS-FIVEMODS-12-FAST-APK.yml"
need(workflow_path.is_file(), "named FIVEMODS 12.1 workflow missing")
workflow = workflow_path.read_text(encoding="utf-8")
for anchor in (
    "actions/checkout@v6",
    "actions/setup-java@v5",
    "gradle/actions/setup-gradle@v5",
    "reactivecircus/android-emulator-runner@v2",
    "sudo udevadm trigger --name-match=kvm",
    ":app:connectedDebugAndroidTest",
    "timeout-minutes: 60",
    "timeout 25m gradle --no-daemon :app:connectedDebugAndroidTest --stacktrace",
    "00-1-FIVEMODS12-RUN4-SOURCE.zip",
    "Run all 40 bounded device tests",
    "00-DOWNLOAD-DU28930-HEAD-ALIGN-AF-APK-",
):
    need(anchor in workflow, f"gated ordinary-source workflow missing: {anchor}")
need("continue-on-error" not in workflow,
     "instrumented device suite is allowed to fail without failing the build")
need("base64" not in workflow.lower() and "F12_OVERLAY" not in workflow,
     "embedded source overlay returned to the named workflow")
need("SOURCE_ZIP_SHA256_REPLACED_DURING_PACKAGING" not in workflow,
     "source_hash was not updated for the packaged ordinary source")

for filename, markers in {
    "MonitorWidget58.kt": ["AppWidgetProvider()", "onAppWidgetOptionsChanged", "PendingIntent.FLAG_IMMUTABLE", "Panel58.update", "SizeF(300f,274f)", "RemoteViews(mapOf", "getAppWidgetInfo(it)?.provider"],
    "FieldMonitor58Activity.kt": ["ProductionPath56.extra", "VideoReport.show", "TakeFiles56.show", "Panel58.pin", "ProductionRunSheet.show", "Use shared", "fm58_preview"],
    "ProductionPath56.kt": ["Field58.show(a", "Dynamic Islands"],
    "WidgetDeck.kt": ["Panel58.refresh(app)"],
    "ShootingDial.kt": ["monitor58", "power58", "next==0", "isRolling"],
    "IslandControls57.kt": ["Field Monitor", "openModes", "isRolling"]
}.items():
    for token in markers:
        need(token in read(filename), filename+" missing Camera 58 feature "+token)
picture_workflow = (ROOT / ".github/workflows/du-camera40.yml").read_text()
for marker in ("codex/du-camera93-glass", '["tool06","gridphone","gridfold","entry","stage56","touchphone","touchfold","modes57","record57","monitorphone","monitorfold"]', '["tool06","stop","gaps","interview","front","landscape","resume","noface","detail","skins","entry","gridphone","gridfold","stage56"]', "bash ci/check-${{ matrix.check }}.sh", "apksigner", "299.71-main103.1", ":app:assembleDebugAndroidTest"):
    need(marker in picture_workflow, "Missing picture workflow element " + marker)
for filename, marker in (("Picture31.kt", "fun resolveFile"), ("Scope31.kt", "val trace="),
                         ("LiveIsland.kt", "PictureDesk31("), ("DetailEffect28.kt", "amber31"),
                         ("VideoRecorder.kt", "Picture31.snapshot"), ("ClarityExport.kt", "Scene31.resolveFile"),
                         ("DevelopUgandaFivemods9DualOutputExporter.kt","Scene31.resolveFile")):
    need(marker in (ROOT / "app/src/main/java/com/sentongoharuna/pulse" / filename).read_text(), "Picture path broken in " + filename)
recovery_workflow_path = ROOT / ".github/workflows/00-DU28700-HYBRID-PRO-CAMERA-APK.yml"
need(recovery_workflow_path.is_file(), "push-triggered hybrid-pro-camera workflow missing")
recovery_workflow = recovery_workflow_path.read_text(encoding="utf-8")
need('if(large93)" of 12" else " of 8"' in read("MeetingStage79.kt") and
     'e.optBoolean("large93") && e.optBoolean("audio93"))12 else 8' in read("GroupMesh79.kt"),
     "Standard and voice-only meeting limits must match the displayed capacity")
need('applicationIdSuffix = ".camera90"'  in gradle and
     'DU Camera 106.9' in gradle and '-PduFieldStudio19=true' in recovery_workflow,
     "Camera 90 must install beside Camera 31")
for anchor in (
    "      - 'codex/du29873-regression'",
    'versionCode = 29873',
    'versionName = "298.73-studio"',
    "Run all 190 bounded API 35 device tests",
    "reactivecircus/android-emulator-runner@v2",
    ":app:connectedDebugAndroidTest",
    "00-DOWNLOAD-DU29873-CAMERA-ENGINE-APK-",
):
    need(anchor in recovery_workflow, f"main adjustments workflow missing: {anchor}")

# V286.60: the responsive layer may resize the remaining LIVE record control,
# but no device shape may re-enable legacy rows, duplicate preview graphics or
# the old CLEAN/MARK/LOCK/MORE rail.
for anchor in (
    "V286.60 has one default LIVE transport owner: Record",
    'view<View>("fivemods_8_icon_strip")?.setBackgroundColor(Color.TRANSPARENT)',
    'tag = "gi6_retired_live_director"',
    'setDirectorEnabled(false)',
    'minimal_live_viewfinder_migrated',
    '.putBoolean("graphics", false)',
    'EXTRA_OPEN_SETTINGS',
):
    need(anchor in (adaptive + "\n" + live), f"V286.60 LIVE cleanup contract missing: {anchor}")
for forbidden in (
    "row1?.visibility = View.VISIBLE",
    "row2?.visibility = View.VISIBLE",
    "row3?.visibility = View.VISIBLE",
    "row4?.visibility = View.VISIBLE",
    "row5?.visibility = View.VISIBLE",
):
    need(forbidden not in adaptive, f"responsive LIVE clutter can return: {forbidden}")

# SAFE HOME regression gate: every printf-style call has an explicit fixed
# locale. There are no translated string resources containing raw percent
# format text in this project.
all_kotlin = "\n".join(path.read_text(encoding="utf-8") for path in PACKAGE.glob("*.kt"))
literal_format = re.compile(r'"(?:\\.|[^"\\])*"\.format\(\s*([^,\n)]+)', re.MULTILINE)
string_format = re.compile(r'String\.format\(\s*([^,\n)]+)', re.MULTILINE)
for match in list(literal_format.finditer(all_kotlin)) + list(string_format.finditer(all_kotlin)):
    need("Locale." in match.group(1),
         f"printf-style formatting lacks fixed Locale near: {match.group(0)[:80]}")
for values_file in (ROOT / "app/src/main/res/values").glob("*.xml"):
    xml = values_file.read_text(encoding="utf-8")
    for value in re.findall(r'<string\b[^>]*>(.*?)</string>', xml, flags=re.DOTALL):
        need(re.search(r'%(?!%|(?:\d+\$)?[-#+ 0,(<]*\d*(?:\.\d+)?[a-zA-Z])', value) is None,
             f"raw percent in translated text: {values_file.name}")

# These are the 17 restored feature modules whose loadability is also checked
# by the instrumented suite. The source gate protects their ordinary files.
feature_files = (
    "DevelopUgandaV255ProMonitorView.kt",
    "DevelopUgandaV262RemoteDirector.kt",
    "DevelopUgandaV263MultiCamDirector.kt",
    "DevelopUgandaV264LiveCutDirector.kt",
    "DevelopUgandaV265ProxySyncReview.kt",
    "DevelopUgandaV269SmartStoryDesk.kt",
    "DevelopUgandaV270Guidance.kt",
    "DevelopUgandaV271LiveCoach.kt",
    "DevelopUgandaV272FieldSoundContinuity.kt",
    "DevelopUgandaV273MotionShotControl.kt",
    "DevelopUgandaV274MediaVault.kt",
    "DevelopUgandaV275ControlSurface.kt",
    "DevelopUgandaV276RecordingSafety.kt",
    "DevelopUgandaV277LightingExposure.kt",
    "DevelopUgandaV278LiveWorkflow.kt",
    "DevelopUgandaV279ActiveShooting.kt",
    "DevelopUgandaV280SmartDirector.kt",
)
for name in feature_files:
    read(name)

runtime_guard = read("DevelopUgandaV28012RuntimeGuard.kt")
need("MAX_UI_FAULTS = 20" in runtime_guard, "fault ring capacity changed")
need("takeLast(MAX_UI_FAULTS - 1) + fault" in runtime_guard,
     "fault collection is no longer capped")

hub = read("DevelopUgandaGeneralHubActivity.kt")
need("STATUS • UNKNOWN • READ FAILED" in hub,
     "failed route read can no longer be distinguished")
safe_ui = selected(
    hub,
    "    private inline fun v28012SafeUi(area: String, block: () -> Unit) {",
    "\n    private fun faultAreaKey(area: String): String",
    "runtime fault marker guard",
)
need("visibility = View.GONE" not in safe_ui,
     "a successful refresh can silently hide a recorded runtime fault")
need("faultAnchor(key) ?: v28012RibbonView ?: cards.firstOrNull()?.shell" in hub,
     "orphaned panel faults can be recorded without a visible hub owner")
flow = selected(
    hub,
    "    private fun buildFlowTrack(): View {",
    "\n    private fun panelBlock(): LinearLayout",
    "mode stage track",
)
need("DevelopUgandaModeProfiles.selected(this)" in flow and ".stages.forEachIndexed" in flow,
     "flow track is no longer driven by the selected mode stages")
need("postDelayed(" not in flow and "LinearInterpolator" not in flow,
     "flow track regained a decorative timer")
console = read("DevelopUgandaV28012ProWorkflowConsole.kt")
need("SnapshotUnavailableException" in console,
     "failed snapshot no longer reports explicit unavailability")
need("readiness = 70" not in console, "synthetic readiness returned")

newsroom = read("DevelopUgandaNewsroomActivity.kt")
need("UNKNOWN MODE" in newsroom or "UNKNOWN" in newsroom,
     "unknown clip state missing")
need("else -> \"REPORT\"" not in newsroom, "clip classifier guesses REPORT")

delivery = read("DevelopUgandaDeliveryQueue.kt")
for anchor in (
    "setPersisted(true)",
    "Content-Range",
    "X-Content-SHA256",
    "CLEAN MASTER NEEDS EXPLICIT UPLOAD CONSENT",
    "DevelopUgandaV276RecordingSafety.isCaptureActive",
    "WIFI_ONLY",
):
    need(anchor in delivery, f"delivery queue contract missing: {anchor}")

rtmps = read("DevelopUgandaRtmpsLiveActivity.kt")
for anchor in (
    "AndroidKeyStore",
    "migrateLegacyPlaintextKey",
    ".remove(\"key\")",
    "setLogs(false)",
    "QueueAwareBitrateAdapter",
    "LOCAL CLEAN BACKUP NOT READY • LIVE REFUSED",
    "startLocalSegment()",
    "startStream(target)",
    "DevelopUgandaCrashSafeTake.SEGMENT_DURATION_MS",
):
    need(anchor in rtmps, f"RTMPS safety contract missing: {anchor}")
need("rtmp://" not in rtmps, "unencrypted RTMP endpoint accepted")

seal = read("DevelopUgandaSealVerification.kt")
for anchor in (
    "MISSING_SIDECAR",
    "NOT_YET_CHECKED",
    "MessageDigest.getInstance(\"SHA-256\")",
    "exportManifest",
):
    need(anchor in seal, f"seal verification contract missing: {anchor}")
need("?: DevelopUgandaSealState.MISSING_SIDECAR" in seal,
     "unknown seal state can default to verified")

crash_safe = read("DevelopUgandaCrashSafeTake.kt")
for anchor in (
    "BOUNDED_SEGMENTED_CAPTURE",
    "PRESERVE_NEVER_OVERWRITE_OR_DELETE",
    "SEGMENT_DURATION_MS = 15_000L",
    "DevelopUgandaFivemods7Mp4FastStart.ensure",
):
    need(anchor in crash_safe, f"crash-safe capture contract missing: {anchor}")

sound = read("DevelopUgandaV272FieldSoundContinuity.kt")
for anchor in (
    "SAFETY_ATTENUATION = 0.25118864f",
    "tanh(scaled * 1.8)", "normalized * SAFETY_ATTENUATION",
    "createWiredMonitor",
    "WIND/HANDLING HIGH",
):
    need(anchor in sound, f"field sound safety contract missing: {anchor}")

# Parts 9–10: screen-truth overlays, measured state, and camera craft.
parts_9_10 = read("DevelopUgandaParts9And10.kt")
for anchor in (
    "class DevelopUgandaResultStateView",
    "INDETERMINATE",
    "class DevelopUgandaArtificialHorizonView",
    "class DevelopUgandaFilmstripView",
    "MediaMetadataRetriever.OPTION_CLOSEST_SYNC",
    "DevelopUgandaMeasuredBand.NORMAL",
    "DevelopUgandaMeasuredBand.DEGRADED",
    "DevelopUgandaMeasuredBand.CRITICAL",
):
    need(anchor in parts_9_10, f"Parts 9–10 shared component missing: {anchor}")
for forbidden in ("LinearGradient", "RadialGradient", "SweepGradient", "setShadowLayer"):
    need(forbidden not in parts_9_10, f"forbidden result/overlay styling returned: {forbidden}")
need("completed != null && total != null && total > 0L" in parts_9_10,
     "result ring can claim progress without a measured numerator and denominator")
need("progress = measuredProgress?.toFloat()?.coerceIn(0f, 1f)" in parts_9_10,
     "result ring no longer derives progress solely from supplied measurements")

director = read("DevelopUgandaDirectorOverlayView.kt")
detection_draw = selected(
    director,
    "        if (peopleMode && detectionBoxesEnabled) {",
    "\n        val panelLeft =",
    "detection overlay drawing",
)
for anchor in (
    "box.measuredAreaRatio < 0.18f",
    "box.measuredAreaRatio <= 0.30f",
    '"ID %s • %s • CROP %.1f%%"',
    "interpolatedRect(box, now)",
    "detectionBoxes = emptyList()",
    "drawDetectionLegend(canvas, w, safeTop)",
):
    need(anchor in detection_draw, f"detection overlay contract missing: {anchor}")
need("drawRoundRect" not in detection_draw and "surfaceScrim" not in detection_draw,
     "detection boxes gained a backing plate or preview scrim")
need("style = Paint.Style.STROKE" in director,
     "detection outline is no longer a stroke")
need("trackingId" in director and "clearDetectionBoxes()" in director,
     "tracked IDs or lost-subject clearing missing")
need("DevelopUgandaFivemods8Theme.motionInterpolator(context)" in director,
     "detection boxes no longer use the motion easing token")
need("This view never participates in CameraX OverlayEffect" in director,
     "detection screen-only contract is no longer explicit")

for anchor in (
    'File(projectDirectory(context, project), "reference.jpg")',
    'put("origin", "EXTRACTED FROM TAKE")',
    'put("source_date_utc", sourceDateUtc)',
    'put("ghost_schema", "develop.uganda.ghost.take-reference.v1")',
    'File(projectDirectory(context, project), "take_references")',
    "MediaMetadataRetriever.OPTION_CLOSEST_SYNC",
    "ghost.alpha = ghostAlpha(activity) / 100f",
    ").coerceIn(5, 50)",
):
    need(anchor in sound, f"project ghost-frame contract missing: {anchor}")
need("activate = false" in camera,
     "completed takes can silently replace the operator-selected ghost")
need("OverlayEffect" not in sound,
     "ghost frame reached a CameraX/encoder overlay path")
need('listOf("5%" to "5", "16%" to "16", "33%" to "33", "50%" to "50")' in
     read("DevelopUgandaV242QualityMatchPro.kt"),
     "ghost opacity no longer spans barely visible through roughly half")

for anchor in (
    "DevelopUgandaV276RecordingSafety.estimatedRecordMinutes(",
    "DevelopUgandaArtificialHorizonView",
    "fun proDials(group: Int)",
    "exporter.onGraphProgress",
):
    need(anchor in camera, f"camera craft contract missing: {anchor}")
need("PHONE NOT LEVEL" not in camera,
     "the replaced text-only tilt warning returned")
need(re.search(r'"NIGHT"\s*->\s*Color\.TRANSPARENT', camera) is not None,
     "night mode can tint the camera preview")
need(re.search(r'"LOW LIGHT"\s*->\s*DevelopUgandaFivemods8Theme\.record', camera) is not None,
     "night chrome no longer shifts to the record/deep-red token")

monitor = read("DevelopUgandaV255ProMonitorView.kt")
for anchor in ("extraScope", "bins[(47-cr)*48+cb]++", "bins[luma/4]++"):
    need(anchor in monitor, f"Measured Main Camera preview scope missing: {anchor}")

editor = read("DevelopUgandaEditorActivity.kt")
for anchor in (
    "DevelopUgandaFilmstripView",
    "DevelopUgandaTakeMarks.forClip",
    "DevelopUgandaTranscriptArchive.confirmedForMedia",
    "frame progress unavailable • CLEAN sources remain untouched",
):
    need(anchor in editor, f"filmstrip/BRAND result contract missing: {anchor}")

for anchor in (
    "setBarHistory",
    "barHistory",
    "GAPS ARE UNMEASURED",
):
    need(anchor in readout, f"reusable measured bar history missing: {anchor}")
for anchor in (
    "report.smoothedBitrate",
    "uplinkThirtySeconds",
    '"STEP ${previous.label}→${next.label}"',
    "30_000L",
    "capacity = 43_200",
    "minimumSampleIntervalMs = 1_000L",
):
    need(anchor in rtmps, f"LIVE uplink history contract missing: {anchor}")

result_consumers = {
    "delivery queue": delivery,
    "seal verification": seal,
    "caption confirmation": read("DevelopUgandaReviewedCaptions.kt"),
    "recovery": read("DevelopUgandaV276RecordingSafety.kt"),
    "BRAND editor": editor,
}
for label, source in result_consumers.items():
    need("DevelopUgandaResultStateView" in source,
         f"shared result component missing from {label}")
need("every byte verified" in delivery and "the connection dropped" in delivery,
     "delivery result copy is no longer specific")

instrumentation = ROOT / "app/src/androidTest/java/com/sentongoharuna/pulse/DevelopUgandaFiveModeInstrumentation.kt"
need(instrumentation.is_file(), "five-mode device gate missing")
instrumentation_text = instrumentation.read_text(encoding="utf-8")
need('putString("audio", "ON")' in instrumentation_text,
     "wrong-typed LIVE audio regression fixture missing")
need("override fun onCreate(arguments: Bundle?)" in instrumentation_text and
     "super.onCreate(arguments)" in instrumentation_text and
     "start()" in instrumentation_text,
     "device gate runner does not start its Instrumentation lifecycle")
need("v246AvailableColorCorrectionModes(info)" in camera and
     "Build.VERSION.SDK_INT >= 36" in camera and
     "v246Api36ColorCorrectionModes" in camera and
     camera.count("CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_MODES") == 1,
     "API 36 color-correction characteristic is not isolated from older phones")
need("QualitySelector.fromOrderedList" in live and
     "FallbackStrategy.lowerQualityOrHigherThan" in live and
     "Quality.SD" in live and
     "DEVICE FALLBACK" in live and
     "liveQualityToken(selectedQuality)" in live,
     "LIVE quality selection can still crash instead of using an honest supported fallback")
for anchor in (
    "modeProfilesAreExactlyFiveInNavigatorOrder",
    "modeDestinationsResolveAndLaunch",
    "mainAndLiveProfileDataStayAbsent",
    "sealStateNeverDefaultsToVerified",
    "draftAndUntimedCaptionsCannotBurn",
    "fivemods12IdentitySetsAreFixedAndDistinct",
    "fivemods12FilenamePrefixesAreStable",
    "fivemods12PreflightAlwaysReportsEightHonestItems",
    "parts9And10SettingsStayModeScoped",
    "ghostReferencesStayProjectScoped",
    "measuredBandsUseOnlyInstrumentTokens",
    "wrongTypedLivePreferenceMigratesAndLiveOpens",
    "measuredStorageIsPositive",
    "moderateThermalAndUnknownStorageAllowRecording",
    "healthWarningsAllowRecording",
    "warningThresholdAllowsRecording",
    "cameraStatusHasOneOwnerAtLargestFontScale",
    'awaitTagged(root, "f12_status_strip", 4_000L)',
    'awaitTagged(root, "fivemods_8_icon_strip", 4_000L)',
    "awaitFontScale(2.0f, 4_000L)",
    "awaitFontScale(previous.toFloatOrNull() ?: 1.0f, 4_000L)",
    "foldableAndPhoneLayoutsAreSelectableAndHonest",
    "awaitCompactTagged",
    "adaptiveWindowClassesAndSharedDisplayControl",
    "sharedAdaptiveObserverAndHudPaneAreLive",
    "foldHudPaneChoiceControlsGeometry",
    "ordinaryPagesShareOneInstrumentChrome",
    "instrumentDetailsStayCompactAndStateHonest",
    "generalImprove3CameraSurfaceStaysMinimal",
    "findTagged(root, tag).none { it.visibility == View.VISIBLE }",
    'findTagged(root, "v237_camera_tools_row").none { it.visibility == View.VISIBLE }',
    "generalImprove4RecordControlsAndGuidesStayProfessional",
    "mainCameraHasMeasuredHybridQuickControl",
    'awaitTagged(root, "v287_main_q_button", 4_000L)',
    'awaitTagged(root, "v287_hybrid_quick_control", 4_000L)',
    'awaitTagged(root, "v288_main_camera_console", 4_000L)',
    'activity.v288ActiveLensSummary()',
    'lens.contains("ACTIVE PHONE LENS")',
    'activity.v260SaveCameraPreset("M3")',
    'activity.v260ApplyCameraPreset("M3")',
    "cameraOwnsTheFirstVisibleFrame",
    "cameraLaunchNeverBecomesBlankAfterLegacyAutoHideWindow",
    "cameraReleasesOnBackgroundAndReopens",
    "TEST_TIMEOUT_SECONDS = 90L",
    "future.get(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)",
    'wm size 1768x2208',
    "DevelopUgandaAdaptivePageLayout.TAG_TWO_PANE",
    '"v237_live_deck"',
    '"v237_camera_deck"',
):
    need(anchor in instrumentation_text, f"device test missing: {anchor}")
test_inventory = selected(
    instrumentation_text,
    "val tests = listOf<Pair<String, () -> Unit>>(",
    "        grantRuntimePermissions()\n",
    "device test inventory",
)
need(
    test_inventory.rfind('"cameraStatusHasOneOwnerAtLargestFontScale"') >
    test_inventory.rfind('"foldHudPaneChoiceControlsGeometry"'),
    "global font-scale device test must remain last",
)

need(test_inventory.count('" to ') == 190, "Studio device-test roster incomplete")
for file, tokens in {
    "MixedLight.kt": ("TONEMAP_MAX_CURVE_POINTS", "effective(v:MixedLook)", "colourFixed", "opticalAvailable"),
    "MixedPanel.kt": ("lens.effective(draft)", "ClarityExport.Task(", "SpotColour.liveFrame", "scope.neutral"),
    "MixedScope.kt": ("bins[y shr 2]", "neutral(u:Float", "ClarityImage.sample"),
    "MixedEffect.kt": ("GlEffect", "lift*4.", "roll*hi*hi"),
    "CameraDeviceProbe.kt": ("physicalCameraIds", "getCameraCharacteristics", "getHighSpeedVideoFpsRangesFor", "isExtensionAvailable", "getCameraExtensionCharacteristics", "REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES"),
    "CameraReportActivity.kt": ("ProbeText.export","Dispatchers.IO","CreateDocument","FLAG_GRANT_READ_URI_PERMISSION"),
    "Footage.kt": ("FinderPlan","setResolutionSelector","masterRate","sampleTime","footage_uhd"),
    "StackingPipeline.kt": ("BitmapRegionDecoder","external fun band","du_photo","TAG_ORIENTATION"),
    "CaptureController.kt": ("capture.takePicture", "FLAG_AF", "StackingPipeline.combine", "DngCreator"),
    "PhotoControls.kt": ("class PhotoDial", "still_engine_", "still_raw"),
    "PhotoLab.kt": ("PhotoPlan","photo_high","photo_focus","photo_clean","BitmapRegionDecoder","PhotoFocus"),
    "NativeBlend.kt": ("allowed(", "fun mix(", "refine(", "TAG_ORIENTATION"),
    "ZoomBurst.kt": ("saveDetail(","NativeBlend.blend","edgeScore"),
    "ShotDesk.kt": ("class ShotPlan", "fun mark(", "fun assign(", "ShotRail", "plan_toggle", "bank.review"),
    "SwitchFinder.kt": ("setHomeFlag", "doAfterTextChanged", "finder_option_", "option.read()"),
    "LookFiles.kt": ("OpenDocument", "CreateDocument", "look.contrast()", "duLook"),
    "ClarityLooks.kt": ("ClarityImage.sample", "transfer(style,original)", "looks_restore"),
    "InterfaceStudio.kt": ("ui_apply", "InterfaceSkin.install", "ui_sample", "undo", "toolsFirst", "skin.contrast()"),
    "InterfaceSkin.kt": ("du_interface_studio","colourFor", "calculateContrast", "stage.", "lens."),
    "ClarityRack.kt": ("ACTION_CANCEL", "ACTION_SET_PROGRESS", "Clarity.key(mode)", "reverseKnobs", "rack_apply"),
    "TactileSwitch.kt": ("SwitchFace", "SwitchDesign", "ACTION_CANCEL", "host.performClick()", "StudioCardStyle.motion"),
    "WidgetStudio.kt": ("switch.face.", "switch.left", "monitor.auto", "monitor.launcher"),
    "FieldWidgets.kt": ("widget_pages", "reading_ahead", "reading_back", "APPWIDGET_ID"),
    "FieldMonitor.kt": ("snapshot(a.applicationContext)", "isTouchExplorationEnabled", "onDetachedFromWindow"),
    "CameraSwitches.kt": ("Clarity.cameraStyle", "FrameCheck.cameraStyle", "ShotMatch.cameraStyle", "CompositionGuides.cameraStyle", "spotColour.", "desk_switch_"),
    "StudioPath.kt": ("bank.openTool", "bank.review", "DevelopUgandaDeliveryQueueActivity", "path_switch_"),
    "CameraToolsMenu.kt": ("StudioToolActions.execute", "showControls"),
    "ClarityEffect.kt": ("noiseGuard","textureGain","diagonals","balance"),
    "ClarityImage.kt": ("noiseGuard","s.texture","s.diagonals","s.balance","s.motionRate"),
}.items():
    source=read(file)
    for needle in tokens:
        need(needle in source, f"Studio integration missing in {file}: {needle}")
EVIDENCE.mkdir(parents=True, exist_ok=True)
report = {
    "result": "PASS",
    "release": "298.73-studio",
    "surface_scrim_protected_block": {"38": 1, "66": 4, "82": 1},
    "surface_scrim_complete_file": {"38": 2, "66": 4, "82": 1},
    "feature_module_count": len(feature_files),
    "clean_master_captioned": False,
    "mode_count": 5,
    "main_live_profile_data": "ABSENT",
    "crash_safe_strategy": "BOUNDED_SEGMENTED_CAPTURE",
    "rtmps_key_storage": "ANDROID_KEYSTORE_AES_GCM",
    "delivery_arrival_proof": "SHA-256",
    "device_gate": instrumentation.name,
    "device_test_count": test_inventory.count('" to '),
    "fivemods12_preflight_checks": 8,
    "fivemods12_preview_restart_limit": 2,
    "parts_9_detection_overlay": "SCREEN_ONLY_MEASURED",
    "parts_9_result_progress": "MEASURED_OR_EXPLICITLY_INDETERMINATE",
    "parts_10_ghost_scope": "PROJECT",
    "parts_10_encoder_overlays": 0,
    "parts_10_uplink_window_ms": 30000,
    "responsive_camera_layouts": ["AUTO", "ORDINARY_PHONE", "FOLDABLE"],
    "fold_auto_minimum_dp": {"width": 600, "height": 480},
    "adaptive_width_classes_dp": [600, 840, 1200, 1600],
    "fold_postures": ["FLAT", "BOOK", "TABLETOP"],
    "fold_hud_panes": ["AUTO", "LEFT", "RIGHT"],
    "window_observer_model": "ONE_COLLECTOR_PER_ACTIVITY_WITH_FAN_OUT",
    "adaptive_state_preservation": ["SCROLL", "FOCUS"],
    "ordinary_page_insets": ["SYSTEM_BARS", "DISPLAY_CUTOUT", "IME"],
    "adaptive_workspaces": ["HUB", "CAMERAS", "RTMPS", "SETTINGS", "RECOVERY", "VAULT", "STORIES", "EDITOR", "DELIVERY", "SEALS", "DIALOGS"],
    "printf_locale_audit": "PASS",
}
(EVIDENCE / "source-contracts.json").write_text(
    json.dumps(report, indent=2) + "\n", encoding="utf-8"
)
need("Field58.face(" not in navigator and "dock.background=Field58" not in read("LiveIsland.kt"),
     "Camera 59 requires an unpainted seven-icon row")
for file, tokens in {
    "Pro59.kt": ["class KeyFace59","State.STOP","State.PHOTO","State.SAVING","pro59"],
    "Workflow59.kt": ["class StageTab59","All tools","Field58.show","Appearance"],
    "DevelopUgandaGeneralHubActivity.kt": ["header59.home","home_camera_controls59","Workflow59(this)"],
    "FieldMonitor58Activity.kt": ["pro59Size","pro59Diameter","pro59Surface","pro59Labels","pro59Sections"],
    "ShutterHead.kt": ["Pro59.shutter"],
}.items():
    for token in tokens: need(token in read(file),file+" requires "+token)
for file,tokens in {
    "Edge60.kt":["class ToolFace60","class EdgeTray60","override fun onLayout"],
    "ShootingDial.kt":["key60_jump","position60(side)","tray58.docked"],
    "LiveIsland.kt":["modes57.alert!=null && Pro59.spec(a).oneAlert"],
    "MonitorWidget58.kt":["Widget60.gauge","Widget60.stages","Widget60.shortcuts","setChronometer"],
    "Widget60.kt":["Dual meter","Ring","Scale","intArrayOf(1,3,5,0,2,4,1,2,2,4)"],
}.items():
    for token in tokens: need(token in read(file),file+" requires "+token)
for file,tokens in {
    "SignalPanel61.kt":["Signal63.attach","fm61_reel","session?.since","d.warning","on(\"rotate61\")"],
    "Signal63.kt":["fm61_lamp","pulse61","setImageViewBitmap","SignalLights.motion","fm61_bulb"],
    "IslandMeter.kt":["two61","beacon61","micro61"],
    "IslandSignals61.kt":["class Strip","SignalLights.Sample","CHARGE"],
    "LiveIsland.kt":["strip61.render","meter.sub61","cycle61"],
    "MonitorWidget58.kt":["SignalPanel61.watch","SizeF(224f,108f)","AppWidgetManager.EXTRA_APPWIDGET_ID"],
}.items():
    for token in tokens: need(token in read(file),file+" requires "+token)
import xml.etree.ElementTree as signal_xml
for layout in (ROOT / "app/src/main/res/layout").glob("fm61_*.xml"):
    for item in signal_xml.parse(layout).iter():
        attr="{http://schemas.android.com/apk/res/android}autoSize"
        if attr+"MinTextSize" in item.attrib:
            need(float(item.attrib[attr+"MinTextSize"][:-2]) < float(item.attrib[attr+"MaxTextSize"][:-2]),
                 "Invalid text size range for " + str(layout))
for file, markers in {
    "Top62.kt":["lens.arrange", "onTouchEvent", "px(48)", "ToolFace60", "isTouchExplorationEnabled"],
    "Lens63.kt":["MotionEvent.ACTION_MOVE","MotionEvent.ACTION_CANCEL","range.contains","encode()","temp=encode()","pulse()"],
    "FoldDock63.kt":["half>=dp(48)*7","pack(0,7","pack(3,4","onLayout"],
    "LiveIsland.kt":["is62_footer","panelWidth=max(1,w-2*dp(1))","bottom62-y-dp(48)","top62.arrange","q62_"],
    "SignalPanel61.kt":["Pulse62.items","fm62_lines","fm62_reel_3_30"],
    "Studio62.kt":["DU62-layout","OPTION_CLOSEST","getScaledFrameAtTime","mappings(cam)"],
}.items():
    for item in markers:
        need(item in read(file), f"Camera 63 requires {item} in {file}")
phone_manifest=(ROOT / "app/src/main/AndroidManifest.xml").read_text()
for token in ('android.intent.action.DIAL', 'android.telecom.InCallService',
              'android.permission.BIND_INCALL_SERVICE', 'android.permission.CALL_PHONE',
              'android.permission.READ_CALL_LOG'):
    need(token in phone_manifest,"Default Phone requires "+token)
for token in ('createRequestRoleIntent', 'TelecomManager).placeCall', 'CallLog.Calls.CONTENT_URI'):
    need(token in read("IslandDialerActivity.kt"),"Phone dialler requires "+token)
for token in ('onCallAdded', 'onCallRemoved', 'onBringToForeground', 'setFullScreenIntent'):
    need(token in read("IslandInCallService.kt"),"Call service requires "+token)
for src, items in {
    "Chat86Activity.kt":["thread(", "Mail86.change", "Phone log", "DeskWidget86.pin"],
    "IslandLanCallActivity.kt":["Share79(applicationContext", "documents86()", "files86.visibility"],
    "DeskWidget86.kt":["AppWidgetProvider", "FLAG_IMMUTABLE", "DU log"],
    "Mail86.kt":["Box86.wrap","Box86.verify","NetworkType.CONNECTED","file86/"],
    "Workflow59.kt":["connect86(stage)", "DU shortcuts"],
}.items():
    for item in items:
        need(item in read(src), "Missing DU Camera 103.1 integration "+src+" / "+item)
need("android.appwidget.action.APPWIDGET_UPDATE" in phone_manifest,"Missing phone widget")
print("PASS: committed-source contracts verified")
