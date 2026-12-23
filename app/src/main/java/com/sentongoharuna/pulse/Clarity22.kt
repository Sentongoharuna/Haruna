package com.sentongoharuna.pulse

import android.graphics.*
import android.net.Uri
import android.os.SystemClock
import android.view.*
import android.widget.*
import kotlin.math.*

/** One catalogue for the workflow, viewfinder, settings and Island. */
internal object Clarity22 {
    val groups=listOf(81..84,85..88,89..92,93..96,97..100)
    val titles=listOf(
        "Recording budget","Vertical crop check","Clarity recipes","Quality targets",
        "Highlight stripes","Shadow stripes","RGB clipping","Nine-zone detail",
        "Lift shadows","Soften highlights","Edge definition","Smooth fine noise",
        "Match brightness","Watch centre detail","Match colour","Take markers",
        "Frame timing","Exposure timeline","Find a clear frame","Compare photo corrections"
    )
    val hints=listOf(
        "Estimate minutes from free space and your planned bitrate. Reserve space for other files.",
        "Check the pixels left after a central 9:16 crop. Choose a delivery size before you film again.",
        "Load four strengths for this camera and profile. Your individual ON/OFF choices are preserved.",
        "Set your frame rate and bright-area limits for Review 97 and 98.",
        "Amber stripes show pixels at or above your brightness limit. Change exposure manually.",
        "Blue stripes show the darkest areas. Increase light or reframe to protect detail.",
        "Colour marks channels at their upper limit. White means all three are near maximum.",
        "Each zone scores local texture from 0 to 100. Compare the same subject and framing. Noise can raise the score.",
        "Brighten dark midtones while holding black and white endpoints.",
        "Reduce bright midtones. Fully clipped detail cannot be recovered.",
        "Strengthen texture with limited overshoot on the photo copy.",
        "Reduce small variations in smooth areas of the photo copy.",
        "Save a reference. Compare mean picture brightness under the same lighting.",
        "Keep the same subject in the centre. Watch its detail score against your reference.",
        "Compare channel shares against the same scene. A framing change can also move these readings.",
        "While recording, mark a section for a pickup, a sound check or a focus check.",
        "Measure encoded video timestamps. A long interval can also reflect a variable recording rate.",
        "Sample the clip at regular intervals to locate the largest bright area and brightness change.",
        "Rank sampled frames by centre detail, overall texture and clipping. Save the strongest candidate if useful.",
        "Slide between your most recent original and corrected photo. You can also select another pair."
    )
    val presets=linkedMapOf("Natural" to listOf(15,12,24,18),"Night" to listOf(36,8,10,64),
        "Architecture" to listOf(13,28,48,10),"Soft light" to listOf(22,35,8,28),
        "Paper & plans" to listOf(9,36,44,9),"Low light portraits" to listOf(23,17,15,46))
    fun recipe(e:Engine20):ClarityPixels22.Recipe {
        fun strength(i:Int)=if(e.on(i))e.num("tone22"+i,presets.getValue("Natural")[i-89]).coerceIn(0,100) else 0
        return ClarityPixels22.Recipe(strength(89),strength(90),strength(91),strength(92))
    }
    fun home(e:Engine20) = with(e){
        val group=groups[stage]
        val total=group.count{on(it)}
        list.addView(label(IslandDesk.name(p)+"   /   "+Studio19.profiles[Studio19.profile(a,p)]+"    ·    "+total+" of 4 on","summary22",light,13))
        for(i in group) {
            val active=on(i)
            row().apply{
                part(cell(i.toString()+"    "+EngineIndex.name(i),"card"+i){
                    show(i)
                }.apply{gravity=Gravity.CENTER_VERTICAL;minHeight=dp(48);background=CameraLayout21.face(a)},4.5f)
                part(cell(if(active)"ON" else "OFF","tag"+i,if(active)mint else light){
                    change(i)
                }.apply{minHeight=dp(48);isSelected=active;background=CameraLayout21.face(a,active)})
            }
        }
        row().apply{
            part(cell("Reset stage","reset22",light){
                if(!working){
                    val editor=prefs.edit()
                    group.forEach{editor.remove(Studio19.key(a,p,"on"+it))}
                    editor.apply();show(-22)
                }
            })
            val j=(stage+1)%5
            part(cell(EngineIndex.stages[j]+"    ›","next22",colour){if(!working){stage=j;show(-22)}})
        }
        note("Reset stage restores inherited switches. Your slider values stay saved.")
        action("Camera Engine   /   41–80","old22"){show(0)}
    }
}

/** Holds no bitmap when closed. The source is the Island's existing downscaled preview pass. */
internal class ClarityScope22(private val e:Engine20) {
    private var picture:ImageView?=null
    private var reading:TextView?=null
    private var last:ClarityPixels22.Stats?=null
    private var captured=0L
    private var active=0
    private var busy=false
    private var next=0L
    private var frozen=false
    fun wants()=active!=0 && !frozen && !busy && !e.working && SystemClock.elapsedRealtime()>=next
    fun clear(){active=0;picture=null;reading=null;last=null;frozen=false;captured=0;next=0}
    fun reading22()=last?.takeIf{frozen || SystemClock.elapsedRealtime()-captured<3000}
    private fun update(s:ClarityPixels22.Stats) {
        val ref=e.read("anchor22").split(",").mapNotNull{it.toIntOrNull()}
        val m=if(ref.size!=5)"Save a reference to see the difference." else when(active){
            93->"Reference "+ref[0]+"   •   Now "+s.y+"   •   Δ "+(s.y-ref[0])
            94->"Centre "+s.detail+" / 100   •   "+(if(ref[1]<5)"Use a textured reference" else if(s.detail<ref[1]*.75)"Detail down" else "Reference "+ref[1])
            else->{
                val sum=s.rgb.sum();val base=ref.drop(2).sum()
                if(min(sum,base)<36)"Too dark for colour comparison"
                else "RGB Δ in points    "+(0..2).joinToString("   "){fmt20(100.0*s.rgb[it]/sum-100.0*ref[it+2]/base)}
            }
        }
        val value=when(active){
            85->fmt20(s.hi)+"% bright   •   Mean "+s.y+" / 255"
            86->fmt20(s.lo)+"% dark   •   Mean "+s.y+" / 255"
            87->listOf("R","G","B").mapIndexed{i,name->name+" "+fmt20(s.tops[i])+"%"}.joinToString("    ")
            88->"Centre "+s.detail+"   •   Range "+s.zones.minOrNull()+" – "+s.zones.maxOrNull()
            in 89..92->"Original     /     Correction preview"
            else->m
        }
        reading?.text=if(frozen)"Held  ·  "+value else value
    }
    fun mount(tool:Int)=with(e){
        active=tool
        val pair=row()
        val image=ImageView(a).apply{tag="scope22";setBackgroundColor(0xff050f1a.toInt());scaleType=ImageView.ScaleType.FIT_CENTER}
        picture=image
        pair.addView(image,LinearLayout.LayoutParams(0,dp(132),1.25f))
        val col=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        pair.part(col,1f)
        reading=label("Waiting for preview","meter22",mint,13).also{col.addView(it)}
        val hold=cell("Hold","hold22",light){}
        hold.setOnClickListener{
            last?.let{s->frozen=!frozen;hold.text=if(frozen)"Resume" else "Hold";update(s)}
        }
        col.addView(hold,-1,-2)
        if(tool in 93..95){
            action("Save reference for 93–95","anchor22"){
                val sample=last
                if(sample!=null && (frozen || SystemClock.elapsedRealtime()-captured<3000)){
                    put("anchor22",sample.signature());update(sample);tell("Reference saved for this profile")
                }else tell("Wait for a fresh preview")
            }
            action("Clear reference","clearAnchor22"){put("anchor22","");last?.let{update(it)};tell("Reference cleared")}
        }
    }
    // Called on the main thread before the Island hands its sample to face detection.
    fun accept(frame:Bitmap,transform:Matrix){
        if(!wants())return
        val tool=active;val epoch=e.screen
        val white=if(tool==87)e.num("rgb22",248) else e.num("white22",245)
        val black=e.num("black22",12)
        val recipe=Clarity22.recipe(e)
        val rect=RectF(0f,0f,frame.width.toFloat(),frame.height.toFloat())
        val m=Matrix(transform);m.mapRect(rect)
        val scale=360f/max(rect.width(),rect.height()).coerceAtLeast(1f)
        m.postTranslate(-rect.left,-rect.top);m.postScale(scale,scale)
        val copy=Bitmap.createBitmap((rect.width()*scale).roundToInt().coerceIn(10,360),
            (rect.height()*scale).roundToInt().coerceIn(10,360),Bitmap.Config.ARGB_8888)
        Canvas(copy).drawBitmap(frame,m,Paint(Paint.FILTER_BITMAP_FLAG))
        busy=true;next=SystemClock.elapsedRealtime()+if(e.feed.recording)950L else 450L
        Studio19.io.execute{
            val sample=runCatching{
                val s=ClarityPixels22.stats(copy,white,black)
                s to ClarityPixels22.overlay(copy,tool,s,white,black,recipe)
            }.getOrNull()
            copy.recycle()
            e.a.runOnUiThread{
                busy=false
                if(sample!=null){
                    if(epoch!=e.screen || tool!=active || frozen || e.a.isDestroyed || !e.visible)sample.second.recycle()
                    else{
                        captured=SystemClock.elapsedRealtime();last=sample.first
                        picture?.setImageBitmap(sample.second);update(sample.first)
                    }
                }
            }
        }
    }
}

internal fun Engine20.tools22(){
    val tool=n
    val limits=on(84)
    fun minRate()=if(limits)num("rate22",30) else 30
    fun maxBright()=if(limits)num("limit22",5) else 5
    if(tool in 85..95)scope22.mount(tool)
    when(tool){
        81->{
            slider("plan22","Planned video bitrate",35,1,250," Mbps")
            slider("reserve22","Keep free",2,0,32," GB")
            action("Check available minutes","minutes22"){
                val free=SignalLights.read(a).free
                if(free==null)tell("Storage unavailable") else{
                    val mbps=feed.mbps()?.takeIf{feed.recording && it>0}
                    val rate=mbps ?: (num("plan22",35)+.25)
                    val minutes=(max(0L,free-num("reserve22",2)*1000000000L)*8.0/(60e6*rate)).toLong()
                    tell("About "+minutes+" min   •   "+fmt20(free/1e9)+" GB free\n"+fmt20(rate)+" Mbps "+if(mbps==null)"planned incl. audio allowance" else "measured this take")
                }
            }
        }
        82->{
            sources();option("size22","Vertical export",listOf("1080 × 1920","720 × 1280","2160 × 3840"))
            action("Check clip A","crop22"){idle{job{
                val clip=ClarityExport.info(a,file())
                val unit=min(clip.w/9,clip.h/16)
                val width=9*unit;val height=16*unit
                val target=read("size22","1080 × 1920").substringBefore(" ").toInt()
                "Source "+clip.w+" × "+clip.h+"   →   "+width+" × "+height+"\n"+
                    (if(width>=target)"Fits without enlargement" else "Requires "+fmt20(target.toDouble()/width.coerceAtLeast(1))+"× enlargement")
            }}}
        }
        83->{
            for((name,values)in Clarity22.presets){
                action(name+"    /    "+values.joinToString("  ·  "),"preset22"+name){
                    values.forEachIndexed{i,v->put("tone22"+(89+i),v.toString())}
                    tell(name+" saved. Open Shoot to preview.")
                }
            }
            note("In order   •   Shadows, highlights, edges, smoothing")
            action("View correction controls","open22"){stage=2;show(-22)}
        }
        84->{
            slider("rate22","Expected frame rate",30,12,120," fps")
            slider("limit22","Bright area warning",5,1,50)
            note("When off, the timing and exposure checks use 30 fps and 5%. These limits never change your recording settings.")
        }
        85->slider("white22","Highlight threshold",245,180,255," / 255")
        86->slider("black22","Shadow threshold",12,0,70," / 255")
        87->slider("rgb22","Channel threshold",248,200,255," / 255")
        88->action("Check centre against corners","corners22"){
            val s=scope22.reading22()
            if(s==null)tell("Wait for a preview reading")
            else tell("Centre "+s.detail+"  •  Mean corner score "+listOf(0,2,6,8).map{s.zones[it]}.average().roundToInt())
        }
        in 89..92->{
            slider("tone22"+tool,"Strength",Clarity22.presets.getValue("Natural")[tool-89],0,100)
            note("Turn the dial or release the slider. The split previews a photo copy with all enabled corrections.")
            val tabs=row()
            for((i,label) in listOf("Lift","Roll","Edge","Clean").withIndex()){
                val id=89+i
                tabs.part(cell(label,"toneTab"+id,if(tool==id)mint else light){show(id)})
            }
            sources(true)
            action("Save corrected JPEG copy","photo22"){idle{
                val recipe=Clarity22.recipe(this)
                job{ClarityPixels22.photo(this,file(true),recipe)}
            }}
            note("SDR JPEG, up to 4608 px on the long edge. Large inputs are sampled. Original and HDR data stay in the source.")
            result(true)
            sources()
            action("Render SDR video copy","video22"){idle{
                val graph=Clarity22.recipe(this).videoGraph()
                if(graph.isBlank())tell("Raise an active slider first")
                else job{EngineMedia.render(this,file(),graph,"Clarity22")}
            }}
            note("Video uses separate SDR filters and re-encodes the clip. Use short standard-range clips. For HDR, keep the original.")
            result()
        }
        96->{
            for(kind in listOf("Pickup","Sound","Focus")){
                action("Mark  /  "+kind,"mark22"+kind){
                    val ms=feed.mark()
                    if(ms==null)tell(if(feed.recording)"Wait before marking again" else "Start recording first")
                    else{
                        val now=StudioLive19.time(ms)+"   "+kind
                        val prev=if(read("take22")==take22)read("marks22") else ""
                        val lines=(listOf(now)+prev.lines().filter{it.isNotBlank()}).take(16).joinToString("\n")
                        put("marks22",lines);put("take22",take22)
                        StudioLive19.add(a,p,ms,kind);tell(lines)
                    }
                }
            }
            action("Show recent markers","listMarks22"){tell(read("marks22").ifBlank{"No markers yet"})}
            action("Clear this marker list","clearMarks22"){put("marks22","");tell("List cleared")}
        }
        97->{
            sources()
            note("Target "+minRate()+" fps   •   Flags intervals above 1.5 frame periods. This measures file timing, not sensor FPS.")
            action("Measure clip A","cadence22"){idle{job{ClarityPixels22.cadence(EngineMedia.times(a,file()),minRate())}}}
        }
        98,99->{
            sources();option("count22","Samples",listOf("12","6","24"))
            action(if(tool==98)"Scan exposure" else "Rank frames","scan22"){idle{job{
                val u=file();val samples=ClarityPixels22.scan(this,u,num("count22",12))
                if(tool==98){
                    val high=samples.maxByOrNull{it.image.hi}!!
                    val largest=samples.zipWithNext().maxByOrNull{abs(it.second.image.y-it.first.image.y)}!!
                    val limit=maxBright()
                    "Over "+limit+"% bright   •   "+samples.count{it.image.hi>limit}+" of "+samples.size+
                        "\nPeak "+fmt20(high.image.hi)+"% at "+StudioLive19.time(high.ms)+
                        "\nBiggest luma change "+(largest.second.image.y-largest.first.image.y)+" at "+StudioLive19.time(largest.second.ms)+
                        "\n"+samples.joinToString("   "){StudioLive19.time(it.ms)+"  "+it.image.y}
                }else{
                    val best=samples.sortedByDescending{it.score}.take(3)
                    put("pick22",u.toString());put("timePick22",best.first().ms.toString())
                    "Top candidates   /   approximate times\n"+best.joinToString("\n"){StudioLive19.time(it.ms)+"   •   centre "+it.image.detail+"   •   "+fmt20(it.image.hi)+"% bright"}
                }
            }}}
            if(tool==99){
                action("Save top candidate as JPEG","grab22"){idle{job{
                    val u=file();val t=read("timePick22").toLongOrNull()
                    require(t!=null && read("pick22")==u.toString()){"Rank this clip first"}
                    val b=EngineMedia.frame(a,u,t,4096)
                    try{
                        val saved=StudioMedia19.savePhoto(a,b)
                        put("imageOut",saved.toString())
                        "Saved "+b.width+" × "+b.height+" near "+StudioLive19.time(t)
                    }finally{b.recycle()}
                }}}
                result(true)
            }
        }
        100->{
            action("Compare last correction","pair22"){idle{
                val original=read("pair22source");val copy=read("pair22copy")
                if(original.isBlank() || copy.isBlank())tell("Save a corrected photo using Shoot 89–92 first.")
                else compare20(true,Uri.parse(original) to Uri.parse(copy))
            }}
            sources(true,2)
            slider("cx","Horizontal centre",50,0,100)
            slider("cy","Vertical centre",50,0,100)
            action("Compare selected photos","compare22"){idle{compare20(true)}}
        }
    }
    note(Clarity22.hints[tool-81])
}
