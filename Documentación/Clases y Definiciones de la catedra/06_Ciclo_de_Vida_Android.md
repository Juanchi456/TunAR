# El Ciclo de Vida en Android: de Java monolítico a Jetpack Compose y MVVM

> Fuente: *Ciclo_De_Vida_Android_Masterclass.pdf* (Desarrollo Móvil Avanzado). Incluye la app de laboratorio **“Lifecycle Lab”**.

Contenidos: gestión de memoria y SO; evolución histórica (Java, AsyncTask, Fragments vs Kotlin, corrutinas y Flow); paradigma reactivo (ViewModels, Composables, `LifecycleEventEffect`).

---

## Bloque 1 – Fundamentos

### ¿Por qué Android tiene un ciclo de vida tan particular?

**El paradigma móvil**

- Recursos muy limitados: RAM volátil, CPU compartida, batería finita.
- Interrupciones impredecibles: llamadas, notificaciones, alarmas.
- Multitarea constante: el usuario salta entre apps en segundos.

**El SO como árbitro supremo**

- En desktop un programa sigue abierto hasta que el usuario lo cierra.
- En Android, **el SO puede matar la app en cualquier momento para liberar RAM**.
- La app debe estar lista para **pausarse, ocultarse, morir y resucitar sin que el usuario pierda datos**.

**El contrato del ciclo de vida**

- Android define una **máquina de estados** estricta y entrega **callbacks** (ganchos) para preparar y liberar recursos en cada etapa.
- Si no se respeta: pantallas congeladas (**ANR**), batería drenada o **crashes**.

> 💡 Tu app no es dueña del proceso: es una **invitada** y debe acatar las órdenes del SO.

### Los 3 estados fundamentales de una Activity

1. **Resumed (activa / en foco):** primer plano; recibe toques, teclado y eventos; prioridad máxima de memoria.
2. **Paused:** perdió el foco pero **puede seguir parcial o totalmente visible** (diálogo modal, multiventana). No recibe interacción. Debe ser ultrarrápido porque bloquea el inicio de la siguiente pantalla.
3. **Stopped / Destroyed:**
   - *Stopped:* ya no es visible (otra pantalla completa la tapó o el usuario fue a Home). Candidata número uno a ser purgada por el SO.
   - *Destroyed:* eliminada de la RAM (por `finish()` o falta crítica de recursos).

> 💡 **Visible ≠ con foco.** Puede ser visible y estar en Paused; si no se ve en absoluto, está en Stopped.

### La máquina de estados: simetría de callbacks

| Par | Nivel | Uso |
| --- | --- | --- |
| `onCreate()` ↔ `onDestroy()` | Existencia / proceso | Inicialización pesada de UI, dependencias y enlaces; `onDestroy` libera todo |
| `onStart()` ↔ `onStop()` | Visibilidad | `onStart` hace visible la pantalla; `onStop` se invoca cuando deja de verse |
| `onResume()` ↔ `onPause()` | Interacción / foco | `onResume` toma el control; `onPause` lo cede |
| `onRestart()` | Puente | Cuando una Activity en Stopped vuelve a mostrarse |

**Reglas de oro (principio de espejo):** todo recurso que se registra o enciende en un método se desregistra o apaga en su simétrico.

- Suscripción al GPS en `onStart()` → cancelar en `onStop()`.
- Vista previa de cámara en `onResume()` → pausar en `onPause()`.
- Canal de base de datos en `onCreate()` → cerrar en `onDestroy()`.
- **Romper la simetría es la causa n.º 1 de memory leaks.**

---

## Bloque 2 – Desglose de callbacks

### Flujo de entrada: `onCreate()` → `onStart()` → `onResume()`

| Callback | Cuándo | Propósito | Tareas |
| --- | --- | --- | --- |
| `onCreate()` | Una sola vez al nacer la Activity | “Construir los cimientos” | `setContent` (Compose) o `setContentView` (XML), inyección de dependencias, observar flujos. Recibe `savedInstanceState` (Bundle con estado previo si viene de una recreación). **Peligro:** I/O o red acá congela el arranque en pantalla negra |
| `onStart()` | Después de `onCreate()` o de `onRestart()` | “Hacerse visible” | La UI ya se renderiza pero **aún no recibe eventos**. Registrar observadores de visibilidad, verificar permisos dinámicos |
| `onResume()` | Pasa a primer plano total | “Tomar el control interactivo” | 100 % interactiva (animaciones a 60/120 FPS, sensores). Reanudar refrescos, abrir cámara, iniciar sonido. Debe ser ágil |

> 💡 `onCreate` configura la estructura; `onStart` dibuja la pantalla; `onResume` le entrega las riendas al usuario.

### Flujo de salida: `onPause()` → `onStop()` → `onDestroy()`

| Callback | Cuándo | Reglas / tareas |
| --- | --- | --- |
| `onPause()` | El usuario empieza a salir o un diálogo tapa el foco | **Debe ejecutarse en microsegundos**: la siguiente pantalla no se dibuja hasta que termine. Pausar video, física de juegos, liberar cámara. **Prohibido:** guardar datos pesados en SQLite o hacer HTTP |
| `onStop()` | La Activity quedó completamente tapada o se pulsó Home | Oculta. **Momento de asegurar los datos:** guardar borradores en persistencia (DataStore / Room), cancelar suscripciones pesadas de red. **Riesgo:** desde acá el SO puede matar el proceso sin aviso |
| `onDestroy()` | `finish()` explícito o cambio de configuración (giro) | **No se garantiza que se llame** si el SO mata el proceso por falta de memoria. Liberar subprocesos nativos, cerrar cursores, cancelar corrutinas. La instancia queda para el Garbage Collector |

> 💡 `onPause()` es un **semáforo amarillo**: actuá rápido porque bloquea al resto. `onStop()` es el momento de asegurar los datos.

### Pregunta de examen: ¿`onPause()` u `onStop()`?

**Caso A – Diálogo / modal translúcido (DialogActivity):**

- La Activity A sigue visible en bordes y fondo → ejecuta **solo `onPause()`**; **no** ejecuta `onStop()`.
- Al cerrar el diálogo vuelve directo a `onResume()`, sin `onRestart()` ni `onStart()`.

**Caso B – Navegación a pantalla completa (A lanza B):**

1. A → `onPause()`
2. B → `onCreate()` → `onStart()` → `onResume()`
3. A → `onStop()` (solo cuando B ya es visible)

Al volver con **Back**:

1. B → `onPause()`
2. A → `onRestart()` → `onStart()` → `onResume()`
3. B → `onStop()` → `onDestroy()`

> 💡 **La visibilidad es la frontera:** si la pantalla sigue viéndose aunque sea un 1 %, está en `onPause`; si queda 100 % tapada, entra en `onStop`.

### Recreación: giro de pantalla y *process death*

**Cambio de configuración (giro):** el SO **destruye por completo la Activity y la crea de nuevo** para que el motor de recursos cargue layouts, dimensiones e imágenes para apaisado (`res/layout-land`).

```
onPause → onStop → onSaveInstanceState → onDestroy
→ onCreate → onStart → onRestoreInstanceState → onResume
```

**Process death (muerte por RAM):**

1. El usuario manda la app a segundo plano (`onStop`).
2. Abre un juego pesado que consume el 90 % de la RAM.
3. Android mata silenciosamente el proceso de la app.
4. Al volver, Android recrea la app, pero **toda la memoria RAM estática se reseteó**.

- Solución histórica: `onSaveInstanceState(Bundle)`.
- Solución moderna: **`ViewModel` + `SavedStateHandle`**.

> 💡 Un giro equivale a destruir y revivir la Activity. La arquitectura debe soportar la pérdida total de variables en RAM.

---

## Bloque 3 – Evolución histórica

### La era arcaica en Java: las “God Activities” (2008–2012)

- No existía Jetpack ni arquitectura oficial recomendada.
- La Activity era una **God Class** de ~2.000 líneas: inflaba XML y hacía decenas de `findViewById()`, implementaba `OnClickListener`, hacía HTTP directo y parseaba JSON a mano, manejaba SQLite con `SQLiteOpenHelper`.
- Resultado: código espagueti imposible de testear.

**El infierno de los memory leaks – AsyncTask:**

- `AsyncTask` era la clase oficial para trabajo en segundo plano y solía crearse como **clase interna no estática**.
- En Java toda *inner class* mantiene una **referencia implícita a la clase contenedora** (la Activity).
- Si el usuario giraba la pantalla durante una descarga, la Activity vieja se destruía pero **no podía ser recolectada** → fuga masiva y `OutOfMemoryError`.

### Fragments: el doble ciclo de vida (Android 3.0 Honeycomb, 2011)

- Con las tablets se buscaba panel maestro + detalle; una Activity por pantalla ya no alcanzaba.
- **Fragments:** “mini actividades” reutilizables que se agregan/reemplazan dinámicamente con `FragmentManager`.
- Problema: **dos ciclos de vida desincronizados**: el de la instancia del Fragment y el de su **vista**.
- Al navegar, la vista se destruía en `onDestroyView()` pero el Fragment seguía vivo en el BackStack; si se guardaban referencias a Views sin ponerlas en `null` en `onDestroyView()` → memory leak grave.

### Android Architecture Components (Google I/O 2017)

**Inversión de control: `LifecycleOwner`**

- La Activity y el Fragment anuncian su estado.
- `LifecycleObserver` / `DefaultLifecycleObserver`: cualquier componente (reproductor, GPS) se suscribe al ciclo de vida y **se autogestiona**; ya no hace falta poner inicialización/parada dentro de la Activity.

**ViewModel y LiveData**

- **ViewModel:** ciclo de vida desacoplado de la Activity; **sobrevive a la rotación** y no se destruye hasta `finish()`.
- **LiveData:** contenedor observable consciente del ciclo de vida; solo notifica si la UI está en **STARTED/RESUMED**; en background no gasta CPU ni rompe la app.

### La revolución de Kotlin: corrutinas y Flow

- Kotlin reemplaza a Java como lenguaje preferido (Kotlin-first): sintaxis limpia y **null-safety** en compilación.
- **Corrutinas:** asincronía sin *callback hell*; código asíncrono que se lee secuencial.
- **Scopes conscientes del ciclo de vida:**
  - `lifecycleScope`: ligado a la Activity; al destruirse, se cancelan sus tareas.
  - `viewModelScope`: ligado al ViewModel; sobrevive a rotaciones y se cancela en `onCleared()`.
- **Flow / StateFlow:** reemplazo moderno y reactivo de LiveData.
- **`repeatOnLifecycle(Lifecycle.State.STARTED)`:** API para pausar/reanudar la recolección de flujos según visibilidad.

### Cuadro comparativo

| Aspecto | Era Java (pre-Jetpack) | Era Kotlin moderna (Jetpack & Compose) |
| --- | --- | --- |
| Lenguaje | Java 6/7/8 verboso | Kotlin idiomático, conciso, null-safe |
| UI | `findViewById()`, casting manual | Compose declarativo, sin XML |
| Hilos | AsyncTask, Thread, Handlers | Corrutinas (`Dispatchers.IO`, `Main`) |
| Estado | Variables de clase que se perdían al girar | ViewModel + StateFlow + SavedStateHandle |
| Fugas | Muy comunes (inner classes, Context) | Raras, prevenidas por concurrencia estructurada |
| Observación | Callbacks manuales acoplados | `collectAsStateWithLifecycle()` |

---

## Bloque 4 – La era actual (Compose & MVVM)

### ¿Por qué el ViewModel sobrevive al giro?

- No está atado a la instancia de la Activity sino a un contenedor: el **`ViewModelStore`**.
- Durante un giro: la Activity A1 se destruye; el ViewModel permanece en el `ViewModelStore`; la nueva A2 se conecta al **mismo** ViewModel.
- **Muere** solo cuando la Activity llama a `finish()` o el usuario la cierra definitivamente → se ejecuta **`onCleared()`**.

**MVVM + UDF:**

- La UI (Compose) solo pinta y emite eventos.
- El ViewModel retiene el estado y la lógica de presentación.
- Expone un estado inmutable: `val uiState: StateFlow<UiState>` (y `SharedFlow` para eventos).
- **`SavedStateHandle`:** mapa clave-valor inyectado en el ViewModel que sobrevive incluso a la **muerte del proceso**.

### ¿Tienen ciclo de vida los Composables?

- En Views (XML) cada vista era un objeto pesado con estado interno. En Compose, los `@Composable` son **funciones idempotentes** que describen la UI para un estado dado.
- Un Composable **no** es Activity ni Fragment: **no tiene `onCreate`, `onStart`, `onResume` ni `onPause`**.
- Sus 3 fases:
  1. **Enter Composition:** se ejecuta por primera vez y entra al árbol de composición.
  2. **Recompose 0..N veces:** se re-ejecuta cuando cambia el estado que lee (puede ocurrir decenas de veces por segundo).
  3. **Leave Composition:** deja de ser necesario (p. ej., un `if` pasa a `false`) y sale del árbol.

### Efectos secundarios conscientes del ciclo de vida

- **`LaunchedEffect(key)`:** lanza una corrutina en el contexto de la composición; se cancela si el composable sale o si cambia la `key`. Ideal para cargas únicas, animaciones o navegación tras un evento.
- **`DisposableEffect(key)`:** para recursos que requieren limpieza; define `onDispose { }`, que se ejecuta al abandonar el árbol. Ideal para desregistrar listeners o apagar sensores.
- APIs de `androidx.lifecycle:lifecycle-runtime-compose`:

```kotlin
LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    // Se ejecuta cada vez que la Activity anfitriona entra en onResume
}

LifecycleStartEffect(Unit) {
    // Lógica al hacerse visible (onStart)
    onStopOrDispose {
        // Limpieza al dejar de ser visible (onStop) o salir de la composición
    }
}
```

> 💡 `DisposableEffect` limpia al salir de la composición. `LifecycleEventEffect` conecta el composable con el ciclo de vida de Android.

### Consumo seguro: `collectAsState` vs `collectAsStateWithLifecycle`

```kotlin
// ❌ Riesgo
val state by viewModel.flow.collectAsState()

// ✅ Estándar (recomendado por Google desde 2022)
val state by viewModel.flow.collectAsStateWithLifecycle()
```

- `collectAsState()` consume mientras el composable esté en la composición: **si el usuario pulsa Home (onStop), el flujo sigue consumiéndose** → gasto de batería, datos y CPU sin que nadie mire.
- `collectAsStateWithLifecycle()` usa internamente `repeatOnLifecycle(STARTED)`: **pausa** la recolección en `onStop()` y la **reanuda** al volver.

> 💡 En Compose moderno, **nunca** usar `collectAsState()` para flujos de ViewModel; usar **siempre** `collectAsStateWithLifecycle()`.

### De múltiples Activities a Single Activity

- **Clásico (multi-activity):** cada pantalla era una Activity declarada en `AndroidManifest.xml`; navegar requería Intents y datos serializables; cada cambio implicaba `onPause(A) → onCreate(B) → onStop(A)`; más memoria y animaciones difíciles.
- **Moderno (Single Activity + Navigation Compose):** una única `MainActivity` anfitriona; las pantallas son composables gobernados por un **`NavHost`**; el ciclo de vida del SO pertenece a la `MainActivity`; cada destino tiene su propio **`NavBackStackEntry`** con un `Lifecycle` local y un `ViewModelStore` propio.

---

## Bloque 5 – Buenas prácticas y caso práctico

### 3 errores letales

1. **Fugas de Context en objetos estáticos:** guardar una `Activity` en un `object` (singleton) o clase estática → la Activity nunca se libera. *Solución:* `applicationContext` o inyección de dependencias.
2. **Trabajo pesado bloqueante en `onPause()`:** SQL o red sincrónica congela la app entrante → **ANR**.
3. **Asumir que `onDestroy()` siempre se llama:** si el SO mata el proceso, los datos guardados solo ahí se pierden.

### Buenas prácticas indispensables

- Principio de simetría: registrar en `onStart` / desregistrar en `onStop`; abrir en `onResume` / pausar en `onPause`.
- Usar **ViewModel** para retener datos en cambios de configuración.
- Usar **SavedStateHandle** para estado crítico ante *process death*.
- Corrutinas con scopes acotados (`viewModelScope`, `lifecycleScope`).
- Monitorear fugas con **LeakCanary** en vistas complejas.

### Caso práctico: app “Lifecycle Lab”

Desarrollada en Kotlin + Compose para la clase:

- **`BaseTrackedActivity`:** Activity base abstracta que intercepta e instrumenta todos los callbacks.
- **`LifecycleTracker`:** guarda un `Vector<LifecycleEntry>` en RAM (actualiza la UI en tiempo real vía `StateFlow`) y escribe en *append* sobre `lifecycle_log.txt` en almacenamiento interno privado (`context.filesDir`).
- Pantallas: **MainActivity** (tablero con semáforo de estados), **SecondActivity** (fuerza `onStop`/`onRestart`), **DialogActivity** (tema translúcido: `onPause` sin `onStop`), **LogViewerActivity** (visor del TXT con exportación vía `FileProvider`), **TheoryActivity** (tarjetas de estudio).

### Experimentos guiados

1. **Diálogo vs pantalla completa:** “Modo Diálogo” → `onPause()` pero nunca `onStop()`; al cerrar vuelve a `onResume()`. “Segunda Pantalla” → ahora sí `onStop()`.
2. **Recreación y giro:** buscar `onSaveInstanceState → onDestroy → onCreate` con `savedInstanceState != null`.
3. **Segundo plano (Home) y vuelta:** no hay `onCreate()`; se ejecuta `onRestart() → onStart() → onResume()`.
4. **Persistencia tras la muerte:** cerrar con `finish` o desde multitarea; reabrir y verificar que el TXT conserva la sesión.

### Principios clave (cierre)

1. **El SO manda:** la app se adapta a la memoria y prioridades del dispositivo.
2. **Simetría:** lo que se inicia en una fase se libera en la complementaria.
3. **Desacoplamiento:** la UI no retiene lógica de negocio → ViewModel + StateFlow.
4. **Respeto de batería:** `collectAsStateWithLifecycle()`.
5. **Persistencia confiable:** no confiar en `onDestroy()`; **persistir en `onStop()`**.

**Referencias:** developer.android.com/guide/components/activities/activity-lifecycle · developer.android.com/jetpack/compose/lifecycle
