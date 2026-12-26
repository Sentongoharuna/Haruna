package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.view.*
import android.widget.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable

internal object DockPlan99 {
    fun order(raw:String)=raw.split(",").mapNotNull{it.toIntOrNull()}.takeIf{it.sorted()==(0..6).toList()}?:(0..6).toList()
    fun move(order:List<Int>,from:Int,to:Int):List<Int>{
        if(from !in order.indices||to !in order.indices)return order
        return order.toMutableList().apply{add(to,removeAt(from))}
    }
    val colours=intArrayOf(0xff55baff.toInt(),0xffffcb54.toInt(),0xffff6565.toInt(),0xffb28aff.toInt(),
        0xffff85ba.toInt(),0xff5ce1b2.toInt(),0xffffcc7a.toInt())
}

internal class Arrange99(val a:Activity,val dock:FoldDock63){
    private val prefs=IconDock973.prefs(a)
    var order=DockPlan99.order(prefs.getString("order99","").orEmpty())
    private val content get()=a.findViewById<FrameLayout>(android.R.id.content)
    private var home:FrameLayout?=null
    private var original:ViewGroup.LayoutParams?=null
    private var minimized=false
    private var recent=false
    private var edge=prefs.getInt("edge99",0)
    private var auto=prefs.getBoolean("auto99",false)
    private fun dp(i:Int)=a.px15(i)
    private val handle by lazy{TextView(a).apply{
        text="•••";gravity=Gravity.CENTER;textSize=18f;setTextColor(Color.WHITE)
        contentDescription="Restore camera dock";background=GradientDrawable().apply{cornerRadius=dp(24).toFloat();setColor(0xbf0a1421.toInt())}
        setOnClickListener{minimize(false)}
    }}
    fun attach(){
        if(home!=null||dock.parent==null)return
        home=dock.parent as? FrameLayout?:return
        original=dock.layoutParams
        if(edge!=0)place()
    }
    fun monitor(rec:Boolean){
        if(auto&&recent!=rec)dock.post{if(!a.isDestroyed&&dock.isAttachedToWindow)minimize(rec)}
        recent=rec
    }
    private fun minimize(on:Boolean){
        if(on==minimized)return
        minimized=on;dock.visibility=if(on)View.INVISIBLE else View.VISIBLE
        if(on)content.addView(handle,FrameLayout.LayoutParams(dp(54),dp(44),Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply{bottomMargin=dp(32)})
        else (handle.parent as? ViewGroup)?.removeView(handle)
    }
    private fun place(){
        val old=home?:return
        minimize(false)
        (dock.parent as? ViewGroup)?.removeView(dock)
        dock.vertical99=edge!=0
        dock.orientation=if(edge==0)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        for(i in 0..6)dock.getChildAt(i).layoutParams=if(edge==0)LinearLayout.LayoutParams(0,dp(48),1f)else LinearLayout.LayoutParams(-1,0,1f)
        if(edge==0)old.addView(dock,original)
        else{
            val cfg=a.resources.configuration
            val left=edge==1||edge==3&&cfg.screenWidthDp>cfg.screenHeightDp
            val lp=FrameLayout.LayoutParams(dp(55),dp((cfg.screenHeightDp-80).coerceIn(210,380)),
                Gravity.CENTER_VERTICAL or if(left)Gravity.START else Gravity.END)
            lp.setMargins(dp(9),0,dp(9),0)
            content.addView(dock,lp)
        }
        dock.requestLayout()
    }
    fun menu(){
        val items=listOf("Drag to reorder","Bottom","Left edge","Right edge","Adaptive side",
            if(auto)"Keep visible during recording" else "Minimise on record","Minimise now","Reset dock placement")
        AlertDialog.Builder(a).setTitle("Camera dock").setItems(items.toTypedArray()){_,i->
            when(i){
                0->editor()
                in 1..4->{edge=i-1;prefs.edit().putInt("edge99",edge).apply();place()}
                5->{auto=!auto;prefs.edit().putBoolean("auto99",auto).apply();if(!auto)minimize(false)}
                6->minimize(true)
                7->{edge=0;auto=false;order=DockPlan99.order("");prefs.edit().remove("edge99").remove("auto99").remove("order99").apply();place()}
            }
        }.show()
    }
    private fun editor(){
        var draft=order
        val box=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        fun render(){
            box.removeAllViews()
            draft.forEachIndexed{i,index->
                val row=LinearLayout(a)
                row.addView(TextView(a).apply{
                    text="  ☰    "+IconLook973.names[index];gravity=Gravity.CENTER_VERTICAL;textSize=16f
                    setOnLongClickListener{v->
                        if(android.os.Build.VERSION.SDK_INT>=24)v.startDragAndDrop(null,View.DragShadowBuilder(v),i,0)
                        else @Suppress("DEPRECATION") v.startDrag(null,View.DragShadowBuilder(v),i,0)
                    }
                },LinearLayout.LayoutParams(0,dp(53),1f))
                for(d in listOf(-1,1))row.addView(Button(a).apply{
                    text=if(d<0)"↑" else "↓";isEnabled=i+d in draft.indices
                    setOnClickListener{draft=DockPlan99.move(draft,i,i+d);render()}
                },dp(52),dp(53))
                row.setOnDragListener{v,e->
                    when(e.action){
                        DragEvent.ACTION_DRAG_ENTERED->v.setBackgroundColor(0x405be5ff)
                        DragEvent.ACTION_DRAG_EXITED,DragEvent.ACTION_DRAG_ENDED->v.setBackgroundColor(0)
                        DragEvent.ACTION_DROP->{val from=e.localState as? Int?:return@setOnDragListener false
                            draft=DockPlan99.move(draft,from,i);box.post{render()}}
                    }
                    e.localState is Int
                }
                box.addView(row)
            }
        }
        render()
        AlertDialog.Builder(a).setTitle("Hold and drag or tap arrows").setView(ScrollView(a).apply{addView(box)})
            .setPositiveButton("Apply"){_,_->order=draft;prefs.edit().putString("order99",draft.joinToString(",")).apply();dock.requestLayout()}
            .setNegativeButton("Cancel",null).show()
    }
}
