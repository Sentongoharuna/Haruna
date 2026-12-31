package com.sentongoharuna.pulse

import android.app.*
import android.graphics.*
import android.view.*
import android.widget.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executor
import kotlin.math.*

/** A visual signing session. Original images and any existing certification stay untouched. */
internal class Sign1092(private val a:Scanner108Activity,private val photo:Bitmap,private val io:Executor,
                        private val commit:(List<Seal1092>)->Unit){
    private val dialog=Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen)
    private val body=a.row76(true).apply{pad76(9,5)}
    private val controls=a.row76(true)
    private val label=a.type76("Sign & stamp",18,honey108,true)
    private val tip=a.type76("",14,Color.WHITE).apply{maxLines=2}
    private val stage=FrameLayout(a)
    private val library by lazy{SealLibrary1092(a)}
    private val placed=mutableListOf<Seal1092>()
    private val redo=mutableListOf<Seal1092>()
    private var pending:Seal1092?=null
    private var busy=false
    private var ink=0xff1239ab.toInt()
    private val frame=RectF()
    private val page=object:View(a){
        val paint=Paint(Paint.FILTER_BITMAP_FLAG)
        val pinch=ScaleGestureDetector(a,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
            override fun onScale(d:ScaleGestureDetector):Boolean{
                resize(d.scaleFactor);return true
            }
        })
        override fun onDraw(c:Canvas){
            val scale=min(width.toFloat()/photo.width,height.toFloat()/photo.height)
            val dx=(width-photo.width*scale)/2;val dy=(height-photo.height*scale)/2
            frame.set(dx,dy,width-dx,height-dy)
            c.drawBitmap(photo,null,frame,paint)
            c.save();c.translate(dx,dy)
            for(seal in placed)seal.render(c,frame.width(),frame.height())
            pending?.render(c,frame.width(),frame.height(),true)
            c.restore()
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            val mark=pending?:return false
            if(frame.isEmpty || busy || ScanPixels108.busy())return false
            pinch.onTouchEvent(e)
            if(e.pointerCount==1 && e.actionMasked in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE)){
                pending=mark.copy(x=((e.x-frame.left)/frame.width()).coerceIn(0f,1f),y=((e.y-frame.top)/frame.height()).coerceIn(0f,1f))
                invalidate()
            }
            return true
        }
    }
    private fun key(name:String,highlight:Boolean=false,action:()->Unit)=a.type76(name,14).apply{
        scanFace(highlight)
        setOnClickListener{
            if(ScanPixels108.busy())warn("Paused for recording or a call")
            else if(!busy)action()
        }
    }
    private fun warn(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun row(vararg views:View){
        val line=a.row76()
        views.forEach{line.add76(it,0,44,1f,2)}
        controls.add76(line)
    }
    private fun <T> task(message:String,job:()->T,done:(T)->Unit){
        if(busy || !dialog.isShowing)return
        val old=tip.text
        busy=true;tip.text=message
        io.execute{
            val answer=runCatching{scannerReady108();job()}
            a.runOnUiThread{
                busy=false
                if(!a.isFinishing && !a.isDestroyed && dialog.isShowing){
                    tip.text=old
                    answer.fold(done){warn("Could not finish. Check the selected ink, storage or recording status.")}
                }
            }
        }
    }
    fun open(){
        val bar=a.row76()
        bar.add76(label,0,46,1f,3)
        bar.add76(key("Ink"){
            AlertDialog.Builder(a).setTitle("Ink for drawing and new stamps")
                .setItems(arrayOf("Blue","Black","Red","Green")){_,i->
                    ink=intArrayOf(0xff1239ab.toInt(),Color.BLACK,0xffab0024.toInt(),0xff00683d.toInt())[i]
                    stage.getChildAt(0)?.invalidate()
                }.float1092()
        },58,44,0f,2)
        bar.add76(key("Close"){leave()},72,44,0f,2);body.add76(bar)
        body.add76(stage,-1,0,1f)
        body.add76(tip,-1,42,0f,2)
        val scroll=ScrollView(a).apply{addView(controls)}
        body.add76(scroll,-1,-2)
        dialog.setContentView(body)
        dialog.setOnKeyListener{_,k,e->
            if(k!=KeyEvent.KEYCODE_BACK)false else{if(e.action==KeyEvent.ACTION_UP && !busy)leave();true}
        }
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.float1092()
        dialog.window?.setLayout(-1,-1)
        home()
    }
    private fun leave(){
        if(placed.isEmpty() && pending==null && stage.getChildAt(0)===page)dialog.dismiss()
        else AlertDialog.Builder(a).setMessage("Discard unsaved marks on this page?")
            .setNegativeButton("Stay",null).setPositiveButton("Discard"){_,_->dialog.dismiss()}.float1092()
    }
    private fun screen(view:View,title:String,note:String){
        stage.removeAllViews();stage.addView(view,FrameLayout.LayoutParams(-1,-1))
        controls.removeAllViews();label.text=title;tip.text=note
    }
    private fun home(){
        pending=null
        screen(page,"Sign & stamp","Only use marks you own or have permission to use. Apply makes a visual copy.")
        page.invalidate()
        row(key("Draw",true){drawInk()},key("Scan ink"){crop()},key("Saved"){saved()},key("Stamp"){stamp()})
        row(key("Initials"){word("Initials",false)},key("Date"){use(lettering(SimpleDateFormat("dd MMM yyyy",Locale.getDefault()).format(Date()),false))},
            key("Name"){word("Name",false)},key("Undo"){if(placed.isNotEmpty()){redo+=placed.removeAt(placed.lastIndex);page.invalidate()}})
        row(key("Redo"){if(redo.isNotEmpty()){placed+=redo.removeAt(redo.lastIndex);page.invalidate()}},
            key("Edit last"){if(placed.isNotEmpty()){val last=placed.removeAt(placed.lastIndex);place(last,true)}},
            key("Apply",true){
                if(placed.isEmpty())warn("Place a mark first")
                else{dialog.dismiss();commit(placed.toList())}
            })
    }
    private fun resize(factor:Float){
        pending=pending?.let{it.copy(size=(it.size*factor).coerceIn(.045f,.95f))}
        page.invalidate()
    }
    private fun use(art:Bitmap){
        if(placed.size>=24){warn("Apply this group of marks first");return}
        place(Seal1092(art),false)
    }
    private fun place(mark:Seal1092,editing:Boolean){
        pending=mark
        screen(page,"Place mark","Tap or drag on the paper. Pinch to resize. Save to reuse this mark on another scan.")
        page.invalidate()
        row(key("Smaller"){resize(.86f)},key("Larger"){resize(1.16f)},key("↶ 5°"){pending=pending!!.let{it.copy(angle=it.angle-5)};page.invalidate()},
            key("↷ 5°"){pending=pending!!.let{it.copy(angle=it.angle+5)};page.invalidate()})
        row(key("Opacity"){pending=pending!!.let{it.copy(opacity=when(it.opacity){255->190;190->125;else->255})};page.invalidate()},
            key("Reset"){pending=mark;page.invalidate()},key("Save mark"){save(mark.art)})
        row(key("Cancel"){if(editing)placed+=mark;home()},key("Place",true){placed+=pending!!;redo.clear();home()})
    }
    private fun prompt(title:String,confirm:String,action:(String)->Unit){
        val field=EditText(a).apply{isSingleLine=true;hint=title;isSaveEnabled=false;scanField()}
        val d=AlertDialog.Builder(a).setTitle(title).setView(field).setNegativeButton("Cancel",null).setPositiveButton(confirm,null).create()
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        d.float1092()
        d.getButton(-1).setOnClickListener{
            val name=field.text.toString().trim()
            if(name.length !in 1..40)field.error="Enter 1–40 characters"
            else{d.dismiss();action(name)}
        }
    }
    private fun save(art:Bitmap){
        prompt("Name your authorised mark","Save privately"){name->
            task("Saving encrypted mark…",{library.save(name,art)}){warn("Saved on this phone")}
        }
    }
    private fun saved(){
        task("Opening saved marks…",{
            library.list().map{it to runCatching{library.read(it,false).first}.getOrDefault("Unavailable mark")}
        }){files->
            if(files.isEmpty()){warn("Draw or scan ink, then choose Save mark");return@task}
            AlertDialog.Builder(a).setTitle("Saved on this phone").setItems(files.map{it.second}.toTypedArray()){_,i->
                val (file,name)=files[i]
                AlertDialog.Builder(a).setTitle(name).setItems(arrayOf("Use on this page","Delete from phone")){_,n->
                    if(n==0)task("Opening mark…",{requireNotNull(library.read(file,true).second)},::use)
                    else AlertDialog.Builder(a).setTitle("Delete $name?").setNegativeButton("Cancel",null)
                        .setPositiveButton("Delete"){_,_->warn(if(file.delete())"Deleted" else "Could not delete")}.float1092()
                }.float1092()
            }.float1092()
        }
    }
    private fun crop(){
        val boxes=mutableListOf<RectF>()
        screen(ScanArea108(a,photo,boxes,true),"Scan ink","Draw a tight box around your signature or stamp. Keep the surrounding text outside.")
        row(key("Cancel"){home()},key("Extract ink",true){
            val area=boxes.firstOrNull()?.let{RectF(it)}
            if(area==null)warn("Draw a box first")
            else task("Removing paper…",{Seal1092.extract(photo,area)},::use)
        })
    }
    private fun drawInk(){
        val strokes=mutableListOf<Path>()
        var penWidth=4f
        val pad=object:View(a){
            override fun onDraw(c:Canvas){
                c.drawColor(Color.WHITE)
                val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{
                    color=ink;style=Paint.Style.STROKE;strokeWidth=penWidth*resources.displayMetrics.density*.55f
                    strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND
                }
                c.save();c.scale(width/1000f,height/1000f)
                for(path in strokes)c.drawPath(path,p)
                c.restore()
            }
            override fun onTouchEvent(e:MotionEvent):Boolean{
                if(busy || ScanPixels108.busy())return false
                val x=e.x*1000/width;val y=e.y*1000/height
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->if(strokes.size<200)strokes+=Path().apply{moveTo(x,y)} else return false
                    MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->strokes.lastOrNull()?.lineTo(x,y)
                    MotionEvent.ACTION_CANCEL->if(strokes.isNotEmpty())strokes.removeAt(strokes.lastIndex)
                }
                invalidate();return true
            }
        }
        screen(pad,"Draw your signature","Write on the sheet with a finger or stylus. Only the ink is placed.")
        row(key("Blue"){ink=0xff1239ab.toInt();pad.invalidate()},key("Black"){ink=Color.BLACK;pad.invalidate()},
            key("Red"){ink=0xffab0024.toInt();pad.invalidate()},key("Width"){penWidth=when(penWidth){4f->7f;7f->2f;else->4f};pad.invalidate()})
        row(key("Cancel"){home()},key("Undo"){if(strokes.isNotEmpty())strokes.removeAt(strokes.lastIndex);pad.invalidate()},
            key("Clear"){strokes.clear();pad.invalidate()},key("Use ink",true){
                if(strokes.isEmpty() || pad.width<1 || pad.height<1){warn("Draw your signature first");return@key}
                val scale=1000f/max(pad.width,pad.height)
                val bitmap=Bitmap.createBitmap(max(1,(pad.width*scale).toInt()),max(1,(pad.height*scale).toInt()),Bitmap.Config.ARGB_8888)
                val c=Canvas(bitmap);c.scale(scale,scale);pad.draw(c)
                task("Preparing ink…",{try{Seal1092.extract(bitmap,RectF(0f,0f,1f,1f))}finally{bitmap.recycle()}},::use)
            })
    }
    private fun lettering(s:String,border:Boolean):Bitmap{
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=ink;textSize=80f;isFakeBoldText=border}
        if(p.measureText(s)>925)p.textSize*=925/p.measureText(s)
        val out=Bitmap.createBitmap(ceil(p.measureText(s)).toInt()+56,ceil(p.descent()-p.ascent()).toInt()+38,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(out)
        canvas.drawText(s,28f,19f-p.ascent(),p)
        if(border){
            p.style=Paint.Style.STROKE;p.strokeWidth=5f
            canvas.drawRoundRect(4f,4f,out.width-4f,out.height-4f,9f,9f,p)
        }
        return out
    }
    private fun word(title:String,border:Boolean){prompt(title,"Preview"){use(lettering(it,border))}}
    private fun stamp(){
        val names=arrayOf("RECEIVED","REVIEWED","APPROVED","PAID","REJECTED","CONFIDENTIAL","Custom stamp")
        AlertDialog.Builder(a).setTitle("Use only with authority").setItems(names){_,i->
            if(i==names.lastIndex)word("Stamp wording",true)else use(lettering(names[i],true))
        }.float1092()
    }
}
