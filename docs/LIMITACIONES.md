# Limitaciones conocidas

Lo que la app no puede hacer, o hace con restricciones, y por qué. Varias son límites de Android, no de la implementación.

## De la plataforma (Android)

| Limitación | Qué pasa | Cómo lo mitigamos |
| --- | --- | --- |
| **No se puede llamar sola al 911 / 107** | Android protege los números de emergencia: una app común solo puede abrir el marcador con el número cargado y la persona tiene que tocar "Llamar". Solo pueden llamar sin intervención las apps del sistema o la elegida como "Teléfono predeterminado" | Antes del 911 ya se avisó a los contactos por SMS y llamada. La alarma sigue sonando para que alguien cercano escuche |
| **No se sabe con certeza si el contacto atendió** | Android no informa si la otra persona levantó. Se infiere por la duración en el registro de llamadas: un **buzón de voz cuenta como "atendió"** | Se considera atendida solo si dura 10 s o más (P-13). Todos los contactos reciben además el SMS con la ubicación |
| **Fabricantes que cierran servicios** | Algunas marcas (Xiaomi, Samsung, Huawei, entre otras) detienen apps en segundo plano para ahorrar batería, y la detección puede pararse | Servicio en primer plano con notificación fija y reinicio al encender el teléfono. Recomendación al usuario: excluir EstoyBien de la optimización de batería |
| **Permisos restringidos en Google Play** | SMS, registro de llamadas y llamadas directas tienen restricciones de política en la tienda | La app se distribuye como APK (ya estaba fuera de alcance en la preentrega) |
| **Notificaciones denegadas** | Sin `POST_NOTIFICATIONS`, la pantalla "¿Estás bien?" puede no aparecer con el teléfono bloqueado (la alerta igual corre) | Se pide en la bienvenida; mostrarlo como permiso esencial es P-61 |
| **Permisos que no existen en Android viejos** | "Actividad física" existe desde Android 10 y "Notificaciones" desde Android 13 | En versiones anteriores no se piden y la app funciona igual |

## De la detección

| Limitación | Detalle |
| --- | --- |
| **Umbrales empíricos** | Los valores de caída libre, impacto e inactividad se eligieron con referencias generales y deben calibrarse con pruebas reales (P-03) |
| **El celular tiene que estar encima** | Si el teléfono está sobre una mesa, no detecta la caída de la persona |
| **Dejar caer el celular parece una caída** | Produce caída libre, impacto y quietud, igual que una caída real. Por eso existe la pantalla "¿Estás bien?" |
| **El emulador no simula caídas** | Para probar la detección hace falta un celular real |

<!-- COMPLETAR después de P-03: resultados de la calibración (qué movimientos se detectaron y cuáles no). -->

## De conectividad

No hace falta internet: los SMS y las llamadas van por la red celular y el GPS funciona sin datos.

| Situación | Qué pasa |
| --- | --- |
| Sin internet, con señal | Todo funciona. La ubicación puede tardar más (solo GPS) |
| Sin señal celular | La alerta se registra y los SMS se reintentan hasta 3 veces; si no salen, quedan como fallidos en el historial |
| Sin GPS | El SMS sale igual, con el texto "ubicación no disponible" |

<!-- COMPLETAR después de P-78: resultados de la prueba en un celular real (pantalla bloqueada, modo avión, sin chip). -->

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
