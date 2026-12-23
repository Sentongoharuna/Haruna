package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*

/** Only pass photos already permitted by the receiving phone's lock-screen policy. */
internal object CallPortrait93 {
    fun show(a:Activity, photo:Bitmap?, quiet:Boolean, video:Boolean):View{
        val sw=Glass93.ink(a)
        val accent=if(photo==null)sw.accent else {
            val average=runCatching {
                val tiny=Bitmap.createScaledBitmap(photo,8,8,true)
                var r=0;var g=0;var b=0
                for(y in 0..7)for(x in 0..7){
                    val pixel=tiny.getPixel(x,y)
                    r+=Color.red(pixel);g+=Color.green(pixel);b+=Color.blue(pixel)
                }
                Color.rgb(r/64,g/64,b/64)
            }.getOrDefault(sw.accent)
            Glass93.mix(sw.accent,average,.45f)
        }
        val frame=FrameLayout(a).apply{importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS}
        val ring=View(a).apply{
            background=GradientDrawable().apply{
                shape=GradientDrawable.OVAL
                setStroke(a.dp76(2),accent)
            }
            if(!quiet && Island89.motion(a) && Glass93.budget(a)!=2){
                startAnimation(android.view.animation.AlphaAnimation(.35f,1f).apply{
                    duration=950L;repeatMode=android.view.animation.Animation.REVERSE
                    repeatCount=android.view.animation.Animation.INFINITE
                })
            }
        }
        frame.addView(ring,FrameLayout.LayoutParams(-1,-1))
        val inner=if(photo!=null)ImageView(a).apply{
            setImageBitmap(photo)
            scaleType=ImageView.ScaleType.CENTER_CROP
        }else a.type76(if(video)"VIDEO" else "DU",20,sw.text,true).apply{gravity=Gravity.CENTER}
        inner.background=GradientDrawable().apply{
            shape=GradientDrawable.OVAL
            setColor(Glass93.mix(sw.panel,accent,.24f))
        }
        inner.clipToOutline=true
        val size=a.dp76(if(photo==null)56 else 130)
        frame.addView(inner,FrameLayout.LayoutParams(size,size,Gravity.CENTER))
        return frame
    }
}
