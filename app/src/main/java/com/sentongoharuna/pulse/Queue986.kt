package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.security.MessageDigest

/** Short-lived URI grants. Source files are only ever opened for reading. */
internal object Queue986 {
    val sizes=listOf("Codec maximum","720p","1080p","2160p")
    val rates=listOf(0,4,8,12,20,35,50)
    data class Item(val uri:Uri,val name:String,val report:CineMedia94.Report,val profile:Int,
                    val matrix:String,val range:String,val pixels:IntArray,
                    var exposure:Int=0,var match:Int=0,var strength:Int=75){
        var cameraSlot99=-1
        var calibration99:Layer943?=null
        val stats=Scopes985.read(pixels,250)
        val fingerprint=Match982.sample(pixels)
        @Volatile var result=""
        @Volatile var saved=false
    }
    fun profile(transfer:String,primaries:String,space:String,range:String,hint:String,checkedHlg:Boolean):Int{
        require(range=="pc"||range=="tv"){"Unknown video range. Confirm the input in Studio."}
        require(hint.isBlank()){"Confirm Log or custom profiles in Studio first."}
        if(primaries=="bt2020"&&space=="bt2020nc"){
            if(transfer=="arib-std-b67"&&checkedHlg)return Scopes985.HLG
            if(transfer=="smpte2084")return Profile982.PQ
        }
        val normalized=Optics963.incoming(space,primaries,transfer)
        if(normalized!=0)return normalized
        require(transfer in listOf("bt709","smpte170m")&&primaries in listOf("bt709","smpte170m","bt470bg","")&&
            space in listOf("bt709","bt470bg","smpte170m")){"Unconfirmed profile. Grade this shot separately."}
        return 0
    }
    private fun setup(r:Recipe943,profile:Int){
        r.incoming=if(profile==Scopes985.HLG)0 else profile
    }
    fun inspect(c:Context,u:Uri,index:Int,abort:()->Boolean):Item{
        val j=CineMedia94.inspect(c,u,0)
        require(j.duration.isFinite()&&j.duration>0){"Invalid duration"}
        val sig=j.signal
        val matrix=sig.optString("color_space");val range=sig.optString("color_range")
        val profile=profile(sig.optString("color_transfer"),sig.optString("color_primaries"),matrix,range,sig.optString("profileHint"),j.hlg)
        val name=runCatching{c.contentResolver.query(u,arrayOf("_display_name"),null,null,null)?.use{
            if(it.moveToFirst())it.getString(0) else null
        }}.getOrNull()?:"Take $index"
        val r=Recipe943(mutableListOf()).apply{eco965=true}
        setup(r,profile)
        val f=File.createTempFile("shot986",".png",c.cacheDir)
        try{
            fun sampleAt(time:Int):IntArray{
            Render943.render(c,u,f,r,j.duration,time,null,profile==Scopes985.HLG,-1,false,matrix,range,abort=abort)
            val b=checkNotNull(BitmapFactory.decodeFile(f.path))
            val small=Bitmap.createScaledBitmap(b,144,96,true)
            val pixels=IntArray(144*96)
            small.getPixels(pixels,0,144,0,0,144,96)
            if(small!==b)small.recycle()
            b.recycle()
            return pixels
            }
            val samples=if(j.duration<.6)listOf(500)else listOf(180,500,820)
            val frames=samples.map{check(!abort()){"Cancelled"};sampleAt(it)}
            return Item(u,name,j,profile,matrix,range,Colour99.composite(frames))
        }finally{f.delete()}
    }
    fun correction(s:Match982.Sample,master:Match982.Sample?,mode:Int,amount:Int,ev:Int):Layer943{
        val l=Layer943(if(mode==2)"Camera balance" else "Shot balance")
        l["Exposure"]=ev.coerceIn(-200,200)
        if(mode>0&&master!=null){
            // Match statistics were measured before any exposure override.
            val settings=Match982.Settings(strength=amount,skin=if(mode==2)85 else 65,lighting=if(mode==2)0 else 1)
            Tone972.put(l,Match982.fit(s,listOf(master to 100),settings))
        }
        return l
    }
    fun plan(item:Item,base:Recipe943,master:Match982.Sample?,mute:Boolean):Recipe943{
        require(item.match==0||master!=null){"Select a master first"}
        val r=base.snapshot()
        setup(r,item.profile);r.review=Review964(mute=mute)
        if(item.exposure!=0||item.match!=0||item.calibration99!=null){
            val layer=item.calibration99?.let{profile->
                Recipe943.read(Recipe943(mutableListOf(profile)).encode()).layers.first().apply{
                    this["Exposure"]=item.exposure
                    this["t972.m98.strength"]=item.strength
                }
            }?:correction(item.fingerprint,master,item.match,item.strength,item.exposure)
            r.layers.add(0,layer)
        }
        return r
    }
    fun render(c:Context,item:Item,r:Recipe943,dir:Uri,mode:Render943.Delivery,big:Boolean,ordinal:Int,abort:()->Boolean):String{
        require(c.cacheDir.usableSpace>400000000){"Free storage before rendering"}
        val out=File.createTempFile("graded986",".${mode.suffix}",c.cacheDir)
        try{
            Render943.render(c,item.uri,out,r,item.report.duration,null,null,item.profile==Scopes985.HLG,-1,big,item.matrix,item.range,mode,abort)
            if(item.report.audio&&!r.review.mute)check(com.arthenica.ffmpegkit.FFprobeKit.getMediaInformation(out.path).mediaInformation?.streams?.any{it.type=="audio"}==true){"Missing audio"}
            check(!abort()){"Cancelled"}
            val resolver=c.contentResolver
            val root=DocumentsContract.buildDocumentUriUsingTree(dir,DocumentsContract.getTreeDocumentId(dir))
            val title="DU_${System.currentTimeMillis()}_$ordinal.${mode.suffix}"
            val dest=checkNotNull(DocumentsContract.createDocument(resolver,root,mode.mime,title)){"Folder is read-only"}
            try{
                val hash=MessageDigest.getInstance("SHA-256")
                var copied=0L;var shown=-1
                val buffer=ByteArray(131072)
                out.inputStream().use{input->checkNotNull(resolver.openOutputStream(dest)).use{output->
                    while(true){
                        check(!abort()){"Cancelled"}
                        val n=input.read(buffer);if(n<0)break
                        hash.update(buffer,0,n);output.write(buffer,0,n)
                        copied+=n
                        val amount=(100*copied/out.length()).toInt()
                        if(amount!=shown){shown=amount;r.progress99?.invoke("Copying",amount)}
                    }
                }}
                val expected=hash.digest()
                r.progress99?.invoke("Checking copy",100)
                checkNotNull(resolver.openInputStream(dest)).use{input->
                    while(true){
                        check(!abort()){"Cancelled"}
                        val n=input.read(buffer);if(n<0)break
                        hash.update(buffer,0,n)
                    }
                }
                check(hash.digest().contentEquals(expected)){"Saved bytes differ"}
                return "Verified · $title\n"+r.proof
            }catch(e:Exception){
                val deleted=runCatching{DocumentsContract.deleteDocument(resolver,dest)}.getOrDefault(false)
                if(!deleted)error("Check incomplete copy $title")
                throw e
            }
        }finally{out.delete()}
    }
}
