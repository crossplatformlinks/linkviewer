package com.linkecosystem.linkviewer.ui.browser

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class HistoryEntry(val id: Long, val url: String, val title: String, val visitedAt: Long)

class BrowserHistoryDb(context: Context) :
    SQLiteOpenHelper(context, "browser_history.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL,
                title TEXT,
                visited_at INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS history")
        onCreate(db)
    }

    /** Insert a history entry. Skips if the same URL was recorded within 60 s. Caps at 150 entries. */
    fun insert(url: String, title: String) {
        val db  = writableDatabase
        val now = System.currentTimeMillis()
        val cutoff = now - 60_000L // 60 seconds

        // Check if same URL visited within last 60s
        val exists = db.rawQuery(
            "SELECT 1 FROM history WHERE url = ? AND visited_at > ? LIMIT 1",
            arrayOf(url, cutoff.toString())
        ).use { it.count > 0 }
        if (exists) return

        // Insert
        val cv = ContentValues().apply {
            put("url", url); put("title", title); put("visited_at", now)
        }
        db.insert("history", null, cv)

        // Cap at 150 — delete oldest entries beyond the cap
        db.execSQL(
            """DELETE FROM history WHERE id IN (
                SELECT id FROM history ORDER BY visited_at DESC LIMIT -1 OFFSET 150
            )"""
        )
    }

    fun getRecent(limit: Int = 150): List<HistoryEntry> {
        val list = mutableListOf<HistoryEntry>()
        readableDatabase.query("history", null, null, null, null, null, "visited_at DESC", limit.toString()).use {
            while (it.moveToNext()) {
                list.add(
                    HistoryEntry(
                        id        = it.getLong(it.getColumnIndexOrThrow("id")),
                        url       = it.getString(it.getColumnIndexOrThrow("url")),
                        title     = it.getString(it.getColumnIndexOrThrow("title")) ?: "",
                        visitedAt = it.getLong(it.getColumnIndexOrThrow("visited_at"))
                    )
                )
            }
        }
        return list
    }

    fun clearAll() { writableDatabase.execSQL("DELETE FROM history") }
}
