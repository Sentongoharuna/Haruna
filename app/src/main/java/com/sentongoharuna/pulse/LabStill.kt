package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.*

internal enum class ImagingMode(val title: String, val inputs: List<String>, val guide: String, val control: String) {
    MOTION("Magnify small motion", listOf("Video"),
        "Choose a steady clip. Tap the detail on the preview. Analysis compares its movement with the surrounding background eight times a second. Best for slow movement, such as a flower swaying.", "Motion gain"),
    LIGHT("Move the light", listOf("Video"),
        "Slide to sweep the light from left to right. This estimates surface relief from picture contrast. Recorded shadows and hidden surfaces cannot be recovered.", "Light direction"),
    NIGHT("Clean night video", listOf("Video"),
        "Smooth noise in dark, similarly coloured pixels. Use the lowest strength that cleans the shadows while keeping fine brickwork or petals visible.", "Shadow smoothing"),
    HDR("Fuse bracketed exposures", listOf("Dark exposure", "Middle exposure", "Bright exposure"),
        "Use three matching pictures from a steady camera. In Main Cam choose Photo sequence → Exposure bracket and take a photo. Here you can use the last bracket or select the files. Saves a tone-mapped SDR image.", "Fusion strength"),
    SURFACE("Measure surface normals", listOf("Light from left", "Light from right", "Light from top"),
        "Fix the camera and exposure. Move one lamp to the left, right and top, angled 45° toward the same matte surface each time. The colour map encodes the estimated direction of the surface at each pixel.", ""),
    GLASS("Reduce window reflections", listOf("First polarizer angle", "Polarizer rotated 90°"),
        "Use a fixed camera, locked exposure and a rotatable polarizing filter. Choose both photographs. The blend favours the angle with less glare at each pixel. Reflections present in both can remain.", "Reflection reduction"),
    HOLOGRAM("Refocus a measured hologram", listOf("Real field image", "Imaginary field image"),
        "Import registered monochrome, lossless real and imaginary field images from a holography instrument. Sample zero is grey 128 in both. Enter the calibrated wavelength and sample pitch. The central square, up to 512 samples, is reconstructed at your selected distance.", "Propagation distance"),
    UV("Compare reflected UV", listOf("Visible-light photo", "Reflected-UV photo"),
        "Use matching, registered pictures taken using visible light and a UV-capable camera with a UV-pass filter. The overlay shows relative UV brightness in magenta. A phone RGB image alone cannot measure ultraviolet.", "UV overlay"),
    LOOKS("Looks", listOf("Video clip"),
        "Choose a clip, then compare the same frame in each look. Render your selection to save a colour-graded MP4 copy.", "");

    fun matches(query: String): Boolean {
        val aliases = when (this) {
            MOTION -> "motion magnification stabilization"
            LIGHT -> "virtual relighting"
            NIGHT -> "night noise reduction denoise"
            HDR -> "HDR exposure fusion bracket"
            SURFACE -> "photometric stereo brick texture"
            GLASS -> "glass glare reflection polarizer"
            HOLOGRAM -> "holography holographic Fresnel"
            UV -> "ultraviolet UV multispectral"
            LOOKS -> "film colour color grade filters compare footage"
        }
        return title.contains(query, true) || aliases.contains(query, true)
    }
    val video get() = this == MOTION || this == LIGHT || this == NIGHT || this == LOOKS
}

internal object LabStill {
    private val linear = DoubleArray(256) { (it / 255.0).pow(2.2) }
    private val exposureWeight = DoubleArray(256) {
        val tone = it / 255.0 - .5
        exp(-tone*tone/.05)
    }
    private fun ensureRunning() {
        if (Thread.currentThread().isInterrupted) throw InterruptedException()
    }
    private fun byte(x: Double) = x.roundToInt().coerceIn(0,255)
    private fun y(c: Int) = (.2126 * Color.red(c) + .7152 * Color.green(c) + .0722 * Color.blue(c))
    private fun rgb(r: Double, g: Double, b: Double) = Color.rgb(byte(r),byte(g),byte(b))
    private fun pixels(b: Bitmap) = IntArray(b.width*b.height).also { b.getPixels(it,0,b.width,0,0,b.width,b.height) }
    private fun shift(ref: IntArray, src: IntArray, w: Int, h: Int): Pair<Int,Int> {
        // Compare normalized edge directions so changes in exposure affect alignment less.
        val margin = minOf(12, (minOf(w,h)-3)/3).coerceAtLeast(0)
        if (margin < 2) return 0 to 0
        val step = (minOf(w,h)/48).coerceAtLeast(1)
        var best = Double.POSITIVE_INFINITY
        var offset = 0 to 0
        for (dy in -margin..margin) for (dx in -margin..margin) {
            ensureRunning()
            var error = (abs(dx)+abs(dy))*.001
            for (j in margin+1 until h-margin-1 step step) for (i in margin+1 until w-margin-1 step step) {
                val p=j*w+i
                val q=p+dy*w+dx
                fun edge(a:IntArray, k:Int) = atan2(y(a[k+w])-y(a[k-w]),y(a[k+1])-y(a[k-1]))
                error += 1.0-cos(edge(ref,p)-edge(src,q))
            }
            if (error < best) { best=error; offset=dx to dy }
        }
        return offset
    }

    fun render(mode: ImagingMode, files: List<Bitmap>, strength: Int, waveNm: Double=532.0, pitchUm: Double=3.45): Bitmap {
        require(!mode.video && files.size == mode.inputs.size)
        val w=files[0].width
        val h=files[0].height
        require(files.all { it.width==w && it.height==h }) { "Use pictures with matching dimensions and orientation" }
        if(mode==ImagingMode.HOLOGRAM) return hologram(files,waveNm,pitchUm,strength-50)
        val stack=files.map(::pixels)
        val reference = if(mode==ImagingMode.HDR) 1 else 0
        val offsets=stack.mapIndexed { i, frame ->
            if(i==reference || mode==ImagingMode.SURFACE || mode==ImagingMode.UV) 0 to 0 else shift(stack[reference],frame,w,h)
        }
        val out=IntArray(w*h)
        val k=strength/100.0
        val c=IntArray(stack.size)
        val weights=DoubleArray(stack.size)
        for(j in 0 until h) for(i in 0 until w) {
            if(i==0) ensureRunning()
            val index=j*w+i
            for(n in stack.indices) {
                val (dx,dy)=offsets[n]
                c[n]=stack[n][(j+dy).coerceIn(0,h-1)*w+(i+dx).coerceIn(0,w-1)]
            }
            out[index]=when(mode) {
                ImagingMode.HDR -> {
                    for(n in c.indices) {
                        weights[n]=exposureWeight[byte(y(c[n]))]
                    }
                    val total=weights.sum()
                    fun channel(shift:Int):Double {
                        var sum=0.0
                        for(n in c.indices) sum+=((c[n] ushr shift) and 255)*weights[n]
                        return ((c[1] ushr shift) and 255)*(1-k)+sum/total*k
                    }
                    rgb(channel(16),channel(8),channel(0))
                }
                ImagingMode.SURFACE -> {
                    fun intensity(v:Int)=.2126*linear[Color.red(v)]+.7152*linear[Color.green(v)]+.0722*linear[Color.blue(v)]
                    val l=intensity(c[0]); val r=intensity(c[1]); val t=intensity(c[2])
                    val z=(r+l)*.5; val nx=(r-l)*.5; val ny=t-z
                    val mag=sqrt(nx*nx+ny*ny+z*z)
                    if(mag<.0005) Color.BLACK else rgb(127.5*(1+nx/mag),127.5*(1+ny/mag),127.5*(1+z/mag))
                }
                ImagingMode.GLASS -> {
                    val weight=((y(c[0])-y(c[1]))/16+.5).coerceIn(0.0,1.0)*k
                    fun mix(shift:Int)=((c[0] ushr shift) and 255)*(1-weight)+((c[1] ushr shift) and 255)*weight
                    rgb(mix(16),mix(8),mix(0))
                }
                ImagingMode.UV -> rgb(Color.red(c[0])*(1-k)+y(c[1])*k,Color.green(c[0])*(1-k),Color.blue(c[0])*(1-k)+y(c[1])*k)
                else -> error("Choose a still image tool")
            }
        }
        return Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888)
    }

    // In-place complex FFT. The inverse uses the conjugate sign and a 1/N scale per axis.
    internal fun fft(r:DoubleArray,i:DoubleArray,inverse:Boolean) {
        val n=r.size; var j=0
        for(a in 1 until n) {
            var bit=n shr 1
            while(j and bit != 0) { j=j xor bit; bit=bit shr 1 }
            j=j xor bit
            if(a<j) { val x=r[a];r[a]=r[j];r[j]=x;val y=i[a];i[a]=i[j];i[j]=y }
        }
        var len=2
        while(len<=n) {
            val angle=(if(inverse) 2 else -2)*PI/len
            for(start in 0 until n step len) for(k in 0 until len/2) {
                val p=start+k; val q=p+len/2
                val cs=cos(angle*k);val sn=sin(angle*k)
                val re=cs*r[q]-sn*i[q];val im=cs*i[q]+sn*r[q]
                r[q]=r[p]-re;i[q]=i[p]-im;r[p]+=re;i[p]+=im
            }
            len*=2
        }
        if(inverse) for(k in r.indices) { r[k]=r[k]/n;i[k]=i[k]/n }
    }
    private fun hologram(f:List<Bitmap>, wave:Double,pitch:Double,mm:Int):Bitmap {
        require(wave>0 && wave.isFinite() && pitch>0 && pitch.isFinite()) { "Enter a positive wavelength and sample pitch" }
        val n=Integer.highestOneBit(minOf(f[0].width,f[0].height,512))
        require(n>=8) { "The field needs at least 8 samples per side" }
        val part=f.map { b->IntArray(n*n).also { b.getPixels(it,0,n,(b.width-n)/2,(b.height-n)/2,n,n) } }
        val real=DoubleArray(n*n) { Color.red(part[0][it])-128.0 }; val imag=DoubleArray(n*n) { Color.red(part[1][it])-128.0 }
        val r=DoubleArray(n);val i=DoubleArray(n)
        fun transform(inverse:Boolean) {
            for(axis in 0..1) for(line in 0 until n) {
                ensureRunning()
                fun at(k:Int)=if(axis==0) line*n+k else k*n+line
                for(k in 0 until n) { r[k]=real[at(k)];i[k]=imag[at(k)] }
                fft(r,i,inverse)
                for(k in 0 until n) { real[at(k)]=r[k];imag[at(k)]=i[k] }
            }
        }
        transform(false)
        fun frequency(k:Int)=(if(k<=n/2) k else k-n)/(n*pitch*1e-6)
        for(row in 0 until n) for(col in 0 until n) {
            val k=row*n+col
            val phase=-PI*wave*1e-9*mm*.001*(frequency(col).pow(2)+frequency(row).pow(2))
            val x=real[k];val y=imag[k]
            real[k]=x*cos(phase)-y*sin(phase);imag[k]=x*sin(phase)+y*cos(phase)
        }
        transform(true)
        val power=DoubleArray(n*n) { real[it]*real[it]+imag[it]*imag[it] }
        val peak=power.maxOrNull()?.coerceAtLeast(1e-15) ?: 1.0
        val image=IntArray(n*n) { val v=byte(255*(power[it]/peak).pow(1/2.2));Color.rgb(v,v,v) }
        return Bitmap.createBitmap(image,n,n,Bitmap.Config.ARGB_8888)
    }
}

