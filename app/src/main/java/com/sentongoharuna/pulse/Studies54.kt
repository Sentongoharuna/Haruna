package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

internal object Studies54{
    fun strip(a:Activity,root:LinearLayout,list:List<FrameStudy53.Reading>,tap:(FrameStudy53.Reading)->Unit){
        val line=LinearLayout(a);val rail=HorizontalScrollView(a);rail.addView(line);root.addView(rail,-1,-2)
        for(frame in list){
            val tile=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(3,3,3,3)}
            tile.addView(ImageView(a).apply{setImageBitmap(frame.image);scaleType=ImageView.ScaleType.CENTER_CROP},-1,a.px15(72))
            tile.addView(TextView(a).apply{text=time47(frame.ms)+"\nEdge "+frame.sharp+"   Y "+frame.light;gravity=Gravity.CENTER;setTextColor(Color.WHITE);textSize=12f},-1,-2)
            tile.setOnClickListener{tap(frame)};line.addView(tile,a.px15(115),-2)
        }
    }
    fun slider(a:Activity,root:LinearLayout,maxVal:Int,start:Int,title:String,apply:(Int)->Unit){
        root.addView(SeekBar(a).apply{
            max=maxVal;progress=start;contentDescription=title
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(b:SeekBar,i:Int,user:Boolean){if(user)apply(i)}
                override fun onStartTrackingTouch(b:SeekBar){}
                override fun onStopTrackingTouch(b:SeekBar){}
            })
        },-1,a.px15(52))
    }
    fun split(left:Bitmap,right:Bitmap,x:Float=.5f):Bitmap{
        val b=left.copy(Bitmap.Config.ARGB_8888,true)
        val c=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val pos=x*b.width
        c.clipRect(pos,0f,b.width.toFloat(),b.height.toFloat())
        c.drawBitmap(right,null,Rect(0,0,b.width,b.height),p)
        p.color=Color.WHITE;p.strokeWidth=3f;c.drawLine(pos,0f,pos,b.height.toFloat(),p)
        return b
    }
    fun drag(v:ImageView,apply:(Float,Float)->Unit){
        v.setOnTouchListener{_,e->
            val d=v.drawable
            if(d==null)false else{
                v.parent?.requestDisallowInterceptTouchEvent(e.actionMasked !in listOf(MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL))
                val m=Matrix()
                if(v.imageMatrix.invert(m)){
                    val pt=floatArrayOf(e.x-v.paddingLeft,e.y-v.paddingTop);m.mapPoints(pt)
                    apply((pt[0]/max(1,d.intrinsicWidth)).coerceIn(0f,1f),(pt[1]/max(1,d.intrinsicHeight)).coerceIn(0f,1f))
                }
                true
            }
        }
    }
    fun loupe(v:ImageView,tile:ImageView,one:()->Bitmap?,two:()->Bitmap?){
        drag(v){x,y->
            val b=one();val after=two()
            if(b!=null && after!=null){
                val len=min(96,min(b.width,b.height))
                val sx=(b.width*x-len/2).toInt().coerceIn(0,b.width-len)
                val sy=(b.height*y-len/2).toInt().coerceIn(0,b.height-len)
                val rect=Rect(sx,sy,sx+len,sy+len)
                val preview=Bitmap.createBitmap(512,256,Bitmap.Config.ARGB_8888)
                val c=Canvas(preview);val p=Paint()
                c.drawBitmap(b,rect,Rect(0,0,255,256),p);c.drawBitmap(after,rect,Rect(257,0,512,256),p)
                tile.visibility=View.VISIBLE;tile.setImageBitmap(preview)
            }
        }
    }
    fun wave(b:Bitmap):Bitmap{
        val out=Bitmap.createBitmap(800,390,Bitmap.Config.ARGB_8888)
        val c=Canvas(out);c.drawColor(0xff091526.toInt());val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val counts=IntArray(256);p.color=0x6067f1e6
        for((i,v)in FrameStudy53.pixels(b).withIndex()){
            val y=FrameStudy53.luma(v);counts[y]++
            c.drawPoint(8f+490*(i%b.width)/b.width,338f-y*1.2f,p)
        }
        val m=max(1,counts.maxOrNull()?:0)
        p.color=Color.WHITE;p.textSize=22f
        for(i in counts.indices)c.drawLine(522f+i,338f,522f+i,338-300*sqrt(counts[i].toFloat()/m),p)
        c.drawText("Luma waveform",8f,380f,p);c.drawText("Histogram",522f,380f,p);return out
    }
}

