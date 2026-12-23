package com.sentongoharuna.pulse

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.sentongoharuna.du.Device75
import org.json.JSONObject
import java.security.*
import java.security.spec.*
import javax.crypto.*
import javax.crypto.spec.*

/** Private chat keys live in Android Keystore. A signed envelope wraps its
 * one-use data key separately for each approved installation, including ours. */
internal object Box86 {
    private const val ALIAS="du86.inbox.1"
    private val store get()=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    private val oaep=OAEPParameterSpec("SHA-256","MGF1",MGF1ParameterSpec.SHA1,PSource.PSpecified.DEFAULT)
    fun b64(v:ByteArray)=Base64.encodeToString(v,Base64.NO_WRAP)
    fun raw(s:String):ByteArray=Base64.decode(s,Base64.NO_WRAP)
    fun key()=KeyGenerator.getInstance("AES").apply{init(256)}.generateKey()
    fun aes(s:String)=SecretKeySpec(raw(s),"AES")
    val local:SecretKey by lazy {
        (store.getKey("du86.cache",null) as? SecretKey)?:KeyGenerator.getInstance("AES","AndroidKeyStore").run{
            init(KeyGenParameterSpec.Builder("du86.cache",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
            generateKey()
        }
    }
    val public:String by lazy{
        val pub=store.getCertificate(ALIAS)?.publicKey?:KeyPairGenerator.getInstance("RSA","AndroidKeyStore").run{
            initialize(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_DECRYPT).setKeySize(2048)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                .setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA1).build())
            generateKeyPair().public
        }
        b64(pub.encoded)
    }
    private val secret by lazy{store.getKey(ALIAS,null) as PrivateKey}
    fun seal(k:SecretKey,label:String,data:ByteArray):String{
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,k);c.updateAAD(label.toByteArray())
        check(c.iv.size==12)
        return b64(c.iv+c.doFinal(data))
    }
    fun open(k:SecretKey,label:String,s:String):ByteArray{
        val bytes=raw(s)
        require(bytes.size>=28)
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,k,GCMParameterSpec(128,bytes,0,12));c.updateAAD(label.toByteArray())
        return c.doFinal(bytes,12,bytes.size-12)
    }
    fun wrap(k:SecretKey,box:String):String{
        val pub=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(raw(box)))
        val c=Cipher.getInstance("RSA/ECB/OAEPPadding")
        c.init(Cipher.ENCRYPT_MODE,pub,oaep)
        return b64(c.doFinal(k.encoded))
    }
    fun unwrap(wrapped:String):SecretKey{
        val c=Cipher.getInstance("RSA/ECB/OAEPPadding")
        c.init(Cipher.DECRYPT_MODE,secret,oaep)
        return SecretKeySpec(c.doFinal(raw(wrapped)),"AES")
    }
    fun verify(device:String,packet:String,proof:String){
        val pub=KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Device75.bytes(device)))
        val v=Signature.getInstance("SHA256withECDSA")
        v.initVerify(pub);v.update(("DU86\n"+packet).toByteArray())
        require(v.verify(Device75.bytes(proof)))
    }
    fun fingerprint(device:String,box:String):String=
        Device75.digest(("du86/"+device+"/"+box).toByteArray()).uppercase().chunked(4).joinToString(" ")
}
