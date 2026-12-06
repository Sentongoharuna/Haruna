package com.sentongoharuna.pulse

internal object LiveCoachCopy {
    private val entries = listOf(
        "find and follow" to "Tap a coloured region or describe its colour and shape. Check the first outline, then follow it through the clip. Reopen this tool to brighten the selection or soften its background.",
        "Multi-camera" to "Select camera A and mark a visible event. Find the same event in the next clip, camera B, then confirm the switch. The exported sequence keeps camera A audio.",
        "Dialogue cleanup" to "Apply noise reduction, speech enhancement or loudness normalisation to the selected clip. Preview the rendered result or use Undo.",
        "Titles and captions" to "Import a timed subtitle file or generate a speech draft. Review the words and times, select a caption style, then export the timeline.",
        "Automatic edits" to "Choose scene cuts, assemble confirmed captioned passages or generate a narration soundtrack from text.",
        "tracking and picture repair" to "Select a timeline clip. Open this section to follow a subject, steady the frame, adjust lighting or smooth flicker. Play the edited clip to check the result.",
        "track a person" to "Select a shot with a visible face. This samples face positions and reframes the shot to follow the person. Check the crop as they move.",
        "track a selected object" to "Tap a distinctive detail on the first frame, such as the corner of a logo. Tap Track. The crop follows matching detail and holds its last position when the match is uncertain.",
        "tap a distinct detail" to "Tap a textured feature on the subject, then choose Track. A plain wall or a changing reflection is harder to follow.",
        "stabilise" to "Choose Light, Balanced or Strong for the amount of handheld shake. Preview straight lines and the edges of the frame after processing.",
        "light · small shakes" to "Use Light for a mostly steady interview or small hand movements. Compare the repaired shot with the source using Undo.",
        "balanced" to "For stabilisation, Balanced searches a wider area for camera movement. For flicker, Balanced averages brightness over seven frames.",
        "strong · larger shakes" to "Use Strong for larger handheld movements. Check the frame edges and any deliberate pan after rendering.",
        "relight" to "Choose Lift shadows for a dark guest, Soften highlights for a bright scene, or Centre fill light to brighten the middle. Review skin tones after processing.",
        "lift shadows" to "Brightens the darker tones more than the highlights. Try this when the guest is darker than the background.",
        "soften highlights" to "Lowers bright tones and gently reshapes contrast. Detail already clipped in the source cannot be recovered.",
        "centre fill light" to "Adds more brightness near the centre of the picture. Use it when the subject is near the middle of the frame.",
        "reduce flicker" to "Smooths changes in brightness between frames. Start with seven frames. Use three for faster lighting changes or fifteen for a longer average.",
        "short · 3 frames" to "Averages brightness over three frames. This reacts quickly to real changes in lighting.",
        "long · 15 frames" to "Averages brightness over fifteen frames. Check intentional light changes for excessive smoothing.",
        "timeline" to "Build the sequence here. Add clips, select one to edit, then use Export timeline to save the complete cut.",
        "add clips" to "Choose videos or photos from your device. Each item becomes a clip in the timeline.",
        "move up" to "Move the selected clip or group earlier in the sequence.",
        "move down" to "Move the selected clip or group later in the sequence.",
        "assemble brand" to "Assemble compatible camera takes into a branded output. Use Export timeline for a general edit with imported media.",
        "select next" to "Select the next clip in sequence and load it in the preview.",
        "preview clip" to "Load the selected clip in the viewer. Use the playhead to choose a split, freeze frame or keyframe.",
        "filmstrip" to "The thumbnails show successive moments in the selected clip. Use the playhead for timing and the In and Out markers for your cut.",
        "set in" to "Move the playhead to the first frame you want to keep, then set the start of the cut here.",
        "set out" to "Move the playhead to the last part you want to keep, then set the end of the cut here.",
        "reset cut" to "Restore the full trim range for the loaded clip.",
        "clip tools" to "Trim, split, duplicate, remove a middle section or detect scene changes in the selected clip.",
        "picture & text" to "Change the selected clip’s colour, title, orientation or animation. Preview the clip to choose a keyframe time.",
        "colour grading" to "Adjust the picture with film looks, LUTs, selective colour and tone curves. Apply the change to preview it.",
        "keyframes and animation" to "Save a keyframe at the playhead, move forward and save a second set of values. The editor animates between them.",
        "music" to "Choose a soundtrack for the timeline. Export the timeline to hear it with the clips.",
        "layers" to "Place a photo or video above the selected shot. Use Manage overlays to position it, blend it or remove a background.",
        "canvas" to "Set the output shape, then choose how the clip fits. Crop, reposition or use a blurred background to fill unused space.",
        "speed and time" to "Adjust playback speed, reverse the selected clip, freeze a frame or build a speed ramp.",
        "transitions" to "Select the first of two neighbouring clips, choose a transition and choose its duration.",
        "effects" to "Choose a visual treatment and adjust its strength. Select Original to clear the shot effect.",
        "stickers" to "Choose, import or describe a sticker. After adding it, set its size and position as an overlay.",
        "export timeline" to "Render the clips, edits and soundtrack into a saved video. Wait for the success message before opening the result.",
        "quick cut" to "Load a source, set its In and Out points, then save the selected part.",
        "undo" to "Restore the state before the last timeline edit.",
        "redo" to "Reapply a timeline edit that you undid.",
        "output" to "Choose delivery settings or review a saved result. Check frame size and orientation before export.",
        "focus confirmed" to "The camera reported a successful focus result. A tracking indicator separately identifies the selected subject.",
        "subject recognition" to "Use the active detector to select a subject in the preview. Watch its bracket for tracking status.",
        "histogram" to "Read the distribution of image brightness from shadows on the left to highlights on the right.",
        "exposure" to "Check image brightness. Use the available exposure controls and preview highlight detail before recording.",
        "interview read" to "Choose which measured interview observations to show. Review the readings alongside the footage and their timestamps.",
        "graph video" to "Open the saved interview video with its readings and graphs once rendering finishes.",
        "shutter" to "Adjust exposure time where the camera supports manual control. Longer exposure can increase motion blur.",
        "white balance" to "Set the colour balance for the scene lighting. Check a neutral object in the preview.",
        "lut" to "Apply a colour lookup table. Review its effect on skin tones and highlights.",
        "settings" to "Open the configuration for this screen or camera mode and choose the control you want to adjust.",
        "record" to "Use the recording control to begin or end a take. Check the recording indicator and elapsed time.",
        "delivery queue" to "Review the items waiting for delivery and inspect their current status.",
        "media vault" to "Find recorded media and open the selected take for review or editing.",
        "seal verification" to "Choose the saved item and inspect the verification result shown for that item.",
        "recovery" to "Review camera or workflow problems and the recovery actions available on this screen.",
        "sync" to "Review synchronisation status and the matching sources before confirming the operation.",
        "rtmps" to "Configure the streaming destination and check its connection status before going live.",
        "thermal" to "Read the device’s reported thermal state while the camera is operating.",
        "microphone" to "Check the active audio input and its level before recording.",
        "metadata" to "Review identifying details attached to the take or project before saving or delivery.",
        "guides" to "Choose the framing aids you want to see while composing the shot."
    )
    fun authored(label:String):String? {
        val normalized=label.trim().lowercase()
        return entries.firstOrNull { normalized==it.first }?.second ?:
            entries.firstOrNull { it.first.length>=5 && normalized.contains(it.first) }?.second
    }
    fun page(name:String):String=when {
        name.contains("EditorActivity")->"The viewer shows the selected shot. Timeline arranges your clips, Quick cut trims a source and Output contains delivery settings and saved results."
        name.contains("InterviewCamera")->"Frame the guest in the preview. Use Settings for interview options. Monitor tracking, focus and audio while recording, then review the saved readings."
        name.contains("CameraActivity")->"Use the preview to compose the shot. Settings controls this camera mode. Status readouts show what the camera reports while you work."
        name.contains("Settings")->"Choose a setting to inspect or change it. Selected values and switches show the current configuration."
        name.contains("Director")->"Select a source and check its preview and status before directing or switching a shot."
        name.contains("LiveActivity")->"Review the preview, microphone and connection status before starting a live session."
        name.contains("Hub")->"Choose a camera or workflow to open it. Live Coach follows you to the next screen."
        else->"Use the screen guide to inspect the controls and readouts here. Scroll the page to bring more tools into view."
    }
}
