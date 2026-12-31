package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.graphics.Color
import android.widget.*

internal class ScanLook1093(private val a:Scanner108Activity){
    private val prefs=a.duSharedPreferences("scanner-look-1093",0)
    private val fields=listOf("Ring colour","Label colour","Ring height","Corners","Line weight","Text size","Text outline")
    private val values=listOf(listOf("Gold","Orange","Red","Green","Pink","White","Black"),
        listOf("White","Black","Gold","Green"),listOf("30","24","28","34","38"),listOf("10","0","5","15","20"),
        listOf("1.15","0.7","1.6","2.3","3"),listOf("12","10","14","16","18"),listOf("Fine","Off","Bold"))
    private val indices=IntArray(fields.size){prefs.getInt(fields[it],0).coerceIn(values[it].indices)}
    val accent get()=intArrayOf(honey108,0xffff6500.toInt(),0xffdc1320.toInt(),0xff008b48.toInt(),0xffd00064.toInt(),Color.WHITE,Color.BLACK)[indices[0]]
    val ink get()=intArrayOf(Color.WHITE,Color.BLACK,honey108,0xff008b48.toInt())[indices[1]]
    val height get()=values[2][indices[2]].toInt()
    val radius get()=values[3][indices[3]].toInt()
    val line get()=values[4][indices[4]].toFloat()
    val font get()=values[5][indices[5]].toInt()
    val edge get()=floatArrayOf(1.45f,0f,2.3f)[indices[6]]
    fun open(){
        val body=a.row76(true).apply{pad76(12,4)}
        fun render(){
            body.removeAllViews()
            for(i in fields.indices){
                body.add76(a.type76(fields[i]+"   ·   "+values[i][indices[i]],14).apply{
                    scanFace(i==0)
                    setOnClickListener{
                        indices[i]=(indices[i]+1)%values[i].size
                        prefs.edit().putInt(fields[i],indices[i]).apply()
                        a.restyle1093();render()
                    }
                },-1,46)
            }
        }
        render()
        AlertDialog.Builder(a).setTitle("Tap to change appearance").setView(ScrollView(a).apply{addView(body)})
            .setNegativeButton("Reset"){_,_->indices.fill(0);prefs.edit().clear().apply();a.restyle1093()}
            .setPositiveButton("Done",null).float1092()
    }
}
