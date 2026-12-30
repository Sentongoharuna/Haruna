package com.sentongoharuna.pulse

import java.io.*
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.security.MessageDigest
import java.util.Locale
import org.bouncycastle.asn1.ASN1InputStream
import org.bouncycastle.asn1.cms.CMSObjectIdentifiers
import org.bouncycastle.asn1.cms.ContentInfo
import org.bouncycastle.cert.jcajce.JcaCertStore
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cms.*
import org.bouncycastle.cms.jcajce.*
import org.bouncycastle.operator.jcajce.*

/** One detached CMS signature on the whole DU PDF, excluding exactly its hex Contents. */
internal object ScanCertificate108 {
    private const val marker="/SubFilter /adbe.pkcs7.detached /ByteRange [0 "
    private const val gap=65538
    private const val end="] /Contents "
    private fun hex(b:ByteArray)=buildString{
        val digits="0123456789ABCDEF"
        b.forEach{v->append(digits[v.toInt() shr 4 and 15]);append(digits[v.toInt() and 15])}
    }
    private class Ranges(val file:File,val offset:Int,val ready:()->Unit):CMSTypedData {
        override fun getContentType()=CMSObjectIdentifiers.data
        override fun getContent()=file
        override fun write(output:OutputStream){
            file.inputStream().use{input->
                val buf=ByteArray(65536)
                fun copy(count:Long){
                    var left=count
                    while(left>0){
                        ready()
                        val n=input.read(buf,0,minOf(buf.size.toLong(),left).toInt())
                        check(n>0);output.write(buf,0,n);left-=n
                    }
                }
                copy(offset.toLong())
                input.channel.position((offset+gap).toLong())
                copy(file.length()-offset-gap)
            }
        }
    }
    private fun ranges(file:File,signing:Boolean,ready:()->Unit):Ranges{
        ready()
        require(file.length() in gap.toLong()..250000000L)
        RandomAccessFile(file,if(signing)"rw" else "r").use{f->
            val head=ByteArray(4096).also{f.readFully(it)}.toString(Charsets.ISO_8859_1)
            require(head.startsWith("%PDF-1.7") && head.contains(marker))
            val pos=head.indexOf(marker)+marker.length
            val offset=pos+32+end.length
            val second=offset+gap
            require(second<file.length() && head.substring(pos+32,offset+1)==end+"<")
            val numbers="%010d %010d %010d".format(Locale.ROOT,offset,second,file.length()-second)
            f.seek(second.toLong()-1);require(f.read()=='>'.code)
            if(signing){f.seek(pos.toLong());f.writeBytes(numbers)}
            else require(head.substring(pos,pos+32)==numbers)
            return Ranges(file,offset,ready)
        }
    }
    fun sign(file:File,key:PrivateKey,chain:List<X509Certificate>,ready:()->Unit){
        val data=ranges(file,true,ready)
        val leaf=chain.first()
        leaf.checkValidity()
        leaf.keyUsage?.let{require(it[0] || it[1])}
        val algorithm=when(key.algorithm.uppercase(Locale.ROOT)){
            "RSA"->"SHA256withRSA"
            "EC","ECDSA"->"SHA256withECDSA"
            else->error("Choose an RSA or EC certificate")
        }
        val generator=CMSSignedDataGenerator()
        val signer=JcaContentSignerBuilder(algorithm).build(key)
        generator.addSignerInfoGenerator(JcaSignerInfoGeneratorBuilder(JcaDigestCalculatorProviderBuilder().build()).build(signer,leaf))
        generator.addCertificates(JcaCertStore(chain))
        val sig=hex(generator.generate(data,false).encoded)
        require(sig.length<=gap-2)
        RandomAccessFile(file,"rw").use{it.seek(data.offset+1L);it.writeBytes(sig)}
        check(verify(file,ready).certificate==leaf)
    }
    data class Result(val certificate:X509Certificate,val inDate:Boolean,val fingerprint:String)
    fun verify(file:File,ready:()->Unit):Result{
        val data=ranges(file,false,ready)
        val raw=ByteArray(gap-2)
        RandomAccessFile(file,"r").use{it.seek(data.offset+1L);it.readFully(raw)}
        val bytes=ByteArray(raw.size/2){i->
            ((raw[2*i].toInt().toChar().digitToInt(16) shl 4)+raw[2*i+1].toInt().toChar().digitToInt(16)).toByte()
        }
        val input=ByteArrayInputStream(bytes)
        val info=ASN1InputStream(input).use{ContentInfo.getInstance(it.readObject())}
        require(input.readBytes().all{it==0.toByte()})
        val signed=CMSSignedData(data,info)
        require(signed.isDetachedSignature)
        val signer=signed.signerInfos.signers.single()
        val holder=signed.certificates.getMatches(null).single{signer.sid.match(it)}
        val cert=JcaX509CertificateConverter().getCertificate(holder)
        require(signer.digestAlgOID=="2.16.840.1.101.3.4.2.1")
        require(signer.verify(JcaSimpleSignerInfoVerifierBuilder().build(cert.publicKey)))
        return Result(cert,runCatching{cert.checkValidity()}.isSuccess,hex(MessageDigest.getInstance("SHA-256").digest(cert.encoded)))
    }
}
