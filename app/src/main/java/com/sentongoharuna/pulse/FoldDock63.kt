package com.sentongoharuna.pulse

import android.app.Activity
import android.widget.LinearLayout

/** The same six native buttons keep their original accessibility order and actions.
 * Use the width the window actually gives us, including after multi-window resize. */
internal class FoldDock63(private val a:Activity,private val cam:Cam19):LinearLayout(a) {
    val icons=IconDock973(a,this)
    override fun onAttachedToWindow(){super.onAttachedToWindow();icons.attach()}
    override fun dispatchDraw(canvas:android.graphics.Canvas){super.dispatchDraw(canvas);icons.drawTravel(canvas)}
    companion object {
        val choices=listOf("Full bottom row","Left half","Right half","Split 3 + 3","Five left · Workflow right","Workflow left · five right")
    }
    private val slots=IntArray(12)
    var arrangement=0
        private set
    private fun dp(n:Int)=a.px15(n)
    private fun read()=Field58.index(a,cam,"pro59Fold",choices.size)
    fun refresh63(){if(arrangement!=read() && width>=dp(600))requestLayout()}
    override fun onWindowFocusChanged(hasWindowFocus:Boolean){
        super.onWindowFocusChanged(hasWindowFocus)
        if(hasWindowFocus)requestLayout()
    }
    override fun onMeasure(w:Int,h:Int){
        super.onMeasure(w,h)
        val left=paddingLeft
        val right=measuredWidth-paddingRight
        val half=(right-left-dp(8))/2
        arrangement=if(childCount==6 && measuredWidth>=dp(600) && half>=dp(48)*6)read() else 0
        if(arrangement==0)return
        fun pack(first:Int,count:Int,start:Int,span:Int){
            for(i in 0 until count){
                val index=first+i
                val x=start+span*i/count
                val end=start+span*(i+1)/count
                slots[index*2]=x;slots[index*2+1]=end
                getChildAt(index).measure(MeasureSpec.makeMeasureSpec(end-x,MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(dp(48),MeasureSpec.EXACTLY))
            }
        }
        val three=minOf(half,dp(212))
        val single=dp(64)
        when(arrangement){
            1->pack(0,6,left,half)
            2->pack(0,6,right-half,half)
            3->{pack(0,3,left,three);pack(3,3,right-three,three)}
            4->{pack(0,5,left,half);pack(5,1,right-single,single)}
            5->{pack(0,5,right-half,half);pack(5,1,left,single)}
        }
    }
    override fun onLayout(changed:Boolean,l:Int,t:Int,r:Int,b:Int){
        if(arrangement==0 || childCount!=6){super.onLayout(changed,l,t,r,b);return}
        for(i in 0..5)getChildAt(i).layout(slots[i*2],paddingTop,slots[i*2+1],paddingTop+dp(48))
    }
}
