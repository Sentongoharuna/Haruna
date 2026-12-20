package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.*
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Always inspect Gallery URIs. A completed progress bar alone is not proof a file is still there. */
internal object TakeFiles56{
    private val keys=listOf("source","two","three")
    private val titles=listOf("01   Clean","02   Facial analysis","03   Interview review")
    private data class FileInfo(val uri:Uri,val bytes:Long,val type:String)
    private fun inspect(a:Activity,uri:Uri):FileInfo{
        val size=a.contentResolver.openFileDescriptor(uri,"r")?.use{it.statSize} ?: error("Cannot open saved video")
        require(size!=0L){"Empty video"}
        return FileInfo(uri,size,a.contentResolver.getType(uri)?:"video/*")
    }
    private fun digest(a:Activity,u:Uri):String{
        val hash=MessageDigest.getInstance("SHA-256")
        requireNotNull(a.contentResolver.openInputStream(u)).use{s->
            val buf=ByteArray(128*1024)
            while(true){
                if(Thread.currentThread().isInterrupted)throw InterruptedException()
                val n=s.read(buf)
                if(n<0)break
                hash.update(buf,0,n)
            }
        }
        return hash.digest().joinToString(""){"%02x".format(Locale.ROOT,it.toInt() and 255)}
    }
    fun show(a:Activity){
        val state=InterviewQueue49.state(a)
        val body=WorkflowSetup.column(a)
        val heading=WorkflowSetup.title(a,"").apply{tag="files56_state"}
        val current=WorkflowSetup.title(a,"")
        val items=WorkflowSetup.column(a)
        val report=WorkflowSetup.title(a,"").apply{setTextIsSelectable(true);tag="files56_report"}
        val tools=StudioTileGrid(a,142,2)
        body.addView(heading);body.addView(current);body.addView(items)
        body.addView(tools);body.addView(report)
        val dialog=WorkflowSetup.sheet(a,"Interview take files",body)
        val main=Handler(Looper.getMainLooper())
        val worker=java.util.concurrent.Executors.newSingleThreadExecutor()
        var task:java.util.concurrent.Future<*>?=null
        var last=""
        var generation=0
        fun key(name:String,id:String,run:()->Unit)=WorkflowSetup.button(a,name,"files56_"+id,run).apply{minHeight=a.px15(48)}
        fun update(force:Boolean){
            val id=state.getString("latest",null)
            if(id.isNullOrBlank()){
                heading.text="No queued interview in this installation"
                current.text="Record in Interview Cam with permission, then press Stop. You can also choose a saved video in Interview Cam."
                return
            }
            val review=state.getBoolean(id+"review",true)
            val percent=state.getInt(id+"percent",0)
            val uris=keys.map{state.getString(id+it,null)?.let{u->Uri.parse(u)}}
            val title=state.getString(id+"status","Queued")
            val time=state.getLong(id+"capture56",0L)
            val suffix=if(time>0L)"\n"+DateFormat.getDateTimeInstance().format(Date(time))else ""
            heading.text=(if(percent<0)"Export interrupted" else "$percent%")+"   ·   "+title+state.getString(id+"eta","").orEmpty()+suffix
            current.text=state.getString(id+"summary","").orEmpty()
            val token="$id$uris/${percent==100}/${percent<0}"
            if(!force && token==last)return
            last=token
            val version=++generation
            task?.cancel(true)
            items.removeAllViews();tools.removeAllViews()
            report.text=state.getString(id+"audit53","").orEmpty()
            fun alive()=dialog.isShowing && !a.isDestroyed && !a.isFinishing && generation==version
            val rows=titles.mapIndexed{i,s->
                val label=WorkflowSetup.title(a,s+"   ·   "+when{
                    uris[i]!=null->"Checking access"
                    i==2 && !review->"Review switched off"
                    percent<0 || percent==100->"No saved file"
                    else->"Waiting"
                })
                val box=WorkflowSetup.column(a);box.addView(label)
                items.addView(box);label to box
            }
            tools.addView(key("Refresh","refresh"){update(true)})
            task=worker.submit{
                val info=uris.map{u->u?.let{runCatching{inspect(a,it)}.getOrNull()}}
                main.post{
                    if(!alive())return@post
                    for(i in info.indices){
                        val f=info[i]
                        val (label,box)=rows[i]
                        if(f==null){
                            if(uris[i]!=null)label.text=titles[i]+"   ·   File moved or access lost"
                            continue
                        }
                        val size=if(f.bytes>0L)"%.1f MB".format(Locale.UK,f.bytes/1e6)else "Size unavailable"
                        label.text=titles[i]+"   ·   "+size
                        box.addView(key("Play "+titles[i],"play_$i"){
                            if(a is DevelopUgandaCameraActivity)a.openInterviewVideo(f.uri)
                            else runCatching{
                                a.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(f.uri,f.type)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                            }.onFailure{Toast.makeText(a,"No compatible player available",Toast.LENGTH_SHORT).show()}
                        })
                    }
                    val needed=if(review)3 else 2
                    val available=info.take(needed).filterNotNull()
                    if(available.isNotEmpty())tools.addView(key("Check sound","sound"){
                        if(task?.isDone==false){
                            Toast.makeText(a,"A check is running. Refresh to cancel it.",Toast.LENGTH_SHORT).show()
                        }else{
                            report.text="Checking decoded sound…"
                            task=worker.submit soundCheck@{
                                val result=mutableListOf<String>()
                                for((i,f) in info.withIndex()){
                                    if(Thread.currentThread().isInterrupted)return@soundCheck
                                    if(f==null)continue
                                    val name=titles[i]
                                    val label=try{
                                        AudioProof56.decode(a,f.uri){pc->
                                            val line="Decoding sound   ·   $name   ·   $pc%"
                                            main.post{if(alive())report.text=line}
                                        }?.label()?:"No audio track"
                                    }catch(_:InterruptedException){return@soundCheck}
                                    catch(_:Exception){"Cannot decode this audio format or access the source"}
                                    result.add(name+"\n"+label)
                                }
                                main.post{if(alive())report.text=result.joinToString("\n\n")}
                            }
                        }
                    })
                    if(available.size!=needed)return@post
                    if(a is DevelopUgandaCameraActivity){
                        tools.addView(key("Linked player","linked"){
                            dialog.dismiss()
                            InterviewPlayback49.show(a,available[1].uri,available.getOrNull(2)?.uri,current.text.toString(),id)
                        })
                    }
                    fun runCheck(hash:Boolean){
                        if(task?.isDone==false){Toast.makeText(a,"A check is running. Refresh to cancel it.",Toast.LENGTH_SHORT).show();return}
                        report.text=if(hash)"Reading files for SHA-256…" else "Checking picture and audio timing…"
                        task=worker.submit{
                            val result=runCatching{
                                if(hash)available.mapIndexed{i,v->titles[i]+"\n"+digest(a,v.uri)}.joinToString("\n\n")
                                else TakeAudit53.checkSaved(a,available.map{it.uri})
                            }.getOrElse{"Could not verify all saved files. Refresh and check Gallery access."}
                            main.post{if(alive())report.text=result}
                        }
                    }
                    tools.addView(key("Recheck files","audit"){runCheck(false)})
                    tools.addView(key("File checksums","hash"){runCheck(true)})
                }
            }
        }
        val poll=object:Runnable{
            override fun run(){
                if(!dialog.isShowing || a.isDestroyed || a.isFinishing)return
                update(false)
                main.postDelayed(this,1200)
            }
        }
        dialog.setOnDismissListener{generation++;main.removeCallbacks(poll);worker.shutdownNow()}
        poll.run()
    }
}
