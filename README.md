# EstoyBien — Detección de caídas para adultos mayores

App Android que detecta caídas de adultos mayores (+60) y personas con movilidad reducida, le pregunta a la persona si se cayó y, según la respuesta, avisa por SMS o llama en cascada a sus contactos de emergencia.

Trabajo Práctico Obligatorio — **Desarrollo de Aplicaciones I**, UADE (Facultad de Ingeniería y Cs. Exactas).

## Integrantes

| Nombre | Rol principal | GitHub |
| --- | --- | --- |
| _(completar)_ | Arquitectura e integración | @_usuario_ |
| _(completar)_ | Sensores y detección | @_usuario_ |
| _(completar)_ | Persistencia y alertas | @_usuario_ |
| _(completar)_ | UI / UX y documentación | @_usuario_ |

## Qué hace la app

1. **RF01 — Perfil y contactos:** la persona carga sus datos (y datos médicos opcionales) y hasta 5 contactos de emergencia ordenados por prioridad.
2. **RF02 — Detección en segundo plano:** acelerómetro + giroscopio detectan la secuencia caída libre → impacto → inactividad. Activity Recognition descarta falsos positivos (por ejemplo, frenadas en un vehículo).
3. **RF03 — Confirmación:** pantalla completa "¿Te caíste?" con cuenta regresiva, alarma, vibración y flash.
4. **RF04 — Alerta:**
   - Sin respuesta → SMS a todos los contactos con mensaje predeterminado y ubicación.
   - "Me caí" → llamada en cascada del contacto 1 al 5 (+ SMS a todos).

## Tecnologías

Kotlin · Jetpack Compose (Material 3) · Navigation Compose · ViewModel + StateFlow · Coroutines/Flow · Room · DataStore · Hilt · SensorManager · Activity Recognition Transition API · Fused Location Provider · Foreground Service · SmsManager / Telephony.

## Arquitectura

MVVM + Clean Architecture en tres capas:

```
app/src/main/java/com/uade/estoybien/
├── presentation/   # Pantallas Compose, ViewModels, MonitoreoService
├── domain/         # Modelos, casos de uso, interfaces de repositorio (Kotlin puro)
├── data/           # Repositorios, Room, DataStore, sensores, ubicación, telefonía
└── di/             # Módulos de Hilt
```

Flujo: `UI → ViewModel → UseCase → Repository → Local / Dispositivo`.
El detalle y los diagramas están en la documentación de la preentrega.

## Cómo ejecutar

**Requisitos:** Android Studio (última versión estable), JDK 17, dispositivo o emulador con Android 8.0 (API 26) o superior.

```bash
git clone https://github.com/<organizacion-o-usuario>/estoybien.git
cd estoybien
```

1. Abrir la carpeta en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar la configuración `app` en un dispositivo físico (recomendado: el emulador no simula caídas reales ni SMS).
3. Conceder los permisos que pide el onboarding.

## Estado del proyecto

- [ ] Etapa 1 — Preentrega de análisis y diseño
- [ ] Etapa 2 — Implementación y entrega final

## Limitaciones conocidas

- Android no informa directamente si el contacto atendió la llamada; se infiere por la duración en el registro de llamadas. Un contestador automático cuenta como "atendida".
- Los permisos de SMS y llamadas tienen restricciones en Google Play; la app se distribuye como APK.
- Los umbrales del detector son empíricos y se calibran durante las pruebas.

## Forma de trabajo

Ver [CONTRIBUTING.md](CONTRIBUTING.md).
