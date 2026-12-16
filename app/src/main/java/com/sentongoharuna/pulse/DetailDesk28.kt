package com.sentongoharuna.pulse

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/** The same recipe drives capture policy, the delivery render and the optional unlabelled copy. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class DetailDesk28(private val a:DevelopUgandaCameraActivity){
    private val p=a.part10CameraPage()
    private val prefs=Detail28.prefs(a,p)
    private val skin=InterfaceSkin.active(a).forCamera()
    private val ink=CameraPreviewStyle.accent(a)
    private val secondary=0xffb2c7d8.toInt()
    private val wide=a.resources.configuration.screenWidthDp>=650
    private val dialog=Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar)
    private val root=column()
    private val content=column()
    private val scroll=ScrollView(a)
    private val nav=LinearLayout(a)
    private var first=content
    private var second=content
    private var page=0
    private val entry=Detail28.read(a,p)
    private var plan=entry
    private var exo:ExoPlayer?=null
    private var work:ClarityExport.Task?=null
    private var banner=""
    private fun dp(i:Int)=a.px15(i)
    private fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun row(parent:LinearLayout)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;parent.addView(it,-1,-2)}
    private fun label(textValue:String,sz:Int=14,colour:Int=skin.ink,bold:Boolean=false)=TextView(a).apply{
        text=textValue;setTextColor(colour);typeface=skin.font(bold);textSize=sz*skin.size/100f
        setPadding(dp(6),dp(4),dp(6),dp(4));gravity=Gravity.CENTER_VERTICAL
    }
    private fun line(parent:LinearLayout,s:String,colour:Int=secondary)=label(s,13,colour).also{parent.addView(it,-1,-2)}
    private fun cell(r:LinearLayout,v:View,w:Float=1f){
        r.addView(v,LinearLayout.LayoutParams(0,-2,w).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    private fun key(r:LinearLayout,id:String,s:String,selected:Boolean=false,fn:()->Unit):TextView{
        val b=label(s,if(s.length>14)13 else 14,if(selected)ink else skin.ink,selected).apply{
            tag="d28_"+id;minHeight=dp(43);gravity=Gravity.CENTER;isSelected=selected
            background=a.plate15(if(selected)(ink and 0xffffff) or 0x1e000000 else 0x101b3448,
                if(selected)ink else skin.border,minOf(14,skin.corners))
            setOnClickListener{IslandAlerts.haptic(it);fn()}
        }
        cell(r,b);return b
    }
    private fun card(title:String,right:Boolean=false):LinearLayout{
        val box=column()
        box.background=a.plate15(skin.panel,skin.border,skin.corners)
        box.setPadding(dp(7),dp(8),dp(7),dp(9))
        box.addView(label(title,15,ink,true))
        (if(right)second else first).addView(box,LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(3),dp(5),dp(3),dp(5))})
        return box
    }
    private fun change(x:Detail28){
        plan=x;plan.save(a,p);draw(false)
    }
    private fun toggle(b:LinearLayout,id:String,title:String,on:Boolean,action:(Boolean)->Detail28){
        val r=row(b)
        cell(r,label(title),2.7f)
        key(r,id,if(on)"ON" else "OFF",on){change(action(!on))}.contentDescription=title+if(on)" on" else " off"
    }
    private fun slider(b:LinearLayout,id:String,title:String,n:Int,fn:(Int)->Detail28){
        val r=row(b)
        cell(r,label(title),3f)
        val value=label(n.toString(),15,ink,true).apply{gravity=Gravity.END}
        cell(r,value)
        val bar=SeekBar(a).apply{
            tag="d28_"+id;max=100;progress=n;contentDescription=title
            progressTintList=ColorStateList.valueOf(ink);thumbTintList=ColorStateList.valueOf(ink)
        }
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(v:SeekBar){}
            override fun onProgressChanged(v:SeekBar,z:Int,user:Boolean){value.text=z.toString();if(user){plan=fn(z);plan.save(a,p)}}
            override fun onStopTrackingTouch(v:SeekBar){draw(false)}
        })
        b.addView(bar,-1,dp(36))
    }
    private fun capture(){
        val b=card("01    Camera picture")
        toggle(b,"master","Vivid Detail",plan.enabled){plan.copy(enabled=it)}
        line(b,"Standard video   /   "+IslandDesk.name(p)+"\n"+if(plan.enabled)"Active on your next SDR take. Your manual settings take priority." else "Off. The previous camera settings apply.")
        if(plan.enabled){
            toggle(b,"native","Use phone tone mapping",plan.nativeTone){plan.copy(nativeTone=it)}
            line(b,"Use the lens’s built-in contrast. Switch off to use the earlier DU curve. Saved light settings stay in control.")
            if(p==DevelopUgandaCameraPage.INTERVIEW){
                toggle(b,"cadence","Limit live tracking load",plan.cadence){plan.copy(cadence=it)}
                line(b,"Space out preview analysis while filming. The recorded graphics still use the saved video.")
            }
        }
        val o=card("02    After recording",true)
        if(plan.enabled){
            toggle(o,"auto","Finish the delivery video",plan.auto){plan.copy(auto=it)}
            line(o,"One pass before branding or interview graphics. Clean-only recording stays clean. Save a copy without graphics in Review.")
            toggle(o,"monitor","Check motion and sound",plan.monitor){plan.copy(monitor=it)}
            line(o,"Warn about long frame intervals and sound that ends early.")
        }
        key(row(o),"go","Adjust the picture   ›",true){page=1;draw()}
        key(row(o),"restore","Restore defaults"){change(Detail28())}
    }
    private fun finish(){
        val b=card("01    Picture style")
        if(!plan.enabled){key(row(b),"enable","Turn on Vivid Detail"){change(plan.copy(enabled=true))};return}
        for(pair in Detail28.recipes.entries.chunked(2)){
            val r=row(b)
            for((name,v) in pair){
                val preset=plan.copy(fine=v.fine,structure=v.structure,colour=v.colour,light=v.light)
                key(r,name,name,plan==preset){change(preset)}
            }
        }
        line(b,"Interior lifts dim faces. Distance strengthens fine outlines and local contrast. All changes stay fixed throughout the take.")
        toggle(b,"guard","Protect smooth areas",plan.guard){plan.copy(guard=it)}
        line(b,"Limit noise on walls and in low light. Edge limits stay active in every style.")
        val o=card("02    Adjust the saved picture",true)
        slider(o,"edge","Fine detail",plan.fine){plan.copy(fine=it)}
        slider(o,"structure","Local contrast",plan.structure){plan.copy(structure=it)}
        slider(o,"colour","Colour depth",plan.colour){plan.copy(colour=it)}
        slider(o,"light","Midtone lift",plan.light){plan.copy(light=it)}
        key(row(o),"review","Review last take   ›",true){page=2;draw()}
    }
    private fun review(){
        val source=prefs.getString("source",null)?.let{Uri.parse(it)}
        val b=card("01    Last recording")
        if(source==null){
            line(b,"Film a video on this camera first. Your original and the saved copy will be available here.")
            key(row(b),"back","Back to camera"){dialog.dismiss()};return
        }
        line(b,prefs.getString("report",null) ?: "Timing check unavailable")
        prefs.getString("notice",null)?.let{line(b,it,0xffffb269.toInt())}
        val o=card("02    Save without graphics",true)
        if(banner.isNotEmpty())line(o,banner,ink)
        val running=work
        if(running!=null){
            val status=line(o,"Finishing video…")
            val cancel=key(row(o),"cancel","Cancel export"){
                if(!running.publishing){running.cancel();work=null;banner="Cancelled. Original kept.";draw()}
            }
            status.post(object:Runnable{override fun run(){
                if(!dialog.isShowing || running!==work)return
                status.text=if(running.publishing)"Checking file…" else "Finishing    "+(running.progress()?.let{"$it %"} ?: "…")
                cancel.isEnabled=!running.publishing
                status.postDelayed(this,450)
            }})
            return
        }
        val view=PlayerView(a).apply{tag="d28_player";setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)}
        b.addView(view,-1,dp(if(wide)315 else 214))
        val message=line(b,"Original")
        fun play(u:Uri,copy:Boolean){
            runCatching{
                val player=exo ?: ExoPlayer.Builder(a).build().also{exo=it;view.player=it}
                val pos=player.currentPosition.coerceAtLeast(0L)
                val playing=player.isPlaying
                player.setMediaItem(MediaItem.fromUri(u),pos)
                player.prepare();player.playWhenReady=playing
                message.text=if(copy)"Last saved copy" else "Original"
            }.onFailure{message.text="Playback unavailable"}
        }
        play(source,false)
        val r=row(b)
        key(r,"original","Original"){play(source,false)}
        prefs.getString("copy",null)?.let{str->key(r,"copy","Saved copy"){play(Uri.parse(str),true)}}
        line(o,"Detail "+plan.fine+"   /   Contrast "+plan.structure+"\nColour "+plan.colour+"   /   Lift "+plan.light)
        line(o,"Save a full-size SDR copy to Movies/develop.uganda. Keep this panel open. The original stays in your gallery.")
        if(plan.active){
            key(row(o),"render","Save detail copy",true){
                val job=ClarityExport.Task(a,source,ClarityStyle(),detail=plan){outcome->
                    work=null
                    banner=outcome.fold({uri->
                        if(prefs.getString("source",null)==source.toString())prefs.edit().putString("copy",uri.toString()).apply()
                        "Saved to Movies. Compare below the player."
                    },{it.message ?: "Export failed. Original kept."})
                    if(dialog.isShowing)draw()
                }
                work=job;banner="";draw();job.start()
            }
        }else line(o,"Turn on a picture style in Finish.")
        key(row(o),"style","Change style"){page=1;draw()}
    }
    private fun draw(top:Boolean=true){
        val y=if(top)0 else scroll.scrollY
        exo?.release();exo=null
        nav.removeAllViews();content.removeAllViews()
        listOf("Capture","Finish","Review").forEachIndexed{i,title->
            key(nav,"page"+i,title,page==i){if(work==null){page=i;draw()}}.isEnabled=work==null
        }
        first=content;second=content
        if(wide){val r=row(content);r.gravity=Gravity.TOP;first=column();second=column();cell(r,first);cell(r,second)}
        when(page){0->capture();1->finish();else->review()}
        scroll.post{scroll.scrollTo(0,y)}
    }
    fun show(){
        if(a.studioRecording()){Toast.makeText(a,"Finish the take first",Toast.LENGTH_SHORT).show();return}
        root.setBackgroundColor(skin.page);root.setPadding(dp(10),dp(12),dp(10),dp(8))
        val h=row(root)
        cell(h,label("Vivid Detail",22,skin.ink,true),2.7f)
        key(h,"close","Done"){dialog.dismiss()}
        root.addView(nav,-1,-2);scroll.addView(content,-1,-2);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        dialog.setOnDismissListener{
            exo?.release();exo=null;work?.cancel();work=null
            if(entry.enabled!=plan.enabled || entry.nativeTone!=plan.nativeTone)a.applyDetail28()
        }
        dialog.show()
        dialog.window?.apply{setBackgroundDrawable(ColorDrawable(skin.page));setLayout(-1,-1)}
        root.setOnApplyWindowInsetsListener{v,i->v.setPadding(dp(10)+i.systemWindowInsetLeft,dp(12)+i.systemWindowInsetTop,dp(10)+i.systemWindowInsetRight,dp(8)+i.systemWindowInsetBottom);i}
        root.requestApplyInsets();draw()
    }
}
