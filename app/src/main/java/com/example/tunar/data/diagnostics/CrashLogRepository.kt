package com.example.tunar.data.diagnostics

import com.example.tunar.domain.repository.CrashReportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Registro de cierres inesperados para las versiones de prueba (debug). Sirve para diagnosticar
 * un teléfono al que no hay acceso por USB: al volver a abrir la app se ofrece compartir el
 * informe.
 *
 * Se capturan dos tipos de falla:
 * - **Excepciones de Kotlin**: [install] pone un manejador que guarda el stack trace y las
 *   últimas líneas del log de la app antes de que el sistema la cierre.
 * - **Fallas nativas** (por ejemplo, dentro del sistema de audio del fabricante): no pasan por
 *   ese manejador. Al abrir la app se lee el búfer `crash` del log, que el sistema conserva hasta
 *   reiniciar el teléfono, y se informan las líneas nuevas desde el último informe descartado.
 *
 * Android solo deja leer el log de la propia app. Los archivos van en `noBackupFilesDir`, así que
 * no entran en el respaldo. Con [enabled] en `false` (versión release) no hace nada.
 *
 * Es una ayuda de diagnóstico: si el sistema no deja leer o escribir esos archivos (por ejemplo,
 * porque falta la carpeta de datos de la app), no informa o no descarta, pero no cierra la app.
 */
class CrashLogRepository(
    private val directory: File,
    private val deviceDescription: String,
    private val enabled: Boolean,
    private val readLog: (args: List<String>) -> String? = ::runLogcat,
    private val now: () -> Long = System::currentTimeMillis,
) : CrashReportRepository {

    private val javaCrashFile get() = File(directory, JAVA_CRASH_FILE)

    /** Última línea del búfer `crash` que ya se informó o se descartó. */
    private val seenFile get() = File(directory, SEEN_FILE)

    /** Instala el manejador de excepciones no atrapadas. Llamar una vez, al crear la app. */
    fun install() {
        if (!enabled) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { record(thread.name, error) }
            // El manejador del sistema muestra el aviso y termina el proceso.
            previous?.uncaughtException(thread, error)
        }
    }

    /** Guarda el informe de una excepción no atrapada. Corre en el hilo que falló. */
    internal fun record(threadName: String, error: Throwable) {
        val text = buildString {
            appendLine("Fecha: ${formatDate(now())}")
            appendLine("Excepción no atrapada en el hilo «$threadName»:")
            appendLine(error.stackTraceToString())
            append(recentLog())
        }
        directory.mkdirs()
        javaCrashFile.writeText(text)
    }

    override suspend fun pendingReport(): String? = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext null
        val javaCrash = javaCrashFile.takeIf { it.exists() }?.let { file -> ignoringFileErrors { file.readText() } }
        val body = javaCrash ?: newCrashBufferLines()?.let { lines ->
            buildString {
                appendLine("Falla registrada por el sistema (búfer crash del log):")
                appendLine(lines)
                append(recentLog())
            }
        }
        body?.let { "$deviceDescription\n\n$it".take(MAX_REPORT_CHARS) }
    }

    /** Si no se puede escribir la marca, el informe se vuelve a ofrecer al abrir la app. */
    override suspend fun clear() = withContext(Dispatchers.IO) {
        ignoringFileErrors { javaCrashFile.delete() }
        // El cierre que se acaba de informar también quedó en el búfer crash: se marca como visto.
        val last = crashBufferLines().lastOrNull()
        if (last != null) {
            ignoringFileErrors {
                directory.mkdirs()
                seenFile.writeText(last)
            }
        }
        Unit
    }

    private inline fun <T> ignoringFileErrors(action: () -> T): T? = try {
        action()
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }

    /** Líneas del búfer `crash` posteriores a la última que se vio, o `null` si no hay nuevas. */
    private fun newCrashBufferLines(): String? {
        val lines = crashBufferLines()
        val seen = seenFile.takeIf { it.exists() }?.let { file -> ignoringFileErrors { file.readText() } }
        val start = seen?.let { lines.lastIndexOf(it) + 1 } ?: 0
        return lines.drop(start).takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun crashBufferLines(): List<String> =
        readLog(CRASH_BUFFER_ARGS).orEmpty().lines().filter { it.isNotBlank() && !it.startsWith(LOGCAT_HEADER) }

    private fun recentLog(): String =
        "\n--- Log reciente de la app ---\n" + (readLog(RECENT_LOG_ARGS) ?: "(no se pudo leer el log)")

    private fun formatDate(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))

    private companion object {
        const val JAVA_CRASH_FILE = "last_crash.txt"
        const val SEEN_FILE = "crash_buffer_seen.txt"

        /** Margen para apps de mensajería que recortan los textos largos. */
        const val MAX_REPORT_CHARS = 60_000

        val CRASH_BUFFER_ARGS = listOf("-b", "crash", "-v", "threadtime")
        val RECENT_LOG_ARGS = listOf("-v", "threadtime", "-t", "200")

        /** Separador que logcat agrega al principio de cada búfer («--------- beginning of crash»). */
        const val LOGCAT_HEADER = "---------"

        /** Ejecuta `logcat -d` (vuelca y termina). Devuelve `null` si falla. */
        fun runLogcat(args: List<String>): String? = try {
            val process = ProcessBuilder(listOf("logcat", "-d") + args).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            output.takeIf { process.waitFor() == 0 }
        } catch (e: Exception) {
            null
        }
    }
}
