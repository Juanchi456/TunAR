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

Pasos 1 a 4 del plan de la Fase 1, en un único módulo Android con capas por paquete:

- **Dominio** (`domain/`): `Pitch`/`NoteName` (MIDI, rango B0–E5), `TuningProfile` inmutable (4 a 8 cuerdas, referencia 400–480 Hz, sistema de afinación, tónica y ajuste manual por cuerda), `TuningSystem` (igual, justa y pitagórica, como tablas de razones), `TuningMath`, presets Estándar/Drop D/Open D, `AnalyzePitchUseCase` (tolerancia de afinado ±5 ¢, a ratificar), `ObservePitchUseCase` (con `frames()` para la calibración), `EditProProfileUseCase`, `PitchSignalFilter` (mediana de 5, confirmación de saltos, histéresis), `CalibrationStats`.
- **Datos** (`data/`): `MicrophoneDataSource` (AudioRecord PCM 16 bits; fuente UNPROCESSED si el equipo la declara, si no VOICE_RECOGNITION; medición de tasa con AudioTimestamp), `PitchAnalyzer` (ventana deslizante sobre TarsosDSP 2.5 desde su repo Maven oficial), repositorios **en memoria** (Room queda para la Fase 1b).
- **Presentación** (`presentation/`): Compose + Material 3, barra Básico/Pro, `TunerViewModel` (micrófono abierto solo mientras se observa), todos los estados de la pantalla, edición Pro (nota/octava y ajuste fino por cuerda, 4–8 cuerdas, referencia, sistema y tónica), pantalla de **Calibración** (desde el ícono de matraz del Modo Pro) con informe copiable.
- DI manual en `di/AppContainer.kt`.
- Tests: 49 unitarios (dominio, ViewModel, banco sintético `PitchDetectionBenchTest` que genera `app/build/reports/calibration-bench.md`).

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
1. **FastYin como algoritmo por defecto** (`DetectionConfig.algorithm`): misma precisión que YIN y la mitad de tiempo de proceso. La evidencia ya alcanza.
2. **Nivel mínimo de señal** para mostrar una lectura (algo entre −48 dBFS, donde falló B0, y −31,6 dBFS, donde F#1 anduvo bien), para cumplir el criterio de «señal débil» en lugar de un valor erróneo.
3. **Selector de fuente de audio en la calibración** (VOICE_RECOGNITION / UNPROCESSED / MIC) para comparar el nivel en graves. Marcado como pendiente.

**Sistemas de afinación y ajuste fino: implementados el 28/11, sin commitear** (antes de Room, así el esquema nace con los campos definitivos):
- `TuningSystem` con temperamento igual, entonación justa (5 límite) y pitagórica. Cada sistema es una tabla de 12 razones medidas desde la **tónica** del perfil (por defecto, la nota de la cuerda más grave; no se mueve al agregar o quitar cuerdas). La tónica se afina como en temperamento igual y el resto se corre según su razón.
- Razones elegidas: justa con séptima menor 16/9 (dos cuartas superpuestas, como E→A→D) y tritono 45/32; pitagórica como cadena de quintas de −5 a +6 (tritono 729/512).
- Ajuste manual por cuerda (`centsOffset`, de −50 a +50 ¢, redondeado a 0,1 ¢) que se suma al desvío del sistema.
- Con un objetivo corrido más de medio semitono, la nota grande muestra la de la cuerda y no la vecina temperada; el rango B0–E5 se amplía si algún objetivo queda afuera.
- Un perfil coincide con un preset solo si coinciden sistema, ajustes y (si el sistema la usa) tónica.
- Interfaz: en edición, botones segmentados Igual/Justa/Pitagórica y menú de tónica; al tocar una cuerda, el editor suma «Ajuste fino» (±1 y ±0,1 ¢, «Sin ajuste») y muestra el desvío del sistema y el total. Las cuerdas y la línea del objetivo muestran el desvío. Probado en el emulador.
- Va dentro de RF02 (no agregar requisitos: la consigna pide entre 3 y 4).
- Contenido del perfil y del código para compartir: versión del formato, nombre, cuerdas, referencia, sistema, tónica y céntimos. No viajan: id, fechas, configuración de detección ni corrección de tasa.
- Limitación a declarar: con la tolerancia de afinado de ±5 ¢, los desvíos chicos (quintas y cuartas: ±2 ¢) no cambian el estado «afinado». Ratificar o bajar la tolerancia del Modo Pro cuando se mida con instrumento real.

**Stack fijado según la cátedra** (ver `CLAUDE.md`): la diferencia con lo implementado es la inyección de dependencias. Hoy es manual (`di/AppContainer.kt`) y la cátedra usa **Hilt**: migrar antes o junto con Room, porque los dos usan KSP. Verificar la compatibilidad de Hilt y KSP con AGP 9.3 y Kotlin 2.2.10 en ese paso. La configuración de detección y la corrección de tasa van a **DataStore**.

**Mediciones** (lista detallada en `Pruebas/Mediciones en dispositivo.md`):
4. Tonos puros con generador: completos (B0 no medible). Postergadas por el usuario: instrumento real (guitarra, bajo de 5, 8 cuerdas), ruido moderado y alto, latencia real (30 tonos grabando la pantalla; con bluetooth medir desde el sonido, no desde el clic), referencia 432 Hz.

**Plan de la Fase 1, paso 5 (cierre):**
5. Informe de pruebas a partir de las mediciones (solo cuando el usuario lo pida).
6. Actualizar el documento de la preentrega: alcance por fases, RF05, nota de proyecto individual, diagrama de arquitectura visual, título de la sección 15 duplicado.
7. README (todavía tiene capturas de ejemplo y presenta Room como implementado).
8. Rediseño en Figma del flujo de afinación y sus estados de error (lo hace el usuario).
9. PR de `fase-1` hacia `main`.

**Fase 1b (la consigna exige persistencia en la entrega final):**
10. Room para perfiles (RF04) con versión de esquema, y código de perfil para compartir (RF05) con número de versión.
11. Persistir también la configuración de detección y la corrección de tasa (hoy se pierden al cerrar la app).

**Detalles menores:** textos de la pantalla de calibración escritos en el código; el «–» del estado sin señal se ve como un bloque; `applicationId` sigue siendo `com.example.tunar`; no hay tests instrumentados de UI; si el análisis tarda más que un hop el audio se acumula (hoy solo se avisa en la calibración).

## 6. Entorno

- Repo: https://github.com/Juanchi456/TunAR — ramas `main` (proyecto base) y `fase-1` (desarrollo).
- Build: AGP 9.3.3, Kotlin 2.2.10, Compose BOM 2026.02.01 (Material 3 1.4.0), minSdk 24, JDK de Android Studio.
- Emulador: AVD `Pixel_7`. El teléfono del usuario (`R5CY845Q86T`) suele estar conectado por USB: usar siempre `adb -s emulator-5554` para no instalar ni tocar nada en el teléfono por error. El 28/11 un `adb install` sin `-s` instaló la app en el teléfono.
- Log de la app: etiqueta `TunAR-Audio` (fuente de audio elegida).
