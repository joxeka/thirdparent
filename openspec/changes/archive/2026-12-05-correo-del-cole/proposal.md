# Proposal

## Why

Lo que manda el colegio llega por correo, y hoy hay que pasarlo a mano a la agenda y a los pendientes. Es lo que José Carlos quiere que diferencie a ThirdParent. Lo pidió así:

> yo recibo la información por parte del colegio al correo. Es una cuenta gmail, donde yo etiqueto automáticamente los correos del colegio y los archivo en una etiqueta específica. La idea es que yo pueda conectar mi cuenta, indicando esa etiqueta (para que solo lea esos correos) por SMTP o pop no sé cómo, tú me dices, que lea los adjuntos y cree las cosas automáticamente en la aplicación, usando tokens con un apkey que voy q configurar globalmente en la aplicación.

Sobre la revisión y la conexión decidió después:

> No hay revisión! que cree las cosas automaticamente, si algo no se ha hecho bien, se corrige por parte del usuario, a no ser que haya algo que no sea capaz de hacer bien, entonces si que pide revisión, pero por defecto que actue automaticamente.

> Bueno entonces empezamos con IMAP, pero teniendo en cuenta lo que te he dicho para el futuro. Quiero empezar a usarlo yo cuanto antes asi que lo que sea mas rápido

«Lo que te he dicho para el futuro» se refiere a abrir la web a otras familias con OAuth.

Sobre el servicio de IA, ya implementado el change:

> Vale, en lugar de anthropic, quiero usar openai, que es la que tengo pagada y creada, ya configuraré una de anthropic

Por eso el servicio se elige en la configuración (OpenAI o Anthropic) y OpenAI es el de por defecto. Que se le pida no guardar la conversación es una concreción que la petición no decía.

Tras la primera prueba real, en la que 32 de 42 correos quedaron por revisar porque Alexia manda las circulares como enlace, pidió:

> Habría que limitar la integración a correos recibidos una semana antes, y los que lleguen a partir de ahora...salvo para usuarios vip, como yo, en la primera carga, o poner un límite de mensajes hacia atras, y sólo eventos o cosas a patir del día de hoy

Concreciones que la petición no decía: la primera lectura tiene a la vez límite de días y de correos (7 días y 25 correos; 30 y 200 para VIP), un VIP es un buzón listado en la configuración del servidor (`CORREO_BUZONES_VIP`), y los archivos enlazados de Alexia se descargan.

## What Changes

- **Conexión del buzón:** la familia conecta su cuenta de Gmail con una contraseña de aplicación (IMAP) y elige la etiqueta donde guarda los correos del cole. Puede desconectarla cuando quiera.
- **Lectura:** ThirdParent lee de forma periódica, y también cuando se pide, los correos nuevos de esa etiqueta y nada más, en modo lectura y sin cambiar nada en el buzón.
- **Creación automática con IA:** el texto y los adjuntos (PDF e imágenes) de cada correo se envían al servicio de IA configurado (OpenAI o Anthropic). Este propone cosas de la agenda y pendientes, con su tipo, fecha, hora, material y el hijo al que van, y se crean directamente sin revisión.
- **Por revisar, solo si hace falta:** lo que la IA no puede resolver con seguridad queda en una lista de correos por revisar, con el motivo y el enlace al correo. Por ejemplo, un correo sin fecha deducible, un adjunto que no se puede leer o un fallo repetido del servicio.
- **Origen visible:** lo creado desde un correo indica de qué correo viene, y se edita o se borra como cualquier otra cosa.
- **Avisos en el panel:** el panel avisa si hay correos por revisar o si la conexión ha dejado de funcionar.
- **Acceso:** la conexión y el historial de correos son datos de la familia, como lo demás.

Concreta cosas que la petición no decía (detalle en `design.md`):
- La «apikey configurada globalmente» es una variable de entorno del servidor, como el resto de credenciales del proyecto. Una pantalla de administración para cambiarla queda fuera.
- De cada correo se guarda solo el asunto, la fecha y su identificador, nunca el cuerpo ni los adjuntos.
- Lo que no nombra a ningún hijo se apunta para toda la familia.
- Las fechas relativas («el jueves que viene») se interpretan desde la fecha del correo.
- Si ya hay una cosa igual en la misma fecha, no se crea otra (los recordatorios del cole).
- Al conectar se leen los correos de los últimos días configurados, no todo el histórico.

Fuera de este change:
- La conexión por OAuth con la API de Gmail, para otras familias. El diseño deja la fuente de correo intercambiable.
- Otros proveedores de correo distintos de Gmail.
- Más de un buzón por familia.

## Capabilities

### New Capabilities
- `correo-del-cole`: la conexión del buzón, la lectura de la etiqueta y la creación automática de agenda y pendientes con IA, con su lista de correos por revisar.

### Modified Capabilities
- `acceso`: «Datos de cada familia» incluye la conexión de correo y el historial de correos leídos.
- `panel-familia`: avisos de correos por revisar y de conexión caída.

## Impact

- Dependencia nueva: `spring-boot-starter-mail` (IMAP de Jakarta Mail). La IA se llama por HTTP, sin SDK. Hace falta autorización expresa para añadirla.
- Variables de entorno nuevas: la API key de la IA y la clave de cifrado de las contraseñas de aplicación.
- Migración Flyway `V3`: conexión de correo, correos leídos y el origen en agenda y pendientes.
- Tarea programada en el servidor que lee los buzones.
- Datos de menores enviados a un servicio externo (la IA), solo los de esa etiqueta, como dice la spec.
