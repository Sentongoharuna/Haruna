package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.os.Build
import android.content.Context
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import com.wireguard.crypto.KeyPair
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/** Only run on an empty disposable emulator, paired to the ephemeral CI loopback peer. */
internal fun vpnProof107(t:Instrumentation,c:Context){
    check(Build.HARDWARE in listOf("ranchu","goldfish") || Build.MODEL.contains("sdk",true))
    check(!Profile107.exists(c))
    val server=File(c.filesDir,"test-server.pub").readText().trim()
    val client=KeyPair()
    check(Servers111.managed(c))
    val response=org.json.JSONObject().put("ipv4","9.9.9.9").put("slot",2).put("server",server)
    val generated=DuGateway.config(client,response)
    check(generated.getInterface().keyPair.publicKey==client.publicKey)
    check(generated.peers.single().endpoint.get().toString()=="9.9.9.9:51820")
    check(runCatching{DuGateway.config(client,response.put("slot",1))}.isFailure)
    check(runCatching{DuGateway.config(client,response.put("slot",2).put("ipv4","169.254.169.254"))}.isFailure)
    val raw="""[Interface]
PrivateKey = ${client.privateKey.toBase64()}
Address = 192.0.2.2/32

[Peer]
PublicKey = $server
AllowedIPs = 192.0.2.1/32
Endpoint = 10.0.2.2:51909
PersistentKeepalive = 5
""".toByteArray()
    check(runCatching{Profile107.parse("unusable".toByteArray())}.isFailure)
    Profile107.save(c,raw)
    Profile107.save(c,raw,1)
    Servers111.select(c,1)
    check(!Servers111.managed(c))
    Servers111.useGateway(c)
    check(Servers111.managed(c) && Servers111.slots(c).size==2)
    check(!Servers111.auto(c))
    Servers111.toggle(c)
    check(Servers111.auto(c))
    Servers111.cycle(c)
    check(Servers111.selected(c)==0 && !Servers111.managed(c) && !Servers111.auto(c))
    Servers111.useGateway(c)
    check(Servers111.auto(c))
    Servers111.toggle(c)
    Servers111.select(c,1)
    Servers111.describe(c,1,"Test two","Demo",2)
    check(Servers111.slots(c).size==2 && Servers111.name(c)=="Demo · Test two")
    check(Profile107.load(c).getInterface().keyPair.publicKey==client.publicKey)
    Profile107.delete(c)
    check(Servers111.selected(c)==0 && Servers111.slots(c)==listOf(0))
    raw.fill(0)
    check(Profile107.load(c).getInterface().keyPair.publicKey==client.publicKey)
    File(c.filesDir,"test-client.pub").writeText(client.publicKey.toBase64())
    val host=t.startActivitySync(android.content.Intent(c,TileStudio106::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    Thread.sleep(800)
    fun pressSwitch(){
        t.runOnMainSync{
            val panel=Tiles106.render(host,-608,0,TilePrefs106(),TileSize106(366,214)).apply(host,FrameLayout(host))
            val toggle=panel.findViewById<android.widget.TextView>(R.id.vpn114)
            val label=if(Vpn107.reading.active)"ON" else "OFF"
            check(panel.findViewById<View>(if(Vpn107.reading.active)R.id.vpnOn126 else R.id.vpnPaint126).visibility==View.VISIBLE)
            check(toggle.visibility==View.VISIBLE && toggle.text.toString()==label)
            check(panel.findViewById<View>(R.id.tile_btn1).hasOnClickListeners())
            val d=host.resources.displayMetrics.density
            val w=(366*d).toInt()
            val h=(214*d).toInt()
            panel.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY))
            panel.layout(0,0,w,h)
            val power=panel.findViewById<android.widget.ImageView>(R.id.vpn_power114)
            check(power.hasOnClickListeners() && power.width>0 && power.height>0 && power.drawable!=null)
            val b=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888)
            panel.draw(android.graphics.Canvas(b))
            File(c.filesDir,"DU-VPN-$label.png").outputStream().use{
                check(b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
            }
            b.recycle()
            check(toggle.performClick())
        }
    }
    try{
        pressSwitch()
        val ui=t.uiAutomation
        for(i in 1..45){
            Thread.sleep(800)
            if(Vpn107.reading.verified)break
            val window=ui.rootInActiveWindow?:continue
            if(window.packageName?.toString()=="com.android.vpndialogs"){
                val ok=window.findAccessibilityNodeInfosByViewId("android:id/button1").firstOrNull()
                    ?:window.findAccessibilityNodeInfosByText("OK").firstOrNull()
                ok?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
        }
        check(Vpn107.reading.verified){"Widget VPN start failed: "+Vpn107.reading.title+" "+Vpn107.reading.detail}
        DatagramSocket().use{socket->
            socket.soTimeout=6500
            val msg="DU Android emulator".toByteArray()
            socket.send(DatagramPacket(msg,msg.size,InetAddress.getByName("192.0.2.1"),51910))
            val answer=DatagramPacket(ByteArray(64),64)
            socket.receive(answer)
            check(answer.address.hostAddress=="192.0.2.1" && String(answer.data,0,answer.length)=="DU peer acknowledged")
        }
        pressSwitch()
        for(i in 1..20){if(!Vpn107.reading.active)break;Thread.sleep(500)}
        check(!Vpn107.reading.active && Vpn107.reading.title=="Off")
    }finally{
        t.runOnMainSync{host.finish()}
        Profile107.delete(c)
        check(!Profile107.exists(c))
    }
}
