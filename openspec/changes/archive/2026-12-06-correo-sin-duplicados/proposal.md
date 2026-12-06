# Proposal

## Why

Al leer los correos del cole, ThirdParent a veces apunta dos veces lo mismo. José Carlos lo contó así:

> La importación de eventos a veces duplica cosas, tendría que ser capaz de reconocer que y llega un segundo correo que es el mismo evento, como podríamos hacerlo?

El mismo correo nunca se procesa dos veces, pero un recordatorio, un reenvío o un aviso de cambio es otro correo. Para esos solo había una comparación de títulos: misma fecha, mismo tipo y un título que contiene al otro. Falla cuando el cole lo cuenta con otras palabras («Excursión al Planetario» y «Salida al Planetario de Madrid»), cuando la IA elige otro tipo y cuando cambia la fecha («se aplaza al 15»): entonces se crea otra cosa y la antigua se queda.

Sobre la propuesta (que la IA vea lo ya apuntado y decida si es nuevo, si ya estaba o si cambia algo), José Carlos pidió que vea también lo apuntado a mano:

> Si, pero pasa también los apuntados a mano..,puede que se apunte a mano algo relacionado con el cole tb

## What Changes

- **Lo ya apuntado viaja con el correo:** junto a cada correo, la IA recibe lo que la familia tiene apuntado de hoy en adelante (cosas de la agenda y pendientes sin hacer, vengan de un correo o se apuntaran a mano): título, tipo, fecha, horas e hijos. Ni notas, ni material, ni identificadores internos.
- **La IA decide:** por cada cosa del correo dice si es nueva, si ya estaba apuntada, si cambia una ya apuntada o si el correo la cancela.
- **Un cambio actualiza:** si cambia la fecha o la hora, se corrige la cosa que ya había en lugar de crear otra, y el historial lo cuenta. Una serie que se repite no se cambia sola: queda por revisar.
- **Una cancelación no borra:** el correo queda por revisar con un aviso para que la familia la borre si es así.
- **Comparación de respaldo:** si la IA no reconoce nada, sigue la comparación de títulos en la misma fecha, ahora sin exigir el mismo tipo.

Concreta cosas que la petición no decía:
- que se envía lo apuntado en un plazo fijo de días por delante, con un máximo de cosas, para acotar lo que sale y el coste;
- que de un cambio solo se toman la fecha y las horas: el título, las notas y los hijos que la familia haya puesto se respetan;
- que las cancelaciones se revisan a mano.

## Capabilities

### Modified Capabilities
- `correo-del-cole`: qué se envía al servicio de IA, cuándo una cosa ya estaba apuntada, y cambios y cancelaciones que llegan por correo.

## Impact

- `correo`: `ProcesadorCorreo`, `PeticionIa`, `Extraccion`, los dos clientes de IA y sus pruebas.
- `pendientes`: la búsqueda de pendientes sin hacer en una fecha deja de filtrar por tipo.
- Sin migraciones.
