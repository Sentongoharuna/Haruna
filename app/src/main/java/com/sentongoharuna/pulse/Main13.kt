package com.sentongoharuna.pulse

import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.media.*
import android.os.*
import android.util.Size
import android.view.*
import android.widget.*
import androidx.activity.OnBackPressedCallback
import kotlin.math.*

internal class Main13(private val v:Vision101):SensorEventListener{
    private val a=v.a
    private val p=prefs(a)
    private val sensors=a.getSystemService(SensorManager::class.java)
    private val gyro=sensors?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val level=sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val mint=0xff81ead1.toInt()
    private val white=0xfff2f6ff.toInt()
    private val muted=0xffbdd0e1.toInt()
    private val amber=0xffffcf90.toInt()
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density).roundToInt()
    private fun glass(fill:Int,edge:Int)=GradientDrawable().apply{
        cornerRadius=dp(19).toFloat();setColor(fill);setStroke(dp(1),edge)
    }
    private fun col()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val body=col()
    private val panel=col().apply{isClickable=true}
    private val scroll=ScrollView(a).apply{addView(body)}
    private val hud=LinearLayout(a)
    private var screen=0
    val sampling get()=panel.parent!=null
    val coaching get()=sampling&&screen==2
    private var lastHud=0L
    private var hudLabel:TextView?=null
    private var moveLabel:TextView?=null
    private var motion="Waiting for motion"
    private var lx=0f;private var ly=0f
    private var lastSensor=0L
    private var rehearsal=0
    private var warm="Switch to Main Video for a format check"
    private var size13:Size?=null
    private var rate13=0
    private var free=0L
    private var epoch=0
    private var guide:View?=null
    private val back=object:OnBackPressedCallback(true){override fun handleOnBackPressed(){close()}}
    private val moves=listOf("Pan","Tilt","Push in","Pull out","Track","Orbit")
    private val cues=listOf("Plant your feet. Turn from your waist, then ease to a stop.",
        "Keep both elbows close and tip up slowly. Watch the horizon.",
        "Walk heel to toe towards the subject. Keep the eyes in the same place.",
        "Check your path, then step back slowly with a spotter.",
        "Match the subject’s pace. Leave space in front of their gaze.",
        "Walk an arc at a fixed distance. Keep the subject centred.")
    private fun text(s:String,n:Int=14,color:Int=white)=TextView(a).apply{
        text=s;textSize=n.toFloat();setTextColor(color);setPadding(dp(6),dp(5),dp(6),dp(5))
    }
    private fun line(s:String,n:Int=14,color:Int=muted)=text(s,n,color).also{body.addView(it,-1,-2)}
    private fun row(parent:LinearLayout=body)=LinearLayout(a).also{parent.addView(it,-1,-2)}
    private fun key(r:LinearLayout,id:String,title:String,selected:Boolean=false,go:()->Unit){
        val b=text(title,13,if(selected)mint else white).apply{
            tag="deck13.$id";isFocusable=true;minHeight=dp(45);gravity=Gravity.CENTER
            background=glass(if(selected)0xd8194848.toInt() else 0x93182534.toInt(),if(selected)mint else 0xff50687e.toInt())
            setOnClickListener{go()}
        }
        r.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    }
    private fun remove(view:View?){(view?.parent as? ViewGroup)?.removeView(view)}
    private fun float(view:View,top:Int){
        val m=a.resources.displayMetrics
        val w=min(dp(410),m.widthPixels-dp(22))
        val h=if(view===panel)min(dp(498),(m.heightPixels*.63).toInt()) else -2
        a.add101(view,w,h)
        view.translationZ=a.studioPreview().z+dp(26);view.bringToFront()
        view.x=(m.widthPixels-w)*.5f;view.y=dp(top).toFloat()
        view.post{
            val root=view.parent as? View?:return@post
            view.x=max(0,(root.width-view.width)/2).toFloat()
            view.y=min(view.y,max(0,root.height-view.height-dp(6)).toFloat())
        }
    }
    private fun drag(view:View,target:View){
        var x=0f;var y=0f
        view.setOnTouchListener{_,e->
            val host=target.parent as? View?:return@setOnTouchListener false
            if(e.actionMasked==MotionEvent.ACTION_DOWN){x=e.rawX-target.x;y=e.rawY-target.y}
            if(e.actionMasked==MotionEvent.ACTION_MOVE){
                target.x=(e.rawX-x).coerceIn(0f,max(0,host.width-target.width).toFloat())
                target.y=(e.rawY-y).coerceIn(0f,max(0,host.height-target.height).toFloat())
            }
            true
        }
    }

    fun rate(base:Int,hdr:Boolean)=Engine13.bitrate(base,profile(a),v.scene?.movement?:0,v.scene?.sharp?:0,if(hdr)hevc else avc)
    fun prepare(size:Size?,rate:Int,mic:Boolean){
        size13=size;rate13=rate;v.field.configured(rate)
        val token=++epoch
        val c=a.applicationContext
        val permitted=Performance973.granted(a,android.Manifest.permission.RECORD_AUDIO)
        Vault98.io.execute{
            fun limit(type:String)=runCatching{
                MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.asSequence().filter{it.isEncoder&&type in it.supportedTypes}
                    .mapNotNull{runCatching{it.getCapabilitiesForType(type).videoCapabilities?.bitrateRange?.upper}.getOrNull()}
                    .firstOrNull()?:0
            }.getOrDefault(0)
            if(avc==0)avc=limit("video/avc")
            if(hevc==0)hevc=limit("video/hevc")
            val audio=when{
                !mic->"Silent"
                !permitted->"Mic permission needed"
                runCatching{AudioRecord.getMinBufferSize(48000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT)>0}.getOrDefault(false)->"48 kHz input supported"
                else->"Check mic route"
            }
            val space=runCatching{Vault98.dir(c);StatFs(Environment.getExternalStorageDirectory().path).availableBytes}.getOrDefault(0)
            a.runOnUiThread{
                if(token==epoch&&!a.isDestroyed){
                    free=space
                    warm=audio+"  ·  "+if(avc>0||hevc>0)"Encoder listed" else "Codec unknown"
                }
            }
        }
    }
    fun hideHud(){remove(hud);hudLabel=null;hud.removeAllViews();lastHud=0}
    fun progress(s:Session98?,start:Boolean){
        if(s==null||s.pre.cancelled||a.isDestroyed||a.isFinishing)return
        if(start){close();hideHud()}
        if(!s.armed&&!p.getBoolean("meter",true))return
        val now=SystemClock.elapsedRealtime()
        if(now-lastHud<450)return
        lastHud=now
        if(hudLabel==null){
            hud.background=glass(0xdf0b1621.toInt(),if(s.armed)amber else 0xff55677a.toInt())
            val t=text("",12);hudLabel=t;drag(t,hud)
            hud.addView(t,LinearLayout.LayoutParams(0,-2,if(s.armed)1.6f else 1f))
            if(s.armed){
                key(hud,"keep","Keep",true){a.resolve13(true)}
                key(hud,"discard","Discard"){a.resolve13(false)}
            }
            float(hud,96)
        }
        hudLabel?.text=if(s.armed)"● ARMED   ${s.pre.span/100000/10.0} / ${s.pre.seconds} s"
            else s.cadence.line()+(v.field.time()?.let{"  ·  $it phone"}?:"")+(if(s.cadence.slow)"\nUneven cadence" else "")+
                (if(p.getBoolean("motion",false)&&gyro!=null)"  ·  $motion" else "")
    }
    fun review15(){open();if(panel.parent!=null)draw(3)}
    fun quick15(active:Boolean){if(!a.studioRecording())hud.visibility=if(active)View.INVISIBLE else View.VISIBLE}
    fun open(){
        if(panel.parent!=null||a.studioRecording())return
        panel.removeAllViews()
        panel.background=glass(0xe9091420.toInt(),0xff667e91.toInt());panel.setPadding(dp(9),dp(6),dp(9),dp(9))
        val bar=row(panel)
        val label=text("MAIN    /    Record & motion",16,mint);drag(label,panel)
        bar.addView(label,LinearLayout.LayoutParams(0,-2,3.2f))
        key(bar,"done","Done"){close()}
        panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        float(panel,76);a.onBackPressedDispatcher.addCallback(back)
        draw(0)
    }
    fun close(){
        remove(panel);back.remove();moveLabel=null
        if(!p.getBoolean("motion",false))sensors?.unregisterListener(this)
    }
    fun pause(){close();hideHud();remove(guide);guide=null;sensors?.unregisterListener(this)}
    private fun draw(page:Int){
        screen=page;body.removeAllViews();moveLabel=null;scroll.scrollTo(0,0)
        val tabs=row()
        listOf("Record","Steady","Coach","Review").forEachIndexed{i,s->key(tabs,"tab$i",s,page==i){draw(i)}}
        when(page){0->record();1->steady();2->coach();else->review()}
    }
    private fun record(){
        a.window.decorView.findViewWithTag<ShootingDial>("m4_console")?.let{dial->
            key(row(),"scanner","Scanner"){close();dial.openScanner()}
        }
        val id=profile(a)
        val copies=if(id==4||Vault98.prefs(a).getInt("segment",0)>0)2 else 1
        val minutes=Engine13.minutes(free,rate13,copies)
        line((size13?.toString()?:"Video")+"   ·   "+if(rate13>0)"${rate13/100000/10.0} Mb/s target"+(minutes?.let{"   ·   ≈$it min"}?:"") else "Device bitrate",16,white)
        line(warm,12)
        line("PRE-ROLL    /    Arm now",13,amber)
        val roll=row()
        for(t in listOf(3,5,10,15))key(roll,"arm$t","$t s"){close();a.arm13(t)}
        line("Keep or press Record to save. Memory and keyframes limit the lead-in. Safety WAV starts only on normal takes.",12)
        line("ENCODER    /    Next take",13,mint)
        Engine13.profiles.indices.chunked(2).forEach{pair->
            val r=row()
            for(i in pair)key(r,"profile$i",Engine13.profiles[i],id==i){
                if(!a.studioRecording()){p.edit().putInt("profile",i).apply();a.applyDetail28();draw(0)}
            }
        }
        line("Auto quality uses the highest compatible profile. Explicit resolution, bitrate, safety and master settings have priority. Long Take adds recovery copies where supported and needs extra storage.",13)
        val meter=p.getBoolean("meter",true)
        key(row(),"meter",if(meter)"Live encoder readings on" else "Show encoder readings",meter){
            p.edit().putBoolean("meter",!meter).apply();draw(0)
        }
    }
    private fun listen(){
        if(gyro!=null)sensors?.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME)
    }
    fun resume(){if(p.getBoolean("motion",false))listen()}
    private fun steady(){
        val caps=a.capabilities13();val mode=mode(a)
        line(listOfNotNull(if(caps.first)"OIS" else null,if(caps.second)"EIS" else null,if(gyro!=null)"Gyro" else null,if(level!=null)"Gravity" else null,
            if(a.exposureEngine()?.skew43!=null)"Readout timing" else null).joinToString("  ·  ").ifEmpty{"Device stabilisation only"},14,mint)
        val valid=Engine13.modes.indices.filter{Engine13.supported(it,caps.first,caps.second,gyro!=null,level!=null)}
        valid.chunked(2).forEach{group->
            val r=row()
            for(i in group)key(r,"mode$i",Engine13.modes[i],i==mode){
                if(!a.studioRecording()){p.edit().putInt("mode",i).apply();a.configure13();draw(1)}
            }
        }
        line("Hardware stabilises capture where supported. For movement and horizon correction use Picture → Video copy on the latest take before closing DU.",13)
        val show=p.getBoolean("motion",false)
        if(gyro!=null)key(row(),"motion","Recording movement readout"+if(show)" on" else " off",show){
            p.edit().putBoolean("motion",!show).apply();if(show)sensors?.unregisterListener(this) else listen();draw(1)
        }
        key(row(),"crop","${if(guide!=null)"Hide" else "Show"} 85.5% copy frame",guide!=null){
            if(guide!=null){remove(guide);guide=null}else{
                guide=object:View(a){
                    private val pen=Paint().apply{color=amber;style=Paint.Style.STROKE;strokeWidth=dp(1).toFloat()}
                    override fun onDraw(c:Canvas){c.drawRect(width*.0725f,height*.0725f,width*.9275f,height*.9275f,pen)}
                }.also{it.setWillNotDraw(false);a.add101(it,-1,-1);it.translationZ=a.studioPreview().z+dp(1)}
            }
            draw(1)
        }
        line("Centre guide for a corrected copy. The frame moves with correction. Hardware crop varies.",12)
        line("REHEARSE    /    ${moves[rehearsal]}",13,amber)
        moves.indices.chunked(3).forEach{group->val r=row();for(i in group)key(r,"move$i",moves[i],i==rehearsal){rehearsal=i;draw(1);scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}}}
        line(cues[rehearsal],15,white)
        moveLabel=line(if(gyro==null)"Visual rehearsal only" else motion,14,mint)
        listen()
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onSensorChanged(e:SensorEvent){
        val x=e.values[0];val y=e.values[1]
        lx+=.12f*(x-lx);ly+=.12f*(y-ly)
        if(e.timestamp-lastSensor<250000000L)return
        lastSensor=e.timestamp
        motion=if(a.windowManager.defaultDisplay.rotation%2==0)Engine13.shake(x,y,e.values[2],lx,ly)
            else Engine13.shake(y,x,e.values[2],ly,lx)
        moveLabel?.text=motion+"   ·   "+(hypot(lx,ly)*57.3).roundToInt()+"°/s"
    }
    private fun coach(){
        line("✦   DU LIVE COACH",14,amber)
        val l=v.desk.fresh()
        if(l==null){
            line("Wait for a fresh Main preview with Detail & focus analysis enabled.")
        }else{
            line("Subject ${l.subject}   /   Background ${l.surround}",16,white)
            line("Highlights ${l.bright}%   ·   Deep shadows ${l.dark}%")
            val backlit=l.surround-l.subject>42&&l.subject<90
            line(if(backlit)"The background is brighter than your subject. Turn towards the light or add fill." else l.advice,15,white)
            val dial=a.mainEvDial()
            if(dial!=null&&dial.step>0&&l.ev!=0f){
                val change=if(backlit&&l.face&&l.ev>0&&l.bright==0).67f else l.ev
                val target=(dial.index+(change/dial.step).roundToInt()).coerceIn(dial.indices)
                val ev=(target-dial.index)*dial.step
                if(target!=dial.index){
                    line("Suggested change   ${(ev*100).roundToInt()/100f} EV",15,mint)
                    val r=row()
                    key(r,"preview","Preview"){
                        val image=a.studioPreview().bitmap
                        if(image!=null){
                            val gain=2f.pow(ev)
                            val preview=ImageView(a).apply{
                                setImageBitmap(image)
                                colorFilter=ColorMatrixColorFilter(ColorMatrix().apply{setScale(gain,gain,gain,1f)})
                            }
                            body.addView(preview,-1,dp(132));line("Brightness simulation only",12);scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
                        }
                    }
                    key(r,"apply","Apply",true){
                        val now=a.mainEvDial()
                        if(!a.studioRecording()&&now?.index==dial.index&&now.step==dial.step&&dial.set(target))close() else draw(2)
                    }
                }
            }else line("Use automatic exposure for available EV adjustments.")
        }
        val r=row();key(r,"refresh","Refresh"){draw(2)};key(r,"dismiss","Dismiss"){close()}
    }
    private fun review(){
        line("LAST MAIN TAKE",13,mint)
        line(v.field.last(),13)
        line(v.field.recovery(),13,amber)
        line(p.getString("check",null)?:"Record a Main clip to check sample timing, format and audio.",15,white)
        line("Long intervals can include variable frame rate. Play back the take to check sound and picture.",13)
        p.getString("part",null)?.let{line("LAST LOCAL RECOVERY PART",13,amber);line(it)}
        key(row(),"recover","Open Recovery Center",true){close();a.startActivity(Intent(a,DevelopUgandaV276RecoveryCenterActivity::class.java))}
        key(row(),"refresh","Refresh report"){draw(3)}
        key(row(),"restore","Restore inherited controls"){
            if(!a.studioRecording()){
                p.edit().remove("mode").remove("profile").remove("motion").remove("meter").apply()
                pause();a.configure13()
            }
        }
    }
    companion object {
        @Volatile private var avc=0
        @Volatile private var hevc=0
        fun prefs(c:Context)=c.duSharedPreferences("main.record13",0)
        fun profile(c:Context)=prefs(c).getInt("profile",0).coerceIn(0,7)
        fun mode(c:Context)=prefs(c).getInt("mode",0).coerceIn(0,9)
        fun flags(c:Context):Set<Int>{
            val manager=c.getSystemService(SensorManager::class.java)
            return Engine13.motionFlags(mode(c),manager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)!=null,
                manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)!=null,true)
        }
    }
}
