package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.*
import android.widget.*
import kotlin.math.*

/** Local, short-lived display copy only. This screen never requests capture or storage access. */
internal object Lab89{
    var current=java.lang.ref.WeakReference<Dialog>(null)
    private class Compare(c:Context,val frame:Bitmap):View(c){
        private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        var split=.5f
        var effect=0
        private val soft=Bitmap.createScaledBitmap(frame,maxOf(1,frame.width/16),maxOf(1,frame.height/16),true)
        private val crisp=frame.copy(Bitmap.Config.ARGB_8888,true).also{out->
            for(y in 1 until frame.height-1)for(x in 1 until frame.width-1){
                val v=frame.getPixel(x,y);val b=soft.getPixel(x*soft.width/frame.width,y*soft.height/frame.height)
                fun enhance(n:Int,m:Int)=(n+(n-m)/2).coerceIn(0,255)
                out.setPixel(x,y,Color.rgb(enhance(Color.red(v),Color.red(b)),enhance(Color.green(v),Color.green(b)),enhance(Color.blue(v),Color.blue(b))))
            }
        }
        private val filters=listOf(32f,-32f,0f,0f,0f,0f).mapIndexed{i,b->
            val k=if(i==3)1.34f else 1f
            val z=b+128*(1-k)
            val m=ColorMatrix(floatArrayOf(k,0f,0f,0f,z,0f,k,0f,0f,z,0f,0f,k,0f,z,0f,0f,0f,1f,0f))
            if(i==4)m.setSaturation(0f)
            ColorMatrixColorFilter(m)
        }
        override fun onDraw(canvas:Canvas){
            val scale=min(width.toFloat()/frame.width,height.toFloat()/frame.height)
            val x=(width-frame.width*scale)/2;val y=(height-frame.height*scale)/2
            val r=RectF(x,y,width-x,height-y)
            val edge=x+r.width()*split
            p.colorFilter=null
            canvas.drawBitmap(frame,null,r,p)
            canvas.save();canvas.clipRect(edge,y,r.right,r.bottom)
            p.colorFilter=filters[effect];canvas.drawBitmap(if(effect==2)soft else if(effect==5)crisp else frame,null,r,p)
            p.colorFilter=null;canvas.restore()
            p.color=mint76;p.strokeWidth=resources.displayMetrics.density*1.4f
            canvas.drawLine(edge,y,edge,r.bottom,p)
            canvas.drawCircle(edge,height/2f,context.dp76(6).toFloat(),p)
        }
        fun dispose(){crisp.recycle();if(soft!==frame)soft.recycle();frame.recycle()}
    }
    private fun sample():Bitmap{
        val b=Bitmap.createBitmap(420,280,Bitmap.Config.ARGB_8888)
        val c=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader=LinearGradient(0f,0f,0f,280f,intArrayOf(0xff22465b.toInt(),0xffc6e3ec.toInt(),0xfff2d4a7.toInt()),null,Shader.TileMode.CLAMP)
        c.drawPaint(p);p.shader=null;p.color=0xffffcd69.toInt();c.drawCircle(306f,117f,42f,p)
        for(i in 0..2){
            p.color=listOf(0xff528091.toInt(),0xff295665.toInt(),0xff112d40.toInt())[i]
            val hills=Path().apply{moveTo(0f,280f);for(x in 0..420 step 3)lineTo(x.toFloat(),166f+i*37+29f*sin(x*.018f+i*2f));lineTo(420f,280f);close()}
            c.drawPath(hills,p)
        }
        p.color=ice76;p.strokeWidth=2f
        for(i in 0..6)c.drawLine(39f+i*5,196f,39f+i*5,233f,p)
        return b
    }
    private fun assess(b:Bitmap):String{
        var n=0;var white=0;var dark=0;var total=0;var edge=0
        for(y in 0 until b.height step 3){
            var last=-1
            for(x in 0 until b.width step 3){
                val v=b.getPixel(x,y)
                val l=(Color.red(v)*54+Color.green(v)*183+Color.blue(v)*19)/256
                if(l<16)dark++
                if(l>241)white++
                if(last>=0)edge+=abs(l-last)
                last=l;n++;total+=l
            }
        }
        return "Light "+(total*100/255/n)+"%    ·    Bright "+(100*white/n)+"%    ·    Dark "+(100*dark/n)+"%\n"+when{
            white*12>n->"Bright areas may lose detail. Reduce exposure and check again."
            dark*3>n||total/n<65->"The frame is dark. Move the light towards the subject."
            edge/n<4->"Few edges stand out. Check focus on the subject or find stronger contrast."
            else->"Check the edges of the frame and tap the subject to confirm focus."
        }
    }
    fun open(a:Activity){
        val layer=a.window.decorView.findViewWithTag<LiveIsland>("is17_layer")
        val live=if(Island89.prefs(a).getBoolean("advice89",true))layer?.frame89() else null
        val b=live?:sample()
        val compare=Compare(a,b)
        val d=Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val pane=a.row76(true).apply{background=a.shape76(night76,line76,26);pad76(14,12)}
        val banner=a.row76().apply{background=Island89.header(a)}
        banner.add76(GuideArt87(a,"lens"),54,54)
        banner.add76(a.type76(if(live==null)"Illustrated example" else "Your preview  ·  Local",16,ice76,true),0,54,1f)
        banner.add76(a.btn76("×"){d.dismiss()},46,46,0f,4);pane.add76(banner)
        pane.add76(a.type76(if(live==null)"Practice scene   /   No camera frame used" else "Preview only   /   Not saved or sent",12,sky76),h=35)
        pane.add76(compare,h=214)
        val label=a.type76("",14,mint76,true);pane.add76(label,h=33)
        val drag=SeekBar(a).apply{
            tag="split89";max=100;progress=50;contentDescription="Before and after divider"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){compare.split=n/100f;compare.invalidate()}
                override fun onStartTrackingTouch(v:SeekBar){}
                override fun onStopTrackingTouch(v:SeekBar){}
            })
        }
        pane.add76(drag,h=42)
        val names=listOf("Lighter","Darker","Soft focus","Contrast","Mono","Sharpen")
        val tip=a.type76("",14,ice76).apply{maxLines=5;pad76(4,6)}
        val controls=mutableListOf<View>()
        fun choose(i:Int){
            compare.effect=i;compare.invalidate()
            label.text="Original    /    "+names[i]+"    ·    Drag to compare"
            controls.forEachIndexed{j,v->v.isSelected=j==i}
            tip.text=listOf("Check bright patches before increasing exposure.","Look for detail in the shadows before reducing exposure.","Compare the edge detail. Tap AF on the subject to restore focus.","Check that skin and sky retain detail before choosing a stronger LUT.","Look at light and shade without the distraction of colour.","Watch for pale outlines around high-contrast edges as sharpness increases.")[i]
        }
        for(group in names.indices.chunked(3)){
            val row=a.row76()
            for(i in group){val v=a.btn76(names[i]){choose(i)};controls.add(v);row.add76(v,0,46,1f,2)}
            pane.add76(row)
        }
        pane.add76(tip);choose(0)
        pane.add76(a.type76(assess(b),14,ice76).apply{maxLines=7;pad76(4,7)})
        pane.add76(a.btn76("Close   ·   No settings changed"){d.dismiss()},h=48)
        d.setContentView(ScrollView(a).apply{addView(pane)})
        d.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);addFlags(WindowManager.LayoutParams.FLAG_SECURE)}
        d.setOnDismissListener{compare.dispose()}
        d.show();current=java.lang.ref.WeakReference(d)
        d.window?.setLayout(minOf(a.dp76(528),(a.resources.displayMetrics.widthPixels*.96f).toInt()),-2)
    }
}
