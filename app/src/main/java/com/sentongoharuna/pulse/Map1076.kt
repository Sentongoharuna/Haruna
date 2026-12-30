package com.sentongoharuna.pulse

import android.content.Context
import android.os.PowerManager
import android.view.View
import android.widget.RemoteViews
import java.util.Locale
import org.json.JSONObject

/** One viewport per bound copy. The launcher owns the buttons, DU never intercepts swipes. */
internal object Map1076 {
    const val PAGE="atlas1076"
    val panels=setOf(0,2,4,5,7,8,11,12)
    fun awake(c:Context)=c.getSystemService(PowerManager::class.java).run { isInteractive && !isPowerSaveMode }
    fun wrap(lon:Double)=when {lon>180->lon-360;lon< -180->lon+360;else->lon}
    data class Viewport(val lat:Double,val lon:Double,val zoom:Double)
    data class State(val index:Int=0,val depth:Int=0,val dx:Int=0,val dy:Int=0) {
        fun shift(action:String)=when(action){
            "east"->copy(dx=dx+1)
            "west"->copy(dx=dx-1)
            "north"->copy(dy=dy+1)
            "south"->copy(dy=dy-1)
            "in"->copy(depth=(depth+1).coerceAtMost(6),dx=0,dy=0)
            "out"->copy(depth=(depth-1).coerceAtLeast(0),dx=0,dy=0)
            "prev","next"->copy(index=index+if(action=="next")1 else -1,dx=0,dy=0)
            "focus"->copy(depth=if(depth==0)4 else 0,dx=0,dy=0)
            else->this
        }
        fun view(a:Double,b:Double):Viewport {
            val factor=(1 shl depth).toDouble()
            val limit=90-90/factor
            return Viewport((a+dy*45/factor).coerceIn(-limit,limit),
                wrap(((if(depth==0)0.0 else b)+dx*90/factor)%360),factor)
        }
    }
    private fun state(c:Context,id:Int):State{
        val fields=WorldFeeds103.prefs(c).getString("atlas1076.$id","").orEmpty().split(',').mapNotNull{it.toIntOrNull()}
        return if(fields.size==4)State(fields[0],fields[1].coerceIn(0,6),fields[2],fields[3]) else State()
    }
    fun move(c:Context,id:Int,action:String){
        val s=state(c,id).shift(action)
        WorldFeeds103.prefs(c).edit().putString("atlas1076.$id",listOf(s.index,s.depth,s.dx,s.dy).joinToString(",")).apply()
    }
    fun render(c:Context,id:Int,k:Int,rows:List<Pair<News103,Bulletin103>>,data:List<Bulletin103>,now:Long):RemoteViews {
        val p=WorldFeeds103.prefs(c)
        val s=state(c,id)
        val panel=RemoteViews(c.packageName,R.layout.atlas1076)
        fun bind(target:Int,key:String,op:String=PAGE){
            panel.setOnClickPendingIntent(target,Page108.key(c,id,op,key))
        }
        bind(R.id.atlasBack,"","back")
        bind(R.id.atlasHome,"","home126")
        bind(R.id.atlasSync,"","refresh")
        bind(R.id.atlasZoom,"in");bind(R.id.atlasWide,"out")
        bind(R.id.atlasEast,"east");bind(R.id.atlasWest,"west")
        bind(R.id.atlasNorth,"north");bind(R.id.atlasSouth,"south")
        bind(R.id.atlasPoint,"focus");bind(R.id.atlasImage,"focus")
        bind(R.id.atlasNext,"next");bind(R.id.atlasPrev,"prev")
        if(Monitor125.busy()){
            panel.setTextViewText(R.id.atlasTitle,"Map paused during capture or call")
            return panel
        }
        val region=p.getInt("region$id",0).coerceIn(WorldFeeds103.regions.indices)
        val center=WorldFeeds103.centres[region]
        val orbit=if(k==8 || k==12)runCatching{
            Atlas110.Orbit(JSONObject(p.getString("issElements110","{}")!!)).takeIf{kotlin.math.abs(now-it.epoch)<86400000L}
        }.getOrNull() else null
        val fixes=rows.filter{(n,_)->n.lat!=null && n.lon!=null && n.lat in -90.0..90.0 && n.lon in -180.0..180.0}.toMutableList()
        if(orbit!=null){
            val pos=orbit.position(now)
            fixes.add(News103("ISS · estimated position",lat=pos.lat,lon=pos.lon,published=orbit.epoch) to
                Bulletin103("CelesTrak elements",emptyList(),orbit.epoch,false))
        }
        val ix=Math.floorMod(s.index,fixes.size.coerceAtLeast(1))
        val pair=fixes.getOrNull(ix)
        val fix=pair?.first
        val source=pair?.second
        val view=s.view(fix?.lat?:center.first,fix?.lon?:center.second)
        panel.putImage112(R.id.atlasImage,Atlas110.chart(c,fixes.map{it.first},fix,region,orbit,now,false,view))
        val title=fix?.title?:"No mapped fixes · "+WorldFeeds103.regions[region]
        val checked=source?.at?:data.maxOfOrNull{it.at}?:0L
        val age=if(checked>0)Readings104.age(checked,now) else "No successful fetch"
        val coords=if(fix!=null)String.format(Locale.US,"%.2f°, %.2f°",fix.lat,fix.lon) else "Tap Sync"
        val detail=if(source!=null)"${ix+1}/${fixes.size}  ·  ${source.source}  ·  $coords  ·  "+Tracks115.clock(fix,now)+
            (if(source.failed)" · cached" else "") else "$coords  ·  $age"
        panel.setTextViewText(R.id.atlasTitle,title)
        panel.setTextViewText(R.id.atlasDetail,detail)
        panel.setTextViewText(R.id.atlasPoint,if(s.depth==0)"Focus" else "${view.zoom.toInt()}× · World")
        panel.setContentDescription(R.id.atlasImage,"$title. $detail. North up. Tap to switch scale.")
        if(k==4 || k==8){
            val active=Tracks115.isWatching(p.getLong("watch$id",0),now)
            panel.setViewVisibility(R.id.atlasWatch,View.VISIBLE)
            panel.setTextViewText(R.id.atlasWatch,if(active)"Stop" else "Watch 10m")
            bind(R.id.atlasWatch,if(active)"stop" else "start","watch1076")
        }
        return panel
    }
}
