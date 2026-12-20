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


    private var inspectUs=-1L
    private var drawn=0
    private var insets=0
    private var expected=0
    private val keys=mutableSetOf<String>()
    fun record()=org.json.JSONObject().put("frames",drawn).put("crops",insets)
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
                for(y in 0 until b.height*72/100 step 2)
                    for(x in 12 until b.width*13/100 step 2){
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
        val fraction54=if(plan.on("Larger picture")) .73f else .80f
        val pictureBottom=h*fraction54
        val band=h-pictureBottom
        val heading=band*.14f
        val chartTop=pictureBottom+heading
        val chartBottom=if(wide)h-4 else chartTop+band*.325f
        val ledgerLeft=if(wide)w*.40f else 14f
        val ledgerTop=if(wide)chartTop else chartBottom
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
        val stamp=time47(f.ms)
        val quality=reg?.quality?.values?.takeIf{it.isNotEmpty()}?.average()?.roundToInt()
        val guest=if(valid)"G"+reg!!.id+"  /  "+f.status.uppercase()+"   "+(quality?.let{"Q $it/100"}?:"") else "SEARCH"
        // Keep the complete framing including shoulders. Outside rails take the insets.
        val fit=min(w*fraction54/b.width,pictureBottom/b.height)
        val x=(w-fit*b.width)/2;val y=(pictureBottom-fit*b.height)/2
        val picture=RectF(x,y,w-x,pictureBottom-y)
        c.drawColor(ink)
        fill(white);c.drawBitmap(b,null,picture,pen)
        label(plan.speaker.ifBlank{"DU   /   INTERVIEW"},16f,pictureBottom+heading*.68f,heading*.54f,w*.185f,sky)
        label(guest,w*.21f,pictureBottom+heading*.68f,heading*.54f,w*.25f,if(valid)mint else amber)
        label(stamp,w-14,pictureBottom+heading*.68f,heading*.54f,w*.155f,white,true,mono)
        if(!valid){
            paused++;waiting=true;lockedId=-1;lastPeak=null;crops.clear();ticks.clear()
            label("TRACKING PAUSED    /    "+f.status,42f,pictureBottom+band*.46f,37f,w-84,amber)
            label(if(plan.requireTap || plan.picks.isNotEmpty())"Manual lock enabled. Select a visible subject." else "Footage continues. Readings resume on detection.",42f,pictureBottom+band*.66f,28f,w-84)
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
        val burst=plan.on("Event magnifier") && (primary.ratios[peak] ?:0f)>=1f
        fun tint(s:Signal27)=if(s in f.values)primary.colour(s) else muted
        val sw=b.width.toFloat();val sh=b.height.toFloat()
        val fw=max(10f,face.width()*sw);val fh=max(10f,face.height()*sh)
        if(primary.id!=lockedId)ticks.clear()
        lockedId=primary.id
        FaceMarks53.draw(c,picture,f,plan)
        val ev=f.event
        if(ev!=null && ticks.lastOrNull()!=ev.ms)ticks.addLast(ev.ms)
        while(ticks.isNotEmpty() && f.ms-ticks.first()>10000)ticks.removeFirst()
        if(plan.on("History") && plan.on("Movement strip")){
            val base=chartTop-4
            line(15f,base,w-15,base,grid,3f)
            if(duration51>0)line(15f,base,15f+(w-30)*(f.ms.toFloat()/duration51).coerceIn(0f,1f),base,mint,3f)
            for(t in ticks)if(f.ms-t in 0..5000L){
                val px=w-16-(w-32)*(f.ms-t)/5000f
                line(px,base-7,px,base,amber,4f)
            }
        }
        val mark=plan.cues47.lastOrNull{it.phase(f.ms).isNotBlank()}
        val phase=mark?.phase(f.ms).orEmpty()
        val caption=if(plan.on("Question captions"))mark?.caption(f.ms).orEmpty() else ""
        val notice=if(ev!=null && plan.on("Event captions"))time47(ev.ms)+"    "+ev.message else if(primary.ready)"5 s history    /    Δ from baseline" else "Measuring baseline"
        val focus=primary.reference[peak]?.let{v->f.values[peak]?.let{peak.title+"  Δ "+display27(it-v,peak.unit)}}
        val info=(phase+" "+caption).trim().ifBlank{if(burst && focus!=null)focus else notice}
        label(info,w*.475f,pictureBottom+heading*.68f,heading*.52f,w*.34f,if(burst)amber else white)
        val ax=ledgerLeft;val aw=w-ax-10
        if(plan.on("Detail zoom")){
            data class Window(val name:String,val id:Int,val size:Float,val s:Signal27)
            val windows=listOf(Window("EYES",-1,.91f,Signal27.EYE),Window("EYE A",468,.34f,Signal27.EYE_A),
                Window("EYE B",473,.34f,Signal27.EYE_B),Window("BROWS",-2,1.03f,Signal27.BROW),
                Window("NOSE",1,.47f,Signal27.NOSE),Window("LIPS",13,.61f,Signal27.GAP),
                Window("CORNER A",61,.39f,Signal27.CORNER_A),Window("CORNER B",291,.39f,Signal27.CORNER_B),
                Window("JAW",-3,.86f,Signal27.CHIN),Window("FACE",-4,1.18f,Signal27.YAW),
                Window("CHEEKS",1,1.07f,Signal27.CHEEK_A),Window(if(burst)"2× "+peak.title.uppercase() else peak.title.uppercase(),peak.point,if(burst).28f else .56f,peak),
                Window("NOSTRIL A",98,.28f,Signal27.NOSTRIL_A),Window("NOSTRIL B",327,.28f,Signal27.NOSTRIL_B),
                Window("BROW A",105,.45f,Signal27.BROW_A),Window("BROW B",334,.45f,Signal27.BROW_B),
                Window("CHEEK A",50,.42f,Signal27.CHEEK_A),Window("CHEEK B",280,.42f,Signal27.CHEEK_B))
            expected+=windows.size
            val cw=w*(1f-fraction54)*.5f;val ch=pictureBottom/9
            for((j,z) in windows.withIndex()){
                val left=if(j<9)0f else w-cw;val up=(j%9)*ch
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
                val dst=RectF(left+7,up+7,left+cw-7,up+ch-min(ch*.30f,37f))
                if(z.id==-4){
                    val fw2=dst.height()*fw/fh
                    if(fw2<dst.width())dst.inset((dst.width()-fw2)*.5f,0f)
                }
                val widened=crops.draw(c,b,dst,f,plan,j,z.id,point,z.size,fw)
                insets++
                val col=if(j==11)amber else mint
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
                val short=if(j!=11)z.name else if(widened)"WIDER" else if(burst)"FOCUS" else "DETAIL"
                if(j==11){
                    rect(dst.left,dst.bottom-23,dst.right,dst.bottom,0xbd071321.toInt(),2f)
                    label(peak.title,dst.left+5,dst.bottom-6,17f,dst.width()-10,amber)
                }
                label(short,left+9,up+ch-9,min(21f,ch*.19f),cw*.43f,muted)
                label(value(z.s),left+cw-10,up+ch-9,min(25f,ch*.21f),cw*.43f,col,true)
            }
        }
        rect(2f,6f,12f,pictureBottom*.105f,mint,1f)
        val chartWidth=if(wide)ax-20 else w-24
        val charts=listOf(Signal27.EYE,Signal27.GAP,Signal27.YAW).plus(f.values.keys).distinct().filter{it in f.values}
        for((j,s) in charts.take(3).withIndex()){
            val step=chartWidth/3;val left=13+j*step;val right=left+step-6
            val bottom=chartBottom-7;val a=left+13;val b0=right-14
            val col=listOf(mint,amber,sky)[j]
            rect(left,chartTop,right,bottom,panel)
            label(s.title.uppercase(),a,chartTop+28,21f,step*.55f,white)
            label(value(s),b0,chartTop+31,30f,step*.38f,col,true)
            val points=f.history.mapNotNull{row->row.values[s]?.let{row.ms to it}}
            val low=points.minOfOrNull{it.second} ?:continue
            val hi=points.maxOf{it.second}
            val ref=primary.reference[s]
            val mid=(low+hi)/2;val span=max(hi-low,s.scale*.14f)*1.18f
            val y0=chartTop+45;val y1=bottom-60
            val xx=b0-26;val yy=(y0+y1)/2
            val gauge=RectF(xx-22,yy-22,xx+22,yy+22)
            pen.style=Paint.Style.STROKE;pen.strokeWidth=5f;pen.color=grid;c.drawArc(gauge,135f,270f,false,pen)
            pen.color=col;c.drawArc(gauge,135f,(abs(f.values.getValue(s))/s.scale).coerceIn(0f,1f)*270,false,pen)
            for(k in 0..2)line(a,y0+(y1-y0)*k/2,b0-60,y0+(y1-y0)*k/2,grid,1f)
            if(plan.on("History")){
                val path=Path()
                for((i,pt)in points.withIndex()){
                    val u=b0-60-(b0-a-60)*(f.ms-pt.first)/5000f
                    val v=yy-(pt.second-mid)*(y1-y0)/span
                    if(i==0 || pt.first-points[i-1].first>300L)path.moveTo(u,v)else path.lineTo(u,v)
                }
                pen.color=col;pen.style=Paint.Style.STROKE;pen.strokeWidth=3f;c.drawPath(path,pen)
            }
            label("MIN "+display27(low)+"   MAX "+display27(hi),a,bottom-33,19f,step-32,muted)
            label(if(ref!=null)"REF "+display27(ref)+"    Δ "+display27(f.values.getValue(s)-ref) else "5 s   /   "+f.status,a,bottom-10,19f,step-32,col)
        }
        val cols=if(wide)7 else 4
        val rows=(Signal27.entries.size+cols-1)/cols
        val row=(h-ledgerTop-6)/rows;val cell=aw/cols
        val chartInk=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=1.8f}
        val mini=Path()
        for((j,s)in Signal27.entries.withIndex()){
            val left=ax+(j/rows)*cell;val up=ledgerTop+(j%rows)*row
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
            val usable=min(25f,row*.81f)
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

        c.restore()
    }
}
