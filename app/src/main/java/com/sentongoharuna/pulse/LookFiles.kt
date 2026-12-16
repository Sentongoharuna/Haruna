package com.sentongoharuna.pulse

import android.net.Uri
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/** Only interface design preferences go through the system picker. Imports stay in a draft. */
internal class LookFiles(private val host:DevelopUgandaGeneralHubActivity) {
    private val store by lazy { InterfaceSkin.storage(host) }
    private var preview:((InterfaceSkin)->Unit)?=null
    private fun notice(text:String)=Toast.makeText(host,text,Toast.LENGTH_LONG).show()
    private val saveFile=host.registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u:Uri? ->
        val output=store.getString("pendingLook",null)
        store.edit().remove("pendingLook").apply()
        if(u!=null && output!=null)Thread {
            val ok=runCatching {
                require(u.scheme=="content")
                requireNotNull(host.contentResolver.openOutputStream(u,"wt")).use { it.write(output.toByteArray(Charsets.UTF_8)) }
            }.isSuccess
            host.runOnUiThread { if(!host.isDestroyed)notice(if(ok)"Look saved" else "Could not write this file") }
        }.start()
    }
    private val openFile=host.registerForActivityResult(ActivityResultContracts.OpenDocument()) { u:Uri? ->
        if(u==null)preview=null
        else Thread {
            val result=runCatching {
                require(u.scheme=="content")
                requireNotNull(host.contentResolver.openInputStream(u)).use { input ->
                    val out=ByteArrayOutputStream()
                    val buffer=ByteArray(2048)
                    while(true) {
                        val n=input.read(buffer)
                        if(n<=0)break
                        require(out.size()+n<=limit)
                        out.write(buffer,0,n)
                    }
                    parse(out.toString("UTF-8"))
                }
            }.getOrNull()
            host.runOnUiThread {
                val existing=preview
                preview=null
                if(!host.isDestroyed && !host.isFinishing) {
                    if(result==null)notice("Choose an exported Develop Uganda look with readable colours.")
                    else if(existing!=null)existing(result)
                    else InterfaceStudio(host) { host.recreate() }.show(result)
                }
            }
        }.start()
    }
    fun export(skin:InterfaceSkin) {
        val data=runCatching { encode(skin).also { parse(it) } }.getOrNull()
        if(data==null) { notice("Check text and accent contrast before saving.");return }
        store.edit().putString("pendingLook",data).apply()
        runCatching { saveFile.launch("Develop-Uganda-"+skin.finish.label+".json") }.onFailure {
            store.edit().remove("pendingLook").apply()
            notice("No document picker available")
        }
    }
    fun load(done:(InterfaceSkin)->Unit) {
        preview=done
        runCatching { openFile.launch(arrayOf("application/json","text/plain","application/octet-stream")) }.onFailure {
            preview=null;notice("No document picker available")
        }
    }
    companion object {
        private const val limit=16384
        private val names=("skin30 meters30 match30 unified21 homeSwitches hardware cameraDepth finderFit keyDepth tabDepth shells pilots travel3d shutter3d shutterLegend knurl "+
            "cameraKeys switchMetal sliders3d indexPlates meterBacking finderInk pilot releaseCap "+
            "finish family medium tracking fontScale icons iconTone gap grid pitch contrast knob track tabs radius weight relief "+
            "console ringWidth basicLines lineWeight lineCamera glaze keyFinish keyLegend photoDials ripple travel turn padStep columns split toolsFirst knobs reverseKnobs count hint captions order keepOverrides rail stepTool stepLines nodes spectrum").split(" ").toSet()
        private val channels=(0..5).map { "tone.$it" }+SwitchDesign.stages.map { "stage.$it" }+
            DevelopUgandaCameraPage.entries.map { "lens."+it.name }
        fun encode(skin:InterfaceSkin):String {
            val data=JSONObject()
            for(k in skin.spec.keys())if(k in names || k in channels)data.put(k,skin.spec.get(k))
            return JSONObject().put("duLook",1).put("design",data).toString(2)
        }
        fun parse(raw:String):InterfaceSkin {
            require(raw.toByteArray().size<=limit)
            val doc=JSONObject(raw)
            require(doc.optInt("duLook")==1)
            val spec=doc.getJSONObject("design")
            for(k in spec.keys()) {
                val v=spec.get(k)
                require((k in channels && v is Int) || (k in names && (v is Int || v is Boolean ||
                    (v is String && v.length<=192 && v.all { it.isLetterOrDigit() || it in " ,_-" }))))
            }
            val look=InterfaceSkin(spec)
            require(look.contrast()>=4.5)
            for(k in channels)if(!k.startsWith("tone.") && spec.has(k)) {
                val value=spec.getInt(k) or android.graphics.Color.BLACK
                require(androidx.core.graphics.ColorUtils.calculateContrast(value,look.panel)>=4.5 &&
                    androidx.core.graphics.ColorUtils.calculateContrast(value,look.page)>=4.5)
            }
            return look
        }
    }
}
