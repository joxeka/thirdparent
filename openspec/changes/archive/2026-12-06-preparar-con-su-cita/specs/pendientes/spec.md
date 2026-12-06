## MODIFIED Requirements

### Requirement: Pendiente de una cosa de la agenda
Un pendiente SHALL poder ligarse a una cosa de la agenda de la misma familia que no se repita, como el disfraz de una actuación. Al ligarlo, su fecha límite SHALL proponerse igual a la fecha de esa cosa y MUST NOT ser posterior a ella. Borrar la cosa de la agenda MUST NOT borrar sus pendientes, que se quedan sin ligar. Un pendiente ligado SHALL mostrar el título y la fecha de la cosa a la que pertenece.

#### Scenario: Disfraz para la actuación
- **GIVEN** la «Actuación de Navidad» de Lucía el 18 de diciembre
- **WHEN** se apunta el pendiente «Comprar disfraz de pastor» ligado a la actuación
- **THEN** su fecha límite propuesta es el 18 de diciembre y el pendiente muestra que es para la «Actuación de Navidad» del 18 de diciembre

#### Scenario: Fecha límite posterior
- **GIVEN** un pendiente ligado a una cosa de la agenda del 18 de diciembre
- **WHEN** se le pone fecha límite el 19 de diciembre
- **THEN** no se guarda y vuelve al formulario con el aviso de la fecha límite
