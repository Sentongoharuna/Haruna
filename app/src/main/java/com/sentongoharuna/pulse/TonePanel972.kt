package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.*

/** A non-dimming sheet over the current preview. File operations use Android's document picker. */
internal class TonePanel972(
    private val a:Activity, start:Map<String,Int>, private val lens:String?,
    private val source:()->Bitmap?, private val live:((MonitorCube942?,Float)->Unit)?,
    private val result:(Map<String,Int>?,MonitorCube942?)->Unit
){
    private val prefs=a.duSharedPreferences("du.curves972",0)
    private val root=a.findViewById<FrameLayout>(android.R.id.content)
    private val panel=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;tag="tone972.panel";isClickable=true}
    private val main=Handler(Looper.getMainLooper())
    private val graph=Graph()
    private val caption=TextView(a)
    private val badge=TextView(a)
    private val toolbar=LinearLayout(a)
    private val strength=SeekBar(a)
    private var channel=0
    private var selected=0
    private var split=0f
    private var linked=false
    private var visible=14
    private var p=Tone972.base().apply{putAll(start)}
    private val undo=mutableListOf<Map<String,Int>>()
    private val redo=mutableListOf<Map<String,Int>>()
    private var table:MonitorCube942?=null
    private var built:Map<String,Int>?=null
    private var saved:((Uri)->Unit)?=null
    private var size=prefs.getInt("size",205)
    private val worker=Executors.newSingleThreadExecutor()
    private val colours=intArrayOf(Color.WHITE,0xffff717b.toInt(),0xff50eab5.toInt(),0xff60bcff.toInt())
    private val mint=0xff7de6d4.toInt()
    private val gold=0xffffcc84.toInt()
    private var held=false
    @Volatile private var revision=0
    private var job=false
    private var accepting=false
    private var closed=false

    private var still:Bitmap?=null
    private var after:Bitmap?=null
    private var previewMode=live==null
    private val preview=Sample()
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density).roundToInt()
    private fun n(k:String)=p.getValue(k)
    private fun toast(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    private fun choose(title:String,items:List<String>,fn:(Int)->Unit){
        AlertDialog.Builder(a).setTitle(title).setItems(items.toTypedArray()){_,i->fn(i)}.show()
    }
    private fun enter(title:String,text:String,fn:(String)->Unit){
        val box=EditText(a).apply{setText(text);selectAll();isSingleLine=true}
        AlertDialog.Builder(a).setTitle(title).setView(box).setPositiveButton("Apply"){_,_->
            runCatching{fn(box.text.toString().trim())}.onFailure{toast("Check the value and try again")}
        }.setNegativeButton("Cancel",null).show()
    }
    private fun ring(fill:Int,border:Int)=GradientDrawable().apply{
        setColor(fill);cornerRadius=dp(20).toFloat();setStroke(dp(1),border)
    }
    private fun chip(text:String,colour:Int=Color.WHITE,fn:()->Unit)=TextView(a).apply{
        this.text=text;gravity=Gravity.CENTER;textSize=13f;setTextColor(colour)
        setPadding(dp(11),0,dp(11),0);minWidth=dp(42);isSingleLine=true
        background=ring(0x50121d26,0x907999aa.toInt())
        setOnClickListener{if(!accepting)fn()}
        tag="tone972.$text"
    }
    private fun LinearLayout.cell(v:View,weight:Float=0f,h:Int=41){
        addView(v,LinearLayout.LayoutParams(if(weight>0)0 else -2,dp(h),weight).apply{setMargins(dp(2),dp(1),dp(2),dp(1))})
    }
    private fun strip(line:LinearLayout){
        panel.addView(HorizontalScrollView(a).apply{isHorizontalScrollBarEnabled=false;addView(line)},-1,-2)
    }
    private var page983=0
    private var wheel983=0
    private var bank983=0
    private var param983="Exposure"
    private var target983="Rotate"
    private var isolated983=false
    private var builtMask983=-1
    private val mask983 get()=if(isolated983 && page983==3 && !accepting)bank983 else -1
    private val group983 get()=Colour983.slot(bank983)
    private fun value983(k:String)=Colour983.get(p,k)
    private fun set983(k:String,value:Int)=Colour983.put(p,k,value)
    private fun control983()=when(page983){
        1->"W$wheel983.Level"
        2->param983
        else->group983+target983
    }
    private fun assign983(value:Int){
        if(accepting)return
        if(page983==3)set983(group983+"Enabled",1)
        set983(control983(),value);refresh()
    }
    private val pad983=Pad983(a,::remember){x,y->
        if(!accepting){
            if(page983==1){set983("W$wheel983.X",x);set983("W$wheel983.Y",y)}
            else{set983(group983+"Hue",x);set983(group983+"Enabled",1)}
            refresh()
        }
    }
    private val deck983=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;visibility=View.GONE;tag="tone972.controls983"}
    private val modes983=LinearLayout(a)
    private val extras983=LinearLayout(a)
    private val scale983=SeekBar(a)
    private val field983=chip("",mint){chooseControl983()}
    private val bankLabel983=chip("",mint){
        choose("Twelve colour selections",(0..11).map{i->
            val s=Colour983.slot(i)
            "${i+1}   ·   "+value983(s+"Hue")+"°     "+if(value983(s+"Enabled")==1)"On" else "Off"
        }){bank983=it;page983(3)}
    }
    private fun chooseControl983(){
        when(page983){
            1->choose("Lift, gamma, gain, offset and log ranges",Colour983.wheels){wheel983=it;page983(1)}
            2->{
                val list=Colour983.primaries+Colour983.curves
                choose("Primary adjustments",list.map{it+"    "+format983(it)}){param983=list[it];page983(2)}
            }
            3->choose("Selected colour",Colour983.secondary){target983=Colour983.secondary[it];page983(3)}
        }
    }
    private fun format983(k:String):String{
        val v=value983(k)
        return when(k.substringAfter('.')){
            "Exposure"->String.format(java.util.Locale.US,"%+.2f stops",v*.01)
            "Hue","Width","Rotate"->"$v°"
            else->"$v"
        }
    }
    private fun setup983(){
        val strip983=HorizontalScrollView(a).apply{addView(modes983);isHorizontalScrollBarEnabled=false}
        deck983.addView(strip983,-1,-2)
        pad983.tag="tone972.pad983"
        deck983.addView(pad983,LinearLayout.LayoutParams(-1,0,1f))
        val step=LinearLayout(a)
        fun bump(d:Int){
            val key=control983()
            remember();assign983((value983(key)+d).coerceIn(Colour983.range(key)))
        }
        step.cell(chip("−"){bump(-1)})
        step.cell(scale983,1f)
        step.cell(chip("+"){bump(1)})
        step.cell(chip("Zero"){change{
            if(page983==1)for(axis in listOf("X","Y","Level"))p.remove(Colour983.prefix+"W$wheel983."+axis)
            else p.remove(Colour983.prefix+control983())
        }})
        deck983.addView(step,-1,-2)
        scale983.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(s:SeekBar){remember()}
            override fun onStopTrackingTouch(s:SeekBar){}
            override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){
                if(user)assign983(Colour983.range(control983()).first+n)
            }
        })
        panel.addView(deck983,-1,dp(260))
    }
    private fun page983(value:Int){
        if(value!=3)isolated983=false
        if(value!=0)split=0f
        page983=value
        extras983.visibility=if(value==0)View.VISIBLE else View.GONE
        (extras983.parent?.parent as? HorizontalScrollView)?.scrollTo(0,0)
        (toolbar.parent as? HorizontalScrollView)?.scrollTo(0,0)
        graph.visibility=if(value==0)View.VISIBLE else View.GONE
        deck983.visibility=if(value in 1..3)View.VISIBLE else View.GONE
        sheet985.visibility=if(value==4)View.VISIBLE else View.GONE
        channels()
        if(value in 1..3){
            modes983.removeAllViews()
            (modes983.parent as? HorizontalScrollView)?.scrollTo(0,0)
            pad983.visibility=if(value==2)View.GONE else View.VISIBLE
            pad983.wheel=value==1
            if(value==3)modes983.cell(bankLabel983)
            modes983.cell(field983)
            if(value==1){
                modes983.cell(chip("Log ranges"){param983="Shadow end";page983(2)})
                modes983.cell(chip("X / Y"){
                    val k="W$wheel983."
                    enter("Wheel X, Y  ·  −100 to 100",value983(k+"X").toString()+", "+value983(k+"Y")){s->
                        val xy=s.split(',').map{it.trim().toInt()}
                        require(xy.size==2&&xy.all{it in -100..100})
                        change{set983(k+"X",xy[0]);set983(k+"Y",xy[1])}
                    }
                })
            }
            if(value==2){
                modes983.cell(chip("Light → Sat"){param983="Dark sat";page983(2)})
                modes983.cell(chip("Sat → Sat"){param983="Muted sat";page983(2)})
            }
            if(value==3){
                modes983.cell(chip("Pick",gold){split=0f;sample()})
                modes983.cell(chip(if(isolated983)"All colours" else "Isolate",gold){isolated983=!isolated983;page983(3)})
                modes983.cell(chip("On / Off"){
                    change{val k=group983+"Enabled";set983(k,1-value983(k))}
                })
                modes983.cell(chip("Clear slot"){change{p.keys.removeAll{it.startsWith(Colour983.prefix+group983)}}})
            }
            modes983.cell(chip("Next"){
                when(value){
                    1->wheel983=(wheel983+1)%7
                    2->{val list=Colour983.primaries+Colour983.curves;param983=list[(list.indexOf(param983)+1)%list.size]}
                    3->bank983=(bank983+1)%12
                }
                page983(value)
            })
        }
        layout();refresh()
    }
    private fun labels983(){
        val key=control983()
        val range=Colour983.range(key)
        scale983.max=range.last-range.first;scale983.progress=value983(key)-range.first
        val label=when(page983){1->Colour983.wheels[wheel983];2->param983;else->target983}
        field983.text=label+"  ▾"
        scale983.contentDescription=label+" "+format983(key)
        badge.text=(if(accepting)"Applying…" else if(isolated983)"Isolate · Preview" else "DU Colour  ·  "+n("Amount")+"%")
        if(page983==1){
            pad983.u=value983("W$wheel983.X");pad983.v=value983("W$wheel983.Y")
            caption.text="$label  ·  X ${pad983.u}   Y ${pad983.v}   Level ${format983(key)}"
            pad983.contentDescription="$label wheel. Drag to tint or choose X / Y."
        }else if(page983==2){
            caption.text=label+"    /    "+format983(key)
        }else{
            bankLabel983.text="${bank983+1} / 12 ▾"
            pad983.u=value983(group983+"Hue")
            pad983.widthHue=value983(group983+"Width");pad983.feather=value983(group983+"Softness")
            pad983.contentDescription="Spectrum. Selected ${pad983.u} degrees"
            caption.text=(if(value983(group983+"Enabled")==1)"On" else "Off")+"   ·   ${pad983.u}°    /    $label  "+format983(key)
        }
        pad983.invalidate()
    }
    private fun pick983(rgb:List<Int>){
        val input=DoubleArray(3){rgb[it]/255.0}
        // Sample the same pre-selection colour as the compiled transform.
        val before=p.filterKeys{!Colour983.isBand(it)}.toMutableMap()
        before["Amount"]=100
        Tone972.Engine(before).map(input)
        if(input.max()-input.min()<.015)return toast("Choose a more colourful area")
        val h=Paint943.hue(input[0],input[1],input[2]).roundToInt()%360
        change{set983(group983+"Hue",h);set983(group983+"Enabled",1)}
        if(live!=null && Build.VERSION.SDK_INT>=33){previewMode=false;root.removeView(preview)}
    }
    private val bank985=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val sheet985=ScrollView(a).apply{addView(bank985)}
    private var last985=-1
    private val bars985=linkedMapOf<String,Pair<TextView,SeekBar>>()
    private fun choose985(){
        choose("DU Signature · select a print",Signature985.looks.map{it.name+"  ·  "+it.note}){id->
            change{Signature985.select(p,id)}
        }
    }
    private fun labels985(){
        val id=Signature985.index(p)
        val look=Signature985.looks[id]
        badge.text=if(accepting)"Applying…" else "SIGNATURE   /   "+n("Amount")+"%"
        caption.text=look.note
        if(last985!=id){
            last985=id;bank985.removeAllViews();bars985.clear();sheet985.scrollTo(0,0)
            if(id==0){
                for(i in 1..10)bank985.addView(chip(Signature985.looks[i].name,mint){
                    change{Signature985.select(p,i)}
                },-1,dp(46))
            }else{
                for(key in Signature985.controls.take(if(id==10)9 else 6)){
                    val range=Signature985.range(key)
                    val label=TextView(a).apply{textSize=12f;setTextColor(Color.WHITE);gravity=Gravity.CENTER}
                    val slider=SeekBar(a).apply{
                        max=range.last-range.first;contentDescription=key
                        setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                            override fun onStartTrackingTouch(s:SeekBar){remember()}
                            override fun onStopTrackingTouch(s:SeekBar){}
                            override fun onProgressChanged(s:SeekBar,v:Int,user:Boolean){
                                if(user&&!accepting){p[Signature985.prefix+key]=v+range.first;refresh()}
                            }
                        })
                    }
                    bars985[key]=label to slider
                    bank985.addView(LinearLayout(a).apply{
                        addView(label,dp(130),dp(44));cell(slider,1f,44)
                    },-1,-2)
                }
                bank985.cell(chip("Reset this print",gold){change{Signature985.select(p,id)}})
            }
            channels()
        }
        for((key,views) in bars985){
            val n=Signature985.value(p,key)
            views.first.text="$key  $n"
            views.second.progress=n-Signature985.range(key).first
        }
    }
    fun show(page:Int=0){
        panel.setPadding(dp(4),dp(4),dp(4),dp(4))
        val bar=LinearLayout(a)
        bar.cell(chip("×"){close(false)})
        badge.apply{
            setTextColor(mint);textSize=12f;gravity=Gravity.CENTER
            setOnTouchListener(object:View.OnTouchListener{
                var sx=0f;var sy=0f
                override fun onTouch(v:View,e:MotionEvent):Boolean{
                    if(e.actionMasked==0){sx=e.rawX-panel.x;sy=e.rawY-panel.y}
                    if(e.actionMasked==2)move(e.rawX-sx,e.rawY-sy)
                    return true
                }
            })
        }
        bar.cell(badge,1f)
        bar.cell(chip("?",gold){coach()})
        bar.cell(chip("Apply",mint){accepting=true;refresh()})
        panel.addView(bar,-1,-2)
        strip(toolbar)
        caption.apply{gravity=Gravity.CENTER;setTextColor(gold);textSize=12f;isSingleLine=true}
        panel.addView(caption,-1,dp(22))
        graph.tag="tone972.graph";graph.contentDescription="Drag a point. Double tap to delete."
        panel.addView(graph,-1,dp(176))
        setup983()
        panel.addView(sheet985,-1,dp(204))
        val levels=LinearLayout(a)
        levels.cell(chip("Undo"){history(undo,redo)})
        levels.cell(strength,1f)
        levels.cell(chip("Redo"){history(redo,undo)})
        panel.addView(levels,-1,-2)
        strength.contentDescription="Overall grade strength"
        strength.max=100
        strength.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(s:SeekBar){remember()}
            override fun onStopTrackingTouch(s:SeekBar){refresh()}
            override fun onProgressChanged(s:SeekBar,value:Int,user:Boolean){if(user){p["Amount"]=value;refresh()}}
        })
        val tools=LinearLayout(a)
        tools.cell(chip("Signature",gold){page983(4)})
        tools.addView(extras983)
        extras983.cell(chip("Wheels",mint){page983(1)})
        extras983.cell(chip("Primary",mint){page983(2)})
        extras983.cell(chip("Selective",mint){page983(3)})
        tools.cell(chip("Looks",gold){presets()})
        tools.cell(chip("Shape"){shape()})
        tools.cell(chip("Colour"){colour()})
        tools.cell(chip("LUTs"){luts()})
        tools.cell(chip("Pick"){sample()})
        tools.cell(chip("Library"){library()})
        tools.cell(chip("Glass"){appearance()})
        tools.cell(chip("Speed"){
            choose("Editor preview · export unchanged",listOf("Eco","Balanced","Maximum quality")){i->
                prefs.edit().putInt("speed",i).apply()
                if(previewMode)sample()
            }
        })
        tools.cell(chip("Point lock"){val id=Tone972.key(channel,selected)
            if(!locked.remove(id)){
                if(selected !in Tone972.knots(p,channel))return@chip toast("Select a point")
                locked.add(id)
            }
            labels()
        })
        tools.cell(chip("Smooth"){change{
            val points=Tone972.knots(p,channel).toList()
            for((prev,point,next) in points.windowed(3)){
                val y=prev.second+(next.second-prev.second)*(point.first-prev.first).toDouble()/(next.first-prev.first)
                setIfFree(point.first,((point.second+y)/2).roundToInt())
            }
        }})
        tools.cell(chip("Mark curve A"){reference32=p.toMap();toast("Edit the curve, then choose Blend A → B")})
        tools.cell(chip("Blend A → B"){
            val from=reference32?:return@chip toast("Mark curve A first")
            adjust("Current channel   ·   Mix toward edit",0..100,50){mix->
                change{for((x,y) in Tone972.morph(from,p,channel,mix))setIfFree(x,y)}
            }
        })
        tools.cell(chip("Reset all"){replace(Tone972.base())})
        strip(tools)
        root.addView(panel,FrameLayout.LayoutParams(-1,-2))
        panel.post{
            if(closed)return@post
            layout()
            if(previewMode||Build.VERSION.SDK_INT<33)sample()
        }
        page983(page)
    }
    private fun move(x:Float,y:Float){
        panel.x=x.coerceIn(0f,max(0,root.width-panel.width).toFloat())
        panel.y=y.coerceIn(0f,max(0,root.height-panel.height).toFloat())
    }
    private fun layout(){
        val w=min(root.width,dp(if(page983==0)max(336,size+65) else 380))
        val h=min(dp(size),max(dp(74),root.height-dp(255)))
        sheet985.layoutParams=sheet985.layoutParams.apply{height=min(dp(280),max(dp(90),root.height-dp(239)))}
        graph.layoutParams=graph.layoutParams.apply{height=h}
        deck983.layoutParams=deck983.layoutParams.apply{
            height=if(page983==2)dp(86) else min(dp(if(page983==1)max(size,280) else 182),max(dp(112),root.height-dp(232)))
        }
        panel.layoutParams=panel.layoutParams.apply{width=w}
        panel.background=ring(Color.argb((100-prefs.getInt("clear",34))*255/100,8,18,27),0x997790a3.toInt())
        panel.post{
            if(closed)return@post
            move((root.width-panel.width).toFloat(),(root.height-panel.height-dp(42)).toFloat())
            if(previewMode)placePreview()
        }
    }
    private fun channels(){
        toolbar.removeAllViews()
        val hold=chip("Hold A/B"){}
        hold.setOnTouchListener{_,e->
            held=e.actionMasked!=MotionEvent.ACTION_UP&&e.actionMasked!=MotionEvent.ACTION_CANCEL
            display();true
        }
        if(page983==4){
            toolbar.cell(chip((Signature985.label(p)?:"Choose look")+" ▾",mint){choose985()})
            toolbar.cell(hold)
            toolbar.cell(chip("Curves"){page983(0)})
            toolbar.cell(chip("Off"){change{Signature985.select(p,0)}})
            return
        }
        if(page983!=0){
            toolbar.cell(chip("Curves"){page983(0)})
            toolbar.cell(chip("Wheels",if(page983==1)mint else Color.WHITE){page983(1)})
            toolbar.cell(chip("Primary",if(page983==2)mint else Color.WHITE){page983(2)})
            toolbar.cell(chip("Selective",if(page983==3)mint else Color.WHITE){page983(3)})
            toolbar.cell(hold)
            return
        }
        toolbar.cell(hold)
        toolbar.cell(chip("Wipe"){adjust("Original on left",0..100,(split*100).roundToInt()){split=it/100f;display()}})
        toolbar.cell(chip(Tone972.channels[channel],mint){
            choose("Curve",Tone972.channels){channel=it;selected=0;channels();labels()}
        })
        toolbar.cell(chip("X / Y"){exact()})
        toolbar.cell(chip("Delete"){delete()})
        toolbar.cell(chip("Reset curve"){change{p.keys.removeAll{it.startsWith("p$channel.")}}})
        toolbar.cell(chip(if(linked)"RGB linked" else "Link RGB"){linked=!linked;channels()})
        toolbar.cell(chip("Show RGB"){
            val items=arrayOf("Red","Green","Blue")
            AlertDialog.Builder(a).setTitle("Show curves").setMultiChoiceItems(items,BooleanArray(3){visible and (2 shl it)!=0}){_,i,_->
                visible=visible xor (2 shl i);graph.invalidate()
            }.show()
        })
        toolbar.cell(chip("Resize"){choose("Graph size",listOf("Compact","Medium","Expanded","Full")){resize(listOf(125,205,300,900)[it])}})
    }
    private fun resize(v:Int){size=v;prefs.edit().putInt("size",v).apply();layout()}
    private fun remember(){
        if(undo.lastOrNull()!=p){undo.add(p.toMap());if(undo.size>32)undo.removeAt(0)}
        redo.clear()
    }
    private fun history(src:MutableList<Map<String,Int>>,dst:MutableList<Map<String,Int>>){
        if(src.isEmpty())return
        dst.add(p.toMap());p=src.removeAt(src.lastIndex).toMutableMap();refresh()
    }
    private fun change(fn:()->Unit){remember();fn();refresh()}
    private fun replace(next:Map<String,Int>){change{locked.clear();p=next.toMutableMap();selected=0;channel=0;channels()}}
    private fun affected()=if(linked&&channel in 1..3)1..3 else channel..channel
    private val locked=mutableSetOf<String>()
    private var reference32:Map<String,Int>?=null
    private fun fixed(c:Int,x:Int)=Tone972.key(c,x) in locked ||
        c in 5..7 && (x==0||x==255) && Tone972.key(c,255-x) in locked
    private fun setIfFree(x:Int,y:Int){
        if(fixed(channel,x))return
        p[Tone972.key(channel,x)]=y
        if(channel in 5..7&&(x==0||x==255))p[Tone972.key(channel,255-x)]=y
    }
    private fun set(x:Int,y:Int,old:Int?){
        if(affected().any{fixed(it,x) || old!=null&&fixed(it,old)})return
        for(c in affected()){
            if(old!=null&&old!=x)p.remove(Tone972.key(c,old))
            p[Tone972.key(c,x)]=y
            if(c in 5..7&&(x==0||x==255))p[Tone972.key(c,255-x)]=y
        }
        selected=x
    }
    private fun delete(){if(affected().any{fixed(it,selected)})return toast("Unlock the point first");change{for(c in affected()){
        p.remove(Tone972.key(c,selected))
        if(c in 5..7&&(selected==0||selected==255))p.remove(Tone972.key(c,255-selected))
    }}}
    private fun exact(){
        val y=Tone972.table(p,channel)[selected].roundToInt()
        enter("Input, output · 0–255","$selected, $y"){raw->
            val pair=raw.split(',').map{it.trim().toInt()}
            require(pair.size==2&&pair.all{it in 0..255})
            change{set(pair.first(),pair.last(),selected.takeUnless{it==0||it==255})}
        }
    }
    private fun labels(){
        if(page983==4)return labels985()
        if(page983!=0)return labels983()
        badge.text=if(accepting)"Applying…" else "DU "+Tone972.names[n("Preset")]+"  ·  "+n("Amount")+"%"
        val y=Tone972.table(p,channel)[selected].roundToInt()
        caption.text=(if(fixed(channel,selected))"Locked   " else "")+Tone972.channels[channel]+"    /    IN  $selected     OUT  $y"+if(channel>=5)"    ·    128 neutral" else ""
        graph.invalidate()
    }
    private fun refresh(){
        strength.progress=n("Amount");labels()
        revision++
        if(built==p&&table!=null && builtMask983==mask983){
            main.removeCallbacks(bake);display();if(accepting)close(true)
        }else if(!job&&!main.hasMessages(983)){
            val msg=Message.obtain(main,bake);msg.what=983
            main.sendMessageDelayed(msg,if(accepting)0 else listOf(135L,44L,16L)[prefs.getInt("speed",1)])
        }
    }
    private val bake=object:Runnable{
        override fun run(){
            if(job||closed)return
            val snapshot=p.toMap();val ticket=revision;val mask=mask983;job=true
            worker.execute{
                val next=runCatching{MonitorCube942(0,100,0,Tone972.Engine(snapshot,mask))}
                main.post{
                    job=false
                    if(!closed&&!a.isDestroyed){
                        if(ticket!=revision){
                            if(!accepting && next.isSuccess && mask==mask983 && (built!=p||builtMask983!=mask983)){
                                table=next.getOrThrow();built=snapshot;builtMask983=mask;display()
                            }
                            if(built!=p||builtMask983!=mask983||accepting)main.post(this)
                            return@post
                        }
                        if(next.isFailure){accepting=false;toast("Unable to build this grade")}
                        else{
                            table=next.getOrThrow();built=snapshot;builtMask983=mask;display()
                            if(accepting)close(true)
                        }
                    }
                }
            }
        }
    }
    private fun display(){
        if(closed)return
        live?.invoke(if(held)null else table,split)
        if(previewMode)drawSample()
    }
    fun dispose(){closed=true;main.removeCallbacks(bake);worker.shutdown()}
    internal fun close(commit:Boolean){
        if(closed)return
        if(commit && builtMask983>=0)return
        dispose()
        root.removeView(panel);root.removeView(preview)
        result(if(commit)p.toMap() else null,if(commit)table else null)
    }
    private fun adjust(title:String,range:IntRange,value:Int,save:(Int)->Unit){
        val s=SeekBar(a).apply{max=range.last-range.first;progress=value-range.first}
        val d=AlertDialog.Builder(a).setTitle("$title   $value").setView(s).setNegativeButton("Cancel",null)
            .setPositiveButton("Apply"){_,_->save(s.progress+range.first)}.create()
        s.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(v:SeekBar){}
            override fun onStopTrackingTouch(v:SeekBar){}
            override fun onProgressChanged(v:SeekBar,i:Int,b:Boolean){d.setTitle("$title   ${i+range.first}")}
        })
        d.show()
    }
    private fun parameters(title:String,keys:List<String>){
        choose(title,keys.map{it+"    "+n(it)}){i->
            val key=keys[i]
            adjust(key,Tone972.limits(key),n(key)){change{p[key]=it}}
        }
    }
    fun selectPreset(i:Int){
        val next=Tone972.preset(i)
        for((k,v)in p)if(k.startsWith(Signature985.prefix)||k.startsWith(Colour983.prefix)||k.startsWith("lut")||k in listOf("Stock","Mix","Look B","Blend","Before","Cube A","Cube B"))next[k]=v
        replace(next)
    }
    private fun presets(){
        choose("DU Cinema",Tone972.names.map{"DU $it"}){i->
            selectPreset(i)
        }
    }
    private fun shape()=parameters("Contrast controls",listOf("Contrast","Pivot","Black","White","Toe","Shoulder","Shadow","Middle","Mono","Red weight","Green weight","Blue weight"))
    private fun colour(){
        choose("Selective colour",listOf("Manual range","Golden foliage","Forest","Deep sky","Skin protection","Warm / teal")){i->
            when(i){
                0->parameters("Select by hue",listOf("Hue","Width","Shift","Colour","Light"))
                4->parameters("Protect warm skin tones",listOf("Skin"))
                5->parameters("Split tone",listOf("Warm","Teal"))
                else->change{
                    val row=listOf(intArrayOf(100,74,-60,18,6),intArrayOf(113,61,15,-26,-15),intArrayOf(210,45,6,20,-24))[i-1]
                    listOf("Hue","Width","Shift","Colour","Light").forEachIndexed{j,k->p[k]=row[j]}
                }
            }
        }
    }
    private fun luts(){
        choose("Rec.709 creative pipeline",listOf("Stock · "+Prism942.names[n("Stock")],"Second · "+Prism942.names[n("Look B")],
            "Mix and blend",if(n("Before")==0)"Stock first" else "Curves first","Load cube A","Load cube B","Cube strengths","Export 33³ cube")){i->
            when(i){
                0,1->choose("Choose a look",Prism942.names){id->change{p[if(i==0)"Stock" else "Look B"]=id;if(i==1)p["Blend"]=50}}
                2->parameters("Stock strengths",listOf("Mix","Blend"))
                3->change{p["Before"]=1-n("Before")}
                4,5->read(if(i==4)'A' else 'B')
                6->parameters("Loaded cubes · 17³ preview tables","AB".filter{p.containsKey("lut$it.0")}.map{"Cube $it"}.ifEmpty{return@choose toast("Load a cube first")})
                else->write(true)
            }
        }
    }
    private fun library(){
        val list=prefs.all.keys.filter{it.startsWith("grade.")}.sortedWith(compareBy({!prefs.getBoolean("fav.$it",false)},{it}))
        val menu=mutableListOf("Save as…","Import grade","Export grade")
        if(lens!=null)menu.addAll(listOf("Remember for this lens","Forget lens grade"))
        choose("Grade library",menu+list.map{(if(prefs.getBoolean("fav.$it",false))"★  " else "")+it.drop(6)}){i->
            when(menu.getOrNull(i)){
                menu[0]->saveName(Tone972.encode(p))
                menu[1]->read(null)
                menu[2]->write(false)
                "Remember for this lens"->prefs.edit().putString(lens,Tone972.encode(p)).apply()
                "Forget lens grade"->prefs.edit().remove(lens).apply()
                else->{
                    val k=list[i-menu.size]
                    val data=prefs.getString(k,null)?:return@choose
                    choose(k.drop(6),listOf("Use","Toggle favourite","Rename","Duplicate","Delete")){j->
                        when(j){
                            0->runCatching{replace(Tone972.decode(data))}.onFailure{toast("Invalid preset")}
                            1->prefs.edit().putBoolean("fav.$k",!prefs.getBoolean("fav.$k",false)).apply()
                            2->saveName(data,k)
                            3->saveName(data)
                            4->AlertDialog.Builder(a).setTitle("Delete "+k.drop(6)+"?").setPositiveButton("Delete"){_,_->prefs.edit().remove(k).remove("fav.$k").apply()}.setNegativeButton("Cancel",null).show()
                        }
                    }
                }
            }
        }
    }
    private fun saveName(data:String,old:String?=null){
        enter("New preset name",""){s->
            require(s.length in 1..50&&!prefs.contains("grade.$s"))
            val e=prefs.edit().putString("grade.$s",data)
            if(old!=null)e.putBoolean("fav.grade.$s",prefs.getBoolean("fav.$old",false)).remove(old).remove("fav.$old")
            e.apply()
        }
    }
    private fun document(write:Boolean,filename:String="",fn:(Uri)->Unit){
        if((a as? Cinema94)?.rig?.rolling==true)return toast("Finish the take before opening Files")
        saved=fn
        val intent=Intent(if(write)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(if(write)"application/octet-stream" else "*/*")
        if(write)intent.putExtra(Intent.EXTRA_TITLE,filename)
        runCatching{a.startActivityForResult(intent,972)}.onFailure{saved=null;toast("Files unavailable")}
    }
    fun receive(req:Int,code:Int,data:Intent?):Boolean{
        if(req!=972)return false
        val fn=saved;saved=null
        if(code==Activity.RESULT_OK&&data?.data?.scheme=="content"&&!closed)fn?.invoke(data.data!!)
        return true
    }
    private fun read(slot:Char?)=document(false){u->
        worker.execute{
            val incoming=runCatching{
                val temp=File.createTempFile("curve",".tmp",a.cacheDir)
                try{
                    a.contentResolver.openInputStream(u)!!.use{input->temp.outputStream().use{out->
                        val buffer=ByteArray(16384);var total=0
                        while(true){
                            val len=input.read(buffer);if(len<0)break
                            total+=len;require(total<=if(slot==null)350000 else 24000000)
                            out.write(buffer,0,len)
                        }
                    }}
                    if(slot==null)Tone972.decode(temp.readText()) else Tone972.readCube(temp,slot)
                }finally{temp.delete()}
            }
            main.post{if(!closed)incoming.onSuccess{next->
                if(slot==null)replace(next) else {
                    change{p.putAll(next);p["Cube $slot"]=100}
                    toast("Loaded creative cube $slot · resampled to 17³")
                }
            }.onFailure{toast("Choose a DU grade or valid full-range 3D cube")}}
        }
    }
    private fun write(cube:Boolean){
        if(cube&&Signature985.index(p)>0)toast("Colour only. Save JSON for Signature grain and diffusion.")
        val state=p.toMap()
        document(true,if(cube)"DU-972.cube" else "DU-972.json"){u->
            worker.execute{
                val ok=runCatching{
                    val f=File.createTempFile("du972",".tmp",a.cacheDir)
                    try{
                        if(cube)Paint943.write(f,33,Tone972.Engine(state)::map)else f.writeText(Tone972.encode(state))
                        a.contentResolver.openOutputStream(u,"wt")!!.use{out->f.inputStream().use{it.copyTo(out)}}
                    }finally{f.delete()}
                }.isSuccess
                main.post{if(!a.isDestroyed)toast(if(ok)"Grade saved" else "Could not save grade")}
            }
        }
    }
    private fun appearance(){
        choose("Panel only",listOf("Transparency","Graph background blur","Curve colour","Grid colour","Point colour","Restore appearance")){i->
            val k=listOf("clear","blur","curve","grid","point","reset")[i]
            when(i){
                0,1->adjust(k,if(i==0)1..100 else 0..100,prefs.getInt(k,if(i==0)34 else 0)){
                    prefs.edit().putInt(k,it).apply();layout();graph.invalidate()
                    if(i==1&&it>0)sample()
                }
                5->{val e=prefs.edit();for(key in listOf("clear","blur","curve","grid","point","size"))e.remove(key);e.apply();resize(205);graph.invalidate()}
                else->enter("Colour · #RRGGBB","#79E6CE"){s->require(s.matches(Regex("#[A-Fa-f0-9]{6}")));prefs.edit().putInt(k,Color.parseColor(s)).apply();graph.invalidate()}
            }
        }
    }
    private fun sample(){
        val b=source()?:return toast("Wait for the source image")
        val f=min(1f,listOf(320f,540f,1080f)[prefs.getInt("speed",1)]/max(b.width,b.height))
        if(b.isRecycled)return toast("Select the source again")
        after=null
        still=Bitmap.createScaledBitmap(b,max(1,(b.width*f).toInt()),max(1,(b.height*f).toInt()),true).copy(Bitmap.Config.ARGB_8888,false)
        previewMode=true;placePreview();drawSample()
        if(live!=null)toast("Tap the sample to pick a colour. Long press to hide.")
    }
    private fun placePreview(){
        val floating=(a as? Studio943)?.desk986==true
        val side=root.width-panel.width
        val w=if(!floating&&side>=dp(168))side else root.width
        val h=if(floating||side>=dp(168))root.height else max(dp(65),root.height-panel.height-dp(42))
        if(preview.parent==null)root.addView(preview,root.indexOfChild(panel),FrameLayout.LayoutParams(w,h))
        else preview.layoutParams=FrameLayout.LayoutParams(w,h)
    }
    @Volatile private var lastTable:MonitorCube942?=null
    private var lastSample:Bitmap?=null
    private var gpu986=false
    private fun drawSample(){
        preview.invalidate()
        val b=still?:return
        val lut=table?:return
        if(Build.VERSION.SDK_INT>=33&&a is Studio943&&preview.isHardwareAccelerated){
            val effect=if(held||split!=0f)null else runCatching{lut.effect()}.getOrNull()
            preview.setRenderEffect(effect)
            gpu986=effect!=null
            if(gpu986||held){preview.invalidate();return}
        }
        if(b===lastSample&&lastTable===lut)return
        lastTable=lut;lastSample=b
        worker.execute{
            if(lastTable!==lut)return@execute
            val pixels=IntArray(b.width*b.height);b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
            for(i in pixels.indices)pixels[i]=lut.pixel(pixels[i])
            lut.signature?.spatial(pixels,b.width)
            val graded=Bitmap.createBitmap(pixels,b.width,b.height,Bitmap.Config.ARGB_8888)
            main.post{if(!closed&&lut===lastTable&&b===lastSample){after=graded;preview.invalidate();graph.invalidate()}}
        }
    }
    private inner class Sample:View(a){
        val box=RectF()
        val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        override fun onDraw(c:Canvas){
            val b=still?:return
            c.drawColor(0xff071118.toInt())
            val s=min(width.toFloat()/b.width,height.toFloat()/b.height)
            val dx=(width-s*b.width)/2;val dy=(height-s*b.height)/2
            box.set(dx,dy,width-dx,height-dy)
            c.drawBitmap(b,null,box,pen)
            if(!held&&!gpu986){
                c.save();val x=box.left+box.width()*split;c.clipRect(x,box.top,box.right,box.bottom)
                after?.let{c.drawBitmap(it,null,box,pen)};c.restore()
                if(split>0){pen.color=Color.WHITE;c.drawLine(x,box.top,x,box.bottom,pen)}
            }
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            val b=still?:return true
            if(e.actionMasked==MotionEvent.ACTION_MOVE&&split>0){split=((e.x-box.left)/box.width()).coerceIn(.001f,1f);display()}
            if(e.actionMasked==MotionEvent.ACTION_UP){
                if(e.eventTime-e.downTime>500&&split==0f){previewMode=false;root.removeView(this)}
                else if(box.contains(e.x,e.y)&&split==0f){
                    val pixel=b.getPixel(((e.x-box.left)*b.width/box.width()).toInt().coerceIn(0,b.width-1),
                        ((e.y-box.top)*b.height/box.height()).toInt().coerceIn(0,b.height-1))
                    val rgb=listOf(Color.red(pixel),Color.green(pixel),Color.blue(pixel))
                    if(page983==3){pick983(rgb);return true}
                    val hue=Paint943.hue(rgb[0].toDouble(),rgb[1].toDouble(),rgb[2].toDouble()).toInt()
                    choose("RGB "+rgb.joinToString(" / "),listOf("Select hue $hue°","Balance this neutral","Select curve input")){i->
                        when(i){
                            0->change{p["Hue"]=hue}
                            1->if(rgb.any{it !in 12..242})toast("Select an unclipped neutral patch") else change{
                                for(j in 0..2)p[Tone972.key(j+1,rgb[j])]=rgb.average().roundToInt()
                            }
                            else->{selected=when(channel){in 1..3->rgb[channel-1];in 5..7->hue*255/360;9->rgb.max()-rgb.min();else->(.2126*rgb[0]+.7152*rgb[1]+.0722*rgb[2]).roundToInt()};labels()}
                        }
                    }
                }
            }
            return true
        }
    }
    private fun coach(){
        val b=after?:source()
        var dark=0;var high=0;var total=0;var shadows=0
        var fine=0;var patches=0;var clipped=0
        fun luma(pixel:Int)=(54*Color.red(pixel)+183*Color.green(pixel)+19*Color.blue(pixel)) shr 8
        if(b!=null&&!b.isRecycled&&(Build.VERSION.SDK_INT<26||b.config!=Bitmap.Config.HARDWARE)){
            for(y in 0 until b.height step max(1,b.height/40))for(x in 0 until b.width step max(1,b.width/40)){
                val rgb=b.getPixel(x,y)
                val g=(.2126*Color.red(rgb)+.7152*Color.green(rgb)+.0722*Color.blue(rgb)).toInt()
                if(g<6)dark++
                if(g>249)high++
                if(maxOf(Color.red(rgb),Color.green(rgb),Color.blue(rgb))>=254)clipped++
                if(g<55){
                    shadows++
                    if(x>0&&x<b.width-1&&y>0&&y<b.height-1){
                        val left=luma(b.getPixel(x-1,y));val right=luma(b.getPixel(x+1,y))
                        val up=luma(b.getPixel(x,y-1));val below=luma(b.getPixel(x,y+1))
                        if(abs(left-right)<9&&abs(up-below)<9){
                            patches++
                            if(abs(g-(left+right+up+below)/4)>5)fine++
                        }
                    }
                }
                total++
            }
        }
        val tip=when{
            total==0->"Tap Pick for a sample."
            high*20>total->"Bright areas approach clipping. Try Shoulder 40. Already clipped detail cannot be recovered."
            dark*20>total->"Some shadows are almost black. Try Shadow +12 and check for noise before lifting more."
            patches>=32&&fine*7>patches->"Fine variation in dark patches may be texture or noise. Compare at full size before lifting shadows."
            clipped*20>total->"One or more colour channels reach the ceiling. Check the RGB histogram and lower the affected curve."
            shadows*2>total->"Dark frame. Compare DU Luxury Portrait with the original before committing."
            else->"Try DU Autumn Cinema. Inspect faces and use Skin to reduce warm colour shifts."
        }
        val role=when(selected){in 0..63->"shadows";in 64..175->"midtones";else->"highlights"}
        val help=if(channel<5)"Raise this point to brighten the $role in "+Tone972.channels[channel]+"." else "128 is neutral. Drag above it to increase the selected adjustment."
        val numbers=if(total==0)"" else "Sample · ${100*dark/total}% near black · ${100*high/total}% near white · ${100*clipped/total}% at a channel limit\n"
        val lesson=when{
            p[Tone972.key(0,45)]!=25->"1. Master → X / Y. Enter 45, 25 to deepen shadows."
            p[Tone972.key(0,0)]!=11->"2. Master → X / Y. Enter 0, 11 for faded blacks."
            p[Tone972.key(0,255)]!=237->"3. Master → X / Y. Enter 255, 237 to soften white."
            p[Tone972.key(0,128)]!=128->"4. Master → X / Y. Anchor 128, 128 to hold the midtones."
            p[Tone972.key(0,191)]!=209->"5. Master → X / Y. Enter 191, 209 for brighter upper tones."
            else->"Curve complete. Hold A/B, then save your version in Library."
        }
        AlertDialog.Builder(a).setTitle("Live Coach · Tone curves")
            .setMessage("$help\n\n$numbers$tip\n\nAutumn practice\n$lesson\n\nDrag the title to move. Pinch to resize. Double tap a point to remove it. Long press a sample to hide it.")
            .setNeutralButton("Try Autumn"){_,_->selectPreset(1)}
            .setPositiveButton("Continue",null).show()
    }
    private inner class Graph:View(a){
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        private val pad=dp(11).toFloat()
        private fun x(u:Int)=pad+u*(width-2*pad)/255
        private fun y(v:Double)=height-pad-(v*(height-2*pad)/255).toFloat()
        private fun input(px:Float)=((px-pad)*255/(width-2*pad)).roundToInt().coerceIn(0,255)
        private fun output(py:Float)=((height-pad-py)*255/(height-2*pad)).roundToInt().coerceIn(0,255)
        private val backdrop=Paint(Paint.FILTER_BITMAP_FLAG).apply{alpha=95}
        private var reduced:Bitmap?=null
        private var prior:Bitmap?=null
        private var blurRadius=0
        override fun onDraw(c:Canvas){
            val blur=prefs.getInt("blur",0)
            val frame=after
            if(blur>0&&frame!=null){
                if(prior!==frame||blurRadius!=blur){
                    reduced=Bitmap.createScaledBitmap(frame,max(2,240/blur),max(2,160/blur),true)
                    prior=frame;blurRadius=blur
                }
                c.drawBitmap(reduced!!,null,Rect(0,0,width,height),backdrop)
            }
            pen.color=prefs.getInt("grid",0x657fa1b1)
            pen.strokeWidth=dp(1).toFloat()
            for(i in 0..4){
                val q=i*255/4
                c.drawLine(x(q),pad,x(q),height-pad,pen)
                c.drawLine(pad,y(q.toDouble()),width-pad,y(q.toDouble()),pen)
            }
            if(channel<5)c.drawLine(pad,height-pad,width-pad,pad,pen)
            else c.drawLine(pad,y(128.0),width-pad,y(128.0),pen)
            pen.style=Paint.Style.STROKE
            for(i in (if(channel<5)(1..3).filter{it!=channel&&visible and (1 shl it)!=0} else emptyList())+channel){
                val path=Path();val table=Tone972.table(p,i)
                path.moveTo(x(0),y(table[0]))
                for(u in 1..255)path.lineTo(x(u),y(table[u]))
                pen.color=if(i==channel)prefs.getInt("curve",colours.getOrElse(i){mint}) else colours[i]
                pen.alpha=if(i==channel)255 else 108
                pen.strokeWidth=if(i==channel)dp(2).toFloat() else dp(1).toFloat()
                c.drawPath(path,pen)
            }
            pen.style=Paint.Style.FILL
            for((u,v) in Tone972.knots(p,channel)){
                pen.color=0xff08141b.toInt()
                c.drawCircle(x(u),y(v.toDouble()),dp(7).toFloat(),pen)
                pen.color=if(u==selected)gold else prefs.getInt("point",mint)
                c.drawCircle(x(u),y(v.toDouble()),dp(5).toFloat(),pen)
            }
        }
        private var down=0L
        private var dragging=false
        private var lastPoint=-1
        private var xmin=0;private var xmax=255
        private var distance=0f;private var oldSize=0
        override fun onTouchEvent(e:MotionEvent):Boolean{
            if(accepting)return true
            val u=input(e.x);val v=output(e.y)
            when(e.actionMasked){
                MotionEvent.ACTION_POINTER_DOWN->{
                    if(dragging){history(undo,redo);dragging=false}
                    distance=hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));oldSize=height
                }
                MotionEvent.ACTION_DOWN->{
                    val knots=Tone972.knots(p,channel)
                    val near=knots.keys.minByOrNull{hypot(x(it)-e.x,y(knots.getValue(it).toDouble())-e.y)}!!
                    val hit=hypot(x(near)-e.x,y(knots.getValue(near).toDouble())-e.y)<dp(18)
                    selected=if(hit)near else u
                    if(hit&&lastPoint==near&&e.eventTime-down<300){delete();down=0;return true}
                    down=e.eventTime;lastPoint=selected;remember();dragging=true
                    xmin=if(selected==0||selected==255)selected else (knots.keys.lastOrNull{it<selected}?:0)+1
                    xmax=if(selected==0||selected==255)selected else (knots.keys.firstOrNull{it>selected}?:255)-1
                    if(!hit)set(u,v,null)
                    refresh()
                }
                MotionEvent.ACTION_MOVE->if(e.pointerCount>=2){
                    val d=hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1))
                    resize(((oldSize+d-distance)/resources.displayMetrics.density).toInt().coerceIn(105,850))
                }else if(dragging){
                    set(u.coerceIn(xmin,xmax),v,selected);refresh()
                }
                MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_UP->dragging=false
            }
            return true
        }
    }
}
