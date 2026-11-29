# Contexto para Claude — estado del proyecto

Resumen de la conversación de desarrollo del 18 y 28 de noviembre de 2026, para retomar en una conversación nueva.
Leer junto con `TPOA_2026.md` (consigna), `Clases y Definiciones de la catedra/00_INDICE_Y_CONTEXTO.md` (stack y criterios de la cátedra), `TunAR - Decisiones, criterios y plan Fase 1.md` (plan) y `Pruebas/Mediciones en dispositivo.md` (datos medidos).

Última actualización: 2026-11-28.

## 1. Preferencias del usuario

- Conversación en español.
- **Nunca** agregar a Claude como coautor (sin `Co-Authored-By` ni atribuciones) en commits o PRs. El historial ya se reescribió para quitarlo.
- Commitear solo cuando el usuario lo pida. Los cambios del 28/11 se commitearon ese día en `fase-1` (sin push).
- Cuando pega lecturas de calibración: agregarlas a `Pruebas/Mediciones en dispositivo.md` tal cual (tabla + informe original), **sin análisis ni conclusiones**. El informe de pruebas se hace solo cuando lo pida.
- Prefiere hacer pocas mediciones: se descartaron tonos intermedios.
- No hay un segundo teléfono de otra gama; se declara como limitación.

## 2. Qué está implementado (rama `fase-1`)

Pasos 1 a 4 del plan de la Fase 1 y la persistencia de la Fase 1b, en un único módulo Android con capas por paquete:

- **Dominio** (`domain/`): `Pitch`/`NoteName` (MIDI, rango B0–E5), `TuningProfile` inmutable (4 a 8 cuerdas, referencia 400–480 Hz, sistema de afinación, tónica y ajuste manual por cuerda), `TuningSystem` (igual, justa y pitagórica, como tablas de razones), `TuningMath`, presets Estándar/Drop D/Open D, `AnalyzePitchUseCase` (tolerancia de afinado ±5 ¢, a ratificar), `ObservePitchUseCase` (con `frames()` para la calibración), `EditProProfileUseCase` (con Mutex), casos de uso de la biblioteca (`SaveProfileUseCase`, `DeleteProfileUseCase`, `ExportProfileUseCase`, `ImportProfileUseCase`), `ProfileName` (reglas del nombre), `ProfileShareCode` (formato del código, versión 1), `PitchSignalFilter` (mediana de 5, confirmación de saltos, histéresis), `CalibrationStats`.
- **Datos** (`data/`): `MicrophoneDataSource` (AudioRecord PCM 16 bits; fuente UNPROCESSED si el equipo la declara, si no VOICE_RECOGNITION; medición de tasa con AudioTimestamp), `PitchAnalyzer` (ventana deslizante sobre TarsosDSP 2.5 desde su repo Maven oficial), **Room** para perfiles (`data/local/`: `ProfileEntity` 1–N `ProfileStringEntity` con FK en cascada, `ProfileDao`, `TunarDatabase` versión 1 con esquema exportado en `app/schemas/`, mappers) y `RoomTuningProfileRepository`. La configuración de detección se guarda con **Preferences DataStore** (`DataStoreDetectionConfigRepository` y `DetectionConfigPreferences`, con versión de claves y valores por defecto si algo falta o no es válido).
- **Presentación** (`presentation/`): Compose + Material 3, barra Básico/Pro, `TunerViewModel` (micrófono abierto solo mientras se observa), todos los estados de la pantalla, edición Pro (nota/octava y ajuste fino por cuerda, 4–8 cuerdas, referencia, sistema y tónica), pantalla de **Calibración** (desde el ícono de matraz del Modo Pro) con informe copiable, botón **Guardar** y diálogo con nombre en el Modo Pro, y pantalla **Mis perfiles** (cargar, compartir, importar, borrar con deshacer).
- DI con **Hilt** en `di/AppModule.kt` (los casos de uso se proveen ahí para que el dominio no dependa de Hilt). `TunerViewModel` usa inyección asistida para el modo.
- Tests: 63 unitarios (dominio, ViewModel, código para compartir, biblioteca de perfiles, configuración en DataStore, banco sintético `PitchDetectionBenchTest` que genera `app/build/reports/calibration-bench.md`) y 4 instrumentados de Room (`app/src/androidTest/`, se corren con `ANDROID_SERIAL=emulator-5554`).

## 3. Cambios del 28/11 (commiteados en `fase-1`, sin push)

- La calibración ahora registra ventanas crudas: duración, % con altura / sin altura / silencio, nivel con señal y en silencio (dBFS) y avisos de «señal poco clara». Archivos: `CalibrationStats.kt`, `Detection.kt` (`PitchFrame`), `ObservePitchUseCase.kt`, `CalibrationViewModel.kt`, `CalibrationScreen.kt`, tests `CalibrationStatsTest.kt` y `ObservePitchUseCaseTest.kt`.
- Documentos nuevos: `Pruebas/Mediciones en dispositivo.md` y este archivo.
- Archivos de `.idea/` modificados por Android Studio: `deploymentTargetSelector.xml` y `deviceManager.xml` deberían ir al `.gitignore`; `vcs.xml` se puede commitear.

## 4. Resultados de las mediciones hasta ahora

Datos completos en `Pruebas/Mediciones en dispositivo.md` (20 lecturas, Samsung SM-S731B, Android 17). Puntos clave:

- **Tasa de muestreo**: 44 100,2 Hz medidos, error 0,01 ¢. No hace falta corrección en este equipo.
- **Precisión con generador**: YIN y FastYin dan ~0 ¢ y 100 % dentro de ±2 ¢ en A2, G3, F#1, E2, E4, E5 (onda sierra y sinusoidal).
- **Tiempo de proceso (p95)**: YIN 16–18 ms (≈ 75–80 % del hop de 23,2 ms); FastYin 8–10 ms (≈ 35–45 %); MPM 17,7 ms en A2. Latencia estimada p95: 103–112 ms (objetivo ≤ 300 ms; falta medirla de verdad).
- **Huecos de FastYin**: en el teléfono, con sinusoidal, las ventanas sin altura rondan el 1 %, igual que YIN. El problema del banco sintético en G3 no se reproduce.
- **B0 con tono puro: no medible** con el equipo disponible (parlante bluetooth insuficiente; con auriculares de estudio el micrófono no lo capta). Con señal de −48 dBFS la app mostró valores erróneos (+40 ¢, «otra nota») en lugar de «señal débil». B0 sí se detectó con onda sierra (lecturas 3 y 4).
- **Fuente de audio** en este teléfono: `VOICE_RECOGNITION` (no declara UNPROCESSED). Android solo garantiza respuesta plana desde 100 Hz.
- **MPM**: preciso en A2, pero no detecta B0 (en el banco sintético, nada por debajo de E2) y es tan lento como YIN. Se descarta.

## 5. Pendientes, en orden sugerido para seguir

**Decisiones de la app que esperan el visto bueno del usuario** (propuestas, no implementadas):
1. ~~FastYin como algoritmo por defecto~~: hecho el 28/11 (`DetectionConfig.algorithm`). El banco sintético ahora verifica YIN y FastYin.
2. **Nivel mínimo de señal** para mostrar una lectura (algo entre −48 dBFS, donde falló B0, y −31,6 dBFS, donde F#1 anduvo bien), para cumplir el criterio de «señal débil» en lugar de un valor erróneo.
3. **Selector de fuente de audio en la calibración** (VOICE_RECOGNITION / UNPROCESSED / MIC) para comparar el nivel en graves. Marcado como pendiente.

**Sistemas de afinación y ajuste fino: implementados el 28/11 (commit ad22e21)** (antes de Room, así el esquema nace con los campos definitivos):
- `TuningSystem` con temperamento igual, entonación justa (5 límite) y pitagórica. Cada sistema es una tabla de 12 razones medidas desde la **tónica** del perfil (por defecto, la nota de la cuerda más grave; no se mueve al agregar o quitar cuerdas). La tónica se afina como en temperamento igual y el resto se corre según su razón.
- Razones elegidas: justa con séptima menor 16/9 (dos cuartas superpuestas, como E→A→D) y tritono 45/32; pitagórica como cadena de quintas de −5 a +6 (tritono 729/512).
- Ajuste manual por cuerda (`centsOffset`, de −50 a +50 ¢, redondeado a 0,1 ¢) que se suma al desvío del sistema.
- Con un objetivo corrido más de medio semitono, la nota grande muestra la de la cuerda y no la vecina temperada; el rango B0–E5 se amplía si algún objetivo queda afuera.
- Un perfil coincide con un preset solo si coinciden sistema, ajustes y (si el sistema la usa) tónica.
- Interfaz: en edición, botones segmentados Igual/Justa/Pitagórica y menú de tónica; al tocar una cuerda, el editor suma «Ajuste fino» (±1 y ±0,1 ¢, «Sin ajuste») y muestra el desvío del sistema y el total. Las cuerdas y la línea del objetivo muestran el desvío. Probado en el emulador.
- Forma parte de RF02 (configurar el esquema de afinación).
- Contenido del perfil y del código para compartir: versión del formato, nombre, cuerdas, referencia, sistema, tónica y céntimos. No viajan: id, fechas, configuración de detección ni corrección de tasa.
- Limitación a declarar: con la tolerancia de afinado de ±5 ¢, los desvíos chicos (quintas y cuartas: ±2 ¢) no cambian el estado «afinado». Ratificar o bajar la tolerancia del Modo Pro cuando se mida con instrumento real.

**Room, Hilt y código para compartir: implementados el 28/11.**
- Versiones: KSP 2.3.14, Hilt 2.60.1, androidx.hilt 1.4.0, Room 2.8.5. Funcionan con el Kotlin integrado de AGP 9.3.3 (sin el plugin kotlin-android). Se fuerza kotlinx-serialization 1.8.1 con un `constraints` porque Navigation trae 1.7.3 y room-testing necesita 1.8.1 (si no, el test de esquema falla con `AbstractMethodError`).
- Tres tipos de perfil: presets incluidos (en el código, de solo lectura), perfiles guardados (Room) y el **perfil de trabajo** del Modo Pro, que se guarda en Room en cada edición en la fila con id `working` (las consultas de la lista la excluyen). Así RF03 se cumple también al reabrir la app y no se pierde nada si el sistema la cierra.
- Guardar: nombre normalizado, de 1 a 30 caracteres, único sin distinguir mayúsculas y distinto de los presets incluidos. Si ya existe, el diálogo pide confirmar el reemplazo (se conserva el id). Se propone el nombre del perfil cargado, salvo que sea un preset incluido.
- Código: `TUNAR1-` + Base64 URL de un formato binario (referencia en décimas de Hz, sistema con código fijo, tónica, cuerdas como MIDI + décimas de céntimo, nombre UTF-8 y control CRC-32 de 16 bits). Unos 60 caracteres para 6 cuerdas. Se encuentra aunque venga dentro de un mensaje. Errores: no es un código, versión más nueva, mal copiado, contenido inválido. Importar siempre crea un perfil nuevo; si el nombre existe se agrega « (2)».
- La referencia se redondea a 0,1 Hz al editarla (así el código la conserva igual).
- Mediciones del test instrumentado en el emulador: guardado máx. 43,6 ms y lectura de 20 perfiles 19,5 ms (objetivo < 100 ms). Falta repetirlo en el teléfono.
- Probado en el emulador: guardar, reemplazar, persistencia tras `force-stop`, compartir (menú de Android), importar con un carácter mal (error) y bien, borrar con deshacer, estado vacío y cargar desde la lista.

**Mediciones** (lista detallada en `Pruebas/Mediciones en dispositivo.md`):
4. Tonos puros con generador: completos (B0 no medible). Postergadas por el usuario: instrumento real (guitarra, bajo de 5, 8 cuerdas), ruido moderado y alto, latencia real (30 tonos grabando la pantalla; con bluetooth medir desde el sonido, no desde el clic), referencia 432 Hz.

**Plan de la Fase 1, paso 5 (cierre):**
5. Informe de pruebas a partir de las mediciones (solo cuando el usuario lo pida).
6. Actualizar el documento de la preentrega: alcance por fases, RF05, nota de proyecto individual, diagrama de arquitectura visual, título de la sección 15 duplicado.
7. README (todavía tiene capturas de ejemplo y presenta Room como implementado).
8. Rediseño en Figma del flujo de afinación y sus estados de error (lo hace el usuario).
9. PR de `fase-1` hacia `main`.

**Fase 1b (la consigna exige persistencia en la entrega final):**
10. ~~Room para perfiles (RF04) y código para compartir (RF05)~~: hecho el 28/11.
11. ~~Configuración de detección y corrección de tasa con DataStore~~: hecho el 28/11. Si nunca se calibró no se guarda nada y rigen los valores por defecto del código; al cambiar algo se guarda la configuración completa. La pantalla de calibración tiene «Restablecer valores por defecto» (conserva la corrección de tasa medida). Probado en el emulador con cierre forzado.
    - El respaldo de Android (en la nube y al pasar a un teléfono nuevo) incluye los perfiles pero **excluye la configuración de detección** (`res/xml/backup_rules.xml` y `data_extraction_rules.xml`). Verificado el 29/11 en el emulador con `bmgr` y el transporte local: respaldo, borrado de datos y restauración devuelven la base de perfiles y no el archivo de DataStore. Para repetirlo, la app no tiene que estar detenida (`force-stop`) y el transporte local necesita `backup_local_transport_parameters is_encrypted=true`.
12. Documento de la preentrega: agregar RF05 (compartir e importar perfiles con un código) como requisito propio y corregir la contradicción de «compartir perfiles a través de la red» en fuera de alcance y en Offline First (el código se comparte como texto por otras apps, sin servidor). Decisión del usuario (28/11): está bien tener más de 4 requisitos aunque la consigna pida entre 3 y 4.

**Detalles menores:** textos de la pantalla de calibración escritos en el código; el «–» del estado sin señal se ve como un bloque; `applicationId` sigue siendo `com.example.tunar`; no hay tests instrumentados de UI; si el análisis tarda más que un hop el audio se acumula (hoy solo se avisa en la calibración).

## 6. Entorno

- Repo: https://github.com/Juanchi456/TunAR — ramas `main` (proyecto base) y `fase-1` (desarrollo).
- Build: AGP 9.3.3, Kotlin 2.2.10, Compose BOM 2026.02.01 (Material 3 1.4.0), KSP 2.3.14, Hilt 2.60.1, Room 2.8.5, minSdk 24, JDK de Android Studio.
- Tests instrumentados: `ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest` (la variable evita que corran en el teléfono).
- Emulador: AVD `Pixel_7`. El teléfono del usuario (`R5CY845Q86T`) suele estar conectado por USB: usar siempre `adb -s emulator-5554` para no instalar ni tocar nada en el teléfono por error. El 28/11 un `adb install` sin `-s` instaló la app en el teléfono.
- Log de la app: etiqueta `TunAR-Audio` (fuente de audio elegida).
