package com.sentongoharuna.pulse

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.*

internal fun widgetProof103(a:Activity,ui:(()->Unit)->Unit,shot:(String)->Unit){
    val parsed=WorldFeeds103.parse(WorldFeeds103.BBC,"""<rss><channel><item><title>Storm warning</title><link>https://example.org/</link></item></channel></rss>""")
    check(parsed.single().level==1)
    check(Session951.delivery(a).isNotEmpty())
    val phone=DeskWidget86.launch(a,"phone")
    check(phone.component?.className==DuPhone76::class.java.name && phone.getIntExtra("tab",-1)==2)
    val pm=a.packageManager
    check(pm.getActivityInfo(phone.component!!,0).taskAffinity==a.packageName+".phone")
    lateinit var holder:FrameLayout
    ui{holder=FrameLayout(a)}
    val density=a.resources.displayMetrics.density
    fun dp(v:Int)=(density*v).toInt()
    val width=minOf(dp(396),a.resources.displayMetrics.widthPixels-dp(24))
    fun card(remote:RemoteViews,h:Int,offset:Int):View{
        val child=remote.apply(a,holder)
        holder.addView(child,FrameLayout.LayoutParams(width,dp(h),Gravity.CENTER))
        child.translationY=dp(offset).toFloat()
        return child
    }
    ui{
        holder.setBackgroundColor(0xff203d47.toInt())
        holder.translationZ=dp(150).toFloat()
        a.addContentView(holder,FrameLayout.LayoutParams(-1,-1))
        val panel=card(DialWidget103.render(a,701,"+256000"),410,0)
        check(panel.findViewById<TextView>(R.id.d103number).text.toString()=="••••000")
        check(panel.findViewById<View>(R.id.d103call).hasOnClickListeners())
    }
    try{
        Thread.sleep(500)
        shot("Dial103")
        val demo=listOf(Bulletin103("Demo",listOf(
            News103("Kampala · Morning bulletin from the city desk",lat=0.32,lon=32.58),
            News103("Weather outlook · East Africa",level=1,lat=-2.0,lon=39.0)),System.currentTimeMillis(),false))
        ui{
            holder.removeAllViews()
            for(k in World103.labels.indices){
                val v=World103.render(a,702+k,k,demo,true).apply(a,holder)
                check(v.findViewById<View>(R.id.wm103refresh).hasOnClickListeners())
            }
            card(World103.render(a,710,12,demo,true),242,-124)
            card(World103.render(a,711,11,demo,true),222,124)
        }
        Thread.sleep(500)
        shot("World103")
    }finally{ui{(holder.parent as? android.view.ViewGroup)?.removeView(holder)}}
}
