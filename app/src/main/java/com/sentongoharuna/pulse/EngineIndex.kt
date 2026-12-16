package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context

internal object EngineIndex {
    val stages=listOf("Home","Prepare","Shoot","Direct","Review")
    val groups=listOf(41..44,45..52,53..67,68..73,74..80)
    val items=listOf(
        "41|Verified setups|Remember which lens, frame rate, colour format and stabilisation actually worked together in a saved clip. Show the test date.",
        "42|Crop quality calculator|Show how many real pixels remain after stabilisation, straightening and a vertical crop. Flag any export that would need enlarging.",
        "43|QMAIN setup comparison|Hold to preview your last tested setup. Show exactly which settings differ. Apply only after a tap and keep LUT visible.",
        "44|Recreate a take|Open a failed take with its reference frame, camera settings and fault time. Highlight changes needed before another attempt.",
        "45|Lens haze check|Compare a fixed subject before and after cleaning the lens. Flag contrast loss around bright lights as possible haze or flare.",
        "46|Five-zone sharpness test|Compare slanted edges and fine texture at the centre and all four corners of a saved photo. Record results by lens.",
        "47|Optical zoom guide|Compare the same distant lettering at neighbouring zoom settings. Mark where a real lens switch beats a crop in daylight or shade.",
        "48|Colour chart matching|Extend the grey-card tool with several colour patches. Save daylight and LED corrections per lens, applied only when selected.",
        "49|Motion blur estimate|Tap a moving subject. Estimate smear in pixels at the current shutter time and suggest a faster setting with its light cost.",
        "50|LED recording test|Record two short trials with shutter values you approve. Rank the saved clips by horizontal bands and brightness pulsing.",
        "51|Full recording rehearsal|Run 20 seconds with the selected microphone, stabilisation, frame rate, colour format and storage. Decode the file and report gaps.",
        "52|Near-to-far focus guide|Mark the closest and farthest details you need sharp. Estimate whether one focus point covers both or suggest a stack.",
        "53|RAW detail burst|Align small shifts between RAW frames to recover fine detail. Reject blurred or moving patches and keep a single original frame.",
        "54|Moving-subject HDR|Merge the static parts of different exposures. Use a single sharp exposure where a person or vehicle moves.",
        "55|All-in-focus photo|Combine the sharp regions of the existing near-to-far photo series into one image. Keep the source frames.",
        "56|Capture at the tap|Where supported, select the buffered still closest to the shutter tap. Show when flash or the capture mode prevents buffering.",
        "57|Pattern correction|Suppress false colour on roof sheets, grilles and patterned fabric only where repeated lines cause interference.",
        "58|Night action burst|Combine the cleanest background samples while keeping a sharp moment for a moving face or hand. Respect the chosen exposure limits.",
        "59|Selective sharpening|Let the operator choose where to strengthen fine edges. Use separate limits for skin, lettering and the background.",
        "60|Motion-aware video denoising|Align neighbouring frames to reduce noise in still shadows. Reduce blending around motion. Render a separate copy first.",
        "61|Focus breathing correction|Measure how framing changes during a focus pull and compensate with a calibrated crop. Preview the lost border first.",
        "62|Autofocus interruption delay|Choose how long to ignore someone crossing the shot and how quickly to refocus on the original subject when it reappears.",
        "63|Smoother lens changes|Match framing, colour and position through a lens switch. Offer a single-lens lock when the device cannot make a clean transition.",
        "64|Rolling shutter correction|Use sensor readout timing and gyroscope data to reduce leaning poles during pans. Show the crop before rendering a copy.",
        "65|Priority encoding|Tap a sign or face to ask a compatible encoder to allocate more detail there at the chosen bitrate.",
        "66|Recording protection|If recording starts to fall behind, slow optional scopes and previews first. Leave resolution, exposure and requested frame rate alone.",
        "67|Slow-motion quality check|Calculate the slowest playback speed using distinct captured frames. Mark where stretching further would require repeats or interpolation.",
        "68|Island focus watch|Pin a selected sign or eye. Compare its current detail with a sharp reference and log a time marker when sharpness falls.",
        "69|Fold dual magnifier|On the unfolded screen, keep the full composition beside two independently magnified regions. Tap between the regions on a phone.",
        "70|Remote recording confirmation|Show each camera’s recording acknowledgement, elapsed time, last update and preview delay. Flag stale views immediately.",
        "71|Live review copies|With explicit approval, send small preview segments to the selected editor during recording. Pause delivery first if recording suffers.",
        "72|Repeatable site framing|Mark three fixed points such as building corners. Show direction arrows and remaining alignment error against the previous visit.",
        "73|Independent wide and vertical framing|Preview two crops with separate subject centres. Save their movements for export from a single clean master.",
        "74|Full-resolution clip comparison|Align two clips, scrub together and slide a divider across matching native-resolution crops. Preserve portrait orientation.",
        "75|Frame-gap diagnosis|Compare capture timestamps, encoded presentation times and decoded motion to locate missing or repeated frames. Mark uncertain causes.",
        "76|Processing artefact inspector|Show where sharpening added halos, noise reduction left trails or compression erased fine texture. Tap a warning to inspect both versions.",
        "77|Ultra HDR photo editing|Transform the HDR brightness map with the image when cropping, rotating or correcting perspective. Label any SDR fallback clearly.",
        "78|Privacy gap review|Flag low-confidence frames and lost targets. Hold in-app sharing until the operator reviews uncertain spans or adds a mask.",
        "79|Construction change view|Align visits, mask passing objects and highlight likely structural changes. Offer a swipe comparison with the original dates.",
        "80|Social upload comparison|Compare the master, local export and a copy you re-import after posting. Save the best tested export recipe for each destination.",
    )
    fun name(n:Int)=if(n in 81..100)Clarity22.titles[n-81] else items[n-41].split('|')[1]
    fun hint(n:Int)=if(n in 81..100)Clarity22.hints[n-81] else items[n-41].substringAfterLast('|')
    fun group(n:Int)=if(n in 81..100)(n-81)/4 else groups.indexOfFirst{n in it}.coerceAtLeast(0)
    fun on(c:Context,p:Cam19,n:Int)=WorkflowSetup.prefs(c).getBoolean(Studio19.key(c,p,"on"+n),
        WorkflowSetup.prefs(c).getBoolean("engine.default."+n,n !in setOf(56,62,64,65,66,68,71)))
    fun routes(a:Activity)=(41..100).map{n->
        WorkflowRoute(stages[group(n).coerceAtLeast(1)],(if(n>=81 && group(n)==0)"Home · " else "")+"$n  "+name(n),"Engine20",false){
            open(a,DevelopUgandaModeProfiles.selected(a).page,n)
        }
    }
    fun open(a:Activity,p:Cam19,n:Int){
        val m=when(n){53,54,55,56,57,58,77,89,90,91,92,100 ->ShootMode.PHOTO;else->ShootMode.VIDEO}
        a.startActivity(ModeManager.intent(a,p,m).putExtra("duEngine20",n))
    }
}
