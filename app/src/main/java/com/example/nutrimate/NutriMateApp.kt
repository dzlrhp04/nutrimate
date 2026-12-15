package com.example.nutrimate

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.StrictMode
import android.util.Log
import com.example.nutrimate.data.NutriMateDatabase
import com.example.nutrimate.data.NutriMateRepository
import com.example.nutrimate.notifications.NotificationHelper
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Application class: inisialisasi DB/repository + penangkap crash global.
 * Menulis stack trace ke filesDir/crash_last.txt supaya crash bisa dilacak.
 * StrictMode (debug) untuk mendeteksi disk/network di main thread yang bisa bikin ANR.
 */
class NutriMateApp : Application() {

    val database: NutriMateDatabase by lazy {
        NutriMateDatabase.getInstance(this)
    }

    val repository: NutriMateRepository by lazy {
        NutriMateRepository(database)
    }

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        enableStrictModeForDebug()
        // Siapkan channel notifikasi lebih awal (aman dipanggil berulang)
        NotificationHelper.ensureChannel(this)
    }

    private fun enableStrictModeForDebug() {
        // Aktifkan deteksi pelanggaran main-thread (disk read/write) saat debug.
        try {
            val isDebuggable = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (isDebuggable) {
                StrictMode.setThreadPolicy(
                    StrictMode.ThreadPolicy.Builder()
                        .detectDiskReads()
                        .detectDiskWrites()
                        .detectCustomSlowCalls()
                        .penaltyLog()
                        .build()
                )
                StrictMode.setVmPolicy(
                    StrictMode.VmPolicy.Builder()
                        .detectLeakedClosableObjects()
                        .penaltyLog()
                        .build()
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val text = buildString {
                    append("time=").append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())).append('\n')
                    append("thread=").append(thread.name).append('\n')
                    append(sw.toString())
                }
                File(filesDir, "crash_last.txt").writeText(text)
                Log.e("NutriMateCrash", "Uncaught exception", throwable)
            } catch (_: Throwable) {
            } finally {
                if (previous != null) {
                    previous.uncaughtException(thread, throwable)
                } else {
                    exitProcess(2)
                }
            }
        }
        Handler(Looper.getMainLooper())
    }
}
