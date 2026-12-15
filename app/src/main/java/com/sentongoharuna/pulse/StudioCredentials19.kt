package com.sentongoharuna.pulse

import android.net.Uri
import android.util.Base64
import org.contentauth.c2pa.C2PA
import org.contentauth.c2pa.SignerInfo
import org.contentauth.c2pa.SigningAlgorithm
import java.io.File
import java.security.KeyStore
import org.json.JSONObject

internal object StudioCredentials19 {
    fun run(a:FieldStudioActivity,u:Uri,credential:Uri?,password:CharArray?):String{
        require(android.os.Build.VERSION.SDK_INT>=28){"Content Credentials require Android 9 or later"}
        val image=a.contentResolver.getType(u)=="image/jpeg" || u.toString().endsWith(".jpg",true)
        val suffix=if(image)".jpg" else ".mp4"
        val src=File.createTempFile("claim",suffix,a.cacheDir)
        val dst=File(a.cacheDir,"signed-"+System.nanoTime()+suffix)
        try{
            requireNotNull(a.contentResolver.openInputStream(u)).use{input->src.outputStream().use{input.copyTo(it)}}
            if(credential!=null){
                val ks=KeyStore.getInstance("PKCS12")
                requireNotNull(a.contentResolver.openInputStream(credential)).use{ks.load(it,password)}
                val alias=ks.aliases().toList().first{ks.isKeyEntry(it)}
                val key=ks.getKey(alias,password)
                require(key.algorithm=="EC"){"Use an ES256 signing credential"}
                fun pem(name:String,bytes:ByteArray)="-----BEGIN "+name+"-----\n"+Base64.encodeToString(bytes,Base64.NO_WRAP).chunked(64).joinToString("\n")+"\n-----END "+name+"-----\n"
                val chain=ks.getCertificateChain(alias).joinToString(""){pem("CERTIFICATE",it.encoded)}
                val signer=SignerInfo(SigningAlgorithm.ES256,chain,pem("PRIVATE KEY",key.encoded),null)
                val action=if(a.get("claim")=="Captured")"c2pa.created" else "c2pa.edited"
                val manifest="""{"claim_generator":"Develop_Uganda/298.29","assertions":[{"label":"c2pa.actions","data":{"actions":[{"action":"ACTION"}]}}]}""".replace("ACTION",action)
                C2PA.signFile(src.path,dst.path,manifest,signer)
            }
            val json=JSONObject(C2PA.readFile(if(credential==null)src.path else dst.path))
            if(credential!=null){
                require(json.optString("active_manifest").isNotBlank()){"No active manifest returned"}
                if(image)StudioMedia19.savePhoto(a,null,dst) else ClarityExport.publish(a,dst,"DU_Signed")
            }
            return (if(credential==null)"Inspecting file" else "Signed copy saved")+"\nTrust status • "+json.optString("validation_state","unconfirmed")+"\n"+json.toString(2).take(1800)
        }finally{src.delete();dst.delete()}
    }
}
