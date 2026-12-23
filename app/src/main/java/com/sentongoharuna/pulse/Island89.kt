package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import kotlin.math.*

/** Shared surfaces use drawable state, so the real control retains its focus and touch handlers. */
internal object Island89{
    fun prefs(c:Context)=c.duSharedPreferences("du.workflow83",0)
    fun on(c:Context)=prefs(c).getBoolean("island89",true)
    fun motion(c:Context)=SignalLights.motion(c)&&prefs(c).getBoolean("motion89",true)&&(Build.VERSION.SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled())&&
        prefs(c).getInt((if(c.resources.configuration.screenWidthDp>=600)"open." else "cover.")+"rhythm",0)!=2
    fun skin(c:Context,fill:Int=night76,line:Int=line76,accent:Int=mint76,active:Boolean=false,primary:Boolean=false):Drawable{
        if(Glass93.on(c)&&ColorUtils.calculateLuminance(fill)<.45)return Glass93.action(c,active,primary)
        val light=ColorUtils.calculateLuminance(fill)>.46
        val surface=if(light)fill else ColorUtils.blendARGB(fill,0xff06121f.toInt(),.54f)
        val edge=ColorUtils.blendARGB(line,accent,if(primary).7f else .16f)
        val unit=c.resources.displayMetrics.density
        fun frame(f:Int,b:Int,strong:Boolean=false)=GradientDrawable().apply{
            cornerRadius=unit*25f
            setColor(f)
            setStroke(max(1,((if(strong)1.25f else .72f)*unit).roundToInt()),b)
        }
        val selected=ColorUtils.blendARGB(surface,accent,if(light).11f else .17f)
        val pressed=frame(ColorUtils.blendARGB(surface,accent,.24f),accent,true)
        val states=StateListDrawable().apply{
            addState(intArrayOf(-android.R.attr.state_enabled),frame(surface,ColorUtils.setAlphaComponent(edge,80)))
            addState(intArrayOf(android.R.attr.state_pressed),pressed)
            for(k in intArrayOf(android.R.attr.state_selected,android.R.attr.state_focused,android.R.attr.state_checked,android.R.attr.state_activated))
                addState(intArrayOf(k),frame(selected,accent,true))
            addState(intArrayOf(),if(active)frame(selected,accent,true)else frame(surface,edge))
        }
        return RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent,42)),states,frame(Color.WHITE,Color.WHITE))
    }
    fun header(c:Context):GradientDrawable=if(Glass93.on(c))Glass93.panel(c,32)else GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(0xff102e3e.toInt(),0xff070e1b.toInt(),0xff122333.toInt())).apply{
        cornerRadius=c.dp76(36).toFloat();setStroke(maxOf(1,c.dp76(1)),0xff345569.toInt())
    }
    fun options(a:Activity)=GlassStudio93.open(a)
    fun legacyOptions(a:Activity){
        val p=prefs(a)
        val labels=arrayOf("Island controls throughout DU","Animate Coach and indicators","Show live camera advice","Monitor other available networks","Show widget signal")
        val keys=listOf("island89","motion89","advice89","prepare89","widget89")
        val state=BooleanArray(keys.size){p.getBoolean(keys[it],true)}
        fun apply(reset:Boolean){
            val e=p.edit()
            keys.forEachIndexed{i,key->if(reset)e.remove(key)else e.putBoolean(key,state[i])}
            e.apply()
            DeskWidget86.refresh(a,true)
            Toast.makeText(a,"Saved  ·  Reopen a panel to see its new style",Toast.LENGTH_LONG).show()
        }
        AlertDialog.Builder(a).setTitle("Dynamic Island  /  App appearance")
            .setMultiChoiceItems(labels,state){_,i,b->state[i]=b}
            .setPositiveButton("Apply"){_,_->apply(false)}.setNeutralButton("Reset"){_,_->apply(true)}
            .setNegativeButton("Back",null).show()
    }
    var current=java.lang.ref.WeakReference<Dialog>(null)
    fun open(a:Activity,screen:String){
        if(a.isFinishing||a.isDestroyed)return
        if(Glass93.on(a)){GlassIsland93.open(a,screen);return}
        val d=Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box=a.row76(true).apply{background=a.shape76(night76,line76,27);pad76(14,12)}
        val banner=a.row76().apply{background=header(a);pad76(12,3)}
        banner.add76(GuideArt87(a,"network"),51,52)
        val status=a.type76("",14,ice76,true).apply{maxLines=3}
        banner.add76(status,0,58,1f,3)
        banner.add76(a.btn76("×"){d.dismiss()}.apply{contentDescription="Close Island"},44,44)
        box.add76(banner)
        val caption=a.type76("DU    /    "+screen.uppercase().take(32),12,sky76,true)
        box.add76(caption,h=36)
        fun row(first:String,second:String,f:()->Unit,g:()->Unit){
            val r=a.row76()
            r.add76(a.btn76(first){d.dismiss();f()},0,50,1f,3)
            r.add76(a.btn76(second){d.dismiss();g()},0,50,1f,3)
            box.add76(r)
        }
        fun jump(k:String){a.startActivity(DeskWidget86.launch(a,k))}
        row("Live Coach","Call check",{Coach87.open(a,screen)},{Check88.open(a)})
        row("Messages","Meetings",{jump("home")},{jump("meetings")})
        row("Transfers","DU log",{jump("files")},{jump("log")})
        row("Move account","Island style",{jump("move")},{options(a)})
        box.add76(a.btn76("Connection lab"){d.dismiss();jump("network")},h=49,m=3)
        val update=object:Runnable{
            override fun run(){
                if(!d.isShowing)return
                val battery=a.getSystemService(android.os.BatteryManager::class.java)?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
                val storage=android.text.format.Formatter.formatFileSize(a,a.filesDir.usableSpace)
                status.text=Pulse87.route(a)+"   ·   "+(battery?.takeIf{it in 0..100}?.let{"$it%"}?:"Battery —")+"\n"+storage+" free    ·    "+(if(a.resources.configuration.screenWidthDp>=600)"Open" else "Cover")
                box.postDelayed(this,3000)
            }
        }
        d.setContentView(ScrollView(a).apply{addView(box)})
        d.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);addFlags(WindowManager.LayoutParams.FLAG_SECURE)}
        d.setOnDismissListener{box.removeCallbacks(update)}
        d.show();current=java.lang.ref.WeakReference(d);d.window?.setLayout(minOf(a.dp76(520),(a.resources.displayMetrics.widthPixels*.96f).toInt()),-2)
        update.run()
    }
}
