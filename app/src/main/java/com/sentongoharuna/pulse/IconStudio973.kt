package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlin.math.*
import com.sentongoharuna.pulse.IconLook973.Companion.STYLE
import com.sentongoharuna.pulse.IconLook973.Companion.FIRST
import com.sentongoharuna.pulse.IconLook973.Companion.SECOND
import com.sentongoharuna.pulse.IconLook973.Companion.SYNC
import com.sentongoharuna.pulse.IconLook973.Companion.MIX
import com.sentongoharuna.pulse.IconLook973.Companion.ALPHA
import com.sentongoharuna.pulse.IconLook973.Companion.SIZE
import com.sentongoharuna.pulse.IconLook973.Companion.GLOW
import com.sentongoharuna.pulse.IconLook973.Companion.LIGHT
import com.sentongoharuna.pulse.IconLook973.Companion.WIDTH
import com.sentongoharuna.pulse.IconLook973.Companion.SOFT
import com.sentongoharuna.pulse.IconLook973.Companion.POWER
import com.sentongoharuna.pulse.IconLook973.Companion.SPEED
import com.sentongoharuna.pulse.IconLook973.Companion.PULSE
import com.sentongoharuna.pulse.IconLook973.Companion.MOTION
import com.sentongoharuna.pulse.IconLook973.Companion.TOUCH

internal class IconStudio973(private val dock:IconDock973) {
    companion object {
        var open=java.lang.ref.WeakReference<AlertDialog>(null)
        var recovery=java.lang.ref.WeakReference<AlertDialog>(null)
    }
    private val a=dock.a
    private val prefs=IconDock973.prefs(a)
    private var work=IconLook973.decode(dock.look.encode())
    private var index=(0..6).firstOrNull{dock.strip.getChildAt(it)?.isSelected==true}?:0
    private var page=0
    private var target=FIRST
    private val row get()=work.slots[index]
    private val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val scroll=ScrollView(a).apply{addView(body)}
    private val icons=LinearLayout(a)
    private val tabs=LinearLayout(a)
    private val accent=0xff8debd8.toInt()
    private val dialog=AlertDialog.Builder(a).create()
    private val files=(a as? ComponentActivity)?.activityResultRegistry?.register("du.dock973",ActivityResultContracts.StartActivityForResult()){result->
        val uri=result.data?.data
        if(uri!=null && result.resultCode==android.app.Activity.RESULT_OK)read(uri)
    }
    private var mode=0
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density+.5f).toInt()
    private fun msg(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    private fun panel(selected:Boolean=false)=GradientDrawable().apply{
        cornerRadius=dp(15).toFloat()
        setColor(if(selected)0xff15383b.toInt() else 0x242f4359)
        setStroke(dp(1),if(selected)accent else 0x60486274)
    }
    private fun text(s:String,size:Float=14f,color:Int=Color.WHITE)=TextView(a).apply{
        text=s;textSize=size;setTextColor(color);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(6),dp(5),dp(6),dp(5))
    }
    private fun line()=LinearLayout(a).also{body.addView(it)}
    private fun key(box:LinearLayout,s:String,id:String="",on:Boolean=false,click:()->Unit){
        box.addView(text(s,13f,if(on)accent else Color.WHITE).apply{
            gravity=Gravity.CENTER;tag="dock973_$id";isFocusable=true;isSelected=on;background=panel(on)
            minimumHeight=dp(46);setOnClickListener{click()}
        },LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
    }
    private fun choose(title:String,items:List<String>,fn:(Int)->Unit){
        AlertDialog.Builder(a).setTitle(title).setItems(items.toTypedArray()){_,i->fn(i)}.setNegativeButton("Cancel",null).show()
    }
    private fun redraw(){for(i in 0..6)icons.getChildAt(i)?.invalidate()}
    private fun slider(name:String,key:Int,min:Int=0,max:Int=100){
        val title=text("",13f);body.addView(title)
        fun label(){title.text="$name     ${row[key]}%"}
        label()
        body.addView(SeekBar(a).apply{
            tag="dock973_slider$key";contentDescription=name;this.max=max-min;progress=row[key]-min
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){if(user){row[key]=min+n;label();redraw()}}
                override fun onStartTrackingTouch(s:SeekBar){}
                override fun onStopTrackingTouch(s:SeekBar){}
            })
        },-1,dp(36))
    }
    fun show(){
        val root=LinearLayout(a).apply{
            orientation=LinearLayout.VERTICAL
            setPadding(dp(12),dp(12),dp(12),dp(10))
            setBackgroundColor(0xff0b131e.toInt())
        }
        val top=LinearLayout(a)
        top.addView(View(a).apply{tag="dock973_coach_space"},dp(52),dp(52))
        top.addView(text("Dock studio",19f),LinearLayout.LayoutParams(0,-1,1.2f))
        key(top,"Arrange","arrange99"){dock.strip.arrange99.menu()}
        key(top,"Recovery","health"){health()}
        root.addView(top)
        root.addView(icons,-1,dp(65));root.addView(tabs)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val footer=LinearLayout(a)
        key(footer,"Cancel","cancel"){dialog.dismiss()}
        key(footer,"Field desk","field"){dialog.dismiss();FieldDesk9732(dock).show()}
        key(footer,"Apply icons","apply",true){
            prefs.edit().putString("current",work.encode()).apply()
            dock.look=work;dock.redraw();dialog.dismiss()
        }
        root.addView(footer)
        dialog.setView(root,0,0,0,0)
        dialog.setOnDismissListener{files?.unregister();open.clear()}
        dialog.show()
        open=java.lang.ref.WeakReference(dialog)
        val metrics=a.resources.displayMetrics
        dialog.window?.apply{
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            root.background=GradientDrawable().apply{
                cornerRadius=dp(23).toFloat()
                setStroke(dp(1),0xff42596f.toInt())
                setColor(0xff0b131e.toInt())
            }
            setLayout(min(dp(534),(metrics.widthPixels*.96).toInt()),min(dp(745),(metrics.heightPixels*.90).toInt()))
        }
        draw()
    }
    private fun draw(){
        icons.removeAllViews();tabs.removeAllViews();body.removeAllViews()
        for(i in 0..6){
            val name=IconLook973.names[i]
            val v=object:View(a){
                private val glyph=Glyph973(this,i)
                private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER}
                override fun onDraw(c:Canvas){
                    val scale=min(width/36f,height/57f)
                    c.save();c.translate(width*.5f,height*.38f);c.scale(scale,scale);c.translate(-12f,-12f)
                    if(work.slots[i][STYLE]==4){
                        val original=dock.strip.getChildAt(i)
                        c.translate(12f,12f);val f=32f/original.height.coerceAtLeast(1)
                        c.scale(f,f);c.translate(-original.width*.5f,-original.height*.405f)
                        (original as? DevelopUgandaCameraModeGlyphView)?.classic973(c)
                    }else glyph.draw(c,work.slots[i],dock,i==index)
                    c.restore()
                    pen.color=if(i==index)accent else 0xffc0cdda.toInt()
                    pen.textSize=min(dp(11).toFloat(),width*1.65f/name.length)
                    c.drawText(name,width*.5f,height*.89f,pen)
                }
            }
            v.contentDescription=name;v.isFocusable=true;v.tag="dock973_icon$i";v.isSelected=i==index
            if(i==index)v.background=panel(true)
            v.setOnClickListener{index=i;draw()}
            icons.addView(v,LinearLayout.LayoutParams(0,-1,1f))
        }
        listOf("Style","Colour","Motion","Profiles").forEachIndexed{i,label->
            key(tabs,label,"page$i",page==i){page=i;scroll.scrollTo(0,0);draw()}
        }
        when(page){
            0->{
                body.addView(text("${IconLook973.names[index]}   /   Appearance",15f,accent))
                val options=line()
                key(options,IconLook973.styles[row[STYLE]],"style"){choose("Icon style",IconLook973.styles){row[STYLE]=it;draw()}}
                key(options,"Reset icon","reset"){work.slots[index]=IconLook973().slots[index];draw()}
                if(row[STYLE]==4)body.addView(text("Classic DU uses your original icon size, ink and labels."))
                else {
                    key(line(),if(row[SYNC]==1)"Following Dynamic Island" else "Custom primary colour","sync",row[SYNC]==1){row[SYNC]=1-row[SYNC];draw()}
                    slider("Icon opacity",ALPHA,1);slider("Icon size",SIZE,65,125)
                    body.addView(text("Touch areas and camera brightness stay unchanged.",13f,0xffb0c7d5.toInt()))
                }
                key(line(),"Copy style to all seven","copy"){val src=row.clone();for(i in 0..6)work.slots[i]=src.clone();draw()}
            }
            1->colour()
            2->{
                val motion=line()
                key(motion,if(row[MOTION]==0)"Still" else "Motion on","motion",row[MOTION]>0){row[MOTION]=if(row[MOTION]==0)55 else 0;draw()}
                key(motion,listOf("Vibration off","Light touch","Firm touch")[row[TOUCH]],"touch"){row[TOUCH]=(row[TOUCH]+1)%3;draw()}
                slider("Animation speed",SPEED,25,200);slider("Pulse rate",PULSE,25,200);slider("Motion amount",MOTION)
                slider("Glow intensity",POWER);slider("Glow brightness",LIGHT);slider("Glow width",WIDTH);slider("Glow softness",SOFT)
            }
            3->profiles()
        }
    }
    private fun colour(){
        val pick=line()
        listOf(FIRST,SECOND,GLOW).forEachIndexed{i,k->key(pick,listOf("Primary","Second","Glow")[i],"tone$i",target==k){target=k;draw()}}
        val sample=text("",14f,accent)
        val hsv=FloatArray(3)
        Color.colorToHSV(row[target] or Color.BLACK,hsv)
        fun change(update:Boolean=true){
            if(update){
                row[target]=Color.HSVToColor(hsv) and 0xffffff
                if(target==FIRST)row[SYNC]=0
            }
            sample.text="#%06X   ·   %s".format(java.util.Locale.ROOT,row[target],if(target==FIRST && row[SYNC]==1)"Stored primary" else "Custom colour")
            sample.setTextColor(if(hsv[2]<.62f || (hsv[0] in 210f..278f && hsv[1]>.53))Color.WHITE else Color.BLACK)
            sample.setBackgroundColor(row[target] or Color.BLACK);redraw()
        }
        change(false)
        val wheel=object:View(a){
            val pen=Paint(Paint.ANTI_ALIAS_FLAG)
            var radius=0f
            override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){
                radius=min(w,h)*.45f
                if(radius<=0)return
                pen.shader=ComposeShader(SweepGradient(w*.5f,h*.5f,IntArray(7){Color.HSVToColor(floatArrayOf(it*60f,1f,1f))},null),
                    RadialGradient(w*.5f,h*.5f,radius,Color.WHITE,0x00ffffff,Shader.TileMode.CLAMP),PorterDuff.Mode.SRC_OVER)
            }
            private val mark=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE}
            override fun onDraw(c:Canvas){
                val x=width*.5f;val y=height*.5f
                c.drawCircle(x,y,radius,pen)
                val angle=Math.toRadians(hsv[0].toDouble())
                for(j in 0..1){
                    mark.color=if(j==0)Color.BLACK else Color.WHITE;mark.strokeWidth=dp(if(j==0)4 else 2).toFloat()
                    c.drawCircle(x+radius*hsv[1]*cos(angle).toFloat(),y+radius*hsv[1]*sin(angle).toFloat(),dp(7).toFloat(),mark)
                }
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                if(radius<=0)return false
                parent.requestDisallowInterceptTouchEvent(e.action!=MotionEvent.ACTION_UP && e.action!=MotionEvent.ACTION_CANCEL)
                val x=e.x-width*.5f;val y=e.y-height*.5f
                hsv[0]=(atan2(y,x)*180f/PI.toFloat()+360f)%360f;hsv[1]=(hypot(x,y)/radius).coerceAtMost(1f)
                change();invalidate();return true
            }
        }
        wheel.contentDescription="Hue and saturation"
        body.addView(wheel,-1,dp(206))
        val options=line()
        options.addView(sample,LinearLayout.LayoutParams(0,-1,1.3f))
        key(options,"From photo","photo"){pickFile(1)}
        body.addView(text("Brightness",12f))
        body.addView(SeekBar(a).apply{
            max=100;progress=(hsv[2]*100).roundToInt()
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){if(user){hsv[2]=n/100f;change()}}
                override fun onStartTrackingTouch(s:SeekBar){}
                override fun onStopTrackingTouch(s:SeekBar){}
            })
        },-1,dp(35))
        key(line(),"Gradient  ·  "+IconLook973.blends[row[MIX]],"gradient"){choose("Gradient",IconLook973.blends){row[MIX]=it;draw()}}
    }
    private fun profiles(){
        val store=line()
        key(store,"Save as","save"){name(work.encode())}
        key(store,"Import","import"){pickFile(2)}
        key(store,"Export","export"){pickFile(3)}
        body.addView(text("My profiles",15f,accent))
        val keys=prefs.all.keys.filter{it.startsWith("look.")}.sorted()
        if(keys.isEmpty())body.addView(text("Save your seven icons together to reuse this look.",13f))
        for(k in keys){
            val label=k.removePrefix("look.")
            val raw=prefs.getString(k,null)?:continue
            key(line(),label){choose(label,listOf("Preview","Duplicate","Rename","Delete")){
                when(it){
                    0->{work=IconLook973.decode(raw);draw()}
                    1->name(raw)
                    2->name(raw,k)
                    3->AlertDialog.Builder(a).setMessage("Delete $label?").setPositiveButton("Delete"){_,_->prefs.edit().remove(k).apply();draw()}.setNegativeButton("Cancel",null).show()
                }
            }}
        }
        body.addView(text("DU presets",15f,accent))
        for(i in 0..9 step 2){
            val box=line()
            for(j in i..i+1)key(box,IconLook973.presets[j],"preset$j"){work=IconLook973.preset(j);redraw()}
        }
    }
    private fun name(data:String,old:String?=null){
        val input=EditText(a).apply{hint="Profile name";setText(old?.removePrefix("look.").orEmpty())}
        AlertDialog.Builder(a).setView(input).setTitle(if(old==null)"Save a copy" else "Rename")
            .setPositiveButton("Save"){_,_->
                val label=input.text.toString().trim()
                val k="look.$label"
                if(label.length !in 1..36 || prefs.contains(k))msg("Use a new name of 1 to 36 characters")
                else{
                    val e=prefs.edit().putString(k,data)
                    if(old!=null)e.remove(old)
                    e.apply();draw()
                }
            }.setNegativeButton("Cancel",null).show()
    }
    private fun pickFile(n:Int){
        if(files==null){msg("Open Dock studio from Main for file tools");return}
        mode=n
        runCatching{files?.launch(Intent(if(n==3)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).apply{
            addCategory(Intent.CATEGORY_OPENABLE);type=if(n==1)"image/*" else if(n==2)"*/*" else "text/plain"
            if(n==3)putExtra(Intent.EXTRA_TITLE,"DU-icons.txt")
        })}.onFailure{msg("Document picker unavailable")}
    }
    private fun read(uri:android.net.Uri){
        if(uri.scheme!="content")return msg("Choose a document from Files")
        val action=mode;val data=work.encode();val cr=a.contentResolver
        Thread{
            val result=runCatching{
                when(action){
                    1->{
                        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                        cr.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,options)}
                        require(options.outWidth in 1..50000 && options.outHeight in 1..50000)
                        options.inJustDecodeBounds=false
                        while(max(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1)>900)options.inSampleSize=options.inSampleSize.coerceAtLeast(1)*2
                        requireNotNull(cr.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,options)})
                    }
                    2->{
                        val b=ByteArray(1501)
                        var pos=0
                        requireNotNull(cr.openInputStream(uri)).use{file->
                            while(pos<b.size){val n=file.read(b,pos,b.size-pos);if(n<=0)break;pos+=n}
                        }
                        IconLook973.decode(String(b,0,pos,Charsets.UTF_8))
                    }
                    else->requireNotNull(cr.openOutputStream(uri,"wt")).use{it.write(data.toByteArray())}
                }
            }
            a.runOnUiThread{
                if(dialog.isShowing && !a.isDestroyed && !a.isFinishing)when(val obj=result.getOrNull()){
                    is Bitmap->sample(obj)
                    is IconLook973->{work=obj;draw();msg("Preview loaded · Apply icons to keep")}
                    null->msg("Could not read or write this file")
                    else->msg("Profile exported")
                }
            }
        }.start()
    }
    private fun sample(b:Bitmap){
        val image=ImageView(a).apply{setImageBitmap(b);adjustViewBounds=true;scaleType=ImageView.ScaleType.FIT_CENTER}
        val picker=AlertDialog.Builder(a).setTitle("Touch a colour").setView(image).setNegativeButton("Cancel",null).show()
        image.setOnTouchListener{_,e->
            if(e.action==MotionEvent.ACTION_UP){
                val xy=floatArrayOf(e.x,e.y);val inverse=Matrix()
                if(image.imageMatrix.invert(inverse)){
                    inverse.mapPoints(xy)
                    val x=(xy[0]*b.width/image.drawable.intrinsicWidth).toInt();val y=(xy[1]*b.height/image.drawable.intrinsicHeight).toInt()
                    if(x in 0 until b.width && y in 0 until b.height){
                        row[target]=b.getPixel(x,y) and 0xffffff
                        if(target==FIRST)row[SYNC]=0
                        picker.dismiss();draw()
                    }
                }
            };true
        }
    }
    private fun health(){
        val camera=a as? DevelopUgandaCameraActivity
        val message=camera?.report973()?:Performance973.permissions(a)+"\nOpen Main for capture timings and camera recovery."
        val builder=AlertDialog.Builder(a).setTitle("Camera recovery").setMessage(message)
            .setNegativeButton("Close",null).setNeutralButton("Permissions"){_,_->
                a.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.packageName)))
            }
        if(camera!=null){
            val mode=camera.performance973
            builder.setView(CheckBox(a).apply{
                text="Light preview analysis · recording format unchanged"
                setTextColor(Color.WHITE)
                setBackgroundColor(0xff1a3044.toInt())
                buttonTintList=android.content.res.ColorStateList.valueOf(accent)
                setPadding(dp(6),dp(10),dp(12),dp(10))
                isChecked=mode.light
                setOnCheckedChangeListener{_,on->mode.light=on;prefs.edit().putBoolean("light",on).apply()}
            })
        }
        if(camera!=null)builder.setPositiveButton("Retry preview"){_,_->dialog.dismiss();camera.retry973()}
        recovery=java.lang.ref.WeakReference(builder.show())
    }
}
