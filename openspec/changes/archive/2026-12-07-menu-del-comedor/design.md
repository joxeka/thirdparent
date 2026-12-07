# Design

## Context

Cada correo se manda una vez al servicio de IA con salida estructurada estricta, y lo que devuelve se aplica en una transacción. Los correos del menú traen el PDF enlazado desde Alexia, que ya se descarga y se envía como adjunto.

## Decisions

### D1. El menú va en la misma respuesta de la IA
La respuesta gana un campo `menu`, nulo si el correo no trae menú: nombre, si es un cambio puntual y los días con sus platos. Así no hay una segunda llamada ni hace falta clasificar antes los correos. Los platos no se apuntan como cosas de la agenda: llenarían cada día con tres entradas.

### D2. Menús por nombre; días por fecha
Un menú es de una familia y se identifica por su nombre («General», «Sólido»). Cada día se guarda una vez por menú: leer otra vez el mismo correo o un cambio puntual sustituye ese día y no duplica nada. Se guardan también los días ya pasados del mes, porque no estorban y permiten volver a leer un correo sin perder el día de hoy; solo se enseñan de hoy en adelante.

### D3. A qué menú va lo leído
Nombre vacío → «General». Si coincide (sin mayúsculas ni tildes) con un menú de la familia, va a ese. Si es un cambio puntual, no coincide y la familia tiene un solo menú, va a ese. Si no, se crea un menú con ese nombre.

### D4. La elección de cada hijo vive en `comedor`
Una fila por hijo con su menú (nulo: «el que mande el cole») y si come en el cole. Sin fila, come y su menú es automático. Va en una tabla propia, borrada en cascada con el hijo, para que `hijos` no dependa de `comedor`. «El que mande el cole» se resuelve al menú único de la familia; con varios, al llamado «General», y si no hay ninguno con ese nombre, a ninguno (la ficha pide elegir).

### D5. Dónde se ve
`AgendaPorDias` recibe la comida de cada día ya agrupada y la pone primero en el carril de lo que pasa; un día solo con comida también sale, pero no cuenta en el resumen. Respeta el filtro por hijo. La agenda vive en el inicio (`/familia`) desde que se juntaron; la tarjeta aparte con los próximos días se quitó entonces porque repetía la línea de cada día.

### D6. Lo que queda de un correo
La regla de `correo-del-cole` sigue igual: del correo se guarda lo de siempre. Los platos son lo que se apunta a partir del correo, como el título de una cosa de la agenda, y se guardan como datos del menú, no del correo.

## Risks

- Si el cole vuelve a mandar dos menús sin decir para quién es cada uno, la familia tendrá que elegir en la ficha de cada hijo; hasta entonces, sin «General», no se enseña nada para ese hijo.
- Un PDF con el menú en una tabla compleja puede leerse mal; se corrige leyendo otra vez el correo o se ve en el propio PDF.
