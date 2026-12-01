package com.example.tunar.data

import com.example.tunar.data.diagnostics.CrashLogRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Informe de cierres inesperados, con archivos temporales reales y un log falso. */
class CrashLogRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    /** Log falso: el búfer crash y el log reciente se cambian desde cada test. */
    private var crashBuffer = ""
    private var recentLog: String? = "D TunAR-Audio: Fuente de audio: UNPROCESSED"

    private fun repository(enabled: Boolean = true, dir: File = File(folder.root, "crash")) =
        CrashLogRepository(
            directory = dir,
            deviceDescription = "TunAR 1.0, HUAWEI STK-LX3 (Android 9, API 28)",
            enabled = enabled,
            readLog = { args -> if ("crash" in args) crashBuffer else recentLog },
            now = { 0L },
        )

    @Test
    fun `sin cierres no hay informe`() = runBlocking {
        assertNull(repository().pendingReport())
    }

    @Test
    fun `una excepcion guardada se informa con el dispositivo, el stack trace y el log`() = runBlocking {
        repository().record("main", IllegalStateException("se rompió"))

        val report = repository().pendingReport()!!
        assertTrue(report.startsWith("TunAR 1.0, HUAWEI STK-LX3"))
        assertTrue(report.contains("java.lang.IllegalStateException: se rompió"))
        assertTrue(report.contains("hilo «main»"))
        assertTrue(report.contains("Fuente de audio: UNPROCESSED"))
    }

    @Test
    fun `descartar borra el informe y marca el bufer crash como visto`() = runBlocking {
        val repo = repository()
        repo.record("main", RuntimeException("x"))
        crashBuffer = "--------- beginning of crash\n12-01 10:00:00.000 E AndroidRuntime: FATAL EXCEPTION: main"

        repo.clear()

        assertNull(repo.pendingReport())
    }

    @Test
    fun `si la carpeta no se puede escribir, descartar no cierra la app`() = runBlocking {
        // Un archivo donde debería estar la carpeta: mkdirs falla y writeText tira FileNotFoundException.
        val blocked = folder.newFile("crash")
        val repo = repository(dir = blocked)
        crashBuffer = "--------- beginning of crash\n12-01 10:00:00.000 E AndroidRuntime: FATAL EXCEPTION: main"

        repo.clear()

        assertTrue(repo.pendingReport()!!.contains("FATAL EXCEPTION: main"))
    }

    @Test
    fun `una falla nativa se informa una sola vez, solo con las lineas nuevas`() = runBlocking {
        val repo = repository()
        crashBuffer = "--------- beginning of crash\n10:00:00.000 F libc: Fatal signal 11 (SIGSEGV)"

        val first = repo.pendingReport()!!
        assertTrue(first.contains("Fatal signal 11"))
        assertFalse(first.contains("beginning of crash"))
        repo.clear()
        assertNull(repo.pendingReport())

        crashBuffer += "\n10:05:00.000 F libc: Fatal signal 6 (SIGABRT)"
        val second = repo.pendingReport()!!
        assertTrue(second.contains("Fatal signal 6"))
        assertFalse(second.contains("Fatal signal 11"))
    }

    @Test
    fun `si no se puede leer el log, la excepcion igual se informa`() = runBlocking {
        recentLog = null
        repository().record("audio", RuntimeException("sin log"))

        val report = repository().pendingReport()!!
        assertTrue(report.contains("sin log"))
        assertTrue(report.contains("no se pudo leer el log"))
    }

    @Test
    fun `en release no informa nada`() = runBlocking {
        crashBuffer = "10:00:00.000 F libc: Fatal signal 11 (SIGSEGV)"
        repository().record("main", RuntimeException("x"))

        assertNull(repository(enabled = false).pendingReport())
    }

    @Test
    fun `el informe se recorta para que entre en un mensaje`() = runBlocking {
        recentLog = "x".repeat(200_000)
        repository().record("main", RuntimeException("largo"))

        assertEquals(60_000, repository().pendingReport()!!.length)
    }
}
