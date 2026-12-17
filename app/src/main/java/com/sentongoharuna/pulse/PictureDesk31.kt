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
        val v=text(s,if(r===nav)12 else 13,if(selected)ink else skin.ink,selected).apply{
            tag="p31_"+id;gravity=Gravity.CENTER;minHeight=dp(44)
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
    private fun looks(){
        val b=card("01    /    "+IslandDesk.name(p)+"   ·   Video")
        flag(b,"on","Picture 31 processing",x.on){save(x.copy(on=it))}
        val paired=MoviePlan.read(a,p).let{!it.on || !it.clean}
        val delivery=when{
            engine.mode()!=ShootMode.VIDEO->"Switch to standard Video to use these looks."
            !paired || !Picture31.deliver(a,p)->"Manual copy only   ·   Export in Review"
            else->"Enhanced SDR delivery   ·   Original kept"
        }
        b.addView(text(if(x.on)delivery else "Using the previous camera recipe. Choose a look to enable Picture 31."))
        Look31.values().toList().chunked(2).forEach{pair->
            val r=row(b)
            pair.forEach{v->key(r,v.name,v.title,x.on && x.look==v){save(x.copy(on=true,look=v,values=v.settings,bypass=0))}}
        }
        flag(b,"adapt","Adapt once per clip",x.adapt){save(x.copy(adapt=it))}
        flag(b,"skin","Protect warm skin tones",x.skin){save(x.copy(skin=it))}
        flag(b,"guard","Limit halos and noise",x.guard){save(x.copy(guard=it))}
        val c=card("02    /    Fine adjustments",true)
        c.addView(text("Drag the dials. Tap a label to bypass that adjustment."))
        Picture31.controls.indices.chunked(2).forEach{set->
            val r=row(c);val t=row(c)
            set.forEach{i->
                val label=Picture31.controls[i]
                val value=text(x.values[i].toString(),15,ink,true).apply{gravity=Gravity.CENTER}
                val dial=PictureDial23(a,label,100,x.values[i],ink,{it.toString()},false,
                    {n->value.text=n.toString()},{v->save(x.set(i,v),false);true})
                dial.tag="p31_dial"+i;dial.isEnabled=x.has(i) && x.on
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
        fun enabled(k:String)=prefs.getBoolean("scope31"+k,k!="peak")
        val split=enabled("split");val zebra=enabled("zebra");val peak=enabled("peak")
        val c=card("02    /    RGB histogram      ·      Luma waveform",true)
        val graph=ImageView(a).apply{tag="p31_trace";adjustViewBounds=true}
        c.addView(graph,-1,-2)
        c.addView(text("Scopes use the source image. Amber stripes mark highlights. Mint edges show focus contrast."))
        for((id,title) in listOf("zebra" to "Zebras   ·   95%","peak" to "Focus peaking","split" to "Before   /   Estimated look")){
            flag(c,id,title,enabled(id)){prefs.edit().putBoolean("scope31"+id,it).apply();draw(false)}
        }
        c.addView(text(if(x.on)"Right side estimates "+x.look.title+". The saved clip uses the full GPU process. Guides stay off the recording." else "Picture 31 is off. Both sides show the source."))
        val token=seq
        fun sample(){
            if(token!=seq || !dialog.isShowing)return
            val bitmap=runCatching{engine.previewFrame()}.getOrNull()
            if(bitmap==null){status.text="Waiting for preview access";root.postDelayed({sample()},650L);return}
            val profile=x
            val autoWhite=e?.fixedWhite!=true && e?.mixed?.colourFixed!=true && (e?.mixed?.look?.warmth ?: 0)==0
            worker.execute{
                val output=runCatching{
                    val factor=minOf(1f,384f/maxOf(bitmap.width,bitmap.height))
                    val small=Bitmap.createScaledBitmap(bitmap,(bitmap.width*factor).roundToInt().coerceAtLeast(1),
                        (bitmap.height*factor).roundToInt().coerceAtLeast(1),true)
                    try{Scope31.render(small,profile,zebra,peak,split,autoWhite)}
                    finally{if(small!==bitmap)small.recycle()}
                }.getOrNull()
                bitmap.recycle()
                a.runOnUiThread{
                    if(token==seq && dialog.isShowing){
                        if(output!=null){
                            status.text=output.caption;monitor.setImageBitmap(output.image);graph.setImageBitmap(output.graph)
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
        val video=engine.mode()==ShootMode.VIDEO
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
        if(video && x.on)flag(b,"budget","Reduce bitrate for heat or low space",x.budget){save(x.copy(budget=it))}
        b.addView(text("Applied when the master recorder connects with Picture 31 enabled. FPS stays fixed where supported."))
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
        if(engine.mode()==ShootMode.VIDEO){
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
        val status=text(note,13,ink)
        c.addView(status)
        if(job==null){
            key(row(c),"export","Save enhanced SDR copy",true,source!=null && x.on && x.plan(Detail28()).active){
                if(source!=null){
                    val plan=x.plan(Detail28())
                    val task=ClarityExport.Task(a,source,ClarityStyle(),detail=plan){result->
                        job=null
                        note=result.fold({uri->prefs.edit().putString("copy31",uri.toString()).apply();"Enhanced video saved"},
                            {failure->failure.message ?: "Export failed. Original kept."})
                        if(dialog.isShowing)draw(false)
                    }
                    job=task;note="Preparing export";draw(false);task.start()
                }
            }
            val h=row(c)
            key(h,"source","Play original",ok=source!=null){source?.let{ReviewSource.play(a,it,"Original")}}
            key(h,"copy","Play copy",ok=copy!=null){copy?.let{ReviewSource.play(a,it,"Enhanced SDR")}}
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
    private fun draw(top:Boolean=true){
        val y=if(top)0 else scroll.scrollY
        seq++;nav.removeAllViews();body.removeAllViews()
        dialog.setCancelable(job==null)
        listOf("Looks","Scopes","Capture","Review").forEachIndexed{i,s->
            key(nav,"tab"+i,s,page==i,job==null){page=i;draw()}
        }
        if(a.resources.configuration.screenWidthDp>=640){
            val columns=row(body);columns.gravity=Gravity.TOP
            left=col();right=col();cell(columns,left);cell(columns,right)
        }else{left=body;right=body}
        when(page){0->looks();1->scope();2->capture();else->review()}
        scroll.post{scroll.scrollTo(0,y)}
    }
    fun show(){
        root.setBackgroundColor(skin.page)
        val h=row(root);cell(h,text("Picture 31",22,skin.ink,true),2.6f)
        key(h,"close","Done"){if(job==null)dialog.dismiss()else toast("Finish or cancel export first")}
        root.addView(nav,-1,-2);scroll.addView(body,-1,-2);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        dialog.setOnDismissListener{
            seq++;worker.shutdown();job?.cancel()
            if(!a.isDestroyed && !a.isFinishing && !rebound && (initial.budget!=x.budget || initial.on!=x.on || initialMovie!=MoviePlan.read(a,p)))res?.restart31()
        }
        dialog.show()
        dialog.window?.apply{setBackgroundDrawable(ColorDrawable(skin.page));setLayout(-1,-1)}
        root.setOnApplyWindowInsetsListener{v,i->v.setPadding(dp(8)+i.systemWindowInsetLeft,dp(9)+i.systemWindowInsetTop,
            dp(8)+i.systemWindowInsetRight,dp(8)+i.systemWindowInsetBottom);i}
        root.requestApplyInsets();draw()
    }
}
