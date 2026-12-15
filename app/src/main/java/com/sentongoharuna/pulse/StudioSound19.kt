package com.sentongoharuna.pulse

import java.io.*
import kotlin.math.*

/** Supervised magnitude factorisation. Only operator-supplied sounds participate. */
internal object StudioSound19 {
    private const val size=1024
    private const val hop=size/2
    private val window=DoubleArray(size){sin(PI*(it+.5)/size)}
    private fun frames(f:File,fn:(DoubleArray,DoubleArray)->Unit){
        require(f.length()>=2*hop){"Audio sample too short"}
        val frame=DoubleArray(size)
        val real=DoubleArray(size);val imag=DoubleArray(size)
        DataInputStream(f.inputStream().buffered()).use{stream->
            var samples=f.length()/2
            do{
                for(j in 0 until hop){
                    frame[j]=frame[j+hop]
                    frame[j+hop]=if(samples>0){samples--;java.lang.Short.reverseBytes(stream.readShort()).toDouble()}else 0.0
                }
                for(k in frame.indices){real[k]=frame[k]*window[k];imag[k]=0.0}
                LabStill.fft(real,imag,false)
                fn(real,imag)
            }while(samples>0)
            for(j in 0 until size){real[j]=if(j<hop)frame[j+hop]*window[j] else 0.0;imag[j]=0.0}
            LabStill.fft(real,imag,false);fn(real,imag)
        }
    }
    private fun learn(f:File):DoubleArray{
        val bins=DoubleArray(hop+1)
        frames(f){r,i->for(k in bins.indices)bins[k]+=hypot(r[k],i[k])}
        val total=bins.sum()
        require(total>1.0){"A reference is silent"}
        return DoubleArray(bins.size){bins[it]/total+1e-10}
    }
    fun process(refs:List<Pair<File,Int>>,src:File,out:File){
        val weights=refs.map{learn(it.first)}
        val gain=refs.map{10.0.pow(it.second/20.0)}
        val tail=DoubleArray(hop)
        val power=DoubleArray(hop+1)
        val estimate=DoubleArray(hop+1)
        val smoothed=DoubleArray(hop+1){1.0}
        var skip=true;var remaining=src.length()/2
        DataOutputStream(out.outputStream().buffered()).use{stream->
            frames(src){r,i->
                for(k in power.indices)power[k]=hypot(r[k],i[k])
                val level=DoubleArray(weights.size){power.sum().coerceAtLeast(1.0)/weights.size}
                fun predict(){
                    estimate.fill(1e-7)
                    for(j in weights.indices)for(k in power.indices)estimate[k]+=weights[j][k]*level[j]
                }
                repeat(6){
                    predict()
                    for(j in weights.indices){
                        var adj=0.0
                        for(k in power.indices)adj+=weights[j][k]*power[k]/estimate[k]
                        level[j]*=adj
                    }
                }
                predict()
                for(k in power.indices){
                    var v=0.0
                    for(j in weights.indices)v+=level[j]*weights[j][k]*gain[j]
                    val amp=if(estimate[k]<.001)1.0 else (v/estimate[k]).coerceIn(.1,3.0)
                    smoothed[k]=smoothed[k]*.25+amp*.75
                }
                for(k in r.indices){
                    val m=smoothed[min(k,size-k)]
                    r[k]*=m;i[k]*=m
                }
                LabStill.fft(r,i,true)
                for(k in tail.indices){
                    val value=(tail[k]+r[k]*window[k]).roundToInt().coerceIn(-32768,32767)
                    if(!skip && remaining>0){stream.writeByte(value);stream.writeByte(value shr 8);remaining--}
                    tail[k]=r[k+hop]*window[k+hop]
                }
                skip=false
            }
        }
        check(out.length()==src.length()){"Incomplete audio mix"}
    }
}
