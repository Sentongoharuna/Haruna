package com.sentongoharuna.pulse

import android.content.Context
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Each mode stays visible. Wider text produces fewer columns, including at large font scales. */
internal class StudioModeGrid(context: Context) : ViewGroup(context) {
    private val gap get() = (4 * resources.displayMetrics.density).roundToInt()
    private var columns = 1
    private var rowHeight = 0

    private val active=ArrayList<Int>()
    private fun cell(i:Int,available:Int):Pair<Int,Int>{
        val n=minOf(columns,active.size-i/columns*columns)
        val col=if(layoutDirection==LAYOUT_DIRECTION_RTL)n-1-i%columns else i%columns
        val x=paddingLeft+(available+gap)*col/n
        val end=paddingLeft+(available+gap)*(col+1)/n-gap
        return x to maxOf(x+1,end)
    }
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width=MeasureSpec.getSize(widthSpec)
        val available=(width-paddingLeft-paddingRight).coerceAtLeast(1)
        val minimum=DevelopUgandaFivemods8Theme.touchMinimumPx
        var preferred=minimum
        active.clear()
        for(i in 0 until childCount){
            val item=getChildAt(i) as Button
            if(item.visibility==GONE)continue
            active.add(i)
            preferred=maxOf(preferred,ceil(item.paint.measureText(item.text.toString())).toInt()+item.paddingLeft+item.paddingRight+gap)
        }
        val capacity=((available+gap)/(preferred+gap)).coerceIn(1,maxOf(1,active.size))
        val rows=(active.size+capacity-1)/capacity
        columns=((active.size+maxOf(1,rows)-1)/maxOf(1,rows)).coerceAtLeast(1)
        rowHeight=minimum
        active.forEachIndexed{i,index->
            val (x,end)=cell(i,available)
            val item=getChildAt(index)
            item.measure(MeasureSpec.makeMeasureSpec(end-x,MeasureSpec.EXACTLY),MeasureSpec.UNSPECIFIED)
            rowHeight=maxOf(rowHeight,item.measuredHeight)
        }
        for(index in active){
            val item=getChildAt(index)
            item.measure(MeasureSpec.makeMeasureSpec(item.measuredWidth,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(rowHeight,MeasureSpec.EXACTLY))
        }
        setMeasuredDimension(width,resolveSize(paddingTop+rows*rowHeight+maxOf(0,rows-1)*gap+paddingBottom,heightSpec))
    }
    override fun onLayout(changed:Boolean,l:Int,t:Int,r:Int,b:Int){
        val available=(width-paddingLeft-paddingRight).coerceAtLeast(1)
        active.forEachIndexed{i,index->
            val (x,end)=cell(i,available)
            val top=paddingTop+(i/columns)*(rowHeight+gap)
            getChildAt(index).layout(x,top,end,top+rowHeight)
        }
    }

    override fun generateDefaultLayoutParams() = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
}

/** Uses the actual card width, including when a hinge puts the card in the smaller pane. */
internal class StudioHomePanes(context: Context) : LinearLayout(context) {
    private var split: Boolean? = null
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val density = resources.displayMetrics.density
        val skin=InterfaceSkin.active(context)
        val wide = skin.layout!="Stacked" && MeasureSpec.getSize(widthSpec) / density >= 620 * maxOf(1f, resources.configuration.fontScale,skin.size/100f)
        if (wide != split) {
            split = wide
            orientation = if (wide) HORIZONTAL else VERTICAL
            for (i in 0 until childCount) {
                getChildAt(i).layoutParams = LayoutParams(if (wide) 0 else LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT, if (wide) {
                        val share=skin.n("split",50,44,56)
                        (if(i==0) share else 100-share)/50f
                    } else 0f).apply {
                    if (i > 0 && wide) marginStart = (18 * density).roundToInt()
                    if (i > 0 && !wide) topMargin = (8 * density).roundToInt()
                }
            }
        }
        super.onMeasure(widthSpec, heightSpec)
        if(wide)for(i in 0 until childCount){
            val child=getChildAt(i)
            if(child.measuredHeight<measuredHeight && child is FilledHomeColumn) {
                child.measure(MeasureSpec.makeMeasureSpec(child.measuredWidth,MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(measuredHeight,MeasureSpec.EXACTLY))
            }
        }
    }
}

/** Share spare height among real controls, including after a switch hides a row. */
internal class FilledHomeColumn(context:Context):LinearLayout(context) {
    init {orientation=VERTICAL}
    override fun onMeasure(widthSpec:Int,heightSpec:Int){
        super.onMeasure(widthSpec,MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED))
        if(MeasureSpec.getMode(heightSpec)!=MeasureSpec.EXACTLY)return
        val height=MeasureSpec.getSize(heightSpec)
        val extra=height-measuredHeight
        val rows=(0 until childCount).map{getChildAt(it)}.filter {
            it.visibility!=GONE && it.measuredHeight>0 && (it is StudioTileGrid || it is HomeVideo)
        }
        if(extra<=0 || rows.isEmpty())return
        val saved=rows.map { it.layoutParams.height }
        rows.forEachIndexed {i,v->v.layoutParams.height=v.measuredHeight+extra*(i+1)/rows.size-extra*i/rows.size}
        super.onMeasure(widthSpec,heightSpec)
        rows.forEachIndexed {i,v->v.layoutParams.height=saved[i]}
    }
}

internal fun android.widget.TextView.studioIcon(resource: Int, above: Boolean = false) {
    val skin=InterfaceSkin.active(context)
    if(skin.tintIcons=="Labels") { setCompoundDrawablesRelative(null,null,null,null);return }
    val icon = androidx.core.content.ContextCompat.getDrawable(context, resource)?.mutate() ?: return
    icon.setTint(if(skin.tintIcons=="Accent")skin.accent else DevelopUgandaFivemods8Theme.content)
    val size=(resources.displayMetrics.density*skin.iconSize).roundToInt()
    icon.setBounds(0,0,size,size)
    compoundDrawablePadding = (5 * resources.displayMetrics.density).roundToInt()
    if (above) setCompoundDrawablesRelative(null, icon, null, null)
    else setCompoundDrawablesRelative(icon, null, null, null)
}

/** Aligned rows use the tallest visible card in each row at the actual pane width. */
internal class StudioTileGrid(context: Context, private val minimumDp: Int, private val maxColumns: Int) : ViewGroup(context) {
    private val cells = ArrayList<android.graphics.Rect>()
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width = MeasureSpec.getSize(widthSpec)
        val gap = DevelopUgandaFivemods8Theme.spacingUnitPx
        val available = (width - paddingLeft - paddingRight).coerceAtLeast(1)
        val min = (minimumDp * resources.displayMetrics.density * maxOf(1f, resources.configuration.fontScale)).roundToInt()
        val visible = (0 until childCount).filter { getChildAt(it).visibility != GONE }
        val columns = ((available + gap) / (min + gap)).coerceIn(1, minOf(maxColumns, visible.size.coerceAtLeast(1)))
        cells.clear()
        repeat(childCount) { cells.add(android.graphics.Rect()) }
        var y = paddingTop
        visible.chunked(columns).forEach { row ->
            var h = 0
            val span=if(parent is FilledHomeColumn || parent is HomeVideo)row.size else columns
            row.forEachIndexed { i, index ->
                val col = if (layoutDirection == LAYOUT_DIRECTION_RTL) span-1-i else i
                val x = paddingLeft + (available + gap)*col/span
                val end = paddingLeft + (available + gap)*(col+1)/span - gap
                val child = getChildAt(index)
                child.measure(MeasureSpec.makeMeasureSpec((end-x).coerceAtLeast(1), MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
                val target=if(child.isClickable || child.isLongClickable)DevelopUgandaFivemods8Theme.touchMinimumPx else 0
                h = maxOf(h, child.measuredHeight,target)
                cells[index].set(x, y, end, y)
            }
            for (index in row) {
                val rect = cells[index]
                rect.bottom = y+h
                getChildAt(index).measure(MeasureSpec.makeMeasureSpec(rect.width(), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            }
            y += h + gap
        }
        val natural=if(visible.isEmpty())0 else y+paddingBottom-gap
        val total=resolveSize(natural,heightSpec)
        if(total>natural && visible.isNotEmpty() && (parent is FilledHomeColumn || parent is HomeVideo)) {
            val rows=(visible.size+columns-1)/columns
            visible.forEachIndexed { i,index->
                val r=cells[index]
                r.top+=(total-natural)*(i/columns)/rows
                r.bottom+=(total-natural)*(1+i/columns)/rows
                getChildAt(index).measure(MeasureSpec.makeMeasureSpec(r.width(),MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(r.height(),MeasureSpec.EXACTLY))
            }
        }
        setMeasuredDimension(width,total)
    }
    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        cells.forEachIndexed { i, rect -> if (getChildAt(i).visibility != GONE) getChildAt(i).layout(rect.left, rect.top, rect.right, rect.bottom) }
    }
    override fun generateDefaultLayoutParams() = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
}

/** ScrollView gives its content an unbounded height. Measure each weighted cell at its
 * final width before extending the shorter cell to meet the bottom of its neighbour. */
internal class StudioPairRow(context: Context) : LinearLayout(context) {
    init { isBaselineAligned=false }
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        super.onMeasure(widthSpec, heightSpec)
        val height = (measuredHeight - paddingTop - paddingBottom).coerceAtLeast(0)
        for (i in 0 until childCount) {
            val cell = getChildAt(i)
            if (i == 1 || cell.visibility == GONE) continue
            val margins=cell.layoutParams as? LinearLayout.LayoutParams
            val inner=(height-(margins?.topMargin?:0)-(margins?.bottomMargin?:0)).coerceAtLeast(0)
            if(cell.measuredHeight==inner)continue
            cell.measure(MeasureSpec.makeMeasureSpec(cell.measuredWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(inner, MeasureSpec.EXACTLY))
        }
    }
}
