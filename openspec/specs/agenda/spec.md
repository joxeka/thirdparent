# agenda Specification

## Purpose

Fija qué es una cosa de la agenda de la familia (una cita, algo del cole, una actividad, un cumpleaños, un trámite), para quién es y cómo se repiten las actividades semanales. Cómo se ve en la home pertenece a la spec del panel de la familia.

## Requirements

### Requirement: Datos de una cosa de la agenda
Cada cosa de la agenda SHALL tener un título de 1 a 100 caracteres, un tipo, una fecha, para quién es y, de forma opcional, hora de inicio, hora de fin y notas de hasta 1000 caracteres. Los tipos MUST ser: médico, cole, extraescolar, cumpleaños, trámite o pago, y otro. Sin hora de inicio SHALL considerarse de todo el día, y la hora de fin, si se da, MUST ser posterior a la de inicio.

#### Scenario: Cita con hora
- **WHEN** se apunta «Pediatra: revisión de los 6 años», tipo médico, el 14 de diciembre a las 17:00, para Lucía
- **THEN** aparece ese día a las 17:00 con el nombre y el color de Lucía

#### Scenario: Hora de fin anterior
- **WHEN** se apunta algo de 18:00 a 17:00
- **THEN** no se guarda y vuelve al formulario con el aviso de la hora de fin

### Requirement: Para quién es
Una cosa de la agenda SHALL ser de uno o varios hijos de la familia o de toda la familia. Si no se elige ningún hijo, SHALL ser de toda la familia.

#### Scenario: Cosa de la familia
- **WHEN** se apunta «Último día de cole» sin elegir ningún hijo
- **THEN** aparece como «Familia»

### Requirement: Actividades semanales
Una cosa de la agenda SHALL poder repetirse cada semana en los días elegidos, desde su fecha y, si se indica, hasta una fecha de fin. SHALL aparecer en cada día elegido de ese periodo con los mismos datos, y editarla o borrarla SHALL afectar a toda la serie.

#### Scenario: Natación dos días
- **GIVEN** «Natación», martes y jueves a las 17:30, para Mario, desde el 1 de diciembre y hasta el 18 de diciembre
- **WHEN** la familia mira la agenda desde el lunes 14 de diciembre
- **THEN** natación aparece el martes 15 y el jueves 17, y no aparece el martes 22

### Requirement: La agenda es el inicio
La agenda SHALL vivir en el inicio, `/familia`, y el menú MUST NOT tener una entrada aparte para ella. `/agenda` SHALL llevar al inicio conservando la semana y el hijo que pedía.

#### Scenario: Direcciones de antes
- **GIVEN** un enlace guardado a `/agenda?desde=2027-01-08&hijo=6`
- **WHEN** la familia lo abre
- **THEN** llega a `/familia?desde=2027-01-08&hijo=6`, en la semana del 4 al 10 de enero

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

### Requirement: Lo que hay que preparar, en la cita
El detalle de una cosa de la agenda que no se repite SHALL enseñar sus pendientes ligados (primero los sin hacer, por fecha límite, y después los hechos), cada uno con su aviso de plazo, de quién es y su casilla de hecho, y SHALL ofrecer añadir algo que preparar para ella. Marcar hecho, añadir o cambiar algo que preparar desde ahí SHALL volver al detalle de la cita. En una cosa que se repite SHALL explicar que no puede tener cosas que preparar ligadas.

#### Scenario: Autorización de la excursión
- **GIVEN** la «Excursión al Museo de Ciencias» con «Firmar la autorización» y «Pagar la excursión» ligados
- **WHEN** la familia abre el detalle de la excursión
- **THEN** ve los dos pendientes y un enlace para añadir algo que preparar ligado a la excursión

#### Scenario: Cita sin nada que preparar
- **GIVEN** una cita sin pendientes ligados
- **WHEN** la familia abre su detalle
- **THEN** ve que todavía no hay nada que preparar y el enlace para añadirlo

#### Scenario: Añadir desde la cita
- **GIVEN** la familia está en el detalle de la «Excursión al Museo de Ciencias»
- **WHEN** añade «Llevar almuerzo» desde ahí y lo guarda
- **THEN** vuelve al detalle de la excursión, donde ya sale «Llevar almuerzo»

### Requirement: Lo que hay que preparar, arriba
El inicio en `/familia` SHALL empezar, encima de la agenda, por todos los pendientes sin hacer, sin límite de días, primero lo que vence antes y, el mismo día, lo importante. Cada uno SHALL decir con texto los días que quedan hasta su fecha límite (o de retraso), qué es, de quién, su fecha límite y, si está ligado, el título y la fecha de su cita con un enlace a ella, y SHALL poder marcarse hecho desde ahí. Lo hecho hace poco SHALL ir debajo, plegado.

#### Scenario: Lo que vence antes, primero
- **GIVEN** hoy es lunes 14 de diciembre; el libro de la biblioteca venció el 12; pagar la excursión, ligado a la «Excursión al Museo de Ciencias» del viernes 18, vence hoy; y la inscripción en natación vence el 8 de enero
- **WHEN** la familia abre el inicio
- **THEN** ve arriba, en este orden, el libro con «2 días tarde», el pago con «Hoy» y «Para Excursión al Museo de Ciencias», «viernes 18 de diciembre», con enlace a la excursión, y la inscripción con «25 días»

#### Scenario: Nada que preparar
- **GIVEN** una familia sin pendientes sin hacer
- **WHEN** abre el inicio
- **THEN** ve que no hay nada que preparar

### Requirement: Agenda de la semana
Debajo de lo que hay que preparar, el inicio SHALL enseñar la agenda como un calendario de lunes a domingo con la semana de hoy, el día de hoy marcado. Cada día SHALL tener sus cosas (primero lo de todo el día y después por hora, incluidas las repetidas), cada una con su hora, su título con enlace, de quién es y sus pendientes sin hacer. La familia SHALL poder pasar a la semana anterior, a la siguiente y a la de hoy sin que la página vuelva al principio.

#### Scenario: Calendario de la semana
- **GIVEN** hoy es lunes 14 de diciembre, Lucía tiene pediatra hoy a las 17:00 y la actuación de Navidad el viernes 18, con el disfraz de pastor ligado
- **WHEN** la familia abre el inicio
- **THEN** ve el calendario del 14 al 20 de diciembre, con el pediatra el lunes a las 17:00 y la actuación el viernes con «1 cosa que preparar» y el disfraz

#### Scenario: Otra semana
- **GIVEN** hoy es lunes 14 de diciembre
- **WHEN** la familia pasa a la semana siguiente
- **THEN** ve el calendario del 21 al 27 de diciembre, con un enlace para volver a esta semana
- **AND** la página sigue en el calendario, sin volver al principio

### Requirement: Filtro por hijo
La familia SHALL poder filtrar el inicio por hijo: lo que hay que preparar y la agenda de la semana SHALL enseñar lo de ese hijo y lo de toda la familia. Un hijo que no es de la familia SHALL ignorarse y verse todo.

#### Scenario: Filtro por hijo
- **GIVEN** Mario es hijo de la familia
- **WHEN** la familia filtra el inicio por Mario
- **THEN** ve solo los pendientes y las citas de Mario y los de toda la familia, y el filtro marca a Mario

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
