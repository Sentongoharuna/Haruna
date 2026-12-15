package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/** On-demand, one decoded video frame at a time. Each preview is a native pixel
 * crop. The edge count is descriptive, not an autofocus score or a resolution estimate. */
internal object FrameDetail {
    private val work=Executors.newSingleThreadExecutor()
    data class Cut(val ms:Long,val tile:Bitmap,val density:Double)
    fun inspect(b:Bitmap,ms:Long,x:Float=.5f,marks:Boolean=true,across:Boolean=false):Cut {
        val w=if(across)minOf(maxOf(1,b.width/3),288) else minOf(b.width,480)
        val h=minOf(b.height,if(across)maxOf(1,w*2/3) else 184)
        val left=(b.width*x-w/2).toInt().coerceIn(0,b.width-w)
        val pixels=IntArray(w*h)
        b.getPixels(pixels,0,w,left,(b.height-h)/2,w,h)
        fun luma(c:Int)=((c shr 16 and 255)*54+(c shr 8 and 255)*183+(c and 255)*19) shr 8
        var edges=0
        for(row in 1 until h-1)for(col in 1 until w-1){
            val k=row*w+col
            val dx=abs(luma(pixels[k-1])-luma(pixels[k+1]))
            val dy=abs(luma(pixels[k-w])-luma(pixels[k+w]))
            if(maxOf(dx,dy)>=36){
                edges++
                if(marks && (row+col)%3==0)pixels[k]=pixels[k] and 0x00ffffff
            }
        }
        if(marks)for(i in pixels.indices)if(pixels[i] ushr 24==0)pixels[i]=0xff4affc3.toInt()
        return Cut(ms,Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888),
            edges*100.0/maxOf(1,(w-2)*(h-2)))
    }
    fun show(a:Activity,page:DevelopUgandaCameraPage,uri:Uri){
        val prefs=WorkflowSetup.prefs(a)
        fun on(id:String,default:Boolean)=prefs.getBoolean(StreetDetail.key(page,id),default)
        val count=if(on("five",true))5 else 3
        val marks=on("marks",false)
        val across=on("wide",false)
        val body=WorkflowSetup.column(a)
        val status=WorkflowSetup.title(a,"Reading the saved video…")
        body.addView(status)
        body.addView(WorkflowSetup.title(a,"Tap a crop to compare or save a separate clarity copy. Edge density depends on scene texture and noise."))
        // Fold-aware dialogs measure their initial content once. Reserve the
        // real scrollable area before decoding, then fill the slots in order.
        val slots=List(count) {
            LinearLayout(a).apply{
                orientation=LinearLayout.VERTICAL
                minimumHeight=a.px15(if(across)113 else 146)
                body.addView(this)
            }
        }
        val alive=AtomicBoolean(true)
        val dialog=WorkflowSetup.sheet(a,IslandDesk.name(page)+"  /  Frame detail",body)
        dialog.setOnDismissListener{alive.set(false)}
        fun valid()=alive.get() && !a.isFinishing && !a.isDestroyed
        fun showCut(index:Int,parts:List<Cut>){
            val at=parts.first().ms
            val row=LinearLayout(a).apply{gravity=Gravity.CENTER;orientation=LinearLayout.HORIZONTAL}
            val slot=slots[index]
            for((column,part) in parts.withIndex()){
                val x=if(across)listOf(18,50,82)[column] else 50
                row.addView(ImageView(a).apply{
                    setImageBitmap(part.tile);scaleType=ImageView.ScaleType.FIT_CENTER
                    tag="focus16_tile_"+index+"_"+column
                    contentDescription="Inspect frame at "+at+" ms, "+x+" percent across"
                    setOnClickListener{Clarity.reviewCrop(a,uri,at,x)}
                },LinearLayout.LayoutParams(0,a.px15(if(across)66 else 98),1f))
            }
            slot.addView(row)
            val label=String.format(Locale.US,"%.2f s    ·    ",at/1000.0)+parts.joinToString("   /   "){String.format(Locale.US,"%.1f%%",it.density)}+" edges"
            slot.addView(WorkflowSetup.button(a,label,"focus16_cut"+index){Clarity.reviewCrop(a,uri,at,50)})
        }
        work.execute{
            var done=0
            val reader=MediaMetadataRetriever()
            try {
                reader.setDataSource(a.applicationContext,uri)
                val duration=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val width=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toLongOrNull() ?: 0L
                val height=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toLongOrNull() ?: 0L
                if(width*height>10_000_000L){
                    a.runOnUiThread{if(valid())status.text="Use the detail loupe for video larger than 4K."}
                    return@execute
                }
                for(i in 0 until count){
                    if(!alive.get())break
                    val t=(duration-60L).coerceAtLeast(0)*i/(count-1)
                    val pieces=runCatching {
                        val b=reader.getFrameAtTime(t*1000L,MediaMetadataRetriever.OPTION_CLOSEST) ?: return@runCatching emptyList<Cut>()
                        try {
                            if(across)listOf(.18f,.50f,.82f).map{inspect(b,t,it,marks,true)}
                            else listOf(inspect(b,t,.5f,marks))
                        }finally{b.recycle()}
                    }.getOrNull().orEmpty()
                    if(pieces.isNotEmpty()){
                        done++
                        a.runOnUiThread{if(valid())showCut(i,pieces)}
                    }
                }
            } catch(_:Exception){}finally{runCatching{reader.release()}}
            a.runOnUiThread{
                if(valid())slots.filter{it.childCount==0}.forEach{it.visibility=android.view.View.GONE}
                if(valid())status.text=if(done==0)"Could not decode this clip. Open the original from Review."
                    else "$done / $count crops   ·   "+(if(across)"Left / centre / right" else "Centre")+
                        if(marks)"   ·   Mint edge marks" else "   ·   Original pixels"
            }
        }
    }
}
