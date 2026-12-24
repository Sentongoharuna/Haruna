package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils

/** Stable IDs use the setting or destination, never the current reading or screen position. */
internal data class Slot17(val id:String,val title:String,val group:String,val key:Boolean=false){
    val base get()=if(key)"allKeys" else "allCards"
    val colour get()=when(group.lowercase()){
        "prepare"->3
        "shoot","cinematic"->2
        "direct"->8
        "review"->6
        "deliver"->4
        "advanced"->10
        "settings"->7
        else->1
    }
}

internal data class CardPaint17(
    val tone:Int=0,val amount:Int=24,val rim:Int=0,val strength:Int=68,
    val weight:Int=1,val corners:Int=1,val line:Int=-1,val radius:Int=-1,val pressed:Int=0
){
    fun encode()=listOf(tone,amount,rim,strength,weight,corners,line,radius,pressed).joinToString(",")
    fun colour(slot:Slot17)=if(tone==0)slot.colour else tone
    fun rgb(slot:Slot17,ring:Boolean):Int{
        val code=if(ring && rim!=0)rim else colour(slot)
        return if(Rgb18.valid(code))code else colours[code] or Color.BLACK
    }
    companion object{
        private fun valid(n:Int)=n in colours.indices || Rgb18.valid(n)
        val labels=listOf("Auto","Azure","Teal","Amber","Mint","Coral","Violet","Blue","Rose","Lime","Lilac","Ice")
        val colours=intArrayOf(0x9cb6d4,0x3388db,0x00aaaf,0xdf8c16,0x1aab72,0xf76d51,
            0x9554e8,0x535de8,0xd94488,0x82b830,0xb97bef,0xaad3e6)
        fun decode(raw:String?):CardPaint17?{
            val v=raw?.split(",")?.map{it.toIntOrNull()?:return null}?:return null
            if((v.size!=6 && v.size!=9) || !valid(v[0]) || v[1] !in 0..100 || !valid(v[2]) ||
                v[3] !in 0..100 || v[4] !in 0..2 || v[5] !in 0..2)return null
            val p=CardPaint17(v[0],v[1],v[2],v[3],v[4],v[5])
            if(v.size==6)return p
            if(v[6] !in -1..100 || v[7] !in -1..100 || (v[8]!=0 && !Rgb18.valid(v[8])))return null
            return p.copy(line=v[6],radius=v[7],pressed=v[8])
        }
    }
}

internal object Cards17 {
    val all=Slot17("allCards","All cards","Workflow")
    val keys=Slot17("allKeys","All buttons","Workflow",true)
    fun route(r:WorkflowRoute)=Slot17("route/"+r.id,r.title,r.stage)
    fun tag(v:View,s:Slot17){v.setTag(R.id.lens_card17,s)}
    fun slot(v:View)=v.getTag(R.id.lens_card17) as? Slot17
    private fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.individual.cards17",0)
    private val choices=mutableMapOf<String,CardPaint17>()
    private var loaded=false
    var version=0
        private set
    fun read(c:Context){
        if(loaded)return
        for((id,value) in prefs(c).all)CardPaint17.decode(value as? String)?.let{choices[id]=it}
        loaded=true
    }
    fun invalidate(){version++}
    fun snapshot(c:Context):Map<String,CardPaint17>{read(c);return choices.toMap()}
    fun replace(c:Context,values:Map<String,CardPaint17>){
        if(values==choices)return
        choices.clear();choices.putAll(values)
        val e=prefs(c).edit().clear()
        values.forEach{(id,p)->e.putString(id,p.encode())}
        e.apply();version++
    }
    fun patch(c:Context,ids:Set<String>,p:CardPaint17?,activate:Boolean=true){
        read(c)
        val session=Session20.current
        val values=(session?.look?.rings?:choices).toMutableMap()
        for(id in ids){
            values.remove(Look20.token(id))
            if(p==null)values.remove(id) else values[id]=p
        }
        if(session==null){replace(c,values);return}
        val l=session.look
        session.update(if(activate)l.copy(rings=values,raw=l.raw.copy(live=true),steady=false) else l.copy(rings=values))
    }
    fun save(c:Context,id:String,paint:CardPaint17?)=patch(c,setOf(id),paint,id!="clipboard")
    fun clear(c:Context){
        val s=Session20.current
        if(s!=null)s.update(s.look.copy(rings=emptyMap()))else replace(c,emptyMap())
    }
    fun custom(id:String):CardPaint17?{
        val values=Session20.current?.look?.rings?:choices
        return values[id]?:if(values.isEmpty())null else values[Look20.token(id)]
    }
    fun pick(s:Slot17,m:GlassMix16):CardPaint17?{
        if(m.steady)return null
        val own=custom(s.id)?:custom(s.base)
        if(own!=null)return own
        if(s.key)return null
        return CardPaint17(strength=m.edge,weight=m.weight,corners=if(m.shape==2)2 else 1)
    }
    fun stock(s:Slot17,m:GlassMix16)=pick(s,m)?:CardPaint17(amount=0,strength=m.edge,weight=m.weight,corners=m.shape)
    fun surface(c:Context,s:Slot17,p:CardPaint17,m:GlassMix16,pressed:Boolean=false):GradientDrawable{
        val d=c.resources.displayMetrics.density
        val shade=p.rgb(s,false)
        val border=p.rgb(s,true)
        val alpha=p.amount*255/100
        // Exact sRGB at full strength. Only the individual ring and its interior receive paint.
        return GradientDrawable().apply{
            setColor(ColorUtils.setAlphaComponent(shade,alpha))
            cornerRadius=d*if(p.radius>=0)p.radius*.4f else when(p.corners){0->26f;1->14f;else->4f}
            val thickness=if(p.line>=0).25f+.0475f*p.line else when(p.weight){0->.55f;2->1.7f;else->.95f}
            val line=if(pressed)p.pressed.takeIf{it!=0}?:m.highlight() else ColorUtils.setAlphaComponent(
                if(p.rim==0 && p.tone>=0)ColorUtils.blendARGB(border,Color.WHITE,.46f) else border,p.strength*255/100)
            setStroke(((thickness+if(pressed).6f else 0f)*d+.5f).toInt().coerceAtLeast(1),line)
        }
    }
    fun drawable(v:View,s:Slot17,p:CardPaint17,m:GlassMix16)=StateListDrawable().apply{
        addState(intArrayOf(android.R.attr.state_pressed),surface(v.context,s,p,m,true))
        addState(intArrayOf(android.R.attr.state_focused),surface(v.context,s,p.copy(pressed=0),m,true))
        addState(intArrayOf(),surface(v.context,s,p,m))
    }
}

/** An editor shared by the Cards tab and the long-press Workflow menu. */
internal class CardEditor17(private val a:Activity,private val box:LinearLayout,
    focus:Slot17?,private val mix:()->GlassMix16,private val enable:()->Unit){
    private val d=a.resources.displayMetrics.density
    private fun px(n:Int)=(n*d+.5f).toInt()
    private var target=focus?:Cards17.all
    private val fields=mutableListOf<()->Unit>()
    private var changing=false
    private fun current()=Cards17.custom(target.id)?:Cards17.custom(target.base)?:Cards17.stock(target,mix())
    private fun save(p:CardPaint17?){
        Cards17.save(a,target.id,p)
        enable()
    }
    fun refresh(){
        Session20.current?.selected=target
        changing=true
        try{fields.forEach{it()}}finally{changing=false}
    }
    private fun row()=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL;box.addView(this,-1,-2)}
    private fun label(title:String,sz:Float=14f)=TextView(a).apply{
        text=title;textSize=sz;typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        setTextColor(Color.WHITE);setPadding(px(5),px(4),px(5),px(4));gravity=Gravity.CENTER_VERTICAL
        background=GlassInk17(this)
    }
    private fun heading(title:String){
        val text=label(title,12f).apply{letterSpacing=.09f}
        box.addView(text)
        fields.add{text.setTextColor(mix().highlight())}
    }
    private fun LinearLayout.chip(id:String,title:String,on:()->Boolean={false},run:()->Unit):TextView{
        val v=label(title).apply{
            tag="cards17."+id;isFocusable=true;minHeight=px(48);gravity=Gravity.CENTER
            setOnClickListener{WorkflowTouch.action(it);run()}
        }
        addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(px(2),px(3),px(2),px(3))})
        fields.add{
            val m=mix()
            v.isSelected=on()
            v.background=android.graphics.drawable.LayerDrawable(arrayOf(LensGlass16.plate(a,0,true,m,v.isSelected),GlassInk17(v)))
            v.setTextColor(if(v.isSelected)m.highlight() else Color.WHITE)
        }
        return v
    }
    private fun choose(batch:Boolean=false){
        val items=linkedMapOf(Cards17.all.id to Cards17.all,Cards17.keys.id to Cards17.keys)
        fun visit(v:View){
            Cards17.slot(v)?.let{items[it.id]=it}
            if(v is ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))
        }
        visit(a.window.decorView)
        val input=EditText(a).apply{hint="Find a card or button";isSingleLine=true;tag="cards17.search"}
        val list=ListView(a)
        val edited=CheckBox(a).apply{text="Edited only";minHeight=px(48);tag="cards17.edited"}
        val picked=mutableSetOf<String>()
        val body=LinearLayout(a).apply{
            orientation=LinearLayout.VERTICAL;setPadding(px(12),px(4),px(12),px(6))
            addView(input,-1,-2);addView(edited);addView(list,-1,px(300))
        }
        val builder=AlertDialog.Builder(a).setTitle(if(batch)"Copy style to…" else "Choose a control")
            .setView(body).setNegativeButton("Cancel",null)
        if(batch)builder.setPositiveButton("Copy style"){_,_->
            if(picked.isNotEmpty()){
                val p=current()
                Cards17.patch(a,picked,p.copy(tone=p.colour(target)))
                enable()
            }
        }
        val dialog=builder.create()
        fun filter(q:String){
            val matches=items.values.filter{(!batch||it.id!=it.base) && (!edited.isChecked||Cards17.custom(it.id)!=null)
                && (it.title.contains(q,true)||it.group.contains(q,true))}
            list.adapter=object:BaseAdapter(){
                override fun getCount()=matches.size
                override fun getItem(position:Int)=matches[position]
                override fun getItemId(position:Int)=position.toLong()
                override fun getView(position:Int,convert:View?,parent:ViewGroup):View{
                    val item=getItem(position)
                    return LinearLayout(a).apply{
                        gravity=Gravity.CENTER_VERTICAL;minimumHeight=px(58)
                        val preview=View(a)
                        val style=Cards17.custom(item.id)?:Cards17.stock(item,mix())
                        preview.background=Cards17.surface(a,item,style,mix())
                        addView(preview,px(44),px(32))
                        val kind=if(item.id==item.base)"Group" else if(item.key)"Button" else "Card"
                        addView(TextView(a).apply{
                            setPadding(px(12),px(5),px(4),px(5))
                            text=(if(item.id in picked)"✓  " else "")+item.title+"\n"+kind+"  ·  "+item.group+
                                if(Cards17.custom(item.id)!=null)"  ·  Edited" else ""
                        },LinearLayout.LayoutParams(0,-2,1f))
                    }
                }
            }
            list.setOnItemClickListener{_,_,i,_->
                val item=matches[i]
                if(batch){
                    if(!picked.add(item.id))picked.remove(item.id)
                    (list.adapter as BaseAdapter).notifyDataSetChanged()
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).text="Copy to "+picked.size
                }else{target=item;refresh();dialog.dismiss()}
            }
        }
        edited.setOnCheckedChangeListener{_,_->filter(input.text.toString())}
        input.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,k:Int){}
            override fun onTextChanged(s:CharSequence?,i:Int,n:Int,k:Int){filter(s.toString())}
            override fun afterTextChanged(s:Editable?){}
        })
        filter("");dialog.show()
    }
    private fun slider(id:String,title:String,get:(CardPaint17)->Int,write:(CardPaint17,Int)->CardPaint17){
        val t=label(title)
        val b=SeekBar(a).apply{tag="cards17."+id;contentDescription=title;max=100}
        box.addView(t);box.addView(b,-1,px(48))
        fields.add{
            val n=get(current())
            val reading=when(id){
                "width"->"%.2f dp".format(java.util.Locale.ROOT,.25f+.0475f*n)
                "radius"->"%.1f dp".format(java.util.Locale.ROOT,n*.4f)
                else->"$n%"
            }
            t.text="$title    $reading"
            b.contentDescription="$title, $reading"
            b.progress=n
            b.progressTintList=android.content.res.ColorStateList.valueOf(mix().highlight())
            b.thumbTintList=b.progressTintList
        }
        b.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(b:SeekBar){Session20.current?.begin()}
            override fun onStopTrackingTouch(b:SeekBar){Session20.current?.dragging=false}
            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){if(!changing)save(write(current(),n))}
        })
    }
    private var rim=true
    private fun colour(code:Int){
        val p=current()
        save(if(rim)p.copy(rim=code,strength=if(p.strength==0)68 else p.strength)
             else p.copy(tone=code,amount=if(p.amount==0)24 else p.amount))
    }
    private fun spectrum(photo:Boolean){
        val name=if(rim)"Ring" else "Fill"
        Spectrum18.open(a,name+"  ·  "+target.title,current().rgb(target,rim),photo,::colour)
    }
    init{
        Cards17.read(a)
        val preview=label("",16f).apply{
            tag="cards17.target";minHeight=px(58);gravity=Gravity.CENTER;isFocusable=true
            setOnClickListener{choose()}
        }
        box.addView(preview,-1,-2)
        val locate=row()
        val show=locate.chip("locate","Show on page"){locate20(a,target)}
        fields.add{show.isEnabled=target.id!=target.base;show.alpha=if(show.isEnabled)1f else .5f}
        locate.chip("batch","Copy to…"){choose(true)}
        val hint=label("",13f)
        box.addView(hint)
        fields.add{
            preview.text=target.title+"    ▾"
            val p=current()
            preview.background=android.graphics.drawable.LayerDrawable(arrayOf(Cards17.surface(a,target,p,mix()),GlassInk17(preview)))
            hint.text=if(mix().steady)"Clear rings · Editing switches to your custom colours." else if(target.id==target.base)"A card is the ring around one item. Tap above to choose it. Groups stay clear."
                else target.group+"    ·    "+if(Cards17.custom(target.id)!=null)"Custom style" else "Using defaults"
        }
        val lane=row()
        lane.chip("outline","Ring colour",{rim}){rim=true;refresh()}
        lane.chip("fill","Inside fill",{!rim}){rim=false;refresh()}
        lane.chip("clear","Ring only",{current().amount==0}){rim=true;save(current().copy(amount=0))}
        val tools=row()
        val spectrumKey=tools.chip("spectrum","Spectrum"){spectrum(false)}
        tools.chip("picture","From picture"){spectrum(true)}
        fields.add{
            val p=current()
            spectrumKey.text="Spectrum  "+Rgb18.hex(p.rgb(target,rim))
        }
        for(j in 0..1){
            val r=row()
            for(i in 6*j until 6*j+6){
                val dot=label("",12f).apply{
                    tag="cards17.tone"+i;contentDescription=CardPaint17.labels[i];isFocusable=true
                    gravity=Gravity.CENTER;setPadding(0,0,0,0)
                    setOnClickListener{
                        colour(i)
                    }
                }
                r.addView(dot,LinearLayout.LayoutParams(0,px(48),1f))
                fields.add{
                    val p=current()
                    val active=(if(rim)p.rim else p.tone)==i
                    dot.isSelected=active
                    val shape=GradientDrawable().apply{
                        shape=GradientDrawable.OVAL
                        setColor(if(i==0)0xff16243c.toInt() else Color.BLACK or CardPaint17.colours[i])
                        setStroke(if(active)px(3) else px(1),if(active)Color.WHITE else 0x8affffff.toInt())
                    }
                    dot.background=android.graphics.drawable.InsetDrawable(shape,px(6),px(6),px(6),px(6))
                    dot.text=if(i==0)"Auto" else if(active)"✓" else ""
                    dot.setTextColor(if(i==0)Color.WHITE else 0xff061322.toInt())
                }
            }
        }
        slider("edge","Ring strength",{it.strength}){p,n->p.copy(strength=n)}
        slider("amount","Fill strength",{it.amount}){p,n->p.copy(amount=n)}
        row().apply{
            chip("pressed","Pressed colour",{current().pressed!=0}){
                Spectrum18.open(a,"Pressed ring",current().pressed.takeIf{it!=0}?:mix().highlight()){save(current().copy(pressed=it))}
            }
            chip("inherit","Use accent"){save(current().copy(pressed=0))}
        }
        heading("CORNERS")
        row().apply{for((i,n) in listOf("Capsule","Soft","Square").withIndex())
            chip("shape$i",n,{current().radius<0 && current().corners==i}){save(current().copy(corners=i,radius=-1))}}
        slider("radius","Corner radius",{p->p.radius.takeIf{it>=0}?:listOf(65,35,10)[p.corners]}){p,n->p.copy(radius=n)}
        heading("RING WIDTH")
        row().apply{for((i,n) in listOf("Fine","Regular","Bold").withIndex())
            chip("weight$i",n,{current().line<0 && current().weight==i}){save(current().copy(weight=i,line=-1))}}
        slider("width","Ring thickness",{p->p.line.takeIf{it>=0}?:listOf(6,15,31)[p.weight]}){p,n->p.copy(line=n)}
        val memory=row()
        memory.chip("copy","Copy"){
            Cards17.save(a,"clipboard",current().copy(tone=current().colour(target)))
            Toast.makeText(a,"Style copied",Toast.LENGTH_SHORT).show()
            enable()
        }
        val paste=memory.chip("paste","Paste"){Cards17.custom("clipboard")?.let{save(it)}}
        fields.add{paste.isEnabled=Cards17.custom("clipboard")!=null;paste.alpha=if(paste.isEnabled)1f else .55f}
        memory.chip("default","Default"){save(null)}
        val clear=row()

        clear.chip("resetAll","Reset all styles"){
            AlertDialog.Builder(a).setTitle("Reset all card and button styles?")
                .setMessage("This clears individual colours, corners and borders. Your camera and saved look stay the same.")
                .setNegativeButton("Cancel",null).setPositiveButton("Reset styles"){_,_->
                    Cards17.clear(a);enable()
                }.show()
        }
        refresh()
    }
}
