package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.view.ViewCompat
import kotlin.math.roundToInt

internal object WidgetStudio {
    val copper=Color.rgb(255,169,106)
    val fields=linkedMapOf("ready" to "Readiness","battery" to "Battery","storage" to "Free storage",
        "progress" to "Shot progress","clips" to "Takes","queue" to "Delivery queue")
    fun show(a:Activity,changed:()->Unit) {
        val raisedBefore=SwitchDesign.raised(a)
        val p=WorkflowSetup.prefs(a)
        val style=StudioCardStyle.prefs(a)
        val d=a.resources.displayMetrics.density
        fun px(n:Int)=(d*n).roundToInt()
        val root=WorkflowSetup.column(a)
        val tabs=StudioTileGrid(a,81,3)
        val page=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
        root.addView(a.btn76("Widget Studio  ·  Preview and pin"){a.startActivity(android.content.Intent(a,WidgetStudio104Activity::class.java))})
        root.addView(tabs)
        root.addView(page)
        fun note(s:String)=WorkflowSetup.title(a,s).apply {
            setTextColor(DevelopUgandaFivemods8Theme.contentDim)
            setPadding(px(4),px(10),px(4),px(10))
        }
        fun slider(key:String,caption:String,min:Int,max:Int,unit:String,value:Int) {
            val label=note("").apply { setTextColor(copper) }
            val slider=SeekBar(a).apply {
                tag="adjust_"+key
                minimumHeight=px(48)
                this.max=max-min
                progress=value-min
                contentDescription=caption
                val tint=android.content.res.ColorStateList.valueOf(copper)
                progressTintList=tint
                thumbTintList=tint
            }
            fun update(valueNow:Int) {
                label.text="$caption   ·   $valueNow $unit"
                ViewCompat.setStateDescription(slider,"$valueNow $unit")
            }
            slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar:SeekBar,pos:Int,user:Boolean) {
                    update(pos+min)
                    p.edit().putInt(key,pos+min).apply()
                }
                override fun onStartTrackingTouch(bar:SeekBar) {}
                override fun onStopTrackingTouch(bar:SeekBar) { WorkflowTouch.action(bar) }
            })
            update(value)
            page.addView(label)
            page.addView(slider,LinearLayout.LayoutParams(-1,px(48)))
        }
        fun option(key:String,label:String,initial:Boolean=true)=WorkflowSetup.toggle(a,page,label,key,
            {p.getBoolean(key,initial)}) { on ->
            p.edit().putBoolean(key,on).apply()
            if(key=="switch.raised") CameraLayout21.finish(a,on)
            if(key=="switch.alt" || key=="switch.left" || key=="switch.raised")refreshSurfaces(page)
        }
        val states=BooleanArray(SwitchDesign.stages.size) { it%2==0 }
        fun preview(index:Int,stage:String) {
            val row=LinearLayout(a).apply {
                gravity=Gravity.CENTER_VERTICAL
                setPadding(0,px(3),0,px(3))
            }
            val key="switch.face.$stage"
            val sample=FrameLayout(a).apply {
                tag="try_"+stage
                minimumHeight=px(52)
                isFocusable=true
            }
            val badge=QMainStateTag(a,stage)
            sample.addView(badge,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
            badge.attachTo(sample)
            val label=WorkflowSetup.button(a,stage,"face_"+stage) {}
            fun sync(motion:Boolean) {
                val name=SwitchDesign.face(a,stage).title
                WorkflowMenuStyle.label(label,stage,"$name  ▾")
                label.contentDescription="Choose $stage switch. $name"
                badge.show(states[index],StudioCardStyle.Badge.TACTILE,motion)
                sample.contentDescription="Try $stage switch"
                ViewCompat.setStateDescription(sample,if(states[index]) "On" else "Off")
            }
            sample.accessibilityDelegate=object:View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host:View,info:android.view.accessibility.AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host,info)
                    info.className="android.widget.Switch";info.isCheckable=true;info.isChecked=states[index]
                }
            }
            sample.setOnClickListener {
                WorkflowTouch.action(it)
                states[index]=!states[index]
                sync(true)
            }
            WorkflowTouch.bind(sample,WorkflowTouch.Group.SETTINGS)
            label.setOnClickListener {
                WorkflowTouch.action(it)
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("$stage switch")
                    .setSingleChoiceItems(SwitchFace.entries.map { f -> f.title }.toTypedArray(),SwitchDesign.face(a,stage).ordinal) { dialog,i ->
                        p.edit().putString(key,SwitchFace.entries[i].name).apply()
                        style.edit().putString("badge",StudioCardStyle.Badge.TACTILE.name).apply()
                        dialog.dismiss();sync(false)
                    }.show()
            }
            sync(false)
            row.addView(label,LinearLayout.LayoutParams(0,-2,1f))
            row.addView(sample,LinearLayout.LayoutParams(-2,-2).apply { marginStart=px(10) })
            page.addView(row)
        }
        val names=listOf("Switches","Motion","Widgets")
        fun render(tab:Int) {
            for(i in names.indices)tabs.getChildAt(i).isSelected=i==tab
            page.removeAllViews()
            when(tab) {
                0 -> {
                    page.addView(note("Tap a stage to change its design. Try the switches without changing camera settings."))
                    SwitchDesign.stages.forEachIndexed(::preview)
                    val styleButton=WorkflowSetup.button(a,"","switch_style") {}
                    fun current() { styleButton.text="Display  ·  "+StudioCardStyle.badge(a).label+"  ▾" }
                    current()
                    styleButton.setOnClickListener {
                        val options=StudioCardStyle.Badge.entries
                        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Switch display")
                            .setSingleChoiceItems(options.map { it.label }.toTypedArray(),StudioCardStyle.badge(a).ordinal) { dialog,i ->
                                style.edit().putString("badge",options[i].name).apply()
                                dialog.dismiss();current()
                            }.show()
                    }
                    page.addView(styleButton)
                    page.addView(WorkflowSetup.button(a,"Reset switch designs","switch_reset") {
                        val e=p.edit()
                        p.all.keys.filter { it.startsWith("switch.") }.forEach { e.remove(it) }
                        e.apply();style.edit().remove("badge").apply();render(0)
                    })
                }
                1 -> {
                    page.addView(note("Drag a switch horizontally or tap its row. System motion and touch preferences apply."))
                    option("switch.left","Knob on the left for ON",!SwitchDesign.graphite(a))
                    option("switch.drag","Swipe to switch")
                    option("switch.alt","Blue and amber instead of green and red",false)
                    option("switch.raised","Raised button edges")
                    slider("switch.speed","Switch travel",100,500,"ms",SwitchDesign.speed(a))
                    slider("switch.size","Switch width",72,92,"dp",p.getInt("switch.size",88).coerceIn(72,92))
                    for(setting in WorkflowTouch.Setting.entries) {
                        val group=WorkflowTouch.Group.SETTINGS
                        val title=WorkflowSetup.button(a,"","touch_"+setting.name) {}
                        fun update() { title.text=setting.title+"  ·  "+WorkflowTouch.value(a,group,setting)+"  ▾" }
                        title.setOnClickListener {
                            val options=setting.options+"Use general settings"
                            DevelopUgandaDialogStyler.PageBuilder(a).setTitle(setting.title)
                                .setItems(options.toTypedArray()) { _,i ->
                                    WorkflowTouch.set(a,group,setting,setting.options.getOrNull(i));update()
                                }.show()
                        }
                        update()
                        page.addView(title)
                    }
                }
                else -> {
                    page.addView(WorkflowSetup.button(a,"Field Monitor  ·  Preview and pin","widget58_studio"){
                        a.startActivity(Field58.open(a,DevelopUgandaModeProfiles.selected(a).page).putExtra("preview58",true))
                    })
                    WidgetTools21.controls(a,page){render(2);changed()}
                    page.addView(WorkflowSetup.button(a,"Customise mode monitor","widget_mode_options"){
                        ModeFaces.setup(a,false){changed()}
                    })
                    page.addView(WorkflowSetup.button(a,"Customise Photo desk","widget_photo_options") {
                        PhotoWidget.customise(a,false){changed()}
                    })
                    page.addView(note("On Home, tap the reading to open its page. Arrows hold a reading. Play resumes rotation."))
                    option("monitor.auto","Rotate Home readings")
                    option("monitor.pulse","Pulse the status light")
                    option("monitor.animate","Slide changing numbers")
                    option("monitor.refresh","Refresh visible readings every 30 seconds")
                    option("widget.photo","Photo shortcut on the Camera widget",false)
                    option("monitor.launcher","Rotate Android readiness widget")
                    slider("monitor.seconds","Time per reading",2,15,"sec",SwitchDesign.rotate(a))
                    page.addView(note("Choose Home readings. The readiness widget also follows the first three choices."))
                    for((key,label) in fields)option("widget.$key",label)
                    option("widget.thermal","Thermal status on readiness widget")
                    option("widget.time","Last update time")
                }
            }
        }
        names.forEachIndexed { index,name ->
            tabs.addView(WorkflowSetup.button(a,name,"design_tab_$index") { render(index) })
        }
        render(0)
        WorkflowSetup.sheet(a,"Widgets & switches",root).setOnDismissListener {
            if(raisedBefore!=SwitchDesign.raised(a))refreshSurfaces(a.window.decorView)
            changed()
            FieldWidgetKind.entries.forEach { FieldWidgets.refreshInstalled(a,it) }
        }
    }
    private fun refreshSurfaces(view:View) {
        if(view is QMainStateTag) { view.restyle();return }
        StudioCardStyle.refresh(view)
        if(view is ViewGroup)for(i in 0 until view.childCount)refreshSurfaces(view.getChildAt(i))
    }
}
