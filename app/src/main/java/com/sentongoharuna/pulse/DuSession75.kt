package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import com.sentongoharuna.du.Device75
import org.json.JSONObject

internal class DuSession75(private val a:IslandLanCallActivity,private val live:DuLiveText){
    private var book=DuJournal("")
    private val main=Handler(Looper.getMainLooper())
    private val prefs=WorkflowSetup.prefs(a)
    private val vote=DuCaptionVote()
    private var asking=false
    private var session=""
    private var prompt:AlertDialog?=null
    private var noteDialog:AlertDialog?=null
    private val shares=DuShare75()
    private var receivedId=""
    private var sentId=""
    private var received=""
    private val history=mutableListOf<String>()
    private val seen=mutableSetOf<String>()
    private var revision=0
    private var localMute=true
    val speech=DuSpeech75(a,{id,text->
        if(!a.groupLine79(id,text))spoken(id,text)
    },{if(!a.groupFailure79())audioFailure()})
    val requested get()=vote.request.isNotEmpty()
    private fun members()=setOf(a.ownHandle(),a.remote())
    private fun eligible()=a.active() && !a.moving() && a.liveChannel() && IslandInCallService.active()==null &&
        a.remote().isNotEmpty() && book.call.isNotEmpty()
    private fun post(type:String,id:String,body:String="")=
        a.sendData(JSONObject().put("type","du75_"+type).put("id",id).put("body",body))
    fun bind(value:DuJournal){
        stop(false);dropShares(false);book=value;history.clear();revision=0;seen.clear()
    }
    fun stop(notify:Boolean=true){
        val id=vote.request
        vote.reset();session="";asking=false;speech.stop()
        prompt?.dismiss();prompt=null
        live.clearCaptions()
        if(notify && id.isNotBlank())post("stop",id)
        if(id.isNotBlank())a.show("Captions stopped · fresh consent required")
        a.routeChanged()
    }
    fun pause(){stop();dropShares(true)}
    fun mute(quiet:Boolean){
        localMute=quiet
        speech.transmit(session.isNotBlank() && !quiet && eligible())
    }
    private fun audioFailure(){stop();a.show("Speech input unavailable · captions stopped")}
    private fun activate(id:String){
        if(!eligible() || !vote.allowed(id,members()) || !speech.ready){stop();return}
        session=id;speech.start(id);mute(localMute)
        a.show("Captions on · [word?] indicates uncertainty")
        a.routeChanged()
    }
    private fun expiry(id:String){
        main.postDelayed({if(vote.request==id && session.isEmpty())stop()},30000)
    }
    fun captionButton(){
        if(requested){stop();return}
        if(!eligible() || !speech.ready){a.show("Prepare the caption language before the call");return}
        val peer=a.remote();val current=book
        prompt=AlertDialog.Builder(a).setTitle("Allow spoken captions?")
            .setMessage("Each device transcribes its own outgoing DU speech and sends words to the other participant. Translations may be inaccurate. Either person can stop at any time.")
            .setNegativeButton("Cancel",null).setPositiveButton("Allow and ask"){_,_->
                if(current===book && eligible() && peer==a.remote() && !requested){
                    val id=newDuId()
                    vote.start(id,members());vote.accept(id,a.ownHandle());asking=true
                    if(post("ask",id)){expiry(id);a.show("Waiting for @$peer");a.routeChanged()}else stop()
                }
            }.show()
    }
    private fun ask(id:String){
        if(requested || !speech.ready || !eligible()){post("stop",id);return}
        prompt?.dismiss()
        vote.start(id,members());vote.accept(id,a.remote());asking=false;expiry(id)
        a.routeChanged()
        prompt=AlertDialog.Builder(a).setTitle("@"+a.remote()+" requests spoken captions")
            .setMessage("Allow each device to transcribe its outgoing DU speech and send words to the other participant? Either person can stop. Translations may be inaccurate.")
            .setPositiveButton("Allow this call"){_,_->
                if(eligible() && vote.accept(id,a.ownHandle())){if(!post("yes",id))stop()}else stop()
            }.setNegativeButton("Decline"){_,_->stop()}.setOnCancelListener{stop()}.show()
    }
    private fun spoken(id:String,text:String){
        if(id!=session || localMute || !eligible() || !vote.allowed(id,members()))return
        if(post("words",id,text))display(id,"You",text) else stop()
    }
    private fun display(id:String,who:String,text:String){
        if(id!=session || text.isBlank() || !vote.allowed(id,members()))return
        val key=newDuId()
        live.caption(key,"Spoken · $who\n"+text.take(1200))
        speech.translate(id,text.take(1200)){translation->
            if(id==session && vote.allowed(id,members()))live.translated(key,translation)
        }
    }
    fun event(e:JSONObject){
        val type=e.optString("type").removePrefix("du75_")
        val id=e.optString("id");val body=e.optString("body")
        if(!id.matches(Regex("[a-f0-9-]{36}")))return
        if(type=="stop"){if(id==vote.request)stop(false);return}
        if(!eligible())return
        when(type){
            "ask"->if(seen.add(id))ask(id)
            "yes"->if(asking && session.isEmpty() && vote.accept(id,a.remote())){
                if(post("begin",id))activate(id) else stop()
            }
            "begin"->if(!asking && session.isEmpty() && id==vote.request)activate(id)
            "words"->display(id,"@"+a.remote(),body)
            "propose"->if(seen.add(id))receiveProposal(id,body.toIntOrNull() ?:return)
            "approve"->{
                val content=shares.approve(a.remote(),id) ?:return
                audit(a.remote(),"approved",id)
                if(post("share",id,content)){sentId=id;a.show("Approved summary sent")}else a.show("Delivery failed · request approval again")
            }
            "decline"->if(shares.proposal?.id==id){shares.clear();audit(a.remote(),"declined",id);a.show("Summary declined")}
            "share"->if(id==receivedId && received.isEmpty() && body.length in 1..2000 && accepted==id){
                received=body;accepted="";audit(a.remote(),"shared",id)
                a.show("Summary received · open Notes")
            }
            "withdraw"->{
                if(id==receivedId){received="";receivedId="";accepted="";noteDialog?.dismiss();audit(a.remote(),"withdrew",id)}
                if(id==sentId || id==shares.proposal?.id){sentId="";shares.clear();audit(a.remote(),"withdrew",id)}
                a.show("Shared summary withdrawn")
            }
        }
    }
    private var accepted=""
    private fun audit(handle:String,verb:String,id:String){
        val t=android.text.format.DateFormat.getTimeFormat(a).format(java.util.Date())
        history.add("$t · @$handle $verb · "+id.take(8))
    }
    private fun dropShares(notify:Boolean){
        for(id in listOfNotNull(shares.proposal?.id,receivedId,sentId).filter{it.isNotEmpty()}.distinct()){
            if(notify)post("withdraw",id)
            audit(a.ownHandle(),"withdrew",id)
        }
        shares.clear();receivedId="";received="";sentId="";accepted="";revision++
        noteDialog?.dismiss();noteDialog=null
    }
    fun noteChanged(){
        revision++
        for(id in listOfNotNull(shares.proposal?.id,sentId).filter{it.isNotEmpty()}){
            post("withdraw",id);audit(a.ownHandle(),"withdrew after edit",id)
        }
        shares.clear();sentId=""
    }
    private fun receiveProposal(id:String,count:Int){
        if(receivedId.isNotEmpty() || count !in 1..2000){post("decline",id);return}
        receivedId=id
        fun respond(yes:Boolean){
            if(receivedId!=id || !eligible())return
            if(yes)accepted=id else receivedId=""
            audit(a.ownHandle(),if(yes)"approved" else "declined",id)
            if(!post(if(yes)"approve" else "decline",id)){accepted="";receivedId=""}
        }
        noteDialog=AlertDialog.Builder(a).setTitle("Receive a summary from @"+a.remote()+"?")
            .setMessage("$count characters · no note content has been sent. You can withdraw it from this session.")
            .setPositiveButton("Approve"){_,_->respond(true)}.setNegativeButton("Decline"){_,_->respond(false)}
            .setOnCancelListener{respond(false)}.show()
    }
    fun notes(){
        if(!eligible())return
        val current=book
        val options=arrayOf("Edit private note","Preview a summary to share","Read received summary",
            "Withdraw sharing","Approval history","Privacy and deletion")
        AlertDialog.Builder(a).setTitle("Notes · private by default").setItems(options){_,index->
            if(current!==book || !eligible())return@setItems
            when(index){
                0->live.editNote()
                1->{
                    val rev=revision
                    val edit=EditText(a).apply{setText(book.note);hint="Write a summary";filters=arrayOf(android.text.InputFilter.LengthFilter(2000))}
                    AlertDialog.Builder(a).setTitle("Edit summary locally").setView(edit).setNegativeButton("Cancel",null)
                        .setPositiveButton("Preview"){_,_->
                            val exact=edit.text.toString()
                            if(exact.isNotBlank() && current===book && rev==revision && eligible()){
                                val who=a.remote()
                                AlertDialog.Builder(a).setTitle("Exact summary for @$who").setMessage(exact)
                                    .setNegativeButton("Cancel",null).setPositiveButton("Ask before sending"){_,_->
                                        if(current===book && rev==revision && eligible() && a.remote()==who){
                                            noteChanged()
                                            val p=shares.propose(who,exact)
                                            if(post("propose",p.id,exact.length.toString())){
                                                audit(a.ownHandle(),"proposed",p.id);a.show("Awaiting approval · content stays here")
                                            }else shares.clear()
                                        }
                                    }.show()
                            }
                        }.show()
                }
                2->noteDialog=AlertDialog.Builder(a).setTitle("Received summary").setMessage(received.ifEmpty{"Nothing shared"})
                    .setPositiveButton("Close",null).show()
                3->dropShares(true)
                4->AlertDialog.Builder(a).setTitle("This call · approval history").setMessage(history.joinToString("\n").ifEmpty{"No proposals"})
                    .setPositiveButton("Close",null).show()
                5->privacy()
            }
        }.show()
    }
    fun privacy(){
        val items=arrayOf("Clear live text and drafts","Delete private and shared notes","Delete local speech and selected translation models",
            "Forget server and contact searches","Reset accessibility preferences")
        AlertDialog.Builder(a).setTitle("Call privacy")
            .setMessage("On this device · "+book.lines.size+" messages · "+book.note.length+" private note characters\n\nText, notes, captions and the approval log stay in memory for this call. Handoff copies text and private notes to the other device you approve. Exported documents and other participants’ copies are separate.")
            .setPositiveButton("Manage data"){_,_->
                AlertDialog.Builder(a).setItems(items){_,i->
                    AlertDialog.Builder(a).setTitle(items[i]+"?").setNegativeButton("Cancel",null)
                        .setPositiveButton("Confirm"){_,_->when(i){
                            0->{stop();book.eraseText();live.bind(book);a.show("Local text and draft cleared")}
                            1->{dropShares(true);book.note="";history.clear();a.show("Local notes and approval history cleared")}
                            2->{if(a.active())a.show("End the call before deleting models") else speech.remove()}
                            3->if(!a.active())a.forgetServer() else a.show("End the call before disconnecting")
                            4->live.resetStyle()
                        }}.show()
                }.show()
            }.setNegativeButton("Close",null).show()
    }
}
