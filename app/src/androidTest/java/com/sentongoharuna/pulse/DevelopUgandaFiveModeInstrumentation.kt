package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger

/**
 * Dependency-free device gate for the five restored camera modes.
 *
 * API 36 no longer carries android.test.InstrumentationTestCase. This runner
 * speaks the standard instrumentation status protocol directly so the tests
 * still gate connectedDebugAndroidTest without adding a parallel test stack.
 */
class DevelopUgandaFiveModeInstrumentation : Instrumentation() {
    private val app: Context get() = targetContext
    private var current = 0
    private var entryOnly=false
    private var grid55=""
    private var skinsOnly=false
    private var detailOnly=false
    private var interviewOnly=false
    private var stopOnly=false
    private var clarityOnly=false
    private var studio19Only=false
    private var islandOnly = false
    private var steadyOnly = false

    private var lens51=""
    override fun onCreate(arguments: Bundle?) {
        lens51=arguments?.getString("duLens51").orEmpty()
        super.onCreate(arguments)
        grid55=arguments?.getString("duCheck").orEmpty()
        skinsOnly = arguments?.getString("duCheck")=="skins30"
        detailOnly = arguments?.getString("duCheck")=="detail28"
        stopOnly = arguments?.getString("duCheck")=="stop49"
        interviewOnly = arguments?.getString("duCheck")=="interview27"
        entryOnly = arguments?.getString("duCheck")=="entry24"
        clarityOnly = arguments?.getString("duCheck")=="clarity22"
        studio19Only = arguments?.getString("duCheck")=="studio19"
        islandOnly = arguments?.getString("duCheck") == "island15"
        steadyOnly = arguments?.getString("duCheck") == "graphite9"
        // A bare Instrumentation does not call onStart by itself. Starting here
        // is what makes connectedDebugAndroidTest execute this bounded suite.
        start()
    }

    override fun onStart() {
        super.onStart()
        // Exercise the shipping default without setting the style on behalf of the user.
        if(stopOnly) WorkflowSetup.prefs(app).edit().putBoolean("quiet54",true).commit()
        else WorkflowSetup.prefs(app).edit().remove("quiet54").commit()
        Thread({ runSuite() }, "du-five-mode-tests").start()
    }

    private fun runSuite() {
        val tests = listOf<Pair<String, () -> Unit>>(
            "clarity22Phone" to {clarity22Checks(this,app,false)},
            "clarity22Fold" to {clarity22Checks(this,app,true)},
            "islandPolicy" to {islandPolicy(app)},
            "island17Phone" to {liveIslandChecks(this,app,false)},
            "island17Fold" to {liveIslandChecks(this,app,true)},
            "islandPhone" to {islandScreens(this,app,false)},
            "islandFold" to {islandScreens(this,app,true)},
            "nightExposureAndTracking" to {nightMotionChecks()},
            "sixStyleRoundTrip" to {sixStyles()},
            "sixPhone" to {consoleScreens(this,app,false)},
            "sixFold" to {consoleScreens(this,app,true)},
            "graphiteStyleAndExport" to {graphiteModels(this,app)},
            "graphitePhone" to {graphiteLayouts(this,app,false)},
            "graphiteFold" to {graphiteLayouts(this,app,true)},
            "hardwareStateRendering" to {checkHardwareArtwork(this,app)},
            "hardwarePhone" to {checkHardwareHome(this,app,false)},
            "hardwareFold" to {checkHardwareHome(this,app,true)},
            "hardwareAllCameras" to {checkHardwareModes(this,app)},
            "probePhysicalParentsAndUnknownReadings" to {probeModelChecks()},
            "probeCameraCharacteristicsAndSharedFile" to {probeMetadataChecks(this,app)},
            "probeHomePhoneAndRescan" to {checkProbeUi(this,app,false)},
            "probeHealthFoldAndRescan" to {checkProbeUi(this,app,true)},
            "twoDistinctFocusResultsAndMotion" to {verifySubjectFocus()},
            "mixedLightBounds" to {mixedLightChecks()},
            "mixedLightReview" to {mixedLightReview(this,app)},
            "mixedLightPhone" to {checkDetailPanel(this,app,false,DetailSuite.LIGHT)},
            "mixedLightFold" to {checkDetailPanel(this,app,true,DetailSuite.LIGHT)},
            "steadyCaptureBounds" to {steadyCaptureChecks()},
            "steadyCapturePhone" to {checkDetailPanel(this,app,false,DetailSuite.STEADY)},
            "steadyCaptureFold" to {checkDetailPanel(this,app,true,DetailSuite.STEADY)},
            "motionExposureBounds" to {checkMotionLimits()},
            "subjectDetailPhone" to {checkDetailPanel(this,app,false)},
            "subjectDetailFold" to {checkDetailPanel(this,app,true)},
            "shootModeWidgetPhone" to {checkModeHome(this,app,false)},
            "shootModeWidgetFold" to {checkModeHome(this,app,true)},
            "shootModePhotos" to {checkShooting(this,app,true)},
            "shootModeVideos" to {checkShooting(this,app,false)},
            "shootModeMotion" to {checkMotion(this,app)},
            "adaptiveCameraOutlinesFollowLocalLightAndPreserveTouch" to { checkCameraOutlines(this, app) },
            "galleryEditsComparesAndSharesSelectedMedia" to { checkGallery(this, app, context) },
            "videoTimingAndCeilings" to {videoTimeChecks()},
            "videoHomePhone" to {videoHomeCheck(this,app,false)},
            "videoHomeFold" to {videoHomeCheck(this,app,true)},
            "videoFiveMinutes" to {videoLongCheck(this,app)},
            "photoNativeBrightDimAndMotion" to {duoNativeChecks(app)},
            "photoControlOptionsPhone" to {duoSurfaceChecks(this,app,false)},
            "photoControlOptionsFold" to {duoSurfaceChecks(this,app,true)},
            "photoEngineShutterAndRaw" to {duoShutterCheck(this,app)},
            "exposureRangesAndTiming" to {exposureCapabilityChecks()},
            "exposurePreviewAndManualPhone" to {checkExposureLayout(this,app,false)},
            "exposurePreviewAndManualFold" to {checkExposureLayout(this,app,true)},
            "exposureHoldsForOneMinute" to {checkExposureTake(this,app)},
            "exposureContinuousLocalVideo" to {checkContinuousExposure(this,app)},
            "finderSizesAndMasterEncodingRates" to {checkFootageMath()},
            "finderAndVideoOnPhone" to {checkFootageMenu(this,app,false)},
            "finderAndVideoOnFold" to {checkFootageMenu(this,app,true)},
            "photoFocusMotionRejectionAndMemory" to { checkFocusAndMotion() },
            "nativeAlignedJpegPreservesOriginalAndReducesError" to { checkNativeStack(this,app) },
            "photoQualityPerCameraPhone" to {checkPhotoPlans(this,app,false)},
            "photoQualityPerCameraFold" to {checkPhotoPlans(this,app,true)},
            "photoShortcutSelectsOneOfThreeJpegs" to {checkPhotoShutter(this,app)},
            "shadowColourIsolationAndPortableLooks" to { checkShadowCleanupAndFiles() },
            "shotDeskStagesOnPhone" to { checkShotPlan(this,app,false) },
            "shotDeskStagesOnFold" to { checkShotPlan(this,app,true) },
            "switchFinderPinAndCameraIsolation" to { checkFinder(this,app) },
            "clarityPreviewCopyCancelAndRestore" to { checkLooks(this,app) },
            "starsAcrossToolsAndLookFiles" to { checkStars(this,app) },
            "interfaceStudioPhoneAndSavedLooks" to { checkInterface(this,app,false) },
            "interfaceStudioFoldAndCameraDials" to { checkInterface(this,app,true) },
            "tactileSwitchesAndGestureCancellation" to { checkTactileSwitches(this,app) },
            "tactileDashboardReadingsAndSteps" to { checkTactileDesk(this,app) },
            "tactileReadinessRemoteViews" to { checkReadingWidget(this,app) },
            "studioClarityNoiseGuardsAndScreenOnlyMarks" to { checkNewDetailMath() },
            "studioSwitchesPersistPerCamera" to { checkStudioOptions(this,app) },
            "studioDashboardOnUnfoldedPhone" to { checkStudioDashboard(this,app,true) },
            "studioDashboardOnCompactPhone" to { checkStudioDashboard(this,app,false) },
            "studioTwelveQuickActions" to { checkStudioDirectory(this,app) },
            "claritySharpnessNoiseAndBitrate" to { checkClarityMath() },
            "clarityOnMainCamera" to { checkClarityCamera(this,app,DevelopUgandaCameraPage.MAIN) },
            "clarityOnLiveCamera" to { checkClarityCamera(this,app,DevelopUgandaCameraPage.LIVE) },
            "clarityOnTiktokCamera" to { checkClarityCamera(this,app,DevelopUgandaCameraPage.TIKTOK) },
            "clarityOnStatusCamera" to { checkClarityCamera(this,app,DevelopUgandaCameraPage.STATUS) },
            "clarityOnInterviewCamera" to { checkClarityCamera(this,app,DevelopUgandaCameraPage.INTERVIEW) },
            "clarityHomeToReviewOnPhoneAndFold" to { checkClarityWorkflow(this,app) },
            "clarityRenderAndVerifyAudioVideo" to { checkClarityExport(this,app) },
            "shotMatchPixelMath" to { checkMatchMath() },
            "shotMatchOnMainCamera" to { checkMatchCamera(this,app,DevelopUgandaCameraPage.MAIN) },
            "shotMatchOnLiveCamera" to { checkMatchCamera(this,app,DevelopUgandaCameraPage.LIVE) },
            "shotMatchOnTiktokCamera" to { checkMatchCamera(this,app,DevelopUgandaCameraPage.TIKTOK) },
            "shotMatchOnStatusCamera" to { checkMatchCamera(this,app,DevelopUgandaCameraPage.STATUS) },
            "shotMatchOnInterviewCamera" to { checkMatchCamera(this,app,DevelopUgandaCameraPage.INTERVIEW) },
            "shotMatchHomeToReviewOnPhoneAndFold" to { checkMatchWorkflow(this,app) },
            "frameCheckOnMainCamera" to { checkFrameCamera(this,app,DevelopUgandaCameraPage.MAIN) },
            "frameCheckOnLiveCamera" to { checkFrameCamera(this,app,DevelopUgandaCameraPage.LIVE) },
            "frameCheckOnTiktokCamera" to { checkFrameCamera(this,app,DevelopUgandaCameraPage.TIKTOK) },
            "frameCheckOnStatusCamera" to { checkFrameCamera(this,app,DevelopUgandaCameraPage.STATUS) },
            "frameCheckOnInterviewCamera" to { checkFrameCamera(this,app,DevelopUgandaCameraPage.INTERVIEW) },
            "frameCheckHomeToReviewOnPhoneAndFold" to { checkFrameWorkflow(this,app) },
            "compositionGuidesOnFiveCameras" to { checkCompositionCameras(this,app) },
            "compositionHomeToReviewOnPhoneAndFold" to { checkCompositionWorkflow(this,app) },
            "spotColourSamplingAndClipping" to { checkSpotSampling() },
            "spotColourCameraAndReviewWorkflow" to { checkSpotWorkflow(this,app) },
            "recordingResolutionHomeToSavedFile" to { checkRecordingResolution(this,app) },
            "resolutionDeskOnFiveCameras" to { checkResolutionCameraModes(this,app) },
            "homeWorkflowAndTakeReview" to { checkHomeReviewWorkflow(this, app) },
            "studioHomeRoutesAndSettings" to { checkStudioHome(this, app) },
            "workflowGuideUsesPageActions" to { checkWorkflowCoach(this, app) },
            "lutStudioRecipesAndFoldAlignment" to { checkLutStudio(this, app) },
            "cameraToolsOneThroughTwelveOpenAndFade" to { checkNumberedTools(this, app) },
            "recognitionFramesAndNamesInSavedVideo" to { checkRecognitionExport(this, app) },
            "phoneAndUnfoldedControlsDoNotOverlap" to { checkCameraControlSpace(this, app) },
            "highlightAlertHysteresisAndFreshness" to { checkHighlightFeedback(this, app) },
            "exposureShortcutUsesLiveCamera" to { checkExposureShortcut(this, app) },
            "workflowMenusAndOutlineStrength" to { checkWorkflowMenus(this, app) },
            "workflowTouchTagsBounceHapticsAndCancel" to { checkWorkflowTouch(this, app) },
            "cameraButtonAssignmentsAndOutdoorStyle" to { checkButtonAssignments(this, app) },
            "participantNamePrivacyAndSavedVideo" to { checkParticipantExport(this, app) },
            "constructionRegionLabelsFollowExportCues" to { checkConstructionExport(this, app) },
            "movingRecognitionAndThreeSavedCopies" to { checkMovingRecognition(this, app) },
            "nightVideoReadingsAndOneTakeRate" to { checkNightVideo(this, app) },
            "lightScopeHistogramAndReferenceComparison" to { checkLightScope(this, app) },
            "stereoCapturePresentationBuildsAnExportableScene" to { checkStereoPresentation(this,app) },
            "motionHistoryShowsLiveEventsAndFadingPass" to { checkMotionPresentation(this,app) },
            "telephotoLensAndIdleCameraOptions" to { checkTelephotoOptions(this, app) },
            "zoomBurstRetainsOriginalAndComparesAlignedDetail" to { checkZoomBurst(this, app) },
            "aperturePickerFollowsActiveLens" to { checkMainAperture(this, app) },
            "hdrRecordingReportsBoundStreamAndFinalFile" to { checkHdrRecording(this, app, context) },
            "editorTrackToolsCutGradeAndMixTheExport" to { checkEditorTracks(this, app, context) },
            "wrongTypedLivePreferenceMigratesAndLiveOpens" to ::wrongTypedLivePreferenceMigratesAndLiveOpens,
            "measuredStorageIsPositive" to ::measuredStorageIsPositive,
            "moderateThermalAndUnknownStorageAllowRecording" to ::moderateThermalAndUnknownStorageAllowRecording,
            "healthWarningsAllowRecording" to ::healthWarningsAllowRecording,
            "warningThresholdAllowsRecording" to ::warningThresholdAllowsRecording,
            "modeProfilesAreExactlyFiveInNavigatorOrder" to ::modeProfilesAreExactlyFiveInNavigatorOrder,
            "modeDestinationsResolveAndLaunch" to ::modeDestinationsResolveAndLaunch,
            "mainAndLiveProfileDataStayAbsent" to ::mainAndLiveProfileDataStayAbsent,
            "restoredFeatureModulesLoadAtRuntime" to ::restoredFeatureModulesLoadAtRuntime,
            "faultRingIsCappedAndVisible" to ::faultRingIsCappedAndVisible,
            "recordedModeComesOnlyFromStoredMetadata" to ::recordedModeComesOnlyFromStoredMetadata,
            "draftAndUntimedCaptionsCannotBurn" to ::draftAndUntimedCaptionsCannotBurn,
            "sealStateNeverDefaultsToVerified" to ::sealStateNeverDefaultsToVerified,
            "fivemods12IdentitySetsAreFixedAndDistinct" to ::fivemods12IdentitySetsAreFixedAndDistinct,
            "fivemods12FilenamePrefixesAreStable" to ::fivemods12FilenamePrefixesAreStable,
            "fivemods12PreflightAlwaysReportsEightHonestItems" to ::fivemods12PreflightAlwaysReportsEightHonestItems,
            "parts9And10SettingsStayModeScoped" to ::parts9And10SettingsStayModeScoped,
            "ghostReferencesStayProjectScoped" to ::ghostReferencesStayProjectScoped,
            "measuredBandsUseOnlyInstrumentTokens" to ::measuredBandsUseOnlyInstrumentTokens,
            "generalImprove3CameraSurfaceStaysMinimal" to ::generalImprove3CameraSurfaceStaysMinimal,
            "generalImprove4RecordControlsAndGuidesStayProfessional" to ::generalImprove4RecordControlsAndGuidesStayProfessional,
            "mainShutterSavesThreeSeparatePhotos" to ::mainShutterSavesThreeSeparatePhotos,
            "studioShortcutsPersistPerCamera" to ::studioShortcutsPersistPerCamera,
            "viewfinderSettingsOpenOnBothCameras" to ::viewfinderSettingsOpenOnBothCameras,
            "highlightProtectMeasuresPreviewAndAppliesExposure" to { checkHighlightProtect(this, app) },
            "mainExposureScaleTracksAndFades" to ::mainExposureScaleTracksAndFades,
            "imagingLooksCompareAndExportOneFrame" to { checkImagingLooks(this, app, context) },
            "imagingStillMeasurements" to ::imagingStillMeasurements,
            "imagingVideoExports" to ::imagingVideoExports,
            "mainAdjustmentDialsReachCaptureSettings" to ::mainAdjustmentDialsReachCaptureSettings,
            "mainCameraHasMeasuredHybridQuickControl" to ::mainCameraHasMeasuredHybridQuickControl,
            "cameraOwnsTheFirstVisibleFrame" to ::cameraOwnsTheFirstVisibleFrame,
            "cameraLaunchNeverBecomesBlankAfterLegacyAutoHideWindow" to ::cameraLaunchNeverBecomesBlankAfterLegacyAutoHideWindow,
            "cameraReleasesOnBackgroundAndReopens" to ::cameraReleasesOnBackgroundAndReopens,
            "foldableAndPhoneLayoutsAreSelectableAndHonest" to ::foldableAndPhoneLayoutsAreSelectableAndHonest,
            "adaptiveWindowClassesAndSharedDisplayControl" to ::adaptiveWindowClassesAndSharedDisplayControl,
            "sharedAdaptiveObserverAndHudPaneAreLive" to ::sharedAdaptiveObserverAndHudPaneAreLive,
            "tabletopInterviewKeepsPreviewAndRecordingAcrossFold" to { checkTabletop(this, app, context) },
            "foldHudPaneChoiceControlsGeometry" to ::foldHudPaneChoiceControlsGeometry,
            "ordinaryPagesShareOneInstrumentChrome" to ::ordinaryPagesShareOneInstrumentChrome,
            "instrumentDetailsStayCompactAndStateHonest" to ::instrumentDetailsStayCompactAndStateHonest,
            "typedTrackerDetectsPeopleAndVehicle" to ::typedTrackerDetectsPeopleAndVehicle,
            "cornerReplayIsPackaged" to { cornerReplayIsPackaged(); tool01AssemblesSelectedClips() },
            "nightPreviewEffectsCompile" to ::nightPreviewEffectsCompile,
            "motionEventsRespectPolarityAndReset" to ::motionEventsRespectPolarityAndReset,
            "headAlignFocusRejectsProfileAndTinyFaces" to ::headAlignFocusRejectsProfileAndTinyFaces,
            "actionPriorityRejectsSharedMotion" to ::actionPriorityRejectsSharedMotion,
            "interviewBrandContainsRecordedGraphTrace" to ::interviewBrandContainsRecordedGraphTrace,
            "tikTokPictureRetainsTextureAfterTwoEncodes" to { checkTikTokPicture(this, app) },
            "findFollowOutlinesPipeAndHandlesLoss" to ::findFollowOutlinesPipeAndHandlesLoss,
            "postProductionRendersSoundAndPicture" to ::postProductionRendersSoundAndPicture,
            "trackingAndRepairFollowFootage" to ::trackingAndRepairFollowFootage,
            "graphicsAndTransitionsReachExport" to ::graphicsAndTransitionsReachExport,
            "compositingExportsLayersAndMasks" to ::compositingExportsLayersAndMasks,
            "colourGradingChangesExportedPixels" to ::colourGradingChangesExportedPixels,
            "keyframesAnimatePictureTitleAndGain" to ::keyframesAnimatePictureTitleAndGain,
            "timeEditsRenderMotionAndReverse" to ::timeEditsRenderMotionAndReverse,
            "timelineRendersTrimSpeedAndMusic" to ::timelineRendersTrimSpeedAndMusic,
            "subjectRecognitionRoutesSupportedTypes" to ::subjectRecognitionRoutesSupportedTypes,
            "directorDisposalRejectsLateFramesSafely" to ::directorDisposalRejectsLateFramesSafely,
            // Clip grading changes the emulator display and decodes/encodes test footage.
            "gradeTimelineClipWithOriginalWipe" to { checkTimelineStudio(this,app) },
            // Global font-scale changes can restart Android activities. Keep
            // this disruptive configuration test last so no later camera test
            // inherits a pending process or resource reconfiguration.
            "cameraStatusHasOneOwnerAtLargestFontScale" to ::cameraStatusHasOneOwnerAtLargestFontScale,
        ).let { roster ->
            if(grid55=="lock91")listOf<Pair<String,()->Unit>>(Pair("lock91",{proofLocked91(this,app)}))
            else if(grid55=="deny20")listOf<Pair<String,()->Unit>>(Pair("deny20",{proveGlass16(this,app,denied=true)}))
            else if(grid55=="launch19")listOf<Pair<String,()->Unit>>(Pair("launch19",{proveGlass16(this,app,true)}))
            else if(grid55=="glass16")listOf<Pair<String,()->Unit>>(Pair("glass16",{proveGlass16(this,app)}))
            else if(grid55=="heat9713")listOf<Pair<String,()->Unit>>(Pair("heat9713",{heatProof9713(this,app)}))
            else if(grid55=="director116")listOf<Pair<String,()->Unit>>(Pair("director116",{proof116(this,app)}))
            else if(grid55=="cameras1075")listOf<Pair<String,()->Unit>>(Pair("cameras1075",{widgetProof1071(this,app,launchTools=true,cycleCameras=true)}))
            else if(grid55=="actions1074")listOf<Pair<String,()->Unit>>(Pair("actions1074",{widgetProof1071(this,app,launchTools=true)}))
            else if(grid55=="privacy1074")listOf<Pair<String,()->Unit>>(Pair("privacy1074",{privacy1074(this,app)}))
            else if(grid55=="scanner108")listOf<Pair<String,()->Unit>>(Pair("scanner108",{scannerProof108(this,app)}))
            else if(grid55=="widgets1071")listOf<Pair<String,()->Unit>>(Pair("widgets1071",{widgetProof1071(this,app)}))
            else if(grid55=="picker104")listOf<Pair<String,()->Unit>>(Pair("picker104",{capturePickers104(this,app)}))
            else if(grid55=="vpn107")listOf<Pair<String,()->Unit>>(Pair("vpn107",{vpnProof107(this,app)}))
            else if(grid55=="cinema99")listOf<Pair<String,()->Unit>>(Pair("cinema99",{proveCinema94(this,app,true)}))
            else if(grid55=="cinema94")listOf<Pair<String,()->Unit>>(Pair("cinema94",{proveCinema94(this,app)}))
            else if(grid55=="maintenance09")listOf<Pair<String,()->Unit>>(Pair("maintenance09",{proveMaintenance09(this,app)}))
            else if(grid55=="chat86")listOf<Pair<String,()->Unit>>(Pair("chat86",{proof86(this,app)}))
            else if(grid55=="net84")listOf<Pair<String,()->Unit>>(Pair("duInternet84",{verifyCloud84(this,app)}))
            else if(grid55=="phone76")listOf<Pair<String,()->Unit>>(Pair("duPhone76",{verify76(this,app)}))
            else if(grid55=="calls74")listOf<Pair<String,()->Unit>>(Pair("du74Calls",{verifyDuCalls74(this,app)}))
            else if(grid55=="tool06")listOf<Pair<String,()->Unit>>(
                Pair("movingRecognitionAndThreeSavedCopies",{checkMovingRecognition(this,app)}))
            else if(grid55=="monitorphone" || grid55=="monitorfold")listOf<Pair<String,()->Unit>>(
                Pair("island17Monitor58",{monitor58(this,app,grid55=="monitorfold")}))
            else if(grid55 in listOf("touchphone","touchfold","modes57","record57"))listOf<Pair<String,()->Unit>>(
                Pair("island17Adaptive57",{islands57(this,app,grid55)}),
                Pair("islandDialler66",{checkIslandDialler66(this,app)}))
            else if(grid55=="stage56")listOf<Pair<String,()->Unit>>(
                Pair("entry24PathPhone56",{path56(this,app,false)}),
                Pair("entry24PathFold56",{path56(this,app,true)}))
            else if(grid55=="gridphone" || grid55=="gridfold") listOf<Pair<String,()->Unit>>(
                Pair("skins30Original55",{original55(this,app,grid55=="gridfold")}))
            else if(skinsOnly) listOf<Pair<String,()->Unit>>(
                Pair("skins30Phone",{uiSkins30(this,app,false)}),
                Pair("skins30Fold",{uiSkins30(this,app,true)}),
                Pair("skins30CamerasPhone",{skinRoutes30(this,app,false)}),
                Pair("skins30CamerasFold",{skinRoutes30(this,app,true)}))
            else if(detailOnly) listOf<Pair<String,()->Unit>>(
                Pair("detail28Export",{checkDetail28(this,app)}),
                Pair("detail28Phone",{uiDetail28(this,app,false)}),
                Pair("detail28Fold",{uiDetail28(this,app,true)}),
                Pair("detail28HoldPhone",{checkExposureLayout(this,app,false)}),
                Pair("detail28HoldFold",{checkExposureLayout(this,app,true)}),
                Pair("detail28SteadyPhone",{checkDetailPanel(this,app,false,DetailSuite.STEADY)}),
                Pair("detail28SteadyFold",{checkDetailPanel(this,app,true,DetailSuite.STEADY)}))
            else if(stopOnly) listOf<Pair<String,()->Unit>>(Pair("autoStop49",{checkStop49(this,app,lens51)}))
            else if(interviewOnly) listOf<Pair<String,()->Unit>>(Pair("interview27Export",{checkExport27(this,app)}),
                Pair("interview27Phone",{uiInterview27(this,app,false)}),
                Pair("interview27Fold",{uiInterview27(this,app,true)}))
            else if(entryOnly) listOf<Pair<String,()->Unit>>(
                Pair("entry24Phone",{checkEntryOnDisplay(this,app,false)}),
                Pair("entry24Fold",{checkEntryOnDisplay(this,app,true)})
            ) else if(clarityOnly) roster.filter{it.first.startsWith("clarity22")} else if(studio19Only) listOf<Pair<String,()->Unit>>(
                Pair("fieldStudioPhone",{studio19Checks(this,app,false)}),
                Pair("fieldStudioFold",{studio19Checks(this,app,true)}),
                Pair("finderAndVideoOnPhone",{checkFootageMenu(this,app,false)}),
                Pair("finderAndVideoOnFold",{checkFootageMenu(this,app,true)})
            ) else if (islandOnly) roster.filter{it.first.startsWith("island") || it.first in setOf("mixedLightPhone","mixedLightFold","exposureContinuousLocalVideo")} else if (!steadyOnly) roster else {
                val quick = setOf("nightExposureAndTracking","sixStyleRoundTrip","sixPhone","sixFold","graphiteStyleAndExport","graphitePhone","graphiteFold",
                    "hardwareStateRendering",
                    "tactileSwitchesAndGestureCancellation",
                    "tactileDashboardReadingsAndSteps",
                    "phoneAndUnfoldedControlsDoNotOverlap",
                    "generalImprove4RecordControlsAndGuidesStayProfessional",
                    "mainCameraHasMeasuredHybridQuickControl",
                    "exposureContinuousLocalVideo",
                    "finderAndVideoOnPhone",
                    "hardwarePhone",
                    "hardwareFold",
                    "hardwareAllCameras",
                    "mixedLightPhone",
                    "mixedLightFold",
                    "ordinaryPagesShareOneInstrumentChrome",
                    "studioHomeRoutesAndSettings")
                roster.filter {it.first in quick}.also {check(it.size==quick.size)}
            }
        }
        grantRuntimePermissions()
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "du-device-test-body").apply { isDaemon = true }
        }
        try {
            for ((name, body) in tests) {
                current += 1
                sendTestStatus(STATUS_START, name, tests.size, null)
                try {
                    // Includes two home styles, the Basic lines layout, material and detail
                    // controls, and two complete camera sessions at each screen size.
                    val ceramicLayout=name=="graphitePhone" || name=="graphiteFold"
                    val future = executor.submit { body() }
                    try {
                        if(name=="sixPhone" || name=="sixFold") future.get(480L,TimeUnit.SECONDS)
                        // The route walk edits and reopens the full setup on two displays.
                        // It is longer than a single 90 s interaction on a software GPU.
                        else if(name=="studioHomeRoutesAndSettings") future.get(480L,TimeUnit.SECONDS)
                        // Mixed light also opens a live histogram, renders three panels,
                        // records a clip on phone, verifies its sensor trace and restores the lens.
                        else if(name=="mixedLightPhone" || name=="mixedLightFold") future.get(180L,TimeUnit.SECONDS)
                        else if(name.startsWith("finderAndVideo") || name.startsWith("fieldStudio")) future.get(210L,TimeUnit.SECONDS)
                        // The two Island walks now open 40 Engine cards, take 19 extra screenshots
                        // and exercise the temporal render and A/B viewer in addition to five cameras.
                        else if(name=="autoStop49" || name=="interview27Export") future.get(2380L,TimeUnit.SECONDS)
                        else if(name=="interview27Fold") future.get(1080L,TimeUnit.SECONDS)
                        else if(name=="skins30Original55") future.get(1200L,TimeUnit.SECONDS)
                        else if(name.startsWith("interview27") || name.startsWith("detail28") || name.startsWith("skins30")) future.get(615L,TimeUnit.SECONDS)
                        else if(name.startsWith("entry24")) future.get(540L,TimeUnit.SECONDS)
                        // Includes 22 screenshots and frame decoding on the software GPU.
                        else if(name.startsWith("clarity22")) future.get(390L,TimeUnit.SECONDS)
                        else if(name.startsWith("island17")) future.get(840L,TimeUnit.SECONDS)
                        else if(ceramicLayout || name.startsWith("shootMode")) future.get(180L,TimeUnit.SECONDS)
                        // Four CameraX finalizations, a manual stop, and the exposure CSV.
                        // Three local clients, the Android calendar provider, two document exports and 35 screenshots.
                        // Retain per-operation timeouts and the 220 s shell watchdog.
                        // Includes the original network test, 13 screen captures and two UI switches.
                        // Keep the 74s milestone deadlines and the 200s shell timeout.
                        // Three recordings, twenty screen captures, scopes, FFV1 and graded export.
                        // Keep individual operation deadlines and the outer 450 s watchdog.
                        else if(name=="launch19") future.get(175L,TimeUnit.SECONDS)
                        else if(name=="glass16") future.get(390L,TimeUnit.SECONDS)
                        // Includes a sustained 120-second take on the unfolded emulator before Studio.
                        else if(name=="heat9713") future.get(510L,TimeUnit.SECONDS)
                        // 51 captures on the unfolded software GPU, including seven Main 101 screens.
                        // Keep the per-control deadlines and 600 s shell watchdog.
                        else if(name=="director116") future.get(680L,TimeUnit.SECONDS)
                        else if(name=="cinema99") future.get(850L,TimeUnit.SECONDS)
                        // The full folded run includes 70+ screenshots and software encoding.
                        // Keep each camera deadline and the 1190 s external watchdog.
                        else if(name=="cinema94") future.get(1100L,TimeUnit.SECONDS)
                        else if(name=="scanner108") future.get(240L,TimeUnit.SECONDS)
                        else if(name=="widgets1071") future.get(1150L,TimeUnit.SECONDS)
                        else if(name=="cameras1075") future.get(1200L,TimeUnit.SECONDS)
                        else if(name=="actions1074") future.get(2240L,TimeUnit.SECONDS)
                        else if(name=="privacy1074") future.get(330L,TimeUnit.SECONDS)
                        else if(name=="chat86") future.get(175L,TimeUnit.SECONDS)
                        else if(name=="duPhone76") future.get(190L,TimeUnit.SECONDS)
                        else if(name=="exposureHoldsForOneMinute") future.get(220L,TimeUnit.SECONDS)
                        else if(name=="videoFiveMinutes") future.get(430L, TimeUnit.SECONDS)
                        else if(name=="videoHomePhone" || name=="videoHomeFold" || name=="photoEngineShutterAndRaw" || name=="exposureContinuousLocalVideo") future.get(120L, TimeUnit.SECONDS)
                        else future.get(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    } catch (timeout: TimeoutException) {
                        Thread.getAllStackTraces().filterKeys {
                            it.name=="main" || it.name=="du-device-test-body"
                        }.forEach { (thread,trace)->
                            android.util.Log.e("DU_DESIGN","$name timed out on ${thread.name}\n"+trace.take(24).joinToString("\n"))
                        }
                        future.cancel(true)
                        throw AssertionError(
                            "$name exceeded its device-test limit",
                            timeout,
                        )
                    } catch (wrapped: ExecutionException) {
                        throw wrapped.cause ?: wrapped
                    }
                    sendTestStatus(STATUS_OK, name, tests.size, null)
                } catch (failure: Throwable) {
                    android.util.Log.e("DU_DESIGN","Test failed "+name,failure)
                    sendTestStatus(STATUS_FAILURE, name, tests.size, failure)
                    finish(
                        Activity.RESULT_CANCELED,
                        Bundle().apply {
                            putString("stream", "\nFAIL: $name\n${failure.stackTraceToString()}\n")
                            putString("shortMsg", failure.message ?: failure.javaClass.simpleName)
                        },
                    )
                    return
                }
            }
        } finally {
            executor.shutdownNow()
        }
        finish(
            Activity.RESULT_OK,
            Bundle().apply { putString("stream", "\nOK (${tests.size} device tests)\n") },
        )
    }

    private fun sendTestStatus(code: Int, name: String, total: Int, failure: Throwable?) {
        sendStatus(code, Bundle().apply {
            putString("class", javaClass.name)
            putString("test", name)
            putInt("current", current)
            putInt("numtests", total)
            putString("stream", if (failure == null) "\n$name" else "\n${failure.stackTraceToString()}")
            failure?.let {
                putString("stack", it.stackTraceToString())
                putString("shortMsg", it.message ?: it.javaClass.simpleName)
            }
        })
    }

    private fun grantRuntimePermissions() {
        if(grid55=="deny20")return
        for (permission in arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )) {
            uiAutomation.executeShellCommand("pm grant ${app.packageName} $permission").close()
        }
    }

    private fun modeProfilesAreExactlyFiveInNavigatorOrder() {
        val expected = listOf(
            DevelopUgandaCameraPage.MAIN,
            DevelopUgandaCameraPage.LIVE,
            DevelopUgandaCameraPage.TIKTOK,
            DevelopUgandaCameraPage.STATUS,
            DevelopUgandaCameraPage.INTERVIEW,
        )
        val profiles = DevelopUgandaModeProfiles.all()
        require(expected == profiles.map { it.page }) { "Navigator order changed" }
        profiles.forEach { profile ->
            require(profile == DevelopUgandaModeProfiles.forExperience(profile.experienceId))
            require(profile == DevelopUgandaModeProfiles.forExperience(profile.page.name))
        }
    }

    private fun wrongTypedLivePreferenceMigratesAndLiveOpens() {
        app.getSharedPreferences("develop_uganda_live_camera", Context.MODE_PRIVATE)
            .edit().putString("audio", "ON").commit()
        app.getSharedPreferences("develop_uganda_preference_migrations", Context.MODE_PRIVATE)
            .edit().clear().commit()
        DevelopUgandaPreferenceMigration.run(app)
        val repaired = app.getSharedPreferences(
            "develop_uganda_live_camera",
            Context.MODE_PRIVATE,
        ).all["audio"]
        require(repaired is Boolean && repaired) {
            "LIVE audio was not migrated from String to Boolean"
        }
        val activity = startActivitySync(
            Intent(app, DevelopUgandaLiveActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        require(activity is DevelopUgandaLiveActivity)
        runOnMainSync { activity.finish() }
        waitForIdleSync()

        // Simulate an upgraded phone whose old LIVE preset persisted every
        // preview graphic as ON. Launch must migrate it and still expose only
        // the record transport, LUT route, status strip and navigator.
        app.duSharedPreferences("develop_uganda_live_camera", Context.MODE_PRIVATE)
            .edit().putBoolean("graphics", true).commit()
        app.duSharedPreferences("develop_uganda_general_improve_6", Context.MODE_PRIVATE)
            .edit().clear().commit()
        val liveActivity = startActivitySync(
            Intent(app, DevelopUgandaLiveActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        val liveRoot = liveActivity.findViewById<ViewGroup>(android.R.id.content)
        awaitTagged(liveRoot, "f12_status_strip", 4_000L)
        awaitTagged(liveRoot, "v237_live_deck", 4_000L)
        SystemClock.sleep(700L)

        for (tag in listOf(
            "v237_live_output_status",
            "v237_live_row1",
            "v237_live_row2",
            "v237_live_row3",
            "v237_live_row4",
            "v237_live_row5",
            "v237_live_display_row",
            "v237_live_output_row",
            "v237_live_subtitle",
            "v237_live_autoview",
            "v237_live_timer",
            "gi6_retired_live_director",
        )) {
            require(findTagged(liveRoot, tag).none { it.visibility == View.VISIBLE }) {
                "$tag returned to the default LIVE viewfinder"
            }
        }
        val liveDeck = findTagged(liveRoot, "v237_live_deck").single()
        require((liveDeck.background as? ColorDrawable)?.color == DevelopUgandaFivemods8Theme.transparent) {
            "LIVE control deck regained a blue backing plate"
        }
        require(findTagged(liveRoot, "gi3_quick_rail").isEmpty()) {
            "LIVE legacy CLEAN/MARK/LOCK/MORE rail returned"
        }
        require(!app.duSharedPreferences("develop_uganda_live_camera", Context.MODE_PRIVATE)
            .getBoolean("graphics", true)) {
            "Existing LIVE screen graphics were not migrated to the clean default"
        }

        runOnMainSync { liveActivity.finish() }
        waitForIdleSync()
    }

    private fun measuredStorageIsPositive() {
        val measurement = DevelopUgandaV276RecordingSafety.storageMeasurement(app)
        require((measurement.freeBytes ?: 0L) > 0L) {
            "Device has writable space but measurement was ${measurement.reason}"
        }
    }

    private fun moderateThermalAndUnknownStorageAllowRecording() {
        val items = honestReadyItems().map {
            if (it.id == "storage") it.copy(
                state = DevelopUgandaFivemods12Availability.UNKNOWN,
                reason = "Free space query unavailable in this test state.",
            ) else it
        }
        require(DevelopUgandaFivemods12PreflightSnapshot(DevelopUgandaCameraPage.INTERVIEW, items).mayRecord) {
            "UNKNOWN storage blocked a take"
        }
    }

    private fun healthWarningsAllowRecording() {
        val items = honestReadyItems().map {
            if (it.id in setOf("temperature", "battery", "gps", "network")) {
                it.copy(state = DevelopUgandaFivemods12Availability.UNAVAILABLE)
            } else it
        }
        for (page in DevelopUgandaCameraPage.entries) {
            require(DevelopUgandaFivemods12PreflightSnapshot(page, items).mayRecord) {
                "A health or connectivity warning blocked local recording in $page"
            }
        }
        val noCamera = items.map {
            if (it.id == "camera") it.copy(state = DevelopUgandaFivemods12Availability.UNAVAILABLE) else it
        }
        require(!DevelopUgandaFivemods12PreflightSnapshot(DevelopUgandaCameraPage.MAIN, noCamera).mayRecord)
    }

    private fun warningThresholdAllowsRecording() {
        val warning = DevelopUgandaV276RecordingSafety.RecordingPreflight(
            blocked = emptyList(),
            warnings = listOf("THERMAL CRITICAL", "BATTERY LOW", "STORAGE LOW"),
            ready = emptyList(),
        )
        require(warning.mayStart)
        require(!warning.copy(blocked = listOf("STORAGE FULL")).mayStart)
    }

    private fun honestReadyItems(): List<DevelopUgandaFivemods12PreflightItem> =
        listOf("camera", "microphone", "storage", "permissions", "gps", "network", "battery", "temperature")
            .map { id ->
                DevelopUgandaFivemods12PreflightItem(
                    id = id,
                    label = id.uppercase(),
                    state = DevelopUgandaFivemods12Availability.READY,
                    reason = "Measured ready.",
                    fix = DevelopUgandaFivemods12Fix.NONE,
                )
            }

    private fun modeDestinationsResolveAndLaunch() {
        val expected = linkedMapOf<Class<out Activity>, DevelopUgandaCameraPage>(
            DevelopUgandaAllProCameraActivity::class.java to DevelopUgandaCameraPage.MAIN,
            DevelopUgandaLiveActivity::class.java to DevelopUgandaCameraPage.LIVE,
            DevelopUgandaTikTokCameraActivity::class.java to DevelopUgandaCameraPage.TIKTOK,
            DevelopUgandaStatusCameraActivity::class.java to DevelopUgandaCameraPage.STATUS,
            DevelopUgandaInterviewCameraActivity::class.java to DevelopUgandaCameraPage.INTERVIEW,
        )
        DevelopUgandaModeProfiles.all().forEach { profile ->
            require(profile.page == expected[profile.destination]) { "Wrong destination for ${profile.page}" }
            val intent = Intent(app, profile.destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            require(app.packageManager.resolveActivity(intent, 0) != null) { "Unresolvable ${profile.destination}" }
            val activity = startActivitySync(intent)
            require(profile.destination == activity.javaClass) { "Launch returned ${activity.javaClass}" }
            waitForIdleSync()
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        }
    }

    private fun mainAndLiveProfileDataStayAbsent() {
        for (page in listOf(DevelopUgandaCameraPage.MAIN, DevelopUgandaCameraPage.LIVE)) {
            val profile = DevelopUgandaModeProfiles.forPage(page)
            require(profile.profileData == DevelopUgandaModeDataAvailability.ABSENT)
            require(!profile.hasProfileData)
            require(profile.frameRate == null && profile.targetBitrateBps == null)
            require(profile.qualityName == "ABSENT")
            require(profile.stages.isNotEmpty())
            require(profile.stages.all { it.availability == DevelopUgandaStageAvailability.ABSENT }) {
                "${page.name} manufactured stage readiness"
            }
        }
    }

    private fun restoredFeatureModulesLoadAtRuntime() {
        val names = listOf(
            "DevelopUgandaV255ProMonitorView", "DevelopUgandaV262RemoteDirectorActivity",
            "DevelopUgandaV263MultiCamDirectorActivity", "DevelopUgandaV264LiveCutDirectorActivity",
            "DevelopUgandaV265ProxyManager", "DevelopUgandaV269StoryDeskStore",
            "DevelopUgandaV270Guidance", "DevelopUgandaV271LiveCoach",
            "DevelopUgandaV272FieldSoundContinuity", "DevelopUgandaV273MotionShotControl",
            "DevelopUgandaV274MediaVaultStore", "DevelopUgandaV275ControlSurface",
            "DevelopUgandaV276RecordingSafety", "DevelopUgandaV277LightingExposure",
            "DevelopUgandaV278LiveWorkflow", "DevelopUgandaV279ActiveShooting",
            "DevelopUgandaV280SmartDirector",
        )
        require(names.size == 17)
        names.forEach { name ->
            requireNotNull(Class.forName("com.sentongoharuna.pulse.$name", true, app.classLoader))
        }
    }

    private fun faultRingIsCappedAndVisible() {
        app.getSharedPreferences("develop_uganda_v28012_runtime_guard", Context.MODE_PRIVATE)
            .edit().clear().commit()
        repeat(25) { index ->
            DevelopUgandaV28012RuntimeGuard.recordUiFault(
                app,
                "TEST PANEL $index",
                IllegalStateException("fault-$index"),
            )
        }
        val faults = DevelopUgandaV28012RuntimeGuard.uiFaults(app)
        require(faults.size == 20 && faults.first().area == "TEST PANEL 5" && faults.last().area == "TEST PANEL 24")

        val activity = startActivitySync(
            Intent(app, DevelopUgandaGeneralHubActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ) as DevelopUgandaGeneralHubActivity
        val visibleFault = DevelopUgandaV28012RuntimeGuard.recordUiFault(
            activity,
            "V278 WORKFLOW",
            IllegalArgumentException("forced test panel failure"),
        )
        runOnMainSync {
            val method = DevelopUgandaGeneralHubActivity::class.java.getDeclaredMethod(
                "showUiFault",
                DevelopUgandaV28012RuntimeGuard.UiFault::class.java,
            )
            method.isAccessible = true
            method.invoke(activity, visibleFault)
        }
        waitForIdleSync()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        require(findText(root) { it.contains("V278 WORKFLOW") && it.contains("IllegalArgumentException") })
        runOnMainSync { activity.finish() }
    }

    private fun recordedModeComesOnlyFromStoredMetadata() {
        app.getSharedPreferences("develop_uganda_v274_media_vault", Context.MODE_PRIVATE)
            .edit().clear().commit()
        DevelopUgandaV274MediaVaultStore.onClipFinalized(
            app, "KNOWN.mp4", "content://test/known", 1_000L, 10L,
            DevelopUgandaV271LiveCoach.MODE_CLEAN, "TEST", "legacy camera", 1, 1,
            emptyList(), DevelopUgandaCameraPage.TIKTOK,
        )
        DevelopUgandaV274MediaVaultStore.onClipFinalized(
            app, "OLD_WITHOUT_ENUM.mp4", "content://test/old", 1_000L, 10L,
            DevelopUgandaV271LiveCoach.MODE_CLEAN, "TEST", "REPORT", 1, 2,
            emptyList(), null,
        )
        require(DevelopUgandaV274MediaVaultStore.modeForMedia(app, "content://test/known", "KNOWN.mp4") == DevelopUgandaCameraPage.TIKTOK)
        require(DevelopUgandaV274MediaVaultStore.modeForMedia(app, "content://test/old", "OLD_WITHOUT_ENUM.mp4") == null)
    }

    private fun draftAndUntimedCaptionsCannotBurn() {
        val timed = listOf(DevelopUgandaCaptionCue(1, 0L, 1_500L, "confirmed words"))
        require(!DevelopUgandaCaptionReview.burnAllowed("DRAFT_REVIEW_REQUIRED", timed))
        require(!DevelopUgandaCaptionReview.burnAllowed("CONFIRMED_UNTIMED", timed))
        require(!DevelopUgandaCaptionReview.burnAllowed("CONFIRMED", emptyList()))
        require(DevelopUgandaCaptionReview.burnAllowed("CONFIRMED", timed))
    }

    private fun sealStateNeverDefaultsToVerified() {
        app.getSharedPreferences("develop_uganda_seal_registry_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
        require(
            DevelopUgandaSealRegistry.stateFor(app, "content://test/no-sidecar") ==
                DevelopUgandaSealState.MISSING_SIDECAR,
        )
    }

    private fun fivemods12IdentitySetsAreFixedAndDistinct() {
        val identities = DevelopUgandaFivemods12Identity.all()
        require(identities.size == 5)
        require(identities.map { it.page } == DevelopUgandaCameraPage.values().toList())
        require(identities.map { it.code } == listOf("MCAM", "LIVE", "TIK", "STAT", "INTV"))
        require(identities.map { it.code }.distinct().size == 5)
        require(identities.map { it.iconLabel }.distinct().size == 5)
        require(identities.map { it.accent }.distinct().size == 5)
        identities.forEach { identity ->
            require(identity.name == DevelopUgandaModeProfiles.forPage(identity.page).displayName)
        }
    }

    private fun fivemods12FilenamePrefixesAreStable() {
        DevelopUgandaFivemods12Identity.all().forEach { identity ->
            val stem = DevelopUgandaFivemods12Identity.prefixedStem(identity.page, "DU_TEST_TAKE")
            require(stem.startsWith("${identity.code}_")) { "Missing prefix for ${identity.page}" }
            require(DevelopUgandaFivemods12Identity.prefixedStem(identity.page, stem) == stem) {
                "Prefix was duplicated for ${identity.page}"
            }
        }
    }

    private fun fivemods12PreflightAlwaysReportsEightHonestItems() {
        DevelopUgandaCameraPage.values().forEach { mode ->
            val snapshot = DevelopUgandaFivemods12Preflight.snapshot(app, mode, log = false)
            require(snapshot.items.map { it.id } == listOf(
                "camera", "microphone", "storage", "permissions",
                "gps", "network", "battery", "temperature",
            ))
            require(snapshot.items.all { it.reason.isNotBlank() })
        }
    }

    private fun parts9And10SettingsStayModeScoped() {
        val page = DevelopUgandaAppearance.Surface.PAGE
        val accent = DevelopUgandaAppearance.Surface.ACCENT
        val before = DevelopUgandaAppearance.appliedColors(app)
        try {
            DevelopUgandaAppearance.select(app, page, page.options[1])
            DevelopUgandaAppearance.select(app, accent, accent.options[2])
            require(DevelopUgandaAppearance.resource(app, page) == page.options[1].resource)
            require(DevelopUgandaAppearance.resource(app, accent) == accent.options[2].resource)
            DevelopUgandaAppearance.setEnabled(app, page, false)
            require(DevelopUgandaAppearance.resource(app, page) == page.standard)
            require(DevelopUgandaAppearance.choice(app, page) == page.options[1])
            require(DevelopUgandaAppearance.resource(app, accent) == accent.options[2].resource)
            val mode = DevelopUgandaCameraPage.MAIN
            val profile = DevelopUgandaModeProfiles.forPage(mode)
            val baseAccent = profile.defaultChromeAccentColor
            DevelopUgandaAppearance.setModeChoice(app, mode, accent.options[1])
            require(profile.chromeAccentColor == app.getColor(accent.options[1].resource))
            require(DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.LIVE).let {
                it.chromeAccentColor == it.defaultChromeAccentColor
            })
            DevelopUgandaAppearance.setModeChoice(app, mode, null)
            require(profile.chromeAccentColor == baseAccent)
            DevelopUgandaAppearance.setTextSize(app, DevelopUgandaAppearance.TextSize.LARGE)
            DevelopUgandaAppearance.setSpacing(app, DevelopUgandaAppearance.Spacing.ROOMY)
            DevelopUgandaAppearance.setCorners(app, DevelopUgandaAppearance.Corners.SQUARE)
            require(DevelopUgandaAppearance.snapshot(app).let {
                it.textSize == DevelopUgandaAppearance.TextSize.LARGE &&
                    it.spacing == DevelopUgandaAppearance.Spacing.ROOMY &&
                    it.corners == DevelopUgandaAppearance.Corners.SQUARE
            })
            DevelopUgandaAppearance.Preset.entries.forEach { preset ->
                DevelopUgandaAppearance.applyPreset(app, preset)
                require(DevelopUgandaAppearance.Surface.entries.all { surface ->
                    DevelopUgandaAppearance.resource(app, surface) ==
                        (preset.colors[surface] ?: surface.standard)
                })
            }
        } finally {
            DevelopUgandaAppearance.reset(app)
        }
        require(DevelopUgandaAppearance.appliedColors(app) == before)

        app.getSharedPreferences("develop_uganda_parts_9_10", Context.MODE_PRIVATE)
            .edit().clear().commit()
        DevelopUgandaParts9And10Settings.setEnabled(
            app,
            DevelopUgandaCameraPage.MAIN,
            DevelopUgandaParts9And10Settings.GHOST_FRAME,
            true,
        )
        DevelopUgandaParts9And10Settings.setEnabled(
            app,
            DevelopUgandaCameraPage.LIVE,
            DevelopUgandaParts9And10Settings.GHOST_FRAME,
            false,
        )
        require(
            DevelopUgandaParts9And10Settings.enabled(
                app,
                DevelopUgandaCameraPage.MAIN,
                DevelopUgandaParts9And10Settings.GHOST_FRAME,
                false,
            ),
        )
        require(
            !DevelopUgandaParts9And10Settings.enabled(
                app,
                DevelopUgandaCameraPage.LIVE,
                DevelopUgandaParts9And10Settings.GHOST_FRAME,
                true,
            ),
        )
        require(
            !DevelopUgandaParts9And10Settings.enabled(
                app,
                DevelopUgandaCameraPage.INTERVIEW,
                DevelopUgandaParts9And10Settings.DETECTION_LEGEND,
                false,
            ),
        )
    }

    private fun ghostReferencesStayProjectScoped() {
        val first = DevelopUgandaV272FieldSoundContinuity.referenceFile(app, "SITE ALPHA")
        val second = DevelopUgandaV272FieldSoundContinuity.referenceFile(app, "SITE BRAVO")
        require(first != second)
        require(first.parentFile != second.parentFile)
        require(first.name == "reference.jpg" && second.name == "reference.jpg")
    }

    private fun measuredBandsUseOnlyInstrumentTokens() {
        require(DevelopUgandaMeasuredBand.NORMAL.color() == DevelopUgandaFivemods8Theme.content)
        require(DevelopUgandaMeasuredBand.DEGRADED.color() == DevelopUgandaFivemods8Theme.warning)
        require(DevelopUgandaMeasuredBand.CRITICAL.color() == DevelopUgandaFivemods8Theme.record)
        require(DevelopUgandaMeasuredBand.UNKNOWN.color() == DevelopUgandaFivemods8Theme.outline)
    }

    private fun cameraStatusHasOneOwnerAtLargestFontScale() {
        val previous = ParcelFileDescriptor.AutoCloseInputStream(
            uiAutomation.executeShellCommand("settings get system font_scale"),
        ).bufferedReader().use { it.readText().trim().ifBlank { "1.0" } }
        try {
            uiAutomation.executeShellCommand("settings put system font_scale 2.0").close()
            awaitFontScale(2.0f, 4_000L)
            for (destination in listOf(
                DevelopUgandaLiveActivity::class.java,
                DevelopUgandaInterviewCameraActivity::class.java,
            )) {
                val activity = startActivitySync(
                    Intent(app, destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                waitForIdleSync()
                val root = activity.findViewById<ViewGroup>(android.R.id.content)
                // Report camera startup deliberately yields one launch frame
                // before building the HUD. Wait for that bounded asynchronous
                // handoff instead of sampling the root during the 180 ms gap.
                awaitTagged(root, "f12_status_strip", 4_000L)
                val strips = findTagged(root, "f12_status_strip")
                require(strips.size == 1) { "${destination.simpleName} rendered ${strips.size} status owners" }
                val strip = strips.single() as ViewGroup
                require(findTagged(strip, "record_tally").size == 1) { "Record tally missing or duplicated" }
                require(strip.bottom <= root.height / 2) { "Status strip collides with lower truth/transport region" }
                visibleText(strip).forEach { textView ->
                    require(textView.lineCount <= 1) { "Status text wrapped: ${textView.text}" }
                    require(textView.width == 0 || textView.paint.measureText(textView.text.toString()) <=
                        textView.width - textView.paddingLeft - textView.paddingRight + 3f) {
                        "Status text truncated: ${textView.text}"
                    }
                }
                runOnMainSync { activity.finish() }
                waitForIdleSync()
            }
        } finally {
            uiAutomation.executeShellCommand("settings put system font_scale $previous").close()
            awaitFontScale(previous.toFloatOrNull() ?: 1.0f, 4_000L)
        }
    }

    private fun generalImprove3CameraSurfaceStaysMinimal() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaInterviewCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        awaitTagged(root, "fivemods_8_icon_strip", 4_000L)

        val navigator = findTagged(root, "fivemods_8_icon_strip").single()
        val navigatorBackground = navigator.background as? ColorDrawable
        require(navigatorBackground?.color == DevelopUgandaFivemods8Theme.transparent) {
            "Bottom camera navigator regained a filled background"
        }
        require(findTagged(root, "gi3_quick_rail").isEmpty()) {
            "The optional side rail returned to the default camera surface"
        }
        for (tag in listOf(
            "v237_camera_mode_row",
            "v237_camera_advanced_row",
            "v237_camera_display_row",
            "v237_camera_output_row",
            "v237_camera_director_row",
            "v237_camera_zoom_row",
            "v237_camera_exposure_row",
        )) {
            require(findTagged(root, tag).none { it.visibility == View.VISIBLE }) {
                "$tag returned as a floating camera control"
            }
        }
        require(findTagged(root, "v237_camera_tools_row").none { it.visibility == View.VISIBLE }) {
            "Settings controls returned as floating buttons over the preview"
        }
        for (tag in listOf(
            "develop_uganda_v236_field_intelligence",
            "v244_cinema_status_strip",
            "gi3_ready_chip",
            "gi3_motion_warning",
            "gi3_light_warning",
            "gi3_audio_warning",
            "gi3_thermal_warning",
        )) {
            val matches = findTagged(root, tag)
            require(matches.isEmpty() || matches.single().visibility == View.GONE) {
                "$tag is permanently covering preview"
            }
        }

        runOnMainSync { activity.finish() }
        waitForIdleSync()
    }

    private fun generalImprove4RecordControlsAndGuidesStayProfessional() {
        app.duSharedPreferences("develop_uganda_general_improve_4", Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.duSharedPreferences("develop_uganda_report_camera_v281_interview", Context.MODE_PRIVATE)
            .edit().putBoolean("guides", true).commit()
        app.duSharedPreferences("develop_uganda_v257_record_core_motion", Context.MODE_PRIVATE)
            .edit().putBoolean("record_ready_pulse", true).commit()
        app.duSharedPreferences("develop_uganda_v259_smart_shoot_media", Context.MODE_PRIVATE)
            .edit().putBoolean("horizon_assist", true).commit()
        app.duSharedPreferences("develop_uganda_v261_director_monitor", Context.MODE_PRIVATE)
            .edit().putBoolean("frame_guides", true).commit()
        app.duSharedPreferences(DevelopUgandaV273MotionShotControl.PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("horizon_assist", true).putBoolean("movement_coach", true).commit()
        app.duSharedPreferences("develop_uganda_broadcast_camera_chrome_interview", Context.MODE_PRIVATE)
            .edit().putBoolean("guides", true).commit()
        DevelopUgandaParts9And10Settings.setEnabled(
            app,
            DevelopUgandaCameraPage.INTERVIEW,
            DevelopUgandaParts9And10Settings.ARTIFICIAL_HORIZON,
            true,
        )

        val activity = startActivitySync(
            Intent(app, DevelopUgandaInterviewCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        SystemClock.sleep(900L)
        waitForIdleSync()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)

        val lut = findTagged(root, "develop_uganda_v235_live_grade_panel").single()
        require(lut.visibility == View.VISIBLE) { "LUT control was not restored" }
        val settings = findTagged(root, "gi5_camera_settings").single() as TextView
        require(settings.text.toString().contains("SETTINGS") &&
            (settings.parent as? View)?.visibility == View.GONE) {
            "Settings route was deleted instead of moved off the preview"
        }

        val shortcut = findTagged(root, "camera_mode_settings").single()
        require(shortcut.isShown && shortcut.isClickable)
        require((shortcut as TextView).currentTextColor == android.graphics.Color.WHITE)
        require(androidx.core.graphics.ColorUtils.calculateContrast(
            app.getColor(R.color.du_content_dim), app.getColor(R.color.du_surface_raised)) >= 4.5)
        require(DevelopUgandaAppearance.corners(app) == DevelopUgandaAppearance.Corners.SOFT)
        val ripple = shortcut.background as android.graphics.drawable.RippleDrawable
        val states = ripple.getDrawable(0) as android.graphics.drawable.StateListDrawable
        val shape = states.current as android.graphics.drawable.GradientDrawable
        require(android.graphics.Color.alpha(requireNotNull(shape.color).defaultColor) == 0)
        // Soft corners follow the chosen preset or the operator's radius override.
        val expectedRadius = InterfaceSkin.active(app).corners * app.resources.displayMetrics.density
        require(kotlin.math.abs(shape.cornerRadius - expectedRadius) <= 1f) {
            "Interview settings radius ${shape.cornerRadius}px, expected ${expectedRadius}px"
        }
        val bounds = android.graphics.Rect()
        require(shortcut.getGlobalVisibleRect(bounds))
        runOnMainSync {
            val decor = activity.window.decorView
            val point = IntArray(2)
            val origin = IntArray(2)
            shortcut.getLocationOnScreen(point)
            decor.getLocationOnScreen(origin)
            val down = SystemClock.uptimeMillis()
            for (action in listOf(android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP)) {
                val event = android.view.MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                    point[0] - origin[0] + shortcut.width / 2f,
                    point[1] - origin[1] + shortcut.height / 2f, 0)
                try { require(decor.dispatchTouchEvent(event)) } finally { event.recycle() }
            }
        }
        waitForIdleSync()
        runOnMainSync {
            val windows = android.view.inspector.WindowInspector.getGlobalWindowViews()
            val dialog = windows.lastOrNull { window ->
                val views = arrayListOf<View>()
                window.findViewsWithText(views, "Open last graph video", View.FIND_VIEWS_WITH_TEXT)
                views.any { it.isShown }
            }
            require(dialog != null) { "Tap did not open the graph video menu. Windows: " +
                windows.joinToString { w -> (w as? ViewGroup)?.let { visibleText(it).take(12).joinToString { tv -> tv.text.toString() } } ?: w.toString() } }
            val menu = dialog.findViewById<android.widget.ListView>(android.R.id.list)
                ?: (dialog as ViewGroup).let { window ->
                    fun listIn(view: View): android.widget.ListView? {
                        if (view is android.widget.ListView) return view
                        if (view is ViewGroup) for (i in 0 until view.childCount) listIn(view.getChildAt(i))?.let { return it }
                        return null
                    }
                    listIn(window)
                }
            requireNotNull(menu)
            val entries = (0 until menu.count).map { menu.getItemAtPosition(it).toString() }
            require(entries == listOf("Focus and framing", "Readings and graphs", "Preview layout",
                "Open last graph video", "More settings", "Speaker and answer marks", "Replay last interview", "Interview Intelligence")) {
                "Interview settings lost an existing route or a new replay control: $entries"
            }
            dialog.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_BACK))
            dialog.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_BACK))
        }
        waitForIdleSync()
        val actionRow = findTagged(root, "v237_camera_action_row").single() as ViewGroup
        require(actionRow.childCount == 1) {
            "Lens/Light controls returned beside Record: ${actionRow.childCount} action-row children"
        }
        require(findTagged(root, "gi4_detached_lens_control").isEmpty())
        require(findTagged(root, "gi4_detached_light_control").isEmpty())
        val record = findTagged(root, "gi4_professional_record_tally").single()
        require(kotlin.math.abs(record.width - record.height) <= 2) {
            "Record tally is not circular/square: ${record.width}x${record.height}"
        }
        require(record.contentDescription?.contains("record", ignoreCase = true) == true)

        for (tag in listOf(
            "gi4_primary_guides",
            "gi4_retired_field_safe_frame",
            "v273_motion_guide",
            "gi4_artificial_horizon",
            "gi4_optional_broadcast_guides",
        )) {
            val views = findTagged(root, tag)
            require(views.isEmpty() || views.single().visibility == View.GONE) {
                "$tag was not removed from the default viewfinder"
            }
        }

        require(!app.duSharedPreferences("develop_uganda_report_camera_v281_interview", Context.MODE_PRIVATE)
            .getBoolean("guides", true))
        require(!app.duSharedPreferences("develop_uganda_v261_director_monitor", Context.MODE_PRIVATE)
            .getBoolean("frame_guides", true))
        require(!app.duSharedPreferences(DevelopUgandaV273MotionShotControl.PREFS, Context.MODE_PRIVATE)
            .getBoolean("horizon_assist", true))

        runOnMainSync { activity.finish() }
        waitForIdleSync()
    }

    private fun mainShutterSavesThreeSeparatePhotos() {
        val a=startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaAllProCameraActivity
        try {
            val root=a.findViewById<ViewGroup>(android.R.id.content)
            val shutter=awaitTagged(root,"gi4_professional_record_tally",4000)
            runOnMainSync {
                fun select(name: String, value: String) {
                    val dial=a.proDials(3).first { it.name==name }
                    dial.apply!!.invoke(dial.values.indexOf(value))
                }
                select("Capture mode","PHOTO"); select("Photo burst","3")
            }
            val deadline=SystemClock.uptimeMillis()+20_000
            var pressed = false
            var diagnostic = ""
            while (!pressed && SystemClock.uptimeMillis() < deadline) {
                runOnMainSync {
                    diagnostic = a.mainPhotoStatus()
                    if (a.mainPhotoReady()) pressed = shutter.performClick()
                }
                if (!pressed) SystemClock.sleep(150)
            }
            require(pressed) { "Still capture did not become ready: $diagnostic" }
            val limit=SystemClock.uptimeMillis()+25_000
            var photos=emptyList<android.net.Uri>()
            while(photos.size<3 && SystemClock.uptimeMillis()<limit) {
                SystemClock.sleep(200)
                runOnMainSync { photos=a.lastMainPhotos(); diagnostic=a.mainPhotoStatus() }
            }
            require(photos.distinct().size==3) { "One press saved ${photos.size} JPEG files: $diagnostic" }
            for (uri in photos) {
                app.contentResolver.openInputStream(uri)!!.use {
                    val o=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    android.graphics.BitmapFactory.decodeStream(it,null,o)
                    require(o.outWidth>0 && o.outHeight>0 && o.outMimeType=="image/jpeg")
                }
            }
            runOnMainSync { a.viewfinderDials(5).first { it.name=="Review last take" }.open!!.invoke() }
            val review=awaitTagged(root,"studio_review",4000)
            require(review.isShown)
            runOnMainSync { a.onBackPressedDispatcher.onBackPressed() }
        } finally { runOnMainSync { a.finish() }; waitForIdleSync() }
    }

    private fun studioShortcutsPersistPerCamera() {
        val prefs=app.duSharedPreferences("camera_shortcuts",Context.MODE_PRIVATE)
        val previous=prefs.all.mapValues { it.value.toString() }
        prefs.edit().clear().commit()
        fun onUi(work:()->Unit) {
            var fail:Throwable?=null
            runOnMainSync { try { work() } catch(e:Throwable) { fail=e } }
            fail?.let { throw it }
        }
        fun open(type:Class<out DevelopUgandaCameraActivity>) =
            startActivitySync(Intent(app,type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
        fun finish(a:DevelopUgandaCameraActivity) { onUi { a.finish() }; waitForIdleSync() }
        fun window(tag:String):View = android.view.inspector.WindowInspector.getGlobalWindowViews().mapNotNull {
            it.findViewWithTag<View>(tag)
        }.first()
        try {
            val main=open(DevelopUgandaAllProCameraActivity::class.java)
            try {
                val root=main.findViewById<ViewGroup>(android.R.id.content)
                val toolbar=awaitTagged(root,"viewfinder_controls",5000) as ViewfinderControls
                val all=awaitTagged(root,"camera_mode_settings",5000)
                onUi { all.performClick() }
                waitForIdleSync()
                onUi {
                    window("edit_studio_pins").performClick()
                    window("pin_Movie audio").performClick()
                    window("pin_Exposure compensation").performClick()
                    require(prefs.getString("MAIN","")!!.contains("Movie audio"))
                    require(!prefs.getString("MAIN","")!!.contains("Exposure compensation"))
                }
                onUi { window("edit_studio_pins").rootView.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.KEYCODE_BACK))
                    window("edit_studio_pins").rootView.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,android.view.KeyEvent.KEYCODE_BACK)) }
                waitForIdleSync()
                onUi {
                    toolbar.toggleClean()
                    require(root.findViewWithTag<View>("studio_show_controls").isShown)
                    root.findViewWithTag<View>("studio_show_controls").performClick()
                    require(root.findViewWithTag<View>("studio_show_controls")==null)
                    main.openStudioAudio()
                    require(root.findViewWithTag<View>("quick_choice_1").performClick())
                    require(main.studioReadings()["Movie audio"]=="Muted")
                    root.findViewWithTag<View>("quick_choice_0").performClick()
                    val moves=main.viewfinderDials(5)
                    moves.first { it.name=="Move curve" }.apply!!.invoke(0)
                    require(main.viewfinderDials(5).first { it.name=="Move curve" }.value=="Linear")
                }
                // Exercise the real CameraX zoom path when the emulator exposes variable zoom.
                var endpoint:String?=null
                onUi {
                    val d=main.viewfinderDials(5)
                    val mark=d.first { it.name=="Zoom point B" }
                    val at=mark.values.indexOf("2.00×")
                    if (at>=0 && mark.values.size>1) {
                        mark.apply!!.invoke(at)
                        d.first { it.name=="Zoom move duration" }.apply!!.invoke(0)
                        d.first { it.name=="Run zoom A → B" }.open!!.invoke()
                        endpoint="2.0×"
                    }
                }
                if(endpoint!=null) {
                    val until=SystemClock.uptimeMillis()+4500
                    var reading=""
                    while(reading!=endpoint && SystemClock.uptimeMillis()<until) {
                        SystemClock.sleep(120); onUi { reading=main.studioReadings()["Zoom"].orEmpty() }
                    }
                    require(reading==endpoint) { "Zoom ended at $reading instead of $endpoint" }
                }
            } finally { finish(main) }
            val again=open(DevelopUgandaAllProCameraActivity::class.java)
            try {
                val root=again.findViewById<ViewGroup>(android.R.id.content)
                val controls=awaitTagged(root,"viewfinder_controls",5000)
                val settings=awaitTagged(root,"camera_mode_settings",5000)
                onUi { require(!controls.isShown); settings.performClick() }; waitForIdleSync()
                val shutter=window("quick_Shutter speed") as android.widget.Button
                require(shutter.text.toString().contains("\n"))
                require(android.view.inspector.WindowInspector.getGlobalWindowViews().none { it.findViewWithTag<View>("quick_Exposure compensation") != null })
            } finally { finish(again) }
            val tik=open(DevelopUgandaTikTokCameraActivity::class.java)
            try {
                val root=tik.findViewById<ViewGroup>(android.R.id.content)
                val gear=awaitTagged(root,"camera_mode_settings",5000)
                onUi { gear.performClick() }; waitForIdleSync()
                onUi { require(window("quick_Exposure compensation").isShown) }
                onUi {
                    val flower=tik.viewfinderDials(3).first { it.name=="Flower colour" }
                    val old=flower.index
                    flower.apply!!.invoke(1)
                    require(tik.studioLookDescription().contains("Original · natural"))
                    if(android.os.Build.VERSION.SDK_INT>=33) {
                        require(tik.studioLookDescription().startsWith("Preview · flower"))
                        flower.apply!!.invoke(2)
                        require(tik.studioLookDescription().startsWith("Preview only · flower"))
                        require(!tik.duSharedPreferences("tiktok_picture",Context.MODE_PRIVATE).getBoolean("flower_colour",true))
                    }
                    flower.apply!!.invoke(old)
                }
            } finally { finish(tik) }
        } finally {
            val edit=prefs.edit().clear(); previous.forEach { (key,value)->edit.putString(key,value) }; edit.commit()
        }
    }

    private fun mainExposureScaleTracksAndFades() {
        val camera = startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
        val prefs = app.duSharedPreferences("camera_shortcuts", Context.MODE_PRIVATE)
        val formerSide = prefs.all["main_ev_left"] as? Boolean
        fun ui(work: () -> Unit) {
            var failure: Throwable? = null
            runOnMainSync { try { work() } catch (t: Throwable) { failure = t } }
            failure?.let { throw it }
        }
        fun gesture(view: View, action: Int, y: Float) {
            val now = SystemClock.uptimeMillis()
            val event = android.view.MotionEvent.obtain(now, now, action, view.width / 2f, y, 0)
            try { require(view.dispatchTouchEvent(event)) } finally { event.recycle() }
        }
        try {
            val root = camera.findViewById<ViewGroup>(android.R.id.content)
            val gear = awaitTagged(root, "camera_mode_settings", 5000)
            // The API 35 virtual camera can have a fixed [0,0] EV range. Exercise
            // touch mapping and dismissal with a known one-third-stop lens in either case.
            val changes = mutableListOf<Int>()
            lateinit var ruler: MainExposureScale
            ui {
                val host = camera.studioRoot()
                ruler = MainExposureScale(camera, -3..3, 1f/3f, 0, true, {}, { changes.add(it); true }, { host.removeView(ruler) })
                host.addView(ruler, FrameLayout.LayoutParams(90, 250))
            }
            waitForIdleSync()
            ui {
                val pad = minOf(ruler.height * .20f, 22f * camera.resources.displayMetrics.density)
                gesture(ruler, android.view.MotionEvent.ACTION_DOWN, ruler.height / 2f)
                gesture(ruler, android.view.MotionEvent.ACTION_MOVE, pad + (ruler.height - 2*pad) / 6f)
                require(changes.last() == 2 && ruler.contentDescription.contains("+0.7")) { "Third-stop drag did not apply before release" }
                gesture(ruler, android.view.MotionEvent.ACTION_MOVE, ruler.height / 2f)
                require(changes.last() == 0)
                gesture(ruler, android.view.MotionEvent.ACTION_UP, ruler.height / 2f)
            }
            val deadline = SystemClock.uptimeMillis() + 2200
            while (ruler.isAttachedToWindow && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(50)
            require(!ruler.isAttachedToWindow) { "Scale did not disappear after release" }

            prefs.edit().putBoolean("main_ev_left", false).commit()
            ui { gear.performClick() }; waitForIdleSync()
            ui {
                val dialog = android.view.inspector.WindowInspector.getGlobalWindowViews().first { it.findViewWithTag<View>("main_ev_side") != null }
                dialog.findViewWithTag<View>("main_ev_side").performClick()
                require(prefs.getBoolean("main_ev_left", false))
                dialog.findViewWithTag<View>("setting_Exposure compensation").performClick()
            }
            waitForIdleSync()
            var expectedIndex: Int? = null
            ui {
                val dial = camera.mainEvDial()
                val scale = root.findViewWithTag<View>("main_ev_scale")
                if (dial == null) {
                    require(scale == null) { "Fixed or unavailable lens claimed EV support" }
                } else {
                    requireNotNull(scale)
                    val rect = Rect(); val record = Rect()
                    require(scale.getGlobalVisibleRect(rect) && root.findViewWithTag<View>("gi4_professional_record_tally").getGlobalVisibleRect(record))
                    require(rect.centerX() < root.width / 2 && !Rect.intersects(rect, record))
                    val info = scale.createAccessibilityNodeInfo()
                    require(info.rangeInfo.min == dial.indices.first * dial.step && info.rangeInfo.max == dial.indices.last * dial.step)
                    val target = if (dial.index < dial.indices.last) dial.index + 1 else dial.index - 1
                    val args = Bundle().apply { putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, target * dial.step) }
                    require(scale.performAccessibilityAction(android.R.id.accessibilityActionSetProgress, args))
                    expectedIndex = target
                }
            }
            expectedIndex?.let { expected ->
                var observed: Int? = null
                val until = SystemClock.uptimeMillis() + 4000
                while (observed != expected && SystemClock.uptimeMillis() < until) {
                    SystemClock.sleep(75)
                    ui { observed = camera.mainEvDial()?.index }
                }
                require(observed == expected) { "Lens reported EV index $observed after requesting $expected" }
            }
        } finally {
            prefs.edit().also { if (formerSide == null) it.remove("main_ev_left") else it.putBoolean("main_ev_left", formerSide) }.commit()
            ui { camera.finish() }; waitForIdleSync()
        }
    }

    private fun imagingStillMeasurements() {
        fun gray(n:Int)=android.graphics.Color.rgb(n,n,n)
        fun bitmap(n:Int)=android.graphics.Bitmap.createBitmap(32,32,android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(gray(n)) }
        val dark=bitmap(24);val middle=bitmap(150);val white=bitmap(222);val flat=bitmap(128)
        val one=LabStill.render(ImagingMode.UV,listOf(dark,white),100)
        require(one.getPixel(10,10)==android.graphics.Color.rgb(222,0,222))
        val normal=LabStill.render(ImagingMode.SURFACE,listOf(middle,middle,middle),0)
        require(normal.getPixel(15,15)==android.graphics.Color.rgb(128,128,255))
        val reflection=LabStill.render(ImagingMode.GLASS,listOf(white,dark),100)
        require(reflection.getPixel(10,10)==gray(24))
        val fusion=LabStill.render(ImagingMode.HDR,listOf(dark,white,middle),100)
        require(android.graphics.Color.red(fusion.getPixel(9,9)) in 146..154)
        val impulse=bitmap(128);impulse.setPixel(16,16,gray(255))
        val field=LabStill.render(ImagingMode.HOLOGRAM,listOf(impulse,flat),50)
        require(field.getPixel(16,16)==gray(255) && field.getPixel(14,16)==gray(0))
        val propagated=LabStill.render(ImagingMode.HOLOGRAM,listOf(impulse,flat),52)
        require((0 until 32).any { it!=16 && android.graphics.Color.red(propagated.getPixel(it,16))>8 })
        listOf(dark,middle,white,flat,one,normal,reflection,fusion,impulse,field,propagated).forEach { it.recycle() }
        val rand=java.util.Random(9)
        val ref=IntArray(64*64){rand.nextInt(170)+35}
        val move=ref.copyOf()
        for(y in 23..41) for(x in 23..41) move[y*64+x+2]=ref[y*64+x]
        val d=LabMotion.measure(ref,move,64,64,.5f,.5f)
        require(kotlin.math.abs(d.first-2f/64)<.001 && d.second==0f) { "Unexpected subject offset $d" }
    }

    private fun imagingVideoExports() {
        val source=java.io.File.createTempFile("lab-test-", ".mp4",app.cacheDir)
        context.assets.open("time-motion-test.mp4").use { input->source.outputStream().use { input.copyTo(it) } }
        val uri=android.net.Uri.fromFile(source)
        try {
            val offsets=LabMotion.analyse(app,uri,.5f,.5f){}
            require(offsets.size>=12)
            for(mode in listOf(ImagingMode.MOTION,ImagingMode.LIGHT,ImagingMode.NIGHT)) {
                val dest=java.io.File.createTempFile("lab-test-out-", ".mp4",app.cacheDir)
                try {
                    val latch=java.util.concurrent.CountDownLatch(1)
                    var problem:Throwable?=null
                    runOnMainSync {
                        try {
                            val item=androidx.media3.transformer.EditedMediaItem.Builder(androidx.media3.common.MediaItem.fromUri(uri))
                                .setEffects(androidx.media3.transformer.Effects(emptyList(),listOf(LabVideoEffect(mode,80,.5f,.5f,offsets)))).build()
                            androidx.media3.transformer.Transformer.Builder(app).addListener(object:androidx.media3.transformer.Transformer.Listener {
                                override fun onCompleted(composition:androidx.media3.transformer.Composition,result:androidx.media3.transformer.ExportResult){latch.countDown()}
                                override fun onError(composition:androidx.media3.transformer.Composition,result:androidx.media3.transformer.ExportResult,exception:androidx.media3.transformer.ExportException){problem=exception;latch.countDown()}
                            }).build().start(item,dest.absolutePath)
                        } catch(e:Throwable){problem=e;latch.countDown()}
                    }
                    require(latch.await(22,java.util.concurrent.TimeUnit.SECONDS)) { "$mode timed out" }
                    problem?.let {throw it}
                    val reader=android.media.MediaMetadataRetriever()
                    try {
                        reader.setDataSource(dest.absolutePath)
                        require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                        require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() in 1850..2200)
                        requireNotNull(reader.getFrameAtTime(600000,android.media.MediaMetadataRetriever.OPTION_CLOSEST)).recycle()
                    } finally { reader.release() }
                } finally { dest.delete() }
            }
        } finally { source.delete() }
    }

    private fun viewfinderSettingsOpenOnBothCameras() {
        fun onUi(action: () -> Unit) {
            var failure: Throwable? = null
            runOnMainSync { try { action() } catch (t: Throwable) { failure = t } }
            failure?.let { throw it }
        }
        for (type in listOf(DevelopUgandaAllProCameraActivity::class.java, DevelopUgandaTikTokCameraActivity::class.java)) {
            val camera = startActivitySync(Intent(app, type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
            try {
                val root = camera.findViewById<ViewGroup>(android.R.id.content)
                val control = awaitTagged(root, "viewfinder_controls", 5000)
                val all = awaitTagged(root, "camera_mode_settings", 5000)
                require(!control.isShown && findTagged(root,"quick_all").isEmpty() && findTagged(root,"quick_next").isEmpty())
                val record = awaitTagged(root, "gi4_professional_record_tally", 5000)
                val isTikTok = type == DevelopUgandaTikTokCameraActivity::class.java
                val bound = android.graphics.Rect()
                val shutter = android.graphics.Rect()
                fun touch(view: View) {
                    require(view.getGlobalVisibleRect(bound) && record.getGlobalVisibleRect(shutter))
                    require(!android.graphics.Rect.intersects(bound, shutter)) { "Setting overlaps Record" }
                    val min = (48 * app.resources.displayMetrics.density + .5f).toInt()
                    require(bound.height() >= min && bound.width() >= min) { "Clipped ${view.tag}: visible $bound, laid out ${view.width}×${view.height}, minimum $min" }
                    val decor = camera.window.decorView
                    val location = IntArray(2).also(decor::getLocationOnScreen)
                    val p = IntArray(2).also(view::getLocationOnScreen)
                    val now = SystemClock.uptimeMillis()
                    for (action in listOf(android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP)) {
                        val e = android.view.MotionEvent.obtain(now, SystemClock.uptimeMillis(), action,
                            p[0] - location[0] + view.width / 2f, p[1] - location[1] + view.height / 2f, 0)
                        try { require(decor.dispatchTouchEvent(e)) } finally { e.recycle() }
                    }
                }
                onUi { touch(all) }
                waitForIdleSync()
                val key = if (isTikTok) "Flower colour" else "Zebra threshold"
                onUi {
                    val window = android.view.inspector.WindowInspector.getGlobalWindowViews()
                        .first { it.findViewWithTag<View>("quick_search") != null }
                    require(window.findViewWithTag<View>("open_imaging_lab") != null)
                    window.findViewWithTag<android.widget.EditText>("quick_search").setText(key)
                    require(window.findViewWithTag<View>("setting_$key").performClick())
                }
                waitForIdleSync()
                val choice = awaitTagged(root, if (isTikTok) "quick_choice_1" else "quick_step_1", 3000)
                var old = 0
                onUi {
                    old = camera.viewfinderDials(3).first { it.name == key }.index
                    touch(choice)
                }
                // View posts its click after ACTION_UP. Read the persisted value on a later UI turn.
                waitForIdleSync()
                onUi {
                    val dial = camera.viewfinderDials(3).first { it.name == key }
                    require(dial.index == if (isTikTok) 1 else old + 1) { "$key did not change after a touch (was $old, now ${dial.index}, lens ${camera.irisLensKey()})" }
                    if (isTikTok) {
                        require(camera.duSharedPreferences("tiktok_picture", Context.MODE_PRIVATE).getBoolean("flower_colour", false))
                    }
                }
                waitForIdleSync()
                onUi { camera.onBackPressedDispatcher.onBackPressed(); require(!control.isShown) }; waitForIdleSync()
                val shot = requireNotNull(uiAutomation.takeScreenshot())
                val name = if (isTikTok) "TikTok-Camera-Controls.png" else "Main-Camera-Controls.png"
                // Gradle removes the debug app after instrumentation. Publish the test image
                // to shared Pictures so the workflow can collect it after that uninstall.
                val images = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                val fields = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/develop.uganda")
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val image = requireNotNull(camera.contentResolver.insert(images, fields))
                try {
                    requireNotNull(camera.contentResolver.openOutputStream(image)).use {
                        require(shot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
                    }
                    fields.clear()
                    fields.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                    require(camera.contentResolver.update(image, fields, null, null) == 1)
                } catch (error: Throwable) {
                    camera.contentResolver.delete(image, null, null)
                    throw error
                } finally { shot.recycle() }
                onUi {
                    camera.viewfinderDials(3).first { it.name == key }.apply!!.invoke(old)
                }
                require(!camera.isFinishing && findTagged(root, "quick_done").isEmpty())
                val labMonitor=addMonitor(ImagingLabActivity::class.java.name,null,false)
                var activity:android.app.Activity?=null
                try {
                    onUi { all.performClick() };waitForIdleSync()
                    onUi {
                        val window=android.view.inspector.WindowInspector.getGlobalWindowViews()
                            .first { it.findViewWithTag<View>("quick_search") != null }
                        val term=if(isTikTok) "UV" else "HDR"
                        val tool=if(isTikTok) ImagingMode.UV else ImagingMode.HDR
                        window.findViewWithTag<android.widget.EditText>("quick_search").setText(term)
                        require(findViews(window,android.widget.Button::class.java).first { it.text==tool.title }.performClick())
                    }
                    activity=requireNotNull(waitForMonitorWithTimeout(labMonitor,4500))
                    val screen=activity.findViewById<android.view.ViewGroup>(android.R.id.content)
                    val title=(awaitTagged(screen,"lab_mode",3500) as android.widget.Button).text.toString()
                    require(title.contains(if(isTikTok) ImagingMode.UV.title else ImagingMode.HDR.title))
                } finally { removeMonitor(labMonitor);onUi {activity?.finish()};waitForIdleSync() }

            } finally { onUi { camera.finish() }; waitForIdleSync() }
        }
    }

    private fun mainAdjustmentDialsReachCaptureSettings() {
        require(MainExposureMeter.nextIso(400,112,112,50,800)==400)
        require(MainExposureMeter.nextIso(790,42,112,50,800)==800)
        require(MainExposureMeter.nextIso(400,210,112,50,800)<400)
        val sample=android.graphics.Bitmap.createBitmap(40,40,android.graphics.Bitmap.Config.ARGB_8888)
        sample.eraseColor(android.graphics.Color.WHITE)
        for(y in 14..26) for(x in 14..26) sample.setPixel(x,y,android.graphics.Color.BLACK)
        require(MainExposureMeter.luminance(sample,"Tap spot",.5f,.5f)<10)
        require(MainExposureMeter.luminance(sample,"Highlights",.5f,.5f)>240)
        sample.recycle()
        val model = MainSensorControls()
        model.angle = 180
        require(model.shutter(30) in 16_666_665L..16_666_667L)
        model.angle = 90
        require(model.shutter(30) in 8_333_332L..8_333_334L)
        val neutral = model.tonePoints(16)
        model.shadows = 15
        val lifted = model.tonePoints(16)
        require(lifted[1] > neutral[1] && lifted[31] == 1f)
        require((1 until 16).all { lifted[2*it+1] >= lifted[2*it-1] })
        val a = startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaAllProCameraActivity
        try {
            val root = a.findViewById<ViewGroup>(android.R.id.content)
            val q = awaitTagged(root,"v287_main_q_button",4000)
            runOnMainSync { q.performClick() }
            MainCameraAdjustments.groups.indices.forEach { awaitTagged(root,"main_adjustments_$it",4000) }
            runOnMainSync {
                val lens = a.proDials(1)
                require(lens.any { it.name == "Manual focus distance" })
                if (a.irisStops().size <= 1) require(a.proDials(0).none { it.name == "Aperture" && it.apply != null })
                fun row(name: String) = a.proDials(3).first { it.name == name }
                val timer=row("Photo timer")
                timer.apply!!.invoke(timer.values.indexOf("2 s"))
                require(row("Photo timer").value == "2 s")
                val scope=row("Histogram or vectorscope")
                scope.apply!!.invoke(scope.values.indexOf("Vectorscope"))
                require(row("Histogram or vectorscope").value == "Vectorscope")
                row("Histogram or vectorscope").apply!!.invoke(0)
                val zebra=row("Zebra threshold")
                zebra.apply!!.invoke(zebra.values.indexOf("80%"))
                require(row("Zebra threshold").value == "80%")
            }
        } finally { runOnMainSync { a.finish() }; waitForIdleSync() }
    }

    private fun mainCameraHasMeasuredHybridQuickControl() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaAllProCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ) as DevelopUgandaAllProCameraActivity
        waitForIdleSync()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        awaitTagged(root, "f12_status_strip", 4_000L)

        val q = awaitTagged(root, "v287_main_q_button", 4_000L) as TextView
        require(q.visibility == View.VISIBLE && q.text.toString().lineSequence().first() == "Q Main") {
            "MAIN Q control is missing from the clean viewfinder"
        }
        require(findTagged(root, "develop_uganda_v235_live_grade_panel").single().visibility == View.VISIBLE)
        require(findTagged(root, "v287_main_q_button").size == 1) {
            "MAIN camera has more than one Q/settings owner"
        }
        require(findTagged(root, "v237_camera_mode_row").none { it.visibility == View.VISIBLE }) {
            "Legacy camera button rows returned with the Q control"
        }

        runOnMainSync { q.performClick() }
        awaitTagged(root, "v287_hybrid_quick_control", 4_000L)
        val drawer = awaitTagged(root, "v242_settings_drawer", 4_000L)
        val deadline = SystemClock.uptimeMillis() + 2_000L
        while (drawer.visibility != View.VISIBLE && SystemClock.uptimeMillis() < deadline) {
            waitForIdleSync()
            SystemClock.sleep(50L)
        }
        require(drawer.visibility == View.VISIBLE) { "MAIN Q panel did not open" }

        val tag = awaitTagged(root, "qmain_state_Microphone meter", 4_000L) as QMainStateTag
        val toggle = tag.parent as View
        val initial = activity.v254AudioMeterEnabled()
        val preferences = StudioCardStyle.prefs(activity)
        val before = preferences.getString("badge", null)
        fun verifyBadge(expected: Boolean) {
            val info = toggle.createAccessibilityNodeInfo()
            require(info.isCheckable && info.isChecked == expected)
            val word = if (expected) "On" else "Off"
            require(androidx.core.view.ViewCompat.getStateDescription(toggle).toString() == word)
            require(findViews(tag, TextView::class.java).any { it.text.toString().endsWith(word) })
            val indicator = findViews(tag, androidx.appcompat.widget.SwitchCompat::class.java).single()
            require(indicator.isChecked == expected)
            require((tag.control.visibility == View.VISIBLE) == (StudioCardStyle.badge(activity) == StudioCardStyle.Badge.TACTILE))
            require((indicator.visibility == View.VISIBLE) == (StudioCardStyle.badge(activity) == StudioCardStyle.Badge.TRACK))
        }
        var checked: Result<Unit>? = null
        try {
            runOnMainSync {
                checked = runCatching {
                    for (style in StudioCardStyle.Badge.entries) {
                        preferences.edit().putString("badge", style.name).apply()
                        require(toggle.performClick())
                        verifyBadge(!initial)
                        require(toggle.performClick())
                        verifyBadge(initial)
                    }
                    preferences.edit().putString("badge", StudioCardStyle.Badge.TACTILE.name).apply()
                    if (activity.v254AudioMeterEnabled()) { toggle.performClick(); toggle.performClick() } else toggle.performClick()
                    verifyBadge(true)
                }
            }
            requireNotNull(checked).getOrThrow()
            saveWorkflowScreenshot(this, activity, "QMainTags")
        } finally {
            runOnMainSync {
                preferences.edit().putString("badge", before).apply()
                if (activity.v254AudioMeterEnabled() != initial) toggle.performClick()
            }
        }

        val console = awaitTagged(root, "v288_main_camera_console", 4_000L) as TextView
        require(console.text.toString().contains("TV ") && console.text.toString().contains("AF ")) {
            "Measured exposure/focus console is missing from MAIN Q"
        }

        require(findViews(root, TextView::class.java).any { it.text.toString().contains("Tool 11 • Physical Iris") })
        runOnMainSync {
            val stops = activity.irisStops()
            require(stops == stops.distinct().sorted() && stops.all { it > 0f && it.isFinite() })
            val status = activity.irisSummary()
            if (stops.size == 1) require(status.startsWith("FIXED"))
            if (stops.size > 1 && !activity.irisWritable()) require(status == "READ ONLY")
            require(activity.irisFrameConfirms(2.8f, 2.8f, 2.8f, true, 102L, 100L))
            require(!activity.irisFrameConfirms(2.8f, 2.8f, 2.8f, true, 99L, 100L))
            require(!activity.irisFrameConfirms(2.8f, 1.8f, 2.8f, true, 102L, 100L))
            require(!activity.irisFrameConfirms(2.8f, 2.8f, null, true, 102L, 100L))
            require(!activity.irisFrameConfirms(2.8f, 2.8f, 2.8f, false, 102L, 100L))
            val invalid = activity.selectIris(-9f)
            require(invalid.contains("does not offer") || invalid.contains("starting"))
        }
        val capability = activity.v287CameraCapabilitySummary()
        require(capability.contains("PHONE CAMERA")) { "Capability truth did not identify phone hardware" }
        require(capability.contains("PRE-RECORD UNAVAILABLE")) {
            "Unsupported pre-record was presented as available"
        }
        val lens = activity.v288ActiveLensSummary()
        require(lens.contains("ACTIVE PHONE LENS")) { "Active phone lens truth is missing" }
        require(!lens.contains("SONY α7 V") && !lens.contains("EOS R5")) {
            "Reference-camera lens hardware was falsely claimed"
        }

        var saved = ""
        var applied = ""
        runOnMainSync {
            saved = activity.v260SaveCameraPreset("M3")
            applied = activity.v260ApplyCameraPreset("M3")
        }
        require(saved.contains("M3 SAVED"))
        require(applied.contains("M3 APPLIED"))
        require(findViews(root, TextView::class.java).any { it.text.toString().startsWith("Tool 12") })
        val side = 96
        val gray = IntArray(side * side) { index ->
            val level = if ((index % side / 7 + index / side / 8) % 2 == 0) 40 else 220
            android.graphics.Color.rgb(level, level, level)
        }
        val neutral = FringeCorrection.Source(side, side, gray)
        val displaced = IntArray(gray.size) { i ->
            val x = i % side
            val y = i / side
            android.graphics.Color.rgb(neutral.sample(x,y,2.5,16), gray[i] and 255, neutral.sample(x,y,-2.0,0))
        }
        val scene = FringeCorrection.Source(side, side, displaced)
        val fit = requireNotNull(scene.estimate())
        require(fit.first < 0 && fit.second > 0)
        fun error(pixels: IntArray): Int = pixels.sumOf { pixel ->
            val g = android.graphics.Color.green(pixel)
            kotlin.math.abs(android.graphics.Color.red(pixel) - g) + kotlin.math.abs(android.graphics.Color.blue(pixel) - g)
        }
        val corrected = FringeCorrection.Source.from(scene.render(fit.first, fit.second))
        require(error(corrected.pixels) < error(displaced))
        require(FringeCorrection.Source.from(scene.render(0.0, 0.0)).pixels.contentEquals(displaced))
        require(FringeCorrection.Source(side, side, IntArray(gray.size)).estimate() == null)

        runOnMainSync {
            val use = findViews(root, TextView::class.java).first { it.text.toString() == "USE ON CAMERA" }
            use.performClick()
        }
        val irisBar = awaitTagged(root, "du_iris_preview_controls", 4_000L) as ViewGroup
        val hide = findViews(irisBar, TextView::class.java).first { it.contentDescription == "Hide Tool 11 controls" }
        runOnMainSync { hide.performClick() }
        require(findTagged(root, "du_iris_preview_controls").isEmpty())


        runOnMainSync { activity.finish() }
        waitForIdleSync()
    }

    private fun cameraOwnsTheFirstVisibleFrame() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaInterviewCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        val hasLaunchState = findTagged(root, "gi5_camera_startup_state").any {
            it.visibility == View.VISIBLE && (it as? TextView)?.text?.isNotBlank() == true
        }
        val hasCameraUi = findTagged(root, "gi4_professional_record_tally").any {
            it.visibility == View.VISIBLE && it.parent != null
        }
        require(hasLaunchState || hasCameraUi) {
            "Android's blank starting window remained after CameraActivity launch"
        }
        runOnMainSync { activity.finish() }
        waitForIdleSync()
    }

    private fun cameraLaunchNeverBecomesBlankAfterLegacyAutoHideWindow() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaInterviewCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        // The removed operator auto-hide fired at 3s and the preview watchdog
        // starts at 4s. Inspect after both historical failure windows.
        SystemClock.sleep(5_200L)
        waitForIdleSync()
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        require(!activity.isFinishing && !activity.isDestroyed) {
            "Camera activity closed during its launch recovery window"
        }

        for (tag in listOf(
            "develop_uganda_v235_live_grade_panel",
            "gi4_professional_record_tally",
            "fivemods_8_icon_strip",
        )) {
            val view = findTagged(root, tag).single()
            require(
                view.visibility == View.VISIBLE &&
                    view.parent != null &&
                    view.width > 0 &&
                    view.height > 0,
            ) {
                "$tag was detached or hidden after the old three-second auto-hide window"
            }
        }

        val preview = findViews(root, PreviewView::class.java).single()
        val state = findTagged(root, "gi5_camera_startup_state").single() as TextView
        require(
            preview.previewStreamState.value == PreviewView.StreamState.STREAMING ||
                (state.visibility == View.VISIBLE && state.text.isNotBlank()),
        ) {
            "Camera exposed a silent blank page instead of video or an actionable state"
        }

        runOnMainSync { activity.finish() }
        waitForIdleSync()
    }

    private fun cameraReleasesOnBackgroundAndReopens() {
        val cameraActivity = startActivitySync(
            Intent(app, DevelopUgandaInterviewCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        SystemClock.sleep(1_000L)

        val hub = startActivitySync(
            Intent(app, DevelopUgandaGeneralHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        SystemClock.sleep(350L)
        waitForIdleSync()

        val providerField = DevelopUgandaCameraActivity::class.java
            .getDeclaredField("provider")
            .apply { isAccessible = true }
        require(providerField.get(cameraActivity) == null) {
            "CameraActivity retained ProcessCameraProvider ownership while backgrounded"
        }

        runOnMainSync { hub.finish() }
        waitForIdleSync()
        SystemClock.sleep(900L)
        waitForIdleSync()

        require(!cameraActivity.isFinishing && !cameraActivity.isDestroyed) {
            "CameraActivity crashed while reacquiring the camera"
        }
        val root = cameraActivity.findViewById<ViewGroup>(android.R.id.content)
        val state = findTagged(root, "gi5_camera_startup_state").single() as TextView
        require(
            findTagged(root, "gi4_professional_record_tally").isNotEmpty() &&
                (state.visibility != View.VISIBLE || state.text.isNotBlank()),
        ) {
            "CameraActivity returned to a blank page after background release"
        }

        runOnMainSync { cameraActivity.finish() }
        waitForIdleSync()
    }

    private fun foldableAndPhoneLayoutsAreSelectableAndHonest() {
        val auto = DevelopUgandaResponsiveDeviceLayout.Preference.AUTO
        val phone = DevelopUgandaResponsiveDeviceLayout.Preference.ORDINARY_PHONE
        val foldable = DevelopUgandaResponsiveDeviceLayout.Preference.FOLDABLE
        val resolvedPhone = DevelopUgandaResponsiveDeviceLayout.Resolved.ORDINARY_PHONE
        val resolvedFoldable = DevelopUgandaResponsiveDeviceLayout.Resolved.FOLDABLE

        require(DevelopUgandaResponsiveDeviceLayout.resolveForBounds(auto, 673, 812) == resolvedFoldable) {
            "Open Fold dimensions did not select the compact console"
        }
        require(DevelopUgandaResponsiveDeviceLayout.resolveForBounds(auto, 412, 915) == resolvedPhone)
        require(DevelopUgandaResponsiveDeviceLayout.resolveForBounds(auto, 915, 412) == resolvedPhone) {
            "A normal phone in landscape was misclassified as a foldable"
        }
        require(DevelopUgandaResponsiveDeviceLayout.resolveForBounds(phone, 900, 900) == resolvedPhone)
        require(DevelopUgandaResponsiveDeviceLayout.resolveForBounds(foldable, 360, 780) == resolvedFoldable)

        DevelopUgandaResponsiveDeviceLayout.save(app, phone)
        require(DevelopUgandaResponsiveDeviceLayout.selected(app) == phone)
        DevelopUgandaResponsiveDeviceLayout.save(app, foldable)
        require(DevelopUgandaResponsiveDeviceLayout.selected(app) == foldable)

        for ((destination, deckTag) in listOf(
            DevelopUgandaLiveActivity::class.java to "v237_live_deck",
            DevelopUgandaInterviewCameraActivity::class.java to "v237_camera_deck",
        )) {
            val activity = startActivitySync(
                Intent(app, destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            waitForIdleSync()
            val root = activity.findViewById<ViewGroup>(android.R.id.content)
            val deck = awaitCompactTagged(root, deckTag, 6_000L)
            require(deck.layoutParams.width > 0 && deck.width < root.width) {
                "${destination.simpleName} did not use the compact Fold console"
            }
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        }

        DevelopUgandaResponsiveDeviceLayout.save(app, auto)
        require(DevelopUgandaResponsiveDeviceLayout.selected(app) == auto)
    }

    private fun adaptiveWindowClassesAndSharedDisplayControl() {
        val compact = DevelopUgandaResponsiveDeviceLayout.WidthClass.COMPACT
        val medium = DevelopUgandaResponsiveDeviceLayout.WidthClass.MEDIUM
        val expanded = DevelopUgandaResponsiveDeviceLayout.WidthClass.EXPANDED
        require(DevelopUgandaResponsiveDeviceLayout.widthClass(599) == compact)
        require(DevelopUgandaResponsiveDeviceLayout.widthClass(600) == medium)
        require(DevelopUgandaResponsiveDeviceLayout.widthClass(839) == medium)
        require(DevelopUgandaResponsiveDeviceLayout.widthClass(840) == expanded)
        require(DevelopUgandaResponsiveDeviceLayout.heightClass(479) == DevelopUgandaResponsiveDeviceLayout.HeightClass.COMPACT)
        require(DevelopUgandaResponsiveDeviceLayout.heightClass(480) == DevelopUgandaResponsiveDeviceLayout.HeightClass.MEDIUM)
        require(DevelopUgandaResponsiveDeviceLayout.heightClass(900) == DevelopUgandaResponsiveDeviceLayout.HeightClass.EXPANDED)
        require(
            DevelopUgandaResponsiveDeviceLayout.resolveForBounds(
                DevelopUgandaResponsiveDeviceLayout.Preference.AUTO,
                412,
                915,
                physicalFoldPresent = true,
            ) == DevelopUgandaResponsiveDeviceLayout.Resolved.FOLDABLE,
        ) { "A real FoldingFeature was ignored" }

        val book = DevelopUgandaResponsiveDeviceLayout.WindowState(
            bounds = Rect(0, 0, 1768, 2208),
            widthDp = 673,
            heightDp = 841,
            widthClass = medium,
            heightClass = DevelopUgandaResponsiveDeviceLayout.HeightClass.MEDIUM,
            resolved = DevelopUgandaResponsiveDeviceLayout.Resolved.FOLDABLE,
            foldBounds = Rect(878, 0, 890, 2208),
            foldAxis = DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL,
            posture = DevelopUgandaResponsiveDeviceLayout.Posture.BOOK,
            isSeparating = true,
            isOccluding = true,
        )
        require(book.supportsTwoPane)
        require(book.foldBounds?.width() == 12)

        DevelopUgandaResponsiveDeviceLayout.save(app, DevelopUgandaResponsiveDeviceLayout.Preference.AUTO)
        for (destination in listOf(
            DevelopUgandaGeneralHubActivity::class.java,
            DevelopUgandaV275WorkflowSettingsActivity::class.java,
        )) {
            val activity = startActivitySync(Intent(app, destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitForIdleSync()
            SystemClock.sleep(250L)
            waitForIdleSync()
            val root = activity.findViewById<ViewGroup>(android.R.id.content)
            require(findText(root) { it.contains("PHONE / FOLD / WIDE") || it.startsWith("Display · AUTO", ignoreCase = true) }) {
                "${destination.simpleName} is missing the shared display control"
            }
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        }

        // The ordinary API 35 device gate is temporarily given an open-Fold
        // sized app window. This exercises the real View reflow rather than
        // only testing classification helpers.
        try {
            uiAutomation.executeShellCommand("wm size 1768x2208").close()
            SystemClock.sleep(700L)
            val activity = startActivitySync(
                Intent(app, DevelopUgandaGeneralHubActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            waitForIdleSync()
            SystemClock.sleep(700L)
            waitForIdleSync()
            val root = activity.findViewById<ViewGroup>(android.R.id.content)
            val panes = findTagged(root, DevelopUgandaAdaptivePageLayout.TAG_TWO_PANE)
            require(panes.isNotEmpty()) { "Open-Fold-sized hub did not create adaptive columns" }
            panes.forEach { pane ->
                val group = pane as ViewGroup
                require(group.childCount == 3) { "Adaptive pane lost its hinge divider" }
                require(group.getChildAt(1).layoutParams.width > 0) { "Adaptive pane divider has no safe gap" }
            }
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        } finally {
            uiAutomation.executeShellCommand("wm size reset").close()
            SystemClock.sleep(500L)
        }
    }

    private fun sharedAdaptiveObserverAndHudPaneAreLive() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaGeneralHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        waitForIdleSync()
        val baseListeners = DevelopUgandaResponsiveDeviceLayout.activeWindowListenerCount(activity)
        val first = AtomicInteger(0)
        val second = AtomicInteger(0)
        val one = DevelopUgandaResponsiveDeviceLayout.observe(activity) { first.incrementAndGet() }
        val two = DevelopUgandaResponsiveDeviceLayout.observe(activity) { second.incrementAndGet() }
        try {
            SystemClock.sleep(250L)
            waitForIdleSync()
            require(DevelopUgandaResponsiveDeviceLayout.activeWindowCollectorCount(activity) == 1) {
                "More than one WindowInfoTracker collector was opened for one activity"
            }
            require(DevelopUgandaResponsiveDeviceLayout.activeWindowListenerCount(activity) >= baseListeners + 2)
            val firstBefore = first.get()
            val secondBefore = second.get()
            DevelopUgandaResponsiveDeviceLayout.saveControlPane(
                activity,
                DevelopUgandaResponsiveDeviceLayout.ControlPane.LEFT,
            )
            SystemClock.sleep(200L)
            waitForIdleSync()
            require(first.get() > firstBefore && second.get() > secondBefore) {
                "Saved HUD pane did not reflow all live adaptive listeners"
            }
            val measured = DevelopUgandaResponsiveDeviceLayout.state(activity)
            val diagnostic = DevelopUgandaResponsiveDeviceLayout.diagnosticSummary(activity)
            require(diagnostic.contains("${measured.widthDp}×${measured.heightDp}DP"))
            require(diagnostic.contains("HUD LEFT"))
        } finally {
            one.close()
            two.close()
            DevelopUgandaResponsiveDeviceLayout.saveControlPane(
                activity,
                DevelopUgandaResponsiveDeviceLayout.ControlPane.AUTO,
            )
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        }
    }

    private fun foldHudPaneChoiceControlsGeometry() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaGeneralHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        val root = FrameLayout(activity)
        val deck = LinearLayout(activity)
        root.addView(
            deck,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        root.layout(0, 0, 1768, 2208)
        val state = DevelopUgandaResponsiveDeviceLayout.WindowState(
            bounds = Rect(0, 0, 1768, 2208),
            widthDp = 673,
            heightDp = 841,
            widthClass = DevelopUgandaResponsiveDeviceLayout.WidthClass.MEDIUM,
            heightClass = DevelopUgandaResponsiveDeviceLayout.HeightClass.MEDIUM,
            resolved = DevelopUgandaResponsiveDeviceLayout.Resolved.FOLDABLE,
            foldBounds = Rect(878, 0, 890, 2208),
            foldAxis = DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL,
            posture = DevelopUgandaResponsiveDeviceLayout.Posture.BOOK,
            isSeparating = true,
            isOccluding = true,
        )
        try {
            DevelopUgandaResponsiveDeviceLayout.saveControlPane(
                activity,
                DevelopUgandaResponsiveDeviceLayout.ControlPane.LEFT,
            )
            runOnMainSync {
                DevelopUgandaResponsiveDeviceLayout.applyDeckGeometry(activity, root, deck, state)
            }
            var params = deck.layoutParams as FrameLayout.LayoutParams
            require(
                params.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK == Gravity.START,
            ) { "LEFT Fold HUD choice did not place the deck in the left pane" }

            DevelopUgandaResponsiveDeviceLayout.saveControlPane(
                activity,
                DevelopUgandaResponsiveDeviceLayout.ControlPane.RIGHT,
            )
            runOnMainSync {
                DevelopUgandaResponsiveDeviceLayout.applyDeckGeometry(activity, root, deck, state)
            }
            params = deck.layoutParams as FrameLayout.LayoutParams
            require(
                params.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK == Gravity.END,
            ) { "RIGHT Fold HUD choice did not place the deck in the right pane" }
        } finally {
            DevelopUgandaResponsiveDeviceLayout.saveControlPane(
                activity,
                DevelopUgandaResponsiveDeviceLayout.ControlPane.AUTO,
            )
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        }
    }

    private fun ordinaryPagesShareOneInstrumentChrome() {
        for (destination in listOf(
            DevelopUgandaGeneralHubActivity::class.java,
            DevelopUgandaV275CameraSettingsActivity::class.java,
            DevelopUgandaV275WorkflowSettingsActivity::class.java,
        )) {
            val activity = startActivitySync(
                Intent(app, destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            waitForIdleSync()
            SystemClock.sleep(250L)
            waitForIdleSync()
            val root = activity.findViewById<ViewGroup>(android.R.id.content)
            val buttons = findViews(root, Button::class.java).filter {
                it.visibility == View.VISIBLE && it.text?.isNotBlank() == true
            }
            require(buttons.isNotEmpty()) { "${destination.simpleName} has no visible instrument actions" }
            buttons.forEach { button ->
                val textSp = button.textSize / button.resources.displayMetrics.scaledDensity
                require(textSp in 10.75f..13.25f) { "Oversized action ${button.text}: ${textSp}sp" }
                require(button.elevation == 0f && button.translationZ == 0f) {
                    "Depth chrome returned on ${button.text}"
                }
                require(button.background is RippleDrawable) {
                    "${button.text} bypassed shared outlined action chrome"
                }
                require(!button.isAllCaps) { "Android all-caps styling returned on ${button.text}" }
            }

            if (destination == DevelopUgandaGeneralHubActivity::class.java) {
                val shell = awaitTagged(root, "du_instrument_home_shell", 4_000L) as ViewGroup
                val footer = awaitTagged(root, "du_instrument_status_footer", 4_000L)
                waitForIdleSync()
                require(footer.parent === shell && shell.indexOfChild(footer) == shell.childCount - 1) {
                    "Hub status is floating over the page instead of owning a footer row"
                }
                val content = shell.getChildAt(0)
                require(content.bottom <= footer.top + 1) {
                    "Hub footer overlaps workflow content"
                }
            }
            runOnMainSync { activity.finish() }
            waitForIdleSync()
        }
    }

    private fun directorDisposalRejectsLateFramesSafely() {
        runOnMainSync {
            val overlay = DevelopUgandaDirectorOverlayView(app)
            val bitmap = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
            try {
                overlay.dispose()
                overlay.dispose()
                overlay.submitFrame(bitmap, enablePeopleGuidance = true)
                require(!bitmap.isRecycled)
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun interviewBrandContainsRecordedGraphTrace() {
        val input = java.io.File.createTempFile("brand-source-", ".mp4", app.cacheDir)
        val completed = java.util.concurrent.CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
        try {
            context.assets.open("interview-brand-test.mp4").use { stream ->
                input.outputStream().use { stream.copyTo(it) }
            }
            val samples = (1..3).map { i -> DevelopUgandaInterviewObservationEngine.InterviewOverlaySample(
                i * 1000L, "", 0, emptyMap(), emptyList(), "DEMO", 1, i * 23f, i * 11f, 0f) }
            val place = DevelopUgandaBrandMetadataStore.Tag.LOCATION
            val telemetry = BrandTelemetryTimeline()
            telemetry.start()
            telemetry.sample(0L) { mapOf(place to "First location") }
            telemetry.sample(500L) { mapOf(place to "Unstable intermediate fix") }
            telemetry.sample(1_000L) { mapOf(place to "Second location") }
            telemetry.sample(2_000L) { mapOf(place to "Second location") }
            telemetry.sample(3_000L) { mapOf(place to null) }
            val timed = telemetry.finish()
            check(timed.map { it.elapsedMs } == listOf(0L, 1_000L, 3_000L))
            check(timed[1].fields[place] == "Second location" && timed[2].fields[place] == null)
            val brand = DevelopUgandaBrandMetadataStore.snapshot(app).copy(appCredit = false, enabled = setOf(place))
            val metadata = DevelopUgandaFivemods9DualOutputExporter.TakeMetadata(
                takeId = "INTERVIEW_GRAPH_FIXTURE", mode = "INTERVIEW", capturedAtMs = 0L, operator = "",
                locationName = null, latitude = null, longitude = null, altitudeM = null, weather = null,
                shutterNs = null, iso = null, interviewDisclaimer = true,
                interviewReadings = DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary(samples, true, true),
                brandSelection = brand, brandTelemetry = timed)
            runOnMainSync {
                DevelopUgandaFivemods9DualOutputExporter(app, { false }) { completed.complete(it) }
                    .enqueue(android.net.Uri.fromFile(input), metadata)
            }
            val outcome = completed.get(75L, TimeUnit.SECONDS)
            val uri = requireNotNull(outcome.brandUri) { outcome.detail }
            val reader = android.media.MediaMetadataRetriever()
            try {
                reader.setDataSource(app, uri)
                fun amberPixels(timeUs: Long): Int {
                    val frame = requireNotNull(reader.getFrameAtTime(timeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    var count = 0
                    for (y in frame.height * 3 / 4 until frame.height) for (x in frame.width / 2 until frame.width) {
                        val c = frame.getPixel(x, y)
                        if (android.graphics.Color.red(c) > 175 && android.graphics.Color.green(c) > 125 &&
                            android.graphics.Color.blue(c) < android.graphics.Color.green(c) - 35) count++
                    }
                    frame.recycle()
                    return count
                }
                val before = amberPixels(120_000)
                val after = amberPixels(3_200_000)
                require(after > before + 20) { "Timed BRAND graph trace missing: $before -> $after" }
            } finally { reader.release() }
        } finally { input.delete() }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun findFollowOutlinesPipeAndHandlesLoss() {
        val dir=java.io.File(app.cacheDir,"follow-test").apply{mkdirs()}
        try {
            val photo=java.io.File(dir,"pipe.jpg")
            context.assets.open("pipe-paving.jpg").use {input->photo.outputStream().use{input.copyTo(it)}}
            val bitmap=android.graphics.BitmapFactory.decodeFile(photo.path)
            val p=try{FollowMask.pixels(bitmap)}finally{bitmap.recycle()}
            val first=requireNotNull(FollowMask.describe(p,"the white pipe on the paving"))
            require(first.elongation>5 && first.count>150)
            val n=FollowMask.N
            val shifted=IntArray(p.size){i->if(i%n>=4)p[i-4] else p[i]}
            val moved=requireNotNull(FollowMask.next(shifted,first,first))
            require(moved.x in first.x+1..first.x+6)
            require(FollowMask.next(IntArray(p.size){android.graphics.Color.BLACK},moved,first)==null)
            require(FollowMask.next(shifted,moved,first)!=null)
            val mask=java.io.File(dir,"pipe.mask")
            java.io.DataOutputStream(mask.outputStream()).use{out->out.writeLong(0);out.writeLong(600);repeat(5){out.write(first.bits)}}
            val parts=(0..3).map{mode->TimelinePart(android.net.Uri.fromFile(photo),0,600,TimelineStyle(photo=true,
                followFile=if(mode==0)"" else mask.path,followMode=mode))}
            val out=java.io.File(dir,"checks.mp4")
            val done=java.util.concurrent.CompletableFuture<Unit>()
            runOnMainSync {
                androidx.media3.transformer.Transformer.Builder(app).addListener(object:androidx.media3.transformer.Transformer.Listener{
                    override fun onCompleted(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult){done.complete(Unit)}
                    override fun onError(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult,e:androidx.media3.transformer.ExportException){done.completeExceptionally(e)}
                }).build().start(timelineComposition(parts,192,192,null),out.path)
            }
            done.get(75,TimeUnit.SECONDS)
            val reader=android.media.MediaMetadataRetriever()
            try{
                reader.setDataSource(out.path)
                fun pixels(ms:Long):IntArray {val b=requireNotNull(reader.getFrameAtTime(ms*1000,android.media.MediaMetadataRetriever.OPTION_CLOSEST));return try{FollowMask.pixels(b)}finally{b.recycle()}}
                val base=pixels(200);val outline=pixels(800);val bright=pixels(1400);val blur=pixels(2000)
                val inside=p.indices.filter{FollowMask.inside(first.bits,it)}
                val outside=p.indices.filter{!FollowMask.inside(first.bits,it)}
                fun green(c:Int)=android.graphics.Color.green(c)
                require(inside.map{green(bright[it])-green(base[it])}.average()>5){"Subject brightness did not increase"}
                require(outside.map{kotlin.math.abs(green(blur[it])-green(base[it]))}.average()>1){"Background did not change"}
                require(outline.indices.count{green(outline[it])-android.graphics.Color.red(outline[it])>48}>30){"Outline missing"}
            }finally{reader.release()}
        }finally{dir.deleteRecursively()}
    }

    private fun postProductionRendersSoundAndPicture() {
        val dir=java.io.File(app.cacheDir,"post-effects").apply{mkdirs()}
        try {
            val source=java.io.File(dir,"input.mp4")
            context.assets.open("repair-test.mp4").use { stream-> source.outputStream().use{stream.copyTo(it)} }
            for(name in listOf("Portrait","Reduce background noise","Enhance dialogue","Normalise clip loudness","Fade audio in and out","Lower clip volume","Raise clip volume")) {
                val out=java.io.File(dir,"output.mp4")
                val renderer=TimelineTimeRender()
                if(name=="Portrait")renderer.portrait(source,out) else renderer.dialogue(source,out,name,2000)
                val reader=android.media.MediaMetadataRetriever()
                try {
                    reader.setDataSource(out.path)
                    require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                    require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)=="yes")
                    require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()>1000)
                } finally {reader.release()}
            }
        } finally {dir.deleteRecursively()}
    }

    private fun trackingAndRepairFollowFootage() {
        val imported = java.io.File(app.cacheDir, "editor-entry-test.mp4")
        context.assets.open("time-motion-test.mp4").use { input -> imported.outputStream().use { input.copyTo(it) } }
        val editor = startActivitySync(Intent(app, DevelopUgandaEditorActivity::class.java)
            .putExtra("develop_uganda_edit_uri", android.net.Uri.fromFile(imported).toString())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            waitForIdleSync()
            val root = editor.window.decorView as ViewGroup
            awaitTagged(root, "du.live.coach", 4_000L)
            fun tapButton(text: String) = runOnMainSync {
                val button = findViews(root, android.widget.Button::class.java).firstOrNull { it.isShown && it.text == text }
                requireNotNull(button) { "Editor action missing: $text" }
                require(button.performClick())
            }
            tapButton("More tools")
            val menus = mapOf(
                "Clip tools" to "Duplicate",
                "Picture & text" to "Keyframes and animation",
                "Layers" to "Manage overlays",
                "Speed and time" to "Reverse clip",
                "Music" to "Choose audio file",
                "Tracking and picture repair" to "Stabilise"
            )
            for ((button, item) in menus) {
                tapButton(button)
                waitForIdleSync()
                runOnMainSync {
                    val list = android.view.inspector.WindowInspector.getGlobalWindowViews()
                        .flatMap { findViews(it, android.widget.ListView::class.java) }.last { it.isShown }
                    val entries = (0 until list.count).map { list.getItemAtPosition(it).toString() }
                    val position = entries.indexOf(item)
                    check(position >= 0) { "$button should show $item, opened $entries" }
                    if (item == "Duplicate") {
                        require(list.performItemClick(list.getChildAt(position - list.firstVisiblePosition), position, list.getItemIdAtPosition(position)))
                    }
                }
                if (item != "Duplicate") sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
                waitForIdleSync()
            }
            fun clipCount(): Int {
                var count = 0
                runOnMainSync { count = findViews(root, android.widget.Button::class.java).count {
                    it.contentDescription?.toString()?.matches(Regex("Clip [0-9]+, .*")) == true
                } }
                return count
            }
            val duplicated = clipCount()
            require(duplicated >= 2)
            tapButton("Undo")
            require(clipCount() == duplicated - 1)
            tapButton("Redo")
            require(clipCount() == duplicated)
            runOnMainSync {
                require(findViews(root, TextView::class.java).any { it.text.contains("editor-entry-test.mp4") })
                require(findViews(root, View::class.java).any { it.contentDescription == "Preview editor-entry-test.mp4" })
                val buttons = findViews(root, android.widget.Button::class.java)
                for (tab in listOf("Quick cut", "Output", "Timeline")) {
                    val button = buttons.first { it.text == tab }
                    require(button.performClick() && button.isSelected)
                }
                require(LiveCoach.items(root).isNotEmpty())
                val coach=root.findViewWithTag<TextView>("du.live.coach")
                require(coach.text=="?" && coach.width==coach.height && coach.background is android.graphics.drawable.InsetDrawable)
                require(coach.performClick())
            }
            waitForIdleSync()
            runOnMainSync {
                require(android.view.inspector.WindowInspector.getGlobalWindowViews().any {
                    it.findViewWithTag<android.view.View>("du.coach.guide") != null
                })
            }
            fun windowButton(prefix: String) = runOnMainSync {
                val buttons = android.view.inspector.WindowInspector.getGlobalWindowViews()
                    .flatMap { findViews(it, android.widget.Button::class.java) }
                require(buttons.last { it.isShown && it.text.toString().startsWith(prefix,true) }.performClick())
            }
            windowButton("Guide")
            waitForIdleSync()
            runOnMainSync {
                val views = android.view.inspector.WindowInspector.getGlobalWindowViews()
                require(views.any { findText(it) { text -> text.contains("Step 1 of 3") } })
            }
            windowButton("Cancel")
            waitForIdleSync()
            runOnMainSync { require(findText(root) { it.contains("Guide paused") }) }
            tapButton("Resume")
            waitForIdleSync()
            runOnMainSync {
                val target = android.view.inspector.WindowInspector.getGlobalWindowViews()
                    .firstNotNullOf { it.findViewWithTag<View>("du.tracking.point") }
                val field = target.javaClass.getDeclaredField("area").apply { isAccessible = true }
                val area = field.get(target) as android.graphics.RectF
                require(!area.isEmpty)
                val now = android.os.SystemClock.uptimeMillis()
                for (action in listOf(android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP)) {
                    val event = android.view.MotionEvent.obtain(now, now, action,
                        area.left + area.width()*13f/159, area.top + area.height()*26f/95, 0)
                    try { target.dispatchTouchEvent(event) } finally { event.recycle() }
                }
            }
            windowButton("Track")
            val deadline = android.os.SystemClock.uptimeMillis()+12000
            var complete = false
            while (!complete && android.os.SystemClock.uptimeMillis()<deadline) {
                runOnMainSync { complete = findText(root) { it.contains("Complete · Object tracking applied") } }
                if (!complete) android.os.SystemClock.sleep(80)
            }
            require(complete) { "Guided tracking did not produce a result" }
            tapButton("Preview result")
            tapButton("Undo tracking")
            runOnMainSync { require(findText(root) { it.contains("Tracking undone") }) }
            tapButton("Dismiss")
        } finally {
            runOnMainSync { editor.finish() }
        }
        val dir=java.io.File(app.cacheDir,"repair-test").apply{mkdirs()}
        try {
            fun asset(name:String)=java.io.File(dir,name).also { f->context.assets.open(name).use{input->f.outputStream().use{input.copyTo(it)}} }
            val motion=asset("time-motion-test.mp4")
            val reader=android.media.MediaMetadataRetriever()
            try{
                reader.setDataSource(motion.path)
                val first=requireNotNull(reader.getFrameAtTime(0,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                val tracker=try{ClipPointTracker(first,13f/159,26f/95)}finally{first.recycle()}
                var last=0f
                for(n in 1..12){
                    val b=requireNotNull(reader.getFrameAtTime(n*100000L,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    try{tracker.next(b)?.let{last=it.first}}finally{b.recycle()}
                }
                require(last in .47f.. .61f){"Selected corner lost: $last"}
            }finally{reader.release()}
            val source=asset("repair-test.mp4")
            fun samples(file:java.io.File,ms:Long):IntArray{
                val r=android.media.MediaMetadataRetriever()
                try{
                    r.setDataSource(file.path)
                    require(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                    val b=requireNotNull(r.getFrameAtTime(ms*1000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    return try{IntArray(1200){android.graphics.Color.green(b.getPixel(50+(it%40)*5,40+(it/40)*5))}}finally{b.recycle()}
                }finally{r.release()}
            }
            fun delta(file:java.io.File,t:Long):Double{val a=samples(file,t);val b=samples(file,t+50);return a.indices.map{kotlin.math.abs(a[it]-b[it])}.average()}
            val render=TimelineTimeRender()
            for(mode in listOf("Stabilise","Relight","Reduce flicker")){
                val output=java.io.File(dir,"$mode.mp4")
                render.repair(source,output,mode,if(mode=="Relight")0 else 1)
                when(mode){
                    "Stabilise"->require(delta(output,400)<delta(source,400)*.82){"Shake was not reduced"}
                    "Relight"->require(samples(output,400).average()>samples(source,400).average()+8){"Shadows were not lifted"}
                    else->require(delta(output,1350)<delta(source,1350)*.65){"Flicker was not reduced"}
                }
            }
        }finally{dir.deleteRecursively()}
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun graphicsAndTransitionsReachExport() {
        val dir=java.io.File(app.cacheDir,"graphics-test").apply{mkdirs()}
        try{
            val input=java.io.File(dir,"source.mp4")
            context.assets.open("transition-test.mp4").use { stream-> input.outputStream().use{stream.copyTo(it)} }
            val out=java.io.File(dir,"dissolve.mp4")
            TimelineTimeRender().transition(input,out,1000,2000,500,"fade",true)
            val reader=android.media.MediaMetadataRetriever()
            try{
                reader.setDataSource(out.path)
                require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() in 1440..1580)
                val middle=requireNotNull(reader.getFrameAtTime(750000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                val pixel=middle.getPixel(80,48);middle.recycle()
                require(android.graphics.Color.red(pixel)>65 && android.graphics.Color.blue(pixel)>65){"Missing dissolve overlap"}
            }finally{reader.release()}
            val pattern=android.graphics.Bitmap.createBitmap(240,160,android.graphics.Bitmap.Config.ARGB_8888)
            val canvas=android.graphics.Canvas(pattern)
            for(x in 0 until 240 step 4) canvas.drawRect(x.toFloat(),0f,x+4f,160f,android.graphics.Paint().apply{color=if(x%8==0)android.graphics.Color.WHITE else android.graphics.Color.BLACK})
            val file=java.io.File(dir,"pattern.png")
            file.outputStream().use{pattern.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};pattern.recycle()
            val sticker=GraphicSticker.draw("red star with text \"Guest\"")
            val sf=java.io.File(dir,"sticker.png");sf.outputStream().use{sticker.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};sticker.recycle()
            val styles=(0..3).map{TimelineStyle(photo=true,shotEffect=it,effectAmount=100)}+
                TimelineStyle(photo=true,layers=listOf(TimelineLayer(android.net.Uri.fromFile(sf).toString(),"Guest",true,0,500,scale=80,x=50,y=50)))
            val parts=styles.map{TimelinePart(android.net.Uri.fromFile(file),0,500,it)}
            val effects=java.io.File(dir,"effects.mp4")
            val done=java.util.concurrent.CompletableFuture<Unit>()
            runOnMainSync{
                androidx.media3.transformer.Transformer.Builder(app).addListener(object:androidx.media3.transformer.Transformer.Listener{
                    override fun onCompleted(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult){done.complete(Unit)}
                    override fun onError(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult,e:androidx.media3.transformer.ExportException){done.completeExceptionally(e)}
                }).build().start(timelineComposition(parts,240,160,null),effects.path)
            }
            done.get(75,TimeUnit.SECONDS)
            val frames=android.media.MediaMetadataRetriever()
            try{
                frames.setDataSource(effects.path)
                fun frame(t:Long)=requireNotNull(frames.getFrameAtTime(t,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                val original=frame(200000);val blur=frame(700000);val glitch=frame(1200000);val tilt=frame(1700000);val graphic=frame(2200000)
                fun edge(b:android.graphics.Bitmap)=(16..220).sumOf{ kotlin.math.abs(android.graphics.Color.green(b.getPixel(it+1,80))-android.graphics.Color.green(b.getPixel(it,80))) }
                require(edge(blur)<edge(original)*.8){"Blur left edge contrast unchanged"}
                require((15..220).any{val c=glitch.getPixel(it,60);kotlin.math.abs(android.graphics.Color.red(c)-android.graphics.Color.green(c))>35}){"RGB glitch absent"}
                require((20..220).count{ kotlin.math.abs(android.graphics.Color.green(tilt.getPixel(it,82))-android.graphics.Color.green(original.getPixel(it,82)))>60 }>30){"Perspective tilt absent"}
                require((50..180).any{ val c=graphic.getPixel(it,65);android.graphics.Color.red(c)>android.graphics.Color.blue(c)+70 }){"Sticker missing"}
                listOf(original,blur,glitch,tilt,graphic).forEach{it.recycle()}
            }finally{frames.release()}
        }finally{dir.deleteRecursively()}
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun compositingExportsLayersAndMasks() {
        val dir=java.io.File(app.cacheDir,"layer-export").apply{mkdirs()}
        try{
            fun photo(name:String,foreground:Boolean):android.net.Uri{
                val bitmap=android.graphics.Bitmap.createBitmap(160,96,android.graphics.Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(if(foreground)android.graphics.Color.GREEN else android.graphics.Color.BLUE)
                if(foreground)android.graphics.Canvas(bitmap).drawRect(55f,25f,105f,71f,android.graphics.Paint().apply{color=android.graphics.Color.RED})
                val file=java.io.File(dir,name)
                file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
                bitmap.recycle();return android.net.Uri.fromFile(file)
            }
            val base=photo("base.png",false);val image=photo("front.png",true)
            val video=java.io.File(dir,"motion.mp4")
            context.assets.open("time-motion-test.mp4").use { input->video.outputStream().use{input.copyTo(it)} }
            val layer=TimelineLayer(image.toString(),"front",true,0,500,scale=100,x=50,y=50)
            val edits=listOf(layer.copy(colour=android.graphics.Color.GREEN),layer.copy(scale=50,mask=1),
                layer.copy(blend=2),layer.copy(mask=3,points=listOf(0f to 0f,.4f to 0f,.4f to 1f,0f to 1f)),
                layer.copy(uri=android.net.Uri.fromFile(video).toString(),photo=false,duration=1000))
            val parts=edits.map{TimelinePart(base,0,it.duration,TimelineStyle(photo=true,layers=listOf(it)))} +
                TimelinePart(base,0,500,TimelineStyle(photo=true,layers=listOf(layer,layer.copy(uri=base.toString(),scale=35)))) +
                TimelinePart(base,0,500,TimelineStyle(photo=true,layers=listOf(layer.copy(mask=4))))
            val out=java.io.File(dir,"out.mp4")
            val done=java.util.concurrent.CompletableFuture<Unit>()
            runOnMainSync {
                androidx.media3.transformer.Transformer.Builder(app).addListener(object:androidx.media3.transformer.Transformer.Listener{
                    override fun onCompleted(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult){done.complete(Unit)}
                    override fun onError(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult,e:androidx.media3.transformer.ExportException){done.completeExceptionally(e)}
                }).build().start(timelineComposition(parts,160,96,null),out.path)
            }
            done.get(75,TimeUnit.SECONDS)
            val reader=android.media.MediaMetadataRetriever()
            try{
                reader.setDataSource(out.path)
                fun rgb(t:Long,x:Int,y:Int):Int{
                    val f=requireNotNull(reader.getFrameAtTime(t*1000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    return try{f.getPixel(x,y)}finally{f.recycle()}
                }
                fun blue(p:Int)=android.graphics.Color.blue(p)>160 && android.graphics.Color.red(p)<90 && android.graphics.Color.green(p)<90
                fun red(p:Int)=android.graphics.Color.red(p)>160 && android.graphics.Color.green(p)<90
                require(blue(rgb(230,12,12)) && red(rgb(230,80,48))){"Chroma key missed foreground or background"}
                require(blue(rgb(730,42,26)) && red(rgb(730,80,48))){"Masked inset: corner=${rgb(730,42,26).toUInt().toString(16)}, centre=${rgb(730,80,48).toUInt().toString(16)}"}
                require(android.graphics.Color.blue(rgb(1230,80,48))>160 && red(rgb(1230,80,48))){"Screen blend failed"}
                require(blue(rgb(1730,120,48)) && android.graphics.Color.green(rgb(1730,20,48))>160){"Freehand mask failed"}
                require(android.graphics.Color.red(rgb(2100,32,48))>140 && android.graphics.Color.red(rgb(2850,32,48))<90){"Video layer did not advance"}
                require(blue(rgb(3250,80,48)) && android.graphics.Color.green(rgb(3250,12,12))>160){"Overlay stacking order failed"}
                require(blue(rgb(3750,12,12))){"Person cutout failed to expose the background"}
            }finally{reader.release()}
        }finally{dir.deleteRecursively()}
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun colourGradingChangesExportedPixels() {
        val dir=java.io.File(app.cacheDir,"grade-check").apply { mkdirs() }
        try {
            val photo=java.io.File(dir,"reference.png")
            val bitmap=android.graphics.Bitmap.createBitmap(240,160,android.graphics.Bitmap.Config.ARGB_8888)
            val canvas=android.graphics.Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.rgb(110,110,110))
            canvas.drawRect(0f,0f,120f,160f,android.graphics.Paint().apply {color=android.graphics.Color.RED})
            photo.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
            bitmap.recycle()
            val table=java.io.File(dir,"swap.bin")
            val cube=buildString {
                appendLine("LUT_3D_SIZE 2")
                for(b in 0..1) for(g in 0..1) for(r in 0..1) appendLine("$g $r $b")
            }
            importGradeCube(cube.byteInputStream(),table)
            val grades=listOf(Grade(),Grade(lut=table.path),Grade(bands=Grade().bands.mapIndexed { i,v -> if(i==0)listOf(60,0,0) else v }),
                Grade(curves=listOf(listOf(30,65,80,95,100),neutralCurve,neutralCurve,neutralCurve)))
            val parts=grades.map { TimelinePart(android.net.Uri.fromFile(photo),0,500,TimelineStyle(photo=true,grade=it)) }
            val output=java.io.File(dir,"test.mp4")
            val done=java.util.concurrent.CompletableFuture<Unit>()
            runOnMainSync {
                androidx.media3.transformer.Transformer.Builder(app).addListener(object:androidx.media3.transformer.Transformer.Listener {
                    override fun onCompleted(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult) { done.complete(Unit) }
                    override fun onError(c:androidx.media3.transformer.Composition,r:androidx.media3.transformer.ExportResult,e:androidx.media3.transformer.ExportException){done.completeExceptionally(e)}
                }).build().start(timelineComposition(parts,240,160,null),output.path)
            }
            done.get(75,TimeUnit.SECONDS)
            val reader=android.media.MediaMetadataRetriever()
            try {
                reader.setDataSource(output.path)
                fun sample(us:Long,x:Int):Int {
                    val frame=requireNotNull(reader.getFrameAtTime(us,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    return try {frame.getPixel(x,80)} finally {frame.recycle()}
                }
                val red=sample(200000,55); val green=sample(700000,55); val yellow=sample(1200000,55)
                require(android.graphics.Color.red(red)>180 && android.graphics.Color.green(red)<80)
                require(android.graphics.Color.green(green)>180 && android.graphics.Color.red(green)<80)
                require(android.graphics.Color.green(yellow)>140 && android.graphics.Color.red(yellow)>160 && android.graphics.Color.blue(yellow)<80)
                require(android.graphics.Color.green(sample(1700000,180))>android.graphics.Color.green(sample(200000,180))+18)
            } finally {reader.release()}
        } finally {dir.deleteRecursively()}
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun keyframesAnimatePictureTitleAndGain() {
        val dir = java.io.File(app.cacheDir,"keyframe-test").apply { mkdirs() }
        try {
            val src = java.io.File(dir,"in.mp4")
            val out = java.io.File(dir,"out.mp4")
            context.assets.open("keyframe-test.mp4").use { input -> src.outputStream().use { input.copyTo(it) } }
            val first = MotionKey(0,1f,0f,0f,titleY=-.7f,gain=0f,easeStart=0f,easeEnd=.35f)
            val last = MotionKey(1500,1f,0f,0f,angle=90f,titleY=.6f,gain=1f)
            val keys = listOf(first,first.copy(ms=400),last)
            require(motionAt(keys,950).angle in 19f..29f)
            val part = TimelinePart(android.net.Uri.fromFile(src),0,2000,TimelineStyle(title="Guest",keys=keys))
            val done = java.util.concurrent.CompletableFuture<Unit>()
            runOnMainSync {
                androidx.media3.transformer.Transformer.Builder(app).addListener(object : androidx.media3.transformer.Transformer.Listener {
                    override fun onCompleted(c: androidx.media3.transformer.Composition,r: androidx.media3.transformer.ExportResult) { done.complete(Unit) }
                    override fun onError(c: androidx.media3.transformer.Composition,r: androidx.media3.transformer.ExportResult,e: androidx.media3.transformer.ExportException) { done.completeExceptionally(e) }
                }).build().start(timelineComposition(listOf(part),480,480,null),out.path)
            }
            done.get(75,TimeUnit.SECONDS)
            val reader=android.media.MediaMetadataRetriever()
            try {
                reader.setDataSource(out.path)
                fun inspect(us: Long): Pair<Boolean,Double> {
                    val image=requireNotNull(reader.getFrameAtTime(us,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    var left=image.width; var right=0; var top=image.height; var bottom=0; var white=0; var sum=0L
                    try {
                        for(y in 0 until image.height step 2) for(x in 0 until image.width step 2) {
                            val rgb=image.getPixel(x,y)
                            val r=android.graphics.Color.red(rgb); val g=android.graphics.Color.green(rgb)
                            if(r>145 && g<80) { left=minOf(left,x);right=maxOf(right,x);top=minOf(top,y);bottom=maxOf(bottom,y) }
                            if(r>150 && g>150 && android.graphics.Color.blue(rgb)>150) { white++;sum+=y }
                        }
                        require(right>left && white>0)
                        return (right-left>bottom-top) to sum.toDouble()/white
                    } finally { image.recycle() }
                }
                val early=inspect(200000); val late=inspect(1750000)
                require(early.first && !late.first && early.second-late.second>150) { "Rotation or title position mismatch: $early -> $late" }
            } finally { reader.release() }
            val pcm=java.io.File(dir,"audio.pcm")
            val session=com.arthenica.ffmpegkit.FFmpegKit.executeWithArguments(arrayOf("-y","-i",out.path,"-vn","-ac","1","-ar","8000","-f","s16le",pcm.path))
            require(com.arthenica.ffmpegkit.ReturnCode.isSuccess(session.returnCode))
            val samples=java.nio.ByteBuffer.wrap(pcm.readBytes()).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            fun amplitude(offset: Int) = (offset until offset+800).map { kotlin.math.abs(samples.get(it).toInt()) }.average()
            require(amplitude(13500)>amplitude(1000)*8+200)
        } finally { dir.deleteRecursively() }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun timeEditsRenderMotionAndReverse() {
        val dir = java.io.File(app.cacheDir,"time-check").apply { mkdirs() }
        try {
            val source = java.io.File(dir,"input.mp4")
            context.assets.open("time-motion-test.mp4").use { input -> source.outputStream().use { input.copyTo(it) } }
            fun center(reader: android.media.MediaMetadataRetriever, us: Long): Double {
                val b = requireNotNull(reader.getFrameAtTime(us, android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                var sum=0
                var n=0
                for(x in 0 until b.width) if(android.graphics.Color.red(b.getPixel(x,b.height/2)) > 135) { sum+=x; n++ }
                b.recycle()
                require(n > 0)
                return sum.toDouble()/n
            }
            val curve = TimelineStyle(curve=listOf(0L to .5f, 1000L to 2f))
            require(curve.rateAt(500) == 1.25f && curve.editedDuration(0,1000) in 900.0..1150.0)
            for (reverse in listOf(true,false)) {
                val dest = java.io.File(dir,"out-$reverse.mp4")
                TimelineTimeRender().render(source,dest,2000,reverse,if(reverse) 1f else .5f) {}
                val reader = android.media.MediaMetadataRetriever()
                try {
                    reader.setDataSource(dest.path)
                    require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
                    val length = reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
                    if(reverse) {
                        require(length in 1900..2150 && center(reader,100000) > center(reader,1750000)+65)
                    } else {
                        require(length in 3850..4180)
                        val xs=(0..5).map { center(reader,1000000L+it*33333L) }
                        require(xs.distinct().size >= 3) { "No intermediate motion: $xs" }
                    }
                } finally { reader.release() }
            }
        } finally { dir.deleteRecursively() }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun timelineRendersTrimSpeedAndMusic() {
        val source = java.io.File.createTempFile("timeline-source", ".mp4", app.cacheDir)
        val output = java.io.File.createTempFile("timeline-result", ".mp4", app.cacheDir)
        val done = java.util.concurrent.CompletableFuture<Unit>()
        try {
            context.assets.open("interview-brand-test.mp4").use { input ->
                source.outputStream().use { input.copyTo(it) }
            }
            val uri = android.net.Uri.fromFile(source)
            val still = java.io.File.createTempFile("timeline-photo", ".jpg", app.cacheDir)
            val image = android.graphics.Bitmap.createBitmap(300, 300, android.graphics.Bitmap.Config.ARGB_8888)
            image.eraseColor(android.graphics.Color.RED)
            still.outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
            image.recycle()
            val parts = listOf(
                TimelinePart(uri, 0, 2000, TimelineStyle(speed = 2f, muted = true, title = "First clip", filter = "Monochrome", keys = listOf(MotionKey(0, 1f, 0f, 0f), MotionKey(1900, 1.8f, .1f, 0f)))),
                TimelinePart(uri, 2000, 3500, TimelineStyle(mirror = true, cutaway = uri.toString(), cutawayOrigin = 2000)),
                TimelinePart(android.net.Uri.fromFile(still), 0, 500, TimelineStyle(photo = true, canvas = CanvasEdit(left=5, right=5, scale=80, x=10, blur=true))),
            )
            runOnMainSync {
                val engine = androidx.media3.transformer.Transformer.Builder(app)
                    .addListener(object : androidx.media3.transformer.Transformer.Listener {
                        override fun onCompleted(composition: androidx.media3.transformer.Composition, result: androidx.media3.transformer.ExportResult) {
                            done.complete(Unit)
                        }
                        override fun onError(composition: androidx.media3.transformer.Composition, result: androidx.media3.transformer.ExportResult, exception: androidx.media3.transformer.ExportException) {
                            done.completeExceptionally(exception)
                        }
                    }).build()
                engine.start(timelineComposition(parts, 480, 640, uri), output.absolutePath)
            }
            done.get(75, TimeUnit.SECONDS)
            val reader = android.media.MediaMetadataRetriever()
            try {
                reader.setDataSource(output.absolutePath)
                require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() in 2850L..3200L)
                require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
                val early = requireNotNull(reader.getFrameAtTime(400000, android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                try {
                    var largestChroma = 0
                    var darkest = 255
                    var brightest = 0
                    for (y in 16 until early.height - 16 step 14) for (x in 16 until early.width - 16 step 14) {
                        val color = early.getPixel(x, y)
                        val r = android.graphics.Color.red(color)
                        val g = android.graphics.Color.green(color)
                        val b = android.graphics.Color.blue(color)
                        largestChroma = maxOf(largestChroma, maxOf(r, g, b) - minOf(r, g, b))
                        darkest = minOf(darkest, g)
                        brightest = maxOf(brightest, g)
                    }
                    require(largestChroma < 24 && brightest - darkest > 50) { "Monochrome export lost tone or retained colour: $largestChroma, $darkest..$brightest" }
                } finally { early.recycle() }
                val middle = motionAt(parts.first().style.keys, 950)
                require(kotlin.math.abs(middle.zoom - 1.4f) < .001f && kotlin.math.abs(middle.x - .05f) < .001f)
                val tail = requireNotNull(reader.getFrameAtTime(2800000, android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                val edge = tail.getPixel(4, 4)
                require(android.graphics.Color.red(edge) > 140 && android.graphics.Color.green(edge) < 70) { "Canvas background did not fill the corner" }
                val center = tail.getPixel(tail.width / 2, tail.height / 2)
                tail.recycle()
                require(android.graphics.Color.red(center) > android.graphics.Color.green(center) + 100) { "Missing photo at end of timeline" }
                still.delete()
                val frame = requireNotNull(reader.getFrameAtTime(2400000))
                try { require(frame.width == 480 && frame.height == 640) } finally { frame.recycle() }
            } finally { reader.release() }
        } finally { source.delete(); output.delete() }
    }

    private fun subjectRecognitionRoutesSupportedTypes() {
        val sample = DevelopUgandaInterviewObservationEngine.InterviewOverlaySample(
            1000L, "", 0, emptyMap(), emptyList(), "A", 2, 17f, -12f, 4f)
        val panel = InterviewReadingPanel(
            DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary(listOf(sample), true, true),
            androidx.media3.effect.StaticOverlaySettings.Builder().build())
        val fixtureFile = java.io.File.createTempFile("interview-test-", ".mp4", app.cacheDir)
        val finished = java.util.concurrent.CompletableFuture<String>()
        try {
            context.assets.open("interview-render-test.mp4").use { source ->
                fixtureFile.outputStream().use { source.copyTo(it) }
            }
            runOnMainSync {
                DevelopUgandaInterviewAnnotatedExporter(app) { result -> finished.complete(result) }.enqueue(
                    android.net.Uri.fromFile(fixtureFile), "RENDER_TEST", DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary(listOf(sample), true, true))
            }
            val result = finished.get(65, TimeUnit.SECONDS)
            require(result.startsWith("INTERVIEW ANNOTATED COPY READY")) { result }
            val uri = android.net.Uri.parse(result.substringAfter("• ").trim())
            try {
                val reader = android.media.MediaMetadataRetriever()
                try {
                    reader.setDataSource(app, uri)
                    require(reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
                    val frame = requireNotNull(reader.getFrameAtTime(1_300_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                    var goldPixels = 0
                    for (y in frame.height / 2 until frame.height step 3) for (x in 0 until frame.width step 3) {
                        val c = frame.getPixel(x, y)
                        if (android.graphics.Color.red(c) > 175 && android.graphics.Color.green(c) > 125 &&
                            android.graphics.Color.blue(c) < android.graphics.Color.green(c) - 35) goldPixels++
                    }
                    require(goldPixels > 12) { "Export missing the amber face-area graph" }
                    frame.recycle()
                } finally { reader.release() }
            } finally { app.contentResolver.delete(uri, null, null) }
        } finally { fixtureFile.delete() }
        val before = panel.getBitmap(0L)
        val measured = panel.getBitmap(1_000_000L)
        require(!before.sameAs(measured))
        require(measured === panel.getBitmap(1_500_000L))
        require(!measured.sameAs(panel.getBitmap(4_000_000L)))
        val input = listOf("PERSON", "TRAIN", "DOG", "BIRD", "AIRPLANE", "CHAIR").map {
            DevelopUgandaTypedDetector.Subject(it, android.graphics.Rect(0, 0, 20, 20))
        }
        val expected = mapOf(
            "PERSON" to listOf("PERSON"), "ACTION" to listOf("PERSON"),
            "VEHICLE" to listOf("TRAIN"), "ANIMAL" to listOf("DOG"),
            "BIRD" to listOf("BIRD"), "AIRCRAFT" to listOf("AIRPLANE"),
            "AUTO TYPE" to listOf("PERSON", "TRAIN", "DOG", "BIRD", "AIRPLANE", "CHAIR"),
            "OFF" to emptyList(),
        )
        expected.forEach { (mode, labels) ->
            require(DevelopUgandaTypedDetector.subjectsFor(mode, input).map { it.label } == labels)
        }
        val texture = android.graphics.Bitmap.createBitmap(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            val tracker = PreviewDetailTracker()
            texture.eraseColor(android.graphics.Color.BLACK)
            require(tracker.update(texture, 1, 0.5f, 0.5f, emptyList()) == null)
            for (y in 47..53) for (x in 47..53) {
                if ((x * 3 + y * 7) % 5 < 2) texture.setPixel(x, y, android.graphics.Color.WHITE)
            }
            require(tracker.update(texture, 2, 0.5f, 0.5f, emptyList())?.label == "VISUAL DETAIL")
            texture.eraseColor(android.graphics.Color.BLACK)
            require(tracker.update(texture, 2, null, null, emptyList()) == null)
        } finally {
            texture.recycle()
        }
        val held = input.first()
        val near = held.copy(bounds = android.graphics.Rect(1, 1, 21, 21))
        val crossing = held.copy(bounds = android.graphics.Rect(4, 1, 24, 21))
        require(DevelopUgandaTypedDetector.followHeld(held, listOf(near)) == near)
        require(DevelopUgandaTypedDetector.followHeld(held, listOf(near, crossing)) == null)
        require(DevelopUgandaTypedDetector.followHeld(held, listOf(input[1])) == null)
        val lowerScore = input.first().copy(score = 0.40f)
        require(DevelopUgandaTypedDetector.subjectsFor("PERSON", listOf(lowerScore)) == listOf(lowerScore))
        require(DevelopUgandaTypedDetector.subjectsFor("PERSON", listOf(lowerScore), 0.55f).isEmpty())
        for (saved in listOf("AUTO TYPE", "PERSON", "VEHICLE", "ANIMAL", "BIRD", "AIRCRAFT", "ACTION")) {
            require(DevelopUgandaTypedDetector.restoreAtCameraLaunch(saved) == "OFF")
        }
        require(DevelopUgandaTypedDetector.restoreAtCameraLaunch("PRIMARY FACE") == "PRIMARY FACE")
        require(DevelopUgandaTypedDetector.restoreAtCameraLaunch(null) == "OFF")
    }

    private fun headAlignFocusRejectsProfileAndTinyFaces() {
        require(isHeadFocusPose(0.5f, 0.5f, 0.08f, 5f, -8f))
        require(!isHeadFocusPose(0.5f, 0.5f, 0.08f, 35f, 0f))
        require(!isHeadFocusPose(0.5f, 0.5f, 0.005f, 0f, 0f))
        require(!isHeadFocusPose(0.5f, 0.5f, 0.08f, 0f, Float.NaN))
    }

    private fun actionPriorityRejectsSharedMotion() {
        fun person(x: Int) = DevelopUgandaTypedDetector.Subject(
            "PERSON", android.graphics.Rect(x, 60, x + 85, 220),
        )
        val before = listOf(person(10), person(145), person(285))
        val pan = listOf(person(20), person(155), person(295))
        require(DevelopUgandaTypedDetector.actionCandidate(before, pan, null, 420, 420) == null)
        val mover = person(185)
        val action = listOf(pan[0], mover, pan[2])
        require(DevelopUgandaTypedDetector.actionCandidate(before, action, pan[0], 420, 420) == mover)
        require(DevelopUgandaTypedDetector.actionCandidate(before, action, mover, 420, 420) == null)
    }

    private fun motionEventsRespectPolarityAndReset() {
        val model = DevelopUgandaContrastEvents(3)
        val events = ByteArray(3)
        model.update(intArrayOf(40, 80, 25), 0.25f, events)
        require(events.contentEquals(byteArrayOf(0, 0, 0)))
        model.update(intArrayOf(65, 42, 27), 0.25f, events)
        require(events.contentEquals(byteArrayOf(1, -1, 0)))
        model.update(intArrayOf(65, 42, 38), 0.25f, events)
        require(events.contentEquals(byteArrayOf(0, 0, 1)))
        model.reset()
        model.update(intArrayOf(220, 0, 50), 0.25f, events)
        require(events.contentEquals(byteArrayOf(0, 0, 0)))
    }

    private fun nightPreviewEffectsCompile() {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        runOnMainSync {
            require(DevelopUgandaNightPreview.create("OFF") == null)
            for (mode in listOf("SOFT", "STRONG", "MONO")) {
                require(DevelopUgandaNightPreview.create(mode) != null) { "Missing $mode night preview effect" }
            }
        }
    }

    private fun tool01AssemblesSelectedClips() {
        val file = java.io.File.createTempFile("tool01-assembly-source", ".mp4", app.cacheDir)
        val completed = java.util.concurrent.CountDownLatch(1)
        val state = java.util.concurrent.atomic.AtomicReference("")
        lateinit var assembler: Tool01ClipAssembler
        try {
            context.assets.open("interview-render-test.mp4").use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = android.net.Uri.fromFile(file)
            runOnMainSync {
                assembler = Tool01ClipAssembler(app) { phase, message, _ ->
                    if (phase == "ready" || phase == "idle") {
                        state.set(message)
                        completed.countDown()
                    }
                }
                assembler.start(listOf(uri, uri))
            }
            require(completed.await(50, TimeUnit.SECONDS)) { "Tool 01 assembly timed out" }
            require(state.get().startsWith("2 clips assembled")) { state.get() }
        } finally {
            runOnMainSync { runCatching { assembler.dispose() } }
            file.delete()
        }
    }

    private fun cornerReplayIsPackaged() {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            app.resources.openRawResourceFd(R.raw.around_corner_replay).use { media ->
                retriever.setDataSource(media.fileDescriptor, media.startOffset, media.length)
                val duration = retriever.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_DURATION,
                )?.toLongOrNull()
                require(duration != null && duration in 33_000L..35_000L) {
                    "Around-the-corner replay did not contain the expected video"
                }
                val frame = checkNotNull(retriever.getFrameAtTime(1_000_000L))
                frame.recycle()
            }
        } finally {
            retriever.release()
        }
    }

    private fun typedTrackerDetectsPeopleAndVehicle() {
        val image = context.assets.open("tracker-bus.jpg").use {
            checkNotNull(android.graphics.BitmapFactory.decodeStream(it))
        }
        val sampled = android.graphics.Bitmap.createScaledBitmap(
            image, 420, (image.height.toFloat() * 420 / image.width).toInt(), false,
        )
        try {
            DevelopUgandaTypedDetector(app).use { detector ->
                val subjects = detector.detect(sampled)
                val bus = subjects.firstOrNull { it.label == "BUS" }
                    ?: error("Vehicle detector missed the bus fixture")
                require(subjects.any { it.label == "PERSON" }) { "Person detector missed the fixture" }
                val slightlyMoved = bus.copy(bounds = android.graphics.Rect(bus.bounds).apply { offset(5, 0) })
                require(DevelopUgandaTypedDetector.follow(bus, listOf(slightlyMoved)) == slightlyMoved)
                require(DevelopUgandaTypedDetector.follow(bus, listOf(slightlyMoved.copy(label = "PERSON"))) == null)
            }
        } finally {
            sampled.recycle()
            image.recycle()
        }
    }

    private fun instrumentDetailsStayCompactAndStateHonest() {
        val activity = startActivitySync(
            Intent(app, DevelopUgandaGeneralHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        lateinit var critical: TextView
        lateinit var unknown: TextView
        lateinit var telemetry: TextView
        lateinit var action: Button
        var shownDialog: android.app.AlertDialog? = null
        try {
            runOnMainSync {
                critical = TextView(activity).apply {
                    tag = "du_state_value"
                    text = "THERMAL CRITICAL"
                    DevelopUgandaBroadcastPresentation.refreshDynamicText(this)
                }
                unknown = TextView(activity).apply {
                    tag = "du_state_value"
                    text = "STORAGE UNKNOWN"
                    DevelopUgandaBroadcastPresentation.refreshDynamicText(this)
                }
                telemetry = TextView(activity).apply {
                    tag = "du_telemetry_value"
                    text = "164GB"
                    DevelopUgandaBroadcastPresentation.refreshDynamicText(this)
                }
                action = Button(activity).apply {
                    text = "APPLY"
                    DevelopUgandaBroadcastPresentation.styleDialogAction(
                        this,
                        DevelopUgandaFivemods8Theme.accent,
                        primary = true,
                    )
                }
                val dialog = android.app.AlertDialog.Builder(activity)
                    .setTitle("INSTRUMENT DETAIL")
                    .setMessage("Compact body text and one shared action language.")
                    .setNegativeButton("CANCEL", null)
                    .setPositiveButton("APPLY", null)
                    .create()
                shownDialog = dialog
                DevelopUgandaDialogStyler.show(dialog)
            }
            waitForIdleSync()

            require(critical.currentTextColor == DevelopUgandaFivemods8Theme.record) {
                "Measured critical state is not using record colour"
            }
            require(unknown.currentTextColor == DevelopUgandaFivemods8Theme.contentDim) {
                "Unknown state is not honestly dimmed"
            }
            val telemetrySp = telemetry.textSize / telemetry.resources.displayMetrics.scaledDensity
            require(telemetrySp in 12.75f..13.25f) { "Telemetry left the 13sp instrument step" }
            require(telemetry.typeface == android.graphics.Typeface.MONOSPACE) {
                "Telemetry is not using tabular monospace figures"
            }
            require(action.background is RippleDrawable && action.minHeight == 0) {
                "Compact outlined dialog action contract is missing"
            }

            val dialog = checkNotNull(shownDialog)
            val titleId = dialog.context.resources.getIdentifier("alertTitle", "id", "android")
            val title = dialog.findViewById<TextView>(titleId)
                ?: throw AssertionError("Dialog title is missing")
            val body = dialog.findViewById<TextView>(android.R.id.message)
                ?: throw AssertionError("Dialog body is missing")
            val positive = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
            val titleSp = title.textSize / title.resources.displayMetrics.scaledDensity
            val bodySp = body.textSize / body.resources.displayMetrics.scaledDensity
            val actionSp = positive.textSize / positive.resources.displayMetrics.scaledDensity
            require(titleSp in 15.75f..16.25f && bodySp in 12.75f..13.25f && actionSp in 12.75f..13.25f) {
                "Dialog typography escaped the 16/13/13 instrument scale"
            }
            require(positive.background is RippleDrawable) {
                "Dialog action bypassed shared outlined chrome"
            }
            require(dialog.window?.decorView?.elevation == 0f) {
                "Dialog depth shadow returned"
            }
        } finally {
            runOnMainSync {
                shownDialog?.dismiss()
                activity.finish()
            }
            waitForIdleSync()
        }
    }

    private fun findTagged(view: View, tag: String): List<View> {
        val found = mutableListOf<View>()
        if (view.tag == tag) found += view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) found += findTagged(view.getChildAt(index), tag)
        }
        return found
    }

    private fun awaitTagged(root: ViewGroup, tag: String, timeoutMs: Long): View {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            waitForIdleSync()
            val matches = findTagged(root, tag)
            if (matches.size == 1 && matches.single().parent != null) return matches.single()
            SystemClock.sleep(50L)
        }
        val count = findTagged(root, tag).size
        throw AssertionError("$tag did not attach exactly once within ${timeoutMs}ms; found $count")
    }

    private fun awaitFontScale(expected: Float, timeoutMs: Long) {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            waitForIdleSync()
            val current = app.resources.configuration.fontScale
            if (current in (expected - 0.01f)..(expected + 0.01f)) return
            SystemClock.sleep(50L)
        }
        throw AssertionError(
            "Android did not apply font scale $expected; current ${app.resources.configuration.fontScale}",
        )
    }

    private fun <T : View> findViews(view: View, type: Class<T>): List<T> {
        val found = mutableListOf<T>()
        if (type.isInstance(view)) {
            type.cast(view)?.let(found::add)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                found += findViews(view.getChildAt(index), type)
            }
        }
        return found
    }

    private fun awaitCompactTagged(root: ViewGroup, tag: String, timeoutMs: Long): View {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            waitForIdleSync()
            val match = findTagged(root, tag).singleOrNull()
            if (
                match != null &&
                match.parent != null &&
                root.width > 0 &&
                match.layoutParams.width > 0 &&
                match.width in 1 until root.width &&
                match.height > 0
            ) {
                return match
            }
            SystemClock.sleep(100L)
        }
        throw AssertionError("$tag did not reach compact Fold geometry within ${timeoutMs}ms")
    }

    private fun visibleText(view: View): List<TextView> {
        val found = mutableListOf<TextView>()
        if (view is TextView && view.visibility == View.VISIBLE) found += view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) found += visibleText(view.getChildAt(index))
        }
        return found
    }

    private fun findText(view: View, predicate: (String) -> Boolean): Boolean {
        if (view is TextView && view.visibility == View.VISIBLE && predicate(view.text.toString())) return true
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) if (findText(view.getChildAt(index), predicate)) return true
        }
        return false
    }

    companion object {
        private const val TEST_TIMEOUT_SECONDS = 90L
        private const val STATUS_START = 1
        private const val STATUS_OK = 0
        private const val STATUS_FAILURE = -2
    }
}
