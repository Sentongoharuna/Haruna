package com.sentongoharuna.pulse

/** Pure rules shared by the list renderer and tests. */
internal object Order09 {
    val ranks:List<List<Int>> = buildList {
        fun permute(head:List<Int>,tail:List<Int>){
            if(tail.isEmpty())add(head)
            else for(i in tail)permute(head+i,tail-i)
        }
        permute(emptyList(),listOf(0,1,2,3))
    }
    fun order(index:Int)=ranks.getOrElse(index){ranks.first()}
    fun merge(sim:List<Long>,du:List<Long>):List<Pair<Boolean,Int>> =
        (sim.indices.map{false to it}+du.indices.map{true to it})
            .sortedByDescending{(net,i)->if(net)du[i] else sim[i]}.take(100)
    fun widget(w:Int,h:Int)= (if(h<153)0 else if(h<236)1 else 2) to
        (if(w<100)1 else if(h<98)2 else if(w<210)4 else 0)
}
