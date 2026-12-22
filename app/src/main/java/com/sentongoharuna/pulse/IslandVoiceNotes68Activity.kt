package com.sentongoharuna.pulse

import android.app.Activity
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

/** Private playback and deletion of local microphone notes. */
class IslandVoiceNotes68Activity:Activity(){
    private val skin by lazy{IslandMusic21.skin(this)}
    private lateinit var body:LinearLayout
    private var player:MediaPlayer?=null
    private fun dp(v:Int)=px15(v)
    private fun tile(s:String)=TextView(this).apply{text=s;textSize=17f;gravity=Gravity.CENTER_VERTICAL
        minHeight=dp(56);setTextColor(skin.ink)
        background=CameraLayout21.face(this@IslandVoiceNotes68Activity,false,skin.corners,skin)
        setPadding(dp(12),dp(8),dp(12),dp(8))}
    override fun onCreate(state:Bundle?){super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL
            background=plate15(skin.page,skin.border,skin.corners)
            setPadding(dp(12),dp(12),dp(12),dp(12))}
        scroll.addView(body);setContentView(scroll);render()
    }
    override fun onDestroy(){player?.release();player=null;super.onDestroy()}
    private fun render(){body.removeAllViews()
        body.addView(tile("‹  Private microphone notes").apply{setOnClickListener{finish()}})
        body.addView(tile("These files capture the device microphone only. Phone call audio may be absent."))
        val folder=File(filesDir,"voice-notes")
        val files=folder.listFiles()?.filter{it.isFile && it.extension=="m4a"}
            ?.sortedByDescending{it.lastModified()}.orEmpty()
        if(files.isEmpty())body.addView(tile("No microphone notes saved"))
        files.forEach{file->
            val stamp=android.text.format.DateFormat.getDateFormat(this).format(java.util.Date(file.lastModified()))
            val button=tile("▶  $stamp · ${file.length()/1024} KB · tap to play or stop")
            button.setOnClickListener{
                player?.release();player=null
                if(button.tag!=true){
                    runCatching{MediaPlayer().apply{setDataSource(file.absolutePath);prepare()
                        setOnCompletionListener{it.release();if(player===it)player=null;button.tag=false};start()}}
                        .onSuccess{player=it;button.tag=true}
                        .onFailure{android.widget.Toast.makeText(this,"Unable to play note",android.widget.Toast.LENGTH_SHORT).show()}
                }else button.tag=false
            }
            button.setOnLongClickListener{
                android.app.AlertDialog.Builder(this).setTitle("Delete microphone note?")
                    .setMessage(file.name).setNegativeButton("Keep",null)
                    .setPositiveButton("Delete"){_,_->player?.release();player=null;file.delete();render()}.show();true
            }
            body.addView(button,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)})
        }
    }
}
