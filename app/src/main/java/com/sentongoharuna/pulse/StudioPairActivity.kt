package com.sentongoharuna.pulse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File

class StudioPairActivity:AppCompatActivity(){
    private val p by lazy{Cam19.entries[intent.getIntExtra("p",0).coerceIn(0,4)]}
    private val live=mutableListOf<Recording>()
    private val captures=mutableListOf<VideoCapture<Recorder>>()
    private val main by lazy{ContextCompat.getMainExecutor(this)}
    private lateinit var label:TextView
    private lateinit var button:Button
    private lateinit var panel:FrameLayout
    private var provider:ProcessCameraProvider?=null
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,100,20,80);setBackgroundColor(0xff07111e.toInt())}
        label=TextView(this).apply{setTextColor(-1);text="Checking concurrent camera combinations…"}
        panel=FrameLayout(this)
        button=Button(this).apply{text="Record both";isEnabled=false;setOnClickListener{if(live.isEmpty())record() else stopPair()}}
        root.addView(label);root.addView(panel,LinearLayout.LayoutParams(-1,0,1f));root.addView(button);setContentView(root)
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO),19) else open()
    }
    override fun onRequestPermissionsResult(code:Int,perms:Array<out String>,grant:IntArray){
        super.onRequestPermissionsResult(code,perms,grant)
        if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)open() else label.text="Camera permission required"
    }
    private fun open(){
        val future=ProcessCameraProvider.getInstance(this)
        future.addListener({
            if(isDestroyed || isFinishing)return@addListener
            runCatching{
                val cp=future.get()
                val pair=cp.availableConcurrentCameraInfos.firstOrNull{group->group.any{it.lensFacing==CameraSelector.LENS_FACING_FRONT} && group.any{it.lensFacing==CameraSelector.LENS_FACING_BACK}}
                requireNotNull(pair){"No front and rear pair on this device"}
                provider=cp;cp.unbindAll()
                val layout=Studio19.get(this,p,"pair","Stacked")
                val configs=listOf(CameraSelector.LENS_FACING_BACK,CameraSelector.LENS_FACING_FRONT).mapIndexed{index,facing->
                    val cam=pair.first{it.lensFacing==facing}
                    val view=PreviewView(this).apply{implementationMode=PreviewView.ImplementationMode.COMPATIBLE}
                    panel.addView(view)
                    panel.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->
                        val w=panel.width;val h=panel.height
                        val lp=when(layout){
                            "Inset"->if(index==0)FrameLayout.LayoutParams(w,h) else FrameLayout.LayoutParams(w/3,h/3,Gravity.TOP or Gravity.END)
                            "Side by side"->FrameLayout.LayoutParams(w/2,h,if(index==0)Gravity.START else Gravity.END)
                            else->FrameLayout.LayoutParams(w,h/2,if(index==0)Gravity.TOP else Gravity.BOTTOM)
                        }
                        if(view.width!=lp.width || view.height!=lp.height)view.layoutParams=lp
                    }
                    val preview=Preview.Builder().build().apply{setSurfaceProvider(view.surfaceProvider)}
                    val video=VideoCapture.withOutput(Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD,FallbackStrategy.lowerQualityOrHigherThan(Quality.HD))).build())
                    captures.add(video)
                    ConcurrentCamera.SingleCameraConfig(cam.cameraSelector,UseCaseGroup.Builder().addUseCase(preview).addUseCase(video).build(),this)
                }
                cp.bindToLifecycle(configs)
                label.text="Rear + front • two independent clips";button.isEnabled=true
            }.onFailure{label.text="Dual capture unavailable • "+it.message}
        },main)
    }
    private fun record(){
        runCatching{
            for((i,cam) in captures.withIndex()){
                val file=File.createTempFile("pair",".mp4",cacheDir)
                val draft=cam.output.prepareRecording(this,FileOutputOptions.Builder(file).build())
                if(i==0 && checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)draft.withAudioEnabled()
                val side=if(i==0)"Rear" else "Front"
                live.add(draft.start(main){event->
                    if(event is VideoRecordEvent.Finalize){
                        if(event.hasError()){stopPair();label.append("\n"+side+" error "+event.error);file.delete()}
                        else Studio19.io.execute{
                            val result=runCatching{ClarityExport.publish(this,file,"DU_"+side).also{file.delete()}}
                            runOnUiThread{label.append("\n"+side+if(result.isSuccess)" saved" else " save failed")}
                        }
                    }
                })
            }
            label.text="REC • front and rear";button.text="Stop both"
        }.onFailure{stopPair();label.text=it.message}
    }
    private fun stopPair(){live.forEach{it.stop()};live.clear();button.text="Record both"}
    override fun onPause(){stopPair();super.onPause()}
    override fun onDestroy(){provider?.unbindAll();super.onDestroy()}
}
