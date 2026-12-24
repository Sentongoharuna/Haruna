package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

internal object Contact54 {
    private fun store(c:Context)=c.duSharedPreferences("du_photo_inspector",Context.MODE_PRIVATE)
    private fun records(c:Context,p:Cam19):List<JSONObject>{
        val data=runCatching{JSONArray(store(c).getString("sheet54.$p","[]"))}.getOrElse{JSONArray()}
        return (0 until data.length()).mapNotNull{data.optJSONObject(it)}.filter{it.has("uri")}
    }
    @Synchronized fun append(c:Context,p:Cam19,u:Uri,blend:Uri?,line:String){
        val item=JSONObject().put("uri",u.toString()).put("line",line).put("blend",blend?.toString())
        val data=JSONArray().put(item)
        records(c,p).filter{it.optString("uri")!=u.toString()}.take(23).forEach{data.put(it)}
        store(c).edit().putString("sheet54.$p",data.toString()).apply()
    }
    fun show(f:Finder54)=with(f){
        val take=records(a,p)
        if(take.isEmpty())return@with
        info("Photographs    ·    Swipe to browse or select a frame")
        val strip=HorizontalScrollView(a);val line=LinearLayout(a)
        strip.addView(line);body.addView(strip,-1,-2)
        val selection=info("Opening photographs…")
        val tiles=take.mapIndexed{i,j->
            val view=ImageView(a).apply{
                scaleType=ImageView.ScaleType.CENTER_CROP
                contentDescription="Inspect photograph "+(i+1)
                isFocusable=true
                setOnClickListener{
                    launch{PhotoLab.inspect(a,Uri.parse(j.getString("uri")),j.optString("blend").takeIf{it.isNotEmpty()}?.let(Uri::parse),j.optString("line"))}
                }
            }
            line.addView(view,LinearLayout.LayoutParams(dp(104),dp(104)).apply{marginEnd=dp(4)})
            view
        }
        var pos=0
        val buttons=row()
        fun go(i:Int){
            pos=i.coerceIn(0,tiles.lastIndex)
            strip.smoothScrollTo(tiles[pos].left,0)
            selection.text=tiles[pos].contentDescription
        }
        key(buttons,"Previous photo"){go(pos-1)}
        key(buttons,"Inspect"){tiles[pos].performClick()}
        key(buttons,"Next photo"){go(pos+1)}
        val task=Thread({
            for((i,j) in take.withIndex()){
                if(Thread.interrupted())break
                val sample=runCatching{PhotoLab.sample(a.applicationContext,Uri.parse(j.getString("uri")),dp(104))}.getOrNull()
                a.runOnUiThread{
                    val tile=tiles[i]
                    if(!strip.isAttachedToWindow){sample?.image?.recycle();return@runOnUiThread}
                    tile.requires953("Choose a photo with a readable sample.").isEnabled=sample!=null
                    tile.contentDescription="Photo "+(i+1)+"    "+(sample?.info?:"File unavailable")
                    if(sample!=null)tile.setImageBitmap(sample.image)
                    else {tile.visibility=android.view.View.GONE}
                    if(i==pos)selection.text=tile.contentDescription
                }
            }
        },"du-contact-sheet")
        releases+={task.interrupt();tiles.forEach{it.setImageDrawable(null)}}
        task.start()
    }
}
