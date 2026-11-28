# Android Compile & Runtime: JIT, AOT y Profiling

> Fuente: *AndroidRuntime.pptx* – Aplicaciones I, FAIN, Depto. Informática.

## Agenda

- Dalvik.
- Android Runtime (ART).
- Diferencias.
- AOT – JIT.
- AOT + JIT (Android 7.0).
- Profile on Cloud.

## Repaso de la arquitectura de Android

Para el usuario, instalar una app es transparente: la descarga, espera unos segundos y listo. Por debajo, Android trabaja en capas como cualquier arquitectura de computadoras.

**Como desarrolladores trabajamos solo con las capas más altas:** SDK y API Framework (y eventualmente NDK con C/C++ vía **JNI**).

- **Aplicaciones:** capa de cara al usuario, desarrolladas con el SDK de Android.
- **Framework Android:** APIs de alto nivel (principalmente Java/Kotlin) que proveen abstracciones de los componentes de hardware y componentes reutilizables (Activities, Fragments, Views, Services…). Las apps interactúan con estas clases.
- **Bibliotecas C/C++:** si se necesita rendimiento o trabajo de bajo nivel se usa el NDK (p. ej., OpenGL, WebKit, libc).
- **Binder IPC** (*Inter Process Communication*): mecanismo para que los procesos se comuniquen **de forma segura**. Habilita las llamadas del Framework a los **System Services**, que a su vez se comunican con la **HAL** y esta con el **Kernel**. Los servicios gestionan ventanas, actividades, notificaciones, telefonía.

```
App (Java/Kotlin)
   ↓  APIs del Framework (clases que modelan HW)
Binder IPC → System Services (nativos)
   ↓
HAL (AIDL/HIDL) → Drivers / HW
```

Ejemplos de cadena:

- Cámara: `CameraManager` → `ICameraService` → `CameraServer` → Camera HAL v3 → Driver.
- Vibrador: `VibratorManager` → `IVibratorService` → Vibrator HAL → Driver.

## Runtime de Android

Proporciona el entorno para ejecutar apps escritas en Java/Kotlin.

- Hasta Android 4.4 (reemplazada definitivamente en 5.0) se usaba **Dalvik** → basada en **JIT**.
- Actualmente se usa **ART** → basada en **AOT** (+ JIT desde Android 7), con mejor rendimiento y uso de memoria.
- Las apps corren sobre el runtime disponible en el dispositivo, según la versión de Android y el `minSdkVersion`.

## Bytecode

- Código **intermedio** entre el código fuente y el código máquina nativo.
- Primero se generan los **`.class`** (bytecode clásico de la JVM).
- Luego **D8** transforma los `.class` en **`.dex`** (*Dalvik Executable*), que es lo que interpreta ART.
- En Android, el bytecode es el conjunto de instrucciones binarias intermedias, **independientes del hardware**, que serán interpretadas o compiladas (JIT o AOT) por el runtime para que finalmente el procesador ejecute el programa.
- Diferencia con Java puro: existe un paso intermedio en que el `.class` se convierte a `.dex`, **optimizado para móviles** (optimiza llamadas, reduce instrucciones).
- `.class` es **stack-based**; `.dex` es **register-based**.

## D8: el compilador DEX

- Compila bytecode Java/Kotlin a DEX: convierte los `.class` generados por `javac`/`kotlinc` en `.dex`.
- Produce DEX optimizado, mejora la velocidad de compilación en el build, mejora el *desugaring* y el tiempo de instalación y ejecución.
- Es parte del **toolchain de build**, no del runtime.
- **Dalvik/ART no entienden `.class`, solo DEX**: sin D8/R8 no habría forma de ejecutar el código.
- **R8** = D8 + *shrinker* (elimina lo no referenciado) + optimizador + ofuscador + minificador, para builds de producción.

### Desugaring (“desazucarado”)

- Viene de **“azúcar sintáctica”** (término popularizado por Peter Landin en los 60): formas de escritura más agradables que no agregan poder semántico al lenguaje.
- *Desugaring* es quitar esa azúcar: el compilador reescribe el código a una representación intermedia más simple (lambdas, *default methods*, etc.).
- Permite que el código se ejecute en **runtimes y APIs más antiguos**. El *API desugaring* permite usar más APIs sin exigir un nivel mínimo de API.

## JIT – Just In Time

**Compila durante la ejecución, solo lo que se usa**, justo antes de su uso.

Flujo: fuente → bytecode/IR (intérprete) → perfilado (*hot paths*) → código nativo en caché.

**Ventajas:**

- *Warm-up* rápido: se arranca inmediatamente; instalación rápida.
- Se adapta al uso real y al hardware (optimizaciones guiadas por perfil, PGO).
- Puede desoptimizar/reoptimizar en vivo (**OSR**, *On-Stack Replacement*).
- Menos espacio en disco que compilar todo antes.

**Desventajas:**

- Pausas/overhead de compilación en runtime.
- Latencia inicial hasta “entrar en calor”; la primera apertura es más lenta.
- Más uso de RAM (caché de código JIT) y más consumo de CPU.

Rinde bien en apps interactivas y de carga variable. (Historia: la compilación dinámica existe desde los 60–70; Java incorpora JIT en los 90; JavaScript la usa en motores modernos como V8.)

## AOT – Ahead Of Time

**Compila antes de ejecutar**, generalmente durante la instalación: bytecode → compilador AOT → binarios → ejecución directa.

**Ventajas:**

- Arranque muy rápido y rendimiento estable (sin *warm-up*).
- Casi sin overhead de compilación en runtime.
- Menor consumo de CPU → mejor batería; eficiente en ejecución prolongada.

**Desventajas:**

- Más tamaño en disco: además del `.apk`/`.dex` se guardan los compilados **`.oat`** y **`.odex`**.
- Instalación más lenta (hay que compilar todo).
- Menor capacidad de adaptarse al uso real; recompilar ante cambios.

Rinde bien en dispositivos embebidos, funciones de latencia crítica o servicios predecibles.

## OAT – Optimized ART File

- Binario optimizado que ART crea a partir de los `.dex` del APK.
- El DEX es bytecode **genérico e independiente de la CPU**; el OAT es **código máquina nativo** específico del procesador (ARM, ARM64, x86…).
- Android 5 y 6: `dex2oat` compilaba **todo** en la instalación.
- Android 7+: no se compila todo; se genera un *quick OAT*. ART usa JIT en la primera ejecución (la app abre rápido) y registra los **hot methods** en un archivo de perfil. Cuando el teléfono está **cargando e inactivo**, ART ejecuta `dex2oat` en segundo plano y crea el OAT **solo para los métodos críticos**.

## Dalvik (histórico)

- Runtime de Android 1.0 a 4.4; deprecada en 2014.
- Máquina virtual tipo JVM diseñada para recursos limitados; trabaja con `.dex` (más compactos que `.class`).
- Ejecución **JIT**: interpreta en tiempo real y compila sobre la marcha las partes más usadas.
- Instalación rápida y poco espacio en disco, pero ejecución más lenta, más CPU y más batería; limitaciones al crecer la complejidad de la app. Era buena para RAM/CPU muy limitadas.

## ART – Android Runtime

- Reemplazo de Dalvik; **runtime predeterminado desde Android 5.0**.
- Mejora rendimiento y eficiencia energética.
- Sigue usando `.dex`, pero genera artefactos nativos: **`.oat`** (código nativo + metadatos) y **`.vdex`** (DEX verificado + checksums).
- Intérprete + JIT para “calentar” métodos usados; AOT con `dex2oat` en segundo plano guiado por perfiles (PGO).
- Arranques más rápidos, rendimiento más estable, mejor eficiencia energética, optimiza lo que realmente se usa, mejor soporte de debugging (stack traces más claros).

### Resumen Dalvik vs ART

- **Dalvik:** rápida al instalar, lenta al ejecutar → basada en JIT.
- **ART:** en sus inicios más lenta al instalar, mucho más rápida al ejecutar → basada en AOT (y desde Android 7, combinada con JIT).

## JIT + AOT = ART desde Android 7.0

1. **Instalación inicial con JIT:** la primera vez la app corre en la VM con JIT y el runtime hace *profiling* de qué métodos se usan más (*hot methods*). El perfil se guarda.
2. **AOT selectivo:** cuando el dispositivo está **inactivo (idle) y cargando**, compila AOT las partes más usadas. La próxima vez el código crítico ya está en lenguaje máquina.

Beneficios:

- El compilador aprende el uso real y optimiza específicamente.
- El bytecode DEX es más compacto que el código máquina → ahorra espacio en NAND y RAM.
- No hay espera por compilación AOT completa al instalar ni “primer arranque” lento tras actualizar el sistema.

> **En Android moderno conviven:** JIT para calentar, AOT para consolidar según el uso real.

## Profile on Cloud (Android 9–10+)

- Google **pre-genera perfiles de uso típico en la nube** a partir de la telemetría de dispositivos que ejecutan la misma app.
- Los *cloud profiles* se distribuyen con la app: antes de la primera apertura el sistema ya sabe qué métodos compilar con AOT.

**Workflow:**

1. El desarrollador sube la app al Store.
2. Usuarios la ejecutan en miles de dispositivos.
3. Google Play recoge los perfiles de ejecución (métodos más usados).
4. Se genera un perfil base en la nube.
5. Un nuevo usuario que instala la app recibe el perfil y ART compila AOT desde el momento cero.

**Ventajas:** arranque mucho más rápido tras instalar, menor consumo inicial de CPU/batería y experiencia inicial consistente para todos.

## Pipeline completo

### Build (compilación y empaquetado)

1. **Código fuente** `.java` / `.kt`.
2. `javac` / `kotlinc` → **`.class`** (bytecode JVM, stack-based).
3. **Desugaring** (D8/R8): reescritura de lambdas, *default methods*, etc.
4. **D8 / R8 → `.dex`** (register-based). D8 cuando `minifyEnabled false`; R8 cuando `minifyEnabled true` (shrinker + optimizer + obfuscator + dexer).
5. **Multidex** (`classes2.dex`, …) si se superan ~65K referencias de métodos.
6. **R8:** elimina código no usado, *inlining*, DCE; ofuscación opcional (se revierte con `mapping.txt` vía *retrace*).
7. **Recursos:** `shrinkResources true` elimina drawables/layouts no referenciados.
8. **Firmado y empaquetado → APK / AAB** (el DEX va dentro).

### En el dispositivo

- Android 5–6: AOT completo al instalar.
- Android 7+: JIT inicial y luego AOT selectivo con perfiles (locales o de la nube).

```
APK/AAB → .dex
    ↓ verificación / quickening
 Intérprete ── JIT (hot methods) ──► perfiles
                 │
                 └── (idle) dex2oat ──► .oat/.vdex ──► CPU
```

| Enfoque | Gana | Cuesta |
| --- | --- | --- |
| JIT | Arranque rápido, adaptación en vivo | Compilación en runtime |
| AOT | Inicio rápido, predecibilidad, eficiencia energética | Tamaño en disco, menos adaptación |
