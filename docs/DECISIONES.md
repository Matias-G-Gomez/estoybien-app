# Decisiones respecto de la preentrega

La consigna permite cambios durante el desarrollo si se pueden justificar. Acá se registra cada cambio respecto de la preentrega, su motivo y su estado.

Origen de los cambios: el diseño en Figma, las pruebas del flujo y el recorte del alcance para llegar a la entrega con una app completa (ver [PENDIENTES.md](PENDIENTES.md)).

## Producto

| Tema | Preentrega | Ahora | Motivo | Estado |
| --- | --- | --- | --- | --- |
| Cantidad de contactos | 1 a 5 | **1 a 3** | Con ~30 s por llamada, 5 contactos demoran 2,5 min antes de escalar; con 3, 1,5 min. Elegir entre menos personas es más simple | ✅ P-18 |
| Flujo de la alerta | Sin respuesta → solo SMS. "Me caí" → llamadas | **Siempre SMS + llamadas** (y 911/107 al final) | Si la persona no responde puede estar inconsciente: es cuando más hace falta la llamada | ✅ P-11 |
| Escalamiento al 911 / 107 | Fuera de alcance | **Si nadie atiende, se abre el marcador con el número cargado** (configurable 911 o 107). Sin contactos o en "solo emergencias" se va directo | Requisito del equipo. Android no deja que una app llame sola a emergencias (ver [LIMITACIONES.md](LIMITACIONES.md)) | ✅ P-12 · ⏳ altavoz (P-33) |
| Cancelar la alerta | Corta sin avisar | **Corta y manda un SMS de falsa alarma** a quienes ya recibieron un SMS o una llamada | Evita que el familiar salga corriendo por nada | ✅ P-15 |
| Nombre de la app | EstoyBien | **EstoyBien** (se descartó "Cuidado", del diseño) | Decisión del equipo | ✅ |
| Botón "Pedir ayuda" | No existía | **Botón en Inicio, con confirmación** | La persona puede necesitar ayuda sin haberse caído o sin que el sensor lo detecte | ✅ P-16 |
| Cuenta regresiva | 30 s, deslizador de 15 a 60 s | **20 s, opciones 15 / 20 / 30 s** | Más rápido, y elegir entre 3 opciones es más fácil que un deslizador | ✅ P-19 |
| Pantalla de confirmación | "¿Te caíste?", dos botones de 96 dp | **"¿Estás bien?"**, "Estoy bien" de 120 dp y "Necesito ayuda" de 72 dp | La mayoría de las detecciones son falsas alarmas: la acción más probable tiene que ser la más fácil de tocar (ley de Fitts) | ✅ P-55 |
| Alarma | Activable en Ajustes | **Siempre activa** | Es la forma de notar la alerta (RNF07); permitir apagarla le quita sentido | ✅ P-59 |
| Texto del SMS | Editable | **Fijo**, con vista previa en Ajustes | Evita mensajes vacíos o confusos en una emergencia | ✅ vista previa (P-59) · ✅ textos (P-17) · ⏳ quitar el texto editable de DataStore (P-37) |
| Perfil y datos médicos | Sí | **Se mantiene** | El nombre identifica a la persona en el SMS y los datos médicos ayudan a quien asiste | ✅ |
| Carga de contactos | Agenda o manual | **Se mantienen las dos** | Si el familiar no está agendado, la persona no queda bloqueada | ✅ |

## Técnicas

| Tema | Preentrega | Ahora | Motivo | Estado |
| --- | --- | --- | --- | --- |
| Inyección de dependencias | Hilt | **Hilt** (sin cambios) | Estaba comprometido, ya funciona y facilita armar los tests | ✅ |
| Inmovilidad del detector | — (abrir la alerta en < 3 s) | **2 s** | Con más tiempo no se cumple abrir "¿Estás bien?" en menos de 3 s; la cuenta regresiva ya cubre la confirmación | ✅ |
| Giroscopio y Activity Recognition | Sí | **Se mantienen** | Bajan las falsas alarmas y funcionan sin internet | ✅ |
| Reintento de SMS | 3 veces | **3 veces** (WorkManager postergado) | Alcanza para la v1; WorkManager queda como trabajo futuro | ✅ |
| Saber si el contacto atendió | Duración > 0 s en el registro de llamadas | **Duración ≥ 10 s** | El buzón de voz atiende y dura más de 0 s; 10 s reduce ese error (no lo elimina) | ✅ P-13 (umbral de 10 s) |

## Postergadas para una v2

Se analizaron pero no entran en la entrega; el motivo de cada una está en [LIMITACIONES.md](LIMITACIONES.md#trabajo-futuro).

- Llamar al 911 sin intervención siendo la app de teléfono predeterminada.
- Confirmar que el contacto se enteró leyendo un SMS "OK".
- Retomar una alerta después de reiniciar el teléfono.
- Reintentar SMS con WorkManager hasta que vuelva la señal.

<!-- COMPLETAR al final: actualizar la columna "Estado" (⏳ → ✅) y agregar cualquier decisión nueva que surja de las pruebas. -->
