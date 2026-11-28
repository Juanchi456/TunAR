# Persistencia en Android: SQLite, Room y Kotlin

> Fuente: *persistencia_android_room.pdf* – Desarrollo de Aplicaciones I, FAIN, Depto. de Tecnología Informática. Caso transversal: **app de tareas**.

## Resultados de aprendizaje

Al finalizar la unidad, el estudiante podrá:

1. Distinguir persistencia local, estado transitorio y sincronización remota.
2. Explicar el papel de SQLite y la abstracción provista por Room.
3. Modelar entidades, relaciones, DAO y operaciones transaccionales con Kotlin.
4. Integrar consultas reactivas mediante Flow y corrutinas.
5. Diseñar migraciones, pruebas y una estrategia de almacenamiento segura.

> **Criterio:** elegir el mecanismo de persistencia según la estructura, la vida útil y los patrones de acceso de los datos.

## ¿Qué significa persistir datos?

Conservar información **más allá de la vida de una pantalla o del proceso**.

- **Estado efímero:** variables en memoria; desaparecen al terminar el proceso.
- **Estado de interfaz:** `rememberSaveable` o `SavedStateHandle` recuperan valores pequeños; **no sustituyen una base de datos**.
- **Persistencia local:** datos estructurados, preferencias o archivos en el dispositivo.
- **Backend remoto:** fuente compartida entre dispositivos, con red, autenticación y sincronización.

Caso: una app de tareas debe conservar título, estado de completitud y fecha incluso tras cerrarse o reiniciar el dispositivo.

## Mapa de mecanismos

| Mecanismo | Uso típico | Consideración |
| --- | --- | --- |
| DataStore | Preferencias y objetos pequeños tipados | No es una base relacional |
| Archivos internos | Documentos, imágenes y blobs | La app gestiona formato y lectura |
| SQLite | Datos relacionales con SQL | Requiere administrar acceso y esquemas |
| Room | Persistencia relacional sobre SQLite | Verificación de consultas y API de DAO |
| Servicio remoto | Datos compartidos y sincronización | Depende de conectividad y contrato |

> **Room es una capa de abstracción sobre SQLite: no reemplaza al motor ni sincroniza por sí misma con un servidor.**

## Arquitectura de referencia (app de tareas)

```
UI / ViewModel
   │  estado y acciones
Repositorio (API del dominio)
   │  consultas y comandos
DAO / RoomDatabase
   │
SQLite local
```

La UI no debería conocer SQL ni abrir conexiones. El repositorio coordina fuentes locales y, si corresponde, remotas.

## SQLite: modelo relacional embebido

Motor SQL **transaccional** que mantiene la base en un **archivo local**.

- Esquema con tablas, filas, columnas, índices y restricciones.
- Consultas declarativas: `SELECT`, `INSERT`, `UPDATE`, `DELETE`.
- Integridad mediante claves primarias, foráneas y restricciones.
- **Transacciones** para confirmar cambios atómicamente.

SQLite **no** es un servidor de red ni un almacén clave-valor sin esquema: el modelado afecta integridad y rendimiento.

### DDL

```sql
CREATE TABLE tarea (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    titulo TEXT NOT NULL,
    completada INTEGER NOT NULL DEFAULT 0,
    creada_en INTEGER NOT NULL
);
CREATE INDEX idx_tarea_completada ON tarea(completada);
```

- `INTEGER` puede representar un booleano como 0/1.
- `NOT NULL` evita ausencias no previstas.
- Un índice favorece ciertos filtros, pero **encarece escrituras y ocupa espacio**.

### Consultas

```sql
SELECT id, titulo, completada
FROM tarea
WHERE completada = 0
ORDER BY creada_en DESC;

UPDATE tarea SET completada = 1 WHERE id = 42;
```

- **Seguridad:** separar el texto SQL de los parámetros (argumentos enlazados); no concatenar entradas del usuario.
- Un `UPDATE` puede afectar **cero filas** si el id no existe: el llamador debe considerarlo.

### Transacciones y concurrencia

Una transacción delimita un conjunto de cambios: **todos se confirman o, si falla, se revierten**.

1. Iniciar la transacción.
2. Aplicar operaciones que mantienen una invariante conjunta.
3. Confirmar si todo terminó bien.
4. Revertir ante una excepción antes de confirmar.

Ejemplo: crear una lista y sus tareas iniciales en una sola operación; no dejar una lista parcialmente cargada.

> La atomicidad de una transacción local **no se extiende** a solicitudes HTTP ni a otra base de datos.

## ¿Qué agrega Room a SQLite?

Biblioteca Jetpack que abstrae el acceso a SQLite y **verifica las consultas en compilación**.

- **Entity:** mapeo de una clase a una tabla.
- **DAO:** declara operaciones de acceso y consultas SQL.
- **RoomDatabase:** punto de entrada al esquema y a los DAO.
- **TypeConverter:** adapta tipos que SQLite no almacena directamente.
- **Migraciones:** evolucionan el esquema conservando datos.

Flujo: `ViewModel → Repositorio → TareaDao (Flow de resultados) → AppDatabase → SQLite`. El procesador de anotaciones **genera el código** que implementa el acceso; el desarrollador define el contrato y el esquema.

Documentación: developer.android.com/training/data-storage/room

## Entity

```kotlin
@Entity(tableName = "tareas")
data class TareaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val titulo: String,
    val completada: Boolean = false,
    @ColumnInfo(name = "creada_en")
    val creadaEn: Long
)
```

- `tableName` desacopla el nombre físico del nombre de clase.
- El id autogenerado identifica inequívocamente cada fila.
- `creadaEn` guarda un instante como entero: **documentar la unidad**.

## DAO

### Consultas tipadas y Flow

```kotlin
@Dao
interface TareaDao {
    @Query("SELECT * FROM tareas ORDER BY creada_en DESC")
    fun observarTodas(): Flow<List<TareaEntity>>

    @Query("SELECT * FROM tareas WHERE id = :id LIMIT 1")
    suspend fun buscar(id: Long): TareaEntity?
}
```

Un **`Flow`** observa invalidaciones de las tablas relevantes y emite nuevos resultados; una consulta **`suspend`** es una operación puntual.

### Insertar, actualizar y borrar

```kotlin
@Dao
interface TareaDao {
    @Insert
    suspend fun insertar(tarea: TareaEntity): Long

    @Update
    suspend fun actualizar(tarea: TareaEntity): Int

    @Delete
    suspend fun eliminar(tarea: TareaEntity): Int
}
```

`@Insert` puede devolver el **id generado**; `@Update` y `@Delete` el **número de filas afectadas**. Definir deliberadamente la **estrategia de conflicto** (`onConflict`).

## RoomDatabase

```kotlin
@Database(entities = [TareaEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tareaDao(): TareaDao
}

val db = Room.databaseBuilder(
    applicationContext,
    AppDatabase::class.java,
    "tareas.db"
).build()
```

Crear una **instancia compartida** apropiada al ciclo de vida de la aplicación, habitualmente con inyección de dependencias (no una base por pantalla).

## Dependencias (orientativo)

```kotlin
plugins {
    id("com.google.devtools.ksp") version "<compatible>"
}

dependencies {
    val roomVersion = "<version-compatible>"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
}
```

Usar versiones **mutuamente compatibles** de Kotlin, KSP, Room y Android Gradle Plugin; verificar la documentación oficial vigente.

## Relaciones entre entidades

Uno a muchos: `Lista (id PK, nombre)` 1 ── N `Tarea (id PK, listaId FK)`.

- **Clave foránea:** `listaId` referencia la clave de la lista.
- **Borrado:** definir explícitamente `CASCADE`, `RESTRICT` u otro según la regla funcional.
- **Índice:** considerar uno sobre la FK.

```kotlin
@Entity(
    tableName = "tareas",
    foreignKeys = [ForeignKey(
        entity = ListaEntity::class,
        parentColumns = ["id"],
        childColumns = ["lista_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("lista_id")]
)
data class TareaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "lista_id") val listaId: Long,
    val titulo: String
)
```

`CASCADE` expresa una **decisión del dominio** (eliminar una lista elimina sus tareas); no siempre es apropiado.

### Lectura con `@Relation`

```kotlin
data class ListaConTareas(
    @Embedded val lista: ListaEntity,
    @Relation(parentColumn = "id", entityColumn = "lista_id")
    val tareas: List<TareaEntity>
)

@Dao
interface ListaDao {
    @Transaction
    @Query("SELECT * FROM listas WHERE id = :id")
    suspend fun obtenerConTareas(id: Long): ListaConTareas?
}
```

`@Relation` representa un resultado compuesto; `@Transaction` asegura una vista consistente de las lecturas relacionadas.

## TypeConverters

```kotlin
class FechaConverters {
    @TypeConverter
    fun desdeInstant(fecha: Instant?): Long? = fecha?.toEpochMilli()

    @TypeConverter
    fun haciaInstant(valor: Long?): Instant? = valor?.let(Instant::ofEpochMilli)
}

@TypeConverters(FechaConverters::class)
@Database(entities = [TareaEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase()
```

Mantener **simetría**, manejar nulos y documentar el significado. `Instant` requiere compatibilidad de API o *desugaring*.

## Corrutinas: trabajo fuera del hilo principal

- Declarar operaciones puntuales del DAO con `suspend`.
- Consumirlas desde corrutinas ligadas a un ciclo de vida (`viewModelScope`).
- Room administra la ejecución asíncrona; **no habilitar consultas bloqueantes en el hilo principal**.
- Manejar cancelación, errores y estados de carga en la capa de presentación.

> Una API `suspend` puede suspender sin bloquear, pero **no convierte operaciones remotas y locales en una transacción común**.

## Repositorio: frontera de datos

```kotlin
class TareaRepository(private val dao: TareaDao) {
    val tareas: Flow<List<TareaEntity>> = dao.observarTodas()

    suspend fun agregar(titulo: String) = dao.insertar(
        TareaEntity(titulo = titulo, creadaEn = System.currentTimeMillis())
    )
}
```

- Centraliza operaciones sin exponer SQL.
- Puede transformar entidades en modelos de dominio o UI.
- Es el punto natural para incorporar una fuente remota y políticas de sincronización.

## ViewModel: estado reactivo

```kotlin
class TareasViewModel(repo: TareaRepository) : ViewModel() {
    val tareas = repo.tareas.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
}
```

`SQLite → DAO / Flow → ViewModel → UI`: una modificación en una tabla observada provoca una nueva emisión y la UI representa el estado actualizado.

## Flow: semántica y precauciones

- Las consultas observables emiten ante la **invalidación de tablas**, no necesariamente solo cuando cambia el resultado lógico.
- Usar **`distinctUntilChanged()`** para evitar trabajo redundante.
- Evitar colecciones duplicadas y fugas: consumir con APIs conscientes del ciclo de vida.
- **Filtrar y paginar en la consulta**; no traer miles de filas para filtrar en la UI. Ej.: pendientes con `WHERE completada = 0`, no leer toda la tabla y ocultar filas.

## Operaciones compuestas con `@Transaction`

```kotlin
@Dao
abstract class ListaDao {
    @Insert abstract suspend fun insertarLista(l: ListaEntity): Long
    @Insert abstract suspend fun insertarTareas(t: List<TareaEntity>)

    @Transaction
    open suspend fun crearConTareas(lista: ListaEntity, titulos: List<String>) {
        val id = insertarLista(lista)
        insertarTareas(titulos.map { TareaEntity(listaId = id, titulo = it) })
    }
}
```

Las dos inserciones forman una única transacción local: una excepción evita confirmar una carga parcial.

## Migraciones

### Por qué migrar

La app instalada **conserva los datos del usuario** mientras el código evoluciona.

- Cambios: nueva columna, tabla, índice o transformación de datos.
- **Aumentar `version`** en `@Database` cuando cambia el esquema.
- Definir una ruta de migración entre todas las versiones que puedan tener los usuarios.
- **Exportar los esquemas** (`exportSchema = true`) para auditar y probar.

> Una migración correcta conserva datos e invariantes; **recrear destructivamente la base no es una estrategia general**.

### Migración manual 1 → 2

```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE tareas " +
            "ADD COLUMN prioridad INTEGER NOT NULL DEFAULT 0"
        )
    }
}

Room.databaseBuilder(context, AppDatabase::class.java, "tareas.db")
    .addMigrations(MIGRATION_1_2)
    .build()
```

Actualizar también la entidad y `version = 2`. El `DEFAULT` permite poblar las filas existentes.

### Auto-migrations y límites

- Room infiere cambios a partir de esquemas exportados (origen y destino disponibles).
- Renombrar o eliminar elementos puede requerir especificaciones explícitas.
- Transformaciones de negocio pueden requerir migración manual.
- Probar siempre el recorrido real desde versiones antiguas.

> Pregunta de revisión: ¿qué ocurre con una instalación que actualiza de la versión 1 directamente a la 4, sin pasar por 2 ni 3? (Room debe encontrar una ruta 1→2→3→4 o una migración directa 1→4.)

## Pruebas

1. **DAO:** insertar datos conocidos y verificar lectura, filtros, actualizaciones y eliminaciones.
2. **Restricciones:** conflictos, relaciones y comportamiento de FK.
3. **Migración:** crear una base antigua, poblarla, migrarla y verificar esquema y datos (`MigrationTestHelper`, AndroidX Room Testing).
4. **Concurrencia:** operaciones compuestas y reintentos.

> Una prueba que solo comprueba que Room compila **no demuestra** que preserve información al actualizar una app instalada.

## Rendimiento

| Problema | Decisión técnica |
| --- | --- |
| Consultas lentas | Revisar filtros, proyecciones y `EXPLAIN QUERY PLAN` |
| Búsquedas frecuentes | Índices alineados con `WHERE` / `ORDER BY` |
| Listas voluminosas | Paginación y consultas limitadas (Paging) |
| Lectura excesiva | Seleccionar solo columnas necesarias o DTO de proyección |
| Escrituras masivas | Agruparlas dentro de transacciones |

Medir con datos representativos: un índice innecesario aumenta tamaño y costo de escritura.

## Privacidad y resguardo

- La base reside en almacenamiento privado, pero **eso no equivale a cifrado**.
- Guardar solo lo necesario; reglas de eliminación y retención.
- Evaluar backup y restauración; no incluir datos sensibles sin analizar el riesgo.
- No registrar credenciales ni contenido privado en logs o mensajes de error.
- Secretos y claves: mecanismos de seguridad apropiados, **no una tabla Room sin protección**.

> Persistencia, backup, cifrado y sincronización son preocupaciones relacionadas pero distintas.

## Caso integrador: gestor de tareas offline

```
Pantalla de tareas
      ↓
ViewModel / estado
      ↓
  Repositorio
   ↙      ↘
ListaDao  TareaDao
      ↓
 Room / SQLite
```

**Requisitos:** crear listas, añadir tareas, marcar completadas, filtrar pendientes y conservar datos al reiniciar el proceso.

**Decisiones de diseño:**

1. **Modelo:** `ListaEntity` y `TareaEntity`, uno a muchos con FK e índice.
2. **Lectura:** Flow para tareas visibles; consultas puntuales para detalle.
3. **Escritura:** comandos `suspend`, validación de título y resultados explícitos.
4. **Atomicidad:** crear lista con tareas iniciales en una transacción.
5. **Evolución:** versión de esquema y pruebas de migración al añadir prioridad.
6. **Offline:** Room como fuente local; sincronización remota solo si el requerimiento la justifica.

## Errores habituales

| Error | Enfoque preferible |
| --- | --- |
| Consultas bloqueantes en el hilo principal | DAO asíncrono con Flow / `suspend` |
| Concatenar texto del usuario en SQL | Parámetros enlazados en `@Query` |
| Modificar entidades sin aumentar la versión | Planificar y probar migraciones |
| Consultar toda la tabla para una pantalla | Filtrar, proyectar y paginar en SQL |
| Crear una base por pantalla | Compartir una instancia según ciclo de vida |
| Usar `fallbackToDestructiveMigration` indiscriminadamente | Preservar datos con rutas verificadas |
| Confundir Room con sincronización en la nube | Diseñar explícitamente fuente remota y conflictos |

## Actividad de aplicación

**Consigna:** diseñar la persistencia de una **biblioteca personal** (libros, estanterías y estado de lectura) que funcione sin conexión.

1. Proponer entidades, claves y relaciones con política de eliminación.
2. Escribir una consulta de libros no terminados ordenados por actualización.
3. Definir firmas de DAO para alta, cambio de estado y observación.
4. Incorporar una nueva columna obligatoria en una versión posterior sin perder datos.
5. Indicar dos pruebas críticas y justificar una decisión de índice.

Se evalúa: modelo de datos, semántica de consultas, atomicidad y evolución de una instalación real.

## Síntesis

- SQLite resuelve almacenamiento relacional y transacciones locales.
- Room aporta mapeo, validación de consultas, DAO y gestión explícita del esquema.
- Kotlin con corrutinas y Flow integra el acceso a datos sin bloquear la UI.
- Relaciones y transacciones se deciden a partir de **invariantes del dominio**.
- Migraciones, pruebas, medición y privacidad son parte del diseño, no tareas posteriores.

> Una persistencia bien diseñada sigue siendo correcta después de cerrar la app, cambiar el esquema, crecer en datos y enfrentar errores.

## Referencias

- https://developer.android.com/training/data-storage/room (entities, DAOs, migraciones, testing)
- https://developer.android.com/kotlin/flow
- https://www.sqlite.org/docs.html (datatypes, transactions, foreign keys)
- Android Developers: DataStore; Room testing and migrations.
