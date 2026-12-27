package com.sentongoharuna.pulse

import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.*
import android.widget.*
import androidx.activity.OnBackPressedCallback
import kotlin.math.*

/** A bounded view on the camera deck. No dialog, exposure dim or camera rebind. */
internal class Rail12(private val d:Optical12){
    private val a=d.a
    private val mint=0xff72f5d7.toInt()
    private val gold=0xffffce83.toInt()
    private val white=0xfff3f7fd.toInt()
    private val grey=0xffc3d2e2.toInt()
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density).roundToInt()
    private fun surface(on:Boolean=false)=GradientDrawable().apply{
        cornerRadius=dp(18).toFloat()
        setColor(if(on)0xc3164645.toInt() else 0x96122135.toInt())
        setStroke(dp(1),if(on)mint else 0xff49637a.toInt())
    }
    private fun col()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val root=col()
    private val box=col()
    private val scroller=ScrollView(a).apply{addView(box)}
    private fun row()=LinearLayout(a).also{box.addView(it,-1,-2)}
    private fun text(label:String,size:Int=14,col:Int=grey)=TextView(a).apply{
        text=label;textSize=size.toFloat();setTextColor(col);setPadding(dp(6),dp(4),dp(6),dp(4))
    }
    private fun line(label:String,size:Int=14,col:Int=grey)=text(label,size,col).also{box.addView(it,-1,-2)}
    private fun key(row:LinearLayout,id:String,label:String,on:Boolean=false,go:()->Unit):TextView{
        val b=text(label,14,if(on)mint else white).apply{
            tag="range12.$id";isFocusable=true;gravity=Gravity.CENTER;minHeight=dp(46);background=surface(on)
            setOnClickListener{go()}
        }
        row.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(3),dp(2),dp(3))})
        return b
    }
    private var tab=0
    private val header=LinearLayout(a)
    private val title=text("⠿   DU   /   101.3",13,gold)
    private val note=text("",13,gold)
    private val headline=text("",20,mint).apply{typeface=Typeface.DEFAULT_BOLD}
    private val sub=text("",13,grey)
    private val guide=text("",14,white)
    private val scale=SeekBar(a).apply{max=1000;tag="range12.scale";contentDescription="Continuous zoom"
        progressTintList=android.content.res.ColorStateList.valueOf(mint)
        thumbTintList=android.content.res.ColorStateList.valueOf(gold)}
    private var sliding=false
    private var requested:Float?=null
    private var at=0L
    private var speed=0f
    private var speedLevel get()=d.prefs.getInt("pace",1)
        set(value){d.prefs.edit().putInt("pace",value).apply()}
    private var msg=""
    private var marks=""
    private val ticks=LinearLayout(a)
    private val ruler=object:View(a){
        override fun onDraw(c:Canvas){
            val z=a.range12()?:return
            val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=dp(2).toFloat();color=grey}
            fun x(t:Float)=dp(16)+(width-dp(32))*t
            for(i in 0..40)c.drawLine(x(i/40f),0f,x(i/40f),dp(if(i%5==0)9 else 4).toFloat(),p)
            p.color=mint
            for(l in z.lenses){
                val x=x(Range12.fraction(z.min,z.max,l.ratio));c.drawCircle(x,dp(12).toFloat(),dp(3).toFloat(),p)
            }
            val edge=edge(z)?:return
            if(edge<z.max){p.color=gold;val x=x(Range12.fraction(z.min,z.max,edge));c.drawLine(x,0f,x,height.toFloat(),p)}
        }
    }
    private val overview=object:View(a){
        override fun onDraw(c:Canvas){
            val b=d.wide?:return
            val ratio=(d.wideZoom/a.v273ZoomRatio()).coerceIn(0f,1f)
            val p=Paint(Paint.ANTI_ALIAS_FLAG)
            val w=min(width.toFloat(),height.toFloat()*b.width/b.height)
            val h=w*b.height/b.width
            val r=RectF((width-w)/2,(height-h)/2,(width+w)/2,(height+h)/2)
            c.drawBitmap(b,null,r,p)
            val outline=RectF(r)
            outline.inset(w*(1-ratio)/2,h*(1-ratio)/2)
            p.color=mint;p.style=Paint.Style.STROKE;p.strokeWidth=dp(2).toFloat()
            c.drawRect(outline,p)
            c.drawLine(width/2f-dp(5),height/2f,width/2f+dp(5),height/2f,p)
            c.drawLine(width/2f,height/2f-dp(5),width/2f,height/2f+dp(5),p)
        }
    }
    private val back=object:OnBackPressedCallback(true){override fun handleOnBackPressed(){close()}}
    private fun edge(z:Zoom12)=z.lenses.find{it.id==z.active}?.let{Range12.boundary(it.ratio,d.fresh()?.subject?:100,d.v.scene?.movement?:0)}
    private val run=object:Runnable{
        override fun run(){
            if(d.panel!==this@Rail12)return
            val z=a.range12()
            val now=SystemClock.elapsedRealtime()
            val dt=(now-at).coerceIn(8,65)/1000f;at=now
            if(z!=null&&a.visible101()&&(speed!=0f||requested!=null)){
                val target=requested?:z.z
                val near=z.lenses.any{abs(ln(z.z/it.ratio))<.09f}
                val limit=if(near)1.15f else 2.1f
                val delta=if(speed!=0f)speed*dt else ln(target/z.z).coerceIn(-limit*dt,limit*dt)
                val next=if(speed==0f&&abs(ln(target/z.z))<.008f){requested=null;target}else z.z*exp(delta)
                if(!a.drive12(next)){requested=null;speed=0f}
            }else if(!a.visible101()){requested=null;speed=0f}
            refresh()
            root.postDelayed(this,if(speed!=0f||requested!=null)40 else 250)
        }
    }
    private fun go(z:Float){d.manual();requested=z;msg="";root.removeCallbacks(run);root.post(run)}
    fun show(){
        root.tag="range12.panel"
        root.setPadding(dp(10),dp(6),dp(10),dp(8));root.isClickable=true
        root.background=surface().apply{setColor(0xe207111e.toInt())}
        root.addView(header,-1,-2)
        header.addView(title,LinearLayout.LayoutParams(0,dp(46),1.8f))
        title.gravity=Gravity.CENTER_VERTICAL
        key(header,"done","Done"){close()}
        var dx=0f;var dy=0f
        title.setOnTouchListener{_,e->
            val parent=root.parent as? View?:return@setOnTouchListener false
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{dx=e.rawX-root.x;dy=e.rawY-root.y}
                MotionEvent.ACTION_MOVE->{root.x=(e.rawX-dx).coerceIn(0f,max(0,parent.width-root.width).toFloat())
                    root.y=(e.rawY-dy).coerceIn(0f,max(0,parent.height-root.height).toFloat())}
            };true
        }
        val tabs=LinearLayout(a);root.addView(tabs,-1,-2)
        listOf("Zoom","Light","Assist").forEachIndexed{i,label->
            key(tabs,"page$i",label,i==tab){tab=i;msg="";draw();scroller.scrollTo(0,0)}
        }
        root.addView(note,-1,-2)
        root.addView(scroller,-1,0);(scroller.layoutParams as LinearLayout.LayoutParams).weight=1f

        val size=a.resources.displayMetrics
        val h=min(dp(480),(size.heightPixels*.57f).toInt())
        val w=min(dp(404),size.widthPixels-dp(44))
        a.add101(root,w,h)
        root.post{
            val host=root.parent as? View?:return@post
            root.layoutParams=FrameLayout.LayoutParams(min(w,host.width-dp(12)),min(h,(host.height*.64f).toInt()))
            root.x=max(dp(6),(host.width-w)/2).toFloat();root.y=min(dp(80),host.height/6).toFloat()
            root.translationZ=maxOf(a.studioPreview().z,host.findViewWithTag<View>("gi4_professional_record_tally")?.z?:0f)+dp(16)
            root.bringToFront()
        }
        a.onBackPressedDispatcher.addCallback(back)
        scale.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(b:SeekBar){sliding=true}
            override fun onStopTrackingTouch(b:SeekBar){sliding=false}
            override fun onProgressChanged(b:SeekBar,i:Int,user:Boolean){if(user)a.range12()?.let{go(Range12.zoom(it.min,it.max,i/1000f))}}
        })
        draw();root.post(run)
    }
    fun close(){
        speed=0f;requested=null;root.removeCallbacks(run);back.remove()
        (root.parent as? ViewGroup)?.removeView(root)
        d.wantsWide=false;d.panel=null
    }
    private fun draw(){
        speed=0f;requested=null;sliding=false;box.removeAllViews()
        val tabs=root.getChildAt(1) as LinearLayout
        for(i in 0..2)(tabs.getChildAt(i) as TextView).apply{background=surface(i==tab);setTextColor(if(i==tab)mint else white)}
        box.addView(headline);box.addView(sub)
        d.wantsWide=tab==0
        if(tab==0){
            box.addView(scale,-1,dp(40));box.addView(ruler,-1,dp(18))
            box.addView(ticks,-1,-2)
            val r=row()
            val rocker=key(r,"rocker","−    ◀      DRAG      ▶    +"){speedLevel=(speedLevel+1)%3;draw()}
            rocker.contentDescription="Hold and drag left or right to zoom"
            rocker.setOnTouchListener{view,e->
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE->{
                        d.manual();requested=null
                        speed=Range12.pace(2*e.x/max(1,view.width)-1,speedLevel)
                        view.parent.requestDisallowInterceptTouchEvent(true)
                        if(e.actionMasked==MotionEvent.ACTION_DOWN){root.removeCallbacks(run);root.post(run)}
                    }
                    else->{speed=0f;view.parent.requestDisallowInterceptTouchEvent(false)}
                };true
            }
            key(r,"speed",listOf("Slow","Natural","Fast")[speedLevel]){speedLevel=(speedLevel+1)%3;draw()}
            box.addView(guide)
            box.addView(overview,-1,dp(114))
            line("Saved wide view · estimated centre crop only. Return to 1× to refresh after moving.",12)
            key(row(),"steady",if(d.on("tele"))"Tele stabilisation · On" else "Tele stabilisation · Off",d.on("tele")){
                if(a.studioRecording()){msg="Choose stabilisation before recording";refresh()}
                else {d.toggle("tele");msg=a.steady12(d.on("tele"));draw()}
            }
            key(row(),"burst",if(a.zoomBurstActive())"Release zoom burst" else "Zoom burst  ·  JPEG photo"){a.toggleZoomBurst();close()}
        }else if(tab==1){
            box.addView(guide)
            val r=row()
            for(i in listOf(-1,1))key(r,"ev$i",if(i<0)"− EV step" else "+ EV step"){msg=if(d.changeEv(i))"EV step requested" else "EV held or at limit";refresh()}
            key(row(),"meter","Meter on selected face"){msg=a.light12("face",d.v.target?.takeIf{d.fresh()?.face==true&&d.v.mode in listOf(1,2,4)});refresh()}
            key(row(),"auto","Return to auto metering"){msg=a.light12("free",null);refresh()}
            line("Anti-banding   /   Auto exposure",13,gold)
            val f=row()
            listOf(0,50,60).forEach{hz->key(f,"hz$hz",if(hz==0)"Auto" else "$hz Hz"){msg=a.light12(hz.toString(),null);refresh()}}
            line("Use the nearest compatible shutter speed at your capture rate. LED drivers can still cause banding.",12)
        }else{
            fun toggle(r:LinearLayout,k:String,label:String)=key(r,k,label+" · "+if(d.on(k))"On" else "Off",d.on(k)){
                d.toggle(k);msg="";draw()
            }
            key(row(),"hold",if(d.holding)"Release face size" else "Hold face size",d.holding){d.toggleHold();msg="";draw()}
            row().let{toggle(it,"face","Face meter");toggle(it,"protect","Highlights")}
            row().let{toggle(it,"iso","Live ISO");toggle(it,"wb","Steady WB")}
            toggle(row(),"shadows","Photo copy shadow lift")
            line("Choose Shutter priority in Controls for Live ISO. Manual ISO and explicit locks take priority. Tap a face in the preview to select it.",13)
            line("Highlights can lower exposure by two steps in preview. Steady WB holds stable automatic colour and releases after a sustained shift. Shadow lift affects Detail → Photo copy only.",13)
            key(row(),"reset","Restore assist defaults"){if(!a.studioRecording()){d.reset();msg="";draw()}else{msg="Reset after the current take";refresh()}}
        }
        refresh()
    }
    fun refresh(){
        val z=a.range12()?:return
        fun set(t:TextView,s:String){if(t.text.toString()!=s)t.text=s}
        set(note,msg.ifEmpty{d.status});note.visibility=if(note.text.isEmpty())View.GONE else View.VISIBLE
        val l=d.fresh()
        if(tab==0){
            val native=z.lenses.find{it.id==z.active}
            val ratio=MainZoomReading.ratio(z.z)
            set(headline,"$ratio   ·   "+Range12.source(native?.ratio,z.z,z.crop))
            val edge=edge(z)
            set(sub,if(edge==null)"Lens unconfirmed   ·   "+if(z.max==z.min)"Fixed zoom" else "Range "+MainZoomReading.ratio(z.min)+" – "+MainZoomReading.ratio(z.max)
                else "Lens "+z.active+"   ·   "+if(z.z>=edge)"Detail risk" else "Detail risk near "+MainZoomReading.ratio(edge))
            if(!sliding)scale.progress=(Range12.fraction(z.min,z.max,z.z)*1000).roundToInt()
            scale.isEnabled=z.min<z.max
            ruler.invalidate()
            val stops=z.lenses.map{it.ratio.coerceIn(z.min,z.max)}.distinctBy{(it*100).roundToInt()}
            if(marks!=stops.toString()){
                marks=stops.toString();ticks.removeAllViews()
                stops.forEachIndexed{i,r->key(ticks,"lens$i",MainZoomReading.ratio(r)){go(r)}}
            }
            val lens=d.v.scene?.lens
            val pick=Lens102.pick(z.lenses,z.z,lens?.iso?:0,lens?.distance?:0f)
            set(guide,if(pick==null)"Use the scale or drag the rocker." else "Suggested   "+MainZoomReading.ratio(pick.ratio)+"  ·  "+if((lens?.iso?:0)>700)"low light" else "reach & focus")
            overview.visibility=if(d.wide==null)View.GONE else View.VISIBLE;overview.invalidate()
        }else if(tab==1){
            set(headline,if(l==null)"Waiting for analysis" else (if(l.face)"Face" else "Subject")+"  "+l.subject+"    Surround  "+l.surround)
            set(sub,if(l==null)"Check Analysis in Detail & focus." else "Highlights  "+l.bright+"%   ·   Shadows  "+l.dark+"%   ·   "+if(l.mixed)"Mixed light likely" else "EV  "+(if(l.ev>0)"+" else "")+l.ev)
            set(guide,(l?.advice?:"")+"\n"+Range12.lightHz(z.hz))
        }else{
            set(headline,"Capture assistance")
            set(sub,a.proFrameReading())
        }
    }
}
