package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.net.Uri
import androidx.media3.common.*
import androidx.media3.effect.SingleColorLut
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlin.math.roundToInt

internal object Gpu99 {
    fun cube(recipe:Recipe943):Array<Array<IntArray>>{
        val map=Film964.mapping99(recipe)
        fun code(d:Double)=(d.coerceIn(0.0,1.0)*255).roundToInt()
        return Array(33){r->Array(33){g->IntArray(33){b->
            val v=doubleArrayOf(r/32.0,g/32.0,b/32.0)
            map(v)
            (255 shl 24) or (code(v[0]) shl 16) or (code(v[1]) shl 8) or code(v[2])
        }}}
    }
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun open(a:Activity,u:Uri,start:Long,lut:Array<Array<IntArray>>,fail:()->Unit):AlertDialog{
        val view=PlayerView(a)
        val dialog=AlertDialog.Builder(a).setTitle("GPU   /   SDR colour preview").setView(view).setPositiveButton("Close",null).create()
        val p=ExoPlayer.Builder(a).build()
        try{
            dialog.setOnDismissListener{view.player=null;p.release()}
            p.addListener(object:Player.Listener{
                override fun onPlayerError(error:PlaybackException){dialog.dismiss();fail()}
            })
            p.setVideoEffects(listOf(SingleColorLut.createFromCube(lut)))
            p.setMediaItem(MediaItem.fromUri(u),start)
            p.repeatMode=Player.REPEAT_MODE_ONE
            view.player=p
            dialog.show()
            view.layoutParams=view.layoutParams.apply{height=a.resources.displayMetrics.heightPixels/2}
            p.prepare();p.play()
            return dialog
        }catch(e:Exception){
            if(dialog.isShowing)dialog.dismiss()else p.release()
            throw e
        }
    }
}
