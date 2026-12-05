# Spec Delta

## ADDED Requirements

### Requirement: En la agenda
Los pendientes SHALL verse en la agenda del inicio, en el carril de lo que hay que preparar; `/pendientes` SHALL llevar allí, conservando el filtro por hijo. Tras apuntar o cambiar un pendiente, la familia SHALL volver a la agenda en los días donde se ve, como dice «Volver a sus días» en la spec de la agenda. Marcarlo hecho, importante o su material desde la agenda SHALL volver a lo que se estaba viendo.

#### Scenario: En la agenda
- **GIVEN** el pendiente «Inscripción en natación» con fecha límite el 8 de enero y hoy es 14 de diciembre
- **WHEN** la familia lo guarda
- **THEN** vuelve a la agenda desde el 8 de enero; y si abre `/pendientes`, llega a la agenda con solo lo que hay que preparar
