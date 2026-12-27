package com.sentongoharuna.pulse

import java.io.*

/** Android Motion Photo v1, JPEG primary with the complete MP4 as the final item. */
internal object Motion15 {
    fun write(jpeg:ByteArray,video:InputStream,length:Long,out:OutputStream,active:()->Boolean):Long{
        require(jpeg.size>=4 && jpeg[0]==(-1).toByte() && jpeg[1]==0xd8.toByte() &&
            jpeg[jpeg.lastIndex-1]==(-1).toByte() && jpeg.last()==0xd9.toByte())
        require(length in 12..536870912L)
        val xmp=("http://ns.adobe.com/xap/1.0/\u0000"+"""
<x:xmpmeta xmlns:x="adobe:ns:meta/">
<rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
<rdf:Description rdf:about="" xmlns:Camera="http://ns.google.com/photos/1.0/camera/"
 xmlns:Container="http://ns.google.com/photos/1.0/container/"
 xmlns:Item="http://ns.google.com/photos/1.0/container/item/"
 Camera:MotionPhoto="1" Camera:MotionPhotoVersion="1" Camera:MotionPhotoPresentationTimestampUs="-1">
<Container:Directory><rdf:Seq>
<rdf:li rdf:parseType="Resource"><Container:Item Item:Mime="image/jpeg" Item:Semantic="Primary"/></rdf:li>
<rdf:li rdf:parseType="Resource"><Container:Item Item:Mime="video/mp4" Item:Semantic="MotionPhoto" Item:Length="$length"/></rdf:li>
</rdf:Seq></Container:Directory></rdf:Description></rdf:RDF></x:xmpmeta>""").toByteArray()
        val dst=DataOutputStream(out)
        val data=DataInputStream(video)
        val head=ByteArray(12);data.readFully(head)
        require(String(head,4,4,Charsets.US_ASCII)=="ftyp")
        dst.writeShort(0xffd8);dst.writeShort(0xffe1);dst.writeShort(xmp.size+2);dst.write(xmp)
        dst.write(jpeg,2,jpeg.size-2)
        dst.write(head)
        val buf=ByteArray(65536)
        var left=length-12
        while(left>0){
            check(active())
            val n=data.read(buf,0,minOf(buf.size.toLong(),left).toInt())
            check(n>0)
            dst.write(buf,0,n);left-=n
        }
        check(data.read()==-1)
        dst.flush()
        return dst.size().toLong()
    }
}
