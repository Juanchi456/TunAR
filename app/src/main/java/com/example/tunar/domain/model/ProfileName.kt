package com.example.tunar.domain.model

/** Reglas del nombre de un perfil guardado. */
object ProfileName {

    const val MAX_LENGTH = 30

    enum class Error { EMPTY, TOO_LONG }

    /** Nombre tal como se guarda: sin espacios a los costados ni saltos de línea. */
    fun normalize(raw: String): String = raw.replace(Regex("\\s+"), " ").trim()

    /** Error del nombre ya normalizado, o null si es válido. */
    fun validate(name: String): Error? = when {
        name.isEmpty() -> Error.EMPTY
        name.length > MAX_LENGTH -> Error.TOO_LONG
        else -> null
    }

    fun sameName(a: String, b: String): Boolean = a.equals(b, ignoreCase = true)

    /**
     * Primer nombre libre a partir de [base]: «Drop C», «Drop C (2)», «Drop C (3)»…
     * Recorta la base si con el sufijo se pasaría del largo máximo.
     */
    fun firstFree(base: String, taken: Collection<String>): String {
        if (taken.none { sameName(it, base) }) return base
        var n = 2
        while (true) {
            val suffix = " ($n)"
            val candidate = base.take(MAX_LENGTH - suffix.length).trimEnd() + suffix
            if (taken.none { sameName(it, candidate) }) return candidate
            n++
        }
    }
}
