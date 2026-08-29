package com.linkecosystem.linkviewer.ui.browser

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class BookmarkEntry(val id: Long, val url: String, val title: String, val savedAt: Long)

class BrowserBookmarkDb(context: Context) :
    SQLiteOpenHelper(context, "browser_bookmarks.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL UNIQUE,
                title TEXT,
                saved_at INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS bookmarks")
        onCreate(db)
    }

    fun add(url: String, title: String) {
        val cv = ContentValues().apply {
            put("url", url)
            put("title", title)
            put("saved_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("bookmarks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun remove(url: String) {
        writableDatabase.delete("bookmarks", "url = ?", arrayOf(url))
    }

    fun isBookmarked(url: String): Boolean {
        val cursor = readableDatabase.query(
            "bookmarks", arrayOf("id"), "url = ?", arrayOf(url),
            null, null, null, "1"
        )
        return cursor.use { it.count > 0 }
    }

    fun getAll(): List<BookmarkEntry> {
        val list = mutableListOf<BookmarkEntry>()
        val cursor = readableDatabase.query(
            "bookmarks", null, null, null, null, null, "saved_at DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    BookmarkEntry(
                        id      = it.getLong(it.getColumnIndexOrThrow("id")),
                        url     = it.getString(it.getColumnIndexOrThrow("url")),
                        title   = it.getString(it.getColumnIndexOrThrow("title")) ?: "",
                        savedAt = it.getLong(it.getColumnIndexOrThrow("saved_at"))
                    )
                )
            }
        }
        return list
    }

    fun clearAll() {
        writableDatabase.execSQL("DELETE FROM bookmarks")
    }
}
