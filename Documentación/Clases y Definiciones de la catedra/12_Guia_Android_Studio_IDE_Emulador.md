# Guía Android Studio: IDE, navegación, ejecución, depuración, emulador y AVD

> Fuente: *guia_IDE_Android_2026.pdf* – Apunte de clase, UADE, FAIN, Depto. Tecnología Informática, Desarrollo de Aplicaciones I.
>
> **Objetivo general:** reconocer las áreas principales del entorno, ubicar los archivos importantes de un proyecto, ejecutar una aplicación y crear/administrar un dispositivo virtual. La interfaz puede cambiar levemente entre versiones de Android Studio; los conceptos se mantienen.

## 1. ¿Qué es Android Studio?

Es el **IDE oficial** para desarrollar apps Android. Reúne en una sola aplicación:

- editor de código (Kotlin, Java, XML y otros);
- sistema de compilación basado en **Gradle**;
- administración del **Android SDK**;
- ejecución y depuración de apps;
- **Android Emulator** y administración de dispositivos virtuales;
- **Logcat** para mensajes, errores y trazas;
- herramientas de inspección, rendimiento y pruebas.

> **Idea clave:** Android Studio **no es “Android”**. Es el entorno desde el que se edita, compila y prueba. La app corre en un dispositivo real o en un dispositivo virtual ejecutado por el emulador.

## 2. Cuatro conceptos que conviene separar

| Concepto | Qué es |
| --- | --- |
| **Android Studio** | El IDE: la aplicación con la que se programa |
| **Android SDK** | Plataformas, bibliotecas y herramientas necesarias para compilar y trabajar con Android |
| **Android Emulator** | Programa que ejecuta dispositivos Android virtuales en la computadora |
| **AVD** (*Android Virtual Device*) | Configuración concreta de un dispositivo virtual: hardware, pantalla, versión de Android, almacenamiento, etc. |

```
Android Studio administra herramientas → Device Manager administra AVDs → Android Emulator ejecuta un AVD
```

## 3. Pantalla de bienvenida

Desde ahí: **New Project**, **Open**, importar/clonar proyectos y **More Actions** (SDK Manager, Device Manager).

Flujo para una primera práctica:

1. New Project.
2. Elegir una plantilla sencilla.
3. Asignar nombre.
4. Revisar lenguaje, package/namespace y **SDK mínimo pedido por la materia**.
5. Crear y **esperar la sincronización inicial de Gradle**.

> ⚠️ La primera apertura puede tardar (descarga de componentes del SDK, dependencias y herramientas de Gradle). No cerrar el IDE mientras sincroniza o indexa.

## 4. Mapa de la interfaz

1. **Barra principal:** configuración de ejecución (normalmente el módulo `app`), dispositivo destino, **Run**, **Debug**, compilación y sincronización.
2. **Ventana Project** (`View > Tool Windows > Project`): por defecto muestra la **vista Android**, que organiza lógicamente los archivos pero **no refleja necesariamente las carpetas reales**. Para ver la estructura física, cambiar a la vista **Project**.
3. **Editor:** autocompletado, navegación a declaraciones y usos, refactorizaciones, resaltado de errores, sugerencias, formato, inspecciones y lint. **Rojo** = error o referencia no resuelta; **amarillo** = advertencia o posible mejora (no siempre impide compilar).
4. **Tool Windows:** Project, **Build** (salida de compilación), **Logcat**, **Terminal**, **Device Manager**, **Running Devices**, App Inspection y Profiler.
5. **Barra de estado:** indexado, sincronización, codificación, rama de Git. Si el IDE parece “ocupado”, ahí suele explicarse por qué.
6. **Menú contextual y búsqueda de acciones:** clic derecho sobre archivos o clases; la búsqueda de acciones suele ser más rápida que recorrer menús.

## 5. Estructura de un proyecto

Un proyecto contiene uno o más **módulos**; en una app simple, el módulo principal es `app`.

| Elemento | Para qué sirve |
| --- | --- |
| `AndroidManifest.xml` | Información esencial de la app, sus componentes, permisos y configuraciones |
| `src/main/java/` o `src/main/kotlin/` | Código fuente Kotlin/Java |
| `src/main/res/` | Recursos: textos, imágenes, colores, XML |
| `res/values/` | Valores reutilizables: strings, colores, temas, dimensiones |
| `res/drawable/` | Imágenes y recursos gráficos |
| `res/mipmap/` | Íconos del launcher |
| `build.gradle.kts` / `build.gradle` | Configuración de compilación (a nivel proyecto y a nivel módulo) |
| `settings.gradle.kts` / `settings.gradle` | Configuración general y módulos incluidos |
| `gradle/libs.versions.toml` | Catálogo de versiones: centraliza versiones y alias de dependencias/plugins |

> Para una primera práctica alcanza con distinguir **código, recursos, manifest y configuración de build**.

**Android View vs Project View:** si una consigna dice “abrí `app/src/main/...`” y no aparece la ruta, probablemente estás en la vista Android: cambiá a Project View.

## 6. Navegación en el código

| Acción | Windows/Linux | macOS |
| --- | --- | --- |
| Buscar una clase | Ctrl+N | Cmd+O |
| Buscar un archivo | Ctrl+Shift+N | Cmd+Shift+O |
| Buscar símbolo/método/campo | Ctrl+Alt+Shift+N | Cmd+Option+O |
| Estructura del archivo actual | Ctrl+F12 | Cmd+F12 |
| Ir a declaración/uso | Ctrl+B | Cmd+B |
| Buscar texto | Ctrl+F | Cmd+F |
| Buscar en el proyecto | Ctrl+Shift+F | Cmd+Shift+F |
| Acciones rápidas | **Alt+Enter** | **Option+Enter** |

Las tres más útiles al empezar: **buscar archivo, ir a declaración y Alt/Option+Enter**.

Las acciones rápidas (lamparita) pueden importar una clase, crear una función o propiedad faltante, cambiar tipos, simplificar código, aplicar correcciones de lint o refactorizar. **No aceptar todo automáticamente:** una sugerencia válida sintácticamente puede no coincidir con la intención del programa.

## 7. Gradle y la sincronización

Gradle organiza la compilación: **resuelve dependencias y ejecuta tareas de build**. Mensajes habituales: Gradle Sync, Sync Project, Build, Rebuild, Downloading dependencies.

**Sincronizar** = cuando cambian los archivos de configuración de Gradle, el IDE relee la configuración y actualiza el modelo del proyecto. Si agregaste una dependencia y sigue en rojo, primero revisá la sincronización.

> ⚠️ **“Sync” y “Run” no son lo mismo.** Sync actualiza la configuración del proyecto en el IDE; Run compila, instala y lanza la app en un dispositivo.

## 8. Ciclo básico de trabajo

1. Modificar código o recursos.
2. Resolver errores evidentes del editor.
3. Seleccionar la configuración de ejecución.
4. Seleccionar un dispositivo físico o virtual.
5. Presionar **Run**.
6. Observar la app.
7. Si falla, revisar **Logcat** y/o usar el **depurador**.
8. Corregir y repetir.

## 9. Run vs Debug

- **Run:** ejecuta la app normalmente.
- **Debug:** la ejecuta con el **depurador** conectado, para detenerla en puntos específicos.

**Breakpoint:** punto de interrupción (clic en el margen izquierdo). Al llegar a esa línea en una sesión de depuración se puede inspeccionar valores de variables, pila de llamadas, flujo de ejecución y expresiones. Sirve para ver qué camino recorrió realmente el programa, en lugar de suponerlo.

## 10. Logcat

Muestra mensajes del dispositivo, del sistema Android y de las apps. Es la herramienta central para diagnosticar errores.

Si la app se cierra inesperadamente:

1. Reproducir el problema.
2. Abrir Logcat.
3. Filtrar por la app o proceso.
4. Buscar el bloque del error (excepciones, mensajes *fatal*).
5. Empezar por la **primera causa relevante de tu código**, no por la última línea visible.

```kotlin
Log.d("MI_APP", "Se cargó la pantalla principal")
Log.e("MI_APP", "No se pudo procesar el dato")
```

> No diagnosticar solo con “funciona / no funciona”: leer Logcat temprano ahorra horas.

## 11. Lint e inspecciones

**Lint** es análisis estático: detecta posibles errores de calidad, seguridad, rendimiento, accesibilidad, internacionalización, etc. Una advertencia no siempre impide compilar, pero vale leerla: *¿qué riesgo señala el IDE y aplica a este caso?*

## 12. SDK Manager

`Tools > SDK Manager`. Instala y actualiza: plataformas Android por nivel de API, SDK Build-Tools y Platform-Tools, Android Emulator, imágenes de sistema para AVDs y otros componentes.

> Tener Android Studio instalado **no significa** tener todas las versiones de Android descargadas: plataformas y *system images* ocupan espacio y se administran por separado.

## 13. Emulación y AVD

El Android Emulator ejecuta Android en una **máquina virtual**: permite probar sin teléfono físico y simular condiciones difíciles de reproducir en hardware real.

Un **AVD** define: perfil de hardware, tamaño y resolución de pantalla, versión de Android (vía *system image*), arquitectura, almacenamiento, memoria, orientación y propiedades avanzadas. **Un AVD no es la app**: es el dispositivo donde se ejecuta.

## 14. Crear un AVD

`View > Tool Windows > Device Manager`:

1. Botón **+**.
2. **Create Virtual Device**.
3. Elegir perfil de hardware (p. ej., un Pixel).
4. Elegir imagen de sistema y nivel de API.
5. Descargarla si no está instalada.
6. Revisar la configuración.
7. Asignar un nombre claro.
8. Finalizar.
9. Iniciarlo desde Device Manager.

**¿Qué system image elegir?** La que pida la cátedra. Si no hay exigencia: preferir la **recomendada** por Android Studio, no elegir “la más nueva” solo por ser nueva, considerar `minSdk` y `targetSdk`, elegir una con servicios de Google si se necesitan, y tener más de un AVD para probar compatibilidad.

> **API level** identifica una versión de las APIs de la plataforma Android. No es la versión de Android Studio ni la del plugin de Gradle.

## 15. Tipos de imágenes

- **Google Play:** incluye Play Store y servicios asociados.
- **Google APIs:** incluye APIs y servicios de Google en otra configuración.
- **Cercanas a AOSP:** útiles para otros tipos de pruebas.

No hay una imagen “correcta” para todo: depende de qué se quiere probar.

## 16. Arquitectura y aceleración por hardware

El emulador depende de la **aceleración de máquina virtual** (virtualización del procesador + hipervisor del SO). En equipos **x86_64** se usan imágenes x86_64; en equipos **ARM64**, imágenes ARM64 (ver archivo 02 sobre arquitecturas). Conviene usar las imágenes que recomienda el IDE.

> Un emulador lento no siempre es culpa de Android Studio: puede ser virtualización deshabilitada, poca RAM, poco disco, imagen inadecuada, GPU/driver o demasiados procesos.

## 17. Arranque: Quick Boot, Cold Boot y snapshots

- **Quick Boot:** restaura un estado previo para iniciar rápido.
- **Cold Boot:** arranca desde cero, como encender el dispositivo.
- **Snapshot:** estado guardado del AVD que puede restaurarse.

Si el emulador queda en un estado raro, probar un **Cold Boot**; si persiste, limpiar datos.

## 18. Wipe Data

Restablece los datos del AVD (lo deja “limpio”). Útil si una app dejó el emulador en un estado irrecuperable, para repetir una prueba desde cero o si datos persistentes interfieren. **Elimina todo lo guardado en ese AVD**: no usarlo como primera reacción; primero identificar si el problema está en la app, en el build o en el dispositivo virtual.

## 19. Controles del emulador

Rotar el dispositivo, cambiar ubicación GPS y reproducir rutas, simular batería, simular llamadas y SMS, capturas de pantalla, condiciones de red, cámara/micrófono/sensores y múltiples displays. El emulador es una **herramienta de prueba**, no solo “una pantalla de celular” (útil, por ejemplo, para probar rotación y ciclo de vida, ver archivo 06).

## 20. `localhost` en el emulador

Dentro del emulador, **`localhost` es el propio dispositivo virtual**, no la computadora. Si un backend corre en la PC y funciona en el navegador pero la app no se conecta a `localhost`, no asumir que falló Retrofit/Ktor/Volley: revisar primero la topología de red del emulador (existen direcciones especiales para llegar al host; consultar la documentación del emulador).

## 21. Emulador vs dispositivo físico

| | Emulador | Dispositivo físico |
| --- | --- | --- |
| Disponibilidad | Repetible y configurable | Requiere el equipo |
| Versiones de Android | Fácil tener varios AVDs | Limitado a los equipos disponibles |
| Sensores / hardware | Simulación con límites | Comportamiento real |
| Rendimiento | Depende de la PC | Representa mejor el dispositivo real |
| Uso | Pruebas rápidas | Validación final y hardware real |

Para un dispositivo físico hay que habilitar las **opciones de desarrollador** y la **depuración** (USB o Wi-Fi).

## 22. Problemas frecuentes de la primera semana

| Problema | Qué revisar |
| --- | --- |
| “No encuentro el archivo de la consigna” | Estás en Android View → cambiar a Project View |
| “Agregué una dependencia y sigue en rojo” | Archivo Gradle correcto, sintaxis válida, sincronización terminada |
| “Run deshabilitado / no hay dispositivo” | Configuración de ejecución, módulo que compile, AVD encendido o equipo conectado, sync/indexado terminado |
| “El emulador no arranca” | Espacio en disco, virtualización, system image, actualización del emulador, configuración gráfica, Cold Boot o recrear el AVD |
| “La app se cierra” | **Logcat** antes de reinstalar nada; si hay una excepción de tu código, el problema está en la app |
| “Todo en rojo al abrir el proyecto” | Sync incompleta, dependencias no descargadas, versión incompatible de Gradle/plugin/JDK o error real; esperar y revisar Build/Sync |

## 23. Mini recorrido práctico sugerido

1. Crear un proyecto sencillo.
2. Alternar entre Android View y Project View.
3. Localizar `AndroidManifest.xml`.
4. Localizar el código principal.
5. Localizar `res/`.
6. Abrir el Gradle del módulo `app`.
7. Abrir SDK Manager (sin modificar nada innecesario).
8. Abrir Device Manager.
9. Crear un AVD con la versión de la cátedra.
10. Iniciarlo.
11. Seleccionarlo como destino.
12. Ejecutar con Run.
13. Encontrar los mensajes de la app en Logcat.
14. Poner un breakpoint y ejecutar con Debug.
15. Rotar el emulador y observar qué pasa con la interfaz.

## 24. Checklist antes de pedir ayuda

- ¿El error aparece al sincronizar, compilar, instalar o ejecutar?
- ¿Qué mensaje exacto muestra Build o Logcat?
- ¿Qué archivo y línea señala el IDE?
- ¿El AVD inicia solo desde Device Manager?
- ¿Falla también en otro AVD o dispositivo?
- ¿Empezó después de cambiar Gradle o dependencias?
- ¿Hay espacio en disco y memoria?
- ¿Qué nivel de API usa el AVD y cuál el proyecto?

## 25. Buenas prácticas

1. **No cambiar diez cosas a la vez**: una variable por vez.
2. **Leer el error completo**: la primera línea no siempre tiene la causa.
3. **Usar control de versiones (Git)** para volver a un estado conocido.
4. **No copiar archivos Gradle sin saber de qué versión vienen.**
5. **Separar error de código de error de entorno**: Logcat, Build y Device Manager responden preguntas distintas.
6. **Probar en más de una configuración.**
7. **Nombres claros para los AVDs** (p. ej., `Pixel_API35_Play`, no `test2`).

## 26. Glosario mínimo

| Término | Definición |
| --- | --- |
| ADB | *Android Debug Bridge*: comunicación entre la computadora y dispositivos/emuladores |
| APK | Paquete instalable de una app Android |
| API level | Número que identifica un nivel de APIs de la plataforma |
| AVD | Configuración de un dispositivo virtual |
| Build | Compilación y empaquetado del proyecto |
| Breakpoint | Punto donde el depurador pausa la ejecución |
| Gradle | Sistema de automatización de build |
| IDE | Entorno de desarrollo integrado |
| Logcat | Flujo de mensajes/logs de Android y de las apps |
| `minSdk` | Nivel mínimo de Android que la app declara soportar |
| SDK | Herramientas y APIs para desarrollar sobre una plataforma |
| System image | Imagen de Android que ejecuta un AVD |
| `targetSdk` | Nivel de API para el que la app declara estar preparada respecto de comportamientos de la plataforma |

## 27. Resumen de supervivencia (10 ideas)

1. Android Studio es el IDE; el AVD es el dispositivo virtual.
2. La vista Android simplifica, pero no muestra la estructura física real.
3. `AndroidManifest.xml`, `src/main`, `res/` y Gradle son las zonas clave.
4. Gradle Sync no es ejecutar la app.
5. Para ejecutar hace falta un dispositivo físico o un AVD.
6. Los AVDs se administran desde Device Manager.
7. La *system image* define, entre otras cosas, la versión de Android del AVD.
8. Emulador muy lento → revisar aceleración/virtualización y recursos de la PC.
9. Si la app se cierra, mirar Logcat antes de tocar todo el proyecto.
10. Buscar archivos, ir a declaraciones y usar acciones rápidas: navegar bien es parte de programar bien.

## Fuentes oficiales

- https://developer.android.com/studio/intro
- https://developer.android.com/studio/intro/user-interface
- https://developer.android.com/studio/projects
- https://developer.android.com/studio/run/managing-avds
- https://developer.android.com/studio/run
- https://developer.android.com/studio/run/emulator-acceleration
- https://developer.android.com/studio/run/emulator-snapshots
- https://developer.android.com/studio/intro/update
- https://developer.android.com/studio/intro/keyboard-shortcuts
- https://developer.android.com/studio/write/lint
