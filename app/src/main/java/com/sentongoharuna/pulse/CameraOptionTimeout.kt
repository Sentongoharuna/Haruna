package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Context
import android.os.Build
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.accessibility.AccessibilityManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.PopupWindow

/** Observes input before child views consume it. Camera telemetry never restarts the idle clock. */
internal class CameraOptionTimeout private constructor(
    private val host: View, private val window: Window?, private val waitForWindowFocus: Boolean,
    private val close: () -> Unit
) : View.OnAttachStateChangeListener {
    companion object {
        private val windows = java.util.WeakHashMap<Window, Input>()
        private val durations = listOf(0,5,10,20,30,60,120)
        private fun prefs(c:Context)=c.duSharedPreferences("camera_option_timing",Context.MODE_PRIVATE)
        fun seconds(c:Context)=prefs(c).getInt("seconds",0).takeIf { it in durations } ?: 0
        fun setSeconds(c:Context,value:Int) { if(value in durations) prefs(c).edit().putInt("seconds",value).apply() }
        fun caption(c:Context)=seconds(c).let { if(it==0) "Stay open" else "$it seconds" }
        fun duration(c:Context, defaultMs:Long):Long {
            val s=seconds(c)
            return if (s == 0) 0 else feedbackDuration(c,if (s == 10) defaultMs else s*1000L)
        }
        fun feedbackDuration(c: Context, ms: Long): Long {
            val access=c.getSystemService(AccessibilityManager::class.java)
            val enabledServices = android.provider.Settings.Secure.getString(c.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            if (access?.isTouchExplorationEnabled == true || !enabledServices.isNullOrBlank()) return 0
            return if (Build.VERSION.SDK_INT>=29) (access?.getRecommendedTimeoutMillis(ms.toInt(),
                AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT)?.toLong() ?: ms) else ms
        }
        fun settings(context:Context) {
            val names=durations.map { if(it==0) "Stay open" else "$it seconds" }.toTypedArray()
            val chooser=AlertDialog.Builder(context).setTitle("Hide camera options after").setSingleChoiceItems(names,durations.indexOf(seconds(context))) { d,i ->
                setSeconds(context,durations[i]); d.dismiss()
            }.setNegativeButton("Cancel",null).create()
            DevelopUgandaDialogStyler.show(chooser, DevelopUgandaCameraPage.MAIN)
        }
        fun watch(view: View, window: Window?, close: () -> Unit): CameraOptionTimeout =
            watch(view, window, waitForWindowFocus = true, close = close)

        fun watch(view: View, window: Window?, waitForWindowFocus: Boolean, close: () -> Unit): CameraOptionTimeout {
            return CameraOptionTimeout(view, window, waitForWindowFocus, close).also {
                view.addOnAttachStateChangeListener(it)
                if(view.isAttachedToWindow) it.onViewAttachedToWindow(view)
            }
        }
        private val timedDialogs = java.util.WeakHashMap<android.app.Dialog, java.lang.ref.WeakReference<CameraOptionTimeout>>()
        fun dialog(dialog:android.app.Dialog) {
            timedDialogs[dialog]?.get()?.takeUnless { it.ended }?.let { return }
            val w=dialog.window ?: return
            timedDialogs[dialog] = java.lang.ref.WeakReference(watch(w.decorView,w) { if(dialog.isShowing) dialog.dismiss() })
        }
        fun popup(p:PopupWindow) {
            val content=p.contentView
            var timer:CameraOptionTimeout?=null
            val frame=object:FrameLayout(content.context) {
                override fun dispatchTouchEvent(e:MotionEvent):Boolean { timer?.touch(e); return super.dispatchTouchEvent(e) }
                override fun dispatchKeyEvent(e:KeyEvent):Boolean { timer?.key(e); return super.dispatchKeyEvent(e) }
            }
            frame.addView(content)
            p.contentView=frame
            timer=watch(frame,null,close=p::dismiss)
        }
    }

    private class Input(val original:Window.Callback):Window.Callback by original {
        val clients=mutableSetOf<CameraOptionTimeout>()
        override fun dispatchTouchEvent(e:MotionEvent):Boolean {
            clients.toList().forEach { it.touch(e) }
            return original.dispatchTouchEvent(e)
        }
        override fun dispatchKeyEvent(e:KeyEvent):Boolean {
            clients.toList().forEach { it.key(e) }
            return original.dispatchKeyEvent(e)
        }
        override fun dispatchGenericMotionEvent(e:MotionEvent):Boolean {
            clients.toList().forEach { it.reset() }
            return original.dispatchGenericMotionEvent(e)
        }
    }

    private var held=false
    private var pressedKey:Int?=null
    private var ended=false
    private var input:Input?=null
    private val timeout=Runnable {
        if (ended || held || pressedKey!=null || duration(host.context,10000)==0L) return@Runnable
        // Only the field being edited in this panel can keep it open. An offscreen
        // search field may retain keyboard focus after a camera settings drawer closes.
        val editor = host.findFocus() as? EditText
        if ((waitForWindowFocus && !host.hasWindowFocus()) || editor?.isShown == true) { reset(); return@Runnable }
        if (DevelopUgandaBroadcastPresentation.motionLevel(host.context) == DevelopUgandaMotionLevel.OFF) {
            stop(); close(); return@Runnable
        }
        host.animate().alpha(0f).setDuration(180).withEndAction {
            if (!ended) { stop(); close() }
        }.start()
    }
    private fun reset() {
        if(ended) return
        host.removeCallbacks(timeout); host.animate().cancel(); host.alpha=1f
        val ms=duration(host.context,10000)
        if(!held && pressedKey==null && ms>0) host.postDelayed(timeout,ms)
    }
    private fun touch(event:MotionEvent) {
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN -> held=true
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> held=false
        }
        reset()
    }
    private fun key(event:KeyEvent) {
        if(event.action==KeyEvent.ACTION_DOWN) pressedKey=event.keyCode
        if(event.action==KeyEvent.ACTION_UP && pressedKey==event.keyCode) pressedKey=null
        reset()
    }
    override fun onViewAttachedToWindow(v:View) {
        if(ended) return
        window?.let { w ->
            val hub=windows[w] ?: w.callback?.let { Input(it) }?.also { windows[w]=it; w.callback=it }
            input=hub; hub?.clients?.add(this)
        }
        reset()
    }
    override fun onViewDetachedFromWindow(v:View) = stop()
    fun stop() {
        if(ended) return
        ended=true
        host.removeOnAttachStateChangeListener(this); host.removeCallbacks(timeout); host.animate().cancel(); host.alpha=1f
        val hub=input
        if(hub!=null && window!=null) {
            hub.clients.remove(this)
            if(hub.clients.isEmpty()) {
                if(window.callback===hub) window.callback=hub.original
                windows.remove(window)
            }
        }
        input=null
    }
}
