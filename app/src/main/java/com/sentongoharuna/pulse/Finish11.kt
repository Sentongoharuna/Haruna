package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils

/** Only DU chrome is painted. Preserve photos, viewfinders, swatches and custom controls. */
internal object Finish11 {
    fun surface(c:Context,selected:Boolean=false,radius:Int=20):GradientDrawable{
        val ink=Glass93.ink(c,dark=false)
        return GradientDrawable().also{Glass93.tint(c,it,radius,strong=selected,swatch=ink,light=Finish09.white(c))}
    }
    fun action(v:TextView,active:Boolean=false){
        if(!Finish09.white(v.context))return
        val c=v.context
        val ink=Glass93.ink(c,dark=false)
        v.setTextColor(if(active)ink.accent else ink.text)
        v.background=StateListDrawable().apply{
            for(id in intArrayOf(android.R.attr.state_pressed,android.R.attr.state_focused,android.R.attr.state_selected)){
                addState(intArrayOf(id),surface(c,true).apply{setStroke(c.dp76(2),ink.accent)})
            }
            addState(intArrayOf(),surface(c,active))
        }
    }
    fun category(title:String):String{
        val s=title.lowercase()
        return when{
            listOf("audio","sound","voice","microphone").any{s.contains(it)}->"Sound"
            listOf("message","chat","inbox").any{s.contains(it)}->"Messages"
            listOf("phone","dial","call","contact","meeting").any{s.contains(it)}->"Phone"
            listOf("transfer","delivery","export","download").any{s.contains(it)}->"Delivery queue"
            listOf("grade","colour","color","white balance").any{s.contains(it)}->"Colour studio"
            listOf("edit","timeline","frame").any{s.contains(it)}->"Timeline"
            listOf("broadcast","network","stream").any{s.contains(it)}->"Live broadcast"
            listOf("gallery","photo","image","scan","document").any{s.contains(it)}->"Gallery"
            listOf("setting","setup","option","style","appearance","workflow").any{s.contains(it)}->"Settings"
            else->"Camera"
        }
    }
    fun heading(v:TextView){
        val c=v.context
        if(!Glass93.on(c)||!Island89.on(c)||v.hasOnClickListeners()||v.isLongClickable||v.text.isNullOrBlank())return
        var host=c
        for(i in 0..10){
            if(host is Activity)break
            host=(host as? ContextWrapper)?.baseContext?:return
        }
        val a=host as? Activity?:return
        val name=v.text.toString().lineSequence().first().take(80)
        Finish09.header(v,a,name)
        v.maxLines=3
        v.ellipsize=android.text.TextUtils.TruncateAt.END
        v.setTextColor(Glass93.ink(c,dark=false).text)
        WorkflowTouch.bind(v,WorkflowTouch.Group.SETTINGS)
    }
    fun menuText(v:TextView){
        if(!Glass93.on(v.context))return
        Finish09.type(v)
        if(Finish09.white(v.context)){
            v.background=surface(v.context)
            v.setTextColor(Glass93.ink(v.context,dark=false).text)
        }
    }
    // Reconstruct only rectangular DU panel geometry in a low-resolution optical layer.
    // Never draw a view, read text or sample the camera, thumbnails or another window.
    fun backdrop(a:Activity,host:View):Bitmap{
        val ink=Glass93.ink(a,dark=false)
        val bitmap=Bitmap.createBitmap(192,128,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap)
        val root=a.findViewById<View>(android.R.id.content)
        val origin=IntArray(2)
        host.getLocationOnScreen(origin)
        val pos=IntArray(2)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(ink.page)
        if(host.width<=0||host.height<=0)return bitmap
        canvas.scale(192f/host.width,128f/host.height)
        var remaining=240
        fun panel(v:View,depth:Int){
            if(remaining--<=0||depth>10||v.visibility!=View.VISIBLE||v is SurfaceView||v is TextureView||v is ImageView)return
            if(v.background is GradientDrawable || v.background is StateListDrawable){
                v.getLocationOnScreen(pos)
                val x=(pos[0]-origin[0]).toFloat()
                val y=(pos[1]-origin[1]).toFloat()
                val r=a.dp76(14).toFloat()
                paint.style=Paint.Style.FILL
                paint.color=ColorUtils.blendARGB(ink.panel,ink.accent,if(v.isSelected).4f else .1f)
                canvas.drawRoundRect(x,y,x+v.width,y+v.height,r,r,paint)
                paint.style=Paint.Style.STROKE
                paint.strokeWidth=a.dp76(2).toFloat()
                paint.color=ink.edge
                canvas.drawRoundRect(x,y,x+v.width,y+v.height,r,r,paint)
            }
            if(v is ViewGroup)for(i in 0 until v.childCount){if(remaining<=0)break;panel(v.getChildAt(i),depth+1)}
        }
        panel(root,0)
        return bitmap
    }
}
