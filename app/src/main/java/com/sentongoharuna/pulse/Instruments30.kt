package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.graphics.ColorUtils
import kotlin.math.*

/** The hardware is a drawing style. None of these settings is a video recipe. */
internal enum class Instrument30(
    val title:String,val detail:String,val layout:ConsoleStyle,val radius:Int,
    palette:String,val case:Int,val enamel:Int,val secondary:Int
) {
    SIGNAL("Signal Box","Ivory panel  /  Glass lamps",ConsoleStyle.SAMPLER,7,
        "1A211F 28332F FFFCF1 A8FBAE 87998E 305840",0xE5E1CD,0x228949,0xFFA710),
    RELAY("Teal Relay","Enamel  /  Brass needles",ConsoleStyle.MIXER,5,
        "102422 183936 FFF6D8 FFDB97 739792 784039",0x386C65,0xD33830,0xF5D092),
    ORBIT("Orbit","Porcelain  /  Split rings",ConsoleStyle.DASH,18,
        "0C202B 173446 F6F9F9 80DFFF 7096AD 254F68",0xF3EAD4,0x008CD4,0xFF8153),
    MATRIX("Studio Keys","Sand  /  Square switches",ConsoleStyle.SAMPLER,3,
        "221E19 37332D FFF8DE FFDB74 978E78 63501A",0xCDBE98,0xE5684B,0xFFD751),
    BRASS("Brass 35","Charcoal  /  Lens scales",ConsoleStyle.DASH,6,
        "101013 242327 FFF8EA F3CE86 978467 554129",0x212126,0xC39C59,0xF4D7A1),
    VALVE("Amber VU","Graphite  /  Twin meters",ConsoleStyle.TAPE,9,
        "101114 2A2A2D FFF3E5 FFB571 967862 694024",0x38383B,0xF15A26,0xFFB23D);
    val tones=palette.split(' ').map{Color.parseColor("#"+it)}
    val light get()=this==SIGNAL || this==ORBIT || this==MATRIX
    val accent get()=tones[3]
    fun applyTo(s:InterfaceSkin){
        s.selectDeck(layout)
        s.spec.put("skin30",name).put("radius",radius).put("cameraDepth","3D")
            .put("family",if(this==BRASS)"Monospace" else "Instrument")
            .put("spectrum",false).put("grid",false).put("glaze",true)
        for(k in listOf("cameraKeys","shells","keyDepth","shutter3d","travel3d","sliders3d","pilots"))s.spec.put(k,true)
        tones.forEachIndexed{i,col->s.spec.put("tone.$i",col)}
        for(k in s.spec.keys().asSequence().toList())if(k.startsWith("stage.")||k.startsWith("lens.")){
            val col=s.spec.optInt(k) or Color.BLACK
            if(minOf(ColorUtils.calculateContrast(col,s.page),ColorUtils.calculateContrast(col,s.panel))<4.5)s.spec.remove(k)
        }
    }
}
// Layout is independent of the optional legacy hardware finish. Keep the
// original preference so imported Camera 51 layouts still resolve correctly.
internal val InterfaceSkin.finderLayout52:Instrument30
    get()=Instrument30.entries.firstOrNull{it.name==spec.optString("skin30")}?:Instrument30.BRASS

internal fun Instrument30.applyFinder52(s:InterfaceSkin){
    s.basic(true)
    s.spec.put("skin30",name).put("lineCamera","Flat").put("glaze",false)
        .put("grid",false).put("unified21",true).put("rail",false)
        .put("tone.0",tones[0]).put("tone.1",tones[1]).put("tone.2",Color.WHITE)
        .put("tone.3",tones[3]).put("tone.4",0xff677f8f.toInt()).put("tone.5",tones[5])
}
internal val InterfaceSkin.instrument30:Instrument30?
    get()=if(basicLines || depth==0)null else Instrument30.entries.firstOrNull{it.name==spec.optString("skin30")}

private fun tint30(c:Int,f:Float)=ColorUtils.blendARGB(c or Color.BLACK,if(f<0)Color.BLACK else Color.WHITE,abs(f))
private val steel30=intArrayOf(0x504c45,0xf4f3e8,0x878888,0x292b2b,0xc6c6bd,0xffffed,0x565752,0x504c45).map{it or Color.BLACK}.toIntArray()
private val gold30=intArrayOf(0x856039,0xffeabe,0xb88842,0x654221,0xd9aa60,0xffefbb,0x896336,0x856039).map{it or Color.BLACK}.toIntArray()

/** One cached finish per key. Highlights end at the edge of the lens. */
internal class Finish30(private val k:Instrument30,private val spec:PlateSpec){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val r=RectF()
    private val d=spec.d
    private val panel=spec.part==StudioHardware.Part.PANEL || spec.part==StudioHardware.Part.READOUT
    private val w=if(k==Instrument30.MATRIX)2.3f else if(k==Instrument30.ORBIT)2.7f else 1.5f
    private lateinit var lip:Shader
    private lateinit var face:Shader
    private lateinit var active:Shader
    fun size(b:Rect){
        val base=k.tones[1]
        fun plane(vararg cols:Int)=LinearGradient(0f,b.top.toFloat(),0f,b.bottom.toFloat(),cols,null,Shader.TileMode.CLAMP)
        val hardware=when(k){
            Instrument30.BRASS->0xB48A4A
            Instrument30.MATRIX->0x332E27
            Instrument30.VALVE->0x626265
            else->k.case
        }
        lip=plane(tint30(hardware,.53f),tint30(hardware,.03f),tint30(hardware,-.69f),tint30(hardware,-.36f))
        val mat=when(k){
            Instrument30.SIGNAL->0x283C34
            Instrument30.MATRIX->0x50322C
            Instrument30.ORBIT->0x14384A
            Instrument30.RELAY->0x16403E
            else->base
        }
        face=plane(tint30(mat,if(panel).04f else .15f),tint30(mat,.01f),tint30(mat,-.24f),tint30(mat,-.41f))
        val a=k.tones[5]
        active=plane(tint30(a,-.42f),tint30(a,-.12f),tint30(a,-.2f),tint30(a,-.35f))
    }
    fun draw(c:Canvas,b:Rect,down:Boolean,on:Boolean,focus:Boolean,enabled:Boolean,opacity:Int,filter:ColorFilter?){
        r.set(b)
        val rad=minOf(k.radius*d,r.height()*.44f,r.width()*.44f)
        val fade=if(enabled)opacity else opacity*52/100
        p.colorFilter=filter
        fun paint(col:Int,shader:Shader?=null,line:Float=0f){
            p.shader=shader;p.color=col or Color.BLACK;p.alpha=fade;p.strokeWidth=line
            p.style=if(line>0f)Paint.Style.STROKE else Paint.Style.FILL
        }
        fun bed(inset:Float,col:Int,shader:Shader?=null){
            val h=(rad-inset).coerceAtLeast(.6f*d)
            paint(col,shader);c.drawRoundRect(r,h,h,p)
        }
        bed(0f,0x08090B)
        r.inset(.7f*d,.7f*d)
        bed(.7f*d,0,lip)
        val inset=minOf(w*d,r.height()*.12f,r.width()*.12f)
        r.inset(inset,inset)
        bed(inset,0x0D1113)
        r.inset(.7f*d,.7f*d)
        if(!panel){if(down)r.top+=1.7f*d else r.bottom-=1.8f*d}
        bed(inset+d,0,if(down||on)active else face)
        val mark=if(on||focus||down)k.accent else tint30(k.case,-.26f)
        if(r.height()>22*d && r.width()>28*d && !panel){
            val x=r.centerX();val y=r.bottom-2.8f*d
            val n=min(9*d,r.width()*.21f)
            when(k){
                Instrument30.SIGNAL->{paint(0x080C0B);c.drawCircle(x,y,2.6f*d,p);paint(if(on||down)0x86FF92 else 0x5A956C);c.drawCircle(x,y,1.7f*d,p)}
                Instrument30.VALVE->for(i in -3..3){paint(if(i<=0 || on)k.enamel else 0x5A4330);c.drawCircle(x+2.8f*d*i,y,.84f*d,p)}
                Instrument30.ORBIT->{paint(k.secondary);c.drawRect(x-n,y-d,x,y+.5f*d,p);paint(k.accent);c.drawRect(x,y-d,x+n,y+.5f*d,p)}
                Instrument30.MATRIX->{paint(if(on)k.secondary else 0xBC5E41);c.drawRect(x-n,y-d,x+n,y+.4f*d,p)}
                else->{paint(mark,null,d);c.drawLine(x-n,y,x+n,y,p)}
            }
        }
        if(focus){paint(k.accent,null,1.4f*d);c.drawRoundRect(r,rad*.6f,rad*.6f,p)}
    }
}

/** Drawn in a 100 × 100 coordinate system, independently of the viewed camera frame. */
internal class Face30(val k:Instrument30){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val q=Path()
    private val band=RectF()
    private val metal=SweepGradient(0f,0f,if(k==Instrument30.BRASS || k==Instrument30.RELAY)gold30 else steel30,null)
    private val spindle=RadialGradient(-9f,-14f,43f,0xff56575b.toInt(),0xff0d0e11.toInt(),Shader.TileMode.CLAMP)
    private val porcelain=RadialGradient(-10f,-13f,47f,0xfffffbec.toInt(),0xffaca997.toInt(),Shader.TileMode.CLAMP)
    private fun lens(c:Int)=RadialGradient(-10f,-15f,47f,intArrayOf(tint30(c,.64f),tint30(c,.17f),tint30(c,-.16f),tint30(c,-.72f)),floatArrayOf(0f,.33f,.73f,1f),Shader.TileMode.CLAMP)
    private val red=lens(0xE72829)
    private val white=lens(0xFAF5EC)
    private val green=lens(0x5DB83B)
    private val amber=lens(0xFFA311)
    private val iris=lens(k.enamel)
    private val glass=LinearGradient(0f,-29f,0f,27f,if(k==Instrument30.VALVE)intArrayOf(0xff893412.toInt(),0xfff7983e.toInt(),0xffffea9e.toInt()) else intArrayOf(0xffb69c6e.toInt(),0xfff3deae.toInt(),0xfffff3d0.toInt()),null,Shader.TileMode.CLAMP)
    private val mono=Typeface.create("monospace",Typeface.BOLD)
    private val condensed=Typeface.create("sans-serif-condensed",Typeface.BOLD)
    private val dark=0x19191B
    private val black=0x07090B
    private val bone=0xFFF2D7
    private val accent=k.accent
    private fun paint(col:Int,line:Float=0f,shader:Shader?=null){
        p.shader=shader;p.color=col or Color.BLACK;p.strokeWidth=line
        p.style=if(line>0f)Paint.Style.STROKE else Paint.Style.FILL
    }
    private fun Canvas.plate(x:Float,y:Float,r:Float,b:Float,curve:Float,tone:Int,s:Shader?=null){
        paint(tone,shader=s);drawRoundRect(x,y,r,b,curve,curve,p)
    }
    private fun Canvas.disc(x:Float,y:Float,r:Float,col:Int,s:Shader?=null){
        paint(col,shader=s);drawCircle(x,y,r,p)
    }
    private fun Canvas.line(x:Float,y:Float,u:Float,v:Float,t:Float,col:Int){
        paint(col,t);drawLine(x,y,u,v,p)
    }
    private fun Canvas.arc(r:Float,start:Float,span:Float,t:Float,col:Int){
        paint(col,t);band.set(-r,-r,r,r);drawArc(band,start,span,false,p)
    }
    private fun Canvas.word(value:String,x:Float,y:Float,h:Float,width:Float,col:Int,digits:Boolean=false){
        paint(col);p.textAlign=Paint.Align.CENTER;p.typeface=if(digits)mono else condensed
        p.textSize=h
        if(p.measureText(value)>width)p.textSize=h*width/p.measureText(value)
        drawText(value,x,y-(p.ascent()+p.descent())*.5f,p)
    }
    private fun Canvas.bolt(x:Float,y:Float){
        disc(x,y,3f,0x202123);disc(x-.35f,y-.45f,2.35f,0xA9A497)
        line(x-1.4f,y+1f,x+1.4f,y-1.5f,.9f,0x292826)
    }
    private fun Canvas.knurl(count:Int,r:Float,col:Int,v:Float){
        save()
        repeat(count){line(0f,-r,0f,v-r,.9f,col);rotate(360f/count)}
        restore()
    }
    private fun Canvas.knob(f:Float,r:Float){
        save();scale(r/40f,r/40f)
        disc(0f,2f,41f,black);disc(0f,0f,40f,0,metal);disc(0f,0f,37f,black)
        knurl(48,36f,0x6F7070,4f);disc(0f,0f,31f,0,spindle)
        rotate(-135f+270f*f);line(0f,-28f,0f,-14f,3.6f,bone)
        restore()
    }
    private fun Canvas.lamp(x:Float,y:Float,r:Float,s:Shader){
        save();translate(x,y);scale(r/40f,r/40f)
        disc(1f,2f,40f,0x151616);disc(0f,0f,39f,0,metal);disc(0f,0f,34f,0x171716);disc(0f,0f,31f,0,s)
        for(i in 1..11){paint(0x38271B,.7f);p.alpha=73;drawCircle(0f,0f,i*2.65f,p)}
        paint(0xFFFFFF);p.alpha=135;drawOval(-21f,-23f,-5f,-14f,p);restore()
    }
    private fun Canvas.meter(f:Float,trapezoid:Boolean){
        if(trapezoid){
            q.reset();q.moveTo(-45f,-27f);q.lineTo(45f,-27f);q.lineTo(23f,27f);q.lineTo(-23f,27f);q.close()
            paint(black,8f);drawPath(q,p);paint(0,shader=glass);drawPath(q,p)
        }else{
            plate(-46f,-29f,46f,30f,9f,0x202023)
            plate(-44f,-27f,44f,27f,8f,0,metal)
            plate(-40f,-24f,40f,24f,6f,0,glass)
        }
        save();translate(0f,18f)
        arc(29f,211f,88f,1f,dark);arc(29f,299f,30f,2.6f,0xB61F12)
        rotate(-59f)
        for(i in 0..24){line(0f,-28f,0f,if(i%4==0)-34f else -31f,if(i%4==0)1.2f else .65f,if(i>=18)0x8D2516 else dark);rotate(118f/24f)}
        restore()
        if(f>=0f){save();translate(0f,18f);rotate(-59f+118f*f);line(0f,3f,0f,-38f,1.6f,0x9E1513);disc(0f,0f,3.6f,dark);restore()}
    }
    fun shutter(c:Canvas,st:ShutterHead.State,push:Float,enabled:Boolean)=with(c){
        save();translate(0f,push*.6f)
        val stop=st==ShutterHead.State.STOP
        val photo=st==ShutterHead.State.PHOTO
        val idle=st==ShutterHead.State.READY
        val lens=when{photo->white;idle||stop->red;else->amber}
        val face=if(!enabled)0x87898A else if(photo)bone else if(idle||stop)0xDD3024 else k.secondary
        disc(0f,0f,49f,black);disc(0f,0f,47.5f,0,metal);disc(0f,0f,43f,black)
        when(k){
            Instrument30.SIGNAL->{knurl(56,43f,0x85857E,4f);lamp(0f,0f,38f,lens)}
            Instrument30.RELAY->{disc(0f,0f,41f,k.case);disc(0f,0f,35f,0,metal);disc(0f,0f,29f,0,lens)}
            Instrument30.ORBIT->{disc(0f,0f,41f,0,porcelain);for(i in 0..3)arc(36f,3f+90*i,84f,8f,if(i%2==0)k.enamel else k.secondary);disc(0f,0f,28f,dark);disc(0f,0f,23f,0,lens)}
            Instrument30.MATRIX->{disc(0f,0f,41f,k.case);plate(-30f,-30f,30f,30f,6f,black);plate(-25f,-26f,25f,24f,4f,face,lens)}
            Instrument30.BRASS->{knurl(60,42f,0x847D6A,6f);disc(0f,0f,33f,0,metal);disc(0f,0f,27f,0,spindle);disc(0f,0f,13f,face)}
            Instrument30.VALVE->{for(i in 0..30){save();rotate(i*360f/31);disc(0f,-38f,2.1f,if(i<24 || stop)k.enamel else 0x704A41);restore()};disc(0f,0f,32f,0,spindle);disc(0f,0f,17f,face)}
        }
        when{stop->plate(-10f,-10f,10f,10f,2.5f,Color.WHITE)
            photo->{paint(dark,2f);drawCircle(0f,0f,9f,p)}
            !idle->word(st.word,0f,0f,12f,35f,dark)
            k==Instrument30.MATRIX->word("REC",0f,0f,15f,38f,Color.WHITE)}
        restore()
    }
    fun wing(c:Canvas,width:Float,height:Float,zoom:Boolean,value:String,amount:Float,down:Boolean,scaleOn:Boolean=true)=with(c){
        if(width<=1 || height<=1)return@with
        save()
        val scale=min(width/110f,height/84f)
        val half=width/scale*.5f
        translate(width*.5f,height*.5f);scale(scale,scale)
        val edge=min(half-2,104f)
        val r=k.radius.toFloat()
        val col=if(k.light)dark else bone
        val lab=if(zoom)"ZOOM" else "EV"
        val f=amount.coerceIn(0f,1f)
        plate(-edge,-39f,edge,40f,r,black)
        plate(-edge+.5f,-39f,edge-.5f,38f,r,tint30(k.case,.27f))
        plate(-edge+1.5f,-37.5f,edge-1.5f,36.5f,r,k.case)
        if(k!=Instrument30.ORBIT){bolt(-edge+6f,-31f);bolt(edge-6f,30f)}
        if(down)translate(0f,1.8f)
        when(k){
            Instrument30.SIGNAL->{
                plate(-edge+4,-33f,edge-4,-18f,1.5f,0xCBC8B5)
                word(if(zoom)"LENS   /   ZOOM" else "LIGHT   /   EV",0f,-26f,10f,edge*1.57f,dark)
                val step=min(32f,edge*.58f)
                for(i in -1..1){
                    val pos=step*i
                    val lit=amount>=0 && (if(i<0) f<0.34f else if(i==0) f in 0.34f..0.66f else f>0.66f)
                    if(!lit) {save();translate(pos,1f);disc(0f,0f,13.8f,0,metal);disc(0f,0f,11.3f,0,spindle);restore()}
                    else lamp(pos,1f,16f,if(i==0)green else if(i<0)white else amber)
                }
                plate(-34f,18f,34f,34f,2f,0x272927);word(value,0f,26f,13f,60f,bone,true)
            }
            Instrument30.RELAY,Instrument30.VALVE->{
                val vu=k==Instrument30.VALVE
                save();translate(if(zoom)-14f else 14f,-7f);scale(.78f,.78f);meter(amount,vu);restore()
                val x=if(zoom)edge-16f else -edge+16f
                save();translate(x,-6f)
                if(!vu)plate(-12f,-26f,12f,23f,10f,0xAC3026)
                if(vu){for(i in 0..19){save();rotate(-135+270f*i/19);disc(0f,-14f,1.25f,if(i<=19*amount)0xFF6732 else 0x5C372F);restore()}}
                knob(f,10.6f);restore()
                word(lab+"   "+value,0f,25f,12.5f,edge*1.63f,if(vu)0xFFD397 else bone,true)
            }
            Instrument30.ORBIT->{
                save();translate(-edge*.42f,0f)
                disc(1.5f,3f,27f,0x52616A);disc(0f,0f,27f,0,porcelain)
                for(i in 0..11)arc(22f,-224f+25*i,21.5f,7f,when{amount<i/12f->0x879BA7;i<8->k.enamel;else->k.secondary})
                disc(0f,0f,16f,dark);disc(0f,0f,13f,0,iris)
                rotate(-135f+f*270f);line(0f,-5f,0f,-14f,2.5f,bone);restore()
                val x=edge*.48f
                word(lab,x,-14f,10f,edge*.7f,dark)
                word(value,x,2f,14f,edge*.76f,0x0A2F42,true)
                if(scaleOn)for(i in 0..6){val l=x+(i-3)*4.5f;plate(l,20-i*1.6f,l+3,23f,.7f,if(i<=amount*6)k.enamel else 0xA5ABA8)}
            }
            Instrument30.MATRIX->{
                save();translate(-edge*.48f,-8f);knob(f,18f);restore()
                word(lab,-edge*.48f,21f,10f,edge*.71f,dark)
                val x=edge*.41f
                plate(x-23,-26f,x+23,25f,2.5f,0x2A231A)
                plate(x-20,-23f,x+20,6f,1.5f,if(zoom)0xFF9675 else 0xFFE471)
                word(value,x,-8f,13f,36f,dark,true)
                for(i in 0..3){val u=x-19+i*10f;plate(u,10f,u+8f,21f,.6f,if(i<=3*amount)0x85E4C4 else 0x65625A)}
            }
            Instrument30.BRASS->{
                save();translate(-edge*.42f,-1f)
                disc(0f,0f,27f,0,metal);disc(0f,0f,25.2f,dark)
                knurl(36,24f,0xCBC1A4,3.6f);knob(f,18f);restore()
                val x=edge*.46f
                word(lab,x,-14f,11f,edge*.73f,accent)
                word(value,x,2.5f,14f,edge*.79f,bone,true)
                if(scaleOn)for(i in -4..4){val t=x+i*3.6f;line(t,15f,t,if(i==0)24f else 20f,if(i==0)1.7f else 1f,if(i==0)accent else bone)}
            }
        }
        if(down){paint(if(k.light)0x244C69 else accent,1.7f);drawRoundRect(-edge+1,-38f,edge-1,38f,r,r,p)}
        restore()
    }
    fun sample(c:Canvas,w:Float,h:Float,state:ShutterHead.State=ShutterHead.State.READY)=with(c){
        val side=(w-h*.81f)/2f
        wing(this,side,h,true,"1.0×",.27f,false)
        save();translate(w-side,0f);wing(this,side,h,false,"+0.3",.58f,false);restore()
        save();translate(w*.5f,h*.5f);val u=min(h*.0077f,w*.0025f);scale(u,u);shutter(this,state,0f,true);restore()
    }
}
