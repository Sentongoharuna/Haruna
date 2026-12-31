package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.graphics.*
import android.net.Uri
import android.view.*
import android.widget.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executor

internal data class RecentPdf108(val name:String,val page:Int,val count:Int)

internal class ScanShelf108(private val a:Scanner108Activity,private val io:Executor,private val folder:File,
    private val recent:Map<Uri,RecentPdf108>,private val resume:(File)->Unit,private val open:(File,Boolean)->Unit,
    private val pdf:(Uri)->Unit,private val camera:()->Unit,private val pick:()->Unit){
    val root=a.row76(true).apply{setBackgroundColor(base108);pad76(12,8)}
    private val list=ListView(a).apply{divider=null;dividerHeight=a.dp76(9)}
    private val filters=a.row76()
    private val empty=a.type76("No documents yet. Scan a page or import a PDF.",16,cool108).apply{maxLines=4;gravity=Gravity.CENTER}
    private var index=0
    @Volatile var closed=false
    private fun key(s:String,active:Boolean=false,action:()->Unit)=a.type76(s,14,if(active)base108 else Color.WHITE,true).apply{
        gravity=Gravity.CENTER;background=a.shape76(if(active)honey108 else panel108,0,12)
        setOnClickListener{if(!closed)action()}
    }
    private data class Item(val kind:Int,val title:String,val detail:String,val file:File?=null,val uri:Uri?=null)
    private var items=listOf<Item>()
    private val categories=listOf("All","Drafts","Finished","PDFs")
    init{
        val header=a.row76()
        header.add76(a.type76("My scans",24,Color.WHITE,true),0,58,1f)
        header.add76(key("Camera",true,camera),92,44,0f,3)
        root.add76(header);root.add76(filters)
        root.add76(list,-1,0,1f)
        root.add76(empty,-1,0,1f)
        root.add76(key("Import PDF",false,pick),-1,48,0f,4)
        reload()
    }
    private fun reload(){
        io.execute{
            val date=SimpleDateFormat("dd MMM yyyy   ·   HH:mm:ss",Locale.getDefault())
            val drafts=File(folder,"drafts").listFiles().orEmpty().filter{File(it,"ready").isFile}.sortedByDescending{it.lastModified()}
            val scans=folder.listFiles().orEmpty().filter{it.extension=="jpg"}.sortedByDescending{it.name}
            val records=drafts.map{Item(1,"Work in progress",date.format(Date(it.lastModified())),it)}+
                recent.entries.toList().asReversed().map{(uri,d)->Item(3,d.name,"Page ${d.page+1} of ${d.count}   ·   This session",uri=uri)}+
                scans.mapIndexed{i,f->Item(2,"Scan "+(scans.size-i).toString().padStart(2,'0'),date.format(Date(f.lastModified())),f)}
            a.runOnUiThread{if(!closed){items=records;show(index)}}
        }
    }
    private fun show(which:Int){
        index=which
        filters.removeAllViews()
        categories.forEachIndexed{i,name->filters.add76(key(name,i==which){show(i)},0,44,1f,2)}
        val visible=items.filter{it.kind==which || which==0}
        empty.visibility=if(visible.isEmpty())View.VISIBLE else View.GONE
        list.visibility=if(visible.isEmpty())View.GONE else View.VISIBLE
        list.adapter=object:BaseAdapter(){
            override fun getCount()=visible.size
            override fun getItem(pos:Int)=visible[pos]
            override fun getItemId(pos:Int)=pos.toLong()
            override fun getView(pos:Int,reuse:View?,parent:ViewGroup):View{
                val item=visible[pos]
                val card=a.row76().apply{pad76(9);background=a.shape76(0xff12181e.toInt(),0xff303b45.toInt(),16)}
                val f=item.file
                val info=a.row76(true)
                val actions=a.row76()
                fun action(name:String,fn:()->Unit){actions.add76(key(name,false,fn),0,43,1f,2)}
                if(f!=null){
                    val image=ImageView(a).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
                    card.add76(image,78,116,0f,4)
                    val input=if(item.kind==1)File(f,"source") else f
                    image.setOnClickListener{if(item.kind==1)resume(f) else open(f,false)}
                    val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    image.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
                        override fun onViewDetachedFromWindow(v:View){image.tag=null;image.setImageDrawable(null)}
                        override fun onViewAttachedToWindow(v:View){
                            if(closed)return
                            val token=Any();image.tag=token
                            io.execute{
                                if(closed || ScanPixels108.busy())return@execute
                                val b=runCatching{
                                    options.inJustDecodeBounds=true
                                    BitmapFactory.decodeFile(input.path,options)
                                    options.inSampleSize=1
                                    while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize>470)options.inSampleSize*=2
                                    options.inJustDecodeBounds=false
                                    BitmapFactory.decodeFile(input.path,options)
                                }.getOrNull()
                                a.runOnUiThread{if(image.tag===token && !closed)image.setImageBitmap(b) else b?.recycle()}
                            }
                        }
                    })
                    if(item.kind==1){
                        action("Resume"){resume(f)}
                        action("Delete"){
                            AlertDialog.Builder(a).setMessage("Delete this draft and its private source copy?")
                                .setNegativeButton("Keep",null).setPositiveButton("Delete"){_,_->
                                    io.execute{f.deleteRecursively();a.runOnUiThread{if(!closed)reload()}}
                                }.show()
                        }
                    }else{
                        action("Finished"){open(f,false)}
                        if(File(folder,f.nameWithoutExtension+".original").exists())action("Original"){open(f,true)}
                    }
                }else{
                    card.add76(a.type76("PDF",18,honey108,true).apply{gravity=Gravity.CENTER},78,116,0f,4)
                    action("Continue reading"){pdf(requireNotNull(item.uri))}
                }
                info.add76(a.type76(item.title,17,Color.WHITE,true).apply{setOnClickListener{if(f==null)pdf(requireNotNull(item.uri)) else if(item.kind==1)resume(f) else open(f,false)}},-1,35)
                info.add76(a.type76(item.detail,13,cool108),-1,32)
                info.add76(actions);card.add76(info,0,-2,1f)
                return card
            }
        }
    }
}
