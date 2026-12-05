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

### Requirement: Lo que pasa y lo que hay que preparar
La agenda, que es el inicio de la familia en `/familia`, SHALL enseñar, día a día, dos carriles: lo que pasa (las cosas de la agenda, primero lo de todo el día y después por hora) y lo que hay que preparar (los pendientes sin hacer, en el día de su fecha límite). Lo que pasa SHALL verse como tarjeta con su hora y lo que hay que preparar como nota punteada con su casilla de hecho. Una cosa de la agenda con pendientes sin hacer ligados SHALL decir cuántos son y avisar si alguno está vencido.

#### Scenario: Lo que pasa y lo que hay que preparar
- **GIVEN** hoy es lunes 14 de diciembre, Lucía tiene pediatra hoy a las 17:00 y la actuación de Navidad el viernes 18, y el disfraz de pastor ligado a la actuación vence el jueves 17
- **WHEN** la familia abre el inicio
- **THEN** ve el pediatra en Hoy, en el carril de lo que pasa; el disfraz el jueves en el carril de lo que hay que preparar, con «Para: Actuación de Navidad»; y la actuación el viernes con «1 cosa que preparar»

### Requirement: Días por tramos
Los días de la agenda SHALL agruparse en Hoy, Esta semana, La semana que viene y, más allá, por semana de lunes a domingo, con un resumen de cuántas cosas hay en cada tramo. Los días vacíos no SHALL salir y cada día SHALL decir lo que falta para él. Los pendientes hechos de esos días SHALL ir aparte, plegados.

#### Scenario: Más allá de la semana que viene
- **GIVEN** hoy es 14 de diciembre y la inscripción en natación vence el viernes 8 de enero
- **WHEN** la familia mira la agenda desde el 3 de enero
- **THEN** la inscripción sale en «Semana del 4 al 10 de enero»

### Requirement: Filtro por hijo y por carril
La familia SHALL poder ver los dos carriles o solo uno, y filtrar por hijo: con el filtro SHALL verse lo de ese hijo y lo de toda la familia. Un hijo que no es de la familia SHALL ignorarse y verse todo.

#### Scenario: Filtro por hijo
- **GIVEN** Mario es hijo de la familia
- **WHEN** la familia elige ver lo que hay que preparar de Mario
- **THEN** ve solo los pendientes de Mario y los de toda la familia, sin el carril de lo que pasa, y el filtro marca a Mario

### Requirement: Diez días cada vez
La agenda SHALL enseñar diez días a partir de hoy y, antes que ellos, lo que se quedó sin preparar a tiempo (pendientes sin hacer vencidos). SHALL dejar pasar a los diez días siguientes, a los anteriores y volver a hoy; fuera de hoy no SHALL repetir lo vencido. SHALL decir cuántos pendientes quedan más allá del último día.

#### Scenario: Diez días cada vez
- **GIVEN** hoy es 14 de diciembre y la inscripción en natación vence el 8 de enero
- **WHEN** la familia abre el inicio
- **THEN** ve del 14 al 23 de diciembre, con «Y 1 cosa que preparar más adelante», y al pasar a los siguientes diez días ve del 24 de diciembre al 2 de enero

#### Scenario: Sin preparar a tiempo
- **GIVEN** hoy es 14 de diciembre y la autorización de la excursión venció el 11 sin hacer
- **WHEN** la familia abre el inicio
- **THEN** la ve primero, en Sin preparar a tiempo, con «hace 3 días»

### Requirement: La agenda es el inicio
La agenda SHALL vivir en el inicio, `/familia`, y el menú MUST NOT tener una entrada aparte para ella. `/agenda` SHALL llevar al inicio conservando los días, el hijo y los carriles que pedía.

#### Scenario: Direcciones de antes
- **GIVEN** un enlace guardado a `/agenda?hijo=6&que=preparar`
- **WHEN** la familia lo abre
- **THEN** llega a `/familia?hijo=6&que=preparar`

### Requirement: Volver a sus días
Tras apuntar o cambiar algo, la familia SHALL volver a la agenda del inicio en los días donde se ve: desde hoy si cae en los próximos diez días (o es un pendiente vencido) y, si no, desde su fecha.

#### Scenario: Apuntar más allá
- **GIVEN** hoy es 14 de diciembre
- **WHEN** la familia apunta la revisión del dentista para el 20 de enero
- **THEN** vuelve a la agenda desde el 20 de enero
