package com.sentongoharuna.pulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics as Key
import android.hardware.camera2.CameraExtensionCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.params.StreamConfigurationMap
import android.media.MediaRecorder
import android.os.Build
import android.os.Looper
import android.util.Log
import android.util.Range
import android.util.Size
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import java.util.concurrent.TimeUnit
import java.util.concurrent.CompletableFuture
import androidx.core.content.ContextCompat

/** Capability data for the engine. Absence, a failed read and an explicit "no" are different. */
internal data class ExtensionReadout(val night:Boolean? = null, val hdr:Boolean? = null, val note:String = "")
internal data class OutputCatalog(
    val normal:List<Size>?, val highResolution:List<Size>?, val maximumPixelMode:List<Size>?
) {
    val sizes get() = (normal.orEmpty()+highResolution.orEmpty()+maximumPixelMode.orEmpty()).distinct()
}
internal data class LensReport(
    val id:String, val publicId:Boolean, val parents:List<String>, val children:List<String>?,
    val characteristics:Key?, val formats:Map<String,OutputCatalog>,
    val regularFps:List<Range<Int>>?, val fast:Map<Size,List<Range<Int>>?>?,
    val recordDurationsNs:Map<Size,Long?>?, val dynamicRanges:Set<Long>?,
    val vendor:ExtensionReadout, val cameraX:ExtensionReadout, val warnings:List<String>
) {
    val capabilities = characteristics?.get(Key.REQUEST_AVAILABLE_CAPABILITIES)?.toSet()
    fun has(value:Int):Boolean? = capabilities?.contains(value)
    val topRegular get() = regularFps?.maxOfOrNull { it.upper }
    val topFast get() = fast?.values?.flatMap { it.orEmpty() }?.maxOfOrNull { it.upper }
    // Candidate checks only. Later capture paths must also validate the selected stream combination.
    val rawCandidate get() = has(Key.REQUEST_AVAILABLE_CAPABILITIES_RAW)==true &&
        !formats["RAW_SENSOR"]?.sizes.isNullOrEmpty()
    fun fastCandidate(size:Size, fps:Int) =
        has(Key.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO)==true &&
        fast?.get(size)?.any { it.upper==fps }==true
    fun tenBitCandidate(profile:Long) = Build.VERSION.SDK_INT>=33 &&
        has(Key.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT)==true &&
        profile!=android.hardware.camera2.params.DynamicRangeProfiles.STANDARD && dynamicRanges?.contains(profile)==true
}
internal data class CameraInventory(val lenses:List<LensReport>, val measuredAt:Long) {
    fun lens(id:String) = lenses.firstOrNull { it.id==id }
}

/** Reads only metadata. Never opens a camera, binds use cases, or releases the shared provider. */
internal object CameraDeviceProbe {
    private val sizeOrder=compareByDescending<Size>{it.width.toLong()*it.height}.thenByDescending{it.width}
    private const val tag="DU_DeviceProbe"
    @Volatile var latest:CameraInventory?=null
        private set

    internal fun parents(publicIds:List<String>, links:Map<String,List<String>?>):Map<String,List<String>> {
        val all=linkedMapOf<String,MutableList<String>>()
        publicIds.forEach { all[it]=mutableListOf() }
        for ((logical,ids) in links) for (id in ids.orEmpty().distinct()) {
            if (id!=logical) all.getOrPut(id){mutableListOf()}.add(logical)
        }
        return all
    }

    @Synchronized fun scan(context:Context):CameraInventory {
        check(Looper.myLooper()!=Looper.getMainLooper())
        latest=null
        val app=context.applicationContext
        if (app.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
            throw SecurityException("Camera permission required")
        val manager=requireNotNull(app.getSystemService(CameraManager::class.java))
        val ids=manager.cameraIdList.toList()
        check(ids.isNotEmpty()) { "No camera IDs reported" }
        val reads=mutableMapOf<String,Result<Key>>()
        fun read(id:String)=reads.getOrPut(id){runCatching { manager.getCameraCharacteristics(id) }}
        val links=ids.associateWith { id ->
            if (Build.VERSION.SDK_INT>=28) runCatching { read(id).getOrThrow().physicalCameraIds.sorted() }.getOrNull()
            else null
        }
        val cx=cameraX(app).onFailure{Log.w(tag,"Extension discovery incomplete",it)}
        val results=parents(ids,links).map { (id,owners) ->
            val direct=id in ids
            val unavailable=ExtensionReadout(note="No separate CameraX selector")
            val extensions=cx.getOrNull()?.get(id) ?: if(cx.isFailure)
                ExtensionReadout(note="CameraX query failed · "+cx.exceptionOrNull()?.javaClass?.simpleName)
                else unavailable
            val vendor=when {
                !direct -> ExtensionReadout(note="Physical only · check parent")
                Build.VERSION.SDK_INT<31 -> ExtensionReadout(note="Requires Android 12")
                else -> runCatching {
                    val modes=manager.getCameraExtensionCharacteristics(id).supportedExtensions
                    ExtensionReadout(CameraExtensionCharacteristics.EXTENSION_NIGHT in modes,
                        CameraExtensionCharacteristics.EXTENSION_HDR in modes)
                }.getOrElse { ExtensionReadout(note="Query failed · "+it.javaClass.simpleName) }
            }
            runCatching {
                if (!direct && Build.VERSION.SDK_INT<29) error("Physical metadata requires Android 10")
                describe(id,direct,owners,links[id],read(id).getOrThrow(),vendor,extensions)
            }.getOrElse { e ->
                val reason=if(!direct && Build.VERSION.SDK_INT<29)"Physical metadata requires Android 10"
                    else "Could not read camera $id · "+e.javaClass.simpleName
                LensReport(id,direct,owners,links[id],null,emptyMap(),null,null,null,null,vendor,extensions,listOf(reason))
            }
        }
        if (app.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) throw SecurityException()
        return CameraInventory(results,System.currentTimeMillis()).also { inventory ->
            ProbeText.export(inventory).lineSequence().forEach { line ->
                line.chunked(800).forEach { Log.i(tag,it) }
            }
            latest=inventory
        }
    }

    private fun cameraX(app:Context)=runCatching {
        // Let the foreground lifecycle run while the provider and OEM library initialise.
        // Neither future is waited on from Android's UI thread.
        val main=ContextCompat.getMainExecutor(app)
        val ready=CompletableFuture<Pair<ProcessCameraProvider,ExtensionsManager>>()
        main.execute {
            runCatching {
                val cameras=ProcessCameraProvider.getInstance(app)
                cameras.addListener({
                    runCatching {
                        val p=cameras.get()
                        Log.i(tag,"CameraX provider ready")
                        val modes=ExtensionsManager.getInstanceAsync(app,p)
                        modes.addListener({
                            runCatching { ready.complete(p to modes.get()) }
                                .onFailure { ready.completeExceptionally(it) }
                        },main)
                    }.onFailure { ready.completeExceptionally(it) }
                },main)
            }.onFailure { ready.completeExceptionally(it) }
        }
        val (provider,extensions)=ready.get(18,TimeUnit.SECONDS)
        StillCapabilities.extensions=extensions
        Log.i(tag,"CameraX extensions ready")
        provider.availableCameraInfos.mapNotNull { info ->
            val id=DevelopUgandaLensIntelligence.cameraIdOf(info) ?: return@mapNotNull null
            fun available(mode:Int)=runCatching {
                extensions.isExtensionAvailable(info.cameraSelector,mode)
            }.getOrNull()
            id to ExtensionReadout(available(ExtensionMode.NIGHT),available(ExtensionMode.HDR))
        }.toMap()
    }

    private fun describe(id:String,direct:Boolean,owners:List<String>,children:List<String>?,
                         c:Key,vendor:ExtensionReadout,cx:ExtensionReadout):LensReport {
        val warnings=mutableListOf<String>()
        fun <T> query(label:String, block:()->T):T? = try { block() } catch(e:Exception) {
            warnings.add("$label unavailable · "+e.javaClass.simpleName)
            null
        }
        if(direct && Build.VERSION.SDK_INT>=28 && children==null) warnings.add("Physical IDs unavailable")
        val streams=query("Stream map"){ c[Key.SCALER_STREAM_CONFIGURATION_MAP] }
        if(streams==null)warnings.add("No standard stream configuration was returned")
        val maxMap=if(Build.VERSION.SDK_INT>=31) query("Maximum resolution"){
            c[Key.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION]
        } else null
        fun outputs(map:StreamConfigurationMap?,code:Int,high:Boolean):List<Size>? {
            if(map==null)return null
            return query("Format $code") {
                if (code !in map.outputFormats) emptyList() else {
                    val list=if(high)map.getHighResolutionOutputSizes(code) else map.getOutputSizes(code)
                    list?.toList().orEmpty().distinct().sortedWith(sizeOrder)
                }
            }
        }
        val formats=linkedMapOf("RAW_SENSOR" to ImageFormat.RAW_SENSOR,"YUV_420_888" to ImageFormat.YUV_420_888,
            "JPEG" to ImageFormat.JPEG,"HEIC" to ImageFormat.HEIC).mapValues { (_,code) ->
            val maximum=outputs(maxMap,code,false)
            val extra=outputs(maxMap,code,true)
            OutputCatalog(outputs(streams,code,false),outputs(streams,code,true),
                if(maximum==null && extra==null)null else (maximum.orEmpty()+extra.orEmpty()).distinct().sortedWith(sizeOrder))
        }
        val fast=streams?.let { m -> query("High speed") {
            m.highSpeedVideoSizes.sortedWith(sizeOrder).associateWith { size ->
                query("High speed $size"){m.getHighSpeedVideoFpsRangesFor(size).toList().sortedBy { it.upper }}
            }
        }}
        val durations=streams?.let { m -> query("Video sizes") {
            m.getOutputSizes(MediaRecorder::class.java)?.sortedWith(sizeOrder)?.associateWith { size ->
                query("Video $size"){m.getOutputMinFrameDuration(MediaRecorder::class.java,size).takeIf{it>0L}}
            }
        }}
        val profiles=if(Build.VERSION.SDK_INT>=33)query("Dynamic range"){
            c[Key.REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES]?.supportedProfiles?.toSet()
        } else null
        val fps=query("AE ranges"){c[Key.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES]?.toList()?.sortedBy{it.upper}}
        return LensReport(id,direct,owners,children,c,formats,fps,fast,durations,profiles,vendor,cx,warnings.distinct())
    }
}
