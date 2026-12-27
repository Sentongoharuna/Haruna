package com.sentongoharuna.pulse

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.io.File
import java.util.UUID
import kotlin.math.*

/** Three JPEG exposures, translated into the sharpest frame's coordinate system. */
internal object ZoomBurst {
    const val mode = "Zoom burst"
    data class Saved(val original: Uri, val combined: Uri?, val used: Int)
    private data class Grid(val w: Int, val h: Int, val luminance: IntArray) {
        fun at(x: Int, y: Int) = luminance[y * w + x]
    }
    private data class Shot(val file: File, val grid: Grid, val sharpness: Double)
    private data class Shift(val x: Int, val y: Int, val error: Double)
    private fun luma(pixel: Int) = (Color.red(pixel) * 77 + Color.green(pixel) * 150 + Color.blue(pixel) * 29) ushr 8
    private fun signature(context: Context, file: File): Shot {
        val b = context.decodePhoto(Uri.fromFile(file), 256)
        try {
            val w = b.width; val h = b.height
            val p = IntArray(w*h)
            b.getPixels(p, 0, w, 0, 0, w, h)
            for (i in p.indices) p[i] = luma(p[i])
            val grid = Grid(w, h, p)
            var edges = 0.0
            for (y in 1 until h-1) for (x in 1 until w-1) {
                val lap = 4*grid.at(x,y) - grid.at(x-1,y) - grid.at(x+1,y) - grid.at(x,y-1) - grid.at(x,y+1)
                edges += min(lap*lap, 20000)
            }
            return Shot(file, grid, edges / max(1,w*h))
        } finally { b.recycle() }
    }

    private fun match(base: Grid, other: Grid): Shift? {
        if (base.w != other.w || base.h != other.h) return null
        val radius = minOf(10, min(base.w, base.h) / 9)
        if (radius < 2) return null
        val scores = ArrayList<Shift>()
        for (dy in -radius..radius) for (dx in -radius..radius) {
            var error = 0; var count = 0
            for (y in radius+1 until base.h-radius-1 step 3) for (x in radius+1 until base.w-radius-1 step 3) {
                error += min(48, abs(base.at(x,y) - other.at(x+dx,y+dy))); count++
            }
            scores.add(Shift(dx, dy, error.toDouble() / max(1,count)))
        }
        val best = scores.minBy { it.error }
        val alternate = scores.filter { abs(it.x-best.x)>1 || abs(it.y-best.y)>1 }.minOf { it.error }
        return best.takeIf { abs(it.x)<radius && abs(it.y)<radius && it.error < 19 && alternate - it.error > max(.35, it.error*.055) }
    }

    private fun refine(ref: IntArray, other: IntArray, w: Int, h: Int, dx: Int, dy: Int, radius: Int): Shift {
        val pad = max(abs(dx), abs(dy)) + radius + 1
        var best = Shift(dx, dy, Double.MAX_VALUE)
        val step = max(2, min(w,h)/86)
        for (yShift in dy-radius..dy+radius) for (xShift in dx-radius..dx+radius) {
            var sum = 0; var count = 0
            for (y in pad until h-pad step step) for (x in pad until w-pad step step) {
                sum += min(48,abs(luma(ref[y*w+x]) - luma(other[(y+yShift)*w+x+xShift]))); count++
            }
            val error = if (count > 0) sum.toDouble()/count else Double.MAX_VALUE
            if (error < best.error) best = Shift(xShift,yShift,error)
        }
        return best
    }

    private fun pixels(b: Bitmap): IntArray = IntArray(b.width*b.height).also { b.getPixels(it,0,b.width,0,0,b.width,b.height) }
    private fun fuse(context: Context, base: Shot, candidates: List<Shot>, output: File): Int {
        if (base.sharpness < 2) return 1
        val matches = candidates.filter { it !== base && it.sharpness >= base.sharpness*.52 }
            .mapNotNull { shot -> match(base.grid, shot.grid)?.let { shot to it } }
        if (matches.isEmpty()) return 1
        val b = context.decodePhoto(Uri.fromFile(base.file), 2048)
        val w = b.width; val h = b.height
        val ref = try { pixels(b) } finally { b.recycle() }
        val out = ref.copyOf(); val counts = ByteArray(ref.size) { 1 }
        var used = 1
        for ((shot, shift) in matches) {
            val candidate = context.decodePhoto(Uri.fromFile(shot.file), 2048)
            val p = try { if (candidate.width != w || candidate.height != h) continue else pixels(candidate) } finally { candidate.recycle() }
            val sx = w.toDouble()/base.grid.w; val sy = h.toDouble()/base.grid.h
            val fine = refine(ref,p,w,h,(shift.x*sx).roundToInt(),(shift.y*sy).roundToInt(),ceil(max(sx,sy)).toInt())
            if (fine.error > 18) continue
            // Parabolic subpixel residuals. Use the same support for all five costs.
            val pad=max(abs(fine.x),abs(fine.y))+2
            fun cost(dx:Int,dy:Int):Double{
                var sum=0L;var n=0
                val step=max(2,min(w,h)/120)
                for(y in pad until h-pad step step)for(x in pad until w-pad step step){
                    val i=y*w+x
                    sum+=min(48,abs(luma(ref[i])-luma(p[i+dx+dy*w])));n++
                }
                return sum.toDouble()/max(1,n)
            }
            val cx=fine.x;val cy=fine.y;val mid=cost(cx,cy)
            val dx=Lens102.phase(cost(cx-1,cy),mid,cost(cx+1,cy))
            val dy=Lens102.phase(cost(cx,cy-1),mid,cost(cx,cy+1))
            var accepted=0
            for (y in max(0,-fine.y) until min(h,h-fine.y)) for (x in max(0,-fine.x) until min(w,w-fine.x)) {
                val i=y*w+x;val original=ref[i]
                val u=x+cx;val v=y+cy
                if(u !in 1 until w-1 || v !in 1 until h-1)continue
                val j=v*w+u;val ix=if(dx<0)-1 else 1;val iy=if(dy<0)-w else w
                val q=Range12.mix(p[j],p[j+ix],p[j+iy],p[j+ix+iy],abs(dx),abs(dy))
                if(abs(luma(q)-luma(original))>16)continue
                accepted++
                if (maxOf(abs(Color.red(original)-Color.red(q)),abs(Color.green(original)-Color.green(q)),abs(Color.blue(original)-Color.blue(q)))>30) continue
                val c = out[i]; val n = counts[i].toInt()
                fun avg(a:Int,b:Int) = (a*n+b+(n+1)/2)/(n+1)
                out[i] = Color.rgb(avg(Color.red(c),Color.red(q)),avg(Color.green(c),Color.green(q)),avg(Color.blue(c),Color.blue(q)))
                counts[i] = (n+1).toByte()
            }
            if(accepted>0)used++
        }
        if (used > 1) {
            val bitmap = Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888)
            try { output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG,96,it)) } } finally { bitmap.recycle() }
        }
        return used
    }

    fun publish(context: Context, name: String, file: File): Uri {
        val resolver = context.contentResolver
        val fields = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE,if(name.endsWith(".dng"))"image/x-adobe-dng" else "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/develop.uganda"); put(MediaStore.Images.Media.IS_PENDING,1)
            }
        }
        val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,fields))
        try {
            requireNotNull(resolver.openOutputStream(uri)).use { out -> file.inputStream().use { it.copyTo(out) } }
            if (Build.VERSION.SDK_INT >= 29) check(resolver.update(uri,ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING,0) },null,null)==1)
            return uri
        } catch (err: Exception) { resolver.delete(uri,null,null); throw err }
    }

    fun save(context: Context, files: List<File>, requests: Map<File,CaptureLens.Shot> = emptyMap()): Saved {
        val shots = files.mapNotNull { runCatching { signature(context,it) }.getOrNull() }
        val base = shots.maxByOrNull { it.sharpness } ?: error("No readable JPEG")
        val key = "DU_ZOOM_" + UUID.randomUUID().toString()
        val original = publish(context,key+"_Original.jpg",base.file)
        val out = File(base.file.parentFile,"combined.jpg")
        val used = runCatching { fuse(context,base,shots,out) }.getOrDefault(1)
        val combined = if (used > 1) runCatching { publish(context,key+"_Combined.jpg",out) }.getOrNull() else null
        if (combined != null) context.duSharedPreferences("zoom_burst_pairs",Context.MODE_PRIVATE).edit()
            .putString(key+"_Original.jpg",combined.toString()).putString(key+"_Combined.jpg",original.toString()).commit()
        requests[base.file]?.let { shot ->
            CaptureLens.save(context,original,key+"_Original.jpg",shot)
            if (combined!=null) CaptureLens.save(context,combined,key+"_Combined.jpg",shot,used)
        }
        return Saved(original,combined,if (combined == null) 1 else used)
    }

    fun partner(context: Context, name: String): Uri? {
        if (!name.startsWith("DU_ZOOM_")) return null
        return context.duSharedPreferences("zoom_burst_pairs",Context.MODE_PRIVATE).getString(name,null)?.let(Uri::parse)?.takeIf { uri ->
            runCatching { context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use { it.moveToFirst() } == true }.getOrDefault(false)
        }
    }

    data class Detail(val saved:Saved,val selected:Int,val count:Int)
    fun detailScore(file:File)=detail(file).first.sharpness
    private fun detail(file:File):Pair<Shot,Int> {
        val o=android.graphics.BitmapFactory.Options().apply {inJustDecodeBounds=true}
        android.graphics.BitmapFactory.decodeFile(file.path,o)
        require(o.outMimeType=="image/jpeg" && min(o.outWidth,o.outHeight)>8)
        o.inJustDecodeBounds=false;o.inSampleSize=1
        while(max(o.outWidth,o.outHeight)/o.inSampleSize>768)o.inSampleSize*=2
        val image=requireNotNull(android.graphics.BitmapFactory.decodeFile(file.path,o))
        try {
            val w=image.width;val h=image.height
            val p=pixels(image)
            for(i in p.indices)p[i]=luma(p[i])
            return Shot(file,Grid(w,h,p),edgeScore(p,w,h)) to o.inSampleSize
        } finally { image.recycle() }
    }
    /** Coherent edges score higher than single-pixel noise. Ignore outer graphics. */
    fun edgeScore(p:IntArray,w:Int,h:Int):Double {
        var score=0.0
        var count=0
        val marginX=max(2,w/10);val marginY=max(2,h/8)
        for(y in marginY until h-marginY)for(x in marginX until w-marginX) {
            val i=y*w+x
            val dx=abs(2*(p[i+1]-p[i-1])+p[i+w+1]-p[i+w-1]+p[i-w+1]-p[i-w-1])/4
            val dy=abs(2*(p[i+w]-p[i-w])+p[i+w+1]-p[i-w+1]+p[i+w-1]-p[i-w-1])/4
            val g=(max(dx,dy)-14).coerceIn(0,150)
            val weight=if(abs(x-w/2)<w/4 && abs(y-h/2)<h/4)2 else 1
            score+=weight*g*g
            count+=weight
        }
        return score/max(1,count)
    }
    fun saveDetail(context:Context,files:List<File>,requests:Map<File,CaptureLens.Shot>,name:String,merge:Boolean,recipe:Int=2):Detail {
        val shots=files.mapNotNull {runCatching { detail(it) }.getOrNull()}
        val (base,scale)=shots.maxByOrNull { it.first.sharpness } ?: error("No readable frames")
        val winner=files.indexOf(base.file)+1
        val original=publish(context,name+".jpg",base.file)
        val out=File(base.file.parentFile,"night.jpg")
        val used=if(!merge || base.sharpness<1.0)1 else runCatching {
            val candidates=shots.mapNotNull { (other,step)->
                if(other===base || step!=scale || other.sharpness<base.sharpness*.65)null else
                match(base.grid,other.grid)?.let {NativeBlend.Candidate(other.file,it.x*scale,it.y*scale,scale)}
            }
            NativeBlend.blend(base.file,candidates,out,recipe)
        }.getOrDefault(1)
        val suffix=when(recipe){4->"_SR.jpg";5->"_Night.jpg";6->"_Portrait.jpg";else->"_Stack.jpg"}
        val combined=if(used>1)runCatching { publish(context,name+suffix,out) }.getOrNull() else null
        requests[base.file]?.let { shot -> runCatching {
            CaptureLens.save(context,original,name+".jpg",shot)
            if(combined!=null)CaptureLens.save(context,combined,name+suffix,shot,used)
        } }
        return Detail(Saved(original,combined,if(combined==null)1 else used),winner,shots.size)
    }
}
