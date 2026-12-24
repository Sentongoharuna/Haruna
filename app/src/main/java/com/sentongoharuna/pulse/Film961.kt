package com.sentongoharuna.pulse

import kotlin.math.*

/** Creative stage in display-referred 709. Input transforms always run first.
 * IDs below 17 belong to the original 94.x library. Never reorder a released ID. */
internal object Film961 {
    const val FIRST=17
    const val DEFAULT=20
    val collections=listOf("Hollywood","African Cinema","Natural Skin","Luxury","Vintage Film",
        "Drama","Romance","Nature","Documentary","Monochrome")
    val ratios=listOf("Full","16:9","17:9","1.85:1","2.00:1","2.35:1","2.39:1","9:16")
    val aspects=listOf(0f,16f/9,17f/9,1.85f,2f,2.35f,2.39f,9f/16)
    // Contrast slope, colour density, mid-tone bias, toe lift, shadow and highlight RGB axes.
    data class Stock(val name:String,val note:String,val slope:Double,val density:Double,
        val bias:Double,val toe:Double,val sr:Double,val sb:Double,val hr:Double,val hb:Double,
        val foliage:Double=0.0,val skin:Double=0.0)
    val stocks=listOf(
        Stock("Hollywood Gold","Amber light · rich mids",1.17,1.04,.016,.007,-.016,.018,.057,-.073),
        Stock("Blockbuster","Teal shade · warm light",1.23,1.12,-.005,.002,-.090,.052,.081,-.066,-.18,.35),
        Stock("Epic Cinema","Deep blacks · bold colour",1.32,1.17,-.009,0.0,-.034,.028,.042,-.031),
        Stock("Kampala Gold","Sunlit skin · deep greens",1.14,1.09,.028,.009,.012,.002,.082,-.086,-.24,.55),
        Stock("Savannah","Earth tones · olive greens",1.10,.94,.021,.019,.058,-.037,.062,-.109,-.32),
        Stock("Nile","Cool water · clean whites",1.12,1.07,.009,.005,-.044,.087,.015,.002,-.22),
        Stock("Ebony","Open shadows · soft shoulder",.96,1.02,.034,.024,.006,.012,.021,-.019,-.12,.82),
        Stock("Portrait","Soft contrast · gentle colour",.93,.94,.025,.014,.016,.003,.034,-.028,-.08,.70),
        Stock("Melanin Gold","Luminous mids · warm edges",1.05,1.08,.037,.019,.035,-.013,.066,-.064,-.14,.68),
        Stock("Platinum","Cool neutrals · clear whites",1.04,.85,.024,.006,-.016,.026,.002,.012),
        Stock("Royal Gold","Dense blacks · burnished gold",1.26,1.02,.003,.001,.004,-.011,.090,-.107,-.20),
        Stock("Diamond","Bright clean colour · crisp detail",1.10,1.14,.033,.002,-.018,.019,.013,-.007),
        Stock("Retro 70","Warm fade · soft blacks",.84,.77,.010,.086,.083,-.062,.046,-.088,-.26),
        Stock("Classic 80","Muted warmth · lifted toe",.94,.85,.006,.057,.065,.008,.031,-.047),
        Stock("Memory 90","Pastel highlights · cool shadows",1.02,.92,.015,.041,-.016,.057,.041,-.027),
        Stock("Thriller","Low key · restrained colour",1.31,.64,-.038,.002,-.052,.033,-.010,.006),
        Stock("Midnight","Blue blacks · moonlit edges",1.20,.83,-.046,.008,-.067,.132,-.023,.066),
        Stock("Suspense","Green shadows · hard contrast",1.29,.76,-.022,.003,-.065,-.046,.016,-.017,.14),
        Stock("Romance","Soft warmth · pastel reds",.88,.91,.033,.032,.040,.014,.061,-.022,-.15,.40),
        Stock("Wedding","Neutral whites · luminous skin",.95,.99,.042,.017,.026,.004,.017,-.012,-.17,.68),
        Stock("Dream","Hazy pastels · raised blacks",.78,.72,.048,.071,.022,.056,.042,.015),
        Stock("Rainforest","Emerald foliage · cool shade",1.17,1.07,.005,.011,-.049,.009,.018,-.029,.16),
        Stock("Ocean","Cyan water · clear sky",1.09,1.16,.020,.005,-.079,.089,-.039,.027,-.05),
        Stock("Sunset","Copper light · amber shadows",1.12,1.13,.023,.010,.049,-.031,.124,-.136,-.27),
        Stock("Documentary","Balanced light · subtle contrast",1.055,.98,.005,.006,-.003,.005,.007,-.008),
        Stock("Newsroom","Neutral light · restrained colour",1.025,.94,.011,.001,0.0,0.0,0.0,0.0),
        Stock("True Colour","Delicate toe · near neutral",1.008,1.0,0.0,.002,0.0,0.0,0.0,0.0),
        Stock("Silver","Classic silver · lifted blacks",1.13,0.0,.005,.022,0.0,0.0,0.0,0.0),
        Stock("Noir","Strong monochrome · deep shade",1.52,0.0,-.034,0.0,0.0,0.0,0.0,0.0),
        Stock("Platinum Mono","Smooth grey · open shadows",.89,0.0,.026,.043,0.0,0.0,0.0,0.0)
    )
    val names=stocks.map{"DU "+it.name}
    fun valid(id:Int)=id-FIRST in stocks.indices
    fun stock(id:Int)=stocks[id-FIRST]
    fun captureRates(fixed:Collection<Int>)=fixed.filter{it in 12..240}.distinct().sorted()
    fun rate(nominal:Int,fractional:Boolean):Double {
        require(nominal in 1..240 && (!fractional || nominal in listOf(24,30,60)))
        return if(fractional)nominal*1000.0/1001.0 else nominal.toDouble()
    }
    fun period(nominal:Int,fractional:Boolean)=(1e9/rate(nominal,fractional)).roundToLong()
    fun exposure(nominal:Int,fractional:Boolean,angle:Int)=(1e9*angle/360/rate(nominal,fractional)).roundToLong()
    fun nearestShutter(fps:Int,mains:Int):Int {
        require(fps>0)
        if(mains !in listOf(50,60))return fps*2
        val period=2*mains
        val periods=(1..(period/fps)).minByOrNull{abs(it.toDouble()/period-.5/fps)}?:return 2*fps
        return (period.toDouble()/periods).roundToInt()
    }
    // Match the highp recorder shader below. Smooth chroma weights avoid hue boundaries.
    fun apply(v:DoubleArray,id:Int,mix:Int){
        val p=stock(id)
        val l=(.2126*v[0]+.7152*v[1]+.0722*v[2]).coerceIn(0.0,1.0)
        val w=4*l*(1-l)
        val green=((v[1]-max(v[0],v[2]))*4).coerceIn(0.0,1.0)
        val warm=((v[0]-v[1])*6).coerceIn(0.0,1.0)*((v[1]-v[2])*7).coerceIn(0.0,1.0)
        val sat=p.density*(1+p.foliage*green)
        val mid=l+w*((l-.5)*(p.slope-1)+p.bias)+p.toe*(1-l).pow(3)
        val r=w*(p.sr*(1-l)+p.hr*l)
        val b=w*(p.sb*(1-l)+p.hb*l)
        val strength=mix.coerceIn(0,100)*.01
        for(i in 0..2){
            val shift=when(i){0->r;1->-.29726*r-.10095*b;else->b}
            val c=v[i]-l
            val target=mid+c+(c*(sat-1)+shift)*(1-p.skin*warm)
            v[i]+=strength*(target.coerceIn(0.0,1.0)-v[i])
        }
    }
    private fun develop(id:Int,mix:Int):String{
        val p=stock(id)
        return """
            vec3 develop(vec3 v){
                float l=dot(v,vec3(.2126,.7152,.0722));
                float w=4.*l*(1.-l);
                float green=clamp((v.g-max(v.r,v.b))*4.,0.,1.);
                float warm=clamp((v.r-v.g)*6.,0.,1.)*clamp((v.g-v.b)*7.,0.,1.);
                float sat=${p.density}*(1.+ (${p.foliage})*green);
                float mid=l+w*((l-.5)*(${p.slope}-1.)+ (${p.bias}))+${p.toe}*pow(1.-l,3.);
                float r=w*mix(${p.sr},${p.hr},l);
                float b=w*mix(${p.sb},${p.hb},l);
                vec3 c=v-l;
                vec3 target=mid+c+(c*(sat-1.)+vec3(r,-.29726*r-.10095*b,b))*(1.-${p.skin}*warm);
                return mix(v,clamp(target,0.,1.),${mix.coerceIn(0,100)*.01});
            }
        """.trimIndent()
    }
    fun previewShader(id:Int,mix:Int)="""
        uniform shader frame;
        ${develop(id,mix).replace("vec3","float3")}
        half4 main(float2 pos){
            half4 raw=frame.eval(pos);
            return half4(half3(develop(float3(raw.rgb))),raw.a);
        }
    """.trimIndent()
    fun shader(id:Int,mix:Int,tex:String,uv:String):String{
        return """
            #extension GL_OES_EGL_image_external : require
            precision highp float;
            uniform samplerExternalOES $tex;
            uniform float uAlphaScale;
            varying vec2 $uv;
            ${develop(id,mix)}
            void main() {
                vec3 v=texture2D($tex, $uv).rgb;
                gl_FragColor=vec4(develop(v),uAlphaScale);
            }
        """.trimIndent()
    }
}
