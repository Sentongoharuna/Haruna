package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.content.FileProvider
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

internal fun Activity.exposureEngine()=when(this) {
    is DevelopUgandaCameraActivity -> exposureControl
    is DevelopUgandaLiveActivity -> exposureControl
    else -> null
}

/** Uses the existing status strip. No new overlay or filter in the video path. */
internal object ExposurePanel {
    private val io=Executors.newSingleThreadExecutor()

    fun show(a:Activity, e:ExposureController) {
        val c=e.limits ?: return e.tell("Waiting for camera capabilities")
        fun dp(v:Int)=(v*a.resources.displayMetrics.density).roundToInt()
        val body=LinearLayout(a).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(18),dp(16),dp(18),dp(40))
            setBackgroundColor(0xff0d1824.toInt())
        }
        val scroll=ScrollView(a).apply {addView(body)}
        val dialog=AlertDialog.Builder(a).setView(scroll).create()
        fun caption(label:String, size:Float=14f)=TextView(a).apply {
            text=label;textSize=size;setTextColor(0xffe2ecf6.toInt())
            setPadding(0,dp(5),0,dp(6))
            body.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        fun row()=LinearLayout(a).also{body.addView(it,LinearLayout.LayoutParams(-1,-2))}
        fun button(parent:LinearLayout,label:String,key:String,click:()->Unit)=Button(a).apply {
            tag="exposure_"+key;text=label;isAllCaps=false
            setTextColor(Color.WHITE);textSize=14f
            minWidth=0;minimumWidth=0;minHeight=dp(48);minimumHeight=dp(48)
            setPadding(dp(4),dp(5),dp(4),dp(5))
            backgroundTintList=null
            background=GradientDrawable().apply {
                cornerRadius=dp(10).toFloat();setColor(0xff182b3e.toInt())
                setStroke(dp(1),0xff607d95.toInt())
            }
            setOnClickListener { click() }
            parent.addView(this,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(4),dp(2),dp(3))})
        }
        caption("Exposure",22f).setTypeface(Typeface.DEFAULT,Typeface.BOLD)
        val reading=caption(e.readings()).apply {tag="exposure_readback";setTextColor(0xffa2e2ff.toInt())}
        val control=row()
        fun change(action:()->Unit) { dialog.dismiss();action() }
        val supported=c.ae || c.wb || c.manual
        if(!e.filming && supported) {
            button(control,"Auto","auto"){change{e.choose(false)}}
            button(control,"Locked","locked"){change{e.choose(true)}}
            if(!e.manual) button(control,"Re-meter","remeter"){change{e.choose(true,remeter=true)}}
        }
        if(e.canMeterPoint())button(row(),"Re-meter last tap  ·  centre if untouched","point"){change{e.meterPoint()}}
        if(e.steadyAvailable)button(row(),"Mixed light","mixed"){MixedPanel.camera(a,e)}
        if(e.steadyAvailable)button(row(),"Steady capture   ·   "+e.motion.title,"steady"){SteadyPanel.show(a,e)}
        if(!e.filming)button(row(),"Subject detail   ·   "+e.motion.title,"detail"){DetailPanel.show(a,e)}
        caption(when {
            !c.ae && !c.manual -> "This lens cannot hold exposure. Brightness may change."
            !c.wb && !e.fixedWhite -> "This lens cannot lock automatic white balance."
            e.filming -> "Recording keeps the hold. Finish the take before metering again."
            e.manual -> "Manual exposure. Choose Auto to resume metering."
            !c.ae -> "This lens uses manual ISO and shutter to hold exposure."
            else -> "Auto follows the light in preview. Re-meter takes a fresh reading and locks it. Recording holds the settings."
        },13f)
        fun slider(label:TextView,key:String,steps:Int,current:Int,describe:(Int)->String,apply:(Int)->Unit) {
            label.text=describe(current)
            val bar=SeekBar(a).apply {
                tag="exposure_"+key;max=steps;progress=current
                contentDescription=label.text
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s:SeekBar,p:Int,user:Boolean){
                        label.text=describe(p);s.contentDescription=label.text
                        if(user) apply(p)
                    }
                    override fun onStartTrackingTouch(s:SeekBar) {}
                    override fun onStopTrackingTouch(s:SeekBar) {}
                })
            }
            body.addView(bar,LinearLayout.LayoutParams(-1,dp(42)))
        }
        val range=c.ev
        if(e.canSetEv && range!=null) {
            slider(caption(""),"ev",range.upper-range.lower,e.ev-range.lower,
                {String.format(Locale.US,"Brightness   %+.2f EV",(it+range.lower)*c.step)}) {e.setEv(it+range.lower)}
        }
        val sensitivity=c.iso
        val time=c.shutter
        if(!e.filming && c.manual && sensitivity!=null && time!=null) {
            val frame=e.fresh
            val period=e.framePeriod
            var iso=sensitivity.clamp(frame?.iso ?: 200)
            var ns=time.clamp(frame?.shutter ?: 16_666_667L).coerceAtMost(period)
            val manualRow=row()
            val advanced=button(manualRow,"Manual ISO & shutter","manual"){}
            advanced.setOnClickListener {
                manualRow.visibility=View.GONE
                val times=(listOf(24,25,30,48,50,60,90,100,120,125,200,250,500,1000,2000,4000,8000)
                    .map{1_000_000_000L/it}+ns).filter{time.contains(it) && it<=period}.distinct().sortedDescending()
                if(times.isEmpty()) return@setOnClickListener
                val values=(listOf(50,64,80,100,125,160,200,250,320,400,500,640,800,1000,1250,1600,2000,2500,3200,4000,6400,12800,25600)+
                    listOf(iso,sensitivity.lower,sensitivity.upper)).filter{sensitivity.contains(it)}.distinct().sorted()
                slider(caption(""),"iso",values.lastIndex,values.indexOf(iso),{"ISO  ${values[it]}"}){iso=values[it]}
                slider(caption(""),"shutter",times.lastIndex,times.indexOf(ns),
                    {String.format(Locale.US,"Shutter   1/%d s   ·   %.2f ms",(1e9/times[it]).roundToInt(),times[it]/1e6)}){ns=times[it]}
                button(row(),"Apply manual exposure","apply") {
                    SensorSetting.fit(c,iso,ns,period)?.let { value-> change{e.manual(value)} }
                }
                scroll.post {scroll.fullScroll(View.FOCUS_DOWN)}
            }
        }
        val actions=row()
        if(!e.filming)button(actions,"Share last log","share"){share(a,e)}
        button(actions,"Done","done"){dialog.dismiss()}
        val refresh=object:Runnable {
            override fun run() {
                if(!dialog.isShowing) return
                if(e.limits!==c) {dialog.dismiss();return}
                reading.text=e.readings()
                reading.postDelayed(this,250L)
            }
        }
        dialog.setOnDismissListener {reading.removeCallbacks(refresh)}
        dialog.show()
        refresh.run()
    }

    private fun share(a:Activity,e:ExposureController) {
        io.execute {
            val uri=runCatching {
                val file=requireNotNull(ExposureTrace.previous(a))
                FileProvider.getUriForFile(a,a.packageName+".camera.report",file,file.name)
            }.getOrNull()
            Handler(Looper.getMainLooper()).post {
                if(a.isDestroyed || a.isFinishing) return@post
                if(uri==null) {e.tell("Record and finish a video to create a log");return@post}
                runCatching {
                    val send=Intent(Intent.ACTION_SEND).apply {
                        type="text/csv";putExtra(Intent.EXTRA_STREAM,uri)
                        clipData=ClipData.newUri(a.contentResolver,"Exposure log",uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    a.startActivity(Intent.createChooser(send,"Share exposure log"))
                }.onFailure{ e.tell("Cannot open the share sheet") }
            }
        }
    }
}
