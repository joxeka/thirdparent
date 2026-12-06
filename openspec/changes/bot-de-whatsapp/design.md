# Design

## Contexto

La lectura de correos ya convierte un aviso en cosas de la agenda y pendientes: `ProcesadorCorreo` recibe un `CorreoEntrante` (fecha, asunto, texto, adjuntos, remitente), llama a la IA y aplica las reglas de creación, duplicados y revisión, y no sabe de dónde viene el aviso. El historial vive en `correo_leido`, con unicidad por familia e identificador de mensaje.

WhatsApp Cloud API, según la documentación oficial de Meta a diciembre de 2026:

- Los mensajes llegan por un webhook HTTPS con certificado válido. Meta lo verifica con un GET (`hub.mode`, `hub.verify_token`, `hub.challenge`) y firma cada POST con `X-Hub-Signature-256` (HMAC-SHA256 del cuerpo con el secreto de la app). Si no se responde 200, Meta reintenta durante 7 días, así que hay que deduplicar; un POST puede traer varios mensajes.
- Cada mensaje trae el móvil del remitente (`from`), su nombre de perfil, un identificador único (`wamid`) y el tipo. Las fotos y documentos traen un identificador de medio que se descarga con el token de la API.
- El texto libre solo se puede enviar dentro de la ventana de 24 horas desde el último mensaje del usuario. Fuera, solo plantillas aprobadas.
- Precio por mensaje entregado. Desde el 1 de octubre de 2026 los mensajes de servicio (respuestas dentro de la ventana) se cobran al precio de utilidad, con 1.000 gratis al mes por número; las plantillas de utilidad se cobran siempre. Recibir es gratis.
- Una cartera nueva puede iniciar conversación con 250 usuarios distintos al día; verificar el negocio sube el límite.
- Desde el 15 de enero de 2026, los términos limitan los asistentes de IA de propósito general. Un bot que usa la IA para una tarea concreta del servicio no es un «proveedor de IA» en el sentido de esa política, pero no debe contestar preguntas libres.

## Decisiones

### D1. Cloud API directa, un número de ThirdParent
Un solo número para todas las familias, dado de alta en una app de Meta del propietario. Se configura con `WHATSAPP_TOKEN` (token permanente de un usuario del sistema), `WHATSAPP_APP_SECRET`, `WHATSAPP_VERIFY_TOKEN` y `WHATSAPP_NUMERO_ID`, más el número visible para los enlaces. Sin ellos o sin la IA configurada, la función no se ofrece. Llamadas a la Graph API con `RestClient`, sin SDK, con la versión de la API como ajuste.

Descartados: un proveedor intermedio (Twilio, 360dialog), que cobra encima de Meta sin aportar nada aquí, y librerías no oficiales que automatizan una cuenta normal, que violan los términos y arriesgan el bloqueo del número.

### D2. Vinculación por código enviado desde el móvil
En `/familia/ajustes` la familia pulsa «Vincular un móvil». ThirdParent genera un código de un solo uso de 6 cifras, caduca en el tiempo configurado, y muestra un enlace `https://wa.me/<número>?text=VINCULAR%20123456` (y un QR para abrirlo desde el ordenador). Cuando llega ese texto desde un móvil, ese móvil queda vinculado a la familia y se le contesta confirmándolo.

- El móvil lo pone WhatsApp, no la familia: no hay que validar números ni enviar nada de pago, y el primer mensaje abre la ventana de 24 horas.
- Un móvil solo puede ser de una familia; vincularlo a otra lo desvincula de la anterior, avisando en la respuesta.
- Varios móviles por familia, cada uno con un nombre para reconocerlo («Móvil de José Carlos»).
- Se guarda el `wa_id` en formato E.164, nunca en logs.

Alternativa descartada: que la familia escriba su número y ThirdParent le mande un código por plantilla de autenticación. Cuesta dinero y obliga a otra plantilla.

### D3. Webhook rápido y procesado aparte
`POST /webhook/whatsapp` comprueba la firma en tiempo constante, guarda cada mensaje en `whatsapp_entrante` (familia, móvil, `wamid` único, tipo, texto y identificador del medio) y responde 200 enseguida. Mensajes repetidos por reintentos de Meta se descartan por el `wamid`. Sin firma válida, 401 y no se guarda nada. La ruta es pública y sin CSRF, la excepción que ya permite `acceso`.

Los estados de entrega (`statuses`) se ignoran salvo para registrar fallos de recordatorios.

### D4. Juntar los mensajes seguidos de un mismo móvil
Un padre suele reenviar un texto y luego dos fotos. Una tarea programada procesa los mensajes de un móvil cuando el último tiene más antigüedad que la espera configurada (por defecto 30 segundos) y los junta en un solo aviso. El texto guardado se borra en cuanto el aviso se procesa: igual que con los correos, no se guarda el contenido.

### D5. Reutilizar el procesador de correos
El aviso se convierte en un `CorreoEntrante`:
- fecha: la del primer mensaje; asunto: «WhatsApp de <nombre del móvil>» seguido de las primeras palabras del texto; texto: los textos y pies de foto, en orden;
- adjuntos: las fotos (JPEG, PNG, WebP) y los PDF, descargados con el token y con el mismo tamaño máximo que los adjuntos de correo; audio, vídeo y otros documentos no se envían y se indica en el historial;
- remitente: `null`, para que no apliquen las reglas por remitente de correo;
- identificador: `wa:<wamid del primer mensaje>`; enlace: ninguno.

Se registra en `correo_leido` con una columna nueva `origen` (`CORREO` o `WHATSAPP`) y se procesa con `ProcesadorCorreo` sin tocar su lógica. Así se heredan las reglas de creación, hijos, fechas, duplicados, revisión y el historial de `/correo`.

Alternativa descartada: un historial aparte para WhatsApp. Duplica la revisión y la familia tendría que mirar dos sitios.

### D6. Una sola respuesta por aviso
Al terminar, ThirdParent contesta con texto libre dentro de la ventana: lo creado («Apuntado: Excursión de Lucía, jueves 16; Firmar la autorización, antes del 12»), lo que ya estaba, lo pasado y, si queda algo por revisar, el motivo y el enlace a `/correo`. Si la IA falla tras los reintentos, contesta que se ha quedado por revisar. Si la ventana ya se cerró (procesado muy tardío), no se contesta.

A mensajes de móviles no vinculados se contesta una vez al día con un texto fijo que explica cómo vincularlo, sin procesar nada ni enviarlo a la IA. A mensajes de un móvil vinculado que no traen nada que apuntar se responde «no he encontrado nada que apuntar»; el bot no conversa.

### D7. Límite de avisos
Un máximo configurado de avisos por familia y día protege el gasto en IA y en mensajes. Superado, se contesta que se ha llegado al límite y no se procesa.

### D8. Recordatorios (fase 2)
Cada móvil vinculado puede activar los recordatorios y elegir la hora. A esa hora, si hay pendientes sin hacer para el día siguiente o cosas de la agenda con material que preparar, ThirdParent envía la plantilla de utilidad `recordatorio_preparar` (idioma `es`) con el día y la lista resumida. Sin nada que preparar, no se envía nada. La plantilla se crea y aprueba en Meta antes de activar la fase; su nombre es un ajuste.

Se desactivan si Meta devuelve que el usuario ha bloqueado al número o no acepta mensajes, y la familia lo ve en sus ajustes.

### D9. Privacidad
- Antes de vincular, la web explica que los mensajes pasan por los servidores de Meta, que su contenido se envía al servicio de IA como los correos, y que no se guarda el texto ni las fotos.
- No se registran en logs ni el móvil, ni el texto, ni el nombre de perfil.
- Desvincular un móvil borra su `wa_id` y sus mensajes pendientes; lo ya creado se queda.
- Al dar de baja la familia, se borran sus móviles.

### D10. Desarrollo y alta en Meta
En desarrollo, un túnel HTTPS (por ejemplo `cloudflared tunnel --url http://localhost:8080`) expone el webhook, y se usa el número de prueba que da Meta, que puede escribir hasta a 5 números verificados sin método de pago. Las pruebas automáticas usan un doble de la Graph API y cuerpos de webhook grabados, nunca llamadas reales.

Pasos de alta para el uso real, que hace el propietario:
1. Crear una cartera en Meta Business Suite (business.facebook.com) si no la tiene.
2. En developers.facebook.com, crear una app de tipo «Empresa» y añadirle el producto WhatsApp. Meta crea una cuenta de WhatsApp Business y un número de prueba.
3. Añadir un número propio: uno que no esté en ninguna cuenta de WhatsApp (un prepago o un número virtual que reciba SMS o llamada). Nombre visible: «ThirdParent».
4. Añadir un método de pago a la cuenta de WhatsApp Business (sin él, desde octubre de 2026 no se envían mensajes de servicio).
5. Crear un usuario del sistema con permisos `whatsapp_business_messaging` y `whatsapp_business_management` y generar su token permanente.
6. Configurar el webhook con la URL pública y el token de verificación, y suscribir el campo `messages`.
7. Fase 2: crear la plantilla `recordatorio_preparar` en categoría «Utilidad» y esperar su aprobación.
8. Opcional: verificar el negocio, solo si se superan los 250 usuarios al día.

## Riesgos y preguntas abiertas

- Necesita estar desplegada con URL pública; hoy la app corre en local.
- Coste: unos 0,50 € al mes por familia con un recordatorio diario; las respuestas caben en los 1.000 gratis al mes durante mucho tiempo. Confirmar el precio de España en la tabla oficial al dar de alta.
- Meta puede bajar la calidad del número si muchos usuarios lo bloquean o lo denuncian; los recordatorios deben ser útiles y opcionales.
- Pregunta abierta: ¿qué número usar? Recomendado un número dedicado (prepago) en lugar del personal.
- Pregunta abierta: ¿se quiere un mensaje de «recibido» inmediato además del resumen? Cuesta un mensaje más por aviso; propuesto que no.
