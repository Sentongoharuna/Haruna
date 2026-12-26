package com.sentongoharuna.pulse

import kotlin.math.*

/** A second, independent print stage after the legacy stock. Keys live in the
 * tone recipe so monitoring, recorded metadata and Studio use the same table. */
internal object Signature985 {
    const val prefix="du985."
    data class Print(val name:String,val note:String,val slope:Double,val lift:Double,
                     val sat:Double,val shadows:Int,val sun:Int,val grain:Int,val guard:Int,val mist:Int=0)
    val looks=listOf(
        Print("Off","Keep the underlying grade",1.0,0.0,1.0,0,0,0,0),
        Print("DU Autumn Cinema Pro","Honey leaves · soft blacks",1.06,.042,.92,0x050609,0x1d1001,8,82),
        Print("DU Emerald Thriller","Jade shade · dense contrast",1.24,-.025,.82,0x001d13,0x0a0902,13,65),
        Print("DU Hollywood Teal & Orange","Teal shade · warm subjects",1.13,.003,1.07,0x001923,0x1e0d00,7,72),
        Print("DU Golden Africa","Earth reds · golden light",1.05,.018,1.09,0x0e0601,0x261602,7,88),
        Print("DU Midnight Blue","Ink shadows · restrained whites",1.15,-.018,.76,0x031439,0x020916,15,62),
        Print("DU Luxury Commercial","Clean whites · vivid products",1.14,-.006,1.16,0x000306,0x020200,0,68),
        Print("DU Romantic Cinema","Pastel warmth · gentle diffusion",.86,.047,.79,0x120815,0x1c0a03,4,58,18),
        Print("DU Documentary Natural","Quiet contrast · neutral colour",1.025,.005,.98,0x000201,0x030201,2,94),
        Print("DU Vintage 1970","Faded toe · amber print",.92,.086,.80,0x161004,0x241100,36,50),
        Print("DU Silver Monochrome","Channel mix · silver texture",1.19,.012,0.0,0,0,27,55)
    )
    val controls=listOf("Intensity","Contrast","Grain","Warmth","Separation","Skin protection","Red","Green","Blue")
    fun range(key:String)=when(key){
        "Look"->looks.indices
        "Contrast","Warmth"->-100..100
        "Separation"->0..200
        else->0..100
    }
    fun valid(key:String,v:Int):Boolean{
        val k=key.removePrefix(prefix)
        return (k=="Look"||k in controls)&&v in range(k)
    }
    fun index(p:Map<String,Int>)=(p[prefix+"Look"]?:0).coerceIn(looks.indices)
    fun label(p:Map<String,Int>)=looks[index(p)].name.takeIf{index(p)>0}
    fun value(p:Map<String,Int>,k:String):Int{
        val look=looks[index(p)]
        return (p[prefix+k]?:when(k){
            "Intensity","Separation"->100
            "Grain"->look.grain
            "Skin protection"->look.guard
            "Red"->34
            "Green"->52
            "Blue"->14
            else->0
        }).coerceIn(range(k))
    }
    fun select(p:MutableMap<String,Int>,id:Int){
        require(id in looks.indices)
        p.keys.removeAll{it.startsWith(prefix)}
        if(id>0)p[prefix+"Look"]=id
    }
    fun engine(p:Map<String,Int>)=if(index(p)==0||p["m98.log"]==1)null else Engine(p)
    class Engine(p:Map<String,Int>){
        val id=index(p)
        private val look=looks[id]
        private val mix=value(p,"Intensity")*.01
        private val spread=value(p,"Separation")*.01
        private val warm=value(p,"Warmth")*.0013
        private val guard=value(p,"Skin protection")*.01
        private val slope=look.slope+value(p,"Contrast")*.005
        private val weights=IntArray(3){value(p,controls[6+it])}
        private val total=weights.sum()
        private val amount=mix*(p["Amount"]?:100).coerceIn(0,100)*.01
        val grain=(value(p,"Grain")*amount).roundToInt()
        val mist=(look.mist*amount).roundToInt()
        private fun cast(rgb:Int):DoubleArray{
            val a=DoubleArray(3){((rgb shr (16-8*it)) and 255)/255.0}
            val m=a.average()
            return DoubleArray(3){a[it]-m}
        }
        private val shadow=cast(look.shadows)
        private val sun=cast(look.sun)
        fun map(v:DoubleArray){
            if(mix==0.0)return
            val r=v[0];val g=v[1];val b=v[2]
            val y=.2126*r+.7152*g+.0722*b
            val protect=guard*Mask984.skin(v,26,32)
            val bell=(4*y*(1-y)).coerceIn(0.0,1.0)
            val base=if(id==10&&total>0)(r*weights[0]+g*weights[1]+b*weights[2])/total else y
            val tone=base+(slope-1)*(base-.43)*bell+look.lift*(1-base).pow(2)-
                (if(id==5).15*y*y else if(id==9).045*y*y else 0.0)
            val hue=Paint943.hue(r,g,b)
            val foliage=if(id==1)(1-Paint943.delta(hue,108.0)/65).coerceIn(0.0,1.0)*min(1.0,(max(r,max(g,b))-min(r,min(g,b)))*5) else 0.0
            val earth=if(id==4)(1-Paint943.delta(hue,32.0)/40).coerceIn(0.0,1.0)*min(1.0,abs(r-b)*5) else 0.0
            val saturation=look.sat*(1-.60*foliage)*(1+.12*earth)
            for(i in 0..2){
                val tint=(shadow[i]*(1-y)*(1-y)+sun[i]*y*y)*(if(id==6||id==8)bell else .35+.65*bell)
                val split=if(id==10)(base-y)*(spread-1) else (v[i]-y)*saturation*(.64+.36*spread)+
                    (tint+foliage*(if(i==0).225 else if(i==1).04 else -.18)+earth*(1-i)*.038)*spread
                val mapped=tone+split+warm*(1-i)*bell
                // On silver protect facial luminance without bringing colour back.
                val safe=if(id==10)y else v[i]+(tone-y)*.32
                v[i]=(v[i]+mix*(mapped*(1-protect)+safe*protect-v[i])).coerceIn(0.0,1.0)
            }
        }
        fun agShader()=buildString{
            if(mist>0)append("look+=half(${mist/400.0})*(frame.eval(pos+float2(2,0)).rgb+frame.eval(pos-float2(2,0)).rgb+frame.eval(pos+float2(0,2)).rgb+frame.eval(pos-float2(0,2)).rgb-4.0*source.rgb);")
            if(grain>0)append("look+=half3(half(${grain*.005}*(fract(sin(dot(pos,float2(12.9898,78.233)))*43758.5453)-0.5)));")
        }
        fun glShader(tex:String,uv:String)=buildString{
            if(mist>0)append("look+=${mist/400.0}*(texture2D($tex,$uv+vec2(.002,0.)).rgb+texture2D($tex,$uv-vec2(.002,0.)).rgb+texture2D($tex,$uv+vec2(0.,.002)).rgb+texture2D($tex,$uv-vec2(0.,.002)).rgb-4.0*raw);")
            if(grain>0)append("look+=vec3(${grain*.005}*(fract(sin(dot(gl_FragCoord.xy,vec2(12.9898,78.233)))*43758.5453)-0.5));")
            append("look=clamp(look,0.0,1.0);")
        }
        fun spatial(pixels:IntArray,w:Int){
            if(grain==0&&mist==0)return
            val src=if(mist>0)pixels.clone() else pixels
            for(i in pixels.indices){
                val h=(i*1103515245+12345) xor (i*741103597 ushr 10)
                val noise=((h ushr 16)/65535.0-.5)*grain*1.275
                var c=-0x1000000
                for(s in 0..16 step 8){
                    val a=(src[i] shr s) and 255
                    val fog=if(mist>0&&i>=w&&i+w<src.size&&i%w in 1 until w-1){
                        fun ch(j:Int)=(src[j] shr s) and 255
                        ((ch(i-w)+ch(i+w)+ch(i+1)+ch(i-1))*.25-a)*mist*.01
                    }else 0.0
                    c=c or ((a+noise+fog).roundToInt().coerceIn(0,255) shl s)
                }
                pixels[i]=c
            }
        }
    }
}
