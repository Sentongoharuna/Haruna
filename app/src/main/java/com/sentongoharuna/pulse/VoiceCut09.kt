package com.sentongoharuna.pulse

import android.app.*
import android.graphics.*
import android.media.*
import android.view.View
import android.widget.*
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.*

/** Edit a private draft. Packet boundaries are preserved, so no second AAC encode is needed. */
internal object VoiceCut09 {
    fun cut(source:File,dest:File,fromMs:Int,toMs:Int){
        require(fromMs>=0 && toMs-fromMs>=350 && source!=dest)
        val ex=MediaExtractor()
        try{
            ex.setDataSource(source.path)
            val format=ex.getTrackFormat(0)
            require(format.getString(MediaFormat.KEY_MIME)==MediaFormat.MIMETYPE_AUDIO_AAC)
            ex.selectTrack(0)
            val mux=MediaMuxer(dest.path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            try{
                val track=mux.addTrack(format)
                mux.start()
                var first=-1L
                val bytes=ByteBuffer.allocateDirect(65536)
                val info=MediaCodec.BufferInfo()
                // AAC priming may have a negative presentation time. Only the
                // track index identifies exhaustion, so advance past preroll.
                var previous=Long.MIN_VALUE
                while(ex.sampleTrackIndex>=0){
                    val t=ex.sampleTime
                    if(t>=toMs*1000L)break
                    if(t>=fromMs*1000L && t>previous){
                        bytes.clear()
                        val n=ex.readSampleData(bytes,0)
                        if(n<=0)break
                        if(first<0)first=t
                        info.set(0,n,t-first,MediaCodec.BUFFER_FLAG_KEY_FRAME)
                        mux.writeSampleData(track,bytes,info)
                        previous=t
                    }
                    if(!ex.advance())break
                }
                check(first>=0 && previous>first){"No usable AAC frames in selection"}
                mux.stop()
            }finally{mux.release()}
        }finally{ex.release()}
    }
    private class Signal(a:Activity,val samples:List<Int>):View(a){
        var lo=0f; var hi=1f
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
        val sw=Glass93.ink(a,dark=false)
        var cursor=-1f
        override fun onDraw(c:Canvas){
            val n=min(samples.size,100)
            if(n==0)return
            val step=width.toFloat()/n
            paint.strokeWidth=max(step*.56f,1f)
            for(i in 0 until n){
                var peak=0
                for(j in i*samples.size/n until (i+1)*samples.size/n)peak=max(peak,samples[j])
                val x=(i+.5f)*step
                val h=max(2f,height*.43f*sqrt(peak.coerceIn(0,32767)/32767f))
                paint.color=if((i+.5f)/n in lo..hi)sw.accent else sw.edge
                c.drawLine(x,height*.5f-h,x,height*.5f+h,paint)
            }
            paint.strokeWidth=3f
            for(f in listOf(lo,hi,cursor)){
                if(f<0f)continue
                paint.color=if(f==cursor)sw.text else sw.accent
                c.drawLine(width*f,0f,width*f,height.toFloat(),paint)
            }
        }
    }
    fun editor(a:Activity,source:File,samples:List<Int>,cancel:()->Unit,copy:Boolean=false,send:(File)->Unit):AlertDialog {
        val p=MediaPlayer().apply{setDataSource(source.path);prepare()}
        val length=p.duration.coerceAtLeast(1)
        val col=a.row76(true).apply{background=Finish11.surface(a);pad76(12)}
        val wave=Signal(a,samples)
        val range=a.type76("",15,ice76,true)
        val start=SeekBar(a).apply{tag="note11.start";max=length;contentDescription="Trim start"}
        val end=SeekBar(a).apply{max=length;progress=length;contentDescription="Trim end"}
        fun sync(){
            range.text="%.2f – %.2f seconds".format(java.util.Locale.US,start.progress/1000.0,end.progress/1000.0)
            wave.lo=start.progress.toFloat()/length;wave.hi=end.progress.toFloat()/length
            wave.invalidate()
        }
        val history=java.util.ArrayDeque<Pair<Int,Int>>()
        fun remember(){
            val pair=start.progress to end.progress
            if(history.peekLast()!=pair)history.addLast(pair)
            if(history.size>32)history.removeFirst()
        }
        fun move(first:Boolean,ms:Int){
            if(p.isPlaying)p.pause()
            val (x,y)=Note11.selection(length,start.progress,end.progress,first,ms)
            start.progress=x;end.progress=y
            wave.cursor=-1f
            sync()
        }
        val listener=object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){
                if(user){
                    move(v===start,n)
                }
                sync()
            }
            override fun onStartTrackingTouch(b:SeekBar){remember();Glass93.feedback(b)}
            override fun onStopTrackingTouch(b:SeekBar){}
        }
        start.setOnSeekBarChangeListener(listener);end.setOnSeekBarChangeListener(listener);sync()
        col.add76(wave,h=64);col.add76(range)
        col.add76(a.type76("Start",13));col.add76(start,h=48)
        col.add76(a.type76("End",13));col.add76(end,h=48)
        val fine=a.row76()
        for(first in listOf(true,false))for(delta in listOf(-20,20)){
            val label=(if(first)"Start" else "End")+(if(delta>0)"\n+20" else "\n−20")
            fine.add76(a.btn76(label){
                remember()
                move(first,(if(first)start else end).progress+delta)
            }.apply{maxLines=3;tag="note11.$first.$delta";contentDescription=label+" milliseconds"},0,-2,1f,1)
        }
        col.add76(fine)
        val tools=a.row76()
        val repeat=CheckBox(a).apply{text="Loop selection";setTextColor(Glass93.ink(a,dark=false).text)}
        tools.add76(repeat,0,-2,1f,2)
        tools.add76(a.btn76("Undo"){
            history.pollLast()?.let{if(p.isPlaying)p.pause();start.progress=it.first;end.progress=it.second;wave.cursor=-1f;sync()}
        }.apply{tag="note11.undo"},0,-2,1f,2)
        col.add76(tools)
        val controls=a.row76()
        controls.add76(a.btn76("Play selection"){
            if(p.isPlaying)p.pause()
            if(android.os.Build.VERSION.SDK_INT>=26)p.seekTo(start.progress.toLong(),MediaPlayer.SEEK_CLOSEST)
            else p.seekTo(start.progress)
            p.start()
        },0,-2,1f,2)
        controls.add76(a.btn76("Reset"){remember();if(p.isPlaying)p.pause();start.progress=0;end.progress=length},0,-2,1f,2)
        col.add76(controls)
        Finish09.finish(col)
        val d=AlertDialog.Builder(a).setTitle(if(copy)"Edit a local copy" else "Review voice note")
            .setView(ScrollView(a).apply{addView(col)})
            .setPositiveButton(if(copy)"Save copy" else "Send",null).setNegativeButton(if(copy)"Cancel" else "Discard"){_,_->cancel()}
            .setOnCancelListener{cancel()}.create()
        val monitor=object:Runnable{
            override fun run(){
                if(!d.isShowing)return
                if(p.isPlaying){
                    val now=p.currentPosition
                    wave.cursor=now.toFloat()/length
                    wave.invalidate()
                    if(now>=end.progress){
                        if(repeat.isChecked)p.seekTo(start.progress) else p.pause()
                    }
                }
                col.postDelayed(this,45)
            }
        }
        p.setOnCompletionListener{if(d.isShowing && repeat.isChecked){p.seekTo(start.progress);p.start()}}
        d.setOnDismissListener{col.removeCallbacks(monitor);p.release()}
        d.show();col.post(monitor)
        val button=d.getButton(AlertDialog.BUTTON_POSITIVE)
        button.setOnClickListener{
            if(p.isPlaying)p.pause()
            val left=start.progress;val right=end.progress
            if(left==0&&right==length){d.dismiss();send(source);return@setOnClickListener}
            button.requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=false;start.requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=false;end.requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=false
            for(row in listOf(controls,tools,fine))for(i in 0 until row.childCount)row.getChildAt(i).requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=false
            Thread({
                var tmp:File?=null
                val out=runCatching{
                    val f=File.createTempFile("send86-",".m4a",a.cacheDir);tmp=f
                    cut(source,f,left,right);f
                }.getOrNull()
                a.runOnUiThread{
                    if(!d.isShowing || a.isDestroyed || a.isFinishing)tmp?.delete()
                    else if(out!=null){d.dismiss();send(out)}
                    else{
                        tmp?.delete();button.requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=true;start.requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=true;end.requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=true
                        for(row in listOf(controls,tools,fine))for(i in 0 until row.childCount)row.getChildAt(i).requires953("Wait for the current audio edit to complete before adjusting or saving again.").isEnabled=true
                        Toast.makeText(a,"Cannot trim this note. Reset to keep the original.",Toast.LENGTH_LONG).show()
                    }
                }
            },"DU-note-cut").start()
        }
        return d
    }
}
