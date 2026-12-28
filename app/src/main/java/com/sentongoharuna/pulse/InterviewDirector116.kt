package com.sentongoharuna.pulse

import android.content.SharedPreferences
import android.graphics.*
import android.os.SystemClock
import android.view.MotionEvent
import java.util.Locale
import kotlin.math.*

/** Sparse off-subject measurements from the existing inference image. Never holds a camera buffer. */
internal class Background116 {
    private var previous=IntArray(0)
    private var last=0L
    fun check(image:Bitmap,boxes:List<RectF>,now:Long):String {
        val grid=IntArray(16*12){-1}
        var highlights=0;var changed=0;var used=0
        for(i in grid.indices){
            val x=(i%16+.5f)/16;val y=(i/16+.5f)/12
            if(boxes.any{abs(x-it.centerX())<it.width()*.86f && y>it.top-it.height()*.22f})continue
            val rgb=image.getPixel((image.width*x).toInt(),(image.height*y).toInt())
            val l=(Color.red(rgb)*3+Color.green(rgb)*6+Color.blue(rgb))/10
            grid[i]=l;used++
            if(l>242)highlights++
            val before=previous.getOrNull(i)?:-1
            if(before>=0 && abs(before-l)>46)changed++
        }
        val fresh=now-last<900;previous=grid;last=now
        return when{
            used<15->""
            highlights>used*.11f->"Bright background"
            fresh && changed>used*.14f->"Scene movement"
            else->""
        }
    }
}

internal class InterviewDirector116(private val prefs:SharedPreferences) {
    val on get()=prefs.getBoolean("director116",false)
    fun flag(k:String,default:Boolean=true)=prefs.getBoolean("d116$k",default)
    fun num(k:String,d:Int)=prefs.getInt("d116$k",d)
    val which get()=num("shot",1)
    val style get()=num("style",1)
    val shot get()=Presets116.shots[which].let{it.copy(fill=num("fill$which",it.fill),margin=num("margin$which",it.margin),lead=num("lead$which",it.lead))}
    val ink get()=Presets116.inks[num("ink",0)]
    val lineInk get()=Presets116.inks[num("lineInk",5)]
    private var engine=Framing116()
    private var faces=listOf<Subject116>()
    private var frame:Frame27?=null
    private var picture:Bitmap?=null
    private var scene=""
    private var audio:Double?=null
    private var zoom=floatArrayOf(1f,1f,1f)
    private var alertAt=0L
    private var tickerAt=0L
    private var warning=""
    private var hold=0L
    private var count=0
    private var crop=Crop116()
    private var limited=false
    private var active=-1
    private var note=""
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val type=Typeface.create("sans-serif-medium",0)
    private val mono=Typeface.create("monospace",Typeface.BOLD)
    private val hit=mutableMapOf<String,RectF>()
    private var moving:String?=null
    private var dx=0f;private var dy=0f
    private var wide=false
    private var dragging:RectF?=null
    private var w=1f;private var h=1f;private var d=1f
    private var low=0f;private var high=0f
    private val white=0xfff6faff.toInt()
    private val grey=0xffb5c7d5.toInt()
    private val red=0xffb00018.toInt()
    private fun key(id:String)=id+if(wide)"Wide" else "Phone"
    fun clear(){
        picture=null;frame=null;faces=emptyList();engine=Framing116();crop=Crop116()
        hit.clear();moving=null;dragging=null;hold=0L;count=0;scene="";warning="";tickerAt=0L
    }
    fun accept(f:Frame27,img:Bitmap?,background:String,level:Double?,range:FloatArray,slow:Boolean,now:Long){
        frame=f;picture=img;limited=slow;audio=level;zoom=range
        faces=f.boxes.mapIndexed{i,b->Subject116(f.guests.getOrNull(i)?:i,b.centerX(),b.top,b.width(),b.height(),f.lips116.getOrNull(i))}
        val s=shot
        val issue=when{
            faces.size>max(count,if(s.name=="Two")2 else 1)->"Extra face in frame"
            else->background
        }
        if(issue.isNotEmpty() && flag("background")){hold=now+2000;scene=issue}
        if(now>=hold || !flag("background"))scene=""
        count=faces.size
        val recovery=flag("recover")
        active=faces.getOrNull(f.active)?.id?:if(recovery)engine.recovered(faces) else -1
        crop=engine.follow(now,faces,active,s,(level?:0.0)>.028,flag("voice",false)&&s.name!="Two"&&active>=0,recovery)
        val target=faces.find{it.id==active}
        note=when{
            target==null->if(faces.isEmpty())"Waiting for guest" else "Tap guest to lock"
            s.name=="Two" && count<2->"Waiting for second guest"
            target.top<.035f->"Add headroom"
            target.top>.23f->"Reduce headroom"
            else->"Headroom "+(target.top*100).roundToInt()+"%"
        }
        val message=when{
            limited->"Analysis reduced"
            scene.isNotBlank()->scene
            (audio?:0.0)>.95->"Check mic level"
            f.low50->"Low light"
            target==null->note
            else->""
        }
        if(message!=warning && message.isNotBlank() && (alertAt==0L || now-alertAt>5000))alertAt=now
        warning=message
        if(tickerAt==0L)tickerAt=now
    }
    fun touch(e:MotionEvent,redraw:()->Unit):Boolean{
        val edit=flag("arrange",false)
        if(e.actionMasked==MotionEvent.ACTION_DOWN){
            val item=hit.entries.lastOrNull{it.value.contains(e.x,e.y)}?:return false
            if(!edit && item.key!="shotPanel")return false
            moving=item.key;dx=e.x-item.value.left;dy=e.y-item.value.top
            dragging=RectF(item.value)
        }
        val id=moving?:return false
        val box=dragging?:return false
        when(e.actionMasked){
            MotionEvent.ACTION_MOVE->if(edit){
                box.offsetTo((e.x-dx).coerceIn(0f,max(0f,w-box.width())),(e.y-dy).coerceIn(low,max(low,high-box.height())))
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                if(e.actionMasked==MotionEvent.ACTION_UP){
                    if(edit)prefs.edit().putFloat("d116x"+key(id),box.left/w).putFloat("d116y"+key(id),box.top/h).apply()
                    else if(hit[id]?.contains(e.x,e.y)==true)prefs.edit().putInt("d116shot",(which+1)%4).apply()
                }
                moving=null;dragging=null
            }
        }
        redraw();return true
    }
    private fun pen(col:Int,stroke:Float=0f):Paint=paint.apply{
        color=col;shader=null;pathEffect=null;style=if(stroke>0)Paint.Style.STROKE else Paint.Style.FILL
        strokeWidth=stroke;strokeCap=Paint.Cap.ROUND
    }
    private fun Canvas.txt(s:String,x:Float,y:Float,sz:Float,maxWidth:Float,col:Int=white,tech:Boolean=false){
        val p=pen(col);p.typeface=if(tech)mono else type;p.textSize=sz
        p.textSize*=min(1f,maxWidth/max(1f,p.measureText(s)))
        drawText(s,x,y,p)
    }
    private val metal by lazy { LinearGradient(0f,7f,0f,57f,0xff35414d.toInt(),0xff020609.toInt(),Shader.TileMode.CLAMP) }
    private fun Canvas.gauge(cx:Float,cy:Float,r:Float,value:Float?,label:String,colour:Int){
        val disk=pen(0xff0d1823.toInt())
        if(flag("bevel"))disk.shader=metal
        drawCircle(cx,cy,r,disk)
        drawCircle(cx,cy,r,pen(0xff627783.toInt(),r*.023f))
        for(i in 0..24){
            val a=(i*10+150)*PI/180
            val start=if(i%4==0).68f else .78f
            val x=cos(a).toFloat()*r;val y=sin(a).toFloat()*r
            drawLine(cx+x*start,cy+y*start,cx+x*.88f,cy+y*.88f,pen(if(i%4==0)white else grey,r*.032f))
        }
        if(value!=null){
            val a=(150+value.coerceIn(0f,1f)*240)*PI/180
            drawLine(cx,cy,cx+cos(a).toFloat()*r*.68f,cy+sin(a).toFloat()*r*.68f,pen(colour,r*.085f))
            drawCircle(cx,cy,.095f*r,pen(white))
        }
        txt(label,cx-r*.52f,cy+r*.57f,r*.34f,r*1.04f,white,true)
    }
    private fun Canvas.panel(id:String,x:Float,y:Float,width:Float,height:Float,content:Canvas.(Float,Float)->Unit){
        if(!flag(id))return
        val factor=minOf(num(id+"Size",100)/100f,(w-12*d)/(width*d),(high-low)/(height*d))
        if(factor<=0)return
        val scale=d*factor
        val bw=scale*width;val bh=scale*height
        val left=(prefs.getFloat("d116x"+key(id),x)*w).coerceIn(0f,max(0f,w-bw))
        val top=(prefs.getFloat("d116y"+key(id),y)*h).coerceIn(low,max(low,high-bh))
        val b=if(moving==id)dragging?:return else RectF(left,top,left+bw,top+bh)
        hit[id]=RectF(b)
        save();translate(b.left,b.top);scale(scale,scale)
        val fill=when(this@InterviewDirector116.style){4->0x100708;5->0x031619;else->0x071018}
        drawRoundRect(0f,0f,width,height,10f,10f,pen(fill or (num("alpha",88)*255/100 shl 24)))
        drawRoundRect(.5f,.5f,width-.5f,height-.5f,10f,10f,pen(if(flag("arrange",false))ink else 0x705c7e92,.8f))
        content(width,height)
        restore()
    }
    private fun Canvas.guides(f:Frame27){
        val stroke=d*num("weight",12)/10f
        val dash=if(flag("dotted",style==5))DashPathEffect(floatArrayOf(d*2,d*3),0f) else null
        if(flag("brackets"))faces.forEachIndexed{i,b->
            val box=f.boxes[i]
            val left=box.left*w;val right=box.right*w;val top=box.top*h;val bottom=box.bottom*h
            val col=if(b.id==engine.speaker)0xff00cc70.toInt() else if(b.id==active)ink else lineInk
            val len=minOf((right-left)*.32f,(bottom-top)*.32f,d*num("bracket",16))
            for(x in listOf(left,right))for(y in listOf(top,bottom)){
                val p=pen(col,stroke);p.pathEffect=dash
                drawLine(x,y,x+if(x==left)len else -len,y,p)
                drawLine(x,y,x,y+if(y==top)len else -len,p)
            }
            txt("T"+b.id,left,top-d*5,10*d,max(25*d,right-left),col,true)
        }
        if(flag("eyes")){
            val target=num("eye",38)*h/100
            if(which==3)faces.forEachIndexed{i,b->
                val measured=f.eyes116.getOrNull(i)?:return@forEachIndexed
                val markX=(b.x-b.w*.56f).coerceIn(.01f,.85f)*w
                val goal=num(if(b.x<.5f)"leftEye" else "rightEye",38)*h/100
                val delta=((measured*h-goal)*100/h).roundToInt()
                drawLine(markX,goal,markX+min(w*.13f,b.w*w),goal,pen(ink,d*1.6f))
                txt(if(abs(delta)<=3)"LEVEL" else if(delta>0)"↓ $delta%" else "↑ ${-delta}%",markX,goal-d*5,d*11,w*.13f,ink,true)
            }
            val p=pen(lineInk,d*.8f);p.pathEffect=DashPathEffect(floatArrayOf(6*d,6*d),0f)
            if(which!=3)drawLine(.05f*w,target,.95f*w,target,p)
            val eyes=f.dots
            if(eyes.size>263)for(j in listOf(33,263))drawCircle(eyes[j].x*w,eyes[j].y*h,d*3,pen(ink,d))
        }
        if(flag("mesh",style==2 || style==5) && !limited){
            val p=pen(lineInk,stroke*.82f);p.pathEffect=dash
            for(line in contours){
                val path=Path()
                line.forEachIndexed{i,j->val q=f.dots.getOrNull(j)?:return@forEachIndexed
                    if(i==0)path.moveTo(q.x*w,q.y*h) else path.lineTo(q.x*w,q.y*h)}
                drawPath(path,p)
            }
        }
    }
    private fun lens():String {
        val target=faces.find{it.id==active}?:return "Check subject distance"
        val wideShot=which==3 && faces.size>=2
        val ratio=if(wideShot) .8f/(faces.maxOf{it.x+it.w/2}-faces.minOf{it.x-it.w/2}).coerceAtLeast(.1f) else shot.fill/(100*target.h.coerceAtLeast(.02f))
        val z=(zoom[2]*ratio).coerceIn(zoom[0],zoom[1])
        val advice=when{
            ratio>1.25f->"Move closer"
            ratio<.82f->"Step back"
            else->"Hold distance"
        }
        return String.format(Locale.US,"%.1f×  /  %s",z,advice)
    }
    fun draw(canvas:Canvas,now:Long,rolling:Boolean,duration:Long,question:String,density:Float){
        val f=frame?:return
        w=canvas.width.toFloat();h=canvas.height.toFloat()
        wide=w/density>=650
        d=minOf(density,w/336f,h/455f)
        low=h*.137f;high=h*.744f
        hit.clear()
        if(d<=0)return
        with(canvas){
            guides(f)
            val left=if(wide).038f else .023f
            val right=if(wide).77f else 1f-128*d/w
            val warn=warning.isNotEmpty()
            panel("shotPanel",left,.157f,146f,46f){a,_->
                txt(if(rolling)"REC  "+clock27(duration) else "DIRECTOR   /   116",10f,15f,10f,a-24,if(rolling)0xffff3446.toInt() else ink,true)
                txt(shot.name+"    ›",10f,36f,18f,a-20)
            }
            if(style!=0 || flag("arrange",false)){
                panel("status",right,.157f,120f,46f){a,_->
                    txt(if(warn)"CHECK" else "COMPOSITION",10f,16f,10f,a-22,if(warn)0xffffb800.toInt() else lineInk,true)
                    txt(if(warn)warning else note,10f,35f,12f,a-18)
                    if(warn && flag("lamp")){
                        val age=now-alertAt
                        if(age !in 240..480 || limited)drawCircle(a-10,12f,3.2f,pen(red))
                    }
                }
                val portrait=h>w
                val pw=if(wide)143f else if(portrait)91f else 122f
                val ph=(pw*h/w).coerceIn(51f,if(wide)188f else 132f)
                panel("monitor",left,if(wide).275f else .282f,pw+10,ph+37){a,b->
                    val img=picture
                    if(img!=null && !limited){
                        val source=Rect((crop.x*img.width).toInt(),(crop.y*img.height).toInt(),((crop.x+crop.size)*img.width).toInt(),((crop.y+crop.size)*img.height).toInt())
                        val fit=min(pw/source.width(),ph/source.height())
                        val dx=source.width()*fit/2;val dy=source.height()*fit/2
                        val cy=19+ph/2
                        drawBitmap(img,source,RectF(a/2-dx,cy-dy,a/2+dx,cy+dy),pen(white))
                    }else txt("Reduced load",6f,b/2,12f,a-12,grey)
                    txt(if(engine.speaker>=0)"VOICE  T"+engine.speaker else "CROP  /  PREVIEW",6f,13f,9f,a-12,lineInk,true)
                    txt(if(flag("lens"))lens() else "Full master kept",6f,b-6,10f,a-12)
                }
                if(style!=3 || flag("arrange",false))panel("meters",right,.282f,120f,85f){a,_->
                    val yaw=f.values[Signal27.YAW]
                    val db=audio?.let{20*log10(it.coerceIn(.001,1.0))}
                    gauge(31f,32f,25f,yaw?.let{(it+90)/180},"YAW",ink)
                    gauge(89f,32f,25f,db?.let{(it.toFloat()+60)/60},"MIC",0xffff3149.toInt())
                    txt(yaw?.let{it.roundToInt().toString()+"°"}?:"—",16f,75f,12f,42f,white,true)
                    txt(db?.let{it.roundToInt().toString()+" dB"}?:"—",68f,75f,12f,44f,white,true)
                }
                val eye=f.dots.takeIf{it.size>263}?.let{(it[33].y+it[263].y)/2}
                val delta=eye?.let{(it*100-eyeGoal()).roundToInt()}
                val guide=when{
                    delta==null->"Eyes unavailable"
                    delta>3->"Tilt down  "+delta+"%"
                    delta< -3->"Tilt up  "+(-delta)+"%"
                    else->"Eyes aligned"
                }
                if(wide || style==2 || style==5 || flag("arrange",false))panel("command",right,if(wide).44f else .478f,120f,75f){a,_->
                    txt("TRACKS   "+faces.size,9f,16f,10f,a-18,lineInk,true)
                    txt(guide,9f,34f,12f,a-18)
                    txt(note,9f,50f,11f,a-18,grey)
                    txt(question,9f,66f,11f,a-18,ink)
                }
            }
            val tickerWidth=min(w/d*.94f,if(wide)630f else 418f)
            val parts=listOf(question,guideText(f),note,if(flag("lens"))lens() else "Full master",warning,scene,Presets116.profiles[num("profile",0)]).filter{it.isNotEmpty()}.distinct()
            panel("ticker",(1-tickerWidth*d/w)/2,.677f,tickerWidth,29f){a,b->
                val text=parts.joinToString("     •     ")+"     •     "
                txt(if(rolling)"REC" else "DU",9f,19f,11f,28f,if(rolling)0xffff3847.toInt() else ink,true)
                save();clipRect(41f,0f,a-7,b)
                if(limited || !flag("motion"))txt(warning.ifBlank{question+"   /   "+note},43f,19f,12f,a-51)
                else{
                    val p=pen(white);p.textSize=11.5f;p.typeface=mono
                    val width=p.measureText(text).coerceAtLeast(1f)
                    var x=43f-((now-tickerAt)*num("speed",28)/1000f)%width
                    while(x<a){drawText(text,x,19f,p);x+=width}
                }
                restore()
            }
        }
    }
    private fun eyeGoal()=if(which!=3)num("eye",38) else num(if((faces.find{it.id==active}?.x?:0f)<.5f)"leftEye" else "rightEye",38)
    private fun guideText(f:Frame27):String{
        if(!flag("eyes") || f.dots.size<=263)return ""
        val dy=((f.dots[33].y+f.dots[263].y)*50-eyeGoal()).roundToInt()
        return when{dy>3->"Tilt down";dy< -3->"Tilt up";else->"Eyes aligned"}
    }
    companion object {
        val contours=listOf(intArrayOf(10,109,67,103,54,21,162,127,234,93,132,58,172,136,150,149,176,148,152,377,400,378,379,365,397,288,361,323,454,356,389,251,284,332,297,338,10),
            intArrayOf(33,160,158,133,153,144,33),intArrayOf(362,385,387,263,373,380,362),
            intArrayOf(61,37,0,267,291,314,17,84,61),intArrayOf(168,6,1,2),intArrayOf(70,105,107),intArrayOf(336,334,300))
    }
}
