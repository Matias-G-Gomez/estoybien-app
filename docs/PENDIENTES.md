# Pendientes de implementación — EstoyBien

Estado al 28/11/2026: `develop` con todos los PR mergeados, más la rama `docs/p78-prueba-celular`. Fuentes: preentrega (PDF, Etapa 1), `README.md` y el handoff de Claude Design (`claude_handoff.md`).

Este documento lista **lo que falta** para cerrar la v1. Primero fija las decisiones de producto donde el PDF y el handoff se contradicen y después detalla las tareas por capa. Cada tarea tiene un ID (`P-xx`) para convertirla en issue y una columna **Estado**:

- ✅ **Hecha**, con el PR o la rama donde se hizo.
- 🟡 **Parcial**: se dice qué falta.
- ⏳ **Pendiente**.

---

## 0. Resumen del avance

| Estado | Tareas |
|---|---|
| ✅ Hechas (39) | P-02, P-03, P-10, P-11, P-12, P-13, P-15, P-16, P-17, P-18, P-19, P-20, P-31, P-34, P-36, P-37, P-38, P-50, P-51, P-52, P-53, P-54, P-55, P-56, P-57, P-58, P-59, P-60, P-61, P-62, P-70, P-71, P-72, P-73, P-74, P-75, P-76, P-77, P-78 |
| 🟡 Parciales (3) | P-30, P-33, P-35 |
| ⏳ Pendientes (3) | P-01, P-14, P-32 |

| PR / rama | Tareas |
|---|---|
| #2 `feature/p59-ajustes` | P-59, P-19 |
| #3 `feature/p55-estas-bien` | P-55 |
| #4 `feature/p54-inicio-pedir-ayuda` | P-54, P-16 |
| #5 `docs/base` | P-76 (base) |
| #7 | P-11 |
| `d43337e` | P-18 |
| #9 `feature/p56-p57-pidiendo-ayuda` | P-56, P-57 |
| `feature/p10-p12-p15-p17-p71-escalamiento` | P-10, P-12, P-15, P-17, P-71 (y la base de P-31 y P-33) |
| #11 `feature/p13-atendio-10s` | P-13 (parcial: solo el umbral de 10 s) |
| #12 `feature/p58-historial` | P-58 |
| #13 `feature/p50-tema` | P-50 |
| `feature/p51-sin-barra` | P-51 (y ajustes de diseño de Inicio, Configuración y Avisos anteriores) |
| `docs/cierre` | P-76, P-77 |
| `feature/p03-p61-p70-p72-p78-sensores-calidad` | P-31, P-36, P-52, P-53, P-61, P-72; parciales P-03 (grabador), P-35, P-70 (datos simulados) y P-74 |
| `feature/p37-p60-p62-mejoras-finales` | P-37, P-60, banner "Sin internet" de P-54; parcial P-62. Con este PR se vio correr el workflow (P-74) |
| `feature/p38-p73-p74-tests-ui` | P-73; revisión de P-38 (parcial) |
| `feature/p30-p16-p20-origen-y-pruebas` | P-20, origen MANUAL de P-16; parcial P-30 (versión 2 de la base) |
| `feature/p03-grabaciones` | Grabaciones reales y calibración del giro mínimo; P-03 y P-70 (el colectivo queda como trabajo futuro) |
| `feature/p02-p33-contestador-y-altavoz` | Corte a los 20 s y contestador como no atendida (P-02, P-13); altavoz (P-33); alerta encima de otras apps (P-61) |
| `fix/p13-calibrar-contestador` | Calibración con llamadas reales; la cascada se frena solo si un contacto llama, y la app atiende sola sin cruzar llamadas (P-13, P-34, P-33) |
| `docs/p78-prueba-celular` | Resultados de la prueba en un celular real y de la batería (P-78, P-38, P-62, P-02) |

---

## 1. Dónde estamos

El proyecto compila (`./gradlew :app:assembleDebug`), tiene la arquitectura completa en tres capas y 156 tests unitarios: 151 pasan (`./gradlew :app:testDebugUnitTest`) y 5 figuran como ignorados a propósito: son los de las grabaciones reales de P-03, que todavía no existen.

| Capa | Hecho | Falta |
|---|---|---|
| Dominio | Modelos, detector (máquina de estados), casos de uso de perfil, contactos, monitoreo y detección, `CoordinadorAlerta` (cuenta regresiva), **`PoliticaDeEscalamiento`** pura y **`EscalarAlertaUseCase`** (SMS → llamadas → 911/107), alerta manual, SMS de falsa alarma al cancelar, todos los textos de SMS | Persistencia del paso, "OK" por SMS, modo prueba guardado (trabajo futuro) |
| Datos | Room (perfil, contactos, eventos, intentos), DataStore, sensores, Activity Recognition, ubicación con espera de 4 s y seguimiento, SMS, llamadas + registro de llamadas, **marcador de emergencias** (`ACTION_DIAL`), **estado de la señal** (lectura puntual y escucha continua), alarma/vibración/flash, agenda (selector y lista completa) | WorkManager, migración del esquema |
| Presentación | Tema, servicio en primer plano, notificaciones, reinicio al encender, navegación sin barra inferior, **onboarding** (bienvenida + 4 permisos), perfil, **elegir contactos de la agenda**, contactos, Inicio con "Pedir ayuda", aviso de notificaciones apagadas y banner sin internet, confirmaciones con hoja inferior, Ajustes, "¿Estás bien?", "Pidiendo ayuda" con el **paso del 911** y aviso sin señal, pantallas finales, historial | Prueba manual de accesibilidad con TalkBack y fuente al 200 % (P-62) |
| Calidad | Tests de la política, de la escalada con fakes y tiempo virtual, de los SMS, del desenlace, de Ajustes, del saludo, del **detector** (datos simulados), del validador y de los contactos. Grabador de movimientos en la versión debug. Workflow de GitHub Actions. `app/schemas/` commiteado | Grabaciones reales (P-03), prueba en dispositivo real (P-78) |

> Nada de lo implementado se probó todavía en un dispositivo real. En el emulador se probaron el onboarding, la elección de contactos y el aviso de notificaciones apagadas. Los accesos al teléfono (sensores, SMS, llamadas, marcador) requieren validación manual.

---

## 2. Decisiones de producto

El 911 es un requisito **obligatorio** (decisión del equipo). En lo demás tomé la opción que mejor cumple los RF/RNF con el criterio de "funcionar lo mejor posible sin internet y sin señal". El estado de cada una está en [DECISIONES.md](DECISIONES.md).

| Tema | PDF | Handoff | **Decisión** | Motivo |
|---|---|---|---|---|
| Escalamiento final | No hay 911 | `ACTION_DIAL` al 911 | **911 obligatorio** si nadie atiende o no hay contactos (ver §3) | Requisito del equipo |
| Flujo de la alerta | Sin respuesta → solo SMS; "Me caí" → llamadas | Siempre SMS + llamadas + 911 | **Siempre SMS + llamadas + 911**, tanto con "Necesito ayuda" como sin respuesta | Si la persona está inconsciente es cuando más se necesita la llamada y el 911 |
| Cantidad de contactos | 1 a 5 | 1 a 3 | **1 a 3** (constante `MAX_CONTACTOS`) | Con 30 s por llamada, 5 contactos demoran 2,5 min el 911; con 3, 1,5 min. Justificar el cambio en la entrega final |
| Carga de contactos | Manual o agenda | Solo agenda | **Agenda (principal) + carga manual** | Si la agenda está vacía o el familiar no está agendado, la persona no queda bloqueada |
| SMS de designación | No | Sí | **Sí** | Avisa al familiar y detecta números inválidos antes de una emergencia real |
| Respuesta "OK" del contacto | No | Texto del SMS lo pide, sin lógica | **Reemplazado: que el contacto llame** (la app atiende sola) | El SMS "OK" demoraba la escalada; una llamada del contacto prueba igual que se enteró (ver §4.3) |
| Perfil y datos médicos | Sí | No existe (pero el SMS usa `{persona}`) | **Se mantiene** | Hace falta el nombre para los SMS y los datos médicos ayudan a quien asiste |
| Cuenta regresiva | 30 s, 15–60 | 20 s, 15/20/30 | **20 s, opciones 15/20/30** | Más rápido; elegir entre 3 opciones es más fácil que un slider |
| Inmovilidad del detector | — (abrir alerta < 3 s) | 6–10 s (y abrir alerta < 2 s, contradictorio) | **2 s** (actual) | Con 6–10 s no se cumple el tiempo a pantalla. La cuenta regresiva ya cubre la confirmación |
| Giroscopio y Activity Recognition | Sí | No los menciona | **Se mantienen** | Bajan falsas alarmas y funcionan sin internet |
| Flash | Sí (RNF07) | No lo menciona | **Se mantiene, configurable** | Ayuda a encontrar a la persona de noche |
| Inyección de dependencias | Hilt | `AppContainer` manual | **Hilt** | Está comprometido en el PDF, ya funciona y facilita los fakes en tests. Cambiar solo si la cátedra lo exige |
| Reintento de SMS | 3 veces | WorkManager, cada 10 s por 10 min | **WorkManager + escucha del estado de la señal** (ver §4) | Tiene que sobrevivir al cierre del proceso y a cortes largos de señal |
| Persistencia de la alerta | En memoria | Paso guardado en Room | **Paso guardado en Room y retomado al reiniciar** | Si Android mata el proceso a mitad de una alerta no puede perderse |
| Botón "Pedir ayuda" en Inicio | No | Sí | **Sí** (origen `MANUAL`, salta la cuenta regresiva) | La persona consciente puede pedir ayuda sin caerse |
| Cancelar | Corta sin avisar | Hoja + SMS de falsa alarma | **Hoja + SMS de falsa alarma** a quienes ya fueron avisados | Evita que el familiar salga corriendo por nada |
| Modo prueba | No se guarda | Se guarda con `esPrueba` | **Se guarda con `esPrueba = true`** | Queda constancia de que se probó |
| UI | Material 3 teal, barra inferior | Diseño para la tercera edad, sin barra inferior | **Diseño del handoff** (§5 del handoff) | Es más accesible y es la fuente de verdad visual |
| Nombre | EstoyBien | Cuidado | **EstoyBien** (decidido) | Decisión del equipo. Es el nombre que firma todos los SMS |
| Ramas | `develop` + feature | GitHub Flow | **`develop` + `feature/*`** (en uso) | Actualizar `CONTRIBUTING.md` si cambia |

---

## 3. Llamada automática al 911 (obligatoria)

### 3.1 La restricción de Android

Android **no deja que una app común llame sola a un número de emergencia**. Si una app normal pide llamar al 911 (con `ACTION_CALL` o `TelecomManager.placeCall`), el sistema abre el marcador con el número cargado y **la persona tiene que tocar "Llamar"**. Es una protección del sistema operativo contra llamadas falsas a emergencias.

Las únicas apps que pueden llamar al 911 sin intervención son:
- Las del sistema (con el permiso `CALL_PRIVILEGED`, no disponible para nosotros).
- **La app que el usuario eligió como "Teléfono predeterminado"** (rol `ROLE_DIALER`).

> Este comportamiento hay que **validarlo en un dispositivo real** antes de comprometer la solución (tarea P-01). Puede variar entre versiones de Android y fabricantes.

### 3.2 Opciones

| Opción | Cómo funciona | Llamada 100 % automática | Costo | Riesgos |
|---|---|---|---|---|
| **A. Marcador del sistema** | `ACTION_DIAL` / `ACTION_CALL` al 911 → el sistema muestra el marcador con el número cargado. Alarma sonando, pantalla encendida | No: falta un toque | Bajo | Si la persona está inconsciente, no llama nadie al 911 (el 2.º SMS a los contactos lo mitiga) |
| **B. App de teléfono predeterminada** | La persona elige EstoyBien como su app de teléfono (`RoleManager.ROLE_DIALER`). Entonces `TelecomManager.placeCall` al 911 sale solo | Sí | **Alto**: hay que implementar un `InCallService` con toda la interfaz de llamadas (entrantes, salientes, en curso) porque reemplaza a la app de teléfono del celular | La persona pierde su app de teléfono habitual; cualquier error en nuestra UI de llamadas la deja sin poder atender a nadie. La operadora del 911 escucha silencio si la persona no puede hablar |
| **C. Híbrida** | B si la persona aceptó el rol; A si no | Solo con el rol | Alto (igual que B) | Los de B, opcionales para el usuario |

### 3.3 Recomendación

1. **Hacer primero el spike P-01** para confirmar en 2 dispositivos (uno Android 10, otro 14+) qué pasa con A y con B.
2. ✅ **A implementada como base** con `ACTION_DIAL` (`AlertasRepositoryImpl.abrirMarcadorEmergencia`): nunca llama sola, así que ni una prueba ni un error generan una llamada real al 911.
3. **Implementar B solo si el spike confirma que funciona y el equipo acepta el costo.** Si no, documentarlo como limitación de plataforma en la entrega final, igual que en el PDF.
4. En ambos casos:
   - ✅ Antes del paso del 911, enviar el **2.º SMS** a los contactos ("nadie nos devolvió la llamada, llamá al 911" + ubicación). Solo se intenta si hay servicio.
   - ✅ **Altavoz** en las llamadas a los contactos (P-33). En el marcador del 911 y al atender una llamada de un contacto se pide, pero algunas marcas lo ignoran (Samsung A70).
   - ✅ El número es configurable: **911 o 107 (SAME)**.
   - ✅ Registrar el intento en el historial (tipo `EMERGENCIA`).

### 3.4 Cuándo se escala al 911

Implementado en `PoliticaDeEscalamiento` (P-10, P-12):

- ✅ Ningún contacto llamó durante la cascada (ver §4.3).
- ✅ **No hay contactos cargados**: se salta la cascada y se va directo al 911.
- ✅ **No hay servicio del operador pero sí "solo emergencias"**: se saltan las llamadas a contactos (que no pueden salir) y se va directo al 911. Los SMS quedan reintentándose. Como muchos teléfonos informan "solo emergencias" como "fuera de servicio", ambos estados se tratan igual. Validar en P-01.

---

## 4. Funcionamiento sin internet y sin señal

Nada de la alerta usa internet: los SMS y las llamadas van por la red celular y el GPS no necesita datos. El problema real es **la falta de señal celular**.

### 4.1 Escenarios

| Escenario | Detección | Ubicación | SMS a contactos | Llamadas a contactos | 911 |
|---|---|---|---|---|---|
| Con internet y señal | Sí | GPS + Wi-Fi + red (rápida) | Sí | Sí | Sí |
| Sin internet, con señal | Sí | Solo GPS (puede tardar) | Sí | Sí | Sí |
| Sin señal del operador, "solo emergencias" | Sí | Solo GPS | Pendiente, reintento | No (se saltan) | **Sí, directo** |
| Sin ninguna señal (sótano, avión) | Sí | Solo GPS (puede no haber) | Pendiente, reintento | No | No: se reintenta al volver la señal |
| Sin chip | Sí | Solo GPS | No | No | Sí (en la mayoría de los teléfonos) |

### 4.2 Reglas a implementar

- ✅ **Leer el estado de la señal** para decidir el paso: lectura puntual antes de cada paso (`EstadoSenalRepository.estadoActual()`) y escucha de los cambios (`observarEstado()`, con `TelephonyCallback` en Android 12+ y `PhoneStateListener` antes), que "Pidiendo ayuda" expone como `StateFlow` (P-31). Reintentar los SMS apenas vuelve la señal queda para P-32.
- ⏳ **SMS pendientes**: se encolan en Room y se envían con WorkManager. Reintentar cada 10 s los primeros 10 min y después cada 1 min hasta 2 h. Además, **reintentar de inmediato cuando la señal vuelve**. Los que salen tarde llevan el sufijo `(enviado con demora, alerta de las HH:mm)` (el texto ya existe: `ConstruirMensajeSms.conDemora`). Hoy se reintenta 3 veces en memoria (P-32).
- ✅ **La alerta vuelve adelante durante las llamadas** (`AlertaAlFrente`) y Inicio ofrece "Volver a la alerta"; el botón "Llamar al 911" está siempre a mano.
- ✅ **Dos vueltas de llamadas**: después de la 1.ª se ofrece el 911, hay una pausa de 20 s sin llamadas y se vuelve a llamar a todos. Se frena si un contacto llama, si la persona toca "Ya estoy bien" (que también corta la llamada en curso) o "Llamar al 911", o si ya está en una llamada.
- ✅ **SMS y primera llamada rápidos**: la primera llamada sale apenas se mandan los SMS (ubicación hasta 4 s y 1 s de margen para el envío: a los 5 s como máximo), así el mensaje ya está llegando cuando le suena el teléfono. Los reintentos de un SMS que falló no demoran las llamadas.
- ✅ **Ubicación sin bloquear el SMS**: el 1.er SMS espera al GPS como máximo 4 s (antes 10 s). Si no llega, sale con "ubicación no disponible" y se manda un **SMS de seguimiento** con la ubicación cuando aparezca, hasta 2 min (P-36). Límite: la búsqueda se corta cuando termina la alerta, para no demorar la pantalla final.
- ✅ **Sin señal**: "Pidiendo ayuda" muestra "No hay señal de celular. Reintentamos solos. Si podés, acercate a una ventana" (P-31) y la alarma sigue sonando para que alguien cercano escuche.
- ⏳ **Sin internet** no cambia nada para el usuario; Inicio muestra el banner informativo del handoff (pantalla 08).

### 4.3 Saber si el contacto se enteró

Android no informa si atendieron ni deja escuchar la llamada. En la prueba con un celular real (P-78, Samsung A70) se midieron los tiempos: el contestador de un celular apagado y una persona que atiende rápido **conectan los dos a los 7 s**. No hay forma de distinguirlos.

**Lo que se implementó** (P-13, P-34, rama `fix/p13-calibrar-contestador`):
1. Una llamada que "parece atendida" **no frena** la cascada: se llama a todos (40 s cada uno, con altavoz) y después se ofrece el 911. `CriterioAtendio` (duración y timbre) queda solo para el historial.
2. La cascada se frena solo si un **contacto llama**: prueba que se enteró. La app **atiende sola** esa llamada; si está en otra, espera a que termine para que no se crucen.
3. La app sigue atendiendo sola a los contactos 15 min después del final; si llaman en "Nadie confirmó", la pantalla pasa a "Matías se enteró".

**Descartado:** esperar un SMS "OK" (demoraba y es lo último que haría un familiar preocupado), atender con altavoz (Samsung lo ignora en llamadas entrantes) y cortar y devolver la llamada en altavoz (las llamadas se cruzaban). Ver `DECISIONES.md` y `LIMITACIONES.md`.

---

## 5. Tareas

Prioridad: **A** = necesaria para cumplir los RF; **B** = RNF o calidad; **C** = mejora.

### 5.1 Validaciones previas

| ID | Tarea | Prioridad | Estado |
|---|---|---|---|
| P-01 | **Spike del 911** en 2 dispositivos reales: `ACTION_CALL` al 911/107, `placeCall` con y sin `ROLE_DIALER`, marcador sobre la pantalla de bloqueo, llamada en modo "solo emergencias", altavoz automático, qué estado de servicio informa el teléfono sin chip y sin señal. Usar un número de prueba en lugar del 911 donde sea posible y **no generar llamadas reales a emergencias** | A | ⏳ |
| P-02 | Spike de llamadas a contactos: ¿se puede cortar a los 30 s? (`TelecomManager.endCall` necesita `ANSWER_PHONE_CALLS` y puede no funcionar en Android 10+). Medir cuándo el buzón de voz atiende en los operadores locales | A | ✅ cada llamada se corta a los 20 s con `endCall` (`ANSWER_PHONE_CALLS`). Probado en Samsung A70: corta bien; con una llamada en espera, Android rechaza la que espera (documentado). Rama `fix/p02-corte-40s`: el corte pasa de 20 s a 40 s desde que marca, porque quien atendía a los 19 s tenía 1 s para hablar |
| P-03 | Spike de detección: grabar lecturas reales (caídas sobre colchón, sentarse de golpe, dejar caer el teléfono, caminar, colectivo) para calibrar umbrales y usarlas como datos de test | A | ✅ grabador **EB Grabador** en la versión debug (`app/src/debug`, 100 Hz, CSV) y guía en `app/src/test/resources/grabaciones/README.md`. Rama `feature/p03-grabaciones`: grabaciones reales de caídas sobre colchón, sentarse de golpe, caminar y dejar caer el celular. Con ellas se subió el giro mínimo (ver `DECISIONES.md`). El colectivo queda como **trabajo futuro** (ver `LIMITACIONES.md`) |

### 5.2 Dominio

| ID | Tarea | Prioridad | Estado |
|---|---|---|---|
| P-10 | Reemplazar `EnviarAlertaUseCase` por una **`PoliticaDeEscalamiento`** pura con los pasos `EnviandoSms → Llamando(contacto) → Emergencia → Finalizada`, que decide el siguiente paso según el resultado del anterior y el estado de la señal | A | ✅ rama `feature/p10-…`: `PoliticaDeEscalamiento` + `EscalarAlertaUseCase` |
| P-11 | Unificar el flujo: "Necesito ayuda" y "sin respuesta" disparan la misma escalada (SMS + llamadas + 911). Eliminar `ModoAlerta` | A | ✅ #7 |
| P-12 | Paso **Emergencia** (911/107) con 2.º SMS previo; ir directo si hay 0 contactos o si la red está en "solo emergencias" | A | ✅ rama `feature/p10-…` |
| P-13 | Llamadas con tope de 30 s, criterio de "atendió" ≥ 10 s y confirmación por SMS "OK" (§4.3), con sus tests en `EscalarAlertaUseCaseTest` | A | ✅ rama `fix/p13-calibrar-contestador`: `CriterioAtendio` (duración y timbre, calibrado con llamadas reales) queda para el historial; la cascada ya no se frena por una llamada "atendida" sino cuando un contacto **llama**: prueba que se enteró y la app atiende sola (sin altavoz en Samsung, ver `LIMITACIONES.md`). Reemplaza al "OK" por SMS (P-34). Rama `fix/p13-atendio-sin-confirmar`: si una llamada parece atendida y nadie llama, el resultado es `ATENDIO_SIN_CONFIRMAR` ("Juan atendió" con el 911 a mano; "Atendió" en ámbar en el historial) |
| P-14 | **Persistir el paso actual** en cada transición y retomar la alerta al reiniciar el proceso o el teléfono. `ProgresoAlerta.paso` ya tiene el paso; falta guardarlo (depende de P-30) | A | ⏳ |
| P-15 | Cancelar en cualquier paso → SMS de falsa alarma a los contactos ya avisados | A | ✅ rama `feature/p10-…`: a quienes recibieron un SMS o una llamada |
| P-16 | Alerta **manual** (`OrigenAlerta.MANUAL`) que salta la cuenta regresiva | A | ✅ #4 (responde "Necesito ayuda" en el acto). Rama `feature/p30-…`: se guarda con `OrigenAlerta.MANUAL` y el historial lo muestra como "Pediste ayuda" |
| P-17 | Textos de SMS del handoff (designación, alerta, nadie atendió, falsa alarma, demora, seguimiento de ubicación) en `ConstruirMensajeSms`, con nombre y datos médicos del perfil | A | ✅ rama `feature/p10-…`. Designación y seguimiento se envían desde P-53 y P-36; el de demora todavía no (P-32) |
| P-18 | `MAX_CONTACTOS = 3` y validaciones correspondientes en `GestionarContactosUseCase` | A | ✅ `d43337e` |
| P-19 | Cuenta regresiva 15/20/30 s, por defecto 20 | B | ✅ #2 |
| P-20 | Modo prueba: recorre el flujo sin enviar ni llamar y se guarda con `esPrueba = true` | B | ✅ rama `feature/p30-…`: "Probar alerta" muestra las pantallas sin avisar y queda en el historial con el chip "Prueba". No suma ni como aviso ni como falsa alarma |

### 5.3 Datos

| ID | Tarea | Prioridad | Estado |
|---|---|---|---|
| P-30 | Migrar el esquema de Room: `AlertaEntity` (origen, paso actual, estado, resultado, contacto que atendió, ubicación, `esPrueba`), `IntentoContactoEntity` (duración), cola de SMS pendientes, `lookupKey` en contactos. Como no hay versión publicada, se puede rehacer la versión 1. El tipo `EMERGENCIA` y el resultado `EMERGENCIAS` ya existen (Room guarda los enum por nombre, sin cambiar el esquema) | A | 🟡 rama `feature/p30-…`: **versión 2** de la base con `origen` y `esPrueba` en `eventos`, con `AutoMigration` 1 → 2 que conserva el historial (esquema en `app/schemas/…/2.json`). Falta, como trabajo futuro: paso actual (P-14), contacto que atendió, duración de las llamadas, cola de SMS (P-32) y `lookupKey` (P-35) |
| P-31 | `EstadoSenalRepository`: con servicio / solo emergencias / sin servicio, como `StateFlow` | A | ✅ rama `feature/p03-…`: `observarEstado()` + `AlertaViewModel.sinSenal` y aviso en "Pidiendo ayuda" |
| P-32 | Envío de SMS con **WorkManager** + reintento al volver la señal (§4.2). Agregar la dependencia `androidx.work`. Usar `ConstruirMensajeSms.conDemora` | A | ⏳ |
| P-33 | Llamada de emergencia (opción A y, si se aprueba, B) y activación del altavoz | A | 🟡 opción A con `ACTION_DIAL`. Rama `feature/p02-…`: las llamadas a los contactos arrancan con altavoz (`EXTRA_START_CALL_WITH_SPEAKERPHONE`) y el marcador del 911 lo pide (algunos lo ignoran). El paso del 911/107 ya no abre el marcador solo (en un Samsung A70 bloqueado tapaba la alerta y pedía desbloquear): la pantalla de la alerta muestra "Llamar al 911", que abre el **marcador de emergencia del sistema**, sin desbloquear (en Samsung, sin el número cargado), o el común con el número si el celular está desbloqueado. Falta la decisión sobre B (P-01) |
| P-34 | Receptor de SMS "OK" (`RECEIVE_SMS`) | A | ✅ reemplazado por la **llamada del contacto**, que la app atiende sola (rama `fix/p13-calibrar-contestador`): esperar un SMS demoraba la escalada y es lo último que haría un familiar preocupado |
| P-35 | Contactos desde la agenda con `READ_CONTACTS`: búsqueda, `lookupKey`, revalidación al abrir la app; mantener la carga manual | A | 🟡 rama `feature/p03-…`: lista de la agenda con `READ_CONTACTS` y buscador (P-53), selector del sistema y carga manual. Faltan `lookupKey` y la revalidación (dependen de P-30) |
| P-36 | Ubicación con espera máxima de 10 s y SMS de seguimiento si llega después (`ConstruirMensajeSms.seguimientoUbicacion`) | B | ✅ rama `feature/p03-…`: `TIMEOUT_UBICACION_MS` = 10 s y seguimiento mientras dure la alerta (5 tests nuevos en `EscalarAlertaUseCaseTest`). Después de la prueba en el celular, 4 s, para que la primera llamada salga a los 5 s como máximo |
| P-37 | DataStore: `onboardingCompleto`, `numeroEmergencia` ("911"/"107"), `segundosEspera`; quitar `textoSms` editable (los textos pasan a ser fijos) | B | ✅ rama `feature/p37-…`: `onboardingCompleto` en DataStore (se marca al llegar a Inicio; `destinoInicial` con 4 tests) y texto del SMS fijo en `ConstruirMensajeSms`; `textoSms` ya no se lee ni se escribe |
| P-38 | Liberar el wake lock al pausar el monitoreo y revisar el consumo (RNF03/RNF08: ≤ 5 % en 8 h) | B | ✅ wake lock solo sin sensores *wake-up* y liberado al pausar. Medido en celular real: **4 % en 10 h 57 min** con la detección activa (objetivo ≤ 5 % en 8 h) |

### 5.4 Presentación

| ID | Tarea | Prioridad | Estado |
|---|---|---|---|
| P-50 | **Tema** según el handoff §5.2–5.4: paleta, tipografía (Roboto Mono para números y horas), formas pill, tamaños de 120/96/72/56 dp | A | ✅ #13: paleta medida del Figma (claro y oscuro), números tabulares en lugar de Roboto Mono, formas y `Medidas`; `ContrasteTest` |
| P-51 | **Quitar la barra inferior**: Inicio es el centro y las demás pantallas tienen flecha atrás de 56 dp | A | ✅ rama `feature/p51-sin-barra`: Inicio como centro, flecha ← en Configuración, Contactos y Avisos anteriores |
| P-52 | Onboarding: Bienvenida + 4 pantallas de permiso con barra de progreso + "Permiso rechazado" (pantallas 01–03). Incluir `READ_CONTACTS`, `RECEIVE_SMS` y la **exclusión de optimización de batería** | A | ✅ rama `feature/p03-…`: `OnboardingScreen` (contactos → teléfono y SMS → ubicación → avisos), "Permiso rechazado" solo para los esenciales, con "Seguir sin este permiso", y pedido de exclusión de batería al final. `RECEIVE_SMS` no se pide porque P-34 quedó en trabajo futuro |
| P-53 | Contactos (pantallas 04–06): cargando, agenda vacía (`ACTION_INSERT`), lista con buscador, orden de toque, "Listo (N)", snackbar al 4.º. Envía el SMS de designación al guardar (`ConstruirMensajeSms.designacion`) | A | ✅ rama `feature/p03-…`: `ElegirContactosScreen`, `GuardarEleccionContactosUseCase` y `AvisarDesignacionUseCase` (también al cargar a mano). La pantalla de contactos de siempre queda para ordenar, editar y cargar a mano |
| P-54 | Inicio (07–08): saludo por horario, estado protegida/pausada, **botón "Pedir ayuda" + hoja de confirmación**, "A quién avisamos" con el 911 al final, banner sin internet | A | ✅ #4 |
| P-55 | "¿Estás bien?" (09) sobre `errorContainer`, "Estoy bien" 120 dp, "Necesito ayuda" outlined 72 dp | A | ✅ #3 |
| P-56 | "Pidiendo ayuda" (10–11): lista de pasos con estado, contador de segundos de la llamada, banner sin señal, hoja de cancelar | A | ✅ #9; el paso del 911 se agregó con P-12 y el aviso sin señal con P-31 |
| P-57 | Finales (12–13): "Ayuda en camino" y "Nadie atendió — Llamá al 911" (re-dispara la llamada de emergencia) | A | ✅ #9; textos para "emergencias", "sin señal" y "cancelada con falsa alarma" agregados con P-12/P-15. Hoy los títulos son "Matías se enteró" y "Nadie confirmó" (P-13, P-34) |
| P-58 | **Historial** (14): resumen, cards por evento, estado vacío. Hoy es un stub | A | ✅ rama `feature/p58-historial`: `HistorialScreen`, `DetalleEventoScreen` y `HistorialViewModel` con tests. Después de la prueba en el celular (P-78) se ordenó por día ("Hoy", "Ayer", "Martes 24 de noviembre"), con la hora y el resultado como título para que no se amontone con letra grande |
| P-59 | **Ajustes** (15): sensibilidad, tiempo para responder y número de emergencia con `SegmentedButton`, switch de detección, flash, vista previa del SMS, probar alerta | A | ✅ #2. Después de la prueba en el celular (P-78), la opción elegida va rellena con el color principal y en negrita: con el fondo apenas más oscuro no se distinguía |
| P-60 | Confirmaciones con `ModalBottomSheet` (80 dp) en lugar de `AlertDialog` | B | ✅ rama `feature/p37-…`: componente `HojaConfirmacion` (botones de 80 dp) en pedir ayuda, cancelar la alerta, pausar la detección y borrar un contacto. No queda ningún `AlertDialog` |
| P-61 | Si `POST_NOTIFICATIONS` está denegado, la pantalla de alerta no aparece con el teléfono bloqueado (la escalada igual corre). Mostrarlo como permiso esencial | B | ✅ rama `feature/p03-…`: aviso en Inicio con acceso directo si las notificaciones o el canal de la alerta están apagados, o si falta la pantalla completa (Android 14+), con `ProblemaAlertaTest`. "Esencial" en la pantalla de permisos. Rama `feature/p02-…`: con el permiso **"Mostrar sobre otras apps"** la alerta se abre encima de la app en uso (antes llegaba como notificación emergente) |
| P-62 | Pasada de accesibilidad: TalkBack en todos los controles, fuente del sistema al 200 % sin cortes, contraste ≥ 4,5:1, estados con texto + ícono | B | ✅ flechas de 56 dp, colores del tema, contraste verificado por test. Prueba manual (P-78): TalkBack lee todo; con letra y zoom al máximo se arreglaron "¿Estás bien?" (botones siempre visibles), las opciones de Configuración (en columna si no entran) y "A quién avisamos" |

### 5.5 Calidad, documentación y entrega

| ID | Tarea | Prioridad | Estado |
|---|---|---|---|
| P-70 | Tests JUnit del detector con datos simulados y los grabados en P-03 (caída real, teléfono que cae solo, sentarse de golpe, caminar, vehículo) | A | ✅ rama `feature/p03-…`: `DetectorCaidasTest` (27 casos simulados), `DetectarCaidaUseCaseTest` y `GrabacionesDetectorTest`, que lee los CSV de P-03 a 25 Hz. Rama `feature/p03-grabaciones`: 5 de sus 6 tests corren con datos reales. El del colectivo queda listo e ignorado hasta que se grabe (trabajo futuro) |
| P-71 | Tests de `PoliticaDeEscalamiento` con fakes y tiempo virtual: atiende el 1.º, atiende el 3.º, nadie atiende → 911, 0 contactos → 911, solo emergencias → 911, sin señal → reintentos, cancelar en cada paso. Objetivo: cobertura ≥ 80 % del dominio (RNF10) | A | ✅ rama `feature/p10-…`: `PoliticaDeEscalamientoTest` (15) y `EscalarAlertaUseCaseTest` (12). Los casos de "OK" por SMS y reintento con WorkManager van con P-13, P-34 y P-32. La cobertura no se midió (sumar JaCoCo con P-74) |
| P-72 | Tests de `ConstruirMensajeSms`, validador de teléfono y casos de uso de contactos | B | ✅ rama `feature/p03-…`: `ValidadorTelefonoTest` y `GestionarContactosUseCaseTest` (incluye `CambiarMonitoreoUseCase`). El validador ahora rechaza letras: antes "abc12345678" pasaba como válido |
| P-73 | Tests de UI con Compose UI Test para "¿Estás bien?" y onboarding | C | ✅ `app/src/androidTest`: `EstasBienScreenTest` (6) y `OnboardingScreenTest` (4). Corren en el emulador, no en GitHub Actions |
| P-74 | GitHub Actions: compilar y correr los tests en cada PR | B | ✅ `.github/workflows/android.yml` (tests + debug y release), en verde en el PR de `feature/p37-…`. Sin JaCoCo (trabajo futuro) |
| P-75 | Commitear `app/schemas/` (esquema exportado de Room) | B | ✅ |
| P-76 | Actualizar `README.md` (decisiones de §2, estructura, versiones, cómo probar sin generar llamadas reales al 911) y `CONTRIBUTING.md` | B | ✅ base en #5 y cierre en `docs/cierre`: estado de los RF, flujo de uso, tests, problemas del emulador |
| P-77 | Documentar en la entrega: restricción del 911 (§3), heurística de "atendió", cambio de 5 a 3 contactos, fabricantes que matan servicios (Xiaomi, Samsung) y pasos para excluir la app | B | ✅ `LIMITACIONES.md` (restricción del 911, "atendió", fabricantes con los pasos para excluir la app, emulador) y `DECISIONES.md` |
| P-78 | Prueba de punta a punta en un dispositivo real de gama baja: pantalla bloqueada, reinicio, modo avión, sin chip | A | ✅ rama `docs/p78-prueba-celular`: planilla completa en `LIMITACIONES.md` (Samsung A70, Android 11, 26–28/11). Encontró y se arreglaron: contestador que frenaba la cascada, botones fuera de pantalla con letra grande, 911 que pedía desbloquear, botón del 911 que faltaba sin señal, alerta como notificación con otra app abierta |

---

## 6. Riesgos

| Riesgo | Impacto | Mitigación |
|---|---|---|
| El 911 no puede llamarse solo (§3) | Una persona inconsciente sin contactos que atiendan no llega al 911 | Spike P-01; opción B; 2.º SMS (hecho); documentar |
| Llamadas automáticas falsas al 911 | Uso indebido de un servicio público | Cuenta regresiva, cascada previa, confirmación por "OK", modo prueba sin llamadas, `ACTION_DIAL` (nunca llama solo), nunca probar contra el 911 real |
| Buzón de voz cuenta como "atendió" | La cascada se corta sin que nadie se entere | ✅ Resuelto: una llamada "atendida" ya no frena la cascada; solo frena que el contacto llame (§4.3) |
| No se puede cortar una llamada a los 30 s | La cascada demora más | ✅ Resuelto: se corta con `endCall` (P-02), probado en Samsung A70. Primero a los 20 s; después a los 40 s para que quien atiende pueda hablar |
| "Fuera de servicio" momentáneo saltea la cascada | Se va al 911 sin llamar a los contactos | Validar en P-01; con P-31 esperar unos segundos a que vuelva la señal antes de decidir |
| Fabricantes que matan el servicio | La detección se detiene sin aviso | Exclusión de batería, `START_STICKY`, reinicio al encender, aviso en Inicio si el servicio no corre |
| Umbrales mal calibrados | Falsas alarmas o caídas no detectadas | P-03 (giro mínimo ya calibrado con grabaciones reales), sensibilidad configurable. Las caídas se grabaron con una persona joven sobre un colchón: validar con más casos |
| Permisos restringidos en Play Store (SMS, registro de llamadas, `RECEIVE_SMS`, rol de teléfono) | No se puede publicar | Distribución por APK (ya fuera de alcance en el PDF) |

---

## 7. Orden sugerido para lo que falta

1. ✅ **Antes de la defensa**: P-78 en un celular real, la batería (P-38) y las grabaciones de P-03. Falta solo grabar el colectivo.
2. **Spikes** P-01 y P-02. Sus resultados definen §3 y §4.3.
3. **Escalada, segunda parte**: P-13 (≥ 10 s + "OK") junto con P-34.
4. **Datos**: el resto de P-30 (paso actual, duración, cola de SMS, `lookupKey`) y con eso P-14, el resto de P-35 y P-32.
5. **Accesibilidad**: P-60, P-62.
6. **Tests**: JaCoCo para medir la cobertura (RNF10).

## 8. Preguntas abiertas

- ¿La cátedra acepta el cambio de 5 a 3 contactos y de flujo respecto de la preentrega?
- ¿La cátedra exige DI manual o se puede mantener Hilt?
- Si el spike confirma que el 911 automático solo es posible como app de teléfono predeterminada, ¿el equipo asume ese costo o se documenta la limitación?
