# Robótica de Servicio: Interfaces Humano–Robot

> Fuente: *RoboticaCompuMovil.pptx* – Desarrollo de Aplicaciones I (DAI), DETIN, FAIN. Clases 16403 / 15405, 2.º cuatrimestre, cohorte 2026. Los diagramas de las diapositivas se transcriben en texto.
>
> Base teórica del TP grupal (`16_TP_HMI_Robots_Unitree.md`). Se complementa con `15_HMI_para_Robots_de_Servicio.md` (diseño de la HMI para no expertos).

## Introducción

La robótica es un campo **interdisciplinario**: mecánica, electrónica, sistemas embebidos, control automático, IA, comunicaciones y software.

En desarrollo de aplicaciones introduce una dificultad nueva: **la app deja de trabajar solo con información digital y empieza a intervenir sobre un sistema físico** cuyo comportamiento puede afectar al entorno.

## ¿Qué es un robot?

Desde la ingeniería: un **sistema físico programable** que combina **percepción, procesamiento y actuación** para ejecutar tareas sobre su entorno con **distintos niveles de autonomía**.

- No es una app convencional: una app manipula **representaciones de información**; un robot interactúa con **variables físicas** (posición, velocidad, orientación, fuerza, temperatura, distancia).
- **Ciclo del robot** (diagrama de clasificación): Entorno físico → Sensores y percepción → Estimación y decisión → Actuadores y movimiento → **realimentación** hacia el entorno.

### Clasificación

Según **morfología, movilidad, aplicación y nivel de autonomía**: manipuladores industriales, robots móviles con ruedas, cuadrúpedos, humanoides y robots aéreos.

En el curso interesan los **robots móviles de servicio**: funciones útiles fuera de los procesos industriales clásicos (inspección, vigilancia, asistencia logística, investigación, interacción con personas, apoyo a operaciones). Ejemplos mostrados: brazos industriales, robots de asistencia personal, robots de servicio en restaurantes, robots guía.

Un robot de servicio puede ser **teleoperado, semiautónomo o autónomo**: **“robot de servicio” no implica autonomía completa**.

### Subsistemas

| Subsistema | Función | Ejemplos |
| --- | --- | --- |
| Sensores | Obtener información física | IMU, cámaras, LiDAR, encoders |
| Actuadores | Producir movimiento | Motores y articulaciones |
| Controladores | Regular el comportamiento | Control de postura y locomoción |
| Computación | Procesar datos y ejecutar algoritmos | Procesadores embebidos |
| Comunicación | Intercambiar estados y comandos | Ethernet, Wi-Fi, DDS |
| Energía | Alimentar los componentes | Batería y sistema de gestión |
| **HMI** | Facilitar la interacción humana | **Aplicación móvil**, panel web |

## Robótica móvil: conceptos fundamentales

**Sistemas de coordenadas:**

- **Global o del mundo:** posiciones en el entorno.
- **Local, solidario al robot:** magnitudes respecto de su cuerpo.
- **De sensores:** para transformar mediciones.

**Configuración en un modelo planar simplificado:**

```
q = [x  y  θ]ᵀ
```

`x`, `y`: posición sobre el plano; `θ`: orientación alrededor del eje vertical.

**Modelo cinemático idealizado** (válido bajo supuestos específicos):

```
ẋ = v·cos θ      ẏ = v·sin θ      θ̇ = ω
```

`v`: velocidad longitudinal; `ω`: velocidad angular. Sirve para entender órdenes de navegación, pero **no representa la dinámica real de un cuadrúpedo** (contactos intermitentes, equilibrio, articulaciones, estrategias de locomoción).

**Velocidades de cuerpo** (más apropiadas para una HMI de teleoperación):

```
u = [vx  vy  ωz]ᵀ
```

Avance, desplazamiento lateral y giro. La disponibilidad de cada componente depende del modo de locomoción y de la interfaz de control realmente implementada.

## Percepción y estimación de estados

Los sensores **no dan una descripción perfecta**: introducen **ruido, incertidumbre y retardos**. Hay que distinguir:

| Concepto | Significado |
| --- | --- |
| **Medición** | Dato obtenido directamente de un sensor |
| **Estimación** | Variable inferida procesando o fusionando mediciones |
| **Estado informado** | Representación publicada por el sistema robótico |
| **Estado visualizado** | Representación interpretada y presentada por la HMI |

> Ejemplo: mostrar la orientación reportada por la IMU **no garantiza** que el robot esté correctamente localizado en un mapa global.

## Autonomía, teleoperación y control compartido

- **Teleoperación:** una persona decide las acciones a través de una interfaz.
- **Navegación autónoma:** el sistema decide con objetivos y observaciones.
- **Control compartido:** el usuario fija intenciones de alto nivel y el robot conserva funciones automáticas (estabilización, evitación de obstáculos) si están disponibles.

Para el TP se propone **empezar por la supervisión del estado y la teleoperación a nivel de comportamientos o velocidades**, **sin intervenir directamente sobre motores y articulaciones**.

## Unitree como plataforma

Unitree Robotics fabrica plataformas **cuadrúpedas (Go2) y humanoides (G1)** para investigación, educación y ciertas aplicaciones comerciales, según modelo, configuración y capacidades habilitadas.

### Robots con patas

A diferencia de un vehículo con ruedas, la locomoción de un cuadrúpedo o humanoide implica **mantener el equilibrio mientras cambian los puntos de apoyo**. Pueden tener **controladores de locomoción** que gestionan internamente la coordinación de articulaciones, las fuerzas de contacto y la estabilización.

| Control de alto nivel | Control de bajo nivel |
| --- | --- |
| Solicita comportamientos o velocidades | Actúa sobre variables articulares |
| Abstrae la dinámica interna | Requiere modelos y restricciones específicas |
| **Adecuado para una HMI introductoria** | Requiere formación avanzada en control |
| Aprovecha la estabilización integrada | **Riesgo operativo considerablemente mayor** |

## SDK y herramientas

Un **SDK** provee bibliotecas, estructuras de datos, funciones y ejemplos para que una aplicación se comunique con una plataforma. La documentación de Unitree describe comunicación basada en **Cyclone DDS** e integración con **ROS 2** para ciertas familias; el SDK de Python documenta lectura de estado, control de alto nivel e interfaces de bajo nivel.

**Tres restricciones indispensables:**

1. No todas las capacidades están en todos los modelos o variantes.
2. Los servicios pueden cambiar según firmware, modo de operación y versión del SDK.
3. Que una función esté documentada o en una biblioteca **no garantiza** que funcione de inmediato en el robot del laboratorio.

## Arquitectura: ROS 2 y DDS

- **ROS 2:** herramientas y bibliotecas para sistemas robóticos **distribuidos**; las aplicaciones se componen de **nodos** que intercambian información.
- **DDS (*Data Distribution Service*):** tecnología de comunicación distribuida, usada como infraestructura de datos en ROS 2 y en algunos SDK.

| Mecanismo ROS 2 | Semántica | Ejemplo |
| --- | --- | --- |
| **Topic** | Publicación/suscripción asincrónica | Telemetría de batería o postura |
| **Service** | Solicitud y respuesta | Consultar una configuración |
| **Action** | Objetivo, realimentación y resultado | Ejecutar una tarea prolongada |

> Un “servicio” del SDK del fabricante **no tiene por qué corresponder** a un *service* de ROS 2: hay que comprobar semántica y protocolo antes de construir adaptadores.

### Arquitectura propuesta con gateway

```
[App / Pantalla de operación]  ──HTTPS──►  [Gateway de aplicación]  ──DDS / ROS 2 / SDK──►  [Robot]
 comandos, visualización y alertas          autenticación, validación,                       controladores internos,
                                            arbitraje, límites,                              sensores, actuadores
                                            temporización y registro                         y servicios robóticos
```

**Ventajas de separar la app del robot con un gateway:**

- Reduce el **acoplamiento** entre el software móvil y el SDK.
- **Concentra las reglas de seguridad.**
- Facilita **sustituir el robot real por un simulador** durante el desarrollo.
- Permite distintas interfaces (app Android, HMI web, cliente de escritorio) sin modificar los adaptadores del robot.

> Es la misma idea del **patrón Repository** de la materia (archivos 07 y 09): la UI no conoce la fuente concreta y se puede cambiar el robot real por uno simulado.

## QoS y comunicación

Las redes inalámbricas tienen latencia variable, pérdida de paquetes, fluctuaciones de ancho de banda e interrupciones, algo especialmente crítico cuando se envían **órdenes a un sistema físico**.

| Concepto | Definición |
| --- | --- |
| **Latencia** | Tiempo que tarda un mensaje entre emisor y receptor |
| **Jitter** | Variabilidad de los intervalos o retardos |
| **Disponibilidad** | Proporción del tiempo en que el servicio puede usarse |
| **Antigüedad de datos** | Tiempo transcurrido desde que se obtuvo una medición |

> En un robot, **una lectura antigua puede ser tan problemática como no recibir ninguna**. La interfaz **no debe seguir mostrando “conectado y operativo”** solo porque conserva la última telemetría.

## HMI para robots

**HMI (*Human–Machine Interface*):** conjunto de mecanismos para intercambiar información y órdenes con un sistema. Para un robot móvil debe permitir **como mínimo**:

1. Conocer el estado general del robot.
2. Identificar el estado de la comunicación.
3. Emitir órdenes permitidas.
4. Obtener confirmación del procesamiento de las órdenes.
5. Reconocer fallos o situaciones anómalas.
6. Solicitar la detención del movimiento.
7. Evitar acciones involuntarias.

> El objetivo **no** es incorporar la mayor cantidad de controles, sino una interacción **comprensible, verificable y compatible con una operación segura**.

**Posible diseño de panel introductorio** (boceto de la clase): indicadores de *Conexión: Conectado*, *Batería: 72 %*, *Modo: En reposo*, *Última telemetría: hace 0,2 s* y un control direccional (adelante, atrás, izquierda, derecha, detener) marcado como **ejemplo no operativo**. Ilustra jerarquía visual, agrupación de controles y visibilidad del estado; **no** garantiza que esas variables existan en un Unitree particular.

## Seguridad de operación y manejo de fallos

La seguridad es un **requisito transversal**: un error que en una app común produce una pantalla incorrecta, **en un robot puede producir movimiento inesperado**.

Riesgos a analizar: movimientos involuntarios, caídas, colisiones, pérdida de conectividad, **comandos duplicados**, **interacción simultánea de operadores**, agotamiento de batería y fallas de percepción.

**Normativa:** la **ISO 13482:2014** aborda requisitos de seguridad para ciertas categorías de **robots de cuidado personal**. No hay que asumir que todo robot Unitree o toda app comercial está comprendido en ella. Según la presentación, la revisión **ISO/FDIS 13482** estaba en etapa de aprobación en octubre de 2026. Las normas aplicables dependen del uso previsto, la clasificación del equipo y el contexto.

### Principios de diseño seguro

La HMI debe incorporar:

- **Validación de comandos** y rechazo de parámetros fuera de límites autorizados.
- **Un único operador con autoridad de movimiento**, salvo diseño específico de arbitraje.
- **Control mantenido (*dead-man control*)** para movimientos manuales continuos.
- **Caducidad de comandos** y vigilancia de la comunicación (*watchdog*).
- **Inhibición del movimiento cuando el estado no es verificable.**
- Información visible sobre fallos, reconexión y resultados de las órdenes.
- **Registro de eventos y comandos con marcas temporales.**

> La pérdida de conexión **no debe implicar seguir indefinidamente con la última orden de movimiento**. El comportamiento seguro ante un *timeout* debe implementarse en una capa con **autoridad efectiva sobre el movimiento** y verificarse con pruebas: **la HMI sola no puede garantizarlo** si la comunicación desapareció. Además, **una orden de parada por red no equivale a una parada de emergencia certificada**.

### Enviar, aceptar y ejecutar un comando

Si el usuario pulsa “sentarse”, hay al menos **tres hechos distintos**:

1. La **HMI emitió** una solicitud.
2. El **gateway o controlador aceptó** la solicitud.
3. El **estado del robot confirmó** que la acción se completó.

> **Aceptar una solicitud no demuestra que la acción física se haya realizado.** Una HMI rigurosa comunica qué se sabe, qué está pendiente y qué no puede verificarse.

## Dispositivos de control

La HRI (*Human–Robot Interaction*) no se limita a la interfaz gráfica: también implica **elegir los dispositivos físicos** para observar, supervisar y controlar. Es crítico en **ambientes no estructurados** (no completamente modelados ni controlados): espacios públicos con circulación impredecible, instalaciones industriales con obstáculos temporales, exteriores irregulares, inspección y mantenimiento, zonas de emergencia, edificios desconocidos o modificados.

La elección debe considerar **el sistema completo**: operador, dispositivo de entrada, interfaz, comunicación, robot y entorno físico.

### Las tres alternativas

1. **Controlador físico dedicado:** diseñado para un robot o familia; integra joysticks, botones, interruptores, indicadores y comunicación propia. Apropiado para **control manual frecuente**, identificación táctil y **robustez ambiental**.
2. **Joystick físico + smartphone:** arquitectura híbrida; el mando físico envía órdenes de movimiento y la app muestra telemetría, video, mapas, alertas y tareas. **Separa la interacción motora continua de la supervisión visual.**
3. **Smartphone con controles táctiles:** solo la app (botones virtuales, gestos, menús, controles direccionales). Adecuado para **supervisión, configuración y comandos discretos**; teleoperación solo en condiciones controladas.

> Las tres son viables; **ninguna es universalmente superior**: depende de los requisitos y de la evidencia de ensayos.

### Cuándo usar hardware específico

- **Control manual continuo:** en teleoperación hay que ajustar a la vez velocidad longitudinal, lateral y angular; los joysticks analógicos producen entradas continuas. Ofrecen centrado mecánico, resistencia y referencias táctiles, lo que permite controlar sin mirar el dispositivo. La precisión final depende de la resolución del sensor, la zona muerta, las curvas de respuesta, los filtros, la latencia y la habilidad del operador.
- **Exteriores:** sol intenso, lluvia, polvo, humedad o guantes dificultan la pantalla táctil; conviene un controlador con características ambientales verificadas. **Un joystick de consumo no es automáticamente apto para exteriores.**
- **Maniobras críticas:** cerca de personas, desniveles, obstáculos o equipos costosos, conviene usar controles físicos identificables y **mecanismos explícitos de habilitación de movimiento**.

> El controlador dedicado mejora la interacción motora, pero **no sustituye las protecciones funcionales del robot**. Un botón de detención en el control **no es necesariamente una parada de emergencia certificada**.

### Joystick + smartphone en computación móvil

Es especialmente relevante para la materia: el **teléfono** aporta procesamiento, visualización y conectividad, y el **dispositivo físico** el control de movimiento.

```
Joystick / Gamepad (ejes analógicos, botones, eventos)
     │ Bluetooth o USB
Smartphone – App HMI (interpreta entradas, video, estado, alertas, gestión de órdenes)
     │ red de datos
Gateway de control (validación, autorización y vigilancia de órdenes)
     │ SDK / protocolo robótico
Robot Unitree (controladores de locomoción y sensores)
```

- **Beneficios:** hardware comercial reutilizable, menor costo de prototipado, HMI fácil de actualizar, capacidades del teléfono (conectividad, almacenamiento, gráficos).
- **Dependencias nuevas:** enlace joystick–smartphone, SO móvil, energía, conectividad con el robot y **posibles cambios de foco o suspensión de la app** (ver ciclo de vida, archivo 06).

### Comparativa

| Criterio | Control dedicado | Joystick + smartphone | Smartphone táctil |
| --- | --- | --- | --- |
| Control analógico continuo | Generalmente favorable | Generalmente favorable | Depende del diseño |
| Realimentación táctil | Alta | Alta en el joystick | Limitada |
| Visualización de datos | Según dispositivo | Amplia | Amplia |
| Configuración y actualización | Depende del fabricante | Flexible | Flexible |
| Dependencia del SO móvil | Generalmente no | Sí | Sí |
| Sensibilidad a guantes | Según diseño | Según joystick y pantalla | Frecuentemente mayor |
| Video y mapas | Variable | Favorable | Favorable |
| Costo de prototipado | Variable | Moderado | Bajo |
| Robustez ambiental | Según certificaciones | Depende de ambos | Depende del teléfono |
| Complejidad de enlaces | Según arquitectura | Potencialmente mayor | Menos dispositivos |
| Movimiento continuo | Potencialmente alta | Potencialmente alta | Requiere validación cuidadosa |

## Carga cognitiva y conciencia situacional

La HMI debe ayudar a mantener una representación correcta del estado del robot y del entorno: **conciencia situacional** (*situation awareness*) = **percibir** los elementos relevantes, **comprender** su significado y **proyectar** su evolución inmediata. En ambientes no estructurados el operador puede tener que vigilar a la vez trayectoria, personas cercanas, obstáculos, movimiento, conectividad y alarmas.

- Una interfaz táctil para movimiento continuo obliga a alternar la atención entre el robot, la escena y los dedos sobre la pantalla.
- Un joystick físico puede reducir la demanda visual una vez aprendido.
- **No implica automáticamente menor carga total:** observar dos dispositivos, interpretar muchas alertas o memorizar combinaciones complejas también la aumenta.

| Nivel de intervención | Responsabilidad del operador | Interfaz más relevante |
| --- | --- | --- |
| Teleoperación continua | Generar órdenes frecuentes de movimiento | Joystick físico o controlador dedicado |
| Control supervisado | Indicar movimientos y verificar restricciones | Joystick + información de estado |
| Navegación por objetivos | Elegir destinos y supervisar ejecución | Pantalla con mapa, estados y **comandos discretos** |
| Ejecución autónoma de tareas | Fijar objetivos, supervisar, gestionar excepciones | **HMI de supervisión, alertas y planificación** |

### Asignación de controles

- Documentar la correspondencia entre **ejes del joystick y movimiento** del robot.
- Definir **zona muerta, saturación, límites de velocidad y funciones de transferencia**.

Función de transformación con zona muerta `d` (entrada `x` normalizada en [-1, 1]):

```
f(x) = 0                              si |x| ≤ d
f(x) = sgn(x) · (|x| − d) / (1 − d)   si d < |x| ≤ 1
```

- La **zona muerta** evita movimientos por pequeñas fluctuaciones cerca del centro; un valor excesivo dificulta los ajustes finos.
- **Pérdida de conexión del joystick:** la app debe detectarla y **dejar de generar comandos de movimiento**; el gateway y el robot deben tener **vigilancia independiente** para que el movimiento no siga indefinidamente.
- **Control mantenido:** un botón de habilitación que debe mantenerse presionado para permitir movimientos manuales; al soltarlo, se solicita la detención y se aplica la política de seguridad.
