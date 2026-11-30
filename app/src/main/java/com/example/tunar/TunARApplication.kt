package com.example.tunar

import android.app.Application
import com.example.tunar.data.diagnostics.CrashLogRepository
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Punto de entrada de Hilt: crea el contenedor de dependencias de la app. */
@HiltAndroidApp
class TunARApplication : Application() {

    @Inject
    lateinit var crashLog: CrashLogRepository

    override fun onCreate() {
        super.onCreate() // Hilt inyecta acá.
        // En debug guarda el informe de un cierre inesperado; en release no hace nada.
        crashLog.install()
    }
}
