package com.sentongoharuna.pulse

import kotlin.math.*

/** Portable finishing block with a colour pass and a separately rendered optical pass. */
internal object Film104 {
    const val prefix="du104."
    val names=listOf("Wedding","Documentary","Interview","Music video","Commercial","Feature film","Autumn Cinema")
    val controls=listOf("Detail","Roll-off","Skin guard","Foliage","Sunlight","Grain","Texture","Halation","Bloom","Diffusion","Softness","Scatter")
    private val recipes=listOf(
        listOf(20,66,84,0,14,5,18,12,17,24,7,10),
        listOf(42,40,70,0,0,4,15,0,0,0,0,0),
        listOf(25,55,90,0,5,4,20,4,3,14,4,0),
        listOf(32,38,55,0,8,24,52,42,32,12,9,24),
        listOf(48,56,64,0,0,0,10,0,12,4,0,6),
        listOf(26,62,76,0,6,18,36,23,11,12,4,9),
        listOf(33,65,92,86,44,12,30,20,14,16,4,11))
    fun valid(key:String,v:Int)=when(key.removePrefix(prefix)){
        "Scene"->v in names.indices
        in controls->v in 0..100
        else->false
    }
    fun preset(i:Int)=controls.mapIndexed{n,k->prefix+k to recipes[i][n]}.toMap()+mapOf(prefix+"Scene" to i)
    fun engine(p:Map<String,Int>)=if((p[prefix+"Scene"]?:-1) in names.indices&&(p["Amount"]?:100)>0&&p["m98.log"]!=1)Finish(p) else null

    class Finish(p:Map<String,Int>){
        val scene=names[p.getValue(prefix+"Scene")]
        private val mix=(p["Amount"]?:100).coerceIn(0,100)*.01
        private val v=DoubleArray(controls.size){(p[prefix+controls[it]]?:0).coerceIn(0,100)*.01}
        private val roll=v[1];private val skin=v[2];private val sun=v[4];private val leaf=v[3]
        private val detail=v[0]*mix;private val grain=v[5]*mix;private val size=1.0+2.5*v[6]
        private val halo=v[7]*mix;private val bloom=v[8]*mix;private val mist=v[9]*mix
        private val soft=v[10]*mix;private val scatter=v[11]*mix
        private fun smooth(x:Double)=x.coerceIn(0.0,1.0).let{it*it*(3-2*it)}
        fun map(rgb:DoubleArray,r:Double,g:Double,b:Double){
            val peak=max(r,max(g,b))
            val sat=peak-min(r,min(g,b))
            val hue=Paint943.hue(r,g,b)
            val preserve=skin*smooth(1-Paint943.delta(hue,26.0)/37)*smooth(sat/(.018+.07*peak))
            val gold=leaf*smooth(1-Paint943.delta(hue,108.0)/64)*smooth(sat/.19)
            val y=.2126*r+.7152*g+.0722*b
            val warm=sun*smooth((y-.36)/.6)
            val target=.2126*rgb[0]+.7152*rgb[1]+.0722*rgb[2]
            val red=rgb[0]+gold*.32+warm*.068
            val green=rgb[1]-gold*.068+warm*.016
            val blue=rgb[2]-gold*.128-warm*.064
            val lift=(target-y)*.38
            val rr=red+(r+lift-red)*preserve
            val gg=green+(g+lift-green)*preserve
            val bb=blue+(b+lift-blue)*preserve
            val top=max(rr,max(gg,bb))
            val excess=max(0.0,top-.68)
            val scale=if(excess>0)(.68+excess/(1+roll*excess*2.15))/top else 1.0
            rgb[0]=(rr*scale).coerceIn(0.0,1.0)
            rgb[1]=(gg*scale).coerceIn(0.0,1.0)
            rgb[2]=(bb*scale).coerceIn(0.0,1.0)
        }
        // AGSL and external-texture GLSL share the same luminance-limited detail kernel.
        fun shader(agsl:Boolean,tex:String="",uv:String=""):String{
            val loc=if(agsl)"pos" else "gl_FragCoord.xy"
            val raw=if(agsl)"float3(source.rgb)" else "raw"
            return buildString{
                append("vec3 src104=$raw;vec3 c104=vec3(look);vec3 l104=vec3(0.2126,0.7152,0.0722);")
                fun sample(x:Int,y:Int)=if(agsl)"float3(frame.eval(pos+float2($x.0,$y.0)).rgb)"
                    else "texture2D($tex,$uv+vec2($x.0,$y.0)*duPixel104).rgb"
                for(d in listOf(1,4,10)){
                    if(d==1&&soft+detail==0.0||d==4&&mist+halo+bloom==0.0||d==10&&scatter==0.0)continue
                    append("vec3 a$d=0.25*("+listOf(sample(d,0),sample(-d,0),sample(0,d),sample(0,-d)).joinToString("+")+");")
                    when(d){
                        1->append("float e104=dot(src104-a1,l104);c104+=vec3(clamp(e104,-0.036,0.036)*${detail*.84}*smoothstep(0.004,0.024,abs(e104))*(1.0-smoothstep(0.10,0.36,abs(e104))))+${soft*.62}*(a1-src104);")
                        4->append("c104+=${mist*.29}*(a4-src104);c104+=(1.0-c104)*smoothstep(0.44,0.86,dot(a4,l104))*(${bloom*.4}*a4+${halo*.38}*vec3(1.0,0.22,0.04)*max(0.0,dot(a4-src104,l104)));")
                        10->append("c104+=(1.0-c104)*${scatter*.24}*a10*smoothstep(0.15,0.84,dot(a10,l104));")
                    }
                }
                if(grain>0){
                    val span=if(agsl)"$size" else "max(1.0,$size/(1080.0*max(duPixel104.x,duPixel104.y)))"
                    append("float y104=clamp(dot(c104,l104),0.0,1.0);float seed104=fract(sin(dot(floor($loc/$span),vec2(12.9898,78.233)))*43758.5453);c104+=vec3((seed104-0.5)*${grain*.19}*(0.18+3.28*y104*(1.0-y104)));")
                }
                append(if(agsl)"look=half3(clamp(c104,0.0,1.0));" else "look=clamp(c104,0.0,1.0);")
            }.let{if(agsl)it.replace("vec3","float3").replace("vec2","float2") else it}
        }
        fun delivery(f:Layer943,big:Boolean):Layer943{
            val out=Layer943(f.label,f.on,f.p.toMutableMap())
            fun add(k:String,t:Double){out[k]=(out[k]+(100*t).roundToInt()).coerceIn(0,100)}
            add("Sharp",detail*.8);if(detail>0)out["Guard"]=maxOf(78,out["Guard"])
            add("Bloom",bloom*.52);add("Halation",halo*.56)
            if(grain>0){
                add("Grain",grain*.37)
                out["Grain size"]=(size*(if(big)1.65 else 1.0)).roundToInt().coerceIn(1,5)
                out["Shadow grain"]=68;out["Highlight grain"]=36;out["Grain tone"]=68
            }
            return out
        }
        fun optics(g:StringBuilder){
            fun blend(tag:String,r:Double,a:Double,screen:Boolean=false){
                if(a<=0)return
                g.append(",split=2[raw$tag][low$tag];[low$tag]gblur=sigma=$r[blur$tag];[raw$tag][blur$tag]")
                g.append(if(screen)Optics963.screen((100*a).roundToInt()) else "blend=all_expr='A+$a*(B-A)'")
            }
            blend("Soft104",1.1,soft*.58)
            blend("Diff104",4.5,mist*.24)
            blend("Air104",13.0,scatter*.16,true)
        }
    }
}
