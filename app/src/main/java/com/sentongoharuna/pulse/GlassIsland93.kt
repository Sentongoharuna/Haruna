package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.text.format.DateUtils
import android.view.*
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import kotlin.math.abs

/** A touchable, in-app control centre. No overlay permission or background service. */
internal object GlassIsland93 {
    private val levels=GlassProfile93.options.getValue("level").labels
    fun badge(v:TextView,a:Activity,name:String){
        val sw=Glass93.ink(a)
        v.setTextColor(sw.text)
        v.setCompoundDrawablesWithIntrinsicBounds(android.graphics.drawable.GradientDrawable().apply{
            shape=android.graphics.drawable.GradientDrawable.OVAL
            setColor(sw.accent);setSize(a.dp76(9),a.dp76(9))
        },null,null,null)
        v.compoundDrawablePadding=a.dp76(8)
        v.contentDescription="$name. Tap to open DU Island. Hold for Appearance"
        v.setOnLongClickListener{GlassStudio93.open(a);true}
    }

    fun attach(v:TextView,a:Activity,name:String){
        v.background=Island89.header(a)
        v.pad76(12,5)
        v.minHeight=a.dp76(48)
        v.setOnClickListener{WorkflowTouch.action(it);Island89.open(a,name)}
        v.setOnLongClickListener{GlassStudio93.open(a);true}
        if(Build.VERSION.SDK_INT>=30)v.stateDescription="Open DU Island"
    }
    private class Track(c:Context):View(c){
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=c.dp76(2).toFloat();strokeCap=Paint.Cap.ROUND}
        var value=-1
        override fun onDraw(canvas:Canvas){
            val x=pen.strokeWidth
            pen.color=Glass93.ink(context).edge;canvas.drawLine(x,x,width-x,x,pen)
            if(value>0){pen.color=Glass93.ink(context).accent;canvas.drawLine(x,x,x+(width-2*x)*value/100f,x,pen)}
        }
    }
    private data class Line(val text:String,val progress:Int=-1)
    private fun read(a:Activity):List<Line>{
        val call=IslandAppCallState
        val sample=SignalLights.read(a)
        val lines=mutableListOf<Line>()
        val sections=List(4){mutableListOf<Line>()}
        if(call.stage==IslandAppCallState.Stage.RINGING)lines+=Line("Incoming DU call")
        for((warning,_)in sample.flags(false,1))sections[0]+=Line(warning)
        if(ModeFaces.session()!=null)sections[2]+=Line("Camera session active")
        if(call.stage==IslandAppCallState.Stage.ACTIVE){
            val time=DateUtils.formatElapsedTime(((System.currentTimeMillis()-call.startedAt)/1000).coerceAtLeast(0))
            sections[1]+=Line("DU call  ·  "+time+"  ·  "+if(call.muted)"Muted" else call.audioRoute)
            if(call.quality90.isNotBlank())sections[1]+=Line(call.quality90.take(90))
        }
        if(call.stage==IslandAppCallState.Stage.CONNECTING)sections[1]+=Line("Connecting call")
        val page=DevelopUgandaModeProfiles.selected(a).page
        val list=DevelopUgandaDeliveryQueue.items(a)
        IslandActivityCentre.lines(page,IslandOptions(WorkflowSetup.prefs(a),page),list).forEach{entry->
            sections[3]+=Line(entry,Regex("""(\d{1,3})%""").find(entry)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0,100)?:-1)
        }
        for(i in Order09.order(Glass93.get(a,"rank")))lines.addAll(sections[i])
        lines+=Line(Pulse87.route(a)+"  ·  "+sample.power+" battery")
        lines+=Line(sample.space+" free  ·  Heat "+sample.thermal)
        return lines
    }
    fun open(a:Activity,screen:String){
        if(a.isFinishing||a.isDestroyed||a.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true)return
        Island89.current.get()?.dismiss()
        val p=Glass93.config(a)
        val sw=Glass93.ink(a)
        val textSize=14
        val gap=listOf(4,7,2)[p.getValue("spacing")]
        var level=p.getValue("level")
        var index=0
        var data=read(a)
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root=a.row76(true).apply{background=Finish11.surface(a,radius=28);pad76(12,10)}
        fun label(t:String,large:Boolean=false)=a.type76(t,if(large)textSize+2 else textSize,if(large)sw.text else sw.accent,true)
            .apply{maxLines=4;pad76(4,5)}
        val rail=a.row76().apply{background=Glass93.panel(a,24);pad76(6,0)}
        val status=label("",true).apply{minHeight=a.dp76(54);tag="glass93.status"}
        status.isFocusable=true
        status.accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_NONE
        status.setOnLongClickListener{dialog.dismiss();GlassStudio93.open(a);true}
        val track=Track(a)
        val body=a.row76(true)
        val scroll=ScrollView(a).apply{addView(body)}
        val art=listOf(40,50,32)[p.getValue("icons")]
        rail.add76(GuideArt87(a,"network"),art,art)
        rail.add76(status,0,-2,1f)
        rail.add76(a.btn76("×"){dialog.dismiss()}.apply{contentDescription="Close DU Island"},48,48)
        root.add76(rail);root.add76(track,h=5)
        val controls=a.row76()
        root.add76(controls)
        root.add76(scroll,-1,-2)
        val rows=label("")
        val wave=Wave76(a)
        fun display(){
            index=index.coerceIn(0,data.lastIndex)
            val selected=data[index]
            status.text=selected.text
            status.contentDescription=selected.text+". Change Island size. Hold for appearance"
            track.visibility=if(selected.progress<0)View.GONE else View.VISIBLE
            track.value=selected.progress;track.invalidate()
            rows.maxLines=if(level>=3)16 else 4
            rows.text=data.filterIndexed{i,_->index!=i}.joinToString("\n"){it.text}
            wave.visibility=if(IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE)View.VISIBLE else View.GONE
        }
        fun cycle(by:Int){index=(index+by+data.size)%data.size;display()}
        fun jump(dest:String){a.startActivity(DeskWidget86.launch(a,dest))}
        val cam=DevelopUgandaModeProfiles.selected(a).page
        val routes=linkedMapOf<String,()->Unit>(
            "Appearance" to {GlassStudio93.open(a)},
            "Call check" to {Check88.open(a)},
            "Cinematic" to {Cinema94.open(a)},
            "Private camera" to {Private103Activity.open(a)},
            "Film" to {Cinema94.open(a,true)},
            "Messages" to {jump("home")},"DU calls" to {jump("calls")},
            "Contacts" to {jump("contacts")},"Dialler" to {jump("keypad")},
            "Transfers" to {jump("files")},"Meetings" to {jump("meetings")},
            "Connection lab" to {jump("network")},"DU log" to {jump("log")},
            "Move account" to {jump("move")},"Live Coach" to {Coach87.open(a,screen)},
            "Record budget" to {ProductionRunSheet.show(a)},
            "Monitor" to {Field58.show(a,cam)},
            "Review takes" to {ReviewSource.open(a)},
            "Delivery queue" to {a.startActivity(Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))},
            "Picture clarity" to {Clarity.prepare(a)},
            "Shot match" to {ReviewSource.open(a,inspectMatch=true)},
            "Frame check" to {ReviewSource.open(a,inspectFrame=true)},
            "Spot colour" to {ReviewSource.open(a,inspectColour=true)},
            "Island setup" to {IslandDesk.open(a,cam)},
            "Widgets" to {jump("tools")},
            "Phone settings" to {jump("settings")},
            "Permissions" to {permissions(a)},
            "Activity history" to {History93.show(a)},
            "Focus assistant" to {FieldFocusAssistant.settings(a){}},
            "Framing guides" to {ReviewSource.open(a,inspectGuides=true)},
            "Interface Studio" to {InterfaceStudio(a){}.show()},
            "Camera settings" to {CameraSwitches(a,cam).show(a,changed={})},
            "Saved workflows" to {WorkflowSetup.setups(a){}},
            "Storage settings" to {a.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))}
        )
        val stages=listOf(
            "Plan the shoot" to listOf("Saved workflows","Record budget"),
            "Prepare the camera" to listOf("Private camera","Camera settings","Focus assistant"),
            "Set the frame" to listOf("Framing guides","Frame check"),
            "Monitor a take" to listOf("Monitor","Picture clarity"),
            "Compare shots" to listOf("Shot match","Spot colour"),
            "Review selects" to listOf("Review takes","Activity history"),
            "Check connectivity" to listOf("Connection lab","Permissions"),
            "Deliver" to listOf("Delivery queue","Transfers")
        )
        fun go(name:String){
            if(a.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true){dialog.dismiss();return}
            dialog.dismiss()
            try{routes.getValue(name)()}catch(_:ActivityNotFoundException){a.info76("Unavailable","This device does not offer that settings screen.")}
        }
        routes["Production"]= {
            a.pick76("Production",stages.mapIndexed{i,pair->"${i+1}    ${pair.first}"}){i->
                val (title,choices)=stages[i]
                a.pick76(title,choices){j->go(choices[j])}
            }
        }
        fun draw(){
            controls.removeAllViews();body.removeAllViews()
            val mode=levels[level]
            fun key(s:String,hint:String,w:Int=48,run:()->Unit){
                controls.add76(a.btn76(s,run).apply{contentDescription=hint},w,48,if(w==0)1f else 0f,2)
            }
            key("‹","Previous activity"){cycle(-1)}
            key(mode,"Select expansion level. Current view "+mode,0){
                a.pick76("Island view",levels){level=it;draw()}
            }
            key("›","Next activity"){cycle(1)}
            key(if(level==4)"−" else "+","Change Island size"){level=(level+1)%5;draw()}
            if(level>=1){
                body.add76(wave,h=40)
                body.add76(rows)
                if(IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE){
                    body.add76(a.btn76("Return to call"){dialog.dismiss();jump("active")},m=gap)
                    body.add76(a.btn76("Toggle mute"){IslandAppCallState.toggleMute()},m=gap)
                }
            }
            if(level>=2){
                val search=EditText(a).apply{
                    hint="Search DU tools";setHintTextColor(hint76);setTextColor(ice76);minHeight=a.dp76(48)
                    isSingleLine=true;pad76(14,4);background=Glass93.panel(a);tag="glass93.search"
                }
                val results=a.row76(true)
                fun populate(filter:String){
                    results.removeAllViews()
                    val keys=routes.keys.take(when(level){2->8;3->16;else->routes.size})
                        .filter{it.contains(filter.trim(),ignoreCase=true)}
                    if(keys.isEmpty())results.add76(label("No tools found"))
                    val columns=if(a.resources.configuration.fontScale>1.25f||a.resources.configuration.screenWidthDp<340)1 else 2
                    for(pair in keys.chunked(columns)){
                        val line=a.row76()
                        for(name in pair)line.add76(a.btn76(name){go(name)}.apply{
                            tag="glass93.tool."+name
                            minHeight=a.dp76(50);maxLines=3
                        },0,-2,1f,gap)
                        results.add76(line)
                    }
                    Finish09.finish(results)
                }
                if(level==4){body.add76(search,m=gap);search.doAfterTextChanged{populate(it.toString())}}
                body.add76(results);populate("")
            }
            display()
            Finish09.finish(root)
            if(dialog.isShowing&&Island89.motion(a)){
                body.alpha=.65f;body.animate().alpha(1f).setDuration(if(p["pace"]==1)100 else 210).start()
            }
        }
        status.setOnClickListener{level=(level+1)%5;draw()}
        val gesture=GestureDetector(a,object:GestureDetector.SimpleOnGestureListener(){
            override fun onDown(e:MotionEvent)=true
            override fun onSingleTapConfirmed(e:MotionEvent)=status.performClick()
            override fun onDoubleTap(e:MotionEvent):Boolean{
                go(GlassProfile93.options.getValue("double").labels[p.getValue("double")]);return true
            }
            override fun onLongPress(e:MotionEvent){go("Appearance")}
            override fun onFling(e:MotionEvent?,end:MotionEvent,x:Float,y:Float):Boolean{
                if(e==null)return false
                if(abs(end.x-e.x)>a.dp76(32)&&abs(x)>abs(y))cycle(if(x<0)1 else -1)
                else if(abs(end.y-e.y)>a.dp76(28)){level=GlassProfile93.clampLevel(level+if(y<0)-1 else 1);draw()}
                return true
            }
        })
        status.setOnTouchListener{_,e->gesture.onTouchEvent(e)}
        dialog.setContentView(root)
        val w=requireNotNull(dialog.window)
        w.setBackgroundDrawableResource(android.R.color.transparent)
        w.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        w.setGravity(listOf(Gravity.BOTTOM,Gravity.TOP,Gravity.CENTER_VERTICAL)[p.getValue("anchor")] or
            listOf(Gravity.CENTER_HORIZONTAL,Gravity.LEFT,Gravity.RIGHT)[p.getValue("reach")])
        draw();dialog.show()
        Island89.current=java.lang.ref.WeakReference(dialog)
        w.setLayout(minOf(a.dp76(listOf(480,354,680)[p.getValue("size")]),a.resources.displayMetrics.widthPixels-a.dp76(14)),-2)
        Glass93.blur(a,w)
        var lastBudget=-1
        fun optics(){
            if(!root.isAttachedToWindow)return
            lastBudget=Glass93.budget(a)
            root.background=Finish09.island(a,root)
        }
        root.addOnLayoutChangeListener{_,l,t,r,b,pl,pt,pr,pb->if(l!=pl||t!=pt||r!=pr||b!=pb)optics()}
        root.post{optics()}
        val tick=object:Runnable{
            override fun run(){
                if(!dialog.isShowing||a.isDestroyed)return
                if(a.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true){dialog.dismiss();return}
                if(Glass93.budget(a)!=lastBudget)optics()
                val old=data.first().text
                if(Glass93.budget(a)==2)w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                data=read(a)
                if(data.first().text!=old&&data.first().text.startsWith("Incoming"))index=0
                display()
                root.postDelayed(this,if(Glass93.budget(a)==2)4000 else 1750)
            }
        }
        dialog.setOnDismissListener{root.removeCallbacks(tick)}
        root.postDelayed(tick,1600)
    }
    private fun permissions(a:Activity){
        val names=mutableListOf("CAMERA","RECORD_AUDIO","READ_CONTACTS","READ_PHONE_STATE")
        if(Build.VERSION.SDK_INT>=31)names.add("BLUETOOTH_CONNECT")
        if(Build.VERSION.SDK_INT>=33)names.add("POST_NOTIFICATIONS")
        val summary=names.joinToString("\n"){n->
            n.lowercase().replace('_',' ')+"   ·   "+if(a.checkSelfPermission("android.permission."+n)==0)"allowed" else "off"
        }
        AlertDialog.Builder(a).setTitle("DU access").setMessage(summary+"\n\n"+Check88.details(a))
            .setPositiveButton("App settings"){_,_->a.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+a.packageName)))}
            .setNeutralButton("Call check"){_,_->Check88.open(a)}.setNegativeButton("Close",null).show()
    }
}
