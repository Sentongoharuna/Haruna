package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.widget.EditText
import android.widget.TextView

internal fun checkIslandDialler66(test:Instrumentation,app:Context){
    val activity=test.startActivitySync(Intent(app,IslandDialerActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandDialerActivity
    try {
        test.runOnMainSync {
            val number=activity.window.decorView.findViewWithTag<EditText>("is66_number")
            val search=activity.window.decorView.findViewWithTag<EditText>("is66_search")
            val access=activity.window.decorView.findViewWithTag<TextView>("is66_contacts_access")
            val role=activity.window.decorView.findViewWithTag<TextView>("is77_role")
            check(number!=null && search!=null && access!=null && role!=null)
            number.setText("+256700123456")
            check(number.text.toString()=="+256700123456")
            check(activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE!=0)
        }
    } finally { test.runOnMainSync { activity.finish() } }
    val call=test.startActivitySync(Intent(app,IslandInCallActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandInCallActivity
    try{test.runOnMainSync{
        check(call.window.decorView.findViewWithTag<TextView>("is77_call_ended")!=null)
    }}finally{test.runOnMainSync{call.finish()}}
}
