package com.sentongoharuna.pulse

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Notification actions apply only to the currently visible Telecom call. */
class IslandCallActionReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        intent.action?.let(IslandInCallService::handle)
    }
}
