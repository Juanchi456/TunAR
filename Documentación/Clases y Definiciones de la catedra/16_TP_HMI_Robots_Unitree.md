# Trabajo Práctico Grupal: Interfaz HMI/HRI para robots de servicio (Unitree G1 / Go2)

> Fuente: *TP-HMI-Ottoman.pdf* – Desarrollo de Aplicaciones I, UADE, FAIN, Depto. Tecnología Informática. **Figma + APK Android con telemetría simulada.**
>
> Teoría de soporte: `14_Robotica_de_Servicio_HRI.md`, `15_HMI_para_Robots_de_Servicio.md`, `04` y `13` (diseño), `05` a `10` (implementación). Al final se agrega una tabla que relaciona cada requisito con el material de la materia.

## Consigna general

En **grupos de 3 a 5 integrantes**, elegir un **problema real** que justifique el uso de un **Unitree G1 (humanoide) o Go2 (cuadrúpedo)**. Diseñar en **Figma** una interfaz de operación y supervisión y desarrollar un **APK funcional con un robot simulado**. **No se requiere hardware físico.**

## 1. Caso de uso y plataforma

- Definir un **servicio concreto en un lugar real**: qué problema existe, cómo se resuelve hoy, quién usa el servicio y qué tarea cumple el robot.
- Incluir un **esquema del entorno o recorrido**.
- **Justificar la elección de G1 o Go2** frente a una **alternativa sin robot**.
- Investigar la versión elegida: **sensores, movilidad, autonomía y restricciones**.
- **Diferenciar las capacidades disponibles** de las que requerirían equipamiento o desarrollo adicional.

## 2. Interacción y operación

- Diseñar la **HMI para quien opera** el robot y contemplar la **HRI con las personas presentes** en el lugar.
- Identificar **roles, necesidades de información y situaciones en que debe intervenir un humano**.
- La interfaz debe permitir **supervisar misiones, intervenir mediante comandos y gestionar contingencias**.
- **No se exige joystick**: el control puede basarse en **órdenes discretas** si el caso lo justifica.

### 2.1 Telemetría

Mostrar datos dinámicos de:

- conectividad;
- batería;
- estado operativo;
- misión / progreso;
- ubicación;
- movimiento;
- alertas;
- **última actualización**.

Además, **tres variables vinculadas con el servicio** elegido.

### 2.2 Comandos

Implementar:

- **iniciar, pausar, reanudar y cancelar** misión;
- **solicitar regreso a punto seguro**;
- **solicitar detención operativa**;
- **reconocer alertas**.

Cada orden debe tener:

- **condiciones de habilitación**;
- **respuesta simulada**;
- **estado visible: pendiente, confirmada, rechazada o sin respuesta.**

> ⚠️ **Atención:** la detención desde la app es un **comando de software simulado**; **no reemplaza una parada de emergencia física**. Además, **una orden enviada no equivale a una orden ejecutada**.

## 3. Diseño en Figma

Entregar un **prototipo navegable** con:

- **mapa de navegación**;
- **componentes reutilizables**;
- **estados visuales: normal, deshabilitado, advertencia y error**.

Debe contemplar: **selección del robot, panel de supervisión, telemetría, misiones, control, alertas, historial y desconexión** (se pueden combinar vistas si la navegación sigue siendo clara).

Mostrar **un flujo completo normal y otro con una falla**.

## 4. APK y simulación

- Implementar con **Kotlin, Jetpack Compose, MVVM, ViewModel y StateFlow**.
- **La UI observa estado y envía eventos, sin acceder directamente al simulador.**
- Un **Repository** desacopla **telemetría, comandos y eventos** de su implementación simulada.
- Separar **modelos, Repository, ViewModel y componentes Compose**.
- **Persistir localmente el historial de misiones o eventos** (**Room** u otra opción justificada).
- El APK debe funcionar **sin robot, servidor ni internet**.
- El **simulador** debe:
  - actualizar batería y telemetría;
  - ejecutar misiones coherentes con sus estados;
  - emitir alertas;
  - permitir **forzar desconexiones y rechazos**.
- Documentar con **ejemplos JSON** el contrato propuesto para **telemetría, comandos y respuestas**. **No presentarlo como protocolo oficial de Unitree.**

## 5. Pruebas y seguridad

El APK debe permitir demostrar **cinco escenarios**:

1. **Misión normal:** inicio, progreso y finalización.
2. **Batería baja:** advertencia y acción disponible.
3. **Desconexión:** datos marcados como antiguos, órdenes sin confirmar y recuperación.
4. **Incidente:** obstáculo o falla que exige una decisión del operador.
5. **Escenario propio:** situación ligada al servicio elegido.

Identificar **cinco riesgos operativos o de interacción** y proponer medidas de **interfaz, lógica o procedimiento**. Considerar: **personas cercanas al robot, órdenes accidentales, pérdida de conexión y privacidad** cuando corresponda.

## 6. Entregas y defensa

### 6.1 Preentrega

Documento breve con:

- problema, entorno, actores, misión, elección del robot y **fuentes técnicas**;
- esquema del recorrido;
- telemetría y comandos;
- riesgos;
- **Figma navegable** (flujo normal y flujo con falla).

### 6.2 Entrega final

- Figma definitivo, **APK instalable** y código fuente.
- **Diagrama de arquitectura**, **Repository simulado** y ejemplos de mensajes (JSON).
- **Evidencias de los cinco escenarios** y registro breve de **decisiones y limitaciones**.
- **Video de demostración**.

---

## Anexo: relación de los requisitos con el material de la materia

*(Elaborado a partir de los demás archivos de contexto; no forma parte de la consigna original.)*

| Requisito del TP | Concepto de la materia | Dónde está |
| --- | --- | --- |
| Problema real, actores, justificación, esquema del entorno | Conceptualización, definición de usuarios, Design Thinking (Empathize/Define), contexto de uso | 04, 13, 15 |
| HMI para el operador + HRI con personas presentes | Actores (operador, supervisor, transeúnte), comunicación espacial, roles y permisos | 15 |
| Telemetría con “última actualización” | **Antigüedad de datos**: no mostrar “conectado” solo por conservar la última telemetría | 14 |
| Estados de orden: pendiente / confirmada / rechazada / sin respuesta | **Enviar ≠ aceptar ≠ ejecutar**; `sealed interface` para estados excluyentes | 14, 15, 07, 08 |
| Condiciones de habilitación de comandos | Prevención de errores: controles activos/inactivos y por qué; validación previa | 15 |
| Pausar ≠ cancelar ≠ detención | Conceptos distintos; la detención por software no es parada de emergencia | 14, 15 |
| Figma: wireframes, componentes, estados normal/deshabilitado/advertencia/error | Wireframes, mockups, prototipos; estados inequívocos; consistencia | 04, 13, 15 |
| Kotlin + Compose + MVVM + ViewModel + StateFlow | UI = f(estado), UDF, `MutableStateFlow` privado + `asStateFlow()`, `collectAsStateWithLifecycle()` | 05, 07, 08 |
| UI sin acceso directo al simulador; Repository desacoplado | Patrón Repository; gateway que permite cambiar el robot real por un simulador | 09, 14 |
| Telemetría continua desde el simulador | `Flow` desde el Repository → `stateIn` en el ViewModel | 07, 09 |
| Alertas y avisos | Estado vs evento: StateFlow para el estado, SharedFlow para avisos efímeros (lo importante queda en estado o en Room) | 07, 08 |
| Historial persistido | Room: Entity, DAO con `Flow`, transacciones, migraciones | 10 |
| Funcionar sin red | Offline-first: la UI observa la fuente local | 09 |
| Escenario de desconexión y recuperación | Errores explícitos, sin lista vacía silenciosa; ciclo de vida y muerte de proceso | 07, 06 |
| Mensajes de error | Qué pasó, qué implica y qué acción segura hay | 15 |
| Riesgos: órdenes accidentales, conexión, privacidad | Principios de diseño seguro: validación, único operador, *dead-man*, caducidad de comandos, registro con timestamps | 14, 15 |
