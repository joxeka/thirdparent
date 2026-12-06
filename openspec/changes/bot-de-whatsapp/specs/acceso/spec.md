## ADDED Requirements

### Requirement: Webhook de WhatsApp
La ruta `/webhook/whatsapp` SHALL ser pública y sin token CSRF, y MUST aceptar solo peticiones firmadas con el secreto de la app de Meta configurado; sin firma válida SHALL rechazarse sin guardar nada. Su verificación inicial SHALL responder solo al token de verificación configurado.

#### Scenario: Firma falsa
- **WHEN** llega a `/webhook/whatsapp` un POST con una firma que no corresponde al cuerpo
- **THEN** se rechaza y no se guarda ni se procesa nada

### Requirement: Móviles de cada familia
Los móviles vinculados de una familia MUST verse, renombrarse y desvincularse solo por las personas de esa familia. Pedirlo sobre un móvil de otra familia SHALL responder como si no existiera.

#### Scenario: Móvil de otra familia
- **GIVEN** dos familias con un móvil vinculado cada una
- **WHEN** una pide desvincular el móvil de la otra
- **THEN** recibe «no encontrado» y el móvil sigue vinculado
