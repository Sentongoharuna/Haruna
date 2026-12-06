package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import kotlin.math.roundToInt

internal class CompositeControls(private val ctx:Context,private val layers:List<TimelineLayer>,private val save:(List<TimelineLayer>)->Unit) {
    private fun menu(title:String,names:List<String>,select:(Int)->Unit){
        AlertDialog.Builder(ctx).setTitle(title).setItems(names.toTypedArray()){ _,i->select(i) }.show()
    }
    fun open(){
        menu("Overlay layers · top first",layers.indices.reversed().map { layers[it].name }){ n -> edit(layers.lastIndex-n) }
    }
    fun edit(i:Int){
        val l=layers[i]
        fun update(v:TimelineLayer)=save(layers.toMutableList().apply {set(i,v)})
        fun sliders(title:String,names:List<String>,vals:List<Int>,ranges:List<IntRange>,apply:(List<Int>)->Unit){
            val panel=LinearLayout(ctx).apply {orientation=LinearLayout.VERTICAL;setPadding(28,8,28,8)}
            val bars=vals.mapIndexed { j,v ->
                val text=TextView(ctx);panel.addView(text)
                SeekBar(ctx).apply {max=ranges[j].last-ranges[j].first;progress=v-ranges[j].first
                    fun label(){text.text="${names[j]}   ${ranges[j].first+progress}%"}
                    label();setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                        override fun onProgressChanged(b:SeekBar?,p:Int,user:Boolean)=label()
                        override fun onStartTrackingTouch(b:SeekBar?){};override fun onStopTrackingTouch(b:SeekBar?){}
                    });panel.addView(this)}
            }
            AlertDialog.Builder(ctx).setTitle(title).setView(ScrollView(ctx).apply{addView(panel)}).setNegativeButton("Cancel",null)
                .setPositiveButton("Apply"){_,_->apply(bars.mapIndexed {j,b->ranges[j].first+b.progress})}.show()
        }
        menu(l.name,listOf("Size and position","Blend and opacity","Mask or cutout","Chroma key","Bring to front","Send to back","Remove layer")){op->
            when(op){
                0->sliders("Size and position",listOf("Scale","Horizontal","Vertical"),listOf(l.scale,l.x,l.y),listOf(5..200,0..100,0..100)){update(l.copy(scale=it[0],x=it[1],y=it[2]))}
                1->menu("Blend mode",layerBlends){ mode->sliders(layerBlends[mode],listOf("Opacity"),listOf(l.opacity),listOf(0..100)){update(l.copy(blend=mode,opacity=it[0]))}}
                2->menu("Mask or cutout",layerMasks){m->
                    if(m==3) sample(l,true){_,points->update(l.copy(mask=m,points=points))}
                    else update(l.copy(mask=m))
                }
                3->menu("Chroma key",listOf("Pick colour from layer","Green","Blue","Remove key")){n->
                    fun key(c:Int)=sliders("Chroma key",listOf("Colour tolerance"),listOf(l.tolerance),listOf(1..100)){ update(l.copy(colour=c,tolerance=it[0])) }
                    when(n){0->sample(l,false){c,_->key(c)};1->key(Color.GREEN);2->key(Color.BLUE);else->update(l.copy(colour=null))}
                }
                4,5->save(layers.toMutableList().apply {removeAt(i);add(if(op==4)size else 0,l)})
                6->save(layers.filterIndexed {j,_->j!=i})
            }
        }
    }
    private fun sample(l:TimelineLayer,outline:Boolean,apply:(Int,List<Pair<Float,Float>>)->Unit){
        val image=runCatching {
            if(l.photo) layerPhoto(ctx,Uri.parse(l.uri),640) else {
                val r=MediaMetadataRetriever()
                try{r.setDataSource(ctx,Uri.parse(l.uri));requireNotNull(r.getFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST))}finally{r.release()}
            }
        }.getOrNull() ?: return Toast.makeText(ctx,"Could not open the layer preview",Toast.LENGTH_SHORT).show()
        val points=mutableListOf<Pair<Float,Float>>()
        var colour:Int?=null
        val v=object:View(ctx){
            val bounds=RectF()
            val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            override fun onDraw(c:Canvas){
                val k=minOf(width.toFloat()/image.width,height.toFloat()/image.height)
                val w=k*image.width;val h=k*image.height
                bounds.set((width-w)/2,(height-h)/2,(width+w)/2,(height+h)/2)
                pen.color=Color.WHITE;c.drawBitmap(image,null,bounds,pen)
                pen.strokeWidth=4f
                fun x(p:Pair<Float,Float>)=bounds.left+p.first*w
                fun y(p:Pair<Float,Float>)=bounds.top+p.second*h
                for(i in 1 until points.size)c.drawLine(x(points[i-1]),y(points[i-1]),x(points[i]),y(points[i]),pen)
                points.lastOrNull()?.let{c.drawCircle(x(it),y(it),5f,pen)}
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                if(!bounds.contains(e.x,e.y)) return true
                if(e.actionMasked==MotionEvent.ACTION_DOWN || e.actionMasked==MotionEvent.ACTION_MOVE){
                    val x=((e.x-bounds.left)/bounds.width()).coerceIn(0f,1f);val y=((e.y-bounds.top)/bounds.height()).coerceIn(0f,1f)
                    if(!outline || e.actionMasked==MotionEvent.ACTION_DOWN)points.clear()
                    points.add(x to y);colour=image.getPixel((x*image.width).toInt().coerceAtMost(image.width-1),(y*image.height).toInt().coerceAtMost(image.height-1));invalidate()
                }
                return true
            }
        }
        val frame=FrameLayout(ctx).apply{addView(v,FrameLayout.LayoutParams(-1,(280*ctx.resources.displayMetrics.density).roundToInt()))}
        val dialog=AlertDialog.Builder(ctx).setTitle(if(outline)"Trace the subject outline" else "Tap the colour to remove")
            .setView(frame).setNegativeButton("Cancel",null).setPositiveButton("Apply",null).create()
        dialog.setOnDismissListener {image.recycle()}
        dialog.setOnShowListener {dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if(colour==null || (outline && points.size<3)) Toast.makeText(ctx,"Select the subject or colour first",Toast.LENGTH_SHORT).show()
            else {val c=colour!!;val p=points.toList();dialog.dismiss();apply(c,p)}
        }}
        dialog.show()
    }
}
