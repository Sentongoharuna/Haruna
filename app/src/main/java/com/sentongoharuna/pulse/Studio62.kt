package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.util.concurrent.Executors

/** Export only named interface options. Never serialise media, sources, app notifications or credentials. */
internal class Studio62(private val a:Activity,private val changed:()->Unit){
    private val prefs=WorkflowSetup.prefs(a)
    private fun say(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun key(cam:Cam19)="layouts62.$cam."
    private fun mappings(cam:Cam19):Map<String,Int>{
        val entries=linkedMapOf<String,Int>()
        for(k in listOf("AF","LUT","Mode","Monitor","Q")){
            for((t,n)in mapOf("width" to 3,"height" to 3,"font" to 3,"radius" to 3,"time" to 6,"opacity" to 6))
                entries["edge62.$cam.$k.$t"]=n

        }
        entries["edge62.$cam.Lens.place"]=4
        entries["edge62.$cam.Lens.size"]=2
        entries["edge62.$cam.Lens.time"]=6
        for(shape in listOf("wideP","wideL","coverP","coverL"))entries["edge62.$cam.$shape.Lens.xy"]=100020000
        entries["edge62.$cam.duration"]=900
        entries["edge62.$cam.close"]=5
        entries["edge62.$cam.speed"]=4
        val f=Field58.pref(cam)
        entries[f+"pro59Fold"]=FoldDock63.choices.lastIndex
        entries[f+"pro59Mono"]=-1
        for(k in listOf("pro59Place","pro59Quick"))entries[f+k]=if(k=="pro59Quick")3 else 2
        for(k in listOf("pro59Size","pro59Icon","pro59Labels","pro59Ink","pro59Active","pro59Release","pro59Diameter","pro59Home","crop62","pro59Surface","pace61","colour","first62"))
            entries[f+k]=when(k){"colour","first62"->5;"crop62","pro59Surface"->3;else->2}
        for(k in listOf("guide62","island61","scan61","beacon61","rotate61","source61","pulse61","signals61","colour61","pro59Alert","pro59Trim","pro59Short","pro59Edge","pro59Sections","pro59Jumps"))
            entries[f+k]=-1
        for(i in 0..5)entries[f+"master62_$i"]=-1
        for(i in 0..9)for((k,n)in mapOf("motion" to 3,"ink" to 11,"density" to 3,"period" to 5,"rotate" to -1,"pulse" to -1,"dots" to -1,"spectrum" to 3))
            entries[f+"w62_"+i+"_"+k]=n
        return entries
    }
    private fun capture(cam:Cam19):JSONObject{
        val o=JSONObject()
        val all=prefs.all
        for(k in mappings(cam).keys)if(all.containsKey(k))o.put(k,all[k])
        return o
    }
    private fun apply(cam:Cam19,o:JSONObject){
        val keys=mappings(cam)
        val edit=prefs.edit()
        for(k in keys.keys)edit.remove(k)
        for(k in o.keys()){
            val n=requireNotNull(keys[k])
            val v=o.get(k)
            when{
                n<0 && v is Boolean->edit.putBoolean(k,v)
                n>=0 && v is Int && v in 0..n->edit.putInt(k,v)
                else->error("Unsupported setting")
            }
        }
        edit.apply();Panel58.refresh(a);changed();say("Applied to "+Field58.names[cam.ordinal])
    }
    private fun name(cam:Cam19,save:(String)->Unit){
        val input=EditText(a).apply{hint="Layout name";isSingleLine=true}
        AlertDialog.Builder(a).setTitle("Name this layout").setView(input).setNegativeButton("Cancel",null)
            .setPositiveButton("Save"){_,_->
                val label=input.text.toString().trim().take(42)
                if(label.isBlank() || prefs.contains(key(cam)+label))say("Choose a new layout name") else save(label)
            }.show()
    }
    private fun pick(code:Int){
        val intent=Intent(if(code==621)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(if(code<=622)"application/json" else "video/*")
        if(code==621)intent.putExtra(Intent.EXTRA_TITLE,"DU-Camera-63-Layout.json")
        runCatching{a.startActivityForResult(intent,code)}.onFailure{say("Document picker unavailable")}
    }
    fun layouts(cam:Cam19){
        val body=WorkflowSetup.column(a)
        val sheet=WorkflowSetup.sheet(a,Field58.names[cam.ordinal]+"   /   Layouts",body)
        fun add(title:String,k:String,run:()->Unit){
            body.addView(WorkflowSetup.button(a,title,"layout62_$k"){sheet.dismiss();run()},LinearLayout.LayoutParams(-1,-2))
        }
        val base=key(cam)
        add("Save current layout","save"){name(cam){prefs.edit().putString(base+it,capture(cam).toString()).apply();layouts(cam)}}
        for((i,key)in prefs.all.keys.filter{it.startsWith(base)}.sorted().withIndex()){
            val label=key.removePrefix(base)
            add(label+"   ›","saved$i"){
                val value=prefs.getString(key,"{}")?:"{}"
                AlertDialog.Builder(a).setTitle(label).setItems(arrayOf("Restore","Duplicate","Rename")){_,which->
                    if(which==0)apply(cam,JSONObject(value))
                    else name(cam){n->
                        val e=prefs.edit().putString(base+n,value)
                        if(which==2)e.remove(key)
                        e.apply();layouts(cam)
                    }
                }.show()
            }
        }
        add("Export current layout","export"){pick(621)}
        add("Import layout for this camera","import"){pick(622)}
        for((i,title)in listOf("Clean view","One hand","Studio","Factory defaults").withIndex()){
            add("Preset    /    "+title,"preset$i"){
                val o=JSONObject()
                if(i!=3)for(k in listOf("AF","LUT","Mode","Monitor","Q")){
                    o.put("edge62.$cam.$k.time",listOf(2,4,6)[i])
                    o.put("edge62.$cam.$k.opacity",0)
                    o.put("edge62.$cam.Lens.time",listOf(2,4,6)[i])
                    if(i==1){
                        o.put("edge62.$cam.Lens.place",3)
                        o.put(Field58.pref(cam)+"pro59Fold",2)
                    }
                }
                apply(cam,o)
            }
        }
    }
    private var first:Uri?=null
    fun compare(){say("Select take A");pick(623)}
    fun document(code:Int,uri:Uri,cam:Cam19){
        if(code==623){first=uri;say("Select take B");pick(624);return}
        if(code==624){val left=first;if(left==null)compare() else pair(left,uri);return}
        if(code!=621 && code!=622)return
        val output=JSONObject().put("format","DU62-layout").put("camera",cam.name).put("controls",capture(cam))
        Thread{
            val result=runCatching{
                if(code==621){
                    requireNotNull(a.contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use{it.write(output.toString(2))}
                    null
                }else{
                    val raw=requireNotNull(a.contentResolver.openInputStream(uri)).bufferedReader().use{reader->
                        val buf=CharArray(32769)
                        var length=0
                        while(length<buf.size){
                            val n=reader.read(buf,length,buf.size-length)
                            if(n<=0)break
                            length+=n
                        }
                        require(length<buf.size)
                        String(buf,0,length)
                    }
                    val doc=JSONObject(raw)
                    require(doc.getString("format")=="DU62-layout" && doc.getString("camera")==cam.name)
                    doc.getJSONObject("controls")
                }
            }
            a.runOnUiThread{
                if(!a.isDestroyed && !a.isFinishing)runCatching{
                    val imports=result.getOrThrow()
                    if(imports==null)say("Layout exported") else apply(cam,imports)
                }.onFailure{say("Check the file and camera name")}
            }
        }.start()
    }
    private fun pair(left:Uri,right:Uri){
        val root=WorkflowSetup.column(a)
        val strip=LinearLayout(a)
        val images=List(2){
            val cell=FrameLayout(a).apply{clipChildren=true;setBackgroundColor(Color.BLACK)}
            strip.addView(cell,LinearLayout.LayoutParams(0,a.px15(205),1f))
            ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER;cell.addView(this,FrameLayout.LayoutParams(-1,-1))}
        }
        root.addView(strip)
        val info=TextView(a).apply{setTextColor(Color.WHITE);text="Opening takes…";gravity=Gravity.CENTER}
        val seek=SeekBar(a).apply{max=1000;isEnabled=false}
        root.addView(info);root.addView(seek)
        val io=Executors.newSingleThreadExecutor()
        val readers=List(2){MediaMetadataRetriever()}
        val sheet=WorkflowSetup.sheet(a,"Take A     /     Take B",root)
        var duration=0L;var step=33L;var position=0L;var meta=""
        val ticket=java.util.concurrent.atomic.AtomicInteger()
        fun render(t:Long){
            if(duration<=0 || io.isShutdown)return
            position=t.coerceIn(0L,duration-1L)
            seek.progress=(position*1000/duration).toInt()
            val ms=position
            val id=ticket.incrementAndGet()
            io.execute{
                if(id!=ticket.get())return@execute
                val frames=readers.map{r->runCatching{
                    if(android.os.Build.VERSION.SDK_INT>=27)r.getScaledFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST,1024,1024)
                    else r.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST)
                }.getOrNull()}
                a.runOnUiThread{
                    if(id!=ticket.get() || !sheet.isShowing)return@runOnUiThread
                    frames.forEachIndexed{i,b->images[i].setImageBitmap(b)}
                    info.text=meta+"\n"+ms+" ms  ·  "+if(frames.any{it==null})"Frame missing" else "Nearest frames"
                }
            }
        }
        io.execute{
            runCatching{
                val lines=readers.mapIndexed{i,r->
                    r.setDataSource(a,if(i==0)left else right)
                    fun read(k:Int)=r.extractMetadata(k)?:"—"
                    val length=read(MediaMetadataRetriever.METADATA_KEY_DURATION).toLong()
                    require(length>0)
                    duration=if(i==0)length else minOf(length,duration)
                    val fps=read(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE).toFloatOrNull()
                    if(i==0 && fps!=null && fps>0)step=(1000/fps).toLong().coerceAtLeast(1)
                    (if(i==0)"A    " else "B    ")+read(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)+" × "+
                        read(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)+"   ·   "+
                        (read(MediaMetadataRetriever.METADATA_KEY_BITRATE).toLongOrNull()?.div(1000)?.toString()?:"—")+" kb/s"
                }
                a.runOnUiThread{if(sheet.isShowing){meta=lines.joinToString("\n");seek.isEnabled=true;render(0)}}
            }.onFailure{a.runOnUiThread{info.text="Unable to read both videos"}}
        }
        seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(v:SeekBar,i:Int,user:Boolean){if(user)render(duration*i/1000)}
            override fun onStartTrackingTouch(v:SeekBar){}
            override fun onStopTrackingTouch(v:SeekBar){}
        })
        var zoom=1
        val row=LinearLayout(a)
        for((i,title)in listOf("‹ Step","Zoom","Step ›").withIndex()){
            row.addView(WorkflowSetup.button(a,title,"compare62_$i"){
                if(i==1){
                    zoom=if(zoom==4)1 else zoom*2
                    images.forEach{v->v.scaleX=zoom.toFloat();v.scaleY=zoom.toFloat()}
                }else if(seek.isEnabled)render(position+if(i==0)-step else step)
            },LinearLayout.LayoutParams(0,-2,1f))
        }
        root.addView(row)
        sheet.setOnDismissListener{
            ticket.incrementAndGet()
            io.execute{readers.forEach{runCatching{it.release()}}}
            io.shutdown()
        }
    }
}
