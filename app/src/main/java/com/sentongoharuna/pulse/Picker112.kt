package com.sentongoharuna.pulse

import android.appwidget.*
import android.content.*
import android.os.*
import android.widget.RemoteViews

/** Android stores a preview per provider. Existing placed widgets keep their own style. */
internal object Picker112 {
    private val queue=java.util.concurrent.Executors.newSingleThreadExecutor{r->
        Thread(r,"DU picker").apply{priority=Thread.MIN_PRIORITY}
    }
    private val ui=Handler(Looper.getMainLooper())
    private const val revision="107-3"
    private var scheduled=false
    fun schedule(c:Context,selected:ComponentName?=null){
        if(Build.VERSION.SDK_INT<35)return
        val app=c.applicationContext
        if(selected==null){
            if(scheduled)return
            scheduled=true
        }
        ui.postDelayed({
            queue.execute{
                runCatching{
                    val mgr=AppWidgetManager.getInstance(app)
                    val p=Studio112.prefs(app)
                    val providers=if(selected!=null)listOf(selected) else mgr.installedProviders
                        .map{it.provider}.filter{it.packageName==app.packageName}
                    for(owner in providers){
                        if(Load104.busy())break
                        val key="picker"+owner.className
                        val style=Studio112.default(app,owner.className)?.copy(photo="")
                        val tag=revision+style?.encode(false)
                        if(p.getString(key,null)==tag)continue
                        runCatching{
                            val preview=sample(app,owner,style)
                            if(mgr.setWidgetPreview(owner,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,Pages1072.preview(app,preview.view)))
                                p.edit().putString(key,tag).apply()
                        }
                    }
                }
                if(selected==null)ui.post{scheduled=false}
            }
        },if(selected!=null)50L else 3500L)
    }
    fun pin(c:Context,owner:ComponentName):Bundle?=runCatching{
        val v=sample(c,owner,Studio112.default(c,owner.className)?.copy(photo="")).view
        Bundle().apply{putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,Pages1072.preview(c,v))}
    }.getOrNull()
    data class Example(val view:RemoteViews,val height:Int)
    fun sample(c:Context,owner:ComponentName,theme:Theme112?=null):Example{
        val name=owner.shortClassName.substringAfterLast('.')
        if(name=="FruitRush124")return Example(FruitRush124.preview(c),472)
        if(name=="WorldDesk125")return Example(Monitor125(c,-125).view(),331)
        val headlines=listOf("Weather alert for the coast","Public bulletins","Local community updates",
            "World news briefing","Air travel and maritime updates","Regional weather forecast",
            "International media round-up","World news and public alerts","Satellite tracking updates",
            "Source availability","Community reports","Local headlines","Daily briefing")
        val k=Deck104.providers.indexOfFirst{it.simpleName==name}
        val panel=World103.panels.indexOfFirst{it.simpleName==name}
        val field=FieldWidgetKind.entries.firstOrNull{it.provider.simpleName==name}
        val id=-500
        val tile=Tiles106.providers.indexOfFirst{it.simpleName==name}
        val h=intArrayOf(216,204,216).getOrNull(tile)?:0
        val personal=Personal111.types.indexOfFirst{it.simpleName==name}
        val view:RemoteViews=when{
            personal>=0->Personal111.render(c,id,personal,true)
            tile>=0 -> {
                Tiles106.render(c,id,tile,TilePrefs106(),TileSize106(366,h),true)
            }
            k==8 -> DialWidget103.render(c,id,"",skin=Skin104())
            k>=0 -> Deck104.render(c,id,k,Skin104(city=if(k==6)1 else 0),sample=true)
            panel>=0 -> {
                val rows=listOf(News103(headlines[panel],level=if(panel==0)2 else 1,lat=0.32,lon=32.58),
                    News103("More updates from the region",level=1,lat=-1.28,lon=36.82))
                val data=listOf(Bulletin103("Sample",rows,System.currentTimeMillis(),false),
                    Bulletin103("Second source",emptyList(),System.currentTimeMillis(),false),
                    Bulletin103("Weather demo",listOf(News103("Rainfall outlook · Sample")),System.currentTimeMillis(),false),
                    Bulletin103("Local demo",listOf(News103("Regional briefing · Sample")),System.currentTimeMillis(),false))
                World103.render(c,id,panel,if(panel==4)Tracks115.sample(System.currentTimeMillis()) else data,true)
            }
            field==FieldWidgetKind.PHOTO -> PhotoWidget.views(c,id,false,3)
            field!=null->FieldWidgets.views(c,field,id)
            name=="ModeWidget"->ModeFaces.views(c,id,false,2)
            name=="DeskWidget86"->DeskWidget86.render(c,2,id=id)
            name=="MonitorWidget58"->{
                val cam=Panel58.camera(c,id)
                Panel58.views(c,id,cam,Panel58.page(c,id),1,Field58.read(c,cam))
            }
            else->error(name)
        }
        val height=when{
            view.layoutId in Grids107.layouts->366*Grids107.height[Grids107.layouts.indexOf(view.layoutId)]/500
            tile>=0->h
            k==8->416
            k==2->274
            k==5->332
            k>=0 || panel>=0->252
            field!=null && field!=FieldWidgetKind.PHOTO->192
            else->248
        }
        return Example(if(theme==null)view else Studio112.decorate(c,view,theme,366,height),height)
    }
}
