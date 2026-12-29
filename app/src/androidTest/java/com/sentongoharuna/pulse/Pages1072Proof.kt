package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.widget.ListView
import android.widget.TextView
import java.io.File

/** Read back the RemoteViews actually posted to Android, including wrapper/size variants. */
internal fun provePages1072(test:Instrumentation,c:Context,host:AppWidgetHost,copies:Map<Int,Int>,dir:File){
    val manager=AppWidgetManager.getInstance(c)
    val shots=File(dir,"Pages").apply{mkdirs()}
    val csv=File(dir,"pages.csv").apply{writeText("number,widget,rows,scrolled,detail,back,home\n")}
    val prefs=Deck104.prefs(c)
    val w=c.dp76(366)
    val h=c.dp76(385)
    fun exact(x:Int)=View.MeasureSpec.makeMeasureSpec(x,View.MeasureSpec.EXACTLY)
    fun ui(body:()->Unit){
        var error:Throwable?=null
        test.runOnMainSync{try{body()}catch(t:Throwable){error=t}}
        error?.let{throw it}
    }
    fun checkCopy(number:Int,id:Int){
        val label=Ids126.names[number-1]
        var step="home"
        fun read(key:Int,block:(View)->Unit){
            val until=SystemClock.elapsedRealtime()+6000
            var found=false
            while(!found){
                ui{
                    val view=host.createView(c,id,manager.getAppWidgetInfo(id))
                    view.measure(exact(w),exact(h))
                    view.layout(0,0,w,h)
                    val badge=view.findViewById<TextView>(R.id.index1072)?.text?.toString().orEmpty()
                    val ready=when(step){
                        "pages","back" -> badge.endsWith("pages")
                        "detail" -> badge.startsWith("1 /")
                        else -> true
                    }
                    if(ready && view.findViewById<View>(key)!=null){
                        found=true
                        block(view)
                    }
                }
                check(found || SystemClock.elapsedRealtime()<until){"$number $label missing $step"}
                if(!found)SystemClock.sleep(100)
            }
        }
        fun click(v:View,key:Int){check(v.findViewById<View>(key).performClick()){"$label $step unbound"}}
        fun waitFor(condition:(String)->Boolean){
            val until=SystemClock.elapsedRealtime()+5000
            while(!condition(prefs.getString("inside$id","").orEmpty())){
                check(SystemClock.elapsedRealtime()<until){"$number $label $step did not navigate"}
                SystemClock.sleep(50)
            }
        }
        fun capture(v:View,name:String){
            val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            File(shots,name+".png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
            b.recycle()
        }
        read(R.id.pages1072){
            if(number==34 || number in 37..40)check(it.findViewById<View>(R.id.plate126)!=null){"$label lost its dashboard"}
            capture(it,number.toString().padStart(2,'0')+"-home")
            click(it,R.id.pages1072)
        }
        step="pages"
        waitFor{it==Pages1072.INDEX}
        var count=0
        var scrolled=false
        read(R.id.scroll125){view->
            val list=view.findViewById<ListView>(R.id.scroll125)
            count=list.count
            check(count>=2 && list.childCount>0){"$label empty list ($count)"}
            capture(view,number.toString().padStart(2,'0')+"-pages")
            val first=list.getChildAt(0)
            check(list.performItemClick(first,0,list.adapter.getItemId(0))){"$label row unbound"}
            if(list.canScrollVertically(1)){
                val y=first.top
                list.scrollListBy(c.dp76(100))
                scrolled=list.firstVisiblePosition>0 || list.getChildAt(0).top<y
                check(scrolled){"$label did not scroll"}
            }
        }
        step="detail"
        waitFor{it.isNotEmpty() && it!=Pages1072.INDEX}
        read(R.id.index1072){v->
            check(v.findViewById<TextView>(R.id.index1072).text.startsWith("1 /")){"$label detail"}
            capture(v,number.toString().padStart(2,'0')+"-detail")
            click(v,R.id.back108)
        }
        step="back"
        waitFor{it==Pages1072.INDEX}
        read(R.id.home1071){click(it,R.id.home1071)}
        step="return"
        waitFor{it.isEmpty()}
        read(R.id.pages1072){}
        csv.appendText("$number,$label,$count,$scrolled,ok,ok,ok\n")
    }
    val errors=mutableListOf<String>()
    for((number,id) in copies){
        try{checkCopy(number,id)}
        catch(e:Exception){
            errors.add("$number "+(e.message?:e.javaClass.simpleName).take(90))
            android.util.Log.e("DUWidget","Page check $number",e)
        }
    }
    check(errors.isEmpty()){errors.joinToString(" / ")}
}
