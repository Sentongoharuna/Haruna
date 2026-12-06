package com.sentongoharuna.pulse

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.Locale
import kotlin.math.min

/** Renders an already trimmed and styled clip. Reverse decoding uses short chunks
 * so decoder memory does not grow with the duration of the take. */
internal class TimelineTimeRender {
    @Volatile private var cancelled = false
    @Volatile private var activeId: Long = -1
    fun cancel() {
        cancelled = true
        val id = activeId
        if (id >= 0) FFmpegKit.cancel(id)
    }

    private fun run(args: List<String>) {
        check(!cancelled) { "Cancelled" }
        val done = java.util.concurrent.CountDownLatch(1)
        val job = FFmpegKit.executeWithArgumentsAsync((listOf("-hide_banner", "-loglevel", "error", "-y") + args).toTypedArray(),
            { done.countDown() })
        activeId = job.sessionId
        if (cancelled) FFmpegKit.cancel(job.sessionId)
        try {
            done.await()
            check(!cancelled && ReturnCode.isSuccess(job.returnCode)) {
                if (cancelled) "Cancelled" else job.allLogsAsString.trim().takeLast(300).ifEmpty { "Video processing failed" }
            }
        } finally { activeId = -1 }
    }

    fun portrait(source:File,output:File) {
        // Extract warm skin-range chroma as a soft matte, then blend a spatially smoothed copy.
        val graph="[0:v]format=yuv444p,split=3[base][smooth][key];"+
            "[smooth]gblur=sigma=1.8[soft];[key]format=yuva444p,chromakey=0xBD896E:0.12:0.09,alphaextract,negate[mask];"+
            "[base][soft][mask]maskedmerge,format=yuv420p[v]"
        run(listOf("-i",source.path,"-filter_complex_threads","1","-filter_complex",graph,"-map","[v]","-map","0:a:0?",
            "-c:v","mpeg4","-q:v","3","-threads","2","-c:a","copy",output.path))
    }

    fun dialogue(source: File, output: File, kind: String, durationMs: Long) {
        val seconds = durationMs / 1000.0
        val fade = minOf(1.0, seconds / 2)
        val filter = when (kind) {
            "Reduce background noise" -> "afftdn=nf=-25"
            "Enhance dialogue" -> "highpass=f=90,equalizer=f=3000:t=q:w=1:g=3,acompressor=threshold=0.13:ratio=2"
            "Normalise clip loudness" -> "loudnorm=I=-16:TP=-1.5:LRA=11"
            "Fade audio in and out" -> "afade=t=in:d=$fade,afade=t=out:st=${seconds-fade}:d=$fade"
            "Lower clip volume" -> "volume=0.5"
            "Raise clip volume" -> "volume=1.4,alimiter=limit=0.96"
            else -> error("Unknown audio edit")
        }
        run(listOf("-i",source.path,"-map","0:v:0","-map","0:a:0","-af",filter,
            "-c:v","copy","-c:a","aac","-ar","48000","-b:a","160k",output.path))
    }

    fun repair(source:File,output:File,kind:String,level:Int) {
        require(level in 0..2)
        val filter=when(kind){
            "Stabilise" -> {
                val radius=listOf(16,32,48)[level]
                "deshake=rx=$radius:ry=$radius:edge=mirror:blocksize=8:contrast=24:search=less"
            }
            "Reduce flicker" -> "deflicker=size=${listOf(3,7,15)[level]}:mode=am"
            "Relight" -> when(level){
                0 -> "curves=all='0/0 0.20/0.32 0.50/0.59 0.80/0.83 1/1'"
                1 -> "curves=all='0/0 0.25/0.28 0.55/0.57 0.78/0.73 1/0.93'"
                else -> "geq=lum='clip(lum(X,Y)+32*max(0,1-2*((X/W-0.5)*(X/W-0.5)+(Y/H-0.4)*(Y/H-0.4)))*(1-lum(X,Y)/255),0,255)':cb='cb(X,Y)':cr='cr(X,Y)'"
            }
            else -> error("Unknown picture repair")
        }
        run(listOf("-i",source.path,"-map","0:v:0","-map","0:a:0?","-vf",filter,"-c:v","mpeg4","-q:v","3",
            "-pix_fmt","yuv420p","-threads","2","-c:a","copy",output.path))
    }

    fun transition(source:File,output:File,splitMs:Long,lengthMs:Long,durationMs:Long,kind:String,hasAudio:Boolean) {
        require(kind in shotTransitions.values && durationMs in 1..minOf(splitMs,lengthMs-splitMs))
        fun sec(ms:Long)=String.format(Locale.US,"%.3f",ms/1000.0)
        val duration=sec(durationMs)
        val graph="[0:v]setpts=PTS-STARTPTS,fps=30[a];[1:v]setpts=PTS-STARTPTS,fps=30[b];"+
            "[a][b]xfade=transition=$kind:duration=$duration:offset=${sec(splitMs-durationMs)},format=yuv420p[v]"+
            if(hasAudio) ";[0:a][1:a]acrossfade=d=$duration[aout]" else ""
        val args=mutableListOf("-t",sec(splitMs),"-i",source.path,"-ss",sec(splitMs),"-i",source.path,
            "-filter_complex_threads","1","-filter_complex",graph,"-map","[v]")
        if(hasAudio)args.addAll(listOf("-map","[aout]","-c:a","aac","-b:a","160k"))
        run(args+listOf("-c:v","mpeg4","-q:v","3","-threads","2",output.path))
    }

    fun render(source: File, output: File, lengthMs: Long, reverse: Boolean, rate: Float, progress: (Int) -> Unit) {
        require(lengthMs > 0 && rate in .25f..1f)
        val work = createWorkDir(output.parentFile!!)
        val codecs = listOf("-c:v","mpeg4","-q:v","3","-pix_fmt","yuv420p","-threads","2","-c:a","aac","-b:a","160k")
        fun seconds(ms: Long) = String.format(Locale.US, "%.3f", ms/1000.0)
        try {
            if (reverse) {
                val files = mutableListOf<File>()
                var start = 0L
                while (start < lengthMs) {
                    val count = min(1000L,lengthMs-start)
                    val chunk = File(work,"part-${files.size}.mkv")
                    run(listOf("-ss",seconds(start),"-t",seconds(count),"-i",source.path,
                        "-map","0:v:0","-map","0:a:0?","-vf","reverse,setpts=PTS-STARTPTS",
                        "-af","areverse,asetpts=PTS-STARTPTS") + codecs + listOf("-c:a","pcm_s16le",chunk.path))
                    files.add(chunk)
                    start += count
                    progress((start*90/lengthMs).toInt())
                }
                val manifest = File(work,"order.txt")
                manifest.writeText(files.asReversed().joinToString("\n") { "file '${it.name}'" })
                run(listOf("-f","concat","-safe","1","-i",manifest.path,"-c:v","copy","-c:a","aac","-b:a","160k",output.path))
            } else {
                val audio = if (rate == .25f) "atempo=0.5,atempo=0.5" else "atempo=$rate"
                val video = "setpts=(PTS-STARTPTS)/$rate,tpad=stop_mode=clone:stop_duration=0.5," +
                    "minterpolate=fps=30:mi_mode=mci:mc_mode=aobmc:me_mode=bidir:vsbmc=1"
                run(listOf("-i",source.path,"-map","0:v:0","-map","0:a:0?","-vf",video,"-af",audio,
                    "-t",seconds((lengthMs/rate.toDouble()).toLong())) + codecs + output.path)
            }
            progress(100)
        } finally { work.deleteRecursively() }
    }
}

private fun createWorkDir(parent: File): File =
    File(parent, "time-work-${java.util.UUID.randomUUID()}").also { check(it.mkdir()) }
