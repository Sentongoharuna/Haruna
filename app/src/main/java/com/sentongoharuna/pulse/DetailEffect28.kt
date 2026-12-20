package com.sentongoharuna.pulse

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect

/** SDR only. Source-size texture, local contrast and a fixed midtone curve, ahead of all typography. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class DetailEffect28(private val p:Detail28,private val room29:Float=0f):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1) {
        private val gl=GlProgram(
            """attribute vec2 position; varying vec2 uv;
            uniform float shiftX43,shiftY43,angle43,crop43,shear43,aspect43;
            void main(){
                float c=cos(angle43),s=sin(angle43);
                vec2 pt=position*.5*crop43;
                uv=vec2(c*pt.x-s*pt.y/aspect43+shiftX43+pt.y*shear43,s*pt.x*aspect43+c*pt.y+shiftY43)+.5;
                gl_Position=vec4(position,0.,1.);
            }""",
            """precision highp float;
            uniform sampler2D frame;
            varying vec2 uv;
            uniform sampler2D history42;
            uniform float mid46,black46,top46,lamps46,wb46,tint46,yellow46,edge46,reject46;
            uniform float bits42,depth42,near42,far42,zoom42,prior42;
            float option42(float i){return mod(floor(bits42/exp2(i)),2.);}
            uniform float face41,local41,roll41,glass41,amber41,white41,sx41,sy41,focus41;
            uniform float field40; uniform float dx,dy,spacing,fine,body,colour,lift,guard,room,protect,rangeMix;
            uniform float toe31,roll31,tint31,smooth31,haze31;
            const vec3 weights=vec3(.2126,.7152,.0722);
            float lum(vec2 v){return dot(texture2D(frame,clamp(v,0.,1.)).rgb,weights);}
            float ring(float r){
                vec2 h=vec2(dx*r,0.),v=vec2(0.,dy*r);
                return (lum(uv-h)+lum(uv+h)+lum(uv-v)+lum(uv+v))*.25;
            }
            // Work in the SDR signal domain. Keep a single correction for the entire take.
            vec3 recover(vec3 rgb){
                float l=dot(rgb,vec3(.299,.587,.114));
                vec2 uv0=(rgb.br-vec2(l))/vec2(1.772,1.402);
                float k=l*255.;
                float top=1.-smoothstep(207.,254.,k);
                float u=min(k*.416,49.)-3.*smoothstep(115.,171.,k);
                float v=min(k*.247,27.);
                vec2 neutral=uv0*255.+vec2(u,-v)*top;
                float extra=neutral.x*.79-neutral.y*.38;
                float atten=1.-.78*smoothstep(115.,189.,k)*smoothstep(0.,12.,extra);
                float chroma=(.64+.23*smoothstep(25.,83.,k)+.43*smoothstep(12.,34.,length(neutral)))*atten;
                chroma*=1.-.43*smoothstep(135.,246.,k);
                vec2 z=neutral*chroma/255.;
                vec3 delta=vec3(1.402*z.y,-.344136*z.x-.714136*z.y,1.772*z.x);
                float value=min(1.,(l*2.87)/(1.+1.87*l));
                value=mix(l,value,smoothstep(.005,.11,l));
                return clamp(vec3(value)+delta,0.,1.);
            }
            void main(){
                vec4 s=texture2D(frame,uv);
                float y=dot(s.rgb,weights);
                float a=ring(1.);
                float b=ring(max(1.5,2.5*spacing));
                float d=ring(5.5*spacing);
                float e=ring(14.*spacing);
                float span=abs(b-d)+.45*abs(d-e)+abs(a-b)+.6*abs(y-b);
                float mask=mix(1.,smoothstep(.006,.029,span),guard);
                float weight=smoothstep(.03,.17,y)*(1.-smoothstep(.72,.975,y));
                float cap=.026-.019*smoothstep(.05,.18,abs(y-b));
                float high=((y-a)*.78+(y-b)*.84+(b-d)*.35)*mask;
                float focus=clamp(high,-cap,cap)*fine-(y-a)*(1.-mask)*.3*guard*fine;
                float texture=clamp((d-e)*.38,-.024,.024)*(1.-smoothstep(.10,.28,abs(d-e)));
                float diff=(focus+body*texture)*weight;
                float x=max(0.,y-.018*body*(1.-y)*smoothstep(0.,.09,y));
                float tone=x+x*(1.-x)*(.62*lift+.60*body*(x-.5));
                vec3 chroma=s.rgb-vec3(y);
                float colourSafe=1.-smoothstep(.09,.34,max(abs(chroma.r),max(abs(chroma.g),abs(chroma.b))));
                vec3 outputRGB=vec3(tone+diff)+chroma*(1.+.32*colour*weight*colourSafe);
                // Limit added saturation and halos on warm midtones without identifying people.
                float warm=smoothstep(.012,.07,s.r-s.b)*smoothstep(-.045,.02,s.r-s.g)*
                    (1.-smoothstep(.10,.28,s.g-s.b))*smoothstep(.07,.24,y)*(1.-smoothstep(.73,.96,y));
                vec3 gentle=vec3(mix(y,tone,.80)+diff*.60)+chroma*(1.+.07*colour*weight);
                outputRGB=mix(outputRGB,gentle,warm*protect);
                if(room>0.){
                    vec3 fixedRoom=recover(s.rgb);
                    float fy=dot(fixedRoom,weights);
                    vec3 corrected=fixedRoom+vec3(.18*lift*fy*(1.-fy)+diff*.7);
                    outputRGB=mix(outputRGB,corrected,room);
                }
                // A fixed SDR curve avoids exposure jumps during a pan. Taper out when
                // the room correction has already recovered the lower part of the range.
                if(rangeMix>0. && room<1.){
                    float v=clamp(dot(outputRGB,weights),0.,1.);
                    float low=smoothstep(.015,.14,v)*(1.-smoothstep(.19,.55,v));
                    float high=smoothstep(.64,.975,y);
                    float amt=rangeMix*(1.-room);
                    vec3 raised=outputRGB+vec3(.061*amt*low);
                    outputRGB=mix(raised,s.rgb,amt*high);
                }
                // A small flat-field filter fades out at edges. Keep skin and saturated colours restrained.
                float flatness=1.-smoothstep(.005,.045,abs(y-a)+abs(a-b));
                float dim=1.-smoothstep(.12,.52,y);
                float neutral31=1.-smoothstep(.18,.53,max(abs(chroma.r),abs(chroma.b)));
                float protect31=1.-.54*protect*warm*smoothstep(.025,.13,s.r-s.g);
                float amber31=smoothstep(.025,.21,s.r-s.b)*smoothstep(-.015,.09,s.g-s.b);
                float cool31=tint31*amber31*neutral31*protect31*smoothstep(.015,.12,y)*(1.-smoothstep(.76,.99,y));
                outputRGB+=vec3(-.068,.012,.11)*cool31;
                outputRGB+=vec3((a-y)*flatness*smooth31*(.32+.65*dim));
                float micro31=clamp(y-e,-.056,.056)*(1.-smoothstep(.1,.31,abs(y-e)));
                outputRGB+=vec3(haze31*protect31*(micro31*.50+(y-.45)*.066)*weight);
                float value31=clamp(dot(outputRGB,weights),0.,1.);
                float low31=smoothstep(.006,.11,value31)*(1.-smoothstep(.14,.58,value31));
                outputRGB+=vec3(.135*toe31*low31);
                float sky31=smoothstep(.62,.99,y);
                outputRGB=mix(outputRGB,s.rgb,sky31*roll31*.92);
                outputRGB-=vec3(.056*roll31*smoothstep(.62,1.,clamp(dot(outputRGB,weights),0.,1.)));
                if(field40>.5){
                    // Monotone midtone expansion. Preserve true black and cap gain in the noise floor.
                    float v=clamp(dot(outputRGB,weights),0.,1.);
                    float shade=(1.-smoothstep(.35,.86,v))*smoothstep(.008,.09,y);
                    float t=toe31*shade;
                    float lift40=v*(1.-v)*(.50+.29*dim)*t;
                    float green40=smoothstep(.015,.11,s.g-max(s.r,s.b));
                    float edge40=clamp((y-a)*.51+(b-d)*.24,-.016,.016)*fine;
                    float relief=mix(.14,.52,green40)*edge40*mask*weight*protect31;
                    // Limit ringing on railings, text and sky silhouettes. Do not grey out skin.
                    outputRGB+=vec3(lift40+relief)+chroma*min(.42,lift40/max(y,.125))*.62;
                    float patch41=1.-smoothstep(.05,.39,distance(uv,vec2(sx41,sy41)));
                    float neutral=1.-smoothstep(.016,.141,length(chroma));
                    float zone=smoothstep(.028,.19,y)*(1.-smoothstep(.32,.68,y));
                    float lift41=zone*(face41*warm*.078+local41*(1.-smoothstep(.14,.53,e))*.042+focus41*patch41*.086);
                    outputRGB+=vec3(lift41)+chroma*lift41*.85;
                    outputRGB+=vec3(-.018,-.002,.025)*amber41*amber31*protect31*neutral31*weight;
                    outputRGB-=chroma*neutral*white41*.34*weight;
                    float top41=smoothstep(.69,.98,y);
                    outputRGB=mix(outputRGB,s.rgb,glass41*top41*smoothstep(.48,.85,e)*.45);
                    outputRGB-=vec3(.024*top41*roll41);
                    // Luminance detail, with independent texture bands. Global masks operate on pixels, not identities.
                    vec2 x42=vec2(dx,0.),y42=vec2(0.,dy);
                    float west=lum(uv-x42),east=lum(uv+x42),north=lum(uv-y42),south=lum(uv+y42);
                    float gradX=abs(east-west),gradY=abs(south-north);
                    float line42=smoothstep(.04,.15,abs(gradX-gradY));
                    float hi42=clamp(y-a,-.034,.034);
                    float mid42=clamp(a-d,-.038,.038);
                    float tex42=smoothstep(.009,.043,span)*(1.-smoothstep(.072,.21,span));
                    float farWeight=1.-patch41;
                    float optics=mix(1.,depth42,option42(0.));
                    float add42=hi42*(optics-1.);
                    add42+=option42(1.)*line42*farWeight*mid42*.43;
                    add42+=option42(2.)*green40*tex42*(hi42*.46+mid42*.37);
                    add42+=option42(3.)*tex42*(1.-line42)*hi42*.24;
                    add42+=option42(6.)*farWeight*clamp(y-e,-.082,.082)*.36;
                    add42+=option42(7.)*smoothstep(.4,.95,uv.y)*mid42*tex42*.27;
                    add42+=option42(8.)*smoothstep(.07,.23,span)*hi42*.48;
                    add42+=option42(9.)*smoothstep(.55,.87,b)*clamp(y-b,-.028,.028)*.52;
                    add42+=option42(12.)*zoom42*tex42*(mid42+hi42)*.34;
                    add42+=option42(16.)*tex42*dim*hi42*.31;
                    add42+=option42(17.)*line42*clamp(y-d,-.035,.035)*.62;
                    add42+=option42(18.)*texture*(1.-green40)*.72;
                    float localGain=mix(far42,near42,patch41);
                    float skinSafe=1.-.78*warm*option42(4.);
                    float lo53=min(y,min(min(west,east),min(north,south)));
                    float hi53=max(y,max(max(west,east),max(north,south)));
                    float directional53=abs(gradX-gradY)/(gradX+gradY+.001);
                    float grain53=abs(west+east-north-south);
                    // Resist isotropic shadow grain, leave directional detail intact.
                    add42*=1.-dim*(1.-directional53)*smoothstep(.012,.075,grain53)*.70;
                    add42+=zoom42*option42(12.)*directional53*mid42*tex42*.22;
                    float safe53=clamp(add42,lo53-y-.003,hi53-y+.003);
                    add42=mix(add42,safe53,option42(5.));
                    float extent=.035-.025*option42(5.)*smoothstep(.03,.1,span);
                    outputRGB+=vec3(clamp(add42*localGain,-extent,extent)*skinSafe*weight*fine);
                    if(option42(14.)>.5){
                        vec3 nc=(texture2D(frame,uv-x42).rgb+texture2D(frame,uv+x42).rgb+
                            texture2D(frame,uv-y42).rgb+texture2D(frame,uv+y42).rgb)*.25;
                        float rb53=max(abs(chroma.r-chroma.b),abs((chroma.r+chroma.b)*.5-chroma.g));
                        float fringe=smoothstep(.03,.15,rb53)*smoothstep(.08,.22,span)*
                            smoothstep(.018,.085,length(nc-vec3(dot(nc,weights))-chroma))*(1.-.65*warm);
                        outputRGB+=((nc-vec3(dot(nc,weights)))-chroma)*.31*fringe;
                    }
                    // Extra work for SDR deliveries only. Evaluate the masks on the
                    // source so that adjacent controls do not feed back into one another.
                    float midBand=smoothstep(.12,.38,y)*(1.-smoothstep(.44,.79,y));
                    float deepBand=smoothstep(.016,.082,y)*(1.-smoothstep(.105,.27,y));
                    float midLift=.039*mid46*midBand*(1.-.55*warm*protect);
                    float shadowLift=.026*black46*deepBand*(.60+.40*flatness);
                    outputRGB+=vec3(midLift+shadowLift);
                    float neutral46=1.-smoothstep(.043,.18,length(chroma));
                    float gate46=neutral46*smoothstep(.045,.23,y)*(1.-smoothstep(.80,.965,y));
                    outputRGB+=vec3(-wb46+tint46,-tint46,wb46+tint46)*gate46*.78;
                    float yellowMask=smoothstep(.09,.43,min(s.r,s.g)-s.b)*(1.-smoothstep(.04,.21,abs(s.r-s.g)));
                    outputRGB-=chroma*.135*yellowMask*yellow46;
                    // Compress only the bright shoulder, preserving the pure white endpoint.
                    float h46=clamp((y-.67)/.33,0.,1.);
                    outputRGB-=vec3(.031*top46*h46*(1.-h46)*4.);
                    float lampMask=smoothstep(.8,.985,y)*neutral46*lamps46;
                    outputRGB=mix(outputRGB,vec3(dot(outputRGB,weights)),lampMask*.48);
                    if(prior42>.5){
                        vec3 prev=texture2D(history42,uv).rgb;
                        float steady=1.-smoothstep(.017,.093,length(prev-outputRGB));
                        float gate=mix(1.,steady,option42(10.));
                        float moving46=smoothstep(.04,.14,abs(dot(prev,weights)-dot(outputRGB,weights)));
                        float edgeMask46=smoothstep(.026,.109,span)*(1.-smoothstep(.33,.70,span));
                        outputRGB+=vec3(clamp((y-a)*.35,-.013,.013)*moving46*edgeMask46*edge46*protect31);
                        float blend42=option42(11.)*gate*steady*mix(.17,.41,dim)*(1.-reject46*smoothstep(.016,.055,length(prev-outputRGB)));
                        // Clamp history to the current neighbourhood, including shot changes.
                        float cut53=1.-smoothstep(.019,.070,abs(dot(prev,weights)-y));
                        float trust53=cut53*(1.-.84*warm*option42(4.))*(1.-.7*line42);
                        vec3 clipped53=outputRGB+clamp(prev-outputRGB,vec3(-.037),vec3(.037));
                        outputRGB=mix(outputRGB,clipped53,blend42*trust53);
                        outputRGB+=vec3((a-y)*flatness*dim*steady*trust53*option42(11.)*.18);
                        outputRGB+=vec3((a-y)*flatness*dim*.25*steady*option42(10.)*trust53);
                    }
                    float ceiling=1.-max(outputRGB.r,max(outputRGB.g,outputRGB.b));
                    outputRGB+=vec3(min(0.,ceiling));
                }
                gl_FragColor=vec4(clamp(outputRGB,0.,1.),s.a);
            }"""
        )
        private var history=0
        private var full=false
        private var previousTime=Long.MIN_VALUE
        private var width42=0
        private var height42=0
        private fun release42(){
            if(history!=0)GLES20.glDeleteTextures(1,intArrayOf(history),0)
            history=0;full=false
        }
        private var x=1f;private var y=1f;private var step=1f
        init {gl.setBufferAttribute("position",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)}
        override fun configure(inputWidth:Int,inputHeight:Int):Size{
            release42()
            width42=inputWidth;height42=inputHeight
            if(!useHdr && p.field40 && (31 in p.flags41 || 32 in p.flags41 || (118 in p.flags41 && p.fine>0)) && inputWidth.toLong()*inputHeight<=9_000_000L){
                val name=IntArray(1)
                GLES20.glGenTextures(1,name,0);history=name[0]
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,history)
                for(i in intArrayOf(GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_TEXTURE_MAG_FILTER))
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,i,GLES20.GL_LINEAR)
                for(i in intArrayOf(GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_TEXTURE_WRAP_T))
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,i,GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D,0,GLES20.GL_RGBA,inputWidth,inputHeight,0,
                    GLES20.GL_RGBA,GLES20.GL_UNSIGNED_BYTE,null)
                full=GLES20.glGetError()==GLES20.GL_NO_ERROR
                if(!full)release42()
            }
            x=1f/inputWidth;y=1f/inputHeight;step=(minOf(inputWidth,inputHeight)/2160f).coerceIn(.48f,1.6f)
            return Size(inputWidth,inputHeight)
        }
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long){
            gl.use();gl.setSamplerTexIdUniform("frame",inputTexId,0)
            gl.setFloatUniform("dx",x);gl.setFloatUniform("dy",y);gl.setFloatUniform("spacing",step)
            gl.setFloatUniform("fine",p.fine*.01f);gl.setFloatUniform("body",p.structure*.01f)
            gl.setFloatUniform("colour",p.colour*.01f);gl.setFloatUniform("lift",p.light*.01f)
            gl.setFloatUniform("guard",if(p.guard)1f else 0f)
            gl.setFloatUniform("room",room29.coerceIn(0f,1f))
            gl.setFloatUniform("rangeMix",if(useHdr)0f else p.balance30*.01f)
            gl.setFloatUniform("protect",if(p.protect29)1f else 0f)
            gl.setFloatUniform("field40",if(p.field40 && !useHdr)1f else 0f)
            val keys=p.timeline40
            val i=if(keys.isEmpty())-1 else keys.indexOfFirst{it.first>=presentationTimeUs}.let{if(it<0)keys.lastIndex else it}
            val r=keys.getOrNull(i)
            val l=keys.getOrNull(i-1) ?: r
            val t=if(l==null || r==null || r.first==l.first)0f else
                ((presentationTimeUs-l.first).toFloat()/(r.first-l.first)).coerceIn(0f,1f)
            val blend=t*t*(3f-2f*t)
            val left=l?.second ?: p
            val right=r?.second ?: p
            gl.setFloatUniform("toe31",(left.toe31+(right.toe31-left.toe31)*blend)*.01f)
            gl.setFloatUniform("roll31",(left.roll31+(right.roll31-left.roll31)*blend)*.01f)
            gl.setFloatUniform("tint31",p.tint31*.01f)
            gl.setFloatUniform("smooth31",(left.smooth31+(right.smooth31-left.smooth31)*blend)*.01f)
            gl.setFloatUniform("haze31",p.haze31*.01f)
            fun enabled41(n:Int)=if(n in p.flags41)1f else 0f
            fun mix41(a:Float,b:Float)=a+(b-a)*blend
            gl.setFloatUniform("sx41",mix41(left.px41,right.px41))
            gl.setFloatUniform("sy41",mix41(left.py41,right.py41))
            gl.setFloatUniform("focus41",if(p.toe31==0)0f else mix41(left.relief41,right.relief41))
            gl.setFloatUniform("face41",if(p.toe31==0)0f else enabled41(2)*p.skin41)
            gl.setFloatUniform("local41",if(p.toe31==0)0f else enabled41(3))
            gl.setFloatUniform("roll41",if(p.roll31==0)0f else enabled41(4))
            gl.setFloatUniform("glass41",if(p.roll31==0)0f else enabled41(5))
            gl.setFloatUniform("amber41",if(p.tint31==0)0f else enabled41(8))
            gl.setFloatUniform("white41",if(p.tint31==0)0f else enabled41(9))
            val scene46=p.indoor46
            val light46=if(p.toe31>0)1f else 0f
            val high46=if(p.roll31>0)1f else 0f
            gl.setFloatUniform("mid46",enabled41(111)*scene46.mid*light46)
            gl.setFloatUniform("black46",enabled41(112)*scene46.shadow*light46)
            gl.setFloatUniform("top46",enabled41(113)*scene46.window*high46)
            gl.setFloatUniform("lamps46",enabled41(114)*high46)
            gl.setFloatUniform("wb46",if(p.tint31==0)0f else scene46.temperature)
            gl.setFloatUniform("tint46",if(p.tint31==0)0f else scene46.tint)
            gl.setFloatUniform("yellow46",if(p.colour==0)0f else enabled41(117)*scene46.yellow)
            gl.setFloatUniform("edge46",if(p.fine==0)0f else enabled41(118)*scene46.edge)
            gl.setFloatUniform("reject46",enabled41(119))
            val mask42=p.flags41.filter{it in 21..39}.fold(0){a,n->a or (1 shl (n-21))}
            gl.setFloatUniform("bits42",mask42.toFloat())
            gl.setFloatUniform("depth42",if(p.focus42<0f)1f else (1.42f-.13f*p.focus42).coerceIn(.69f,1.42f))
            gl.setFloatUniform("zoom42",((p.zoom42-1f)*.4f).coerceIn(0f,1f))
            gl.setFloatUniform("near42",p.front42);gl.setFloatUniform("far42",p.far42)
            gl.setFloatUniform("prior42",if(full && presentationTimeUs-previousTime in 1L..120000L)1f else 0f)
            gl.setSamplerTexIdUniform("history42",if(full)history else inputTexId,1)
            val motion43=Ride43.at(p.ride43,presentationTimeUs)
            gl.setFloatUniform("shiftX43",motion43[0]);gl.setFloatUniform("shiftY43",motion43[1])
            gl.setFloatUniform("angle43",motion43[2]);gl.setFloatUniform("shear43",motion43[3])
            gl.setFloatUniform("aspect43",width42.toFloat()/height42)
            gl.setFloatUniform("crop43",if(p.ride43.isEmpty())1f else .855f)
            gl.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
            if(full){
                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,history)
                GLES20.glCopyTexSubImage2D(GLES20.GL_TEXTURE_2D,0,0,0,0,0,width42,height42)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                previousTime=presentationTimeUs
            }
        }
        override fun release(){try{release42();super.release()}finally{gl.delete()}}
    }
}
