# Fundamentos de Diseño UI/UX & CX

> Fuente: *UIUX_FUNDAMENTOS_V2U_1.pdf* – Desarrollo de Aplicaciones I (Jueves TN), FAIN, Depto. Informática. Muchas diapositivas son solo imágenes de ejemplo; se describen en texto.
>
> Complementa a `04_Diseno_de_Apps_UX_UI.md` (etapas de diseño, wireframes, mockups, prototipos, color) y a `05_Jetpack_Compose_y_Material3.md` (Material Design en Compose). Lo que ya está ahí se resume y no se repite.

## Agenda

- Interacción Humano–Computadora.
- UI/UX: principios y leyes fundamentales.
- Diseño de interfaces móviles y sus particularidades.
- La CX y el enfoque del software como producto.
- Diseño en función del contexto del usuario.

## El diseño no es opcional

El diseño es el **plano de la solución**: antes de escribir código hay que pensar cómo hacerlo de manera eficiente. **Eso es ingeniería.** Sin diseño no hay ingeniería, solo improvisación.

## Interacción Humano–Computadora (HCI)

Campo **multidisciplinario** que se centra en el diseño, la evaluación y el estudio de la interacción entre personas y sistemas computacionales, para crear interfaces **efectivas, eficientes y agradables**.

**Contraejemplo clave:** una app puede cumplir todos los requisitos funcionales y no funcionales y ser técnicamente eficiente, y aun así **fracasar** por la falta de armonía en el diseño de sus interfaces.

### La experiencia importa (datos citados en clase)

- Informe 2024: el **91 %** de los consumidores enfrentó problemas digitales frustrantes en el último año; el **50 %** se cambia a un competidor ante problemas en un servicio digital y el **55 %** abandona una compra sin completarla.
- Fintech: el **68 %** de los clientes abandona el alta en servicios financieros por experiencias de usuario frustrantes.

### Contraejemplos analizados (“¿Qué nos duele?”)

- **Cancelar Spotify Premium:** la opción está enterrada (Configuración → Opciones de suscripción → Cancelar Premium) y el proceso obliga a confirmar en múltiples ventanas emergentes que ofrecen planes alternativos y hasta un chat de retención. Es un ejemplo de fricción deliberada.
- **Checkout de Ryanair:** sin márgenes internos (*padding*), elementos que parecen cortados “por una guillotina”, carrusel cortado.
- Además: un sistema de tarjetas para aprender idiomas y apps anteriores a 2010 con mal diseño (solo imágenes).

## Diseño y prototipado

Son dos fases **complementarias**. No se trata de “dibujar la app”, sino de un proceso de **ingeniería de la usabilidad y la arquitectura de la información** que precede a la codificación.

**Prototipado:** fase de **materialización y validación** del diseño. Crea un modelo interactivo antes del desarrollo completo para probar ideas y validar la usabilidad **sin gastar tiempo ni recursos en código** que podría no funcionar.

- **Wireframes:** primeros bocetos; estructura y distribución (el esqueleto).
- **Mockups:** colores, imágenes y tipografía, pero **sin interacción**.
- **Prototipo interactivo:** simula casi idénticamente la app final; permite navegar y completar flujos.
- **LFP (*Low-Fidelity Prototype*):** bocetos rápidos en papel o diagramas de flujo para responder: ¿funciona esta navegación? ¿tiene sentido el flujo? ¿entienden los usuarios dónde tocar para lograr su objetivo?

(Detalle ampliado en el archivo 04.)

### Ciclo de diseño básico

1. **Idea / concepto.**
2. **Prototipado de baja fidelidad:** wireframes y prototipos básicos (a menudo en papel); pruebas de usuario.
3. **Diseño visual:** con la estructura validada, estética y coherencia visual (UI detallada).
4. **Prototipado de alta fidelidad:** prototipo interactivo con transiciones, animaciones y comportamientos para la validación final.
5. **Desarrollo:** con diseño y prototipo aprobados, empieza la codificación.

## Design Thinking (Stanford d.school)

Metodología reconocida de innovación **centrada en el ser humano**. Es **no lineal**: un ciclo que se repite y ajusta, no una serie rígida de pasos.

| Fase | Objetivo | Actividades / aporte técnico |
| --- | --- | --- |
| **1. Empathize** | Ponerse en el lugar del usuario: necesidades, deseos, miedos, motivaciones; dejar de lado las propias suposiciones | Investigación de usuarios, entrevistas, encuestas, análisis de datos de contexto (*shadowing*, sin juzgar) |
| **2. Define** | Destilar hallazgos en un **problema claro y accionable**. No “la app es lenta”, sino “los usuarios se frustran al subir fotos porque la carga es lenta en redes móviles” | Formular en equipo un enunciado específico pero que deje lugar a la creatividad (personas, objetivos, desafíos, *pain points*) |
| **3. Ideate** | Generar la mayor cantidad de soluciones sin juzgar viabilidad de inmediato (“ideas locas, muy locas”) | Brainstorming; aportar la perspectiva técnica y evaluar viabilidad |
| **4. Prototype** | Representaciones tangibles y baratas de las mejores ideas (papel, wireframe, simulación); **validación rápida, no perfección** | Entender flujos con producto/cliente; prototipos funcionales rápidos para probar lógica de backend o conectividad |
| **5. Test** | Probar con **usuarios reales**; la retroalimentación puede llevar a volver a Empatizar o Definir | Analizar resultados basados en datos, identificar puntos de fricción, integrar hallazgos |

## UI y UX

La fase de diseño conceptualiza la app antes de escribir una línea de código. Se divide en:

- **UI (*User Interface*):** estética e interacción **visual**.
- **UX (*User Experience*):** **lógica y usabilidad**.

### Evolución del concepto de UX

- **Años 80 (visión ingenieril):** eficiencia, efectividad, seguridad, utilidad, aprendizaje, memorización.
- **Desde el 2000 (auge del diseño):** satisfacción, motivación, emoción, experiencias, felicidad, empatía.

Diseñar una gran experiencia ≠ diseñar solamente una interfaz usable.

## Desafíos del diseño móvil

*(Preece et al., 2007, Interaction Design: Beyond Human-Computer Interaction.)* Superarlos es clave para la usabilidad y afecta directamente la adopción y la experiencia del cliente.

| Desafío | Problema | Solución |
| --- | --- | --- |
| **Contexto y entorno** | Usuarios en movimiento, distraídos, con una sola mano, uso rápido (en una fila, esperando el colectivo), luz variable | Optimizar legibilidad, elementos accesibles con el **pulgar**, mínimo de pasos por tarea |
| **Pantalla limitada** | No se puede replicar una interfaz de escritorio en 6 pulgadas; demasiada información abruma | Enfoque **minimalista**, **jerarquía clara**, mostrar solo lo relevante y usar la navegación para el resto |
| **Interacción y entrada** | Los dedos son menos precisos que un cursor; elementos chicos difíciles de tocar | Diseñar para el dedo: **área de toque mínima de 44×44 px**; gestos intuitivos (tocar, deslizar, pellizcar) y **feedback visual claro** |
| **Rendimiento y conectividad** | Procesamiento y batería limitados, red inestable; cargas lentas y animaciones trabadas | Optimizar rendimiento: comprimir imágenes, minimizar peticiones, **offline-first** o feedback de carga claro |
| **Fragmentación** | Miles de dispositivos, tamaños, resoluciones y versiones; lo que se ve bien en un equipo nuevo se rompe en uno viejo | Diseño **adaptativo/responsive** y seguir las guías de cada plataforma (**Material Design** en Android, **Human Interface Guidelines** en iOS) |

**Otros desafíos:** nuevos dispositivos (hardware y software), cambios permanentes en la interacción, redes sociales móviles, interacción multimodal, cambios de contexto, arte móvil, métodos de diseño centrado en el usuario para móviles, estudios etnográficos y de campo, diseño basado en modelos y **problemas de seguridad** (interfaces en automóviles, pagos).

## UX Research

Proceso **sistemático** de estudiar a los usuarios (comportamientos, necesidades, motivaciones y contexto) para **eliminar suposiciones** y basar el diseño en datos reales y empatía.

- **Reduce riesgo y desperdicio:** valida la necesidad antes de invertir meses de desarrollo en algo que nadie usará.
- **Ahorra tiempo y dinero:** corregir problemas de usabilidad en el prototipo es muchísimo más barato que después del lanzamiento.
- **Aumenta el ROI:** productos que resuelven problemas reales → más retención, lealtad e ingresos.

| | Cualitativa: el **¿por qué?** | Cuantitativa: el **¿qué? / ¿cuánto?** |
| --- | --- | --- |
| Pregunta tipo | “¿Por qué se frustran en esta pantalla?” | “¿Qué porcentaje abandona el registro?” |
| Métodos | **Entrevistas** uno a uno; **pruebas de usabilidad** (tareas sobre un prototipo para observar fricción); **observación contextual** en el entorno real | **Encuestas y cuestionarios** (tendencias, validar supuestos); **analítica** (p. ej., Google Analytics: clics, flujos, tiempo en pantalla); **A/B testing** (comparar dos versiones por una métrica, p. ej., conversión) |

## Ley de Fitts

El **tiempo necesario para alcanzar un objetivo** depende de la **distancia** hasta él y de su **tamaño**:

```
T = a + b · log2(D / W + 1)
```

- `T`: tiempo de movimiento.
- `D`: distancia al objetivo.
- `W`: ancho del objetivo.
- `a`, `b`: constantes empíricas que dependen del dispositivo (mouse, joystick, dedos).

El tiempo **crece logarítmicamente con la distancia** y **decrece logarítmicamente** al agrandar el objetivo. Consecuencias de diseño:

- **Objetivos grandes son más rápidos:** los botones importantes (“Comprar”, “Enviar”) deben ser grandes.
- **Objetivos cercanos son más rápidos:** las acciones frecuentes, cerca del punto de atención del usuario.
- **Bordes y esquinas son “infinitos”:** el puntero no puede pasarse, por eso son lugares privilegiados para navegación o acciones primarias (p. ej., el menú arriba a la izquierda).
- **Menús radiales y pop-up son rápidos:** al abrirlos, todas las opciones quedan a corta distancia.

(En las diapositivas se ilustra con la trayectoria de un puntero que se corrige hasta entrar en el “círculo de error” del objetivo.)

## Diseño en función del contexto

El **contexto móvil** son las circunstancias en que el usuario usa el dispositivo y la app. Comprenderlo es esencial:

- **Ubicación física:** hogar, oficina, cafetería, transporte público.
- **Dispositivo y plataforma:** teléfono, tablet, reloj; iOS o Android.
- **Condiciones ambientales:** iluminación, ruido, distracciones.
- **Tareas y objetivos:** para qué usa la app en ese momento (informarse, comprar, comunicarse, jugar).
- **Conexión de red:** calidad y velocidad.
- **Disponibilidad de datos:** datos móviles o Wi-Fi.
- **Interacción física:** gestos, voz, teclado.
- **Privacidad y seguridad:** sensibilidad del contexto respecto de los datos.

Tener en cuenta todos estos aspectos es lo que se llama **diseño centrado en el usuario**.

## 10 principios del diseño

1. **Usabilidad:** fácil de usar; completar tareas de forma eficiente y efectiva.
2. **Consistencia:** botones, menús y colores siguen un patrón constante en toda la app.
3. **Simplicidad:** menos es más; eliminar lo innecesario.
4. **Feedback:** el usuario sabe qué está pasando (errores, confirmaciones, animaciones).
5. **Jerarquía visual:** tamaños de fuente, color y espaciado para guiar la atención.
6. **Accesibilidad:** para personas con discapacidades visuales, auditivas, motoras o cognitivas (etiquetas, contraste, lectores de pantalla).
7. **Feedback del usuario:** escuchar y recopilar comentarios para mejorar continuamente.
8. **Testeo y prototipado:** pruebas de usabilidad y prototipos antes del lanzamiento.
9. **Flexibilidad y adaptabilidad:** diseño *responsive* para distintos dispositivos y tamaños.
10. **Historia de usuario (*user story*):** comprender necesidades, metas y comportamientos. Se trabaja con **flujos de pantallas** (bocetos de pantallas conectados con flechas que muestran la navegación).

## Elementos del Mobile UI Design

1. **Íconos:** reconocibles y significativos.
2. **Tipografía legible:** tamaño suficiente en pantallas chicas; fuente, espaciado y alineación.
3. **Imágenes y multimedia:** optimizadas para cargar rápido.
4. **Botones y elementos interactivos:** distinguibles y táctiles (sombras o animaciones para indicar interactividad).
5. **Gestos y movimientos:** pellizcar, deslizar, tocar, usados de forma intuitiva.
6. **Colores y contraste:** paleta atractiva y accesible, legible en distintas condiciones de luz.
7. **Diseño adaptativo:** orientación vertical/horizontal y modos de uso.
8. **Pruebas y optimización:** en dispositivos reales, con comentarios de usuarios.
9. **Carga rápida:** optimizar imágenes y recursos.

## Material Design

Sistema de diseño creado por **Google en 2014**: principios, guías visuales y componentes para interfaces **coherentes, intuitivas y atractivas**. Busca **unificar la experiencia** entre plataformas (Android, web, iOS, dispositivos inteligentes) y dar un lenguaje visual común a diseñadores y desarrolladores. (Material 3 en Compose: archivo 05.)

## CX – Customer Experience

La **experiencia del cliente** es la **suma de todas las interacciones** de un cliente con una empresa a lo largo de la relación: cada punto de contacto, desde que oye hablar de la marca hasta el servicio postventa.

Las diapositivas la muestran como círculos concéntricos: **UI** (color, tipografía, patrones, accesibilidad) ⊂ **UX** (wireframes, prototipos, user research, arquitectura de información) ⊂ **Product Design** (estrategia, outcomes, priorización) ⊂ **CX Design** (investigación de mercado, ventas, marketing, branding, puntos de contacto, atención al cliente) ⊂ **Service Design**.

**El código impacta directamente en la CX**, más allá de lo visual. Los desarrolladores son responsables de:

- **Rendimiento:** cargas lentas o animaciones trabadas frustran al cliente.
- **Confiabilidad:** un bug o una caída erosionan la confianza en la marca.
- **Seguridad:** una vulnerabilidad puede destruir la confianza en un instante.

> La **CX es el objetivo final** y la **UX es la herramienta más poderosa** de diseño e ingeniería para construir una relación duradera con los clientes. Un producto exitoso se enfoca en “el libro completo”, no en un solo capítulo.

## Trabajo práctico propuesto

- Lectura recomendada de los capítulos 4, 5 y 8 (Preece et al.).
- Investigar flujos de apps reales con fricción o que incumplan algún principio de diseño.
- Investigar las diferencias entre **diseño adaptativo, responsivo y fluido**.
- ¿Cuáles son los **principios de accesibilidad en mobile**? Explicar cada uno.

## Para ampliar

- Theresa Neil, *Mobile Design Pattern Gallery* (O’Reilly).
- Karen McGrane, *Content Strategy for Mobile* (A Book Apart).
- Preece, Rogers y Sharp (2007), *Interaction Design: Beyond Human-Computer Interaction*, 2.ª ed.
