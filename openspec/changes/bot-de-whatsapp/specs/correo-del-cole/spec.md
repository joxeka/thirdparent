## ADDED Requirements

### Requirement: Avisos de WhatsApp en el historial
El historial y la lista de por revisar de `/correo` SHALL incluir también los avisos llegados por WhatsApp, indicando que vienen de WhatsApp y de qué móvil, sin enlace a Gmail. Lo creado desde un aviso de WhatsApp SHALL indicar ese origen y SHALL poder revisarse, reintentarse y darse por revisado como un correo. Las reglas por remitente MUST NOT aplicarse a los avisos de WhatsApp.

#### Scenario: Aviso de WhatsApp por revisar
- **GIVEN** una foto enviada desde el «Móvil de José Carlos» que pide un disfraz sin fecha
- **WHEN** la familia abre `/correo`
- **THEN** ve el aviso por revisar, marcado como WhatsApp del «Móvil de José Carlos», con el motivo de que falta la fecha
