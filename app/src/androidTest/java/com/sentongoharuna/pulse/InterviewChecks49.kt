package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.inspector.WindowInspector
import java.io.File
import org.json.JSONObject

/** No saved-video picker, direct export call or artificial measurement. The AVD camera
 * is fed a looping interview, just as if a moving guest sat in front of the sensor. */
internal fun checkStop49(test:Instrumentation,app:Context,lens51:String)=with(GuideChecks(test,app)){
    isolated{
        val dir=File(app.filesDir,"stop49").apply{mkdirs()}
        fun log(s:String){File(dir,"record.txt").appendText(SystemClock.elapsedRealtime().toString()+"  "+s+"\n");android.util.Log.i("DU49",s)}
        fun shot(name:String){
            test.uiAutomation.takeScreenshot()?.let{image->
                File(dir,name+".png").outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
                image.recycle()
            }
        }
        size("1080x1920")
        val cam=start(DevelopUgandaInterviewCameraActivity::class.java){
            putExtra(ModeManager.PAGE,DevelopUgandaCameraPage.INTERVIEW.name)
            putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try{
            val host=cam as DevelopUgandaCameraActivity
            val state=InterviewQueue49.state(app)
            val old=state.getString("latest",null)
            val tag="finder52_Shutter"
            fun click(){ui{val btn=requireNotNull(find(tag));check(btn.isEnabled && btn.performClick())}}
            waitFor("Consent"){WindowInspector.getGlobalWindowViews().any{it.findViewById<android.widget.TextView>(android.R.id.message)?.text?.startsWith("Tell the subject")==true}}
            SystemClock.sleep(1050L)
            shot("01-Consent")
            val unavailable=lens51=="front" && !android.speech.SpeechRecognizer.isOnDeviceRecognitionAvailable(app)
            ui{
                val opt=WindowInspector.getGlobalWindowViews().mapNotNull{it.findViewWithTag<android.widget.CheckBox>("transcript_consent51")}.first()
                check(!opt.isChecked && opt.currentTextColor==Color.WHITE)
                if(unavailable){opt.performClick();check(opt.isChecked);log("Private transcription opted in on device without on-device recognition")}
            }
            ui{
                val button=WindowInspector.getGlobalWindowViews().mapNotNull{it.findViewById<android.widget.Button>(android.R.id.button1)}.first{it.text.toString().equals("I have permission",true)}
                check(button.performClick())
            }
            val live=ui{requireNotNull(host.readings27)}
            val plan=live.plan()
            check(live.enabled && !plan.requireTap && plan.density==3)
            check(plan.style==5 && listOf("Direct encoder","Live encoding","Channel traces","Depth contours","Auto chapters","Auto face zoom").all{plan.on(it)})
            check(Chapters50.suggest(listOf(0L to "Where?",850L to "Here."),2000).single().a0==850L)
            check(Chapters50.suggest(emptyList(),2000).isEmpty())
            check(listOf("Burn into video","Full interview board","Review master","Clean copy in Gallery","Detail zoom","Auto playback","History").all{plan.on(it)})
            check(Signal27.entries.size==56 && Signal27.entries.all{plan.on(it.name)})
            check(plan.speech51==unavailable)
            check(listOf("Crop exposure","Fine detail","Stable crops","Exposure retry","Head relative readings","Adaptive framing","Scene stabilisation","Movement strip").all{plan.on(it)})
            val draft=JSONObject().put("duration",3500).put("events",org.json.JSONArray().put(JSONObject().put("t",1200)))
            Speech51.index(draft,"Where? Here.",listOf(0L to "Where?",850L to "Here."))
            check(draft.getJSONArray("possible51").getJSONObject(0).getInt("movements")==1)
            check(draft.getJSONArray("draftLines51").getJSONObject(0).getString("text")=="Where? Here.")
            log("Consent granted · all "+Signal27.entries.size+" signals enabled by default")
            waitFor("Record button"){cam.hasWindowFocus() && find(tag)?.isEnabled==true}
            SystemClock.sleep(4600)
            if(lens51=="front"){
                ui{host.islandFlip()}
                log("Switched to front lens")
                SystemClock.sleep(6000)
            }
            shot("02-Finder")
            click();log("Pressed RECORD")
            SystemClock.sleep(2000)
            shot("03-Recording")
            waitFor("CameraX record start"){host.studioRecording() && live.rolling}
            SystemClock.sleep(7200)
            log("Private preview frames submitted during recording "+ui{live.encoded50})
            shot("03b-Live")
            ui{
                val finder=requireNotNull(find("finder52") as? Finder52)
                finder.sheet.show("Tracking")
                check(find(tag)?.isShown==true && host.studioRecording())
                live.clear52=true
                check(live.enabled && live.continuous50)
            }
            SystemClock.sleep(550)
            shot("03c-Tracking")
            ui{
                (find("finder52") as Finder52).sheet.close()
                check(live.enabled && live.continuous50 && host.studioRecording())
                live.clear52=false
            }
            val limit50=SystemClock.elapsedRealtime()+85000L
            while(ui{live.recordedMs50}<16500L && SystemClock.elapsedRealtime()<limit50){
                check(ui{live.continuous50 && host.studioRecording()}){"Unexpected segment before Stop"}
                SystemClock.sleep(300)
            }
            val ms50=ui{live.recordedMs50}
            log("CameraX continuous recording before Stop ${ms50} ms")
            check(ms50>=16500L && state.getString("latest",null)==old){"Camera began exporting before Stop"}
            click();log("Pressed STOP")
            val deadline=SystemClock.elapsedRealtime()+1800000
            var k=""
            var pct=-99
            var played=false
            while(SystemClock.elapsedRealtime()<deadline){
                val key=state.getString("latest",null)
                if(key!=null && key!=old){
                    k=key
                    val value=state.getInt(key+"percent",0)
                    if(pct!=value){
                        log("Progress $value  "+state.getString(key+"status","")+state.getString(key+"eta",""))
                        if(pct<0)shot("04-Saving")
                        pct=value
                    }
                    if(!played && state.getBoolean(key+"seen",false)){
                        played=true
                        log("Auto-open at "+value+"%")
                        shot("04b-EarlyPlayback")
                        SystemClock.sleep(2450)
                        shot("04c-Playback")
                    }
                    if(value==100 || value<0)break
                }else if(SystemClock.elapsedRealtime()>deadline-1740000)error("Stop did not schedule an export")
                SystemClock.sleep(580)
            }
            val urls=listOf("source","two","three").map{state.getString(k+it,null)}
            for((j,url)in urls.withIndex()){
                if(url!=null){
                    log("Video "+(j+1)+"   "+url)
                    app.contentResolver.openInputStream(Uri.parse(url))!!.use{src->File(dir,"Video"+(j+1)+".mp4").outputStream().use{src.copyTo(it)}}
                }
            }
            check(pct==100){state.getString(k+"status","No status").orEmpty()}
            check(null !in urls && urls.distinct().size==3)
            SystemClock.sleep(2200)
            shot("05-AutomaticPlayback")
            check(state.getBoolean(k+"seen",false)){"Playback was not dispatched"}
            val meta=JSONObject(requireNotNull(app.duSharedPreferences("interview27.takes",0).getString(urls[1]!!,null)))
            check(meta.getString("source")==urls[0] && meta.getString("review47")==urls[2])
            val doc=requireNotNull(Store47.read(app,meta))
            val board=doc.getJSONObject("burn49")
            File(dir,"samples.json").writeText(doc.toString(2))
            log("Measured board $board")
            check(doc.getJSONArray("chapters50").getJSONObject(0).getLong("t")==0L)
            log("Video path "+doc.optString("codec50","Media3 compatibility"))
            check(board.getInt("frames")>6 && board.getInt("crops")==18*board.getInt("frames"))
            check(board.getInt("checked51")>=2)
            check(board.getInt("stable51")>0)
            val summary=doc.getJSONObject("summary51")
            check(summary.getInt("measured")==board.getInt("frames"))
            check(summary.getInt("channels")>=28 && summary.getJSONArray("ranges").length()>=28)
            check(!doc.has("draftText51"))
            if(unavailable){check(doc.optString("speechStatus51")=="UNAVAILABLE");log("PASS unavailable speech did not block export")}
            check(doc.getJSONObject("audit52").getInt("decoded")>0)
            log(doc.line51())
            val csv=File(app.filesDir,"interviews27/"+meta.getString("report"))
            csv.copyTo(File(dir,"Readings.csv"),true)
            val records=csv.readLines()
            val cols=records.first().split(",")
            val rows=records.drop(1).map{it.split(",")}
            val seen=board.getJSONArray("keys")
            val keys=(0 until seen.length()).map{seen.getString(it)}.toSet()
            val measured=Signal27.entries.filter{s->rows.any{it[4+s.ordinal].toFloatOrNull()!=null}}.map{it.name}.toSet()
            check(keys==measured && measured.size>=28){"Available readings missing from the burn-in"}
            for(signal in listOf(Signal27.EYE,Signal27.GAP,Signal27.YAW)){
                val col=4+signal.ordinal
                check(rows.mapNotNull{it[col].toFloatOrNull()}.distinct().size>2){"Static "+cols[col]}
            }
            for(i in 1..3){
                val r=MediaMetadataRetriever()
                try{
                    r.setDataSource(File(dir,"Video$i.mp4").absolutePath)
                    check(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                    val duration=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
                    check(duration>=16000L){"Output unexpectedly split"}
                    log("MP4 $i duration $duration ms · audio present")
                    val sample=requireNotNull(r.readRecognitionFrame(board.getLong("inspectUs"),1080))
                    File(dir,"Decoded$i.png").outputStream().use{sample.compress(Bitmap.CompressFormat.PNG,100,it)}
                    sample.recycle()
                }finally{r.release()}
            }
            if(lens51=="gaps"){
                val first=rows.indexOfFirst{it[1].isNotEmpty()}
                val gap=rows.indices.firstOrNull{it>first && rows[it][1].isEmpty() && rows.drop(it+1).any{r->r[1].isNotEmpty()}}
                check(gap!=null && board.getInt("resumed51")>0){"Expected a tracking gap followed by reacquisition"}
                val whenUs=rows[gap][0].toLong()*1000
                val r=MediaMetadataRetriever()
                try{
                    r.setDataSource(File(dir,"Video2.mp4").absolutePath)
                    val proof=requireNotNull(r.readRecognitionFrame(whenUs,960))
                    var visible=0
                    for(y in proof.height/4 until proof.height*3/4 step 5)for(x in proof.width/4 until proof.width*3/4 step 5)
                        if(Color.green(proof.getPixel(x,y))>24)visible++
                    check(visible>100){"Original footage missing during tracking pause"}
                    File(dir,"Gap51.png").outputStream().use{proof.compress(Bitmap.CompressFormat.PNG,100,it)}
                    proof.recycle()
                }finally{r.release()}
                check(board.getInt("brightened51")>0)
                log("PASS gap retained source picture at "+whenUs+" us, exposure assisted, tracking resumed")
            }
            if(lens51=="stop"){
            fun select50(text:String){
                ui{
                    val player=WindowInspector.getGlobalWindowViews().mapNotNull{it.findViewWithTag<android.widget.VideoView>("play49")}.first()
                    val views=arrayListOf<android.view.View>()
                    player.rootView.findViewsWithText(views,text,android.view.View.FIND_VIEWS_WITH_TEXT)
                    check(views.filterIsInstance<android.widget.TextView>().first{it.text.toString()==text}.performClick())
                }
                SystemClock.sleep(3400)
                shot("Player-"+text.replace(" ",""))
                log("Selected "+text)
            }
            select50("01 Clean")
            select50("03 Review")
            select50("02 Analysis")
            }
            log("PASS Record to Stop. 3 independent MP4s. All measured channels included. Automatic playback.")
        }catch(e:Throwable){shot("Failure");log(e.stackTraceToString());throw e}
        finally{finish(cam)}
    }
}
