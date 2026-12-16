package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.*
import android.speech.*
import android.text.InputType
import android.view.*
import android.widget.*
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.*
import java.util.Locale
import kotlin.math.*

/** Extractive TextRank over the currently visible snippets. No chat log, remote model or background replies. */
internal object IslandText26 {
    fun summary(texts:List<String>):List<String>{
        val lines=texts.asSequence().flatMap{it.split(Regex("(?<=[.!?])\\s+|\\n+")).asSequence()}
            .map{it.trim()}.filter{it.isNotBlank()}.distinct().take(42).toList()
        if(lines.size<=3)return lines
        val tokens=lines.map{line->line.lowercase(Locale.ROOT).split(Regex("[^\\p{L}\\p{N}]+")).filter{it.length>2}.toSet()}
        val n=lines.size
        val graph=Array(n){i->DoubleArray(n){j->
            if(i==j)0.0 else tokens[i].intersect(tokens[j]).size/sqrt(max(1,tokens[i].size*tokens[j].size).toDouble())
        }}
        val totals=graph.map{it.sum()}
        var score=DoubleArray(n){1.0/n}
        repeat(12){
            score=DoubleArray(n){j->.15/n+.85*(0 until n).sumOf{i->
                if(totals[i]==0.0)score[i]/n else score[i]*graph[i][j]/totals[i]
            }}
        }
        return lines.indices.sortedByDescending{score[it]}.take(3).sorted().map{lines[it]}
    }
    fun pinKey(pkg:String,name:String)= "priority26."+java.util.UUID.nameUUIDFromBytes((pkg+"\n"+name).toByteArray())
    fun pinned(c:Context,item:IslandAlerts.Item)=item.title.isNotBlank() &&
        IslandAlerts.prefs(c).getBoolean(pinKey(item.pkg,item.title),false)
    val targets=linkedMapOf("English" to "en","Swahili" to "sw","French" to "fr","Arabic" to "ar","Chinese" to "zh",
        "Portuguese" to "pt","German" to "de","Hindi" to "hi","Spanish" to "es","Italian" to "it")
    fun target(c:Context)=IslandAlerts.prefs(c).getString("target26","English") ?: "English"
    fun language(a:Activity){
        val labels=targets.keys.toTypedArray()
        AlertDialog.Builder(a).setTitle("Translate to").setSingleChoiceItems(labels,labels.indexOf(target(a))){d,i->
            IslandAlerts.prefs(a).edit().putString("target26",labels[i]).apply();d.dismiss()
            Toast.makeText(a,"Translate to "+labels[i],Toast.LENGTH_SHORT).show()
        }.show()
    }
    fun translate(a:Activity,item:IslandAlerts.Item,out:TextView){
        fun allowed()=out.isAttachedToWindow && !a.isDestroyed && !a.isFinishing && IslandAlerts.allowed(a) &&
            IslandAlerts.on(a,"details") && IslandAlerts.visible(a).contains(item)
        val input=item.text.ifBlank{item.title}
        if(input.isBlank())return
        val name=target(a)
        val target=targets[name] ?:return
        out.text="Identifying language…"
        val id=LanguageIdentification.getClient()
        id.identifyLanguage(input).addOnCompleteListener{result->
            id.close()
            if(!allowed())return@addOnCompleteListener
            val lang=if(result.isSuccessful)TranslateLanguage.fromLanguageTag(result.result) else null
            when(lang){
                null->out.text="Language unavailable"
                target->out.text="Already in "+name
                else->{
                    val translator=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(lang).setTargetLanguage(target).build())
                    out.text="Preparing offline model over Wi-Fi…"
                    translator.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build())
                        .addOnCompleteListener{model->
                            if(!allowed() || !model.isSuccessful){
                                translator.close()
                                if(allowed())out.text="Model unavailable. Connect to Wi-Fi and retry."
                            }else translator.translate(input).addOnCompleteListener{translated->
                                translator.close()
                                if(allowed())out.text=if(translated.isSuccessful)name+"    /    "+translated.result else "Translation unavailable"
                            }
                        }
                }
            }
        }
    }
    fun snooze(a:Activity,item:IslandAlerts.Item){
        if(Build.VERSION.SDK_INT<26)return
        val delays=listOf(5,15,30,60,120)
        AlertDialog.Builder(a).setTitle("Snooze this Android notification")
            .setItems(delays.map{"$it minutes"}.toTypedArray()){_,i->
                if(IslandAlerts.allowed(a) && item in IslandAlerts.visible(a)){
                    runCatching{IslandAlerts.service?.snoozeNotification(item.key,delays[i]*60000L)}
                        .onFailure{Toast.makeText(a,"Snooze unavailable",Toast.LENGTH_SHORT).show()}
                }
            }.show()
    }
    fun replyAction(n:Notification,pkg:String)=n.actions?.firstOrNull{
        it.actionIntent?.creatorPackage==pkg && it.remoteInputs?.any{r->r.allowFreeFormInput}==true &&
            (Build.VERSION.SDK_INT<28 || it.semanticAction==Notification.Action.SEMANTIC_ACTION_REPLY ||
                it.semanticAction==Notification.Action.SEMANTIC_ACTION_NONE)
    }
    fun current(a:Activity,item:IslandAlerts.Item):Notification?{
        if(!IslandAlerts.allowed(a) || !IslandAlerts.on(a,"details") || item !in IslandAlerts.visible(a))return null
        return runCatching{
            IslandAlerts.service?.getActiveNotifications(arrayOf(item.key))?.firstOrNull{
                it.packageName==item.pkg && it.postTime==item.time && it.notification.visibility!=Notification.VISIBILITY_SECRET
            }?.notification
        }.getOrNull()
    }
    fun reply(a:Activity,item:IslandAlerts.Item){
        if(current(a,item)==null || item.text.isBlank() && item.title.isBlank())return
        val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(a.px15(16),0,a.px15(16),0)}
        val draft=EditText(a).apply{
            hint="Type a reply";minLines=2;maxLines=6;isSaveEnabled=false
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        val status=TextView(a).apply{text="Check the recipient and draft before sending."}
        val dictate=Button(a).apply{text="Dictate on this phone"}
        body.addView(draft);body.addView(dictate);body.addView(status)
        val d=AlertDialog.Builder(a).setTitle(item.app+"   /   "+item.title).setView(body)
            .setNegativeButton("Cancel",null).setPositiveButton("Send",null).create()
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        var speech:SpeechRecognizer?=null
        val watch:()->Unit={if(current(a,item)==null)d.dismiss()}
        d.setOnDismissListener{IslandAlerts.unsubscribe(watch);speech?.destroy();draft.setText("")}
        d.show()
        IslandAlerts.subscribe(watch)
        dictate.setOnClickListener{
            if(Build.VERSION.SDK_INT<31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(a)){
                status.text="On-device speech unavailable. Type your reply instead.";return@setOnClickListener
            }
            if(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
                a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),2627);return@setOnClickListener
            }
            runCatching{
                speech?.destroy()
                val recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(a)
                speech=recognizer
                recognizer.setRecognitionListener(object:RecognitionListener{
                    override fun onReadyForSpeech(params:Bundle?){status.text="Listening…"}
                    override fun onBeginningOfSpeech(){}
                    override fun onRmsChanged(rmsdB:Float){}
                    override fun onBufferReceived(data:ByteArray?){}
                    override fun onEndOfSpeech(){status.text="Preparing draft…"}
                    override fun onError(code:Int){status.text="Speech unavailable. Try again or type."}
                    override fun onResults(results:Bundle?){
                        if(!d.isShowing || current(a,item)==null)return
                        val s=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if(s!=null)draft.setText(s)
                        status.text="Review the draft, then tap Send."
                    }
                    override fun onPartialResults(results:Bundle?){}
                    override fun onEvent(type:Int,params:Bundle?){}
                })
                recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
            }.onFailure{status.text="Dictation unavailable"}
        }
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            val message=draft.text.toString().trim()
            if(message.isEmpty()){status.text="Write a reply first";return@setOnClickListener}
            val action=current(a,item)?.let{replyAction(it,item.pkg)}
            val input=action?.remoteInputs?.firstOrNull{it.allowFreeFormInput}
            if(action==null || input==null){status.text="Notification changed. Reopen it.";return@setOnClickListener}
            val payload=Intent()
            RemoteInput.addResultsToIntent(arrayOf(input),payload,Bundle().apply{putCharSequence(input.resultKey,message)})
            runCatching{action.actionIntent.send(a,0,payload)}.onSuccess{
                d.dismiss();Toast.makeText(a,"Reply handed to "+item.app,Toast.LENGTH_SHORT).show()
            }.onFailure{status.text="Reply unavailable. Open the original app."}
        }
    }
}

internal fun IslandHub26.notifications26(){
    val summary=card("01   Notification centre")
    val live=line(summary)
    every{live.text=IslandAlerts.title(a)+"   ·   "+IslandAlerts.visible(a).map{it.pkg}.distinct().size+" sources"}
    val actions=row(summary)
    key(actions,"Inbox","inbox"){open(IslandAlerts.activity(a))}
    key(actions,"Apps","apps"){open(IslandAlerts.activity(a,1))}
    key(actions,"Access","grant"){open(IslandAlerts.activity(a,3))}
    line(summary,"Only the unlocked Inbox shows message text, sender pictures, summaries and available replies.",13)
    val list=card("02   Active apps")
    val counts=line(list)
    every{
        counts.text=IslandAlerts.visible(a).groupBy{it.app}.entries.joinToString("\n"){it.key+"    /    "+it.value.size}.ifEmpty{"No active alerts"}
    }
    val rules=card("03   Notification tools")
    toggle(rules,"App vibration patterns","patterns",false)
    key(row(rules),"Choose notification languages","languages"){IslandText26.language(a)}
    toggle(rules,"Translate expanded messages","translate",false)
    line(rules,"Models download over Wi-Fi. Notifications stay on your device.",12)
}
internal fun IslandHub26.insights26(){
    val brief=card("01   Notification summary")
    line(brief,"Rank the key sentences across active messages on this phone. Enable private text to see the summary.")
    key(row(brief),"Open private summary","summary"){open(IslandAlerts.activity(a).putExtra("brief26",true))}
    key(row(brief),"Translation language","language"){IslandText26.language(a)}
    val checklist=card("02   Camera readiness")
    val tips=line(checklist)
    every{
        val s=devices.last
        tips.text=buildList<String>{
            if((s.percent ?:100)<20)add("Charge the phone before a long take.")
            if((s.free ?:Long.MAX_VALUE)<2_000_000_000L)add("Free up storage before recording.")
            if((s.heat ?:0)>=2)add("Let the device cool before shooting.")
            if((feed?.gaps ?:0)>0)add("Check recording frame gaps before continuing.")
            feed?.audioWarning?.let{add(it)}
            feed?.remaining(s.free)?.let{add("Estimated capacity   /   "+it)}
        }.joinToString("\n").ifEmpty{"No current power, storage or heat warnings."}
    }
    key(row(checklist),"Scene and frame analysis","analysis"){go(2)}
    val report=card("03   Alert activity")
    val label=line(report)
    every{
        val items=IslandAlerts.visible(a)
        val top=items.groupBy{it.app}.maxByOrNull{it.value.size}
        label.text=(top?.let{"Most active   /   "+it.key+"   ·   "+it.value.size+"\n"} ?: "")+
            items.count{it.priority}+" high importance   /   "+items.count{it.ongoing}+" ongoing"
    }
}
