package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/** Per-control artwork, independent of sensor settings and the preview surface. */
internal enum class ConsoleStyle(val title:String,val description:String,val radius:Int,palette:String){
    CERAMIC("Ceramic 3D","Swipe glazed rotary dials sideways. Tap a value for precise steps.",15,"1B1C1F 303135 F8F9FB CCFF38 728B99 393A3F"),
    LINES("Basic lines","Flat keys and thin horizontal sliders. Drag to an exact position.",15,"1B1C1F 303135 F8F9FB CCFF38 728B99 393A3F"),
    SAMPLER("Sampler","Numbered camera pads. Hold − or + to repeat a step. Tap the number to edit.",5,"1A1919 302F30 FFFAF6 FF9754 938D88 7B2D0E"),
    MIXER("Studio Mixer","Drag four independent faders up or down beside a vertical bank of camera buttons.",8,"212326 36383C FFFEFA FFAC59 999995 743F19"),
    DASH("Dashboard","Turn the chrome rings clockwise to increase. The round Open key launches the camera.",6,"111113 242427 F8F8FA FF777A 737378 712127"),
    TAPE("Silver Tape","Roll horizontally. Slide up while rolling for five times finer control.",14,"222526 333638 F9FBFC 50F0DC 9DA3A6 12544E");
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
        val r=when{
            style==ConsoleStyle.MIXER && !panel -> minOf(15f*d,case.height()*.45f)
            style==ConsoleStyle.SAMPLER && !panel -> 3.5f*d
            style==ConsoleStyle.DASH && !panel -> 4f*d
            else -> spec.radius.coerceIn(0f,minOf(case.width(),case.height())*.5f)
        }
        if(style==ConsoleStyle.DASH && part==StudioHardware.Part.MAIN && case.height()>=72*d && case.width()<case.height()*1.2f){
            val rad=minOf(case.width(),case.height())*.49f
            val x=case.centerX();val y=case.centerY()
            brush(Color.BLACK);c.drawCircle(x,y,rad,p)
            brush(Color.WHITE,rim);c.drawCircle(x,y,rad*.945f,p)
            brush(Color.BLACK);c.drawCircle(x,y,rad*.865f,p)
            brush(Color.WHITE,if(down)pit else body);c.drawCircle(x,y+(if(down)d else 0f),rad*.79f,p)
            brush(if(focused)Color.WHITE else solid(0xff4648),null,1.7f*d)
            c.drawArc(x-rad*.825f,y-rad*.825f,x+rad*.825f,y+rad*.825f,218f,104f,false,p)
            return
        }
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
        if(style==ConsoleStyle.MIXER && face.width()>26*d && face.height()>20*d){
            brush(solid(0x191919))
            c.drawRoundRect(face.left+d,face.top+7*d,face.left+5*d,face.bottom-7*d,2*d,2*d,p)
            brush(if(chosen)solid(0xff9b2a) else solid(0x969997))
            c.drawRoundRect(face.left+2*d,face.top+8*d,face.left+4*d,face.bottom-8*d,d,d,p)
        }
        if(style==ConsoleStyle.SAMPLER && !down){
            brush(0x4dffffff,null,.8f*d)
            c.drawLine(face.left+3*d,face.top+1.2f*d,face.right-3*d,face.top+1.2f*d,p)
        }
        if(style==ConsoleStyle.TAPE && face.width()>18*d){
            val gap=minOf(3*d,face.height()*.1f)
            face.inset(gap,gap)
            if(part==StudioHardware.Part.MODE && face.width()<face.height()*1.7f){
                brush(Color.WHITE,if(chosen)selected else pit);c.drawOval(face,p)
                brush(0x70ffffff,null,.8f*d);c.drawOval(face,p)
            }else{
                brush(Color.WHITE,if(chosen)selected else pit);box(face,inner-gap)
            }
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
    private val aluminium=vertical(0f,42f,0x747779,0xd7d9d9,0xffffff,0x999d9f,0x555759)
    private val orangeKey=vertical(0f,42f,0xffac62,0xff6b22,0xf74705,0xc33602)
    private val padKey=vertical(0f,42f,0xfff9ef,0xdbd7d0,0xb9b4af)
    private val ivory=solid(0xe3dfd9)
    private val turquoise=solid(0x32f6d4)
    private val digits=Typeface.MONOSPACE
    fun channel(c:Canvas,w:Float,h:Float,f:Float,name:String,reading:String,live:Boolean,ink:Int,
                tone:Int,pressed:Boolean,side:Int,fine:Boolean,raised:Boolean,index:Int)=with(c){
        val cx=w/2
        val cy=h/2
        val signal=if(live)tone else blend(ink,grey,.35f)
        fun metal(s:Shader)=if(raised)s else null
        when(style){
            ConsoleStyle.LINES->{
                word(name,w*.132f,cy,13f,ink,w*.24f,Typeface.DEFAULT)
                val x=w*(.29f+.48f*f)
                line(w*.29f,cy,w*.77f,cy,1f,blend(grey,ink,.3f))
                line(w*.29f,cy,x,cy,1.6f,signal)
                dot(x,cy,if(pressed)6f else 4.25f,signal)
                word(reading,w*.896f,cy,12.5f,signal,w*.20f,digits)
            }
            ConsoleStyle.SAMPLER->{
                rect(2f,1f,w-2,h-2,4f,ivory)
                rect(5f,4f,w-5,h-5,3f,black)
                val key=w*.275f
                for(i in listOf(-1,1)){
                    val x=if(i<0)6.5f else w-key
                    val y=if(pressed && side==i)7.5f else 5f
                    val size=(key-6.5f).coerceAtLeast(4f)
                    save();translate(x,y);scale(size/34f,(h-14)/42f)
                    rect(0f,0f,34f,42f,3f,if(i>0)solid(0xf55b19) else ivory,metal(if(i>0)orangeKey else padKey))
                    line(10f,21f,24f,21f,2.2f,black)
                    if(i>0)line(17f,14f,17f,28f,2.2f,black)
                    restore()
                }
                word(name,cx,cy-10,11.5f,white,w*.4f)
                word(reading,cx,cy+8,15f,if(live)tone else ivory,w*.4f,digits)
                line(w*.32f,h-11,w*.68f,h-11,2f,solid(0x443730))
                if(f>0)line(w*.32f,h-11,w*(.32f+.36f*f),h-11,2f,solid(0xff6421))
            }
            ConsoleStyle.MIXER->{
                rect(1f,2f,w-1,h-2,4f,solid(0xa6a4a0))
                rect(2.5f,3f,w-2.5f,h-4,3f,solid(0xe5e4de))
                word(name,cx,16f,11f,black,w-7)
                val start=38f
                val bottom=h-44
                val y=bottom-(bottom-start)*f
                rect(cx-4f,start-4,cx+4f,bottom+5,3f,grey)
                rect(cx-2.6f,start-3,cx+2.6f,bottom+3,2.5f,black)
                line(cx,bottom,cx,y,2.2f,solid(0xff7020))
                for(j in 0..20){
                    val mark=bottom-(bottom-start)*j/20
                    val len=if(j%5==0) .37f else .26f
                    for(k in -1..1 step 2)line(cx+k*6,mark,cx+k*w*len,mark,if(j%5==0)1.35f else .72f,grey)
                }
                save();translate(cx,y-10);scale(minOf(1f,(w-7)/35f),.52f)
                rect(-18f,1f,18f,45f,6f,black)
                if(pressed)translate(0f,2f)
                rect(-17f,0f,17f,39f,5f,if(live)solid(0xff7711) else white,metal(if(live && index%2==0)orangeKey else aluminium))
                line(-15f,19f,15f,19f,3.2f,black);line(-15f,22f,15f,22f,1.5f,white)
                restore()
                rect(3f,h-28,w-3,h-6,3f,solid(0x24292a))
                word(reading,cx,h-17,11f,if(live)tone else white,w-10,digits)
            }
            ConsoleStyle.DASH->{
                val size=minOf(41f,w*.49f)
                save();translate(cx,minOf(42f,h*.4f));scale(size/50,size/50)
                dot(0f,1f,49.5f,black)
                dot(0f,0f,47f,grey,metal(chrome))
                dot(0f,0f,42.5f,black)
                dot(0f,0f,40f,black,metal(rubber))
                save();rotate(-132f)
                for(i in 0..24){
                    val major=i%4==0
                    line(0f,-39f,0f,if(major)-32f else -36f,if(major)2f else 1f,
                        if(i<=f*24 && live)tone else solid(0xe3e5e6))
                    rotate(11f)
                }
                restore()
                brush(if(live)tone else grey,null,2.7f)
                drawArc(-29f,-29f,29f,29f,138f,264f*f,false,p)
                save();rotate(-132f+264f*f)
                line(0f,-40f,0f,-25f,4f,solid(0xff3336));restore()
                if(pressed)translate(0f,1.8f)
                word(reading,0f,0f,16f,white,49f,digits)
                word("−",-16f,31f,13f,white,12f);word("+",16f,31f,13f,white,12f)
                restore()
                word(name,cx,h-11,12.5f,ink,w-4)
            }
            ConsoleStyle.TAPE->{
                rect(2f,1f,w-2,h-2,9f,solid(0xb7babc))
                word(if(fine)"Fine  × 0.2" else name,w*.28f,15f,11.5f,black,w*.46f)
                rect(w*.54f,5f,w-7,25f,4f,black)
                word(reading,w*.75f,15f,12f,if(live)turquoise else white,w*.36f,digits)
                rect(7f,28f,w-7,h-8,6f,black)
                val span=w-22f
                save();translate(11f,30f);scale(1f,(h-41f)/42f)
                rect(0f,0f,span,42f,4f,grey,metal(aluminium))
                for(j in 0..(span/6).toInt()){
                    val x=j*6f+(f*240f)%6
                    if(x>=span-1)break
                    line(x,4f,x,38f,1.4f,solid(0x484b4d))
                    if(raised)line(x+1.2f,4f,x+1.2f,38f,1f,white)
                }
                val x=3+(span-6)*f
                rect(x-3,0f,x+3,42f,1f,black)
                line(x,4f,x,38f,2.5f,if(pressed)white else turquoise)
                restore()
            }
            else->Unit
        }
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
                for(i in 0..9)line(8f+8*i,11f,8f+8*i,if(i%3==0)15f else 13f,1f,grey)
                rect(5f,17f,85f,24f,3f,black)
                rect(x-18f,4f,x+18f,38f,18f,white,cap)
                dot(x,21f,14f,white,if(on)orange else face)
                line(x,11f,x,18f,2.8f,if(on)black else white)
            }
            dash->{
                rect(3f,4f,87f,38f,4f,white,face)
                line(45f,6f,45f,36f,1.2f,black)
                line(x-10f,12f,x+10f,12f,4f,black)
                line(x-8f,12f,x+8f,12f,2.6f,if(on)solid(0xff6464) else grey)
                for(i in 0..2)line(x-9f,21f+4*i,x+9f,21f+4*i,1.5f,grey)
            }
            else->{
                rect(x-19f,4f,x+19f,38f,9f,white,cap)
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
        if(tape){
            brush(solid(0x7d171c),null,1.6f)
            drawCircle(0f,-1f,29.5f,p)
            for(i in -1..1)dot(10f*i,37.5f,1.65f,if(i==0)turquoise else black)
        }else if(mixer){
            for(i in -2..2){
                val y=-24f+kotlin.math.abs(i)*2.4f
                line(6f*i,y,6f*i,y+4f,2f,black)
            }
        }else if(dash){
            line(-13f,-22f,13f,-22f,3f,black)
            line(-11f,-22f,11f,-22f,1.7f,if(stop)solid(0xfd191a) else solid(0x943032))
        }else if(sampler){
            for(i in 0..2)line(-27f+6*i,-29f,-27f+6*i,-24f,1.8f,if(photo)black else white)
        }
        val y=if(words || dash)-6f else 0f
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
        if(words || dash)word(state.word,0f,15f,if(dash)12f else 11f,text,43f)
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
        if(tape){
            rect(4f,4f,width-4f,height-4f,11f,solid(0xd4d5d6))
            rect(9f,9f,width-9f,height-9f,9f,solid(0x303234))
            val reel=minOf(height*.318f,width*.115f)
            for(i in listOf(-1,1)){
                save();translate(width*.5f+(width*.5f-reel-16f)*i,mid)
                scale(reel/40,reel/40)
                dot(0f,0f,42f,black);dot(0f,0f,39f,white,satin)
                rotate(angle+i*page.ordinal*26f)
                repeat(3){dot(0f,22f,10f,black);rotate(120f)}
                dot(0f,0f,9f,black);dot(0f,0f,4.5f,turquoise)
                restore()
            }
            val span=(width-4*reel-48).coerceAtLeast(10f)
            word("TAPE   /   0"+(page.ordinal+1),width/2,height*.245f,10.5f,turquoise,span,digits)
            word(studioName(page),width/2,mid-5,19f,white,span)
            word(detail,width/2,height*.65f,11f,white,span)
            word(rate,width/2,height*.79f,10f,white,span)
            restore();return@with
        }
        if(mixer){
            rect(4f,4f,width-4f,height-4f,6f,solid(0x46494b))
            rect(7f,7f,width*.49f,height-7f,4f,solid(0xe1f3ee))
            word("INPUT    /    0"+(page.ordinal+1),width*.25f,mid-12,10.5f,solid(0x5b4225),width*.44f,digits)
            word(studioName(page),width*.25f,mid+9,21f,black,width*.44f)
            word(detail,width*.74f,mid-13,12f,white,width*.43f)
            word(rate,width*.74f,mid+2,11.5f,white,width*.43f)
            for(i in 0..4){
                val left=width*(.53f+i*.088f)
                rect(left,mid+15,left+.069f*width,mid+19,1f,if(i==page.ordinal)solid(0xff8323) else black)
            }
            restore();return@with
        }
        if(dash){
            val span=width*.6f
            word(studioName(page).uppercase(java.util.Locale.US),width/2,mid-18,20f,white,span)
            word(detail,width/2,mid+3,12f,white,span)
            word(rate,width/2,mid+19,11.5f,solid(0xff9999),span,digits)
            for(i in listOf(-1,1)){
                val dx=width*(.5f+i*.385f)
                for(j in -3..3){
                    val y=mid+j*7f
                    val length=width*.067f-kotlin.math.abs(j)*1.45f
                    rect(dx-length,y-2.5f,dx+length,y+2.5f,1.5f,solid(0x48484a))
                    line(dx-length,y+1f,dx+length,y+1f,1.7f,black)
                }
                line(dx-width*.06f,mid,dx+width*.06f,mid,3f,solid(0xa9a9ab))
                dot(dx,mid-30f,2.2f,solid(0xff4a43))
            }
            restore();return@with
        }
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
