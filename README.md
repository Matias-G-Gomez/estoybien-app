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
| **RF01** Perfil y contactos | La persona carga su nombre y datos médicos opcionales, y elige sus contactos de emergencia (desde la agenda o a mano) en orden de prioridad | ✅ Implementado |
| **RF02** Detección en segundo plano | Acelerómetro + giroscopio detectan caída libre → impacto → inactividad. Activity Recognition descarta los picos yendo en un vehículo. Funciona con la app cerrada y la pantalla bloqueada | ✅ Implementado · ⏳ Falta calibrar con pruebas reales (P-03) |
| **RF03** Confirmación | Pantalla completa "¿Estás bien?" con cuenta regresiva, alarma, vibración y flash. También se puede pedir ayuda a mano desde Inicio | ✅ Implementado |
| **RF04** Alerta a contactos | SMS a todos con mensaje, hora, link de ubicación y datos médicos, y llamada en cascada del contacto 1 al último | ✅ Implementado · ⏳ Flujo unificado y paso al 911 en desarrollo (P-11, P-12) |

<!-- COMPLETAR al final: actualizar la columna "Estado" con lo que quedó implementado. -->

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

## Cómo probar sin generar emergencias reales

> **Nunca probar contra el 911 ni el 107 reales.** Para probar llamadas y SMS, cargar como contacto el número de un compañero.

- **Probar alerta** (en Inicio o en Ajustes) recorre la pantalla "¿Estás bien?" en **modo prueba**: no envía SMS ni llama a nadie.
- **Pedir ayuda** en Inicio dispara una alerta **real**: solo usarla con contactos de prueba.
- Para simular una caída en un celular real: dejarlo caer sobre una cama o un colchón desde ~1 m y no moverlo durante 2 s.

**Tests unitarios:** en Android Studio, clic derecho sobre la carpeta de tests (`com.uade.estoybien (test)` en la vista *Android*) → **Run 'Tests in…'**. Desde la terminal: `./gradlew testDebugUnitTest`.

<!-- COMPLETAR al final: cantidad total de tests y qué cubren. -->

## Tecnologías

| Tecnología | Versión | Para qué |
| --- | --- | --- |
| Kotlin | 2.0.21 | Lenguaje |
| Jetpack Compose + Material 3 | BOM 2024.11.00 | Toda la interfaz |
| Navigation Compose | 2.8.4 | Navegación entre pantallas |
| ViewModel + StateFlow + Coroutines | Lifecycle 2.8.7 | Estado de cada pantalla (MVVM) |
| Hilt | 2.52 | Inyección de dependencias |
| Room | 2.6.1 | Perfil, contactos, eventos e intentos de aviso |
| DataStore (Preferences) | 1.1.1 | Ajustes |
| Google Play Services Location | 21.3.0 | Ubicación y Activity Recognition |
| SensorManager | SDK | Acelerómetro y giroscopio |
| Foreground Service | SDK | Detección con la app cerrada |
| SmsManager, `ACTION_CALL`, CallLog | SDK | SMS y llamadas en cascada |
| JUnit 4 + kotlinx-coroutines-test | — | Tests unitarios |

`compileSdk` y `targetSdk` 35 · `minSdk` 26 (Android 8.0).

## Arquitectura

MVVM + Clean Architecture en tres capas. El dominio es Kotlin puro (no importa nada de Android) y se testea sin celular.

```
app/src/main/java/com/uade/estoybien/
├── domain/        Modelos, reglas, detector de caídas, casos de uso, interfaces de repositorio
├── data/          Room, DataStore, sensores, ubicación, SMS, llamadas, alarma
├── presentation/  Pantallas Compose, ViewModels, servicio de monitoreo, tema
└── di/            Módulos de Hilt
```

Detalle de las capas, el recorrido de una alerta y las convenciones: [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

## Decisiones y limitaciones

- Cambios respecto de la preentrega y su motivo: [docs/DECISIONES.md](docs/DECISIONES.md).
- Limitaciones conocidas (911, buzón de voz, fabricantes, permisos): [docs/LIMITACIONES.md](docs/LIMITACIONES.md).
- Tareas pendientes de la v1: [docs/PENDIENTES.md](docs/PENDIENTES.md).

## Forma de trabajo

Ramas, commits, pull requests y uso de IA: [CONTRIBUTING.md](CONTRIBUTING.md).
