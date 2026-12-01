# TunAR – Decisiones, criterios de calidad y plan de la Fase 1

Última actualización: 2026-12-01

## 1. Resumen de la devolución del docente y su estado

| Observación | Estado / respuesta |
|---|---|
| Validar la detección de frecuencias en dispositivos reales, con distintas notas y ruido | Hecho: banco sintético, generador y guitarra y bajo reales en un teléfono físico, en silencio y con ruido moderado. Resultados en `Pruebas/Informe de pruebas.md` |
| Precisar temperamentos alternativos y ajustes finos | Implementados el 28/11 antes de la persistencia: entonación justa y pitagórica con tónica, y ajuste fino por cuerda (sección 2) |
| Completar el diseño: flujo principal de afinación y estados de error | Se rediseña en la Fase 1, paso 4 (sección 5) |
| Definir pruebas medibles (precisión, tiempo de respuesta, persistencia) | Criterios definidos en la sección 3 y evaluados en el informe de pruebas (sección 5 del informe) |
| Prioridad: afinador básico y calibración | Es el eje de la Fase 1 (sección 5) |

Nota: la última observación de la devolución parece quedar cortada («Sin una detección de frecuencias confiable. El tema es la calibración.»). Se interpreta como que la calibración es el eje de la próxima etapa.

## 2. Decisiones de alcance

**Fase 1 (esta entrega):** afinador funcional y calibrado, interfaz completa (Modo Básico, reemplazado el 30/11 por el cromático, y Modo Pro) y presets fijos o en memoria (Standard, Drop D, Open D). Se prueba la UI en el emulador y el afinador en un teléfono físico.

**Fase 1b:** persistencia local con Room (RF04) y código de perfil para compartir (exportar un perfil a un código y crear uno nuevo desde él). Implementado el 28/11:
- El código para compartir es un requisito propio, **RF05 — Compartir e importar perfiles**: el usuario genera un código de texto de un perfil guardado y lo envía por cualquier app; quien lo recibe lo pega en TunAR y obtiene un perfil nuevo. Criterio de aceptación: importar el código devuelve un perfil idéntico al exportado (nombre, cuerdas, ajustes, referencia, sistema y tónica), sin conexión; un código incompleto o mal copiado se rechaza con un mensaje y no crea nada. La consigna pide entre 3 y 4 requisitos; se decidió igual tener cinco porque el RF05 completa el valor comunitario de la propuesta.
- Room guarda los perfiles del usuario y el perfil de trabajo del Modo Pro (se guarda en cada edición, así RF03 se cumple también al reabrir la app). Los presets incluidos quedan en el código, de solo lectura.
- Modelo: `profiles` 1–N `profile_strings` con clave foránea y borrado en cascada; guardado en una transacción; esquema versión 1 exportado para probar migraciones futuras.
- Los nombres de los perfiles guardados son únicos (sin distinguir mayúsculas) y no pueden repetir el de un preset incluido; guardar con un nombre existente pide confirmar el reemplazo.
- Código para compartir: texto `TUNAR1-…` (versión en el prefijo) con control de errores; se comparte con el menú de Android y se importa pegándolo. No usa la red: es coherente con Offline First. Importar crea siempre un perfil nuevo.
- Inyección de dependencias con Hilt (stack de la cátedra); los casos de uso se proveen desde el módulo para que el dominio siga siendo Kotlin puro.

**Sistemas de afinación y ajuste fino (adelantado de la Fase 2, implementado el 28/11):** se hizo antes de Room para que el esquema y el código de perfil nazcan con los campos definitivos. Forma parte de RF02, sin requisito nuevo.
- Sistemas: temperamento igual, entonación justa de 5 límite y afinación pitagórica. En rigor, la justa y la pitagórica no son temperamentos; el documento de la preentrega debe corregir ese término.
- Cada sistema es una tabla de 12 razones medidas desde una **tónica**, que es un dato del perfil (por defecto, la nota de la cuerda más grave). La tónica se afina igual que en temperamento igual a partir de la referencia del La4; cada cuerda se corre los céntimos que separan su razón del semitono temperado.
- Razones donde hay más de una opción: en la justa, séptima menor 16/9 (dos cuartas superpuestas, como E→A→D en la guitarra; la alternativa es 9/5) y tritono 45/32. La pitagórica es una cadena de quintas de −5 a +6 desde la tónica (tritono 729/512, segunda menor 256/243).
- Ajuste manual por cuerda de −50 a +50 ¢ con resolución de 0,1 ¢, que se suma al desvío del sistema.
- Ejemplo para la demo: Open D en entonación justa deja el F#3 13,7 ¢ más grave y las A 2 ¢ más agudas.
- Limitación: con la tolerancia de afinado de ±5 ¢, los desvíos de ±2 ¢ (quintas y cuartas) no cambian el estado «afinado». Se revisa con las mediciones con instrumento real.

**Afinador cromático en lugar del Modo Básico (30/11):**
- El Modo Básico ya no usa la afinación estándar de guitarra: es un afinador cromático. Muestra la nota temperada más cercana a lo que suena y su desvío en céntimos, sin cuerdas ni perfiles. Rango B0–E5 y tolerancia de ±5 ¢, como el Modo Pro.
- La referencia del La4 se ajusta en la misma pantalla, de 400 a 480 Hz de a 1 Hz, y es independiente de la del perfil del Modo Pro. Se guarda con DataStore (ver sección 4).
- La barra inferior pasa a ser Cromático / Pro y la app arranca en el cromático.
- Cambia RF03. Texto propuesto para el documento de la preentrega:

  > **RF03 - Alternar entre modos (Cromático / Pro)**
  > - **Descripción:** El usuario podrá cambiar entre un "Modo Cromático" y un "Modo Pro". El Modo Cromático muestra la nota más cercana a la que suena, con una frecuencia de referencia ajustable, sin cuerdas ni perfiles. El Modo Pro afina contra las cuerdas de un esquema personalizado.
  > - **Usuario involucrado:** Músico / Luthier.
  > - **Criterio de aceptación:** Al seleccionar el Modo Cromático, la aplicación debe mostrar la nota temperada más cercana al sonido y su desvío en céntimos, sin botones de edición de cuerdas, y conservar la referencia elegida al cerrarse. Al volver al Modo Pro, debe restaurar el último esquema personalizado utilizado.

  También cambian, en el mismo documento, «modo de afinación estándar» en el alcance (sección 8), los «modos escalables (básico y pro)» de la sección 7 y la barra «Basic / Pro» del flujo de pantallas (sección 12).

**Fijar una cuerda en el Modo Pro (30/11):** tocar una cuerda la fija y hace sonar su nota de referencia; tocarla otra vez repite el tono en lugar de liberarla. Para volver a la detección automática hay un botón siempre visible en la barra superior, marcado mientras la cuerda se detecta sola.

**Fase 2 (planificada):** otros temperamentos de 12 notas (por ejemplo mesotónico o Werckmeister), que serían tablas nuevas.

**Fuera de alcance:** nube, registro o login, audio polifónico, metrónomo, diapasón y diccionario de acordes.

Otras decisiones:
- Arquitectura: Clean Architecture + MVVM. Interfaz: Material Design 3 (Compose Material3).
- Proyecto individual: la sección 17 se reemplaza por una nota que lo indique.
- La frecuencia de referencia (440, 432 u otra) es un parámetro del dominio, independiente del algoritmo de detección.

### Previsiones para la Fase 2 sin implementarla
- (Cumplido el 28/11: el perfil ya tiene sistema, tónica y ajuste por cuerda.)
- Room con versión de esquema desde el inicio. El código de perfil lleva número de versión.

## 3. Criterios de calidad medibles
Los umbrales se ratificaron con las mediciones (2026-12-01). El cumplimiento de cada uno está en `Pruebas/Informe de pruebas.md` (sección 5): se cumplen todos los medidos salvo los errores de octava, que superan el 2 % en A1, E4, G2 y E2.

| Aspecto | Definición |
|---|---|
| Precisión | Tono puro generado: error ≤ ±2 céntimos en el 95 % de las lecturas estables. Instrumento real en silencio: ≤ ±5. Ruido moderado: ≤ ±8. Desviación estándar de un tono sostenido (1 s) ≤ 1,5 céntimos. Errores de octava ≤ 2 % |
| Rango | Obligatorio B0 (30,87 Hz) a E4 (329,63 Hz); deseable hasta E5. Se verifica con cuerdas al aire de guitarra estándar, bajo de 5 cuerdas y guitarra de 8 cuerdas (F#1) |
| Condiciones | Silencio (< 35 dB), ruido moderado (~55 dB) y ruido alto (~70 dB, informativo: la app debe mostrar «señal débil» y no un valor erróneo). Mínimo 1 teléfono físico, idealmente 2 de gamas distintas. El emulador no se usa para medir audio |
| Latencia | ≤ 300 ms extremo a extremo en el percentil 95, con al menos 30 mediciones por dispositivo. Registro de tiempos en la app, verificado con grabación de pantalla de un tono corto |
| Persistencia (Fase 1b) | Perfiles idénticos tras cierre forzado, reinicio y modo avión. Prueba con 20 perfiles. Guardado o lectura en menos de 100 ms. Emulador (28/11): 20 perfiles idénticos al reabrir la base, guardado máx. 43,6 ms, lectura 19,5 ms |
| Código de perfil (Fase 1b) | Exportar e importar devuelve un perfil idéntico. Cubierto por `ProfileShareCodeTest` (presets, 4 a 8 cuerdas, los tres sistemas, ajustes extremos, referencia 400–480 Hz) |

## 4. Consideraciones técnicas de la detección
- TarsosDSP ofrece YIN, FastYin y MPM. Se comparan los tres en el banco de calibración antes de elegir. **Elegido (28/11): FastYin**, con la misma precisión que YIN en el teléfono y la mitad del tiempo de proceso; MPM se descarta porque no detecta las notas graves.
- La configuración de detección (resultado de la calibración) se guarda con Preferences DataStore: son pocos valores de configuración del dispositivo, no datos estructurados, y no viajan con los perfiles. Por la misma razón quedan fuera del respaldo de Android y de la transferencia a un teléfono nuevo; los perfiles sí se respaldan.
- La referencia del afinador cromático también se guarda con DataStore, pero en otro archivo (`user_preferences`): es una preferencia del usuario y no depende del teléfono, así que sí entra en el respaldo.
- YIN mide períodos hasta la mitad del buffer: para B0 a 44,1 kHz hace falta un buffer de al menos 4096 muestras (~93 ms). Confirmado con el barrido de buffer del banco sintético: con 2048 no se miden las notas más graves.
- Umbral de silencio (01/12): −42 dBFS en lugar de −50. Con −50, el B0 con tono puro (−48,5 dBFS) pasó como señal y la app mostró valores erróneos en lugar de «señal débil»; el F#1 a −31,6 dBFS se leyó bien. Confirmado con instrumento real (2026-12-01): las cuerdas llegaron entre −16 y −30 dBFS y el fondo en silencio entre −48 y −61 dBFS. Las configuraciones ya guardadas con el −50 anterior pasan a −42.
- Tolerancia de afinado de ±5 ¢: se mantiene. Con desvíos de 1,5 a 2,4 ¢ en las cuerdas reales, una tolerancia menor haría parpadear el estado «afinado».
- La fuente de audio no se elige en la calibración: es UNPROCESSED si el equipo la declara y si no VOICE_RECOGNITION.
- La tasa de muestreo real puede diferir de la nominal, lo que genera un error constante en céntimos. La calibración mide y corrige ese factor.
- TarsosDSP 2.5 se incorpora desde su repositorio Maven oficial (no como JAR).

## 5. Plan de la Fase 1
1. **Base del proyecto:** Android Studio, Compose con Material 3, Navigation, capas `presentation / domain / data` e integración de TarsosDSP.
2. **Dominio con tests unitarios:** nota, octava y céntimos con referencia configurable; modelos `TuningProfile`, `StringConfig` y `PitchResult`.
3. **Afinador y calibración:** permiso de micrófono, `AudioRecord` y detección en memoria sin guardar audio. Medir la tasa de muestreo real, barrer buffer, umbral y algoritmo, y elegir la configuración que cumpla los criterios.
4. **Interfaz en el emulador:** pantalla de afinación con estados (sin permiso, sin señal, afinado, desafinado, fuera de rango), selector de presets fijos, barra inferior Básico/Pro y edición de cuerdas en el Modo Pro (cambio de nota y octava, agregar o quitar cuerdas de 4 a 8).
5. **Cierre:** informe de pruebas con las mediciones (hecho el 2026-12-01); actualizar el documento (alcance por fases, RF03 por el cromático, RF05, nota de proyecto individual, diagrama de arquitectura visual, título de sección 15 duplicado) y el README (pendientes).

## 6. Pendiente
- README y documento de la preentrega (ver sección 6 de `Contexto para Claude.md`).
- Rediseñar en Figma el flujo principal de afinación y sus estados de error (el diseño actual no es definitivo).
- Sin decidir: corregir los errores de octava en el Modo Pro.
