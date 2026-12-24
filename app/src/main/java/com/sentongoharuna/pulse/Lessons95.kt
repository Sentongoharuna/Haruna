package com.sentongoharuna.pulse

import kotlin.math.ln

/** Optional on-device intent ranking. No operator questions or camera data are retained. */
internal class Search95(private val corpus:List<String>){
    private val split=Regex("[^\\p{L}0-9]+")
    private val filler=setOf("this","that","into","when","then","with","what","your","about","from","before","without","after")
    private fun tokens(s:String)=s.lowercase().split(split).filter{it.length>3 && it !in filler}
    private val docs=corpus.map{tokens(it).groupingBy{it}.eachCount()}
    private val sizes=docs.map{it.values.sum()}
    private val vocabulary=docs.flatMap{it.keys}.groupingBy{it}.eachCount()
    fun suggest(input:String,context:String="",saved:Set<String> = emptySet()):Int?{
        val contextTerms=tokens(context).distinct()
        val keys=tokens(input.take(180)).distinct().filter{it in vocabulary}
        if(keys.size<2)return null
        val scores=docs.indices.map{i->
            val count=docs[i]
            if(keys.count{it in count}<2)return@map Double.NEGATIVE_INFINITY
            val contextWeight=.3*contextTerms.count{it in count} + if(saved.any{corpus[i].startsWith(it+" ")}) .45 else 0.0
            contextWeight+keys.sumOf{k->ln(((count[k]?:0)+0.15)/(sizes[i]+0.15*vocabulary.size))}
        }
        val index=scores.indices.maxByOrNull{scores[it]}?:return null
        return index.takeIf{scores[index].isFinite() && scores.indices.none{it!=index&&scores[it]>scores[index]-.6}}
    }
}

internal object Lessons95{
    val rows by lazy{"""
Control motion blur|shutter angle stutter jerky 180 degrees|Check the measured frame rate in Cinematic.|For natural movement start near 1/50 at 25 fps or 1/60 at 30 fps.|Pan slowly. If lamps flicker, match the local light frequency and test again.
Keep motion at normal speed|frame rate fps project cadence|Compare Capture and Project on the Camera tab. Auto may vary with light.|Choose a supported fixed rate for predictable movement. Record a slow pan.|Check the file rate and gaps in Takes. A project label cannot repair missing frames.
Reduce grain|sensitivity noisy grainy shadows iso|Check the shadows at full size. Add soft light before increasing gain.|Keep shutter speed appropriate for the motion. Reduce sensitivity in small steps.|Compare the same frame before and after grading. Excess lift reveals noise.
Protect the bright window|highlights clipping ceiling parade blown bright|Open Meter. Check the parade for channels crowded at the top.|Lower exposure just enough to retain important detail. Light the face separately.|Check both skin and the window in a test clip. A look cannot restore clipped detail.
Balance mixed lighting|white balance tint green grey greycard neutral|Place a neutral grey card in the subject light. Avoid reflections.|Use Grey card in Exposure. Check white objects and skin, then hold the setting.|Repeat when the light changes. Do not neutralise a deliberately warm scene.
Leave space to look|framing headroom face eyeline composition|Turn on the grid and place the eyes near its upper line.|Leave space in front of a moving subject. Check all four edges.|Compare against the previous take for consistent eye height and direction.
Straighten a shot|horizon level tilted crooked|Align the grid with a door frame or distant horizon.|Rotate around the lens and hold the phone with both hands.|Check again after switching lenses. Keep a deliberate tilt if it suits the shot.
Check the microphone|microphone mic silent sound quiet test|If the take needs dialogue, choose Sound on Camera and enable the microphone.|Run a quiet test. Then speak at the intended distance and listen with headphones.|If peaks distort, increase distance or lower input gain. Verify the saved track.
Record outdoors|wind rumble buffeting traffic background|Listen to ten seconds in headphones before the interview.|Fit a windscreen and move closer. Shield the microphone without covering it.|Record another sample facing away from the wind. Compare before rolling.
Reduce room echo|echo hollow feedback reverberation bluetooth|Move the microphone closer and away from bare walls. Pick a softer room.|On calls use one speaker per room or try headphones. Confirm the Bluetooth route.|Test both directions. Persistent sound on a meter alone cannot identify echo.
Cool down between takes|overheating heat hot temperature throttling|Stop recording safely and move out of direct sunlight.|Pause live effects and charging. Let the device cool naturally.|Start with a shorter test and check temperature again. Reduce resolution if necessary.
Budget recording time|storage space full remaining minutes bitrate|Check free space before rolling. Higher bitrates shorten available time.|Keep room for the export and temporary files. Back up finished takes.|Play each copy before deleting an original. The estimate excludes other apps writing data.
Prepare for low power|battery power charging drain|Check the battery percentage. A time estimate needs several minutes of discharge.|Lower screen brightness and pause optional previews.|Finish the take before reconnecting power if the phone is hot.
Select a source transfer|samsung log hlg hdr transfer formats declared|Use the original clip. Check its source camera, transfer and gamut.|Ten-bit BT.2020 alone does not identify Log. HLG and Samsung Log need different transforms.|Choose Samsung Log only for a known Samsung Log recording. Check a short export.
Grade in order|colour grading lut looks studio|Confirm the source transform first. Balance whites, exposure and shadows.|Apply a creative look at low strength. Compare faces and saturated colours with bypass.|Review an exported sample on the target screen. Keep the original.
Read a waveform|scope meter waveform exposure grey|Open Meter and inspect the dark and bright areas across the frame.|Check the RGB parade for an individual clipped channel.|Compare again after changes. The preview meter cannot certify the encoded file.
Check skin colour|skin tones vectorscope saturation faces|Use a neutral reference in the same light as the face.|Reduce strong colour casts with white balance before creative grading.|Compare skin with bypass. Keep natural variation between people and lighting.
Review gaps|timing gaps dropped frames interruption playback|Open Takes and select the inspected recording.|Compare the measured rate, timestamps and gaps. Check playback and sound sync.|If problems repeat, pause heavy effects and test a lower supported rate.
Recover the viewfinder|camera access preview stopped suspended permission|Close other camera apps and check Android camera access.|Wait for the phone to cool. Use Retry preview if offered.|Check the selected lens. Finish any active video call before switching back.
Keep clear rings|clear rings glass dimming transparent cards flashing|Open Camera glass and start from Default. Keep a light dim behind the controls.|Use Cards to change one outlined control. Leave the page background clear.|Review the change before saving. Cancel discards the draft.
Pick a colour from a photo|colour picker spectrum picture swatches sample|Open the ring colour selector. Use the spectrum or choose Picture.|Touch the sample point. Examine an original resolution sample and check contrast.|Save the colour. Restore the Coach appearance if it becomes hard to read.
Check a locked phone|locked screen notification push registration firebase|Open Call check. Allow incoming notifications, ring sound and full-screen calls where Android permits.|Lock the receiving phone. Call it from a second DU account and note sound and visible controls separately.|Repeat after a longer idle period. Push registration alone cannot confirm delivery.
Respond to poor call quality|jitter latency loss delay broken voice|Check delay, jitter and loss during the active call.|Pause large transfers. Try voice only and move nearer a reliable access point.|Recheck both directions. Confirm that the microphone and speaker route are correct.
Keep a private chat private|privacy chat messages files attachments|Verify the recipient before selecting a file.|Review the attachment and any location information before sharing.|Check the delivery symbol before retrying. Coach does not need the text of the conversation.
Set up your coach|settings live coach style level silent tips|Tap the question mark, then Style. Use All for the default level.|Use Here for a screen override. Choose Silent for manual guidance only.|Choose Inherit to follow the global level again. Drag a floating ring away from your subject.
Kendeeza ku bbugumu|lg ebbugumu essimu eyokya|Maliriza okukwata vidiyo ogitereke.|Ggya essimu mu musana ogireke enyogoge.|Ddamu ogezeeko vidiyo ennyimpi.
Kebera ekitangaala|lg ekitangaala enzikiza ekifaananyi|Teeka omuntu mu kitangaala ekigonvu.|Kebera oba amaaso galabika bulungi.|Kwata vidiyo ennyimpi ogikebere.
Punguza joto|sw joto simu inapata moto|Maliza kurekodi na uhifadhi video.|Ondoa simu juani na uiache ipoe.|Jaribu kurekodi video fupi kabla ya kuendelea.
Kagua sauti ya simu|sw sauti kipaza kelele|Hakikisha kipaza sauti kimewashwa.|Rekodi sekunde chache mahali tulivu.|Sikiliza rekodi kwa vipokea sauti kabla ya kuendelea.
""".trimIndent().lines().map{it.split('|').also{row->require(row.size==5)}}}
}
