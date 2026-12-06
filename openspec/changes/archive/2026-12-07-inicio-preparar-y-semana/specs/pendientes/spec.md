## MODIFIED Requirements

### Requirement: En la agenda
Los pendientes SHALL verse arriba del inicio, en lo que hay que preparar; `/pendientes` SHALL llevar allí, conservando el filtro por hijo. Tras apuntar o cambiar un pendiente, la familia SHALL volver al inicio, como dice «Volver a sus días» en la spec de la agenda. Marcarlo hecho o su material desde el inicio SHALL volver a lo que se estaba viendo.

#### Scenario: En la agenda
- **GIVEN** el pendiente «Inscripción en natación» con fecha límite el 8 de enero y hoy es 14 de diciembre
- **WHEN** la familia lo guarda
- **THEN** vuelve al inicio, donde sale en lo que hay que preparar; y si abre `/pendientes`, llega a lo que hay que preparar del inicio
