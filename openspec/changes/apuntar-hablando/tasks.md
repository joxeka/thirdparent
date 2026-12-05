# Tasks

Petición: «me gustaría que se pudieran crear citas y apuntar preparatios a mano, pero me gustaría poder tener una especia de chatbot, que le diga a voz viva que cree algo, y me vaya preguntando y la cree por mi». Aprobación: «Me vale, empezando con el reconocimiento de voz en el navegador, y cambia los formularios manuales».

## 1. Formularios a mano

- [x] 1.1 «Importante» en los formularios de agenda y pendientes (alta y edición); prueba de «Importante desde el formulario»
- [x] 1.2 Aviso tras apuntar o guardar en el inicio y oferta de añadir lo que hay que preparar tras apuntar una cita; pruebas de «Preparar algo tras apuntar» y «Aviso al apuntar algo que preparar»

## 2. IA

- [x] 2.1 `ClienteIa.responder` genérico en OpenAI y Anthropic; `extraer` lo usa; pruebas con respuestas grabadas
- [x] 2.2 Instrucciones, esquema e interpretación del asistente; pruebas de «Qué se envía» y «Cerrar sin apuntar»

## 3. Asistente

- [x] 3.1 Borrador en sesión, reglas de preguntas y fechas; pruebas de «Tutoría completa», «Falta para quién», «Falta el día», «A las 5», «Un solo hijo», «Cuaderno firmado»
- [x] 3.2 Revisión, cambiar, descartar, formulario relleno y apuntar en una transacción; pruebas de «Descartar», «Cambiar el día», «Tutoría apuntada», «Servicio caído», «Respuesta con botón»
- [x] 3.3 Controlador con fragmentos, CSRF y disponibilidad; pruebas MockMvc de «Sin clave de IA» y acceso
- [x] 3.4 Ventana del asistente en el inicio: micrófono (Web Speech), texto, conversación accesible; «Navegador sin voz»

## 4. Cierre

- [x] 4.1 `./gradlew build` contra la base de pruebas (195 pruebas; solo falla `CorreoIT` por el cambio de accesibilidad de `correo/inicio.html`, ajeno a este change) y `openspec validate apuntar-hablando --strict`
- [ ] 4.2 Probar en la app; visto bueno de José Carlos; archivar el change
