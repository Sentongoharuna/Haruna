package com.sentongoharuna.pulse

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.widget.*

class WorldMonitor103Activity:Activity(){
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        val id=intent.getIntExtra("widget",-1)
        val k=World103.kind(this,id)
        if(k<0){finish();return}
        val p=WorldFeeds103.prefs(this)
        val ink=0xffeaf6fc.toInt()
        val mint=0xff77e5ce.toInt()
        val dp=resources.displayMetrics.density
        val box=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL
            setPadding((24*dp).toInt(),(50*dp).toInt(),(24*dp).toInt(),(52*dp).toInt())
        }
        val scroll=ScrollView(this).apply{
            setBackgroundColor(0xff0b1925.toInt());addView(box)
        }
        setContentView(scroll)
        fun line(s:String,small:Boolean=false){
            box.addView(TextView(this).apply{
                text=s;textSize=if(small)14f else 19f;setTextColor(if(small)ink else mint)
                setPadding(0,(17*dp).toInt(),0,(6*dp).toInt())
            })
        }
        fun edit(value:String,prompt:String)=EditText(this).apply{
            setText(value);hint=prompt;setTextColor(Color.WHITE);setHintTextColor(0xff99aebe.toInt())
            setSingleLine();box.addView(this)
        }
        fun choice(values:List<String>,initial:Int):RadioGroup{
            val group=RadioGroup(this)
            values.forEachIndexed{j,value->
                val button=RadioButton(this).apply{
                    text=value;setTextColor(ink);minHeight=(48*dp).toInt()
                    this.id=android.view.View.generateViewId()
                }
                group.addView(button)
                if(j==initial)group.check(button.id)
            }
            box.addView(group)
            return group
        }
        fun selected(group:RadioGroup)=group.indexOfChild(group.findViewById<RadioButton>(group.checkedRadioButtonId)).coerceAtLeast(0)
        line("DU  /  "+World103.labels[k])
        line("Tap a headline to visit its publisher. Arrows browse saved items. Times show when DU retrieved them. These feeds can be delayed and do not replace emergency alerts.",true)
        val name=edit(p.getString("label$id","").orEmpty(),"Widget title")
        val region=if(k in listOf(0,1,2,4,5,7,8,9,11,12)){
            line("News area")
            choice(WorldFeeds103.regions,p.getInt("region$id",0))
        }else null
        val level=if(k in listOf(0,2,3,5,7,11)){
            line("Show")
            choice(listOf("All reports","Flagged headlines and hazards")+
                if(k in listOf(0,5,7))listOf("Earthquakes of magnitude 5 or higher")else emptyList(),
                p.getInt("level$id",if(k==0)1 else 0))
        }else null
        val server=if(k==10){
            line("Monitor Stories server")
            line("Use your public HTTPS Monitor API base without a token. This address is shared by all Monitor Stories widgets. Clear it to disconnect.",true)
            edit(p.getString("stories","").orEmpty(),"https://…")
        }else null
        val signals=CheckBox(this).apply{
            text="Show internet light and status ring"
            isChecked=p.getBoolean("signals$id",true)
            setTextColor(ice76)
        }
        box.addView(signals)
        val blink=CheckBox(this).apply{
            text="Pulse the light when motion is allowed"
            isChecked=p.getBoolean("blink$id",true)
            setTextColor(ice76)
        }
        box.addView(blink)
        val filtering=k!=1 && k!=9
        if(filtering)line("Topic watch · on this widget only")
        if(filtering)line("Use commas for alternatives, for example Kampala, Entebbe, airport. Terms are checked against saved headlines on this device. A filter can hide alerts.",true)
        val include=if(filtering)edit(p.getString("include$id","").orEmpty(),"Show any of these words")else null
        val exclude=if(filtering)edit(p.getString("exclude$id","").orEmpty(),"Hide any of these words")else null
        val latest=CheckBox(this).apply{
            text="Newest reported first where time is available"
            setTextColor(ink);isChecked=p.getBoolean("latest$id",false)
            if(filtering)box.addView(this)
        }
        val scope=CheckBox(this).apply{
            text="Radar display · aircraft and vessels"
            setTextColor(ink);isChecked=p.getBoolean("scope$id",true)
            if(k==4)box.addView(this)
        }
        if(k==4)line("Tap Watch 10m for up to ten position checks, about one minute apart. Android may delay updates. Gold marks the selected fix. The sector shows reported course. A circle means unknown course. Turn radar off for the world map.",true)
        line("Refresh")
        val auto=CheckBox(this).apply{
            text="Update hourly when connected";isChecked=p.getBoolean("auto$id",true);setTextColor(ink)
            minHeight=(52*dp).toInt();box.addView(this)
        }
        line("Android may delay updates. Reports are cached by source across DU widgets. Refresh works manually even with hourly updates off.",true)
        fun button(label:String,click:()->Unit){
            box.addView(Button(this).apply{text=label;isAllCaps=false;setOnClickListener{click()}})
        }
        button("Rings & signals  ·  All widgets"){rings104{}}
        button("Save and refresh"){
            val e=p.edit()
            if(k==4)e.putBoolean("scope$id",scope.isChecked)
            if(server!=null){
                val value=server.text.toString().trim()
                val url=WorldFeeds103.storyBase(value)
                if(value.isNotEmpty()&&url.isBlank()){server.error="Enter a public HTTPS base with no credentials or query";return@button}
                if(url!=p.getString("stories","")){
                    e.putString("stories",url)
                    for(key in listOf("feed","failed","tried"))e.remove(key+"."+WorldFeeds103.WITNESS)
                }
            }
            e.putString("include$id",include?.text?.toString()?.take(160).orEmpty())
                .putString("exclude$id",exclude?.text?.toString()?.take(160).orEmpty()).putBoolean("latest$id",latest.isChecked)
            e.putBoolean("blink$id",blink.isChecked).putBoolean("signals$id",signals.isChecked).putBoolean("auto$id",auto.isChecked).putString("label$id",name.text.toString().trim().take(24))
                .putInt("region$id",region?.let{selected(it)}?:0).putInt("level$id",level?.let{selected(it)}?:0)
                .putInt("page$id",0).apply()
            World103.schedule(this)
            World103.refresh(this,id,k,false)
            if(server!=null)World103.installed(this).filter{it.second==10 && it.first!=id}.forEach{World103.draw(this,it.first,10)}
            finish()
        }
        if(filtering)button("Clear topic filters"){include?.setText("");exclude?.setText("");latest.isChecked=false}
        button("Cancel"){finish()}
        line("Current sources")
        for(source in World103.feeds(this,id,k)){
            val b=WorldFeeds103.read(this,source)
            val last=if(b.at>0)java.text.DateFormat.getDateTimeInstance().format(java.util.Date(b.at))else "No saved reports"
            line("$source · ${b.records.size} items\n"+last+if(b.failed)" · Last request failed" else "",true)
        }
    }
}
