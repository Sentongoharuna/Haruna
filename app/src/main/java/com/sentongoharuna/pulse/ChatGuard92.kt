package com.sentongoharuna.pulse

import android.app.Activity
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

internal object ChatGuard92 {
    fun verify(a:Activity,success:()->Unit,failed:()->Unit){
        if(Build.VERSION.SDK_INT<30){failed();return}
        val auth=BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if(a.getSystemService(BiometricManager::class.java)?.canAuthenticate(auth)!=BiometricManager.BIOMETRIC_SUCCESS){failed();return}
        val owner=Cloud84.me
        BiometricPrompt.Builder(a).setTitle("Unlock DU messages").setAllowedAuthenticators(auth).build()
            .authenticate(CancellationSignal(),a.mainExecutor,object:BiometricPrompt.AuthenticationCallback(){
                override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                    if(!a.isDestroyed && !a.isFinishing && Cloud84.me==owner)success() else failed()
                }
                override fun onAuthenticationError(code:Int,msg:CharSequence){if(!a.isDestroyed)failed()}
            })
    }
}
