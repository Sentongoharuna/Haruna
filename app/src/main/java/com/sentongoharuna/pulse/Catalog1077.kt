package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import java.io.DataInputStream

/** Only immutable labels and route patterns are cached. Provider keys and permissions
 * are resolved again on every draw. The study images are never used as live readings. */
internal object Catalog1077 {
    const val PREVIEW="study."
    data class Card(val key:String,val title:String,val destination:String,val links:String){
        // A sample state is never a device status. Keep destinations stable while
        // the actual state (including Off, unverified and unconfigured) changes.
        fun liveTitle(number:Int)=when(title){
            "Connected" -> "VPN status"
            "Connecting" -> "Handshake"
            "Interrupted" -> "Recovery"
            "Running" -> if(number==41)"Round status" else "Timer status"
            "Paused" -> "Pause controls"
            "Time up" -> "Time limit"
            "Around Kampala" -> "Local area"
            "Incoming call" -> "Incoming calls"
            "Active call" -> "Call status"
            "Call ended" -> "Last call"
            "Unlock" -> "Privacy"
            else -> title
        }
        fun matches(keys:Set<String>):List<String> = links.split(' ').flatMap { pattern ->
            if(pattern.endsWith('*'))keys.filter{it.startsWith(pattern.dropLast(1))}
            else listOfNotNull(pattern.takeIf{it in keys})
        }.distinct()
    }
    private val palette="35d9ff ff6146 c6f34b ffbd00 ff8226 35d9ff ff8226 ff407c 18dfa0 bba0ff 18dfa0 ffbd00 ffbd00 35d9ff 18dfa0 35d9ff ffbd00 18dfa0 ffbd00 ff8226 18dfa0 ff8226 ffbd00 ffbd00 c6f34b 18dfa0 ffbd00 ff6146 35d9ff 18dfa0 bba0ff ffbd00 ffbd00 35d9ff ffbd00 ff8226 bba0ff 18dfa0 ffbd00 ffbd00 bba0ff".split(' ').map{it.toInt(16) or -0x1000000}
    fun accent(n:Int)=palette[n-1]
    @Volatile private var cached:Map<Int,List<Card>>?=null
    fun cards(c:Context,n:Int):List<Card>{
        val index=cached?:synchronized(this){
            cached?:c.assets.open("instruments/catalog.tsv").bufferedReader().useLines{lines->
                fun resolve(s:String)=RegexId.replace(s){m->c.resources.getIdentifier(m.value.drop(1),"id",c.packageName).toString()}
                lines.map{(it+"\t\t").split('\t')}.groupBy({it[0].toInt()},{Card(resolve(it[1]),it[2],it[3],resolve(it[4]))})
            }.also{cached=it}
        }
        return index.getValue(n)
    }
    private val RegexId=Regex("@[a-zA-Z0-9_]+")
    fun route(card:Card,pages:Map<String,Page108.Section>):String{
        val key=card.key
        if(key=="home" || key==Pages1072.INDEX)return key
        if(key.startsWith("forecast1072+")){
            return pages.keys.filter{it.startsWith("forecast1072")}.getOrNull(key.substringAfter('+').toInt())?:"personal"
        }
        val base=key.removePrefix(Actions1074.PREFIX)
        if(base !in pages)return Pages1072.STATUS
        return if(key!=base && pages[base]?.outside()==true)key else base
    }
    private val badges by lazy{android.util.LruCache<Int,Bitmap>(6)}
    fun badge(c:Context,n:Int):Bitmap=badges.get(n)?:c.assets.open("instruments/$n.png").use{
        requireNotNull(BitmapFactory.decodeStream(it))
    }.also{badges.put(n,it)}
    // Indexed WebP records keep one 400x344 image in flight, even on the 52-card phone widget.
    fun image(c:Context,n:Int,index:Int):Bitmap{
        DataInputStream(c.assets.open("instruments/$n.cards",android.content.res.AssetManager.ACCESS_RANDOM)).use{
            it.skipBytes(index*4)
            val start=it.readInt()
            val length=it.readInt()-start
            require(length in 1..250000)
            check(it.skipBytes(start-index*4-8)==start-index*4-8)
            val bytes=ByteArray(length)
            it.readFully(bytes)
            return requireNotNull(BitmapFactory.decodeByteArray(bytes,0,length))
        }
    }
    fun preview(c:Context,id:Int,n:Int,requested:Int,pages:Map<String,Page108.Section>):RemoteViews {
        val cards=cards(c,n)
        val i=Math.floorMod(requested,cards.size)
        val card=cards[i]
        val key=route(card,pages)
        fun jump(j:Int)=Page108.key(c,id,"switch1071",PREVIEW+Math.floorMod(j,cards.size))
        val use=if(key=="home")Page108.key(c,id,"home126") else Page108.key(c,id,"switch1071",key)
        return RemoteViews(c.packageName,R.layout.study1077).apply{
            setTextViewText(R.id.title108,"SAMPLE   /   ${i+1} of ${cards.size}")
            setTextColor(R.id.title108,accent(n))
            setImageViewBitmap(R.id.art1077,image(c,n,i))
            setContentDescription(R.id.art1077,"Example · "+card.title+". Show current data")
            setOnClickPendingIntent(R.id.art1077,use)
            setOnClickPendingIntent(R.id.do108,use)
            setTextViewText(R.id.do108,if(key==Pages1072.STATUS && card.key!=key)"Check access" else "Live page")
            setOnClickPendingIntent(R.id.back108,Page108.key(c,id,"back"))
            setOnClickPendingIntent(R.id.home1071,Page108.key(c,id,"home126"))
            setOnClickPendingIntent(R.id.prev108,jump(i-1))
            setOnClickPendingIntent(R.id.next108,jump(i+1))
            setOnClickPendingIntent(R.id.title108,Page108.key(c,id,"switch1071",Pages1072.INDEX))
        }
    }
}
internal fun Page108.Section.outside() = target!=null &&
    if(android.os.Build.VERSION.SDK_INT>=31)target.isActivity else "↗" in label
