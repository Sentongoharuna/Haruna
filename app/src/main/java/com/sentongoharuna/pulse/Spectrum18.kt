@file:Suppress("DEPRECATION")
package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.app.Fragment
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputFilter
import android.text.TextWatcher
import android.text.Editable
import android.view.*
import android.widget.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.exifinterface.media.ExifInterface
import java.util.Locale
import kotlin.math.roundToInt

/** Negative opaque ARGB values cannot collide with existing palette indices. */
internal object Rgb18 {
    fun valid(n:Int)=n in -16777216..-1
    fun hex(n:Int)="#%06X".format(Locale.ROOT,n and 0xffffff)
    fun parse(s:String):Int? {
        val raw=s.trim().removePrefix("#")
        if(raw.length!=6 || !raw.all{it in "0123456789abcdefABCDEF"})return null
        return raw.toInt(16) or -16777216
    }
    fun pixel(fraction:Float,size:Int)=(fraction*size).toInt().coerceIn(0,size-1)
}

// Hosts include both plain Activity and ComponentActivity. The platform fragment
// routes the system picker result without reserving a host request code.
class ColourPhoto18:Fragment(){
    internal var result:((Uri?)->Unit)?=null
    fun choose(){
        val pick=PickVisualMedia().createIntent(requireNotNull(activity),PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        startActivityForResult(pick,18)
    }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        if(requestCode==18)finish(if(resultCode==Activity.RESULT_OK)data?.data else null)
    }
    fun finish(uri:Uri?){
        val callback=result
        result=null
        fragmentManager?.beginTransaction()?.remove(this)?.commitAllowingStateLoss()
        callback?.invoke(uri)
    }
    override fun onDestroy(){result=null;super.onDestroy()}
}

internal fun readColourPhoto18(c:Context,uri:Uri):Bitmap {
    require(uri.scheme=="content")
    fun stream()=requireNotNull(c.contentResolver.openInputStream(uri))
    val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    stream().use{BitmapFactory.decodeStream(it,null,opt)}
    opt.inSampleSize=Compose91.sample(opt.outWidth,opt.outHeight,2048)
    opt.inJustDecodeBounds=false
    opt.inPreferredConfig=Bitmap.Config.ARGB_8888
    val exif=runCatching{stream().use{ExifInterface(it)}}.getOrNull()
    val raw=requireNotNull(stream().use{BitmapFactory.decodeStream(it,null,opt)})
    val matrix=Matrix()
    if(exif?.isFlipped==true)matrix.postScale(-1f,1f)
    matrix.postRotate((exif?.rotationDegrees?:0).toFloat())
    val oriented=Bitmap.createBitmap(raw,0,0,raw.width,raw.height,matrix,true)
    if(oriented!==raw)raw.recycle()
    return oriented
}

internal class ColourField18(c:Context):View(c){
    private val scale=resources.displayMetrics.density
    private val field=RectF()
    private val path=Path()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val hsv=FloatArray(3)
    private var photo:Bitmap?=null
    private var marker:PointF?=null
    private var spectrum:Shader?=null
    private var white:Shader?=null
    var changed:(Int)->Unit={}
    val brightness get()=(hsv[2]*255).roundToInt()
    init{tag="spectrum18.field";isFocusable=true;contentDescription="Drag to choose hue and saturation"}
    fun setColour(rgb:Int){
        Color.colorToHSV(rgb,hsv)
        marker=null
        invalidate()
    }
    fun adjust(n:Int){
        hsv[2]=n/255f
        changed(Color.HSVToColor(hsv))
        invalidate()
    }
    fun show(photo:Bitmap?){
        this.photo=photo
        marker=null
        contentDescription=if(photo==null)"Drag to choose hue and saturation" else "Drag on the picture to sample a colour"
        fit()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){fit()}
    private fun fit(){
        if(width<=0 || height<=0)return
        field.set(0f,0f,width.toFloat(),height.toFloat())
        photo?.let{
            val ratio=minOf(field.width()/it.width,field.height()/it.height)
            field.inset((field.width()-ratio*it.width)/2,(field.height()-ratio*it.height)/2)
        }
        path.reset()
        val r=if(photo==null)16f*scale else 0f
        path.addRoundRect(field,r,r,Path.Direction.CW)
        spectrum=LinearGradient(0f,0f,field.width(),0f,intArrayOf(Color.RED,Color.YELLOW,Color.GREEN,
            Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED),null,Shader.TileMode.CLAMP)
        white=LinearGradient(0f,0f,0f,field.height(),0x00ffffff,Color.WHITE,Shader.TileMode.CLAMP)
        invalidate()
    }
    override fun onDraw(canvas:Canvas){
        val image=photo
        paint.style=Paint.Style.FILL
        if(image==null){
            paint.shader=spectrum
            paint.color=Color.WHITE
            canvas.drawPath(path,paint)
            paint.shader=white
            canvas.drawPath(path,paint)
            paint.shader=null
            // Keep the rainbow legible even when starting at pure black.
            paint.color=Color.argb((255-brightness).coerceAtMost(200),0,0,0)
            canvas.drawPath(path,paint)
        }else canvas.drawBitmap(image,null,field,paint)
        val x=field.left+field.width()*(if(image==null)hsv[0]/360f else marker?.x?:return)
        val y=field.top+field.height()*(if(image==null)1f-hsv[1] else marker?.y?:return)
        paint.style=Paint.Style.STROKE
        paint.strokeWidth=4*scale;paint.color=0x99000000.toInt()
        canvas.drawCircle(x,y,10*scale,paint)
        paint.strokeWidth=2*scale;paint.color=Color.WHITE
        canvas.drawCircle(x,y,10*scale,paint)
    }
    override fun performClick():Boolean {super.performClick();return true}
    override fun onTouchEvent(event:MotionEvent):Boolean{
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN->{
                if(!field.contains(event.x,event.y))return false
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP->{parent?.requestDisallowInterceptTouchEvent(false);performClick()}
            MotionEvent.ACTION_CANCEL->{parent?.requestDisallowInterceptTouchEvent(false);return true}
            MotionEvent.ACTION_MOVE->Unit
            else->return true
        }
        val u=((event.x-field.left)/field.width()).coerceIn(0f,1f)
        val v=((event.y-field.top)/field.height()).coerceIn(0f,1f)
        val image=photo
        if(image!=null){
            val rgb=image.getPixel(Rgb18.pixel(u,image.width),Rgb18.pixel(v,image.height))
            if(Color.alpha(rgb)==0)return true
            marker=PointF(u,v)
            Color.colorToHSV(rgb,hsv)
            changed(rgb or Color.BLACK)
        }else{
            hsv[0]=360f*u;hsv[1]=1f-v
            if(hsv[2]==0f)hsv[2]=1f
            changed(Color.HSVToColor(hsv))
        }
        invalidate()
        return true
    }
}

internal object Spectrum18 {
    private var current=java.lang.ref.WeakReference<Dialog>(null)
    val editor get()=current.get()
    fun open(a:Activity,title:String,initial:Int,fromPhoto:Boolean=false,commit:(Int)->Unit){
        if(a.isFinishing || a.isDestroyed || editor?.isShowing==true)return
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val d=a.resources.displayMetrics.density
        fun px(n:Int)=(n*d+.5f).toInt()
        val cyan=0xffa7e8ff.toInt()
        val ink=0xff0c1b29.toInt()
        fun pill(colour:Int,radius:Int=24)=GradientDrawable().apply{
            setColor(colour);cornerRadius=px(radius).toFloat()
            setStroke(px(1),0x5179aaca)
        }
        val body=LinearLayout(a).apply{
            orientation=LinearLayout.VERTICAL
            setPadding(px(15),px(16),px(15),px(12))
        }
        fun row()=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL;body.addView(this,-1,-2)}
        fun text(value:String,size:Float=14f)=TextView(a).apply{
            text=value;textSize=size;setTextColor(Color.WHITE);gravity=Gravity.CENTER_VERTICAL
            setPadding(px(4),px(4),px(4),px(4))
        }
        fun LinearLayout.action(id:String,value:String,fn:()->Unit)=text(value,15f).apply{
            tag="spectrum18."+id;minHeight=px(48);gravity=Gravity.CENTER
            isFocusable=true;setOnClickListener{fn()}
            background=pill(0xff203548.toInt())
            addView(this,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(px(3),px(5),px(3),px(5))})
        }
        var selected=initial
        var syncing=false
        var photo:Bitmap?=null
        var showingPhoto=false
        var request:ColourPhoto18?=null
        var generation=0
        val head=row()
        head.addView(text(title,20f),LinearLayout.LayoutParams(0,-2,1f))
        val sample=View(a)
        head.addView(sample,px(74),px(40))
        val help=text("")
        help.setTextColor(0xffbdd2e4.toInt())
        body.addView(help)
        val field=ColourField18(a)
        field.setColour(initial)
        val bounds=a.window.decorView
        body.addView(field,-1,(bounds.height*.38f).toInt().coerceIn(px(180),px(360)))
        val tools=row()
        val valueRow=row()
        val bright=text("Brightness")
        valueRow.addView(bright,LinearLayout.LayoutParams(0,-2,1f))
        val code=EditText(a).apply{
            tag="spectrum18.hex";contentDescription="Six digit hex colour"
            setSingleLine();textSize=16f;typeface=Typeface.MONOSPACE
            setTextColor(Color.WHITE);setHintTextColor(cyan);gravity=Gravity.CENTER
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            filters=arrayOf(InputFilter.LengthFilter(7))
            background=pill(0xff112434.toInt(),12);setSelectAllOnFocus(true)
        }
        valueRow.addView(code,px(128),px(48))
        val level=SeekBar(a).apply{
            max=255;tag="spectrum18.brightness";contentDescription="Brightness"
            layoutDirection=View.LAYOUT_DIRECTION_LTR
        }
        body.addView(level,-1,px(48))
        val actions=row()
        actions.action("cancel","Cancel"){dialog.dismiss()}
        val apply=actions.action("apply","Use colour"){
            Rgb18.parse(code.text.toString())?.let{commit(it);dialog.dismiss()}
        }.apply{background=pill(cyan);setTextColor(ink)}
        fun update(rgb:Int,typing:Boolean=false){
            syncing=true
            selected=rgb
            sample.background=pill(rgb,14)
            sample.contentDescription="Selected "+Rgb18.hex(rgb)
            if(!typing)code.setText(Rgb18.hex(rgb))
            level.progress=field.brightness
            val tint=android.content.res.ColorStateList.valueOf(if(field.brightness<110)cyan else rgb)
            level.progressTintList=tint;level.thumbTintList=tint
            bright.text="Brightness   "+(field.brightness*100/255)+"%"
            apply.isEnabled=true;apply.alpha=1f
            syncing=false
        }
        field.changed={update(it)}
        code.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,k:Int){}
            override fun onTextChanged(s:CharSequence?,i:Int,n:Int,k:Int){}
            override fun afterTextChanged(s:Editable?){
                if(syncing)return
                val rgb=Rgb18.parse(s.toString())
                apply.isEnabled=rgb!=null;apply.alpha=if(rgb==null).45f else 1f
                if(rgb!=null){field.setColour(rgb);update(rgb,true)}
            }
        })
        level.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(b:SeekBar){}
            override fun onStopTrackingTouch(b:SeekBar){}
            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){if(!syncing)field.adjust(n)}
        })
        fun mode(image:Boolean){
            showingPhoto=image
            field.show(if(image)photo else null)
            help.text=if(image)"Touch or drag on the picture to sample a colour." else "Drag for hue and saturation, or enter a hex code."
            update(selected)
        }
        fun load(uri:Uri){
            val ticket=++generation
            help.text="Opening picture…"
            val app=a.applicationContext
            kotlin.concurrent.thread(name="DU colour sample"){
                val bitmap=runCatching{readColourPhoto18(app,uri)}.getOrNull()
                a.runOnUiThread{
                    if(ticket!=generation || !dialog.isShowing || a.isDestroyed || a.isFinishing){
                        bitmap?.recycle()
                    }else if(bitmap==null){
                        help.text="Couldn’t read this picture. Choose another image."
                    }else{
                        photo=bitmap
                        mode(true)
                    }
                }
            }
        }
        fun pick(){
            if(request!=null || !dialog.isShowing || a.isFinishing || a.isDestroyed)return
            val fragment=ColourPhoto18()
            request=fragment
            fragment.result={uri->request=null;if(uri!=null && dialog.isShowing)load(uri)}
            try{
                a.fragmentManager.beginTransaction().add(fragment,"du.photo18").commitNow()
                fragment.choose()
            }catch(e:RuntimeException){
                fragment.finish(null)
                help.text="Picture picker unavailable. Try the spectrum."
            }
        }
        tools.action("spectrum","Spectrum"){generation++;mode(false)}
        tools.action("photo","Picture"){if(photo!=null && !showingPhoto)mode(true) else pick()}
        dialog.setContentView(ScrollView(a).apply{
            background=pill(0xfc0a1724.toInt(),26);addView(body)
        })
        val win=requireNotNull(dialog.window)
        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        win.setDimAmount(.66f)
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        current=java.lang.ref.WeakReference(dialog)
        dialog.setOnDismissListener{
            generation++
            request?.result=null
            if(editor===dialog)current.clear()
            field.show(null)
            photo=null
        }
        mode(false)
        dialog.show()
        win.setLayout(minOf(px(790),(bounds.width*.96f).roundToInt()),-2)
        if(fromPhoto)body.post{pick()}
    }
}
