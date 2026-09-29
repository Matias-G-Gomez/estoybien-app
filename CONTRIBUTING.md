# Cómo trabajamos

## Ramas

| Rama | Uso |
| --- | --- |
| `main` | Solo versiones entregables (preentrega, entrega final). Protegida. |
| `develop` | Integración del trabajo del equipo. Protegida. |
| `feature/<rf>-<descripcion>` | Una rama por tarea. Ej.: `feature/rf02-detector-caidas` |
| `fix/<descripcion>` | Corrección de errores. Ej.: `fix/sms-sin-ubicacion` |
| `docs/<descripcion>` | Documentación. Ej.: `docs/diagrama-arquitectura` |

Siempre se parte de `develop` actualizada:

```bash
git checkout develop
git pull
git checkout -b feature/rf01-contactos
```

## Commits

Formato [Conventional Commits](https://www.conventionalcommits.org/es/), en español, en presente:

```
feat(contactos): agregar reordenamiento por prioridad
fix(alerta): enviar SMS aunque no haya ubicación
docs: agregar diagrama de flujo de pantallas
test(detector): casos de caída libre con datos simulados
refactor(data): extraer mapper de EventoCaida
chore: actualizar dependencias de Compose
```

- Commits chicos y frecuentes: cada uno debe compilar.
- Nada de "cambios", "fix" o "wip" como mensaje.

## Pull requests

1. Siempre hacia `develop` (a `main` solo para entregas).
2. Completar la plantilla: qué cambia, cómo probarlo, issue relacionado.
3. Al menos **1 aprobación** de otro integrante.
4. Se mergea con **Squash and merge** y se borra la rama.

## Issues

Cada tarea es un issue con su etiqueta (`RF01`…`RF04`, `ui`, `docs`, `bug`) y se sigue en el tablero del Project.
