# Pendientes de implementación — EstoyBien

Estado al 19/10/2026, rama `feature/arquitectura-base`. Fuentes: preentrega (PDF, Etapa 1), `README.md` y el handoff de Claude Design (`claude_handoff.md`).

Este documento lista **todo lo que falta** para cerrar la v1. Primero fija las decisiones de producto donde el PDF y el handoff se contradicen y después detalla las tareas por capa. Cada tarea tiene un ID (`P-xx`) para convertirla en issue.

---

## 1. Dónde estamos

El proyecto compila (`./gradlew :app:assembleDebug`) y tiene la arquitectura completa en tres capas:

| Capa | Hecho | Falta |
|---|---|---|
| Dominio | Modelos, interfaces de repositorio, detector (máquina de estados), casos de uso de perfil, contactos, monitoreo, detección, envío y resolución de la alerta, `CoordinadorAlerta` (cuenta regresiva) | Escalamiento al 911, persistencia del paso, SMS de falsa alarma, alerta manual, tests |
| Datos | Room (perfil, contactos, eventos, intentos), DataStore, sensores, Activity Recognition, ubicación, SMS, llamadas + registro de llamadas, alarma/vibración/flash, agenda | Estado de la señal celular, WorkManager, recepción de SMS "OK", llamada de emergencia, migración del esquema |
| Presentación | Tema, servicio en primer plano, notificaciones, reinicio al encender, navegación, permisos, perfil, contactos, inicio, alerta (3 vistas) | Historial y Ajustes (hoy son stubs), rediseño según el handoff, pantallas del 911 y sin señal |
| Calidad | — | Tests, CI, README, prueba en dispositivo real |

> Nada de lo implementado se probó todavía en un dispositivo. Los accesos al teléfono (sensores, SMS, llamadas) requieren validación manual.

---

## 2. Decisiones de producto

El 911 es un requisito **obligatorio** (decisión del equipo). En lo demás tomé la opción que mejor cumple los RF/RNF con el criterio de "funcionar lo mejor posible sin internet y sin señal".

| Tema | PDF | Handoff | **Decisión** | Motivo |
|---|---|---|---|---|
| Escalamiento final | No hay 911 | `ACTION_DIAL` al 911 | **911 obligatorio** si nadie atiende o no hay contactos (ver §3) | Requisito del equipo |
| Flujo de la alerta | Sin respuesta → solo SMS; "Me caí" → llamadas | Siempre SMS + llamadas + 911 | **Siempre SMS + llamadas + 911**, tanto con "Necesito ayuda" como sin respuesta | Si la persona está inconsciente es cuando más se necesita la llamada y el 911 |
| Cantidad de contactos | 1 a 5 | 1 a 3 | **1 a 3** (constante `MAX_CONTACTOS`) | Con 30 s por llamada, 5 contactos demoran 2,5 min el 911; con 3, 1,5 min. Justificar el cambio en la entrega final |
| Carga de contactos | Manual o agenda | Solo agenda | **Agenda (principal) + carga manual** | Si la agenda está vacía o el familiar no está agendado, la persona no queda bloqueada |
| SMS de designación | No | Sí | **Sí** | Avisa al familiar y detecta números inválidos antes de una emergencia real |
| Respuesta "OK" del contacto | No | Texto del SMS lo pide, sin lógica | **Sí: leer el SMS "OK" (`RECEIVE_SMS`)** | Es la única confirmación confiable de que el contacto se enteró (ver riesgo de buzón de voz) |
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
| Nombre | EstoyBien | Cuidado | **Decidir en equipo** | Afecta textos de SMS, nombre del paquete no |
| Ramas | `develop` + feature | GitHub Flow | **Decidir en equipo** y actualizar `CONTRIBUTING.md` | — |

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
| **A. Marcador del sistema** | `ACTION_CALL` al 911 → el sistema muestra el marcador de emergencia con el número cargado, sobre la pantalla de bloqueo. Alarma sonando, pantalla encendida | No: falta un toque | Bajo | Si la persona está inconsciente, no llama nadie al 911 (el 2.º SMS a los contactos lo mitiga) |
| **B. App de teléfono predeterminada** | La persona elige EstoyBien como su app de teléfono (`RoleManager.ROLE_DIALER`). Entonces `TelecomManager.placeCall` al 911 sale solo | Sí | **Alto**: hay que implementar un `InCallService` con toda la interfaz de llamadas (entrantes, salientes, en curso) porque reemplaza a la app de teléfono del celular | La persona pierde su app de teléfono habitual; cualquier error en nuestra UI de llamadas la deja sin poder atender a nadie. La operadora del 911 escucha silencio si la persona no puede hablar |
| **C. Híbrida** | B si la persona aceptó el rol; A si no | Solo con el rol | Alto (igual que B) | Los de B, opcionales para el usuario |

### 3.3 Recomendación

1. **Hacer primero el spike P-01** para confirmar en 2 dispositivos (uno Android 10, otro 14+) qué pasa con A y con B.
2. **Implementar A como base** (obligatoria, funciona en todos los teléfonos).
3. **Implementar B solo si el spike confirma que funciona y el equipo acepta el costo.** Si no, documentarlo como limitación de plataforma en la entrega final, igual que en el PDF.
4. En ambos casos:
   - Antes de marcar, enviar el **2.º SMS** a los contactos ("nadie atendió, se está llamando al 911" + ubicación).
   - **Activar el altavoz** durante la llamada al 911 y a los contactos: el teléfono puede haber quedado lejos de la persona.
   - El número es configurable: **911 o 107 (SAME)**.
   - Registrar el intento en el historial (tipo `EMERGENCIA`).

### 3.4 Cuándo se escala al 911

- Nadie atendió en la cascada (o nadie confirmó "OK", ver §4.3).
- **No hay contactos cargados**: se salta la cascada y se va directo al 911.
- **No hay servicio del operador pero sí "solo emergencias"**: las llamadas a emergencias pueden salir por la red de cualquier operador aunque el chip no tenga señal propia. En ese caso se saltan los SMS y las llamadas a contactos (que no pueden salir) y se va directo al 911. Validar en P-01.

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

- **Leer el estado de la señal** (`TelephonyCallback.ServiceStateListener` / `PhoneStateListener.LISTEN_SERVICE_STATE`) para decidir el paso: con servicio, solo emergencias o sin servicio.
- **SMS pendientes**: se encolan en Room y se envían con WorkManager. Reintentar cada 10 s los primeros 10 min y después cada 1 min hasta 2 h. Además, **reintentar de inmediato cuando la señal vuelve** (escuchando el cambio de estado). Los que salen tarde llevan el sufijo `(enviado con demora, alerta de las HH:mm)`.
- **Ubicación sin bloquear el SMS**: esperar al GPS como máximo 10 s. Si no llega, enviar el SMS con "ubicación no disponible" y mandar un **SMS de seguimiento** con la ubicación cuando aparezca (hasta 2 min).
- **Sin señal**: la pantalla muestra "No hay señal de celular. Reintentamos solos. Si podés, acercate a una ventana" y la alarma sigue sonando para que alguien cercano escuche.
- **Sin internet** no cambia nada para el usuario; Inicio muestra el banner informativo del handoff (pantalla 08).

### 4.3 Saber si el contacto se enteró

Android no informa si atendieron. La heurística actual (duración > 0 s en el registro de llamadas) cuenta el **buzón de voz como atendida**, y el umbral de 10 s del handoff no lo resuelve: un buzón dura más de 10 s.

Propuesta:
1. Considerar **atendida** una llamada que pasó a descolgada y duró **10 s o más** (handoff).
2. Cortar la cascada en ese caso, pero **si en 3 min no llega un SMS "OK"** de ningún contacto, continuar con el siguiente contacto y finalmente con el 911.
3. Un SMS "OK" (o cualquier respuesta) de un contacto avisado **corta todo el escalamiento** en cualquier momento.

Requiere `RECEIVE_SMS` y un `BroadcastReceiver` de `SMS_RECEIVED` que compare el remitente con los contactos de la alerta en curso. Funciona sin internet.

---

## 5. Tareas pendientes

Prioridad: **A** = necesaria para cumplir los RF; **B** = RNF o calidad; **C** = mejora.

### 5.1 Validaciones previas

| ID | Tarea | Prioridad |
|---|---|---|
| P-01 | **Spike del 911** en 2 dispositivos reales: `ACTION_CALL` al 911/107, `placeCall` con y sin `ROLE_DIALER`, marcador sobre la pantalla de bloqueo, llamada en modo "solo emergencias", altavoz automático. Usar un número de prueba en lugar del 911 donde sea posible y **no generar llamadas reales a emergencias** | A |
| P-02 | Spike de llamadas a contactos: ¿se puede cortar a los 30 s? (`TelecomManager.endCall` necesita `ANSWER_PHONE_CALLS` y puede no funcionar en Android 10+). Medir cuándo el buzón de voz atiende en los operadores locales | A |
| P-03 | Spike de detección: grabar lecturas reales (caídas sobre colchón, sentarse de golpe, dejar caer el teléfono, caminar, colectivo) para calibrar umbrales y usarlas como datos de test | A |

### 5.2 Dominio

| ID | Tarea | Prioridad |
|---|---|---|
| P-10 | Reemplazar `EnviarAlertaUseCase` por una **`PoliticaDeEscalamiento`** pura con los pasos `EnviandoSms → Llamando(contacto) → Emergencia → Finalizada`, que decide el siguiente paso según el resultado del anterior y el estado de la señal | A |
| P-11 | Unificar el flujo: "Necesito ayuda" y "sin respuesta" disparan la misma escalada (SMS + llamadas + 911). Eliminar `ModoAlerta` | A |
| P-12 | Paso **Emergencia** (911/107) con 2.º SMS previo; ir directo si hay 0 contactos o si la red está en "solo emergencias" | A |
| P-13 | Llamadas con tope de 30 s, criterio de "atendió" ≥ 10 s y confirmación por SMS "OK" (§4.3) | A |
| P-14 | **Persistir el paso actual** en cada transición y retomar la alerta al reiniciar el proceso o el teléfono | A |
| P-15 | Cancelar en cualquier paso → SMS de falsa alarma a los contactos ya avisados | A |
| P-16 | Alerta **manual** (`OrigenAlerta.MANUAL`) que salta la cuenta regresiva | A |
| P-17 | Textos de SMS del handoff (designación, alerta, nadie atendió, falsa alarma, demora, seguimiento de ubicación) en `ConstruirMensajeSms`, con nombre y datos médicos del perfil | A |
| P-18 | `MAX_CONTACTOS = 3` y validaciones correspondientes en `GestionarContactosUseCase` | A |
| P-19 | Cuenta regresiva 15/20/30 s, por defecto 20 | B |
| P-20 | Modo prueba: recorre el flujo sin enviar ni llamar y se guarda con `esPrueba = true` | B |

### 5.3 Datos

| ID | Tarea | Prioridad |
|---|---|---|
| P-30 | Migrar el esquema de Room: `AlertaEntity` (origen, paso actual, estado, resultado, contacto que atendió, ubicación, `esPrueba`), `IntentoContactoEntity` (tipo `SMS/LLAMADA/EMERGENCIA`, duración), cola de SMS pendientes, `lookupKey` en contactos. Como no hay versión publicada, se puede rehacer la versión 1 | A |
| P-31 | `EstadoSenalRepository`: con servicio / solo emergencias / sin servicio, como `StateFlow` | A |
| P-32 | Envío de SMS con **WorkManager** + reintento al volver la señal (§4.2). Agregar la dependencia `androidx.work` | A |
| P-33 | Llamada de emergencia (opción A y, si se aprueba, B) y activación del altavoz | A |
| P-34 | Receptor de SMS "OK" (`RECEIVE_SMS`) | A |
| P-35 | Contactos desde la agenda con `READ_CONTACTS`: búsqueda, `lookupKey`, revalidación al abrir la app; mantener la carga manual | A |
| P-36 | Ubicación con espera máxima de 10 s y SMS de seguimiento si llega después | B |
| P-37 | DataStore: `onboardingCompleto`, `numeroEmergencia` ("911"/"107"), `segundosEspera`; quitar `textoSms` editable (los textos pasan a ser fijos) | B |
| P-38 | Liberar el wake lock al pausar el monitoreo y revisar el consumo (RNF03/RNF08: ≤ 5 % en 8 h) | B |

### 5.4 Presentación

| ID | Tarea | Prioridad |
|---|---|---|
| P-50 | **Tema** según el handoff §5.2–5.4: paleta, tipografía (Roboto Mono para números y horas), formas pill, tamaños de 120/96/72/56 dp | A |
| P-51 | **Quitar la barra inferior**: Inicio es el centro y las demás pantallas tienen flecha atrás de 56 dp | A |
| P-52 | Onboarding: Bienvenida + 4 pantallas de permiso con barra de progreso + "Permiso rechazado" (pantallas 01–03). Incluir `READ_CONTACTS`, `RECEIVE_SMS` y la **exclusión de optimización de batería** | A |
| P-53 | Contactos (pantallas 04–06): cargando, agenda vacía (`ACTION_INSERT`), lista con buscador, orden de toque, "Listo (N)", snackbar al 4.º. Envía el SMS de designación al guardar | A |
| P-54 | Inicio (07–08): saludo por horario, estado protegida/pausada, **botón "Pedir ayuda" + hoja de confirmación**, "A quién avisamos" con el 911 al final, banner sin internet | A |
| P-55 | "¿Estás bien?" (09) sobre `errorContainer`, "Estoy bien" 120 dp, "Necesito ayuda" outlined 72 dp | A |
| P-56 | "Pidiendo ayuda" (10–11): lista de pasos con estado, contador de segundos de la llamada, banner sin señal, hoja de cancelar | A |
| P-57 | Finales (12–13): "Ayuda en camino" y "Nadie atendió — Llamá al 911" (re-dispara la llamada de emergencia) | A |
| P-58 | **Historial** (14): resumen, cards por evento, estado vacío. Hoy es un stub | A |
| P-59 | **Ajustes** (15): sensibilidad, tiempo para responder y número de emergencia con `SegmentedButton`, switch de detección, flash, vista previa del SMS, probar alerta. Hoy es un stub | A |
| P-60 | Confirmaciones con `ModalBottomSheet` (80 dp) en lugar de `AlertDialog` | B |
| P-61 | Si `POST_NOTIFICATIONS` está denegado, la pantalla de alerta no aparece con el teléfono bloqueado (la escalada igual corre). Mostrarlo como permiso esencial | B |
| P-62 | Pasada de accesibilidad: TalkBack en todos los controles, fuente del sistema al 200 % sin cortes, contraste ≥ 4,5:1, estados con texto + ícono | B |

### 5.5 Calidad, documentación y entrega

| ID | Tarea | Prioridad |
|---|---|---|
| P-70 | Tests JUnit del detector con datos simulados y los grabados en P-03 (caída real, teléfono que cae solo, sentarse de golpe, caminar, vehículo) | A |
| P-71 | Tests de `PoliticaDeEscalamiento` con fakes y tiempo virtual: atiende el 1.º, atiende el 3.º, nadie atiende → 911, 0 contactos → 911, solo emergencias → 911, sin señal → reintentos, cancelar en cada paso, "OK" por SMS. Objetivo: cobertura ≥ 80 % del dominio (RNF10) | A |
| P-72 | Tests de `ConstruirMensajeSms`, validador de teléfono y casos de uso de contactos | B |
| P-73 | Tests de UI con Compose UI Test para "¿Estás bien?" y onboarding | C |
| P-74 | GitHub Actions: compilar y correr los tests en cada PR | B |
| P-75 | Commitear `app/schemas/` (esquema exportado de Room) | B |
| P-76 | Actualizar `README.md` (decisiones de §2, estructura, versiones, cómo probar sin generar llamadas reales al 911) y `CONTRIBUTING.md` | B |
| P-77 | Documentar en la entrega: restricción del 911 (§3), heurística de "atendió", cambio de 5 a 3 contactos, fabricantes que matan servicios (Xiaomi, Samsung) y pasos para excluir la app | B |
| P-78 | Prueba de punta a punta en un dispositivo real de gama baja: pantalla bloqueada, reinicio, modo avión, sin chip | A |

---

## 6. Riesgos

| Riesgo | Impacto | Mitigación |
|---|---|---|
| El 911 no puede llamarse solo (§3) | Una persona inconsciente sin contactos que atiendan no llega al 911 | Spike P-01; opción B; 2.º SMS; documentar |
| Llamadas automáticas falsas al 911 | Uso indebido de un servicio público | Cuenta regresiva, cascada previa, confirmación por "OK", modo prueba sin llamadas, nunca probar contra el 911 real |
| Buzón de voz cuenta como "atendió" | La cascada se corta sin que nadie se entere | Umbral de 10 s + confirmación por SMS "OK" (§4.3) |
| No se puede cortar una llamada a los 30 s | La cascada demora más | Spike P-02; el operador suele derivar al buzón entre 20 y 30 s |
| Fabricantes que matan el servicio | La detección se detiene sin aviso | Exclusión de batería, `START_STICKY`, reinicio al encender, aviso en Inicio si el servicio no corre |
| Umbrales mal calibrados | Falsas alarmas o caídas no detectadas | P-03, sensibilidad configurable |
| Permisos restringidos en Play Store (SMS, registro de llamadas, `RECEIVE_SMS`, rol de teléfono) | No se puede publicar | Distribución por APK (ya fuera de alcance en el PDF) |

---

## 7. Orden sugerido

1. **Spikes** P-01, P-02 y P-03. Sus resultados definen §3 y §4.3.
2. **Dominio**: P-10 a P-18 con sus tests (P-70, P-71). Se puede hacer sin dispositivo.
3. **Datos**: P-30 a P-35.
4. **Flujo crítico en UI**: P-55, P-56, P-57, P-54.
5. **Configuración**: P-52, P-53, P-58, P-59.
6. **Tema y accesibilidad**: P-50, P-51, P-60, P-62.
7. **Cierre**: P-74 a P-78.

## 8. Preguntas abiertas

- ¿La cátedra acepta el cambio de 5 a 3 contactos y de flujo respecto de la preentrega?
- ¿La cátedra exige DI manual o se puede mantener Hilt?
- Si el spike confirma que el 911 automático solo es posible como app de teléfono predeterminada, ¿el equipo asume ese costo o se documenta la limitación?
- Nombre definitivo: EstoyBien o Cuidado.
