package com.sentongoharuna.pulse

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.*

class WidgetStudio104Activity:Activity(){
    private val manager by lazy{AppWidgetManager.getInstance(this)}
    private val providers by lazy{Deck104.providers+World103.panels}
    private val names by lazy{Deck104.titles.take(9)+"Internet monitor"+World103.labels}
    private val box by lazy{row76(true)}
    private val scroll by lazy{ScrollView(this)}
    private val sample by lazy{FrameLayout(this)}
    private var copyId=-1
    private var kind=3
    private var page=0
    private var skin=Skin104()
    private val editable get()=kind<=9
    private fun hint(s:String){Toast.makeText(this,s,Toast.LENGTH_SHORT).show()}
    private fun pick(k:Int,id:Int=-1){
        copyId=id;kind=k;page=0
        skin=Deck104.style(this,if(id>0)id else -1-k)
        draw()
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        scroll.setBackgroundColor(night76);box.pad76(16,40);scroll.addView(box);setContentView(scroll)
        val id=state?.getInt("id")?:intent.getIntExtra("widget",-1)
        val k=Deck104.kind(this,id)
        Picker112.schedule(this)
        if(k>=0)pick(k,id) else pick(state?.getInt("kind")?.takeIf{it in names.indices}?:3)
        if(state!=null){
            skin=Skin104.read(state.getString("skin"));page=state.getInt("page");draw()
        }
    }
    override fun onSaveInstanceState(out:Bundle){
        super.onSaveInstanceState(out)
        out.putString("skin",skin.save());out.putInt("id",copyId);out.putInt("page",page);out.putInt("kind",kind)
    }
    private fun preview(){
        sample.removeAllViews()
        val id=-1100-kind
        runCatching{
            val remote=when{
                kind>9->World103.render(this,id,kind-10,World103.feeds(this,id,kind-10).map{WorldFeeds103.read(this,it)})
                kind==8 && page==0->DialWidget103.render(this,id,"",skin=skin)
                else->Deck104.render(this,id,kind,skin,page,sample=true)
            }
            sample.addView(Studio112.finish(this,copyId,remote).apply(this,sample),FrameLayout.LayoutParams(-1,-1))
            sample.addView(View(this).apply{isClickable=true;contentDescription="Example only"},FrameLayout.LayoutParams(-1,-1))
        }.onFailure{sample.addView(type76("Preview unavailable on this device"))}
    }
    private fun pin(component:ComponentName){
        if(Build.VERSION.SDK_INT>=26 && runCatching{manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(component,Picker112.pin(this,component),null)}.getOrDefault(false))return
        hint("Long-press your home screen, then open Widgets and select DU.")
    }
    /** Long press opens the same renderer as a pinned copy. Keep preview controls inert. */
    private fun inspect(info:android.appwidget.AppWidgetProviderInfo){
        val provider=providers.indexOfFirst{it.name==info.provider.className}
        val ids=manager.getAppWidgetIds(info.provider)
        val tile=Tiles106.providers.indexOfFirst{it.name==info.provider.className}
        if(tile>=0){
            startActivity(Intent(this,TileStudio106::class.java).putExtra("kind",tile))
            return
        }
        fun show(id:Int){
            val dialog=android.app.Dialog(this)
            val column=row76(true).apply{setBackgroundColor(night76);pad76(12,8)}
            val heading=info.loadLabel(packageManager)
            column.add76(type76(heading,18,ice76,true),-1,46)
            val frame=FrameLayout(this)
            val page=if(id>0)Deck104.prefs(this).getInt("page$id",0) else 0
            val keypad=provider==8 && Math.floorMod(page,5)==0
            val instance=if(id>0)id else -1400-provider
            val rendered=if(provider<0 || Load104.busy())false else runCatching{
                val remote=if(provider<10){
                    val style=Deck104.style(this,if(id>0)id else -1-provider)
                    if(keypad)DialWidget103.render(this,instance,"",skin=style)
                    else Deck104.render(this,instance,provider,style,page,if(id>0)Deck104.prefs(this).getInt("offset$id",0) else 0,sample=true)
                }else{
                    val panel=provider-10
                    World103.render(this,instance,panel,World103.feeds(this,instance,panel).map{WorldFeeds103.read(this,it)})
                }
                frame.addView(remote.apply(this,frame),FrameLayout.LayoutParams(-1,-1))
                true
            }.getOrDefault(false)
            if(!rendered)frame.addView(ImageView(this).apply{setImageResource(info.previewImage);scaleType=ImageView.ScaleType.FIT_CENTER})
            frame.descendantFocusability=android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
            frame.importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            frame.addView(View(this).apply{isClickable=true},FrameLayout.LayoutParams(-1,-1))
            column.add76(frame,-1,if(keypad)416 else 252)
            val note=if(!rendered)"Default layout · sample readings"
                else (if(id>0)"Installed copy $id" else "Current defaults")+" · private rows and keypad digits hidden"
            column.add76(type76(note,13,hint76).apply{maxLines=3},-1,54)
            val buttons=row76()
            buttons.add76(btn76("Back"){dialog.dismiss()},0,48,1f,2)
            buttons.add76(btn76("Pin new"){dialog.dismiss();pin(info.provider)},0,48,1f,2)
            column.add76(buttons)
            dialog.setContentView(ScrollView(this).apply{addView(column)})
            dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            dialog.show()
            dialog.window?.setLayout(minOf(resources.displayMetrics.widthPixels,dp76(420)),WindowManager.LayoutParams.WRAP_CONTENT)
        }
        if(provider>=0 && ids.isNotEmpty()){
            pick76("Preview layout",listOf("New widget")+ids.map{"Installed copy $it"}){i->show(ids.getOrNull(i-1)?:-1)}
        }else show(-1)
    }
    /** Uses the same provider metadata the Android launcher reads. Load only visible cards. */
    private fun gallery(){
        val all=manager.installedProviders.filter{it.provider.packageName==packageName}.sortedBy{it.loadLabel(packageManager)}
        if(all.isEmpty()){hint("Android is still loading widgets");return}
        val widgets=all.toMutableList()
        val labels=all.associateWith{it.loadLabel(packageManager)}
        val copies=all.associateWith{manager.getAppWidgetIds(it.provider).size}
        val dialog=android.app.Dialog(this)
        val column=row76(true).apply{setBackgroundColor(night76);pad76(12,8)}
        val list=ListView(this).apply{divider=null;setBackgroundColor(night76)}
        val top=row76()
        top.add76(type76("Widget previews  ·  "+widgets.size,17,ice76,true),0,48,1f)
        top.add76(btn76("Close"){dialog.dismiss()},84,44)
        column.add76(top)
        val search=EditText(this).apply{
            hint="Find a widget";setHintTextColor(hint76);setTextColor(ice76)
            setSingleLine();textSize=15f;pad76(8,4)
        }
        val filter=row76()
        var installed=false
        lateinit var toggle:TextView
        val count=type76("",13,hint76)
        fun update(){
            val q=search.text.toString().trim()
            widgets.clear()
            widgets.addAll(all.filter{(!installed || copies.getValue(it)>0) && labels.getValue(it).contains(q,true)})
            count.text=if(widgets.isEmpty())"No matches. Try another name or All." else "${widgets.size}   ·   Tap to pin   ·   Hold to inspect"
            (list.adapter as? BaseAdapter)?.notifyDataSetChanged()
            list.setSelection(0)
        }
        toggle=btn76("Installed"){installed=!installed;toggle.text=if(installed)"Show all" else "Installed";update()}
        filter.add76(search,0,48,1f);filter.add76(toggle,105,48)
        column.add76(filter);column.add76(count,-1,34)
        search.addTextChangedListener(object:android.text.TextWatcher{
            override fun onTextChanged(v:CharSequence?,a:Int,b:Int,c:Int){update()}
            override fun beforeTextChanged(v:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(v:android.text.Editable?){}
        })
        list.adapter=object:BaseAdapter(){
            override fun getCount()=widgets.size
            override fun getItem(i:Int)=widgets[i]
            override fun getItemId(i:Int)=i.toLong()
            override fun getView(i:Int,old:View?,parent:android.view.ViewGroup):View{
                val host=this@WidgetStudio104Activity
                val cell=old as? LinearLayout ?:host.row76(true).apply{
                    add76(host.type76("",15,ice76,true),-1,40)
                    add76(object:FrameLayout(host){
                        override fun dispatchTouchEvent(event:android.view.MotionEvent)=false
                    }.apply{
                        descendantFocusability=android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    },-1,240)
                    pad76(6,8)
                }
                val info=getItem(i)
                (cell.getChildAt(0) as TextView).text=labels.getValue(info)+(if(copies.getValue(info)>0)"    ×"+copies.getValue(info) else "")+"    ›"
                val frame=cell.getChildAt(1) as FrameLayout
                val owner=info.provider
                frame.removeAllViews()
                frame.tag=owner
                frame.addView(host.type76("Preparing preview…",14,hint76))
                frame.post{
                    if(frame.tag!=owner)return@post
                    Deck104.executor.execute{
                        val design=Studio112.default(applicationContext,owner.className)?.copy(photo="")
                        val demo=if(Load104.busy())null else runCatching{Picker112.sample(applicationContext,owner,design)}.getOrNull()
                        host.runOnUiThread{
                            if(host.isDestroyed || frame.tag!=owner || !dialog.isShowing)return@runOnUiThread
                            frame.removeAllViews()
                            runCatching{
                                checkNotNull(demo)
                                val content=demo.view.apply(host,frame)
                                val zoom=(frame.width.toFloat()/host.dp76(366)).coerceIn(.3f,1.25f)
                                frame.layoutParams=frame.layoutParams.apply{height=(host.dp76(demo.height)*zoom).toInt()}
                                frame.addView(content,FrameLayout.LayoutParams(host.dp76(366),host.dp76(demo.height),android.view.Gravity.CENTER))
                                content.scaleX=zoom;content.scaleY=zoom
                            }.onFailure{
                                frame.addView(ImageView(host).apply{scaleType=ImageView.ScaleType.FIT_CENTER;setImageResource(info.previewImage)})
                            }
                        }
                    }
                }
                return cell
            }
        }
        update()
        list.setOnItemLongClickListener{_,_,position,_->inspect(widgets[position]);true}
        list.setOnItemClickListener{_,_,position,_->dialog.dismiss();pin(widgets[position].provider)}
        column.add76(list,-1,0,1f)
        dialog.setContentView(column)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        dialog.show()
        dialog.window?.setLayout(minOf(resources.displayMetrics.widthPixels,dp76(480)),(resources.displayMetrics.heightPixels*.87).toInt())
    }
    private fun applySkin(){
        if(copyId>0 && Deck104.kind(this,copyId)!=kind){hint("This copy was removed");pick(kind);return}
        val id=if(copyId>0)copyId else -1-kind
        val app=applicationContext
        Deck104.prefs(this).edit().putString("skin$id",skin.save()).remove("page$id").remove("offset$id").apply()
        if(id>0){
            Deck104.executor.execute{Deck104.update(app,id)}
            if(skin.city!=0 || skin.news)Deck104.request(app)
            hint("Applied to this widget")
        }else hint("Default saved for new copies")
    }
    private fun copies(){
        val list=Deck104.installed(this)+World103.installed(this).map{it.first to it.second+10}
        val tiles=Tiles106.installed(this)
        if(list.isEmpty() && tiles.isEmpty()){hint("Pin a widget first");return}
        pick76("Installed copies",list.map{(id,k)->names[k]+"  ·  "+id}+tiles.map{(id,k)->Tiles106.titles[k]+"  ·  "+id}){n->
            if(n>=list.size){
                startActivity(Intent(this,TileStudio106::class.java).putExtra("id",tiles[n-list.size].first))
                return@pick76
            }
            val (id,k)=list[n]
            if(k>9)startActivity(Intent(this,WorldMonitor103Activity::class.java).putExtra("widget",id)) else pick(k,id)
        }
    }
    private fun draw(){
        val y=scroll.scrollY
        box.removeAllViews()
        fun line(s:String){box.add76(type76(s,14,hint76).apply{maxLines=6;pad76(4,7)})}
        fun buttons(vararg items:Pair<String,()->Unit>){
            val strip=row76()
            items.forEach{(name,click)->strip.add76(btn76(name,click),0,54,1f,3)}
            box.add76(strip)
        }
        fun change(next:Skin104){skin=next;draw()}
        fun choice(name:String,values:List<String>,act:(Int)->Unit){pick76(name,values,act)}
        fun adjust(label:String,start:Int,end:Int,current:Int,update:(Int)->Skin104){
            val t=type76("$label   ·   $current",14,ice76,true)
            box.add76(t,-1,30)
            box.add76(SeekBar(this).apply{
                max=end-start;progress=current-start
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onStopTrackingTouch(v:SeekBar){preview()}
                    override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){
                        if(user){skin=update(start+n);t.text="$label   ·   ${start+n}"}
                    }
                })
            },-1,42)
        }
        box.add76(type76("Widget Studio",26,ice76,true),-1,48)
        buttons("Widget control centre   ·   Diagnostics" to {startActivity(Intent(this,WidgetControl1071Activity::class.java))})
        buttons("Widget access   ·   All 41" to {startActivity(Intent(this,WidgetAccess107Activity::class.java))})
        buttons("Design a widget" to {
            val copies=manager.installedProviders.filter{it.provider.packageName==packageName}.flatMap{info->
                manager.getAppWidgetIds(info.provider).map{info.loadLabel(packageManager).toString()+"   ·   #"+it to it}
            }.sortedBy{it.first}
            if(copies.isEmpty()){hint("Pin a widget first");gallery()}
            else choice("Choose a copy",copies.map{it.first}){i->startActivity(Studio112.intent(this,copies[i].second))}
        })
        buttons("Choose widget" to {choice("DU and World Monitor",names){pick(it)}},"Installed" to {copies()})
        buttons("VPN   ·   Countdown   ·   Calendar" to {startActivity(Intent(this,TileStudio106::class.java))})
        buttons("Widget gallery" to {gallery()},"Rings & signals" to {rings104{preview()}})
        buttons("Layout by installed copy" to {layout108()})
        line("Tap the status label to refresh. Tap the light for live traffic.")
        line(names[kind]+if(copyId>0)"   /   Copy $copyId" else "   /   New widget")
        box.add76(sample,-1,if(kind==8 && page==0)390 else 252)
        preview()
        buttons("Pin new" to {pin(ComponentName(this,providers[kind]))},
            "Next page" to {page=(page+1)%when(kind){8->4;9->3;7->skin.stack.length;else->2};draw()},
            "All widgets" to {
                val list=manager.installedProviders.filter{it.provider.packageName==packageName}.sortedBy{it.loadLabel(packageManager)}
                choice("Pin a DU widget",list.map{it.loadLabel(packageManager)}){pin(list[it].provider)}
            })
        if(copyId<0 && kind in listOf(0,1,4,7,8))line("Pin first, then tap Edit on your copy to enable personal details.")
        if(editable){
            line(if(copyId>0)"Changes affect only this copy. Previews hide private information." else "Save defaults before pinning. Edit an installed copy from its header.")
            buttons((if(copyId>0)"Apply" else "Save defaults") to {applySkin()},"Reset" to {change(Skin104())},"Cancel" to {finish()})
            buttons((if(skin.signals)"Signal light and ring on" else "Signal light and ring off") to {change(skin.copy(signals=!skin.signals))},
                "Live traffic" to {startActivity(Intent(this,Network104Activity::class.java))})
            line("Tap the signal strip for live device traffic. Link estimates come from Android. The time shows the last network check.")
            if(skin.signals)buttons((if(skin.blink)"Pulsing light" else "Steady light") to {change(skin.copy(blink=!skin.blink))})
            buttons(Deck104.tones[skin.tone] to {choice("Accent",Deck104.tones){change(skin.copy(tone=it))}},
                (if(skin.gradient)"Gradient" else "Flat") to {change(skin.copy(gradient=!skin.gradient))})
            buttons((if(skin.icons)"Icons on" else "Icons off") to {change(skin.copy(icons=!skin.icons))},
                (if(skin.moreInfo)"Extra details" else "Compact rows") to {change(skin.copy(moreInfo=!skin.moreInfo))})
            if(kind in listOf(3,7)){
                val cams=DevelopUgandaModeProfiles.all().map{it.shortName}+listOf("Workflow","Cinematic","Main photo")
                buttons("First shortcut   ·   "+cams[skin.firstCamera] to {choice("Put first",cams){change(skin.copy(firstCamera=it))}})
            }
            if(kind in listOf(1,7))buttons((if(skin.unread)"Unread only" else "All direct chats") to {change(skin.copy(unread=!skin.unread))})
            if(kind==7){
                line("Stack order   ·   "+skin.stack.map{Deck104.titles[it-'0']}.joinToString(" → "))
                buttons("Move to front" to {choice("First page",names.take(7)){val key=it.toString();page=0;change(skin.copy(stack=key+skin.stack.replace(key,""))) }},
                    "Show / hide" to {choice("Toggle page",names.take(7)){val key=it.toString()
                        val next=if(key in skin.stack)skin.stack.replace(key,"") else skin.stack+key
                        if(next.isNotEmpty()){page=0;change(skin.copy(stack=next))}
                    }})
            }
            if(copyId>0 && kind in listOf(0,1,4,7,8)){
                line("The launcher can retain names, photos or previews after locking. Enable only on a trusted home screen. Private chats stay excluded.")
                buttons((if(skin.names)"Details visible" else "Details hidden") to {change(skin.copy(names=!skin.names,snippets=false))})
                if(skin.names && kind in listOf(1,7))buttons((if(skin.snippets)"Text preview on" else "Text preview off") to {change(skin.copy(snippets=!skin.snippets))})
                if(kind in listOf(0,7,8))buttons("Favourite action · "+listOf("Audio","Video","Chat")[skin.action] to {
                    choice("DU contact action",listOf("Audio","Video","Chat")){change(skin.copy(action=it))}})
            }
            if(kind in listOf(2,7))buttons(Deck104.zones[skin.zone] to {choice("Second time zone",Deck104.zones){change(skin.copy(zone=it))}},
                (if(skin.analog)"Analogue" else "Digital") to {change(skin.copy(analog=!skin.analog))})
            if(kind in listOf(2,7))buttons("Other zone   ·   "+Deck104.zones[skin.secondZone] to {choice("Alternate zone",Deck104.zones){change(skin.copy(secondZone=it))}})
            if(kind in listOf(2,6,7)){
                line("Open-Meteo uses the selected city centre. No location permission. Refreshes pause during recording.")
                buttons("Weather · "+Deck104.cities[skin.city] to {choice("City",Deck104.cities){change(skin.copy(city=it))}})
                buttons((if(skin.fahrenheit)"Temperature   ·   °F" else "Temperature   ·   °C") to {change(skin.copy(fahrenheit=!skin.fahrenheit))})
                if(kind!=2)buttons((if(skin.news)"Headlines on" else "Headlines off") to {change(skin.copy(news=!skin.news))},
                    Instruments104.sources[skin.source] to {choice("Today news provider",Instruments104.sources){change(skin.copy(news=true,source=it))}})
            }
            if(kind==8 && page==0)line("Keypad uses accent and type size. Change pages to preview the panel style.")
            adjust("Opacity %",10,100,skin.alpha){skin.copy(alpha=it)}
            adjust("Type size",12,19,skin.size){skin.copy(size=it)}
            adjust("Corner radius",0,60,skin.shape){skin.copy(shape=it)}
            adjust("Edge glow",0,100,skin.glow){skin.copy(glow=it)}
        }else line(if(kind==8)"Tap Next page to personalise the directory. The numeric keypad retains its own controls." else "Tap the installed World Monitor title to configure sources and location.")
        scroll.post{scroll.scrollTo(0,y)}
    }
}
