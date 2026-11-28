# Preguntas de examen y consignas resueltas

> Recopilación de **todas las preguntas que aparecen en el material de la cátedra**, con sus respuestas. Están agrupadas en:
>
> - **Parte A:** preguntas marcadas explícitamente como de examen, de entrevista, “para defender”, “de revisión”, “de diseño”, “práctica” o “de arquitectura”.
> - **Parte B:** preguntas que el material plantea como títulos de diapositiva o apartado (preguntas de repaso).
> - **Parte C:** consignas prácticas y ejercicios integradores, con una resolución propuesta.
>
> Las presentaciones de *Sistemas Operativos*, *RISC vs CISC*, *Android Runtime* y *Diseño de Apps* **no contienen preguntas explícitas**, por eso no aparecen acá.
>
> Las respuestas siguen el criterio de la cátedra (ver `00_INDICE_Y_CONTEXTO.md`). Cada una indica el archivo de contexto donde está el tema desarrollado.

---

## Parte A – Preguntas explícitas de examen, entrevista y defensa

### A1. Pregunta de examen: ¿`onPause()` u `onStop()`?
*Fuente: Ciclo de Vida (archivo 06).*

**Respuesta.** Depende de la **visibilidad**:

- **Caso A – Se abre un diálogo o una Activity translúcida sobre A:** A sigue visible (bordes y fondo), así que **solo ejecuta `onPause()`**. **No** ejecuta `onStop()`. Al cerrar el diálogo, A vuelve directo a `onResume()`, sin pasar por `onRestart()` ni `onStart()`.
- **Caso B – A lanza una Activity B a pantalla completa:**
  1. A → `onPause()`
  2. B → `onCreate()` → `onStart()` → `onResume()`
  3. A → `onStop()` (recién cuando B ya es visible)

  Al volver con **Back**:
  1. B → `onPause()`
  2. A → `onRestart()` → `onStart()` → `onResume()`
  3. B → `onStop()` → `onDestroy()`

**Regla:** si la pantalla sigue viéndose aunque sea un 1 %, se queda en `onPause`. Si queda tapada al 100 %, pasa a `onStop`. *Visible ≠ con foco.*

---

### A2. Pregunta clave de entrevista: ¿por qué NO usar `collectAsState()` plano?
*Fuente: Arquitectura Reactiva y Ciclo de Vida (archivos 08 y 06).*

**Respuesta.** `collectAsState()` recolecta el flujo mientras el composable esté en la composición, **sin tener en cuenta el ciclo de vida de Android**. Si el usuario minimiza la app (la Activity pasa a `onStop`), el flujo **sigue consumiéndose en segundo plano**. Si emite datos de una API o del GPS, la app gasta batería, datos móviles y CPU sin que nadie mire la pantalla.

`collectAsStateWithLifecycle()` (biblioteca `lifecycle-runtime-compose`, recomendada por Google desde 2022) usa internamente `repeatOnLifecycle(Lifecycle.State.STARTED)`:

- **pausa** la recolección cuando el ciclo baja de STARTED (`onStop`);
- la **reanuda** automáticamente al volver (`onStart`).

Resultado: ahorro de batería y CPU, y ninguna actualización “fantasma”.

```kotlin
val state by viewModel.uiState.collectAsStateWithLifecycle()
```

---

### A3. Pregunta de entrevista: ¿por qué se migró de LiveData a Kotlin Flow?
*Fuente: Arquitectura Reactiva (archivo 08). El material indica que en entrevistas técnicas es obligatorio saber esto.*

**Respuesta.** LiveData (2017) resolvió el problema del ciclo de vida en la era XML, pero tiene cuatro limitaciones:

1. **No es multiplataforma:** depende de `androidx.lifecycle`, así que no sirve en Kotlin Multiplatform y acopla el código al SDK de Android.
2. **Tiene pocos operadores:** solo `Transformations` básicas, sin `debounce`, `combine` ni `flatMapLatest`.
3. **Repite los eventos one-shot:** retiene el último valor, entonces al rotar la pantalla vuelve a emitir Snackbars, Toasts o navegaciones. Eso obligaba a usar parches como `SingleLiveEvent`.
4. **Choca con Compose:** fue diseñado para el View System imperativo, no para la recomposición declarativa.

Flow forma parte del lenguaje (`kotlinx.coroutines`), es multiplataforma, se integra con corrutinas (suspensión sin bloquear) y tiene un catálogo amplio de operadores. **StateFlow** reemplaza a LiveData para el estado, y **SharedFlow** reemplaza a `SingleLiveEvent` para los eventos.

---

### A4. Pregunta de entrevista: diferencias entre LiveData y StateFlow
*Fuente: Arquitectura Reactiva (archivo 08), diapositiva “para entrevistas y proyectos”.*

| Dimensión           | LiveData                                     | StateFlow                                                                        |
| ------------------- | -------------------------------------------- | -------------------------------------------------------------------------------- |
| Origen              | Android Jetpack (`androidx.lifecycle`)       | Kotlin Coroutines (`kotlinx.coroutines`)                                         |
| Valor inicial       | Opcional (puede ser nulo)                    | Obligatorio en el constructor                                                    |
| Multiplataforma     | No                                           | Sí (KMP)                                                                         |
| Emisión desde hilos | `.value` (Main) / `postValue()` (background) | `.value` / `emit()` dentro de un `CoroutineScope`                                |
| Operadores          | Muy limitados                                | Todos los operadores de Flow                                                     |
| Ciclo de vida       | Consciente por diseño                        | Se lo aporta el consumidor (`collectAsStateWithLifecycle` / `repeatOnLifecycle`) |
| Duplicados          | Emite aunque el valor sea igual              | Conflación: si el valor nuevo es `equals()` al actual, no emite                  |

---

### A5. Pregunta de arquitectura: ¿podemos modificar el origen de datos o el diseño visual sin reescribir simultáneamente ambas partes?
*Fuente: MVVM (archivo 07).*

**Respuesta.** Sí, **siempre que las responsabilidades estén separadas** con MVVM y Repository:

- La **UI (Compose)** solo representa un `UiState` y emite acciones; no sabe de dónde vienen los datos.
- El **ViewModel** recibe intenciones, coordina operaciones y expone el estado.
- El **Repository** define un contrato estable (`fun observarOrdenes(): Flow<List<Orden>>`, `suspend fun marcarResuelta(id)`).

Para cambiar Room por una API o un *fake* se cambia la implementación del Repository, sin tocar la pantalla. Para rediseñar la pantalla se cambia el *Content*, sin tocar los datos. Si la UI consulta la API o el DAO directamente (el síntoma de “demasiadas tareas en Compose”), cualquier cambio obliga a reescribir ambas partes.

---

### A6. Pregunta práctica: si dos pantallas observan la misma información, ¿hay que ejecutar dos veces una consulta costosa o compartir un productor?
*Fuente: MVVM, flujos fríos y calientes (archivo 07).*

**Respuesta.** Un **flujo frío** (por ejemplo, `flow { }` o una consulta) **vuelve a ejecutar el origen por cada colector**. Con dos observadores, la consulta costosa corre dos veces.

Para evitarlo hay que **convertirlo en un flujo caliente compartido**:

- **`stateIn`** → produce un `StateFlow` (tiene valor actual). Se usa para estado de pantalla.
- **`shareIn`** → produce un `SharedFlow` (sin valor actual obligatorio, con `replay` configurable).

Hay que definir tres cosas: el **scope** (normalmente `viewModelScope`), la política **started** (por ejemplo, `SharingStarted.WhileSubscribed(5_000)`, que tolera una rotación sin reiniciar la consulta) y, en `stateIn`, el **valor inicial**. Si la consulta es barata o cada pantalla necesita parámetros distintos, puede bastar con recolectar por separado: es una decisión de diseño y depende del consumo de recursos.

---

### A7. Pregunta de diseño: ¿cuál es la fuente de verdad de una orden, la lista momentánea que tiene Compose o el almacenamiento administrado por el Repository?
*Fuente: MVVM, ciclo de vida y offline-first (archivo 07).*

**Respuesta.** La **fuente de verdad es el almacenamiento que administra el Repository** (por ejemplo, Room). La lista en Compose es solo una **representación momentánea** del estado:

- Compose se recrea al rotar y su estado local se pierde.
- El ViewModel sobrevive a la rotación, pero **no a la muerte del proceso**.
- Solo la capa de datos persiste más allá de la vida de la pantalla y del proceso, y además permite seguir funcionando sin red (offline-first).

Si cada componente guarda su propia copia de la lista, eso es un antipatrón: hay que definir un único propietario y una única fuente de verdad.

---

### A8. Preguntas para defender (consigna integradora de MVVM)
*Fuente: MVVM (archivo 07).*

#### a) ¿Qué aporta `sealed` al modelo de carga?

- Restringe los resultados posibles a un **conjunto cerrado y conocido por el compilador** (`Cargando`, `Disponible(items)`, `Fallo(mensaje)`).
- **Evita combinaciones imposibles** que sí permiten las banderas sueltas (`isLoading = true` e `isError = true` a la vez).
- Cada variante lleva **solo los datos que le corresponden**: la lista existe únicamente en `Disponible`.
- Permite un **`when` exhaustivo**: si se agrega una variante, el compilador marca todas las decisiones visuales que hay que revisar.
- Límite: sirve para alternativas **excluyentes**. Las propiedades independientes (texto de búsqueda, filtro activo) van como campos de un `UiState`, no se “sellan”.

#### b) ¿Por qué StateFlow para la UI y Flow desde el Repository?

- **Repository → `Flow`:** representa una **secuencia de cambios** de los datos (Room emite una lista nueva cada vez que cambia la tabla). Es frío, no necesita valor inicial y se mantiene libre de decisiones de presentación.
- **ViewModel → `StateFlow`:** la UI necesita el **valor actual** en todo momento:
  - siempre tiene valor inicial (la pantalla nunca está en un estado ambiguo o nulo);
  - el que se suscribe recibe el último valor de inmediato (por ejemplo, después de una rotación);
  - es caliente y se comparte (no repite la consulta);
  - descarta valores iguales y evita recomposiciones inútiles.
- El ViewModel conecta ambos con `stateIn(viewModelScope, WhileSubscribed(5_000), valorInicial)`, combinando además la búsqueda y el filtro.

#### c) ¿Cuándo seguiría siendo razonable LiveData?

- En **apps existentes basadas en XML/Views**, donde se integra de forma natural con el ciclo de vida.
- Cuando hay **ViewModels ya implementados con LiveData** y reescribirlos no aporta valor.
- **Durante una migración gradual** a Flow (en Compose se consume con `observeAsState()`).
- Nunca en las capas de datos o dominio. Para proyectos nuevos, Flow aporta más (operadores, KMP, corrutinas). LiveData no es “incorrecto”: la elección depende de la interoperabilidad y de las necesidades de procesamiento.

---

### A9. Cinco preguntas para revisar una pantalla (cierre de MVVM)
*Fuente: MVVM (archivo 07). Respondidas con el caso de las órdenes de mantenimiento.*

1. **¿Quién es propietario del dato y quién del estado de presentación?**
   El **Repository** (y su persistencia) es dueño del dato de negocio (las órdenes). El **ViewModel** es dueño del estado de presentación (búsqueda, filtro, resultado de carga, error), expuesto como `StateFlow<UiState>` de solo lectura. El estado visual local y efímero (un panel abierto) puede vivir en `remember` dentro del composable.

2. **¿Qué llega a Compose como estado y qué sale como acción?**
   **Entra:** un `UiState` inmutable (texto de búsqueda, filtro, `Cargando | Disponible(lista) | Fallo(mensaje)`). **Sale:** callbacks de intención (`onBuscar(texto)`, `onFiltrarPendientes()`, `onMarcarResuelta(id)`, `onReintentar()`). Es UDF: las acciones suben y el estado baja.

3. **¿Qué observable expresa mejor la semántica: LiveData, Flow o StateFlow?**
   **Flow** desde el Repository (cambios a lo largo del tiempo), **StateFlow** para el `UiState` (valor vigente) y **SharedFlow** solo para señales efímeras (un Snackbar), siempre que el resultado importante también quede en el estado. LiveData, solo si hay que integrarse con pantallas legacy.

4. **¿Qué pasa si la pantalla se recrea, cae la red o llega un resultado tardío?**
   - *Recreación:* el ViewModel conserva el estado y Compose vuelve a suscribirse y recibe el último valor.
   - *Muerte del proceso:* se restauran claves pequeñas con `SavedStateHandle` (por ejemplo, el texto de búsqueda) y los datos se recuperan del Repository.
   - *Caída de red:* se siguen mostrando los datos locales con un aviso explícito. Una escritura queda guardada localmente como “sincronización pendiente”, distinta de “no se pudo guardar”.
   - *Resultado tardío:* `flatMapLatest` cancela búsquedas obsoletas, y las corrutinas en `viewModelScope` se cancelan si el ViewModel se limpia.

5. **¿Qué prueba detectaría que rompimos la separación de responsabilidades?**
   Una **prueba del ViewModel con un *fake* Repository** (sin red ni base real) que verifique que una acción produce el `UiState` esperado. También una **prueba del *Content* de Compose con un estado fabricado** (carga, vacío, error). Si para probar la pantalla hace falta Room o la red, la separación está rota.

> MVVM útil = límites comprensibles + estado observable + comportamiento verificable.

---

### A10. Pregunta de revisión (Room): ¿qué ocurre con una instalación que actualiza desde la versión 1 directamente a la 4, sin haber ejecutado la 2 ni la 3?
*Fuente: Room y SQLite (archivo 10).*

**Respuesta.** El usuario conserva la base en el esquema **versión 1**. Al abrirla, la app espera la **versión 4**, así que Room **busca una ruta de migración desde 1 hasta 4** entre las migraciones registradas:

- Si están `MIGRATION_1_2`, `MIGRATION_2_3` y `MIGRATION_3_4`, Room **las encadena en orden** (1→2→3→4). Si existe una migración directa `MIGRATION_1_4`, puede usarla en lugar de la cadena.
- Si **falta algún tramo**, Room lanza una excepción al abrir la base (“A migration from 1 to 4 was required but not found”) y **la app falla**. La única alternativa sería `fallbackToDestructiveMigration()`, que **borra todos los datos del usuario** y no es aceptable como estrategia general.

**Conclusiones de diseño:**

- Hay que **conservar todas las migraciones históricas**, no solo la última.
- Hay que **exportar los esquemas** (`exportSchema = true`).
- Hay que **probar el recorrido real desde versiones viejas** con `MigrationTestHelper`: crear la base en v1, poblarla, migrarla a v4 y verificar el esquema y los datos.

---

### A11. ¿Qué errores buscan los evaluadores en los desafíos técnicos?
*Fuente: Arquitectura Reactiva (archivo 08), diapositiva de anti-patrones (“los errores que los evaluadores buscan”).*

| Error | Por qué está mal | Corrección |
| --- | --- | --- |
| Exponer `MutableStateFlow` / `MutableLiveData` como públicos | La vista puede mutar el estado y se rompe el flujo unidireccional | Usar una propiedad privada `_uiState` y exponer `asStateFlow()` |
| Usar LiveData en Data/Domain | Contamina el repositorio o los casos de uso con dependencias de Android | Domain en Kotlin puro y Flow en Data |
| Usar StateFlow para navegar | El estado se vuelve a leer al recomponer o rotar, y genera re-navegaciones infinitas | Usar un SharedFlow (evento) consumido en `LaunchedEffect` |
| Usar `collectAsState()` plano | Mantiene la suscripción en background y drena la batería | Usar `collectAsStateWithLifecycle()` |

---

## Parte B – Preguntas de repaso planteadas en el material

### B1. ¿Qué es Jetpack Compose?
*Archivo 05.* Es el toolkit moderno y **declarativo** de Android para construir UI nativa **en Kotlin, sin XML**. La UI se describe con funciones `@Composable` como una función del estado (`UI = f(estado)`). Cuando el estado cambia, Compose **recompone** solo lo necesario. Ventajas: menos *boilerplate*, más intuitivo y reactivo, mejor mantenibilidad.

### B2. ¿Qué es una función composable?
*Archivo 05.* Es una función de Kotlin anotada con `@Composable` que **recibe datos por parámetro y emite elementos de UI**. No devuelve un `View`: **describe** qué mostrar. Se combina con otras funciones composables (de ahí el nombre “Compose”). Debe ser rápida, idempotente y sin efectos secundarios, porque puede ejecutarse muchas veces.

### B3. ¿Por qué está mal generar un número aleatorio en el cuerpo de un composable?
*Archivo 05.* Porque Compose puede **recomponer la función muchas veces**, y en cada recomposición se generaría un número distinto: el resultado sería impredecible. La solución es guardar el número en estado (`remember { mutableStateOf(0) }`) y modificarlo **solo ante un evento** (el `onClick`). Regla: la UI describe, los eventos notifican, la lógica modifica el estado y el cambio de estado actualiza la UI.

### B4. ¿Por qué Android tiene un ciclo de vida tan particular?
*Archivo 06.* Porque los recursos son limitados (RAM, CPU, batería), hay interrupciones impredecibles (llamadas, notificaciones) y el usuario cambia constantemente de app. Por eso **el SO puede matar la app en cualquier momento** para liberar memoria. Android define una máquina de estados con callbacks para preparar y liberar recursos. Si no se respetan, aparecen ANR, consumo de batería o crashes. La app es una “invitada” en el dispositivo.

### B5. ¿Por qué el ViewModel sobrevive al giro de pantalla? ¿Cuándo muere?
*Archivo 06.* Porque no está atado a la instancia de la Activity sino al **`ViewModelStore`**. Al girar, la Activity A1 se destruye, el ViewModel queda en el `ViewModelStore` y la nueva A2 se conecta **al mismo** ViewModel. **Muere** cuando la Activity termina definitivamente (`finish()` o el usuario la cierra) y entonces ejecuta `onCleared()`, que cancela su `viewModelScope`. **No sobrevive a la muerte del proceso**: para eso está `SavedStateHandle`.

### B6. ¿Qué ocurre al rotar el teléfono?
*Archivo 06.* El SO **destruye y recrea por completo la Activity** para cargar los recursos de apaisado (`res/layout-land`): `onPause → onStop → onSaveInstanceState → onDestroy → onCreate (savedInstanceState != null) → onStart → onRestoreInstanceState → onResume`. Las variables en RAM de la Activity se pierden. Por eso el estado va en el ViewModel (o en `rememberSaveable` si es estado de UI simple).

### B7. ¿Tienen ciclo de vida los composables?
*Archivo 06.* No tienen `onCreate`, `onStart`, `onResume` ni `onPause`. Su ciclo propio tiene tres fases: **entran en la composición**, **se recomponen 0..N veces** cuando cambia el estado que leen y **salen de la composición**. Para conectarlos con el ciclo de vida de Android se usan efectos: `LaunchedEffect`, `DisposableEffect` (con `onDispose`), `LifecycleEventEffect` y `LifecycleStartEffect`.

### B8. ¿Qué significa programar reactivamente?
*Archivo 07.* Significa **modelar cambios observables y sus transformaciones**: la pantalla declara que “representa el estado actual” y, cuando llega una versión nueva, Compose decide qué recomponer. Se opone al enfoque imperativo de “consultar, buscar el control, sustituir el contenido y refrescar”. **No significa ejecutar todo en paralelo.**

### B9. ¿Dónde vive el estado?

*Archivo 07.*

| Herramienta | Ejemplo | Sobrevive a |
| --- | --- | --- |
| `remember` | Panel abierto momentáneamente | Recomposiciones |
| `rememberSaveable` | Texto simple | Recreación (rotación) vía estado guardado |
| `ViewModel` | Búsqueda, carga, lista, error | Cambios de configuración |
| Repository + persistencia | Órdenes de mantenimiento | Cierre de la pantalla, del proceso y de la app |

### B10. ¿Cuándo conviene usar `sealed` y cuándo combinar campos?
*Archivo 07.* Se sella cuando las alternativas son **excluyentes** (carga / resultado / fallo). Se combinan campos en un `UiState` cuando las propiedades **coexisten** (búsqueda y filtro). Para un error recuperable con caché, el estado conserva los datos previos y agrega un aviso. Una bandera visual local va en `remember` o en estado elevado. El estado se diseña según los escenarios reales, sin dogmas.

### B11. ¿Por qué necesitamos el patrón Observer en interfaces reactivas?
*Archivo 08.* Porque la UI es efímera (se destruye al rotar) y las operaciones de red son largas. Los callbacks tradicionales mantenían referencias a pantallas muertas, lo que causaba memory leaks y `NullPointerException`. Con Observer la UI se **suscribe pasivamente** a una **única fuente de verdad** y recibe los cambios sin preguntar, y el productor no conoce a la vista. Esto desacopla el ciclo de vida visual de la lógica.

### B12. ¿Por qué LiveData empezó a quedarse atrás?
*Archivo 08.* Ver A3: no es multiplataforma, tiene pocos operadores, repite eventos one-shot al rotar y genera fricción con Compose.

### B13. ¿Qué significa persistir datos?
*Archivos 09 y 10.* Es conservar información **más allá de la vida de una pantalla o del proceso** (cierre, rotación, apagado). No es solo guardar: es decidir **dónde, cómo, por cuánto tiempo, con qué seguridad y con qué arquitectura**, según el tipo de dato, su volumen, sensibilidad, disponibilidad y vida útil. El estado de UI (`rememberSaveable`, `SavedStateHandle`) no reemplaza una base de datos.

### B14. ¿Dónde guardar cada tipo de dato?
*Archivo 09.* Estado temporal → `remember`/`rememberSaveable`. Preferencias → DataStore (o SharedPreferences). Documento → archivo interno. Archivo grande propio → almacenamiento externo de la app. Multimedia compartible → MediaStore. Documento elegido por el usuario → SAF. Datos estructurados o relacionales → Room. Datos compartidos entre dispositivos o que deben sobrevivir a una reinstalación → backend. Caché offline → Room + backend. Datos sensibles → cifrado, Keystore y *threat model*. La pregunta no es “¿cuál es mejor?” sino “¿mejor para qué?”.

### B15. ¿Qué agrega Room a SQLite?
*Archivo 10.* Room es una **capa de abstracción sobre SQLite** (no reemplaza al motor ni sincroniza con un servidor) que agrega:

- **verificación de consultas en compilación**;
- mapeo con **Entity**, acceso declarativo con **DAO** y punto de entrada con **RoomDatabase**;
- **TypeConverters**;
- **migraciones** explícitas;
- soporte de **corrutinas y Flow** (consultas observables);
- menos código repetitivo y consultas parametrizadas que **evitan SQL Injection**.

### B16. Preguntas de seguridad antes de persistir un dato
*Archivo 09.* ¿El dato es sensible? ¿Debe cifrarse? ¿Puede quedar en backups o en logs? ¿Se guarda en almacenamiento externo? ¿Se transmite al backend y este valida la autorización? ¿Se puede exportar? ¿Otra app podría leerlo? ¿Se borra al cerrar sesión? Si es sensible: nada de texto plano, nada de almacenamiento externo, nada en logs, nada de SQL concatenado. Se usan Keystore, cifrado, expiración de sesión y *threat modeling*.

---

## Parte C – Consignas prácticas resueltas

### C1. Experimentos guiados de “Lifecycle Lab” (resultados esperados)
*Archivo 06.*

| Experimento | Acción | Secuencia esperada en el log |
| --- | --- | --- |
| 1A – Diálogo | “Modo Diálogo” y luego cerrar | Main: `onPause()` → (sin `onStop`) → `onResume()` |
| 1B – Pantalla completa | “Segunda Pantalla” | Main: `onPause()` → Second: `onCreate/onStart/onResume` → Main: `onStop()` |
| 2 – Giro / recrear | Rotar o “Recrear Pantalla” | `onPause → onStop → onSaveInstanceState → onDestroy → onCreate (savedInstanceState != null) → onStart → onRestoreInstanceState → onResume` |
| 3 – Home y volver | Minimizar y reabrir desde recientes | `onPause → onStop` … `onRestart → onStart → onResume` (**sin** `onCreate`) |
| 4 – Muerte | `finish` o deslizar fuera de multitarea y reabrir | La sesión anterior sigue en `lifecycle_log.txt` porque se escribió en *append* en `filesDir` en cada evento, y no dependía de `onDestroy()` |

---

### C2. Taller Gen 3 – Hoenn (PokeDex Academy)
*Archivo 08.* **Consigna:** completar los TODOs 1–4 de `ExerciseViewModel.kt` usando LiveData o StateFlow + SharedFlow, y mostrar los 135 Pokémon.

**Resolución propuesta con StateFlow + SharedFlow.** El repositorio original no está en la carpeta, así que los nombres son orientativos y siguen el patrón de Gen 2:

```kotlin
@HiltViewModel
class ExerciseViewModel @Inject constructor(
    private val getGen3PokemonUseCase: GetGen3PokemonUseCase
) : ViewModel() {

    // TODO 1: estado privado mutable con valor inicial
    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    // TODO 2: exposición de solo lectura
    val state: StateFlow<UiState> = _state.asStateFlow()

    // TODO 3: eventos one-shot
    private val _events = MutableSharedFlow<UiEffect>()
    val events = _events.asSharedFlow()

    // TODO 4: carga
    fun fetchHoennPokemon() = viewModelScope.launch {
        _state.value = UiState.Loading
        try {
            _state.value = UiState.Success(getGen3PokemonUseCase())
        } catch (e: Exception) {
            _state.value = UiState.Error(e.message ?: "Error al cargar")
            _events.emit(UiEffect.ShowSnackbar("No se pudo cargar Hoenn"))
        }
    }
}

@Composable
fun ExerciseScreen(viewModel: ExerciseViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.fetchHoennPokemon() }
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { effect ->
            when (effect) {
                is UiEffect.ShowSnackbar -> snackbarHost.showSnackbar(effect.msg)
            }
        }
    }

    when (val s = state) {
        UiState.Idle, UiState.Loading -> CircularProgressIndicator()
        is UiState.Success -> PokemonList(s.list)
        is UiState.Error -> Text(s.msg)
    }
}
```

Puntos que se evalúan: encapsulamiento, valor inicial, estado separado de los eventos, `when` exhaustivo, consumo con `collectAsStateWithLifecycle()` y que al rotar se conserve la lista sin repetir el Snackbar.

---

### C3. Consigna integradora de MVVM: órdenes de mantenimiento
*Archivo 07.* **Pide:** (1) un Repository con observación y escritura `suspend`; (2) un ViewModel que reciba acciones y exponga estado; (3) un Compose que no consulte el origen; (4) búsqueda y filtro reactivos justificados; (5) la distinción entre datos persistentes, estado de pantalla y señales efímeras.

```kotlin
// ---- Dominio / datos ----
data class Orden(val id: Long, val equipo: String, val prioridad: Int, val resuelta: Boolean)

interface OrdenesRepository {
    fun observarOrdenes(): Flow<List<Orden>>          // datos persistentes (Room)
    suspend fun marcarResuelta(id: Long)              // escritura local + sync pendiente
}

// ---- Estado de pantalla ----
sealed interface ResultadoOrdenes {
    data object Cargando : ResultadoOrdenes
    data class Disponible(val items: List<Orden>) : ResultadoOrdenes
    data class Fallo(val mensaje: String) : ResultadoOrdenes
}

data class OrdenesUiState(
    val busqueda: String = "",
    val soloPendientes: Boolean = false,
    val resultado: ResultadoOrdenes = ResultadoOrdenes.Cargando
)

sealed interface OrdenesEvento { data class Mensaje(val texto: String) : OrdenesEvento }

// ---- ViewModel ----
@OptIn(FlowPreview::class)
class OrdenesViewModel(private val repo: OrdenesRepository) : ViewModel() {

    private val busqueda = MutableStateFlow("")
    private val soloPendientes = MutableStateFlow(false)
    private val reintento = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val resultado: Flow<ResultadoOrdenes> =
        reintento.flatMapLatest {
            combine(
                repo.observarOrdenes(),
                busqueda.debounce(300),
                soloPendientes
            ) { ordenes, texto, pendientes ->
                ordenes
                    .filter { it.equipo.contains(texto, ignoreCase = true) }
                    .filter { !pendientes || !it.resuelta }
            }
                .map<List<Orden>, ResultadoOrdenes> { ResultadoOrdenes.Disponible(it) }
                .onStart { emit(ResultadoOrdenes.Cargando) }
                .catch { emit(ResultadoOrdenes.Fallo("No se pudieron leer las órdenes")) }
        }

    val uiState: StateFlow<OrdenesUiState> =
        combine(busqueda, soloPendientes, resultado) { b, p, r -> OrdenesUiState(b, p, r) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdenesUiState())

    private val _eventos = MutableSharedFlow<OrdenesEvento>()
    val eventos = _eventos.asSharedFlow()

    fun onBuscar(texto: String) { busqueda.value = texto }
    fun onFiltrarPendientes(valor: Boolean) { soloPendientes.value = valor }
    fun onReintentar() { reintento.update { it + 1 } }

    fun onMarcarResuelta(id: Long) = viewModelScope.launch {
        try {
            repo.marcarResuelta(id)                 // el nuevo estado llega por el Flow de Room
        } catch (e: Exception) {
            _eventos.emit(OrdenesEvento.Mensaje("No se pudo guardar el cambio"))
        }
    }
}

// ---- Compose: Route + Content ----
@Composable
fun OrdenesRoute(vm: OrdenesViewModel) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    OrdenesContent(
        estado = estado,
        onBuscar = vm::onBuscar,
        onFiltrarPendientes = vm::onFiltrarPendientes,
        onMarcarResuelta = vm::onMarcarResuelta,
        onReintentar = vm::onReintentar
    )
}
```

**Justificación de la política reactiva:**

- `debounce(300)` evita recalcular el filtro en cada tecla.
- `combine` recalcula cuando cambian las órdenes, la búsqueda o el filtro.
- `flatMapLatest` sobre el reintento reinicia la lectura cancelando la anterior.
- `catch` convierte el fallo en un estado **explícito**, no en una lista vacía.
- Si la búsqueda fuera remota, también se usaría `flatMapLatest` para cancelar las búsquedas obsoletas.

**Las tres categorías de información:**

- **Datos persistentes:** las órdenes en Room, a través del Repository.
- **Estado de pantalla:** `OrdenesUiState` en el ViewModel; el texto de búsqueda se podría guardar en `SavedStateHandle`.
- **Señal efímera:** el `SharedFlow` de mensajes. El resultado importante (orden resuelta o sincronización pendiente) **queda en los datos**, no solo en el Snackbar.

**Evidencias mínimas pedidas:**

- Una actualización del Repository visible sin refresh manual (la emite el Flow de Room).
- Los estados de carga, vacío (`Disponible(emptyList())`, con un mensaje de “sin coincidencias”) y error.
- Un test del ViewModel con un `FakeOrdenesRepository` respaldado por un `MutableStateFlow`.
- Un test de `OrdenesContent` con un estado fabricado.
- Dos decisiones con sus compromisos, por ejemplo:
  - `WhileSubscribed(5_000)`: tolera rotaciones a cambio de mantener la consulta 5 s sin observadores;
  - filtrar en memoria: es simple, pero con miles de órdenes conviene filtrar en SQL.

---

### C4. Incidente integrador: diagrama de secuencia
*Archivo 07.* **Escenario:** durante una búsqueda el técnico rota el teléfono, después pierde la conectividad, marca una orden como resuelta y finalmente vuelve a abrir la app.

```mermaid
sequenceDiagram
    actor T as Técnico
    participant C as Compose (Route/Content)
    participant VM as OrdenesViewModel
    participant SSH as SavedStateHandle
    participant R as OrdenesRepository
    participant DB as Room (fuente de verdad)
    participant API as Backend

    T->>C: escribe "tor"
    C->>VM: onBuscar("tor")
    VM->>SSH: guarda busqueda="tor"
    DB-->>R: Flow<List<Orden>>
    R-->>VM: órdenes
    VM-->>C: UiState(Disponible filtrado)

    Note over C: Rotación: Activity y Compose se recrean
    C->>VM: se re-suscribe (mismo ViewModel en ViewModelStore)
    VM-->>C: último UiState inmediato (StateFlow)

    Note over API: Se pierde la conectividad
    T->>C: marca orden 42 como resuelta
    C->>VM: onMarcarResuelta(42)
    VM->>R: marcarResuelta(42)
    R->>DB: UPDATE resuelta=1, syncPendiente=1
    DB-->>R: nueva emisión del Flow
    R-->>VM: lista actualizada
    VM-->>C: UiState: orden resuelta · "sincronización pendiente"
    R--xAPI: envío falla (sin red) → queda pendiente

    Note over VM,DB: El usuario cierra la app / el SO mata el proceso
    T->>C: vuelve a abrir la app
    C->>VM: ViewModel nuevo
    SSH-->>VM: restaura busqueda="tor"
    DB-->>R: Flow con la orden 42 resuelta (persistida)
    R-->>VM: órdenes
    VM-->>C: UiState consistente (con el aviso de pendiente)
    R->>API: al volver la red, sincroniza pendientes
```

**Dónde vive cada estado:**

- **Texto de búsqueda:** en el ViewModel (sobrevive a la rotación) y en `SavedStateHandle` (sobrevive a la muerte del proceso).
- **Órdenes y su condición de resueltas:** en Room, la fuente de verdad. Sobreviven a todo.
- **Indicador de sincronización pendiente:** como columna o tabla en Room, para que no se pierda.
- **Snackbar:** es efímero. Si se pierde, no importa, porque el dato quedó guardado.

**Qué ocurre con la escritura:** se guarda **primero en local** (offline-first) y se marca como pendiente. La transacción local **no** incluye la llamada HTTP, que se reintenta cuando vuelve la red.

---

### C5. Actividad de aplicación (Room): biblioteca personal offline
*Archivo 10.* **Pide:** (1) entidades, claves, relaciones y política de eliminación; (2) una consulta de libros no terminados ordenados por actualización; (3) las firmas del DAO; (4) una nueva columna obligatoria sin perder datos; (5) dos pruebas críticas y la justificación de un índice.

**1. Modelo**

```kotlin
@Entity(tableName = "estanterias")
data class EstanteriaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String
)

enum class EstadoLectura { PENDIENTE, LEYENDO, TERMINADO }

@Entity(
    tableName = "libros",
    foreignKeys = [ForeignKey(
        entity = EstanteriaEntity::class,
        parentColumns = ["id"],
        childColumns = ["estanteria_id"],
        onDelete = ForeignKey.SET_NULL      // borrar una estantería NO borra los libros
    )],
    indices = [Index("estanteria_id"), Index(value = ["estado", "actualizado_en"])]
)
data class LibroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val autor: String,
    @ColumnInfo(name = "estanteria_id") val estanteriaId: Long?,
    val estado: EstadoLectura = EstadoLectura.PENDIENTE,   // requiere un TypeConverter o guardarlo como String
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Long   // epoch millis
)
```

La relación es **estantería 1 → N libros**. La política de eliminación es **`SET_NULL`** y no `CASCADE`, porque eliminar un estante físico no significa que el usuario quiera perder sus libros: es una decisión de dominio. El estado de lectura se guarda como texto con un `TypeConverter`, y se documenta el valor de cada estado.

**2. Consulta**

```sql
SELECT * FROM libros
WHERE estado != 'TERMINADO'
ORDER BY actualizado_en DESC;
```

**3. DAO**

```kotlin
@Dao
interface LibroDao {
    @Insert
    suspend fun insertar(libro: LibroEntity): Long

    @Query("UPDATE libros SET estado = :estado, actualizado_en = :ahora WHERE id = :id")
    suspend fun cambiarEstado(id: Long, estado: EstadoLectura, ahora: Long): Int   // filas afectadas (0 si no existe)

    @Query("SELECT * FROM libros WHERE estado != 'TERMINADO' ORDER BY actualizado_en DESC")
    fun observarNoTerminados(): Flow<List<LibroEntity>>

    @Transaction
    @Query("SELECT * FROM estanterias WHERE id = :id")
    fun observarEstanteriaConLibros(id: Long): Flow<EstanteriaConLibros?>
}

data class EstanteriaConLibros(
    @Embedded val estanteria: EstanteriaEntity,
    @Relation(parentColumn = "id", entityColumn = "estanteria_id")
    val libros: List<LibroEntity>
)
```

**4. Nueva columna obligatoria (por ejemplo, `calificacion`) sin perder datos**

```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE libros ADD COLUMN calificacion INTEGER NOT NULL DEFAULT 0")
    }
}
// Además: agregar el campo en LibroEntity, subir @Database(version = 2), exportSchema = true
// y registrar con .addMigrations(MIGRATION_1_2). No usar fallbackToDestructiveMigration().
```

El `DEFAULT` permite completar las filas existentes, ya que una columna `NOT NULL` sin valor por defecto no se puede agregar a una tabla con datos.

**5. Pruebas críticas e índice**

- **Prueba de migración** con `MigrationTestHelper`: crear la base en v1, insertar libros, migrar a v2 y verificar que los libros siguen ahí y tienen `calificacion = 0`.
- **Prueba del DAO:** insertar libros en los tres estados y verificar que `observarNoTerminados()` excluye los terminados y respeta el orden. También verificar que borrar una estantería deja `estanteria_id = NULL` y no borra libros.
- **Índice compuesto `(estado, actualizado_en)`:** se justifica porque la consulta más frecuente (la pantalla principal) filtra por `estado` y ordena por `actualizado_en`. El índice acelera esa lectura a cambio de un costo menor de escritura y espacio, y conviene medirlo con datos representativos (`EXPLAIN QUERY PLAN`). El índice sobre `estanteria_id` se recomienda para cualquier clave foránea.
