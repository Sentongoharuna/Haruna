package com.sentongoharuna.pulse

import android.app.Activity
import android.content.DialogInterface
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import java.util.Locale
import kotlin.math.roundToInt

/** One editable draft. The app stays as it was until the operator chooses Apply. */
internal class InterfaceStudio(private val a:Activity,private val applyChange:()->Unit) {
    private val d=a.resources.displayMetrics.density
    private fun px(i:Int)=(d*i).roundToInt()
    private val saved=InterfaceSkin.storage(a)
    private var skin=InterfaceSkin.active(a).copy()
    private val theme=DevelopUgandaFivemods8Theme
    private val root=WorkflowSetup.column(a)
    private val content=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
    private val scroll=ScrollView(a).apply { addView(content) }
    private val tabs=StudioTileGrid(a,81,3)
    private val status=WorkflowSetup.title(a,"").apply {
        setPadding(px(2),px(5),px(2),px(6))
        accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val preview=Sample()
    private val categories=listOf("Looks","Type","Controls","Home","Stages","Saved")
    private val channels=listOf("Page","Card","Text","Accent","Outline","Primary action")
    private val groups=CameraSwitches(a,DevelopUgandaCameraPage.MAIN).groups
    private var currentTab=0
    private lateinit var dialog:androidx.appcompat.app.AlertDialog
    private inner class Sample:View(a) {
        private val p=Paint(Paint.ANTI_ALIAS_FLAG)
        private var step=0
        val model get()=ShutterHead.State.entries[step]
        init {
            tag="ui_sample";importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES
            setOnClickListener {
                if(currentTab==2 || currentTab==0) {
                    step=(step+1)%ShutterHead.State.entries.size
                    update()
                }
            }
        }
        override fun onDraw(c:Canvas) {
            val w=width/d
            c.save();c.scale(d,d)
            fun box(x:Float,y:Float,right:Float,b:Float,r:Float,fill:Int) {
                p.style=Paint.Style.FILL;p.color=fill;c.drawRoundRect(x,y,right,b,r,r,p)
            }
            val radius=skin.corners.toFloat().coerceAtMost(20f)
            box(0f,0f,w,95f,radius,skin.page)
            p.color=ColorUtils.setAlphaComponent(skin.accent,29);p.strokeWidth=.7f
            if(skin.grid) {
                val side=skin.n("pitch",16,10,28).toFloat()
                var x=12f
                while(x<w-10) { c.drawLine(x,6f,x,89f,p);x+=side }
                var y=12f
                while(y<90) {c.drawLine(7f,y,w-7,y,p);y+=side}
            }
            val gap=skin.spacing.toFloat()
            box(gap,10f,w-gap,85f,radius,skin.panel)
            p.style=Paint.Style.STROKE;p.strokeWidth=skin.thick.toFloat();p.color=skin.border
            c.drawRoundRect(gap,10f,w-gap,85f,radius,radius,p)
            val left=gap+12
            val split=w*.60f
            fun text(s:String,x:Float,y:Float,limit:Float,size:Float,ink:Int,bold:Boolean) {
                p.style=Paint.Style.FILL;p.typeface=skin.font(bold);p.color=ink
                p.letterSpacing=skin.n("tracking",0,0,6)/100f
                p.textSize=size*skin.size/100f
                val natural=p.measureText(s)
                if(natural>limit)p.textSize*=(limit/natural).coerceAtLeast(.32f)
                c.drawText(s,x,y,p)
            }
            if(currentTab==0)skin.instrument30?.let{model30->
                c.save();c.translate(gap+5f,13f)
                Face30(model30).sample(c,w-2*gap-10f,69f,model)
                c.restore();c.restore();return
            }
            if(currentTab==0 && skin.customDeck && skin.depth>0){
                val available=w-gap*2
                val well=ConsoleArt(skin.deck)
                text(skin.deck.title.uppercase(Locale.US),left,31f,available*.29f,13f,skin.ink,true)
                text("SHUTTER   /   "+model.word,left,46f,available*.27f,10.5f,skin.accent,false)
                val sampleWidth=when(skin.deck){
                    ConsoleStyle.MIXER->57f
                    ConsoleStyle.DASH->88f
                    else->150f
                }
                val sampleHeight=when(skin.deck){
                    ConsoleStyle.MIXER->156f
                    ConsoleStyle.DASH->106f
                    else->76f
                }
                val space=(available-113f).coerceAtLeast(36f)
                val scale=minOf(.83f,66f/sampleHeight,space*.55f/sampleWidth)
                c.save();c.translate(left,52f)
                val k=minOf(.67f,space*.40f/90f)
                c.scale(k,k)
                well.switch(c,if(step%2==0)1f else 0f,false,skin.accent)
                c.restore()
                val x=left+space*.72f
                c.save();c.translate(x-scale*sampleWidth/2f,48f-scale*sampleHeight/2f);c.scale(scale,scale)
                well.channel(c,sampleWidth,sampleHeight,(step+1)*.2f,"WAV",((step+1)*20).toString()+"%",true,
                    skin.ink,skin.accent,isPressed,1,false,true,0)
                c.restore()
                ShutterHead(skin).render(c,w-gap-46f,47f,35f,model,isPressed,true)
                c.restore();return
            }
            if(currentTab==2 || currentTab==0) {
                val accent=StudioHardware.accent(skin,skin.accent)
                val on=StudioHardware.on(skin) && SwitchDesign.raised(context)
                val finder=skin.forCamera()
                val edge=w-gap-94f
                if(StudioHardware.cameraRaised(context,finder) && finder.flag("shutter3d")) {
                    ShutterHead(finder).render(c,w-gap-45f,47.5f,36f,model,isPressed,true)
                } else {
                    p.style=Paint.Style.FILL
                    p.color=if(model==ShutterHead.State.PHOTO)Color.WHITE else 0xffd53740.toInt()
                    c.drawCircle(w-gap-45f,47.5f,24f,p)
                    if(model==ShutterHead.State.STOP) box(w-gap-55f,37.5f,w-gap-35f,57.5f,4f,Color.WHITE)
                }
                if(edge>left+32) {
                    text("SHUTTER   /   "+model.word,left,29f,edge-left,10.5f,skin.ink,true)
                    box(left,35f,edge,76f,12f,skin.page)
                    if(on && skin.flag("keyDepth")){
                        val plate=StudioHardware.plate(skin,StudioHardware.Part.KEY,1f,12f,accent,true)
                        plate.setBounds(left.toInt(),35,edge.toInt(),76)
                        plate.state=if(isPressed)intArrayOf(android.R.attr.state_enabled,android.R.attr.state_pressed)
                            else intArrayOf(android.R.attr.state_enabled)
                        plate.draw(c)
                    }
                    if(skin.basicLines){
                        p.style=Paint.Style.STROKE;p.strokeWidth=skin.thick.toFloat();p.color=a.getColor(R.color.du_outline)
                        c.drawRoundRect(left,35f,edge,76f,12f,12f,p)
                    }
                    text("Try next state",left+9f,59f,edge-left-18f,13f,skin.ink,true)
                }
                c.restore()
                return
            }
            text("01   /   "+skin.finish.label.uppercase(Locale.US),left,29f,split-left-4f,10f,skin.accent,true)
            text("Main camera",left,53f,split-left-6f,17f,skin.ink,true)
            text("Clarity    ·    3× loupe",left,72f,split-left-6f,11f,ColorUtils.blendARGB(skin.ink,skin.panel,.18f),false)
            val end=w-gap-10f
            if(skin.depth>0)box(split,28f,end,69f+skin.depth,radius,Color.BLACK)
            box(split,27f,end,68f,radius,if(skin.basicLines)skin.page else skin.primary)
            p.style=Paint.Style.STROKE;p.strokeWidth=skin.thick.toFloat();p.color=if(skin.basicLines)a.getColor(R.color.du_outline) else skin.accent
            c.drawRoundRect(split,27f,end,68f,radius,radius,p)
            if(skin.ceramic && skin.depth>0 && skin.flag("keyDepth") && SwitchDesign.raised(context)){
                val key=StudioHardware.plate(skin,StudioHardware.Part.KEY,1f,radius,skin.accent)
                key.setBounds(split.toInt()+1,28,end.toInt()-1,67)
                key.state=intArrayOf(android.R.attr.state_enabled)
                key.draw(c)
            }else if(Relief.coat(skin)!="Original" && skin.depth>0){
                GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,Relief.colors(skin)).apply {
                    cornerRadius=radius;setBounds(split.toInt()+1,28,end.toInt()-1,67);draw(c)
                }
            }
            if(!skin.basicLines && Relief.legend(skin)!="Plain")text("Open",split+(end-split)*.19f,if(Relief.legend(skin)=="Raised")53f else 51f,(end-split)*.58f,14f,Color.BLACK,false)
            text("Open",split+(end-split)*.19f,52f,(end-split)*.58f,14f,skin.ink,false)
            c.restore()
        }
    }
    private fun update() {
        preview.invalidate()
        val ratio=skin.contrast()
        preview.isClickable=currentTab==2 || currentTab==0
        preview.isFocusable=preview.isClickable
        preview.contentDescription=if(preview.isClickable)"Shutter preview, "+preview.model.word+". Tap to preview next state."
            else skin.finish.label+" preview, "+skin.size+"% text"
        status.text=String.format(Locale.US,"%s   ·   %.1f:1   ·   %s",skin.instrument30?.title ?: (if(currentTab==0 || skin.customDeck)skin.deck.title else skin.finish.label),ratio,
            if(ratio>=4.5)"Text contrast OK" else "Increase contrast to 4.5")
        status.setTextColor(if(ratio>=4.5)theme.contentDim else Color.rgb(255,163,128))
        if(::dialog.isInitialized)dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled=ratio>=4.5
    }
    private fun note(text:String) {
        content.addView(WorkflowSetup.title(a,text).apply {
            setTextColor(theme.contentDim)
            setPadding(px(4),px(9),px(4),px(9))
        })
    }
    private fun action(title:String,key:String,fn:()->Unit):Button {
        val b=WorkflowSetup.button(a,title,"ui_"+key,fn)
        b.minHeight=px(48)
        b.setPaddingRelative(px(10),px(6),px(10),px(6))
        return b
    }
    private fun add(v:View) {
        content.addView(v,LinearLayout.LayoutParams(-1,-2).apply { topMargin=px(5) })
    }
    private fun choices(title:String,key:String,options:List<String>,fallback:String) {
        val b=action(title,key) {}
        fun sync() {
            WorkflowMenuStyle.label(b,title,skin.string(key,fallback)+"   ▾")
            b.contentDescription=title+", "+skin.string(key,fallback)
        }
        b.setOnClickListener {
            WorkflowTouch.action(it)
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle(title)
                .setSingleChoiceItems(options.toTypedArray(),options.indexOf(skin.string(key,fallback))) { sheet,i ->
                    skin.spec.put(key,options[i]);sync();update();sheet.dismiss()
                }.setNegativeButton("Cancel",null).show()
        }
        sync();add(b)
    }
    private fun control(key:String,title:String,default:Boolean=true) {
        WorkflowSetup.toggle(a,content,title,"ui_"+key,{skin.flag(key,default)}) {
            skin.spec.put(key,it);update()
        }
    }
    private fun slider(key:String,label:String,min:Int,max:Int,value:Int,unit:String="") {
        val title=WorkflowSetup.title(a,"").apply { setPadding(px(5),px(6),0,0) }
        val bar=SeekBar(a).apply {
            tag="ui_"+key
            contentDescription=label
            this.max=max-min
            progress=value-min
            minimumHeight=px(48)
            progressTintList=android.content.res.ColorStateList.valueOf(theme.accent)
            thumbTintList=progressTintList
        }
        StudioTracks.fit(bar)
        fun show(n:Int) {
            title.text="$label   ·   $n$unit"
            ViewCompat.setStateDescription(bar,"$n$unit")
        }
        show(value)
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(v:SeekBar,pos:Int,user:Boolean) {
                skin.spec.put(key,pos+min);show(pos+min);update()
            }
            override fun onStartTrackingTouch(v:SeekBar) {}
            override fun onStopTrackingTouch(v:SeekBar) { WorkflowTouch.action(v) }
        })
        content.addView(title);content.addView(bar,LinearLayout.LayoutParams(-1,px(48)))
    }
    private fun hue(title:String,key:String,initial:Int,done:()->Unit) {
        val body=WorkflowSetup.column(a)
        val input=WorkflowSetup.input(a,"#RRGGBB").apply {
            tag="ui_color_input";setText(skin.code(initial));selectAll()
            contentDescription=title+" hexadecimal colour"
        }
        body.addView(input)
        val picker=StudioTileGrid(a,51,6)
        val samples=listOf("72E3DB","FAB474","F2F6FF","93C9FF","C0ACFF","FF99AB","0C1623","21323C","394955","1E575A","84451D","663677")
        for(hex in samples) {
            val circle=View(a).apply {
                contentDescription="#"+hex;tag="swatch_"+hex
                isFocusable=true;minimumHeight=px(48)
                background=GradientDrawable().apply {
                    setColor(Color.parseColor("#"+hex));cornerRadius=px(12).toFloat()
                    setStroke(px(1),theme.outline)
                }
                setOnClickListener { input.setText("#"+hex);WorkflowTouch.action(it) }
            }
            picker.addView(circle)
        }
        body.addView(picker)
        val popup=DevelopUgandaDialogStyler.PageBuilder(a).setTitle(title).setView(ScrollView(a).apply { addView(body) })
            .setNeutralButton("Inherit") { _,_ -> skin.spec.remove(key);done() }
            .setNegativeButton("Cancel",null).setPositiveButton("Use colour",null).show()
        popup.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val raw=input.text.toString().trim().removePrefix("#")
            if(!Regex("[A-Fa-f0-9]{6}").matches(raw)) {input.error="Enter six hexadecimal digits";return@setOnClickListener}
            val tone=Color.parseColor("#"+raw)
            if((key.startsWith("stage.") || key.startsWith("lens.")) && minOf(ColorUtils.calculateContrast(tone,skin.panel),ColorUtils.calculateContrast(tone,skin.page))<4.5) {
                input.error="Use a brighter colour for this control";return@setOnClickListener
            }
            skin.spec.put(key,tone)
            popup.dismiss();done()
        }
    }
    private fun colourItem(title:String,key:String,value:Int):Button {
        val b=action(title,key){ hue(title,key,value) { draw(currentTab,false) } }
        WorkflowMenuStyle.label(b,title,skin.code(value))
        b.compoundDrawablePadding=px(7)
        b.setCompoundDrawablesRelative(GradientDrawable().apply {
            shape=GradientDrawable.OVAL;setColor(value);setStroke(px(1),theme.outline)
            setBounds(0,0,px(20),px(20))
        },null,null,null)
        return b
    }
    private fun interfaces(){
        val grid=StudioTileGrid(a,125,2)
        for(deck in ConsoleStyle.entries){
            val chosen=skin.instrument30==null && skin.deck==deck
            val tile=action(deck.title,"deck_"+deck.name) {
                if(skin.deck!=deck || skin.instrument30!=null)skin.selectDeck(deck)
                draw(0)
            }.apply {
                minWidth=0;minimumWidth=0
                isSelected=chosen
                gravity=Gravity.START or Gravity.CENTER_VERTICAL
                setPaddingRelative(px(7),px(5),px(4),px(5))
                contentDescription=deck.title+if(chosen)", selected" else ""
                val miniature=ConsoleBadge(deck)
                miniature.setBounds(0,0,px(31),px(33))
                setCompoundDrawablesRelative(miniature,null,null,null)
                compoundDrawablePadding=px(6)
                if(chosen)setTextColor(theme.accent)
            }
            grid.addView(tile)
        }
        add(grid)
        note("UI skins   /   Tap the sample to try the shutter")
        val instruments=StudioTileGrid(a,132,2)
        for(k in Instrument30.entries){
            val chosen=skin.instrument30==k
            instruments.addView(action(k.title,"skin30_"+k.name){
                k.applyTo(skin);draw(0,false)
            }.apply{
                minWidth=0;minimumWidth=0;isSelected=chosen
                contentDescription=k.title+", "+k.detail+if(chosen)", selected" else ""
                if(chosen)setTextColor(theme.accent)
                setCompoundDrawablesRelative(GradientDrawable().apply{
                    shape=GradientDrawable.OVAL;setColor(k.enamel or Color.BLACK);setStroke(px(4),k.case or Color.BLACK)
                    setBounds(0,0,px(22),px(22))
                },null,null,null)
            })
        }
        add(instruments)
        if(skin.instrument30!=null){
            control("meters30","Dials beside the shutter")
            control("match30","Match Island tint to skin")
            note("Slide zoom or EV beside the shutter, or tap for precise controls. Apply saves this interface.")
        }else note(skin.deck.description+"  Tap the preview to try the shutter. Apply saves your choice.")
        note("Colour palette")
    }
    private fun layoutChoice(){
        val grid=StudioTileGrid(a,110,2)
        fun item(basic:Boolean,title:String,id:String){
            grid.addView(action(title,id) {
                skin.basic(basic)
                draw(currentTab)
            }.apply{
                isSelected=skin.basicLines==basic
                if(isSelected)setTextColor(theme.accent)
                contentDescription=title+if(isSelected)", selected" else ""
            })
        }
        item(false,"Custom look","custom_look")
        item(true,"Basic lines","basic_lines")
        add(grid)
        if(skin.basicLines){
            note("Flat buttons with blue-grey outlines. Custom look restores your saved finish and depth.")
            slider("lineWeight","Line thickness",1,3,skin.thick," dp")
        }
    }
    private fun looks() {
        interfaces()
        val grid=StudioTileGrid(a,134,2)
        for(pack in InterfaceSkin.Finish.entries) {
            val b=action(pack.label,"look_"+pack.name) {
                skin.pick(pack);draw(0,false)
            }
            b.isSelected=skin.finish==pack
            if(b.isSelected)b.setTextColor(theme.accent)
            b.contentDescription=pack.label+" colour scheme"
            b.gravity=Gravity.CENTER_VERTICAL or Gravity.START
            b.compoundDrawablePadding=px(7)
            b.setCompoundDrawablesRelative(GradientDrawable().apply {
                setColor(pack.colors[1]);setStroke(px(3),pack.colors[3]);cornerRadius=px(6).toFloat()
                setBounds(0,0,px(23),px(23))
            },null,null,null)
            grid.addView(b)
        }
        add(grid)
        note("Choose a starting look or set each colour below. Your camera output stays unchanged.")
        val swatches=StudioTileGrid(a,143,3)
        channels.forEachIndexed { i,name -> swatches.addView(colourItem(name,"tone.$i",skin.color(i))) }
        add(swatches)
        control("keepOverrides","Keep existing page and camera colour overrides")
        control("contrast","Brighter secondary text",false)
        control("grid","Blueprint grid on camera dial",skin.grid)
        slider("pitch","Grid spacing",10,28,skin.n("pitch",16,10,28)," dp")
    }
    private fun typography() {
        choices("Typeface","family",listOf("System","Instrument","Serif","Monospace"),"System")
        slider("fontScale","Text scale",100,126,skin.size,"%")
        slider("tracking","Letter spacing",0,6,skin.n("tracking",0,0,6),"%")
        control("medium","Medium-weight system text",false)
        choices("Icon colours","iconTone",listOf("Colour","Accent","White","Labels"),skin.tintIcons)
        slider("icons","Icon size",16,28,skin.iconSize," dp")
        slider("gap","Spacing unit",6,12,skin.spacing," dp")
        note("The phone’s text scale also applies. Wide text may move controls to a new row.")
    }
    private fun controls() {
        val hardware=listOf("hardware","keyDepth","tabDepth","shells","pilots","travel3d",
            "shutter3d","shutterLegend","knurl","cameraKeys","switchMetal","sliders3d","indexPlates","meterBacking","finderInk")
        fun row(title:String,tag:String,items:List<String>,selected:String,choose:(String)->Unit) {
            add(WorkflowSetup.title(a,title))
            val grid=StudioTileGrid(a,82,items.size)
            for((i,item) in items.withIndex()){
                grid.addView(action(item,tag+"_"+i) { choose(item);draw(2,false) }.apply {
                    minWidth=0;minimumWidth=0;setPadding(px(3),px(4),px(3),px(6))
                    isSelected=item==selected
                    if(isSelected)setTextColor(theme.accent)
                    contentDescription=title+", "+item
                })
            }
            add(grid)
        }
        layoutChoice()
        if(!skin.basicLines)row("App buttons and cards","surface",listOf("3D","Flat"),if(StudioHardware.on(skin))"3D" else "Flat"){
            skin.setRaised(it=="3D")
        }
        note("Camera buttons and workspace cards now use one surface. Changing either also changes the other.")
        row("Camera buttons","finder",listOf("Follow app","3D","Flat"),skin.cameraDepth){
            if(it=="Follow app")skin.chooseCameraDepth(it) else skin.setRaised(it=="3D")
        }
        row("Default camera view","framing",listOf("Fill screen","Fit whole frame"),if(skin.defaultFit)"Fit whole frame" else "Fill screen"){
            skin.spec.put("finderFit",it=="Fit whole frame")
        }
        note("Fill puts controls over the picture and may crop the preview edges. Fit can leave bars. Recordings are unchanged. Each camera can override this under Set, Pro or Expert.")
        if(skin.basicLines){
            add(action("Restore thin lines and flat camera","line_reset"){
                skin.spec.remove("lineWeight");skin.spec.remove("lineCamera");draw(2)
            })
            return
        }
        add(action("Restore linked controls and fill screen","surface_reset") {
            skin.setRaised(true)
            skin.spec.remove("cameraDepth");skin.spec.remove("finderFit")
            draw(2)
        })
        if(!SwitchDesign.raised(a))note("Widgets & switches has raised edges turned off. Choosing 3D for the camera still raises its buttons.")
        val finishes=StudioTileGrid(a,108,2)
        fun preset(name:String,metal:String,light:String,cap:String){
            finishes.addView(action(name,"metal_"+name){
                skin.spec.put("hardware",true).put("keyFinish",metal).put("pilot",light)
                    .put("releaseCap",cap)
                if(skin.depth==0)skin.spec.put("relief",2)
                draw(2,false)
            }.apply{
                isSelected=skin.string("pilot","Follow theme")==light && skin.surfaceFinish==metal &&
                    skin.capFinish==cap
                if(isSelected)setTextColor(theme.accent)
                contentDescription="$name. $metal, $light indicator, $cap shutter"
                minWidth=0;minimumWidth=0;setPadding(0,0,0,0)
            })
        }
        preset("Ceramic","Ceramic","Follow theme","Ceramic")
        preset("Studio","Titanium","Ice","Red enamel")
        preset("Field","Graphite","Lime","Graphite")
        preset("Classic","Brass","Amber","Red enamel")
        add(finishes)
        choices("Indicator colour","pilot",listOf("Follow theme","Ice","Lime","Amber"),"Follow theme")
        val linked=if(skin.customDeck)listOf("Interface") else emptyList()
        choices("Shutter cap","releaseCap",linked+listOf("Ceramic","Red enamel","Graphite"),skin.capFinish)
        choices("3D button surface","keyFinish",linked+listOf("Ceramic","Original","Graphite","Titanium","Brass"),skin.surfaceFinish)
        control("glaze","Ceramic reflections")
        choices("3D labels","keyLegend",listOf("Plain","Raised","Engraved"),"Plain")
        slider("relief","Raised edge depth",1,3,skin.n("relief",2,1,3))
        note("Shutter and viewfinder")
        control("shutter3d","Raised shutter")
        control("shutterLegend","Shutter labels",!skin.graphite)
        control("knurl","Engraved rim marks")
        control("cameraKeys","Raised camera buttons")
        control("meterBacking","Dark backing for camera readings")
        control("finderInk","Outline white camera labels")
        note("Pages and tools")
        control("keyDepth","Raised buttons")
        slider("ringWidth","Page ring thickness",1,3,skin.n("ringWidth",1,1,3)," dp")
        control("shells","Panel edges and recessed readouts")
        control("indexPlates","Numbered sections")
        control("pilots","Button status lights")
        control("travel3d","Depress keys on touch")
        control("sliders3d","Raised slider grips")
        control("switchMetal","Raised switch caps")
        add(action("Restore 3D defaults","metal_reset") {
            (hardware+listOf("ringWidth","glaze","keyFinish","keyLegend","pilot","releaseCap","relief")).forEach { skin.spec.remove(it) }
            if(skin.customDeck)skin.spec.put("keyFinish","Interface").put("releaseCap","Interface")
            draw(2)
        })
        control("photoDials","Use interface controls for photos",false)
        choices("Knob finish","knob",linked+listOf("Black","Brass","Silver"),skin.knob)
        choices("Switch track","track",linked+listOf("Graphite","Standard","Aqua","Copper","Violet"),if(skin.graphite)"Graphite" else "Standard")
        slider("radius","Corner radius",0,26,skin.corners," dp")
        slider("weight","Border thickness",1,3,skin.thick," dp")
        slider("ripple","Touch highlight",0,90,skin.n("ripple",32,0,90))
        if(skin.deck==ConsoleStyle.CERAMIC || skin.deck==ConsoleStyle.TAPE)
            slider("travel","Swipe distance",90,260,skin.n("travel",150,90,260)," dp")
        if(skin.deck==ConsoleStyle.SAMPLER)slider("padStep","Pad increment",1,10,skin.n("padStep",5,1,10)," %")
        if(skin.deck==ConsoleStyle.DASH)slider("turn","Full dial travel",180,360,skin.n("turn",270,180,360),"°")
        note("Individual card settings and the blue and amber accessibility option take priority. Use Widgets & switches for gestures and haptics.")
    }
    private fun home() {
        choices("Unfolded layout","columns",listOf("Adaptive","Stacked"),"Adaptive")
        slider("split","First pane width",44,56,skin.n("split",50,44,56),"%")
        control("homeSwitches","Camera switches on Home",skin.graphite)
        control("rail","Show the five shot steps on Home")
        control("toolsFirst","Camera tools first",false)
        control("knobs","Show image and WAV controls")
        control("reverseKnobs","Reverse adjustment order",false)
        control("count","Show enabled tool count")
        control("hint","Show tool instructions")
        control("captions","Show tool descriptions")
        note("Reorder the Home tools. Each camera keeps its own settings.")
        val order=groups.sortedBy { skin.tools.indexOf(it.key).let { n->if(n<0)100 else n } }
        order.forEachIndexed { i,group ->
            val row=LinearLayout(a).apply { gravity=Gravity.CENTER_VERTICAL }
            row.addView(WorkflowSetup.title(a,group.title),LinearLayout.LayoutParams(0,-2,1f))
            for(direction in listOf(-1,1)) {
                val dest=i+direction
                val up=direction<0
                val b=action(if(up)"↑" else "↓",group.key+if(up)"_up" else "_down") {
                    val copy=order.toMutableList()
                    java.util.Collections.swap(copy,i,dest)
                    skin.spec.put("order",copy.joinToString(",") { it.key })
                    draw(currentTab,false)
                }
                b.contentDescription="Move "+group.title+if(up)" up" else " down"
                b.isEnabled=dest in order.indices
                b.alpha=if(b.isEnabled)1f else .35f
                row.addView(b,LinearLayout.LayoutParams(px(54),px(48)).apply { marginStart=px(4) })
            }
            add(row)
        }
    }
    private fun stages() {
        note("Set tab and shot path colours. Each camera below has its own dial and shortcut colour.")
        val grid=StudioTileGrid(a,129,3)
        for(stage in SwitchDesign.stages)grid.addView(colourItem(stage,"stage.$stage",skin.stage(stage)))
        add(grid)
        choices("Step markers","nodes",listOf("Round","Keys"),"Round")
        control("stepLines","Connect shot steps with lines")
        control("stepTool","Show routes under the steps on wide screens")
        WorkflowSetup.toggle(a,content,"Different colours for each step","ui_spectrum",{skin.flag("spectrum",!skin.graphite)}) {
            skin.spec.put("spectrum",it);draw(4,false)
        }
        note("Camera accents")
        val cameras=StudioTileGrid(a,129,3)
        for(mode in DevelopUgandaModeProfiles.all()) {
            val page=mode.page
            cameras.addView(colourItem(studioName(page),"lens."+page.name,skin.mode(page,studioBaseTint(page))))
        }
        add(cameras)
        note("Choose Inherit inside a colour picker to follow the shared palette again.")
    }
    private fun slots() {
        note("Each slot saves this panel’s draft, including camera accents and tool order. Saving a slot leaves the current interface in place.")
        for(slot in 1..3) {
            val key="slot.$slot"
            val raw=saved.getString(key,null)
            val title=saved.getString("$key.name",null) ?: "Look $slot"
            val pair=StudioTileGrid(a,122,2)
            val load=action(if(raw==null)"Empty slot $slot" else "Load $title","load_$slot") {
                skin=InterfaceSkin.read(raw);draw(0)
            }
            load.isEnabled=raw!=null;load.alpha=if(raw==null).55f else 1f
            pair.addView(load)
            pair.addView(action(if(raw==null)"Save here" else "Replace","save_$slot") {
                val body=WorkflowSetup.column(a)
                val name=WorkflowSetup.input(a,"Look name").apply { tag="look_name";setText(title);selectAll() }
                body.addView(name)
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle(if(raw==null)"Save draft" else "Replace $title?")
                    .setView(body).setNegativeButton("Cancel",null).setPositiveButton("Save") { _,_ ->
                        saved.edit().putString(key,skin.spec.toString()).putString("$key.name",name.text.toString().trim().take(32).ifEmpty { "Look $slot" }).apply()
                        draw(5,false)
                    }.show()
            })
            add(pair)
        }
        if(a is DevelopUgandaGeneralHubActivity) {
            val files=StudioTileGrid(a,120,2)
            files.addView(action("Export look","export"){a.lookFiles.export(skin)})
            files.addView(action("Import look","import"){a.lookFiles.load { imported -> skin=imported;draw(0) }})
            add(files)
            note("Export saves the current interface draft only. Import previews a look before you apply it.")
        }
        val undo=saved.getString("undo",null)
        add(action("Load previous interface","undo") {skin=InterfaceSkin.read(undo);draw(0)}.apply {isEnabled=undo!=null})
        add(action("Restore Graphite defaults","graphite_reset") {
            skin=InterfaceSkin().apply {pick(InterfaceSkin.Finish.GRAPHITE)};draw(0)
        })
        add(action("Restore Blueprint defaults","reset") {skin=InterfaceSkin();draw(0)})
        note("Apply activates the preview. Cancel discards changes to the active interface.")
    }
    private fun draw(index:Int,top:Boolean=true) {
        currentTab=index
        val y=if(top)0 else scroll.scrollY
        content.removeAllViews()
        for(i in categories.indices)tabs.getChildAt(i).isSelected=index==i
        when(index) {
            0 -> looks()
            1 -> typography()
            2 -> controls()
            3 -> home()
            4 -> stages()
            else -> slots()
        }
        update()
        scroll.post { scroll.scrollTo(0,y) }
    }
    fun show(initial:InterfaceSkin?=null) {
        if(initial!=null)skin=initial.copy()
        categories.forEachIndexed { i,name ->
            tabs.addView(Button(a).apply {
                text=name
                tag="ui_tab_$i"
                setOnClickListener { WorkflowTouch.action(it);draw(i) }
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                minWidth=0;minimumWidth=0;setPadding(0,px(4),0,px(4))
            })
        }
        val config=a.resources.configuration
        val compact=config.screenHeightDp<570 || config.fontScale>1.22f
        val fixed=if(compact) LinearLayout(a).apply { orientation=LinearLayout.VERTICAL } else root
        fixed.addView(WorkflowSetup.button(a,"Liquid Glass  /  Camera 92 Classic","glass93"){GlassStudio93.open(a)})
        fixed.addView(preview,LinearLayout.LayoutParams(-1,px(95)))
        fixed.addView(status)
        fixed.addView(tabs)
        if(compact) {
            scroll.removeView(content);fixed.addView(content);scroll.addView(fixed)
        }
        root.addView(scroll,LinearLayout.LayoutParams(-1,-2))
        draw(0)
        dialog=DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Interface Studio").setView(root)
            .setNegativeButton("Cancel",null).setPositiveButton("Apply",null).show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).apply {
            tag="ui_apply"
            setOnClickListener {
                if(skin.contrast()<4.5)return@setOnClickListener
                InterfaceSkin.install(a,skin)
                if(WidgetDeck.saved(a,false)==null)WidgetDeck.refreshHome(a)
                dialog.dismiss()
                applyChange()
            }
        }
        update()
    }
}
