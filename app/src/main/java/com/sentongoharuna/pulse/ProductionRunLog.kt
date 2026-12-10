package com.sentongoharuna.pulse

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Operator notes are separate from presentation presets and from recorded media. */
internal class ProductionRunLog private constructor(context: Context) :
    SQLiteOpenHelper(context, "production_run_log.db", null, 1) {
    data class Entry(val id: Long, val camera: String, val project: String, val scene: Int?, val take: Int?,
                     val time: Long, val kind: String, val note: String)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE notes (id INTEGER PRIMARY KEY, camera TEXT NOT NULL, project TEXT NOT NULL, scene INTEGER, take INTEGER, time INTEGER NOT NULL, kind TEXT NOT NULL, note TEXT NOT NULL)")
        db.execSQL("CREATE INDEX notes_camera ON notes(camera, id)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) = Unit

    fun add(camera: String, project: String, scene: Int?, take: Int?, kind: String, note: String): Long =
        writableDatabase.insertOrThrow("notes", null, ContentValues().apply {
            put("camera", camera); put("project", project); put("scene", scene); put("take", take)
            put("time", System.currentTimeMillis()); put("kind", kind); put("note", note.trim())
        })

    fun page(camera: String?, kind: String?, before: Long?, limit: Int = 12, search: String = ""): List<Entry> {
        val terms = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (camera != null) { terms += "camera = ?"; args += camera }
        if (kind != null) { terms += "kind = ?"; args += kind }
        if (before != null) { terms += "id < ?"; args += before.toString() }
        if (search.isNotBlank()) {
            terms += "(instr(lower(note),lower(?)) > 0 OR instr(lower(project),lower(?)) > 0)"
            args += search.trim()
            args += search.trim()
        }
        val where = terms.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
        return readableDatabase.query("notes", arrayOf("id","camera","project","scene","take","time","kind","note"),
            where, args.toTypedArray(), null, null, "id DESC", limit.toString()).use { c ->
            buildList {
                while (c.moveToNext()) add(Entry(c.getLong(0), c.getString(1), c.getString(2),
                    if (c.isNull(3)) null else c.getInt(3), if (c.isNull(4)) null else c.getInt(4),
                    c.getLong(5), c.getString(6), c.getString(7)))
            }
        }
    }
    fun remove(id: Long) = writableDatabase.delete("notes", "id = ?", arrayOf(id.toString()))
    companion object {
        private var instance: ProductionRunLog? = null
        @Synchronized fun from(c: Context): ProductionRunLog =
            instance ?: ProductionRunLog(c.applicationContext).also { instance = it }
    }
}
