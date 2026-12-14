package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

private val lensColors = intArrayOf(
    Color.rgb(91,224,255), Color.rgb(255,117,131), Color.rgb(197,160,255),
    Color.rgb(77,234,179), Color.rgb(255,199,106)
)
internal fun studioBaseTint(page:DevelopUgandaCameraPage) = lensColors[page.ordinal]
internal fun studioTint(page:DevelopUgandaCameraPage) = DevelopUgandaFivemods8Theme.modeAccent(page,lensColors[page.ordinal])
internal fun studioName(page:DevelopUgandaCameraPage) = when(page) {
    DevelopUgandaCameraPage.TIKTOK -> "TikTok"
    else -> page.name.lowercase(java.util.Locale.US).replaceFirstChar { it.uppercase() }
}

/** An optical dial for the selected profile. All numbers are saved requests, never sensor readings. */
internal class StudioOptics(context:Context): View(context) {
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val shape=Path()
    private val d=resources.displayMetrics.density
    private val style=InterfaceSkin.active(context)
    private val console=style.deck.takeIf{it.hardware}?.let{ConsoleArt(it)}
    private val base=ColorUtils.blendARGB(style.page,Color.BLACK,.19f)
    private var current=DevelopUgandaModeProfiles.selected(context).page
    private var setup=Clarity.cameraStyle(context,current)
    private var tint=studioTint(current)
    private val dimensional=StudioHardware.on(style) && style.flag("shells") && SwitchDesign.raised(context)
    private val barrel=SweepGradient(0f,0f,intArrayOf(0xff1c2637.toInt(),0xff7f91a1.toInt(),
        0xff253142.toInt(),0xff04080e.toInt(),0xff8b9aab.toInt(),0xffe2edf7.toInt(),
        0xff435465.toInt(),0xff1c2637.toInt()),null)
    private val glass=RadialGradient(-12f,-14f,54f,intArrayOf(0x7cace1ff,0x240d4873,
        0x95110f24.toInt(),0xdd040714.toInt()),floatArrayOf(0f,.42f,.76f,1f),Shader.TileMode.CLAMP)
    private val lensRim=RadialGradient(0f,0f,100f,intArrayOf(0xff070c14.toInt(),0xff131d2a.toInt(),
        0xff4b5b72.toInt(),0xff192432.toInt(),0xff0d131d.toInt()),floatArrayOf(0f,.8f,.89f,.963f,1f),Shader.TileMode.CLAMP)
    private var spin:ValueAnimator?=null
    private var angle=0f
    private var detail=""
    private var rate=""
    private val medium=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    init {
        tag="studio_optics"
        importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES
        update(current)
    }
    fun update(page:DevelopUgandaCameraPage) {
        val was=current
        current=page
        setup=Clarity.cameraStyle(context,page)
        tint=studioTint(page)
        detail=if(setup.applies) "Clarity   /   "+setup.zoom+"× loupe" else "Clarity   /   Original"
        rate=if(setup.richer) "Rate boost   +"+setup.boost+"%" else "Standard bitrate"
        contentDescription=studioName(page)+" camera. "+detail+". "+rate+". Open camera controls."
        if(was!=page && isShown && StudioCardStyle.motion(context)) {
            spin?.cancel()
            spin=ValueAnimator.ofFloat(-28f,0f).apply {
                duration=360L
                addUpdateListener { angle=it.animatedValue as Float; invalidate() }
                start()
            }
        }
        invalidate()
    }
    override fun onDetachedFromWindow() { spin?.cancel(); spin=null; super.onDetachedFromWindow() }
    override fun onMeasure(w:Int,h:Int) {
        val extra=(resources.configuration.fontScale-1f).coerceIn(0f,.55f)
        val face=when(style.deck){
            ConsoleStyle.LINES->51
            ConsoleStyle.SAMPLER->96
            ConsoleStyle.TAPE->94
            ConsoleStyle.MIXER->70
            ConsoleStyle.DASH->88
            else->118
        }
        setMeasuredDimension(MeasureSpec.getSize(w),resolveSize(((face+extra*64)*d).roundToInt(),h))
    }
    override fun onDraw(canvas:Canvas) {
        val w=width.toFloat()
        val h=height.toFloat()
        if(w<1f || h<1f) return
        if(style.basicLines) {
            pen.style=Paint.Style.FILL
            pen.color=style.ink
            pen.typeface=medium
            pen.textAlign=Paint.Align.LEFT
            pen.textSize=18*d
            canvas.drawText(studioName(current),6*d,h*.415f,pen)
            pen.color=style.accent
            pen.textSize=11*d;pen.typeface=Typeface.MONOSPACE
            pen.textAlign=Paint.Align.RIGHT
            canvas.drawText("0"+(current.ordinal+1)+" / 05",w-6*d,h*.40f,pen)
            pen.textAlign=Paint.Align.LEFT
            pen.color=style.ink;pen.typeface=Typeface.DEFAULT
            val caption=detail+"     ·     "+rate
            pen.textSize=13*d
            pen.textSize*=minOf(1f,(w-12*d).coerceAtLeast(1f)/pen.measureText(caption))
            canvas.drawText(caption,6*d,h*.86f,pen)
            return
        }
        if(console!=null && dimensional){
            console.display(canvas,w,h,d,current,detail,rate,angle,tint)
            return
        }
        val rad=minOf(h*.465f,w*.185f)
        val cx=w-rad-10*d
        val cy=h*.5f
        fun mix(v:Float)=ColorUtils.blendARGB(base,tint,v)
        pen.style=Paint.Style.FILL
        pen.color=base
        canvas.drawRoundRect(0f,0f,w,h,16*d,16*d,pen)
        if(style.grid) {
            canvas.save()
            canvas.clipRect(9*d,8*d,w-9*d,h-8*d)
            pen.strokeWidth=.65f*d
            pen.color=ColorUtils.setAlphaComponent(tint,23)
            val gap=style.n("pitch",16,10,28)*d
            var gx=10*d
            while(gx<w) {canvas.drawLine(gx,0f,gx,h,pen);gx+=gap}
            var gy=9*d
            while(gy<h) {canvas.drawLine(0f,gy,w,gy,pen);gy+=gap}
            pen.color=ColorUtils.setAlphaComponent(tint,150)
            pen.strokeWidth=1.2f*d
            for(i in 0..3) {
                val right=i%2==1; val bottom=i>1
                val x=if(right)w-10*d else 10*d
                val y=if(bottom)h-9*d else 9*d
                canvas.drawLine(x,y,x+(if(right)-7 else 7)*d,y,pen)
                canvas.drawLine(x,y,x,y+(if(bottom)-7 else 7)*d,pen)
            }
            canvas.restore()
        }
        fun label(value:String,sp:Float,y:Float,ink:Int,font:Typeface) {
            pen.typeface=font; pen.color=ink
            pen.textSize=sp*d*resources.configuration.fontScale.coerceIn(.9f,1.45f)
            val max=(cx-rad-24*d).coerceAtLeast(1f)
            val length=pen.measureText(value)
            if(length>max) pen.textSize*=max/length
            canvas.drawText(value,14*d,h*y,pen)
        }
        label("CAMERA   0"+(current.ordinal+1)+" / 05",11f,.197f,tint,Typeface.MONOSPACE)
        label(studioName(current),28f,.472f,style.ink,style.font(true))
        label(detail,13f,.69f,Color.rgb(225,239,255),medium)
        label(rate,12f,.864f,Color.rgb(178,205,228),Typeface.DEFAULT)
        canvas.save()
        canvas.translate(cx,cy)
        canvas.scale(rad/100f,rad/100f)
        fun disc(r:Float,c:Int) { pen.color=c;pen.style=Paint.Style.FILL;canvas.drawCircle(0f,0f,r,pen) }
        fun ring(r:Float,c:Int,b:Float) { pen.color=c;pen.strokeWidth=b;pen.style=Paint.Style.STROKE;canvas.drawCircle(0f,0f,r,pen) }
        disc(98f,base)
        if(dimensional){
            if(style.ceramic){pen.shader=lensRim;disc(98f,Color.WHITE);pen.shader=null}
            pen.shader=barrel;ring(96.5f,Color.WHITE,6f);ring(80f,Color.WHITE,5f);pen.shader=null
            ring(93f,Color.BLACK,2f)
        }else ring(98f,mix(.57f),1.5f)
        for(i in 0 until 60) {
            val major=i%5==0
            pen.strokeWidth=if(major)2.6f else 1.3f
            pen.color=if(major) tint else mix(.45f)
            canvas.drawLine(0f,-94f,0f,if(major) -85f else -90f,pen)
            canvas.rotate(6f)
        }
        ring(80f,mix(.28f),2f)
        canvas.save()
        canvas.rotate(angle+current.ordinal*9f)
        pen.style=Paint.Style.FILL
        // Ten overlapping iris segments, bounded by a machined outer ring.
        repeat(10) { i ->
            shape.rewind()
            shape.moveTo(0f,-77f)
            shape.quadTo(24f,-78f,45.25f,-62.3f)
            shape.lineTo(39f,-3f)
            shape.lineTo(30f,-26f)
            shape.close()
            pen.color=mix(listOf(.67f,.51f,.38f,.30f,.26f,.35f,.46f,.58f,.81f,.94f)[i])
            canvas.drawPath(shape,pen)
            pen.color=mix(.17f);pen.strokeWidth=1.25f
            canvas.drawLine(0f,-77f,30f,-26f,pen)
            canvas.rotate(36f)
        }
        canvas.restore()
        if(dimensional && style.ceramic){
            ring(74f,0x5b07101d,6f)
            ring(48f,0x68050b16,5f)
            if(style.glaze){
                pen.style=Paint.Style.STROKE;pen.strokeWidth=2f;pen.color=0x95f1faff.toInt()
                canvas.drawArc(-91f,-91f,91f,91f,200f,55f,false,pen)
            }
        }
        ring(45f,mix(.22f),2f)
        disc(40f,base)
        disc(35f,mix(.25f))
        disc(30f,mix(.08f))
        pen.color=mix(.52f)
        canvas.drawArc(-28f,-28f,28f,28f,192f,93f,false,pen)
        pen.color=mix(.34f)
        canvas.drawArc(-27f,-27f,27f,27f,8f,85f,false,pen)
        disc(20f,mix(.19f))
        ring(37f,tint,1.7f)
        disc(13f,Color.rgb(4,12,26))
        if(dimensional){
            pen.shader=glass;disc(36.8f,Color.WHITE);pen.shader=null
            pen.shader=barrel;ring(42f,Color.WHITE,3.4f);pen.shader=null
            ring(34f,mix(.65f),1.2f);pen.style=Paint.Style.FILL
        }
        pen.color=Color.argb(205,238,255,255)
        canvas.drawCircle(-11f,-14f,5f,pen)
        canvas.drawCircle(-2f,-20f,2f,pen)
        canvas.restore()
    }
}

/** Line icons share one 24-unit grid and keep the native text and accessibility target. */
internal class StudioMark(private val kind:String,private val tint:Int):Drawable(){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color=tint; style=Paint.Style.STROKE; strokeWidth=1.8f
        strokeJoin=Paint.Join.ROUND; strokeCap=Paint.Cap.ROUND
    }
    override fun draw(c:Canvas) {
        c.save()
        c.translate(bounds.left.toFloat(),bounds.top.toFloat())
        c.scale(bounds.width()/24f,bounds.height()/24f)
        fun line(x:Int,y:Int,x2:Int,y2:Int)=c.drawLine(x.toFloat(),y.toFloat(),x2.toFloat(),y2.toFloat(),pen)
        fun box(x:Int,y:Int,w:Int,h:Int)=c.drawRoundRect(x.toFloat(),y.toFloat(),w.toFloat(),h.toFloat(),2f,2f,pen)
        fun dot(x:Int,y:Int,r:Float)=c.drawCircle(x.toFloat(),y.toFloat(),r,pen)
        when(kind){
            "MAIN" -> { box(2,6,22,20); dot(12,13,4f);line(8,3,16,3) }
            "LIVE" -> { dot(12,12,2f);repeat(2) {
                c.drawArc(5f,5f,19f,19f,-48f,96f,false,pen)
                c.drawArc(1f,1f,23f,23f,-42f,84f,false,pen);c.rotate(180f,12f,12f)
            } }
            "TIKTOK" -> { box(5,2,19,22);line(10,8,15,12);line(15,12,10,16);line(10,16,10,8) }
            "STATUS" -> { c.drawArc(3f,3f,21f,21f,-65f,252f,false,pen);c.drawArc(3f,3f,21f,21f,207f,47f,false,pen);line(12,7,12,12);line(12,12,16,14) }
            "INTERVIEW" -> { box(9,2,15,14);c.drawArc(5f,4f,19f,18f,0f,180f,false,pen);line(12,18,12,22);line(9,22,15,22) }
            "finder" -> { dot(10,10,7f);line(15,15,22,22) }
            "clarity" -> { dot(10,10,7f);line(15,15,22,22);line(7,10,13,10);line(10,7,10,13) }
            "resolution" -> { box(2,4,22,20);line(6,12,6,8);line(6,8,10,8);line(14,16,18,16);line(18,16,18,12) }
            "composition" -> { box(2,3,22,21);for(i in listOf(9,15)){line(2,i,22,i);line(i,3,i,21)} }
            "shot_match" -> { box(2,5,10,19);box(14,5,22,19);line(12,2,12,22) }
            "frame_check" -> { box(2,4,22,20);line(7,16,7,12);line(12,16,12,8);line(17,16,17,10) }
            "spot" -> {dot(12,8,5f);dot(8,15,5f);dot(16,15,5f)}
            "tools" -> {for(x in listOf(3,14))for(y in listOf(3,14))box(x,y,x+7,y+7)}
            "workflow" -> {dot(5,6,3f);dot(19,18,3f);line(8,6,17,6);c.drawArc(14f,6f,20f,12f,-90f,180f,false,pen);line(17,12,7,12);c.drawArc(4f,12f,10f,18f,90f,180f,false,pen);line(7,18,16,18)}
            "back_step","next_step" -> {
                if(kind=="next_step")c.rotate(180f,12f,12f)
                for(x in listOf(2,12)){line(x,12,x+9,5);line(x+9,5,x+9,19);line(x+9,19,x,12)}
            }
            "pause" -> {line(8,5,8,19);line(16,5,16,19)}
            "mark" -> {line(6,3,18,3);line(18,3,18,21);line(18,21,12,16);line(12,16,6,21);line(6,21,6,3)}
            "review" -> {dot(12,12,10f);line(10,8,16,12);line(16,12,10,16);line(10,16,10,8)}
            else -> {for(i in listOf(5,12,19)){val j=if(i==12) 15 else 8;line(2,i,j-2,i);dot(j,i,2f);line(j+2,i,22,i)}}
        }
        c.restore()
    }
    override fun setAlpha(alpha:Int) { pen.alpha=alpha }
    override fun setColorFilter(filter:ColorFilter?) { pen.colorFilter=filter }
    @Deprecated("Drawable opacity") override fun getOpacity()=PixelFormat.TRANSLUCENT
}
internal fun TextView.studioMark(key:String,tint:Int,above:Boolean=false) {
    val d=resources.displayMetrics.density
    val skin=InterfaceSkin.active(context)
    if(skin.tintIcons=="Labels") { setCompoundDrawablesRelative(null,null,null,null);return }
    val size=(d*(skin.iconSize-if(above)1 else 0)).roundToInt()
    val ink=when(skin.tintIcons) { "White" -> skin.ink; "Accent" -> skin.accent; else -> tint }
    val icon=StudioMark(key,ink).apply { setBounds(0,0,size,size) }
    compoundDrawablePadding=((if(above) 4 else 9)*d).roundToInt()
    if(above) setCompoundDrawablesRelative(null,icon,null,null)
    else setCompoundDrawablesRelative(icon,null,null,null)
}
