# Design

## Context

Ya existen hijos, agenda y pendientes, con sus servicios y validaciones (specs `hijos`, `agenda` y `pendientes`). La motivación y el alcance están en `proposal.md`. La regla del proyecto dice que las credenciales van siempre en variables de entorno, que los datos de menores solo se envían fuera si la spec lo dice y que en las pruebas los servicios externos se sustituyen por dobles.

## Goals / Non-Goals

**Goals:**
- Que José Carlos pueda usarlo pronto con su propio Gmail.
- Que pasar a OAuth para otras familias solo cambie cómo se obtienen los correos, no lo que se hace con ellos.

**Non-Goals:**
- OAuth con la API de Gmail, aunque se deja preparado (D1 y «Paso a OAuth»).
- Leer correos en tiempo real o con notificaciones push. Basta con leer cada cierto tiempo.
- Guardar copias de los correos o de sus adjuntos.
- Una pantalla de administración para la API key y los ajustes.

## Decisions

### D1. Una fuente de correo intercambiable
Un nuevo paquete `correo` reparte el trabajo en tres piezas:
- `FuenteCorreo`, una interfaz con `etiquetas(conexion)` y `nuevos(conexion, desde)`. Devuelve correos ya normalizados (`CorreoLeido`: identificador, fecha, asunto, texto, adjuntos en memoria y enlace a Gmail).
- `ProcesadorCorreo`, que hace la extracción con IA y la creación. No sabe de dónde viene el correo.
- `LecturaCorreoService`, que coordina la lectura programada y la que pide la familia.

Hoy solo existe `ImapGmailFuente`. Para otras familias se añadirá `GmailApiFuente` con OAuth sin tocar el procesador. La conexión guarda un `tipo` (IMAP de momento) para elegir la fuente.

Alternativa descartada: llamar a IMAP directamente desde el procesador. Habría que reescribirlo para OAuth.

### D2. IMAP en solo lectura
Se usa Jakarta Mail (Angus Mail, a través de `spring-boot-starter-mail`) contra `imap.gmail.com:993` con SSL:
- En Gmail, cada etiqueta es una carpeta IMAP, y una etiqueta anidada como «Cole/Lucía» se llama igual.
- La carpeta se abre con `READ_ONLY` (EXAMINE), así que no cambian las marcas de leído ni nada del buzón.
- Lo nuevo se sigue por UID: se guardan `uid_validity` y el último UID procesado. Si cambia `UIDVALIDITY`, se vuelve a leer desde la fecha de la última lectura y el identificador de cada correo evita repetirlos.
- Para el enlace «Ver en Gmail» se busca por el `Message-ID` del correo: `https://mail.google.com/mail/?authuser=<dirección>#search/rfc822msgid%3A<id>`. La cuenta va en `authuser` porque Gmail responde 404 a `/mail/u/<dirección>/` (lo vio José Carlos en la primera prueba). Funciona sin extensiones de Gmail (y por tanto con GreenMail en las pruebas) y abre el correo en la cuenta correcta. Al implementar sustituyó a `X-GM-MSGID`, que necesitaba comandos propios de Gmail.

Si Google rechaza la autenticación (`AuthenticationFailedException`), la conexión pasa a `CAIDA` y la lectura programada se la salta.

### D3. Contraseña cifrada con clave del entorno
La contraseña de aplicación se cifra con AES-GCM usando `Encryptors.delux` de Spring Security Crypto, que ya es dependencia, con una clave de la variable `CORREO_CLAVE_CIFRADO` y una sal por conexión. Nunca sale en una vista, un DTO de respuesta ni un log. El formulario no la vuelve a mostrar, igual que la contraseña del registro.

Sin esa variable o sin la de la IA, la función se desactiva (requisito «Disponible solo con IA configurada»).

### D4. IA por HTTP con salida estructurada, OpenAI o Anthropic
`ClienteIa` es una interfaz con dos clientes, elegidos por `IA_PROVEEDOR` (`openai` por defecto, o `anthropic`). Los dos usan `RestClient` sin SDK y comparten en `PeticionIa` las instrucciones, el texto del correo, el esquema y la lectura de la respuesta:
- `ClienteOpenAi`: API Responses (`/v1/responses`), `text.format` de tipo `json_schema` con `strict`, los PDF como `input_file` y las imágenes como `input_image` en base64, y `store: false` para que OpenAI no guarde la conversación. Solo se usa una respuesta con `status: completed`; un rechazo o una respuesta incompleta cuentan como fallo de la IA.
- `ClienteAnthropic`: API de mensajes, `output_config.format` con el mismo esquema, PDF como bloques de documento e imágenes como bloques de imagen; solo vale `stop_reason: end_turn`.
- El modelo se configura con `IA_MODELO`. Sin él, el del proveedor: `gpt-6.2-astra` o `claude-opus-5-5`, los que mejor leen circulares y PDF. Las opciones baratas son `gpt-6-luna` y `claude-haiku-5-5`.
- El esquema usa solo lo que admiten los dos en modo estricto: todo requerido, `additionalProperties: false` y los nulos con `anyOf`.
- La API key va en `IA_API_KEY`.
- En el mensaje van la fecha y el asunto del correo, el texto en plano (el HTML se convierte a texto), los PDF como bloques de documento, las imágenes como bloques de imagen y los nombres de los hijos.
- Se pide salida estructurada (`output_config.format` con un esquema JSON fijo), en lugar de forzar una herramienta, porque la respuesta es un único objeto:
  - `cosas`: una lista donde cada elemento lleva `clase` (agenda o pendiente), título, tipo, fecha, horas, nombres de los hijos, material e índice de la cosa a la que se liga;
  - `por_revisar`: una lista de motivos;
  - `nada_que_apuntar`: un booleano.
- El prompt fija la fecha del correo y la zona de Madrid para las fechas relativas, y pide no inventar fechas: lo que no se sepa va a `por_revisar`.

Alternativa descartada: el SDK oficial de Java. Añade una dependencia por una sola llamada.

### D4b. Archivos enlazados (Alexia)
Alexia, la plataforma del colegio de José Carlos, manda las circulares como un enlace a `web2.alexiaedu.com/.../Repositorio.aspx?token=…`, no como adjunto. `ImapGmailFuente` recoge del cuerpo los enlaces cuyo servidor es un dominio de `thirdparent.correo.dominios-enlaces` (por defecto `alexiaedu.com`), cinco como mucho, y `ProcesadorCorreo` los descarga con `DescargaEnlaces` antes de llamar a la IA:
- Solo HTTPS y solo esos dominios, también al seguir una redirección (como mucho tres): nada de abrir enlaces arbitrarios de un correo.
- Como mucho el tamaño máximo de un adjunto. El tipo se toma de la cabecera o, si es genérico, de la firma `%PDF`.
- El enlace de Alexia no da el archivo: da una página ASP.NET que, al cargarse, hace `__doPostBack("devolver_fichero")`. Si la página es de ese tipo, se repite ese envío una vez (campos ocultos del formulario y `__EVENTTARGET`), con las cookies de esa misma descarga, y la respuesta trae el PDF. Cada descarga usa su propio cliente HTTP, para que no se mezclen cookies, y todo se lee en memoria.
- Lo que resulta ser una página web se descarta sin avisar. Un archivo (con extensión) que no se puede descargar deja el correo por revisar.
- La dirección lleva un token de acceso: no se guarda ni se registra.

### D5. Crear con las reglas de siempre
Cada elemento de `cosas` se convierte en un `AgendaForm` o un `PendienteForm` y se valida con el mismo validador y las mismas reglas cruzadas que los formularios. Después se crea con `AgendaService` y `PendientesService`:
- Los nombres de los hijos se emparejan sin distinguir mayúsculas ni tildes. Un nombre desconocido se ignora, y sin ningún hijo la cosa es de la familia.
- Un elemento que no pasa la validación no se crea y su motivo se añade a «por revisar».
- Todo lo de un correo se crea en una transacción. El correo queda `CREADO`, `SIN_NADA`, `POR_REVISAR` o `YA_ESTABA`, con lo creado y los motivos.

### D6. Duplicados por tipo, fecha y título parecido
Antes de crear, se buscan cosas de la familia en esa fecha y con ese tipo: en la agenda, por ocurrencia; en los pendientes, solo los que están sin hacer. Hay duplicado si los títulos normalizados (minúsculas, sin tildes ni palabras vacías) coinciden o uno contiene al otro. Es una heurística simple a propósito. Un falso negativo crea una cosa repetida que la familia borra; un falso positivo queda anotado en el historial como «ya estaba».

Alternativa descartada: mandar a la IA las cosas ya apuntadas para que decida. Envía más datos de la familia fuera.

### D7. Modelo de datos (V3)
Tablas nuevas:
- `correo_conexion`: `familia_id` única, `tipo`, `direccion`, `contrasena_cifrada`, `sal`, `etiqueta`, `estado` (activa o caída), `uid_validity`, `ultimo_uid`, `ultima_lectura` y `creado_en`.
- `correo_leido`: `familia_id`, `mensaje_id` (único por familia), `asunto`, `fecha`, `enlace`, `estado`, `motivos` (texto), `intentos` y `procesado_en`.

Columnas nuevas: `agenda.correo_id` y `pendiente.correo_id`, que pueden ser nulas, con `ON DELETE SET NULL`. Al desconectar se borra la conexión, pero se conserva el historial con sus asuntos, para que el origen de lo creado siga visible.

### D8. Lectura programada
Un `@Scheduled` con el intervalo configurado recorre las conexiones activas de una en una. Hay una transacción por correo, para que un fallo no deshaga lo anterior.

El botón «Leer ahora», elegir la etiqueta y «Volver a leer» lanzan la lectura en segundo plano (`applicationTaskExecutor`) y vuelven al momento: una lectura con adjuntos y IA puede tardar más de lo que aguanta una petición web. La página muestra «Leyendo ahora…» mientras dura. Un bloqueo por familia impide que coincidan dos lecturas. Al implementar sustituyó a la lectura síncrona prevista.

La primera lectura (al conectar o cambiar de etiqueta) pide a la fuente los correos desde hace `primera-lectura.dias` y procesa solo los `primera-lectura.maximo` más recientes; los buzones de `CORREO_BUZONES_VIP` usan `dias-vip` y `maximo-vip`. Un VIP es un buzón y no una cuenta porque es lo que la lectura conoce; mientras no haya administración de cuentas, se configura en el entorno.

Solo se crea lo de hoy en adelante: la IA recibe la fecha de hoy y se le pide no apuntar lo pasado, y `ProcesadorCorreo` descarta además lo que tenga fecha anterior (y los pendientes sin fecha propia ligados a algo pasado), anotándolo en el historial sin dejar el correo por revisar.

Un fallo del servicio de IA deja el correo pendiente y suma un intento. Con los intentos configurados agotados, pasa a por revisar.

### D9. Ajustes
Se leen de un `CorreoAjustes` (`@ConfigurationProperties` con prefijo `thirdparent.correo`), con valores por defecto en `application.yml`:
- `intervalo`, por ejemplo 15 minutos;
- `dias-iniciales`, por ejemplo 30;
- `tamano-maximo-adjunto`, por ejemplo 10 MB;
- `intentos-ia`, por ejemplo 3;
- `modelo`.

### D10. Pruebas con dobles
Las pruebas nunca llaman a Gmail ni a la IA:
- `FuenteCorreo` se sustituye por una fuente en memoria.
- El cliente de IA se prueba con respuestas grabadas, usando un `MockRestServiceServer`.
- `ImapGmailFuente` se prueba con GreenMail, un servidor IMAP en memoria. Es una dependencia solo de pruebas y también necesita autorización. Si no se autoriza, se prueba a mano con el buzón de José Carlos.

### D11. Pistas de los hijos y reglas por remitente (V7)
- Las pistas (curso, tutor, actividades, otra) son columnas opcionales de `hijo`. Viajan a la IA junto al nombre, como «Lucía (curso y clase: …)», y las instrucciones explican cómo desempatar cuando una pista es de varios hijos. La IA sigue devolviendo solo nombres.
- Lo sensible, como la religión, no se pide como pista. Se resuelve con una regla por remitente, porque a cada niño le escribe una profesora distinta. El remitente se guarda en `correo_leido.remitente`, se anota también al volver a leer correos antiguos y no se envía a la IA.
- `regla_remitente` (única por familia y remitente, con `para_todos`) y `regla_remitente_hijo`, con `ON DELETE CASCADE` hacia `hijo`. Así la baja de un hijo no necesita que `hijos` dependa de `correo`. Una regla que se queda sin hijos deja de aplicarse y no se lista.
- La regla se aplica después de la IA, sustituyendo los hijos de cada cosa, también de las sugerencias. Es determinista y no gasta tokens. No se aplica hacia atrás.

## Risks / Trade-offs

- [La contraseña de aplicación da acceso a todo el buzón] → Se guarda cifrada, nunca se muestra y se avisa antes de conectar. Es la razón para pasar a OAuth cuando se abra a otras familias.
- [Google puede retirar las contraseñas de aplicación] → La fuente es intercambiable (D1). La conexión pasaría a caída con un aviso, no fallaría en silencio.
- [La IA se equivoca de fecha o de hijo y crea algo mal] → Es lo que José Carlos eligió: corregir a mano. El origen visible y el enlace al correo ayudan a comprobarlo.
- [Datos de menores en un servicio externo] → Solo los correos de la etiqueta y los nombres de los hijos. Hay que revisar las condiciones de uso de datos del proveedor antes de abrirlo a otras familias.
- [Coste de la IA] → Pocos correos por semana con un modelo pequeño. Los adjuntos tienen un tamaño máximo.
- [La heurística de duplicados falla] → Ver D6.

## Paso a OAuth (futuro, fuera de este change)

Para abrirlo a otras familias, `GmailApiFuente` usará el permiso `gmail.readonly`. Según la documentación de Google consultada el 5 de diciembre de 2026:
- Ese permiso es «restringido». No hay ningún permiso limitado a una etiqueta, así que el filtro por etiqueta lo sigue haciendo ThirdParent.
- Mientras la app esté en modo de pruebas, admite hasta 100 usuarios de prueba y su autorización caduca a los 7 días.
- Para producción, Google exige verificar la app: dominio propio, página de privacidad y vídeo del uso. Además exige una evaluación de seguridad anual (CASA) hecha por un laboratorio externo, porque los datos pasan por un servidor.
- Se aplica la política de uso limitado de Google: los datos solo se usan para la función que ve el usuario y nunca para entrenar modelos.

## Migration Plan

- `V3` es aditiva: solo añade tablas y columnas que pueden ser nulas.
- En el servidor se definen `IA_API_KEY` y `CORREO_CLAVE_CIFRADO`. Sin ellas, la función queda oculta.
- Vuelta atrás: quitar las variables desactiva la función, y las columnas nuevas no molestan.

## Open Questions

- Modelo por defecto: se deja `claude-opus-5-5` y se revisará con los correos reales de José Carlos; cambiarlo es solo una variable de entorno.
