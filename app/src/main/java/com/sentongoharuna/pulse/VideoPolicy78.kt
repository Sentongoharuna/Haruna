package com.sentongoharuna.pulse

/** A request is only valid for the current DU call and the current invitation. */
internal class VideoGate78{
    enum class Step { IDLE, ASKING, INVITED, ACCEPTED }
    var state=Step.IDLE
        private set
    var token=""
        private set
    private var until=0L
    private val used=linkedSetOf<String>()
    fun request(id:String,local:Boolean,now:Long):Boolean{
        if(state!=Step.IDLE || !id.matches(Regex("[a-f0-9-]{36}")) || !used.add(id))return false
        if(used.size>128)used.remove(used.first())
        token=id;until=now+30000L;state=if(local)Step.ASKING else Step.INVITED
        return true
    }
    fun accept(id:String,byLocal:Boolean,now:Long):Boolean{
        val expected=if(byLocal)Step.INVITED else Step.ASKING
        if(state!=expected || now>=until || id!=token)return false
        state=Step.ACCEPTED;return true
    }
    fun valid(id:String)=id.isNotEmpty() && token==id && state==Step.ACCEPTED
    fun clear(){token="";state=Step.IDLE;until=0L}
}
internal class Rate78 {
    var level=1
        private set
    private var good=0
    fun sample(bps:Double,rtt:Double,loss:Double):Int{
        val next=when{
            loss>=.08 || rtt>=.45 || bps in 1.0..480000.0->0
            loss>=.035 || rtt>=.24 || bps in 1.0..1450000.0->1
            bps>1450000 && rtt>=0 && rtt<.19 && loss<.025->2
            else->level
        }
        if(next<level){level=next;good=0}
        else if(next==level)good=0
        else if(++good>=3){level++;good=0}
        return level
    }
}
