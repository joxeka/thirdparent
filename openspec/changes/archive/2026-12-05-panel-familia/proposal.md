# Proposal

## Why

`/familia` es hoy una bienvenida vacía. José Carlos pidió la home de la familia, literal:

> Vamos a diseñar la home de la familia. Arriba un dashboard para ver de un vistazo lo que tengo hoy y esta semana. Y un bloque de importantes (podré marcar cosas como importante, aunque sea mas adelante creo que es bueno que salga). Debe incluir lo de ambos hijos, diferenciando cada uno (color elegible por niño? no se como tu veas mejor).

Después aceptó todas las propuestas sobre lo que se puede apuntar («Todo ok, la parte de salud solo las tres primeras») y añadió:

> Hay muchas veces que hay que entregar trabajos o comprar material para llevar a alguna actividad, eso me gustaría poder registrarlo también, casi siempre tienen una fecha límite, para llevar el material o el trabajo, o un trabajo que hay que hacer necesita comprar material. A veces también hay exibiciones o actuaciones que requieren de comprar disfraz o material también, me gustaría que se pudiaera registrar, un que aparecicera en el dashboard como cosas pendientes también

## What Changes

- **Hijos:** alta, edición y baja de los hijos de la familia, con nombre, fecha de nacimiento y un color propio de una paleta fija, sin repetir entre hermanos.
- **Agenda:** cosas con fecha (citas médicas, cole, extraescolares, cumpleaños, trámites y pagos, otras), de uno o varios hijos o de toda la familia, con hora o para todo el día. Las actividades semanales se apuntan una vez y se repiten solas.
- **Pendientes:** cosas con fecha límite, como entregar un trabajo, comprar material o un disfraz, o pagar. Pueden ir ligadas a una cosa de la agenda (la actuación) y llevar una lista de material que comprar.
- **Importante:** cualquier cosa de la agenda o pendiente se puede marcar como importante.
- **Panel de la familia en `/familia`:** Hoy, Esta semana, Pendientes e Importantes, con el color y el nombre de cada hijo y un filtro por hijo. Diseño del prototipo `docs/prototipos/familia-inicio.html`, al que se añade el bloque de Pendientes.
- **Acceso:** regla explícita de que cada familia solo ve y cambia sus propios datos.

Concreta cosas que la petición no decía (detalle en `design.md`):
- la paleta de seis colores;
- los tipos de la agenda;
- que la repetición es solo semanal;
- que los pendientes vencidos siguen a la vista;
- que lo importante resuelto o pasado deja de mostrarse.

Fuera de este change, cada uno con el suyo después:
- salud: citas médicas con vacunas y alergias;
- invitar al otro progenitor a la familia;
- avisos por correo;
- lo que toca según la edad del hijo.

## Capabilities

### New Capabilities
- `hijos`: los hijos de una familia, su color y su edad.
- `agenda`: las cosas con fecha de la familia y su repetición semanal.
- `pendientes`: las cosas con fecha límite, su material y su relación con la agenda.
- `panel-familia`: la home de la familia con sesión iniciada; es la dueña de la marca de importante y del filtro por hijo.

### Modified Capabilities
- `acceso`: se añade la regla de que cada familia solo accede a sus propios datos.

## Impact

- Paquetes nuevos `hijos`, `agenda`, `pendientes` y `familia` (el panel), con controlador, servicio, repositorio, modelo y DTO.
- Migración `V2__hijos_agenda_pendientes.sql`.
- Plantillas nuevas en `templates/familia/`, `templates/hijos/`, `templates/agenda/` y `templates/pendientes/`; el estilo `static/css/familia.css` ya existe del prototipo.
- Pruebas MockMvc y de integración contra PostgreSQL de pruebas.
