package com.example.tunar.domain.model

/**
 * No se pudo leer o escribir el almacenamiento de perfiles (por ejemplo, el sistema no dejó abrir
 * la base). La capa de datos traduce a esta excepción los errores propios de su tecnología, para
 * que las capas de arriba puedan atraparla sin conocer Room ni SQLite.
 */
class ProfileStorageException(cause: Throwable) :
    Exception("No se pudo acceder a los perfiles guardados: ${cause.message}", cause)
