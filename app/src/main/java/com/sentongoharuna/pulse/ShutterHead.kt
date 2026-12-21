package com.sentongoharuna.pulse

import android.graphics.*
import android.view.View
import androidx.core.graphics.ColorUtils

/** A single state display for the two actual recording controls and the settings preview.
 * The hosts still own all recording, accessibility and gesture decisions. */
internal class ShutterHead(look:InterfaceSkin){
    private val skin=look.forCamera()
    enum class State(val word:String){ READY("REC"), PHOTO("PHOTO"), STOP("STOP"), WAIT("WAIT"), SAVING("SAVE") }
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val font=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    private val metal=StudioHardware.metal(skin)
    private fun tint(t:Float)=ColorUtils.blendARGB(metal,if(t<0)Color.BLACK else Color.WHITE,kotlin.math.abs(t))
    private val rim=LinearGradient(0f,-49f,0f,49f,intArrayOf(tint(.72f),tint(.07f),tint(-.61f),tint(-.9f),tint(.2f)),
        floatArrayOf(0f,.2f,.55f,.9f,1f),Shader.TileMode.CLAMP)
    private val top=LinearGradient(-9f,-37f,7f,30f,intArrayOf(tint(.22f),tint(-.17f),tint(-.53f),tint(-.72f)),null,Shader.TileMode.CLAMP)
    private val button=RadialGradient(-8f,-15f,43f,intArrayOf(0xffff8273.toInt(),0xfff1413c.toInt(),0xffc21322.toInt(),0xff690718.toInt()),
        floatArrayOf(0f,.39f,.81f,1f),Shader.TileMode.CLAMP)
    private val ivory=RadialGradient(-9f,-15f,42f,intArrayOf(Color.WHITE,0xffeff4f6.toInt(),0xff9db0c2.toInt()),null,Shader.TileMode.CLAMP)
    private val ready=StudioHardware.accent(skin,skin.accent)
    private val marked=skin.flag("knurl")
    private val label=skin.flag("shutterLegend",!skin.graphite)
    private val custom=skin.deck.takeIf{it.hardware && skin.capFinish=="Interface"}?.let{ConsoleArt(it)}
    private val ceramic=skin.capFinish=="Ceramic"
    private val edgeOnly=ceramic || skin.capFinish=="Graphite"
    private val ceramicFace=RadialGradient(-13f,-22f,56f,intArrayOf(0xff73899e.toInt(),0xff435771.toInt(),
        0xff243344.toInt(),0xff131e2c.toInt(),0xff090e18.toInt()),floatArrayOf(0f,.23f,.5f,.84f,1f),Shader.TileMode.CLAMP)
    private val glaze=LinearGradient(-22f,-27f,-14f,-9f,0x66faffff,0x00d6f2ff,Shader.TileMode.CLAMP)
    private val collar=SweepGradient(0f,0f,intArrayOf(0xff3c5265.toInt(),0xffbfdeef.toInt(),0xff263342.toInt(),
        0xff0c151d.toInt(),0xffb7cddc.toInt(),0xffeaf2fd.toInt(),0xff3c5265.toInt()),null)
    private var fallback30:Pair<InterfaceSkin,ShutterHead>?=null
    private var head30=skin.instrument30?.let{Face30(it)}
    private val standard59=Paint(Paint.ANTI_ALIAS_FLAG)
    private val optical58 by lazy{Optical58()}
    fun draw(v:View,c:Canvas,state:State):Boolean{
        if(Pro59.shutter(v,c,state,standard59))return true
        val live=InterfaceSkin.active(v.context)
        val k=live.instrument30
        if(k==null && Field58.ring(v.context) && !live.spec.has("releaseCap") && live.cameraDepth!="Flat" && live.flag("shutter3d")){
            optical58.draw(v,c,state)
            return true
        }
        if(k!=null && live.cameraDepth!="Flat" && live.flag("shutter3d")){
            val shape=head30?.takeIf{it.k==k} ?: Face30(k).also{head30=it}
            val unit=minOf(v.width.toFloat(),v.height.toFloat(),84*v.resources.displayMetrics.density)/106f
            c.save();c.translate(v.width*.5f,v.height*.5f);c.scale(unit,unit)
            shape.shutter(c,state,if(v.isPressed)3f else 0f,v.isEnabled)
            c.restore()
            return true
        }
        if(skin.instrument30!=null && live.instrument30==null){
            if(fallback30?.first!==live)fallback30=live to ShutterHead(live)
            return fallback30?.second?.draw(v,c,state)==true
        }
        if(!StudioHardware.cameraRaised(v.context,skin) || !skin.flag("shutter3d"))return false
        val d=v.resources.displayMetrics.density
        val size=minOf(v.width.toFloat(),v.height.toFloat(),84*d)
        val edge=CameraControlInk.edge(v)
        render(c,v.width*.5f,v.height*.5f,size*.47f,state,v.isPressed,v.isEnabled,if(edge==ControlOutline.DARK)edge.ink else 0xff101318.toInt(),edge.widthDp*d,CameraPreviewStyle.accent(v.context))
        return true
    }
    fun render(c:Canvas,x:Float,y:Float,radius:Float,state:State,pressed:Boolean,enabled:Boolean,
               outline:Int=Color.BLACK,weight:Float=1f,readyColour:Int=ready){
        if(radius<2f)return
        val push=if(pressed && skin.flag("travel3d"))1.5f+skin.depth else 0f
        val signal=when(state){
            State.STOP->0xffff453d.toInt()
            State.PHOTO->Color.WHITE
            State.WAIT,State.SAVING->0xffffbc56.toInt()
            else->readyColour
        }
        val lamp=if(enabled || state==State.SAVING)signal else 0xff9aa8b0.toInt()
        val unit=radius/50f
        c.save()
        c.translate(x,y);c.scale(unit,unit)
        if(skin.instrument30!=null){head30?.shutter(c,state,push,enabled);c.restore();return}
        if(custom!=null){
            custom.shutter(c,state,lamp,push,enabled,label,marked)
            c.restore()
            return
        }
        fun paint(color:Int,shader:Shader?=null,width:Float=0f){
            ink.shader=shader;ink.color=color;ink.strokeWidth=width
            ink.style=if(width>0f)Paint.Style.STROKE else Paint.Style.FILL
        }
        fun disc(r:Float,color:Int,shader:Shader?=null){paint(color,shader);c.drawCircle(0f,0f,r,ink)}
        fun band(r:Float,color:Int,t:Float){paint(color,null,t);c.drawCircle(0f,0f,r,ink)}
        band(49.1f,outline,minOf(3f,weight/unit+1.25f))
        disc(48.5f,Color.WHITE,if(ceramic)collar else rim)
        disc(46.3f,0xff070c12.toInt())
        if(marked){
            c.save()
            repeat(48){i->
                val major=i%6==0
                paint(if(major)0xffeff5fc.toInt() else 0xff6c7c8e.toInt(),null,if(major)1.55f else .85f)
                c.drawLine(0f,-45f,0f,if(major)-41.4f else -43f,ink);c.rotate(7.5f)
            }
            c.restore()
        }
        if(edgeOnly){
            // Continuous signal ring, a deep socket and a single moving graphite cap.
            band(39.7f,0xff01060b.toInt(),7.1f)
            band(39.7f,lamp,3.7f)
            disc(36f,0xff101012.toInt())
            c.save()
            c.translate(0f,push-2f)
            if(ceramic){
                disc(33.7f,Color.WHITE,collar)
                disc(32.6f,Color.WHITE,ceramicFace)
                band(29.6f,0x3d96b2cc,1f)
                if(skin.glaze && push==0f){
                    paint(0xffffffff.toInt(),glaze)
                    c.drawOval(-22f,-27f,13f,-11.5f,ink)
                    paint(0x91ffffff.toInt(),null,1.5f)
                    c.drawArc(-29f,-29f,29f,29f,215f,51f,false,ink)
                }
                paint(0x66000715,null,1.7f)
                c.drawArc(-30f,-30f,30f,30f,19f,127f,false,ink)
            }else disc(32.6f,Color.WHITE,top)
            paint(0x98ffffff.toInt(),null,1.15f)
            c.drawArc(-31.9f,-31.9f,31.9f,31.9f,200f,128f,false,ink)
            if(label)c.translate(0f,-4f)
            when(state){
                State.READY->{
                    if(ceramic){
                        disc(10.5f,0xff09121d.toInt())
                        disc(8.6f,if(enabled)0xffff3e44.toInt() else lamp)
                        if(enabled && skin.glaze){paint(0x98ffffff.toInt());c.drawOval(-5f,-6f,2f,-3f,ink)}
                    }else disc(7.1f,if(enabled)0xffff3535.toInt() else lamp)
                }
                State.STOP->{paint(Color.WHITE);c.drawRoundRect(-8f,-8f,8f,8f,2.4f,2.4f,ink)}
                State.PHOTO->{disc(12f,lamp);disc(8f,0xff303134.toInt());disc(4f,lamp)}
                State.WAIT,State.SAVING->{
                    paint(lamp,null,3.8f)
                    c.drawArc(-12f,-12f,12f,12f,-90f,if(state==State.SAVING)300f else 180f,false,ink)
                    c.drawLine(0f,-7f,0f,0f,ink);c.drawLine(0f,0f,5f,4f,ink)
                }
            }
            c.restore()
        }else{
            band(39.7f,0xff263342.toInt(),2.9f)
            paint(lamp,null,2.35f);ink.strokeCap=Paint.Cap.ROUND
            c.drawArc(-39.7f,-39.7f,39.7f,39.7f,123f,294f,false,ink)
            ink.strokeCap=Paint.Cap.BUTT
            disc(36.5f,0xff02060b.toInt())
            c.save()
            c.translate(0f,push-2.6f)
            disc(34f,Color.WHITE,top)
            paint(0x9ad3e9ff.toInt(),null,1.3f)
            c.drawArc(-33.4f,-33.4f,33.4f,33.4f,197f,129f,false,ink)
            c.translate(0f,if(label)-4f else 0f)
            disc(25f,0xff070a10.toInt())
            when(state){
                State.READY,State.PHOTO->{
                    val photo=state==State.PHOTO
                    disc(22.7f,Color.WHITE,if(photo)ivory else button)
                    if(photo){band(13.3f,tint(-.35f),1.45f);disc(9.5f,tint(.3f));disc(6f,tint(-.65f))}
                    paint(0x9fffffff.toInt(),null,1.45f)
                    c.drawArc(-21f,-21f,21f,21f,208f,93f,false,ink)
                }
                State.STOP->{
                    disc(22f,Color.WHITE,button)
                    paint(Color.WHITE);c.drawRoundRect(-10.8f,-10.8f,10.8f,10.8f,2.6f,2.6f,ink)
                }
                State.WAIT,State.SAVING->{
                    paint(lamp,null,3.8f);ink.strokeCap=Paint.Cap.ROUND
                    c.drawArc(-14f,-14f,14f,14f,-90f,if(state==State.SAVING)300f else 205f,false,ink)
                    c.drawLine(0f,-8f,0f,1f,ink);c.drawLine(0f,1f,5f,4f,ink)
                    ink.strokeCap=Paint.Cap.BUTT
                }
            }
            c.restore()
        }
        if(label){
            paint(0xff080e15.toInt());c.drawRoundRect(-22f,24.7f,22f,39.5f,6f,6f,ink)
            paint(if(state==State.WAIT || state==State.SAVING)lamp else Color.WHITE)
            ink.typeface=font;ink.textSize=11.5f;ink.textAlign=Paint.Align.CENTER
            c.drawText(state.word,0f,36.2f,ink)
        }
        c.restore()
    }
}
