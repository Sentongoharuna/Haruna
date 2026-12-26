package com.sentongoharuna.pulse

import kotlin.math.*

/** Deterministic, offline suggestions. Scene labels are hypotheses, never metadata. */
internal object Colour986 {
    val scenes=listOf("Auto","Wedding","Interview","Music video","Landscape","Low light","Neutral")
    val keys=listOf("Exposure","Warmth","Tint","Contrast","Chroma")
    data class Scan(val levels:Scopes985.Reading,val scene:Int,val clipped:Double,val dark:Double,
                    val intense:Double,val nearNeutral:Int,val balance:Int,val tint:Int)
    fun scan(px:IntArray):Scan{
        val e=Scopes985.read(px,249)
        var dark=0;var hot=0;var bright=0;var green=0;var vivid=0;var warm=0
        var n=0;var rb=0;var gm=0
        for(c in px){
            val r=Scopes985.channel(c,0);val g=Scopes985.channel(c,1);val b=Scopes985.channel(c,2)
            val hi=maxOf(r,g,b);val lo=minOf(r,g,b);val sat=hi-lo
            if(hi<10)dark++
            if(hi>=254)hot++
            if(sat>192)vivid++
            if(lo>195&&sat<34)bright++
            if(g>r+12&&g>b+8||b>r+24&&g>r+10)green++
            if(r>g&&g>b&&sat>15&&r-g<sat*.86)warm++
            if(hi in 44..225&&sat<=32){n++;rb+=r-b;gm+=2*g-r-b}
        }
        val count=px.size.toDouble()
        val scene=when{
            e.ire<23->5
            vivid/count>.12||e.saturation>42->3
            green/count>.33->4
            bright/count>.24&&warm/count>.035->1
            warm/count>.09->2
            else->6
        }
        return Scan(e,scene,100*hot/count,100*dark/count,100*vivid/count,n,
            if(n<count*.05)0 else (-rb*1.1/n).roundToInt().coerceIn(-28,28),
            if(n<count*.05)0 else (-gm*.65/n).roundToInt().coerceIn(-24,24))
    }
    fun ev(from:Double,to:Double)=
        (100*log2(Prism942.linear(to.coerceIn(5.0,95.0)*.01)/Prism942.linear(from.coerceIn(5.0,95.0)*.01))).roundToInt().coerceIn(-120,120)
    fun first(s:Scan,selection:Int):Layer943{
        val i=if(selection==0)s.scene else selection
        val aim=listOf(45,55,48,40,48,30,45)[i].toDouble()
        val l=Layer943("First grade · "+scenes[i])
        l["Exposure"]=min(if(s.clipped>2)0 else 95,ev(s.levels.ire,aim)*2/3)
        l["Warmth"]=s.balance/2+listOf(0,8,3,-6,2,-2,0)[i]
        l["Tint"]=s.tint/2
        l["Contrast"]=if(s.dark>4||s.clipped>4)-7 else listOf(0,-3,2,12,7,-5,2)[i]
        l["Chroma"]=if(s.intense>4)-16 else listOf(0,-4,-2,12,8,-9,0)[i]
        return l
    }
    data class Plan(val base:Layer943,val background:Int?,val subject:Int?)
    fun parse(text:String):Plan?{
        val q=text.lowercase().trim()
        if(q.isBlank())return null
        val l=Layer943("Colour request")
        fun has(vararg phrases:String)=phrases.any{Regex("\\b"+it+"\\b").containsMatchIn(q)}
        val amount=if(has("slightly","little","gently","subtle"))8 else if(has("very","strong","much"))34 else 20
        var bg:Int?=null;var person:Int?=null
        val clauses=q.split(Regex("[,.;]|\\b(?:and|but|while|then)\\b"))
        for(clause in clauses){
            val temp=when{
                Regex("\\b(cool|cooler|cold|colder|blue|bluer|less warm)\\b").containsMatchIn(clause)->-amount
                Regex("\\b(warm|warmer|golden|sunny)\\b").containsMatchIn(clause)->amount
                else->continue
            }
            when{
                "background" in clause||"backdrop" in clause->bg=temp
                listOf("face","skin","person","subject").any{it in clause}->person=temp
                else->l["Warmth"]=temp
            }
        }
        when{
            has("brighter","brighten","lift exposure","lighten")->l["Exposure"]=amount*2
            has("darker","darken","lower exposure","dim")->l["Exposure"]=-amount*2
        }
        if(has("soft contrast","softer","less contrast","reduce contrast","lower contrast"))l["Contrast"]=-amount
        else if(has("contrast","punchy","punchier"))l["Contrast"]=amount
        if(has("muted","desaturate","less saturated","less colour","reduce saturation"))l["Chroma"]=-amount
        else if(has("vibrant","richer","saturated","more colour"))l["Chroma"]=amount
        val id=Signature985.looks.indices.drop(1).firstOrNull{i->
            Signature985.looks[i].name.removePrefix("DU ").lowercase() in q
        }?:when{
            has("monochrome","black and white")->10
            has("autumn")->1
            has("teal and orange")->3
            has("vintage")->9
            else->0
        }
        if(id!=0)l["t972.du985.Look"]=id
        if(l.p.isEmpty()&&bg==null&&person==null)return null
        return Plan(l,bg,person)
    }
    fun layers(p:Plan,mask:ByteArray?):List<Layer943>{
        val list=mutableListOf<Layer943>()
        if(p.base.p.isNotEmpty())list.add(p.base)
        for((inverse,t) in listOf(true to p.background,false to p.subject)){
            if(t==null)continue
            val a=requireNotNull(mask)
            val (x,y)=Mask984.centre(a)
            val node=Layer943(if(inverse)"Cool / warm background" else "Subject warmth")
            Mask984.attach(node,a,x,y);node["Invert"]=if(inverse)1 else 0
            node["Warmth"]=t;list.add(node)
        }
        return list
    }
    fun continuity(a:Scopes985.Reading,b:Scopes985.Reading):String{
        val dy=b.ire-a.ire;val dc=b.saturation-a.saturation
        val dr=b.red-a.red;val db=b.blue-a.blue
        val flags=mutableListOf<String>()
        if(abs(dy)>=6)flags.add("exposure")
        if(max(abs(dr),abs(db))>=4)flags.add("balance")
        if(abs(dc)>=7)flags.add("saturation")
        return (if(flags.isEmpty())"Within thresholds" else "Check "+flags.joinToString())+
            " · Δ ${Scopes985.pct(dy)} IRE · R−G ${Scopes985.pct(dr)} · B−G ${Scopes985.pct(db)} · colour ${Scopes985.pct(dc)} pp"
    }
    fun issues(before:IntArray,after:IntArray,logRisk:Boolean,mono:Boolean):List<String>{
        val s=scan(after);val a=mutableListOf<String>()
        if(s.dark>4)a.add("Near black ${Scopes985.pct(s.dark)}%. Check shadow detail before lifting blacks.")
        if(s.clipped>1)a.add("Channel peaks ${Scopes985.pct(s.clipped)}%. Check the parade before reducing gain.")
        if(s.intense>5)a.add("High colour spread. Reduce saturation or check coloured lights.")
        var candidates=0;var drift=0
        if(!mono&&before.size==after.size)for(i in before.indices){
            fun hue(c:Int):Double{
                val r=Scopes985.channel(c,0);val g=Scopes985.channel(c,1);val b=Scopes985.channel(c,2)
                if(maxOf(r,g,b)-minOf(r,g,b)<19)return -1.0
                return Paint943.hue(r.toDouble(),g.toDouble(),b.toDouble())
            }
            val h=hue(before[i])
            if(h in 8.0..46.0){
                candidates++;val x=hue(after[i]);if(x>=0&&Paint943.delta(h,x)>22)drift++
            }
        }
        if(candidates>before.size*.025&&drift>candidates*.32)a.add("Warm hues shifted. Check skin against the source. Warm objects also trigger this hint.")
        if(logRisk)a.add("Possible double Log conversion. Check the input profile, print history and LUTs before applying another transform.")
        return a
    }
    fun learn(old:Layer943?,next:Layer943,count:Int):Layer943{
        val n=count.coerceIn(0,9)
        return Layer943("Personal style").apply{
            for(k in keys)this[k]=(((old?.get(k)?:0)*n+next[k]).toDouble()/(n+1)).roundToInt()
        }
    }
    fun explain(l:Layer943)=keys.joinToString(" · "){"$it ${l[it]}"}
}
