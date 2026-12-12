package com.sentongoharuna.pulse

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlin.math.roundToInt

class DevelopUgandaStoryPlayerActivity :
    AppCompatActivity() {

    companion object {
        const val EXTRA_PACKAGE_ID =
            "story_package_id"

        const val EXTRA_DIRECT_URI =
            "direct_video_uri"

        const val EXTRA_DIRECT_LABEL =
            "direct_video_label"

        const val EXTRA_TAKE_ID =
            "direct_take_id"

        const val EXTRA_START_MS =
            "direct_start_ms"
    }

    private var player: ExoPlayer? =
        null

    private lateinit var playerView: PlayerView
    private lateinit var statusView: TextView
    private lateinit var reviewPanel: LinearLayout
    private var startPositionMs = 0L
    private var controls: TakeReviewControls? = null
    private lateinit var controlsButton: android.widget.Button
    private val chooseVideo = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) { finish(); return@registerForActivityResult }
        runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: "Device video"
        intent.putExtra(EXTRA_DIRECT_URI, uri.toString()).putExtra(EXTRA_DIRECT_LABEL, name)
        playUri(uri, name)
    }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(
            savedInstanceState
        )

        val root =
            FrameLayout(
                this
            ).apply {
                setBackgroundColor(
                    DevelopUgandaFivemods8Theme.surface
                )
            }

        playerView =
            PlayerView(
                this
            ).apply {
                useController =
                    true

                resizeMode =
                    AspectRatioFrameLayout.RESIZE_MODE_FIT

                setShowBuffering(
                    PlayerView.SHOW_BUFFERING_WHEN_PLAYING
                )

                setBackgroundColor(
                    DevelopUgandaFivemods8Theme.surface
                )
            }

        root.addView(
            playerView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        statusView =
            TextView(
                this
            ).apply {
                tag = "take_playback_status"
                text =
                    "develop.uganda • STORY PLAYER"

                textSize =
                    10f

                setTextColor(
                    DevelopUgandaFivemods8Theme.content
                )

                setBackgroundColor(
                    DevelopUgandaFivemods8Theme.surfaceScrim(153)
                )

                setPadding(
                    dp(12),
                    dp(8),
                    dp(12),
                    dp(8)
                )
            }

        root.addView(
            statusView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity =
                    Gravity.TOP
            }
        )

        controlsButton = WorkflowSetup.button(this, "Review controls", "take_review_controls") { controls?.open() }.apply {
            isEnabled = false
        }
        val reviewActions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(controlsButton)
            addView(WorkflowSetup.button(this@DevelopUgandaStoryPlayerActivity,"Mark frame","take_mark_frame") { controls?.markCurrentFrame() })
        }
        root.addView(reviewActions, FrameLayout.LayoutParams(dp(125), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))
        statusView.setPaddingRelative(dp(12), dp(8), dp(129), dp(8))
        reviewPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(DevelopUgandaFivemods8Theme.surfaceScrim(204))
            visibility = android.view.View.GONE
            contentDescription = "Take marks and reviewed transcript timeline"
        }
        root.addView(
            reviewPanel,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { gravity = Gravity.BOTTOM },
        )

        setContentView(
            root
        )

        val directUri =
            intent.getStringExtra(
                EXTRA_DIRECT_URI
            )
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.let {
                    Uri.parse(
                        it
                    )
                }

        if (
            directUri !=
                null
        ) {
            startPositionMs = intent.getLongExtra(EXTRA_START_MS, 0L).coerceAtLeast(0L)
            val takeId = intent.getStringExtra(EXTRA_TAKE_ID).orEmpty()
            buildReviewTimeline(takeId, directUri)
            playUri(
                directUri,
                intent.getStringExtra(
                    EXTRA_DIRECT_LABEL
                ) ?: "RECORDED VIDEO"
            )

            return
        }

        if (intent.getBooleanExtra("choose_review_video", false)) {
            if (savedInstanceState == null) chooseVideo.launch(arrayOf("video/*"))
            return
        }

        val packageId =
            intent.getStringExtra(
                EXTRA_PACKAGE_ID
            )
                ?.trim()
                .orEmpty()

        if (
            packageId.isBlank()
        ) {
            finish()
            return
        }

        val resolved =
            DevelopUgandaStoryPackager
                .resolvePlayableVideo(
                    this,
                    packageId
                )

        if (
            resolved ==
                null
        ) {
            statusView.text =
                "VIDEO NOT FOUND • package $packageId"

            return
        }

        playUri(
            resolved.uri,
            resolved.label
        )
    }

    private fun playUri(
        uri: Uri,
        label: String
    ) {
        val exo =
            ExoPlayer.Builder(
                this
            )
                .build()

        player =
            exo

        playerView.player =
            exo

        exo.addListener(
            object :
                Player.Listener {

                override fun onEvents(player: Player, events: Player.Events) {
                    val error = player.playerError
                    statusView.text = when {
                        error != null -> "PLAYBACK ERROR • ${error.errorCodeName}"
                        player.playbackState == Player.STATE_BUFFERING -> "BUFFERING • $label"
                        player.playbackState == Player.STATE_ENDED -> "ENDED • $label"
                        player.isPlaying -> "PLAYING • $label"
                        player.playbackState == Player.STATE_READY && !player.playWhenReady -> "PAUSED • $label"
                        else -> "READY • $label"
                    }
                }

                override fun onPlayerError(
                    error: androidx.media3.common.PlaybackException
                ) {
                    statusView.text =
                        "PLAYBACK ERROR • ${error.errorCodeName}"
                }
            }
        )

        exo.setMediaItem(
            MediaItem.fromUri(
                uri
            )
        )

        var guides = CompositionGuides.reviewStyle(this,uri)
        var frameStyle = FrameCheck.reviewStyle(this,uri)
        val overlay = object : android.view.View(this) {
            val pen=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: android.graphics.Canvas) {
                CompositionGuides.draw(c,android.graphics.RectF(0f,0f,width.toFloat(),height.toFloat()),guides,resources.displayMetrics.density,pen)
                FrameAnalysis.guides(c,android.graphics.RectF(0f,0f,width.toFloat(),height.toFloat()),frameStyle,resources.displayMetrics.density,pen)
            }
        }.apply { tag="review_guides_overlay"; importantForAccessibility=android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        val videoFrame = playerView.findViewById<FrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
        videoFrame.addView(overlay,FrameLayout.LayoutParams(-1,-1))
        fun editGuides() { CompositionGuides.review(this,uri) { guides=it; overlay.invalidate() } }
        fun editFrame(at: Long) { FrameCheck.review(this,uri,at) { frameStyle=it; overlay.invalidate() } }
        controls = TakeReviewControls(this, exo, uri, label, ::editGuides) { editFrame(exo.currentPosition) }
        controlsButton.isEnabled = true
        exo.prepare()
        if (startPositionMs > 0L) exo.seekTo(startPositionMs)
        val inspectSize=intent.getBooleanExtra("inspect_file_size",false)
        val inspectColour=intent.getBooleanExtra(SpotColour.OPEN,false)
        val inspectGuides=intent.getBooleanExtra(CompositionGuides.OPEN,false)
        val inspectFrame=intent.getBooleanExtra(FrameCheck.OPEN,false)
        val inspectMatch=intent.getBooleanExtra(ShotMatch.OPEN,false)
        val inspectClarity=intent.getBooleanExtra(Clarity.OPEN,false)
        exo.playWhenReady = !inspectSize && !inspectColour && !inspectGuides && !inspectFrame && !inspectMatch && !inspectClarity
        if (inspectClarity) { intent.removeExtra(Clarity.OPEN); Clarity.review(this,uri,startPositionMs) }
        if (inspectMatch) { intent.removeExtra(ShotMatch.OPEN); ShotMatch.review(this,uri,startPositionMs) }
        if (inspectFrame) { intent.removeExtra(FrameCheck.OPEN); editFrame(startPositionMs) }
        if (inspectGuides) { intent.removeExtra(CompositionGuides.OPEN); editGuides() }
        if(inspectColour) {
            intent.removeExtra(SpotColour.OPEN)
            SpotColour.file(this,uri,startPositionMs)
        }
        if(inspectSize) {
            intent.removeExtra("inspect_file_size")
            ResolutionReceipt.show(this,uri)
        }
    }

    private fun buildReviewTimeline(takeId: String, uri: Uri) {
        val marks = if (takeId.isBlank()) emptyList() else DevelopUgandaTakeMarks.forClip(this, takeId)
        val transcript = DevelopUgandaTranscriptArchive.all(this).firstOrNull { entry ->
            entry.videoUri == uri || (takeId.isNotBlank() && (entry.takeId == takeId || takeId.startsWith(entry.takeId)))
        }
        if (marks.isEmpty() && transcript == null) return
        reviewPanel.visibility = android.view.View.VISIBLE
        reviewPanel.addView(reviewLabel("REVIEW TIMELINE • TAP TO JUMP", 11f, DevelopUgandaFivemods8Theme.contentDim))
        if (marks.isNotEmpty()) {
            reviewPanel.addView(reviewRow(marks.mapIndexed { index, mark ->
                "MARK ${index + 1} • ${DevelopUgandaTakeMarks.format(mark.elapsedMs)}" to mark.elapsedMs
            }))
        }
        transcript?.let { entry ->
            val pace = entry.paceWordsPerMinute?.let {
                String.format(java.util.Locale.US, "PACE %.1f WPM • DERIVED", it)
            } ?: "PACE • UNKNOWN"
            reviewPanel.addView(reviewLabel("$pace • PAUSES ${entry.answerPausesMs.size}", 11f, DevelopUgandaFivemods8Theme.contentDim))
            reviewPanel.addView(reviewRow(entry.cues.map { cue ->
                "${format(cue.startMs)} • ${cue.text.take(34)}" to cue.startMs
            }))
        }
    }

    private fun reviewRow(items: List<Pair<String, Long>>): HorizontalScrollView =
        HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(
                LinearLayout(this@DevelopUgandaStoryPlayerActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    items.forEach { (text, atMs) ->
                        addView(
                            reviewLabel(text, 11f, DevelopUgandaFivemods8Theme.content).apply {
                                gravity = Gravity.CENTER
                                isClickable = true
                                isFocusable = true
                                setPadding(dp(12), 0, dp(12), 0)
                                DevelopUgandaBroadcastPresentation.styleButton(
                                    this,
                                    DevelopUgandaButtonWeight.SECONDARY,
                                )
                                setOnClickListener {
                                    player?.seekTo(atMs)
                                    player?.play()
                                }
                            },
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, DevelopUgandaFivemods8Theme.touchMinimumPx).apply {
                                marginEnd = dp(8)
                                topMargin = dp(4)
                            },
                        )
                    }
                },
            )
        }

    private fun reviewLabel(value: String, step: Float, color: Int): TextView = TextView(this).apply {
        text = value
        setTextColor(color)
        typeface = android.graphics.Typeface.MONOSPACE
        DevelopUgandaFivemods8Theme.applyTypeScale(this, step)
        contentDescription = value
    }

    private fun format(ms: Long): String = String.format(
        java.util.Locale.US,
        "%02d:%02d.%03d",
        ms / 60_000L,
        (ms % 60_000L) / 1_000L,
        ms % 1_000L,
    )

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        controls?.close()
        try {
            playerView.player =
                null

            player?.release()
        } catch (_: Exception) {
        }

        player =
            null

        super.onDestroy()
    }

    private fun dp(
        value: Int
    ): Int =
        (
            value *
                resources.displayMetrics.density
            ).roundToInt()
}
