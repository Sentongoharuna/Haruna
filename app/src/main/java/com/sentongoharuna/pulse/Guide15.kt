package com.sentongoharuna.pulse

import kotlin.math.*

/** Uses only measured Main preview statistics. No pixel, transcript or location history. */
internal object Guide15 {
    enum class Topic(val label:String){Auto("Auto"),Light("Light"),Focus("Focus"),Motion("Motion"),Frame("Frame"),Colour("Colour")}
    data class Tip(val title:String,val how:String,val why:String,val style:Int,val delta:Float=0f)
    fun advice(topic:Topic,s:Scene101?,l:Range12.Light?,p:Point101?):Tip{
        if(s==null)return Tip("Waiting for a fresh reading","Enable analysis in Detail & focus. Hold steady for a moment.","Manual controls and Record still work.",-1)
        val back=l!=null&&l.surround-l.subject>42&&l.subject<90
        val subject=if(l?.face==true)"face" else "target"
        val issue=if(topic!=Topic.Auto)topic else when{
            s.haze->Topic.Focus
            back||(l?.bright?:0)>=3->Topic.Light
            s.movement>=16->Topic.Motion
            s.light<55->Topic.Light
            s.confidence<50->Topic.Focus
            l?.mixed==true->Topic.Colour
            p!=null->Topic.Frame
            else->Topic.Light
        }
        return when(issue){
            Topic.Light,Topic.Auto->{
                val dark=(l?.subject?:s.light)<55
                val shift=when{l==null->0f;back&&l.face&&l.ev>0&&l.bright==0->.67f;else->l.ev}
                val title=when{back->"Backlit $subject";(l?.bright?:0)>=3->"Protect the highlights";dark->"Low light";else->"Check the key light"}
                val how=when{
                    back->"Turn the $subject toward the window or bounce light onto the shadow side. Protect bright areas before adding EV."
                    dark&&s.movement>15->"Add steady light and brace the phone. A night stack may blur this movement."
                    dark->"Brace the camera for three frames. Compare Night with Natural at the edges of your subject."
                    else->l?.advice?:"Point at the subject to compare it with the background."
                }
                Tip(title,how,l?.let{"Target "+it.subject+" / background "+it.surround+" of 255 · bright "+it.bright+"% · dark "+it.dark+"%"}?:"Mean "+s.light+" of 255",if(dark&&s.movement<16)4 else 0,shift)
            }
            Topic.Focus->Tip(when{ s.haze->"Persistent low contrast";s.lens.digital->"Check digital zoom";s.confidence<50->"Inspect soft detail";else->"Check focus"},
                when{ s.haze->"Shade the lens, check for smudges and compare again. Fog or backlight can look similar."
                    s.lens.digital->"Move closer or try a native lens. Tap the subject and inspect the edge before taking a picture."
                    else->"Tap a textured edge at the subject distance. Inspect sharpness in Focus. Use High detail only if the subject is still."},
                "Focus estimate "+s.confidence+"% · detail "+s.sharp+" · "+s.reason,if(s.movement<16)3 else 0)
            Topic.Motion->Tip(if(s.movement>=16)"Movement detected" else "Steady subject",
                when{ s.movement<16->"For fine detail, brace the phone and hold still through the three-shot merge."
                    s.light<72->"Add light before trying a shorter shutter. A fast shutter in low light needs more sensitivity."
                    else->"Try Sports in Photo. Freeze can request 1/500 or 1/1000 s if the sensor and ISO allow it."},
                "Motion score "+s.movement+" · preview brightness "+s.light+"/255",when{s.movement<16->3;s.light>=72->5;else->0})
            Topic.Frame->{
                val how=when{
                    p==null->"Select a subject with tracking or face priority. Leave room in front of movement."
                    p.y<.14f->"Tilt up a little to leave room above the target."
                    p.y>.79f->"Tilt down to move the target higher in the frame."
                    p.x<.13f->"Pan left a little to bring the target away from the left edge."
                    p.x>.87f->"Pan right a little to bring the target away from the right edge."
                    else->"Try a third-line composition. Leave looking room toward the direction of travel."
                }
                Tip("Composition",how,p?.let{"Target "+(it.x*100).toInt()+"% across · "+(it.y*100).toInt()+"% down"}?:"No reliable target",if(l?.face==true)1 else 0)
            }
            Topic.Colour->Tip(if(l?.mixed==true)"Mixed light" else "White balance",
                if(l?.mixed==true)"Turn off one competing light, then measure a neutral card near the subject. Check whites before locking WB."
                else "Hold a neutral card under the subject light. Lock white balance after checking that it stays neutral.",
                if(l==null||l.neutralCount<3)"Too few neutral samples for a cast estimate" else "Warmth "+l.warmth+" · tint "+l.tint+" · "+l.neutralCount+" neutral samples",0)
        }
    }
    fun target(index:Int,step:Float,delta:Float,range:IntRange):Int?{
        if(step<=0||!step.isFinite()||delta==0f||index !in range)return null
        return (index+(delta/step).roundToInt()).coerceIn(range).takeIf{it!=index}
    }
    fun sync(startMs:Long,endMs:Long,spanMs:Long):String{
        val drift=endMs-startMs
        return when{
            spanMs<1000->"Too short for a drift estimate"
            abs(startMs)>100->"Check startup sync with a clap"
            abs(drift)>100->"Timing span changed by $drift ms. Check the first and last claps."
            abs(endMs)>100->"Check the last spoken word against the picture"
            else->"Track endpoints within 100 ms · verify by ear"
        }
    }
}

internal class Budget15{
    var delay=0L;private set
    var count=0;private set
    private var until=0L
    fun observe(ms:Long,now:Long){
        delay=if(count++==0)ms else (delay*3+ms)/4
        if(ms>=450 || delay>180)until=now+4500
    }
    fun reduced(now:Long)=now<until
    fun reset(){delay=0;count=0;until=0}
}


/** Stabilise automatic suggestions only. Manual topics and stale readings change immediately. */
internal class CoachHold16 {
    private var shown:Guide15.Tip?=null
    private var candidate:String?=null
    private var since=0L
    fun read(next:Guide15.Tip,now:Long):Guide15.Tip{
        val previous=shown
        if(next.style<0||previous==null||previous.title==next.title){
            shown=next.takeIf{it.style>=0};candidate=null
            return next
        }
        if(next.title!=candidate){candidate=next.title;since=now}
        if(now-since<450)return previous.copy(delta=0f,style=-1,why="Checking a change in the scene…")
        shown=next;candidate=null
        return next
    }
}
