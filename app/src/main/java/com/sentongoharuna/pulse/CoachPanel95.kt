package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import java.lang.ref.WeakReference
import java.util.WeakHashMap

internal object Walk95 {
    private val cinema=listOf("Camera","Exposure","Meter","Grade")
    private val glass=listOf("View","Style","Camera","Cards")
    private val progress=WeakHashMap<View,Int>()
    fun point(a:Activity,v:View){
        v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),false)
        val outline=GradientDrawable().apply{
            cornerRadius=a.dp76(20).toFloat()
            setStroke(a.dp76(3),mint76)
            setBounds(0,0,v.width,v.height)
        }
        v.overlay.add(outline)
        v.postDelayed({v.overlay.remove(outline)},4000)
        v.announceForAccessibility("Highlighted control")
    }
    fun running(root:View)=progress.containsKey(root)
    fun toggle(a:Activity,root:View){
        if(progress.remove(root)!=null){a.notice20("Walkthrough stopped");return}
        progress[root]=0
        advance(a,root)
    }
    fun advance(a:Activity,root:View,chosen:String=""){
        var n=progress[root]?:return
        if(Guidance95.busy(a)){progress.remove(root);return}
        val camera=a is Cinema94 && root===a.window.decorView
        val list=if(camera)cinema else glass
        if(chosen==list[n])n++
        if(n==list.size){
            progress.remove(root)
            a.notice20(if(camera)"Ready to compare looks. Check the original first." else "You found Cards. Cancel leaves the original settings intact.")
            return
        }
        progress[root]=n
        root.postDelayed({
            if(!root.isAttachedToWindow||progress[root]!=n)return@postDelayed
            val target=root.findViewWithTag<View>(if(camera)"cine94."+list[n] else "lens16.tab"+n)
            if(target==null||!target.isShown){progress.remove(root);return@postDelayed}
            point(a,target)
            a.notice20("${n+1} / 4    Tap "+list[n])
        },300)
    }
}

internal object CoachPanel95{
    var current=WeakReference<Dialog>(null)
        private set
    fun open(a:Activity,root:FrameLayout,initial:Int=0){
        if(Beacon95.blocked(a)||current.get()?.isShowing==true)return
        val g=Guidance95
        val key=g.key(a,root)
        val personal=g.privatePage(a)
        val p=g.prefs(a)
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val win=dialog.window?:return
        if(personal)win.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val surface=a.row76(true).apply{
            tag="coach95.panel";pad76(13,13)
            background=a.shape76(0xf40a1725.toInt(),0xff526b7f.toInt(),26)
        }
        val tabs=a.row76()
        val scroll=ScrollView(a).apply{isVerticalScrollBarEnabled=true}
        val body=a.row76(true)
        val head=a.row76().apply{gravity=Gravity.CENTER_VERTICAL}
        val titles=a.row76(true)
        val label=a.type76("",12,mint76,true).apply{letterSpacing=.1f}
        titles.add76(label,h=22)
        titles.add76(a.type76(key,21,ice76,true).apply{maxLines=2})
        head.add76(titles,0,-2,1f,6)
        fun action(text:String,id:String,fn:()->Unit)=a.btn76(text,fn).apply{
            tag="coach95."+id
            setTextColor(ice76);textSize=14f
            background=a.shape76(0x202a536a,line76,22)
            minHeight=a.dp76(48)
        }
        head.add76(action("×","close"){dialog.dismiss()}.apply{contentDescription="Close Live Coach";textSize=24f},48,48)
        surface.add76(head)
        surface.add76(tabs,m=2)
        scroll.addView(body,-1,-2)
        surface.add76(scroll,-1,0,1f)
        fun text(value:String,size:Int=15,c:Int=ice76,strong:Boolean=false)=a.type76(value,size,c,strong).apply{
            maxLines=30;setLineSpacing(0f,1.18f);pad76(6,5)
        }
        fun line(value:String,size:Int=15,c:Int=ice76,strong:Boolean=false)=body.add76(text(value,size,c,strong))
        fun section(value:String)=line(value.uppercase(java.util.Locale.ROOT),12,mint76,true)
        fun row(vararg buttons:View){
            val group=a.row76()
            buttons.forEach{group.add76(it,0,-2,1f,3)}
            body.add76(group)
        }
        fun exit(fn:()->Unit){dialog.dismiss();if(!a.isDestroyed && !a.isFinishing)fn()}
        fun confirm(title:String,info:String,fn:()->Unit){
            AlertDialog.Builder(a).setTitle(title).setMessage(info).setNegativeButton("Cancel",null)
                .setPositiveButton("Continue"){_,_->if(g.busy(a))a.notice20("Finish the call or recording first") else fn()}.show()
        }
        fun learn(query:String)=exit{Coach87.open(a,key,false,query)}
        var stage=if(key=="Workflow")g.stage(a) else p.getInt("stage",0).coerceIn(g.stages.indices)
        var paused=false
        var tab=initial
        var update:Runnable?=null
        lateinit var render:(Int)->Unit
        fun again(){
            val y=scroll.scrollY
            render(tab);scroll.post{scroll.scrollTo(0,y)}
        }
        fun choice(name:String,id:String,value:Boolean,fn:(Boolean)->Unit)=action(name+"   "+if(value)"On" else "Off",id){fn(!value);again()}.apply{
            if(value)setTextColor(mint76)
        }
        fun toggle(name:String,id:String,default:Boolean=true)=choice(name,id,p.getBoolean(id,default)){p.edit().putBoolean(id,it).apply()}
        fun slider(name:String,id:String,low:Int,high:Int,default:Int,unit:String){
            val start=p.getInt(id,default).coerceIn(low,high)
            val title=text("$name    $start$unit",14)
            body.add76(title)
            body.add76(SeekBar(a).apply{
                tag="coach95."+id;contentDescription=name;max=high-low;progress=start-low
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onStopTrackingTouch(v:SeekBar){}
                    override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){
                        if(user){title.text="$name    ${n+low}$unit";p.edit().putInt(id,n+low).apply()}
                    }
                })
            },h=48)
        }
        fun fix(t:Advice95){
            if(t.fix=="retry"){exit{LensGlass16.pane(a)?.retry()};return}
            if(a !is DevelopUgandaCameraActivity)return
            val now=a.v271CoachSnapshot()
            if(now.code!=t.fix){again();return}
            confirm(now.fixLabel,t.text){
                if(a.v271CoachSnapshot().code==t.fix)exit{a.v271ApplyCoachFix(t.fix)} else again()
            }
        }
        fun guidance(){
            val tips=g.analyse(a,key)
            val first=tips.firstOrNull()
            if(first!=null){
                section(if(first.priority>=2)"Needs attention" else "Next step")
                line(first.title,21,if(first.priority>=2)warm76 else ice76,true)
                line(first.text)
                val buttons=mutableListOf<View>()
                if(first.fix.isNotBlank()&&!g.busy(a))buttons.add(action(if(first.fix=="retry")"Retry preview" else "Review fix","fix"){fix(first)})
                buttons.add(action("Why?","why"){learn(first.lesson)})
                val target=if(first.target.isEmpty()||personal)null else root.findViewWithTag<View>(first.target)
                if(target!=null && target.isShown)buttons.add(action("Show me","point"){exit{Walk95.point(a,target)}})
                row(*buttons.toTypedArray())
            }
            section("Ask Live Coach")
            row(action("Ask or search","ask"){learn("")},action(if(g.busy(a))"Call & mic help" else "Hold ? to speak","speak"){
                if(g.busy(a))learn("microphone") else exit{Coach87.open(a,key,true)}
            })
            if(!personal){
                row(action("Explain controls","explain"){exit{LiveCoach.open(a,root)}},action("Compare looks","lab"){exit{Lab89.open(a)}})
                if(key=="Camera glass"||key=="Cinematic")row(action(if(Walk95.running(root))"Stop walkthrough" else "Walk me through four tabs","walk"){exit{Walk95.toggle(a,root)}})
            }else{
                line("Only connection and device status are checked. Chat text, names and numbers stay out of suggestions.",13,hint76)
                row(action("Call check","calls"){exit{Check88.open(a)}},action("Locked screen","ring"){learn("ringing")})
            }
            val resume=a.duSharedPreferences("coach87",0).getString("last88","").orEmpty()
            if(resume.isNotBlank())row(action("Resume   ·   "+resume,"resume"){learn(resume)})
            if(tips.size>1){
                section("Also check")
                tips.drop(1).forEachIndexed{i,t->
                    line(t.text,14,hint76)
                    row(action(t.title+"   ›","more"+i){learn(t.lesson)})
                }
            }
            line("Double tap ? for readings. Swipe down for style. Drag a floating ring to move it.",13,hint76)
        }
        fun check(){
            section(if(paused)"Paused readings" else "Live readings   /   4 s")
            val stats=text(g.metrics(a,key),15)
            body.add76(stats)
            val findings=text(g.analyse(a,key).joinToString("\n\n"){it.title+"   ·   "+it.text},14,hint76)
            if(!paused){
                update=object:Runnable{
                    override fun run(){
                        if(!dialog.isShowing || a.isDestroyed || a.isFinishing || tab!=1)return
                        if(win.decorView.hasWindowFocus()&&!Beacon95.blocked(a)){
                            stats.text=g.metrics(a,key)
                            findings.text=g.analyse(a,key).joinToString("\n\n"){it.title+"   ·   "+it.text}
                        }
                        surface.postDelayed(this,4000)
                    }
                }
                surface.postDelayed(checkNotNull(update),4000)
            }
            row(action(if(paused)"Resume" else "Pause","pause"){paused=!paused;again()},action("Refresh","refresh"){again()})
            if(a is DevelopUgandaCameraActivity && !g.busy(a))
                row(action("Test microphone   ·   1.4 s","mic"){
                    confirm("Check room sound","Stay quiet. DU measures microphone levels for 1.4 seconds and stores only the result."){exit{a.v272RunAudioTest()}}
                })
            if(!g.busy(a))row(action("Call check","calls"){exit{Check88.open(a)}})
            section("Recommendations")
            body.add76(findings)
        }
        fun tasks(){
            val names=g.stages
            fun set(n:Int){stage=n;p.edit().putInt("stage",n).apply();render(2)}
            row(action("‹  Back","prev"){set((stage+names.size-1)%names.size)},action("Next  ›","next"){set((stage+1)%names.size)})
            section(names[stage]+"   /   "+g.remaining(a,stage).size+" left")
            g.tasks[stage].forEachIndexed{i,item->
                val id="check/$stage/$i"
                body.add76(CheckBox(a).apply{
                    tag="coach95.task$i";text=item;textSize=16f;setTextColor(ice76);minHeight=a.dp76(49)
                    isChecked=p.getBoolean(id,false)
                    setOnCheckedChangeListener{_,on->p.edit().putBoolean(id,on).apply();again()}
                })
            }
            row(action("Learn this step","learn"){learn(names[stage])},action("Reset stage","resetStage"){
                val e=p.edit();g.tasks[stage].indices.forEach{e.remove("check/$stage/$it")};e.apply();again()
            })
            line("Tick each item after you verify it. DU keeps this checklist on your device.",13,hint76)
        }
        fun style(){
            val local="level/$key"
            fun next(id:String,n:Int){p.edit().putInt(id,(n+1)%g.levels.size).apply();again()}
            val global=p.getInt("level",2).coerceIn(0,4)
            section("How often to help")
            row(action("All   ·   "+g.levels[global],"level"){next("level",global)},action("Here   ·   "+if(p.contains(local))g.levels[g.level(a,key)] else "Inherit","local"){next(local,g.level(a,key))})
            line(listOf("Manual help only.","Show urgent issues only.","Show a steady dot for important checks.","Show checks and prioritise instrument readings.","Include setup and learning hints.")[g.level(a,key)],14,hint76)
            row(action("Inherit on this screen","inherit"){p.edit().remove(local).apply();again()})
            row(toggle("Tips","tips"),toggle("Island","island"))
            row(toggle("Haptic","haptic"),toggle("Smart search","model",false))
            section("Question mark")
            row(action("Ring colour","colour"){
                Spectrum18.open(a,"Live Coach",p.getInt("tint",0xffa8e6ff.toInt())){p.edit().putInt("tint",it).apply();again()}
            },action("Reset position","position"){p.edit().remove("position/$key").apply();again()})
            slider("Floating size","size",48,72,48," dp")
            slider("Ring width","line",5,30,10," × 0.1 dp")
            slider("Fill","fill",0,100,0,"%")
            row(action("Restore Coach appearance and tips","reset"){
                val e=p.edit()
                p.all.keys.filter{it.startsWith("position/")||it.startsWith("level/")||it in setOf("tint","fill","size","line","level","tips","island","haptic","model")}.forEach{e.remove(it)}
                e.apply();again()
            })
            line("These changes leave the camera and Workflow appearance untouched.",13,hint76)
        }
        render={n->
            update?.let{surface.removeCallbacks(it)};update=null
            tab=n;body.removeAllViews();tabs.removeAllViews()
            label.text="LIVE COACH    /    "+g.levels[g.level(a,key)].uppercase(java.util.Locale.ROOT)
            listOf("Guide","Check","Tasks","Style").forEachIndexed{i,name->
                tabs.add76(action(name,"tab$i"){render(i)}.apply{
                    if(n==i){setTextColor(mint76);background=a.shape76(0x3329ba99,mint76,23)}
                    isSelected=i==n
                },0,48,1f,2)
            }
            when(tab){1->check();2->tasks();3->style();else->guidance()}
            scroll.scrollTo(0,0)
        }
        dialog.setContentView(surface)
        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        win.setDimAmount(.22f)
        val base=a.window.decorView
        fun fit(){
            val w=base.width.takeIf{it>0}?:base.resources.displayMetrics.widthPixels
            val h=base.height.takeIf{it>0}?:base.resources.displayMetrics.heightPixels
            win.setLayout((w*.94f).toInt().coerceAtMost(a.dp76(530)),(h*.78f).toInt())
        }
        val sizeListener=View.OnLayoutChangeListener{_,l,t,r,b,ol,ot,oright,ob->if(r-l!=oright-ol||b-t!=ob-ot)fit()}
        base.addOnLayoutChangeListener(sizeListener)
        dialog.setOnDismissListener{
            base.removeOnLayoutChangeListener(sizeListener)
            update?.let{surface.removeCallbacks(it)}
            if(current.get()===dialog)current.clear()
        }
        render(if(initial==0 && g.level(a,key)==3)1 else initial)
        current=WeakReference(dialog)
        dialog.show()
        fit()
    }
}
