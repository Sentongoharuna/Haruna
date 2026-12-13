package com.sentongoharuna.pulse

import android.app.Dialog
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Base64
import android.view.ViewGroup
import java.io.ByteArrayOutputStream
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import java.io.File

class SpatialSceneDialog : DialogFragment() {
    private var browser: WebView? = null
    private var toolRoot: android.widget.FrameLayout? = null
    private var callback: ValueCallback<Array<Uri>>? = null
    private var temp: File? = null
    private var outputKind = "ply"
    private var clipAssembler: Tool01ClipAssembler? = null
    private val selectAssembly = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) clipAssembler?.start(uris)
    }
    private val assemblyDestination = registerForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri ->
        if (uri != null) clipAssembler?.save(uri)
    }
    private val corner get() = arguments?.getBoolean("corner") == true
    private val document = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        writeDocument(result.data?.data?.takeIf { result.resultCode == Activity.RESULT_OK })
    }
    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        callback?.onReceiveValue(uri?.let { arrayOf(it) })
        callback = null
    }
    private val pickPhotos = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        callback?.onReceiveValue(uris.takeIf { it.isNotEmpty() }?.toTypedArray())
        callback = null
    }
    private val save = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        writeDocument(uri)
    }

    private fun writeDocument(uri: Uri?) {
        val source = synchronized(this) { temp.also { temp = null } } ?: return
        val resolver = requireContext().applicationContext.contentResolver
        val kind = outputKind
        Thread({
            val ok = uri != null && runCatching {
                requireNotNull(resolver.openOutputStream(uri, "wt")).use { out ->
                    source.inputStream().use { it.copyTo(out) }
                }
            }.isSuccess
            source.delete()
            val message = if (uri == null) "Save cancelled" else if (!ok) "Save failed"
                else if (kind == "ply") "3D scene saved" else if (kind == "json") "Analysis report saved" else "View saved"
            activity?.runOnUiThread { browser?.evaluateJavascript("done('$message')", null) }
        }, "save-spatial-output").start()
    }

    private fun sendPreview(ticket: Int = 0) {
        val host = activity as? DevelopUgandaCameraActivity ?: return
        host.runOnUiThread {
            val view = browser ?: return@runOnUiThread
            val bitmap = runCatching { host.studioPreview().bitmap }.getOrNull()
            if (bitmap == null || !host.studioPreview().isShown) {
                bitmap?.recycle()
                view.evaluateJavascript("receivePreview(null,0,$ticket)", null)
                return@runOnUiThread
            }
            Thread({
                val data = runCatching {
                    val ratio = minOf(1f, 480f / maxOf(bitmap.width, bitmap.height))
                    val scaled = Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1),
                        (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
                    try {
                        val encoded = ByteArrayOutputStream().apply { scaled.compress(Bitmap.CompressFormat.JPEG, 82, this) }
                        Base64.encodeToString(encoded.toByteArray(), Base64.NO_WRAP)
                    } finally { if (scaled !== bitmap) scaled.recycle() }
                }.getOrNull()
                bitmap.recycle()
                val at = SystemClock.elapsedRealtime() / 1000.0
                host.runOnUiThread {
                    if (browser === view) {
                        val value = data?.let { "'data:image/jpeg;base64,$it'" } ?: "null"
                        browser?.evaluateJavascript("receivePreview($value,$at,$ticket)", null)
                    }
                }
            }, "spatial-guide-preview").start()
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val ctx = requireContext()
        val view = WebView(ctx)
        browser = view
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = corner
        view.settings.blockNetworkLoads = true
        view.settings.allowFileAccess = false
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest) = true
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                callback?.onReceiveValue(null)
                callback = cb
                if (corner && params.mode == FileChooserParams.MODE_OPEN_MULTIPLE &&
                    params.acceptTypes.any { it.startsWith("image/") }
                ) {
                    pickPhotos.launch(arrayOf("image/*"))
                } else {
                    pick.launch(arrayOf("video/*"))
                }
                return true
            }
        }
        view.addJavascriptInterface(object {
            @JavascriptInterface fun begin(): Boolean = openOutput("ply")
            @JavascriptInterface fun beginView(kind: String): Boolean =
                corner && kind in setOf("png", "webm", "json") && openOutput(kind)
            @JavascriptInterface fun close() {
                if (corner) activity?.runOnUiThread { dismiss() }
            }
            @JavascriptInterface fun pickAssembly() {
                if (corner) activity?.runOnUiThread {
                    if (browser == null) return@runOnUiThread
                    if (clipAssembler == null) clipAssembler = Tool01ClipAssembler(ctx.applicationContext) { phase, message, percent ->
                        val stateJson = org.json.JSONObject.quote(phase)
                        val messageJson = org.json.JSONObject.quote(message)
                        browser?.evaluateJavascript("assemblyUpdate($stateJson,$messageJson,${percent ?: "null"})", null)
                    }
                    if (clipAssembler?.busy == false) selectAssembly.launch(arrayOf("video/*"))
                }
            }
            @JavascriptInterface fun cancelAssembly() {
                if (corner) activity?.runOnUiThread { clipAssembler?.cancel() }
            }
            @JavascriptInterface fun saveAssembly() {
                if (corner) activity?.runOnUiThread {
                    if (clipAssembler?.canSave == true) assemblyDestination.launch("Around-Corners-Assembled.mp4")
                }
            }
            @JavascriptInterface fun previewFrame(ticket: Int) {
                if (corner) sendPreview(ticket)
            }
            @JavascriptInterface fun preview() {
                if (corner) sendPreview()
            }
            @JavascriptInterface fun append(chunk: String): Boolean = synchronized(this@SpatialSceneDialog) {
                val f = temp ?: return@synchronized false
                runCatching { f.appendBytes(Base64.decode(chunk, Base64.DEFAULT)) }.isSuccess
            }
            @JavascriptInterface fun finish() {
                activity?.runOnUiThread {
                    if (isAdded && browser != null) {
                        when (outputKind) {
                            "ply" -> save.launch("Filmed-location.ply")
                            "json" -> document.launch(viewDocument("application/json", "Around-corners-analysis.json"))
                            "png" -> document.launch(viewDocument("image/png", "Around-corners-view.png"))
                            "webm" -> document.launch(viewDocument("video/webm", "Around-corners-orbit.webm"))
                        }
                    }
                }
            }
        }, "Output")
        val html = ctx.assets.open("spatial_scene.html").bufferedReader().use { it.readText() }
        val content = if (corner) html.replace("<body>", "<body data-corner>") else if (StudioToolActions.option(ctx,10))
            html.replace("""<option value=".92">Strict""","""<option value=".92" selected>Strict""") else html
        view.loadDataWithBaseURL("https://scene.invalid/", WorkflowToolPage.style(ctx, content), "text/html", "UTF-8", null)
        return if (corner) {
            Dialog(ctx, android.R.style.Theme_Material_NoActionBar).apply {
                val root = android.widget.FrameLayout(ctx).apply { addView(view, ViewGroup.LayoutParams(-1, -1)) }
                toolRoot = root
                setContentView(root)
            }
        } else {
            AlertDialog.Builder(ctx).setTitle("Tool 10 · Filmed location to 3D").setView(view)
                .setNegativeButton("Close", null).create()
        }
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return
        if (corner) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            toolRoot?.let { WorkflowToolPage.fitSystemBars(window, it) }
        } else {
            WorkflowToolPage.sizeDialog(window, requireActivity())
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!corner) dialog?.window?.let { WorkflowToolPage.sizeDialog(it, requireActivity()) }
    }

    private fun openOutput(kind: String): Boolean = synchronized(this) {
        temp?.delete()
        temp = runCatching { File.createTempFile("scene-", ".$kind", requireContext().cacheDir) }.getOrNull()
        outputKind = kind
        temp != null
    }

    private fun viewDocument(mime: String, name: String) = Intent(Intent.ACTION_CREATE_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name)

    companion object {
        fun aroundCorners() = SpatialSceneDialog().apply {
            arguments = Bundle().apply { putBoolean("corner", true) }
        }
    }

    override fun onDestroyView() {
        callback?.onReceiveValue(null)
        callback = null
        browser?.apply { removeJavascriptInterface("Output"); stopLoading(); destroy() }
        browser = null
        toolRoot = null
        clipAssembler?.dispose()
        clipAssembler = null
        synchronized(this) { temp?.delete(); temp = null }
        super.onDestroyView()
    }
}