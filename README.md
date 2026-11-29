# EstoyBien — Detección de caídas para adultos mayores

App Android que detecta caídas de adultos mayores (+60) y de personas con movilidad reducida, le pregunta a la persona si está bien y, si no responde o pide ayuda, avisa a sus contactos de emergencia por SMS y llamada, con su ubicación.

Trabajo Práctico Obligatorio — **Desarrollo de Aplicaciones I**, UADE (Facultad de Ingeniería y Cs. Exactas), 2.º cuatrimestre 2026.

## Integrantes

| Nombre | Rol principal | GitHub |
| --- | --- | --- |
| Matías Germán Gómez | Arquitectura, UI e integración | [@Matias-G-Gomez](https://github.com/Matias-G-Gomez) |
| Jonathan Gastón Dominguez | Flujo de la alerta y persistencia | [@jonathangd9700](https://github.com/jonathangd9700) |
| Matías Marcon | Sensores, dispositivo y calidad | [@MarconMatias](https://github.com/MarconMatias) |

## Qué hace la app

| Requisito | Qué hace | Estado |
| --- | --- | --- |
| **RF01** Perfil y contactos | La persona carga su nombre y datos médicos opcionales, y elige hasta **3** contactos de emergencia (desde la agenda o a mano) en orden de prioridad | ✅ Implementado |
| **RF02** Detección en segundo plano | Acelerómetro + giroscopio detectan caída libre → impacto → inactividad. Activity Recognition descarta los picos yendo en un vehículo. Funciona con la app cerrada y la pantalla bloqueada | ✅ Implementado · ⚠️ Calibrado con pocas grabaciones reales; el colectivo queda como trabajo futuro (ver [LIMITACIONES.md](docs/LIMITACIONES.md#de-la-detección)) |
| **RF03** Confirmación | Pantalla completa "¿Estás bien?" con cuenta regresiva (15/20/30 s), alarma, vibración y flash. También se puede **pedir ayuda a mano** desde Inicio | ✅ Implementado |
| **RF04** Alerta a contactos | SMS a todos (mensaje, hora, link de ubicación y datos médicos) → a los 5 s como máximo, llamada en cascada del contacto 1 al 3 (40 s cada una, con altavoz) → si ningún contacto llama, 2.º SMS y botón "Llamar al" **911 / 107**, pausa de 20 s y **2.ª vuelta** de llamadas. Si un **contacto llama**, la cascada se frena y la app **atiende sola** (sin altavoz en Samsung). Si alguno atendió pero nadie llamó, el final dice "Juan atendió" y sigue ofreciendo el 911. Al cancelar, SMS de falsa alarma. Todo queda en el historial | ✅ Implementado · ⚠️ Android no distingue a una persona de un contestador (ver [LIMITACIONES.md](docs/LIMITACIONES.md)) |

**Probado en un celular real** (Samsung Galaxy A70, Android 11): 21 casos, del bloqueo de pantalla al modo avión, sin chip, TalkBack y letra al máximo. Con la detección activa, la app gastó **4 % de batería en 10 h 57 min** (objetivo: ≤ 5 % en 8 h). Resultados en [docs/LIMITACIONES.md](docs/LIMITACIONES.md#prueba-en-un-celular-real-p-78).

### Cómo se usa

```mermaid
flowchart LR
    A["Primer uso<br/>permisos · perfil · contactos"] --> I["Inicio"]
    I -- "⚙️" --> C["Configuración"]
    I -- "Cambiar" --> K["Contactos"]
    I -- "Ver avisos anteriores" --> H["Avisos anteriores"]
    I -- "Pedir ayuda" --> P["Pidiendo ayuda"]
    S["Caída detectada<br/>(app cerrada)"] --> E["¿Estás bien?"]
    C -- "Probar alerta" --> E
    E -- "Necesito ayuda /<br/>sin respuesta" --> P
    E -- "Estoy bien" --> F["Resultado"]
    P --> F
```

Inicio es el centro de la app (no hay barra inferior): desde ahí se llega a todo y las demás pantallas tienen flecha para volver.

### Capturas

Tomadas en el Samsung Galaxy A70 (Android 11), con un contacto de prueba y datos médicos inventados.

**Primer uso**

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/capturas/01-bienvenida.jpg" width="220" alt="Bienvenida: qué hace la app"><br><sub>Bienvenida: qué hace la app</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/02-permisos.jpg" width="220" alt="Permisos, de a uno y explicados"><br><sub>Permisos, de a uno y explicados</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/03-perfil.jpg" width="220" alt="Perfil y datos médicos opcionales"><br><sub>Perfil y datos médicos opcionales</sub></td>
  </tr>
</table>

**Todos los días**

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/capturas/04-inicio.jpg" width="220" alt="Inicio: estado de la detección y "Pedir ayuda""><br><sub>Inicio: estado de la detección y "Pedir ayuda"</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/05-pedir-ayuda.jpg" width="220" alt="Confirmación antes de pedir ayuda"><br><sub>Confirmación antes de pedir ayuda</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/06-configuracion.jpg" width="220" alt="Configuración: la opción elegida bien marcada"><br><sub>Configuración: la opción elegida bien marcada</sub></td>
  </tr>
</table>

**La alerta**

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/capturas/08-estas-bien.jpg" width="220" alt=""¿Estás bien?" con cuenta regresiva"><br><sub>"¿Estás bien?" con cuenta regresiva</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/09-falsa-alarma.jpg" width="220" alt=""Estoy bien": no se avisa a nadie"><br><sub>"Estoy bien": no se avisa a nadie</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/10-pidiendo-ayuda.jpg" width="220" alt="SMS enviado y llamada en curso, con el 911 a mano"><br><sub>SMS enviado y llamada en curso, con el 911 a mano</sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/capturas/11-segunda-vuelta.jpg" width="220" alt="Nadie confirmó en la 1.ª vuelta: se vuelve a llamar"><br><sub>Nadie confirmó en la 1.ª vuelta: se vuelve a llamar</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/12-se-entero.jpg" width="220" alt="Un contacto llamó: la app atendió sola"><br><sub>Un contacto llamó: la app atendió sola</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/13-atendio.jpg" width="220" alt="El contacto atendió pero no llamó"><br><sub>El contacto atendió pero no llamó</sub></td>
  </tr>
</table>

**Después**

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/capturas/14-nadie-confirmo.jpg" width="220" alt="Nadie confirmó: botón "Llamar al 911""><br><sub>Nadie confirmó: botón "Llamar al 911"</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/07-mensaje-sms.jpg" width="220" alt="El SMS que reciben los contactos"><br><sub>El SMS que reciben los contactos</sub></td>
    <td align="center" width="33%"><img src="docs/capturas/15-historial.jpg" width="220" alt="Avisos anteriores, agrupados por día"><br><sub>Avisos anteriores, agrupados por día</sub></td>
  </tr>
</table>

## Valor y viabilidad

### El problema en números

- Las caídas son la **segunda causa mundial de muerte por traumatismos involuntarios**, y las tasas de mortalidad más altas corresponden a los **mayores de 60 años**. Se estiman **684.000 muertes por año** y **37,3 millones de caídas** que necesitan atención médica ([OMS](https://www.who.int/es/news-room/fact-sheets/detail/falls)).
- Lo que más empeora una caída es **quedarse en el piso sin poder pedir ayuda** (el *long lie*, una hora o más): se asocia con lesiones graves, internación y pase a cuidados de largo plazo. En un estudio con personas de más de 90 años, los botones de alarma **no se usaron en la mayoría** de esas caídas ([Fleming y Brayne, BMJ 2008](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC2590903/)).
- En Argentina, más del 15 % de la población tiene 60 años o más ([iProfesional, 2026](https://www.iprofesional.com/management/458585-costo-de-vivir-conectados-como-celulares-afectan-concentracion-vinculos-inclusion-digital)), y dentro de ese grupo los de 75 o más pasaron del 23,7 % al 30,3 % entre 1980 y 2022 ([INDEC, Dosier personas mayores 2026](https://www.indec.gob.ar/ftp/cuadros/poblacion/dosier_personas_mayores_2026.pdf)).
- El celular ya está en sus manos: **casi 88 de cada 100 personas mayores usan celular** ([INDEC, Dosier 2025, vía El Observador](https://www.elobservador.com.uy/argentina/zoom/tres-cada-cuatro-argentinos-no-pueden-mantener-el-foco-mirar-el-celular-n6052799/amp)).

### Impacto social

**Problema → Usuario → Solución → Valor:** una caída sin testigos demora la ayuda → personas mayores o con movilidad reducida que pasan tiempo solas → una app que detecta la caída, pregunta y avisa sola con la ubicación → **menos tiempo en el piso** y más autonomía para seguir viviendo solo, con la familia tranquila.

- **No depende de que la persona apriete un botón**: si está desmayada, la app avisa igual. Es justo el caso en que fallan los botones de pánico.
- **Usa lo que ya tiene**: el celular y su línea. Funciona sin internet, con texto grande, dos botones y alarma fuerte.
- **Los contactos no instalan nada**: reciben un SMS con la ubicación y una llamada, y si llaman, la app atiende sola.

### Viabilidad comercial

| Alternativa actual | Costo | Qué le falta |
| --- | --- | --- |
| Teleasistencia domiciliaria | ~25 USD por mes en América Latina ([BID](https://blogs.iadb.org/salud/es/?p=11720)) | Abono mensual; el botón hay que apretarlo y llevarlo puesto |
| Botón de pánico | Desde ~$69.000 en una cadena de electrodomésticos ([Frávega](https://www.fravega.com/p/boton-de-panico-y-ayuda-gadnic-safe-ancianos-mayores-apto-ducha-modulo-pulsera-990282167/)) | Hay que apretarlo; no detecta la caída |
| Reloj inteligente con detección de caídas | Alto; muchas familias no pueden pagarlo | Un dispositivo más para cargar y aprender a usar |
| **EstoyBien** | **Sin hardware ni abono**: usa los SMS y llamadas del plan | Depende del celular (ver [limitaciones](docs/LIMITACIONES.md)) |

Modelos posibles para una versión comercial:

1. **Gratis para la familia (freemium)**: la detección y los avisos son siempre gratis. Una versión paga suma un panel para que los familiares vean el historial y el estado del celular (batería, detección activa).
2. **Convenios B2B2C**: obras sociales, prepagas y **PAMI**, que ya tiene un [Programa de Teleasistencia domiciliaria para Personas Mayores](https://e-legis-ar.msal.gov.ar/legisalud/migration/pdf/pamires1617_2021.pdf). Para ellas es un complemento de bajo costo que se instala en celulares que los afiliados ya tienen.
3. **Municipios**: hay municipios que ya entregan botones de pánico a personas mayores que viven solas ([Guaymallén, 2026](https://www.sitioandino.com.ar/departamentales/guaymallen-implementa-un-boton-panico-asistir-al-adulto-mayor-n5719000)). La app podría avisar también a su centro de monitoreo.
4. **Empresas de teleasistencia y residencias**: como una "pulsera" más, sin costo de hardware.

El costo de operar la v1 es casi nulo: no hay servidores. Un modelo pago agregaría un backend (ver abajo), y con él costos de infraestructura, protección de datos de salud y soporte.

## ¿Y el backend?

EstoyBien **no tiene un servidor propio, a propósito**. En una emergencia la app no puede depender de internet, de una API caída o de una cuenta: tiene que funcionar en un sótano, sin datos móviles, con un celular de gama baja.

Lo que en otra app haría el backend acá lo hacen estos componentes:

| Necesidad | Quién la resuelve |
| --- | --- |
| Estar "siempre encendido" | `MonitoreoService`: servicio en primer plano que corre todo el día, incluso con la app cerrada y después de reiniciar |
| Fuente de verdad de los datos | Room (perfil, contactos, historial) y DataStore (ajustes), en el celular |
| Comunicación con los contactos | La **red celular**: SMS (`SmsManager`) y llamadas (`TelecomManager`), sin internet |
| Ubicación y actividad | **Google Play Services** (Fused Location y Activity Recognition) y el GPS, que no necesita datos |
| Emergencias | El marcador del sistema con el 911 o el 107 |

Por eso no se usa Retrofit: el enunciado lo pide "cuando exista comunicación remota", y en la v1 no la hay. Un **backend futuro** tendría sentido para el modelo comercial: un panel web para familias u obras sociales, con Retrofit en la app y Room como caché local (Offline First: la alerta nunca esperaría al servidor). Queda como [trabajo futuro](docs/LIMITACIONES.md#trabajo-futuro). El diagrama de topología está en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md#topología).

## Instalar sin Android Studio

1. Entrar a [Releases](https://github.com/Matias-G-Gomez/estoybien-app/releases) y bajar `EstoyBien-v1.0.0.apk` desde el celular.
2. Abrirlo y aceptar **Instalar apps desconocidas** para el navegador o el administrador de archivos.
3. Si Play Protect avisa, tocar **Más detalles → Instalar de todas formas**: es un APK de prueba, no está publicado en Play Store.

## Cómo ejecutar

**Requisitos**

- Android Studio (versión estable reciente) con JDK 17.
- Emulador **Pixel 8, API 37.1** (el que usa el equipo) o un celular con **Android 8.0 (API 26)** o superior.
- Recomendado: un celular real para probar caídas, SMS y llamadas. El emulador no simula caídas ni envía SMS reales.

**Pasos**

1. Clonar el repo: `git clone https://github.com/Matias-G-Gomez/estoybien-app.git`
2. Guardarlo **fuera de OneDrive** (por ejemplo, en `C:\Users\<usuario>\AndroidStudioProjects\`). OneDrive bloquea la carpeta `build` y la compilación falla con *Unable to delete directory*.
3. Abrirlo en Android Studio y esperar la sincronización de Gradle. Si arriba sigue diciendo *Add Configuration*, clic derecho en `build.gradle.kts` (raíz) → **Reload 'build.gradle.kts' Configuration**.
4. Elegir el dispositivo y tocar ▶.
5. En el primer uso: conceder los permisos, cargar el perfil y al menos un contacto.

**Si algo falla**

| Problema | Solución |
| --- | --- |
| El emulador no toma el teclado de la compu | Device Manager → ⋮ del emulador → **Cold Boot Now** |
| *Unable to delete directory …\build\…* | Mover el proyecto fuera de OneDrive y borrar `app/build` |
| Android Studio sugiere actualizar el Android Gradle Plugin | **No actualizar**: cambia la configuración de todo el equipo |
| El emulador muestra rayas de colores o se traba al abrir la alerta | Error gráfico del emulador, no de la app: **Cold Boot Now**; si sigue, Device Manager → Edit → Graphics: **Software** |

## Cómo probar sin generar emergencias reales

> **Nunca probar contra el 911 ni el 107 reales.** Para probar llamadas y SMS, cargar como contacto el número de un compañero.

- **Probar alerta** (en Configuración) recorre la pantalla "¿Estás bien?" en **modo prueba**: no envía SMS ni llama a nadie.
- **Pedir ayuda** en Inicio dispara una alerta **real** (sin cuenta regresiva, porque ya se confirmó): solo usarla con contactos de prueba. Si ningún contacto llama, aparece "Llamar al 911": en el marcador **no tocar "Llamar"**.
- Para simular una caída en un celular real: dejarlo caer sobre una cama o un colchón desde ~1 m y no moverlo durante 2 s.

> **En el emulador** las llamadas se "atienden" solas y los SMS figuran como enviados aunque no lleguen a ningún lado: el emulador simula la red. La prueba real de SMS y llamadas es en un celular con chip.

### Tests unitarios

En Android Studio, clic derecho sobre la carpeta de tests (`com.uade.estoybien (test)` en la vista *Android*) → **Run 'Tests in…'**. Desde la terminal: `./gradlew testDebugUnitTest`.

**211 tests**, todos sobre lógica que no depende de Android, así que corren sin celular. 210 pasan y 1 figura como ignorado a propósito: el de `GrabacionesDetectorTest` que espera la grabación del colectivo, que queda como [trabajo futuro](docs/LIMITACIONES.md#trabajo-futuro).

| Test | Qué verifica | Cantidad |
| --- | --- | --- |
| `DetectorCaidasTest` | La máquina de estados del detector con datos simulados: caídas, movimientos normales, umbrales por sensibilidad, tirarse en un sillón | 27 |
| `EscalarAlertaUseCaseTest` | La escalada completa con repositorios falsos y tiempo virtual: SMS antes de la primera llamada, cascada en dos vueltas, primera llamada a los 5 s como máximo, 911, cancelar, ubicación tardía, origen "Pedir ayuda", un contacto que llama frena la cascada | 28 |
| `GestionarContactosUseCaseTest` | Alta, edición, borrado y orden de contactos, máximo 3, activar el monitoreo | 16 |
| `PoliticaDeEscalamientoTest` | Cada camino de la escalada: con y sin contactos, con y sin señal, una llamada que parece atendida no frena (pero el final dice que atendió), un contacto que llama sí, dos vueltas | 24 |
| `ConstruirMensajeSmsTest` | Los textos de los SMS: nombre, hora, ubicación, datos médicos, "llamá: la app atiende sola", firma | 12 |
| `MismoTelefonoTest` | Reconocer a un contacto que llama aunque el número llegue con otro formato | 5 |
| `DesenlaceTest` | El texto de la pantalla final; nunca dice que salió un SMS si falló; "Juan atendió" sin confirmar sigue ofreciendo el 911; no dice "Además" si el SMS lo recibió el mismo que llamó | 12 |
| `ValidadorTelefonoTest` | Qué teléfonos se aceptan y cuáles no | 7 |
| `SeleccionAgendaTest` | Elegir hasta 3 contactos de la agenda en el orden en que se tocan | 7 |
| `ElegirContactosTest` | Guardar la elección y avisar a cada contacto que fue elegido | 7 |
| `CriterioAtendioTest` | Cuándo una llamada cuenta como atendida: persona, contestador, celular apagado, corte a los 40 s (con casos reales) | 10 |
| `ProblemaAlertaTest` | Cuándo avisar que la alerta no va a aparecer (notificaciones apagadas, pantalla completa, sobre otras apps) | 7 |
| `FlujoOnboardingTest` | El orden de los pasos de la bienvenida y los permisos | 4 |
| `EventoCaidaTest` | Qué se guarda de cada alerta (origen, prueba) y qué cuenta como aviso o falsa alarma | 4 |
| `DetectarCaidaUseCaseTest` | El detector con Activity Recognition: descarta las caídas yendo en un vehículo | 4 |
| `DestinoInicialTest` | Si la app arranca por la bienvenida o por Inicio | 4 |
| `GrabacionesDetectorTest` | El detector con movimientos reales grabados en un celular (el del colectivo queda listo e ignorado hasta grabarlo: trabajo futuro) | 6 |
| `LectorGrabacionTest` | La lectura de los CSV del grabador de movimientos | 3 |
| `AvisoSmsFallidoTest` | El aviso de Inicio "no le llegó el SMS a…": uno por contacto, se cierra con "Entendido" y vuelve si falla otra alerta | 5 |
| `SaludoTest` | Buen día / Buenas tardes / Buenas noches según la hora | 3 |
| `AjustesTest` | Tiempo para responder: solo 15, 20 o 30 s | 3 |
| `HistorialViewModelTest` | Estados del historial: vacío, con eventos y las pruebas fuera de las cuentas | 3 |
| `ContrasteTest` | Todos los textos tienen contraste ≥ 4,5:1, en modo claro y oscuro (RNF06) | 2 |
| `FechasHistorialTest` | El historial agrupado por día ("Hoy", "Ayer", "Martes 24 de noviembre"), la hora y la línea de detalle de cada tarjeta | 5 |
| `TextosHistorialTest` | En el historial, una prueba dice "Prueba", un pedido de ayuda no aparece como caída y se distingue "Confirmado", "Atendió" y "Nadie confirmó" | 3 |

### Tests de UI (P-73)

Necesitan el emulador o un celular conectado, por eso GitHub Actions no los corre. En Android Studio, clic derecho sobre `com.uade.estoybien (androidTest)` → **Run 'Tests in…'**. Desde la terminal: `./gradlew connectedDebugAndroidTest`.

| Test | Qué verifica | Cantidad |
| --- | --- | --- |
| `EstasBienScreenTest` | "¿Estás bien?": la pregunta, los dos botones, la cuenta regresiva para TalkBack, el cartel del modo prueba y que cada botón haga lo suyo | 6 |
| `OnboardingScreenTest` | La bienvenida, el paso a los permisos, saltear uno opcional y "Permiso rechazado" al saltear uno esencial | 4 |

Los 3 recorridos del onboarding necesitan que la app no tenga los permisos dados. Si ya la usaste en ese emulador, figuran como salteados. Para correrlos, desinstalá la app del emulador antes.

## Tecnologías

| Tecnología | Versión | Para qué |
| --- | --- | --- |
| Kotlin | 2.0.21 | Lenguaje |
| Jetpack Compose + Material 3 | BOM 2024.11.00 | Toda la interfaz, con modo claro y oscuro (sigue el del celular) |
| Navigation Compose | 2.8.4 | Navegación entre pantallas |
| ViewModel + StateFlow + Coroutines | Lifecycle 2.8.7 | Estado de cada pantalla (MVVM) |
| Hilt | 2.52 | Inyección de dependencias |
| Room | 2.6.1 | Perfil, contactos, eventos e intentos de aviso |
| DataStore (Preferences) | 1.1.1 | Ajustes |
| Google Play Services Location | 21.3.0 | Ubicación y Activity Recognition |
| SensorManager | SDK | Acelerómetro y giroscopio |
| Foreground Service | SDK | Detección con la app cerrada |
| SmsManager, TelecomManager, CallLog | SDK | SMS; llamadas en cascada con altavoz, corte a los 40 s y atención automática de los contactos |
| JUnit 4 + kotlinx-coroutines-test + Turbine | — | Tests unitarios |

`compileSdk` y `targetSdk` 35 · `minSdk` 26 (Android 8.0).

## Arquitectura

MVVM + Clean Architecture en tres capas. El dominio es Kotlin puro (no importa nada de Android) y se testea sin celular. Hay un archivo por clase o interfaz, con el mismo nombre.

```
app/src/main/java/com/uade/estoybien/
├── domain/        Modelos, reglas, detector de caídas, casos de uso, interfaces de repositorio
├── data/          Room, DataStore, sensores, ubicación, SMS, llamadas, alarma
├── presentation/  Pantallas Compose, ViewModels, servicio de monitoreo, tema
├── comun/         Permisos de Android (los usan data y presentation)
└── di/            Módulos de Hilt
```

Detalle de las capas, el recorrido de una alerta y las convenciones: [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

## Decisiones y limitaciones

- Cambios respecto de la preentrega y su motivo: [docs/DECISIONES.md](docs/DECISIONES.md).
- Limitaciones conocidas (911, contestador, altavoz en Samsung, llamadas en espera, fabricantes, permisos) y la planilla de la prueba en un celular real: [docs/LIMITACIONES.md](docs/LIMITACIONES.md).
- Tareas pendientes de la v1: [docs/PENDIENTES.md](docs/PENDIENTES.md).

## Forma de trabajo

Ramas, commits, pull requests y uso de IA: [CONTRIBUTING.md](CONTRIBUTING.md).
