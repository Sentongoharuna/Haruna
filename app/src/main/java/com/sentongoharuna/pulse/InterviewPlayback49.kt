package com.sentongoharuna.pulse

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.*
import android.widget.*

internal object InterviewPlayback49{
    fun show(host:DevelopUgandaCameraActivity,uri:Uri,review:Uri?,summary:String){
        val dialog=Dialog(host,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val layout=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff071321.toInt())}
        val dp=host.resources.displayMetrics.density
        val title=TextView(host).apply{
            setTextColor(0xff86edd6.toInt());textSize=17f;gravity=Gravity.CENTER
            text="02    FACIAL INTELLIGENCE"+if("FHD" in summary)"   /   Full HD" else ""
        }
        val video=VideoView(host).apply{tag="play49";setMediaController(MediaController(host))}
        val buttons=LinearLayout(host)
        fun option(name:String,fn:()->Unit){
            val button=Button(host).apply{isAllCaps=false;text=name;textSize=14f;setOnClickListener{fn()}}
            buttons.addView(button,LinearLayout.LayoutParams(0,-1,1f))
        }
        option("Share video 2"){
            host.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{
                type="video/mp4";putExtra(Intent.EXTRA_STREAM,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData=android.content.ClipData.newRawUri("Analysis",uri)
            },"Share facial analysis"))
        }
        if(review!=null)option("Review 3"){
            video.stopPlayback();title.text="03    INTERVIEW REVIEW";video.setVideoURI(review);video.start()
        }
        option("Camera"){dialog.dismiss()}
        layout.addView(title,-1,(52*dp).toInt())
        val content=FrameLayout(host)
        content.addView(video,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))
        layout.addView(content,LinearLayout.LayoutParams(-1,0,1f))
        layout.addView(buttons,-1,(58*dp).toInt())
        dialog.setContentView(layout)
        dialog.setOnDismissListener{video.stopPlayback()}
        host.lifecycle.addObserver(object:androidx.lifecycle.DefaultLifecycleObserver{
            override fun onPause(owner:androidx.lifecycle.LifecycleOwner){if(video.isPlaying)video.pause()}
            override fun onDestroy(owner:androidx.lifecycle.LifecycleOwner){if(dialog.isShowing)dialog.dismiss();owner.lifecycle.removeObserver(this)}
        })
        dialog.show()
        video.setVideoURI(uri);video.start()
    }
}
