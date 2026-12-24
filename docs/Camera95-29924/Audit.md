# DU Camera 95.3 · APK audit

Compared the signed ARM64 V299.24 package with V299.23. The 79 activity names match. 77 are DU activities. Google supplies the other two. This is a manifest and source inventory. Screens exercised by the emulator suite are described in the [test guide](../Camera95-29924.md).

## Package and source checks

The only added permission is for Android AI Core. No permissions were removed.

~~~
uses-permission: name='com.google.android.apps.aicore.service.BIND_SERVICE'
77 activities mapped, 536 Kotlin files scanned
Availability assignments 179
Window dimming 10
Brightness overrides 4
Custom touch handlers 36
Blocking sleep candidates 3
~~~

## Activity inventory

The table shows which guidance is available to the common help panel. The two locked call interfaces provide a limited call-controls prompt. Secure and private surfaces suppress the control inspector.

| Activity | Help route | Guidance |
|---|---|---|
| GoogleApiActivity | Google | Managed by Google services |
| GmsBarcodeScanningDelegateActivity | Google | Managed by Google services |
| CameraIslandActivity | DU | Camera Island • Choose the lens and verify focus, exposure and sound before recording a short test. |
| CameraReportActivity | DU | Camera Report • Check temperature, storage and battery trend. Pause heavy effects if heat rises. |
| Chat86Activity | DU | Chat • Choose your recipient and verify delivery. Coach uses status information only. |
| Cinema94 | DU | Cinema • Confirm the lens and frame rate, then check exposure and the meter before recording. Review the file in Takes. |
| DevelopUgandaAllProCameraActivity | DU | All Pro Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaAudioGuardCameraActivity | DU | Audio Guard Camera • Run the microphone check. Listen for room noise and check eye focus before the interview. |
| DevelopUgandaAutoDirectorCameraActivity | DU | Auto Director Camera • Verify the connected view and delay before switching sources. Check the active recording indicator. |
| DevelopUgandaBrandMetadataActivity | DU | Brand Metadata • Verify attribution, usage rights and destination before sharing the finished story. |
| DevelopUgandaBuildingPhotoCameraActivity | DU | Building Photo Camera • Check the frame edges, focus on the subject and review sharpness at full size. |
| DevelopUgandaCameraActivity | DU | Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaCameraHealthActivity | DU | Camera Health • Check temperature, storage and battery trend. Pause heavy effects if heat rises. |
| DevelopUgandaColorStudioActivity | DU | Color Studio • Confirm the source colour profile. Compare a small adjustment with bypass and save a separate copy. |
| DevelopUgandaDeliveryQueueActivity | DU | Delivery Queue • Verify the destination and available space. Keep the source until you confirm the copy. |
| DevelopUgandaEditorActivity | DU | Editor • Keep the original. Preview a short section before applying changes to the whole take. |
| DevelopUgandaFivemods12FieldConsoleActivity | DU | Fivemods Field Console • Start in Prepare. Keep a project under Tasks to resume from the next unfinished step. |
| DevelopUgandaFocusAssistCameraActivity | DU | Focus Assist Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaGeneralHubActivity | DU | General Hub • Start in Prepare. Keep a project under Tasks to resume from the next unfinished step. |
| DevelopUgandaHorizonCameraActivity | DU | Horizon Camera • Level the horizon, brace your arms and compare a short moving take. |
| DevelopUgandaInterviewCameraActivity | DU | Interview Camera • Run the microphone check. Listen for room noise and check eye focus before the interview. |
| DevelopUgandaLiveActivity | DU | Live • Check the uplink, destination and sound with a private test before broadcasting. |
| DevelopUgandaMeteringLockCameraActivity | DU | Metering Lock Camera • Meter the subject and check highlights. Add light before raising sensitivity. |
| DevelopUgandaModeSignatureCameraActivity | DU | Mode Signature Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaNewsroomActivity | DU | Newsroom • Verify attribution, usage rights and destination before sharing the finished story. |
| DevelopUgandaNightIntelligenceCameraActivity | DU | Night Intelligence Camera • Meter the subject and check highlights. Add light before raising sensitivity. |
| DevelopUgandaNightPhotoCameraActivity | DU | Night Photo Camera • Meter the subject and check highlights. Add light before raising sensitivity. |
| DevelopUgandaPeoplePhotoCameraActivity | DU | People Photo Camera • Check the frame edges, focus on the subject and review sharpness at full size. |
| DevelopUgandaPhotoProCameraActivity | DU | Photo Pro Camera • Check the frame edges, focus on the subject and review sharpness at full size. |
| DevelopUgandaRtmpsLiveActivity | DU | Rtmps Live • Check the uplink, destination and sound with a private test before broadcasting. |
| DevelopUgandaSealVerificationActivity | DU | Seal Verification • Keep the unedited original and check its verification report before sharing. |
| DevelopUgandaSocialMediaCameraActivity | DU | Social Media Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaStatusCameraActivity | DU | Status Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaSteadyShotCameraActivity | DU | Steady Shot Camera • Level the horizon, brace your arms and compare a short moving take. |
| DevelopUgandaStoryPackagesActivity | DU | Story Packages • Select an original and review picture and sound. Save edits to a new file. |
| DevelopUgandaStoryPlayerActivity | DU | Story Player • Select an original and review picture and sound. Save edits to a new file. |
| DevelopUgandaThermalSafeCameraActivity | DU | Thermal Safe Camera • Check temperature, storage and battery trend. Pause heavy effects if heat rises. |
| DevelopUgandaTikTokCameraActivity | DU | Tik Tok Camera • Choose the lens and verify focus, exposure and sound before recording a short test. |
| DevelopUgandaV262RemoteDirectorActivity | DU | Remote Director • Verify the connected view and delay before switching sources. Check the active recording indicator. |
| DevelopUgandaV263MultiCamDirectorActivity | DU | Multi Cam Director • Verify the connected view and delay before switching sources. Check the active recording indicator. |
| DevelopUgandaV264LiveCutDirectorActivity | DU | Live Cut Director • Verify the connected view and delay before switching sources. Check the active recording indicator. |
| DevelopUgandaV265ProxySyncReviewActivity | DU | Proxy Sync Review • Verify the destination and available space. Keep the source until you confirm the copy. |
| DevelopUgandaV269SmartStoryDeskActivity | DU | Smart Story Desk • Select an original and review picture and sound. Save edits to a new file. |
| DevelopUgandaV274MediaVaultActivity | DU | Media Vault • Select an original and review picture and sound. Save edits to a new file. |
| DevelopUgandaV275CameraSettingsActivity | DU | Camera Settings • Change one setting, check its effect and use Apply to keep it. Review any restart prompt. |
| DevelopUgandaV275WorkflowSettingsActivity | DU | Workflow Settings • Change one setting, check its effect and use Apply to keep it. Review any restart prompt. |
| DevelopUgandaV276RecoveryCenterActivity | DU | Recovery Center • Select an original and review picture and sound. Save edits to a new file. |
| DevelopUgandaV277LightingExposureActivity | DU | Lighting Exposure • Meter the subject and check highlights. Add light before raising sensitivity. |
| DevelopUgandaVerifiedCameraActivity | DU | Verified Camera • Keep the unedited original and check its verification report before sharing. |
| DevelopUgandaVerifiedPhotoCameraActivity | DU | Verified Photo Camera • Keep the unedited original and check its verification report before sharing. |
| DuPhone76 | DU | Du Phone • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| DuRing76 | Call controls | Limited call help without access to personal data |
| FieldMonitor58Activity | DU | Field Monitor • Verify the connected view and delay before switching sources. Check the active recording indicator. |
| FieldStudioActivity | DU | Field Studio • Choose the lens and verify focus, exposure and sound before recording a short test. |
| GalleryActivity | DU | Gallery • Select an original and review picture and sound. Save edits to a new file. |
| GlassStudio93 | DU | Glass Studio • Change one setting, check its effect and use Apply to keep it. Review any restart prompt. |
| ImagingLabActivity | DU | Imaging Lab • Confirm the source colour profile. Compare a small adjustment with bypass and save a separate copy. |
| Incoming91 | Call controls | Limited call help without access to personal data |
| IslandAppCallsActivity | DU | Island App Calls • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| IslandBlocked69Activity | DU | Island Blocked • Review the blocked list before changing who can reach you. |
| IslandCentreActivity | DU | Island Centre • Choose your recipient and verify delivery. Coach uses status information only. |
| IslandConference69Activity | DU | Island Conference • Check access and the microphone before inviting participants. Confirm who can join. |
| IslandContactsSearch68Activity | DU | Island Contacts Search • Choose your recipient and verify delivery. Coach uses status information only. |
| IslandDialerActivity | DU | Island Dialer • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| IslandInCallActivity | DU | Island In Call • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| IslandInboxActivity | DU | Island Inbox • Choose your recipient and verify delivery. Coach uses status information only. |
| IslandLanCallActivity | DU | Island Lan Call • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| IslandPhoneBackup69Activity | DU | Island Phone Backup • Keep the current backup until you have checked a restored copy. |
| IslandPhoneSettingsActivity | DU | Island Phone Settings • Change one setting, check its effect and use Apply to keep it. Review any restart prompt. |
| IslandPhoneTest69Activity | DU | Island Phone Test • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| IslandPhoneWorkspace69Activity | DU | Island Phone Workspace • Check voice or video, microphone route and notification access. Test both directions on a locked phone. |
| IslandVoiceNotes68Activity | DU | Island Voice Notes • Choose your recipient and verify delivery. Coach uses status information only. |
| LocalDirectorMonitor | DU | Local Director Monitor • Verify the connected view and delay before switching sources. Check the active recording indicator. |
| MeetingLink80 | DU | Meeting Link • Check access and the microphone before inviting participants. Confirm who can join. |
| MotionActivity | DU | Motion • Keep the original. Preview a short section before applying changes to the whole take. |
| ProductionRunSheetActivity | DU | Production Run Sheet • Start in Prepare. Keep a project under Tasks to resume from the next unfinished step. |
| Studio943 | DU | Studio • Confirm the source colour profile. Compare a small adjustment with bypass and save a separate copy. |
| StudioPairActivity | DU | Studio Pair • Verify the destination and available space. Keep the source until you confirm the copy. |
| StudioRecordActivity | DU | Studio Record • Choose the lens and verify focus, exposure and sound before recording a short test. |

## Availability rules and performance review

These are static source matches. One action can change availability at several lines. Each match is a point to review. The final column links directly to the implementation. Other contextual hints are in Atlas953, Steps952 and LiveCoach.

| Source | Availability assignments | Explicit requirement annotations | Implementation |
|---|---:|---:|---|
| CameraToolsMenu | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/CameraToolsMenu.kt) |
| CardGlass17 | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/CardGlass17.kt) |
| Cinema94 | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Cinema94.kt) |
| Clarity | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Clarity.kt) |
| Contact54 | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Contact54.kt) |
| DetailDesk28 | 3 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DetailDesk28.kt) |
| DetailPanel | 7 | 7 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DetailPanel.kt) |
| DevelopUgandaCameraActivity | 10 | 9 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaCameraActivity.kt) |
| DevelopUgandaColorStudioActivity | 4 | 3 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaColorStudioActivity.kt) |
| DevelopUgandaCornerReplay | 8 | 8 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaCornerReplay.kt) |
| DevelopUgandaEditorActivity | 6 | 5 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaEditorActivity.kt) |
| DevelopUgandaGeneralHubActivity | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaGeneralHubActivity.kt) |
| DevelopUgandaReviewedCaptions | 4 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaReviewedCaptions.kt) |
| DevelopUgandaRtmpsLiveActivity | 4 | 4 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaRtmpsLiveActivity.kt) |
| DevelopUgandaStoryPackagesActivity | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaStoryPackagesActivity.kt) |
| DevelopUgandaStoryPlayerActivity | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaStoryPlayerActivity.kt) |
| DevelopUgandaV262RemoteDirector | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaV262RemoteDirector.kt) |
| DevelopUgandaV269SmartStoryDesk | 2 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaV269SmartStoryDesk.kt) |
| DuLiveText | 3 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/DuLiveText.kt) |
| Engine20 | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Engine20.kt) |
| FieldMonitor | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/FieldMonitor.kt) |
| Finder54 | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Finder54.kt) |
| FringeDialog | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/FringeDialog.kt) |
| GalleryActivity | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/GalleryActivity.kt) |
| GlassStudio93 | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/GlassStudio93.kt) |
| HighlightProtect | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/HighlightProtect.kt) |
| ImagingLabActivity | 10 | 10 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/ImagingLabActivity.kt) |
| ImagingLookPicker | 3 | 3 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/ImagingLookPicker.kt) |
| InterfaceStudio | 3 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/InterfaceStudio.kt) |
| InterviewPlayback49 | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/InterviewPlayback49.kt) |
| IslandLanCallActivity | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/IslandLanCallActivity.kt) |
| IslandTools26 | 3 | 3 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/IslandTools26.kt) |
| LensGlass16 | 6 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/LensGlass16.kt) |
| LightScopeDeck | 5 | 5 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/LightScopeDeck.kt) |
| LiveDesk21 | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/LiveDesk21.kt) |
| LiveIsland | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/LiveIsland.kt) |
| MainActivity | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/MainActivity.kt) |
| MixedPanel | 6 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/MixedPanel.kt) |
| ModeManager | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/ModeManager.kt) |
| MotionActivity | 5 | 5 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/MotionActivity.kt) |
| MotionHistoryDeck | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/MotionHistoryDeck.kt) |
| NightViewDeck | 4 | 4 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/NightViewDeck.kt) |
| OperatorWorkflow | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/OperatorWorkflow.kt) |
| PictureDesk31 | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/PictureDesk31.kt) |
| RecordingResolution | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/RecordingResolution.kt) |
| ResolutionReceipt | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/ResolutionReceipt.kt) |
| Share86 | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Share86.kt) |
| SkinDesk30 | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/SkinDesk30.kt) |
| Spectrum18 | 2 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Spectrum18.kt) |
| SpotColour | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/SpotColour.kt) |
| SteadyPanel | 6 | 6 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/SteadyPanel.kt) |
| Studio62 | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Studio62.kt) |
| StudioPairActivity | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/StudioPairActivity.kt) |
| StudioRecordActivity | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/StudioRecordActivity.kt) |
| SwitchFinder | 2 | 2 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/SwitchFinder.kt) |
| TabletopCameraLayout | 5 | 5 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/TabletopCameraLayout.kt) |
| TakePlayback40 | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/TakePlayback40.kt) |
| TakeReplayDesk | 7 | 7 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/TakeReplayDesk.kt) |
| TakeReviewControls | 1 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/TakeReviewControls.kt) |
| Top62 | 1 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/Top62.kt) |
| VideoDesk | 2 | 1 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/VideoDesk.kt) |
| ViewfinderControls | 10 | 0 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/ViewfinderControls.kt) |
| VoiceCut09 | 8 | 8 | [Source](../../app/src/main/java/com/sentongoharuna/pulse/VoiceCut09.kt) |

## Display, custom input and timing review points

Window dimming is separate from camera foreground shading. The colour picker joins panel dimming. Temporary Coach brightness restores when the panel closes. Live Desk and broadcast controls let the operator change actual display brightness. Sleep matches include media processing and thermal pacing. This check cannot measure dropped frames or establish that every path is free of stalls.

### Window dimming

- [CoachPanel95 · line 408](../../app/src/main/java/com/sentongoharuna/pulse/CoachPanel95.kt#L408)
- [DevelopUgandaFieldIntelligencePanel · line 441](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaFieldIntelligencePanel.kt#L441)
- [DevelopUgandaNavySheet · line 193](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaNavySheet.kt#L193)
- [IslandHub26 · line 176](../../app/src/main/java/com/sentongoharuna/pulse/IslandHub26.kt#L176)
- [LensGlass16 · line 124](../../app/src/main/java/com/sentongoharuna/pulse/LensGlass16.kt#L124)
- [LensGlass16 · line 267](../../app/src/main/java/com/sentongoharuna/pulse/LensGlass16.kt#L267)
- [Looks20 · line 251](../../app/src/main/java/com/sentongoharuna/pulse/Looks20.kt#L251)
- [Looks20 · line 265](../../app/src/main/java/com/sentongoharuna/pulse/Looks20.kt#L265)
- [MainCameraAdjustments · line 61](../../app/src/main/java/com/sentongoharuna/pulse/MainCameraAdjustments.kt#L61)
- [Spectrum18 · line 459](../../app/src/main/java/com/sentongoharuna/pulse/Spectrum18.kt#L459)

### Brightness

- [Assist951 · line 21](../../app/src/main/java/com/sentongoharuna/pulse/Assist951.kt#L21)
- [Assist951 · line 26](../../app/src/main/java/com/sentongoharuna/pulse/Assist951.kt#L26)
- [DevelopUgandaBroadcastCameraChrome · line 310](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaBroadcastCameraChrome.kt#L310)
- [LiveDesk21 · line 243](../../app/src/main/java/com/sentongoharuna/pulse/LiveDesk21.kt#L243)

### Touch handling

- [Cinema94 · line 504](../../app/src/main/java/com/sentongoharuna/pulse/Cinema94.kt#L504)
- [ClarityLoupe · line 88](../../app/src/main/java/com/sentongoharuna/pulse/ClarityLoupe.kt#L88)
- [ClarityRack · line 274](../../app/src/main/java/com/sentongoharuna/pulse/ClarityRack.kt#L274)
- [Cloud54 · line 37](../../app/src/main/java/com/sentongoharuna/pulse/Cloud54.kt#L37)
- [CompositeControls · line 77](../../app/src/main/java/com/sentongoharuna/pulse/CompositeControls.kt#L77)
- [DevelopUgandaEditorActivity · line 2244](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaEditorActivity.kt#L2244)
- [DevelopUgandaFivemods8Theme · line 159](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaFivemods8Theme.kt#L159)
- [DevelopUgandaParts9And10 · line 491](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaParts9And10.kt#L491)
- [DevelopUgandaV242QualityMatchPro · line 3947](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaV242QualityMatchPro.kt#L3947)
- [DevelopUgandaV242QualityMatchPro · line 4188](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaV242QualityMatchPro.kt#L4188)
- [EngineReview · line 15](../../app/src/main/java/com/sentongoharuna/pulse/EngineReview.kt#L15)
- [GalleryComparisonPanes · line 120](../../app/src/main/java/com/sentongoharuna/pulse/GalleryComparisonPanes.kt#L120)
- [GradeControls · line 106](../../app/src/main/java/com/sentongoharuna/pulse/GradeControls.kt#L106)
- [KeyframeGraph · line 46](../../app/src/main/java/com/sentongoharuna/pulse/KeyframeGraph.kt#L46)
- [Lens63 · line 94](../../app/src/main/java/com/sentongoharuna/pulse/Lens63.kt#L94)
- [LightField · line 256](../../app/src/main/java/com/sentongoharuna/pulse/LightField.kt#L256)
- [LiveIsland · line 215](../../app/src/main/java/com/sentongoharuna/pulse/LiveIsland.kt#L215)
- [LutComparisonView · line 48](../../app/src/main/java/com/sentongoharuna/pulse/LutComparisonView.kt#L48)
- [MainExposureScale · line 123](../../app/src/main/java/com/sentongoharuna/pulse/MainExposureScale.kt#L123)
- [MixedScope · line 81](../../app/src/main/java/com/sentongoharuna/pulse/MixedScope.kt#L81)
- [ParticipantDesk · line 250](../../app/src/main/java/com/sentongoharuna/pulse/ParticipantDesk.kt#L250)
- [PhotoControls · line 122](../../app/src/main/java/com/sentongoharuna/pulse/PhotoControls.kt#L122)
- [PictureDial23 · line 75](../../app/src/main/java/com/sentongoharuna/pulse/PictureDial23.kt#L75)
- [Precision93 · line 99](../../app/src/main/java/com/sentongoharuna/pulse/Precision93.kt#L99)
- [RecognitionReferenceDesk · line 173](../../app/src/main/java/com/sentongoharuna/pulse/RecognitionReferenceDesk.kt#L173)
- [ShootingDial · line 513](../../app/src/main/java/com/sentongoharuna/pulse/ShootingDial.kt#L513)
- [ShotComparison · line 158](../../app/src/main/java/com/sentongoharuna/pulse/ShotComparison.kt#L158)
- [SkinDesk30 · line 215](../../app/src/main/java/com/sentongoharuna/pulse/SkinDesk30.kt#L215)
- [Spectrum18 · line 182](../../app/src/main/java/com/sentongoharuna/pulse/Spectrum18.kt#L182)
- [SpotColour · line 300](../../app/src/main/java/com/sentongoharuna/pulse/SpotColour.kt#L300)
- [Studio943 · line 280](../../app/src/main/java/com/sentongoharuna/pulse/Studio943.kt#L280)
- [Studio943 · line 371](../../app/src/main/java/com/sentongoharuna/pulse/Studio943.kt#L371)
- [Studio943 · line 424](../../app/src/main/java/com/sentongoharuna/pulse/Studio943.kt#L424)
- [TakeReplayDesk · line 570](../../app/src/main/java/com/sentongoharuna/pulse/TakeReplayDesk.kt#L570)
- [Top62 · line 111](../../app/src/main/java/com/sentongoharuna/pulse/Top62.kt#L111)
- [WorkflowMap · line 183](../../app/src/main/java/com/sentongoharuna/pulse/WorkflowMap.kt#L183)

### Pacing

- [CineMedia94 · line 112](../../app/src/main/java/com/sentongoharuna/pulse/CineMedia94.kt#L112)
- [DevelopUgandaClipQc · line 398](../../app/src/main/java/com/sentongoharuna/pulse/DevelopUgandaClipQc.kt#L398)
- [TakeAudit53 · line 16](../../app/src/main/java/com/sentongoharuna/pulse/TakeAudit53.kt#L16)

## Compiled package comparison

Android SDK apkanalyzer decoded both signed manifests. The table counts declarations that explicitly set android:exported to true. The component names, exported attributes, component permissions, read and write permissions and URI grant flags match V299.23. This comparison covers manifest declarations. Android can also register receivers at runtime.

| Component | 95.2 | 95.3 | Explicitly exported in 95.3 |
|---|---:|---:|---:|
| activity | 79 | 79 | 3 |
| activity-alias | 0 | 0 | 0 |
| service | 21 | 21 | 5 |
| receiver | 28 | 28 | 5 |
| provider | 4 | 4 | 0 |

The application ID remains com.sentongoharuna.pulse.camera90. The minimum Android API is 24 and the target is 36. The AI Core SDK adds a package query for com.google.android.aicore alongside its service permission. Backup is disabled. This APK is debuggable and signed for testing. Use a production signing and distribution process before public rollout.

ZIP integrity and duplicate path checks passed across 1396 entries, including 9 DEX files and 28 ARM64 native libraries. These checks cannot detect every runtime or device-specific defect.

APK SHA-256

~~~
5a9b607258cbda0813e5ee7aabaa681349e0cd3ae48af3b47cb7c008717a0953
~~~

## Android 15 emulator observations

The test launched DU twice after a force stop on each display. It also opened the camera with permission denied, checked the dimmed panel and the restored preview, and exercised Cinematic recording and grading. The virtual cameras produced uneven timing in silent 720p video. The recording checks establish that the files can be recorded, inspected and rendered. They do not establish smooth capture at the selected project frame rate. Compare a short recording on the Samsung with these measurements before using the build for production.

| Display | Launch to streaming in ms | Recorded fps | Time gaps | Uneven steps | Project fps |
|---|---|---:|---:|---:|---:|
| phone | 14694, 7230 | 11.07 | 10 | 42 | 25 |
| fold | 12680, 3984 | 13.19 | 10 | 49 | 25 |

The [instrumentation test](../../app/src/androidTest/java/com/sentongoharuna/pulse/GlassProof16.kt#L134) read the Coach reply directly. It found 1/50 for 25 fps and 1/120 for the 60 fps follow-up. Android blocks screen capture in that private question window, so the gallery shows the Coach guide instead. The download includes 74 screenshots and two launcher icon renders from Android.
