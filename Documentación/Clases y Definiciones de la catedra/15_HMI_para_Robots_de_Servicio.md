# Interfaces HMI para robots de servicio: diseño centrado en personas no expertas

> Fuente: *hmi_robots_servicio.pdf* – FAIN, Depto. Tecnología Informática (39 diapositivas; pie “Arquitectura de Aplicaciones”). Los diagramas se transcriben en texto.
>
> Complementa `14_Robotica_de_Servicio_HRI.md` (fundamentos técnicos) y aplica directamente al TP (`16_TP_HMI_Robots_Unitree.md`).

## Resultados de aprendizaje

1. Caracterizar una HMI en un sistema robótico de servicio.
2. Identificar necesidades y limitaciones de personas sin formación en robótica.
3. Traducir tareas, riesgos y grados de autonomía en decisiones de interacción.
4. Diseñar estados, mensajes, controles y mecanismos de recuperación comprensibles.
5. Evaluar usabilidad, accesibilidad, seguridad y confianza con evidencia.

> **Idea central:** una HMI exitosa permite completar tareas de forma **predecible y segura** sin exigir que el usuario entienda la arquitectura interna del robot.

## ¿Qué es una HMI en robótica de servicio?

El conjunto de medios por los que una persona **expresa objetivos, comprende el estado del robot, recibe resultados e interviene** cuando hace falta.

- Incluye pantallas, botones físicos, luces, sonido, voz y **señales del propio movimiento**.
- Media entre la **intención humana** y las **capacidades reales** de percepción, planificación y actuación.
- No se limita a la pantalla: **espacio, distancia, velocidad y comportamiento también comunican**.
- Su eficacia depende del **contexto físico y social**.

*HRI: Human–Robot Interaction; HMI: Human–Machine Interface.*

## Escenarios de robots de servicio

| Escenario | Tarea habitual | Condición de interacción |
| --- | --- | --- |
| Hospital | Transportar insumos | Prioridades, circulación compartida |
| Hotel | Entregar pedidos | Huéspedes ocasionales |
| Biblioteca | Orientar visitantes | Preguntas abiertas, ruido |
| Hogar | Asistencia cotidiana | Diversidad funcional y rutinas |
| Comercio | Inventario o atención | Operación bajo interrupciones |

No existe un único modo de interacción válido para todos los robots.

## ¿Por qué diseñar para no expertos?

- No necesariamente conocen términos como navegación, localización, mapa o misión.
- Pueden interactuar por primera vez, con poco tiempo o bajo estrés.
- Construyen su **modelo mental a partir de señales visibles**, no de documentación.
- Expresan objetivos como **resultados** (“Llevá esto a recepción”), no como comandos de bajo nivel.
- Una buena interfaz reduce aprendizaje, errores y dependencia de personal especializado.

> **No experto no significa incapaz:** el diseño debe respetar agencia, diversidad y la posibilidad de profundizar.

## Modelo de interacción

```
Persona (objetivo y decisión) ──intención──► HMI (controles y feedback) ──► Robot (percepción y acción)
           ◄──────────────── estado ─────────────
                         Entorno físico y social
```

La calidad depende tanto de la representación digital como de la circulación, el ruido, la iluminación y la presencia de terceros.

## Diseño centrado en las personas (ISO 9241-210:2019)

- Comprender explícitamente usuarios, tareas y contexto.
- Involucrar usuarios representativos durante todo el proceso.
- Definir **requisitos observables** antes de elegir controles o tecnologías.
- Construir y **evaluar iterativamente** con participantes reales.
- Articular diseño, robótica, ergonomía, accesibilidad y seguridad.

### Investigación del contexto de uso

1. Observar recorridos, tareas, interrupciones, restricciones y actores.
2. Entrevistar usuarios y responsables, **sin reemplazar la observación por opiniones**.
3. Identificar condiciones críticas: ruido, guantes, movilidad, iluminación, conectividad.
4. Registrar escenarios **frecuentes, excepcionales y de falla**.
5. Priorizar necesidades por **impacto y riesgo**.

> Ejemplo: en un hospital la interacción puede hacerse con una mano ocupada y sin tiempo para leer instrucciones largas.

### Personas, tareas y escenarios

| Actor | Necesidad | Implicación para la HMI |
| --- | --- | --- |
| Operador eventual | Enviar una entrega | Flujo guiado, mínimo de pasos |
| Destinatario | Recibir el objeto | Aviso inequívoco y confirmación |
| Supervisor | Resolver incidencias | Diagnóstico y **permisos separados** |
| Transeúnte | Compartir el espacio | **Intención legible del movimiento** |

Cada escenario se describe con: inicio, objetivo, restricciones, decisión crítica, resultado y recuperación.

## Requisitos medibles, no preferencias vagas

| Formulación débil | Requisito verificable |
| --- | --- |
| “Debe ser intuitivo” | Usuarios primerizos completan la entrega sin ayuda en una prueba definida |
| “Debe ser rápido” | Medir el tiempo desde la elección del destino hasta la confirmación |
| “Debe ser seguro” | La orden de detener y su resultado se reconocen y validan en escenarios de riesgo |
| “Debe informar bien” | Los usuarios identifican el estado y la próxima acción en cada etapa |

Los umbrales se definen según contexto y análisis de riesgo, **no con cifras arbitrarias**.

## Modelo mental y vocabulario

- Usar conceptos del **dominio del usuario**: “Destino”, “Entrega”, “Volver a base”.
- Ocultar mapas, coordenadas, nodos o planificación, salvo en interfaces técnicas.
- **Siempre el mismo término** para la misma acción o estado.
- Evitar metáforas que prometan capacidades que el robot no tiene.
- Comprobar con pruebas qué cree la persona que pasará al activar un control.

> Preferir “No puedo llegar a la habitación 204: pasillo bloqueado” a “Navigation planner aborted”.

## De la intención a la ejecución

```
Elegir objetivo → Revisar parámetros → Confirmar → Supervisar
                                                    └─ Incidencia: resolver o cancelar
```

La HMI comunica el **objetivo solicitado**, la **aceptación efectiva** por el sistema y el **resultado**: **pulsar un botón no equivale a que la tarea se haya realizado**.

## Autonomía y reparto del control

| Modo | Rol humano | Decisión de HMI |
| --- | --- | --- |
| Manual / teleoperado | Control continuo | Feedback de latencia y límites |
| Supervisado | Asigna metas e interviene | Estado, pausas y excepciones |
| Autónomo acotado | Define objetivo y restricciones | Alcance y límites explícitos |

El nivel de autonomía debe corresponder a la **capacidad demostrada**, el riesgo y las expectativas; cambiar de modo exige una **transición entendible**.

## Jerarquía de información

1. **Primero:** estado actual y si hay que actuar.
2. **Segundo:** tarea en curso, destino y siguiente paso.
3. **Tercero:** progreso estimado, con la **incertidumbre explícita**.
4. **Cuarto:** detalles técnicos en una vista secundaria para personal autorizado.

> La información crítica y la acción inmediata deben reconocerse **sin explorar menús**.

## Estados inequívocos (ejemplo de entrega)

```
Disponible → Preparando → En camino → Esperando retiro
                  └──────────┴── Pausado / requiere ayuda
```

Cada estado especifica: **significado, texto visible, señal redundante, acciones permitidas, condición de salida y manejo de fallas**. Evitar estados genéricos como “Procesando…” cuando la demora importa.

> Encaja con el modelado de estado de la materia: una `sealed interface` con un caso por estado y un `when` exhaustivo (archivos 07 y 08).

## Feedback: intención, progreso y resultado

- Confirmar **inmediatamente** la recepción de la orden.
- Distinguir “solicitud recibida”, “misión iniciada”, “en curso” y “completada”.
- Mostrar cambios relevantes; no notificar sin consecuencia práctica.
- Si el tiempo es incierto, informar **etapa o causa**, no un **porcentaje inventado**.
- Al cerrar, indicar el resultado y qué debe hacer la persona.

> “Entrega confirmada. Camino a recepción.” Si se detiene: “Paso bloqueado. Estoy esperando que se despeje.”

## Controles y reversibilidad

- Priorizar opciones por **frecuencia y riesgo**, con etiquetas de acción explícitas.
- **Pausar, cancelar misión y detener movimiento no son sinónimos.**
- Ofrecer deshacer o corrección cuando sea física y operacionalmente viable.
- Confirmar las acciones de **alto impacto**; evitar confirmaciones repetitivas para acciones inocuas.
- **Un diálogo gráfico no puede sustituir una función de seguridad física requerida.** Las paradas de seguridad se diseñan y validan en la arquitectura del sistema, no solo en la interfaz.

## Diez criterios prácticos de diseño

1. Visibilidad del estado y de la próxima acción.
2. Correspondencia con el lenguaje, objetivos y entorno reales.
3. Consistencia entre pantallas, señalética y comportamiento.
4. Control humano proporcional a la responsabilidad asumida.
5. Prevención de errores con restricciones y verificaciones anticipadas.
6. Recuperación de errores con causas comprensibles y alternativas.
7. Reconocimiento antes que memoria: opciones visibles y contexto conservado.
8. Información gradual: lo básico para todos, el detalle técnico a demanda.
9. Accesibilidad multimodal y tolerancia a condiciones reales.
10. Ayuda contextual y aprendizaje progresivo, sin depender de manuales.

*Síntesis aplicada de principios de interacción, ergonomía y HRI; no es una norma.* Se evalúan en **tareas completas**, no en capturas estáticas.

## Mensajes de error

| Deficiente | Útil |
| --- | --- |
| “Error 17” | “No encuentro una ruta libre a recepción” |
| “Misión fallida” | “No se pudo entregar: el compartimento sigue cerrado” |
| “Timeout” | “No recibí respuesta. Verificá la conexión y reintentá” |

Un error útil explica **qué pasó, qué implica y qué acción segura hay disponible**. **Nunca atribuir al usuario una causa no verificada.**

## Prevención de errores y restricciones

- Mostrar solo destinos y acciones **disponibles en el contexto actual**.
- Distinguir controles **activos e inactivos, y por qué** están inactivos.
- Validar carga, puerta, permisos y destino **antes** de iniciar.
- Mostrar un **resumen** cuando la orden tiene consecuencias físicas relevantes.
- Evitar valores por defecto peligrosos o conservar silenciosamente opciones de otra persona.

> Antes de iniciar: “Destino: farmacia / compartimento cerrado / ruta habilitada. ¿Iniciar entrega?”

## Accesibilidad y uso multimodal

- **No depender solo del color** para estado, éxito o riesgo.
- Combinar texto, ícono, audio o señal física cuando el contexto lo justifique.
- Contraste, tamaño legible, zonas táctiles adecuadas y tiempo de lectura suficiente.
- Prever guantes y limitaciones motoras, auditivas, visuales o cognitivas.
- Alternativas cuando la voz falla (ruido, privacidad, reconocimiento incorrecto).

Referencia: **WCAG 2.2**, adaptada a pantallas y dispositivos físicos.

## Comunicación espacial del robot

- Hacer reconocibles **inicio, dirección prevista, espera y giro**.
- Evitar aceleraciones o aproximaciones que sorprendan.
- Señalizar la solicitud de paso **sin presuponer que todos miran una pantalla**.
- Mantener distancias adecuadas al entorno y a los usuarios.
- Coordinar las señales con el movimiento real: **una señal contradictoria erosiona la confianza**.

## Voz, pantalla y controles físicos

| Canal | Fortaleza | Limitación |
| --- | --- | --- |
| Pantalla táctil | Opciones visibles y revisión | Atención visual; guantes |
| Voz | Manos libres | Ruido, privacidad, ambigüedad |
| Botón físico | Acción local reconocible | Poco ancho semántico |
| Luces y sonido | Estado a distancia | Requieren códigos claros |

La redundancia da robustez cuando los canales **se complementan**, no cuando dan mensajes discordantes.

## Confianza calibrada y transparencia

- Comunicar las capacidades **comprobadas** y en qué condiciones no puede actuar.
- No simular comprensión, certeza o intención humana que el sistema no tiene.
- Explicar decisiones que afectan la tarea o piden intervención.
- Evitar tanto la **sobreconfianza** como la necesidad de **vigilar constantemente** al robot.
- Registrar y mostrar diferencias entre **objetivo solicitado, decisión tomada y resultado**.

## La seguridad atraviesa la interacción

- Identificar peligros a partir del contexto, las personas expuestas y el comportamiento físico.
- Definir límites operativos, supervisión, **transición a estado seguro** y recuperación.
- **Distinguir la información de la HMI de las funciones de seguridad** implementadas y verificadas.
- Probar fallas de sensores, obstáculos, cortes de conectividad y reinicios.
- Documentar qué incidentes requieren personal entrenado.

Referencia: **ISO 13482:2014** (robots de cuidado personal, dentro de su alcance); evaluar normativa específica según aplicación.

### Pausa, cancelación y parada: conceptos distintos

| Acción | Propósito | Cuidado de HMI |
| --- | --- | --- |
| **Pausa** | Suspender la tarea ordinaria | Mostrar que se puede reanudar |
| **Cancelar** | Finalizar la misión solicitada | Aclarar el efecto sobre la carga y la ruta |
| **Parada de seguridad** | Reducir un riesgo definido | Acceso y arquitectura validados |

> Un botón de software que diga “Emergencia” **no garantiza** por sí solo prestaciones de seguridad: dependen de la evaluación de riesgos y de una implementación verificable.

## Gestión de excepciones (ejemplo)

```
Ruta bloqueada → El robot se detiene y lo comunica → Replanifica si es seguro
                                                    └─ Si persiste: pedir ayuda o cancelar
```

El flujo debe explicitar: **condición observada, comportamiento actual del robot, alternativas y responsabilidad de cada actor**.

## Roles, permisos y trazabilidad

- Diferenciar destinatarios, operadores habituales, supervisores y técnicos.
- Limitar la configuración de mapas, velocidades, zonas y permisos a **personal autorizado**.
- **Registrar** órdenes, confirmaciones, intervenciones y desenlaces.
- Evitar exponer datos personales, rutas sensibles o audio.
- Diseñar cierre de sesión y cambio de usuario si el robot es compartido.

> Una interfaz pública simple **no implica** ausencia de autorización y auditoría.

## Caso integrador: robot de entregas internas

Personal de un edificio pide transportar un paquete de recepción a una oficina.

- **Operador no experto:** elige destino e inicia.
- **Robot:** comprueba disponibilidad, compartimento y condiciones.
- **Destinatario:** recibe la notificación y confirma el retiro.
- **Supervisor:** atiende **solo** las incidencias que el robot no puede resolver.

**Objetivo de diseño:** completar una entrega típica con información mínima, control explícito y recuperación segura ante interrupciones.

**Pantalla “inicio de entrega”** (arquitectura informativa, no identidad gráfica): título *Nueva entrega*, indicador *Robot disponible*, datos a verificar (*Destino: Oficina 204*, *Carga: compartimento cerrado*), acción secundaria *Cambiar destino* y acción primaria *Iniciar entrega*.

**Pantalla “misión en curso”:** *En camino a Oficina 204*, *Etapa: atravesando pasillo B. No necesitás intervenir.*, y acciones *Pausar misión* / *Cancelar misión*. Debe corresponder al estado real y dar acceso diferenciado a pausa, cancelación y seguridad física.

### Comparación de dos diseños

| Deficiente | Preferible |
| --- | --- |
| “Execute mission ID 481” | “Entregar en Oficina 204” |
| Spinner indefinido | “En camino; buscando paso libre” |
| “Abort / Reset / Override” | “Cancelar entrega / Solicitar ayuda” |
| Estado solo en verde/rojo | Texto, ícono y señal complementaria |
| Error genérico | Causa observable y próxima acción |

Un diseño es mejor cuando su desempeño se **confirma en tareas, perfiles y entornos representativos**.

## Prototipado y validación por etapas

1. **Bocetos y flujos de tarea:** validar vocabulario y decisiones.
2. **Prototipo interactivo:** navegación, estados y mensajes.
3. **Simulación robótica:** ensayar excepciones **sin exponer a riesgo físico**.
4. **Pruebas controladas con robot:** contrastar señales con el movimiento real.
5. **Piloto en contexto:** uso sostenido, incidentes y pedidos de ayuda.

> Una interfaz que funciona en pantalla puede fallar cuando se agregan movimiento, ruido, obstáculos y personas.

## Métricas de usabilidad y desempeño

| Dimensión | Indicador orientativo |
| --- | --- |
| Eficacia | % de tareas completadas correctamente |
| Eficiencia | Tiempo, pasos, intervenciones y reintentos |
| Comprensión | Identificación del estado y la siguiente acción |
| Errores | Frecuencia, severidad y tiempo de recuperación |
| Experiencia | **SUS** u otra escala, más entrevistas |
| Seguridad | Incidentes, casi incidentes y respuesta a excepciones |

Complementar autoinformes con **observación**; **satisfacción no equivale a seguridad**.

## Protocolo breve de prueba con no expertos

1. Reclutar perfiles representativos y describir objetivos **sin enseñar la solución**.
2. Pedir que soliciten una entrega y determinen el estado actual del robot.
3. Introducir un destino no disponible y observar cómo lo interpretan y corrigen.
4. Simular una interrupción controlada y registrar decisiones y ayuda requerida.
5. Entrevistar al final sobre expectativas, incertidumbre y confianza.

Definir consentimiento, privacidad y protección de participantes; los ensayos de riesgo se hacen con salvaguardas.

## Checklist antes del despliegue

- ¿Se entiende qué hará el robot **antes** de confirmar una orden?
- ¿Las señales reflejan **estados reales**, no inferencias optimistas?
- ¿El usuario sabe qué hacer ante cada excepción relevante?
- ¿Los controles de operación **no se confunden** con funciones de seguridad?
- ¿Funciona con la iluminación, el ruido y la diversidad previstos?
- ¿Las pruebas incluyen personas primerizas, fallas y operación en contexto?

## Conclusiones

- Diseñar para no expertos = traducir objetivos humanos en **interacciones verificables**.
- Estado, control, recuperación y comunicación espacial forman **un único sistema de interacción**.
- La automatización debe hacer explícitos sus límites y mantener **confianza calibrada**.
- Accesibilidad y seguridad se integran **desde el análisis del contexto**, no al final.
- La calidad se demuestra con usuarios, tareas reales y métricas reproducibles.

> **Una buena HMI no exige conocer la robótica: permite comprender, decidir y actuar con seguridad.**

## Bibliografía

- ISO 9241-210:2019. *Human-centred design for interactive systems.*
- ISO 9241-110:2020. *Interaction principles.*
- ISO 13482:2014. *Safety requirements for personal care robots* (según alcance).
- W3C. *WCAG 2.2.*
- Goodrich, M. A. y Schultz, A. C. (2007). *Human–Robot Interaction: A Survey.*
- Nielsen, J. (1994). *Usability Engineering.*
- Kraus et al. (2022). *The trustworthy and acceptable HRI checklist (TA-HRI).*
- NIST. *Human-Centered Design.*
