package com.sentongoharuna.pulse

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.camera.core.Camera
import androidx.camera.view.PreviewView

internal class ModeConsole(
    private val a:Activity,private val p:DevelopUgandaCameraPage, private val still:()->Boolean,private val camera:()->Camera?,
    private val busy:()->Boolean,private val release:()->Unit,private val rebind:()->Unit
){
    private val page get()=ModeManager.identity(a,p)
    private val m get()=ModeManager.current(a,still())
    private fun lens()=camera()?.cameraInfo?.let{DevelopUgandaLensIntelligence.cameraIdOf(it)}
    private var wheel:ShootingDial?=null
    private var monitor:ModeMonitor?=null
    fun attach(deck:LinearLayout,root:FrameLayout,preview:PreviewView,readout:View){
        val dial=ShootingDial(a,readout,{m},{ModeManager.modes(a,page,lens(),m)},
            {next->ModeManager.switch(a,page,next,lens(),busy,release)},
            {ModePanel.show(a,page,m,camera(),busy,{monitor?.refresh()},rebind,preview)},busy)
        LiveIsland.install(a,page,root,deck,preview,camera,busy){m}
        wheel=dial
        deck.addView(dial,LinearLayout.LayoutParams(-1,-2))
        if(m.pro){
            val scope=ModeMonitor(a,preview){a.exposureEngine()?.tools}
            scope.tag="m4_monitor";monitor=scope
            root.addView(scope,FrameLayout.LayoutParams(-1,-1))
        }
    }
    fun transport(deck:LinearLayout,row:View,height:Int){
        val dial=wheel
        if(dial==null){deck.addView(row,LinearLayout.LayoutParams(-1,height));return}
        val frame=FrameLayout(a).apply{tag="capture60"}
        frame.addView(row,FrameLayout.LayoutParams(-1,height,android.view.Gravity.CENTER))
        deck.addView(frame,LinearLayout.LayoutParams(-1,maxOf(a.px15(102),height)))
        dial.mount60(frame)
    }
    fun ready(){
        if(wheel==null)return
        ModeManager.accepted(a,page,m)
        wheel?.refresh()
        monitor?.refresh()
        if(CameraDeviceProbe.latest==null && a.checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)
            PhotoControls.probe(a){
                if(it!=null){
                    wheel?.refresh()
                    if(m.pro && a.exposureEngine()?.tools==null && !busy() && camera()!=null)rebind()
                }
            }
    }
}
