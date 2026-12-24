package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.media3.common.Player
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

internal class TakeReviewControls(private val host: Activity, private val player: Player, private val uri: Uri, private val label: String, private val inspectGuides: () -> Unit, private val inspectFrame: () -> Unit) {
    private val prefs = host.duSharedPreferences("take_review_" + MessageDigest.getInstance("SHA-256")
        .digest(uri.toString().toByteArray(Charsets.UTF_8)).joinToString("") { String.format(Locale.ROOT,"%02x",it) }, Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private var desk: AlertDialog? = null
    private var draw: (() -> Unit)? = null
    private var dragging = false
    private val kinds = listOf("Keep","Retake","Focus","Audio","Continuity","Note")
    private fun time(ms: Long) = String.format(Locale.US,"%02d:%02d.%03d", ms / 60000, ms / 1000 % 60, ms % 1000)
    private val duration get() = player.duration.coerceAtLeast(0)
    private val start get() = prefs.getLong("in",0)
    private val end get() = prefs.getLong("out",-1)
    private fun boundedSeek(ms: Long) { if (duration > 0) player.seekTo(ms.coerceIn(0L,duration)) }
    private val tick = object : Runnable {
        override fun run() {
            if (prefs.getBoolean("loop",false) && end > start && player.playWhenReady &&
                (player.playbackState == Player.STATE_ENDED || (player.isPlaying && player.currentPosition >= end))) {
                boundedSeek(start)
                player.play()
            }
            draw?.invoke()
            if (desk != null || (prefs.getBoolean("loop",false) && player.playWhenReady)) main.postDelayed(this,125)
        }
    }
    private fun refresh() { main.removeCallbacks(tick); main.post(tick) }
    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { refresh() }
        override fun onPlaybackStateChanged(playbackState: Int) { refresh() }
    }
    init {
        player.setPlaybackSpeed(prefs.getFloat("speed",1f))
        player.volume = if (prefs.getBoolean("mute",false)) 0f else 1f
        player.addListener(listener)
    }

    private fun message(text: String) = Toast.makeText(host,text,Toast.LENGTH_SHORT).show()
    private fun grid(body: LinearLayout) = StudioTileGrid(host,115,2).also { body.addView(it) }
    private fun choices(title: String, items: List<String>, select: (Int) -> Unit) {
        DevelopUgandaDialogStyler.PageBuilder(host).setTitle(title).setItems(items.toTypedArray()) { _,i -> select(i); refresh() }
            .setNegativeButton("Cancel",null).show()
    }
    private fun marks(): List<JSONObject> {
        val rows=JSONArray(prefs.getString("marks","[]"))
        return (0 until rows.length()).map { rows.getJSONObject(it) }.sortedBy { it.getLong("at") }
    }
    private fun writeMarks(rows: List<JSONObject>) = prefs.edit().putString("marks",JSONArray(rows).toString()).apply()
    private fun editMark(old: JSONObject?, changed: () -> Unit) {
        val at=old?.getLong("at") ?: player.currentPosition.coerceAtLeast(0)
        player.pause()
        val body=WorkflowSetup.column(host)
        var kind=old?.getString("kind") ?: "Keep"
        lateinit var type: android.widget.Button
        type=WorkflowSetup.button(host,"Type · $kind","review_mark_kind") {
            choices("Marker type",kinds) { kind=kinds[it]; type.text="Type · $kind" }
        }
        val note=WorkflowSetup.input(host,"Marker note").apply { tag="review_note"; setSingleLine(false); setText(old?.optString("note").orEmpty()) }
        body.addView(type); body.addView(note)
        body.isFocusableInTouchMode=true; body.requestFocus()
        DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Marker at "+time(at)).setView(body)
            .setPositiveButton("Save") { _,_ ->
                val id=old?.getString("id") ?: UUID.randomUUID().toString()
                writeMarks(marks().filterNot { it.getString("id")==id } +
                    JSONObject().put("id",id).put("at",at).put("kind",kind).put("note",note.text.toString().trim()))
                changed()
            }.setNegativeButton("Cancel",null).show()
    }
    fun markCurrentFrame() {
        if (duration <= 0) message("Wait for video to load") else editMark(null) { refresh() }
    }
    private fun share() {
        val lines=mutableListOf(label)
        if (end > start) lines.add("In "+time(start)+" · Out "+time(end))
        marks().forEach { m -> lines.add(listOf(time(m.getLong("at")),m.getString("kind"),m.optString("note")).filter { it.isNotBlank() }.joinToString(" · ")) }
        host.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,lines.joinToString("\n")),"Share review notes"))
    }
    private fun markers() {
        val body=WorkflowSetup.column(host)
        val tools=grid(body)
        val list=LinearLayout(host).apply { orientation=LinearLayout.VERTICAL }
        var filter="All"
        lateinit var render: ()->Unit
        lateinit var filterButton: android.widget.Button
        tools.addView(WorkflowSetup.button(host,"Add marker","review_add_mark") { editMark(null,render) })
        filterButton=WorkflowSetup.button(host,"Filter · All","review_mark_filter") {
            val items=listOf("All")+kinds
            choices("Filter markers",items) { filter=items[it]; filterButton.text="Filter · $filter"; render() }
        }
        tools.addView(filterButton)
        body.addView(list)
        render={
            list.removeAllViews()
            val visible=marks().filter { filter=="All" || it.getString("kind")==filter }
            val countLabel=if (visible.size==1) "1 marker" else "${visible.size} markers"
            list.addView(WorkflowSetup.title(host,"$countLabel · $label"))
            visible.forEach { m ->
                val id=m.getString("id")
                val title=time(m.getLong("at"))+" · "+m.getString("kind")
                val section=WorkflowSetup.column(host); StudioCardStyle.bind(section,StudioCardStyle.Role.WORKSPACE)
                section.addView(WorkflowSetup.title(host,listOf(title,m.optString("note")).filter { it.isNotBlank() }.joinToString("\n")))
                val actions=grid(section)
                actions.addView(WorkflowSetup.button(host,"Go to mark","review_seek_$id") { player.pause(); boundedSeek(m.getLong("at")); desk?.dismiss(); markerDialog?.dismiss() })
                actions.addView(WorkflowSetup.button(host,"Edit","review_edit_$id") { editMark(m,render) })
                actions.addView(WorkflowSetup.button(host,"Remove…","review_remove_$id") {
                    DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Remove marker at "+time(m.getLong("at"))+"?")
                        .setPositiveButton("Remove") { _,_ -> writeMarks(marks().filterNot { it.getString("id")==id }); render() }
                        .setNegativeButton("Keep",null).show()
                })
                list.addView(section)
            }
        }
        render()
        body.addView(WorkflowSetup.button(host,"Share review notes","review_share") { share() })
        markerDialog=WorkflowSetup.sheet(host,"Review markers",body)
    }
    private var markerDialog: AlertDialog? = null
    fun open() {
        if (desk?.isShowing == true) return
        val body=WorkflowSetup.column(host)
        body.addView(WorkflowSetup.title(host,label))
        val clock=WorkflowSetup.title(host,"").apply { tag="review_clock" }
        body.addView(clock)
        val seek=SeekBar(host).apply { max=10000; tag="review_scrub"; contentDescription="Review position" }
        body.addView(seek)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) { dragging=true }
            override fun onStopTrackingTouch(bar: SeekBar) { boundedSeek(duration*bar.progress/bar.max); dragging=false }
            override fun onProgressChanged(bar: SeekBar,n: Int,fromUser: Boolean) { if(fromUser) clock.text=time(duration*n/bar.max)+" / "+time(duration) }
        })
        val skin=InterfaceSkin.active(host)
        val group=skin.graphite && host.resources.configuration.fontScale<=1.3f
        val transport=if(group)StudioTileGrid(host,72,3).also { grid->
            val pad=(host.resources.displayMetrics.density*5).toInt()
            grid.setPadding(pad,pad,pad,pad)
            grid.background=StudioCardStyle.surface(host,skin.page)
            body.addView(grid)
        }else grid(body)
        val play=WorkflowSetup.button(host,"Play","review_play") {
            if(player.isPlaying) player.pause() else { if(player.playbackState==Player.STATE_ENDED) boundedSeek(if(end>start) start else 0); player.play() }
        }
        val marksButton=WorkflowSetup.button(host,"Markers","review_markers") { markers() }
        val back=WorkflowSetup.button(host,"Back","review_back") { player.pause(); boundedSeek(player.currentPosition-prefs.getLong("step",1000)) }
        val forward=WorkflowSetup.button(host,"Forward","review_forward") { player.pause(); boundedSeek(player.currentPosition+prefs.getLong("step",1000)) }
        if(group){
            for(key in listOf(back,play,forward)){
                key.minWidth=0;key.minimumWidth=0
                key.minHeight=(60*host.resources.displayMetrics.density).toInt()
                key.setPadding(4,6,4,10)
                transport.addView(key)
            }
            back.studioMark("back_step",skin.ink,true)
            forward.studioMark("next_step",skin.ink,true)
            marksButton.studioMark("mark",skin.accent)
            body.addView(marksButton)
        }else{
            transport.addView(play);transport.addView(marksButton)
            transport.addView(back);transport.addView(forward)
        }
        var wasPlaying:Boolean?=null
        val range=WorkflowSetup.title(host,"").apply { tag="review_range" }; body.addView(range)
        val limits=grid(body)
        limits.addView(WorkflowSetup.button(host,"Set in","review_in") {
            val at=player.currentPosition.coerceAtLeast(0)
            if(duration<=0 || at>=duration || (end>=0 && at>=end)) message("Place In before Out")
            else prefs.edit().putLong("in",at).apply()
            draw?.invoke()
        })
        limits.addView(WorkflowSetup.button(host,"Set out","review_out") {
            val at=player.currentPosition.coerceAtMost(duration)
            if(at<=start) message("Place Out after In") else prefs.edit().putLong("out",at).apply()
            draw?.invoke()
        })
        limits.addView(WorkflowSetup.button(host,"Go to in","review_go_in") { player.pause(); boundedSeek(start) })
        limits.addView(WorkflowSetup.button(host,"Go to out","review_go_out") { if(end>=0) { player.pause(); boundedSeek(end) } })
        WorkflowSetup.toggle(host,body,"Loop selected range","review_loop",{ prefs.getBoolean("loop",false) }) {
            if(it && end<=start) message("Set an Out point first") else {
                prefs.edit().putBoolean("loop",it).apply()
                if(it && player.currentPosition !in start until end) boundedSeek(start)
                refresh()
            }
        }
        val options=grid(body)
        options.addView(WorkflowSetup.button(host,"Clarity","review_clarity") {
            player.pause()
            Clarity.review(host,uri,player.currentPosition)
        })
        options.addView(WorkflowSetup.button(host,"Shot match","review_shot_match") {
            player.pause()
            ShotMatch.review(host,uri,player.currentPosition)
        })
        options.addView(WorkflowSetup.button(host,"Frame check","review_frame_check") { player.pause(); inspectFrame() })
        options.addView(WorkflowSetup.button(host,"Composition guides","review_composition") { player.pause(); inspectGuides() })
        options.addView(WorkflowSetup.button(host,"Spot colour","review_spot") {
            player.pause()
            SpotColour.file(host, uri, player.currentPosition)
        })
        options.addView(WorkflowSetup.button(host,"File resolution","review_resolution") { ResolutionReceipt.show(host,uri) })
        options.addView(WorkflowSetup.button(host,"Playback options","review_options") { playbackOptions() })
        options.addView(WorkflowSetup.button(host,"Clear range","review_clear") {
            prefs.edit().remove("in").remove("out").remove("loop").apply(); desk?.dismiss(); open()
        })
        draw={
            val total=duration
            seek.requires953("Open playable media with a known duration.").isEnabled=total>0
            if(!dragging) {
                val now=player.currentPosition.coerceAtLeast(0)
                clock.text=time(now)+" / "+time(total)
                seek.progress=if(total>0) (10000*now/total).toInt() else 0
            }
            val step=java.math.BigDecimal.valueOf(prefs.getLong("step",1000),3).stripTrailingZeros().toPlainString()
            back.text="− $step s"; forward.text="+ $step s"
            val playing=player.isPlaying
            if(wasPlaying!=playing){
                play.text=if(playing)"Pause" else "Play"
                if(group){
                    play.isSelected=playing
                    play.studioMark(if(playing)"pause" else "review",skin.accent,true)
                }
                wasPlaying=playing
            }
            range.text="In "+time(start)+"     Out "+(if(end>=0) time(end) else "—")
        }
        draw?.invoke()
        desk=WorkflowSetup.sheet(host,"Review take",body).also { dialog ->
            dialog.setOnDismissListener { if(desk===dialog) { desk=null; draw=null }; refresh() }
        }
        refresh()
    }
    private fun playbackOptions() {
        val body=WorkflowSetup.column(host)
        lateinit var speed: android.widget.Button
        speed=WorkflowSetup.button(host,"Speed · "+player.playbackParameters.speed+"×","review_speed") {
            val values=listOf(0.25f,0.5f,0.75f,1f,1.25f,1.5f,2f)
            choices("Playback speed",values.map { it.toString()+"×" }) { i ->
                player.setPlaybackSpeed(values[i]); prefs.edit().putFloat("speed",values[i]).apply(); speed.text="Speed · "+values[i]+"×"
            }
        }
        body.addView(speed)
        lateinit var step: android.widget.Button
        step=WorkflowSetup.button(host,"Seek step · "+time(prefs.getLong("step",1000)),"review_interval") {
            val values=listOf(250L,500L,1000L,2000L,5000L,10000L)
            choices("Seek step",values.map(::time)) { i -> prefs.edit().putLong("step",values[i]).apply(); step.text="Seek step · "+time(values[i]) }
        }
        body.addView(step)
        WorkflowSetup.toggle(host,body,"Mute during review","review_mute",{ prefs.getBoolean("mute",false) }) {
            prefs.edit().putBoolean("mute",it).apply(); player.volume=if(it) 0f else 1f
        }
        WorkflowSetup.sheet(host,"Playback options",body)
    }
    fun close() {
        player.removeListener(listener); markerDialog?.dismiss(); desk?.dismiss(); desk=null; draw=null
        main.removeCallbacks(tick)
    }
}
