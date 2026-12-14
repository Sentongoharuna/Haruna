package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/** Per-control artwork, independent of sensor settings and the preview surface. */
internal enum class ConsoleStyle(val title:String,val description:String,val radius:Int,palette:String){
    CERAMIC("Ceramic 3D","Glazed keys and a ring shutter.",15,"1B1C1F 303135 F8F9FB CCFF38 728B99 393A3F"),
    LINES("Basic lines","Flat controls with thin blue-grey outlines.",15,"1B1C1F 303135 F8F9FB CCFF38 728B99 393A3F"),
    SAMPLER("Sampler","Square pads, orange keys and a perforated silver panel.",5,"1A1919 302F30 FFFAF6 FF9754 938D88 7B2D0E"),
    MIXER("Studio Mixer","Channel controls, orange faders and a pale display.",8,"212326 36383C FFFEFA FFAC59 999995 743F19"),
    DASH("Dashboard","Black rockers, chrome dials and a red record indicator.",6,"111113 242427 F8F8FA FF777A 737378 712127"),
    TAPE("Silver Tape","Recessed transport keys and turquoise indicators.",14,"222526 333638 F9FBFC 50F0DC 9DA3A6 12544E");
    val tones=palette.split(" ").map{Color.parseColor("#"+it)}
    val hardware get()=ordinal>=2
}
private fun solid(rgb:Int)=rgb or Color.BLACK
private fun blend(a:Int,b:Int,k:Float)=ColorUtils.blendARGB(a,b,k)
private fun vertical(y:Float,end:Float,vararg rgb:Int)=LinearGradient(0f,y,0f,end,
    IntArray(rgb.size){solid(rgb[it])},null,Shader.TileMode.CLAMP)

/** The palette picker uses its own small illustration, so the active theme cannot recolour it. */
internal class ConsoleBadge(private val style:ConsoleStyle):Drawable(){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(c:Canvas){
        val t=style.tones
        c.save()
        c.translate(bounds.left.toFloat(),bounds.top.toFloat())
        c.scale(bounds.width()/32f,bounds.height()/34f)
        p.color=t[0];c.drawRoundRect(0f,1f,32f,33f,5f,5f,p)
        p.style=Paint.Style.STROKE;p.strokeWidth=1f;p.color=t[4]
        c.drawRoundRect(.6f,1.6f,31.4f,32.4f,5f,5f,p)
        p.style=Paint.Style.FILL
        when(style){
            ConsoleStyle.LINES->{
                p.style=Paint.Style.STROKE
                for(i in 0..2)c.drawRoundRect(5f,6f+8*i,27f,12f+8*i,4f,4f,p)
                p.style=Paint.Style.FILL
            }
            ConsoleStyle.CERAMIC,ConsoleStyle.DASH->{
                p.color=if(style==ConsoleStyle.DASH)Color.WHITE else solid(0x93a7c1)
                c.drawCircle(16f,17f,12f,p);p.color=t[1];c.drawCircle(16f,17f,10f,p)
                p.color=t[3];c.drawCircle(16f,17f,if(style==ConsoleStyle.DASH)4f else 7f,p)
                if(style==ConsoleStyle.CERAMIC){p.color=solid(0x243040);c.drawCircle(16f,17f,5.5f,p)}
            }
            ConsoleStyle.MIXER->for(i in 0..2){
                val x=7f+i*9f
                p.color=t[4];c.drawLine(x,6f,x,28f,p)
                val y=if(i==1)11f else 19f+i*2
                p.color=if(i==1)t[3] else Color.WHITE;c.drawRoundRect(x-3,y-2,x+3,y+2,1f,1f,p)
            }
            else->{
                if(style==ConsoleStyle.TAPE){
                    p.color=Color.LTGRAY;c.drawCircle(10f,11f,5f,p);c.drawCircle(22f,11f,5f,p)
                    p.color=t[3];c.drawCircle(16f,18f,1.6f,p)
                }else{p.color=Color.LTGRAY;c.drawRoundRect(5f,6f,27f,11f,1f,1f,p)}
                for(i in 0..5){
                    if(style==ConsoleStyle.TAPE && i<3)continue
                    val x=5f+i%3*8;val y=14f+i/3*8
                    p.color=if(i==5)t[3] else t[4];c.drawRoundRect(x,y,x+6,y+6,1.4f,1.4f,p)
                }
            }
        }
        c.restore()
    }
    override fun setAlpha(alpha:Int){p.alpha=alpha}
    override fun setColorFilter(filter:ColorFilter?){p.colorFilter=filter}
    @Deprecated("Drawable opacity") override fun getOpacity()=PixelFormat.TRANSLUCENT
}

/** Each plate has a recessed surround, a movable face and its own selection indicator. */
internal class ConsoleKey(private val style:ConsoleStyle,private val spec:PlateSpec){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val d=spec.d
    private val part=spec.part
    private val panel=part==StudioHardware.Part.PANEL || part==StudioHardware.Part.READOUT
    private val case=RectF()
    private val face=RectF()
    private var body:Shader?=null
    private var rim:Shader?=null
    private var pit:Shader?=null
    private var selected:Shader?=null
    fun resize(b:Rect){
        val y=b.top.toFloat()
        val bottom=b.bottom.toFloat()
        body=when(style){
            ConsoleStyle.SAMPLER->vertical(y,bottom,0x54514f,0x343131,0x242121,0x191818)
            ConsoleStyle.MIXER->vertical(y,bottom,0x636260,0x444444,0x373737,0x272829)
            ConsoleStyle.DASH->vertical(y,bottom,0x555557,0x38383a,0x28282b,0x1c1c1e,0x0c0c0e)
            else->vertical(y,bottom,0x606365,0x4b4e51,0x343638,0x292b2d)
        }
        rim=vertical(y,bottom,0xc4c5c5,0x717275,0x333538,0x0c0e0e)
        pit=vertical(y,bottom,0x111315,0x242526,0x393c40,0x53575c)
        selected=when(style){
            ConsoleStyle.SAMPLER->vertical(y,bottom,0xca5122,0xa63306,0x922507,0x782009)
            ConsoleStyle.MIXER->vertical(y,bottom,0x874a1b,0x613b23,0x40342b)
            ConsoleStyle.DASH->vertical(y,bottom,0x553236,0x301e22,0x120f12)
            else->vertical(y,bottom,0x0f4746,0x0d4142,0x225959)
        }
    }
    fun draw(c:Canvas,b:Rect,down:Boolean,latched:Boolean,focused:Boolean,enabled:Boolean,opacity:Int,filter:ColorFilter?){
        val alpha=if(enabled)opacity else opacity*49/100
        p.colorFilter=filter
        fun brush(color:Int,s:Shader?=null,width:Float=0f){
            p.style=if(width>0f)Paint.Style.STROKE else Paint.Style.FILL
            p.shader=s;p.strokeWidth=width;p.color=color;p.alpha=Color.alpha(color)*alpha/255
        }
        case.set(b)
        val r=spec.radius.coerceIn(0f,minOf(case.width(),case.height())*.5f)
        fun box(rect:RectF,rad:Float=r){val t=maxOf(0f,rad);c.drawRoundRect(rect,t,t,p)}
        if(panel){
            case.inset(.6f*d,.6f*d)
            brush(if(part==StudioHardware.Part.READOUT)0x49000000 else 0x09ffffff);box(case)
            brush(0x60ffffff,rim,d);box(case)
            return
        }
        val raised=if(down).28f else if(latched).76f else 1f
        val travel=minOf(case.height()*.115f,(1.4f+spec.depth)*d)
        val chosen=(latched || part==StudioHardware.Part.MAIN) && enabled
        brush(solid(0x080809));box(case)
        face.set(case);face.inset(d*1.3f,d*.9f)
        face.top+=travel*(1f-raised);face.bottom-=travel*raised
        val inner=r-d*1.2f
        brush(Color.WHITE,when{down->pit;chosen->selected;else->body});box(face,inner)
        if(style==ConsoleStyle.TAPE && face.width()>18*d){
            val gap=minOf(3*d,face.height()*.1f)
            face.inset(gap,gap)
            brush(Color.WHITE,if(chosen)selected else pit);box(face,inner-gap)
            brush(0x40ffffff,null,.6f*d);box(face,inner-gap)
            face.inset(-gap,-gap)
        }
        brush(if(focused || chosen)spec.accent else 0xadffffff.toInt(),
            if(focused || chosen)null else rim,(if(focused)1.6f else .76f)*d)
        box(face,inner)
        if(!enabled || !spec.lamps || face.width()<38*d || face.height()<23*d)return
        val x=face.centerX();val y=face.top+3.6f*d
        val light=if(chosen)spec.accent else solid(0x161719)
        if(style==ConsoleStyle.SAMPLER || style==ConsoleStyle.TAPE){
            val pin=face.right-maxOf(6*d,r*.7f)
            val mid=face.top+maxOf(5*d,r*.6f)
            brush(solid(0x101112));c.drawCircle(pin,mid,2.65f*d,p)
            brush(if(chosen && style==ConsoleStyle.SAMPLER)solid(0xffcf89) else light)
            c.drawCircle(pin,mid,1.68f*d,p)
        }else if(chosen || style==ConsoleStyle.DASH){
            val half=(if(style==ConsoleStyle.MIXER)5f else 9f)*d
            brush(Color.BLACK);c.drawRoundRect(x-half-d,y-1.7f*d,x+half+d,y+1.7f*d,2*d,2*d,p)
            brush(light);c.drawRoundRect(x-half,y-d,x+half,y+d,d,d,p)
        }
        p.shader=null
    }
}

/** Unit drawings. Every interactive host keeps its native focus, state and gestures. */
internal class ConsoleArt(private val style:ConsoleStyle){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply{strokeCap=Paint.Cap.ROUND}
    private val black=solid(0x101112)
    private val grey=solid(0x717477)
    private val white=solid(0xf5f5f4)
    private val sampler=style==ConsoleStyle.SAMPLER
    private val mixer=style==ConsoleStyle.MIXER
    private val dash=style==ConsoleStyle.DASH
    private val tape=style==ConsoleStyle.TAPE
    private val metal=vertical(-40f,40f,0x666768,0xcacaca,0xffffff,0xb8b9ba,0x77797b)
    private val satin=vertical(-40f,40f,0x525457,0x7f8386,0xdadada,0xffffff)
    private val enamel=vertical(-40f,40f,0xff7840,0xe84109,0xb42907)
    private val red=vertical(-40f,40f,0x9a0910,0xd71621,0xff5351)
    private val rubber=vertical(-40f,40f,0x535456,0x272729,0x111114)
    private val chrome=SweepGradient(0f,0f,intArrayOf(white,grey,black,white,grey,black,white,grey,white),null)
    private val cap=vertical(3f,38f,0xfbfbfb,0xc3c4c6,0x818383)
    private val orange=vertical(2f,39f,0xff9955,0xff5908,0xbb3606)
    private val recess=vertical(3f,39f,0x151619,0x454649,0x838489)
    private val face=vertical(3f,39f,0x646466,0x363638,0x111112)
    private val type=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    private fun brush(tone:Int,shader:Shader?=null,stroke:Float=0f){
        p.color=tone;p.shader=shader;p.strokeWidth=stroke;p.style=if(stroke>0)Paint.Style.STROKE else Paint.Style.FILL
    }
    private fun Canvas.rect(l:Float,t:Float,r:Float,b:Float,curve:Float,color:Int,s:Shader?=null){
        brush(color,s);drawRoundRect(l,t,r,b,curve,curve,p)
    }
    private fun Canvas.dot(x:Float,y:Float,r:Float,tone:Int,s:Shader?=null){
        brush(tone,s);drawCircle(x,y,r,p)
    }
    private fun Canvas.line(x:Float,y:Float,r:Float,b:Float,w:Float,tone:Int){
        brush(tone,null,w);drawLine(x,y,r,b,p)
    }
    private fun Canvas.word(text:String,x:Float,y:Float,size:Float,color:Int,max:Float,face:Typeface=type){
        brush(color);p.typeface=face;p.textAlign=Paint.Align.CENTER;p.textSize=size
        p.textSize*=minOf(1f,max.coerceAtLeast(1f)/p.measureText(text).coerceAtLeast(1f))
        drawText(text,x,y-(p.ascent()+p.descent())*.5f,p)
    }
    fun switch(c:Canvas,f:Float,left:Boolean,accent:Int)=with(c){
        val on=(f<.5f)==left
        val signal=if(on)accent else solid(0x939699)
        val label=if(on)"ON" else "OFF"
        val a=if(f>.5f)22f else 68f
        val x=23f+44f*f
        val round=when{sampler->4f;mixer->20f;dash->6f;else->12f}
        rect(0f,1f,90f,41f,round,black)
        rect(2f,3f,88f,39f,round-1f,solid(0x19191b))
        when{
            sampler->{
                rect(x-19f,4f,x+19f,37f,3f,white,if(on)orange else cap)
                line(x-7f,20f,x+7f,20f,2.2f,black)
                dot(a,9f,2.3f,signal)
            }
            mixer->{
                rect(5f,17f,85f,24f,3f,black)
                rect(x-18f,4f,x+18f,38f,18f,white,cap)
                dot(x,21f,14f,white,if(on)orange else face)
                line(x,11f,x,18f,2.8f,if(on)black else white)
            }
            dash->{
                rect(x-20f,4f,x+20f,37f,5f,white,face)
                line(x-9f,10f,x+9f,10f,3f,black)
                line(x-7f,10f,x+7f,10f,2f,signal)
                for(i in 0..2)line(x-7f,20f+4*i,x+7f,20f+4*i,1.5f,grey)
            }
            else->{
                rect(x-20f,4f,x+20f,38f,9f,solid(0x6d7071))
                dot(x,21f,16f,white,recess)
                dot(x,21f,6.4f,black);dot(x,21f,5f,if(on)signal else solid(0x383a3b))
            }
        }
        word(label,a,if(sampler)24f else 21f,13.5f,if(on)accent else white,33f)
    }
    fun dial(c:Canvas,f:Float,tone:Int,pressed:Boolean)=with(c){
        val v=f.coerceIn(0f,1f)
        dot(0f,2f,41f,black)
        if(!tape){
            save();rotate(-135f)
            for(i in 0..24){
                val major=i%6==0
                line(0f,-49f,0f,if(major)-43f else -46f,if(major)2.8f else 1.4f,if(i<=v*24)tone else grey)
                rotate(11.25f)
            }
            restore()
        }else{
            brush(solid(0xbdbfc1),null,3.2f);drawArc(-46f,-46f,46f,46f,135f,270f,false,p)
            brush(tone,null,3.2f);drawArc(-46f,-46f,46f,46f,135f,270f*v,false,p)
        }
        save();translate(0f,if(pressed)2f else -1f)
        dot(0f,0f,40f,white,if(sampler)enamel else if(tape)satin else chrome)
        dot(0f,0f,36.4f,black)
        dot(0f,0f,34.8f,white,when{sampler->enamel;mixer->metal;dash->rubber;else->satin})
        if(dash){
            for(i in 0..4){
                val a=Math.toRadians(135.0+i*67.5)
                word((i+1).toString(),(27*kotlin.math.cos(a)).toFloat(),(27*kotlin.math.sin(a)).toFloat(),8f,white,11f)
            }
        }
        if(sampler)dot(0f,0f,21f,white,enamel)
        rotate(-135f+270f*v)
        line(0f,-32f,0f,-17f,6f,black)
        line(0f,-31f,0f,-18f,3.8f,if(dash || tape)tone else if(sampler)white else solid(0x25211f))
        restore()
    }
    fun thumb(c:Canvas,tone:Int,down:Boolean)=with(c){
        val dx=when{mixer->6f;dash->4f;else->1f}
        val curve=if(tape)12f else if(dash)2f else 4f
        rect(dx,0f,26f-dx,24f,curve,black)
        save()
        if(down)translate(0f,1.4f)
        rect(dx+1f,1f,25f-dx,21f,curve,white,when{mixer->orange;dash->face;tape->recess;else->cap})
        line(13f,6f,13f,16f,2.6f,if(dash || tape)tone else black)
        restore()
    }
    fun shutter(c:Canvas,state:ShutterHead.State,tone:Int,push:Float,enabled:Boolean,words:Boolean,knurl:Boolean)=with(c){
        val photo=state==ShutterHead.State.PHOTO
        val stop=state==ShutterHead.State.STOP
        val idle=state==ShutterHead.State.READY
        val signal=if(!enabled)grey else if(stop)solid(0xff4141) else tone
        val round=if(sampler)8f else 16f
        if(sampler || tape){
            rect(-43f,-43f,43f,43f,round,black)
            rect(-40f,-40f,40f,40f,round-2f,solid(0x555556))
            save();translate(0f,push)
            rect(-37f,-38f,37f,34f,round-3f,white,if(photo)metal else if(sampler)enamel else red)
            if(tape)dot(0f,-2f,32f,white,if(photo)satin else red)
        }else{
            dot(0f,0f,49f,black);dot(0f,0f,46.5f,white,chrome);dot(0f,0f,42f,black)
            if(knurl && mixer){
                save();repeat(24){line(0f,-46f,0f,-42f,2f,black);rotate(15f)};restore()
            }
            save();translate(0f,push)
            dot(0f,-1f,37f,white,if(dash || photo)metal else enamel)
        }
        val dark=dash || photo || mixer
        val text=if(dark)black else Color.WHITE
        val y=if(words)-8f else 0f
        when{
            stop->rect(-10f,y-10f,10f,y+10f,2f,if(dark)solid(0x9e0000) else white)
            idle->{
                dot(0f,y,12f,if(dark)black else solid(0x761812))
                dot(0f,y,9f,if(dark)solid(0xe4231a) else white)
            }
            photo->{brush(black,null,3.6f);drawCircle(0f,y,11f,p);dot(0f,y,6f,black)}
            else->{
                brush(text,null,4f)
                drawArc(-12f,y-12f,12f,y+12f,12f,if(state==ShutterHead.State.SAVING)285f else 125f,false,p)
            }
        }
        if(words)word(state.word,0f,15f,11f,text,43f)
        restore()
        if(!sampler && !tape){
            brush(signal,null,2.8f);drawArc(-40f,-40f,40f,40f,247f,46f,false,p)
        }else dot(0f,40f,2.2f,signal)
    }
    fun display(c:Canvas,w:Float,h:Float,d:Float,page:DevelopUgandaCameraPage,detail:String,rate:String,angle:Float,tone:Int)=with(c){
        save();scale(d,d)
        val width=w/d;val height=h/d
        val x=width*.32f;val side=width*.59f
        val cx=width*.8f
        val mid=height*.5f
        val r=minOf(42f,width*.131f,height*.36f)
        val light=mixer || tape
        val text=if(light)black else white
        val label=if(mixer)solid(0x8f3701) else if(tape)solid(0x00554d) else tone
        rect(0f,0f,width,height,style.radius.toFloat(),when{
            sampler->solid(0xddd9d3);mixer->solid(0x9b9a97);dash->solid(0x0c0d10);else->solid(0xb7babb)})
        if(sampler){
            for(i in 0..7)for(j in 0..2)dot(width-8f-i*6f,5f+j*6f,1.65f,solid(0x575451))
            line(11f,10f,31f,10f,5f,solid(0xef500c));line(37f,10f,53f,10f,5f,black)
        }
        val y=if(sampler)21f else 6f
        val hh=height-y-6f
        rect(5f,y,if(mixer || tape)width*.64f else width-5f,height-6f,if(dash)9f else 4f,
            if(mixer)solid(0xe3f4f2) else if(tape)solid(0xd7dbdc) else black)
        word(style.title.uppercase(java.util.Locale.US)+"    /    0"+(page.ordinal+1),x,y+hh*.16f,11f,label,side-12f,Typeface.MONOSPACE)
        word(studioName(page),x,y+hh*.434f,25f,text,side-9f)
        word(detail,x,y+hh*.70f,12f,text,side-10f)
        word(rate,x,y+hh*.87f,11f,if(light)solid(0x383c3d) else solid(0xc8cdd1),side-12f,Typeface.DEFAULT)
        save();translate(cx,if(sampler)mid+7f else mid);scale(r/50f,r/50f)
        if(sampler){
            val colors=intArrayOf(solid(0xfb581b),solid(0xdb2358),solid(0x41bbed),solid(0xf64920))
            for(i in 0..3){
                brush(colors[i],null,9f)
                drawArc(-39f,-39f,39f,39f,8f+90*i,73f,false,p)
            }
            word("0"+(page.ordinal+1),0f,0f,28f,white,46f,Typeface.MONOSPACE)
        }else{
            save();rotate(angle);dial(c,page.ordinal/4f,if(mixer)solid(0x843407) else tone,false);restore()
            if(tape){dot(0f,-55f,4f,black);dot(0f,-55f,2.8f,tone)}
        }
        restore();restore()
    }
}
