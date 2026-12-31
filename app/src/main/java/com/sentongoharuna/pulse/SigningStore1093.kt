package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.util.AtomicFile
import java.io.*
import java.security.*
import javax.crypto.*
import javax.crypto.spec.*
import org.json.*

internal object SigningStore1093 {
    private const val LIMIT=32*1024*1024
    private fun box(a:Context,name:String)=AtomicFile(File(a.noBackupFilesDir,"sign1093-$name"))
    private fun local(mode:Int,name:String,bytes:ByteArray):ByteArray{
        scannerReady108()
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        val key=ScanVault108.key("du.scan.signing.1093")
        if(mode==Cipher.ENCRYPT_MODE)c.init(mode,key)
        else c.init(mode,key,GCMParameterSpec(128,bytes,0,12))
        c.updateAAD(name.toByteArray())
        return if(mode==Cipher.ENCRYPT_MODE)c.iv+c.doFinal(bytes) else c.doFinal(bytes,12,bytes.size-12)
    }
    private fun put(a:Context,name:String,data:ByteArray){
        require(data.size<=LIMIT)
        val b=local(Cipher.ENCRYPT_MODE,name,data)
        val f=box(a,name);val out=f.startWrite()
        try{out.write(b);f.finishWrite(out)}catch(t:Throwable){f.failWrite(out);throw t}
    }
    private fun get(a:Context,name:String)=local(Cipher.DECRYPT_MODE,name,box(a,name).readFully())
    @Synchronized fun list(a:Context,key:String):JSONArray{
        val f=box(a,key)
        if(!f.baseFile.exists())return JSONArray()
        return JSONArray(get(a,key).toString(Charsets.UTF_8))
    }
    @Synchronized fun set(a:Context,key:String,data:JSONArray)=put(a,key,data.toString().toByteArray())
    @Synchronized fun log(a:Context,event:String){
        val rows=list(a,"events")
        if(rows.length()>=500)rows.remove(0)
        rows.put(JSONObject().put("time",System.currentTimeMillis()).put("action",event))
        set(a,"events",rows)
    }
    fun draftKey(image:Bitmap):String{
        val md=MessageDigest.getInstance("SHA-256")
        md.update("${image.width}x${image.height}".toByteArray())
        val line=IntArray(image.width)
        val data=java.nio.ByteBuffer.allocate(line.size*4)
        for(y in 0 until image.height){
            if(y%100==0)scannerReady108()
            image.getPixels(line,0,line.size,0,y,line.size,1)
            data.asIntBuffer().put(line);md.update(data.array())
        }
        return "draft-"+android.util.Base64.encodeToString(md.digest(),11)
    }
    private fun DataOutputStream.art(b:Bitmap){
        val buffer=ByteArrayOutputStream()
        check(b.compress(Bitmap.CompressFormat.PNG,100,buffer))
        writeInt(buffer.size());buffer.writeTo(this)
    }
    private fun DataInputStream.art():Bitmap{
        val n=readInt();require(n in 1..5000000)
        val b=ByteArray(n);readFully(b)
        val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(b,0,n,o)
        require(o.outWidth in 1..1250 && o.outHeight in 1..1250 && o.outMimeType=="image/png")
        return requireNotNull(BitmapFactory.decodeByteArray(b,0,n))
    }
    fun save(a:Context,key:String,layers:List<Seal1092>){
        val raw=ByteArrayOutputStream()
        DataOutputStream(raw).use{d->
            d.writeInt(layers.size)
            for(m in layers){
                scannerReady108()
                d.writeFloat(m.x);d.writeFloat(m.y);d.writeFloat(m.size);d.writeFloat(m.angle);d.writeInt(m.opacity)
                d.art(m.art);require(raw.size()<=LIMIT)
            }
        }
        put(a,key,raw.toByteArray())
    }
    fun resume(a:Context,key:String):List<Seal1092>{
        if(!box(a,key).baseFile.exists())return emptyList()
        return DataInputStream(get(a,key).inputStream()).use{d->
            List(d.readInt().also{require(it in 1..32)}){
                scannerReady108()
                val x=d.readFloat();val y=d.readFloat();val size=d.readFloat();val angle=d.readFloat();val alpha=d.readInt()
                Seal1092(d.art(),x,y,size,angle,alpha)
            }
        }
    }
    fun remove(a:Context,key:String)=box(a,key).delete()
    // Portable file, separate from Android Keystore storage. Version 1 fixes the KDF settings.
    fun portable(input:ByteArray,password:CharArray,encrypt:Boolean):ByteArray{
        require(input.size<=LIMIT+64 && password.size>=12)
        val tag="DUMARK01".toByteArray()
        if(!encrypt)require(input.size>=52 && input.copyOf(8).contentEquals(tag))
        val salt=if(encrypt)ByteArray(16).also{SecureRandom().nextBytes(it)} else input.copyOfRange(8,24)
        val spec=PBEKeySpec(password,salt,600000,256)
        val raw=try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}finally{spec.clearPassword()}
        val key=SecretKeySpec(raw,"AES");raw.fill(0)
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        if(encrypt)c.init(Cipher.ENCRYPT_MODE,key) else c.init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,input,24,12))
        c.updateAAD(tag+salt)
        return if(encrypt)tag+salt+c.iv+c.doFinal(input) else c.doFinal(input,36,input.size-36)
    }
    fun backup(a:Context,out:OutputStream,pw:CharArray){
        val lib=SealLibrary1092(a);val files=lib.list()
        require(files.size in 1..30)
        val raw=ByteArrayOutputStream()
        DataOutputStream(raw).use{d->
            d.writeInt(files.size)
            files.forEach{file->
                val (name,b)=lib.read(file,true)
                d.writeUTF(name);d.art(requireNotNull(b));b.recycle();require(raw.size()<=LIMIT)
            }
        }
        val bytes=portable(raw.toByteArray(),pw,true)
        scannerReady108();out.write(bytes)
    }
    fun restore(a:Context,input:InputStream,pw:CharArray):Int{
        val raw=ByteArrayOutputStream();val tmp=ByteArray(65536)
        while(true){
            scannerReady108()
            val n=input.read(tmp);if(n<0)break
            require(raw.size()+n<=LIMIT+64);raw.write(tmp,0,n)
        }
        val lib=SealLibrary1092(a)
        val clear=portable(raw.toByteArray(),pw,false)
        val existing=lib.list().map{lib.read(it,false).first}.toSet()
        val added=mutableListOf<File>()
        try{
            for(commit in listOf(false,true)){
                DataInputStream(clear.inputStream()).use{d->
                    val count=d.readInt();require(count in 1..30)
                    var total=lib.list().size
                    repeat(count){
                        scannerReady108()
                        val name=d.readUTF();require(name.length in 1..40 && name.isNotBlank())
                        val art=d.art()
                        try{
                            if(name !in existing){
                                require(++total<=30)
                                if(commit)added+=lib.save(name,art)
                            }
                        }finally{art.recycle()}
                    }
                    require(d.read()==-1)
                }
            }
        }catch(t:Throwable){added.forEach{it.delete()};throw t}
        return added.size
    }
}
