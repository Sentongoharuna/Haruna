package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.inspector.WindowInspector
import android.widget.Button
import androidx.camera.view.PreviewView
import java.io.File

internal fun proof116(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    val dir=File(app.filesDir,"proof116").apply{mkdirs()}
    fun save(name:String,image:Bitmap){
        File(dir,"$name.png").outputStream().use{check(image.compress(Bitmap.CompressFormat.PNG,100,it))}
        image.recycle()
    }
    fun shot(name:String){
        SystemClock.sleep(800)
        save(name,requireNotNull(test.uiAutomation.takeScreenshot()))
    }
    val fixture=File(app.cacheDir,"guest116.mp4")
    test.context.assets.open("participant-check.mp4").use{data->fixture.outputStream().use{data.copyTo(it)}}
    val reader=MediaMetadataRetriever()
    reader.setDataSource(fixture.absolutePath)
    val guest=requireNotNull(reader.getFrameAtTime(0))
    reader.release()
    check(runCatching{InterviewMaster116.audit(app,Uri.fromFile(fixture),999999L,true)}.isFailure)
    val prefs=app.duSharedPreferences("interview27",0)
    val render=InterviewDirector116(prefs)
    val wide=app.resources.configuration.screenWidthDp>=650
    val width=if(wide)1768 else 1080
    val height=if(wide)2208 else 1920
    val background=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
    Canvas(background).apply{
        drawColor(0xff111820.toInt())
        val size=width*1.12f
        val top=(height-size)*.48f
        drawBitmap(guest,null,RectF((width-size)/2,top,(width+size)/2,top+size),Paint(Paint.FILTER_BITMAP_FLAG))
    }
    guest.recycle()
    val scaled=Bitmap.createScaledBitmap(background,width*820/height,820,true)
    val model=Motion27(app)
    val f=try{model.read(scaled,1200,Plan27())}finally{model.close()}
    check(f.active>=0){"Guest detection failed: "+f.status}
    for(i in 0..5){
        prefs.edit().putBoolean("director116",true).putInt("d116style",i).putInt("d116ink",listOf(6,0,5,1,2,4)[i])
            .putInt("d116lineInk",listOf(6,5,6,1,2,5)[i]).putInt("d116shot",i%3).apply()
        val bitmap=background.copy(Bitmap.Config.ARGB_8888,true)
        render.clear()
        render.accept(f,scaled,"",null,floatArrayOf(1f,1f,1f),false,2000)
        render.draw(Canvas(bitmap),2000,false,0,"Q1 / 3    What inspired your first flight?",2.5f)
        save(Presets116.displays[i],bitmap)
    }
    scaled.recycle();background.recycle()
    prefs.edit().clear().putStringSet("off",setOf("Burn into video","Auto playback","Include brand panel")).commit()
    isolated{
        val cam=start(DevelopUgandaInterviewCameraActivity::class.java){
            putExtra(ModeManager.PAGE,DevelopUgandaCameraPage.INTERVIEW.name)
            putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        } as DevelopUgandaCameraActivity
        try{
            waitFor("Consent"){
                WindowInspector.getGlobalWindowViews().any{w->
                    val b=w.findViewById<Button>(android.R.id.button1)
                    b?.text.toString().equals("I have permission",true) && b.performClick()
                }
            }
            waitFor("Interview camera"){cam.readings27?.enabled==true && cam.studioPreview().previewStreamState.value==PreviewView.StreamState.STREAMING}
            val live=ui{requireNotNull(cam.readings27)}
            ui{live.show()}
            click("i27_directorDesk116");click("i27_director116")
            click("i27_d116profile2");check(live.director.which==3)
            click("i27_d116shot0");click("i27_d116style2")
            click("i27_protect116")
            check(live.director.on && live.director.style==2 && live.director.which==0 && live.director.flag("protect",false))
            shot("Settings")
            click("i27_close")
            val shutter="gi4_professional_record_tally"
            waitFor("Ready"){find(shutter)?.isEnabled==true && cam.hasWindowFocus()}
            SystemClock.sleep(2200)
            click(shutter)
            waitFor("Recording"){live.rolling && live.recordedMs50>1900}
            shot("Recording")
            click(shutter)
            val state=InterviewMaster116.state(app)
            waitFor("Saved master"){!cam.studioRecording() && state.contains("source")}
            val uri=Uri.parse(state.getString("source",null))
            val result=InterviewMaster116.audit(app,uri,0,true)
            waitFor("Safety copy"){state.getString("check","").orEmpty().contains("safety copy saved")}
            val copy=File(app.filesDir,"interview-safety/"+state.getString("latest",null)+".mp4")
            check(copy.exists() && copy.length()>0)
            check(InterviewMaster116.audit(app,Uri.fromFile(copy),0,true)==result)
            File(dir,"audit.txt").writeText(result+" · verified duplicate "+copy.length()+" bytes")
            ui{live.show()}
            shot("Saved")
            click("i27_directorDesk116");click("i27_reset116")
            check(!live.director.on)
            click("i27_close")
        }finally{finish(cam)}
    }
}
