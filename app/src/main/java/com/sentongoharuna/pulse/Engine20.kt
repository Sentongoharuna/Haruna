package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

/** Child of the running camera, including during a take. Never owns or rebinds its preview. */
internal class Engine20(val a:Activity,val p:Cam19,val host:FrameLayout,val preview:View,
    val camera:()->Camera?,val feed:IslandFeed,val mode:()->ShootMode,val collapse:()->Unit,val pickSubject:()->Unit) {
    val prefs=WorkflowSetup.prefs(a)
    fun dp(x:Int)=a.px15(x)
    val white=Color.WHITE
    val light=0xffc1d2e7.toInt()
    val mint=0xff86ead4.toInt()
    val colours=intArrayOf(0xff98c5ff.toInt(),mint,0xffffd099.toInt(),0xffc8baff.toInt(),0xfface9b2.toInt())
    var stage=0
    var n=0
    var screen=0
    var working=false
    val scope22=ClarityScope22(this)
    var take22=""
    var clarity=false
    fun overview()=if(clarity)-22 else 0
    private val wrap=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;tag="engine20_sheet";isClickable=true}
    val list=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    val status=TextView(a).apply{setTextColor(mint);textSize=14f;tag="engine20_result";setPadding(dp(9),dp(8),dp(9),dp(7));setTextIsSelectable(true)}
    val visible get()=wrap.parent!=null
    val main get()=a as? DevelopUgandaCameraActivity
    val colour get()=colours[stage]
    private val owner=a as? ComponentActivity
    private val back=object:OnBackPressedCallback(false){
        override fun handleOnBackPressed(){if(n>0&&!working)show(overview()) else close()}
    }
    val setup45=Setup45(a)
    private var slot=""
    private val picker=owner?.activityResultRegistry?.register("engine20_"+System.identityHashCode(this),ActivityResultContracts.OpenDocument()){u->
        if(u!=null && slot.isNotEmpty()){
            runCatching{a.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            put(slot,u.toString());put("result"+n,"");show(n)
        }
    }
    val motionTrace=EngineTrace(a)
    private val folder=owner?.activityResultRegistry?.register("engine20dest_"+System.identityHashCode(this),ActivityResultContracts.OpenDocumentTree()){u->
        if(u!=null){
            runCatching{a.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            put("folder",u.toString());show(71)
        }
    }
    fun chooseFolder(){folder?.launch(null)}
    var approved:Uri?=null
    var lostAt=0L
    var retryAt=0L
    // Remember the last autofocus target only for the lifetime of this camera session.
    var lastRegion40:Point?=null
    fun attach(){
        feed.engine20=java.lang.ref.WeakReference(this)
        owner?.onBackPressedDispatcher?.addCallback(owner,back)
        host.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){}
            override fun onViewDetachedFromWindow(v:View){close();motionTrace.stop(null);EngineRelay.finish(this@Engine20);folder?.unregister();picker?.unregister();setup45.close();back.remove();v.removeOnAttachStateChangeListener(this)}
        })
        if(a.intent.hasExtra("duEngine20")){
            val dest=a.intent.getIntExtra("duEngine20",0);a.intent.removeExtra("duEngine20")
            host.post{if(host.isAttachedToWindow)show(dest)}
        }
    }
    fun on(i:Int=n)=EngineIndex.on(a,p,i)
    fun read(k:String,d:String="")=Studio19.get(a,p,"e20."+k,d)
    fun put(k:String,v:String)=Studio19.put(a,p,"e20."+k,v)
    fun num(k:String,d:Int)=read(k).toIntOrNull() ?:d
    fun label(s:String,id:String="",ink:Int=white,sz:Int=15)=TextView(a).apply{
        text=s;textSize=sz.toFloat();setTextColor(ink);if(id!="")tag="engine20_"+id
        gravity=Gravity.CENTER_VERTICAL;setPadding(dp(9),dp(6),dp(9),dp(6))
    }
    fun cell(s:String,id:String,ink:Int=white,fn:()->Unit)=label(s,id,ink,14).apply{
        gravity=Gravity.CENTER;isFocusable=true;minHeight=dp(44)
        background=a.plate15(0x18132539,0xff506880.toInt(),13)
        setOnClickListener{WorkflowTouch.action(it);fn()}
    }
    fun row(parent:LinearLayout=list)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;parent.addView(it,-1,-2)}
    fun LinearLayout.part(v:View,w:Float=1f){addView(v,LinearLayout.LayoutParams(0,-2,w).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})}
    fun note(s:String){list.addView(label(s,"",light,14))}
    fun action(s:String,id:String="",fn:()->Unit){
        list.addView(cell(s,id,mint){if(!working) fn() else tell("Processing the current file…")}.apply{gravity=Gravity.CENTER_VERTICAL},
            LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
    }
    fun option(k:String,title:String,items:List<String>){
        action(title+"   /   "+read(k,items.first())+"   ›",k){
            AlertDialog.Builder(a).setTitle(title).setItems(items.toTypedArray()){_,i->put(k,items[i]);show(n)}.show()
        }
    }
    fun slider(k:String,title:String,start:Int,low:Int,high:Int,unit:String="%"){
        val text=label("","",light,14);list.addView(text)
        fun update(v:Int){text.text=title+"   "+v+unit}
        val initial=num(k,start).coerceIn(low,high);update(initial)
        val track=row()
        var wheel:PictureDial23?=null
        val bar=SeekBar(a).apply{this.max=high-low;progress=initial-low;tag="engine20_"+k;minHeight=dp(42)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(s:SeekBar){}
                override fun onStopTrackingTouch(s:SeekBar){put(k,(s.progress+low).toString())}
                override fun onProgressChanged(s:SeekBar,v:Int,user:Boolean){update(v+low);if(user)wheel?.sync(v)}
            })}
        if(n in 81..100 && high>low){
            val dial=PictureDial23(a,title,high-low,initial-low,colour,{(it+low).toString()+unit},true,{}){
                bar.progress=it;put(k,(low+it).toString());true
            }.apply{tag="engine23_dial_"+k}
            wheel=dial;track.addView(dial,LinearLayout.LayoutParams(dp(82),dp(82)))
        }
        track.addView(bar,LinearLayout.LayoutParams(0,-2,1f))
    }
    fun tell(msg:String){
        if(Looper.myLooper()!=Looper.getMainLooper()){a.runOnUiThread{tell(msg)};return}
        status.text=msg;status.visibility=if(msg.isEmpty() && n>=81)View.GONE else View.VISIBLE
    }
    fun job(block:()->String){
        if(working)return
        val page=n
        working=true;tell("Processing locally…")
        Studio19.io.execute{
            val msg=runCatching{block()}.getOrElse{it.message ?:it.javaClass.simpleName}
            a.runOnUiThread{
                working=false
                if(!a.isDestroyed){
                    if(visible && n==page)tell(msg) else Toast.makeText(a,msg,Toast.LENGTH_LONG).show()
                    put("result"+page,msg.take(780))
                    StudioLive19.add(a,p,if(feed.recording)feed.elapsed() else 0L,EngineIndex.name(page)+" • "+msg.take(88))
                }
            }
        }
    }
    fun idle(fn:()->Unit){if(feed.recording || main?.studioRecording()==true)tell("Finish this take first. Your recording is still running.") else fn()}
    fun latest(photo:Boolean)=if(photo)PhotoLab.last(a,p) else VideoReport.lastUri(a,p)
    fun slotKey(photo:Boolean,x:Int)=if(photo)"image"+x else "clip"+x
    fun file(photo:Boolean=false,x:Int=0):Uri{
        val u=read(slotKey(photo,x)).takeIf{it.isNotBlank()}?.let(Uri::parse) ?: if(x==0)latest(photo) else null
        return requireNotNull(u){"Choose "+(if(photo)"photo " else "video ")+('A'+x)+" first."}
    }
    fun sources(photo:Boolean=false,count:Int=1){
        for(i in 0 until count){
            val k=slotKey(photo,i)
            val s=read(k).takeIf{it.isNotBlank()}?.let{Uri.parse(it).lastPathSegment?.takeLast(22)} ?:if(i==0)"Latest" else "Choose"
            row().apply{
                part(cell((if(photo)"Photo " else "Clip ")+('A'+i)+"   /   "+s,"slot"+i,white){
                    idle{if(!working){slot=k;picker?.launch(arrayOf(if(photo)"image/*" else "video/*"))}}
                },3f)
                part(cell(if(i==0)"Latest" else "Clear","clear"+i,light){if(!working){put(k,"");show(n)}})
            }
        }
    }
    fun result(photo:Boolean=false){
        val k=if(photo)"imageOut" else "videoOut"
        action("View latest Engine "+if(photo)"photo" else "video","view"){idle{
            val u=read(k).takeIf{it.isNotEmpty()}?.let(Uri::parse)
            if(u==null)tell("Create a copy first") else if(photo)PhotoLab.inspect(a,u,null,"Engine • copy") else ReviewSource.play(a,u,"Engine • copy")
        }}
    }
    fun previewFrame():Bitmap?=when(preview){
        is PreviewView->preview.bitmap
        is TextureView->preview.bitmap
        else->null
    }
    fun live(fn:(Bitmap)->Unit){
        val b=runCatching{previewFrame()}.getOrNull()
        if(b==null)tell("Wait for the live camera image") else fn(b)
    }
    private var coach:View?=null
    fun close(){
        scope22.clear();screen++;back.isEnabled=false;host.removeView(wrap)
        coach?.visibility=View.VISIBLE;coach=null
    }
    fun change(i:Int,reset:Boolean=false){
        if(working)return
        val key=Studio19.key(a,p,"on"+i)
        prefs.edit().apply{if(reset)remove(key) else putBoolean(key,!on(i))}.apply()
        if(i==56)main?.engineRebind()
        if(i==71 && !on(71)){approved=null;EngineRelay.stop()}
        show(if(n==0)overview() else n)
    }
    fun show(dest:Int){
        if(working && dest!=n){Toast.makeText(a,"Wait for the current file",Toast.LENGTH_SHORT).show();return}
        if(dest !in 41..100 && dest!=0 && dest != -22)return
        scope22.clear()
        clarity=dest == -22 || dest>=81
        host.findViewWithTag<LiveIsland>("is17_layer")?.desk?.close()
        collapse();screen++;n=dest.coerceAtLeast(0)
        if(n>0)stage=EngineIndex.group(n)
        val width=a.resources.configuration.screenWidthDp
        val wide=width>=600
        val height=host.height.takeIf{it>0} ?:a.resources.displayMetrics.heightPixels
        wrap.removeAllViews();(list.parent as? ViewGroup)?.removeView(list);list.removeAllViews()
        (status.parent as? ViewGroup)?.removeView(status)
        wrap.setPadding(dp(8),dp(8),dp(8),dp(8));wrap.background=a.plate15(0xf2091421.toInt(),0xff52687d.toInt(),21)
        row(wrap).apply{
            part(cell(if(n==0)(if(clarity)"Clarity  /  81–100" else "Engine  /  41–80") else "‹   "+EngineIndex.stages[stage],"home",colour){show(overview())},2.2f)
            part(label(IslandDesk.name(p),"",white,14),1.4f)
            part(cell("Close","close"){close()})
        }
        val tabs=LinearLayout(a)
        for((i,name) in EngineIndex.stages.withIndex())tabs.addView(cell(name,"stage"+i,if(stage==i)colour else light){
            if(!working){stage=i;show(overview())}
        }.apply{textSize=13f;if(stage==i)background=a.plate15(0x55335c80,colour,13)},LinearLayout.LayoutParams(-2,-2).apply{marginEnd=dp(4)})
        wrap.addView(HorizontalScrollView(a).apply{addView(tabs);isHorizontalScrollBarEnabled=false;post{if(stage>2)fullScroll(View.FOCUS_RIGHT)}})
        val scroll=ScrollView(a).apply{addView(list)}
        wrap.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        if(n==0 && clarity){
            Clarity22.home(this)
        }else if(n==0){
            action("Clarity    /    81–100      ›","clarity22"){show(-22)}
            list.addView(label(Studio19.profiles[Studio19.profile(a,p)]+"    /    "+mode().title+"    •    "+EngineIndex.stages[stage],"",light,14))
            for(i in EngineIndex.groups[stage]){
                val item=row()
                item.part(cell("$i   "+EngineIndex.name(i),"card"+i){show(i)}.apply{gravity=Gravity.CENTER_VERTICAL},4f)
                item.part(cell(if(on(i))"ON" else "OFF","tag"+i,if(on(i))mint else light){change(i)})
            }
            action("Change profile   /   "+Studio19.profiles[Studio19.profile(a,p)],"profile"){idle{
                AlertDialog.Builder(a).setTitle("Camera profile").setItems(Studio19.profiles.toTypedArray()){_,i->
                    approved=null; prefs.edit().putInt("profile19."+p.name,i).apply();show(0)
                }.show()
            }}
            action("Field Studio    /    01–40"){idle{Studio19.open(a,p)}}
        }else{
            list.addView(label("$n   "+EngineIndex.name(n),"title",colour,19))
            row().apply{
                part(cell(if(on())"ON" else "OFF","switch",if(on())mint else light){change(n)})
                part(cell("Restore inherited","restore",light){change(n,true)},2f)
            }
            if(!working)tell(if(n in 81..100)"" else read("result"+n))
            status.visibility=if(n>=81 && status.text.isEmpty())View.GONE else View.VISIBLE
            list.addView(status)
            if(n>=81 && !working && on()) {
                val previous=read("result"+n)
                if(previous.isNotBlank())action("Show previous result","previous22"){tell(previous)}
            }
            if(on()){
                when(n){
                    in 81..100->tools22()
                    in 41..52->prepare20()
                    in 53..58,77,79->photo20()
                    in 59..67->video20()
                    in 68..73->direct20()
                    else->review20()
                }
            }else note("Off for "+IslandDesk.name(p)+" • "+Studio19.profiles[Studio19.profile(a,p)]+". Tap OFF to enable.")
        }
        if(!visible)host.addView(wrap)
        val badge=a.window.decorView.findViewWithTag<View>("du.live.coach")
        if(badge!=null && badge.visibility==View.VISIBLE){
            coach=badge
            badge.visibility=View.INVISIBLE
        }
        wrap.layoutParams=FrameLayout.LayoutParams(if(wide)dp(375) else -1,
            (height*(if(wide).84 else if(clarity).69 else .66)).toInt(),Gravity.BOTTOM or Gravity.END).apply{
            val x=dp(6);setMargins(x,x,x,dp(12))
        }
        wrap.bringToFront();back.isEnabled=true
        scroll.post{scroll.scrollTo(0,0)}
    }
}
