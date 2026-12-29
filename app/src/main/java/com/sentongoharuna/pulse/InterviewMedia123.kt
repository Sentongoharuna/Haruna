package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

internal class InterviewMedia123(private val ui:InterviewDesk121){
    private val packs=InterviewSpeech123.packs
    private val prefs=ui.live.prefs
    private var selected=packs.firstOrNull{it.slug==prefs.getString("pack123","")}?:packs.first()
    private var hd=false
    private var captionMode=0
    private var lastReview=""
    private var startNow=false
    fun auto(b:Book121){
        if(b.source.isBlank())return
        startNow=selected==packs.first() || selected.folder(ui.app).isDirectory
        ui.draw(12)
    }
    fun speech(b:Book121)=with(ui){
        val panel=card(left,"01   /   SPEECH TO TEXT")
        val pack=selected
        val download=pack!=packs.first() && !pack.folder(app).isDirectory
        val auto=prefs.getBoolean("auto123",false)
        line(panel,clock27(b.duration)+"    /    Full original",16,skin.ink,true)
        packs.chunked(2).forEach{pair->
            val r=row(panel)
            for(p in pair)action(r,p.name,"pack"+packs.indexOf(p),p==pack){
                selected=p;prefs.edit().putString("pack123",p.slug).apply();draw(12)
            }
        }
        line(panel,if(download)"First use downloads a verified model from Alpha Cephei (up to 43 MB). Your recording stays on this device."
            else "On-device recognition   /   Audio stays on this phone.",13,if(download)gold else accent)
        action(row(panel),"Auto on opening latest    "+if(auto)"ON" else "OFF","auto",auto){
            prefs.edit().putBoolean("auto123",!auto).apply();draw(12)
        }
        val identify=prefs.getBoolean("voice124",false)
        action(row(panel),"Identify speakers    "+if(identify)"ON" else "OFF","voices",identify){
            prefs.edit().putBoolean("voice124",!identify).apply();draw(12)
        }
        if(identify)line(panel,"Groups voices within this take. Short or overlapping speech may be missed. Voice samples are not saved separately.",13,gold)
        line(panel,"Auto runs when you open Latest interview with an available model. Get permission first. Check names and numbers before use.")
        val instructions=card(right,"02   /   REVIEW")
        line(instructions,"Create timed, editable excerpts from speech. You can also fill unanswered marks. Written answers and existing reels are preserved.")
        fun start(){
            instructions.removeAllViews()
            line(instructions,"02   /   OFFLINE RECOGNITION",13,accent,true)
            process123(panel,"Opening audio…",{draw(12)},{update->InterviewSpeech123.recognize(app,b,pack,identify,update)}){script->
                results(panel,instructions,b,script)
            }
        }
        action(row(panel),if(download)"Download & transcribe" else "Transcribe now","recognize",true){start()}
        if(startNow){startNow=false;start()}
    }
    private fun results(panel:LinearLayout,preview:LinearLayout,b:Book121,script:Script123)=with(ui){
        line(panel,"01   /   AUTOMATIC DRAFT",13,accent,true)
        line(panel,script.words.size.toString()+" words",26,skin.ink,true).tag="i121_recognized"
        val unsure=script.words.count{it.uncertain}
        line(panel,script.lines.size.toString()+" timed excerpts   ·   "+unsure+" lower-confidence words",14,if(unsure>0)gold else accent)
        val labels=script.words.map{it.voice}.filter{it.isNotBlank()}.distinct()
        val names=mutableMapOf<String,EditText>()
        if(prefs.getBoolean("voice124",false)){
            line(panel,"Voice groups   /   "+labels.size+" suggested",15,gold,true)
            line(panel,"Check each speaker before applying. Rename a group here or correct individual excerpts under Edit & trim. Uncertain voices stay blank.")
            for(label in labels){
                val r=row(panel)
                put(r,text(label,14,accent,true))
                val box=column()
                put(r,box,2f)
                names[label]=field(box,"Name (optional)","","voice"+names.size)
            }
        }
        fun named():Script123{
            val map=names.mapValues{it.value.text.toString().trim().take(48)}
            return Script123(script.words.map{w->w.copy(voice=map[w.voice].orEmpty().ifBlank{w.voice})})
        }
        val filled=script.fill(b)
        if(filled!=b)action(row(panel),if(b.cuts.isEmpty())"Use timed excerpts" else if(labels.isEmpty())"Fill empty answers" else "Fill missing text & speakers","fill",true){
            apply123(named().fill(b));tip("Applied to draft. Save to keep changes.")
        }
        action(row(panel),"Save separate transcript","separate",true){
            val copy=Book121(UUID.randomUUID().toString(),b.source,b.duration,System.currentTimeMillis(),named().lines)
            async(panel,"Saving privately…",{InterviewFiles121.save(app,copy)}){
                line(panel,"Saved under Takes. Open the new review to edit and export.",14,accent).tag="i121_separateSaved"
                panel.findViewWithTag<android.view.View>("i121_separate").isEnabled=false
            }
        }
        line(panel,"A separate review includes all recognized passages. Use Edit & trim to correct wording, then enable Interview text to export TXT or SRT.")
        preview.removeAllViews()
        var page=0
        fun showPage(){
            preview.removeAllViews()
            line(preview,"02   /   SOURCE TIMES      "+(page+1)+" / "+((script.lines.size+7)/8),13,accent,true)
            for(c in script.lines.drop(page*8).take(8)){
                val check=c.tags.contains("Check")
                line(preview,clock27(c.start)+"   —   "+clock27(c.end)+(if(check)"   ·   Check words" else ""),12,if(check)gold else accent)
                if(c.speaker.isNotBlank())line(preview,c.speaker,13,gold,true)
                line(preview,c.answer,16,skin.ink)
            }
            val r=row(preview)
            if(page>0)action(r,"Earlier","before"){page--;showPage()}
            if((page+1)*8<script.lines.size)action(r,"Later","after"){page++;showPage()}
        }
        showPage()
    }
    fun render(b:Book121)=with(ui){
        val clips=b.ordered()
        val panel=card(left,"01   /   RENDER HIGHLIGHTS")
        line(panel,clock27(clips.sumOf{it.length}),27,skin.ink,true)
        line(panel,clips.size.toString()+" clips   ·   AVC / SDR   ·   AAC when available")
        val choices=row(panel)
        action(choices,"720p","low",!hd){hd=false;draw(13)}
        action(choices,"1080p","high",hd){hd=true;draw(13)}
        if(lastReview!=b.id){lastReview=b.id;captionMode=0}
        val count=clips.count{it.answer.isNotBlank()}
        line(panel,"SUBTITLES    /    $count of ${clips.size} clips with text",13,accent,true)
        if(count>0){
            val choices124=row(panel)
            listOf("Off","Text","Text + speaker").forEachIndexed{i,title->
                action(choices124,title,"subtitle$i",captionMode==i,if(i==2)1.6f else 1f){captionMode=i;draw(13)}
            }
        }else captionMode=0
        val mode=captionMode
        line(panel,when(mode){
            0->"Original picture and sound. To add subtitles, transcribe or edit answers first."
            1->"Answer text will be permanently visible in this MP4. Speaker labels and notes stay private."
            else->"Answer text and speaker labels will be permanently visible. Check names before sharing."
        },13,if(mode==0)skin.ink else gold)
        if(mode>0 && count<clips.size)line(panel,"Clips without answers will play without subtitles.",13,gold)
        val cues=if(mode>0)subtitles124(clips,mode==2) else emptyList()
        val order=card(right,"02   /   REEL ORDER")
        clips.forEachIndexed{i,c->
            line(order,(i+1).toString().padStart(2,'0')+"    "+clock27(c.start)+"   →   "+clock27(c.end),13,accent,true)
            if(mode==2 && c.speaker.isNotBlank() && c.answer.isNotBlank())line(order,c.speaker,14,gold,true)
            line(order,if(mode>0)c.answer.ifBlank{"No subtitle"} else c.caption().take(100),15,skin.ink)
        }
        val quality=hd
        action(row(panel),"Create private MP4","encode",true){
            process123(panel,"Preparing clips…",{draw(13)},{update->InterviewReel123.render(app,b,quality,cues,update)}){file->
                captionMode=0
                line(panel,"MP4 ready",24,accent,true).tag="i121_ready"
                controls(panel,file,0)
                line(panel,"Reopen under Takes → Rendered highlights. The private copy stays here until deleted or app data is cleared.")
            }
        }
    }
    fun videos()=with(ui){
        val panel=card(left,"01   /   PRIVATE HIGHLIGHTS")
        line(panel,"Only completed renders appear here. Gallery and shared copies survive deletion of the private MP4.")
        async(panel,"Looking for videos…",{InterviewReel123.list(app)}){files->
            if(files.isEmpty())line(panel,"Add clips in Answers and choose Render highlights on the Reel tab.")
            files.forEachIndexed{i,f->
                val item=card(if(i%2==0)right else left,"MP4   /   "+(i+1))
                controls(item,f,i)
                action(row(item),"Delete private MP4","deleteMovie$i"){
                    AlertDialog.Builder(a).setTitle("Delete this private MP4?").setMessage("The source and saved reviews stay on this device.")
                        .setPositiveButton("Delete"){_,_->if(f.delete())draw(14) else tip("Could not delete this file")}
                        .setNegativeButton("Cancel",null).show()
                }
            }
        }
    }
    private fun controls(panel:LinearLayout,file:File,i:Int)=with(ui){
        line(panel,DateFormat.format("dd MMM yyyy   HH:mm:ss",file.lastModified()).toString()+"    /    %.2f MB".format(java.util.Locale.US,file.length()/1e6),14,skin.ink,true)
        val r=row(panel)
        action(r,"Play","movie$i",true){
            val video=VideoView(a).apply{tag="i121_preview"}
            val view=AlertDialog.Builder(a).setView(video).setPositiveButton("Close",null).create()
            view.setOnDismissListener{video.stopPlayback()}
            view.show()
            video.setMediaController(MediaController(a).apply{setAnchorView(video)})
            video.setOnErrorListener{_,_,_->view.dismiss();tip("Could not play this reel");true}
            video.setVideoURI(Uri.fromFile(file));video.start()
        }
        if(Build.VERSION.SDK_INT>=29)action(r,"Gallery","gallery$i"){
            async(panel,"Saving copy…",{InterviewReel123.gallery(app,file)}){
                line(panel,"Saved to Movies / DU Interviews",14,accent).tag="i121_published"
            }
        }
        action(r,"Share","share$i"){
            runCatching{
                val uri=FileProvider.getUriForFile(a,a.packageName+".camera.report",file)
                val send=Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM,uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                a.startActivity(Intent.createChooser(send,"Share highlight video"))
            }.onFailure{tip("Video sharing unavailable")}
        }
    }
}
