package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.*
import android.webkit.WebView
import android.widget.*
import androidx.core.view.doOnLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import kotlin.math.abs
import kotlin.math.roundToInt

internal object LiveCoach {
    internal const val badgeTag="du.live.coach"
    private const val guideTag="du.coach.guide"
    private val theme get() = DevelopUgandaFivemods8Theme
    internal data class Item(val title:String,val detail:String,val bounds:Rect,val action:Boolean,val target:View?=null)
    private fun dp(c:Context,n:Int)=(n*c.resources.displayMetrics.density).roundToInt()
    internal fun surface() = DevelopUgandaBroadcastPresentation.workflowPanel(theme.surfaceRaised)
    private fun owner(c:Context?):Activity? {
        var current=c
        repeat(12){if(current is Activity)return current as Activity
            current=(current as? android.content.ContextWrapper)?.baseContext ?:return null}
        return null
    }

    fun attach(a:Activity){
        val root=a.window.decorView as? FrameLayout ?:return
        attachWindow(a,root)
        root.postDelayed({
            if(root.isAttachedToWindow&&root.hasWindowFocus()&&!a.isFinishing&&!a.isDestroyed)attachWindow(a,root)
        },750)
    }
    fun attachDialogTitle(window: Window) {
        val root = window.decorView as? FrameLayout ?: return
        val activity = owner(window.context) ?: return
        Steps952.register(root)
        root.doOnLayout {
            val title = root.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)
                ?: root.findViewById<TextView>(root.resources.getIdentifier("alertTitle", "id", "android"))
            if (root.isAttachedToWindow) attachWindow(activity, root)
        }
    }
    private fun scan(a:Activity){
        if(Build.VERSION.SDK_INT<29 || a.isFinishing || a.isDestroyed || a.isFinishing)return
        val main=a.window.decorView
        for(v in android.view.inspector.WindowInspector.getGlobalWindowViews()){
            if(v !is FrameLayout || v===main || v.javaClass!=main.javaClass || !v.isAttachedToWindow || !v.hasWindowFocus())continue
            if(v.findViewWithTag<View>(guideTag)!=null || v.findViewWithTag<View>("guide87")!=null)continue
            val host=owner(v.findViewById<View>(android.R.id.content)?.getChildAtContext() ?: v.context)
            val token=(v.layoutParams as? WindowManager.LayoutParams)?.token
            if(host===a || token!=null && (token==main.windowToken || token==(main.layoutParams as? WindowManager.LayoutParams)?.token))attachWindow(a,v)
        }
    }
    private fun View.getChildAtContext():Context = (this as? ViewGroup)?.let {if(it.childCount>0)it.getChildAt(0).context else null} ?:context

    private val observedWindows = java.util.WeakHashMap<FrameLayout, Boolean>()

    fun addHelp(activity: Activity, row: LinearLayout) {
        val root = activity.window.decorView as FrameLayout
        val help = badge(activity, root)
        help.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                // Field Monitor can finish loading its header during the first
                // decor traversal. Removing a sibling while Android iterates
                // that child array can crash dispatchAttachedToWindow.
                root.post {
                    if (!v.isAttachedToWindow || v.rootView !== root.rootView) return@post
                    for (i in root.childCount - 1 downTo 0) {
                        if (root.getChildAt(i).tag == badgeTag) root.removeViewAt(i)
                    }
                }
                observeWindow(activity, root)
            }
            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        row.addView(help, LinearLayout.LayoutParams(dp(activity, 48), dp(activity, 48)))
    }

    private fun badge(a: Activity, root: FrameLayout, bind:Boolean=true): TextView =
        TextView(a).apply {
            WorkflowTouch.bind(this, WorkflowTouch.Group.COACH)
            tag=badgeTag;text="?";contentDescription="Live Coach ready · explain controls or start a guide"
            gravity=Gravity.CENTER;textSize=15f;setTextColor(theme.content);typeface=android.graphics.Typeface.DEFAULT_BOLD
            val pad=dp(a,8)
            val cameraSurface = CameraPreviewStyle.cameraContext(a)
            val badgeOutline = if (cameraSurface) CameraPreviewStyle.accent(a).let { CameraPreviewStyle.outline(it, it) }
                else DevelopUgandaBroadcastPresentation.workflowPanel(theme.surfaceRaised, theme.accent)
            background=android.graphics.drawable.InsetDrawable(badgeOutline,pad,pad,pad,pad)
            if (cameraSurface) CameraPreviewStyle.readable(this)
            if(Build.VERSION.SDK_INT>=26) tooltipText="Live Coach"
            setPadding(0,0,0,0);isFocusable=true
            setOnClickListener { open(a,root) }
            if(bind)Beacon95.wire(a,root,this,false)
        }

    /** These full-screen dialogs have their own title rows, outside the scrolling controls. */
    fun placeInHeader(a: Activity, window: Window?, row: LinearLayout) {
        val root = window?.decorView as? FrameLayout ?: return
        if (root.findViewWithTag<View>(badgeTag) != null) return
        row.addView(badge(a, root), LinearLayout.LayoutParams(dp(a,48),dp(a,48)))
    }

    fun attachWindow(a:Activity,root:FrameLayout){
        if(a is DuRing76 || a is Incoming91 || a.isDestroyed || a.isFinishing)return
        if(root!==a.window.decorView)Controls952.install(a,root)
        if(root===a.window.decorView && root.findViewWithTag<View>(Beacon95.tag)==null && a is DevelopUgandaCameraActivity){
            root.findViewWithTag<View>(badgeTag)?.tag=Beacon95.tag
        }
        observeWindow(a,root)
        if(listOf("guide87","coach95.panel",guideTag,Beacon95.tag,badgeTag).any{root.findViewWithTag<View>(it)!=null})return
        if(Guidance95.privatePage(a)&&root.findViewWithTag<View>("help87")!=null)return
        val badge=badge(a,root,false)
        if(a is DevelopUgandaCameraActivity && root===a.window.decorView)badge.tag=Beacon95.tag
        val camera=CameraPreviewStyle.cameraContext(a) && root===a.window.decorView
        val lp=FrameLayout.LayoutParams(dp(a,48),dp(a,48),(if(camera) Gravity.CENTER_VERTICAL else Gravity.BOTTOM) or Gravity.START)
        val main=root===a.window.decorView
        fun margins(){
            val inset=if(main)ViewCompat.getRootWindowInsets(root)?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()) else null
            lp.leftMargin=dp(a,6)+(inset?.left ?:0);lp.bottomMargin=dp(a,6)+(inset?.bottom ?:0)
            badge.layoutParams=lp
        }
        // A dialog's button bar belongs to the dialog. Put Help beside its title in normal layout.
        val title = if (main) null else root.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)
            ?: root.findViewById<TextView>(root.resources.getIdentifier("alertTitle","id","android"))
        val titleRow = (title?.parent as? LinearLayout)?.takeIf { it.orientation == LinearLayout.HORIZONTAL && it.isShown }
        if (title != null && titleRow != null) {
            val titleParams = title.layoutParams as LinearLayout.LayoutParams
            titleParams.width = 0
            titleParams.weight = 1f
            title.layoutParams = titleParams
            titleRow.gravity = Gravity.CENTER_VERTICAL
            titleRow.addView(badge, LinearLayout.LayoutParams(dp(a,48),dp(a,48)))
        } else {
            root.addView(badge,lp)
            root.post{if(badge.parent===root)margins()}
        }
        Beacon95.wire(a,root,badge,titleRow==null)
    }

    private fun observeWindow(a: Activity, root: FrameLayout) {
        if (observedWindows.put(root, true) != null) return
        val focus=ViewTreeObserver.OnWindowFocusChangeListener { focused->
            if(focused && root===a.window.decorView && root.isAttachedToWindow && !a.isDestroyed && !a.isFinishing)attachWindow(a,root)
            if(!focused){ root.post{scan(a)};root.postDelayed({scan(a)},160);root.postDelayed({if(!root.hasWindowFocus())scan(a)},550) }
        }
        root.viewTreeObserver.addOnWindowFocusChangeListener(focus)
        root.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){}
            override fun onViewDetachedFromWindow(v:View){
                observedWindows.remove(root)
                if(root.viewTreeObserver.isAlive)root.viewTreeObserver.removeOnWindowFocusChangeListener(focus)
                root.removeOnAttachStateChangeListener(this)
            }
        })
    }

    private fun idLabel(v:View):String = if(v.id==View.NO_ID)"" else runCatching{v.resources.getResourceEntryName(v.id)
        .replace('_',' ').replace(Regex("([a-z])([A-Z])"),"$1 $2")}.getOrDefault("")
    private fun label(v:View):String {
        val bound=v.contentDescription?.toString()?.trim().orEmpty()
        if(bound.isNotEmpty())return bound.take(160)
        Cards17.slot(v)?.let{return it.title}
        if(v is EditText)return v.hint?.toString()?.take(120) ?: "Text field"
        if(v is TextView && v.text.isNotBlank())return v.text.toString().trim().take(160)
        if(v is ViewGroup && v.isClickable){
            for(i in 0 until minOf(8,v.childCount)){val c=v.getChildAt(i);if(c is TextView && c !is EditText && c.text.isNotBlank())return c.text.toString().take(120)}
        }
        if(v is SeekBar || v is Spinner){
            val p=v.parent as? ViewGroup
            val sibling=p?.let{ val i=it.indexOfChild(v);if(i>0)it.getChildAt(i-1) as? TextView else null }
            if(sibling!=null && sibling !is EditText && sibling.text.isNotBlank())return sibling.text.toString().take(120)
        }
        val id=idLabel(v)
        if(id.isNotBlank())return id
        return when(v){is SeekBar->"Adjustment slider";is Spinner->"Options";is ImageButton->"Icon button";is WebView->"Interactive viewer"
            else->v.javaClass.simpleName.removePrefix("DevelopUganda").replace(Regex("([a-z])([A-Z])"),"$1 $2").removeSuffix(" View").trim()}
    }
    private fun helper(v:View,title:String,action:Boolean):String {
        val settingsHelp = generateSequence(v) { it.parent as? View }
            .mapNotNull { it.getTag(R.id.du_coach_help) as? String }.firstOrNull()
        val authored = settingsHelp ?: Atlas953.explain(v) ?: Steps952.describe(v,title) ?: LiveCoachCopy.authored(title) ?: Session951.describe(v,title).ifBlank{null}
        val state=when(v){is CompoundButton->if(v.isChecked)" Currently on." else " Currently off.";is SeekBar->" Current position ${v.progress} of ${v.max}."
            is Spinner->v.selectedItem?.toString()?.let{" Current choice: $it."}.orEmpty();else->""}
        val explanation=authored ?: when(v){
            is SeekBar->"Drag the slider to adjust $title. Check the value as you move it."
            is CompoundButton->"Tap to switch $title on or off."
            is Spinner->"Tap to see the available choices for $title."
            is EditText->"Tap the field to enter or edit ${title.lowercase()}."
            is ProgressBar->"Shows progress while this operation is running."
            else->when{
                title.startsWith("Open ",true)->"Opens ${title.drop(5)}. Use Back to return to this screen."
                title.equals("Cancel",true)->"Close this prompt and discard the pending choice."
                title.equals("Done",true)->"Close this panel and return to the previous screen."
                v is WebView->"Use the viewer controls to edit the scene. Tap a labelled control in the guide for its purpose."
                !action->"This is a readout on the current screen. Its displayed text is “$title”."
                else->"Select “$title” on this screen. Close the guide to use the control."
            }
        }
        val activity=owner(v.context)
        val blockedRecording=activity is Cinema94 && activity.rig.rolling && v is LinearLayout && (v.tag as? String)?.startsWith("cine94.")==true
        val reason=if(blockedRecording)" Recording settings are locked until you stop and save the take." else if(v.isEnabled)"" else (Atlas953.blocker(v,activity)?:Steps952.disabled(v,activity))?.let{" "+it} ?: when{
            v.tag=="next87"->" Complete the current step first."
            title.equals("Back",true)->" Already at the first step."
            title.contains("record",true)->" Check the camera stream, thermal state and microphone permissions under Check."
            title.contains("tint",true)||title.contains("kelvin",true)->" This setting needs manual gain support and manual white balance."
            else->" Unavailable. Check the parent switch, permissions and selected format."
        }
        val usage=if(v.isEnabled)(v.getTag(R.id.du_requirement953) as? String)?.let{" Availability • "+it}.orEmpty() else ""
        return explanation+state+Atlas953.state(v)+reason+usage
    }
    /** Search the topmost visible branch only. Reading every on-screen control on a camera touch
     * would waste a frame and could include unrelated content. */
    internal fun hit994(root:View,x:Int,y:Int):Item?{
        val origin=IntArray(2);root.getLocationOnScreen(origin)
        fun visit(v:View):Item?{
            if(!v.isShown||v.alpha<=.02f||v.tag==TouchCoach994.TAG||v.tag==badgeTag||
                v.tag==Beacon95.tag||v.tag==guideTag||v is EditText||v is WebView)return null
            val r=Rect()
            if(!v.getGlobalVisibleRect(r))return null
            r.offset(origin[0],origin[1]);if(!r.contains(x,y))return null
            var labelChild:Item?=null
            if(v is ViewGroup){
                for(i in v.childCount-1 downTo 0){
                    val hit=visit(v.getChildAt(i))?:continue
                    if(hit.action)return hit
                    labelChild=hit
                    break
                }
            }
            val action=v.isClickable||v.isLongClickable||v is SeekBar||v is Spinner||
                v is Ring993||v.parent is AdapterView<*>||v !is ViewGroup&&v.javaClass.name.startsWith("com.sentongoharuna.")
            if(!action&&labelChild!=null)return labelChild
            if(!action&&v !is TextView)return null
            val text=label(v).ifBlank{labelChild?.title?:return null}
            return Item(text,helper(v,text,action),r,action,v)
        }
        return visit(root)
    }
    internal fun items(root:View):List<Item> {
        val list=mutableListOf<Item>()
        val rootXY=IntArray(2);root.getLocationOnScreen(rootXY)
        fun visit(v:View){
            if(v.tag==TouchCoach994.TAG || !v.isShown || v.alpha<=.02f || v.tag==badgeTag || v.tag==Beacon95.tag || v.tag==guideTag)return
            val rect=Rect()
            if(!v.getGlobalVisibleRect(rect) || rect.isEmpty)return
            val action=v is ScrollView || v is HorizontalScrollView || v is AbsListView || v is android.widget.RatingBar || v.isClickable || v.hasOnClickListeners() || v.isLongClickable || v is RadioGroup || v is NumberPicker || v is android.widget.CheckedTextView || v is SeekBar || v is Spinner || v is EditText || v is WebView || (v.parent as? AdapterView<*>)!=null
            val custom=v !is ViewGroup && v.javaClass.name.startsWith("com.sentongoharuna")
            if(action || custom || v is TextView && v.text.isNotBlank() || v is ProgressBar){
                val title=label(v).ifBlank{
                    if(v is EditText)"Input field" else if(action)idLabel(v).ifBlank{v.javaClass.simpleName} else ""
                }
                if(title.isNotBlank()){rect.offset(rootXY[0],rootXY[1]);list.add(Item(title,helper(v,title,action),rect,action || custom,v))}
            }
            if(v is ViewGroup) for(i in 0 until v.childCount)visit(v.getChildAt(i))
        }
        visit(root)
        return list.distinctBy {it.title to it.bounds}.sortedWith(compareBy({it.bounds.top},{it.bounds.left}))
    }
    internal fun open(a:Activity,root:ViewGroup){
        if(Guidance95.privatePage(a))return a.notice20("Use the lessons here to keep personal details private")
        val all=items(root).toMutableList()
        fun web(v:View):WebView?{
            if(v is WebView && v.isShown && v.url?.let{it.startsWith("https://scene.invalid/") || it.startsWith("https://reframe.invalid/")}==true)return v
            if(v is ViewGroup)for(i in 0 until v.childCount)web(v.getChildAt(i))?.let{return it}
            return null
        }
        val w=web(root)
        if(w==null){show(a,all);return}
        w.evaluateJavascript("""(function(){return Array.from(document.querySelectorAll('button,input,select,[role="button"]')).map(e=>{let r=e.getBoundingClientRect();return [e.getAttribute('aria-label')||e.title||e.innerText||e.id,r.left/innerWidth,r.top/innerHeight,r.right/innerWidth,r.bottom/innerHeight]}).filter(a=>a[0]&&a[3]>a[1]&&a[4]>a[2]&&a[2]<1&&a[4]>0)})()"""){raw->
            if(a.isDestroyed || a.isFinishing)return@evaluateJavascript
            runCatching{
                val rows=JSONArray(raw);val xy=IntArray(2);w.getLocationOnScreen(xy)
                for(i in 0 until rows.length()){val row=rows.getJSONArray(i);val name=row.getString(0).take(120)
                    fun x(n:Int)=xy[0]+(w.width*row.getDouble(n).coerceIn(0.0,1.0)).roundToInt()
                    fun y(n:Int)=xy[1]+(w.height*row.getDouble(n).coerceIn(0.0,1.0)).roundToInt()
                    all.add(Item(name,LiveCoachCopy.authored(name) ?: "Select $name in the viewer to use this tool.",Rect(x(1),y(2),x(3),y(4)),true))}
            }
            show(a,all)
        }
    }

    private fun show(a:Activity,all:List<Item>){
        if(a.isFinishing || a.isDestroyed)return
        val dialog=Dialog(a)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val host=FrameLayout(a).apply{tag=guideTag}
        val controls=all.filter{it.action}.ifEmpty{all}
        var practice=-1;var index=-1;var current:Item?=null
        val highlight=object:View(a){
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas:Canvas){
                canvas.drawColor(0x22000000)
                val item=current?:return
                val xy=IntArray(2);getLocationOnScreen(xy)
                val r=android.graphics.RectF(item.bounds);r.offset(-xy[0].toFloat(),-xy[1].toFloat())
                paint.color=theme.accent;paint.style=Paint.Style.STROKE;paint.strokeWidth=dp(a,3).toFloat()
                canvas.drawRoundRect(r,dp(a,10).toFloat(),dp(a,10).toFloat(),paint)
                val direction=if(r.top>dp(a,66))-1f else 1f
                val y=if(direction<0)r.top else r.bottom
                val x=r.centerX()
                val move=Island89.motion(a) && !LensGlass16.mix(a).steady
                val gap=dp(a,9)+(if(move)dp(a,4)*kotlin.math.sin(android.os.SystemClock.uptimeMillis()/190.0).toFloat() else 0f)
                val tip=y+direction*gap
                paint.strokeCap=Paint.Cap.ROUND
                canvas.drawLine(x,tip,x,tip+direction*dp(a,28),paint)
                for(d in listOf(-1,1))canvas.drawLine(x,tip,x+d*dp(a,8),tip+direction*dp(a,10),paint)
                if(move&&isShown)postInvalidateDelayed(60)
            }
        }
        host.addView(highlight,FrameLayout.LayoutParams(-1,-1))
        val card=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL
            background=DevelopUgandaBroadcastPresentation.workflowPanel(edge=theme.accent)
            val pad=theme.spacingUnitPx
            setPadding(pad,pad,pad,pad);isClickable=true}
        val scroll=ScrollView(a).apply{addView(card);isFillViewport=false}
        val lp=FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.START).apply{setMargins(dp(a,12),dp(a,12),dp(a,12),dp(a,12))}
        host.addView(scroll,lp)
        host.addOnLayoutChangeListener { _,left,_,right,_,_,_,_,_ ->
            val width=minOf(dp(a,330),right-left-lp.leftMargin-lp.rightMargin)
            if(width>0 && lp.width!=width){lp.width=width;scroll.layoutParams=lp}
        }
        val heading=TextView(a).apply {
            tag="coach_heading"; WorkflowMenuStyle.heading(this)
        }
        val detail=TextView(a).apply {
            WorkflowMenuStyle.description(this); background=surface()
            val pad=theme.spacingUnitPx;setPadding(pad,pad,pad,pad)
        }
        card.addView(heading)
        card.addView(detail,LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,theme.spacingUnitPx/2,0,theme.spacingUnitPx) })
        val row=LinearLayout(a);card.addView(row)
        fun button(label:String,run:()->Unit)=Button(a, null, android.R.attr.borderlessButtonStyle).apply{text=label
            DevelopUgandaBroadcastPresentation.workflowAction(this, primary=label=="Guide")
            WorkflowTouch.bind(this, WorkflowTouch.Group.COACH)
            minWidth=0;minimumWidth=0;setOnClickListener{run()}
            row.addView(this,LinearLayout.LayoutParams(0,dp(a,48),1f).apply{marginEnd=dp(a,3)})}
        fun update(item:Item?){
            current=item
            heading.text=item?.title ?: "Live Coach"
            detail.text=item?.detail ?: "Tap a control to see what it does."
            val xy=IntArray(2);host.getLocationOnScreen(xy)
            lp.gravity=(if(item!=null && item.bounds.centerY()-xy[1]>host.height/2)Gravity.TOP else Gravity.BOTTOM) or Gravity.START
            scroll.layoutParams=lp;scroll.scrollTo(0,0);highlight.invalidate()
            heading.announceForAccessibility(heading.text.toString()+". "+detail.text)
        }
        fun previous(){practice=-1;if(index>0){index--;update(controls[index])}else{index=-1;update(null)}}
        val next=button("Tour"){practice=-1;if(controls.isNotEmpty()){index=(index+1)%controls.size;update(controls[index])}}
        val guide = button("Guide") {
                val target = current?.target
                if (a is DevelopUgandaEditorActivity && current == null) {
                    dialog.dismiss()
                    a.startTrackingGuide()
                } else if (target != null && target.isAttachedToWindow && target.isEnabled) {
                    dialog.dismiss()
                    val outline = GradientDrawable().apply {
                        setColor(Color.TRANSPARENT)
                        setStroke(dp(a,3), Color.WHITE)
                        cornerRadius = dp(a,8).toFloat()
                        setBounds(0,0,target.width,target.height)
                    }
                    target.overlay.add(outline)
                    target.postDelayed({ target.overlay.remove(outline) }, 5000)
                    target.announceForAccessibility("Ready. ${current?.title}")
                } else if(target!=null&&target.isAttachedToWindow&&!target.isEnabled){
                    dialog.dismiss();Atlas953.guide(a,target)
                } else if (controls.isNotEmpty()) {
                    index = controls.indexOfFirst { it.target != null && it.target.isEnabled }.coerceAtLeast(0)
                    update(controls[index])
                }
        }
        guide.contentDescription = if (a is DevelopUgandaEditorActivity) a.trackingGuideLabel() else "Guide me to a control"
        fun tools(){
            practice=-1
            val catalog=all.distinctBy{it.title}
            if(catalog.isNotEmpty()){
                val picker=android.app.AlertDialog.Builder(a).setTitle("Tools and readouts on this screen").setItems(catalog.map{it.title}.toTypedArray()){_,n->
                    index=controls.indexOf(catalog[n]);update(catalog[n])
                }.create()
                DevelopUgandaDialogStyler.show(picker);picker.window?.decorView?.tag=guideTag
            }
        }
        val moreOptions = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        fun extraAction(title: String, action: () -> Unit) {
            val item = Button(a).apply {
                text = title
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                WorkflowTouch.bind(this, WorkflowTouch.Group.COACH)
                setOnClickListener { moreOptions.visibility = View.GONE; action() }
            }
            moreOptions.addView(item, LinearLayout.LayoutParams(-1, -2).apply { topMargin = theme.spacingUnitPx / 2 })
        }
        val targets=controls.filter{it.target?.isEnabled==true && it.target !is ScrollView && it.target !is HorizontalScrollView && it.target !is EditText && it.title.isNotBlank()}.distinctBy{it.title}.take(6)
        fun askForTarget(){
            val want=targets.getOrNull(practice)
            if(want==null){
                practice=-1;update(null);detail.text="Practice complete. No control was changed."
                return
            }
            update(want)
            heading.text="Find "+want.title+"    "+(practice+1)+" / "+targets.size
            detail.text="Tap the highlighted control in this practice view. "+want.detail
        }
        if(targets.isNotEmpty())extraAction("Practise these controls"){
            practice=0;askForTarget()
        }
        extraAction("Ask Live Coach"){dialog.dismiss();Coach87.open(a,"Camera")}
        extraAction("Previous step", ::previous)
        extraAction("Tools on this screen", ::tools)
        card.addView(moreOptions)
        button("More") {
            moreOptions.visibility = if (moreOptions.isShown) View.GONE else View.VISIBLE
        }
        button("Done"){dialog.dismiss()}
        highlight.setOnTouchListener{_,e->
            if(e.actionMasked==MotionEvent.ACTION_UP){
                val wanted=targets.getOrNull(practice)
                if(wanted!=null){
                    if(wanted.bounds.contains(e.rawX.toInt(),e.rawY.toInt())){
                        practice++;askForTarget()
                    }else{
                        val found=targets.firstOrNull{it.bounds.contains(e.rawX.toInt(),e.rawY.toInt())}
                        update(wanted)
                        detail.text=(found?.let{"You tapped "+it.title+". "+it.detail}?: "That tap was outside the target.")+"\nTry "+wanted.title+". "+wanted.detail
                    }
                    return@setOnTouchListener true
                }
                val matches=all.filter{it.bounds.contains(e.rawX.toInt(),e.rawY.toInt())}
                val item=matches.minWithOrNull(compareBy<Item>({it.bounds.width().toLong()*it.bounds.height()},{if(it.action)0 else 1}))
                if(item!=null){index=controls.indexOf(item);update(item)}
                else if(current!=null)update(null)
            }
            true
        }
        heading.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_-> next.text=if(current==null)"Tour" else "Next";guide.text=if(current==null)"Guide" else "Show"}
        dialog.setContentView(host)
        dialog.window?.apply{setBackgroundDrawableResource(android.R.color.transparent);clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)}
        val launcher = a.window.decorView.findViewWithTag<View>(badgeTag) ?: a.window.decorView.findViewWithTag<View>(Beacon95.tag)
        dialog.setOnDismissListener { launcher?.visibility=View.VISIBLE }
        dialog.show();launcher?.visibility=View.INVISIBLE;dialog.window?.setLayout(-1,-1)
        update(null)
    }
}
