## MODIFIED Requirements

### Requirement: Ejemplos de producto
Los ejemplos de producto de la portada MUST ser ilustrativos y no SHALL mostrar datos de ninguna familia real. La portada MUST NOT mostrar cifras, precios ni testimonios que no existan. El ejemplo de la primera pantalla SHALL reproducir el inicio de la familia tal y como es: arriba lo que hay que preparar, con los días que quedan y la cita para la que es, y debajo la agenda de la semana, cada cosa con el color de su hijo. Cuando cambie el inicio, el ejemplo SHALL cambiar con él.

#### Scenario: Agenda de ejemplo
- **WHEN** un visitante abre `/`
- **THEN** junto al titular ve un inicio de ejemplo con «Lo que hay que preparar», cada cosa con los días que quedan y su cita, y la agenda de lunes a domingo debajo

#### Scenario: Ejemplo con lector de pantalla
- **WHEN** un visitante con lector de pantalla llega a la agenda de ejemplo
- **THEN** se le indica que es un ejemplo con datos inventados
