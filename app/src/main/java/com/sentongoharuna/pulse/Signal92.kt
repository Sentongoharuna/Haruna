package com.sentongoharuna.pulse

import android.os.SystemClock
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

/** Used exclusively by Cloud84.inbox. HTTPS carries the first request and every failed poll. */
internal object Signal92 {
    private val client by lazy { OkHttpClient.Builder().followRedirects(false)
        .connectTimeout(4,TimeUnit.SECONDS).pingInterval(22,TimeUnit.SECONDS).build() }
    private class Channel:WebSocketListener(){
        val replies=ArrayBlockingQueue<String>(1)
        @Volatile var socket:WebSocket?=null
        @Volatile var ended=false
        override fun onOpen(webSocket:WebSocket,response:Response){socket=webSocket}
        override fun onMessage(webSocket:WebSocket,text:String){
            if(text.length>1100000||!replies.offer(text)){end();webSocket.cancel()}
        }
        override fun onClosing(webSocket:WebSocket,code:Int,reason:String){end();webSocket.close(1000,null)}
        override fun onFailure(webSocket:WebSocket,t:Throwable,response:Response?){end()}
        fun end(){ended=true;replies.offer("")}
    }
    @Volatile private var channel:Channel?=null
    @Volatile private var next=0L
    private var handle:WebSocket?=null
    fun connected()=channel?.let{!it.ended&&it.socket!=null}==true
    @Synchronized fun close(){
        channel?.end();channel=null;handle?.cancel();handle=null
    }
    @Synchronized private fun open():Channel?{
        if(channel?.ended==true){close();next=SystemClock.elapsedRealtime()+90000}
        if(channel==null && SystemClock.elapsedRealtime()>=next){
            val fresh=Channel()
            channel=fresh
            handle=client.newWebSocket(Request.Builder().url(Cloud84.ENDPOINT+"/signal92").build(),fresh)
        }
        return channel
    }
    fun poll(body:ByteArray):JSONObject?{
        val c=open()?:return null
        val ws=c.socket?:return null
        val value=runCatching{
            check(!c.ended&&ws.send(String(body,Charsets.UTF_8)))
            JSONObject(requireNotNull(c.replies.poll(1500,TimeUnit.MILLISECONDS))).also{
                check(it.has("ack")&&it.has("account85")&&it.has("events"))
            }
        }.getOrNull()
        if(value==null){c.end();ws.cancel()}
        return value
    }
}
