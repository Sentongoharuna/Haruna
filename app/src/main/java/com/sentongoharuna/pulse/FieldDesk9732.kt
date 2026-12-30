package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.camera.view.PreviewView
import org.json.JSONObject
import kotlin.math.*

internal class FieldDesk9732(private val dock:IconDock973){
    companion object {var open=java.lang.ref.WeakReference<AlertDialog>(null)}
    private val a=dock.a
    private val store=dock.store
    private val feed=IslandFeed.forHost(a)
    private val overlay=a.window.decorView.findViewWithTag<FieldOverlay9732>("field9732_overlay")
    private val dialog=AlertDialog.Builder(a).create()
    private val mint=0xff8ae9d5.toInt()
    private val white=0xfff1f6fb.toInt()
    private val grey=0xffafc2d8.toInt()
    private val gold=0xffffce84.toInt()
    private val body=column()
    private val nav=column()
    private val scroll=ScrollView(a).apply{addView(body);isVerticalScrollBarEnabled=true}
    private var tab=0
    private var referenceView:View?=null
    private var still:Bitmap?=null
    private var mask=0
    private var rgb=false
    private var baseline:Double?=null
    private var selected:String?=null
    private var compare:JSONObject?=null
    private var filter=0
    private var live:Runnable?=null
    private fun dp(n:Int)=(a.resources.displayMetrics.density*n+.5f).toInt()
    private fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun row(base:LinearLayout=body)=LinearLayout(a).also{base.addView(it)}
    private fun toast(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    private fun shell(fill:Int,edge:Int,r:Int)=GradientDrawable().apply{
        setColor(fill);cornerRadius=dp(r).toFloat();setStroke(dp(1),edge)
    }
    private fun text(s:String,colour:Int=grey,size:Int=14)=TextView(a).apply{
        text=s;setTextColor(colour);textSize=size.toFloat()
        setPadding(dp(6),dp(6),dp(6),dp(6));gravity=Gravity.CENTER_VERTICAL
    }
    private fun note(s:String,colour:Int=grey,size:Int=14)=text(s,colour,size).also{body.addView(it)}
    private fun title(s:String)=note(s,mint,16).apply{setTypeface(typeface,Typeface.BOLD)}
    private fun key(box:LinearLayout,label:String,id:String,active:Boolean=false,fn:()->Unit){
        val b=object:androidx.appcompat.widget.AppCompatTextView(a){
            override fun getAccessibilityClassName():CharSequence="android.widget.Button"
        }.apply{
            text=label;tag="fd32_$id";isFocusable=true;isSelected=active
            gravity=Gravity.CENTER;setTextColor(if(active)mint else white);textSize=13.5f
            minimumHeight=dp(48);setPadding(dp(5),dp(5),dp(5),dp(5))
            background=shell(if(active)0xff133936.toInt() else 0xff101e2d.toInt(),if(active)mint else 0xff405368.toInt(),14)
            setOnClickListener{fn()}
        }
        box.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
    }
    private fun pick(label:String,values:List<String>,index:Int,fn:(Int)->Unit){
        AlertDialog.Builder(a).setTitle(label).setSingleChoiceItems(values.toTypedArray(),index){d,i->d.dismiss();fn(i)}
            .setNegativeButton("Cancel",null).show()
    }
    private fun guard(fn:()->Unit){
        if(feed.recording || ModeFaces.session()!=null || (a as? DevelopUgandaCameraActivity)?.studioRecording()==true)
            toast("Finish the take first") else fn()
    }
    private fun update(k:String,v:Int){store.set(k,v);overlay?.refresh();referenceView?.invalidate()}
    private fun toggle(box:LinearLayout,label:String,k:String){
        key(box,(if(store.on(k))"✓  " else "")+label,k,store.on(k)){update(k,if(store.on(k))0 else 1);draw()}
    }
    private fun slider(label:String,k:String,base:Int,min:Int,max:Int,unit:String="%",changed:()->Unit={}){
        val n=store.read(k,base).coerceIn(min,max)
        val t=note("$label    $n$unit",grey,13)
        body.addView(SeekBar(a).apply{
            contentDescription=label;tag="fd32_$k";this.max=max-min;progress=n-min
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(v:SeekBar,i:Int,user:Boolean){
                    if(!user)return
                    t.text="$label    ${i+min}$unit";update(k,i+min);changed()
                }
                override fun onStartTrackingTouch(v:SeekBar){}
                override fun onStopTrackingTouch(v:SeekBar){}
            })
        },-1,dp(38))
    }
    fun show(){
        val root=column().apply{
            background=shell(0xff0b131f.toInt(),0xff425971.toInt(),24)
            setPadding(dp(12),dp(9),dp(12),dp(12))
        }
        val head=row(root)
        head.addView(View(a).apply{tag="dock973_coach_space"},dp(52),dp(52))
        head.addView(text("Field desk",white,21),LinearLayout.LayoutParams(0,-1,1.6f))
        key(head,"Done","done"){dialog.dismiss()}
        root.addView(nav);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setView(root,0,0,0,0)
        dialog.setOnDismissListener{
            live?.let(body::removeCallbacks);live=null;still=null;open.clear()
        }
        dialog.show();open=java.lang.ref.WeakReference(dialog)
        val metrics=a.resources.displayMetrics
        dialog.window?.apply{
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setDimAmount(.23f)
            setLayout(min(dp(530),(metrics.widthPixels*.96f).toInt()),min(dp(790),(metrics.heightPixels*.90f).toInt()))
        }
        draw()
    }
    private fun draw(){
        live?.let(body::removeCallbacks);live=null
        referenceView=null
        nav.removeAllViews();body.removeAllViews()
        val names=listOf("Dock","Frame","Exposure","Sound","Plan","Takes")
        for(j in 0..1){
            val r=row(nav)
            for(i in j*3..j*3+2)key(r,names[i],"tab$i",tab==i){
                if(tab!=i){sceneActive32=false;scroll.scrollTo(0,0)}
                tab=i;draw()
            }
        }
        when(tab){0->access();1->frame();2->exposure();3->sound();4->plan();5->takes()}
    }
    private fun access(){
        a.window.decorView.findViewWithTag<ShootingDial>("m4_console")?.let{dial->
            key(row(),"Scanner","scanner"){guard{dialog.dismiss();dial.openScanner()}}
        }
        (a as? DevelopUgandaCameraActivity)?.mainVision101()?.let{v->
            key(row(),"Main Camera   /   Record & motion","engine13",true){dialog.dismiss();v.engine.open()}
            key(row(),"Main Camera   /   Zoom & light","range12",true){dialog.dismiss();v.desk.open()}
            key(row(),"Main Camera   /   Detail & focus","main101",true){dialog.dismiss();v.show()}
        }
        title("${store.page.name}    /    Dock access")
        note("Each camera remembers its own options. Changes take effect immediately.")
        for(i in 0..8 step 2){
            val r=row()
            for(j in i..i+1){
                val active=dock.access.has(j)
                key(r,(if(active)"✓  " else "")+Access9732.labels[j],"access$j",active){
                    dock.access.flip(j);dock.redraw();draw()
                }
            }
        }
        key(row(),"Restore inherited dock settings","reset"){dock.access.set(0);dock.redraw();draw()}
        note("Recording announcements use Android accessibility services. They stay quiet while recording.",grey,13)
    }
    private fun frame(){
        if(overlay==null){note("Open this desk from the main camera to align the preview.");return}
        title("Delivery guides")
        val shot=still
        val guides=overlay
        if(shot!=null){
            val inset=object:View(a){
                override fun onDraw(c:Canvas){
                    c.drawColor(0xff070e16.toInt())
                    if(guides.width<=0 || guides.height<=0)return
                    val frame=CameraFraming.frame(RectF(0f,0f,width.toFloat(),height.toFloat()),guides.width.toFloat()/guides.height)
                    c.drawBitmap(shot,null,frame,null)
                    c.save();c.clipRect(frame);c.translate(frame.left,frame.top)
                    c.scale(frame.width()/guides.width,frame.height()/guides.height)
                    guides.draw(c);c.restore()
                }
            }
            body.addView(inset,-1,dp(148));referenceView=inset
        }
        key(row(),if(shot==null)"Preview guides on sample" else "Refresh sample","frSample"){guard{still=sample();draw()}}
        val mode=row()
        toggle(mode,"Guides","frame.on")
        toggle(mode,"Social safe area","frame.reserve")
        val names=CameraFraming.ratios.keys.toList()
        val r=row()
        for((k,label) in listOf("frame.crop" to "Frame","frame.dual" to "Compare")){
            val n=store.read(k)
            key(r,label+"  ·  "+(if(k=="frame.dual" && n==0)"Off" else names[n]),k,n>0){
                pick(label,if(k=="frame.dual")listOf("Off")+names.drop(1) else names,n){
                    update(k,it);update("frame.on",1);draw()
                }
            }
        }
        val sides=listOf("Off","Left lead","Right lead")
        val axis=store.read("frame.axis")
        key(row(),"Two speakers  ·  "+sides[axis],"axis",axis>0){
            update("frame.axis",(axis+1)%3);update("frame.on",1);draw()
        }
        slider("Eye line","frame.eye",33,15,65)
        slider("Subtitle margin · 0 hides guides","frame.words",0,0,32)
        slider("Horizontal anchor","frame.x",50,0,100)
        slider("Vertical anchor","frame.y",50,0,100)
        slider("Outside shade","frame.shade",35,0,85)
        title("Match a previous frame")
        val shots=row()
        key(shots,"Hold reference","hold"){guard{
            sample()?.let{overlay.ghost=it;update("frame.ghost",35);draw()}
        }}
        key(shots,"Clear reference","clear"){overlay.ghost=null;update("frame.ghost",0);draw()}
        if(overlay.ghost!=null){
            slider("Reference opacity","frame.ghost",35,0,90)
            slider("Comparison wipe","frame.wipe",100,0,100)
        }
        note("Guides and reference are preview only. The reference stays in memory until cleared or the camera closes.")
        key(row(),"Clear all guides","resetFrame"){store.clearFrame();overlay.ghost=null;overlay.refresh();draw()}
    }
    private fun sample():Bitmap?{
        val view=when(a){
            is DevelopUgandaCameraActivity->a.studioPreview()
            is DevelopUgandaLiveActivity->a.detailPreview()
            else->null
        }
        if(view==null || view.previewStreamState.value!=PreviewView.StreamState.STREAMING){
            toast("Wait for an active preview");return null
        }
        val b=runCatching{view.bitmap}.getOrNull()?:run{toast("Preview frame unavailable");return null}
        val factor=min(1.0,480.0/max(b.width,b.height))
        val copy=Bitmap.createScaledBitmap(b,max(1,(b.width*factor).roundToInt()),max(1,(b.height*factor).roundToInt()),true)
        if(copy!==b)b.recycle()
        return copy
    }
    private var sceneActive32=false
    private fun exposure(){
        title("Preview exposure")
        val options=row()
        key(options,"Sample frame","sample"){guard{still=sample();draw()}}
        key(options,if(rgb)"RGB traces" else "Luma trace","rgb",rgb){rgb=!rgb;draw()}
        key(row(),"Photo studio   ·   Portrait, burst and document","photo"){guard{
            (a as? androidx.activity.ComponentActivity)?.let{PhotoStudio32(it).show(still)}
        }}
        key(row(),if(sceneActive32)"Stop scene recognition" else "Recognise live scene","recognise",sceneActive32){
            guard{sceneActive32=!sceneActive32;draw()}
        }
        if(sceneActive32){
            val caption=note("Checking the preview…",mint)
            val task=object:Runnable{
                override fun run(){
                    if(!caption.isAttachedToWindow||!dialog.isShowing||!sceneActive32)return
                    val busy=Guidance95.busy(a)||feed.recording||!caption.hasWindowFocus()||
                        (a as? DevelopUgandaCameraActivity)?.performance973?.busy()==true||StackingPipeline.hot(a)
                    if(busy){caption.text="Analysis paused";body.postDelayed(this,2500);return}
                    val frame=sample()
                    if(frame==null){caption.text="Waiting for preview";body.postDelayed(this,5000);return}
                    val next=this
                    Review32.io.execute{
                        val result=runCatching{
                            val face=runCatching{Vision32.faces(frame).isNotEmpty()}.getOrDefault(false)
                            Vision32.scene(frame,face)
                        }.getOrDefault("Scene uncertain")
                        frame.recycle()
                        a.runOnUiThread{if(caption.isAttachedToWindow&&dialog.isShowing&&sceneActive32){
                            caption.text="Scene   ·   "+result
                            body.postDelayed(next,4500)
                        }}
                    }
                }
            }
            live=task;body.post(task)
        }
        val b=still?:run{note("Sample a frame while idle. Readings use the displayed preview, including its colour conversion. They cannot establish sensor or Log clipping.");return}
        val image=FieldImage9732(a,b)
        body.addView(image,-1,dp(153))
        val spot=note("",white,13)
        image.report={spot.text=it};image.spot()
        val plot=FieldPlot9732(a).apply{levels=image.levels;rgb=this@FieldDesk9732.rgb}
        body.addView(plot,-1,dp(92))
        val modes=row()
        for((i,s) in listOf("Off","High","Low","Zones").withIndex())key(modes,s,"mask$i",i==mask){mask=i;draw()}
        val report=note("",gold,13)
        fun sync(){
            val lo=store.read("low",12);val hi=store.read("high",242)
            plot.low=lo;plot.high=hi;plot.invalidate()
            image.mask(mask,lo,hi)
            val z=image.levels
            report.text=String.format(java.util.Locale.ROOT,"Low %.1f%%    High %.1f%%    Mean %.1f\nP05   %d      P50   %d      P95   %d",
                z.percent(0..lo),z.percent(hi..255),z.mean(),z.percentile(.05),z.percentile(.50),z.percentile(.95))
        }
        sync()
        if(mask==3)note("Blue → green → grey → amber → red follows rising display luma.")
        baseline?.let{note(String.format(java.util.Locale.ROOT,"Mean luma change   %+.1f / 255",image.levels.mean()-it),mint)}
        key(row(),if(baseline==null)"Pin mean for comparison" else "Clear comparison","pin"){
            baseline=if(baseline==null)image.levels.mean() else null;draw()
        }
        slider("Low threshold","low",12,0,60," / 255",::sync)
        slider("High threshold","high",242,200,255," / 255",::sync)
        note("Tap the image to read RGB. Sample again to refresh. The histogram uses display values, with square-root bar heights.")
    }
    private fun sound(){
        key(row(),"DU 100.5   ·   Recording & sound","desk98"){Desk98(a).show(1)}
        val s=feed.sound32
        title(if(feed.recording)"Recording levels" else "Most recent levels in this session")
        val chart=FieldPlot9732(a).apply{sound=s}
        body.addView(chart,-1,dp(116))
        val line=note("",white,14)
        val detail=note("",gold,14)
        val task=object:Runnable{
            override fun run(){
                if(!dialog.isShowing || tab!=3)return
                if(s!==feed.sound32){draw();return}
                chart.invalidate()
                val fresh=android.os.SystemClock.elapsedRealtime()-feed.peakAt<=1500
                line.text=when{
                    s.samples==0->"No levels yet. Record with audio enabled to collect microphone readings."
                    else->"Peak   ${FieldMath9732.db(s.ceiling)}    ·    Headroom   ${-s.ceiling} dB\n${s.samples} samples    ·    ${s.loud} high    ·    ${s.quiet*100/s.samples}% quiet"
                }
                detail.text=if(s.samples==0)"" else buildString{
                    appendLine("Longest quiet stretch    ${s.longest/1000.0}s")
                    if(s.firstRisk>=0)appendLine("First high reading    "+FieldMath9732.clock(s.firstRisk))
                    if(feed.recording)append(feed.pcm33?.label().orEmpty()+"   "+if(fresh && s.latest>=-80)"Now    "+FieldMath9732.db(s.latest) else "Waiting for audio")
                }
                detail.append("\n"+(if(feed.recording)feed.mic32+"    ·    " else "")+Review32.advice(s.ceiling,s.loud,s.quiet,s.samples))
                if(feed.recording)body.postDelayed(this,500)
            }
        }
        live=task;task.run()
        toggle(row(),"Live mic levels   ·   L / R on stereo inputs","meter")
        if(feed.recording){
            key(row(),"Mark this moment","mark"){toast(feed.mark()?.let{"Marked "+FieldMath9732.clock(it)}?:"Mark unavailable")}
        }else{
            key(row(),"Check input   ·   route, timing and 1 kHz","input35"){
                guard{(a as? androidx.activity.ComponentActivity)?.let{InputProbe35.choose(it)}}
            }
            key(row(),"Stereo mic test   ·   8 s","stereo"){guard{(a as? androidx.activity.ComponentActivity)?.let{Stereo32.open(it)}}}
            key(row(),"Measure round trip   ·   3 audible chirps","chirp33"){
                guard{
                    AlertDialog.Builder(a).setTitle("Check speaker to mic delay?")
                        .setMessage("Set a low media volume and place the output near the microphone. Take off headphones. Three short tones play through the current media route. No audio is saved.")
                        .setPositiveButton("Play tones"){_,_->guard{(a as? androidx.activity.ComponentActivity)?.let{Stereo32.open(it,true)}}}
                        .setNegativeButton("Cancel",null).show()
                }
            }
            key(row(),"Bluetooth input   ·   BLE signal","radio34"){guard{(a as? androidx.activity.ComponentActivity)?.let{Radio34.show(it)}}}
            title("Next take")
            slider("High level warning","risk",-2,-12,0," dBFS")
            slider("Quiet threshold","floor",-42,-60,-25," dBFS")
            key(row(),"Restore level thresholds","resetSound"){update("risk",-2);update("floor",-42);draw()}
        }
        title("Sound for delivery")
        val profile=store.read("soundPreset")
        key(row(),Review32.names[profile]+"   ·   Choose profile","profile"){
            pick("Sound profile",Review32.names,profile){i->
                store.set("soundPreset",i)
                listOf("cut","speech","gate").forEachIndexed{j,k->store.set(k,Review32.profiles[i][j])}
                draw()
            }
        }
        slider("Wind high-pass","cut",0,0,200," Hz")
        slider("Speech presence","speech",0,0,100)
        slider("Quiet noise attenuation","gate",0,0,95)
        toggle(row(),"Bypass processing on export","dry")
        note("These controls apply to new copies in Takes → Deliver. Compare with Play on the original. The acoustic check includes output and mic buffers. BLE readings depend on microphone support. Check the recorded sync report.")
        note("The graph holds up to 72 peak samples. High levels indicate clipping risk. No microphone runs for this panel.")
    }
    private fun form(title:String,pairs:List<Pair<String,String>>,commit:(List<String>)->Unit){
        val content=column().apply{setPadding(dp(14),dp(12),dp(14),dp(12));setBackgroundColor(0xff0b131f.toInt())}
        val inputs=pairs.mapIndexed{i,(label,initial)->
            content.addView(text(label,mint))
            EditText(a).apply{
                setText(initial);tag="fd32_input$i";setTextColor(white);setSingleLine()
                contentDescription=label
                filters=arrayOf(android.text.InputFilter.LengthFilter(96))
                if(label=="Seconds")inputType=android.text.InputType.TYPE_CLASS_NUMBER
                content.addView(this)
            }
        }
        val f=AlertDialog.Builder(a).setTitle(title).setView(ScrollView(a).apply{addView(content)})
            .setPositiveButton("Save",null).setNegativeButton("Cancel",null).show()
        f.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            val values=inputs.map{it.text.toString().trim()}
            for(i in pairs.indices){
                if(pairs[i].first=="Shot" && values[i].isBlank()){inputs[i].error="Name the shot";return@setOnClickListener}
                if(pairs[i].first=="Seconds" && (values[i].toIntOrNull()?:0) !in 1..3600){
                    inputs[i].error="Enter 1 to 3600 seconds";return@setOnClickListener
                }
            }
            f.dismiss();commit(values);draw()
        }
    }
    private var continuity:Pair<Bitmap,String>?=null
    private fun readings()=(a as? DevelopUgandaCameraActivity)?.studioReadings()?.entries?.take(6)?.joinToString("   ·   "){it.key+" "+it.value}?:feed.format40
    private fun plan(){
        val rows=store.list("shots")
        val pos=store.read("index").coerceIn(0,max(0,rows.lastIndex))
        title(store.text("project").ifBlank{"Shot plan"}+"    /    "+store.text("scene").ifBlank{store.page.name})
        val currentProject=store.list("takes").filter{it.optString("project")==store.text("project")}
        val done=rows.count{it.optBoolean("complete")}
        val ready=listOf(rows.isNotEmpty(),currentProject.isNotEmpty(),done>0&&done==rows.size,currentProject.any{it.optInt("rating")>0},currentProject.any{it.optString("id")==store.text("delivered")})
        val stages=listOf("Prepare","Shoot","Direct $done/${rows.size}","Review","Deliver")
        for(group in listOf(0..2,3..4)){
            val line=row()
            for(i in group)key(line,(if(ready[i])"✓ " else "")+stages[i],"phase$i",ready[i]){
                when(i){
                    0->AlertDialog.Builder(a).setTitle("Prepare").setMessage(Guidance95.resources(a)+"\n"+readings()+"\n"+store.active()?.optString("equipment").orEmpty()).setPositiveButton("Done",null).show()
                    1->dialog.dismiss()
                    2->scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
                    else->{
                        val last=currentProject.firstOrNull()
                        if(last==null)toast("Save a take for this project first")
                        else{tab=5;selected=last.optString("id");draw();scroll.scrollTo(0,0)
                            if(i==4)guard{delivery(last,Uri.parse(last.optString("uri")))}}
                    }
                }
            }
        }
        if(rows.isEmpty())key(row(),"Start from a production template","genre"){guard{
            pick("Choose the production",Crew32.genres,-1){i->
                form("Create a shot plan",listOf("Project" to Crew32.genres[i])){Crew32.start(store,i,it[0])}
            }
        }}
        val top=row()
        key(top,"Set slate","slateEdit"){guard{
            form("Production slate",listOf("Project" to store.text("project"),"Scene" to store.text("scene"),
                "Director" to store.text("director"),"Production notes" to store.text("production"))){
                store.put("project",it[0]);store.put("scene",it[1]);store.put("director",it[2]);store.put("production",it[3]);store.set("number",1)
            }
        }}
        fun edit(i:Int){
            val shot=rows.getOrNull(i)
            if(shot==null && rows.size>=60)return toast("This plan holds 60 shots")
            form(if(shot==null)"Add shot" else "Edit shot",listOf("Shot" to shot?.optString("title").orEmpty(),
                "Seconds" to (shot?.optInt("seconds")?:15).toString(),"Continuity cue" to shot?.optString("cue").orEmpty(),"Equipment" to shot?.optString("equipment").orEmpty())){
                val entry=shot?:JSONObject().put("key",java.util.UUID.randomUUID().toString())
                entry.put("title",it[0]).put("seconds",it[1].toInt()).put("cue",it[2]).put("equipment",it[3])
                if(shot==null)rows.add(entry)
                store.save("shots",rows)
            }
        }
        key(top,"Add shot","new"){guard{edit(-1)}}
        val opts=row()
        toggle(opts,"Slate timer","slate")
        toggle(opts,"Auto advance","advance")
        if(store.page==Cam19.MAIN)toggle(row(),"Link new Cinematic takes to this plan","linkCinema")
        if(rows.isEmpty()){
            note("Add your own shots or start with a three-shot sequence. The timer never stops recording.")
            key(row(),"Use a three-shot sequence","quick"){guard{
                for((i,name) in listOf("Wide establishing shot","Medium action","Detail cutaway").withIndex()){
                    rows.add(JSONObject().put("key",java.util.UUID.randomUUID().toString()).put("title",name)
                        .put("seconds",listOf(10,20,8)[i]).put("cue",listOf("Establish the location","Keep screen direction","Match the last movement")[i]))
                }
                store.save("shots",rows);store.set("index",0);store.set("number",1);draw()
            }}
            return
        }
        val current=rows[pos]
        note("Shot ${pos+1} of ${rows.size}    ·    Take ${store.read("number",1)}    ·    Total "+FieldMath9732.clock(rows.sumOf{it.optLong("seconds")}*1000),gold)
        note(current.optString("cue").ifBlank{"No continuity cue"},white)
        if(current.optString("equipment").isNotBlank())note("Equipment    "+current.optString("equipment"))
        val check=row()
        key(check,if(current.optBoolean("complete"))"Reopen shot" else "Mark complete","complete"){guard{
            current.put("complete",!current.optBoolean("complete"));store.save("shots",rows);draw()
        }}
        key(check,"Set reference","reference"){guard{sample()?.let{continuity=it to readings();draw()}}}
        if(currentProject.isNotEmpty())key(row(),"Reference a saved take","prior"){
            guard{
                pick("Choose a reference",currentProject.map{it.optString("scene")+"   "+it.optString("title")+"   T"+it.optInt("number")},-1){i->
                    val prior=currentProject[i]
                    Review32.io.execute{
                        val b=runCatching{Review32.reference(a,Uri.parse(prior.optString("uri")))}.getOrNull()
                        a.runOnUiThread{
                            if(dialog.isShowing&&tab==4){
                                if(b==null)toast("Cannot read a reference frame") else {
                                    continuity=b to (prior.optString("camera")+"   "+prior.optString("settings"));draw()
                                }
                            }
                        }
                    }
                }
            }
        }
        continuity?.let{(b,r)->
            val pair=row()
            pair.addView(ImageView(a).apply{setImageBitmap(b)},LinearLayout.LayoutParams(0,dp(96),1f))
            val right=ImageView(a);pair.addView(right,LinearLayout.LayoutParams(0,dp(96),1f))
            val changes=note("Reference kept until this desk closes")
            key(row(),"Compare current frame","continuity"){guard{
                sample()?.let{now->
                    right.setImageBitmap(now)
                    val v=Vision32.read(now);val before=Vision32.read(b)
                    changes.text="Luma change ${v.mean-before.mean}   ·   Mean pixel change ${v.change(before)}/255\nThen   $r\nNow   "+readings()
                }
            }}
        }
        val actions=row()
        key(actions,"Edit","edit"){guard{edit(pos)}}
        key(actions,"Move","move"){guard{
            pick("Move selected shot to",rows.indices.map{"${it+1}   "+rows[it].optString("title")},pos){
                rows.add(it,rows.removeAt(pos));store.set("index",it);store.save("shots",rows);draw()
            }
        }}
        key(actions,"Remove","remove"){guard{
            AlertDialog.Builder(a).setMessage("Remove this shot from the plan? Recordings stay in place.").setPositiveButton("Remove"){_,_->
                rows.removeAt(pos);store.save("shots",rows);store.set("index",min(pos,max(0,rows.lastIndex)));store.set("number",1);draw()
            }.setNegativeButton("Cancel",null).show()
        }}
        rows.forEachIndexed{i,s->
            key(row(),(if(s.optBoolean("complete"))"✓ " else "")+"${i+1}     ${s.optString("title")}    ·    ${s.optInt("seconds")} s","shot$i",i==pos){
                guard{if(i!=pos){store.set("index",i);store.set("number",1);draw()}}
            }
        }
        note("The timer stays in the preview. Auto advance selects the next shot after a successful video save.")
    }
    private fun send(label:String,value:String){
        guard{
            val out=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,value)}
            runCatching{a.startActivity(Intent.createChooser(out,label))}.onFailure{toast("No sharing app available")}
        }
    }
    private fun takes(){
        val source=store.list("takes")
        val t=source.find{it.optString("id")==selected}
        if(t!=null){detail(t);return}
        val opts=row()
        val labels=listOf("All","★ 4–5","Check sound","Scene")
        for(i in labels.indices)key(opts,labels[i],"filter$i",filter==i){filter=i;draw()}
        val shown=source.filter{when(filter){
            1->it.optInt("rating")>=4
            2->it.optInt("samples")==0 || it.optInt("high")>0 || it.optLong("longest")>=3000
            3->it.optString("scene")==store.text("scene") && it.optString("project")==store.text("project")
            else->true
        }}
        title("${shown.size} takes   /   "+FieldMath9732.clock(shown.sumOf{it.optLong("duration")}))
        if(shown.isEmpty()){note("No matching takes. This journal holds up to 40 new video saves per camera mode. Original files remain in their existing locations.");return}
        if(compare!=null)note("Choose another take to compare with "+compare!!.optString("title").ifBlank{"T"+compare!!.optInt("number")},gold)
        for((i,v) in shown.withIndex()){
            val label=v.optString("title").ifBlank{store.page.name}
            val date=android.text.format.DateFormat.format("dd MMM · HH:mm",v.optLong("at"))
            key(row(),"$label    /    T${v.optInt("number")}    ·    ${FieldMath9732.clock(v.optLong("duration"))}\n$date     ${v.optInt("rating")} / 5","take$i"){
                selected=v.optString("id");scroll.scrollTo(0,0);draw()
            }
        }
        key(row(),"Share selected list as text","report"){send("Take report",shown.joinToString("\n\n"){store.summary(it)})}
    }
    private fun detail(t:JSONObject){
        val uri=Uri.parse(t.optString("uri"))
        val top=row()
        key(top,"All takes","back"){selected=null;draw()}
        fun play(ms:Long)=guard{runCatching{IslandMarks.jump(a,uri,ms)}.onFailure{toast("Cannot open this recording")};Unit}
        key(top,"Play","play"){play(0)}
        title("Take report")
        note(store.summary(t),white)
        val file=note("Inspecting saved video…",gold).apply{tag="flow35_file"}
        ClarityExport.read(a,uri){result->
            if(file.isAttachedToWindow && file.text=="Inspecting saved video…")file.text=result?.let{it.summary+if(it.audio)" · audio track" else " · no audio track"}?:"File unavailable. Check the original location."
        }
        val review=row()
        key(review,"Timeline","timeline"){guard{a.startActivity(Intent(a,DevelopUgandaEditorActivity::class.java).putExtra("develop_uganda_edit_uri",uri.toString()))}}
        key(review,"Find highlight","highlight"){guard{
            file.text="Comparing sharpness, motion and audio…"
            Review32.io.execute{
                val best=runCatching{Review32.highlights(a,uri,t)}.getOrNull()
                a.runOnUiThread{if(file.isAttachedToWindow){
                    if(best.isNullOrEmpty())file.text="Could not sample this file" else{
                        file.text=best.first().second
                        pick("Highlight candidates",best.mapIndexed{i,(time,line)->"${i+1}   "+FieldMath9732.clock(time)+"\n"+line},-1){play(best[it].first)}
                    }
                }}
            }
        }}
        key(review,"Deliver","deliver"){guard{delivery(t,uri)}}
        key(row(),"Sync Studio   /   Review & repair","sync105"){guard{SyncDesk105(a,uri,t).show()}}
        key(row(),"Inspect timestamps and audio sync","sync"){guard{
            file.text="Inspecting tracks…"
            Review32.io.execute{
                val r=runCatching{Review32.report(a,uri,t.optInt("written34"))}.getOrDefault("Cannot read the audio and video timestamps")
                a.runOnUiThread{if(file.isAttachedToWindow)file.text=r}
            }
        }}
        val tools=row()
        key(tools,"Rate","rate"){pick("Take rating",(0..5).map{if(it==0)"Unrated" else "★".repeat(it)},t.optInt("rating")){
            t.put("rating",it);store.update(t);draw()
        }}
        key(tools,"Notes","notes"){form("Review note",listOf("Note" to t.optString("note"))){
            t.put("note",it.first());store.update(t)
        }}
        key(tools,"Compare","compare"){compare=t;selected=null;draw()}
        val ref=compare
        if(ref!=null && ref.optString("id")!=t.optString("id")){
            title("Reference")
            note(store.summary(ref))
            val delta=t.optLong("duration")-ref.optLong("duration")
            note(String.format(java.util.Locale.ROOT,"Duration   %+.2f s     Size   %+.1f MB",delta/1000.0,(t.optLong("bytes")-ref.optLong("bytes"))/1e6),mint)
            key(row(),"End comparison","unpin"){compare=null;draw()}
        }
        val first=t.optLong("riskTime",-1L)
        if(first>=0)key(row(),"Play from just before high audio   ·   "+FieldMath9732.clock(first),"riskJump"){play(max(0L,first-1500))}
        val list=t.optJSONArray("marks")
        val marks=(IslandMarks.read(a,uri)+(0 until (list?.length()?:0)).map{list!!.optLong(it)}).distinct().sorted()
        if(marks.isNotEmpty())key(row(),"Jump to marker    ·    ${marks.size}","jump"){
            pick("Marked moments",marks.map{FieldMath9732.clock(it)},-1){play(marks[it])}
        }
        key(row(),"Share report as text","send"){send("Take report",store.summary(t)+"\n"+file.text)}
    }
    private fun saveAs32(source:Uri){
        val owner=a as? androidx.activity.ComponentActivity?:return
        val resolver=a.contentResolver
        lateinit var picker:androidx.activity.result.ActivityResultLauncher<String>
        picker=owner.activityResultRegistry.register("deliver32_"+java.util.UUID.randomUUID(),
            androidx.activity.result.contract.ActivityResultContracts.CreateDocument("video/mp4")){target->
            picker.unregister()
            if(target!=null && target!=source)Review32.io.execute{
                val saved=runCatching{
                    resolver.openInputStream(source)!!.use{input->
                        resolver.openOutputStream(target,"w")!!.use{out->check(input.copyTo(out)>0)}
                    }
                }
                a.runOnUiThread{if(!a.isDestroyed)toast(if(saved.isSuccess)"Second copy saved" else "Copy failed. The first export is still in Movies.")}
            }
        }
        runCatching{picker.launch("DU_${System.currentTimeMillis()}.mp4")}.onFailure{picker.unregister();toast("Document picker unavailable")}
    }
    private fun delivery(t:JSONObject,uri:Uri){
        ClarityExport.read(a,uri){info->
            if(info==null){toast("Source unavailable");return@read}
            if(!dialog.isShowing||tab!=5||selected!=t.optString("id"))return@read
            fun showOptions(){
                body.removeAllViews();scroll.scrollTo(0,0)
                title("Deliver    /    "+info.summary)
                val estimate=note("",white)
                fun size(){estimate.text="About ${Review32.estimate(info.duration,store.read("mb",12),info.audio)} MB   ·   Movies / develop.uganda"}
                size()
                val opts=row()
                fun choice(r:LinearLayout,k:String,name:String,values:List<Int>){
                    val v=store.read(k).takeIf{it in values}?:0
                    val labels=values.map{if(it==0)"Source" else "$it"}
                    key(r,name+"   "+if(v==0)"Source" else "$v",k){
                        pick(name,labels,values.indexOf(v)){store.set(k,values[it]);showOptions()}
                    }
                }
                choice(opts,"height","Height",listOf(0,480,720,1080,1440,2160).filter{it<=info.h})
                choice(opts,"cap","FPS cap",listOf(0,24,25,30,50,60).filter{it<=info.fps})
                slider("Target bitrate","mb",12,2,80," Mb/s"){size()}
                fun switch(r:LinearLayout,k:String,labels:List<String>){
                    key(r,labels[store.read(k)],k){store.set(k,1-store.read(k));showOptions()}
                }
                val r=row()
                switch(r,"hevc",listOf("AVC","HEVC"))
                switch(r,"keep",listOf("SDR","Keep source range"))
                val depth=store.read("track33").coerceIn(0,3)
                val names=listOf("Off","Soft","Medium","Strong")
                if(!store.on("keep") && android.os.Build.VERSION.SDK_INT>=29){
                    key(row(),"Track people   ·   "+names[depth],"track33",depth>0){
                        pick("Background blur on SDR copy",names,depth){i->store.set("track33",i);showOptions()}
                    }
                    if(depth>0)note("Slower export. Frames without a confident person stay sharp.")
                }else note("People tracking requires SDR delivery and Android 10 or later.")
                switch(row(),"share",listOf("Save copy","Save and share"))
                note("Downscale and limit frame rate only. HDR preservation requires compatible hardware and encoding. Test a short clip first.")
                note(if(!info.audio)"Silent source" else if(store.on("dry"))"Original audio" else "Wind ${store.read("cut")} Hz   ·   Speech ${store.read("speech")}%   ·   Noise ${store.read("gate")}%")
                val out=row()
                key(out,"Back to take","detail"){draw()}
                key(out,"Export copy","render",true){guard{
                    runCatching{Review32.export(a,uri,store,info){output->
                        toast("Delivery saved")
                        store.put("delivered",t.optString("id"))
                        if(estimate.isAttachedToWindow){
                            val available=row()
                            key(available,"Play saved export","exported"){guard{IslandMarks.jump(a,output,0)}}
                            key(available,"Save another copy to…","exportAs"){guard{saveAs32(output)}}
                            scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
                        }
                    }}.onFailure{toast("Check storage and export settings")}
                }}
            }
            showOptions()
        }
    }
}
