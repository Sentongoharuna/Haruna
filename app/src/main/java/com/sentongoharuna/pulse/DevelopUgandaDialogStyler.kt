package com.sentongoharuna.pulse

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

/** One action-colour and type route for every operator dialog. */
object DevelopUgandaDialogStyler {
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
            action.typeface = Typeface.DEFAULT_BOLD
        }
        dialog.findViewById<TextView>(android.R.id.message)?.let { body ->
            DevelopUgandaFivemods8Theme.applyTypeScale(body, 11f)
            body.setTextColor(DevelopUgandaFivemods8Theme.content)
        }
        val titleId = dialog.context.resources.getIdentifier("alertTitle", "id", "android")
        dialog.findViewById<TextView>(titleId)?.let { title ->
            DevelopUgandaFivemods8Theme.applyTypeScale(title, 13f)
            title.setTextColor(DevelopUgandaFivemods8Theme.content)
        }
        val cameraMenu = CameraPreviewStyle.cameraContext(dialog.context)
        if (cameraMenu) {
            CameraPreviewStyle.choices(dialog.listView, accent)
            for (id in listOf(-1,-2,-3)) dialog.getButton(id)?.let { CameraPreviewStyle.action(it, accent, id == -1) }
        }
        if (cameraMenu || (page!=null && dialog.listView!=null)) CameraOptionTimeout.dialog(dialog)
        styleWindow(dialog.window)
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
            action.typeface = Typeface.DEFAULT_BOLD
        }
        dialog.findViewById<TextView>(android.R.id.message)?.let { body ->
            DevelopUgandaFivemods8Theme.applyTypeScale(body, 11f)
            body.setTextColor(DevelopUgandaFivemods8Theme.content)
        }
        val titleId = dialog.context.resources.getIdentifier("alertTitle", "id", "android")
        dialog.findViewById<TextView>(titleId)?.let { title ->
            DevelopUgandaFivemods8Theme.applyTypeScale(title, 13f)
            title.setTextColor(DevelopUgandaFivemods8Theme.content)
        }
        val cameraMenu = CameraPreviewStyle.cameraContext(dialog.context)
        if (cameraMenu) {
            CameraPreviewStyle.choices(dialog.listView, accent)
            for (id in listOf(-1,-2,-3)) dialog.getButton(id)?.let { CameraPreviewStyle.action(it, accent, id == -1) }
        }
        if (cameraMenu || (page!=null && dialog.listView!=null)) CameraOptionTimeout.dialog(dialog)
        styleWindow(dialog.window)
        DevelopUgandaResponsiveDeviceLayout.applyDialogGeometry(dialog)
        return dialog
    }

    private fun styleWindow(window: android.view.Window?) {
        window ?: return
        window.decorView.elevation = 0f
        window.decorView.translationZ = 0f
        window.setBackgroundDrawable(GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(if (CameraPreviewStyle.cameraContext(window.context)) DevelopUgandaFivemods8Theme.surfaceScrim(191) else DevelopUgandaFivemods8Theme.surfaceRaised)
            cornerRadius = DevelopUgandaFivemods8Theme.radiusPx.toFloat()
            setStroke(maxOf(1, DevelopUgandaFivemods8Theme.spacingUnitPx / 8), DevelopUgandaFivemods8Theme.outline)
        })
    }
}
