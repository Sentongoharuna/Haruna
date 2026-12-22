package com.sentongoharuna.pulse

import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection

/** Opt-in screening; every decision is returned promptly to Telecom. */
class IslandCallScreening67:CallScreeningService(){
    override fun onScreenCall(details:Call.Details){
        if(Build.VERSION.SDK_INT>=29 && details.callDirection!=Call.Details.DIRECTION_INCOMING){
            respondToCall(details,CallResponse.Builder().build());return
        }
        val number=details.handle?.schemeSpecificPart.orEmpty()
        val repeat=IslandPhone69.recentIncoming(this,number)
        val trusted=number.isNotBlank() && IslandPhone67.flag(this,"allow",number)
        val listed=!trusted && number.isNotBlank() && IslandPhone67.flag(this,"block",number)
        val failed=Build.VERSION.SDK_INT>=30 && details.callerNumberVerificationStatus==
            Connection.VERIFICATION_STATUS_FAILED
        val unknown=runCatching{
            if(number.isBlank())false else {
                val uri=android.net.Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    android.net.Uri.encode(number))
                contentResolver.query(uri,arrayOf(ContactsContract.PhoneLookup._ID),null,null,null)
                    ?.use{!it.moveToFirst()} ?:true
            }
        }.getOrDefault(false)
        val group=IslandPhone67.get(this,"group",number)
        fun bypass(k:String)=number.isNotBlank() && Data76.get(this,number,k)=="on"
        val temporary=(Data76.get(this,number,"blockUntil").toLongOrNull() ?:0)>System.currentTimeMillis()
        val bad=failed && !bypass("failed") && IslandPhone67.screening(this,"blockFailed")
        val denied=group.isNotBlank() && !bypass("group") && IslandPhone67.screening(this,"block.group.$group")
        val block=!trusted && (listed || temporary || bad || denied)
        val quiet=System.currentTimeMillis()<IslandPhone69.quietUntil(this)
        val office=Data76.quiet(this) && !bypass("office")
        val silence=!trusted && !repeat && !block && Build.VERSION.SDK_INT>=29 &&
            ((unknown && !bypass("unknown") && IslandPhone67.screening(this,"silenceUnknown")) || quiet || office)
        val reason=when{trusted->"Trusted contact · allowed";listed->"Manually blocked";temporary->"Temporary block"
            bad->"Network number verification failed";denied->"Blocked contact group"
            repeat->"Repeated call · allowed to ring";silence && quiet->"Temporary quiet period"
            silence && office->"Outside office hours";silence->"Unknown number silenced";else->"Allowed"}
        IslandPhone69.screeningReason(this,number,reason)
        Data76.event(this,number,"Screen · $reason")
        val reply=CallResponse.Builder()
        if(Build.VERSION.SDK_INT>=31 && !block)reply.setCallComposerAttachmentsToShow(
            CallResponse.CALL_COMPOSER_ATTACHMENT_PICTURE or
            CallResponse.CALL_COMPOSER_ATTACHMENT_SUBJECT or
            CallResponse.CALL_COMPOSER_ATTACHMENT_PRIORITY)
        if(block)reply.setDisallowCall(true).setRejectCall(true)
        if(silence)reply.setSilenceCall(true)
        respondToCall(details,reply.build())
    }
}
