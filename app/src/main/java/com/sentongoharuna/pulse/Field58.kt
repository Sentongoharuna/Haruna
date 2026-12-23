package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.View
import java.util.Locale

internal object Field58{
    private val ring=java.util.WeakHashMap<Context,Boolean>()
    fun remember(c:Context,p:Cam19){ring[c]=on(c,p,"dial")}
    fun ring(c:Context)=ring[c]==true
    val cameras=DevelopUgandaCameraPage.entries
    val names=listOf("Main","Live","TikTok","Status","Interview")
    val steps=ProductionPath56.stages
    val colours=intArrayOf(0xff74e4ff.toInt(),0xff68ecc1.toInt(),0xffcbacff.toInt(),0xffffc075.toInt(),0xff99baff.toInt())
    val themes=listOf("Camera colour","Glacier","Mint","Orchid","Amber","Cobalt")
    val actions=listOf(ShootMode.VIDEO,ShootMode.PHOTO,ShootMode.PRO_VIDEO,ShootMode.PRO_PHOTO,ShootMode.EXPERT_VIDEO,ShootMode.EXPERT_PHOTO)
    const val bg=0xff060e19.toInt()
    const val panel=0xff0e2032.toInt()
    const val edge=0xff4f6980.toInt()
    const val muted=0xffb6c9db.toInt()
    const val sky=0xff79dcff.toInt()
    const val amber=0xffffc075.toInt()
    val white=0xfff4f9ff.toInt()
    val mono=Typeface.create("monospace",Typeface.NORMAL)
    fun alpha(t:Int,a:Int)=(t and 0x00ffffff) or (a shl 24)
    fun face(c:Context,ink:Int,radius:Int=18,highlight:Boolean=false)=GradientDrawable(
        GradientDrawable.Orientation.TL_BR,intArrayOf(if(highlight)Color.rgb(Color.red(ink)/5,Color.green(ink)/4,Color.blue(ink)/3) else 0xff162a3f.toInt(),0xff0b1828.toInt(),0xff081422.toInt())
    ).apply{
        cornerRadius=c.px15(radius).toFloat()
        setStroke((c.resources.displayMetrics.density*.62f).toInt().coerceAtLeast(1),if(highlight)ink else edge)
        if(Glass93.on(c))Glass93.tint(c,this,radius,if(highlight)ink else null,highlight)
    }
    fun pref(p:Cam19?)="field58."+(p?.name?:"default")+"."
    fun on(c:Context,p:Cam19?,key:String,initial:Boolean=true):Boolean{
        val s=WorkflowSetup.prefs(c)
        return s.getBoolean(pref(p)+key,s.getBoolean(pref(null)+key,initial))
    }
    fun index(c:Context,p:Cam19?,key:String,count:Int):Int{
        val s=WorkflowSetup.prefs(c)
        return s.getInt(pref(p)+key,s.getInt(pref(null)+key,0)).coerceIn(0,count-1)
    }
    fun colour(c:Context,p:Cam19)=colour(WorkflowSetup.prefs(c),p)
    fun colour(prefs:android.content.SharedPreferences,p:Cam19):Int{
        val i=prefs.getInt(pref(p)+"colour",prefs.getInt(pref(null)+"colour",0)).coerceIn(0,themes.lastIndex)
        return colours[if(i==0)p.ordinal else i-1]
    }
    fun mode(c:Context,p:Cam19):ShootMode{
        val m=actions[index(c,p,"shortcut",actions.size)]
        return if(WorkflowSetup.prefs(c).getBoolean("strip4.$p.$m",true))m else
            actions.firstOrNull{WorkflowSetup.prefs(c).getBoolean("strip4.$p.$it",true)} ?: ShootMode.VIDEO
    }
    fun open(c:Context,p:Cam19,step:Int=0,widget:Int=0)=Intent(c,FieldMonitor58Activity::class.java)
        .putExtra("camera58",p.ordinal).putExtra("step58",step).putExtra("widget58",widget)
    fun show(a:Activity,p:Cam19,step:Int=0){
        if(ModeFaces.session()!=null){android.widget.Toast.makeText(a,"Finish the take to open Field Monitor",android.widget.Toast.LENGTH_SHORT).show();return}
        a.startActivity(open(a,p,step))
    }
    fun clear(c:Context,p:Cam19?){
        val s=WorkflowSetup.prefs(c)
        val e=s.edit()
        s.all.keys.filter{it.startsWith(pref(p)) && !it.startsWith(pref(p)+"pro59")}.forEach{e.remove(it)}
        e.apply()
    }
    data class Data(val hw:SignalLights.Sample,val shot:DevelopUgandaV28012ProWorkflowConsole.Snapshot?,
        val budget:ProductionRunSheet.Estimate?,val queue:Int?,val export:Int?,val stamp:String,val active:Cam19?,val last:Boolean){
        val ready get()=shot?.readiness?.takeIf{it in 0..100}
        val plan get()=shot?.storyProgress?.takeIf{it in 0..100}
        val power get()=hw.percent
        val temp get()=hw.temp?.let{String.format(Locale.US,"%.1f°C",it/10f)}?:"—"
        val space get()=hw.space
        val time get()=budget?.capacity?.let{if(it<60)"$it min" else "${it/60}h ${it%60}m"}?:"—"
        val output get()=when{export==null->"No Interview export";export==100->"Interview saved";export in 0..99->"Export  ·  $export%";else->"Check Interview files"}
        val warning get()=when{
            (hw.heat?:0)>=3->"Heat  ·  "+hw.thermal
            (hw.free?:Long.MAX_VALUE)<512000000L->"Low storage"
            (power?:100)<=15 && hw.charging!=true->"Low battery"
            shot?.recoveryNeeded==true->"Check recovery"
            else->null
        }
    }
    // Read expensive stores on the existing widget worker. No camera or microphone acquisition.
    fun read(c:Context,p:Cam19):Data{
        val j=InterviewQueue49.state(c)
        val job=j.getString("latest",null)?.let{j.getInt(it+"percent",-1)}
        return Data(SignalLights.read(c),runCatching{DevelopUgandaV28012ProWorkflowConsole.snapshot(c)}.getOrNull(),
            runCatching{ProductionRunSheet.estimate(c,p)}.getOrNull(),
            runCatching{DevelopUgandaDeliveryQueue.items(c).size}.getOrNull(),job,
            android.text.format.DateFormat.getTimeFormat(c).format(java.util.Date()),ModeFaces.session()?.page,
            VideoReport.lastUri(c,p)!=null)
    }
    // The dashed crown is a 0–100 scale. A missing measurement has no illuminated segments.
    fun dial(value:Int?,label:String,accent:Int):Bitmap{
        val b=Bitmap.createBitmap(288,288,Bitmap.Config.ARGB_8888)
        val c=Canvas(b);c.translate(144f,144f)
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND;textAlign=Paint.Align.CENTER}
        fun arc(r:Float,a:Float,s:Float,w:Float,color:Int){
            pen.color=color;pen.strokeWidth=w;pen.style=Paint.Style.STROKE
            c.drawArc(-r,-r,r,r,a,s,false,pen)
        }
        pen.shader=RadialGradient(0f,0f,121f,intArrayOf(0xff0a1828.toInt(),0xff10283b.toInt(),0xff0a1526.toInt()),null,Shader.TileMode.CLAMP)
        c.drawCircle(0f,0f,120f,pen);pen.shader=null
        arc(119f,0f,360f,2f,edge)
        arc(101f,132f,276f,10f,0xff293e50.toInt())
        if(value!=null && value>0)arc(101f,132f,2.76f*value,10f,accent)
        for(i in 0..50){
            c.save();c.rotate(222f+i*5.52f)
            pen.color=if(value!=null && value>=i*2)accent else 0xff4a6680.toInt()
            pen.strokeWidth=if(i%5==0)3.8f else 2.4f
            c.drawLine(0f,-134f,0f,if(i%5==0)-120f else -127f,pen)
            c.restore()
        }
        pen.style=Paint.Style.FILL;pen.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);pen.color=white
        pen.textSize=if(value==100)58f else 66f
        c.drawText(value?.let{"$it%"}?:"—",0f,12f,pen)
        pen.typeface=mono;pen.textSize=21f;pen.color=accent;c.drawText(label,0f,49f,pen)
        pen.color=muted;pen.textSize=18f;c.drawText("0",-65f,112f,pen);c.drawText("100",65f,112f,pen)
        pen.color=accent
        for(i in -1..1)c.drawCircle(i*14f,99f,if(i==0)5f else 2f,pen)
        return b
    }
}

// A physical selector with an engraved scale, a pressed cap and separate stop, save and still faces.
internal class Optical58{
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim=SweepGradient(0f,0f,intArrayOf(0xff465d70.toInt(),0xffd5eafb.toInt(),0xff2b3e55.toInt(),
        0xff829fb6.toInt(),0xff132537.toInt(),0xffc2dcf1.toInt(),0xff465d70.toInt()),null)
    private val face=RadialGradient(-7f,-11f,32f,intArrayOf(0xff394f64.toInt(),0xff112132.toInt(),0xff050c13.toInt()),null,Shader.TileMode.CLAMP)
    private val red=RadialGradient(-5f,-7f,22f,intArrayOf(0xffff8d78.toInt(),0xffff453f.toInt(),0xffb9192d.toInt()),null,Shader.TileMode.CLAMP)
    fun draw(v:View,c:Canvas,state:ShutterHead.State){
        val t=when{
            state==ShutterHead.State.STOP->0xffff514e.toInt()
            state==ShutterHead.State.SAVING||state==ShutterHead.State.WAIT->Field58.amber
            !v.isEnabled->Field58.edge
            else->CameraPreviewStyle.accent(v.context)
        }
        c.save()
        c.translate(v.width*.5f,v.height*.5f)
        val scale=minOf(v.width,v.height)/104f;c.scale(scale,scale)
        fun disc(r:Float,k:Int,shader:Shader?=null){
            pen.style=Paint.Style.FILL;pen.color=k;pen.shader=shader;c.drawCircle(0f,0f,r,pen);pen.shader=null
        }
        disc(50f,Color.WHITE,rim);disc(48f,0xff06101d.toInt())
        repeat(48){i->
            pen.color=if(i%4==0)t else Field58.edge;pen.strokeWidth=if(i%4==0)2f else 1.05f
            c.drawLine(0f,-46f,0f,if(i%4==0)-40f else -43f,pen);c.rotate(7.5f)
        }
        pen.style=Paint.Style.STROKE;pen.strokeWidth=2.3f;pen.color=t
        repeat(4){c.drawArc(-37f,-37f,37f,37f,it*90f+5,80f,false,pen)}
        if(v.isPressed)c.scale(.89f,.89f)
        disc(33f,Color.WHITE,rim);disc(31f,Color.WHITE,face);disc(23f,0xff020b12.toInt())
        when(state){
            ShutterHead.State.READY->disc(19f,Color.WHITE,red)
            ShutterHead.State.PHOTO->disc(20f,Color.WHITE)
            ShutterHead.State.STOP->{pen.color=Color.WHITE;c.drawRoundRect(-14f,-14f,14f,14f,4f,4f,pen)}
            else->{pen.color=t;pen.typeface=Field58.mono;pen.textSize=15f;pen.textAlign=Paint.Align.CENTER;c.drawText(state.word,0f,5f,pen)}
        }
        c.restore()
    }
}
