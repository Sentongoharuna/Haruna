package com.sentongoharuna.pulse

import android.graphics.*
import android.media.MediaMetadataRetriever
import java.io.File
import kotlin.math.*

/** The same decoded, upright image supplies the detector, all insets and the focus view.
 * No crop survives the frame from which it came. Coordinates are normalised to the source. */
internal class BurnBoard49(private val duration51:Long=0L) {
    private val crops=CloseUp51()
    private var paused=0
    private var resumed=0
    private var waiting=false
    private val selected=linkedSetOf<Long>()
    private var midUs=-1L
    private var lastUs=-1L
    private var checked=0
    private val pauses52=mutableListOf<Pair<Long,Long>>()
    private val alerts52=mutableListOf<Long>()
    private val ticks=ArrayDeque<Long>()
    private var lastPeak:Signal27?=null
    private var focusAt=-1L
    fun release(){crops.release()}
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val title=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    private val mono=Typeface.create("monospace",Typeface.NORMAL)
    private val mint=0xff5fe9c8.toInt()
    private val amber=0xffffcc72.toInt()
    private val sky=0xff89ceff.toInt()
    private val white=0xffeff7ff.toInt()
    private val muted=0xffb2c6d9.toInt()
    private var ink=0xff071321.toInt()
    private var panel=0xee0e2133.toInt()
    private val grid=0xff294055.toInt()
    private var lockedId=-1
    private var zoomed=0f
    private var lastMs=-1L
    private var inspectUs=-1L
    private var drawn=0
    private var insets=0
    private var expected=0
    private val keys=mutableSetOf<String>()
    fun record()=org.json.JSONObject().put("frames",drawn).put("crops",insets)
        .put("gaps52",org.json.JSONArray(pauses52.map{org.json.JSONObject().put("start",it.first).put("end",it.second)}))
        .put("paused51",paused).put("resumed51",resumed).put("brightened51",crops.lifted)
        .put("widened51",crops.expanded).put("magnified51",crops.narrowed).put("stable51",crops.softened)
        .put("checked51",checked).put("keys",org.json.JSONArray(keys.sorted())).put("inspectUs",inspectUs)
    fun verify(file:File,plan:Plan27){
        check(drawn>0 && keys.isNotEmpty() && inspectUs>=0){"No measurable video frames"}
        if(plan.on("Detail zoom"))check(insets==expected && insets>=18){"Missing camera detail windows"}
        val r=MediaMetadataRetriever()
        try{
            r.setDataSource(file.absolutePath)
            selected.add(inspectUs)
            if(midUs>=0)selected.add(midUs)
            if(lastUs>=0)selected.add(lastUs)
            for(sample in selected){
            val b=requireNotNull(r.readRecognitionFrame(sample,960)){"No decoded analysis frame"}
            try{
                // Two colour rails live in the title and measurement ledger. Decode the muxed
                // video independently. A transparent, upside-down or absent layer must fail.
                var green=0;var yellow=0
                for(x in 0 until max(2,b.width/28))for(y in 0 until b.height){
                    val q=b.getPixel(x,y)
                    if(y<b.height*.08 && Color.green(q)>150 && Color.green(q)-Color.red(q)>54 && Color.blue(q)>116) green++
                    if(y>b.height*.55 && Color.red(q)>170 && Color.green(q)>120 && Color.red(q)-Color.blue(q)>70) yellow++
                }
                check(green>=4 && yellow>=3){"Analysis rails missing in decoded MP4 ($green/$yellow)"}
                // Verify that the printed readings also survived the encoder.
                var dataPixels=0;var cropPixels=0
                val wide=b.width>b.height
                for(y in b.height*4/5 until b.height step 2)for(x in (if(wide)b.width*62/100 else b.width/20) until b.width step 2){
                    val px=b.getPixel(x,y)
                    if(Color.green(px)>105 || Color.red(px)>140)dataPixels++
                }
                for(y in (if(wide)b.height*66/100 else b.height*48/100) until (if(wide)b.height*98/100 else b.height*66/100) step 2)
                    for(x in 16 until (if(wide)b.width*58/100 else b.width-12) step 2){
                        val px=b.getPixel(x,y)
                        if(Color.green(px)>100 && Color.green(px)-Color.red(px)>23)cropPixels++
                    }
                check(dataPixels>30 && (!plan.on("Detail zoom") || cropPixels>8)){"Missing measurements or crop labels in encoded video"}
                checked++
            }finally{b.recycle()}
            }
        }finally{r.release()}
    }
    fun draw(c:Canvas,f:Frame27,plan:Plan27,us:Long,b:Bitmap){
        ink=when(plan.style){1->0xff021e1a;2->0xff0d1b2d;3->0xff1b1430;4->0xff10141b;0->0xff101921;else->0xff061421}.toInt()
        panel=Color.argb((plan.opacity*2.52f).toInt().coerceIn(78,248),Color.red(ink)+9,Color.green(ink)+12,Color.blue(ink)+16)
        val unit=min(c.width,c.height)/1080f
        if(unit<=0)return
        c.save();c.scale(unit,unit)
        val w=c.width/unit;val h=c.height/unit
        val wide=w>h
        val width=if(wide)w*.597f else w
        val top=if(wide)82f else h*.048f
        val pictureBottom=if(wide)h*.547f else h*.392f
        val cropBottom=if(wide)h-12 else h*.644f
        val chartTop=if(wide)top+6 else cropBottom+5
        val chartBottom=if(wide)h*.274f else h*.764f
        val ledgerLeft=if(wide)width+6 else 12f
        fun fill(col:Int){pen.style=Paint.Style.FILL;pen.color=col}
        fun rect(x:Float,y:Float,r:Float,d:Float,col:Int,radius:Float=12f){
            fill(col);c.drawRoundRect(x,y,r,d,radius,radius,pen)
        }
        fun line(x:Float,y:Float,r:Float,d:Float,col:Int,th:Float=2f){
            pen.color=col;pen.strokeWidth=th;c.drawLine(x,y,r,d,pen)
        }
        fun label(s:String,x:Float,y:Float,size:Float,room:Float,col:Int=white,right:Boolean=false,face:Typeface=title){
            if(room<=0 || s.isBlank())return
            fill(col);pen.typeface=face;pen.textSize=size
            pen.textAlign=if(right)Paint.Align.RIGHT else Paint.Align.LEFT
            pen.textSize*=min(1f,room/max(1f,pen.measureText(s)))
            c.drawText(s,x,y,pen)
        }
        fun value(s:Signal27)=display27(f.values[s],s.unit)
        val reg=f.regions47.firstOrNull()
        val area=f.boxes.getOrNull(f.active)
        val valid=area!=null && f.dots.size>=478 && reg!=null && f.values.isNotEmpty()
        if(!valid){
            val gap=pauses52.lastOrNull()
            if(gap==null||!waiting)pauses52+=f.ms to f.ms else pauses52[pauses52.lastIndex]=gap.first to f.ms
        }
        val stamp=time47(f.ms)
        val quality=reg?.quality?.values?.takeIf{it.isNotEmpty()}?.average()?.roundToInt()
        val guest=if(valid)"G"+reg!!.id+"  /  "+f.status.uppercase()+"   "+(quality?.let{"Q $it/100"}?:"") else "SEARCH"
        rect(0f,0f,w,top,ink,0f)
        rect(12f,top*.17f,27f,top*.83f,mint,3f)
        label(plan.speaker.ifBlank{"DU   /   INTERVIEW"},44f,top*.47f,31f,w*.38f,white)
        label("02   /   "+Plan27.looks.getOrElse(plan.style){"Full Intelligence"}.uppercase(),44f,top*.82f,19f,w*.35f,sky,false,mono)
        label(guest,w*.445f,top*.47f,25f,w*.34f,if(valid)mint else amber)
        label(if(valid)f.coverage+"   ·   "+f.values.size+" readings" else "Looking for a subject",w*.445f,top*.82f,20f,w*.34f,muted)
        label(stamp,w-22,top*.63f,28f,w*.18f,white,true,mono)
        if(!valid){
            // Always draw this decoded source frame, even during initial acquisition.
            // Never retain an older face, inset or value over an untracked frame.
            val scale=min(w/b.width,h/b.height)
            val x=(w-b.width*scale)/2;val y=(h-b.height*scale)/2
            c.drawColor(ink)
            fill(white);c.drawBitmap(b,null,RectF(x,y,w-x,h-y),pen)
            rect(0f,0f,w,top,0xdc081928.toInt(),0f)
            rect(12f,top*.17f,27f,top*.83f,amber,3f)
            label("02   /   INTERVIEW     ·     SEARCH",46f,top*.66f,29f,w*.68f)
            label(stamp,w-22,top*.65f,28f,w*.24f,white,true,mono)
            paused++;waiting=true;lockedId=-1;lastPeak=null;crops.clear()

            rect(15f,h-129,w-15,h-15,panel)
            label("TRACKING PAUSED   /   "+f.status,40f,h-77,29f,w-80,amber)
            label(if(plan.requireTap || plan.picks.isNotEmpty())"Manual lock enabled. Select a visible subject." else "Original footage continues. Readings resume on detection.",40f,h-39,23f,w-80)
            c.restore();return
        }
        val primary=requireNotNull(reg)
        val face=requireNotNull(area)
        if(inspectUs<0)inspectUs=us
        drawn++
        if(waiting){resumed++;waiting=false}
        if(midUs<0 && f.ms>=duration51/2)midUs=us
        lastUs=us
        if(primary.id!=lockedId){lastPeak=null;focusAt=-1}
        val candidate=primary.ratios.filterKeys{it.point<478 && (primary.quality[it]?:0)>=50}.maxByOrNull{it.value}?.key
        if(lastPeak==null || f.ms-focusAt>=550 || lastPeak?.let{it !in f.values}==true){
            lastPeak=candidate ?: Signal27.GAP.takeIf{it in f.values} ?: f.values.keys.firstOrNull{it.point<478}
            focusAt=f.ms
        }
        val peak=lastPeak ?: Signal27.GAP
        val burst=plan.on("Event magnifier") && (primary.quality[peak]?:0)>=50 && (primary.ratios[peak] ?:0f)>=1f
        fun tint(s:Signal27)=if(s in f.values)primary.colour(s) else muted
        val sw=b.width.toFloat();val sh=b.height.toFloat()
        val fw=max(10f,face.width()*sw);val fh=max(10f,face.height()*sh)
        val ph=pictureBottom-top
        val fit=min(width*.53f/fw,ph*.82f/fh)
        val wanted=if(plan.on("Auto face zoom"))fit.coerceAtMost(3.2f) else min(max(width/sw,ph/sh),fit)
        zoomed=if(lockedId!=primary.id || f.ms-lastMs !in 0L..360L)wanted else min(fit,zoomed+(wanted-zoomed)*.22f)
        lockedId=primary.id;lastMs=f.ms
        val scale=zoomed
        val dw=sw*scale;val dh=sh*scale
        fun position(v:Float,total:Float,span:Float)=v.coerceIn(min(0f,total-span),max(0f,total-span))
        val px=position(width*.5f-face.centerX()*dw,width,dw)
        val py=top+position(ph*.49f-face.centerY()*dh,ph,dh)
        rect(0f,top,w,h,ink,0f)
        c.save();c.clipRect(0f,top,width,pictureBottom)
        fill(white);c.drawBitmap(b,null,RectF(px,py,px+dw,py+dh),pen)
        c.save();c.translate(px,py)
        Mesh47.draw(c,dw,dh,f,plan)
        c.restore()
        fun x(i:Int)=px+f.dots[i].x*dw
        fun y(i:Int)=py+f.dots[i].y*dh
        if(plan.on("Face brackets"))for(l in listOf(false,true))for(t in listOf(false,true)){
            val xx=px+dw*(if(l)face.left else face.right)+(if(l)-11 else 11)
            val yy=py+dh*(if(t)face.top else face.bottom)+(if(t)-11 else 11)
            line(xx,yy,xx+(if(l)39 else -39),yy,mint,4f);line(xx,yy,xx,yy+(if(t)39 else -39),mint,4f)
        }
        if(plan.on("Shoulder line") && f.dots.size>=480){
            line(x(478),y(478),x(479),y(479),sky,3f)
        }
        if(plan.on("Direction arrows"))for((i,d) in f.delta){
            val a=d.x*dw;val v=d.y*dh;val n=hypot(a,v)
            if(n<1.4f || i>=478)continue
            val dx=a/n;val dy=v/n;val m=(n*2.5f).coerceIn(11f,42f)
            val xx=x(i)+dx*m;val yy=y(i)+dy*m
            line(x(i),y(i),xx,yy,amber)
            for(dir in listOf(1,-1))line(xx,yy,xx-dx*7+dy*dir*4,yy-dy*7-dx*dir*4,amber)
        }
        val chosen=listOf(Signal27.ASYM,Signal27.EYE,Signal27.GAP,Signal27.CHIN,Signal27.BROW,Signal27.IRIS,Signal27.NOSE,Signal27.YAW)
        val order=(chosen+f.values.keys).distinct().filter{it in f.values && it.point<478}
        if(plan.on("Leader lines"))for((j,s)in order.take(8).withIndex()){
            val left=j<4;val tx=if(left)14f else width*.79f
            val ww=width*.21f-14;val cy=top+ph*(.148f+.211f*(j%4))
            val xx=if(left)tx+ww else tx
            val col=tint(s);val u=x(s.point);val v=y(s.point)
            val elbow=xx+(if(left)1 else -1)*min(28f,abs(u-xx)*.33f)
            line(xx,cy,elbow,cy,col,2f)
            line(elbow,cy,u,v,0xb3061824.toInt(),4.5f);line(elbow,cy,u,v,col,2f)
            pen.style=Paint.Style.STROKE;pen.strokeWidth=2f;c.drawCircle(u,v,8f,pen)
            fill(col);c.drawCircle(u,v,4f,pen)
            val hh=min(ph*.087f,48f)
            rect(tx,cy-hh,tx+ww,cy+hh,Color.argb((plan.opacity*2.13f).toInt().coerceIn(108,218),9,27,44))
            label(s.title.uppercase(),tx+12,cy-9,21f,ww-23)
            label(value(s),tx+12,cy+hh*.7f,43f*plan.size/100f,ww*.70f,col)
            if(plan.on("Tracking quality"))primary.quality[s]?.let{q->
                label("Q"+q,tx+ww-9,cy+hh*.67f,16f,ww*.22f,if(q<50)amber else muted,true)
            }
        }
        val ev=f.event
        if(ev!=null && ticks.lastOrNull()!=ev.ms){ticks.addLast(ev.ms);alerts52+=ev.ms}
        while(ticks.isNotEmpty() && f.ms-ticks.first()>10000)ticks.removeFirst()
        if(plan.on("History") && plan.on("Movement strip")){
            val base=pictureBottom-58
            val x0=22f;val x1=width-22
            rect(12f,base-44,width-12,base+7,0xc7071525.toInt(),8f)
            val past=f.history
            for((index,s) in listOf(Signal27.EYE,Signal27.GAP,Signal27.YAW).withIndex()){
                val path=Path()
                var prev=-1L
                val reference=primary.reference[s] ?:continue
                for(sample in past){
                    val u=x1-(x1-x0)*(f.ms-sample.ms)/5000f
                    val value=sample.values[s] ?:continue
                    val v=base-18-((value-reference)/s.scale*52f).coerceIn(-18f,18f)
                    if(prev<0 || sample.ms-prev>300)path.moveTo(u,v)else path.lineTo(u,v)
                    prev=sample.ms
                }
                pen.color=listOf(mint,amber,sky)[index];pen.style=Paint.Style.STROKE;pen.strokeWidth=2.6f
                c.drawPath(path,pen)
            }
            for(t in ticks)if(f.ms-t in 0..5000L){
                val x=x1-(x1-x0)*(f.ms-t)/5000f
                line(x,base-40,x,base,0xd6ff9965.toInt(),3f)
            }
            if(duration51>0){
                fun axis52(t:Long)=x0+(x1-x0)*(t.toFloat()/duration51).coerceIn(0f,1f)
                line(x0,base+4,axis52(f.ms),base+4,mint,3f)
                for((start,end) in pauses52)line(axis52(start),base+4,max(axis52(start)+3,axis52(end)),base+4,muted,6f)
                for(ms in alerts52)line(axis52(ms),base,axis52(ms),base+7,amber,3f)
                for(ms in plan.marks)line(axis52(ms),base-3,axis52(ms),base+7,sky,4f)
            }
        }
        val mark=plan.cues47.lastOrNull{it.phase(f.ms).isNotBlank()}
        val phase=mark?.phase(f.ms).orEmpty()
        val caption=if(plan.on("Question captions"))mark?.caption(f.ms).orEmpty() else ""
        val notice=if(ev!=null && plan.on("Event captions"))time47(ev.ms)+"    "+ev.message else if(primary.ready)"5 s history    /    Δ from baseline" else "Measuring baseline"
        rect(12f,pictureBottom-48,width-12,pictureBottom-5,0xe90b1c2b.toInt(),9f)
        label((phase+"   "+caption).trim().ifBlank{notice},26f,pictureBottom-17,if(ev!=null)27f else 23f,width*.77f,if(ev!=null)amber else white)
        label(if(f.low50)"LOW LIGHT" else "5s · 478 PTS",width-27,pictureBottom-17,20f,width*.15f,mint,true,mono)
        c.restore()
        val ax=ledgerLeft;val aw=w-ax-12
        if(plan.on("Detail zoom")){
            data class Window(val name:String,val id:Int,val size:Float,val s:Signal27)
            val windows=listOf(Window("EYES",-1,.91f,Signal27.EYE),Window("EYE A",468,.34f,Signal27.EYE_A),
                Window("EYE B",473,.34f,Signal27.EYE_B),Window("BROWS",-2,1.03f,Signal27.BROW),
                Window("NOSE",1,.47f,Signal27.NOSE),Window("LIPS",13,.61f,Signal27.GAP),
                Window("CORNER A",61,.39f,Signal27.CORNER_A),Window("CORNER B",291,.39f,Signal27.CORNER_B),
                Window("JAW",-3,.86f,Signal27.CHIN),Window("FACE",-4,1.18f,Signal27.YAW),
                Window("CHEEKS",1,1.07f,Signal27.CHEEK_A),Window(if(burst)"2× "+peak.title.uppercase() else peak.title.uppercase(),peak.point,if(burst).28f else .56f,peak),
                Window("NOSTRIL A",98,.25f,Signal27.NOSTRIL_A),Window("NOSTRIL B",327,.25f,Signal27.NOSTRIL_B),
                Window("BROW A",105,.41f,Signal27.BROW_A),Window("BROW B",334,.41f,Signal27.BROW_B),
                Window("CHEEK A",50,.38f,Signal27.CHEEK_A),Window("CHEEK B",280,.38f,Signal27.CHEEK_B))
            expected+=windows.size
            val cw=(width-18)/6;val ch=(cropBottom-pictureBottom-5)/3
            for((j,z) in windows.withIndex()){
                val left=9+(j%6)*cw;val up=pictureBottom+6+(j/6)*ch
                rect(left+2,up,left+cw-2,up+ch-5,panel,9f)
                val point=when(z.id){
                    152->PointF((f.dots[152].x+f.dots[17].x)/2,f.dots[152].y*.48f+f.dots[17].y*.52f)
                    10->PointF(f.dots[10].x,f.dots[10].y*.56f+f.dots[9].y*.44f)
                    -4->PointF(face.centerX(),face.centerY())
                    -3->PointF(f.dots[152].x,(f.dots[152].y+f.dots[14].y)/2)
                    -2,-1->{val a=if(z.id==-2)105 else 468;val k=if(z.id==-2)334 else 473
                        PointF((f.dots[a].x+f.dots[k].x)/2,(f.dots[a].y+f.dots[k].y)/2)}
                    else->f.dots.getOrElse(z.id){f.dots[1]}
                }
                val dst=RectF(left+7,up+7,left+cw-7,up+ch-41)
                if(z.id==-4){
                    val fw2=dst.height()*fw/fh
                    if(fw2<dst.width())dst.inset((dst.width()-fw2)*.5f,0f)
                }
                val widened=crops.draw(c,b,dst,f,plan,j,z.id,point,z.size,fw)
                insets++
                val col=if(j==11)amber else if(j>=12)sky else mint
                if(plan.on("Tracking quality")){
                    primary.quality[z.s]?.let{score->
                        val end=dst.right-4
                        line(end-46,dst.top+7,end,dst.top+7,0xdd081723.toInt(),7f)
                        line(end-46,dst.top+7,end-46+score*.46f,dst.top+7,if(score>=60)mint else amber,4f)
                    }
                }
                if(burst && j==11 && !widened){
                    pen.style=Paint.Style.STROKE;pen.color=amber;pen.strokeWidth=3f
                    c.drawRoundRect(dst,4f,4f,pen)
                }
                line(dst.left,dst.top,dst.left+min(dst.width(),25f),dst.top,col,3f)
                val uncertain=(primary.quality[z.s]?:100)<50
                val short=if(j!=11)z.name else if(burst)"FOCUS" else "DETAIL"
                if(widened || uncertain){
                    rect(dst.left,dst.top,dst.right,dst.top+24,0xd9071321.toInt(),1f)
                    label(if(widened)"OBSCURED · WIDE" else "LOW QUALITY",dst.left+4,dst.top+18,15f,dst.width()-8,amber)
                }
                if(j==11){
                    rect(dst.left,dst.bottom-23,dst.right,dst.bottom,0xbd071321.toInt(),2f)
                    label(peak.title,dst.left+5,dst.bottom-6,17f,dst.width()-10,amber)
                }
                label(short,left+7,up+ch-14,18f,cw*.50f,if(uncertain)amber else white)
                label(value(z.s),left+cw-7,up+ch-14,23f,cw*.41f,col,true)
            }
        }else label("Detail zoom off",30f,cropBottom-42,28f,width-60,muted)
        val charts=listOf(Signal27.EYE,Signal27.GAP,Signal27.YAW).plus(f.values.keys).distinct().filter{it in f.values}
        for((j,s) in charts.take(3).withIndex()){
            val step=aw/3;val left=ax+j*step;val right=left+step-6
            val bottom=chartBottom-7;val a=left+13;val b0=right-14
            val col=listOf(mint,amber,sky)[j]
            rect(left,chartTop,right,bottom,panel)
            label(s.title.uppercase(),a,chartTop+28,21f,step*.55f,white)
            label(value(s),b0,chartTop+31,34f,step*.38f,col,true)
            val points=f.history.mapNotNull{row->row.values[s]?.let{row.ms to it}}
            val low=points.minOfOrNull{it.second} ?:continue
            val hi=points.maxOf{it.second}
            val ref=primary.reference[s]
            val mid=(low+hi)/2;val span=max(hi-low,s.scale*.14f)*1.18f
            val y0=chartTop+41;val y1=bottom-55
            val xx=b0-26;val yy=(y0+y1)/2
            val gauge=RectF(xx-25,yy-25,xx+25,yy+25)
            label("0–"+s.scale.toInt()+s.unit,xx-28,yy+45,15f,64f,muted)
            label("−5s",a,y1-3,14f,45f,muted)
            label("0s",b0-66,y1-3,14f,42f,muted,true)
            pen.style=Paint.Style.STROKE;pen.strokeWidth=5f;pen.color=grid;c.drawArc(gauge,135f,270f,false,pen)
            pen.color=col;c.drawArc(gauge,135f,(abs(f.values.getValue(s))/s.scale).coerceIn(0f,1f)*270,false,pen)
            for(k in 0..2)line(a,y0+(y1-y0)*k/2,b0-60,y0+(y1-y0)*k/2,grid,1f)
            if(plan.on("History")){
                val path=Path()
                for((i,pt)in points.withIndex()){
                    val u=b0-60-(b0-a-60)*(f.ms-pt.first)/5000f
                    val v=yy-(pt.second-mid)*(y1-y0)/span
                    if(i==0||pt.first-points[i-1].first>380L)path.moveTo(u,v)else path.lineTo(u,v)
                }
                pen.color=col;pen.style=Paint.Style.STROKE;pen.strokeWidth=3f;c.drawPath(path,pen)
            }
            label("MIN "+display27(low)+"   MAX "+display27(hi),a,bottom-33,18f,step-88,muted)
            label(if(ref!=null)"REF "+display27(ref)+"    Δ "+display27(f.values.getValue(s)-ref) else "5 s   /   "+f.status,a,bottom-10,19f,step-32,col)
        }
        val cols=if(wide && aw<1010f)3 else 4
        val rows=(Signal27.entries.size+cols-1)/cols
        val row=(h-chartBottom-12)/rows;val cell=aw/cols
        val chartInk=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=1.8f}
        val mini=Path()
        for((j,s)in Signal27.entries.withIndex()){
            val left=ax+(j/rows)*cell;val up=chartBottom+(j%rows)*row
            val base=up+row*.76f
            rect(left,up,left+cell-4,up+row-2,if(j%rows%2==0)panel else 0xff0b1b2c.toInt(),4f)
            val show=plan.on("Channel traces") && plan.on("History") && f.values.containsKey(s)
            if(show){
                mini.reset()
                var open=false
                val ref=primary.reference[s] ?:f.values.getValue(s)
                val denom=max(.5f,min(s.threshold*3.5f,s.scale*.6f))
                for(sample in f.history){
                    val z=sample.values[s]
                    if(z==null){open=false;continue}
                    val u=left+cell*(.57f-(f.ms-sample.ms)*.095f/5000)
                    val v=up+row*(.50f-((z-ref)/denom).coerceIn(-.40f,.40f))
                    if(open)mini.lineTo(u,v)else mini.moveTo(u,v)
                    open=true
                }
                chartInk.color=tint(s);c.drawPath(mini,chartInk)
            }
            if(plan.on("Tracking quality"))primary.quality[s]?.let{q->
                line(left+3,up+row-4,left+3,up+row-4-(row-7)*q/100,if(q>=60)mint else amber,2f)
            }
            val usable=min(26f,row*.83f)
            val q=primary.quality[s] ?:0
            val name=when(s){
                Signal27.ASYM->"Brow diff";Signal27.FOREHEAD->"Forehead";Signal27.MIRROR->"Lip diff"
                Signal27.VIS->"Shoulder Q";Signal27.PRESS->"Lip press";Signal27.CLOSE->"Blink ms"
                Signal27.SLOPE->"Shldr tilt";Signal27.LIFT->"Shldr lift";Signal27.HEAD->"Head rate"
                Signal27.PUPIL_A->"Pupil A est.";Signal27.PUPIL_B->"Pupil B est."
                else->s.title
            }
            label(name,left+10,base,usable,cell*if(show).43f else .54f,if(s !in f.values)muted else if(q<50)amber else white)
            label(if(plan.on(s.name))value(s) else "off",left+cell-9,base,min(row*.87f,27f*plan.size/100f),cell*.39f,tint(s),true)
            if(s in f.values)keys.add(s.name)
        }
        // Registration marks for independent post-encode verification.
        rect(3f,h*.80f,12f,h*.90f,amber,1f)
        if(wide)rect(3f,h*.68f,12f,h*.78f,amber,1f)
        c.restore()
    }
}
