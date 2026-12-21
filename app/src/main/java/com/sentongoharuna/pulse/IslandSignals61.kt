package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/** Measured device channels for the finder and the optional floating Island. */
internal object IslandSignals61{
    data class Item(val title:String,val value:String,val ink:Int)
    fun read(s:SignalLights.Sample?,flags:IslandOptions):List<Item> = buildList{
        if(s==null)return@buildList
        if(flags.on("battery"))s.percent?.let{
            add(Item(if(s.charging==true)"CHARGE" else "POWER",s.power,when{it<=10->SignalPanel61.red;it<=20->SignalPanel61.gold;else->SignalPanel61.mint}))
        }
        if(flags.on("storage"))s.free?.let{
            add(Item("FREE",s.space,when{it<512000000L->SignalPanel61.red;it<2000000000L->SignalPanel61.gold;else->SignalPanel61.cyan}))
        }
        if(flags.on("heat"))s.heat?.let{
            add(Item("HEAT",s.thermal,when{it>=3->SignalPanel61.red;it==2->SignalPanel61.gold;else->SignalPanel61.mint}))
        }
    }
    fun summary(items:List<Item>):CharSequence{
        val result=SpannableStringBuilder()
        for(v in items){
            if(result.isNotEmpty())result.append("    ")
            val start=result.length
            result.append("● ").append(v.value)
            result.setSpan(ForegroundColorSpan(v.ink),start,result.length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return result
    }
    class Strip(c:Context):LinearLayout(c){
        private val fields=ArrayList<TextView>()
        private var before=listOf<Item>()
        init{
            tag="is61_channels"
            orientation=VERTICAL
            isBaselineAligned=false
            visibility=GONE
            background=c.getDrawable(R.drawable.fm61_focus)
            repeat(3){
                val lane=LinearLayout(c).apply{orientation=HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
                addView(lane,LayoutParams(-1,c.px15(35)))
                for(height in listOf(18,21)){
                    val word=TextView(c).apply{
                        includeFontPadding=false
                        gravity=Gravity.CENTER
                        maxLines=1
                        textSize=if(height==18)10f else 14f
                        typeface=if(height==18)Typeface.MONOSPACE else Typeface.create("sans-serif-medium",0)
                        if(android.os.Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(9,if(height==18)11 else 15,1,android.util.TypedValue.COMPLEX_UNIT_SP)
                        setTextColor(Field58.white)
                    }
                    lane.addView(word,LayoutParams(0,c.px15(25),1f));fields.add(word)
                }
            }
        }
        fun render(data:List<Item>){
            if(before==data)return
            before=data
            visibility=if(data.isEmpty())GONE else VISIBLE
            for(i in 0..2){
                val item=data.getOrNull(i)
                getChildAt(i).visibility=if(item==null)GONE else VISIBLE
                if(item!=null){
                    fields[i*2].text="● "+item.title
                    fields[i*2].setTextColor(item.ink)
                    fields[i*2+1].text=item.value
                }
            }
        }
    }
}
