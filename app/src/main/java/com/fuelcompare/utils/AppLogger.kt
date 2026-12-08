package com.fuelcompare.utils

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Logger sencillo y persistente para depurar fallos en el dispositivo.
 *
 * Escribe en Logcat y también en un archivo interno:
 *   <filesDir>/logs/fuelcompare_errors.log
 *
 * Se puede extraer con:
 *   adb shell run-as com.fuelcompare cat files/logs/fuelcompare_errors.log
 *   adb pull /data/user/0/com.fuelcompare/files/logs/fuelcompare_errors.log
 *
 * Se descarta cualquier entrada con más de 24 h y se mantiene como máximo
 * MAX_LINES líneas para no crecer sin límite.
 */
object AppLogger {
    private const val LOG_DIR = "logs"
    private const val LOG_FILE = "fuelcompare_errors.log"
    private const val MAX_LINES = 500
    private const val DATE_FORMAT = "yyyy-MM-dd HH:mm:ss.SSS"
    private const val MAX_AGE_HOURS = 24L

    private lateinit var context: Context

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    /**
     * Registra un error. Si el contexto no se ha inicializado, solo escribe en Logcat.
     */
    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val formatted = formatEntry(tag, message, throwable)
        Log.e(tag, message, throwable)
        writeToFile(formatted)
    }

    fun warning(tag: String, message: String, throwable: Throwable? = null) {
        val formatted = formatEntry(tag, message, throwable)
        Log.w(tag, message, throwable)
        writeToFile(formatted)
    }

    private fun formatEntry(tag: String, message: String, throwable: Throwable?): String {
        val time = SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(Date())
        val stack = throwable?.stackTrace?.joinToString("\n  ") { it.toString() } ?: ""
        return "[$time] [$tag] $message${if (stack.isNotEmpty()) "\n  " + stack else ""}\n"
    }

    private fun writeToFile(entry: String) {
        try {
            val logDir = File(context.filesDir, LOG_DIR)
            if (!logDir.exists()) logDir.mkdirs()
            val logFile = File(logDir, LOG_FILE)

            val cutoff = System.currentTimeMillis() - MAX_AGE_HOURS * 60 * 60 * 1000
            val formatter = SimpleDateFormat(DATE_FORMAT, Locale.getDefault())

            val lines = if (logFile.exists()) logFile.readLines() else emptyList<String>()
            val recent = lines.filter { line ->
                // Las entradas empiezan por [yyyy-MM-dd HH:mm:ss.SSS]
                if (!line.startsWith("[")) return@filter true
                val end = line.indexOf(']')
                if (end < 0) return@filter true
                val dateStr = line.substring(1, end)
                formatter.parse(dateStr)?.time ?: 0L >= cutoff
            }
            val updated = (recent + entry).takeLast(MAX_LINES)
            logFile.bufferedWriter().use { it.write(updated.joinToString("")) }
        } catch (e: IOException) {
            // Si no se puede escribir al menos queda en Logcat.
            Log.e("AppLogger", "No se pudo escribir el log en archivo", e)
        }
    }
}
