package com.sentongoharuna.pulse

import android.Manifest
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.*
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import org.json.*
import java.util.concurrent.Executors

/** A link covers one selected occurrence. Never scan the user's calendar for meeting titles. */
internal class LinkedCalendar82(private val a:IslandLanCallActivity,private val say:(String)->Unit,
    private val submit:(JSONObject)->Boolean){
    private val db=a.duSharedPreferences("du.calendar82",Context.MODE_PRIVATE)
    private val provider=a.contentResolver
    private val main=Handler(Looper.getMainLooper())
    private val io=Executors.newSingleThreadExecutor()
    private var rows=emptyList<JSONObject>()
    private var ready=false
    private var watching=false
    private var picking=""
    private var epoch=0
    private val inFlight=mutableMapOf<String,Long>()
    private val permissions=arrayOf(Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR)
    private fun granted()=permissions.all{a.checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED}
    private val job=Runnable{sync()}
    private val watch=object:ContentObserver(main){
        override fun onChange(selfChange:Boolean){main.removeCallbacks(job);main.postDelayed(job,600)}
    }
    private fun observe(){
        if(!watching && granted() && db.all.isNotEmpty())runCatching{
            provider.registerContentObserver(CalendarContract.CONTENT_URI,true,watch);watching=true
        }
    }
    fun offline(){epoch++;ready=false;rows=emptyList();inFlight.clear();main.removeCallbacks(job)}
    fun forget(){offline();db.edit().clear().apply()}
    fun destroy(){
        offline();if(watching)runCatching{provider.unregisterContentObserver(watch)};io.shutdownNow()
    }
    fun update(list:List<JSONObject>){rows=list;ready=true;observe();sync()}
    fun linked(id:String)=db.contains(id)
    fun unlink(id:String){
        db.edit().remove(id).apply();inFlight.remove(id);epoch++
        say("Unlinked · the calendar copy stays on this phone")
    }
    fun event(id:String)=db.getString(id,null)?.let{JSONObject(it).getLong("event")}
    fun request(item:JSONObject){
        picking=item.getString("id")
        if(!granted())a.requestPermissions(permissions,822)else permission()
    }
    fun permission(){
        val item=rows.find{it.optString("id")==picking} ?:return
        if(!granted()){say("Allow calendar access or use Save a copy");return}
        val session=epoch
        io.execute{
            val options=mutableListOf<Pair<Long,String>>()
            runCatching{
                provider.query(Calendars.CONTENT_URI,arrayOf(Calendars._ID,Calendars.CALENDAR_DISPLAY_NAME,
                    Calendars.ACCOUNT_NAME),Calendars.CALENDAR_ACCESS_LEVEL+" >= ? AND "+Calendars.VISIBLE+"=1",
                    arrayOf(Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),null)?.use{c->
                    while(c.moveToNext())options.add(c.getLong(0) to (c.getString(1)+"  ·  "+c.getString(2)))
                }
            }
            main.post{
                if(ready && session==epoch && !a.isFinishing){
                    if(options.isEmpty())say("No writable calendar found. Use Save a copy.")
                    else AlertDialog.Builder(a).setTitle("Link this date to a calendar")
                        .setItems(options.map{it.second}.toTypedArray()){_,i->if(session==epoch && ready)link(item,options[i].first)}
                        .setNegativeButton("Cancel",null).show()
                }
            }
        }
    }
    private fun values(title:String,start:Long,zone:String,length:Long)=ContentValues().apply{
        put(Events.TITLE,title);put(Events.DTSTART,start);put(Events.DTEND,start+length)
        put(Events.EVENT_TIMEZONE,zone)
    }
    fun link(item:JSONObject,calendar:Long){
        val id=item.getString("id")
        if(!granted() || !ready || linked(id))return
        val session=epoch
        io.execute{
            runCatching{
                val at=item.getLong("at");val title=item.getString("title")
                val data=values(title,at,item.getString("zone"),3600000L)
                val marker="DU Camera · "+java.util.UUID.randomUUID()
                data.put(Events.CALENDAR_ID,calendar);data.put(Events.DESCRIPTION,marker)
                val uri=requireNotNull(provider.insert(Events.CONTENT_URI,data))
                val moves=item.optJSONObject("moves") ?:JSONObject()
                val origin=moves.keys().asSequence().firstOrNull{moves.optLong(it)==at}?.toLong() ?:at
                val rec=JSONObject().put("event",ContentUris.parseId(uri)).put("calendar",calendar)
                    .put("title",title).put("at",at).put("origin",origin).put("marker",marker)
                main.post{
                    if(ready && epoch==session){
                        db.edit().putString(id,rec.toString()).apply()
                        observe();say("Calendar linked");sync()
                    }
                }
            }.onFailure{main.post{if(session==epoch)say("Calendar could not save the event")}}
        }
    }
    private data class Local(val start:Long,val title:String,val duration:Long)
    private fun read(uri:Uri,r:JSONObject):Local?{
        val cols=arrayOf(Events.DTSTART,Events.TITLE,Events.DTEND,Events.CALENDAR_ID,Events.DESCRIPTION,Events.DELETED,Events.RRULE,Events.ALL_DAY)
        return requireNotNull(provider.query(uri,cols,null,null,null)).use{c->
            if(!c.moveToFirst() || c.getInt(5)!=0)return@use null
            require(c.getLong(3)==r.getLong("calendar") && c.getString(4)==r.getString("marker") &&
                c.getString(6).isNullOrBlank() && c.getInt(7)==0)
            val at=c.getLong(0)
            Local(at/60000*60000,c.getString(1).orEmpty().trim(),(c.getLong(2)-at).coerceAtLeast(60000L))
        }
    }
    fun sync(preferDu:String=""){
        if(!ready || !granted() || db.all.isEmpty())return
        val session=epoch
        for((id,raw) in db.all){
            if(raw !is String)continue
            val item=rows.find{it.optString("id")==id}
            io.execute{
                runCatching{
                    val r=JSONObject(raw);val uri=ContentUris.withAppendedId(Events.CONTENT_URI,r.getLong("event"))
                    val local=read(uri,r)
                    main.post{
                        if(!ready || epoch!=session || db.getString(id,null)!=raw || rows.find{it.optString("id")==id}!==item)return@post
                        if(local==null || item==null){
                            db.edit().remove(id).apply()
                            say(if(local==null)"Calendar event removed · DU meeting kept" else "Meeting ended or cancelled · review your calendar copy")
                            return@post
                        }
                        val origin=r.getLong("origin")
                        val du=item.optJSONObject("moves")?.optLong(origin.toString(),origin) ?:origin
                        if(du<System.currentTimeMillis()-7200000){db.edit().remove(id).apply();return@post}
                        val title=item.getString("title");val oldAt=r.getLong("at");val oldTitle=r.getString("title")
                        fun mark(){
                            db.edit().putString(id,r.put("title",title).put("at",du).toString()).apply()
                            inFlight.remove(id)
                        }
                        if(local.start==du && local.title==title){
                            if(du!=oldAt || title!=oldTitle)mark()
                            return@post
                        }
                        val mobile=local.start!=oldAt || local.title!=oldTitle
                        if(mobile && id!=preferDu && (du!=oldAt || title!=oldTitle || !item.has("links"))){
                            say("Calendar conflict · choose Use DU version or unlink");return@post
                        }
                        if(mobile && id!=preferDu){
                            if(local.title.length !in 1..60 || local.start<System.currentTimeMillis()){
                                say("Calendar needs a future time and a title of up to 60 characters");return@post
                            }
                            val now=SystemClock.elapsedRealtime()
                            if(now-(inFlight[id] ?:-30000L)<15000L)return@post
                            val change=JSONObject().put("type","plan80").put("op","calendar").put("id",id)
                                .put("at",du).put("newAt",local.start).put("title",local.title).put("revision",item.optInt("revision"))
                            if(submit(change))inFlight[id]=now
                        }else{
                            io.execute{
                                val ok=runCatching{
                                    read(uri,r)==local && provider.update(uri,values(title,du,item.getString("zone"),local.duration),null,null)==1
                                }.getOrDefault(false)
                                main.post{
                                    if(epoch==session && db.getString(id,null)==raw){
                                        if(ok){mark();say("Calendar updated")}else say("Calendar changed · refresh to check")
                                    }
                                }
                            }
                        }
                    }
                }.onFailure{main.post{if(epoch==session)say("Calendar access changed · unlink or check the event")}}
            }
        }
    }
}
