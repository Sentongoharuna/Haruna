package com.sentongoharuna.pulse

import android.app.Activity
import android.widget.LinearLayout

/** Pages the view while keeping the entire filtered collection reachable. */
internal class TakePages(private val host: Activity) {
    private val prefs = WorkflowSetup.prefs(host)
    private var index = 0
    private var query = ""
    fun <T> bind(rows: List<T>, filter: String, container: LinearLayout, redraw: () -> Unit): List<T> {
        if (filter != query) { index = 0; query = filter }
        if (rows.isEmpty()) return emptyList()
        val size = prefs.getInt("review.page.size",12).coerceAtLeast(1)
        val last = (rows.size-1)/size
        index = index.coerceIn(0,last)
        val first = index*size
        val limit = (first.toLong()+size).coerceAtMost(rows.size.toLong()).toInt()
        val header = WorkflowSetup.column(host)
        header.addView(WorkflowSetup.title(host,"Takes ${first+1}–$limit of ${rows.size}").apply { tag="take_page_count" })
        val nav = StudioTileGrid(host,95,3)
        if (last>0) {
            nav.addView(WorkflowSetup.button(host,"Previous","take_page_prev") { index--; redraw() }.apply { isEnabled=index>0 })
            nav.addView(WorkflowSetup.button(host,"Next","take_page_next") { index++; redraw() }.apply { isEnabled=index<last })
        }
        nav.addView(WorkflowSetup.button(host,"$size per page","take_page_size") {
            val sizes=listOf(6,12,24,48)
            DevelopUgandaDialogStyler.PageBuilder(host).setTitle("Takes per page")
                .setSingleChoiceItems(sizes.map { it.toString() }.toTypedArray(),sizes.indexOf(size)) { dialog,i ->
                    prefs.edit().putInt("review.page.size",sizes[i]).apply()
                    index=first/sizes[i]; dialog.dismiss(); redraw()
                }.setNegativeButton("Cancel",null).show()
        })
        header.addView(nav); container.addView(header)
        return rows.subList(first,limit)
    }
}
