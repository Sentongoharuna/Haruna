package com.sentongoharuna.pulse

import java.io.File
import org.json.JSONObject
import kotlin.math.*

/** Portable SDR recipe, stored in the existing layer and take metadata. */
internal object Tone972 {
    const val prefix="t972."
    val channels=listOf("Master","Red","Green","Blue","Luma","Hue → Hue","Hue → Sat","Hue → Light","Light → Sat","Sat → Sat")
    val names=listOf("Neutral","Autumn Cinema","Autumn Soft","Autumn Pro","Golden Hour","Teal & Orange","Vintage Negative","Moody Cinema","Luxury Portrait","African Sun","Noir Cinema")
    val initial=linkedMapOf("Preset" to 0,"Amount" to 100,"Before" to 0,"Stock" to 0,"Mix" to 100,
        "Look B" to 0,"Blend" to 0,"Black" to 0,"White" to 255,"Contrast" to 0,"Pivot" to 128,
        "Toe" to 0,"Shoulder" to 0,"Shadow" to 0,"Middle" to 0,"Skin" to 0,"Hue" to 120,"Width" to 42,
        "Shift" to 0,"Colour" to 0,"Light" to 0,"Warm" to 0,"Teal" to 0,"Mono" to 0,
        "Red weight" to 30,"Green weight" to 59,"Blue weight" to 11,"Cube A" to 0,"Cube B" to 0)
    fun limits(key:String)=when(key){
        "Preset"->names.indices
        "Before","Mono"->0..1
        "Stock","Look B"->Prism942.names.indices
        "Black","White","Pivot"->0..255
        "Hue"->0..359
        "Width"->1..180
        "Shift"->-180..180
        "Contrast","Shadow","Middle","Colour","Light","Warm","Teal"->-100..100
        else->0..100
    }
    fun base()=initial.toMutableMap()
    fun key(c:Int,x:Int)="p$c.$x"
    fun preset(i:Int)=base().apply{
        this["Preset"]=i
        fun shape(vararg points:Int){points.toList().chunked(2).forEach{this[key(0,it[0])]=it[1]}}
        fun colour(warm:Int,teal:Int,skin:Int=45){this["Warm"]=warm;this["Teal"]=teal;this["Skin"]=skin}
        when(i){
            1,2,3->{
                shape(0,11,45,25,128,128,191,209,255,237)
                colour(24,28);this["Hue"]=96;this["Width"]=80;
                if(i==1){
                    this["Skin"]=79;this["Hue"]=106;this["Width"]=56
                    this["Warm"]=32;this["Teal"]=18;this["Toe"]=16;this["Shoulder"]=24
                    this[key(7,14)]=128;this[key(7,74)]=141;this[key(7,122)]=128
                }
                this["Shift"]=-66;this["Colour"]=-18
                this[key(6,24)]=155;this[key(6,60)]=128;this[key(6,145)]=101
                if(i==2){this["Amount"]=65;this["Skin"]=78}
                if(i==3){this["Contrast"]=25;this["Warm"]=39;this["Teal"]=46}
            }
            4->{colour(60,8);this["Shoulder"]=45;this["Middle"]=12}
            5->{colour(45,80,58);shape(0,5,53,37,167,181,255,246)}
            6->{colour(18,-15);this["Black"]=22;this["White"]=231;this[key(9,222)]=100}
            7->{colour(-14,44);this["Middle"]=-53;this["White"]=238;this[key(8,110)]=102}
            8->{colour(16,6,80);this["Shadow"]=23;this["Shoulder"]=60;this["Middle"]=17}
            9->{colour(32,20,69);this["Shoulder"]=74;this["Shadow"]=18;this["Colour"]=21}
            10->{this["Mono"]=1;shape(0,0,42,13,120,122,213,235,255,250)}
        }
    }
    fun encode(p:Map<String,Int>)=JSONObject().put("duTone",1).put("params",JSONObject(p)).toString()
    fun decode(text:String):MutableMap<String,Int>{
        require(text.length<=350000)
        val json=JSONObject(text)
        require(json.getInt("duTone")==1)
        val raw=json.getJSONObject("params")
        val m=base()
        val pattern=Regex("p[0-9]\\.([0-9]{1,3})")
        val lut=Regex("lut[AB]\\.([0-9]{1,4})")
        for(k in raw.keys()){
            val v=raw.getInt(k)
            require(when{
                k.startsWith(Film104.prefix)->Film104.valid(k,v)
                k.startsWith(Signature985.prefix)->Signature985.valid(k,v)
                k.startsWith(Colour983.prefix)->Colour983.valid(k,v)
                k.startsWith(Match982.prefix)->Match982.valid(k,v)
                k in initial->v in limits(k)
                pattern.matches(k)->k.substringAfter('.').toInt() in 0..255&&v in 0..255
                lut.matches(k)->k.substringAfter('.').toInt() in 0..4912&&v in 0..0xffffff
                else->false
            })
            m[k]=v
        }
        for(c in "AB")if(m.keys.any{it.startsWith("lut$c.")}||m.getValue("Cube $c")>0)
            require((0..4912).all{"lut$c.$it" in m})
        return m
    }
    fun from(l:Layer943)=l.p.filterKeys{it.startsWith(prefix)}.mapKeys{it.key.removePrefix(prefix)}
    fun put(l:Layer943,m:Map<String,Int>){
        l.p.keys.removeAll{it.startsWith(prefix)}
        m.forEach{(k,v)->l[prefix+k]=v}
    }
    fun knots(p:Map<String,Int>,c:Int)=sortedMapOf(0 to if(c<5)0 else 128,255 to if(c<5)255 else 128).apply{
        for(x in 0..255)p[key(c,x)]?.let{put(x,it)}
    }
    // Monotone cubic Hermite segments with harmonic tangents. No overshoot at turning points.
    fun table(p:Map<String,Int>,c:Int):DoubleArray{
        val pts=knots(p,c)
        val xs=pts.keys.toList()
        val y=pts.values.toList()
        val slope=DoubleArray(xs.size-1){(y[it+1]-y[it]).toDouble()/(xs[it+1]-xs[it])}
        fun tangent(i:Int):Double{
            if(i==0)return slope.first()
            if(i==xs.lastIndex)return slope.last()
            val a=slope[i-1];val b=slope[i]
            return if(a*b<=0)0.0 else 2*a*b/(a+b)
        }
        val result=DoubleArray(256)
        for(i in slope.indices){
            val h=xs[i+1]-xs[i]
            for(j in 0..h){
                val u=j.toDouble()/h;val f=1-u
                result[xs[i]+j]=y[i]*f*f*(1+2*u)+y[i+1]*u*u*(1+2*f)+h*u*f*(f*tangent(i)-u*tangent(i+1))
            }
        }
        return result
    }
    fun morph(a:Map<String,Int>,b:Map<String,Int>,c:Int,amount:Int):Map<Int,Int>{
        val l=table(a,c);val r=table(b,c)
        return (knots(a,c).keys+knots(b,c).keys).associateWith{x->
            (l[x]+(r[x]-l[x])*amount.coerceIn(0,100)/100.0).roundToInt().coerceIn(0,255)
        }
    }
    fun readCube(file:File,slot:Char):Map<String,Int>{
        val size=Render943.validate(file)
        val data=FloatArray(size*size*size*3)
        var index=0
        val spaces=Regex("\\s+")
        file.forEachLine{line->
            val a=line.substringBefore('#').trim().split(spaces)
            if(a.size==3&&a[0].toDoubleOrNull()!=null)for(s in a)data[index++]=s.toFloat()
        }
        require(index==data.size)
        val out=mutableMapOf<String,Int>()
        val v=DoubleArray(3)
        for(i in 0..4912){
            v[0]=i%17/16.0;v[1]=i/17%17/16.0;v[2]=i/289/16.0
            sample(data,size,v,1.0)
            out["lut$slot.$i"]=pack(v)
        }
        return out
    }
    fun pack(v:DoubleArray):Int{
        fun n(i:Int)=(255*v[i]).roundToInt().coerceIn(0,255)
        return (n(0) shl 16) or (n(1) shl 8) or n(2)
    }
    private fun sample(a:FloatArray,size:Int,v:DoubleArray,mix:Double){
        val m=size-1;val x=v[0].coerceIn(0.0,1.0)*m;val y=v[1].coerceIn(0.0,1.0)*m;val z=v[2].coerceIn(0.0,1.0)*m
        val r=min(m-1,x.toInt());val g=min(m-1,y.toInt());val b=min(m-1,z.toInt())
        for(c in 0..2){
            var sum=0.0
            for(k in 0..1)for(j in 0..1)for(i in 0..1){
                val w=(1-abs(x-r-i))*(1-abs(y-g-j))*(1-abs(z-b-k))
                sum+=a[3*(r+i+size*(g+j+size*(b+k)))+c]*w
            }
            v[c]+=(sum.coerceIn(0.0,1.0)-v[c])*mix
        }
    }
    class Engine(p:Map<String,Int>,private val isolate:Int=-1){
        val finish104=if(isolate<0)Film104.engine(p) else null
        val signature=if(isolate<0)Signature985.engine(p) else null
        private val colour=if(isolate>=0||p.keys.any{it.startsWith(Colour983.prefix)})Colour983.Engine(p,isolate) else null
        private val values=base().apply{putAll(p)}
        private val match=if(p["m98.version"]==1)Match982.Engine(p) else null
        private val unchanged=values.filterKeys{!it.startsWith(Match982.prefix)&&!it.startsWith(Colour983.prefix)&&!it.startsWith(Signature985.prefix)&&!it.startsWith(Film104.prefix)}==initial

        private fun n(k:String)=values.getValue(k)
        private val curves=Array(10){table(p,it)}
        private val cubes="AB".map{slot->if(n("Cube $slot")==0)null else FloatArray(4913*3){i->
            ((values.getValue("lut$slot.${i/3}") shr (16-8*(i%3))) and 255)/255f
        }}
        private fun curve(c:Int,u:Double):Double{
            val x=u.coerceIn(0.0,1.0)*255;val i=min(254,x.toInt())
            val a=curves[c]
            return (a[i]+(a[i+1]-a[i])*(x-i))/255
        }
        private fun delta(c:Int,x:Double)=curve(c,x)-128.0/255
        private fun luma(v:DoubleArray)=.2126*v[0]+.7152*v[1]+.0722*v[2]
        private fun stock(v:DoubleArray){
            if(n("Stock")!=0)Prism942.map(v,n("Stock"),n("Mix"))
            if(n("Look B")!=0)Prism942.map(v,n("Look B"),n("Blend"))
            cubes[0]?.let{sample(it,17,v,n("Cube A")*.01)}
            cubes[1]?.let{sample(it,17,v,n("Cube B")*.01)}
        }
        fun map(v:DoubleArray){
            if(n("Amount")==0 && isolate<0)return
            if(colour!=null||signature!=null||finish104!=null){
                val r=v[0];val g=v[1];val b=v[2]
                develop(v)
                signature?.map(v)
                colour?.map(v)
                finish104?.map(v,r,g,b)
                if(isolate<0 && n("Amount")<100){
                    val mix=n("Amount")*.01
                    v[0]=r+(v[0]-r)*mix;v[1]=g+(v[1]-g)*mix;v[2]=b+(v[2]-b)*mix
                }
            }else develop(v)
        }
        private fun develop(v:DoubleArray){
            if(match?.log==true){match.map(v);return}
            if(unchanged){match?.map(v);return}
            val r=v[0];val g=v[1];val b=v[2]
            match?.map(v)
            if(n("Before")==0)stock(v)
            val y=luma(v)
            val hue=Paint943.hue(v[0],v[1],v[2])
            val sat=maxOf(v[0],v[1],v[2])-minOf(v[0],v[1],v[2])
            val soft=(1-Paint943.delta(hue,n("Hue").toDouble())/n("Width")).coerceIn(0.0,1.0)
            val w=soft*soft*(3-2*soft)*min(1.0,sat*8)
            val protect=n("Skin")*.01*(1-Paint943.delta(hue,26.0)/32).coerceIn(0.0,1.0)*min(1.0,sat*9)
            val pivot=n("Pivot")/255.0
            val d=4*y*(1-y)
            val offset=curve(4,y)-y+d*((y-pivot)*n("Contrast")*.015+n("Middle")*.002+
                (1-y).pow(3)*n("Shadow")*.01)+n("Toe")*.001*(1-y).pow(4)-n("Shoulder")*.001*y.pow(4)
            for(i in 0..2){
                val f=curve(i+1,curve(0,v[i])+offset)
                v[i]=(n("Black")+(n("White")-n("Black"))*f)/255
            }
            val m=luma(v)
            val h=hue/360
            val a=Math.toRadians((360*delta(5,h)+w*n("Shift"))*(1-protect))
            val scale=1+(2*(delta(6,h)+delta(8,y)+delta(9,sat))+w*n("Colour")*.01)*(1-protect)
            val brightness=delta(7,h)*.75+w*n("Light")*.004
            val dr=v[0]-m;val db=v[2]-m
            val warm=(n("Warm")*y-n("Teal")*(1-y))*.002*(1-protect)
            val rr=(dr*cos(a)+db*sin(a))*scale+warm
            val bb=(db*cos(a)-dr*sin(a))*scale-warm
            v[0]=m+brightness+rr;v[2]=m+brightness+bb;v[1]=m+brightness-(.2126*rr+.0722*bb)/.7152
            if(n("Mono")!=0){
                val total=n("Red weight")+n("Blue weight")+n("Green weight")
                v.fill((v[0]*n("Red weight")+v[1]*n("Green weight")+v[2]*n("Blue weight"))/max(1,total))
            }
            for(i in 0..2)v[i]=v[i].coerceIn(0.0,1.0)
            if(n("Before")==1)stock(v)
            val mix=if(colour!=null||signature!=null||finish104!=null)1.0 else n("Amount")*.01
            v[0]=r+(v[0]-r)*mix;v[1]=g+(v[1]-g)*mix;v[2]=b+(v[2]-b)*mix
        }
    }
}
