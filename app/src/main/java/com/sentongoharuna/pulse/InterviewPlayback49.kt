package com.sentongoharuna.pulse

import android.app.Dialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.*
import android.widget.*

internal object InterviewPlayback49{
    fun show(host:DevelopUgandaCameraActivity,uri:Uri,review:Uri?,summary:String,k:String,draft:Boolean=false){
        val state=InterviewQueue49.state(host)
        val dialog=Dialog(host,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val layout=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff071321.toInt())}
        val dp=host.resources.displayMetrics.density
        fun px(n:Int)=(n*dp).toInt()
        fun caption(size:Float,ink:Int)=TextView(host).apply{setTextColor(ink);textSize=size;gravity=Gravity.CENTER}
        val title=caption(16f,0xff86edd6.toInt())
        val status=caption(12f,0xffbdd3e6.toInt())
        val video=VideoView(host).apply{tag="play49";setMediaController(MediaController(host))}
        val tabs=LinearLayout(host)
        val buttons=LinearLayout(host)
        var current=uri
        val names=listOf("01 Clean","02 Analysis","03 Review")
        val urls=mutableListOf(state.getString(k+"source",null)?.let{Uri.parse(it)},if(draft)null else uri,review)
        val controls=mutableListOf<TextView>()
        fun style(v:TextView,on:Boolean){
            v.background=GradientDrawable().apply{
                setColor(if(on)0xff134454.toInt() else 0x00000000)
                cornerRadius=dp*14
                setStroke(px(1),if(on)0xff6de6cc.toInt() else 0xff354f69.toInt())
            }
        }
        fun option(row:LinearLayout,name:String,fn:()->Unit):TextView{
            val b=caption(13f,0xfff2f8ff.toInt()).apply{
                text=name;setOnClickListener{performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);fn()}
            }
            style(b,false)
            row.addView(b,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(px(4),px(3),px(4),px(3))})
            return b
        }
        val strip=LinearLayout(host)
        val followers=mutableListOf<VideoView>()
        var player54:android.media.MediaPlayer?=null
        var seeking54=false
        fun advance54(dir:Int){
            if(seeking54)return
            val player=player54?:return
            seeking54=true;video.pause();followers.forEach{it.pause()}
            val clip=current;val here=video.currentPosition.toLong()*1000L
            Thread{
                val r=android.media.MediaExtractor()
                val pts=runCatching{
                    r.setDataSource(host,clip,null)
                    val track=(0 until r.trackCount).first{r.getTrackFormat(it).getString("mime")?.startsWith("video/")==true}
                    r.selectTrack(track)
                    r.seekTo((here-1100L).coerceAtLeast(0),android.media.MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                    var result=-1L
                    var after=0
                    while(r.sampleTime>=0 && after<16){
                        val t=r.sampleTime
                        if(t>here+750L){after++;if(dir>0 && (result<0 || t<result))result=t}
                        if(dir<0 && t<here-750L && t>result)result=t
                        if(!r.advance())break
                    }
                    result
                }.getOrDefault(-1L)
                r.release()
                host.runOnUiThread{
                    seeking54=false
                    if(dialog.isShowing && clip==current && player54===player){
                        if(pts<0)Toast.makeText(host,"No adjacent frame",Toast.LENGTH_SHORT).show()
                        else{
                            val ms=(pts+500)/1000
                            if(android.os.Build.VERSION.SDK_INT>=26)player.seekTo(ms,android.media.MediaPlayer.SEEK_CLOSEST)
                            else player.seekTo(ms.toInt())
                            followers.forEach{it.seekTo(ms.toInt())}
                            title.text=names[urls.indexOf(current).coerceAtLeast(0)]+"    "+time47(ms)
                        }
                    }
                }
            }.start()
        }
        var opened=false
        var loading=false
        var resume=true
        var head=0
        fun unlink(){
            followers.forEach{it.stopPlayback()}
            followers.clear()
            strip.removeAllViews()
            strip.visibility=View.GONE
        }
        fun sync(){
            if(!dialog.isShowing || followers.isEmpty())return
            for(other in followers.toList())if(other.duration>0){
                if(kotlin.math.abs(other.currentPosition-video.currentPosition)>160){
                    other.seekTo(video.currentPosition.coerceAtLeast(0))
                }
                if(video.isPlaying && !other.isPlaying)other.start()
                else if(!video.isPlaying && other.isPlaying)other.pause()
            }
            strip.postDelayed({sync()},400L)
        }
        fun play(which:Int){
            val next=if(which<0)uri else urls[which]?:return
            if(opened && next==current)return
            unlink()
            if(opened && !loading){resume=video.isPlaying;head=video.currentPosition.coerceAtLeast(0)}
            opened=true;loading=true
            player54=null;video.stopPlayback()
            current=next
            title.text=when(which){
                0->"01    CLEAN MASTER"
                1->"02    FACIAL INTELLIGENCE"+if("FHD" in summary)"   /   Full HD" else ""
                2->"03    INTERVIEW REVIEW"
                else->"LIVE PREVIEW    /    SILENT DRAFT"
            }
            controls.forEachIndexed{i,v->style(v,i==which)}
            video.setOnPreparedListener{mp->
                if(current==next && dialog.isShowing){
                    player54=mp;loading=false
                    val t=head.coerceIn(0,(mp.duration-1).coerceAtLeast(0))
                    if(android.os.Build.VERSION.SDK_INT>=26)mp.seekTo(t.toLong(),android.media.MediaPlayer.SEEK_CLOSEST) else mp.seekTo(t)
                    if(resume)video.start()
                }
            }
            video.setVideoURI(next)
        }
        if(!draft){
            names.forEachIndexed{i,s->controls+=option(tabs,s){play(i)}}
            if(host.resources.configuration.screenWidthDp>=600)option(buttons,"Link 3"){
                if(followers.isNotEmpty())unlink()
                else if(urls.any{it==null} || loading)Toast.makeText(host,"Wait for all three videos",Toast.LENGTH_SHORT).show()
                else{
                    strip.visibility=View.VISIBLE
                    for((i,u)in urls.withIndex())if(u!=null && u!=current){
                        val tile=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL}
                        val other=VideoView(host)
                        tile.addView(caption(12f,0xff86edd6.toInt()).apply{text=names[i]},-1,px(22))
                        tile.addView(other,-1,-1)
                        strip.addView(tile,LinearLayout.LayoutParams(0,-1,1f))
                        followers.add(other)
                        other.setOnPreparedListener{mp->
                            mp.setVolume(0f,0f)
                            if(android.os.Build.VERSION.SDK_INT>=26)mp.seekTo(video.currentPosition.toLong(),android.media.MediaPlayer.SEEK_CLOSEST)
                            else mp.seekTo(video.currentPosition)
                            if(video.isPlaying)other.start()
                        }
                        other.setOnErrorListener{_,_,_->
                            unlink();Toast.makeText(host,"Decoder limit · use the video tabs",Toast.LENGTH_LONG).show();true
                        }
                        other.setVideoURI(u)
                    }
                    sync()
                }
            }
            option(buttons,"Checks"){
                android.app.AlertDialog.Builder(host).setTitle("Saved video checks")
                    .setMessage(state.getString(k+"audit53","Final checks pending"))
                    .setPositiveButton("Close",null).show()
            }
            option(buttons,"Share"){
                if(current.scheme!="content")Toast.makeText(host,"Private original · use Review to export",Toast.LENGTH_SHORT).show()
                else runCatching{host.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{
                    type="video/mp4";putExtra(Intent.EXTRA_STREAM,current);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData=android.content.ClipData.newRawUri("Interview",current)
                },"Share selected video"))}
            }
            option(buttons,"Readings"){dialog.dismiss();host.readings27?.show()}
        }
        option(buttons,"Camera"){dialog.dismiss()}
        layout.addView(title,-1,px(38))
        if(!draft)layout.addView(tabs,-1,px(54))
        if(!draft){
            val steps54=LinearLayout(host)
            option(steps54,"‹  Previous frame"){advance54(-1)}
            option(steps54,"Next frame  ›"){advance54(1)}
            layout.addView(steps54,-1,px(48))
        }
        val content=FrameLayout(host)
        content.addView(video,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))
        layout.addView(content,LinearLayout.LayoutParams(-1,0,1f))
        strip.visibility=View.GONE
        layout.addView(strip,LinearLayout.LayoutParams(-1,0,.62f))
        layout.addView(status,-1,px(30))
        layout.addView(buttons,-1,px(56))
        dialog.setContentView(layout)
        val poll=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                val pct=state.getInt(k+"percent",0)
                if(draft && (state.contains(k+"two") || pct<0)){dialog.dismiss();return}
                if(urls[2]==null)urls[2]=state.getString(k+"three",null)?.let{Uri.parse(it)}
                controls.forEachIndexed{i,v->v.isEnabled=urls[i]!=null;v.alpha=if(v.isEnabled)1f else .45f}
                status.text=when{
                    pct==100->"100%    ·    "+urls.count{it!=null}+" videos ready"
                    pct<0->"Review interrupted    ·    "+state.getString(k+"status","")
                    else->state.getString(k+"status","")+"    $pct%"+state.getString(k+"eta","")
                }
                if(pct in 0..99)layout.postDelayed(this,540L)
            }
        }
        val observer=object:androidx.lifecycle.DefaultLifecycleObserver{
            override fun onPause(owner:androidx.lifecycle.LifecycleOwner){if(video.isPlaying)video.pause();followers.forEach{if(it.isPlaying)it.pause()}}
            override fun onDestroy(owner:androidx.lifecycle.LifecycleOwner){if(dialog.isShowing)dialog.dismiss()}
        }
        dialog.setOnDismissListener{layout.removeCallbacks(poll);unlink();video.stopPlayback();host.lifecycle.removeObserver(observer)}
        host.lifecycle.addObserver(observer)
        dialog.show()
        play(if(draft)-1 else 1)
        poll.run()
    }
}
