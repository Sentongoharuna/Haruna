package com.sentongoharuna.du;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.*;
import org.json.JSONObject;

/** A ticket is used once. Later connections prove possession of the device's non-exported key. */
public final class Device75 {
    private static final String ALIAS="du75.local-signing";
    public static String hex(byte[] b) {
        StringBuilder s=new StringBuilder();
        for(byte v:b)s.append(Integer.toHexString((v & 255) | 256).substring(1));
        return s.toString();
    }
    public static byte[] bytes(String s){
        if(s.length()%2!=0 || !s.matches("[a-f0-9]+"))throw new IllegalArgumentException();
        byte[] b=new byte[s.length()/2];
        for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);
        return b;
    }
    public static String random(){
        byte[] b=new byte[24];new SecureRandom().nextBytes(b);return hex(b);
    }
    public static String digest(byte[] b)throws Exception{
        return hex(MessageDigest.getInstance("SHA-256").digest(b));
    }
    private static synchronized KeyStore.PrivateKeyEntry identity() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(ALIAS)){
            KeyPairGenerator g=KeyPairGenerator.getInstance("EC","AndroidKeyStore");
            g.initialize(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256).build());
            g.generateKeyPair();
        }
        return (KeyStore.PrivateKeyEntry)ks.getEntry(ALIAS,null);
    }
    public static String public84() throws Exception { return hex(identity().getCertificate().getPublicKey().getEncoded()); }
    public static String sign(String data)throws Exception{
        Signature s=Signature.getInstance("SHA256withECDSA");s.initSign(identity().getPrivateKey());
        s.update(data.getBytes("UTF-8"));return hex(s.sign());
    }
    public static boolean verify(String pub,String data,String signature){
        try{
            if(pub.length()>256 || signature.length()>180)return false;
            PublicKey pk=KeyFactory.getInstance("EC").generatePublic(new java.security.spec.X509EncodedKeySpec(bytes(pub)));
            Signature s=Signature.getInstance("SHA256withECDSA");s.initVerify(pk);
            s.update(data.getBytes("UTF-8"));return s.verify(bytes(signature));
        }catch(Exception bad){return false;}
    }
    public static String proof(String pin,String nonce,String handle,String role){
        return "du75/auth/"+pin+"/"+nonce+"/"+role+"/"+handle;
    }
    public static String purpose(String room,String from,String to,long expires,String text){
        return "du75/purpose/"+room+"/"+from+"/"+to+"/"+expires+"/"+text;
    }
    public static JSONObject hello(String[] config,String nonce,boolean move)throws Exception{
        return new JSONObject().put("v",84).put("type","hello").put("account",config[1]).put("role",config[2])
            .put("ticket",config.length==5?config[4]:"").put("move",move)
            .put("pub",hex(identity().getCertificate().getPublicKey().getEncoded()))
            .put("signature",sign(proof(config[3],nonce,config[1],config[2])));
    }
    public static boolean address(String host){
        if(host==null || host.length()>253 || host.isEmpty())return false;
        if(host.startsWith("[") && host.endsWith("]")){
            if(!host.matches("\\[[0-9A-Fa-f:]+\\]") || host.indexOf(':')<0)return false;
            try{return java.net.InetAddress.getByName(host.substring(1,host.length()-1)) instanceof java.net.Inet6Address;}
            catch(Exception bad){return false;}
        }
        String[] parts=host.split("[.]",-1);
        if(host.matches("[0-9.]+")){
            if(parts.length!=4 || "0.0.0.0".equals(host))return false;
            for(String part:parts)if(!part.matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(part)>255)return false;
            return true;
        }
        if(parts.length<2 || !parts[parts.length-1].matches("[a-zA-Z]{2,63}"))return false;
        for(String part:parts)if(!part.matches("[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?"))return false;
        return true;
    }
    public static String[] parse(String code,String role){
        String[] t=code.trim().split("[|]",-1);
        if((t.length!=5 && t.length!=4)|| !address(t[0]) ||
            !t[1].matches("[a-zA-Z0-9_.-]{3,48}") || !role.equals(t[2]) ||
            !t[3].matches("[a-f0-9]{64}") || (t.length==5 && !t[4].matches("[a-f0-9]{48}")))
            throw new IllegalArgumentException("Invalid device invitation");
        return t;
    }
    public static SSLSocketFactory pinned(String expected)throws Exception{
        byte[] pin=bytes(expected);
        SSLContext ctx=SSLContext.getInstance("TLS");
        ctx.init(null,new TrustManager[]{new X509TrustManager(){
            @Override public void checkClientTrusted(X509Certificate[] chain,String type)throws CertificateException{
                throw new CertificateException("Server trust only");
            }
            @Override public void checkServerTrusted(X509Certificate[] chain,String type)throws CertificateException{
                try{
                    if(chain==null || chain.length!=1 || !MessageDigest.isEqual(pin,
                        MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded())))
                        throw new CertificateException("Unexpected server");
                    chain[0].checkValidity();chain[0].verify(chain[0].getPublicKey());
                }catch(GeneralSecurityException ex){throw new CertificateException(ex);}
            }
            @Override public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
        }},new SecureRandom());
        return ctx.getSocketFactory();
    }
}
