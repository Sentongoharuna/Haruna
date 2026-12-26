package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.graphics.*
import android.view.*
import android.widget.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import java.util.concurrent.TimeUnit
import kotlin.math.*

internal object Detect984 {
    fun objects(b:Bitmap):List<Rect>{
        val client=ObjectDetection.getClient(ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE).enableMultipleObjects().build())
        return try{
            Tasks.await(client.process(InputImage.fromBitmap(b,0)),12,TimeUnit.SECONDS).mapNotNull{
                val box=Rect(it.boundingBox)
                if(box.intersect(0,0,b.width,b.height))box else null
            }
        }finally{client.close()}
    }
    // Follow only the connected colour region inside the object proposal.
    fun objectMask(b:Bitmap,box:Rect):ByteArray?{
        val p=FollowMask.pixels(b)
        val x=box.centerX()*FollowMask.N/b.width;val y=box.centerY()*FollowMask.N/b.height
        val region=FollowMask.region(p,y*FollowMask.N+x)?:return null
        val data=ByteArray(Mask984.PIXELS)
        for(i in data.indices){
            val u=i%256;val v=i/256
            if(box.contains(u*b.width/256,v*b.height/256)&&FollowMask.inside(region.bits,v/2*128+u/2))data[i]=-1
        }
        val fraction=data.count{it!=0.toByte()}/65536.0
        return data.takeIf{fraction>.12*box.width()*box.height()/b.width/b.height}
    }
}

/** Paint in stored mask coordinates, so refinements travel with the track. */
internal class Brush984(private val host:Activity,private val frame:Bitmap,private val layer:Layer943,
                       pos:Int,private val save:()->Unit):View(host){
    private val brush=Mask984.raster(layer)
    private val undo=mutableListOf<ByteArray>()
    private val xy=layer.point(pos)
    private val originX=if(layer["Shape"]==5)layer["Origin X"] else layer["X"]
    private val originY=if(layer["Shape"]==5)layer["Origin Y"] else layer["Y"]
    private val dx=(xy.first-originX)*.01f
    private val dy=(xy.second-originY)*.01f
    private val overlay=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888)
    private val pixels=IntArray(65536)
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val image=RectF()
    private val mask=RectF()
    private var add=true
    private var radius=7
    private var lastX=0;private var lastY=0
    private fun redraw(){
        for(i in pixels.indices){
            val raw=brush[i].toInt() and 255
            val value=if(layer["Invert"]==1)255-raw else raw
            pixels[i]=((value*3/5) shl 24) or 0x28e0cf
        }
        overlay.setPixels(pixels,0,256,0,0,256,256);invalidate()
    }
    override fun onDraw(c:Canvas){
        c.drawColor(Color.BLACK)
        val scale=min(width.toFloat()/frame.width,height.toFloat()/frame.height)
        val x=(width-frame.width*scale)/2;val y=(height-frame.height*scale)/2
        image.set(x,y,width-x,height-y)
        mask.set(image);mask.offset(dx*image.width(),dy*image.height())
        c.drawBitmap(frame,null,image,pen)
        c.save();c.clipRect(image);c.drawBitmap(overlay,null,mask,pen);c.restore()
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.actionMasked==MotionEvent.ACTION_CANCEL||mask.isEmpty)return true
        if(e.actionMasked==MotionEvent.ACTION_DOWN){
            if(!image.contains(e.x,e.y))return false
            if(undo.size==20)undo.removeAt(0)
            undo.add(brush.clone())
        }
        val x=((e.x-mask.left)*256/mask.width()).roundToInt()
        val y=((e.y-mask.top)*256/mask.height()).roundToInt()
        if(e.actionMasked==MotionEvent.ACTION_DOWN){lastX=x;lastY=y}
        val steps=max(1,max(abs(x-lastX),abs(y-lastY)))
        for(i in 1..steps)Mask984.stamp(brush,lastX+(x-lastX)*i/steps,lastY+(y-lastY)*i/steps,radius,add!=(layer["Invert"]==1))
        lastX=x;lastY=y;redraw()
        if(e.actionMasked==MotionEvent.ACTION_UP)performClick()
        return true
    }
    override fun performClick():Boolean{super.performClick();return true}
    fun open(){
        val root=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL}
        val toolbar=LinearLayout(host)
        val mode=Button(host).apply{text="Add";setOnClickListener{add=!add;text=if(add)"Add" else "Erase"}}
        toolbar.addView(mode)
        toolbar.addView(SeekBar(host).apply{max=28;progress=radius-1;contentDescription="Brush radius"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(v:SeekBar){}
                override fun onStopTrackingTouch(v:SeekBar){}
                override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){radius=n+1}
            })
        },LinearLayout.LayoutParams(0,-1,1f))
        toolbar.addView(Button(host).apply{text="Undo";setOnClickListener{if(undo.isNotEmpty()){undo.removeAt(undo.lastIndex).copyInto(brush);redraw()}}})
        minimumHeight=(resources.displayMetrics.heightPixels*.32f).toInt()
        root.addView(this,LinearLayout.LayoutParams(-1,0,1f));root.addView(toolbar,-1,-2)
        redraw()
        AlertDialog.Builder(host).setTitle("Refine window · teal areas").setView(root)
            .setNegativeButton("Cancel",null).setPositiveButton("Apply"){_,_->
                layer.stencil=Mask984.encode(brush);layer["Origin X"]=originX;layer["Origin Y"]=originY
                if(layer["Shape"]!=5)layer["Feather"]=10
                layer["Shape"]=5;save()
            }.show().window?.setLayout(-1,(resources.displayMetrics.heightPixels*.87f).toInt())
    }
}

/** One column per serial step. Vertically stacked nodes share their source. */
internal class Graph984(c:Context,private val layers:List<Layer943>,private val active:Int,
                       private val input:String,private val click:(Int)->Unit):View(c){
    private val groups=Nodes984.groups(layers)
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val boxes=linkedMapOf<Int,RectF>()
    private val prefs=context.duSharedPreferences("du.graph993",0)
    private val d get()=resources.displayMetrics.density*prefs.getInt("zoom",100)/100f
    fun scale993(delta:Int){
        prefs.edit().putInt("zoom",(prefs.getInt("zoom",100)+delta*15).coerceIn(70,175)).apply()
        requestLayout();invalidate()
    }
    private var drag:Int?=null
    private var origin=0f
    private var start=0f
    private var moving=false
    private val rows=groups.maxOf{it.size}
    private val line=0xff577289.toInt()
    private val mint=0xff6de3ca.toInt()
    init{
        contentDescription="Input, "+layers.joinToString{it.label}+", finish. Tap a node to edit."
        tag="studio.graph984"
    }
    override fun onMeasure(w:Int,h:Int){
        setMeasuredDimension(((groups.size+2)*154*d).roundToInt(),((rows*74+114)*d).roundToInt())
    }
    fun offset()=((groups.indexOfFirst{active in it}+1)*154*d).toInt()
    override fun onDraw(c:Canvas){
        boxes.clear()
        val mid=height/2f
        fun line(x:Float,y:Float,x1:Float,y1:Float){
            pen.color=line;pen.strokeWidth=d*1.5f;c.drawLine(x,y,x1,y1,pen)
        }
        fun box(id:Int,col:Int,y:Float,title:String,sub:String,enabled:Boolean){
            val cx=(77+col*154)*d
            val rect=RectF(cx-60*d,y-29*d,cx+60*d,y+29*d)
            boxes[id]=rect
            val selected=active==id
            pen.style=Paint.Style.FILL;pen.color=if(selected)0xff103631.toInt() else 0xff101e2b.toInt()
            c.drawRoundRect(rect,13*d,13*d,pen)
            pen.color=if(selected)mint else if(!enabled||id<0)line else if(layers[id]["Effect984"]>0)0xffffb956.toInt()else 0xff799eff.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=d
            c.drawRoundRect(rect,13*d,13*d,pen)
            pen.style=Paint.Style.FILL;pen.textAlign=Paint.Align.CENTER
            pen.textSize=d*12;pen.color=if(enabled)Color.WHITE else 0xff94a1ac.toInt()
            c.drawText(android.text.TextUtils.ellipsize(title,android.text.TextPaint(pen),108*d,android.text.TextUtils.TruncateAt.END).toString(),cx,y-3*d,pen)
            pen.color=if(enabled)mint else line;pen.textSize=d*10
            c.drawText(if(enabled)sub else "BYPASSED",cx,y+15*d,pen)
        }
        box(-1,0,mid,input.take(16),"INPUT",true)
        for((n,group) in groups.withIndex()){
            val cx=(77+(n+1)*154)*d
            line(cx-94*d,mid,cx-77*d,mid)
            for((lane,i) in group.withIndex()){
                val y=mid+((lane-(group.size-1)*.5f)*74+prefs.getFloat("shift$i",0f))*d
                val l=layers[i]
                line(cx-77*d,mid,cx-77*d,y);line(cx-77*d,y,cx-60*d,y)
                line(cx+60*d,y,cx+77*d,y);line(cx+77*d,y,cx+77*d,mid)
                box(i,n+1,y,"${i+1}  "+l.label,"${l["Mix"]}% · "+Nodes984.blends[l["Blend984"]],l.on)
            }
            if(group.size>1){pen.color=mint;pen.style=Paint.Style.FILL;c.drawCircle(cx+77*d,mid,4*d,pen)}
        }
        val end=(77+(groups.size+1)*154)*d
        line(end-77*d,mid,end-60*d,mid)
        box(-2,groups.size+1,mid,"Finish","OUTPUT",true)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{
                moving=false;drag=boxes.entries.firstOrNull{it.key>=0&&it.value.contains(e.x,e.y)}?.key
                start=e.y;origin=prefs.getFloat("shift$drag",0f)
                if(drag!=null)parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE->drag?.let{i->
                val delta=(e.y-start)/d
                if(kotlin.math.abs(delta)>4||moving){
                    moving=true
                    val limit=if(groups.any{it.size>1&&i in it})7f else 52f
                    prefs.edit().putFloat("shift$i",(origin+delta).coerceIn(-limit,limit)).apply();invalidate()
                }
            }
            MotionEvent.ACTION_CANCEL->{drag?.let{prefs.edit().putFloat("shift$it",origin).apply()};invalidate()}
        }
        if(e.actionMasked==MotionEvent.ACTION_UP&&!moving){
            performClick()
            boxes.entries.firstOrNull{it.value.contains(e.x,e.y)}?.let{click(it.key)}
        }
        return true
    }
    override fun performClick():Boolean{super.performClick();return true}
}
