## ADDED Requirements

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
Debajo de lo que hay que preparar, el inicio SHALL enseñar la agenda como un calendario de lunes a domingo con la semana de hoy, el día de hoy marcado. Cada día SHALL tener sus cosas de la agenda (primero lo de todo el día y después por hora, incluidas las que tocan por repetición), cada una con su hora, su título con enlace a ella, de quién es y sus pendientes sin hacer. La familia SHALL poder pasar a la semana anterior, a la siguiente y volver a la de hoy.

#### Scenario: Calendario de la semana
- **GIVEN** hoy es lunes 14 de diciembre, Lucía tiene pediatra hoy a las 17:00 y la actuación de Navidad el viernes 18, con el disfraz de pastor ligado
- **WHEN** la familia abre el inicio
- **THEN** ve el calendario del 14 al 20 de diciembre, con el pediatra el lunes a las 17:00 y la actuación el viernes con «1 cosa que preparar» y el disfraz

#### Scenario: Otra semana
- **GIVEN** hoy es lunes 14 de diciembre
- **WHEN** la familia pasa a la semana siguiente
- **THEN** ve el calendario del 21 al 27 de diciembre, con un enlace para volver a esta semana

### Requirement: Filtro por hijo
La familia SHALL poder filtrar el inicio por hijo: lo que hay que preparar y la agenda de la semana SHALL enseñar lo de ese hijo y lo de toda la familia. Un hijo que no es de la familia SHALL ignorarse y verse todo.

#### Scenario: Filtro por hijo
- **GIVEN** Mario es hijo de la familia
- **WHEN** la familia filtra el inicio por Mario
- **THEN** ve solo los pendientes y las citas de Mario y los de toda la familia, y el filtro marca a Mario

## MODIFIED Requirements

### Requirement: La agenda es el inicio
La agenda SHALL vivir en el inicio, `/familia`, y el menú MUST NOT tener una entrada aparte para ella. `/agenda` SHALL llevar al inicio conservando la semana y el hijo que pedía.

#### Scenario: Direcciones de antes
- **GIVEN** un enlace guardado a `/agenda?desde=2027-01-08&hijo=6`
- **WHEN** la familia lo abre
- **THEN** llega a `/familia?desde=2027-01-08&hijo=6`, en la semana del 4 al 10 de enero

### Requirement: Volver a sus días
Tras apuntar o cambiar una cosa de la agenda, la familia SHALL volver al inicio en la semana donde cae. Tras apuntar o cambiar algo que preparar fuera de una cita, SHALL volver al inicio, donde sale arriba.

#### Scenario: Apuntar más allá
- **GIVEN** hoy es 14 de diciembre
- **WHEN** la familia apunta la revisión del dentista para el 20 de enero
- **THEN** vuelve al inicio en la semana del 18 al 24 de enero

## REMOVED Requirements

### Requirement: Lo que pasa y lo que hay que preparar
**Reason**: Lo que hay que preparar sale entero arriba y la agenda es un calendario semanal.
**Migration**: Ver «Lo que hay que preparar, arriba» y «Agenda de la semana».

### Requirement: Días por tramos
**Reason**: La agenda se ve por semanas, de lunes a domingo.
**Migration**: Ver «Agenda de la semana».

### Requirement: Filtro por hijo y por carril
**Reason**: Ya no hay carriles que elegir.
**Migration**: Ver «Filtro por hijo».

### Requirement: Diez días cada vez
**Reason**: La agenda pasa de semana en semana y lo que hay que preparar sale entero.
**Migration**: Ver «Agenda de la semana» y «Lo que hay que preparar, arriba».

### Requirement: Lo que corre prisa
**Reason**: Lo que hay que preparar sale entero arriba, primero lo que vence antes.
**Migration**: Ver «Lo que hay que preparar, arriba».

### Requirement: Cada nota, con su cita y su plazo
**Reason**: La lista de arriba ya enseña la cita y los días que quedan.
**Migration**: Ver «Lo que hay que preparar, arriba».
