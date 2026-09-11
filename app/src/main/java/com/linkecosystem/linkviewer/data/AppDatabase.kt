package com.linkecosystem.linkviewer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.linkecosystem.linkviewer.data.dao.BookmarkDao
import com.linkecosystem.linkviewer.data.dao.FileSettingsDao
import com.linkecosystem.linkviewer.data.dao.PdfDocumentDao
import com.linkecosystem.linkviewer.data.dao.PdfAnnotationDao
import com.linkecosystem.linkviewer.data.model.Bookmark
import com.linkecosystem.linkviewer.data.model.FileSettings
import com.linkecosystem.linkviewer.data.model.PdfDocument

@Database(
    entities = [PdfDocument::class, FileSettings::class, Bookmark::class, com.linkecosystem.linkviewer.data.model.PdfAnnotation::class],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pdfDocumentDao(): PdfDocumentDao
    abstract fun fileSettingsDao(): FileSettingsDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun pdfAnnotationDao(): PdfAnnotationDao

    companion object {
        const val NAME = "link_viewer.db"

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE file_settings ADD COLUMN outline_cache TEXT")
            }
        }
        
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `pdf_annotations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `document_id` INTEGER NOT NULL, 
                        `page_number` INTEGER NOT NULL, 
                        `type` TEXT NOT NULL, 
                        `color` INTEGER NOT NULL, 
                        `rects_json` TEXT NOT NULL, 
                        `created_at` INTEGER NOT NULL, 
                        FOREIGN KEY(`document_id`) REFERENCES `pdf_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pdf_annotations_document_id_page_number` ON `pdf_annotations` (`document_id`, `page_number`)")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
