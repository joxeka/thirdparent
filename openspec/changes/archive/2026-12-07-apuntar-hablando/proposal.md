## Why

Apuntar a mano obliga a abrir un formulario por cada cita y otro por lo que hay que preparar. José Carlos lo pidió así:

> «me gustaría que se pudieran crear citas y apuntar preparatios a mano, pero me gustaría poder tener una especia de chatbot, que le diga a voz viva que cree algo, y me vaya preguntando y la cree por mi, si tener que hacerlo a mano, diseñalo también»

Tras ver la propuesta y el prototipo (`docs/prototipos/asistente-voz.html`) respondió: «Me vale, empezando con el reconocimiento de voz en el navegador, y cambia los formularios manuales».

## What Changes

- Asistente «Apuntar hablando» en el inicio: la familia dice o escribe lo que quiere apuntar, el asistente pregunta lo que falta (día, para quién, hora y si hay que preparar algo), enseña lo que va a apuntar y solo lo guarda cuando la familia lo confirma.
- La voz se reconoce en el navegador; si el navegador no puede, se escribe. Transcribir con un servicio externo queda fuera de este change.
- Para entender la frase se usa el servicio de IA ya configurado para el correo del cole.
- Formularios a mano: tras apuntar se ve un aviso de lo apuntado; tras apuntar una cita se ofrece añadir lo que hay que preparar para ella; «Importante» se puede marcar en el propio formulario.

Concreciones que la petición no decía y que se acordaron en la propuesta: la hora «a las 5» sin más se entiende de la tarde; con un solo hijo no se pregunta para quién; las actividades semanales no se apuntan hablando.

## Capabilities

### New Capabilities
- `asistente`: apuntar en la agenda y en lo que hay que preparar conversando, por voz o por escrito.

### Modified Capabilities
- `agenda`: aviso tras apuntar una cita o algo que preparar, y oferta de añadir lo que hay que preparar tras una cita.
- `panel-familia`: «Importante» desde el formulario.

## Impact

- Paquete nuevo `asistente` (controlador, servicio, borrador en sesión), plantillas y JavaScript propios.
- `ClienteIa` gana una petición genérica de salida estructurada en los dos proveedores.
- Formularios de agenda y pendientes, sus controladores y modelos (marca de importante al guardar).
- Sin migraciones: el borrador no se guarda en la base de datos.
