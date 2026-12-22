package com.sentongoharuna.pulse

import com.sentongoharuna.du.Device75

/** A peer replacement is a new audience, even if the logical call ID stays the same. */
internal class DuCaptionVote {
    var request=""
        private set
    private var audience=emptySet<String>()
    private val yes=mutableSetOf<String>()
    fun reset(){request="";audience=emptySet();yes.clear()}
    fun start(id:String,members:Set<String>){
        reset();require(id.isNotBlank() && members.size>=2 && members.none{it.isBlank()})
        request=id;audience=members.toSet()
    }
    fun accept(id:String,member:String):Boolean {
        if(request!=id || member !in audience)return false
        yes.add(member);return allowed(id,audience)
    }
    fun allowed(id:String,members:Set<String>)=id.isNotEmpty() && id==request && members==audience && yes==audience
}

internal class DuShare75 {
    data class Proposal(val recipient:String,val id:String,val body:String)
    var proposal:Proposal?=null
        private set
    fun propose(who:String,body:String):Proposal {
        require(who.isNotBlank() && body.isNotBlank() && body.length<=2000)
        return Proposal(who,newDuId(),body).also{proposal=it}
    }
    fun approve(who:String,id:String):String?{
        val p=proposal ?:return null
        if(who!=p.recipient || id!=p.id)return null
        proposal=null;return p.body
    }
    fun clear(){proposal=null}
}

internal object DuBusiness75 {
    fun reason(pub:String,issuer:String,signature:String,call:String,from:String,to:String,expires:Long,
               purpose:String,now:Long,used:Boolean):String{
        if(purpose.isBlank())return "No purpose supplied"
        if(pub.isBlank() || issuer!=from)return "No issuer authorised by this server"
        if(used)return "Call reference already used"
        if(expires<=now)return "Expired"
        if(expires-now>120000)return "Validity period too long"
        if(!Device75.verify(pub,Device75.purpose(call,from,to,expires,purpose),signature))
            return "Signature or call binding invalid"
        return ""
    }
}
internal fun duSpoken75(word:String,confidence:Double)=
    if(confidence.isFinite() && confidence>=0.78)word else "[$word?]"
