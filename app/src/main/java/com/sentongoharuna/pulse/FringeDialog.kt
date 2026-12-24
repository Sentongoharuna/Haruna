package com.sentongoharuna.pulse

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.roundToInt

class FringeDialog : DialogFragment() {
    private val worker=Executors.newSingleThreadExecutor()
    private val revision=AtomicInteger()
    private var source:FringeCorrection.Source?=null
    private var original:Bitmap?=null
    private var output:Bitmap?=null
    private var pendingSave:Bitmap?=null
    private var autoBusy=false
    private var compare=false
    private var setting=false
    private lateinit var preview:ImageView
    private lateinit var status:TextView
    private lateinit var values:TextView
    private lateinit var red:SeekBar
    private lateinit var blue:SeekBar
    private lateinit var compareButton:Button
    private lateinit var saveButton:Button
    private val pick=registerForActivityResult(ActivityResultContracts.OpenDocument()){it?.let(::load)}
    private val save=registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")){uri ->
        val b=pendingSave
        pendingSave=null
        if(uri!=null && b!=null){
            val resolver=requireContext().contentResolver
            worker.execute {
                val ok=runCatching { requireNotNull(resolver.openOutputStream(uri,"wt")).use { b.compress(Bitmap.CompressFormat.PNG,100,it) } }.getOrDefault(false)
                activity?.runOnUiThread { if(isAdded)status.text=if(ok)"Corrected PNG saved." else "Save failed." }
            }
        }
    }
    private fun bounded(b:Bitmap):Bitmap {
        val ratio=1200.0/max(b.width,b.height)
        return if(ratio>=1)b else Bitmap.createScaledBitmap(b,max(1,(b.width*ratio).roundToInt()),max(1,(b.height*ratio).roundToInt()),true)
    }
    private fun load(uri:Uri){
        val resolver=requireContext().contentResolver
        autoBusy=false
        val n=revision.incrementAndGet()
        status.text="Opening image…"
        worker.execute {
            val b=runCatching {
                val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,bounds) }
                var sample=1
                while(max(bounds.outWidth,bounds.outHeight)/sample>2400)sample*=2
                val decoded=requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888 }) })
                val exif=if(android.os.Build.VERSION.SDK_INT < 24) 1 else runCatching { resolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1) } }.getOrNull() ?: 1
                val m=android.graphics.Matrix()
                when(exif){2->m.setScale(-1f,1f);3->m.setRotate(180f);4->m.setScale(1f,-1f);5->{m.setRotate(90f);m.postScale(-1f,1f)};6->m.setRotate(90f);7->{m.setRotate(-90f);m.postScale(-1f,1f)};8->m.setRotate(-90f)}
                val small=bounded(decoded)
                if(m.isIdentity)small else Bitmap.createBitmap(small,0,0,small.width,small.height,m,true)
            }.getOrNull()
            activity?.runOnUiThread { if(isAdded && revision.get()==n) { if(b==null)status.text="Image could not be opened." else install(b) } }
        }
    }
    private fun install(b:Bitmap){
        revision.incrementAndGet();autoBusy=false;compare=false
        original=bounded(b);source=FringeCorrection.Source.from(requireNotNull(original))
        setting=true;red.progress=24;blue.progress=24;setting=false
        render("Ready. Inspect a high-contrast edge near a corner.")
    }
    private var suppress53=false
    private fun render(note:String="Corrected preview"){
        val s=source?:return
        val r=(red.progress-24)*.25;val b=(blue.progress-24)*.25
        values.text="Red shift "+r+" px   ·   Blue shift "+b+" px"
        val correct53=suppress53
        val n=revision.incrementAndGet();output=null;saveButton.requires953("Wait for a corrected preview before saving.").isEnabled=false
        autoBusy=false
        worker.execute {
            if(revision.get()!=n)return@execute
            val result=s.render(r,b,correct53)
            activity?.runOnUiThread { if(isAdded && revision.get()==n){
                output=result;saveButton.requires953("Wait for a corrected preview before saving.").isEnabled=true;showPreview();status.text=note+" · "+s.w+" × "+s.h
            } }
        }
    }
    private fun showPreview(){preview.setImageBitmap(if(compare)original else output);compareButton.text=if(compare)"Show corrected" else "Show original"}
    override fun onCreateDialog(savedInstanceState:Bundle?):Dialog{
        val ctx=requireContext()
        val page=LinearLayout(ctx).apply{orientation=LinearLayout.VERTICAL
            val pad=DevelopUgandaFivemods8Theme.spacingUnitPx
            setPadding(pad,pad,pad,pad)
            background=DevelopUgandaBroadcastPresentation.workflowPanel()}
        val scroll=ScrollView(ctx).apply{addView(page)}
        fun button(label:String,fn:()->Unit)=Button(ctx).apply{text=label
            DevelopUgandaBroadcastPresentation.workflowAction(this, primary = label == "Save corrected PNG")
            setOnClickListener{fn()}
            page.addView(this,LinearLayout.LayoutParams(-1,-2).apply { topMargin=DevelopUgandaFivemods8Theme.spacingUnitPx/2 })}
        status=TextView(ctx).apply{text="Freeze the camera preview or open a photo. Align red and blue edges to green. Saved stills use up to 1200 pixels on the long edge.";page.addView(this)}
        preview=ImageView(ctx).apply{scaleType=ImageView.ScaleType.FIT_CENTER;page.addView(this,LinearLayout.LayoutParams(-1,(170*resources.displayMetrics.density).toInt()))}
        val tile54=ImageView(ctx).apply{visibility=android.view.View.GONE;page.addView(this,-1,(145*resources.displayMetrics.density).toInt())}
        page.addView(TextView(ctx).apply{text="Drag on the preview for magnification    /    Original     ·     Corrected";setTextColor(android.graphics.Color.WHITE)})
        Studies54.loupe(preview,tile54,{original},{output})
        button("Freeze camera frame"){val b=(activity as? DevelopUgandaCameraActivity)?.fringePreview();if(b!=null)install(b)else status.text="Wait for a live camera preview."}
        button("Open photo"){pick.launch(arrayOf("image/jpeg","image/png","image/webp"))}
        button("Auto align edges"){
            val s=source
            if(s!=null && !autoBusy){autoBusy=true;val n=revision.incrementAndGet();status.text="Estimating radial color shift…"
                worker.execute {val fit=s.estimate();activity?.runOnUiThread {if(isAdded && revision.get()==n){autoBusy=false
                    if(fit!=null){setting=true;red.progress=24+(fit.first*4).roundToInt();blue.progress=24+(fit.second*4).roundToInt();setting=false}
                    render(if(fit==null)"Too few strong outer edges. Adjust manually." else if(fit.first==0.0&&fit.second==0.0)"No improvement detected." else "Estimated channel shifts applied.")
                }}}
            }
        }
        suppress53=WorkflowSetup.prefs(ctx).getBoolean("suppress53",false)
        page.addView(android.widget.CheckBox(ctx).apply{
            text="Reduce red, green and purple edge fringes";isChecked=suppress53
            setOnCheckedChangeListener{_,on->suppress53=on;WorkflowSetup.prefs(ctx).edit().putBoolean("suppress53",on).apply();render()}
        })
        values=TextView(ctx).also { page.addView(it) }
        fun slider(title:String):SeekBar{
            page.addView(TextView(ctx).apply{text=title})
            return SeekBar(ctx).apply{max=48;progress=24;contentDescription=title
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(bar:SeekBar,p:Int,user:Boolean){if(user&&!setting)render()}
                    override fun onStartTrackingTouch(bar:SeekBar){}
                    override fun onStopTrackingTouch(bar:SeekBar){}
                });page.addView(this)}
        }
        red=slider("Red radial shift");blue=slider("Blue radial shift")
        compareButton=button("Show original"){compare=!compare;showPreview()}
        button("Reset shifts"){setting=true;red.progress=24;blue.progress=24;setting=false;compare=false;render()}
        saveButton=button("Save corrected PNG"){output?.let {pendingSave=it;save.launch("Fringe-corrected.png")}}.apply{isEnabled=false}
        listOf(status,values).forEach { DevelopUgandaFivemods8Theme.applyTypeScale(it,13f); it.setTextColor(DevelopUgandaFivemods8Theme.content) }
        return AlertDialog.Builder(ctx).setTitle("Tool 12 · Color fringe correction").setView(scroll).setNegativeButton("Close",null).create()
    }
    override fun onStart() {
        super.onStart()
        resizeTool()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        resizeTool()
    }

    private fun resizeTool() {
        dialog?.window?.let { WorkflowToolPage.sizeDialog(it, requireActivity(), maxWidthDp = 580) }
    }

    override fun onDestroy(){revision.incrementAndGet();worker.shutdown();super.onDestroy()}
}
