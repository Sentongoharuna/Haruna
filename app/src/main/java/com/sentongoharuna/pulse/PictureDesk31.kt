package com.sentongoharuna.pulse

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.media3.common.util.UnstableApi
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** One owner for all five video screens. Reuses their actual sensor, video plan and exporter. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class PictureDesk31(private val engine:Engine20){
    private val a=engine.a
    private val p=engine.p
    private val e=a.exposureEngine()
    private val res get()=RecordingResolution.owner23(a)
    private val skin=InterfaceSkin.active(a).forCamera()
    private val ink=CameraPreviewStyle.accent(a)
    private val prefs=Detail28.prefs(a,p)
    private val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
    private val root=col()
    private val nav=LinearLayout(a)
    private val scroll=ScrollView(a)
    private val body=col()
    private var left=body
    private var right=body
    private var page=0
    private var seq=0
    private var x=Picture31.read(a,p)
    private val initial=x
    private val initialMovie=MoviePlan.read(a,p)
    private var job:ClarityExport.Task?=null
    private var note=""
    private var rebound=false
    private var rebind44=false
    private val worker=Executors.newSingleThreadExecutor()
    private fun dp(v:Int)=a.px15(v)
    private fun col()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun row(parent:LinearLayout)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;parent.addView(it,-1,-2)}
    private fun text(s:String,n:Int=13,c:Int=skin.ink,b:Boolean=false)=TextView(a).apply{
        text=s;setTextColor(c);textSize=n*skin.size/100f;typeface=skin.font(b)
        gravity=Gravity.CENTER_VERTICAL;setPadding(dp(6),dp(5),dp(6),dp(5))
    }
    private fun cell(r:LinearLayout,v:View,w:Float=1f,h:Int=-2){
        r.addView(v,LinearLayout.LayoutParams(0,h,w).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    private fun card(title:String,second:Boolean=false):LinearLayout{
        val box=col()
        box.background=a.plate15(skin.panel,skin.border,skin.corners)
        box.setPadding(dp(6),dp(6),dp(6),dp(8))
        box.addView(text(title,15,ink,true))
        (if(second)right else left).addView(box,LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(3),dp(4),dp(3),dp(4))})
        return box
    }
    private fun key(r:LinearLayout,id:String,s:String,selected:Boolean=false,ok:Boolean=true,fn:()->Unit){
        val v=text(s,if(r===nav)11 else 13,if(selected)ink else skin.ink,selected).apply{
            if(r===nav)setPadding(0,dp(3),0,dp(3))
            tag="p31_"+id;gravity=Gravity.CENTER;minHeight=dp(48)
            background=if(skin.instrument30!=null)CameraLayout21.face(a,selected,skin.corners,skin)
                else a.plate15(if(selected)(ink and 0xffffff) or 0x23000000 else 0x101b3448,
                    if(selected)ink else skin.border,minOf(13,skin.corners))
            isSelected=selected;isEnabled=ok;alpha=if(ok)1f else .48f
            setOnClickListener{IslandAlerts.haptic(it);fn()}
        }
        cell(r,v)
    }
    private fun flag(b:LinearLayout,id:String,label:String,state:Boolean,change:(Boolean)->Unit){
        val r=row(b);cell(r,text(label),2.6f)
        key(r,id,if(state)"ON" else "OFF",state){change(!state)}
    }
    private fun save(next:Picture31,redraw:Boolean=true){x=next;x.save(a,p);if(redraw)draw(false)}
    private fun toast(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private var section41=Studio41.titles.lastIndex
    private fun control41(id:Int,block:LinearLayout,name:String,value:Int){
        val label=text(name+"   "+value,14,ink,true)
        block.addView(label)
        val dial=PictureDial23(a,name,100,value,ink,{it.toString()},false,
            {i->label.text=name+"   "+i},{i->prefs.edit().putInt("adjust$id",i).apply();if(id==66)rebind44=true;true})
        dial.tag="dial41_$id";block.addView(dial,-1,dp(106))
    }
    private fun switches41(){
        val head=card("Camera "+(section41+41)+"   /   "+p.name)
        for(line in Studio41.titles.indices.chunked(3)){
            val strip=row(head)
            for(i in line)key(strip,"section"+i,Studio41.titles[i],section41==i){section41=i;draw()}
        }
        val names=Studio41.labels[section41]
        val intro=when(section41){
            0->"Tap the subject in Scopes. Tracking follows the point in an adaptive SDR copy. Original files stay unchanged."
            1->"Detail changes apply to SDR copies. Use Scopes to measure edge strength. A high reading can also reflect noise. Temporal processing needs an additional frame buffer."
            2->"Use Pick subject from the Island. The motion options correct the SDR copy with a small crop. Use one ride mode. Start a new recording to collect sensor readings."
            3->"Capture controls depend on the selected lens. Gain and wind filtering affect the SDR copy only. Record a test and check its file report."
            5->"101–106 control capture. 107–110 check the original. 111–119 grade the SDR copy only. Manual ISO, shutter and colour take priority."
            4->"Live advice uses preview samples. Interview graphics require consent. Configure tools, GPS and launch options on Main."
            else->""
        }
        head.addView(text(intro,13))
        for(group in 0..3){
            val groupTitle=if(section41==5)listOf("Capture","File checks","Light","Colour and motion")[group] else Studio41.titles[section41]
            val box=card(groupTitle+"   /   "+(group*5+1+20*section41)+"–"+(group*5+5+20*section41),group>=2)
            for(i in group*5 until group*5+5){
                val id=section41*20+i+1
                val active=Studio41.on(a,p,id)
                flag(box,"switch$id",names[i],active){v->
                    prefs.edit().putBoolean("switch$id",v).apply()
                    if(id in listOf(53,66,67,78,102,103,104,105,106))rebind44=true
                    if(id in 50..52 && v){
                        val other=prefs.edit()
                        (50..52).filter{it!=id}.forEach{other.putBoolean("switch$it",false)}
                        other.apply()
                    }
                    if(id==43 && v)IslandOptions(WorkflowSetup.prefs(a),p).choose("follow",true)
                    if(id==14 && !v)prefs.edit().remove("manual41").apply()
                    draw(false)
                }
                if(!active)continue
                when(id){
                    101->{
                        val best=if(engine.mode()==ShootMode.VIDEO)listOf(androidx.camera.video.Quality.UHD,androidx.camera.video.Quality.FHD).firstOrNull{res?.possible31(true,30,it)==true} else null
                        val name=when(best){
                            androidx.camera.video.Quality.UHD->"Request 4K HLG10  ·  30"
                            androidx.camera.video.Quality.FHD->"Request Full HD HLG10  ·  30"
                            else->if(engine.mode()==ShootMode.VIDEO)"HLG30 unavailable on this lens" else "Switch to Video for HLG30"
                        }
                        key(row(box),"best46",name,ok=best!=null){
                            if(best!=null && res?.apply31(true,30,best)==true){rebound=true;dialog.dismiss()}
                            else toast("Profile unavailable. Check Capture.")
                        }
                        box.addView(text("Requests HEVC. Check the original in Review after recording.",12))
                    }
                    102->box.addView(text("Prefer a supported fixed 30 when requested. Explicit 24 and 60 remain available.",12))
                    103->box.addView(text("Use a fixed sensor range when the lens advertises Full HD 30.",12))
                    104->box.addView(text("Requests 50 Hz anti-banding during automatic metering on supported lenses.",12))
                    105->box.addView(text("At record start, use measured motion and available ISO headroom.",12))
                    106->box.addView(text("Save up to 18% of the High SDR budget. Custom bitrate and HDR stay unchanged.",12))
                    107->box.addView(text("Warn after two slow camera readings. Check file timing in Review.",12))
                    108->key(row(box),"timing46","Open last recording report"){page=3;draw()}
                    109->box.addView(text(prefs.getString("hdr41",null) ?: "Compare the original file tags and video headers after recording.",12,ink))
                    110->box.addView(text(VideoReport.recent(a,p) ?: "Record a clip to check the codec and colour tags.",12))
                    111,112,113,117,118->control41(id,box,"Strength",Studio41.value(a,p,id,50))
                    115,116->box.addView(text("Uses low-saturation samples in adaptive mode. Fixed white balance bypasses correction.",12))
                    119->box.addView(text("Reject moving pixels in the stable-frame blend when Detail 32 is on.",12))
                    120->key(row(box),"scope46","Show split in Scopes"){prefs.edit().putBoolean("scope31split",true).apply();page=1;draw()}
                    61->{
                        val remembered=Studio41.fold44(a,p)
                        box.addView(text(android.os.Build.MODEL+" · "+Studio41.panel44(a).substringAfterLast('.')+" · "+(remembered ?: "No format saved"),12))
                        key(row(box),"restore44","Recall format for this screen",ok=remembered!=null){
                            val fields=remembered.orEmpty().split("/")
                            if(fields.size==3 && res?.apply31(fields[1]=="HLG",fields[2].toIntOrNull() ?: 0,
                                if(fields[0]=="4K")androidx.camera.video.Quality.UHD else androidx.camera.video.Quality.FHD)==true){
                                rebound=true;dialog.dismiss()
                            }else toast("Choose a supported combination in Capture")
                        }
                    }
                    62,63,64->{
                        val quality=if(id==64)androidx.camera.video.Quality.FHD else androidx.camera.video.Quality.UHD
                        val fps=if(id==62)30 else 60
                        val available=res?.possible31(true,fps,quality)==true
                        key(row(box),"check$id",if(available)"Request HLG10 · "+fps else "Unavailable on current lens",ok=available && !engine.mode().still && !engine.mode().motion){
                            if(res?.apply31(true,fps,quality)==true){rebound=true;dialog.dismiss()}
                        }
                        box.addView(text(prefs.getString("check$id",null) ?: "Awaiting a recorded file",12))
                    }
                    66->control41(66,box,"Mbps above 20",Studio41.value(a,p,66,55))
                    67->box.addView(text("Uses the selected Video look to budget the next take. Heat and low space take priority.",12))
                    68->for(bank in listOf("A","B","C")){
                        val r=row(box);val k="personal44"+bank
                        key(r,"save"+bank,"Save "+bank){x.save(a,p);prefs.edit().putString(k,prefs.getString("profile31",null)).apply();draw(false)}
                        key(r,"load"+bank,"Recall "+bank,ok=prefs.contains(k)){
                            prefs.edit().putString("profile31",prefs.getString(k,null)).apply();x=Picture31.read(a,p);page=0;draw()
                        }
                    }
                    71,72->box.addView(text("Applies on supported lenses when opening this photo mode.",12))
                    73->{
                        val r=row(box)
                        for(hz in listOf(0,120,240))key(r,"slow$hz",if(hz==0)"Fastest" else "$hz fps",prefs.getInt("slow44",0)==hz){
                            prefs.edit().putInt("slow44",hz).apply();draw(false)}
                    }
                    74->{
                        val r=row(box)
                        for(sec in listOf(0,10,15,30))key(r,"lapse$sec",if(sec==0)"Free" else "$sec s",prefs.getInt("lapse44",0)==sec){
                            prefs.edit().putInt("lapse44",sec).apply();draw(false)}
                    }
                    75->{control41(75,box,"Gain · 0 to 100",Studio41.value(a,p,75,50))
                        box.addView(text("0 is −12 dB, 50 is unity, 100 is +12 dB. The original microphone track stays untouched.",12))}
                    76->{control41(76,box,"Hz above 65",Studio41.value(a,p,76,40))}
                    78->box.addView(text("Reserve at least 384 MB for finishing the recording.",12))
                    80->box.addView(text(prefs.getString("recent44",null) ?: "Last three file checks appear here.",12))
                    81,82,83,84->if(id==84)key(row(box),"live45","Open exposure and texture scopes"){page=1;draw()}
                    89->control41(89,box,"Detent spacing",Studio41.value(a,p,89,40))
                    90->box.addView(text("Applies on Interview when enabled in its camera bank. No emotions or truthfulness are inferred.",12))
                    92,93->{
                        val n=if(id==92)"Object cutoff · use Main" else "GPS tolerance in metres · use Main"
                        if(p==Cam19.MAIN)control41(id,box,n,Studio41.value(a,p,id,if(id==92)55 else 20))
                        else box.addView(text(n,12))
                    }
                    94->{
                        val clips=org.json.JSONArray(prefs.getString("takes45","[]"))
                        for(i in 0 until clips.length()){
                            val clip=clips.getJSONObject(i)
                            key(row(box),"take45"+i,clip.getString("label")){
                                val uri=Uri.parse(clip.getString("uri"))
                                runCatching{a.contentResolver.openFileDescriptor(uri,"r")?.use{true}}.getOrNull()?.let{
                                    ReviewSource.play(a,uri,"Recorded take")
                                } ?: toast("This recording is unavailable")
                            }
                        }
                        if(clips.length()>0)key(row(box),"clearIndex45","Clear index only"){prefs.edit().remove("takes45").apply();draw(false)}
                        else box.addView(text("Your next 12 videos on this camera appear here.",12))
                    }
                    95->key(row(box),"tools45","Open the twelve tool checks"){NumberedToolSetup.show(a){draw(false)}}
                    96->{
                        for(c in Cam19.entries){
                            val stored=Picture31.read(a,c)
                            val name=c.name+"   ·   "+stored.look.title
                            key(row(box),"from"+c.name,"Load "+name,ok=c!=p){
                                save(stored,false);toast("Loaded picture dials only. Recording format unchanged.");draw(false)}
                        }
                    }
                    99->{
                        val actions=row(box)
                        key(actions,"backup45","Save profiles"){engine.setup45.write()}
                        key(actions,"import45","Restore file"){dialog.dismiss();engine.setup45.read()}
                        box.addView(text("Five camera looks, Studio switches, dials and instrument style. No footage or permissions.",12))
                    }
                    100->{
                        box.addView(text(Setup45.history(a,p),13,ink))
                        key(row(box),"path45","Open Home to Review"){StudioPath.show(a,CameraSwitches(a,p)){draw(false)}}
                    }
                    43->key(row(box),"track43","Pick a moving subject"){
                        dialog.dismiss();engine.track20()
                    }
                    47->(a as? DevelopUgandaCameraActivity)?.let{owner->
                        box.addView(text(owner.v255FocusPullStatus(),12))
                        val actions=row(box)
                        for(ms in listOf(500,1200,2500))key(actions,"pull$ms","$ms ms",owner.v255FocusPullMs()==ms){
                            owner.v255SetFocusPullMs(ms.toString());draw(false)}
                        key(row(box),"arm43",if(owner.v255FocusPullEnabled())"Return to autofocus" else "Arm A / B focus"){
                            owner.v255ToggleFocusPull();draw(false)}
                        val directions=row(box)
                        for(d in listOf("A>B","B>A"))key(directions,"go$d",d,ok=owner.v255FocusPullEnabled()){
                            dialog.dismiss();owner.v255RunFocusPull(d)}
                    }
                    49->key(row(box),"action43","Fast Action   ·   up to 1/250 s",ok=e?.motionReady==true){
                        if(e?.setMotion(MotionExposure.ACTION)==true)draw(false) else toast("Keep current exposure")}
                    53->box.addView(text("Reopen the camera to apply hardware stabilisation. Verify OIS and EIS readings in Review."))
                    59->box.addView(text(Studio41.distance43(e?.dioptres42)))
                    60->key(row(box),"report43","Review recording"){page=3;draw()}
                    34->{
                        val cam=engine.camera()
                        val zoom=cam?.cameraInfo?.zoomState?.value
                        val best=zoom?.let{Studio41.native42(e?.fresh?.lens,it.zoomRatio)}
                        box.addView(text((a as? DevelopUgandaCameraActivity)?.zoomDetail() ?: "Use the main camera for lens diagnostics.",12))
                        if(zoom!=null && best!=null && best in zoom.minZoomRatio..zoom.maxZoomRatio){
                            key(row(box),"native42","Use closest ratio   %.2f×".format(java.util.Locale.US,best)){
                                cam?.cameraControl?.setZoomRatio(best)
                                toast("Zoom requested. The phone chooses the active lens.")
                            }
                        }
                    }
                    36->{control41(360,box,"Near the selected point",Studio41.value(a,p,360,50))
                         control41(361,box,"Away from the point",Studio41.value(a,p,361,50))}
                    40->key(row(box),"meter42","Open live Scopes"){page=1;draw()}
                    1->key(row(box),"resetFocus41","Return point to centre"){
                        prefs.edit().remove("pointX").remove("pointY").apply();draw(false)
                    }
                    12->control41(12,box,"Warm tone lift",Studio41.value(a,p,12,55))
                    14->box.addView(text("Remembers the next manual setting for this lens and mode. Auto clears it.",12))
                    15->box.addView(text(Studio41.lenses(),12,ink))
                    16->box.addView(text(prefs.getString("hdr41",null) ?: "Record a clip to inspect its colour tags.",12,ink))
                    18->box.addView(text(prefs.getString("bound41",null) ?: "Waiting for camera",12))
                }
            }
        }
        val tail=card("Saved on this camera",true)
        key(row(tail),"resetStage","Restore "+Studio41.titles[section41]+" defaults"){
            val edit=prefs.edit()
            for(i in (section41*20+1)..(section41*20+20))edit.remove("switch$i").remove("adjust$i")
            if(section41==5)rebind44=true
            if(section41==1)edit.remove("adjust360").remove("adjust361")
            if(section41==3)edit.remove("slow44").remove("lapse44")
            if(section41==0)edit.remove("manual41").remove("pointX").remove("pointY")
            edit.apply();draw()
        }
    }
    private fun looks(){
        val b=card("01    /    "+IslandDesk.name(p)+"   ·   Video")
        flag(b,"on","Picture ${Studio41.stage} processing",x.on){save(x.copy(on=it))}
        val paired=MoviePlan.read(a,p).let{!it.on || !it.clean}
        val delivery=when{
            !Studio41.grade44(a,p,engine.mode())->"Choose Video or enable this Pro mode in Studio."
            !paired || !Picture31.deliver(a,p)->"Manual copy only   ·   Export in Review"
            else->"Enhanced SDR delivery   ·   Original kept"
        }
        b.addView(text(if(x.on)delivery else "Using the previous camera recipe. Choose a look to enable Picture ${Studio41.stage}."))
        Look31.values().toList().chunked(2).forEach{pair->
            val r=row(b)
            pair.forEach{v->key(r,v.name,v.title,x.on && x.look==v){save(x.copy(on=true,look=v,values=v.settings,bypass=0))}}
        }
        flag(b,"adapt","Calibrate from this clip",x.adapt){save(x.copy(adapt=it))}
        if(x.adapt){
            flag(b,"follow40","Follow changing light",x.follow){save(x.copy(follow=it))}
            b.addView(text(if(x.follow)"Smooth changes in the copy only. Exposure locks on the original stay fixed." else "Keep one correction for the whole clip."))
        }
        flag(b,"skin","Protect warm skin tones",x.skin){save(x.copy(skin=it))}
        flag(b,"guard","Limit halos and noise",x.guard){save(x.copy(guard=it))}
        val c=card("02    /    Fine adjustments",true)
        val ref=skin.instrument30
        ref?.let{c.addView(text(it.title+"   •   "+it.detail,12,ink))}
        c.addView(text("Drag the dials. Tap a label to bypass that adjustment."))
        val order=when(ref){
            Instrument30.SIGNAL->listOf(3,4,5,2,0,1,6,7)
            Instrument30.RELAY->listOf(4,3,1,2,0,7,6,5)
            Instrument30.ORBIT->listOf(2,5,1,3,4,7,0,6)
            Instrument30.MATRIX->listOf(0,6,1,7,3,4,2,5)
            Instrument30.BRASS->listOf(0,1,3,4,2,5,6,7)
            Instrument30.VALVE->listOf(6,0,7,1,5,2,4,3)
            else->Picture31.controls.indices.toList()
        }
        order.chunked(2).forEach{set->
            val r=row(c);val t=row(c)
            set.forEach{i->
                val label=Picture31.controls[i]
                val value=text(x.values[i].toString(),15,ink,true).apply{gravity=Gravity.CENTER}
                val dial=PictureDial23(a,label,100,x.values[i],ink,{it.toString()},false,
                    {n->value.text=n.toString()},{v->save(x.set(i,v),false);true})
                dial.tag="p31_dial"+i;dial.requires953("Enable this look and select a supported adjustment.").isEnabled=x.has(i) && x.on
                val holder=col()
                holder.addView(dial,-1,dp(114));holder.addView(value,-1,-2)
                cell(r,holder)
                key(t,"stage"+i,label+if(x.has(i))"   ON" else "   OFF",x.has(i)){save(x.copy(bypass=x.bypass xor (1 shl i)))}
            }
        }
        val d=card("03    /    Camera memory")
        d.addView(text("Changes save to this camera. Copying a look leaves each lens and recording format alone."))
        key(row(d),"all","Copy look to all five cameras"){
            Cam19.values().forEach{target->x.copy(budget=Picture31.read(a,target).budget).save(a,target)}
            toast("Look saved on five cameras")
        }
        key(row(d),"reset","Restore DU Natural"){save(Picture31())}
    }
    private fun scope(){
        val b=card("01    /    Viewfinder")
        val monitor=ImageView(a).apply{tag="p31_frame";scaleType=ImageView.ScaleType.FIT_CENTER;setBackgroundColor(0xff070e17.toInt())}
        b.addView(monitor,-1,dp(if(a.resources.configuration.screenWidthDp>630)355 else 232))
        val status=text("Waiting for a live frame")
        b.addView(status)
        fun enabled(k:String)=prefs.getBoolean("scope31"+k,k=="zebra" || k=="split")
        val shade=enabled("shade");val zones=enabled("zones");val rgb=enabled("rgb");val split=enabled("split");val zebra=enabled("zebra");val peak=enabled("peak")
        b.addView(text("Tap a subject in the image to meter and hold. Manual sensor settings take priority.",12))
        flag(b,"spotFocus","Focus with metering",prefs.getBoolean("focus40",true)){
            prefs.edit().putBoolean("focus40",it).apply();draw(false)
        }
        monitor.setOnTouchListener{v,event->
            if(event.actionMasked==MotionEvent.ACTION_UP){
                val pt=floatArrayOf(event.x,event.y)
                val inv=android.graphics.Matrix()
                val d=monitor.drawable
                if(d!=null && monitor.imageMatrix.invert(inv)){
                    inv.mapPoints(pt)
                    val px=pt[0]/d.intrinsicWidth;val py=pt[1]/d.intrinsicHeight
                    if(px in 0f..1f && py in 0f..1f){
                        prefs.edit().putFloat("pointX",px).putFloat("pointY",py).apply()
                        val ok=e?.meterAt40(px,py,engine.preview,prefs.getBoolean("focus40",true))==true
                        if(ok)IslandAlerts.haptic(v)
                        toast(if(ok)"Metering selected area" else "Region unavailable or manual exposure active")
                    }
                }
            }
            true
        }
        val c=card("02    /    RGB histogram      ·      Luma waveform",true)
        val graph=ImageView(a).apply{tag="p31_trace";adjustViewBounds=true}
        c.addView(graph,-1,-2)
        c.addView(text("Scopes use the source image. Amber stripes mark highlights. Mint edges show focus contrast."))
        for((id,title) in listOf("zebra" to "Zebras   ·   95%","peak" to "Focus peaking","split" to "Before   /   Estimated look",
            "shade" to "Blue stripes   ·   ≤9%","rgb" to "Channel limits   ·   ≥98%","zones" to "Nine brightness readings")){
            flag(c,id,title,enabled(id)){prefs.edit().putBoolean("scope31"+id,it).apply();draw(false)}
        }
        c.addView(text(if(x.on)"Right side estimates "+x.look.title+". The saved clip uses the full GPU process. Guides stay off the recording." else "Picture ${Studio41.stage} is off. Both sides show the source."))
        val token=seq
        var previousEdge45:Int?=null
        fun sample(){
            if(token!=seq || !dialog.isShowing)return
            val bitmap=runCatching{engine.previewFrame()}.getOrNull()
            if(bitmap==null){status.text="Waiting for preview access";root.postDelayed({sample()},650L);return}
            val profile=x
            val lightPreview=Studio41.recipe(a,p,profile.plan(Detail28()))
            val autoWhite=e?.fixedWhite!=true && e?.mixed?.colourFixed!=true && (e?.mixed?.look?.warmth ?: 0)==0
            worker.execute{
                val output=runCatching{
                    val factor=minOf(1f,384f/maxOf(bitmap.width,bitmap.height))
                    val small=Bitmap.createScaledBitmap(bitmap,(bitmap.width*factor).roundToInt().coerceAtLeast(1),
                        (bitmap.height*factor).roundToInt().coerceAtLeast(1),true)
                    try{Scope31.render(small,profile,zebra,peak,split,autoWhite,shade,rgb,zones,lightPreview)}
                    finally{if(small!==bitmap)small.recycle()}
                }.getOrNull()
                bitmap.recycle()
                a.runOnUiThread{
                    if(token==seq && dialog.isShowing){
                        if(output!=null){
                            val current=output.edge45
                            val trend=previousEdge45?.let{when{
                                current-it>4->"rising"
                                it-current>4->"falling"
                                else->"steady"
                            }}
                            previousEdge45=current
                            status.text=output.caption+if(trend!=null && Studio41.on(a,p,84))" · Edges "+trend else ""
                            monitor.setImageBitmap(output.image);graph.setImageBitmap(output.graph)
                        }else status.text="Preview unavailable on this lens"
                        root.postDelayed({sample()},430L)
                    }
                }
            }
        }
        root.post{sample()}
    }
    private fun capture(){
        val b=card("01    /    Recording format")
        val r=res
        val video=!engine.mode().still && !engine.mode().motion
        val m=MoviePlan.read(a,p)
        b.addView(text(android.os.Build.MANUFACTURER+"   ·   "+android.os.Build.MODEL+"\n"+
            (engine.feed.dimensions ?: "Waiting for video")+"   ·   "+(r?.range23() ?: "Device profile")))
        b.addView(text(if(video)"Available 4K combinations for this lens. HEVC preferred. Verify the saved format in Review." else "Switch to standard Video to apply a 4K preset."))
        for(hdr in listOf(false,true)){
            val h=row(b)
            for(hz in listOf(30,60)){
                val name=if(hdr)"HLG10" else "SDR"
                key(h,name+hz,name+"  ·  "+hz,m.on && m.range==(if(hdr)2 else 1) && r?.fps==hz && r.wanted=="4K",
                    video && r?.possible31(hdr,hz)==true){
                    if(r?.apply31(hdr,hz)==true){rebound=true;dialog.dismiss()}else toast("Format unavailable")
                }
            }
        }
        b.addView(text("Full HD   /   30 fps   ·   Lower storage use",13,ink,true))
        val matched=row(b)
        for(hdr in listOf(false,true)){
            val q=androidx.camera.video.Quality.FHD
            key(matched,"match40"+hdr,if(hdr)"HLG10  ·  30" else "SDR  ·  30",
                r?.wanted=="1080p" && r.fps==30 && m.range==(if(hdr)2 else 1),video && r?.possible31(hdr,30,q)==true){
                if(r?.apply31(hdr,30,q)==true){rebound=true;dialog.dismiss()}else toast("Unavailable")
            }
        }
        if(video && Studio41.on(a,p,64)){
            val q=androidx.camera.video.Quality.FHD
            key(row(b),"fhd60","Full HD   ·   HLG10   ·   60 fps",ok=r?.possible31(true,60,q)==true){
                if(r?.apply31(true,60,q)==true){rebound=true;dialog.dismiss()}}
        }
        if(video){
            val codecs=row(b)
            MoviePlan.codecs.forEachIndexed{i,name->key(codecs,"codec40"+i,name,m.on && m.codec==i){
                m.copy(on=true,codec=i,range=if(i==1)1 else m.range,clean=m.on && m.clean).save(a,p)
                if(i==1)r?.selectHdr("SDR")
                draw(false)
            }}
        }
        if(video && x.on)flag(b,"budget","Reduce bitrate for heat or low space",x.budget){save(x.copy(budget=it))}
        b.addView(text("Applied when the master recorder connects with Picture ${Studio41.stage} enabled. FPS stays fixed where supported."))
        key(row(b),"format","Codec, bitrate and stabilisation   ›"){
            dialog.dismiss();VideoDesk.show(a,p){res?.restart31()}
        }
        key(row(b),"size","Other sizes and frame rates   ›",ok=r!=null){dialog.dismiss();r?.show()}
        val sensor=e ?: return
        val c=card("02    /    Exposure and white balance",true)
        val readings=text(sensor.readings())
        c.addView(readings)
        val token=seq
        readings.post(object:Runnable{
            override fun run(){if(seq!=token || !dialog.isShowing)return
                readings.text=sensor.readings();readings.postDelayed(this,600L)}
        })
        c.addView(text("Auto meters the preview. Record holds exposure and white balance where supported."))
        val exposure=row(c)
        key(exposure,"auto","Auto",!sensor.wantAe && !sensor.manual){sensor.choose(false);draw(false)}
        key(exposure,"lock","Meter & hold",sensor.wantAe && !sensor.manual,!sensor.manual && sensor.limits?.ae==true){
            sensor.choose(true,sensor.wantWb,true);draw(false)
        }
        key(row(c),"wb",if(sensor.wantWb)"White balance   ·   Hold" else "White balance   ·   Auto",sensor.wantWb,sensor.limits?.wb==true){
            sensor.whiteBalance(!sensor.wantWb);draw(false)
        }
        if(sensor.canSetEv && sensor.steadyAvailable){
            val range=sensor.limits?.ev
            val step=sensor.limits?.step ?: 0.0
            if(range!=null && step>0){
                c.addView(text("Exposure compensation   ·   EV"))
                val evRow=row(c)
                listOf(-.67,0.0,.67,1.33).map{range.clamp((it/step).roundToInt())}.distinct().forEach{index->
                    key(evRow,"EV"+index,java.lang.String.format(java.util.Locale.US,"%+.1f",index*step),sensor.ev==index){
                        if(sensor.setEv(index)){sensor.choose(true,sensor.wantWb,true);draw(false)}
                    }
                }
            }
        }
        if(sensor.canMeterPoint())key(row(c),"tap40","Meter the last tap   /   centre"){sensor.meterPoint()}
        key(row(c),"manual","Manual sensor controls   ›",sensor.manual){dialog.dismiss();ExposurePanel.show(a,sensor)}
        val d=card("03    /    Motion and focus",true)
        d.addView(text("Tap the viewfinder to focus. Continuous autofocus stays in charge until you hold focus or start tracking."))
        d.addView(text("Use Fast Action for moving subjects in daylight. Use Indoor for mixed lighting."))
        key(row(d),"motionReset","Restore automatic shutter choice",ok=sensor.motionReady){
            if(sensor.restoreMotion())draw(false)
        }
        MotionExposure.values().toList().chunked(2).forEach{pair->
            val h=row(d)
            pair.forEach{v->key(h,v.name,v.title,sensor.motion==v,sensor.motionReady && v.available(sensor.limits)){
                if(sensor.setMotion(v))draw(false)
            }}
        }
        key(row(d),"pin",if(sensor.pinned)"Release to autofocus" else "Hold focus",sensor.pinned,sensor.pinned || sensor.canPin){
            if(sensor.pinned)sensor.resumeFocus() else if(!sensor.holdFocus())toast("Wait for steady focus")
            draw(false)
        }
        val lens=sensor.mixed
        if(lens!=null && video){
            val group=card("04    /    Original recording")
            group.addView(text(lens.reason ?: "These controls affect the recorded master on this lens. The look in Review is applied separately."))
            if(lens.available){
                val look=lens.look
                val h=row(group)
                fun curve(name:String,id:String,low:Int,high:Int){
                    key(h,id,name,look.lift==low && look.shoulder==high,sensor.steadyAvailable){
                        if(sensor.setMixed(look.copy(lift=low,shoulder=high)))draw(false)
                    }
                }
                curve("Device","plain",0,0);curve("Interior","inside",3,2);curve("Sky","sky",1,4)
                if(!lens.colourFixed){
                    val tint=row(group)
                    for((n,s) in listOf(-2 to "Cool",0 to "Neutral",2 to "Warm")){
                        key(tint,"tint"+n,s,look.warmth==n,sensor.steadyAvailable){
                            if(sensor.setMixed(look.copy(warmth=n)))draw(false)
                        }
                    }
                }
            }
            sensor.detail?.let{detail->
                if(detail.canTuneEdge)flag(group,"sharpen","Sensor edge detail",detail.sharpening){
                    if(sensor.setDetail(edge=it))draw(false)
                }
                if(detail.canTuneTexture && !lens.look.clean)flag(group,"texture","Fine texture",detail.fine){
                    if(sensor.setDetail(texture=it))draw(false)
                }
                key(row(group),"detailReset","Restore sensor detail",ok=sensor.canEditDetail){
                    if(sensor.setDetail(reset=true))draw(false)
                }
            }
        }
        val stabilise=card("05    /    Stabilisation")
        val lensId=sensor.fresh?.lens
        val report=lensId?.let{CameraDeviceProbe.latest?.lens(it)}
        val stabilisers=row(stabilise)
        for((name,choices) in listOf("Device" to listOf(0),"Walk" to listOf(4,3),"Vehicle" to listOf(2,3))){
            val choice=choices.firstOrNull{VideoEngine.supports(report,it)}
            key(stabilisers,"steady40"+name,name,choice!=null && m.on && m.steady==choice,
                video && choice!=null && r!=null){
                m.copy(on=true,steady=requireNotNull(choice),clean=m.on && m.clean).save(a,p)
                draw(false)
            }
        }
        stabilise.addView(text("Walk favours coordinated or electronic stabilisation. Vehicle favours optical. Check the recorded result in Review.",12))
        if(a is DevelopUgandaCameraActivity && (p==Cam19.MAIN || p==Cam19.INTERVIEW)){
            val h=row(d)
            fun track(id:String,title:String,mode:String){
                key(h,id,title){toast(a.v255SetSubjectTrackingMode(mode));dialog.dismiss()}
            }
            track("face","Face","PRIMARY FACE")
            if(p==Cam19.MAIN)track("object","Tap object","TAP OBJECT")
            track("off","Tracking off","OFF")
        }
    }
    private fun review(){
        val b=card("01    /    Output policy")
        val m=MoviePlan.read(a,p)
        b.addView(text("Standard video keeps the original file. Interview burn-in follows its own switch."))
        b.addView(text("HDR preserves the native master. Use the manual SDR export for a graded version. Special recording modes keep their own delivery rules."))
        if(Studio41.grade44(a,p,engine.mode())){
            flag(b,"pair","Original + automatic delivery",!m.on || !m.clean){
                m.copy(on=true,clean=!it).save(a,p);draw(false)
            }
        }
        if(x.on)flag(b,"grade","Apply look to SDR delivery",Picture31.deliver(a,p)){v->
            prefs.edit().putBoolean("auto31",v).apply();draw(false)
        }
        val c=card("02    /    Last recording",true)
        val source=(prefs.getString("last31",null) ?: prefs.getString("source",null))?.let{Uri.parse(it)}
        val copy=prefs.getString("copy31",null)?.let{Uri.parse(it)}
        c.addView(text(if(source==null)"Record a video with this camera first." else "Create a separate SDR video without titles or camera graphics."))
        if(Studio41.on(a,p,16) || Studio41.on(a,p,109))prefs.getString("hdr41",null)?.let{c.addView(text(it,13,ink,true))}
        if(Studio41.on(a,p,20) && source!=null && copy!=null){
            val measure=text("Reading both files…",12,ink)
            c.addView(measure)
            worker.execute{
                val readings=runCatching{listOf(source,copy).map{u->
                    val summary=TakeCheck28.inspect(a,u)
                    HdrRecordingFile.inspect(a,u).substringBefore('\n')+" · "+summary.count+" frames"
                }}.getOrNull()
                a.runOnUiThread{if(readings!=null && measure.isAttachedToWindow)
                    measure.text="Original   "+readings[0]+"\nEnhanced   "+readings[1]}
            }
        }
        val latest=VideoReport.recent(a,p)
        if(latest!=null && VideoReport.lastUri(a,p)==source)c.addView(text("Saved file\n"+latest,13,ink))
        val status=text(note,13,ink)
        c.addView(status)
        if(job==null){
            key(row(c),"export","Save enhanced SDR copy",true,source!=null && x.on && x.plan(Detail28()).active){
                if(source!=null){
                    val plan=Studio41.recipe(a,p,x.plan(Detail28(),e?.fixedWhite!=true && e?.mixed?.colourFixed!=true && (e?.mixed?.look?.warmth ?: 0)==0))
                    val motion=if(plan.flags41.any{it in 50..52 || it==54 || it==55})Ride43.read(p,source.toString()) else emptyList()
                    val task=ClarityExport.Task(a,source,ClarityStyle(),detail=plan.copy(ride43=motion)){result->
                        job=null
                        note=result.fold({uri->
                            val current=prefs.getString("last31",null) ?: prefs.getString("source",null)
                            if(current==source.toString()){
                                prefs.edit().putString("copy31",uri.toString()).apply()
                                "Enhanced video saved"
                            }else "Saved to Movies. A different take is now selected."
                        },
                            {failure->failure.message ?: "Export failed. Original kept."})
                        if(dialog.isShowing)draw(false)
                    }
                    job=task;note="Preparing export";draw(false);task.start()
                }
            }
            val h=row(c)
            key(h,"source","Play original",ok=source!=null){source?.let{ReviewSource.play(a,it,"Original")}}
            key(h,"copy","Play copy",ok=copy!=null){copy?.let{ReviewSource.play(a,it,"Enhanced SDR")}}
            key(row(c),"playback40","A / B playback   ·   keep position",copy!=null,source!=null && copy!=null){
                if(source!=null && copy!=null)TakePlayback40(a,source,copy).show()
            }
            if(source!=null && copy!=null)c.addView(text("Switch at the same timestamp to check a moving subject. Use the divider below for still frames.",12))
            if(source!=null && copy!=null && !engine.on(74))c.addView(text("Enable Engine 74 to use the comparison divider.",12))
            key(row(c),"compare40","Compare   /   drag divider at 1∶1",copy!=null,source!=null && copy!=null){
                if(source!=null && copy!=null){
                    dialog.dismiss()
                    engine.show(74)
                    if(engine.on(74))engine.compare20(false,source to copy)
                }
            }
            key(row(c),"report","Check recorded file   ›"){dialog.dismiss();VideoReport.show(a,p)}
        }else{
            val token=seq
            status.post(object:Runnable{override fun run(){
                val task=job ?:return
                if(token!=seq)return
                status.text=if(task.publishing)"Saving…" else task.progress()?.let{"Rendering   "+it+"%"} ?: "Preparing export…"
                status.postDelayed(this,450L)
            }})
            key(row(c),"cancel","Cancel export"){job?.takeUnless{it.publishing}?.let{it.cancel();job=null;note="Cancelled";draw(false)}}
        }
    }
    private fun field(){
        val island=IslandOptions(WorkflowSetup.prefs(a),p)
        val b=card("01    /    Shoot readiness")
        val plan=ProductionRunSheet.estimate(a,p)
        val f=engine.feed
        val m=MoviePlan.read(a,p)
        val copies=if(m.on && m.clean)1 else 2
        val rate=if(f.targetBits>0)(f.targetBits/1000000).coerceAtLeast(1) else plan.manualRate.takeIf{it>0} ?: plan.target
        val minutes=ProductionRunSheet.minutes(plan.bytes,plan.reserve,rate,copies)
        b.addView(text((f.dimensions ?: "Request pending")+"    "+f.format40+"\n"+
            (minutes?.let{"≈ $it min   /   $copies file(s)   /   "+plan.reserve+" GB reserve"} ?: plan.reading),14,ink))
        val hint=text("Waiting for a live sample")
        b.addView(hint)
        val token=seq
        fun update(){
            if(token!=seq || !dialog.isShowing)return
            val frame=runCatching{engine.previewFrame()}.getOrNull()
            if(frame==null){hint.text="No preview yet. Check camera access.";return}
            worker.execute{
                val advice=try{
                    val ratio=minOf(1f,360f/maxOf(frame.width,frame.height))
                    val small=Bitmap.createScaledBitmap(frame,(frame.width*ratio).roundToInt().coerceAtLeast(1),
                        (frame.height*ratio).roundToInt().coerceAtLeast(1),true)
                    val scene=try{Scene31.scan(small)}finally{if(small!==frame)small.recycle()}
                    scene.label+"   ·   Centre "+(100*scene.centre).roundToInt()+"%\n"+scene.advice40()
                }finally{frame.recycle()}
                a.runOnUiThread{if(token==seq && dialog.isShowing)hint.text=advice}
            }
        }
        val actions=row(b)
        key(actions,"sample40","Check light"){update()}
        key(actions,"budget40","Plan time"){ProductionRunSheet.show(a,p)}
        root.post{update()}
        val control=card("02    /    Island while filming")
        for((id,label) in listOf("ticker40" to "Cycle recording data","level40" to "Horizon guide",
            "guide40" to "Light warnings","wave40" to "Keep waveform visible","eco40" to "Reduce work when warm")){
            flag(control,id,label,island.on(id)){island.choose(id,it);draw(false)}
        }
        key(row(control),"pace40","Event haptics    /    "+listOf("Standard","Quiet","Double","Firm")[island.index("pattern40",4)]){
            island.advance("pattern40",4);draw(false)
        }
        key(row(control),"restore40","Restore Island defaults"){island.restore40();draw(false)}
        val contact=row(control)
        key(contact,"apps40","Choose apps"){a.startActivity(IslandAlerts.activity(a,1))}
        key(contact,"alerts40","Read alerts"){a.startActivity(IslandAlerts.activity(a,0))}
        val tools=card("03    /    Field work",true)
        fun routes(box:LinearLayout,ids:List<Pair<Int,String>>){
            ids.chunked(2).forEach{chunk->
                val line=row(box)
                for((num,name) in chunk)key(line,"route40"+num,name){
                    dialog.dismiss()
                    engine.show(num)
                }
            }
        }
        routes(tools,listOf(47 to "Zoom test",48 to "Match lenses",60 to "Temporal noise",
            62 to "Focus delay",65 to "Detail priority",66 to "Protect take",68 to "Focus watch",69 to "Magnify",
            70 to "Remote director",72 to "Repeat viewpoint",79 to "Site changes",97 to "Frame timing"))
        key(row(tools),"all40","Open all 12 tools"){StudioToolActions.directory(a)}
        key(row(tools),"shots40","Home to Review   /   Shot desk"){ShotDesk(a,CameraSwitches(a,p)){}.show()}
        val modes=card("04    /    Camera modes",true)
        val current=engine.mode()
        ModeManager.modes(a,p,null,current).chunked(2).forEach{chunk->
            val line=row(modes)
            for(mode in chunk)key(line,"mode40"+mode.name,mode.title,mode==current){
                dialog.dismiss()
                if(mode!=current)a.startActivity(ModeManager.intent(a,p,mode))
            }
        }
    }
    private fun draw(top:Boolean=true){
        if(page==3)Setup45.record(a,p,4)
        val y=if(top)0 else scroll.scrollY
        seq++;nav.removeAllViews();body.removeAllViews()
        dialog.setCancelable(job==null)
        listOf("Looks","Scopes","Capture","Review","Field").forEachIndexed{i,s->
            key(nav,"tab"+i,s,page==i,job==null){page=i;draw()}
        }
        if(a.resources.configuration.screenWidthDp>=640){
            val columns=row(body);columns.gravity=Gravity.TOP
            left=col();right=col();cell(columns,left);cell(columns,right)
        }else{left=body;right=body}
        when(page){0->looks();1->scope();2->capture();3->review();5->switches41();else->field()}
        scroll.post{scroll.scrollTo(0,y)}
    }
    fun show(focus56:Int=0){
        if(focus56 in 1..Studio41.labels.flatten().size){
            page=5;section41=(focus56-1)/20
        }
        root.setBackgroundColor(skin.page)
        val h=row(root);cell(h,text("Picture ${Studio41.stage}",18,skin.ink,true),2.6f)
        key(h,"studio","Studio",page==5){if(job==null){page=if(page==5)0 else 5;draw()}}
        key(h,"close","Done"){if(job==null)dialog.dismiss()else toast("Finish or cancel export first")}
        root.addView(nav,-1,-2);scroll.addView(body,-1,-2);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        LiveCoach.placeInHeader(a,dialog.window,h)
        dialog.setOnDismissListener{
            seq++;worker.shutdown();job?.cancel()
            if(!a.isDestroyed && !a.isFinishing && !rebound && (rebind44 || initial.budget!=x.budget || initial.on!=x.on || initialMovie!=MoviePlan.read(a,p)))res?.restart31()
        }
        dialog.show()
        dialog.window?.apply{setBackgroundDrawable(ColorDrawable(skin.page));setLayout(-1,-1)}
        root.setOnApplyWindowInsetsListener{v,i->v.setPadding(dp(8)+i.systemWindowInsetLeft,dp(9)+i.systemWindowInsetTop,
            dp(8)+i.systemWindowInsetRight,dp(8)+i.systemWindowInsetBottom);i}
        Setup45.record(a,p,1)
        var previousWide=a.resources.configuration.screenWidthDp>=640
        root.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->
            val wide=a.resources.configuration.screenWidthDp>=640
            if(wide!=previousWide && Studio41.on(a,p,97)){
                previousWide=wide
                root.post{if(dialog.isShowing && job==null)draw(false)}
            }
        }
        root.requestApplyInsets();draw()
        if(focus56>0)scroll.post{
            val control=body.findViewWithTag<View>("p31_switch$focus56")?:return@post
            val box=android.graphics.Rect()
            control.getDrawingRect(box)
            body.offsetDescendantRectToMyCoords(control,box)
            scroll.scrollTo(0,(box.top-scroll.height/3).coerceAtLeast(0))
            val name=Studio41.labels.flatten()[focus56-1]
            control.contentDescription=name+" · "+(control as? TextView)?.text
            control.announceForAccessibility(name)
        }
    }
}
