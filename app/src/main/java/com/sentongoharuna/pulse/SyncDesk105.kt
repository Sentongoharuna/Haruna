package com.sentongoharuna.pulse

import android.app.*
import android.graphics.*
import android.graphics.drawable.*
import android.net.Uri
import android.view.*
import android.widget.*
import com.arthenica.ffmpegkit.FFmpegKit
import org.json.JSONObject
import java.io.File
import kotlin.math.*

internal class SyncDesk105(private val a:Activity,private val uri:Uri,private val metadata:JSONObject){
    private val dialog=Dialog(a)
    private val mint=0xff73e4ce.toInt()
    private val gold=0xffffcc83.toInt()
    private val pale=0xffb6c6d6.toInt()
    private val white=0xfff1f6fc.toInt()
    private val ctx=a.applicationContext
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density).roundToInt()
    private fun frame(active:Boolean=false)=GradientDrawable().apply{
        cornerRadius=dp(17).toFloat()
        setColor(if(active)0xff133239.toInt() else 0xff101e2d.toInt())
        setStroke(dp(1),if(active)mint else 0xff40576b.toInt())
    }
    private fun col()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val root=col()
    private val body=col()
    private val scroll=ScrollView(a).apply{addView(body)}
    private fun row(box:LinearLayout=body)=LinearLayout(a).also{box.addView(it)}
    private fun text(value:String,size:Int=14,color:Int=pale,parent:LinearLayout=body)=TextView(a).apply{
        text=value;textSize=size.toFloat();setTextColor(color)
        setPadding(dp(8),dp(6),dp(8),dp(6));parent.addView(this)
    }
    private fun key(r:LinearLayout,id:String,label:String,on:Boolean=false,action:()->Unit){
        r.addView(TextView(a).apply{
            tag="sync105.$id";text=label;textSize=14f;setTextColor(if(on)mint else white)
            gravity=Gravity.CENTER;minHeight=dp(49);setPadding(dp(4),dp(5),dp(4),dp(5))
            background=frame(on);isFocusable=true;setOnClickListener{action()}
        },LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(4),dp(3),dp(4))})
    }
    private var clock:Sync105.Clock?=null
    private var edit=Sync105.Edit()
    private var tab=0
    private var result:Pair<Uri,Sync105.Clock>?=null
    private var busy=false
    private var status="Reading picture and sound tracks…"
    @Volatile private var task=0L
    @Volatile private var cancelled=false
    fun show(){
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        root.tag="sync105.sheet"
        root.setPadding(dp(13),dp(14),dp(13),dp(12))
        root.background=frame().apply{setColor(0xfa08121f.toInt());cornerRadius=dp(26).toFloat()}
        val title=row(root)
        val brand=col()
        title.addView(brand,LinearLayout.LayoutParams(0,-2,2.4f))
        text("DU    /    100.5",12,gold,brand).letterSpacing=.13f
        text("Sync Studio",23,white,brand).setTypeface(Typeface.DEFAULT_BOLD)
        key(title,"close","Done"){dialog.dismiss()}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        dialog.setOnDismissListener{cancel()}
        dialog.show()
        val m=a.resources.displayMetrics
        dialog.window?.apply{
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(min(dp(510),(m.widthPixels*.96).toInt()),min(dp(710),(m.heightPixels*.90).toInt()))
        }
        draw()
        Vault98.io.execute{
            val found=runCatching{Sync105.inspect(ctx,uri)}
            a.runOnUiThread{
                if(!dialog.isShowing||a.isDestroyed)return@runOnUiThread
                clock=found.getOrNull()
                status=if(clock==null)"Could not read this video. Confirm file access and retry." else ""
                draw()
            }
        }
    }
    private fun cancel(){
        cancelled=true
        if(task!=0L)FFmpegKit.cancel(task)
    }
    private fun jump(u:Uri,time:Long){
        runCatching{IslandMarks.jump(a,u,maxOf(0,time))}
            .onFailure{Toast.makeText(a,"Playback unavailable",Toast.LENGTH_SHORT).show()}
    }
    private fun signed(us:Long)=if(us>0)"+${us/1000}" else "${us/1000}"
    private fun card(title:String,value:String,color:Int){
        val block=col();block.background=frame()
        text(title,12,pale,block);text(value,18,color,block).typeface=Typeface.MONOSPACE
        line.addView(block,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(4),dp(3),dp(4))})
    }
    private lateinit var line:LinearLayout
    private fun display(c:Sync105.Clock){
        line=row()
        card("AUDIO START",signed(c.start)+" ms",if(abs(c.start)>80000)gold else mint)
        card("AUDIO END",signed(c.end)+" ms",if(abs(c.end)>c.threshold)gold else mint)
        body.addView(object:View(a){
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas:Canvas){
                val x=dp(74).toFloat();val w=width-dp(83)-x
                paint.textSize=dp(12).toFloat()
                for(i in 0..1){
                    val y=dp(19+28*i).toFloat()
                    paint.color=if(i==0)mint else gold
                    canvas.drawText(if(i==0)"Start" else "End",dp(8).toFloat(),y,paint)
                    val center=x+w/2
                    val v=if(i==0)c.start else c.end
                    val px=w*.5f*(v/500000f).coerceIn(-1f,1f)
                    paint.strokeWidth=dp(2).toFloat()
                    canvas.drawLine(x,y-dp(4),x+w,y-dp(4),paint)
                    canvas.drawCircle(center+px,y-dp(4),dp(5).toFloat(),paint)
                    val label=if(v==0L)"Aligned" else if(v<0)"Earlier" else "Later"
                    canvas.drawText(label,x+w+dp(10),y,paint)
                }
                paint.color=pale
                canvas.drawLine(x+w/2,dp(3).toFloat(),x+w/2,dp(55).toFloat(),paint)
            }
        },-1,dp(58))
        text("Centre = aligned    /    ±500 ms scale",12)
    }
    private fun tune(label:String,range:Int,step:Int,value:Int,unit:String,change:(Int)->Unit){
        val v=text("$label    $value $unit",15,white)
        body.addView(SeekBar(a).apply{
            tag="sync105.$unit";max=2*range/step;progress=(range+value)/step
            progressTintList=android.content.res.ColorStateList.valueOf(mint)
            thumbTintList=android.content.res.ColorStateList.valueOf(gold)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(bar:SeekBar){}
                override fun onStopTrackingTouch(bar:SeekBar){}
                override fun onProgressChanged(bar:SeekBar,n:Int,user:Boolean){
                    val next=n*step-range;change(next);v.text="$label    $next $unit"
                }
            })
        },-1,dp(38))
    }
    private fun draw(){
        body.removeAllViews()
        if(status.isNotEmpty())text(status,14,gold)
        val c=clock?:return
        if(busy){key(row(),"cancel","Cancel processing"){cancel()};return}
        val tabs=row()
        listOf("Inspect","Adjust","Copy").forEachIndexed{i,s->key(tabs,"tab$i",s,tab==i){tab=i;scroll.scrollTo(0,0);draw()}}
        if(!c.hasSound||c.channels !in 1..2){
            text(if(!c.hasSound)c.advice else "Keep the original multichannel mix. Adjustments support mono and stereo.",15,gold)
            key(row(),"play","Play original"){jump(uri,0)}
            return
        }
        when(tab){
            0->{
                display(c)
                text(c.advice,14,white)
                text("${c.frames} frames    ·    ${c.hz} Hz    ·    ${c.channels} ch\nLongest sound interval   ${c.longest/1000} ms")
                val controls=row()
                key(controls,"head","Play start"){jump(uri,0)}
                key(controls,"gap","Hear gap"){jump(uri,c.hole/1000-1200)}
                key(controls,"tail","Play end"){jump(uri,c.length/1000-4000)}
                text("Offsets compare track coverage. Use a clap or a visible word to check actual sync.",13)
                for(k in listOf("pcm33","flow35"))metadata.optString(k).takeIf{it.isNotBlank()}?.let{text(it,13)}
            }
            1->{
                text("Move speech earlier with − or later with +. Use the first and last clap to check speed.",14)
                tune("Sound shift",2000,1,edit.shift,"ms"){edit=edit.copy(shift=it)}
                val keys=row()
                for(n in listOf(-10,-1,1,10))key(keys,"nudge$n",if(n>0)"+$n" else "$n"){
                    edit=edit.copy(shift=(edit.shift+n).coerceIn(-2000,2000));draw()
                }
                tune("Speed correction",10000,10,edit.ppm,"ppm"){edit=edit.copy(ppm=it)}
                text("+1000 ppm speeds up sound by about 1 ms per second. This also changes pitch slightly. Use only for verified drift.",13)
                val r=row()
                key(r,"match","Align starts"){edit=edit.copy(shift=(-c.start/1000).coerceIn(-2000,2000).toInt());draw()}
                key(r,"reset","Reset"){edit=Sync105.Edit();draw()}
                key(row(),"fit",if(edit.fit)"Fit to picture" else "Keep audio tail",edit.fit){edit=edit.copy(fit=!edit.fit);draw()}
                key(row(),"voice","Speech loudness   "+if(edit.normalize)"On" else "Off",edit.normalize){edit=edit.copy(normalize=!edit.normalize);draw()}
            }
            else->{
                text("${c.width} × ${c.height}   ·   ${c.codec.substringAfter('/').uppercase()}   ·   AAC 48 kHz",15,mint)
                text("Shift   ${edit.shift} ms    /    ${edit.ppm} ppm\n"+(if(edit.fit)"Trim or pad sound to the picture" else "Keep audio after the picture")+
                    (if(edit.normalize)"   ·   Speech target −16 LUFS" else ""))
                text("Timing gaps use silence. A negative shift can trim the start. The original stays intact.")
                key(row(),"save","Save a verified copy",true){
                    AlertDialog.Builder(a).setTitle("Save to Gallery?").setMessage("A new video with the original picture and processed sound will be visible in Movies/develop.uganda.").setNegativeButton("Cancel",null)
                        .setPositiveButton("Save"){_,_->render(c,edit)}.show()
                }
                result?.let{(out,updated)->
                    text("LAST VERIFIED COPY",12,mint);display(updated)
                    val keys=row()
                    key(keys,"ab1","Original"){jump(uri,0)}
                    key(keys,"ab2","New copy"){jump(out,0)}
                }
            }
        }
    }
    private fun render(c:Sync105.Clock,e:Sync105.Edit){
        if(busy)return
        busy=true;cancelled=false;status="Processing sound and checking picture…";draw()
        Review32.io.execute{
            val saved=runCatching{
                val size=runCatching{ctx.contentResolver.openAssetFileDescriptor(uri,"r")?.use{it.length}}.getOrNull()?:0
                val needed=max(size,c.length/10)*2+Engine971.reserve
                require(ctx.cacheDir.usableSpace>needed){"Free space for a working copy and retry."}
                val tmp=File.createTempFile("sync105-",".mp4",ctx.cacheDir)
                try{
                    check(!cancelled)
                    val verified=Sync105.render(ctx,uri,c,e,tmp){task=it;check(!cancelled)}
                    task=0
                    check(!cancelled)
                    ClarityExport.publish(ctx,tmp,"DU_Sync") to verified
                }finally{tmp.delete();task=0}
            }
            a.runOnUiThread{
                if(!dialog.isShowing||a.isDestroyed)return@runOnUiThread
                busy=false
                status=when{
                    saved.isSuccess->"Saved to Movies/develop.uganda"
                    cancelled->"Cancelled. Original kept."
                    else->saved.exceptionOrNull()?.message?:"Check storage and retry."
                }
                saved.getOrNull()?.let{result=it};draw()
            }
        }
    }
}
