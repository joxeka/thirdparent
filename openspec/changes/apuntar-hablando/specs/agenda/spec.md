## MODIFIED Requirements

### Requirement: Volver a sus días
Tras apuntar o cambiar algo, la familia SHALL volver a la agenda del inicio en los días donde se ve: desde hoy si cae en los próximos diez días (o es un pendiente vencido) y, si no, desde su fecha. Al volver SHALL ver un aviso con lo apuntado o guardado y su fecha. Tras apuntar una cosa de la agenda que no se repite, el aviso SHALL ofrecer añadir lo que hay que preparar para ella, con el formulario ya ligado a esa cosa.

#### Scenario: Apuntar más allá
- **GIVEN** hoy es 14 de diciembre
- **WHEN** la familia apunta la revisión del dentista para el 20 de enero
- **THEN** vuelve a la agenda desde el 20 de enero

#### Scenario: Preparar algo tras apuntar
- **WHEN** la familia apunta a mano la «Actuación de Navidad» del 18 de diciembre
- **THEN** ve «Apuntado en la agenda: Actuación de Navidad (18 de diciembre)» con un enlace para añadir lo que hay que preparar ligado a la actuación

#### Scenario: Aviso al apuntar algo que preparar
- **WHEN** la familia apunta a mano «Comprar disfraz de pastor» antes del 17 de diciembre
- **THEN** ve «Apuntado en lo que hay que preparar: Comprar disfraz de pastor (antes del 17 de diciembre)»
