## MODIFIED Requirements

### Requirement: Detalle en una ventana
En el inicio, pulsar una cita o una cosa que preparar SHALL abrir una ventana con su detalle sin salir de la página, y MUST NOT llevar al editor hasta que la familia pulse «Editar» en ella. La ventana SHALL tener «Cancelar», que la cierra y deja el inicio como estaba. Una familia MUST NOT poder ver el detalle de lo que no es suyo.

#### Scenario: Editar y cancelar
- **GIVEN** la ventana de la «Función de Navidad» abierta en la semana del 14 de diciembre
- **WHEN** la familia pulsa «Editar», cambia la hora y guarda
- **THEN** la misma ventana enseña el detalle de la función con la hora nueva, y al cerrarla el inicio la enseña también
- **AND** si en vez de «Editar» pulsa «Cancelar», la ventana se cierra y sigue en el inicio sin cambios

#### Scenario: Lo de otra familia
- **GIVEN** una cita de otra familia
- **WHEN** la familia pide su detalle
- **THEN** no lo ve y recibe «no encontrado»

## ADDED Requirements

### Requirement: Apuntar y editar en la ventana
En el inicio, «Editar», «Apuntar una cita» y «Apuntar algo que preparar» SHALL abrir el formulario en la ventana, sin salir de la página. Al guardar, la ventana SHALL enseñar el detalle de lo guardado, y los errores SHALL verse en el mismo formulario. «Cancelar» SHALL volver al detalle sin guardar, o cerrar la ventana si se estaba apuntando. «Borrar» MUST pedir confirmación en la ventana antes de borrar. Lo que se apunta desde el correo o hablando SHALL seguir yendo por su página.

#### Scenario: Apuntar desde el inicio
- **GIVEN** el inicio abierto
- **WHEN** la familia pulsa «Apuntar una cita» y apunta el «Cumpleaños de Hugo» del sábado 19
- **THEN** la ventana enseña el detalle del cumpleaños, con la opción de añadir algo que preparar

#### Scenario: Algo mal escrito
- **GIVEN** la ventana con el formulario de la «Función de Navidad»
- **WHEN** la familia borra la fecha y pulsa «Guardar»
- **THEN** la ventana sigue con el formulario, marca la fecha como error y no guarda nada

#### Scenario: Borrar con confirmación
- **GIVEN** la ventana con el formulario de la «Función de Navidad»
- **WHEN** la familia pulsa «Borrar»
- **THEN** la ventana pregunta si la borra, avisando de que sus cosas que preparar se quedan sin ligar
- **AND** solo al confirmar se borra y la ventana se cierra
