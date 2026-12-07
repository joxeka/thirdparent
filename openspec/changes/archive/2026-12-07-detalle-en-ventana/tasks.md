# Tasks

## 0. Elegir

- [x] 0.1 José Carlos elige diseño: A con el color del hijo y notas punteadas; se marca hecho desde la ventana
- [x] 0.2 Confirmado el borde grueso del color del hijo en las citas de toda la web (fondo como antes): «Si, perfecto»
- [x] 0.3 Borde grueso del color del hijo en las citas del calendario y el recuadro «Para» (familia.css)

## 1. Detalle en el servidor

- [x] 1.1 Servicio de detalle de cita (con sus pendientes) y de pendiente (con su cita y las demás cosas de la cita), limitado a la familia, sin N+1
- [x] 1.2 `GET /agenda/{id}/detalle` y `GET /pendientes/{id}/detalle` con el fragmento `fragmentos/detalle.html`; MockMvc: «Cita con cosas que preparar», «Cosa que preparar ligada», «Sin nada ligado», «Lo de otra familia» (404) y sin sesión a `/login`

## 2. Ventana en el inicio

- [x] 2.1 `<dialog>` único, `detalle.css` y `detalle.js` (fetch, showModal, Esc, foco de vuelta, cambio a lo ligado, envío de hecho/material con CSRF y recarga al cerrar)
- [x] 2.2 `data-detalle` en las filas de arriba, las citas y las cosas del calendario de `familia/inicio.html`; «Editar» al editor de siempre; prueba de «Editar y cancelar»
- [x] 2.3 Comprobar a 1280 y 390 px, teclado y lector de pantalla

## 3. Portada

- [x] 3.1 Ventana de ejemplo en `home.html` y prueba de «Ventana de ejemplo»

## 4. Cierre

- [x] 4.1 `./gradlew test --tests '*Test'` (194), `openspec validate --strict` y archivar; las `*IT` no se tocan ni se ejecutaron
