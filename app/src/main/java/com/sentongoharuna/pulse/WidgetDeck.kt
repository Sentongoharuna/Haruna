package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews

/** Launcher and workspace can each inherit Interface Studio or keep a fixed style. */
internal enum class WidgetDeck(
    val style:ConsoleStyle, val layout:Int, val panel:Int, val key:Int,
    val job:String, val target:Class<out Activity>
) {
    LENS(ConsoleStyle.CERAMIC, R.layout.du_mode_widget, R.drawable.mw_ceramic_panel, R.drawable.mw_ceramic_key,
        "Run sheet",ProductionRunSheetActivity::class.java),
    PLAN(ConsoleStyle.LINES, R.layout.du_mode_lines, R.drawable.mw_lines_panel, R.drawable.mw_lines_key,
        "Shot plan",DevelopUgandaV269SmartStoryDeskActivity::class.java),
    PADS(ConsoleStyle.SAMPLER, R.layout.du_mode_sampler, R.drawable.mw_sampler_panel, R.drawable.mw_sampler_key,
        "Live cut",DevelopUgandaV264LiveCutDirectorActivity::class.java),
    CHANNEL(ConsoleStyle.MIXER, R.layout.du_mode_mixer, R.drawable.mw_mixer_panel, R.drawable.mw_mixer_key,
        "Audio guard",DevelopUgandaAudioGuardCameraActivity::class.java),
    GAUGE(ConsoleStyle.DASH, R.layout.du_mode_dash, R.drawable.mw_dash_panel, R.drawable.mw_dash_key,
        "Health",DevelopUgandaCameraHealthActivity::class.java),
    REELS(ConsoleStyle.TAPE, R.layout.du_mode_tape, R.drawable.mw_tape_panel, R.drawable.mw_tape_key,
        "Director",LocalDirectorMonitor::class.java);

    val accent get()=if(this==PLAN)0xff86e6ff.toInt() else style.tones[3]
    val lightKeys get()=this==PADS || this==REELS

    // These keys are explicitly android.widget.TextView in XML so AppCompat
    // cannot replace them when a host inflates with its own activity context.
    fun applyTo(card:RemoteViews,root:Int,vararg keys:Int){
        card.setInt(root,"setBackgroundResource",panel)
        for(id in keys){
            card.setInt(id,"setBackgroundResource",key)
            card.setTextColor(id,if(lightKeys)0xff151d22.toInt() else 0xfff2f8ff.toInt())
        }
    }

    fun meter(tile:RemoteViews,ratio:Float?,color:Int,compact:Boolean){
        val id=if(compact || this==LENS || this==GAUGE || this==REELS)R.id.mw_glyph_start else R.id.mw_glyph_end
        tile.setImageViewBitmap(id,draw(ratio,color,compact))
        tile.setViewVisibility(id,View.VISIBLE)
    }

    // The host renders only standard RemoteViews. Static artwork carries no invented
    // values. Only measured storage and battery readings have a proportional scale.
    private fun draw(ratio:Float?,color:Int,compact:Boolean):Bitmap {
        val px=if(compact)68 else if(ratio==null)96 else 176
        val b=Bitmap.createBitmap(px,px,Bitmap.Config.ARGB_8888)
        val c=Canvas(b)
        if(ratio==null){
            ConsoleBadge(style).apply { setBounds(px/7,px/7,px-px/7,px-px/7);draw(c) }
            return b
        }
        val f=ratio.coerceIn(0f,1f)
        c.scale(px/100f,px/100f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val ink=0xff11151b.toInt()
        val metal=0xffc6d0d5.toInt()
        val mid=0xff62707c.toInt()
        fun disc(x:Float,y:Float,r:Float,t:Int){
            p.color=t;c.drawCircle(x,y,r,p)
        }
        fun line(x:Float,y:Float,u:Float,v:Float,w:Float,t:Int){
            p.color=t;p.strokeWidth=w;c.drawLine(x,y,u,v,p)
        }
        fun slab(x:Float,y:Float,w:Float,h:Float,r:Float,t:Int){
            p.color=t;c.drawRoundRect(x,y,x+w,y+h,r,r,p)
        }
        when(this){
            LENS->{
                c.translate(50f,50f)
                ConsoleArt(style).dial(c,f,color,false)
            }
            PLAN->{
                for(i in 0..20){
                    val x=5f+i*4.5f
                    line(x,if(i%5==0)26f else 34f,x,44f,1f,if(i<=20*f)color else mid)
                }
                val x=5f+90*f
                line(5f,53f,95f,53f,2f,mid)
                line(5f,53f,x,53f,4f,color)
                line(x,45f,x,69f,2f,Color.WHITE)
                disc(x,70f,3f,color)
            }
            PADS->{
                for(i in 0..15){
                    val x=5f+23*(i%4)
                    val y=74f-23*(i/4)
                    slab(x,y+3,20f,20f,4f,ink)
                    slab(x,y,20f,20f,4f,0xff564842.toInt())
                    val fill=(f*16-i).coerceIn(0f,1f)*20
                    if(fill>0)slab(x,y+20-fill,20f,fill,3f,color)
                    line(x+4,y+2,x+16,y+2,1f,metal)
                }
            }
            CHANNEL->{
                slab(32f,3f,36f,94f,4f,ink)
                for(i in 0..16){
                    val y=10f+5*i
                    line(if(i%4==0)14f else 20f,y,29f,y,1.6f,metal)
                    line(71f,y,81f,y,3.5f,if(16-i<16*f)color else mid)
                }
                val y=90f-80*f
                line(50f,10f,50f,90f,4f,mid)
                line(50f,90f,50f,y,4f,color)
                slab(29f,y-8,42f,19f,3f,mid)
                slab(29f,y-9,42f,16f,3f,metal)
                line(29f,y-7,71f,y-7,2f,Color.WHITE)
                line(29f,y,71f,y,3f,ink)
            }
            GAUGE->{
                disc(50f,50f,48f,mid);disc(50f,50f,46f,metal)
                disc(50f,50f,44f,ink)
                c.translate(50f,50f)
                c.save();c.rotate(-126f)
                for(i in 0..30){
                    line(0f,-41f,0f,if(i%5==0)-31f else -37f,if(i%5==0)2.6f else 1.2f,if(i<=30*f)color else metal)
                    c.rotate(8.4f)
                }
                c.restore();c.rotate(252f*f-126f)
                line(0f,8f,0f,-34f,3.5f,color)
                disc(0f,0f,7f,metal);disc(0f,0f,4f,ink)
            }
            REELS->{
                for(x in listOf(26f,74f)){
                    disc(x,39f,23f,ink);disc(x,39f,21f,metal)
                    disc(x,39f,19f,mid)
                    c.save();c.translate(x,39f);c.rotate(360*f)
                    repeat(5){disc(0f,-12.5f,5f,ink);c.rotate(72f)}
                    disc(0f,0f,6f,metal);disc(0f,0f,2.7f,ink)
                    c.restore()
                }
                line(7f,74f,93f,74f,4f,mid)
                line(7f,74f,7f+86*f,74f,4f,color)
                slab(4f+86*f,67f,6f,14f,1f,Color.WHITE)
            }
        }
        return b
    }

    companion object {
        // Match the launcher inflater. An AppCompat activity can substitute its own
        // TextView and its background setter cannot be called through RemoteViews.
        fun inflate(card:RemoteViews,host:android.view.ViewGroup):View =
            card.apply(host.context.applicationContext,host)

        fun saved(c:Context,here:Boolean):WidgetDeck?{
            val name=WorkflowSetup.prefs(c).getString(ModeFaces.key(here)+"deck",null)
            return entries.firstOrNull { it.style.name==name }
        }
        fun current(c:Context,here:Boolean)=saved(c,here) ?: entries.first{it.style==InterfaceSkin.active(c).deck}
        fun refreshHome(c:Context){
            val app=c.applicationContext
            ModeFaces.refresh(app)
        Panel58.refresh(app)
            FieldWidgets.worker.execute {
                for(kind in FieldWidgetKind.entries)runCatching{FieldWidgets.refreshInstalled(app,kind)}
                    .onFailure{android.util.Log.w("DU_Widgets","Could not refresh "+kind.name,it)}
            }
        }
    }
}
