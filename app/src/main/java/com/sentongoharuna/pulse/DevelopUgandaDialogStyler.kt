package com.sentongoharuna.pulse

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

/** One action-colour and type route for every operator dialog. */
object DevelopUgandaDialogStyler {
    internal class PageBuilder(context: android.content.Context) : AlertDialog.Builder(context) {
        override fun show(): AlertDialog = DevelopUgandaDialogStyler.show(create())
    }
    internal class PlatformPageBuilder(context: android.content.Context) : android.app.AlertDialog.Builder(context) {
        override fun show(): android.app.AlertDialog = DevelopUgandaDialogStyler.show(create())
    }

    fun show(
        dialog: android.app.AlertDialog,
        page: DevelopUgandaCameraPage? = null,
    ): android.app.AlertDialog {
        dialog.show()
        val accent = page?.let { DevelopUgandaFivemods12Identity.forPage(it).accent }
            ?: DevelopUgandaFivemods8Theme.accent
        listOf(
            android.app.AlertDialog.BUTTON_POSITIVE,
            android.app.AlertDialog.BUTTON_NEGATIVE,
            android.app.AlertDialog.BUTTON_NEUTRAL,
        ).mapNotNull { id -> dialog.getButton(id)?.let { id to it } }.forEach { (id, action) ->
            DevelopUgandaBroadcastPresentation.styleDialogAction(
                action,
                accent,
                primary = id == android.app.AlertDialog.BUTTON_POSITIVE,
            )
            action.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val message = dialog.findViewById<TextView>(android.R.id.message)
        val compact = !message?.text.isNullOrEmpty() && dialog.listView == null
        message?.let { WorkflowMenuStyle.description(it, compact) }
        val titleId = dialog.context.resources.getIdentifier("alertTitle", "id", "android")
        dialog.findViewById<TextView>(titleId)?.let { title ->
            WorkflowMenuStyle.heading(title, compact)
        }
        val cameraMenu = CameraPreviewStyle.cameraContext(dialog.context)
        WorkflowMenuStyle.choices(dialog.listView, accent)
        if (cameraMenu) {
            for (id in listOf(-1,-2,-3)) dialog.getButton(id)?.let { CameraPreviewStyle.action(it, accent, id == -1) }
        }
        if (cameraMenu || (page!=null && dialog.listView!=null)) CameraOptionTimeout.dialog(dialog)
        styleWindow(dialog.window)
        if(Glass93.on(dialog.context))for(id in listOf(-1,-2,-3))
            dialog.getButton(id)?.let{Finish09.action(it,id == -1)}
        DevelopUgandaResponsiveDeviceLayout.applyDialogGeometry(dialog)
        return dialog
    }

    fun show(
        dialog: AlertDialog,
        page: DevelopUgandaCameraPage? = null,
    ): AlertDialog {
        dialog.show()
        val accent = page?.let { DevelopUgandaFivemods12Identity.forPage(it).accent }
            ?: DevelopUgandaFivemods8Theme.accent
        listOf(
            AlertDialog.BUTTON_POSITIVE,
            AlertDialog.BUTTON_NEGATIVE,
            AlertDialog.BUTTON_NEUTRAL,
        ).mapNotNull { id -> dialog.getButton(id)?.let { id to it } }.forEach { (id, action) ->
            DevelopUgandaBroadcastPresentation.styleDialogAction(
                action,
                accent,
                primary = id == AlertDialog.BUTTON_POSITIVE,
            )
            action.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val message = dialog.findViewById<TextView>(android.R.id.message)
        val compact = !message?.text.isNullOrEmpty() && dialog.listView == null
        message?.let { WorkflowMenuStyle.description(it, compact) }
        val titleId = dialog.context.resources.getIdentifier("alertTitle", "id", "android")
        (dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle) ?: dialog.findViewById<TextView>(titleId))?.let { title ->
            WorkflowMenuStyle.heading(title, compact)
        }
        val cameraMenu = CameraPreviewStyle.cameraContext(dialog.context)
        WorkflowMenuStyle.choices(dialog.listView, accent)
        if (cameraMenu) {
            for (id in listOf(-1,-2,-3)) dialog.getButton(id)?.let { CameraPreviewStyle.action(it, accent, id == -1) }
        }
        if (cameraMenu || (page!=null && dialog.listView!=null)) CameraOptionTimeout.dialog(dialog)
        styleWindow(dialog.window)
        if(Glass93.on(dialog.context))for(id in listOf(-1,-2,-3))
            dialog.getButton(id)?.let{Finish09.action(it,id == -1)}
        DevelopUgandaResponsiveDeviceLayout.applyDialogGeometry(dialog)
        return dialog
    }

    private fun styleWindow(window: android.view.Window?) {
        window ?: return
        LiveCoach.attachDialogTitle(window)
        StudioTracks.install(window.decorView)
        window.decorView.elevation = 0f
        window.decorView.translationZ = 0f
        val shell=GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(if (CameraPreviewStyle.cameraContext(window.context)) DevelopUgandaFivemods8Theme.surfaceScrim(191) else DevelopUgandaFivemods8Theme.surfaceRaised)
            cornerRadius = DevelopUgandaFivemods8Theme.radiusPx.toFloat()
            setStroke(maxOf(1, DevelopUgandaFivemods8Theme.spacingUnitPx / 8), DevelopUgandaFivemods8Theme.outline)
        }
        val v=window.decorView
        val skin=InterfaceSkin.active(v.context)
        val finish=if(StudioHardware.on(skin) && skin.flag("shells") && SwitchDesign.raised(v.context))
            android.graphics.drawable.LayerDrawable(arrayOf<android.graphics.drawable.Drawable>(shell,
                StudioHardware.plate(skin,StudioHardware.Part.PANEL,v.resources.displayMetrics.density,
                    shell.cornerRadius,skin.accent))).apply {
                val t=v.resources.displayMetrics.density.toInt().coerceAtLeast(1)
                setLayerInset(1,t,t,t,t)
            } else shell
        if(Glass93.on(v.context)&&androidx.core.graphics.ColorUtils.calculateLuminance(skin.panel)<.35){
            window.setBackgroundDrawable(Finish11.surface(v.context,radius=24))
            if(!CameraPreviewStyle.cameraContext(v.context))Glass93.blur(v.context,window)
        }else window.setBackgroundDrawable(finish)
        LensGlass16.dialog(window)
    }
}
