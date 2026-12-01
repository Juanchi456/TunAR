# Contexto para Claude — estado del proyecto

Resumen de las conversaciones de desarrollo del 18, 28, 29 y 30 de noviembre y del 1 de diciembre de 2026, para retomar en una conversación nueva.
Leer junto con:
- `TPOA_2026.md`: la consigna.
- `Clases y Definiciones de la catedra/00_INDICE_Y_CONTEXTO.md`: stack y criterios de la cátedra. El stack fijado está en `CLAUDE.md`.
- `TunAR - Decisiones, criterios y plan Fase 1.md`: decisiones, criterios de calidad y plan.
- `Pruebas/Mediciones en dispositivo.md`: datos medidos.

Última actualización: 2026-12-01 (revisión de buenas prácticas: estado sellado del Pro, errores de DataStore y del micrófono, mappers y navegación al cargar un perfil).

## 1. Preferencias del usuario

- Conversación en español.
- **Nunca** agregar a Claude como coautor (sin `Co-Authored-By` ni atribuciones) en commits o PRs.
- **Commitear solo cuando el usuario lo pida.** No hacer push salvo que lo pida.
- Cuando pega lecturas de calibración: agregarlas a `Pruebas/Mediciones en dispositivo.md` tal cual (tabla + informe original), **sin análisis ni conclusiones**. El informe de pruebas se hace solo cuando lo pida.
- Prefiere hacer pocas mediciones: se descartaron tonos intermedios. No hay un segundo teléfono de otra gama; se declara como limitación.
- Las cuestiones de alcance y de producto las decide el usuario: proponer con una recomendación y esperar el visto bueno antes de implementar algo que cambie el comportamiento de la app.
- Decisión del 28/11: está bien tener **más de 4 requisitos funcionales** (hay 5) aunque la consigna pida entre 3 y 4.

## 2. Estado del repositorio

- Rama `fase-1`, pusheada a GitHub el 01/12 hasta `abf2364`. Commits del 01/12: `1deb957` (errores del almacenamiento en «Mis perfiles» y «Descartar») y `b4fce19` (umbral de −42 dBFS, `SavedStateHandle` y renombrar perfiles). Los arreglos de la revisión de buenas prácticas del 01/12 están commiteados en un commit local posterior, sin pushear. Commits anteriores:
  - `bb1fac5` Respaldo: excluir la configuración de detección del backup y la transferencia.
  - `0d82ab9` Calibración: FastYin por defecto y configuración guardada con DataStore.
  - `005a699` Persistencia: Room para perfiles, Hilt y código para compartir (RF04 y RF05).
  - `ad22e21` Sistemas de afinación justa y pitagórica y ajuste fino por cuerda.
  - `438f6ea` Documentación: stack de la cátedra y apuntes de la materia.
- Los archivos de `.idea/` que modifica Android Studio (`deploymentTargetSelector.xml`, `deviceManager.xml`, `vcs.xml` y otros) ya están en el `.gitignore`.

## 3. Qué está implementado

Un único módulo Android con capas por paquete (Clean Architecture + MVVM).

**Requisitos:**
- RF01: capturar y analizar.
- RF02: configurar el esquema, con sistemas de afinación y ajuste fino.
- RF03: modos Cromático (antes Básico) y Pro. **Cambio del 30/11:** el Modo Básico (guitarra estándar fija) se reemplazó por un afinador cromático. Contradice el RF03 de la preentrega: hay que reescribirlo (ver pendientes).
- RF04: persistir y gestionar perfiles.
- RF05: compartir e importar perfiles con un código.

Todos están implementados.

**Dominio (`domain/`, Kotlin puro):**
- Modelos:
  - `Pitch`/`NoteName`: MIDI, rango B0–E5.
  - `TuningProfile` (inmutable): 4 a 8 cuerdas, referencia 400–480 Hz redondeada a 0,1, sistema, tónica y ajuste manual por cuerda de ±50 ¢ con resolución 0,1.
  - `TuningSystem`: temperamento igual, justa y pitagórica, como tablas de razones.
  - `ProfileName`: reglas del nombre.
  - `DetectionConfig`: **FastYin por defecto**; umbral de silencio de **−42 dBFS** (01/12, antes −50).
- Lógica musical y de señal: `TuningMath`, presets Estándar/Drop D/Open D, `PitchSignalFilter`, `CalibrationStats`.
- Casos de uso:
  - `AnalyzePitchUseCase`: tolerancia ±5 ¢, contra las cuerdas del perfil (Modo Pro).
  - `AnalyzeNoteUseCase` (30/11): nota temperada más cercana con la referencia elegida, para el cromático. Devuelve `TunerReading.NearestNote`; mismo rango B0–E5 (±50 ¢) y misma tolerancia.
  - `ObservePitchUseCase`.
  - `EditProProfileUseCase`: con Mutex.
  - De la biblioteca de perfiles: `SaveProfileUseCase`, `DeleteProfileUseCase` (con deshacer), `ExportProfileUseCase` e `ImportProfileUseCase`.
- `ProfileShareCode`: formato del código, versión 1.

**Datos (`data/`):**
- Audio:
  - `MicrophoneDataSource`: AudioRecord PCM 16 bits. Usa la fuente UNPROCESSED si el equipo la declara y si no VOICE_RECOGNITION; mide la tasa con AudioTimestamp.
  - `PitchAnalyzer`: TarsosDSP 2.5, desde su repo Maven oficial.
- Room (`data/local/`):
  - Tablas: `ProfileEntity` 1–N `ProfileStringEntity`, con clave foránea en cascada.
  - `ProfileDao`: guarda cada perfil en una transacción.
  - `TunarDatabase` versión 1, con el esquema exportado en `app/schemas/`.
  - Mappers y `RoomTuningProfileRepository`.
- DataStore:
  - `DataStoreDetectionConfigRepository` y `DetectionConfigPreferences`, con claves versionadas (archivo `detection_config`, sin respaldo).
  - `DataStoreChromaticReferenceRepository` (30/11): referencia del cromático, archivo `user_preferences`, que sí entra en el respaldo. Fuera de 400–480 Hz vuelve a 440.
  - Los dos DataStore se distinguen en Hilt con los calificadores `@DetectionPreferences` y `@UserPreferences`.
  - Si un valor falta o no es válido, se usan los valores por defecto.
- Repositorios en memoria (*fakes*: perfiles, configuración de detección y referencia del cromático): desde el 01/12 están en `test/.../data/repository/InMemoryRepositories.kt`, no en el código de la app. `AudioRepositoryImpl` quedó solo en `data/repository/AudioRepositoryImpl.kt`.

**Presentación (`presentation/`):**
- Base: Compose + Material 3, una sola Activity con Navigation Compose (rutas `chromatic`, `pro`, `profiles`, `calibration`) y barra Cromático/Pro. Arranca en el cromático.
- `MicSession` (`presentation/tuner/MicSession.kt`): permiso, reintento y flujo del micrófono, compartidos por los dos ViewModels. El micrófono está abierto solo mientras la pantalla se observa.
- **Cromático** (30/11, `presentation/chromatic/`): `ChromaticViewModel` + `ChromaticScreen`. Título «Afinador cromático», referencia del La4 con −/+ (400–480 Hz, de a 1 Hz) y el mismo panel que el Pro (`TunerDisplay.Note`). Sin cuerdas, sin tono de referencia, sin ícono de calibración.
- `TunerViewModel`: ahora es solo del Modo Pro (`@HiltViewModel` común, sin modo ni inyección asistida).
- Afinador: todos los estados de la pantalla.
- Tono de referencia (29/11, cambiado el 30/11): tocar una cuerda la fija y hace sonar su nota objetivo (con sistema, ajuste fino y referencia). Tocar la cuerda fijada **repite el tono** (no la libera). Para volver a la detección automática hay un botón siempre visible en la barra superior (ícono «A», `IconToggleButton`): relleno en automático, contorneado con una cuerda fijada; tocarlo libera la cuerda y corta el tono. Pista con cuerda fijada: «Cuerda fijada.». En edición no suena. Mientras suena, y 250 ms después, se ignoran las lecturas del micrófono (si no, el afinador se escucharía a sí mismo y marcaría la cuerda); el panel muestra «Escuchá la nota de referencia». Síntesis Karplus-Strong en `data/audio/PluckedStringSynth.kt` (Kotlin puro, sin muestras grabadas: no agranda la app), con un pasatodo de coeficiente exacto en la fundamental; los tests miden < 0,5 ¢ con YIN de B0 a E5 a 44,1 y 48 kHz y dejan WAV de muestra en `app/build/reports/reference-tones/`. Se reproduce con `AudioTrack` estático (`AudioTrackTonePlayer`, volumen multimedia) detrás de la interfaz `ReferenceTonePlayer`.
- Cuerdas afinadas en verde (29/11): una cuerda que se mantiene afinada 0,5 s seguidos se marca con borde y fondo verdes, sin ícono ni vibración ni mensaje. La marca no se va aunque la cuerda se desafine; se borra solo al salir de la pantalla por cualquier motivo (otra pantalla, otro modo, segundo plano), no al rotar. Si cambia el objetivo de esa cuerda (otro preset o nota), deja de mostrarse. Lógica en `domain/signal/TunedStringsTracker.kt`; salida detectada con `ON_STOP` en `TunerRoute`.
- Edición en el Modo Pro:
  - Botón «Editar cuerdas»: nota, octava y ajuste fino por cuerda; 4 a 8 cuerdas; referencia; sistema (botones segmentados) y tónica (menú).
  - Botón «Guardar»: diálogo con nombre, validación y confirmación de reemplazo.
  - Selector de afinación con «Incluidos», «Mis perfiles» y «Administrar perfiles…».
- Pantalla **Mis perfiles**:
  - Cargar, renombrar, compartir con el menú de Android, importar pegando el código y borrar con confirmación y deshacer.
  - Renombrar (01/12, `RenameProfileUseCase`): ícono de lápiz en cada perfil y diálogo con el nombre actual. Conserva id, contenido y fecha de creación. Mismas reglas que al guardar, pero si el nombre es de otro perfil guardado lo rechaza («Ya hay un perfil llamado «X».») en lugar de ofrecer reemplazarlo: renombrar no borra nada. Cambiar solo mayúsculas del propio nombre está permitido. Si el perfil de trabajo del Pro se había cargado de ese perfil, también cambia de nombre (`EditProProfileUseCase.followRename`), así el selector y «Guardar» muestran el nombre nuevo.
  - Estado de carga y estado vacío.
- **Estado ante la muerte del proceso (01/12, `SavedStateHandle`):**
  - Modo Pro: cuerda fijada, modo edición, cuerda en edición (selector de nota abierto) y nombre escrito en el diálogo de guardar.
  - Mis perfiles: texto del diálogo de importar y el diálogo de renombrar (id del perfil y nombre escrito).
  - No se guardan el tono, los avisos ni los errores de los diálogos: se recalculan al confirmar. El cromático no lo necesita (su referencia está en DataStore).
  - Cada ViewModel parte del `SavedStateHandle` y copia ahí sus claves cada vez que cambia su estado local.
  - Verificado en el emulador: con la app en segundo plano, `am kill` y volver a abrirla recupera el modo edición, la cuerda fijada y los diálogos de guardar y renombrar con el texto.
- Pantalla **Calibración** (ícono de matraz del Modo Pro): informe copiable y «Restablecer valores por defecto».
- Textos (30/11): se recortaron las oraciones de más (explicaciones y consejos que repetían lo obvio). El diálogo de borrar perfil quedó solo con título y botones. El usuario eligió conservar `permission_body`, `permission_blocked_body`, `save_error_reserved`, `import_error_newer`, `hint_locked`, los textos de `profiles_empty_body`, `msg_invalid_string` y las pistas de una línea. Preferencia: textos cortos, sin la oración extra típica de un LLM.

**Inyección de dependencias:**
- Hilt, en `di/AppModule.kt`.
- Los casos de uso se proveen ahí con `@Provides`, para que el dominio no dependa de Hilt.

**Respaldo de Android:**
- `res/xml/backup_rules.xml` y `data_extraction_rules.xml` respaldan los perfiles pero excluyen `files/datastore/detection_config.preferences_pb`, porque la calibración es propia de cada teléfono.
- Verificado con `bmgr`: respaldo, borrado de datos y restauración.

**Informe de cierres inesperados (30/11, solo en debug):**
- Motivo: la APK de debug se cierra al entrar al Modo Pro en un Huawei Y9 Prime 2019 (Android 9/10, EMUI) al que no hay acceso por USB. Sospechas, sin confirmar: dos `AudioRecord` abiertos a la vez durante el segundo de `WhileSubscribed(1000)` del cromático (Android 9 no admite captura concurrente; con `UNPROCESSED` y drivers de Huawei puede fallar en código nativo), o una falla al abrir Room por primera vez (el Pro es la primera pantalla que usa la base).
- `data/diagnostics/CrashLogRepository.kt` (interfaz `CrashReportRepository` en el dominio): un manejador de excepciones no atrapadas guarda el stack trace y las últimas 200 líneas del log en `no_backup/crash/`; las fallas nativas se toman del búfer `crash` del log al abrir la app (solo las líneas posteriores a la última descartada). Se activa solo si la app es `debuggable`; lo instala `TunARApplication`.
- Al abrir la app, `CrashReportDialog` (raíz de `TunARApp`) ofrece «Compartir informe» (texto, máx. 60 000 caracteres) o «Descartar». Compartir no lo borra.
- Verificado en el emulador con `adb shell am crash` y `run-as … kill -11`. No se sabe si EMUI deja leer el búfer `crash` a la app.

**Errores del almacenamiento de perfiles (30/11):**
- `RoomTuningProfileRepository` traduce `SQLiteException` a `ProfileStorageException` (dominio), en los flujos y en las operaciones.
- Modo Pro: si no puede leer los perfiles muestra «No se pudieron cargar las afinaciones» con «Reintentar» y no abre el micrófono. Si un cambio no se puede guardar, lo avisa con un snackbar («No se pudo guardar el cambio.»).
- El micrófono depende de si los perfiles están disponibles, no de cuál es el perfil: editar no reabre la captura.
- `EditProProfileUseCase.edit` ya no convierte un error de la base en «cambio inválido».
- Verificado en el emulador reemplazando `databases/` por un archivo (`SQLITE_CANTOPEN`), y «Reintentar» después de restaurarla.
- **Mis perfiles** (01/12): si no puede leer la lista muestra «No se pudieron cargar tus perfiles» con «Reintentar» y oculta «Importar». Borrar, deshacer y cargar en el Pro avisan con el snackbar «No se pudo guardar el cambio.». Importar sin poder guardar deja el diálogo abierto con el código y el error «No se pudo guardar el perfil.». Hoy solo se llega desde el Pro, así que en la práctica es una defensa: cubierto por `ProfilesViewModelTest`, no probado en el emulador.
- **Filas dañadas** (01/12): `toDomainOrNull()` en `ProfileMappers.kt` devuelve `null` si una fila no forma un perfil válido (tónica, notas, referencia o cantidad de cuerdas fuera de rango). La lista la omite y el perfil de trabajo vuelve al estándar, en lugar de cerrar la app.
- **DataStore** (01/12): las escrituras traducen `IOException` a `SettingsStorageException` (dominio). El cromático lo avisa con el snackbar «No se pudo guardar el cambio.» y la calibración con su línea de error. Antes cerraba la app.
- **Informe de cierres** (01/12): `CrashLogRepository` ignora los errores de archivos (`IOException`, `SecurityException`) al leer, borrar y marcar. Si no puede descartar, el informe se vuelve a ofrecer al abrir la app, pero no la cierra.

**Tests:**
- Unitarios (63 + 14 del 29/11 + 10 del 30/11: `AnalyzeNoteUseCaseTest`, `ChromaticViewModelTest`, `ChromaticReferenceStoreTest` + 9 del informe de cierres: `CrashLogRepositoryTest`, `CrashReportViewModelTest` + 3 de errores del almacenamiento en `TunerViewModelTest` + 5 del 01/12: `ProfilesViewModelTest` y la carpeta sin escritura en `CrashLogRepositoryTest` + 7 del 01/12: renombrar en `ProfileLibraryTest` y `ProfilesViewModelTest`, `SavedStateHandle` en `TunerViewModelTest` y `ProfilesViewModelTest`, y la migración del umbral en `DetectionConfigStoreTest`). En total, 111; 115 desde la revisión del 01/12 (+3 de `ProfileMappersTest`, +1 del evento de «Mis perfiles»). Los 4 de Room pasaron en el emulador el 01/12. El repositorio *fake* que falla (`FlakyProfiles`) está en `test/.../presentation/FlakyProfiles.kt`, compartido por los tests de los ViewModels:
  - dominio, sistemas de afinación, código para compartir y biblioteca de perfiles;
  - DataStore, sobre un archivo temporal real;
  - ViewModel con repositorio *fake*;
  - banco sintético `PitchDetectionBenchTest`, que genera `app/build/reports/calibration-bench.md` y verifica YIN y FastYin.
- 4 instrumentados de Room (`app/src/androidTest/`):
  - 20 perfiles idénticos al reabrir la base, con tiempos;
  - el perfil de trabajo;
  - la cascada al borrar;
  - la validación del esquema con `MigrationTestHelper`.

## 4. Decisiones de diseño a recordar

**Perfiles:**
- Hay tres tipos:
  - presets incluidos: en el código, de solo lectura;
  - perfiles guardados: en Room;
  - **perfil de trabajo** del Modo Pro: se guarda en Room en cada edición, en la fila con id `working`, que la lista excluye. Así RF03 se cumple también al reabrir la app.
- La edición no renombra el perfil de trabajo: conserva el nombre del perfil del que se cargó, y ese nombre se propone al guardar salvo que sea un preset incluido.
- Nombres de los perfiles guardados:
  - de 1 a 30 caracteres, normalizados;
  - únicos sin distinguir mayúsculas;
  - distintos de los nombres de los presets incluidos.
- Reemplazar un perfil conserva su id.
- Coincidencia con un preset: un perfil coincide si coinciden cuerdas, ajustes, referencia y sistema. La tónica solo cuenta si el sistema la usa. Si hay varios candidatos, se prefiere el que tiene el nombre del perfil cargado.

**Sistemas de afinación:**
- La tónica se afina como en temperamento igual a partir del La4; cada cuerda se corre según su razón con la tónica.
- Por defecto, la tónica es la nota de la cuerda más grave, y no se mueve al agregar o quitar cuerdas.
- Razones elegidas:
  - justa: séptima menor 16/9 (no 9/5) y tritono 45/32;
  - pitagórica: cadena de quintas de −5 a +6 (tritono 729/512).
- Con un objetivo corrido más de medio semitono, la nota grande muestra la de la cuerda y no la vecina temperada.
- **Limitación a declarar:** con la tolerancia de ±5 ¢, los desvíos de ±2 ¢ (quintas y cuartas) no cambian el estado «afinado».

**Código para compartir:**
- Es `TUNAR1-` seguido de un formato binario en Base64 URL, con control CRC-32 de 16 bits. Tiene unos 60 caracteres para 6 cuerdas.
- Se encuentra aunque venga dentro de un mensaje.
- Errores posibles: no es un código, versión más nueva, mal copiado, contenido inválido.
- Importar siempre crea un perfil nuevo; si el nombre ya existe se agrega « (2)».
- Viajan: nombre, cuerdas, ajustes, referencia, sistema y tónica. No viajan: el id, las fechas ni la calibración.

**Configuración de detección:**
- Si nunca se calibró, no hay nada guardado y rigen los valores por defecto del código.
- Umbral de silencio (01/12): −42 dBFS, elegido por el usuario entre −48 (donde el B0 con tono puro mostró valores erróneos) y −31,6 (donde el F#1 se leyó bien). Provisional: se confirma con el bajo de 5 cuerdas. Las claves pasaron a la versión 2: una configuración guardada en la versión 1 con −50 (el valor por defecto de entonces) pasa a −42; cualquier otro valor se respeta.
- Al cambiar algo en la calibración se guarda la configuración completa.
- «Restablecer» conserva la corrección de tasa medida.

**Versiones de build:**
- KSP 2.3.14, Hilt 2.60.1, androidx.hilt 1.4.0, Room 2.8.5 y DataStore 1.3.0. Funcionan con el Kotlin integrado de AGP 9.3.3, sin el plugin kotlin-android.
- `kotlinx-serialization` está forzado en 1.8.1 con `constraints` en `app/build.gradle.kts`. Navigation trae 1.7.3 y room-testing necesita 1.8.1; sin esto, el test del esquema falla con `AbstractMethodError`.

## 5. Resultados de las mediciones

Datos completos en `Pruebas/Mediciones en dispositivo.md` (20 lecturas, Samsung SM-S731B, Android 17).

- **Tasa de muestreo:** 44 100,2 Hz medidos, error de 0,01 ¢. No hace falta corrección en este equipo.
- **Precisión con generador:** YIN y FastYin dan ~0 ¢ y 100 % de lecturas dentro de ±2 ¢ en A2, G3, F#1, E2, E4 y E5, con onda sierra y sinusoidal.
- **Tiempo de proceso (p95):**
  - YIN: 16–18 ms;
  - FastYin: 8–10 ms;
  - MPM: 17,7 ms.
  - El hop es de 23,2 ms. Latencia estimada p95: 103–112 ms, contra un objetivo de ≤ 300 ms; falta medirla de verdad.
- **B0 con tono puro: no medible** con el equipo disponible. Con −48 dBFS la app mostró valores erróneos en lugar de «señal débil». Con onda sierra sí se detecta.
- **Fuente de audio** en este teléfono: `VOICE_RECOGNITION`. MPM se descartó.
- **Persistencia (emulador):** guardado máximo 43,6 ms y lectura de 20 perfiles 19,5 ms; el objetivo es < 100 ms.

## 6. Pendientes, en orden sugerido

**Cierre en el Modo Pro en el Huawei Y9 Prime 2019 (30/11):** el informe (Android 10, API 29, crash de las 15:59 con la APK anterior, leído del búfer `crash`) muestra `SQLiteCantOpenDatabaseException` (código 14 `SQLITE_CANTOPEN`, OS error 2 `ENOENT`) al abrir Room por primera vez (`TriggerBasedInvalidationTracker.syncTriggers`). Es la segunda sospecha, no el audio. `ENOENT` indica que falta la carpeta `databases/` o la de datos de la app; falta saber por qué (¿app movida a la tarjeta SD?, ¿datos borrados por el optimizador de EMUI?). El informe llegó cortado: pedir el completo, cuyo «log reciente» puede traer avisos `ContextImpl: Failed to ensure …`. Ya no se cierra (30/11, ver «Errores del almacenamiento»): falta pasarle la APK nueva y conocer la causa. Informe completo (17:05): tres cierres iguales (15:59:11, 15:59:29, 16:12:36), o sea que el error se repite cada vez que entra al Pro y no es algo de una sola vez. EMUI solo deja ver en el log los mensajes de nivel E (error), así que el aviso de `ContextImpl` (nivel W) sobre la carpeta no aparece; el resto son ruido de EMUI (`HwActivityThreadImpl`, `AwareLog`). La causa sigue sin saberse: hace falta un diagnóstico de las carpetas de la app (`dataDir`, `databases/`, `filesDir`, `sourceDir`) generado en el propio teléfono. El riesgo de que «Descartar» cerrara la app si la carpeta de datos no se puede escribir quedó resuelto el 01/12.

**Pruebas en el teléfono (persistencia y RF05):**
- Confirmado por el usuario el 01/12: la persistencia con Room funciona en el teléfono y el código para compartir se pasó bien entre dos dispositivos distintos.
1. Opcional: correr los tests de Room en el teléfono para tener los tiempos reales de guardado y lectura (`ANDROID_SERIAL=R5CY845Q86T`, solo con su OK). Hoy los tiempos son del emulador.

**Decisiones de la app (resueltas el 01/12):**
- Nivel mínimo de señal: −42 dBFS (implementado). Falta confirmarlo con el bajo de 5 cuerdas.
- Selector de fuente de audio en la calibración: **no se hace** (decisión del usuario). Queda como limitación: la fuente es UNPROCESSED si el equipo la declara y si no VOICE_RECOGNITION.

**Afinador cromático (30/11, falta probarlo en el teléfono):** en el emulador se verificó la pantalla, la referencia guardada al reabrir y, en el Pro, fijar, repetir el tono y el botón de automático. La lectura con sonido real solo está cubierta por los tests.

**Tono de referencia (implementado el 29/11, falta probarlo en el teléfono):**
- Escucharlo en el parlante del teléfono, sobre todo los graves (B0, E1).
- Mencionarlo en el documento de la preentrega como mejora de RF01 (feedback del sistema).

**Mejoras opcionales:**
- Hechas el 01/12: renombrar perfiles y `SavedStateHandle`.
- Descartada por el usuario el 01/12: que TunAR aparezca en el menú «Compartir» de Android.
- Sin decidir: tests instrumentados de la interfaz.

**Mediciones postergadas por el usuario:** instrumento real (guitarra, bajo de 5, 8 cuerdas), ruido moderado y alto, latencia real (30 tonos grabando la pantalla) y referencia de 432 Hz. Con instrumento real también se decide si bajar la tolerancia del Modo Pro.

**Cierre de la Fase 1:**
6. Informe de pruebas a partir de las mediciones, solo cuando el usuario lo pida.
7. Documento de la preentrega:
   - agregar RF05 como requisito propio;
   - **reescribir RF03** y su criterio de aceptación: el Modo Básico ya no es «afinación estándar»; es un afinador cromático con referencia ajustable. Hay un texto propuesto en `TunAR - Decisiones, criterios y plan Fase 1.md` (sección 2). También cambian «modo de afinación estándar» (sección 8), «modos escalables (básico y pro)» (sección 7) y la barra «Basic / Pro» (sección 12);
   - corregir «compartir perfiles a través de la red» en fuera de alcance y en Offline First (el código se comparte como texto por otras apps, sin servidor);
   - corregir «temperamentos históricos» para la justa y la pitagórica, que no son temperamentos;
   - RF02: la referencia es una sola por perfil;
   - tecnologías: Hilt y DataStore;
   - flujo de pantallas con guardar, «Mis perfiles» e importar;
   - alcance por fases, nota de proyecto individual, diagrama de arquitectura visual y título de la sección 15 duplicado.
8. README:
   - tiene capturas de ejemplo;
   - ya describe los modos Cromático y Pro (30/11);
   - falta mencionar Hilt, DataStore, el código para compartir, cómo correr los tests y las limitaciones conocidas.
9. Rediseño en Figma, que hace el usuario: flujo de afinación y sus estados de error, más las pantallas nuevas y sus estados (lista vacía, error al importar, confirmar reemplazo y borrado).
10. PR de `fase-1` hacia `main`.

**Revisión de buenas prácticas (01/12):** se revisó todo el repositorio contra los apuntes de la cátedra. Cumple el stack y las convenciones (capas, `StateFlow`, `collectAsStateWithLifecycle`, Room, DataStore, Hilt, `SavedStateHandle`). Se corrigió:
1. **Estado sellado del Pro:** `TunerUiState(content, message)` con `TunerContent` = `Loading` / `StorageUnavailable` / `Ready(...)`, en lugar del booleano `storageUnavailable`. Agrega el estado de carga (antes se mostraba el Estándar hasta que Room respondía). La pantalla separa el contenido en `ProContent`. Los tests usan la extensión `TunerViewModel.ready`.
2. **Errores de escritura de DataStore** (ver «Errores del almacenamiento»).
3. **Errores del micrófono:** `TunerDisplay.Error(cause: MicError)` con `BUSY`, `UNAVAILABLE`, `READ_FAILED` y `UNKNOWN`; cada uno con su texto en `strings.xml` (`mic_error_*`). `AudioCaptureException.Busy` es nuevo; el mensaje de las excepciones queda solo como detalle técnico.
4. **Fakes fuera del código de la app** (ver «Datos»).
5. **Filas dañadas** (ver «Errores del almacenamiento»).
6. **Cargar un perfil desde «Mis perfiles»:** la pantalla vuelve al Pro recién cuando el perfil quedó guardado, con el evento `ProfilesEvent.ProfileLoaded` (`SharedFlow`, recolectado con `repeatOnLifecycle(STARTED)`). Antes volvía en el acto y la escritura se podía cancelar con el ViewModel. Volver de «Mis perfiles» y de la calibración usa `popBackStack(ruta, inclusive = true)`: un doble toque no saca también el Pro.
- Verificado en el emulador: el Pro carga, cargar «Slide» desde «Mis perfiles» vuelve al Pro con ese perfil, y la referencia del cromático sube y baja. El estado de error de la base no se repitió en el emulador: el comando que reemplazaba `databases/` fue bloqueado por un chequeo de seguridad; lo cubren `TunerViewModelTest` y `ProfilesViewModelTest`.
- Quedan como limitaciones o detalles (decisión: declararlos): la versión release sin R8 y con la librería grande de íconos; archivos de `.idea/` todavía en git aunque estén en el `.gitignore`; los apuntes 14 a 16 (TP de robots) en el repositorio; la calibración con varios booleanos y textos en el código (herramienta de medición); faltan un test de interfaz (el apunte 07 pide «prueba de Content») y un test de la traducción `SQLiteException` → `ProfileStorageException`.

**Detalles menores:**
- Los textos de la pantalla de calibración están escritos en el código. Es a propósito: es una herramienta de medición.
- El «–» del estado sin señal se ve como un bloque.
- `applicationId` sigue siendo `com.example.tunar`.
- Aviso del compilador: un `VolumeDown` deprecado en `TunerPanel.kt` (el de la anotación en `TunARApp.kt` se corrigió el 01/12).
- Si el análisis tarda más que un hop, el audio se acumula. Hoy solo se avisa en la calibración.

## 7. Entorno y forma de trabajar

**Proyecto y build:**
- Repo: https://github.com/Juanchi456/TunAR, con las ramas `main` (proyecto base) y `fase-1` (desarrollo).
- Build: AGP 9.3.3, Kotlin 2.2.10, Gradle 9.5, Compose BOM 2026.02.01 (Material 3 1.4.0), minSdk 24, compileSdk/targetSdk 37.
- JDK: `JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"`.

**Comandos:**
- Unitarios: `./gradlew testDebugUnitTest`.
- Instrumentados: `ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest`. La variable evita que corran en el teléfono.

**Emulador:**
- Es el AVD `Pixel_7`. Se arranca con `emulator.exe -avd Pixel_7 -no-snapshot-save -no-boot-anim`, en segundo plano.
- Es una imagen con Play Store, así que no hay `adb root`. Los archivos de la app se ven con `adb shell run-as com.example.tunar ls -R files databases`.
- El teléfono del usuario (`R5CY845Q86T`) suele estar conectado por USB. Usar siempre `adb -s emulator-5554` para no instalar ni tocar nada en el teléfono por error.

**Pruebas de la interfaz por adb:**
- `uiautomator dump /dev/tty` y `input tap` sobre el centro de los `bounds`, buscando por `text` o `content-desc` de cada nodo.
- En Git Bash usar `PYTHONUTF8=1`, por los acentos, y `MSYS_NO_PATHCONV=1`, para las rutas de `adb shell`.
- Los heredocs muy largos con Python fallan: conviene escribir el script en un archivo.

**Respaldo con `bmgr`:**
- Usar el transporte `com.android.localtransport/.LocalTransport` con `settings put secure backup_local_transport_parameters "is_encrypted=true"`.
- La app no puede estar detenida con `force-stop`: si lo está, el respaldo responde «Backup is not allowed».
- Al terminar, volver al transporte de Google y dejar `bmgr enable false`.

**Otros:**
- Log de la app: etiqueta `TunAR-Audio`, que indica la fuente de audio elegida.
