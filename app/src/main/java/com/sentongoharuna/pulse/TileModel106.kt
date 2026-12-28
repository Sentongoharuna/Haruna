package com.sentongoharuna.pulse

import java.util.Calendar

internal data class TileSize106(val width:Int,val height:Int,val choice:Int=0){
    val wide=width>=226
    val detail=height>=106 && choice!=1
    val controls=wide && height>=(if(choice==3)144 else 156) && choice!=1
    val month=wide && height>=(if(choice==3)246 else 274) && (choice==0 || choice==3)
    val chart=wide && height>=(if(choice==3)110 else 120) && choice!=1
    val compact=height<106 || choice==1
}

internal data class TilePrefs106(
    val theme:Int=0,val scale:Int=0,val layout:Int=0,val lights:Boolean=true,val pulse:Boolean=true,
    val caption:String="",val start:Long=0L,val end:Long=0L,val monday:Boolean=true,
    val counts:Boolean=false,val offset:Int=0,val dots:Boolean=true,val repeat111:Int=0,val view111:Int=0,val photo111:Boolean=false,val pause112:Long=0L,val span112:Long=0L
){
    fun timer(op:String,now:Long):TilePrefs106=when{
        op=="pause" && end>now && start>0 && repeat111==0->copy(start=0,end=0,pause112=end-now,span112=end-start)
        op=="resume" && pause112>0 && end==0L->copy(start=now+pause112-span112,end=now+pause112,pause112=0,span112=0)
        op=="cancel" && repeat111==0->copy(start=0,end=0,pause112=0,span112=0)
        op=="start15" && end==0L && pause112==0L->copy(start=now,end=now+900000L,repeat111=0)
        else->this
    }
    fun remaining(now:Long)=(end-now).coerceAtLeast(0L)
    fun progress(now:Long)=if(end<=start)0 else (((now-start).toDouble()/(end-start)).coerceIn(0.0,1.0)*100).toInt()
    fun move(by:Int,month:Boolean)=copy(offset=(offset+by).coerceIn(if(month)-120..120 else -520..520))
}

internal object Calendar106Model {
    fun anchor(now:Calendar,month:Boolean,monday:Boolean,offset:Int):Calendar=(now.clone() as Calendar).apply{
        set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
        if(month){set(Calendar.DAY_OF_MONTH,1);add(Calendar.MONTH,offset)}
        else{add(Calendar.DATE,-index(this,monday));add(Calendar.DATE,7*offset)}
    }
    fun index(date:Calendar,monday:Boolean)=Math.floorMod(date.get(Calendar.DAY_OF_WEEK)-(if(monday)2 else 1),7)
    fun same(a:Calendar,b:Calendar)=a.get(Calendar.YEAR)==b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR)
}
