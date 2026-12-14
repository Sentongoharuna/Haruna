package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Only an explicit Apply changes camera settings. Review always writes a separate clip. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal object MixedPanel {
    fun camera(a:Activity,e:ExposureController){
        if(e.mixed==null || !e.steadyAvailable)return e.tell("Open a video preview before recording")
        Editor(a,e,null).open(0)
    }
    fun review(a:Activity,uri:Uri,time:Long)=Editor(a,null,uri).open(time)

    private class Editor(val a:Activity,val e:ExposureController?,val uri:Uri?) {
        private val lens=e?.mixed
        private val review=uri!=null
        private val dialog=Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        private val wide=a.resources.configuration.screenWidthDp>=640
        private val mint=0xff70e5cd.toInt()
        private val ice=0xffa7c7df.toInt()
        private val paper=0xfff2f7fc.toInt()
        private val navy=0xff071420.toInt()
        private val scope=MixedScope(a,review,wide)
        private val worker=Executors.newSingleThreadExecutor()
        private var raw:Bitmap?=null
        private var revision=0
        private var tab=0
        private var draft=if(review)MixedLook.room else lens?.look ?: MixedLook.plain
        private var task:ClarityExport.Task?=null
        private var saved:Uri?=null
        private val fields=column()
        private lateinit var sensor:TextView
        private lateinit var report:TextView
        private lateinit var applyButton:Button
        private lateinit var play:Button
        private val tabs=mutableListOf<Button>()
        private fun dp(n:Int)=(n*a.resources.displayMetrics.density).roundToInt()
        private fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        private fun row(p:LinearLayout)=LinearLayout(a).apply{
            orientation=LinearLayout.HORIZONTAL
            gravity=Gravity.CENTER_VERTICAL
            p.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        private fun label(p:LinearLayout,s:String,size:Int=14,ink:Int=paper,strong:Boolean=false)=TextView(a).apply{
            text=s;textSize=size.toFloat();setTextColor(ink)
            if(strong)typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            setPadding(dp(4),dp(5),dp(4),dp(5))
            p.addView(this,if(p.orientation==LinearLayout.HORIZONTAL)LinearLayout.LayoutParams(0,-2,1f) else LinearLayout.LayoutParams(-1,-2))
        }
        private fun Button.paintState(on:Boolean){
            isSelected=on
            setTextColor(if(on)mint else paper)
            if(StudioHardware.on(InterfaceSkin.active(context))){
                background=StudioCardStyle.interactiveSurface(this,0xff142637.toInt(),mint,on,role=StudioCardStyle.Role.SETTING)
                return
            }
            background=GradientDrawable().apply{
                cornerRadius=dp(13).toFloat()
                setColor(if(on)0xff103438.toInt() else 0xff102435.toInt())
                setStroke(dp(1),if(on)mint else 0xff426077.toInt())
            }
        }
        private fun key(p:LinearLayout,name:String,id:String,on:Boolean=false,enabled:Boolean=true,action:()->Unit):Button{
            val button=WorkflowSetup.button(a,name,"mix_"+id,action)
            button.apply{
                textSize=14f;minWidth=0;minimumWidth=0;minHeight=dp(46)
                setPadding(dp(5),dp(7),dp(5),dp(7))
                paintState(on)
                isEnabled=enabled
                alpha=if(enabled)1f else .58f
            }
            val params=LinearLayout.LayoutParams(0,-2,1f)
            params.setMargins(dp(3),dp(4),dp(3),dp(4))
            p.addView(button,params)
            return button
        }
        private fun slider(title:String,id:String,value:Int,low:Int,allowed:Boolean,change:(Int)->MixedLook){
            val top=row(fields)
            label(top,title,15,paper,true)
            fun number(v:Int)=if(v>0)"+$v" else v.toString()
            val status=label(top,number(value),15,mint,true).apply{gravity=Gravity.END}
            val bar=SeekBar(a).apply{
                max=4-low
                progress=value-low
                tag="mix_"+id
                contentDescription=title
                isEnabled=allowed
                progressTintList=ColorStateList.valueOf(mint)
                thumbTintList=ColorStateList.valueOf(mint)
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(v:SeekBar,i:Int,fromUser:Boolean){
                        if(fromUser && task==null){
                            status.text=number(i+low)
                            edit(change(i+low),false)
                        }
                    }
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onStopTrackingTouch(v:SeekBar){}
                })
            }
            StudioTracks.fit(bar)
            fields.addView(bar,LinearLayout.LayoutParams(-1,dp(48)))
        }
        private fun edit(v:MixedLook,rebuild:Boolean=true){
            if(task!=null)return
            draft=v
            saved=null
            play.visibility=View.GONE
            scope.pick=false
            report.text=if(review)"Preview   ·   "+draft.label+"   /   Original stays intact"
                else "Draft   ·   "+draft.label+"   /   Apply to this lens"
            if(rebuild)controls()
            if(review)preview()
        }
        private fun controls(){
            fields.removeAllViews()
            tabs.forEachIndexed{i,b->b.paintState(i==tab)}
            val tone=review || lens?.available==true
            val colour=tone && lens?.colourFixed!=true
            val clean=review || e?.detail?.fastAvailable==true
            when(tab){
                0->{
                    val presets=row(fields)
                    fun preset(v:MixedLook){edit(v.copy(optical=draft.optical))}
                    key(presets,"Interior","room",draft.label=="Interior",tone){preset(MixedLook.room)}
                    key(presets,"Bright window","window",draft.label=="Bright window",tone){preset(MixedLook.window)}
                    slider("Shadow lift","lift",draft.lift,0,tone){draft.copy(lift=it)}
                    slider("Highlight roll-off","roll",draft.shoulder,0,tone){draft.copy(shoulder=it)}
                    label(fields,lens?.reason ?: "Lift dark areas and soften bright whites. Exposure stays unchanged.",13,ice)
                }
                1->{
                    slider("Warmth","warmth",draft.warmth,-4,colour){draft.copy(warmth=it)}
                    slider("Tint","tint",draft.tint,-4,colour){draft.copy(tint=it)}
                    key(row(fields),if(scope.pick)"Cancel sampling" else "Pick neutral grey","pick",scope.pick,colour){
                        scope.pick=!scope.pick
                        report.text=if(scope.pick)"Tap a mid-grey area in the picture" else "Sampling cancelled"
                        controls()
                    }
                    label(fields,when{
                        !tone->lens?.reason.orEmpty()
                        !colour->"Manual white balance takes priority."
                        else->"Warmth moves from blue to amber. Tint moves from green to magenta."
                    },13,ice)
                }
                else->{
                    label(fields,if(review)"TEXTURE" else "NOISE REDUCTION",12,mint,true)
                    val title=if(review)"Colour cleanup" else "Fast filter"
                    key(row(fields),title+if(!clean)"   ·   Unavailable" else if(draft.clean)"   ·   On" else "   ·   Off",
                        "clean",draft.clean && clean,clean){edit(draft.copy(clean=!draft.clean))}
                    if(review){
                        label(fields,"Reduce colour speckles while protecting edges and fine texture. Compare both sides before saving.",14,ice)
                    }else{
                        val optical=lens?.opticalAvailable==true
                        label(fields,"STABILISATION",12,mint,true)
                        key(row(fields),"Optical only"+if(!optical)"   ·   Unavailable" else if(draft.optical)"   ·   On" else "   ·   Off",
                            "optical",draft.optical && optical,optical){edit(draft.copy(optical=!draft.optical))}
                        label(fields,if(optical)"Uses the lens stabiliser with electronic correction off to limit cropping." else
                            "This lens or current settings do not allow optical-only stabilisation.",13,ice)
                        label(fields,e?.motionReading().orEmpty(),14,paper,true)
                    }
                }
            }
        }
        fun open(time:Long){
            val root=column().apply{setBackgroundColor(navy)}
            ViewCompat.setOnApplyWindowInsetsListener(root){v,ins->
                val b=ins.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                v.setPadding(b.left+dp(13),b.top+dp(7),b.right+dp(13),b.bottom+dp(8))
                ins
            }
            val head=row(root)
            val titles=column()
            head.addView(titles,LinearLayout.LayoutParams(0,-2,3f))
            label(titles,if(review)"REVIEW    /    SDR COPY" else "VIDEO    /    BEFORE RECORDING",11,mint,true)
            label(titles,"Mixed light",25,paper,true).setPadding(dp(4),0,0,dp(6))
            key(head,"Close","close"){dialog.dismiss()}
            val scroll=ScrollView(a)
            root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
            val body=column().apply{if(wide)orientation=LinearLayout.HORIZONTAL}
            scroll.addView(body)
            fun section():LinearLayout=column().also{
                body.addView(it,if(wide)LinearLayout.LayoutParams(0,-2,1f) else LinearLayout.LayoutParams(-1,-2))
            }
            val picture=section()
            val right=if(wide)section().apply{setPadding(dp(16),0,0,0)} else picture
            picture.addView(scope,LinearLayout.LayoutParams(-1,dp(if(wide)390 else if(review)205 else 166)))
            sensor=label(picture,if(review)"Drag the divider to compare both sides." else "Reading camera…",13,ice)
            val strip=row(right)
            listOf("Tone","Colour",if(review)"Detail" else "Motion").forEachIndexed{i,name->
                tabs.add(key(strip,name,"tab$i"){tab=i;scope.pick=false;controls()})
            }
            right.addView(fields)
            report=label(root,if(review)"Preview   ·   Interior   /   Original stays intact" else "Current   ·   "+draft.label,13,mint,true)
            report.tag="mix_report"
            val actions=row(root)
            key(actions,"Reset","reset"){edit(MixedLook.plain)}
            applyButton=key(actions,if(review)"Save copy" else "Apply","apply",true){
                if(review)save() else applyCamera()
            }
            play=key(actions,"Play copy","play",true){saved?.let{ReviewSource.play(a,it,"Mixed light copy")}}
            play.visibility=View.GONE
            scope.neutral={pair->
                scope.pick=false
                if(pair==null){report.text="Pick an evenly lit, neutral grey area";controls()}
                else edit(draft.copy(warmth=pair.first,tint=pair.second))
            }
            controls()
            dialog.setContentView(root)
            dialog.setOnDismissListener{
                revision++
                task?.cancel()
                worker.shutdownNow()
            }
            dialog.show()
            dialog.window?.setLayout(-1,-1)
            ViewCompat.requestApplyInsets(root)
            if(uri!=null)SpotColour.readMoment(a,uri,time,520){bmp,_->
                if(dialog.isShowing){
                    raw=bmp
                    if(bmp==null)report.text="Cannot read this frame" else preview()
                }
            } else live()
        }
        private fun active()=dialog.isShowing && !a.isDestroyed && !a.isFinishing
        private fun live(){
            if(!active() || e==null)return
            if(e.mixed!==lens){dialog.dismiss();return}
            val frame=e.fresh
            val lock=when{frame?.aeHeld==true->"AE locked";frame?.manual==true->"Manual";else->"Auto"}
            sensor.text=NaturalDetail.exposure(frame?.iso,frame?.shutter)+"   ·   "+lock+"\n"+lens?.reading(frame)
            val view=when(a){
                is DevelopUgandaCameraActivity->a.studioPreview()
                is DevelopUgandaLiveActivity->a.detailPreview()
                else->null
            }
            val bmp=view?.let{SpotColour.liveFrame(it,true,400) ?: SpotColour.liveFrame(it)}
            if(bmp!=null)worker.execute{
                val sample=MixedSample(bmp,bmp)
                a.runOnUiThread{if(active())scope.sample=sample}
            }
            scope.postDelayed({live()},850)
        }
        private fun preview(){
            val source=raw ?:return
            val token=++revision
            val choice=draft
            worker.execute{
                val sample=choice.inspect(source)
                a.runOnUiThread{if(active() && token==revision)scope.sample=sample}
            }
        }
        private fun applyCamera(){
            if(lens==null || e==null || e.mixed!==lens)return
            val choice=lens.effective(draft)
            if(!e.setMixed(choice)){report.text="Apply before recording with the same lens";return}
            draft=choice
            controls()
            report.text="Requested   ·   "+choice.label+"   /   "+if(choice.active)"Saved for this lens" else "Defaults restored"
            report.postDelayed({
                if(active() && lens.look!=choice && draft==choice){
                    draft=lens.look;controls();report.text="Camera declined change · restored"
                }
            },1200)
        }
        private fun save(){
            if(uri==null || task!=null || raw==null)return
            if(!draft.active){report.text="Choose an adjustment first";return}
            val choice=draft
            play.visibility=View.GONE
            report.text="Preparing copy…"
            applyButton.isEnabled=false
            fun enable(v:View,allow:Boolean){
                v.isEnabled=allow
                if(v is android.view.ViewGroup)for(i in 0 until v.childCount)enable(v.getChildAt(i),allow)
            }
            enable(fields,false)
            tabs.forEach{it.isEnabled=false}
            scope.pick=false
            val work=ClarityExport.Task(a,uri,choice.clarity(),choice){result->
                task=null
                if(active()){
                    applyButton.isEnabled=true
                    tabs.forEach{it.isEnabled=true}
                    fields.isEnabled=true
                    controls()
                    saved=result.getOrNull()
                    report.text=if(saved!=null)"Copy saved   ·   Original unchanged" else "Save failed · "+result.exceptionOrNull()?.message
                    if(saved!=null)play.visibility=View.VISIBLE
                }
            }
            task=work
            work.start()
            fun update(){
                if(!active() || task!==work)return
                report.text=if(work.publishing)"Checking copy…" else "Saving copy   "+(work.progress()?.let{"$it%"} ?: "…")
                report.postDelayed({update()},450)
            }
            update()
        }
    }
}
