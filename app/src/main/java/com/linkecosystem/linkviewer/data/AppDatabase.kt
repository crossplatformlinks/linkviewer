package com.linkecosystem.linkviewer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.linkecosystem.linkviewer.data.dao.BookmarkDao
import com.linkecosystem.linkviewer.data.dao.FileSettingsDao
import com.linkecosystem.linkviewer.data.dao.PdfDocumentDao
import com.linkecosystem.linkviewer.data.model.Bookmark
import com.linkecosystem.linkviewer.data.model.FileSettings
import com.linkecosystem.linkviewer.data.model.PdfDocument

@Database(
    entities = [PdfDocument::class, FileSettings::class, Bookmark::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pdfDocumentDao(): PdfDocumentDao
    abstract fun fileSettingsDao(): FileSettingsDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        const val NAME = "link_viewer.db"

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE file_settings ADD COLUMN outline_cache TEXT")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
