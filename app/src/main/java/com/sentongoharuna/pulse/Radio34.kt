package com.sentongoharuna.pulse

import android.Manifest
import android.app.AlertDialog
import android.bluetooth.*
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/** No discovery, pairing, characteristic access or microphone. Only a chosen
 * Android-enumerated audio input with an already bonded BLE address is queried. */
@Suppress("MissingPermission")
internal object Radio34 {
    fun show(a:ComponentActivity){
        fun note(s:String)=AlertDialog.Builder(a).setTitle("Bluetooth input").setMessage(s)
            .setPositiveButton("Close",null).show()
        if(Build.VERSION.SDK_INT>=31&&a.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){
            AlertDialog.Builder(a).setTitle("Nearby devices").setMessage("Allow Android to list connected Bluetooth microphones. Then tap Bluetooth input again. DU saves no addresses.")
                .setNegativeButton("Cancel",null).setPositiveButton("Request access"){_,_->
                    a.requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),9734)
                }.show()
            return
        }
        if(Build.VERSION.SDK_INT<28){note("Input addresses require Android 9 or later.");return}
        val adapter=a.getSystemService(BluetoothManager::class.java)?.adapter
        val inputs=a.getSystemService(AudioManager::class.java)?.getDevices(AudioManager.GET_DEVICES_INPUTS)
            ?.filter{it.type==AudioDeviceInfo.TYPE_BLUETOOTH_SCO||it.type==AudioDeviceInfo.TYPE_BLE_HEADSET}.orEmpty()
        if(adapter==null||inputs.isEmpty()){
            note("No Bluetooth input listed. Connect a microphone with a call audio profile. Playback-only speakers are excluded.");return
        }
        val labels=inputs.map{(if(it.type==AudioDeviceInfo.TYPE_BLE_HEADSET)"LE audio" else "Hands-free")+"  ·  "+it.productName}
        AlertDialog.Builder(a).setTitle("Read BLE signal for 10 seconds").setItems(labels.toTypedArray()){_,i->
            if(Guidance95.busy(a))return@setItems
            val device=runCatching{
                val address=inputs[i].address
                check(address!="02:00:00:00:00:00"&&address!="00:00:00:00:00:00")
                adapter.getRemoteDevice(address).takeIf{it.bondState==BluetoothDevice.BOND_BONDED&&
                    it.type in listOf(BluetoothDevice.DEVICE_TYPE_LE,BluetoothDevice.DEVICE_TYPE_DUAL)}
            }.getOrNull()
            if(device==null)note("This route has no accessible bonded BLE address. Run the mic test for input timing and stability.")
            else measure(a,device)
        }.setNegativeButton("Cancel",null).show()
    }
    private fun measure(a:ComponentActivity,device:BluetoothDevice){
        val main=Handler(Looper.getMainLooper())
        val dialog=AlertDialog.Builder(a).setTitle("BLE signal   /   10 s")
            .setMessage("Connecting to the selected microphone…").setNegativeButton("Close",null).show()
        val samples=mutableListOf<Int>()
        var client:BluetoothGatt?=null
        var closed=false
        var connected=false
        var waiting=false
        val until=SystemClock.elapsedRealtime()+10000
        fun stop(){
            if(closed)return
            closed=true
            main.removeCallbacksAndMessages(null)
            runCatching{client?.close()};client=null
        }
        fun update(){
            val s=signal(samples)
            dialog.setMessage(s+"\n\nBLE radio only. A dual-mode device may use a separate link for audio. For total delay use Measure round trip.")
        }
        val observer=object:DefaultLifecycleObserver{
            override fun onPause(owner:LifecycleOwner){dialog.dismiss()}
        }
        a.lifecycle.addObserver(observer)
        dialog.setOnDismissListener{a.lifecycle.removeObserver(observer);stop()}
        val callback=object:BluetoothGattCallback(){
            override fun onConnectionStateChange(g:BluetoothGatt,status:Int,newState:Int){
                main.post{
                    if(!closed){
                        connected=status==BluetoothGatt.GATT_SUCCESS&&newState==BluetoothProfile.STATE_CONNECTED
                        if(status!=BluetoothGatt.GATT_SUCCESS||newState==BluetoothProfile.STATE_DISCONNECTED){update();stop()}
                    }
                }
            }
            override fun onReadRemoteRssi(g:BluetoothGatt,rssi:Int,status:Int){
                main.post{
                    if(!closed){
                        waiting=false
                        if(status==BluetoothGatt.GATT_SUCCESS&&rssi in -126..-1)samples.add(rssi)
                        update()
                    }
                }
            }
        }
        client=runCatching{device.connectGatt(a.applicationContext,false,callback,BluetoothDevice.TRANSPORT_LE)}.getOrNull()
        main.post(object:Runnable{
            override fun run(){
                if(closed)return
                if(client==null||SystemClock.elapsedRealtime()>=until||Guidance95.busy(a)){update();stop();return}
                if(connected&&!waiting)waiting=runCatching{client?.readRemoteRssi()==true}.getOrDefault(false)
                main.postDelayed(this,1000)
            }
        })
    }
    fun signal(s:List<Int>):String{
        if(s.isEmpty())return "No BLE signal reading available."
        val v=s.sorted();val median=(v[(v.size-1)/2]+v[v.size/2])/2.0
        val display=if(median%1.0==0.0)median.toInt().toString() else median.toString()
        return "Median $display dBm   ·   ${s.size} readings\nRange ${v.first()} to ${v.last()} dBm. "+
            when{median< -80->"Weak signal. Move closer and recheck."
                 v.last()-v.first()>15->"Variable signal. Check obstacles."
                 else->"Confirm audio stability with the mic test."}
    }
}
