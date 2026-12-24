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
    opt.inSampleSize=Compose91.sample(opt.outWidth,opt.outHeight,1536)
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
    var marker:PointF?=null
        private set
    var pan=false
    var radius=0
    var zoom=1f
        private set
    private var offsetX=0f
    private var offsetY=0f
    private var touchX=0f
    private var touchY=0f
    fun zoomTo(n:Float){
        val x=(width*.5f-field.left)/field.width().coerceAtLeast(1f)
        val y=(height*.5f-field.top)/field.height().coerceAtLeast(1f)
        zoom=n.coerceIn(1f,12f)
        offsetX=0f;offsetY=0f;fit()
        offsetX=(.5f-(marker?.x?:x))*field.width()
        offsetY=(.5f-(marker?.y?:y))*field.height()
        fit()
    }
    fun exact(n:Int){Color.colorToHSV(n,hsv);changed(n);invalidate()}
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
        pan=false;zoom=1f;offsetX=0f;offsetY=0f
        marker=null
        contentDescription=if(photo==null)"Drag to choose hue and saturation" else "Drag on the picture to sample a colour"
        fit()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){fit()}
    private fun fit(){
        if(width<=0 || height<=0)return
        field.set(0f,0f,width.toFloat(),height.toFloat())
        photo?.let{
            val ratio=zoom*minOf(field.width()/it.width,field.height()/it.height)
            field.inset((field.width()-ratio*it.width)/2,(field.height()-ratio*it.height)/2)
        }
        val dx=maxOf(0f,(field.width()-width)/2f)
        val dy=maxOf(0f,(field.height()-height)/2f)
        offsetX=offsetX.coerceIn(-dx,dx);offsetY=offsetY.coerceIn(-dy,dy)
        field.offset(offsetX,offsetY)
        if(photo!=null){invalidate();return}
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
        if(image!=null && !pan){
            val point=marker?:return
            val u=Rgb18.pixel(point.x,image.width);val v=Rgb18.pixel(point.y,image.height)
            val size=minOf(92*scale,width*.31f,height*.48f)
            val left=if(x<width/2)width-size-5*scale else 5*scale
            val to=RectF(left,4*scale,left+size,4*scale+size)
            val src=Rect(maxOf(0,u-6),maxOf(0,v-6),minOf(image.width,u+7),minOf(image.height,v+7))
            paint.isFilterBitmap=false
            canvas.drawBitmap(image,src,to,paint)
            paint.isFilterBitmap=true;paint.style=Paint.Style.STROKE;paint.strokeWidth=scale*2;paint.color=Color.WHITE
            canvas.drawRect(to,paint)
            val dx=size/src.width();val dy=size/src.height()
            val cx=left+(u-src.left)*dx;val cy=to.top+(v-src.top)*dy
            canvas.drawRect(cx,cy,cx+dx,cy+dy,paint)
        }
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
                touchX=event.x;touchY=event.y
                if(!field.contains(event.x,event.y))return false
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP->{parent?.requestDisallowInterceptTouchEvent(false);performClick()}
            MotionEvent.ACTION_CANCEL->{parent?.requestDisallowInterceptTouchEvent(false);return true}
            MotionEvent.ACTION_MOVE->Unit
            else->return true
        }
        if(pan && photo!=null){
            offsetX+=event.x-touchX;offsetY+=event.y-touchY
            touchX=event.x;touchY=event.y;fit()
            return true
        }
        val u=((event.x-field.left)/field.width()).coerceIn(0f,1f)
        val v=((event.y-field.top)/field.height()).coerceIn(0f,1f)
        val image=photo
        if(image!=null){
            val rgb=sample20(image,Rgb18.pixel(u,image.width),Rgb18.pixel(v,image.height),radius)?:return true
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
        var source:Uri?=null
        var requestId=0
        var palette=listOf<Int>()
        val head=row()
        head.addView(text(title,20f),LinearLayout.LayoutParams(0,-2,1f))
        val sample=View(a)
        head.addView(View(a).apply{background=pill(initial,14);contentDescription="Original "+Rgb18.hex(initial)},px(44),px(40))
        head.addView(sample,px(44),px(40))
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
        val photoTools=row()
        val zoomTools=row()
        val dominant=LinearLayout(a)
        val strip=HorizontalScrollView(a).apply{addView(dominant)}
        body.addView(strip,-1,-2)
        val numeric=row()
        val utility=row()
        val bg=row()
        fun chip(colour:Int,label:String)=text(label).apply{
            gravity=Gravity.CENTER;setBackgroundColor(colour);minHeight=px(48)
            bg.addView(this,LinearLayout.LayoutParams(0,-2,1f))
        }
        val dark=chip(Color.BLACK,"Dark")
        val light=chip(Color.WHITE,"Light")
        val hint=text("",13f)
        body.addView(hint)
        val recent=LinearLayout(a)
        body.addView(HorizontalScrollView(a).apply{addView(recent)},-1,-2)
        val actions=LinearLayout(a).apply{setPadding(px(8),0,px(8),px(8))}
        actions.action("cancel","Cancel"){dialog.dismiss()}
        val apply=actions.action("apply","Use colour"){
            Rgb18.parse(code.text.toString())?.let{Swatches20.remember(it);commit(it);dialog.dismiss()}
        }.apply{background=pill(cyan);setTextColor(ink)}
        fun update(rgb:Int,typing:Boolean=false){
            syncing=true
            requestId++
            selected=rgb
            dark.setTextColor(rgb);light.setTextColor(rgb)
            val low=listOf(Color.BLACK to "dark",Color.WHITE to "bright").filter{
                androidx.core.graphics.ColorUtils.calculateContrast(rgb,it.first)<3.0
            }.joinToString{it.second}
            hint.text=if(low.isEmpty())"Good ring contrast  ·  Recent and pinned" else "Low contrast on $low backgrounds  ·  Colour unchanged"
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
        fun use(rgb:Int){field.setColour(rgb);update(rgb)}
        fun swatches(){Swatches20.show(a,recent,::use)}
        numeric.action("rgb","RGB"){numeric20(a,selected,false,::use)}
        numeric.action("hsv","HSV"){numeric20(a,selected,true,::use)}
        numeric.action("pin","Pin colour"){Swatches20.pin(a,selected,::swatches)}
        utility.action("copy","Copy hex"){
            a.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(
                android.content.ClipData.newPlainText("DU colour",Rgb18.hex(selected)))
        }
        utility.action("paste","Paste hex"){
            val raw=a.getSystemService(android.content.ClipboardManager::class.java).primaryClip
                ?.takeIf{it.itemCount>0}?.getItemAt(0)?.text?.toString()
            Rgb18.parse(raw.orEmpty())?.let(::use)?:a.notice20("Use six hex digits, e.g. #24EAC8")
        }
        swatches()
        val pan=photoTools.action("pan","Pan"){}
        pan.setOnClickListener{
            field.pan=!field.pan;field.invalidate()
            pan.text=if(field.pan)"Sample" else "Pan"
            help.text=if(field.pan)"Drag to move. Tap Sample to pick." else "Drag on the picture to sample a colour."
        }
        val area=photoTools.action("area","1 pixel"){}
        area.setOnClickListener{
            field.radius=if(field.radius==0)2 else 0
            area.text=if(field.radius==0)"1 pixel" else "5 × 5"
            requestId++
            field.marker?.let{p->photo?.let{b->sample20(b,Rgb18.pixel(p.x,b.width),Rgb18.pixel(p.y,b.height),field.radius)?.let(field::exact)}}
        }
        photoTools.action("exact","Original"){
            val m=field.marker
            val uri=source
            if(m==null||uri==null){a.notice20("Touch a point first");return@action}
            val id=++requestId
            val r=field.radius
            help.text="Reading original pixels…"
            kotlin.concurrent.thread(name="DU region"){
                val colour=runCatching{exact20(a.applicationContext,uri,m.x,m.y,r)}.getOrNull()
                a.runOnUiThread{
                    if(dialog.isShowing && id==requestId && !a.isDestroyed){
                        colour?.let(field::exact)
                        help.text=if(colour==null)"Original unavailable · colour kept" else "Original pixels  ·  "+Rgb18.hex(colour)
                    }
                }
            }
        }
        zoomTools.action("out","− Zoom"){field.zoomTo(field.zoom/2f)}
        zoomTools.action("fit","Fit"){field.zoomTo(1f)}
        zoomTools.action("in","+ Zoom"){field.zoomTo(field.zoom*2f)}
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
            pan.text="Pan"
            for(v in listOf(photoTools,zoomTools,strip))v.visibility=if(image)View.VISIBLE else View.GONE
            dominant.removeAllViews()
            if(image)palette.forEach{colour->
                dominant.addView(View(a).apply{
                    contentDescription="From picture "+Rgb18.hex(colour);background=pill(colour)
                    setOnClickListener{use(colour)}
                },px(52),px(48))
            }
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
                val extracted=bitmap?.let{palette20(it)}.orEmpty()
                a.runOnUiThread{
                    if(ticket!=generation || !dialog.isShowing || a.isDestroyed || a.isFinishing){
                        bitmap?.recycle()
                    }else if(bitmap==null){
                        help.text="Couldn’t read this picture. Choose another image."
                    }else{
                        source=uri;palette=extracted
                        photo=bitmap
                        mode(true)
                    }
                }
            }
        }
        fun pick(){
            if(request!=null || !dialog.isShowing || a.isFinishing || a.isDestroyed)return
            val originalY=(body.parent as? ScrollView)?.scrollY?:0
            val fragment=ColourPhoto18()
            request=fragment
            fragment.result={uri->
                request=null
                if(dialog.isShowing){
                    if(uri!=null)load(uri)
                    body.post{(body.parent as? ScrollView)?.scrollTo(0,originalY)}
                }
            }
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
        dialog.setContentView(LinearLayout(a).apply{
            orientation=LinearLayout.VERTICAL
            background=pill(0xfc0a1724.toInt(),26)
            addView(ScrollView(a).apply{addView(body)},LinearLayout.LayoutParams(-1,-2,1f))
            addView(actions,-1,-2)
        })
        val win=requireNotNull(dialog.window)
        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        if(!SignalLights.motion(a))win.setWindowAnimations(0)
        win.setDimAmount(Controls952.panelDim(a,.66f))
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        val resize=View.OnLayoutChangeListener{_,_,_,r,b,_,_,oldR,oldB->
            if(r!=oldR||b!=oldB)win.setLayout(minOf(px(790),(bounds.width*.96f).roundToInt()),-2)
        }
        bounds.addOnLayoutChangeListener(resize)
        current=java.lang.ref.WeakReference(dialog)
        dialog.setOnDismissListener{
            generation++
            bounds.removeOnLayoutChangeListener(resize)
            request?.result=null
            if(editor===dialog)current.clear()
            field.show(null)
            photo=null
        }
        mode(false)
        dialog.show()
        win.decorView.post{if(dialog.isShowing)LiveCoach.attachWindow(a,win.decorView as android.widget.FrameLayout)}
        win.setLayout(minOf(px(790),(bounds.width*.96f).roundToInt()),-2)
        if(fromPhoto)body.post{pick()}
    }
}
