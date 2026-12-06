# pendientes Specification

## Purpose

Fija qué es un pendiente (algo que hay que hacer antes de una fecha límite, como entregar un trabajo, comprar material o un disfraz, o pagar), su lista de material y su relación con la agenda. Cómo se ve en la home pertenece a la spec del panel de la familia.

## Requirements

### Requirement: Datos de un pendiente
Cada pendiente SHALL tener un título de 1 a 100 caracteres, un tipo, una fecha límite, para quién es (uno o varios hijos o toda la familia, igual que en la agenda) y, de forma opcional, notas de hasta 1000 caracteres. Los tipos MUST ser: trabajo para entregar, material que comprar, disfraz, pago, trámite y otro.

#### Scenario: Trabajo con fecha límite
- **WHEN** se apunta «Trabajo de ciencias», tipo trabajo para entregar, con fecha límite el 14 de diciembre, para Mario
- **THEN** queda pendiente con esa fecha límite y el nombre y el color de Mario

### Requirement: Material que comprar
Un pendiente SHALL poder llevar una lista de material, con cada elemento de 1 a 80 caracteres, que se marca como comprado uno a uno. El pendiente SHALL mostrar cuántos elementos se han comprado del total.

#### Scenario: Material del trabajo
- **GIVEN** el «Trabajo de ciencias» con cartulina, pegamento y rotuladores
- **WHEN** se marcan como comprados la cartulina y el pegamento
- **THEN** el pendiente indica «2 de 3 comprados»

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

### Requirement: Hecho y vencido
Un pendiente SHALL poder marcarse como hecho y desmarcarse. Un pendiente sin hacer cuya fecha límite ya ha pasado SHALL seguir a la vista y marcarse como vencido.

#### Scenario: Pendiente vencido
- **GIVEN** un pendiente sin hacer con fecha límite ayer
- **WHEN** la familia ve sus pendientes
- **THEN** sigue en la lista, marcado como vencido

### Requirement: En la agenda
Los pendientes SHALL verse en la agenda del inicio, en el carril de lo que hay que preparar; `/pendientes` SHALL llevar allí, conservando el filtro por hijo. Tras apuntar o cambiar un pendiente, la familia SHALL volver a la agenda en los días donde se ve, como dice «Volver a sus días» en la spec de la agenda. Marcarlo hecho, importante o su material desde la agenda SHALL volver a lo que se estaba viendo.

#### Scenario: En la agenda
- **GIVEN** el pendiente «Inscripción en natación» con fecha límite el 8 de enero y hoy es 14 de diciembre
- **WHEN** la familia lo guarda
- **THEN** vuelve a la agenda desde el 8 de enero; y si abre `/pendientes`, llega a la agenda con solo lo que hay que preparar
