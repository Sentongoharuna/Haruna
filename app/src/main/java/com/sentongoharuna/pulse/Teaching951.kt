package com.sentongoharuna.pulse

/** Offline interpretation of follow-ups, using only the current lesson and known lesson terms. */
internal object Teaching951 {
    fun follow(q:String):Int?=when{
        q in setOf("go back","previous","back","previous step")->-1
        q in setOf("and then","what should i do next","what do i do next","go on","next","what next","what now","continue","next step")->1
        q in setOf("repeat","again","say it again","repeat that","why","why is that","explain","explain again","explain that","how come","simpler","more detail","what does that mean")->0
        else->null
    }
    fun expand(q:String,key:String):String{
        val words=linkedMapOf("fuzzy" to "focus","blurry" to "focus","washed out" to "highlights","orange" to "white balance",
            "hiss" to "microphone","stutters" to "timing gaps","laggy" to "latency jitter","wont ring" to "locked ringing","won't ring" to "locked ringing",
            "getting warm" to "overheating","battery dies" to "battery drain","won't send" to "transfer","too dim" to "low light")
        val match=words.entries.firstOrNull{q.contains(it.key)}?.value
        return if(match!=null)"$q $match" else if(q=="how do i fix it"||q=="what about this")key else q
    }
    val rows by lazy{"""
Record and import Samsung Log|galaxy samsung log import transforms|In Samsung Camera open Pro Video. If LOG is offered, enable it and keep the original without a baked look.|In DU Cinematic choose Takes and Import video. Identify Samsung Log only when the recording mode is known. A declared label cannot certify it.|In Colour Studio choose Input and the matching vendor conversion cube. Apply it once before creative grading. If unavailable, return to the original camera editor for a converted copy.
Choose HLG10|hdr hlg10 hdr10 bright sky television|Use HLG10 to preserve bright scenes for an HDR display. Confirm lens and encoder support in Camera map.|In Cinematic select Camera and Format, then a supported HLG10 HEVC option. Record a short test and inspect its ten-bit BT.2020 HLG signal.|Keep the HLG original for HDR delivery. For an SDR audience use a single tone map to Rec.709. Never use the Samsung Log cube on HLG.
Read the vectorscope|vectorscope chroma parade hue saturation scopes|In Meter open the vectorscope. The centre is neutral, angle indicates hue and distance indicates colour strength.|On a neutral reference, an off-centre cluster suggests a colour cast. Verify the light first. Reduce saturation if strong colours bunch at the edge.|Use the parade to compare channel levels and a waveform to judge brightness. The histogram shows distribution without showing where pixels are.
Check a Bluetooth microphone|headset bluetooth delay routing latency microphone|Pair the headset in Android and allow nearby device access if prompted. A music playback connection may have no microphone route.|In a DU call select Bluetooth for audio. Check the active mic and speak into the intended input. Phone and camera routing can differ.|Record a clap against a visible hand movement. If sound lags, try a wired mic or the built-in input and repeat the test.
Choose a delivery profile|export codec bitrate resolution rec709 master|Under Tasks select Message, Online or Master. Read the starting rate for the selected destination.|Keep the source frame rate and avoid enlarging small clips. Use SDR AVC for compatibility or keep a verified HLG master for HDR.|Compare a short export on the actual receiving device. Check motion, sound, colour and final file size.
Recover repeated failures|crash recovery startup restart safe stability|Save original takes before changing settings. Open Check and review the local summary.|Return to clear rings and pause optional blur or live effects. Reopen DU and repeat the last safe operation once.|If failures return, keep the app installed and report the sequence with a reviewed summary. Do not share private recordings or crash logs.
Interpret video call statistics|sent received video bitrate fps resolution quality|Open Check while connected. The upward arrow describes your outgoing picture. The downward arrow describes the remote picture.|Read width and height for detail, fps for movement and kb/s for data rate. A missing value means there is no fresh sample.|If only outgoing fps falls, check light and upload capacity. If incoming video stalls, compare the other phone’s outgoing reading and try voice only.
Understand locked delivery|firebase push evidence server locked phone|Call check shows whether the server supplied push configuration and whether this installation registered.|Lock the receiving phone and call from a second DU account. Reopen Check on the receiver and compare the last locked push time with your test.|Confirm sound, visible controls and answering separately. A mailbox or push signal cannot establish that the phone rang.
""".trimIndent().lines().map{it.split('|')}}
}
