package com.sentongoharuna.pulse

import java.io.File
import java.security.MessageDigest

/** Only an explicit profile supplied by the operator plus matching tags can reuse a LUT.
 * The fingerprint tracks a local choice. It is not a vendor signature. */
internal object Log962 {
    const val page="https://developer.samsung.com/mobile/samsung-log-video.html#3.-Samsung-Log-Profiles-and-LUT"
    fun matches(label:String,transfer:String,space:String,primaries:String,pixel:String,range:String):Boolean =
        label.startsWith("Samsung Log · BT.2020 · declared")&&!label.contains("PRINT")&&
        transfer in listOf("unknown","unspecified","")&&space=="bt2020nc"&&primaries=="bt2020"&&
        pixel in listOf("yuv420p10le","yuv422p10le","yuv444p10le")&&range in listOf("pc","tv")
    fun digest(f:File):String {
        val d=MessageDigest.getInstance("SHA-256")
        f.inputStream().use{stream->
            val buf=ByteArray(65536)
            while(true){
                val n=stream.read(buf)
                if(n<0)break
                d.update(buf,0,n)
            }
        }
        return d.digest().joinToString(""){"%02x".format(java.util.Locale.US,it)}
    }
    fun copyVerified(source:File,dest:File,pin:String){
        require(source.length() in 12..24000000&&pin.length==64)
        source.copyTo(dest,true)
        require(digest(dest)==pin)
        Render943.checkedInput(dest,"Samsung Log 2020")
    }
}
