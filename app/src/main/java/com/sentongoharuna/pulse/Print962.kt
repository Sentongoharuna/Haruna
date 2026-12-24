package com.sentongoharuna.pulse

import kotlin.math.*

/** Per-layer finishing controls. Build once per cube, never per camera frame.
 * The source is normalised Rec.709. Drive and printer lights work in linear light.
 * Secondary selections describe colours, not people, and store no image data. */
internal class Print962(layer:Layer943) {
    companion object {
        val profiles=listOf("Neutral","Soft print","Deep print","High key","Faded")
        val groups=listOf(
            listOf("Skin lock","Skin target","Skin sample","Skin width","Skin strength","Skin hue","Skin light"),
            listOf("Drive","Heat","Cast","Push","Separation"),
            listOf("Tonal bypass","Print density","Film contrast","Film colour","Compression","Toe","Shoulder","Grey","Stock tone","Tone mix"),
            listOf("Split","Shade hue","Light hue","Balance point","Sky guard","Swap"),
            listOf("Printer R","Printer G","Printer B","Printer link"))
        fun clear(l:Layer943,page:Int){ for(k in groups[page])l.p.remove(k) }
        fun pick(l:Layer943,r:Double,g:Double,b:Double):Boolean{
            if(maxOf(r,g,b)-minOf(r,g,b)<.025)return false
            l["Skin target"]=Paint943.hue(r,g,b).roundToInt()%360
            l["Skin sample"]=1
            l["Skin lock"]=1
            return true
        }
        fun create(l:Layer943)=if(l["Lab bypass"]==0 && groups.any{keys->keys.any{it in l.p}}) Print962(l) else null
    }
    private val lock=layer["Skin lock"]!=0
    private val centre=layer["Skin target"].toDouble()
    private val width=layer["Skin width"].coerceIn(5,90).toDouble()
    private val protect=layer["Skin strength"]*.01
    private val angle=layer["Skin hue"]*PI/180
    private val lift=layer["Skin light"]*.002
    private val drive=layer["Drive"]*.01
    private val temp=layer["Heat"]*.006
    private val tint=layer["Cast"]*.004
    private val push=layer["Push"]*.01
    private val pre=doubleArrayOf(drive+temp+tint,drive-tint,drive-temp+tint).map{2.0.pow(it)}
    private val separation=layer["Separation"]*.006
    private val tonal=layer["Tonal bypass"]==0
    private val density=layer["Print density"]*.002
    private val slope=layer["Film contrast"]*.008
    private val sat=1+layer["Film colour"]*.01
    private val compression=layer["Compression"]*.006
    private val toe=layer["Toe"]*.0016
    private val shoulder=layer["Shoulder"]*.0016
    private val grey=layer["Grey"]*.01
    private val profile=layer["Stock tone"]
    private val mix=layer["Tone mix"]*.01
    private val split=layer["Split"]*.0018
    private val point=layer["Balance point"]*.01
    private val sky=layer["Sky guard"]*.01
    private val invert=layer["Swap"]!=0
    private fun vector(hue:Int):DoubleArray {
        val a=hue*PI/180
        val q=doubleArrayOf(cos(a),cos(a-2*PI/3),cos(a+2*PI/3))
        val y=luma(q)
        for(i in q.indices)q[i]-=y
        return q
    }
    private val low=vector(layer["Shade hue"])
    private val high=vector(layer["Light hue"])
    // Twelve printer points per stop. Positive points increase output.
    private val lights=listOf("R","G","B").map{2.0.pow((layer["Printer $it"]+layer["Printer link"])/12.0)}
    private val lightOn=lights.any{it!=1.0}
    private fun luma(v:DoubleArray)=.2126*v[0]+.7152*v[1]+.0722*v[2]
    private fun unit(x:Double)=x.coerceIn(0.0,1.0)
    private fun smooth(x:Double)=unit(x).let{it*it*(3-2*it)}
    fun before(v:DoubleArray){
        if(drive!=0.0||temp!=0.0||tint!=0.0)
            for(i in 0..2)v[i]=unit(Prism942.signal(Prism942.linear(v[i])*pre[i]))
        val y=luma(v)
        val m=y+push*y*(1-y)*(.52*(y-.4)+.13)
        for(i in 0..2)v[i]=unit(m+(v[i]-y)*(1+separation*(1-abs(v[i]-y))))
    }
    private fun tone(y:Double):Double{
        val w=4*y*(1-y)
        val delta=y-grey
        val v=unit(y+w*(slope*delta-density)-compression*delta*abs(delta)*2+
            toe*(1-y).pow(3)-shoulder*y.pow(3))
        val curve=when(profile){
            1->.06+.89*v
            2->smooth(v)
            3->v+.48*v*(1-v)
            4->.12+.81*v
            else->v
        }
        return v+mix*(curve-v)
    }
    fun after(v:DoubleArray,r:Double,g:Double,b:Double){
        val key=Paint943.hue(r,g,b)
        val chroma=smooth((maxOf(r,g,b)-minOf(r,g,b))/.085)
        val y=luma(v)
        val t=if(tonal)tone(y) else y
        val satScale=if(tonal)sat else 1.0
        val pivot=smooth((t-point+.28)/.56)
        val h=if(invert)1-pivot else pivot
        val skyMask=chroma*smooth((55-Paint943.delta(key,210.0))/28)*smooth((y-.12)/.35)
        val weight=split*(1-sky*skyMask)*4*t*(1-t)
        for(i in 0..2){
            val c=unit(t+(v[i]-y)*satScale+weight*((1-h)*low[i]+h*high[i]))
            v[i]=if(lightOn)unit(Prism942.signal(Prism942.linear(c)*lights[i])) else c
        }
        val mask=chroma*smooth((width-Paint943.delta(key,centre))/(width*.55))
        if(mask<=0||(!lock&&angle==0.0&&lift==0.0))return
        if(lock){
            val f=mask*protect
            v[0]+=f*(r-v[0]);v[1]+=f*(g-v[1]);v[2]+=f*(b-v[2])
        }
        val l=luma(v)
        val u=v[0]-l; val w=v[2]-l
        val a=angle*mask
        val x=cos(a)*u-sin(a)*w
        val z=sin(a)*u+cos(a)*w
        val target=l+lift*mask*4*l*(1-l)
        v[0]=unit(target+x);v[1]=unit(target-(.2126*x+.0722*z)/.7152);v[2]=unit(target+z)
    }
}
