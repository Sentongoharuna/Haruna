package com.sentongoharuna.pulse

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import org.bouncycastle.asn1.ASN1InputStream
import org.bouncycastle.asn1.cms.CMSObjectIdentifiers
import org.bouncycastle.asn1.cms.ContentInfo
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cms.*
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder
import java.io.*
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.*
import javax.net.ssl.*

/** Reports integrity, revision coverage and the local certificate chain separately. */
internal object PdfCheck1093 {
    private fun chain(leaf:X509Certificate,certs:List<X509Certificate>)=runCatching{
        val managers=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        managers.init(null as KeyStore?)
        val roots=managers.trustManagers.filterIsInstance<X509TrustManager>()
            .flatMap{it.acceptedIssuers.asList()}.map{TrustAnchor(it,null)}.toSet()
        val params=PKIXBuilderParameters(roots,X509CertSelector().apply{certificate=leaf})
        params.isRevocationEnabled=false
        params.addCertStore(CertStore.getInstance("Collection",CollectionCertStoreParameters(certs)))
        val path=CertPathBuilder.getInstance("PKIX").build(params) as PKIXCertPathBuilderResult
        path.trustAnchor.trustedCert.subjectX500Principal.name
    }.getOrNull()

    private fun one(file:File,s:PDSignature):String{
        require(s.subFilter in listOf("adbe.pkcs7.detached","ETSI.CAdES.detached"))
        val r=s.byteRange
        require(r.size==4 && r[0]==0 && r[1]>0 && r[2]>r[1] && r[3]>0)
        val end=r[2].toLong()+r[3]
        require(end<=file.length() && r[2]-r[1] in 4..2097152)
        val gap=ByteArray(r[2]-r[1])
        RandomAccessFile(file,"r").use{f->f.seek(r[1].toLong());f.readFully(gap)}
        require(gap.first()=='<'.code.toByte() && gap.last()=='>'.code.toByte())
        val hex=String(gap,1,gap.size-2,Charsets.US_ASCII).filterNot{it.isWhitespace()}
        require(hex.length%2==0)
        val raw=ByteArray(hex.length/2){((hex[it*2].digitToInt(16) shl 4) or hex[it*2+1].digitToInt(16)).toByte()}
        require(raw.contentEquals(s.contents))
        val bytes=ByteArrayInputStream(raw)
        val info=ASN1InputStream(bytes).use{ContentInfo.getInstance(it.readObject())}
        require(bytes.readBytes().all{it==0.toByte()})
        val signed=CMSSignedData(object:CMSTypedData{
            override fun getContentType()=CMSObjectIdentifiers.data
            override fun getContent()=file
            override fun write(out:OutputStream){
                val buf=ByteArray(65536)
                RandomAccessFile(file,"r").use{f->
                    for(i in listOf(0,2)){
                        f.seek(r[i].toLong())
                        var remaining=r[i+1]
                        while(remaining>0){
                            scannerReady108()
                            val n=minOf(remaining,buf.size)
                            f.readFully(buf,0,n);out.write(buf,0,n);remaining-=n
                        }
                    }
                }
            }
        },info)
        require(signed.isDetachedSignature)
        val signer=signed.signerInfos.signers.single()
        val holders=signed.certificates.getMatches(null)
        require(holders.size in 1..32)
        val convert=JcaX509CertificateConverter()
        val leaf=convert.getCertificate(holders.single{signer.sid.match(it)})
        require(signer.digestAlgOID in listOf("2.16.840.1.101.3.4.2.1","2.16.840.1.101.3.4.2.2","2.16.840.1.101.3.4.2.3"))
        require(signer.verify(JcaSimpleSignerInfoVerifierBuilder().build(leaf.publicKey)))
        val time=runCatching{leaf.checkValidity()}.isSuccess
        val permitted=leaf.keyUsage?.let{it[0] || it[1]}?:true
        val root=chain(leaf,holders.map{convert.getCertificate(it)})
        val hash=MessageDigest.getInstance("SHA-256").digest(leaf.encoded).joinToString(""){"%02X".format(java.util.Locale.ROOT,it)}
        return listOf(if(end==file.length())"Integrity OK · current file" else "Earlier revision only · later bytes excluded",
            "Subject · "+leaf.subjectX500Principal.name,"Issuer · "+leaf.issuerX500Principal.name,
            "Serial · "+leaf.serialNumber.toString(16),
            if(time)"Dates current" else "Outside validity period",
            if(permitted)"Signing key usage allowed" else "Key usage excludes signing",
            if(root==null)"Device trust chain unconfirmed" else "Device chain ends at $root",
            "SHA-256 fingerprint\n$hash").joinToString("\n")
    }
    fun report(a:Context,file:File):String{
        scannerReady108()
        PDFBoxResourceLoader.init(a.applicationContext)
        return PDDocument.load(file,MemoryUsageSetting.setupMixed(12000000L).setTempDir(a.cacheDir)).use{doc->
            val signatures=doc.signatureDictionaries
            if(signatures.isEmpty())return@use "No digital signatures found. A visible stamp alone cannot verify identity."
            val rows=signatures.take(16).mapIndexed{i,s->
                scannerReady108()
                "Signature ${i+1} / ${signatures.size}\n"+runCatching{one(file,s)}.getOrElse{"Invalid or unsupported signature. Do not rely on it."}
            }
            scannerReady108()
            rows.joinToString("\n\n")+"\n\n"+(if(signatures.size>16)"Only the first 16 signatures checked. " else "")+
                "Offline inspection. Revocation, trusted timestamps and change permissions are unchecked. Confirm the fingerprint with the signer."
        }
    }
}
