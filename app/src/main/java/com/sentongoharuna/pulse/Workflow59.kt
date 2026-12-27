package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.*
import android.widget.*
import android.util.TypedValue

/** The original scroll targets and section directory remain the navigation model. */
internal class StageTab59(c:Context):Button(c){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val d=resources.displayMetrics.density
    fun prepare(){
        setPadding(0,0,0,0);minimumHeight=(48*d).toInt();minHeight=minimumHeight
        isAllCaps=false;setHorizontallyScrolling(false);maxLines=1;minWidth=0;minimumWidth=0;textSize=13f
        background=null;stateListAnimator=null
    }
    override fun draw(canvas:Canvas){
        val active=isSelected || isPressed || isFocused
        val cx=scrollX+width/2f;val cy=scrollY+height/2f
        val label=text.toString()
        pen.typeface=if(active)Typeface.create("sans-serif-medium",0) else Typeface.DEFAULT
        pen.textSize=13f*resources.displayMetrics.scaledDensity
        val limit=width-6*d
        val len=pen.measureText(label)
        if(len>limit && limit>0)pen.textSize*=limit/len
        pen.textAlign=Paint.Align.CENTER
        pen.color=0xed06121c.toInt()
        pen.style=Paint.Style.STROKE
        pen.strokeWidth=d*1.2f
        pen.strokeJoin=Paint.Join.ROUND
        canvas.drawText(label,cx,cy-(pen.descent()+pen.ascent())*.5f,pen)
        pen.style=Paint.Style.FILL
        pen.color=if(active)0xff95d9fa.toInt() else 0xffd3dce6.toInt()
        canvas.drawText(label,cx,cy-(pen.descent()+pen.ascent())*.5f,pen)
        if(active){
            val span=pen.measureText(label)*.5f
            canvas.drawRect(cx-span,cy+12*d,cx+span,cy+14*d,pen)
        }
    }
}

/** A short launch row in front of the existing full tool set. */
internal class Workflow59(private val a:Activity):LinearLayout(a){
    private val d=resources.displayMetrics.density
    private fun px(n:Int)=(d*n+.5f).toInt()
    private val faces83=java.util.IdentityHashMap<TextView,android.graphics.drawable.Drawable>()
    private var step83="home"
    private val prefs83=a.duSharedPreferences("du.workflow83",Context.MODE_PRIVATE)
    private val posture85 get()=if(resources.configuration.screenWidthDp>=600)"open." else "cover."
    private fun style83(){
        val layout=a.row76(true).apply{pad76(16,4)}
        fun choice(label:String,items:List<String>,key:String,default:Int):Spinner{
            val r=a.row76()
            r.add76(a.type76(label,14,accent,true),0,46,1f)
            val picker=Spinner(a)
            picker.adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,items)
            picker.setSelection(prefs83.getInt(posture85+key,default).coerceIn(0,items.lastIndex))
            r.add76(picker,0,48,1.7f);layout.add76(r)
            return picker
        }
        layout.add76(a.btn76("Dynamic Island   /   Whole app"){Island89.options(a)},h=48,m=3)
        val level=choice("Guidance",listOf("Beginner","Middle","Pro"),"level",1)
        val hand=choice("Reach",listOf("Both sides","Left hand","Right hand"),"hand",0)
        val rhythm=choice("Motion",listOf("Quick","Soft","Off"),"rhythm",0)
        layout.add76(a.type76(if(posture85=="open.")"UNFOLDED    /    Camera layout" else "COVER    /    Camera layout",12,accent,true),h=30)

        val keys=listOf("icons","labels","contrast","feedback","connect86")
        val names=arrayOf("Illustrated controls","Larger labels","High contrast outlines","Touch feedback","DU shortcuts")
        val defaults=listOf(true,false,false,true,true)
        val values=BooleanArray(keys.size){prefs83.getBoolean(step83+keys[it],defaults[it])}
        fun save(reset:Boolean){
            val edit=prefs83.edit()
            keys.forEachIndexed{i,k->if(reset)edit.remove(step83+k)else edit.putBoolean(step83+k,values[i])}
            if(reset)listOf("level","hand","rhythm").forEach{edit.remove(posture85+it)}
            else edit.putInt(posture85+"level",level.selectedItemPosition).putInt(posture85+"hand",hand.selectedItemPosition).putInt(posture85+"rhythm",rhythm.selectedItemPosition)
            edit.apply()
            findViewWithTag<View>("stage88")?.visibility=if(reset||values[0])View.VISIBLE else View.GONE
            findViewWithTag<View>("connectRow86")?.visibility=if(reset||values[4])View.VISIBLE else View.GONE
            for(i in 0 until childCount){
                val r=getChildAt(i) as? LinearLayout ?:continue
                for(j in 0 until r.childCount){
                    val t=r.getChildAt(j) as? TextView ?:continue
                    val key=t.tag as? String ?:continue
                    if(key.startsWith("wf59_"))decorate83(t,key.removePrefix("wf59_"))
                }
            }
        }
        DevelopUgandaDialogStyler.PlatformPageBuilder(a).setTitle((if(step83=="home")"Home" else Field58.steps[step83.toInt()])+" appearance")
            .setView(layout)
            .setMultiChoiceItems(names,values){_,i,on->values[i]=on}
            .setPositiveButton("Apply"){_,_->save(false)}.setNeutralButton("Reset"){_,_->save(true)}.setNegativeButton("Back",null).show()
    }
    private fun connect86(stage:String){
        val tip=Stage88(a,stage)
        tip.checked89=runCatching{
            val s=DevelopUgandaV28012ProWorkflowConsole.snapshot(a)
            when(stage.lowercase()){
                "prepare"->s.readiness.toString()+"% ready"
                "shoot"->"Take "+s.take
                "direct"->s.coverage.toString()+"% covered"
                "review"->s.clipCount.toString()+" clips"
                "deliver"->s.deliveryQueue.toString()+" queued"
                else->s.battery.toString()+"%  ·  "+s.freeGb+" GB"
            }
        }.getOrDefault("")
        addView(tip,LayoutParams(-1,px(74)).apply{topMargin=px(4)})
        tip.visibility=if(prefs83.getBoolean(step83+"icons",true))View.VISIBLE else View.GONE
        val line=row()
        line.tag="connectRow86"
        val name=stage.lowercase()
        val dest=when(name){
            "prepare"->"meetings"
            "shoot"->"tools"
            "direct"->"calls"
            "review","deliver"->"original"
            else->"log"
        }
        val label=when(dest){"meetings"->"Schedule";"tools"->"Phone widget";"calls"->"DU call";"original"->"Share original";else->"DU log"}
        key(line,"chat86_"+step83,"Messages",2){a.startActivity(Chat86Activity.open(a))}
        key(line,"link86_"+step83,label,2){
            if(dest=="original")a.startActivity(android.content.Intent(a,GalleryActivity::class.java))
            else a.startActivity(DeskWidget86.launch(a,dest))
        }
        line.addView(a.help87(stage),LinearLayout.LayoutParams(px(44),px(44)))
        line.visibility=if(prefs83.getBoolean(step83+"connect86",true))View.VISIBLE else View.GONE
    }
    private fun decorate83(t:TextView,id:String){
        val icon=when{
            id=="MAIN"->"inspect62"
            id=="INTERVIEW"->"people"
            id=="LIVE"->"monitor"
            id=="STATUS"->"reports"
            id=="TIKTOK"->"open"
            id.startsWith("list") || id=="check"->"tasks"
            id.startsWith("monitor")->"monitor"
            id.startsWith("view83") || id=="controls" || id.startsWith("more") || id=="style"->"options63"
            id=="open" || id=="studio"->"open"
            id.startsWith("chat86_")->"people"
            id.startsWith("link86_")->when(step83){"0"->"tasks";"3","4"->"files";else->"reports"}
            id=="widget"->"reports"
            else->""
        }
        val graphics=prefs83.getBoolean(step83+"icons",true)
        if(icon.isNotBlank() && graphics && resources.configuration.screenWidthDp>=(if(id in listOf("MAIN","INTERVIEW","LIVE","STATUS","TIKTOK"))600 else 360)){
            t.setPadding(px(5),0,px(4),0);val baseSize=if(resources.configuration.screenWidthDp>=600)18 else 14
            val artSize=if(Glass93.on(a))baseSize+listOf(0,4,-2)[Glass93.get(a,"icons")] else baseSize
            t.mark82(icon,if(Finish09.white(a))Glass93.ink(a,dark=false).accent else accent,artSize)
        }else t.setCompoundDrawablesRelative(null,null,null,null)
        val bigger=prefs83.getBoolean(step83+"labels",false)||prefs83.getInt(posture85+"level",1)==0
        val scale=if(Glass93.on(a))Glass93.get(a,"type") else 0
        if(android.os.Build.VERSION.SDK_INT>=26)t.setAutoSizeTextTypeUniformWithConfiguration(10+scale,(if(bigger)18 else 14)+scale*2,1,TypedValue.COMPLEX_UNIT_SP)
        else t.textSize=if(bigger)15f else 12f
        if(!faces83.containsKey(t))faces83[t]=t.background
        t.background=if(prefs83.getBoolean(step83+"contrast",false))shape(0xff08131d.toInt(),accent)
            else faces83[t]
    }
    private val fg=0xffeef3f8.toInt()
    private val pale=0xffb2c5d5.toInt()
    private val accent=0xff9adbf7.toInt()
    init{orientation=VERTICAL;tag="workflow59"}
    private fun shape(fill:Int,edge:Int)=GradientDrawable().apply{
        cornerRadius=px(10).toFloat()
        setColor(fill)
        setStroke((d*.65f).toInt().coerceAtLeast(1),edge)
    }
    private fun row(gap:Int=6)=LinearLayout(a).also{
        it.gravity=Gravity.CENTER_VERTICAL;it.isBaselineAligned=false
        addView(it,LayoutParams(-1,-2).apply{topMargin=px(gap)})
    }
    private fun title(label:String,sz:Int,col:Int)=TextView(a).apply{
        text=label;setTextColor(col);textSize=sz.toFloat()
        typeface=Typeface.create("sans-serif-medium",0);gravity=Gravity.CENTER_VERTICAL
    }
    private fun key(row:LinearLayout,id:String,label:String,mode:Int=0,selected:Boolean=false,weight:Float=1f,action:()->Unit):TextView{
        val t=title(label,14,if(mode==1 || selected)accent else fg)
        t.tag="wf59_"+id;t.contentDescription=label
        val group=step83.toIntOrNull()?.let{Field58.steps.getOrNull(it)}?:"Home"
        val slot=Slot17("workflow/$group/$id",label,group,true)
        Cards17.tag(t,slot)
        t.setOnLongClickListener{LensGlass16.show(a,slot);true}
        t.gravity=Gravity.CENTER;t.isFocusable=true;t.isSelected=selected
        t.maxLines=1;t.includeFontPadding=false
        if(android.os.Build.VERSION.SDK_INT>=26){
            t.setAutoSizeTextTypeUniformWithConfiguration(10,if(mode==2)13 else 14,1,TypedValue.COMPLEX_UNIT_SP)
        }else{
            t.maxLines=2
            t.textSize=if(mode==2)11f else 12f
            t.ellipsize=android.text.TextUtils.TruncateAt.END
        }
        t.background=if(Island89.on(a))Island89.skin(a,accent=accent,active=selected,primary=mode==1)else StateListDrawable().apply{
            addState(intArrayOf(android.R.attr.state_pressed),shape(0xff28465c.toInt(),accent))
            addState(intArrayOf(android.R.attr.state_focused),shape(0xff172e40.toInt(),accent))
            addState(intArrayOf(android.R.attr.state_selected),shape(0xff162d3f.toInt(),0xff82b7ce.toInt()))
            addState(intArrayOf(),when(mode){
                1->shape(0xff162e40.toInt(),0xff5b8199.toInt())
                2->shape(Color.TRANSPARENT,Color.TRANSPARENT)
                else->shape(0xff111e2a.toInt(),0xff415567.toInt())
            })
        }
        decorate83(t,id)
        if(Glass93.on(a)){
            Finish09.type(t)
            if(Glass93.get(a,"type")>0 || a.resources.configuration.fontScale>1.1f){
                t.maxLines=2
                t.minHeight=px(48)
            }
            Finish11.action(t,selected)
        }
        t.setOnClickListener{
            if(prefs83.getBoolean(step83+"feedback",true))WorkflowTouch.action(it)
            val rhythm=prefs83.getInt(posture85+"rhythm",0)
            if(rhythm!=2&&SignalLights.motion(a)){
                t.scaleX=.96f;t.scaleY=.96f
                t.animate().scaleX(1f).scaleY(1f).setDuration(if(rhythm==1)245L else 115L).start()
            }
            action()
        }
        row.addView(t,LayoutParams(0,if(t.maxLines==2)-2 else px(48),weight).apply{if(row.childCount>0)marginStart=px(if(mode==2)2 else 6)})
        sizeKey20(t,Session20.size(a))
        return t
    }
    fun home(hero:View,choose:(Cam19)->Unit,open:()->Unit,options:()->Unit,check:()->Unit,studio:()->Unit){
        val cam=DevelopUgandaModeProfiles.selected(a).page
        val spec=Pro59.read(a,cam)
        val name=Field58.names[cam.ordinal]
        val minimal=spec.flow==2
        background=if(Glass93.on(a))Finish11.surface(a,radius=24)else shape(0xff09141e.toInt(),0xff425a6c.toInt())
        setPadding(px(11),px(5),px(11),px(10))
        val head=row(0)
        if(Island89.on(a)){head.background=Island89.header(a);head.setPadding(px(14),0,px(6),0)}
        head.addView(title("Workflow",20,fg).apply{
            tap76{Island89.open(a,"Home")}
            if(Glass93.on(a))GlassIsland93.badge(this,a,"Workflow")
            if(Finish09.white(a))Finish11.action(this)
        },LayoutParams(0,px(48),1.3f))
        key(head,"style","Appearance",2,false,.9f){Pro59.edit(a,cam)}
        key(head,"glass93",if(Glass93.on(a))"Glass" else "Classic",2,false,.65f){GlassStudio93.open(a)}
        key(row(3),"live16","Camera glass   ·   Transparency & blur",2){LensGlass16.show(a)}
        val bank=row(1)
        for(p in Field58.cameras){
            key(bank,p.name,Field58.names[p.ordinal],2,p==cam,if(p==Cam19.INTERVIEW)1.28f else 1f){
                if(p!=cam)choose(p)
            }.contentDescription="Select "+Field58.names[p.ordinal]+" camera"
        }
        val actions=row(8)
        key(actions,"open","Open "+name,1,false,1.27f){open()}
        key(actions,"controls","Controls"){options()}
        key(actions,"monitor","Monitor"){Field58.show(a,cam)}
        if(cam==Cam19.MAIN){
            key(actions,"cinema94","Cinematic",2){Cinema94.open(a)}
            key(actions,"privacy103","Private camera",2){Private103Activity.open(a)}
            key(row(8),"film961","FILM    /    30 cinematic stocks",2){Cinema94.open(a,true)}
        }
        if(spec.jumps && !minimal){
            val jumps=row()
            key(jumps,"check","Checklist"){check()}
            key(jumps,"studio","Picture"){studio()}
            key(jumps,"widget","Widget"){
                a.startActivity(Field58.open(a,cam).putExtra("preview58",true))
            }
        }
        val more=row()
        var expanded=spec.flow==1||prefs83.getInt(posture85+"level",1)==2
        fun update(){
            val button=findViewWithTag<TextView>("wf59_more")
            hero.visibility=if(expanded)View.VISIBLE else View.GONE
            button.text=if(expanded)"Fewer tools   −" else "All tools   +"
            button.contentDescription=if(expanded)"Collapse camera tools" else "Expand camera tools"
        }
        key(more,"more","All tools",2){expanded=!expanded;update()}
        key(more,"view83","Style",2,false,.65f){style83()}
        update()
        connect86("home")
    }
    fun stage(index:Int,controls:View,check:()->Unit){
        step83=index.toString()
        val p=DevelopUgandaModeProfiles.selected(a).page
        val r=row(0)
        val pro=prefs83.getInt(posture85+"level",1)==2
        controls.visibility=if(pro)View.VISIBLE else View.GONE
        val stage=Field58.steps[index]
        key(r,"list"+index,"Checklist"){check()}.contentDescription=stage+" checklist"
        key(r,"monitor"+index,"Monitor"){Field58.show(a,p,index)}.contentDescription=stage+" monitor"
        key(r,"more"+index,if(pro)"Options  −" else "Options  +"){
            val show=controls.visibility!=View.VISIBLE
            controls.visibility=if(show)View.VISIBLE else View.GONE
            findViewWithTag<TextView>("wf59_more"+index).text=if(show)"Options  −" else "Options  +"
        }
        key(r,"view83_"+index,"Style",2,false,.68f){style83()}
        connect86(stage)
        setPadding(0,px(2),0,px(8))
    }
}
