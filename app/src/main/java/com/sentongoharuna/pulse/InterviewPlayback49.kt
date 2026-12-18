package com.sentongoharuna.pulse

import android.app.Dialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.*
import android.widget.*

internal object InterviewPlayback49{
    fun show(host:DevelopUgandaCameraActivity,uri:Uri,review:Uri?,summary:String,k:String,draft:Boolean=false,start52:Int=0,source52:Uri?=null){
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
        val urls=mutableListOf(source52?:state.getString(k+"source",null)?.let{Uri.parse(it)},if(draft)null else uri,review)
        val controls=mutableListOf<TextView>()
        val content=FrameLayout(host)
        var linked:LinearLayout?=null
        var first52=true
        val extra=mutableListOf<VideoView>()
        fun detach52(){extra.forEach{it.stopPlayback()};extra.clear();linked?.let{content.removeView(it)};linked=null
            content.layoutParams?.let{it.height=0};video.layoutParams=FrameLayout.LayoutParams(-1,-1)
        }
        fun style(v:TextView,on:Boolean){
            v.background=GradientDrawable().apply{
                setColor(if(on)0xff134454.toInt() else 0x00000000)
                cornerRadius=dp*14
                setStroke(px(1),if(on)0xff6de6cc.toInt() else 0xff354f69.toInt())
            }
        }
        fun option(row:LinearLayout,name:String,fn:()->Unit):TextView{
            val b=caption(13f,0xfff2f8ff.toInt()).apply{
                text=name;setOnClickListener{Touch52.pulse(this,"Select");fn()}
            }
            style(b,false)
            row.addView(b,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(px(4),px(3),px(4),px(3))})
            return b
        }
        fun play(which:Int){
            val next=if(which<0)uri else urls[which]?:return
            val pos=if(first52)start52 else video.currentPosition.coerceAtLeast(0)
            first52=false;detach52()
            video.stopPlayback()
            current=next
            title.text=when(which){
                0->"01    CLEAN MASTER"
                1->"02    FACIAL INTELLIGENCE"+if("FHD" in summary)"   /   Full HD" else ""
                2->"03    INTERVIEW REVIEW"
                else->"LIVE PREVIEW    /    SILENT DRAFT"
            }
            controls.forEachIndexed{i,v->style(v,i==which)}
            video.setOnPreparedListener{mp->
                if(current==next){
                    if(pos>0){
                        if(android.os.Build.VERSION.SDK_INT>=26)mp.seekTo(pos.toLong(),android.media.MediaPlayer.SEEK_CLOSEST) else video.seekTo(pos)
                    }
                    video.start()
                }
            }
            video.setVideoURI(next)
        }
        if(!draft){
            names.forEachIndexed{i,s->controls+=option(tabs,s){play(i)}}
            option(buttons,"Share"){
                if(current.scheme!="content")Toast.makeText(host,"Private original · use Review to export",Toast.LENGTH_SHORT).show()
                else runCatching{host.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{
                    type="video/mp4";putExtra(Intent.EXTRA_STREAM,current);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData=android.content.ClipData.newRawUri("Interview",current)
                },"Share selected video"))}
            }
            if(host.resources.configuration.screenWidthDp>=600 && !host.getSystemService(android.app.ActivityManager::class.java)!!.isLowRamDevice){
                option(buttons,"Link 3"){
                    if(linked!=null){detach52();return@option}
                    if(urls.any{it==null}){Toast.makeText(host,"Wait for all three videos",Toast.LENGTH_SHORT).show();return@option}
                    val strip=LinearLayout(host)
                    linked=strip
                    val h=content.height/3
                    video.layoutParams=FrameLayout.LayoutParams(-1,content.height-h,Gravity.TOP)
                    content.addView(strip,FrameLayout.LayoutParams(-1,h,Gravity.BOTTOM))
                    for(other in urls.filterNotNull().filter{it!=current}){
                        val v=VideoView(host)
                        if(android.os.Build.VERSION.SDK_INT>=26)v.setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE)
                        extra+=v
                        strip.addView(v,LinearLayout.LayoutParams(0,-1,1f))
                        v.setOnPreparedListener{player->player.setVolume(0f,0f);v.seekTo(video.currentPosition);if(video.isPlaying)v.start()}
                        v.setOnErrorListener{_,_,_->strip.post{detach52();Toast.makeText(host,"Device decoder limit",Toast.LENGTH_SHORT).show()};true}
                        v.setVideoURI(other)
                    }
                    strip.post(object:Runnable{
                        override fun run(){
                            if(linked!==strip)return
                            for(v in extra)if(v.duration>0){
                                if(kotlin.math.abs(v.currentPosition-video.currentPosition)>180)v.seekTo(video.currentPosition)
                                if(video.isPlaying && !v.isPlaying)v.start() else if(!video.isPlaying&&v.isPlaying)v.pause()
                            }
                            strip.postDelayed(this,180)
                        }
                    })
                }
            }
            option(buttons,"Readings"){
                dialog.dismiss()
                val meta=host.duSharedPreferences("interview27.takes",0).getString(uri.toString(),null)?.let{org.json.JSONObject(it)}
                val doc=meta?.let{Store47.read(host,it)}
                if(doc!=null && meta!=null) Desk47(host,meta,doc,{host.studioRecording()},{ }).show()
                else host.readings27?.show()
            }
        }
        option(buttons,"Camera"){dialog.dismiss()}
        layout.addView(title,-1,px(38))
        if(!draft)layout.addView(tabs,-1,px(56))
        content.addView(video,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))
        layout.addView(content,LinearLayout.LayoutParams(-1,0,1f))
        layout.addView(status,-1,px(30))
        layout.addView(buttons,-1,px(56))
        dialog.setContentView(layout)
        val poll=object:Runnable{
            override fun run(){
                if(!dialog.isShowing)return
                val pct=state.getInt(k+"percent",if(source52!=null)100 else 0)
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
            override fun onPause(owner:androidx.lifecycle.LifecycleOwner){if(video.isPlaying)video.pause()}
            override fun onDestroy(owner:androidx.lifecycle.LifecycleOwner){if(dialog.isShowing)dialog.dismiss()}
        }
        dialog.setOnDismissListener{layout.removeCallbacks(poll);detach52();video.stopPlayback();host.lifecycle.removeObserver(observer)}
        host.lifecycle.addObserver(observer)
        dialog.show()
        play(if(draft)-1 else 1)
        poll.run()
    }
}
