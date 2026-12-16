package com.sentongoharuna.pulse

import android.graphics.Color
import android.graphics.Typeface
import android.view.*
import android.widget.*
import kotlin.math.*

/** Room/light settings are camera requests. Copy settings live in the stage 89–92 recipe. */
internal class PicturePanel23(
    private val e:Engine20,private val body:LinearLayout,private val idle:()->Boolean,
    private val go:(String)->Unit,private val refresh:()->Unit
){
    private val a=e.a
    private val level=CameraLayout21.level(a)
    private val page=e.p
    private val mode=e.mode()
    private val still=mode.still
    private val sensor=a.exposureEngine()
    private val lens=sensor?.mixed
    private val video=RecordingResolution.owner23(a)
    private val openedIdle=idle()
    private val limits=sensor?.limits
    private val activeCamera=e.camera()
    private val startMode=mode
    private val tint=when(page){
        Cam19.MAIN->0xff7ae6d3.toInt()
        Cam19.LIVE->0xffff9a95.toInt()
        Cam19.TIKTOK->0xff97dfff.toInt()
        Cam19.STATUS->0xffc5afff.toInt()
        Cam19.INTERVIEW->0xffffca82.toInt()
    }
    private val muted=0xffc1d2e6.toInt()
    private fun dp(v:Int)=e.dp(v)
    private fun row(box:LinearLayout=body)=LinearLayout(a).apply{
        gravity=Gravity.CENTER_VERTICAL;box.addView(this,-1,-2)
    }
    private fun label(s:String,ink:Int=Color.WHITE,size:Int=14)=TextView(a).apply{
        text=s;setTextColor(ink);textSize=size.toFloat()
        setPadding(dp(4),dp(3),dp(4),dp(3));gravity=Gravity.CENTER
    }
    private fun note(s:String){body.addView(label(s,muted,13),-1,-2)}
    private fun toast(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    private fun LinearLayout.part(v:View,share:Float=1f){
        addView(v,LinearLayout.LayoutParams(0,-2,share).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    }
    private fun button(r:LinearLayout,title:String,id:String,chosen:Boolean=false,fn:()->Unit):TextView{
        val b=label(title,if(chosen)tint else Color.WHITE).apply{
            tag="pic23_"+id;minimumHeight=dp(48);isSelected=chosen;isFocusable=true
            background=CameraLayout21.face(a,chosen,if(level==0)22 else 12)
            setOnClickListener{WorkflowTouch.action(it);fn()}
        }
        r.part(b)
        return b
    }
    private class Param(val key:String,val title:String,val labels:List<String>,val initial:Int,
        val unavailable:String?,val continuous:Boolean,val change:(Int)->Boolean)
    private fun allowed()=idle() && !e.working && a.exposureEngine()===sensor &&
        sensor?.mixed===lens && mode==e.mode()
    private fun mix(edit:(MixedLook)->MixedLook):Boolean{
        if(!allowed() || lens==null || sensor==null)return false
        return sensor.setMixed(edit(lens.look))
    }
    private fun controls():List<Param>{
        val items=mutableListOf<Param>()
        fun add(key:String,title:String,labels:List<String>,index:Int,reason:String?,live:Boolean=false,write:(Int)->Boolean){
            items+=Param(key,title,labels,index.coerceIn(0,labels.lastIndex),reason,live,write)
        }
        val off=listOf("OFF","ON")
        fun bit(b:Boolean)=if(b)1 else 0
        val s=sensor
        val l=lens
        val v=l?.look ?: MixedLook.plain
        val d=s?.detail
        val missing=when{
            !idle()->"Take locked"
            mode.motion->"Motion mode"
            s==null || s.limits==null->"No sensor"
            else->null
        }
        val curve=missing ?: if(l?.available!=true)"Use Copy" else null
        val four=(0..4).map{if(it==0)"OFF" else "$it / 4"}
        add("high","Highlights",four,v.shoulder,curve,true){n->mix{it.copy(shoulder=n)}}
        add("low","Shadows",four,v.lift,curve,true){n->mix{it.copy(lift=n)}}
        add("warm","Warmth",(-4..4).map{if(it>0)"+$it" else "$it"},v.warmth+4,
            curve ?: if(l?.colourFixed==true)"WB preset" else null,true){n->mix{it.copy(warmth=n-4)}}
        val motion=listOf(MotionExposure.BALANCED,MotionExposure.INDOOR,MotionExposure.MOTION,MotionExposure.PAN,MotionExposure.ACTION)
        val possible=motion.filter{it.available(s?.limits)}
        val timings=mapOf(MotionExposure.BALANCED to "Meter",MotionExposure.INDOOR to "1/50",
            MotionExposure.MOTION to "1/100",MotionExposure.PAN to "1/200",MotionExposure.ACTION to "1/250",MotionExposure.NIGHT to "Night")
        val choices=if(s?.motion==MotionExposure.NIGHT)possible+MotionExposure.NIGHT else possible
        add("motion","Shutter aim",choices.map{timings.getValue(it)},choices.indexOfFirst{it==s?.motion},
            missing ?: if(s?.manual==true)"Manual ISO" else if(s?.motionReady!=true || choices.size<2)"Unavailable" else null){n->
            s?.setMotion(choices[n])==true
        }
        add("noise","Noise filter",listOf("Adaptive","Fast"),bit(v.clean || d?.fastFilter==true),
            missing ?: if(l==null || d?.fastAvailable!=true)"Use copy" else if(d.fastFilter)"Filter set" else null){n->
            mix{it.copy(clean=n==1)}
        }
        add("edge","Fine detail",off,bit(d?.sharpening==true),
            missing ?: if(d?.canTuneEdge!=true)"Lens default" else null){n->s?.setDetail(edge=n==1)==true}
        add("steady","Stabiliser",listOf("Device","Optical"),bit(v.optical),
            missing ?: if(l?.opticalAvailable!=true)"Lens default" else null){n->mix{it.copy(optical=n==1)}}
        val hdr=video?.wants23()==true
        add("hdr","Video range",listOf("SDR","HLG 10"),bit(hdr),
            missing ?: if(still)"Video only" else if(video?.supports23()!=true && !hdr)"SDR only" else null){n->
            val ok=video?.switch23(n==1)==true
            if(ok){toast("Recording profile requested • check active range");body.postDelayed({if(body.isAttachedToWindow)refresh()},900)}
            ok
        }
        if(still){
            val plan=PhotoPlan.read(a,page)
            add("focus","Wait for AF",off,bit(plan.waitFocus),missing){n->
                PhotoPlan.read(a,page).copy(waitFocus=n==1).save(a,page);true
            }
        }else{
            add("focus","Focus",listOf("Auto","Hold"),bit(s?.pinned==true),
                missing ?: if(s?.otherFocus==true)"Tracking" else null){n->
                if(n==0)s?.resumeFocus()==true else s?.holdFocus()==true
            }
        }
        val c=s?.limits
        add("hold","Exposure lock",off,bit(s?.wantAe==true),missing ?: when{
            s?.manual==true->"Manual"
            c?.ae!=true && c?.manual!=true->"Auto only"
            else->null
        }){n->s?.choose(n==1,s.wantWb);s?.wantAe==(n==1)}
        return items
    }
    private fun cell(r:LinearLayout,p:Param,large:Boolean=false){
        val tile=LinearLayout(a).apply{
            orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER
            background=CameraLayout21.face(a,false,if(level==0)24 else 14)
            setPadding(dp(2),dp(4),dp(2),dp(4))
        }
        r.part(tile)
        val ok=p.unavailable==null && p.labels.size>1
        val title=label(p.title,Color.WHITE,if(large)17 else 13)
        val value=label(p.unavailable ?: p.labels[p.initial],if(ok)tint else muted,if(large)17 else 13)
        value.tag="pic23_value_"+p.key
        if(ok)value.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        val knob=PictureDial23(a,p.title,max(1,p.labels.lastIndex),if(ok)p.initial else 0,tint,
            {p.unavailable ?: p.labels[it] },p.continuous,{value.text=p.labels[it]}){n->
            val changed=(if(p.key.startsWith("copy"))!e.working else allowed()) && p.change(n)
            if(!changed)toast(if(!idle())"Finish this take first" else if(p.key=="focus")"Wait for steady autofocus" else "Setting unavailable on this lens")
            changed
        }.apply{
            tag="pic23_dial_"+p.key
            isEnabled=ok;alpha=if(ok)1f else .43f
        }
        val diameter=dp(if(large)112 else if(level==1)96 else 82)
        tile.addView(title,-1,-2)
        tile.addView(knob,LinearLayout.LayoutParams(-1,diameter))
        tile.addView(value,-1,-2)
        if(ok){
            val step=row(tile)
            button(step,"−",p.key+"_less"){knob.adjust(p.labels.indexOf(value.text.toString())-1)}.contentDescription="Reduce "+p.title
            button(step,"+",p.key+"_more"){knob.adjust(p.labels.indexOf(value.text.toString())+1)}.contentDescription="Increase "+p.title
        }
    }
    private fun meter(){
        val meter=label("",tint,13).apply{tag="pic23_sensor";minimumHeight=dp(35)}
        body.addView(meter,-1,-2)
        val tick=object:Runnable{
            override fun run(){
                if(meter.parent!==body || !body.isAttachedToWindow)return
                val s=a.exposureEngine()
                // The home shortcut may open while the camera is still acquiring its first frame.
                // Recreate controls only when the session changes, never for a meter sample.
                if(s!==sensor || s?.mixed!==lens || s?.limits!==limits || idle()!=openedIdle ||
                    video!==RecordingResolution.owner23(a) || activeCamera!==e.camera() || startMode!=e.mode()){
                    refresh()
                    return
                }
                val f=s?.fresh
                val read=listOfNotNull(f?.iso?.let{"ISO $it"},f?.shutter?.takeIf{it>0}?.let{"1/"+(1e9/it).roundToInt()+" s"},
                    if(still)null else video?.range23()).joinToString("   ·   ")
                val copy=if(e.feed.recording)"REC   ·   " else if(!idle())"Busy   ·   " else ""
                val shown=when(page){
                    Cam19.MAIN->read
                    Cam19.LIVE->listOfNotNull(e.feed.dimensions,e.feed.mbps()?.let{fmt20(it)+" Mbps"},e.feed.fps?.let{fmt20(it)+" fps"}).joinToString("   ·   ").ifEmpty{read}
                    Cam19.INTERVIEW->if(e.feed.recording && e.feed.level!=null) "Mic  "+(100*requireNotNull(e.feed.level)).roundToInt()+"%   ·   "+e.feed.moments.size+" marks" else read
                    Cam19.STATUS->if(e.feed.recording)StudioLive19.time(e.feed.elapsed())+"   ·   "+read else read
                    Cam19.TIKTOK->read
                }
                val status=copy+shown.ifEmpty{"Waiting for camera"}+if(level==2 && s!=null)"\n"+s.badge() else ""
                if(meter.text.toString()!=status)meter.text=status
                meter.postDelayed(this,480)
            }
        }
        meter.post(tick)
    }
    private fun preset(to:MixedLook){
        if(lens==null || !lens.available || !mix{it.copy(lift=to.lift,shoulder=to.shoulder,warmth=if(lens.colourFixed)it.warmth else to.warmth)}){
            toast("Live tone unavailable • use the copy controls")
        }else refresh()
    }
    fun build(){
        val list=controls()
        val header=row()
        button(header,"Camera","camera",true){refresh()}
        button(header,"Copy","copy"){go("Copy")}
        button(header,"Check","check"){go("Check")}
        meter()
        if(level==0){
            note("Drag up or right for more. Tap − or + for one step.")
            val slot="simple23"
            val base=if(still)listOf("edge","focus","hold") else listOf("low","high","edge","hold")
            val picks=base.sortedBy{key->if(list.first{it.key==key}.unavailable==null)0 else 1}
            val key=e.read(slot,picks.first()).takeIf{it in picks} ?:picks.first()
            val current=list.first{it.key==key}
            val nav=row()
            fun shift(x:Int){e.put(slot,picks[(picks.indexOf(key)+x+picks.size)%picks.size]);refresh()}
            button(nav,"‹","prev"){shift(-1)}
            nav.part(label(current.title,tint,16),2f)
            button(nav,"›","next"){shift(1)}
            cell(row(),current,true)
            button(row(),"Brightness and light","light"){go("Light")}
        }else{
            val ordered=when(page){
                Cam19.MAIN->listOf("high","low","warm","motion","noise","edge","steady","focus","hold","hdr")
                Cam19.LIVE->listOf("hold","focus","steady","motion","noise","edge","high","low","warm","hdr")
                Cam19.TIKTOK->listOf("warm","edge","focus","motion","steady","hold","high","low","noise","hdr")
                Cam19.STATUS->listOf("motion","steady","edge","hold","focus","warm","low","high","noise","hdr")
                Cam19.INTERVIEW->listOf("focus","hold","warm","low","high","noise","edge","motion","steady","hdr")
            }
            fun tones(){
                if(still || lens?.available!=true || !idle())return
                val r=row()
                button(r,"Balanced","default"){preset(MixedLook(2,2,0))}
                button(r,"Window","window"){preset(MixedLook.window)}
                button(r,"Dim room","room"){preset(MixedLook(3,1,-1))}
            }
            val pick=(if(still)listOf("edge","focus","hold","motion") else ordered)
                .sortedBy{key->if(list.first{it.key==key}.unavailable==null)0 else 1}
            val count=if(level==2 && a.resources.configuration.fontScale<=1.17f && a.resources.configuration.screenWidthDp>=352)3 else 2
            fun bank(ids:List<String>,cols:Int=count){
                for(group in ids.chunked(cols)){
                    val r=row()
                    for(id in group)cell(r,list.first{it.key==id})
                }
            }
            if(still)bank(pick,2) else when(page){
                Cam19.MAIN->{
                    tones()
                    bank(pick)
                }
                Cam19.LIVE->{
                    val broadcast=row()
                    button(broadcast,"Stream readings","signals"){go("Pins")}
                    button(broadcast,"Frame check","fps"){e.show(97)}
                    bank(pick.take(2),2);tones();bank(pick.drop(2))
                }
                Cam19.TIKTOK->{
                    val rail=row()
                    button(rail,"9:16 crop","portrait"){e.show(82)}
                    button(rail,"Guides","guides"){go("Framing")}
                    button(rail,"Colour","colour"){go("Colour")}
                    tones();bank(pick.take(1),1);bank(pick.drop(1))
                }
                Cam19.STATUS->{
                    bank(pick.take(2),2)
                    val delivery=row()
                    button(delivery,"Compare upload","compare"){e.show(80)}
                    button(delivery,"Review","last"){go("Review")}
                    tones();bank(pick.drop(2))
                }
                Cam19.INTERVIEW->{
                    val first=row()
                    button(first,"Mark take","mark"){e.show(96)}
                    button(first,"Match light","match"){e.show(93)}
                    bank(pick.take(2),2)
                    button(row(),"Subject focus","track"){go("Focus")}
                    tones();bank(pick.drop(2))
                }
            }
            if(still)note("Photo tone and noise controls are in Copy. Exposure, focus and detail apply to capture where supported.")
            else note("Shutter aim is a target. The meter shows the current reading. HDR changes the recording session. Manual settings take priority.")
            if(!still && lens?.reason!=null)note(lens.reason.orEmpty())
            if(level==2)button(row(),"ISO, shutter, exposure and zoom","manual"){go("Dials")}
        }
        button(row(),"Refresh lens readings","reload"){refresh()}
    }
    fun corrections(){
        note("Save a separate JPEG or SDR video. Turn a dial to adjust the copy. Open Preview for a live split and save options.")
        val names=listOf("Shadows","Highlights","Detail","Noise")
        val defaults=Clarity22.presets.getValue("Natural")
        for(pair in (0..3).chunked(2)){
            val r=row()
            for(i in pair){
                val id=i+89
                val key="tone22"+id
                val x=e.num(key,defaults[i]).coerceIn(0,100)
                cell(r,Param("copy"+id,names[i],(0..100).map{"$it%"},x,if(e.on(id))null else "OFF",true){n->e.put(key,n.toString());true})
            }
            val flags=row()
            for(i in pair){
                val id=89+i
                button(flags,names[i]+"  "+if(e.on(id))"ON" else "OFF","tag"+id,e.on(id)){
                    e.prefs.edit().putBoolean(Studio19.key(a,page,"on"+id),!e.on(id)).apply();refresh()
                }
            }
        }
        button(row(),"Preview and save copy","preview"){
            val target=(89..92).firstOrNull{e.on(it)}
            if(target==null)toast("Enable a correction first") else e.show(target)
        }
        button(row(),"Restore natural values","restore"){
            defaults.forEachIndexed{i,x->e.put("tone22"+(i+89),x.toString())};refresh()
        }
    }
}
