package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.*
import android.widget.*
import java.util.concurrent.Executors

/** The latest media item is local to the current camera. Decode only while the panel is open. */
internal class IslandReview(private val a:Activity,private val page:DevelopUgandaCameraPage,private val flags:IslandOptions,
                           private val allowed:()->Boolean):LinearLayout(a) {
    companion object {private val io=Executors.newSingleThreadExecutor()}
    private val image=ImageView(a)
    private val heading=TextView(a)
    private val strip=LinearLayout(a)
    private val clip=LinearLayout(a)
    private val pref=WorkflowSetup.prefs(a)
    private val mediaKey="is18.last."+page.name
    private var last:Uri?=null
    private var times=listOf<Long>()
    private var photo=false
    private var bookmarked:Uri?=null
    init{
        orientation=VERTICAL;tag="is18_review";visibility=GONE
        clip.gravity=Gravity.CENTER_VERTICAL
        image.scaleType=ImageView.ScaleType.CENTER_CROP
        clip.addView(image,LayoutParams(a.px15(80),a.px15(52)))
        heading.setTextColor(SignalLights.ICE);heading.textSize=14f;heading.setPadding(a.px15(10),0,0,0)
        clip.addView(heading,LayoutParams(0,-2,1f))
        clip.background=a.plate15(0xff101f2a.toInt(),0xff394f64.toInt(),12)
        clip.setOnClickListener{if(allowed())open()}
        addView(clip,LayoutParams(-1,-2))
        addView(HorizontalScrollView(a).apply{addView(strip)},LayoutParams(-1,-2))
    }
    fun open():Boolean{
        val uri=last ?:return false
        if(photo)PhotoLab.inspect(a,uri,null,"Latest photo") else ReviewSource.play(a,uri,"Latest take")
        return true
    }
    fun render(showMedia:Boolean):Boolean{
        val stored=pref.getString(mediaKey,null)?.let{Uri.parse(it)}
        val video=VideoReport.lastUri(a,page)
        val uri=stored ?: video ?: PhotoLab.last(a,page)
        val show=flags.on("thumb") && uri!=null
        clip.visibility=if(show)VISIBLE else GONE
        if(show && uri!=null && uri!=last){
            last=uri
            photo=if(stored!=null)pref.getBoolean(mediaKey+".photo",false) else video==null
            val still=photo
            image.setImageDrawable(null)
            heading.text=if(still)"Latest photo   ›" else "▶   Latest take"
            fun draw(b:Bitmap?){if(last==uri && isAttachedToWindow)image.setImageBitmap(b)}
            io.execute{
                val b=runCatching{
                    if(Build.VERSION.SDK_INT>=29 && uri.scheme=="content")
                        a.contentResolver.loadThumbnail(uri,android.util.Size(256,180),null)
                    else null
                }.getOrNull() ?: if(still)runCatching{PhotoLab.sample(a,uri,256).image}.getOrNull() else null
                a.runOnUiThread{
                    if(!isAttachedToWindow || last!=uri)return@runOnUiThread
                    if(b!=null || still)draw(b) else SpotColour.readFrame(a,uri,120L,::draw)
                }
            }
        }
        val take=if(stored!=null && !pref.getBoolean(mediaKey+".photo",false))stored else video
        val latest=if(take!=null && flags.on("marks"))IslandMarks.read(a,take) else emptyList()
        if(latest!=times || take!=bookmarked){
            times=latest;bookmarked=take;strip.removeAllViews()
            if(take!=null)for((i,time)in times.withIndex()){
                val item=WorkflowSetup.button(a,"⚑  "+DevelopUgandaTakeMarks.format(time),"is18_mark_"+i){
                    if(allowed())IslandMarks.jump(a,take,time)
                }
                strip.addView(item,LayoutParams(-2,a.px15(48)))
            }
        }
        visibility=if(showMedia && (show || latest.isNotEmpty()))VISIBLE else GONE
        return show || latest.isNotEmpty()
    }
}
