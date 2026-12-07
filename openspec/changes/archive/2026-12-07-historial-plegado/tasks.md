## Petición

> «El histórico de correos leidos que utilice también el formato de tarjeta por favor, y que se muestre pinchando o deplegando algun enlace, no cuando entras a la configuración»

Que cada correo del historial se abra en la ventana, como los por revisar, no lo pidió: es para que la fila sea igual de compacta que en la revisión.

## Tareas

- [x] 1.1 Historial plegado en un desplegable «Últimos correos leídos», con filas como las de por revisar.
- [x] 1.2 `GET /correo/{id}` (página) y `?ventana=true` (fragmento) para cualquier correo de la familia; 404 si no es suyo.
- [x] 1.3 Ventana y página sin acciones de revisión para un correo que no está por revisar.
- [x] 1.4 Pruebas en `CorreoControllerTest`.
