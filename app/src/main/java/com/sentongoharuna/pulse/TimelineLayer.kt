package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLES20.*
import android.opengl.GLUtils
import android.os.Build
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

internal val layerBlends=listOf("Normal","Multiply","Screen","Overlay")
internal val layerMasks=listOf("Whole layer","Ellipse","Rectangle","Freehand cutout","Person cutout")

internal data class TimelineLayer(val uri:String,val name:String,val photo:Boolean,val at:Long,val duration:Long,
    val scale:Int=40,val x:Int=75,val y:Int=75,val opacity:Int=100,val blend:Int=0,val mask:Int=0,
    val colour:Int?=null,val tolerance:Int=18,val points:List<Pair<Float,Float>> = emptyList()) {
    fun json()=JSONObject().put("uri",uri).put("name",name).put("photo",photo).put("at",at).put("duration",duration)
        .put("scale",scale).put("x",x).put("y",y).put("opacity",opacity).put("blend",blend).put("mask",mask)
        .put("colour",colour).put("tolerance",tolerance).put("points",JSONArray(points.map { listOf(it.first,it.second) }))
    companion object {
        fun read(o:JSONObject)=TimelineLayer(o.getString("uri"),o.getString("name"),o.getBoolean("photo"),o.getLong("at"),o.getLong("duration"),
            o.getInt("scale"),o.getInt("x"),o.getInt("y"),o.getInt("opacity"),o.getInt("blend"),o.getInt("mask"),
            if(o.has("colour") && !o.isNull("colour"))o.getInt("colour") else null,o.getInt("tolerance"),o.getJSONArray("points").let { a ->
                (0 until a.length()).map { a.getJSONArray(it) }.map { it.getDouble(0).toFloat() to it.getDouble(1).toFloat() }
            })
    }
}

internal fun layerPhoto(context:Context,uri:Uri,maxSize:Int):Bitmap {
    fun stream()=requireNotNull(context.contentResolver.openInputStream(uri))
    val size=BitmapFactory.Options().apply { inJustDecodeBounds=true }
    stream().use { BitmapFactory.decodeStream(it,null,size) }
    var sample=1
    while(maxOf(size.outWidth,size.outHeight)/sample>maxSize*1.5) sample*=2
    val image=stream().use { requireNotNull(BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize=sample; inPreferredConfig=Bitmap.Config.ARGB_8888 })) }
    val exif=runCatching { stream().use { androidx.exifinterface.media.ExifInterface(it) } }.getOrNull()
    if(exif==null || (!exif.isFlipped && exif.rotationDegrees==0)) return image
    val matrix=Matrix().apply { if(exif.isFlipped) setScale(-1f,1f);postRotate(exif.rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(image,0,0,image.width,image.height,matrix,true).also { if(it!==image) image.recycle() }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal class CompositeLayer(private val layer:TimelineLayer,private val startMs:Long,private val exporting:Boolean):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1) {
        private val program=GlProgram("attribute vec2 p; varying vec2 uv; void main(){uv=(p+1.0)*0.5;gl_Position=vec4(p,0.,1.);}",
            """precision highp float;
            varying vec2 uv;
            uniform sampler2D base,front,matte;
            uniform vec2 extent,center;
            uniform vec3 keyColor;
            uniform float opacity,mode,mask,keyOn,tolerance;
            void main(){
                vec4 bg=texture2D(base,uv);
                vec2 v=(uv-center)/extent+0.5;
                if(opacity==0. || min(v.x,v.y)<0. || max(v.x,v.y)>1.) { gl_FragColor=bg;return; }
                vec2 src=vec2(v.x,1.-v.y);
                vec4 fg=texture2D(front,src);
                vec3 c=clamp(fg.rgb/max(fg.a,0.001),0.,1.);
                float a=fg.a*opacity;
                if(mask==1.) a*=1.-smoothstep(.97,1.,length((v-.5)*2.));
                if(mask==2.) a*=1.-smoothstep(.78,.80,max(abs(v.x-.5),abs(v.y-.5))*2.);
                if(mask>=3.) a*=texture2D(matte,src).r;
                if(keyOn>.5) a*=smoothstep(tolerance,tolerance+.045,distance(c,keyColor));
                vec3 b=bg.rgb;
                vec3 mixed=c;
                if(mode==1.) mixed=b*c;
                if(mode==2.) mixed=1.-(1.-b)*(1.-c);
                if(mode==3.) mixed=mix(2.*b*c,1.-2.*(1.-b)*(1.-c),step(vec3(.5),b));
                gl_FragColor=vec4(mix(b,mixed,a),bg.a);
            }""")
        private val textures=IntArray(2)
        private val reader=if(layer.photo)null else MediaMetadataRetriever().apply {setDataSource(context,Uri.parse(layer.uri))}
        private val person=lazy { Segmentation.getClient(SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).enableRawSizeMask().build()) }
        private var firstPresentationUs:Long?=null
        private var last=-1L
        private var aspect=1f
        private var outputAspect=1f
        init {
            glGenTextures(2,textures,0)
            val pixel=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888).apply {eraseColor(Color.WHITE)}
            for(id in textures){
                glBindTexture(GL_TEXTURE_2D,id)
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR)
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE)
                GLUtils.texImage2D(GL_TEXTURE_2D,0,pixel,0)
            }
            pixel.recycle()
            program.setBufferAttribute("p",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)
        }
        override fun configure(inputWidth:Int,inputHeight:Int):Size {
            outputAspect=inputWidth.toFloat()/inputHeight
            return Size(inputWidth,inputHeight)
        }
        private fun upload(id:Int,img:Bitmap){
            glBindTexture(GL_TEXTURE_2D,id)
            GLUtils.texImage2D(GL_TEXTURE_2D,0,img,0)
        }
        private fun updateFrame(ms:Long){
            val time=if(layer.photo)0L else ms
            if(time==last)return
            val frame=if(reader==null) layerPhoto(context,Uri.parse(layer.uri),1920)
                else requireNotNull(if(Build.VERSION.SDK_INT>=27)reader.getScaledFrameAtTime(time*1000,MediaMetadataRetriever.OPTION_CLOSEST,1920,1920)
                    else reader.getFrameAtTime(time*1000,MediaMetadataRetriever.OPTION_CLOSEST)) { "Overlay frame unavailable" }
            try {
                aspect=frame.width.toFloat()/frame.height
                upload(textures[0],frame)
                if(layer.mask==3 && last<0){
                    val bitmap=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888)
                    val path=Path()
                    layer.points.forEachIndexed { n,(x,y) -> if(n==0)path.moveTo(x*512,y*512) else path.lineTo(x*512,y*512) }
                    path.close()
                    Canvas(bitmap).drawPath(path,Paint(Paint.ANTI_ALIAS_FLAG).apply {color=Color.WHITE})
                    upload(textures[1],bitmap);bitmap.recycle()
                }
                if(layer.mask==4){
                    val ratio=minOf(1f,480f/maxOf(frame.width,frame.height))
                    val small=Bitmap.createScaledBitmap(frame,maxOf(1,(frame.width*ratio).roundToInt()),maxOf(1,(frame.height*ratio).roundToInt()),true)
                    try {
                        val mask=Tasks.await(person.value.process(InputImage.fromBitmap(small,0)))
                        val data=mask.buffer.order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
                        val pixels=IntArray(mask.width*mask.height){val v=(data.get().coerceIn(0f,1f)*255).roundToInt();Color.rgb(v,v,v)}
                        val bitmap=Bitmap.createBitmap(pixels,mask.width,mask.height,Bitmap.Config.ARGB_8888)
                        upload(textures[1],bitmap);bitmap.recycle()
                    } finally { if(small!==frame)small.recycle() }
                }
                last=time
            } finally { frame.recycle() }
        }
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long){
            if(firstPresentationUs==null) firstPresentationUs=presentationTimeUs
            val relativeUs=if(exporting) presentationTimeUs-firstPresentationUs!! else presentationTimeUs
            val time=startMs+relativeUs/1000-layer.at
            val active=time>=0 && time<layer.duration
            if(active)updateFrame(time)
            program.use()
            program.setSamplerTexIdUniform("base",inputTexId,0);program.setSamplerTexIdUniform("front",textures[0],1);program.setSamplerTexIdUniform("matte",textures[1],2)
            val w=minOf(1f,aspect/outputAspect)*layer.scale/100f
            val h=w*outputAspect/aspect
            program.setFloatsUniform("extent",floatArrayOf(w,h))
            program.setFloatsUniform("center",floatArrayOf(layer.x/100f,1-layer.y/100f))
            val c=layer.colour?:0
            program.setFloatsUniform("keyColor",floatArrayOf(Color.red(c)/255f,Color.green(c)/255f,Color.blue(c)/255f))
            program.setFloatUniform("opacity",if(active) layer.opacity/100f else 0f)
            program.setFloatUniform("keyOn",if(layer.colour!=null)1f else 0f)
            program.setFloatUniform("mode",layer.blend.toFloat());program.setFloatUniform("mask",layer.mask.toFloat());program.setFloatUniform("tolerance",layer.tolerance/100f)
            program.bindAttributesAndUniforms();glDrawArrays(GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){ try {super.release()} finally {reader?.release();if(person.isInitialized())person.value.close();glDeleteTextures(2,textures,0);program.delete()} }
    }
}
