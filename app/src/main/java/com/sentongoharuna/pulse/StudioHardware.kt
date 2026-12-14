package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.widget.TextView
import androidx.core.graphics.ColorUtils

/** A single light source above the instrument. A moving surface stays inside its own bounds.
 * The first layer of the ripple still owns the exact ring and the operator's chosen fill. */
internal object StudioHardware {
    enum class Part { KEY, MODE, PANEL, READOUT, TAB, FINDER, MAIN }
    fun on(s:InterfaceSkin)=s.depth>0 && s.flag("hardware")
    fun cameraRaised(context:android.content.Context,skin:InterfaceSkin)=
        on(skin) && (skin.cameraDepth=="3D" || SwitchDesign.raised(context))
    fun accent(s:InterfaceSkin,base:Int)=when(s.string("pilot","Follow theme")){
        "Lime"->0xffc3f456.toInt()
        "Amber"->0xffffc14a.toInt()
        "Ice"->0xff87dcff.toInt()
        else->if(s.graphite)s.accent else base
    }
    fun metal(s:InterfaceSkin)=when(Relief.coat(s)){
        "Graphite"->0xff595a5e.toInt()
        "Brass"->0xffc19252.toInt()
        "Titanium"->0xff92a8b7.toInt()
        else->0xff556477.toInt()
    }
    fun part(v:View,role:StudioCardStyle.Role?)=when {
        v.tag=="du_primary_action"->Part.MAIN
        v.tag=="studio_section_tab"->Part.TAB
        role==StudioCardStyle.Role.CAMERA->Part.MODE
        role==StudioCardStyle.Role.READOUT->Part.READOUT
        role==StudioCardStyle.Role.CONSOLE || (!v.isClickable && v !is TextView)->Part.PANEL
        else->Part.KEY
    }
    fun layer(v:View,ripple:RippleDrawable,accent:Int,part:Part,round:Float,
              inset:Int,selected:Boolean=false,skin:InterfaceSkin=InterfaceSkin.active(v.context)):Boolean {
        if(part==Part.FINDER){
            if(!cameraRaised(v.context,skin))return false
        }else if(!on(skin) || !SwitchDesign.raised(v.context))return false
        val key=when(part){
            Part.PANEL,Part.READOUT->"shells"
            Part.FINDER->"cameraKeys"
            Part.TAB->"tabDepth"
            else->"keyDepth"
        }
        if(!skin.flag(key) || (part==Part.TAB && skin.tab!="Key"))return false
        val d=v.resources.displayMetrics.density
        // Only touchable keys receive a filled face. Meter and overlay bounds stay clear.
        val surface=if(part==Part.FINDER && (v.isClickable || v is android.widget.Button) && (skin.graphite || skin.cameraDepth=="3D"))Part.KEY else part
        val face=plate(skin,surface,d,round,accent,selected)
        val index=ripple.addLayer(face)
        ripple.setLayerInset(index,inset,inset,inset,inset)
        return true
    }
    fun plate(s:InterfaceSkin,part:Part,d:Float,round:Float,hue:Int,selected:Boolean=false)=
        KeyPlate(PlateSpec(part,d,round,s.depth,metal(s),accent(s,hue),selected,s.flag("pilots"),s.flag("travel3d")))
}

internal class PlateSpec(val part:StudioHardware.Part,val d:Float,val radius:Float,val depth:Int,
                         val metal:Int,val accent:Int,val lit:Boolean,val lamps:Boolean,val travel:Boolean)
    :Drawable.ConstantState(){
    override fun newDrawable():Drawable=KeyPlate(this)
    override fun getChangingConfigurations()=0
}

/** Cached shaders, no bitmap shadows and no animation loop. */
internal class KeyPlate(private val spec:PlateSpec):Drawable(){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val r=RectF()
    private val d=spec.d
    private val part=spec.part
    private val panel=part==StudioHardware.Part.PANEL || part==StudioHardware.Part.READOUT
    private val graphite=spec.metal==0xff595a5e.toInt()
    private val glass=part==StudioHardware.Part.FINDER
    private var down=false
    private var latched=spec.lit
    private var focused=false
    private var enabled=true
    private var opacity=255
    private var cap:Shader?=null
    private var edge:Shader?=null
    private var inset:Shader?=null
    private var depth=0f
    override fun getConstantState()=spec
    override fun isStateful()=true
    override fun onStateChange(s:IntArray):Boolean {
        val push=android.R.attr.state_pressed in s && spec.travel
        val picked=spec.lit || android.R.attr.state_selected in s || android.R.attr.state_checked in s ||
            android.R.attr.state_activated in s
        val focus=android.R.attr.state_focused in s
        val active=android.R.attr.state_enabled in s
        if(down==push && latched==picked && focused==focus && enabled==active)return false
        down=push;latched=picked;focused=focus;enabled=active
        invalidateSelf()
        return true
    }
    override fun onBoundsChange(b:Rect){
        if(b.isEmpty)return
        val h=b.height().toFloat()
        val top=b.top.toFloat()
        val k=spec.depth
        depth=minOf(h*.13f,d*(.8f+1.05f*k)*(if(panel).67f else 1f))
        fun metal(a:Int)=ColorUtils.setAlphaComponent(spec.metal,a.coerceIn(0,255))
        fun gradient(colors:IntArray,stops:FloatArray)=LinearGradient(0f,top,0f,top+h,colors,stops,Shader.TileMode.CLAMP)
        val factor=if(panel) .25f else if(glass).18f else .74f+.12f*k
        if(!graphite || glass)cap=gradient(intArrayOf(metal((202*factor).toInt()),metal((134*factor).toInt()),
            metal((78*factor).toInt()),if(panel || glass)0x09000000 else 0x42000000,
            if(panel || glass)0x14000000 else 0x78000000),
            floatArrayOf(0f,.135f,.47f,.82f,1f))
        else{
            cap=if(panel)gradient(intArrayOf(0x35ffffff,0x08ffffff,0x06000000,0x37000000),
                floatArrayOf(0f,.06f,.67f,1f))
            else gradient(intArrayOf(0xff6c6d70.toInt(),0xff4a4b4f.toInt(),0xff37383c.toInt(),
                0xff2c2d30.toInt(),0xff202124.toInt()),floatArrayOf(0f,.12f,.45f,.84f,1f))
        }
        edge=gradient(intArrayOf(0xa8ffffff.toInt(),0x4483a1b5,0x38050e17,0xbf01060d.toInt()),
            floatArrayOf(0f,.21f,.62f,1f))
        inset=gradient(intArrayOf(0xb0000208.toInt(),0x3b000618,0x11000911,0x3f9ebfd3),
            floatArrayOf(0f,.17f,.8f,1f))
    }
    override fun draw(c:Canvas){
        val b=bounds
        if(b.width()<d*6 || b.height()<d*6 || opacity==0)return
        val alpha=if(enabled)opacity else opacity*42/100
        val radius=spec.radius.coerceIn(0f,minOf(b.width(),b.height())*.5f)
        val lip=maxOf(1f,.8f*d)
        val active=latched && enabled
        fun fill(color:Int,shader:Shader?=null){
            p.style=Paint.Style.FILL;p.shader=shader;p.color=color;p.alpha=Color.alpha(color)*alpha/255
        }
        fun box(rad:Float){val n=rad.coerceAtLeast(0f);c.drawRoundRect(r,n,n,p)}
        fun line(color:Int,weight:Float,shader:Shader?=null){
            fill(color,shader);p.style=Paint.Style.STROKE;p.strokeWidth=weight
        }
        r.set(b)
        // The finder has a hollow centre. Nothing is drawn across the live image.
        if(glass){
            r.inset(lip,lip)
            line(0xc2000000.toInt(),lip*2f);box(radius-lip)
            line(if(down || active)spec.accent else Color.WHITE,lip,if(down || active)null else edge)
            box(radius-lip*1.7f)
            return
        }
        val recessed=part==StudioHardware.Part.READOUT
        val pressed=down || recessed
        val shift=if(pressed)depth*.81f else if(active)depth*.34f else 0f
        val baseHeight=if(pressed)depth*.08f else if(active)depth*.55f else depth
        // The lower foot and the top recess are separate from the floating cap.
        if(!panel){
            fill(if(graphite)0xff0d0d0f.toInt() else if(down)0x9b000309.toInt() else 0x56000811);box(radius)
            r.top+=lip*.45f+shift;r.bottom-=baseHeight
            r.left+=lip;r.right-=lip
        }else r.inset(lip*.52f,lip*.52f)
        if(pressed && graphite){fill(0xff252629.toInt());box(radius-lip)}
        fill(Color.WHITE,if(pressed)inset else cap);box(radius-lip)
        if(active && !panel && !graphite){
            fill(ColorUtils.setAlphaComponent(spec.accent,30));box(radius-lip)
        }
        line(if(panel)0x84ffffff.toInt() else Color.WHITE,lip,if(pressed)null else edge)
        if(pressed)p.color=0x79000000
        box(radius-lip)
        if(focused || (active && !panel && (!graphite || !spec.lamps || r.width()<=40*d || r.height()<=25*d))){
            line(ColorUtils.setAlphaComponent(spec.accent,if(focused)255 else 150),if(focused)lip*1.9f else lip)
            box(radius-lip)
        }
        if(spec.lamps && !panel && enabled && (active || part==StudioHardware.Part.MODE ||
                part==StudioHardware.Part.MAIN) && r.width()>40*d && r.height()>25*d){
            val mid=r.centerX()
            val half=minOf(r.width()*.115f,d*9f)
            val y=r.bottom-d*(if(graphite)3.7f else 2.9f)
            p.strokeCap=Paint.Cap.ROUND
            if(graphite && (active || part==StudioHardware.Part.MAIN)){
                line(ColorUtils.setAlphaComponent(spec.accent,33),6f*d);c.drawLine(mid-half,y,mid+half,y,p)
            }
            line(0xe0000204.toInt(),3.4f*d);c.drawLine(mid-half,y,mid+half,y,p)
            line(if(active || part==StudioHardware.Part.MAIN)spec.accent else 0xff77797e.toInt(),(if(graphite)2.6f else 1.8f)*d)
            c.drawLine(mid-half,y,mid+half,y,p)
            p.strokeCap=Paint.Cap.BUTT
        }
        p.shader=null
    }
    override fun setAlpha(alpha:Int){if(alpha!=opacity){opacity=alpha;invalidateSelf()}}
    override fun getAlpha()=opacity
    override fun setColorFilter(f:ColorFilter?){p.colorFilter=f;invalidateSelf()}
    @Deprecated("Drawable opacity") override fun getOpacity()=PixelFormat.TRANSLUCENT
}

/** A fixed workflow position, independent of the number of visible tools in a section. */
internal class StageIndex(private val number:Int,private val hue:Int):Drawable(){
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        typeface=Typeface.create("monospace",Typeface.BOLD);textSize=12.5f;textAlign=Paint.Align.CENTER
    }
    private val value=number.toString().padStart(2,'0')
    private val trim=LinearGradient(0f,0f,0f,24f,0xff050b12.toInt(),0xff627684.toInt(),Shader.TileMode.CLAMP)
    override fun draw(c:Canvas){
        c.save();c.translate(bounds.left.toFloat(),bounds.top.toFloat())
        c.scale(bounds.width()/36f,bounds.height()/24f)
        ink.shader=trim;ink.color=Color.WHITE
        c.drawRoundRect(0f,0f,36f,24f,7f,7f,ink)
        ink.shader=null;ink.color=0xff07111c.toInt()
        c.drawRoundRect(1f,1f,35f,22.6f,6f,6f,ink)
        ink.color=hue
        c.drawRoundRect(5f,7f,7f,17f,1f,1f,ink)
        c.drawText(value,20.5f,16f,ink)
        c.restore()
    }
    override fun setAlpha(alpha:Int){ink.alpha=alpha;invalidateSelf()}
    override fun setColorFilter(filter:ColorFilter?){ink.colorFilter=filter;invalidateSelf()}
    @Deprecated("Drawable opacity") override fun getOpacity()=PixelFormat.TRANSLUCENT
}
