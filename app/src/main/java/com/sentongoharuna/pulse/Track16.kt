package com.sentongoharuna.pulse

import kotlin.math.*

/** Microseconds. Small presentation-order heap for codecs delivering B frames out of order.
 * Never retain media buffers or allocate per frame. One instance per selected track. */
internal class Track16(private val audio:Boolean=false) {
    private val heap=LongArray(18)
    private var size=0
    private val steps=LongArray(63)
    private var used=0
    private var cursor=0
    private var cadence=0L
    var count=0L;private set
    var first=Long.MAX_VALUE;private set
    var last=Long.MIN_VALUE;private set
    var gap=0L;private set
    var where=0L;private set
    var repeats=0;private set
    var late=0;private set
    var gaps=0;private set
    private val scratch=LongArray(steps.size)
    private fun estimate():Long {
        if(used==0)return 0
        steps.copyInto(scratch,0,0,used)
        java.util.Arrays.sort(scratch,0,used)
        return scratch[(used-1)/2]
    }
    val step get()=estimate()
    fun put(t:Long){
        var i=size++
        while(i>0){
            val parent=(i-1)/2
            if(heap[parent]<=t)break
            heap[i]=heap[parent];i=parent
        }
        heap[i]=t
        if(size==heap.size)pop()
    }
    private fun pop(){
        val t=heap[0]
        val tail=heap[--size]
        var j=0
        while(2*j+1<size){
            var child=2*j+1
            if(child+1<size&&heap[child+1]<heap[child])child++
            if(tail<=heap[child])break
            heap[j]=heap[child];j=child
        }
        heap[j]=tail
        if(count>0){
            val d=t-last
            when{
                d<0->late++
                d==0L->repeats++
                else->{
                    if(d>gap){gap=d;where=last}
                    if(used>=5&&d>limit(cadence))gaps++
                    if(d<=1_000_000){
                        steps[cursor]=d;cursor=(cursor+1)%steps.size
                        used=min(steps.size,used+1)
                        if(used<=5||cursor%16==0)cadence=estimate()
                        if(used==5)gaps+=(0..4).count{steps[it]>limit(cadence)}
                    }else if(used<5)gaps++
                }
            }
        }
        first=min(first,t);last=max(last,t);count++
    }
    private fun limit(period:Long)=if(audio)max(85000L,period*3) else max(1L,period*18/10)
    private var done=false
    fun finish(){
        if(done)return
        while(size>0)pop()
        if(used in 1..4)gaps+=(0 until used).count{steps[it]>limit(cadence)}
        done=true
    }
    fun length(declared:Long):Long{
        require(done&&count>0)
        val span=last-first
        val period=step
        // Muxers sometimes include a nonzero start in the track duration.
        // Only trust a declared tail that is plausible for one sample.
        return if(declared>span&&declared-span<=max(1,period*2))declared else span+period
    }
}

internal object Timing16 {
    fun advice(start:Long,end:Long,length:Long,frames:Long,longest:Long):String{
        val tolerance=max(80000L,length/max(1L,frames))
        return when{
            longest>150000->"Listen around the longest gap. Missing sound cannot be recovered."
            length<1000000L->"Too short for a drift estimate. Check a longer clip."
            abs(start)>80000->"Check the first clap. Keep timing preserves when the sound occurred."
            abs(end-start)>tolerance->"Track coverage changed. Compare a clap near each end before changing speed."
            abs(end)>tolerance->"Review the final words. Fitting to picture can shorten the sound."
            else->"Track endpoints agree within tolerance. Confirm with a visible clap."
        }
    }
    fun offset(us:Long)=if(us==0L)"0 ms" else (if(us>0)"+" else "−")+((abs(us)+500)/1000)+" ms"
}
