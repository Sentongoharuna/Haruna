package com.sentongoharuna.pulse

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.work.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Persist the consented take, not an Activity or the next session's preferences. */
internal object InterviewQueue49 {
    @Volatile var foreground52=false
    fun state(c:Context)=c.duSharedPreferences("du.interview49.jobs",Context.MODE_PRIVATE)
    fun file(c:Context,key:String)=File(c.noBackupFilesDir,"interviews49").also{it.mkdirs()}.resolve("$key.json")
    fun enqueue(c:Context,source:Uri,t:DevelopUgandaFivemods9DualOutputExporter.TakeMetadata){
        val p=requireNotNull(t.interviewPlan)
        require(p.on("Burn into video") && t.interviewDisclaimer)
        val key=java.util.UUID.randomUUID().toString()
        val data=JSONObject().put("timestamps52",JSONArray(p.capture52)).put("speech51",p.speech51).put("source",source.toString()).put("draft",p.draft50).put("id",t.takeId).put("speaker",p.speaker)
            .put("time",t.capturedAtMs).put("off",JSONArray(p.off.toList())).put("tint",p.tint)
            .put("style",p.style).put("density",p.density).put("opacity",p.opacity).put("size",p.size)
            .put("pace",p.pace).put("sensitivity",p.sensitivity).put("base",p.baseMs)
            .put("weight",p.thickness47).put("tap",p.requireTap).put("marks",JSONArray(p.marks))
            .put("picks",JSONArray(p.picks.map{v->JSONArray(listOf(v.ms,v.x,v.y,v.aspect,v.mirror,v.fill))}))
            .put("turns",JSONArray(p.cues47.map{it.json()}))
        val out=android.util.AtomicFile(file(c,key));val st=out.startWrite()
        try{st.write(data.toString().toByteArray());out.finishWrite(st)}catch(e:Exception){out.failWrite(st);throw e}
        state(c).edit().putString("latest",key).putString(key+"status","Queued").putInt(key+"percent",0)
            .putString(key+"source",source.toString()).putString(key+"draft",p.draft50).putBoolean(key+"review",p.on("Review master")).commit()
        schedule(c,key)
    }
    private fun schedule(c:Context,key:String){
        val req=OneTimeWorkRequest.Builder(InterviewWorker49::class.java)
            .setInputData(Data.Builder().putString("key",key).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR,10,TimeUnit.SECONDS)
            .addTag("interview-"+key).build()
        WorkManager.getInstance(c.applicationContext).enqueueUniqueWork("du-interviews-49",ExistingWorkPolicy.APPEND_OR_REPLACE,req)
    }
    fun restore(c:Context){
        // Covers process death between the atomic write and WorkManager's DB commit.
        val app=c.applicationContext
        Thread{
            runCatching{
                val wm=WorkManager.getInstance(app)
                File(app.noBackupFilesDir,"interviews49").listFiles()?.filter{it.extension=="json"}?.forEach{f->
                    val key=f.nameWithoutExtension
                    if(!key.matches(Regex("[0-9a-f-]{36}")))return@forEach
                    val pending=wm.getWorkInfosByTag("interview-"+key).get()
                    if(f.exists() && pending.all{it.state.isFinished} && state(app).getInt(key+"percent",0) in 0..99)schedule(app,key)
                }
            }.onFailure{android.util.Log.w("DU49","Recovery",it)}
        }.start()
    }
    fun plan(j:JSONObject):Plan27 {
        val off=j.getJSONArray("off");val marks=j.getJSONArray("marks");val picks=j.getJSONArray("picks")
        val points=j.optJSONArray("timestamps52")?:JSONArray()
        return Plan27(capture52=List(points.length()){points.getLong(it)},speech51=j.optBoolean("speech51"),draft50=j.optString("draft"),style=j.getInt("style"),tint=j.getInt("tint"),density=j.getInt("density"),
            size=j.getInt("size"),opacity=j.getInt("opacity"),pace=j.getInt("pace"),
            sensitivity=j.getInt("sensitivity"),baseMs=j.getInt("base"),thickness47=j.getInt("weight"),
            off=(0 until off.length()).map{off.getString(it)}.toSet(),
            marks=(0 until marks.length()).map{marks.getLong(it)},speaker=j.optString("speaker"),
            requireTap=j.optBoolean("tap"),cues47=j.turns47(),picks=(0 until picks.length()).map{i->
                val a=picks.getJSONArray(i)
                Pick27(a.getLong(0),a.getDouble(1).toFloat(),a.getDouble(2).toFloat(),a.getDouble(3).toFloat(),a.getBoolean(4),a.getBoolean(5))
            })
    }
}

class InterviewWorker49(c:Context,parameters:WorkerParameters):Worker(c,parameters){
    private val app=c.applicationContext
    private val key=requireNotNull(inputData.getString("key"))
    private val state=InterviewQueue49.state(app)
    private val main=Handler(Looper.getMainLooper())
    @Volatile private var active:DevelopUgandaFivemods9DualOutputExporter?=null
    private val future=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
    private fun notification(title:String,percent:Int,eta:String=""):ForegroundInfo{
        val nm=app.getSystemService(NotificationManager::class.java)
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("du49","Interview exports",NotificationManager.IMPORTANCE_LOW))
        val n=NotificationCompat.Builder(app,"du49").setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("DU Camera 52   /   Interview").setContentText("$title  ·  $percent%$eta")
            .setProgress(100,percent,false).setOngoing(true).setOnlyAlertOnce(true).build()
        return if(Build.VERSION.SDK_INT>=29)ForegroundInfo(4921,n,if(Build.VERSION.SDK_INT>=35)ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING else ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else ForegroundInfo(4921,n)
    }
    private fun completion52(two:Uri){
        if(InterviewQueue49.foreground52 || !androidx.core.app.NotificationManagerCompat.from(app).areNotificationsEnabled())return
        runCatching{
            val view=android.content.Intent(android.content.Intent.ACTION_VIEW)
                .setDataAndType(two,"video/mp4").addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            val click=android.app.PendingIntent.getActivity(app,key.hashCode(),view,android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            val n=NotificationCompat.Builder(app,"du49").setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle("DU Camera 52   /   Interview ready").setContentText("Open Video 2   ·   Facial analysis")
                .setContentIntent(click).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setAutoCancel(true).build()
            app.getSystemService(NotificationManager::class.java).notify(key,52,n)
        }.onFailure{android.util.Log.w("DU52","Could not display export notification",it)}
    }
    private var last=-1
    private val samples=ArrayDeque<Pair<Int,Long>>()
    private var stage=""
    private fun update(title:String,percent:Int){
        val p=percent.coerceIn(0,100)
        if(last==p && stage==title)return
        if(p<last || stage!=title)samples.clear()
        last=p;stage=title
        val now=android.os.SystemClock.elapsedRealtime()
        samples.addLast(p to now)
        while(samples.size>14)samples.removeFirst()
        val end=if(title.startsWith("2 ") && state.getBoolean(key+"review",true))75 else 100
        val first=samples.first()
        val eta=if(p-first.first>=3 && now-first.second>=1800 && p<end){
            val msPerPoint=(now-first.second)/(p-first.first)
            val secs=(msPerPoint*(end-p)/1000L).coerceAtLeast(1L)
            "  ·  ~"+(if(secs<60)"$secs s" else "${secs/60}m ${secs%60}s")+" in stage"
        }else ""
        state.edit().putString(key+"status",title).putString(key+"eta",eta).putInt(key+"percent",p).apply()
        if(!isStopped && p in 0..99)runCatching{setForegroundAsync(notification(title,p,eta))}
    }
    override fun onStopped(){
        super.onStopped()
        future.cancel(false)
        main.post{active?.cancel()}
    }
    override fun doWork():Result{
        val file=InterviewQueue49.file(app,key)
        if(!file.exists())return Result.success()
        return try{
            val j=JSONObject(android.util.AtomicFile(file).readFully().toString(Charsets.UTF_8))
            val source=Uri.parse(j.getString("source"))
            val p=InterviewQueue49.plan(j)
            val needReview=p.on("Review master")
            val snap=InterviewBurn48.saved(p).copy(takeId=j.getString("id"),capturedAtMs=j.getLong("time"),interviewPlan=p)
            fun readable(u:Uri)=runCatching{app.contentResolver.openFileDescriptor(u,"r")?.use{it.statSize!=0L}==true}.getOrDefault(false)
            var second=state.getString(key+"two",null)?.let{Uri.parse(it)}?.takeIf{readable(it)}
            if(second==null){
                val takes=app.duSharedPreferences("interview27.takes",0)
                val uri=takes.getString("last",null)
                val m=uri?.let{takes.getString(it,null)}?.let{runCatching{JSONObject(it)}.getOrNull()}
                if(uri!=null && m!=null && m.optString("job51")==key && m.optString("source")==source.toString() && readable(Uri.parse(uri))){
                    second=Uri.parse(uri)
                    state.edit().putString(key+"two",uri).commit()
                }else state.edit().remove(key+"two").remove(key+"three").commit()
            }
            val saved=second?.let{app.duSharedPreferences("interview27.takes",0).getString(it.toString(),null)}?.let{JSONObject(it)}
            val doc=saved?.let{Store47.read(app,it)}
            val existingReview=saved?.optString("review47")?.takeIf{it.isNotEmpty() && readable(Uri.parse(it))}
            if(second!=null && (!needReview || existingReview!=null)){
                state.edit().putString(key+"three",existingReview).apply()
                update("Saved",100);completion52(requireNotNull(second));file.delete();return Result.success()
            }
            if(doc==null)second=null
            val start=if(second==null)0 else 75
            runCatching{setForegroundAsync(notification("Preparing interview",start)).get(10,TimeUnit.SECONDS)}
                .onFailure{android.util.Log.w("DU49","Foreground scheduling",it)}
            update("Preparing video",start)
            main.post{
                if(!isStopped)try{
                    val engine=DevelopUgandaFivemods9DualOutputExporter(app,{false}){future.complete(it)}
                    active=engine
                    engine.job51=key
                    if(p.speech51 && second==null)engine.speech51=Speech51(app,source)
                    engine.onAnalysis48={_,_,uri->
                        second=uri
                        LivePass50.draft(app,p.draft50)?.delete()
                        state.edit().putString(key+"two",uri.toString()).commit()
                        update(if(needReview)"3  /  Interview review" else "Verifying",if(needReview)75 else 99)
                    }
                    engine.onGraphProgress={_,pc->
                        if(pc!=null && !isStopped){
                            val review=second!=null
                            val pct=if(review)75+pc*24/100 else pc*(if(needReview)74 else 98)/100
                            update(if(review)"3  /  Interview review" else "2  /  Facial intelligence",pct)
                        }
                    }
                    if(second!=null && doc!=null)engine.review47(source,requireNotNull(second),doc,snap)
                    else engine.enqueue(source,snap)
                }catch(e:Exception){future.completeExceptionally(e)}
            }
            val outcome=future.get()
            val two=requireNotNull(outcome.brandUri){outcome.detail}
            check(readable(two)){"Cannot reopen analysis master"}
            if(needReview){
                val review=requireNotNull(outcome.review47){outcome.detail}
                check(review!=two && review!=source && readable(review)){"Cannot reopen interview review"}
            }
            state.edit().putString(key+"two",two.toString()).putString(key+"three",outcome.review47?.toString())
                .putString(key+"summary",outcome.detail).commit()
            update("Saved",100)
            completion52(two)
            file.delete()
            Result.success()
        }catch(e:Exception){
            android.util.Log.e("DU49","Interview export attempt "+(runAttemptCount+1),e)
            if(isStopped)return Result.retry()
            val reason=(e.cause?.message ?: e.message ?: "Video unavailable").substringAfterLast(": ").take(128)
            if(runAttemptCount<2){
                update("Retry "+(runAttemptCount+1)+" · "+reason,0)
                Result.retry()
            }else{
                LivePass50.draft(app,state.getString(key+"draft",null))?.delete()
                val message=if(reason.contains("No measurable video frames")||reason.contains("No face tracked"))
                    "No measurable video frames. No usable face. Check lighting and framing." else reason
                state.edit().putString(key+"status",message).putInt(key+"percent",-1).commit()
                file.delete()
                // A failed take must not cancel other interviews queued behind it.
                Result.success(Data.Builder().putString("failed",reason).build())
            }
        }
    }
}
