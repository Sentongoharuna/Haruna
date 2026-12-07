package com.sentongoharuna.pulse

import android.app.Dialog
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import java.io.File

class SpatialSceneDialog : DialogFragment() {
    private var browser: WebView? = null
    private var callback: ValueCallback<Array<Uri>>? = null
    private var temp: File? = null
    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        callback?.onReceiveValue(uri?.let { arrayOf(it) })
        callback = null
    }
    private val save = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val source = synchronized(this) { temp.also { temp = null } }
        if (source != null) {
            val resolver = requireContext().contentResolver
            Thread {
                val ok = runCatching {
                    if (uri != null) requireNotNull(resolver.openOutputStream(uri, "wt")).use { out ->
                        source.inputStream().use { it.copyTo(out) }
                    }
                }.isSuccess
                source.delete()
                val message = if (uri == null) "Save cancelled" else if (ok) "3D scene saved" else "Save failed"
                activity?.runOnUiThread { browser?.evaluateJavascript("done('$message')", null) }
            }.start()
        }
    }
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val ctx = requireContext()
        val view = WebView(ctx)
        browser = view
        view.settings.javaScriptEnabled = true
        view.settings.blockNetworkLoads = true
        view.settings.allowFileAccess = false
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest) = true
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                callback?.onReceiveValue(null)
                callback = cb
                pick.launch(arrayOf("video/*"))
                return true
            }
        }
        view.addJavascriptInterface(object {
            @JavascriptInterface fun begin(): Boolean = synchronized(this@SpatialSceneDialog) {
                temp?.delete()
                temp = runCatching { File.createTempFile("scene-", ".ply", ctx.cacheDir) }.getOrNull()
                temp != null
            }
            @JavascriptInterface fun append(chunk: String): Boolean = synchronized(this@SpatialSceneDialog) {
                val f = temp ?: return@synchronized false
                runCatching { f.appendBytes(android.util.Base64.decode(chunk, android.util.Base64.DEFAULT)) }.isSuccess
            }
            @JavascriptInterface fun finish() {
                activity?.runOnUiThread { if (isAdded && browser != null) save.launch("Filmed-location.ply") }
            }
        }, "Output")
        val html = ctx.assets.open("spatial_scene.html").bufferedReader().use { it.readText() }
        view.loadDataWithBaseURL("https://scene.invalid/", WorkflowToolPage.style(ctx, html), "text/html", "UTF-8", null)
        return AlertDialog.Builder(ctx).setTitle("Tool 10 · Filmed location to 3D").setView(view)
            .setNegativeButton("Close", null).create()
    }
    override fun onDestroyView() {
        callback?.onReceiveValue(null)
        callback = null
        browser?.apply { removeJavascriptInterface("Output"); stopLoading(); destroy() }
        browser = null
        synchronized(this) { temp?.delete(); temp = null }
        super.onDestroyView()
    }
}
