package com.sentongoharuna.callserver;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import com.sentongoharuna.du.Device75;
import okhttp3.tls.HeldCertificate;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.security.KeyStore;
import java.util.concurrent.TimeUnit;
import java.nio.charset.StandardCharsets;

/** Server-only storage. A failed read never silently replaces the existing trust record. */
final class Vault77 implements Files83.Storage {
    private final java.io.File folder;
    private static final String ALIAS="du-server-77";
    private final SharedPreferences db;
    private final SecretKey key;
    Vault77(Context c)throws Exception{
        folder=new java.io.File(c.getNoBackupFilesDir(),"meeting-documents");
        db=c.getSharedPreferences("host77",0);
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        if(!store.containsAlias(ALIAS)){
            if(db.contains("accounts"))throw new IllegalStateException("Server key unavailable");
            KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            gen.generateKey();
        }
        key=(SecretKey)store.getKey(ALIAS,null);
    }
    synchronized void save(String name,String value)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);
        c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        String s=Device75.hex(c.getIV())+"."+Device75.hex(c.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        if(!db.edit().putString(name,s).commit())throw new java.io.IOException("Storage full");
    }
    synchronized String read(String name)throws Exception{
        String s=db.getString(name,"");
        if(s.isEmpty())return "";
        String[] data=s.split("[.]");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Device75.bytes(data[0])));
        c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        return new String(c.doFinal(Device75.bytes(data[1])),StandardCharsets.UTF_8);
    }
    private java.io.File file(String id){
        if(!id.matches("[a-f0-9-]{36}"))throw new IllegalArgumentException();
        return new java.io.File(folder,id);
    }
    public synchronized void saveFile(String id,byte[] bytes)throws Exception{
        if(!folder.isDirectory() && !folder.mkdirs())throw new java.io.IOException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key);
        cipher.updateAAD(id.getBytes(StandardCharsets.UTF_8));
        byte[] data=cipher.doFinal(bytes);
        android.util.AtomicFile dest=new android.util.AtomicFile(file(id));
        java.io.FileOutputStream stream=dest.startWrite();
        try{stream.write(cipher.getIV());stream.write(data);dest.finishWrite(stream);}
        catch(Exception e){dest.failWrite(stream);throw e;}
    }
    public synchronized byte[] readFile(String id)throws Exception{
        byte[] data=new android.util.AtomicFile(file(id)).readFully();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,data,0,12));
        cipher.updateAAD(id.getBytes(StandardCharsets.UTF_8));
        return cipher.doFinal(data,12,data.length-12);
    }
    public synchronized void deleteFile(String id){new android.util.AtomicFile(file(id)).delete();}
    static HeldCertificate create(String ip){
        String name=ip.startsWith("[")?ip.substring(1,ip.length()-1):ip;
        return new HeldCertificate.Builder().commonName("DU Call Server 5.4")
            .addSubjectAlternativeName(name).duration(825,TimeUnit.DAYS).build();
    }
    HeldCertificate certificate(String ip)throws Exception{
        String name="tls."+ip;
        String pem=read(name);
        if(!pem.isEmpty()){
            HeldCertificate cert=HeldCertificate.decode(pem);
            if(cert.certificate().getNotAfter().getTime()>System.currentTimeMillis()+86400000)return cert;
        }
        HeldCertificate leaf=create(ip);
        save(name,leaf.certificatePem()+leaf.privateKeyPkcs8Pem());
        return leaf;
    }
}
