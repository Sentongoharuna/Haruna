package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.*
import android.widget.*
import java.util.WeakHashMap

// Kept outside Look20 so presets, library files and quick comparisons cannot tint the finder.
internal data class Finder952(val dim:Int=20,val fill:Int=0,val rings:Boolean=true){
    val shadeAlpha get()=dim.coerceIn(0,85)*255/100
    val buttonAlpha get()=fill.coerceIn(0,100)*255/100
    fun includeIn(editor:android.content.SharedPreferences.Editor)=editor
        .putInt("finder.dim",dim).putInt("finder.buttons",fill).putBoolean("finder.rings",rings)
    companion object{
        fun read(c:Context):Finder952{
            val p=LensGlass16.prefs(c)
            val t=Glass992.active(c)
            return Finder952(p.getInt("finder.dim",if(t==null)20 else 0).coerceIn(0,85),p.getInt("finder.buttons",if(t==null)0 else 100-t["buttons"]).coerceIn(0,100),p.getBoolean("finder.rings",true))
        }
        fun active(a:Activity)=Session20.currentOwner(a)?.value?.finder?:read(a)
        fun sheet(m:GlassMix16,hasPane:Boolean)=if(hasPane||!m.live)0f else m.shade.coerceIn(0,85)/100f
    }
}

// Style only the action, never its parent. No title, message, contact or image inspection.
internal object Controls952{
    private val installed=WeakHashMap<View,Boolean>()
    fun panelDim(a:Activity,original:Float):Float{
        val mix=LensGlass16.mix(a)
        return if(enabled(a)&&mix.live)Finder952.sheet(mix,LensGlass16.pane(a)!=null) else original
    }
    fun legacy(a:Activity,window:Window,panel:View){
        LiveCoach.attachDialogTitle(window)
        if(CameraPreviewStyle.cameraContext(a)&&enabled(a))GlassSurface16.paint(panel,LensGlass16.mix(a))
    }
    private class Saved(val before:Drawable?,val ring:ToolFace60,val elevation:Float)
    private fun set(v:View,bg:Drawable?,z:Float){
        val l=v.paddingLeft;val t=v.paddingTop;val r=v.paddingRight;val b=v.paddingBottom
        v.background=bg
        if(l!=v.paddingLeft||t!=v.paddingTop||r!=v.paddingRight||b!=v.paddingBottom)v.setPadding(l,t,r,b)
        v.elevation=z
    }
    private fun style(v:View,on:Boolean,fill:Int){
        if(v !is TextView && v !is ImageButton)return
        if(v is EditText || v is CompoundButton || v is CheckedTextView || v is StageTab59)return
        val saved=v.getTag(R.id.du_ring952) as? Saved
        if(!on || !v.isClickable || Cards17.slot(v)!=null || v.getTag(R.id.lens_glass_original)!=null){
            if(saved!=null){
                if(v.background===saved.ring)set(v,saved.before,saved.elevation)
                v.setTag(R.id.du_ring952,null)
            }
            return
        }
        if(v.background is ToolFace60){
            if(saved!=null&&v.background===saved.ring&&saved.ring.buttonFill952!=fill){
                saved.ring.buttonFill952=fill;v.invalidate()
            }
            return
        }
        if(v is TextView && v.textColors.defaultColor.let{androidx.core.graphics.ColorUtils.calculateLuminance(it)<.22})return
        val tag=v.tag as? String
        if(tag==LiveCoach.badgeTag||tag==Beacon95.tag||tag=="is17_pill"||tag=="cine94.record"||
            tag?.startsWith("cards17.")==true||tag=="appearanceSample16"||tag?.startsWith("lens16.")==true||tag?.startsWith("spectrum18.")==true)return
        if(v is TextView && v.compoundDrawables.any{it!=null} && v.background==null)return
        val ring=ToolFace60(v).apply{buttonFill952=fill}
        v.setTag(R.id.du_ring952,Saved(v.background,ring,saved?.elevation?:v.elevation))
        set(v,ring,0f)
    }
    fun paint(root:View,on:Boolean){
        val mix=LensGlass16.mix(root.context)
        val host=root.context as? DevelopUgandaCameraActivity
        val fill=if(host!=null && root===host.window.decorView)Finder952.active(host).buttonAlpha else if(mix.live)mix.fill() else 0
        fun visit(v:View){
            if(v.tag==TouchCoach994.TAG||v.tag=="du.task992"||v.tag=="crystal992"||v.tag=="lens16.card"||v.tag=="spectrum18.field")return
            if(v is android.webkit.WebView || v is android.view.SurfaceView || v is android.view.TextureView ||
                v is androidx.camera.view.PreviewView || v is NumberPicker || v is Spinner || v is ProgressBar ||
                v.tag=="appearanceSample16")return
            if(v is ViewGroup){for(i in 0 until v.childCount)visit(v.getChildAt(i))}
            else style(v,on,fill)
        }
        visit(root)
    }
    fun enabled(a:Activity)=Finder952.active(a).rings&&Glass93.on(a)&&Glass93.get(a,"contrast")==0
    fun install(a:Activity,root:View){
        if(installed.put(root,true)!=null)return
        var last=0L
        var queued=false
        val run=Runnable{
            queued=false
            if(root.isAttachedToWindow && !a.isDestroyed && !a.isFinishing){
                last=SystemClock.elapsedRealtime()
                paint(root,enabled(a))
            }
        }
        // Coalesce changing menus and lists. Never poll, run on preview frames or replace listeners.
        val layout=ViewTreeObserver.OnGlobalLayoutListener{
            if(!queued&&root.hasWindowFocus() && (root.context as? Activity)?.let{!Guidance95.busy(it)}!=false){
                queued=true
                root.postDelayed(run,(last+400-SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            }
        }
        root.viewTreeObserver.addOnGlobalLayoutListener(layout)
        root.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){}
            override fun onViewDetachedFromWindow(v:View){
                if(v.viewTreeObserver.isAlive)v.viewTreeObserver.removeOnGlobalLayoutListener(layout)
                v.removeCallbacks(run);installed.remove(v);v.removeOnAttachStateChangeListener(this)
            }
        })
        root.post(run)
    }
}
