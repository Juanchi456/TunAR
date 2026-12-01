# Mediciones en dispositivo

Lecturas tomadas con la pantalla de calibración de la app (botón «Copiar informe»).
Este documento solo recopila datos; el análisis y las conclusiones van en el informe de pruebas.

## Resumen de lecturas

| # | Fecha | Dispositivo | Algoritmo | Fuente / condición | Nota | Lecturas (correctas) | Error medio ¢ | Desvío ¢ (total / último s) | ±2 / ±5 / ±8 ¢ | Octava / otra nota | Proceso p95 ms | Pipeline p95 ms | Latencia estimada p95 ms |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | 2026-11-28 16:28 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sierra, parlantes de notebook | A2 (110 Hz) | 365 (365) | -0,05 | 0,02 / 0,01 | 100 / 100 / 100 % | 0 / 0 % | 17,45 | 18,54 | 111 |
| 2 | 2026-11-28 16:30 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sierra, parlantes de notebook | A2 (110 Hz) | 385 (385) | -0,04 | 0,03 / 0,01 | 100 / 100 / 100 % | 0 / 0 % | 9,51 | 10,76 | 104 |
| 3 | 2026-11-28 16:35 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sierra, parlantes de notebook | B0 (30,87 Hz) | 235 (235) | 0,12 | 0,00 / 0,00 | 100 / 100 / 100 % | 0 / 0 % | 8,53 | 9,72 | 103 |
| 4 | 2026-11-28 16:35 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sierra, parlantes de notebook | B0 (30,87 Hz) | 260 (259) | 0,12 | 0,01 / 0,01 | 100 / 100 / 100 % | 0 / 0,4 % | 18,16 | 19,20 | 112 |
| 5 | 2026-11-28 16:38 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sinusoidal, parlantes de notebook | G3 (196 Hz) | 290 (290) | 3,84 | 4,80 / 0,68 | 35,9 / 81,0 / 92,4 % | 0 / 0 % | 18,25 | 18,52 | 111 |
| 6 | 2026-11-28 16:39 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlantes de notebook | G3 (196 Hz) | 305 (305) | 1,77 | 1,12 / 1,25 | 63,9 / 99,7 / 100 % | 0 / 0 % | 8,45 | 10,73 | 104 |
| 7 | 2026-11-28 16:41 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sierra, parlantes de notebook | G3 (196 Hz) | 165 (165) | 0,04 | 0,02 / 0,01 | 100 / 100 / 100 % | 0 / 0 % | 8,22 | 9,81 | 103 |
| 8 | 2026-11-28 16:41 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sierra, parlantes de notebook | G3 (196 Hz) | 225 (225) | 0,04 | 0,00 / 0,00 | 100 / 100 / 100 % | 0 / 0 % | 17,25 | 17,87 | 111 |
| 9 | 2026-11-28 17:01 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sinusoidal, parlante bluetooth | B0 (30,87 Hz) | 322 (137) | 41,28 | 6,15 / 4,04 | 0,0 / 0,0 / 0,0 % | 0,0 / 57,5 % | 16,36 | 17,41 | 110 |
| 10 | 2026-11-28 17:02 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlante bluetooth | B0 (30,87 Hz) | 263 (260) | 39,29 | 7,53 / 3,20 | 0,0 / 0,0 / 0,0 % | 0,0 / 1,1 % | 10,33 | 12,13 | 105 |
| 11 | 2026-11-28 17:02 | Samsung SM-S731B (Android 17) | MPM | Generador de ondas web, onda sinusoidal, parlante bluetooth | B0 (30,87 Hz) | 0 (0) | — | — / — | — / — / — % | — / — % | — | — | — |
| 12 | 2026-11-28 17:03 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlante bluetooth | F#1 (46,25 Hz) | 333 (333) | 0,97 | 0,24 / 0,13 | 99,7 / 100,0 / 100,0 % | 0,0 / 0,0 % | 9,10 | 10,51 | 103 |
| 13 | 2026-11-28 17:03 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlante bluetooth | E2 (82,41 Hz) | 305 (305) | 0,24 | 0,44 / 0,45 | 100,0 / 100,0 / 100,0 % | 0,0 / 0,0 % | 8,58 | 11,27 | 104 |
| 14 | 2026-11-28 17:04 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlante bluetooth | G3 (196,00 Hz) | 272 (272) | 0,10 | 0,06 / 0,01 | 100,0 / 100,0 / 100,0 % | 0,0 / 0,0 % | 8,20 | 10,20 | 103 |
| 15 | 2026-11-28 17:04 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sinusoidal, parlante bluetooth | G3 (196,00 Hz) | 349 (349) | 0,12 | 0,19 / 0,02 | 99,7 / 100,0 / 100,0 % | 0,0 / 0,0 % | 17,62 | 18,91 | 112 |
| 16 | 2026-11-28 17:05 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sinusoidal, parlante bluetooth | E4 (329,63 Hz) | 271 (271) | 0,11 | 0,01 / 0,01 | 100,0 / 100,0 / 100,0 % | 0,0 / 0,0 % | 18,03 | 18,22 | 111 |
| 17 | 2026-11-28 17:06 | Samsung SM-S731B (Android 17) | YIN | Generador de ondas web, onda sinusoidal, parlante bluetooth | E5 (659,26 Hz) | 270 (270) | 0,24 | 0,19 / 0,03 | 100,0 / 100,0 / 100,0 % | 0,0 / 0,0 % | 18,10 | 18,81 | 112 |
| 18 | 2026-11-28 17:07 | Samsung SM-S731B (Android 17) | MPM | Generador de ondas web, onda sinusoidal, parlante bluetooth | A2 (110,00 Hz) | 305 (305) | 0,13 | 0,63 / 0,01 | 98,7 / 99,3 / 99,7 % | 0,0 / 0,0 % | 17,70 | 18,09 | 111 |
| 19 | 2026-11-28 17:11 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlante bluetooth | E4 (329,63 Hz) | 324 (324) | 0,15 | 0,44 / 0,04 | 99,4 / 99,7 / 100,0 % | 0,0 / 0,0 % | 8,35 | 10,21 | 103 |
| 20 | 2026-11-28 17:12 | Samsung SM-S731B (Android 17) | FastYin | Generador de ondas web, onda sinusoidal, parlante bluetooth | E5 (659,26 Hz) | 318 (318) | 0,23 | 0,20 / 0,16 | 99,7 / 100,0 / 100,0 % | 0,0 / 0,0 % | 8,30 | 9,77 | 103 |
| 21 | 2026-12-01 15:42 | Samsung SM-S731B (Android 17) | FastYin | Bajo de 4 cuerdas, ruido bajo | D1 (36,71 Hz) | 422 (362) | 5,50 | 8,57 / 9,72 | 37,6 / 61,9 / 74,0 % | 0,0 / 14,2 % | 8,27 | 9,37 | 102 |
| 22 | 2026-12-01 15:44 | Samsung SM-S731B (Android 17) | FastYin | Bajo de 4 cuerdas, ruido bajo | E1 (41,20 Hz) | 586 (550) | -1,11 | 1,96 / 0,76 | 60,4 / 97,8 / 100,0 % | 0,2 / 6,0 % | 8,56 | 10,20 | 103 |
| 23 | 2026-12-01 15:45 | Samsung SM-S731B (Android 17) | YIN | Bajo de 4 cuerdas, ruido bajo | E1 (41,20 Hz) | 580 (332) | -2,40 | 2,88 / 2,12 | 41,6 / 81,3 / 99,1 % | 0,0 / 42,8 % | 18,41 | 18,65 | 112 |
| 24 | 2026-12-01 15:45 | Samsung SM-S731B (Android 17) | FastYin | Bajo de 4 cuerdas, ruido bajo | A1 (55,00 Hz) | 598 (490) | -3,40 | 1,97 / 0,21 | 18,2 / 73,7 / 99,8 % | 18,1 / 0,0 % | 8,51 | 10,01 | 103 |
| 25 | 2026-12-01 15:46 | Samsung SM-S731B (Android 17) | FastYin | Bajo de 4 cuerdas, ruido bajo | D2 (73,42 Hz) | 434 (426) | -1,13 | 1,96 / 0,19 | 84,7 / 97,7 / 99,1 % | 0,0 / 1,8 % | 8,20 | 10,05 | 103 |
| 26 | 2026-12-01 15:46 | Samsung SM-S731B (Android 17) | FastYin | Bajo de 4 cuerdas, ruido bajo | G2 (98,00 Hz) | 508 (469) | -2,13 | 1,46 / 0,28 | 40,5 / 98,9 / 99,1 % | 7,7 / 0,0 % | 8,18 | 9,90 | 103 |
| 27 | 2026-12-01 15:52 | Samsung SM-S731B (Android 17) | FastYin | Bajo de 4 cuerdas, ruido moderado (60 dB) | E1 (41,20 Hz) | 425 (375) | 4,79 | 2,08 / 0,58 | 12,0 / 45,6 / 97,1 % | 0,0 / 11,8 % | 7,87 | 9,09 | 102 |
| 28 | 2026-12-01 15:56 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, ruido moderado (60 dB) | E2 (82,41 Hz) | 474 (455) | 1,01 | 0,91 / 1,12 | 91,6 / 99,8 / 100,0 % | 3,4 / 0,6 % | 8,15 | 9,43 | 102 |
| 29 | 2026-12-01 15:58 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, silencio | E2 (82,41 Hz) | 241 (230) | 0,57 | 1,61 / 0,39 | 91,7 / 97,8 / 98,7 % | 4,6 / 0,0 % | 8,07 | 9,54 | 102 |
| 30 | 2026-12-01 15:58 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, silencio | A2 (110,00 Hz) | 241 (239) | -0,01 | 0,72 / 0,16 | 98,3 / 100,0 / 100,0 % | 0,0 / 0,8 % | 8,03 | 9,49 | 102 |
| 31 | 2026-12-01 15:58 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, silencio | D3 (146,83 Hz) | 312 (310) | 1,44 | 2,43 / 0,54 | 65,8 / 89,4 / 98,7 % | 0,0 / 0,6 % | 8,16 | 9,16 | 102 |
| 32 | 2026-12-01 15:59 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, silencio | G3 (196,00 Hz) | 332 (323) | 4,85 | 1,56 / 0,76 | 0,9 / 73,4 / 94,4 % | 0,0 / 2,7 % | 7,81 | 9,51 | 102 |
| 33 | 2026-12-01 16:00 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, silencio | B3 (246,94 Hz) | 373 (369) | 5,61 | 1,84 / 2,00 | 1,6 / 43,6 / 88,6 % | 0,5 / 0,5 % | 8,13 | 9,60 | 102 |
| 34 | 2026-12-01 16:11 | Samsung SM-S731B (Android 17) | FastYin | Guitarra, ruido bajo | E4 (329,63 Hz) | 199 (167) | 1,48 | 1,36 / 1,21 | 76,0 / 97,0 / 100,0 % | 9,0 / 7,0 % | 8,06 | 10,05 | 103 |

Parámetros comunes a las lecturas 1 a 20: umbral 0,15 · probabilidad mínima 0,80 · 44 100 Hz · buffer 4096 (93 ms) · hop 1024 (23,2 ms) · silencio < -50 dBFS · sin corrección de tasa.

Parámetros comunes a las lecturas 21 a 34: los mismos, salvo silencio < -42 dBFS.

Notas:
- Fuente de audio de Android en todas las lecturas: VOICE_RECOGNITION. El Samsung SM-S731B no declara soporte de UNPROCESSED (verificado en el log de la app, 2026-11-28).
- Lecturas 1 a 8: tono emitido por los parlantes de la notebook. Lecturas 9 a 20: parlante bluetooth.
- Forma de onda: sierra en las lecturas 1 a 4, 7 y 8; sinusoidal en las lecturas 5, 6 y 9 a 20.
- Lecturas 9 a 20: el informe no incluye la línea «Tasa medida» porque en esa sesión no se volvió a medir la tasa de muestreo.
- Lectura 4: la única lectura de «otra nota» apareció al final de la sesión, probablemente al hacer clic para cortar el tono.
- Lecturas 21 a 34 (2026-12-01): instrumento real, cuerdas al aire, en el mismo teléfono. Bajo de 4 cuerdas (lecturas 21 a 27; el D1 de la lectura 21 es la 4.ª cuerda aflojada) y guitarra (lecturas 28 a 34). La lectura 34 la envió el usuario después de las demás. Condición según la anotó el usuario: «ruido bajo», «silencio» o «ruido moderado (60 dB)».
- Lecturas 27 y 28 (ruido moderado), nota del usuario: «La app mostraba señal debil cuando no se tocaba».
- Nota del usuario sobre las lecturas con instrumento real: el instrumento puede no estar afinado del todo y costar que mantenga la afinación. Si una cuerda aparece desafinada siempre hacia el mismo lado, es la cuerda la que está desafinada así, no una falla del algoritmo.

Las lecturas 1 a 8 se tomaron con una versión de la app que no registraba la duración de la sesión, las ventanas sin altura ni el nivel de la señal. Desde la lectura 9 el informe los incluye.

## Ventanas y nivel (desde la lectura 9)

Ventanas crudas analizadas por el detector, antes del filtro de estabilización.

| # | Algoritmo | Nota | Duración s | Ventanas | Con altura % | Sin altura % | Silencio % | Nivel con señal dBFS | Nivel en silencio dBFS | Avisos «señal poco clara» |
|---|---|---|---|---|---|---|---|---|---|---|
| 9 | YIN | B0 | 8,5 | 369 | 87,5 | 2,7 | 9,8 | -48,5 | -50,7 | 0 |
| 10 | FastYin | B0 | 9,2 | 395 | 69,9 | 7,6 | 22,5 | -48,4 | -50,8 | 2 |
| 11 | MPM | B0 | 8,1 | 351 | 0,6 | 93,4 | 6,0 | -47,6 | -51,0 | 1 |
| 12 | FastYin | F#1 | 7,8 | 337 | 99,1 | 0,9 | 0,0 | -31,6 | — | 1 |
| 13 | FastYin | E2 | 7,2 | 309 | 99,0 | 1,0 | 0,0 | -14,4 | — | 1 |
| 14 | FastYin | G3 | 6,4 | 276 | 98,9 | 1,1 | 0,0 | -1,5 | — | 1 |
| 15 | YIN | G3 | 8,2 | 353 | 99,2 | 0,8 | 0,0 | -4,2 | — | 1 |
| 16 | YIN | E4 | 6,3 | 271 | 100,0 | 0,0 | 0,0 | -5,8 | — | 0 |
| 17 | YIN | E5 | 6,3 | 273 | 99,3 | 0,7 | 0,0 | -28,7 | — | 0 |
| 18 | MPM | A2 | 7,1 | 307 | 99,7 | 0,3 | 0,0 | -7,6 | — | 0 |
| 19 | FastYin | E4 | 7,6 | 327 | 99,4 | 0,6 | 0,0 | -5,6 | — | 0 |
| 20 | FastYin | E5 | 7,4 | 321 | 99,4 | 0,6 | 0,0 | -26,4 | — | 0 |
| 21 | FastYin | D1 | 12,1 | 522 | 83,0 | 3,3 | 13,8 | -29,9 | -54,9 | 4 |
| 22 | FastYin | E1 | 15,7 | 677 | 87,7 | 2,4 | 9,9 | -25,3 | -52,9 | 4 |
| 23 | YIN | E1 | 17,8 | 767 | 79,5 | 2,6 | 17,9 | -23,7 | -54,2 | 4 |
| 24 | FastYin | A1 | 19,9 | 857 | 71,4 | 2,3 | 26,3 | -23,5 | -52,1 | 4 |
| 25 | FastYin | D2 | 12,4 | 537 | 82,9 | 1,3 | 15,8 | -23,7 | -56,1 | 1 |
| 26 | FastYin | G2 | 14,7 | 632 | 81,8 | 2,2 | 16,0 | -19,3 | -54,3 | 3 |
| 27 | FastYin | E1 | 12,4 | 537 | 80,6 | 15,1 | 4,3 | -19,4 | -46,5 | 4 |
| 28 | FastYin | E2 | 13,5 | 583 | 84,9 | 14,6 | 0,5 | -22,2 | -43,6 | 6 |
| 29 | FastYin | E2 | 7,2 | 312 | 79,5 | 9,3 | 11,2 | -21,2 | -60,8 | 2 |
| 30 | FastYin | A2 | 7,5 | 323 | 76,5 | 6,2 | 17,3 | -15,9 | -59,5 | 3 |
| 31 | FastYin | D3 | 9,2 | 397 | 79,3 | 5,0 | 15,6 | -17,8 | -59,6 | 2 |
| 32 | FastYin | G3 | 10,9 | 469 | 73,1 | 6,8 | 20,0 | -25,1 | -48,4 | 4 |
| 33 | FastYin | B3 | 12,9 | 555 | 70,6 | 11,7 | 17,7 | -26,4 | -51,8 | 9 |
| 34 | FastYin | E4 | 12,1 | 524 | 42,4 | 13,7 | 43,9 | -29,5 | -48,5 | 9 |

## Tasa de muestreo

| Fecha | Dispositivo | Nominal | Medida | Método | Duración | Error sin corregir |
|---|---|---|---|---|---|---|
| 2026-11-28 | Samsung SM-S731B | 44 100 Hz | 44 100,2 Hz | AudioTimestamp | 10 s | 0,01 ¢ |

## Informes originales

### Lectura 1 — YIN, A2, onda sierra

```
TunAR · Calibración · 2026-11-28 16:28:38
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: A2 (110.00 Hz)
Lecturas: 365 (nota correcta 365)
Error medio: -0.05 ¢ · desvío 0.02 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 17.45 ms · pipeline p95: 18.54 ms · latencia estimada p95: 111 ms
```

### Lectura 2 — FastYin, A2, onda sierra

```
TunAR · Calibración · 2026-11-28 16:30:35
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: A2 (110.00 Hz)
Lecturas: 385 (nota correcta 385)
Error medio: -0.04 ¢ · desvío 0.03 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 9.51 ms · pipeline p95: 10.76 ms · latencia estimada p95: 104 ms
```

### Lectura 3 — FastYin, B0, onda sierra

```
TunAR · Calibración · 2026-11-28 16:35:08
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: B0 (30.87 Hz)
Lecturas: 235 (nota correcta 235)
Error medio: 0.12 ¢ · desvío 0.00 ¢ · desvío último segundo 0.00 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.53 ms · pipeline p95: 9.72 ms · latencia estimada p95: 103 ms
```

### Lectura 4 — YIN, B0, onda sierra

```
TunAR · Calibración · 2026-11-28 16:35:41
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: B0 (30.87 Hz)
Lecturas: 260 (nota correcta 259)
Error medio: 0.12 ¢ · desvío 0.01 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.4 %
Proceso p95: 18.16 ms · pipeline p95: 19.20 ms · latencia estimada p95: 112 ms
```

### Lectura 5 — YIN, G3, onda sinusoidal

```
TunAR · Calibración · 2026-11-28 16:38:54
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: G3 (196.00 Hz)
Lecturas: 290 (nota correcta 290)
Error medio: 3.84 ¢ · desvío 4.80 ¢ · desvío último segundo 0.68 ¢
Dentro de ±2 ¢: 35.9 % · ±5 ¢: 81.0 % · ±8 ¢: 92.4 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 18.25 ms · pipeline p95: 18.52 ms · latencia estimada p95: 111 ms
```

### Lectura 6 — FastYin, G3, onda sinusoidal

```
TunAR · Calibración · 2026-11-28 16:39:25
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: G3 (196.00 Hz)
Lecturas: 305 (nota correcta 305)
Error medio: 1.77 ¢ · desvío 1.12 ¢ · desvío último segundo 1.25 ¢
Dentro de ±2 ¢: 63.9 % · ±5 ¢: 99.7 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.45 ms · pipeline p95: 10.73 ms · latencia estimada p95: 104 ms
```

### Lectura 7 — FastYin, G3, onda sierra

```
TunAR · Calibración · 2026-11-28 16:41:14
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: G3 (196.00 Hz)
Lecturas: 165 (nota correcta 165)
Error medio: 0.04 ¢ · desvío 0.02 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.22 ms · pipeline p95: 9.81 ms · latencia estimada p95: 103 ms
```

### Lectura 8 — YIN, G3, onda sierra

```
TunAR · Calibración · 2026-11-28 16:41:38
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Tasa medida: 44100.2 Hz (AudioTimestamp, 10000 ms) → error 0.01 ¢
Nota esperada: G3 (196.00 Hz)
Lecturas: 225 (nota correcta 225)
Error medio: 0.04 ¢ · desvío 0.00 ¢ · desvío último segundo 0.00 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 17.25 ms · pipeline p95: 17.87 ms · latencia estimada p95: 111 ms
```

### Lectura 9 — YIN, B0, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:01:32
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: B0 (30.87 Hz)
Duración: 8.5 s · ventanas: 369 · con altura 87.5 % · sin altura 2.7 % · silencio 9.8 %
Nivel con señal: -48.5 dBFS · nivel en silencio: -50.7 dBFS · avisos de señal poco clara: 0
Lecturas: 322 (nota correcta 137)
Error medio: 41.28 ¢ · desvío 6.15 ¢ · desvío último segundo 4.04 ¢
Dentro de ±2 ¢: 0.0 % · ±5 ¢: 0.0 % · ±8 ¢: 0.0 %
Errores de octava: 0.0 % · otra nota: 57.5 %
Proceso p95: 16.36 ms · pipeline p95: 17.41 ms · latencia estimada p95: 110 ms
```

### Lectura 10 — FastYin, B0, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:02:04
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: B0 (30.87 Hz)
Duración: 9.2 s · ventanas: 395 · con altura 69.9 % · sin altura 7.6 % · silencio 22.5 %
Nivel con señal: -48.4 dBFS · nivel en silencio: -50.8 dBFS · avisos de señal poco clara: 2
Lecturas: 263 (nota correcta 260)
Error medio: 39.29 ¢ · desvío 7.53 ¢ · desvío último segundo 3.20 ¢
Dentro de ±2 ¢: 0.0 % · ±5 ¢: 0.0 % · ±8 ¢: 0.0 %
Errores de octava: 0.0 % · otra nota: 1.1 %
Proceso p95: 10.33 ms · pipeline p95: 12.13 ms · latencia estimada p95: 105 ms
```

### Lectura 11 — MPM, B0, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:02:33
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: MPM · umbral 0.97 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: B0 (30.87 Hz)
Duración: 8.1 s · ventanas: 351 · con altura 0.6 % · sin altura 93.4 % · silencio 6.0 %
Nivel con señal: -47.6 dBFS · nivel en silencio: -51.0 dBFS · avisos de señal poco clara: 1
Lecturas: 0 (nota correcta 0)
Error medio: — ¢ · desvío — ¢ · desvío último segundo — ¢
Dentro de ±2 ¢: — % · ±5 ¢: — % · ±8 ¢: — %
Errores de octava: — % · otra nota: — %
Proceso p95: — ms · pipeline p95: — ms · latencia estimada p95: — ms
```

### Lectura 12 — FastYin, F#1, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:03:11
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: F#1 (46.25 Hz)
Duración: 7.8 s · ventanas: 337 · con altura 99.1 % · sin altura 0.9 % · silencio 0.0 %
Nivel con señal: -31.6 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 1
Lecturas: 333 (nota correcta 333)
Error medio: 0.97 ¢ · desvío 0.24 ¢ · desvío último segundo 0.13 ¢
Dentro de ±2 ¢: 99.7 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 9.10 ms · pipeline p95: 10.51 ms · latencia estimada p95: 103 ms
```

### Lectura 13 — FastYin, E2, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:03:49
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: E2 (82.41 Hz)
Duración: 7.2 s · ventanas: 309 · con altura 99.0 % · sin altura 1.0 % · silencio 0.0 %
Nivel con señal: -14.4 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 1
Lecturas: 305 (nota correcta 305)
Error medio: 0.24 ¢ · desvío 0.44 ¢ · desvío último segundo 0.45 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.58 ms · pipeline p95: 11.27 ms · latencia estimada p95: 104 ms
```

### Lectura 14 — FastYin, G3, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:04:28
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: G3 (196.00 Hz)
Duración: 6.4 s · ventanas: 276 · con altura 98.9 % · sin altura 1.1 % · silencio 0.0 %
Nivel con señal: -1.5 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 1
Lecturas: 272 (nota correcta 272)
Error medio: 0.10 ¢ · desvío 0.06 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.20 ms · pipeline p95: 10.20 ms · latencia estimada p95: 103 ms
```

### Lectura 15 — YIN, G3, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:04:54
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: G3 (196.00 Hz)
Duración: 8.2 s · ventanas: 353 · con altura 99.2 % · sin altura 0.8 % · silencio 0.0 %
Nivel con señal: -4.2 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 1
Lecturas: 349 (nota correcta 349)
Error medio: 0.12 ¢ · desvío 0.19 ¢ · desvío último segundo 0.02 ¢
Dentro de ±2 ¢: 99.7 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 17.62 ms · pipeline p95: 18.91 ms · latencia estimada p95: 112 ms
```

### Lectura 16 — YIN, E4, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:05:52
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: E4 (329.63 Hz)
Duración: 6.3 s · ventanas: 271 · con altura 100.0 % · sin altura 0.0 % · silencio 0.0 %
Nivel con señal: -5.8 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 0
Lecturas: 271 (nota correcta 271)
Error medio: 0.11 ¢ · desvío 0.01 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 18.03 ms · pipeline p95: 18.22 ms · latencia estimada p95: 111 ms
```

### Lectura 17 — YIN, E5, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:06:41
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: E5 (659.26 Hz)
Duración: 6.3 s · ventanas: 273 · con altura 99.3 % · sin altura 0.7 % · silencio 0.0 %
Nivel con señal: -28.7 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 0
Lecturas: 270 (nota correcta 270)
Error medio: 0.24 ¢ · desvío 0.19 ¢ · desvío último segundo 0.03 ¢
Dentro de ±2 ¢: 100.0 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 18.10 ms · pipeline p95: 18.81 ms · latencia estimada p95: 112 ms
```

### Lectura 18 — MPM, A2, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:07:18
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: MPM · umbral 0.97 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: A2 (110.00 Hz)
Duración: 7.1 s · ventanas: 307 · con altura 99.7 % · sin altura 0.3 % · silencio 0.0 %
Nivel con señal: -7.6 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 0
Lecturas: 305 (nota correcta 305)
Error medio: 0.13 ¢ · desvío 0.63 ¢ · desvío último segundo 0.01 ¢
Dentro de ±2 ¢: 98.7 % · ±5 ¢: 99.3 % · ±8 ¢: 99.7 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 17.70 ms · pipeline p95: 18.09 ms · latencia estimada p95: 111 ms
```

### Lectura 19 — FastYin, E4, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:11:42
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: E4 (329.63 Hz)
Duración: 7.6 s · ventanas: 327 · con altura 99.4 % · sin altura 0.6 % · silencio 0.0 %
Nivel con señal: -5.6 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 0
Lecturas: 324 (nota correcta 324)
Error medio: 0.15 ¢ · desvío 0.44 ¢ · desvío último segundo 0.04 ¢
Dentro de ±2 ¢: 99.4 % · ±5 ¢: 99.7 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.35 ms · pipeline p95: 10.21 ms · latencia estimada p95: 103 ms
```

### Lectura 20 — FastYin, E5, onda sinusoidal, parlante bluetooth

```
TunAR · Calibración · 2026-11-28 17:12:18
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -50 dBFS · corrección de tasa ×1.000000
Nota esperada: E5 (659.26 Hz)
Duración: 7.4 s · ventanas: 321 · con altura 99.4 % · sin altura 0.6 % · silencio 0.0 %
Nivel con señal: -26.4 dBFS · nivel en silencio: — dBFS · avisos de señal poco clara: 0
Lecturas: 318 (nota correcta 318)
Error medio: 0.23 ¢ · desvío 0.20 ¢ · desvío último segundo 0.16 ¢
Dentro de ±2 ¢: 99.7 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.0 %
Proceso p95: 8.30 ms · pipeline p95: 9.77 ms · latencia estimada p95: 103 ms
```

### Lectura 21 — FastYin, D1, bajo de 4 cuerdas, ruido bajo

```
TunAR · Calibración · 2026-12-01 15:42:51
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: D1 (36.71 Hz)
Duración: 12.1 s · ventanas: 522 · con altura 83.0 % · sin altura 3.3 % · silencio 13.8 %
Nivel con señal: -29.9 dBFS · nivel en silencio: -54.9 dBFS · avisos de señal poco clara: 4
Lecturas: 422 (nota correcta 362)
Error medio: 5.50 ¢ · desvío 8.57 ¢ · desvío último segundo 9.72 ¢
Dentro de ±2 ¢: 37.6 % · ±5 ¢: 61.9 % · ±8 ¢: 74.0 %
Errores de octava: 0.0 % · otra nota: 14.2 %
Proceso p95: 8.27 ms · pipeline p95: 9.37 ms · latencia estimada p95: 102 ms
```

### Lectura 22 — FastYin, E1, bajo de 4 cuerdas, ruido bajo

```
TunAR · Calibración · 2026-12-01 15:44:30
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: E1 (41.20 Hz)
Duración: 15.7 s · ventanas: 677 · con altura 87.7 % · sin altura 2.4 % · silencio 9.9 %
Nivel con señal: -25.3 dBFS · nivel en silencio: -52.9 dBFS · avisos de señal poco clara: 4
Lecturas: 586 (nota correcta 550)
Error medio: -1.11 ¢ · desvío 1.96 ¢ · desvío último segundo 0.76 ¢
Dentro de ±2 ¢: 60.4 % · ±5 ¢: 97.8 % · ±8 ¢: 100.0 %
Errores de octava: 0.2 % · otra nota: 6.0 %
Proceso p95: 8.56 ms · pipeline p95: 10.20 ms · latencia estimada p95: 103 ms
```

### Lectura 23 — YIN, E1, bajo de 4 cuerdas, ruido bajo

```
TunAR · Calibración · 2026-12-01 15:45:16
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: YIN · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: E1 (41.20 Hz)
Duración: 17.8 s · ventanas: 767 · con altura 79.5 % · sin altura 2.6 % · silencio 17.9 %
Nivel con señal: -23.7 dBFS · nivel en silencio: -54.2 dBFS · avisos de señal poco clara: 4
Lecturas: 580 (nota correcta 332)
Error medio: -2.40 ¢ · desvío 2.88 ¢ · desvío último segundo 2.12 ¢
Dentro de ±2 ¢: 41.6 % · ±5 ¢: 81.3 % · ±8 ¢: 99.1 %
Errores de octava: 0.0 % · otra nota: 42.8 %
Proceso p95: 18.41 ms · pipeline p95: 18.65 ms · latencia estimada p95: 112 ms
```

### Lectura 24 — FastYin, A1, bajo de 4 cuerdas, ruido bajo

```
TunAR · Calibración · 2026-12-01 15:45:59
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: A1 (55.00 Hz)
Duración: 19.9 s · ventanas: 857 · con altura 71.4 % · sin altura 2.3 % · silencio 26.3 %
Nivel con señal: -23.5 dBFS · nivel en silencio: -52.1 dBFS · avisos de señal poco clara: 4
Lecturas: 598 (nota correcta 490)
Error medio: -3.40 ¢ · desvío 1.97 ¢ · desvío último segundo 0.21 ¢
Dentro de ±2 ¢: 18.2 % · ±5 ¢: 73.7 % · ±8 ¢: 99.8 %
Errores de octava: 18.1 % · otra nota: 0.0 %
Proceso p95: 8.51 ms · pipeline p95: 10.01 ms · latencia estimada p95: 103 ms
```

### Lectura 25 — FastYin, D2, bajo de 4 cuerdas, ruido bajo

```
TunAR · Calibración · 2026-12-01 15:46:32
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: D2 (73.42 Hz)
Duración: 12.4 s · ventanas: 537 · con altura 82.9 % · sin altura 1.3 % · silencio 15.8 %
Nivel con señal: -23.7 dBFS · nivel en silencio: -56.1 dBFS · avisos de señal poco clara: 1
Lecturas: 434 (nota correcta 426)
Error medio: -1.13 ¢ · desvío 1.96 ¢ · desvío último segundo 0.19 ¢
Dentro de ±2 ¢: 84.7 % · ±5 ¢: 97.7 % · ±8 ¢: 99.1 %
Errores de octava: 0.0 % · otra nota: 1.8 %
Proceso p95: 8.20 ms · pipeline p95: 10.05 ms · latencia estimada p95: 103 ms
```

### Lectura 26 — FastYin, G2, bajo de 4 cuerdas, ruido bajo

```
TunAR · Calibración · 2026-12-01 15:46:57
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: G2 (98.00 Hz)
Duración: 14.7 s · ventanas: 632 · con altura 81.8 % · sin altura 2.2 % · silencio 16.0 %
Nivel con señal: -19.3 dBFS · nivel en silencio: -54.3 dBFS · avisos de señal poco clara: 3
Lecturas: 508 (nota correcta 469)
Error medio: -2.13 ¢ · desvío 1.46 ¢ · desvío último segundo 0.28 ¢
Dentro de ±2 ¢: 40.5 % · ±5 ¢: 98.9 % · ±8 ¢: 99.1 %
Errores de octava: 7.7 % · otra nota: 0.0 %
Proceso p95: 8.18 ms · pipeline p95: 9.90 ms · latencia estimada p95: 103 ms
```

### Lectura 27 — FastYin, E1, bajo de 4 cuerdas, ruido moderado (60 dB)

```
TunAR · Calibración · 2026-12-01 15:52:45
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: E1 (41.20 Hz)
Duración: 12.4 s · ventanas: 537 · con altura 80.6 % · sin altura 15.1 % · silencio 4.3 %
Nivel con señal: -19.4 dBFS · nivel en silencio: -46.5 dBFS · avisos de señal poco clara: 4
Lecturas: 425 (nota correcta 375)
Error medio: 4.79 ¢ · desvío 2.08 ¢ · desvío último segundo 0.58 ¢
Dentro de ±2 ¢: 12.0 % · ±5 ¢: 45.6 % · ±8 ¢: 97.1 %
Errores de octava: 0.0 % · otra nota: 11.8 %
Proceso p95: 7.87 ms · pipeline p95: 9.09 ms · latencia estimada p95: 102 ms
```

### Lectura 28 — FastYin, E2, guitarra, ruido moderado (60 dB)

```
TunAR · Calibración · 2026-12-01 15:56:42
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: E2 (82.41 Hz)
Duración: 13.5 s · ventanas: 583 · con altura 84.9 % · sin altura 14.6 % · silencio 0.5 %
Nivel con señal: -22.2 dBFS · nivel en silencio: -43.6 dBFS · avisos de señal poco clara: 6
Lecturas: 474 (nota correcta 455)
Error medio: 1.01 ¢ · desvío 0.91 ¢ · desvío último segundo 1.12 ¢
Dentro de ±2 ¢: 91.6 % · ±5 ¢: 99.8 % · ±8 ¢: 100.0 %
Errores de octava: 3.4 % · otra nota: 0.6 %
Proceso p95: 8.15 ms · pipeline p95: 9.43 ms · latencia estimada p95: 102 ms
```

### Lectura 29 — FastYin, E2, guitarra, silencio

```
TunAR · Calibración · 2026-12-01 15:58:06
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: E2 (82.41 Hz)
Duración: 7.2 s · ventanas: 312 · con altura 79.5 % · sin altura 9.3 % · silencio 11.2 %
Nivel con señal: -21.2 dBFS · nivel en silencio: -60.8 dBFS · avisos de señal poco clara: 2
Lecturas: 241 (nota correcta 230)
Error medio: 0.57 ¢ · desvío 1.61 ¢ · desvío último segundo 0.39 ¢
Dentro de ±2 ¢: 91.7 % · ±5 ¢: 97.8 % · ±8 ¢: 98.7 %
Errores de octava: 4.6 % · otra nota: 0.0 %
Proceso p95: 8.07 ms · pipeline p95: 9.54 ms · latencia estimada p95: 102 ms
```

### Lectura 30 — FastYin, A2, guitarra, silencio

```
TunAR · Calibración · 2026-12-01 15:58:29
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: A2 (110.00 Hz)
Duración: 7.5 s · ventanas: 323 · con altura 76.5 % · sin altura 6.2 % · silencio 17.3 %
Nivel con señal: -15.9 dBFS · nivel en silencio: -59.5 dBFS · avisos de señal poco clara: 3
Lecturas: 241 (nota correcta 239)
Error medio: -0.01 ¢ · desvío 0.72 ¢ · desvío último segundo 0.16 ¢
Dentro de ±2 ¢: 98.3 % · ±5 ¢: 100.0 % · ±8 ¢: 100.0 %
Errores de octava: 0.0 % · otra nota: 0.8 %
Proceso p95: 8.03 ms · pipeline p95: 9.49 ms · latencia estimada p95: 102 ms
```

### Lectura 31 — FastYin, D3, guitarra, silencio

```
TunAR · Calibración · 2026-12-01 15:58:49
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: D3 (146.83 Hz)
Duración: 9.2 s · ventanas: 397 · con altura 79.3 % · sin altura 5.0 % · silencio 15.6 %
Nivel con señal: -17.8 dBFS · nivel en silencio: -59.6 dBFS · avisos de señal poco clara: 2
Lecturas: 312 (nota correcta 310)
Error medio: 1.44 ¢ · desvío 2.43 ¢ · desvío último segundo 0.54 ¢
Dentro de ±2 ¢: 65.8 % · ±5 ¢: 89.4 % · ±8 ¢: 98.7 %
Errores de octava: 0.0 % · otra nota: 0.6 %
Proceso p95: 8.16 ms · pipeline p95: 9.16 ms · latencia estimada p95: 102 ms
```

### Lectura 32 — FastYin, G3, guitarra, silencio

```
TunAR · Calibración · 2026-12-01 15:59:55
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: G3 (196.00 Hz)
Duración: 10.9 s · ventanas: 469 · con altura 73.1 % · sin altura 6.8 % · silencio 20.0 %
Nivel con señal: -25.1 dBFS · nivel en silencio: -48.4 dBFS · avisos de señal poco clara: 4
Lecturas: 332 (nota correcta 323)
Error medio: 4.85 ¢ · desvío 1.56 ¢ · desvío último segundo 0.76 ¢
Dentro de ±2 ¢: 0.9 % · ±5 ¢: 73.4 % · ±8 ¢: 94.4 %
Errores de octava: 0.0 % · otra nota: 2.7 %
Proceso p95: 7.81 ms · pipeline p95: 9.51 ms · latencia estimada p95: 102 ms
```

### Lectura 33 — FastYin, B3, guitarra, silencio

```
TunAR · Calibración · 2026-12-01 16:00:23
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: B3 (246.94 Hz)
Duración: 12.9 s · ventanas: 555 · con altura 70.6 % · sin altura 11.7 % · silencio 17.7 %
Nivel con señal: -26.4 dBFS · nivel en silencio: -51.8 dBFS · avisos de señal poco clara: 9
Lecturas: 373 (nota correcta 369)
Error medio: 5.61 ¢ · desvío 1.84 ¢ · desvío último segundo 2.00 ¢
Dentro de ±2 ¢: 1.6 % · ±5 ¢: 43.6 % · ±8 ¢: 88.6 %
Errores de octava: 0.5 % · otra nota: 0.5 %
Proceso p95: 8.13 ms · pipeline p95: 9.60 ms · latencia estimada p95: 102 ms
```

### Lectura 34 — FastYin, E4, guitarra, ruido bajo

```
TunAR · Calibración · 2026-12-01 16:11:29
Dispositivo: samsung SM-S731B (Android 17)
Algoritmo: FastYin · umbral 0.15 · prob. mín. 0.80
Tasa: 44100 Hz · buffer 4096 (93 ms) · hop 1024 (23.2 ms)
Silencio < -42 dBFS · corrección de tasa ×1.000000
Nota esperada: E4 (329.63 Hz)
Duración: 12.1 s · ventanas: 524 · con altura 42.4 % · sin altura 13.7 % · silencio 43.9 %
Nivel con señal: -29.5 dBFS · nivel en silencio: -48.5 dBFS · avisos de señal poco clara: 9
Lecturas: 199 (nota correcta 167)
Error medio: 1.48 ¢ · desvío 1.36 ¢ · desvío último segundo 1.21 ¢
Dentro de ±2 ¢: 76.0 % · ±5 ¢: 97.0 % · ±8 ¢: 100.0 %
Errores de octava: 9.0 % · otra nota: 7.0 %
Proceso p95: 8.06 ms · pipeline p95: 10.05 ms · latencia estimada p95: 103 ms
```

## Mediciones pendientes

Desde la lectura 9: solo onda sinusoidal, emitida por un parlante bluetooth. Las lecturas con onda sierra (1 a 4, 7 y 8) quedan como referencia y no se continúan.

Algoritmo principal: FastYin. YIN se mide solo como control donde se indica. El informe de la app ya incluye la duración, las ventanas con y sin altura, el nivel de la señal y los avisos de «señal poco clara».

**Tono puro (onda sinusoidal, parlante bluetooth, ambiente en silencio)**

Notas elegidas por ser límites del rango o casos de riesgo; se descartan los tonos intermedios (E1, A1, A2, D3, A4).
- B0 (30,87 Hz) — no medible con tono puro con el equipo disponible. Lecturas 9 (YIN) y 10 (FastYin): el parlante bluetooth no lo reproduce con nivel suficiente (-48,5 dBFS, umbral de silencio -50). Con auriculares de estudio el tono se reproduce, pero el micrófono del teléfono no lo capta. B0 se cubre con el bajo de 5 cuerdas (instrumento real) y, como referencia, con las lecturas 3 y 4 (onda sierra)
- [x] F#1 (46,25 Hz) — guitarra de 8 cuerdas. Lectura 12
- [x] E2 (82,41 Hz) — 6.ª cuerda de guitarra. Lectura 13
- [x] G3 (196,00 Hz) — punto débil de FastYin en el banco sintético. Lecturas 14 (FastYin) y 15 (YIN)
- [x] E4 (329,63 Hz) — límite superior obligatorio. Lecturas 16 (YIN) y 19 (FastYin)
- [x] E5 (659,26 Hz) — límite superior deseable. Lecturas 17 (YIN) y 20 (FastYin)

**MPM (para documentar la comparación de los tres algoritmos)**
- [x] A2 (110,00 Hz) — lectura 18
- B0 (30,87 Hz) — lectura 11, con la misma fuente insuficiente que las lecturas 9 y 10; no se repite con tono puro

El 2026-12-01 el usuario dio por terminadas las mediciones: lo que no está marcado se descarta y se declara como limitación.

**Instrumento real (cuerdas al aire)** — postergadas el 2026-11-28; hechas en parte el 2026-12-01
- Guitarra, en silencio (< 35 dB): [x] E2, A2, D3, G3 y B3 (lecturas 29 a 33). [x] E4 con ruido bajo (lectura 34). E5 (1.ª cuerda, traste 12) y E2 con YIN: descartadas (E5 queda cubierta solo con generador, lecturas 17 y 20)
- Bajo: el usuario tiene un bajo de 4 cuerdas, no de 5. [x] D1 (4.ª cuerda aflojada), E1 con FastYin y con YIN, A1, D2 y G2, con ruido bajo (lecturas 21 a 26). B0 no se alcanza con un bajo de 4 (habría que aflojar 5 semitonos): no se mide con instrumento real
- Guitarra de 8 cuerdas (F#1): Descartada por el usuario (2026-12-01): no se mide (F#1 queda cubierta solo con generador, lectura 12)
- Ruido moderado (60 dB medidos): [x] guitarra E2 (lectura 28) y [x] bajo E1 (lectura 27). Guitarra G3 y E4 con ruido: descartadas
- Guitarra, ruido alto (~70 dB): Descartada por el usuario (2026-12-01): no se mide

**Latencia**
- Latencia real (30 tonos grabados con la pantalla): Descartada por el usuario (2026-12-01): no se mide. Queda la latencia estimada por la app

**Otras**
- Referencia 432 Hz: Descartada por el usuario (2026-12-01): no se mide. Queda cubierta por los tests unitarios del cálculo de céntimos con referencia configurable
- Fuente de audio: no se hace (decisión del usuario, 2026-12-01): no se agrega el selector de fuente en la calibración
- Segundo teléfono de otra gama: no se hace, no hay un segundo dispositivo disponible (limitación a declarar)
