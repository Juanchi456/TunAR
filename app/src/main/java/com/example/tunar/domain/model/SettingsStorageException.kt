package com.example.tunar.domain.model

/**
 * No se pudo guardar una preferencia o la configuración de detección (por ejemplo, el sistema no
 * dejó escribir el archivo). La capa de datos traduce a esta excepción los errores de DataStore,
 * igual que [ProfileStorageException] con los de la base.
 */
class SettingsStorageException(cause: Throwable) :
    Exception("No se pudo guardar la configuración: ${cause.message}", cause)
