package com.sentongoharuna.pulse

import android.app.Dialog
import android.graphics.*
import android.graphics.drawable.*
import android.view.*
import android.widget.*
import kotlin.math.*

internal class VisionPanel101(private val v:Vision101){
    private val a=v.a
    internal val dialog=Dialog(a)
    private val mint=0xff77efd6.toInt()
    private val ink=0xfff3f7ff.toInt()
    private val grey=0xffbacadd.toInt()
    private val gold=0xffffcf89.toInt()
    private fun dp(x:Int)=(a.resources.displayMetrics.density*x).roundToInt()
    private fun col()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val root=col()
    private val body=col()
    private val nav=LinearLayout(a)
    private val scroll=ScrollView(a).apply{addView(body)}
    private fun surface(on:Boolean=false)=GradientDrawable().apply{
        cornerRadius=dp(16).toFloat();setColor(if(on)0xeb153934.toInt() else 0xa6112030.toInt())
        setStroke(dp(1),if(on)mint else 0xff42566d.toInt())
    }
    private fun row()=LinearLayout(a).also{body.addView(it,-1,-2)}
    private fun text(s:String,size:Int=14,color:Int=grey)=TextView(a).apply{
        text=s;textSize=size.toFloat();setTextColor(color);setPadding(dp(7),dp(6),dp(7),dp(6))
    }
    private fun line(s:String,size:Int=14,color:Int=grey)=text(s,size,color).also{body.addView(it)}
    private fun key(r:LinearLayout,id:String,s:String,on:Boolean=false,action:()->Unit){
        r.addView(text(s,14,if(on)mint else ink).apply{
            gravity=Gravity.CENTER;tag="main101.$id";minHeight=dp(47);isFocusable=true
            background=surface(on);setOnClickListener{action()}
        },LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(4),dp(3),dp(4))})
    }
    private val score=text("—",28,mint).apply{typeface=Typeface.DEFAULT_BOLD}
    private val title=text("",13,grey)
    private val feedback=text("",14,ink)
    private val picture=ImageView(a).apply{scaleType=ImageView.ScaleType.CENTER_CROP}
    private val meter=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
        max=100;progressTintList=android.content.res.ColorStateList.valueOf(mint)
    }
    private var tab=0
    private var message=""
    private var copy:ClarityExport.Task?=null
    @Volatile private var photo=false
    private var lens=""
    private fun toast(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun toggle(r:LinearLayout,id:String,label:String,base:Boolean=true){
        val active=v.on(id,base)
        key(r,id,"$label  ·  "+if(active)"On" else "Off",active){
            v.prefs.edit().putBoolean(id,!active).apply()
            if(id=="analyse"){a.clear101();v.resetFrame()}
            if(id=="fit"||id=="maximum"||id=="adaptive")message="Applies on the next camera connection."
            v.updateHud();draw()
        }
    }
    private fun slider(id:String,label:String,n:Int){
        val t=line("$label   $n%",14,ink)
        body.addView(SeekBar(a).apply{
            contentDescription=label;tag="main101.$id";progress=n
            progressTintList=android.content.res.ColorStateList.valueOf(mint)
            thumbTintList=android.content.res.ColorStateList.valueOf(gold)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(bar:SeekBar,i:Int,user:Boolean){
                    if(user){t.text="$label   $i%";v.prefs.edit().putInt(id,i).apply()}
                }
                override fun onStartTrackingTouch(bar:SeekBar){}
                override fun onStopTrackingTouch(bar:SeekBar){}
            })
        },-1,dp(36))
    }
    fun show(){
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        root.setPadding(dp(13),dp(9),dp(13),dp(11))
        root.background=surface().apply{setColor(0xf408121f.toInt());cornerRadius=dp(24).toFloat()}
        val header=LinearLayout(a)
        val brand=col()
        brand.addView(text("MAIN    /    101.6",12,gold).apply{letterSpacing=.15f})
        brand.addView(text("Detail & focus",21,ink).apply{typeface=Typeface.DEFAULT_BOLD})
        header.addView(brand,LinearLayout.LayoutParams(0,-2,2.3f))
        key(header,"close","Done"){dialog.dismiss()}
        root.addView(header);root.addView(nav)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        dialog.setOnDismissListener{v.dialog=null;copy?.cancel();photo=false}
        dialog.show()
        val m=a.resources.displayMetrics
        dialog.window?.apply{
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT));setDimAmount(.08f)
            setLayout(min(dp(484),(m.widthPixels*.95f).toInt()),min(dp(685),(m.heightPixels*.88f).toInt()))
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        }
        draw()
    }
    fun refresh(){
        val s=v.scene
        score.text=if(s==null)"—" else "${s.confidence}%"
        meter.progress=s?.confidence?:0
        title.text=if(s==null)"Waiting for data" else "${v.af(s.lens.af)}   /   ISO "+s.lens.iso.takeIf{it>0}.let{it?:"—"}
        feedback.text=when{
            !v.active->"Live analysis is off"
            s==null->"Reading the camera…"
            tab==1->v.detail
            else->s.reason
        }
        picture.setImageBitmap(v.crop)
        if(s!=null&&lens!=s.lens.id)draw()
    }
    private fun draw(){
        val l=v.scene?.lens?:a.frame101();lens=l.id
        nav.removeAllViews();body.removeAllViews()
        listOf("Detail","Focus","Capture").forEachIndexed{i,s->key(nav,"tab$i",s,i==tab){
            tab=i;message="";scroll.scrollTo(0,0);draw()
        }}
        val bar=row()
        val stats=col()
        for(item in listOf<View>(score,title,picture,meter,feedback))(item.parent as? ViewGroup)?.removeView(item)
        stats.addView(score);stats.addView(title);stats.addView(meter,-1,dp(8))
        bar.addView(stats,LinearLayout.LayoutParams(0,-2,1f))
        if(v.crop!=null)bar.addView(picture,dp(82),dp(82))
        body.addView(feedback)
        if(message.isNotEmpty())line(message,14,gold)
        refresh()
        when(tab){
            0->{
                line("${l.role}   /   ${l.frame}   /   ${l.format}",15,mint)
                line(a.zoomDetail(),13)
                slider("amount.$lens","Texture",v.amount(l))
                slider("noise.$lens","Noise reduction",v.noise(l))
                line("Use these values on a copy, or request the nearest sensor settings for future shots.",13)
                row().also{r->
                    key(r,"sensor","Apply to camera"){message=a.tune101(false);draw()}
                    key(r,"auto","Camera defaults"){message=a.tune101(true);draw()}
                }
                if(copy!=null||photo)key(row(),"cancel","Cancel copy"){copy?.cancel();copy=null;photo=false;draw()}
                else{
                    val r=row()
                    key(r,"jpeg","Photo copy"){save(false)}
                    key(r,"video","Video copy"){save(true)}
                }
                toggle(row(),"autoVideo","Tune automatic Vivid Detail copies",false)
                line("Uses lens and scene readings on the next automatic SDR copy when Vivid Detail is active.",13)
                key(row(),"resetLens","Restore this lens"){
                    v.prefs.edit().remove("amount.$lens").remove("noise.$lens").apply();draw()
                }
            }
            1->{
                line("FOCUS TARGET",12,gold)
                v.modes.chunked(2).forEachIndexed{i,names->
                    val r=row()
                    names.forEachIndexed{j,s->val n=i*2+j
                        key(r,"mode$n",s,v.mode==n){
                            a.clear101();v.trackingReset()
                            v.prefs.edit().putInt("mode",n).putInt("speed",when(n){5->4;8->1;9->0;else->2}).putBoolean("analyse",true).apply()
                            draw()
                        }
                    }
                }
                line("REFOCUS RESPONSE",12,gold)
                var speed=row()
                v.speeds.forEachIndexed{i,s->if(i==3)speed=row();key(speed,"speed$i",s,v.speed==i){a.clear101();v.trackingReset();v.prefs.edit().putInt("speed",i).apply();draw()}}
                line(when(v.mode){
                    0->"Camera AF stays in charge. Percentage estimates visible texture, motion and camera feedback."
                    1,2->"Find a face locally. Tap to prefer one. Visible eye size estimates proximity."
                    4->"Group focus uses median face size as a distance clue. Align faces at similar depths."
                    7->"Set lens distance with Main’s focus dial. Tap to inspect detail without tracking."
                    else->"Close this panel and tap your subject. Lost patches are held briefly before release."
                })
                val opt=CameraButtonSetup.Option.DOUBLE
                val enabled=CameraButtonSetup.get(a,opt)=="Focus magnifier"
                key(row(),"glass","Double tap magnifier   ·   "+if(enabled)"On" else "Off",enabled){
                    if(!enabled)v.prefs.edit().putString("double",CameraButtonSetup.get(a,opt)).apply()
                    CameraButtonSetup.set(a,opt,if(enabled)v.prefs.getString("double",null)?:opt.defaultValue else "Focus magnifier")
                    draw()
                }
                line("Drag the enlarged view to move it. Tap it to close. Only the monitor changes.",13)
            }
            else->{
                line("VIEWFINDER",12,gold)
                row().also{toggle(it,"analyse","Analysis");toggle(it,"hud","Score",false)}
                toggle(row(),"fit","Fit complete preview",false)
                line("${a.captureRangeDescription()}",13)
                line("RECORDING PRIORITY",12,gold)
                toggle(row(),"instant","Queue Record while connecting")
                toggle(row(),"maximum","Maximum compatible auto quality")
                toggle(row(),"adaptive","Adaptive preview")
                line("An early press waits up to 8 seconds. Tap Cancel or leave the camera to clear it. Manual formats take priority.",13)
                toggle(row(),"learn","Local lens calibration")
                line("${v.prefs.getInt("count.$lens",0)} saves   ·   "+(v.prefs.getString("last.$lens",null)?:"No measurements yet"))
                key(row(),"reset","Restore defaults & clear lens history"){
                    if(CameraButtonSetup.get(a,CameraButtonSetup.Option.DOUBLE)=="Focus magnifier")
                        CameraButtonSetup.set(a,CameraButtonSetup.Option.DOUBLE,v.prefs.getString("double",null)?:"Lens / punch-in")
                    v.prefs.edit().clear().apply();v.resetFrame();a.clear101();draw()
                }
            }
        }
    }
    private fun save(video:Boolean){
        if(a.studioRecording()){toast("Finish recording before processing a copy");return}
        val uri=(if(video)v.lastClip else v.lastPhoto)?:run{toast(if(video)"Record a Main video first" else "Take a Main JPEG first");return}
        val s=(if(video)v.videoScene else v.photoScene)?:v.scene?:run{toast("Wait for a detail reading");return}
        if(s.lens.id!=lens){toast("Switch to the capture lens to tune this copy");return}
        val sharp=Optics101.strength(s,v.amount(s.lens))
        val noise=v.noise(s.lens)
        android.app.AlertDialog.Builder(a).setTitle(if(video)"Save SDR video copy?" else "Save JPEG copy?")
            .setMessage("Save a processed copy in the public gallery. ${s.lens.role} lens · texture $sharp% · noise reduction $noise%. Keep this panel open.")
            .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                fun finish(result:String){copy=null;photo=false;if(dialog.isShowing){message=result;draw()}}
                if(video){
                    copy=ClarityExport.Task(a,uri,ClarityStyle(),detail=Detail28(fine=sharp,structure=sharp/2,colour=0,light=0,smooth31=noise,balance30=0,auto=false)){out->
                        finish(out.fold({"Saved in Movies"},{"Copy failed · original retained"}))
                    }.also{it.start()}
                }else{
                    photo=true
                    Review32.io.execute{
                        val done=runCatching{DetailCopy101.save(a.applicationContext,uri,sharp,noise,v.desk.on("shadows")){photo}}
                        a.runOnUiThread{finish(done.fold({"Saved in Pictures/DU"},{it.message?:"Original retained"}))}
                    }
                }
                draw()
            }.show()
    }
}
