## MODIFIED Requirements

### Requirement: Volver a sus días
Tras apuntar o cambiar una cosa de la agenda, la familia SHALL volver al inicio en la semana donde cae. Tras apuntar o cambiar algo que preparar fuera de una cita, SHALL volver al inicio, donde sale arriba. Al volver SHALL ver un aviso con lo apuntado o guardado y su fecha. Tras apuntar una cosa de la agenda que no se repite, el aviso SHALL ofrecer añadir lo que hay que preparar para ella, con el formulario ya ligado a esa cosa.

#### Scenario: Apuntar más allá
- **GIVEN** hoy es 14 de diciembre
- **WHEN** la familia apunta la revisión del dentista para el 20 de enero
- **THEN** vuelve al inicio en la semana del 18 al 24 de enero

#### Scenario: Preparar algo tras apuntar
- **WHEN** la familia apunta a mano la «Actuación de Navidad» del 18 de diciembre
- **THEN** ve «Apuntado en la agenda: Actuación de Navidad (18 de diciembre)» con un enlace para añadir lo que hay que preparar ligado a la actuación

#### Scenario: Aviso al apuntar algo que preparar
- **WHEN** la familia apunta a mano «Comprar disfraz de pastor» antes del 17 de diciembre
- **THEN** ve «Apuntado en lo que hay que preparar: Comprar disfraz de pastor (antes del 17 de diciembre)»
