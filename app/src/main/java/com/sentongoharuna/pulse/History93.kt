package com.sentongoharuna.pulse

import android.app.*
import android.content.Intent
import android.widget.*
import androidx.core.widget.doAfterTextChanged

/** Volatile, bounded activity summaries. Never capture file names, participants or destinations. */
internal object History93{
    private data class Item(val time:Long,val event:String,val route:String)
    private val items=java.util.ArrayDeque<Item>()
    @Synchronized fun record(event:String,route:String){
        items.addFirst(Item(System.currentTimeMillis(),event,route))
        while(items.size>48)items.removeLast()
    }
    @Synchronized private fun snapshot()=items.toList()
    @Synchronized private fun clear(){items.clear()}
    fun show(a:Activity){
        val column=a.row76(true).apply{pad76(12)}
        val query=EditText(a).apply{hint="Filter this session";setHintTextColor(hint76);setTextColor(ice76);isSingleLine=true}
        column.add76(query)
        val list=a.row76(true)
        column.add76(ScrollView(a).apply{addView(list)},-1,0,1f)
        val dialog=AlertDialog.Builder(a).setTitle("Activity history").setView(column)
            .setPositiveButton("Done",null).setNeutralButton("Clear"){_,_->clear()}.create()
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        fun render(){
            list.removeAllViews()
            for(item in snapshot().filter{it.event.contains(query.text.toString().trim(),true)}){
                val time=android.text.format.DateFormat.getTimeFormat(a).format(java.util.Date(item.time))
                list.add76(a.btn76(time+"    "+item.event){
                    dialog.dismiss()
                    a.startActivity(when(item.route){
                        "Gallery"->Intent(a,GalleryActivity::class.java)
                        "Calls"->DeskWidget86.launch(a,"log")
                        else->Intent(a,DevelopUgandaDeliveryQueueActivity::class.java)
                    })
                },m=4)
            }
            if(list.childCount==0)list.add76(a.type76("No matching activity this session",14,hint76))
        }
        query.doAfterTextChanged{render()};render()
        column.background=Glass93.panel(a)
        dialog.show()
        dialog.window?.setLayout(minOf(a.dp76(540),a.resources.displayMetrics.widthPixels),(a.resources.displayMetrics.heightPixels*.74f).toInt())
    }
}
