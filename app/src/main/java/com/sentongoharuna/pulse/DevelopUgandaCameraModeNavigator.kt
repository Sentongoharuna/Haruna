package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

/**
 * The one routing table for the five camera faces. The hub uses the same
 * guarded activity targets through its route cards; the strip makes those
 * destinations reachable without returning to the Workflow/Home screen.
 */
object DevelopUgandaCameraModeRoutes {
    fun all(): List<DevelopUgandaModeProfile> = DevelopUgandaModeProfiles.all()

    internal fun guidance(page: DevelopUgandaCameraPage): Pair<String, String> = when (page) {
        DevelopUgandaCameraPage.MAIN -> "Capture photos and video with manual camera controls." to "Open Q for exposure controls or LUTs to preview a look."
        DevelopUgandaCameraPage.LIVE -> "Prepare your feed and start a live broadcast." to "Check the connection and microphone before going live."
        DevelopUgandaCameraPage.TIKTOK -> "Frame and record a vertical short." to "Check the subject’s headroom in the vertical frame."
        DevelopUgandaCameraPage.STATUS -> "Record a short update for sharing." to "Frame your update, then review the take before sharing."
        DevelopUgandaCameraPage.INTERVIEW -> "Frame the speaker and monitor interview audio." to "Check your subject and the microphone before each answer."
    }

    fun launch(activity: Activity, destination: DevelopUgandaModeProfile) {
        // Use the exact guarded Activity routing used by Workflow/Home cards.
        // This is called only after the departing CameraX session has had time
        // to release its hardware surface.
        DevelopUgandaModeProfiles.rememberSelected(activity, destination.page)
        if (DevelopUgandaV270Guidance.safeOpen(activity, destination.destination)) {
            activity.finish()
        }
    }
}

/**
 * The shared camera selector and Workflow shortcut. It is appended as the final child of every
 * camera deck. Its lower safe-area padding is part of the strip, so no screen
 * furniture can render below the camera strip.
 */
object DevelopUgandaCameraModeNavigator {

    // CameraX releases the use cases synchronously, but a physical device can
    // keep its previous surface for a little longer. This bounded pause gives
    // the next mode a clean preview surface without changing either camera
    // engine or any recording profile.
    private const val CAMERA_HANDOFF_SETTLE_MS = 850L

    fun create(
        activity: Activity,
        current: DevelopUgandaCameraPage,
        dp: (Int) -> Int,
        canNavigate: () -> Boolean,
        releaseCamera: () -> Unit
    ): View {
        Pro59.attach(activity,current)
        var handoffInFlight = false
        val outer =
            FrameLayout(activity).apply {
                tag = "fivemods_8_icon_strip"
                // GENERAL IMPROVE 3: the mode navigator is part of the
                // viewfinder, not a blue app-style card. The thin top rule and
                // selected-mode dot carry structure without covering preview.
                setBackgroundColor(DevelopUgandaFivemods8Theme.transparent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setOnApplyWindowInsetsListener { view, insets ->
                        view.setPadding(
                            0,
                            0,
                            0,
                            insets.getInsets(WindowInsets.Type.systemBars()).bottom
                        )
                        insets
                    }
                } else {
                    @Suppress("DEPRECATION")
                    setOnApplyWindowInsetsListener { view, insets ->
                        view.setPadding(0, 0, 0, insets.systemWindowInsetBottom)
                        insets
                    }
                }
            }

        outer.addView(
            View(activity).apply {
                background=null;visibility=View.GONE
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(1),
                Gravity.TOP
            )
        )

        val strip =
            FoldDock63(activity,current).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                tag="field58_dock"
                background=null
                setPadding(dp(3), dp(4), dp(3), dp(4))
            }
        outer.addView(
            strip,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(56),
                Gravity.BOTTOM
            )
        )

        val destinations = DevelopUgandaCameraModeRoutes.all()
        fun scanner()=activity.window.decorView.findViewWithTag<ShootingDial>("m4_console")
        fun scan(dial:ShootingDial){
            if(handoffInFlight || !canNavigate())return
            dial.openScanner()
        }
        fun chooseMode() {
            if (handoffInFlight) return
            val dial=scanner()
            val tools=if(dial==null)emptyList() else listOf("Scanner\nScan a document or open saved scans")
            val labels = tools + destinations.map { it.displayName + "\n" + DevelopUgandaCameraModeRoutes.guidance(it.page).first }
            DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Camera modes")
                .setSingleChoiceItems(labels.toTypedArray(), tools.size + destinations.indexOfFirst { it.page == current }) { dialog, position ->
                    dialog.dismiss()
                    val index=position-tools.size
                    if(index<0)scan(requireNotNull(dial))
                    else if (destinations[index].page != current) strip.getChildAt(index).performClick()
                }.setNeutralButton("Dock studio"){_,_->IconStudio973(strip.icons).show()}
                .setNegativeButton("Close", null).show()
        }
        fun shortcuts99(index:Int,button:View){
            val prefs=IconDock973.prefs(activity)
            val same=destinations[index].page==current
            val dial=scanner()
            val tools=if(dial==null)emptyList() else listOf("Scanner")
            val items=tools + listOf(if(same)"Camera settings" else "Open "+destinations[index].displayName,
                "Current picture controls","Current engine and presets","Arrange dock","Dock studio","All cameras",
                if(prefs.getBoolean("face99",false))"Use Island theme colour" else "Use camera signature colours",
                "Glass studio","Lens and resolution · "+destinations[index].displayName,
                "Picture controls · "+destinations[index].displayName,"Presets · "+destinations[index].displayName)
            android.app.AlertDialog.Builder(activity).setTitle(destinations[index].displayName+"  /  Quick tools")
                .setItems(items.toTypedArray()){d,position->
                    d.dismiss()
                    val i=position-tools.size
                    when(i){
                        -1->scan(requireNotNull(dial))
                        7->ThemeStudio992(activity).show()
                        in 8..10->if(same){
                            activity.window.decorView.findViewWithTag<LiveIsland>("is17_layer")?.shortcuts99(i-8)
                        }else button.post{Task992.request(destinations[index].page,i-8);button.performClick()}
                        3->strip.arrange99.menu()
                        4->IconStudio973(strip.icons).show()
                        5->chooseMode()
                        6->prefs.edit().putBoolean("face99",!prefs.getBoolean("face99",false)).apply()
                        else->if(i==0&&!same)button.post{button.performClick()}else{
                            val island=activity.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
                            if(island==null)FieldDesk9732(strip.icons).show()else island.shortcuts99(i)
                        }
                    }
                }.show()
        }
        var approved32:Cam19?=null
        destinations.forEach { destination ->
            val active = destination.page == current
            val tab =
                DevelopUgandaCameraModeGlyphView(
                    activity = activity,
                    glyph = destination.glyph,
                    active = active,
                    tagName = "camera_tab_" + destination.page.name,
                    label = if (destination.page == DevelopUgandaCameraPage.TIKTOK) "TikTok" else
                        destination.shortName.lowercase(java.util.Locale.ROOT).replaceFirstChar { it.uppercase() },
                ).apply {
                    contentDescription = DevelopUgandaFivemods12Identity.forPage(destination.page).badge
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tooltipText = destination.displayName
                    isSelected = active
                    isClickable = !active
                    isFocusable = true
                    androidx.core.view.ViewCompat.setStateDescription(this, if (active) "Current mode" else null)
                    setOnLongClickListener { shortcuts99(destinations.indexOf(destination),this); true }
                    if(active)setOnClickListener{
                        if(strip.icons.access.has(8)) FieldDesk9732(strip.icons).show() else chooseMode()
                    }
                    if (!active) {
                        WorkflowTouch.bind(this, WorkflowTouch.Group.ACTIONS)
                        setOnClickListener {
                            if (handoffInFlight) return@setOnClickListener
                            if (!canNavigate()) {
                                Toast.makeText(
                                    activity,
                                    "Stop recording before changing camera mode",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            if(approved32!=destination.page && strip.icons.access.flags and 192!=0){
                                if(strip.icons.access.has(7)){
                                    val list=destinations.filter{it.page!=current}
                                    android.app.AlertDialog.Builder(activity).setTitle("Switch camera")
                                        .setItems(list.map{it.displayName+"\n"+DevelopUgandaCameraModeRoutes.guidance(it.page).first}.toTypedArray()){_,i->
                                            val target=list[i]
                                            fun go(){
                                                approved32=target.page
                                                strip.getChildAt(destinations.indexOf(target)).performClick()
                                                approved32=null
                                            }
                                            if(strip.icons.access.has(6))android.app.AlertDialog.Builder(activity).setMessage("Open "+target.displayName+"?")
                                                .setPositiveButton("Switch"){_,_->go()}.setNegativeButton("Cancel",null).show() else go()
                                        }.setNegativeButton("Cancel",null).show()
                                }else android.app.AlertDialog.Builder(activity).setMessage("Open "+destination.displayName+"?")
                                    .setPositiveButton("Switch"){_,_->approved32=destination.page;performClick();approved32=null}
                                    .setNegativeButton("Cancel",null).show()
                                return@setOnClickListener
                            }
                            // CameraX releases the use cases immediately, but
                            // the physical camera/device surface closes a beat
                            // later. Starting the next mode in the same tap can
                            // leave its PreviewView holding the last frame.
                            WorkflowTouch.action(this, HapticFeedbackConstants.CONFIRM)
                            strip.icons.glide(this)
                            handoffInFlight = true
                            isEnabled = false
                            DevelopUgandaFiveModesDiagnostics.markSwitchRequested(
                                activity,
                                current,
                                destination.page
                            )
                            releaseCamera()
                            outer.postDelayed(
                                {
                                    if (!activity.isFinishing && !activity.isDestroyed) {
                                        DevelopUgandaCameraModeRoutes.launch(activity, destination)
                                    }
                                },
                                CAMERA_HANDOFF_SETTLE_MS
                            )
                        }
                    }
                }
            strip.addView(tab, LinearLayout.LayoutParams(0, dp(48), 1f))
        }

        // Workflow is a destination, never a sixth capture mode. Keep the mode
        // chooser, mode indices and camera hand-off unchanged.
        val workflow = DevelopUgandaCameraModeGlyphView(
            activity, null, false, "camera_open_workflow", "Workflow"
        ).apply {
            contentDescription = "Open Workflow · Hold for Dock studio and recovery"
            setOnLongClickListener { IconStudio973(strip.icons).show();true }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tooltipText = "Workflow"
            isFocusable = true
            WorkflowTouch.bind(this, WorkflowTouch.Group.ACTIONS)
            setOnClickListener {
                if (handoffInFlight || !activity.hasWindowFocus() || activity.isFinishing) return@setOnClickListener
                val island = activity.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
                if (!canNavigate() || island?.canOpenWorkflow() == false || ModeFaces.session() != null) {
                    Toast.makeText(activity, "Finish the current camera task before opening Workflow", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                WorkflowTouch.action(it)
                DevelopUgandaModeProfiles.rememberSelected(activity, ModeManager.identity(activity, current))
                val intent = Intent(activity, DevelopUgandaGeneralHubActivity::class.java)
                    .setAction(DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                // The camera's normal onPause/onResume releases and restores the
                // lens, so Back returns to the same viewfinder and settings.
                activity.startActivity(intent)
            }
        }
        strip.addView(workflow, LinearLayout.LayoutParams(0, dp(48), 1f))
        val cine=DevelopUgandaCameraModeGlyphView(activity,null,false,"camera_tab_CINEMATIC","Cine").apply {
            contentDescription="Cinematic camera"
            if(Build.VERSION.SDK_INT>=26)tooltipText="Cinematic"
            isFocusable=true
            WorkflowTouch.bind(this,WorkflowTouch.Group.ACTIONS)
            fun openCine(tool:Int=-1){
                if(handoffInFlight || !activity.hasWindowFocus() || activity.isFinishing || activity.isDestroyed)return
                val island=activity.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
                if(!canNavigate() || island?.canOpenWorkflow()==false || ModeFaces.session()!=null){
                    Toast.makeText(activity,"Finish the current camera task before opening Cinematic",Toast.LENGTH_SHORT).show()
                    return
                }
                WorkflowTouch.action(this)
                DevelopUgandaModeProfiles.rememberSelected(activity,ModeManager.identity(activity,current))
                // Same lifecycle handoff as Workflow. Back restores the active camera.
                Cinema94.open(activity,dockEntry=true,tool992=tool)
            }
            setOnLongClickListener{
                android.app.AlertDialog.Builder(activity).setTitle("Cinematic shortcuts").setItems(
                    arrayOf("Lens and format","Film presets","Exposure","Focus","Meter","Grade","Glass studio","Dock studio")){_,i->
                    when(i){
                        6->ThemeStudio992(activity).show()
                        7->IconStudio973(strip.icons).show()
                        else->postDelayed({openCine(listOf(0,6,1,4,2,5)[i])},220L)
                    }
                }.show()
                true
            }
            setOnClickListener{
                if(strip.icons.access.flags and 192==0)openCine()
                else android.app.AlertDialog.Builder(activity).setMessage("Open Cinematic?")
                    .setPositiveButton("Switch"){_,_->post{openCine()}}.setNegativeButton("Cancel",null).show()
            }
        }
        strip.addView(cine,LinearLayout.LayoutParams(0,dp(48),1f))
        return outer
    }
}

/** Each icon uses the same 24-unit coordinate system, independent of the
 * width of the phone or unfolded screen. The surrounding hit area stays large. */
internal class DevelopUgandaCameraModeGlyphView(
    activity: Activity,
    glyph: DevelopUgandaModeGlyph?,
    private val active: Boolean,
    tagName: String,
    private val label: String,
) : View(activity) {
    private val slot=glyph?.ordinal?:if(tagName=="camera_tab_CINEMATIC")6 else 5
    private val artist=Glyph973(this,slot)
    private val dock get()=(parent as? FoldDock63)?.icons
    fun feedback973()=if(dock?.access?.has(5)==true)0 else dock?.look?.slots?.get(slot)?.get(15)?:1
    override fun drawableStateChanged(){super.drawableStateChanged();invalidate()}
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        style = Paint.Style.STROKE
    }
    private val caption = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT
        strokeJoin = Paint.Join.ROUND
    }
    private val symbol = Path().apply {
        when (glyph) {
            DevelopUgandaModeGlyph.MAIN_CAMERA -> {
                moveTo(3f, 6.5f); lineTo(7f, 6.5f); lineTo(9f, 3.5f); lineTo(15f, 3.5f)
                lineTo(17f, 6.5f); lineTo(21f, 6.5f); quadTo(23f, 6.5f, 23f, 9f)
                lineTo(23f, 18f); quadTo(23f, 20.5f, 20f, 20.5f); lineTo(4f, 20.5f)
                quadTo(1f, 20.5f, 1f, 18f); lineTo(1f, 9f); quadTo(1f, 6.5f, 3f, 6.5f)
                close()
                addCircle(12f, 13f, 4.2f, Path.Direction.CW)
            }
            DevelopUgandaModeGlyph.LIVE_CAMERA -> {
                addRoundRect(1f, 5f, 15f, 19f, 3f, 3f, Path.Direction.CW)
                moveTo(15f, 10f); lineTo(22.5f, 6f); lineTo(22.5f, 18f); lineTo(15f, 14f)
                addCircle(8f, 12f, 2f, Path.Direction.CW)
            }
            DevelopUgandaModeGlyph.TIKTOK_NOTE -> {
                addOval(3.5f, 13.5f, 12f, 21.5f, Path.Direction.CW)
                moveTo(12f, 17.5f); lineTo(12f, 2.5f); quadTo(14f, 8f, 20f, 8f)
            }
            DevelopUgandaModeGlyph.STATUS_BUBBLE -> {
                moveTo(5f, 17.5f); quadTo(2f, 16.5f, 2f, 13f); lineTo(2f, 8f)
                quadTo(2f, 3.5f, 7f, 3.5f); lineTo(17f, 3.5f); quadTo(22f, 3.5f, 22f, 8f)
                lineTo(22f, 13f); quadTo(22f, 17.5f, 17f, 17.5f); lineTo(11f, 17.5f)
                lineTo(5f, 21.5f); close()
                moveTo(7f, 10.5f); lineTo(17f, 10.5f)
            }
            DevelopUgandaModeGlyph.INTERVIEW_MIC -> {
                addRoundRect(8f, 1.5f, 16f, 14f, 4f, 4f, Path.Direction.CW)
                moveTo(4f, 10f); cubicTo(4f, 21f, 20f, 21f, 20f, 10f)
                moveTo(12f, 18.25f); lineTo(12f, 22f)
                moveTo(8f, 22f); lineTo(16f, 22f)
            }
            null -> if(slot==6){
                addRoundRect(2f,10f,22f,21f,2f,2f,Path.Direction.CW)
                moveTo(2f,9f);lineTo(1f,5f);lineTo(21f,1f);lineTo(22f,5f);close()
                moveTo(10f,13f);lineTo(15f,15.5f);lineTo(10f,18f);close()
            }else{
                addRoundRect(2f, 2f, 10f, 9f, 2f, 2f, Path.Direction.CW)
                addRoundRect(14f, 15f, 22f, 22f, 2f, 2f, Path.Direction.CW)
                moveTo(6f, 9f); lineTo(6f, 15.5f); quadTo(6f, 18.5f, 9f, 18.5f); lineTo(14f, 18.5f)
            }
        }
    }
    init {
        tag = tagName
        CameraControlInk.register(this)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        if (Build.VERSION.SDK_INT >= 26) setDefaultFocusHighlightEnabled(false)
    }

    override fun getAccessibilityClassName(): CharSequence = android.widget.Button::class.java.name

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w,h,oldw,oldh)
        val d = resources.displayMetrics.density
        caption.textSize = minOf(11f * resources.displayMetrics.scaledDensity, h * .26f)
        val available = (w - 4f*d).coerceAtLeast(1f)
        val measured = caption.measureText(label)
        if (measured > available) caption.textSize *= available / measured
    }

    fun classic973(c:Canvas){
        c.save();c.translate(width*.5f,height*.405f);c.scale(height/36f,height/36f);c.translate(-12f,-12f)
        ink.color=android.graphics.Color.WHITE;ink.strokeWidth=1.85f;c.drawPath(symbol,ink);c.restore()
    }
    override fun onDraw(canvas: Canvas) {
        val unit = minOf(width, height).toFloat()
        if (unit <= 0f) return
        val spec=Pro59.spec(context)
        val hue = if(dock?.access?.has(2)==true || spec.tint==0) android.graphics.Color.WHITE else if(spec.tint==1) CameraPreviewStyle.accent(context) else Pro59.ink(context,spec,active)
        val access=dock?.access
        val names=access?.has(0)==true || Pro59.caption(spec,active)
        val bold=access?.has(1)==true
        if(caption.isFakeBoldText!=bold){
            caption.isFakeBoldText=bold
            caption.textSize=minOf((if(bold)13f else 11f)*resources.displayMetrics.scaledDensity,height*(if(bold).30f else .26f))
            caption.textSize*=minOf(1f,(width-4*resources.displayMetrics.density).coerceAtLeast(1f)/caption.measureText(label).coerceAtLeast(1f))
        }
        val edge = CameraControlInk.edge(this)
        // A fine dark keyline only over bright footage. Never paint a light
        // underlay, blur, shadow or halo on a dark scene.
        val keyline = if (spec.tint==0) 1.04f else if (edge==ControlOutline.DARK) minOf(1.17f,edge.widthDp*.8f) else .40f
        val scale = unit / 48f
        val mid = width * .5f
        val host=dock
        val row=host?.look?.slots?.get(slot)
        val upgraded=row!=null && row[0]!=4
        if(active && access?.has(3)==true){
            ink.color=0xff99f6dc.toInt();ink.strokeWidth=1.6f*scale
            val half=minOf(mid-2f*scale,35f*scale)
            canvas.drawRoundRect(mid-half,scale,mid+half,height-scale,11*scale,11*scale,ink)
        }
        val z=scale*Pro59.zoom(spec)*(if(upgraded)1.16f else 1f)
        if(active && spec.mark!=2 && host?.travelling()!=true){
            val span=if(spec.mark==0)8f else 1f
            for(pass in 0..1){
                ink.color=if(pass==0)0xb20a0f15.toInt() else if(upgraded && row!![3]==1)host!!.hue else hue
                ink.strokeWidth=scale*(if(spec.mark==0)1.7f else 3.5f)+if(pass==0)scale*1.2f else 0f
                canvas.drawLine(mid-span*scale,4*scale,mid+span*scale,4*scale,ink)
            }
        }
        canvas.save()
        canvas.translate(mid,height*(if(names).405f else .51f))
        canvas.scale(z,z)
        canvas.translate(-12f, -12f)
        fun symbolPass(colour: Int, extra: Float) {
            ink.color = colour
            ink.strokeWidth = 1.85f + extra
            canvas.drawPath(symbol, ink)
            if (isFocused) {
                ink.strokeWidth = 2f + extra
                canvas.drawLine(5f, -4.5f, 19f, -4.5f, ink)
            }
        }
        if(upgraded){
            artist.draw(canvas,row!!,host!!,active)
            if(isFocused){ink.color=android.graphics.Color.WHITE;ink.strokeWidth=1.5f;canvas.drawLine(4f,-3f,20f,-3f,ink)}
        }else{
            if (keyline > 0f) symbolPass(0xff10151b.toInt(), 2f * keyline)
            symbolPass(hue, 0f)
        }
        canvas.restore()
        if(!names)return
        val baseline = height - caption.descent() - 1.5f * scale
        if (keyline > 0f) {
            caption.color = 0xff10151b.toInt()
            caption.style = Paint.Style.STROKE
            caption.strokeWidth = 1.7f * keyline * scale
            canvas.drawText(label, mid, baseline, caption)
        }
        caption.color = android.graphics.Color.WHITE
        caption.style = Paint.Style.FILL
        canvas.drawText(label, mid, baseline, caption)
    }
}
