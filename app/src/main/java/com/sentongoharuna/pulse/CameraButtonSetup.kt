package com.sentongoharuna.pulse

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog

internal object CameraButtonSetup {
    enum class Option(val title: String, val choices: List<String>, val defaultValue: String = choices.first()) {
        UP("Volume up", listOf("System volume", "Shutter", "Tools 1–12", "Clear view", "Exposure lock")),
        DOWN("Volume down", UP.choices),
        DOUBLE("Double-tap preview", listOf("Lens / punch-in", "Focus magnifier", "Focus only", "Tools 1–12", "Clear view", "Exposure lock")),
        EDGE("Tool menu side", listOf("Left", "Right")),
        LOOK("Button contrast", listOf("Workflow", "Outdoor")),
        OUTLINE("Outline strength", OutlineStrength.entries.map { it.label }, OutlineStrength.STANDARD.label),
        FEEDBACK("Button vibration", listOf("System feedback", "Off"))
    }
    private fun prefs(c: Context) = c.duSharedPreferences("camera_button_setup", Context.MODE_PRIVATE)
    fun get(c: Context, option: Option) = prefs(c).getString(option.name, null)?.takeIf { it in option.choices } ?: option.defaultValue
    fun set(c: Context, option: Option, value: String) {
        require(value in option.choices)
        prefs(c).edit().putString(option.name, value).apply()
        if (option == Option.OUTLINE) CameraControlInk.reloadStrength(c)
    }
    fun feedback(v: View, kind: Int = HapticFeedbackConstants.CLOCK_TICK) {
        when(Camera65Layout.haptic(v.context)) {
            "Off"->Unit
            "Light"->WorkflowTouch.action(v,HapticFeedbackConstants.CLOCK_TICK)
            "Strong"->WorkflowTouch.action(v,HapticFeedbackConstants.LONG_PRESS)
            else->WorkflowTouch.action(v,kind)
        }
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
        var sheet:AlertDialog?=null
        fun render() {
            rows.removeAllViews()
            rows.addView(WorkflowSetup.button(camera,"Camera glass","tools_glass16"){
                sheet?.dismiss()
                LensGlass16.show(camera){camera.window.decorView.invalidate()}
            })
            val shape=Camera65Layout.shape(camera)
            rows.addView(Button(camera).apply{
                text="Control layout · $shape · ${Camera65Layout.hand(camera)}"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener{
                    val choices=Camera65Layout.hands.toTypedArray()
                    AlertDialog.Builder(camera).setTitle("Controls on $shape screen")
                        .setSingleChoiceItems(choices,choices.indexOf(Camera65Layout.hand(camera))){d,index->
                            Camera65Layout.save(camera,"hand",choices[index]);d.dismiss();render()
                        }.setNegativeButton("Cancel",null).show()
                }
            })
            rows.addView(Button(camera).apply{
                text="Control set · ${Camera65Layout.level(camera)}"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener{
                    val choices=Camera65Layout.levels.toTypedArray()
                    AlertDialog.Builder(camera).setTitle("$shape control set")
                        .setSingleChoiceItems(choices,choices.indexOf(Camera65Layout.level(camera))){d,index->
                            Camera65Layout.save(camera,"level",choices[index]);d.dismiss();render()
                        }.setNegativeButton("Cancel",null).show()
                }
            })
            rows.addView(Button(camera).apply{
                text="Haptic · ${Camera65Layout.haptic(camera)}"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener{
                    val choices=Camera65Layout.haptics.toTypedArray()
                    AlertDialog.Builder(camera).setTitle("Button haptic")
                        .setSingleChoiceItems(choices,choices.indexOf(Camera65Layout.haptic(camera))){d,index->
                            Camera65Layout.haptic(camera,choices[index]);d.dismiss();render()
                        }.setNegativeButton("Cancel",null).show()
                }
            })
            rows.addView(Button(camera).apply{
                text="Top row · choose controls"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener{
                    val ids=arrayOf("AF","LUT","Mode","Monitor","Q")
                    AlertDialog.Builder(camera).setTitle("Top row beside Island")
                        .setMultiChoiceItems(ids,BooleanArray(ids.size){Camera65Layout.top(camera,ids[it])}){_,index,checked->
                            Camera65Layout.top(camera,ids[index],checked)
                        }.setPositiveButton("Done"){_,_->render()}.show()
                }
            })
            rows.addView(Button(camera).apply{
                text="Reset $shape layout · preview"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener{
                    AlertDialog.Builder(camera).setTitle("Reset $shape controls?")
                        .setMessage("Current: ${Camera65Layout.hand(camera)} · ${Camera65Layout.level(camera)}.\n"+
                            "After reset: Both · Pro. The other screen keeps its layout.")
                        .setNegativeButton("Keep layout",null)
                        .setPositiveButton("Reset this screen"){_,_->Camera65Layout.reset(camera);render()}.show()
                }
            })
            rows.addView(Button(camera).apply {
                tag = "button_setup_TOUCH"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                WorkflowTouch.bind(this, WorkflowTouch.Group.SETTINGS)
                WorkflowMenuStyle.label(this, "Touch feedback", "Motion, haptics and tags  ▾")
                setOnClickListener { WorkflowTouchSettings.show(camera) }
            })
            for (option in Option.entries) {
                val setting = get(camera,option)
                rows.addView(Button(camera).apply {
                    tag="button_setup_" + option.name
                    gravity=android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                    DevelopUgandaBroadcastPresentation.workflowAction(this)
                    WorkflowTouch.bind(this, WorkflowTouch.Group.SETTINGS)
                    WorkflowMenuStyle.label(this, option.title, setting + "  ▾")
                    setPadding(padding, padding/2, padding, padding/2)
                    setOnClickListener {
                        feedback(this)
                        val builder = AlertDialog.Builder(camera).setTitle(option.title)
                        val checked = option.choices.indexOf(setting)
                        val choose = android.content.DialogInterface.OnClickListener { dialog, index ->
                            set(camera, option, option.choices[index])
                            dialog.dismiss()
                            render()
                        }
                        if (option == Option.OUTLINE) {
                            builder.setSingleChoiceItems(OutlineStrengthChoices(camera), checked, choose)
                        } else {
                            builder.setSingleChoiceItems(option.choices.toTypedArray(), checked, choose)
                        }
                        val picker = builder.setNegativeButton("Cancel", null).create()
                        DevelopUgandaDialogStyler.show(picker,DevelopUgandaCameraPage.MAIN)
                    }
                }, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = padding/3 })
            }
        }
        render()
        val d=AlertDialog.Builder(camera).setTitle("Camera buttons").setView(ScrollView(camera).apply { addView(rows) })
            .setPositiveButton("Done",null).setNeutralButton("Restore defaults") { _,_ ->
                prefs(camera).edit().clear().apply()
                WorkflowTouch.reset(camera)
                CameraControlInk.reloadStrength(camera)
                show(camera)
            }.create()
        sheet=d
        DevelopUgandaDialogStyler.show(d,DevelopUgandaCameraPage.MAIN)
    }
}
