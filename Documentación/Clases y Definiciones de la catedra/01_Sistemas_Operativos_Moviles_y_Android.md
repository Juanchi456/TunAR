# Sistemas Operativos Móviles y Plataformas – Android

> Fuente: *SistemaOperativoAndroid.pptx* (Carrera de Desarrollo de Software). Varias diapositivas eran solo gráficos de participación de mercado; se resumen en texto.

## Agenda

- Sistema operativo móvil.
- Diferencias con un SO de escritorio.
- Sistemas operativos más allá de iOS y Android.
- Android como SO.
- Impacto del SO en los dispositivos móviles.

## Historia de Android

- **Andy Rubin**, que trabajaba en Apple, era fanático de los robots; sus compañeros lo apodaban “Android”.
- En **2003** Rich Miner, Nick Sears, Chris White y Andy Rubin fundan **Android Inc.**
- **Objetivo original:** un SO avanzado para **cámaras digitales**; rápidamente el foco pasó a los teléfonos móviles.
- **Julio de 2005:** **Google compra Android Inc.** Rubin y su equipo se suman a Google. El proyecto se mantuvo en secreto un tiempo.
- La visión de Google: competir con los grandes del momento (**Nokia/Symbian, BlackBerry**) con un **SO abierto y flexible**.
- Las diapositivas de *market share* 2004–2012 muestran el dominio inicial de Symbian/Nokia y el ascenso de Android desde 2010–2011.

### El mercado actual (según la presentación)

- En 2021 Android tenía el **83,32 %** del mercado de SO móviles.
- El principal fabricante era **Samsung** (35,3 %).
- En 2022 la base de usuarios de Android alcanzó **3.100 millones**.
- A julio de 2022: Android 11 con 29,63 % y Android 12 con 20,68 % de participación entre versiones.
- Android es el SO móvil más usado del mundo y corre en: teléfonos, **tablets**, **Smart TVs** (Android TV / Google TV), **autos** (Android Auto), **wearables/IoT** (Wear OS) y dispositivos industriales.

### Nombres de versiones

- Las versiones llevaban **nombres de postres en orden alfabético**: Cupcake (1.5), Donut, Eclair, Froyo, Gingerbread, … Oreo, Pie.
- **Desde Android 10 (2019)** se eliminan oficialmente los nombres de postres y se usa numeración directa.

## ¿Qué es un sistema operativo móvil?

Software base que **gestiona el hardware y los recursos** de un dispositivo móvil (smartphone, tablet, smartwatch), permitiendo la interacción del usuario mediante una **interfaz táctil** e interpretando las instrucciones de las aplicaciones.

Está diseñado con **restricciones de energía, tamaño, conectividad y seguridad**; su prioridad es la **usabilidad en movimiento**, con fuerte orientación a la **gestión eficiente de recursos**.

### SO móvil vs SO de escritorio

| Característica | SO Móvil | SO Escritorio |
| --- | --- | --- |
| Multitarea | Limitada, basada en estados | Completa y paralela |
| Distribución de aplicaciones | Cerrada, vía stores oficiales | Abierta / mixta (MS Store) |
| Actualizaciones del SO | Controladas por el fabricante del HW / operador | Controladas por el administrador o usuario |
| Acceso al FS del sistema | Limitado para el usuario promedio | De fácil acceso |
| Acceso a sensores | Nativo y fácil por API | Requiere drivers e interfaces especiales |
| Gestión de energía | Altamente eficiente | Optimizada |
| Seguridad | Sandbox y permisos granulares | Menor aislamiento a nivel aplicación |

## Arquitectura de Android (en capas)

De abajo hacia arriba (diagrama clásico de la plataforma):

1. **Linux Kernel**
2. **HAL** (Hardware Abstraction Layer)
3. **Librerías nativas C/C++** y **Android Runtime (ART)**
4. **Application Framework** (Java/Kotlin API Framework)
5. **Aplicaciones** (del sistema y de usuario)

### 1. Linux Kernel

- Base del sistema operativo.
- Administra recursos de hardware: **memoria, procesos, red, energía**.
- Incluye **controladores** (drivers) para dispositivos específicos: Wi-Fi, cámara, audio, etc.
- El **Android Kernel** es el núcleo de Android, **basado en Linux**; maneja directamente el hardware y actúa como puente entre las aplicaciones y los componentes físicos.
- Optimizado para **ARM y ARM64** (la presentación indica “mandatorio desde Android 5.0”, versión en la que se incorporó el soporte de 64 bits).
- Soporte optimizado para batería.
- **Cada fabricante optimiza el kernel** según los requerimientos de su hardware.
- Aunque esté basado en Linux, está **profundamente modificado** para las exigencias de los móviles.

### 2. HAL – Hardware Abstraction Layer

- Cada componente de hardware (cámara, GPS, Bluetooth, etc.) tiene un **módulo HAL**.
- Los módulos son **librerías compartidas `.so` (Shared Objects)** escritas en **C/C++**.
- Android llama a estas librerías para acceder al hardware.

**Ejemplo: una app usa la cámara**

1. La app llama a la API del framework (`CameraManager`).
2. El framework llama al módulo HAL de la cámara.
3. El HAL interactúa con el driver del kernel.
4. El kernel se comunica con el hardware real.

Aunque un desarrollador de apps no programa HALs, entender su existencia sirve para:

- Comprender limitaciones de hardware.
- Saber cómo funcionan dispositivos personalizados.
- Explorar desarrollo de bajo nivel (NDK, firmware, custom ROMs).

Para apps críticas en rendimiento (p. ej., Netflix o juegos como *Diablo Immortal*) se usa el **NDK (Native Development Kit)**, que mejora sustancialmente el rendimiento al permitir un acceso más directo al hardware.

### 3. Librerías

Una **librería** es un conjunto de funciones, clases o recursos reutilizables que pueden usar el SO, los desarrolladores u otras librerías.

**Librerías nativas / del sistema** (incluidas en Android, fundamentales para las apps):

- `android.os` – procesos, hilos, servicios.
- `android.view` – construcción de interfaces.
- `android.content` – acceso a recursos y contexto.
- `android.media`, `android.bluetooth`, etc.

**Librerías de terceros** (se agregan vía **Gradle**):

- **Retrofit / OkHttp** – comunicación HTTP.
- **Glide / Picasso** – carga de imágenes.
- **Room / Realm** – persistencia de datos.
- **Jetpack (AndroidX)** – conjunto moderno de componentes de arquitectura, UI, navegación, ciclo de vida, etc.

Se ubican en `\lib\` dentro del propio proyecto. Por seguridad, una app solo puede acceder a librerías del sistema o integradas en ella.

> Metáfora de la clase: las librerías son los **bloques Lego** del sistema; algunas vienen con la caja y otras las agregás vos, pero todas permiten construir sin reinventar la rueda.

### 4. Application Framework

Capa intermedia que provee un conjunto de **servicios, clases y componentes de alto nivel**. Componentes principales:

- **Activity Manager** – ciclo de vida de las actividades.
- **Window Manager** – ventanas.
- **View System** – componentes visuales.
- **Content Providers** – compartir datos entre apps.
- **Location Manager** – ubicación.
- **Telephony Manager** – telefonía.
- (También: Package Manager, Notification Manager, Resource Manager.)

## Seguridad en Android

- **Aislamiento de aplicaciones (sandboxing).**
- **Sistema de permisos** (Permission System).
- **SELinux** (Security-Enhanced Linux).
- **Verified Boot** (verificación de integridad del arranque).
- **Google Play Protect**: analiza apps en tiempo real.
- **Cifrado de almacenamiento**: FDE (*Full Disk Encryption*) y FBE (*File-Based Encryption*).
- **Control de ejecución**: App Signing + APK verificado.
- **Seguridad en la comunicación**: TLS/HTTPS.

## Otros sistemas operativos

### iOS

- Desarrollado por **Apple Inc.**
- Basado en **Darwin** y el kernel **XNU**.
- **Cerrado** y controlado por Apple.
- Lenguajes principales: **Swift** y **Objective-C**.

Ejemplo “Hola Mundo” en Objective-C:

```objc
#import "ViewController.h"

@interface ViewController ()
@end

@implementation ViewController

- (void)viewDidLoad {
    [super viewDidLoad];

    UILabel *label = [[UILabel alloc] initWithFrame:CGRectMake(50, 200, 220, 40)];
    label.text = @"Hola Mundo";
    label.textAlignment = NSTextAlignmentCenter;
    [self.view addSubview:label];
}

@end
```

### HarmonyOS

- Desarrollado por **Huawei** desde **2019**.
- Diseñado para móviles, tablets, smart TVs e IoT.
- Reemplazo de Android tras las **restricciones de EE. UU.**
- Usa elementos de **AOSP** en móviles.
- Basado en un **microkernel** con enfoque **distribuido (multi-device)**.

## Lenguajes de programación mobile

| Lenguaje | Uso |
| --- | --- |
| **Kotlin** | Lenguaje oficial recomendado por Google |
| **Java** | Todavía muy usado, aunque va siendo reemplazado por Kotlin |
| **Dart** | Usado con **Flutter** (multiplataforma) |
| **C++** | Partes nativas de alto rendimiento (NDK) |
| **JavaScript / TypeScript** | Frameworks como **React Native** |
