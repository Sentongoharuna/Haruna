package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.Typeface
import android.os.SystemClock
import android.text.*
import android.text.style.*
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

internal data class Frame108(val w:Int,val h:Int){
    val mini get()=w<102
    val strip get()=h<87
    val wide get()=w>=430
    val dashboard get()=w>=245 && h>=253
    fun small(density:Int)=w<235 || h<184 || density<2
    companion object{
        // A fixed-size host only needs one panel bitmap. Keep the full set
        // for launchers that can rotate or switch between several sizes.
        fun fixed(o:android.os.Bundle):Boolean{
            val w=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val h=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            if(w<=0 || h<=0 || w!=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
                || h!=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))return false
            @Suppress("DEPRECATION")
            return android.os.Build.VERSION.SDK_INT<31 ||
                o.getParcelableArrayList<android.util.SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().size<=1
        }
        fun read(c:Context,id:Int):Frame108{
            if(id<=0)return Frame108(0,0)
            val o=AppWidgetManager.getInstance(c).getAppWidgetOptions(id)
            val land=c.resources.configuration.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val bounds=Frame108(o.getInt(if(land)AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                o.getInt(if(land)AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
            if(android.os.Build.VERSION.SDK_INT<31)return bounds
            @Suppress("DEPRECATION")
            val measured=o.getParcelableArrayList<android.util.SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            return nearest(bounds,measured.orEmpty().map{Frame108(it.width.toInt(),it.height.toInt())})
        }
        // Foldable launchers may report unpaired min/max bounds. Never invent a cross-panel size.
        fun nearest(bounds:Frame108,choices:List<Frame108>):Frame108{
            val valid=choices.filter{it.known}
            if(!bounds.known)return valid.minByOrNull{it.w.toLong()*it.h}?:bounds
            return valid.minByOrNull{kotlin.math.abs(it.w-bounds.w)+kotlin.math.abs(it.h-bounds.h)}?:bounds
        }
    }
    val rail get()=w>=242 && h in 32..100
    val known get()=w>0 && h>0
}
internal data class Format108(val density:Int=2,val size:Int=1,val weight:Int=0,val spacing:Int=1,
                              val mono:Int=0,val heading:Int=0,val action:Int=0,val tint:Int=0){
    fun encode()=listOf(density,size,weight,spacing,mono,heading,action,tint).joinToString(",")
    fun styled(t:CharSequence,head:Boolean=false):CharSequence{
        val s=SpannableString(if(head && heading==1)t.toString().uppercase() else t)
        fun apply(span:Any,start:Int=0,end:Int=s.length){if(end>start)s.setSpan(span,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}
        if(weight==1 || head && heading==2)apply(StyleSpan(Typeface.BOLD))
        if(weight==2)apply(TypefaceSpan("sans-serif-light"))
        if(spacing!=1)apply(ScaleXSpan(if(spacing==0).93f else 1.065f))
        if(mono==1)Regex("[0-9]+").findAll(s).forEach{apply(TypefaceSpan("monospace"),it.range.first,it.range.last+1)}
        return s
    }
    fun put(r:RemoteViews,key:Int,t:CharSequence,sp:Int,head:Boolean=false){
        r.setTextViewText(key,styled(t,head))
        r.setTextViewTextSize(key,TypedValue.COMPLEX_UNIT_SP,(sp+size-1).coerceAtLeast(9).toFloat())
    }
    companion object{
        fun decode(data:String?):Format108{
            val v=data?.split(",")?.mapNotNull{it.toIntOrNull()}?:return Format108()
            val limits=listOf(4,3,2,2,1,2,5,6)
            if(data.count{it==','}!=7 || v.size!=8 || limits.indices.any{v[it] !in 0..limits[it]})return Format108()
            return Format108(v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7])
        }
        fun read(c:Context,id:Int)=decode(Deck104.prefs(c).getString("format108.$id",null))
        fun clear(c:Context,id:Int){Deck104.prefs(c).edit().remove("tools126.$id").apply();Deck104.prefs(c).edit().remove("inside$id").remove("turn$id").remove("format108.$id").apply()}
    }
}
internal object Instrument108{
    fun open(c:Context,id:Int,slot:Int,i:Intent):PendingIntent{
        val target=Intent(i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if(target.component!=null && target.action==null)target.action="du.size108.$id.$slot"
        return PendingIntent.getActivity(c,31*id+slot,target,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    fun draw(c:Context,id:Int,f:Frame108,p:Format108,mark:Mark107,skin:Skin104,title:String,value:String,detail:String,
             launch:PendingIntent,edit:PendingIntent,left:Pair<String,PendingIntent>,right:Pair<String,PendingIntent>,
             status:Int,until:Long=0,zone:String?=null):RemoteViews{
        val rail=f.rail && f.h<74
        val r=RemoteViews(c.packageName,if(rail)R.layout.strip109 else R.layout.instrument108)
        val style=Alien105.ambient(c,Rings104.read(c))
        val tone=if(p.tint>0)Deck104.colors[p.tint-1] else if(skin.tone==0)Orbit107.tone(mark) else Deck104.colors[skin.tone]
        val lamp=status
        if(Studio112.saved(c,id)==null)r.putImage112(R.id.face108,Deck104.plate(skin,style.border(lamp),false,style,tone))
        r.putImage112(R.id.logo108,Orbit107.emblem(mark,tone))
        fun show(k:Int,on:Boolean)=r.setViewVisibility(k,if(on)View.VISIBLE else View.GONE)
        fun tap(k:Int,a:PendingIntent)=r.setOnClickPendingIntent(k,a)
        val one=f.mini && f.h<86
        val single=f.h<58 && !rail
        val tools=(rail || f.h>=110 && f.w>=112) && p.density>0
        val second=!f.mini && p.density>=2 && (f.h>=118 || f.w>=200 && f.h>=74) || f.h>=192 && p.density==1
        val scale=when{f.mini->11;f.w<164->12;f.wide->18;f.dashboard->17;else->14}
        val remaining=until>System.currentTimeMillis() && !one
        val clock=zone!=null && !one
        val combined=single && !one && !remaining && !clock
        show(R.id.head108,!single || !remaining && !clock)
        show(R.id.name108,!one && !rail)
        show(R.id.more108,!rail && f.w>=195 && f.h>=58)
        show(R.id.actions108,tools)
        show(R.id.detail108,second && detail.isNotBlank())
        show(R.id.time108,remaining)
        show(R.id.clock108,clock)
        if(!rail){
            show(R.id.both112,clock)
            val dual=clock && f.w>=209
            show(R.id.local112,dual)
            if(dual){
                Clock112.setup(c,id,r,R.id.local112,true)
                r.setTextViewTextSize(R.id.local112,TypedValue.COMPLEX_UNIT_SP,if(f.w>=304 && f.h>=90)22f else 15f)
                tap(R.id.local112,Page108.key(c,id,"clock112"))
                tap(R.id.clock108,Page108.key(c,id,"stamp112"))
                r.setContentDescription(R.id.local112,"Local time · change 12 or 24 hour display")
                r.setContentDescription(R.id.clock108,"Second zone · mark local time to milliseconds")
            }
        }
        show(R.id.main108,!one && !single && !remaining && !clock)
        show(R.id.logo108,!one)
        val inset=if(one)0 else c.dp76(if(rail)2 else 6)
        r.setViewPadding(R.id.body108,inset,inset,inset,inset)
        if(one){
            
            r.setViewVisibility(R.id.logo108,View.GONE)
            r.putImage112(R.id.solo108,Orbit107.emblem(mark,tone))
        }
        show(R.id.solo108,one)
        p.put(r,R.id.name108,if(combined || clock && f.w>=209)value else title,if(combined)scale else scale-2,true)
        r.setTextColor(R.id.name108,tone)
        p.put(r,R.id.main108,value,if(rail)13 else scale)
        r.setInt(R.id.main108,"setMaxLines",when{rail && f.h>=54->2;f.h<110->1;f.h>=300->4;else->2})
        p.put(r,R.id.detail108,detail,scale-2)
        r.setInt(R.id.detail108,"setMaxLines",if(f.h>=285)5 else if(f.h<120)1 else 2)
        r.setChronometerCountDown(R.id.time108,true)
        r.setChronometer(R.id.time108,SystemClock.elapsedRealtime()+(until-System.currentTimeMillis()).coerceAtLeast(0),null,remaining)
        if(zone!=null){r.setString(R.id.clock108,"setTimeZone",zone);Clock112.setup(c,id,r,R.id.clock108,true)}
        for(key in listOf(R.id.clock108,R.id.time108))r.setTextViewTextSize(key,TypedValue.COMPLEX_UNIT_SP,if(clock && f.w>=304 && f.h>=90)22f else (scale+p.size+1).toFloat())
        r.setTextViewText(R.id.more108,"⋯")
        r.setTextColor(R.id.more108,tone)
        r.setContentDescription(R.id.more108,"Edit $title")
        tap(R.id.more108,edit)
        if(rail){
            tap(R.id.logo108,edit)
            r.setContentDescription(R.id.logo108,"Configure $title")
        }
        val primary=when(p.action){
            1->left.second;2->right.second;3->edit
            4->Page108.key(c,id,"torch")
            5->Instrument108.open(c,id,451,DeskWidget86.launch(c,"keypad").putExtra("first108",true))
            else->launch
        }
        if(p.action>=4){
            val alt=if(p.action==4)Mark107.CAMERA else Mark107.CONTACT
            r.putImage112(if(one)R.id.solo108 else R.id.logo108,Orbit107.emblem(alt,tone))
            r.setTextViewText(R.id.name108,if(p.action==4)"Torch" else "Favourite")
        }
        tap(R.id.body108,primary)
        val label=when(p.action){1->left.first;2->right.first;3->"Edit";4->"Flashlight";5->"Review first favourite";else->"Open"}
        r.setContentDescription(R.id.body108,"$title. $value. $detail. $label")
        listOf(left,right).forEachIndexed{i,a->
            val key=if(i==0)R.id.left108 else R.id.right108
            p.put(r,key,a.first,when{f.w<170->10;rail->11;else->13})
            r.setTextColor(key,if(i==0)ice76 else tone)
            tap(key,a.second)
        }
        show(R.id.lamp_static,false);show(R.id.alienLamp105,false)
        Alien105.animate(c,r,id,style,lamp,skin.blink,compact=true,lamps=skin.signals)
        return r
    }
}

internal fun Activity.layout108(){
    val all=(Deck104.installed(this)+World103.installed(this)+Tiles106.installed(this)).map{it.first}.distinct()
    if(all.isEmpty()){android.widget.Toast.makeText(this,"Add a widget to your home screen first",0).show();return}
    val m=AppWidgetManager.getInstance(this)
    pick76("Layout by installed copy",all.map{val f=Frame108.read(this,it)
        m.getAppWidgetInfo(it)?.loadLabel(packageManager).orEmpty()+"  #$it  ·  "+f.w+" × "+f.h+" dp"}){ix->
        val id=all[ix]
        val owner=m.getAppWidgetInfo(id)?.provider?:return@pick76
        var p=Format108.read(this,id)
        val group=listOf("Minimal","Compact","Balanced","Detailed","Maximum")
        fun menu(){
            val choices=listOf(group,listOf("Small","Regular","Large","Larger"),listOf("Regular","Bold","Light"),
                listOf("Condensed","Natural","Expanded"),listOf("Standard","Monospaced"),listOf("Original","Uppercase","Strong"),
                listOf("Default","Left shortcut","Right shortcut","Settings","Flashlight","Review favourite 1"),listOf("Inherit","Mint","Sky","Gold","Violet","Rose","Ice"))
            val labels=listOf("Density","Text size","Weight","Spacing","Digits","Heading","Compact tap","Accent")
            val values=p.encode().split(",").map{it.toInt()}
            pick76("Widget #$id · Layout",labels.mapIndexed{i,t->"$t   ·   "+choices[i][values[i]]}+listOf("Reset","Apply")){n->
                when(n){
                    8->{p=Format108();menu()}
                    9->{
                        if(m.getAppWidgetInfo(id)?.provider==owner){
                            Deck104.prefs(this).edit().putString("format108.$id",p.encode()).apply()
                            sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(owner)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
                        }
                    }
                    else->pick76(labels[n],choices[n]){x->
                        val v=values.toMutableList();v[n]=x;p=Format108.decode(v.joinToString(","));menu()
                    }
                }
            }
        }
        menu()
    }
}
