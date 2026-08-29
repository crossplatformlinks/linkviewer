# Add project specific ProGuard rules here.

# Pdf-Viewer (io.github.afreakyelf:Pdf-Viewer) - pdfium-based reader
-keep class com.rajat.pdfviewer.** { *; }

# PDFBox (used for in-document text search)
-keep class org.apache.pdfbox.** { *; }
-keep class org.bouncycastle.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *

# AdMob
-keep class com.google.android.gms.ads.** { *; }
