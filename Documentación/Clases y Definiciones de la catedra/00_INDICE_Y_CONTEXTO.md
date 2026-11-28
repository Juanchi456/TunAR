# Desarrollo de Aplicaciones (Móviles) – UADE · 2.º cuatrimestre 2026

> Contexto de la materia para usar en proyectos con Claude. Este archivo es el punto de entrada: describe la materia, el stack tecnológico, el mapa de temas y las convenciones que la cátedra espera ver en el código.

## Datos de la materia

- **Universidad:** UADE – Facultad de Ingeniería y Ciencias Exactas (FAIN), Departamento de Tecnología Informática.
- **Materia:** Desarrollo de Aplicaciones I – Desarrollo de Aplicaciones para Dispositivos Móviles (en algunos apuntes figura como “Lenguajes Visuales”).
- **Docentes que aparecen en el material:** Prof. Alejandro Peña (RISC/CISC), Adrian A. Narducci (Compose y Material 3, Diseño de Apps).
- **Plataforma de trabajo:** Android nativo.

## Stack tecnológico que usa la cátedra

| Área | Tecnología |
| --- | --- |
| Lenguaje | **Kotlin** (Kotlin-first; Java solo como referencia histórica) |
| UI | **Jetpack Compose** + **Material Design 3** (sin XML) |
| Arquitectura | **MVVM** + **UDF** (flujo unidireccional), opcionalmente **Clean Architecture** (Data / Domain / Presentation) |
| Estado reactivo | **StateFlow** (estado), **SharedFlow** (eventos one-shot), **Flow** (desde Repository). LiveData solo como legacy |
| Concurrencia | **Corrutinas** (`viewModelScope`, `lifecycleScope`, `suspend`) |
| Persistencia | **Room** (sobre SQLite), **DataStore** (preferencias), archivos internos, backend vía **Retrofit** |
| Inyección de dependencias | **Hilt** (`@HiltViewModel`, `hiltViewModel()`) |
| Navegación | Single Activity + **Navigation Compose** (`NavHost`) |
| Build | Gradle, KSP (para Room), D8/R8 |

## Mapa de archivos

| Archivo | Tema | Fuente original |
| --- | --- | --- |
| `01_Sistemas_Operativos_Moviles_y_Android.md` | SO móviles, historia de Android, arquitectura en capas (Kernel, HAL, librerías, framework), seguridad, otros SO, lenguajes | SistemaOperativoAndroid.pptx |
| `02_Arquitectura_CPU_RISC_CISC_ARM.md` | RISC vs CISC, ARM vs x86, SoC | RISCvsCISC-ARM-x86.pdf |
| `03_Android_Runtime_Compilacion_JIT_AOT.md` | Dalvik, ART, bytecode/DEX, D8/R8, JIT, AOT, perfiles en la nube, pipeline de build | AndroidRuntime.pptx |
| `04_Diseno_de_Apps_UX_UI.md` | Usabilidad, etapas de diseño, wireframes, mockups, prototipos, color | DiseñoDeApp - Aplicaciones Moviles.pptx |
| `05_Jetpack_Compose_y_Material3.md` | Composables, layouts, Modifier, estado, recomposición, state hoisting, Material 3, Scaffold | Apuntes de Clase. Jetpack Compose.pdf + Compose y Material3.pptx |
| `06_Ciclo_de_Vida_Android.md` | Estados y callbacks de Activity, recreación, process death, Fragments, AAC, ciclo de un Composable, efectos | Ciclo_De_Vida_Android_Masterclass.pdf |
| `07_MVVM_Estado_y_Programacion_Reactiva.md` | MVVM, UDF, Observer, estado vs evento, sealed, corrutinas, Flow, StateFlow, SharedFlow, stateIn, operadores | MVVM_v4.pdf |
| `08_Arquitectura_Reactiva_LiveData_a_Flow.md` | Clean Architecture + MVVM, LiveData vs StateFlow, SharedFlow, UiState sellado, Hilt, migración, proyecto PokeDex | Arquitectura Reactiva en Android Moderno.pptx |
| `09_Persistencia_de_Datos_y_Repository.md` | Memoria, SharedPreferences, DataStore, archivos, almacenamiento interno/externo, SQLite, SQL Injection, backend, patrón Repository | apuntePersistencia.pdf |
| `10_Room_y_SQLite.md` | SQLite, Room en profundidad: Entity, DAO, Database, relaciones, TypeConverters, transacciones, migraciones, pruebas, rendimiento | persistencia_android_room.pdf |
| `11_Preguntas_de_Examen_Resueltas.md` | Todas las preguntas de examen, entrevista, defensa y repaso del material, y las consignas prácticas, con respuestas | Recopilación de todos los documentos |
| `12_Guia_Android_Studio_IDE_Emulador.md` | Android Studio: interfaz, estructura del proyecto, Gradle Sync, Run vs Debug, Logcat, Lint, SDK Manager, AVD, emulador, problemas frecuentes | guia_IDE_Android_2026.pdf |
| `13_Fundamentos_UI_UX_CX.md` | HCI, Design Thinking, UI vs UX, desafíos del diseño móvil, UX Research, Ley de Fitts, diseño según contexto, 10 principios, CX | UIUX_FUNDAMENTOS_V2U_1.pdf |
| `14_Robotica_de_Servicio_HRI.md` | Robots de servicio, subsistemas, cinemática, medición vs estimación, Unitree, SDK, ROS 2/DDS, gateway, QoS, HMI mínima, seguridad, enviar ≠ ejecutar, dispositivos de control, conciencia situacional | RoboticaCompuMovil.pptx |
| `15_HMI_para_Robots_de_Servicio.md` | Diseño de HMI para no expertos: requisitos medibles, vocabulario, estados, feedback, pausa ≠ cancelar ≠ parada, errores, accesibilidad, confianza, roles, métricas, pruebas | hmi_robots_servicio.pdf |
| `16_TP_HMI_Robots_Unitree.md` | Consigna del TP grupal (Figma + APK con robot simulado) y su relación con el material | TP-HMI-Ottoman.pdf |

## Trabajo práctico de la cursada

TP grupal (3 a 5 integrantes): **HMI/HRI para un robot de servicio Unitree G1 o Go2**, con prototipo en **Figma** y **APK Android** (Kotlin, Compose, MVVM, StateFlow, Repository, Room) contra un **robot simulado**, sin hardware ni internet. Consigna completa en `16_TP_HMI_Robots_Unitree.md`; teoría en los archivos 14 y 15.

## Principios transversales de la cátedra (lo que se evalúa)

1. **UI = f(estado).** La UI describe; los eventos notifican; la lógica modifica el estado; el cambio de estado actualiza la UI.
2. **Separación de responsabilidades:** `Composable → ViewModel → Repository → DataSource`. La UI nunca habla directo con Room, Retrofit o SharedPreferences.
3. **Encapsulamiento del estado:** `MutableStateFlow` privado (`_uiState`) y exposición de solo lectura con `asStateFlow()`.
4. **Estado modelado con `sealed interface`** para alternativas excluyentes (Cargando / Éxito / Error) en lugar de múltiples booleanos.
5. **Estado ≠ evento:** StateFlow para estado, SharedFlow (o estado recuperable) para eventos efímeros (Snackbar, navegación).
6. **Consumo consciente del ciclo de vida:** en Compose, `collectAsStateWithLifecycle()` en lugar de `collectAsState()`.
7. **El SO manda:** la app puede morir en cualquier momento; persistir en `onStop()`, nunca confiar en `onDestroy()`; `ViewModel` + `SavedStateHandle`.
8. **Simetría de callbacks:** lo que se registra en `onStart` se libera en `onStop`, etc.
9. **Domain agnóstico:** la capa de dominio no importa paquetes de Android ni LiveData.
10. **Persistencia adecuada al tipo de dato** (“¿mejor para qué?”) y con criterio de seguridad (sin SQL concatenado, sin secretos en texto plano ni en almacenamiento externo).

## Diferencias entre materiales que conviene conocer

- El apunte de **Persistencia** usa `collectAsState()` en los ejemplos de Compose (y en DataStore), mientras que **Ciclo de Vida**, **MVVM** y **Arquitectura Reactiva** indican que para flujos del ViewModel se debe usar **`collectAsStateWithLifecycle()`**. Para trabajos y exámenes conviene seguir este último criterio.
- El apunte de **Persistencia** muestra un `ViewModel` con `mutableStateOf` (estado de Compose) para el caso SharedPreferences; los otros materiales prefieren `StateFlow`. Ambas formas son válidas, pero el estándar del resto de la materia es StateFlow.
- **LiveData** no se considera “incorrecto”: es legacy, útil para mantener código existente basado en XML o durante una migración.

## Glosario rápido

| Término | Significado |
| --- | --- |
| ANR | *Application Not Responding*: la UI quedó bloqueada (p. ej., trabajo pesado en `onPause()` o en el hilo principal) |
| AAC | Android Architecture Components (Google I/O 2017): Lifecycle, ViewModel, LiveData, Room |
| AOSP | Android Open Source Project |
| ART | Android Runtime (reemplazo de Dalvik desde Android 5.0) |
| DEX | *Dalvik Executable*: bytecode que entienden Dalvik/ART |
| DTO | *Data Transfer Object*: modelo de la respuesta remota (API) |
| HAL | Hardware Abstraction Layer |
| KMP | Kotlin Multiplatform |
| NDK | Native Development Kit (C/C++) |
| SoC | System on Chip |
| UDF | Unidirectional Data Flow |
| UiState | Clase que representa el estado completo de una pantalla |
