package com.sentongoharuna.pulse

import android.graphics.*
import kotlin.math.*

/** All measurements come from the ungraded viewfinder. Only the monitor's right half is simulated. */
internal object Scope31 {
    data class Frame(val image:Bitmap,val graph:Bitmap,val caption:String,val edge45:Int=0)
    fun render(b:Bitmap,x:Picture31,zebra:Boolean,peak:Boolean,split:Boolean,warm:Boolean,shadows:Boolean=false,channels:Boolean=false,zones:Boolean=false,light:Detail28?=null):Frame{
        val w=b.width;val h=b.height
        val raw=IntArray(w*h);b.getPixels(raw,0,w,0,0,w,h)
        val out=raw.clone()
        val hist=Array(3){IntArray(256)}
        val trace=IntArray(256*128)
        val luma=IntArray(w*h)
        var white=0;var black=0
        val scene=Scene31.scan(b)
        val basePlan=x.plan(Detail28(),warm)
        val preview46=light!=null && 120 in light.flags41
        val q=scene.resolve(if(preview46 && light!=null)basePlan.copy(flags41=light.flags41,indoor46=light.indoor46) else basePlan)
        val flags46=if(preview46)q.flags41 else emptySet()
        val adjust46=q.indoor46
        fun ramp46(a:Float,b:Float,v:Float):Float{
            val f=((v-a)/(b-a)).coerceIn(0f,1f)
            return f*f*(3f-2f*f)
        }
        for(i in raw.indices){
            val v=raw[i];val r=v shr 16 and 255;val g=v shr 8 and 255;val a=v and 255
            hist[0][r]++;hist[1][g]++;hist[2][a]++
            val y=(r*54+g*183+a*19) shr 8
            luma[i]=y
            trace[(127-y/2)*256+(i%w)*256/w]++
            if(y>=242)white++
            if(y<12)black++
        }
        for(i in raw.indices){
            val j=i%w;val k=i/w;val y=luma[i]
            val edge=if(j in 1 until w-1 && k in 1 until h-1)
                y-(luma[i-1]+luma[i+1]+luma[i-w]+luma[i+w])*.25f else 0f
            if(split && j>=w/2 && x.on){
                val v=raw[i];val r=v shr 16 and 255;val g=v shr 8 and 255;val a=v and 255
                val protect=if(q.protect29 && r>g && g>a).5f else 1f
                val cut=if(g>a && r>a)(r-a).coerceAtMost(68)*q.tint31*.004f*protect else 0f
                val shadow=min(y/28f,((148-y)/112f)).coerceIn(0f,1f)
                val sky=((y-158)/97f).coerceIn(0f,1f)
                val base=y+shadow*q.toe31*.34f-sky*q.roll31*.14f
                val shade=((219f-base)/130f).coerceIn(0f,1f)*(y/23f).coerceIn(0f,1f)
                val lift=base-y+base*(1f-base/255)*.006f*q.toe31*shade
                val sharp=(edge*q.fine*.009f).coerceIn(-6f,6f)*protect
                val strength=if(abs(edge)<6) -edge*q.smooth31*.008f else sharp
                val local=if(light==null || 19 !in light.flags41)0f else {
                    val u=j.toFloat()/w-light.px41;val v=k.toFloat()/h-light.py41
                    val patch=(1f-6f*(u*u+v*v)).coerceIn(0f,1f)
                    val flags=light.flags41
                    val skin=if(2 in flags && r>g && g>a)light.skin41*10 else 0f
                    val shadowLift=if(3 in flags)7f else 0f
                    val back=if(11 in flags && scene.bright>.045f)12f*patch else 0f
                    (skin+shadowLift+back)*shadow-(if(4 in flags)sky*4f else 0f)
                }
                val tone=y+local+lift+strength+(y-120)*(.00033f*q.structure+.0006f*q.haze31)
                fun channel(c:Int,t:Float)=(tone+(c-y)*(1+q.colour*.0032f*protect)+t).roundToInt().coerceIn(0,255)
                if(!preview46){
                    out[i]=Color.rgb(channel(r,-cut*.64f),channel(g,cut*.08f),channel(a,cut))
                }else{
                    val l=y/255f
                    val span46=(maxOf(r,g,a)-minOf(r,g,a))/255f
                    val neutral=1f-ramp46(.05f,.22f,span46)
                    val wb=neutral*ramp46(.045f,.23f,l)*(1f-ramp46(.80f,.965f,l))*199f
                    val temp=adjust46.temperature*wb
                    val tint=adjust46.tint*wb
                    var delta=0f
                    if(111 in flags46 && q.toe31>0)delta+=9.95f*adjust46.mid*ramp46(.12f,.38f,l)*(1f-ramp46(.44f,.79f,l))*protect
                    if(112 in flags46 && q.toe31>0)delta+=6.63f*adjust46.shadow*ramp46(.016f,.082f,l)*(1f-ramp46(.105f,.27f,l))
                    val top=((l-.67f)/.33f).coerceIn(0f,1f)
                    if(113 in flags46 && q.roll31>0)delta-=31.62f*adjust46.window*top*(1f-top)
                    var desat=if(114 in flags46 && q.roll31>0)neutral*.48f*ramp46(.8f,.985f,l) else 0f
                    if(117 in flags46 && q.colour>0)desat+=.135f*adjust46.yellow*ramp46(.09f,.43f,(min(r,g)-a)/255f)*(1f-ramp46(.04f,.21f,abs(r-g)/255f))
                    fun match(c:Int,t:Float)=channel(c,t+delta-(c-y)*desat)
                    out[i]=Color.rgb(match(r,-cut*.64f-temp+tint),match(g,cut*.08f-tint),match(a,cut+temp+tint))
                }
            }
            if(shadows && y<=22 && ((j-k) and 7)<3)out[i]=0xff506cfa.toInt()
            if(channels && (j+k)%6<2){
                val v=raw[i]
                val r=Color.red(v)>=250;val g=Color.green(v)>=250;val b0=Color.blue(v)>=250
                if(r || g || b0)out[i]=Color.rgb(if(r)255 else 0,if(g)255 else 0,if(b0)255 else 0)
            }
            if(peak && abs(edge)>15)out[i]=0xff41ffce.toInt()
            if(zebra && y>=242 && (j+k)%10<4)out[i]=0xffffab47.toInt()
            if(split && j==w/2)out[i]=Color.WHITE
        }
        val graph=Bitmap.createBitmap(560,160,Bitmap.Config.ARGB_8888)
        val c=Canvas(graph)
        c.drawColor(0xff08121e.toInt())
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        pen.color=0xff25384a.toInt()
        for(k in 0..4)c.drawLine(10f,15f+32*k,550f,15f+32*k,pen)
        val colours=intArrayOf(0xffff7766.toInt(),0xff6de7a8.toInt(),0xff60acff.toInt())
        val scale=hist.maxOf{it.maxOrNull() ?: 1}.coerceAtLeast(1)
        pen.strokeWidth=1.8f
        for(t in hist.indices){
            pen.color=colours[t]
            var last=142f
            for(i in 0..255){
                val next=142-126*sqrt(hist[t][i].toFloat()/scale)
                c.drawLine(9f+i,last,10f+i,next,pen);last=next
            }
        }
        for(i in trace.indices)if(trace[i]>0){
            pen.color=Color.argb(min(255,65+trace[i]*26),123,227,246)
            c.drawPoint(292f+i%256,15f+i/256,pen)
        }
        val monitor=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        monitor.setPixels(out,0,w,0,0,w,h)
        if(zones && w>=90 && h>=90){
            val overlay=Canvas(monitor)
            pen.textAlign=Paint.Align.CENTER;pen.textSize=minOf(w,h)*.058f
            for(j in 0..2)for(k in 0..2){
                var sum=0L;var count=0
                for(y in j*h/3 until (j+1)*h/3)for(i in k*w/3 until (k+1)*w/3){sum+=luma[y*w+i];count++}
                val cx=(k+.5f)*w/3;val cy=(j+.5f)*h/3
                val n=100*sum/(255*count)
                pen.color=0xcf06121c.toInt()
                overlay.drawRoundRect(cx-1.65f*pen.textSize,cy-pen.textSize,cx+1.65f*pen.textSize,cy+pen.textSize,4f,4f,pen)
                pen.color=if(n<20 || n>89)0xffffb260.toInt() else 0xffa2f7df.toInt()
                overlay.drawText("$n%",cx,cy+pen.textSize*.35f,pen)
            }
        }
        val edge45=Studio41.sharp42(luma,w,h)
        val advice=buildList<String>{
            if(light!=null){
                val active=light.flags41
                if(81 in active)add("Try "+when(scene.label){
                    "Warm interior"->"Interior";"Backlit"->"Backlit subject";"Low light"->"Night"
                    else->if(scene.bright>.12f)"Bright skyline" else if(scene.green>.12f)"Landscape" else "DU Natural"
                })
                if(82 in active)add(scene.advice40())
                if(83 in active){
                    var n=0;var offset=0L
                    for(i in raw.indices step 5){
                        val v=raw[i];val r=Color.red(v);val g=Color.green(v);val b=Color.blue(v)
                        if(g in 115..235 && maxOf(r,g,b)-minOf(r,g,b)<38){n++;offset+=r-b}
                    }
                    add(when{
                        n<raw.size/150->"No neutral reference"
                        offset>10*n->"Possible warm cast"
                        offset< -10*n->"Possible blue cast"
                        else->"Neutrals balanced"
                    })
                }
            }
        }.joinToString(" · ")
        return Frame(monitor,graph,
            (if(light!=null && 40 in light.flags41)"Edge strength "+Studio41.sharp42(luma,w,h)+"/255 · " else "")+
            scene.label+"    ·    Centre "+(scene.centre*100).roundToInt()+"%    ·    Shadows <5%   "+100*black/raw.size+"%    ·    Luma ≥95%   "+100*white/raw.size+"%"+(if(advice.isBlank())"" else "\n"+advice),edge45)
    }
}
