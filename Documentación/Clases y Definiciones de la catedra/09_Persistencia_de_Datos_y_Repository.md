# Persistencia de datos en Android: de memoria local a backend usando el patrón Repository

> Fuente: *apuntePersistencia.pdf* – Apuntes de Clase, UADE (24/04/2026). Complementa al archivo `10_Room_y_SQLite.md`.
>
> ⚠️ Nota: los ejemplos de Compose de este apunte usan `collectAsState()`. El criterio del resto de la materia es usar **`collectAsStateWithLifecycle()`** para flujos del ViewModel.

## 1. ¿Qué significa persistir datos?

Guardar información para que **no se pierda** al terminar la ejecución, cerrar una pantalla, rotar el dispositivo o apagar el teléfono.

No todos los datos son iguales: algunos viven solo mientras la app está abierta; otros entre sesiones; otros se sincronizan con un servidor; otros deben estar disponibles sin conexión.

Opciones en Android: datos en memoria, preferencias simples, archivos de texto, almacenamiento interno, almacenamiento externo, base local (SQLite / Room) y persistencia remota (backend).

> **Idea central:** no es “uso lo que conozco”, sino “uso el mecanismo adecuado al **tipo de dato, volumen, sensibilidad, disponibilidad y vida útil**”. Persistir es decidir **dónde, cómo, por cuánto tiempo, con qué seguridad y con qué arquitectura**.

## 2. Persistencia en memoria

```kotlin
var nombre by remember { mutableStateOf("") }
```

Conserva el valor mientras el composable está en composición. Si la app se cierra o la pantalla sale de composición, se pierde.

```kotlin
@Composable
fun PantallaContador() {
    var contador by remember { mutableStateOf(0) }
    Column {
        Text(text = "Contador: $contador")
        Button(onClick = { contador++ }) { Text("Incrementar") }
    }
}
```

Para sobrevivir a cambios de configuración (rotación):

```kotlin
var contador by rememberSaveable { mutableStateOf(0) }
```

`rememberSaveable` usa el mecanismo de estado guardado de Android. Útil para estado de UI, **no es persistencia real de negocio**.

- **Usos adecuados:** campo de texto temporal, estado de un formulario, pestaña seleccionada, valor momentáneo.
- **Usos no adecuados:** usuarios, facturas, tokens sensibles, historial permanente, datos importantes de negocio.

```
remember            -> memoria de la composición
rememberSaveable    -> memoria recuperable ante recreación simple
persistencia real   -> archivo, preferencias, base local o backend
```

## 3. SharedPreferences

Mecanismo clásico para **pares clave-valor simples**: datos pequeños, de configuración o preferencias (tema oscuro, idioma, último usuario, flag de primera ejecución, notificaciones).

```kotlin
class PreferenciasUsuario(private val context: Context) {

    private val prefs = context.getSharedPreferences(
        "preferencias_usuario",
        Context.MODE_PRIVATE
    )

    fun guardarNombre(nombre: String) {
        prefs.edit()
            .putString("nombre", nombre)
            .apply()
    }

    fun obtenerNombre(): String {
        return prefs.getString("nombre", "") ?: ""
    }
}
```

- **Ventajas:** simple, rápido, bueno para valores pequeños, no requiere diseñar una base.
- **Desventajas:** no sirve para datos complejos ni relaciones, no es ideal para listas grandes, no es moderno para flujos reactivos, **no debe usarse como base de datos**.

> **Criterio de ingeniería:** guardar objetos completos serializados como JSON en SharedPreferences no es recomendable. Si aparecen listas, relaciones, búsquedas, filtros o actualizaciones parciales → **Room**.

## 4. DataStore (reemplazo moderno de SharedPreferences)

Guarda datos **clave-valor** (Preferences DataStore) o **tipados mediante Protocol Buffers** (Proto DataStore). Funciona con **corrutinas y Flow** → se integra mejor con arquitecturas reactivas y Compose.

```kotlin
val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private val DARK_MODE = booleanPreferencesKey("dark_mode")

    val darkMode: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[DARK_MODE] ?: false }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE] = enabled
        }
    }
}

// Observación desde la UI
val darkMode by settingsRepository.darkMode.collectAsState(initial = false)
```

SharedPreferences sirve para entender el concepto de clave-valor; DataStore es la solución alineada con Kotlin, corrutinas, Flow y arquitecturas reactivas.

## 5. Archivos de texto

Texto plano, JSON, CSV, XML, binario u otro formato. Útil cuando la información es **documental** o para **exportar/importar** (logs, configuración exportable, notas, CSV, respaldo, JSON).

```kotlin
class ArchivoTextoDataSource(private val context: Context) {

    fun guardarTexto(nombreArchivo: String, contenido: String) {
        context.openFileOutput(nombreArchivo, Context.MODE_PRIVATE).use { output ->
            output.write(contenido.toByteArray())
        }
    }

    fun leerTexto(nombreArchivo: String): String {
        return context.openFileInput(nombreArchivo).bufferedReader().use { reader ->
            reader.readText()
        }
    }
}
```

- **Ventajas:** simple, flexible, bueno para documentos, sirve para exportar.
- **Desventajas:** sin consultas eficientes, sin relaciones ni integridad referencial, incómodo para actualizaciones parciales.

Buena opción para guardar “un documento” o “un bloque de datos”; mala para entidades, relaciones y búsquedas.

## 6. Almacenamiento interno

Espacio **privado de la app**: otras apps no pueden acceder y se **elimina al desinstalar**.

```kotlin
fun guardarEnInterno(context: Context, nombreArchivo: String, contenido: String) {
    context.openFileOutput(nombreArchivo, Context.MODE_PRIVATE).use { output ->
        output.write(contenido.toByteArray())
    }
}

fun leerDesdeInterno(context: Context, nombreArchivo: String): String {
    return context.openFileInput(nombreArchivo).bufferedReader().use { it.readText() }
}

// Alternativa con File y filesDir
val archivo = File(context.filesDir, "datos.txt")
archivo.writeText("Contenido guardado")
val contenido = archivo.readText()
```

Casos adecuados: datos propios de la app, archivos no visibles para el usuario, caché controlada, información auxiliar, configuración interna, datos no compartibles.

> ⚠️ **“Interno” no significa “cifrado”.** Con root, backups inseguros o mala configuración puede haber exposición. Para datos sensibles: cifrado, **Android Keystore** y políticas de backup.

## 7. Almacenamiento externo

Puede ser **app-specific** o **compartido**. “Externo” no siempre significa tarjeta SD.

### 7.1 Externo específico de la app

```kotlin
fun guardarEnExternoApp(context: Context, nombreArchivo: String, contenido: String) {
    val dir = context.getExternalFilesDir(null)
    File(dir, nombreArchivo).writeText(contenido)
}

fun leerDesdeExternoApp(context: Context, nombreArchivo: String): String {
    val dir = context.getExternalFilesDir(null)
    return File(dir, nombreArchivo).readText()
}
```

Para archivos propios que ocupan más espacio o no requieren la misma privacidad: imágenes generadas, temporales grandes, exportaciones, documentos que el usuario podría querer recuperar.

### 7.2 Archivos compartidos con el usuario

- **MediaStore:** imágenes, audio y video.
- **Storage Access Framework (SAF):** documentos elegidos por el usuario.

No escribir arbitrariamente en cualquier ruta: Android moderno restringe el almacenamiento compartido por seguridad y privacidad.

## 8. SQLite directo

Base de datos **relacional embebida**: tablas, inserts, consultas SQL, datos estructurados.

```sql
CREATE TABLE usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    email TEXT NOT NULL
);
```

Con `SQLiteOpenHelper` (hoy no recomendado si se puede usar Room):

```kotlin
class MiDbHelper(context: Context) : SQLiteOpenHelper(context, "app.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE usuarios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                email TEXT NOT NULL
            )
            """
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS usuarios")
        onCreate(db)
    }
}

fun insertarUsuario(db: SQLiteDatabase, nombre: String, email: String) {
    val valores = ContentValues().apply {
        put("nombre", nombre)
        put("email", email)
    }
    db.insert("usuarios", null, valores)
}

fun obtenerUsuarios(db: SQLiteDatabase): List<String> {
    val usuarios = mutableListOf<String>()
    val cursor = db.query("usuarios", arrayOf("nombre", "email"), null, null, null, null, null)
    cursor.use {
        while (it.moveToNext()) {
            usuarios.add("${it.getString(0)} - ${it.getString(1)}")
        }
    }
    return usuarios
}
```

- **Ventajas:** potente, relacional, SQL real, sin servidor.
- **Desventajas:** verboso, propenso a errores, migraciones manuales, sin verificaciones fuertes en compilación, mucho código repetitivo.

## 9. SQL Injection en Android

❌ Peligroso (concatenar entrada del usuario):

```kotlin
val query = "SELECT * FROM usuarios WHERE email = '$email'"
db.rawQuery(query, null)
// email malicioso: ' OR '1'='1
```

✅ Parámetros:

```kotlin
val cursor = db.rawQuery("SELECT * FROM usuarios WHERE email = ?", arrayOf(email))
```

✅ Mejor aún, Room con consultas parametrizadas:

```kotlin
@Query("SELECT * FROM usuarios WHERE email = :email")
suspend fun buscarPorEmail(email: String): UsuarioEntity?
```

**Reglas:** nunca concatenar entrada del usuario en SQL; usar parámetros; validar entradas; no confiar en datos de UI, intents, archivos o backend; usar abstracciones seguras. SQL Injection no desaparece porque la base sea local: en móviles hay que considerar intents, deep links, archivos importados, QR, NFC y respuestas de backend.

## 10. Room (resumen; ver archivo 10 para detalle)

Opción **recomendada de Jetpack** para persistencia local estructurada; se construye **sobre SQLite**. Tres elementos: **Entity, DAO, Database**.

```kotlin
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val email: String
)

@Dao
interface UsuarioDao {
    @Insert
    suspend fun insertar(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios")
    fun obtenerTodos(): Flow<List<UsuarioEntity>>

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun obtenerPorId(id: Int): UsuarioEntity?

    @Delete
    suspend fun eliminar(usuario: UsuarioEntity)
}

@Database(entities = [UsuarioEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
}

val db = Room.databaseBuilder(context, AppDatabase::class.java, "app_database").build()
```

La instancia se centraliza con inyección de dependencias o un contenedor, no se crea en cualquier lugar.

**Ventajas:** menos código repetitivo, mejor integración con Kotlin, soporte para corrutinas y Flow, validación de consultas en compilación, entidades y DAOs claros, mejor separación de responsabilidades.

## 11. Persistencia en backend

Necesaria para: usuarios registrados, pedidos, pagos, mensajes, datos compartidos entre dispositivos, sincronización web-móvil, auditoría, respaldo centralizado, procesos colaborativos. Comunicación por HTTP (REST o GraphQL) con **Retrofit**, Ktor Client u otras.

```kotlin
interface UsuarioApi {
    @GET("usuarios")
    suspend fun obtenerUsuarios(): List<UsuarioDto>

    @POST("usuarios")
    suspend fun crearUsuario(@Body usuario: UsuarioDto): UsuarioDto
}

data class UsuarioDto(val id: Int, val nombre: String, val email: String)
```

- **Ventajas:** persistencia centralizada, datos compartidos entre dispositivos, control del negocio en servidor, auditoría, integración con otros sistemas, sincronización multiusuario.
- **Desventajas:** requiere conectividad, puede fallar por red, mayor latencia, autenticación, proteger la comunicación, diseñar errores, reintentos y estados offline.
- **Seguridad:** TLS, autenticación, autorización, validación server-side, protección de tokens, sesiones, control de errores, logs, rate limiting, diseño seguro de APIs.

## 12. ¿Dónde guardar cada tipo de dato?

| Tipo de dato | Opción razonable |
| --- | --- |
| Estado temporal de pantalla | `remember`, `rememberSaveable` |
| Preferencias simples | DataStore o SharedPreferences |
| Configuración chica clave-valor | DataStore |
| Texto o documento simple | Archivo interno |
| Archivo propio de la app | Almacenamiento interno |
| Archivo grande propio de la app | External app-specific storage |
| Imagen/video compartible | MediaStore |
| Documento elegido por el usuario | Storage Access Framework |
| Datos estructurados locales | Room |
| Datos relacionales complejos | Room / SQLite |
| Datos compartidos entre dispositivos | Backend |
| Datos que deben sobrevivir a la reinstalación | Backend |
| Caché offline | Room + backend |
| Datos sensibles | Evaluar cifrado, Keystore, backend y *threat model* |

> La pregunta no es “¿cuál es mejor?”, sino **“¿mejor para qué?”**.

## 13. Patrón Repository

Aísla al resto de la app del **origen real de los datos**. La UI no debería saber si vienen de memoria, SharedPreferences, DataStore, archivo, Room, SQLite, API, caché o backend.

```
UI / Compose
   ↓
ViewModel
   ↓
Repository
   ↓
DataSource local / remoto / archivo / preferencias / base de datos
```

- ❌ `Composable -> Room`, `Composable -> Retrofit`, `Composable -> SharedPreferences`
- ✅ `Composable -> ViewModel -> Repository -> DataSource`

> **Regla de arquitectura:** la UI no debería saber dónde se guardan los datos. La UI pide datos y envía eventos. El Repository resuelve de dónde vienen, dónde se guardan y cómo se sincronizan.

## 14. DataSource vs Repository

- **DataSource:** sabe hablar con **una fuente concreta**.
- **Repository:** decide cómo usar **una o varias** fuentes.

```
UsuarioLocalDataSource  -> Room
UsuarioRemoteDataSource -> Backend
UsuarioRepository       -> coordina local + remoto
```

Permite cambiar implementaciones (memoria → Room → backend) sin romper la app: los cambios quedan contenidos.

## 15. Repository en memoria

```kotlin
data class Usuario(val id: Int, val nombre: String, val email: String)

interface UsuarioRepository {
    fun obtenerUsuarios(): List<Usuario>
    fun agregarUsuario(usuario: Usuario)
}

class UsuarioMemoryRepository : UsuarioRepository {
    private val usuarios = mutableListOf<Usuario>()
    override fun obtenerUsuarios(): List<Usuario> = usuarios
    override fun agregarUsuario(usuario: Usuario) { usuarios.add(usuario) }
}
```

No persiste, pero enseña la abstracción: la UI solo conoce el contrato.

## 16. Repository con SharedPreferences

```kotlin
interface PerfilRepository {
    fun guardarNombre(nombre: String)
    fun obtenerNombre(): String
}

class PerfilSharedPreferencesRepository(context: Context) : PerfilRepository {
    private val prefs = context.getSharedPreferences("perfil", Context.MODE_PRIVATE)

    override fun guardarNombre(nombre: String) {
        prefs.edit().putString("nombre", nombre).apply()
    }

    override fun obtenerNombre(): String = prefs.getString("nombre", "") ?: ""
}

class PerfilViewModel(private val repository: PerfilRepository) : ViewModel() {
    var nombre by mutableStateOf(repository.obtenerNombre())
        private set

    fun actualizarNombre(nuevoNombre: String) {
        nombre = nuevoNombre
        repository.guardarNombre(nuevoNombre)
    }
}

@Composable
fun PantallaPerfil(viewModel: PerfilViewModel) {
    TextField(
        value = viewModel.nombre,
        onValueChange = { viewModel.actualizarNombre(it) },
        label = { Text("Nombre") }
    )
}
```

## 17. Repository con archivo de texto

```kotlin
interface NotaRepository {
    fun guardarNota(texto: String)
    fun leerNota(): String
}

class NotaArchivoRepository(private val context: Context) : NotaRepository {
    private val nombreArchivo = "nota.txt"

    override fun guardarNota(texto: String) {
        context.openFileOutput(nombreArchivo, Context.MODE_PRIVATE).use { output ->
            output.write(texto.toByteArray())
        }
    }

    override fun leerNota(): String = try {
        context.openFileInput(nombreArchivo).bufferedReader().use { it.readText() }
    } catch (e: FileNotFoundException) {
        ""
    }
}
```

La UI no necesita conocer `openFileOutput`, `File`, rutas ni excepciones.

## 18. Repository con Room (con mappers)

```kotlin
// Dominio
data class Usuario(val id: Int, val nombre: String, val email: String)

// Room
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val email: String
)

// Mappers
fun UsuarioEntity.toDomain() = Usuario(id = id, nombre = nombre, email = email)
fun Usuario.toEntity() = UsuarioEntity(id = id, nombre = nombre, email = email)

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios")
    fun observarUsuarios(): Flow<List<UsuarioEntity>>

    @Insert
    suspend fun insertar(usuario: UsuarioEntity)

    @Delete
    suspend fun eliminar(usuario: UsuarioEntity)
}

interface UsuarioRepository {
    fun observarUsuarios(): Flow<List<Usuario>>
    suspend fun agregarUsuario(usuario: Usuario)
}

class UsuarioRoomRepository(private val usuarioDao: UsuarioDao) : UsuarioRepository {
    override fun observarUsuarios(): Flow<List<Usuario>> =
        usuarioDao.observarUsuarios().map { lista -> lista.map { it.toDomain() } }

    override suspend fun agregarUsuario(usuario: Usuario) {
        usuarioDao.insertar(usuario.toEntity())
    }
}
```

> **Buena práctica:** no exponer `UsuarioEntity` fuera de la capa de datos. `UsuarioEntity` pertenece a Room; `Usuario` al dominio. Así la base de datos no contamina toda la app.

## 19. Repository con backend

```kotlin
data class UsuarioDto(val id: Int, val nombre: String, val email: String)

fun UsuarioDto.toDomain() = Usuario(id = id, nombre = nombre, email = email)
fun Usuario.toDto() = UsuarioDto(id = id, nombre = nombre, email = email)

class UsuarioRemoteRepository(private val api: UsuarioApi) : UsuarioRepository {
    override fun observarUsuarios(): Flow<List<Usuario>> = flow {
        emit(api.obtenerUsuarios().map { it.toDomain() })
    }

    override suspend fun agregarUsuario(usuario: Usuario) {
        api.crearUsuario(usuario.toDto())
    }
}
```

Para la UI el contrato sigue siendo el mismo.

## 20. Repository híbrido: Room + backend (offline-first)

1. La app consulta el backend.
2. Guarda los datos en Room.
3. **La UI observa Room.**
4. Sin internet, la UI sigue mostrando los últimos datos locales.
5. Al volver la red, se sincroniza.

```kotlin
class UsuarioOfflineFirstRepository(
    private val usuarioDao: UsuarioDao,
    private val api: UsuarioApi
) : UsuarioRepository {

    override fun observarUsuarios(): Flow<List<Usuario>> =
        usuarioDao.observarUsuarios().map { lista -> lista.map { it.toDomain() } }

    suspend fun sincronizar() {
        api.obtenerUsuarios().forEach { dto ->
            usuarioDao.insertar(dto.toDomain().toEntity())
        }
    }

    override suspend fun agregarUsuario(usuario: Usuario) {
        val creado = api.crearUsuario(usuario.toDto())
        usuarioDao.insertar(creado.toDomain().toEntity())
    }
}
```

**Offline-first:** prioriza una experiencia funcional sin conexión, usando la base local como **fuente observable** para la UI.

## 21. Repository y Compose

```kotlin
class UsuarioViewModel(private val repository: UsuarioRepository) : ViewModel() {

    val usuarios: StateFlow<List<Usuario>> =
        repository.observarUsuarios()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    fun agregarUsuario(nombre: String, email: String) {
        viewModelScope.launch {
            repository.agregarUsuario(Usuario(id = 0, nombre = nombre, email = email))
        }
    }
}

@Composable
fun PantallaUsuarios(viewModel: UsuarioViewModel) {
    val usuarios by viewModel.usuarios.collectAsState() // preferir collectAsStateWithLifecycle()
    Column {
        usuarios.forEach { usuario ->
            Text(text = "${usuario.nombre} - ${usuario.email}")
        }
        Button(onClick = { viewModel.agregarUsuario("Ana", "ana@example.com") }) {
            Text("Agregar")
        }
    }
}
```

La pantalla no sabe si los usuarios vienen de memoria, Room, archivo o backend.

## 22. Seguridad en persistencia

Preguntas: ¿el dato es sensible? ¿debe cifrarse? ¿puede quedar en backups? ¿puede exponerse por logs? ¿se guarda en almacenamiento externo? ¿se transmite al backend? ¿el backend valida autorización? ¿el usuario puede exportarlo? ¿otra app podría leerlo? ¿se borra al cerrar sesión?

- No guardar contraseñas en texto claro.
- No guardar tokens sensibles en archivos externos.
- No guardar PAN, CVV o datos regulados sin análisis normativo serio.
- “Está en el teléfono” no equivale a “está seguro”.
- No concatenar SQL.
- No guardar información sensible en logs.
- No usar almacenamiento externo para secretos.

Para datos sensibles: Android Keystore, cifrado local, expiración de sesión, invalidación de tokens, protección del backend, controles de acceso y *threat modeling*. **La forma de guardar un dato define parte de la superficie de ataque.**

## 23. Comparación general

| Mecanismo | Persistente | Estructurado | Compartible | Uso principal |
| --- | --- | --- | --- | --- |
| `remember` | No | No | No | Estado temporal de UI |
| `rememberSaveable` | Parcial | No | No | Estado recuperable de pantalla |
| SharedPreferences | Sí | Poco | No | Preferencias simples |
| DataStore | Sí | Medio | No | Preferencias modernas |
| Archivo interno | Sí | Depende | No | Documentos propios |
| Archivo externo app-specific | Sí | Depende | Parcial | Archivos propios grandes |
| MediaStore | Sí | No | Sí | Imágenes, audio, video |
| SAF | Sí | No | Sí | Documentos elegidos por el usuario |
| SQLite directo | Sí | Sí | No | Base relacional local |
| Room | Sí | Sí | No | Persistencia local moderna |
| Backend | Sí | Sí | Sí | Datos remotos y sincronizados |

## 24. Criterios de elección

- **¿Cuánto dato?** Pocos valores simples → DataStore/SharedPreferences; entidades con relaciones → Room; documentos → archivo; sincronización → backend.
- **¿Sobrevive al cierre?** No → memoria; sí → local o remoto.
- **¿Offline?** → Room o archivos locales.
- **¿Compartido entre dispositivos?** → backend.
- **¿Visible para el usuario?** → almacenamiento compartido, MediaStore o SAF.
- **¿Sensible?** → cifrado, Keystore, permisos, backups y backend.
- **¿Consultar, filtrar u ordenar?** → Room o SQLite.
- **¿Sincronización?** → Repository híbrido local-remoto.

## 25. Síntesis

Memoria/estado Compose para lo temporal; DataStore (o SharedPreferences) para preferencias; archivos para documentos; **Room** para datos estructurados, relaciones y consultas; backend para datos compartidos y lógica centralizada. El **patrón Repository** oculta el origen de los datos y ofrece una interfaz limpia.

> **La UI no debería saber dónde se guardan los datos. La UI debería pedir datos y enviar eventos. El Repository debería resolver de dónde vienen, dónde se guardan y cómo se sincronizan.**
