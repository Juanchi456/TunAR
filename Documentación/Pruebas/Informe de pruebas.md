# TunAR – Informe de pruebas

Fecha: 2026-12-01
Datos completos: `Mediciones en dispositivo.md` (lecturas 1 a 34) y `Banco sintético.md`.

## 1. Objetivo

La devolución de la preentrega pidió validar la detección de frecuencias en un dispositivo real, con distintas notas y condiciones de ruido, y definir criterios medibles de precisión, tiempo de respuesta y persistencia. Este informe reúne esas pruebas, las compara con los criterios de calidad (sección 3 de `TunAR - Decisiones, criterios y plan Fase 1.md`) y explica qué se decidió a partir de ellas.

## 2. Equipamiento y método

### 2.1. Equipamiento disponible

| Elemento | Uso |
|---|---|
| Teléfono Samsung SM-S731B (Android 17) | Único dispositivo de medición. Fuente de audio de Android: VOICE_RECOGNITION (el equipo no declara UNPROCESSED) |
| Generador de ondas web en una notebook | Tonos de frecuencia conocida, con onda sierra y sinusoidal |
| Parlantes de la notebook y parlante bluetooth | Reproducción del generador (lecturas 1 a 8 y 9 a 20) |
| Auriculares de estudio | Intento de reproducir B0 |
| Guitarra de 6 cuerdas y bajo de 4 cuerdas | Instrumento real (lecturas 21 a 34) |
| Emulador de Android Studio (Pixel 7) | Pruebas de persistencia con Room |

### 2.2. Método

Las mediciones de audio se tomaron con la pantalla de calibración de la app (ícono de matraz del Modo Pro). Con la nota esperada elegida, la app registra cada lectura que llegaría a la pantalla del afinador y calcula:

- **Error medio** respecto de la nota esperada, en céntimos (¢), sobre las lecturas de la nota correcta.
- **Desvío**: dispersión de las lecturas alrededor del promedio, total y del último segundo (estabilidad de un tono sostenido).
- **Porcentaje de lecturas dentro de ±2, ±5 y ±8 ¢**.
- **Errores de octava** y lecturas de **otra nota**, sobre todas las lecturas.
- **Ventanas analizadas**: con altura, sin altura y en silencio, y el nivel de la señal y del fondo en dBFS.
- **Tiempos**: proceso y pipeline (p95) y latencia estimada (media ventana + 2 hops + proceso).

Configuración común: 44 100 Hz, buffer de 4096 muestras (93 ms), hop de 1024 (23,2 ms), umbral del algoritmo 0,15 y probabilidad mínima 0,80. Umbral de silencio: −50 dBFS en las lecturas 1 a 20 y −42 dBFS en las 21 a 34.

**Cómo se interpreta el error con instrumento real.** Con el generador, el tono es exacto y el error medio mide al algoritmo. Con un instrumento, el error medio incluye además cuánto está desafinada la cuerda, y una cuerda puede no mantener la afinación durante la prueba. Por eso, con instrumento real la precisión del algoritmo se evalúa por el **desvío**: un error medio que va siempre hacia el mismo lado con desvío bajo indica una cuerda desafinada, no una falla de la detección.

## 3. Criterios de calidad

| Aspecto | Criterio |
|---|---|
| Precisión con tono puro | Error ≤ ±2 ¢ en el 95 % de las lecturas estables |
| Precisión con instrumento real en silencio | ≤ ±5 ¢ |
| Precisión con ruido moderado (~55 dB) | ≤ ±8 ¢ |
| Estabilidad | Desvío de un tono sostenido (1 s) ≤ 1,5 ¢ |
| Errores de octava | ≤ 2 % |
| Ruido alto (~70 dB) | Mostrar «señal débil» y no un valor erróneo |
| Rango | Obligatorio B0 (30,87 Hz) a E4 (329,63 Hz); deseable hasta E5 |
| Latencia | ≤ 300 ms de punta a punta (p95) |
| Persistencia | Perfiles idénticos al reabrir; guardado o lectura en menos de 100 ms con 20 perfiles |
| Código para compartir | Exportar e importar devuelve un perfil idéntico |

## 4. Resultados

### 4.1. Banco sintético (señales generadas en la computadora)

Antes de medir en el teléfono, `PitchDetectionBenchTest` comparó YIN, FastYin y MPM con tonos puros, una cuerda sintética de fundamental débil y la misma cuerda con ruido (SNR 10 dB), de B0 a E5:

- **Tono puro y cuerda sin ruido:** YIN y FastYin, error máximo de 0,31 ¢ en todas las notas.
- **MPM:** no detecta las notas de B0 a B1, ni con tono puro ni con la cuerda sintética (ninguna lectura con altura).
- **Con ruido (SNR 10 dB):** YIN y FastYin degradan en los graves (desvío de 8 a 10 ¢ en B0–F#1) y mejoran hacia los agudos.
- **Buffer:** con 2048 muestras no se miden las notas más graves; con 4096 se miden las 13 notas. Se eligió 4096.

### 4.2. Tasa de muestreo

Medida con AudioTimestamp durante 10 s: 44 100,2 Hz contra 44 100 Hz nominales, un error de 0,01 ¢. No hace falta corregirla en este teléfono.

### 4.3. Generador de tonos (lecturas 1 a 20)

| Fuente | Notas | Resultado |
|---|---|---|
| Onda sierra, parlantes de la notebook (lecturas 1–4, 7, 8) | A2, B0, G3 | YIN y FastYin: error medio ≤ 0,12 ¢, 100 % de las lecturas dentro de ±2 ¢. B0 incluido |
| Onda sinusoidal, parlantes de la notebook (5, 6) | G3 | FastYin: 99,7 % dentro de ±5 ¢; YIN: 81 %. Desde la lectura 9 se pasó al parlante bluetooth |
| Onda sinusoidal, parlante bluetooth (12–20) | F#1, E2, G3, E4, E5 (y A2 con MPM) | Error medio ≤ 0,97 ¢; ≥ 99,4 % dentro de ±2 ¢ (MPM: 98,7 %) |
| Onda sinusoidal, parlante bluetooth (9–11) | B0 | No medible: el parlante no reproduce 31 Hz con nivel suficiente (−48,5 dBFS). Las lecturas se desvían unos 40 ¢; MPM no da lecturas |

**Tiempo de proceso (p95):** FastYin 8–10 ms, YIN 16–18 ms, MPM 17,7 ms, sobre un hop de 23,2 ms.

### 4.4. Instrumento real en silencio o con ruido bajo (lecturas 21 a 26 y 29 a 34, FastYin)

| Instrumento | Nota | Error medio ¢ | Desvío ¢ (total / último s) | ±5 ¢ | Octava / otra nota |
|---|---|---|---|---|---|
| Guitarra | E2 | +0,57 | 1,61 / 0,39 | 97,8 % | 4,6 / 0 % |
| Guitarra | A2 | −0,01 | 0,72 / 0,16 | 100 % | 0 / 0,8 % |
| Guitarra | D3 | +1,44 | 2,43 / 0,54 | 89,4 % | 0 / 0,6 % |
| Guitarra | G3 | +4,85 | 1,56 / 0,76 | 73,4 % | 0 / 2,7 % |
| Guitarra | B3 | +5,61 | 1,84 / 2,00 | 43,6 % | 0,5 / 0,5 % |
| Guitarra | E4 | +1,48 | 1,36 / 1,21 | 97,0 % | 9,0 / 7,0 % |
| Bajo | D1 (4.ª cuerda aflojada) | +5,50 | 8,57 / 9,72 | 61,9 % | 0 / 14,2 % |
| Bajo | E1 | −1,11 | 1,96 / 0,76 | 97,8 % | 0,2 / 6,0 % |
| Bajo | A1 | −3,40 | 1,97 / 0,21 | 73,7 % | 18,1 / 0 % |
| Bajo | D2 | −1,13 | 1,96 / 0,19 | 97,7 % | 0 / 1,8 % |
| Bajo | G2 | −2,13 | 1,46 / 0,28 | 98,9 % | 7,7 / 0 % |

Control con YIN (bajo, E1, lectura 23): 42,8 % de lecturas en otra nota (FastYin: 6,0 %) y proceso p95 de 18,4 ms (FastYin: 8,6 ms).

**Niveles:** las cuerdas llegaron entre −16 y −30 dBFS (la más débil, el D1) y el fondo de la habitación entre −48 y −61 dBFS.

### 4.5. Instrumento real con ruido moderado (lecturas 27 y 28, 60 dB)

| Instrumento | Nota | Error medio ¢ | Desvío ¢ (total / último s) | ±8 ¢ | Octava / otra nota | Ventanas sin altura |
|---|---|---|---|---|---|---|
| Guitarra | E2 | +1,01 | 0,91 / 1,12 | 100 % | 3,4 / 0,6 % | 14,6 % |
| Bajo | E1 | +4,79 | 2,08 / 0,58 | 97,1 % | 0 / 11,8 % | 15,1 % |

El fondo quedó en −44 y −47 dBFS, cerca del umbral de silencio de −42. El usuario observó que, sin tocar, la app mostraba «señal débil» y no valores.

### 4.6. Rendimiento y latencia

- Proceso p95 con FastYin: 7,8 a 8,6 ms. Pipeline p95: hasta 10,2 ms. Ambos muy por debajo del hop de 23,2 ms, así que el audio no se acumula.
- Latencia estimada p95: 102–103 ms con FastYin y 112 ms con YIN, contra un objetivo de ≤ 300 ms. Es una estimación de la app, no una medición de punta a punta (ver sección 7).

### 4.7. Persistencia y código para compartir

- **Room, pruebas instrumentadas en el emulador** (`ProfilePersistenceTest`):
  - 20 perfiles idénticos al reabrir la base;
  - guardado máximo de 43,6 ms y lectura de los 20 perfiles en 19,5 ms (objetivo < 100 ms);
  - borrado en cascada de las cuerdas;
  - validación del esquema exportado.
- **En el teléfono:** el usuario verificó que los perfiles se conservan.
- **Código para compartir:**
  - `ProfileShareCodeTest` cubre exportar e importar con presets, de 4 a 8 cuerdas, los tres sistemas de afinación, ajustes extremos y referencias de 400 a 480 Hz;
  - el usuario lo probó entre dos dispositivos reales con éxito.

### 4.8. Pruebas automatizadas

- **115 tests unitarios:**
  - dominio y lógica musical;
  - código para compartir y biblioteca de perfiles;
  - DataStore sobre archivos reales y mappers de Room;
  - ViewModels con repositorios falsos, incluidos los errores del almacenamiento y la recuperación ante la muerte del proceso;
  - banco sintético.
- **4 tests instrumentados de Room.** Todos pasan.

## 5. Cumplimiento de los criterios

| Criterio | Resultado |
|---|---|
| Precisión con tono puro ≤ ±2 ¢ (95 %) | **Cumple** de F#1 a E5 (≥ 99,4 %) y en B0 con onda sierra (100 %) |
| Instrumento real en silencio ≤ ±5 ¢ | **Cumple como dispersión**: desvío de 0,7 a 2,4 ¢ de E1 hacia arriba. El error absoluto no se pudo verificar (ver sección 7); los errores medios mayores van siempre hacia el mismo lado, como corresponde a una cuerda desafinada |
| Ruido moderado ≤ ±8 ¢ | **Cumple** a 60 dB: 100 % (guitarra) y 97,1 % (bajo) dentro de ±8 ¢ |
| Estabilidad ≤ 1,5 ¢ en 1 s | **Cumple** en 9 de 11 sesiones sin ruido (0,16 a 1,21 ¢). No cumple en B3 (2,0 ¢) ni en D1 (9,7 ¢) |
| Errores de octava ≤ 2 % | **No cumple** en cuatro cuerdas: A1 del bajo (18,1 %), E4 de la guitarra (9,0 %), G2 del bajo (7,7 %) y E2 de la guitarra (4,6 %) |
| Ruido alto: «señal débil» | **No medido** (sección 7). Con ruido moderado ya se comporta así |
| Rango B0–E4 (deseable E5) | **Cumple con generador** (B0 con onda sierra, E4 y E5 con tono puro). Con instrumento real se verificó de E1 a E4; D1 funciona pero es inestable |
| Latencia ≤ 300 ms (p95) | **Cumple según la estimación** (102 ms); sin medición de punta a punta |
| Persistencia | **Cumple** |
| Código para compartir | **Cumple** |

## 6. Decisiones tomadas a partir de las pruebas

- **Algoritmo: FastYin.** Tiene la misma precisión que YIN con generador, la mitad del tiempo de proceso y, con instrumento, muchas menos lecturas de otra nota en el E1 (6 % contra 43 %). MPM se descartó porque no detecta las notas graves.
- **Buffer de 4096 muestras.** Es el mínimo que mide todo el rango hasta B0.
- **Umbral de silencio de −42 dBFS** (antes −50).
  - Con −50, el B0 del generador (−48,5 dBFS) pasaba como señal y la app mostraba valores erróneos.
  - Con −42, las cuerdas reales quedan al menos 12 dB por encima (la más débil, el D1, a −30 dBFS) y el fondo de una habitación en silencio queda por debajo.
  - Con ruido moderado, el fondo queda cerca del umbral y la app muestra «señal débil» sin tocar: es el comportamiento buscado.
- **Tolerancia de afinado de ±5 ¢, sin cambios.** Con desvíos de 1,5 a 2,4 ¢ en las cuerdas reales, una tolerancia más chica haría que el estado «afinado» parpadee aunque la cuerda esté bien.
- **Sin corrección de tasa de muestreo** en este teléfono (error de 0,01 ¢).

## 7. Limitaciones

Varias pruebas no se pudieron hacer, o no con la precisión buscada, porque **no se contó con el equipamiento necesario para medir con alta precisión**. Cada caso:

| Prueba | Equipamiento que faltó | Qué se hizo en su lugar |
|---|---|---|
| Error absoluto con instrumento real | Un afinador de referencia de precisión (por ejemplo, estroboscópico) para afinar la cuerda antes y comparar al mismo tiempo | Se evaluó la dispersión; la precisión absoluta se verificó con el generador |
| B0 con tono puro | Un parlante o monitor que reproduzca 31 Hz con nivel suficiente, o una forma de inyectar la señal sin pasar por el aire | B0 verificado con onda sierra (lecturas 3 y 4) y en el banco sintético |
| B0 con instrumento real | Un bajo de 5 cuerdas (solo había uno de 4) | La nota más grave medida fue D1, aflojando la 4.ª cuerda |
| F#1 con instrumento real | Una guitarra de 8 cuerdas | F#1 verificado con el generador (lectura 12) |
| Ruido alto (~70 dB) | Una fuente de ruido controlada y un sonómetro calibrado | Solo se midió ruido moderado (60 dB) |
| Latencia de punta a punta | Registro sincronizado de audio y pantalla con alta tasa de cuadros | Latencia estimada por la app (102 ms) |
| Segundo teléfono de otra gama | Un segundo dispositivo | Todas las mediciones en un solo teléfono |

Además, en los resultados:

- **Errores de octava** en A1, G2, E2 y E4: el detector a veces toma el doble de la frecuencia en cuerdas con armónicos fuertes.
  - En el afinador cromático, la nota y los céntimos siguen siendo correctos y solo se muestra la octava equivocada.
  - En el Modo Pro, con la detección automática, esa lectura puede asignarse a otra cuerda.
- **Notas muy graves con cuerdas flojas** (D1): la lectura es inestable.

## 8. Mejoras posibles

- **Corregir los errores de octava en el Modo Pro:** tomar una lectura que esté a una octava exacta de una cuerda del perfil como esa cuerda.
- **Repetir las pruebas con el equipamiento de la sección 7,** sobre todo un afinador de referencia y un bajo de 5 cuerdas, para verificar el error absoluto y el B0 con instrumento.
