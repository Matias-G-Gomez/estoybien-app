# Decisiones respecto de la preentrega

La consigna permite cambios durante el desarrollo si se pueden justificar. Acá se registra cada cambio respecto de la preentrega, su motivo y su estado.

Origen de los cambios: el diseño en Figma, las pruebas del flujo y el recorte del alcance para llegar a la entrega con una app completa (ver [PENDIENTES.md](PENDIENTES.md)).

## Producto

| Tema | Preentrega | Ahora | Motivo | Estado |
| --- | --- | --- | --- | --- |
| Cantidad de contactos | 1 a 5 | **1 a 3** | Cada llamada dura hasta 40 s y se hacen dos vueltas: con 5 contactos, el botón del 911 aparecería a los ~3,5 min y todo terminaría a los ~7,5 min; con 3, a los ~2 min 20 s y ~4 min 40 s. Elegir entre menos personas también es más simple | ✅ P-18 |
| Flujo de la alerta | Sin respuesta → solo SMS. "Me caí" → llamadas | **Siempre SMS + llamadas** (y 911/107 al final) | Si la persona no responde puede estar inconsciente: es cuando más hace falta la llamada | ✅ P-11 |
| Escalamiento al 911 / 107 | Fuera de alcance | **Si nadie atiende, se abre el marcador con el número cargado** (configurable 911 o 107). Sin contactos o en "solo emergencias" se va directo | Requisito del equipo. Android no deja que una app llame sola a emergencias (ver [LIMITACIONES.md](LIMITACIONES.md)) | ✅ P-12 · ⏳ altavoz (P-33) |
| Cancelar la alerta | Corta sin avisar | **Corta y manda un SMS de falsa alarma** a quienes ya recibieron un SMS o una llamada | Evita que el familiar salga corriendo por nada | ✅ P-15 |
| Nombre de la app | EstoyBien | **EstoyBien** (se descartó "Cuidado", del diseño) | Decisión del equipo | ✅ |
| Botón "Pedir ayuda" | No existía | **Botón en Inicio, con confirmación** | La persona puede necesitar ayuda sin haberse caído o sin que el sensor lo detecte | ✅ P-16 |
| Cuenta regresiva | 30 s, deslizador de 15 a 60 s | **20 s, opciones 15 / 20 / 30 s** | Más rápido, y elegir entre 3 opciones es más fácil que un deslizador | ✅ P-19 |
| Pantalla de confirmación | "¿Te caíste?", dos botones de 96 dp | **"¿Estás bien?"**, "Estoy bien" de 120 dp y "Necesito ayuda" de 72 dp | La mayoría de las detecciones son falsas alarmas: la acción más probable tiene que ser la más fácil de tocar (ley de Fitts) | ✅ P-55 |
| Alarma | Activable en Ajustes | **Siempre activa** | Es la forma de notar la alerta (RNF07); permitir apagarla le quita sentido | ✅ P-59 |
| Texto del SMS | Editable | **Fijo**, con vista previa en Configuración | Evita mensajes vacíos o confusos en una emergencia | ✅ P-17, P-37, P-59 |
| Perfil y datos médicos | Sí | **Se mantiene** | El nombre identifica a la persona en el SMS y los datos médicos ayudan a quien asiste | ✅ |
| Carga de contactos | Agenda o manual | **Se mantienen las dos** | Si el familiar no está agendado, la persona no queda bloqueada | ✅ |
| Navegación | Sin detallar | **Sin barra inferior**: Inicio es el centro; ⚙️, "Cambiar" y "Ver avisos anteriores" llevan al resto | Menos opciones a la vista para el usuario objetivo; es lo que muestra el diseño | ✅ P-51 |
| Pausar la detección | Switch en Inicio | **Se activa desde Inicio y se pausa solo desde Configuración** | Que la protección no se apague por un toque accidental en la pantalla principal | ✅ P-51 |
| "Pedir ayuda" sin contactos | Inicio bloqueado sin contactos | **"Pedir ayuda" disponible**: va directo al marcador de emergencias | Una persona sin contactos cargados también puede necesitar ayuda | ✅ P-51 + P-12 |
| Modo oscuro | — | **Sigue el tema del celular**, sin opción propia | Es lo que la persona espera y es una decisión menos; el diseño no tiene esa opción | ✅ P-50 |
| Confirmaciones | Diálogos | **Hoja inferior con botones de 80 dp** en pedir ayuda, cancelar la alerta, pausar la detección y borrar un contacto | Los botones quedan cerca del pulgar y son más fáciles de tocar. Se confirma todo lo que avisa a otras personas o deja a la persona sin protección | ✅ P-60 |
| Volver a la bienvenida | Si no había contactos, la app arrancaba otra vez en la bienvenida | **Una vez completado el onboarding, siempre arranca en Inicio** | Inicio ya explica qué falta y deja pedir ayuda sin contactos; volver a la bienvenida confundía | ✅ P-37 |
| Aviso sin internet | — | **Banner neutro en Inicio** | La app funciona sin internet; el banner tranquiliza en vez de alarmar | ✅ P-54 |

## Técnicas

| Tema | Preentrega | Ahora | Motivo | Estado |
| --- | --- | --- | --- | --- |
| Inyección de dependencias | Hilt | **Hilt** (sin cambios) | Estaba comprometido, ya funciona y facilita armar los tests | ✅ |
| Inmovilidad del detector | — (abrir la alerta en < 3 s) | **2 s** | Con más tiempo no se cumple abrir "¿Estás bien?" en menos de 3 s; la cuenta regresiva ya cubre la confirmación | ✅ |
| Giroscopio y Activity Recognition | Sí | **Se mantienen** | Bajan las falsas alarmas y funcionan sin internet | ✅ |
| Reintento de SMS | 3 veces | **3 veces** (WorkManager postergado) | Alcanza para la v1; WorkManager queda como trabajo futuro | ✅ |
| Saber si el contacto se enteró | Duración > 0 s en el registro de llamadas | **Llamar a todos (40 s cada uno) y frenar solo si un contacto llama** | En el celular real, el contestador de un celular apagado y una persona que atiende rápido dieron los mismos tiempos (7 s): no se pueden distinguir. Esperar un SMS "OK" demoraba demasiado y es lo último que haría un familiar preocupado. Que el contacto llame prueba que se enteró; la pantalla dice "Matías se enteró: te llamó", sin prometer más. El SMS se lo pide | ✅ P-02, P-13, P-34 (alternativa) |
| Orden del SMS y la llamada | SMS y llamadas en paralelo | **El SMS a todos y, apenas sale, la primera llamada** (la ubicación se espera hasta 4 s y cada SMS tiene 1 s para salir: la primera llamada sale a los 5 s como máximo) | Cuando le suena el teléfono, el SMS ya está llegando, con qué pasó, dónde y "llamá: la app atiende sola". Primero se esperaba la ubicación hasta 10 s y la confirmación del SMS (hasta 20 s), pero en la prueba la llamada tardaba demasiado. Si la ubicación llega tarde, sale en un SMS de seguimiento. Los reintentos de un SMS que falló no demoran las llamadas | ✅ P-10, P-36 |
| Cuántas veces se llama | Una vuelta | **Dos vueltas, con una pausa de 20 s entre ellas** | Pensado para una persona desmayada: no puede tocar el 911 y la app no puede llamarlo sola, así que la única ayuda son los contactos, e insistir sube la chance de que alguien note que es urgente. Se descartó "seguir llamando hasta que la persona corte": Android no dice quién cortó una llamada, y desmayada nunca cortaría. Durante la llamada, la pantalla del teléfono puede tapar a EstoyBien; en la pausa no hay llamadas, así que se ve "Ya estoy bien" y "Llamar al 911", y un contacto puede devolver la llamada con la línea libre. Si la persona toca "Llamar al 911" o ya está en una llamada, no se llama más, para que el 911 no quede en espera. Con 3 contactos que no atienden, todo termina a los ~4 min 40 s | ✅ P-10 |
| Botón "Llamar al 911" durante la alerta | Recién después de la 1.ª vuelta | **Siempre a mano** mientras se avisa, y la alerta vuelve adelante durante las llamadas | En la prueba, durante una llamada no había forma de llegar a "Ya estoy bien" ni al 911: la pantalla de llamada tapaba la alerta y al volver a la app aparecía Inicio. Una persona consciente tiene que poder llamar al 911 en cualquier momento; al tocarlo, la cascada no llama más | ✅ P-12 |
| Corte de cada llamada | 30 s | **40 s desde que marca, atienda o no** | Android no avisa cuándo atiende el otro (lo sabe recién al terminar), así que el corte solo puede ser por tiempo. Primero fue 20 s, para que la cascada fuera rápida, pero en el celular real una persona que atendió a los 19 s tuvo **1 s para hablar** (el teléfono del contacto empieza a sonar unos 5–7 s después de marcar). Con 40 s, quien atiende entre los 10 y los 20 s tiene 20–30 s para escuchar por el altavoz y contestar. Si no atiende, el contestador puede grabar unos segundos, pero la app sabe que no atendió porque sonó más de 20 s. Costo: con 3 contactos que no atienden, el 911 aparece a los ~2 min en vez de ~1 min; el SMS con la ubicación sale igual al principio | ✅ P-02 |
| Llamada atendida que nadie confirma | Pantalla "Nadie confirmó" | **"Juan atendió"** en la pantalla final y **"Atendió"** (ámbar) en el historial, con el botón del 911 igual a mano | Decir "Nadie confirmó" cuando el contacto atendió confunde (prueba en el celular, 28/11). Pero frenar todo sería peligroso si fue el contestador. Se dice lo que se sabe y se sigue llamando a los demás; si el contacto después llama, pasa a "Juan se enteró". Durante la alerta, el paso dice "Juan atendió" o "Juan no atendió" (el contestador de un celular apagado cuenta como no atendió) | ✅ P-13 |
| Rojo de urgencia | `#C0392B` (diseño) | **`#B83526`** | Como texto sobre rojo claro el del diseño daba 4,32:1; el mínimo de accesibilidad es 4,5:1. A la vista es casi igual | ✅ P-50 |
| Fuente para números | Roboto Mono (diseño) | **Roboto con números tabulares** (`tnum`) | Logra lo mismo (los dígitos no "bailan" en la cuenta regresiva) sin agregar una fuente | ✅ P-50 |
| Contraste | Objetivo ≥ 4,5:1 | **Verificado por un test** (`ContrasteTest`) en modo claro y oscuro | Si alguien cambia un color y deja de cumplir, el test falla | ✅ P-50 |
| Alerta con el celular en uso | Notificación de pantalla completa | **Además, abrir la pantalla encima de la app en uso** (permiso "Mostrar sobre otras apps") | Con el celular desbloqueado Android muestra la pantalla completa como notificación emergente, y una persona que se cayó puede no llegar a tocarla | ✅ P-61 |
| Paso del 911 / 107 | Abrir el marcador común (`ACTION_DIAL`) automáticamente | **Pantalla de la alerta con el botón "Llamar al 911"**, que abre el **marcador de emergencia del sistema** | En un Samsung A70 bloqueado, el marcador común tapaba la alerta y pedía desbloquear. La alerta se ve sobre el bloqueo y el marcador de emergencia no pide desbloquear. La persona sigue confirmando la llamada | ✅ P-33 |
| Cuando un contacto llama durante la alerta | Que suene normal | **La app atiende sola**. Si está en otra llamada (la cascada), **espera a que termine** (corta a los 40 s) y recién ahí atiende | La persona puede estar desmayada o lejos del celular. Se probaron dos variantes más complejas en un Samsung A70 y se descartaron: atender con altavoz (la marca **ignoró el altavoz** en la llamada entrante) y cortar y devolver la llamada en altavoz (las llamadas **se cruzaban**: al cortar la propia, Android rechaza la que suena). En una emergencia, lo simple es más confiable. Como el Samsung avisa la llamada en espera recién al cortar la propia, después de cada llamada se esperan 2 s antes de seguir, y si el contacto llama ya en "Nadie confirmó", la pantalla y el historial pasan a "Matías se enteró". Solo durante una alerta real y hasta 15 min después; nunca tras "Estoy bien" | ✅ P-33 |
| Giro mínimo del detector | 2 rad/s (estimado) | **6 rad/s** en sensibilidad media (4,5 alta, 8 baja) | Con las grabaciones de P-03, las caídas giraron 12,8–19,5 rad/s y tirarse en un sillón 4,2 rad/s, con un golpe de 7,2 g que pasaba el umbral de impacto. El giro es lo que mejor las separa | ✅ P-03 |

## Postergadas para una v2

Se analizaron pero no entran en la entrega; el motivo de cada una está en [LIMITACIONES.md](LIMITACIONES.md#trabajo-futuro).

- Llamar al 911 sin intervención siendo la app de teléfono predeterminada.
- Retomar una alerta después de reiniciar el teléfono.
- Reintentar SMS con WorkManager hasta que vuelva la señal.


