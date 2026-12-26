package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Size
import android.view.Gravity
import android.widget.*
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.PreviewView
import java.util.Locale

/** Preview size and scaling never change the recording crop or the source pixels. */
internal data class FinderPlan(val lines:Int=1080,val full:Boolean=false) {
    fun target(fourThree:Boolean):Size?=if(lines==0)null else Size(if(fourThree)lines*4/3 else lines*16/9,lines)
    fun configure(builder:Preview.Builder,fourThree:Boolean):Preview.Builder {
        val wanted=target(fourThree) ?:return builder
        val aspect=if(fourThree) AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY else
            AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        return builder.setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(aspect)
            .setResolutionStrategy(ResolutionStrategy(wanted,ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)).build())
    }
    fun scale(half:Boolean=false)=if(half||full)PreviewView.ScaleType.FIT_CENTER else PreviewView.ScaleType.FILL_CENTER
    fun save(c:Context,p:DevelopUgandaCameraPage) {
        WorkflowSetup.prefs(c).edit().putInt("finder.$p.lines",lines).putBoolean("finder.$p.full",full).apply()
    }
    companion object {
        fun read(c:Context,p:DevelopUgandaCameraPage):FinderPlan {
            val s=WorkflowSetup.prefs(c)
            return FinderPlan(s.getInt("finder.$p.lines",if(BestPicture994.detail(c))PicturePolicy994.finderLines else 1080).takeIf {it==0||it==1080||it==1440} ?:1080,
                s.getBoolean("finder.$p.full",InterfaceSkin.active(c).defaultFit))
        }
    }
}

internal object Footage {
    const val VIDEO="du_open_video"
    /** Encoding headroom for the clean file. Never change manual / safe / device-rate requests. */
    fun masterRate(base:Int,quality:androidx.camera.video.Quality,hz:Int,style:ClarityStyle,manual:Boolean):Int {
        if(manual || !style.richer || base<=0)return base
        val fast=hz>40
        val minimum=when(quality) {
            androidx.camera.video.Quality.UHD -> if(fast)96 else 68
            androidx.camera.video.Quality.QHD -> if(fast)54 else 38
            androidx.camera.video.Quality.FHD -> if(fast)40 else 26
            else -> 0
        }
        return ClarityImage.target(maxOf(base,minimum*1000000),quality,hz,style)
    }
    private fun recent(c:Context)=c.duSharedPreferences("du_last_camera_signal",Context.MODE_PRIVATE)
    fun rate(bits:Int)=if(bits>0)String.format(Locale.US,"%.1f Mbps",bits/1000000.0) else "Device rate"
    fun bound(c:Context,p:DevelopUgandaCameraPage,preview:Size?,capture:Size?,bits:Int,photo:Boolean):String {
        val line="Preview    "+RecordingResolution.dimensions(preview)+"\n"+
            (if(photo)"Photo" else "Video")+"       "+RecordingResolution.dimensions(capture)+
            if(photo)"" else "\nEncoder target    "+rate(bits)
        recent(c).edit().putString("$p.signal",line).apply()
        return line
    }
    fun latest(c:Context,p:DevelopUgandaCameraPage)=recent(c).getString("$p.signal",null)
    fun open(a:Activity,p:DevelopUgandaCameraPage) {
        a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(p).destination).putExtra(VIDEO,true))
    }
    /** Measure packet timestamps and sizes without decoding frames or assuming constant FPS. */
    fun measure(c:Context,uri:Uri):String {
        val x=MediaExtractor()
        return try {
            x.setDataSource(c,uri,null)
            val track=(0 until x.trackCount).firstOrNull {x.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true}
                ?:return ""
            val format=x.getTrackFormat(track)
            val codec=when(val mime=format.getString(MediaFormat.KEY_MIME)) {
                "video/avc"->"H.264"
                "video/hevc"->"HEVC"
                else->mime?.removePrefix("video/").orEmpty()
            }
            if(android.os.Build.VERSION.SDK_INT<28)return codec
            x.selectTrack(track)
            var count=0
            var bytes=0L
            var first=Long.MAX_VALUE
            var last=Long.MIN_VALUE
            while(count<180 && x.sampleTime>=0) {
                first=minOf(first,x.sampleTime)
                last=maxOf(last,x.sampleTime)
                bytes+=x.sampleSize.coerceAtLeast(0)
                count++
                if(!x.advance())break
            }
            if(count<3 || last<=first)return codec
            val fps=(count-1)*1000000.0/(last-first)
            String.format(Locale.US,"%s  ·  %.1f fps  ·  %.1f Mbps\nMeasured over the first %d frames",codec,fps,8.0*bytes*fps/count/1000000,count)
        } catch(_:Exception) {""} finally {x.release()}
    }
    fun panel(a:Activity,p:DevelopUgandaCameraPage,rebind:(()->Unit)?=null,refresh:()->Unit={}) {
        val skin=InterfaceSkin.active(a)
        val box=WorkflowSetup.column(a)
        var finder=FinderPlan.read(a,p)
        var clarity=Clarity.cameraStyle(a,p)
        val originalMaster=MoviePlan.read(a,p)
        val initial=finder
        val originalOverride=WorkflowSetup.prefs(a).contains("finder.$p.full")
        var overrideFrame=originalOverride
        val start=clarity
        val recent=latest(a,p)
        val header=WorkflowSetup.title(a,if(recent==null)"Open this camera to check its actual sizes." else
            (if(rebind==null)"LAST SESSION" else "CURRENT SESSION")+"\n"+recent).apply {
            tag="footage_status";setTextColor(skin.accent);gravity=Gravity.CENTER;setPadding(6,12,6,14)
        }
        box.addView(header)
        val master=StudioTileGrid(a,115,2)
        master.addView(WorkflowSetup.button(a,"Video master","footage_master"){VideoDesk.show(a,p){refresh()}})
        master.addView(WorkflowSetup.button(a,"File report","footage_receipt"){VideoReport.show(a,p)})
        box.addView(master)
        val grid=StudioTileGrid(a,88,3)
        val sizes=listOf(0,1080,1440)
        val switches=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
        val help=WorkflowSetup.title(a,"").apply{setPadding(6,12,6,14)}
        val target=WorkflowSetup.title(a,"").apply {setTextColor(skin.accent);gravity=Gravity.CENTER}
        fun update(){
            for(i in sizes.indices)grid.getChildAt(i).isSelected=sizes[i]==finder.lines
            help.text=when(finder.lines){
                0->"Use the phone’s preview size."
                1080->"Request a full HD preview. The camera can lower this to keep the video running."
                else->"Request a larger preview for detail on wide screens. This can increase heat and power use."
            }
            target.text=if(clarity.richer)"Extra bitrate    "+clarity.boost+"%" else "Camera profile bitrate"
        }
        fun save(){
            if(overrideFrame)finder.save(a,p)
            else WorkflowSetup.prefs(a).edit().putInt("finder.$p.lines",finder.lines).remove("finder.$p.full").apply()
            WorkflowSetup.prefs(a).edit().putString(Clarity.key(p),clarity.encode()).apply()
            update();refresh()
        }
        sizes.forEach {n->
            grid.addView(WorkflowSetup.button(a,if(n==0)"Device" else n.toString()+"p","footage_$n"){
                finder=finder.copy(lines=n);save()
            }.apply {minHeight=(48*resources.displayMetrics.density).toInt()})
        }
        fun controls(){
            switches.removeAllViews()
            WorkflowSetup.toggleFor(a,switches,"Show the whole frame","footage_full","Prepare",{finder.full}){
                overrideFrame=true;finder=finder.copy(full=it);save()
            }
            WorkflowSetup.toggleFor(a,switches,"Prefer 4K in Auto","footage_uhd","Shoot",{clarity.uhd}) {
                clarity=clarity.copy(uhd=it);save()
            }
            WorkflowSetup.toggleFor(a,switches,"Higher master bitrate","footage_rich","Direct",{clarity.richer}){
                clarity=clarity.copy(richer=it);save();controls()
            }
            if(clarity.richer) {
                WorkflowSetup.toggleFor(a,switches,"Extra detail above 40 fps","footage_fast","Review",{clarity.motionRate}){
                    clarity=clarity.copy(motionRate=it);save()
                }
                switches.addView(target)
                switches.addView(SeekBar(a).apply {
                    tag="footage_boost";contentDescription="Extra bitrate in five percent steps"
                    max=12;progress=clarity.boost/5;minimumHeight=(48*resources.displayMetrics.density).toInt()
                    progressTintList=android.content.res.ColorStateList.valueOf(skin.accent)
                    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(v:SeekBar?,n:Int,user:Boolean) { if(user){clarity=clarity.copy(boost=n*5);save()} }
                        override fun onStartTrackingTouch(v:SeekBar?){}
                        override fun onStopTrackingTouch(v:SeekBar?){}
                    })
                })
            }
        }
        box.addView(WorkflowSetup.title(a,"Viewfinder size"))
        box.addView(grid);box.addView(help);box.addView(switches)
        box.addView(WorkflowSetup.title(a,"Showing the whole frame may leave bars. The preview and recording have separate sizes. An explicit lens resolution takes priority. Higher bitrate uses more storage. Manual rates and Safe mode stay in control."))
        box.addView(WorkflowSetup.button(a,"Restore previous settings","footage_restore"){overrideFrame=originalOverride;finder=initial;clarity=start;save();controls()})
        update();controls()
        val dialog=WorkflowSetup.sheet(a,studioName(p)+"   /   Video quality",box)
        if(rebind!=null)dialog.setOnDismissListener { if(initial!=finder || clarity.captureChanged(start) || MoviePlan.read(a,p)!=originalMaster)rebind() }
        else {
            val links=StudioTileGrid(a,114,2)
            links.addView(WorkflowSetup.button(a,"Open video","footage_start"){dialog.dismiss();open(a,p)}.apply {studioMark("review",skin.accent)})
            links.addView(WorkflowSetup.button(a,"Active sizes","footage_sizes"){dialog.dismiss();RecordingResolution.launch(a,p)}.apply {studioMark("resolution",skin.stage("Prepare"))})
            box.addView(links,1)
        }
    }
}
