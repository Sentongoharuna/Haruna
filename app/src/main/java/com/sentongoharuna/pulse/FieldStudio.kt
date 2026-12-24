package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.*
import kotlinx.coroutines.*
import java.io.File

internal typealias Cam19 = DevelopUgandaCameraPage
internal object Studio19 {
    val profiles=listOf("Journalism","Construction","Real estate","Interviews","Social media","Cinematography","Night photography","Documentary")
    val suggestions=listOf(listOf(23,30,40),listOf(25,24,26),listOf(24,19,22),listOf(30,21,36),listOf(31,35,39),listOf(20,17,37),listOf(14,16,18),listOf(29,34,39))
    val catalogue=listOf(
        "Shot suggestions|Match tools to the assignment and the last camera reading.",
        "Shooting profiles|Save eight independent tool selections for each camera.",
        "Find a fix|Type a problem such as dark video, soft focus, wind or shaky footage.",
        "Compare cameras|Copy selected differences in video, framing and tools.",
        "Fold workspace|Arrange tools, scopes and console for each posture.",
        "Island pins|Order up to three live readings and adjust their size.",
        "Priority warnings|Heat and storage first, then sound and focus.",
        "Exposure guide|Dark or bright picture • open the histogram and adjust EV by hand.",
        "Event history|Pull down on the Island to review warnings, marks and saves.",
        "Instant replay|Watch the last 5 or 10 seconds inside the expanded Island.",
        "Floating dashboard|Monitor storage, queue, upload speed and director notes outside the camera.",
        "Camera check|Check the last take and open the quality console for another test.",
        "Format adviser|Choose your priority and check resolution, fps, HDR and stabilisation on this phone.",
        "Brightness drift|Warn on sustained light changes without moving exposure.",
        "Lens colour match|Use a neutral card to match red and blue gain by lens.",
        "LED banding|Look for repeated horizontal bands and suggest a shutter test.",
        "APV recording|Check the system encoder and muxer before enabling professional capture.",
        "Clarity comparison|Compare detail, noise, motion, clipping, sharpening and compression in two versions.",
        "Open gate|Capture the largest encodable frame matching the active sensor shape, then reframe.",
        "Three point focus|Set A, B, C and two independently paced manual focus pulls.",
        "Dual camera|Record the front and back cameras together on supported phones.",
        "Horizon lock|Level a copy from measured roll with a crop estimate.",
        "Pre-record|Arm a foreground rolling buffer for 3, 5 or 10 seconds.",
        "Building verticals|Correct converging lines in a separate architecture photo.",
        "Site progress|Line up a previous shot by heading, position and zoom. Compare dates and make a time-lapse.",
        "Tool 1 • Spatial scene|Check missing angles, reject weak captures and export the reconstruction.",
        "Framing coach|Suggest lens, camera height and framing from scene readings.",
        "Subject monitor|Show a second-screen preview with countdown and recording state.",
        "Sync two takes|Compare audio, estimate offset and drift and align a second clip.",
        "Eye-line script|English or Luganda, adjustable pace, voice activity and remote control.",
        "Dual broadcast|Prepare landscape and vertical versions with separate captions and branding.",
        "Quality timeline|Jump to shake, soft focus, clipping, audio peaks and frame gaps.",
        "Search video|Find a person, building, vehicle or other labelled subject across sampled takes.",
        "Edit by transcript|Reorder confirmed lines, remove filler cues and close pauses.",
        "Privacy masks|Track faces or mark a plate, screen or document for a redacted copy.",
        "Location sound|Mix speech, wind, traffic, machinery, music and crowd using approximate frequency bands.",
        "HDR and SDR|Keep the original HDR signal in a remux and compare a tone-mapped SDR copy.",
        "External storage|Test a drive and record with a simultaneous internal safety copy.",
        "Proxy delivery|Create a small review file, select a project and choose a network policy.",
        "Content Credentials|Sign a separate image or movie using a supplied C2PA credential and inspect the result."
    )
    fun title(n:Int)=catalogue[n-1].substringBefore('|')
    fun hint(n:Int)=catalogue[n-1].substringAfter('|')
    fun stage(n:Int)=when(n){in 1..5->"Prepare";in 6..11, in 28..31->"Direct";in 12..27->"Shoot";in 32..36->"Review";else->"Deliver"}
    fun routes(a:Activity)=(1..40).map{n->WorkflowRoute(stage(n),title(n),"FieldStudioActivity",false){open(a,DevelopUgandaModeProfiles.selected(a).page,n)}}
    fun open(a:Activity,p:Cam19,n:Int=0)=a.startActivity(Intent(a,FieldStudioActivity::class.java).putExtra("p",p.ordinal).putExtra("n",n))
    fun profile(c:Context,p:Cam19)=WorkflowSetup.prefs(c).getInt("profile19."+p.name,when(p.ordinal){4->3;2,3->4;else->0})
    fun key(c:Context,p:Cam19,k:String)="studio19."+p.name+"."+profile(c,p)+"."+k
    fun get(c:Context,p:Cam19,k:String,d:String="")=WorkflowSetup.prefs(c).getString(key(c,p,k),d) ?: d
    fun put(c:Context,p:Cam19,k:String,v:String)=WorkflowSetup.prefs(c).edit().putString(key(c,p,k),v).apply()
    fun on(c:Context,p:Cam19,n:Int)=WorkflowSetup.prefs(c).getBoolean(key(c,p,"on"+n),
        WorkflowSetup.prefs(c).getBoolean("studio19.default."+n,n !in setOf(6,14,15,16,20,22,25,27,28,30,38)))
    fun find(q:String):List<Int>{
        val terms=q.lowercase().split(Regex("[^a-z0-9]+")).filter{it.length>2 && it !in listOf("the","too","why","how","can","make","video","camera")}
        if(terms.isEmpty())return (1..40).toList()
        val extra=mapOf(8 to "dark black underexposed overexposed white light",16 to "flicker led strip waves",22 to "shaky shake tilt crooked",18 to "blurry blur soft grain sharp pixels",36 to "noise noisy voice noisy audio",23 to "missed moment before",39 to "slow internet send share",35 to "hide number car face",14 to "changing brightness")
        return (1..40).filter{it!=3}.map{n->n to terms.count{it in (catalogue[n-1]+" "+extra[n].orEmpty()).lowercase()}}.filter{it.second>0}.sortedByDescending{it.second}.map{it.first}
    }
    val io=java.util.concurrent.Executors.newSingleThreadExecutor()
}

class FieldStudioActivity:AppCompatActivity(){
    internal var p=Cam19.MAIN
    private val prefs by lazy{WorkflowSetup.prefs(this)}
    private lateinit var body:LinearLayout
    private lateinit var results:LinearLayout
    private var n=0
    private var section=0
    private var posture="Phone"
    private var pending="source"
    private var working=false
    private var output:TextView?=null
    private var selected:Uri?=null
    private var selectedPhoto:Uri?=null
    private var secret:((Uri)->Unit)?=null
    private val picker=registerForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null){
        if(pending=="cert")secret?.invoke(u) else {
            runCatching{contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            if(pending=="source"){
                if(n in listOf(15,24,25))selectedPhoto=u else selected=u
            }else set(pending,u.toString())
            render()
        }
    }}
    private val tree=registerForActivityResult(ActivityResultContracts.OpenDocumentTree()){u->if(u!=null){
        runCatching{contentResolver.takePersistableUriPermission(u,3);set("drive",u.toString());render()}.onFailure{status("Write access unavailable")}
    }}
    internal fun pick(k:String="source",mime:String="video/*"){pending=k;picker.launch(arrayOf(mime))}
    internal fun credential(fn:(Uri)->Unit){secret=fn;pick("cert","*/*")}
    internal fun drive(){tree.launch(null)}
    internal fun get(k:String,d:String="")=Studio19.get(this,p,k,d)
    internal fun set(k:String,v:String)=Studio19.put(this,p,k,v)
    internal fun num(k:String,d:Int)=get(k).toIntOrNull() ?:d
    internal fun uri(k:String)=get(k).takeIf{it.isNotBlank()}?.let(Uri::parse)
    internal fun source(photo:Boolean=false)=if(photo)selectedPhoto ?:PhotoLab.last(this,p) else selected ?:VideoReport.lastUri(this,p)
    internal fun status(s:String){output?.text=s}
    internal fun task(job:()->String){
        if(working){status("Finish the current job first");return}
        working=true;val dest=output;status("Processing locally…")
        Studio19.io.execute {
            val msg=runCatching{job()}.getOrElse{it.cause?.message ?:it.message ?:it.javaClass.simpleName}
            runOnUiThread{working=false;if(dest===output)status(msg)}
        }
    }
    internal fun withSource(photo:Boolean=false,job:(Uri)->String){
        val u=source(photo) ?:return pick("source",if(photo)"image/*" else "video/*")
        task{job(u)}
    }
    private val ink=0xff9fb7ce.toInt()
    private val mint=0xff6ef4d3.toInt()
    private fun column()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun label(s:String,size:Int=15,tint:Int=Color.WHITE)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(tint);setPadding(px15(10),px15(7),px15(10),px15(7))
    }
    private fun box(view:View,colour:Int=0xff111f30.toInt()){
        view.background=plate15(colour,0xff47617a.toInt(),15)
        view.layoutParams=LinearLayout.LayoutParams(-1,-2).apply{setMargins(px15(3),px15(4),px15(3),px15(4))}
    }
    internal fun note(s:String){body.addView(label(s,14,ink))}
    internal fun action(s:String,id:String="",fn:()->Unit){
        body.addView(label(s,16,mint).apply{tag="fs19_"+id;minHeight=px15(48);gravity=Gravity.CENTER_VERTICAL;box(this);setOnClickListener{if(!working)fn() else status("Please wait for processing")}})
    }
    internal fun edit(k:String,title:String,d:String="",multiline:Boolean=false,mask:Boolean=false):EditText{
        note(title)
        return EditText(this).apply{
            setText(get(k,d));setTextColor(Color.WHITE);textSize=16f;setSingleLine(!multiline);box(this);setPadding(px15(12),px15(8),px15(12),px15(8));tag="fs19_"+k
            if(mask)transformationMethod=android.text.method.PasswordTransformationMethod.getInstance()
            else addTextChangedListener(object:android.text.TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun afterTextChanged(s:android.text.Editable?){if(!working)set(k,s.toString())}
            })
            body.addView(this)
        }
    }
    internal fun choices(k:String,title:String,options:List<String>,d:String=options.first(),changed:()->Unit={render()}){
        action(title+"   /   "+get(k,d)+"   ›",k){choose(title,options){set(k,options[it]);changed()}}
    }
    internal fun choose(s:String,items:List<String>,f:(Int)->Unit){
        AlertDialog.Builder(this).setTitle(s).setItems(items.toTypedArray()){_,i->f(i)}.show()
    }
    internal fun go(i:Int){if(working)return;n=i;render()}
    internal fun shoot(mode:ShootMode=ShootMode.VIDEO){startActivity(ModeManager.intent(this,p,mode))}
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        p=Cam19.entries[(state ?: intent.extras)?.getInt("p")?.coerceIn(0,4) ?:0]
        n=(state ?: intent.extras)?.getInt("n")?.coerceIn(0,40) ?:0
        selectedPhoto=state?.getString("photo")?.let(Uri::parse);selected=state?.getString("uri")?.let(Uri::parse);pending=state?.getString("key") ?:"source"
        posture=if(resources.configuration.screenWidthDp>=600)"Unfolded" else "Phone"
        render()
        lifecycleScope.launch{WindowInfoTracker.getOrCreate(this@FieldStudioActivity).windowLayoutInfo(this@FieldStudioActivity).collect{l->
            val next=if(l.displayFeatures.filterIsInstance<FoldingFeature>().any{it.state==FoldingFeature.State.HALF_OPENED && it.orientation==FoldingFeature.Orientation.HORIZONTAL})"Tabletop" else if(resources.configuration.screenWidthDp>=600)"Unfolded" else "Phone"
            if(next!=posture && !working){posture=next;render()}
        }}
    }
    override fun onSaveInstanceState(out:Bundle){super.onSaveInstanceState(out);out.putInt("p",p.ordinal);out.putInt("n",n);out.putString("photo",selectedPhoto?.toString());out.putString("uri",selected?.toString());out.putString("key",pending)}
    @Deprecated("Activity back")
    override fun onBackPressed(){if(n>0)go(0) else super.onBackPressed()}
    private fun profile()=Studio19.profile(this,p)
    private fun profiles(){
        choose("Shooting profile",Studio19.profiles){prefs.edit().putInt("profile19."+p.name,it).apply();render()}
    }
    private fun cards(list:List<Int>){
        results.removeAllViews()
        if(list.isEmpty())results.addView(label("Try dark, flicker, blurry, audio or wind.",15,ink))
        for(i in list){
            val card=column();box(card)
            val top=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            val enabled=Studio19.on(this,p,i)
            top.addView(label("%02d   ".format(java.util.Locale.US,i)+Studio19.title(i),16),LinearLayout.LayoutParams(0,-2,1f))
            top.addView(label(if(enabled)"ON" else "OFF",12,if(enabled)mint else ink).apply{
                minHeight=px15(44);gravity=Gravity.CENTER;tag="fs19_toggle"+i;setOnClickListener{toggle(i,!enabled)}
            })
            card.addView(top);card.addView(label(Studio19.hint(i),13,ink))
            val target=Slot17("field/tool/"+i,Studio19.title(i),"Field Studio")
            Cards17.tag(card,target)
            card.setOnLongClickListener{LensGlass16.show(this,target);true}
            card.tag="fs19_card"+i;card.setOnClickListener{go(i)}
            results.addView(card)
        }
    }
    private fun toggle(i:Int,b:Boolean){if(!working){prefs.edit().putBoolean(Studio19.key(this,p,"on"+i),b).apply();render()}}
    private fun render(){
        val root=LinearLayout(this).apply{orientation=if(posture=="Unfolded")LinearLayout.HORIZONTAL else LinearLayout.VERTICAL;setBackgroundColor(0xff07111e.toInt());setPadding(px15(10),px15(8),px15(10),px15(8))}
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root){v,insets->
            val b=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left+px15(10),b.top+px15(6),b.right+px15(10),b.bottom+px15(5));insets
        }
        val nav=column();body=column();output=null
        fun scroll(v:View)=ScrollView(this).apply{addView(v)}
        val wide=posture!="Phone"
        val first=if(wide)nav else body
        first.addView(label("DEVELOP UGANDA     /     "+posture.uppercase(),12,mint))
        first.addView(label(if(n==0)"Field Studio" else "‹   Field Studio",26).apply{tag="fs19_home";setOnClickListener{go(0)}})
        val bar=LinearLayout(this)
        fun chip(s:String,id:String,f:()->Unit)=label(s,14,mint).apply{tag="fs19_"+id;minHeight=px15(46);gravity=Gravity.CENTER;box(this);setOnClickListener{if(!working)f()}}
        bar.addView(chip(IslandDesk.name(p)+"  ▾","camera"){choose("Camera",IslandDesk.names){p=Cam19.entries[it];selected=null;selectedPhoto=null;render()}},LinearLayout.LayoutParams(0,-2,1f))
        bar.addView(chip(Studio19.profiles[profile()]+"  ▾","profile"){profiles()},LinearLayout.LayoutParams(0,-2,1.6f))
        first.addView(bar)
        if(n==0){
            first.addView(chip("Picture ${Studio41.stage}   /   Video looks and scopes","picture31"){
                startActivity(ModeManager.intent(this,p,ShootMode.VIDEO).putExtra("picture31",true))
            })
            first.addView(chip("3D picture controls   /   "+CameraLayout21.names[CameraLayout21.level(this)],"picture23"){
                startActivity(ModeManager.intent(this,p,ShootMode.VIDEO).putExtra("picture23",true))
            })
            val engines=LinearLayout(this)
            engines.addView(chip("Engine  41–80","engine20"){EngineIndex.open(this,p,0)},LinearLayout.LayoutParams(0,-2,1f))
            engines.addView(chip("Clarity  81–100","clarity22"){EngineIndex.open(this,p,-22)},LinearLayout.LayoutParams(0,-2,1f))
            first.addView(engines)
        }
        if(n==0)body.addView(chip("Layout   /   "+CameraLayout21.names[CameraLayout21.level(this)]+"     •     Island and music","level21"){
            IslandDesk.open(this,p,0)
        })
        val order=get("layout"+posture,"Console • Scopes • Tools").split(" • ")
        for(part in order)when(part){
            "Console"->if(wide)first.addView(chip("Open camera    ›    "+(Footage.latest(this,p) ?: "Video"),"shoot"){shoot()})
            "Scopes"->if(wide)first.addView(label(StudioLive19.scope(p) ?: "Live scopes appear after a camera sample.",14,ink))
            "Tools"->if(wide || n==0){
                val row=LinearLayout(this)
                val menu=listOf("For you","Prepare","Direct","Shoot","Review","Deliver","All")
                menu.forEachIndexed{i,s->row.addView(chip(s,"stage"+i){section=i;go(0)}.apply{if(section==i)setTextColor(Color.WHITE)})}
                first.addView(HorizontalScrollView(this).apply{addView(row)})
                if(wide)for(i in Studio19.suggestions[profile()])first.addView(chip(Studio19.title(i),"fav"+i){go(i)})
            }
        }
        if(n==0){
            val q=EditText(this).apply{
                hint="Find a fix, e.g. video too dark";tag="fs19_query";setTextColor(Color.WHITE);setHintTextColor(ink)
                textSize=15f;setSingleLine(true);minHeight=px15(46)
                setPadding(px15(14),px15(6),px15(14),px15(6));box(this,0xff0b1826.toInt())
                imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            }
            if(Studio19.on(this,p,3))body.addView(q)
            val recommended=if(Studio19.on(this,p,1))listOfNotNull(StudioLive19.tip(p))+Studio19.suggestions[profile()] else emptyList()
            val list=when(section){0->(recommended+(1..40)).distinct();6->(1..40).toList();else->(1..40).filter{Studio19.stage(it)==listOf("","Prepare","Direct","Shoot","Review","Deliver")[section]}}
            val intro=if(section==0 && recommended.isNotEmpty())"Suggested for "+Studio19.profiles[profile()]+"   /   40 tools" else "Select a tool or tap its ON / OFF tag"
            val countLabel=label(intro,14,ink);body.addView(countLabel)
            results=column();body.addView(results);cards(list)
            q.addTextChangedListener(object:android.text.TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun afterTextChanged(s:android.text.Editable?){
                    val found=if(s.isNullOrBlank())list else Studio19.find(s.toString())
                    countLabel.text=if(s.isNullOrBlank())intro else when(found.size){0->"No matches";1->"Suggested fix";else->"Matching tools   /   "+found.size}
                    cards(found)
                }
            })
        }else{
            body.addView(label("%02d".format(java.util.Locale.US,n)+"   /   "+Studio19.title(n),21));note(Studio19.hint(n))
            val active=Studio19.on(this,p,n)
            val tags=LinearLayout(this)
            tags.addView(chip(if(active)"ON" else "OFF","switch"){toggle(n,!active)},LinearLayout.LayoutParams(0,-2,1f))
            tags.addView(chip("Restore inherited","restore"){prefs.edit().remove(Studio19.key(this,p,"on"+n)).apply();render()},LinearLayout.LayoutParams(0,-2,2f))
            body.addView(tags)
            output=label("",14,mint).also{body.addView(it)}
            if(active)tools(n) else note("Tap OFF to enable this tool for "+IslandDesk.name(p)+" • "+Studio19.profiles[profile()])
            action("Set the inherited default for all cameras","default"){choose("Default for this tool",listOf("On","Off")){prefs.edit().putBoolean("studio19.default."+n,it==0).apply();render()}}
        }
        if(wide){
            val a=scroll(nav);val b=scroll(body)
            val left=get("side"+posture,"Left")=="Left" || posture=="Tabletop"
            fun place(view:View,w:Float){root.addView(view,if(posture=="Tabletop")LinearLayout.LayoutParams(-1,0,w) else LinearLayout.LayoutParams(0,-1,w))}
            if(left)place(a,0.4f);place(b,0.6f);if(!left)place(a,0.4f)
        }else root.addView(scroll(body))
        setContentView(LensPane16(this,root))
    }
    private fun tools(i:Int){
        when(i){
            1->{for(j in (listOfNotNull(StudioLive19.tip(p))+Studio19.suggestions[profile()]).distinct())action(Studio19.title(j)){go(j)}}
            2->{action("Switch profile and its saved controls"){profiles()};note("ON / OFF choices, script, mix, layouts and pins are separate for each assignment. Camera exposure stays under manual control.")}
            3->action("Search the catalogue"){go(0);findViewById<ViewGroup>(android.R.id.content).findViewWithTag<View>("fs19_query")?.requestFocus()}
            4->compare()
            5->{val parts=listOf("Console","Scopes","Tools")
                for(s in listOf("Unfolded","Tabletop")){
                    choices("layout"+s,s,parts.flatMap{a->(parts-a).map{b->listOf(a,b,(parts-a-b).first()).joinToString(" • ")}})
                };choices("sideUnfolded","Console side",listOf("Left","Right"))
            }
            6->{val options=listOf("Status","Zoom","Battery","Audio","Focus","Detail","Storage","Off")
                for(j in 0..2)choices("pin"+j,"Position "+(j+1),options,options[j])
                choices("width","Scale",listOf("Standard","Small","Large"));action("Island settings • enable Split and Triple"){IslandDesk.open(this,p,4)}
            }
            7,8,14,16,27->{note(StudioLive19.scope(p) ?: "Open Camera and expand the Island to see live readings.")
                if(i==14)choices("drift","Luminance threshold",listOf("24","12","36"))
                if(i==16)choices("mains","Lighting frequency",listOf("50 Hz","60 Hz"))
                action("Open Pro Video   ›   expand Island"){shoot(ShootMode.PRO_VIDEO)}}
            9,32->{val u=if(i==9)null else source()
                if(i==32)action("Choose a recorded clip"){pick()}
                if(u!=null)action("Scan picture and frame timing"){task{StudioMedia19.scan(this,u,false)}}
                val lines=StudioLive19.events(this,p,u)
                if(lines.isEmpty())note("No readings yet. Record with Island enabled or scan a take.")
                for((ms,msg) in lines.takeLast(100))action(StudioLive19.time(ms)+"   "+msg){if(u!=null)IslandMarks.jump(this,u,ms) else status(msg)}
                action("Refresh readings"){render()}}
            10->{choices("replay","Replay seconds",listOf("5","10"));action("Open camera   ›   Island   ›   Replay"){shoot()}}
            11->{edit("director","Director message on the floating bar");action("Manage external Island"){IslandDesk.open(this,p,0)};action("Remote director"){startActivity(Intent(this,DevelopUgandaV262RemoteDirectorActivity::class.java))}}
            12->{note(Footage.latest(this,p) ?: "No recorded signal");action("Open video quality"){Footage.panel(this,p)}
                action("Start a test recording session"){shoot()};action("Check the last saved file"){VideoReport.show(this,p)}}
            13->{val plan=MoviePlan.read(this,p)
                action("Priority   /   "+MoviePlan.priorities[plan.priority]){choose("Format priority",MoviePlan.priorities){plan.copy(on=true,priority=it).save(this,p);render()}}
                action("Test supported combinations"){
                    val future=androidx.camera.lifecycle.ProcessCameraProvider.getInstance(this)
                    future.addListener({runCatching {
                        val info=future.get().availableCameraInfos.first{it.lensFacing==androidx.camera.core.CameraSelector.LENS_FACING_BACK}
                        VideoEngine.compute(this,info,plan.copy(on=true),null,null,FinderPlan.read(this,p)){f->status(f?.text ?: "No verified format. Try the camera defaults.")}
                    }.onFailure{status("Rear camera unavailable")}},androidx.core.content.ContextCompat.getMainExecutor(this))
                }
                action("Set resolution, speed and stabilisation"){Footage.panel(this,p)}
            }
            17,19,23,28,38->{
                if(i==38){action(if(uri("drive")==null)"Choose writable drive" else "Change output folder"){drive()}
                    action("Test sustained write and removal"){task{StudioStore19.test(this,p)}}}
                if(i==23)choices("seconds","Pre-roll seconds",listOf("3","5","10"))
                if(i==28)choices("timer","Start delay",listOf("3","5","10"))
                choices("recordMic","Microphone while armed",listOf("Off","On"))
                note("Foreground only. With the microphone on, preview and pre-roll also capture sound. Stop or leave this camera to release it. A safety copy stays on this phone.")
                action("Open recorder and test hardware","record"){startActivity(Intent(this,StudioRecordActivity::class.java).putExtra("p",p.ordinal).putExtra("n",i))}
                if(i==19){action("Choose footage to reframe"){pick()};choices("aspect","Crop",listOf("9:16","16:9","1:1"));action("Export centred crop"){withSource{StudioMedia19.reframe(this,it)}}}
            }
            20->{edit("abc","Focus positions 0 to 100 • A, B, C","15,60,90")
                edit("dur","A to B, hold B, B to C in milliseconds","1800,700,2500")
                for(j in 0..1)choices("ease"+j,if(j==0)"A to B" else "B to C",listOf("Smooth","Linear","Ease in","Ease out"))
                action("Open Main • expand Island and tap A B C"){startActivity(ModeManager.intent(this,Cam19.MAIN,ShootMode.PRO_VIDEO).putExtra("sequence19",p.ordinal))}}
            21->{choices("pair","Layout",listOf("Stacked","Side by side","Inset"));note("Requires a concurrent front and rear camera pair. Two files, microphone on the rear take if permitted.")
                action("Check front and rear camera"){startActivity(Intent(this,StudioPairActivity::class.java).putExtra("p",p.ordinal))}}
            26->action("Launch spatial reconstruction"){SpatialSceneDialog().show(supportFragmentManager,"spatial19")}
            30->{choices("lang","Script",listOf("English","Luganda"));edit("script"+get("lang","English"),"Script • tap the floating text to start or pause","",true)
                edit("wpm","Words per minute","120");choices("pos","Eye line",listOf("Top","Centre","Bottom"));choices("pace","Pace",listOf("Timed","Follow voice activity"));choices("remote","Main volume remote",listOf("Off","On"));action("Open camera with script"){shoot()}}
            else->mediaTools(i)
        }
    }
    private fun compare(){
        val dest=Cam19.entries.firstOrNull{it.name==get("dest")}?.takeUnless{it==p} ?:Cam19.entries.first{it!=p}
        action("Compare with   /   "+IslandDesk.name(dest)){choose("Destination",IslandDesk.names){if(it!=p.ordinal){set("dest",Cam19.entries[it].name);render()}}}
        val changes=linkedMapOf<String,()->Unit>()
        val m=MoviePlan.read(this,p);val b=MoviePlan.read(this,dest)
        if(m!=b)changes["Recorder • "+MoviePlan.speeds[b.fps]+" → "+MoviePlan.speeds[m.fps]+" fps, "+MoviePlan.ranges[b.range]+" → "+MoviePlan.ranges[m.range]+" and audio / codec"]={m.save(this,dest)}
        val f=FinderPlan.read(this,p)
        if(f!=FinderPlan.read(this,dest))changes["Finder • "+f.lines+" lines"]={f.save(this,dest)}
        for(i in 1..40){
            val v=Studio19.on(this,p,i)
            if(v!=Studio19.on(this,dest,i))changes[Studio19.title(i)+" → "+if(v)"ON" else "OFF"]={prefs.edit().putBoolean(Studio19.key(this,dest,"on"+i),v).apply()}
        }
        if(changes.isEmpty())note("Recorder, finder and tool switches match.")
        else {
            val selected=mutableListOf<()->Unit>()
            for((s,f1) in changes)body.addView(CheckBox(this).apply{text=s;setTextColor(Color.WHITE);setOnCheckedChangeListener{_,on->if(on)selected.add(f1) else selected.remove(f1)}})
            action("Copy checked changes"){selected.forEach{it()};render()}
        }
    }
}
