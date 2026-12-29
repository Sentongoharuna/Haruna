package com.sentongoharuna.pulse

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ViewFlipper

/** Inspect the displayed page only. Ignore decorative backgrounds, nested targets and invisible phases. */
internal fun inspect105(root:ViewGroup,provider:String,width:Int):String{
    val content=Rect()
    val boxes=mutableListOf<Rect>()
    val notes=linkedSetOf<String>()
    var targets=0
    fun visit(v:View){
        if(v.visibility!=View.VISIBLE || v.alpha<=0)return
        val r=Rect(0,0,v.width,v.height)
        if(v!==root)root.offsetDescendantRectToMyCoords(v,r)
        val key=if(v.id<1)"control" else runCatching{v.resources.getResourceEntryName(v.id)}.getOrDefault("control")
        if(v.hasOnClickListeners()){
            targets++
            if(r.isEmpty || !Rect.intersects(r,Rect(0,0,root.width,root.height)))notes.add("hidden:$key")
        }
        if((v.id==R.id.fruitBoard124 || v.id==R.id.planet125 || v.id==R.id.plate126) && v is android.widget.ImageView){
            check(v.drawable!=null && !r.isEmpty)
            content.union(r)
        }
        if(v is TextView && v.text.isNotBlank()){
            content.union(r)
            if(r.isEmpty || r.top<0 || r.left<0 || r.bottom>root.height || r.right>root.width)notes.add("clip:$key")
            if(boxes.any{Rect.intersects(it,r)})notes.add("overlap:$key")
            boxes.add(r)
            v.layout?.let{layout->
                if((0 until layout.lineCount).any{layout.getEllipsisCount(it)>0})notes.add("ellipsis:$key")
                if(v.height-v.compoundPaddingTop-v.compoundPaddingBottom+2<layout.height)notes.add("height:$key")
            }
        }
        if(v is ViewFlipper)v.currentView?.let{visit(it)}
        else if(v is ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))
    }
    visit(root)
    if(content.height()<root.height*.45)notes.add("sparse")
    if(targets==0)notes.add("no-actions")
    check(root.childCount>0 && (targets>0 || !content.isEmpty)){"Empty widget $provider"}
    return "$provider,$width,$targets,"+notes.joinToString(" ")
}
