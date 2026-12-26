package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.view.View
import android.widget.*
import kotlin.math.*
import kotlinx.coroutines.*

internal object Coach32 {
    fun remember(c:android.content.Context,mode:String){
        if(mode.isBlank())return
        val p=Guidance95.prefs(c)
        if(!p.getBoolean("remember32",true))return
        val key="capture32."+mode.take(96)
        val sorted=p.all.keys.filter{it.startsWith("capture32.")}.sortedBy{p.getInt(it,0)}
        val e=p.edit()
        if(sorted.size>=30 && key !in sorted)e.remove(sorted.first())
        e.putInt(key,p.getInt(key,0)+1).apply()
    }
    fun open(a:Activity){
        val camera=a as? DevelopUgandaCameraActivity
        val cinema=a as? Cinema94
        if(camera==null && cinema==null)return
        val dock=IconDock973.forHost(a)
        val store=dock?.store?:if(cinema!=null)FieldStore9732(a,Cam19.MAIN).takeIf{it.on("linkCinema")} else null
        val prefs=Guidance95.prefs(a)
        var genre=prefs.getInt("crew32",-1)
        var topic="setup"
        val dialogue=Dialogue33()
        val box=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff09131e.toInt());setPadding(32,20,32,20)}
        val q=EditText(a).apply{tag="crew32_question";hint="For example, filming an interview";setTextColor(Color.WHITE);setHintTextColor(0xffa8b7ce.toInt());maxLines=3}
        val answer=TextView(a).apply{tag="crew32_answer";textSize=16f;setTextColor(Color.WHITE);setPadding(8,20,8,20)}
        val context=TextView(a).apply{textSize=14f;setTextColor(0xff94e5d3.toInt())}
        val d=AlertDialog.Builder(a).setTitle("Live Coach   /   Production").setView(ScrollView(a).apply{addView(box)})
            .setNegativeButton("Done",null).create()
        val go=Button(a).apply{tag="crew32_go";text="Ask Live Coach";isAllCaps=false
            setTextColor(Color.BLACK);background=android.graphics.drawable.GradientDrawable().apply{cornerRadius=32f;setColor(0xff83e8d7.toInt())}}
        val point=Button(a).apply{isAllCaps=false;setTextColor(Color.BLACK)}
        val memory=Prompt34()
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
        var task:Job?=null
        var generated=0
        val test=Button(a).apply{
            text="Test local answers   ·   4 questions";isAllCaps=false;visibility=View.GONE
            tag="coach35_test"
        }
        val additional=TextView(a).apply{tag="coach35_result";setTextColor(0xff9ce9df.toInt());textSize=15f;setPadding(8,8,8,12);visibility=View.GONE}
        val ai=CheckBox(a).apply{
            text="On-device AI for this session";setTextColor(Color.WHITE);tag="production34_ai"
            setOnCheckedChangeListener{_,on->
                task?.cancel();memory.clear();generated=0
                test.visibility=if(on)View.VISIBLE else View.GONE
                additional.visibility=if(on)View.VISIBLE else View.GONE
                additional.text="Uses your next questions, recent replies and technical readings locally. No files or notes are shared. Requires an installed model."
            }
        }
        d.setOnDismissListener{scope.cancel();memory.clear()}
        listOf(q,go,ai,additional,test,context,answer,point).forEach{box.addView(it,-1,-2)}
        val history=prefs.getBoolean("remember32",true)
        fun reply(input:String){
            val text=input.lowercase()
            val hit=Crew32.topic(text)
            if(hit>=0)genre=hit
            val inferred=dialogue.understand(text,hit,topic)
            if(dialogue.reset)genre=-1
            if(inferred!="clarify")topic=inferred
            val rig=cinema?.rig
            val readings=camera?.studioReadings()
            val iso=readings?.get("ISO / gain")?.toIntOrNull()?:rig?.live?.iso?:0
            val intent=Crew32.genres.getOrNull(genre)
            val meter=rig?.meter
            val current=store?.active()
            val last=store?.list("takes")?.firstOrNull()
            val count=prefs.getInt("ask32.$topic",0)
            if(prefs.getBoolean("remember32",true)&&input.isNotBlank())
                prefs.edit().putInt("crew32",genre).putInt("ask32.$topic",count+1).apply()
            val favourite=listOf("setup","grade","frame","exposure","sound","result","trouble","stage").maxByOrNull{prefs.getInt("ask32.$it",0)}
            context.text=(intent?:"Describe a shoot")+"   /   "+topic+"   ·   ISO "+(iso.takeIf{it>0}?:"—")
            if(favourite!=null && prefs.getInt("ask32.$favourite",0)>=2)context.append("\nFrequent topic   ·   "+favourite)
            val preferred=prefs.all.keys.filter{it.startsWith("capture32.")}.maxByOrNull{prefs.getInt(it,0)}
            if(preferred!=null && prefs.getInt(preferred,0)>1)context.append("\nFrequent setup   ·   "+preferred.removePrefix("capture32."))
            val extra=when(topic){
                "compare"->{
                    val pair=store?.list("takes")?.take(2).orEmpty()
                    if(pair.size<2)"Record two takes in this journal to compare them." else pair.mapIndexed{i,t->
                        (if(i==0)"Latest" else "Previous")+"   ·   "+t.optString("title")+"   ·   "+FieldMath9732.clock(t.optLong("duration"))+
                            "   ·   "+(if(t.optInt("samples")>0)"Peak "+FieldMath9732.db(t.optInt("peak")) else "No level samples")+
                            (if(t.has("captureGaps"))"   ·   "+t.optInt("captureGaps")+" timing gaps" else "")
                    }.joinToString("\n")+"\nPlay both at the same volume and compare movement before rating."
                }
                "delivery"->"Open Field desk → Takes → Deliver. Try AVC and SDR for broad playback support."
                "sound"->{
                    val s=IslandFeed.forHost(a).sound32
                    "Try "+Review32.names[Crew32.audio.getOrNull(genre)?:0]+" for delivery. "+Review32.advice(s.ceiling,s.loud,s.quiet,s.samples)
                }
                "trouble"->camera?.performance973?.fault?:rig?.issue?.takeIf{rig.ready==false}?:camera?.let{Guidance95.camera(it)?.text}
                    ?:"No current recording fault reported. Check recording space, camera availability and microphone access."
                "stage"->if(current!=null)"Direct   ·   "+current.optString("title")+"\n"+current.optString("cue")+
                    "\nCapture ${current.optInt("seconds")} seconds, then check the take and mark the shot complete."
                    else "Open Plan in Field desk. Choose a production template or write a shot list, then set your slate."
                "result"->last?.let{store.summary(it)}?:rig?.lastFile?.let{"Last cinematic take   ·   ${it.name}\nReview in Takes and inspect the recording report."}
                    ?:"No take in this journal yet. Record a short test and check levels before the full take."
                "frame"->camera?.coachFraming95()?.text?:camera?.let{
                    val roll=it.v273RollDeg()
                    if(roll!=null&&abs(roll-90*round(roll/90))>5)"Level the horizon and check headroom again."
                    else "Place the eyes near the upper third, with space ahead of the gaze. Keep the head inside the safe area."
                }?:"Use the thirds grid for the subject. Check the horizon, headroom and edge distractions."
                "exposure"->(if(iso>=800)"Noise risk. Add light before raising ISO. " else "")+
                    (cinema?.let{Guidance95.cinema(it).filter{r->r.lesson in listOf("shutter","shadows","highlights")}.joinToString("\n"){r->r.text}}?.ifBlank{null}
                    ?:camera?.coachData95()?:"Inspect important highlights and shadow detail on Meter.")
                "grade"->when{
                    rig?.mode?.hdr==true->"Review HLG10 in Takes. Use a matched HDR transform before a creative SDR LUT."
                    meter?.clipped?.any{it>3}==true->"Reduce exposure first. Lower the curve near input 220 for a softer shoulder. Clipped detail cannot be recovered."
                    (meter?.grey?.toDouble()?:50.0)<15||iso>800->"Watch noise. Lift the 64 point about 5 codes and anchor 128. Compare before adding grain."
                    genre==1||genre==2->"Preview Portrait at 30%. Hold neutral grey at 128. Reduce warmth if skin turns orange."
                    else->"Compare Natural with Autumn Cinema at 35%. Try input 48 → 44 and 192 → 197 to add gentle contrast."
                }
                else->Crew32.advice.getOrNull(genre)?:"Try wedding, interview, music video, documentary, short film or social media. Follow up with sound, exposure, framing, grade, next shot, last take or troubleshooting."
            }
            answer.text=dialogue.compose(input,inferred,extra,rig?.live?.fps?.toInt()?:0)
            task?.cancel()
            if(dialogue.reset){
                memory.clear();generated=0;additional.visibility=View.GONE
            }else if(ai.isChecked&&input.isNotBlank()){
                additional.visibility=View.VISIBLE
                additional.text="Checking on-device support…"
                if(android.os.Build.VERSION.SDK_INT<31||!Conversation953.allowed(a)){
                    additional.text="On-device AI unavailable or paused. Offline coaching remains active."
                }else{
                    val prompt=memory.build(input,if(rig==null)"Camera" else "Cinematic",intent,iso,
                        rig?.live?.fps?.toInt()?:0,dialogue.fps,store?.list("shots")?.size?:0,
                        last?.optLong("duration")?:0,last?.optInt("samples")?:0,last?.optInt("peak")?:0,last?.optInt("written34")?:0)
                    task=scope.launch{
                        val started=android.os.SystemClock.elapsedRealtime()
                        val result=try{Nano953.ask(prompt)}
                            catch(e:TimeoutCancellationException){"On-device response timed out. Try a shorter question."}
                            catch(e:CancellationException){throw e}
                            catch(_:Exception){"Local model unavailable. Use the offline guide."}
                            catch(_:LinkageError){"This device does not support local generation."}
                        if(isActive&&d.isShowing&&ai.isChecked){
                            if(result.startsWith("On-device suggestion")){
                                generated++;memory.add(input,result)
                                additional.text="Local reply $generated   ·   ${android.os.SystemClock.elapsedRealtime()-started} ms\n"+result
                            }else additional.text=result
                        }
                    }
                }
            }
            val tag=if(cinema!=null)"cine94."+when(topic){"frame"->"Focus";"grade"->"Grade";"exposure"->"Exposure";"result"->"Takes";else->"Camera"}
                else "cam62_"+when(topic){"frame"->"AF";"grade"->"LUT";"exposure"->"Monitor";else->"Q"}
            val v=a.window.decorView.findViewWithTag<View>(tag)
            point.visibility=if(v?.isShown==true)View.VISIBLE else View.GONE
            point.text=if(tag=="cam62_Q")"Show quick controls" else "Show "+tag.substringAfterLast('.').substringAfterLast('_')
            point.setOnClickListener{d.dismiss();if(v?.isShown==true)Walk95.point(a,v)}
        }
        test.setOnClickListener{
            task?.cancel()
            additional.visibility=View.VISIBLE
            task=scope.launch{
                val trial=Prompt34()
                val log=StringBuilder()
                val cases=listOf(
                    "We are filming at 25 fps and 180 degrees. What shutter speed in 1/N seconds?" to "1/50",
                    "Keep that angle. What if the rate doubles?" to "1/100",
                    "Now use 90 degrees at 50 fps. What shutter speed?" to "1/200",
                    "Keep 90 degrees but return to the original 25 fps. What shutter speed?" to "1/100")
                for((i,pair) in cases.withIndex()){
                    if(!d.isShowing||!isActive||!ai.isChecked)return@launch
                    if(android.os.Build.VERSION.SDK_INT<31||!Conversation953.allowed(a)){
                        log.append("Model paused or unsupported. Offline guidance stays available.");break
                    }
                    val (question,expected)=pair
                    additional.text=log.toString()+"Checking local answer ${i+1} of 4…"
                    val started=android.os.SystemClock.elapsedRealtime()
                    val result=try{
                        Nano953.ask(trial.build(question,"Practice",null,0,0,0,0,0,0,0,0))
                    }catch(e:TimeoutCancellationException){"Local test timed out."}
                    catch(e:CancellationException){throw e}
                    catch(_:Exception){"Local generation unavailable."}
                    catch(_:LinkageError){"Local model unsupported."}
                    if(!result.startsWith("On-device suggestion")){log.append(result);break}
                    trial.add(question,result)
                    log.appendLine("${i+1}. $question")
                    log.appendLine("Reference $expected s   ·   ${android.os.SystemClock.elapsedRealtime()-started} ms")
                    log.appendLine(result).appendLine()
                }
                if(isActive&&d.isShowing&&ai.isChecked)additional.text=log.toString()
            }
        }
        go.setOnClickListener{reply(q.text.toString().take(500));q.setText("");q.hint="Ask a follow-up, e.g. what about sound?"}
        box.addView(CheckBox(a).apply{
            setTextColor(Color.WHITE);text="Remember shoot type, formats and topics locally";isChecked=history
            setOnCheckedChangeListener{_,on->
                val edit=prefs.edit().putBoolean("remember32",on)
                if(!on){edit.remove("crew32");prefs.all.keys.filter{it.startsWith("ask32.")||it.startsWith("capture32.")}.forEach{edit.remove(it)}}
                edit.apply()
            }
        })
        if(dock!=null)box.addView(CheckBox(a).apply{
            text="Solid question mark with Island colours";setTextColor(Color.WHITE);isChecked=prefs.getBoolean("solid32",true)
            setOnCheckedChangeListener{_,on->prefs.edit().putBoolean("solid32",on).apply()}
        })
        box.addView(TextView(a).apply{setTextColor(0xffc3d0de.toInt());text="Try 25 fps at 180°, then ‘at 50 instead?’ • Say ‘start over’ to clear this setup."})
        reply("");d.show()
    }
}
