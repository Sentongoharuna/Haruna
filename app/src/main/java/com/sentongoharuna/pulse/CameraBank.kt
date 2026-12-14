package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import androidx.core.widget.TextViewCompat
import kotlin.math.roundToInt

/** The original actions stay individually focusable, including in the vertical mixer bank. */
internal class CameraBank(c:Context,private val skin:InterfaceSkin):LinearLayout(c) {
    private val deck=skin.deck
    private val d=resources.displayMetrics.density
    private fun px(n:Int)=(n*d).roundToInt()
    private val compact=resources.configuration.screenWidthDp<365 || resources.configuration.fontScale>1.24f
    private val rows=when(deck){
        ConsoleStyle.SAMPLER->listOf(3,2)
        ConsoleStyle.MIXER->listOf(1,1,1,1,1)
        ConsoleStyle.DASH->listOf(2,3)
        ConsoleStyle.LINES->if(compact)listOf(3,2) else listOf(5)
        else->if(compact)listOf(3,2) else listOf(5)
    }
    private val gap=when(deck){
        ConsoleStyle.SAMPLER->5
        ConsoleStyle.TAPE->1
        ConsoleStyle.MIXER,ConsoleStyle.DASH->2
        else->4
    }
    init {
        tag="studio_mode_grid"
        orientation=VERTICAL
        for(i in rows.indices)addView(LinearLayout(c),LayoutParams(-1,-2).apply{if(i>0)topMargin=px(gap)})
    }
    fun place(b:Button,index:Int) {
        val row=(0 until childCount).map{getChildAt(it) as LinearLayout}.first{it.childCount<rows[indexOfChild(it)]}
        val label=b.text.toString()
        b.contentDescription=label+" camera"
        b.minWidth=0;b.minimumWidth=0
        b.gravity=Gravity.CENTER
        b.setPaddingRelative(px(2),px(5),px(2),px(6))
        b.minHeight=px(when(deck){
            ConsoleStyle.SAMPLER->64
            ConsoleStyle.MIXER,ConsoleStyle.DASH,ConsoleStyle.LINES->48
            ConsoleStyle.TAPE->68
            else->60
        })
        if(deck==ConsoleStyle.SAMPLER || deck==ConsoleStyle.DASH || deck==ConsoleStyle.MIXER || deck==ConsoleStyle.LINES){
            b.setCompoundDrawablesRelative(null,null,null,null)
            if(deck==ConsoleStyle.SAMPLER){
                b.isSingleLine=false
                b.maxLines=2
                b.typeface=Typeface.MONOSPACE
                b.text="0"+(index+1)+"\n"+label
            }
            if(deck==ConsoleStyle.MIXER){
                b.gravity=Gravity.CENTER_VERTICAL or Gravity.START
                b.setPaddingRelative(px(10),px(4),px(5),px(4))
                b.text=label.uppercase(java.util.Locale.US)
            }
        }
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(b,11,if(deck==ConsoleStyle.MIXER)12 else 13,1,android.util.TypedValue.COMPLEX_UNIT_SP)
        row.addView(b,LayoutParams(0,-2,1f).apply{if(row.childCount>0)marginStart=px(gap)})
    }
}
