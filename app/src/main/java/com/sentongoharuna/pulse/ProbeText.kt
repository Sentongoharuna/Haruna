package com.sentongoharuna.pulse

import android.hardware.camera2.CameraCharacteristics as Key
import android.hardware.camera2.params.DynamicRangeProfiles as Profile
import android.os.Build
import android.util.Range
import android.util.Size
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One set of readings for the screen, the local log and the file the operator can share. */
internal object ProbeText {
    const val unknown="Not reported"
    const val scope="Camera specifications only. Check resolution, frame rate and HDR together in a recording test."
    data class Group(val title:String,val rows:List<Pair<String,String>>)
    fun date(ms:Long)=SimpleDateFormat("dd MMM yyyy  HH:mm:ss Z",Locale.US).format(Date(ms))
    fun device()=listOf(Build.MANUFACTURER,Build.MODEL).joinToString(" ")+"   ·   Android "+Build.VERSION.RELEASE+"   ·   API "+Build.VERSION.SDK_INT
    private fun number(value:Double)=String.format(Locale.US,"%.4f",value).trimEnd('0').trimEnd('.')
    private fun yn(value:Boolean?)=when(value){true->"Yes";false->"No";null->unknown}
    private fun List<String>?.names()=this?.joinToString("   ·   ")?.ifEmpty{"None listed"} ?: unknown
    fun facing(l:LensReport)=when(l.characteristics?.get(Key.LENS_FACING)){
        Key.LENS_FACING_FRONT->"Front"
        Key.LENS_FACING_BACK->"Rear"
        Key.LENS_FACING_EXTERNAL->"External"
        else->"Camera"
    }
    fun level(l:LensReport)=when(val v=l.characteristics?.get(Key.INFO_SUPPORTED_HARDWARE_LEVEL)){
        Key.INFO_SUPPORTED_HARDWARE_LEVEL_3->"Level 3"
        Key.INFO_SUPPORTED_HARDWARE_LEVEL_FULL->"Full"
        Key.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED->"Limited"
        Key.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY->"Legacy"
        Key.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL->"External"
        null->unknown
        else->"Level $v"
    }
    fun focus(distance:Float?,calibration:Int?):String {
        if(distance==null || !distance.isFinite() || distance<0f)return unknown
        if(distance==0f)return "Fixed focus"
        val n=number(distance.toDouble())
        return when(calibration){
            Key.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_CALIBRATED -> "0–$n D · infinity to "+number(100.0/distance)+" cm"
            Key.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_APPROXIMATE -> "0–$n D · approx. "+number(100.0/distance)+" cm nearest"
            else -> "0–$n · uncalibrated lens units"
        }
    }
    private fun range(r:Range<Int>)=if(r.lower==r.upper)"${r.upper}" else "${r.lower}–${r.upper}"
    fun res(s:Size)="${s.width}×${s.height}"
    private fun sizes(list:List<Size>?)=list?.map(::res).names()
    private fun profile(n:Long)=when(n){
        Profile.STANDARD->"SDR"
        Profile.HLG10->"HLG10"
        Profile.HDR10->"HDR10"
        Profile.HDR10_PLUS->"HDR10+"
        Profile.DOLBY_VISION_10B_HDR_REF->"Dolby Vision 10-bit HDR reference"
        Profile.DOLBY_VISION_10B_HDR_REF_PO->"Dolby Vision 10-bit HDR reference PO"
        Profile.DOLBY_VISION_10B_HDR_OEM->"Dolby Vision 10-bit HDR OEM"
        Profile.DOLBY_VISION_10B_HDR_OEM_PO->"Dolby Vision 10-bit HDR OEM PO"
        Profile.DOLBY_VISION_8B_HDR_REF->"Dolby Vision 8-bit HDR reference"
        Profile.DOLBY_VISION_8B_HDR_REF_PO->"Dolby Vision 8-bit HDR reference PO"
        Profile.DOLBY_VISION_8B_HDR_OEM->"Dolby Vision 8-bit HDR OEM"
        Profile.DOLBY_VISION_8B_HDR_OEM_PO->"Dolby Vision 8-bit HDR OEM PO"
        else->"Profile $n"
    }
    private fun extensions(e:ExtensionReadout)=listOf("Night "+yn(e.night),"HDR "+yn(e.hdr),e.note)
        .filter{it.isNotEmpty()}.joinToString("   ·   ")
    fun groups(l:LensReport):List<Group> = buildList {
        val c=l.characteristics
        fun addGroup(title:String,block:MutableList<Pair<String,String>>.()->Unit){
            add(Group(title,buildList(block)))
        }
        addGroup("Lens and camera ID") {
            add("Camera ID" to l.id)
            add("Access" to if(l.publicId)"Listed by Android" else "Physical lens via parent only")
            if(l.parents.isNotEmpty())add("Parent IDs" to l.parents.names())
            if(l.publicId)add("Physical IDs" to if(Build.VERSION.SDK_INT<28)"Requires Android 9" else l.children.names())
            add("Hardware level" to level(l))
            add("Focal lengths" to c?.get(Key.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.map { "$it mm" }.names())
            if(l.warnings.isNotEmpty())add("Read limits" to l.warnings.joinToString("\n"))
        }
        if(c!=null){
            addGroup("Capture capabilities") {
                add("RAW" to yn(l.has(Key.REQUEST_AVAILABLE_CAPABILITIES_RAW)))
                add("Manual sensor" to yn(l.has(Key.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)))
                add("Burst capture" to yn(l.has(Key.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE)))
                add("High-speed video" to yn(l.has(Key.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO)))
                add("10-bit dynamic range" to if(Build.VERSION.SDK_INT>=33)yn(l.has(Key.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT)) else "Requires Android 13")
                add("Logical multi-camera" to if(Build.VERSION.SDK_INT>=28)yn(l.has(Key.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA)) else "Requires Android 9")
                add("All capability codes" to l.capabilities?.sorted()?.map { it.toString() }.names())
            }
            addGroup("Exposure and focus") {
                add("ISO" to (c[Key.SENSOR_INFO_SENSITIVITY_RANGE]?.let(::range) ?: unknown))
                add("Exposure time" to (c[Key.SENSOR_INFO_EXPOSURE_TIME_RANGE]?.let{
                    number(it.lower/1e6)+"–"+number(it.upper/1e6)+" ms  (${it.lower}–${it.upper} ns)"
                } ?: unknown))
                add("Max frame duration" to (c[Key.SENSOR_INFO_MAX_FRAME_DURATION]?.let{number(it/1e6)+" ms"} ?: unknown))
                add("Focus distance" to focus(c[Key.LENS_INFO_MINIMUM_FOCUS_DISTANCE],c[Key.LENS_INFO_FOCUS_DISTANCE_CALIBRATION]))
                add("AE lock" to yn(c[Key.CONTROL_AE_LOCK_AVAILABLE]))
                add("AWB lock" to yn(c[Key.CONTROL_AWB_LOCK_AVAILABLE]))
                val step=c[Key.CONTROL_AE_COMPENSATION_STEP]?.toDouble()?.takeIf{it.isFinite() && it>0}
                val ev=c[Key.CONTROL_AE_COMPENSATION_RANGE]
                add("EV compensation" to when{
                    ev==null->unknown
                    ev.lower==0 && ev.upper==0->"Fixed at 0"
                    step==null->"Indices "+range(ev)
                    else->number(ev.lower*step)+" to "+number(ev.upper*step)+" EV · step "+number(step)
                })
            }
            addGroup("Stabilisation and dynamic range") {
                add("Optical (OIS)" to c[Key.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION]?.map {
                    when(it){Key.LENS_OPTICAL_STABILIZATION_MODE_OFF->"Off";Key.LENS_OPTICAL_STABILIZATION_MODE_ON->"On";else->"Mode $it"}
                }.names())
                add("Video (EIS)" to c[Key.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES]?.map {
                    when(it){Key.CONTROL_VIDEO_STABILIZATION_MODE_OFF->"Off";Key.CONTROL_VIDEO_STABILIZATION_MODE_ON->"On"
                        Key.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION->"Preview stabilisation";else->"Mode $it"}
                }.names())
                val unavailable=if(Build.VERSION.SDK_INT<33)"Requires Android 13" else unknown
                add("Profiles" to (l.dynamicRanges?.sorted()?.map(::profile)?.names() ?: unavailable))
                add("HLG10" to (l.dynamicRanges?.let{yn(Profile.HLG10 in it)} ?: unavailable))
                add("HDR10" to (l.dynamicRanges?.let{yn(Profile.HDR10 in it)} ?: unavailable))
            }
        }
        addGroup("Photo extensions") {
            add("CameraX" to extensions(l.cameraX))
            add("Camera2 vendor" to extensions(l.vendor))
        }
        if(c==null)return@buildList
        addGroup("Frame rates") {
            add("Normal AE maximum" to (l.topRegular?.let{"$it fps"} ?: unknown))
            add("AE ranges (fps)" to l.regularFps?.map(::range).names())
            add("High-speed maximum" to (l.topFast?.let{"$it fps"} ?: if(l.fast?.isEmpty()==true)"None listed" else unknown))
            l.fast?.forEach { (s,ranges)->add("High speed "+res(s) to ranges?.map(::range).names()) }
        }
        addGroup("Output sizes") {
            l.formats.forEach { (format,out) ->
                add(format to sizes(out.normal))
                if(!out.highResolution.isNullOrEmpty())add("$format · high resolution" to sizes(out.highResolution))
                if(!out.maximumPixelMode.isNullOrEmpty())add("$format · maximum pixel mode" to sizes(out.maximumPixelMode))
            }
        }
        addGroup("Video timing limits") {
            add("Single stream" to "Estimates from minimum frame duration. The encoder, other streams and AE can lower the rate.")
            val d=l.recordDurationsNs
            if(d.isNullOrEmpty())add("Recorder sizes" to if(d==null)unknown else "None listed")
            else d.forEach { (size,ns)->add(res(size) to (ns?.let{
                String.format(Locale.US,"%.2f fps  ·  %d ns",1e9/it,it)
            } ?: unknown)) }
        }
    }
    fun export(inventory:CameraInventory)=buildString {
        appendLine("DEVELOP UGANDA   /   CAMERA REPORT   /   V${BuildConfig.VERSION_NAME}")
        appendLine(device())
        appendLine(date(inventory.measuredAt))
        appendLine(scope)
        for (l in inventory.lenses) {
            appendLine()
            appendLine("=== "+facing(l)+"   ID "+l.id+" ===")
            for (group in groups(l)){
                appendLine()
                appendLine(group.title.uppercase(Locale.US))
                group.rows.forEach { (label,value)->appendLine("$label    $value") }
            }
        }
    }
}
