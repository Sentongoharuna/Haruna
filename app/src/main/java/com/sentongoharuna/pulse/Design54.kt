package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

private val fanActions=listOf("Lens","ISO","Shutter","EV","Focus")
internal fun Finder54.fan(){
    show("Fan")
    tray.removeAllViews();tray.background=null
    val w=min(width-2*inset,dp(340));val h=min(dp(205),lower-upper-level)
    place(tray,if(leftHand)inset else width-w-inset,lower-h,w,h,this)
    val pad=FrameLayout(a)
    tray.addView(pad,-1,-1)
    for((i,k) in fanActions.withIndex()){
        val angle=Math.PI*(i+1)/6
        val x=(w-dp(70))*(.5f+.5f*cos(angle).toFloat()*(if(leftHand)1 else -1))
        val y=(h-dp(75))*(1-sin(angle).toFloat())
        val v=paintKey(k,"fan"+i,12){route(k)}
        v.background=a.plate15(0xee112331.toInt(),accent,24)
        place(v,x.toInt(),y.toInt(),dp(58),dp(50),pad)
    }
    val b=paintKey("Close","close"){dismiss()};b.background=a.plate15(0xea112331.toInt(),mist,20)
    place(b,w/2-dp(42),h-dp(68),dp(70),dp(48),pad)
}
internal fun Finder54.fanGesture(v:View){
    var down=0f;var index=-1
    v.setOnTouchListener{btn,ev->
        when(ev.actionMasked){
            MotionEvent.ACTION_DOWN->{index=-1;down=ev.rawY}
            MotionEvent.ACTION_MOVE->if(down-ev.rawY>dp(14)){
                if(panel!="Fan")fan()
                val xy=IntArray(2)
                var d=Double.MAX_VALUE;var best=-1
                for(i in fanActions.indices){
                    val b=find<View>("f54_fan"+i)?:continue
                    b.getLocationOnScreen(xy)
                    val dist=hypot((ev.rawX-xy[0]-b.width/2).toDouble(),(ev.rawY-xy[1]-b.height/2).toDouble())
                    if(dist<d){d=dist;best=i}
                }
                if(index!=best){
                    feedback("Step");index=best
                    for(i in fanActions.indices)find<TextView>("f54_fan"+i)?.setTextColor(if(i==index)accent else Color.WHITE)
                }
            }
            MotionEvent.ACTION_UP->if(index>=0)route(fanActions[index])else btn.performClick()
            MotionEvent.ACTION_CANCEL->if(panel=="Fan")dismiss()
        }
        true
    }
}
internal fun Finder54.customise(id:String){
    when(id){
        "Skins"->{
            info("Preview on this camera. Apply keeps your camera settings and media.")
            for(style in Instrument30.entries){
                key(row(),style.title+"     /     "+style.detail,"preview"+style.name,skin==style){
                    trial=style;layoutKeys();show("Preview")
                }
            }
            key(row(),"Original skin editor"){launch{island.openSkins30()}}
            key(row(),"Design this camera"){show("Designer")}
        }
        "Feedback"->{
            val modes=listOf("Off","Light","Standard","Strong")
            val r=row()
            modes.forEachIndexed{i,s->key(r,s,"level"+i,num("haptics",2)==i){put("haptics",i);feedback("Select",!shooting);show(panel)}}
            info("Android controls the available vibration effects. Preview while idle.")
            option("Vibrate while recording","buzzRec")
            option("Touch animation","motion",true)
            for(k in listOf("Select","Step","Saved","Lock","Start","Stop","Loss","Recovered","Storage","Export","Error")){
                val on=flag("buzz."+k,true)
                val line=row()
                key(line,k+"    "+if(on)"ON" else "OFF","buzz"+k,on,2f){put("buzz."+k,!on);show(panel)}
                key(line,"Preview","test"+k){if(!shooting){feedback(k,true);tip(k)}else tip("Finish the take to preview")}
            }
        }
        "Colours"->{
            for((k,def)in listOf("Record" to 0xffed454d.toInt(),"Focus" to accent,"Sound" to Color.WHITE,"Tracking" to mint,"Exposure" to Color.WHITE)){
                info(k,tint(k,def))
                val r=row()
                for(col in listOf(def,Color.WHITE,mint,0xffffcb65.toInt(),0xff86ccff.toInt(),0xffed5565.toInt()).distinct()){
                    key(r,"●",k+col,tint(k,def)==col){put("ink."+k,col);layoutKeys();show(panel)}.apply{
                        setTextColor(col);textSize=23f;contentDescription=k+" "+String.format(Locale.US,"#%06X",col and 0xffffff)
                    }
                }
            }
        }
        else->{
            info(skin.title+"    /    "+IslandDesk.name(p),accent,16)
            val r=row()
            key(r,"Skins"){show("Skins")};key(r,"Colours"){show("Colours")};key(r,"Feedback"){show("Feedback")}
            val sizes=row()
            for((name,size) in listOf("Compact" to 48,"Standard" to 52,"Spacious" to 62))key(sizes,name,on=num("density",52)==size){put("density",size);layoutKeys();show(panel)}
            fun resize(k:String,title:String,lower:Int,upper:Int,start:Int){
                scale(title,upper-lower,num(k,start)-lower,{(lower+it).toString()}){put(k,lower+it);layoutKeys();position()}
            }
            resize("density","Custom row height · dp",48,72,52)
            resize("idle","Idle close · seconds",3,60,8)
            resize("recordSize","Shutter width · dp",48,78,64)
            resize("offset","Shutter position · dp",-20,20,0)
            resize("size","Text adjustment · sp",0,5,0)
            resize("panelWidth","Panel width · dp",288,480,if(wide)368 else 434)
            resize("panelHeight","Panel height · percent",24,74,if(wide)65 else 47)
            option("Avoid the guest or focus point","protect",true)
            val fonts=listOf("Regular","Medium","Mono","Condensed","Light")
            for(chunk in fonts.indices.chunked(3)){
                val type=row()
                for(i in chunk)key(type,fonts[i],on=num("font",0)==i){put("font",i);layoutKeys();show(panel)}
            }
            option("Left hand","left");option("Adaptive transparency","adaptive",true);option("Focus tools on tap","focusTips",true)
            info("Adjustment strip    /    tap to show, hide or move")
            val slots=str("slots","Lens|ISO|Shutter|White|EV").split("|").toMutableList()
            for((i,k) in slots.withIndex()){
                val line=row()
                val on=flag("show."+k,k!="EV")
                key(line,k+"    "+if(on)"ON" else "OFF","slot"+k,on,2f){put("show."+k,!on);layoutKeys();show(panel)}
                fun swap(j:Int){if(j in slots.indices){java.util.Collections.swap(slots,i,j);put("slots",slots.joinToString("|"));layoutKeys();show(panel)}}
                key(line,"←","left"+k){swap(i-1)};key(line,"→","right"+k){swap(i+1)}
            }
            key(row(),"Reset "+skin.title+" on "+IslandDesk.name(p)){
                prefs.edit().apply{prefs.all.keys.filter{it.startsWith(scope)}.forEach{remove(it)}}.apply()
                layoutKeys();show("Designer");feedback("Saved")
            }
        }
    }
}

