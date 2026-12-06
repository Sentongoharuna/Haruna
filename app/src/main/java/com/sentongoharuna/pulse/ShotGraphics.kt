package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.opengl.GLES20.*
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import kotlin.math.*

internal val shotEffects=listOf("Original","Soft blur","RGB glitch","3D tilt")
internal val shotTransitions=linkedMapOf("Dissolve" to "fade","Wipe left" to "wipeleft","Slide left" to "slideleft","Dip to black" to "fadeblack")

@androidx.annotation.OptIn(UnstableApi::class)
internal class ShotEffect(private val mode:Int,private val amount:Int):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1){
        private val shader=GlProgram("attribute vec2 p; varying vec2 uv; void main(){uv=(p+1.)*.5;gl_Position=vec4(p,0.,1.);}",
            """precision highp float;
            varying vec2 uv;
            uniform sampler2D frame;
            uniform float strength,mode,phase,aspect;
            void main(){
                vec2 v=uv; vec4 col=texture2D(frame,v);
                if(mode==1.){
                    vec4 sum=vec4(0.);float total=0.;
                    for(int j=-3;j<=3;j++){for(int i=-3;i<=3;i++){
                        vec2 d=vec2(float(i),float(j));float weight=exp(-dot(d,d)/5.);
                        sum+=texture2D(frame,clamp(v+d*vec2(1./aspect,1.)*.012*strength,0.,1.))*weight;total+=weight;
                    }}
                    col=sum/total;
                }else if(mode==2.){
                    float band=floor(v.y*24.);float stepTime=floor(phase*9.);
                    float noise=fract(sin(band*13.7+stepTime*17.3)*4482.);
                    v.x+=(noise>.72 ? (noise-.70)*.36 : 0.)*strength;
                    float shift=.025*strength;
                    col=vec4(texture2D(frame,v+vec2(shift,0.)).r,texture2D(frame,v).g,texture2D(frame,v-vec2(shift,0.)).b,1.);
                }else{
                    vec2 p=v-.5;float tilt=strength*(.65+.28*sin(phase*1.8));
                    float z=max(.2,1.-p.x*tilt);
                    vec2 q=vec2(p.x/(1.-.30*tilt),p.y)/z+.5;
                    col=texture2D(frame,clamp(q,0.,1.));
                    col.rgb*=1.-tilt*(.5-q.x)*.5;
                    if(min(q.x,q.y)<0. || max(q.x,q.y)>1.)col=vec4(.02,.025,.035,1.);
                }
                gl_FragColor=col;
            }""")
        private var ratio=1f
        init{shader.setBufferAttribute("p",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)}
        override fun configure(inputWidth:Int,inputHeight:Int):Size{ratio=inputWidth.toFloat()/inputHeight;return Size(inputWidth,inputHeight)}
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long){
            shader.use();shader.setSamplerTexIdUniform("frame",inputTexId,0)
            shader.setFloatUniform("strength",amount/100f);shader.setFloatUniform("mode",mode.toFloat())
            shader.setFloatUniform("phase",(presentationTimeUs%60000000L)/1000000f);shader.setFloatUniform("aspect",ratio)
            shader.bindAttributesAndUniforms();glDrawArrays(GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){try{super.release()}finally{shader.delete()}}
    }
}

internal object GraphicSticker {
    val presets=listOf("red arrow","gold star","blue camera","green check","white speech bubble","gold crown")
    private val colours=linkedMapOf("red" to 0xffec4458,"gold" to 0xffffbe42,"yellow" to 0xffffdd44,"green" to 0xff31bb79,
        "purple" to 0xffab79fc,"blue" to 0xff448ef0,"pink" to 0xffee79ac,"orange" to 0xfffb893e,"black" to 0xff282934,"white" to 0xfff3f3fa)
    private val motifs=mapOf("arrow" to "➜","star" to "★","check" to "✓","heart" to "♥","crown" to "👑","tower" to "🏙️",
        "building" to "🏢","crane" to "🏗️","microphone" to "🎙️","camera" to "📷","bubble" to "💬","uganda" to "🇺🇬","butterfly" to "🦋")
    private val pictographs by lazy {
        ((0x1f300..0x1faff)+(0x2600..0x27bf)).mapNotNull { cp ->
            Character.getName(cp)?.lowercase()?.let { name -> name to String(Character.toChars(cp)) }
        }
    }

    fun draw(description:String):Bitmap{
        val quoted=Regex("\"([^\"]+)\"").find(description)
        val words=description.replace(quoted?.value ?: "\u0000","").lowercase().split(Regex("[^a-z0-9]+")).filter{it.isNotEmpty()}
        val colour=(colours.entries.firstOrNull{it.key in words}?.value ?: 0xff4477c6).toInt()
        val ignored=colours.keys+listOf("a","an","and","the","of","with","sticker","badge","circle","round","square","outline","outlined","on","text","saying","label")
        val glyphs=words.filterNot{it in ignored}.mapNotNull { w-> motifs[w] ?: pictographs.firstOrNull{it.first==w}?.second ?:
            pictographs.firstOrNull{w.length>2 && w in it.first.split(' ')}?.second }.distinct().take(3)
        val caption=(quoted?.groupValues?.get(1) ?: if(glyphs.isEmpty())description else "").trim().take(64)
        val image=Bitmap.createBitmap(640,480,Bitmap.Config.ARGB_8888)
        val c=Canvas(image);val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=Color.WHITE
        val round="circle" in words || "round" in words
        fun badge(inset:Float){
            val rect=RectF(30+inset,24+inset,610-inset,456-inset)
            if(round)c.drawOval(rect,p) else c.drawRoundRect(rect,if("square" in words)16f else 85f,if("square" in words)16f else 85f,p)
        }
        badge(0f);p.color=colour;badge(12f)
        val ink=if(Color.red(colour)*.3+Color.green(colour)*.59+Color.blue(colour)*.11>145)Color.rgb(24,30,42) else Color.WHITE
        p.color=ink;p.textAlign=Paint.Align.CENTER;p.typeface=Typeface.DEFAULT_BOLD
        fun line(s:String,y:Float,limit:Float){
            p.textSize=limit
            val w=p.measureText(s);if(w>488)p.textSize*=488/w
            c.drawText(s,320f,y-(p.ascent()+p.descent())/2,p)
        }
        if(glyphs.isNotEmpty())line(glyphs.joinToString(" "),if(caption.isEmpty())240f else 180f,if(caption.isEmpty())220f else 155f)
        if(caption.isNotEmpty())line(caption,if(glyphs.isEmpty())240f else 330f,78f)
        return image
    }
}
