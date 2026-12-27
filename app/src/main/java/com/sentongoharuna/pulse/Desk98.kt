package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
import java.lang.ref.WeakReference

internal class Desk98(private val a:Activity){
    companion object{
        var open=WeakReference<Dialog>(null)
        const val REQUEST=9813
        fun folder(a:Activity,data:Intent?){
            val u=data?.data?:return
            runCatching{
                a.contentResolver.takePersistableUriPermission(u,data.flags and 3)
                Vault98.prefs(a).edit().putString("tree",u.toString()).putInt("external",1).putInt("direct",0).apply()
                Toast.makeText(a,"Companion folder saved",Toast.LENGTH_LONG).show()
            }.onFailure{Toast.makeText(a,"Choose a writable local folder",Toast.LENGTH_LONG).show()}
        }
    }
    private val p=Vault98.prefs(a)
    private val dialog=Dialog(a)
    private var tab=0
    private var page=0
    private val mint=0xff78edd3.toInt()
    private val white=0xfff2f6fc.toInt()
    private val grey=0xffb8c9db.toInt()
    private val gold=0xffffcf83.toInt()
    private fun dp(x:Int)=(x*a.resources.displayMetrics.density+.5f).toInt()
    private fun panel(fill:Int,stroke:Int=0)=GradientDrawable().apply{
        cornerRadius=dp(22).toFloat();setColor(fill)
        if(stroke!=0)setStroke(dp(1),stroke)
    }
    private fun col()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val root=col()
    private val content=col()
    private val scroll=ScrollView(a).apply{addView(content)}
    private fun row(parent:LinearLayout=content)=LinearLayout(a).also{parent.addView(it)}
    private fun note(label:String,colour:Int=grey,size:Int=14,box:LinearLayout=content)=TextView(a).apply{
        text=label;setTextColor(colour);textSize=size.toFloat();setPadding(dp(9),dp(8),dp(9),dp(7))
        box.addView(this)
    }
    private fun key(box:LinearLayout,title:String,id:String,on:Boolean=false,action:()->Unit){
        val v=Button(a).apply{
            tag="du98.$id";text=title;isAllCaps=false;textSize=14f;setTextColor(if(on)mint else white)
            setPadding(dp(6),dp(9),dp(6),dp(9));minHeight=dp(49);minimumHeight=dp(49)
            background=panel(if(on)0xb40e393c.toInt() else 0x72203042,if(on)0xff56988f.toInt() else 0xff506173.toInt())
            setOnClickListener{action()}
        }
        box.addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(4),dp(3),dp(4))})
    }
    private fun save(k:String,v:Int){p.edit().putInt(k,v).apply();draw()}
    private fun toggle(b:LinearLayout,k:String,title:String,base:Int=0){
        val x=p.getInt(k,base)
        key(b,title+"   "+if(x==1)"On" else "Off",k,x==1){save(k,1-x)}
    }
    private fun pick(b:LinearLayout,k:String,title:String,values:List<Int>,label:(Int)->String){
        val current=p.getInt(k,0)
        key(b,"$title\n"+label(current),k,current!=0){
            AlertDialog.Builder(a).setTitle(title).setSingleChoiceItems(values.map(label).toTypedArray(),values.indexOf(current)){d,i->
                d.dismiss();save(k,values[i])
            }.show()
        }
    }
    private fun job(task:()->String){
        Toast.makeText(a,"Checking files…",Toast.LENGTH_SHORT).show()
        Vault98.io.execute{
            val result=runCatching{task()}.getOrElse{it.message?:"Check available storage"}
            a.runOnUiThread{if(dialog.isShowing){draw();AlertDialog.Builder(a).setTitle("DU files").setMessage(result).setPositiveButton("Done",null).show()}}
        }
    }
    fun show(start:Int=0){
        Vault98.io.execute{
            val fixed=Vault98.recover(a)
            if(fixed>0)a.runOnUiThread{if(dialog.isShowing){
                Toast.makeText(a,"Recovered $fixed WAV files",Toast.LENGTH_LONG).show()
                if(tab==3)draw()
            }}
        }
        tab=start
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        root.background=panel(0xf109101c.toInt(),0xff45576a.toInt())
        root.setPadding(dp(11),dp(12),dp(11),dp(10))
        val h=row(root)
        h.addView(TextView(a).apply{text="DU   /   101.5\nRecording & sound";textSize=16f;setTextColor(white)
            setPadding(dp(49),0,0,0)},LinearLayout.LayoutParams(0,-2,2.55f))
        key(h,"Done","done"){dialog.dismiss()}
        root.addView(LinearLayout(a))
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        dialog.show();open=WeakReference(dialog)
        dialog.window?.apply{
            setBackgroundDrawableResource(android.R.color.transparent)
            val dm=a.resources.displayMetrics
            setLayout(minOf(dp(544),dm.widthPixels-dp(14)),(dm.heightPixels*.88).toInt())
            setDimAmount(.26f)
        }
        draw()
    }
    private fun draw(){
        val old=scroll.scrollY
        val tabs=root.getChildAt(1) as LinearLayout
        tabs.removeAllViews()
        listOf("Record","Sound","Mix","Files").forEachIndexed{i,s->key(tabs,s,"tab$i",i==tab){
            tab=i;scroll.scrollTo(0,0);draw()
        }}
        content.removeAllViews()
        when(tab){
            0->{
                note("Recording safeguards",white,19)
                row().also{toggle(it,"buffer","Buffer");toggle(it,"priority","Prioritise REC",1)}
                row().also{
                    pick(it,"pre","Cinematic pre-roll",listOf(0,3,5,10,15)){n->if(n==0)"Off" else "Up to $n s"}
                    pick(it,"segment","Recovery parts",listOf(0,5,15,30,60)){n->if(n==0)"Off" else "$n s + keyframe"}
                }
                row().also{toggle(it,"health","Live stats",1);toggle(it,"continue","Mic fallback")}
                toggle(row(),"journal","Rescue unfinished part")
                note("Requires internal recovery parts. Writes one extra temporary copy of the current part. After a crash, open Files to rebuild its readable prefix.")
                toggle(row(),"align","Align pre-roll to sound",1)
                note("Alignment can trim the armed lead-in to a matching keyframe if audio starts over 80 ms late. See Last recording for the cut.")
                note("Pre-roll   ·   Confirm Arm in Cinematic, then tap Record to keep recent frames. The limit depends on memory and keyframes. WAV copies start at Keep. Use an untimed single master.")
                note("Buffer queues up to 8 MB for busy storage. Recovery parts use extra space. Mic fallback lets Main and Live keep filming if Android changes the audio input. Check the new route.")
                note("Last recording",mint)
                note(p.getString("last98",null)?:"Record a take to measure delivery.")
            }
            1->{
                note("Microphone & copies",white,19)
                toggle(row(),"watch105","Level and phase coach",1)
                fun threshold(k:String,label:String,base:Int,values:List<Int>){
                    val now=p.getInt(k,base)
                    key(row(),"$label    $now dBFS",k){
                        AlertDialog.Builder(a).setTitle(label).setSingleChoiceItems(values.map{"$it dBFS"}.toTypedArray(),values.indexOf(now)){d,i->
                            d.dismiss();save(k,values[i])
                        }.show()
                    }
                }
                threshold("floor105","Quiet signal",-48,listOf(-60,-54,-48,-42,-36))
                threshold("ceiling105","Peak warning",-3,listOf(-12,-9,-6,-3,-1))
                key(row(),"Restore metering defaults","restore105"){
                    p.edit().remove("watch105").remove("floor105").remove("ceiling105").apply();draw()
                }
                note("Applies on the next take. Watch for low signal, uneven channels and phase cancellation. Source audio stays unchanged.")

                row().also{toggle(it,"wav","Original WAV");toggle(it,"loud","LUFS meter")}
                row().also{
                    pick(it,"safe","Safety WAV",listOf(0,6,12,18,99)){n->when(n){0->"Off";99->"Split L/R";else->"−$n dB"}}
                    pick(it,"listen","Headphones",listOf(0,5,10,20)){n->if(n==0)"Off" else "$n%"}
                }
                if(a is Cinema94 && Build.VERSION.SDK_INT>=31)toggle(row(),"packed","Request PCM24 WAV")
                note("PCM24 requires an explicit input, camera reopen and a matching 24-bit device format. Check the report. Split L/R saves both stereo feeds at 16-bit. Set a lower right gain on your receiver before recording.")
                note("Standard WAVs use the 16-bit recorder input. A safety copy cannot undo mic clipping. Monitor at low volume. Android can reroute playback when headphones disconnect. Bluetooth adds delay.")
                val devices=runCatching{Vault98.inputs(a)}.getOrDefault(emptyList())
                val selected=p.getString("input98",null)
                fun label(d:android.media.AudioDeviceInfo)=Review32.type(d.type)+"  ·  "+d.productName
                val now=devices.firstOrNull{Vault98.inputKey(it)==selected}
                key(row(),"Preferred input\n"+(now?.let{label(it)}?:if(selected==null)"System" else "Missing · system fallback"),"route",now!=null){
                    val labels=listOf("System")+devices.map{label(it)}
                    AlertDialog.Builder(a).setTitle("Input on next camera open").setItems(labels.toTypedArray()){_,i->
                        p.edit().putString("input98",devices.getOrNull(i-1)?.let{Vault98.inputKey(it)}).apply()
                        draw()
                    }.show()
                }
                note("Reopen the camera after changing input. A mode-specific microphone takes priority. Verify the actual route when recording.")
                key(row(),"Test connected microphones","input"){InputProbe35.choose(a as androidx.activity.ComponentActivity)}
                key(row(),"Measure headphone round trip","loop"){Loop9811.ask(a as androidx.activity.ComponentActivity)}
                p.getString("loopReport",null)?.let{note(it)}
                p.getString("probe98",null)?.let{note(it)}
                note("Linear timecode",mint)
                row().also{
                    pick(it,"ltc","LTC source",listOf(0,2398,24,25,2997,2998,30),Ltc98::title)
                    pick(it,"tcChannel","Channel",listOf(0,1)){n->if(n==0)"Left / mono" else "Right"}
                }
                note("Forward LTC including 29.97 drop-frame at 16 kHz or above. First lock is stored in the session report. The source signal is audible on the original. Monitoring is disabled for LTC.")
            }
            2->{
                note("Restoration mix",white,19)
                key(row(),if(p.getInt("mix",0)==0)"Enable processed WAV" else "Processed WAV   ·   On","mix",p.getInt("mix",0)==1){save("mix",1-p.getInt("mix",0))}
                row().also{for(k in listOf("left","right"))pick(it,k,k.replaceFirstChar{it.uppercase()}+" gain",(-18..12 step 3).toList()){n->"$n dB"}}
                pick(row(),"matrix","Stereo channels",(0..4).toList()){listOf("Original","Swap","Dual mono","Left to both","Right to both")[it]}
                row().also{
                    pick(it,"hum","Hum notch",listOf(0,50,60)){n->if(n==0)"Off" else "$n Hz"}
                    pick(it,"wind","Wind filter",listOf(0,70,100,150)){n->if(n==0)"Off" else "$n Hz"}
                }
                row().also{toggle(it,"voice","Clarity");toggle(it,"ess","De-ess")}
                row().also{toggle(it,"comp","Compressor");toggle(it,"limit","Limiter")}
                note("Enable processed WAV to hear this mix. De-essing needs 16 kHz or higher. The original video audio stays unchanged. Mono uses left gain.")
            }
            else->files()
        }
        note("Changes apply to future takes. Recording files stay private unless you select a folder or share a copy.")
        key(row(),"Restore DU defaults","reset"){
            AlertDialog.Builder(a).setTitle("Reset recording and sound settings?").setMessage("Saved files stay in place.")
                .setNegativeButton("Cancel",null).setPositiveButton("Reset"){_,_->p.edit().clear().apply();draw()}.show()
        }
        scroll.post{scroll.scrollTo(0,old)}
    }
    private fun files(){
        val tree=p.getString("tree",null)
        val external=tree!=null&&p.getInt("external",0)==1
        note("Companion storage",white,19)
        if(Build.VERSION.SDK_INT>=26 && a is Cinema94){
            key(row(),"Choose USB or local folder","folder"){
                runCatching{a.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(67),REQUEST)}
                    .onSuccess{dialog.dismiss()}.onFailure{Toast.makeText(a,"No folder picker",Toast.LENGTH_LONG).show()}
            }
        }else note("Choose a USB folder from Cinematic on Android 8+.")
        val direct=Drive9811.enabled(a)
        if(a is Cinema94 && (tree!=null||direct)){
            key(row(),if(direct)"Drive only   ·   On" else "Drive only   ·   Off","direct",direct){
                if(direct)save("direct",0) else AlertDialog.Builder(a).setTitle("Keep the only master on the drive?")
                    .setMessage("Cinematic single takes only. No phone video or recovery parts. Removing the drive can lose the whole take. Optional WAVs and reports stay on the phone.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Drive only"){_,_->save("direct",1)}.show()
            }
        }
        if(tree!=null)toggle(row(),"external","Companion parts on drive")
        if(direct)note("Cinematic → drive only. Turn off pre-roll, paired recording and automatic restart. Companion parts apply to other modes.",gold)
        else note(if(external)"MP4 parts go to ${Uri.parse(tree).lastPathSegment}. Default part length 30 s. The master stays on the phone. A failed external copy can lose the current part." else "Internal storage   ·   WAV and recovery files")
        p.getString("driveReport",null)?.let{note(it)}
        p.getString("driveUri",null)?.let{uri->key(row(),"Open last verified drive video","driveView"){
            runCatching{a.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri),"video/mp4").addFlags(1))}
                .onFailure{Toast.makeText(a,"Reconnect drive or open Files",Toast.LENGTH_LONG).show()}
        }}
        key(row(),"Test speed   ·   96 MiB","speed"){job{
            val r=Files98.test(a,if(external||direct)tree else null);Vault98.note(a,"speed98",r);r
        }}
        note(p.getString("speed98","Short write test. Verify sustained speed before long recordings.")!!)
        note(p.getString("parts98","Private recordings")!!,mint)
        val all=Vault98.dir(a).listFiles().orEmpty().filter{it.extension!="partial"}.sortedByDescending{it.lastModified()}
        val parts=all.filter{it.name.contains("_part")&&it.extension=="mp4"}.groupBy{it.name.substringBefore("_part")}
        for((id,group)in parts.entries.take(8))if(group.size>1)key(row(),"Rebuild ${group.size} parts   ·   "+id.takeLast(9),"rebuild$id"){job{
            "Saved "+Files98.join(a,group).name+"\nReview cuts at keyframes."
        }}
        if(all.isEmpty())note("Your sound copies and recovery parts will appear here.")
        if(page>0 && page*20>=all.size)page=0
        if(all.size>20)row().also{b->
            if(page>0)key(b,"Previous","prev"){page--;draw()}
            if(all.size>(page+1)*20)key(b,"Next","next"){page++;draw()}
        }
        all.drop(page*20).take(20).forEachIndexed{i,f->
            if(f.extension=="duj"){
                if(f !in Vault98.writing) {
                    key(row(),"Rescue unfinished part   ·   "+f.name,"rescue$i"){job{Journal9811.recover(a,f)}}
                    key(row(),"Delete rescue journal","deleteJournal$i"){
                        AlertDialog.Builder(a).setTitle("Delete ${f.name}?").setMessage("Only delete after verifying playback of your recovered file.")
                            .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->job{check(f !in Vault98.writing && f.delete());"Deleted journal"}}.show()
                    }
                }else note("Protecting current part")
            }else if(f.name.endsWith(".part")){
                if(f.name.endsWith(".wav.part") && f !in Vault98.writing && System.currentTimeMillis()-f.lastModified()>60_000)
                    key(row(),"Repair   "+f.name,"repair$i"){job{Vault98.seal(f);"WAV closed"}}
                else note("Writing or incomplete   ·   "+f.name,gold)
            }else key(row(),f.name+"   ·   "+f.length()/1024+" KiB","file$i"){
                val uri=FileProvider.getUriForFile(a,a.packageName+".camera.report",f)
                val mime=when(f.extension){"wav"->"audio/wav";"mp4"->"video/mp4";else->"text/plain"}
                val share=Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                AlertDialog.Builder(a).setTitle(f.name).setItems(arrayOf("Open","Share a copy","Delete this copy")){_,which->
                    when(which){
                        0->runCatching{a.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}
                            .onFailure{Toast.makeText(a,"No viewer available",Toast.LENGTH_SHORT).show()}
                        1->a.startActivity(Intent.createChooser(share,"Share a copy"))
                        else->AlertDialog.Builder(a).setTitle("Delete ${f.name}?").setMessage("This cannot be undone.")
                            .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->job{check(f.delete());"Deleted ${f.name}"}}.show()
                    }
                }.show()
            }
        }
    }
}
