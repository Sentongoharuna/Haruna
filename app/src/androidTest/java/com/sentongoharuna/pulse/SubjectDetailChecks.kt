package com.sentongoharuna.pulse

import android.hardware.camera2.CaptureResult as F

internal fun verifySubjectFocus(){
    val gate=SubjectFocus()
    val lock=F.CONTROL_AF_STATE_FOCUSED_LOCKED
    val rest=F.LENS_STATE_STATIONARY
    check(!gate.read(1,null,null) && !gate.observed)
    check(!gate.read(2,lock,rest) && gate.observed)
    check(!gate.read(2,lock,rest))
    check(!gate.read(3,lock,F.LENS_STATE_MOVING))
    check(!gate.read(4,lock,rest))
    check(!gate.read(5,F.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED,rest))
    check(!gate.read(6,lock,rest) && gate.read(7,lock,rest))
    val passive=SubjectFocus()
    check(!passive.read(8,F.CONTROL_AF_STATE_PASSIVE_FOCUSED,null))
    check(passive.read(9,F.CONTROL_AF_STATE_PASSIVE_FOCUSED,null))
}
