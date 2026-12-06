## ADDED Requirements

### Requirement: Disponible solo configurado
La vinculación de móviles SHALL ofrecerse en `/familia/ajustes` solo si el servidor tiene configurados WhatsApp y el servicio de IA. Sin alguno de los dos, MUST NOT ofrecerse ni pedir ningún dato.

#### Scenario: Sin WhatsApp configurado
- **GIVEN** un servidor con IA y sin WhatsApp configurado
- **WHEN** una familia abre `/familia/ajustes`
- **THEN** no ve la opción de vincular un móvil

### Requirement: Aviso antes de vincular
Antes de vincular un móvil, la web MUST explicar que los mensajes enviados al número de ThirdParent pasan por Meta, que su contenido se envía al servicio de IA y que no se guardan ni el texto ni las fotos.

#### Scenario: Qué pasa con los mensajes
- **WHEN** una familia va a vincular un móvil
- **THEN** ve, antes del código, por dónde pasan los mensajes, qué se envía al servicio de IA y qué no se guarda

### Requirement: Vinculación por código
La familia SHALL vincular un móvil enviando desde él al número de ThirdParent un código de un solo uso que le muestra la web, con un enlace que abre WhatsApp con el mensaje escrito. El código MUST caducar pasado el tiempo configurado. Al recibir un código válido, el móvil que lo envía SHALL quedar vinculado a la familia y recibir una confirmación.

#### Scenario: Vincular el móvil
- **GIVEN** una familia a la que la web muestra el código 123456
- **WHEN** desde un móvil se envía «VINCULAR 123456» al número de ThirdParent
- **THEN** ese móvil queda vinculado a la familia y recibe un mensaje que lo confirma

#### Scenario: Código caducado
- **GIVEN** un código cuyo tiempo ha pasado
- **WHEN** se envía desde un móvil
- **THEN** el móvil no se vincula y la respuesta explica que pida otro código en la web

### Requirement: Móviles de la familia
Una familia SHALL poder vincular varios móviles, ponerle un nombre a cada uno y desvincularlos en `/familia/ajustes`. Un móvil MUST pertenecer como mucho a una familia: vincularlo a otra lo desvincula de la anterior. Desvincular un móvil SHALL dejar lo ya creado desde él.

#### Scenario: Dos padres
- **GIVEN** una familia con el móvil de un padre vinculado
- **WHEN** vincula también el de la madre
- **THEN** los dos aparecen en sus ajustes y lo que envíe cualquiera se apunta en esa familia

#### Scenario: Desvincular
- **GIVEN** un móvil vinculado desde el que se crearon dos cosas
- **WHEN** la familia lo desvincula
- **THEN** lo que envíe después no se apunta y las dos cosas siguen en su agenda

### Requirement: Avisos por WhatsApp
Lo que un móvil vinculado envía al número de ThirdParent (texto, fotos y PDF, también reenviados) SHALL tratarse como un aviso de su familia, con las mismas reglas de creación, hijos, fechas, duplicados y revisión que un correo del cole. Los mensajes seguidos de un mismo móvil, separados por menos de la espera configurada, SHALL juntarse en un solo aviso. Cada mensaje MUST procesarse una sola vez aunque WhatsApp lo entregue de nuevo.

#### Scenario: Foto de una circular en papel
- **GIVEN** un móvil vinculado de la familia de Lucía, hoy 3 de diciembre
- **WHEN** envía la foto de una circular que anuncia la excursión de Lucía el 16 de diciembre y pide la autorización firmada antes del 12
- **THEN** se crean la excursión y el pendiente «Firmar la autorización» para Lucía, como si hubiera llegado por correo

#### Scenario: Texto y fotos seguidos
- **GIVEN** un móvil vinculado
- **WHEN** reenvía un mensaje del grupo de clase y, diez segundos después, dos fotos
- **THEN** se procesan juntos como un solo aviso

#### Scenario: Mensaje repetido
- **GIVEN** un mensaje ya procesado
- **WHEN** WhatsApp lo vuelve a entregar
- **THEN** no se procesa otra vez ni se crea nada nuevo

### Requirement: Qué se envía y qué se guarda de WhatsApp
De cada aviso SHALL enviarse al servicio de IA solo su fecha, su texto, sus fotos y PDF de hasta el tamaño configurado, junto con la fecha de hoy y los hijos de la familia con sus pistas. MUST NOT enviarse el móvil ni el nombre de perfil. El texto, las fotos y los PDF MUST borrarse en cuanto el aviso se procesa y MUST NOT registrarse en los logs, igual que el móvil.

#### Scenario: Nota de voz
- **GIVEN** un móvil vinculado
- **WHEN** envía una nota de voz
- **THEN** no se envía al servicio de IA y la respuesta indica que solo se leen textos, fotos y PDF

### Requirement: Respuesta por WhatsApp
Al procesar un aviso, ThirdParent SHALL contestar al móvil con un resumen de lo creado, lo que ya estaba apuntado, lo que ya había pasado y, si algo queda por revisar, el motivo y el enlace a `/correo`. Si la ventana para contestar de WhatsApp ya se ha cerrado, MUST NOT contestar. El bot MUST NOT contestar preguntas ni conversar: a lo que no tiene nada que apuntar responde solo que no ha encontrado nada.

#### Scenario: Resumen
- **WHEN** se procesa un aviso del que se crea la excursión del 16 de diciembre
- **THEN** el móvil recibe «Apuntado: Excursión (16 de diciembre)»

#### Scenario: Pregunta al bot
- **WHEN** un móvil vinculado pregunta «¿qué tiempo hará mañana?»
- **THEN** recibe que no se ha encontrado nada que apuntar, sin respuesta a la pregunta

### Requirement: Móvil no vinculado
Lo que envíe un móvil no vinculado MUST NOT procesarse ni enviarse al servicio de IA. SHALL contestarse como mucho una vez al día con cómo vincularlo desde la web.

#### Scenario: Desconocido
- **WHEN** un móvil no vinculado envía una foto
- **THEN** no se procesa y recibe cómo vincular su móvil

### Requirement: Límite diario
Una familia SHALL poder enviar como mucho el número de avisos al día configurado. Superado el límite, los siguientes MUST NOT procesarse y la respuesta SHALL indicarlo.

#### Scenario: Límite superado
- **GIVEN** un límite configurado de 20 avisos al día y una familia que ya ha enviado 20 hoy
- **WHEN** envía otro
- **THEN** no se procesa y recibe que ha llegado al límite de hoy

### Requirement: Recordatorios
Cada móvil vinculado SHALL poder activar los recordatorios y elegir su hora. A esa hora, si la familia tiene pendientes sin hacer con fecha límite al día siguiente o cosas de la agenda de ese día con material que preparar, ThirdParent SHALL enviarle un recordatorio con la plantilla configurada; si no hay nada, MUST NOT enviar nada. Si WhatsApp rechaza el envío porque el móvil no acepta mensajes, los recordatorios de ese móvil SHALL desactivarse y la familia SHALL verlo en sus ajustes.

#### Scenario: Algo que preparar
- **GIVEN** un móvil con recordatorios a las 20:00 y la excursión de mañana con «almuerzo y 5 €» como material
- **WHEN** llegan las 20:00
- **THEN** recibe un recordatorio con la excursión y el material

#### Scenario: Nada que preparar
- **GIVEN** un móvil con recordatorios y nada para mañana
- **WHEN** llega su hora
- **THEN** no recibe ningún mensaje
