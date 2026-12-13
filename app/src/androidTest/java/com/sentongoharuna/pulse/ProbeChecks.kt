package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics as Key
import android.hardware.camera2.CameraManager
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.widget.TextView

internal fun probeModelChecks(){
    val links=linkedMapOf("0" to listOf("2","3","2"),"1" to listOf("3"),"2" to emptyList())
    val parents=CameraDeviceProbe.parents(listOf("0","1","2"),links)
    check(parents.keys.toList()==listOf("0","1","2","3"))
    check(parents["3"]==listOf("0","1") && parents["2"]==listOf("0"))
    check(ProbeText.focus(null,null)==ProbeText.unknown)
    check(ProbeText.focus(0f,null)=="Fixed focus")
    check("cm" !in ProbeText.focus(3f,Key.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_UNCALIBRATED))
    check("25 cm" in ProbeText.focus(4f,Key.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_CALIBRATED))
    val missing=LensReport("3",false,listOf("0","1"),null,null,emptyMap(),null,null,null,null,
        ExtensionReadout(),ExtensionReadout(),listOf("Access restricted"))
    check(!missing.rawCandidate && !missing.fastCandidate(android.util.Size(1920,1080),120))
    check(!missing.tenBitCandidate(android.hardware.camera2.params.DynamicRangeProfiles.HLG10))
    val file=ProbeText.export(CameraInventory(listOf(missing),0))
    check("Access restricted" in file && "Physical lens via parent only" in file && "Night Not reported" in file)
}

internal fun probeMetadataChecks(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    // Camera services can be restricted while instrumentation has no foreground Activity.
    val activity=start(CameraReportActivity::class.java)
    try {
        val until=SystemClock.elapsedRealtime()+28_000
        while (!ui{find("probe_ready")!=null}) {
            check(SystemClock.elapsedRealtime()<until) { "Cold camera report did not load" }
            SystemClock.sleep(100)
        }
        compareProbeMetadata(app,requireNotNull(CameraDeviceProbe.latest))
    } finally { finish(activity) }
}

private fun compareProbeMetadata(app:Context,actual:CameraInventory) {
    val manager=requireNotNull(app.getSystemService(CameraManager::class.java))
    val ids=manager.cameraIdList.toList()
    val withPhysical=ids.toSet()+ids.flatMap{manager.getCameraCharacteristics(it).physicalCameraIds}
    check(actual.lenses.map{it.id}.toSet()==withPhysical && actual.lenses.size==withPhysical.size)
    for(id in ids){
        val l=requireNotNull(actual.lens(id))
        val c=manager.getCameraCharacteristics(id)
        check(l.publicId && l.characteristics!=null && l.children?.toSet()==c.physicalCameraIds)
        check(l.capabilities==c[Key.REQUEST_AVAILABLE_CAPABILITIES]?.toSet())
        check(l.topRegular==c[Key.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES]?.maxOfOrNull{it.upper})
        check(l.dynamicRanges==c[Key.REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES]?.supportedProfiles)
        val streams=requireNotNull(c[Key.SCALER_STREAM_CONFIGURATION_MAP])
        for((label,code) in mapOf("JPEG" to ImageFormat.JPEG,"HEIC" to ImageFormat.HEIC,
            "YUV_420_888" to ImageFormat.YUV_420_888,"RAW_SENSOR" to ImageFormat.RAW_SENSOR)){
            val catalog=requireNotNull(l.formats[label])
            check(catalog.normal?.toSet()==streams.getOutputSizes(code)?.toSet().orEmpty()) { "Sizes · $id $label" }
        }
        check(l.fast?.keys==streams.highSpeedVideoSizes.toSet())
        for(s in streams.highSpeedVideoSizes)check(l.fast?.get(s)?.toSet()==streams.getHighSpeedVideoFpsRangesFor(s).toSet())
        check(l.cameraX.note.isEmpty() && l.cameraX.night!=null && l.cameraX.hdr!=null) { "CameraX $id · ${l.cameraX}" }
        val vendor=manager.getCameraExtensionCharacteristics(id).supportedExtensions
        check(l.vendor.night==(android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_NIGHT in vendor))
        check(l.vendor.hdr==(android.hardware.camera2.CameraExtensionCharacteristics.EXTENSION_HDR in vendor))
    }
    val text=ProbeText.export(actual)
    val uri=ProbeFile.prepare(app,text)
    check(uri.scheme=="content" && uri.authority==app.packageName+".camera.report")
    check(requireNotNull(app.contentResolver.openInputStream(uri)).bufferedReader().use{it.readText()}==text)
    for(key in listOf("Hardware level","RAW_SENSOR","YUV_420_888","JPEG","HEIC","FRAME RATES","Normal AE maximum","High-speed maximum","HLG10","HDR10",
        "Optical (OIS)","Video (EIS)","Exposure time","Focus distance","CameraX","Camera2 vendor","ISO","AE lock","AWB lock"))
        check(key in text) { "Report missing $key" }
    writeCameraEvidence(app,"Stage0-Emulator.txt",text.toByteArray())
}

internal fun checkProbeUi(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        size(if(fold)"1384x1536" else "1080x1920")
        if(fold){
            ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use { it.readBytes() }
            SystemClock.sleep(450)
        }
        val name=if(fold)"Fold" else "Phone"
        val a=start(if(fold) DevelopUgandaCameraHealthActivity::class.java else DevelopUgandaGeneralHubActivity::class.java)
        val monitor=test.addMonitor(CameraReportActivity::class.java.name,null,false)
        try {
            val key=if(fold)"health_camera_report" else "home_camera_report"
            waitFor(key){find(key)?.isShown==true}
            SystemClock.sleep(450)
            saveWorkflowScreenshot(test,app,"ProbeEntry$name")
            click(key)
            val screen=requireNotNull(test.waitForMonitorWithTimeout(monitor,5000))
            try {
                waitFor("Report loaded"){(find("probe_ready")?.height ?: 0)>0}
                val info=requireNotNull(CameraDeviceProbe.latest)
                ui {
                    check(listOf("save","share","refresh").all{find("probe_"+it)?.isShown==true})
                    check(info.lenses.all{find("probe_id_"+it.id)!=null})
                }
                SystemClock.sleep(400)
                saveWorkflowScreenshot(test,app,"Probe$name")
                val other=info.lenses.last()
                click("probe_id_"+other.id)
                waitFor("Lens selected"){(find("probe_selected") as? TextView)?.text?.contains("ID "+other.id+" ")==true}
                val index=ProbeText.groups(other).indexOfFirst{it.title=="Output sizes"}
                check(index>=0)
                click("probe_group_$index")
                ui {
                    val rows=requireNotNull(find("probe_rows_$index"))
                    check(rows.visibility==View.VISIBLE)
                    rows.post { rows.requestRectangleOnScreen(android.graphics.Rect(0,0,rows.width,250),true) }
                }
                SystemClock.sleep(450)
                saveWorkflowScreenshot(test,app,"ProbeSizes$name")
                click("probe_refresh")
                waitFor("Fresh reading"){find("probe_ready")!=null && CameraDeviceProbe.latest!==info}
                check(CameraDeviceProbe.latest?.lens(other.id)!=null)
                click("probe_back")
                waitFor("Return"){find(key)?.isShown==true}
            }finally{finish(screen)}
        }finally{
            test.removeMonitor(monitor)
            finish(a)
        }
    }
}
