package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.net.VpnService
import android.os.*
import android.provider.Settings
import android.view.WindowManager
import android.widget.*
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class Vpn107Activity:Activity(){
    private lateinit var panel:LinearLayout
    private val io=Executors.newSingleThreadExecutor()
    private val main=Handler(Looper.getMainLooper())
    private var reading:VpnReading107?=null
    private var note=""
    private var busy=false
    private val refresh=object:Runnable{
        override fun run(){
            if(reading!=Vpn107.reading)draw()
            main.postDelayed(this,1000)
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        panel=row76(true).apply{pad76(18,16)}
        setContentView(ScrollView(this).apply{setBackgroundColor(night76);addView(panel)})
        draw()
        if(state==null)dispatch(intent)
    }
    override fun onNewIntent(i:Intent){
        super.onNewIntent(i)
        setIntent(i)
        dispatch(i)
    }
    private fun dispatch(i:Intent){
        when(i.action){
            Vpn107.STOP->disconnect()
            Vpn107.START->if(Profile107.exists(this))connect()
        }
    }
    override fun onResume(){super.onResume();main.post(refresh)}
    override fun onPause(){main.removeCallbacks(refresh);super.onPause()}
    override fun onDestroy(){io.shutdown();super.onDestroy()}
    private fun draw(){
        panel.removeAllViews()
        val state=Vpn107.reading
        reading=state
        val ready=Profile107.exists(this)
        val tint=when{state.verified->mint76;state.active || state.title=="Failed"->warm76;else->sky76}
        val head=row76()
        head.add76(ImageView(this).apply{setImageBitmap(Orbit107.emblem(Mark107.SHIELD,tint))},40,40)
        head.add76(type76("   DU VPN   /   WireGuard",19,ice76,true),0,44,1f)
        panel.add76(head)
        fun info(s:String){panel.add76(type76(s,14,hint76).apply{maxLines=8;pad76(4,8)})}
        fun action(label:String,f:()->Unit){panel.add76(btn76(label,f),-1,50,0f,3)}
        panel.add76(type76(if(!ready)"Set up your VPN" else state.title,23,tint,true),-1,54)
        if(state.detail.isNotBlank() && ready)info(state.detail)
        if(note.isNotEmpty())info(note)
        if(state.active){
            if(state.title!="Stopping")action("Disconnect"){disconnect()}
            info("Connected means a peer recently completed a WireGuard handshake. An idle tunnel may need new traffic to refresh it. Your provider’s routes determine which traffic uses the VPN.")
        }else if(!busy){
            if(ready)action("Connect"){connect()}
            info("Choose a trusted provider’s WireGuard .conf file. Connecting sends traffic covered by the profile to that provider and can replace another active VPN. Android will ask for approval.")
            action(if(ready)"Replace profile" else "Import WireGuard .conf"){
                val i=Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                runCatching{startActivityForResult(i,107)}.onFailure{note="No document picker is available.";draw()}
            }
            info("DU saves an encrypted copy on this phone. Keep the original file private. Once set up, tap the VPN widget to connect or disconnect.")
            if(ready)action("Forget profile"){
                AlertDialog.Builder(this).setTitle("Remove the saved VPN profile?").setMessage("This removes only DU’s local copy.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->
                        if(!Vpn107.reading.active){
                            runCatching{Profile107.delete(this)}.onSuccess{note="";Vpn107.set(this,VpnReading107());Vpn107.redraw(this)}
                                .onFailure{note="Could not remove the saved profile."}
                            draw()
                        }
                    }.show()
            }
        }
        action("Android VPN settings"){
            runCatching{startActivity(Intent(Settings.ACTION_VPN_SETTINGS))}.onFailure{startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))}
        }
        action("Done"){finish()}
    }
    private fun connect(){
        if(Vpn107.reading.active){finish();return}
        try{
            val permission=VpnService.prepare(this)
            if(permission!=null)startActivityForResult(permission,108) else startTunnel()
        }catch(_:Exception){note="Android did not allow a VPN. Check your device’s VPN settings.";draw()}
    }
    private fun startTunnel(){
        runCatching{ContextCompat.startForegroundService(this,Intent(this,Tunnel107Service::class.java).setAction(Vpn107.START))}
            .onSuccess{finish()}.onFailure{note="Unable to start DU VPN. Check Android settings.";draw()}
    }
    private fun disconnect(){
        if(Vpn107.reading.active)startService(Intent(this,Tunnel107Service::class.java).setAction(Vpn107.STOP))
        finish()
    }
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(request==108){
            if(result==RESULT_OK)startTunnel() else{note="VPN access was declined. Tap Connect to try again.";draw()}
            return
        }
        val uri=data?.data?:return
        if(request!=107 || result!=RESULT_OK || uri.scheme!="content")return
        busy=true;note="Checking your profile locally…";draw()
        io.execute{
            val raw=runCatching{contentResolver.openInputStream(uri)?.use{Profile107.read(it)}}.getOrNull()
            val route=raw?.let{runCatching{Profile107.scope(Profile107.parse(it))}.getOrNull()}
            runOnUiThread{
                busy=false
                if(isDestroyed || isFinishing){raw?.fill(0);return@runOnUiThread}
                if(raw==null || route==null){
                    raw?.fill(0)
                    note="Select a standard WireGuard client .conf with an address, endpoint, keys and allowed IPs. Maximum 128 KB."
                    draw();return@runOnUiThread
                }
                note="";draw()
                AlertDialog.Builder(this).setTitle("Use this WireGuard profile?")
                    .setMessage("$route. Save only profiles from a provider you trust. This replaces any saved profile.")
                    .setNegativeButton("Cancel",null)
                    .setPositiveButton("Save"){_,_->
                        runCatching{check(!Vpn107.reading.active);Profile107.save(this,raw)}
                            .onSuccess{note=route+" · Saved on this phone";Vpn107.set(this,VpnReading107());Vpn107.redraw(this)}
                            .onFailure{note="Could not save. Disconnect first and check device storage."}
                        draw()
                    }.setOnDismissListener{raw.fill(0)}.show()
            }
        }
    }
}
