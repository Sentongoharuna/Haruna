package com.sentongoharuna.pulse

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

/** Only active capture settings. Library records, saved presets, routing and UI preferences stay separate. */
internal object PicturePolicy994 {
    private val sensor=setOf("K","wb","tint","ev","iso","ns","focus","flat")
    private val resolution=setOf("size","fps","hdr","fallback","policy")
    fun active(key:String):Boolean {
        val last=key.substringAfterLast('.')
        return when(key.substringBefore('.')){
            "resolution"->key.count{it=='.'}>=3&&!key.contains(".tag.")&&last in resolution
            "mode4"->key.count{it=='.'}>=4&&last in sensor
            "photo"->last in setOf("mode","high","focus","clean")
            "master3"->true
            "steady6"->last=="gain"
            else->false
        }
    }
    fun plan(value:String):String?{
        val settings=value.split(",").toMutableList()
        if(settings.size !in 12..13)return null
        // Preserve audio input, clean copy, monitoring and control layout.
        for(i in listOf(2,3,4,5))settings[i]="0"
        settings[1]="1"
        if(settings.size==13)settings[12]="0"
        return settings.joinToString(",")
    }
    fun shouldReset(current:Long,stored:Long,enabled:Boolean)=current>0&&current!=stored&&enabled
    fun rank(edge:Int,avc:Boolean)=edge*2+if(avc)1 else 0
}

internal object BestPicture994 {
    private const val store="du.picture994"
    private fun state(c:Context)=c.duSharedPreferences(store,0)
    fun detail(c:Context)=state(c).getBoolean("detail",true)
    private fun backup(c:Context,id:String)=c.duSharedPreferences("$store.previous.$id",0)
    private fun copy(e:SharedPreferences.Editor,k:String,x:Any?){
        when(x){
            is Int->e.putInt(k,x)
            is Long->e.putLong(k,x)
            is Float->e.putFloat(k,x)
            is Boolean->e.putBoolean(k,x)
            is String->e.putString(k,x)
            null->e.remove(k)
        }
    }
    private fun files(c:Context,visit:(String,SharedPreferences,(String)->Boolean)->Unit){
        visit("workflow",WorkflowSetup.prefs(c),PicturePolicy994::active)
        visit("cine",c.duSharedPreferences("du.cinema94",0)){it=="mode"}
        for(p in DevelopUgandaModeProfiles.all().distinctBy{it.experienceId}){
            val id=p.experienceId.lowercase(Locale.US)
            visit("camera.$id",c.duSharedPreferences("develop_uganda_report_camera_$id",0)){
                it in setOf("look_index","quality_index","auto_director")
            }
        }
        for(page in DevelopUgandaCameraPage.entries){
            visit("detail.$page",Detail28.prefs(c,page)){it=="manual41"||it.startsWith("fold44.")}
        }
    }
    @Synchronized fun startup(c:Context){
        val stamp=c.packageManager.getPackageInfo(c.packageName,0).lastUpdateTime
        val p=state(c)
        val old=p.getLong("install",0L)
        if(stamp==old)return
        if(PicturePolicy994.shouldReset(stamp,old,p.getBoolean("auto",true))){
            val saved=mutableSetOf<String>()
            files(c){id,source,filter->
                val before=source.all.filterKeys(filter)
                if(before.isNotEmpty()){
                    val archive=backup(c,id).edit().clear()
                    before.forEach{(key,value)->copy(archive,key,value)}
                    archive.apply()
                    saved.add(id)
                    val e=source.edit()
                    before.forEach{(key,value)->
                        if(key.startsWith("master3.")&&value is String)copy(e,key,PicturePolicy994.plan(value))
                        else e.remove(key)
                    }
                    e.apply()
                }
            }
            p.edit().putStringSet("saved",saved).putBoolean("detail",true).apply()
        }
        p.edit().putLong("install",stamp).apply()
    }
    fun hasBackup(c:Context)=state(c).getStringSet("saved",emptySet()).orEmpty().isNotEmpty()
    fun restore(c:Context){
        val p=state(c)
        val saved=p.getStringSet("saved",emptySet()).orEmpty()
        files(c){id,source,filter->
            if(id in saved){
                val edit=source.edit()
                backup(c,id).all.forEach{(k,x)->if(filter(k))copy(edit,k,x)}
                edit.apply()
            }
        }
        p.edit().remove("saved").putBoolean("detail",false).apply()
    }
    fun auto(c:Context)=state(c).getBoolean("auto",true)
    fun auto(c:Context,on:Boolean){state(c).edit().putBoolean("auto",on).apply()}
}
