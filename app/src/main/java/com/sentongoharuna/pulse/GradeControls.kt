package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import kotlin.math.roundToInt

internal class GradeControls(private val context: Context, private val style: TimelineStyle,
    private val apply: (TimelineStyle)->Unit, private val importLut: ()->Unit, private val filters: ()->Unit, private val studio: ()->Unit) {
    private val grade = style.grade
    private fun save(next: Grade) = apply(style.copy(grade=next))
    private fun menu(title:String, names:List<String>, select:(Int)->Unit) {
        AlertDialog.Builder(context).setTitle(title).setItems(names.toTypedArray()) { _,i -> select(i) }.show()
    }
    private fun sliders(title:String, names:List<String>, values:List<Int>, limits:List<IntRange>, change:(List<Int>)->Unit) {
        val panel=LinearLayout(context).apply { orientation=LinearLayout.VERTICAL;setPadding(24,8,24,8) }
        val bars=names.mapIndexed { i,name ->
            val label=TextView(context);panel.addView(label)
            SeekBar(context).apply {
                max=limits[i].last-limits[i].first;progress=values[i]-limits[i].first
                fun update(){ label.text="$name    ${progress+limits[i].first}" }
                update()
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(bar:SeekBar?,value:Int,user:Boolean)=update()
                    override fun onStartTrackingTouch(bar:SeekBar?) {}
                    override fun onStopTrackingTouch(bar:SeekBar?) {}
                })
                panel.addView(this)
            }
        }
        AlertDialog.Builder(context).setTitle(title).setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton("Cancel",null).setPositiveButton("Apply") { _,_ -> change(bars.mapIndexed { i,b -> b.progress+limits[i].first }) }.show()
    }

    fun open() = menu("Filters and colour grading", listOf("Film looks","Filters","Brightness and contrast","Colour balance",
        "Individual colours · HSL","Colour curves","3D LUT","Reset grade","DU Cinema · 16 LUTs","Anamorphic correction","Colour Studio 94.3 · source clip")) { choice ->
        when(choice) {
            10 -> studio()
            0 -> menu("Film look",filmLooks) { n ->
                if(n==0) save(grade.copy(film=0)) else sliders(filmLooks[n],listOf("Intensity %"),listOf(grade.filmAmount),listOf(0..100)) { save(grade.copy(film=n,filmAmount=it[0])) }
            }
            1 -> filters()
            2 -> sliders("Brightness and contrast",listOf("Brightness","Contrast"),listOf((style.brightness*100).roundToInt(),(style.contrast*100).roundToInt()),listOf(-100..100,-100..100)) {
                apply(style.copy(brightness=it[0]/100f,contrast=it[1]/100f))
            }
            3 -> sliders("Colour balance",listOf("Temperature · cool to warm","Tint · green to magenta"),listOf(grade.warmth,grade.tint),listOf(-100..100,-100..100)) {
                save(grade.copy(warmth=it[0],tint=it[1]))
            }
            4 -> menu("Select a colour range",hueBands) { i ->
                sliders(hueBands[i],listOf("Hue shift °","Saturation","Lightness"),grade.bands[i],listOf(-90..90,-100..100,-100..100)) { v ->
                    save(grade.copy(bands=grade.bands.mapIndexed { j,old -> if(i==j)v else old }))
                }
            }
            5 -> { val channels=listOf("Master","Red","Green","Blue")
                menu("Curve channel",channels) { i ->
                    val graph=ToneGraph(context,grade.curves[i])
                    val box=LinearLayout(context).apply { orientation=LinearLayout.VERTICAL;setPadding(24,8,24,8)
                        addView(TextView(context).apply { text="Drag a point vertically. Shadows are on the left and highlights on the right." })
                        addView(graph,LinearLayout.LayoutParams(-1,(185*resources.displayMetrics.density).roundToInt())) }
                    AlertDialog.Builder(context).setTitle("${channels[i]} curve").setView(box).setNegativeButton("Cancel",null)
                        .setNeutralButton("Reset channel") { _,_ -> save(grade.copy(curves=grade.curves.mapIndexed { j,v -> if(j==i) neutralCurve else v })) }
                        .setPositiveButton("Apply") { _,_ -> save(grade.copy(curves=grade.curves.mapIndexed { j,v -> if(j==i) graph.points.toList() else v })) }.show()
                }
            }
            6 -> if(grade.lut.isEmpty()) importLut() else menu(grade.lutName,listOf("LUT intensity","Import another .cube","Remove LUT")) { n ->
                when(n) {
                    0 -> sliders("LUT intensity",listOf("Mix %"),listOf(grade.lutAmount),listOf(0..100)) { save(grade.copy(lutAmount=it[0])) }
                    1 -> importLut()
                    else -> save(grade.copy(lut="",lutName="",lutAmount=100,studioRecipe=""))
                }
            }
            8 -> menu("Creative look after input conversion",Prism942.names){id->
                if(id==0)save(grade.copy(duLook=0,shoulder=0))
                else sliders("DU "+Prism942.names[id],listOf("Mix %","Highlight roll-off"),listOf(grade.duMix,grade.shoulder),listOf(0..100,0..100)){
                    save(grade.copy(duLook=id,duMix=it[0],shoulder=it[1]))
                }
            }
            9 -> menu("Anamorphic lens",listOf("Off","1.33×","1.5×","2×")){i->save(grade.copy(squeeze=listOf(1f,1.33f,1.5f,2f)[i]))}
            7 -> apply(style.copy(grade=Grade(),filter="Original",strength=100,brightness=0f,contrast=0f))
        }
    }
}

private class ToneGraph(context:Context, values:List<Int>):View(context) {
    val points=values.toMutableList()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val margin=16*resources.displayMetrics.density
    private var selected=0
    private fun x(i:Int)=margin+(width-2*margin)*i/4
    private fun y(value:Int)=height-margin-(height-2*margin)*value/100
    override fun onDraw(c:Canvas){
        super.onDraw(c)
        paint.color=Color.GRAY;paint.strokeWidth=1f
        for(i in 0..4){ c.drawLine(x(i),y(0),x(i),y(100),paint);c.drawLine(x(0),y(i*25),x(4),y(i*25),paint) }
        paint.color=Color.WHITE;paint.strokeWidth=3f
        for(i in points.indices){ if(i>0)c.drawLine(x(i-1),y(points[i-1]),x(i),y(points[i]),paint);c.drawCircle(x(i),y(points[i]),margin/2,paint) }
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN -> {selected=((e.x-margin)*4/(width-2*margin)).roundToInt().coerceIn(0,4);parent.requestDisallowInterceptTouchEvent(true)}
            MotionEvent.ACTION_MOVE -> Unit
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> { parent.requestDisallowInterceptTouchEvent(false);if(e.actionMasked==MotionEvent.ACTION_UP)performClick();return true }
            else -> return false
        }
        points[selected]=((height-margin-e.y)*100/(height-2*margin)).roundToInt().coerceIn(0,100)
        invalidate()
        return true
    }
    override fun performClick():Boolean {super.performClick();return true}
}
