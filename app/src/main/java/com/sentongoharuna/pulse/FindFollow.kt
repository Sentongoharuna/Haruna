package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20.*
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlin.math.*

/** Fixed grid in normalised source coordinates. Each sampled mask is packed to one bit per pixel. */
internal object FollowMask {
    const val N=128
    const val BYTES=N*N/8
    const val STEP=120L
    fun pixels(bitmap:Bitmap):IntArray {
        val small=Bitmap.createScaledBitmap(bitmap,N,N,true)
        return IntArray(N*N).also { small.getPixels(it,0,N,0,0,N,N); if(small!==bitmap)small.recycle() }
    }
    data class Region(val bits:ByteArray,val count:Int,val x:Int,val y:Int,val shade:Int,val elongation:Double,
                      val frame:IntArray?=null)
    private fun distance(a:Int,b:Int)=maxOf(abs(Color.red(a)-Color.red(b)),abs(Color.green(a)-Color.green(b)),abs(Color.blue(a)-Color.blue(b)))
    fun region(p:IntArray,seed:Int,seen:BooleanArray=BooleanArray(p.size),queue:IntArray=IntArray(p.size)):Region? {
        if(seed !in p.indices || seen[seed])return null
        var read=0;var count=1
        queue[0]=seed;seen[seed]=true
        val color=p[seed];var sx=0;var sy=0;var xx=0.0;var yy=0.0;var xy=0.0
        while(read<count){
            val i=queue[read++];val x=i%N;val y=i/N
            sx+=x;sy+=y;xx+=x*x;yy+=y*y;xy+=x*y
            fun add(j:Int){if(!seen[j] && distance(color,p[j])<=42){queue[count++]=j;seen[j]=true}}
            if(x>0)add(i-1);if(x<N-1)add(i+1);if(y>0)add(i-N);if(y<N-1)add(i+N)
        }
        if(count<5 || count>p.size*.80)return null
        val cx=sx.toDouble()/count;val cy=sy.toDouble()/count
        val vx=xx/count-cx*cx;val vy=yy/count-cy*cy;val cov=xy/count-cx*cy
        val d=hypot(vx-vy,2*cov)
        val bits=ByteArray(BYTES)
        for(k in 0 until count){val i=queue[k];bits[i/8]=(bits[i/8].toInt() or (1 shl (i%8))).toByte()}
        return Region(bits,count,cx.roundToInt(),cy.roundToInt(),color,(vx+vy+d+1)/(vx+vy-d+1),p)
    }
    fun inside(bits:ByteArray,i:Int)=(bits[i/8].toInt() and (1 shl (i%8)))!=0
    fun describe(p:IntArray,description:String):Region? {
        val words=description.lowercase().substringBefore(" on ").split(Regex("[^a-z]+")).toSet()
        val palette=mapOf("white" to Color.WHITE,"black" to Color.BLACK,"red" to Color.RED,"blue" to Color.BLUE,"green" to Color.GREEN,"yellow" to Color.YELLOW,"grey" to Color.GRAY,"gray" to Color.GRAY)
        val target=palette.entries.firstOrNull { it.key in words }?.value ?:return null
        val pipe=words.any {it in setOf("pipe","rod","tube","pole")}
        val queue=IntArray(p.size);val visited=BooleanArray(p.size);var best:Region?=null;var score=0.0
        for(i in p.indices){
            if(visited[i] || distance(target,p[i])>100)continue
            val candidate=region(p,i,visited,queue) ?:continue
            if(pipe && candidate.elongation<3)continue
            val value=sqrt(candidate.count.toDouble())*(1-distance(target,candidate.shade)/150.0)*(if(pipe)minOf(12.0,sqrt(candidate.elongation)) else 1.0)
            if(value>score){score=value;best=candidate}
        }
        return best
    }
    /** Use local object proposals and image labels when a description has no supported colour. */
    fun named(image:Bitmap,p:IntArray,description:String):Region? {
        val nouns=description.lowercase().substringBefore(" on ").split(Regex("[^a-z]+"))
            .filter {it.length>2 && it !in setOf("the","with","that","near","this","small","large")}.toSet()
        if(nouns.isEmpty())return null
        val detector=com.google.mlkit.vision.objects.ObjectDetection.getClient(
            com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions.Builder()
                .setDetectorMode(com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions.SINGLE_IMAGE_MODE)
                .enableMultipleObjects().build())
        val labels=com.google.mlkit.vision.label.ImageLabeling.getClient(com.google.mlkit.vision.label.defaults.ImageLabelerOptions.DEFAULT_OPTIONS)
        try {
            val input=com.google.mlkit.vision.common.InputImage.fromBitmap(image,0)
            var best:Region?=null;var bestScore=0f
            for(obj in com.google.android.gms.tasks.Tasks.await(detector.process(input))){
                val box=android.graphics.Rect(obj.boundingBox)
                if(!box.intersect(0,0,image.width,image.height))continue
                val crop=Bitmap.createBitmap(image,box.left,box.top,box.width(),box.height())
                val score=try { com.google.android.gms.tasks.Tasks.await(labels.process(com.google.mlkit.vision.common.InputImage.fromBitmap(crop,0)))
                    .filter { label->label.text.lowercase().split(" ").any { it in nouns } }.maxOfOrNull {it.confidence} ?:0f
                } finally {if(crop!==image)crop.recycle()}
                if(score<=bestScore)continue
                val x=(box.centerX()*N/image.width).coerceIn(0,N-1);val y=(box.centerY()*N/image.height).coerceIn(0,N-1)
                val match=region(p,y*N+x) ?:continue
                bestScore=score;best=match
            }
            return best
        } finally {detector.close();labels.close()}
    }
    fun face(detector:com.google.mlkit.vision.face.FaceDetector,bitmap:Bitmap,previous:Pair<Float,Float>):Region? {
        val faces=com.google.android.gms.tasks.Tasks.await(detector.process(com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap,0)))
        val face=faces.minByOrNull { f -> hypot(f.boundingBox.exactCenterX()/bitmap.width-previous.first,f.boundingBox.exactCenterY()/bitmap.height-previous.second) } ?:return null
        val bounds=face.boundingBox
        val cx=bounds.exactCenterX()/bitmap.width;val cy=bounds.exactCenterY()/bitmap.height
        if(hypot(cx-previous.first,cy-previous.second)>.24f)return null
        val points=face.getContour(com.google.mlkit.vision.face.FaceContour.FACE)?.points ?:return null
        if(points.size<3)return null
        val path=android.graphics.Path()
        points.forEachIndexed{index,p->val x=p.x*N/bitmap.width;val y=p.y*N/bitmap.height;if(index==0)path.moveTo(x,y)else path.lineTo(x,y)}
        path.close()
        val shape=android.graphics.Region()
        shape.setPath(path,android.graphics.Region(0,0,N,N))
        val bits=ByteArray(BYTES);var count=0
        for(i in 0 until N*N)if(shape.contains(i%N,i/N)){bits[i/8]=(bits[i/8].toInt() or (1 shl(i%8))).toByte();count++}
        return if(count<5)null else Region(bits,count,(cx*N).toInt().coerceIn(0,N-1),(cy*N).toInt().coerceIn(0,N-1),0,1.0)
    }
    fun faceDetector()=com.google.mlkit.vision.face.FaceDetection.getClient(
        com.google.mlkit.vision.face.FaceDetectorOptions.Builder().setContourMode(com.google.mlkit.vision.face.FaceDetectorOptions.CONTOUR_MODE_ALL).build())

    // Match the selected texture and its edges before growing a new region from a nearby colour.
    // A fresh flood fill can select a different part of a long, unevenly lit object.
    private fun translatedMask(pixels: IntArray, last: Region): Region? {
        val previous = last.frame ?: return null
        val samples = ArrayList<Int>()
        val stride = (last.count + 63) / 64
        var member = 0
        for (i in previous.indices) {
            if (!inside(last.bits, i)) continue
            val x = i % N
            val y = i / N
            if (member++ % stride != 0) continue
            samples.add(i)
            if (x > 0 && !inside(last.bits, i - 1)) samples.add(i - 1)
            if (x + 1 < N && !inside(last.bits, i + 1)) samples.add(i + 1)
            if (y > 0 && !inside(last.bits, i - N)) samples.add(i - N)
            if (y + 1 < N && !inside(last.bits, i + N)) samples.add(i + N)
        }
        if (samples.isEmpty()) return null

        val positions = samples.toIntArray()
        val minimumVisible = (positions.size * 4 + 4) / 5
        var bestError = Double.POSITIVE_INFINITY
        var bestTravel = Int.MAX_VALUE
        var bestX = 0
        var bestY = 0
        for (dy in -20..20) {
            for (dx in -20..20) {
                val travel = dx * dx + dy * dy
                if (travel > 23 * 23) continue
                val offset = dy * N + dx
                var error = 0
                var visible = 0
                for (i in positions) {
                    if (i % N + dx !in 0 until N || i / N + dy !in 0 until N) continue
                    error += distance(previous[i], pixels[i + offset])
                    visible++
                }
                if (visible < minimumVisible) continue
                val mean = error.toDouble() / visible
                if (mean <= 6.0 && (mean < bestError || (mean == bestError && travel < bestTravel))) {
                    bestError = mean
                    bestTravel = travel
                    bestX = dx
                    bestY = dy
                }
            }
        }
        if (bestTravel == Int.MAX_VALUE) return null
        if (bestTravel == 0) return last.copy(frame = pixels)
        val bits = ByteArray(BYTES)
        var count = 0
        var sumX = 0
        var sumY = 0
        for (i in previous.indices) {
            if (!inside(last.bits, i)) continue
            val x = i % N + bestX
            val y = i / N + bestY
            if (x !in 0 until N || y !in 0 until N) continue
            val j = y * N + x
            bits[j / 8] = (bits[j / 8].toInt() or (1 shl (j % 8))).toByte()
            sumX += x
            sumY += y
            count++
        }
        if (count < 5) return null
        return last.copy(bits = bits, count = count, x = (sumX.toDouble() / count).roundToInt(),
            y = (sumY.toDouble() / count).roundToInt(), frame = pixels)
    }

    fun next(p:IntArray,last:Region,original:Region):Region? {
        translatedMask(p, last)?.let { return it }
        val queue=IntArray(p.size);val seen=BooleanArray(p.size);var best:Region?=null;var bestCost=Double.MAX_VALUE
        for(y in maxOf(0,last.y-20)..minOf(N-1,last.y+20) step 2)
            for(x in maxOf(0,last.x-20)..minOf(N-1,last.x+20) step 2){
                val i=y*N+x
                if(seen[i] || distance(original.shade,p[i])>42)continue
                val r=region(p,i,seen,queue) ?:continue
                val ratio=r.count.toDouble()/original.count
                if(ratio !in .4..2.3 || abs(ln(r.elongation/original.elongation))>1.65)continue
                val travel=hypot((r.x-last.x).toDouble(),(r.y-last.y).toDouble())
                if(travel>23)continue
                val cost=travel+12*abs(ln(ratio))+distance(original.shade,r.shade)*.15
                if(cost<bestCost){bestCost=cost;best=r}
            }
        return best
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal class FollowEffect(val path:String,val mode:Int,val start:Long,val export:Boolean):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1){
        val file=RandomAccessFile(File(path),"r")
        val origin=file.readLong()
        val end=file.readLong()
        val tex=IntArray(1)
        val bits=ByteArray(FollowMask.BYTES)
        val buffer=ByteBuffer.allocateDirect(FollowMask.N*FollowMask.N)
        var first:Long?=null;var previous=Long.MIN_VALUE
        val shader=GlProgram("attribute vec2 p;varying vec2 uv;void main(){uv=(p+1.)*.5;gl_Position=vec4(p,0.,1.);}",
            """precision highp float;varying vec2 uv;uniform sampler2D frame,mask;uniform float mode,maskEnabled;
            void main(){vec4 c=texture2D(frame,uv);vec2 m=vec2(uv.x,1.-uv.y);float a=texture2D(mask,m).r;
            if(maskEnabled>.5){if(mode<1.5){float e=1./128.;float edge=max(max(abs(a-texture2D(mask,m+vec2(e,0.)).r),abs(a-texture2D(mask,m-vec2(e,0.)).r)),max(abs(a-texture2D(mask,m+vec2(0.,e)).r),abs(a-texture2D(mask,m-vec2(0.,e)).r)));c.rgb=mix(c.rgb,vec3(.25,1.,.76),edge);}
            else if(mode<2.5)c.rgb=mix(c.rgb,1.-(1.-c.rgb)*.72,a);
            else {vec3 sum=vec3(0.);for(int j=-2;j<=2;j++)for(int i=-2;i<=2;i++)sum+=texture2D(frame,clamp(uv+vec2(float(i),float(j))*.005,0.,1.)).rgb;c.rgb=mix(sum/25.,c.rgb,a);}} gl_FragColor=c;}""")
        init{
            shader.setBufferAttribute("p",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)
            glGenTextures(1,tex,0);glBindTexture(GL_TEXTURE_2D,tex[0])
            for(k in listOf(GL_TEXTURE_MIN_FILTER,GL_TEXTURE_MAG_FILTER))glTexParameteri(GL_TEXTURE_2D,k,GL_LINEAR)
            for(k in listOf(GL_TEXTURE_WRAP_S,GL_TEXTURE_WRAP_T))glTexParameteri(GL_TEXTURE_2D,k,GL_CLAMP_TO_EDGE)
            glTexImage2D(GL_TEXTURE_2D,0,GL_LUMINANCE,FollowMask.N,FollowMask.N,0,GL_LUMINANCE,GL_UNSIGNED_BYTE,buffer)
        }
        var active=false
        override fun configure(inputWidth:Int,inputHeight:Int)=Size(inputWidth,inputHeight)
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long){
            if(first==null)first=presentationTimeUs
            val ms=start+(presentationTimeUs-(if(export)first!! else 0L))/1000
            val index=if(ms in origin until end)(ms-origin)/FollowMask.STEP else -1
            if(index!=previous){
                active=false
                if(index>=0 && 16+(index+1)*bits.size<=file.length()){
                    file.seek(16+index*bits.size);file.readFully(bits);active=bits.any {it.toInt()!=0}
                    if(active){buffer.clear();for(i in 0 until FollowMask.N*FollowMask.N)buffer.put(if(FollowMask.inside(bits,i))(-1).toByte() else 0.toByte())
                        buffer.flip();glBindTexture(GL_TEXTURE_2D,tex[0]);glTexSubImage2D(GL_TEXTURE_2D,0,0,0,FollowMask.N,FollowMask.N,GL_LUMINANCE,GL_UNSIGNED_BYTE,buffer)}
                }
                previous=index
            }
            shader.use();shader.setSamplerTexIdUniform("frame",inputTexId,0);shader.setSamplerTexIdUniform("mask",tex[0],1)
            shader.setFloatUniform("mode",mode.toFloat());shader.setFloatUniform("maskEnabled",if(active)1f else 0f)
            shader.bindAttributesAndUniforms();glDrawArrays(GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){try{super.release()}finally{file.close();glDeleteTextures(1,tex,0);shader.delete()}}
    }
}
