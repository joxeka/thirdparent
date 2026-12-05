# Proposal

## Why

La lista de pendientes es una rejilla de tarjetas ordenada por fecha: no se ve de un vistazo cuánto queda para cada fecha límite ni qué toca esta semana. José Carlos lo pidió así:

> La forma de mostrar los pendientes...debería agrupar por día, piensa como hacerlo bien de forma intuitiva...me gusta así tipo tarjeta pero me facilitar ver por fecha, para saber cuanto queda para el límite, etc y agrupados...no se hazme una propuesta.

Sobre el prototipo `docs/prototipos/pendientes-por-fecha.html` respondió:

> Si, hoy como tramo aparte, y en la Home por ejemplo sólo los de los próximos 7 días? configurable?

Después propuso juntar la agenda y los pendientes:

> Me da la sensación de que se puede unir en una sola vista la agenda y los pendientes....diferenciandolos de alguna forma (lo que haya que comprar, preparar que se diferencie de alguna forma de una cita medica o una cita en el colegio, o una función) no se proponme algo

Y sobre el prototipo `docs/prototipos/agenda-unificada.html`:

> Me encaja así, en dos columnas se distingue mejor. Quitamos del todo la vista semanal?? pero limitando por ejemplo a 10 días?

Y, ya con la agenda por días hecha:

> La agenda, que sea la página de inicio...fusionalas, porque quiero que salga el espacio de hoy, y lo importante. Lo de Esta semana y lo de los niños no hace falta, se puede ir mediante el menú Hijos

## What Changes

- **La agenda es el inicio:** `/familia` enseña el saludo, los avisos del correo, lo importante y, debajo, la agenda por días. Sin bloques Esta semana, Pendientes ni Tus hijos (los hijos, desde el menú). El menú pierde la entrada Agenda y `/agenda` lleva al inicio.
- **Agenda por días en dos carriles:** el inicio enseña, día a día, lo que pasa (cosas de la agenda, como tarjeta con su hora) y lo que hay que preparar (pendientes, como nota punteada con casilla de hecho). Cada día dice lo que falta para él; los días se agrupan en Hoy, Esta semana, La semana que viene y, más allá, por semanas. Una cosa de la agenda dice cuántas cosas hay que preparar para ella.
- **Diez días cada vez:** desde hoy, con lo que se quedó sin preparar a tiempo delante; pasos a los diez siguientes y a los anteriores, y cuántos pendientes quedan más allá.
- **Resumen, filtro por hijo y por carril** (todo, lo que pasa, lo que preparar).
- **Sin vista semanal ni sección Pendientes en el menú:** `/pendientes` lleva a la agenda con lo que hay que preparar; los formularios de pendientes siguen igual.
- **Sin ajuste de días del inicio:** el bloque Pendientes del inicio y su ajuste de cuántos días enseñar, que llegaron a hacerse en este change, desaparecen con la fusión.

Concreta cosas que la petición no decía:
- que «Esta semana» acaba el domingo y «La semana que viene» es la semana siguiente de lunes a domingo;
- que lo importante solo sale cuando la agenda empieza hoy, no al pasar a otros días;
- que el inicio deja de tener tarjeta aparte con la comida del cole, porque cada día ya lleva su línea;
- que fuera de hoy no se repite lo vencido, y que tras guardar se vuelve a los días donde se ve lo guardado;
- que los pendientes hechos de esos días salen plegados al final;
- que la marca de importante sigue en cada tarjeta de la agenda.

## Capabilities

### New Capabilities

### Modified Capabilities
- `agenda`: la vista semanal se sustituye por la agenda por días en dos carriles, diez días cada vez.
- `pendientes`: se ven en la agenda; `/pendientes` lleva allí.
- `panel-familia`: el inicio es la agenda; Hoy e Importante cambian, y se quitan Esta semana y el bloque Pendientes.

## Impact

- Migración `V5__familia_dias_pendientes.sql` (columna en `familia`), ya aplicada en local; la columna queda sin uso hasta que una migración nueva la quite.
- `pendientes`: `Plazos` (lo que falta para una fecha); `PendienteVista` lleva la cosa de la agenda ligada; consulta de hechos entre dos fechas; se quita la plantilla de la lista.
- `familia`: `AgendaPorDias`, `AgendaPorDiasService` y `AgendaPorDiasController` en `/familia` (en `familia` porque junta agenda y pendientes sin crear un ciclo); plantilla `familia/inicio`; se quitan `agenda/semana` y el GET de `AgendaController`.
- `common.web`: `RutaAgenda` con los diez días y a qué días volver.
- `familia`: `PanelFamiliaService` solo calcula lo importante; `/familia/ajustes` se queda con las reglas por remitente del correo.
- Sin dependencias nuevas.
