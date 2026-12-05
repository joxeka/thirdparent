## REMOVED Requirements

### Requirement: Ejemplos ilustrativos
**Reason**: su escenario hablaba de una semana de ejemplo que ya no existe; lo sustituye «Ejemplos de producto».
**Migration**: ninguna; el ejemplo pasa a ser una agenda.

## ADDED Requirements

### Requirement: Ejemplos de producto
Los ejemplos de producto de la portada MUST ser ilustrativos y no SHALL mostrar datos de ninguna familia real. La portada MUST NOT mostrar cifras, precios ni testimonios que no existan. El ejemplo de la primera pantalla SHALL reproducir la agenda de la familia: días con su comida del cole, lo que pasa como tarjeta con su hora y lo que hay que preparar como nota punteada, cada cosa con el nombre y el color de su hijo.

#### Scenario: Agenda de ejemplo
- **WHEN** un visitante abre `/`
- **THEN** junto al titular ve una agenda de ejemplo con los carriles «Lo que pasa» y «Lo que hay que preparar»

#### Scenario: Ejemplo con lector de pantalla
- **WHEN** un visitante con lector de pantalla llega a la agenda de ejemplo
- **THEN** se le indica que es un ejemplo con datos inventados
