package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import org.json.JSONObject

/** Preview on a private draft. Apply is the only operation that changes the appearance. */
class GlassStudio93:Activity(){
    companion object{
        fun open(a:Activity){a.startActivity(Intent(a,GlassStudio93::class.java).putExtra("camera16",LensGlass16.pane(a)!=null || CameraPreviewStyle.cameraContext(a)))}
    }
    private val a get()=this
    private lateinit var draft:MutableMap<String,Int>
    private var page=0
    private var scroll=0
    private lateinit var scroller:ScrollView
    private val tabs=listOf("Style","Island","Access","Backup")
    private val groups=listOf(
        listOf("palette","opacity","light","edge","round","blur"),
        listOf("level","rank","size","anchor","reach","double","icons","spacing"),
        listOf("power","pace","type","contrast","touch","caption","captionBack"),emptyList())
    private val notes=mapOf(
        "opacity" to "Choose Opaque for visibility outdoors. Clear reveals more of the image behind open controls.",
        "light" to "Change the highlights along panel edges without changing image exposure.",
        "edge" to "Increase the outline strength to distinguish adjacent controls.",
        "round" to "Choose the corner shape for controls that use Liquid Glass.",
        "size" to "Wide provides more room on tablets and unfolded phones.",
        "anchor" to "Keep the Island near the top, middle or bottom of your display.",
        "icons" to "Adjust the illustration beside the live status.",
        "spacing" to "Use Relaxed for more separation between Island buttons.",
        "pace" to "Reduced skips Island transitions.",
        "type" to "Enlarge live readings and tool labels. System font scaling still applies.",
        "touch" to "Choose the feel of supported controls. System haptics must be enabled.",
        "caption" to "Select a colour for meeting captions.",
        "captionBack" to "Try Black for bright scenes or busy backgrounds.",
        "blur" to "Android 12+ on supported displays. Saving power, active recording or high heat disables backdrop blur.",
        "power" to "Efficiency uses solid panels and reduces motion. Ultra allows a stronger blur on supported hardware.",
        "contrast" to "Use solid surfaces and pronounced edges. Camera monitoring retains a dark backplate.",
        "reach" to "Places the expanded Island within thumb reach. Width is limited by available screen space.",
        "palette" to "Preview the finish above. Camera preview colours and exported footage stay unchanged.",
        "rank" to "Choose an order for the four categories. Incoming calls always take precedence.",
        "level" to "Choose the first view shown when opening the DU Island.",
        "double" to "Available on the Island status strip. All shortcuts also have visible buttons."
    )
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        draft=Glass93.config(this).toMutableMap()
        if(b!=null){
            draft.keys.forEach{draft[it]=b.getInt("d.$it",draft.getValue(it))}
            page=b.getInt("page");scroll=b.getInt("scroll")
        }
        draw()
    }
    override fun onSaveInstanceState(b:Bundle){
        super.onSaveInstanceState(b)
        for((k,v) in draft)b.putInt("d.$k",v)
        b.putInt("page",page);b.putInt("scroll",scroller.scrollY)
    }
    private fun note(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun reset(base:Int){
        draft=GlassProfile93.clean(emptyMap<String,Int>()).toMutableMap()
        draft["base"]=base;page=0;scroll=0;draw()
    }
    private fun draw(){
        val glass=draft["base"]==0
        val p=if(glass)draft else GlassProfile93.clean(mapOf("palette" to 3,"opacity" to 2,"light" to 2,"round" to 2))
        val sw=Glass93.ink(this,p,false)
        val light=Color.red(sw.page)>190
        val secondary=Glass93.mix(sw.text,sw.panel,.22f)
        fun word(s:String,n:Int=15,color:Int=sw.text)=type76(s,n,color,n>=16).apply{
            maxLines=10;pad76(6,6);fontFeatureSettings="tnum";includeFontPadding=true
        }
        fun face(selected:Boolean=false)=GradientDrawable().also{
            Glass93.tint(this,it,19,p=p,swatch=sw,strong=selected,light=light)
        }
        fun action(t:String,hot:Boolean=false,fn:()->Unit)=word(t,14,if(hot)sw.accent else sw.text).apply{
            minHeight=dp76(48);gravity=Gravity.CENTER;isSelected=hot;background=face(hot)
            isFocusable=true
            accessibilityDelegate=object:View.AccessibilityDelegate(){
                override fun onInitializeAccessibilityNodeInfo(host:View,info:android.view.accessibility.AccessibilityNodeInfo){
                    super.onInitializeAccessibilityNodeInfo(host,info)
                    info.className=Button::class.java.name
                }
            }
            setOnClickListener{scroll=scroller.scrollY;Glass93.feedback(this);fn()}
        }
        val root=row76(true).apply{setBackgroundColor(sw.page);pad76(10,6)}
        val top=row76().apply{pad76(4,2)}
        top.add76(action("Back"){finish()},66)
        top.add76(word("DU   /   Appearance",17).apply{gravity=Gravity.CENTER},0,-2,1f)
        top.add76(action("Apply",true){
            Glass93.save(a,draft)
            note("Applied. Reopen existing screens to refresh their controls.")
            finish()
        }.apply{tag="glass93.apply"},74)
        root.add76(top)
        val body=row76(true)
        scroller=ScrollView(this).apply{addView(body)}
        val preview=row76(true).apply{tag="appearanceSample16";background=face();pad76(12,10)}
        val head=row76()
        head.add76(GuideArt87(this,"network"),52,52)
        head.add76(word(if(glass)GlassProfile93.names[p.getValue("palette")] else "Camera 92 Classic",20),0,-2,1f)
        preview.add76(head)
        val sample=SignalLights.read(this)
        preview.add76(word("Battery "+sample.power+"    •    "+sample.space+" free    •    "+sample.thermal,14,sw.accent)
            .apply{gravity=Gravity.CENTER;minHeight=dp76(48);background=face(true)})
        val base=row76()
        GlassProfile93.options.getValue("base").labels.forEachIndexed{i,t->
            base.add76(action(t,draft["base"]==i){draft["base"]=i;draw()}.apply{tag="glass93.base.$i"},0,-2,1f,3)
        }
        val menu=row76()
        tabs.forEachIndexed{i,t->menu.add76(action(t,i==page){page=i;scroll=0;draw()},0,-2,1f,2)}
        val fixed=if(resources.configuration.screenHeightDp>=665 && resources.configuration.fontScale<=1.2f)root else body
        fixed.add76(preview,m=4);fixed.add76(base);fixed.add76(menu)
        val camera=intent.getBooleanExtra("camera16",false)
        if(camera)body.add76(action("Camera glass   ·   Transparency & blur"){LensGlass16.show(a)})
        if(!glass)body.add76(word("Your original DU console, colours and switches are retained. Choose Liquid Glass to use the controls below.",14,secondary))
        if(page==3){
            body.add76(word("Appearance backup",19))
            body.add76(word("Save or load the base, palette, Island and access choices on these four tabs. The file excludes conversations, keys, account data and device permissions. Review a loaded profile and tap Apply.",15,secondary))
            body.add76(action("Export this draft"){file(true)},m=4)
            body.add76(action("Load appearance file"){file(false)},m=4)
            body.add76(action("Restore Liquid Glass defaults"){reset(0)},m=4)
            body.add76(action("Use Camera 92 Classic"){draft["base"]=1;draw()},m=4)
            body.add76(action("Original Interface Studio"){InterfaceStudio(this){draw()}.show()},m=4)
            body.add76(action("Original Island options"){Island89.legacyOptions(a)},m=4)
        }else{
            for(k in groups[page]){
                val opt=GlassProfile93.options.getValue(k)
                val i=draft.getValue(k)
                val b=action(opt.title+"    ·    "+opt.labels[i]){
                    AlertDialog.Builder(a).setTitle(opt.title).setSingleChoiceItems(opt.labels.toTypedArray(),i){d,j->
                        draft[k]=j;d.dismiss();draw()
                    }.setNegativeButton("Cancel",null).show()
                }
                b.tag="glass93.$k";b.requires953("Enable the glass interface to change this appearance option.").isEnabled=glass;b.gravity=Gravity.CENTER_VERTICAL;b.pad76(16,8)
                body.add76(b,m=4)
                notes[k]?.let{body.add76(word(it,13,secondary),m=2)}
            }
        }
        val w=if(resources.configuration.screenWidthDp>=700)640 else -1
        root.add76(scroller,w,0,1f);setContentView(if(camera)LensPane16(this,root) else root)
        scroller.post{scroller.scrollTo(0,scroll)}
    }
    private fun file(write:Boolean){
        val i=Intent(if(write)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
        if(write)i.putExtra(Intent.EXTRA_TITLE,"DU-appearance.json")
        runCatching{startActivityForResult(i,if(write)31 else 32)}.onFailure{note("No file picker available")}
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        val uri=data?.data?:return
        if(result!=RESULT_OK||code !in 31..32||uri.scheme!="content")return
        val copy=HashMap(draft)
        Thread{
            val read=runCatching{
                if(code==31){
                    val json=JSONObject().put("format","du.appearance.93").put("settings",JSONObject(copy))
                    requireNotNull(contentResolver.openOutputStream(uri,"wt")).use{it.write(json.toString().toByteArray())}
                    null
                }else{
                    val text=requireNotNull(contentResolver.openInputStream(uri)).bufferedReader().use{reader->
                        buildString{while(true){val v=reader.read();if(v<0)break;require(length<8192);append(v.toChar())}}
                    }
                    val json=JSONObject(text);require(json.getString("format")=="du.appearance.93")
                    val values=json.getJSONObject("settings")
                    GlassProfile93.decode(values.keys().asSequence().associateWith{values.get(it)})
                }
            }
            runOnUiThread{
                if(!isDestroyed && !isFinishing)read.onSuccess{values->
                    if(values!=null){draft=values.toMutableMap();page=0;scroll=0;draw();note("Loaded for review. Tap Apply to use.")}
                    else note("Appearance saved")
                }.onFailure{note("Cannot read or write this DU appearance file")}
            }
        }.start()
    }
}
