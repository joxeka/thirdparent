## Why

La ventana de detalle ya evita salir del inicio para ver una cita o una cosa que preparar, pero «Editar» y los botones de apuntar todavía llevan a otra página. José Carlos lo pidió así:

> «Las pantallas de edición...podrían ser modales igual que hemos hecho con el detalle?»

Vio la maqueta (el formulario dentro de la misma ventana, con «‹ Volver al detalle» arriba y «Borrar», «Cancelar» y «Guardar» fijos abajo) y respondió «Si a todo» a tres preguntas: abrir también en ventana «Apuntar una cita» y «Apuntar algo que preparar», volver al detalle al guardar y subir antes por separado la ventana de detalle y las rayas.

## What Changes

- «Editar» en la ventana de detalle cambia la misma ventana al formulario; «Cancelar» y «‹ Volver al detalle» vuelven al detalle sin guardar.
- «Apuntar una cita», «Apuntar algo que preparar» y «+ Añadir algo que preparar» abren el formulario en la ventana.
- Al guardar o apuntar, la ventana enseña el detalle de lo guardado; al cerrarla, el inicio se recarga.
- Los errores se pintan dentro de la ventana, en el formulario.
- «Borrar» pide confirmación dentro de la ventana y, al borrar, la cierra.
- En el móvil la ventana ocupa la pantalla y los botones quedan fijos abajo.

Concreciones que la petición no decía: lo que llega desde el correo o desde «Apuntar hablando» sigue yendo por su página, y las páginas de edición se quedan para quien no tenga JavaScript o abra el enlace en otra pestaña.

## Capabilities

### Modified Capabilities

- `agenda`: «Detalle en una ventana» (Editar ya no sale de la ventana) y requisito nuevo «Apuntar y editar en la ventana».

## Impact

- Los formularios de cita y de cosa que preparar comparten sus campos entre la página y la ventana.
- Guardar desde la ventana no deja el aviso «Guardado en…» para la siguiente página.
