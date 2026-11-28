La base de la consigna está dada por el archivo TPOA_2026.
Tener en cuenta los principios establecidos en él a la hora de desarrollar.
SI ves que algo entra en conflicto con la consigna, mencionarlo.

Al empezar una conversación nueva, leer `Documentación/Contexto para Claude.md`: estado del proyecto, decisiones tomadas, resultados de las mediciones, pendientes y preferencias de trabajo. Mantenerlo actualizado al cerrar cada sesión de trabajo.

## Stack de desarrollo (fijado según la cátedra)

Fuente: `Documentación/Clases y Definiciones de la catedra/00_INDICE_Y_CONTEXTO.md` (stack y principios) y los apuntes 05 a 10. Los archivos 14 a 16 corresponden a otro TP (robots) y no aplican a TunAR. Si una tecnología no está en esta lista, justificarla antes de agregarla (consigna, punto 3).

| Área | Tecnología |
|---|---|
| Lenguaje | Kotlin (sin Java) |
| UI | Jetpack Compose + Material 3, sin XML |
| Arquitectura | MVVM + UDF con capas Presentación / Dominio / Datos |
| Estado | `StateFlow` para el estado de pantalla, `Flow` desde los repositorios, `SharedFlow` o estado recuperable para eventos efímeros. Sin LiveData |
| Concurrencia | Corrutinas (`viewModelScope`, `suspend`) |
| Persistencia | Room (con KSP) para los perfiles; DataStore para preferencias y configuración chica |
| Inyección de dependencias | Hilt (`@HiltViewModel`, `hiltViewModel()`) |
| Navegación | Single Activity + Navigation Compose (`NavHost`) |
| Audio | AudioRecord + TarsosDSP (decisión propia del proyecto, preentrega sección 15) |

Convenciones que la cátedra evalúa:
- `UI = f(estado)`. `Composable → ViewModel → (UseCase) → Repository → DataSource`; la UI nunca habla con Room, DataStore ni el micrófono.
- `MutableStateFlow` privado (`_uiState`) y exposición con `asStateFlow()`.
- Alternativas excluyentes con `sealed interface`, no con varios booleanos.
- En Compose, `collectAsStateWithLifecycle()`, nunca `collectAsState()`.
- El dominio no importa paquetes de Android.
- Room: `exportSchema = true`, versión de esquema y migraciones probadas (sin `fallbackToDestructiveMigration`), entidades que no salen de la capa de datos (mappers a dominio), consultas parametrizadas, `@Transaction` en operaciones compuestas, una sola instancia de la base.
- Estado crítico ante la muerte del proceso: `SavedStateHandle` para claves chicas; los datos, desde el repositorio.
- Pruebas: ViewModel con repositorios *fake*; DAO y migraciones con pruebas de Room.