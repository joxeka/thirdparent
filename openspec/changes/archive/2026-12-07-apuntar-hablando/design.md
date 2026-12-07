## Context

La lectura del correo ya usa un servicio de IA configurable (OpenAI o Anthropic) con salida estructurada y un esquema de «cosas» (agenda o pendiente). Los formularios de agenda y pendientes validan y guardan a través de sus servicios. El inicio (`/familia`) es la agenda por días.

## Goals / Non-Goals

**Goals:** apuntar una cita o algo que preparar, con lo que hay que preparar para ella, sin abrir formularios; preguntar solo lo que falta; no guardar nada sin confirmación; usable sin voz (WCAG AA).

**Non-Goals:** transcripción con un servicio externo (segunda fase), actividades semanales, editar o borrar hablando, respuestas habladas del asistente.

## Decisions

1. **Voz en el navegador.** Web Speech API con `lang=es-ES`, pidiendo el reconocimiento en el dispositivo (`processLocally`) cuando el navegador lo admite. Antes de escuchar se consulta `SpeechRecognition.available()`: si el paquete de español está instalado se usa el modo local; si se puede descargar se pide con `install()` para la próxima vez y, mientras, se usa el reconocimiento normal del navegador (si no, Chrome falla con `language-not-supported` sin pedir siquiera el micrófono). Cada error (permiso, sin micrófono, red, sin voz) tiene su aviso. Sin la API (Firefox) el botón explica que se escriba. El servidor solo recibe texto. Alternativa descartada por ahora: `gpt-transcribe` de OpenAI (de pago, el audio sale al proveedor).
2. **La IA interpreta, el servidor pregunta.** Cada frase libre se envía con el borrador actual, la pregunta pendiente, la fecha de hoy y los hijos con sus pistas; la IA devuelve el borrador completo con el mismo tipo de «cosa» que el correo más dos marcas (`para_quien_dicho`, `sin_preparar`). Qué preguntar lo decide el servidor con reglas fijas, así las preguntas son predecibles y se prueban sin IA. Las respuestas rápidas (botones) no llaman a la IA.
3. **Orden de preguntas:** día (siempre que falte o ya haya pasado) → para quién (solo con dos o más hijos y si no se dijo) → hora (solo agenda, una vez) → si hay que preparar algo (solo agenda, una vez; si se dice que sí sin decir qué, se pregunta qué una vez). Tipo y título se deducen.
4. **Borrador en la sesión HTTP**, nunca en la base de datos; se borra al apuntar, descartar o cerrar. Ni la frase ni la respuesta de la IA se registran en logs.
5. **Guardado con los servicios existentes.** El borrador se convierte en `AgendaForm`/`PendienteForm`, se valida con Jakarta Validation y sus reglas cruzadas, y se crea la cita y luego el pendiente ligado (`agendaId`) en una transacción. La fecha límite del pendiente ligado no pasa de la fecha de la cita.
6. **Fragmentos HTML.** Cada turno es un POST con CSRF (cabecera desde metaetiquetas) que devuelve un fragmento Thymeleaf; el JavaScript lo añade a la conversación. El escape lo hace Thymeleaf, no el JavaScript.
7. **Petición genérica en `ClienteIa`:** `responder(instrucciones, texto, esquema)` devuelve el JSON de la salida estructurada; `extraer` del correo pasa a usarla. El modelo es el configurado para la IA.
8. **Formulario relleno.** «Abrir en el formulario» lleva al formulario de agenda (o de pendiente) relleno con el borrador; lo que hay que preparar se ofrece después con la nueva oferta tras apuntar, relleno también.
9. **Disponibilidad:** el botón solo sale si el servidor tiene la clave de IA; no depende de la clave de cifrado del correo.

## Risks / Trade-offs

- [Chrome sin modo en dispositivo envía el audio a Google] → Se pide el modo local cuando existe y el texto siempre está disponible; queda escrito en la spec.
- [Latencia de la IA en cada frase] → Las respuestas rápidas no llaman a la IA; las instrucciones son cortas.
- [La IA se equivoca de tipo o de título] → La tarjeta de revisión lo enseña y se corrige diciéndolo o en el formulario.

## Open Questions

- Si en la práctica la voz del navegador falla en el iPhone, segunda fase con transcripción de OpenAI.
