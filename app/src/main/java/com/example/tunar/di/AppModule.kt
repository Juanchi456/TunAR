package com.example.tunar.di

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.tunar.data.audio.AudioTrackTonePlayer
import com.example.tunar.data.audio.MicrophoneDataSource
import com.example.tunar.data.diagnostics.CrashLogRepository
import com.example.tunar.data.local.ProfileDao
import com.example.tunar.data.local.TunarDatabase
import com.example.tunar.data.repository.AudioRepositoryImpl
import com.example.tunar.data.repository.DataStoreChromaticReferenceRepository
import com.example.tunar.data.repository.DataStoreDetectionConfigRepository
import com.example.tunar.data.repository.RoomTuningProfileRepository
import com.example.tunar.domain.repository.AudioRepository
import com.example.tunar.domain.repository.ChromaticReferenceRepository
import com.example.tunar.domain.repository.CrashReportRepository
import com.example.tunar.domain.repository.DetectionConfigRepository
import com.example.tunar.domain.repository.ReferenceTonePlayer
import com.example.tunar.domain.repository.TuningProfileRepository
import com.example.tunar.domain.usecase.AnalyzeNoteUseCase
import com.example.tunar.domain.usecase.AnalyzePitchUseCase
import com.example.tunar.domain.usecase.DeleteProfileUseCase
import com.example.tunar.domain.usecase.EditProProfileUseCase
import com.example.tunar.domain.usecase.ExportProfileUseCase
import com.example.tunar.domain.usecase.ImportProfileUseCase
import com.example.tunar.domain.usecase.ObservePitchUseCase
import com.example.tunar.domain.usecase.RenameProfileUseCase
import com.example.tunar.domain.usecase.SaveProfileUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.util.UUID
import javax.inject.Qualifier
import javax.inject.Singleton

/** DataStore de la configuración de detección (calibración de este teléfono, sin respaldo). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DetectionPreferences

/** DataStore de las preferencias del usuario (entra en el respaldo de Android). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class UserPreferences

/**
 * Inyección de dependencias con Hilt: el único lugar donde se decide qué implementación
 * concreta recibe cada interfaz del dominio.
 *
 * Los casos de uso se crean acá con `@Provides` en lugar de anotar sus constructores, para que
 * la capa de dominio siga siendo Kotlin puro, sin dependencias de Hilt ni de Android.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // --- Datos ---------------------------------------------------------------------------

    /** Una sola instancia de la base para toda la app. */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TunarDatabase =
        Room.databaseBuilder(context, TunarDatabase::class.java, TunarDatabase.NAME).build()

    @Provides
    fun provideProfileDao(db: TunarDatabase): ProfileDao = db.profileDao()

    @Provides
    @Singleton
    fun provideAudioRepository(@ApplicationContext context: Context): AudioRepository =
        AudioRepositoryImpl(MicrophoneDataSource(context))

    @Provides
    @Singleton
    fun provideReferenceTonePlayer(): ReferenceTonePlayer = AudioTrackTonePlayer()

    @Provides
    @Singleton
    fun provideTuningProfileRepository(dao: ProfileDao): TuningProfileRepository =
        RoomTuningProfileRepository(dao)

    /** Un solo DataStore por archivo en toda la app (DataStore lo exige). */
    @Provides
    @Singleton
    @DetectionPreferences
    fun provideDetectionDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(DETECTION_PREFERENCES) }

    @Provides
    @Singleton
    @UserPreferences
    fun provideUserDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(USER_PREFERENCES) }

    @Provides
    @Singleton
    fun provideDetectionConfigRepository(@DetectionPreferences dataStore: DataStore<Preferences>): DetectionConfigRepository =
        DataStoreDetectionConfigRepository(dataStore)

    @Provides
    @Singleton
    fun provideChromaticReferenceRepository(@UserPreferences dataStore: DataStore<Preferences>): ChromaticReferenceRepository =
        DataStoreChromaticReferenceRepository(dataStore)

    /**
     * Registro de cierres inesperados: solo activo en las versiones de prueba (debug). Lo
     * instala [com.example.tunar.TunARApplication].
     */
    @Provides
    @Singleton
    fun provideCrashLogRepository(@ApplicationContext context: Context): CrashLogRepository =
        CrashLogRepository(
            directory = File(context.noBackupFilesDir, "crash"),
            deviceDescription = deviceDescription(context),
            enabled = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
        )

    @Provides
    fun provideCrashReportRepository(repository: CrashLogRepository): CrashReportRepository = repository

    private fun deviceDescription(context: Context): String {
        val version = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
        return "TunAR ${version ?: "?"}, ${Build.MANUFACTURER} ${Build.MODEL} " +
            "(Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"
    }

    // --- Dominio -------------------------------------------------------------------------

    @Provides
    fun provideAnalyzePitch(): AnalyzePitchUseCase = AnalyzePitchUseCase()

    @Provides
    fun provideAnalyzeNote(): AnalyzeNoteUseCase = AnalyzeNoteUseCase()

    @Provides
    fun provideObservePitch(audio: AudioRepository): ObservePitchUseCase = ObservePitchUseCase(audio)

    /** Única instancia: su Mutex ordena las ediciones que llegan de cualquier pantalla. */
    @Provides
    @Singleton
    fun provideEditProProfile(repo: TuningProfileRepository): EditProProfileUseCase = EditProProfileUseCase(repo)

    @Provides
    fun provideSaveProfile(repo: TuningProfileRepository): SaveProfileUseCase =
        SaveProfileUseCase(repo, ::newProfileId)

    @Provides
    fun provideRenameProfile(repo: TuningProfileRepository, edit: EditProProfileUseCase): RenameProfileUseCase =
        RenameProfileUseCase(repo, edit)

    @Provides
    fun provideDeleteProfile(repo: TuningProfileRepository): DeleteProfileUseCase = DeleteProfileUseCase(repo)

    @Provides
    fun provideExportProfile(): ExportProfileUseCase = ExportProfileUseCase()

    @Provides
    fun provideImportProfile(repo: TuningProfileRepository): ImportProfileUseCase =
        ImportProfileUseCase(repo, ::newProfileId)

    private fun newProfileId(): String = UUID.randomUUID().toString()

    /**
     * Archivo files/datastore/detection_config.preferences_pb. Si cambia el nombre, actualizar
     * res/xml/backup_rules.xml y data_extraction_rules.xml, que lo excluyen del respaldo.
     */
    private const val DETECTION_PREFERENCES = "detection_config"

    /** Archivo files/datastore/user_preferences.preferences_pb: sí se respalda. */
    private const val USER_PREFERENCES = "user_preferences"
}
