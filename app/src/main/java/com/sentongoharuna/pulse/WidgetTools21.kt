package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.*
import android.view.*
import android.widget.*

/** All launcher controls are explicit activities. The lamps show a snapshot at widget refresh. */
internal object WidgetTools21 {
    private val options=listOf("Engine","Island","Photo","Video","Pro video","Expert photo","Studio","Health","Run sheet","Review","Slow motion","Hyperlapse")
    private val slots=listOf(R.id.widget21_first,R.id.widget21_second,R.id.widget21_third)
    private val displays=listOf("Automatic","Expanded","Compact")
    private val lampStyles=listOf("Glass","Pin lights","Signal bars")
    private val banks=listOf("Camera","Readiness","Budget","Next shot")
    private fun index(p:SharedPreferences,s:String,d:Int,n:Int)=p.getInt("widget21."+s,d).coerceIn(0,n-1)
    fun controls(a:Activity,body:LinearLayout,redraw:()->Unit){
        val p=WorkflowSetup.prefs(a)
        val tab=index(p,"bank",0,banks.size)
        fun button(label:String,id:String,f:()->Unit){
            body.addView(WorkflowSetup.button(a,label,"w21_"+id){f();WidgetDeck.refreshHome(a);redraw()})
        }
        fun cycle(id:String,title:String,items:List<String>,d:Int=0){
            val i=index(p,id,d,items.size)
            button(title+"    /    "+items[i]+"   ▾",id){
                p.edit().putInt("widget21."+id,(i+1)%items.size).apply()
            }
        }
        cycle("bank","Widget",banks)
        cycle("$tab.size","Shortcut row",displays)
        cycle("$tab.camera","Open camera",IslandDesk.names)
        for(i in 0..2)cycle("$tab.slot$i","Key "+(i+1),options,i)
        cycle("lamps","Signal style",lampStyles)
        cycle("count","Indicators",listOf("Six","Three","Off"))
        cycle("tone","Lamp finish",listOf("Sensor colours","Ice","Copper","Violet"))
        button("Restore this widget","reset"){
            val edit=p.edit()
            p.all.keys.filter{it.startsWith("widget21.$tab.")}.forEach{edit.remove(it)}
            edit.apply()
        }
        button("More widget styles and lights","advanced"){ModeFaces.setup(a,false){}}
        body.addView(WorkflowSetup.title(a,"Expand the home-screen widget to show all three keys. The six lights show battery, storage, heat, charging, recording and floating Island status at refresh. Grey means inactive or unavailable."))
    }
    fun decorate(c:Context,v:RemoteViews,kind:FieldWidgetKind,id:Int,deck:WidgetDeck,inside:Page108=Page108(c,id)){
        val p=WorkflowSetup.prefs(c)
        val tab=when(kind){FieldWidgetKind.CAMERA->0;FieldWidgetKind.READINESS->1;FieldWidgetKind.BUDGET->2;else->3}
        val home=id!=AppWidgetManager.INVALID_APPWIDGET_ID
        val h=if(home)runCatching{AppWidgetManager.getInstance(c).getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)}.getOrDefault(0) else 300
        val style=index(p,"$tab.size",0,3)
        val expanded=style==1 || style==0 && h>=(if(tab==0)218 else 190)
        v.setViewVisibility(R.id.widget21_keys,if(expanded)View.VISIBLE else View.GONE)
        if(!expanded)return
        val cam=Cam19.entries[index(p,"$tab.camera",0,5)]
        for((i,key)in slots.withIndex()){
            val pos=index(p,"$tab.slot$i",i,options.size)
            val open=when(pos){
                0->ModeManager.intent(c,cam,ShootMode.VIDEO).putExtra("duEngine20",0)
                1->IslandDesk.intent(c,cam,0)
                6->Intent(c,FieldStudioActivity::class.java).putExtra("p",cam.ordinal)
                7->Intent(c,DevelopUgandaCameraHealthActivity::class.java)
                8->Intent(c,ProductionRunSheetActivity::class.java).putExtra("camera",cam.name)
                9->IslandDesk.intent(c,cam,2).putExtra("review15",true)
                else->ModeManager.intent(c,cam,when(pos){
                    2->ShootMode.PHOTO;4->ShootMode.PRO_VIDEO;5->ShootMode.EXPERT_PHOTO
                    10->ShootMode.SLOW;11->ShootMode.LAPSE;else->ShootMode.VIDEO
                })
            }
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            open.action=c.packageName+".widget21.$tab.$id.$i"
            v.setInt(key,"setBackgroundResource",deck.key)
            v.setTextColor(key,if(deck.lightKeys)0xff0b1620.toInt() else Color.WHITE)
            v.setTextViewText(key,options[pos])
            v.setContentDescription(key,IslandDesk.name(cam)+" • "+options[pos])
            v.setOnClickPendingIntent(key,inside.add("quick$i",IslandDesk.name(cam),options[pos],deck.name,"Open tool ↗",
                PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)))
        }
    }
    fun lamps(c:Context,s:SignalLights.Sample,record:Boolean):List<Pair<String,Int>>{
        val p=WorkflowSetup.prefs(c)
        val count=index(p,"count",0,3)
        if(count==2)return emptyList()
        val muted=SignalLights.MUTED
        val six=(2..4).map{s.light(false,it)}+listOf(
            "Charging" to if(s.charging==true)SignalLights.MINT else muted,
            "Recording" to if(record)SignalLights.RED else muted,
            "Floating Island" to if(CameraIslandService.visible)SignalLights.ICE else muted)
        val tint=listOf(0,SignalLights.ICE,0xffffa163.toInt(),0xffcbb4ff.toInt())[index(p,"tone",0,4)]
        return six.take(if(count==0)6 else 3).map{(label,color)->
            label to if(tint==0 || color in listOf(muted,SignalLights.GOLD,SignalLights.RED))color else tint
        }
    }
    fun draw(c:Context,lights:List<Pair<String,Int>>,bright:Boolean,brightness:Int?=null):Bitmap{
        val p=WorkflowSetup.prefs(c)
        val style=index(p,"lamps",1,lampStyles.size)
        val b=Bitmap.createBitmap(36*lights.size.coerceAtLeast(1),50,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b);val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        for((i,pair) in lights.withIndex()){
            val x=18f+i*36f
            val colour=pair.second
            pen.shader=null;pen.color=0xff07101c.toInt()
            if(style==2){
                canvas.drawRoundRect(x-13f,5f,x+13f,46f,5f,5f,pen)
                pen.color=0xff536477.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=1.5f
                canvas.drawRoundRect(x-13f,5f,x+13f,46f,5f,5f,pen)
                pen.style=Paint.Style.FILL
                pen.color=colour;pen.alpha=brightness?.let{it*255/100}?:if(bright)255 else 120
                for(j in 0..4)canvas.drawRoundRect(x-8f,36f-j*6f,x+8f,40f-j*6f,1f,1f,pen)
            }else{
                pen.color=0xff74899b.toInt();canvas.drawCircle(x,26f,15f,pen)
                pen.color=0xff04101a.toInt();canvas.drawCircle(x,25f,14f,pen)
                pen.color=colour
                if(style==0 && InterfaceSkin.active(c).depth>0)pen.shader=RadialGradient(x-4f,20f,17f,
                    intArrayOf(Color.WHITE,colour,0xff102331.toInt()),floatArrayOf(0f,.41f,1f),Shader.TileMode.CLAMP)
                pen.alpha=brightness?.let{it*255/100}?:if(bright)255 else 150
                canvas.drawCircle(x,25f,if(style==0)9f else 5f,pen)
            }
        }
        return b
    }
}
