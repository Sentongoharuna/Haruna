package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.util.UUID
import kotlin.math.*

internal object FieldLab53 {
    val names=listOf("Saved video checks","Map coverage and select frames","Night stack and motion check","RGB parade, vector and false colour",
        "Motion zones and paths","Action shutter profiles","Follow objects through a clip","Head movement guard","Compare a burst of preview frames",
        "Reframe a saved video","Relative depth and camera movement","Lens and aperture profiles","Correct colour fringes")
    private fun toast(a:Activity,s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    fun launch(a:Activity,n:Int){
        val cam=a as? DevelopUgandaCameraActivity
        val p=cam?.part10CameraPage() ?:Cam19.MAIN
        when(n){
            5,11->Capture53.show(a,p,number=n)
            7->{
                val row=WorkflowSetup.column(a)
                val prefs=WorkflowSetup.prefs(a)
                WorkflowSetup.toggle(a,row,"Hold through a brief obstruction","head53",{prefs.getBoolean("head53",true)}){prefs.edit().putBoolean("head53",it).apply()}
                row.addView(WorkflowSetup.title(a,"Only a new, stable detection can trigger focus. A large pose or distance change restarts the check."))
                WorkflowSetup.sheet(a,"Head-Align AF",row)
            }
            8->if(cam!=null)burst(cam)else pick(a,8)
            12->if(a is androidx.fragment.app.FragmentActivity)FringeDialog().show(a.supportFragmentManager,"fringe53")else toast(a,"Open Tool 12 from Main Cam")
            else->pick(a,n)
        }
    }
    fun pick(a:Activity,n:Int){
        if(a !is ComponentActivity){toast(a,"Open the camera tool menu to select a file");return}
        lateinit var picker:androidx.activity.result.ActivityResultLauncher<Array<String>>
        picker=a.activityResultRegistry.register("clip53"+UUID.randomUUID(),ActivityResultContracts.OpenDocument()){uri->
            picker.unregister()
            if(uri!=null)analyse(a,n,uri)
        }
        picker.launch(arrayOf("video/*"))
    }
    private fun save(a:Activity,mime:String,name:String,write:(java.io.OutputStream)->Unit){
        if(a !is ComponentActivity)return
        lateinit var picker:androidx.activity.result.ActivityResultLauncher<String>
        picker=a.activityResultRegistry.register("save53"+UUID.randomUUID(),ActivityResultContracts.CreateDocument(mime)){uri->
            picker.unregister()
            if(uri!=null)Thread{
                val result=runCatching{requireNotNull(a.contentResolver.openOutputStream(uri)).use(write)}
                a.runOnUiThread{toast(a,if(result.isSuccess)"Saved "+name else "Could not save "+name)}
            }.start()
        }
        picker.launch(name)
    }
    private fun burst(a:DevelopUgandaCameraActivity){
        val results=mutableListOf<FrameStudy53.Reading>()
        val start=android.os.SystemClock.elapsedRealtime()
        val root=a.studioRoot()
        var count=0
        toast(a,"Hold steady for one second")
        fun next(){
            if(a.isFinishing || a.isDestroyed)return
            val b=a.fringePreview()
            if(b!=null){
                val factor=min(1f,960f/max(b.width,b.height))
                val small=Bitmap.createScaledBitmap(b,max(1,(b.width*factor).roundToInt()),max(1,(b.height*factor).roundToInt()),true)
                if(small!==b)b.recycle()
                val t=android.os.SystemClock.elapsedRealtime()-start
                Thread{
                    val result=FrameStudy53.read(t,small,results.lastOrNull()?.image)
                    root.post{
                        results.add(result)
                        if(++count<7)root.postDelayed({next()},110)else if(!a.isDestroyed)show(a,8,null,results,"Preview resolution · compare seven samples",emptyList(),null,0)
                    }
                }.start()
            }else toast(a,"Wait for the camera preview")
        }
        next()
    }
    fun samples(c:Context,n:Int,u:Uri,progress:(Int)->Unit):List<FrameStudy53.Reading>{
        val r=MediaMetadataRetriever()
        val detector=if(n in listOf(4,6,9))DevelopUgandaTypedDetector(c)else null
        try{
            r.setDataSource(c,u)
            val span=requireNotNull(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()).coerceAtLeast(1)
            val list=mutableListOf<FrameStudy53.Reading>()
            val count=if(n==2)7 else 15
            for(i in 0 until count){
                if(Thread.currentThread().isInterrupted)throw InterruptedException()
                val at=if(n==2)(span/2+(i-3)*42L).coerceIn(0,span-1) else max(0L,span-50)*i/(count-1)
                val b=r.readRecognitionFrame(at*1000,if(n==2)960 else 512) ?:continue
                val read=FrameStudy53.read(at,b,list.lastOrNull()?.image,detector,n==6)
                list.add(read);progress((i+1)*100/count)
            }
            require(list.isNotEmpty()){"No frames decoded"}
            return list
        }finally{detector?.close();r.release()}
    }
    fun analyse(a:Activity,n:Int,u:Uri){
        val root=WorkflowSetup.column(a)
        val status=WorkflowSetup.title(a,"Decoding the selected clip…");root.addView(status)
        val busy=WorkflowSetup.sheet(a,"Camera tools",root)
        val worker=Thread{
            runCatching{
                val text=TakeAudit53.checkSaved(a,listOf(u))
                val duration=TakeCheck28.inspect(a,u).span/1000
                val list=if(n==0)emptyList() else samples(a,n,u){pc->a.runOnUiThread{status.text="Reading source frames    "+pc+"%"}}
                val paths=if(n==1 || n==10)list.zipWithNext{l,r->FrameStudy53.ties(l.image,r.image)}else emptyList()
                val picture=if(n==2)FrameStudy53.stack(list)else null
                a.runOnUiThread{
                    if(!a.isDestroyed && !a.isFinishing && busy.isShowing){
                        busy.dismiss();show(a,n,u,list,text,paths,picture,duration)
                    }
                }
            }.onFailure{t->a.runOnUiThread{status.text="Could not analyse this clip. "+t.message.orEmpty().take(120)}}
        }
        busy.setOnDismissListener{worker.interrupt()}
        worker.start()
    }
    fun show(a:Activity,n:Int,u:Uri?,list:List<FrameStudy53.Reading>,text:String,paths:List<List<FrameStudy53.Tie>>,picture:Bitmap?,duration:Long){
        val root=WorkflowSetup.column(a)
        var id=0
        fun title(s:String)=WorkflowSetup.title(a,s).also{root.addView(it)}
        fun button(s:String,fn:()->Unit){root.addView(WorkflowSetup.button(a,s,"study53_"+(++id),fn))}
        val name=when(n){25->"Match take";26->"Status copies";else->names[n]}
        if(n==0 || list.isEmpty()){title(text);WorkflowSetup.sheet(a,name,root);return}
        val best=list.maxBy{it.score}
        var selected=if(n==25)list.last()else best
        var image=picture ?:selected.image
        val view=ImageView(a).apply{adjustViewBounds=true;maxHeight=(a.resources.displayMetrics.heightPixels*.38f).toInt();setImageBitmap(image)}
        root.addView(view,-1,-2)
        val state=title(if(n==2)"Seven exposures · static areas averaged" else selected.summary())
        fun display(b:Bitmap,label:String){image=b;view.setImageBitmap(b);state.text=label}
        fun photo(){save(a,"image/png","DU-"+System.currentTimeMillis()+".png"){check(image.compress(Bitmap.CompressFormat.PNG,100,it))}}
        fun choose(r:FrameStudy53.Reading){selected=r;display(if(n==3)FrameStudy53.scopes(r.image)else r.image,r.summary())}
        fun copy(aspect:Float=0f,start:Long=0,end:Long=0){
            if(u==null)return
            val focus=selected.targets.maxByOrNull{it.score}
            val cx=focus?.bounds?.exactCenterX()?.div(selected.image.width) ?: .5f
            val cy=focus?.bounds?.exactCenterY()?.div(selected.image.height) ?: .5f
            val ar=selected.image.width.toFloat()/selected.image.height
            val w=if(aspect==0f)1f else min(1f,aspect/ar)
            val h=if(aspect==0f)1f else min(1f,ar/aspect)
            val x=(cx-w/2).coerceIn(0f,1f-w);val y=(cy-h/2).coerceIn(0f,1f-h)
            ClipCopy53.make(a,u,if(aspect==0f)null else RectF(x,y,x+w,y+h),start,end,state){file->
                save(a,"video/mp4","DU-"+System.currentTimeMillis()+".mp4"){out->try{file.inputStream().use{it.copyTo(out)}}finally{file.delete()}}
            }
        }
        when(n){
            1,10->{
                val ties=paths.maxByOrNull{it.size}.orEmpty()
                val reliable=paths.map{FrameStudy53.relative(it)}.maxByOrNull{it.size}.orEmpty()
                val occupied=ties.map{it.x*3/192+it.y*3/128*3}.toSet()
                val missing=(0..8).filter{it !in occupied}.joinToString{listOf("upper","middle","lower")[it/3]+" "+listOf("left","centre","right")[it%3]}
                if(ties.isNotEmpty())display(FrameStudy53.plot(ties,false),"Best overlap   ·   "+ties.size+" matching patches   ·   "+occupied.size+"/9 zones")
                title(if(missing.isBlank())"Matches in all nine zones" else "Capture more overlap   /   "+missing)
                title("Image travel in 192 × 128 samples   /   "+paths.joinToString("  "){q->
                    if(q.isEmpty())"—" else ""+q.map{it.dx}.sorted()[q.size/2]+","+q.map{it.dy}.sorted()[q.size/2]
                })
                if(reliable.isEmpty())title("Insufficient lateral parallax for relative depth. Move sideways slowly, keeping the subject still.")
                else{
                    button("View relative depth   ·   "+reliable.size+" points"){display(FrameStudy53.plot(reliable,true),"Estimated depth from disparity · unknown scale")}
                    button("Export relative point cloud"){save(a,"application/octet-stream","DU-relative.ply"){it.write(FrameStudy53.cloud(reliable).toByteArray())}}
                }
                title("Coverage is based on visible texture. Rotations and moving objects can invalidate depth.")
            }
            2->{
                title("Midpoint   /   Dark "+list[3.coerceAtMost(list.lastIndex)].shadow+"%   ·   Noise estimate "+list.map{it.noise}.average().roundToInt()+"/255   ·   Peak frame difference "+list.maxOf{it.motion})
                if(picture!=null)button("Compare combined image"){display(picture,"Stable shadows lifted · moving pixels kept from centre frame")}
            }
            3->{choose(best);title("Tap a time below to compare exposure. Scopes use decoded RGB samples.")}
            4,6->{
                val prefs=WorkflowSetup.prefs(a)
                val labels=list.flatMap{it.targets}.map{it.label}.distinct()
                val event=title("")
                var zone=prefs.getInt("zone53",0).coerceIn(0,9)
                var picked:String?=null
                fun trace(){
                    val b=selected.image.copy(Bitmap.Config.ARGB_8888,true)
                    val c=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xff5aebd1.toInt();strokeWidth=2f;style=Paint.Style.STROKE}
                    if(zone>0){
                        val x=(zone-1)%3*b.width/3f;val y=(zone-1)/3*b.height/3f
                        c.drawRect(x,y,x+b.width/3f,y+b.height/3f,p)
                    }
                    var prev=emptyList<Subject53>()
                    val times=mutableListOf<String>()
                    for(r in list){
                        val found=r.targets.filter{picked==null || it.label==picked}
                        for(obj in found){
                            val last=DevelopUgandaTypedDetector.follow(obj,prev) ?:continue
                            if(DevelopUgandaTypedDetector.follow(last,found)==obj)
                                c.drawLine(last.bounds.exactCenterX(),last.bounds.exactCenterY(),obj.bounds.exactCenterX(),obj.bounds.exactCenterY(),p)
                        }
                        prev=found
                        val delta=if(zone==0)r.motion else r.zones[zone-1]
                        if(delta>=12 && (picked==null || found.isNotEmpty()))times.add(time47(r.ms)+"  Δ"+delta)
                    }
                    RecognitionFrames().draw(c,selected.targets.filter{picked==null || it.label==picked},b.width,b.height)
                    display(b,time47(selected.ms)+"    /    "+(picked ?: "All detections")+"    ·    "+if(zone==0)"All zones" else "Zone "+zone)
                    event.text="Visible change ≥12/255    "+times.joinToString("   ").ifBlank{"No matching samples"}
                }
                trace()
                button("Next motion zone   /   1–9, then all"){zone=(zone+1)%10;prefs.edit().putInt("zone53",zone).apply();trace()}
                button("All detected objects"){picked=null;trace()}
                for(label in labels)button(label+"   /   Show paths"){picked=label;selected=list.first{r->r.targets.any{it.label==label}};trace()}
                if(labels.isEmpty())title("No supported object found. Motion uses pixel differences.")
                for(r in list)button(time47(r.ms)+"   ·   "+r.targets.size+" detections"){selected=r;trace()}
            }
            8->title("Frames are ranked by edge strength, shadow noise and clipping. A preview burst cannot reproduce a global shutter.")
            9->{
                title("Select a time below to centre a fixed crop on the strongest detection. Empty scenes use the centre.")
                for((label,ratio) in listOf("Landscape   16:9" to 16f/9f,"Portrait   9:16" to 9f/16f,"Square   1:1" to 1f))
                    button("Save "+label){copy(ratio)}
            }
            25->{
                val cam=a as? DevelopUgandaCameraActivity
                val tempo=WorkflowSetup.input(a,"Music tempo in BPM")
                root.addView(tempo)
                button("Show nearest beat to the cut"){
                    val bpm=tempo.text.toString().toIntOrNull()
                    if(bpm==null || bpm<=0)state.text="Enter a positive tempo"
                    else{
                        val period=60000.0/bpm
                        val cut=list.drop(1).maxByOrNull{it.motion}?.ms ?:0L
                        state.text="Largest visual transition   "+time47(cut)+"    ·    nearest beat from clip start   "+time47((round(cut/period)*period).toLong())
                    }
                }
                if(cam!=null)button("Overlay selected frame for alignment"){
                    val container=cam.studioRoot()
                    container.findViewWithTag<View>("ghost53")?.let{container.removeView(it)}
                    val overlay=ImageView(cam).apply{tag="ghost53";setImageBitmap(selected.image);alpha=.29f;scaleType=ImageView.ScaleType.CENTER_CROP;isClickable=false;isFocusable=false}
                    container.addView(overlay,-1,-1)
                    overlay.postDelayed({container.removeView(overlay)},15000)
                    toast(a,"Close the panel to align · clears after 15 seconds")
                }
                button("View strongest movement"){choose(list.maxBy{it.motion})}
            }
            26->{
                val limit=DevelopUgandaStatusPolicy.segmentDurationMs(a)
                if(limit==null)button("Confirm segment duration"){DevelopUgandaStatusPolicy.editLimit(a){if(u!=null)analyse(a,n,u)}}
                else{
                    val start=(best.ms-limit/2).coerceIn(0L,max(0L,duration-limit))
                    button("Save suggested trim   "+time47(start)+" – "+time47(min(duration,start+limit))){copy(start=start,end=min(duration,start+limit))}
                    val input=WorkflowSetup.input(a,"Segment number from 1");root.addView(input)
                    val count=(duration+limit-1)/limit
                    button("Save segment   /   "+count+" available"){
                        val i=input.text.toString().toLongOrNull()
                        if(i!=null && i in 1L..count)copy(start=(i-1)*limit,end=min(duration,i*limit))else toast(a,"Select a segment from 1 to "+count)
                    }
                }
            }
        }
        button("Save displayed image   /   PNG"){photo()}
        if(n!=4 && n!=6){
            title("Source samples   /   "+if(n==8 || n==1)"ranked by detail" else "requested times")
            for(r in if(n==8 || n==1)list.sortedByDescending{it.score}else list)button(r.summary()){choose(r)}
        }
        title(text)
        WorkflowSetup.sheet(a,name,root)
    }
}
