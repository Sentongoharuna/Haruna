package com.sentongoharuna.pulse

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.SingleColorLut
import org.json.JSONArray
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private const val GRID = 33
internal val neutralCurve = listOf(0,25,50,75,100)
internal val hueBands = listOf("Red","Yellow","Green","Cyan","Blue","Magenta")
internal val filmLooks = FilmLook.entries.map { it.title }

internal data class Grade(
    val film: Int = 0, val filmAmount: Int = 100, val warmth: Int = 0, val tint: Int = 0,
    val bands: List<List<Int>> = List(6) { listOf(0,0,0) },
    val curves: List<List<Int>> = List(4) { neutralCurve },
    val lut: String = "", val lutName: String = "", val lutAmount: Int = 100, val studioRecipe: String = "",
    val duLook:Int=0,val duMix:Int=100,val shoulder:Int=0,val squeeze:Float=1f
) {
    fun json() = JSONObject().put("film",film).put("amount",filmAmount).put("warmth",warmth).put("tint",tint)
        .put("bands",JSONArray(bands)).put("curves",JSONArray(curves)).put("lut",lut).put("name",lutName).put("mix",lutAmount).put("studio",studioRecipe).put("duLook",duLook).put("duMix",duMix).put("shoulder",shoulder).put("squeeze",squeeze.toDouble())

    companion object {
        fun read(o: JSONObject?): Grade {
            if(o == null) return Grade()
            fun rows(k: String, defaults: List<List<Int>>) = defaults.mapIndexed { i, row ->
                row.mapIndexed { j, v -> o.optJSONArray(k)?.optJSONArray(i)?.optInt(j,v) ?: v }
            }
            return Grade(o.optInt("film").coerceIn(filmLooks.indices),o.optInt("amount",100),o.optInt("warmth"),o.optInt("tint"),
                rows("bands",Grade().bands),rows("curves",Grade().curves),o.optString("lut"),o.optString("name"),o.optInt("mix",100),o.optString("studio"),
                o.optInt("duLook").coerceIn(Prism942.names.indices),o.optInt("duMix",100).coerceIn(0,100),
                o.optInt("shoulder").coerceIn(0,100),o.optDouble("squeeze",1.0).toFloat().coerceIn(1f,2f))
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun effect(): SingleColorLut {
        val imported = if(lut.isEmpty()) null else DataInputStream(File(lut).inputStream().buffered()).use { data ->
            IntArray(GRID*GRID*GRID) { data.readInt() }
        }
        val look = FilmLook.entries.getOrElse(film) { FilmLook.ORIGINAL }
        val filmRgb = FloatArray(3)
        val hsl = FloatArray(3)
        val needsHsl = bands.any { row -> row.any { it != 0 } }
        fun curve(values: List<Int>, v: Float): Float {
            val position=v.coerceIn(0f,1f)*4
            val i=position.toInt().coerceAtMost(3)
            return (values[i]+(values[i+1]-values[i])*(position-i))/100f
        }
        fun byte(v: Float) = (v.coerceIn(0f,1f)*255).roundToInt()
        val cube = Array(GRID) { ri -> Array(GRID) { gi -> IntArray(GRID) { bi ->
            var r=ri/(GRID-1f); var g=gi/(GRID-1f); var b=bi/(GRID-1f)
            if(imported!=null) {
                val sample=imported[(ri*GRID+gi)*GRID+bi]
                val t=lutAmount/100f
                r+=(Color.red(sample)/255f-r)*t
                g+=(Color.green(sample)/255f-g)*t
                b+=(Color.blue(sample)/255f-b)*t
            }
            filmRgb[0] = r; filmRgb[1] = g; filmRgb[2] = b
            look.transform(filmRgb, filmAmount / 100f)
            r = filmRgb[0]; g = filmRgb[1]; b = filmRgb[2]
            r*=1+warmth*.003f+tint*.001f; g*=1-tint*.003f; b*=1-warmth*.003f+tint*.001f
            if(needsHsl) {
                ColorUtils.RGBToHSL(byte(r),byte(g),byte(b),hsl)
                val hue=hsl[0]/60f
                val i=hue.toInt()%6; val frac=hue-floor(hue)
                fun adjustment(n:Int) = bands[i][n]*(1-frac)+bands[(i+1)%6][n]*frac
                val chroma=(hsl[1]*6).coerceIn(0f,1f)
                hsl[0]=(hsl[0]+360+adjustment(0)*chroma)%360
                hsl[1]=(hsl[1]*(1+adjustment(1)/100f)).coerceIn(0f,1f)
                hsl[2]=(hsl[2]+adjustment(2)*chroma*.005f).coerceIn(0f,1f)
                val c=ColorUtils.HSLToColor(hsl);r=Color.red(c)/255f;g=Color.green(c)/255f;b=Color.blue(c)/255f
            }
            r=curve(curves[1],curve(curves[0],r))
            g=curve(curves[2],curve(curves[0],g))
            b=curve(curves[3],curve(curves[0],b))
            if(duLook!=0||shoulder>0)Prism942.rgb(r.toDouble(),g.toDouble(),b.toDouble(),duLook,duMix,shoulder)
            else Color.rgb(byte(r),byte(g),byte(b))
        } } }
        return SingleColorLut.createFromCube(cube)
    }
}

/** Read standard red-fastest .cube rows and bake the input domain into a portable editing grid. */
internal fun storeStudioGrade(context: android.content.Context, cube: Array<Array<IntArray>>): File {
    val text = java.io.StringWriter()
    StudioLutRecipes.writeCube(text,cube)
    val bytes = text.toString().toByteArray(Charsets.UTF_8)
    val hash = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(java.util.Locale.ROOT,it) }
    val file = File(context.filesDir,"grade-studio-$hash.bin")
    if (file.length() == GRID * GRID * GRID * 4L) return file
    val staging = File.createTempFile("clip-grade-", ".tmp",context.filesDir)
    try {
        bytes.inputStream().use { importGradeCube(it,staging) }
        check(staging.renameTo(file) || file.length() == GRID * GRID * GRID * 4L)
        return file
    } finally { staging.delete() }
}

internal fun importGradeCube(input: InputStream, destination: File) {
    var size=0
    var index=0
    var samples=FloatArray(0)
    var low=floatArrayOf(0f,0f,0f)
    var high=floatArrayOf(1f,1f,1f)
    val whitespace=Regex("\\s+")
    fun triple(parts: List<String>) = FloatArray(3) { parts[it].toFloat().also { v -> require(v.isFinite()) } }
    input.bufferedReader().useLines { lines ->
        for(line in lines) {
            val row=line.substringBefore('#').trim().removePrefix("\uFEFF")
            if(row.isEmpty() || row.startsWith("TITLE ")) continue
            val fields=row.split(whitespace)
            when(fields.first()) {
                "LUT_3D_SIZE" -> {require(size==0);size=fields[1].toInt();require(size in 2..65) { "Choose a 3D LUT with 2–65 points per axis" };samples=FloatArray(size*size*size*3)}
                "DOMAIN_MIN" -> low=triple(fields.drop(1))
                "DOMAIN_MAX" -> high=triple(fields.drop(1))
                else -> {require(size>0 && fields.size==3 && index+3<=samples.size) { "Expected a 3D .cube colour table" }
                    for(v in triple(fields)) samples[index++]=v }
            }
        }
    }
    require(size>0 && index==samples.size && (0..2).all { high[it]>low[it] }) { "Incomplete colour table or invalid input domain" }
    fun position(v:Int,c:Int)=((v/(GRID-1f)-low[c])/(high[c]-low[c])).coerceIn(0f,1f)*(size-1)
    DataOutputStream(destination.outputStream().buffered()).use { out ->
        for(r in 0 until GRID) for(g in 0 until GRID) for(b in 0 until GRID) {
            val x=position(r,0);val y=position(g,1);val z=position(b,2)
            fun channel(c:Int):Int {
                var sum=0f
                for(dz in 0..1) for(dy in 0..1) for(dx in 0..1) {
                    val ix=(x.toInt()+dx).coerceAtMost(size-1); val iy=(y.toInt()+dy).coerceAtMost(size-1); val iz=(z.toInt()+dz).coerceAtMost(size-1)
                    val w=(1-abs(x-x.toInt()-dx))*(1-abs(y-y.toInt()-dy))*(1-abs(z-z.toInt()-dz))
                    sum+=samples[((iz*size+iy)*size+ix)*3+c]*w
                }
                return (sum.coerceIn(0f,1f)*255).roundToInt()
            }
            out.writeInt(Color.rgb(channel(0),channel(1),channel(2)))
        }
    }
}
