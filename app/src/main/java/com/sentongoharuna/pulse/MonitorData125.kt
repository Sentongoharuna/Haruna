package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.BitmapFactory
import android.util.AtomicFile
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/** Only catalogued feeds can be refreshed. Preserve the last good snapshot on provider failure. */
internal object MonitorData125 {
    const val CITY="TfL JamCams"
    const val EPIC="NASA EPIC"
    const val RADIO="Radio Browser · Global"
    const val TV="IPTV · Uganda"
    const val AIR="OpenSky · Global"
    const val FR="France 24"
    const val DW="DW World"
    val codes=listOf("UG","KE","ET","ZA","KE","TZ","GB","IN","US")
    val names=listOf("Aircraft","Vessels","Satellites","City cameras","World news","Radio","Television","Internet","Earth images","Hazards","Local watch","Sources")
    val feeds=WorldFeeds103
    fun sources(section:Int,region:Int):List<String> = when(section){
        0->listOf(feeds.AIR,AIR)
        1->listOf(feeds.AIS,feeds.SEA)
        2->listOf(feeds.ISS,feeds.ORBIT)
        3->listOf(CITY)
        4->listOf(feeds.BBC,feeds.AJ,FR,DW,feeds.LOCAL)
        5->listOf(RADIO)
        6->listOf(TV)
        7->listOf("RIPEstat "+codes[region])
        8->listOf(EPIC)
        9->listOf(feeds.QUAKE,feeds.WEATHER)
        10->feeds.sources(2,region)
        11->(0..10).flatMap{sources(it,region)}.distinct()
        else->listOf(feeds.ISS,feeds.QUAKE,feeds.AIR,feeds.weather(region),feeds.BBC,feeds.AIS,feeds.WEATHER)
    }

    private val extra=mapOf(
        AIR to "https://opensky-network.org/api/states/all",
        CITY to "https://api.tfl.gov.uk/Place/Type/JamCam",
        EPIC to "https://epic.gsfc.nasa.gov/api/natural",
        RADIO to "https://de1.api.radio-browser.info/json/stations/search?limit=100&hidebroken=true&order=clickcount&reverse=true",
        TV to "https://iptv-org.github.io/iptv/countries/ug.m3u",
        FR to "https://www.france24.com/en/rss",
        DW to "https://rss.dw.com/xml/rss-en-world"
    )+codes.associate{"RIPEstat $it" to "https://stat.ripe.net/data/country-resource-list/data.json?resource=$it"}
    private val client by lazy { OkHttpClient.Builder().followSslRedirects(false)
        .callTimeout(12,TimeUnit.SECONDS).connectTimeout(5,TimeUnit.SECONDS).build() }
    private fun bytes(url:String,limit:Long):ByteArray {
        val req=Request.Builder().url(url).header("User-Agent","DUWorldMonitor/106.8 Android").build()
        return client.newCall(req).execute().use{res->
            check(res.isSuccessful)
            res.peekBody(limit+1).bytes().also{check(it.size.toLong() in 1..limit)}
        }
    }
    private fun JSONArray.rows()=(0 until length()).asSequence().mapNotNull{optJSONObject(it)}
    fun parse(name:String,body:String):List<News103> = when {
        name==AIR->feeds.parse(feeds.AIR,body).map{it.copy(title=it.title.removeSuffix(" · East Africa"))}
        name==RADIO->JSONArray(body).rows().mapNotNull{
            val url=feeds.safe(it.optString("url_resolved"))
            if(url.isEmpty())null else News103(it.optString("name")+" · "+it.optString("countrycode")+" · "+it.optString("codec"),url)
        }.take(60).toList()
        name==TV->{
            var title=""
            buildList{
                for(line in body.lineSequence()){
                    if(line.startsWith("#EXTINF"))title=line.substringAfter(',').trim()
                    else if(!line.startsWith("#") && line.isNotBlank()){
                        val url=feeds.safe(line.trim())
                        if(title.isNotBlank() && url.isNotEmpty())add(News103(title,url))
                        title=""
                    }
                }
            }
        }
        name==CITY->JSONArray(body).rows().mapNotNull{cam->
            val image=cam.optJSONArray("additionalProperties")?.rows()?.firstOrNull{
                it.optString("key").equals("ImageUrl",true)
            }?.optString("value")?.replaceFirst("http://","https://")?:return@mapNotNull null
            if(!image.startsWith("https://s3-eu-west-1.amazonaws.com/jamcams.tfl.gov.uk/") &&
               !image.startsWith("https://jamcams.tfl.gov.uk/"))return@mapNotNull null
            News103(cam.optString("commonName")+" · London",image,lat=cam.optDouble("lat"),lon=cam.optDouble("lon"))
        }.take(60).toList()
        name==EPIC->JSONArray(body).rows().mapNotNull{
            val date=it.getString("date")
            val file=it.getString("image")
            if(!file.matches(Regex("[A-Za-z0-9_]+")))return@mapNotNull null
            val day=date.take(10).replace('-','/')
            News103("Earth · "+date+" UTC","https://epic.gsfc.nasa.gov/archive/natural/$day/thumbs/$file.jpg",
                published=Atlas110.utc(date.replace(' ','T')))
        }.toList()
        name.startsWith("RIPEstat ")->{
            val data=JSONObject(body).getJSONObject("data")
            val r=data.getJSONObject("resources")
            val date=Atlas110.utc(data.optString("query_time"))
            listOf("asn" to "Autonomous systems","ipv4" to "IPv4 blocks","ipv6" to "IPv6 blocks").map{(key,title)->
                val parts=r.getJSONArray(key)
                News103("$title · ${parts.length()} entries · "+(0 until minOf(4,parts.length())).joinToString(", "){parts.getString(it)},
                    "https://stat.ripe.net/",published=date)
            }
        }
        else->feeds.parse(name,body)
    }
    fun acquire(c:Context,name:String){
        val url=extra[name]?:return feeds.acquire(c,name)
        val p=feeds.prefs(c)
        val now=System.currentTimeMillis()
        if(now-p.getLong("tried.$name",0) in 0L..59999L)return
        p.edit().putLong("tried.$name",now).apply()
        val snapshot=runCatching{
            val data=parse(name,String(bytes(url,if(name==AIR)8500000 else 3500000),Charsets.UTF_8))
            check(data.isNotEmpty() || name==AIR)
            val items=JSONArray()
            for(row in data.take(60))items.put(row.copy(title=row.title.take(210),url=feeds.safe(row.url)).json())
            JSONObject().put("at",System.currentTimeMillis()).put("items",items).toString()
        }
        val e=p.edit().putBoolean("failed.$name",snapshot.isFailure)
        snapshot.getOrNull()?.let{e.putString("feed.$name",it)}
        e.apply()
    }
    fun picture(c:Context,id:Int)=File(c.cacheDir,"world125-$id.jpg")
    fun image(c:Context,id:Int,source:String,url:String){
        require(source==CITY || source==EPIC)
        require(listOf("epic.gsfc.nasa.gov/archive/","s3-eu-west-1.amazonaws.com/jamcams.tfl.gov.uk/","jamcams.tfl.gov.uk/").any{url.startsWith("https://$it")})
        val data=bytes(url,1800000)
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(data,0,data.size,options)
        check(options.outWidth in 1..2048 && options.outHeight in 1..2048)
        val target=AtomicFile(picture(c,id))
        val stream=target.startWrite()
        try{stream.write(data);target.finishWrite(stream)}catch(t:Throwable){target.failWrite(stream);throw t}
        Monitor125.prefs(c,id).edit().putString("picture",url).putLong("photoAt",System.currentTimeMillis()).apply()
    }
}
