package com.linkecosystem.linkviewer.ui.browser

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class PrintedPdfEntry(val id: Long, val url: String, val filename: String, val savedAt: Long)

class BrowserPrintedPdfDb(context: Context) :
    SQLiteOpenHelper(context, "browser_printed_pdfs.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS printed_pdfs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL,
                filename TEXT NOT NULL,
                saved_at INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS printed_pdfs")
        onCreate(db)
    }

    fun insert(url: String, filename: String): Long {
        val cv = ContentValues().apply {
            put("url", url)
            put("filename", filename)
            put("saved_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("printed_pdfs", null, cv)
    }

    fun getAll(): List<PrintedPdfEntry> {
        val list = mutableListOf<PrintedPdfEntry>()
        readableDatabase.query("printed_pdfs", null, null, null, null, null, "saved_at DESC")
            .use { c ->
                while (c.moveToNext()) {
                    list.add(
                        PrintedPdfEntry(
                            id       = c.getLong(c.getColumnIndexOrThrow("id")),
                            url      = c.getString(c.getColumnIndexOrThrow("url")),
                            filename = c.getString(c.getColumnIndexOrThrow("filename")),
                            savedAt  = c.getLong(c.getColumnIndexOrThrow("saved_at"))
                        )
                    )
                }
            }
        return list
    }

    fun clearAll() {
        writableDatabase.execSQL("DELETE FROM printed_pdfs")
    }
}
