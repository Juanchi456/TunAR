# Contexto para Claude — estado del proyecto

Resumen de las conversaciones de desarrollo del 18, 28, 29 y 30 de noviembre y del 1 de diciembre de 2026, para retomar en una conversación nueva.
Leer junto con:
- `TPOA_2026.md`: la consigna.
- `Clases y Definiciones de la catedra/00_INDICE_Y_CONTEXTO.md`: stack y criterios de la cátedra. El stack fijado está en `CLAUDE.md`.
- `TunAR - Decisiones, criterios y plan Fase 1.md`: decisiones, criterios de calidad y plan.
- `Pruebas/Informe de pruebas.md`: resultados y conclusiones de las pruebas (hecho el 01/12).
- `Pruebas/Mediciones en dispositivo.md`: datos crudos medidos (34 lecturas).

Última actualización: 2026-12-01, al cerrar la conversación. **La entrega final es el 2026-12-01 (hoy).** La app está terminada; lo que falta es documentación (sección 6).

## 1. Preferencias del usuario

- Conversación en español.
- **Nunca** agregar a Claude como coautor (sin `Co-Authored-By` ni atribuciones) en commits o PRs.
- **Commitear solo cuando el usuario lo pida.** No hacer push salvo que lo pida. Antes de pushear, verificar que los commits no tengan coautoría.
- Las cuestiones de alcance y de producto las decide el usuario: proponer con una recomendación y esperar el visto bueno antes de implementar algo que cambie el comportamiento de la app.
- Textos de la app cortos, sin la oración extra típica de un LLM.
- Decisión del 28/11: está bien tener **más de 4 requisitos funcionales** (hay 5) aunque la consigna pida entre 3 y 4.
- Mediciones: **terminadas el 01/12**, no se mide nada más. Si pega lecturas, agregarlas a `Pruebas/Mediciones en dispositivo.md` tal cual (tabla + informe original), sin análisis.
- Informe de pruebas: las pruebas que no se hicieron por falta de equipamiento se declaran como tales, con el equipo que faltó (sección 7 del informe). Las que no se hicieron por otros motivos (E5 con la guitarra, E2 con YIN, referencia de 432 Hz) **no aparecen** en el informe.

## 2. Estado del repositorio

- Rama `fase-1`, pusheada a GitHub hasta `cc4be8c`. `main` tiene solo el proyecto base: falta el PR.
- Commits del 01/12:
  - `1deb957` errores del almacenamiento en «Mis perfiles» y «Descartar»;
  - `b4fce19` umbral de −42 dBFS, `SavedStateHandle` y renombrar perfiles;
  - `abf2364` documentación (estado del repositorio en el contexto);
  - `cc4be8c` arreglos de la revisión de buenas prácticas.
- **Sin commitear al cerrar la conversación:** `Pruebas/Informe de pruebas.md` (nuevo), las lecturas 21 a 34 en `Pruebas/Mediciones en dispositivo.md`, este contexto y el documento de decisiones. Preguntar al usuario si los commitea.
- Commits anteriores relevantes: `4320080` afinador cromático; `0800411` cuerdas en verde y tono de referencia; `bb1fac5` respaldo; `0d82ab9` FastYin y DataStore; `005a699` Room, Hilt y código para compartir; `ad22e21` sistemas de afinación.
- Algunos archivos de `.idea/` (`vcs.xml`, `misc.xml`, `gradle.xml` y otros) siguen en git aunque estén en el `.gitignore`. Se decidió dejarlo así.

## 3. Qué está implementado

Un único módulo Android con capas por paquete (Clean Architecture + MVVM). Cumple el stack y las convenciones de la cátedra (revisión completa del 01/12, ver sección 4).

**Requisitos (todos implementados):**
- RF01: capturar y analizar.
- RF02: configurar el esquema, con sistemas de afinación y ajuste fino.
- RF03: modos Cromático y Pro. **Cambio del 30/11:** el Modo Básico (guitarra estándar fija) se reemplazó por un afinador cromático. Contradice el RF03 de la preentrega: hay que explicarlo en la entrega (sección 6).
- RF04: persistir y gestionar perfiles (guardar, cargar, renombrar, borrar con deshacer).
- RF05: compartir e importar perfiles con un código.

**Dominio (`domain/`, Kotlin puro, sin Android ni Hilt):**
- Modelos:
  - `Pitch`/`NoteName`: MIDI, rango B0–E5.
  - `TuningProfile` (inmutable, valida en `init`): 4 a 8 cuerdas, referencia 400–480 Hz redondeada a 0,1, sistema, tónica y ajuste manual por cuerda de ±50 ¢ con resolución 0,1.
  - `TuningSystem`: temperamento igual, justa y pitagórica, como tablas de razones.
  - `ProfileName`: reglas del nombre.
  - `DetectionConfig`: FastYin por defecto; umbral de silencio de −42 dBFS.
  - Excepciones: `ProfileStorageException` (base), `SettingsStorageException` (DataStore) y `AudioCaptureException` (`PermissionMissing`, `Busy`, `Unavailable`, `ReadFailed`; el mensaje es solo un detalle técnico).
- Lógica musical y de señal: `TuningMath`, presets Estándar/Drop D/Open D, `PitchSignalFilter`, `TunedStringsTracker`, `CalibrationStats`.
- Casos de uso: `AnalyzePitchUseCase` (tolerancia ±5 ¢, contra las cuerdas del perfil), `AnalyzeNoteUseCase` (nota temperada más cercana, para el cromático), `ObservePitchUseCase`, `EditProProfileUseCase` (con Mutex; incluye `followRename`), `SaveProfileUseCase`, `RenameProfileUseCase`, `DeleteProfileUseCase` (con deshacer), `ExportProfileUseCase` e `ImportProfileUseCase`.
- `ProfileShareCode`: formato del código, versión 1.
- Interfaces de repositorios en `domain/repository/Repositories.kt`.

**Datos (`data/`):**
- Audio: `MicrophoneDataSource` (AudioRecord PCM 16 bits; UNPROCESSED si el equipo la declara y si no VOICE_RECOGNITION; mide la tasa con AudioTimestamp), `PitchAnalyzer` (TarsosDSP 2.5), `AudioRepositoryImpl`, `PluckedStringSynth` + `AudioTrackTonePlayer` (tono de referencia).
- Room (`data/local/`):
  - `ProfileEntity` 1–N `ProfileStringEntity`, con clave foránea en cascada; `ProfileDao` guarda cada perfil en una transacción y conserva la fecha de creación.
  - `TunarDatabase` versión 1, esquema exportado en `app/schemas/`.
  - Mappers: `toDomainOrNull()` devuelve `null` si una fila no forma un perfil válido; la lista la omite y el perfil de trabajo vuelve al estándar.
  - `RoomTuningProfileRepository` traduce `SQLiteException` a `ProfileStorageException`.
- DataStore:
  - `DataStoreDetectionConfigRepository` + `DetectionConfigPreferences` (archivo `detection_config`, sin respaldo). Claves en **versión 2**: una configuración guardada en la versión 1 con −50 dBFS pasa a −42; cualquier otro valor se respeta.
  - `DataStoreChromaticReferenceRepository`: referencia del cromático (archivo `user_preferences`, con respaldo).
  - Calificadores de Hilt `@DetectionPreferences` y `@UserPreferences`.
  - Lectura tolerante a errores; las escrituras traducen `IOException` a `SettingsStorageException`.
- Diagnóstico (solo debug): `CrashLogRepository` guarda el stack trace y el log de los cierres; ignora los errores de archivos.
- Los repositorios en memoria (*fakes*) están en `test/.../data/repository/InMemoryRepositories.kt`, no en la app.

**Presentación (`presentation/`):**
- Compose + Material 3, una sola Activity con Navigation Compose (rutas `chromatic`, `pro`, `profiles`, `calibration`) y barra Cromático/Pro. Arranca en el cromático. Volver de «Mis perfiles» y de la calibración usa `popBackStack(ruta, inclusive = true)`.
- `MicSession` (`presentation/tuner/MicSession.kt`): permiso, reintento y flujo del micrófono, compartidos por el cromático y el Pro. El micrófono está abierto solo mientras la pantalla se observa. Errores: `TunerDisplay.Error(cause: MicError)` con `BUSY`, `UNAVAILABLE`, `READ_FAILED` y `UNKNOWN`, cada uno con su texto `mic_error_*`.
- **Cromático** (`presentation/chromatic/`): nota más cercana, referencia del La4 con −/+ (400–480 Hz, de a 1 Hz). Si no puede guardar la referencia, snackbar «No se pudo guardar el cambio.».
- **Modo Pro** (`TunerViewModel`, `TunerScreen`):
  - Estado sellado: `TunerUiState(content, message)` con `TunerContent` = `Loading` / `StorageUnavailable` / `Ready(...)`. La pantalla separa el contenido listo en `ProContent`.
  - Si no puede leer los perfiles: «No se pudieron cargar las afinaciones» con «Reintentar», sin abrir el micrófono. Si un cambio no se puede guardar: snackbar.
  - Tono de referencia: tocar una cuerda la fija y hace sonar su nota objetivo; tocarla otra vez repite el tono. El botón «A» de la barra superior vuelve a la detección automática. Mientras suena el tono, y 250 ms después, se ignoran las lecturas del micrófono.
  - Cuerdas afinadas en verde: una cuerda afinada 0,5 s seguidos se marca; la marca se borra al salir de la pantalla (no al rotar).
  - Edición: nota, octava y ajuste fino por cuerda; 4 a 8 cuerdas; referencia; sistema y tónica. «Guardar» con validación y confirmación de reemplazo. Selector con «Incluidos», «Mis perfiles» y «Administrar perfiles…».
- **Mis perfiles** (`ProfilesViewModel`, `ProfilesScreen`):
  - Lista sellada `ProfileList` = `Loading` / `Loaded` / `Unavailable` (con «Reintentar»).
  - Cargar, renombrar (lápiz; rechaza un nombre de otro perfil en lugar de reemplazarlo), compartir con el menú de Android, importar pegando el código y borrar con confirmación y deshacer.
  - Cargar un perfil emite `ProfilesEvent.ProfileLoaded` (`SharedFlow`, recolectado con `repeatOnLifecycle(STARTED)`): la pantalla vuelve al Pro recién cuando el perfil quedó guardado.
  - Los errores de escritura se avisan; importar sin poder guardar deja el diálogo abierto con el código.
- **Estado ante la muerte del proceso (`SavedStateHandle`):** en el Pro, cuerda fijada, modo edición, selector de nota abierto y nombre del diálogo de guardar; en «Mis perfiles», textos de los diálogos de importar y renombrar. Verificado en el emulador con `am kill`.
- **Calibración** (ícono de matraz del Modo Pro): herramienta de medición con informe copiable y «Restablecer valores por defecto». Sus textos están en el código a propósito.
- **Informe de cierres** (solo debug): `CrashReportDialog` ofrece compartir o descartar el informe del último cierre.

**Inyección de dependencias:** Hilt, en `di/AppModule.kt`. Los casos de uso se proveen con `@Provides`.

**Respaldo de Android:** se respaldan los perfiles y la referencia del cromático; se excluye la configuración de detección, que es propia de cada teléfono. Verificado con `bmgr`.

**Tests:**
- 115 unitarios: dominio, sistemas de afinación, código para compartir, biblioteca de perfiles (incluido renombrar), DataStore sobre archivos reales (incluida la migración del umbral), mappers de Room, ViewModels con repositorios *fake* (incluidos los errores del almacenamiento, `SavedStateHandle` y el evento de «Mis perfiles»), informe de cierres y banco sintético `PitchDetectionBenchTest`.
  - `FlakyProfiles` (`test/.../presentation/FlakyProfiles.kt`): repositorio que falla, compartido por los tests de los ViewModels.
  - `TunerViewModelTest` usa la extensión `TunerViewModel.ready` para leer el contenido listo.
- 4 instrumentados de Room (`app/src/androidTest/`): 20 perfiles al reabrir, perfil de trabajo, cascada y esquema. Pasaron en el emulador el 01/12.

## 4. Decisiones de diseño a recordar

**Perfiles:**
- Tres tipos: presets incluidos (en el código, de solo lectura), perfiles guardados (Room) y **perfil de trabajo** del Modo Pro (fila `working` de Room, que la lista excluye; se guarda en cada edición, así RF03 se cumple al reabrir la app).
- El perfil de trabajo conserva el nombre del perfil del que se cargó; ese nombre se propone al guardar, salvo que sea un preset.
- Nombres: de 1 a 30 caracteres, normalizados, únicos sin distinguir mayúsculas (sí distingue tildes) y distintos de los presets.
- Reemplazar o renombrar conserva el id.
- Coincidencia con un preset: cuerdas, ajustes, referencia y sistema; la tónica solo si el sistema la usa.

**Sistemas de afinación:**
- La tónica se afina como en temperamento igual a partir del La4; cada cuerda se corre según su razón con la tónica. Por defecto, la tónica es la cuerda más grave.
- Justa: séptima menor 16/9 y tritono 45/32. Pitagórica: cadena de quintas de −5 a +6.
- Limitación: con la tolerancia de ±5 ¢, los desvíos de ±2 ¢ (quintas y cuartas) no cambian el estado «afinado».

**Código para compartir:** `TUNAR1-` + binario en Base64 URL con CRC de 16 bits (~60 caracteres para 6 cuerdas). Se encuentra dentro de un mensaje. Importar siempre crea un perfil nuevo (« (2)» si el nombre existe). Viajan nombre, cuerdas, ajustes, referencia, sistema y tónica.

**Detección (confirmada con las pruebas del 01/12):**
- FastYin, buffer 4096 (93 ms), hop 1024 (23,2 ms), umbral 0,15, probabilidad mínima 0,80.
- Umbral de silencio de −42 dBFS: las cuerdas reales llegaron entre −16 y −30 dBFS y el fondo en silencio entre −48 y −61. Con 60 dB de ruido, sin tocar, muestra «señal débil».
- Tolerancia de afinado de ±5 ¢: se mantiene (desvío de las cuerdas reales de 1,5 a 2,4 ¢).
- Si nunca se calibró, rigen los valores por defecto. «Restablecer» conserva la corrección de tasa.
- La fuente de audio no se elige (decisión del usuario): UNPROCESSED si el equipo la declara, si no VOICE_RECOGNITION.

**Revisión de buenas prácticas (01/12):** se revisó todo el repositorio contra los apuntes de la cátedra. Se corrigieron el estado sellado del Pro, los errores de escritura de DataStore, los textos de error del micrófono, los *fakes* en el código de la app, las filas dañadas de la base y la navegación al cargar un perfil. Se decidió declarar, sin corregir:
- la versión release sin R8 y con la librería grande de íconos;
- los archivos de `.idea/` en git;
- los apuntes 14 a 16 (TP de robots) en el repositorio;
- la calibración con varios booleanos y textos en el código;
- la falta de un test de interfaz (el apunte 07 pide «prueba de Content») y de un test de `SQLiteException` → `ProfileStorageException`.

**Versiones de build:** KSP 2.3.14, Hilt 2.60.1, androidx.hilt 1.4.0, Room 2.8.5 y DataStore 1.3.0, con el Kotlin integrado de AGP 9.3.3. `kotlinx-serialization` forzado en 1.8.1 con `constraints` (room-testing lo necesita).

## 5. Resultados de las pruebas

Detalle y conclusiones en `Pruebas/Informe de pruebas.md`. Resumen:
- Generador: error medio ≤ 0,97 ¢ y ≥ 99,4 % dentro de ±2 ¢ de F#1 a E5; B0 solo con onda sierra (con tono puro, el parlante no lo reproduce).
- Instrumento real (guitarra y bajo de 4 cuerdas): desvío de 0,7 a 2,4 ¢ de E1 a E4; estabilidad ≤ 1,5 ¢ en 9 de 11 sesiones; con 60 dB de ruido, 97–100 % dentro de ±8 ¢.
- **No cumple el criterio de errores de octava (≤ 2 %):** A1 18,1 %, E4 9,0 %, G2 7,7 %, E2 4,6 %. En el cromático solo muestra la octava equivocada; en el Pro con detección automática puede asignar la lectura a otra cuerda.
- D1 (cuerda aflojada): inestable. B0 no verificado con instrumento.
- FastYin contra YIN en el E1: 6 % contra 43 % de lecturas en otra nota y la mitad de tiempo de proceso.
- Rendimiento: proceso p95 ~8 ms, pipeline ≤ 10,2 ms, latencia estimada ~102 ms (objetivo ≤ 300 ms).
- Persistencia: emulador, guardado máximo 43,6 ms y lectura de 20 perfiles 19,5 ms; el usuario la verificó en su teléfono. Código para compartir probado entre dos dispositivos reales.
- Pruebas no hechas por falta de equipamiento (sección 7 del informe): error absoluto con instrumento (sin afinador de referencia), B0 con tono puro y con instrumento, F#1 con instrumento, ruido alto, latencia de punta a punta y segundo teléfono.

## 6. Pendientes para la entrega final (hoy)

**Esenciales:**
1. **README** (consigna, punto 7.4). Debe permitir que alguien externo entienda qué hace la app, cómo está organizada y cómo ejecutarla. Contenido:
   - qué hace la app y los requisitos alcanzados (RF01 a RF05) con su criterio de aceptación;
   - arquitectura final (capas, flujo de datos, diagrama);
   - tecnologías con su justificación (incluir Hilt y DataStore);
   - instrucciones de ejecución y de tests (`./gradlew testDebugUnitTest`; instrumentados con un emulador);
   - decisiones relevantes;
   - **cambios respecto de la preentrega:** Modo Básico → cromático (RF03), RF05 agregado (5 requisitos), «temperamentos históricos» → sistemas de afinación (la justa y la pitagórica no son temperamentos), el código se comparte como texto sin red;
   - resultados de las pruebas (resumen y enlace al informe);
   - limitaciones conocidas: las de la sección 5, el Huawei Y9 Prime (ver abajo), los errores de octava, un solo teléfono y lo decidido en la revisión de buenas prácticas.
   - Hoy el README está desactualizado: dice YIN (es FastYin), no menciona Hilt, DataStore ni el código para compartir, y sus limitaciones son falsas («temperamentos históricos no integrados»). Ya describe los modos Cromático y Pro y tiene capturas de ejemplo.
2. **PR de `fase-1` hacia `main`.**

**Recomendables:**

3. **Documento de la preentrega** (`Trabajo_Practico_Obligatorio_Preentrega_1.md`), si no alcanza con la sección de cambios del README:
   - agregar RF05;
   - reescribir RF03 (texto propuesto en la sección 2 del documento de decisiones) y lo que depende de él en las secciones 7, 8 y 12;
   - corregir «compartir perfiles a través de la red» y «temperamentos históricos»;
   - aclarar que RF02 tiene una sola referencia por perfil;
   - sumar Hilt y DataStore a las tecnologías;
   - actualizar el flujo de pantallas;
   - alcance por fases, nota de proyecto individual, diagrama de arquitectura visual y título de la sección 15 duplicado.
4. **Preparar la demo:** APK en el teléfono, recorrido problema → escenario → acción → respuesta → valor; repasar el código que pueden preguntar (consigna, punto 8: partes hechas con IA).
5. **Rediseño en Figma** (lo hace el usuario): flujo de afinación con sus estados de error y las pantallas nuevas.

**Sin decidir (proponer, no implementar sin OK):**
- Corregir los errores de octava en el Modo Pro: tomar una lectura que esté a una octava exacta de una cuerda como esa cuerda.
- Tests de interfaz con Compose.

**Huawei Y9 Prime 2019 (Android 10, EMUI):** al entrar al Pro, Room no puede abrir la base (`SQLITE_CANTOPEN`, `ENOENT`), siempre. Desde el 30/11 la app ya no se cierra: muestra el error con «Reintentar». La causa no se conoce (no hay acceso por USB). Se declara como limitación.

**Detalles menores (declarar o dejar):** el `applicationId` sigue siendo `com.example.tunar`; el «–» del estado sin señal se ve como un bloque; queda un aviso del compilador (`VolumeDown` deprecado en `TunerPanel.kt`); si el análisis tardara más que un hop, el audio se acumularía (hoy el pipeline usa menos de la mitad del hop).

## 7. Entorno y forma de trabajar

**Proyecto y build:**
- Repo: https://github.com/Juanchi456/TunAR, ramas `main` (proyecto base) y `fase-1` (desarrollo).
- Build: AGP 9.3.3, Kotlin 2.2.10, Gradle 9.5, Compose BOM 2026.02.01 (Material 3 1.4.0), minSdk 24, compileSdk/targetSdk 37.
- JDK: `JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"`.
- `adb` no está en el PATH: `"$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"`.

**Comandos:**
- Unitarios: `./gradlew testDebugUnitTest`.
- Instrumentados: `ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest`. La variable evita que corran en el teléfono. Desinstala la app al terminar.

**Emulador:**
- AVD `Pixel_7`: `emulator.exe -avd Pixel_7 -no-snapshot-save -no-boot-anim`, en segundo plano. Con poca RAM libre en la PC el emulador puede cerrarse solo; no es una falla de la app.
- Imagen con Play Store: sin `adb root`. Archivos de la app: `adb shell run-as com.example.tunar ls -R files databases`. Un chequeo de seguridad de Claude Code bloquea los `rm -rf` dentro de `run-as sh -c`: para simular la base rota, pedírselo al usuario.
- El teléfono del usuario (`R5CY845Q86T`) suele estar conectado por USB. Usar siempre `adb -s emulator-5554`.
- El búfer `crash` del emulador tiene fallas del Bluetooth de la imagen que no son de TunAR.

**Pruebas de la interfaz por adb:**
- `uiautomator dump /sdcard/ui.xml` y leerlo con `cat` (el volcado a `/dev/tty` vuelve vacío). Borrar el archivo antes de cada volcado para no leer uno viejo.
- `input tap` sobre el centro de los `bounds`, buscando por `text` o `content-desc`.
- En Git Bash: `PYTHONUTF8=1` y `MSYS_NO_PATHCONV=1`.
- Los scripts largos de Python conviene escribirlos en un archivo (los heredocs largos fallan).

**Respaldo con `bmgr`:** transporte `com.android.localtransport/.LocalTransport` con `is_encrypted=true`; la app no puede estar en `force-stop`; al terminar, volver al transporte de Google y `bmgr enable false`.

**Otros:** log de la app con la etiqueta `TunAR-Audio` (fuente de audio elegida).
