package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.view.View
import android.widget.LinearLayout
import org.json.JSONObject
import kotlin.math.min

internal data class CompositionStyle(
    val enabled: Boolean = false,
    val spiral: Boolean = true,
    val triangles: Boolean = false,
    val grid: Boolean = false,
    val eyeline: Boolean = false,
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val squares: Boolean = false,
    val height: Int = 33,
    val colour: String = "Amber",
    val opacity: Int = 85
) {
    fun encode() = JSONObject().apply {
        put("enabled",enabled); put("spiral",spiral); put("triangles",triangles); put("grid",grid)
        put("eyeline",eyeline); put("flipX",flipX); put("flipY",flipY); put("squares",squares)
        put("height",height); put("colour",colour); put("opacity",opacity)
    }.toString()

    companion object {
        fun decode(raw: String?): CompositionStyle? {
            if (raw == null) return null
            return runCatching {
                val o = JSONObject(raw)
                CompositionStyle(o.getBoolean("enabled"),o.optBoolean("spiral",true),
                    o.optBoolean("triangles"),o.optBoolean("grid"),o.optBoolean("eyeline"),
                    o.optBoolean("flipX"),o.optBoolean("flipY"),o.optBoolean("squares"),
                    o.optInt("height",33).coerceIn(1,99),o.optString("colour","Amber"),
                    o.optInt("opacity",85).coerceIn(1,100))
            }.getOrNull()
        }
    }
}

internal object CompositionGuides {
    const val OPEN = "open_composition_guides"
    val colours = linkedMapOf("Amber" to Color.rgb(255,199,57),"Cyan" to Color.rgb(89,237,255),
        "White" to Color.WHITE,"Magenta" to Color.rgb(255,110,211))
    fun key(page: DevelopUgandaCameraPage) = CameraFraming.key(page,"composition")
    fun cameraStyle(c: Context,page: DevelopUgandaCameraPage) =
        CompositionStyle.decode(WorkflowSetup.prefs(c).getString(key(page),null)) ?: CompositionStyle()

    fun launch(a: Activity, page: DevelopUgandaCameraPage = DevelopUgandaModeProfiles.selected(a).page) {
        a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(page).destination).putExtra(OPEN,true))
    }
    fun camera(a: Activity,page: DevelopUgandaCameraPage) {
        val prefs = WorkflowSetup.prefs(a)
        controls(a,DevelopUgandaModeProfiles.forPage(page).displayName, cameraStyle(a,page),CompositionStyle(),
            "Restore camera defaults", { style -> prefs.edit().putString(key(page),style.encode()).apply() },
            { prefs.edit().remove(key(page)).apply() }, "Review a saved take") { ReviewSource.open(a,inspectGuides=true) }
    }

    private fun reviewPrefs(c: Context) = c.duSharedPreferences("composition_review",Context.MODE_PRIVATE)
    fun recorded(c: Context,uri: Uri) = CompositionStyle.decode(ResolutionReceipt.read(c,uri)?.composition)
    fun reviewStyle(c: Context,uri: Uri) = CompositionStyle.decode(reviewPrefs(c).getString(uri.toString(),null))
        ?: recorded(c,uri) ?: CompositionStyle()
    fun review(a: Activity,uri: Uri, changed: (CompositionStyle)->Unit) {
        val prefs = reviewPrefs(a)
        val original = recorded(a,uri)
        val mode = ResolutionReceipt.read(a,uri)?.page?.let { runCatching { DevelopUgandaCameraPage.valueOf(it) }.getOrNull() }
        controls(a,if (original==null) "Review · manual guides" else "Review · ${mode?.name ?: "camera"} take",
            reviewStyle(a,uri),original ?: CompositionStyle(),if(original==null) "Restore review defaults" else "Restore recorded guides",
            { style -> prefs.edit().putString(uri.toString(),style.encode()).apply(); changed(style) },
            { prefs.edit().remove(uri.toString()).apply(); changed(original ?: CompositionStyle()) },
            "Open camera guides") { launch(a,mode ?: DevelopUgandaModeProfiles.selected(a).page) }
    }

    private fun controls(a: Activity, source: String, initial: CompositionStyle, inherited: CompositionStyle,
                         resetLabel: String, write: (CompositionStyle)->Unit, reset: ()->Unit,
                         link: String, follow: ()->Unit) {
        var style = initial
        val body = WorkflowSetup.column(a)
        body.addView(WorkflowSetup.title(a,source+" · guide preview"))
        val sample = object : View(a) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val scene = androidx.core.content.ContextCompat.getDrawable(a,R.drawable.focus_reference)
            override fun onDraw(canvas: Canvas) {
                val w=width.toFloat(); val h=height.toFloat()
                scene?.let {
                    val scale=maxOf(w/it.intrinsicWidth,h/it.intrinsicHeight)
                    val sw=(it.intrinsicWidth*scale).toInt(); val sh=(it.intrinsicHeight*scale).toInt()
                    it.setBounds((width-sw)/2,(height-sh)/2,(width+sw)/2,(height+sh)/2); it.draw(canvas)
                }
                CompositionGuides.draw(canvas,RectF(0f,0f,w,h),style,resources.displayMetrics.density,paint)
            }
        }.apply { tag="composition_sample"; contentDescription="Guide preview on a reference frame" }
        body.addView(sample,LinearLayout.LayoutParams(-1,(142*a.resources.displayMetrics.density).toInt()))
        val settings = LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }; body.addView(settings)
        fun update(s: CompositionStyle) { style=s; write(s); sample.invalidate() }
        fun toggle(id:String,label:String,read:()->Boolean,set:(Boolean)->CompositionStyle) {
            WorkflowSetup.toggle(a,settings,label,"composition_"+id,read) { update(set(it)) }
        }
        fun <T> choice(id:String,label:String,items:List<T>,current:()->T,set:(T)->CompositionStyle,suffix:String="") {
            val btn=WorkflowSetup.button(a,"","composition_"+id) {}
            fun sync() { btn.text="$label · ${current()}$suffix" }
            btn.setOnClickListener {
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle(label)
                    .setSingleChoiceItems(items.map { "$it$suffix" }.toTypedArray(),items.indexOf(current())) { d,i ->
                        update(set(items[i])); sync(); d.dismiss()
                    }.setNegativeButton("Cancel",null).show()
            }
            sync(); settings.addView(btn)
        }
        fun render() {
            settings.removeAllViews()
            toggle("enabled","Show composition guides",{style.enabled}) { style.copy(enabled=it) }
            toggle("spiral","Golden spiral",{style.spiral}) { style.copy(spiral=it) }
            toggle("triangles","Golden triangles",{style.triangles}) { style.copy(triangles=it) }
            toggle("grid","4 × 2 grid",{style.grid}) { style.copy(grid=it) }
            toggle("eyeline","Interview eyeline",{style.eyeline}) { style.copy(eyeline=it) }
            choice("height","Eyeline from top",listOf(20,25,33,40,50),{style.height},{style.copy(height=it)},"%")
            toggle("flip_x","Mirror spiral and triangles",{style.flipX}) { style.copy(flipX=it) }
            toggle("flip_y","Flip spiral and triangles vertically",{style.flipY}) { style.copy(flipY=it) }
            toggle("squares","Show spiral construction squares",{style.squares}) { style.copy(squares=it) }
            choice("colour","Guide colour",colours.keys.toList(),{style.colour},{style.copy(colour=it)})
            choice("opacity","Line opacity",listOf(25,50,70,85,100),{style.opacity},{style.copy(opacity=it)},"%")
        }
        render()
        body.addView(WorkflowSetup.button(a,resetLabel,"composition_reset") {
            reset(); style=inherited; render(); sample.invalidate()
        })
        body.addView(WorkflowSetup.button(a,link,"composition_link",follow))
        WorkflowSetup.sheet(a,"Composition guides",body)
    }

    fun draw(c:Canvas,bounds:RectF,s:CompositionStyle,density:Float,p:Paint) {
        if(!s.enabled || bounds.isEmpty) return
        val outer=c.save()
        c.clipRect(bounds); c.translate(bounds.left,bounds.top)
        val w=bounds.width(); val h=bounds.height()
        p.style=Paint.Style.STROKE; p.strokeWidth=1.6f*density
        p.color=colours[s.colour] ?: Color.WHITE; p.alpha=s.opacity*255/100
        if(s.grid) {
            for (i in 1..3) c.drawLine(w*i/4,0f,w*i/4,h,p)
            c.drawLine(0f,h/2,w,h/2,p)
        }
        if(s.eyeline) {
            val y=h*s.height/100f
            c.drawLine(0f,y,w,y,p)
            for(x in listOf(w/3,2*w/3)) c.drawCircle(x,y,4*density,p)
        }
        c.scale(if(s.flipX) -1f else 1f,if(s.flipY) -1f else 1f,w/2,h/2)
        if(s.triangles) {
            c.drawLine(0f,0f,w,h,p)
            val sum=w*w+h*h
            val u=w*w/sum; val v=h*h/sum
            c.drawLine(w,0f,u*w,u*h,p); c.drawLine(0f,h,v*w,v*h,p)
        }
        if(s.spiral) {
            val phi=(1f+kotlin.math.sqrt(5f))/2f
            val landscape=w>=h
            val unit=min(if(landscape) w/phi else h/phi,if(landscape) h else w)
            c.translate(w/2,h/2)
            if(!landscape) c.rotate(90f)
            c.translate(-unit*phi/2,-unit/2)
            val r=RectF(0f,0f,unit*phi,unit)
            repeat(11) { i ->
                val side=min(r.width(),r.height())
                val cx:Float; val cy:Float
                val box=RectF(r)
                when(i%4) {
                    0->{box.right=box.left+side; cx=box.right; cy=box.bottom; r.left=box.right}
                    1->{box.bottom=box.top+side; cx=box.left; cy=box.bottom; r.top=box.bottom}
                    2->{box.left=box.right-side; cx=box.left; cy=box.top; r.right=box.left}
                    else->{box.top=box.bottom-side; cx=box.right; cy=box.top; r.bottom=box.top}
                }
                if(s.squares) c.drawRect(box,p)
                c.drawArc(cx-side,cy-side,cx+side,cy+side,((180+90*i)%360).toFloat(),90f,false,p)
            }
        }
        c.restoreToCount(outer)
    }
}
