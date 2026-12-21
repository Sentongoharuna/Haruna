package com.sentongoharuna.pulse

import android.content.ClipData
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

/** DU62 operator-only floating controls. No recorder or camera request is changed. */
internal class CameraFloatingControls62(
    private val camera: DevelopUgandaCameraActivity,
    private val root: FrameLayout,
    private val mode: String,
) {
    private val pref = camera.duSharedPreferences("du62_floating", Context.MODE_PRIVATE)
    private val controls = linkedMapOf<String, View>()
    private var movable = pref.getBoolean(mode + "_move", true)
    private var autoHide = pref.getBoolean(mode + "_hide", false)
    private var opacity = pref.getInt(mode + "_opacity", 70)
    private var hidden = false
    private lateinit var handle: Button
    private val hide = Runnable { if (autoHide) reveal(false) }
    private fun dp(x: Int) = (x * camera.resources.displayMetrics.density + .5f).toInt()
    private fun key(id: String, axis: String) = mode + "_" + id + "_" + axis
    private fun critical(v: View): Boolean {
        val s = ((v as? TextView)?.text?.toString().orEmpty() + " " + v.tag?.toString().orEmpty()).lowercase()
        return s.contains("record") || s.contains("shutter") || s.contains("capture") || s.contains("stop")
    }
    fun attach() {
        root.clipChildren = false
        root.clipToPadding = false
        handle = Button(camera).apply {
            tag = "camera62_floating_handle"
            text = "⋮"
            textSize = 17f
            isAllCaps = false
            minHeight = 0
            minWidth = 0
            setPadding(0, 0, 0, 0)
            backgroundTintList = ColorStateList.valueOf(Color.argb(96, 20, 35, 50))
            setTextColor(Color.WHITE)
            contentDescription = "Toggle camera controls; long press for position and transparency options"
            setOnClickListener { reveal(hidden); schedule() }
            setOnLongClickListener { options(); true }
        }
        root.addView(handle, FrameLayout.LayoutParams(dp(32), dp(48), Gravity.END or Gravity.CENTER_VERTICAL))
        root.postDelayed({ bind(); schedule() }, 500)
    }
    private fun gather(v: View, out: MutableList<Button>) {
        if (v is Button && v !== handle && v.isClickable && v.visibility == View.VISIBLE &&
            v.width in 1..dp(320) && v.height in 1..dp(125)) out.add(v)
        if (v is ViewGroup) for (i in 0 until v.childCount) gather(v.getChildAt(i), out)
    }
    private fun bind() {
        val found = mutableListOf<Button>()
        gather(root, found)
        found.forEachIndexed { i, v ->
            val id = (v.tag?.toString() ?: v.text.toString().take(22)) + "_" + i
            controls[id] = v
            v.translationX = pref.getFloat(key(id, "x"), 0f)
            v.translationY = pref.getFloat(key(id, "y"), 0f)
            if (!critical(v)) {
                v.backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
                v.alpha = opacity / 100f
            }
            v.setOnLongClickListener {
                if (!movable) false else it.startDragAndDrop(
                    ClipData.newPlainText("camera62", id), View.DragShadowBuilder(it), id, 0)
            }
        }
        root.setOnDragListener { _, e ->
            when (e.action) {
                DragEvent.ACTION_DRAG_STARTED -> e.localState is String
                DragEvent.ACTION_DROP -> {
                    val id = e.localState as? String ?: return@setOnDragListener false
                    val v = controls[id] ?: return@setOnDragListener false
                    val a = IntArray(2).also(root::getLocationOnScreen)
                    val b = IntArray(2).also(v::getLocationOnScreen)
                    val destX = (e.x - v.width / 2f).coerceIn(0f, (root.width - v.width).coerceAtLeast(0).toFloat())
                    val destY = (e.y - v.height / 2f).coerceIn(0f, (root.height - v.height).coerceAtLeast(0).toFloat())
                    v.translationX += destX - (b[0] - a[0])
                    v.translationY += destY - (b[1] - a[1])
                    pref.edit().putFloat(key(id,"x"),v.translationX).putFloat(key(id,"y"),v.translationY).apply()
                    var parent = v.parent
                    while (parent is ViewGroup) {
                        parent.clipChildren = false
                        parent.clipToPadding = false
                        if (parent === root) break
                        parent = parent.parent
                    }
                    reveal(true); schedule()
                    true
                }
                else -> true
            }
        }
    }
    private fun reveal(show: Boolean) {
        hidden = !show
        controls.values.forEach { v ->
            // Do not leave invisible touch targets blocking the viewfinder.
            if (!critical(v)) v.isClickable = show
            v.animate().alpha(if (critical(v)) 1f else if (show) opacity / 100f else 0f)
                .setDuration(150).start()
        }
        handle.text = if (show) "⋮" else "+"
    }
    private fun schedule() {
        root.removeCallbacks(hide)
        if (autoHide && !hidden) root.postDelayed(hide, 7000)
    }
    private fun options() {
        val body = LinearLayout(camera).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16),dp(10),dp(16),dp(10))
        }
        body.addView(TextView(camera).apply {
            text = "Long-press and drag a camera button. Settings and positions are saved for " + mode + "."
        })
        val title = TextView(camera).apply { text = "Control visibility " + opacity + "%" }
        body.addView(title)
        body.addView(SeekBar(camera).apply {
            max = 75; progress = opacity - 25
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar, p: Int, user: Boolean) {
                    opacity = p + 25
                    title.text = "Control visibility " + opacity + "%"
                    pref.edit().putInt(mode+"_opacity",opacity).apply()
                    reveal(true)
                }
                override fun onStartTrackingTouch(b: SeekBar) {}
                override fun onStopTrackingTouch(b: SeekBar) {}
            })
        })
        body.addView(Switch(camera).apply {
            text = "Auto hide after 7 seconds"; isChecked = autoHide
            setOnCheckedChangeListener { _, value ->
                autoHide = value; pref.edit().putBoolean(mode+"_hide",value).apply()
                reveal(true); schedule()
            }
        })
        body.addView(Switch(camera).apply {
            text = "Long press to move"; isChecked = movable
            setOnCheckedChangeListener { _, value ->
                movable = value; pref.edit().putBoolean(mode+"_move",value).apply()
            }
        })
        AlertDialog.Builder(camera).setTitle("Floating camera controls")
            .setView(body).setPositiveButton("Done") { _, _ -> reveal(true); schedule() }
            .setNeutralButton("Reset layout") { _, _ ->
                controls.forEach { (id,v) ->
                    v.translationX=0f; v.translationY=0f
                    pref.edit().remove(key(id,"x")).remove(key(id,"y")).apply()
                }
                reveal(true); schedule()
            }.show()
    }
}
