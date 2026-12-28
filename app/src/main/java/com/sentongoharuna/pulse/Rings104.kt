package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*

internal data class Rings104(
    val width:Int=29, val glow:Int=8, val opacity:Int=46, val lamp:Int=0, val dotSize:Int=70,
    val bars:Boolean=true, val clock:Boolean=true, val headlines:Boolean=true, val details:Boolean=true,
    val automatic:Boolean=true,val follow:Boolean=true,val fixed:Int=0xff8fd9ff.toInt(),
    val colours:List<Int> = palette, val theme:Int=0, val type:Int=1,
    val emblems:Boolean=true,val circuit:Boolean=false,val explain:Boolean=true,
    val alien:Boolean=true,val strength:Int=16,val gradient:Int=0,val adapt:Boolean=false,
    val wall:Int?=null,val light:Int=100
){
    fun text(v:RemoteViews,base:Int,vararg keys:Int){
        val size=(base+shift).coerceAtLeast(10).toFloat()
        for(key in keys)v.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_SP,size)
    }
    val shift get()=when(type){1->-2;3->2;else->0}
    val stroke get()=width.coerceIn(0,100)*.04f
    val alpha get()=opacity.coerceIn(0,100)*255/100
    fun ink(status:Int)=colours.getOrNull(group(status))?:status
    fun border(status:Int)=if(follow)ink(status) else fixed

    companion object{
        private val legacy=listOf(0xff59f5ba,0xffc2a2ff,0xffffc766,0xff6bc7ff,0xffff737e,0xffc2d0db,0xffac86ff,0xffff82cd,0xff40ebff,0xffffdf52,0xfff5f9ff).map{it.toInt()}
        val palette=listOf(0xff00cf78,0xffaf70ff,0xffffa000,0xff1c9fff,0xffff4747,0xffb8c2cf,
            0xff977aff,0xffff3985,0xff00c2e8,0xffffb700,0xffffffff).map{it.toInt()}
        val names=listOf("Online","Metered","Attention","Active","Offline / alert","Unknown","Sync","Communication","Transfer","Attention","Information")
        fun group(c:Int)=when(c){
            0xffffb54a.toInt()->2
            0xff84c7ff.toInt()->3
            else->palette.indexOf(c).takeIf{it>=0}?:legacy.indexOf(c)
        }
        private fun prefs(c:Context)=c.duSharedPreferences("ring104",0)
        fun read(c:Context):Rings104{
            val p=prefs(c)
            return Rings104(p.getInt("width",29).coerceIn(0,100),p.getInt("glow",8).coerceIn(0,100),
                p.getInt("opacity",46).coerceIn(0,100),p.getInt("lamp",0).coerceIn(0,2),p.getInt("size",70).coerceIn(55,100),
                p.getBoolean("bars",true),p.getBoolean("time",true),p.getBoolean("next",true),
                p.getBoolean("details",true),p.getBoolean("auto",true),p.getBoolean("follow",true),
                p.getInt("fixed",0xff8fd9ff.toInt()),palette.mapIndexed{i,v->p.getInt("colour$i",v)},
                p.getInt("theme",0).coerceIn(0,6),p.getInt("type",1).coerceIn(1,3),
                p.getBoolean("emblems",true),p.getBoolean("circuit",false),p.getBoolean("explain",true),
                p.getBoolean("alien",true),p.getInt("strength",16).coerceIn(0,100),p.getInt("gradient",0).coerceIn(0,5),p.getBoolean("adapt",false))
        }
        fun save(c:Context,s:Rings104){
            val p=prefs(c).edit().putInt("width",s.width).putInt("glow",s.glow).putInt("opacity",s.opacity)
                .putInt("lamp",s.lamp).putInt("size",s.dotSize).putBoolean("bars",s.bars)
                .putBoolean("time",s.clock).putBoolean("next",s.headlines).putBoolean("details",s.details)
                .putBoolean("auto",s.automatic).putBoolean("follow",s.follow).putInt("fixed",s.fixed)
            p.putInt("theme",s.theme).putInt("type",s.type)
            p.putBoolean("emblems",s.emblems).putBoolean("circuit",s.circuit).putBoolean("explain",s.explain)
            p.putBoolean("alien",s.alien).putBoolean("adapt",s.adapt).putInt("strength",s.strength).putInt("gradient",s.gradient)
            s.colours.forEachIndexed{i,v->p.putInt("colour$i",v)}
            p.apply()
        }
    }
}

/** Only Apply commits. The preview uses a synthetic state and never queries a contact or feed. */
internal fun Activity.rings104(done:()->Unit):Dialog{
    val dialog=Dialog(this)
    val outer=row76(true).apply{setBackgroundColor(night76);pad76(14,10)}
    val preview=FrameLayout(this)
    val bg=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_XY}
    val legend=type76("",16,ice76,true).apply{pad76(18,0)}
    val icon=ImageView(this)
    val lamp=ImageView(this)
    preview.addView(bg,FrameLayout.LayoutParams(-1,-1))
    preview.addView(icon,FrameLayout.LayoutParams(dp76(32),dp76(32),Gravity.CENTER_VERTICAL or Gravity.START).apply{marginStart=dp76(12)})
    preview.addView(legend,FrameLayout.LayoutParams(-1,-1))
    preview.addView(lamp,FrameLayout.LayoutParams(dp76(36),dp76(36),Gravity.CENTER_VERTICAL or Gravity.END).apply{marginEnd=dp76(14)})
    outer.add76(type76("Rings & signals",21,ice76,true),-1,38)
    outer.add76(preview,-1,74)
    val controls=row76(true)
    outer.add76(ScrollView(this).apply{addView(controls)},-1,0,1f)
    var s=Rings104.read(this)
    val settings=duSharedPreferences("ring104",0)
    val manager=android.appwidget.AppWidgetManager.getInstance(this)
    val copies=manager.installedProviders.filter{it.provider.packageName==packageName}.flatMap{info->
        manager.getAppWidgetIds(info.provider).map{it to (info.loadLabel(packageManager)+" · #"+it)}
    }
    var target=0
    var shared=Alien105.motion(this,0)
    val custom=mutableMapOf<Int,Pulse105>()
    copies.forEach{(id,_)->if(settings.contains("pulse$id"))custom[id]=Alien105.motion(this,id)}
    var state=0
    fun show(){
        val source=Rings104.palette[state]
        val colour=s.ink(source)
        bg.setImageBitmap(Deck104.plate(Skin104(),s.border(source),false,Alien105.ambient(this,s)))
        icon.visibility=if(s.emblems)View.VISIBLE else View.GONE
        icon.setImageBitmap(Orbit107.emblem(listOf(Mark107.PHONE,Mark107.SAT,Mark107.STORM,Mark107.CHAT,Mark107.ALERT,Mark107.WIFI)[state%6]))
        legend.pad76(if(s.emblems)50 else 18,0)
        legend.textSize=(16+s.shift).toFloat()
        legend.text=Rings104.names[state]+"   ·   Test  ›"
        lamp.setImageBitmap(Signal104.lamp(colour,s.dotSize))
        lamp.alpha=(custom[target]?:shared).brightness/100f
        lamp.visibility=if(s.lamp==2)View.GONE else View.VISIBLE
    }
    fun label(t:String){controls.add76(type76(t,13,hint76).apply{maxLines=6;pad76(2,8)})}
    fun adjust(name:String,low:Int,value:Int,set:(Int)->Unit){
        val text=type76("$name   ·   $value%",14,ice76,true)
        controls.add76(text,-1,24)
        controls.add76(SeekBar(this).apply{
            max=100-low;progress=value-low;contentDescription=name
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(b:SeekBar){}
                override fun onStopTrackingTouch(b:SeekBar){show()}
                override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){
                    if(user){set(n+low);text.text="$name   ·   ${n+low}%";preview.removeCallbacks(render);preview.postDelayed(render,45)}
                }
                private val render=Runnable{show()}
            })
        },-1,42)
    }
    fun toggle(t:String,on:Boolean,set:(Boolean)->Unit){
        controls.add76(Switch(this).apply{
            text=t;setTextColor(ice76);textSize=14f;isChecked=on
            setOnCheckedChangeListener{_,next->set(next);show()}
        },-1,48)
    }
    fun draw(){
        controls.removeAllViews();show()
        label("Shared widget settings. Tap the sample to test each state. Set width to zero to hide the outer ring.")
        controls.add76(btn76("Surface   ·   "+Tiles106.themes[s.theme]){
            pick76("Widget surfaces",Tiles106.themes){s=s.copy(theme=it);draw()}
        },-1,48)
        controls.add76(btn76("Text   ·   "+Tiles106.fonts[s.type]){
            pick76("Widget text",Tiles106.fonts.drop(1)){s=s.copy(type=it+1);draw()}
        },-1,48)
        toggle("Alien glass",s.alien){s=s.copy(alien=it)}
        controls.add76(btn76("Hologram   ·   "+Alien105.gradients[s.gradient]){
            pick76("Glass gradient",Alien105.gradients){s=s.copy(gradient=it);draw()}
        },-1,48)
        adjust("Glass intensity",0,s.strength){s=s.copy(strength=it)}
        toggle("Follow wallpaper and time",s.adapt){s=s.copy(adapt=it)}
        label("Ambient colour uses Android’s wallpaper palette when available and softens reflections at night. Status colours stay independent.")
        controls.add76(btn76("Motion   ·   "+(copies.find{it.first==target}?.second?:"All widgets")){
            pick76("Adjust a widget",listOf("All widgets")+copies.map{it.second}){target=copies.getOrNull(it-1)?.first?:0;draw()}
        },-1,48)
        var pulse=custom[target]?:shared
        fun change(v:Pulse105){pulse=v;if(target==0)shared=v else custom[target]=v;show()}
        if(target>0)controls.add76(btn76(if(target in custom)"Restore shared motion" else "Using shared motion"){custom.remove(target);draw()},-1,48)
        controls.add76(btn76("Pattern   ·   "+Pulse105.labels[pulse.pattern]){
            pick76("Light pattern",Pulse105.labels){change(pulse.copy(pattern=it));draw()}
        },-1,48)
        controls.add76(btn76("Speed   ·   "+Pulse105.speeds[pulse.speed]){
            pick76("Animation speed",Pulse105.speeds){change(pulse.copy(speed=it));draw()}
        },-1,48)
        adjust("Signal brightness",10,pulse.brightness){change(pulse.copy(brightness=it))}
        toggle("Travelling activity light",pulse.trail){change(pulse.copy(trail=it))}
        toggle("Secondary indicators",pulse.satellites){change(pulse.copy(satellites=it))}
        label("Around the main light, top left shows internet and top right shows service status. Bottom left is activity and bottom right is a warning. Field instruments keep their own sensors. Reduced motion and power saving take priority.")
        toggle("Orbital icons",s.emblems){s=s.copy(emblems=it)}
        toggle("Circuit detail",s.circuit){s=s.copy(circuit=it)}
        toggle("Explain status",s.explain){s=s.copy(explain=it)}
        label("The symbol identifies the widget. The ring and lamp indicate status. Idle lights stay steady. Only a live operation or alert can pulse.")
        adjust("Ring width",0,s.width){s=s.copy(width=it)}
        adjust("Ring opacity",0,s.opacity){s=s.copy(opacity=it)}
        adjust("Edge glow",0,s.glow){s=s.copy(glow=it)}
        toggle("Ring follows status",s.follow){s=s.copy(follow=it)}
        fun picker(index:Int){
            val colour=if(index<0)s.fixed else s.colours[index]
            val title=if(index<0)"Fixed ring" else Rings104.names[index]
            val button=btn76("●   "+title+"    "+String.format(java.util.Locale.US,"#%06X",colour and 0xffffff)){
                val input=EditText(this).apply{setSingleLine();setText(String.format(java.util.Locale.US,"#%06X",colour and 0xffffff));selectAll()}
                val options=listOf("Mint","Violet","Amber","Blue","Coral","Grey","White","Gold","Pink","Custom RGB")
                val entries=Rings104.palette.take(6)+listOf(Color.WHITE,0xffffb700.toInt(),0xffff3985.toInt())
                fun use(rgb:Int){
                    if(index<0)s=s.copy(fixed=rgb,follow=false)
                    else{state=index;s=s.copy(colours=s.colours.mapIndexed{j,c->if(j==index)rgb else c})}
                    draw()
                }
                pick76(title,options){i->
                    if(i<entries.size)use(entries[i]) else android.app.AlertDialog.Builder(this)
                        .setTitle("Colour  #RRGGBB").setView(input).setNegativeButton("Cancel",null)
                        .setPositiveButton("Use"){_,_->
                            val v=input.text.toString().trim().removePrefix("#")
                            if(Regex("[0-9a-fA-F]{6}").matches(v))use(Color.parseColor("#$v"))
                            else Toast.makeText(this,"Use six hex digits",Toast.LENGTH_SHORT).show()
                        }.show()
                }
            }
            button.setTextColor(if(Color.luminance(colour)>.18f)colour else ice76)
            controls.add76(button,-1,46,0f,2)
        }
        picker(-1)
        controls.add76(btn76("Status colours  ›"){
            pick76("Change a signal colour",Rings104.names){i->state=i;draw()}
        },-1,46)
        picker(state)
        label("Dialler, companion and World Monitor widgets. Individual widget switches can still disable lights. Field monitors keep their own lamp controls.")
        val modes=listOf("Pulse on events only","Steady lights","Hide lights")
        controls.add76(btn76(modes[s.lamp]+"  ›"){pick76("Signal lights",modes){s=s.copy(lamp=it);draw()}},-1,48)
        adjust("Light size",55,s.dotSize){s=s.copy(dotSize=it)}
        toggle("Wi-Fi and mobile bars",s.bars){s=s.copy(bars=it)}
        toggle("Last reading time",s.clock){s=s.copy(clock=it)}
        toggle("Extra reconnect check",s.automatic){s=s.copy(automatic=it)}
        toggle("Next headline on tall widgets",s.headlines){s=s.copy(headlines=it)}
        toggle("Traffic session statistics",s.details){s=s.copy(details=it)}
    }
    preview.tap76{state=(state+1)%Rings104.names.size;draw()}
    val actions=row76()
    actions.add76(btn76("Default"){s=Rings104();state=0;target=0;shared=Pulse105();custom.clear();draw()},0,48,1f,2)
    actions.add76(btn76("Cancel"){dialog.dismiss()},0,48,1f,2)
    actions.add76(btn76("Apply"){
        val editor=settings.edit().putString("pulse",shared.serial())
        settings.all.keys.filter{it.startsWith("pulse") && it!="pulse"}.forEach{editor.remove(it)}
        custom.forEach{(id,pulse)->editor.putString("pulse$id",pulse.serial())}
        editor.apply()
        Rings104.save(this,s)
        val app=applicationContext
        Signal104.configure(app,s.automatic)
        Deck104.executor.execute{
            if(!Load104.busy()){
                Tiles106.refresh(app)
                for((id,kind) in Deck104.installed(app)){
                    if(Load104.busy())break
                    if(kind==8)android.os.Handler(android.os.Looper.getMainLooper()).post{
                        if(Deck104.kind(app,id)==8)DialWidget103().onUpdate(app,android.appwidget.AppWidgetManager.getInstance(app),intArrayOf(id))
                    } else Deck104.update(app,id)
                }
                World103.installed(app).forEach{World103.draw(app,it.first,it.second)}
                DeskWidget86.refresh(app,true)
                ModeFaces.refresh(app)
                Panel58.refresh(app)
                FieldWidgetKind.entries.forEach{FieldWidgets.refreshInstalled(app,it)}
            }
        }
        dialog.dismiss();done()
    },0,48,1f,2)
    outer.add76(actions)
    draw();dialog.setContentView(outer);dialog.show()
    dialog.window?.setLayout(minOf(resources.displayMetrics.widthPixels,dp76(460)),(resources.displayMetrics.heightPixels*.89).toInt())
    return dialog
}
