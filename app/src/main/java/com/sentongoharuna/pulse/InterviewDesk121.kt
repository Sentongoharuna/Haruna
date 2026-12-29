package com.sentongoharuna.pulse

import android.app.*
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.util.concurrent.Future
import kotlin.math.*

/** The desk owns no camera or microphone. All decisions are offsets into existing originals. */
internal class InterviewDesk121(internal val live:InterviewLive27){
    internal val a=live.host
    internal val app=a.applicationContext
    internal val skin=InterfaceSkin.active(a).forCamera()
    internal val accent=0xff34e6bf.toInt()
    internal val gold=0xffffbd26.toInt()
    private val production by lazy{InterviewProduction122(this)}
    private val media by lazy{InterviewMedia123(this)}
    private var large=live.prefs.getBoolean("large122",false)
    private val dim get()=if(large)Color.WHITE else 0xffb4c5d9.toInt()
    private val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
    private val root=column()
    internal val header=column()
    private val scroll=ScrollView(a)
    private val body=column()
    private val wide=a.resources.configuration.screenWidthDp>=650
    internal var left=body
    internal var right=body
    private var book:Book121?=null
    private var saved:Book121?=null
    private var page=0
    private var selected=""
    private var query=""
    private var onlyStars=false
    private var chunk=0
    private var words=false
    private var notes=false
    private var all=false
    private var job:Future<*>?=null
    private var serial=0
    private var player:VideoView?=null
    private var lastTab=1
    internal fun dp(x:Int)=a.px15(x)
    internal fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    internal fun row(box:LinearLayout)=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL;box.addView(this,-1,-2)}
    internal fun put(row:LinearLayout,v:View,w:Float=1f){
        row.addView(v,LinearLayout.LayoutParams(0,-2,w).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    }
    internal fun text(s:String,size:Int,color:Int,bold:Boolean=false)=TextView(a).apply{
        text=s;textSize=size*skin.size/100f*(if(large)1.18f else 1f);typeface=skin.font(bold);setTextColor(color)
        setPadding(dp(7),dp(5),dp(7),dp(5))
    }
    internal fun line(box:LinearLayout,s:String,size:Int=13,color:Int=dim,bold:Boolean=false)=
        text(s,size,color,bold).also{box.addView(it,-1,-2)}
    internal fun card(box:LinearLayout,title:String)=column().apply{
        background=a.plate15(skin.panel,skin.border,skin.corners);setPadding(dp(6),dp(6),dp(6),dp(7))
        box.addView(this,LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(3),dp(4),dp(3),dp(5))})
        line(this,title,13,accent,true)
    }
    internal fun action(row:LinearLayout,name:String,key:String,active:Boolean=false,w:Float=1f,fn:()->Unit){
        val v=text(name,13,if(active)accent else skin.ink,true).apply{
            tag="i121_"+key;isSelected=active;gravity=Gravity.CENTER;minHeight=dp(44)
            background=a.plate15(if(active)0x1b00dbbb else 0x181b3448,if(active)accent else skin.border,12)
            setOnClickListener{fn()}
        }
        put(row,v,w)
    }
    internal fun field(box:LinearLayout,h:String,s:String,key:String,numeric:Boolean=false)=EditText(a).apply{
        hint=h;setText(s);tag="i121_"+key;setTextColor(skin.ink);setHintTextColor(dim);textSize=if(large)18f else 15f
        background=a.plate15(0x25000000,skin.border,10);minHeight=dp(46);maxLines=5
        if(numeric)inputType=android.text.InputType.TYPE_CLASS_NUMBER
        setPadding(dp(10),dp(8),dp(10),dp(8))
        box.addView(this,LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    internal fun tip(msg:String)=Toast.makeText(a,msg,Toast.LENGTH_SHORT).show()
    internal fun blocked()=live.rolling || InterviewMaster116.capturing || a.studioRecording()
    private fun stop(){
        serial++
        job?.cancel(true);job=null
        player?.stopPlayback();player=null
    }
    internal fun <T> async(box:LinearLayout,label:String,work:()->T,done:(T)->Unit){
        if(blocked()){tip("Review after Stop");return}
        if(job?.isDone==false){tip("Please wait for the current task");return}
        val token=serial
        val progress=line(box,label)
        job=Review119.executor.submit{
            val result=runCatching{work()}
            root.post{
                if(serial==token && dialog.isShowing && !blocked()){
                    job=null
                    result.onSuccess{box.removeView(progress);done(it)}
                        .onFailure{progress.text=if(it.message?.let{msg->listOf("Overlapping","No answers","Enable interview").any{prefix->msg.startsWith(prefix)}}==true)it.message else "Could not complete this step. Check the original and free space."}
                }
            }
        }
    }
    internal fun <T> process123(box:LinearLayout,label:String,cancel:()->Unit,task:((String)->Unit)->T,done:(T)->Unit){
        if(blocked() || job?.isDone==false)return
        val token=serial
        box.removeAllViews()
        val status=line(box,label,17,accent,true).apply{tag="i121_work"}
        val hint=line(box,"Stay on this page. Back cancels unfinished work. The original stays unchanged.")
        action(row(box),"Cancel","cancelWork"){cancel()}
        job=Review119.executor.submit{
            val result=runCatching{task{msg->
                root.post{if(token==serial && job!=null)status.text=msg}
            }}
            root.post{
                if(token==serial && dialog.isShowing){
                    job=null
                    if(blocked()){status.text="Stopped for recording";return@post}
                    result.onSuccess{box.removeAllViews();done(it)}.onFailure{e->
                        val reason=e.message.orEmpty()
                        status.text=if(listOf("No speech","No decodable","Audio format","Free ","Speech model","Trim each").any{reason.startsWith(it)})reason
                            else if(e is java.net.UnknownHostException || e is java.net.SocketTimeoutException)"Model download interrupted. Check your connection."
                            else "Could not complete this job. Check the source, codec support and free space."
                        status.setTextColor(gold);status.tag="i121_problem"
                        hint.text="Choose Cancel to change settings or retry."
                    }
                }
            }
        }
    }
    internal fun apply123(updated:Book121){
        book=updated;query="";onlyStars=false;chunk=0;selected=updated.cuts.firstOrNull()?.id.orEmpty()
        draw(1)
    }
    private fun leave(next:()->Unit){
        if(book==saved){next();return}
        AlertDialog.Builder(a).setTitle("Discard unsaved edits?").setMessage("Your original stays intact.")
            .setNegativeButton("Keep editing",null).setPositiveButton("Discard"){_,_->next()}.show()
    }
    fun show(initial:Int=0){
        if(blocked()){tip("Review after Stop");return}
        root.background=a.plate15(skin.page,skin.border,skin.corners)
        root.setPadding(dp(7),dp(8),dp(7),dp(8));root.addView(header,-1,-2)
        scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root);dialog.setCanceledOnTouchOutside(false)
        dialog.setOnKeyListener{_,key,event->
            if(key!=KeyEvent.KEYCODE_BACK)false else{
                if(event.action==KeyEvent.ACTION_UP){
                    exitPage()
                }
                true
            }
        }
        dialog.window?.apply{setGravity(Gravity.BOTTOM);setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))}
        dialog.setOnDismissListener{stop()}
        draw(initial)
        dialog.show()
        val metrics=a.resources.displayMetrics
        dialog.window?.setLayout(min(metrics.widthPixels-dp(10),dp(1050)),(metrics.heightPixels*.9f).toInt())
    }
    private fun exitPage(){
        when(page){
            10->draw(7)
            in 6..9->production.leave{dialog.dismiss()}
            4,5,11,12,13->draw(lastTab)
            14->draw(0)
            else->leave{dialog.dismiss()}
        }
    }
    private fun frame(n:Int){
        stop();page=n;header.removeAllViews();body.removeAllViews()
        val top=row(header)
        LiveCoach.placeInHeader(a,dialog.window,top)
        put(top,text(if(n in 6..10)"Production" else if(n==0)"Interview review" else "Review   /   "+if(book==saved)"Saved" else "Draft",17,skin.ink,true),2.8f)
        if(n in 1..3)action(top,"Save","save",book!=saved){
            val b=book?:return@action
            async(header,"Saving privately…",{InterviewFiles121.save(app,b)}){saved=b;draw(n);tip("Saved on this device")}
        }
        action(top,if(n==4 || n==5 || n>=10)"Back" else "Done","done"){
            exitPage()
        }
        if(n in 1..3){
            lastTab=n
            val tabs=row(header)
            action(tabs,"Takes","library"){leave{book=null;saved=null;draw(0)}}
            listOf("Answers","Reel","Export").forEachIndexed{i,s->action(tabs,s,"tab"+(i+1),n==i+1){draw(i+1)}}
        }
        if(n in 6..10)production.header(n)
        left=body;right=body
        if(wide){
            val pair=row(body);pair.gravity=Gravity.TOP
            left=column();right=column();put(pair,left);put(pair,right)
        }
        scroll.post{scroll.scrollTo(0,0)}
    }
    internal fun draw(n:Int){
        frame(n)
        if(n in 6..10){production.display(n);return}
        if(n==0){library();return}
        if(n==14){media.videos();return}
        val b=requireNotNull(book)
        when(n){1->answers(b);2->reel(b);3->export(b);11->quality(b);12->media.speech(b);13->media.render(b)}
    }
    private fun enter(b:Book121,persisted:Boolean){
        book=b;saved=if(persisted)b else null;selected=b.cuts.firstOrNull()?.id.orEmpty()
        query="";chunk=0;onlyStars=false;words=false;notes=false;all=b.reel.isEmpty()
        draw(1)
    }
    private fun library(){
        val b=card(left,"01   /   OPEN ORIGINAL")
        action(row(b),"Large type & contrast  "+if(large)"ON" else "OFF","large",large){
            large=!large;live.prefs.edit().putBoolean("large122",large).apply();draw(0)
        }
        val state=InterviewMaster116.state(a)
        val id=state.getString("latest",null)
        val source=state.getString("source",null)
        if(source!=null && id!=null){
            action(row(b),"Latest interview","latest",true){
                async(b,"Reading original…",{
                    InterviewFiles121.open(app,source,Review119.load(app,id))
                }){
                        enter(it,false)
                        if(live.prefs.getBoolean("auto123",false))media.auto(it)
                    }
            }
        }else line(b,"Record an interview first or reopen a saved review.")
        action(row(b),"Rendered highlights   /   MP4","videos"){draw(14)}
        line(b,"Use the latest Q / A marks or add excerpts manually. Only review footage you have permission to use.")
        val list=card(right,"02   /   SAVED REVIEWS")
        val archive=card(left,"03   /   ANNOTATED TAKES")
        async(list,"Loading…",{
            val reports=app.duSharedPreferences("interview27.takes",0).all
                .filterKeys{it!="last"}.values.mapNotNull{runCatching{JSONObject(it.toString())}.getOrNull()}
                .sortedByDescending{it.optLong("time")}
            InterviewFiles121.library(app) to reports
        }){(savedBooks,reports)->
            fun date(t:Long)=android.text.format.DateFormat.format("dd MMM yyyy   HH:mm:ss",t).toString()
            if(savedBooks.isEmpty())line(list,"Tap Save to keep a private review. It stays on this phone, separate from your originals and reports.")
            savedBooks.forEachIndexed{i,item->
                val r=row(list)
                action(r,date(item.created)+"\n"+item.cuts.size+" excerpts    /    "+item.reel.size+" in reel","saved$i",false,3f){enter(item,true)}
                action(r,"Delete","delete$i"){
                    AlertDialog.Builder(a).setTitle("Delete this private review?").setMessage("Keeps the original and any previously exported copies.")
                        .setPositiveButton("Delete"){_,_->async(list,"Deleting…",{InterviewFiles121.erase(app,item.id)}){draw(0)}}
                        .setNegativeButton("Cancel",null).show()
                }
            }
            if(reports.isEmpty())line(archive,"Annotated interviews with a local report appear here.")
            reports.forEachIndexed{i,meta->
                action(row(archive),date(meta.optLong("time")),"import$i"){
                    async(archive,"Opening report…",{
                        InterviewFiles121.open(app,meta.getString("source"),Store47.read(app,meta)?.turns47().orEmpty())
                    }){enter(it,false)}
                }
            }
        }
    }
    private fun timeline(box:LinearLayout,b:Book121,focus:Cut121?){
        val bar=object:View(a){
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas:Canvas){
                val w=width.toFloat()
                val d=dp(1).toFloat()
                fun at(t:Long)=w*t/b.duration
                paint.color=0xff0a1422.toInt()
                canvas.drawRoundRect(0f,0f,w,height.toFloat(),d*8,d*8,paint)
                repeat(61){
                    paint.color=if(it%5==0)0xff859aa9.toInt() else 0xff415463.toInt()
                    val x=it*w/60
                    canvas.drawRect(x,5*d,x+d*.6f,(if(it%5==0)14 else 9)*d,paint)
                }
                for(c in b.cuts){
                    paint.color=0xff58769c.toInt()
                    c.lead?.let{q->canvas.drawRect(at(q),17*d,at(min(q+(c.questionMs?:0),b.duration)),22*d,paint)}
                    paint.color=if(c.id in b.reel)gold else 0xff328194.toInt()
                    canvas.drawRect(at(c.start),25*d,max(at(c.start)+d,at(c.end)),36*d,paint)
                }
                if(focus!=null){
                    paint.color=accent
                    canvas.drawRect(at(focus.start),25*d,at(focus.end),36*d,paint)
                    for(t in listOf(focus.start,focus.end))canvas.drawRect(at(t)-d,16*d,at(t)+d,42*d,paint)
                }
            }
        }
        bar.contentDescription="Question and excerpt timeline, duration "+clock27(b.duration)
        box.addView(bar,-1,dp(52))
    }
    private fun detail(b:Book121,c:Cut121){
        val box=card(right,"02   /   EXCERPT   "+(b.cuts.indexOf(c)+1).toString().padStart(2,'0'))
        line(box,c.caption().take(350),17,skin.ink,true)
        line(box,clock27(c.start)+"     →     "+clock27(c.end)+"     /     "+seconds119(c.length),14,accent,true)
        val labels=listOf(c.speaker,c.tags).filter{it.isNotBlank()}.joinToString("    ·    ")
        if(labels.isNotBlank())line(box,labels,14,gold)
        if(c.answer.isNotBlank() && c.prompt.isNotBlank())line(box,c.answer,14,skin.ink)
        if(c.note.isNotBlank())line(box,"Private    /    "+c.note,13,gold)
        if(c.questionMs!=null)line(box,"Question "+seconds119(c.questionMs)+"     ·     "+(c.waitMs?.let{"Marked wait "+seconds119(it)}?:"No marked response"))
        val r=row(box)
        action(r,"▶  Play","play",true){play(b,listOf(c))}
        action(r,"Edit & trim","edit"){edit(b,c)}
        action(r,if(c.marked)"★  Starred" else "☆  Star","star",c.marked){book=b.update(c.copy(marked=!c.marked));draw(1)}
        val more=row(box)
        action(more,if(c.id in b.reel)"Remove from reel" else "+ Add to reel","toggle",c.id in b.reel){book=b.toggle(c.id);draw(1)}
        if(c.lead!=null && c.lead<c.start)action(more,"With question","lead"){play(b,listOf(c.copy(start=c.lead)))}
    }
    private fun answers(b:Book121){
        val rows=b.cuts.filter{(!onlyStars || it.marked) && it.matches(query)}
        val c=rows.find{it.id==selected}?:rows.firstOrNull()
        val box=card(left,"01   /   SOURCE     "+clock27(b.duration))
        timeline(box,b,c)
        line(box,"Blue   question      Mint   selection      Gold   reel",12)
        val nav=row(box)
        action(nav,"Search","search",query.isNotBlank()){
            val host=column()
            val q=field(host,"Words, speaker, tags or notes",query,"query")
            AlertDialog.Builder(a).setTitle("Find excerpts").setView(host).setPositiveButton("Find"){_,_->
                query=q.text.toString().trim();chunk=0;selected="";draw(1)
            }.setNeutralButton("Clear"){_,_->query="";chunk=0;draw(1)}.setNegativeButton("Cancel",null).show()
        }
        action(nav,"★ Only","stars",onlyStars){onlyStars=!onlyStars;chunk=0;draw(1)}
        action(nav,"+ Excerpt","new"){edit(b,null)}
        val tools=row(box)
        action(tools,"Transcribe","speech",true){draw(12)}
        action(tools,"Coverage & checks","quality"){draw(11)}
        if(query.isNotBlank())line(box,"Matching   /   "+query,14,gold)
        if(c!=null)detail(b,c)
        val list=card(left,"03   /   RESULTS     "+rows.size+" / "+b.cuts.size)
        if(rows.isEmpty())line(list,if(b.cuts.isEmpty())"No saved marks. Add an excerpt with in and out times." else "Clear the search or star filter to see more excerpts.")
        chunk=chunk.coerceIn(0,max(0,(rows.size-1)/8))
        rows.drop(chunk*8).take(8).forEachIndexed{i,v->
            val label=(if(v.marked)"★  " else "")+clock27(v.start)+"   "+v.caption().take(64)
            action(row(list),label,"item$i",v==c){selected=v.id;draw(1)}
        }
        val nav2=row(list)
        if(chunk>0)action(nav2,"Earlier","earlier"){chunk--;selected=rows[8*chunk].id;draw(1)}
        if((chunk+1)*8<rows.size)action(nav2,"Later","later"){chunk++;selected=rows[8*chunk].id;draw(1)}
        line(list,"Save keeps a private copy of these marks and edits. Delete it under Takes. The original stays intact.")
    }
    private fun edit(b:Book121,existing:Cut121?){
        frame(4)
        val c=existing?:Cut121(start=0,end=min(10000,b.duration))
        val box=card(left,"01   /   TRIM     ·     ORIGINAL "+clock27(b.duration))
        val status=line(box,"",16,accent,true)
        var first=c.start
        var last=c.end
        val preview=column();box.addView(preview,-1,-2)
        fun update(){
            status.text=clock27(first)+"   —   "+clock27(last)+"     /     "+seconds119(last-first)
            preview.removeAllViews();timeline(preview,b,c.copy(start=first,end=last))
        }
        fun handle(start:Boolean){
            val key=if(start)"in" else "out"
            val seek=SeekBar(a).apply{
                max=b.duration.toInt();progress=(if(start)first else last).toInt();tag="i121_"+key
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(bar:SeekBar){}
                    override fun onStopTrackingTouch(bar:SeekBar){}
                    override fun onProgressChanged(bar:SeekBar,pos:Int,byUser:Boolean){
                        if(start)first=min(last-1,pos.toLong()) else last=max(first+1,pos.toLong())
                        val v=if(start)first else last
                        if(pos.toLong()!=v)bar.progress=v.toInt()
                        update()
                    }
                })
            }
            val r=row(box)
            put(r,text(key.uppercase(),13,gold,true))
            action(r,"− 0.1 s",key+"Minus"){seek.progress-=100}
            action(r,"+ 0.1 s",key+"Plus"){seek.progress+=100}
            box.addView(seek,-1,dp(36))
        }
        handle(true);handle(false);update()
        val d=card(right,"02   /   TEXT & NOTES")
        val prompt=field(d,"Question or title",c.prompt,"prompt")
        val body=field(d,"Answer or reviewed quotation",c.answer,"answer")
        val speaker=field(d,"Speaker",c.speaker,"speaker")
        val tags=field(d,"Topic tags",c.tags,"tags")
        val note=field(d,"Private production note",c.note,"note")
        val r=row(d)
        action(r,"Apply","apply",true){
            val value=c.copy(start=first,end=last,prompt=prompt.text.toString().trim(),answer=body.text.toString().trim(),
                speaker=speaker.text.toString().trim(),tags=tags.text.toString().trim(),note=note.text.toString().trim())
            book=b.update(value);selected=c.id;query="";onlyStars=false;chunk=requireNotNull(book).cuts.indexOf(value)/8;draw(1)
        }
        if(existing!=null)action(r,"Remove","remove"){
            AlertDialog.Builder(a).setTitle("Remove excerpt from review and reel?").setPositiveButton("Remove"){_,_->
                book=b.remove(c.id);draw(1)
            }.setNegativeButton("Cancel",null).show()
        }
        line(d,"Apply updates this draft. Tap Save to keep your changes. Original question and wait measurements stay fixed.")
    }
    private fun reel(b:Book121){
        val rows=b.ordered()
        val box=card(left,"01   /   HIGHLIGHT REEL")
        line(box,clock27(rows.sumOf{it.length}),26,skin.ink,true)
        line(box,rows.size.toString()+" clips    /    Playback in the order below")
        timeline(box,b,null)
        val r=row(box)
        if(rows.isNotEmpty())action(r,"▶  Play reel","playReel",true){play(b,rows)}
        action(r,"+ Starred","addStars"){
            book=b.copy(reel=(b.reel+b.cuts.filter{it.marked}.map{it.id}).distinct());draw(2)
        }
        if(rows.isNotEmpty())action(row(box),"Render highlights   /   MP4","render",true){draw(13)}
        line(box,"Play uses your original. Render makes a new video in the order below. Boundaries may vary by a frame.")
        if(rows.isEmpty())line(box,"Use Add to reel under Answers to select clips.",14,gold)
        var offset=0L
        rows.forEachIndexed{i,c->
            val card=card(right,(i+1).toString().padStart(2,'0')+"    /    "+clock27(offset)+"     + "+seconds119(c.length))
            offset+=c.length
            line(card,c.caption(),15,skin.ink,true)
            val r1=row(card)
            action(r1,"Play","single$i"){play(b,listOf(c))}
            if(i>0)action(r1,"↑","up$i"){book=b.move(c.id,-1);draw(2)}
            if(i<rows.lastIndex)action(r1,"↓","down$i"){book=b.move(c.id,1);draw(2)}
            action(r1,"Remove","drop$i"){book=b.toggle(c.id);draw(2)}
        }
    }
    private fun play(b:Book121,rows:List<Cut121>){
        if(blocked())return
        frame(5)
        val token=serial
        val box=card(left,"01   /   ORIGINAL PLAYBACK")
        val video=VideoView(a).apply{tag="i121_video"}
        player=video
        val holder=FrameLayout(a)
        holder.setBackgroundColor(Color.BLACK)
        holder.addView(video,FrameLayout.LayoutParams(-1,-1,Gravity.CENTER))
        box.addView(holder,-1,dp(if(wide)300 else 222))
        val time=line(box,"Preparing original…",14,accent,true)
        val title=line(box,"",16,skin.ink,true)
        val control=card(right,"02   /   TRANSPORT")
        var index=0
        var prepared=false
        var seeking=false
        var repeat=false
        var ended=false
        var paused=false
        var mp:android.media.MediaPlayer?=null
        val nav=row(control)
        fun active()=serial==token && dialog.isShowing && !blocked()
        fun seek(i:Int){
            val engine=mp?:return
            if(!active() || seeking)return
            index=i;ended=false;seeking=true;paused=false
            val c=rows[i]
            title.text=(i+1).toString()+" / "+rows.size+"   "+c.caption()
            time.text="Seeking   /   "+clock27(c.start)
            video.pause()
            if(android.os.Build.VERSION.SDK_INT>=26)engine.seekTo(c.start,android.media.MediaPlayer.SEEK_CLOSEST)
            else video.seekTo(c.start.toInt())
        }
        fun next(){
            if(!active() || seeking || ended)return
            when{
                index<rows.lastIndex->seek(index+1)
                repeat->seek(0)
                else->{video.pause();ended=true;time.text="Finished   /   "+clock27(rows[index].end)}
            }
        }
        action(nav,"Pause / play","pause"){
            if(!prepared || seeking)return@action
            if(ended)seek(0) else if(video.isPlaying){paused=true;video.pause()}else{paused=false;video.start()}
        }
        action(nav,"Restart","restart"){seek(0)}
        if(rows.size>1)action(nav,"Next","next"){next()}
        val rates=row(control)
        val speed=line(control,"Playback   /   1×",13,accent)
        for(v in listOf(.75f,1f,1.25f,1.5f))action(rates,"$v×","speed$v"){
            val engine=mp
            if(engine!=null && prepared && !seeking && !ended && active()){
                runCatching{
                    engine.playbackParams=engine.playbackParams.setSpeed(v)
                    if(paused)engine.pause()
                }.onSuccess{speed.text="Playback   /   "+v+"×"}.onFailure{tip("Speed unavailable on this decoder")}
            }
        }
        action(row(control),"Loop off","loop"){
            repeat=!repeat
            root.findViewWithTag<TextView>("i121_loop").text=if(repeat)"Loop on" else "Loop off"
        }
        action(row(control),"Stop and return","stop",true){draw(lastTab)}
        video.setOnErrorListener{_,_,_->prepared=false;time.text="Original video unavailable. Your edits are safe.";true}
        video.setOnCompletionListener{next()}
        video.setOnPreparedListener{engine->
            if(active()){
                mp=engine
                engine.setOnSeekCompleteListener{
                    if(active() && seeking){
                        seeking=false
                        time.text=clock27(it.currentPosition.toLong())+"     /     "+clock27(rows[index].end)
                        time.tag="i121_started"
                        if(!paused)video.start()
                    }
                }
                prepared=true;seek(0)
            }
        }
        video.setVideoURI(Uri.parse(b.source))
        root.post(object:Runnable{
            override fun run(){
                if(serial!=token)return
                if(!active()){stop();return}
                if(prepared && !seeking && !ended){
                    val at=video.currentPosition.toLong()
                    time.text=clock27(at)+"     /     "+clock27(rows[index].end)
                    if(!paused && at>=rows[index].end)next()
                }
                root.postDelayed(this,60)
            }
        })
    }

    private fun quality(b:Book121){
        val covered=Delivery122.covered(b.cuts)
        val box=card(left,"01   /   ORIGINAL COVERAGE")
        line(box,(covered*100/b.duration).toString()+"%",30,accent,true)
        timeline(box,b,null)
        line(box,clock27(covered)+" marked   /   "+clock27(b.duration-covered)+" unmarked",15,skin.ink,true)
        line(box,"Overlapping ranges count once. Speaker totals use your labels and include pauses.")
        val people=card(left,"02   /   TIME BY LABEL")
        for((name,ms) in Delivery122.speakers(b.cuts)){
            line(people,name+"     /     "+clock27(ms),14,skin.ink)
            people.addView(ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
                max=1000;progress=(ms*1000/b.duration).toInt();contentDescription=name+" "+clock27(ms)
            },-1,dp(12))
        }
        val issues=Delivery122.issues(b.cuts)
        val checks=card(right,"03   /   EDIT CHECKS     "+issues.size+" / "+b.cuts.size)
        line(checks,"Tap a flagged excerpt to review it. Checks cover overlaps, cuts under half a second, missing labels or text and captions over 20 characters per second.")
        if(issues.isEmpty())line(checks,if(b.cuts.isEmpty())"Add excerpts first." else "No timing or label flags.",14,accent)
        for((i,pair) in issues.withIndex()){
            val (c,msg)=pair
            line(checks,msg,13,gold)
            action(row(checks),clock27(c.start)+"    "+c.caption().take(55),"flag$i"){
                selected=c.id;query="";onlyStars=false;chunk=b.cuts.indexOf(c)/8;draw(1)
            }
        }
    }
    private fun export(b:Book121){
        val box=card(left,"01   /   EXPORT RANGE")
        val scope=row(box)
        action(scope,"All excerpts","all",all){all=true;draw(3)}
        action(scope,"Reel order","ordered",!all){all=false;draw(3)}
        val rows=if(all)b.cuts else b.ordered()
        line(box,rows.size.toString()+" excerpts     /     "+clock27(rows.sumOf{it.length}),17,skin.ink,true)
        line(box,"Only timestamps and durations are included by default. Optional fields can identify people.")
        action(row(box),"Interview text    "+if(words)"ON" else "OFF","words",words){words=!words;draw(3)}
        action(row(box),"Private notes    "+if(notes)"ON" else "OFF","notes",notes){notes=!notes;draw(3)}
        if(words || notes)line(box,"Review each selection before sharing.",14,gold)
        val d=card(right,"02   /   CREATE A COPY")
        if(rows.isEmpty()){line(d,"Select excerpts under Answers or switch the export range.");return}
        fun output(type:String,title:String,mime:String){
            action(row(d),title,type){
                val include=words
                val privateNotes=notes && type!="vtt"
                async(d,"Preparing "+type.uppercase()+"…",{
                    InterviewFiles121.export(app,rows,type,include,privateNotes)
                }){file->
                    val uri=FileProvider.getUriForFile(a,a.packageName+".camera.report",file)
                    val intent=Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    runCatching{a.startActivity(Intent.createChooser(intent,"Share review copy"))}.onFailure{tip("No sharing app installed")}
                }
            }
        }
        output("pdf","PDF report","application/pdf")
        output("csv","CSV edit list","text/csv")
        output("vtt","WebVTT chapters","text/vtt")
        output("zip","Verified delivery ZIP","application/zip")
        if(words){
            output("txt","Text transcript","text/plain")
            output("srt","SRT captions","application/x-subrip")
        }
        line(d,"ZIP contains PDF, CSV, checksums and optional transcript. Enable interview text for transcript and captions. SRT uses only written answers, timed to the original. Neither text format includes private notes.")
        line(d,"CSV includes source and reel timecodes. Chapters follow original video time and cannot overlap. WebVTT omits private notes. No video or audio is attached.")
        val preview=card(left,"03   /   FIRST EXCERPT")
        val first=rows.first()
        line(preview,Report121.stamp(first.start)+"   →   "+Report121.stamp(first.end),14,skin.ink)
        if(words)line(preview,listOf(first.speaker,first.prompt,first.answer,first.tags).filter{it.isNotEmpty()}.joinToString("\n"))
        if(notes)line(preview,first.note.ifBlank{"No private note"},13,gold)
    }
}
