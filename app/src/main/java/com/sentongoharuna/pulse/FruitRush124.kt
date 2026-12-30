package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.app.AlarmManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.View
import android.graphics.*
import android.net.Uri
import android.widget.RemoteViews
import java.util.concurrent.Executors

/** No activity or persistent game service. Each tap is a serialized, bounded turn. */
class FruitRush124 : AppWidgetProvider() {
    companion object {
        private const val TAP="com.sentongoharuna.pulse.FRUIT_TAP"
        private val queue=Executors.newSingleThreadExecutor { r -> Thread(r,"Fruit Rush").apply{priority=Thread.MIN_PRIORITY} }
        private fun prefs(c:Context)=c.duSharedPreferences("orchard124",Context.MODE_PRIVATE)
        // The same decoded, immutable sprite sheet serves every turn and widget copy.
        // Android can reclaim it under pressure, including when a camera needs memory.
        private var cached=java.lang.ref.SoftReference<Bitmap>(null)
        @Synchronized private fun sprites(c:Context):Bitmap {
            cached.get()?.let{return it}
            val sheet=BitmapFactory.decodeResource(c.resources,R.drawable.fruit_orchard124,
                BitmapFactory.Options().apply{inSampleSize=2})
            cached=java.lang.ref.SoftReference(sheet)
            return sheet
        }
        private fun load(c:Context,n:Int):Orchard124 {
            val bytes=ByteArray(116)
            java.io.DataInputStream(c.assets.open("fruit124.bin")).use{
                check(it.skipBytes((n-1)*116)==(n-1)*116)
                it.readFully(bytes)
            }
            return Orchard124(n,bytes)
        }
        private fun alarm(c:Context,id:Int,clock:RushClock125){
            val a=c.getSystemService(AlarmManager::class.java)
            val i=Intent(c,FruitRush124::class.java).setAction(TAP).setData(Uri.parse("dufruit://board/$id/75"))
            val pending=PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            if(clock.running)a.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME,clock.since+clock.left,pending)
            else a.cancel(pending)
        }
        private fun busy()=Load104.busy() || InterviewMaster116.capturing
        private fun sound(c:Context,kind:Int){
            if(busy())return
            val am=c.getSystemService(AudioManager::class.java)
            if(am.ringerMode!=AudioManager.RINGER_MODE_NORMAL || am.getStreamVolume(AudioManager.STREAM_MUSIC)==0 || am.mode!=AudioManager.MODE_NORMAL)return
            runCatching{
                val tone=ToneGenerator(AudioManager.STREAM_MUSIC,30)
                try{
                    if(!busy())tone.startTone(kind,75)
                    repeat(5){if(busy())return@runCatching;SystemClock.sleep(16)}
                }finally{tone.release()}
            }
        }
        internal fun preview(c:Context)=render(c,-1,load(c,1),-1,-1,"Tap a fruit, then a neighbour or arrow")
        internal fun turn(c:Context,id:Int,key:Int,live:Boolean=false,frame:((Bitmap)->Unit)?=null):RemoteViews {
            val p=prefs(c)
            var game=load(c,p.getInt("level$id",1))
            for(pair in p.getString("swaps$id","").orEmpty().split(',')){
                val move=pair.toIntOrNull()?:continue
                if(!game.play(move/64,move%64))break
            }
            var first=p.getInt("selected$id",-1)
            var second=-1
            val now=SystemClock.elapsedRealtime()
            val boot=android.provider.Settings.Global.getInt(c.contentResolver,"boot_count",0).toLong()
            var clock=RushClock125(p.getInt("mode$id",0),p.getLong("left$id",0),p.getLong("since$id",0),p.getLong("epoch$id",boot)).at(now,boot)
            var fx=p.getBoolean("fx$id",true)
            var audio=p.getBoolean("audio$id",false)
            var status="Tap a fruit, then a neighbour or arrow"
            val ended=game.won || game.moves==0 || clock.expired
            val tap=if(key in 71..74)RushClock125.neighbor(first,key) else key
            val wasRunning=clock.running || (key==75 && p.getLong("since$id",0)>0L)
            var effect=when(key){
                68->if(wasRunning)ToneGenerator.TONE_PROP_PROMPT else ToneGenerator.TONE_PROP_ACK
                65->ToneGenerator.TONE_PROP_BEEP2
                else->ToneGenerator.TONE_PROP_BEEP
            }
            var changed=emptyList<Int>()
            when {
                key==69->fx=!fx
                key==70->audio=!audio
                key==67 && !clock.running && !ended->{
                    clock=RushClock125.start((clock.mode+1)%4,game.moves+game.history.size)
                    first=-1
                }
                key==67->status="Pause to change the time limit"
                key==68 && !ended->{
                    if(clock.mode==0)clock=RushClock125.start(1,game.moves+game.history.size)
                    clock=clock.toggle(now,boot)
                }
                tap==66 && (ended || first == -2)->{
                    game=load(c,if(game.won && game.level<10000)game.level+1 else game.level)
                    clock=RushClock125.start(clock.mode,game.moves);first=-1
                }
                tap==66->{first=-2;status="Tap Confirm to restart this level"}
                tap==64->{
                    if(first!= -2 && live)Deck104.prefs(c).edit().also {
                        Trail1071.navigate(Deck104.prefs(c),it,id,"go","play")
                    }.apply()
                    first=-1;status="Gold crate • Ice frost • Amber nectar"
                }
                key in 71..74 && tap<0->status="Select a fruit with a neighbour in that direction"
                clock.mode!=0 && !clock.running->status="Press Start to play"
                tap==65 && !ended->{
                    val pair=game.hint()
                    if(pair!=null){first=pair.first;second=pair.second;status="Tap the mint fruit to swap"}
                }
                tap in 0..63 && !ended->{
                    when {
                        tap==first->first=-1
                        first<0 || !Orchard124.adjacent(first,tap)->{
                            first=tap;status=Orchard124.fruit[game.board[tap] and 15]+" selected  ·  Tap a neighbour"
                        }
                        else->{
                            val before=game.score
                            val beforeBoard=game.board.clone()
                            if(game.play(first,tap)){
                                changed=game.board.indices.filter{game.board[it]!=beforeBoard[it]}
                                effect=if(game.won)ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2
                            }else effect=ToneGenerator.TONE_PROP_NACK
                            status=if(game.score>before)"+${game.score-before} points  ·  ${game.combo}× cascade"
                                else "No match  ·  No move spent"
                            first=-1
                        }
                    }
                }
            }
            if(game.won || game.moves==0)clock=clock.copy(since=0)
            if(clock.mode!=0 && !clock.running && !clock.expired && first!= -2 && key !in listOf(64,67,69,70))
                status="Paused  ·  %d:%02d remaining  ·  Press Start".format(java.util.Locale.US,clock.left/60000,clock.left/1000%60)
            if(key==67 && !wasRunning && !ended)status=if(clock.mode==0)"Free play · No timer" else
                RushClock125.labels[clock.mode]+" · "+Rules76.clock(clock.left)+" · Press Start"
            if(key==69)status=if(fx)"Match effects on" else "Effects off"
            if(key==70)status=if(audio)"Game sounds on · Follows media volume" else "Game muted"
            val record="record$id.${clock.mode}"
            if(game.score>p.getInt(record,0))p.edit().putInt(record,game.score).apply()
            if(game.won)status="Level clear   "+ "★".repeat(when{game.moves>=6->3;game.moves>=3->2;else->1})
            else if(game.moves==0)status="Out of moves  ·  Try again"
            else if(clock.expired)status="Time up  ·  Retry this level"
            p.edit().putInt("mode$id",clock.mode).putLong("left$id",clock.left)
                .putLong("since$id",clock.since).putLong("epoch$id",clock.epoch)
                .putBoolean("fx$id",fx).putBoolean("audio$id",audio).putInt("level$id",game.level).putInt("selected$id",first)
                .putString("swaps$id",game.history.joinToString(",")).apply()
            if(live){
                if(clock.running || p.getLong("alarm$id",0)!=0L){
                    val deadline=if(clock.running)clock.since+clock.left else 0L
                    if(deadline!=p.getLong("alarm$id",0L) || key==75){
                        alarm(c,id,clock)
                        p.edit().putLong("alarm$id",deadline).apply()
                    }
                }
                if(audio && key in 0..74)sound(c,effect)
                if(audio && key==75 && wasRunning && clock.expired)sound(c,ToneGenerator.TONE_PROP_NACK)
            }
            return render(c,id,game,first,second,status,clock,fx,audio,changed,frame)
        }

        private fun render(c:Context,id:Int,g:Orchard124,first:Int,second:Int,status:String,
                           clock:RushClock125=RushClock125(),fx:Boolean=true,audio:Boolean=false,
                           changed:List<Int> = emptyList(),frame:((Bitmap)->Unit)?=null):RemoteViews {
            fun action(i:Int):PendingIntent{
                val intent=Intent(c,FruitRush124::class.java).setAction(TAP).setData(Uri.parse("dufruit://board/$id/$i"))
                return PendingIntent.getBroadcast(c,0,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            if(id>0 && Deck104.prefs(c).contains("inside$id")){
                val pages=Page108(c,id)
                val back=Page108.key(c,id,"home126")
                pages.add("round","Level ${g.level}","Score ${g.score}   ·   ${g.moves} moves left",
                    g.goals().joinToString("\n"){"${it.name}   ${minOf(it.progress,it.target)} / ${it.target}"}, "Play",back)
                pages.add("play","How to play","Tap a fruit and then an adjacent fruit or a direction.",
                    "Match at least three. Gold marks crates, blue marks frost and amber marks nectar. Use Hint for a possible swap.","Back to board",back)
                pages.add("timer","Time limit",RushClock125.labels[clock.mode],
                    if(clock.running)"Pause before changing the mode" else "Free · Standard · Relaxed · Sprint",
                    if(clock.running)"Pause" else "Change mode",action(if(clock.running)68 else 67))
                if(clock.mode!=0)pages.add("clock","Game clock",Rules76.clock(clock.left),
                    "The timer continues while browsing pages.",if(clock.running)"Pause" else "Start",action(68))
                pages.add("records1076","Personal scores","Best round by mode",RushClock125.labels.mapIndexed{mode,label->
                    label+"   ·   "+prefs(c).getInt("record$id.$mode",0)+" points"
                }.joinToString("\n"),"Play",back)
                pages.add("motion","Animations",if(fx)"On" else "Off","Effects pause during recording and power saving.",
                    if(fx)"Turn off" else "Turn on",action(69))
                pages.add("audio","Sound effects",if(audio)"On" else "Muted","Follows the device volume.",
                    if(audio)"Mute" else "Enable sound",action(70))
                val ended=g.won || g.moves==0 || clock.expired
                val state=when{
                    g.won->"Level clear"
                    g.moves==0->"Out of moves"
                    clock.expired->"Time up"
                    clock.running->"Running"
                    clock.mode==0->"Free play"
                    else->"Paused"
                }
                val reading=RushClock125.labels[clock.mode]+" · "+Rules76.clock(clock.left)+" · ${g.moves} moves left"
                for(name in listOf("Running","Paused","Game clock","Time up")){
                    pages.focus(name,state,reading,when{ended->"Board";clock.running->"Pause";else->"Start"},if(ended)back else action(68))
                }
                fun cell(pos:Int)="Row ${pos/8+1} · Column ${pos%8+1}"
                pages.focus("Selected fruit",if(first in 0..63)Orchard124.fruit[g.board[first] and 15] else "Select a fruit",
                    if(first in 0..63)cell(first) else "Tap a fruit on the board and then a neighbour.","Board",back)
                val hint=if(!ended && !busy())g.hint() else null
                pages.focus("Hint",hint?.let{cell(it.first)}?:state,hint?.let{"Swap with "+cell(it.second)}?:reading,"Board",back)
                pages.focus("Cascade","${g.combo}× cascade","${g.score} points · ${g.history.size} moves played","Board",back)
                pages.focus("Restart round","Level ${g.level}",if(first == -2)"Confirm to clear the current round" else reading,
                    if(g.won)"Board" else if(first == -2 || ended)"Restart" else "Review restart",if(g.won)back else action(66))
                pages.focus("Next level",if(g.won)"Level clear" else "Finish level ${g.level}",reading,if(g.won)"Continue" else "Board",if(g.won)action(66) else back)
                pages.browser()?.let{return it}
            }
            val v=RemoteViews(c.packageName,R.layout.fruit124)
            val image=Bitmap.createBitmap(640,916,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(image)
            val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val gold=0xffffbd03.toInt()
            val mint=0xff0bd691.toInt()
            val cream=0xfffff7df.toInt()
            fun rect(x:Float,y:Float,w:Float,h:Float,r:Float,color:Int){
                paint.color=color;canvas.drawRoundRect(x,y,x+w,y+h,r,r,paint)
            }
            fun text(s:String,x:Float,y:Float,size:Float,color:Int,width:Float){
                paint.apply{this.color=color;textSize=size;textAlign=Paint.Align.CENTER;typeface=Typeface.DEFAULT_BOLD}
                if(paint.measureText(s)>width)paint.textSize*=width/paint.measureText(s)
                canvas.drawText(s,x,y,paint)
            }
            rect(0f,0f,640f,916f,36f,0xff2b1556.toInt())
            val goals=g.goals().joinToString("    •    "){"${it.name} ${minOf(it.progress,it.target)}/${it.target}"}
            val info="Fruit Rush  ·  Level ${g.level}  ·  ${g.score} pts  ·  ${g.moves} moves"
            v.setContentDescription(R.id.fruitInfo124,"$info. $goals. $status")
            text("Fruit Rush",106f,42f,34f,gold,184f)
            text("Lv ${g.level}   /   ${g.score} pts   /   ${g.moves} moves",if(clock.running)349f else 411f,41f,26f,cream,if(clock.running)302f else 411f)
            v.setViewVisibility(R.id.rushTime125,if(clock.running)View.VISIBLE else View.GONE)
            v.setChronometerCountDown(R.id.rushTime125,true)
            v.setChronometer(R.id.rushTime125,clock.since+clock.left,null,clock.running)
            text(goals,320f,77f,25f,mint,612f)
            text(status,320f,103f,22f,cream,608f)
            val total=g.goals().sumOf{it.target}.coerceAtLeast(1)
            val done=g.goals().sumOf{minOf(it.progress,it.target)}
            for(tick in 0 until 76)rect(17f+8f*tick,110f,5f,5f,1f,if(tick*total<done*76)gold else 0xff805bbc.toInt())
            val sheet=sprites(c)
            val sx=intArrayOf(0,306,615,922,1226,1536)
            val sy=intArrayOf(0,324,669)
            fun bind(i:Int,desc:String){
                val target=c.resources.getIdentifier("fr124_$i","id",c.packageName)
                v.setContentDescription(target,desc)
                if(id<0)return
                v.setOnClickPendingIntent(target,action(i))
            }
            for(i in 0..63){
                val x=i%8*80f;val y=116f+i/8*80
                val fruit=g.board[i] and 15
                val col=fruit%5;val row=fruit/5
                val cell=when(g.terrain[i]){
                    1->0xffa96a21.toInt()
                    2->0xff227fb1.toInt()
                    3->0xff73cffa.toInt()
                    4->0xffd84c12.toInt()
                    else->if((i+i/8)%2==0)0xff5a3596.toInt() else 0xff47247c.toInt()
                }
                rect(x+2,y+2,76f,76f,15f,when(i){first->gold;second->mint;else->cell})
                paint.color=Color.WHITE
                canvas.drawBitmap(sheet,Rect(sx[col]/2,sy[row]/2,sx[col+1]/2,sy[row+1]/2),RectF(x+4,y+4,x+76,y+76),paint)
                val badge=when(g.board[i] and 48){16->"+";32->"✦";48->"★";else->""}
                if(badge!=""){rect(x+49,y+46,30f,30f,14f,gold);text(badge,x+64,y+70,24f,Color.BLACK,28f)}
                val terrain=listOf("","crate","frost","double frost","nectar")[g.terrain[i]]
                bind(i,"Row ${i/8+1}, column ${i%8+1}, ${Orchard124.fruit[fruit]} $terrain $badge"+if(first==i)" selected" else "")
            }

            val end=when{
                g.won && g.level<10000->"Next level"
                clock.expired || g.moves==0 || g.won->"Retry"
                first== -2->"Confirm"
                else->"Restart"
            }
            fun button(i:Int,s:String,x:Float,y:Float,w:Float,active:Boolean=false){
                rect(x+3,y+6,w-6,68f,18f,if(active)gold else 0xff673da3.toInt())
                text(s,x+w/2,y+49,if(i in 71..74)38f else 24f,if(active)Color.BLACK else cream,w-18)
                bind(i,s)
            }
            button(64,if(first== -2)"Cancel" else "Guide",0f,756f,112f)
            listOf("←","↑","↓","→").forEachIndexed{i,s->button(71+i,s,112f+i*74.4f,756f,74.4f,first>=0)}
            button(65,"Hint",410f,756f,97f)
            button(66,end,507f,756f,133f,true)
            listOf(RushClock125.labels[clock.mode],if(clock.running)"Pause" else "Start",
                if(fx)"FX on" else "FX off",if(audio)"Sound on" else "Muted").forEachIndexed{i,s->
                button(67+i,s,i*160f,836f,160f,i==1 && !clock.running)
            }
            if(frame!=null && fx && changed.isNotEmpty() && !busy() && SignalLights.motion(c)
                && !c.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode){
                for(step in 1..2){
                    if(busy())break
                    val shot=Bitmap.createBitmap(384,550,Bitmap.Config.ARGB_8888)
                    val overlay=Canvas(shot).apply{
                        scale(384f/640,550f/916)
                        drawBitmap(image,0f,0f,Paint(Paint.FILTER_BITMAP_FLAG))
                    }
                    val ring=Paint(Paint.ANTI_ALIAS_FLAG).apply{
                        color=if(step==1)gold else mint;style=Paint.Style.STROKE;strokeWidth=if(step==1)7f else 3f
                    }
                    for(i in changed){
                        val x=i%8*80f+40;val y=156f+i/8*80
                        overlay.drawCircle(x,y,17f+step*10,ring)
                        for(j in 0..3){
                            val angle=j*Math.PI/2+.6
                            overlay.drawCircle(x+(step*19*kotlin.math.cos(angle)).toFloat(),y+(step*19*kotlin.math.sin(angle)).toFloat(),3f,ring)
                        }
                    }
                    val mark=Paint(Paint.ANTI_ALIAS_FLAG).apply{
                        color=gold;textSize=33f;textAlign=Paint.Align.CENTER;typeface=Typeface.DEFAULT_BOLD
                    }
                    if(g.combo>1){
                        overlay.drawRoundRect(182f,385f-step*12,458f,448f-step*12,30f,30f,
                            Paint(1).apply{color=0xdf200940.toInt()})
                        overlay.drawText("${g.combo}× cascade",320f,428f-step*12,mark)
                    }
                    frame(shot)
                }
            }
            v.putImage112(R.id.fruitBoard124,image)
            return Pages1072.dock(c,id,v)
        }
    }

    private fun dispatch(c:Context,ids:IntArray,tap:Int= -1,remove:Boolean=false){
        val result=goAsync()
        queue.execute{
            try{
                val manager=AppWidgetManager.getInstance(c)
                for(id in ids){
                    if(remove){
                        Studio112.forget(c,intArrayOf(id))
                        alarm(c,id,RushClock125())
                        val e=prefs(c).edit()
                        for(mode in RushClock125.labels.indices)e.remove("record$id.$mode")
                        for(k in listOf("selected","level","swaps","mode","left","since","epoch","alarm","audio","fx"))e.remove(k+id)
                        e.apply()
                    }else if(manager.getAppWidgetInfo(id)?.provider==ComponentName(c,FruitRush124::class.java)){
                        if(tap in 0..74 && busy())continue
                        val final=turn(c,id,tap,true){bitmap->
                            runCatching{
                                val update=RemoteViews(c.packageName,R.layout.fruit124)
                                update.setImageViewBitmap(R.id.fruitBoard124,bitmap)
                                manager.partiallyUpdateAppWidget(id,update)
                                SystemClock.sleep(82)
                            }
                        }
                        var original=true
                        manager.post112(id){
                            if(original){original=false;final} else turn(c,id,-1)
                        }
                    }
                }
            }finally{result.finish()}
        }
    }
    override fun onReceive(c:Context,intent:Intent){
        if(intent.action!=TAP){super.onReceive(c,intent);return}
        val path=intent.data?.pathSegments?:return
        val id=path.getOrNull(0)?.toIntOrNull()?:return
        val tap=path.getOrNull(1)?.toIntOrNull()?:return
        if(tap in 0..75)dispatch(c,intArrayOf(id),tap)
    }
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray)=dispatch(c,ids)
    override fun onDeleted(c:Context,ids:IntArray)=dispatch(c,ids,remove=true)
}
