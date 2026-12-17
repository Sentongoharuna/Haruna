package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** The same resolution-independent drawing pass is used by PreviewView and the Media3 encoder. */
internal class Graphics27 {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val medium=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    private val nums=Typeface.create("sans-serif",Typeface.BOLD)
    private val code=Typeface.create("monospace",0)
    private val dark=0xe3091624.toInt()
    private val fine=0x8886a1b1.toInt()
    private val dim=0xffbcd0df.toInt()
    private val gold=0xffffc06c.toInt()
    private val white=0xfff2f9ff.toInt()
    private fun alpha(c:Int,v:Int)=(c and 0xffffff) or (v.coerceIn(0,255) shl 24)
    private val curves=listOf(
        listOf(10,109,67,103,54,21,162,127,234,93,132,58,172,136,150,149,176,148,152,377,400,378,379,365,397,288,361,323,454,356,389,251,284,332,297,338,10),
        listOf(33,160,159,158,133,153,145,144,33),listOf(362,385,386,387,263,373,374,380,362),
        listOf(70,63,105,66,107),listOf(336,296,334,293,300),listOf(9,168,6,1,98,2,327,1),
        listOf(61,39,37,0,267,269,291,405,17,181,61),listOf(78,81,13,311,308,317,14,87,78),
        listOf(105,9,334),listOf(234,50,98,61,172),listOf(454,280,327,291,397),listOf(17,152))
    fun draw(c:Canvas,f:Frame27,plan:Plan27,now:Long,preview:Boolean=false){
        val unit=min(c.width,c.height)/1080f
        if(unit<=0)return
        c.save();c.scale(unit,unit)
        val w=c.width/unit;val h=c.height/unit
        if(plan.opacity<100)c.saveLayerAlpha(0f,0f,w,h,plan.opacity*255/100)
        val accent=plan.tint
        val style=plan.style
        val minimal=style==4 || plan.density==0
        val landscape=w>h*1.15f
        val corner=when(style){1->25f;2->3f;3->6f;else->17f}
        val mono=style==1 || style==2
        val font=if(mono)code else medium
        val number=if(style==2)code else nums
        fun ink(col:Int,thick:Float=0f){
            p.color=col;p.strokeWidth=thick
            p.style=if(thick>0) Paint.Style.STROKE else Paint.Style.FILL
        }
        fun line(x:Float,y:Float,u:Float,v:Float,col:Int,b:Float=2f){ink(col,b);c.drawLine(x,y,u,v,p)}
        fun circle(x:Float,y:Float,r:Float,col:Int,b:Float=0f){ink(col,b);c.drawCircle(x,y,r,p)}
        fun panel(x:Float,y:Float,r:Float,b:Float,col:Int=dark,edge:Int=fine,rad:Float=corner){
            ink(col);c.drawRoundRect(x,y,r,b,rad,rad,p)
            if(edge!=0){ink(edge,1.65f);c.drawRoundRect(x,y,r,b,rad,rad,p)}
        }
        fun text(s:String,x:Float,y:Float,size:Float,col:Int=white,face:Typeface=font,maxW:Float=w,align:Paint.Align=Paint.Align.LEFT){
            if(maxW<=0)return
            ink(col);p.typeface=face;p.textAlign=align;p.textSize=size
            val length=p.measureText(s)
            if(length>maxW)p.textSize*=maxW/length
            c.drawText(s,x,y,p)
        }
        val edge=32f
        val top=if(preview)h*.175f else 36f
        val base=if(preview)h*.785f else h-36f
        val bottom=base-(if(minimal)86f else if(landscape)145f else 211f)
        val boxes=f.boxes.map{RectF(it.left*w,it.top*h,it.right*w,it.bottom*h)}
        val a=boxes.getOrNull(f.active)
        val signal=f.event?.signal
        val regional=f.regions47.firstOrNull()
        fun bracket(b:RectF,primary:Boolean){
            val r=RectF(b).apply{inset(-13f,-15f)}
            val tint=if(primary)accent else dim
            val length=(r.width()*.18f).coerceIn(21f,58f)
            for(i in 0..3){
                val dx=if(i%2==0)1f else -1f;val dy=if(i<2)1f else -1f
                val x=if(dx>0)r.left else r.right;val y=if(dy>0)r.top else r.bottom
                for(s in 0..1){
                    val col=if(s==0)0x9905121c.toInt() else tint
                    val b0=if(primary)5f else 3f
                    val sw=if(s==0)b0+3 else b0
                    line(x,y,x+dx*length,y,col,sw);line(x,y,x,y+dy*length,col,sw)
                }
                if(style==1 || style==2)circle(x+dx*10,y+dy*10,3.6f,tint)
            }
            if(primary && !minimal && plan.sweep45){
                val pos=(now%2200L)/2200f
                val y=r.top+r.height()*pos
                for(side in listOf(r.left,r.right)){
                    circle(side,y,9f,alpha(tint,70));circle(side,y,4f,tint)
                }
            }
            if(primary && !minimal){
                for(j in 1..9){
                    val y=r.top+r.height()*j/10f
                    for(side in listOf(-1,1)){
                        val x=if(side<0)r.left else r.right
                        line(x,y,x+side*(if(j==5)15f else 6f),y,alpha(tint,185))
                    }
                }
            }
        }
        for((i,b) in boxes.withIndex())if(plan.on("Face brackets") && (i==f.active || plan.on("Multi-person"))){
            bracket(b,i==f.active)
            if(i!=f.active && i in f.guests.indices && boxes.size>1){
                val x0=b.left.coerceIn(edge,w-165f)
                val y0=max(top+116f,b.top-62f)
                panel(x0,y0,x0+122,y0+38)
                text("G "+f.guests[i],x0+12,y0+28,23f,dim,code,95f)
            }
        }
        val header=if(style==3)"INTERVIEW   /   ON RECORD" else if(style==2)"DU   /   KINEMATICS" else "DU   /   INTERVIEW"
        val lab=style==2
        val rings=style==1
        val broadcast=style==3
        val status=plan.on("Tracking status")
        val clock=plan.on("Timestamps")
        val titleOn=plan.on("Interview title")
        val answerIndex=plan.marks.indexOfLast{it<=now}
        val guest=plan.speaker.ifBlank{"Interview Cam"}.take(38)
        val trackText=if(a==null)"SEARCH" else f.status.uppercase()+"   /   G"+(regional?.id ?: f.track)
        val timeLabel=if(clock)clock27(now) else ""
        val trackLabel=if(status)trackText else ""
        val phase=((now*plan.pace*(if(rings)1.4 else 1.0)/320000.0)%1).toFloat()
        if(!preview && broadcast) {
            if(titleOn){
                val y0=if(a!=null && a.bottom<bottom-257f)bottom-228f else top
                val b=if(answerIndex>=0)"ANSWER  "+(answerIndex+1) else "INTERVIEW"
                panel(edge,y0,edge+234,y0+48,accent,0,0f)
                text(b,edge+19,y0+33,25f,0xff071625.toInt(),nums,205f)
                panel(edge,y0+48,w*.69f,y0+126,0xf5081930.toInt(),0,0f)
                line(edge,y0+48,edge,y0+126,accent,8f)
                text(guest,edge+23,y0+101,41f,white,nums,w*.69f-edge-42)
            }
            if(clock || status){
                panel(w-edge-253,top,w-edge,top+82f,0xe909162a.toInt(),0,4f)
                text(timeLabel,w-edge-19,top+39,31f,white,code,210f,Paint.Align.RIGHT)
                text(trackLabel,w-edge-19,top+66,20f,accent,nums,214f,Paint.Align.RIGHT)
            }
        }else if(!preview && (lab || rings || minimal) && (titleOn || clock || status)){
            val rh=if(minimal)60f else 79f
            val margin=if(rings)w*.11f else edge
            panel(margin,top,w-margin,top+rh,if(lab)0xef081b28.toInt() else dark,fine,if(lab)0f else rh/2)
            val y0=top+rh*.5f+9
            val k=if(titleOn)guest+(if(answerIndex>=0)"  /  "+(answerIndex+1) else "") else ""
            text(k,margin+28,y0,if(lab)24f else 27f,white,if(lab)code else font,w*.39f-margin)
            if(status){
                line(w*.49f,top+17,w*.49f,top+rh-17,fine)
                text(trackLabel,w*.49f+18,y0,22f,accent,code,w*.23f)
            }
            text(timeLabel,w-margin-24,y0,24f,dim,code,w*.25f-margin,Paint.Align.RIGHT)
            if(lab){
                for(j in 0..40){
                    val xx=margin+(w-margin*2)*j/40f
                    line(xx,top+rh,xx,top+rh+if(j%5==0)17f else 7f,dark,1.9f)
                }
            }
        }else if(!preview && (plan.on("Interview title") || plan.on("Tracking status") || plan.on("Timestamps"))){
            val y=top
            val showTitle=plan.on("Interview title")
            val title=if(plan.speaker.isNotBlank())plan.speaker.take(38) else header
            val answer=plan.marks.indexOfLast{it<=now}
            if(showTitle){
                panel(edge,y,w*.54f,y+86f)
                line(53f,y+19,53f,y+67,accent,5f)
                text(title,74f,y+38,31f,white,if(style==3)nums else font,w*.54f-100)
                text(if(answer>=0)"ANSWER  "+(answer+1) else Plan27.looks[style].uppercase(java.util.Locale.US),74f,y+69,20f,accent,code,w*.54f-98)
            }
            if(plan.on("Tracking status") || plan.on("Timestamps")){
                panel(w*.56f,y,w-edge,y+86f)
                if(plan.on("Tracking status")){
                    circle(w*.56f+26,y+30,7f,if(a!=null)accent else gold)
                    text(if(a!=null)f.status.uppercase()+"   /   G"+(regional?.id ?:f.track) else "SEARCH",w*.56f+46,y+40,25f,white,font,w*.44f-103)
                }
                if(plan.on("Timestamps"))text(clock27(now),w*.56f+25,y+71,24f,dim,code)
            }
        }
        if(a==null || f.dots.isEmpty()){
            panel(w/2-273,bottom+18,w/2+273,bottom+86)
            text(f.status,w/2,bottom+62,30f,dim,font,510f,Paint.Align.CENTER)
        }else {
            fun x(i:Int)=f.dots[i].x*w
            fun y(i:Int)=f.dots[i].y*h
            Mesh47.draw(c,w,h,f,plan)
            val grid=if(minimal)0 else if(broadcast)1 else plan.density
            if(rings && plan.on("Face brackets")){
                val cx=a.centerX();val cy=a.centerY()
                val rr=max(a.width(),a.height())*.57f
                val arc=RectF(cx-rr,cy-rr,cx+rr,cy+rr)
                circle(cx,cy,rr,alpha(dark,135),3f)
                for(k in 0..71){
                    val angle=k*PI.toFloat()/36f
                    val dx=cos(angle);val dy=sin(angle)
                    val r0=rr+(if(k%6==0)21f else 7f)
                    line(cx+rr*dx,cy+rr*dy,cx+r0*dx,cy+r0*dy,if(k%6==0)accent else alpha(dark,150),2.3f)
                }
                if(plan.on("Scan")){
                    ink(accent,4f)
                    for(k in 0..3)c.drawArc(arc,phase*90+k*90,39f,false,p)
                }
            }
            if(lab && plan.on("Landmarks")){
                for(j in 0..8){
                    val fy=a.top+a.height()*j/8;val fx=a.left+a.width()*j/8
                    line(a.left,fy,a.right,fy,alpha(accent,59),1.5f)
                    line(fx,a.top,fx,a.bottom,alpha(accent,59),1.5f)
                }
            }
            if(plan.on("Landmarks") && grid>0 && !broadcast && !plan.on("Precision contours")){
                for((n,curve) in curves.withIndex()){
                    if(n>7 && grid<3 || n==0 && grid<2)continue
                    val col=alpha(accent,if(style==1)188 else if(n<=7)112 else 79)
                    for((i,j) in curve.zipWithNext()){
                        line(x(i),y(i),x(j),y(j),col,if(style==1)2.1f else 1.65f)
                        circle(x(i),y(i),if(style==2)2.8f else 2f,alpha(white,180))
                    }
                }
            }
            if(plan.on("Crosshairs") && grid>0 && !broadcast){
                for(k in listOf(468,473,1,152)){
                    val u=x(k);val v=y(k)
                    circle(u,v,9f,alpha(accent,205),1.8f)
                    line(u-15,v,u-5,v,accent);line(u+5,v,u+15,v,accent)
                    line(u,v-15,u,v-5,accent);line(u,v+5,u,v+15,accent)
                }
            }
            if(plan.on("Shoulder line") && f.dots.size>=481){
                line(x(478),y(478),x(479),y(479),alpha(accent,156))
                line(x(480),y(480),x(152),y(152),alpha(accent,132))
                if(f.dots.size>481)line(x(480),y(480),x(481),y(481),alpha(accent,154))
                for(k in 478..480){circle(x(k),y(k),9f,accent,2f);circle(x(k),y(k),3f,white)}
            }

            if(plan.on("Scan") && grid>0 && !broadcast && !rings){
                val sy=a.top+a.height()*phase
                line(a.left,sy,a.right,sy,alpha(accent,65),1.6f)
                for(u in listOf(a.left-13f,a.right+13f))line(u-8,sy,u+8,sy,accent,5f)
            }
            if(grid>0)for((i,energy) in f.heat){
                if(energy<.16f)continue
                val u=x(i);val v=y(i)
                if(plan.on("Movement heat") && !plan.on("Region targets")){
                    for(j in 1..4)circle(u,v,5f+j*9*energy,alpha(if(energy>.55f)gold else accent,(34*energy).toInt()))
                }
                if(energy>.42f && plan.on("Direction arrows") && f.heat.entries.count{it.value>energy}<5){
                    val d=f.delta.getValue(i)
                    val angle=atan2(d.y*h,d.x*w)
                    val tx=u+cos(angle)*36*energy;val ty=v+sin(angle)*36*energy
                    line(u,v,tx,ty,gold,2.6f)
                    for(side in listOf(-.63f,.63f))line(tx,ty,tx-cos(angle+side)*9,ty-sin(angle+side)*9,gold,2.4f)
                }
            }
            if(signal!=null && signal.point<f.dots.size && plan.on("Event captions")){
                val i=signal.point
                circle(x(i),y(i),19f+phase*13,gold,3f)
            }
            val start=if(preview)top else if(plan.on("Question captions") && plan.cues47.isNotEmpty())top+if(broadcast)195f else 154f else top+110f
            val lowerThird=broadcast && !preview && titleOn && a.bottom<bottom-257f
            val floor=bottom-if(lowerThird)244f else 102f
            val slots=when{minimal->2;boxes.size>1->4;broadcast->3;rings->4;grid==1->3;grid==2->5;else->8}
            val primary=listOf(Signal27.EYE,Signal27.GAP,Signal27.CHIN,Signal27.SLOPE,Signal27.BROW,
                Signal27.YAW,Signal27.IRIS,Signal27.NECK)
            val priorities=when(style){
                1->listOf(Signal27.EYE,Signal27.GAP,Signal27.IRIS,Signal27.ROLL)
                2->listOf(Signal27.YAW,Signal27.BROW,Signal27.EYE,Signal27.GAP,Signal27.PITCH,Signal27.CHIN,Signal27.SLOPE)
                3->listOf(Signal27.YAW,Signal27.GAP,Signal27.SLOPE)
                else->primary
            }
            if(plan.on("Eye indicators") && !minimal && !broadcast && grid>=2){
                for(s in listOf(Signal27.EYE_A,Signal27.EYE_B)){
                    val v=f.values[s] ?:continue
                    val cx=x(s.point);val cy=y(s.point)
                    val rr=(a.width()*.061f).coerceIn(17f,41f)
                    val bounds=RectF(cx-rr,cy-rr,cx+rr,cy+rr)
                    ink(alpha(dark,189),5f);c.drawArc(bounds,194f,152f,false,p)
                    ink(accent,3.4f);c.drawArc(bounds,194f,152f*(v/45f).coerceIn(0f,1f),false,p)
                }
            }
            val preferred=if(plan.on("Event priority"))listOfNotNull(signal)+priorities else priorities+listOfNotNull(signal)
            val queue=(preferred+primary+Signal27.entries).distinct().filter{it in f.values && it.point<f.dots.size}
            val used=mutableListOf<RectF>()
            if(plan.on("Leader lines")){
                val pad=20f
                val boxW=when(style){1->210f;2->254f;3->255f;4->182f;else->216f}
                val boxH=when(style){1->138f;2->108f;3->72f;else->86f}
                for(s in queue){
                    if(used.size>=slots)break
                    val u=x(s.point);val v=y(s.point)
                    if(v<start-80 || v>floor+122)continue
                    val preferLeft=if(boxes.size>1 && abs(a.centerX()-w/2)>.18f*w)a.centerX()<w/2 else when(s){
                        Signal27.BROW,Signal27.GAP,Signal27.SLOPE,Signal27.PITCH->false
                        Signal27.EYE,Signal27.CHIN,Signal27.YAW->true
                        else->u<w/2
                    }
                    val available=sequence {
                        for(gap in 0..5)for(left in listOf(preferLeft,!preferLeft))for(sign in listOf(-1,1)){
                            if(boxes.size>1 && left!=preferLeft && abs(a.centerX()-w/2)>.18f*w)continue
                            val x0=if(left)pad else w-pad-boxW
                            val anchor=when{
                                rings->a.centerY()+if(s==Signal27.EYE || s==Signal27.IRIS)-a.height()*.39f else a.height()*.39f
                                lab->a.centerY()+((used.size/2)-1.5f)*(boxH+22)
                                else->v
                            }
                            val y0=(anchor-boxH/2+gap*sign*(boxH+15)).coerceIn(start,max(start,floor-boxH))
                            yield(RectF(x0,y0,x0+boxW,y0+boxH))
                        }
                    }.firstOrNull {r->used.none{RectF.intersects(it,r)} && boxes.none{RectF.intersects(it,r)}}
                        ?:continue
                    used+=available
                    val r=available
                    val left=r.centerX()<w/2
                    val end=if(left)r.right else r.left
                    val mid=end+if(left)24 else -24
                    val col=regional?.colour(s) ?:if(s==signal)gold else accent
                    for(t in 0..1){
                        val colour=if(t==0)0x89081422.toInt() else alpha(col,222)
                        val sw=if(t==0)4.1f else 2.2f
                        line(u,v,mid,r.centerY(),colour,sw);line(mid,r.centerY(),end,r.centerY(),colour,sw)
                    }
                    circle(u,v,6f,dark);circle(u,v,4f,col)
                    val value=f.values.getValue(s)
                    val label=display27(value,s.unit)
                    val quality47=regional?.quality?.get(s)
                    val label47=if(plan.on("Tracking quality") && quality47!=null)s.title+" · "+quality47 else s.title
                    val fraction=(abs(value)/s.scale).coerceIn(0f,1f)
                    if(rings){
                        panel(r.left,r.top,r.right,r.bottom,dark,alpha(col,173),53f)
                        val mx=r.centerX();val my=r.top+58
                        val dial=RectF(mx-70,my-44,mx+70,my+44)
                        ink(fine,4f);c.drawArc(dial,191f,158f,false,p)
                        ink(col,6f);c.drawArc(dial,191f,158f*fraction,false,p)
                        text(label,mx,my+15,32f*plan.size/100,col,number,boxW-27,Paint.Align.CENTER)
                        text(label47.uppercase(),mx,r.bottom-23,22f,white,font,boxW-29,Paint.Align.CENTER)
                    }else if(broadcast){
                        panel(r.left,r.top,r.right,r.bottom,0xf3091930.toInt(),0,0f)
                        line(r.left,r.bottom-3,r.left+boxW*fraction,r.bottom-3,col,5f)
                        text(label47.uppercase(),r.left+12,r.top+26,21f,white,nums,boxW-29)
                        text(label,r.left+12,r.top+57,28f*plan.size/100,col,medium,boxW-27)
                    }else{
                        panel(r.left,r.top,r.right,r.bottom,dark,alpha(col,150))
                        text(label47.uppercase(),r.left+15,r.top+29,22f,dim,font,boxW-27)
                        text(label,r.left+15,r.top+68,34f*plan.size/100,col,number,boxW-30)
                        if(lab && plan.on("History")){
                            val cy=r.bottom-20
                            line(r.left+14,cy,r.right-14,cy,fine,1.3f)
                            var prev:PointF?=null
                            for(sample in f.history){
                                val t=(now-sample.ms)/2000f
                                if(t>1)continue
                                val reading=sample.values[s]?:continue
                                val q=PointF(r.right-14-t*(boxW-28),cy-15f*(reading/s.scale).coerceIn(-1f,1f))
                                prev?.let{line(it.x,it.y,q.x,q.y,col,2.6f)}
                                prev=q
                            }
                        }
                    }
                }
            }
            val gauges=when(style){
                1->listOf(Signal27.IRIS,Signal27.EYE,Signal27.BROW)
                2->listOf(Signal27.GAP,Signal27.CHIN,Signal27.PITCH)
                3->listOf(Signal27.YAW,Signal27.PITCH,Signal27.ROLL)
                else->listOf(Signal27.GAP,Signal27.YAW,Signal27.EYE,Signal27.SLOPE,Signal27.PITCH)
            }
            val chartKeys=((if(plan.on("Event priority"))listOfNotNull(signal) else emptyList())+gauges+queue).distinct().filter{it in f.values}
            if(!preview || h>1280){
                val note=if(plan.on("Event captions"))f.event else null
                if(note!=null || plan.on("Tracking status")){
                    panel(edge,bottom-82,w-edge,bottom-16)
                    val accent0=if(note!=null)gold else accent
                    text(if(note!=null)"CHANGE" else "TRACK  "+f.track,edge+21,bottom-40,23f,accent0,code,164f)
                    val caption=note?.let{time47(it.ms)+"  "+it.message} ?: (f.coverage+"   /   "+f.values.size+" readings   ·   "+f.boxes.size+(if(f.boxes.size==1)" face" else " faces"))
                    text(caption,edge+210,bottom-38,28f,white,font,w-edge*2-244)
                }
            }
            if(chartKeys.isNotEmpty()){
                val detail=f.detail?.takeIf{!minimal && plan.on("Detail zoom") && !landscape}
                val chartEnd=w-edge-(if(detail!=null)240 else 0)
                val n=min(chartKeys.size,if(landscape)5 else if(minimal)2 else 3)
                val cell=(chartEnd-edge)/n
                if(!rings)panel(edge,bottom,chartEnd,base,if(style==3)0xf40b2137.toInt() else dark)
                for((k,s) in chartKeys.take(n).withIndex()){
                    val u=edge+cell*k+19f;val end=u+cell-40
                    val col=regional?.colour(s) ?:if(s==signal)gold else accent
                    val value=f.values.getValue(s)
                    if(rings)panel(u-13,bottom,end+13,base,dark,alpha(col,138),40f)
                    if(k>0 && !rings)line(u-19,bottom+21,u-19,base-21,fine,1.5f)
                    text(s.title.uppercase(),u,bottom+if(minimal)33 else 42,23f,dim,font,cell-44)
                    text(display27(value,s.unit),u,bottom+when{minimal->69;landscape->82;else->100},(if(minimal || landscape)32f else 43f)*plan.size/100,
                        col,number,cell-if(minimal)48 else 102)
                    if(!minimal){
                        val y0=bottom+if(landscape)69 else 87
                        val cx=end-28
                        val amount=(abs(value)/s.scale).coerceIn(0f,1f)
                        if(style==2 || style==3){
                            for(i in 0..6)line(cx-15,y0+21-i*6,cx+17,y0+21-i*6,if(amount*7>i)col else fine,3.6f)
                        }else {
                            val arc=RectF(cx-23,y0-23,cx+23,y0+23)
                            ink(fine,5f);c.drawArc(arc,128f,284f,false,p)
                            ink(col,5f);c.drawArc(arc,128f,284f*amount,false,p)
                        }
                        if(!landscape && plan.on("Show peaks") && plan.on("History")){
                            val hi=f.history.mapNotNull{it.values[s]}.maxOrNull()
                            if(hi!=null)text("MAX "+display27(hi,s.unit),end,base-14,18f,dim,code,cell-95,Paint.Align.RIGHT)
                        }
                        if(plan.on("History")){
                            val center=base-if(landscape)33 else 58
                            val scale=if(landscape)19f else 35f
                            line(u,center,end,center,fine,1.3f)
                            if(plan.grid45)for(sec in 1..4){
                                val px=end-(end-u)*sec/5f
                                line(px,center-scale,px,center+scale,alpha(dim,72),1.6f)
                            }
                            var prev:PointF?=null;var last=-1L
                            for(sample in f.history){
                                val data=sample.values[s]?:continue
                                val tx=end-(now-sample.ms)*(end-u)/5000f
                                val ty=center-scale*(data/s.scale).coerceIn(-1f,1f)
                                if(tx<u)continue
                                val from=prev
                                if(from!=null && sample.ms-last<460L)line(from.x,from.y,tx,ty,col,3.1f)
                                prev=PointF(tx,ty);last=sample.ms
                            }
                            if(plan.on("Change trace")){
                                val whenMs=f.event?.takeIf{it.signal==s}?.ms
                                if(whenMs!=null){
                                    val xx=end-(now-whenMs)*(end-u)/5000f
                                    if(xx in u..end)line(xx,center-scale,xx,center+scale,gold,2.6f)
                                }
                            }
                            prev?.let{circle(it.x,it.y,4.8f,col)}
                            if(!landscape)text("5 s",u,base-14,17f,dim,code)
                        }
                    }
                }
                if(detail!=null){
                    panel(chartEnd+14,bottom,w-edge,base)
                    text("LIPS   /   CROP",chartEnd+31,bottom+42,21f,accent,code,186f)
                    val r=RectF(chartEnd+27,bottom+66,w-edge-13,base-22)
                    ink(white);c.drawBitmap(detail,null,r,p)
                }
            }
        }
        if(!preview && plan.on("Question captions")){
            val cue=plan.cues47.firstOrNull{it.caption(now).isNotBlank()}
            if(cue!=null){
                val y=top+if(broadcast)135f else 93f
                val full=cue.caption(now)
                val block=if(full.length<=61)full else {
                    val since=now-if(now<cue.q1)cue.q0 else max(0L,cue.a0)
                    val chunks=full.chunked(61);chunks[((since/2800)%chunks.size).toInt()]
                }
                panel(edge,y,w-edge,y+52)
                text(block,w/2,y+35,27f,white,font,w-edge*2-32,Paint.Align.CENTER)
            }
        }
        if(plan.opacity<100)c.restore()
        c.restore()
    }
}
