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
            check(panel.findViewById<View>(R.id.tile_btn1).performClick())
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
