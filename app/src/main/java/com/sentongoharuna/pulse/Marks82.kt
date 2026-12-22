package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.Drawable
import android.widget.TextView

/** Small line illustrations keep the dialler, Island and planner legible at folded widths. */
internal class Mark82(private val kind:String,private val ink:Int):Drawable(){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        color=ink;strokeWidth=1.65f;style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND
    }
    override fun setAlpha(alpha:Int){pen.alpha=alpha}
    override fun setColorFilter(filter:ColorFilter?){pen.colorFilter=filter}
    @Deprecated("Deprecated in Android") override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun draw(c:Canvas){
        val p=pen
        c.save();c.translate(bounds.left.toFloat(),bounds.top.toFloat());c.scale(bounds.width()/24f,bounds.height()/24f)
        fun line(x:Int,y:Int,u:Int,v:Int)=c.drawLine(x.toFloat(),y.toFloat(),u.toFloat(),v.toFloat(),p)
        when(kind){
            "files"->{line(3,6,9,6);line(9,6,12,9);line(12,9,21,9);line(21,9,21,20);line(21,20,3,20);line(3,20,3,6);line(3,11,21,11)}
            "tasks"->{c.drawRoundRect(4f,4f,20f,22f,3f,3f,p);line(9,2,15,2);line(8,13,11,16);line(11,16,16,10)}
            "poll"->{line(4,5,4,20);line(4,20,21,20);line(8,7,18,7);line(8,11,13,11);line(8,15,21,15)}
            "monitor"->{c.drawRoundRect(2f,4f,22f,17f,2f,2f,p);line(12,17,12,21);line(7,21,17,21);line(5,12,8,12);line(8,12,11,8);line(11,8,14,13);line(14,13,18,10)}
            "open"->{c.drawCircle(12f,12f,8f,p);c.drawCircle(12f,12f,4f,p);line(12,1,12,4);line(12,20,12,23);line(1,12,4,12);line(20,12,23,12)}
            "dial76"->for(i in 0..8)c.drawCircle(6f+(i%3)*6,5f+(i/3)*7,1.3f,p)
            "options63"->for(i in 0..2){
                val y=5+i*7;val x=listOf(8,16,10)[i]
                line(3,y,x-2,y);line(x+2,y,21,y);c.drawCircle(x.toFloat(),y.toFloat(),2.2f,p)
            }
            "inspect62"->{c.drawCircle(10f,10f,7f,p);line(15,15,21,21);line(10,7,10,13);line(7,10,13,10)}
            "reports"->{line(3,3,3,21);line(3,21,22,21);line(8,12,8,17);line(13,6,13,17);line(18,9,18,17)}
            "test"->{for(i in 0..4){val h=listOf(2,6,9,5,3)[i];line(4+4*i,12-h,4+4*i,12+h)}}
            "topics"->{for(i in 0..2){line(3,i*7+5,5,i*7+5);line(9,i*7+5,21,i*7+5)}}
            "minutes"->{c.drawRoundRect(4f,10f,20f,21f,3f,3f,p);c.drawArc(7f,2f,17f,14f,180f,180f,false,p);line(7,8,7,10);line(17,8,17,10);line(12,14,12,17)}
            "xlsx"->{c.drawRoundRect(3f,4f,21f,20f,2f,2f,p);line(4,9,20,9);line(4,15,20,15);line(10,5,10,19)}
            "pdf"->{line(5,2,14,2);line(14,2,19,7);line(14,2,14,7);line(14,7,19,7);line(19,7,19,22);line(5,22,19,22);line(5,22,5,2);line(9,12,15,12);line(9,16,13,16)}
            "syncNow"->{c.drawArc(4f,4f,20f,20f,192f,145f,false,p);c.drawArc(4f,4f,20f,20f,12f,145f,false,p)
                line(20,4,20,9);line(20,9,15,9);line(4,20,4,15);line(4,15,9,15)}
            "personal","reminders"->{c.drawCircle(12f,12f,9f,p);line(12,6,12,12);line(12,12,16,14)}
            else->{c.drawRoundRect(3f,5f,21f,21f,3f,3f,p);line(3,10,21,10);line(8,3,8,7);line(16,3,16,7);line(9,15,11,17);line(11,17,16,13)}
        }
        c.restore()
    }
}
internal fun TextView.mark82(kind:String,ink:Int,size:Int=18){
    val d=resources.displayMetrics.density
    val edge=(size*d).toInt()
    val mark=Mark82(kind,ink).apply{setBounds(0,0,edge,edge)}
    compoundDrawablePadding=(5*d).toInt()
    setCompoundDrawablesRelative(mark,null,null,null)
}
