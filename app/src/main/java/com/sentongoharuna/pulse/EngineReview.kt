package com.sentongoharuna.pulse

import android.graphics.*
import android.net.Uri
import android.view.*
import android.widget.*
import kotlin.math.*

/** Crops at source resolution. Panning by percentage keeps mixed-size exports on the same subject. */
internal class DetailWipe20(val e:Engine20):View(e.a){
    var split=.5f
    var first:Bitmap?=null
    var second:Bitmap?=null
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE;strokeWidth=2f;textSize=e.dp(13).toFloat()}
    override fun onTouchEvent(event:MotionEvent):Boolean{
        if(event.actionMasked==MotionEvent.ACTION_DOWN)parent?.requestDisallowInterceptTouchEvent(true)
        split=(event.x/width.coerceAtLeast(1)).coerceIn(0f,1f);invalidate();return true
    }
    override fun onDetachedFromWindow(){
        first?.recycle();second?.recycle();first=null;second=null;super.onDetachedFromWindow()
    }
    override fun onDraw(c:Canvas){
        c.drawColor(0xff050b11.toInt())
        fun draw(b:Bitmap?){if(b!=null)c.drawBitmap(b,((width-b.width)/2).toFloat(),((height-b.height)/2).toFloat(),null)}
        c.save();c.clipRect(0,0,(split*width).roundToInt(),height);draw(first);c.restore()
        c.save();c.clipRect((split*width).roundToInt(),0,width,height);draw(second);c.restore()
        c.drawLine(split*width,0f,split*width,height.toFloat(),ink)
        c.drawText("A",12f,ink.textSize+5,ink);c.drawText("B",width-ink.textSize*2,ink.textSize+5,ink)
    }
}
private fun Engine20.sample20(photo:Boolean,index:Int,ms:Long,w:Int,h:Int,source:Uri?=null):Bitmap{
    val u=source ?: file(photo,index)
    val b=if(photo)StudioMedia19.photo(a,u,3000) else EngineMedia.frame(a,u,ms)
    val width=min(w,b.width);val height=min(h,b.height)
    val x=(b.width*num("cx",50)/100-width/2).coerceIn(0,b.width-width)
    val y=(b.height*num("cy",50)/100-height/2).coerceIn(0,b.height-height)
    val crop=Bitmap.createBitmap(b,x,y,width,height)
    if(crop!==b)b.recycle()
    crop.density=resources20()
    return crop
}
private fun Engine20.resources20()=a.resources.displayMetrics.densityDpi
internal fun Engine20.compare20(photo:Boolean=false,pair:Pair<Uri,Uri>?=null){
    list.findViewWithTag<View>("divider20")?.let{list.removeView(it)}
    list.findViewWithTag<View>("scrub20")?.let{list.removeView(it)}
    list.findViewWithTag<View>("engine20_position")?.let{list.removeView(it)}
    val v=DetailWipe20(this).apply{tag="divider20"}
    list.addView(v,0,LinearLayout.LayoutParams(-1,dp(176)))
    val seek=SeekBar(a).apply{tag="scrub20";max=1000;progress=num("time20",500)}
    val stamp=label("Drag divider • original pixels","position",colour,13)
    list.addView(stamp,1)
    if(!photo)list.addView(seek,2)
    fun refresh(){
        if(working)return
        val width=v.width.coerceAtLeast(300);val h=v.height.coerceAtLeast(160)
        val at=seek.progress;put("time20",at.toString())
        job{
            val offset=if(photo || pair!=null)0 else num("shift",0)
            val duration=if(photo)0L else min(ClarityExport.info(a,pair?.first ?: file()).duration,ClarityExport.info(a,pair?.second ?: file(false,1)).duration-offset)
            val t=(max(0L,duration-40)*at/1000).coerceAtLeast(0)
            val x=sample20(photo,0,t,width,h,pair?.first)
            val y=sample20(photo,1,max(0L,t+offset),width,h,pair?.second)
            val report=diff20(x,y)
            a.runOnUiThread{
                v.first?.recycle();v.second?.recycle()
                v.first=x;v.second=y;v.invalidate()
                stamp.text=(if(photo)(if(pair!=null)"Original / correction" else "Photo A / B") else StudioLive19.time(t)+"   ↔   "+StudioLive19.time(max(0L,t+offset)))+"    •   1∶1"
            }
            report
        }
    }
    seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
        override fun onStartTrackingTouch(b:SeekBar){}
        override fun onStopTrackingTouch(b:SeekBar){refresh()}
        override fun onProgressChanged(b:SeekBar,p:Int,user:Boolean){stamp.text="Position   "+p/10f+"%"}
    })
    v.post{(list.parent as? ScrollView)?.scrollTo(0,0);refresh()}
}
internal fun diff20(x:Bitmap,y:Bitmap):String{
    val m=IslandAnalysis.read(x).detail;val n=IslandAnalysis.read(y).detail
    val a=StudioLive19.analyse(x);val b=StudioLive19.analyse(y)
    val flags=mutableListOf<String>()
    if(n<m-9)flags+="fine texture loss or motion blur"
    if(n>m+8 && b.edge>a.edge)flags+="stronger edges • inspect halos"
    if(b.block>a.block+2)flags+="block artefacts"
    if(b.noise>a.noise+4)flags+="noise"
    return "Detail "+m+" → "+n+" • noise "+a.noise+" → "+b.noise+" • blocks "+a.block+" → "+b.block+
        "\n"+flags.joinToString(" • ").ifBlank{"No large difference in these indicators"}
}
internal fun Engine20.review20(){
    when(n){
        74,76->{
            sources(false,2)
            action("Open 1∶1 synchronised divider","wipe"){compare20()}
            slider("cx","Inspect X",50,0,100);slider("cy","Inspect Y",50,0,100);slider("shift","B offset",0,-2000,2000," ms")
            action("Compare nine points through the take"){job{
                val duration=min(ClarityExport.info(a,file()).duration,ClarityExport.info(a,file(false,1)).duration)
                (0..8).joinToString("\n"){j->
                    val t=(duration-48).coerceAtLeast(0L)*j/8
                    val x=sample20(false,0,t,420,310)
                    val y=sample20(false,1,(t+num("shift",0)).coerceIn(0L,duration),420,310)
                    try{StudioLive19.time(t)+" • "+diff20(x,y)}finally{x.recycle();y.recycle()}
                }
            }}
            note("Match framing first. Noise, motion and scale affect the scores. Drag the divider across the image to check any warning.")
        }
        75->{
            sources();action("Inspect timing and repeats"){job{EngineMedia.inspect(this,file(),30)}}
            action("Open timeline"){idle{Studio19.open(a,p,32)}}
        }
        78->{
            val redacted=Studio19.get(a,p,"copy35")
            val gaps=Studio19.get(a,p,"reviewGaps")
            note("Latest mask export • "+if(redacted.isBlank())"No redacted copy yet" else gaps.ifBlank{"No sampled loss. Watch every frame before approval."})
            action("Create or adjust masks"){idle{Studio19.open(a,p,35)}}
            if(redacted.isNotBlank()){
                action("Inspect full output"){idle{ReviewSource.play(a,Uri.parse(redacted),"Check privacy coverage");put("opened78",redacted)}}
                action("Confirm I reviewed every uncertain span"){
                    if(read("opened78")!=redacted)tell("Open the output and inspect it first") else{
                        put("approved78",redacted);tell("Reviewed for the Field Studio proxy queue")
                    }
                }
            }
            note("This check covers Field Studio proxy delivery. Other apps and Android sharing are outside this control.")
        }
        80->{
            note("A • master     B • local export     C • re-imported post. Match the opening frame. This tool never posts.")
            sources(false,3);option("platform","Destination",listOf("WhatsApp","TikTok","Instagram","Facebook","YouTube"))
            slider("socialTime","Compare at",50,0,100)
            val k="social"+read("platform","WhatsApp")
            note("Saved recipe • "+read(k,"None"))
            action("Compare three versions"){job{
                val meta=List(3){ClarityExport.info(a,file(false,it))}
                val ms=(meta.minOf{it.duration}-48).coerceAtLeast(0)*num("socialTime",50)/100
                val b=List(3){EngineMedia.frame(a,file(false,it),480)}
                try{
                    val out=meta.mapIndexed{i,m->('A'+i)+" • "+m.summary}.joinToString("\n")+
                        "\nAt "+StudioLive19.time(ms)+"\nLocal • "+diff20(b[0],b[1])+"\nPosted • "+diff20(b[1],b[2])
                    put("trial"+k,meta[1].summary+"  •  posted detail "+IslandAnalysis.read(b[2]).detail);out
                }finally{b.forEach{it.recycle()}}
            }}
            action("Save this tested export recipe"){
                val v=read("trial"+k)
                if(v=="")tell("Run the comparison first") else {put(k,v);show(n)}
            }
        }
    }
}
