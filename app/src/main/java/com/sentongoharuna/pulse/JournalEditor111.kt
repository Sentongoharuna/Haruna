package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.media.*
import android.os.*
import android.view.WindowManager
import android.widget.*
import java.io.File

class JournalEditor111:Activity(){
    private val widget by lazy{intent.getIntExtra("id",-1)}
    private val kind by lazy{Personal111.kind(this,widget)}
    private val prefs by lazy{Journal111.prefs(this)}
    private val fields by lazy{prefs.edit()}
    private val holder by lazy{row76(true).apply{pad76(17)}}
    private var recorder:MediaRecorder?=null
    private var player:MediaPlayer?=null
    private val temp by lazy{File(cacheDir,"voice-$widget.tmp")}
    private fun toast(s:String)=Toast.makeText(this,s,0).show()
    private fun button(label:String,f:()->Unit)=holder.add76(btn76(label,f),-1,50,0f,3)
    private fun note(s:String)=holder.add76(type76(s,14,hint76).apply{maxLines=6;pad76(4,10)})
    private fun input(s:String,text:String,multi:Boolean=false)=EditText(this).apply{
        hint=s;setHintTextColor(hint76);setTextColor(ice76);setText(text);isSingleLine=!multi;isSaveEnabled=false
        filters=arrayOf(android.text.InputFilter.LengthFilter(if(multi)1800 else 42))
        if(multi)minLines=4
        holder.add76(this)
    }
    private fun save(){
        fields.apply()
        Journal111.schedule(this,widget)
        refresh()
    }
    private fun refresh(){
        val app=applicationContext;val id=widget
        Deck104.executor.execute{
            Personal111.update(app,id);Personal111.refreshToday(app);Sky111.request(app,id,false)
        }
    }
    private fun choose(key:String,label:String,items:List<String>,fallback:Int):TextView{
        var n=prefs.getInt(key+widget,fallback)-if(key=="goal")1 else 0
        val button=btn76(label+" · "+items[n]){}
        button.setOnClickListener{
            pick76(label,items){i->n=i;fields.putInt(key+widget,if(key=="goal")i+1 else i);button.text=label+" · "+items[i]}
        }
        holder.add76(button,-1,52,0f,3)
        return button
    }
    private fun toggle(key:String,label:String){
        val box=CheckBox(this).apply{
            text=label;setTextColor(ice76);isChecked=prefs.getBoolean(key+widget,false)
            setOnCheckedChangeListener{_,on->fields.putBoolean(key+widget,on)}
        }
        holder.add76(box,-1,55)
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if(kind<0 || !Journal111.safe(this)){finish();return}
        setContentView(ScrollView(this).apply{setBackgroundColor(night76);addView(holder)})
        holder.add76(type76("DU   /   "+Personal111.labels[kind],21,ice76,true),-1,48)
        button("Widget Studio"){startActivity(Studio112.intent(this,widget))}
        if(kind==0 || kind==4)choose("city","City",Sky111.cities,0)
        if(kind==1 || kind==4){
            button("Allow calendar access"){requestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR),8)}
            note("Appointments stay on the device. Times and totals can appear with names hidden.")
        }
        val title=if(kind==2 || kind==3)input(if(kind==3)"Note title" else "Routine name",prefs.getString("name$widget","").orEmpty()) else null
        val list=if(kind==3)input("One checklist item per line",prefs.getString("list$widget","").orEmpty(),true) else null
        if(kind==2){
            choose("goal","Daily target",(1..99).map{it.toString()},1)
            val minute=prefs.getInt("alarm$widget",-1)
            val reminder=type76(if(minute<0)"Reminders off" else "Reminder %02d:%02d".format(java.util.Locale.US,minute/60,minute%60),15,hint76)
            holder.add76(reminder,-1,38)
            button("Daily reminder"){
                if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)
                    requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),9)
                TimePickerDialog(this,{_,h,m->fields.putInt("alarm$widget",h*60+m);reminder.text="Reminder %02d:%02d".format(java.util.Locale.US,h,m)},8,0,true).show()
            }
            button("Turn reminder off"){fields.remove("alarm$widget");reminder.text="Reminders off"}
            note("Tap + Log for each step. Streaks use your current target. Android can delay reminders.")
        }
        if(kind==3){
            toggle("pin","Prioritise in Today")
            note("Up to 30 items. Editing the list resets completion marks. Voice notes stay on this phone. Removing this widget deletes its note.")
            button("Record voice note"){record()}
            button("Play saved recording"){
                val file=Personal111.audio(this,widget)
                if(!file.exists())toast("No recording yet") else runCatching{
                    stop();val m=MediaPlayer();player=m;m.setDataSource(file.path);m.prepare();m.start()
                }.onFailure{stop();toast("Playback unavailable")}
            }
            button("Stop playback"){stop()}
            button("Delete voice note"){
                AlertDialog.Builder(this).setMessage("Delete the saved voice note?").setNegativeButton("Cancel",null)
                    .setPositiveButton("Delete"){_,_->stop();Personal111.audio(this,widget).delete()}.show()
            }
        }
        if(kind!=0)toggle("show",if(kind==4)"Show personal text and communication totals" else "Show personal text on the home screen")
        choose("surface","Surface",Personal111.surfaces,0)
        choose("tone","Accent",listOf("Sky","Violet","Mint","Amber","Aqua","Rose"),kind)
        button("Choose background photograph"){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*"),111)}
        note("A picture selection updates this copy immediately. Other choices take effect when you save.")
        button("Save"){
            if(recorder!=null || kind!=Personal111.kind(this,widget))return@button
            title?.let{fields.putString("name$widget",it.text.toString().trim().ifBlank{Personal111.labels[kind]})}
            list?.let{
                val text=it.text.toString().lines().filter{v->v.isNotBlank()}.take(30).joinToString("\n")
                if(prefs.getString("list$widget","")!=text)fields.putInt("done$widget",0).putInt("page$widget",0)
                fields.putString("list$widget",text)
            }
            save();finish()
        }
        button("Close"){finish()}
        if(intent.action=="voice" && kind==3 && b==null)record()
    }
    private fun stop(){
        player?.release();player=null
        runCatching{recorder?.release()};recorder=null
        temp.delete()
    }
    override fun onStop(){stop();super.onStop()}
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,permissions,results)
        if(results.firstOrNull()!=0)toast("Permission unavailable")
        else if(code==11)record() else refresh()
    }
    private fun record(){
        if(kind!=3 || !Journal111.safe(this) || IslandInCallService.active()!=null || IslandAppCallState.current84()?.active()==true){
            toast("Finish the current call or recording first");return
        }
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),11);return
        }
        stop()
        runCatching{
            @Suppress("DEPRECATION") val m=if(Build.VERSION.SDK_INT>=31)MediaRecorder(this) else MediaRecorder()
            recorder=m
            m.setAudioSource(MediaRecorder.AudioSource.MIC);m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);m.setOutputFile(temp.path);m.setMaxDuration(300000)
            m.prepare();m.start()
            val dialog=AlertDialog.Builder(this).setTitle("● Recording · up to 5 min").setMessage("Saving replaces the previous voice note.")
                .setNegativeButton("Discard"){_,_->stop()}.setOnCancelListener{stop()}.setPositiveButton("Stop and save"){_,_->
                    val ok=runCatching{
                        check(recorder===m && Journal111.safe(this));m.stop();m.release();recorder=null
                        check(temp.renameTo(Personal111.audio(this,widget)))
                    }.isSuccess
                    stop();toast(if(ok)"Voice note saved" else "Could not save recording")
                }.show()
            m.setOnInfoListener{_,event,_->if(event==MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED)dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()}
        }.onFailure{stop();toast("Microphone unavailable")}
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        val uri=data?.data?:return
        if(code!=111 || result!=RESULT_OK || uri.scheme!="content")return
        Picture111.pick(this,widget,uri){ok->
            if(ok){fields.putInt("surface$widget",7);prefs.edit().putInt("surface$widget",7).apply();refresh()}
            toast(if(ok)"Picture applied" else "Unable to read picture")
        }
    }
}
internal object Picture111{
    fun pick(a:Activity,id:Int,uri:android.net.Uri,done:(Boolean)->Unit){
        val c=a.applicationContext
        Deck104.executor.execute{
            val ok=runCatching{
                check(!Load104.busy())
                val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                c.contentResolver.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,opt)}
                require(opt.outWidth in 1..50000 && opt.outHeight in 1..50000)
                opt.inJustDecodeBounds=false
                while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize.coerceAtLeast(1)>840)opt.inSampleSize=2*opt.inSampleSize.coerceAtLeast(1)
                val bmp=c.contentResolver.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,opt)}!!
                try{Personal111.photo(c,id).outputStream().use{check(bmp.compress(Bitmap.CompressFormat.JPEG,88,it))}}finally{bmp.recycle()}
            }.isSuccess
            a.runOnUiThread{if(!a.isDestroyed)done(ok)}
        }
    }
}
