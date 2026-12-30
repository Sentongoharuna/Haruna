package com.sentongoharuna.pulse

/** Text offsets are UTF-16 indices so Android can apply the exact spans in the editor. */
internal data class Reading108(val text:String,val languages:List<String>,val doubt:List<IntRange>,val scores:List<Float>){
    class Writer{
        val text=StringBuilder()
        val doubt=mutableListOf<IntRange>()
        val scores=mutableListOf<Float>()
        fun append(word:String,score:Float?,symbols:List<Pair<String,Float?>>){
            val start=text.length
            text.append(word)
            if(score!=null && score in 0f..1f){
                scores+=score
                if(score<.78f && word.isNotEmpty()){doubt+=start until text.length;return}
            }
            if(symbols.joinToString(""){it.first}!=word)return
            var i=start
            for((s,v) in symbols){
                if(v!=null && v in 0f.. .69f && s.isNotEmpty())doubt+=i until i+s.length
                i+=s.length
            }
        }
        fun result(languages:List<String>)=Reading108(text.toString(),languages,doubt.toList(),scores.toList())
    }
}

internal object Spell108{
    private val vocab=("receipt received payment amount date quantity price unit subtotal total balance change currency "+
        "address telephone customer account invoice number purchase reference supplier signature contact amount "+
        "delivery information document statement company business office order field supply studio notebook drawing "+
        "paper archive folder sleeves description item tax approved original copy page name email mobile bank "+
        "agreement hospital department school public report january february march april june july august "+
        "september october november december terms conditions transfer transaction service product credit debit").split(' ').toSet()
    private val similar=mapOf('0' to 'o','1' to 'i','5' to 's','8' to 'b')
    private fun near(s:String,t:String):Boolean{
        if(s.length<t.length)return near(t,s)
        if(s.length>t.length+1)return false
        val i=t.indices.firstOrNull{s[it]!=t[it]}?:return true
        if(s.length!=t.length)return s.substring(i+1)==t.substring(i)
        if(s.substring(i+1)==t.substring(i+1))return true
        return i+1<s.length && s[i]==t[i+1] && s[i+1]==t[i] && s.substring(i+2)==t.substring(i+2)
    }
    fun suggestions(word:String):List<String>{
        if(word.length !in 4..24 || word.none{it.isLetter()} || word.lowercase() in vocab)return emptyList()
        val clean=word.lowercase().map{similar[it]?:it}.joinToString("")
        return vocab.filter{it==clean || near(clean,it)}.sortedBy{it!=clean}.take(4).map{
            when{word.uppercase()==word->it.uppercase();word.first().isUpperCase()->it.replaceFirstChar{c->c.uppercase()};else->it}
        }
    }
}
