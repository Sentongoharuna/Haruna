package com.sentongoharuna.pulse

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** Native RemoteViews port of Fruit Rush 1.27 campaign rules. Save moves, replay the seeded refill. */
internal class Orchard124(val level:Int,private val data:ByteArray) {
    companion object {
        val fruit=listOf("Strawberry","Mango","Guava","Plum","Blueberry","Peach","Watermelon","Grapes","Pineapple")
        fun adjacent(a:Int,b:Int)=abs(a%8-b%8)+abs(a/8-b/8)==1
        private val around=List(64){i->listOf(i-8,i+8,i-1,i+1).filter{it in 0..63 && adjacent(i,it)}}
        private val group=listOf(0,0,1,2,1,1,2,2,0)
        private val points=listOf(3,3,3,2,2,1,3,1,3)
    }
    private val input=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
    private var seed=input.int
    private fun byte()=input.get().toInt() and 255
    private val budget=byte()
    private val colors=byte()
    val board=IntArray(64){byte()}
    val terrain=IntArray(64){(data[70+it/2].toInt() shr (4*(it%2))) and 15}
    val history=mutableListOf<Int>()
    val moves get()=budget-history.size
    var score=0
    var combo=0
    private val collected=IntArray(9)
    private val cleared=IntArray(5)
    data class Goal(val name:String,val progress:Int,val target:Int)
    fun goals()=List(3){n->
        val i=102+n*4
        val id=data[i].toInt()
        val f=data[i+1].toInt()
        val (name,total)=when(id){
            1->"Points" to score
            2->"Swaps" to history.size
            3->"Crates" to cleared[1]
            4->"Frost" to cleared[2]
            5->"Nectar" to cleared[4]
            6->fruit[f] to collected[f]
            7->listOf("Vit C","Fibre","Water")[f] to collected.indices.sumOf{if(group[it]==f)collected[it]*points[it] else 0}
            else->return@List null
        }
        Goal(name,total,input.getShort(i+2).toInt() and 65535)
    }.filterNotNull()
    val won get()=goals().all{it.progress>=it.target}

    private fun pick(n:Int):Int {
        seed=1664525*seed+1013904223
        return (((seed.toLong() and 0xffffffffL)*n) ushr 32).toInt()
    }
    private fun color(i:Int)=board[i] and 15
    private fun power(i:Int)=board[i] and 48
    private fun swap(a:Int,b:Int){val x=board[a];board[a]=board[b];board[b]=x}
    private fun runs()=buildList<List<Int>> {
        for(step in listOf(1,8))for(line in 0..7){
            val base=if(step==1)line*8 else line
            var start=0
            while(start<8){
                var end=start+1
                while(end<8 && color(base+start*step)==color(base+end*step))end++
                if(end-start>=3)add((start until end).map{base+step*it})
                start=end
            }
        }
    }
    fun hint():Pair<Int,Int>? {
        for(a in board.indices)for(b in around[a])if(b>a){
            if(power(a)+power(b)>0)return a to b
            swap(a,b)
            val legal=runs().isNotEmpty()
            swap(a,b)
            if(legal)return a to b
        }
        return null
    }
    fun play(a:Int,b:Int):Boolean {
        if(moves==0 || won || a !in board.indices || b !in around[a])return false
        swap(a,b)
        val activated=listOf(a,b).filter{power(it)>0}
        var matches=runs()
        if(matches.isEmpty() && activated.isEmpty()){swap(a,b);return false}
        history.add(a*64+b)
        combo=0
        while(matches.isNotEmpty() || combo==0){
            val hits=matches.flatten().toMutableSet()
            if(combo==0){
                hits.addAll(activated)
                if(activated.size==2){
                    val prisms=activated.count{power(it)==48}
                    when(prisms){
                        2->hits.addAll(board.indices)
                        1->{
                            val target=color(activated.first{power(it)!=48})
                            board.indices.filter{color(it)==target}.forEach{hits.addAll(around[it])}
                        }
                        else->activated.flatMap{around[it]}.forEach{hits.add(it);hits.addAll(around[it])}
                    }
                }
            }
            val fired=mutableSetOf<Int>()
            while(true){
                val i=hits.firstOrNull{power(it)!=0 && it !in fired}?:break
                fired.add(i)
                val target=if(combo==0 && i in activated)color(if(i==a)b else a) else color(i)
                for(j in board.indices){
                    val dx=abs(i%8-j%8);val dy=abs(i/8-j/8)
                    if(when(power(i)){
                        48->color(j)==target
                        32->dx<=1 && dy<=1
                        else->dx==0 || dy==0
                    })hits.add(j)
                }
            }
            val charges=mutableMapOf<Int,Int>()
            fun charge(line:List<Int>,kind:Int){
                val cells=if(combo==0)listOf(b,a)+line else line
                val i=cells.firstOrNull{it in line && it !in fired && it !in charges}?:return
                charges[i]=kind
            }
            val cross=matches.flatten().groupingBy{it}.eachCount().filterValues{it>1}.keys
            matches.filter{it.size>=5}.forEach{charge(it,48)}
            cross.forEach{charge(listOf(it),32)}
            matches.filter{it.size==4 && it.none(cross::contains)}.forEach{charge(it,16)}
            score+=hits.size*10*(++combo)
            for(i in hits){
                if(i in charges){board[i]=color(i) or charges.getValue(i);continue}
                collected[color(i)]++
                for(j in around[i]+i)if(terrain[j]==4){cleared[4]++;terrain[j]=0}
                when(val t=terrain[i]){
                    1,2->{cleared[t]++;terrain[i]=0}
                    3->terrain[i]=2
                }
                board[i]=-1
            }
            for(x in 0..7){
                var dest=56+x
                for(src in 56+x downTo x step 8)if(board[src]>=0){board[dest]=board[src];dest-=8}
                while(dest>=0){board[dest]=pick(colors);dest-=8}
            }
            matches=runs()
        }
        while(moves>0 && !won && hint()==null){
            for(i in board.indices){
                val legal=(0 until colors).filterNot{c->
                    (i%8>=2 && board[i-1]==c && board[i-2]==c) || (i>=16 && board[i-8]==c && board[i-16]==c)
                }
                board[i]=legal[pick(legal.size)]
            }
        }
        return true
    }
}
