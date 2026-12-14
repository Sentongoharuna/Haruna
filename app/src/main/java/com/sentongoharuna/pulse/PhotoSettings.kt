package com.sentongoharuna.pulse

import android.content.Context
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager

internal data class PhotoSettings(val engine:Int=0,val frames:Int=0,val look:Int=0,val raw:Boolean=false) {
    val vendor get()=engine==2 || engine==3
    val stacked get()=engine==1
    val enabled get()=engine!=0 || look!=0 || raw
    val title get()=engines[engine]
    fun count(iso:Int?,ns:Long?)=when {
        !stacked -> 1
        frames!=0 -> frames.coerceIn(6,12)
        (iso ?: 0)>=800 || (ns ?: 0L)>=33_000_000L -> 12
        (iso ?: 0)>=320 || (ns ?: 0L)>=16_000_000L -> 9
        else -> 6
    }
    fun save(c:Context,p:DevelopUgandaCameraPage) {
        WorkflowSetup.prefs(c).edit().putString("still2.$p"+ModeManager.suffix(c),listOf(engine,frames,look,if(raw)1 else 0).joinToString(",")).apply()
        PhotoWidget.refresh(c)
        if(p==DevelopUgandaCameraPage.MAIN && WorkflowSetup.prefs(c).getBoolean("widget.photo",false))
            FieldWidgets.worker.execute {FieldWidgets.refreshInstalled(c.applicationContext,FieldWidgetKind.CAMERA)}
    }
    companion object {
        val engines=listOf("Standard","DU Stack","Night","HDR")
        val looks=listOf("Natural","Vivid","Neutral")
        fun read(c:Context,p:DevelopUgandaCameraPage):PhotoSettings {
            val v=WorkflowSetup.prefs(c).getString("still2.$p"+ModeManager.suffix(c),null)?.split(",")?.mapNotNull {it.toIntOrNull()}
            if(v==null || v.size!=4)return PhotoSettings()
            return PhotoSettings(v[0].coerceIn(0,3),if(v[1] in 6..12)v[1] else 0,v[2].coerceIn(0,2),v[3]==1 && v[0]<2)
        }
    }
}

internal object StillCapabilities {
    @Volatile var extensions:ExtensionsManager?=null
    fun vendorSelector(info:CameraInfo?,engine:Int):CameraSelector? {
        val known=info ?: return null
        val manager=extensions ?: return null
        val lens=DevelopUgandaLensIntelligence.cameraIdOf(known)?.let { CameraDeviceProbe.latest?.lens(it) } ?: return null
        val mode=when {
            engine==2 && lens.cameraX.night==true -> ExtensionMode.NIGHT
            engine==3 && lens.cameraX.hdr==true -> ExtensionMode.HDR
            else -> return null
        }
        return runCatching {
            val selector=known.cameraSelector
            if(manager.isExtensionAvailable(selector,mode))manager.getExtensionEnabledCameraSelector(selector,mode) else null
        }.getOrNull()
    }
    fun raw(info:CameraInfo?)=info!=null && runCatching {
        val i=Camera2CameraInfo.from(info)
        val known=CameraDeviceProbe.latest?.lens(i.cameraId)
        val available=known?.rawCandidate ?: (i.getCameraCharacteristic(C.REQUEST_AVAILABLE_CAPABILITIES)
            ?.contains(C.REQUEST_AVAILABLE_CAPABILITIES_RAW)==true &&
            !i.getCameraCharacteristic(C.SCALER_STREAM_CONFIGURATION_MAP)?.getOutputSizes(android.graphics.ImageFormat.RAW_SENSOR).isNullOrEmpty())
        available && ImageCapture.OUTPUT_FORMAT_RAW_JPEG in ImageCapture.getImageCaptureCapabilities(info).supportedOutputFormats
    }.getOrDefault(false)

    /** Photo capture preferences. Explicit lens controls are applied last. */
    fun quality(info:CameraInfo,b:CaptureRequestOptions.Builder,detail:NaturalDetail?=null):CaptureRequestOptions {
        val i=Camera2CameraInfo.from(info)
        val known=CameraDeviceProbe.latest?.lens(i.cameraId)?.characteristics
        fun request(key:R.Key<Int>,options:C.Key<IntArray>,vararg preferred:Int) {
            if(known!=null && key !in known.availableCaptureRequestKeys.orEmpty())return
            val supported=known?.get(options) ?: i.getCameraCharacteristic(options) ?: return
            preferred.firstOrNull {it in supported}?.let {b.setCaptureRequestOption(key,it)}
        }
        request(R.NOISE_REDUCTION_MODE,C.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES,R.NOISE_REDUCTION_MODE_MINIMAL,R.NOISE_REDUCTION_MODE_FAST,R.NOISE_REDUCTION_MODE_HIGH_QUALITY)
        request(R.EDGE_MODE,C.EDGE_AVAILABLE_EDGE_MODES,R.EDGE_MODE_HIGH_QUALITY,R.EDGE_MODE_FAST)
        request(R.TONEMAP_MODE,C.TONEMAP_AVAILABLE_TONE_MAP_MODES,R.TONEMAP_MODE_HIGH_QUALITY)
        request(R.COLOR_CORRECTION_ABERRATION_MODE,C.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES,R.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY)
        request(R.SHADING_MODE,C.SHADING_AVAILABLE_MODES,R.SHADING_MODE_HIGH_QUALITY,R.SHADING_MODE_FAST)
        request(R.STATISTICS_LENS_SHADING_MAP_MODE,C.STATISTICS_INFO_AVAILABLE_LENS_SHADING_MAP_MODES,R.STATISTICS_LENS_SHADING_MAP_MODE_ON)
        request(R.HOT_PIXEL_MODE,C.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES,R.HOT_PIXEL_MODE_HIGH_QUALITY)
        detail?.overlay(b)
        return b.build()
    }
}
