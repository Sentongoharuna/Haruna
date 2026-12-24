@file:Suppress("DEPRECATION")
package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.lang.ref.WeakReference

/** Only appearance data travels with a look. No labels, file paths, accounts or device settings. */
internal data class Look20(val raw:GlassMix16,val steady:Boolean,val layout:Int,val left:Boolean,
    val pause:Boolean,val rings:Map<String,CardPaint17>){
    val active get()=if(steady)raw.fixed() else raw
    fun encode():String{
        val cards=JSONObject()
        rings.forEach{(id,p)->if(id!="clipboard")cards.put(token(id),p.encode())}
        return JSONObject().put("du",1).put("mix",raw.look()).put("live",raw.live)
            .put("lens",raw.camera).put("overlay",raw.cinema).put("default",steady)
            .put("layout",layout).put("left",left).put("pause",pause).put("rings",cards).toString()
    }
    companion object{
        private val pattern=Regex("@[0-9a-f]{64}")
        private val ids=mutableMapOf<String,String>()
        fun token(id:String):String=if(id.startsWith("@"))id else ids.getOrPut(id){
            "@"+java.math.BigInteger(1,java.security.MessageDigest.getInstance("SHA-256")
                .digest(id.toByteArray())).toString(16).padStart(64,'0')
        }
        fun parse(data:String):Look20{
            require(data.length<=262144)
            val j=JSONObject(data)
            require(j.length()==10 && j.get("du")==1)
            fun number(k:String)=(j.get(k) as Int).also{require(it in 0..2)}
            val m=GlassMix16().recall(j.get("mix") as String)
            require(m.look()==j.get("mix"))
            val cards=j.getJSONObject("rings")
            require(cards.length()<=1200)
            val edits=cards.keys().asSequence().associateWith{id->
                require(pattern.matches(id))
                requireNotNull(CardPaint17.decode(cards.get(id) as String))
            }
            return Look20(m.copy(live=j.get("live") as Boolean,camera=number("lens"),
                cinema=j.get("overlay") as Boolean,steady=false),j.get("default") as Boolean,
                number("layout"),j.get("left") as Boolean,j.get("pause") as Boolean,edits)
        }
    }
}

internal data class Draft20(val look:Look20,val quick:String,val library:Map<String,String>,val palette:Map<String,String>,val finder:Finder952=Finder952())
internal class Session20(a:Activity,initial:Draft20){
    val host=WeakReference(a)
    var selected:Slot17?=null
    var page=0
    var position=0
    fun resume(previous:Session20){
        value=previous.value
        selected=previous.selected
        page=previous.page;position=previous.position
        past.addAll(previous.past);future.addAll(previous.future)
        Cards17.invalidate()
    }
    var value=initial
        private set
    val look get()=value.look
    private val past=ArrayDeque<Draft20>()
    private val future=ArrayDeque<Draft20>()
    val undo get()=past.isNotEmpty()
    val redo get()=future.isNotEmpty()
    var dragging=false
    private var grouped=false
    fun set(new:Draft20){
        if(new==value)return
        if(!dragging || !grouped){
            if(past.size==40)past.removeFirst()
            past.addLast(value)
        }
        grouped=dragging
        future.clear()
        move(new)
    }
    fun begin(){dragging=true;grouped=false}
    fun update(new:Look20)=set(value.copy(look=new))
    private fun move(new:Draft20){
        if(look.rings!=new.look.rings)Cards17.invalidate()
        value=new
    }
    fun travel(back:Boolean){
        val src=if(back)past else future
        if(src.isEmpty())return
        (if(back)future else past).addLast(value)
        move(src.removeLast())
    }
    companion object{
        private var owner:Session20?=null
        fun currentOwner(a:Activity)=owner?.takeIf{it.host.get()===a}
        val current get()=owner?.takeIf{it.host.get()?.isDestroyed==false}
        fun prefs(c:Context)=c.applicationContext.duSharedPreferences("du.looks20",0)
        fun open(a:Activity,raw:GlassMix16,steady:Boolean,quick:String):Session20{
            val p=prefs(a)
            fun group(key:String)=p.all.mapNotNull{(k,v)->if(k.startsWith(key)&&v is String)k.removePrefix(key) to v else null}.toMap()
            val look=Look20(raw,steady,size(a),left(a),paused(a),Cards17.snapshot(a))
            return Session20(a,Draft20(look,quick,group("look/"),group("swatch/"),Finder952.read(a))).also{owner=it}
        }
        fun size(c:Context)=current?.look?.layout?:prefs(c).getInt("size",0).coerceIn(0,2)
        fun left(c:Context)=current?.look?.left?:prefs(c).getBoolean("left",false)
        fun paused(c:Context)=current?.look?.pause?:prefs(c).getBoolean("pause",false)
        fun close(a:Activity,s:Session20,save:Boolean){
            if(owner!==s)return
            owner=null
            if(save){
                val l=s.look
                s.value.finder.write(a)
                LensGlass16.persist(a,l.raw,l.steady,s.value.quick)
                Cards17.replace(a,l.rings)
                val e=prefs(a).edit().clear().putInt("size",l.layout).putBoolean("left",l.left).putBoolean("pause",l.pause)
                s.value.library.forEach{(name,data)->e.putString("look/"+name,data)}
                s.value.palette.forEach{(name,data)->e.putString("swatch/"+name,data)}
                e.apply()
            }
            Cards17.invalidate()
        }
    }
}

internal fun Activity.notice20(text:String){Toast.makeText(this,text,Toast.LENGTH_SHORT).show()}
internal fun Activity.name20(title:String,initial:String="",accept:(String)->Unit){
    val input=EditText(this).apply{setSingleLine();setText(initial);selectAll();hint="Name";filters=arrayOf(android.text.InputFilter.LengthFilter(36))}
    AlertDialog.Builder(this).setTitle(title).setView(input).setNegativeButton("Cancel",null)
        .setPositiveButton("OK"){_,_->input.text.toString().trim().takeIf{it.isNotEmpty()}?.let(accept)}.show()
}

class LookFile20:Fragment(){
    var result:((Uri)->Unit)?=null
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        if(requestCode!=20)return
        if(resultCode==Activity.RESULT_OK)data?.data?.takeIf{it.scheme=="content"}?.let{result?.invoke(it)}
        result=null
        fragmentManager?.beginTransaction()?.remove(this)?.commitAllowingStateLoss()
    }
    override fun onDestroy(){result=null;super.onDestroy()}
}
internal fun library20(a:Activity,s:Session20,refresh:()->Unit){
    val items=s.value.library
    fun write(map:Map<String,String>){
        if(map.size>24){a.notice20("Keep up to 24 looks");return}
        s.set(s.value.copy(library=map));refresh()
        a.notice20("Tap Apply to keep your changes")
    }
    fun store(title:String,data:String,old:String?=null){
        a.name20(title,old.orEmpty()){name->
            if(name!=old && name in items)a.notice20("Name already used")
            else write((if(old==null)items else items-old)+(name to data))
        }
    }
    fun preview(data:String){
        val l=runCatching{Look20.parse(data)}.getOrNull()
        if(l==null){a.notice20("Invalid or unsupported DU look");return}
        s.update(l);refresh()
    }
    fun file(export:Boolean){
        val f=LookFile20()
        val content=if(export)s.look.encode() else ""
        f.result={uri->
            kotlin.concurrent.thread(name="DU appearance document"){
                val result=runCatching{
                    val resolver=a.contentResolver
                    if(export){
                        requireNotNull(resolver.openOutputStream(uri,"wt")).use{it.write(content.toByteArray())}
                        ""
                    }else requireNotNull(resolver.openInputStream(uri)).bufferedReader().use{reader->
                        val buf=CharArray(4096)
                        val out=StringBuilder()
                        while(true){
                            val n=reader.read(buf)
                            if(n<0)break
                            require(out.length+n<=262144);out.append(buf,0,n)
                        }
                        out.toString()
                    }
                }
                a.runOnUiThread{
                    if(Session20.current===s)result.fold({if(export)a.notice20("Look exported")else preview(it)},
                        {a.notice20("Couldn’t read or write this look")})
                }
            }
        }
        try{
            a.fragmentManager.beginTransaction().add(f,"du.look20").commitNow()
            f.startActivityForResult(Intent(if(export)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").apply{
                    if(export)putExtra(Intent.EXTRA_TITLE,"DU-look.json")
                },20)
        }catch(e:RuntimeException){f.onActivityResult(20,Activity.RESULT_CANCELED,null);a.notice20("File picker unavailable")}
    }
    val names=items.keys.sorted()
    AlertDialog.Builder(a).setTitle("My looks").setItems((listOf("Save as…","Export current look","Import for preview")+names).toTypedArray()){_,i->
        when(i){
            0->store("Save as",s.look.encode())
            1->file(true)
            2->file(false)
            else->{
                val name=names[i-3];val data=items.getValue(name)
                AlertDialog.Builder(a).setTitle(name).setItems(arrayOf("Preview","Duplicate","Rename","Delete")){_,j->
                    when(j){
                        0->preview(data)
                        1->store("Duplicate",data)
                        2->store("Rename",data,name)
                        else->write(items-name)
                    }
                }.show()
            }
        }
    }.setNegativeButton("Close",null).show()
}


internal fun sizeKey20(v:TextView,mode:Int){
    val density=v.resources.displayMetrics.density
    val large=mode==2||v.resources.configuration.fontScale>1.12f
    v.maxLines=if(large)3 else 2
    v.minHeight=((if(large)64 else if(mode==1)48 else 52)*density).toInt()
    v.layoutParams=v.layoutParams.apply{height=-2}
    if(android.os.Build.VERSION.SDK_INT>=26)
        v.setAutoSizeTextTypeUniformWithConfiguration(if(large)13 else 11,if(large)18 else 14,1,android.util.TypedValue.COMPLEX_UNIT_SP)
}

internal fun locate20(a:Activity,target:Slot17){
    val dialog=LensGlass16.editor?:return
    fun find(v:View):View?{
        if(!v.isShown)return null
        if(Cards17.slot(v)?.id==target.id)return v
        if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it}
        return null
    }
    val root=a.window.decorView
    val item=find(root)?:return a.notice20("Open this control’s page first")
    val page=LensGlass16.pane(a)?.getChildAt(2)?:root.findViewWithTag<View>("cine94.overlay")
    val previous=page?.alpha
    val original=mutableMapOf<View,Point>()
    var v=item.parent
    while(v is View){
        if(v is ScrollView || v is HorizontalScrollView)original[v]=Point(v.scrollX,v.scrollY)
        v=v.parent
    }
    val win=dialog.window?:return
    val amount=win.attributes.dimAmount
    val decor=win.decorView
    val shield=View(a).apply{isClickable=true}
    (decor as? ViewGroup)?.addView(shield,-1,-1)
    decor.alpha=0f;win.setDimAmount(0f);page?.alpha=1f
    GlassSurface16.paint(item,LensGlass16.mix(a))
    item.requestRectangleOnScreen(Rect(0,0,item.width,item.height),true)
    val border=android.graphics.drawable.GradientDrawable().apply{
        setStroke((3*a.resources.displayMetrics.density).toInt(),0xffffcc66.toInt())
        cornerRadius=16*a.resources.displayMetrics.density
        setBounds(0,0,item.width,item.height)
    }
    item.overlay.add(border)
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
        item.overlay.remove(border)
        original.forEach{(view,position)->view.scrollTo(position.x,position.y)}
        (shield.parent as? ViewGroup)?.removeView(shield)
        if(dialog.isShowing){
            decor.alpha=1f;win.setDimAmount(amount)
            if(previous!=null)page.alpha=previous
        }
    },1600)
}
