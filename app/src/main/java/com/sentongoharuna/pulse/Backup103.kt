package com.sentongoharuna.pulse

import android.content.Context
import android.net.*
import com.sentongoharuna.du.Device75
import org.json.JSONObject
import java.io.*
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

internal class Backup103(private val ctx:Context,private val allowed:()->Boolean) {
    private val owner=Cloud84.me
    private val block=4*1024*1024
    data class Copy(val id:String,val slot:Int,val size:Long,val done:Boolean)
    private fun call(op:String,v:Copy?=null,part:Int=0,data:ByteArray?=null,write:OutputStream?=null):JSONObject{
        check(allowed()&&owner.isNotEmpty()&&Cloud84.me==owner&&!Cloud84.privateHost(ctx))
        if(ctx.duSharedPreferences("du.private75",0).getBoolean("wifi77",false)){
            val cm=ctx.getSystemService(ConnectivityManager::class.java)
            check(cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true)
        }
        val b=JSONObject().put("action","vault103").put("op",op).put("account",owner).put("part",part)
            .put("nonce",UUID.randomUUID().toString()).put("time",System.currentTimeMillis())
        if(v!=null)b.put("slot",v.slot).put("size",v.size).put("key",v.id)
        if(data!=null)b.put("hash",Device75.hex(MessageDigest.getInstance("SHA-256").digest(data)))
        val body=b.toString()
        val proof=JSONObject().put("body",body).put("sig",Cloud84.vaultProof103(body)).put("pub",Device75.public84()).toString()
        val connection=URL(Cloud84.ENDPOINT+"/vault103").openConnection() as HttpsURLConnection
        try{
            connection.connectTimeout=12000;connection.readTimeout=45000;connection.instanceFollowRedirects=false
            connection.useCaches=false;connection.requestMethod="POST";connection.doOutput=true
            connection.setRequestProperty("X-DU-Proof",proof)
            connection.setRequestProperty("Content-Type","application/octet-stream")
            connection.setFixedLengthStreamingMode(data?.size?:0)
            connection.outputStream.use{if(data!=null)it.write(data)}
            check(connection.responseCode==200&&allowed())
            return connection.inputStream.use{input->
                if(write==null)JSONObject(input.bufferedReader().readText())
                else{
                    val n=minOf(block.toLong(),requireNotNull(v).size-part.toLong()*block).toInt()
                    val bytes=ByteArray(n);DataInputStream(input).readFully(bytes);check(input.read()==-1);write.write(bytes)
                    JSONObject()
                }
            }
        }finally{connection.disconnect()}
    }
    fun list():List<Copy>{
        val items=call("list").getJSONArray("items")
        return List(items.length()){i->val j=items.getJSONObject(i)
            Copy(j.getString("key"),j.getInt("slot"),j.getLong("size"),j.getBoolean("done"))
        }
    }
    fun upload(f:File,progress:(Int)->Unit){
        check(f.length() in 77L..(128L*block)&&f==Safe103.file(ctx,f.nameWithoutExtension))
        check(DataInputStream(f.inputStream()).use{it.readInt()}==Safe103.magic)
        val rows=list()
        val copy=rows.find{it.id==f.nameWithoutExtension}?:Copy(f.nameWithoutExtension,(0..23).first{n->rows.none{it.slot==n}},f.length(),false)
        if(copy.done)return
        call("start",copy)
        DataInputStream(f.inputStream()).use{src->
            var remaining=f.length();var n=0
            while(remaining>0){
                val buf=ByteArray(minOf(block.toLong(),remaining).toInt());src.readFully(buf)
                if(Routes102.busy()&&android.os.Looper.myLooper()!=android.os.Looper.getMainLooper()){
                    java.util.concurrent.locks.LockSupport.parkNanos(120_000_000L)
                    check(allowed())
                }
                call("write",copy,n++,buf)
                remaining-=buf.size;progress(((f.length()-remaining)*100/f.length()).toInt())
            }
        }
        call("finish",copy)
    }
    fun restore(copy:Copy){
        val dst=Safe103.file(ctx,copy.id)
        check(copy.done&&!dst.exists()&&copy.size in 77L..128L*block)
        val tmp=File(dst.parentFile,copy.id+".download")
        try{
            tmp.outputStream().use{out->
                for(i in 0 until ((copy.size+block-1)/block).toInt())call("read",copy,i,write=out)
            }
            Safe103.open(tmp,copy.id,Safe103.key(),null,allowed)
            check(allowed()&&!dst.exists()&&tmp.renameTo(dst))
        }finally{tmp.delete()}
    }
    fun remove(copy:Copy){call("delete",copy)}
}
