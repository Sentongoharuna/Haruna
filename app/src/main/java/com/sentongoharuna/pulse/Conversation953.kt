package com.sentongoharuna.pulse

import android.app.Activity
import android.os.SystemClock
import android.os.Build
import kotlinx.coroutines.*
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation

/** Remember a topic code and a frame rate for ten minutes in RAM. Never save questions. */
internal class Dialogue953 {
    private var topic=""
    private var rate:Int?=null
    private var stamp=-1L
    private var prior=Conversation952()
    private val speed=Regex("""\b(24|25|30|48|50|60|90|120)\s*(fps|frames|p\b)?""")
    fun clear(){topic="";rate=null;stamp=-1;prior=Conversation952()}
    fun summary(now:Long):String{
        if(stamp<0||now-stamp !in 0..600000L)clear()
        return listOfNotNull(topic.takeIf{it.isNotEmpty()},rate?.let{"$it fps"}).joinToString(" • ")
    }
    fun reply(text:String,lang:String,now:Long,live:Int?=null):String?{
        summary(now)
        val q=text.lowercase().trim().take(350)
        if(q.isBlank())return null
        fun has(vararg tokens:String)=tokens.any{it in q}
        val motion=has("shutter","motion blur","fps","frames per","mwendo","kasi","bangu","ssimu ya vidiyo")
        val follow=has("and ","what if","what about","halafu","ate ","naye ","je ","why","how about")||q.matches(Regex("""\d{2,3}"""))
        val chosen=speed.find(q)?.groupValues?.get(1)?.toIntOrNull()
        val items=mutableListOf<String>()
        if(motion||follow&&topic=="motion"){
            val hz=chosen?:rate?:live
            topic="motion";rate=hz
            items+=if(hz==null)when(lang){"sw-KE"->"Unatumia fps ngapi?";"lg-UG"->"Okozesa fps mmeka?";else->"Which capture rate? Try 25 fps."}
            else when(lang){
                "sw-KE"->"Kwa $hz fps, anza na 1/${2*hz} s. Angalia mwanga na kumulika."
                "lg-UG"->"Ku $hz fps, tandika ne 1/${2*hz} s. Kebera ekitangaala."
                else->"At $hz fps start at 1/${2*hz} s for a 180° shutter. Check flicker and highlights."
            }
        }
        if(has("dark","dim room","low light","iso","giza","mwanga","ekitangaala","enzikiza")&&!has("button","panel","menu")){
            if(items.isEmpty())topic="light"
            items+=when(lang){
                "sw-KE"->"Ongeza mwanga kabla ya kuongeza ISO. Angalia kelele kwenye vivuli."
                "lg-UG"->"Yongera ekitangaala nga tonnaba kwongeza ISO. Kebera ebisiikirize."
                else->"Add light before raising ISO. A slower shutter can blur a moving subject."
            }
        }
        if(has("focus","sharp","blurry","ukungu","kali","kulaba bulungi","ekifaananyi")||follow&&topic=="focus"){
            topic="focus"
            items+=when(lang){
                "sw-KE"->"Gusa jicho la mtu, tuliza simu na ukague picha kwa kukuza."
                "lg-UG"->"Kwata ku liiso ly’omuntu ku lutimbe. Nyweza essimu, ogaziye ekifaananyi okukebera."
                else->"Tap a textured edge or eye. Hold steady, check subject detail and compare a magnified take."
            }
        }
        if(has("microphone","wind noise","sauti","kipaza","eddoboozi","amayengo")||follow&&topic=="audio"){
            topic="audio"
            items+=when(lang){
                "sw-KE"->"Pima sauti mahali penye utulivu. Sogeza kipaza sauti karibu na mzungumzaji na ujaribu tena."
                "lg-UG"->"Pima eddoboozi mu kifo ekisirifu. Ssembereza akazindaalo eri ayogera, oddemu okupima."
                else->"Run Compare quiet room, reduce nearby noise and repeat with the same mic. Check speech separately."
            }
        }
        if(lang=="en-US"){
            val answer=prior.answer(q,now)
            if(answer!=null&&items.isEmpty())items+=answer
            if(has("overheat","hot phone","too hot"))items+="Pause recording safely, stop effects and let the phone cool in shade. Check Android thermal status before restarting."
            if(has("can't see","cannot see","invisible","doesn't show")&&has("ring","call","lock"))
                items+="Check the incoming call channel, full-screen alerts and lock-screen visibility. Push receipt alone cannot confirm a visible screen."
        }
        if(items.isEmpty())return null
        stamp=now
        return items.distinct().joinToString("\n")
    }
}

internal object Conversation953{
    private val shared=Dialogue953()
    fun scope(a:Activity)=if(!Guidance95.privatePage(a)&&Guidance95.prefs(a).getBoolean("remember",true))shared else Dialogue953()
    fun clear(){shared.clear()}
    fun rate(a:Activity)=(a as? Cinema94)?.rig?.takeIf{it.ready}?.live?.fps?.toInt()?.takeIf{it in 10..240}
    fun context(a:Activity,session:Dialogue953):String{
        if(Guidance95.privatePage(a))return "Private page"
        val finder=Finder952.read(a)
        return listOf(Atlas953.purpose(a),session.summary(SystemClock.elapsedRealtime()),
            "Viewfinder dimming ${finder.dim}%, button fill ${finder.fill}%, panel dimming ${LensGlass16.mix(a).shade}%",
            rate(a)?.let{"Live rate about $it fps"}?:"Live rate unknown",Progress953.hint().orEmpty()).joinToString("\n")
    }
    fun allowed(a:Activity)=Build.VERSION.SDK_INT>=31 && !Guidance95.privatePage(a)&&!Guidance95.busy(a)&&
        a.getSystemService(android.os.PowerManager::class.java).currentThermalStatus<3
}

@androidx.annotation.RequiresApi(31)
internal object Nano953{
    suspend fun ask(input:String):String=withTimeout(20000L){
        val model=Generation.getClient()
        try{
            if(model.checkStatus()!=FeatureStatus.AVAILABLE)return@withTimeout "Android’s on-device model is unavailable. Use the offline lessons below."
            val answer=model.generateContent(input).candidates.firstOrNull()?.text.orEmpty().take(950)
            if(answer.isBlank())"No confident reply. Try the offline lesson." else "On-device suggestion • verify your settings\n"+answer
        }finally{model.close()}
    }
}
