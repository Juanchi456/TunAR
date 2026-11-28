# Arquitectura CISC y RISC: ARM vs x86

> Fuente: *RISCvsCISC-ARM-x86.pdf* – Prof. Alejandro Peña, Depto. Informática.

## Agenda

- Importancia de la CPU.
- Arquitectura RISC vs CISC.
- ARM vs x86.
- Dispositivos móviles y sistemas embebidos.

## Dos filosofías de microprocesadores

- **RISC:** *Reduced Instruction Set Computing*.
- **CISC:** *Complex Instruction Set Computing*.

Entender sus diferencias es esencial para el desarrollador: hay que tener presente para qué arquitectura se desarrolla; **ganar performance y optimizar el consumo** son diferenciales clave.

## Contexto e historia

### CISC (décadas del 60 y 70)

- Primera arquitectura en aparecer. Objetivo: **reducir el número de instrucciones** que el programador debía escribir.
- Lo logra con **instrucciones complejas en un solo paso** a nivel lenguaje de máquina, **sacrificando múltiples ciclos de reloj**.
- Ejemplos: **IBM System/360, DEC VAX, Intel 8086, Motorola 6800**. Facilitaban el trabajo del desarrollador pero eran difíciles de implementar en hardware.

### Nacimiento de RISC (décadas del 70 y 80)

En los 80 los investigadores notaron que:

- Las instrucciones complejas casi no se usaban.
- El compilador utilizaba solo un conjunto limitado de instrucciones.
- Se podía mejorar el rendimiento con **instrucciones simples y uniformes**.

Hitos:

- **IBM 801** (1975–80): primer prototipo RISC.
- **Berkeley RISC** (1981): considerado el padre de RISC.
- **Stanford MIPS** (1981).
- Lema: *“Don’t add complexity unless it pays for itself”*.

### ARM

- En el Reino Unido, **Acorn Computers** necesitaba un procesador barato para la computadora educativa **BBC Micro**.
- Inspirada en los papers de Stanford y Berkeley, en **1985** nace el **ARM1** (*Acorn RISC Machine*).
- En **1990** se funda **ARM Ltd.** (*Advanced RISC Machines*).
- **ARM no fabrica chips: licencia la arquitectura** (Apple, Samsung, Qualcomm, etc.). Eso lo convirtió en el estándar en dispositivos portátiles y móviles.

### Masividad de ARM

- **Acorn Archimedes** (1987): primera en usar un ARM2; no salió del Reino Unido.
- **Apple Newton**: PDA con procesador ARM610.
- **Nokia 6110**: adopta ARM; primer caso de uso masivo real.
- **Game Boy Advance**: ARM7TDMI, más de 80 millones de consolas.
- En los 90 y 2000 **Nokia** (líder mundial) adoptó ARM en muchos modelos (series 6100, 6600, N-Gage), demostrando que ARM servía para comunicación móvil de bajo consumo.
- ARM ofrecía lo que Intel no podía en esa época: **bajo consumo de batería, costo reducido de licencias y flexibilidad para integrarlo en SoCs** con módems, gráficos y periféricos.

### MIPS

Arquitectura **RISC** que prioriza la simplicidad y la velocidad para ejecutar instrucciones en **un solo ciclo de reloj**, con arquitectura de **carga/almacenamiento** (*load/store*) y un sistema de registros para manipular datos.

## ARM (RISC) vs x86 (CISC)

| Característica | ARM – RISC | x86 – CISC |
| --- | --- | --- |
| Filosofía | Instrucciones simples, uniformes, optimizadas para pipeline | Muchas instrucciones complejas y modos de direccionamiento |
| Instrucciones | Pocas, con operaciones simples | Muy amplias: SSE, AVX, etc. |
| Ejecución | Por regla general, una instrucción por ciclo | Requiere más ciclos. Internamente hoy convierte instrucciones en micro-ops “RISC-like” |
| Consumo de energía | Muy eficiente, bajo consumo | Alto consumo, máximo rendimiento |
| Rendimiento por core | Hoy lo iguala o mejora (Apple M4, Snapdragon) | Alto, pero con gran consumo energético |
| Apertura | Cada fabricante (Apple, Qualcomm, Samsung) diseña su SoC sobre el set ARM | Duopolio Intel/AMD → total estandarización en PC / servidores |
| Domina en | Smartphones, tablets, IoT, automotriz, consolas portátiles; expandiéndose a servidores (Amazon Graviton, Ampere) y desktops (Apple Silicon) | PCs de escritorio, notebooks (perdiendo terreno frente a Apple ARM) y servidores tradicionales |

### Ejemplos

- En ARM, `LOAD R1, [R2+4]` carga un valor de memoria; en x86 existen diversas formas de hacerlo. Internamente Intel/AMD decodifican sus instrucciones en **micro-ops RISC-like** antes de ejecutarlas.

Suma de 5 + 7:

```asm
; x86
mov eax, 5
mov ebx, 7
add eax, ebx     ; EAX = 12

; ARM
mov r0, #5
mov r1, #7
add r0, r0, r1   ; R0 = 12
```

> **Idea clave:** x86 es un CISC que se volvió RISC por dentro, mientras que ARM es RISC puro y eficiente por diseño.

### Ventajas de CISC

- Para tareas específicas (procesamiento de video, criptografía robusta, gráficos complejos), x86-CISC sigue siendo levemente más eficiente.
- **Reducción de código:** requiere menos código (menos instrucciones) para ejecutar una tarea.

## SoC – System on Chip

Circuito que **integra los componentes de una computadora en un solo sustrato de silicio**. Muy usado en mobile para reducir la cantidad de componentes.

Integra en la misma pastilla:

- **CPU** (núcleos ARM) → lógica general.
- **GPU** → juegos, UI, procesamiento visual.
- **DSP** (*Digital Signal Processor*) → audio, cámaras, multimedia.
- **NPU / AI Engine** → aceleración de Machine Learning.
- **ISP** (*Image Signal Processor*) → fotografía y video.
- **Módem** 4G/5G → conectividad.
- Sensores, controladores de energía, seguridad (**TrustZone**).

**Características:**

- **Tamaño:** del tamaño de una moneda, cada vez más chicos y potentes.
- **Bajo consumo:** optimizados para *low-power* → más batería.
- **Flexibilidad:** fácilmente reprogramables.
- **Confiabilidad:** seguros y de diseño relativamente sencillo.
- **Costo-eficientes:** más baratos que comprar componentes por separado.
- **Contras:** diseño complejo (6 meses a 1 año); la verificación demanda ~70 % del tiempo de desarrollo; solo viable para mercados masivos.

**Usos:** smartphones, smartwatches y tablets (estándar de facto); también interfaces de PC, comunicaciones LTE, WLAN. **Qualcomm (Snapdragon)** diseña SoCs completos sobre ARM (CPU + GPU + NPU + módem) y es el más popular, con capacidades 5G. Gracias a esto el teléfono es a la vez computadora, cámara, consola y centro de IA.

## Impacto actual de ARM

- **El 100 % de los smartphones actuales** usan procesadores basados en ARM: **Apple A/M, Qualcomm Snapdragon, Samsung Exynos, Huawei Kirin**.
- Al ser RISC puro (instrucciones simples, uniformes, fáciles de *pipeline*) es mucho más eficiente en consumo por instrucción que x86 → **más horas de batería sin sacrificar velocidad**.
- ARM no es solo CPU: se integra con GPU, NPU, DSPs, radios 5G y sensores → el smartphone es un “supercomputador de bolsillo”.
- Clave para la **IA móvil**: modelos de ML ejecutándose en el dispositivo (p. ej., reconocimiento de voz sin enviar datos a la nube).
- Con los **Apple M1/M2/M3 (2020–2024)** se demostró que ARM puede superar a Intel/AMD en laptops/desktops en **rendimiento por watt**. La misma arquitectura escala desde un iPhone hasta una MacBook Pro o un servidor cloud (Amazon Graviton).
- Según Arm Holdings (2024): **más de 250.000 millones de chips ARM** fabricados; en mobile concentra ~**99 %** del mercado.
- Impacto social: movilizó industrias (apps, gaming, fintech, educación, salud móvil) y democratizó la informática (un celular barato hoy supera a una supercomputadora de los 90).

> “Sin ARM no existirían los iPhone, ni Android, ni la IA de bolsillo. Es la arquitectura que no vemos, pero nos acompaña día a día.”

## Referencias

- https://www.ibm.com/history/risc
- https://www.engineersgarage.com/what-is-an-soc/
