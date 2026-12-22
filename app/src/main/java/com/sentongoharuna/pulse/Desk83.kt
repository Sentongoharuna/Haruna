package com.sentongoharuna.pulse

import android.app.*
import android.content.Context
import android.graphics.*
import android.view.*
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

/** Shared presentation for a meeting page and the live room's work pane. */
internal class Desk83(private val a:IslandLanCallActivity,private val redraw:()->Unit,private val say:(String)->Unit){
    val documents=Documents83(a,redraw,say)
    var section="Tasks"
    private val me get()=a.ownHandle()
    private val prefs=a.duSharedPreferences("du.desk83",Context.MODE_PRIVATE)
    private fun time(at:Long)=SimpleDateFormat("EEE d MMM   ·   HH:mm",Locale.UK).format(Date(at))
    private fun card(c:LinearLayout,active:Boolean=false)=a.row76(true).apply{
        pad76(12,11);background=a.shape76(if(active)0xff102f39.toInt() else 0xff102132.toInt(),if(active)0xff316060.toInt() else line76,17)
        c.add76(this,m=4)
    }
    private fun line(c:LinearLayout,s:String,sz:Int=14,col:Int=hint76,bold:Boolean=false)=a.type76(s,sz,col,bold).apply{
        maxLines=100;ellipsize=null;pad76(3,4);c.add76(this)
    }
    private fun over(c:LinearLayout,t:String)=line(c,t,12,sky76,true).apply{letterSpacing=.1f}
    private fun button(s:String,key:String,on:Boolean=false,icon:String="",fn:()->Unit)=a.btn76(s,fn).apply{
        tag="du83_"+key;textSize=14f;maxLines=2;pad76(6,3)
        if(on){setTextColor(night76);background=a.shape76(mint76,0,14)}
        if(icon.isNotEmpty() && a.resources.configuration.screenWidthDp>=360)mark82(icon,if(on)night76 else sky76,17)
    }
    private fun pair(c:LinearLayout,vararg views:View){
        val r=a.row76();for(v in views)r.add76(v,0,48,1f,3)
        c.add76(r)
    }
    private fun confirm(title:String,ok:String,fn:()->Unit){
        AlertDialog.Builder(a).setTitle(title).setNegativeButton("Back",null).setPositiveButton(ok){_,_->fn()}.show()
    }
    private class Ring(c:Context,val count:Int,val total:Int):View(c){
        override fun onDraw(canvas:Canvas){
            val p=Paint(Paint.ANTI_ALIAS_FLAG);val d=minOf(width,height)/100f
            canvas.save();canvas.translate(width*.5f,height*.5f);canvas.scale(d,d)
            p.style=Paint.Style.STROKE;p.strokeWidth=6f;p.strokeCap=Paint.Cap.ROUND;p.color=0xff284c5c.toInt()
            canvas.drawCircle(0f,0f,39f,p)
            p.color=mint76
            if(total>0)canvas.drawArc(-39f,-39f,39f,39f,-90f,360f*count/total,false,p)
            p.color=sky76;p.strokeWidth=1.6f
            repeat(24){canvas.drawLine(0f,-46f,0f,-48f,p);canvas.rotate(15f)}
            p.color=ice76;p.strokeWidth=3f
            canvas.drawRoundRect(-16f,-18f,16f,20f,5f,5f,p)
            canvas.drawLine(-16f,-7f,16f,-7f,p)
            for(x in listOf(-8f,8f))canvas.drawLine(x,-22f,x,-14f,p)
            p.color=mint76;canvas.drawLine(-8f,5f,-2f,11f,p);canvas.drawLine(-2f,11f,9f,0f,p)
            canvas.restore()
        }
    }
    fun overview(c:LinearLayout,upcoming:List<JSONObject>,all:List<JSONObject>,go:(String)->Unit,report:()->Unit){
        val tasks=all.flatMap{items83(it,"tasks83")}.filter{it.optString("assignee")==me}
        val done=tasks.count{it.optBoolean("done")}
        val next=tasks.filterNot{it.optBoolean("done")}.minByOrNull{it.optLong("due")}
        val box=card(c,true)
        val row=a.row76();val copy=a.row76(true)
        over(copy,"MY DAY    /    "+time(System.currentTimeMillis()).substringBefore("   ").uppercase(Locale.UK))
        line(copy,if(next==null)"All caught up" else if(tasks.size-done==1)"1 open task" else (tasks.size-done).toString()+" open tasks",23,ice76,true)
        line(copy,upcoming.size.toString()+" scheduled    ·    "+done+" completed",14,mint76,true)
        row.add76(copy,0,-2,1f);row.add76(Ring(a,done,tasks.size),78,78)
        box.add76(row)
        if(next!=null && prefs.getBoolean("due",true)){
            val deadline=next.optLong("due")
            line(box,if(deadline<System.currentTimeMillis())"Overdue   ·   "+time(deadline) else "Due   ·   "+time(deadline),14,warm76,true)
            line(box,next.getString("text"),16,ice76,true).maxLines=2
        }
        pair(box,button("My tasks","my",true,"tasks"){go("tasks83")},button("Reports","reports",icon="reports"){report()})
        if(prefs.getBoolean("tools",true))pair(box,button("Files","library",icon="files"){go("files83")},button("Polls","ballots",icon="poll"){go("polls83")})
        val r=a.row76()
        val edit=button("Customise","custom"){customise()}
        r.add76(a.type76(if(Follow83.enabled(a))"Task alerts on" else "Task alerts off",13,hint76),0,44,1f,3)
        r.add76(edit,114,44,m=3);box.add76(r)
    }
    private fun customise(){
        val names=arrayOf("Show nearest deadline","Show file and poll shortcuts","Automatic task reminders")
        val values=booleanArrayOf(prefs.getBoolean("due",true),prefs.getBoolean("tools",true),Follow83.enabled(a))
        fun apply(reset:Boolean){
            prefs.edit().putBoolean("due",reset || values[0]).putBoolean("tools",reset || values[1]).apply()
            Follow83.toggle(a,reset || values[2]);redraw()
            if(Follow83.enabled(a))a.planner80.permission()
        }
        AlertDialog.Builder(a).setTitle("Dashboard").setMultiChoiceItems(names,values){_,i,v->values[i]=v}
            .setPositiveButton("Apply"){_,_->apply(false)}.setNeutralButton("Reset"){_,_->apply(true)}.setNegativeButton("Back",null).show()
    }
    fun directory(page:String,left:LinearLayout,right:LinearLayout,all:List<JSONObject>,open:(String,String)->Unit){
        val what=when(page){"tasks83"->"Tasks";"files83"->"Files";else->"Poll"}
        val intro=card(left,true)
        over(intro,"WORKSPACE    /    "+all.size+" SCHEDULES")
        val mine=all.flatMap{p->items83(p,"tasks83").filter{it.optString("assignee")==me}.map{p to it}}.sortedBy{it.second.getLong("due")}
        if(what=="Tasks"){
            val leftCount=mine.count{!it.second.optBoolean("done")}
            line(intro,"$leftCount outstanding   ·   "+(mine.size-leftCount)+" done",19,ice76,true)
            line(intro,"Alerts arrive one hour before the deadline, when due, then daily for up to seven days. Android may delay them.")
            pair(intro,button(if(Follow83.enabled(a))"Follow-ups on" else "Follow-ups off","follow",Follow83.enabled(a)){
                Follow83.toggle(a,!Follow83.enabled(a));if(Follow83.enabled(a))a.planner80.permission();redraw()
            })
            mine.sortedBy{it.second.optBoolean("done")}.forEach{(p,t)->taskCard(left,p,t,false)}
        }else line(intro,if(what=="Files")"Shared documents" else "Meeting polls",21,ice76,true)
        if(all.isEmpty())line(intro,"Schedule a meeting first.")
        for(p in all){
            val block=card(right)
            val v=when(what){"Tasks"->items83(p,"tasks83").size.toString()+" tasks";"Files"->items83(p,"files83").size.toString()+" files"
                else->when(p.optJSONObject("poll83")?.optBoolean("closed")){false->"Live poll";true->"Closed poll";null->"No poll yet"}}
            over(block,if(p.optLong("at")==0L)"PAST MEETING" else time(p.getLong("at")).uppercase(Locale.UK))
            line(block,p.getString("title"),18,ice76,true)
            line(block,v+"   ·   @"+p.getString("owner"))
            pair(block,button("Open workspace","work_"+p.getString("id"),icon="tasks"){open(p.getString("id"),what)})
        }
    }
    fun show(p:JSONObject,left:LinearLayout,right:LinearLayout,live:Boolean){
        val id=p.getString("id")
        val host=p.getString("owner")==me
        if(!live){
            val title=card(left,true);over(title,if(host)"ORGANISER    /    WORKSPACE" else "TEAM    /    WORKSPACE")
            line(title,p.getString("title"),21,ice76,true)
            line(title,"Shared with the organiser and named invitees. Recurring dates use this same workspace.",13)
        }
        fun tab(name:String,icon:String)=button(name,"tab"+name,section==name,icon){
            section=name;redraw()
        }
        if(live){
            val r=a.row76()
            for(k in listOf("Tasks","Files","Poll","Recap"))r.add76(tab(k,"").apply{textSize=12f;pad76(1,1)},0,45,1f,2)
            left.add76(r)
        }else{
            pair(left,tab("Tasks","tasks"),tab("Files","files"))
            pair(left,tab("Poll","poll"),tab("Recap","topics"))
        }
        when(section){
            "Files"->files(p,right,host)
            "Poll"->poll(p,right,host)
            "Recap"->summary(p,right,host)
            else->{
                val tasks=items83(p,"tasks83").sortedBy{it.getLong("due")}.sortedBy{it.optBoolean("done")}
                val done=tasks.count{it.optBoolean("done")}
                val top=card(right,true)
                over(top,"ACTION ITEMS   /   $done OF "+tasks.size+" DONE")
                if(host)pair(top,button("Assign task","assign",true,"tasks"){taskEditor(p,null)})
                if(tasks.isEmpty())line(top,"No tasks assigned yet.")
                tasks.forEach{taskCard(right,p,it,true)}
            }
        }
    }
    fun post(p:JSONObject,op:String,change:(JSONObject)->Unit={}){
        val e=JSONObject().put("type","plan80").put("op",op).put("id",p.getString("id"))
        change(e)
        if(!a.groupRelay79(e))say("Reconnect to save changes")
    }
    private fun taskEditor(p:JSONObject,t:JSONObject?){
        val names=listOf(p.getString("owner"))+p.getJSONObject("links").keys().asSequence().toList().sorted()
        a.edit76("Action item",t?.optString("text").orEmpty(),"What needs doing?",140){value->
            if(value.isNotBlank())AlertDialog.Builder(a).setTitle("Assign to").setItems(names.map{"@"+it}.toTypedArray()){_,index->
                val c=Calendar.getInstance().apply{timeInMillis=t?.optLong("due") ?: (System.currentTimeMillis()+86400000L)}
                DatePickerDialog(a,{_,y,m,d->
                    c.set(y,m,d)
                    TimePickerDialog(a,{_,h,min->
                        c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,min);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0)
                        if(c.timeInMillis<=System.currentTimeMillis())say("Choose a future deadline")
                        else post(p,if(t==null)"task83" else "edit83"){
                            it.put("text",value.trim()).put("to",names[index]).put("due",c.timeInMillis).put("item",t?.optString("key").orEmpty())
                        }
                    },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true).show()
                },c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
            }.show()
        }
    }
    private fun taskCard(parent:LinearLayout,p:JSONObject,t:JSONObject,shared:Boolean){
        val box=card(parent);val key=t.getString("key")
        val done=t.getBoolean("done");val owner=p.getString("owner")==me
        val due=t.getLong("due");val late= !done && due<System.currentTimeMillis()
        val assignee=t.getString("assignee")
        over(box,when{done->"✓  DONE";late->"OVERDUE";else->"OPEN"}+"    /    "+if(shared)"@$assignee" else p.getString("title"))
        line(box,t.getString("text"),17,ice76,true)
        line(box,if(done)"Completed   ·   "+time(t.getLong("finished")) else "Due   ·   "+time(due),14,if(late)warm76 else mint76,true)
        if(owner || assignee==me)pair(box,button(if(done)"Reopen" else "Mark complete","done_"+key,!done){
            post(p,"done83"){it.put("item",key).put("on",!done)}
        })
        if(owner && shared)pair(box,button("Edit","edit_"+key){taskEditor(p,t)},button("Remove","delete_"+key){
            confirm("Remove this task?","Remove"){post(p,"removeTask83"){it.put("item",key)}}
        })
    }
    private fun poll(p:JSONObject,parent:LinearLayout,host:Boolean){
        val poll=p.optJSONObject("poll83")
        val block=card(parent,true)
        val closed=poll?.optBoolean("closed") ?:true
        over(block,if(poll==null)"MEETING POLL" else if(closed)"FINAL RESULTS" else "LIVE POLL")
        if(poll!=null){
            line(block,poll.getString("question"),19,ice76,true)
            val counts=poll.getJSONArray("counts");val sum=(0 until counts.length()).sumOf{counts.getInt(it)}
            line(block,if(sum==1)"1 vote" else "$sum votes",14,mint76,true)
            val options=poll.getJSONArray("options")
            for(i in 0 until counts.length()){
                val count=counts.getInt(i);val current=poll.optInt("mine",-1)==i
                val pct=if(sum==0)0 else (100*count+sum/2)/sum
                val name=options.getString(i)
                val row=button((if(current)"✓   " else "")+name+"     ·     $count    ($pct%)","vote"+i,current){
                    if(!closed)post(p,"vote83"){it.put("item",poll.getString("key")).put("choice",i)}
                }
                row.maxLines=4;row.isClickable=!closed;row.minHeight=a.dp76(46)
                block.add76(row,h=-2,m=4)
                block.add76(ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
                    max=100;progress=pct;progressTintList=android.content.res.ColorStateList.valueOf(if(current)mint76 else sky76)
                },h=10,m=4)
            }
            line(block,if(closed)"Voting has ended." else "Choose again to change your vote. Everyone sees the totals.",13)
            if(host && !closed)pair(block,button("Close poll","closePoll"){confirm("Close voting?","Close poll"){post(p,"close83"){it.put("item",poll.getString("key"))}}})
        }else line(block,"No poll yet. The organiser can open one.")
        if(host && closed)pair(block,button(if(poll==null)"New poll" else "Replace closed poll","ask",true,"poll"){
            a.edit76("Poll question","","What should the group decide?",140){q->
                if(q.isNotBlank())a.edit76("Two to six choices","","Separate options with commas",365){s->
                    val options=s.split(',').map{it.trim()}.filter{it.isNotEmpty()}
                    if(options.size !in 2..6 || options.any{it.length>60})say("Enter two to six options of up to 60 characters")
                    else post(p,"ask83"){it.put("text",q).put("options",JSONArray(options))}
                }
            }
        })
    }
    private fun summary(p:JSONObject,parent:LinearLayout,host:Boolean){
        val info=card(parent,true);val draft=p.optJSONObject("summary83")
        over(info,"MEETING SUMMARY")
        if(draft!=null){
            val state=when{draft.optBoolean("approved")->"Approved by everyone";draft.optBoolean("revise")->"Changes requested";else->"Awaiting approval"}
            line(info,state,19,ice76,true)
            line(info,draft.getInt("yes").toString()+" of "+draft.getInt("total")+" agreed",15,mint76,true)
            line(info,draft.getString("text"),16,ice76)
            if(!host)pair(info,button("Approve","yes",draft.optString("mine")=="yes"){
                post(p,"review83"){it.put("item",draft.getString("key")).put("on",true)}
            },button("Revise","no",draft.optString("mine")=="no"){
                post(p,"review83"){it.put("item",draft.getString("key")).put("on",false)}
            })
        }
        line(info,"The organiser and every named invitee must agree to the same text. Edits restart approval. Changing invitees clears the draft. Your private minutes stay separate.",13)
        if(host)pair(info,button(if(draft==null)"Draft summary" else "Revise summary","draft",true,"topics"){
            a.edit76("Shared summary",draft?.optString("text").orEmpty(),"Decisions and next steps",2000){s->
                if(s.isNotBlank())confirm("Share with all invited participants for approval?","Share"){post(p,"summary83"){it.put("text",s)}}
            }
        })
    }
    private fun files(p:JSONObject,parent:LinearLayout,host:Boolean){
        val id=p.getString("id");val docs=items83(p,"files83");val d=documents
        val block=card(parent,true)
        if(d.inPlan(id) && d.open){
            over(block,"DOCUMENT    /    "+(d.page+1)+" OF "+d.pages)
            line(block,d.title,17,ice76,true)
            if(d.image!=null)block.add76(ImageView(a).apply{adjustViewBounds=true;scaleType=ImageView.ScaleType.FIT_CENTER;setImageBitmap(d.image);contentDescription=d.title},h=-2)
            if(d.text.isNotEmpty())line(block,d.text,15,ice76)
            if(d.pages>1)pair(block,button("Previous","prev"){if(d.page>0)d.show(d.page-1)},button("Next","next"){if(d.page+1<d.pages)d.show(d.page+1)})
            pair(block,button("Save copy","saveFile",true){d.export()},button("Close","dismiss"){d.clear();redraw()})
            return
        }
        over(block,"SHARED FILES   /   "+docs.size+" OF 8")
        if(d.status.isNotEmpty())line(block,d.status,15,mint76,true)
        else if(docs.size<8)pair(block,button("Add attachment","attach",true,"files"){
            confirm("Share a file with everyone invited to this schedule?","Choose file"){d.choose(id)}
        })
        line(block,"Up to 4 MiB each. Preview PDF, text, PNG or JPEG. Other files can be saved.",13)
        for(f in docs){
            val row=card(parent)
            line(row,f.getString("name"),16,ice76,true)
            line(row,"@"+f.getString("by")+"   ·   "+Reports81.size(f.getLong("size")))
            val preview=button("Open","open_"+f.getString("key"),true){d.read(id,f)}
            if(host || f.getString("by")==me)pair(row,preview,button("Remove","remove_"+f.getString("key")){
                confirm("Remove this file from the meeting?","Remove"){post(p,"removeFile83"){it.put("item",f.getString("key"))}}
            })else pair(row,preview)
        }
    }
}
