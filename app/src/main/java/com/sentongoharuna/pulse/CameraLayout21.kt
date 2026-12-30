package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.*
import android.view.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import java.util.WeakHashMap

/** Layout sets the amount of equipment on screen. It never changes capture mode or sensor settings. */
internal object CameraLayout21 {
    val names=listOf("Beginner","Intermediate","Pro")
    val captions=listOf("One large dial, photo, video and flip","Paired dials, framing, looks and focus","Precision grid, live telemetry, ISO and shutter")
    fun level(c:Context)=WorkflowSetup.prefs(c).getInt("layout21.level",2).coerceIn(0,2)
    fun choose(a:Activity,i:Int){
        WorkflowSetup.prefs(a).edit().putInt("layout21.level",i.coerceIn(0,2)).apply()
        a.window.decorView.findViewWithTag<ShootingDial>("m4_console")?.arrange()
    }
    fun dialog(a:Activity,done:()->Unit){
        android.app.AlertDialog.Builder(a).setTitle("Camera layout").setSingleChoiceItems(
            names.mapIndexed{i,s->s+"\n"+captions[i]}.toTypedArray(),level(a)){d,i->
            d.dismiss();choose(a,i);done()
        }.setNeutralButton("Card style"){_,_->surfaceDialog(a,done)}.show()
    }
    fun surfaceDialog(a:Activity,done:()->Unit){
        android.app.AlertDialog.Builder(a).setTitle("Cards throughout the app").setItems(arrayOf("Thin outline","Raised 3D")){_,i->
            finish(a,i==1);done()
        }.show()
    }
    fun finish(a:Activity,up:Boolean){
        val look=InterfaceSkin.active(a).copy()
        look.setRaised(up)
        look.basic(!up)
        look.spec.put("unified21",true).put("cameraDepth","Follow app").put("lineCamera","Follow app")
        for(k in listOf("cameraKeys","shells","keyDepth","tabDepth","photoDials"))look.spec.put(k,up)
        WorkflowSetup.prefs(a).edit().putBoolean("switch.raised",up)
            .remove(ModeFaces.key(true)+"deck").remove(ModeFaces.key(false)+"deck").apply()
        InterfaceSkin.install(a,look)
        sync(a.window.decorView,InterfaceSkin.active(a),true)
        a.window.decorView.findViewWithTag<ShootingDial>("m4_console")?.arrange()
        WidgetDeck.refreshHome(a)
    }
    fun refresh30(a:Activity){
        sync(a.window.decorView,InterfaceSkin.active(a),true)
        a.window.decorView.findViewWithTag<ShootingDial>("m4_console")?.arrange()
        a.window.decorView.invalidate()
    }
    fun face(c:Context,selected:Boolean=false,round:Int=14,skin:InterfaceSkin=InterfaceSkin.active(c)):Drawable{
        if(Glass93.on(c) && !skin.basicLines && ColorUtils.calculateLuminance(skin.panel)<.35)return Glass93.action(c,selected)
        val face=StudioCardAppearance.resolve(c,null)
        val edge=if(selected)skin.accent else face.color
        val radius=if(skin.instrument30!=null || skin.basicLines)face.radius else c.px15(round).toFloat()
        val base=face.fill ?: skin.panel
        val fill=if(selected)ColorUtils.blendARGB(base,skin.accent,face.selection)else base
        val rim=GradientDrawable().apply{
            face.copy(color=edge,radius=radius).applyTo(this)
            setColor(if(skin.depth==0)ColorUtils.setAlphaComponent(fill,227) else fill)
        }
        if(!StudioHardware.on(skin) || !skin.flag("keyDepth"))return rim
        val inset=if(face.pattern=="Hidden")0 else face.width
        return LayerDrawable(arrayOf<Drawable>(rim,StudioHardware.plate(skin,StudioHardware.Part.KEY,c.resources.displayMetrics.density,
            (radius-inset).coerceAtLeast(0f),skin.accent,selected))).apply{setLayerInset(1,inset,inset,inset,inset)}
    }
    // ToolFace60 and other custom backgrounds can own their host view. A strong
    // value here would lead back to the weak map key and keep its Activity alive.
    private class Mark(val look: InterfaceSkin, val selected: Boolean, surface: Drawable) {
        val surface = java.lang.ref.WeakReference(surface)
    }
    private val seen=WeakHashMap<View,Mark>()
    private val watchers=WeakHashMap<View,ViewTreeObserver.OnGlobalLayoutListener>()
    fun observe(root:View){
        if(watchers.containsKey(root))return
        val ref=java.lang.ref.WeakReference(root)
        val listener=ViewTreeObserver.OnGlobalLayoutListener{
            ref.get()?.let{v->val skin=InterfaceSkin.active(v.context)
                if(skin.flag("unified21",false))sync(v,skin)
            }
        }
        watchers[root]=listener;root.viewTreeObserver.addOnGlobalLayoutListener(listener)
    }
    // Keep meters, images, the viewfinder, shutter, text input and Android's own controls untouched.
    private fun sync(v:View,s:InterfaceSkin,changed:Boolean=false){
        if(v.tag=="crystal992" || (v.tag as? String)?.startsWith("q14.")==true)return
        // Live glass owns this subtree, including any freshly populated children.
        if(v is LensPane16 && v.usesGlass || v.getTag(R.id.lens_glass_original)!=null)return
        if(v.tag=="power58" || v.tag=="monitor58" || v.tag=="field58_dock" || v.tag=="status57_handle" || v.tag=="mode57_handle" || v.tag=="mode57_hint")return
        if(v is Workflow59 || v is StageTab59 || v is Finder54 || v is LiveIsland || v is Wing30 || v is EditText || v is CompoundButton || v is androidx.camera.view.PreviewView || v is androidx.media3.ui.PlayerView)return
        val bg=v.background
        // Native actions own their ripple mask, icon tint and stateful face. Keep those layers
        // and only ask their renderer for a refresh when the operator changes the shared style.
        val bound=v.getTag(R.id.du_card_role)!=null
        val known=seen[v]
        val changedSkin=known!=null && known.look!==s
        if((changed || changedSkin) && bg is RippleDrawable){
            if(v is TextView && v.getTag(R.id.du_camera_clear_edge)===bg)CameraPreviewStyle.action(v,s.accent,false)
            else if(bound)StudioCardStyle.refresh(v)
            else if(v is TextView && v.isClickable && v.parent is LinearLayout && (v.parent as LinearLayout).tag=="layout21_modes"){
                v.background=face(v.context,v.isSelected,s.corners,s)
            }
        }
        if((bound || v.getTag(R.id.du_camera_clear_edge)!=null) && (known==null || changedSkin || changed)){
            v.background?.let{seen[v]=Mark(s,v.isSelected,it)}
        }
        val card=bg !is RippleDrawable && !bound &&
            (v is LinearLayout || (v is TextView && v.isClickable)) && (bg is GradientDrawable || bg is LayerDrawable)
        if(card && v.tag!="studio_section_tab" && v.tag!="gi4_professional_record_tally" && v.tag!="gi4_record_control_area"){
            val old=seen[v]
            val selected=v.isSelected || v.isActivated
            if(old==null || old.look!==s || old.selected!=selected || old.surface.get()!==bg){
                val l=v.paddingLeft;val t=v.paddingTop;val r=v.paddingRight;val b=v.paddingBottom
                val surface=face(v.context,selected,s.corners.coerceAtLeast(4),s)
                v.background=surface;v.setPadding(l,t,r,b)
                if(v is TextView && ColorUtils.calculateContrast(v.currentTextColor,s.panel)<4.5)v.setTextColor(Color.WHITE)
                seen[v]=Mark(s,selected,surface)
            }
        }
        if(v is ViewGroup)for(i in 0 until v.childCount)sync(v.getChildAt(i),s,changed)
    }
}
