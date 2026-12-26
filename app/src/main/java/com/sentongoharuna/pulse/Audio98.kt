package com.sentongoharuna.pulse

import kotlin.math.*
import java.util.Locale

/** Per-channel mix for a separate WAV. Raw samples continue to CameraX. */
internal data class Mix98(val left:Int=0,val right:Int=0,val mode:Int=0,val hum:Int=0,
    val noise:Int=0,val voice:Boolean=false,val deEss:Boolean=false,val compress:Boolean=false,val limit:Boolean=false)

private class Filter98(val b0:Double,val b1:Double,val b2:Double,val a1:Double,val a2:Double){
    private var z1=0.0
    private var z2=0.0
    fun sample(x:Double):Double{
        val y=b0*x+z1
        z1=b1*x-a1*y+z2
        z2=b2*x-a2*y
        return y
    }
    companion object{
        fun high(rate:Int,hz:Double,q:Double,normalise:Boolean):Filter98{
            val k=tan(PI*hz/rate)
            val d=1+k/q+k*k
            val gain=if(normalise)1.0/d else 1.0
            return Filter98(gain,-2*gain,gain,2*(k*k-1)/d,(1-k/q+k*k)/d)
        }
        fun shelf(rate:Int):Filter98{
            val k=tan(PI*1681.97445/rate)
            val h=10.0.pow(3.99984385/20)
            val b=h.pow(.499666774)
            val v=k/.707175237
            val d=1+v+k*k
            return Filter98((h+b*v+k*k)/d,2*(k*k-h)/d,(h-b*v+k*k)/d,2*(k*k-1)/d,(1-v+k*k)/d)
        }
        fun notch(rate:Int,hz:Int):Filter98{
            val w=2*PI*hz/rate
            val a=sin(w)/40
            val b=-2*cos(w)/(1+a)
            return Filter98(1/(1+a),b,1/(1+a),b,(1-a)/(1+a))
        }
    }
}
internal class Mixer98(rate:Int,private val cfg:Mix98){
    private inner class Strip(hz:Int,db:Int){
        val gain=10.0.pow(db/20.0)
        val rumble=if(cfg.noise>0)Filter98.high(hz,cfg.noise.toDouble(),.707,true) else null
        val mains=if(cfg.hum>0)Filter98.notch(hz,cfg.hum) else null
        val clarity=if(cfg.voice)Filter98.shelf(hz) else null
        val sibilance=if(cfg.deEss && hz>=16000)Filter98.high(hz,5100.0,.707,true) else null
        val attack=exp(-1.0/(.004*hz))
        val release=exp(-1.0/(.120*hz))
        var envelope=0.0
        fun apply(v:Double):Int{
            var x=v*gain/32768
            rumble?.let{x=it.sample(x)}
            mains?.let{x=it.sample(x)}
            clarity?.let{x=it.sample(x)}
            sibilance?.let{val s=it.sample(x);x-=s*(abs(s)*3).coerceAtMost(.65)}
            if(cfg.compress){
                val a=if(abs(x)>envelope)attack else release
                envelope=envelope*a+abs(x)*(1-a)
                if(envelope>.2)x*=(.2/envelope).pow(.67)
            }
            if(cfg.limit)x=x.coerceIn(-.89,.89)
            return (x*32768).roundToInt().coerceIn(-32768,32767)
        }
    }
    private val l=Strip(rate,cfg.left)
    private val r=Strip(rate,cfg.right)
    fun process(a:ShortArray,n:Int){
        for(i in a.indices step n){
            val x=a[i].toDouble()
            val y=if(n==2)a[i+1].toDouble() else x
            val mono=(x+y)/2
            a[i]=l.apply(when(cfg.mode){1->y;2->mono;4->y;else->x}).toShort()
            if(n==2)a[i+1]=r.apply(when(cfg.mode){1->x;2->mono;3->x;else->y}).toShort()
        }
    }
}

/** K weighting, 400 ms blocks with 75% overlap and two-stage gating.
 * Power bins bound memory for long takes. Peak is an interpolated estimate. */
internal class Loudness98(val rate:Int,val channels:Int){
    private val shelf=Array(channels){Filter98.shelf(rate)}
    private val high=Array(channels){Filter98.high(rate,38.13547,.500327,false)}
    private val past=Array(channels){DoubleArray(4)}
    private val ring=DoubleArray(30)
    private val counts=IntArray(1001)
    private val powers=DoubleArray(1001)
    private var sum=0.0
    private var samples=0
    private var blocks=0
    var peak=0.0;private set
    var moment=Double.NaN;private set
    var shortTerm=Double.NaN;private set
    var integrated=Double.NaN;private set
    private fun db(p:Double)=if(p<=1e-12)Double.NEGATIVE_INFINITY else -.691+10*log10(p)
    private fun mean(n:Int):Double{
        var p=0.0
        for(i in 1..n)p+=ring[(blocks-i)%30]
        return p/n
    }
    fun feed(a:ShortArray){
        for(i in a.indices){
            val ch=i%channels
            val x=a[i]/32768.0
            val h=past[ch]
            h[0]=h[1];h[1]=h[2];h[2]=h[3];h[3]=x
            peak=max(peak,abs(x))
            for(j in 1..3){
                val t=j*.25
                val y=h[1]+.5*t*(h[2]-h[0]+t*(2*h[0]-5*h[1]+4*h[2]-h[3]+t*(3*(h[1]-h[2])+h[3]-h[0])))
                peak=max(peak,abs(y))
            }
            val weighted=high[ch].sample(shelf[ch].sample(x))
            sum+=weighted*weighted
            if(++samples>=rate/10*channels){
                ring[blocks++%30]=sum*channels/samples
                samples=0;sum=0.0
                if(blocks>=30)shortTerm=db(mean(30))
                if(blocks>=4){
                    val m=mean(4)
                    moment=db(m)
                    if(moment>=-70){
                        val slot=((moment+70)*10).roundToInt().coerceIn(counts.indices)
                        powers[slot]+=m;counts[slot]++
                        val gate=((db(powers.sum()/counts.sum())+60)*10).roundToInt().coerceIn(counts.indices)
                        var total=0.0;var n=0
                        for(k in gate..counts.lastIndex){total+=powers[k];n+=counts[k]}
                        if(n>0)integrated=db(total/n)
                    }
                }
            }
        }
    }
    fun reading():String{
        fun f(d:Double)=if(d.isNaN())"—" else if(!d.isFinite())"−∞" else String.format(Locale.US,"%.1f",d)
        return "LUFS   M ${f(moment)}   S ${f(shortTerm)}   I ${f(integrated)}\n4× peak estimate   ${f(20*log10(peak))} dBTP"
    }
}

/** Forward SMPTE LTC. Require consecutive BCD frames before lock. */
internal class Ltc98(rate:Int,private val fps:Int){
    companion object {
        fun title(code:Int)=when(code){
            0->"Off";2997->"29.97 DF";2998->"29.97 NDF";2398->"23.976 NDF";else->"$code fps"
        }
        fun index(h:Int,m:Int,s:Int,f:Int,nominal:Int,drop:Boolean):Int{
            if(h !in 0..23||m !in 0..59||s !in 0..59||f !in 0 until nominal)return -1
            val minutes=h*60+m
            if(drop && (nominal!=30 || (m%10!=0 && s==0 && f<2)))return -1
            return (minutes*60+s)*nominal+f-(if(drop)2*(minutes-minutes/10) else 0)
        }
    }
    private val drop=fps==2997
    private val nominal=when(fps){2997,2998->30;2398->24;else->fps}
    private val day=nominal*86400-if(drop)2592 else 0
    private val width=rate.toDouble()*(if(fps>100)1.001 else 1.0)/(80*nominal)
    var losses=0;private set
    private var locked=false
    private fun unlock(){
        if(locked)losses++
        locked=false;previous=-2;label="Searching"
    }
    private var at=0
    private var high=false
    private var half=false
    private val bits=BooleanArray(80)
    private var pos=0
    private var seen=0
    private var previous=-2
    var label="Searching";private set
    fun sample(v:Int){
        if(++at>width*160){unlock();seen=0;at=0;half=false}
        if(if(high)v>=-900 else v<=900)return
        high=!high
        val span=at/width;at=0
        if(span in .29.. .72){
            half=!half
            if(!half)bit(true)
        }else if(span in .73..1.28){
            half=false;bit(false)
        }else{half=false;seen=0;unlock()}
    }
    private fun bit(value:Boolean){
        bits[pos]=value;pos=(pos+1)%80
        if(++seen<80)return
        fun get(start:Int,n:Int):Int{
            var out=0
            for(i in 0 until n)if(bits[(pos+start+i)%80])out+=1 shl i
            return out
        }
        if(get(64,16)!=0xbffc)return
        seen=0
        fun bcd(i:Int,n:Int)=get(i,4)+10*get(i+8,n)
        val f=bcd(0,2);val s=bcd(16,3);val m=bcd(32,3);val h=bcd(48,2)
        val index=index(h,m,s,f,nominal,drop)
        if((get(10,1)==1)!=drop || index<0 || (0..48 step 16).any{get(it,4)>9}){
            unlock();label="Invalid LTC / check rate";return
        }
        if(index==(previous+1)%day){
            locked=true
            label=String.format(Locale.US,if(drop)"%02d:%02d:%02d;%02d" else "%02d:%02d:%02d:%02d",h,m,s,f)
        }else unlock()
        previous=index
    }
}
