package com.sentongoharuna.pulse

import kotlin.math.abs

/** File reprocessing is separate from live consent. Never attach current location, guest marks,
 * speech or a stale tap from the viewfinder to a previously captured video. */
internal object InterviewBurn48 {
    fun saved(current:Plan27):DevelopUgandaFivemods9DualOutputExporter.TakeMetadata {
        val now=System.currentTimeMillis()
        val settings=current.copy(
            speech51=false,requireTap=false,picks=emptyList(),marks=emptyList(),cues47=emptyList(),speaker="",
            style=0,density=3,opacity=maxOf(88,current.opacity),
            off=(current.off-setOf("Burn into video","Landmarks","Precision contours","Face brackets",
                "Tracking status","Region targets","Leader lines","Eye indicators","Every export frame",
                "EYE","GAP","YAW","CHIN","JAW","BROW","PITCH"))+"Include brand panel")
        return DevelopUgandaFivemods9DualOutputExporter.TakeMetadata(
            "DU48_$now","INTERVIEW",now,"",null,null,null,null,null,null,null,true,
            brandSelection=DevelopUgandaBrandMetadataStore.Snapshot("","","","",false,emptySet()),
            interviewPlan=settings,savedInterview48=true)
    }

    // A muxer may round a 90 kHz timestamp to a different clock. Never accept dropped,
    // duplicated or displaced frames just because the average rate and duration agree.
    fun aligned(input:LongArray,output:LongArray):Boolean {
        if(input.isEmpty() || input.size!=output.size)return false
        for(i in input.indices){
            if(abs(input[i]-output[i])>1000L)return false
            if(i>0 && (output[i]<=output[i-1] || input[i]<=input[i-1]))return false
        }
        return true
    }
}
