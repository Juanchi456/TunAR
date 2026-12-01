package com.example.tunar.presentation.tuner

import com.example.tunar.domain.model.Pitch
import com.example.tunar.domain.model.TunerReading
import com.example.tunar.domain.model.TuningProfile

/** Estado principal del panel del afinador. Cada variante tiene su diseño y su acción. */
sealed interface TunerDisplay {
    /** Sin permiso todavía: explicación + botón "Permitir". */
    data object NeedsPermission : TunerDisplay

    /** Permiso rechazado de forma permanente: explicación + botón "Abrir ajustes". */
    data object PermissionBlocked : TunerDisplay

    /** Abriendo el micrófono (carga). */
    data object Starting : TunerDisplay

    /** Escuchando, sin sonido: "Tocá una cuerda". */
    data object Listening : TunerDisplay

    /** Sonido sin altura confiable: no se muestra ningún valor. */
    data object WeakSignal : TunerDisplay

    data class OutOfRange(val frequencyHz: Double) : TunerDisplay

    /** Lectura contra la cuerda objetivo (Modo Pro). */
    data class Reading(val reading: TunerReading.Detected) : TunerDisplay

    /** Lectura contra la nota más cercana (afinador cromático). */
    data class Note(val reading: TunerReading.NearestNote) : TunerDisplay

    /**
     * Suena el tono de referencia de una cuerda. Mientras tanto no se muestran lecturas: el
     * micrófono escucha el propio tono y lo daría por afinado.
     */
    data class PlayingReference(
        val stringIndex: Int,
        val pitch: Pitch,
        val targetOffsetCents: Double,
        val frequencyHz: Double,
    ) : TunerDisplay

    /** El micrófono falló (ocupado, no disponible): mensaje según [cause] + "Reintentar". */
    data class Error(val cause: MicError) : TunerDisplay
}

/** Por qué falló el micrófono. Cada caso tiene su texto en `strings.xml`. */
enum class MicError { BUSY, UNAVAILABLE, READ_FAILED, UNKNOWN }

/** Mensajes puntuales (snackbar): ediciones que no se pudieron aplicar y perfiles guardados. */
sealed interface TunerMessage {
    data object MaxStrings : TunerMessage
    data object MinStrings : TunerMessage
    data object InvalidReference : TunerMessage
    data object InvalidString : TunerMessage

    /** No se pudo guardar el cambio en el almacenamiento de perfiles. */
    data object StorageError : TunerMessage
    data class Saved(val name: String, val replaced: Boolean) : TunerMessage
}

/** Diálogo para guardar el perfil de trabajo con un nombre (RF04). */
data class SaveDialogState(
    val name: String,
    val error: SaveNameError? = null,
    /** Nombre de un perfil guardado que se va a reemplazar: el diálogo pide confirmación. */
    val replacing: String? = null,
)

enum class SaveNameError { EMPTY, TOO_LONG, RESERVED }

/**
 * Estado de la pantalla del Modo Pro: qué se muestra ([content]) y el aviso pendiente, que puede
 * aparecer en cualquiera de los casos.
 */
data class TunerUiState(
    val content: TunerContent = TunerContent.Loading,
    val message: TunerMessage? = null,
)

/** Alternativas excluyentes de la pantalla del Modo Pro. */
sealed interface TunerContent {
    /** Leyendo los perfiles de la base (carga). */
    data object Loading : TunerContent

    /** No se pudieron leer los perfiles: error con «Reintentar» en lugar del afinador. */
    data object StorageUnavailable : TunerContent

    /** Afinador con el perfil de trabajo. */
    data class Ready(
        val profile: TuningProfile,
        val presets: List<TuningProfile>,
        /** Perfiles guardados por el usuario. */
        val savedProfiles: List<TuningProfile>,
        /** Preset o perfil guardado que coincide con el perfil actual, o null si es una afinación sin guardar. */
        val matchingPreset: TuningProfile?,
        val display: TunerDisplay,
        /** Cuerda fijada por el usuario; null = detección automática de la cuerda. */
        val lockedStringIndex: Int? = null,
        /** Cuerdas que ya quedaron afinadas en esta visita a la pantalla (se marcan en verde). */
        val tunedStringIndices: Set<Int> = emptySet(),
        val isEditing: Boolean = false,
        /** Cuerda cuya nota se está eligiendo en el selector (modo edición). */
        val pickerStringIndex: Int? = null,
        val saveDialog: SaveDialogState? = null,
    ) : TunerContent {
        /** Cuerda que se resalta: la que se está afinando según la lectura actual. */
        val activeStringIndex: Int?
            get() = (display as? TunerDisplay.Reading)?.reading?.targetStringIndex ?: lockedStringIndex
    }
}
