package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged

internal object ReviewSource {
    fun play(a: Activity,uri: Uri,label: String,takeId: String = "",inspectSize:Boolean=false, inspectColour:Boolean=false, inspectGuides:Boolean=false, inspectFrame:Boolean=false, inspectMatch:Boolean=false, inspectClarity:Boolean=false) {
        a.startActivity(Intent(a,DevelopUgandaStoryPlayerActivity::class.java)
            .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI,uri.toString())
            .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL,label)
            .putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_TAKE_ID,takeId).putExtra("inspect_file_size",inspectSize).putExtra(SpotColour.OPEN,inspectColour).putExtra(CompositionGuides.OPEN,inspectGuides).putExtra(FrameCheck.OPEN,inspectFrame).putExtra(ShotMatch.OPEN,inspectMatch).putExtra(Clarity.OPEN,inspectClarity))
    }
    fun open(a: Activity, camera: DevelopUgandaCameraPage? = null,inspectSize:Boolean=false, inspectColour:Boolean=false, inspectGuides:Boolean=false, inspectFrame:Boolean=false, inspectMatch:Boolean=false, inspectClarity:Boolean=false) {
        val body=WorkflowSetup.column(a)
        val search=WorkflowSetup.input(a,"Find a take by project, camera or name").apply { tag="review_source_search" }
        body.addView(search)
        val list=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }; body.addView(list)
        val dialog=DevelopUgandaDialogStyler.PageBuilder(a).setTitle(camera?.let { "Review "+DevelopUgandaModeProfiles.forPage(it).shortName+" takes" } ?: "Review take")
            .setView(android.widget.ScrollView(a).apply { addView(body) }).setNegativeButton("Done",null).create()
        data class Take(val uri:Uri,val label:String,val id:String,val video:Boolean,val detail:String)
        val clips=DevelopUgandaV274MediaVaultStore.clips(a)
        val byUri=clips.associateBy { it.uri }
        val sources=mutableListOf<Take>()
        for (mode in DevelopUgandaModeProfiles.all().filter { camera==null || it.page==camera }) {
            val p=a.duSharedPreferences("studio_"+mode.page.name,Context.MODE_PRIVATE)
            val raw=p.getString("original",null) ?: continue
            val clip=byUri[raw]
            sources += Take(Uri.parse(raw),"Last · "+mode.displayName,clip?.name.orEmpty(),p.getBoolean("video",true),clip?.let { it.project+" · "+it.name }.orEmpty())
        }
        for (clip in clips.filter { camera==null || it.mode==camera }) sources += Take(Uri.parse(clip.uri),clip.name,clip.name,true,
            listOf(clip.project,clip.camera,clip.mode?.shortNameForReview().orEmpty(),"Scene ${clip.scene}","Take ${clip.take}",clip.rating).filter { it.isNotBlank() }.joinToString(" · "))
        val ordered=sources.filter { (!inspectSize && !inspectColour && !inspectGuides && !inspectFrame && !inspectMatch && !inspectClarity) || it.video }.distinctBy { it.uri }
        val pages=TakePages(a)
        fun render() {
            list.removeAllViews()
            val q=search.text.toString().trim()
            val rows=ordered.filter { it.label.contains(q,true) || it.detail.contains(q,true) }
            if (rows.isEmpty()) list.addView(WorkflowSetup.title(a,if(ordered.isEmpty()) "Record or choose a take to start review." else "No matching takes"))
            for (s in pages.bind(rows,q,list,::render)) list.addView(WorkflowSetup.button(a,listOf(s.label,s.detail).filter { it.isNotBlank() }.joinToString("\n"),"review_source_"+s.uri) {
                dialog.dismiss()
                if (s.video) play(a,s.uri,s.label,s.id,inspectSize,inspectColour,inspectGuides,inspectFrame,inspectMatch,inspectClarity) else a.startActivity(Intent(a,GalleryActivity::class.java).setDataAndType(s.uri,"image/*"))
            })
        }
        body.addView(WorkflowSetup.button(a,"Choose video from device","review_choose_file") {
            dialog.dismiss()
            a.startActivity(Intent(a,DevelopUgandaStoryPlayerActivity::class.java).putExtra("choose_review_video",true).putExtra("inspect_file_size",inspectSize).putExtra(SpotColour.OPEN,inspectColour).putExtra(CompositionGuides.OPEN,inspectGuides).putExtra(FrameCheck.OPEN,inspectFrame).putExtra(ShotMatch.OPEN,inspectMatch).putExtra(Clarity.OPEN,inspectClarity))
        })
        body.isFocusableInTouchMode=true; body.requestFocus()
        search.doAfterTextChanged { render() }; render(); DevelopUgandaDialogStyler.show(dialog)
    }
    private fun DevelopUgandaCameraPage.shortNameForReview() = DevelopUgandaModeProfiles.forPage(this).shortName
}
