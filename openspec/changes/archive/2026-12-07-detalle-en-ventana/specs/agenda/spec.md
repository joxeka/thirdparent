## ADDED Requirements

### Requirement: Detalle en una ventana
En el inicio, pulsar una cita o una cosa que preparar SHALL abrir una ventana con su detalle sin salir de la página, y MUST NOT llevar al editor hasta que la familia pulse «Editar» en ella. La ventana SHALL tener «Cancelar», que la cierra y deja el inicio como estaba. Una familia MUST NOT poder ver el detalle de lo que no es suyo.

#### Scenario: Editar y cancelar
- **GIVEN** la ventana de la «Función de Navidad» abierta en la semana del 14 de diciembre
- **WHEN** la familia pulsa «Editar», cambia la hora y guarda
- **THEN** vuelve al inicio en la semana del 14 de diciembre con la hora nueva
- **AND** si en vez de «Editar» pulsa «Cancelar», la ventana se cierra y sigue en el inicio sin cambios

#### Scenario: Lo de otra familia
- **GIVEN** una cita de otra familia
- **WHEN** la familia pide su detalle
- **THEN** no lo ve y recibe «no encontrado»

### Requirement: Lo ligado, al lado
La ventana de una cita con cosas que preparar SHALL enseñar el detalle de la cita a la izquierda y lo que hay que preparar para ella a la derecha. La de una cosa que preparar ligada SHALL enseñar su detalle a la izquierda y su cita a la derecha. Lo que no tiene nada ligado SHALL enseñar solo su detalle. En el móvil las dos partes SHALL ir una debajo de otra.

#### Scenario: Cita con cosas que preparar
- **GIVEN** la «Función de Navidad» del viernes 18 con «Disfraz de pastor» y «Merienda para compartir» ligados
- **WHEN** la familia pulsa la función en el inicio
- **THEN** se abre una ventana con la fecha, la hora y las notas de la función a la izquierda y las dos cosas que preparar a la derecha, sin salir del inicio

#### Scenario: Cosa que preparar ligada
- **GIVEN** el «Disfraz de pastor» ligado a la «Función de Navidad»
- **WHEN** la familia lo pulsa en lo que hay que preparar
- **THEN** la ventana enseña el disfraz con su plazo y su material a la izquierda y la función a la derecha

#### Scenario: Sin nada ligado
- **GIVEN** la natación de Mario, que se repite cada martes y jueves
- **WHEN** la familia la pulsa en el calendario
- **THEN** la ventana enseña solo el detalle de la natación
