package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.camera.core.Camera
import androidx.camera.video.Quality
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import java.util.Locale

internal enum class TakeMode(val label:String,val note:String,val photo:Boolean=false,val tier:Int=0) {
    VIDEO("Video","Clean recording at the chosen size and frame rate."),
    PHOTO("Photo","Use your saved photo preset and focus settings.",true),
    PRO_VIDEO("Pro video","Shutter, ISO, white balance, focus and frame rate beside the shutter.",false,1),
    PRO_PHOTO("Pro photo","Direct exposure, focus, timer and burst controls.",true,1),
    EXPERT_VIDEO("Expert video","Sensor controls plus bitrate, scopes, manual colour, monitoring and audio.",false,2),
    EXPERT_PHOTO("Expert photo","Sensor controls plus file format, focus stacking and bracketing where supported.",true,2),
    SLOW("Slow motion","Requests 60 fps where supported. Saves a slower silent copy after recording. Lower capture rates give less fluid motion."),
    LAPSE("Hyperlapse","Requests stabilisation where available. Saves a faster silent copy. Allow extra space for the full recording.");
    val timed get()=this==SLOW||this==LAPSE
    val speeds get()=if(this==SLOW)listOf(.5f,.25f) else listOf(2f,4f,8f,12f)
    fun speed(a:Activity):Float {
        if(!timed)return 1f
        val p=WorkflowSetup.prefs(a)
        return speeds.getOrElse(p.getInt("time.$name",if(this==SLOW)0 else 1)){speeds.first()}
    }
    companion object {const val EXTRA="du_in_camera_mode"}
}

internal object CaptureFinish {
    val sizes=listOf("Small","Regular","Large")
    val rims=listOf("Steel","Copper","Matte")
    fun radius(v:View)=listOf(17f,21f,24f).getOrElse(WorkflowSetup.prefs(v.context).getInt("shutter.size",1)){21f}*v.resources.displayMetrics.density
    fun draw(v:View,canvas:Canvas,cx:Float,cy:Float,active:Boolean,still:Boolean,busy:Boolean,paint:Paint) {
        val radius=radius(v)
        val material=WorkflowSetup.prefs(v.context).getInt("shutter.finish",0)
        val tone=when(material){1->0xffffab64.toInt();2->0xffa4b9c6.toInt();else->0xffe5eff2.toInt()}
        paint.style=Paint.Style.FILL;paint.color=0xff0a1117.toInt()
        canvas.drawCircle(cx,cy,radius,paint)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=radius*.075f;paint.color=tone
        canvas.drawCircle(cx,cy,radius*.91f,paint)
        if(material!=2) {
            canvas.save()
            for(i in 0 until 24) {
                paint.strokeWidth=radius*.032f
                paint.color=if(i%6==0)tone else 0xff73838b.toInt()
                canvas.drawLine(cx,cy-radius*.82f,cx,cy-radius*(if(i%6==0).68f else .755f),paint)
                canvas.rotate(15f,cx,cy)
            }
            canvas.restore()
        }
        paint.style=Paint.Style.FILL
        paint.color=when{busy->0xffffbd58.toInt();still&&!active->Color.WHITE;else->0xffff423e.toInt()}
        if(!v.isEnabled)paint.alpha=140
        if(active) {
            val h=radius*.44f
            canvas.drawRoundRect(cx-h,cy-h,cx+h,cy+h,radius*.12f,radius*.12f,paint)
        } else canvas.drawCircle(cx,cy,radius*(if(busy).3f else if(material==2).71f else .62f),paint)
    }
    fun customise(a:Activity) {
        val p=WorkflowSetup.prefs(a)
        val box=WorkflowSetup.column(a)
        val demo=object:View(a) {
            val brush=Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c:Canvas){
                super.onDraw(c)
                for(i in 0..2)CaptureFinish.draw(this,c,width*(i+.5f)/3,height*.5f,i==2,i==1,false,brush)
            }
        }
        box.addView(demo,LinearLayout.LayoutParams(-1,(66*a.resources.displayMetrics.density).toInt()))
        val rows=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        box.addView(rows)
        fun redraw(v:View){
            v.invalidate()
            if(v is ViewGroup)for(i in 0 until v.childCount)redraw(v.getChildAt(i))
        }
        fun refresh() {
            rows.removeAllViews();demo.invalidate()
            redraw(a.window.decorView)
            for((field,names) in listOf("size" to sizes,"finish" to rims)){
                rows.addView(WorkflowSetup.title(a,if(field=="size")"Shutter size" else "Rim finish"))
                val grid=StudioTileGrid(a,86,3)
                names.forEachIndexed{i,s->
                    grid.addView(WorkflowSetup.button(a,s,"shutter_"+field+i){
                        p.edit().putInt("shutter.$field",i).apply();refresh()
                    }.apply{isSelected=i==p.getInt("shutter.$field",if(field=="size")1 else 0)})
                }
                rows.addView(grid)
            }
            WorkflowSetup.toggleFor(a,rows,"Show mode names below icons","shutter_names","Prepare",
                {p.getBoolean("shutter.names",true)}){on->
                p.edit().putBoolean("shutter.names",on).apply()
                redraw(a.window.decorView)
            }
            WorkflowSetup.toggleFor(a,rows,"Dark labels over bright scenes","shutter_contrast","Direct",
                {p.getBoolean("shutter.contrast",true)}){on->
                p.edit().putBoolean("shutter.contrast",on).apply()
                redraw(a.window.decorView)
            }
        }
        refresh()
        box.addView(WorkflowSetup.button(a,"Restore camera controls","shutter_restore"){
            p.edit().remove("shutter.size").remove("shutter.finish").remove("shutter.names").remove("shutter.contrast").apply();refresh()
            a.window.decorView.invalidate()
        })
        WorkflowSetup.sheet(a,"Shutter and icons",box)
    }
}

/** Hardware processing preferences are independent by camera page and output type.
 * Unsupported request keys are skipped and explicit manual dials are applied last. */
@OptIn(androidx.camera.camera2.interop.ExperimentalCamera2Interop::class)
internal object LensDetail {
    val choices=listOf("Balanced","Texture","Low noise","Device")
    private fun key(page:DevelopUgandaCameraPage,photo:Boolean)="sensor.finish.$page.$photo"
    fun value(a:Activity,page:DevelopUgandaCameraPage,photo:Boolean)=WorkflowSetup.prefs(a).getInt(key(page,photo),if(photo)1 else 0).coerceIn(0,3)
    fun save(a:Activity,page:DevelopUgandaCameraPage,photo:Boolean,index:Int)=WorkflowSetup.prefs(a).edit().putInt(key(page,photo),index).apply()
    fun apply(a:Activity,p:DevelopUgandaCameraPage,cam:Camera?,photo:Boolean,hz:Int,b:CaptureRequestOptions.Builder):String {
        if(cam==null)return "Waiting for lens"
        val choice=value(a,p,photo)
        if(choice==3)return "Existing camera processing"
        return runCatching {
            val info=Camera2CameraInfo.from(cam.cameraInfo)
            val motion=!photo&&hz>40
            val labels=mutableListOf<String>()
            fun request(k:R.Key<Int>,source:C.Key<IntArray>,title:String,order:List<Int>) {
                val available=info.getCameraCharacteristic(source) ?:return
                val mode=order.firstOrNull{it in available}?:return
                b.setCaptureRequestOption(k,mode)
                val status=when(mode){1->"Fast";2->"HQ";3->"Minimal";else->"Auto"}
                labels+="$title $status"
            }
            val fast=listOf(1)
            val best=listOf(2,1)
            request(R.EDGE_MODE,C.EDGE_AVAILABLE_EDGE_MODES,"Edges",if(motion||choice==0&&!photo)fast else best)
            request(R.NOISE_REDUCTION_MODE,C.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES,"Noise",
                when{choice==1->listOf(R.NOISE_REDUCTION_MODE_MINIMAL,R.NOISE_REDUCTION_MODE_FAST)
                    motion||!photo&&choice==0->fast;else->best})
            request(R.COLOR_CORRECTION_ABERRATION_MODE,C.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES,"Fringe",if(motion)fast else best)
            request(R.HOT_PIXEL_MODE,C.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES,"Hot pixels",if(motion)fast else best)
            if(labels.isEmpty())"Processing controls unavailable" else "Requested · "+labels.joinToString("   ")
        }.getOrDefault("Lens processing unavailable")
    }
}

internal class CaptureDesk(private val a:Activity, private val page:DevelopUgandaCameraPage,
    private val light:ExposureKeeper, private val resolution:RecordingResolution,
    private val locked:()->Boolean, private val select:(TakeMode)->Unit,
    private val restart:()->Unit, private val detail:()->String) {
    private val camera get()=a as? DevelopUgandaCameraActivity
    private val d=a.resources.displayMetrics.density
    private fun dp(v:Int)=(v*d+.5f).toInt()
    private val p=WorkflowSetup.prefs(a)
    private val options=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
    private val modeButton=WorkflowSetup.button(a,"Video  ▾","du_modes"){show()}
    private val row=LinearLayout(a).apply {gravity=Gravity.CENTER;tag="du_capture_row"}
    val view=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_HORIZONTAL;tag="du_capture_controls"}
    var mode=TakeMode.VIDEO
        private set
    private fun style(b:Button){
        b.isAllCaps=false;b.maxLines=2;b.ellipsize=android.text.TextUtils.TruncateAt.END;b.setPadding(dp(4),0,dp(4),0)
        b.minWidth=0;b.minimumWidth=0;b.minimumHeight=dp(48);b.minHeight=dp(48)
        b.textSize=13f;b.stateListAnimator=null;b.elevation=0f
        b.setTag(com.sentongoharuna.pulse.R.id.du_camera_clear_edge,b.background)
    }
    init {
        view.addView(options,LinearLayout.LayoutParams(-1,-2))
        view.addView(row,LinearLayout.LayoutParams(-1,-2))
        for(b in listOf(modeButton,resolution.button(),light.button())){
            style(b)
            row.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(2);marginEnd=dp(2)})
        }
        modeButton.setOnLongClickListener{CaptureFinish.customise(a);true}
    }
    fun update(next:TakeMode) {
        mode=next;modeButton.text=next.label+"  ▾"
        modeButton.contentDescription="Choose camera mode. "+next.label
        options.removeAllViews()
        if(next.tier>0) {
            val buttons=LinearLayout(a).apply{gravity=Gravity.CENTER}
            val scroll=HorizontalScrollView(a).apply{isHorizontalScrollBarEnabled=false;addView(buttons)}
            options.addView(scroll,LinearLayout.LayoutParams(-2,-2).apply{gravity=Gravity.CENTER_HORIZONTAL})
            fun quick(text:String,key:String,click:()->Unit){
                val b=WorkflowSetup.button(a,text,"du_quick_$key",click)
                style(b)
                b.minWidth=dp(48)
                b.setPadding(dp(if(next.tier==2)4 else 9),0,dp(if(next.tier==2)4 else 9),0)
                b.contentDescription=text
                buttons.addView(b)
            }
            quick("ISO","iso"){adjust(0,"ISO / gain")}
            quick("Shutter","shutter"){adjust(0,"Shutter speed")}
            quick("WB","wb"){adjust(2,"White balance")}
            quick("Focus","focus"){adjust(1,"Focus and subject")}
            if(next.photo)quick("Timer","timer"){adjust(3,"Photo timer")}
            else quick("FPS","fps"){adjust(3,"Frame rate")}
            if(next.tier==2) {
                if(next.photo){
                    quick("Format","format"){adjust(3,"Photo file format")}
                    quick("Sequence","sequence"){adjust(3,"Photo sequence")}
                }else{
                    quick("Mbps","bits"){adjust(3,"Encoder bitrate")}
                    quick("Scopes","scope"){adjust(3,"Histogram or vectorscope")}
                }
                quick("Colour","colour"){camera?.let{MainCameraAdjustments(it,2).show()}}
            }
        }
        if(next.timed) {
            val speed=next.speed(a)
            modeButton.text=(if(next==TakeMode.SLOW)"Slow" else "Lapse")+"  "+speedText(speed)+" ▾"
        }
    }
    private fun speedText(n:Float)=if(n>=1)"${n.toInt()}×" else "$n×"
    private fun adjust(group:Int,name:String) {
        val c=camera ?: return
        val dial=c.proDials(group).firstOrNull{it.name==name}
        if(dial==null||dial.apply==null||dial.values.isEmpty()){Toast.makeText(a,dial?.detail?:"Unavailable on this lens",Toast.LENGTH_LONG).show();return}
        DevelopUgandaDialogStyler.PageBuilder(a).setTitle(name)
            .setSingleChoiceItems(dial.values.toTypedArray(),dial.index){dialog,n->dialog.dismiss();dial.apply.invoke(n)}
            .setNegativeButton("Cancel",null).show()
    }
    fun show() {
        val box=WorkflowSetup.column(a)
        val skin=InterfaceSkin.active(a)
        lateinit var sheet:AlertDialog
        val title=WorkflowSetup.title(a,mode.note).apply{tag="take_note";setTextColor(skin.accent)}
        box.addView(title)
        if(page!=DevelopUgandaCameraPage.MAIN)box.addView(WorkflowSetup.title(a,
            if(page==DevelopUgandaCameraPage.LIVE)"Video stays in Live. Photo opens the Live still profile in Main. Advanced modes open Main."
            else "Video and Photo stay here. Advanced modes open Main."))
        val grid=StudioTileGrid(a,134,2)
        for(entry in TakeMode.entries){
            val b=WorkflowSetup.button(a,entry.label,"take_"+entry.name) {
                if(locked()){Toast.makeText(a,"Finish the take before switching",Toast.LENGTH_SHORT).show()}
                else{
                    sheet.dismiss()
                    if(page!=DevelopUgandaCameraPage.MAIN&&(entry.timed||entry.tier>0)){
                        a.startActivity(Intent(a,DevelopUgandaAllProCameraActivity::class.java).putExtra(TakeMode.EXTRA,entry.name))
                    }else select(entry)
                }
            }.apply { isSelected=entry==mode;minHeight=dp(49);contentDescription=entry.label+". "+entry.note }
            b.studioMark(when{entry.photo->"resolution";entry.timed->"review";else->"record"},if(entry==mode)skin.accent else skin.stage(if(entry.photo)"Prepare" else "Shoot"))
            grid.addView(b)
        }
        box.addView(grid)
        if(mode.timed) {
            box.addView(WorkflowSetup.title(a,"Playback speed   ·   original retained"))
            val speeds=StudioTileGrid(a,72,4)
            mode.speeds.forEachIndexed{i,value->
                speeds.addView(WorkflowSetup.button(a,speedText(value),"du_rate_$i"){
                    if(!locked()){
                        p.edit().putInt("time.${mode.name}",i).apply();update(mode)
                        mode.speeds.indices.forEach{speeds.getChildAt(it).isSelected=it==i}
                    }
                }.apply{isSelected=value==mode.speed(a);isEnabled=!locked()})
            }
            box.addView(speeds)
        }
        if(mode.tier>0){
            val g=StudioTileGrid(a,120,2)
            for(index in 0..(if(mode.tier==2)3 else 1))g.addView(WorkflowSetup.button(a,MainCameraAdjustments.groups[index],"du_group_$index"){
                sheet.dismiss();camera?.let{MainCameraAdjustments(it,index).show()}
            })
            box.addView(g)
        }
        val controls=StudioTileGrid(a,115,2)
        controls.addView(WorkflowSetup.button(a,"Lens detail","du_detail"){sheet.dismiss();processing()})
        controls.addView(WorkflowSetup.button(a,if(mode.photo)"Photo quality" else "Video quality","du_quality"){
            sheet.dismiss()
            if(mode.photo)PhotoLab.show(a,page,true){if(!locked())restart()}
            else Footage.panel(a,page,rebind={if(!locked())restart()})
        }.apply{isEnabled=!locked()})
        controls.addView(WorkflowSetup.button(a,"Shutter & icons","du_finish"){sheet.dismiss();CaptureFinish.customise(a)})
        controls.addView(WorkflowSetup.button(a,"Brightness","du_light_options"){sheet.dismiss();light.panel()})
        box.addView(controls)
        if(page==DevelopUgandaCameraPage.MAIN) {
            box.addView(WorkflowSetup.button(a,"12 camera tools","du_direct_tools"){sheet.dismiss();StudioToolActions.directory(a)})
            TimeCopy.reviewButton(a,box)
        }
        sheet=WorkflowSetup.sheet(a,"Capture mode",box)
    }
    private fun processing() {
        val box=WorkflowSetup.column(a)
        val photos=mode.photo
        val top=WorkflowSetup.title(a,detail()).apply{tag="du_detail_status";setTextColor(InterfaceSkin.active(a).accent)}
        box.addView(top)
        val g=StudioTileGrid(a,124,2)
        val before=LensDetail.value(a,page,photos)
        val descriptions=listOf("Balances detail with recording speed.","Keeps fine texture with lighter noise reduction. Grain can be more visible.",
            "Requests stronger noise control below 41 fps. Fine texture may soften.","Leaves existing camera processing unchanged.")
        val note=WorkflowSetup.title(a,descriptions[before])
        fun choose(i:Int){
            LensDetail.save(a,page,photos,i)
            LensDetail.choices.indices.forEach{g.getChildAt(it).isSelected=i==it}
            note.text=descriptions[i];top.text="Applies when you close this panel"
        }
        LensDetail.choices.forEachIndexed{i,label->
            g.addView(WorkflowSetup.button(a,label,"du_detail_$i"){choose(i)}.apply{isSelected=i==before;isEnabled=!locked()})
        }
        box.addView(g);box.addView(note)
        box.addView(WorkflowSetup.title(a,"Saved separately for photos and video. Manual dials take priority. Above 40 fps the camera favours fast processing."))
        box.addView(WorkflowSetup.button(a,"Restore previous detail","du_detail_restore"){choose(before)}.apply{isEnabled=!locked()})
        WorkflowSetup.sheet(a,if(photos)"Photo detail" else "Video detail",box).setOnDismissListener{
            if(!locked()&&before!=LensDetail.value(a,page,photos))restart()
        }
    }
}
