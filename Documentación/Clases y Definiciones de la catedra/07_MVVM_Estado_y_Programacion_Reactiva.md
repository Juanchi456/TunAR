# MVVM con Kotlin y Jetpack Compose: arquitectura de presentación, estado y programación reactiva

> Fuente: *MVVM_v4.pdf* – Desarrollo de Aplicaciones Móviles, FAIN, Depto. de Tecnología Informática.

## Caso conductor: órdenes de mantenimiento

Una app para técnicos consulta **órdenes de una planta industrial**: buscar por equipo, filtrar pendientes, marcar una tarea como resuelta y mostrar información de una fuente local o remota.

- **Desafío funcional:** una orden puede cambiar mientras el técnico usa la pantalla; la UI debe reaccionar sin recarga manual.
- **Desafío arquitectónico:** separar quién **obtiene** datos, quién **decide qué mostrar** y quién **renderiza**.

## El síntoma: demasiadas tareas en Compose

1. La pantalla obtiene datos directamente de una API o un DAO.
2. Transforma la respuesta, administra errores y actualiza controles.
3. Cada interacción agrega variables y condiciones.
4. Una rotación o un fallo de red hace difícil reconstruir qué veía el usuario.

> ¿Podemos cambiar el origen de datos o el diseño visual sin reescribir ambos? MVVM no nace para agregar clases: busca **delimitar responsabilidades y explicitar el propietario del estado**.

## MVVM: tres responsabilidades

```
View / Compose  ──intención──►  ViewModel  ──operación──►  Model / datos
   ◄──────── estado ─────────        ◄──────── datos ─────────
Presenta y captura acciones   Produce estado de pantalla   Reglas y fuentes
```

> El **Repository** pertenece a la capa de datos; MVVM describe principalmente cómo organizar la presentación. Una capa de dominio independiente es **opcional**.

### Límites de cada pieza

| Pieza | Sí le corresponde | Evitar |
| --- | --- | --- |
| Compose | Dibujar una lista, emitir un clic, administrar estado visual local | Ejecutar consultas de base de datos desde el composable |
| ViewModel | Recibir la intención, coordinar una operación y exponer `UiState` | Conocer la Activity o modificar widgets directamente |
| Repository | Proveer datos observables y operaciones de escritura | Conocer cómo se dibuja la pantalla |

Separar responsabilidades permite cambiar Room por otra fuente sin tocar el componente visual.

## UDF: Unidirectional Data Flow

```
Usuario marca “resuelta” → ViewModel interpreta la acción → Repository actualiza el dato
                                         ↓
                              Nuevo UiState visible en Compose
```

Las **acciones suben** desde la UI hacia su propietario; el **estado baja** para ser representado. No hay varias piezas mutando la misma lista por separado.

## Observer

- **Productor observable:** mantiene o emite información sin conocer los controles que la representan (p. ej., un `StateFlow` de órdenes).
- **Suscriptor:** recibe cambios y reacciona; en Compose, un nuevo estado puede desencadenar recomposición.
- **Acoplamiento evitado:** el Repository no necesita llamar a `refrescarLista()` cada vez que cambia una orden.
- Tres ideas distintas: **Observer = notificación; MVVM = distribución de responsabilidades; UDF = dirección del flujo.**

La UI **observa**; no pregunta repetidamente si algo cambió.

## Programación reactiva

| Imperativo | Declarativo y reactivo |
| --- | --- |
| “Consultar datos, encontrar el control, sustituir su contenido y refrescarlo” | “Esta pantalla representa el estado actual”; cuando llega una versión nueva, Compose decide qué recomponer |

`UI = f(estado)`. **Reactividad no es ejecutar todo en paralelo**: es modelar cambios observables y sus transformaciones.

## Estado vs evento

| | Estado | Evento |
| --- | --- | --- |
| Idea | Qué es verdad ahora | Que algo ocurrió |
| Ejemplo | “Hay dos órdenes pendientes” | “El técnico pulsó Resolver” |
| Duración | Consultable mientras sea vigente | Puntual; puede desencadenar un nuevo estado |
| Uso | Compose representa el estado actual | El ViewModel procesa la intención y produce consecuencias |

Un clic es un evento; que una orden haya quedado resuelta es **estado de negocio**. Una notificación visual puede necesitar representación recuperable.

## ¿Dónde vive el estado?

| Herramienta | Ejemplo | Alcance |
| --- | --- | --- |
| `remember` | Un panel abierto momentáneamente | Recomposiciones |
| `rememberSaveable` | Texto simple guardable | Restauración vía estado guardado |
| `ViewModel` | Búsqueda, carga, lista y error de pantalla | Cambios de configuración |
| Repository + persistencia | Órdenes de mantenimiento | Más allá de la vida de la pantalla |

> El ViewModel **no reemplaza a una base de datos ni garantiza sobrevivir a la muerte del proceso**: la información esencial va en la capa de datos.

## State hoisting

Cuando varios componentes necesitan observar o modificar el mismo valor, el propietario se ubica en el **ancestro común** y se expone con un **valor y un callback**.

```kotlin
@Composable
fun Buscador(texto: String, onTextoChange: (String) -> Unit) {
    OutlinedTextField(value = texto, onValueChange = onTextoChange)
}
```

- `texto`: el estado llega desde afuera; no se duplica.
- `onTextoChange`: comunica la intención de cambio.
- Reutilizable y previsualizable con valores de ejemplo.

## Vocabulario Kotlin necesario

| Concepto | Significado |
| --- | --- |
| `data class` | Tipo para representar datos; genera `equals`, `copy`, etc. |
| `copy(...)` | Nueva instancia con campos modificados → favorece estado inmutable |
| Lambda / callback | Función pasada como valor para avisar una interacción |
| `val` / `var` | Solo lectura vs reasignable; `val` no hace inmutable al objeto referido |
| `String?` | Tipo anulable: obliga a contemplar ausencia de valor |

Publicar **nuevos valores** de estado es más predecible que modificar silenciosamente una colección compartida.

## `sealed`: modelar alternativas conocidas

Una `sealed class`/`sealed interface` restringe los subtipos directos a un conjunto conocido por el compilador.

- **Problema con banderas sueltas:** `cargando=true`, `error!=null` y `datos!=empty` pueden combinarse ambiguamente.
- **Tipo sellado:** un resultado es *Cargando*, *Disponible* o *Fallo*; cada caso es una variante identificable.
- Permite un **`when` exhaustivo**: si se agrega una variante, el compilador señala las decisiones visuales a revisar.

```kotlin
sealed interface ResultadoOrdenes {
    data object Cargando : ResultadoOrdenes
    data class Disponible(val items: List<Orden>) : ResultadoOrdenes
    data class Fallo(val mensaje: String) : ResultadoOrdenes
}
```

- `data object`: variante única sin datos.
- `data class`: variante que transporta datos.
- `is Disponible` identifica la variante con información; la UI resuelve con `when(resultado)`.

### ¿Cuándo sellar y cuándo combinar campos?

| Necesidad | Representación | Motivo |
| --- | --- | --- |
| Carga / resultado / fallo excluyentes | `sealed interface Resultado` | Evita combinaciones imposibles |
| Búsqueda y filtro activo | Propiedades en `UiState` | Coexisten con cualquier resultado |
| Error recuperable con caché | Estado que conserva datos previos + aviso | Un error secundario no obliga a ocultar todo |
| Bandera visual local | `remember` o estado elevado | No siempre pertenece al ViewModel |

> Diseñar el estado según los escenarios reales, no por preferencia dogmática.

## Corrutinas

Computación que puede **suspenderse y reanudarse**; permite esperar I/O sin bloquear el hilo de UI.

- **`suspend fun`:** indica que la función puede suspender. **No** la ejecuta automáticamente en otro hilo.
- **`launch`:** inicia una corrutina dentro de un ámbito (p. ej., responder a una acción).
- **`viewModelScope`:** ámbito de las corrutinas del ViewModel; se cancela cuando este se limpia definitivamente.
- **Cancelación estructurada:** las tareas se vinculan a un propietario. No ocultar una cancelación como si fuera error de red.

Ejemplo mental: pulsar *Resolver* inicia una escritura; Compose no debe congelarse esperando.

## Flow

Un **`Flow<T>`** produce asincrónicamente una **secuencia de valores** de tipo `T`; un consumidor la **recolecta** (`collect`).

- Una colección puede recibir múltiples valores, no una sola respuesta.
- `map`, `filter`, `combine` transforman las emisiones.
- Flow **no** significa por sí solo “estado actual almacenado”.

### Fríos y calientes

- **Frío (cold):** la producción suele comenzar al recolectar; cada colector puede re-ejecutar el origen. Ejemplo: `flow { ... }`.
- **Caliente (hot):** existe independientemente de un colector; puede compartir emisiones. **`StateFlow` y `SharedFlow` son calientes.**

> Si dos pantallas observan lo mismo, ¿ejecutamos dos veces una consulta costosa o compartimos un productor? Eso define cuándo usar `stateIn` o `shareIn`.

## LiveData

- Contenedor observable asociado al ciclo de vida de quien observa; entrega actualizaciones a observadores activos.
- Tiene sentido en apps previas basadas en XML, ViewModels ya implementados con LiveData o durante una migración.
- En Compose se adapta con **`observeAsState()`** (requiere la dependencia de integración).
- No es “incorrecto” ni idéntico a Flow: Flow aporta más transformaciones y composición asíncrona. Elegir por interoperabilidad y necesidades.

## StateFlow

- Flujo **caliente de estado**: siempre tiene **valor inicial** y propiedad **`value`**.
- Al observarlo se recibe el **último valor** y luego las actualizaciones.
- **No es un historial**: no garantiza entregar todos los estados intermedios a observadores lentos.
- Patrón: `MutableStateFlow` **privado** y exposición de solo lectura con **`asStateFlow()`**.
- En el caso: el estado de pantalla combina texto de búsqueda, filtro activo y resultado de carga.

## SharedFlow

- Flujo **caliente de difusión**, configurable con `replay` y buffer; **no necesita valor inicial**.
- ⚠️ Un `SharedFlow(replay = 0)` puede **no entregar** una señal emitida cuando no hay colectores activos. **No es una cola persistente.**
- Si una orden se guardó mientras la pantalla estaba detenida, el resultado importante debe recuperarse desde el **estado o la fuente de datos**, no depender de un mensaje efímero.

## Elegir el observable adecuado

| Herramienta | Modelo mental | Uso en el caso |
| --- | --- | --- |
| LiveData | Observable vinculado a Lifecycle Android | Integrar pantallas existentes |
| Flow | Secuencia de emisiones asíncronas | Observar cambios del Repository |
| StateFlow | Flujo caliente con valor vigente | `UiState` del ViewModel |
| SharedFlow | Difusión sin valor actual obligatorio | Señales efímeras, según garantías necesarias |

## Compose y Lifecycle

`collectAsStateWithLifecycle()` adapta un Flow/StateFlow a `State` de Compose y controla la recolección según el ciclo de vida (por defecto, desde **STARTED**): se detiene al salir de STARTED y se reanuda al volver.

La UI observa según su Lifecycle; el ViewModel puede seguir existiendo tras un cambio de configuración; el Repository conserva los datos durables.

## `stateIn`: transformar un Flow en estado compartido

Obtiene un `StateFlow` desde un flujo de origen. Tres decisiones explícitas:

1. **Scope:** quién mantiene y cancela el trabajo (habitualmente `viewModelScope`).
2. **Started:** cuándo se activa la recolección; p. ej., **`SharingStarted.WhileSubscribed(5_000)`** tolera una pausa breve sin observadores (como una rotación).
3. **Initial value:** qué ve Compose antes de los primeros datos (p. ej., “Cargando”).

Si la fuente es fría, compartirla evita colecciones redundantes; la política afecta consumo y actualización al volver.

Ejemplo ilustrativo aplicado al caso (armado a partir de los conceptos del material; la versión de la cátedra con `stateIn` está en los archivos 09 y 10):

```kotlin
val ordenes: StateFlow<ResultadoOrdenes> = repository.observarOrdenes()
    .map<List<Orden>, ResultadoOrdenes> { ResultadoOrdenes.Disponible(it) }
    .catch { emit(ResultadoOrdenes.Fallo(it.message ?: "Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ResultadoOrdenes.Cargando
    )
```

## Operadores reactivos (el problema primero)

| Necesidad | Operador | Qué hace |
| --- | --- | --- |
| Convertir cada emisión | `map` | Transforma un valor en otro |
| Descartar valores | `filter` | Continúa solo con los que cumplen la condición |
| Combinar lista + búsqueda | `combine` | Recalcula al cambiar cualquiera de las fuentes |
| No consultar en cada tecla | `debounce` | Espera una pausa en las emisiones |
| Cambiar búsqueda remota | `flatMapLatest` | Cambia a un flujo nuevo cancelando el anterior |
| Manejar fallo del origen | `catch` | Gestiona excepciones aguas arriba, respetando cancelación |

> No encadenar operadores por moda: cada uno debe responder a un comportamiento que el producto requiera.

### Búsqueda reactiva

```
Texto "tor" → debounce (pausa) → combine con Lista del Repository → filtrado → UiState (órdenes visibles)
```

- Lista en memoria → tal vez baste un filtro simple.
- Búsqueda por red → espera breve, cancelación de búsquedas obsoletas y errores explícitos.

## Repository: contrato pequeño y estable

```kotlin
interface OrdenesRepository {
    fun observarOrdenes(): Flow<List<Orden>>
    suspend fun marcarResuelta(id: Long)
}
```

- `Flow<List<Orden>>`: listas sucesivas cuando cambia la información.
- `suspend fun`: escritura que espera sin bloquear la UI.
- La implementación puede usar Room, API o un *fake* para pruebas: la UI no depende de eso.

## ViewModel: un estado observable, una intención

```kotlin
class OrdenesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(OrdenesUiState())
    val uiState = _uiState.asStateFlow()

    fun cambiarBusqueda(texto: String) {
        _uiState.update { anterior -> anterior.copy(busqueda = texto) }
    }
}
```

- El ViewModel es **propietario** del valor modificable; la pantalla solo observa.
- `update` calcula una nueva versión desde la anterior; `copy` conserva los demás campos.

## Compose: Route + Content

```kotlin
@Composable
fun OrdenesRoute(vm: OrdenesViewModel) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    OrdenesContent(
        estado = estado,
        onBuscar = vm::cambiarBusqueda
    )
}
```

- **Route:** obtiene el estado y conecta interacciones con el ViewModel.
- **Content:** recibe valores y callbacks; se prueba con un estado fabricado.
- `vm::cambiarBusqueda`: referencia a función, equivale a un callback que recibe el texto.

## La arquitectura completa

```
Compose ◄─StateFlow─ ViewModel ◄─Flow─ Repository ── Room / API (datos durables)
   └─────acción────►     └────escritura────►
```

**Acción → ViewModel → Repository → datos → Flow → UiState → Compose.**

## Errores y experiencia de usuario

- Distinguir: carga inicial sin información, datos disponibles, filtro sin coincidencias, fallo de lectura, fallo de escritura.
- Decisiones útiles: mantener caché visible cuando tenga sentido, feedback claro, reintento, evitar indicador de carga infinito.
- Ejemplo: distinguir “cambio local guardado, sincronización pendiente” de “no se pudo guardar el cambio”.

> **No convertir un error técnico en una lista vacía silenciosa.**

## Ciclo de vida y offline-first

1. **Rotación:** Compose se recrea, el ViewModel conserva su estado.
2. **Segundo plano:** la recolección de la UI se detiene y reanuda con Lifecycle.
3. **Muerte del proceso:** el ViewModel no es almacenamiento durable; restaurar claves pequeñas (SavedStateHandle) y recuperar datos del Repository.
4. **Sin red:** un Repository con fuente local sigue mostrando información y aplica una política de sincronización explícita.

> ¿Cuál es la **fuente de verdad** de una orden: la lista momentánea en Compose o el almacenamiento administrado por el Repository? → el Repository.

## Verificar calidad

| Nivel | Escenario | Evidencia |
| --- | --- | --- |
| ViewModel | Cambiar búsqueda y recibir lista nueva | UiState esperado |
| Content (Compose) | Mostrar carga, lista vacía o fallo | Render correcto |
| Repository | Modificar orden sin inconsistencias | Nueva emisión |
| Lifecycle | Rotar y regresar | Estado coherente |
| Resiliencia | Fallo remoto con datos locales previos | Información y aviso |

Un **fake Repository** entrega datos controlados para probar el ViewModel sin red ni base real.

## Antipatrones

| Síntoma | Corrección |
| --- | --- |
| Composable consulta directamente la API | Canalizar por Repository / ViewModel |
| `MutableStateFlow` público | Exponer interfaz de solo lectura |
| Recolección iniciada en cada recomposición | Observar con APIs acordes a Lifecycle |
| Todo resultado enviado en `SharedFlow(replay=0)` | Diferenciar estado recuperable de señal efímera |
| Error de red representado como lista vacía | Exponer el error explícitamente |
| Cada componente con su propia copia de la lista | Definir propietario y fuente de verdad |

## Ejercicio / consigna integradora

**Situación:** una app de órdenes mezcla consultas, búsqueda y actualización en los composables; debe incorporar una base local observable y sincronización remota simulada.

- **Datos:** Orden (identificador, equipo, prioridad, condición de resuelta).
- **Acciones:** buscar, filtrar pendientes, marcar resuelta, reintentar ante fallo.

Implementar una versión mínima con:

1. Repository que observe órdenes y exponga una escritura `suspend`.
2. ViewModel que reciba acciones y produzca estado observable.
3. Compose que represente el estado sin consultar el origen de datos.
4. Búsqueda y filtro con política reactiva justificada.
5. Diferencia explícita entre datos persistentes, estado de pantalla y señales efímeras.

**Preguntas para defender:** ¿qué aporta `sealed` al modelo de carga? ¿Por qué StateFlow para la UI y Flow desde el Repository? ¿Cuándo seguiría siendo razonable LiveData?

**Incidente integrador:** durante una búsqueda el técnico rota el teléfono, pierde conectividad, marca una orden como resuelta y vuelve a abrir la app. Representarlo con un **diagrama de secuencia** (dónde vive cada estado, qué pasa con la escritura, cómo se recupera la información local y qué se muestra al volver).

**Evidencias mínimas:** actualización del Repository visible sin refresh manual; estados de carga, vacío y error; prueba de ViewModel con fake; prueba de Content; dos decisiones con sus compromisos.

## Cinco preguntas para revisar una pantalla

1. ¿Quién es propietario del dato y quién del estado de presentación?
2. ¿Qué llega a Compose como estado y qué sale como acción?
3. ¿Qué observable expresa mejor la semántica: LiveData, Flow o StateFlow?
4. ¿Qué pasa si la pantalla se recrea, la red cae o llega un resultado tardío?
5. ¿Qué prueba detectaría que rompimos la separación de responsabilidades?

> **MVVM útil = límites comprensibles + estado observable + comportamiento verificable**, no una acumulación de clases, operadores o fragmentos de código.

## Referencias

- https://developer.android.com/topic/architecture/ui-layer
- https://developer.android.com/develop/ui/compose/state
- https://developer.android.com/kotlin/flow/stateflow-and-sharedflow
- https://developer.android.com/topic/architecture/recommendations
- https://kotlinlang.org/docs/sealed-classes.html
