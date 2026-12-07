## Petición

> «En las revisiones de correo, el texto se sale de las fichas...dale a una vuelta a como se presenta la informaición por favor, tal vez sería mejor presentar una tarjeta por cada correo por revisar, o lo que tu me sugieras según lo que se haga en la mayoría de sitios»

> «Me gusta la opción B, pero que salga ahí directamente ahí también el boton de dar por revisado»

La opción B es una lista compacta con el correo entero en una ventana (como una bandeja de entrada). Que la ventana tenga su página propia sin JavaScript no lo pidió: es lo que ya hacen el resto de ventanas.

## Tareas

- [x] 1.1 Lista de correos por revisar con asunto, fecha, primer motivo, cuántos quedan por apuntar y «Dar por revisado» en cada fila.
- [x] 1.2 `GET /correo/{id}/revision` (página) y `?ventana=true` (fragmento) con todo el correo; 404 si no es de la familia o no está por revisar.
- [x] 1.3 Estilos sin desbordes en la fila y en la ventana, también en el móvil.
- [x] 1.4 Pruebas en `CorreoControllerTest`.
