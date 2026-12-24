package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import org.json.JSONObject

internal object WorkflowSetup {
    val stages = listOf("Prepare", "Shoot", "Direct", "Review", "Deliver", "Advanced")
    fun prefs(c: Context): SharedPreferences {
        val p = c.duSharedPreferences("du_operator_setup", Context.MODE_PRIVATE)
        if (!p.contains("initialized")) {
            synchronized(this) {
                if (!p.contains("initialized")) {
                    val legacy = c.duSharedPreferences("du_workflow_page_controls", Context.MODE_PRIVATE)
                    val e = p.edit()
                    for ((key, value) in legacy.all) if (value is Boolean) e.putBoolean(key, value)
                    e.putBoolean("initialized", true).apply()
                }
            }
        }
        return p
    }
    fun effective(p: SharedPreferences, stage: String, card: String, option: String, default: Boolean = true): Boolean =
        p.getBoolean("card.$card.$option", p.getBoolean("$stage.$option", default))

    fun effective(values: Map<String, *>, stage: String, card: String, option: String, default: Boolean = true): Boolean =
        values["card.$card.$option"] as? Boolean ?: values["$stage.$option"] as? Boolean ?: default

    private fun archive(c: Context) = c.duSharedPreferences("du_saved_operator_setups", Context.MODE_PRIVATE)
    fun save(c: Context, name: String) {
        require(name.isNotBlank())
        val values = JSONObject()
        for ((k, v) in prefs(c).all) if (v is Boolean || v is String || v is Int) values.put(k, v)
        archive(c).edit().putString(name, values.toString()).apply()
    }
    fun recall(c: Context, name: String): Boolean {
        val raw = archive(c).getString(name, null) ?: return false
        val values = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        val e = prefs(c).edit().clear()
        for (k in values.keys()) when (val v = values.get(k)) {
            is Boolean -> e.putBoolean(k,v)
            is String -> e.putString(k,v)
            is Int -> e.putInt(k,v)
        }
        e.putBoolean("initialized",true).apply()
        FieldWidgets.refreshInstalled(c,FieldWidgetKind.READINESS)
        FieldWidgets.refreshInstalled(c,FieldWidgetKind.SHOT)
        FieldWidgets.refreshInstalled(c,FieldWidgetKind.BUDGET)
        FieldWidgets.refreshInstalled(c,FieldWidgetKind.CAMERA)
        PhotoWidget.refresh(c)
        return true
    }
    fun setups(a: Activity, changed: () -> Unit) {
        val archive = archive(a)
        val names = archive.all.keys.sortedWith(String.CASE_INSENSITIVE_ORDER)
        val options = listOf("Save current setup…") + names
        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Operator setups").setItems(options.toTypedArray()) { _, i ->
            if (i == 0) {
                val input = input(a,"Setup name")
                val dialog = DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Save operator setup")
                    .setMessage("Save card and stage controls, camera framing, tool menu choices and widget readings.")
                    .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",null).show()
                dialog.getButton(-1).setOnClickListener {
                    val name = input.text.toString().trim()
                    if (name.isEmpty()) { input.error = "Enter a name"; return@setOnClickListener }
                    dialog.dismiss()
                    if (archive.contains(name)) {
                        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Replace $name?")
                            .setNegativeButton("Keep existing",null).setPositiveButton("Replace") { _,_ -> save(a,name) }.show()
                    } else save(a,name)
                }
            } else {
                val name = names[i - 1]
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle(name)
                    .setMessage("Apply the saved card, tool and camera guide settings?")
                    .setPositiveButton("Apply") { _,_ -> if (recall(a,name)) changed() }
                    .setNegativeButton("Cancel",null)
                    .setNeutralButton("Delete…") { _,_ ->
                        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Delete $name?")
                            .setPositiveButton("Delete") { _,_ -> archive.edit().remove(name).apply() }
                            .setNegativeButton("Keep",null).show()
                    }.show()
            }
        }.setNegativeButton("Done",null).show()
    }

    fun column(a: Activity) = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL
        val pad = DevelopUgandaFivemods8Theme.spacingPx(10)
        setPaddingRelative(pad,pad,pad,pad)
    }
    fun input(a: Activity, label: String) = EditText(a).apply {
        hint = label
        isSingleLine = true
        setTextColor(DevelopUgandaFivemods8Theme.content)
        setHintTextColor(DevelopUgandaFivemods8Theme.contentDim)
        val skin=InterfaceSkin.active(a)
        val d=resources.displayMetrics.density
        minHeight=(48*d+.5f).toInt()
        setPadding((12*d).toInt(),(7*d).toInt(),(12*d).toInt(),(7*d).toInt())
        fun inset(focus:Boolean)=android.graphics.drawable.GradientDrawable().apply {
            setColor(DevelopUgandaFivemods8Theme.surface)
            cornerRadius=skin.corners*d
            setStroke(((if(focus)2 else skin.thick)*d+.5f).toInt(),if(focus)skin.accent else skin.border)
        }
        backgroundTintList=null
        background=android.graphics.drawable.StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused),inset(true))
            addState(intArrayOf(),inset(false))
        }
        DevelopUgandaFivemods8Theme.applyTypeScale(this,15f)
    }
    fun title(a: Activity, caption: String) = TextView(a).apply {
        text = caption
        setTextColor(DevelopUgandaFivemods8Theme.content)
        DevelopUgandaFivemods8Theme.applyTypeScale(this,14f)
        Finish11.menuText(this)
    }
    fun button(a: Activity, label: String, id: String, action: () -> Unit) = (if(id=="m4_record")MotionKey59(a) else Button(a)).apply {
        // Home can rebuild its actions after the initial page styling pass.
        stateListAnimator = null
        elevation = 0f
        translationZ = 0f
        text = label; tag = id; isAllCaps = false
        if(a is DevelopUgandaGeneralHubActivity || a is ProductionRunSheetActivity || a is DevelopUgandaV275SettingsBaseActivity){
            Cards17.tag(this,Slot17("setup/"+a.javaClass.name+"/"+id,label,"Controls",true))
        }
        setTextColor(DevelopUgandaFivemods8Theme.content)
        DevelopUgandaFivemods8Theme.applyTypeScale(this,13f)
        setOnClickListener { WorkflowTouch.action(it); action() }
        StudioCardStyle.bind(this, StudioCardStyle.Role.SETTING)
    }
    fun toggle(a: Activity, host: LinearLayout, title: String, id: String, read: () -> Boolean, write: (Boolean) -> Unit) {
        toggleFor(a,host,title,id,SwitchDesign.stage(id),read,write)
    }
    fun toggleFor(a: Activity, host: LinearLayout, title: String, id: String, stage: String, read: () -> Boolean, write: (Boolean) -> Unit) {
        val row = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            val pad = DevelopUgandaFivemods8Theme.spacingPx(8)
            setPaddingRelative(pad,0,pad,0)
            minimumHeight = (48 * resources.displayMetrics.density).toInt()
            tag = id; contentDescription = title; isFocusable = true; isClickable = true
        }
        val badge = QMainStateTag(a,stage)
        badge.attachTo(row)
        row.addView(WorkflowSetup.title(a,title), LinearLayout.LayoutParams(0,-2,1f))
        row.addView(badge)
        fun sync(animate: Boolean) {
            val state = read()
            badge.show(state,StudioCardStyle.badge(a),animate && StudioCardStyle.motion(a))
            ViewCompat.setStateDescription(row, if (state) "On" else "Off")
        }
        row.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = "android.widget.Switch"; info.isCheckable = true; info.isChecked = read()
            }
        }
        StudioCardStyle.bind(row,StudioCardStyle.Role.SETTING)
        row.setOnClickListener { WorkflowTouch.action(it); write(!read()); sync(true) }
        sync(false)
        host.addView(row)
    }
    fun sheet(a: Activity, label: String, body: View) = DevelopUgandaDialogStyler.PageBuilder(a)
        .setTitle(label).setView(ScrollView(a).apply { addView(body) }).setNegativeButton("Done",null).show()
}
