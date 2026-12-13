package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.roundToInt

internal object ProbeFile {
    const val name="Develop-Uganda-Camera-Report.txt"
    fun prepare(app:Context,text:String):Uri {
        val dir=File(app.cacheDir,"camera-reports")
        check(dir.isDirectory || dir.mkdirs())
        val file=File.createTempFile("DU-Camera-",".txt",dir)
        file.writeText(text)
        dir.listFiles()?.filter { it.name.startsWith("DU-Camera-") && it.lastModified()<System.currentTimeMillis()-86400000L }
            ?.forEach { it.delete() }
        return FileProvider.getUriForFile(app,app.packageName+".camera.report",file,name)
    }
}

class CameraReportActivity:AppCompatActivity() {
    private val skin by lazy { InterfaceSkin.active(this) }
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private lateinit var page:LinearLayout
    private lateinit var scroll:ScrollView
    private var selected:String?=null
    private var inventory:CameraInventory?=null
    private var document:String?=null
    private var restoreY=0
    private var job:Job?=null
    private val expanded=mutableSetOf<String>()
    private fun dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
    private fun show(value:String)=Toast.makeText(this,value,Toast.LENGTH_LONG).show()
    private fun permitted()=checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED
    private val ask=registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed->
        if(allowed)scan() else permissionPage()
    }
    private val export=registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri->
        if(uri!=null){
            val text=document
            if(text==null)show("Refresh the report and save it again.")
            else scope.launch {
                val ok=withContext(Dispatchers.IO) { runCatching {
                    require(uri.scheme=="content")
                    requireNotNull(contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use { it.write(text) }
                }.isSuccess }
                show(if(ok)"Camera report saved" else "Save failed. Choose another folder or free up space.")
            }
        }
    }

    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        selected=savedInstanceState?.getString("camera")
        restoreY=savedInstanceState?.getInt("y") ?: 0
        savedInstanceState?.getStringArrayList("open")?.let{expanded.addAll(it)}
        page=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(16),dp(12),dp(16),dp(28))
        }
        scroll=ScrollView(this).apply {
            setBackgroundColor(skin.page)
            addView(page,FrameLayout.LayoutParams(-1,-2))
            isFillViewport=true
        }
        setContentView(scroll)
        if(permitted() && savedInstanceState!=null){
            CameraDeviceProbe.latest?.takeIf{it.measuredAt==savedInstanceState.getLong("time")}?.let{
                inventory=it;document=ProbeText.export(it);render(it)
            }
        }
    }
    override fun onStart(){
        super.onStart()
        if(!permitted())permissionPage() else if(inventory==null && job?.isActive!=true)scan()
    }
    override fun onDestroy(){scope.cancel();super.onDestroy()}
    override fun onSaveInstanceState(outState:Bundle){
        outState.putString("camera",selected)
        outState.putInt("y",scroll.scrollY)
        outState.putLong("time",inventory?.measuredAt ?: -1L)
        outState.putStringArrayList("open",ArrayList(expanded))
        super.onSaveInstanceState(outState)
    }

    private fun line(value:String,sp:Float=14f,tint:Int=skin.ink,strong:Boolean=false)=TextView(this).apply {
        text=value;textSize=sp;setTextColor(tint)
        typeface=if(strong)skin.font(true) else skin.font(false)
        setLineSpacing(dp(2).toFloat(),1f)
        setPadding(0,dp(2),0,dp(2))
    }
    private fun action(title:String,key:String,perform:()->Unit)=WorkflowSetup.button(this,title,"probe_"+key,perform).apply {
        minHeight=dp(48);minimumHeight=dp(48);minWidth=0;minimumWidth=0
        setPadding(dp(8),dp(7),dp(8),dp(7))
    }
    private fun LinearLayout.place(view:View,space:Int=8)=addView(view,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(space)})
    private fun panel()=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL
        setPadding(dp(14),dp(12),dp(14),dp(12))
        background=GradientDrawable().apply{
            cornerRadius=dp(skin.corners).toFloat()
            setColor(skin.panel);setStroke(dp(1),skin.border)
        }
    }
    private fun header(){
        page.removeAllViews()
        val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
        row.addView(line("Camera report",23f,skin.ink,true).apply{
            ViewCompat.setAccessibilityHeading(this,true)
        },LinearLayout.LayoutParams(0,-2,1f))
        row.addView(action("Back","back"){ finish() },LinearLayout.LayoutParams(dp(76),-2))
        page.place(row,0)
        page.place(line(ProbeText.device(),13f,skin.accent),4)
    }
    private fun permissionPage(){
        job?.cancel();inventory=null;document=null
        header()
        page.place(line("Allow access to read this phone’s camera specifications. This check takes no photos or recordings."))
        page.place(action("Allow camera access","allow"){ask.launch(Manifest.permission.CAMERA)})
        page.place(action("App settings","settings"){
            runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) }
                .onFailure{show("Open Android settings to allow camera access.")}
        })
    }
    private fun scan(){
        if(job?.isActive==true)return
        if(!permitted()){permissionPage();return}
        inventory=null;document=null
        header()
        page.place(line("Reading lenses, output sizes and vendor extensions…").apply { tag="probe_busy" })
        page.place(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{isIndeterminate=true})
        job=scope.launch {
            try {
                val (info,text)=withContext(Dispatchers.IO){
                    val result=CameraDeviceProbe.scan(applicationContext)
                    result to ProbeText.export(result)
                }
                if(!permitted()){permissionPage();return@launch}
                inventory=info;document=text
                render(info)
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                if(!permitted())permissionPage() else {
                    header()
                    page.place(line("Camera query interrupted · ${e.javaClass.simpleName}. Check camera access and try again."))
                    page.place(action("Try again","retry"){scan()})
                }
            }
        }
    }
    private fun share(){
        val text=document ?: return
        scope.launch {
            try {
                val uri=withContext(Dispatchers.IO){ProbeFile.prepare(applicationContext,text)}
                val intent=Intent(Intent.ACTION_SEND).apply {
                    type="text/plain";putExtra(Intent.EXTRA_STREAM,uri)
                    clipData=ClipData.newUri(contentResolver,"Camera report",uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent,"Share camera report"))
            } catch(e:CancellationException){throw e}
            catch(e:Exception){show("Could not share the report. Use Save file instead.")}
        }
    }
    private fun render(info:CameraInventory){
        header()
        val lens=selected?.let(info::lens) ?: info.lenses.first()
        selected=lens.id
        val physical=info.lenses.count{it.parents.isNotEmpty()}
        val public=info.lenses.count{it.publicId}
        val read=info.lenses.count{it.characteristics!=null}
        page.place(line("$public public IDs   ·   $physical physical lenses   ·   $read/${info.lenses.size} read",14f,skin.ink,true)
            .apply {tag="probe_ready"},6)
        page.place(line(ProbeText.date(info.measuredAt),12f),0)
        val actions=StudioTileGrid(this,92,3)
        actions.addView(action("Refresh","refresh"){scan()})
        actions.addView(action("Save file","save"){runCatching{export.launch(ProbeFile.name)}.onFailure { show("No file picker available") }})
        actions.addView(action("Share","share"){share()})
        page.place(actions)
        page.place(line("Select a lens   ·   files include all IDs",13f,skin.accent,true),14)
        val selectors=StudioTileGrid(this,108,5)
        for(item in info.lenses) {
            val label=ProbeText.facing(item)+"  "+item.id+(if(item.publicId)"" else "  ·  physical")
            selectors.addView(action((if(item.id==lens.id)"✓  " else "")+label,"id_"+item.id) {
                if(selected!=item.id){selected=item.id;render(info)}
            }.apply{isSelected=item.id==lens.id;contentDescription=label})
        }
        page.place(selectors,5)
        val summary=panel()
        summary.place(line(ProbeText.facing(lens)+"  /  ID "+lens.id+"    ·    "+ProbeText.level(lens),18f,skin.accent,true).apply{tag="probe_selected"},0)
        if(lens.characteristics!=null){
            val raw=when(lens.has(android.hardware.camera2.CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)){
                null->"RAW unknown";false->"No RAW";true->if(lens.rawCandidate)"RAW listed" else "RAW sizes unknown"
            }
            val hz=lens.topRegular?.let{"AE up to $it fps"} ?: "AE rate unknown"
            summary.place(line(listOfNotNull(raw,hz,lens.topFast?.let{"High speed $it fps"}).joinToString("   ·   "),14f,skin.ink,true),3)
        } else summary.place(line(lens.warnings.joinToString("  ")))
        summary.place(line(ProbeText.scope,13f),4)
        page.place(summary,10)
        val groups=ProbeText.groups(lens)
        val wide=resources.configuration.screenWidthDp>=700 && resources.configuration.fontScale<=1.25f
        val columns=LinearLayout(this)
        val left=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val right=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        columns.addView(left,LinearLayout.LayoutParams(0,-2,1f))
        if(wide)columns.addView(right,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(10)})
        page.place(columns,0)
        groups.forEachIndexed { index,group ->
            val box=panel()
            val contents=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="probe_rows_$index"}
            val big=group.title=="Output sizes" || group.title=="Video timing limits"
            if(big){
                val toggle=action(group.title,"group_$index") {
                    if(!expanded.add(group.title))expanded.remove(group.title)
                    contents.visibility=if(group.title in expanded)View.VISIBLE else View.GONE
                    box.findViewWithTag<Button>("probe_group_$index").text=(if(contents.visibility==View.VISIBLE)"−  " else "+  ")+group.title
                }
                contents.visibility=if(group.title in expanded)View.VISIBLE else View.GONE
                toggle.text=(if(contents.visibility==View.VISIBLE)"−  " else "+  ")+group.title
                box.place(toggle,0)
            }else box.place(line(group.title,16f,skin.accent,true).apply{ViewCompat.setAccessibilityHeading(this,true)},0)
            for((label,value) in group.rows) {
                val long=value.length>34 || label.length>22 || resources.configuration.fontScale>1.2f
                val row=LinearLayout(this).apply{orientation=if(long)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL}
                val key=line(label,13f)
                val reading=line(value,14f,skin.ink,true)
                if(long){row.place(key,0);row.place(reading,0)}
                else {
                    reading.gravity=Gravity.END
                    row.addView(key,LinearLayout.LayoutParams(0,-2,1f))
                    row.addView(reading,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(6)})
                }
                contents.place(row,6)
            }
            box.place(contents,0)
            (if(wide && index%2==1)right else left).place(box,10)
        }
        page.place(line("No photo, video, microphone audio or location is collected by this check.",13f),14)
        val y=restoreY;restoreY=0
        scroll.post{scroll.scrollTo(0,y)}
    }
    companion object {
        fun open(activity:Activity){activity.startActivity(Intent(activity,CameraReportActivity::class.java))}
    }
}
