package com.sentongoharuna.pulse

import android.os.SystemClock
import android.util.Size
import kotlin.math.*

/** Main camera quality selections. Stores numeric samples only. */
internal class Lens1021(private val v:Vision101){
    private val a=v.a
    private val prefs=a.duSharedPreferences("main.quality102",0)
    private val bench=Bench102()
    private val detector=Haze102()
    private val clock get()=SystemClock.elapsedRealtime()
    private var last=0L
    private var lens=""
    private var key=""
    private var reading:Quality102.Read?=null
    private var warning=false
    private var bound:Size?=null
    private var preview:Size?=null
    private var plan="Waiting for camera"
    private var hint=""
    private var subject:Scene101?=null
    val benchmarking get()=bench.key!=null
    val mode get()=prefs.getInt("mode",1).coerceIn(Quality102.names.indices)
    val label get()=Quality102.names[mode]
    val video get()=prefs.getBoolean("video",false)
    val maximum get()=v.on("maximum")
    fun number(name:String)=prefs.getInt(name,when(name){"detail"->56;"texture"->80;else->0}).coerceIn(0,100)
    fun set(name:String,n:Int){prefs.edit().putInt(name,n.coerceIn(0,100)).apply()}
    fun toggleVideo(){prefs.edit().putBoolean("video",!video).apply()}
    fun defaults(){
        prefs.edit().remove("mode").remove("detail").remove("texture").remove("haze").remove("video").apply()
    }
    fun bound(view:Size?,output:Size?,photo:Boolean){
        preview=view;bound=output;plan=if(photo)"Photo" else "Video"
    }
    fun reset(){
        detector.reset();bench.cancel();last=0L;warning=false;key="";lens="";reading=null;subject=null;hint=""
    }
    fun stop(){
        if(benchmarking){bench.cancel();hint="Test cancelled"}
    }
    fun begin(){
        if(!v.active||a.studioRecording()||key.isBlank()||clock-last>2200){
            hint="Enable Main analysis and wait for the live lens.";return
        }
        bench.begin(key,clock);hint=""
    }
    fun forget(){
        if(key.isEmpty())return
        prefs.edit().remove("score.$key").remove("summary.$key").apply()
        hint="Cleared this format";bench.cancel()
    }
    fun sample(r:Quality102.Read,s:Scene101,t:Long){
        val id=s.lens.id
        val k=id+"."+plan+"."+s.lens.frame+"."+s.lens.format
        if(k!=key){
            reset();key=k;lens=id
        }
        subject=s;last=t;reading=r
        warning=detector.sample(r,t,s.movement>18)
        if(benchmarking){
            if(a.studioRecording()){stop();return}
            if(bench.expired(t)){stop();hint="Hold steady in brighter light and retry";return}
            val result=bench.add(key,r,t,s.movement)?:return
            prefs.edit().putInt("score.$key",result.score)
                .putString("summary.$key","Detail "+result.detail+"  ·  contrast "+result.contrast+"  ·  noise "+result.noise).apply()
            hint="Saved for this lens and format"
        }
    }
    private fun fresh()=v.active&&last>0&&clock-last<2300&&a.frame101().id==lens
    fun recipe():Quality102.Recipe{
        val use=fresh()
        val base=if(use)subject?.let{v.rate(it.lens)}?:65 else 65
        // A low scene score must not trigger aggressive sharpening.
        val cal=if(use&&prefs.contains("score.$key"))(3*base+prefs.getInt("score.$key",65))/4 else base
        return Quality102.recipe(mode,number("detail"),number("haze"),number("texture"),
            subject.takeIf{use},reading.takeIf{use},cal)
    }
    fun video(base:Detail28):Detail28{
        if(!video||mode==3)return base
        val p=recipe()
        return base.copy(fine=p.detail,structure=p.detail*2/3,haze31=p.haze,
            smooth31=(if(mode==5)60 else 24+p.noise*2).coerceAtMost(80),guard=true,protect29=true)
    }
    fun hazeHint():String?=if(warning&&fresh())"Possible haze · check lens or backlight" else null
    fun receipt(uri:android.net.Uri,video:Boolean){
        val x=preview
        val y=bound
        val context=a.applicationContext
        val kind=if(video)"Video" else "Photo"
        Vault98.io.execute{
            runCatching{
                val actual=if(video)ResolutionReceipt.inspect(context,uri)?.encoded else{
                    val opts=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    context.contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opts)}
                    if(opts.outWidth>0&&opts.outHeight>0)Size(opts.outWidth,opts.outHeight) else null
                }
                val verdict=when{
                    actual==null->"Dimensions unavailable"
                    y==null->"No stream size"
                    min(y.width,y.height)!=min(actual.width,actual.height)||max(y.width,y.height)!=max(actual.width,actual.height)->"Size differs from stream "+y
                    else->"Stream size confirmed"
                }
                val ratio=if(x!=null&&actual!=null)" · "+Quality102.sameFrame(x.width,x.height,actual.width,actual.height) else ""
                prefs.edit().putString("receipt","Last "+kind+"  "+(actual?.toString()?:"—")+"\n"+verdict+ratio).apply()
            }
        }
    }
    fun receiptText()=prefs.getString("receipt",null)?:"Save a JPEG or video to compare file and preview."
    fun format():String{
        val x=preview;val y=bound
        return plan+"  ·  "+(y?.toString()?:"Waiting")+"  ·  preview "+(x?.toString()?:"—")+"\n"+
            if(x!=null&&y!=null)Quality102.sameFrame(x.width,x.height,y.width,y.height) else "Waiting for stream sizes"
    }
    fun readout():String{
        if(!fresh())return if(v.active)"Waiting for a live detail sample" else "Analysis off · enable in Detail & focus"
        val r=reading?:return "Waiting for sample"
        return (subject?.lens?.role?:"Camera")+"  ·  "+lens+"    /    "+label+
            "\nDetail "+r.detail+"   ·   Noise "+r.noise+"   ·   Contrast "+r.contrast+
            if(warning)"\nPossible haze. Shade the lens and check for smudges." else ""
    }
    fun report():String{
        if(bench.expired(clock)){stop();hint="Not enough usable frames. Retry on a textured subject."}
        val old=prefs.getString("summary.$key",null)
        return when{
            benchmarking->"Measuring "+bench.count+" / 9   ·   Frame a textured surface and hold steady"
            else->listOf(hint,old?:"No calibration saved for this lens and format").filter{it.isNotEmpty()}.joinToString("\n")
        }
    }
}
