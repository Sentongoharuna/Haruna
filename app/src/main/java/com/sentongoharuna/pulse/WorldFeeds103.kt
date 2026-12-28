package com.sentongoharuna.pulse

import android.content.Context
import android.util.Xml
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Public read-only subset of the DUWM catalogue. No location, credentials or DU identity. */
internal data class News103(val title:String,val url:String="",val level:Int=0,
    val lat:Double?=null,val lon:Double?=null,val published:Long=0){
    fun json()=JSONObject().put("t",title).put("u",url).put("s",level).put("a",lat).put("o",lon).put("p",published)
    companion object{
        fun from(j:JSONObject)=News103(j.optString("t"),j.optString("u"),j.optInt("s"),
            j.optDouble("a").takeIf{it.isFinite()},j.optDouble("o").takeIf{it.isFinite()},j.optLong("p"))
    }
}
internal data class Bulletin103(val source:String,val records:List<News103>,val at:Long,val failed:Boolean)
internal object WorldFeeds103 {
    const val BBC="BBC World"
    const val AJ="Al Jazeera"
    const val UG="Uganda News"
    const val LOCAL="Independent UG"
    const val QUAKE="USGS"
    const val WEATHER="NASA EONET"
    const val AIR="OpenSky"
    const val SEA="Maritime news"
    const val ORBIT="CelesTrak"
    const val RADIO="Radio Browser"
    const val TV="IPTV directory"
    const val CAM="NPS cameras"
    const val WITNESS="Monitor Stories"
    const val ISS="ISS position"
    val regions=listOf("Uganda","East Africa","Africa","World")
    val urls=linkedMapOf(
        BBC to "https://feeds.bbci.co.uk/news/world/rss.xml",
        AJ to "https://www.aljazeera.com/xml/rss/all.xml",
        UG to "https://news.google.com/rss?hl=en-UG&gl=UG&ceid=UG:en",
        LOCAL to "https://www.independent.co.ug/feed/",
        "East Africa" to "https://news.google.com/rss/search?q=East%20Africa&hl=en-UG&gl=UG&ceid=UG:en",
        "Africa" to "https://feeds.bbci.co.uk/news/world/africa/rss.xml",
        QUAKE to "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_day.geojson",
        WEATHER to "https://eonet.gsfc.nasa.gov/api/v3/events?status=open&limit=40&days=14",
        AIR to "https://opensky-network.org/api/states/all?lamin=-5&lamax=5&lomin=28&lomax=42",
        SEA to "https://news.google.com/rss/search?q=shipping%20OR%20maritime%20OR%20ports&hl=en-US&gl=US&ceid=US:en",
        ORBIT to "https://celestrak.org/NORAD/elements/gp.php?GROUP=STATIONS&FORMAT=JSON",
        RADIO to "https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/UG?hidebroken=true&limit=30",
        TV to "https://iptv-org.github.io/iptv/countries/ug.m3u",
        CAM to "https://www.nps.gov/subjects/watchingwildlife/webcams.htm",
        ISS to "https://api.wheretheiss.at/v1/satellites/25544"
    )
    fun prefs(c:Context)=c.duSharedPreferences("du.world103",Context.MODE_PRIVATE)
    fun safe(value:String):String{
        val u=value.trim().takeIf{it.length<=2048}?.toHttpUrlOrNull()?:return ""
        return if(u.isHttps && u.username.isEmpty() && u.password.isEmpty() && u.port==443)u.toString() else ""
    }
    fun storyBase(value:String):String{
        val u=safe(value).toHttpUrlOrNull()?:return ""
        if(u.query!=null || u.fragment!=null || '.' !in u.host || u.host.endsWith(".local") ||
            u.host.endsWith(".localhost") || u.host.all{it.isDigit()||it=='.'})return ""
        return u.toString().trimEnd('/')
    }
    fun sources(kind:Int,region:Int):List<String>{
        val wire=listOf(BBC,AJ)
        val local=when(region){1->listOf("East Africa");2->listOf("Africa");3->wire;else->listOf(UG,LOCAL)}
        val environment=listOf(QUAKE,WEATHER)
        return when(kind){
            0,7->environment+wire
            2,11->local
            3->wire
            4->listOf(AIR,SEA)
            5->environment
            6->listOf(RADIO,TV,CAM)
            8->listOf(ISS,ORBIT)
            10->listOf(WITNESS)
            else->(local+wire+environment+listOf(AIR,SEA,ORBIT,RADIO,TV,ISS)).distinct()
        }
    }
    fun read(c:Context,source:String):Bulletin103{
        val p=prefs(c)
        val j=runCatching{JSONObject(p.getString("feed.$source","{}")!!)}.getOrElse{JSONObject()}
        val a=j.optJSONArray("items")?:JSONArray()
        return Bulletin103(source,(0 until a.length()).mapNotNull{a.optJSONObject(it)?.let(News103::from)},
            j.optLong("at"),p.getBoolean("failed.$source",false))
    }
    private val client by lazy {OkHttpClient.Builder().followSslRedirects(false)
        .callTimeout(10,TimeUnit.SECONDS).connectTimeout(5,TimeUnit.SECONDS).build()}
    fun acquire(c:Context,source:String){
        val p=prefs(c)
        val base=storyBase(p.getString("stories","").orEmpty())
        val url=urls[source]?:if(source==WITNESS && base.isNotEmpty())"$base/v1/reports?limit=40&filter=FOR_YOU&region=" else return
        val now=System.currentTimeMillis()
        if(now-p.getLong("tried.$source",0) in 0L..59999L)return
        p.edit().putLong("tried.$source",now).apply()
        val result=runCatching{
            val request=okhttp3.Request.Builder().url(url).header("User-Agent","DUCamera/104.1.6 Android widgets").build()
            val body=client.newCall(request).execute().use{response->
                check(response.isSuccessful)
                val bytes=response.peekBody(1500001L).bytes()
                check(bytes.size in 1..1500000)
                String(bytes,Charsets.UTF_8)
            }
            val rows=parse(source,body)
            check(rows.isNotEmpty() || source in listOf(AIR,WEATHER,QUAKE,WITNESS))
            val items=JSONArray()
            rows.distinctBy{it.title.lowercase(Locale.ROOT)}.take(40).forEach{
                items.put(it.copy(title=it.title.take(200),url=safe(it.url)).json())
            }
            JSONObject().put("at",System.currentTimeMillis()).put("items",items).toString()
        }
        if(source==WITNESS && base!=p.getString("stories",""))return
        val e=p.edit().putBoolean("failed.$source",result.isFailure)
        result.getOrNull()?.let{e.putString("feed.$source",it)}
        e.apply()
    }
    private val warning=Regex("(?i)\\b(earthquake|wildfire|floods?|evacuat\\w*|eruption|severe|typhoon|tsunami|cyclone|emergency|storm|warning|deadly)\\b")
    private fun rss(body:String):List<News103>{
        require(!body.contains("<!DOCTYPE",true))
        val p=Xml.newPullParser()
        p.setInput(body.reader())
        val result=mutableListOf<News103>()
        var inside=false
        var title=""
        var link=""
        var date=0L
        val fmt=java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z",Locale.US)
        while(p.next()!=XmlPullParser.END_DOCUMENT && result.size<40){
            if(p.eventType==XmlPullParser.START_TAG)when(p.name){
                "item","entry"->{inside=true;title="";link="";date=0}
                "title"->if(inside)title=p.nextText().trim()
                "pubDate"->if(inside){val value=p.nextText();date=runCatching{fmt.parse(value)?.time}.getOrNull()?:0}
                "link"->if(inside)link=p.getAttributeValue(null,"href")?:p.nextText()
            }
            if(p.eventType==XmlPullParser.END_TAG && (p.name=="item"||p.name=="entry")){
                if(title.isNotBlank())result.add(News103(title,safe(link),if(warning.containsMatchIn(title))1 else 0,published=date))
                inside=false
            }
        }
        return result
    }
    private fun JSONArray.objects()=(0 until minOf(length(),80)).mapNotNull{optJSONObject(it)}
    fun parse(source:String,body:String):List<News103> = when(source){
        QUAKE->JSONObject(body).getJSONArray("features").objects().map{f->
            val p=f.getJSONObject("properties")
            val v=f.getJSONObject("geometry").getJSONArray("coordinates")
            News103(p.getString("title"),p.optString("url"),if(p.optDouble("mag")>=5)2 else 1,
                v.optDouble(1),v.optDouble(0),p.optLong("time"))
        }
        WEATHER->JSONObject(body).getJSONArray("events").objects().map{f->
            val g=f.getJSONArray("geometry")
            val coords=g.optJSONObject(g.length()-1)?.optJSONArray("coordinates")
            News103(f.getString("title"),f.optJSONArray("sources")?.optJSONObject(0)?.optString("url").orEmpty(),
                1,coords?.optDouble(1)?.takeIf{it.isFinite()},coords?.optDouble(0)?.takeIf{it.isFinite()})
        }
        AIR->{
            val root=JSONObject(body)
            require(root.has("states"))
            val a=root.optJSONArray("states")?:JSONArray()
            (0 until minOf(50,a.length())).mapNotNull{j->
                val r=a.optJSONArray(j)?:return@mapNotNull null
                val lon=r.optDouble(5);val lat=r.optDouble(6)
                if(!lon.isFinite()||!lat.isFinite())return@mapNotNull null
                val label=r.optString(1).trim().takeUnless{it.isBlank()||it=="null"}?:r.optString(0)
                News103("$label · East Africa · "+if(r.optBoolean(8))"on ground" else "airborne",
                    "https://opensky-network.org/",0,lat,lon,r.optLong(4)*1000)
            }
        }
        ORBIT->JSONArray(body).objects().map{News103(it.getString("OBJECT_NAME")+" · epoch "+it.optString("EPOCH").take(16),
            "https://celestrak.org/NORAD/elements/")}
        ISS->JSONObject(body).let{j->
            val lat=j.getDouble("latitude");val lon=j.getDouble("longitude")
            listOf(News103(String.format(Locale.US,"ISS · %.2f°, %.2f° · %.0f km",lat,lon,j.getDouble("altitude")),
                "https://wheretheiss.at/",0,lat,lon,j.optLong("timestamp")*1000))
        }
        RADIO->JSONArray(body).objects().map{News103(it.getString("name")+" · radio directory",it.optString("homepage"))}
        TV->body.lineSequence().filter{it.startsWith("#EXTINF")}.take(30).map{
            News103(it.substringAfterLast(',')+" · TV directory","https://iptv-org.github.io/")
        }.toList()
        CAM->{require(body.contains("webcam",true));listOf(News103("Wildlife webcams · National Park Service",urls.getValue(CAM)))}
        WITNESS->{
            val a=if(body.trimStart().startsWith("["))JSONArray(body)else JSONObject(body).let{it.optJSONArray("reports")?:it.getJSONArray("items")}
            a.objects().mapNotNull{
                val text=it.optString("headline").ifBlank{it.optString("title")}.ifBlank{it.optString("caption")}
                if(text.isBlank())null else News103(text+" · "+it.optString("location_name"),it.optString("share_url"),published=it.optLong("created_at_ms"))
            }
        }
        else->rss(body)
    }
}
