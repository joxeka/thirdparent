# Design

## Context

El inicio (`/familia`) enlaza cada cosa que preparar (filas de arriba y lista dentro de cada cita del calendario) y cada cita a `/pendientes/{id}/editar` y `/agenda/{id}/editar`. Ya existe un `<dialog>` en la app (el asistente «Apuntar hablando»), con su CSS y su JS.

## Decisiones

### Aspecto: A con el color del hijo (elegido el 7-12-2026)
José Carlos eligió A, con estos cambios: «me gusta que las fichas tengan el color del hijo, y no sólo una raya a la izquierda» y «Lo que hay que preparar que se vea como lo has hecho para la C también con la linea discontinua del color del hijo». Tras ver la cartulina teñida, pidió: «Vuelve al formato original, porque parece que se lee peor, pero en las citas en lugar solo un borde gordo a la izquierda, un borde mas grueso en toda la ficha, pero el fondo como antes». Así, cada cita (ficha de la ventana, citas del calendario y recuadro «Para») conserva su fondo de antes y cambia la raya de la izquierda por un borde grueso del color del hijo alrededor de toda la ficha; lo que hay que preparar son notas punteadas del color del hijo, con su casilla de hecho (preview enviada, pendiente de su visto bueno).

Propuestas que se enseñaron:
Tres propuestas, con maquetas a 1280 y 390 px:
- **A · Ventana centrada en dos columnas** (recomendada). Detalle a la izquierda, lo ligado a la derecha sobre fondo algo más oscuro; Cancelar y Editar abajo. En el móvil ocupa la pantalla y apila las dos partes.
- **B · Panel lateral.** Entra por la derecha y deja ver el inicio; dos columnas dentro. En el móvil, hoja desde abajo.
- **C · Nota con notas enlazadas.** Ventana centrada; el detalle como nota de cartulina con cinta del color del hijo y lo ligado como notas punteadas con «Ver ›». En el móvil, pestañas «La cita | Preparar · 2».

### Carga del detalle
Rutas nuevas que devuelven solo el fragmento de la ventana: `GET /agenda/{id}/detalle` (con `dia` opcional, el día pulsado en el calendario, para las que se repiten) y `GET /pendientes/{id}/detalle`. Las sirve `DetalleController` del paquete `familia` con `DetalleService`, que junta la cita y sus pendientes con los servicios de agenda y pendientes; esos comprueban que la cosa es de la familia (404 si no) y cargan lo ligado con las consultas que ya había (sin N+1). Las cosas de la agenda que se repiten no tienen nada ligado: solo detalle.

### Mejora progresiva
Los enlaces conservan su `href` al editor. Un JS (`detalle.js`) los intercepta con `data-detalle`, pide el fragmento con `fetch`, lo mete en un único `<dialog>` y lo abre con `showModal()`. Si falla la carga, sigue el enlace. Al cerrar, el foco vuelve al enlace pulsado.

### Acciones dentro de la ventana
Hecho, material e importante siguen siendo los formularios POST con CSRF de siempre, con `volver` a la propia ventana: el JS los envía con `fetch`, la respuesta (tras la redirección) es la ventana ya cambiada y la pinta; al cerrar tras un cambio se recarga el inicio para que las listas cuadren. «Editar» lleva al editor de siempre, que al guardar vuelve como dice «Volver a sus días».

### Portada
El ejemplo de `home.html` lleva una ventana de ejemplo estática que se abre al pulsar el «Disfraz de pastor», con datos inventados y marcada como ejemplo para lectores de pantalla. En lugar de «Editar», su botón principal es «Crear mi familia».

## Riesgos

- Dos fuentes de verdad visual (lista y ventana) tras marcar hecho: se resuelve recargando al cerrar.
- Accesibilidad: `<dialog>` modal nativo, título enlazado con `aria-labelledby`, objetivos de 44 px y foco visible.

## Preguntas abiertas

Ninguna: José Carlos aprobó la última preview («Si, perfecto»).
