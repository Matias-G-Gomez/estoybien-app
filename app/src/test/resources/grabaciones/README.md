# Grabaciones de movimientos reales (P-03)

Los CSV de esta carpeta los lee `GrabacionesDetectorTest`. **Solo van grabaciones reales**, sin editar: los datos simulados están en `SimuladorLecturas`.

## Cómo grabar

1. Instalar la versión debug: `./gradlew :app:installDebug`. Aparece un segundo ícono, **EB Grabador** (no existe en la versión release).
2. Elegir el movimiento y tocar **Grabar**. A los 5 s el celular vibra una vez: empieza la grabación. Al terminar vibra dos veces.
3. No bloquear la pantalla mientras graba. Llevar el celular donde lo tendría la persona (bolsillo o riñonera).
   - **Un solo movimiento por grabación.** En `caida_`: caerse una vez y **quedarse quieto, acostado, hasta que vibre dos veces**. El detector espera 2 s de quietud después del golpe, como una persona que no puede levantarse; si te levantás enseguida, la caída se descarta (es lo que tiene que pasar).
   - En `sentarse_`: sentarse una vez y quedarse sentado. En `celular_`: dejarlo caer una vez y no tocarlo hasta que termine.
4. Copiar los archivos a esta carpeta:

   ```bash
   adb pull /sdcard/Android/data/com.uade.estoybien/files/grabaciones/. app/src/test/resources/grabaciones/
   ```

5. Correr `./gradlew :app:testDebugUnitTest`. Cada archivo imprime sus candidatos y sus valores extremos en el reporte del test, para calibrar los umbrales.

## Qué grabar

Al menos 3 grabaciones de cada movimiento. El prefijo del archivo dice qué se espera:

| Prefijo | Movimiento | Se espera |
| --- | --- | --- |
| `caida_` | Dejarse caer sobre un colchón con el celular en el bolsillo | Se detecta |
| `sentarse_` | Sentarse de golpe en una silla o sillón | No se detecta |
| `celular_` | Dejar caer solo el celular sobre una cama | Solo se informa: depende de cómo gire |
| `caminar_` | Caminar normal | No se detecta |
| `colectivo_` | Viajar sentado o parado en un colectivo | No se detecta (**trabajo futuro**: todavía no se grabó; el test se ignora hasta que haya archivos) |

> **Cuidado:** las caídas se hacen solo sobre un colchón en el piso, sin altura y con alguien cerca. Ninguna persona mayor o con problemas de salud participa en estas pruebas.
