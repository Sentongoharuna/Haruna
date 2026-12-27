package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.View
import kotlin.math.*

/** A red-fastest 33³ cube. Same nodes as the editor and the downloadable .cube files. */
internal class MonitorCube942(val id:Int,val intensity:Int,val roll:Int,private val tone:Tone972.Engine?=null){
    val signature=tone?.signature
    val finish104=tone?.finish104
    val cells=IntArray(33*33*33){i->
        if(tone!=null){
            val v=doubleArrayOf(i%33/32.0,i/1089/32.0,i/33%33/32.0)
            tone.map(v)
            0xff000000.toInt() or Tone972.pack(v)
        }else Prism942.rgb(i%33/32.0,i/1089/32.0,i/33%33/32.0,id,intensity,roll)
    }
    // Media3 expects [red][green][blue], while our GPU atlas uses [green][blue][red].
    @androidx.annotation.RequiresApi(33)
    fun fadeFrom(previous:MonitorCube942): (Float)->RenderEffect{
        val shader=RuntimeShader("""
            uniform shader frame;
            uniform shader prior;
            uniform shader next;
            uniform float amount;
            half4 main(float2 pos){
                half4 src=frame.eval(pos);
                float3 p=clamp(float3(src.rgb),0.0,1.0)*32.0;
                float z=floor(p.b);
                float2 uv=float2(p.r+z*33.0,p.g)+0.5;
                float2 uv2=uv+float2(z<32.0?33.0:0.0,0.0);
                half3 a=mix(prior.eval(uv).rgb,prior.eval(uv2).rgb,half(p.b-z));
                half3 b=mix(next.eval(uv).rgb,next.eval(uv2).rgb,half(p.b-z));
                return half4(mix(a,b,half(amount)),src.a);
            }
        """)
        for((key,source) in listOf("prior" to previous,"next" to this)){
            shader.setInputShader(key,BitmapShader(Bitmap.createBitmap(source.cells,1089,33,Bitmap.Config.ARGB_8888),
                Shader.TileMode.CLAMP,Shader.TileMode.CLAMP).apply{setFilterMode(BitmapShader.FILTER_MODE_LINEAR)})
        }
        return {v->shader.setFloatUniform("amount",v);RenderEffect.createRuntimeShaderEffect(shader,"frame")}
    }
    fun mediaCube()=Array(33){r->Array(33){g->IntArray(33){b->cells[r+33*b+1089*g]}}}
    fun pixel(p:Int):Int{
        val r=((p shr 16) and 255)*(32f/255);val g=((p shr 8) and 255)*(32f/255);val b=((p shr 0) and 255)*(32f/255)
        val x=min(31,r.toInt());val y=min(31,g.toInt());val z=min(31,b.toInt())
        val start=x+33*z+1089*y
        var red=0f;var green=0f;var blue=0f
        for(v in 0..1)for(u in 0..1)for(w in 0..1){
            val c=cells[start+v*1089+u+w*33]
            val a=(1-abs(r-x-u))*(1-abs(g-y-v))*(1-abs(b-z-w))
            red+=a*((c shr 16) and 255);green+=a*((c shr 8) and 255);blue+=a*((c shr 0) and 255)
        }
        return (255 shl 24) or (red.roundToInt() shl 16) or (green.roundToInt() shl 8) or blue.roundToInt()
    }
    @androidx.annotation.RequiresApi(33)
    fun effect(split:Float=0f):RenderEffect {
        // Evaluate the stock in float before conversion to the display. Fall back to the
        // sampled table on older shader compilers or when the separate shoulder is enabled.
        if(tone==null&&split==0f&&Film961.valid(id)&&roll==0){
            val direct=runCatching{
                RenderEffect.createRuntimeShaderEffect(RuntimeShader(Film961.previewShader(id,intensity)),"frame")
            }.getOrNull()
            if(direct!=null)return direct
        }
        val s=RuntimeShader("""
            uniform shader frame;
            uniform float divider;
            uniform shader table;
            half3 atSlice(float3 p,float slice) {
                float2 a=float2(p.r+slice*33.0,p.g)+0.5;
                return table.eval(a).rgb;
            }
            half4 main(float2 pos) {
                half4 source=frame.eval(pos);
                if(pos.x<divider)return source;
                float3 p=clamp(float3(source.rgb),0.0,1.0)*32.0;
                float b=floor(p.b);
                half3 look=mix(atSlice(p,b),atSlice(p,min(b+1.0,32.0)),half(p.b-b));
                ${signature?.let{it.agShader()}.orEmpty()}
                ${finish104?.shader(true).orEmpty()}
                return half4(look,source.a);
            }
        """)
        val table=BitmapShader(Bitmap.createBitmap(cells,1089,33,Bitmap.Config.ARGB_8888),Shader.TileMode.CLAMP,Shader.TileMode.CLAMP)
        table.setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
        s.setFloatUniform("divider",split)
        s.setInputShader("table",table)
        return RenderEffect.createRuntimeShaderEffect(s,"frame")
    }
}
internal class Frame942(val pixels:IntArray,val w:Int,val h:Int,val label:String,
    val levels:FloatArray?=null,val limited:Boolean=false,val bits:Int=8,val grey:Float=.409f){
    fun y(i:Int):Float{
        if(levels!=null)return levels[i]
        val c=pixels[i]
        return (.2126f*((c shr 16) and 255)+.7152f*((c shr 8) and 255)+.0722f*((c shr 0) and 255))/255f
    }
    fun spot(x:Float,y:Float):String{
        val cx=((w-1)*x).roundToInt()
        val cy=((h-1)*y).roundToInt()
        if(cx<2||cy<2||cx>=w-2||cy>=h-2)return "Tap inside picture"
        var s=0.0;var red=0;var green=0;var blue=0
        for(a in cy-2..cy+2)for(b in cx-2..cx+2){
            val i=a*w+b
            val p=pixels[i];s+=this.y(i);red+=((p shr 16) and 255);green+=((p shr 8) and 255);blue+=((p shr 0) and 255)
        }
        val q=s/25
        val code=if(limited)(16+219*q)*(1 shl (bits-8)) else q*((1 shl bits)-1)
        return CineMath94.text(100*q)+" IRE  ·  CV "+code.roundToInt()+"  ·  RGB "+(red/25)+" / "+(green/25)+" / "+(blue/25)
    }
    fun image()=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888)
    fun graded(cube:MonitorCube942?)=if(cube==null)this else
        Frame942(IntArray(pixels.size){cube.pixel(pixels[it])}.also{cube.signature?.spatial(it,w)},w,h,"After LUT · SDR")
    fun analysis985(mode:Int,limit:Int,reference:IntArray?=null,source:Int=0,target:Int=0,raw:IntArray?=null):Bitmap?{
        if(mode !in 3..6||mode==6&&reference?.size!=pixels.size)return null
        val gamut=if(mode==4&&raw?.size==pixels.size)Scopes985.Gamut(source,target) else null
        val out=IntArray(pixels.size){i->
            when(mode){
                3->Scopes985.limits(pixels[i],limit)
                4->if(gamut!=null&&gamut.outside(raw!![i]))0xe8fb29e5.toInt() else 0
                5->Scopes985.heat(pixels[i],null)
                else->Scopes985.heat(pixels[i],reference!![i])
            }
        }
        return Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888)
    }
    fun mask(peaking:Int,zebra:Int,high:Int,falseColour:Boolean,palette:Int=0,threshold:Float=.37f):Bitmap?{
        if(peaking==0&&zebra==0&&!falseColour)return null
        val out=IntArray(pixels.size)
        for(i in pixels.indices){
            val q=y(i)*100
            val x=i%w;val row=i/w
            out[i]=when{
                peaking!=0&&x in 1 until w-1&&row in 1 until h-1&&abs(y(i+1)-y(i-1))+abs(y(i+w)-y(i-w))>threshold->peaking
                zebra>0 && q>=high && (x+row)%6<3->0xeaff4545.toInt()
                zebra>0 && abs(q-zebra)<2.5f && (x-row+1024)%6<3->0xeaffdc5e.toInt()
                falseColour->Scopes985.falseRGB(q,grey,palette)
                else->0
            }
        }
        return Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888)
    }
}

internal class Scope942(c:Context):View(c){
    companion object {val kinds=listOf("Waveform","RGB parade","Vectorscope","Luma hist","RGB hist")}
    var kind=0
    var gain=1
    var skin=false
    var angle985=123
    var data:Frame942?=null
    private val d=resources.displayMetrics.density
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=d*10;typeface=Typeface.DEFAULT_BOLD}
    private val colours=intArrayOf(0xffff726d.toInt(),0xff57e1b0.toInt(),0xff78baff.toInt())
    private val lines=Array(3){FloatArray(2*192*192)}
    override fun onDraw(c:Canvas){
        super.onDraw(c)
        val w=width.toFloat();val h=height.toFloat()
        pen.style=Paint.Style.FILL;pen.color=0xff0c161f.toInt();c.drawRoundRect(0f,0f,w,h,d*12,d*12,pen)
        pen.color=0xffafc6d6.toInt()
        val f=data
        c.drawText(kinds[kind].uppercase()+"   /   "+(f?.label?:"Waiting for a sample"),d*10,16*d,pen)
        if(f==null)return
        val x0=d*34;val x1=w-10*d;val y0=24*d;val y1=h-10*d
        val cw=x1-x0;val ch=y1-y0
        if(kind>=3){
            val bins=Array(if(kind==3)1 else 3){IntArray(256)}
            for(i in f.pixels.indices){
                if(kind==3)bins[0][(f.y(i)*255).roundToInt().coerceIn(0,255)]++
                else for(j in 0..2)bins[j][(f.pixels[i] shr (16-j*8)) and 255]++
            }
            val peak=bins.maxOf{it.max()}.coerceAtLeast(1)
            for((j,values) in bins.withIndex()){
                pen.color=if(kind==3)Color.WHITE else colours[j]
                pen.strokeWidth=max(1f,cw/256);pen.alpha=156
                for(i in values.indices){
                    val x=x0+cw*i/255
                    c.drawLine(x,y1,x,y1-ch*sqrt(values[i]/peak.toFloat()),pen)
                }
            }
            return
        }
        val count=IntArray(3)
        pen.strokeWidth=.65f*d
        fun point(i:Int,x:Float,y:Float){
            val n=count[i]
            if(n+1>=lines[i].size)return
            lines[i][n]=x;lines[i][n+1]=y;count[i]+=2
        }
        if(kind==2){
            val cx=w/2;val cy=(y0+y1)/2;val rad=min(cw,ch)*.48f
            pen.style=Paint.Style.STROKE;pen.color=0xff455766.toInt()
            c.drawCircle(cx,cy,rad,pen);c.drawCircle(cx,cy,rad*.5f,pen)
            c.drawLine(cx-rad,cy,cx+rad,cy,pen);c.drawLine(cx,cy-rad,cx,cy+rad,pen)
            if(skin){
                val angle=Math.toRadians(angle985.toDouble())
                pen.color=0xffefb671.toInt()
                c.drawLine(cx,cy,cx+rad*cos(angle).toFloat(),cy-rad*sin(angle).toFloat(),pen)
                pen.style=Paint.Style.FILL;c.drawText("Hue $angle985°",x0,cy,pen);pen.style=Paint.Style.STROKE
            }
            for(j in listOf(0xff0000,0x00ff00,0x0000ff,0xffff00,0xff00ff,0x00ffff)){
                val r=Color.red(j)/255f;val b=Color.blue(j)/255f;val l=.2126f*r+.7152f*Color.green(j)/255f+.0722f*b
                pen.color=j or 0xff000000.toInt()
                c.drawCircle(cx+rad*.75f*(b-l)/.9278f,cy-rad*.75f*(r-l)/.7874f,d*2,pen)
            }
            for(i in f.pixels.indices){
                val p=f.pixels[i];val q=f.y(i)
                point(1,cx+rad*((((p shr 0) and 255)/255f-q)*gain/.9278f).coerceIn(-1f,1f),
                    cy-rad*((((p shr 16) and 255)/255f-q)*gain/.7874f).coerceIn(-1f,1f))
            }
            pen.style=Paint.Style.FILL;pen.color=Color.LTGRAY;c.drawText("×$gain",12*d,y1,pen)
        }else{
            for(ire in 0..100 step 25){
                val y=y1-ire*ch/100
                pen.color=0xff405361.toInt();c.drawLine(x0,y,x1,y,pen)
                pen.color=0xff95aabd.toInt();c.drawText(ire.toString(),7*d,y+3*d,pen)
            }
            if(kind==1)for(j in 0..2){
                val x=x0+cw*j/3
                pen.color=0xff536879.toInt();c.drawLine(x,y0,x,y1,pen)
                pen.color=colours[j];c.drawText("RGB"[j].toString(),x+d*3,y0+d*10,pen)
            }
            if(f.grey>0){pen.color=0xffbb8746.toInt();c.drawLine(x0,y1-f.grey*ch,x1,y1-f.grey*ch,pen)}
            for(i in f.pixels.indices){
                val x=(i%f.w).toFloat()/f.w
                val p=f.pixels[i]
                if(kind==0)point(1,x0+x*cw,y1-f.y(i).coerceIn(0f,1f)*ch)
                else for(j in 0..2)point(j,x0+(j+x)*cw/3,y1-((p shr (16-j*8)) and 255)/255f*ch)
            }
        }
        pen.strokeWidth=max(1f,.82f*d)
        for(j in 0..2){
            pen.color=colours[j];pen.alpha=if(kind==2)85 else 115
            c.drawPoints(lines[j],0,count[j],pen)
        }
    }
}
