package com.sentongoharuna.pulse

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties as KP
import java.io.*
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.*
import javax.crypto.spec.*

/** One fresh content key per file. Independently authenticated records keep memory bounded.
 * The wrapped key is installation-bound. A server account cannot decrypt a copy. */
internal object Safe103 {
    const val magic=0x44553103
    private const val chunk=256*1024
    private const val alias="du.private103.1"
    @Volatile var confidential=false
    val pending=java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    val queue=java.util.concurrent.Executors.newSingleThreadExecutor()
    fun root(c:Context)=File(c.noBackupFilesDir,"private103").apply{mkdirs()}
    fun dir(c:Context,name:String)=File(root(c),name).apply{mkdirs()}
    fun id()=UUID.randomUUID().toString()
    fun file(c:Context,id:String):File{
        require(UUID.fromString(id).toString()==id)
        return File(dir(c,"sealed"),"$id.du")
    }
    fun key():SecretKey{
        check(Build.VERSION.SDK_INT>=30)
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(alias,null) as? SecretKey)?.let{return it}
        val gen=KeyGenerator.getInstance("AES","AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(alias,KP.PURPOSE_ENCRYPT or KP.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KP.BLOCK_MODE_GCM).setEncryptionPaddings(KP.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(600,KP.AUTH_BIOMETRIC_STRONG or KP.AUTH_DEVICE_CREDENTIAL)
            .build())
        return gen.generateKey()
    }
    private fun cipher()=Cipher.getInstance("AES/GCM/NoPadding")
    class Ticket(val bytes:ByteArray,val header:ByteArray)
    fun prepare(key:SecretKey,id:String):Ticket{
        val bytes=ByteArray(32).also{SecureRandom().nextBytes(it)}
        val wrapper=cipher().apply{init(Cipher.ENCRYPT_MODE,key);updateAAD(id.toByteArray())}
        val wrapped=wrapper.doFinal(bytes)
        check(wrapper.iv.size==12&&wrapped.size==48)
        return Ticket(bytes,wrapper.iv+wrapped)
    }
    private fun block(key:SecretKey,n:Int,total:Long,kind:Int,mode:Int):Cipher{
        val iv=ByteBuffer.allocate(12).putLong(0L).putInt(n).array()
        return cipher().apply{
            init(mode,key,GCMParameterSpec(128,iv))
            updateAAD(ByteBuffer.allocate(20).putInt(magic).putLong(total).putInt(kind).putInt(n).array())
        }
    }
    fun seal(source:File,destination:File,ticket:Ticket,kind:Int){
        val part=File(destination.parentFile,destination.name+".part")
        try{
            val size=source.length()
            check(size>0&&kind in 1..3&&!destination.exists())
            val key=SecretKeySpec(ticket.bytes,"AES")
            source.inputStream().use{src->
                FileOutputStream(part).use{out->
                    val data=DataOutputStream(out)
                    data.writeInt(magic);data.write(ticket.header);data.writeInt(kind);data.writeLong(size)
                    val input=DataInputStream(src);val buffer=ByteArray(chunk)
                    var remaining=size;var n=0
                    while(remaining>0){
                        val len=minOf(remaining,chunk.toLong()).toInt()
                        input.readFully(buffer,0,len)
                        data.write(block(key,n++,size,kind,Cipher.ENCRYPT_MODE).doFinal(buffer,0,len))
                        remaining-=len
                    }
                    check(input.read()==-1)
                    data.flush();out.fd.sync()
                }
            }
            check(part.renameTo(destination))
        }finally{ticket.bytes.fill(0);part.delete()}
    }
    fun open(source:File,id:String,key:SecretKey,target:File?,allow:()->Boolean={true}):Int{
        var ok=false
        try{
            DataInputStream(source.inputStream().buffered()).use{src->
                check(src.readInt()==magic)
                val iv=ByteArray(12);src.readFully(iv)
                val wrapped=ByteArray(48);src.readFully(wrapped)
                val kind=src.readInt();val size=src.readLong()
                check(kind in 1..3&&size in 1..source.length())
                check(source.length()==76+size+16*((size-1)/chunk+1))
                val bytes=cipher().apply{init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,iv));updateAAD(id.toByteArray())}.doFinal(wrapped)
                val dek=SecretKeySpec(bytes,"AES");bytes.fill(0)
                target?.outputStream()?.use{out->
                    readBlocks(src,out,dek,kind,size,allow)
                }?:readBlocks(src,null,dek,kind,size,allow)
                check(src.read()==-1&&allow())
                ok=true;return kind
            }
        }finally{if(!ok)target?.delete()}
    }
    private fun readBlocks(src:DataInputStream,out:OutputStream?,key:SecretKey,kind:Int,size:Long,allow:()->Boolean){
        var n=0;var remaining=size
        val bytes=ByteArray(chunk+16)
        while(remaining>0){
            check(allow())
            val len=minOf(remaining,chunk.toLong()).toInt()
            src.readFully(bytes,0,len+16)
            val p=block(key,n++,size,kind,Cipher.DECRYPT_MODE).doFinal(bytes,0,len+16)
            out?.write(p);p.fill(0);remaining-=len
        }
    }
}
