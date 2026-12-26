package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.system.Os
import android.system.OsConstants
import java.io.File

/** The selected tree must actually be on removable storage. Android exposes
 * a volume ID, not the difference between an SSD, SD card and USB stick. */
internal class Drive9811 private constructor(val uri:Uri,val fd:ParcelFileDescriptor){
    fun close(){runCatching{fd.close()}}
    fun abandon(c:Context){
        close()
        Vault98.io.execute{runCatching{DocumentsContract.deleteDocument(c.contentResolver,uri)}}
    }
    companion object{
        fun enabled(c:Context)=Vault98.value(c,"direct")==1
        fun open(c:Context,reserve:Long):Drive9811{
            val p=Vault98.prefs(c)
            val root=Uri.parse(checkNotNull(p.getString("tree",null)))
            val id=DocumentsContract.getTreeDocumentId(root)
            val volume=id.substringBefore(':')
            check(root.authority=="com.android.externalstorage.documents" &&
                c.getSystemService(android.os.storage.StorageManager::class.java).storageVolumes.any{
                    it.isRemovable && it.uuid?.equals(volume,true)==true && it.state==android.os.Environment.MEDIA_MOUNTED
                }){"Choose a folder on a mounted removable drive"}
            val cr=c.contentResolver
            val parent=DocumentsContract.buildDocumentUriUsingTree(root,id)
            val uri=checkNotNull(DocumentsContract.createDocument(cr,parent,"video/mp4","DU_${System.currentTimeMillis()}.mp4"))
            var file:ParcelFileDescriptor?=null
            try{
                val target=checkNotNull(cr.openFileDescriptor(uri,"rw"))
                file=target
                check(target.statSize==0L && Os.lseek(target.fileDescriptor,0,OsConstants.SEEK_SET)==0L)
                val fs=Os.fstatvfs(target.fileDescriptor)
                check(fs.f_bavail*fs.f_frsize>=reserve){"Free more drive space"}
                return Drive9811(uri,target)
            }catch(e:Exception){
                runCatching{file?.close()}
                runCatching{DocumentsContract.deleteDocument(cr,uri)}
                throw e
            }
        }
    }
}
