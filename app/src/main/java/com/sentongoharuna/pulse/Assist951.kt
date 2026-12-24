package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.speech.tts.TextToSpeech
import android.view.*
import android.widget.*
import java.util.WeakHashMap
import kotlin.math.*

internal object Assist951 {
    private fun p(a:Activity)=Guidance95.prefs(a)
    val depth=listOf("Beginner","Intermediate","Professional")
    val outputs=listOf("Message","Online","Master")
    private val brightness=WeakHashMap<Activity,Float>()
    fun dimmed(a:Activity)=brightness.containsKey(a)
    fun adjust(a:Activity){
        val attr=a.window.attributes
        if(dimmed(a))attr.screenBrightness=brightness.remove(a)?:-1f
        else{
            brightness[a]=attr.screenBrightness
            val base=if(attr.screenBrightness>=0)attr.screenBrightness else
                android.provider.Settings.System.getInt(a.contentResolver,android.provider.Settings.System.SCREEN_BRIGHTNESS,140)/255f
            attr.screenBrightness=min(base,.28f)
        }
        a.window.attributes=attr
    }
    fun history(a:Activity,name:String,step:Int){
        val p=p(a)
        if(!p.getBoolean("remember",true))return
        val history=(listOf(name)+p.getString("recent","").orEmpty().lines()).filter{it.isNotBlank()}.distinct().take(30)
        p.edit().putString("recent",history.joinToString("\n")).putInt("step/$name",step).apply()
    }
    fun clear(a:Activity){
        val p=p(a);val e=p.edit().remove("tourCamera").remove("tourGlass").remove("tourStepGlass").remove("tourStepCinema")
        p.all.keys.filter{it=="recent"||it.startsWith("step/")||it.startsWith("finished/")}.forEach{e.remove(it)}
        e.apply()
        Coach87.forget951(a)
    }
    fun lessons(a:Activity,key:String){
        val p=p(a)
        val titles=p.getString("recent","").orEmpty().lines().filter{it.isNotBlank()}
        val saved=Coach87.saved951(a)
        val all=(saved+titles).distinct()
        val labels=all.map{(if(it in saved)"★  " else "")+it+"   ·   "+if(p.getBoolean("finished/$it",false))"Completed" else "Step "+(1+p.getInt("step/$it",0))}
        if(all.isEmpty())return a.notice20("Open or save a lesson first")
        AlertDialog.Builder(a).setTitle("Saved and recent lessons").setItems(labels.toTypedArray()){_,i->
            Coach87.open(a,key,false,all[i])
        }.setNegativeButton("Close",null).show()
    }
    fun voice(a:Activity){
        val lang=a.duSharedPreferences("coach87",0).getString("lang89","en-US").orEmpty().substringBefore("-")
        var engine:TextToSpeech?=null
        engine=TextToSpeech(a.applicationContext){code->a.window.decorView.post{
            val voices=if(code==TextToSpeech.SUCCESS)engine?.voices.orEmpty().filter{!it.isNetworkConnectionRequired&&it.locale.language==lang}.sortedBy{it.name}else emptyList()
            engine?.shutdown()
            if(Beacon95.blocked(a))return@post
            if(voices.isEmpty())return@post a.notice20("Install an offline $lang voice in Android speech settings")
            AlertDialog.Builder(a).setTitle("Offline voice • $lang").setItems((listOf("Device default")+voices.map{it.name}).toTypedArray()){_,i->
                p(a).edit().putString("voice/$lang",voices.getOrNull(i-1)?.name).apply()
            }.setNegativeButton("Cancel",null).show()
        }}
    }
    fun target(a:DevelopUgandaCameraActivity){
        if(Guidance95.busy(a))return a.notice20("Finish recording or calling before checking subject detail")
        val b=runCatching{a.studioPreview().bitmap}.getOrNull()?:return a.notice20("Wait for the live viewfinder")
        val still=Bitmap.createScaledBitmap(b,360,(360L*b.height/max(1,b.width)).toInt().coerceIn(1,720),true)
        if(still!==b)b.recycle()
        val column=a.row76(true)
        val note=a.type76("Tap to compare nearby edges and monitor this region during live frame analysis. Reset with Follow face in Check.",15).apply{maxLines=8;pad76(14)}
        val image=ImageView(a).apply{setImageBitmap(still);scaleType=ImageView.ScaleType.FIT_CENTER;adjustViewBounds=true}
        fun contrast(cx:Int,cy:Int):Double{
            if(still.width<3||still.height<3)return 0.0
            var score=0.0;var count=0
            for(y in max(1,cy-16)..min(still.height-2,cy+16) step 2)
                for(x in max(1,cx-16)..min(still.width-2,cx+16) step 2){
                    val c=Color.green(still.getPixel(x,y))
                    score+=abs(c-Color.green(still.getPixel(x+1,y)))+abs(c-Color.green(still.getPixel(x,y+1)))
                    count++
                }
            return score/max(1,count)
        }
        image.setOnTouchListener{v,e->
            if(e.actionMasked==MotionEvent.ACTION_UP){
                val s=min(v.width/360f,v.height/still.height.toFloat())
                val x=((e.x-(v.width-still.width*s)*.5f)/s).toInt()
                val y=((e.y-(v.height-still.height*s)*.5f)/s).toInt()
                if(x in 0 until still.width && y in 0 until still.height){
                    a.focus952(x.toFloat()/still.width to y.toFloat()/still.height)
                    val detail=contrast(x,y)
                    val other=maxOf(contrast(x-50,y),contrast(x+50,y),contrast(x,y+50),contrast(x,y-50))
                    note.text=when{
                        detail<other*.4 && other>7->"The selected area has less detail than nearby edges. Refocus on the subject and compare again."
                        detail<4->"Too little texture to judge focus. Choose eyelashes, lettering or a clear edge."
                        else->"Edges are visible. Check the original at full size to confirm focus."
                    }
                }
            }
            true
        }
        column.add76(note)
        column.add76(image,-1,min(390,a.resources.configuration.screenHeightDp/2))
        val d=AlertDialog.Builder(a).setTitle("Subject detail • still frame").setView(column).setPositiveButton("Done",null).create()
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        d.setOnDismissListener{image.setImageDrawable(null);still.recycle()}
        d.show()
    }
    fun export(a:Activity,dest:Int):String{
        val r=(a as? Cinema94)?.rig
        val file=(a as? Studio943)?.report
        if(a is Studio943&&!a.ready951())return a.source951()
        val short=if(file!=null)min(file.width,file.height)else r?.mode?.short?:1080
        return (if(file==null&&r==null)"For a typical 1080p SDR source • " else "")+
            Rules951.export(dest,short,r?.mode?.hdr==true,(file?.cadence?.fps?:r?.live?.fps?:30.0)>35)
    }
    fun report(a:Activity){
        val text=Session951.report(a)
        val view=a.type76(text,15).apply{maxLines=48;pad76(16)}
        AlertDialog.Builder(a).setTitle("Device summary • local").setView(ScrollView(a).apply{addView(view)})
            .setPositiveButton("Done",null).setNeutralButton("Copy summary"){_,_->
                val c=a.getSystemService(android.content.ClipboardManager::class.java)
                c?.setPrimaryClip(android.content.ClipData.newPlainText("DU device summary",text))
            }.show()
    }
}
