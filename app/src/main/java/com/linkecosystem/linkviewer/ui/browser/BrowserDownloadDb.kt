package com.linkecosystem.linkviewer.ui.browser

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class DownloadEntry(
    val id: Long,
    val url: String,
    val filename: String,
    val sizeBytes: Long,
    val receivedBytes: Long,
    val status: String,
    val completedAt: Long
)

class BrowserDownloadDb(context: Context) :
    SQLiteOpenHelper(context, "browser_downloads.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS downloads (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL,
                filename TEXT NOT NULL,
                size_bytes INTEGER NOT NULL DEFAULT 0,
                received_bytes INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL,
                completed_at INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS downloads")
        onCreate(db)
    }

    fun insert(url: String, filename: String, sizeBytes: Long, status: String): Long {
        val cv = ContentValues().apply {
            put("url", url)
            put("filename", filename)
            put("size_bytes", sizeBytes)
            put("received_bytes", 0L)
            put("status", status)
            put("completed_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("downloads", null, cv)
    }

    fun updateProgress(id: Long, receivedBytes: Long) {
        val cv = ContentValues().apply { put("received_bytes", receivedBytes) }
        writableDatabase.update("downloads", cv, "id = ?", arrayOf(id.toString()))
    }

    fun updateStatus(id: Long, status: String, sizeBytes: Long) {
        val cv = ContentValues().apply {
            put("status", status)
            put("size_bytes", sizeBytes)
            put("received_bytes", sizeBytes)
            put("completed_at", System.currentTimeMillis())
        }
        writableDatabase.update("downloads", cv, "id = ?", arrayOf(id.toString()))
    }

    fun getAll(): List<DownloadEntry> {
        val list = mutableListOf<DownloadEntry>()
        readableDatabase.query("downloads", null, null, null, null, null, "completed_at DESC").use {
            while (it.moveToNext()) {
                list.add(
                    DownloadEntry(
                        id          = it.getLong(it.getColumnIndexOrThrow("id")),
                        url         = it.getString(it.getColumnIndexOrThrow("url")),
                        filename    = it.getString(it.getColumnIndexOrThrow("filename")),
                        sizeBytes   = it.getLong(it.getColumnIndexOrThrow("size_bytes")),
                        receivedBytes = it.getLong(it.getColumnIndexOrThrow("received_bytes")),
                        status      = it.getString(it.getColumnIndexOrThrow("status")),
                        completedAt = it.getLong(it.getColumnIndexOrThrow("completed_at"))
                    )
                )
            }
        }
        return list
    }

    fun clearAll() { writableDatabase.execSQL("DELETE FROM downloads") }
}
