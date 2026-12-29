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
            val next=Vpn107.reading
            if(reading?.title!=next.title || reading?.active!=next.active)draw()
            else {reading=next;tick()}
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
            Vpn107.START->connect()
        }
    }
    override fun onResume(){super.onResume();main.post(refresh)}
    override fun onPause(){main.removeCallbacks(refresh);super.onPause()}
    override fun onDestroy(){io.shutdown();super.onDestroy()}
    private var stats:TextView?=null
    private fun tick(){
        val r=Vpn107.reading
        if(r.start<=0)return
        val age=if(r.handshake>0)Readings104.age(r.handshake,System.currentTimeMillis()) else "pending"
        stats?.text="↓ "+Link104.volume(r.rx)+"     ↑ "+Link104.volume(r.tx)+"     "+Servers111.clock(SystemClock.elapsedRealtime()-r.start)+"\nLast handshake · "+age
    }
    private fun inspect(external:Boolean){
        val server=Servers111.selected(this)
        val session=Vpn107.reading.start
        io.execute{
            val result=runCatching{Servers111.inspect(this,external)}.getOrDefault("Check unavailable. Verify the connection.")
            runOnUiThread{if(!isDestroyed && !isFinishing && session==Vpn107.reading.start && server==Servers111.selected(this)){
                note=result;draw()
            }}
        }
    }
    private fun customise(n:Int){
        val holder=row76(true).apply{pad76(18)}
        val title=EditText(this).apply{hint="Name";setText(Servers111.label(context,n));isSingleLine=true}
        val country=EditText(this).apply{hint="Country or region";setText(Servers111.country(context,n));isSingleLine=true}
        holder.add76(title);holder.add76(country)
        val colors=Spinner(this).apply{
            adapter=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,Tiles106.themes.drop(1))
            setSelection(Servers111.tint(context,n)-1)
        }
        holder.add76(colors)
        AlertDialog.Builder(this).setTitle("Server details").setView(holder)
            .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                Servers111.describe(this,n,title.text.toString(),country.text.toString(),colors.selectedItemPosition+1);draw()
            }.show()
    }
    private fun draw(){
        panel.removeAllViews()
        val state=Vpn107.reading
        reading=state
        val ready=Profile107.exists(this)
        val managed=Servers111.managed(this)
        val tint=when{state.verified->mint76;state.active || state.title=="Failed"->warm76;else->sky76}
        val head=row76()
        head.add76(ImageView(this).apply{setImageBitmap(Orbit107.emblem(Mark107.SHIELD,tint))},40,40)
        head.add76(type76("   DU VPN   /   WireGuard",19,ice76,true),0,44,1f)
        panel.add76(head)
        panel.add76(Switch(this).apply{
            text=when{

                state.verified->"VPN on"
                state.active->"VPN · "+state.title
                else->"VPN off"
            }
            textOn="ON";textOff="OFF";showText=true
            setTextColor(ice76)
            textSize=17f
            isChecked=state.active
            isEnabled=!busy && state.title!="Stopping"
            setOnClickListener{
                // Android may still need approval. Show the actual service state until it changes.
                val active=Vpn107.reading.active
                isChecked=active
                when{
                    active->disconnect()

                    else->connect()
                }
            }
        },-1,52)
        fun info(s:String){panel.add76(type76(s,14,hint76).apply{maxLines=8;pad76(4,8)})}
        fun action(label:String,f:()->Unit){panel.add76(btn76(label,f),-1,50,0f,3)}
        panel.add76(type76(state.title,23,tint,true),-1,54)
        val slot=Servers111.selected(this)
        val power=ImageView(this).apply{
            setImageBitmap(Dials111.power(tint,state.verified))
            contentDescription=if(state.active)"Disconnect" else "Connect"
            setOnClickListener{if(state.active)disconnect() else connect()}
        }
        if(!busy){
            panel.add76(power,-1,112)
            panel.add76(type76(Servers111.current(this),17,Tiles106.colours[Servers111.tint(this)],true).apply{gravity=android.view.Gravity.CENTER},-1,34)
            if(state.active){
                stats=type76("",15,ice76,true).apply{gravity=android.view.Gravity.CENTER;maxLines=2}
                panel.add76(stats!!,-1,62);tick()
            }
        }
        if(state.detail.isNotBlank())info(state.detail.substringBefore("  ·  ↓"))
        if(ready)panel.add76(ImageView(this).apply{
            val network=Link104.read(context)
            setImageBitmap(TileArt106.route(network,network.route=="VPN",tint))
            contentDescription="Android route for DU · "+network.route
        },-1,46)
        if(note.isNotEmpty())info(note)
        if(state.active){
            action("Inspect Android VPN DNS"){inspect(false)}
            action("Check public IP…"){
                AlertDialog.Builder(this).setTitle("Contact ipify?")
                    .setMessage("Send one HTTPS request through Android’s current VPN network. ipify sees the public address. Only elapsed time is saved, never the IP address.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Check"){_,_->inspect(true)}.show()
            }
            if(state.title!="Stopping")action("Disconnect"){disconnect()}
            info("Connected means a peer recently completed a WireGuard handshake. An idle tunnel may need new traffic to refresh it. Your provider’s routes determine which traffic uses the VPN.")
        }else if(!busy){
            action("Connect"){connect()}
            if(!managed)action("Select DU gateway"){Servers111.useGateway(this);draw()}
            if(managed)info("Authorized DU accounts only. Your phone generates a private key for each session. All internet traffic uses DU. IPv6 internet is unavailable. Switching can replace another VPN.")
            info("Choose your DU server’s WireGuard .conf file or a trusted provider profile. Connecting sends traffic covered by the profile to that provider and can replace another active VPN. Android will ask for approval.")
            if(ready){
                val best=Servers111.best(this)
                info("Suggested uses recent successful handshakes. DU compares opt-in HTTPS times when available for every candidate. Otherwise it compares start times including idle time and polling. No background probes.")
                for(n in Servers111.slots(this)){
                    action((if(n==slot && !managed)"✓  " else "")+Servers111.name(this,n)+(if(n==best)"  ·  Suggested" else "")){
                        if(!Vpn107.reading.active){Servers111.select(this,n);note="";draw()}
                    }
                    info(Servers111.history(this,n))
                }
                if(!managed)action("Name, country and colour"){customise(slot)}
                if(!managed)action("Reconnect · "+if(Servers111.auto(this))"On" else "Off"){
                    if(Servers111.auto(this)){Servers111.toggle(this);draw()}
                    else AlertDialog.Builder(this).setTitle("Retry interrupted connections?")
                        .setMessage("While connected, retry up to three times after a lost route or initial handshake timeout. During a restart traffic can leave outside the tunnel unless Android blocks it. A manual stop or revoked permission ends retries.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Enable"){_,_->Servers111.toggle(this);draw()}.show()
                }
            }
            if(Servers111.slots(this).size<16)action(if(ready)"Add WireGuard .conf" else "Import WireGuard .conf"){
                chooseProfile()
            }
            info("DU saves an encrypted copy on this phone. Keep the original file private. Once set up, tap the VPN widget to connect or disconnect.")
            if(ready && !managed)action("Forget profile"){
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
    private fun chooseProfile(){
        val i=Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        runCatching{startActivityForResult(i,107)}.onFailure{note="No document picker is available.";draw()}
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
        note=""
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
                    .setMessage("$route. Save only profiles from a provider you trust. Saved as a separate profile.")
                    .setNegativeButton("Cancel",null)
                    .setPositiveButton("Save"){_,_->
                        runCatching{check(!Vpn107.reading.active);val n=(0..15).first{!Servers111.file(this,it).exists()}
                            Profile107.save(this,raw,n);Servers111.select(this,n)}
                            .onSuccess{note=route+" · Saved on this phone";customise(Servers111.selected(this));Vpn107.set(this,VpnReading107());Vpn107.redraw(this)}
                            .onFailure{note="Could not save. Disconnect first and check device storage."}
                        draw()
                    }.setOnDismissListener{raw.fill(0)}.show()
            }
        }
    }
}
