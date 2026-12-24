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
    val weight:Int=1,val corners:Int=1
){
    fun encode()=listOf(tone,amount,rim,strength,weight,corners).joinToString(",")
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
            if(v.size!=6 || !valid(v[0]) || v[1] !in 0..100 || !valid(v[2]) ||
                v[3] !in 0..100 || v[4] !in 0..2 || v[5] !in 0..2)return null
            return CardPaint17(v[0],v[1],v[2],v[3],v[4],v[5])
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
    fun save(c:Context,id:String,paint:CardPaint17?){
        read(c)
        val e=prefs(c).edit()
        if(paint==null){choices.remove(id);e.remove(id)}
        else{choices[id]=paint;e.putString(id,paint.encode())}
        e.apply()
        if(id!="clipboard")version++
    }
    fun clear(c:Context){
        prefs(c).edit().clear().apply()
        choices.clear()
        version++
    }
    fun custom(id:String)=choices[id]
    fun pick(s:Slot17,m:GlassMix16):CardPaint17?{
        if(m.steady)return null
        val own=choices[s.id]?:choices[s.base]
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
            cornerRadius=d*when(p.corners){0->26f;1->14f;else->4f}
            val thickness=when(p.weight){0->.55f;2->1.7f;else->.95f}
            val line=if(pressed)m.highlight() else ColorUtils.setAlphaComponent(
                if(p.rim==0 && p.tone>=0)ColorUtils.blendARGB(border,Color.WHITE,.46f) else border,p.strength*255/100)
            setStroke(((thickness+if(pressed).6f else 0f)*d+.5f).toInt().coerceAtLeast(1),line)
        }
    }
    fun drawable(v:View,s:Slot17,p:CardPaint17,m:GlassMix16)=StateListDrawable().apply{
        val active=surface(v.context,s,p,m,true)
        for(attr in intArrayOf(android.R.attr.state_pressed,android.R.attr.state_focused,android.R.attr.state_selected,android.R.attr.state_activated))
            addState(intArrayOf(attr),active)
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
    private fun current()=Cards17.stock(target,mix())
    private fun save(p:CardPaint17?){
        if(!mix().live || mix().steady)enable()
        Cards17.save(a,target.id,p)
        refresh()
    }
    fun refresh(){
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
    private fun choose(){
        val items=linkedMapOf(Cards17.all.id to Cards17.all,Cards17.keys.id to Cards17.keys)
        fun visit(v:View){
            Cards17.slot(v)?.let{items[it.id]=it}
            if(v is ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))
        }
        visit(a.window.decorView)
        val input=EditText(a).apply{hint="Find a card or button";isSingleLine=true;tag="cards17.search"}
        val list=ListView(a)
        val body=LinearLayout(a).apply{
            orientation=LinearLayout.VERTICAL;setPadding(px(12),px(4),px(12),px(6))
            addView(input,-1,-2);addView(list,-1,px(330))
        }
        val dialog=AlertDialog.Builder(a).setTitle("Choose what to style").setView(body).setNegativeButton("Cancel",null).create()
        fun filter(q:String){
            val matches=items.values.filter{it.title.contains(q,true)||it.group.contains(q,true)}
            val rows=matches.map{
                val name=if(it.id==it.base)it.title else (if(it.key)"Button" else "Card")+"  ·  "+it.group+"  /  "+it.title
                if(Cards17.custom(it.id)!=null)"✓   "+name else name
            }
            list.adapter=ArrayAdapter(a,android.R.layout.simple_list_item_1,rows)
            list.setOnItemClickListener{_,_,i,_->target=matches[i];refresh();dialog.dismiss()}
        }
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
            t.text="$title    $n%"
            b.progress=n
            b.progressTintList=android.content.res.ColorStateList.valueOf(mix().highlight())
            b.thumbTintList=b.progressTintList
        }
        b.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(b:SeekBar){}
            override fun onStopTrackingTouch(b:SeekBar){}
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
        heading("CORNERS")
        row().apply{for((i,n) in listOf("Capsule","Soft","Square").withIndex())
            chip("shape$i",n,{current().corners==i}){save(current().copy(corners=i))}}
        heading("RING WIDTH")
        row().apply{for((i,n) in listOf("Fine","Regular","Bold").withIndex())
            chip("weight$i",n,{current().weight==i}){save(current().copy(weight=i))}}
        val memory=row()
        memory.chip("copy","Copy"){
            Cards17.save(a,"clipboard",current().copy(tone=current().colour(target)))
            Toast.makeText(a,"Style copied",Toast.LENGTH_SHORT).show()
            refresh()
        }
        val paste=memory.chip("paste","Paste"){Cards17.custom("clipboard")?.let{save(it)}}
        fields.add{paste.isEnabled=Cards17.custom("clipboard")!=null;paste.alpha=if(paste.isEnabled)1f else .55f}
        memory.chip("default","Default"){save(null)}
        val clear=row()
        clear.chip("clear","Ring only"){save(current().copy(amount=0));rim=true;refresh()}
        clear.chip("resetAll","Reset all styles"){
            AlertDialog.Builder(a).setTitle("Reset all card and button styles?")
                .setMessage("This clears individual colours, corners and borders. Your camera and saved look stay the same.")
                .setNegativeButton("Cancel",null).setPositiveButton("Reset styles"){_,_->
                    Cards17.clear(a);refresh()
                }.show()
        }
        refresh()
    }
}
