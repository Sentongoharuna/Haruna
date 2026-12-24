@file:Suppress("DEPRECATION")
package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.exifinterface.media.ExifInterface
import kotlin.math.roundToInt

internal fun sample20(b:Bitmap,x:Int,y:Int,r:Int):Int?{
    var red=0;var green=0;var blue=0;var n=0
    for(j in maxOf(0,y-r)..minOf(b.height-1,y+r))for(i in maxOf(0,x-r)..minOf(b.width-1,x+r)){
        val c=b.getPixel(i,j)
        if(Color.alpha(c)==0)continue
        red+=Color.red(c);green+=Color.green(c);blue+=Color.blue(c);n++
    }
    return if(n==0)null else Color.rgb((red+n/2)/n,(green+n/2)/n,(blue+n/2)/n)
}

internal fun exact20(c:Context,uri:Uri,x:Float,y:Float,r:Int):Int{
    require(uri.scheme=="content" && r in 0..2)
    fun stream()=requireNotNull(c.contentResolver.openInputStream(uri))
    val exif=runCatching{stream().use{ExifInterface(it)}}.getOrNull()
    // Invert the same mirror then rotation used by readColourPhoto18.
    val pt=floatArrayOf(x-.5f,y-.5f)
    Matrix().apply{setRotate(-(exif?.rotationDegrees?:0).toFloat());mapPoints(pt)}
    if(exif?.isFlipped==true)pt[0] = -pt[0]
    return stream().use{
        val dec=requireNotNull(BitmapRegionDecoder.newInstance(it,false))
        try{
            val u=Rgb18.pixel(pt[0]+.5f,dec.width);val v=Rgb18.pixel(pt[1]+.5f,dec.height)
            val rect=Rect(maxOf(u-r,0),maxOf(v-r,0),minOf(u+r+1,dec.width),minOf(v+r+1,dec.height))
            val b=requireNotNull(dec.decodeRegion(rect,BitmapFactory.Options().apply{inPreferredConfig=Bitmap.Config.ARGB_8888}))
            try{requireNotNull(sample20(b,u-rect.left,v-rect.top,r))}finally{b.recycle()}
        }finally{dec.recycle()}
    }
}

internal fun palette20(b:Bitmap):List<Int>{
    val bins=HashMap<Int,IntArray>()
    for(y in 0 until b.height step maxOf(1,b.height/128))for(x in 0 until b.width step maxOf(1,b.width/128)){
        val c=b.getPixel(x,y)
        if(Color.alpha(c)<128)continue
        val v=bins.getOrPut(c and 0xe0e0e0){IntArray(4)}
        v[0]++;v[1]+=Color.red(c);v[2]+=Color.green(c);v[3]+=Color.blue(c)
    }
    return bins.values.sortedByDescending{it[0]}.take(8).map{Color.rgb(it[1]/it[0],it[2]/it[0],it[3]/it[0])}
}

internal object Swatches20 {
    private fun change(fn:(Map<String,String>)->Map<String,String>){
        val session=Session20.current?:return
        session.set(session.value.copy(palette=fn(session.value.palette)))
    }
    fun remember(rgb:Int)=change{map->
        val list=(listOf(Rgb18.hex(rgb))+map["recent"].orEmpty().split(",").filter{Rgb18.parse(it)!=null}).distinct().take(16)
        map+("recent" to list.joinToString(","))
    }
    fun pin(a:Activity,rgb:Int,refresh:()->Unit){
        a.name20("Pin "+Rgb18.hex(rgb)){name->
            change{map->if(map.size>=65 && "pin/"+name !in map){a.notice20("Up to 64 pins");map}
                else map+("pin/"+name to Rgb18.hex(rgb))}
            refresh()
        }
    }
    fun show(a:Activity,line:LinearLayout,apply:(Int)->Unit){
        val map=Session20.current?.value?.palette?:return
        line.removeAllViews()
        val d=a.resources.displayMetrics.density
        fun swatch(code:String,name:String?){
            val rgb=Rgb18.parse(code)?:return
            val button=TextView(a).apply{
                text=name?:code;textSize=13f;gravity=Gravity.CENTER
                contentDescription=(name?.let{"Pinned $it"}?:"Recent")+" "+code
                setTextColor(if(androidx.core.graphics.ColorUtils.calculateLuminance(rgb)>.18)Color.BLACK else Color.WHITE)
                background=android.graphics.drawable.GradientDrawable().apply{setColor(rgb);cornerRadius=18*d}
                setPadding((14*d).toInt(),0,(14*d).toInt(),0)
                setOnClickListener{apply(rgb)}
                if(name!=null)setOnLongClickListener{
                    AlertDialog.Builder(a).setMessage("Unpin $name?").setNegativeButton("Cancel",null)
                        .setPositiveButton("Unpin"){_,_->change{it-("pin/"+name)};show(a,line,apply)}.show()
                    true
                }
            }
            line.addView(button,LinearLayout.LayoutParams(-2,(48*d).toInt()).apply{marginEnd=(6*d).toInt()})
        }
        map.filterKeys{it.startsWith("pin/")}.forEach{(k,value)->swatch(value,k.drop(4))}
        map["recent"].orEmpty().split(",").forEach{swatch(it,null)}
    }
}

internal fun numeric20(a:Activity,rgb:Int,hsv:Boolean,commit:(Int)->Unit){
    val labels=if(hsv)listOf("Hue","Saturation %","Brightness %") else listOf("Red","Green","Blue")
    val maxima=if(hsv)listOf(360,100,100)else listOf(255,255,255)
    val values=FloatArray(3)
    Color.colorToHSV(rgb,values)
    val start=if(hsv)listOf(values[0].roundToInt(),(values[1]*100).roundToInt(),(values[2]*100).roundToInt())
        else listOf(Color.red(rgb),Color.green(rgb),Color.blue(rgb))
    val form=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    val fields=labels.mapIndexed{i,name->
        val row=LinearLayout(a).also{form.addView(it,-1,-2)}
        row.addView(TextView(a).apply{text="  $name  0–"+maxima[i]},LinearLayout.LayoutParams(0,-2,1.4f))
        EditText(a).apply{
            tag="color20."+i;contentDescription=name;inputType=android.text.InputType.TYPE_CLASS_NUMBER
            setText(start[i].toString());setSelectAllOnFocus(true)
            row.addView(this,LinearLayout.LayoutParams(0,-2,1f))
        }
    }
    val sheet=AlertDialog.Builder(a).setTitle(if(hsv)"HSV" else "RGB").setView(ScrollView(a).apply{addView(form)})
        .setPositiveButton("Preview",null).setNegativeButton("Cancel",null).show()
    sheet.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
        val v=fields.mapIndexed{i,f->
            f.text.toString().toIntOrNull()?.takeIf{it in 0..maxima[i]}?:run{f.error="0–"+maxima[i];return@setOnClickListener}
        }
        commit(if(hsv)Color.HSVToColor(floatArrayOf(v[0]%360f,v[1]/100f,v[2]/100f)) else Color.rgb(v[0],v[1],v[2]))
        sheet.dismiss()
    }
}
