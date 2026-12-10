package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import java.io.StringWriter

internal fun checkLutStudio(test: Instrumentation, app: Context) {
    val engine = DevelopUgandaColorEngine
    val scope = "STUDIO_FIXTURE"
    val look = "LAKE_DAWN"
    val named = "Fixture blue balance"
    fun cube() = requireNotNull(engine.studioCube(app, scope, engine.resolve(app,scope,"GENERAL")))
    fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(cmd)).bufferedReader().use { it.readText() }
    fun buttons(view: View): List<Button> = when (view) {
        is Button -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
        else -> emptyList()
    }
    engine.setSelectedMenuIndex(app,scope,engine.profiles.indexOfFirst { it.id == look }.also { check(it >= 0) } + 2)
    engine.setStrength(app,scope,100); StudioLutRecipes.reset(app,scope,look)
    val first = cube()[8][8][8]
    StudioLutRecipes.setTrim(app,scope,look,0,45)
    val warm = cube()
    check(Color.red(warm[8][8][8]) > Color.red(first) && Color.blue(warm[8][8][8]) < Color.blue(first))
    StudioLutRecipes.save(app,scope,"GENERAL",named)
    StudioLutRecipes.reset(app,scope,look); engine.setSelectedMenuIndex(app,scope,1)
    check(StudioLutRecipes.load(app,scope,named) && cube()[8][8][8] == warm[8][8][8])
    val output = StringWriter(); StudioLutRecipes.writeCube(output,warm)
    val lines = output.toString().trim().lines()
    check(lines.size == 4915 && lines[1] == "LUT_3D_SIZE 17")
    check(kotlin.math.abs(lines[3].substringBefore(' ').toDouble() - Color.red(warm[1][0][0])/255.0)<.00001)
    val oldSize = Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    val density = Regex("""Override density: (\d+)""").find(shell("wm density"))?.groupValues?.get(1)
    try {
        shell("wm density 160")
        listOf("390x840" to "LutStudioPhone", "850x900" to "LutStudioFold").forEach { (size,name) ->
            shell("wm size $size"); SystemClock.sleep(450)
            val screen = test.startActivitySync(Intent(app,DevelopUgandaColorStudioActivity::class.java)
                .putExtra(DevelopUgandaColorStudioActivity.EXTRA_SCOPE,scope).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            try {
                test.waitForIdleSync(); SystemClock.sleep(350)
                saveWorkflowScreenshot(test,app,name)
                test.runOnMainSync { buttons(screen.window.decorView).single { it.text == "Adjust" }.performClick() }
                test.waitForIdleSync()
                if (name == "LutStudioFold") saveWorkflowScreenshot(test,app,"LutAdjust")
            } finally { test.runOnMainSync { screen.finish() }; test.waitForIdleSync() }
        }
        val editor = test.startActivitySync(Intent(app,DevelopUgandaEditorActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            test.waitForIdleSync()
            val tabs = editor.window.decorView.findViewWithTag<LinearLayout>("editor_workspace_tabs")
            val home = tabs.findViewWithTag<View>("editor_home")
            check(home.isShown && home.height > 0 && (0 until tabs.childCount).all { tabs.getChildAt(it).top == home.top && tabs.getChildAt(it).bottom == home.bottom })
            saveWorkflowScreenshot(test,app,"TimelineHomeFold")
        } finally { test.runOnMainSync { editor.finish() }; test.waitForIdleSync() }
    } finally {
        StudioLutRecipes.remove(app,named); StudioLutRecipes.reset(app,scope,look)
        shell("wm size "+(oldSize ?: "reset")); shell("wm density "+(density ?: "reset"))
    }
}
