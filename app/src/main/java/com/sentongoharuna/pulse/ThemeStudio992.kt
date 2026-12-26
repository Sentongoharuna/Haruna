@file:Suppress("DEPRECATION")
package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.view.*
import android.widget.*
import androidx.camera.view.PreviewView
import java.lang.ref.WeakReference

internal class ThemeStudio992(private val a:Activity){
    companion object{
        var open=WeakReference<Dialog>(null)
    }
    private val prefs=Glass992.prefs(a)
    private var draft=Glass992.current(a)
    private val dialog=Dialog(a)
    private val panel=box()
    private val list=box()
    private val scroll=ScrollView(a)
    private val sample=line()
    private val nav=line()
    private val library=prefs.all.mapNotNull{(k,v)->if(k.startsWith("slot/")&&v is String)k.drop(5) to v else null}.toMap().toMutableMap()
    private val undo=ArrayDeque<Crystal992>()
    private val redo=ArrayDeque<Crystal992>()
    private var page=0
    private var target="edge"
    private var saved=false
    private fun dp(v:Int)=a.px15(v)
    private fun box()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun line()=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL}
    private fun text(label:String,sp:Float=14f)=TextView(a).apply{
        text=label;textSize=sp;setTextColor(Color.WHITE);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(7),dp(6),dp(7),dp(6))
    }
    private fun label(title:String){list.addView(text(title,13f).apply{setTextColor(0xffc3dbe9.toInt())})}
    private fun row()=line().also{list.addView(it)}
    private fun LinearLayout.key(id:String,name:String,on:Boolean=false,act:()->Unit):TextView{
        val v=text(name,13f).apply{
            tag="crystal.$id";gravity=Gravity.CENTER;minHeight=dp(46);isFocusable=true
            setOnClickListener{act()}
            background=GradientDrawable().apply{cornerRadius=dp(19).toFloat();setColor(if(on)0xffb3f1ff.toInt() else 0x87142334.toInt());setStroke(dp(1),0x657ba4bc)}
            if(on){setTextColor(0xff102330.toInt());typeface=Typeface.DEFAULT_BOLD}
        }
        addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
        return v
    }
    private fun remember(){
        if(undo.lastOrNull()!=draft){if(undo.size>=40)undo.removeFirst();undo.addLast(draft)}
        redo.clear()
    }
    private fun change(v:Crystal992,reset:Boolean=false){
        remember();draft=v;render(reset)
    }
    private fun update(k:String,n:Int)=change(draft.edit(k,n))
    private fun toggle(k:String,name:String,host:LinearLayout=row()){
        host.key(k,name+if(draft.on(k))" · On" else " · Off",draft.on(k)){update(k,1-draft[k])}
    }
    private fun slider(k:String,name:String){
        val range=Crystal992.range(k)
        val title=text("",14f)
        fun value(){title.text=name+"     "+draft[k]+if(k=="radius")" dp" else "%"}
        value();list.addView(title)
        list.addView(SeekBar(a).apply{
            tag="crystal.$k";contentDescription=name;max=range.last-range.first;progress=draft[k]-range.first
            Glass992.bar(this,draft)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                var drag=false
                override fun onStartTrackingTouch(b:SeekBar){drag=true;remember()}
                override fun onStopTrackingTouch(b:SeekBar){drag=false}
                override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){
                    if(!user)return
                    if(!drag)remember()
                    draft=draft.edit(k,n+range.first);value();preview()
                }
            })
        },-1,dp(42))
    }
    private fun options(k:String,names:List<String>){
        val r=row()
        names.forEachIndexed{i,title->r.key(k+i,title,i==draft[k]){update(k,i)}}
    }
    private fun preview(){
        sample.removeAllViews()
        val t=if(draft["preset"]==9)Crystal992().edit("buttons",100).edit("cards",100) else draft
        for((key,title)in listOf("buttons" to "◉  Focus","cards" to "ISO  400","notices" to "DU  •  LIVE")){
            val v=sample.key("sample$key",title){}
            v.background=Glass992.outlined(v,Glass992.control(v,t,key,key=="buttons"),t)
            Glass992.type(v,t)
            v.contentDescription="Preview $title"
        }
        dialog.window?.let{w->
            w.setDimAmount(if(LensGlass16.pane(a)==null)t["shade"]/100f else 0f)
            if(Build.VERSION.SDK_INT>=31&&a.windowManager.isCrossWindowBlurEnabled&&Glass93.budget(a)!=2){
                w.setBackgroundBlurRadius(if(t.on("steady"))0 else dp(t["blur"]*24/100))
            }
        }
    }
    fun show(){
        if(open.get()?.isShowing==true||a.isFinishing||a.isDestroyed)return
        open=WeakReference(dialog)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        panel.tag="crystal992";panel.setPadding(dp(12),dp(10),dp(12),dp(10))
        panel.background=GradientDrawable().apply{cornerRadius=dp(27).toFloat();setStroke(dp(1),0x86c8e6f8.toInt());setColor(0xca08121c.toInt())}
        val top=line();panel.addView(top)
        top.addView(text("DU   /   Glass studio",18f).apply{typeface=Typeface.DEFAULT_BOLD},LinearLayout.LayoutParams(0,-2,2.6f))
        top.key("undo","Undo"){if(undo.isNotEmpty()){redo.addLast(draft);draft=undo.removeLast();render()}}
        top.key("redo","Redo"){if(redo.isNotEmpty()){undo.addLast(draft);draft=redo.removeLast();render()}}
        panel.addView(sample);panel.addView(nav)
        scroll.addView(list);panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val bottom=line();panel.addView(bottom)
        bottom.key("cancel","Cancel"){dialog.dismiss()}
        bottom.key("default","Default"){change(Crystal992(),true)}
        bottom.key("apply","Apply",true){
            val e=prefs.edit()
            prefs.all.keys.filter{it.startsWith("slot/")}.forEach{e.remove(it)}
            library.forEach{(k,v)->e.putString("slot/"+k,v)}
            e.apply();Glass992.save(a,draft);saved=true;dialog.dismiss()
        }
        dialog.setContentView(panel)
        val w=requireNotNull(dialog.window)
        w.setBackgroundDrawable(ColorDrawable(0));w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        w.setGravity(Gravity.BOTTOM or Gravity.END)
        dialog.setOnDismissListener{
            if(open.get()===dialog)open.clear()
            if(!a.isDestroyed&&!a.isFinishing&&saved){
                LensGlass16.resume(a,true)
                LensGlass16.pane(a)?.let{GlassSurface16.paint(it.page992(),LensGlass16.mix(a))}
                (a as? DevelopUgandaCameraActivity)?.applyFinderShade19()
                (a as? Cinema94)?.restyle20()
                Controls952.paint(a.window.decorView,Controls952.enabled(a))
                IconDock973.forHost(a)?.redraw()
            }
        }
        dialog.show()
        val root=a.window.decorView
        w.setLayout(minOf(dp(485),root.width.coerceAtLeast(dp(260))),minOf(dp(700),maxOf(dp(240),root.height*88/100)))
        render(true)
    }
    private fun render(reset:Boolean=false){
        val y=if(reset)0 else scroll.scrollY
        nav.removeAllViews();list.removeAllViews()
        listOf("Looks","Glass","Colour","Style","Tools").forEachIndexed{i,n->nav.key("page$i",n,page==i){page=i;render(true)}}
        preview()
        if(page!=0&&draft["preset"]==9){
            label("Original uses your previous Glass settings.")
            row().key("enable","Start with Crystal Clear"){change(Crystal992())}
            return
        }
        when(page){
            0->{
                label("DU   /   "+draft.label()+"     ·     Preview above, then Apply")
                Crystal992.names.indices.chunked(2).forEach{pair->
                    val r=row()
                    for(i in pair){
                        val p=Crystal992.preset(i)
                        val b=r.key("look$i",Crystal992.names[i],i==draft["preset"]){change(p)}
                        val swatch=GradientDrawable().apply{
                            shape=GradientDrawable.OVAL;setColor(p.col("edge"));setStroke(dp(1),Color.DKGRAY);setBounds(0,0,dp(14),dp(14))
                        }
                        b.setCompoundDrawables(swatch,null,null,null)
                    }
                }
                label("PERSONAL THEMES   /   "+library.size+" of 24")
                row().apply{
                    key("save","Save"){store(draft.encode())}
                    key("import","Import"){file(false)}
                    key("export","Export"){file(true)}
                }
                library.toSortedMap().forEach{(name,data)->row().apply{
                    key("use$name",name){load(data)}
                    key("manage$name","Manage"){AlertDialog.Builder(a).setTitle(name).setItems(arrayOf("Rename","Duplicate","Delete")){_,i->
                        when(i){0->store(data,name);1->store(data);2->{library.remove(name);render()}}
                    }.show()}
                }}
            }
            1->{
                label("TRANSPARENCY   /   100% is fully clear")
                for((k,n) in listOf("buttons" to "Buttons","cards" to "Individual cards","panels" to "Page panels","menus" to "Menus","notices" to "Island notices",
                    "shade" to "Dim while open","blur" to "Glass blur","light" to "Ring light","intensity" to "Active icon intensity"))slider(k,n)
                label("Blur uses Android support where available. Camera exposure and saved video stay unchanged.")
            }
            2->{
                label("COLOUR   /   Tap a component to open the spectrum")
                Crystal992.pigments.entries.chunked(2).forEach{pair->
                    val r=row()
                    pair.forEach{(k,n)->
                        val v=r.key("pigment$k",n+"  "+Rgb18.hex(draft.col(k)),target==k){
                            target=k;Spectrum18.open(a,n,draft.col(k)){pick(it)}
                        }
                        v.background=GradientDrawable().apply{setColor(draft.col(k));cornerRadius=dp(16).toFloat();setStroke(dp(if(k==target)2 else 1),if(k==target)Color.WHITE else Color.GRAY)}
                        v.setTextColor(if(androidx.core.graphics.ColorUtils.calculateLuminance(draft.col(k))>.28)Color.BLACK else Color.WHITE)

                    }
                }
                label("SAMPLE INTO   /   "+Crystal992.pigments[target])
                row().apply{
                    key("target","Target"){AlertDialog.Builder(a).setItems(Crystal992.pigments.values.toTypedArray()){_,i->target=Crystal992.pigments.keys.elementAt(i);render()}.show()}
                    key("photo","Photo"){photo()}
                    key("live","Camera"){live()}
                }
                toggle("override","Use custom dock icon colour")
                label("GRADIENT   /   Buttons or cards → colour stops")
                row().apply{for(i in 2..4)key("count$i","$i stops",draft["stops"]==i){update("stops",i)}}
                row().apply{listOf("↓","↙","←","↖","↑","↗","→","↘").forEachIndexed{i,n->key("dir$i",n,i==draft["angle"]){update("angle",i)}}}
                slider("blend","Gradient strength")
            }
            3->{
                label("SHAPE   /   Round, square, pill, rectangle or custom")
                options("shape",listOf("◯","▢","Pill","▭","Free"))
                if(draft["shape"]==4)slider("radius","Corner radius")
                slider("size","Type size");options("weight",listOf("Original","Medium","Bold"))
                slider("spacing","Letter spacing");toggle("digits","Aligned numeric readings")
                label("MOTION   /   Dock and Cinematic Island")
                slider("speed","Speed");slider("bounce","Bounce");slider("move","Movement");slider("breath","Breathing")
                toggle("still","Reduce motion")
            }
            4->{
                label("VISIBILITY   /   Controls only")
                toggle("sun","Outdoor contrast");toggle("halo","Text outline");toggle("bold","Strong rings")
                toggle("labels","Large touch targets");toggle("steady","Lightweight glass")
                toggle("avoid","Avoid detected subjects");toggle("quiet","Quiet recording")
                toggle("progress","Show task progress");toggle("short","Workflow shortcut")
                row().key("previous","Restore previous appearance"){load(prefs.getString("back","").orEmpty())}
                label("Hold Glass in Cinematic to return here. Default restores Crystal Clear. Original restores the previous style system.")
            }
        }
        scroll.post{scroll.scrollTo(0,y)}
    }
    private fun pick(rgb:Int){
        val t=draft.edit(target,rgb and 0xffffff)
        change(if(target=="icon")t.edit("override",1) else t)
    }
    private fun store(data:String,old:String?=null){
        a.name20("Theme name",old.orEmpty()){name->
            if(old==null&&library.size>=24||name!=old&&name in library)a.notice20("Choose an unused name or free a slot")
            else{if(old!=null)library.remove(old);library[name]=data;render()}
        }
    }
    private fun load(data:String){
        val t=Crystal992.decode(data)
        if(t==null)a.notice20("No valid DU 99.2 theme found")else change(t,true)
    }
    private fun file(export:Boolean){
        val f=LookFile20()
        val data=draft.encode()
        f.result={uri->
            kotlin.concurrent.thread(name="DU glass file"){
                val result=runCatching{
                    val r=a.contentResolver
                    if(export){requireNotNull(r.openOutputStream(uri,"wt")).bufferedWriter().use{it.write(data)};""}
                    else requireNotNull(r.openInputStream(uri)).bufferedReader().use{reader->
                        val out=StringBuilder()
                        while(true){val n=reader.read();if(n<0)break;require(out.length<4096);out.append(n.toChar())}
                        out.toString()
                    }
                }
                a.runOnUiThread{if(dialog.isShowing)result.fold({if(export)a.notice20("Theme exported")else load(it)},{a.notice20("Unable to read or write this theme")})}
            }
        }
        runCatching{
            a.fragmentManager.beginTransaction().add(f,"theme992").commitNow()
            f.startActivityForResult(Intent(if(export)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType(if(export)"text/plain" else "*/*").apply{
                    if(export)putExtra(Intent.EXTRA_TITLE,"DU-glass.txt")},20)
        }.onFailure{a.notice20("Document picker unavailable")}
    }
    private fun photo(){
        val f=ColourPhoto18()
        f.result={uri->if(uri!=null&&uri.scheme=="content")kotlin.concurrent.thread(name="DU local palette"){
            val rgb=runCatching{
                val b=readColourPhoto18(a,uri)
                try{
                    val tiny=Bitmap.createScaledBitmap(b,96,96,true)
                    try{Crystal992.palette(IntArray(9216).also{tiny.getPixels(it,0,96,0,0,96,96)})}
                    finally{if(tiny!==b)tiny.recycle()}
                }finally{b.recycle()}
            }.getOrNull()
            a.runOnUiThread{
                if(dialog.isShowing){
                    if(rgb.isNullOrEmpty())a.notice20("No colours found")
                    else{
                        val options=box()
                        val d=AlertDialog.Builder(a).setTitle("Photo palette").setView(options).create()
                        for(c in rgb)options.addView(text(Rgb18.hex(c)).apply{
                            gravity=Gravity.CENTER;setTextColor(if(androidx.core.graphics.ColorUtils.calculateLuminance(c or Color.BLACK)>.3)Color.BLACK else Color.WHITE);setBackgroundColor(c or Color.BLACK);setOnClickListener{d.dismiss();pick(c)}
                        },-1,dp(48))
                        options.addView(Button(a).apply{text="Use palette as gradient";setOnClickListener{
                            d.dismiss()
                            var t=draft.edit("stops",rgb.size.coerceIn(2,4)).edit("blend",100)
                            t.stops().forEachIndexed{i,k->t=t.edit(k,rgb[i%rgb.size])}
                            change(t)
                        }})
                        d.show()
                    }
                }
            }
        }}
        runCatching{a.fragmentManager.beginTransaction().add(f,"photo992").commitNow();f.choose()}.onFailure{a.notice20("Photo picker unavailable")}
    }
    private fun live(){
        // The Studio sits above the camera. Let the operator aim with the page out of the way.
        val overlay=FrameLayout(a)
        val parent=a.findViewById<FrameLayout>(android.R.id.content)
        fun finish(){
            parent.removeView(overlay)
            if(!a.isFinishing&&!a.isDestroyed)dialog.show()
        }
        val cross=text("＋",32f).apply{gravity=Gravity.CENTER;setBackgroundColor(0x68071018)}
        val actions=line()
        actions.key("exitSample","Cancel"){finish()}
        actions.key("captureSample","Sample centre",true){finish();sampleLive()}
        overlay.isClickable=true
        overlay.addView(cross,FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER))
        overlay.addView(actions,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM).apply{bottomMargin=dp(60)})
        overlay.isFocusableInTouchMode=true
        overlay.setOnKeyListener{_,key,event->
            if(key!=KeyEvent.KEYCODE_BACK)false else{if(event.action==KeyEvent.ACTION_UP)finish();true}
        }
        parent.addView(overlay,-1,-1)
        dialog.hide()
        overlay.requestFocus()
    }
    private fun sampleLive(){
        fun find(v:View):PreviewView?{
            if(v is PreviewView&&v.isShown&&v.previewStreamState.value==PreviewView.StreamState.STREAMING)return v
            if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it}
            return null
        }
        val frame=runCatching{find(a.window.decorView)?.bitmap}.getOrNull()?:return a.notice20("Open a live camera first")
        val c=try{sample20(frame,frame.width/2,frame.height/2,2)}finally{frame.recycle()}
        if(c!=null){pick(c);a.notice20("Sampled "+Rgb18.hex(c))}else a.notice20("Aim at the centre and try again")
    }
}
