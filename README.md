# TunAR

![Kotlin](https://img.shields.io/badge/Kotlin-B125EA?style=for-the-badge&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-00599C?style=for-the-badge&logo=sqlite&logoColor=white)

Afinador de instrumentos de cuerda para Android, gratuito y sin conexión. Además de un afinador cromático, permite armar afinaciones propias: de 4 a 8 cuerdas, cualquier nota por cuerda, frecuencia de referencia entre 400 y 480 Hz (por ejemplo 432 Hz), entonación justa o pitagórica y ajuste fino de cada cuerda en céntimos. Las afinaciones se guardan en el teléfono y se comparten con un código de texto.

**Problema que resuelve:** quien quiere afinar con una referencia distinta de 440 Hz o con un sistema de afinación no temperado tiene que comprar un afinador profesional o pagar la suscripción de una app. TunAR ofrece eso gratis, en el teléfono que el músico ya lleva, y sin depender de internet en la sala de ensayo.

Trabajo Práctico Obligatorio de **Desarrollo de Aplicaciones I** (UADE, 2.° cuatrimestre de 2026). Documento de diseño: [`Documentación/Trabajo_Practico_Obligatorio_Preentrega_1.md`](Documentación/Trabajo_Practico_Obligatorio_Preentrega_1.md).

---

## Contenido

1. [Funcionalidades](#funcionalidades)
2. [Requisitos funcionales alcanzados](#requisitos-funcionales-alcanzados)
3. [Cómo ejecutarla](#cómo-ejecutarla)
4. [Arquitectura](#arquitectura)
5. [Tecnologías](#tecnologías)
6. [Decisiones relevantes](#decisiones-relevantes)
7. [Cambios respecto de la preentrega](#cambios-respecto-de-la-preentrega)
8. [Pruebas](#pruebas)
9. [Limitaciones conocidas](#limitaciones-conocidas)
10. [Estructura del repositorio](#estructura-del-repositorio)

---

## Funcionalidades

- **Afinador cromático** (pantalla inicial): muestra la nota más cercana a lo que suena, su frecuencia y el desvío en céntimos. La referencia del La4 se ajusta con − y + (400 a 480 Hz) y se recuerda al cerrar la app.
- **Modo Pro:** afina contra las cuerdas de un perfil.
  - Detecta sola qué cuerda se está tocando y marca en verde las que ya quedaron afinadas.
  - Tocar una cuerda la fija y hace sonar su nota de referencia; el botón «A» de la barra superior vuelve a la detección automática.
  - En modo edición: nota y octava de cada cuerda (B0 a E5), ajuste fino de ±50 ¢, de 4 a 8 cuerdas, referencia del La4, sistema de afinación (temperamento igual, entonación justa o pitagórica) y tónica.
  - Presets incluidos: Estándar, Drop D y Open D.
  - «Guardar» guarda la afinación con un nombre; si el nombre existe, pide confirmar el reemplazo.
  - Al reabrir la app, el Modo Pro vuelve con la última afinación usada.
- **Mis perfiles:** usar, renombrar, compartir y borrar (con deshacer) los perfiles guardados, e importar uno pegando un código.
- **Compartir sin red:** cada perfil se convierte en un código `TUNAR1-…` de unos 60 caracteres que se manda por cualquier app (WhatsApp, mail, etc.) con el menú de compartir de Android. Quien lo recibe lo pega en TunAR y obtiene el mismo perfil.
- **Calibración** (ícono de matraz del Modo Pro): herramienta de medición que registra lecturas contra una nota esperada, calcula error, desvío, errores de octava y tiempos, y genera un informe copiable. Con ella se hicieron las mediciones de la sección [Pruebas](#pruebas).
- **Estados y errores:** pedido del permiso de micrófono con su motivo, permiso bloqueado (con acceso a los ajustes), micrófono ocupado o no disponible (con «Reintentar»), señal débil, fuera de rango, lista de perfiles vacía y almacenamiento que no se puede leer o escribir.

## Requisitos funcionales alcanzados

| Requisito | Criterio de aceptación | Estado |
|---|---|---|
| **RF01** — Capturar y analizar la frecuencia | Al tocar una cuerda cerca del teléfono, la pantalla muestra la nota y su desvío en céntimos en tiempo real | Cumplido. Latencia estimada de 102 ms (objetivo ≤ 300 ms) |
| **RF02** — Configurar un esquema de afinación personalizado | Al cambiar el esquema, el afinador usa de inmediato las nuevas notas y frecuencias | Cumplido, con sistemas de afinación y ajuste fino por cuerda |
| **RF03** — Alternar entre modos (Cromático / Pro) | El cromático muestra la nota temperada más cercana sin edición de cuerdas y conserva su referencia; al volver al Pro se restaura el último esquema usado | Cumplido. El Modo Básico de la preentrega se reemplazó por el cromático (ver [cambios](#cambios-respecto-de-la-preentrega)) |
| **RF04** — Persistir y gestionar perfiles | Un perfil guardado se recupera igual al cerrar la app, reiniciar el teléfono o sin conexión | Cumplido. 20 perfiles idénticos al reabrir la base; guardado ≤ 43,6 ms |
| **RF05** — Compartir e importar perfiles | Importar el código devuelve un perfil idéntico al exportado, sin conexión; un código incompleto o mal copiado se rechaza sin crear nada | Cumplido. Probado entre dos teléfonos |

La consigna pide entre 3 y 4 requisitos; el RF05 se agregó durante el desarrollo porque completa el valor comunitario de la propuesta (compartir afinaciones entre profesores, alumnos y músicos).

## Cómo ejecutarla

**Requisitos:** Android Studio (versión con soporte para AGP 9.3), JDK 17 o superior (sirve el que trae Android Studio) y un teléfono con Android 7.0 (API 24) o superior. Se recomienda un teléfono real: el emulador no capta bien el audio de un instrumento.

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Juanchi456/TunAR.git
   ```
2. Abrirlo en Android Studio con `File > Open…` y esperar a que Gradle sincronice (la primera vez necesita internet para bajar las dependencias).
3. Conectar el teléfono con la depuración USB activada y ejecutar con `Run` (Shift + F10).
4. Al entrar al afinador, aceptar el permiso de micrófono.

Desde la terminal:

```bash
./gradlew assembleDebug          # genera app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # la instala en el dispositivo conectado
```

### Tests

```bash
./gradlew testDebugUnitTest            # 115 tests unitarios (no necesitan dispositivo)
./gradlew connectedDebugAndroidTest    # 4 tests instrumentados de Room (necesitan un emulador o teléfono)
```

Si hay más de un dispositivo conectado, elegir uno con la variable `ANDROID_SERIAL` (por ejemplo `ANDROID_SERIAL=emulator-5554`). Los tests instrumentados desinstalan la app al terminar.

## Arquitectura

Una sola app con tres capas separadas por paquete, siguiendo MVVM, flujo de datos unidireccional (UDF) y principios de Clean Architecture. Las dependencias apuntan hacia el dominio: el dominio es Kotlin puro y no conoce Android, Room, DataStore ni TarsosDSP.

```mermaid
flowchart TB
    subgraph P["Presentación (presentation/)"]
        UI["Pantallas Compose<br/>Cromático · Pro · Mis perfiles · Calibración"]
        VM["ViewModels (Hilt)<br/>StateFlow de estado · SharedFlow de eventos"]
        UI -- "eventos del usuario" --> VM
        VM -- "estado (UI = f(estado))" --> UI
    end
    subgraph D["Dominio (domain/) — Kotlin puro"]
        UC["Casos de uso<br/>AnalyzePitch · AnalyzeNote · ObservePitch<br/>EditProProfile · Save / Rename / Delete<br/>Export / ImportProfile"]
        M["Modelos y reglas<br/>TuningProfile · Pitch · TuningSystem<br/>TuningMath · ProfileShareCode"]
        RI["Interfaces de repositorios"]
    end
    subgraph DA["Datos (data/)"]
        AR["AudioRepositoryImpl"]
        PR["RoomTuningProfileRepository"]
        DS["Repositorios DataStore"]
        TP["AudioTrackTonePlayer"]
        MIC["MicrophoneDataSource<br/>AudioRecord PCM 16 bits"]
        PA["PitchAnalyzer<br/>TarsosDSP FastYin"]
        DB[("Room<br/>profiles 1–N profile_strings")]
        PREF[("DataStore<br/>detection_config · user_preferences")]
    end
    VM --> UC
    UC --> M
    UC --> RI
    AR -. implementa .-> RI
    PR -. implementa .-> RI
    DS -. implementa .-> RI
    TP -. implementa .-> RI
    AR --> MIC --> PA
    PR --> DB
    DS --> PREF
```

**Flujo del afinador:** micrófono → `MicrophoneDataSource` (bloques PCM) → `PitchAnalyzer` (frecuencia y nivel) → `AudioRepository` (`Flow`) → `ObservePitchUseCase` (descarta el silencio, suaviza con una mediana móvil y confirma los saltos para que un error aislado no llegue a la pantalla) → `AnalyzePitchUseCase` o `AnalyzeNoteUseCase` (cuerda o nota y céntimos) → ViewModel (`StateFlow`) → pantalla. El audio se procesa en memoria y nunca se graba.

**Flujo de un perfil:** la pantalla manda un evento → el ViewModel llama al caso de uso → el caso de uso valida (nombre, cuerdas, rango) y usa la interfaz del repositorio → `RoomTuningProfileRepository` mapea a entidades y guarda en una transacción → Room emite la lista nueva por `Flow` → la pantalla se actualiza sola.

**Topología:** todo corre en el teléfono. No hay servidor ni cuentas: la única «red» es el menú de compartir de Android, que lleva el código de texto a otra app. Ver la [estrategia offline](#decisiones-relevantes).

### Capas

| Capa | Contenido |
|---|---|
| **Presentación** | Una Activity con `NavHost` (rutas `chromatic`, `pro`, `profiles`, `calibration`) y barra inferior Cromático / Pro. ViewModels que exponen el estado como `StateFlow` de solo lectura (con `stateIn` cuando se arma combinando flujos, o con `MutableStateFlow` privado y `asStateFlow()`), estados alternativos con `sealed interface` (por ejemplo `TunerContent` = `Loading` / `StorageUnavailable` / `Ready`), `collectAsStateWithLifecycle()` y `SavedStateHandle` para lo que se pierde si Android mata el proceso. `MicSession` comparte el permiso y el micrófono entre el cromático y el Pro; el micrófono está abierto solo mientras se ve la pantalla. |
| **Dominio** | Modelos inmutables que se validan al crearse (`TuningProfile`, `ProfileName`, `Pitch`), sistemas de afinación como tablas de razones, matemática musical, filtro de señal, formato del código para compartir, casos de uso e interfaces de los repositorios. |
| **Datos** | Captura y análisis de audio, tono de referencia sintetizado, Room para los perfiles, DataStore para la configuración, mappers entre entidades y dominio, y traducción de errores de SQLite y de archivos a excepciones del dominio. |
| **Inyección de dependencias** | Hilt (`di/AppModule.kt`). Los casos de uso se proveen con `@Provides` para no anotar clases del dominio con Hilt. |

## Tecnologías

| Tecnología | Para qué se usa |
|---|---|
| **Kotlin** | Lenguaje único del proyecto. Corrutinas y `Flow` para el audio en tiempo real sin bloquear la interfaz. |
| **Jetpack Compose + Material 3** | Interfaz declarativa: el medidor de afinación se redibuja a partir del estado en cada lectura (unas 43 por segundo). Sin XML de pantallas. |
| **Navigation Compose** | Navegación entre las cuatro pantallas con una sola Activity. |
| **ViewModel + StateFlow** | Estado de cada pantalla, que sobrevive a la rotación. `SharedFlow` para eventos de una sola vez (por ejemplo, volver al Pro al cargar un perfil). |
| **Room** (con KSP) | Perfiles: datos estructurados del usuario con una relación 1–N (perfil y sus cuerdas), consultas por nombre, transacciones y esquema versionado para futuras migraciones. |
| **DataStore Preferences** | Valores sueltos: la referencia del cromático y la configuración de detección. No justifican una tabla y no viajan con los perfiles. |
| **Hilt** | Inyección de dependencias: los ViewModels reciben interfaces, lo que permite probarlos con repositorios falsos. Una sola instancia de la base. |
| **AudioRecord** | Captura PCM continua del micrófono, sin archivos. |
| **TarsosDSP 2.5 (FastYin)** | Detección de la frecuencia fundamental. Se compararon YIN, FastYin y MPM: FastYin tuvo la misma precisión que YIN con la mitad del tiempo de proceso y muchos menos saltos de nota en las cuerdas graves; MPM no detecta las notas más graves. Es la única dependencia fuera del stack de la cátedra. |
| **AudioTrack** | Reproduce la nota de referencia de cada cuerda, sintetizada como una cuerda pulsada. |
| **JUnit, kotlinx-coroutines-test, room-testing** | Tests unitarios de dominio y ViewModels, y tests instrumentados de la base. |

Versiones: AGP 9.3.3, Kotlin 2.2.10, Gradle 9.5, Compose BOM 2026.02.01, Room 2.8.5, Hilt 2.60.1, DataStore 1.3.0. `minSdk` 24, `targetSdk` 37.

## Decisiones relevantes

- **Offline first por diseño.** No hay fuente remota: la detección, los cálculos y los perfiles funcionan siempre igual, con o sin conexión. No hay sincronización, así que no hay conflictos que resolver.
- **Compartir como texto en lugar de un servidor.** El código `TUNAR1-…` lleva el perfil completo en binario codificado en Base64, con un control de errores (CRC de 16 bits) que rechaza un código mal copiado. Se encuentra aunque venga dentro de un mensaje más largo. No requiere cuentas, servidor ni conexión. El número de versión en el prefijo permite cambiar el formato más adelante.
- **Tres tipos de afinación:** presets incluidos (en el código, de solo lectura), perfiles guardados (Room) y el perfil de trabajo del Modo Pro (una fila de Room que se guarda en cada edición, por eso el Pro vuelve igual al reabrir la app).
- **Sistemas de afinación como tablas de razones** desde una tónica. La tónica se afina en temperamento igual a partir del La4 y cada cuerda se corre según su razón. Agregar otro temperamento de 12 notas es agregar una tabla.
- **Parámetros de detección elegidos con mediciones:** FastYin, buffer de 4096 muestras (el mínimo que mide B0), umbral de silencio de −42 dBFS y tolerancia de afinado de ±5 ¢. El detalle está en el [informe de pruebas](Documentación/Pruebas/Informe%20de%20pruebas.md#6-decisiones-tomadas-a-partir-de-las-pruebas).
- **Privacidad:** el audio se analiza en memoria y se descarta. El permiso se pide al entrar al afinador explicando para qué se usa.
- **Respaldo de Android:** se respaldan los perfiles y la referencia del cromático; la configuración de detección no, porque depende de cada teléfono.

## Cambios respecto de la preentrega

| Preentrega | Entrega final | Motivo |
|---|---|---|
| Modo Básico: guitarra estándar fija | Afinador cromático con referencia ajustable | El Modo Pro ya incluye el preset Estándar; un cromático sirve para cualquier instrumento sin configurar nada. Cambia el RF03 |
| 4 requisitos funcionales | 5 (se agregó el RF05) | Compartir afinaciones era parte de la propuesta de valor y no tenía requisito ni criterio de aceptación |
| «Temperamentos históricos» | «Sistemas de afinación»: temperamento igual, entonación justa y pitagórica | La justa y la pitagórica no son temperamentos. Se precisaron en RF02, como pidió la devolución |
| — | Ajuste fino por cuerda (±50 ¢) | Pedido en la devolución; forma parte de RF02 |
| Reproducción de tonos fuera de alcance | El Modo Pro reproduce la nota de referencia de la cuerda fijada | Ayuda a afinar de oído. No es un diapasón general |
| YIN como algoritmo previsto | FastYin | Elegido con el banco de pruebas y mediciones en el teléfono |
| Room y Navigation | Se sumaron Hilt y DataStore | Hilt es parte del stack de la cátedra; DataStore para valores sueltos que no justifican una tabla |

## Pruebas

La devolución de la preentrega pidió validar la detección en un dispositivo real, con distintas notas y ruido. El [informe de pruebas](Documentación/Pruebas/Informe%20de%20pruebas.md) reúne los resultados; los datos crudos están en [`Mediciones en dispositivo.md`](Documentación/Pruebas/Mediciones%20en%20dispositivo.md) y [`Banco sintético.md`](Documentación/Pruebas/Banco%20sint%C3%A9tico.md).

| Criterio | Resultado |
|---|---|
| Tono puro: error ≤ ±2 ¢ en el 95 % de las lecturas | Cumple de F#1 a E5 (≥ 99,4 %) y en B0 con onda sierra |
| Instrumento real (guitarra y bajo) en silencio | Desvío de 0,7 a 2,4 ¢ de E1 a E4 |
| Ruido moderado (60 dB): ≤ ±8 ¢ | Cumple: 97 a 100 % de las lecturas |
| Estabilidad ≤ 1,5 ¢ | Cumple en 9 de 11 sesiones |
| Errores de octava ≤ 2 % | **No cumple** en 4 cuerdas (A1 18 %, E4 9 %, G2 8 %, E2 5 %) |
| Latencia ≤ 300 ms | Cumple según la estimación: 102 ms (proceso p95 de unos 8 ms) |
| Persistencia | 20 perfiles idénticos al reabrir; guardado máx. 43,6 ms y lectura 19,5 ms |
| Código para compartir | Perfil idéntico al importar; probado entre dos teléfonos |

Tests automatizados: 115 unitarios (dominio, sistemas de afinación, código para compartir, DataStore sobre archivos reales, mappers, ViewModels con repositorios falsos incluidos los errores de almacenamiento y la muerte del proceso, y un banco sintético que compara los algoritmos) y 4 instrumentados de Room.

## Limitaciones conocidas

- **Detección monofónica:** una cuerda por vez; no analiza acordes.
- **Errores de octava** en cuerdas con armónicos fuertes (A1, E4, G2, E2). En el cromático solo se ve la octava equivocada; en el Modo Pro con detección automática la lectura puede asignarse a otra cuerda.
- **Notas muy graves con cuerdas flojas** (D1): la lectura es inestable. B0 se verificó solo con generador, no con un bajo de 5 cuerdas.
- **Medido en un solo teléfono** (Samsung SM-S731B). Faltó equipamiento para medir el error absoluto con instrumento (un afinador de referencia), el ruido alto y la latencia de punta a punta.
- Con la tolerancia de afinado de ±5 ¢, los desvíos de ±2 ¢ de las quintas y cuartas justas no cambian el estado «afinado» (sí se ven en los céntimos).

## Estructura del repositorio

```
app/src/main/java/com/example/tunar/
├── presentation/   pantallas, ViewModels, navegación y tema
├── domain/         modelos, reglas, casos de uso e interfaces (Kotlin puro)
├── data/           audio, Room, DataStore y repositorios
└── di/             módulo de Hilt
app/src/test/           tests unitarios
app/src/androidTest/    tests instrumentados de Room
app/schemas/            esquema exportado de la base (versión 1)
Documentación/          documento de la preentrega y pruebas
```

---

**Alumno:** Juan Cruz Ordoñez (LU 1140882) · **Docentes:** Alejandro Francisco Peña y Adrián Alberto Narducci · Facultad de Ingeniería y Ciencias Exactas, UADE.
