# Jetpack Compose y Material Design 3

> Fuentes: *Apuntes de Clase. Jetpack Compose.pdf* (UADE, 24/04/2026 – Estructura, composables y Material Design) y *Compose y Material3.pptx* (Adrian A. Narducci).

## 1. ¿Qué es Jetpack Compose?

- **Toolkit moderno y declarativo** de Android para construir UI nativa **en Kotlin, sin XML**.
- Reemplaza el modelo de archivos XML + clases `View` por **funciones composables**.
- Ventajas: menos código *boilerplate*, más intuitivo y reactivo, mejor performance y mantenibilidad.
- Idea central:

```
UI = f(estado)
```

La pantalla depende de los datos actuales; cuando cambian, Compose vuelve a ejecutar las partes necesarias (**recomposición**).

## 2. De imperativo (XML) a declarativo (Kotlin)

**Imperativo (XML tradicional):** se describe *cómo* construir y modificar la UI paso a paso (`findViewById`, `setText`, `setOnClickListener`…). Mucho código repetitivo y difícil de mantener sincronizado con el estado.

```kotlin
val texto = findViewById<TextView>(R.id.texto)
texto.text = "Resultado actualizado"
```

**Declarativo (Compose):** se describe *qué* debe mostrar la UI según el estado; se actualiza sola cuando el estado cambia.

```kotlin
@Composable
fun PantallaSaludo(nombre: String) {
    Text(text = "Hola, $nombre")
}
```

La función no busca un `TextView` ni setea propiedades: describe que, para cierto `nombre`, se muestra un texto. Un composable de UI **recibe datos y emite elementos de interfaz; normalmente no devuelve nada**.

## 3. Estructura básica de una app con Compose

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                PantallaPrincipal()
            }
        }
    }
}

@Composable
fun PantallaPrincipal() {
    Text(text = "Hola Jetpack Compose")
}
```

Tres niveles:

1. La **Activity**, que sigue teniendo el ciclo de vida clásico de Android.
2. El bloque **`setContent { }`**, que conecta la Activity con Compose.
3. Las funciones **`@Composable`**, que definen la interfaz.

Estructura de proyecto sugerida (Compose no significa “todo en un archivo”; no elimina la necesidad de arquitectura):

```
app/
 └── src/main/java/com/ejemplo/app/
      ├── MainActivity.kt
      ├── ui/
      │    ├── screens/
      │    │    └── PantallaPrincipal.kt
      │    ├── components/
      │    │    └── TarjetaResultado.kt
      │    └── theme/
      │         ├── Color.kt
      │         ├── Theme.kt
      │         └── Type.kt
      └── data/
           └── ...
```

## 4. ¿Qué es una función composable?

Función de Kotlin anotada con **`@Composable`**, que indica al compilador de Compose que participa en la construcción de la UI.

```kotlin
@Composable
fun Saludo(nombre: String) {
    Text(text = "Hola, $nombre")
}

@Composable
fun PantallaPrincipal() {
    Column {
        Saludo(nombre = "Ana")
        Saludo(nombre = "Luis")
    }
}
```

- `@Composable` → puede emitir UI.
- Parámetros → datos que entran.
- `Text()` → genera un elemento visual.
- No retorna un `View`: **describe** qué mostrar.
- Una interfaz en Compose es una **composición de funciones** (de ahí el nombre).

Plantilla típica que genera Android Studio:

```kotlin
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}
```

## 5. Elementos principales de un composable

### 5.1 Parámetros de entrada

Hacen al composable flexible y reutilizable. No debería depender de variables globales ni datos ocultos: debe **recibir lo que necesita por parámetro**.

```kotlin
@Composable
fun Mensaje(texto: String) {
    Text(text = texto)
}

Mensaje("Bienvenido")
Mensaje("Error de validación")
```

### 5.2 Elementos visuales básicos

`Text()`, `Button()`, `TextField()`, `Image()`, `Card()`, `Column()`, `Row()`, `Box()`. Todos son composables (funciones), no clases visuales como `TextView`.

```kotlin
@Composable
fun FormularioSimple() {
    Column {
        Text(text = "Ingrese su nombre")
        TextField(value = "", onValueChange = {})
        Button(onClick = {}) {
            Text(text = "Aceptar")
        }
    }
}
```

### 5.3 Layouts: Column, Row y Box

- **Column:** organiza elementos **verticalmente** (uno debajo del otro).
- **Row:** organiza elementos **horizontalmente** (uno al lado del otro).
- **Box:** **apila/superpone** elementos (como un `FrameLayout`).
- Parámetros importantes: `verticalArrangement` / `horizontalArrangement` y `verticalAlignment` / `horizontalAlignment`.

```kotlin
Column { Text("Uno"); Text("Dos"); Text("Tres") }
Row { Text("Nombre:"); Text("Ana") }
Box { Text("Contenido") }
```

Compose transforma el estado en UI en **tres fases: composición, layout y dibujo**. Ofrece layouts listos y permite crear layouts personalizados.

### 5.4 Modifier

Forma de dar **estilo, tamaño, posición, interacción y comportamiento** a un elemento. Se **encadenan** con `.` (el orden importa).

```kotlin
Text(
    text = "Hola",
    modifier = Modifier
        .padding(16.dp)
        .fillMaxWidth()
)
```

Ejemplos comunes: `.padding(16.dp)`, `.size(200.dp)`, `.fillMaxSize()`, `.fillMaxWidth()`, `.height(80.dp)`, `.background(Color.LightGray)`, `.clickable { }`, `.border(...)`, `.shadow(...)`, `.align(Alignment.End)`.

**Patrón clave:** recibir un `modifier: Modifier = Modifier` como parámetro, para que quien usa el componente decida ubicación y tamaño (evita componentes rígidos).

```kotlin
@Composable
fun TarjetaUsuario(nombre: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Text(text = nombre)
    }
}

TarjetaUsuario(nombre = "Carlos", modifier = Modifier.fillMaxWidth())
```

### 5.5 Estado

Datos que cambian durante la ejecución.

```kotlin
@Composable
fun FormularioNombre() {
    var nombre by remember { mutableStateOf("") }

    TextField(
        value = nombre,
        onValueChange = { nuevoValor -> nombre = nuevoValor }
    )
    Text(text = "Hola, $nombre")
}
```

- **`remember`**: conserva un valor entre recomposiciones.
- **`mutableStateOf`**: crea un estado **observable** por Compose; al cambiar, se recompone lo que depende de él.
- **`rememberSaveable`**: además sobrevive a recreaciones (p. ej., rotación) usando el estado guardado.

## 6. Recomposición

Proceso por el que Compose **vuelve a ejecutar funciones composables** cuando cambian sus parámetros o el estado que leen.

```kotlin
@Composable
fun Contador() {
    var contador by remember { mutableStateOf(0) }
    Column {
        Text(text = "Valor: $contador")
        Button(onClick = { contador++ }) {
            Text(text = "Incrementar")
        }
    }
}
```

- No hace falta `textView.text = contador.toString()`: Compose actualiza la UI a partir del nuevo estado.
- **Smart recomposition:** Compose recompone solo lo que realmente cambió y puede omitir recomposiciones si los parámetros no cambian.
- Ciclo de vida de un composable: **entra en la composición → se recompone 0..N veces → sale de la composición** (ver archivo 06).

## 7. Buenas prácticas al escribir composables

Un composable debe ser **rápido, predecible (idempotente) y sin efectos secundarios innecesarios**, porque puede ejecutarse muchas veces.

❌ Mal: genera un número nuevo en cada recomposición.

```kotlin
@Composable
fun NumeroAleatorio() {
    val numero = Random.nextInt(1, 100)
    Text(text = "Número: $numero")
}
```

✅ Bien: el evento modifica el estado.

```kotlin
@Composable
fun NumeroAleatorio() {
    var numero by remember { mutableStateOf(0) }
    Column {
        Text(text = "Número: $numero")
        Button(onClick = { numero = Random.nextInt(1, 100) }) {
            Text("Generar")
        }
    }
}
```

**Regla de la cátedra:**

1. La UI describe.
2. Los eventos notifican.
3. La lógica modifica el estado.
4. El cambio de estado actualiza la UI.

## 8. Separación entre vista y lógica

Mezclar cálculo en la UI funciona para un primer ejemplo, pero: la vista contiene lógica, no hay validación, falla con texto no numérico y es difícil de probar. Mejor extraer la lógica a una función pura:

```kotlin
fun sumar(a: String, b: String): String {
    val numero1 = a.toDoubleOrNull()
    val numero2 = b.toDoubleOrNull()
    return if (numero1 != null && numero2 != null) {
        (numero1 + numero2).toString()
    } else {
        "Ingrese números válidos"
    }
}

@Composable
fun PantallaSuma() {
    var numero1 by remember { mutableStateOf("") }
    var numero2 by remember { mutableStateOf("") }
    var resultado by remember { mutableStateOf("") }

    Column {
        TextField(value = numero1, onValueChange = { numero1 = it }, label = { Text("Número 1") })
        TextField(value = numero2, onValueChange = { numero2 = it }, label = { Text("Número 2") })
        Button(onClick = { resultado = sumar(numero1, numero2) }) { Text("Sumar") }
        Text(text = resultado)
    }
}
```

## 9. State hoisting (elevación del estado)

Sacar el estado de un composable hijo y pasarlo desde el padre: se reemplaza la variable interna por **dos parámetros: el valor actual y una función de cambio** (`value` + `onValueChange`).

```kotlin
@Composable
fun CampoNombre(nombre: String, onNombreChange: (String) -> Unit) {
    TextField(
        value = nombre,
        onValueChange = onNombreChange,
        label = { Text("Nombre") }
    )
}

@Composable
fun PantallaFormulario() {
    var nombre by remember { mutableStateOf("") }
    Column {
        CampoNombre(nombre = nombre, onNombreChange = { nombre = it })
        Text(text = "Hola, $nombre")
    }
}
```

Ventajas: componente más reutilizable (*stateless*), el padre controla el estado, lógica más clara, más fácil de testear y previsualizar.

## 10. Material Design

Sistema de diseño de Google para interfaces **consistentes, usables y coherentes**. No es solo “botones lindos”: incluye reglas de color, tipografía, espaciado, formas, movimiento, jerarquía visual e interacción.

En Compose se implementa con composables: `Button`, `Card`, `Scaffold`, `TopAppBar`, `FloatingActionButton`, `TextField`, `NavigationBar`, `Snackbar`.

Por qué importa:

- **Usuario:** consistencia; la app se comporta de forma familiar.
- **Desarrollador:** reduce decisiones arbitrarias (componentes ya diseñados y accesibles).
- **Ingeniería:** mantenibilidad y escalabilidad.
- **Accesibilidad:** ayuda con contraste, tamaño, jerarquía e interacción (sin eximir de validarla).

## 11. Material 3 (Material You) y MaterialTheme

- Versión más reciente de Material; **las apps nuevas deben usar Material 3** en lugar de Material 2.
- **Dynamic Color:** los colores se adaptan al fondo de pantalla del usuario.
- Accesibilidad mejorada y personalización profunda.
- `MaterialTheme` define el tema con **tres subsistemas: color (`ColorScheme`), tipografía (`Typography`) y formas (`Shapes`)**.
- `ColorScheme`: `primary`, `secondary`, `tertiary`, `surface`, etc.
- Tipografía Material: `displayLarge`, `headlineMedium`, `headlineSmall`, `titleMedium`, `bodyLarge`, etc.

```kotlin
MaterialTheme(
    colorScheme = colorScheme,
    typography = typography,
    shapes = shapes
) {
    App()
}
```

Los componentes Material toman su apariencia del tema activo; un `Button` no necesita definir colores ni bordes a mano. Android Studio genera un tema propio del proyecto (en el ejemplo de clase, `ComposTaskManagerTheme { Scaffold(...) { TaskScreen() } }`) en `ui/theme/`.

## 12. Componentes Material 3 clave

- **Scaffold:** estructura base de la pantalla; organiza `topBar`, contenido, `floatingActionButton`, `snackbarHost` y `bottomBar`, y provee los **`paddingValues`** correctos para no tapar contenido con las barras.
- **TopAppBar:** barra superior con título, navegación y acciones (requiere `@OptIn(ExperimentalMaterial3Api::class)`).
- **FloatingActionButton (FAB):** acción principal (generalmente “+”).
- **Card:** contenedor elevado para contenido agrupado.
- **Button:** variantes Filled, Outlined, Text, etc.
- **Text:** usa la tipografía del tema.

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaConScaffold() {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Mi aplicación") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {}) { Text("+") }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text("Contenido principal")
        }
    }
}
```

## 13. Ejemplo completo: formulario con Compose y Material 3

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                PantallaPrincipal()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal() {
    var nombre by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("Ingrese su nombre") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Ejemplo Compose") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Formulario de saludo",
                style = MaterialTheme.typography.headlineSmall
            )
            TextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                mensaje = if (nombre.isNotBlank()) "Hola, $nombre" else "Debe ingresar un nombre"
            }) {
                Text("Saludar")
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(text = mensaje, modifier = Modifier.padding(16.dp))
            }
        }
    }
}
```

Integra: `MainActivity` (entrada), `setContent` (activa Compose), `MaterialTheme` (sistema visual), `Scaffold` (estructura), `Column` (vertical), `TextField` (entrada), `Button` (evento), `remember`/`mutableStateOf` (estado local), `Card` (agrupación), `Modifier` (tamaño, padding, distribución).

**Lectura técnica:** cada vez que el usuario escribe se ejecuta `onValueChange = { nombre = it }` (`it` es el nuevo texto); cambia el estado y Compose recompone el `TextField`. Al pulsar el botón cambia `mensaje` y se actualiza el `Text` de la tarjeta. **No se modifica la tarjeta: se modifica el estado.**

### Ejemplo de la clase (Task Manager) conectado a un ViewModel

```kotlin
Column(
    modifier = Modifier
        .padding(padding)
        .fillMaxSize()
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
) {
    Text(text = "Nueva Tarea", style = MaterialTheme.typography.titleMedium)

    OutlinedTextField(
        value = viewModel.taskName,
        onValueChange = { viewModel.onNameChange(it) },
        label = { Text("Nombre de la tarea") },
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = { viewModel.addTask() },
        modifier = Modifier.align(Alignment.End)
    ) {
        Text("Agregar")
    }
}
```

## 14. Componente visual vs lógica de negocio

Compose no es “solo dibujar pantallas”: obliga a decidir qué pertenece a la UI y qué a la lógica. En apps serias, la lógica va separada y testeable:

```kotlin
fun generarSaludo(nombre: String): String =
    if (nombre.isNotBlank()) "Hola, $nombre" else "Debe ingresar un nombre"

Button(onClick = { mensaje = generarSaludo(nombre) }) { Text("Saludar") }
```

La UI es una capa de presentación, no el lugar para mezclar validaciones, reglas de negocio, cálculos, persistencia y navegación.

## 15. Compose y arquitectura

```
UI Composable
   ↓ eventos
ViewModel
   ↓ estado
UI Composable
```

- La UI muestra el estado; el usuario genera eventos; el ViewModel los procesa; el estado cambia; Compose recompone.
- Composable → mostrar. ViewModel → estado y lógica de presentación. Dominio → reglas profundas. Datos → persistencia, red, fuentes externas.

```kotlin
@Composable
fun Pantalla(viewModel: MiViewModel) {
    val estado = viewModel.estado
    PantallaContenido(
        estado = estado,
        onEvento = { evento -> viewModel.procesar(evento) }
    )
}
```

## 16. Errores comunes al aprender Compose

- Poner demasiada lógica en el `onClick` (validaciones, cálculos, base de datos, navegación…). El `onClick` debe **disparar una acción**, no ser el centro de la app.
- Composables demasiado grandes (cientos de líneas → dividir).
- No recibir `Modifier` como parámetro en componentes reutilizables.
- No entender la recomposición: operaciones costosas o efectos secundarios en el cuerpo del composable.

## 17. Importancia académica

Compose permite enseñar: programación declarativa, separación de responsabilidades, estado y eventos, reactividad, composición y reutilización de componentes, diseño de interfaces, arquitectura de presentación, mantenibilidad y pruebas. Una app no es “pantallas con botones”, sino un sistema donde la **UI representa un estado y dispara acciones controladas**.
