package com.sentongoharuna.pulse

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog

internal object CameraButtonSetup {
    enum class Option(val title: String, val choices: List<String>) {
        UP("Volume up", listOf("System volume", "Shutter", "Tools 1–12", "Clear view", "Exposure lock")),
        DOWN("Volume down", UP.choices),
        DOUBLE("Double-tap preview", listOf("Lens / punch-in", "Focus only", "Tools 1–12", "Clear view", "Exposure lock")),
        EDGE("Tool menu side", listOf("Left", "Right")),
        LOOK("Button contrast", listOf("Workflow", "Outdoor")),
        FEEDBACK("Button vibration", listOf("System feedback", "Off"))
    }
    private fun prefs(c: Context) = c.duSharedPreferences("camera_button_setup", Context.MODE_PRIVATE)
    fun get(c: Context, option: Option) = prefs(c).getString(option.name, null)?.takeIf { it in option.choices } ?: option.choices.first()
    fun set(c: Context, option: Option, value: String) {
        require(value in option.choices)
        prefs(c).edit().putString(option.name, value).apply()
    }
    fun feedback(v: View, kind: Int = HapticFeedbackConstants.CLOCK_TICK) {
        if (get(v.context,Option.FEEDBACK) != "Off") v.performHapticFeedback(kind)
    }
    fun volume(c: Context, key: Int) = when (key) {
        KeyEvent.KEYCODE_VOLUME_UP -> get(c,Option.UP)
        KeyEvent.KEYCODE_VOLUME_DOWN -> get(c,Option.DOWN)
        else -> "System volume"
    }
    fun show(camera: DevelopUgandaCameraActivity) {
        val rows = LinearLayout(camera).apply { orientation=LinearLayout.VERTICAL }
        val padding = (camera.resources.displayMetrics.density*12).toInt()
        rows.setPadding(padding,0,padding,padding)
        fun render() {
            rows.removeAllViews()
            for (option in Option.entries) {
                val setting = get(camera,option)
                rows.addView(Button(camera).apply {
                    text = android.text.SpannableString(option.title + "   ·   " + setting + "  ▾").apply {
                        setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD),0,option.title.length,
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    tag="button_setup_" + option.name
                    gravity=android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                    DevelopUgandaBroadcastPresentation.workflowAction(this)
                    textSize = 14f
                    setPadding(padding, padding/2, padding, padding/2)
                    setOnClickListener {
                        feedback(this)
                        val picker=AlertDialog.Builder(camera).setTitle(option.title)
                            .setSingleChoiceItems(option.choices.toTypedArray(),option.choices.indexOf(setting)) { dialog,index ->
                                set(camera,option,option.choices[index]); dialog.dismiss(); render()
                            }.setNegativeButton("Cancel",null).create()
                        DevelopUgandaDialogStyler.show(picker,DevelopUgandaCameraPage.MAIN)
                    }
                }, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = padding/3 })
            }
        }
        render()
        val d=AlertDialog.Builder(camera).setTitle("Camera buttons").setView(ScrollView(camera).apply { addView(rows) })
            .setPositiveButton("Done",null).setNeutralButton("Restore defaults") { _,_ ->
                prefs(camera).edit().clear().apply(); show(camera)
            }.create()
        DevelopUgandaDialogStyler.show(d,DevelopUgandaCameraPage.MAIN)
    }
}
