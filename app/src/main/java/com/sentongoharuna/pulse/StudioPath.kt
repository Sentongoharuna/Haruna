package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import kotlin.math.roundToInt

/** A branch for each camera and inspector, with the actual destination alongside its routing option. */
internal object StudioPath {
    fun show(a:Activity,bank:CameraSwitches,changed:()->Unit) {
        val page=bank.page
        val p=WorkflowSetup.prefs(a)
        val slot="path.tool.$page"
        val d=a.resources.displayMetrics.density
        fun px(n:Int)=(d*n).roundToInt()
        val body=WorkflowSetup.column(a)
        val desk=WorkflowSetup.button(a,"Shot desk   ·   assign a tool to each step","path_plan") {}
        desk.studioMark("workflow",InterfaceSkin.active(a).accent)
        body.addView(desk)
        body.addView(WorkflowSetup.button(a,"Picture ${Studio41.stage}   /   Looks to Review","path_picture31"){
            a.startActivity(ModeManager.intent(a,page,ShootMode.VIDEO).putExtra("picture31",true))
        })
        body.addView(WorkflowSetup.button(a,"3D picture controls   /   "+IslandDesk.name(page),"path_picture23"){
            a.startActivity(ModeManager.intent(a,page,ShootMode.VIDEO).putExtra("picture23",true))
        })
        body.addView(WorkflowSetup.button(a,"Choose camera layout","path_layout23"){CameraLayout21.dialog(a,changed)})
        body.addView(WorkflowSetup.button(a,"Camera Island   /   Clarity path","path_island15"){IslandDesk.open(a,page,2)})
        body.addView(WorkflowSetup.button(a,"Live island   /   Home to Review","path_live17"){IslandDesk.open(a,page,4)})
        val chooser=StudioTileGrid(a,125,3)
        body.addView(chooser)
        val chain=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
        body.addView(chain)
        val tabs=mutableListOf<Button>()
        fun render(g:CameraSwitches.Group) {
            chain.removeAllViews()
            tabs.forEachIndexed { i,t -> t.isSelected=bank.groups[i]==g }
            val prefix="path.$page.${g.key}."
            val rail=LinearLayout(a).apply { gravity=Gravity.CENTER }
            val stops=mutableListOf<Button>()
            fun select(number:Int) {
                p.edit().putInt(prefix+"stage",number).apply()
                stops.forEachIndexed { index,b -> b.isSelected=index+1==number }
            }
            chain.addView(rail,LinearLayout.LayoutParams(-1,-2).apply { topMargin=px(8) })

            fun flag(id:String,label:String,default:Boolean)=CameraSwitches.Option(id,label,
                { p.getBoolean(prefix+id,default) }, { p.edit().putBoolean(prefix+id,it).apply() })
            val launch=flag("launch","Open this tool on entry",false)
            val restrict=flag("restrict","Only this camera’s takes",true)
            val edit=flag("edit","Open Editor before delivery",false)
            fun step(number:Int,label:String,option:CameraSwitches.Option,subtitle:()->String,action:()->Unit) {
                val row=LinearLayout(a).apply { gravity=Gravity.CENTER_VERTICAL }
                val mark=object:View(a){
                    val ink=Paint(Paint.ANTI_ALIAS_FLAG)
                    override fun onDraw(canvas:Canvas) {
                        val x=width*.5f
                        val y=height*.5f
                        ink.color=InterfaceSkin.active(a).stage(label)
                        ink.strokeWidth=1.6f*d
                        ink.alpha=118
                        if(number>1) canvas.drawLine(x,0f,x,y-10*d,ink)
                        if(number<5) canvas.drawLine(x,y+10*d,x,height.toFloat(),ink)
                        ink.alpha=255
                        ink.style=Paint.Style.STROKE
                        canvas.drawCircle(x,y,10*d,ink)
                        ink.style=Paint.Style.FILL
                        ink.textAlign=Paint.Align.CENTER
                        ink.textSize=12*d
                        canvas.drawText(number.toString(),x,y+4*d,ink)
                    }
                }
                row.addView(mark,LinearLayout.LayoutParams(px(32),-1))
                val content=LinearLayout(a).apply {
                    orientation=LinearLayout.VERTICAL;setPadding(0,px(5),0,px(5))
                }
                val route=WorkflowSetup.button(a,label,"path_open_$number") { select(number);action() }
                val jump=WorkflowSetup.button(a,number.toString().padStart(2,'0'),"path_jump_$number") {
                    select(number)
                    row.requestRectangleOnScreen(android.graphics.Rect(0,0,row.width,row.height),false)
                    route.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED)
                }.apply {
                    contentDescription="Go to $label options"
                    setPadding(0,0,0,0)
                    setTextColor(InterfaceSkin.active(a).stage(label))
                    minHeight=px(48)
                    isSelected=p.getInt(prefix+"stage",1)==number
                    StudioCardStyle.bind(this,StudioCardStyle.Role.ROUTE,InterfaceSkin.active(a).stage(label))
                }
                stops+=jump
                rail.addView(jump,LinearLayout.LayoutParams(0,-2,1f).apply { if(number>1)marginStart=px(4) })
                fun sync() {
                    WorkflowMenuStyle.label(route,label,subtitle())
                    route.contentDescription=label+" · "+subtitle()
                }
                sync()
                content.addView(route)
                WorkflowSetup.toggle(a,content,option.label,"path_switch_$number",option.read) {
                    select(number)
                    option.write(it)
                    sync()
                    changed()
                }
                row.addView(content,LinearLayout.LayoutParams(0,-2,1f))
                chain.addView(row)
            }
            step(1,"Prepare",g.options.first(),{g.title+" settings"}) {
                bank.show(a,g.key) { render(g);changed() }
            }
            step(2,"Shoot",launch,{if(launch.read()) g.title else studioName(page)+" camera"}) {
                DevelopUgandaModeProfiles.rememberSelected(a,page)
                if(launch.read()) bank.openTool(a,g.key)
                else a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(page).destination))
            }
            step(3,"Direct",g.options[1],{"Inspect with "+g.title}) { bank.openTool(a,g.key) }
            step(4,"Review",restrict,{if(restrict.read()) studioName(page)+" videos" else "All videos"}) {
                bank.review(a,g.key,if(restrict.read()) page else null)
            }
            step(5,"Deliver",edit,{if(edit.read()) "Editor" else "Delivery queue"}) {
                if(edit.read()) a.startActivity(Intent(a,DevelopUgandaEditorActivity::class.java))
                else a.startActivity(Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))
            }
        }
        for(group in bank.groups) {
            val b=WorkflowSetup.button(a,group.title,"path_tab_"+group.key) {
                p.edit().putString(slot,group.key).apply()
                render(group)
            }
            tabs.add(b)
            chooser.addView(b)
        }
        fun selected()=bank.groups.firstOrNull { it.key==p.getString(slot,null) } ?: bank.groups.first()
        desk.setOnClickListener {
            WorkflowTouch.action(it)
            ShotDesk(a,bank) { render(selected());changed() }.show(false)
        }
        render(selected())
        body.addView(WorkflowSetup.button(a,"Add this camera’s path to My workflow","path_add") {
            OperatorWorkflow.add(a,"path.$page")
            Toast.makeText(a,"Shot path added",Toast.LENGTH_SHORT).show()
        })
        WorkflowSetup.sheet(a,studioName(page)+" shot path",body)
    }
}
