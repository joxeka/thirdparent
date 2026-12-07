# Proposal

## Why

Hoy, pulsar una cita o una cosa que preparar en el inicio lleva directamente a su formulario de edición. Para consultar cuándo es, qué hay que llevar o para qué cita es, la familia sale de la página y entra en un editor que no quería. José Carlos lo pidió así:

> Cuando pulse en una preparacion o en una cita, debería mostrar una ventana con el detalle, antes de entrar al editor, al editor sólo cuando en esa ventana pulse editar (otro botón cancelar para salir). Que cargue el detalle en una modal sin salir de la página. Las citas con cosas que preparar que aparezcan el detalle de la cita a la izquierda y lo que hay preparar a la derecha. Si pulso en una cosa que preparar, que salga la cita asociada a la derecha. Si no tienen cosas asociadas que solo salga el detalle. Proponme un diseño o varios y elegimos. Prepara el plan y lo vemos

## What Changes

- Pulsar el título de una cita o de una cosa que preparar en el inicio (`/familia`) abre una ventana con su detalle, cargada sin salir de la página.
- Cita con cosas que preparar: detalle de la cita a la izquierda y sus cosas que preparar a la derecha. Cosa que preparar ligada: su detalle a la izquierda y la cita a la derecha. Sin nada ligado: solo el detalle.
- La ventana tiene «Editar», que lleva al formulario de siempre, y «Cancelar», que la cierra (también la X, Esc y pulsar fuera). Al guardar en el editor se vuelve como hasta ahora.
- En el móvil la ventana ocupa la pantalla y las dos partes van una debajo de otra (o en pestañas, según el diseño elegido).
- La portada (`/`) refleja el cambio: su ejemplo abre una ventana de ejemplo.

Concreta cosas que la petición no decía:
- desde la ventana se puede marcar hecho y el material, como en el inicio, sin cerrarla;
- pulsar en la ventana una cosa ligada cambia la ventana a esa cosa (no abre otra encima);
- sin JavaScript los enlaces siguen llevando al editor;
- en la cita ligada a una cosa que preparar se listan también las demás cosas de esa cita;
- solo cambia el inicio: el resto de páginas siguen enlazando al editor.

## Capabilities

### Modified Capabilities
- `agenda`: nuevos requisitos «Detalle en una ventana» y «Lo ligado, al lado».
- `portada`: nuevo requisito «Ventana de ejemplo».

## Impact

- Dos vistas nuevas de solo lectura del detalle (cita y cosa que preparar), limitadas a la familia dueña.
- Plantilla y CSS nuevos para la ventana, un JS pequeño sin dependencias; `familia/inicio.html` y `home.html`.
- Sin cambios de esquema ni de dependencias.
