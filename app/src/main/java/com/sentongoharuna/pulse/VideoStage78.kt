package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.WeakHashMap
import kotlin.math.min

/** No retained video in the Island. Subscribe only while attached, opt in again on every call. */
internal class VideoTile78(ctx:Context):ImageView(ctx){
    companion object{
        private val tiles=WeakHashMap<VideoTile78,Boolean>()
        fun clear(){tiles.keys.toList().forEach{it.visibility=GONE;it.setImageDrawable(null)}}
        fun publish(frame:Bitmap){
            for(tile in tiles.keys.toList()){
                if(!Call76.locked(tile.context) && tile.windowVisibility==VISIBLE){
                    tile.visibility=VISIBLE;tile.setImageBitmap(frame)
                }else{tile.visibility=GONE;tile.setImageDrawable(null)}
            }
        }
    }
    init{
        contentDescription="Live DU video · return to call";visibility=GONE
        background=ctx.shape76(night76,line76,18);clipToOutline=true;scaleType=ScaleType.CENTER_CROP
        tap76{context.startActivity(Intent(context,IslandLanCallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))}
    }
    override fun onAttachedToWindow(){super.onAttachedToWindow();tiles[this]=true}
    override fun onDetachedFromWindow(){tiles.remove(this);visibility=GONE;setImageDrawable(null);super.onDetachedFromWindow()}
    override fun onDraw(c:Canvas){if(!Call76.locked(context))super.onDraw(c)}
}
internal class VideoGlyph78(ctx:Context,val key:String):View(ctx){
    var ink=mint76
        set(value){field=value;invalidate()}
    var crossed=false
        set(value){field=value;invalidate()}
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=1.8f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
    override fun onDraw(c:Canvas){
        p.color=ink
        val scale=min(width,height)/26f;c.save();c.translate(width*.5f-12*scale,height*.5f-12*scale);c.scale(scale,scale)
        fun l(x:Int,y:Int,x2:Int,y2:Int)=c.drawLine(x.toFloat(),y.toFloat(),x2.toFloat(),y2.toFloat(),p)
        when(key){
            "mic"->{c.drawRoundRect(9f,2f,15f,15f,3f,3f,p);c.drawArc(5f,5f,19f,19f,0f,180f,false,p);l(12,19,12,22);l(8,22,16,22)}
            "cam"->{c.drawRoundRect(2f,5f,15f,19f,3f,3f,p);l(15,10,22,6);l(22,6,22,18);l(22,18,15,14)}
            "flip"->{c.drawArc(3f,3f,21f,21f,193f,136f,false,p);c.drawArc(3f,3f,21f,21f,13f,136f,false,p)
                l(20,3,20,8);l(20,8,15,8);l(4,21,4,16);l(4,16,9,16);c.drawCircle(12f,12f,2f,p)}
            "end"->{p.strokeWidth=5f;c.drawArc(3f,10f,21f,22f,197f,146f,false,p);p.strokeWidth=1.8f}
        }
        if(crossed)l(2,2,22,22)
        c.restore()
    }
}
internal class VideoStage78(private val a:IslandLanCallActivity,val action:(String)->Unit){
    val root=a.row76(true).apply{visibility=View.GONE;tag="du78_stage"}
    private val top=a.row76()
    private val bottom=a.row76()
    private val projects=a.row76()
    private val extra=a.row76()
    private val stage=FrameLayout(a).apply{setBackgroundColor(0xff050c15.toInt());tag="du78_stage_image"}
    private val remote=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER;tag="du78_remote";contentDescription="Incoming video"}
    private val self=ImageView(a).apply{scaleType=ImageView.ScaleType.CENTER_CROP;tag="du78_self";contentDescription="Your camera preview"}
    private val waiting=a.type76("Waiting for video",16,hint76,true).apply{gravity=Gravity.CENTER;maxLines=3}
    private val title=a.type76("",16,ice76,true).apply{pad76(8,0)}
    private val info=a.type76("",12,mint76,true).apply{
        background=a.shape76(0xd9091b26.toInt(),0,13);pad76(10,5);tap76{action("quality")}
    }
    private val mine=a.type76("YOU",10,ice76,true).apply{pad76(7,3);background=a.shape76(0xaa07131f.toInt(),0,9)}
    private val help=a.type76("",13,ice76,true).apply{
        pad76(10,5);background=a.shape76(0xde0b1927.toInt(),0,12);maxLines=2
    }
    private val names=mutableMapOf<String,TextView>()
    private val glyphs=mutableMapOf<String,VideoGlyph78>()
    private fun d(n:Int)=a.dp76(n)
    private fun chip(key:String,title:String)=a.btn76(title){action(key)}.apply{
        tag="du78_"+key;textSize=13f;minHeight=d(41);pad76(4,3);names[key]=this
    }
    private fun tool(key:String,label:String,tint:Int=ice76){
        val box=a.row76(true).apply{
            gravity=Gravity.CENTER;tag="du78_"+key
            background=a.shape76(if(key=="end")0xff572332.toInt() else slate76,if(key=="end")0xff87404b.toInt() else line76,16)
            tap76{action(key)}
        }
        val icon=VideoGlyph78(a,key).apply{ink=tint};glyphs[key]=icon
        val name=a.type76(label,12,tint,true).apply{gravity=Gravity.CENTER};names[key]=name
        box.add76(icon,26,25);box.add76(name,h=18)
        bottom.add76(box,0,56,1f,3)
    }
    private fun overlay(v:View,w:Int,h:Int,g:Int,edge:Int=10){
        stage.addView(v,FrameLayout.LayoutParams(if(w>0)d(w) else w,if(h>0)d(h) else h,g).apply{setMargins(d(edge),d(edge),d(edge),d(edge))})
    }
    init{
        top.add76(a.type76("●",14,mint76),14,38)
        top.add76(title,0,42,1f)
        top.add76(chip("island","Island"),83,42,m=2)
        top.add76(chip("pip","Float"),65,42,m=2)
        root.add76(top,m=2)
        stage.background=a.shape76(0xff040c15.toInt(),line76,20);stage.clipToOutline=true
        overlay(waiting,-1,-1,Gravity.CENTER);overlay(remote,-1,-1,Gravity.CENTER,0)
        self.background=a.shape76(slate76,line76,13);self.clipToOutline=true
        overlay(self,86,106,Gravity.TOP or Gravity.END)
        overlay(mine,-2,-2,Gravity.TOP or Gravity.END,15)
        overlay(info,-2,-2,Gravity.START or Gravity.TOP)
        overlay(help,-2,-2,Gravity.BOTTOM or Gravity.START)
        root.add76(stage,-1,0,1f,2)
        tool("mic","Mic");tool("cam","Camera");tool("flip","Flip");tool("end","End call",0xffffaab0.toInt())
        root.add76(bottom)
        for((id,t) in listOf("scene" to "Scene","captions" to "Captions","voice" to "Voice only","options" to "More"))
            extra.add76(chip(id,t),0,45,1f,3)
        root.add76(extra)
        projects.add76(chip("share86","Share screen"),0,44,1f,3)
        projects.add76(chip("file86","Files"),0,44,1f,3)
        root.add76(projects)
        names["pip"]?.visibility=if(a.pipAvailable78())View.VISIBLE else View.GONE
        stage.addOnLayoutChangeListener{_,l,t,r,b,_,_,_,_->
            val height=((b-t)*.40f).toInt().coerceIn(d(48),d(168))
            val width=min((r-l)/3,(height*.82f).toInt())
            if(width>0 && (self.layoutParams.width!=width || self.layoutParams.height!=height))
                self.layoutParams=self.layoutParams.apply{this.width=width;this.height=height}
        }
        remote.tap76{action("fit")}
    }
    private var fill=false
    fun fit(){fill=!fill;remote.scaleType=if(fill)ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER}
    fun local(b:Bitmap,front:Boolean){
        self.scaleX=if(front)-1f else 1f;self.setImageBitmap(b)
        self.visibility=View.VISIBLE;mine.visibility=View.VISIBLE
    }
    fun hideSelf(){self.visibility=View.GONE;mine.visibility=View.GONE;self.setImageDrawable(null);mine.text="YOU"}
    fun peer(b:Bitmap){waiting.visibility=View.GONE;remote.setImageBitmap(b)}
    fun clearPeer(s:String){
        remote.setImageDrawable(null);waiting.text=s;waiting.visibility=View.VISIBLE;VideoTile78.clear()
    }
    fun compact(pip:Boolean,typing:Boolean){
        for(v in listOf(top,extra,projects,help,info))v.visibility=if(pip || typing)View.GONE else View.VISIBLE
        bottom.visibility=if(pip)View.GONE else View.VISIBLE
        if(pip){self.visibility=View.GONE;mine.visibility=View.GONE}
    }
    fun sharing86(active:Boolean){names["share86"]?.text=if(active)"Stop sharing" else "Share screen"}
    fun update(cam:Boolean,muted:Boolean,island:Boolean,scene:String,quality:String,state:String,cc:Boolean){
        title.text="@"+a.remote()
        info.maxWidth=(a.resources.displayMetrics.widthPixels-a.dp76(130)).coerceAtLeast(a.dp76(150))
        info.text=quality
        help.text=state;help.visibility=if(state.isBlank() || a.pip78())View.GONE else View.VISIBLE
        names["mic"]?.text=if(muted)"Mic off" else "Mic on"
        names["cam"]?.text=if(cam)"Cam on" else "Cam off"
        glyphs["mic"]?.crossed=muted;glyphs["mic"]?.ink=if(muted)warm76 else mint76
        glyphs["cam"]?.crossed=!cam;glyphs["cam"]?.ink=if(cam)mint76 else warm76
        names["island"]?.text=if(island)"Island on" else "Island off"
        names["scene"]?.text=scene;names["captions"]?.text=if(cc)"Stop CC" else "Captions"
        if(!cam)hideSelf()
    }
}
