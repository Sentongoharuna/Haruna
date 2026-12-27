package com.sentongoharuna.pulse

internal fun lesson15(code:String):Lesson994?=when(code){
    "open"->Lesson994("Open Main controls without leaving the camera.","Tap DU, then choose a tab. Drag the Main heading to move the group. Swipe across DU for clean view.","The preview stays live. Done restores the view.")
    "coach15","guide0","guide1","guide2","guide3","guide4","guide5"->Lesson994("Read the current scene using Main analysis.","Pick a topic or use Auto. Pro shows the supporting measurements. Save tip keeps one local lesson.","Advice changes with the scene. Camera settings change only when you act.")
    "suggest"->Lesson994("Select the suggested photo look.","Tap Set, open Looks, then switch to Photo and use the shutter. Undo is available in Coach until another setting changes.","Compare before saving. Video masters keep their own colour settings.")
    "evpreview"->Lesson994("Request exposure compensation from the camera.","In Auto, tap Try EV and inspect the highlights. Undo restores the old value if the lens and settings are unchanged.","This changes actual exposure. Manual or locked sensors may refuse it.")
    "take16","sync16","back16"->Lesson994("Inspect the latest Main recording.","Check the first and last audio offsets. Open Sync Studio for the current session and listen at both ends.","Use Adjust only after confirming a real offset. Save a separate copy.")
    "reviewed16"->Lesson994("Clear an unfinished-take reminder.","Open Recovery and check your recording parts first. Then confirm Clear.","The files stay intact.")
    "health15","adaptive"->Lesson994("Check startup time and preview workload.","Use Auto load to lower analysis resolution and frequency when measurements slow down. Review the file check after recording.","Preview gaps may differ from saved frame timing. Your encoder settings are preserved.")
    "fullCheck","recovery","retry"->Lesson994("Review a take or recover a stalled camera.","Inspect file timing first. For an interrupted clip, open Recovery. Retry preview only when idle.","Retry reopens the camera. Recovery keeps the original parts.")
    "full"->Lesson994("Render a full-size photo or save a Motion Photo.","For a still, allow time to process the original. For motion, check that the entire video and sound are safe to include.","The original stays separate. A compatible viewer can play the embedded clip.")
    "shutter15"->Lesson994("Use the Main shutter.","Check Photo or Video first. Tap to close the tray and use the shutter. Keep the phone steady for a stack.","Recording uses the current video settings. Photo review keeps the originals.")
    "hints","saveTip","forget"->Lesson994("Control local coaching.","Turn Island tips on for occasional live suggestions. Save tip remembers one lesson here. Forget removes it.","No media is included in a saved lesson.")
    "tab0","style0","style1","style2","style3","style4","style5","style6","style7","style8","style9","style10","style11"->Lesson994("Choose a photo treatment for the next Main JPEG.","Choose a look then switch to Photo. Hold steady for High detail and Night. Use Capture to refine the program.","Check the resulting preview and save a separate copy. Disable look restores the ordinary shutter.")
    else->null
}
