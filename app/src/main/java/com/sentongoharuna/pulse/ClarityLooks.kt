package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.*
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlin.math.roundToInt

internal object ClarityLooks {
    private val guides=listOf(
        "Balanced edge definition for everyday scenes.",
        "Stronger local contrast for type and fine lettering.",
        "Gentler edges and more smoothing for faces.",
        "Wider sampling and colour cleanup for dim scenes.",
        "Emphasise diagonal and structural detail in buildings.",
        "Stronger colour cleanup in low-contrast shadow areas.",
        "Fine texture with light colour cleanup for signs and documents.",
        "Protect bright edges while bringing out detail in darker areas."
    )
    private fun chart():Bitmap {
        val b=Bitmap.createBitmap(140,140,Bitmap.Config.ARGB_8888)
        val c=Canvas(b)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(28,40,51))
        val source=java.util.Random(71)
        for(y in 0..139)for(x in 0..139) {
            val l=if(y<109)46 else 62
            val r=l+source.nextInt(37)-18
            val blue=l+source.nextInt(37)-11
            b.setPixel(x,y,Color.rgb(r,l+6,blue))
        }
        p.color=Color.rgb(202,215,216)
        p.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        p.textSize=26f
        c.drawText("DU  07",11f,37f,p)
        p.strokeWidth=1.35f
        for(i in 0..16) {
            p.color=Color.rgb(102+i*7,114+i*6,120+i*5)
            c.drawLine(12f+i*4,52f,12f+i*3,92f,p)
        }
        p.style=Paint.Style.STROKE
        for(i in 1..6)c.drawCircle(103f,72f,i*3.9f,p)
        p.style=Paint.Style.FILL
        for(i in 0..6) {
            p.color=Color.HSVToColor(floatArrayOf(36f+i*42,.79f,.69f))
            c.drawRect(11f+17*i,113f,26f+17*i,125f,p)
        }
        return b
    }
    /** Never overwrite rate, resolution, focus point, loupe zoom or monitoring marks. */
    fun transfer(from:ClarityStyle,into:ClarityStyle)=into.copy(enabled=from.enabled,sharpen=from.sharpen,
        strength=from.strength,smooth=from.smooth,smoothing=from.smoothing,radius=from.radius,threshold=from.threshold,
        protect=from.protect,halo=from.halo,diagonals=from.diagonals,noiseGuard=from.noiseGuard,texture=from.texture,
        balance=from.balance,colourClean=from.colourClean,colourStrength=from.colourStrength)
    fun show(a:Activity,page:DevelopUgandaCameraPage,changed:()->Unit) {
        val d=a.resources.displayMetrics.density
        fun px(n:Int)=(n*d).roundToInt()
        val skin=InterfaceSkin.active(a)
        val prefs=WorkflowSetup.prefs(a)
        val undo="looks.back.$page"
        val root=WorkflowSetup.column(a)
        val sample=chart()
        val start=Clarity.cameraStyle(a,page)
        var style=start
        val title=WorkflowSetup.title(a,"").apply {
            tag="looks_title";setTextColor(skin.accent);setTypeface(typeface,Typeface.BOLD)
        }
        val hint=WorkflowSetup.title(a,"")
        var index=-1
        var filtered=sample
        val view=object:View(a) {
            val pen=Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c:Canvas) {
                val side=minOf(width*.48f,height-23f*d)
                pen.textAlign=Paint.Align.CENTER;pen.textSize=12*d;pen.typeface=skin.font(false)
                for(i in 0..1) {
                    val x=width*.5f+(if(i==0)-1f else 1f)*(side*.5f+3*d)
                    val rect=RectF(x-side/2f,1f,x+side/2f,side)
                    pen.style=Paint.Style.FILL;pen.color=skin.ink
                    c.drawBitmap(if(i==0)sample else filtered,null,rect,pen)
                    pen.style=Paint.Style.STROKE;pen.strokeWidth=d;pen.color=if(i==0)skin.border else skin.accent
                    c.drawRect(rect,pen)
                    pen.style=Paint.Style.FILL;pen.color=if(i==0)skin.ink else skin.accent
                    c.drawText(if(i==0)"Original chart" else "Filtered chart",x,side+16*d,pen)
                }
            }
        }.apply { tag="looks_chart";importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_YES }
        val grid=StudioTileGrid(a,120,4)
        val groups=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
        val metrics=WorkflowSetup.title(a,"").apply {gravity=Gravity.CENTER;setTextColor(skin.accent)}
        val targets=linkedSetOf(page)
        val action=WorkflowSetup.button(a,"","looks_apply") {}
        fun label() {action.text=if(targets.size==1)"Apply to "+studioName(page) else "Apply to "+targets.size+" cameras"}
        fun refresh() {
            for(i in 0 until grid.childCount)grid.getChildAt(i).isSelected=i==index
            title.text=if(index<0)"Current settings" else ClarityStyle.names[index]
            hint.text=guides.getOrNull(index) ?: "Try a look on the test chart. Your original recordings stay unchanged."
            val result=ClarityImage.sample(sample,style.copy(zoom=1,peaking=false,zebra=false))
            filtered=result.adjusted
            metrics.text="Detail "+(if(style.enabled && style.sharpen)style.strength.toString()+"%" else "off")+
                "   ·   Smooth "+(if(style.enabled && style.smooth)style.smoothing.toString()+"%" else "off")+
                "   ·   Colour "+(if(style.enabled && style.colourClean)style.colourStrength.toString()+"%" else "off")
            view.contentDescription="Test chart before and after. "+metrics.text+". "+result.changed+" pixels adjusted."
            view.invalidate()
        }
        fun update() {
            groups.removeAllViews()
            WorkflowSetup.toggleFor(a,groups,"Clarity filter","looks_filter","Shoot",{style.enabled}) {
                style=style.copy(enabled=it);refresh()
            }
            WorkflowSetup.toggleFor(a,groups,"Shadow colour cleanup","looks_colour","Review",{style.colourClean}) {
                style=style.copy(colourClean=it);refresh()
            }
            val value=WorkflowSetup.title(a,"Colour cleanup amount  ·  "+style.colourStrength+"%")
            groups.addView(value)
            groups.addView(SeekBar(a).apply {
                tag="looks_amount";contentDescription="Shadow colour cleanup amount"
                max=100;progress=style.colourStrength;minimumHeight=px(48)
                progressTintList=android.content.res.ColorStateList.valueOf(skin.accent)
                thumbTintList=progressTintList
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                    override fun onStartTrackingTouch(bar:SeekBar) {}
                    override fun onStopTrackingTouch(bar:SeekBar) {WorkflowTouch.action(bar)}
                    override fun onProgressChanged(bar:SeekBar,v:Int,user:Boolean) {
                        value.text="Colour cleanup amount  ·  $v%"
                        style=style.copy(colourStrength=v)
                        refresh()
                    }
                })
            },LinearLayout.LayoutParams(-1,px(48)))
            refresh()
        }
        root.addView(title)
        root.addView(hint,LinearLayout.LayoutParams(-1,-2).apply {topMargin=px(5)})
        root.addView(view,LinearLayout.LayoutParams(-1,px(164)).apply {topMargin=px(8)})
        root.addView(metrics)
        for((i,name) in ClarityStyle.names.withIndex())grid.addView(WorkflowSetup.button(a,name,"looks_$i") {
            index=i;style=start.preset(i);update()
        }.apply {minHeight=px(48);setPadding(px(3),0,px(3),0)})
        root.addView(grid,LinearLayout.LayoutParams(-1,-2).apply {topMargin=px(8)})
        root.addView(groups,LinearLayout.LayoutParams(-1,-2).apply {topMargin=px(8)})
        root.addView(action)
        label()
        root.addView(WorkflowSetup.title(a,"Also apply to these cameras. This changes the loupe and future Review copies. Each camera keeps its recording preferences.").apply {
            setPadding(0,px(9),0,px(8));setTextColor(DevelopUgandaFivemods8Theme.contentDim)
        })
        for(other in DevelopUgandaCameraPage.entries)if(other!=page) {
            WorkflowSetup.toggleFor(a,root,studioName(other),"looks_to_$other","Prepare",{other in targets}) {
                if(it)targets.add(other) else targets.remove(other)
                label()
            }
        }
        val dialog=WorkflowSetup.sheet(a,studioName(page)+" · Clarity looks",root)
        dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).text="Cancel"
        fun save() {
            val edit=prefs.edit()
            for(mode in targets) {
                val original=Clarity.cameraStyle(a,mode)
                edit.putString("looks.back.$mode",original.encode())
                edit.putString(Clarity.key(mode),transfer(style,original).encode())
            }
            edit.apply();dialog.dismiss();changed()
        }
        action.setOnClickListener {
            WorkflowTouch.action(it)
            if(targets.size==1)save() else DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Apply this Clarity look?")
                .setMessage(targets.joinToString(", ") { mode -> studioName(mode) }+". Each camera can restore its previous look.")
                .setNegativeButton("Cancel",null).setPositiveButton("Apply"){_,_->save()}.show()
        }
        val previous=ClarityStyle.decode(prefs.getString(undo,null))
        if(previous!=null)root.addView(WorkflowSetup.button(a,"Restore previous "+studioName(page)+" look","looks_restore"){
            index=-1;style=transfer(previous,start);update()
            title.text="Previous "+studioName(page)+" settings"
            root.requestRectangleOnScreen(Rect(0,0,root.width,px(190)),true)
        })
        update()
    }
}
