package com.sentongoharuna.pulse

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.Button

/** Keep every route accessible while changing the hierarchy and shortcuts at each level. */
internal class PictureHome23(private val host:Activity,private val camera:()->Cam19):LinearLayout(host){
    private var shown=-1
    private fun dp(v:Int)=host.px15(v)
    init{tag="home_picture23";orientation=VERTICAL;render()}
    override fun onWindowFocusChanged(hasWindowFocus:Boolean){
        super.onWindowFocusChanged(hasWindowFocus)
        if(hasWindowFocus && shown!=CameraLayout21.level(host))render()
    }
    private fun strip()=LinearLayout(host).also{addView(it,-1,-2)}
    private fun item(row:LinearLayout,title:String,key:String,share:Float=1f,primary:Boolean=false,fn:()->Unit){
        val b=WorkflowSetup.button(host,title,"home23_"+key,fn)
        b.apply{
            textSize=if(primary)15f else 13f
            minHeight=dp(if(primary)54 else 48);minimumWidth=0;minWidth=0
            gravity=Gravity.CENTER
            setPadding(dp(3),dp(3),dp(3),dp(3))
            background=CameraLayout21.face(host,primary,when(shown){0->24;1->15;else->10})
        }
        row.addView(b,LayoutParams(0,-2,share).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    }
    private fun render(){
        removeAllViews();shown=CameraLayout21.level(host)
        fun launch(m:ShootMode,controls:Boolean=false){
            host.startActivity(ModeManager.intent(host,camera(),m).putExtra("picture23",controls))
        }
        fun layout(r:LinearLayout)=item(r,CameraLayout21.names[shown]+" ▾","layout"){
            CameraLayout21.dialog(host){render()}
        }
        fun knobs(r:LinearLayout)=item(r,"3D picture","dials",1.24f,true){launch(ShootMode.VIDEO,true)}
        val first=strip()
        item(first,"Picture Studio","picture31"){
            host.startActivity(ModeManager.intent(host,camera(),ShootMode.VIDEO).putExtra("picture31",true))
        }
        item(first,"Camera style","appearance59"){Pro59.edit(host,camera())}
        when(shown){
            0->{
                val r=strip()
                item(r,"Photo","photo",1f,true){launch(ShootMode.PHOTO)}
                item(r,"Video","video",1f,true){launch(ShootMode.VIDEO)}
                val second=strip();layout(second);knobs(second)
            }
            1->{
                val r=strip();layout(r);knobs(r)
                val next=strip()
                item(next,"Light","light"){EngineIndex.open(host,camera(),85)}
                item(next,"Looks","looks"){EngineIndex.open(host,camera(),83)}
                item(next,"Detail","detail"){EngineIndex.open(host,camera(),88)}
            }
            else->{
                val r=strip();layout(r);knobs(r)
                item(r,"Checks","meter"){EngineIndex.open(host,camera(),85)}
                val next=strip()
                item(next,"Pro Photo","photo"){launch(ShootMode.PRO_PHOTO)}
                item(next,"Pro Video","video"){launch(ShootMode.PRO_VIDEO)}
                item(next,"Timing","timing"){EngineIndex.open(host,camera(),97)}
            }
        }
    }
}
