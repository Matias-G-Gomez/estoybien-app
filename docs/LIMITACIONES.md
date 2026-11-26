# Limitaciones conocidas

Lo que la app no puede hacer, o hace con restricciones, y por qué. Varias son límites de Android, no de la implementación.

## De la plataforma (Android)

| Limitación | Qué pasa | Cómo lo mitigamos |
| --- | --- | --- |
| **No se puede llamar sola al 911 / 107** | Android protege los números de emergencia: una app común solo puede abrir el marcador con el número cargado y la persona tiene que tocar "Llamar". Solo pueden llamar sin intervención las apps del sistema o la elegida como "Teléfono predeterminado" | Antes del 911 ya se avisó a los contactos por SMS y llamada. La alarma sigue sonando para que alguien cercano escuche. La app no abre el marcador sola: la pantalla de la alerta, que se ve sobre el bloqueo, muestra el botón **"Llamar al 911"**, que abre el **marcador de emergencia del sistema** (el de "Llamada de emergencia" de la pantalla de bloqueo) sin desbloquear. Android no tiene una forma pública de cargarle el número: en algunas marcas (Samsung) aparece vacío y hay que marcarlo. Con el celular **desbloqueado** se abre el marcador común, con el número cargado |
| **No se sabe con certeza si el contacto atendió** | Android no informa si la otra persona levantó ni deja escuchar la llamada, así que no distingue a una persona de un contestador. Si el contacto **rechaza** y el contestador atiende enseguida, cuenta como "atendió" | La app corta a los 20 s y usa cuánto sonó: el contestador de un celular apagado (atiende sin sonar) y el de no contestar (después de 20 s) cuentan como no atendida (P-02, P-13). Todos los contactos reciben además el SMS con la ubicación. Recomendación: que los contactos desactiven su contestador. Solución completa: confirmar con un SMS "OK" (P-34) |
| **Fabricantes que cierran servicios** | Algunas marcas (Xiaomi, Samsung, Huawei, entre otras) detienen apps en segundo plano para ahorrar batería, y la detección puede pararse | Servicio en primer plano con notificación fija y reinicio al encender el teléfono. Al terminar el onboarding se pide excluir EstoyBien de la optimización de batería (P-52); en algunas marcas además hay que seguir los pasos de abajo |
| **Permisos restringidos en Google Play** | SMS, registro de llamadas y llamadas directas tienen restricciones de política en la tienda | La app se distribuye como APK (ya estaba fuera de alcance en la preentrega) |
| **Notificaciones denegadas** | Sin `POST_NOTIFICATIONS`, la pantalla "¿Estás bien?" puede no aparecer con el teléfono bloqueado (la alerta igual corre) | Se pide en el onboarding como permiso esencial. Si falta, o si se apagan las notificaciones (o solo el canal de la alerta) desde Ajustes, Inicio muestra un aviso con acceso directo para activarlas. En Android 14+ también avisa si falta el permiso de pantalla completa (P-61) |
| **Alerta con el celular en uso** | Android no deja que una app en segundo plano abra una pantalla: si la persona está usando otra app, "¿Estás bien?" llega como notificación emergente | Con el permiso **"Mostrar sobre otras apps"** se abre encima de la app en uso (desde Android 15 hace falta una ventana visible: se agrega una de 1 px un instante). Si falta, Inicio lo avisa. Algunas marcas (Xiaomi) piden además un permiso propio para abrir ventanas en segundo plano |
| **Permisos que no existen en Android viejos** | "Actividad física" existe desde Android 10 y "Notificaciones" desde Android 13 | En versiones anteriores no se piden y la app funciona igual |

### Cómo evitar que el celular corte la detección

Los nombres de los menús cambian según la marca y la versión de Android; estos son los caminos más comunes.

| Marca | Pasos |
| --- | --- |
| Cualquiera (Android puro, Motorola, Pixel) | Ajustes → Aplicaciones → EstoyBien → Batería → **Sin restricciones** |
| Samsung | Ajustes → Mantenimiento del dispositivo (o Batería) → Límites de uso en segundo plano → **Aplicaciones que nunca se suspenden** → agregar EstoyBien |
| Xiaomi / Redmi / POCO | Ajustes → Aplicaciones → Administrar aplicaciones → EstoyBien → Ahorro de batería → **Sin restricciones**, y activar **Inicio automático** |
| Huawei / Honor | Ajustes → Batería → Inicio de aplicaciones → EstoyBien → **Gestionar manualmente** y activar las tres opciones |

## De la detección

| Limitación | Detalle |
| --- | --- |
| **Umbrales calibrados con pocos datos reales** | Caída libre (0,6 g), impacto (2,5 g) e inactividad (2 s) vienen de referencias generales; el giro mínimo (6 rad/s) se calibró con las grabaciones de P-03. Esas caídas las hizo una persona joven sobre un colchón: una persona mayor puede caer más despacio y girar menos, y falta grabar el colectivo. Pueden aparecer falsas alarmas o caídas no detectadas. La pantalla "¿Estás bien?" y el botón "Pedir ayuda" cubren esos casos |
| **El celular tiene que estar encima** | Si el teléfono está sobre una mesa, no detecta la caída de la persona |
| **Dejar caer el celular puede parecer una caída** | Si cae girando, produce caída libre, impacto, giro y quietud, igual que una caída real. Si cae plano, el giro mínimo lo descarta. Por eso existe la pantalla "¿Estás bien?" |
| **El emulador no simula caídas** | Para probar la detección hace falta un celular real |

## Del emulador

| Situación | Qué pasa |
| --- | --- |
| Llamadas | El emulador simula la red: la llamada se "atiende" sola o corta enseguida, aunque el número sea real |
| SMS | Figuran como enviados, pero no llegan a ningún celular |
| Gráficos | Con algunas placas de video, la pantalla de la alerta se ve con rayas de colores. Se soluciona con *Cold Boot* o con gráficos por software |

## De conectividad

No hace falta internet: los SMS y las llamadas van por la red celular y el GPS funciona sin datos.

| Situación | Qué pasa |
| --- | --- |
| Sin internet, con señal | Todo funciona. La ubicación puede tardar más (solo GPS) |
| Sin señal celular | La alerta se registra y los SMS se reintentan hasta 3 veces; si no salen, quedan como fallidos en el historial. "Pidiendo ayuda" muestra que no hay señal (P-31) |
| Sin GPS | El 1.er SMS espera la ubicación hasta 10 s; si no llega, sale con "ubicación no disponible". Si aparece después y la alerta sigue en curso (hasta 2 min), se manda un SMS de seguimiento con la ubicación (P-36) |

## Prueba en un celular real (P-78)

| Caso | Resultado esperado | Resultado |
| --- | --- | --- |
| Dejar caer el celular girando sobre la cama con la pantalla bloqueada | Aparece "¿Estás bien?" sobre el bloqueo | *(completar)* |
| Sin responder | Llega el SMS al contacto y suena la llamada | *(completar)* |
| Nadie atiende | Llega el 2.º SMS y aparece la pantalla roja con "Llamar al 911" (**no tocar "Llamar"** en el marcador) | *(completar)* |
| Nadie atiende, con el celular bloqueado | Queda la pantalla roja de EstoyBien con "Llamar al 911"; al tocarlo se abre el marcador de emergencia **sin desbloquear** (**no tocar "Llamar"** en el marcador) | *(completar)* |
| El contacto no atiende | A los 20 s se corta y llama al siguiente (o abre el marcador) | *(completar)* |
| El contacto tiene el celular apagado | Se corta enseguida o a los 20 s y llama al siguiente | *(completar)* |
| El contacto rechaza la llamada | Sin contestador: llama al siguiente. Con contestador: puede contar como atendida (limitación) | *(completar)* |
| Altavoz | La llamada al contacto arranca con el altavoz encendido | *(completar)* |
| Caída con otra app abierta (por ejemplo WhatsApp) | "¿Estás bien?" se abre encima de esa app, sin tocar la notificación | *(completar)* |
| "Ya estoy bien, cancelar" | Llega el SMS de falsa alarma | *(completar)* |
| Reiniciar el celular | La detección vuelve a quedar activa | *(completar)* |
| Modo avión | La alerta queda registrada, los SMS se reintentan y aparece el aviso "No hay señal" | *(completar)* |
| Sin chip | Los SMS y las llamadas fallan; aparece la pantalla roja con "Llamar al 911" (**no tocar "Llamar"** en el marcador) | *(completar)* |
| Apagar las notificaciones desde Ajustes | Inicio muestra "Las notificaciones están apagadas" con el botón para activarlas | *(completar)* |
| Apagar Wi-Fi y datos móviles | Inicio muestra "Sin internet. No pasa nada…"; "Pedir ayuda" sigue mandando SMS y llamando | *(completar)* |
| Borrar todos los contactos y cerrar la app | Al volver a abrirla arranca en Inicio (no en la bienvenida), con "Pedir ayuda" | *(completar)* |
| Activar TalkBack (Ajustes → Accesibilidad) | Se leen todos los botones, la cuenta regresiva y el estado de cada permiso | *(completar)* |
| Fuente del sistema al máximo (Ajustes → Pantalla → Tamaño de fuente) | Ningún texto se corta en Inicio, "¿Estás bien?", "Pidiendo ayuda" y Configuración | *(completar)* |

## Trabajo futuro

Tareas analizadas que no entran en la entrega:

| Tarea | Por qué queda afuera |
| --- | --- |
| Llamar solo al 911 siendo la app de teléfono predeterminada (P-01, P-33) | Exige reemplazar la app de llamadas del celular: un error dejaría a la persona sin poder atender llamadas |
| Leer el SMS "OK" de los contactos (P-34) | Suma un permiso sensible y lógica nueva; se usa el criterio de 10 s |
| Cortar la llamada a los 30 s (P-02) | Android 10+ no lo permite de forma confiable |
| Retomar la alerta después de reiniciar (P-14) | Caso poco frecuente que requiere rehacer la base de datos |
| Reintentar SMS con WorkManager (P-32) | Los 3 reintentos alcanzan para la v1 |
| Medir el consumo de batería (P-38) | Requiere pruebas de 8 h con distintos teléfonos |
| Tests de pantallas (P-73) | Los tests de dominio cubren la lógica |
