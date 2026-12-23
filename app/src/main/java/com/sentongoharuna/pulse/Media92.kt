package com.sentongoharuna.pulse

import org.webrtc.*

internal object Media92 {
    // Request Opus loss recovery on our local receive side. Do not rewrite remote descriptions.
    fun opus(sdp:String):String {
        val eol=if(sdp.contains("\r\n"))"\r\n" else "\n"
        var audio=false
        return run {
            val lines=sdp.split(eol).toMutableList()
            val result=mutableListOf<String>()
            var at=0
            while(at<lines.size){
                val line=lines[at]
                if(line.startsWith("m="))audio=line.startsWith("m=audio ")
                result.add(line)
                val match=if(audio)Regex("^a=rtpmap:([0-9]+) opus/48000/2$",RegexOption.IGNORE_CASE).matchEntire(line)else null
                if(match!=null){
                    val prefix="a=fmtp:"+match.groupValues[1]+" "
                    val index=(at+1 until lines.size).takeWhile{!lines[it].startsWith("m=")}.firstOrNull{lines[it].startsWith(prefix)}
                    if(index==null)result.add(prefix+"minptime=10;useinbandfec=1")
                    else{
                        val options=lines[index].removePrefix(prefix).split(";").filter{it.isNotBlank()&&!it.trim().startsWith("useinbandfec=",true)}
                        lines[index]=prefix+(options+"useinbandfec=1").joinToString(";")
                    }
                }
                at++
            }
            result.joinToString(eol)
        }
    }
    fun score(name:String,hw:Set<String>):Int{
        val i=listOf("H264","VP9","AV1","VP8").indexOf(name.uppercase())
        return if(i<0)100 else i+if(name.uppercase() in hw)0 else 10
    }
    fun prefer(factory:PeerConnectionFactory,pc:PeerConnection){
        runCatching{
            val video=MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
            val accelerated=HardwareVideoEncoderFactory(true,true).supportedCodecs.map{it.name.uppercase()}.toSet()
            val codecs=factory.getRtpSenderCapabilities(video).codecs
            val ranked=codecs.sortedBy{score(it.name,accelerated)}
            // The native transceiver intersects these preferences with the peer's codecs.
            pc.transceivers.filter{it.mediaType==video}.forEach{it.setCodecPreferences(ranked)}
        }
    }
    fun blend(y:Int,old:Int):Int=if(y<135 && kotlin.math.abs(y-old)<=10)(y*3+old+2)/4 else y
}
