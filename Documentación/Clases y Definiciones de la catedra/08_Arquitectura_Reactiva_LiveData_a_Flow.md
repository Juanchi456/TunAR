# Arquitectura Reactiva en Android Moderno: de LiveData a Kotlin Flow

> Fuente: *Arquitectura Reactiva en Android Moderno.pptx* – Android Masterclass, Kotlin & Jetpack. Proyecto práctico: **PokeDex Academy** (consume PokeAPI, Clean Architecture).
>
> Stack: Kotlin, Jetpack Compose, MVVM, Clean Architecture y Hilt. Objetivo: entender **por qué se migró de LiveData a Flow** y cómo conviven en Clean Architecture (tema habitual en entrevistas técnicas).

## El dilema del estado en Android

¿Por qué necesitamos el **patrón Observer** en interfaces reactivas?

- **Ciclos desincronizados:** UI efímera frente a peticiones de red asíncronas de larga duración.
- **Rotación de pantalla:** el cambio de configuración destruye y recrea la Activity.
- **Fugas y crashes:** los callbacks tradicionales (AsyncTask, Loaders, pre-2017) generaban memory leaks y `NullPointerException`.
- **Patrón Observer:** suscripción pasiva e inmutable hacia una **única fuente de verdad**.

El usuario puede girar la pantalla a mitad de una descarga y la app no debe fallar.

## Clean Architecture + MVVM: la foto completa

| Capa | Responsabilidad | Componentes |
| --- | --- | --- |
| **Data** | Acceso a red y persistencia | `PokeApiService` (cliente Retrofit) · **Repository** (coordina origen y caché) · **Mappers** (DTO → Dominio) · Resultados: emite `Resource` |
| **Domain** | Reglas de negocio puras | **Entidades** (modelos inmutables) · **Use Cases** (lógica especializada única) · **Kotlin puro** (cero dependencias Android) · **Contratos** (interfaces de Repos) |
| **Presentation** | Estado e interacción visual | **ViewModels** (retienen y transforman estado) · **Jetpack Compose** (UI declarativa) · **Observers** (LiveData / StateFlow) · **Eventos** (SharedFlow para navegación) |

> **Regla de oro:** la capa **Domain nunca importa paquetes de Android ni LiveData**. Debe ser 100 % agnóstica de frameworks. LiveData y StateFlow son detalles de la capa de **Presentación**.

## LiveData (Google I/O 2017)

El “salvador del ciclo de vida” en la era XML.

- **Lifecycle-aware:** contenedor observable consciente del ciclo de vida de las Views.
- **Emisiones activas únicamente:** solo notifica en **STARTED** o **RESUMED**.
- **Pausa automática:** suspende emisiones en **STOPPED** (segundo plano).
- **Auto-desuscripción:** remueve observadores en **DESTROYED** → sin memory leaks.
- Terminó con AsyncTasks y Loaders y permitió desacoplar la lógica de presentación del ciclo visual. Durante ~5 años resolvió el problema más grave de Android.

### Anatomía: backing property

```kotlin
class Gen1ListViewModel : ViewModel() {
    // 1. Backing property privada y mutable
    private val _uiState = MutableLiveData<UiState>()
    // 2. Exposición pública inmutable para la vista
    val uiState: LiveData<UiState> = _uiState

    fun loadPokemon() {
        viewModelScope.launch {
            // En Main Thread: asignación directa
            _uiState.value = UiState.Loading
            val data = repository.getKantoPokemon()
            // Desde background thread: postValue
            _uiState.postValue(UiState.Success(data))
        }
    }
}
```

- **Backing property:** protege la inmutabilidad; la UI observa pero no puede forzar cambios.
- **Concurrencia dual:** `.value = x` en Main Thread vs `.postValue(x)` desde hilos secundarios.
- **Fuerte acoplamiento:** depende de `androidx.lifecycle`, atado 100 % al SDK de Google.

### Limitaciones de LiveData

| Problema | Detalle |
| --- | --- |
| No multiplataforma | Incompatible con Kotlin Multiplatform (KMP); código específico de Android |
| Pobre en operadores | Solo transformaciones elementales; sin `debounce`, `combine` ni `flatMapLatest` |
| One-shot repetidos | Retiene el último valor: al rotar re-emite Snackbars, Toasts o navegaciones |
| Fricción con Compose | Diseñado para el View System imperativo, no para recomposición declarativa |

## Kotlin Coroutines y Flow

Streams reactivos **nativos del lenguaje** (`kotlinx.coroutines.flow`), ligeros y multiplataforma.

- **Suspensión natural:** cero bloqueos de CPU.
- **Multiplataforma real:** Android, iOS (KMP), Desktop y servidor. Libera del SDK de Google.
- **Operadores funcionales avanzados:** `.filter { }`, `.map { }`, `.combine(...)`, `.debounce(300)`, `.flatMapLatest { }`, `.catch { emit(...) }`. Permiten búsquedas en tiempo real, filtrado y fusión de fuentes con legibilidad.

## Frío vs caliente

| | Cold Flow (frío) – *pull-based* | Hot Flows (calientes) – *push-based* |
| --- | --- | --- |
| Comportamiento | No produce nada hasta que alguien llama a `collect()`; cada recolector inicia una ejecución independiente | Emiten aunque no haya observadores; comparten el flujo |
| Analogía | **Grifo de agua cerrado**: sale agua solo al abrir la llave | **Radio FM** transmitiendo continuamente |
| Uso | Queries de Room, peticiones HTTP con Retrofit | Especializaciones de UI: **StateFlow** (estado) y **SharedFlow** (eventos) |

## StateFlow: el reemplazo moderno de LiveData

Diseñado para representar el **estado de pantalla (UiState)**.

- **Valor inicial forzoso:** `MutableStateFlow(UiState.Idle)` → el estado nunca es nulo ni ambiguo.
- **Replay = 1 fijo:** todo nuevo suscriptor recibe de inmediato el último estado.
- **Conflación automática:** si el nuevo valor es igual al actual (`equals()`), se omite → evita recomposiciones.
- **Lectura síncrona:** acceso al valor actual con `stateFlow.value`.

## SharedFlow: el fin de los hacks para eventos

Para acciones efímeras de un solo disparo (**one-shot events**).

- **Replay = 0 por defecto:** el evento ocurre una vez y no se repite al rotar.
- **Casos de uso:** Snackbars de error, alertas, disparadores de navegación.
- **Sin retención de UI:** no sobrevive a la recreación como estado congelado.
- **Control de buffer:** `extraBufferCapacity` y políticas `BufferOverflow`.
- **Adiós SingleLiveEvent:** elimina clases envoltorio inventadas (`Event`, `SingleLiveEvent`) y banderas booleanas para evitar eventos duplicados.

## LiveData vs StateFlow (cuadro para entrevistas)

| Dimensión | LiveData | StateFlow |
| --- | --- | --- |
| Origen / módulo | Android Jetpack (`androidx.lifecycle`) | Kotlin Coroutines (`kotlinx.coroutines`) |
| Valor inicial | Opcional (puede ser nulo) | Obligatorio en el constructor |
| Multiplataforma | No (solo Android) | Sí (KMP) |
| Emisión desde hilos | `postValue()` / `.value` | `.value` / `emit()` en un `CoroutineScope` |
| Operadores | Muy limitados (`Transformations`) | Catálogo masivo de operadores de Flow |

## Consumir observers en Compose

```kotlin
// LiveData (legacy)
val state by viewModel.uiState.observeAsState(initial = UiState.Idle)

// StateFlow (estándar moderno)
val state by viewModel.uiState.collectAsStateWithLifecycle()
```

**Pregunta clave de entrevista: ¿por qué NO usar `collectAsState()` plano?** Porque sigue consumiendo aun con la app minimizada. `collectAsStateWithLifecycle()` (biblioteca `lifecycle-runtime-compose`) cancela la recolección cuando el ciclo baja de **STARTED**, ahorrando batería y CPU.

## Consumir SharedFlow en Compose (side effects)

```kotlin
@Composable
fun PokemonDetailScreen(viewModel: DetailViewModel) {
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collectLatest { effect ->
            when (effect) {
                is UiEffect.ShowSnackbar -> snackbarHost.showSnackbar(effect.msg)
            }
        }
    }
}
```

- **Los eventos NO son estado:** nunca convertir eventos efímeros con `collectAsState()` (recomposiciones fantasma).
- **`LaunchedEffect(Unit)`** vincula la corrutina al ciclo de vida del composable en el árbol → previene leaks de corrutinas.

## Modelado de UI: jerarquía UiState con `sealed interface`

❌ Anti-patrón: múltiples flags.

```kotlin
data class BadUiState(
    val isLoading: Boolean = false,
    val isError: Boolean = false,
    val hasData: Boolean = false
) // ¿isLoading == true e isError == true al mismo tiempo?
```

✅ Solución profesional:

```kotlin
sealed interface UiState {
    data object Idle : UiState
    data object Loading : UiState
    data class Success(val list: List<Pokemon>) : UiState
    data class Error(val msg: String) : UiState
}
```

El compilador obliga a cubrir **exhaustivamente** todos los casos en `when`.

## Inyección de dependencias con Hilt

```kotlin
@HiltViewModel
class Gen2ListViewModel @Inject constructor(
    private val getGen2PokemonUseCase: GetGen2PokemonUseCase
) : ViewModel() {
    // Estado desacoplado y testeable
}

@Composable
fun Gen2ListScreen(
    viewModel: Gen2ListViewModel = hiltViewModel()
) {
    // Scoped automáticamente al BackStack
}
```

- **`@HiltViewModel`:** configura el *factory* automáticamente (no hace falta escribir `ViewModelProvider.Factory` a mano).
- **Constructor injection:** se inyectan Use Cases puros del dominio.
- **`hiltViewModel()`:** resuelve la instancia vinculada a la ruta de Compose.
- **Ciclo de vida:** persiste durante rotaciones y se limpia al salir del BackStack.

## Proyecto PokeDex Academy

| Módulo | Contenido | Implementación |
| --- | --- | --- |
| 1 – Gen 1 Kanto (151 Pokémon) | Consumo legacy con `observeAsState()` | 100 % **LiveData** |
| 2 – Gen 2 Johto (100 Pokémon) | Listas de estado y eventos one-shot en Snackbars | **StateFlow + SharedFlow** |
| 3 – Taller Gen 3 Hoenn (135 Pokémon) | Plantilla con TODOs para practicar la migración | Ejercicio para alumnos |

### Gen 1 (LiveData)

```kotlin
// Gen1ListViewModel.kt
private val _uiState = MutableLiveData<UiState>(UiState.Idle)
val uiState: LiveData<UiState> = _uiState

fun fetchKantoPokemon() {
    _uiState.value = UiState.Loading
    viewModelScope.launch {
        val result = getKantoUseCase()
        _uiState.value = UiState.Success(result)
    }
}
```

Puntos: encapsulamiento con `_uiState` privado; `observeAsState()` obligatorio en Compose; recomposición al recibir los 151 Pokémon; comportamiento al rotar.

### Gen 2 (StateFlow + SharedFlow)

```kotlin
// Gen2ListViewModel.kt
// Estado de la lista de Johto
private val _state = MutableStateFlow<UiState>(UiState.Idle)
val state: StateFlow<UiState> = _state.asStateFlow()

// Eventos de un solo disparo
private val _events = MutableSharedFlow<UiEffect>()
val events = _events.asSharedFlow()

fun onFavoriteClicked(name: String) = viewModelScope.launch {
    _events.emit(UiEffect.ShowSnackbar("$name agregado a favoritos"))
}
```

Al rotar, **la lista de Johto permanece pero el Snackbar no se re-emite**.

### Taller Gen 3 (consigna)

- Abrir el paquete `presentation/exercise/`; el endpoint y `GetGen3PokemonUseCase` ya están listos.
- Completar los TODOs 1 a 4 de `ExerciseViewModel.kt` (30–45 minutos, en parejas o individual).
- Elegir LiveData o el combo StateFlow + SharedFlow.
- Objetivo: correr la app y renderizar los 135 Pokémon de Hoenn.

## Guía de migración de LiveData a Flow en 4 pasos

1. `MutableLiveData` → `MutableStateFlow(initialValue)`
2. `LiveData` → `StateFlow` expuesto con `_state.asStateFlow()`
3. `Event` / `SingleLiveEvent` → `MutableSharedFlow()`
4. `observe()` → en XML: `repeatOnLifecycle`; en Compose: `collectAsStateWithLifecycle()`

## Anti-patrones frecuentes en la industria

| Anti-patrón | Problema |
| --- | --- |
| Variables mutables públicas | Exponer `MutableStateFlow` / `MutableLiveData` rompe el flujo unidireccional |
| LiveData en Data/Domain | Contamina repositorios o casos de uso con dependencias de UI de Android |
| StateFlow para navegación | Produce re-navegaciones infinitas al recomponer (usar SharedFlow/eventos) |
| `collectAsState()` plano | Mantiene suscripciones activas en background, drenando batería |

Son los errores que buscan los evaluadores en desafíos técnicos.

## Conclusiones

- **LiveData:** vital para entender y mantener bases de código legacy.
- **StateFlow + SharedFlow:** el estándar de la industria hoy: asíncrono, potente y multiplataforma.
- **Clean Architecture:** permite migrar el motor reactivo de la UI **sin tocar la lógica de negocio**.
