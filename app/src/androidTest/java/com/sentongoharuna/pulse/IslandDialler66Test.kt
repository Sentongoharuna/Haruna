package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.widget.EditText
import android.widget.TextView

internal fun checkIslandDialler66(test:Instrumentation,app:Context){
    val dial=Intent(Intent.ACTION_DIAL,android.net.Uri.parse("tel:+256700123456")).setPackage(app.packageName)
    check(dial.resolveActivity(app.packageManager)?.className==IslandDialerActivity::class.java.name)
    val services=app.packageManager.getPackageInfo(app.packageName,android.content.pm.PackageManager.GET_SERVICES).services
    check(services?.any{it.name==IslandInCallService::class.java.name && it.exported &&
        it.permission==android.Manifest.permission.BIND_INCALL_SERVICE}==true)
    check(services?.any{it.name==IslandCallScreening67::class.java.name && it.exported &&
        it.permission==android.Manifest.permission.BIND_SCREENING_SERVICE}==true)
    check(!IslandPhone67.screening(app,"blockFailed") && !IslandPhone67.screening(app,"silenceUnknown"))
    check(IslandPhone67.verification(android.telecom.Connection.VERIFICATION_STATUS_FAILED).contains("failed"))
    IslandPhone67.put(app,"note","+256700123456","Site inspection")
    check(IslandPhone67.get(app,"note","0700123456")=="Site inspection")
    IslandPhone67.put(app,"note","+256700123456","")
    val numberForRepeat="0700999001"
    val prefs=WorkflowSetup.prefs(app)
    prefs.edit().remove("phone69.incoming.${IslandPhone67.number(numberForRepeat)}").commit()
    check(!IslandPhone69.recentIncoming(app,numberForRepeat,1000000L))
    check(IslandPhone69.recentIncoming(app,numberForRepeat,1001000L))
    check(!IslandPhone69.recentIncoming(app,numberForRepeat,2000000L))
    prefs.edit().remove("phone69.incoming.${IslandPhone67.number(numberForRepeat)}").commit()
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
    val options=test.startActivitySync(Intent(app,IslandPhoneSettingsActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandPhoneSettingsActivity
    try{test.runOnMainSync{
        val view=options.window.decorView
        val found=java.util.ArrayList<android.view.View>()
        view.findViewsWithText(found,"Preview incoming call",android.view.View.FIND_VIEWS_WITH_TEXT)
        check(found.isNotEmpty())
    }}finally{test.runOnMainSync{options.finish()}}
    val preview=test.startActivitySync(Intent(app,IslandPhoneTest69Activity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandPhoneTest69Activity
    try{test.runOnMainSync{
        val views=java.util.ArrayList<android.view.View>()
        preview.window.decorView.findViewsWithText(views,"simulated only",android.view.View.FIND_VIEWS_WITH_TEXT)
        check(views.isNotEmpty())
    }}finally{test.runOnMainSync{preview.finish()}}
    val call=test.startActivitySync(Intent(app,IslandInCallActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as IslandInCallActivity
    try{test.runOnMainSync{
        check(call.window.decorView.findViewWithTag<TextView>("is77_call_ended")!=null)
    }}finally{test.runOnMainSync{call.finish()}}
}
