# Arquitectura

EstoyBien usa **MVVM + Clean Architecture** en tres capas. Las dependencias apuntan siempre hacia el dominio: `presentation` y `data` conocen a `domain`, nunca al revés.

```mermaid
flowchart LR
    UI["Pantallas Compose<br/>(presentation)"] --> VM["ViewModels<br/>StateFlow"]
    VM --> UC["Casos de uso<br/>(domain)"]
    SVC["MonitoreoService<br/>(presentation)"] --> UC
    UC --> REPO["Interfaces de repositorio<br/>(domain)"]
    IMPL["Implementaciones<br/>(data)"] -. implementan .-> REPO
    IMPL --> ROOM[("Room")]
    IMPL --> DS[("DataStore")]
    IMPL --> DEV["Sensores · Ubicación<br/>SMS · Llamadas · Alarma"]
```

## Capas

| Capa | Paquete | Qué contiene | Regla |
| --- | --- | --- | --- |
| Dominio | `domain/` | Modelos, detector de caídas, casos de uso, `CoordinadorAlerta`, interfaces de repositorio | Kotlin puro: **no importa `android.*`**. Se testea sin celular |
| Datos | `data/` | Room, DataStore y acceso al hardware y la telefonía | Único lugar que toca APIs de Android para datos |
| Presentación | `presentation/` | Pantallas, ViewModels, servicio en primer plano, notificaciones, tema | Sin reglas de negocio: muestra estado y avisa acciones |
| Inyección | `di/` | `Modulos.kt` (Hilt) | Conecta cada interfaz con su implementación |
| Común | `comun/` | `Permisos` | Utilidad de Android que necesitan `data` y `presentation`; sin reglas de negocio |

## Estructura

Un archivo por clase o interfaz: el nombre del archivo es el de lo que contiene. Las pantallas grandes están partidas por estado (por ejemplo, la alerta en `EstasBienScreen`, `AvisandoScreen` y `AlertaFinalizadaScreen`).

```
com.uade.estoybien
├── EstoyBienApp.kt                 @HiltAndroidApp; arranca AlertaAlFrente
├── di/Modulos.kt                   Módulos de Hilt: Room, DataStore, Clock, CoordinadorAlerta y bindings
├── comun/Permisos.kt               Consulta de permisos de Android, compartida por data y presentation
├── domain/                         Kotlin puro (sin android.*)
│   ├── model/                      Perfil, ContactoEmergencia, Ajustes, EventoCaida, Alerta, Sensores
│   ├── detector/                   DetectorCaidas (máquina de estados) + UmbralesDetector
│   ├── alerta/                     CoordinadorAlerta (cuenta regresiva y ciclo de la alerta),
│   │                               PoliticaDeEscalamiento (qué paso sigue), FrenoCascada ("Llamar al 911"),
│   │                               CriterioAtendio (atendió según conexión y timbre; corte a los 40 s),
│   │                               MismoTelefono (reconoce la devolución de un contacto)
│   ├── usecase/                    DetectarCaida, ResolverAlerta, EscalarAlerta, ConstruirMensajeSms,
│   │                               GuardarPerfil, GestionarContactos, CambiarMonitoreo,
│   │                               GuardarEleccionContactos, AvisarDesignacion, ValidadorTelefono
│   └── repository/                 Una interfaz por archivo: PerfilRepository, ContactosRepository,
│                                   EventosRepository, AlertasRepository, UbicacionRepository…
├── data/
│   ├── local/                      EstoyBienDatabase, una entidad y un DAO por archivo, Mappers (Room)
│   ├── repository/                 PerfilRepositoryImpl, ContactosRepositoryImpl, EventosRepositoryImpl (Room)
│   │                               y AjustesRepositoryImpl (DataStore)
│   └── dispositivo/                Sensores, Actividad, Ubicación, Alertas (SMS, llamadas y atención
│                                   automática), EstadoSenal, Conectividad, Alarma, Agenda
└── presentation/
    ├── MainActivity + MainViewModel  Decide si arranca en la bienvenida o en Inicio
    ├── navegacion/                 EstoyBienNavHost y Rutas (sin barra inferior: Inicio es el centro)
    ├── inicio/ perfil/ contactos/ ajustes/ permisos/
    ├── historial/                  HistorialScreen, DetalleEventoScreen, ResultadoVisual (colores e íconos
    │                               de cada resultado) y FechasHistorial (agrupación por día)
    ├── alerta/                     AlertaActivity con EstasBienScreen, AvisandoScreen y AlertaFinalizadaScreen;
    │                               Desenlace decide el texto final (función pura); AlertaAlFrente vuelve
    │                               a poner la alerta adelante durante las llamadas
    ├── servicio/                   MonitoreoService, ControlMonitoreo, Notificaciones, InicioSistemaReceiver
    ├── componentes/                Piezas reutilizables (Cargando, EstadoVacio, HojaConfirmacion…)
    └── theme/                      Color, Tipografia, Formas, Medidas y Theme (claro y oscuro)
```

## Topología

Qué hay fuera de la app y por dónde viaja cada cosa. No hay servidor propio: todo sale del celular de la persona.

```mermaid
flowchart LR
    subgraph CEL["Celular de la persona"]
        APP["EstoyBien<br/>servicio en primer plano"]
        DB[("Room + DataStore")]
        SEN["Acelerómetro<br/>Giroscopio"]
        GPS["GPS"]
        GMS["Google Play Services<br/>Fused Location · Activity Recognition"]
        APP --- DB
        SEN --> APP
        GPS --> GMS --> APP
    end
    SAT(["Satélites GPS"]) -. señal .-> GPS
    APP -- "SMS y llamadas<br/>(voz, sin internet)" --> RED(["Red celular<br/>del operador"])
    RED --> CON["Contactos de emergencia<br/>(no instalan nada)"]
    CON -- "devuelven la llamada:<br/>la app atiende sola" --> RED --> APP
    APP -- "marcador con 911 / 107<br/>(la persona confirma)" --> EMG(["Emergencias"])
    CON -. "abren el link del mapa" .-> MAPS(["Google Maps"])
```

- **Sin internet funciona todo**: los SMS y las llamadas son de voz, y el GPS no necesita datos. Internet solo hace falta para que el contacto abra el link del mapa en su celular.
- **Sin señal celular** no sale nada: los SMS se reintentan y la pantalla lo avisa (ver `LIMITACIONES.md`).
- **El único "servidor" externo es Google Play Services**, que ya viene en el celular.

## Recorrido de una alerta

```mermaid
sequenceDiagram
    participant S as Sensores
    participant MS as MonitoreoService
    participant DC as DetectarCaidaUseCase
    participant CA as CoordinadorAlerta
    participant UI as AlertaActivity
    participant RA as ResolverAlertaUseCase
    participant EA as EscalarAlertaUseCase
    participant PE as PoliticaDeEscalamiento

    S->>DC: lecturas de acelerómetro y giroscopio
    DC->>DC: DetectorCaidas: caída libre → impacto → inactividad
    DC->>MS: PosibleCaida (descarta si va en vehículo)
    MS->>CA: iniciar(caida)
    MS->>UI: abre "¿Estás bien?" (sobre la pantalla bloqueada)
    CA->>UI: cuenta regresiva + alarma, vibración y flash
    UI->>CA: Estoy bien / Necesito ayuda / (sin respuesta)
    CA->>RA: respuesta
    RA->>EA: escalar(caida)
    loop hasta un paso Finalizada
        EA->>PE: resultado del paso + estado de la señal
        PE-->>EA: siguiente paso (SMS → Llamando → Emergencia → Finalizada)
    end
    EA->>CA: progreso de cada SMS, llamada y emergencia
    CA->>UI: avisando → resultado final
```

- **`CoordinadorAlerta` vive en el alcance de la app**, no en la pantalla: si Android cierra "¿Estás bien?", la cuenta regresiva sigue y al llegar a 0 se avisa igual.
- **"Pedir ayuda"** (Inicio) usa el mismo recorrido: inicia la alerta y responde "Necesito ayuda" en el acto, sin cuenta regresiva.
- **"Probar alerta"** (en Configuración) marca la caída con `esPrueba = true`: muestra las pantallas pero no avisa a nadie.
- **Sin contactos**, Inicio igual muestra "Pedir ayuda": la escalada va directo al marcador de emergencias.

### Escalada (P-10, P-11, P-12, P-15)

"Necesito ayuda" y "sin respuesta" disparan la misma escalada. `PoliticaDeEscalamiento` es una función pura que decide el paso siguiente; `EscalarAlertaUseCase` hace cada paso y lo registra en el historial.

| Situación | Qué pasa |
| --- | --- |
| Con señal | SMS a todos (en paralelo; la ubicación se espera hasta 4 s) → **apenas salen los SMS** (margen de 1 s; a los 5 s como máximo) → llamadas del contacto 1 al 3, 40 s cada una y con altavoz → si ningún contacto llama, 2.º SMS y botón "Llamar al 911 / 107" en la alerta → pausa de 20 s sin llamadas → **2.ª vuelta** a todos |
| Un contacto llama | Prueba que se enteró: la escalada se frena entre llamada y llamada y la app **atiende sola** (`atenderLlamadasDe`); si estaba en otra llamada, espera a que termine. Sigue atendiendo 15 min después del final |
| Una llamada "parece atendida" | No frena: puede ser un contestador (P-78). Si nadie llama, el final es `ATENDIO_SIN_CONFIRMAR` ("Juan atendió", con el 911 a mano) en vez de "Nadie confirmó" |
| La persona toca "Llamar al 911" o ya está en una llamada | No se llama a nadie más (`FrenoCascada`, `hayLlamadaEnCurso`) y se corta la llamada de la cascada, si hay una: el 911 nunca queda en espera. "Ya estoy bien" también corta la llamada en curso |
| Durante una llamada de la cascada | La pantalla del teléfono tapa la alerta: `AlertaAlFrente` (presentación) la vuelve a poner adelante a los 3 s de cada llamada y al empezar la pausa, y si la persona vuelve a la app, Inicio muestra "Estamos pidiendo ayuda · Volver a la alerta" |
| Sin contactos | Directo al marcador de emergencias |
| Solo emergencias (sin servicio del operador) | Los SMS quedan reintentándose; se saltean las llamadas y se va al marcador |
| Sin ninguna señal (modo avión) | Los SMS quedan reintentándose; no se llama a nadie |
| La persona cancela | Se corta en el paso en que esté y sale un SMS de falsa alarma a quienes ya recibieron un SMS o una llamada |

El marcador se abre con `ACTION_DIAL`: la persona toca "Llamar". Ni un error ni una prueba pueden generar una llamada real al 911 (ver [LIMITACIONES.md](LIMITACIONES.md)).

## Navegación (P-51)

No hay barra inferior: **Inicio es el centro** y desde ahí se llega a todo. Menos opciones a la vista = menos carga para la persona.

| Desde Inicio | Lleva a |
| --- | --- |
| ⚙️ | Configuración (sensibilidad, tiempo, número de emergencia, detección, flash, vista previa del SMS, perfil, permisos, probar alerta) |
| "Cambiar" | Contactos |
| "Ver avisos anteriores" | Historial → detalle de cada evento |
| "Pedir ayuda" | Hoja de confirmación → "Pidiendo ayuda" |

Las demás pantallas tienen flecha ← de 56 dp. La detección se **activa** desde Inicio y se **pausa** solo desde Configuración, para que no se apague por un toque accidental. La pantalla de la alerta no está en el `NavHost`: la abre el servicio en `AlertaActivity`, que puede mostrarse sobre la pantalla bloqueada.

## Persistencia

| Dato | Dónde | Por qué |
| --- | --- | --- |
| Perfil, contactos | Room (`perfil`, `contactos`) | Datos estructurados que se consultan y ordenan |
| Historial | Room (`eventos` + `intentos_aviso`, relación 1 a N) | Cada alerta y cada SMS o llamada hecha. Guarda nombre y teléfono del momento, para que el historial no cambie si se edita un contacto |
| Ajustes | DataStore (Preferences) | Pocos valores simples, sin relaciones |
| Lecturas de sensores | En memoria | Se procesan en una ventana de pocos segundos; no hace falta guardarlas |

Todo queda en el teléfono: no hay backend ni servicios en la nube. Los SMS y las llamadas van por la red celular y el GPS no necesita internet. No hay Retrofit porque no hay comunicación remota; por qué y qué haría un backend futuro, en el [README](../README.md#y-el-backend).

## Inyección de dependencias (Hilt)

- `EstoyBienApp` lleva `@HiltAndroidApp`; las Activities y el servicio, `@AndroidEntryPoint`.
- Cada ViewModel lleva `@HiltViewModel` y recibe sus dependencias por constructor (`@Inject constructor`).
- `di/Modulos.kt` decide qué implementación usa cada interfaz (`@Binds`) y crea Room, DataStore, el `Clock` y el `CoordinadorAlerta` (`@Provides`).
- En los tests no se usa Hilt: se construyen las clases a mano con datos de prueba (ej.: `Clock.fixed(...)`).

## Convenciones

**Nombres.** Conceptos del negocio en español (`ContactoEmergencia`, `DetectorCaidas`, `CoordinadorAlerta`); sufijos técnicos en inglés (`Repository`, `ViewModel`, `UseCase`, `Impl`, `Screen`, `Entity`, `Dao`).

**Pantallas.** `XxxScreen.kt` (Compose) + `XxxViewModel.kt`. El estado de la pantalla se define en el mismo archivo del ViewModel:

- `XxxUiState`: `sealed interface` con `Cargando` y `Contenido`, o una `data class`.
- `EventoXxx`: acciones de una sola vez (abrir otra pantalla, mostrar un mensaje), enviadas por un `Channel`.
- La pantalla recolecta con `collectAsStateWithLifecycle()` y tiene `@Preview`.

**Casos de uso.** Solo cuando hay una regla de negocio. Una clase con `operator fun invoke` o funciones con nombre de acción. Si algo puede fallar por una regla, devuelve un enum de error (`ErrorMonitoreo`, `ErrorContacto`) o `null` si salió bien.

**Valores con nombre.** Umbrales en `UmbralesDetector`, medidas en `Medidas`, límites como constantes (`MAX_CONTACTOS`, `OPCIONES_SEGUNDOS`). Nada de números sueltos.

**Tema y accesibilidad.** Colores siempre desde `MaterialTheme.colorScheme` (nunca fijos), así funciona el modo oscuro; el contraste ≥ 4,5:1 lo verifica `ContrasteTest`. Textos en `sp` (base 18 sp), botones de al menos 56 dp (`Medidas.BotonGrande`; 72–120 dp en la alerta), `contentDescription` en íconos y botones sin texto, y `liveRegion` en lo que cambia solo (la cuenta regresiva).

**Comentarios.** KDoc en clases y funciones públicas explicando **por qué**, citando el requisito o la tarea (`RF02`, `P-55`). Lo pendiente, como `TODO(P-xx): …`.

**Tests.** En `app/src/test/`, con la misma estructura de paquetes que el código. Nombres que describen el caso: `` `sin ubicacion lo dice en vez de omitirla` ``.

## Cómo agregar una funcionalidad

1. Issue + rama `feature/pXX-descripcion` desde `develop` (ver [CONTRIBUTING.md](../CONTRIBUTING.md)).
2. **Dominio:** modelo → interfaz de repositorio (si hace falta) → caso de uso con la regla → test.
3. **Datos:** entidad/DAO o acceso al dispositivo → `XxxRepositoryImpl` → `@Binds` en `Modulos.kt`.
4. **Presentación:** `UiState` y ViewModel → Screen con `@Preview` → ruta en `EstoyBienNavHost`.
5. Probar en el emulador, correr los tests y abrir el PR hacia `develop`.
