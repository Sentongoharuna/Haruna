package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.hardware.camera2.CameraCharacteristics as C
import android.widget.*
import kotlin.math.*

/** Additional entry points inside existing camera controls. No workflow navigation here. */
internal object Capture53 {
    val scenes=linkedMapOf(
        "Architecture" to listOf(82,74,42,18,72,16,21,48),
        "Construction" to listOf(77,70,40,25,64,18,32,39),
        "Property tour" to listOf(68,52,43,41,76,31,38,19),
        "Portrait" to listOf(44,31,38,24,56,13,12,7),
        "Street" to listOf(74,63,52,27,61,18,27,33),
        "Indoor" to listOf(55,45,39,47,72,42,56,9))
    val speeds=linkedMapOf("Handheld" to 60,"Walking" to 100,"Running" to 250,"Sport" to 500,"Vehicles" to 1000)
    private fun note(a:Activity,s:String)=Toast.makeText(a,s,Toast.LENGTH_LONG).show()
    fun key(c:Context,p:Cam19,m:ShootMode=ModeManager.explicit(c) ?:ShootMode.VIDEO):String {
        val id=(c as? DevelopUgandaCameraActivity)?.irisLensKey() ?: (c as? Activity)?.exposureEngine()?.tools?.lens?.id ?: "common"
        return "lens53."+p+"."+m+"."+id+"."
    }
    fun adjust(c:Context,p:Cam19,q:Detail28):Detail28{
        val k=key(c,p)
        val store=WorkflowSetup.prefs(c)
        val engine=(c as? Activity)?.exposureEngine()
        val locked=engine?.protected53==true && store.getBoolean("guard53."+p,true)
        val on=store.getBoolean(k+"enabled",false)
        fun tune(field:String,n:Int)=if(n==0 || !on)n else (n+store.getInt(k+field,0)).coerceIn(0,100)
        return q.copy(fine=tune("Detail",q.fine),colour=tune("Colour",q.colour),smooth31=tune("Noise",q.smooth31),
            structure=tune("Structure",q.structure),toe31=if(locked)0 else tune("Shadows",q.toe31),
            adapt31=q.adapt31 && !locked,follow40=q.follow40 && !locked,
            flags41=if(locked)q.flags41-setOf(2,3,6,10,11,12,107,108,109,110,111,112,113) else q.flags41)
    }
    fun show(a:Activity,p:Cam19,m:ShootMode=ModeManager.explicit(a) ?: ShootMode.VIDEO,number:Int=0):android.app.Dialog{
        val root=WorkflowSetup.column(a)
        val prefs=WorkflowSetup.prefs(a)
        val k=key(a,p,m)
        val cam=a as? DevelopUgandaCameraActivity
        val e=a.exposureEngine()
        fun title(s:String){root.addView(WorkflowSetup.title(a,s))}
        fun button(s:String,id:String,fn:()->Unit){root.addView(WorkflowSetup.button(a,s,"field53_"+id,fn))}
        fun option(name:String,id:String,default:Boolean){
            WorkflowSetup.toggle(a,root,name,id,{prefs.getBoolean(id,default)}){prefs.edit().putBoolean(id,it).apply()}
        }
        title(p.name+"    /    "+m.title+"    ·    "+android.os.Build.MODEL)
        when(number){
            0->{
                button("Check a saved video   /   Sound, timing and detail","inspect"){FieldLab53.pick(a,0)}
                button("Lens formats and physical iris","lens"){show(a,p,m,11)}
                button("Movement and shutter guide","speed"){show(a,p,m,5)}
                if(p==Cam19.TIKTOK)button("Match the last take and check cuts","match"){FieldLab53.pick(a,25)}
                if(p==Cam19.STATUS){
                    button("Set Status segment length","seconds"){DevelopUgandaStatusPolicy.editLimit(a){}}
                    button("Suggest trim and save Status copy","trim"){FieldLab53.pick(a,26)}
                }
                option("Hold picture tone during manual exposure","guard53."+p,true)
                if(!m.motion && !m.still){
                    if(p==Cam19.MAIN)button("Scenes   /   Six shooting profiles","scenes"){show(a,p,m,23)}
                    button("Calibrate this lens and mode","calibrate"){show(a,p,m,53)}
                }
                button("Camera and mode capabilities","formats"){ModeManager.table(a,p)}
                title("Saved by camera and capture mode")
                option("Show this mode in the camera strip","strip4."+p+"."+m,true)
                option("Resume my last mode in this camera","resume4."+p,false)
                button("Reframe a saved video","crop"){FieldLab53.pick(a,9)}
            }
            5->{
                title("Select a starting shutter speed. Faster speeds require more light. Applying a value is a separate action.")
                val current=WorkflowSetup.title(a,"")
                root.addView(current)
                fun advice(rate:Int){
                    val fresh=e?.fresh
                    val ns=fresh?.shutter
                    val iso=fresh?.iso
                    val suggested=if(ns!=null && iso!=null && ns>0)(iso*ns.toDouble()*rate/1e9).roundToInt() else null
                    current.text="1/"+rate+" s    ·    "+(suggested?.let{"Matched ISO ≈ "+it} ?: "Waiting for a live reading")
                }
                advice(prefs.getInt(k+"speed",100))
                current.post(object:Runnable{override fun run(){
                    if(current.isAttachedToWindow){advice(prefs.getInt(k+"speed",100));current.postDelayed(this,650)}
                }})
                for((name,rate) in speeds)button((listOf("◉","🚶","🏃","⚽","🚗")[speeds.keys.indexOf(name)])+"   "+name+"   /   1/"+rate+" s","speed"+rate){
                    prefs.edit().putInt(k+"speed",rate).apply();advice(rate)
                }
                button("Apply shutter and matched ISO","apply"){
                    val rate=prefs.getInt(k+"speed",100)
                    val ns=1_000_000_000L/rate
                    val read=e?.fresh
                    val iso=read?.iso;val old=read?.shutter
                    val match=if(iso!=null && old!=null)(iso*old.toDouble()/ns).roundToInt() else 0
                    val setting=e?.limits?.let{SensorSetting.fit(it,match,ns,e.framePeriod,m.still)}
                    if(e!=null && e.steadyAvailable && setting!=null && match>0 && setting.iso==match && setting.shutter==ns){
                        e.manual(setting);note(a,"Requested manual shutter · check the sensor readout")
                    }else note(a,"Wait for a live reading or choose a supported shutter speed")
                }
            }
            11->{
                title("Reported hardware capabilities   /   combined formats must still pass a camera bind")
                for(l in CameraDeviceProbe.latest?.lenses.orEmpty()){
                    val stops=l.characteristics?.get(C.LENS_INFO_AVAILABLE_APERTURES)?.distinct().orEmpty()
                    val sizes=l.recordDurationsNs.orEmpty().entries.sortedByDescending{it.key.width.toLong()*it.key.height}.take(5)
                    title("Lens "+l.id+"   ·   "+if(stops.isEmpty())"Aperture unavailable" else stops.joinToString("   "){"f/"+it}+
                        if(stops.size==1)"   fixed" else "   adjustable candidate")
                    title(sizes.joinToString("    "){it.key.toString()+(it.value?.takeIf{n->n>0}?.let{n->" ≤ "+(1e9/n).roundToInt()+" fps"} ?: "")}.ifBlank{"Recording rates unavailable"})
                    title("Regular ≤ "+(l.topRegular ?: "—")+" fps   /   High speed ≤ "+(l.topFast ?: "—")+" fps")
                }
                title(Studio41.lenses())
                if(cam!=null){
                    title(cam.irisSummary()+"    ·    "+Studio41.distance43(e?.dioptres42))
                    val stops=cam.irisStops()
                    if(stops.size>1 && cam.irisWritable()){
                        val preview=WorkflowSetup.title(a,"Choose a supported stop");root.addView(preview)
                        var pick=0
                        Studies54.slider(a,root,stops.size-1,0,"Aperture"){i->pick=i;preview.text="f/"+stops[i]+"    ·    "+Studio41.distance43(e?.dioptres42)}
                        button("Apply selected aperture","applyIris54"){note(a,cam.selectIris(stops[pick]))}
                        for(stop in stops)button("Set f/"+stop+" and save for this lens","stop"+stop){
                            note(a,cam.selectIris(stop));prefs.edit().putFloat(k+"iris",stop).apply()
                        }
                        button("Recall saved aperture","recall"){
                            val v=prefs.getFloat(k+"iris",-1f)
                            if(v in cam.irisStops() && k==key(a,p,m))note(a,cam.selectIris(v))else note(a,"No compatible saved stop")
                        }
                    }else title("A variable iris is unavailable on this camera path.")
                }
                button("View compatible mode list","all"){ModeManager.table(a,p)}
            }
            23->{
                title("Apply to the existing Picture controls. The clean original stays unchanged.")
                for((name,values)in scenes)button(name,"scene"+name){
                    val store=Detail28.prefs(a,p)
                    if(!store.contains("before53"))store.edit().putString("before53",store.getString("profile31","")).apply()
                    Picture31.read(a,p).copy(on=true,values=values,skin=true,adapt=false,bypass=0,follow=false).save(a,p)
                    note(a,name+" saved for the next picture copy")
                }
                button("Restore my previous picture settings","restore"){
                    val store=Detail28.prefs(a,p)
                    if(store.contains("before53")){
                        val s=store.getString("before53","")
                        store.edit().putString("profile31",s?.takeIf{it.isNotBlank()}).remove("before53").apply()
                        note(a,"Picture settings restored")
                    }
                }
            }
            53->{
                title("Lens "+k.substringBeforeLast('.').substringAfterLast('.')+"    /    Adjustments to the picture copy")
                option("Apply calibration",""+k+"enabled",false)
                val sliders=mutableListOf<SeekBar>()
                for(name in listOf("Detail","Colour","Noise","Structure","Shadows")){
                    val label=WorkflowSetup.title(a,"");root.addView(label)
                    val bar=SeekBar(a).apply{
                        max=50;progress=prefs.getInt(k+name,0)+25
                        minimumHeight=(48*resources.displayMetrics.density).toInt()
                        contentDescription=name
                    }
                    label.text=name+"   "+(bar.progress-25)
                    bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                        override fun onStartTrackingTouch(s:SeekBar){}
                        override fun onProgressChanged(s:SeekBar,n:Int,user:Boolean){label.text=name+"   "+(n-25)}
                        override fun onStopTrackingTouch(s:SeekBar){prefs.edit().putInt(k+name,s.progress-25).apply()}
                    })
                    sliders.add(bar);root.addView(bar)
                }
                title("Focus and sensor exposure stay in the mode controls. Zero keeps the current value.")
                button("Reset this lens calibration","reset"){
                    val edit=prefs.edit()
                    for(n in listOf("Detail","Colour","Noise","Structure","Shadows"))edit.remove(k+n)
                    edit.apply();sliders.forEach{it.progress=25}
                }
            }
        }
        return WorkflowSetup.sheet(a,"Camera controls",root)
    }
}
