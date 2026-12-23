package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.view.*
import android.widget.*

/** Reflow the same call, message list and composer across display and keyboard changes. */
internal class MeetingStage79(private val a:IslandLanCallActivity,private val click:(String)->Unit){
    private fun label(t:String,size:Int,ink:Int=ice76,bold:Boolean=false)=a.type76(t,size,ink,bold)
    private fun button(id:String,t:String)=a.btn76(t){click(id)}.apply{
        tag="du79_"+id;textSize=13f;pad76(4,1);minHeight=0
    }
    val root=a.row76(true).apply{visibility=View.GONE;tag="du79_stage"}
    private val headline=label("Group call",21,ice76,true)
    private val pulse=label("",13,mint76,true)
    private val badge=label("",12,sky76,true)
    private val info=label("",13,hint76)
    private val body=a.row76()
    private val grid=a.row76(true).apply{tag="du79_grid"}
    private val side=a.row76(true).apply{background=a.shape76(slate76,line76,19);pad76(7,5)}
    private val tabs=a.row76()
    private val chat=button("chat","Live text")
    private val list=button("people","People")
    private val hand=button("hand","Raise")
    private var order81=emptyList<String>()
    private var turn81=""
    private val cc=button("cc","Captions")
    private val timeline=a.row76(true)
    private val scroll=ScrollView(a).apply{addView(timeline);isFillViewport=false;isVerticalScrollBarEnabled=false}
    private val compose=a.row76()
    val draft=EditText(a).apply{
        tag="du79_text";hint="Message everyone";setHintTextColor(hint76);setTextColor(ice76)
        setSingleLine(true);textSize=15f;pad76(11,2);background=a.shape76(night76,line76,17)
        filters=arrayOf(android.text.InputFilter.LengthFilter(1200))
        imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_SEND
        setOnEditorActionListener{_,code,_->if(code==android.view.inputmethod.EditorInfo.IME_ACTION_SEND){click("send");true}else false}
    }
    private val actions=a.row76()
    private val mic=button("mic","Mic off")
    private val cam=button("cam","Cam off")
    private val invite=button("invite","+ Invite")
    private val screen=button("share","Share")
    private val more=button("more","More")
    private val layout=button("view","Speaker")
    private val tiles=mutableMapOf<String,ImageView>()
    private val cache=mutableMapOf<String,Bitmap>()
    private var last=""
    private var wide=false
    private var peopleTab=false
    private var roomTab=false
    var plan83=""
    private var workspace=false
    private val work=button("workspace","Work").apply{
        contentDescription="Meeting tasks, shared files, poll and recap";visibility=View.GONE
    }
    fun refresh83(){if(workspace)panel()}
    private var preferDocs=false
    private var keyboard83=false
    fun open83(){
        workspace=!workspace;peopleTab=false;roomTab=false;draft.clearFocus()
        if(workspace){a.planner80.desk83.section="Files";preferDocs=a.duSharedPreferences("du.desk83",0).getBoolean("focusWide",false)}
        else preferDocs=false
        resize(wide,keyboard83);panel();scroll.scrollTo(0,0)
    }
    val room82=RoomPanel82(a,click)
    private val roomButton=button("room82","Room").apply{contentDescription="Agenda, attendance and private minutes"}
    private var members:Map<String,Seat79> = emptyMap()
    private var connected=emptySet<String>()
    private var local=""
    private var lead=""
    private var presenter=""
    private var selfAdmin=false
    private var mutedHere=emptySet<String>()
    private var history=listOf<Line79>()
    private var unread=0
    init{
        val header=a.row76()
        header.add76(roomButton,59,44,m=2)
        val title=a.row76(true)
        if(Glass93.on(a)){
            header.background=Island89.header(a)
            actions.background=Glass93.panel(a,24)
            title.tap76{Island89.open(a,"Meeting")}
            title.contentDescription="Meeting status and DU Island"
            pulse.fontFeatureSettings="tnum"
        }
        title.add76(headline,h=26);title.add76(pulse,h=19)
        header.add76(title,0,-2,1f,5)
        header.add76(layout,77,42,m=3)
        header.add76(button("leave","Leave").apply{
            setTextColor(0xffffb0b4.toInt());background=a.shape76(0xff4c222c.toInt(),0xff823e50.toInt(),15)
        },68,42,m=3)
        root.add76(header,h=57)
        val hint=a.row76()
        hint.add76(badge,-2,27,m=3);hint.add76(info,0,27,1f,3)
        root.add76(hint,h=34)
        body.addView(grid);body.addView(side)
        root.add76(body,-1,0,1f)
        for(v in listOf(chat,list,hand,cc,work))tabs.add76(v,0,44,1f,2)
        side.add76(tabs)
        side.add76(scroll,-1,0,1f)
        compose.add76(draft,0,45,1f,2)
        compose.add76(button("send","Send").apply{
            setTextColor(night76);background=a.shape76(mint76,0,16)
        },69,45,m=2)
        side.add76(compose)
        for(v in listOf(mic,cam,invite,screen,more))actions.add76(v,0,50,1f,2)
        root.add76(actions,h=59)
        resize(false,false)
    }
    fun resize(split:Boolean,keyboard:Boolean){
        wide=split;last="";keyboard83=keyboard
        val big=workspace && preferDocs
        body.orientation=if(split)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        grid.visibility=if(keyboard && !split)View.GONE else View.VISIBLE
        grid.layoutParams=if(split)LinearLayout.LayoutParams(0,-1,if(big).40f else .575f)else LinearLayout.LayoutParams(-1,0,.54f)
        side.layoutParams=(if(split)LinearLayout.LayoutParams(0,-1,if(big).60f else .425f)else LinearLayout.LayoutParams(-1,0,.46f)).apply{
            if(split)leftMargin=a.dp76(6)else topMargin=a.dp76(5)
        }
        if(root.isShown)click("redraw")
    }
    fun frame(h:String,b:Bitmap){cache[h]=b;tiles[h]?.setImageBitmap(b)}
    fun clear(){tiles.clear();cache.clear();grid.removeAllViews();timeline.removeAllViews();draft.setText("")
        workspace=false;plan83="";preferDocs=false;work.visibility=View.GONE
        members=emptyMap();history=emptyList();roomTab=false;room82.clear();peopleTab=false;unread=0;last="";root.visibility=View.GONE}
    fun roomTab82(){if(workspace){workspace=false;resize(wide,keyboard83)};roomTab=!roomTab;peopleTab=false;draft.clearFocus()
        (a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(root.windowToken,0)
        panel();scroll.scrollTo(0,0)
    }
    fun tab(people:Boolean){
        if(workspace){workspace=false;resize(wide,keyboard83)}
        roomTab=false;peopleTab=people
        if(!people)unread=0
        draft.clearFocus()
        if(people)(a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(root.windowToken,0)
        panel()
    }
    private fun style(v:TextView,on:Boolean){
        v.setTextColor(if(on)night76 else hint76)
        v.background=a.shape76(if(on)mint76 else slate76,if(on)0 else line76,14)
    }
    fun lines(items:List<Line79>,incoming:Boolean=false){
        history=items
        if((peopleTab || roomTab || workspace) && incoming)unread++
        panel()
    }
    private fun role(h:String)=when{h==lead->"Host";room82.moderator(h)->"Moderator";members[h]?.co==true->"Co-host";else->"Member"}
    private fun initials(h:String)=label(h.take(2).uppercase(),17,sky76,true).apply{
        gravity=Gravity.CENTER;background=a.shape76(0xff173349.toInt(),0xff305674.toInt(),27)
    }
    private val readings=mutableMapOf<String,TextView>()
    private var waiting80=emptyList<String>()
    private var invitations80=emptyList<String>()
    private var locked80=false
    fun access(queue:List<String>,pending:List<String>,locked:Boolean){
        waiting80=queue;invitations80=pending;locked80=locked
        list.text=if(queue.isEmpty())"People · "+members.size else "Waiting · "+queue.size
    }
    fun metrics(mesh:GroupMesh79){
        room82.tick()
        for((name,v) in readings){
            val label=mesh.quality80(name)
            if(v.text!=label)v.text=label
            v.setTextColor(when{label.startsWith("Poor") || label.startsWith("Fair")->warm76
                label.startsWith("Good")->mint76;else->sky76})
        }
    }
    private fun panel(){
        chat.text=if(unread>0)"Text · "+unread else "Live text"
        list.text=if(waiting80.isEmpty())"People · "+members.size else "Waiting · "+waiting80.size
        if(order81.isNotEmpty() && waiting80.isEmpty())list.text="Queue "+order81.size
        style(work,workspace);style(chat,!peopleTab && !roomTab && !workspace);style(list,peopleTab);style(roomButton,roomTab)
        compose.visibility=if(peopleTab || roomTab || workspace)View.GONE else View.VISIBLE
        timeline.removeAllViews()
        readings.clear();room82.resetViews()
        if(workspace){
            val p=a.planner80.all83.firstOrNull{it.optString("id")==plan83}
            if(p==null)timeline.add76(label("A named invitation is required for shared work.",14).apply{maxLines=3})
            else{
                if(wide){
                    val r=a.row76()
                    r.add76(label("WORKSPACE",12,sky76,true),0,44,1f,2)
                    r.add76(a.btn76(if(preferDocs)"Widen video" else "Widen files"){
                        preferDocs=!preferDocs
                        a.duSharedPreferences("du.desk83",0).edit().putBoolean("focusWide",preferDocs).apply()
                        resize(true,keyboard83)
                    }.apply{tag="du83_widen";textSize=13f},120,44,m=2)
                    timeline.add76(r)
                }
                a.planner80.desk83.show(p,timeline,timeline,true)
            }
            return
        }
        if(roomTab){room82.draw(timeline);return}
        if(peopleTab){
            if(room82.manages() && local.isNotBlank()){
                if(waiting80.isNotEmpty())timeline.add76(label("WAITING ROOM    /    "+waiting80.size,12,warm76,true).apply{pad76(8,2)},h=26)
                for(h in waiting80){
                    val row=a.row76().apply{background=a.shape76(night76,line76,16);pad76(5,4)}
                    row.add76(label("@"+h,14,ice76,true),0,48,1f,4)
                    row.add76(button("admit/"+h,"Admit"),69,48,m=2)
                    row.add76(button("deny/"+h,"Decline").apply{setTextColor(warm76)},69,48,m=2)
                    timeline.add76(row,m=3)
                }
                for(h in invitations80){
                    val row=a.row76()
                    row.add76(label("Invited @"+h,14,sky76,true),0,48,1f,3)
                    row.add76(button("retract/"+h,"Cancel invite"),112,48,m=3)
                    timeline.add76(row)
                }
                if(local==lead)timeline.add76(button("lock80",if(locked80)"Locked   ·   Unlock meeting" else "Lock meeting").apply{
                    setTextColor(if(locked80)warm76 else sky76)
                },h=46,m=3)
            }else if(locked80)timeline.add76(label("Meeting locked",14,warm76,true),h=36)
            if(turn81!="" || order81.isNotEmpty()){
                timeline.add76(label("SPEAKING ORDER   /   "+order81.size+" WAITING",12,sky76,true).apply{pad76(6,3)},h=26)
                if(turn81!=""){
                    val row=a.row76().apply{background=a.shape76(0xff103334.toInt(),0xff23615a.toInt(),14);pad76(6,2)}
                    row.add76(label("Now   ·   @"+turn81,15,mint76,true),0,44,1f,3)
                    if(room82.manages())row.add76(button("done/"+turn81,"Finish"),70,44,m=2)
                    timeline.add76(row,m=2)
                }
                for((i,h) in order81.withIndex()){
                    val row=a.row76().apply{background=a.shape76(night76,line76,15);pad76(4,3)}
                    row.add76(label((i+1).toString(),14,warm76,true).apply{gravity=Gravity.CENTER},22,42)
                    row.add76(label("@"+h,14,ice76,true),0,42,1f,2)
                    if(room82.manages()){
                        if(i>0)row.add76(button("first/"+h,"First"),52,44,m=2)
                        row.add76(button("grant/"+h,"Speak").apply{setTextColor(mint76)},59,44,m=2)
                        row.add76(button("lower/"+h,"Lower"),57,44,m=2)
                    }
                    timeline.add76(row,m=2)
                }
                timeline.add76(label("The speaker decides when to unmute.",12,hint76).apply{pad76(5,4)})
            }
            for((h,p) in members){
                val r=a.row76().apply{background=a.shape76(night76,line76,16);pad76(6,4);tag="du79_person_"+h}
                r.add76(initials(h),38,38,m=3)
                val detail=a.row76(true)
                val header=a.row76()
                header.add76(label(if(h==local)"You  ·  @"+h else "@"+h,15,ice76,true),0,22,1f)
                val duration=label("",12,mint76,true)
                room82.bind(h,duration);header.add76(duration,-2,22)
                detail.add76(header)
                val state=when{!p.online->"Rejoining";p.locked->"Host muted";h in mutedHere->"Muted here";!p.mic->"Mic off";else->"Mic on"}
                detail.add76(label(role(h)+"  ·  "+state,12,if(p.locked)warm76 else hint76),h=20)
                val reading=label("Measuring…",12,sky76,true).apply{maxLines=2}
                readings[h]=reading;detail.add76(reading,h=21)
                r.add76(detail,0,-2,1f,4)
                if(h!=local){
                    r.add76(label("•••",16,mint76,true),35,40)
                    r.tap76{click("person/"+h)};r.contentDescription="Manage @"+h
                }
                timeline.add76(r,m=3)
            }
            timeline.add76(label("Estimated data sent + received on this phone. Carrier totals may differ.",12,hint76).apply{maxLines=3;pad76(6,4)})
            if(selfAdmin && !locked80)timeline.add76(button("invite","Invite another person").apply{tag="du79_invite_more"},h=46,m=3)
        }else{
            if(history.isEmpty()){
                timeline.add76(label("Everyone in this call",15,ice76,true).apply{pad76(9,4)},h=32)
                timeline.add76(label("Messages stay in the meeting. New arrivals see only new messages.",14,hint76)
                    .apply{maxLines=3;pad76(9,2)},h=-2)
            }
            for(item in history.takeLast(70)){
                val bubble=a.row76(true).apply{
                    background=a.shape76(if(item.from==local)0xff103334.toInt() else night76,0,14);pad76(11,7)
                }
                val who=if(item.from==local)"You" else "@"+item.from
                bubble.add76(label(who+"  ·  "+(if(item.spoken)"Spoken" else "Typed")+item.status(),12,
                    if(item.spoken)warm76 else if(item.from==local)mint76 else sky76,true),h=20)
                bubble.add76(label(item.body,15).apply{maxLines=120;ellipsize=null;pad76(0,2)})
                if(item.translation.isNotBlank())bubble.add76(label(item.translation,14,sky76).apply{maxLines=120;ellipsize=null})
                timeline.add76(bubble,m=3)
            }
            scroll.post{if(!peopleTab && !roomTab)scroll.fullScroll(View.FOCUS_DOWN)}
        }
    }
    fun status(s:String){info.text=s;info.contentDescription=s}
    fun elapsed(time:String,healthy:Boolean,n:Int,large93:Boolean=false){
        pulse.text=(if(healthy)"●  " else "◌  ")+time+"    ·    "+n+(if(large93)" of 12" else " of 8")
        pulse.setTextColor(if(healthy)mint76 else warm76)
    }
    fun draw(mesh:GroupMesh79,host:String,focus:String,mode:String,locked:Boolean,
        micOn:Boolean,camOn:Boolean,ccState:String,saving:Boolean){
        val changed81=order81!=mesh.hands81 || turn81!=mesh.turn81
        order81=mesh.hands81;turn81=mesh.turn81
        val raised=mesh.me in order81
        hand.text=when{turn81==mesh.me->"Done";raised->"Lower";else->"Raise"}
        hand.contentDescription=when{turn81==mesh.me->"Finish turn";raised->"Lower hand";else->"Raise hand"}
        style(hand,raised || turn81==mesh.me)
        val first=changed81 || members!=mesh.people || local!=mesh.me || lead!=host || connected!=mesh.online
        local=mesh.me;members=mesh.people;lead=host;connected=mesh.online;presenter=mesh.share
        mutedHere=members.keys.filter{mesh.quiet(it)}.toSet()
        selfAdmin=lead==local || members[local]?.co==true
        work.visibility=if(plan83.isNotEmpty())View.VISIBLE else View.GONE
        for(v in listOf(chat,list,hand,cc,work)){
            v.textSize=if(plan83.isNotEmpty())12f else 13f
            v.pad76(2,1)
        }
        if(first || peopleTab || roomTab || workspace)panel()
        metrics(mesh)
        headline.textSize=if(a.resources.configuration.screenWidthDp<390)16f else 20f
        headline.text=if(mesh.voice81)"Audio only" else if(locked80)"Locked call" else "Group call"
        badge.text=role(local)+"   /   "+(if(saving)"Saver" else "Auto")
        layout.text=mode
        mic.text=when{locked->"Muted";micOn->"Mic on";else->"Mic off"}
        mic.setTextColor(if(micOn)mint76 else warm76)
        cam.text=if(mesh.voice81)"Video" else if(camOn)"Cam on" else "Cam off"
        cam.setTextColor(if(camOn)mint76 else ice76)
        cc.text=ccState;cc.setTextColor(if(ccState=="Captions")mint76 else warm76)
        invite.visibility=if(selfAdmin)View.VISIBLE else View.GONE
        screen.text=when{presenter==local->"Stop";presenter.isNotEmpty()->"Sharing";else->"Share"}
        screen.setTextColor(if(presenter==local)warm76 else mint76)
        val sig=listOf(members.keys.map{role(it)},mesh.voice81,order81,turn81,members,lead,focus,wide,connected,presenter,mutedHere,camOn,mesh.focus).joinToString("|")
        if(last==sig)return
        last=sig;grid.removeAllViews();tiles.clear()
        if(mesh.voice81)cache.clear()
        cache.keys.retainAll(members.keys.filter{h->if(h==local)camOn else (members[h]?.cam==true || presenter==h) && h in connected}.toSet())
        val ordered=members.keys.sortedBy{if(it==focus)0 else if(it==local)2 else 1}
        fun tile(h:String):View{
            val seat=members.getValue(h)
            val chosen=(h==mesh.focus && h in connected) || h==focus
            val mine=h==local
            val box=FrameLayout(a).apply{
                clipToOutline=true;background=a.shape76(0xff102437.toInt(),if(chosen)mint76 else line76,17)
                tag="du79_tile_"+h;tap76{click("tile/"+h)}
                contentDescription="Focus @"+h
            }
            box.addView(initials(h),FrameLayout.LayoutParams(a.dp76(50),a.dp76(50),Gravity.CENTER))
            val image=ImageView(a).apply{
                scaleType=if(presenter==h)ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
                setPadding(2,2,2,2);cache[h]?.let{setImageBitmap(it)}
            }
            box.addView(image,FrameLayout.LayoutParams(-1,-1));tiles[h]=image
            val title=if(mine)"You" else "@"+h
            val sub=when{!mine && h !in connected->"Joining";h==presenter->"Screen";seat.locked->"Muted";h in mutedHere->"Quiet";!seat.mic->"Mic off";else->"Live"}
            val tag=label(title+"  ·  "+sub,12,if(chosen)mint76 else ice76,true).apply{
                background=a.shape76(0xdf06111c.toInt(),0,11);pad76(8,3)
            }
            if(Glass93.on(a)){
                tag.background=Glass93.panel(a,13,if(chosen)mint76 else line76,chosen)
                if(chosen)box.foreground=a.shape76(0,mint76,17).apply{setStroke(a.dp76(2),mint76)}
            }
            val margin=a.dp76(6)
            box.addView(tag,FrameLayout.LayoutParams(-2,a.dp76(26),Gravity.BOTTOM or Gravity.START).apply{setMargins(margin,0,margin,margin)})
            if(h==turn81 || h in order81){
                val mark=label(if(h==turn81)"Turn" else "Hand "+(order81.indexOf(h)+1),11,night76,true).apply{
                    background=a.shape76(if(h==turn81)mint76 else warm76,0,10);pad76(7,2)}
                box.addView(mark,FrameLayout.LayoutParams(-2,a.dp76(23),Gravity.TOP or Gravity.END).apply{setMargins(0,margin,margin,0)})
            }
            if(seat.co || room82.moderator(h) || h==host || chosen){
                val flag=label(if(h==mesh.focus)"Speaking" else role(h),11,if(chosen)mint76 else sky76,true).apply{
                    this.tag="du82_role_"+h
                    background=a.shape76(0xdc06111c.toInt(),0,10);pad76(7,2)}
                box.addView(flag,FrameLayout.LayoutParams(-2,a.dp76(23),Gravity.TOP or Gravity.START).apply{setMargins(margin,margin,margin,0)})
            }
            return box
        }
        fun row(names:List<String>,weight:Float){
            if(names.isEmpty())return
            val line=a.row76()
            for(h in names)line.add76(tile(h),0,-1,1f,2)
            grid.add76(line,-1,0,weight)
        }
        when{
            ordered.size>4->{
                val focused=focus in ordered
                if(focused)row(ordered.take(1),.51f)
                val tiles=ordered.drop(if(focused)1 else 0).chunked(if(wide)4 else 3)
                tiles.forEach{row(it,(if(focused).49f else 1f)/tiles.size)}
            }
            focus in ordered && ordered.size>1->{row(ordered.take(1),.70f);row(ordered.drop(1),.30f)}
            ordered.size==3->{row(ordered.take(1),.53f);row(ordered.drop(1),.47f)}
            ordered.size==2 && wide->{row(ordered.take(1),1f);row(ordered.drop(1),1f)}
            else->ordered.chunked(2).forEach{row(it,1f)}
        }
    }
}
