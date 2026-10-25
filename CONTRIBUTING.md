# Cómo trabajamos

Reglas del equipo para que el repo muestre el trabajo de cada integrante y nadie pise el de otro.

## Tareas

Cada tarea tiene un ID `P-xx` de [docs/PENDIENTES.md](docs/PENDIENTES.md) y un responsable según el plan del equipo.

1. Crear un **issue** con la plantilla "Tarea", el ID en el título (`[P-18] Máximo 3 contactos`) y su etiqueta (ver [Issues](#issues)). Moverlo en el tablero del Project a medida que avanza.
2. Una tarea = una rama = un PR. Si dos tareas tocan los mismos archivos, se hacen juntas (ej.: P-54 + P-16).
3. Antes de empezar, revisar qué archivos va a tocar la tarea y si otro PR abierto los modifica. Si es así, esperar a que se mergee o coordinar con su autor.

## Ramas

| Rama | Uso |
| --- | --- |
| `main` | Solo versiones entregables (preentrega, entrega final) |
| `develop` | Integración del trabajo del equipo. Toda rama nueva sale de acá |
| `feature/pXX-descripcion` | Una por tarea. Ej.: `feature/p59-ajustes` |
| `fix/descripcion` | Corrección de errores. Ej.: `fix/sms-sin-ubicacion` |
| `docs/descripcion` | Solo documentación. Ej.: `docs/base` |

Crear una rama desde **Android Studio**:

1. Clic en el nombre de la rama (arriba) → **develop** → **Checkout**.
2. **Git → Pull**.
3. Clic en **develop** → **New Branch…** → nombre de la rama → **Create**.

O desde la **terminal**:

```bash
git checkout develop
git pull
git checkout -b feature/p18-max-contactos
```

> Siempre desde `develop` actualizada, **nunca desde otra rama `feature/`**: si no, el PR arrastra cambios de otra tarea.

## Commits

Formato [Conventional Commits](https://www.conventionalcommits.org/es/), en español:

```
tipo(alcance): qué cambia, en presente

- detalle 1
- detalle 2

Closes P-xx
```

| Tipo | Cuándo |
| --- | --- |
| `feat` | Funcionalidad nueva |
| `fix` | Corrección de un error |
| `test` | Solo tests |
| `refactor` | Cambio de código sin cambiar el comportamiento |
| `docs` | Documentación |
| `chore` | Configuración, dependencias, Gradle |

Ejemplos reales del repo:

```
feat(ajustes): pantalla de ajustes y tiempo 15/20/30 s
feat(alerta): rediseño de "¿Estás bien?" con botones de 120 y 72 dp
feat(inicio): saludo por horario, botón Pedir ayuda y lista de a quién avisamos
```

- Commits chicos y frecuentes: cada uno compila.
- Nada de "cambios", "fix" o "wip" como mensaje: tiene que decir qué cambia.
- En la ventana de commit, tildar **solo** los archivos de la tarea. Nunca `.idea/` ni `local.properties`.
- Los avisos de **TODO** al commitear son normales si son pendientes a propósito (`TODO(P-xx): …`).

## Pull requests

1. Siempre hacia **`develop`**.
2. Título: `P-xx: descripción corta`. Ej.: `P-55: rediseño de "¿Estás bien?" (botones jerarquizados y fondo de alerta)`.
3. Descripción con la plantilla: qué cambia, archivos, decisiones, cómo probarlo y checklist.
4. Tildar en el checklist solo lo que realmente se hizo (por ejemplo, "Probado en el emulador").
5. Asignar como **reviewer** a otro integrante.

**Nadie mergea su propio PR.** Quien revisa:

1. Lee los cambios en la pestaña **Files changed** y prueba los pasos de "Cómo probarlo".
2. **Review changes** → **Approve** (o **Request changes** con comentarios).
3. Con la aprobación: **Squash and merge** → **Delete branch**.

Después del merge, cada uno actualiza su copia: **develop** → **Git → Pull**.

## Antes de pedir revisión

- [ ] La app compila y corre en el emulador (Pixel 8 API 37.1).
- [ ] Probé los pasos de "Cómo probarlo".
- [ ] Corrí los tests y están en verde.
- [ ] Las pruebas de llamadas y SMS usaron números de compañeros, **nunca el 911 o el 107**.
- [ ] No hay archivos de otra tarea en el PR.

## Issues

Cada tarea es un issue con su etiqueta y se sigue en el **tablero del Project** (columnas *Todo* → *In progress* → *Done*).

| Etiqueta | Para qué |
| --- | --- |
| `RF01` … `RF04` | Tareas de cada requisito funcional |
| `ui` | Pantallas, diseño y accesibilidad |
| `docs` | Documentación |
| `bug` | Errores (plantilla "Bug") |

El ID `P-xx` va en el título; la etiqueta indica a qué requisito o área pertenece. Ej.: `[P-55] Rediseño de "¿Estás bien?"` → `RF03` + `ui`.

## Convenciones de código

Resumen; el detalle está en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md#convenciones).

- `domain/` no importa nada de `android.*`.
- Cada pantalla: `XxxScreen.kt` + `XxxViewModel.kt` con un `StateFlow` de estado.
- Conceptos del negocio en español (`ContactoEmergencia`, `DetectorCaidas`); sufijos técnicos en inglés (`Repository`, `ViewModel`, `UseCase`, `Impl`).
- Comentarios KDoc que expliquen **por qué**, citando el requisito (`RF02`, `P-55`).
- Lógica nueva del dominio, con su test.

## Uso de IA

La consigna permite usar IA como apoyo, siempre que el equipo pueda explicar el código. Antes de incorporar algo generado por IA, poder responder:

- ¿Qué problema resuelve este código?
- ¿Qué capa modifica?
- ¿Qué dependencias agrega?
- ¿Hay una alternativa más simple?
- ¿Cómo comprobamos que funciona?
- ¿Qué pasa si falla?

En cada PR, el checklist incluye "Se usó IA: entiendo y puedo explicar el código incorporado".
