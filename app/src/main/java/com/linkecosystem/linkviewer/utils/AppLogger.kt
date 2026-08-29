package com.linkecosystem.linkviewer.utils

import android.content.Context
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Central logging for Link Viewer.
 *
 * Every message goes to logcat (tag "LinkViewer") AND is appended to a file in
 * the app's private storage at filesDir/logs/linkviewer.log, so crashes and
 * startup failures can be inspected even without adb:
 *
 *   adb shell run-as com.linkecosystem.linkviewer cat files/logs/linkviewer.log
 *
 * A default uncaught-exception handler is installed in [init] so any crash is
 * recorded with its full stack trace before the process dies.
 */
object AppLogger {

    private const val TAG = "LinkViewer"
    private const val LOG_NAME = "linkviewer.log"

    private var logFile: File? = null
    private val timestamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    /** Must be called from Application.onCreate before anything else. */
    fun init(context: Context) {
        val dir = File(context.filesDir, "logs").apply { mkdirs() }
        logFile = File(dir, LOG_NAME)
        append("==== Link Viewer starting ${android.os.Build.MODEL} / API ${android.os.Build.VERSION.SDK_INT} ====")

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val writer = StringWriter()
            throwable.printStackTrace(PrintWriter(writer))
            val trace = "CRASH on thread '${thread.name}': $writer"
            Log.e(TAG, trace)
            append(trace)
            // Preserve the platform handler so the process still dies normally.
            previous?.uncaughtException(thread, throwable)
                ?: Runtime.getRuntime().halt(1)
        }
        Log.i(TAG, "Crash logger installed at $logFile")
    }

    fun i(msg: String) {
        Log.i(TAG, msg)
        append(msg)
    }

    fun w(msg: String) {
        Log.w(TAG, msg)
        append(msg)
    }

    fun e(msg: String, t: Throwable? = null) {
        Log.e(TAG, msg, t)
        if (t != null) {
            val writer = StringWriter()
            t.printStackTrace(PrintWriter(writer))
            append("$msg\n$writer")
        } else {
            append(msg)
        }
    }

    private fun append(text: String) {
        val file = logFile ?: return
        try {
            file.appendText("[${timestamp.format(Date())}] $text\n")
        } catch (_: Throwable) {
            // Logging must never crash the app.
        }
    }
}
