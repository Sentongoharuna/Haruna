package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.*
import androidx.core.view.ViewCompat
import kotlin.math.roundToInt

/** The dashboard and the detailed panels read and write the same per-camera settings.
 * Read again on each change so a switch never discards the other options of a tool. */
internal class CameraSwitches(private val c:Context, val page:DevelopUgandaCameraPage) {
    class Option(val id:String,val label:String,val read:()->Boolean,val write:(Boolean)->Unit)
    class Group(val key:String,val title:String,val caption:String,val color:Int,val options:List<Option>)
    private val prefs=WorkflowSetup.prefs(c)
    private fun store(key:String,value:String) { prefs.edit().putString(key,value).apply() }
    private fun clarity(id:String,label:String,get:(ClarityStyle)->Boolean,set:ClarityStyle.(Boolean)->ClarityStyle)=
        Option(id,label,{get(Clarity.cameraStyle(c,page))}) { on ->
            store(Clarity.key(page),Clarity.cameraStyle(c,page).set(on).encode())
        }
    private fun guides(id:String,label:String,get:(CompositionStyle)->Boolean,set:CompositionStyle.(Boolean)->CompositionStyle)=
        Option(id,label,{get(CompositionGuides.cameraStyle(c,page))}) { on ->
            store(CompositionGuides.key(page),CompositionGuides.cameraStyle(c,page).set(on).encode())
        }
    private fun checkFrame(id:String,label:String,get:(FrameSettings)->Boolean,set:FrameSettings.(Boolean)->FrameSettings)=
        Option(id,label,{get(FrameCheck.cameraStyle(c,page))}) { on ->
            store(FrameCheck.key(page),FrameCheck.cameraStyle(c,page).set(on).encode())
        }
    private fun match(id:String,label:String,get:(MatchStyle)->Boolean,set:MatchStyle.(Boolean)->MatchStyle)=
        Option(id,label,{get(ShotMatch.cameraStyle(c,page))}) { on ->
            store(ShotMatch.key(page),ShotMatch.cameraStyle(c,page).set(on).encode())
        }
    private fun flag(key:String,id:String,label:String,default:Boolean)=Option(id,label,
        {prefs.getBoolean(key,default)}) { on -> prefs.edit().putBoolean(key,on).apply() }
    private fun spot(id:String,label:String,default:Boolean=true)=flag("spotColour.$page.$id",id,label,default)
    val groups=listOf(
        Group("clarity","Clarity","Filter in loupe and Review",Color.rgb(80,229,211),listOf(
            clarity("filter","Clarity filter",{it.enabled}) { copy(enabled=it) },
            clarity("compare","Compare original and filtered",{it.compare}) { copy(compare=it) },
            clarity("sharp","Sharpen fine detail",{it.sharpen}) { copy(sharpen=it) },
            clarity("smooth","Smooth flat areas",{it.smooth}) { copy(smooth=it) },
            clarity("diagonals","Include diagonal detail",{it.diagonals}) { copy(diagonals=it) },
            clarity("colour","Clean colour noise in shadows",{it.colourClean}) { copy(colourClean=it) },
            clarity("noise","Avoid sharpening isolated noise",{it.noiseGuard}) { copy(noiseGuard=it) },
            clarity("texture","Boost fine textures",{it.texture}) { copy(texture=it) },
            clarity("halo","Limit edge halos",{it.halo}) { copy(halo=it) },
            clarity("protect","Protect shadows and whites",{it.protect}) { copy(protect=it) },
            clarity("peak","Highlight sharp edges in the loupe",{it.peaking}) { copy(peaking=it) },
            clarity("zebra","Stripe bright areas in the loupe",{it.zebra}) { copy(zebra=it) },
            clarity("location","Show inspection box",{it.location}) { copy(location=it) },
            clarity("refresh","Refresh live sample every 2 seconds",{it.refresh}) { copy(refresh=it) }
        )),
        Group("resolution","Recording resolution","Prefer Ultra HD in Auto",Color.rgb(109,199,255),listOf(
            clarity("uhd","Prefer 4K in Auto",{it.uhd}) { copy(uhd=it) },
            clarity("richer","Higher master bitrate",{it.richer}) { copy(richer=it) },
            clarity("fast","Add 10 bitrate points above 40 fps",{it.motionRate}) { copy(motionRate=it) },
            flag("resolution.$page.remember","remember","Remember settings by lens",true)
        )),
        Group("frame_check","Frame check","Show safe zones",Color.rgb(254,194,101),listOf(
            checkFrame("zones","Show safe zones",{it.zones}) { copy(zones=it) },
            checkFrame("hist","RGB histogram",{it.histogram}) { copy(histogram=it) },
            checkFrame("clipping","Count clipped channels",{it.clipping}) { copy(clipping=it) },
            checkFrame("safe","Measure safe area only",{it.safeOnly}) { copy(safeOnly=it) },
            checkFrame("header","Reserve header area",{it.header}) { copy(header=it) },
            checkFrame("captions","Reserve caption area",{it.captions}) { copy(captions=it) },
            checkFrame("controls","Reserve side controls",{it.controls}) { copy(controls=it) },
            checkFrame("left","Put controls on left",{it.left}) { copy(left=it) },
            checkFrame("shade","Shade reserved space",{it.shade}) { copy(shade=it) },
            checkFrame("red","Red histogram",{it.red}) { copy(red=it) },
            checkFrame("green","Green histogram",{it.green}) { copy(green=it) },
            checkFrame("blue","Blue histogram",{it.blue}) { copy(blue=it) },
            checkFrame("refresh","Refresh every 2 seconds",{it.auto}) { copy(auto=it) }
        )),
        Group("composition","Composition guides","Overlay on camera",Color.rgb(178,156,255),listOf(
            guides("guides","Show composition guides",{it.enabled}) { copy(enabled=it) },
            guides("spiral","Spiral",{it.spiral}) { copy(spiral=it) },
            guides("triangles","Diagonal triangles",{it.triangles}) { copy(triangles=it) },
            guides("grid","Grid",{it.grid}) { copy(grid=it) },
            guides("eyeline","Eye line",{it.eyeline}) { copy(eyeline=it) },
            guides("x","Mirror horizontally",{it.flipX}) { copy(flipX=it) },
            guides("y","Mirror vertically",{it.flipY}) { copy(flipY=it) },
            guides("squares","Spiral squares",{it.squares}) { copy(squares=it) }
        )),
        Group("shot_match","Shot match","Compare to reference",Color.rgb(255,142,173),listOf(
            match("compare","Compare to pinned reference",{it.enabled}) { copy(enabled=it) },
            match("blend","Blend guide on camera",{it.guide}) { copy(guide=it) },
            match("labels","Show labels",{it.labels}) { copy(labels=it) },
            match("swap","Swap reference and subject",{it.swap}) { copy(swap=it) },
            match("mirror","Flip reference",{it.flip}) { copy(flip=it) },
            match("stats","Show measurements",{it.stats}) { copy(stats=it) },
            match("mono","Monochrome difference",{it.mono}) { copy(mono=it) },
            match("safe","Compare safe area only",{it.safe}) { copy(safe=it) },
            match("refresh","Refresh automatically",{it.auto}) { copy(auto=it) }
        )),
        Group("spot","Spot colour","Auto refresh every 2 s",Color.rgb(126,226,156),listOf(
            spot("auto","Refresh every 2 seconds",false),spot("rgb","RGB values"),spot("hex","Hex code"),
            spot("clip","Show clipped channels"),spot("delta","Difference from reference")
        ))
    )
    private fun pinKey(g:Group)="home.pin.$page."+g.key
    fun homeFlag(g:Group):Option {
        val id=prefs.getString(pinKey(g),null)
        return g.options.firstOrNull { it.id==id } ?: g.options.first()
    }
    fun setHomeFlag(g:Group,o:Option) {
        require(g in groups && o in g.options)
        prefs.edit().putString(pinKey(g),o.id.takeUnless { it==g.options.first().id }).apply()
    }
    fun openTool(a:Activity,key:String) {
        when(key) {
            "clarity" -> Clarity.launch(a,page)
            "resolution" -> RecordingResolution.launch(a,page)
            "frame_check" -> FrameCheck.launch(a,page)
            "composition" -> CompositionGuides.launch(a,page)
            "shot_match" -> ShotMatch.launch(a,page)
            "spot" -> SpotColour.launch(a,page)
        }
    }
    fun review(a:Activity,key:String,camera:DevelopUgandaCameraPage?=null) {
        when(key) {
            "clarity" -> ReviewSource.open(a,camera,inspectClarity=true)
            "resolution" -> ReviewSource.open(a,camera,inspectSize=true)
            "frame_check" -> ReviewSource.open(a,camera,inspectFrame=true)
            "composition" -> ReviewSource.open(a,camera,inspectGuides=true)
            "shot_match" -> ReviewSource.open(a,camera,inspectMatch=true)
            "spot" -> ReviewSource.open(a,camera,inspectColour=true)
        }
    }
    fun show(a:Activity,first:String="clarity",changed:()->Unit={}) {
        val box=WorkflowSetup.column(a)
        val nav=StudioTileGrid(a,124,3)
        val body=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
        box.addView(nav)
        box.addView(body)
        val tabs=mutableListOf<Button>()
        fun render(group:Group) {
            body.removeAllViews()
            tabs.forEachIndexed { i,b -> b.isSelected=groups[i]==group }
            val hint=when(group.key) {
                "clarity" -> "The filter changes the loupe and saved copies. Monitoring marks stay out of the export."
                "resolution" -> "Actual resolution depends on the lens. Explicit size, manual rate and Safe mode take priority. Extra bitrate needs Higher master bitrate."
                "frame_check" -> "Safe zones show where captions and controls can cover the picture. The master stays clean."
                "composition" -> "Turn on the guides and choose one or more shapes. Adjust colour and placement in the camera."
                "shot_match" -> "Pin a reference in Shot match before using the comparison or blend guide."
                else -> "Read the selected point on a preview frame. Save a reference in Spot colour for comparison."
            }
            body.addView(WorkflowSetup.title(a,hint).apply { setPadding(0,14,0,14) })
            val links=StudioTileGrid(a,115,2)
            links.addView(WorkflowSetup.button(a,"Open tool","desk_open") { openTool(a,group.key) })
            links.addView(WorkflowSetup.button(a,"Review a take","desk_review") { review(a,group.key) })
            body.addView(links)
            for(option in group.options) WorkflowSetup.toggle(a,body,option.label,"desk_"+group.key+"_"+option.id,option.read) { on ->
                option.write(on)
                changed()
            }
        }
        for(g in groups) {
            val b=WorkflowSetup.button(a,g.title,"desk_tab_"+g.key) { render(g) }
            tabs+=b
            nav.addView(b)
        }
        render(groups.firstOrNull { it.key==first } ?: groups.first())
        WorkflowSetup.sheet(a,studioName(page)+" camera controls",box)
    }
}

/** The title opens a tool. The adjacent, separately focusable switch edits only its named function. */
internal class StudioSwitchboard(private val a:Activity) {
    private val d=a.resources.displayMetrics.density
    private fun px(value:Int)=(value*d).roundToInt()
    private val banks=DevelopUgandaModeProfiles.all().associate { it.page to CameraSwitches(a,it.page) }
    val current get()=banks.getValue(DevelopUgandaModeProfiles.selected(a).page)
    val dial=StudioOptics(a).apply {
        isFocusable=true
        setOnClickListener { WorkflowTouch.action(it); this@StudioSwitchboard.current.show(a) { sync() } }
        WorkflowTouch.bind(this,WorkflowTouch.Group.CARDS)
    }
    val rack:ClarityRack=ClarityRack(a) { sync() }
    val rail:ShotRail=ShotRail(a,"desk_step_") { openStep(it) }
    fun openStep(i:Int?=null) {
        val bank=current
        if(i!=null)ShotPlan(a,bank).choose(i)
        ShotDesk(a,bank) { sync() }.show()
    }
    private val refreshers=mutableListOf<(Boolean)->Unit>()
    val header=WorkflowSetup.title(a,"").apply {
        tag="desk_header"
        setTypeface(typeface,android.graphics.Typeface.BOLD)
        setPadding(px(4),px(4),0,px(6))
        ViewCompat.setAccessibilityHeading(this,true)
    }
    fun sync(animate:Boolean=false) {
        val bank=current
        dial.update(bank.page)
        rack.sync()
        rail.display(ShotPlan(a,bank))
        val label=studioName(bank.page)+" camera tools"+if(InterfaceSkin.active(a).flag("count"))
            "   ·   "+bank.groups.count { bank.homeFlag(it).read() }+"/"+bank.groups.size+" on" else ""
        header.text=label
        header.contentDescription=label
        refreshers.forEach { it(animate) }
    }
    fun row(group:CameraSwitches.Group,button:Button):View {
        val line=LinearLayout(a).apply {
            orientation=LinearLayout.HORIZONTAL
            gravity=Gravity.CENTER_VERTICAL
            tag="desk_row_"+group.key
            minimumHeight=px(56)
        }
        button.studioMark(group.key,group.color)
        button.setPaddingRelative(px(10),px(7),px(3),px(7))
        button.minHeight=px(52)
        button.contentDescription="Open "+group.title+". Hold for individual switches."
        button.setOnLongClickListener { current.show(a,group.key) { sync() };true }
        val badge=QMainStateTag(a)
        val target=FrameLayout(a).apply {
            tag="desk_switch_"+group.key
            isFocusable=true
            minimumHeight=px(52)
            addView(badge,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
        }
        fun option():CameraSwitches.Option {
            val bank=current
            return bank.homeFlag(bank.groups.first { it.key==group.key })
        }
        var lastId=""
        fun refresh(animate:Boolean) {
            val flag=option()
            if(lastId!=flag.id) {
                lastId=flag.id
                val caption=if(flag.id==group.options.first().id)group.caption else "★ "+flag.label
                WorkflowMenuStyle.label(button,group.title,if(InterfaceSkin.active(a).flag("captions"))caption else "")
                button.contentDescription=group.title+". "+flag.label+". Hold for individual switches."
            }
            val on=flag.read()
            badge.show(on,StudioCardStyle.badge(a),animate && StudioCardStyle.motion(a))
            target.contentDescription=studioName(current.page)+" · "+flag.label
            ViewCompat.setStateDescription(target,if(on) "On" else "Off")
        }
        target.accessibilityDelegate=object:View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host:View,info:AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host,info)
                info.className="android.widget.Switch"
                info.isCheckable=true
                info.isChecked=option().read()
            }
        }
        target.setOnClickListener {
            WorkflowTouch.action(it)
            val opt=option()
            opt.write(!opt.read())
            sync(true)
        }
        badge.attachTo(target)
        WorkflowTouch.bind(target,WorkflowTouch.Group.SETTINGS)
        refreshers.add(::refresh)
        refresh(false)
        line.addView(button,LinearLayout.LayoutParams(0,-2,1f))
        line.addView(target,LinearLayout.LayoutParams(-2,-2).apply { marginStart=px(5) })
        return line
    }
}
