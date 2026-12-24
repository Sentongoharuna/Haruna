package com.sentongoharuna.pulse

import android.graphics.*
import android.text.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.concurrent.TimeUnit

/** On-device Latin OCR. A corrected page is generated from the reviewed text only. */
internal object Paper11 {
    fun read(file:File):String{
        val b=checkNotNull(BitmapFactory.decodeFile(file.path))
        val client=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try{
            val task=client.process(InputImage.fromBitmap(b,0))
            task.addOnCompleteListener{b.recycle();client.close()}
            return Tasks.await(task,40,TimeUnit.SECONDS).text
        }catch(t:Exception){
            if(t !is java.util.concurrent.TimeoutException)client.close()
            throw t
        }
    }
    fun layout(value:String):StaticLayout?{
        if(value.isBlank() || value.length>6000)return null
        for(pt in 32 downTo 20 step 2){
            val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=pt.toFloat()}
            val page=StaticLayout.Builder.obtain(value,0,value.length,paint,1060)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true)
                .setLineSpacing(4f,1f).build()
            if(page.height<=1560)return page
        }
        return null
    }
    fun draw(canvas:Canvas,text:String){
        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.translate(65f,62f)
        requireNotNull(layout(text)).draw(canvas)
        canvas.restore()
    }
    fun page(text:String,file:File){
        val b=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888)
        try{
            draw(Canvas(b),text)
            file.outputStream().use{check(b.compress(Bitmap.CompressFormat.JPEG,95,it))}
        }finally{b.recycle()}
    }
}
