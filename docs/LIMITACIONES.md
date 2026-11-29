# Limitaciones conocidas

Lo que la app no puede hacer, o hace con restricciones, y por qué. Varias son límites de Android, no de la implementación.

## De la plataforma (Android)

| Limitación | Qué pasa | Cómo lo mitigamos |
| --- | --- | --- |
| **No se puede llamar sola al 911 / 107** | Android protege los números de emergencia: una app común solo puede abrir el marcador con el número cargado y la persona tiene que tocar "Llamar". Solo pueden llamar sin intervención las apps del sistema o la elegida como "Teléfono predeterminado" | Antes del 911 ya se avisó a los contactos por SMS y llamada. La alarma sigue sonando para que alguien cercano escuche. La app no abre el marcador sola: la pantalla de la alerta, que se ve sobre el bloqueo, muestra el botón **"Llamar al 911"**, que abre el **marcador de emergencia del sistema** (el de "Llamada de emergencia" de la pantalla de bloqueo) sin desbloquear. Android no tiene una forma pública de cargarle el número: en algunas marcas (Samsung) aparece vacío y hay que marcarlo. Con el celular **desbloqueado** se abre el marcador común, con el número cargado |
| **No se sabe con certeza si el contacto atendió** | Android no informa si la otra persona levantó ni deja escuchar la llamada: un contestador (por ejemplo, de un celular apagado) y una persona que atiende rápido dan los mismos tiempos | La app **no frena la cascada por una llamada que parece atendida**: llama a todos (40 s cada uno) y después ofrece el 911. Se frena solo si un contacto **llama**: eso prueba que se enteró, y la app atiende sola. Si alguien atiende de verdad, igual se llama a los demás: es el error seguro. Si nadie llama, el final dice **"Juan atendió"** (no "Nadie confirmó") y sigue ofreciendo el 911 |
| **La llamada se corta a los 40 s aunque alguien atienda** | Android no avisa en el momento que la llamada conectó: lo sabe recién al terminar. Por eso la app no puede cortar enseguida cuando atiende un contestador ni dejar seguir a una persona que atendió: corta a los 40 s desde que marca (ver `DECISIONES.md`). Con el corte anterior (20 s), una persona que atendió a los 19 s tuvo 1 s para hablar | Quien atiende entre los 10 y los 20 s tiene 20–30 s para escuchar por el altavoz y contestar. Para seguir hablando, el contacto llama: la app atiende sola y esa llamada no tiene límite |
| **La pantalla de llamada tapa la alerta** | Mientras la app llama a un contacto, el teléfono muestra su propia pantalla de llamada. En la prueba (28/11), al volver a la app aparecía Inicio, sin "Ya estoy bien" ni "Llamar al 911" | La alerta vuelve a ponerse adelante sola a los 3 s de cada llamada (la llamada sigue, con altavoz) y al empezar la pausa entre vueltas. Necesita el permiso para mostrarse sobre otras apps; sin él, Inicio muestra "Estamos pidiendo ayuda" con "Volver a la alerta". El botón "Llamar al 911" está siempre a mano durante la alerta |
| **Altavoz en llamadas que entran (límite de la marca)** | En una llamada entrante el audio lo maneja la app de teléfono de la marca: en el Samsung A70 la app atendió sola, pero **ignoró el pedido de altavoz**. En las llamadas que hace la app, el altavoz sí funciona | La app atiende igual y pide el altavoz (en otras marcas puede andar). En Samsung el contacto escucha por el auricular: oye lo que pasa cerca del celular, pero bajo. Devolver la llamada en altavoz se probó y se descartó porque las llamadas se cruzaban |
| **Contacto que llama mientras la app lo llama a él** | Si el contacto rechaza o corta, su contestador atiende la llamada de la app, y si llama enseguida, su llamada queda **en espera**. La app no puede cortar solo la suya: la única forma que tiene (`endCall`) **rechaza la llamada que espera** (pasó en el Samsung A70). Por eso espera a que la suya termine (a los 40 s desde que marcó) y recién ahí atiende. Si el contacto cuelga antes, la persona tiene que cortar la llamada de la app a mano para atenderlo (prueba del 28/11) | Igual cuenta: que haya llamado prueba que se enteró, y la pantalla dice "Matías se enteró". Si vuelve a llamar con la línea libre, la app atiende sola. Atender enseguida al contacto queda como trabajo futuro |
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
| **Umbrales calibrados con pocos datos reales** | Caída libre (0,6 g), impacto (2,5 g) e inactividad (2 s) vienen de referencias generales; el giro mínimo (6 rad/s) se calibró con las grabaciones de P-03. Esas caídas las hizo una persona joven sobre un colchón: una persona mayor puede caer más despacio y girar menos, y el colectivo no se grabó (trabajo futuro). Pueden aparecer falsas alarmas o caídas no detectadas. La pantalla "¿Estás bien?" y el botón "Pedir ayuda" cubren esos casos |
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
| Sin GPS | El 1.er SMS espera la ubicación hasta 4 s; si no llega, sale con "ubicación no disponible". Si aparece después y la alerta sigue en curso (hasta 2 min), se manda un SMS de seguimiento con la ubicación (P-36). La primera llamada sale a los 5 s como máximo |

## Prueba en un celular real (P-78)

Celular: **Samsung Galaxy A70 (SM-A705MN), Android 11**, con chip de Personal, del 26 al 28/11/2026. Como contacto, el número de un compañero; nunca se tocó "Llamar" con el 911.

| Caso | Resultado esperado | Resultado |
| --- | --- | --- |
| Dejar caer el celular girando sobre la cama con la pantalla bloqueada | Aparece "¿Estás bien?" sobre el bloqueo | ✅ Aparece "¿Estás bien?" sobre el bloqueo, con alarma |
| Sin responder | Llega el SMS al contacto y suena la llamada | ✅ Llega el SMS con la ubicación y suena la llamada, con altavoz |
| Nadie atiende | Llega el 2.º SMS y aparece la pantalla roja con "Llamar al 911" (**no tocar "Llamar"** en el marcador) | ✅ Llega el 2.º SMS y queda "Nadie confirmó" con "Llamar al 911" |
| Nadie atiende, con el celular bloqueado | Queda la pantalla roja de EstoyBien con "Llamar al 911"; al tocarlo se abre el marcador de emergencia **sin desbloquear** (**no tocar "Llamar"** en el marcador) | ✅ Se abre el marcador de emergencia sin pedir el PIN. En Samsung el número **no aparece cargado**: la pantalla dice "marcá 911". Desbloqueado, se abre el teléfono con el número |
| El contacto no atiende | Se corta y llama al siguiente (o abre el marcador) | ✅ Se corta (a los 20 s en la prueba; hoy a los 40 s) y sigue con el siguiente (o "Nadie confirmó") |
| El contacto atiende y no vuelve a llamar | Puede hablar, la llamada se corta, sigue con los demás y al final dice que atendió | ✅ Después de dos arreglos: decía "Nadie atendió" aunque el contacto había atendido, y como el corte era a los 20 s desde que marca, quien atendió a los 19 s tuvo 1 s para hablar. Ahora el corte es a los 40 s. Ahora el paso dice "Contacto de Prueba atendió", el final "Contacto de Prueba atendió" (con el botón del 911) y el historial "Atendió" en ámbar |
| El contacto tiene el celular apagado | Se corta y llama al siguiente | ✅ Después de calibrar: su contestador conecta a los 7 s; ya no frena la cascada y termina en "Nadie confirmó" |
| El contacto rechaza la llamada | Sin contestador: llama al siguiente. Con contestador: puede contar como atendida (limitación) | 🟡 Su contestador atiende la llamada de la app. Si llama enseguida, queda en espera y al cortar la propia Android la rechaza; igual termina en "Matías se enteró" (limitación documentada arriba) |
| Altavoz | La llamada al contacto arranca con el altavoz encendido | ✅ En las llamadas que hace la app. ❌ Al atender una llamada de un contacto: Samsung lo ignora (límite de la marca) |
| Un contacto llama durante la alerta o en "Nadie confirmó" | La app atiende sola (si estaba llamando a otro, cuando esa llamada termina); la cascada se frena y aparece "Matías se enteró" | ✅ La app atiende sola (sin altavoz) y aparece "Matías se enteró" |
| "Estoy bien" y después llama un contacto | Suena normal: la app no atiende sola | ✅ Suena normal |
| Nadie confirma: 2.ª vuelta (agregado después de la prueba) | Llega el SMS y la llamada sale a los pocos segundos. Después de la 1.ª vuelta, pausa de 20 s y se vuelve a llamar a todos. "Ya estoy bien" corta la llamada en curso; "Llamar al 911" la corta y no se llama más. Durante una llamada la alerta vuelve adelante, y desde Inicio se puede "Volver a la alerta" | ✅ Probado el 28/11: la llamada sale enseguida después del SMS, la alerta vuelve adelante durante la llamada, "Ya estoy bien" y "Llamar al 911" cortan la llamada al contacto (sin llamar al 911), e Inicio muestra "Volver a la alerta" |
| El contacto atiende y no vuelve a llamar (con el corte de 40 s) | Puede hablar, la llamada se corta sola y la alerta dice "Contacto de Prueba atendió · Para confirmar, que te llame" | ✅ Probado el 28/11 |
| El contacto corta enseguida | "no atendió" y se sigue avisando | ✅ Probado el 28/11: el registro de llamadas dio 0 s conectada (`total=2s, conectada=0s`), así que para Android la llamada no se conectó. También cuenta como no atendida si alguien atiende antes de los 9 s desde que se marcó (se parece al contestador de un celular apagado): es el error seguro |
| El contacto llama durante la pausa entre vueltas | La app atiende sola, no hay 2.ª vuelta y aparece "Contacto de Prueba se enteró" | ✅ Probado el 28/11 |
| "Pedir ayuda" y bloquear el celular enseguida | Durante la llamada y la pausa, la alerta aparece sobre el bloqueo, con "Ya estoy bien" y "Llamar al 911" | ✅ Probado el 28/11: la alerta se enciende sola sobre la pantalla de bloqueo, con la llamada en curso y los dos botones a mano |
| Caída con otra app abierta (por ejemplo WhatsApp) | "¿Estás bien?" se abre encima de esa app, sin tocar la notificación | ✅ "¿Estás bien?" se abre encima, con el permiso "Mostrar sobre otras apps" |
| "Ya estoy bien, cancelar" | Llega el SMS de falsa alarma | ✅ Llega el SMS de falsa alarma |
| Reiniciar el celular | La detección vuelve a quedar activa | ✅ Aparece "EstoyBien está activo" sin abrir la app, y una caída dispara la alerta |
| Modo avión | La alerta queda registrada, los SMS se reintentan y aparece el aviso "No hay señal" | ✅ Aviso "No hay señal", no sale nada y queda en el historial. Los SMS quedan pendientes y no se reenvían al volver la señal (P-32) |
| Sin chip | Los SMS y las llamadas fallan; aparece la pantalla roja con "Llamar al 911" (**no tocar "Llamar"** en el marcador) | ✅ Después de un arreglo: "Pidiendo ayuda" no mostraba el botón del 911 mientras reintentaba el SMS; ahora sí. Inicio avisa "no le llegó el SMS a…" |
| Apagar las notificaciones desde Ajustes | Inicio muestra "Las notificaciones están apagadas" con el botón para activarlas | ✅ Aparece el aviso; el botón lleva a los ajustes y al volver desaparece |
| Apagar Wi-Fi y datos móviles | Inicio muestra "Sin internet. No pasa nada…"; "Pedir ayuda" sigue mandando SMS y llamando | ✅ Aparece "Sin internet…" y "Pedir ayuda" manda el SMS y llama igual |
| Borrar todos los contactos y cerrar la app | Al volver a abrirla arranca en Inicio (no en la bienvenida), con "Pedir ayuda" | ✅ Arranca en Inicio; "Pedir ayuda" va directo a "Llamar al 911" |
| Activar TalkBack (Ajustes → Accesibilidad) | Se leen todos los botones, la cuenta regresiva y el estado de cada permiso | ✅ Lee todos los botones, la cuenta regresiva y el estado de los permisos |
| Fuente del sistema al máximo (Ajustes → Pantalla → Tamaño de fuente) | Ningún texto se corta en Inicio, "¿Estás bien?", "Pidiendo ayuda" y Configuración | ✅ Después de arreglos: en "¿Estás bien?" los botones quedaban fuera de la pantalla, las opciones de Configuración partían palabras y "A quién avisamos" se cortaba. Ahora se ve todo (letra y zoom al máximo) |
| Batería (P-38): detección activa todo el día | Consumo ≤ 5 % en 8 h (RNF03) | ✅ **4 % en 10 h 57 min** con la detección activa (Ajustes → Batería → EstoyBien) |

## Trabajo futuro

Tareas analizadas que no entran en la entrega:

| Tarea | Por qué queda afuera |
| --- | --- |
| Llamar solo al 911 siendo la app de teléfono predeterminada (P-01, P-33) | Exige reemplazar la app de llamadas del celular: un error dejaría a la persona sin poder atender llamadas |
| Retomar la alerta después de reiniciar (P-14) | Caso poco frecuente que requiere rehacer la base de datos |
| Reintentar SMS con WorkManager cuando vuelve la señal (P-32) | Hoy son 3 reintentos en memoria; alcanzan para la v1 |
| Altavoz al atender la llamada de un contacto en todas las marcas | En llamadas entrantes el audio lo maneja la app de teléfono de la marca; solo se resolvería siendo la app de teléfono predeterminada |
| Distinguir a una persona de un contestador | Android no lo permite; la app se basa en que el contacto llame (ver arriba) |
| Atender enseguida a un contacto que llama mientras la app lo está llamando | En una emergencia debería atenderse en el acto. Se analizó atender la llamada del contacto con `acceptRingingCall` (Android corta o pone en espera la de la app) y apagar el corte de 40 s, pero depende de cada marca y no se llegó a probar. Hoy la app espera a que termine su llamada (40 s como máximo) |
| Backend y panel para familias u obras sociales | La v1 no lo necesita: todo funciona en el celular y sin internet. Sería la base de un modelo comercial (historial y estado del celular a distancia). Se haría con Retrofit y Room como caché, sin que la alerta dependa nunca del servidor |
| Grabar el viaje en colectivo (P-03, P-70) | No se llegó a grabar en esta entrega. Mientras tanto, Activity Recognition descarta los picos cuando detecta que se va en un vehículo, y "¿Estás bien?" cubre una falsa alarma. Para retomarlo: grabar con **EB Grabador** (opción "Colectivo", 5 min) al menos 3 viajes, sentado y parado, con frenadas y pozos; copiar los CSV como `colectivo_*.csv` en `app/src/test/resources/grabaciones/` y correr `GrabacionesDetectorTest`, que ya tiene el test escrito. Si alguno dispara la alerta, recalibrar el giro mínimo como se hizo con el sofá |
