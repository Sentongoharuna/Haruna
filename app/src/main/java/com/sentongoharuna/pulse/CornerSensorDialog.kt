package com.sentongoharuna.pulse

import android.app.Dialog
import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Window
import android.webkit.*
import androidx.fragment.app.DialogFragment
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject

class CornerSensorDialog : DialogFragment() {
    private val ui = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var running = AtomicBoolean(false)
    private var windowChange = AtomicBoolean(false)
    private var session = 0
    private var pending: UsbDevice? = null
    private var page: WebView? = null
    private val manager get() = requireContext().getSystemService(Context.USB_SERVICE) as UsbManager
    private val permission get() = requireContext().packageName + ".CORNER_USB_PERMISSION"
    private fun js(code: String) = page?.evaluateJavascript("window.CornerUIReady&&"+code,null)
    private fun idle(why: String) { stopPort(); js("CornerUI.disconnected("+JSONObject.quote(why)+")") }
    private fun stopPort() { session++; running.set(false); pending=null }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE) ?: return
            if (device.deviceName != pending?.deviceName) return
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_DETACHED -> idle("Board unplugged. Connect it again to recalibrate.")
                permission -> if (manager.hasPermission(device)) startPort(device) else idle("USB permission was declined. Tap Connect sensor to try again.")
            }
        }
    }
    private fun connect() {
        stopPort()
        val devices = manager.deviceList.values.filter { CornerUsb.ports(it) != null }
        if (devices.size != 1) {
            idle(if (devices.isEmpty()) "No compatible board found. Attach the flashed P-NUCLEO-53L8A1 through its ST-LINK USB port." else "Connect one compatible board at a time.")
            return
        }
        val device = devices.single()
        pending = device
        if (manager.hasPermission(device)) startPort(device) else {
            val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val event = PendingIntent.getBroadcast(requireContext(),session,Intent(permission).setPackage(requireContext().packageName), mutable or PendingIntent.FLAG_CANCEL_CURRENT)
            runCatching { manager.requestPermission(device,event) }.onFailure { idle("Android could not request USB permission.") }
        }
    }
    private fun startPort(device: UsbDevice) {
        if (running.get()) return
        val id=session
        val alive=AtomicBoolean(true); running=alive
        val change=AtomicBoolean(false); windowChange=change
        val usb=manager
        // At most one frame waiting for WebView. A busy phone drops whole frames.
        val inFlight=AtomicBoolean(false)
        worker.execute {
            try {
                CornerUsb.stream(usb,device,alive,change,
                    wallReady={ ui.post { if(id==session) js("CornerUI.mappedStart()") } },
                    frame={ start,d,h ->
                        if(inFlight.compareAndSet(false,true)){
                            val distances=d.joinToString(",","[","]")
                            val rows=h.joinToString(",","[","]"){it.joinToString(",","[","]")}
                            ui.post {
                                if(id==session && page!=null) page!!.evaluateJavascript("CornerUI.frame($start,$distances,$rows)") { inFlight.set(false) }
                                else inFlight.set(false)
                            }
                        }
                    })
            } catch(e: Exception) { ui.post { if(id==session) idle(e.message ?: "Sensor connection interrupted.") } }
        }
    }
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val ctx=requireContext()
        val web=WebView(ctx)
        page=web
        web.setBackgroundColor(0xff091424.toInt())
        web.settings.javaScriptEnabled=true
        web.settings.allowContentAccess=false
        web.settings.blockNetworkLoads=true
        web.webViewClient=object: WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
        }
        web.addJavascriptInterface(object{
            @JavascriptInterface fun connect() { ui.post { if(isResumed) this@CornerSensorDialog.connect() } }
            @JavascriptInterface fun stop() { ui.post { stopPort() } }
            @JavascriptInterface fun trackingWindow() { windowChange.set(true) }
            @JavascriptInterface fun closeTool() { ui.post { dismissAllowingStateLoss() } }
        },"Sensor")
        web.settings.allowFileAccess=false
        fun asset(name:String)=ctx.assets.open(name).bufferedReader().use { it.readText() }
        val html=listOf("corner_solver.js","corner_display.js").fold(asset("corner_sensor.html")) { content,file ->
            content.replace("<script src=\"$file\"></script>","<script>"+asset(file)+"</script>")
        }
        web.loadDataWithBaseURL("https://corner.invalid/",html,"text/html","utf-8",null)
        val filter=IntentFilter(permission).apply { addAction(UsbManager.ACTION_USB_DEVICE_DETACHED) }
        if(Build.VERSION.SDK_INT>=33)ctx.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED) else ctx.registerReceiver(receiver,filter)
        return Dialog(ctx).apply { requestWindowFeature(Window.FEATURE_NO_TITLE);setContentView(web) }
    }
    override fun onStart() {
        super.onStart()
        val d=resources.displayMetrics
        dialog?.window?.setLayout(minOf(d.widthPixels,(940*d.density).toInt()),(d.heightPixels*.91f).toInt())
    }
    override fun onStop() {
        idle("Sensor session closed. Reconnect to start a fresh calibration.")
        super.onStop()
    }
    override fun onDestroyView() {
        stopPort()
        requireContext().unregisterReceiver(receiver)
        page?.removeJavascriptInterface("Sensor")
        page?.destroy();page=null
        super.onDestroyView()
    }
    override fun onDestroy() { worker.shutdownNow();super.onDestroy() }
}
