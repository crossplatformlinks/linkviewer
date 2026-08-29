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

    fun insert(url: String, title: String) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("url", url)
            put("title", title)
            put("visited_at", System.currentTimeMillis())
        }
        db.insert("history", null, cv)
    }

    fun getRecent(limit: Int = 20): List<HistoryEntry> {
        val list = mutableListOf<HistoryEntry>()
        val db = readableDatabase
        val cursor = db.query("history", null, null, null, null, null, "visited_at DESC", limit.toString())
        cursor.use {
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

    fun clearAll() {
        writableDatabase.execSQL("DELETE FROM history")
    }
}
